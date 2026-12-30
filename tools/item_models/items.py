"""All Hollow Star item sculpts. Every sculpt faces +Z, with +Y up."""
import numpy as np

from voxel import Mat, Sculpt

FLESH = Mat('#2a0a1c #4a1028 #741a35 #9c2b44 #c24a58 #e07a78 #f5b3a6')
NECRO = Mat('#140716 #26102c #3d1a42 #5a2858 #7d3b70 #a8568c')
VEIN = Mat('#1b0826 #34104a #55217a #7a3aa6', noise=.1)
BONE = Mat('#4b3a3f #7a6660 #a8957f #cdbd9c #e9dfc0 #fbf6e0', base=.6)
CHITIN = Mat('#07060f #110f20 #1c1935 #2b264f #3d3a70 #56609c #86b4cc', noise=.12, curve=1.2)
TEAL = Mat('#0b4a55 #11808a #1fc2b8 #6ff5dc #dcfff4', glow=14, base=.55, light=.15, curve=.5)
VIOLET = Mat('#3b0f7a #6a1fc0 #a24bf0 #d694ff #fbe6ff', glow=15, base=.55, light=.12, curve=.5)
VENOM = Mat('#2c3a08 #56700d #8fb016 #c9e03a #f4fb9a', glow=9, base=.5, noise=.2)
AMBER = Mat('#7a2b05 #c9580a #ff9a1f #ffd05a #fff3b8', glow=13, base=.55, light=.15, curve=.5)
FIRE = Mat('#a32203 #e2520a #ff8f1c #ffd257 #fff6c8', glow=15, base=.6, light=.1, curve=.4)
WHITE = Mat('#a08c80 #d3c3ae #efe3cf #fffaf0', noise=.08, base=.7)
IRIS = Mat('#7a2b05 #d8690c #ffb52e #ffe27a', glow=12, base=.5, noise=.3)
IRIS_T = Mat('#0b4a55 #14a09c #5cf0d6', glow=13, base=.55, noise=.3)
PUPIL = Mat('#050208 #0a0512', noise=0)
VOID = Mat('#030106 #08040f #100a1e #1c1233', noise=.1, base=.35)
STEEL = Mat('#23262e #3d434f #626b79 #8f99a6 #bcc5cd #eef4f5', noise=.08, base=.55)
ALIEN = Mat('#0a0d1c #131a36 #1f3060 #2f5284 #4a88ac #8ad4dc #dafff6', noise=.12, base=.42, curve=1.1)
ROCK = Mat('#0e0c12 #1c1922 #2c2833 #3f3a47 #57505e #7a7180', noise=.28)
LEATHER = Mat('#150a10 #27121b #3c1c26 #572a33 #7a4344', noise=.2)
PAPER = Mat('#8f7f62 #bfae86 #e0d2a8 #f6eed0', noise=.12, base=.65)
RUBBER = Mat('#0b0c0f #16181d #23262d #343942 #4d5560 #6d7784', noise=.08)
OLIVE = Mat('#1a1d12 #2c3220 #434c2f #5e6a41 #7f8c58 #a9b67d', noise=.14, base=.52)
RED = Mat('#2b0808 #4f0f0f #7d1a16 #ad2c1f #d9502f #f79a62', noise=.1, base=.52)
BRASS = Mat('#3a2208 #6b430f #a3701d #d3a037 #f5dc86', noise=.1, base=.52)
BLOOD = Mat('#3a0616 #6a0d22 #9c1a30 #cf3b48', glow=4, base=.5, noise=.25)
BLUE = Mat('#10276a #1c4fb0 #3a8cf0 #8fd0ff #e0f6ff', glow=10, base=.5, noise=.25)
GOLD = Mat('#8a5a08 #d09a1a #ffd84a #fff2a8', glow=10, base=.55, noise=.25)
LABEL = Mat('#b9b4a8 #dedacd #f7f4ea', noise=.05, base=.75)
GLASS = Mat('#8fc4d8 #bfe6f2 #f2fdff', alpha=70, noise=.05, base=.5, curve=1.6)
GLASS_T = Mat('#2f9c98 #7fe6d6 #e6fffa', alpha=80, noise=.05, base=.5, curve=1.6)


# ---------------------------------------------------------------- how items are held
def small(n, gui=(20, -30, 0), fit=1.12, gy=0):
    k = 16 / n
    return {
        'gui': {'rotation': list(gui), 'translation': [0, gy, 0], 'scale': [round(k / fit, 3)] * 3},
        'ground': {'translation': [0, 2, 0], 'scale': [round(k * .5, 3)] * 3},
        'fixed': {'rotation': [0, 180, 0], 'scale': [round(k * .9, 3)] * 3},
        'on_shelf': {'rotation': [0, 0, 0], 'scale': [round(k * .9, 3)] * 3},
        # in third person the model's +Y points forwards and +Z upwards, so tip it back upright
        'thirdperson_righthand': {'rotation': [75, 180, 0], 'translation': [0, 3, 1.5], 'scale': [round(k * .42, 3)] * 3},
        'firstperson_righthand': {'rotation': [0, -32, 0], 'translation': [.6, 3.6, .6], 'scale': [round(k * .42, 3)] * 3},
    }


def held(n, grip, size=1.0, gui=(0, -25, -45), fit=1.25, gt=(0, 0), edge=-1):
    """Upright tools: tip up, held `grip` voxels below the middle. edge=1 when the cutting edge is on the +X side."""
    k = 16 / n * size
    lift = grip * k * .85
    return {
        'gui': {'rotation': list(gui), 'translation': [gt[0], gt[1], 0], 'scale': [round(16 / n * 1.41 / fit, 3)] * 3},
        'ground': {'translation': [0, 2, 0], 'scale': [round(k * .5, 3)] * 3},
        'fixed': {'rotation': [0, 180, 45], 'scale': [round(16 / n * 1.2, 3)] * 3},
        'on_shelf': {'rotation': [0, 0, -45], 'scale': [round(16 / n * 1.2, 3)] * 3},
        'thirdperson_righthand': {'rotation': [0, 90 * edge, -10 * edge], 'translation': [0, round(lift, 2), .5], 'scale': [round(k * .85, 3)] * 3},
        'firstperson_righthand': {'rotation': [0, 90 * edge, 20 * edge], 'translation': [1.13, round(lift * .72 + .6, 2), 1.13], 'scale': [round(k * .68, 3)] * 3},
    }


ITEMS = {}


def item(name, pulse=False):
    def reg(fn):
        ITEMS[name] = (fn, pulse)
        return fn
    return reg


def star(s, x, y, z, r, points=8, thin=.34):
    """Eight-pointed star in the XY plane: the Hollow Star emblem."""
    a = np.arctan2(s.Y - y, s.X - x)
    d = np.hypot(s.X - x, s.Y - y)
    w = np.abs(((a / (2 * np.pi / points)) + .5) % 1 - .5) * 2  # 0 on a ray, 1 between rays
    longer = np.where(np.round(a / (np.pi / 4)).astype(int) % 2 == 0, 1.0, .68)
    return d - r * longer * np.clip(1 - w * (1 - thin) * 1.35, thin * .8, 1)


