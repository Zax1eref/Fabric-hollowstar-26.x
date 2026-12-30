"""What infected ores turned into, and what can be made of it. Same rules as in items.py: every sculpt faces +Z, with +Y up."""
import json
import os
import numpy as np

from items import BLOOD, BONE, BRASS, CHITIN, FLESH, GLASS, IRIS, ITEMS, LEATHER, NECRO, PUPIL, STEEL, TEAL, VEIN, VOID, WHITE, held, item, small
from voxel import Mat, Sculpt

COAL = Mat('#050507 #0e0e12 #1a1a20 #2a2a32 #40404a #666672', noise=.22, curve=1.2)
EMBER = Mat('#7a1c04 #d24a0a #ff9a2a #ffe08a', glow=11, base=.5, noise=.4)
RAW = Mat('#3e2a22 #6b4a3a #9c7058 #c9977a #e6c0a4', noise=.3)
IRON = Mat('#4a4644 #7a7672 #a8a49e #d0ccc4 #f0eee8', noise=.12, base=.58)
RUST = Mat('#3a1508 #6e2c10 #a04a1c #c8702e', noise=.35)
COPPER = Mat('#4a1c0c #8a3a1c #c4623a #e88a5c #ffc09a', noise=.14)
VERDI = Mat('#1c4a40 #2f7a66 #4fae90 #8adcbc', noise=.25)
AUREUM = Mat('#5a3004 #9a5e0c #d8981c #f8cc48 #fff0a8', noise=.12, base=.55)
REDST = Mat('#6a0208 #b80a12 #ff2a20 #ff8a70', glow=12, base=.55, noise=.35)
CLOT = Mat('#160208 #30060e #520c16 #7c1822 #a83038', noise=.22, curve=1.1)
LAPIS = Mat('#0c1448 #16287c #2444b4 #3e6ad8 #7aa0f4', noise=.22)
LAPDARK = Mat('#060a28 #0c1650 #142674', noise=.2)
DIAMOND = Mat('#5ad8d8 #a8f4f0 #f0ffff', alpha=95, noise=.05, base=.5, curve=1.6)
DIAEDGE = Mat('#1a8a94 #3cc8cc #90f4ec #e8ffff', noise=.1, base=.6)
EMERALD = Mat('#04401c #0c7a34 #20b458 #6cf09a #d8ffe4', glow=6, noise=.15, base=.5)
BILE = Mat('#5a7a10 #a0c830 #e4f890', alpha=120, noise=.1, base=.5)
GALL = Mat('#2c4206 #4f700c #7a9c18 #a8c832 #d8ec70', noise=.16, base=.5)
FOETUS = Mat('#6a2434 #9c4450 #c8706e #e69a8c #ffc8b4', noise=.1, base=.54)
GUM = Mat('#5a1420 #8c2838 #c04c5a #e88088 #ffb8b4', noise=.14)
TOOTH = Mat('#8c7456 #c4b088 #e8dcbc #fffaf0', noise=.1, base=.62)
PALE = Mat('#7a5a60 #a88488 #d0b0ac #ecd6cc #fff2ea', noise=.1, base=.56)
DEBRIS = Mat('#1c100c #38221a #58382c #7c5444 #a07a66', noise=.3)
NETHER = Mat('#100c0e #221c20 #3a3238 #584e54', noise=.16)


def tooth(s, x, y, z, w, h, mat=TOOTH, lean=0, down=True):
    d = -1 if down else 1
    s.put(s.cap((x, y, z), (x + lean, y + d * h, z), w, w * .35), mat, .04)


# ---------------------------------------------------------------- what is left of the ores
@item('black_lung', pulse=True)
def black_lung():
    """Coal. It goes on breathing out."""
    s = Sculpt(24, 24, 14, 201)
    n = s.noise(3.4)
    for sx in (-1, 1):
        d = np.minimum(s.ball(sx * 5, -3.4, 0, 5, 7.6, 5), s.ball(sx * 4, 2, 0, 3.6, 5.4, 4))
        s.put(d + n * .9, COAL)
        edge, mid = s.cells(sx * 5, -2, 0, 6.5, 16, k=sx + 1)
        near = (s.X * sx > .6) & (s.m == COAL.id)
        s.shade(near & (mid < 1.3), .24)
        s.paint(near & (edge < .42) & (s.noise(5, 4) > -.05), EMBER, -.1)
        s.put(s.tube([(0, 5, 0), (sx * 1.8, 3.4, .6), (sx * 3.4, .6, 1)], 1.6, 1.1), GUM, -.1)
    s.cut((np.abs(s.X) < .6) & (s.Y < 2.4))
    s.put(s.cyl(3.6, 11.4, 2.1), GUM, -.05)
    for y in (4.6, 6.6, 8.6, 10.6):
        s.put(s.cyl(y - .55, y + .55, 2.7), TOOTH, -.1)
    s.cut(s.cyl(9.6, 12, 1.2))
    return s, small(24, gui=(14, -24, 0), fit=1.04)


