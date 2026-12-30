"""Voxel sculpting -> Minecraft item model.

A sculpt is a grid of material ids. Every slice of the grid becomes one flat
quad with a cut-out texture, so even organic shapes stay under ~200 quads.
"""
import json
import os

import numpy as np
from PIL import Image


def rgb(h):
    h = h.lstrip('#')
    return [int(h[i:i + 2], 16) for i in (0, 2, 4)]


class Mat:
    all = [None]

    def __init__(self, ramp, glow=0, alpha=255, noise=0.18, light=0.30, curve=0.9, base=0.47):
        self.ramp = np.array([rgb(c) for c in ramp.split()], float)
        self.glow, self.alpha, self.noise = glow, alpha, noise
        self.light, self.curve, self.base = light, curve, base
        self.id = len(Mat.all)
        Mat.all.append(self)


def value_noise(shape, scale, seed):
    r = np.random.default_rng(seed)
    dims = [int(np.ceil(n / scale)) + 2 for n in shape]
    lat = r.random(dims)
    out = lat
    for ax, n in enumerate(shape):
        t = (np.arange(n) + 0.5) / scale
        i = t.astype(int)
        f = t - i
        f = f * f * (3 - 2 * f)
        sh = [1, 1, 1]
        sh[ax] = n
        f = f.reshape(sh)
        out = np.take(out, i, ax) * (1 - f) + np.take(out, i + 1, ax) * f
    return out * 2 - 1


def blur(a, r):
    for ax in range(3):
        p = np.pad(a, [(r, r) if k == ax else (0, 0) for k in range(3)])
        c = np.cumsum(np.insert(p, 0, 0, ax), ax)
        n = a.shape[ax]
        a = (np.take(c, range(2 * r + 1, 2 * r + 1 + n), ax) - np.take(c, range(n), ax)) / (2 * r + 1)
    return a