# ---------------------------------------------------------------- parasite materials
@item('infected_tissue')
def infected_tissue():
    s = Sculpt(20, 18, 18, 3)
    n = s.noise(4.5)
    d = np.minimum.reduce([s.ball(-2, -2, 0, 6.8, 5, 6), s.ball(3.5, -.5, 0, 5, 5.2, 5), s.ball(-1, 3, -1, 4.4, 4, 4.2), s.ball(5, -4, 2, 3.6, 3, 3.4)])
    k = s.put(d + n * 1.5, FLESH)
    s.paint(np.abs(s.noise(5, 3)) - .10, VEIN)
    s.paint(s.noise(4, 5) - .42 < -.95, NECRO)
    for x, y, z, r in ((-6, .5, 3.6, 1.5), (1, 4.8, 2.3, 1.3), (6.5, 1.5, 3.4, 1.4), (-2, -5, 5, 1.2)):
        s.put(s.ball(x, y, z, r), TEAL)
    s.eye(.2, -.4, 5.2, 3.3, IRIS, WHITE, PUPIL, lid=FLESH, look=(.05, .1, 1))
    for x, b in ((-7, -8.5), (2, -8.8), (7.5, -8)):
        s.put(s.tube([(x * .8, -3, 1), (x, -6, 2), (x * 1.05, b, 1.2)], 1.3, .6), NECRO)
    return s, small(20)


@item('larva_sample')
def larva_sample():
    s = Sculpt(16, 22, 16, 5)
    s.put(s.cyl(-10, 6.5, 6.8), GLASS_T)
    s.put(s.cyl(-10.9, -9.9, 6.8), STEEL)
    s.put(s.cyl(6.4, 7.3, 5.6), GLASS_T)
    s.put(s.cyl(7, 10.6, 6.2), STEEL)
    s.paint((s.Y > 8) & (s.Y < 9) & (np.hypot(s.X, s.Z) > 5.2), RUBBER)
    s.put(s.cyl(10, 11, 2.2), BRASS)
    pts = [(3.2, -7.5, 1), (-2.6, -7.2, 2), (-3.6, -3, -.6), (1.2, -1.2, -1.6), (3.4, 1.6, .4), (.4, 4, 1.8)]
    s.put(s.tube(pts, 1.5, 2.5), FLESH, .1)
    s.shade((s.m == FLESH.id) & ((np.floor(s.Y * 1.0) % 2) == 0), -.16)
    for x, y, z in ((-.8, 4.6, 4), (1.4, 4.2, 4), (.3, 2.9, 4.3)):
        s.put(s.ball(x, y, z, .75), IRIS)
    for a in pts[1:5]:
        s.put(s.cap(a, (a[0] * 1.55, a[1] - 1, a[2] + 2.6), .5), BONE)
    return s, small(22, gui=(14, -25, 0), fit=1.14)


@item('venom_sac', pulse=True)
def venom_sac():
    s = Sculpt(18, 22, 18, 7)
    y = np.clip((s.Y + 10) / 17, 0, 1)
    r = 7.6 * np.sin(np.pi * np.clip(y, 0, 1) ** .72) ** .8 + .2
    body = np.maximum(np.hypot(s.X, s.Z) - r + s.noise(5) * .7, np.maximum(-10 - s.Y, s.Y - 7))
    s.put(body, VENOM)
    edge, mid = s.cells(0, -2, 0, 7.6, 20)
    s.shade(mid < 1.5, .22)
    s.shade(edge < 1.4, -.2)
    s.paint(edge < .55, NECRO)
    s.paint(s.Y < -8.2, FLESH)
    s.put(s.tube([(0, 4, 0), (0, 7.5, 0), (2, 9, .5), (3.6, 10.4, 1)], 3, 1.5), FLESH)
    s.put(s.tube([(-1, 5, 1), (-4, 8, 2), (-5.6, 7, 3)], 1.4, .6), FLESH)
    s.put(s.tube([(2, 4.5, 2), (5.6, 6.4, 3), (6.6, 4, 4)], 1.2, .5), NECRO)
    return s, small(22, fit=1.08)


@item('mutated_bone')
def mutated_bone():
    s = Sculpt(14, 30, 12, 9)
    s.put(s.tube([(-.6, -10, 0), (.9, -3, .5), (-.8, 4, -.4), (.4, 10, 0)], 2.3, 2.3) + s.noise(3) * .4, BONE)
    for x, y in ((-2.6, 12), (2.6, 11.6), (-2.6, -11.6), (2.4, -12)):
        s.put(s.ball(x, y, 0, 3, 2.7, 2.8), BONE)
    for a, b in (((1, 5, 0), (6, 8.5, 1)), ((-1, 1, 0), (-6, 4, -1)), ((1, -4, 1), (5.5, -1.5, 2)), ((-1, -7, 0), (-5, -5, 2))):
        s.put(s.cap(a, b, 1.5, .35), BONE, .05)
    s.paint(np.abs(s.X * .8 + np.sin(s.Y * .7) * 1.3) - .5 + (np.abs(s.Y) > 8) * 9 + (s.Z < 0) * 9, TEAL)
    fl = np.abs(np.sin(s.Y * .45 + np.arctan2(s.Z, s.X))) - .2
    s.put((s.surface()) & (fl < 0) & (s.Y < 3) & (s.m == BONE.id), FLESH)
    s.put(s.ball(0, -7, 1.4, 2.9, 2.4, 2.2), FLESH)
    return s, held(30, 8, .95, fit=1.3)


@item('chitin_plate')
def chitin_plate():
    s = Sculpt(20, 22, 12, 11)
    R = np.hypot(s.X / 9.2, (s.Y + 1) / 11.5)
    dome = 4.6 * np.sqrt(np.clip(1 - R ** 2, 0, 1)) - 2.6
    shape = np.where((s.Y < -1), np.abs(s.X) / 9.2 + np.abs((s.Y + 1) / 10) ** 1.7, R)
    k = (shape < 1) & (s.Z < dome + 1.2) & (s.Z > dome - 1.6)
    s.put(k, CHITIN)
    band = (s.Y + np.abs(s.X) * .45 + 30) % 4.4
    s.shade(k & (band < 1.1), -.24)
    s.shade(k & (band > 3.3), .2)
    lip = k & (band < 1.1) & (s.Z > dome + .2)
    s.cut(lip)
    ridge = np.maximum(np.abs(s.X) - .9, np.maximum(s.Z - dome - 2.4, dome - s.Z))
    s.put((ridge < 0) & (shape < .9) & (band > 1.0), CHITIN, .16)
    s.paint((np.abs(s.X) < .6) & (band < 2.0) & (band > 1.0) & (s.Z > dome), TEAL)
    for sx in (-1, 1):
        for y in (5, 0, -5):
            w = 9 - abs(y) * .28
            s.put(s.cap((sx * (w - 1.6), y - 1, -1), (sx * (w + .8), y - 3.2, .4), 1.2, .4), BONE)
    s.paint((s.Z < dome - 1.0) & (s.Z < 0) & k, NECRO)
    return s, small(22, gui=(12, -28, 0), fit=1.06)


