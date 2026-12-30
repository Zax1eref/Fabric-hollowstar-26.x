"""What a hive is built from: flesh, skin, bone, tendrils, sacs and the knots that keep its heart alive."""
import json
import os

import numpy as np
from PIL import Image

from blocks import N, NS, blank, cracks, cube, paint, soft, turned
from items import AMBER, BONE, IRIS, NECRO, PUPIL, VEIN
from voxel import Mat, Sculpt, export

MEAT = Mat('#1a070b #2b0d12 #3f141a #551d22 #6c2a2c #83403a', base=.42, noise=.12)
SINEW = Mat('#4a1a1e #6b2c2c #8a4640 #a5655a', base=.5, noise=.1)
DARK = Mat('#0c0409 #17080d #250d14 #36151c #4a2026', base=.45, noise=.16)
CLOT = Mat('#1d0408 #3d080f #640d17 #8b1620 #b0282c', base=.5, noise=.2)
VESSEL = Mat('#14060c #240a14 #3c0f1c #6a1420 #a31f26 #d23a34', base=.4, noise=.1)  # dark until blood runs through it
DEAD = Mat('#1b1714 #2a2521 #3a342e #4b443c #5d554b #6f665a', base=.45, noise=.18)
RIB = Mat('#4f4038 #75655a #978672 #b3a48c #c9bca2 #dccfb6', base=.6, noise=.1)
STAIN = Mat('#2a1512 #47251d #6a3d2e #8d6350', base=.5, noise=.15)
WOMB = Mat('#2b0a10 #521218 #8a2c22 #bf5a35 #e2935a #f3c48c', base=.5, noise=.16)
BALL = Mat('#8f6f62 #bfa48f #dccbb4 #efe5d2 #fbf5e8', base=.62, noise=.12)
FRAMES, TICKS = 12, 5  # one beat of the heart is 60 ticks
Y, X = np.mgrid[:N, :N] + .5


def beat(c):
    c %= 1
    return np.exp(-((c - .14) / .055) ** 2) + .6 * np.exp(-((c - .36) / .07) ** 2)


def strands(seed, times=2, wild=.5, lean=1):
    """Muscle fibres that run on into the next block. From -1 to 1."""
    return np.sin(2 * np.pi * (Y * times + lean * X) / N + wild * 2 * np.pi * soft(2, seed))


def grain(seed):
    return np.random.default_rng(seed).uniform(-1, 1, (N, N))


def flesh(seed, swell=0.0, mats=(MEAT, DARK, SINEW, VESSEL), veins=.5):
    """Dark and wet, in large shapes. Up close the fibres show, from afar it is one mass. `swell` is how much blood runs through it."""
    meat, dark, sinew, vessel = mats
    s, c, big = strands(seed), cracks(3, seed + 50), soft(2, seed + 3)
    img = blank()
    paint(img, meat, .42 + .09 * s + .16 * big + .03 * grain(seed) + .03 * swell)
    paint(img, dark, .55 + .2 * big, (s < -.8) & (big < .25))
    paint(img, sinew, .3 + .25 * big + .1 * s, (s > .9) & (big > .05))
    edge = c < veins * (1 + .3 * swell)
    paint(img, dark, .5 + .2 * soft(3, seed + 11), np.roll(edge, 1, 0) & ~edge)  # the shadow under the vessel
    paint(img, vessel, .22 + .5 * swell + .1 * soft(4, seed + 11), edge)
    return img


def disc(x, y):
    return np.hypot(X - x, Y - y)


def eye_in(img, open_, x=8, y=8):
    """An eye in the flesh. `open_` from 0 to 1."""
    r = disc(x, y)
    slit = np.abs(Y - y) / max(open_, .001)
    paint(img, DARK, .3 + .12 * grain(3), r < 6.2)
    paint(img, MEAT, .78 - .06 * r, (r < 6.2) & (r > 5) & (Y < y))
    if open_ < .15:
        paint(img, CLOT, np.full((N, N), .2), (np.abs(Y - y - .3 + .09 * (X - x) ** 2 * .25) < .6) & (np.abs(X - x) < 5))
        return img
    see = (r < 4.9) & (slit < 4.6)
    paint(img, BALL, .95 - .09 * r, see)
    paint(img, CLOT, np.full((N, N), .7), see & (r > 3.6) & (grain(8) > .45))
    paint(img, IRIS, .75 - .1 * r + .1 * grain(5), see & (r < 3.2))
    a = np.arctan2(X - x, y - Y)
    paint(img, PUPIL, np.full((N, N), .4), see & (r < 1.3 + .8 * np.abs(np.cos(a * 3.5))))
    return img