@item('iron_molar')
def iron_molar():
    """Iron, with roots."""
    s = Sculpt(20, 24, 18, 203)
    crown = np.maximum((np.abs(s.X) / 7) ** 4 + (np.abs(s.Z) / 6.2) ** 4 + (np.abs(s.Y - 4.6) / 5) ** 4 - 1, -99)
    s.put(crown, IRON)
    for x in (-3.8, 3.8):
        for z in (-3, 3):
            s.put(s.ball(x, 9, z, 3.2, 2.2, 2.8), IRON, .08)
    s.cut(s.ball(0, 10.6, 0, 1.8, 2, 5))
    s.paint((s.Y > 6) & (np.hypot(s.X, s.Z) < 3.2) & (s.noise(3, 2) > -.2), RUST)
    s.paint(s.noise(3.4, 5) - .0 < -.42, RUST, .05)
    for a in ((-4.2, 2.4), (4.2, 2.4), (-3.6, -2.8), (3.8, -2.8)):
        s.put(s.tube([(a[0], 1, a[1]), (a[0] * 1.25, -4, a[1] * 1.1), (a[0] * .8, -10.6, a[1] * .7)], 2.7, .7), RAW)
    s.put(np.maximum(np.abs((np.abs(s.X) / 7) ** 4 + (np.abs(s.Z) / 6.2) ** 4 - 1) - .5, np.abs(s.Y + .4 + s.noise(4, 7)) - 1.5), GUM)
    s.paint((s.Y < -1) & (np.abs(s.noise(4, 3)) < .1), BLOOD)
    return s, small(23, gui=(20, -28, 8), fit=1.04)


@item('copper_nerve', pulse=True)
def copper_nerve():
    """Copper. It still wants to tell somebody that it hurts."""
    s = Sculpt(26, 26, 16, 207)
    rng = np.random.default_rng(4)
    s.put(s.ball(0, 0, 0, 4.4, 4, 3.8) + s.noise(3) * .8, COPPER)
    for j in range(8):
        a = j / 8 * 2 * np.pi + .3
        c, n = np.cos(a), np.sin(a)
        z = rng.uniform(-2.5, 3)
        L = (11.4, 9, 10.6, 8.4)[j % 4]
        mid = (c * L * .55 - n * 1.8, n * L * .55 + c * 1.8, z * .6)
        end = (c * L, n * L, z)
        s.put(s.tube([(c * 2.6, n * 2.6, 0), mid, end], 1.35, .55), COPPER)
        for b in (-1, 1):
            tip = (mid[0] + c * 3 - n * 3.4 * b, mid[1] + n * 3 + c * 3.4 * b, z + b)
            s.put(s.cap(mid, tip, .8, .45), COPPER)
            s.put(s.ball(*tip, .85), VERDI)
        s.put(s.ball(*end, 1.05), TEAL)
    s.paint(np.abs(s.noise(3.6, 3)) - .16 + (np.hypot(s.X, s.Y) < 3) * 9, VERDI)
    s.eye(0, 0, 2.4, 2.4, IRIS, WHITE, PUPIL, lid=COPPER, look=(.1, .1, 1))
    return s, small(25, gui=(6, -18, 0), fit=1.02)


@item('golden_eye')
def golden_eye():
    """Gold. Every nugget of it has seen you."""
    s = Sculpt(20, 26, 20, 211)
    s.put(s.ball(0, 3, 1, 7.4), AUREUM)
    near = (s.m == AUREUM.id) & (s.Z > 1)
    r = np.hypot(s.X, s.Y - 3)
    a = np.arctan2(s.Y - 3, s.X)
    s.shade(near & (r > 5) & (np.abs(np.sin(a * 5 + s.noise(4) * 2)) < .3), -.3)
    s.paint(near & (r < 4.9) & (s.Z > 5), BLOOD, -.15)
    s.paint(near & (r < 4.2) & (s.Z > 5), IRIS, -.05)
    s.shade(near & (r < 4.2) & (np.abs(np.sin(a * 7)) < .4), -.2)
    s.paint(near & (np.hypot(s.X * 2.1, (s.Y - 3) * .75) < 2.4) & (s.Z > 5), PUPIL)
    s.put(s.ball(-2.2, 5.6, 7.4, .9), WHITE, .3)
    for x0, x1, x2 in ((0, -1.6, .8), (2, 4.6, 3), (-2.4, -5, -5.6)):
        s.put(s.tube([(x0 * .6, -1, -5), (x1, -6, -5), (x2, -11 + abs(x2) * .4, -2)], 1.6, .7), GUM)
    s.put(s.ball(0, -.6, -4.4, 3.6, 3.2, 3), GUM)
    s.paint(np.abs(s.noise(4, 6)) - .12 + (s.Z > 1) * 9 + (s.Y < -4) * 9, BLOOD)
    return s, small(24, gui=(4, -18, 0), fit=1.04)


@item('living_clot', pulse=True)
def living_clot():
    """Redstone. It wants to go back into somebody."""
    s = Sculpt(22, 20, 20, 213)
    n = s.noise(4)
    d = np.minimum.reduce([s.ball(-2, -2.4, 0, 7, 5.4, 6.4), s.ball(4, -3, 1, 5, 4.6, 5), s.ball(0, 2.4, -1, 5, 4.8, 4.6)])
    s.put(d + n * 1.5, CLOT)
    s.paint(np.abs(s.noise(4.4, 3)) - .09, REDST)
    for a, b, r in (((-3, 1, 2), (-7, 7.4, 4), 1.9), ((1, 4, 1), (2, 9.6, 2), 2.1), ((4, 0, 2), (9, 4, 4), 1.6), ((-1, -2, 4), (-2, 0, 9.6), 1.7)):
        s.put(s.cap(a, b, r, .3), REDST, .02)
    for x, z in ((-7, 3), (0, 6), (6.6, 4)):
        s.put(s.tube([(x * .8, -5, z * .8), (x, -8, z), (x * 1.15, -9.6, z)], 1.2, .8), CLOT, .1)
    return s, small(21, gui=(18, -28, 0), fit=1.04)