@item('apex_core', pulse=True)
def apex_core():
    s = Sculpt(22, 24, 22, 13)
    s.put(s.ball(0, 0, 0, 7), VOID)
    s.paint(np.abs(s.noise(5, 1)) - .12, VIOLET)
    s.paint(np.maximum(np.abs(s.X) * 1.5 + np.abs(s.Y) * .72 - 4.6, 3 - s.Z), VIOLET, .05)
    s.paint(np.maximum(np.abs(s.X) * 3 + np.abs(s.Y) * .8 - 2.6, 3 - s.Z), PUPIL)
    for i in range(5):
        a = np.pi / 2 + (i + .5) / 5 * 2 * np.pi
        c, n = np.cos(a), np.sin(a)
        s.put(s.tube([(c * 2.5, -9.5, n * 2.5), (c * 8, -7, n * 8), (c * 9.6, 0, n * 9.6), (c * 7.4, 6.5, n * 7.4), (c * 4, 9.5, n * 4)], 1.9, .5), BONE)
    s.put(s.ball(0, -9.3, 0, 5, 2.6, 5) + s.noise(3) * .5, FLESH)
    s.paint(np.maximum(np.abs(s.noise(4, 6)) - .12, s.Y + 6), VEIN)
    return s, small(24, fit=1.08)


@item('hive_core', pulse=True)
def hive_core():
    s = Sculpt(22, 24, 22, 17)
    s.put(s.ball(0, 1, 0, 9, 8.8, 9) + s.noise(5) * 1.0, FLESH)
    # brood cells: glowing pits, each with something curled up inside
    edge, mid = s.cells(0, 1, 0, 9, 17, 3)
    rad = np.sqrt(s.X ** 2 + (s.Y - 1) ** 2 + s.Z ** 2)
    pit = (mid < 2.75) & (rad > 5) & (s.Y < 8) & (s.Y > -7)
    s.cut(pit & (rad > 7.6))
    s.paint(pit, AMBER, .1)
    s.paint(pit & (mid < 1.25) & (rad > 6), NECRO, -.1)
    s.shade((s.m == FLESH.id) & (mid < 3.9), .14)
    s.paint((s.m == FLESH.id) & (edge < .5), VEIN)
    s.put(s.ball(0, 9.4, 0, 3.6, 2.2, 3.6), NECRO)
    s.put(s.ball(0, 11, 0, 1.6), AMBER)
    for i in range(7):
        a = i / 7 * 2 * np.pi
        c, n = np.cos(a), np.sin(a)
        s.put(s.tube([(c * 4, -5, n * 4), (c * 6.5, -8, n * 6.5), (c * 8 + n * 1.5, -11.2, n * 8 - c * 1.5)], 1.9, .7), NECRO)
    return s, small(24, fit=1.06)


# ---------------------------------------------------------------- meteorite
@item('meteorite_shard')
def meteorite_shard():
    s = Sculpt(18, 24, 16, 19)
    r = np.random.default_rng(4)

    def crystal(cx, cy, cz, w, h, tilt, k):
        x, y, z = s.X - cx - (s.Y - cy) * tilt[0], s.Y - cy, s.Z - cz - (s.Y - cy) * tilt[1]
        d = np.full(s.shape, -99.)
        for i in range(6):
            a = i / 6 * 2 * np.pi + k
            d = np.maximum(d, x * np.cos(a) + z * np.sin(a) - w * r.uniform(.8, 1.1) * np.clip((h - y) / (h * .85), 0, 1))
        return np.maximum(d, -h - y)
    s.put(crystal(-.5, 0, 0, 5.4, 11.4, (.12, 0), .3), ROCK)
    s.put(crystal(4.2, -5, 1.5, 3.6, 6.6, (.35, .1), .9), ROCK)
    s.put(crystal(-5, -6, 1, 3.2, 5.6, (-.3, .15), .1), ROCK)
    s.paint(np.abs(s.noise(6, 2) + .1) - .07, VIOLET)
    s.shade((s.m == ROCK.id) & (s.noise(3.2, 8) > .35), .16)
    hole = s.ball(-.2, -2.6, 6.2, 3.3, 4.6, 4.4) + s.noise(3, 9) * .5
    s.paint(hole - 1.1, ROCK, -.25)
    s.cut(hole)
    s.paint((hole < 1.0) & (s.Z < 4.4), VIOLET, .06)
    s.put(np.maximum(s.cap((-.6, -6.4, 3.4), (.4, -1.2, 4.4), 1.3, .4), -s.Z), VIOLET, .2)
    return s, small(24, fit=1.02)


@item('alien_metal_ingot')
def alien_metal_ingot():
    s = Sculpt(22, 9, 13, 23)
    y = (s.Y + 4.5) / 9
    s.put(np.maximum.reduce([np.abs(s.X) - 10.8 + y * 3, np.abs(s.Z) - 6.3 + y * 2.6]) < 0, ALIEN)
    top = s.Y > 3
    s.shade(top, .10)
    s.shade(top & (np.maximum(np.abs(s.X) / 7.9, np.abs(s.Z) / 3.7) > .86), .22)
    d = np.abs(s.X) / 4.6 + np.abs(s.Z) / 2.8
    diag = (np.abs(np.abs(s.X) - np.abs(s.Z)) < .6) & (np.abs(s.X) < 2.4)
    s.paint(top & ((d < 1) & ((np.abs(s.X) < .7) | (np.abs(s.Z) < .7)) | diag), TEAL)
    s.paint(top & (np.hypot(s.X, s.Z) < .9), VOID)
    s.paint((np.abs(s.Y + .5) < .6) & (np.abs(np.sin(s.X * .8 + 1)) > .75) & (s.Z > 3), TEAL)
    s.cut((s.X > 6.8) & (s.Y > 1.5) & (s.Z > 1.6))
    return s, small(22, gui=(32, -38, 0), fit=1.12)


# ---------------------------------------------------------------- research and treatment
def syringe(seed, fluid=None, level=1.0, metal=STEEL, pull=5, needle=STEEL):
    s = Sculpt(14, 34, 10, seed)
    s.put(s.cyl(-6, 7, 3.6), GLASS)
    top = -5.4 + 11.8 * level
    if fluid:
        s.put(s.cyl(-5.4, top, 2.7), fluid)
    s.put(s.cyl(top, top + 1.6, 2.7), RUBBER)
    s.put(s.cyl(top + 1, 8 + pull, 1.1), metal)
    s.put(s.cyl(7 + pull, 8.6 + pull, 3.2), metal)
    s.put(s.box(-6.4, 6.4, -2.2, 6.4, 8, 2.2), metal)
    s.put(s.cyl(6, 8, 3.8), metal)
    s.put(s.cyl(-7.4, -5.4, 3.8), metal)
    s.put(s.cyl(-9.4, -7, 1.8), metal, -.1)
    s.put(s.cyl(-16.6, -9, .75), needle, .12)
    for y in (-3, 0, 3):
        s.put((np.abs(s.Y - y) < .5) & (np.hypot(s.X, s.Z) < 3.6) & (np.hypot(s.X, s.Z) > 2.7) & (s.X > .4) & (s.Z > 0), LABEL)
    return s


SYR = dict(gui=(0, -25, 135), fit=1.14)