def mouth_in(img, open_):
    """A mouth without a face."""
    h = 1.2 + 3.2 * open_
    d = np.abs(Y - 8.3) / h + (np.abs(X - 8) / 6.6) ** 2
    paint(img, MEAT, .74 + .06 * grain(4), d < 1.45)
    paint(img, DARK, np.full((N, N), .12), d < 1)
    tooth = (X.astype(int) % 2 == 0) & (d < 1)
    up = (8.3 - h * (1 - (np.abs(X - 8) / 6.6) ** 2)) + 1 + 1.4 * (X.astype(int) % 4 == 0)
    down = (8.3 + h * (1 - (np.abs(X - 8) / 6.6) ** 2)) - 1 - 1.4 * (X.astype(int) % 4 == 2)
    paint(img, BONE, .85 - .1 * np.abs(Y - 8.3) / h, tooth & ((Y < up) | (Y > down)))
    return img


def skin(seed, swell=0.0):
    """Thin and torn, with cords in it that go on in the next block."""
    img = flesh(seed, swell, veins=.7)
    hole = soft(4, seed + 21) + .45 * soft(8, seed + 22)
    cord = cracks(4, seed + 50) < 1.5
    img[(hole > .12) & ~cord] = 0
    rim = (img[..., 3] > 0) & (hole > -.12) & ~cord
    paint(img, DARK, .5 + .2 * grain(seed), rim)
    return img


def rib_side(stained=False):
    """Old bone. Everything runs along it: marks across it would make it look like a birch."""
    img = blank()
    dice = np.random.default_rng(21)
    fibre, phase = dice.random(N), dice.random(N) * 2 * np.pi
    fibre = .6 * fibre + .2 * np.roll(fibre, 1) + .2 * np.roll(fibre, -1)
    x, y = X.astype(int), Y.astype(int)
    along = fibre[x] - .5 + .16 * np.sin(2 * np.pi * Y / N + phase[x])
    paint(img, RIB, .63 + .34 * along + .1 * soft(2, 6))
    for x0, wide, bend in ((3.2, .55, .4), (9.6, .8, 2.6), (13.4, .45, 4.4)):  # grooves that never end, so nothing repeats from block to block
        d = np.abs(X - x0 - .9 * np.sin(2 * np.pi * Y / N + bend) - .3 * np.sin(4 * np.pi * Y / N + 2 * bend))
        paint(img, RIB, .46 + .2 * along, d < wide + .7)
        paint(img, RIB, .2 + .16 * along, d < wide * .7)
    if stained:
        for column in range(N):  # blood ran down the fibres, on some of them far and on some hardly at all
            top, length = dice.integers(0, N), int(N * dice.random() ** 2.2 * 1.05)
            for k in range(length):
                wet = 1 - k / length
                img[(top + k) % N, column, :3] = STAIN.ramp[int(np.clip(.9 - .75 * wet + .5 * (fibre[column] - .5), 0, .99) * len(STAIN.ramp))]
    return img


def rib_end():
    img = blank()
    r = np.hypot(X - 8, Y - 8) + .6 * soft(4, 15)
    paint(img, RIB, .72 - .035 * r + .08 * soft(3, 8) + .03 * grain(2))  # a knuckle: every bend of a rib shows one
    paint(img, RIB, np.full((N, N), .3), (cracks(3, 5) < .35) & (r < 6))
    return img


