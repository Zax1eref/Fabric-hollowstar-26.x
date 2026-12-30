"""Everything a fallen star leaves on the ground: rock, core, burnt soil and eggs."""
import json
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'item_models'))
from items import BONE, FIRE, FLESH, IRIS_T, NECRO, PUPIL, ROCK, TEAL, VEIN, VIOLET, VOID, WHITE, small  # noqa: E402
from voxel import Mat, Sculpt, export  # noqa: E402

NS = 'hollowstar'
SOIL = Mat('#0b0908 #15100d #1f1813 #2b2119 #3a2d22 #4d3d2f', noise=.3)
SHELL = Mat('#2a1226 #46203a #6b334c #8f4c5c #b06d6f #cf9584', base=.42)
N = 16


# ---------------------------------------------------------------- textures that tile
def soft(cells, seed):
    """Smooth noise from -1 to 1 that wraps around the edges of the texture."""
    lat = np.random.default_rng(seed).random((cells, cells))
    t = (np.arange(N) + .5) * cells / N
    i, f = t.astype(int), t % 1
    f = f * f * (3 - 2 * f)
    a = lat[i % cells] * (1 - f)[:, None] + lat[(i + 1) % cells] * f[:, None]
    return (a[:, i % cells] * (1 - f) + a[:, (i + 1) % cells] * f) * 2 - 1


def cracks(count, seed):
    """Distance to the borders between random cells, wrapping around."""
    r = np.random.default_rng(seed)
    p = r.random((count, 2)) * N
    y, x = np.mgrid[:N, :N] + .5
    q = np.concatenate([p + [dx * N, dy * N] for dx in (-1, 0, 1) for dy in (-1, 0, 1)])
    x, y = x + 1.4 * soft(4, seed + 1), y + 1.4 * soft(4, seed + 2)
    d = np.sort(np.hypot(x[..., None] - q[:, 0], y[..., None] - q[:, 1]), -1)
    return d[..., 1] - d[..., 0]


def paint(img, mat, v, where=None):
    i = np.clip((v * len(mat.ramp)).astype(int), 0, len(mat.ramp) - 1)
    k = np.ones((N, N), bool) if where is None else where
    img[k, :3] = mat.ramp[i][k]
    img[k, 3] = 255


def blank():
    return np.zeros((N, N, 4), np.uint8)


def rock(seed=3):
    """Dark chunks with light upper edges, so that it reads as stone and not as noise."""
    c = cracks(7, seed)
    v = .42 + .16 * soft(5, seed + 4) + .12 * np.random.default_rng(seed).uniform(-1, 1, (N, N))
    edge = c < 1.1
    lit = np.roll(edge, 1, 0) & ~edge
    img = blank()
    paint(img, ROCK, v - .34 * edge + .24 * lit)
    return img, c