def syr_hold(s):
    d = held(34, 3, .8, **SYR)
    d['fixed']['rotation'] = [0, 180, 225]
    d['on_shelf']['rotation'] = [0, 0, 135]
    # needle points away from the player
    d['thirdperson_righthand'].update(rotation=[180, 0, 0], translation=[0, 3.6, .5])
    d['firstperson_righthand'].update(rotation=[-42, -24, 180], translation=[.4, 4.6, 0], scale=[.36] * 3)
    return s, d


@item('empty_syringe')
def empty_syringe():
    return syr_hold(syringe(29, None, .12, pull=2))


@item('sampling_syringe')
def sampling_syringe():
    s = syringe(31, BLOOD, .92, metal=STEEL, pull=6)
    s.put(s.ball(.2, -1.2, 1.2, 1.7, 2.2, 1.6), NECRO)
    s.put(s.ball(.6, -.8, 2.3, .9), IRIS)
    for x in (-2, 2):
        s.put(s.cap((x * .8, -8, 0), (x, -13.5, 0), .75, .5), STEEL, .1)
    s.put(s.ball(0, -16, 0, .9), BLOOD)
    return syr_hold(s)


@item('curative_serum', pulse=True)
def curative_serum():
    s = syringe(37, TEAL, .96, metal=BRASS, pull=5)
    for sx in (-1, 1):
        s.put(s.tube([(sx * 3.4, 6, 0), (sx * 5.2, 0, 0), (sx * 3.4, -6, 0)], .8), BRASS)
    s.put((np.abs(s.Y - .4) < 1.3) & (np.hypot(s.X, s.Z) < 4) & (np.hypot(s.X, s.Z) > 2.7) & (np.abs(s.X) < 1.9) & (s.Z > 0), LABEL)
    s.put((np.abs(s.Y - .4) + np.abs(s.X) < 1.1) & (s.Z > 3) & (s.Z < 4), VIOLET)
    return syr_hold(s)


@item('suppressant')
def suppressant():
    s = Sculpt(12, 26, 12, 41)
    prof = np.interp(s.Y, [-12, -11, -9, 3, 6, 8, 10.5, 12.5], [3.6, 4.6, 5, 5, 2.2, 1.9, 1.7, .6])
    d = np.hypot(s.X, s.Z) - prof
    s.put((d < 0) & (s.Y > -12.5) & (s.Y < 12.6), GLASS)
    s.put((d < -1.1) & (s.Y > -11.4) & (s.Y < 4.5), BLUE)
    s.put((d < 0) & (np.abs(s.Y - 6.8) < .9), STEEL)
    s.put((d < 0) & (s.Y < -11), STEEL)
    k = (np.abs(s.Y + 4) < 3.1) & (d < 0) & (d > -1.1)
    s.put(k & (s.Z > -1), LABEL)
    s.paint(k & (np.abs(s.X) < 2.2) & (np.abs(s.Y + 4) < .6) & (s.Z > 2), BLUE)
    s.paint(k & (np.abs(s.Y + 6.6) < .6) & (s.Z > -1), RUBBER)
    s.paint(k & (np.abs(s.Y + 1.4) < .6) & (s.Z > -1), RUBBER)
    return s, small(26, gui=(12, -25, -20), fit=1.04)


@item('vaccine')
def vaccine():
    s = Sculpt(14, 22, 14, 43)
    prof = np.interp(s.Y, [-10, -9.4, 3, 5.4, 6.6], [5.4, 6, 6, 3.6, 3.4])
    d = np.hypot(s.X, s.Z) - prof
    s.put((d < 0) & (s.Y > -10.6) & (s.Y < 6.6), GLASS)
    s.put((d < -1.1) & (s.Y > -9.6) & (s.Y < 1.8), GOLD)
    s.put(s.cyl(6, 10.4, 4.4), STEEL)
    s.shade(s.cyl(7.4, 8.4, 5) < 0, -.25)
    s.put(s.cyl(9.4, 11, 2.6), VIOLET)
    k = (np.abs(s.Y + 4) < 3.7) & (d < 0) & (d > -1.1)
    s.put(k, LABEL)
    s.paint(k & (star(s, 0, -4, 0, 3.4) < 0) & (s.Z > 0), ALIEN, -.2)
    s.paint(k & (np.abs(np.abs(s.Y + 4) - 3.3) < .5), GOLD)
    return s, small(22, gui=(14, -25, 0), fit=1.06)


@item('infection_scanner', pulse=True)
def infection_scanner():
    s = Sculpt(16, 28, 10, 47)
    s.put(s.box(-6, -13, -3, 6, 5, 2.4), RUBBER)
    for x in (-6, 6):
        s.cut((np.abs(s.X - x) < 1) & ((np.abs(s.Y + 12.5) < 1) | (np.abs(s.Y - 4.5) < 1)))
    s.put(s.box(-5, -5, 1.4, 5, 4, 3.2), STEEL)
    scr = s.box(-4, -4, 1, 4, 3, 3.2)
    s.put(scr, VOID, .1)
    r = np.hypot(s.X, s.Y + .5)
    face = (scr < 0) & (s.Z > 2)
    s.paint(face & (np.abs(r - 3) < .5), TEAL, -.35)
    s.paint(face & (np.abs(s.X - (s.Y + .5)) < .8) & (s.X > 0), TEAL, -.05)
    for x, y in ((-2.5, 1.5), (1.5, -2.5), (-.5, -.5)):
        s.paint(face & (np.abs(s.X - x) < .6) & (np.abs(s.Y - y) < .6), VIOLET, .2)
    for i, x in enumerate((-3.5, 0, 3.5)):
        s.put(s.box(x - 1, -8.2, 1, x + 1, -6.4, 3.2), (AMBER, STEEL, BLOOD)[i])
    s.put(s.box(-3, -11.4, 1, 3, -10, 2.9), OLIVE)
    s.put(s.tube([(-3, 4, 0), (-4, 7, 0), (-1.5, 8.5, 0)], 1.9, 1.5), FLESH)
    s.put(s.tube([(3, 4, 0), (4.6, 7, -.5), (2, 9, 0)], 1.4, 1.2), NECRO)
    s.eye(0, 9.8, .6, 3, IRIS, WHITE, PUPIL, lid=FLESH, look=(0, 0, 1))
    return s, small(28, gui=(10, -25, 0), fit=1.0)


@item('parasite_journal')
def parasite_journal():
    s = Sculpt(20, 24, 9, 53)
    s.put(s.box(-8, -11, -3, 9, 11, 3), PAPER)
    s.shade((s.m == PAPER.id) & (np.floor(s.Z) % 2 == 0), -.22)
    for z0, z1 in ((-4.5, -2.6), (2.6, 4.5 - 1)):
        s.put(s.box(-10, -12, z0, 10, 12, z1), LEATHER)
    s.put(s.box(-10, -12, -4.5, -7.6, 12, 3.4), LEATHER, .05)
    for y in (-7.5, 0, 7.5):
        s.paint((s.X < -7.6) & (np.abs(s.Y - y) < 1), BRASS)
    f = s.Z > 2.6
    for cx in (-1, 1):
        for cy in (-1, 1):
            s.paint(f & (s.X * cx > 6.8) & (s.Y * cy > 8.6) & (np.abs(s.X * cx - 6.8) + np.abs(s.Y * cy - 8.6) < 6), BRASS)
    fr = np.maximum(np.abs(s.X - .8) / 6.6, np.abs(s.Y) / 9.6)
    s.paint(f & (fr > .86) & (fr < 1), NECRO, .1)
    s.eye(.8, .6, 2.4, 3.3, IRIS, WHITE, PUPIL, lid=NECRO, look=(0, 0, 1))
    for a in np.arange(8) / 8 * 2 * np.pi + .4:
        c, n = np.cos(a), np.sin(a)
        s.put(s.tube([(.8 + c * 3.6, .6 + n * 3.6, 3), (.8 + c * 5.4 - n, .6 + n * 5.8 + c, 3.4), (.8 + c * 6.6 + n, .6 + n * 8 - c, 3)], 1, .5), NECRO)
    s.put(s.box(8.6, -2, -3.6, 10, 2, 3.4), NECRO)
    return s, small(24, gui=(14, -28, 0), fit=1.16)