def tendril(seed, end):
    """Three cords that hang down. `end` for the last block, where they grow thin and carry a hook."""
    img = blank()
    for i, (x, w, l) in enumerate(((3.6, 1.7, 15.5), (8.3, 2.3, 12.5), (12.6, 1.5, 9))):
        t = Y / N
        mid = x + 1.3 * np.sin(2 * np.pi * (t + i * .37))
        wide = w * (np.clip(1 - Y / l, 0, 1) ** .6 if end else 1)
        d = np.abs(X - mid)
        k = d < wide * .75 + (.0 if end else .15)
        if end:
            k &= Y < l
        ring = (Y.astype(int) + i) % 4 == 0
        paint(img, CLOT if i == 1 else MEAT, .55 - .22 * (d / max(w, .1)) - .2 * ring + .08 * grain(seed + i) - .12 * (X > mid), k)
        if end:
            paint(img, BONE, .8 - .1 * np.abs(Y - l), (np.abs(X - mid) < .75) & (Y >= l - 1.6) & (Y < l + .9))
    return img


def textures(out):
    def save(name, frames):
        path = os.path.join(out, name + '.png')
        frames = frames if isinstance(frames, list) else [frames]
        Image.fromarray(np.vstack(frames)).save(path, optimize=True)
        if len(frames) > 1:
            with open(path + '.mcmeta', 'w') as fp:
                json.dump({'animation': {'frametime': TICKS, 'interpolate': True}}, fp)

    pulse = [min(1, beat(i / FRAMES)) for i in range(FRAMES)]
    for i, seed in enumerate((3, 14, 25)):
        save(f'hive_flesh_{i}', [flesh(seed, p) for p in pulse])
    # open, half closed for a moment, and open again. Slow enough to be noticed only from the corner of an eye
    lids = [1, 1, 1, .9, 1, 1, .95, .55, 0, 0, .3, .8]
    save('hive_flesh_eye', [eye_in(flesh(3, pulse[i]), o) for i, o in enumerate(lids)])
    save('hive_flesh_mouth', [mouth_in(flesh(14, pulse[i]), .35 + .3 * np.sin(i / FRAMES * 2 * np.pi)) for i in range(FRAMES)])
    save('hive_skin', [skin(3, p) for p in pulse])
    save('dead_flesh', flesh(14, 0, (DEAD, DEAD, DEAD, DEAD)))
    save('hive_bone', rib_side())
    save('hive_bone_stained', rib_side(True))
    save('hive_bone_end', rib_end())
    save('hive_tendril', tendril(3, False))
    save('hive_tendril_end', tendril(3, True))


# ---------------------------------------------------------------- the things that stand on it
def sac(full):
    """Something is curled up in it. Empty, only the torn skin is left."""
    s = Sculpt(16, 18, 16, 91)
    for k in range(6):
        a = k * np.pi / 3 + .4
        c, d = np.cos(a), np.sin(a)
        s.put(s.tube([(c * 2, -6, d * 2), (c * 5, -7.6, d * 5), (c * 7.6, -8.7, d * 7.6)], 2, .8), DARK)
    if full:
        body = s.ball(0, -1.2, 0, 6.3, 7.4, 6.1)
        s.put(body, WOMB)
        s.shade((s.m == WOMB.id) & (s.Y > 3), .12)
        # what sleeps in it shows through as a shadow: a back, a head, and limbs drawn in
        shadow = np.minimum.reduce([s.tube([(-2.5, -5, 5), (2.8, -3.4, 5), (3.2, 1.5, 5), (-.5, 3.4, 5)], 1.5, 1.7), s.ball(-1.6, 2.6, 5, 2.3), s.tube([(-1.5, -.6, 5), (.6, -1.6, 5), (-1.8, -2.8, 5)], .8, .6)])
        for turn in (lambda: (s.X, s.Z), lambda: (-s.X, -s.Z)):
            x, z = turn()
            d = np.minimum.reduce([np.hypot(np.hypot(x - 1.6, s.Y + 1) - 3.2, 0) - 1.1, np.hypot(x + 1.6, s.Y - 2.4) - 2.1])
            s.paint((d < 0) & (z > 1.5) & (body < 0), CLOT, -.1)
        s.paint((np.abs(s.noise(4, 3)) < .1) & (body < 0), CLOT)
        s.put(s.ball(0, 6, 0, 2.2, 1.6, 2.2), MEAT, .1)
        for k in range(5):
            a = k * 2 * np.pi / 5
            c, d = np.cos(a), np.sin(a)
            s.put(s.tube([(c * 1, 6.4, d * 1), (c * 5, 3.4, d * 5), (c * 6.7, -1.5, d * 6.6), (c * 5.4, -6.5, d * 5.4)], .8, .9), MEAT)
        return s
    s.put(s.ball(0, -7, 0, 6, 2, 5.8), DARK)
    for k in range(6):
        a = k * np.pi / 3 + .1
        c, d = np.cos(a), np.sin(a)
        h = (3.5, .5, 5, -1, 2.5, 1)[k]
        s.put(s.tube([(c * 4.6, -7, d * 4.6), (c * 6.4, -3, d * 6.4), (c * 6.8, h * .5, d * 6.8), (c * (7.6 if k % 2 else 5.2), h + 1, d * (7.6 if k % 2 else 5.2))], 1.5, .7), WOMB, -.12)
    s.put(s.ball(0, -5.8, 0, 4.2, .9, 4), CLOT, .1)
    return s