class Sculpt:
    def __init__(self, nx, ny, nz, seed=1):
        self.shape = (nx, ny, nz)
        self.seed = seed
        self.sun = (-.45, .75, .5)
        ax = [np.arange(n) + 0.5 - n / 2 for n in self.shape]
        self.X, self.Y, self.Z = np.meshgrid(*ax, indexing='ij')
        self.m = np.zeros(self.shape, int)
        self.bias = np.zeros(self.shape)

    # --- distance fields (negative = inside) ---
    def ball(self, x, y, z, rx, ry=None, rz=None):
        ry, rz = ry or rx, rz or rx
        d = np.sqrt(((self.X - x) / rx) ** 2 + ((self.Y - y) / ry) ** 2 + ((self.Z - z) / rz) ** 2)
        return (d - 1) * min(rx, ry, rz)

    def box(self, x0, y0, z0, x1, y1, z1):
        return np.maximum.reduce([x0 - self.X, self.X - x1, y0 - self.Y, self.Y - y1, z0 - self.Z, self.Z - z1])

    def cap(self, a, b, r0, r1=None):
        """Capsule from a to b, radius tapering r0 -> r1."""
        r1 = r0 if r1 is None else r1
        a, b = np.array(a, float), np.array(b, float)
        d = b - a
        P = np.stack([self.X - a[0], self.Y - a[1], self.Z - a[2]], -1)
        t = np.clip((P @ d) / max(d @ d, 1e-6), 0, 1)
        return np.linalg.norm(P - t[..., None] * d, axis=-1) - (r0 + (r1 - r0) * t)

    def tube(self, pts, r0, r1=None):
        """Smooth bent tube through points."""
        r1 = r0 if r1 is None else r1
        pts = np.array(pts, float)
        if len(pts) > 2:  # Catmull-Rom
            p = np.vstack([2 * pts[0] - pts[1], pts, 2 * pts[-1] - pts[-2]])
            q = []
            for i in range(1, len(p) - 2):
                for t in np.linspace(0, 1, 6, endpoint=False):
                    q.append(0.5 * (2 * p[i] + (p[i + 1] - p[i - 1]) * t + (2 * p[i - 1] - 5 * p[i] + 4 * p[i + 1] - p[i + 2]) * t * t
                                    + (3 * p[i] - p[i - 1] - 3 * p[i + 1] + p[i + 2]) * t ** 3))
            pts = np.array(q + [pts[-1]])
        n = len(pts) - 1
        rs = np.linspace(r0, r1, n + 1)
        return np.minimum.reduce([self.cap(pts[i], pts[i + 1], rs[i], rs[i + 1]) for i in range(n)])

    def cyl(self, y0, y1, r, x=0, z=0, axis='y'):
        A, B, H = {'y': (self.X - x, self.Z - z, self.Y), 'z': (self.X - x, self.Y - z, self.Z), 'x': (self.Y - x, self.Z - z, self.X)}[axis]
        return np.maximum(np.hypot(A, B) - r, np.maximum(y0 - H, H - y1))

    def noise(self, scale, k=0):
        return value_noise(self.shape, scale, self.seed * 101 + k)

    def cells(self, x, y, z, r, count, k=0):
        """Organic membrane: 0 on the borders between random cells of a ball, growing inwards."""
        p = np.random.default_rng(self.seed * 7 + k).normal(size=(count, 3))
        for _ in range(60):  # spread the seeds evenly
            d = p[:, None] - p[None]
            p = p + .05 * (d / (np.sum(d * d, -1, keepdims=True) + .02)).sum(1)
            p /= np.linalg.norm(p, axis=1, keepdims=True)
        q = np.stack([self.X - x, self.Y - y, self.Z - z], -1)
        q = q / (np.linalg.norm(q, axis=-1, keepdims=True) + 1e-6)
        a = np.sort(np.arccos(np.clip(q @ p.T, -1, 1)), -1)
        return (a[..., 1] - a[..., 0]) * r / 2, a[..., 0] * r

    # --- editing ---
    def put(self, d, mat, bias=0):
        k = d < 0 if d.dtype != bool else d
        self.m[k] = mat.id
        self.bias[k] = bias
        return k

    def paint(self, d, mat, bias=0):
        k = (d < 0 if d.dtype != bool else d) & (self.m > 0)
        self.m[k] = mat.id
        self.bias[k] = bias

    def shade(self, k, v):
        self.bias[k] += v

    def cut(self, d):
        self.m[d < 0 if d.dtype != bool else d] = 0

    def surface(self):
        s = np.pad(self.m > 0, 1)
        i = s[2:, 1:-1, 1:-1] & s[:-2, 1:-1, 1:-1] & s[1:-1, 2:, 1:-1] & s[1:-1, :-2, 1:-1] & s[1:-1, 1:-1, 2:] & s[1:-1, 1:-1, :-2]
        return (self.m > 0) & ~i

    def eye(self, x, y, z, r, iris, white, pupil, lid=None, look=(0, 0, 1), slit=True):
        """Eyeball looking along `look`, with an iris, a pupil and an optional fleshy lid."""
        L = np.array(look, float)
        L /= np.linalg.norm(L)
        if lid is not None:
            self.put(self.ball(x - L[0] * 1.7, y - L[1] * 1.7, z - L[2] * 1.7, r + 1.2), lid)
        self.put(self.ball(x, y, z, r), white, .25)
        P = np.stack([self.X - x, self.Y - y, self.Z - z], -1)
        f = P @ L
        perp = P - f[..., None] * L
        dist = np.linalg.norm(perp, axis=-1)
        near = (np.linalg.norm(P, axis=-1) < r + .3) & (f > 0) & (self.m == white.id)
        self.paint(near & (dist < r * .68), iris, .1)
        self.paint(near & ((np.hypot(perp[..., 0] * 2.2, perp[..., 1] * .8) < r * .5) if slit else (dist < r * .36)), pupil)
        if lid is not None:
            U = np.array([0, 1, 0]) - L[1] * L
            up = P @ (U / np.linalg.norm(U))
            self.put((np.linalg.norm(P, axis=-1) < r + 1.0) & (np.abs(up) > r * .78) & (f > -r), lid, .05)

    # --- baking ---
    def colours(self):
        solid = np.array([m is not None and m.alpha == 255 for m in Mat.all])[self.m]
        occ = solid.astype(float)
        b1, b2 = blur(occ, 1), blur(occ, 2)
        b = blur(b1, 1)
        g = np.stack([-np.gradient(b, axis=k) if b.shape[k] > 1 else np.zeros_like(b) for k in range(3)], -1)
        g /= np.linalg.norm(g, axis=-1, keepdims=True) + 1e-6
        L = np.array(self.sun)
        L /= np.linalg.norm(L)
        lit = g @ L
        curve = .55 * (.62 - b1) + .45 * (.55 - b2)
        n = .6 * self.noise(2.2, 7) + .4 * np.random.default_rng(self.seed).uniform(-1, 1, self.shape)
        out = np.zeros(self.shape + (4,), np.uint8)
        for mat in Mat.all[1:]:
            k = self.m == mat.id
            if not k.any():
                continue
            s = mat.base + mat.light * lit[k] + mat.curve * curve[k] + mat.noise * n[k] + self.bias[k]
            i = np.clip((s * len(mat.ramp)).astype(int), 0, len(mat.ramp) - 1)
            out[k, :3] = mat.ramp[i]
            out[k, 3] = mat.alpha
        return out