# ---------------------------------------------------------------- weapons
@item('dissection_knife')
def dissection_knife():
    s = Sculpt(14, 30, 6, 59)
    y = s.Y
    back = -2.2 - .012 * (y - 2) ** 2 + .2
    belly = np.interp(y, [-4, -2, 2, 7, 11, 13.5, 14.6], [1.4, 3, 4.6, 5, 3.4, .6, -2.4])
    blade = (y > -4) & (s.X > np.maximum(back, -4)) & (s.X < belly) & (np.abs(s.Z) < 1.1)
    s.put(blade, STEEL)
    edge = blade & (s.X > belly - 1.5)
    s.shade(edge, .3)
    s.shade(blade & (s.X < back + 1.6), -.22)
    s.cut(blade & (np.hypot(s.X + .4, y - 8) < 1.1))
    s.cut((s.X < -1.4) & (y > 0) & (y < 6.5) & (np.floor(y) % 2 == 0) & blade & (s.X < np.maximum(back, -4) + 1.1))
    s.paint(blade & (s.X > belly - 2.6 + s.noise(3) * 1.6) & (y > 1) & (y < 12), BLOOD)
    s.put(s.box(-3.2, -5.4, -2, 3.4, -3.6, 2), BRASS)
    s.put(s.box(-1.9, -14, -1.6, 1.9, -5, 1.6), LEATHER, .1)
    s.shade((s.m == LEATHER.id) & ((np.floor(y + s.X * .5) % 3) == 0), .3)
    s.put(s.box(-2.4, -15, -2, 2.4, -13.4, 2), BRASS)
    for z in (-1.8, 1.8):
        s.put(s.ball(0, -4.5, z, 1.3), TEAL)
    return s, held(30, 9, .85, fit=1.24, edge=1)


@item('mutated_bone_sword', pulse=True)
def mutated_bone_sword():
    s = Sculpt(18, 40, 8, 61)
    y = s.Y
    mid = np.sin(y * .16) * 1.0
    half = np.interp(y, [-9, -6, 0, 8, 14, 18.5, 20], [2.6, 3.4, 3.2, 3.6, 2.8, 1.0, .2])
    dx = np.abs(s.X - mid)
    blade = (y > -9) & (dx < half) & (np.abs(s.Z) < 1.6 - dx / half * .9)
    s.put(blade, BONE, .02)
    for i, yy in enumerate(range(-5, 17, 4)):
        for sx in (-1, 1):
            m = np.interp(yy, y[0, :, 0], mid[0, :, 0])
            h = np.interp(yy, [-9, -6, 0, 8, 14, 18.5], [2.6, 3.4, 3.2, 3.6, 2.8, 1.0])
            yo = yy + (2 if sx > 0 else 0)
            s.put(s.cap((m + sx * (h - .8), yo, 0), (m + sx * (h + 2.1), yo + 2.4, 0), 1.0, .4), BONE, .12)
    s.paint(blade & (np.abs(s.X - mid + np.sin(y * .8) * .5) < .62) & (y < 14) & (y > -7), TEAL)
    s.paint(blade & (dx > .6) & (np.abs(s.noise(4, 2)) < .13), FLESH)
    s.put(s.tube([(-7.4, -7, 0), (-4, -10, 0), (0, -10.4, 0), (4, -10, 0), (7.4, -7, 0)], 1.7, 1.5) + s.noise(3) * .4, FLESH)
    for sx in (-1, 1):
        s.put(s.cap((sx * 6.6, -8, 0), (sx * 8.4, -4.4, 0), 1.2, .4), BONE)
    s.eye(0, -9.6, 1, 2.5, IRIS, WHITE, PUPIL, lid=FLESH, look=(0, 0, 1))
    s.put(s.cyl(-18, -11.5, 1.5), NECRO, .05)
    for yy in (-12.6, -14.6, -16.6):
        s.put(s.ball(0, yy, 0, 2.1, .95, 2.1), BONE)
    s.put(s.ball(0, -18.4, 0, 2.2, 1.7, 2.2), BONE)
    return s, held(40, 13, 1.15, fit=1.2)


@item('alien_metal_axe', pulse=True)
def alien_metal_axe():
    s = Sculpt(24, 38, 8, 67)
    s.put(s.tube([(-2, -18, 0), (-1.2, -8, 0), (-2, 4, 0), (-1.6, 17.5, 0)], 1.5, 1.5), NECRO, .08)
    for y in (-15, -12, -9, -3, 0):
        s.put(s.ball(-1.6, y, 0, 2, .9, 2), LEATHER, .2)
    s.put(s.ball(-2, -18, 0, 2.2, 1.6, 2.2), ALIEN)
    cx, cy = -3.5, 9
    r = np.hypot(s.X - cx, (s.Y - cy) * .92)
    a = np.degrees(np.arctan2(s.Y - cy, s.X - cx))
    reach = 14.2 - (np.abs(a) / 60) ** 4 * 2
    head = (r < reach) & (np.abs(a) < 62) & (s.X > -.5) & (np.abs(s.Y - cy) < 2.6 + np.clip(s.X + .5, 0, 99) * .85)
    head &= ~(np.hypot(s.X - 2.2, s.Y - cy + 7.6) < 4.2) & ~(np.hypot(s.X - 2.2, s.Y - cy - 7.6) < 4.2)
    thick = np.interp(r, [2, 9, 14], [2.6, 1.7, .6])
    k = head & (np.abs(s.Z) < thick)
    s.put(k, ALIEN)
    s.shade(k & (r > reach - 1.4), .34)
    s.shade(k & (r < reach - 1.4) & (r > reach - 2.6), -.2)
    s.paint(k & (np.abs(r - 9.4) < .6) & (np.abs(a) < 34), TEAL)
    s.paint(k & (np.abs(s.Y - cy) < .6) & (r > 4.4) & (r < 9), TEAL)
    s.paint(k & (np.abs(np.abs(s.Y - cy) - (s.X - 1.6) * .8) < .55) & (r > 4) & (r < 8), TEAL)
    s.put(s.box(-4.4, 5.6, -2.6, .8, 12.4, 2.6), ALIEN, .04)
    for y in (6.4, 11.6):
        s.shade((np.abs(s.Y - y) < .6) & (s.X < .8) & (s.m == ALIEN.id), .25)
    for y0, y1, t in ((10.6, 14.6, -10.6), (8.2, 7, -10.8)):
        s.put(s.cap((-4, y0, 0), (t, y1, 0), 1.8, .4), ALIEN, .1)
    for z in (-1, 1):
        s.put(s.ball(-1.8, 9, 2.2 * z, 1.9), VOID)
        s.put(s.ball(-1.8, 9, 3.2 * z, 1.05), VIOLET)
    s.put(s.cap((-1.6, 17, 0), (-1.2, 19, 0), 1.3, .5), ALIEN, .1)
    return s, held(38, 11, 1.1, fit=1.24, gt=(-.6, -.6), edge=1)