def knot(open_):
    """Cords from every side are tied together here, round an eye. While one of these lives, so does the heart."""
    s = Sculpt(18, 18, 18, 17)
    n = 9
    for k in range(n):
        a = k * 2 * np.pi / n
        c, d = np.cos(a), np.sin(a)
        e = 1.1 * (k % 2)
        s.put(s.tube([(c * 8.4, -8.6, d * 8.4), (c * 6.6, -5 - e, d * 6.6), (c * 5.4, .5, d * 5.4), (c * 2.4, 5.4 + e, d * 2.4)], 1.7, 1.3), MEAT if k % 3 else CLOT, .04)
    s.put(s.ball(0, -.6, 0, 5.6, 5.8, 5.6) + s.noise(3, 4) * .7, MEAT)
    s.shade((s.m == MEAT.id) & (s.noise(3, 6) > .2), -.12)
    s.paint((np.abs(s.noise(3.6, 8)) < .1), VEIN)
    s.put(s.ball(0, 6, 0, 3, 2, 3), DARK)
    for k in range(5):  # nerve endings
        a = k * 2 * np.pi / 5 + .5
        c, d = np.cos(a), np.sin(a)
        s.put(s.tube([(c * 1.5, 6, d * 1.5), (c * 2.6, 7.4, d * 2.6), (c * 4.6, 8.4 - (k % 2), d * 4.6)], .8, .5), BONE)
    for x, z in ((0, 1), (0, -1), (1, 0), (-1, 0)):  # it looks to every side
        if open_:
            s.eye(x * 5.2, -.4, z * 5.2, 2.6, IRIS, BALL, PUPIL, lid=DARK, look=(x, .1, z))
        else:
            s.put(s.ball(x * 5, -.4, z * 5, 2.7), DARK, .1)
            s.paint((np.abs(s.Y + .4) < .5) & (np.hypot(s.X - x * 7, s.Z - z * 7) < 2.6), CLOT)
    return s


