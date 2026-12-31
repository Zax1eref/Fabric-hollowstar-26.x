"""What becomes of every block of the game when it is infected. Each kind of material has an idea of its own."""
import re

import numpy as np
from scipy import ndimage

from taint import AMBER, BALL, CLOT, DARK, GUT, HAIR, MEAT, NERVE, PALE, PUS, RIB, SINEW, SKIN, STAIN, TOOTH, VESSEL

GRASS, FOLIAGE = (121, 192, 90), (119, 171, 47)
WATER = (63, 118, 228)
TINT = {**dict.fromkeys(('grass_block_top', 'grass_block_side_overlay', 'short_grass', 'fern', 'tall_grass_bottom', 'tall_grass_top', 'large_fern_bottom', 'large_fern_top', 'bush', 'sugar_cane',
                         'pink_petals_stem', 'wildflowers_stem'), GRASS),
        **dict.fromkeys(('oak_leaves', 'jungle_leaves', 'acacia_leaves', 'dark_oak_leaves', 'mangrove_leaves', 'vine'), FOLIAGE),
        'spruce_leaves': (97, 153, 97), 'birch_leaves': (128, 167, 85), 'lily_pad': (32, 128, 48), 'leaf_litter': (150, 110, 60), 'water_still': WATER, 'water_flow': WATER,
        **dict.fromkeys(('melon_stem', 'pumpkin_stem', 'attached_melon_stem', 'attached_pumpkin_stem'), (120, 180, 40)),
        **dict.fromkeys(('redstone_dust_dot', 'redstone_dust_line0', 'redstone_dust_line1'), (190, 10, 0))}
DYES = {'white': (233, 236, 236), 'orange': (240, 118, 19), 'magenta': (189, 68, 179), 'light_blue': (58, 175, 217), 'yellow': (248, 198, 39), 'lime': (112, 185, 25), 'pink': (237, 141, 172), 'gray': (92, 99, 102),
        'light_gray': (160, 160, 152), 'cyan': (21, 160, 160), 'purple': (140, 60, 190), 'blue': (70, 80, 200), 'brown': (134, 86, 50), 'green': (94, 130, 30), 'red': (190, 45, 38), 'black': (60, 55, 70)}
WOODS = 'oak spruce birch jungle acacia dark_oak mangrove cherry pale_oak crimson warped poplar bamboo'.split()


def iris(colour):
    c = np.array(colour, float)
    c = c * min(1.5, 215 / max(c.max(), 1))
    return tuple(c * .8), tuple(np.clip(c * 1.15 + 34, 0, 255))


def dye(name):
    return next((d for d in sorted(DYES, key=len, reverse=True) if name.startswith(d + '_')), None)


def patch(c, soft=True):
    """The part that is taken, with its dark rim."""
    k = c.inf & c.A
    return k


# ---------------------------------------------------------------- the ground
def scalp(c):
    """Grass: the blades are hair, and what they grow on is skin."""
    k = patch(c)
    c.mat(k, SKIN, .25 + .05 * c.L + .09 * c.soft(3, 8) + .03 * c.soft(6, 9), .95)
    c.over(k & (c.soft(2, 12) > .2), (84, 34, 44), .28)
    # it lies in one direction, as if somebody had combed it
    dice = np.random.default_rng([c.seed, 51])
    for i in range({1: 5, 2: 9, 3: 12}[c.t]):
        x, y, shade = dice.uniform(0, 16), dice.uniform(0, 16), dice.uniform(.6, .99)
        bend = dice.uniform(-.12, .12)
        for j in range(int(dice.integers(4, 9))):
            px, py = int(np.floor(x)) % 16, int(np.floor(y)) % 16
            if k[py, px]:
                c.dot(px, py, c.ramp(HAIR, shade - .04 * j), .7 - .06 * j)
            w = .55 + bend * j + .25 * np.sin(2 * np.pi * y / 16)
            x, y = x + np.cos(w), y + np.sin(w)
    if c.variant == 0 and c.t > 1:
        for x, y in c.boils(1, 3, 1.7, SKIN, CLOT, k):
            c.dot(x, y, c.ramp(PUS, .6))
    elif c.variant == 1:
        c.veins(3, 2, 8, v=.55, a=.8)


def cysts(c):
    """Moss: a cushion of blisters."""
    c.ill((90, 60, 30))
    c.over(patch(c), (120, 60, 50), .35)
    c.boils(9, 1, 1.9, SKIN if 'pale' not in c.name else PALE, MEAT)
    c.boils(4, 2, .9, PUS, CLOT)


def web(c):
    """Mycelium: naked nerves."""
    c.ill((60, 24, 44))
    d, _ = c.cells(6, 5)
    k = patch(c)
    c.mat(k & (d < .75), NERVE, .55 + .3 * c.soft(4, 9))
    node = k & (d < .5) & (c.grain(4) > .55)
    c.mat(node, NERVE, .95)
    c.boils(3, 6, 1, NERVE, VESSEL, k)


def nails(c):
    """Podzol: what looks like old needles are fingernails."""
    c.ill((58, 26, 26))
    dice = np.random.default_rng([c.seed, 41])
    for i in range({1: 4, 2: 8, 3: 13}[c.t]):
        x, y = dice.integers(0, 16, 2)
        pic = (('.oo.', 'opPo', 'oppo', '.ww.'), ('.ooo', 'wppo', 'wpPo', '.oo.'), ('oo.', 'pPo', 'wpo', '.w.'))[i % 3]
        c.stamp(pic, x, y, {'o': c.ramp(DARK, .7), 'p': c.ramp(SKIN, .55), 'P': c.ramp(SKIN, .8), 'w': c.ramp(TOOTH, .85)})


def tongue_ground(c):
    """Nylium: the tongue of something that lies on its back."""
    m = CLOT if 'crimson' in c.name else NERVE
    k = patch(c)
    c.mat(k, m, .42 + .3 * c.L + .12 * c.soft(3, 4), .8)
    bump = k & ((c.X + 2 * (c.Y % 2)) % 4 == 1) & (c.Y % 2 == 0)
    c.mat(bump, SKIN if m is CLOT else PALE, .68)
    c.mat(np.roll(bump, 1, 0) & ~bump, DARK, .7, .6)
    if c.t > 1:
        c.over(np.abs(c.X - 7.5 - 1.2 * np.sin(c.Y * np.pi / 8)) < .8, c.ramp(DARK, .7), .75)


def trodden(c):
    """A path: skin that many feet have walked on. One of them was barefoot."""
    k = patch(c)
    c.mat(k, SKIN, .3 + .22 * c.L + .1 * c.soft(3, 4), .8)
    c.over(c.soft(2, 7) > .1, (70, 24, 74), .3 * c.t / 3)
    c.over(c.soft(3, 8) > .45, (120, 110, 40), .28 * c.t / 3)
    if c.t > 1:
        for x, y in ((4, 2), (10, 9)):
            c.stamp(('b.b.b', '.....', 'bbbbb', 'bbbb.', '.bbb.', '.bb..'), x, y, {'b': (*c.ramp(CLOT, .4), .8)})


def guts(c, low=0, count=3, r=1.75):
    """Soil: it is full of bowels."""
    c.ill((54, 20, 22), (.12, .24, .36))
    rows = [(3.2, 1.5, .3), (8.8, 1.9, 2.4), (13.6, 1.3, 4.1)][:count]
    for i, (y, wave, turn) in enumerate(rows):
        turn += c.root % 6
        own = np.random.default_rng([c.seed, 43, i]).uniform(-2.2, 2.2)
        n = 24
        part = {1: (.3, 0, .18), 2: (.62, .5, .45), 3: (1.02, 1.02, 1.02)}[c.t][i % 3]
        if part:
            p = [(16 * j / n + 3 * i, y + low + wave * np.sin(2 * np.pi * j / n + turn) + .6 * np.sin(4 * np.pi * j / n + 2 * turn) + own * np.sin(np.pi * j / n) ** 2) for j in range(n + 1)]
            k = c.tube(p, r, GUT, .74, part)
    c.veins(2, 2, 7)
    if c.t == 3:
        c.boils(1, 5, 1)


def furrows(c):
    """Farmland: gums, and somebody has sown teeth."""
    c.ill((60, 18, 24))
    dice = np.random.default_rng([c.seed, 3])
    for r, y in enumerate((1, 5, 9, 13)):
        band = c.rect(0, y + 1, 16, y + 3)
        c.mat(band & (c.inf if c.t < 3 else c.A), SINEW, .42 + .18 * c.soft(4, r))
        for i, x in enumerate(range(r % 2, 16, 3)):
            late = dice.random()
            if late > {1: .4, 2: .75, 3: .93}[c.t]:
                continue
            h = 1 if c.t == 1 else 2 if late > .35 * c.t - .3 else 3
            for j in range(h):
                c.dot(x, y + 1 - j, c.ramp(TOOTH, .5 + .22 * j))
                c.dot(x + 1, y + 1 - j, c.ramp(TOOTH, .32 + .2 * j))
            c.dot(x, y + 2, c.ramp(CLOT, .5))
            c.dot(x + 1, y + 2, c.ramp(CLOT, .3))


def pores(c):
    """Sand: skin, and something lives in it."""
    d = dye(c.name)
    k = patch(c)
    c.mat(k, SKIN if not d else SKIN, .5 + .25 * c.L + .1 * c.soft(3, 4), .6 if not d else .35)
    c.burrows(9, 2)
    c.strands({1: 1, 2: 3, 3: 5}[c.t], 3, HAIR, k, 4, v=.5)


def strata(c):
    """Sandstone: between two layers a mouth opens that goes on through the next block."""
    c.ill((96, 36, 30), (.08, .16, .26))
    rows = (c.Y % 3 == 1)
    c.mat(patch(c) & rows, SINEW, .4 + .3 * c.soft(4, 3), .7)
    if c.name.startswith('cut'):
        c.stitch(0, 0, 16, 0, 3)
        c.mouth(2, 4, 14, 12)
    else:
        c.endless(8.5, 2.6)
    c.veins(4, 2, 8, start=[(3, 5, -1.4), (12, 11, 1.4)])


def bubbles(c):
    """Mud: it breathes."""
    c.ill((50, 18, 34))
    c.boils(6, 1, 2.1, MEAT, DARK)
    c.boils(5, 2, 1.0, PUS, CLOT)
    c.veins(3, 2, 9)


def model(c):
    """Clay has started to model a face."""
    c.over(patch(c), (190, 130, 120), .28)
    c.face(8, 7.6, .95)
    c.veins(2, 2, 8, start=[(1, 3, .6), (14, 13, 3.6)])


def pebbles(c):
    """Gravel: molars, knuckles and an eye or two."""
    c.ill((56, 18, 26))
    d, cell = c.cells(11, 5)
    order = np.random.default_rng([c.seed, 6]).permutation(11)
    c.mat((d < .8) & (c.inf | (c.t == 3)), CLOT, .25 + .2 * c.soft(4, 6), .85)
    for i, n in enumerate(order[:{1: 3, 2: 6, 3: 9}[c.t]]):
        p = (cell == n) & (d >= .8)
        if not p.any():
            continue
        if i % 4 == 1:
            y, x = np.where(p)
            c.eye(np.median(x) + .5, np.median(y) + .5, 1)
            continue
        c.mat(p, TOOTH if i % 4 else RIB, .5 + .14 * np.clip(d, 0, 3) - .2 * np.roll(~p, -1, 0) + .1 * np.roll(~p, 1, 0))
    c.veins(4, 2, 7)


def bark_ground(c):
    """Soul sand: they are still in there."""
    c.ill((40, 12, 26))
    c.face(8, 8, 1.05)
    c.veins(4, 2, 9, start=[(1, 3, .9), (14, 12, 3.9)])


# ---------------------------------------------------------------- stone
def wound(c, count=3, wide=(.55, 1.15, 2.1), m=MEAT, v=.45, seed=5):
    d, _ = c.cells(count, seed)
    k = (d < wide[c.t - 1] * (1 + .35 * c.soft(3, seed + 9))) & c.A
    if c.t < 3:
        k &= c.field < (.55 if c.t == 1 else .9)
    c.lip(k, SINEW, .5)
    c.flesh(k, v, seed, m)
    return k