@item('blue_tongue')
def blue_tongue():
    """Lapis. It knows a few words that nobody should know."""
    s = Sculpt(20, 26, 22, 217)
    pts = [(0, -9, -6), (0, -5, -1), (0, 1, 2.4), (0, 6.4, 1.4), (.6, 9.4, 5.4), (1, 7.4, 9)]
    P = np.array(pts, float)
    for i in range(len(P) - 1):
        for t in np.linspace(0, 1, 7):
            c = P[i] * (1 - t) + P[i + 1] * t
            u = (i + t) / (len(P) - 1)
            w = np.interp(u, [0, .3, .7, .9, 1], [4.6, 5.8, 5.2, 4, 2.6])
            s.put(s.ball(c[0], c[1], c[2], w, 2.2, 2.2), LAPIS)
    s.paint((np.abs(s.X - s.Y * .04) < .7) & s.surface(), LAPDARK)
    dots = np.random.default_rng(9)
    where = np.argwhere(s.surface() & (s.m == LAPIS.id))
    for i in dots.choice(len(where), 30, replace=False):
        s.m[tuple(where[i])] = AUREUM.id
    s.put(s.ball(0, -8.6, -5, 6, 3.6, 4) + s.noise(3) * .9, GUM, -.1)
    for sx in (-1, 1):
        s.put(s.cap((sx * 4, -9, -3), (sx * 6.4, -11.6, .4), 1.4, .6), CLOT)
    s.paint((s.Y < -5) & (np.abs(s.noise(3, 5)) < .12), BLOOD)
    return s, small(23, gui=(12, -38, 0), fit=1.02)


@item('unborn_diamond')
def unborn_diamond():
    """A diamond. Something in it is not finished yet."""
    s = Sculpt(22, 26, 18, 219)
    top, low = 5, -11.4
    r = np.interp(s.Y, [low, top - 2, top, top + 5.4], [.4, 9.6, 9.6, 5.8])
    a = np.arctan2(s.Z * 1.25, s.X)
    facet = np.cos((a + np.pi / 8) % (np.pi / 4) - np.pi / 8) * np.hypot(s.X, s.Z * 1.25)
    d = np.maximum(facet - r, np.maximum(low - s.Y, s.Y - top - 5.4))
    s.put(d, DIAMOND)
    rim = (d < 0) & (d > -1.1)
    s.put(rim & (s.Z < 1) & (np.abs(np.sin(a * 4)) < .16), DIAEDGE)
    s.put(rim & (np.abs(s.Y - top) < .6), DIAEDGE, .1)
    s.put(rim & (s.Y > top + 4.4), DIAEDGE, .15)
    s.put(s.tube([(-1.6, -4.4, 0), (3.4, -3.4, -.6), (5, 1.4, -.6), (2, 4.4, 0)], 1.9, 2.2), FOETUS)
    s.put(s.ball(-1.4, 4, 1, 4.3, 4, 3.6), FOETUS, .06)
    s.put(s.tube([(3, .8, 2), (-.4, -1.4, 3.4), (-3.4, .2, 3)], 1, .6), FOETUS, .16)
    s.put(s.tube([(-1.6, -4.4, .6), (-4, -2.4, 1.6), (-2.6, -1, 2.4)], 1, .6), FOETUS, .1)
    s.eye(-2.8, 3.8, 3.4, 1.5, PUPIL, PUPIL, PUPIL, lid=FOETUS, look=(-.2, 0, 1))
    s.put(s.tube([(1, -4, 1), (1.6, -6.6, .6), (0, -9.4, 0)], .8, .6), BLOOD)
    return s, small(24, gui=(8, -14, 0), fit=1.04)


@item('emerald_gall')
def emerald_gall():
    """Emeralds. Somebody carried them for years."""
    s = Sculpt(20, 26, 18, 223)
    y = np.clip((s.Y + 11.4) / 18, 0, 1)
    r = 7.6 * np.sin(np.pi * y ** .66) ** .8 + .3
    body = np.maximum(np.hypot(s.X + np.sin(s.Y * .2), s.Z) - r, np.maximum(-11.4 - s.Y, s.Y - 6.6))
    s.put(body, BILE)
    rng = np.random.default_rng(5)
    for x, yy, z, q in ((-2.4, -6, 1, 3), (3, -5.4, -.6, 2.7), (0, -1.4, 2, 2.6), (-3.2, -.4, -1.4, 2.2), (3, .6, .6, 2), (0, 3, 0, 1.6)):
        f = np.maximum.reduce([np.abs((s.X - x) * v[0] + (s.Y - yy) * v[1] + (s.Z - z) * v[2]) / np.linalg.norm(v) for v in rng.normal(size=(6, 3))]) - q * .92
        s.put(np.maximum(f, body + .8), EMERALD, rng.uniform(-.1, .15))
    ridge = np.abs(((np.arctan2(s.Z, s.X) + s.Y * .12) / (2 * np.pi / 5) + 50) % 1 - .5) - .07
    s.put(np.maximum.reduce([ridge, body, -body - 1.4]), GUM, -.1)
    s.put(s.tube([(0, 5, 0), (.6, 8, 0), (3, 10, .4), (4.4, 12, .6)], 2.4, 1.3), GUM)
    s.put(s.tube([(0, 7, 0), (-3.4, 9.6, 0), (-5, 9, 1)], 1.6, .8), GUM, -.08)
    return s, small(24, gui=(8, -22, 0), fit=1.02)