@item('flamethrower', pulse=True)
def flamethrower():
    # muzzle towards -Z so it points away from the player
    s = Sculpt(10, 20, 40, 71)
    s.put(s.box(-2.6, -1, -6, 2.6, 5, 12), OLIVE)
    s.cut(s.box(-3, 3.6, 8, 3, 6, 13))
    s.put(s.cyl(-16, -5, 1.6, 0, 2.4, axis='z'), STEEL, -.12)
    s.put(s.cyl(-15, -7, 2.5, 0, 2.4, axis='z'), RUBBER)
    for z in (-14, -12, -10, -8):
        s.cut((np.abs(s.Z - z) < .5) & (np.hypot(s.X, s.Y - 2.4) > 1.9) & (np.hypot(s.X, s.Y - 2.4) < 3))
    s.put(s.cyl(-19.5, -15.6, 2.7, 0, 2.4, axis='z'), BRASS)
    s.put(s.cyl(-20, -17, 1.7, 0, 2.4, axis='z'), FIRE)
    s.put(s.tube([(0, -1.4, -4), (0, -1.8, -10), (0, -.4, -16)], .9), BRASS)
    s.put(s.ball(0, .1, -17.4, 1.1), FIRE)
    s.put(s.cyl(-3.4, 8.4, 3.1, 0, 7, axis='z'), RED)
    for z in (-3.2, 8.2):
        s.put(s.cyl(z - .7, z + .7, 3.3, 0, 7, axis='z'), BRASS)
    s.put(s.cyl(1.6, 3.4, 3.4, 0, 7, axis='z'), RUBBER)
    s.put(s.tube([(0, 7, 8), (0, 6.6, 12), (0, 3, 13)], 1), BRASS)
    s.put(s.cap((0, -1, 7), (0, -8.4, 9.6), 2.0, 1.7), LEATHER, .1)
    s.put(s.tube([(0, -1, 4), (0, -4.2, 3), (0, -4, 6.8)], .7), STEEL)
    s.put(s.cap((0, -1.2, 2.6), (0, -3, 3.6), .7), BRASS)
    s.put(s.box(-1.7, -1.2, 11, 1.7, 3.4, 19.4), OLIVE, -.06)
    s.put(s.box(-1.9, -4.6, 17, 1.9, 3.8, 19.8), RUBBER)
    s.put(s.cap((0, -2, -3), (0, -7, -3.6), 1.6, 1.4), RUBBER)
    for sx in (-1, 1):
        s.put(np.maximum(np.hypot(s.Y - 2, s.Z - 1) - 1.7, np.abs(s.X - sx * 2.6) - .8), BRASS)
        s.put(np.maximum(np.hypot(s.Y - 2, s.Z - 1) - .9, np.abs(s.X - sx * 3) - .8), AMBER)
    s.paint((np.abs(s.Y + .4) < .6) & (np.abs(s.X) > 2) & (s.m == OLIVE.id) & (s.Z < 11), RUBBER)
    d = small(40, gui=(12, 118, 0), fit=1.0)
    d['fixed'].update(rotation=[0, 90, 0], scale=[.42] * 3)
    d['on_shelf'].update(rotation=[0, 90, 0], scale=[.42] * 3)
    d['ground'] = {'rotation': [0, 180, 0], 'translation': [0, 3, 4], 'scale': [.4] * 3}  # villagers hold it like something that lies there
    d['thirdperson_righthand'] = {'rotation': [90, 0, 0], 'translation': [0, 4.4, 2.6], 'scale': [.42] * 3}
    d['firstperson_righthand'] = {'rotation': [0, 3, 0], 'translation': [.8, 3.0, -.6], 'scale': [.4] * 3}
    return s, d


@item('fuel_tank')
def fuel_tank():
    s = Sculpt(16, 28, 16, 73)
    s.put(s.cyl(-12, 7, 6.6), RED)
    s.put(s.ball(0, 7, 0, 6.6, 3.6, 6.6), RED)
    s.put(s.cyl(-13, -11, 7), RUBBER)
    for y in (-7.5, 4):
        s.put(s.cyl(y - 1, y + 1, 7.1), STEEL)
        s.put(s.box(-1.4, y - 1.3, 6, 1.4, y + 1.3, 7.8), BRASS)
    k = (s.Z > 0) & (np.hypot(s.X, s.Z) > 5.4) & (np.abs(s.Y + 1.8) < 4)
    s.paint(k & (np.abs(s.X) < 4.4), RUBBER)
    s.paint(k & (star(s, 0, -1.8, 0, 4.2, thin=.42) < 0), AMBER)
    s.paint(k & (np.hypot(s.X, s.Y + 1.8) < 1.1), PUPIL)
    s.put(s.cyl(9.6, 12, 2.2), BRASS)
    s.put(s.box(-4.6, 11.6, -1, 4.6, 13, 1), STEEL)
    for x in (-4.4, 4.4):
        s.put(s.ball(x, 12.3, 0, 1.3), RED)
    s.put(s.tube([(0, 10.6, 1.6), (0, 10.8, 4.6), (0, 8.8, 6)], 1), BRASS)
    s.put(s.ball(4.6, 8.4, 3.4, 2), STEEL)
    s.put(s.ball(5.2, 8.6, 4.2, 1.6), LABEL)
    return s, small(28, gui=(16, -28, 0), fit=1.08)


@item('purge_grenade')
def purge_grenade():
    s = Sculpt(16, 24, 14, 79)
    s.put(s.ball(0, -3.4, 0, 5.8, 7.8, 5.8), OLIVE)
    s.cut(s.Y < -10.4)
    a = np.arctan2(s.X, s.Z)
    shell = np.sqrt((s.X / 5.8) ** 2 + ((s.Y + 3.4) / 7.8) ** 2 + (s.Z / 5.8) ** 2) > .84
    s.cut(shell & (np.abs(((a / (2 * np.pi / 8)) + 100) % 1 - .5) > .40) & (s.Y < 2) & (s.m > 0))
    s.cut(shell & (np.abs(((s.Y + 3.4) / 4.2 + 100.5) % 1 - .5) > .40) & (np.abs(s.Y + 3.4) < 6) & (np.abs(s.Y + 3.4) > 2.6))
    s.paint(np.abs(s.Y + 3.4) - 1.3, FIRE)
    s.paint((np.abs(np.abs(s.Y + 3.4) - 1.7) < .5), RUBBER)
    s.put(s.cyl(3, 6.4, 2.9), STEEL)
    s.put(s.cyl(6, 8.6, 2.1), BRASS)
    s.put(s.box(-2, 8, -1.5, 4, 9.6, 1.5), STEEL)
    s.put(s.tube([(3.6, 8.8, 0), (6.4, 6.4, 0), (7, 0, 0), (6.6, -4, 0)], 1.1), STEEL)
    ring = np.hypot(np.hypot(s.X + 4.4, s.Y - 7.4) - 2.5, s.Z - 1) - .75
    s.put(ring, BRASS, .1)
    s.put(s.cap((-3, 7.4, 1), (2.4, 7.4, 1), .6), BRASS)
    return s, small(24, gui=(12, -25, 0), fit=1.06)


