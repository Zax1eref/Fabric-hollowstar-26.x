"""Worn chitin armour: paints voxel boxes and unfolds them onto the entity texture."""
import json
import os

import numpy as np
from PIL import Image

from items import BONE, LEATHER, RUBBER, TEAL, VIOLET, VOID
from voxel import FACES, Mat, Sculpt

CHITIN = Mat('#0b0a16 #161328 #221e40 #302b59 #3f3d72 #525a92 #7098b8', noise=.05, light=.12, curve=.25, base=.36)


def unfold(s, img, u, v):
    """Entity box layout: up, down / right, front, left, back. The sculpt faces +Z."""
    w, h, d = s.shape
    c = s.colours()
    for face, (px, py) in {'up': (u + d, v), 'down': (u + d + w, v), 'west': (u, v + d), 'south': (u + d, v + d),
                           'east': (u + d + w, v + d), 'north': (u + 2 * d + w, v + d)}.items():
        ax, sg, (ua, uf), (va, vf) = FACES[face]
        t = np.take(c, -1 if sg > 0 else 0, ax)
        if [a for a in range(3) if a != ax][0] == ua:
            t = t.transpose(1, 0, 2)
        if vf:
            t = t[::-1]
        if uf:
            t = t[:, ::-1]
        img[py:py + t.shape[0], px:px + t.shape[1]] = t


def plates(s, step=3.0, lean=.5):
    band = (s.Y + np.abs(s.X) * lean + 40) % step
    k = s.m == CHITIN.id
    s.shade(k & (band < 1), -.24)
    s.shade(k & (band >= step - 1), .24)


def full(w, h, d, seed):
    s = Sculpt(w, h, d, seed)
    s.sun = (-.35, .8, .05)  # worn armour is seen from every side
    s.m[:] = CHITIN.id
    return s


def helmet(w, h, d):
    s = full(w, h, d, 5)
    plates(s, 3, -.4)
    s.shade(np.abs(s.X) < 1, .16)
    front = s.Z > d / 2 - 1
    s.paint(front & (np.abs(s.X) > 1) & (np.abs(s.X) < 3) & (np.abs(s.Y) < 1), TEAL)
    s.paint(front & (np.abs(s.X) < 1) & (s.Y > 1) & (s.Y < 3), VIOLET)
    s.cut((s.Y < -h / 2 + 3) & (np.abs(s.X) < 2) & front)
    s.paint((s.Y < -h / 2 + 3) & (np.abs(s.X) > 2) & (np.abs(s.X) < 4) & front, BONE)
    s.cut((s.Y < -h / 2 + 2) & (s.Z < d / 2 - 2))
    return s


def torso(w, h, d):
    s = full(w, h, d, 6)
    plates(s, 3)
    f = s.Z > d / 2 - 1
    s.paint(f & (s.Y < 0) & (np.floor(s.Y) % 2 == 0) & (np.abs(s.X) > 1) & (np.abs(s.X) < w / 2 - .6), BONE, -.1)
    g = np.abs(s.X) + np.abs(s.Y - h * .2)
    s.paint(f & (g < 3.2), VIOLET)
    s.paint(f & (g < 1.8), VOID)
    s.paint((s.Z < -d / 2 + 1) & (np.abs(s.X) < 1) & (np.floor(s.Y) % 3 != 0), BONE)
    s.cut((np.abs(s.X) < 2) & (s.Y > h / 2 - 1) & (np.abs(s.Z) < d))
    return s


def arm(w, h, d, keep):
    s = full(w, h, d, 7)
    plates(s, 3)
    s.paint((s.Y > h / 2 - 1), BONE, -.08) if h > 6 else None
    s.cut(s.Y < h / 2 - keep)
    return s


def leg(w, h, d):
    s = full(w, h, d, 8)
    plates(s, 3)
    s.paint((s.Z > d / 2 - 1) & (np.abs(s.X) < w / 2 - .9) & (np.abs(s.Y) < 1.1), BONE)
    s.paint((s.Z > d / 2 - 1) & (np.abs(s.X) < 1) & (s.Y > h / 2 - 3) & (s.Y < h / 2 - 1), TEAL)
    s.cut(s.Y < -h / 2 + h * .25)
    return s


def waist(w, h, d, rows):
    s = full(w, h, d, 9)
    s.paint(s.Y > -99, LEATHER, .1)
    s.paint((np.abs(s.X) < 1.1) & (s.Z > 0), VIOLET)
    s.cut(s.Y > -h / 2 + rows)
    return s


def boot(w, h, d, rows):
    s = full(w, h, d, 10)
    plates(s, 3)
    s.paint(s.Y < -h / 2 + 1, RUBBER)
    s.paint((s.Z > d / 2 - 1) & (s.Y > -h / 2 + 1) & (s.Y < -h / 2 + 2) & (np.floor(s.X) % 2 == 0), BONE)
    s.cut(s.Y > -h / 2 + rows)
    return s


def build(assets):
    def save(kind, img):
        p = os.path.join(assets, 'textures', 'entity', 'equipment', kind)
        os.makedirs(p, exist_ok=True)
        Image.fromarray(img).save(os.path.join(p, 'chitin.png'))

    a = np.zeros((32, 64, 4), np.uint8)
    unfold(helmet(8, 8, 8), a, 0, 0)
    unfold(torso(8, 12, 4), a, 16, 16)
    unfold(arm(4, 12, 4, 6), a, 40, 16)
    unfold(boot(4, 12, 4, 6), a, 0, 16)
    a[16:20, 8:12] = a[31, 0]  # sole
    save('humanoid', a)

    a = np.zeros((32, 64, 4), np.uint8)
    unfold(waist(8, 12, 4, 5), a, 16, 16)
    unfold(leg(4, 12, 4), a, 0, 16)
    save('humanoid_leggings', a)

    a = np.zeros((64, 64, 4), np.uint8)
    unfold(helmet(9, 8, 8), a, 0, 0)
    unfold(torso(6, 5, 3), a, 0, 17)
    unfold(waist(6, 2, 3, 2), a, 0, 36)
    for v in (25, 17):
        unfold(arm(2, 5, 3, 3), a, 30, v)
    for v in (24, 17):
        unfold(leg(3, 4, 3), a, 18, v)
    for v in (25, 29):
        unfold(boot(3, 1, 3, 1), a, 0, v)
    save('humanoid_baby', a)

    os.makedirs(os.path.join(assets, 'equipment'), exist_ok=True)
    layer = [{'texture': 'hollowstar:chitin'}]
    with open(os.path.join(assets, 'equipment', 'chitin.json'), 'w') as f:
        json.dump({'layers': {k: layer for k in ('humanoid', 'humanoid_baby', 'humanoid_leggings')}}, f, indent=2)
