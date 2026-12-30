"""Texture for the growths that the game places on mobs without an infected model (client/HostGrowth.java)."""
import os

import numpy as np
from PIL import Image

from flesh import BONE, FLESH, GUM, IRIS, NECRO, PUPIL, TEAL, VEIN, VENOM, WHITE
from rig import Noise


def build(assets):
    n, rng = Noise(5), np.random.default_rng(5)
    out, glow = np.zeros((64, 64, 4), np.uint8), np.zeros((64, 64, 4), np.uint8)

    def patch(x, y, w, h, mat, where=None, bias=0.0):
        i, j = np.meshgrid(np.arange(w), np.arange(h))
        P = np.stack([x + i, y + j, 0 * i], -1).astype(float)
        k = np.ones((h, w), bool) if where is None else where(P, i, j)
        s = mat.base + .85 * mat.noise * n(P, 2.6, 3) + .22 * mat.noise * rng.uniform(-1, 1, (h, w)) + bias
        idx = np.clip((s * len(mat.ramp)).astype(int), 0, len(mat.ramp) - 1)
        out[y:y + h, x:x + w][k] = np.concatenate([mat.ramp[idx], np.full((h, w, 1), 255)], -1).astype(np.uint8)[k]
        glow[y:y + h, x:x + w][k] = out[y:y + h, x:x + w][k] if mat.glow else 0

    # flesh, 32 x 32
    patch(0, 0, 32, 32, FLESH)
    patch(0, 0, 32, 32, NECRO, lambda P, i, j: n(P, 4.5, 1) > .3)
    patch(0, 0, 32, 32, VEIN, lambda P, i, j: np.abs(n(P, 5, 2)) < .11)
    patch(0, 0, 32, 32, TEAL, lambda P, i, j: (np.abs(n(P, 5, 2)) < .03) & (n(P, 7, 4) > .1))
    # bone: bloody root, clean tip
    patch(0, 32, 32, 8, BONE, bias=-.12)
    patch(0, 32, 32, 8, GUM, lambda P, i, j: j / 8 - .5 > .35 * n(P, 1.8, 6))
    patch(0, 40, 32, 12, BONE, bias=.08)
    # glowing sac
    patch(32, 32, 32, 20, VENOM, bias=-.14)
    patch(32, 32, 32, 20, NECRO, lambda P, i, j: np.minimum(np.abs(n(P, 4.5, 1)), np.abs(n(P, 4.5, 2))) < .08)
    # eyeball, laid out like a 4 x 2 x 4 box whose top is the iris
    patch(0, 52, 16, 6, GUM, bias=.12)
    patch(4, 52, 4, 4, IRIS, bias=.1)
    patch(4, 52, 4, 4, WHITE, lambda P, i, j: (i % 3 == 0) & (j % 3 == 0))
    patch(4, 52, 4, 4, PUPIL, lambda P, i, j: (i > 0) & (i < 3) & (j > 0) & (j < 3) & (i == 1))
    folder = os.path.join(assets, 'textures', 'entity')
    Image.fromarray(out).save(os.path.join(folder, 'host_growth.png'), optimize=True)
    Image.fromarray(glow).save(os.path.join(folder, 'host_growth_glow.png'), optimize=True)