@item('milk_teeth')
def milk_teeth():
    """Quartz. The tooth fairy did not come down here."""
    s = Sculpt(26, 20, 18, 227)
    path = [(np.sin(a) * 10, -5, np.cos(a) * 9 - 6) for a in np.linspace(-1.2, 1.2, 9)]
    s.put(s.tube(path, 3.2, 3.2) + s.noise(3) * .8, GUM)
    s.cut(s.Y < -8.4)
    for i, a in enumerate(np.linspace(-1.12, 1.12, 7)):
        x, z = np.sin(a) * 10.2, np.cos(a) * 9.4 - 6
        h, w, lean = ((5.4, 1.5, -.8), (7.2, 1.5, .3), (6, 1.7, -.5), (3, 1.6, .2), (8, 1.7, .7), (6.6, 1.5, -.3), (5, 1.4, .9))[i]
        s.put(s.cap((x, -4, z), (x + lean, h - 5, z), w, w * 1.05), TOOTH, (-.06, .04, 0, -.16, .06, -.04, 0)[i])
        s.cut((np.abs(s.X - x - lean) < .5) & (s.Y > h - 4.4) & (np.abs(s.Z - z) < 2.4) & (s.m == TOOTH.id) & (i % 2 == 0))
    s.paint((s.Y > -4) & (s.Y < -2) & (s.noise(2.4, 5) > .05), BLOOD)
    s.put(s.cap((-3, -8, -5), (0, -6.6, -3.4), 1.6, .7), TOOTH, .05)
    s.put(s.cap((-1.6, -8.4, -4), (-3.6, -8.6, -2.4), .7, .4), BLOOD)
    return s, small(25, gui=(24, -14, 0), fit=.98)


@item('gilded_grub')
def gilded_grub():
    """Gold from below. It is still warm, and still hungry."""
    s = Sculpt(26, 24, 18, 229)
    a = np.linspace(-.35, 4.3, 16)
    mid = np.array([-.4, .2, 0])
    for i, t in enumerate(a):
        c = np.array((np.cos(t) * 7 - .4, np.sin(t) * 6.2 + .2, np.sin(t * .8) * 1.2))
        r = np.interp(i, [0, 3, 10, 15], [3.6, 4.2, 3.4, 1.2])
        s.put(s.ball(*c, r), FOETUS if i % 2 else AUREUM, -.04 if i % 2 else .04)
        if i % 2 == 0 and i < 12:
            out = (c - mid) / np.linalg.norm(c - mid)
            for side in (-1, 1):
                q = c - out * (r - .4) + np.array([0, 0, side * 1.6])
                s.put(s.tube([q, q - out * 2 + np.array([0, 0, side * 1.6]), q - out * 3.2 + np.array([.8, 0, side])], .75, .3), CLOT, .1)
            s.put(s.cap(c + out * (r - .6), c + out * (r + 1.6), .7, .25), CLOT)
    h = a[0]
    x, y = np.cos(h) * 7 - .4, np.sin(h) * 6.2 - 2.4
    s.put(s.ball(x, y, .8, 4.6, 4.4, 4.4), CLOT, .16)
    s.put(np.maximum(np.abs(np.hypot(s.X - x, s.Y - y) - 3) - 1.2, np.abs(s.Z - 4) - 1.6), GUM)
    s.put(np.maximum(np.hypot(s.X - x, s.Y - y) - 2, np.abs(s.Z - 4) - 1.2), VOID)
    for j in range(7):
        b = j / 7 * 2 * np.pi + .2
        s.put(s.cap((x + np.cos(b) * 3.2, y + np.sin(b) * 3.2, 5.4), (x + np.cos(b) * .9, y + np.sin(b) * .9, 6.4), .8, .3), TOOTH)
    for sx in (-1, 1):
        s.put(s.tube([(x + sx * 3, y - 2.6, 3), (x + sx * 5, y - 5.4, 4.6), (x + sx * 1.6, y - 7.4, 6)], 1.2, .4), AUREUM, .1)
    return s, small(25, gui=(6, -8, 0), fit=1.0)