# face: axis, sign, (u axis, u flipped), (v axis, v flipped); v runs downwards in the texture
FACES = {
    'west': (0, -1, (2, False), (1, True)), 'east': (0, 1, (2, True), (1, True)),
    'down': (1, -1, (0, False), (2, True)), 'up': (1, 1, (0, False), (2, False)),
    'north': (2, -1, (0, True), (1, True)), 'south': (2, 1, (0, False), (1, True)),
}


def mesh(sc):
    """-> list of (group, face, slice, u0, v0, pixels) where group is 'solid', 'glow' or 'glass'."""
    col = sc.colours()
    glow = np.array([0 if m is None else m.glow for m in Mat.all])[sc.m]
    alpha = np.array([0 if m is None else m.alpha for m in Mat.all])[sc.m]
    solid = alpha == 255
    any_ = sc.m > 0
    quads = []
    for face, (ax, sg, (ua, uf), (va, vf)) in FACES.items():
        def nb(a):
            p = np.pad(a, [(1, 1) if k == ax else (0, 0) for k in range(3)])
            return np.take(p, np.arange(a.shape[ax]) + 1 + sg, ax)
        hid, hid_glass = nb(solid), nb(any_)
        for group, vis in (('solid', solid & (glow == 0) & ~hid), ('glow', solid & (glow > 0) & ~hid), ('glass', any_ & ~solid & ~hid_glass)):
            for i in range(sc.shape[ax]):
                k = np.take(vis, i, ax)
                if not k.any():
                    continue
                c = np.take(col, i, ax) * k[..., None]
                rest = [a for a in range(3) if a != ax]
                if rest.index(ua) == 0:  # want [v, u]
                    c, k = c.transpose(1, 0, 2), k.T
                vs, us = np.where(k.any(1))[0], np.where(k.any(0))[0]
                v0, v1, u0, u1 = vs[0], vs[-1] + 1, us[0], us[-1] + 1
                px = c[v0:v1, u0:u1]
                if vf:
                    px = px[::-1]
                if uf:
                    px = px[:, ::-1]
                quads.append((group, face, i, (u0, u1), (v0, v1), px, glow.max()))
    return quads