def fissure(c, at=8., wide=(.6, 1.5, 2.9), up=False, seed=0, m=MEAT, look=True, sinew=True):
    """One long tear from edge to edge. Threads of sinew still hold it together."""
    dice = np.random.default_rng([c.seed, seed, 31])
    n = 16
    steps = dice.choice((-1, 0, 0, 1), n).astype(float)
    line = np.cumsum(steps - steps.mean())
    line = at + (line - line.mean()) * 1.1 + 1.2 * np.sin(2 * np.pi * np.arange(n) / n + dice.uniform(0, 6))
    open_ = wide[c.t - 1] * (1 + .4 * np.sin(2 * np.pi * np.arange(n) / n + dice.uniform(0, 6)) + dice.uniform(-.15, .15, n))
    X, Y = (c.Y, c.X) if up else (c.X, c.Y)
    dy = Y + .5 - line[X]
    k = (np.abs(dy) < np.maximum(open_[X], .5)) & c.A
    if c.t == 1:
        k &= dice.random(n)[X] < .9
        c.mat(k, CLOT, .25 + .2 * c.soft(5, 6))
        c.over(np.roll(k, 1, 1 if up else 0) & ~k, (255, 235, 225), .16)
        return k
    c.mat((dy > 0) & (dy < open_[X] + 1) & ~k, SKIN, .55, .85)  # the lower lip catches the light
    c.mat((dy < 0) & (-dy < open_[X] + 1) & ~k, MEAT, .75, .8)
    c.flesh(k, .5, seed + 2, m, rim=False)
    c.mat(k & (dy < 0) & (-dy > open_[X] - 1), DARK, .4, .9)
    c.mat(k & (np.abs(dy) < .7) & (open_[X] > 1.6), DARK, .2, .7)
    if sinew:
        for x in range(int(dice.integers(1, 4)), n, 4):
            lean = dice.integers(-1, 2)
            c.mat(k & (X == np.clip(x + np.sign(np.round(dy)) * (lean if np.ndim(lean) else lean), 0, 15)), SINEW, .85)
    if look and c.t == 3:
        x = int(np.argmax(open_))
        c.eye(line[x] if up else x + .5, x + .5 if up else line[x], 1)
    return k


def split(c):
    """Stone: it has torn open, and it is not stone inside. Every wound ends in its own block."""
    c.ill((62, 24, 38), (.08, .16, .25))
    way = {'andesite': 1, 'tuff': 2, 'dripstone_block': 3}.get(c.name, 0) + c.variant
    if c.variant == 3:
        c.veins(2, 4, 12)
        c.boils(2, 5, 1.1, CLOT, DARK) if c.t == 3 else None
        return
    angle = (.12, 1.45, .8, 2.4, .5)[way % 5]
    dice = np.random.default_rng([c.seed, 31])
    size = 1 if c.variant < 2 else .55
    x, y = c.X + .5 - 8 - dice.uniform(-1, 1), c.Y + .5 - 8 - dice.uniform(-1, 1)
    u, v = x * np.cos(angle) + y * np.sin(angle), -x * np.sin(angle) + y * np.cos(angle)
    v = v - 1.1 * np.sin(u * .7 + dice.uniform(0, 6)) - .5 * c.soft(5, 6)
    half = {1: 5.5, 2: 7, 3: 8}[c.t] * (size + .25 * (size < 1))
    o = {1: .55, 2: 1.4, 3: 2.7}[c.t] * size * np.sqrt(np.clip(1 - (u / half) ** 2, 0, 1))
    k = (np.abs(v) < np.maximum(o, .5)) & (np.abs(u) < half)
    if c.t == 1:
        c.mat(k, CLOT, .25 + .2 * c.soft(5, 6))
    else:
        rim = (np.abs(v) < o + 1.1) & (np.abs(u) < half + .8) & ~k
        c.mat(rim, SKIN, .42 - .16 * np.sign(v), .85)
        c.flesh(k, .5, 2, rim=False)
        c.mat(k & (v < 0) & (-v > o - 1), DARK, .4, .9)
        c.mat(k & (np.abs(v) < .6) & (o > 1.6), DARK, .2, .7)
        for p in np.arange(-half + 2, half - 1, 3.2):  # threads still hold it together
            c.mat(k & (np.abs(u - p - .3 * v) < .5), SINEW, .85)
    if c.t == 3 and c.variant == 0:
        c.eye(8, 8, 1)
    c.veins(2, 3, 9)


def marbled(c):
    """Granite and cinnabar: raw, with fat in it."""
    k = patch(c)
    c.mat(k, CLOT if 'cinnabar' in c.name else MEAT, .5 + .4 * c.L + .1 * c.soft(3, 3), .75)
    d, _ = c.cells(4, 8)
    c.mat(k & (d < .8 + .4 * c.soft(4, 3)), SKIN, .72 + .2 * c.soft(4, 4))
    c.veins(3, 2, 8, m=CLOT, v=.6)


def specks(c):
    """Diorite: the white pieces were teeth all along."""
    c.ill((70, 24, 34), (.1, .2, .32))
    d, cell = c.cells(12, 7)
    order = np.random.default_rng([c.seed, 6]).permutation(12)
    for i, n in enumerate(order[:{1: 3, 2: 6, 3: 10}[c.t]]):
        p = (cell == n) & (d > 1.1)
        if p.sum() < 3:
            continue
        x0, y0, x1, y1 = c.box(p)
        c.mat(ndimage.binary_dilation(p) & ~p, CLOT if i % 2 else MEAT, .4)
        c.mat(p, TOOTH, .92 - .3 * (c.Y - y0) / max(1, y1 - y0) * (y1 - y0 < 9))
        c.mat(p & (np.roll(~p, -1, 0)), STAIN, .8, .6)
    c.veins(4, 2, 7)


def marrow(c):
    """Calcite and bone: the marrow comes out."""
    c.ill((90, 50, 50), (.06, .12, .2))
    k = c.A & (c.soft(4, 5) + .4 * c.soft(8, 6) > {1: .62, 2: .38, 3: .12}[c.t])
    c.lip(k, RIB, .3)
    c.flesh(k, .72, 3, CLOT)
    c.over(k & (c.grain(8) > .5), (230, 190, 120))
    c.bleed(k, 4, .4, 3)


def skull(c):
    """End stone: the pits look back."""
    c.ill((110, 60, 60), (.06, .13, .2))
    pits = [(4, 4, 2), (11.5, 5, 2), (7.5, 12, 1), (14, 13, 1), (2, 12, 1)]
    for i, (x, y, z) in enumerate(pits):
        if i < {1: 2, 2: 3, 3: 5}[c.t]:
            c.over(c.disc(x, y, 1.6 + z), (40, 10, 24), .5)
            c.eye(x, y, z, iris=((150, 70, 200), (215, 150, 250)))
    c.veins(4, 3, 8)


def ribbed(c):
    """Deepslate: a rib cage, deep below."""
    c.ill((46, 12, 30), (.12, .24, .36))
    w = {1: 1.2, 2: 3.1, 3: 5.4}[c.t]
    mid = 8 + 1.1 * np.sin(2 * np.pi * (c.Y + c.root % 9) / 16)
    k = np.abs(c.X + .5 - mid) < w + .5 * c.soft(4, 4)
    c.lip(k, SINEW, .4)
    c.flesh(k, .36, 3)
    if c.t > 1:
        for y in (1, 5, 9, 13):
            bend = np.round(np.abs(c.X + .5 - 8) * .28)
            bar = k & (c.Y == y + bend)
            c.mat(bar, RIB, .75 - .05 * np.abs(c.X - 8))
            c.mat(np.roll(bar, 1, 0) & k & ~bar, DARK, .3)
        c.spine(8, 0, 16, 4, 1)
    c.veins(4, 2, 8)


def lava_rock(c):
    """Basalt and blackstone: a spine runs through the pillar."""
    c.ill((60, 14, 28), (.1, .2, .3))
    if 'top' in c.name:
        return rings(c)
    if 'side' in c.name:
        k = c.rect(8 - (1 + c.t), 0, 8 + (1 + c.t), 16)
        c.flesh(k, .34, 2)
        c.spine(8, 0, 16, 4, c.t if c.t < 3 else 2)
        c.veins(5, 3, 7)
    else:
        wound(c, 4, (.5, 1, 1.7), CLOT, .5)
        c.veins(2, 3, 9)


def glossy(c):
    """Obsidian: there is something on the other side of the glass."""
    c.ill((40, 0, 20), (.1, .2, .3))
    c.face(8, 7.6, 1.05)
    c.veins(4, 3, 9, v=.7)
    if c.t == 3:
        for x in (5.6, 10.4):
            c.eye(x, 6, 0, 2, ((150, 60, 210), (220, 160, 255)))


def rot(c):
    """Sulfur: it festers."""
    c.over(patch(c), (130, 90, 20), .3)
    c.boils(8, 1, 2.0, PUS, STAIN)
    c.boils(4, 2, 1, PUS, CLOT)
    c.veins(3, 2, 8, m=CLOT)


def raw(c):
    """Netherrack: only the crust was stone."""
    k = patch(c)
    c.flesh(k, .5, 3)
    c.mat(k & (c.L < .2), DARK, .5)
    c.mat(k & (c.soft(4, 8) > .55), SKIN, .62)
    c.veins(4, 3, 9, v=.8)
    if c.t == 3:
        c.boils(2, 5, 1.3)


def lids(c, most=5):
    """Cobblestone: every stone is an eyelid."""
    c.ill((62, 22, 36), (.08, .17, .27))
    c.flesh(c.A & (c.low < -.1) & c.inf, .4, 3, rim=False)
    n = 0
    for p in c.stones(5):
        x0, y0, x1, y1 = c.box(p)
        w, h = x1 - x0, y1 - y0
        if n >= most or w < 3:
            continue
        # the largest open first
        # most of them sleep
        awake = {0: (0, 2), 1: (1,), 2: (), 3: ()}[c.variant]
        o = max(0, min(2, c.t - 1)) if n in awake else 0
        size = 2 if w >= 5 and h >= 4 else 1
        if n > c.t + 1 or c.variant == 3 and n > 1:
            break
        calm, c.calm = c.calm, False
        c.eye((x0 + x1) / 2, (y0 + y1) / 2, size, o)
        c.calm = calm
        n += 1
    c.veins(4, 2, 7)


LAID = {}  # how high the rows of bricks are and where the gaps are, for those that cannot be seen from the shading


def courses(c):
    """The bricks of a wall: a list of (x0, y0, x1, y1). Read from where the gaps run."""
    row = c.lum.mean(1)
    n = c.name
    if n in ('bricks',):  # light gaps
        rows, gap = [(0, 3), (4, 7), (8, 11), (12, 15)], c.lum
        pick = lambda a: int(np.argmax(a))  # noqa: E731
    else:
        low = [y for y in range(16) if row[y] <= min(row[(y - 1) % 16], row[(y + 1) % 16]) + .01 and row[y] < row.mean() - .35 * row.std()]
        cuts = []
        for y in low:
            if not cuts or y - cuts[-1] > 2:
                cuts.append(y)
        if len(cuts) not in (1, 2, 4):
            cuts = [7, 15] if len(cuts) < 4 else [3, 7, 11, 15]
        rows = [((cuts[i - 1] + 1) % 16 if i else (cuts[-1] + 1) % 16, y) for i, y in enumerate(cuts)]
        rows = [(a if a < b else 0, b) for a, b in rows]
        gap = c.lum
        pick = lambda a: int(np.argmin(a))  # noqa: E731
    out = []
    for y0, y1 in rows:
        if y1 - y0 < 2:
            continue
        col = gap[y0:y1].mean(0)
        a = pick(col)
        other = [(a + 8 + k) % 16 for k in (-1, 0, 1)]
        b = other[pick(col[other])]
        same = abs(col[b] - col.mean()) > .8 * abs(col[a] - col.mean())
        xs = sorted({a, b}) if same else [a]
        for i, x in enumerate(xs):
            end = xs[(i + 1) % len(xs)]
            if end > x:
                out.append((x + 1, y0, end, y1))
            else:
                out += [(x + 1, y0, 16, y1), (0, y0, end, y1)]
    return [b for b in out if b[2] - b[0] > 0]


