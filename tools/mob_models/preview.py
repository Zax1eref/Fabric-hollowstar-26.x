"""Draws mob models without starting the game, using the same boxes, textures and animation rules."""
import numpy as np
from PIL import Image

from rig import HOSTS, box_faces, euler, host_boxes, matrix

L0, L1 = np.array([.2, -1, -.7]), np.array([-.2, -1, .7])
L0, L1 = L0 / np.linalg.norm(L0), L1 / np.linalg.norm(L1)


def beat(t):
    """Two blows and a pause, once every 2 pi."""
    c = t / (2 * np.pi) % 1
    return np.exp(-((c - .14) / .055) ** 2) + .6 * np.exp(-((c - .36) / .07) ** 2)


def animate(m, p, t, walk, speed, attack, aggro, look):
    """Same rules as MobRig.java."""
    pos, rot, scale = m.posed(p)
    pos, rot, scale = np.array(pos), np.array(rot), np.array(scale)
    ease = np.sin((1 - (1 - attack) ** 2) * np.pi)
    for kind, axis, amp, spd, ph in m.anims_of(p):
        if kind == 'look':
            rot = rot + np.array([look[1], look[0], 0]) * amp
            continue
        v = {'sway': lambda: np.sin(t * spd + ph), 'pulse': lambda: np.sin(t * spd + ph), 'beat': lambda: beat(t * spd + ph), 'walk': lambda: np.cos(walk * spd + ph) * speed,
             'step': lambda: abs(np.sin(walk * spd + ph)) * speed, 'attack': lambda: ease, 'aggro': lambda: aggro, 'twitch': lambda: 0, 'spin': lambda: t * spd + ph, 'roll': lambda: walk * spd + ph}[kind]() * amp
        if kind == 'pulse' or (kind, axis) == ('beat', 'x'):
            scale = scale * (1 + v)
        elif axis in 'xyz':
            rot['xyz'.index(axis)] += v
        else:
            pos[('px', 'py', 'pz').index(axis)] += v
    return matrix(pos, rot, scale)


def collect(m, vanilla, **k):
    quads = []
    growth = m.growth.astype(float)  # once: a copy for each box fills the memory
    if m.host:
        hs = HOSTS[m.host]
        base = np.array(Image.open(vanilla[m.host]).convert('RGBA'), float)
        base[..., :3] *= np.array(m.tint) / 255
        a = m.overlay[..., 3:] / 255
        base = np.where(a > 0, m.overlay.astype(float), base)
        for bone, spec in hs['bones'].items():
            if bone in m.hidden:
                continue
            M = animate(m, m.roots[bone], **k)
            for b in host_boxes(spec):
                quads.append((M, b, base, m.overlay_glow))

    def walk(p, M):
        M = M @ animate(m, p, **k)
        for b in p.boxes:
            quads.append((M, b, growth, m.growth_glow))
        for c in p.children:
            walk(c, M)
    for r in m.roots.values():
        walk(r, np.eye(4))
    return quads


def render(m, vanilla, w=420, h=420, yaw=35, pitch=18, zoom=9, centre=(0, 12, 0), t=0, walk=0, speed=0, attack=0, aggro=0, look=(0, 0), ss=2):
    w, h, zoom = w * ss, h * ss, zoom * ss
    R = euler(pitch, 0, 0) @ euler(0, yaw, 0)  # view space: x right, y down, z away
    img, zb = np.zeros((h, w, 4)), np.full((h, w), 1e9)
    centre = np.array(centre, float)
    for M, b, tex, glow in collect(m, vanilla, t=t, walk=walk, speed=speed, attack=attack, aggro=aggro, look=look):
        A = M[:3, :3]
        gx = np.array(b.grow)
        size = np.array(b.d, float)
        k = np.where(size > 0, (size + 2 * gx) / np.where(size > 0, size, 1), 1)
        mid = np.array(b.o) + size / 2
        det = np.sign(np.linalg.det(A))
        for name, (u, v, fw, fh, c, U, V, N) in box_faces(b).items():
            n = np.linalg.inv(A).T @ N
            n = n / np.linalg.norm(n) * det
            if (R @ n)[2] > -1e-4 and 0 not in b.d:
                continue
            c2 = mid + (c - mid) * k + (N * gx if 0 in b.d else 0)
            o = R @ (A @ c2 + M[:3, 3] - centre)
            p, q = R @ (A @ (U * k * fw)), R @ (A @ (V * k * fh))
            pts = np.array([o, o + p, o + q, o + p + q])[:, :2] * zoom + [w / 2, h / 2]
            x0, x1 = max(int(pts[:, 0].min()), 0), min(int(pts[:, 0].max()) + 2, w)
            y0, y1 = max(int(pts[:, 1].min()), 0), min(int(pts[:, 1].max()) + 2, h)
            D = p[0] * q[1] - p[1] * q[0]
            if x0 >= x1 or y0 >= y1 or abs(D) < 1e-9:
                continue
            X, Y = np.meshgrid((np.arange(x0, x1) + .5 - w / 2) / zoom - o[0], (np.arange(y0, y1) + .5 - h / 2) / zoom - o[1])
            a, bb = (X * q[1] - Y * q[0]) / D, (p[0] * Y - p[1] * X) / D
            z = o[2] + a * p[2] + bb * q[2]
            ok = (a >= 0) & (a < 1) & (bb >= 0) & (bb < 1) & (z < zb[y0:y1, x0:x1])
            if not ok.any():
                continue
            ui = b.uv[0] + u + np.clip((a * fw).astype(int), 0, fw - 1)
            vi = b.uv[1] + v + np.clip((bb * fh).astype(int), 0, fh - 1)
            col, gl = tex[vi, ui].copy(), glow[vi, ui]
            ok &= col[..., 3] > 25
            col[..., :3] *= min(1, .4 + .6 * (max(0, L0 @ n) + max(0, L1 @ n)))
            col = np.where(gl[..., 3:] > 0, gl.astype(float), col)
            img[y0:y1, x0:x1][ok] = col[ok]
            zb[y0:y1, x0:x1][ok] = z[ok]
    a = img[..., 3] > 0
    img[..., :3] *= a[..., None]
    img[..., 3] = a * 255
    s = img.reshape(h // ss, ss, w // ss, ss, 4).mean((1, 3))
    s[..., :3] = np.where(s[..., 3:] > 0, s[..., :3] / np.maximum(s[..., 3:] / 255, 1e-6), 0)
    return Image.fromarray(np.clip(s, 0, 255).astype(np.uint8))


def strip(models, vanilla, path, bg=(74, 78, 92), views=((35, 18),), zoom=9, w=420, h=420, centre=(0, 12, 0), scale=True, **k):
    out = Image.new('RGB', (w * len(models), h * len(views)), bg)
    for r, (yaw, pitch) in enumerate(views):
        for i, m in enumerate(models):
            im = render(m, vanilla, w, h, yaw, pitch, zoom * (m.size if scale else 1), centre, **k)
            out.paste(im, (i * w, r * h), im)
    out.save(path)
