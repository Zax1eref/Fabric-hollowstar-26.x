"""Pictures of looks from body.py without starting the game:
    python tools/mob_models/show.py out.png sheep,goat [views=35,-145] [stages=01234] [size=330]
Needs the game's own textures; the folder is given by HOLLOWSTAR_TEXTURES (the one with assets/minecraft/textures in it)."""
import os
for _v in ('OPENBLAS_NUM_THREADS', 'OMP_NUM_THREADS'):
    os.environ.setdefault(_v, '1')  # many small sums: more threads only get in each other's way
import sys
import time
from concurrent.futures import ProcessPoolExecutor

import numpy as np
from PIL import Image, ImageDraw

from body import HostCube, layer_bones
from preview import L0, L1, animate
from rig import box_faces, euler

TEXTURES = os.environ.get('HOLLOWSTAR_TEXTURES', '')
STILL = dict(t=0, walk=0, speed=0, attack=0, aggro=0, look=(0, 0))


def quads(m, **k):
    """Every visible face as (corner, U, V, normal, u, v, w, h, texture, glow), in the space of the mob."""
    k = {**STILL, **k}
    out, at = [], {}

    def host(M, faces, tex, glow):
        A = M[:3, :3]
        for _, (u, v, w, h, c, U, V, N) in faces:
            out.append((A @ c + M[:3, 3], A @ U, A @ V, A @ N, u, v, w, h, tex, glow, False))

    def walk(p, M):
        M = M @ animate(m, p, **k)
        if hasattr(p, 'cubes'):
            at[p.path] = (M, p)
        A = M[:3, :3]
        for b in p.boxes:
            size = np.array(b.d, float)
            g = np.array(b.grow)
            f = np.where(size > 0, (size + 2 * g) / np.where(size > 0, size, 1), 1)
            mid = np.array(b.o) + size / 2
            flat = 0 in b.d
            for u, v, fw, fh, c, U, V, N in box_faces(b).values():
                c2 = mid + (c - mid) * f + (N * g if flat else 0)
                out.append((A @ c2 + M[:3, 3], A @ (U * f), A @ (V * f), A @ N, b.uv[0] + u, b.uv[1] + v, fw, fh, m.growth, m.growth_glow, flat))
        for c in p.children:
            walk(c, M)
    walk(m.trunk, np.eye(4))
    for i, layer in enumerate(m.layers):
        path = os.path.join(TEXTURES, 'assets', 'minecraft', layer['texture'])
        base = np.array(Image.open(path).convert('RGBA'), float)
        over, glow = m.overlays[m.skin_of[layer['texture']]] if m.stage else (np.zeros(base.shape), np.zeros(base.shape))
        solid = base[..., 3:] > 25
        base[..., :3] *= np.array(m.tint) / 255
        base = np.where((over[..., 3:] > 0) & solid, over, base)
        glow = np.where(solid, glow, 0)
        for path, spec in layer_bones(m, layer):
            if path in at and path not in m.hidden and f"{layer['model']}:{path}" not in m.hidden and not at[path][1].hidden:
                for c in spec.get('cubes', ()):
                    host(at[path][0], HostCube(c, np.array(layer['size'], float)).faces, base, glow)
    return out


def bounds(qs, R):
    P = np.array([p for c, U, V, _, _, _, w, h, *_ in qs for p in (c, c + U * w, c + V * h, c + U * w + V * h)]) @ R.T
    return P.min(0), P.max(0)