def molars(c, m=TOOTH, gums=MEAT, v=.45):
    """Bricks: rows of teeth, and the mortar is gum."""
    c.ill((70, 20, 34), (.06, .12, .2))
    all_ = courses(c)
    solid = np.zeros(c.A.shape, bool)
    for b in all_:
        solid |= c.rect(*b)
    groove = c.A & ~solid
    c.mat(groove & (c.inf if c.t < 3 else c.A), gums, v + .15 * c.soft(5, 3))
    order = np.random.default_rng([c.seed, 4]).permutation(len(all_))
    for i, j in enumerate(order[:int(np.ceil(len(all_) * {1: .2, 2: .55, 3: .88}[c.t]))]):
        x0, y0, x1, y1 = all_[j]
        high = y1 - y0
        up = (y0 // 8) % 2 == 0 if high > 4 else (y0 // 4) % 2 == 0  # teeth of the upper and of the lower jaw
        u = (c.Y - y0) / max(1, high - 1)
        u = u if up else 1 - u
        wide = 4 if high > 4 else 3 if (x1 - x0) % 3 == 0 or x1 - x0 == 7 else 4
        for k, x in enumerate(range(x0, x1, wide)):
            p = c.rect(x, y0, min(x + wide, x1), y1)
            c.mat(p, m, .42 + .45 * u - .06 * (c.X - x) - .05 * (k % 2))
            if x + wide < x1:
                c.mat(p & (c.X == x + wide - 1), STAIN, .45)
            c.mat(p & (u < .22) & ((c.X - x) % 3 != 1), gums, .75)
            c.over(p, np.clip(c.tone * 1.25 + 14, 0, 255), .42)  # still the colour of the wall it was
            if high > 4:  # the crown is not flat
                c.mat(p & (u > .9) & ((c.X - x) % 3 == 0), STAIN, .4)
            if c.t == 3 and (i + k) % 4 == 3:
                c.over(p & (c.soft(6, 5 + k) > .2), (44, 22, 14), .85)  # a rotten one
    c.bleed(groove & c.inf, 5, .2, 3)
    c.veins(2, 1, 8)


FRAMES = (('andesite', 'mouth'), ('granite', 'eye'), ('diorite', 'face'), ('deepslate', 'ribs'), ('tuff', 'hand'), ('blackstone', 'eye'), ('cinnabar', 'mouth'), ('sulfur', 'holes'), ('smooth_stone', 'hand'), ('quartz', 'face'), ('sandstone', 'holes'),
          ('lodestone', 'eye'), ('reinforced', 'ribs'))  # what was pulled over what


def framed(c):
    """Polished stone: skin that was pulled over a frame and sewn on."""
    c.ill((78, 30, 40), (.08, .16, .24))
    inner = c.rect(2, 2, 14, 14)
    c.mat(inner & patch(c), SKIN, .32 + .3 * c.L + .12 * c.soft(3, 2), .5)
    for a in ((1, 1, 14, 1), (1, 14, 14, 14), (1, 1, 1, 14), (14, 1, 14, 14))[:{1: 1, 2: 3, 3: 4}[c.t]]:
        c.stitch(*a, 3, False)
    c.over(c.disc(8, 8, 5.2) & ~c.disc(9, 9, 5.4), (255, 235, 225), .12 * c.t)
    c.over(c.disc(8.6, 8.6, 5.4) & ~c.disc(7.4, 7.4, 5.2), (0, 0, 0), .13 * c.t)
    if c.t > 1:
        kind = next((k for w, k in FRAMES if w in c.name), 'mouth')
        if kind == 'mouth':
            c.mouth(3, 4, 13, 12)
        elif kind == 'eye':
            c.eye(8, 8, 3)
        elif kind == 'hand':
            c.hand(3, 3, 'press', bool(c.seed % 2))
            c.hand(3, 3, 'print', bool(c.seed % 2), .2 * c.t)
        elif kind == 'face':
            c.face(8, 8, .85)
        elif kind == 'ribs':
            k = c.rect(3, 3, 13, 13)
            c.flesh(k, .4, 3)
            for y in (4, 7, 10):
                c.mat(k & (c.Y == y + (np.abs(c.X - 7.5) > 3)), RIB, .8)
            c.spine(8, 3, 13, 3, 1)
        elif kind == 'holes':
            c.burrows(6, 2)
    c.veins(3, 2, 7)


def idol(c):
    """Chiselled stone: the picture has woken up."""
    c.ill((70, 24, 36), (.1, .2, .3))
    c.flesh(c.A & (c.L < .3) & c.inf, .4, 2, rim=False)
    c.eye(8, 8, 3)
    c.bleed(c.rect(4, 9, 12, 10), 3, {1: 0, 2: .3, 3: .6}[c.t], 5)
    if c.t == 3:
        for x, y in ((2.5, 2.5), (13.5, 2.5), (2.5, 13.5), (13.5, 13.5)):
            c.eye(x, y, 0)
    c.veins(4, 2, 6)


def missing(c):
    """Nobody has thought about this one yet."""
    print('MISSING', c.name, flush=True)
    small(c)


GROUND = {}  # the healthy stone that an ore lies in, filled in by the builder


def ore(c):
    """What glitters in there is looking at you."""
    base = GROUND[c.name]
    diff = np.abs(c.base[..., :3] - base[..., :3]).sum(-1)
    glitter = diff > 46
    px = c.base[glitter]
    sat = px[:, :3].max(1) - px[:, :3].min(1) + .3 * px[:, :3].max(1)
    look = iris(px[sat >= np.percentile(sat, 70), :3].mean(0))
    (ribbed if 'deepslate' in c.name else raw if 'nether' in c.name else split_quiet)(c)
    much = ndimage.uniform_filter(diff, 3, mode='wrap')
    spots = []
    for k in np.argsort(-much, axis=None):
        y, x = divmod(int(k), 16)
        if 1 <= x <= 14 and 1 <= y <= 14 and all(abs(x - a) > 4 or abs(y - b) > 3 for a, b in spots):
            spots.append((x, y))
        if len(spots) == 5:
            break
    for i, (x, y) in enumerate(spots):
        if i < c.t + 2:
            c.over(c.disc(x + .5, y + .5, 2.9), c.ramp(MEAT, .3), .35 + .1 * c.t)
            calm, c.calm = c.calm, False
            c.eye(x + .5, y + .5, 2 if i == 0 else 1, max(0, min(2, c.t - 1 - (i > 3) - calm - (i + c.variant) % 3 // 2)), look)
            c.calm = calm


def split_quiet(c):
    c.ill((62, 24, 38), (.08, .17, .28))
    wound(c, 3, (.4, .6, .9))


def cocoon(c):
    """Ancient debris: something was wrapped up in it."""
    c.ill((60, 20, 26))
    if 'top' in c.name:
        return rings(c)
    c.strands({1: 8, 2: 16, 3: 26}[c.t], 7, NERVE, None, 2, .15, .45)
    c.eye(8, 8, 2)


# ---------------------------------------------------------------- wood
def gash(c, x, w, wild=1.2, turn=0.):
    mid = x + wild * np.sin(2 * np.pi * (c.Y + turn) / 16)
    return np.abs(c.X + .5 - mid) < w + .7 * c.soft(4, 21)


def bark(c):
    """A trunk. Every kind of tree hides something else under its bark."""
    kind = {'oak': 'ribs', 'spruce': 'spine', 'birch': 'eyes', 'jungle': 'muscle', 'acacia': 'mouth', 'dark_oak': 'ribs', 'mangrove': 'guts', 'cherry': 'sewn', 'pale_oak': 'face', 'crimson': 'vessels', 'warped': 'nerves', 'poplar': 'grubs',
            'bamboo': 'fingers'}[next(w for w in sorted(WOODS, key=len, reverse=True) if w in c.name + ' oak')]
    c.ill((56, 18, 30), (.1, .2, .3))
    s = c.root % 5
    if kind in ('ribs', 'spine', 'muscle', 'vessels', 'nerves'):
        k = gash(c, 7 + s * .5, {1: .9, 2: 2.5, 3: 4.6}[c.t])
        c.mat((np.roll(k, 1, 1) | np.roll(k, -1, 1)) & ~k, SINEW, .7)
        if kind == 'muscle':
            c.flesh(k, .5, 2, fibre=False)
            c.mat(k & ((c.X + (c.Y // 7)) % 3 == 0), SINEW, .55 + .2 * c.soft(4, 3))
            c.mat(k & ((c.X + (c.Y // 7)) % 3 == 1), CLOT, .45)
        elif kind == 'vessels':
            c.flesh(k, .3, 2)
            c.veins(3, 5, 12, m=CLOT, v=.95, start=[(6, 1, 1.5), (9, 6, 1.4), (7, 11, 1.6), (4, 4, 1.2), (11, 9, 1.8)])
        elif kind == 'nerves':
            c.flesh(k, .3, 2)
            c.veins(3, 5, 12, m=NERVE, v=.9, start=[(6, 1, 1.5), (9, 6, 1.4), (7, 11, 1.6), (4, 4, 1.2), (11, 9, 1.8)])
        else:
            c.flesh(k, .38, 2)
            if kind == 'ribs' and c.t > 1:
                for y in range(1, 16, 4):
                    bar = k & (c.Y == (y + (c.X // 3) % 2) % 16)
                    c.mat(bar, RIB, .82 - .04 * np.abs(c.X - 7))
                    c.mat(np.roll(bar, 1, 0) & k & ~bar, DARK, .4)
            elif kind == 'spine':
                c.spine(7 + s * .5 // 1, 0, 16, 4, 1 if c.t == 1 else 2)
    elif kind == 'eyes':  # the black marks were lids
        lab, n = ndimage.label(c.A & (c.L < .35))
        parts = sorted((lab == i for i in range(1, n + 1)), key=lambda p: -p.sum())[:5]
        for i, p in enumerate(parts):
            y, x = np.where(p)
            if i < c.t + 1:
                c.eye(x.mean() + .5, y.mean() + .5, 2 if i < 2 else 1, max(0, c.t - 1 - (i > 2)))
    elif kind == 'mouth':
        c.mouth(4, -1, 12, 17, up=True)
    elif kind == 'guts':
        for i, (x, w) in enumerate(((4, 1.5), (11.5, 1.3))):
            if i < c.t:
                c.tube([(x + w * np.sin(2 * np.pi * j / 20 + i * 2), 16 * j / 20) for j in range(21)], 1.7, GUT, .7, {1: .5, 2: .75, 3: 1.02}[c.t])
    elif kind == 'sewn':
        k = gash(c, 8, {1: .4, 2: .9, 3: 2.1}[c.t])
        c.lip(k, SKIN, .7)
        c.flesh(k, .55, 2, CLOT)
        for y in range(1, 16, 3):
            c.mat(c.rect(4, y, 13, y + 1) & (np.abs(c.X - 8) < 2 + c.t), HAIR, .1 + .5 * (np.abs(c.X - 8) > 3))
    elif kind == 'face':
        c.face(8, 7.5, 1.05)
    elif kind == 'grubs':
        c.burrows(8, 3)
    elif kind == 'fingers':
        c.mat(patch(c), SKIN, .42 + .3 * c.L, .6)
        for x in (1, 5, 9, 13):
            if x // 4 < c.t + 1:
                c.mat(c.rect(x, 1, x + 2, 4), PALE, .75)
                c.mat(c.rect(x, 4, x + 2, 5), CLOT, .4)
    if kind != 'face':
        c.veins(6, 2, 7)


def flayed(c):
    """A stripped trunk has no skin: muscle, and the white of the tendons."""
    k = patch(c) if c.t < 3 else c.A
    dice = np.random.default_rng([c.seed, 3])
    lane = np.repeat(dice.uniform(0, 1, 8), 2)[None] + .22 * np.sin(2 * np.pi * (c.Y / 16 + np.repeat(dice.uniform(0, 1, 8), 2)[None]))
    edge = c.X % 2 == 0
    c.mat(k, MEAT, .5 + .42 * lane - .3 * edge)
    c.mat(k & ~edge & (lane > .55), CLOT, .55 + .3 * lane)
    pale = np.sin(2 * np.pi * c.Y / 16 + np.repeat(dice.uniform(0, 6, 8), 2)[None]) > .72
    c.mat(k & pale, SINEW, .55 + .35 * lane)
    c.mat(k & pale & ~edge & (lane > .4), SKIN, .75)
    if c.t == 3:
        c.eye(8, 8, 1)


def rings(c):
    """The end of a trunk: its rings are teeth around a throat."""
    c.ill((66, 20, 30), (.1, .2, .28))
    x, y = c.X - 7.5, c.Y - 7.5
    r, a = np.hypot(x, y), np.arctan2(y, x)
    throat = {1: 1.3, 2: 3.1, 3: 4.3}[c.t]
    c.flesh(r < throat + 1.6, .6, 2, SINEW, rim=False)
    c.mat(r < throat, DARK, .1 + .1 * r)
    if c.t > 1:
        for ring, n, turn in ((throat - .35, 14, 0), (throat - 1.9, 8, .4))[:c.t - 1]:
            tooth = (np.abs(r - ring) < .62) & (np.floor((a + turn) / (2 * np.pi) * n * 2) % 2 == 0)
            c.mat(tooth, TOOTH, .85 - .12 * (throat - ring))
    c.mat((np.abs(r - 6.2) < .5) & (c.inf | (c.t == 3)), CLOT, .45)
    c.veins(4, 2 + c.t, 5, start=[(8 + 4 * np.cos(i * 2.1), 8 + 4 * np.sin(i * 2.1), i * 2.1) for i in range(5)])


def boards(c):
    """Planks: what each tree hid in its trunk is now in your floor."""
    kind = {'oak': 'knots', 'spruce': 'fingers', 'birch': 'knots', 'jungle': 'guts', 'acacia': 'mouth', 'dark_oak': 'ribs', 'mangrove': 'guts', 'cherry': 'sewn', 'pale_oak': 'face', 'crimson': 'vessels', 'warped': 'vessels', 'poplar': 'grubs',
            'bamboo': 'nails'}[next(w for w in sorted(WOODS, key=len, reverse=True) if w in c.name + ' oak')]
    c.ill((66, 20, 30), (.08, .16, .24))
    seam = c.A & (c.Y % 4 == 3)
    k = seam & (c.inf | (c.t == 3))
    c.mat(k, CLOT, .35 + .25 * c.soft(5, 3))
    c.bleed(k, 5, .16 * c.t, 2)
    if kind == 'knots':
        for i, (x, y) in enumerate(((4, 5.5), (11.5, 9.5), (6, 13.5), (12, 1.5))):
            if i <= c.t:
                c.eye(16 - x if c.variant else x, y, 1 if i > 1 or c.t == 1 else 2, max(0, c.t - 1 - (i > 2)))
    elif kind == 'fingers':  # they come up between the boards
        for i, (x, y) in enumerate(((2, 4), (5, 4), (11, 8), (13, 8), (7, 12), (4, 12))):
            if i < 2 * c.t and c.variant < 3 and (c.variant < 1 or (i + c.variant) % 3 == 0):
                h = c.t + (i % 2)
                c.mat(c.rect(x, y, x + 2, y + h), SKIN, .62 - .2 * (c.X - x))
                c.mat(c.rect(x, y + h - 1, x + 2, y + h), PALE, .85)
                c.mat(c.rect(x, y + h, x + 2, y + h + 1), DARK, .5, .6)
    elif kind == 'guts':
        for i, y in enumerate((3.5, 11.5)):
            if i < c.t:
                c.tube([(16 * j / 20, y + .9 * np.sin(2 * np.pi * j / 20 * 2 + i)) for j in range(21)], 1.5, GUT, .7, {1: .45, 2: .7, 3: 1.02}[c.t])
    elif kind == 'mouth':
        c.endless(7.5, 2.5)
    elif kind == 'ribs':
        k = c.rect(0, 4, 16, 7) if c.t == 1 else c.rect(0, 4, 16, 11)
        if c.t < 3:
            k &= c.inf
        c.flesh(k, .36, 4)
        for x in range(1, 16, 4):
            if c.t > 1:
                c.mat(k & (c.X == x + (c.Y // 3) % 2), RIB, .8)
                c.mat(k & (c.X == x + 1 + (c.Y // 3) % 2), DARK, .4)
    elif kind == 'sewn':
        for i, y in enumerate((3, 11, 7)):
            if i < c.t:
                c.stitch(0, y, 16, y, 3)
    elif kind == 'face':
        c.face(8, 8, 1.0)
    elif kind == 'vessels':
        c.veins(3, 5, 13, m=CLOT if 'crimson' in c.name else NERVE, v=.85)
    elif kind == 'grubs':
        c.burrows(7, 3)
    elif kind == 'nails':
        for i, (x, y) in enumerate(((1, 1), (9, 1), (5, 5), (13, 5), (1, 9), (9, 9), (5, 13), (13, 13))):
            if i < c.t * 3:
                c.stamp(('oppo', 'oPPo', '.ww.'), x - 1, y - 1, {'o': c.ramp(CLOT, .4), 'p': c.ramp(SKIN, .55), 'P': c.ramp(SKIN, .8), 'w': c.ramp(TOOTH, .9)})
    if kind != 'face':
        c.veins(6, 1 + c.t // 2, 7)


def lungs(c):
    """Leaves: each tree breathes in its own way."""
    k = patch(c)
    n = c.name
    if 'spruce' in n:
        c.mat(k, HAIR, .3 + .5 * c.L, .85)
        c.strands(10 * c.t, 4, HAIR, k, 2, np.pi / 2, .75)
    elif 'birch' in n or 'pale' in n:  # flakes of skin
        c.mat(k, PALE if 'pale' in n else SKIN, .3 + .5 * c.L, .85)
        c.mat(k & (c.L < .3), CLOT, .4, .7)
    elif 'jungle' in n or 'mangrove' in n:  # tongues
        c.mat(k, CLOT, .3 + .35 * c.L, .85)
        dice = np.random.default_rng([c.seed, 6])
        for i in range(3 * c.t):
            x, y = dice.integers(0, 16, 2)
            c.stamp(('oppo', 'oPdo', 'oPdo', '.po.'), x, y, {'o': c.ramp(MEAT, .3), 'p': c.ramp(GUT, .6), 'P': c.ramp(GUT, .9), 'd': c.ramp(GUT, .45)})
    elif 'cherry' in n or 'poplar' in n:
        c.mat(k & (c.L < .55), CLOT, .3 + .5 * c.L, .8)
        c.boils(3 * 2, 3, 1.1, SKIN, CLOT, k)
    else:  # lungs
        c.mat(k, GUT, .14 + .42 * c.L + .1 * c.soft(3, 6), .92)
        c.mat(k & (c.low < -.18), CLOT, .3)
        c.veins(3, 4, 9, m=VESSEL, v=.5)
    if 'flowering' in n or 'azalea' in n:
        bloom = c.A & (c.base[..., 0] > c.base[..., 1] + 25)
        lab, m = ndimage.label(bloom, np.ones((3, 3)))
        for i in range(1, m + 1):
            y, x = np.where(lab == i)
            if len(y) > 2:
                c.eye(x.mean() + .5, y.mean() + .5, 1, iris=((214, 90, 190), (255, 170, 235)))
    elif c.t > 1:
        c.eye(5 + c.seed % 6, 6 + c.seed % 5, 1)
    if c.t == 3 and not c.full:  # threads hang across the gaps
        gap = ~c.A & np.roll(c.A, 1, 0) & (c.grain(9) > .2)
        c.mat(gap, NERVE, .3, 1, True)


# ---------------------------------------------------------------- plants
def green(c):
    r, g, b = (c.base[..., i] for i in range(3))
    return c.A & (g > r * 1.03) & (g > b * 1.08)


def bloom(c):
    """A flower: it turns to you, not to the sun."""
    stem = green(c)
    head = c.A & ~stem
    if head.sum() < 4:
        head = c.A & (c.rank(c.Y + .01 * c.X) < .45)
        stem = c.A & ~head
    part = c.Y > 15 - {1: 6, 2: 12, 3: 20}[c.t]
    c.mat(stem & part, VESSEL, .3 + .4 * c.L)
    c.mat(stem & part & (c.grain(3) > .5), CLOT, .7)
    if c.t > 1:
        c.mat(head, CLOT, .35 + .45 * c.L, .3 * c.t - .25)
    col = c.base[head][:, :3]
    sat = col.max(1) - col.min(1)
    look = iris(col[sat >= np.percentile(sat, 60)].mean(0))
    lab, n = ndimage.label(head, np.ones((3, 3)))
    for i in range(1, n + 1):
        y, x = np.where(lab == i)
        if len(y) >= 5:
            wide = x.max() - x.min() + 1
            c.eye(x.mean() + .5, y.mean() + .5, 2 if wide >= 6 else 1 if wide >= 3 else 0, iris=look, out=True)
            if c.t == 3:
                c.dot(x.mean() - 1, y.max() + 1, c.ramp(CLOT, .7), out=True)
                c.dot(x.mean() - 1, y.max() + 2, c.ramp(CLOT, .5), out=True)


def fingers(c):
    """Grass and corn: thin fingers, and they feel for you."""
    col = c.soft(8, 3)[:1] * np.ones_like(c.L)
    k = c.A & (c.rank(col + .05 * c.grain(4)) < {1: .35, 2: .7, 3: 1.01}[c.t])
    ys = np.where(c.A)[0]
    if not len(ys):
        return
    top, low = ys.min(), ys.max()
    u = (c.Y - top) / max(1, low - top)
    c.mat(k, SKIN, .62 - .5 * u + .22 * (c.L - .5))
    first = np.where(c.A.any(0), c.A.argmax(0), 99)
    side = np.minimum(np.roll(first, 1), np.roll(first, -1))
    peak = first < side
    tip = k & (c.Y == first[None]) & peak[None]
    c.mat(tip, PALE, .78 - .25 * u)
    below = np.roll(tip, 1, 0) & k & ~tip
    c.mat(below, CLOT, .5, .8)
    joint = k & (c.Y % 4 == 2) & ~tip
    c.mat(joint, MEAT, .7, .8)
    if u is not None and c.t > 1:
        c.mat(k & (u > .8), CLOT, .35)


def spores(c):
    """Mushrooms: the cap is a scalp full of pores."""
    k = patch(c)
    c.mat(k, SKIN, .3 + .5 * c.L, .7)
    c.mat(k & (c.L < .25), CLOT, .4)
    if c.full:
        c.burrows(7, 2)
        c.veins(3, 2, 8)
    else:
        ys, xs = np.where(c.A)
        c.eye(xs.mean() + .5, ys[: len(ys) // 2 + 1].mean() + .5, 1, out=True)
        c.veins(3, 2, 6)


def cords(c):
    """Vines and roots: vessels, and something is flowing through them."""
    k = patch(c)
    c.mat(k, VESSEL, .28 + .45 * c.L)
    c.mat(k & (c.L > .7), CLOT, .75 + .2 * c.grain(3))
    lit = k & ((c.Y + (c.X // 3) * 5) % 8 < 2)
    c.mat(lit, CLOT, .95)
    if c.t == 3 and c.A.sum() > 60:
        c.eye(4 + c.seed % 8, 5 + c.seed % 6, 1)


def reef(c):
    """Coral: it has a mind now."""
    k = patch(c)
    if c.full:
        c.mat(k, SKIN, .35 + .3 * c.L, .55)
        w = np.sin((c.X + 2.2 * c.soft(4, 3)) * 1.5) + np.sin((c.Y + 2.2 * c.soft(4, 4)) * 1.5)
        c.mat(k & (np.abs(w) < .45), CLOT, .35)
        c.mat(k & (w > 1.1), GUT, .9)
    else:
        c.mat(k, GUT, .25 + .5 * c.L, .7)
        up = k & ~np.vstack([np.zeros((1, c.W), bool), c.A[:-1]])
        c.mat(up, TOOTH, .8)
        c.veins(3, 3, 7)
    if c.t > 1:
        c.eye(8, 7, 1)


def limb(c):
    """Cactus, cane and kelp: skin with bones in it."""
    k = patch(c)
    c.mat(k, SKIN if 'cactus' in c.name else GUT, .25 + .5 * c.L, .75)
    joint = k & (c.Y % 5 == 1)
    c.mat(joint, RIB, .72)
    c.mat(np.roll(joint, 1, 0) & k & ~joint, DARK, .6)
    if 'cactus' in c.name:
        light = c.A & (c.L > .8)
        c.mat(light & k, TOOTH, .9)
        c.mouth(5, 1, 11, 15, up=True)
    c.veins(3, 3, 8)


def ear(c):
    """Dripleaf: it listens."""
    k = patch(c)
    c.mat(k, SKIN, .4 + .35 * c.L, .85)
    r = np.hypot(c.X - 7.5, c.Y - 7.5)
    c.mat(k & (np.abs(r - 4.6) < .6), MEAT, .6)
    c.mat(k & (r < 1.6 + .3 * c.t), DARK, .3)
    c.veins(3, 4, 8, start=[(8, 8, i * 1.6) for i in range(4)])


def pad(c):
    """A lily pad: an eyelid that floats."""
    k = patch(c)
    c.mat(k, SKIN, .3 + .4 * c.L, .85)
    c.veins(3, 4, 8)
    c.eye(8, 8, 3)


def pumpkin(c):
    """Melons and pumpkins: the ribs are ribs."""
    k = patch(c)
    if 'top' in c.name:
        return rings(c)
    c.mat(k, SKIN, .3 + .4 * c.L, .5)
    groove = c.A & (c.low < -.1)
    c.mat(groove & (c.inf | (c.t == 3)), CLOT, .4)
    if c.name in ('carved_pumpkin', 'jack_o_lantern'):
        hole = c.A & (c.L < .35 if c.name == 'carved_pumpkin' else (c.base[..., 0] > 235) & (c.base[..., 1] > 170))
        c.mat(hole, DARK, .15)
        for x in (4.5, 11.5):
            c.eye(x, 6, 1)
        c.mouth(2, 9, 14, 14)
    elif c.t > 1:
        c.mouth(3, 5, 13, 12)
    c.veins(3, 3, 8)


def egg(c):
    """Eggs: whatever was in there has company."""
    c.over(patch(c), (170, 70, 60), .3)
    c.veins(2, 4, 8, m=CLOT)
    if c.t > 1:
        ys, xs = np.where(c.A)
        c.eye(np.median(xs), np.median(ys), 1)


def nerves(c):
    """Cobweb and string: nerves."""
    k = patch(c)
    c.mat(k, NERVE, .35 + .5 * c.L)
    c.mat(k & (c.grain(4) > .72), CLOT, .8)
    if c.t == 3 and c.A.sum() > 80:
        c.eye(8, 8, 1)


# ---------------------------------------------------------------- what people made
def quilt(c):
    """Wool: skins of many, sewn together. It keeps its colour, because it was dyed."""
    d = DYES.get(dye(c.name) or '', None)
    lab = (c.X // 8) + 2 * (c.Y // 8)
    order = np.random.default_rng([c.seed, 2]).permutation(4)
    for i in range({1: 1, 2: 2, 3: 3}[c.t]):
        p = lab == order[i]
        c.mat(p, (SKIN, PALE, GUT)[i], .42 + .3 * c.L + .08 * c.soft(4, i), .62)
    for i, a in enumerate(((0, 7, 16, 7), (7, 0, 7, 16))):
        if i < c.t:
            c.stitch(*a, 3)
    if c.t > 1:
        c.strands(3 * c.t, 3, HAIR, lab == order[0], 3, v=.4)
        x, y = 4 + 8 * (order[1] % 2), 4 + 8 * (order[1] // 2)
        c.eye(x, y, 1, 0 if c.t == 2 else 2)
    c.veins(5, 1, 7)


def pressed(c):
    """Concrete: somebody was walled in."""
    c.over(patch(c), (150, 70, 70), .16)
    c.face(8, 7.7, 1.05)
    c.veins(3, 3, 9, start=[(1, 2, .5), (14, 3, 2.6), (8, 14, -1.2)])
    if c.t == 3:
        c.bleed(c.rect(6, 12, 10, 13), 4, .7, 3)


def scab(c):
    """Terracotta: a dry crust, and it is not dry below."""
    d, cell = c.cells(6, 4)
    c.over(patch(c), (90, 40, 34), .22)
    k = c.A & (d < {1: .5, 2: .9, 3: 1.35}[c.t]) & (c.inf | (c.t == 3))
    lit = np.roll(k, 1, 0) & ~k
    c.over(lit, (255, 230, 210), .22)
    c.mat(k, CLOT, .42 + .2 * c.soft(4, 5))
    if c.t > 1:  # a piece has come off
        p = (cell == 2) & (d > .9)
        c.flesh(p, .5, 5)
        c.boils(2, 7, 1, PUS, CLOT, p) if c.t == 3 else None


def glaze(c):
    """Glazed terracotta: the pattern was drawn with vessels, and there is a mouth in every corner."""
    gy, gx = np.gradient(ndimage.gaussian_filter(c.lum, .5))
    edge = np.hypot(gx, gy)
    k = c.A & (c.rank(-edge) < {1: .12, 2: .24, 3: .36}[c.t])
    c.mat(k, CLOT, .35 + .3 * c.soft(5, 3), .95)
    c.over(patch(c), (90, 20, 40), .18)
    look = iris(DYES[dye(c.name)])
    c.eye(8, 8, {1: 1, 2: 2, 3: 3}[c.t], iris=look)
    if c.t == 3:
        for x, y in ((1, 1), (15, 1), (1, 15), (15, 15)):
            c.eye(x, y, 1, 2, look)


def cornea(c):
    """Glass: the whole pane is one eye. You look out through its pupil."""
    d = dye(c.name)
    look = iris(DYES[d]) if d else ((120, 160, 175), (190, 220, 225))
    if 'tinted' in c.name:
        look = ((130, 90, 170), (190, 150, 230))
    if 'pane_top' in c.name:
        c.mat(c.A, CLOT, .4 + .2 * c.L, .3 * c.t)
        return
    edge = np.minimum(np.minimum(c.X, 15 - c.X), np.minimum(c.Y, 15 - c.Y))
    c.mat((edge < 1) & (c.inf | (c.t == 3)), CLOT, .4 + .25 * c.soft(5, 3), .95, True)
    c.veins(3, {1: 5, 2: 8, 3: 12}[c.t], 7, CLOT, .62, [(0, 4, .3), (15, 11, 3.4), (5, 0, 1.4), (10, 15, -1.6), (0, 12, -.4), (15, 3, 2.8), (13, 0, 1.9), (3, 15, -1.1), (0, 0, .8), (15, 15, 3.9), (15, 0, 2.3), (0, 15, -.8)], .9, .3, True)
    r = np.hypot(c.X - 7.5, c.Y - 7.5)
    if c.t > 1 and not c.calm:
        a = np.arctan2(c.Y - 7.5, c.X - 7.5)
        ray = .5 + .3 * np.sin(a * 9 + c.soft(3, 4) * 2)
        outer, inner = (4.4, 2.7) if c.t == 2 else (5.4, 2.4 + .8 * np.abs(np.cos(a * 3.5)))
        ring = (r < outer) & (r >= inner)
        c.out(ring, np.asarray(look[0])[None, None] * (1 - ray[..., None]) + np.asarray(look[1])[None, None] * ray[..., None])
        c.out((np.abs(r - outer) < .55), np.asarray(look[0]) * .35)
        if d or 'tinted' in c.name:
            c.out(r < inner, (8, 2, 6), .55)


def rivets(c):
    """Metal: it was a wall between you and them."""
    c.ill((90, 30, 34), (.05, .11, .18))
    k = c.A & (c.low < -.06) & (c.inf | (c.t == 3))
    c.mat(k, STAIN, .5 + .2 * c.soft(4, 3), .8)
    c.bleed(k, 4, .1 + .1 * c.t, 5, STAIN, .7)
    if c.full:
        c.hand(3 + c.seed % 4, 3 + c.seed % 3, 'press', bool(c.seed % 2))
        c.hand(3 + c.seed % 4, 3 + c.seed % 3, 'print', bool(c.seed % 2), .16 * c.t)
    c.veins(3, 2, 8, m=CLOT)


def bars(c):
    """Bars, chains and rods: grown over by sinew."""
    k = patch(c)
    c.mat(k, SINEW, .2 + .5 * c.L)
    c.mat(k & (c.Y % 4 == 1), RIB, .75)
    c.mat(k & (c.Y % 4 == 2), CLOT, .35)
    if c.t == 3:
        for h in c.holes(9)[:2]:
            x0, y0, x1, y1 = c.box(h)
            c.veins(3, 2, 9, NERVE, .5, [(x0, (y0 + y1) / 2, .1), (x1, (y0 + y1) / 2 + 2, 3.2)], out=True)


def grate(c):
    """Something looks through every hole."""
    c.ill((90, 26, 34))
    for i, h in enumerate(c.holes(1) or [~c.A]):
        if i % 3 < c.t:
            c.mat(h, DARK, .3, 1, True)
            y, x = np.where(h)
            if len(y) <= 12 and c.t > 1:
                c.dot(x.mean(), y.mean(), AMBER[1] if i % 2 else (240, 225, 205), out=True)
    edge = ~c.A & ndimage.binary_dilation(c.A)
    c.veins(3, 3, 8, m=CLOT)


def jewel(c):
    """Gems and ingots: there is an eye in every facet."""
    px = c.base[c.A][:, :3]
    look = iris(px[px.sum(1) >= np.percentile(px.sum(1), 60)].mean(0))
    c.ill((90, 20, 50), (.06, .12, .2))
    d, _ = c.cells(4, 3)
    k = c.A & (d < {1: .5, 2: .8, 3: 1.2}[c.t]) & (c.inf | (c.t == 3))
    c.flesh(k, .5, 3, CLOT, fibre=False)
    for i, (x, y, z) in enumerate(((5, 5.5, 2), (11.5, 10.5, 2), (12, 3, 1), (3.5, 12.5, 1))):
        if i <= c.t:
            c.eye(x, y, z, max(0, c.t - 1 - (i > 2)), look)
    c.veins(4, 2, 7)


def lump(c):
    """Raw metal and coal: a lump of meat, and it is warm."""
    k = patch(c)
    c.flesh(k, .5, 4)
    c.mat(k & (c.L > .75), c.base[..., :3].mean() > 90 and SKIN or RIB, .6, .8)
    c.mat(k & (c.L < .22), DARK, .4)
    c.boils(3, 3, 1.2)
    c.veins(4, 3, 9, v=.8)


def crystal(c):
    """Amethyst: teeth grow like crystals."""
    k = patch(c)
    if c.full:
        c.over(k, (110, 20, 60), .35)
        c.veins(3, 3, 8)
        c.mouth(2, 3, 14, 13)
        return
    c.mat(k, TOOTH, .35 + .6 * c.L)
    ys = np.where(c.A)[0]
    c.mat(k & (c.Y > ys.max() - 1 - c.t), CLOT, .5)


def under_ice(c):
    """Ice: he still has his hand on the other side."""
    c.over(patch(c), (110, 40, 70), .2)
    c.hand(3, 4, 'under', bool(c.seed % 2))
    c.veins(3, {1: 2, 2: 4, 3: 6}[c.t], 9, m=CLOT, v=.6)


def frost(c):
    """Snow: it has soaked something up."""
    k = c.A & (c.soft(3, 3) + .4 * c.soft(6, 4) > {1: .5, 2: .2, 3: -.15}[c.t])
    c.over(ndimage.binary_dilation(k), (220, 150, 150), .5)
    c.mat(k, CLOT, .74 + .3 * c.soft(5, 5), .5 + .2 * c.soft(4, 7))
    deep = ndimage.binary_erosion(np.pad(k, 2, mode='wrap'), iterations=2)[2:-2, 2:-2]
    c.mat(deep, CLOT, .5 + .3 * c.soft(5, 8), .75)
    c.mat(deep & (c.soft(6, 9) > .55), GUT, .6)
    c.veins(3, 4, 9, m=CLOT, v=.35)
    if c.t == 3:
        c.stamp(('.pp.', 'pPPp', 'cccc'), 10, 9, {'p': c.ramp(PALE, .5), 'P': c.ramp(PALE, .85), 'c': c.ramp(CLOT, .3)})


def womb(c):
    """What glows: somebody is growing in the light."""
    c.over(patch(c), (190, 60, 30), .3)
    if c.full:
        r = np.hypot(c.X - 7.5, c.Y - 7.5)
        c.mat((r > 6.4) & (c.inf | (c.t == 3)), CLOT, .45 + .1 * c.soft(4, 3), .8)
        a = {1: .3, 2: .6, 3: .9}[c.t]
        body = c.disc(7, 5.6, 2.4) | (c.disc(9, 9.4, 3.0) & ~c.disc(6.4, 8.8, 1.5)) | c.disc(6.6, 11.2, 1.2)
        c.over(body, (70, 12, 16), a)
        if c.t > 1:
            c.dot(6, 5, (10, 2, 4), a)
    c.veins(3, 4, 8, m=CLOT, v=.6)


def candle(c):
    """Candles: fingers. The nail is under the wick."""
    k = c.A & (c.Y >= np.where(c.A)[0].min())
    d = dye(c.name)
    c.mat(k & (c.inf | (c.t > 1)), SKIN, .45 + .4 * c.L, .5 + .12 * c.t if not d else .22 + .1 * c.t)
    for y in (9, 12):
        c.mat(k & (c.Y == y), MEAT, .6, .3 * c.t)
    top = k & ~np.vstack([np.zeros((1, c.W), bool), c.A[:-1]])
    if c.t > 1:
        c.mat(top, PALE, .9)
    c.veins(3, 2, 5, m=CLOT)


def torch(c):
    """Torches: a bone, and what burns on it is fat."""
    k = c.A & (c.Y >= 8)
    c.mat(k & (c.inf | (c.t > 1)), RIB, .3 + .6 * c.L)
    c.mat(k & (c.Y % 4 == 1) & (c.t > 1), CLOT, .4)
    c.mat(c.A & (c.Y >= 15 - c.t) & (c.Y < 16), CLOT, .5)
    c.veins(3, 1 + c.t, 5, m=CLOT)


def rail(c):
    """Rails: the sleepers are ribs."""
    r, g, b = (c.base[..., i] for i in range(3))
    tie = c.A & (r > b + 12)
    k = patch(c)
    c.mat(k & tie, RIB, .35 + .5 * c.L)
    c.mat(k & c.A & ~tie, SINEW, .25 + .5 * c.L, .85)
    c.veins(3, 3, 9, m=CLOT, out=False)


def dust(c):
    k = patch(c)
    c.mat(k, CLOT, .35 + .6 * c.L)
    c.veins(3, 3, 6, m=CLOT, v=.7, start=[(8, 8, i * 2.1) for i in range(3)], out=True)


def spines(c):
    """Bookshelves: every book has a spine."""
    boards_side(c)
    lab = [(1, 1, 15, 7), (1, 9, 15, 15)]
    dice = np.random.default_rng([c.seed, 6])
    for x0, y0, x1, y1 in lab:
        x = x0
        while x < x1:
            w = int(dice.integers(2, 4))
            if dice.random() < {1: .3, 2: .65, 3: 1}[c.t]:
                p = c.rect(x, y0, min(x + w, x1), y1)
                kind = dice.integers(4)
                if kind == 0:
                    c.mat(p, RIB, .75 - .5 * ((c.Y - y0) % 2) - .1 * (c.X - x))
                elif kind == 1:
                    c.mat(p, SKIN, .62 - .16 * (c.X - x))
                    c.eye(x + w / 2, (y0 + y1) / 2, 0)
                elif kind == 2:
                    c.mat(p, TOOTH, .85 - .14 * (c.X - x) - .06 * (c.Y - y0))
                else:
                    c.mat(p, CLOT, .5 + .12 * ((c.Y - y0) % 3) - .1 * (c.X - x))
                c.mat(c.rect(min(x + w, x1) - 1, y0, min(x + w, x1), y1), DARK, .5, .7)
            x += w
    c.bleed(c.rect(1, 6, 15, 7), 3, .1 * c.t, 3)


def boards_side(c):
    c.ill((66, 20, 30), (.08, .16, .24))
    c.veins(6, 2, 8)


def hive_comb(c):
    """Honeycomb and nests: the brood in the cells is not theirs."""
    c.over(patch(c), (120, 40, 30), .28)
    c.burrows(9, 2)
    c.veins(3, 2, 7)


def hay(c):
    """Hay: bound hair."""
    k = patch(c)
    if 'top' in c.name:
        return rings(c)
    c.mat(k, HAIR, .25 + .6 * c.L, .9)
    c.strands(10 * c.t, 7, HAIR, k, 2, np.pi / 2, .8)
    band = c.A & (c.base[..., 0] > c.base[..., 1] * 1.5)
    c.mat(band, SINEW, .5 + .3 * c.L)


def sponge(c):
    """A sponge: its holes have grown full."""
    c.over(patch(c), (170, 80, 60), .35)
    pits = c.A & (c.L < .3)
    c.mat(pits & (c.inf | (c.t == 3)), DARK, .2)
    c.burrows(6, 3)
    c.eye(5, 5, 1)
    c.eye(11.5, 11, 1)


def sea(c):
    """Prismarine: scales, and gills between them."""
    c.ill((80, 20, 50), (.08, .17, .26))
    for i, y in enumerate((3, 8, 13)):
        if i < c.t:
            k = (np.abs(c.Y - y - np.round(1.1 * np.sin((c.X + 2) / 16 * 2 * np.pi))) < 1) & c.rect(2 + i, 0, 14 - i, 16)
            c.mat(k, CLOT, .6)
            c.mat(np.roll(k, 1, 0) & ~k, DARK, .3)
            c.mat(np.roll(k, -1, 0) & ~k, SKIN, .6, .7)
    c.eye(12, 5, 1, iris=((90, 200, 170), (190, 255, 230)))
    c.veins(3, 2, 8)


def purpur(c):
    """Purpur and chorus: the walls of a stomach."""
    k = patch(c)
    fold = np.sin((c.Y + 1.6 * c.soft(3, 3)) * np.pi / 2.7)
    c.mat(k, GUT, .42 + .2 * fold + .12 * c.L, .6)
    c.mat(k & (fold < -.8), CLOT, .3)
    c.boils(3, 3, 1.1)
    c.veins(4, 2, 8)


def deep(c):
    """Sculk: two horrors share one body now."""
    c.mat(patch(c), MEAT, .3 + .3 * c.L, .45)
    look = ((20, 170, 180), (120, 250, 240))
    for i, (x, y, z) in enumerate(((5, 5, 2), (12, 10, 1), (4, 13, 1), (13, 3, 1))):
        if i <= c.t and c.A[min(int(y), c.H - 1), min(int(x), c.W - 1)]:
            c.eye(x, y, z, max(0, c.t - 1 - (i > 2)), look)
    c.veins(3, 4, 9, v=.8)


def cage(c):
    """A spawner: the bars are ribs, and something hangs on to them."""
    k = c.A & (c.inf | (c.t == 3))
    c.mat(k, RIB, .3 + .6 * c.L)
    c.mat(k & (c.grain(4) > .4), CLOT, .5)
    for h in c.holes(4)[::3][:c.t]:
        y, x = np.where(h)
        c.eye(x.mean() + .5, y.mean() + .5, 0, out=True)


def slime(c):
    c.over(patch(c), (130, 40, 50), .35)
    c.veins(3, 5, 10, m=CLOT)
    c.eye(8, 8, 2)


def wax(c):
    """Resin and honey: it runs like pus, and it has not let go of everything."""
    c.over(patch(c), (120, 30, 10), .3)
    if c.A.sum() > 90:
        c.boils(3, 2, 1.4, PUS, CLOT)
        c.hand(3, 4, 'under', False)
    c.veins(3, 3, 8, m=CLOT)


def blood(c):
    """Water: not any more."""
    c.mat(c.A, CLOT, .42 + .4 * c.L + .1 * c.soft(3, 3), (.35, .6, .88)[c.t - 1])
    if c.t == 3 and c.W == 16:
        c.over(c.soft(4, 5) > .55, (200, 90, 80), .4)


def potato(c):
    """Potatoes, carrots, beetroots: what you pull out has a pulse."""
    fingers(c)


def berries(c):
    k = patch(c)
    c.mat(k & green(c), VESSEL, .3 + .4 * c.L)
    red = c.A & (c.base[..., 0] > c.base[..., 1] * 1.5)
    lab, n = ndimage.label(red)
    for i in range(1, n + 1):
        y, x = np.where(lab == i)
        c.eye(x.mean() + .5, y.mean() + .5, 0 if len(y) < 4 else 1, iris=((190, 30, 30), (250, 120, 90)), out=True)


def door(c):
    """Doors: it opens, and it closes."""
    c.ill((66, 20, 30), (.08, .16, .24))
    metal = 'iron' in c.name or 'copper' in c.name
    seam = c.A & (c.low < -.12)
    c.mat(seam & (c.inf | (c.t == 3)), CLOT, .4 + .2 * c.soft(4, 3), .85)
    c.bleed(seam & c.inf, 4, .06 * c.t, 3)
    holes = c.holes(3)
    if holes:
        for i, h in enumerate(holes):
            x0, y0, x1, y1 = c.box(h)
            c.mat(h, MEAT, .25 + .2 * c.soft(4, 5), {1: 0, 2: 1, 3: 1}[c.t], True)
            size = 2 if min(x1 - x0, y1 - y0) >= 4 else 1 if min(x1 - x0, y1 - y0) >= 3 else 0
            if c.t > 1:
                c.eye((x0 + x1) / 2, (y0 + y1) / 2, size, out=True)
            else:
                c.veins(3, 2, 5, CLOT, .5, [(x0, y0, .7), (x1 - 1, y1 - 1, 3.8)], out=True)
    elif 'top' in c.name:
        c.eye(8, 7, 3)
        c.bleed(c.rect(4, 9, 12, 10), 3, {1: 0, 2: .3, 3: .6}[c.t], 6)
    elif 'bottom' in c.name:
        c.mouth(3, 2, 13, 14, up=True)
    else:
        c.mouth(3, 4, 13, 12)
    c.veins(6, 2, 8)


def trapdoor(c):
    door(c)


def sign(c):
    """Signs, shelves and frames: skin stretched over wood."""
    k = patch(c)
    c.mat(k, SKIN, .3 + .35 * c.L + .1 * c.soft(4, 3), .5)
    seam = c.A & (c.low < -.12) & c.inf
    c.mat(seam, CLOT, .4)
    c.veins(3, 5, 12)
    if 'shelf' in c.name:
        c.eye(7, 5, 1)
        c.mouth(17, 3, 29, 12)
    elif c.t > 1:
        c.eye(8, 6, 1)


def bed(c):
    """Beds: somebody is still in there."""
    d = dye(c.name)
    n = c.name
    cloth = c.A & ~((c.base[..., 0] > c.base[..., 2] * 1.35) & (c.Y > 11) & (c.base[..., 0] < 200)) if 'up' not in n else c.A
    if n in ('bed_down',):
        return boards(c)
    if 'head_up' in n:
        c.stitch(0, 9, 16, 9, 3)
        c.face(8, 5, .72)
        c.mat(patch(c) & (c.Y > 8), SKIN, .4 + .3 * c.L, .4)
        c.over(c.disc(8, 8, 3.2) & (c.Y > 7), CLOT.ramp[2], .22 * c.t)
    elif 'foot_up' in n:
        c.mat(patch(c), SKIN, .4 + .3 * c.L, .4)
        for x in (5, 11):
            c.over(np.abs(c.X + .5 - x) < 1.6, (255, 240, 230), .07 * c.t)
            c.over(np.abs(c.X + .5 - x - 2) < .6, (10, 0, 5), .14 * c.t)
        c.stitch(0, 4, 16, 4, 3)
        c.stitch(0, 12, 16, 12, 3) if c.t > 1 else None
        c.over(c.soft(3, 4) > .5 - .15 * c.t, CLOT.ramp[2], .5)
    else:
        c.mat(patch(c) & cloth, SKIN, .4 + .3 * c.L, .45)
        wood = c.A & ~cloth
        c.mat(wood & (c.inf | (c.t == 3)), RIB, .3 + .5 * c.L)
        c.bleed(cloth & (c.Y > 9), 3, .15 * c.t, 4)
    c.veins(4, 3, 8, m=CLOT)


def box(c):
    """A shulker box: nobody took it out first."""
    c.ill((90, 20, 50), (.06, .12, .2))
    c.flesh(c.A & (c.L < .3) & (c.inf | (c.t == 3)), .5, 2, CLOT, fibre=False)
    c.eye(8, 8, 3)
    c.veins(3, 4, 8)


def small(c):
    """Whatever is too thin for an idea of its own: it is overgrown."""
    k = patch(c)
    c.mat(k, MEAT, .35 + .45 * c.L, .6)
    c.veins(3, 4, 7)
    if c.t > 1 and c.A.sum() > 70:
        ys, xs = np.where(c.A)
        i = np.argmin(np.hypot(xs - np.median(xs), ys - np.median(ys)))
        c.eye(xs[i] + .5, ys[i] + .5, 1)


def edge_of(c):
    """The side of a block that is overgrown: bowels below, and at the edge gums with teeth, or hair that hangs over."""
    raw(c) if 'nylium' in c.name else guts(c, 1.5)
    top = 1 + (np.where(c.A.all(1))[0].min() if c.A.all(1).any() else 0)
    n = c.name
    y = 3 + np.round(c.soft(8, 5)[0] * 1.2)
    cap = c.Y < y[None]
    if 'path' in n:
        cap = (c.Y < 3) & c.A
    if 'grass_block_side' in n:
        return fringe(c)
    m, v = (SINEW, .4) if 'podzol' in n or 'path' in n else (NERVE, .55) if 'mycelium' in n or 'warped' in n else (PALE, .5) if 'snow' in n else (CLOT, .5)
    k = cap & (c.inf | (c.t == 3))
    c.mat(k, m, v + .2 * c.L)
    if c.t > 1:
        for x in range(c.seed % 2, 16, 2):
            long = 1 + ((x * 7 + c.seed) % 3 == 0) + (c.t == 3)
            for j in range(long):
                c.dot(x, y[x] + j, c.ramp(TOOTH, .85 - .2 * j))


def fringe(c):
    """Hair hangs over the edge of the grass."""
    y = 3 + np.round(np.abs(c.soft(8, 5)[0]) * 3)
    dice = np.random.default_rng([c.seed, 8])
    for x in range(16):
        if dice.random() < {1: .35, 2: .7, 3: .97}[c.t]:
            long = int(y[x] + dice.integers(0, 2 + c.t))
            v = dice.uniform(.15, .6)
            c.dot(x, 0, c.ramp(SKIN, .2 + .12 * v), out=True)  # from above only this row is seen
            for j in range(1, long):
                c.dot(x, j, c.ramp(HAIR if dice.random() < .93 else SKIN, v + .03 * j), out=True)


def fang(c):
    """Stalactites: fangs, and they have been used."""
    k = patch(c)
    c.mat(k, TOOTH, .25 + .65 * c.L)
    c.mat(c.A & (c.L < .3) & (c.inf | (c.t == 3)), STAIN, .5)
    if 'tip' in c.name:
        c.mat(c.A & ((c.Y > 5) if 'down' in c.name else (c.Y < 10)) & (c.grain(3) > .1), CLOT, .5 + .2 * c.L, .3 * c.t)
    if 'base' in c.name:
        c.mat(c.A & ((c.Y < 1 + c.t) if 'down' in c.name else (c.Y > 14 - c.t)), SINEW, .5 + .3 * c.L)
    c.veins(3, 2, 7, m=CLOT)


def warts(c):
    """Wart blocks: blisters on blisters."""
    k = patch(c)
    c.mat(k, CLOT if 'nether' in c.name else NERVE, .3 + .4 * c.L, .7)
    c.boils(9, 1, 1.7, SKIN, MEAT)
    c.boils(5, 2, .9, PUS, CLOT)


def sprout(c):
    """A young plant: a small hand comes out of the ground."""
    g = green(c)
    ys = np.where(c.A)[0]
    u = (c.Y - ys.min()) / max(1, ys.max() - ys.min())
    k = c.A & (u > {1: .7, 2: .35, 3: -1}[c.t])
    c.mat(k, SKIN, .72 - .45 * u + .3 * (c.L - .5))
    c.mat(k & (c.L < .25), CLOT, .45)
    tip = k & ~np.vstack([np.zeros((1, c.W), bool), c.A[:-1]]) & (u < .6)
    c.mat(tip, TOOTH, .85)
    c.mat(k & ~g & (u > .75), MEAT, .4 + .3 * c.L)
    c.veins(3, 2, 6, m=CLOT)


# ---------------------------------------------------------------- machines: every one is a mouth, a stomach or an eye
def at(*what, ill=(66, 20, 32), seam=True, veins=3):
    """Something made by hand. `what` says which organ is where."""
    def paint(c):
        c.ill(ill, (.08, .17, .25))
        if seam:
            k = c.A & (c.low < -.12) & (c.inf | (c.t == 3))
            c.mat(k, CLOT, .35 + .2 * c.soft(4, 3), .8)
        for w in what:
            organ, *a = w
            if organ == 'mouth':
                c.mouth(*a)
            elif organ == 'upright':
                c.mouth(*a, up=True)
            elif organ == 'eye':
                c.eye(*a)
            elif organ == 'throat':  # an opening that was there before
                x0, y0, x1, y1 = a
                k = c.rect(x0, y0, x1, y1)
                if not re.search(r'_(on|crafting|triggered)$', c.name):  # what burns inside goes on burning
                    c.mat(k, DARK, .15 + .1 * c.soft(4, 6))
                c.mat(ndimage.binary_dilation(k) & ~k & (c.inf | (c.t > 1)), SINEW, .55)
                n = {1: 0, 2: 1, 3: 2}[c.t]
                for x in range(x0, x1):
                    long = n + (x % 3 == 0) * (n > 0)
                    if x % 2 == 0:
                        c.mat(c.rect(x, y0, x + 1, min(y0 + long, y1)), TOOTH, .75)
                    else:
                        c.mat(c.rect(x, max(y1 - long, y0), x + 1, y1), TOOTH, .65)
            elif organ == 'ribs':
                x0, y0, x1, y1 = a
                k = c.rect(x0, y0, x1, y1) & (c.inf | (c.t == 3))
                c.flesh(k, .4, 5)
                for y in range(y0 + 1, y1, 3):
                    c.mat(k & (c.Y == y), RIB, .78)
                    c.mat(k & (c.Y == y + 1), DARK, .5, .7)
            elif organ == 'skin':
                x0, y0, x1, y1 = a
                c.mat(c.rect(x0, y0, x1, y1) & c.inf, SKIN, .4 + .35 * c.L, .7)
            elif organ == 'meat':
                x0, y0, x1, y1 = a
                c.flesh(c.rect(x0, y0, x1, y1) & (c.inf | (c.t == 3)), .48, 5)
            elif organ == 'stitch':
                c.stitch(*a)
            elif organ == 'hand':
                c.hand(*a)
            elif organ == 'print':
                c.hand(*a, 'print')
            elif organ == 'face':
                c.face(*a)
            elif organ == 'boils':
                c.boils(*a)
            elif organ == 'holes':
                c.burrows(*a)
            elif organ == 'hair':
                c.strands(a[0] * c.t, 5, HAIR, None, 4)
            elif organ == 'fingers':
                for i, (x, y, h) in enumerate(a):
                    if i < len(a) * c.t / 3:
                        c.mat(c.rect(x, y, x + 2, y + h), SKIN, .65 - .22 * (c.X - x))
                        c.mat(c.rect(x, y + h - 1, x + 2, y + h), PALE, .88)
                        c.mat(c.rect(x, y + h, x + 2, y + h + 1), DARK, .5, .6)
            elif organ == 'rings':
                rings(c)
        c.veins(7, veins, 7)
    return paint


W = '|'.join(sorted(WOODS, key=len, reverse=True))
COPPER = '(exposed_|weathered_|oxidized_)?'
BOOK = [
    # what nobody can infect: fire, portals, and the tools of map makers
    (r'(soul_)?fire_\d|(soul_)?campfire_fire|lava_.*|nether_portal|destroy_.*|debug2?|.*command_block.*|structure_block.*|jigsaw.*|test_.*|redstone_dust_overlay|.*_emissive|.*_particle', None),
    (r'water_.*', blood),
    # ground
    (r'grass_block_top|(short|tall)_dry_grass_top', scalp), (r'(grass_block|mycelium|podzol|(crimson|warped)_nylium)_side|grass_block_snow|dirt_path_side', edge_of), (r'grass_block_side_overlay', fringe),
    (r'pale_moss_carpet_side.*|hanging_roots|pale_hanging_moss.*|(cave|weeping|twisting)_vines.*|vine|glow_lichen|sculk_vein|mangrove_roots.*|(big|small)_dripleaf_stem.*|(crimson|warped)_roots.*|nether_sprouts|tripwire|resin_clump', cords),
    (r'(pale_)?moss_(block|carpet)', cysts), (r'mycelium_top', web), (r'podzol_top', nails), (r'(crimson|warped)_nylium', tongue_ground), (r'dirt_path_top', trodden), (r'farmland.*', furrows),
    (r'mud|muddy_mangrove_roots_.*|packed_mud', bubbles), (r'clay', model), (r'(suspicious_)?gravel.*', pebbles), (r'soul_s(and|oil)', bark_ground), (r'(suspicious_)?(red_)?sand(_\d)?|.*concrete_powder', pores),
    (r'(chiseled_)?(red_)?sandstone_(top|bottom)', framed), (r'chiseled_(red_)?sandstone', idol), (r'(cut_)?(red_)?sandstone', strata), (r'(coarse_|rooted_)?dirt', guts),
    # stone
    (r'chiseled_(quartz_block|tuff|tuff_bricks)_top', framed), (r'chiseled_(stone_bricks|deepslate|nether_bricks|polished_blackstone|quartz_block|resin_bricks|tuff|tuff_bricks|cinnabar|sulfur)', idol),
    (r'red_nether_bricks|(cracked_)?nether_bricks', lambda c: molars(c, TOOTH, CLOT, .5)), (r'(?!chiseled).*bricks|.*deepslate_tiles', molars),
    (r'(polished_)?basalt_.*|blackstone(_top)?', lava_rock), (r'purpur_pillar_top|quartz_pillar_top', rings), (r'quartz_pillar_side', lava_rock),
    (r'(mossy_)?cobblestone|cobbled_deepslate', lids), (r'(polished|smooth_stone|quartz_block|reinforced_deepslate|lodestone).*', framed), (r'(?!raw).*_ore|gilded_blackstone', ore), (r'ancient_debris.*', cocoon),
    (r'granite|cinnabar', marbled), (r'diorite', specks), (r'calcite|bone_block_side', marrow), (r'bone_block_top', rings), (r'end_stone', skull), (r'deepslate(_top)?', ribbed), (r'(crying_)?obsidian|bedrock', glossy),
    (r'(potent_)?sulfur|magma', rot), (r'netherrack', raw), (r'stone|andesite|tuff|dripstone_block|smooth_basalt', split), (r'purpur_.*|chorus_plant', purpur), (r'(dark_)?prismarine', sea),
    (r'(pointed_dripstone|sulfur_spike)_.*', fang), (r'(nether|warped)_wart_block', warts), (r'sculk.*|calibrated_sculk.*', deep),
    # trees
    (rf'stripped_.*_top|(({W})_(log|stem|block))_top', rings), (r'stripped_.*', flayed), (rf'({W})_(log|stem|block)', bark), (rf'({W})_(planks|mosaic|fence|fence_gate)', boards), (r'.*_leaves', lungs),
    (rf'(({W})|iron|{COPPER}copper)_door_.*', door), (rf'(({W})|iron|{COPPER}copper)_trapdoor', trapdoor), (r'.*(_hanging_sign|_sign|_shelf)|(glow_)?item_frame', sign), (r'.*_sapling|mangrove_propagule.*|bamboo_(stage0|.*lea.*)', sprout),
    # plants
    (r'(flowering_)?azalea_(side|top)|potted_(flowering_)?azalea_bush_(side|top)|spore_blossom_base', lungs), (r'nether_wart_stage\d|(lilac|peony|rose_bush)_bottom', bloom), (r'cocoa_.*', egg), (r'pitcher_crop_(bottom|side)|sunflower_back', small), (r'dried_kelp_.*', cords),
    (r'(short|tall|dry|large)_.*(grass|fern).*|fern|bush|dead_bush|red_shrub|.*seagrass.*|firefly_bush|wheat_.*|carrots_.*|potatoes_.*|beetroots_.*|leaf_litter|hay_block_.*x', fingers),
    (r'.*(tulip|orchid|bluet|dandelion|daisy|poppy|allium|cornflower|lily_of_the_valley|wither_rose|eyeblossom|torchflower.*|petals|wildflowers|cactus_flower|spore_blossom|sunflower_(front|top)|(lilac|peony|rose_bush)_top|chorus_flower.*|pitcher_crop_top.*)', bloom),
    (r'(lilac|peony|rose_bush|sunflower)_(bottom|back)|.*(melon|pumpkin)_stem|pitcher_crop_.*|spore_blossom_base|.*petals_stem|wildflowers_stem|cocoa_.*|.*azalea_(plant|side|top|bush.*)|nether_wart_stage\d', sprout),
    (r'(red|brown)_mushroom|mushroom_block_inside|mushroom_stem|(red|brown)_mushroom_block|(crimson|warped)_fungus|shelf_mushroom_.*', spores), (r'.*coral.*', reef), (r'cactus_.*|sugar_cane|kelp.*|bamboo_stalk', limb),
    (r'(big|small)_dripleaf_.*', ear), (r'lily_pad', pad), (r'carved_pumpkin|jack_o_lantern|(pumpkin|melon)_.*', pumpkin), (r'(turtle|sniffer|dragon)_egg.*|frogspawn', egg), (r'cobweb', nerves), (r'sweet_berry.*', berries),
    (r'hay_block.*', hay), (r'dried_kelp_.*', small), (r'(wet_)?sponge', sponge), (r'sea_pickle', small),
    # made by people
    (r'.*_wool', quilt), (r'.*_concrete', pressed), (r'.*glazed_terracotta', glaze), (r'(.*_)?terracotta', scab), (r'.*_stained_glass.*|glass.*|tinted_glass', cornea), (r'(\w+_)?shulker_box', box), (r'(\w+_)?bed_.*|straw_bed', bed),
    (r'(\w+_)?candle(_lit)?', candle), (r'(soul_|copper_|redstone_)?torch.*|end_rod|lever', torch), (r'(.*_)?rail(_.*)?', rail), (r'redstone_dust_.*', dust),
    (rf'iron_bars|{COPPER}copper_bars|(iron|{COPPER}copper)_chain|{COPPER}lightning_rod.*|scaffolding_side|ladder|tripwire_hook|bell_.*|grindstone_(pivot|round)', bars), (rf'{COPPER}copper_grate|scaffolding_(top|bottom)', grate),
    (rf'{COPPER}copper_bulb.*', at(('eye', 8, 8, 3))), (rf'{COPPER}chiseled_copper', idol), (r'(raw_.*|coal|redstone)_block', lump), (r'(gold|diamond|emerald|lapis)_block', jewel),
    (rf'(iron|netherite|{COPPER}copper|{COPPER}cut_copper)(_block)?|heavy_core', rivets), (r'(budding_)?amethyst_.*|budding_amethyst|(small|medium|large)_amethyst_bud', crystal), (r'.*ice.*', under_ice), (r'(powder_)?snow', frost),
    (r'glowstone|shroomlight|sea_lantern|.*froglight.*|redstone_lamp.*|beacon|conduit', womb), (rf'(soul_|{COPPER}copper_)?lantern', at(('eye', 4.5, 4.5, 1), seam=False)),
    (r'spawner', cage), (r'slime_block', slime), (r'honey_block.*|resin_block', wax), (r'honeycomb_block|(bee_nest|beehive)_.*', hive_comb), (r'bookshelf|chiseled_bookshelf_occupied', spines),
    # machines
    (r'crafting_table_top', at(('stitch', 1, 5, 14, 5), ('stitch', 1, 10, 14, 10), ('stitch', 5, 1, 5, 14), ('skin', 1, 1, 15, 15), ('eye', 8, 8, 1))), (r'crafting_table_.*', at(('fingers', (3, 7, 5), (6, 7, 6), (10, 7, 4), (12, 7, 6)), ('meat', 0, 5, 16, 7))),
    (r'furnace_front.*', at(('throat', 3, 9, 13, 14), ('eye', 5, 4, 1), ('eye', 11.5, 4, 1))), (r'blast_furnace_front.*', at(('throat', 3, 9, 13, 14), ('eye', 8, 4, 2))), (r'smoker_front.*', at(('throat', 3, 6, 13, 13), ('eye', 8, 3, 1))),
    (r'(blast_)?furnace_(side|top)|smoker_.*', at(('ribs', 4, 3, 12, 14))), (r'dispenser_front.*|dropper_front.*', at(('mouth', 4, 5, 12, 12), ('boils', 2, 4, 1.1))), (r'observer_front', at(('eye', 4, 6, 1), ('eye', 12, 6, 1), ('mouth', 4, 9, 13, 14))),
    (r'observer_.*', at(('upright', 5, 1, 11, 15))), (r'piston_top_sticky', at(('mouth', 2, 2, 14, 14))), (r'piston_top', at(('print', 3, 4),)), (r'piston_.*', at(('ribs', 5, 4, 11, 16))), (r'target_.*', at(('eye', 8, 8, 3))),
    (r'jukebox_top', at(('rings',))), (r'jukebox_side|note_block', at(('upright', 5, 2, 11, 14), ('hair', 2))), (r'barrel_top.*', at(('rings',))), (r'barrel_.*', at(('ribs', 1, 5, 15, 11))),
    (r'composter_(compost|ready)', at(('holes', 7), ('boils', 4))), (r'composter_.*', at(('ribs', 2, 3, 14, 14))), (r'cauldron_(inner|bottom)', at(('meat', 1, 1, 15, 15), ('boils', 5))), (r'cauldron_top|hopper_top', at(('mouth', 1, 1, 15, 15))),
    (r'cauldron_side|hopper_.*', at(('ribs', 3, 2, 13, 12))), (r'.*anvil.*', at(('stitch', 1, 6, 14, 6), ('boils', 3), ill=(80, 16, 28))), (r'enchanting_table_top', at(('eye', 8, 8, 3), ('hair', 2))), (r'enchanting_table_.*', at(('face', 8, 9, .8))),
    (r'brewing_stand.*', small), (r'lectern_top', at(('stitch', 2, 8, 13, 8), ('skin', 2, 3, 14, 13))), (r'lectern_.*', at(('upright', 9, 2, 15, 14))), (r'loom_front', at(('hair', 9), ('stitch', 2, 8, 13, 8))), (r'loom_.*', at(('hair', 6),)),
    (r'cartography_table_top', at(('skin', 1, 1, 15, 15), ('stitch', 2, 7, 13, 7), ('eye', 11, 11, 1))), (r'fletching_table_top', at(('skin', 1, 1, 15, 15), ('eye', 8, 8, 2))), (r'smithing_table_top', at(('print', 3, 3), ('stitch', 1, 13, 14, 13))),
    (r'(cartography|fletching|smithing)_table_.*', at(('fingers', (2, 6, 6), (5, 6, 5), (9, 6, 6), (12, 6, 4)), ('meat', 0, 4, 16, 6))), (r'stonecutter_saw', at(('boils', 2, 1, 1),)), (r'stonecutter_.*|grindstone_side', at(('rings',))),
    (r'daylight_detector_.*top', at(('eye', 4.5, 4.5, 1), ('eye', 11.5, 4.5, 1), ('eye', 4.5, 11.5, 1), ('eye', 11.5, 11.5, 1))), (r'daylight_detector_side', small), (r'tnt_side', at(('meat', 0, 5, 16, 11), ('mouth', 2, 5, 14, 11))), (r'tnt_.*', at(('rings',))),
    (r'respawn_anchor_top.*', at(('rings',))), (r'respawn_anchor_.*', at(('mouth', 2, 5, 14, 12))), (r'crafter_(north|top).*', at(('throat', 4, 5, 12, 12))), (r'crafter_.*', at(('ribs', 3, 4, 13, 13))),
    (r'vault_front.*', at(('eye', 8, 7, 3))), (r'vault_.*|trial_spawner_.*', at(('mouth', 3, 4, 13, 12))), (r'end_portal_frame_(top|eye)', at(('eye', 8, 8, 3))), (r'end_portal_frame_side', at(('holes', 7),)), (r'creaking_heart.*', at(('eye', 8, 8, 3), ('hair', 2))),
    (r'dried_ghast_.*tentacles', cords), (r'dried_ghast_.*(north|east|south|west)', at(('eye', 5, 6, 1), ('eye', 11, 6, 1), ('mouth', 5, 9, 11, 14))), (r'dried_ghast_.*', spores), (r'cake_top', at(('eye', 8, 8, 2), ('boils', 4, 2, 1))), (r'cake_.*', at(('meat', 1, 9, 15, 16), ('holes', 4))), (r'repeater.*|comparator.*', at(('eye', 8, 4, 1), ('eye', 8, 10, 0))),
    (r'chiseled_bookshelf_.*', boards_side), (r'campfire_log.*|soul_campfire_log.*', lambda c: (c.mat(patch(c), RIB, .3 + .5 * c.L), c.veins(3, 4, 8, m=CLOT))), (r'(potted_.*|flower_pot)', small),
]


# Blocks that are a flat picture in the hand, for those whose picture there has another name than any texture of the block.
FLAT = r'.*(_door|_sign|candle|_chain|lantern|campfire|dripstone|sulfur_spike)|bell|brewing_stand|cauldron|comparator|repeater|hopper|flower_pot|resin_clump|sniffer_egg|turtle_egg|sea_pickle|leaf_litter|pink_petals|wildflowers'
FLAT_AS = {'pointed_dripstone': 'pointed_dripstone_up_tip', 'sulfur_spike': 'pointed_dripstone_up_tip', 'campfire': 'lantern', 'soul_campfire': 'lantern'}


def flat(name):
    return FLAT_AS.get(name, name.replace('_door', '_trapdoor'))


def painter(name):
    return next((f for r, f in BOOK if re.fullmatch(r, name)), missing)


def sibling(name):
    """Pictures that show the same thing in another state are painted alike."""
    n = re.sub(r'_(on|lit|powered|active|inactive|awake|dormant|moist|ominous|crafting|triggered|occupied|empty|open|honey|ejecting_reward|ejecting|can_summon|off)(?=_|$)', '', name)
    return re.sub(r'_(stage_?\d|\d)$', '', n)


HOSTS = {**{f'{o}_ore': 'stone' for o in 'coal copper diamond emerald gold iron lapis redstone'.split()}, **{f'deepslate_{o}_ore': 'deepslate' for o in 'coal copper diamond emerald gold iron lapis redstone'.split()},
         'nether_gold_ore': 'netherrack', 'nether_quartz_ore': 'netherrack', 'gilded_blackstone': 'blackstone'}


VARIED = {scalp, cysts, web, nails, tongue_ground, trodden, furrows, bubbles, model, pebbles, bark_ground, pores, framed, strata, guts, edge_of, fringe, molars, lids, ore, marbled, specks, marrow, skull, ribbed, glossy, rot, raw, split, purpur, sea, warts,
          deep, flayed, bark, boards, lungs, spores, reef, quilt, pressed, scab, cornea, rivets, jewel, lump, under_ice, frost, spines, hive_comb, lava_rock, wax}
SINGLE = r'.*(pane_top|_plant|_sensor.*|_shrieker.*|_catalyst.*|_vein|slab_side|lodestone.*|reinforced.*|heavy_core|roots.*|fungus|(red|brown)_mushroom|shelf_mushroom.*|_fan|cobweb)'


def looks(name, full, moves=False):
    """How many looks a texture has. Those that move have one: each of them is uploaded again and again."""
    f = painter(name)
    if f is None:
        return 0
    big = full or f is lungs or f is fringe or f is cornea
    many = f in VARIED or 'nether_bricks' in name
    return 4 if many and big and not moves and not re.fullmatch(SINGLE, name) else 1