@item('old_vertebra', pulse=True)
def old_vertebra():
    """Ancient debris was never a wall. It was a back."""
    s = Sculpt(30, 28, 16, 231)
    waist = 6.2 - .9 * np.cos(np.clip(s.Z / 5, -1, 1) * np.pi / 2)
    s.put(np.maximum(np.hypot(s.X * .92, (s.Y + 7) * 1.25) - waist, np.abs(s.Z) - 4.8), DEBRIS)
    ring = np.hypot(s.X, s.Y + 7)
    s.shade((s.m == DEBRIS.id) & (np.abs(s.Z) > 3.8) & (np.abs(np.sin(ring * 1.5)) < .4), -.28)
    s.put(np.maximum(np.abs(np.hypot(s.X * .86, s.Y - .6) - 4.7) - 1.5, np.abs(s.Z) - 2.8), DEBRIS, .05)
    s.cut(np.hypot(s.X * .86, s.Y - .6) - 3.2)
    s.put(s.tube([(0, 5, -.4), (0, 9, -1), (0, 13, -2.6)], 2.3, 1.3), DEBRIS, .1)
    s.put(s.ball(0, 12.6, -2.6, 2, 1.6, 1.8), DEBRIS, .16)
    for sx in (-1, 1):
        s.put(s.tube([(sx * 4.6, 1, 0), (sx * 9, 3.6, -.4), (sx * 13, 1.8, -1.6)], 2, 1), DEBRIS, .06)
        s.put(s.ball(sx * 12.8, 1.8, -1.6, 1.9, 1.7, 1.8), DEBRIS, .14)
        s.put(s.tube([(sx * 3.6, 4, 1), (sx * 5.8, 7, 2), (sx * 5, 9.6, 3)], 1.6, .8), DEBRIS, .12)
        s.put(s.tube([(sx * 2.4, -.4, 2.6), (sx * 1.2, -1.8, 4.4), (sx * 2, -4.4, 5.4)], .8, .5), CLOT, .15)
    s.paint(np.abs(s.noise(4, 4)) - .12, NETHER, .1)
    s.paint(np.abs(s.X * .8 + np.sin(s.Y * 1.2) * 1.2 + 1) - .5 + (s.Y > -3) * 9 + (s.Z < 3.6) * 9, EMBER)
    s.paint(np.abs(s.X * .7 - np.sin(s.Y * .9) + (s.Y - 9) * .2) - .45 + (s.Y < 6) * 9, EMBER)
    return s, small(29, gui=(6, -20, 0), fit=1.0)


# ---------------------------------------------------------------- made of them
@item('gnawer')
def gnawer():
    """A pickaxe with a jaw at both ends."""
    s = Sculpt(34, 40, 12, 241)
    s.put(s.tube([(.6, -19, 0), (-.6, -10, 0), (.5, 0, 0), (0, 11, 0)], 1.7, 1.7) + s.noise(3) * .3, BONE)
    for y in (-16, -13.4, -10.8, -8.2):
        s.put(s.ball(0, y, 0, 2.3, 1, 2.3), LEATHER, .1)
    for sx in (-1, 1):
        arc = [(0, 14, 0), (sx * 6, 15.4, 0), (sx * 11.4, 12.4, 0), (sx * 15.2, 5.6, 0)]
        s.put(s.tube(arc, 3, 1.5), IRON)
        s.put(s.tube([(p[0], p[1] - 1.7, 0) for p in arc[:3]], 2.3, 1.6), GUM, -.05)
        for i, (x, y, h) in enumerate(((3.4, 11.8, 4.2), (6.4, 11.4, 4.6), (9.2, 10, 4.2), (11.6, 7.6, 3.6))):
            for z in (-1.1, 1.1):
                tooth(s, sx * x, y, z, 1.15, h, TOOTH, lean=sx * -.4)
        s.put(s.cap((sx * 14.4, 7.4, 0), (sx * 15.8, 1.6, 0), 1.6, .3), IRON, .2)
        s.paint((s.X * sx > 7) & (s.noise(3, 3 + sx) > .28) & (s.m == IRON.id), RUST)
    s.put(s.ball(0, 13.4, 0, 4.2, 4.4, 3.6) + s.noise(3, 4) * .5, FLESH)
    for z, look in ((2.6, 1), (-2.6, -1)):
        s.eye(0, 13.6, z, 2.4, IRIS, WHITE, PUPIL, lid=FLESH, look=(0, -.2, look))
    s.put(s.tube([(0, 9, 1), (1.4, 5, 1.6), (-1.2, 1, 1.4), (.6, -3, 1.6)], 1.1, .5), GUM)
    return s, held(40, 12, .92, fit=1.32, gt=(-.5, -.9))


def watching(look, open_=True):
    s = Sculpt(26, 24, 16, 243)
    n = s.noise(4)
    s.put(np.maximum(np.hypot(s.X / 11.4, s.Y / 9) - 1, np.abs(s.Z + 2) - 3.6) + n * .05, FLESH)
    s.put(np.maximum(np.abs(np.hypot(s.X / 10.4, s.Y / 8) - 1) * 9 - 1.2, np.abs(s.Z + 1) - 3), BRASS, -.05)
    for a in np.arange(10) / 10 * 2 * np.pi + .2:
        c, q = np.cos(a), np.sin(a)
        s.put(s.cap((c * 10.4, q * 8, -1), (c * 12.4, q * 10, 1), 1, .35), BONE)
    if open_:
        s.put(s.ball(0, 0, 0, 7, 6.6, 6.2), AUREUM, .04)
        L = np.array([look[0] * .78, look[1] * .74, .74])
        L /= np.linalg.norm(L)
        Q = np.stack([s.X, s.Y, s.Z], -1)
        f = Q @ L
        side = np.linalg.norm(Q - f[..., None] * L, axis=-1)
        ball = (s.m == AUREUM.id) & (f > 0)
        s.shade(ball & (side > 4) & (np.abs(np.sin(np.arctan2(s.Y, s.X) * 6 + n * 2)) < .3), -.28)
        s.paint(ball & (side < 3.9), BLOOD, -.15)
        s.paint(ball & (side < 3.2), IRIS, -.05)
        s.paint(ball & (side < 1.5), PUPIL)
        for sy in (-1, 1):
            s.put(np.maximum(np.maximum(s.ball(0, 0, 0, 8.4, 7.8, 7), -s.ball(0, 0, 0, 6.8, 6.4, 6)), 5.4 - s.Y * sy + np.abs(s.X) * .12), FLESH, .08)
    else:
        s.put(s.ball(0, 0, 0, 8, 7.2, 6.4), FLESH, .06)
        line = np.abs(s.Y + 1.6 - .035 * s.X ** 2) - .6
        s.paint(line + (s.Z < 2) * 9, PUPIL)
        s.shade((np.abs(s.Y - 2.6 - .02 * s.X ** 2 * -1) < .6) & (s.Z > 2), -.2)
        for x in (-6, -3.6, -1.2, 1.2, 3.6, 6):
            y = .035 * x * x - 2
            s.put(s.cap((x, y, 5 - abs(x) * .35), (x * 1.15, y - 3, 6.6 - abs(x) * .3), .55, .3), COAL)
    return s, small(25, gui=(0, 0, 0), fit=1.02)


