"""Pictures of the mod's own particles: blood, flies, dark breath, eyes that open in the air, faces that scream and the
marks of claws. Called by build.py."""
import json
import os

import numpy as np
from PIL import Image

from marks import cloud, ramp

BLOOD = '#2a0408 #4c0910 #7a1119 #a31c22 #c8393a'


def grid(n):
    y, x = (np.mgrid[0:n, 0:n] + .5) / n * 2 - 1
    return x, y, np.hypot(x, y)


def empty(n):
    return np.zeros((n, n, 4))


def put(out, where, colour, alpha=255):
    out[where] = (*ramp(colour)[0], alpha)


def blood(i):
    """A drop. The last three are what is left of it on the ground."""
    n = 8 if i < 4 else 16
    x, y, r = grid(n)
    rng = np.random.default_rng(60 + i)
    out = empty(n)
    if i < 4:
        s = (.34, .5, .62, .42)[i]
        body = np.hypot(x * (1.25 if i % 2 else 1), y * .85) < s
        c = ramp(BLOOD)
        out[body, :3] = c[2]
        out[body & (y > .1), :3] = c[1]
        out[body & (x < 0) & (y < 0), :3] = c[4 if i % 2 else 3]
        out[body, 3] = 255
        return out
    v = cloud(rng, 16, 8, 4)
    edge = .5 + .45 * v
    put(out, r < edge, BLOOD.split()[2])
    put(out, r < edge * .75, BLOOD.split()[1])
    put(out, (r < edge * .6) & (v > .6), BLOOD.split()[3])
    for _ in range(5):
        q = rng.random() * 6.3
        put(out, np.hypot(x - .8 * np.cos(q), y - .8 * np.sin(q)) < .13, BLOOD.split()[2])
    return out


def fly(i):
    out = empty(8)
    put(out, np.s_[3:5, 3:5], '#0a0708')
    put(out, np.s_[3, 3], '#3c1216')
    wing = ((2, 2), (2, 5)) if i % 2 == 0 else ((3, 1), (3, 6))
    for y, x in wing:
        put(out, np.s_[y, x], '#8d8488', 150)
    return out


def shade(i):
    """Breath without light. Thins out."""
    rng = np.random.default_rng(80)
    x, y, r = grid(32)
    v = np.roll(cloud(rng, 32, 16, 8, 4), i * 3, 0)
    out = empty(32)
    out[..., :3] = ramp('#0a0406 #14080b #200c10')[np.clip((v * 3).astype(int), 0, 2)]
    out[..., 3] = np.clip((.94 - r) * 1.5 * (v - .12 * i), 0, .8) * 255
    return out


def eye(i):
    """Closed, half open, open, looks left, looks right, half open, closed."""
    open_ = (.12, .5, .95, 1, 1, 1, .5, .12)[i]
    look = (0, 0, 0, -.22, -.22, .22, 0, 0)[i]
    x, y, r = grid(16)
    out = empty(16)
    lid = .62 * np.clip(1 - x * x, 0, 1)
    put(out, np.abs(y) < lid * open_ + .16, '#2a070c')
    white = np.abs(y) < lid * open_ - .02
    put(out, white, '#d9cbb6')
    put(out, white & (np.abs(x) > .62), '#8f2a2a')
    iris = np.hypot(x - look, y) < .4
    put(out, white & iris, '#a8340f')
    put(out, white & iris & (np.hypot(x - look, y) > .27), '#5c130a')
    put(out, white & (np.abs(x - look) < .13) & (np.abs(y) < .36), '#060203')
    return out


def wail(i):
    """A face that screams itself to pieces."""
    n = 32
    rng = np.random.default_rng(90)
    x, y, r = grid(n)
    k = i / 6
    out = empty(n)
    face = np.hypot(x / (.62 + .1 * k), (y + .06) / (.8 + .16 * k)) < 1
    v = cloud(rng, n, 8, 4)
    c = ramp('#57444a #8f777a #bfa7a2 #ddcdc2')
    tone = np.clip((.95 - .55 * np.abs(x) - .2 * np.abs(y) + .35 * (v - .5)) * 4, 0, 3).astype(int)
    out[face, :3] = c[tone[face]]
    out[face, 3] = 255
    for s in (-1, 1):
        droop = np.hypot((x - s * .3) / .2, (y + .24 - .1 * np.abs(x - s * .3)) / (.17 + .13 * k)) < 1
        put(out, droop, '#080304')
        put(out, (np.abs(x - s * .3) < .05) & (y > -.1) & (y < .25 + .4 * k), '#3d0a10')
    mouth = np.hypot(x / (.24 + .06 * k), (y - .38) / (.14 + .36 * k)) < 1
    put(out, mouth, '#060203')
    gone = v < k * 1.05 - .12
    out[gone, 3] = 0
    out[..., 3] *= 1 - .35 * k
    return out


def rake(i):
    """Four claws went through here."""
    n = 32
    x, y, r = grid(n)
    a, b = (x + y) * .7071, (y - x) * .7071
    out = empty(n)
    grown = min(1, (i + 1) / 3)
    fade = 1 if i < 3 else 1 - (i - 2) * .3
    for j, off in enumerate((-.45, -.15, .15, .45)):
        l = .8 - .25 * abs(off)
        bend = b - off - .16 * (a * a)
        w = .075 * np.sqrt(np.clip(1 - (a / l) ** 2, 0, 1))
        on = (np.abs(bend) < w) & (a < -l + 2 * l * grown)
        put(out, on, '#6e0f17', 255 * fade)
        put(out, on & (np.abs(bend) < w * .45), '#d8b9a8' if i < 2 else '#a31c22', 255 * fade)
    return out


FIRE = '#1a1210 #5a1c0e #a83412 #e2701a #f7b53a #fff0b0'


def flame(i):
    """A lump of burning fuel: nearly white at the nozzle, torn to orange tongues, and rags of soot at the end."""
    x, y, r = grid(16)
    rng = np.random.default_rng(300 + i)
    v = cloud(rng, 16, 5, 3)
    age = i / 8
    size = (.42, .55, .66, .76, .84, .88, .86, .8, .7)[i]
    heat = (1.3 - age * 1.12) - r / size * .5 + (v - .5) * (.5 + .4 * age)
    whole = r + (v - .5) * (.35 + .75 * age) < size
    out = empty(16)
    c = ramp(FIRE)
    steps = np.clip((heat * 5.6).astype(int), 0, 5)
    out[whole, :3] = c[steps][whole]
    out[whole, 3] = 255
    torn = v > .74 - .24 * age
    out[torn & (steps < 2), 3] = 0
    if i > 5:  # only smoke is left
        out[..., 3] *= (.8, .6, .4)[i - 6]
    return out


MOTES = {'blood': (blood, 7), 'flies': (fly, 2), 'shade': (shade, 6), 'eye': (eye, 8), 'wail': (wail, 7), 'rake': (rake, 6), 'flame': (flame, 9)}


def build(assets):
    pictures = os.path.join(assets, 'textures', 'particle')
    lists = os.path.join(assets, 'particles')
    os.makedirs(pictures, exist_ok=True)
    os.makedirs(lists, exist_ok=True)
    for name, (make, n) in MOTES.items():
        for i in range(n):
            Image.fromarray(np.clip(make(i), 0, 255).astype(np.uint8)).save(os.path.join(pictures, f'{name}_{i}.png'))
        with open(os.path.join(lists, name + '.json'), 'w', newline='\n') as f:
            json.dump({'textures': [f'hollowstar:{name}_{i}' for i in range(n)]}, f, indent=2)
            f.write('\n')