def render(qs, R, w, h, zoom, centre, ss=2):
    w, h, zoom = w * ss, h * ss, zoom * ss
    img, zb = np.zeros((h, w, 4)), np.full((h, w), 1e9)
    for c, U, V, N, u, v, fw, fh, tex, glow, flat in qs:
        n = np.cross(U, V)
        s = np.linalg.norm(n)
        if s < 1e-9:
            continue
        n = n / s * np.sign(n @ N or 1)
        if not flat and (R @ n)[2] > -1e-4:
            continue
        o, p, q = R @ c - centre, R @ U * fw, R @ V * fh
        pts = np.array([o, o + p, o + q, o + p + q])[:, :2] * zoom + [w / 2, h / 2]
        x0, x1 = max(int(pts[:, 0].min()), 0), min(int(pts[:, 0].max()) + 2, w)
        y0, y1 = max(int(pts[:, 1].min()), 0), min(int(pts[:, 1].max()) + 2, h)
        D = p[0] * q[1] - p[1] * q[0]
        if x0 >= x1 or y0 >= y1 or abs(D) < 1e-9:
            continue
        X = ((np.arange(x0, x1) + .5 - w / 2) / zoom - o[0])[None]
        Y = ((np.arange(y0, y1) + .5 - h / 2) / zoom - o[1])[:, None]
        a, b = (X * q[1] - Y * q[0]) / D, (p[0] * Y - p[1] * X) / D
        z = o[2] + a * p[2] + b * q[2]
        ok = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (z < zb[y0:y1, x0:x1])
        if not ok.any():
            continue
        yy, xx = np.nonzero(ok)
        ui, vi = u + (a[yy, xx] * fw).astype(int), v + (b[yy, xx] * fh).astype(int)
        col, gl = tex[vi, ui].astype(float), glow[vi, ui]
        k = col[:, 3] > 25
        if not k.all():
            yy, xx, col, gl = yy[k], xx[k], col[k], gl[k]
        col[:, :3] *= min(1, .4 + .6 * (max(0, L0 @ n) + max(0, L1 @ n)))
        col = np.where(gl[:, 3:] > 0, gl, col)
        img[yy + y0, xx + x0] = col
        zb[yy + y0, xx + x0] = z[yy, xx]
    a = img[..., 3] > 0
    img[..., :3] *= a[..., None]
    img[..., 3] = a * 255
    s = img.reshape(h // ss, ss, w // ss, ss, 4).mean((1, 3))
    s[..., :3] = np.where(s[..., 3:] > 0, s[..., :3] / np.maximum(s[..., 3:] / 255, 1e-6), 0)
    return Image.fromarray(np.clip(s, 0, 255).astype(np.uint8))


def one(job):
    """Row of one mob: healthy and its stages from each side, all at the same size."""
    from body import Body, bake
    from taken import TAKEN
    mob, stages, views, size, k = job
    models = []
    for s in stages:
        m = Body(mob, 0) if s == 0 else TAKEN[mob][s - 1]()
        models.append(bake(m))
    rows = [[quads(m, **k) for m in models]]
    strips = []
    for yaw, pitch in views:
        R = euler(pitch, 0, 0) @ euler(0, yaw, 0)
        bs = [bounds(q, R) for q in rows[0]]
        zoom = min(size / max((b[1][i] - b[0][i]) * m.size for b, m in zip(bs, models)) for i in (0, 1)) * .96
        widths = [max(70, int((b[1][0] - b[0][0]) * m.size * zoom) + 14) for b, m in zip(bs, models)]
        im = Image.new('RGB', (sum(widths), size + 6), (92, 98, 116))
        x = 0
        for q, b, m, w in zip(rows[0], bs, models, widths):
            z = zoom * m.size
            c = (b[0] + b[1]) / 2
            c = np.array([c[0], b[1][1] - (size / 2) / z + 2 / z, 0])
            pic = render(q, R, w, size, z, c)
            im.paste(pic, (x, 3), pic)
            x += w
        strips.append(im)
    out = Image.new('RGB', (max(s.width for s in strips), sum(s.height for s in strips)), (92, 98, 116))
    y = 0
    for s in strips:
        out.paste(s, (0, y))
        y += s.height
    ImageDraw.Draw(out).text((4, 2), mob + '  ' + ' '.join(f'{sum(len(p.boxes) for p in m.all_parts())}' for m in models), fill=(255, 255, 160))
    return out


def sheet(mobs, path, views=(35,), stages=(0, 1, 2, 3, 4), size=330, columns=1, pitch=16, **k):
    jobs = [(n, stages, [(float(v), pitch) for v in views], size, k) for n in mobs]
    if len(jobs) == 1:
        rows = [one(jobs[0])]
    else:
        with ProcessPoolExecutor(min(8, len(jobs))) as ex:
            rows = list(ex.map(one, jobs))
    lines = [rows[i:i + columns] for i in range(0, len(rows), columns)]
    out = Image.new('RGB', (max(sum(r.width for r in l) for l in lines), sum(max(r.height for r in l) for l in lines)), (92, 98, 116))
    y = 0
    for l in lines:
        x = 0
        for r in l:
            out.paste(r, (x, y))
            x += r.width
        y += max(r.height for r in l)
    out.save(path)
    return out.size


if __name__ == '__main__':
    t = time.time()
    opts = dict(a.split('=', 1) for a in sys.argv[3:])
    kw = {}
    if 'views' in opts:
        kw['views'] = [float(v) for v in opts['views'].split(',')]
    if 'stages' in opts:
        kw['stages'] = [int(c) for c in opts['stages']]
    for n in ('size', 'columns', 'pitch', 'attack', 'walk', 'speed', 't', 'aggro'):
        if n in opts:
            kw[n] = float(opts[n]) if n in ('attack', 'walk', 'speed', 't', 'aggro') else int(opts[n])
    print(sheet(sys.argv[2].split(','), sys.argv[1], **kw), round(time.time() - t, 1), 's')