item('watching_eye')(lambda: watching((0, 0), False))
for turn in range(8):
    b = turn / 8 * 2 * np.pi
    item(f'watching_eye_{turn}')(lambda c=(np.sin(b), np.cos(b)): watching(c))


@item('nerve_lash', pulse=True)
def nerve_lash():
    """A whip that feels what it hits."""
    s = Sculpt(26, 42, 14, 251)
    s.put(s.tube([(0, -20, 0), (.4, -13, 0), (0, -6, 0)], 1.9, 1.7), BONE)
    for y in (-17, -14.6, -12.2, -9.8):
        s.put(s.ball(.2, y, 0, 2.5, 1, 2.5), LEATHER, .12)
    s.put(s.ball(0, -20, 0, 2.4, 1.6, 2.4), COPPER)
    s.put(s.ball(0, -5, 0, 3.4, 3, 3) + s.noise(3) * .5, FLESH)
    s.eye(0, -5, 1.6, 2, IRIS, WHITE, PUPIL, lid=FLESH)
    t = np.linspace(0, 1, 26)
    for k, (w, ph, r) in enumerate(((6.4, 0, 1.5), (5, 2.1, 1.1), (6.8, 4.2, .9))):
        end = (1, .93, .86)[k]
        pts = [(np.sin(u * 7.4 + ph) * w * (.25 + .75 * np.sin(np.pi * min(u * 1.15, 1)) ** .8), -4 + u * 23.6 * end, np.cos(u * 7.4 + ph) * 3) for u in t]
        s.put(s.tube(pts, r, .55), COPPER, .04 * k)
        for i in range(5, 24, 5):
            p = np.array(pts[i])
            s.put(s.cap(p, p + np.array([np.sign(p[0] or 1) * 2.2, 1.6, 0]), .7, .35), VERDI)
        s.put(s.ball(*pts[-1], 1.1), TEAL)
    return s, held(42, 14, .95, fit=1.24)


@item('breathing_lung')
def breathing_lung():
    """Put it to your mouth. It breathes for two."""
    s = Sculpt(26, 28, 16, 253)
    n = s.noise(3.4)
    for sx in (-1, 1):
        d = np.minimum(s.ball(sx * 5.4, -5.4, 0, 5.4, 7.4, 5.4), s.ball(sx * 4.2, .4, 0, 3.6, 5, 4))
        s.put(d + n * .7, GUM)
        edge, mid = s.cells(sx * 5, -4, 0, 6.8, 18, k=3 + sx)
        near = (s.X * sx > .6) & (s.m == GUM.id)
        s.shade(near & (mid < 1.4), .16)
        s.shade(near & (edge < .8), -.22)
        s.paint(near & (s.noise(5, 6) < -.28), COAL, .05)
        s.put(s.tube([(0, 3.4, 0), (sx * 2, 1.4, .8), (sx * 3.6, -1.6, 1)], 1.6, 1), PALE, -.1)
    s.cut((np.abs(s.X) < .6) & (s.Y < .4))
    s.put(s.cyl(2, 9, 2), PALE, -.12)
    for y in (2.8, 4.8, 6.8, 8.6):
        s.put(s.cyl(y - .55, y + .55, 2.7), TOOTH, -.08)
    lip = np.maximum(np.abs(np.hypot(s.X / 1.5, s.Z) - 2.6) - 1.3, np.abs(s.Y - 10.6) - 1.7)
    s.put(s.ball(0, 10, 0, 5, 2.4, 3.4), GUM, .1)
    s.put(lip, GUM, .16)
    s.cut(np.maximum(np.hypot(s.X / 1.6, s.Z) - 1.4, 10 - s.Y))
    for x in (-2.4, -.8, .8, 2.4):
        tooth(s, x, 12, 2.2 - abs(x) * .3, .8, 1.6, TOOTH)
    return s, small(27, gui=(16, -22, 0), fit=1.02)