def pack(images):
    order = sorted(range(len(images)), key=lambda i: (-images[i].shape[0], -images[i].shape[1]))
    area = sum((im.shape[0] + 2) * (im.shape[1] + 2) for im in images)
    size = 16
    while True:
        if size * size >= area:
            pos, x, y, h, ok = {}, 0, 0, 0, True
            for i in order:
                ih, iw = images[i].shape[0] + 2, images[i].shape[1] + 2
                if x + iw > size:
                    x, y, h = 0, y + h, 0
                if y + ih > size or iw > size:
                    ok = False
                    break
                pos[i] = (x, y)
                x, h = x + iw, max(h, ih)
            if ok:
                break
        size *= 2
    atlas = np.zeros((size, size, 4), np.uint8)
    for i, (x, y) in pos.items():
        p = np.pad(images[i], ((1, 1), (1, 1), (0, 0)), 'edge')
        atlas[y:y + p.shape[0], x:x + p.shape[1]] = p
    return atlas, {i: (x + 1, y + 1) for i, (x, y) in pos.items()}


def export(sc, name, assets, display, pulse=False, ns='hollowstar', gui_light='front', kind='item'):
    """kind='block' writes a block model that stands on the ground instead of an item."""
    quads = mesh(sc)
    tex = {'solid': name, 'glow': name + '_glow', 'glass': name + '_glass'}
    textures, elements = {}, []
    off = [8 - n / 2 for n in sc.shape]
    if kind == 'block':
        off[1] = 0
    tdir = os.path.join(assets, 'textures', kind)
    os.makedirs(tdir, exist_ok=True)
    os.makedirs(os.path.join(assets, 'models', kind), exist_ok=True)
    os.makedirs(os.path.join(assets, 'items'), exist_ok=True)
    for group in ('solid', 'glow', 'glass'):  # glass last so what is inside shows through
        qs = [q for q in quads if q[0] == group]
        if not qs:
            continue
        atlas, pos = pack([q[5] for q in qs])
        path = os.path.join(tdir, tex[group] + '.png')
        size = atlas.shape[0]
        if group == 'glow' and pulse:
            frames = []
            for t in range(8):
                k = .80 + .20 * np.cos(t / 8 * 2 * np.pi)
                f = atlas.astype(float)
                f[..., :3] = np.clip(f[..., :3] * k, 0, 255)
                frames.append(f.astype(np.uint8))
            Image.fromarray(np.vstack(frames)).save(path, optimize=True)
            json.dump({'animation': {'frametime': 5, 'interpolate': True}}, open(path + '.mcmeta', 'w'))
        else:
            Image.fromarray(atlas).save(path, optimize=True)
        textures[group] = f'{ns}:{kind}/{tex[group]}'
        s = 16 / size
        for i, (_, face, sl, (u0, u1), (v0, v1), px, gl) in enumerate(qs):
            ax, sg, (ua, _), (va, _) = FACES[face]
            a, b = [0, 0, 0], [0, 0, 0]
            a[ax] = b[ax] = off[ax] + sl + (sg > 0)
            a[ua], b[ua] = off[ua] + int(u0), off[ua] + int(u1)
            a[va], b[va] = off[va] + int(v0), off[va] + int(v1)
            x, y = pos[i]
            e = {'from': a, 'to': b, 'faces': {face: {'uv': [x * s, y * s, (x + px.shape[1]) * s, (y + px.shape[0]) * s], 'texture': '#' + group}}}
            if group == 'glow':
                e['light_emission'] = int(gl)
            elements.append(e)
    textures['particle'] = textures.get('solid') or next(iter(textures.values()))
    model = {'gui_light': gui_light, 'textures': textures, 'display': display, 'elements': elements}
    if kind == 'block':
        model = {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': textures, 'elements': elements}
    with open(os.path.join(assets, 'models', kind, name + '.json'), 'w') as f:
        head = json.dumps({k: v for k, v in model.items() if k != 'elements'}, indent=2)
        f.write(head[:-2] + ',\n  "elements": [\n    ' + ',\n    '.join(json.dumps(e) for e in elements) + '\n  ]\n}\n')
    if kind == 'item':
        with open(os.path.join(assets, 'items', name + '.json'), 'w') as f:
            json.dump({'model': {'type': 'minecraft:model', 'model': f'{ns}:item/{name}'}}, f, indent=2)
    return len(elements)