def textures(out):
    os.makedirs(out, exist_ok=True)

    def save(name, img, frames=None):
        path = os.path.join(out, name + '.png')
        if frames is None:
            Image.fromarray(img).save(path, optimize=True)
            return
        strip = []
        for t in range(frames):
            k = .82 + .18 * np.cos(t / frames * 2 * np.pi)
            f = img.astype(float)
            f[..., :3] = np.clip(f[..., :3] * k, 0, 255)
            strip.append(f.astype(np.uint8))
        Image.fromarray(np.vstack(strip)).save(path, optimize=True)
        with open(path + '.mcmeta', 'w') as fp:
            json.dump({'animation': {'frametime': 6, 'interpolate': True}}, fp)

    img, c = rock()
    # what is left of the glow once it is cold: a few grains of the star's own light
    grain = (np.random.default_rng(8).random((N, N)) > .975) & (c > 1.4)
    paint(img, VIOLET, np.full((N, N), .5), grain)
    save('meteorite_rock', img)
    for heat, (width, warm) in enumerate(((.55, .12), (.95, .36), (1.35, .5)), 1):
        g = blank()
        v = warm + .42 * np.clip(1 - c / width, 0, 1) + .08 * soft(4, 9)
        paint(g, FIRE, v, c < width)
        if heat > 1:  # the rock beside the cracks glows too
            rim = (c >= width) & (c < width + .7) & (soft(5, 14) > .1)
            paint(g, FIRE, np.zeros((N, N)), rim)
        save(f'meteorite_heat_{heat}', g, 8)

    img, c = rock(21)
    y, x = np.mgrid[:N, :N] - 7.5
    r = np.hypot(x, y) + 1.1 * soft(5, 33)
    paint(img, VOID, .5 + .3 * soft(4, 5), r < 6.2)
    save('meteorite_core', img)
    g = blank()
    a = np.arctan2(y, x)
    facet = np.abs(((a / (2 * np.pi) * 7 + .18 * r) % 1) - .5) * 2  # crystals growing towards the middle
    paint(g, VIOLET, .95 - .11 * r + .28 * (facet - .5), (r < 5.4) & (facet > .26 - .06 * (5 - r)))
    paint(g, VIOLET, np.full((N, N), .3), (c < .5) & (r > 6.4))
    save('meteorite_core_glow', g, 12)

    img = blank()
    v = .46 + .24 * soft(4, 41) + .2 * np.random.default_rng(42).uniform(-1, 1, (N, N))
    paint(img, SOIL, v - .3 * (cracks(6, 44) < .7))
    ash = np.random.default_rng(43).random((N, N)) > .955
    paint(img, ROCK, np.full((N, N), .8), ash)
    save('scorched_earth', img)


# ---------------------------------------------------------------- the egg
def egg(hatch):
    """0 closed, 1 light in the seams, 2 open and waiting."""
    s = Sculpt(16, 18, 16, 61)
    for k in range(7):  # roots
        a = k * 2 * np.pi / 7 + .3
        c, d = np.cos(a), np.sin(a)
        s.put(s.tube([(c * 2.5, -5, d * 2.5), (c * 5, -7.2, d * 5), (c * 7.4, -8.6, d * 7.4)], 1.7, .8), NECRO)
    s.put(s.ball(0, -9, 0, 5.8, 2, 5.8) + s.noise(3, 5) * .5, VEIN, .1)
    s.put(s.ball(5.1, -6.7, 3.6, 2.1, 2.7, 2.1), SHELL, .05)  # one that never grew
    s.put(s.ball(-4.6, -7.1, -4.6, 1.8, 2.3, 1.8), SHELL, -.05)
    wide = 5.1 + .25 * hatch
    body = s.ball(0, -1.4, 0, wide, 7.6, wide)
    s.put(body, SHELL)
    s.shade((s.m == SHELL.id) & (s.noise(2.6, 3) > .3), -.14)
    edge, _ = s.cells(0, -1.4, 0, 6, 16)
    s.paint((edge < .45) & (body < 0) & (s.Y < 3.2 - hatch), VEIN, .12)
    if hatch:
        s.paint((edge < .3) & (body < 0) & (s.Y < 2.4) & (s.noise(4, 11) > .55 - .4 * hatch), TEAL)
    a = np.arctan2(s.Z, s.X)
    seam = np.abs(np.sin(2 * a)) * np.hypot(s.X, s.Z)  # four lips
    if hatch < 2:
        lip = s.ball(0, 4.4, 0, 2.6, 2.2, 2.6)
        s.put(lip, FLESH, .1)
        s.paint((seam < .95) & (s.Y > (2.6 if hatch else 3.6)) & (np.minimum(body, lip) < 0), TEAL if hatch else VEIN)
        return s
    s.cut(np.maximum(s.ball(0, 3, 0, 3.7, 6.4, 3.7), -s.Y - 2.6))
    s.cut(s.Y > 4.6)
    s.put(np.maximum(s.ball(0, -2.4, 0, 3.6, 1.4, 3.6), s.ball(0, -2, 0, 4, 4, 4)), TEAL, .05)  # glowing broth
    s.put(s.tube([(-2.4, -1.4, .4), (-.6, .7, -1.2), (1.6, .9, .6), (.4, 1.6, 2)], 1.1, 1.5), FLESH, .16)  # and the one inside
    for x, z in ((-.4, 3.2), (1.2, 3.1)):
        s.put(s.ball(x, 2.2, z, .7), IRIS_T, .3)
    for k in range(4):  # lips folded back
        b = k * np.pi / 2 + np.pi / 4
        c, d = np.cos(b), np.sin(b)
        s.put(s.tube([(c * 4.3, 2.2, d * 4.3), (c * 5.2, 5, d * 5.2), (c * 7, 5.6, d * 7)], 1.7, .8), SHELL, .1)
        s.put(s.tube([(c * 3.6, 3, d * 3.6), (c * 4.6, 5.8, d * 4.6), (c * 6.5, 6.3, d * 6.5)], .9, .5), FLESH, .15)
        s.put(s.cap((c * 6.8, 5.8, d * 6.8), (c * 7.4, 7.6, d * 7.4), .7, .4), BONE)
    return s