@item('speaking_tongue')
def speaking_tongue():
    """It knows how to ask them to leave you alone."""
    s = Sculpt(24, 34, 18, 257)
    s.put(s.tube([(.4, -16, 0), (-.4, -8, 0), (0, 0, 0)], 1.8, 1.7), BONE)
    for y in (-13.4, -11, -8.6):
        s.put(s.ball(0, y, 0, 2.4, 1, 2.4), LEATHER, .1)
    s.put(s.ball(0, -16, 0, 2.6, 1.8, 2.4), BONE, .05)
    s.put(s.ball(0, 6.4, -1, 9, 7.6, 5.4) + s.noise(4) * .7, FLESH)
    mouth = np.hypot(s.X / 6.4, (s.Y - 6.4) / 4.8)
    s.put((mouth < 1) & (s.Z > -1), VOID)
    s.cut((mouth < .92) & (s.Z > 1.4))
    s.put(np.maximum(np.abs(mouth - 1.08) * 5 - 1, np.abs(s.Z - 2.8) - 2), GUM, .05)
    for x in np.linspace(-4.6, 4.6, 6):
        q = np.sqrt(max(0, 1 - (x / 6.4) ** 2)) * 4.8
        tooth(s, x, 6.4 + q, 3, 1, 2.4, TOOTH)
        tooth(s, x, 6.4 - q, 3, 1, 1.9, TOOTH, down=False)
    pts = np.array([(0, 6, -1), (0, 5.4, 3.4), (.4, 2, 6.2), (.8, -3.4, 6.6), (1.6, -6.4, 7.6)], float)
    for i in range(4):
        for t in np.linspace(0, 1, 6):
            c = pts[i] * (1 - t) + pts[i + 1] * t
            w = np.interp((i + t) / 4, [0, .5, .85, 1], [3.4, 3.6, 2.8, 1.4])
            s.put(s.ball(*c, w, 1.4, 1.4), LAPIS)
    s.paint((np.abs(s.X - .4) < .6) & (s.m == LAPIS.id) & (s.Z > 5) & s.surface(), LAPDARK)
    s.paint((s.m == LAPIS.id) & (s.noise(1.6, 8) > .52), AUREUM)
    return s, small(33, gui=(8, -26, -18), fit=1.0)


@item('bitter_gall')
def bitter_gall():
    """Drink it, and everything comes up again. Everything."""
    s = Sculpt(18, 26, 18, 259)
    prof = np.interp(s.Y, [-12, -10.6, 1, 4.4, 6, 9], [5.6, 7, 7, 4, 2.7, 2.7])
    d = np.maximum(np.hypot(s.X, s.Z) - prof, np.maximum(-12 - s.Y, s.Y - 9))
    s.put(d, GLASS)
    s.put(np.maximum(d + 1.1, np.maximum(-10.8 - s.Y, s.Y - .6 + s.noise(4) * .8)), GALL, .05)
    for x, y, z, r in ((-3.4, -7, 4.4, 2.6), (2.6, -8.4, 4.8, 2.2), (.8, -3.4, 5, 2), (-1, .4, 1, 2.4), (5, -4, -2, 2.4)):
        s.put(np.maximum(np.maximum.reduce([np.abs(s.X - x) + np.abs(s.Y - y) * .7, np.abs(s.Y - y) + np.abs(s.Z - z) * .7]) - r, d + 1), EMERALD)
    s.put(np.maximum(np.abs(np.hypot(s.X, s.Z) - 3.2) - .9, np.abs(s.Y - 6) - .9), LEATHER, .1)
    s.put(s.ball(0, 10.2, 0, 3.4, 2.4, 3.2) + s.noise(3) * .5, GUM)
    s.put(s.tube([(0, 11, 0), (1, 12.6, .4)], 1.4, .9), GUM, .1)
    return s, small(25, gui=(12, -24, 0), fit=1.02)


@item('surrogate')
def surrogate():
    """It lies there instead of you, and gets sick instead of you. It is growing."""
    s = Sculpt(24, 28, 20, 263)
    egg = np.sqrt((s.X / np.interp(s.Y, [-12, -4, 12], [8.6, 9.4, 6.4])) ** 2 + (s.Y / 12.2) ** 2 + (s.Z / np.interp(s.Y, [-12, -4, 12], [7.6, 8.2, 5.8])) ** 2) - 1
    s.put(egg, DIAMOND)
    s.put(s.tube([(-3.4, -6, 0), (3.6, -6, -.6), (5, .4, -.6), (1.6, 4, 0)], 2.3, 2.5), FOETUS)
    s.put(s.ball(-1.4, 4.2, 1, 4.6, 4.4, 3.9), FOETUS, .06)
    s.put(s.tube([(3, .6, 2), (-1, -1.6, 4), (-3.8, .2, 3.4)], 1.3, .8), FOETUS, -.05)
    s.put(s.tube([(-3.4, -6, .6), (-5, -3, 2), (-3.4, -2.6, 3.2)], 1.2, .8), FOETUS, -.05)
    s.eye(-2.6, 4, 3.6, 1.9, IRIS, WHITE, PUPIL, lid=FOETUS, look=(-.1, 0, 1))
    a = np.arctan2(s.Z, s.X)
    for ph, k in ((0, 1), (2.1, -1), (4.2, 1)):
        band = np.abs(((a + ph + s.Y * .16 * k + np.sin(s.Y * .4) * .3) / (2 * np.pi) + 10) % 1 - .5) * 2 * np.pi * 7 - 1.1
        s.put(np.maximum.reduce([band, egg * 8, -egg * 8 - 1.3]), GUM, -.06)
    s.put(np.maximum(s.ball(0, -12.6, 0, 7.6, 3.6, 6.6) + s.noise(3) * .8, -14 - s.Y), FLESH)
    s.put(np.maximum(s.ball(0, 12, 0, 4, 2.4, 3.6), s.Y - 13.8), FLESH)
    return s, small(28, gui=(8, -16, 0), fit=1.02)


