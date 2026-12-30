"""The kit for infected plants: parts to build them from, a preview, and the export for the game.

Space: y runs UP, the ground is y=0, the middle of the block is x=z=0 and 32 units are one block (one unit is one texel).
Growths on the side of a block are built on the same ground: y=0 is the surface of the block, y runs away from it, z runs down the trunk.
"""
import json
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.join(HERE, '..', 'item_models'), os.path.join(HERE, '..', 'mob_models')]

from rig import Face, Model, aim, box_faces, euler, pack, to_euler  # noqa: E402
from taint import BALL, DARK, GUT, HAIR, MEAT, NERVE, PALE, PUS, RIB, SINEW, SKIN, STAIN, TOOTH, VESSEL  # noqa: E402,F401
from voxel import Mat  # noqa: E402

CLOT = Mat('#1a0407 #33070c #4d0b13 #67111a #821a22', base=.5, noise=.2)  # darker than on the blocks: here it covers whole sides


def mix(a, b, k):
    return [x + (y - x) * k for x, y in zip(a, b)]


def dyed(colour, dark=(24, 6, 12), light=1.35, base=.5, noise=.16):
    """The colour a plant had, with old blood in its shadows."""
    c = [int(colour[i:i + 2], 16) for i in (1, 3, 5)]
    top = [min(255, x * light + 22) for x in c]
    steps = [mix(dark, c, .12), mix(dark, c, .38), mix(dark, c, .7), c, mix(c, top, .5), top]
    return Mat(' '.join('#%02x%02x%02x' % tuple(int(v) for v in s) for s in steps), base=base, noise=noise)


# ---------------------------------------------------------------- what the parts look like
def wet(mat=MEAT, cord=SINEW, vein=VESSEL, v=.07, bias=0.):
    """Meat with fibres along it."""
    def paint(f):
        f.fill(mat, bias=bias + .1 * np.sin(f.P[..., 0] * 1.9 + f.P[..., 1] * 1.3 + 4 * f.noise(f.P, 5, 9)))
        if cord is not None:
            f.fill(cord, f.noise(f.P, 3, 1) > .42, -.05)
        if v:
            f.fill(vein, np.abs(f.noise(f.P, 3.6, 2)) < v, .12)
    return paint


def skin(mat=SKIN, bruise=.45, v=.05, bias=0., vein=VESSEL):
    """Skin with something blue under it."""
    def paint(f):
        f.fill(mat, bias=bias + .05 * f.noise(f.P, 2, 4) - .06 * (f.edge == 0) * (min(f.w, f.h) > 3))
        f.fill(STAIN, f.noise(f.P, 3.4, 1) > bruise + .2, .16)
        if v:
            f.fill(vein, np.abs(f.noise(f.P, 4, 2)) < v, .1)
    return paint


def bony(t0=0., t1=1., blood=.24, mat=RIB):
    """Bone: bloody where it breaks out, clean at its tip."""
    def paint(f):
        v = (f.j + .5) / f.h if f.name not in ('up', 'down') else np.full((f.h, f.w), 1. if f.name == 'up' else 0.)
        t = t0 + (t1 - t0) * v
        f.fill(mat, bias=.22 * t - .1)
        f.fill(CLOT, t + .3 * f.noise(f.P, 1.4, 6) < blood)
    return paint


def flat(mat, bias=0.):
    return lambda f: f.fill(mat, bias=bias)


def hole(f):
    f.fill(DARK, bias=-.2 + .1 * (f.edge == 0))


def tonguey(mat=GUT):
    def paint(f):
        f.fill(mat, bias=.05 + .08 * ((f.i.astype(int) + f.j.astype(int)) % 2) - .18 * (np.abs(f.i - (f.w - 1) / 2) < .6) * (f.w > 2))
    return paint


def rings(mat=NERVE, gap=CLOT, every=3, wide=1):
    """A windpipe."""
    def paint(f):
        f.fill(mat, bias=.05)
        if f.name not in ('up', 'down'):
            f.fill(gap, f.j % every < wide, -.08)
        else:
            f.fill(DARK, f.edge > 0, -.2)
    return paint