# ---------------------------------------------------------------- armour
@item('infection_mask')
def infection_mask():
    # the wearer's head is the 16-wide box in the middle
    s = Sculpt(22, 22, 24, 83)
    head = s.box(-8, -8, -8, 8, 8, 8)
    s.put(np.maximum(s.box(-8.9, -8.9, 2, 8.9, 7, 9.2), -head), RUBBER)
    for (x, y) in ((-1, 1), (1, 1), (-1, -1), (1, -1)):
        s.cut((s.X * x > 7) & (s.Y * y > (5 if y > 0 else 7)) & (s.Z > 7.6))
    s.put(s.ball(0, -4.6, 8.2, 5, 4.4, 3), RUBBER, .06)
    for sx in (-1, 1):
        e = np.hypot(s.X - sx * 4.2, s.Y - 1.8)
        s.put((e < 3.7) & (s.Z > 7.4) & (s.Z < 10.4), STEEL)
        s.put((e < 2.7) & (s.Z > 8) & (s.Z < 10.4), TEAL, -.08)
        s.paint((np.abs(s.X - sx * 4.2 + s.Y - 1.8) < .8) & (e < 2.7) & (s.Z > 8), TEAL, .3)
        s.put(s.cap((sx * 4.6, -5.4, 8.4), (sx * 6.2, -6.6, 10.4), 2.7), OLIVE)
        s.put(s.cap((sx * 6, -6.4, 10.2), (sx * 6.7, -7, 11.2), 2.2), STEEL)
        for y in (3.4, -3.4):
            s.put(np.maximum(s.box(-8.9, y - 1.1, -8.9, 8.9, y + 1.1, 3), -head), LEATHER, .1)
    s.put(np.maximum(s.box(-1.2, 5, -8.9, 1.2, 8.9, 9), -head), LEATHER, .1)
    s.put(s.cyl(9, 11.4, 2, 0, -4.8, axis='z'), STEEL)
    for y in (-6, -4.8, -3.6):
        s.shade((np.abs(s.Y - y) < .4) & (s.Z > 10) & (np.abs(s.X) < 2), -.5)
    d = small(22, gui=(10, -22, 0), fit=1.3)
    d['gui']['translation'] = [-.7, .2, 0]
    d['head'] = {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [.84] * 3}
    return s, d


@item('chitin_helmet')
def chitin_helmet():
    s = Sculpt(24, 22, 22, 89)
    d = s.ball(0, -2, 0, 8.6, 9.4, 8.8)
    s.put(np.maximum(d, -9 - s.Y), CHITIN)
    s.cut(np.maximum(s.ball(0, -3, 0, 7, 8, 7.2), s.Y - 20))
    s.cut(s.box(-5, -10, 2, 5, -4.6, 12))
    band = (s.Y * .8 - s.Z * .7 + 40) % 4
    s.shade((s.m == CHITIN.id) & (band < 1), -.25)
    s.shade((s.m == CHITIN.id) & (band > 3), .2)
    s.put(np.maximum.reduce([s.ball(0, -2, 0, 9.8, 10.6, 10), np.abs(s.X) - 1.1, -s.ball(0, -2, 0, 8, 9, 8), -s.Y]), CHITIN, .18)
    for sx in (-1, 1):
        s.put(s.tube([(sx * 6.5, 3, 2), (sx * 9.6, 5.5, 2), (sx * 10.6, 9.8, 0)], 2, .6), BONE)
        s.put(s.tube([(sx * 7, -5, 5), (sx * 7.4, -8.6, 8), (sx * 3.6, -10, 10)], 1.7, .5), BONE)
        s.paint((np.hypot((s.X - sx * 4.1) * .75, s.Y + 1.6 - (s.X * sx - 4) * .35) < 1.7) & (s.Z > 4), TEAL)
    s.paint((np.hypot(s.X, s.Y - 3.2) < 1.3) & (s.Z > 4), VIOLET)
    return s, small(24, gui=(14, -28, 0), fit=1.06)


@item('chitin_chestplate')
def chitin_chestplate():
    s = Sculpt(26, 24, 16, 97)
    w = np.interp(s.Y, [-11, -4, 4, 9], [6.2, 6.8, 8.4, 7.6])
    body = np.maximum(((np.abs(s.X) / w) ** 3 + (np.abs(s.Z) / 5.4) ** 3) - 1, np.maximum(-11 - s.Y, s.Y - 9))
    s.put(body, CHITIN)
    s.cut(s.ball(0, 10, 0, 4.6, 4.4, 9))
    band = (s.Y + np.abs(s.X) * .5 + 40) % 3.7
    low = (s.Y < 1) & (s.m > 0)
    s.shade(low & (band < 1), -.3)
    s.shade(low & (band > 2.7), .2)
    pec = (s.Y >= 1) & (s.Z > 0) & (s.m > 0)
    s.shade(pec & (np.abs(s.X) < .7), -.35)
    s.shade(pec & (np.abs(s.Y - 1.5) < .6), -.2)
    for sx in (-1, 1):
        s.put(s.ball(sx * 9, 6, 0, 4, 4.4, 5.4), CHITIN, .06)
        s.shade((s.m == CHITIN.id) & (np.abs(s.X * sx - 9) < 4) & (np.abs(s.Y - 4.2) < .6), -.3)
        s.put(s.tube([(sx * 9.4, 9, 0), (sx * 11, 11, 0), (sx * 12.4, 11.8, 0)], 1.5, .5), BONE)
        for y in (-1, -5, -8.6):
            s.put(s.tube([(sx * 6.6, y, 3), (sx * 4.6, y - .8, 5.8), (sx * 1.8, y - 1.8, 6)], 1, .5), BONE, -.05)
    g = np.abs(s.X) + np.abs(s.Y - 1.8)
    s.put((g < 5) & (np.abs(s.Z - 5.4) < 1.2), CHITIN, .1)
    s.put((g < 3.7) & (np.abs(s.Z - 5.8) < 1.2), VIOLET, .05)
    s.paint((g < 2) & (s.Z > 4), VOID)
    return s, small(26, gui=(12, -28, 0), fit=1.08)


