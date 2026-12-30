"""Mod icon: the Hollow Star with something looking out of it."""
import os

import numpy as np
from PIL import Image

from items import FLESH, IRIS, NECRO, PUPIL, VIOLET, WHITE, star
from voxel import Sculpt


def build(assets):
    s = Sculpt(64, 64, 12, 7)
    s.put(np.maximum(star(s, 0, 0, 0, 31, thin=.42), np.abs(s.Z) - 2), VIOLET, .02)
    s.shade(star(s, 0, 0, 0, 24, thin=.42) < 0, .22)
    ring = np.hypot(s.X, s.Y)
    s.put((ring < 14.5 + s.noise(6) * 1.4) & (np.abs(s.Z) < 3), NECRO)
    s.put((ring < 12.6 + s.noise(5, 2) * 1.2) & (np.abs(s.Z) < 4), FLESH)
    lens = np.maximum(np.hypot(s.X, s.Y - 5.4), np.hypot(s.X, s.Y + 5.4)) - 11.6
    s.put((lens < 0) & (s.Z < 5), WHITE)
    s.put((ring < 5.4) & (s.Z < 5), IRIS)
    s.put((np.hypot(s.X * 2.6, s.Y * .9) < 4.6) & (s.Z < 5), PUPIL)
    c = s.colours()
    top = np.zeros((64, 64, 4), np.uint8)
    for z in range(12):
        k = c[:, :, z, 3] > 0
        top[k] = c[:, :, z][k]
    img = top.transpose(1, 0, 2)[::-1]
    y, x = np.mgrid[:64, :64] - 31.5
    r = np.hypot(x, y)
    glow = np.clip(1 - r / 44, 0, 1)[..., None] ** 1.6
    bg = np.array([9, 5, 20]) + glow * np.array([72, 24, 120])
    rng = np.random.default_rng(3)
    for _ in range(70):
        i, j = rng.integers(0, 64, 2)
        bg[i, j] = np.array([200, 180, 255]) * rng.uniform(.3, 1)
    a = img[..., 3:] / 255
    out = (img[..., :3] * a + bg * (1 - a)).clip(0, 255).astype(np.uint8)
    Image.fromarray(out).resize((256, 256), Image.NEAREST).save(os.path.join(assets, 'icon.png'))