@item('spine_blade', pulse=True)
def spine_blade():
    """The back of something that was here before the world was."""
    s = Sculpt(22, 46, 12, 267)
    s.put(s.tube([(0, -22, 0), (0, -12, 0)], 1.7, 1.7), NETHER, .1)
    for y in (-19.6, -17.4, -15.2, -13):
        s.put(s.ball(0, y, 0, 2.3, .95, 2.3), LEATHER, .16)
    s.put(s.ball(0, -22, 0, 2.6, 1.8, 2.6), DEBRIS, .1)
    for i in range(9):
        y = -9 + i * 3.4
        k = 1 - i * .068
        x = np.sin(i * .55) * .9
        s.put(np.maximum(np.hypot(s.X - x, s.Z) - 2.7 * k, np.abs(s.Y - y) - 1.35), DEBRIS, .06)
        s.put(s.cyl(y - 1.9, y + 1.9, 1.5 * k, x), EMBER, -.12)
        for sx in (-1, 1):
            s.put(s.tube([(x + sx * 1.8 * k, y, 0), (x + sx * 4.6 * k, y + 1.4, 0), (x + sx * 6.6 * k, y + 4.4 * k, 0)], 1.35 * k, .4), BONE, -.04 + .02 * i)
        s.put(s.cap((x, y, 1.6), (x, y + 1.6, 3.7 * k), 1.0, .4), DEBRIS, .14)
    s.put(s.cap((np.sin(4.95) * .9, 20, 0), (0, 22.6, 0), 1.4, .3), BONE, .1)
    for sx in (-1, 1):
        s.put(s.tube([(0, -11.4, 0), (sx * 4, -11.6, 0), (sx * 7.6, -8.6, 0)], 1.9, .7), DEBRIS, .1)
    s.eye(0, -11.6, 1.2, 2.3, IRIS, WHITE, PUPIL, lid=DEBRIS)
    return s, held(46, 15, 1.0, fit=1.22)


@item('second_heart', pulse=True)
def second_heart():
    """It has nobody of its own any more, so it beats for you."""
    s = Sculpt(24, 28, 20, 269)
    n = s.noise(5)
    d = np.minimum.reduce([s.ball(-2.6, -1, 0, 7, 7, 6.4), s.ball(3.2, -.6, 0, 6, 6.4, 6), s.cap((0, -3, 0), (1.6, -11, .6), 6.2, 1.6)])
    s.put(d + n * .6, CLOT, .12)
    s.paint(np.abs(s.noise(5.4, 3)) - .1, REDST, -.05)
    s.paint(np.abs(s.X * .7 + s.Y * .3 + s.noise(5, 6) * 1.5) - .5 + (s.Y > 5) * 9, CLOT, -.25)
    for pts, r in (([(-1, 4, 0), (-1.6, 8.6, 0), (2, 11.4, 0), (6, 9, -.6), (6.6, 4, -1)], 2.2), ([(-4, 5, 1), (-6, 9, 1.4), (-8.6, 10.6, 1)], 1.8), ([(2, 10.6, 0), (2.8, 13, 0)], 1.6)):
        s.put(s.tube(pts, r, r * .8), COPPER)
    for x, y, z in ((-8.8, 10.8, 1), (2.8, 13, 0)):
        s.put(s.ball(x, y, z, 1.1), REDST)
    for a, b in (((-6, 1, 4), (-1, -4, 6.4)), ((-1, -4, 6.4), (3, -9, 3.6)), ((4, 3, 5), (6, -4, 4))):
        s.put(s.cap(a, b, .8, .6), COPPER, .1)
        s.put(s.ball(*b, 1.2), VERDI)
    for y in (-1.5, 1.5):
        for x in (1.2, 3.4):
            s.put(s.cap((x - .9, y - .9, 6.6 - x * .3), (x + .9, y + .9, 6.6 - x * .3), .5), LEATHER, .3)
    return s, small(27, gui=(8, -20, 0), fit=1.02)


def watch(assets):
    """The eye is closed until something comes near, and then it looks there. The game turns this like the needle of a compass."""
    def look(name):
        return {'type': 'minecraft:model', 'model': f'hollowstar:item/{name}'}
    entries = [{'threshold': max(0.0, i - 0.5), 'model': look(f'watching_eye_{i % 8}')} for i in range(9)]
    model = {'type': 'minecraft:condition', 'property': 'minecraft:has_component', 'component': 'minecraft:lodestone_tracker', 'on_false': look('watching_eye'),
             'on_true': {'type': 'minecraft:range_dispatch', 'property': 'minecraft:compass', 'target': 'lodestone', 'scale': 8.0, 'entries': entries}}
    with open(os.path.join(assets, 'items', 'watching_eye.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump({'model': model}, f, indent=2)
        f.write('\n')
    for i in range(8):  # these are looks and no items
        path = os.path.join(assets, 'items', f'watching_eye_{i}.json')
        if os.path.exists(path):
            os.remove(path)