def post(r, texture):
    """A round bone. It is a little longer than its block, so that it goes on round a corner."""
    def box(x, z, long):
        a, b = [8 - x, -long, 8 - z], [8 + x, 16 + long, 8 + z]
        x, z = min(x, 8), min(z, 8)
        u = {'north': [8 - x, 0, 8 + x, 16], 'south': [8 - x, 0, 8 + x, 16], 'west': [8 - z, 0, 8 + z, 16], 'east': [8 - z, 0, 8 + z, 16]}
        faces = {f: {'uv': uv, 'texture': '#side'} for f, uv in u.items()}
        faces |= {f: {'uv': [8 - x, 8 - z, 8 + x, 8 + z], 'texture': '#end'} for f in ('up', 'down')}
        return {'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'faces': faces}
    return {'parent': 'minecraft:block/block', 'textures': {'particle': f'{NS}:block/{texture}', 'side': f'{NS}:block/{texture}', 'end': f'{NS}:block/hive_bone_end'},
            'elements': [box(r, r * .5, 0), box(r * .5, r, 0), box(r * .8, r * .8, 0), box(r * .72, r * .72, min(r, 9))]}


def build(assets, write):
    textures(os.path.join(assets, 'textures', 'block'))
    counts = [export(sac(f), f'hive_sac_{n}', assets, None, False, kind='block') for n, f in ((0, False), (1, True))]
    counts += [export(knot(o), f'hive_knot_{int(o)}', assets, None, True, kind='block') for o in (False, True)]

    plain = lambda t: {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/{t}'}}  # noqa: E731
    for t in ('hive_flesh_0', 'hive_flesh_1', 'hive_flesh_2', 'dead_flesh'):
        write(f'models/block/{t}', plain(t))
    for t in ('eye', 'mouth'):  # only on the sides, so that they are upright
        write(f'models/block/hive_flesh_{t}', {'parent': 'minecraft:block/cube', 'textures': {
            'particle': f'{NS}:block/hive_flesh_0', **{f: f'{NS}:block/hive_flesh_{i % 3}' for i, f in enumerate(('down', 'up', 'south', 'west', 'east'))}, 'north': f'{NS}:block/hive_flesh_{t}'}})
    variants = [{**v, 'weight': 6} for i in range(3) for v in turned(f'hive_flesh_{i}')]
    variants += [{**v, 'weight': 3} for t in ('eye', 'mouth') for v in turned(f'hive_flesh_{t}', True)]
    write('blockstates/hive_flesh', {'variants': {'': variants}})
    write('blockstates/dead_flesh', {'variants': {'': turned('dead_flesh')}})

    sizes = {0: ('hive_bone_thin', 4.5), 1: ('hive_bone', 7), 2: ('hive_bone_thick', 10.5)}
    for name, size in sizes.values():
        for side in ('', '_stained'):
            write(f'models/block/{name}{side}', post(size, f'hive_bone{side}'))
    axes = {'y': {}, 'z': {'x': 90}, 'x': {'x': 90, 'y': 90}}
    write('blockstates/hive_bone', {'variants': {f'axis={a},size={i}': [
        {'model': f'{NS}:block/{name}{side}', **turn, 'weight': w} for side, w in (('', 5), ('_stained', 2))] for a, turn in axes.items() for i, (name, _) in sizes.items()}})

    side = {'uv': [0, 0, 16, 16], 'texture': '#skin'}
    write('models/block/hive_skin', {'ambientocclusion': False, 'textures': {'particle': f'{NS}:block/hive_skin', 'skin': f'{NS}:block/hive_skin'},
                                     'elements': [{'from': [0, 0, .2], 'to': [16, 16, .2], 'faces': {'north': dict(side), 'south': dict(side)}}]})
    turns = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}
    write('blockstates/hive_skin', {'multipart': [{'when': {f: 'true'}, 'apply': {'model': f'{NS}:block/hive_skin', **t}} for f, t in turns.items()]})

    for t in ('hive_tendril', 'hive_tendril_end'):
        write(f'models/block/{t}', {'parent': 'minecraft:block/cross', 'textures': {'cross': f'{NS}:block/{t}'}})
    write('blockstates/hive_tendril', {'variants': {'end=false': {'model': f'{NS}:block/hive_tendril'}, 'end=true': {'model': f'{NS}:block/hive_tendril_end'}}})

    write('blockstates/hive_sac', {'variants': {f'full={str(bool(f)).lower()}': turned(f'hive_sac_{f}', True) for f in (0, 1)}})
    write('blockstates/hive_knot', {'variants': {f'awake={str(bool(f)).lower()}': turned(f'hive_knot_{f}', True) for f in (0, 1)}})
    for name, model in (('hive_flesh', 'hive_flesh_0'), ('dead_flesh', 'dead_flesh'), ('hive_bone', 'hive_bone'), ('hive_sac', 'hive_sac_1'), ('hive_knot', 'hive_knot_1')):
        write(f'items/{name}', {'model': {'type': 'minecraft:model', 'model': f'{NS}:block/{model}'}})
    for name, t in (('hive_skin', 'hive_skin'), ('hive_tendril', 'hive_tendril_end')):
        write(f'models/item/{name}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:block/{t}'}})
        write(f'items/{name}', {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/{name}'}})
    return counts
