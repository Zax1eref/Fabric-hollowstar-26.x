"""Draws the exported model files the way the inventory does, without starting the game."""
import json
import os

import numpy as np
from PIL import Image


def rot(rx, ry, rz):
    rx, ry, rz = np.radians([rx, ry, rz])
    c, s = np.cos, np.sin
    X = np.array([[1, 0, 0], [0, c(rx), -s(rx)], [0, s(rx), c(rx)]])
    Y = np.array([[c(ry), 0, s(ry)], [0, 1, 0], [-s(ry), 0, c(ry)]])
    Z = np.array([[c(rz), -s(rz), 0], [s(rz), c(rz), 0], [0, 0, 1]])
    return X @ Y @ Z


CORNERS = {  # texture corners (u0v0, u1v0, u0v1) picked from (from, to)
    'north': ((1, 1, 0), (0, 1, 0), (1, 0, 0)), 'south': ((0, 1, 1), (1, 1, 1), (0, 0, 1)),
    'west': ((0, 1, 0), (0, 1, 1), (0, 0, 0)), 'east': ((1, 1, 1), (1, 1, 0), (1, 0, 1)),
    'up': ((0, 1, 0), (1, 1, 0), (0, 1, 1)), 'down': ((0, 0, 1), (1, 0, 1), (0, 0, 0)),
}
NORMAL = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}


def render(assets, name, px=96, context='gui', over=None, kind='item'):
    m = json.load(open(os.path.join(assets, 'models', kind, name + '.json')))
    d = over or m['display'].get(context, {})
    R = rot(*d.get('rotation', (0, 0, 0)))
    S = np.array(d.get('scale', (1, 1, 1)), float)
    T = np.array(d.get('translation', (0, 0, 0)), float)
    tex = {}
    for k, v in m['textures'].items():
        a = np.array(Image.open(os.path.join(assets, 'textures', v.split(':')[1] + '.png')).convert('RGBA'), float)
        tex[k] = a[:a.shape[1]]
    img = np.zeros((px, px, 4))
    zb = np.full((px, px), -1e9)
    l0, l1 = np.array([.2, .75, 1]), np.array([-.2, .35, 1])
    l0, l1 = l0 / np.linalg.norm(l0), l1 / np.linalg.norm(l1)
    k = px / 16
    for e in m['elements']:
        ft = np.array([e['from'], e['to']], float)
        for face, f in e['faces'].items():
            n = R @ np.array(NORMAL[face], float)
            if n[2] <= 1e-6:
                continue
            o, pu, pv = [R @ (S * (np.array([ft[c[i], i] for i in range(3)]) - 8)) + T for c in CORNERS[face]]
            U, V = pu - o, pv - o
            q = np.array([o, pu, pv, pu + V])
            sx, sy = (q[:, 0] + 8) * k, (8 - q[:, 1]) * k
            x0, x1 = max(int(sx.min()), 0), min(int(sx.max()) + 2, px)
            y0, y1 = max(int(sy.min()), 0), min(int(sy.max()) + 2, px)
            if x0 >= x1 or y0 >= y1:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1) + .5, np.arange(y0, y1) + .5)
            wx, wy = gx / k - 8 - o[0], 8 - gy / k - o[1]
            det = U[0] * V[1] - U[1] * V[0]
            if abs(det) < 1e-9:
                continue
            a = (wx * V[1] - wy * V[0]) / det
            b = (U[0] * wy - U[1] * wx) / det
            z = o[2] + a * U[2] + b * V[2]
            t = tex[f['texture'][1:]]
            sz = t.shape[0] / 16
            u0, v0, u1, v1 = [c * sz for c in f['uv']]
            ui = np.clip((u0 + a * (u1 - u0)).astype(int), 0, t.shape[1] - 1)
            vi = np.clip((v0 + b * (v1 - v0)).astype(int), 0, t.shape[0] - 1)
            c = t[vi, ui].copy()
            ok = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (c[..., 3] > 10) & (z > zb[y0:y1, x0:x1] - 1e-6)
            if 'light_emission' not in e:
                c[..., :3] *= min(1, .4 + .6 * (max(0, l0 @ n) + max(0, l1 @ n)))
            al = c[..., 3:] / 255
            sub = img[y0:y1, x0:x1]
            mix = np.concatenate([c[..., :3] * al + sub[..., :3] * (1 - al), 255 * (al + sub[..., 3:] / 255 * (1 - al))], -1)
            sub[ok] = mix[ok]
            zb[y0:y1, x0:x1][ok & (c[..., 3] > 250)] = z[ok & (c[..., 3] > 250)]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))


def sheet(assets, names, path, px=128, cols=8, context='gui', over=None, bg=(139, 139, 139)):
    rows = -(-len(names) // cols)
    pad = 6
    out = Image.new('RGB', (cols * (px + pad) + pad, rows * (px + pad) + pad), (198, 198, 198))
    for i, n in enumerate(names):
        cell = Image.new('RGB', (px, px), bg)
        r = render(assets, n, px, context, over)
        cell.paste(r, (0, 0), r)
        out.paste(cell, (pad + i % cols * (px + pad), pad + i // cols * (px + pad)))
    out.save(path)