def strands(n, mat=HAIR, wild=.9, seed=0, thin=1.):
    """Single hairs on an empty plane, from its lower edge up."""
    def paint(f):
        dice = np.random.default_rng([f.model.seed, seed, f.w, f.h])
        for _ in range(n):
            x, lean, bend = dice.uniform(0, f.w), dice.uniform(-wild, wild), dice.uniform(-wild, wild)
            top = f.h * dice.uniform(.55, 1) ** thin
            j = np.arange(f.h)
            k = j / f.h
            i = np.floor(x + f.w * .3 * (lean * k + bend * k * k * np.sin(2.6 * k))).astype(int)
            keep = (j < top) & (i >= 0) & (i < f.w)
            where = np.zeros((f.h, f.w), bool)
            where[j[keep], i[keep]] = True
            f.fill(mat, where, dice.uniform(-.2, .3) + .2 * (f.j / f.h))
    return paint


def rag(mat=SKIN, holes=.25, veins=VESSEL):
    """A torn piece of skin that hangs from its lower edge (y=0)."""
    def paint(f):
        n = f.noise(f.P, 2.6, 8) + .45 * f.rng.uniform(-1, 1, (f.h, f.w)) * .5
        end = f.j / f.h
        keep = (n < 1 - 2 * holes - .75 * np.clip(end - .45, 0, 1) * 1.5)
        f.fill(mat, keep, .05 - .15 * end)
        f.fill(veins, keep & (np.abs(f.noise(f.P, 4, 2)) < .09), .1)
        gone = ~keep
        rim = keep & (np.roll(gone, 1, 0) | np.roll(gone, -1, 0) | np.roll(gone, 1, 1) | np.roll(gone, -1, 1))
        f.fill(CLOT, rim & (f.noise(f.P, 1.5, 5) > -.2), .05)
    return paint