# ---------------------------------------------------------------- models, block states and item models
def cube(rock_texture, *glow):
    sides = ('down', 'up', 'north', 'south', 'west', 'east')

    def element(texture, **more):
        return {'from': [0, 0, 0], 'to': [16, 16, 16], **more,
                'faces': {f: {'uv': [0, 0, 16, 16], 'texture': texture, 'cullface': f} for f in sides}}
    textures = {'particle': f'{NS}:block/{rock_texture}', 'rock': f'{NS}:block/{rock_texture}'}
    elements = [element('#rock')]
    for i, (name, light) in enumerate(glow):
        textures[f'glow{i}'] = f'{NS}:block/{name}'
        elements.append(element(f'#glow{i}', light_emission=light))
    return {'parent': 'minecraft:block/block', 'textures': textures, 'elements': elements}


def turned(model, flat=False):
    turns = [(0, y) for y in (0, 90, 180, 270)] if flat else [(x, y) for x in (0, 90, 180, 270) for y in (0, 90, 180, 270)]
    out = []
    for x, y in turns:
        v = {'model': f'{NS}:block/{model}'}
        if x:
            v['x'] = x
        if y:
            v['y'] = y
        out.append(v)
    return out


def build(assets):
    def write(path, data):
        path = os.path.join(assets, path + '.json')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'w') as f:
            json.dump(data, f, indent=2)
            f.write('\n')

    textures(os.path.join(assets, 'textures', 'block'))
    quads = [export(egg(h), f'parasite_egg_{h}', assets, None, h > 0, kind='block') for h in range(3)]
    heat = {1: 7, 2: 12, 3: 15}
    for h in range(4):
        warm = [(f'meteorite_heat_{h}', heat[h])] if h else []
        write(f'models/block/meteorite_rock_{h}', cube('meteorite_rock', *warm))
        write(f'models/block/meteorite_core_{h}', cube('meteorite_core', *warm, ('meteorite_core_glow', 15)))
    write('models/block/scorched_earth', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/scorched_earth'}})

    write('blockstates/meteorite_rock', {'variants': {f'heat={h}': turned(f'meteorite_rock_{h}') for h in range(4)}})
    write('blockstates/meteorite_core', {'variants': {f'heat={h}': turned(f'meteorite_core_{h}', True) for h in range(4)}})
    write('blockstates/scorched_earth', {'variants': {'': turned('scorched_earth')}})
    write('blockstates/parasite_egg', {'variants': {f'hatch={h}': turned(f'parasite_egg_{h}', True) for h in range(3)}})
    for name, model in (('meteorite_rock', 'meteorite_rock_0'), ('meteorite_core', 'meteorite_core_0'), ('scorched_earth', 'scorched_earth'), ('parasite_egg', 'parasite_egg_1')):
        write(f'items/{name}', {'model': {'type': 'minecraft:model', 'model': f'{NS}:block/{model}'}})
    import hive
    return quads + hive.build(assets, write)