@item('chitin_leggings')
def chitin_leggings():
    s = Sculpt(20, 24, 14, 101)
    s.put(np.maximum((np.abs(s.X) / 8.2) ** 4 + (np.abs(s.Z) / 5) ** 4 - 1, np.maximum(4.5 - s.Y, s.Y - 11)), CHITIN)
    for sx in (-1, 1):
        w = np.interp(s.Y, [-11.5, -5, 5], [3.2, 3.6, 4])
        leg = np.maximum((np.abs(s.X - sx * 4.4) / w) ** 4 + (np.abs(s.Z) / (w + .8)) ** 4 - 1, np.maximum(-11.5 - s.Y, s.Y - 5.5))
        s.put(leg, CHITIN)
        s.put(s.ball(sx * 4.5, -3, 3.8, 2.7, 2.9, 2.2), BONE, -.04)
        s.put(s.cap((sx * 4.6, -2.6, 5), (sx * 5, -.6, 6.8), 1.1, .4), BONE)
        s.put(s.cap((sx * 7.6, 1, 0), (sx * 9.6, 2.8, 0), 1.2, .4), BONE)
        s.paint((np.abs(s.X - sx * 4.4) < .6) & (np.abs(s.Y - 2) < 1.8) & (s.Z > 3), TEAL)
    band = (s.Y + 40) % 3.4
    k = (s.m == CHITIN.id) & (s.Y < 4.5)
    s.shade(k & (band < 1), -.28)
    s.shade(k & (band > 2.4), .18)
    s.paint((np.abs(s.Y - 8.6) < 1.2) & (s.surface()), LEATHER, .1)
    s.put(s.ball(0, 8.6, 4.4, 2.4, 2.4, 1.6), BRASS)
    s.put(s.ball(0, 8.6, 5.4, 1.4), VIOLET)
    return s, small(24, gui=(12, -28, 0), fit=1.1)


@item('chitin_boots')
def chitin_boots():
    s = Sculpt(22, 16, 20, 103)
    for sx in (-1, 1):
        x = sx * 5.4
        s.put(np.maximum((np.abs(s.X - x) / 3.9) ** 4 + (np.abs(s.Z + 3.4) / 4.4) ** 4 - 1, np.maximum(-7 - s.Y, s.Y - 7)), CHITIN)
        s.put(np.maximum(s.ball(x, -5, 2, 4.2, 4.4, 7), -7.4 - s.Y), CHITIN)
        s.cut(np.maximum(s.ball(x, 7.4, -3.4, 2.6, 3, 3), 4 - s.Y))
        s.put(s.box(x - 4.1, -8, -7.6, x + 4.1, -6.6, 7), RUBBER)
        for dx in (-2.4, 0, 2.4):
            s.put(s.cap((x + dx, -5.6, 7), (x + dx * 1.15, -7, 9.6), 1.1, .5), BONE)
        s.put(s.cap((x, 3, -7), (x, 5.4, -9.4), 1.2, .4), BONE)
        s.paint((np.abs(s.X - x) < .6) & (np.abs(s.Y - 2.4) < 2.4) & (s.Z > 0), TEAL)
    band = (s.Y * .9 - s.Z * .5 + 40) % 3.4
    k = (s.m == CHITIN.id)
    s.shade(k & (band < 1), -.26)
    s.shade(k & (band > 2.4), .18)
    return s, small(22, gui=(18, -32, 0), fit=1.08)


# ---------------------------------------------------------------- boss
@item('hive_lure', pulse=True)
def hive_lure():
    s = Sculpt(22, 30, 22, 107)
    r = np.hypot(s.X, s.Z)
    s.put(np.maximum(r - 9, np.maximum(-15 - s.Y, s.Y + 12.6)), ALIEN)
    s.put(np.maximum(r - 6.4, np.maximum(-13 - s.Y, s.Y + 10.6)), ALIEN, .06)
    a = np.arctan2(s.Z, s.X)
    s.paint((np.abs(((a / (2 * np.pi / 8)) + 100) % 1 - .5) < .14) & (r > 6.6) & (s.Y < -12), TEAL)
    s.put(s.ball(0, -9.4, 0, 4.2, 3.4, 4.2) + s.noise(3) * .8, FLESH)
    for i in range(4):
        t = i / 4 * 2 * np.pi + np.pi / 4
        c, n = np.cos(t), np.sin(t)
        s.put(s.tube([(c * 5, -11, n * 5), (c * 9.4, -4, n * 9.4), (c * 9, 4, n * 9), (c * 5.4, 10.4, n * 5.4)], 1.7, .5), BONE)
        s.put(s.tube([(c * 2 + n, -8, n * 2 - c), (c * 4.4 - n * 2, -5, n * 4.4 + c * 2), (c * 2, -2.6, n * 2)], 1.2, .5), NECRO)
    s.put(s.tube([(0, -8, 0), (.8, -5, 0), (0, -2.6, 0)], 1.7, .8), FLESH)
    st = star(s, 0, 4.6, 0, 9.4, thin=.46)
    s.put(np.maximum(st, np.abs(s.Z) - 1.3), VIOLET, .06)
    s.put(np.maximum(st + 1.2, np.abs(s.Z) - 1.9), VIOLET, .22)
    s.put(s.ball(0, 4.6, 0, 2.7), VOID)
    s.paint((np.hypot(s.X * 2.4, (s.Y - 4.6) * .8) < 1.5) & (np.abs(s.Z) > 1.6), TEAL, .15)
    return s, small(30, gui=(12, -18, 0), fit=1.12)


@item('hive_mind_heart', pulse=True)
def hive_mind_heart():
    s = Sculpt(26, 30, 22, 109)
    n = s.noise(5)
    d = np.minimum.reduce([s.ball(-2.6, 0, 0, 7.6, 7.6, 7), s.ball(3.4, .6, 0, 6.6, 7, 6.6), s.cap((0, -2, 0), (2, -10.6, .6), 7, 2)])
    s.put(d + n * .7, FLESH)
    s.paint(np.abs(s.noise(6.5, 3)) - .1, VEIN)
    s.paint(np.abs(s.X * .7 + s.Y * .35 + s.noise(5, 6) * 1.5 + .4) - .7 + (s.Y > 6) * 9, VIOLET)
    s.put(s.tube([(-1, 5, 0), (-1.6, 10, 0), (2.4, 13, 0), (6.4, 10, -.6), (7, 5, -1)], 2.7, 2.1), FLESH, .06)
    s.put(s.tube([(-4, 6, 1), (-6, 10, 1.4), (-9, 12, 1)], 2.2, 1.6), NECRO, .1)
    s.put(s.tube([(2, 12, 0), (3, 14.6, 0)], 1.8, 1.5), NECRO, .1)
    s.put(s.ball(-9.4, 12.2, 1, 1.0), VIOLET)
    s.put(s.ball(3, 14.6, 0, 1.0), VIOLET)
    s.eye(-1.2, -.6, 6.0, 4.1, IRIS, WHITE, PUPIL, lid=FLESH, look=(.08, .05, 1))
    s.eye(6.6, 2.4, 4.4, 2.3, IRIS_T, WHITE, PUPIL, lid=NECRO, look=(.5, .1, 1))
    s.eye(4, -5.6, 4.6, 2.1, IRIS_T, WHITE, PUPIL, lid=NECRO, look=(.3, -.2, 1))
    s.eye(-7.4, 3.6, 4, 1.9, IRIS_T, WHITE, PUPIL, lid=NECRO, look=(-.5, .2, 1))
    for a, b, c in (((-5, -5, 2), (-9, -8, 3), (-10.6, -13, 1)), ((0, -8, 2), (-3, -12, 4), (-4, -14.4, 2)), ((4, -7, 0), (8, -10, 1), (9.6, -14, 0)), ((8, -1, -1), (11.4, -3, 0), (12, -8, 1))):
        s.put(s.tube([a, b, c], 1.7, .5), NECRO)
    return s, small(30, gui=(10, -22, 0), fit=1.04)