def row_of_teeth(step=2, mat=TOOTH):
    """Teeth that stand on the lower edge of an empty plane."""
    def paint(f):
        c = f.i.astype(int) % (step + 1)
        tall = f.h * np.where((f.i.astype(int) // (step + 1)) % 2 == 0, 1, .7) - (np.minimum(c, step - 1 - c) == 0) * (step > 1)
        k = (f.j < tall) & (c < step)
        f.fill(mat, k, .1 - .3 * (f.j == 0))
    return paint


def iris_of(colour):
    c = [int(colour[i:i + 2], 16) for i in (1, 3, 5)]
    return Mat(' '.join('#%02x%02x%02x' % tuple(int(min(255, v * k + a)) for v in c) for k, a in ((.4, 0), (.75, 6), (1.1, 20), (1.3, 50))), base=.5, noise=.1)


def ball_of(iris, slit=False):
    """The front of an eye. Its other sides are white with blood in it."""
    def paint(f):
        f.fill(BALL, bias=.05)
        f.fill(CLOT, np.abs(f.noise(f.P, 1.7, 2)) < (.1 if f.name == 'north' else .2), .1)
        if f.name != 'north':
            return
        x, y = f.i - (f.w - 1) / 2, f.j - (f.h - 1) / 2
        r = np.hypot(x, y)
        big = f.w * .36
        f.fill(iris, r < big, .22 - .16 * r / max(big, .1))
        f.fill(DARK, (r < big * .52) if not slit else ((np.abs(x) < .7) & (np.abs(y) < big)), -.5)
        if f.w > 4:
            f.fill(BALL, (f.i == round((f.w - 1) / 2 - big * .5)) & (f.j == round((f.h - 1) / 2 + big * .5)), .5)
    return paint


def face_of(mat=SKIN, mouth=.5, eyes='holes', seed=0):
    """A face on the front of a box. `mouth`: how far it is open."""
    base = skin(mat, .5, .04)

    def paint(f):
        base(f)
        if f.name != 'north':
            return
        x = (f.i - (f.w - 1) / 2) / f.w * 2
        y = 1 - (f.j + .5) / f.h  # from the top
        side = np.abs(np.abs(x) - .46)
        socket = (side / .3) ** 2 + ((y - .36) / .13) ** 2
        f.fill(STAIN, socket < 2.1, .1)
        if eyes == 'holes':
            f.fill(DARK, socket < 1, -.15)
            f.fill(CLOT, (side < .09) & (y > .42) & (y < .42 + .3 * (.6 + .4 * np.sign(x))), .1)
        elif eyes == 'white':
            f.fill(BALL, socket < .9, .1)
        else:  # closed
            f.fill(DARK, (side < .28) & (np.abs(y - .38) < .55 / f.h), 0)
        m = (x / .52) ** 2 + ((y - .76) / max(.05 + .17 * mouth, .5 / f.h)) ** 2
        f.fill(CLOT, m < 1.7, -.05)
        f.fill(DARK, m < 1, -.2)
        if mouth > .3 and f.w > 6:
            f.fill(TOOTH, (m < 1) & (m > .45) & (f.i.astype(int) % 2 == 0), .1)
    return paint


# ---------------------------------------------------------------- shapes
def V(*p):
    return np.array(p, float)


def look(d):
    """Turns the front (-z) of a part to d and keeps it upright."""
    z = -np.array(d, float) / np.linalg.norm(d)
    y = np.array([0, 1., 0]) if abs(z[1]) < .95 else np.array([0, 0, 1.])
    x = np.cross(y, z)
    x /= np.linalg.norm(x)
    return to_euler(np.stack([x, np.cross(z, x), z], 1))


def rod(p, L, w, paint, d=None, at=(0, 0, 0), sink=.3, low=True):
    """A box that starts at the origin of the part and runs along +y. Any size, whole texels."""
    d = w if d is None else d
    a, b, c = (max(1, int(np.ceil(v - .2))) for v in (w, L, d))
    p.box(at[0] - a / 2, at[1] + (L - b) / 2, at[2] - c / 2, a, b, c, paint, ((w - a) / 2, (L - b) / 2 + sink, (d - c) / 2), **({} if low else {'faces': ('north', 'south', 'east', 'west', 'up')}))
    return p


def tube(g, pts, w0, w1, paint, d=1., name='t'):
    """A bent, tapering tube through the points. `paint` is a skin or skin(i, n). Returns the last point and its direction."""
    pts = [np.array(p, float) for p in pts]
    n = len(pts) - 1
    for i in range(n):
        way = pts[i + 1] - pts[i]
        w = w0 + (w1 - w0) * (i + .5) / n
        q = g.child(name, pts[i], aim(way))
        rod(q, np.linalg.norm(way), w, paint(i, n) if paint.__code__.co_argcount == 2 else paint, w * d, low=False)
    return pts[-1], (pts[-1] - pts[-2]) / np.linalg.norm(pts[-1] - pts[-2])


def arc(a, b, n=4, bow=(0, 0, 0), wild=0., dice=None):
    """Points from a to b that swing out by `bow` in the middle."""
    a, b, bow = V(*a), V(*b), V(*bow)
    out = [a + (b - a) * k + bow * 4 * k * (1 - k) for k in np.linspace(0, 1, n + 1)]
    if wild and dice is not None:
        out = [p + dice.uniform(-wild, wild, 3) * (0 < i < n) for i, p in enumerate(out)]
    return out


def joints(p, segs, bend, paint, name='j', side=0.):
    """Pieces that follow each other, each bent against the last. `segs`: (length, width). Returns the parts."""
    out, prev = [], 0
    for i, (L, w) in enumerate(segs):
        b = bend[min(i, len(bend) - 1)] if np.iterable(bend) else bend
        p = p.child(name, (0, prev, 0), (b, 0, side)) if i else p
        rod(p, L, w, paint(i, len(segs)) if paint.__code__.co_argcount == 2 else paint, low=False)
        out.append(p)
        prev = L
    return out


def finger(g, at, to, L=14, w=2.2, curl=16, mat=None, roll=0, nail=True, black=False, fine=True):
    """Three bones, thick knuckles, a nail."""
    paint = skin(mat or SKIN, .4, .05)
    p = g.child('f', at, aim(to, roll))
    parts = joints(p, ((L * .44, w), (L * .32, w * .9), (L * .24, w * .8)) if L > 9 or fine else ((L * .55, w), (L * .45, w * .85)), (0, curl, curl) if L > 9 or fine else (0, curl * 1.7), paint)
    for q, k in zip(parts[1:], (1.22, 1.1) if fine else ()):
        rod(q.child('k', (0, -w * .4, 0)), w * .8, w * k, skin(mat or SKIN, .2, .08, -.12), sink=0)
    if nail:
        q = parts[-1].child('n', (0, L * .24 - w * .7, -w * .42), (-8, 0, 0))
        q.box(-w * .35, 0, 0, max(1, round(w * .7)), max(1, round(w)), 1, flat(DARK if black else TOOTH, .1), faces=('north', 'up'))
    return parts


def hand(g, at, to, s=6, spread=15, curl=14, n=4, thumb=True, mat=None, roll=0, wrist=0., L=1.7, black=False, fine=False):
    """`s` is how wide the palm is."""
    paint = skin(mat or SKIN, .4, .06)
    p = g.child('h', at, aim(to, roll))
    if wrist:
        rod(p.child('w', (0, -wrist, 0)), wrist + 1, s * .5, paint, s * .4)
    rod(p, s * .95, s, paint, s * .38)
    for i in range(n):
        k = i - (n - 1) / 2
        finger(p, (k * s / n, s * .88, 0), (np.sin(np.radians(k * spread)), np.cos(np.radians(k * spread)), -.12), s * (L - .13 * abs(k + .4)), s * .8 / n, curl, mat, black=black, fine=fine)
    if thumb:
        finger(p, (s * .5, s * .25, 0), (.85, .6, -.25), s * L * .68, s * .24, curl * .8, mat, roll=30, black=black, fine=fine)
    return p


def eye(g, at, to, r=3., iris='#b87020', open_=.7, lid=None, slit=False, lids=True):
    """A ball with lids that stand apart by `open_`."""
    p = g.child('e', at, look(to))
    k = max(2, int(round(2 * r)))
    p.box(-k / 2, -k / 2, -k / 2, k, k, k, ball_of(iris_of(iris), slit), (r - k / 2,) * 3)
    if lids:
        paint = lid or skin(SKIN, .3, .08, -.05)
        for s in (1, -1):
            q = p.child('l', (0, 0, 0), (s * (12 + 62 * open_), 0, 0))
            a = k + 1
            q.box(-a / 2, 0 if s > 0 else -a / 2 - .5, -a / 2 - .4, a, max(1, a // 2), a, paint, (.1, 0, .1))
    return p


def tooth(g, at, to, L=5, w=2., roots=0, mat=TOOTH):
    """Points along `to`. With roots it is one that somebody has lost."""
    p = g.child('o', at, aim(to))
    if roots:
        rod(p, L * .45, w, bony(.55, 1, .3, mat))
        for i in range(roots):
            x = (i - (roots - 1) / 2) * w * .55
            rod(p.child('r', (x, 0, 0), (180, 0, 12 * (i - (roots - 1) / 2))), L * .55, w * .34, bony(.6, .1, .3, mat))
    elif w < 1.9 and L < 4.5:
        rod(p, L, w * .8, bony(0, 1, .2, mat), low=False)
    else:
        rod(p, L * .55, w, bony(0, .6, .2, mat), low=False)
        rod(p.child('p', (0, L * .5, 0), (7, 0, 0)), L * .5, w * .55, bony(.6, 1, 0, mat))
    return p


def spine(g, pts, w0, w1, every=1, thorn=1.6, sides=.9, blood=.1):
    """A backbone through the points: one vertebra each, with its thorns."""
    pts = [np.array(p, float) for p in pts]
    n = len(pts) - 1
    for i in range(n):
        way = pts[i + 1] - pts[i]
        L, w = np.linalg.norm(way), w0 + (w1 - w0) * i / max(n - 1, 1)
        q = g.child('v', pts[i], aim(way))
        rod(q, L * .72, w, bony(.4, .8, blood), sink=0)
        rod(q.child('d', (0, L * .7, 0)), L * .3, w * .72, flat(CLOT, .05), sink=.1)
        if i % every == 0:
            if thorn:
                rod(q.child('s', (0, L * .3, w * .3), (62, 0, 0)), w * thorn, w * .36, bony(.3, 1, 0))
            for s in (-1, 1):
                if sides:
                    rod(q.child('s', (s * w * .3, L * .3, 0), (0, 0, -s * 78)), w * sides, w * .34, bony(.3, .9, 0))
    return pts[-1]


def ribs(g, at, to, n=4, r=7., L=1.6, w=1.2, gap=4, open_=.25, taper=.12, blood=.18):
    """Pairs of ribs that close in front (-z) of a line from `at` along `to`."""
    p = g.child('c', at, aim(to))
    for i in range(n):
        k = 1 - taper * abs(i - n * .35)
        for s in (-1, 1):
            q = p.child('r', (0, i * gap, 0), (0, s * (18 + 40 * open_), s * 74))
            joints(q, [(r * L * .36 * k, w), (r * L * .34 * k, w * .92), (r * L * .34 * k, w * .8)], (0, -58 + 22 * open_, -56 + 26 * open_), lambda j, m: bony(j / m, (j + 1) / m, blood))
    return p


def lump(g, at, r, paint, dice, squash=1., n=2):
    """Something round."""
    p = g.child('u', at)
    for i in range(n):
        d = 2 * r * (.86, .8, .74)[i]
        a, b = max(1, int(np.ceil(d - .2))), max(1, int(np.ceil(d * squash - .2)))
        q = p.child('b', dice.uniform(-.08, .08, 3) * r * i, (0, 0, 0) if n == 1 else dice.uniform(-45, 45, 3) if i else dice.uniform(-12, 12, 3))
        q.box(-a / 2, -b / 2, -a / 2, a, b, a, paint, ((d - a) / 2, (d * squash - b) / 2, (d - a) / 2))
    return p


def mouth(g, at, to, r=5., n=8, lip=None, teeth=1, deep=2., lipw=None, L=None, roll=0., close=20, wide=1.):
    """A ring of lips around a throat, with teeth that lean inwards."""
    p = g.child('m', at, look(to))
    lip = lip or wet(CLOT, None, VESSEL, .05, .15)
    a = max(2, int(round(2 * r - 1)))
    p.box(-a / 2, -a / 2, 0, a, a, max(1, int(deep)), hole, ((wide - 1) * a / 2, 0, 0))
    lipw = lipw or r * .5
    side = 2 * r * np.tan(np.pi / n) + .4
    for i in range(n):
        b = 360 * i / n + roll
        x, y = np.sin(np.radians(b)) * r * wide, np.cos(np.radians(b)) * r
        q = p.child('l', (x, y, 0), (0, 0, -b))
        q.box(-round(side) / 2, -1, -1.2, max(1, round(side)), max(1, round(lipw)), 2, lip, (.12, .1, .1 + deep * .2))
        if teeth and i % teeth == 0:
            tooth(q, (0, -.4, -.3), (0, -np.cos(np.radians(close)), -np.sin(np.radians(close))), L or r * .75, max(1., side * .5))
    return p


def tongue(g, at, to, L=14, w=5, curl=14, mat=GUT, roll=0, n=4, tip=.6, side=0):
    p = g.child('t', at, aim(to, roll))
    prev = 0
    for i in range(n):
        p = p.child('t', (0, prev, 0), (curl, 0, side)) if i else p
        k = 1 - (1 - tip) * (i / (n - 1)) ** 2
        rod(p, L / n, w * k, tonguey(mat), max(1, w * .34 * k))
        prev = L / n
    return p


def ear(g, at, to, s=8, mat=SKIN, roll=0):
    """An ear that listens towards `to`."""
    p = g.child('a', at, look(to))
    p = p.child('a', (0, 0, 0), (0, 0, roll))
    paint = skin(mat, .5, .05)
    p.box(-s * .3 // 1, -s / 2, 0, max(2, int(s * .6)), int(s), 1, lambda f: (paint(f), f.fill(CLOT, (f.edge > 0), -.12), f.fill(DARK, (np.abs(f.i - f.w * .55) < 1.1) & (np.abs(f.j - f.h * .42) < 1.6), -.2)))
    for x, y, b, L in ((-.3, -.1, 0, .5), (-.24, .38, -38, .36), (.02, .54, -82, .3), (.28, .4, -140, .34), (.3, .12, 178, .3), (.1, -.36, 60, .3), (.0, .05, 20, .34)):
        rod(p.child('r', (x * s, y * s, -.9), (0, 0, b)), L * s, max(1.2, s * .15), paint, max(1.4, s * .2))
    rod(p.child('r', (-.08 * s, -.62 * s, -.5)), s * .24, s * .3, paint, max(1.4, s * .2))
    return p


def face(g, at, to, w=10, h=13, mat=SKIN, mouth_=.7, eyes='holes', deep=4, nose=True, turn=0):
    """A face that somebody still wears."""
    p = g.child('x', at, look(to))
    p = p.child('x', (0, 0, 0), (0, 0, turn))
    p.box(-w / 2, -h / 2, -1, w, h, deep, face_of(mat, mouth_, eyes))
    paint = skin(mat, .5, .04, .03)
    rod(p.child('b', (-w * .42, h * .25, -1.4), (0, 0, -90)), w * .84, h * .12, paint, 1.4)
    if nose:
        rod(p.child('n', (0, -h * .06, -1.5), (-9, 0, 0)), h * .26, w * .17, paint, 1.8)
    rod(p.child('c', (-w * .28, -h * .47, -1.3), (0, 0, -90)), w * .56, h * .12, paint, 1.6)
    return p


def skull(g, at, to, s=8, jaw=24, mat=RIB, long=0.):
    """`long` stretches it into the head of an animal."""
    p = g.child('x', at, look(to))

    def front(f):
        bony(.5, .9, 0, mat)(f)
        if f.name != 'north':
            f.fill(STAIN, np.abs(f.noise(f.P, 3, 2)) < .06, .1)
            return
        x, y = np.abs((f.i - (f.w - 1) / 2) / f.w * 2), 1 - (f.j + .5) / f.h
        f.fill(DARK, ((x - .5) / .32) ** 2 + ((y - .5) / .24) ** 2 < 1, -.2)
        f.fill(DARK, (x < .15) & (y > .68) & (y < .9), -.1)
    w, h = int(s), int(round(s * .85))
    p.box(-w / 2, -h / 2, -w / 2, w, h, w, front)
    m = max(2, int(round(s * .62)))
    if long:
        rod(p.child('s', (0, -h * .22, -w * .4), (-90, 0, 0)), s * long, m * .9, bony(.4, 1, 0, mat), h * .42)
    reach = s * (long + .12)
    up = p.child('t', (0, -h * .48, -w * .42 - (s * long - 1 if long else 0)), (180, 0, 0))
    up.box(-m / 2, 0, 0, m, 2, 0, row_of_teeth(1), faces=('north', 'south'))
    j = p.child('j', (0, -h * .5, w * .1), (-jaw, 0, 0))
    rod(j.child('j', (0, 0, 0), (-90, 0, 0)), w * .55 + reach, m * .95, bony(.4, .9, .1, mat), max(1.2, h * .2))
    k = j.child('t', (0, h * .1, -w * .5 - reach + 1))
    k.box(-m / 2, 0, 0, m, 2, 0, row_of_teeth(1), faces=('north', 'south'))
    return p


def sheet(g, at, rot, w, h, paint, both=True):
    """An empty plane that stands on its lower edge."""
    p = g.child('s', at, rot)
    p.box(-w / 2, 0, 0, int(w), int(h), 0, paint, faces=('north', 'south') if both else ('north',))
    return p


def tuft(g, at, w, h, n, mat=HAIR, wild=.9, planes=2, seed=0, lean=0., turn=0., thin=1.):
    for i in range(planes):
        sheet(g, at, (lean, turn + 180 * i / planes, 0), w, h, strands(n, mat, wild, seed + i, thin))


# ---------------------------------------------------------------- from boxes to what the game draws
class Plant(Model):
    def __init__(self, name, seed):
        super().__init__(name, seed=seed)
        self.g = self.root('g', (0, 24, 0), (0, 0, 180), .5)


TO_BLOCK = np.array([[-1, 0, 0, 8], [0, -1, 0, 24], [0, 0, 1, 8], [0, 0, 0, 1.]])


def shapes(m):
    """Every box with its place in the block (16 units), its size and how far it grows."""
    out = []
    for p in m.all_parts():
        for b in p.boxes:
            out.append((p, b, TO_BLOCK @ p.world()))
    return out


def inside(points, lo, hi, inv, skip):
    """Which points lie inside of any other box."""
    q = np.einsum('bij,pj->bpi', inv[:, :3, :3], points) + inv[:, None, :3, 3]
    k = ((q > lo[:, None]) & (q < hi[:, None])).all(2)
    k[skip] = False
    return k.any(0)


def paint_all(models):
    """One sheet for all looks of a plant. Gives each model its quads: corner, edge along u, edge along v (block units) and where they are in the sheet."""
    todo = [(m, *s) for m in models for s in shapes(m)]
    W, H, pos = pack([(2 * (b.d[0] + b.d[2]) + 1, b.d[1] + b.d[2] + 1) for _, _, b, _ in todo])
    img, used = np.zeros((H, W, 4), np.uint8), np.zeros((H, W), bool)
    for m in models:
        m.quads = []
        mine = [(i, t) for i, t in enumerate(todo) if t[0] is m]
        solid = []
        for _, (_, p, b, M) in mine:
            o, d, k = np.array(b.o), np.array(b.d, float), np.array(b.grow)
            solid.append((o - k + .02, o + d + k - .02, np.linalg.inv(M)) if (d > 0).all() else (np.full(3, 1e9), np.full(3, 1e9), np.eye(4)))
        lo, hi, inv = (np.array([s[k] for s in solid]) for k in range(3))
        for at, (i, (_, p, b, M)) in enumerate(mine):
            size, k = np.array(b.d, float), np.array(b.grow)
            f_ = np.where(size > 0, (size + 2 * k) / np.where(size > 0, size, 1), 1)
            mid = np.array(b.o) + size / 2
            for name, spec in box_faces(b).items():
                u, v, w, h, c, U, V_, N = spec
                f = Face(m, b, name, p.world(), spec)
                b.skin(f)
                x, y = pos[i][0] + u, pos[i][1] + v
                o = mid + (c - mid) * f_
                eu, ev = U * f_ * w, V_ * f_ * h
                R = M[:3, :3]
                o, eu, ev, n = R @ o + M[:3, 3], R @ eu, R @ ev, R @ N
                n = n / np.linalg.norm(n)
                if (size > 0).all():
                    probe = np.array([o + eu * a + ev * e + n * .03 for a in (.04, .5, .96) for e in (.04, .5, .96)])
                    if inside(probe, lo, hi, inv, at).all() or not f.rgba[..., 3].any():
                        continue
                img[y:y + h, x:x + w] = f.rgba
                used[y:y + h, x:x + w] = True
                if np.dot(np.cross(ev, eu), n) < 0:
                    o, eu, x, w = o + eu, -eu, x + w, -w
                m.quads.append((o, eu, ev, (x, y, w, h)))
    if used.any():  # what lies between the faces gets their colours, so that nothing dark or empty bleeds in from afar
        i, j = ndimage.distance_transform_edt(~used, return_distances=False, return_indices=True)
        fill = img[i, j]
        fill[..., 3] = 255
        img[~used] = fill[~used]
    return img


def as_json(m, size):
    out = []
    for o, u, v, (x, y, w, h) in m.quads:
        out.append([round(float(a) / 16, 4) + 0. for a in (*o, *u, *v)] + [round(x / size[0], 5), round(y / size[1], 5), round(w / size[0], 5), round(h / size[1], 5)])
    return out


# ---------------------------------------------------------------- preview
SUN = V(-.35, .8, -.5) / np.linalg.norm(V(-.35, .8, -.5))


def draw(m, img, w=300, h=300, yaw=28, pitch=-16, zoom=9., centre=(8, 9, 8), ss=2):
    """Draws the quads as the game would. Units are 16 a block."""
    W, H, zoom = w * ss, h * ss, zoom * ss
    a, b = np.radians(yaw), np.radians(pitch)
    ry = np.array([[np.cos(a), 0, np.sin(a)], [0, 1, 0], [-np.sin(a), 0, np.cos(a)]])
    rx = np.array([[1, 0, 0], [0, np.cos(b), -np.sin(b)], [0, np.sin(b), np.cos(b)]])
    R = np.diag([-1., -1, 1]) @ rx @ ry  # seen from the north, which is the front
    out, zb = np.zeros((H, W, 4)), np.full((H, W), 1e9)
    for o, u, v, (x, y, tw, th) in m.quads:
        n = np.cross(v, u)
        n = n / max(np.linalg.norm(n), 1e-9)
        p, q, s = R @ (o - V(*centre)), R @ u, R @ v
        if (R @ n)[2] > -1e-4:
            continue
        pts = np.array([p, p + q, p + s, p + q + s])[:, :2] * zoom + [W / 2, H / 2]
        x0, x1 = max(int(pts[:, 0].min()), 0), min(int(pts[:, 0].max()) + 2, W)
        y0, y1 = max(int(pts[:, 1].min()), 0), min(int(pts[:, 1].max()) + 2, H)
        D = q[0] * s[1] - q[1] * s[0]
        if x0 >= x1 or y0 >= y1 or abs(D) < 1e-9:
            continue
        X, Y = np.meshgrid((np.arange(x0, x1) + .5 - W / 2) / zoom - p[0], (np.arange(y0, y1) + .5 - H / 2) / zoom - p[1])
        k, e = (X * s[1] - Y * s[0]) / D, (q[0] * Y - q[1] * X) / D
        z = p[2] + k * q[2] + e * s[2]
        ok = (k >= 0) & (k < 1) & (e >= 0) & (e < 1) & (z < zb[y0:y1, x0:x1])
        ui = np.clip(np.floor(x + np.clip(k, 0, .9999) * tw).astype(int), 0, img.shape[1] - 1)
        vi = np.clip(np.floor(y + np.clip(e, 0, .9999) * th).astype(int), 0, img.shape[0] - 1)
        col = img[vi, ui].astype(float)
        ok &= col[..., 3] > 25
        col[..., :3] *= .62 + .38 * max(0, float(n @ SUN)) + .06 * n[1]
        out[y0:y1, x0:x1][ok] = col[ok]
        zb[y0:y1, x0:x1][ok] = z[ok]
    al = out[..., 3] > 0
    out[..., :3] *= al[..., None]
    out[..., 3] = al * 255
    s = out.reshape(h, ss, w, ss, 4).mean((1, 3))
    s[..., :3] = np.where(s[..., 3:] > 0, s[..., :3] / np.maximum(s[..., 3:] / 255, 1e-6), 0)
    return Image.fromarray(np.clip(s, 0, 255).astype(np.uint8))


def save(img, path):
    from rig import save_png
    os.makedirs(os.path.dirname(path), exist_ok=True)
    save_png(img, path)


def write(data, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, separators=(',', ':'))
