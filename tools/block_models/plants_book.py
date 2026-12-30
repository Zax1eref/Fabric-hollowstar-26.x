"""What becomes of every plant. Each has an idea of its own; none is another one in a different colour."""
import numpy as np

from plants import (BALL, CLOT, DARK, GUT, HAIR, MEAT, NERVE, PALE, PUS, RIB, SINEW, SKIN, STAIN, TOOTH, VESSEL, V, arc, bony, dyed, ear, eye, face, finger, flat, hand, hole, joints, look, lump, mouth, rag,
                    ribs, rings, rod, row_of_teeth, sheet, skin, skull, spine, strands, tongue, tonguey, tooth, tube, tuft, wet)
from rig import aim

BOOK = {}  # name -> rule


def plant(*names, kind='ground', by=None, steps=None, looks=2, tall=False, chance=(1, 1), weights=None):
    """`kind` says how the game puts it into the world, see PlantShapes.java.
    `by` is the property of the block that chooses the step, `steps` which step each of its values has.
    `chance`: how often something grows out of a side, in stage 2 and 3. `weights`: how often each look is there."""
    def keep(make):
        for n in names:
            BOOK[n] = dict(make=make, file=names[0], kind=kind, by=by, steps=steps, looks=looks, tall=tall, chance=chance, weights=weights)
        return make
    return keep


class Bed:
    """What a plant gets to know: g is the ground it stands on, t the stage (2 or 3), k how large it is by now, d its dice, s its step, i its look."""

    def __init__(self, g, name, t, s, i, d):
        self.g, self.name, self.t, self.s, self.i, self.d = g, name, t, s, i, d
        self.k = .74 if t == 2 else 1.
        self.full = t == 3

    def r(self, a, b):
        return self.d.uniform(a, b)

    def spin(self):
        return self.r(0, 360)


def way(yaw, up):
    """A direction: `yaw` around, `up` in degrees above the ground."""
    a, b = np.radians(yaw), np.radians(up)
    return V(np.sin(a) * np.cos(b), np.sin(b), -np.cos(a) * np.cos(b))


SCALP = skin(SKIN, .3, .07, -.12)
CORD = wet(CLOT, None, VESSEL, .1, -.05)
SKINS = skin()


# ================================================================ grass
@plant('short_grass', looks=5, weights=(5, 5, 2, 1, 1))
def short_grass(b):
    """Somebody lies under the meadow: hair, and here and there a hand that has not given up."""
    k, turn = b.k, b.spin()
    if b.i < 3:
        tuft(b.g, (b.r(-3, 3), 0, b.r(-3, 3)), 26, int(25 * k), 15, HAIR, 1.5, 2, b.i, 0, turn)
        rod(b.g.child('m', (0, -.6, 0), (0, turn, 0)), 2.2, 11 * k, SCALP, 9 * k)
        if b.i == 2 and b.full:
            ear(b.g, (4, 2.6, -4), way(turn, 50), 6.5, roll=40)
    elif b.i == 3:
        for j in range(4 if b.full else 3):
            a = turn + 34 * (j - 1.5)
            finger(b.g, way(a, 0) * 4.5, way(a, 74 - 4 * j), (22, 25, 23, 17)[j] * k, 2.7, -15, fine=False)
    else:
        tuft(b.g, (0, 0, 0), 24, int(17 * k), 11, HAIR, 1.6, 2, 7, 0, turn)
        finger(b.g, (3, 0, 0), way(turn, 78), 20 * k, 2.6, 24, fine=False)
        finger(b.g, (-4, 0, 2), way(turn + 80, 66), 13 * k, 2.4, 30, fine=False)


@plant('tall_grass', tall=True, looks=2)
def tall_grass(b):
    """Arms, thinner than any arm should be."""
    k, turn = b.k, b.spin()
    for j in range(2 + b.i):
        a = turn + 130 * j + b.r(-15, 15)
        h = (50, 37, 28)[j] * k
        foot = way(a, 0) * (4 + 2 * j)
        elbow = foot + way(a, 78) * h * .5
        wrist = elbow + way(a + 120 + b.r(-20, 20), 74) * h * .42
        tube(b.g, [foot, elbow], 2.8, 2.3, SKINS)
        lump(b.g, elbow, 1.8, SKINS, b.d, n=1)
        tube(b.g, [elbow, wrist], 2.3, 1.7, SKINS)
        hand(b.g, wrist, way(a + 120, 62 - 70 * (j == 0)), 5, 17, 17, L=1.9, roll=b.spin())
    tuft(b.g, (0, 0, 0), 26, 15, 12, HAIR, 1.5, 2, 3, 0, turn)


@plant('fern', looks=2)
def fern(b):
    """The leaf is a ribcage, picked clean."""
    turn = b.spin()
    for j in range(2 if b.full else 1):
        a = turn + 150 * j
        pts = [way(a, 0) * 2 + way(a, 90) * y + way(a, 0) * x for x, y in ((0, 0), (1, 6), (3.5, 12), (7.5, 17), (12.5, 20))]
        pts = [p * (b.k if j == 0 else .8) for p in pts]
        tube(b.g, pts, 2.2, 1.2, lambda i, n: (lambda f: (bony(i / n, (i + 1) / n, .1)(f), f.fill(CLOT, f.j < 1, .1))))
        for i, p in enumerate(pts[1:]):
            L = (9, 8, 6, 4)[i] * b.k
            side = way(a + 90, 0)
            for s in (-1, 1):
                q = b.g.child('r', p, aim(side * s + V(0, .25, 0) + way(a, 0) * .35))
                joints(q, [(L * .45, 1.1), (L * .35, 1.), (L * .3, .8)], (0, 24, 26) if s < 0 else (0, -24, -26), lambda j_, n: bony(j_ / n, (j_ + 1) / n, .2))


@plant('large_fern', tall=True, looks=2)
def large_fern(b):
    """A backbone that has grown out of the ground and carries its ribs like leaves. Something still beats in it."""
    turn, k = b.spin(), b.k
    lean = way(turn, 0)
    pts = [V(0, 0, 0) + lean * x * k + V(0, y * k, 0) for x, y in ((0, 0), (1, 8), (.5, 16), (-1, 24), (-1.5, 32), (0, 40), (4, 47), (9, 51))]
    spine(b.g, pts, 4, 2, 1, 1.5, .8)
    for i, L in ((2, 15), (3, 15), (4, 13), (5, 10), (6, 7)):
        for s in (-1, 1):
            q = b.g.child('r', pts[i], aim(way(turn + 90, 0) * s + V(0, .2, 0) + lean * .5))
            joints(q, [(L * k * .4, 1.6), (L * k * .35, 1.4), (L * k * .3, 1.)], (0, 34, 38) if s < 0 else (0, -34, -38), lambda j, n: bony(j / n, (j + 1) / n, .2))
    if b.full:
        lump(b.g, pts[3] + lean * 5, 4, wet(CLOT, MEAT, VESSEL, .12, .05), b.d, 1.2)
        for p in (pts[4], pts[2]):
            tube(b.g, arc(pts[3] + lean * 5, p, 2, lean * 2), 1.4, 1., CORD)


@plant('bush', looks=2)
def bush(b):
    """A nest of hair. It has been watching for a while."""
    turn, k = b.spin(), b.k
    lump(b.g, (0, 7 * k, 0), 8 * k, wet(HAIR, None, DARK, .1), b.d, .8, 3)
    tuft(b.g, (0, 1, 0), 32, int(24 * k), 26, HAIR, 2.2, 3, 5, 0, turn)
    for j, (a, up, r) in enumerate(((0, 25, 2.6), (75, 40, 1.9), (150, 15, 2.2), (255, 35, 2.4), (310, 60, 1.6))[:3 if not b.full else 5]):
        w = way(turn + a, up)
        eye(b.g, V(0, 7 * k, 0) + w * (7.6 * k), w, r, ('#a8781c', '#7a8f8c', '#8a2a1c')[j % 3], .75, lids=j < 3, lid=wet(HAIR, None, None, 0))


@plant('dead_bush', looks=2)
def dead_bush(b):
    """All the vessels of an arm, dried, with nothing left around them."""
    def branch(p, to, L, w, depth):
        end = p + to * L
        tube(b.g, arc(p, end, 2, b.d.uniform(-1, 1, 3) * L * .12), w, w * .7, wet(STAIN, None, CLOT, .12, .05))
        if depth:
            for s in (-1, 1):
                to2 = to + b.d.uniform(-.25, .25, 3) + s * way(b.spin(), 0) * .75
                branch(end, to2 / np.linalg.norm(to2), L * b.r(.6, .85), w * .68, depth - 1)
    turn = b.spin()
    for j in range(3):
        branch(V(0, 0, 0), way(turn + 120 * j, 58), 8.5 * b.k, 1.9, 2 if b.full else 1)
    tooth(b.g, (0, 0, 0), (0, 1, 0), 4, 3)


@plant('short_dry_grass', looks=3)
def short_dry_grass(b):
    """Fish bones, stuck upright."""
    turn = b.spin()
    for j in range(2 + b.i % 2):
        a = turn + 110 * j
        foot, to = way(a, 0) * 5, way(a + 30, 70 - 8 * j)
        L = (17, 13, 10)[j] * b.k
        tube(b.g, [foot, foot + to * L], 1.1, .8, bony(0, 1, .2))
        for i in range(4):
            p = foot + to * L * (.3 + .18 * i)
            for s in (-1, 1):
                rod(b.g.child('r', p, aim(way(a + 120, 0) * s + to * .7)), (5.5 - i) * b.k, .7, bony(.4, 1, 0))


@plant('tall_dry_grass', looks=2)
def tall_dry_grass(b):
    """Legs of something that lies on its back down there."""
    turn = b.spin()
    dark = wet(HAIR, STAIN, None, 0, .05)
    for j in range(5 if b.full else 3):
        a = turn + 72 * j + b.r(-12, 12)
        p0 = way(a, 0) * 2.5
        p1 = p0 + way(a, 66) * b.r(10, 14) * b.k
        p2 = p1 + way(a, 80) * b.r(10, 13) * b.k
        p3 = p2 + way(a + 10, -38) * b.r(8, 11) * b.k
        for x, y, w in ((p0, p1, 1.9), (p1, p2, 1.5), (p2, p3, 1.)):
            tube(b.g, [x, y], w, w * .75, dark)
        lump(b.g, p1, 1.5, dark, b.d, n=1)
        for q in (p2, (p1 + p2) / 2):
            rod(b.g.child('s', q, aim(way(a, 20))), 2.8, .7, bony(.2, .8, 0, STAIN))


@plant('firefly_bush', looks=2)
def firefly_bush(b):
    """The lights were eyes. They have all come out on their nerves to look."""
    turn = b.spin()
    lump(b.g, (0, 2, 0), 5.5, wet(MEAT), b.d, .6, 2)
    for j in range(9 if b.full else 5):
        a = turn + 137 * j
        r = 3 + .8 * j
        top = way(a, 0) * r + V(0, (12 + (j * 5) % 15) * b.k, 0)
        tube(b.g, arc(way(a, 0) * 2, top, 3, way(a + 90, 0) * b.r(-3, 3)), 1., .8, wet(NERVE, None, CLOT, .1))
        eye(b.g, top, way(a, 12), 2.1 if j % 3 else 2.7, '#d8a83a', 1, lids=False, slit=j % 2 == 0)


@plant('leaf_litter', kind='facing', by='segment_amount', steps=[0, 1, 2, 3], looks=1)
def leaf_litter(b):
    """What the thing that lives here has shed."""
    for j in range(b.s + 1):
        x, z = ((-8, -8), (8, -8), (8, 8), (-8, 8))[j]
        for i in range(2 if b.full else 1):
            p = b.g.child('s', (x + b.r(-2, 2), .5 + .5 * i, z + b.r(-2, 2)), (0, b.spin(), 0)).child('s', (0, 0, 0), (-90 + b.r(2, 9), 0, 0))
            p.box(-7, -6, 0, 14, 12, 0, rag((SKIN, PALE, STAIN)[(j + i) % 3], .2), faces=('north', 'south'))
        if b.full and j % 2 == 0:
            for q in range(3):
                rod(b.g.child('n', (x + b.r(-4, 4), .8, z + b.r(-4, 4)), (90 + b.r(-12, 12), b.spin(), 0)), 2.6, 2., flat(TOOTH), .5)


@plant('seagrass', looks=3)
def seagrass(b):
    """The hair of the drowned stands up in the water."""
    turn = b.spin()
    tuft(b.g, (0, 1, 0), 24, int(30 * b.k), 16, dyed('#2c4a3c'), 1.8, 2, b.i, 0, turn, .7)
    if b.i == 0:
        face(b.g, (0, 1.5, 0), (.2, 1, -.35), 9, 10, PALE, .8, 'white', 4)
    else:
        rod(b.g.child('m', (0, -.6, 0)), 2, 9, skin(PALE, .3, .08), 8)


@plant('tall_seagrass', tall=True, looks=2)
def tall_seagrass(b):
    """She floats just under the surface. You only see her hair and her fingers."""
    turn = b.spin()
    pale = skin(PALE, .35, .08)
    face(b.g, (0, 40 * b.k, 0), way(0, 55), 9, 11, PALE, .6, 'white', 6)
    tube(b.g, [(0, 0, 0), (1, 14 * b.k, 1), (0, 28 * b.k, 2), (0, 37 * b.k, 1)], 3.4, 2.4, rings(PALE, CLOT, 4))
    tuft(b.g, (0, 38 * b.k, 2), 30, 24, 24, dyed('#2c4a3c'), 2., 3, 1, 0, turn, .7)
    if b.full:
        for s in (-1, 1):
            tube(b.g, [(0, 26, 2), (s * 6, 30, 0), (s * 9, 39, -3)], 1.9, 1.3, pale)
            hand(b.g, (s * 9, 39, -3), (s * .3, 1, -.1), 4, 16, 10, mat=PALE, L=1.8)


@plant('red_shrub', looks=2)
def red_shrub(b):
    """Turned inside out: the vessels are on the outside and every end of them drips."""
    turn = b.spin()
    lump(b.g, (0, 6 * b.k, 0), 6 * b.k, wet(CLOT, MEAT, VESSEL, .14), b.d, .9, 3)
    for j in range(8 if b.full else 5):
        a, up = turn + 137 * j, 15 + (j * 29) % 60
        p = V(0, 6 * b.k, 0) + way(a, up) * 5
        q, to = tube(b.g, [p, p + way(a, up + 15) * 6 * b.k, p + way(a + 25, up - 5) * 11 * b.k], 2., 1.3, wet(VESSEL, None, CLOT, .12, .1))
        rod(b.g.child('o', q, aim(to)), 1.4, 2., lambda f: (f.fill(CLOT), f.fill(DARK, f.edge > 0) if f.name == 'up' else None))
        rod(b.g.child('d', q + to * .8, (180, 0, 0)), b.r(2, 4), .8, flat(CLOT, .12))


# ================================================================ flowers
def neck(b, h, lean=2.5, w=2., paint=None):
    """A stem. Returns where it ends."""
    a = b.spin()
    pts = arc((0, 0, 0), way(a, 0) * lean + V(0, h * b.k, 0), 4, way(a + 90, 0) * b.r(1, 2.4))
    return tube(b.g, pts, w * 1.15, w * .85, paint or wet(SINEW, None, CLOT, .1, -.06))


@plant('poppy')
def poppy(b):
    """A windpipe with lips."""
    red = dyed('#b3201c')
    p, to = neck(b, 19, 2, 2.6, rings(NERVE, CLOT, 3))
    m = mouth(b.g, p + V(0, 2.5, 0), way(0, 38), 5.2 * b.k, 8, wet(red, None, CLOT, .07, .1), 1, 3, 3.4)
    rod(m.child('b', (0, 0, 2), (90, 0, 0)), 3, 7 * b.k, wet(red, None, CLOT, .1))
    if b.full:
        for j in range(4):
            q = m.child('p', (0, 0, 0), (0, 0, 45 + 90 * j)).child('p', (0, 5.5, 0), (32, 0, 0))
            q.box(-4, 0, -.5, 8, 6, 1, wet(red, None, CLOT, .1, .02))
        tongue(m, (0, -2, 0), (0, -.5, -1), 9, 3.4, -20, n=3)


@plant('dandelion')
def dandelion(b):
    """It lost its petals. It has teeth instead, and they come out when you blow."""
    p, _ = neck(b, 17, 1.5, 1.7)
    c, r = p + V(0, 3, 0), 3.6 * b.k
    lump(b.g, c, r, wet(GUT, None, CLOT, .1), b.d, 1, 2)
    n = 26 if b.full else 14
    for j in range(n):
        y = 1 - 2 * (j + .5) / n
        a = j * 2.39996
        w = V(np.cos(a) * np.sqrt(1 - y * y), y, np.sin(a) * np.sqrt(1 - y * y))
        tooth(b.g, c + w * r * .8, w, 5.2 * b.k, 1.7, mat=PUS if j % 5 == 0 else TOOTH)


@plant('golden_dandelion')
def golden_dandelion(b):
    """Somebody paid a lot for these teeth."""
    gold = dyed('#e0a020', light=1.5)
    p, _ = neck(b, 15, 1, 2.4, bony(0, 1, .3))
    skull(b.g, p + V(0, 3.5, 0), way(0, 15), 9 * b.k, 38, gold)
    for j in range(10 if b.full else 5):
        a = 36 * j
        tooth(b.g, p + V(0, 6, 1) + way(a, 20) * 3.4 * b.k, way(a, 40), 5, 1.6, mat=gold)


@plant('blue_orchid')
def blue_orchid(b):
    """Small blue faces. They were held under water, and they still try to breathe in."""
    blue = dyed('#5fa3c4')
    pts = arc((0, 0, 0), (5, 26 * b.k, 3), 5, (-5, 0, 1))
    tube(b.g, pts, 2., 1.2, wet(NERVE, None, CLOT, .12))
    for j, (i, a, s) in enumerate(((5, 0, 7), (4, 130, 6.4), (3, 235, 6), (2, 330, 5))[:4 if b.full else 2]):
        q = pts[i] + way(a, 10) * 3.4
        tube(b.g, [pts[i], q], 1., .9, wet(NERVE, None, None, 0))
        face(b.g, q + way(a, 0) * 1.2, way(a, 8), s, s * 1.3, blue, .9, 'closed' if j % 2 else 'holes', 2.6, turn=b.r(-16, 16))
        for w in (-1, 1):
            sheet(b.g, q + V(0, 1, 0), (0, -a, -w * 74), 5, 8, rag(blue, .12))


@plant('allium')
def allium(b):
    """A bunch of eyes. There is always one that looks at you."""
    p, _ = neck(b, 21, 1.5, 1.6, wet(NERVE, None, CLOT, .1))
    c, r = p + V(0, 4.5, 0), 5.2 * b.k
    lump(b.g, c, r * .8, wet(dyed('#8a4fa8'), None, CLOT, .12), b.d, 1, 2)
    n = 17 if b.full else 9
    for j in range(n):
        y = 1 - 2 * (j + .5) / n
        a = j * 2.39996
        w = V(np.cos(a) * np.sqrt(1 - y * y), y, np.sin(a) * np.sqrt(1 - y * y))
        eye(b.g, c + w * r, w, b.r(1.7, 2.6) * b.k, '#9a4fd0' if j % 4 else '#c42a2a', .8, lids=j % 6 == 1)


@plant('azure_bluet')
def azure_bluet(b):
    """The hands of the unborn, waving."""
    turn = b.spin()
    pink = skin(PALE, .6, .05, .06)
    for j in range(5 if b.full else 3):
        a = turn + 137 * j
        foot = way(a, 0) * (2.5 + 1.3 * j)
        top = foot * 1.3 + V(0, (11, 15, 8, 12, 9)[j] * b.k, 0)
        tube(b.g, arc(foot, top, 2, way(a, 0) * 1.2), 1.9, 1.5, pink)
        hand(b.g, top, way(a, 72), 4.2, 24, 8, mat=PALE, L=.95, roll=b.spin())


@plant('red_tulip')
def red_tulip(b):
    """A heart in a hand of ribs. It misses a beat when you come near."""
    p, _ = neck(b, 14, 1.5, 2.4, wet(VESSEL, None, CLOT, .12))
    lump(b.g, p + V(0, 6, 0), 5 * b.k, wet(dyed('#a8181c'), SINEW, VESSEL, .12, .05), b.d, 1.25, 3)
    for j in range(3):
        a = 120 * j
        tube(b.g, [p + V(0, 10 * b.k, 0), p + V(0, 13 * b.k, 0) + way(a, 0) * 1.5, p + V(0, 16 * b.k, 0) + way(a, 0) * 4], 2.2, 1.7, wet(CLOT, None, VESSEL, .1, .1))
    for j in range(6 if b.full else 4):
        a = 360 * j / (6 if b.full else 4) + 20
        o = p + V(0, 5.5 * b.k, 0)
        tube(b.g, [p, o + way(a, -28) * 6.6 * b.k, o + way(a, 8) * 7.4 * b.k, o + way(a, 42) * 7 * b.k, o + way(a, 66) * 7.6 * b.k], 1.7, 1., lambda i, n: bony(i / n, (i + 1) / n, .3))


@plant('orange_tulip')
def orange_tulip(b):
    """A gall bladder, about to burst."""
    p, _ = neck(b, 13, 1.5, 2.2)
    lump(b.g, p + V(0, 6.5 * b.k, 0), 5.6 * b.k, wet(dyed('#d0701c'), PUS, CLOT, .1, .08), b.d, 1.4, 3)
    m = mouth(b.g, p + V(0, 14.5 * b.k, 0), way(20, 74), 2.6, 6, wet(dyed('#a8481c'), None, CLOT, .1), 0, 2, 1.8)
    for j in range(4 if b.full else 2):
        a = 90 * j + 20
        L = b.r(6, 11)
        rod(b.g.child('d', p + V(0, 13.5 * b.k, 0) + way(a, 0) * 4.4 * b.k, (180, 0, 0)), L, 1.4, wet(PUS, None, None, 0, .05))
        lump(b.g, p + V(0, 13.2 * b.k - L, 0) + way(a, 0) * 4.4 * b.k, 1.2, wet(PUS, None, None, 0, .12), b.d, n=1)


@plant('white_tulip')
def white_tulip(b):
    """The skull of a bird sits in it as if in an egg."""
    p, _ = neck(b, 14, 1.5, 2., bony(0, .8, .35))
    for j in range(6 if b.full else 4):
        a = 360 * j / (6 if b.full else 4)
        q = b.g.child('p', p, (0, -a, 0)).child('p', (0, 0, -2.4), (-16, 0, 0))
        rod(q, (3.4 if min(a, 360 - a) < 65 else b.r(8, 11)) * b.k, 4.6, lambda f: (bony(.4, 1, .1, TOOTH)(f), f.fill(STAIN, np.abs(f.noise(f.P, 2, 2)) < .07)), 1)
    skull(b.g, p + V(0, 8 * b.k, 0), way(10, 10), 6.6 * b.k, 22, RIB, 1.1)


@plant('pink_tulip')
def pink_tulip(b):
    """Something sleeps in there with its thumb in its mouth."""
    pink = dyed('#d88aa0')
    p, _ = neck(b, 12, 1.5, 2.2, wet(GUT, None, VESSEL, .12))
    for j in range(5):
        a = 72 * j + 180
        if 60 < (a % 360) < 300 or b.t == 2:
            q = b.g.child('p', p, (0, -a, 0)).child('p', (0, 0, -3.4), (-10, 0, 0))
            rod(q, (15 if b.t == 2 else 11) * b.k, 6.4, wet(pink, None, VESSEL, .1), 1)
    c = p + V(0, 7, 0)
    lump(b.g, c + V(0, 4, -.6), 3.8 * b.k, skin(pink, .6, .1, .08), b.d, 1, 2)  # its head
    tube(b.g, arc(c + V(0, 4, 2), c + V(0, -4, -2), 4, (0, 1, 4)), 3.6, 2.6, skin(pink, .6, .1))
    eye(b.g, c + V(1.6, 4.2, -3.6), way(25, 5), 1.2, '#1a0a10', .12)
    for s in (-1, 1):
        tube(b.g, [c + V(s * 2, 1, 0), c + V(s * 3, -1, -3), c + V(s * .8, 1.5, -4.4)], 1.3, .9, skin(pink, .6, .1, .05))
        tube(b.g, [c + V(s * 1.6, -4, 0), c + V(s * 2.6, -1.8, -4), c + V(s * 1.4, -4.6, -4.6)], 1.7, 1.1, skin(pink, .6, .1))


@plant('oxeye_daisy')
def oxeye_daisy(b):
    """The eye had a name for years. Now it has a lid as well."""
    p, _ = neck(b, 20, 2.5, 1.8, wet(NERVE, None, CLOT, .1))
    w = way(0, 28)
    c = p + V(0, 3, 0)
    eye(b.g, c, w, 4.4 * b.k, '#d8a81c', 1, lids=False)
    f = b.g.child('f', c, look(w))
    n = 11 if b.full else 7
    for j in range(n):  # fingernails, pulled out and set around it
        a = 360 * j / n
        q = f.child('p', (0, 0, 1.6), (0, 0, a)).child('p', (0, 4 * b.k, 0), (-14 + b.r(-9, 9), 0, 0))
        rod(q, 6.4 * b.k, 2.9, lambda x: (bony(.15, 1, .28, TOOTH)(x), x.fill(PALE, x.j > x.h - 2, .2)), 1)


@plant('cornflower')
def cornflower(b):
    """A hand with every finger broken, blue from the cold."""
    blue = dyed('#4660b8')
    p, _ = neck(b, 15, 2, 2.6, skin(blue, .5, .08))
    lump(b.g, p + V(0, 1.6, 0), 3.2 * b.k, skin(blue, .4, .1), b.d, .8, 2)
    for j in range(7 if b.full else 5):
        a = 360 * j / (7 if b.full else 5)
        q = b.g.child('f', p + V(0, 2, 0) + way(a, 0) * 2.4, aim(way(a, 42)))
        parts = joints(q, [(5 * b.k, 2), (4.4 * b.k, 1.8), (3.2 * b.k, 1.6)], (0, 34 if j % 2 else -58, -62 if j % 2 else 40), skin(blue, .45, .08), side=b.r(-22, 22))
        rod(parts[-1].child('n', (0, 1.6, -.8)), 1.8, 1.3, flat(DARK, .15), .5)
        rod(parts[1].child('b', (0, 0, 0), (-28, 0, 0)), 2.4, .7, bony(.3, 1, .1))


@plant('lily_of_the_valley')
def lily_of_the_valley(b):
    """Milk teeth on a thread, one from every child in the village."""
    pts = arc((0, 0, 0), (7, 21 * b.k, 0), 5, (-6, 5, 0))
    tube(b.g, pts, 1.7, .9, wet(NERVE, None, CLOT, .12))
    for j in range(6 if b.full else 4):
        i = 5 - j * .62
        q = pts[int(i)] + (pts[min(int(i) + 1, 5)] - pts[int(i)]) * (i % 1)
        s = V(0, 0, 1.6 if j % 2 else -1.6)
        L = b.r(2, 3.6)
        rod(b.g.child('h', q + s, (180, 0, 0)), L, .5, wet(CLOT, None, None, 0))
        tooth(b.g, q + s + V(0, -L - 2, 0), (b.r(-.2, .2), -1, b.r(-.2, .2)), 5, 3, 2)
    for s in (-1, 1):
        sheet(b.g, (s * 1.5, 0, 0), (0, 30 * s, -s * 20), 7, int(16 * b.k), rag(SKIN, .12))


@plant('wither_rose')
def wither_rose(b):
    """A face that was burnt, petal by petal. The last thing it did was scream."""
    ash = dyed('#2c2a2a', (6, 3, 5))
    p, _ = neck(b, 16, 1.5, 2.2, wet(ash, None, CLOT, .08))
    c = p + V(0, 4, 0)
    face(b.g, c + V(0, 1.5, -2), way(0, 12), 8 * b.k, 10 * b.k, ash, 1, 'holes', 4)
    for ring, n, r, up in ((0, 6, 4.6, 62), (1, 7, 6.6, 34))[:2 if b.full else 1]:
        for j in range(n):
            a = 360 * (j + .5 * ring) / n
            if 50 < a < 310:
                q = b.g.child('p', c + way(a, 0) * r * b.k * .7 + V(0, -3 + ring, 0), (0, -a, 0)).child('p', (0, 0, 0), (-(90 - up), 0, 0))
                rod(q, (8 + 2 * ring) * b.k, 5.6, lambda f: (f.fill(ash, bias=-.05), f.fill(CLOT, (np.abs(f.noise(f.P, 2.2, 3)) < .1), .1), f.fill(ash, f.edge == 0, .22)), 1)
    for j in range(3):
        tooth(b.g, V(0, 4 + 4 * j, 0), way(120 * j + 40, 25), 4, 1.2, mat=ash)


@plant('torchflower')
def torchflower(b):
    """The torch is a brain. It still thinks of fire."""
    warm = dyed('#c8683a')
    pts = arc((0, 0, 0), (1, 19 * b.k, 0), 6, (1.5, 0, 2))
    end = spine(b.g, pts, 2.6, 3.2, 1, 1., .8)
    c = end + V(0, 4.4 * b.k, 0)

    def folds(f):
        f.fill(warm, bias=.1)
        f.fill(CLOT, np.abs(np.sin(f.P[..., 0] * 1.4 + 5 * f.noise(f.P, 3, 2)) * np.sin(f.P[..., 1] * 1.6 + 5 * f.noise(f.P, 3, 5))) < .16, -.02)
    for s in (-1, 1):
        for y, z, r in ((1.2, -2.6, 3), (2.6, .6, 3.2), (.4, 3.6, 3), (-1.4, -.4, 3.2)):
            lump(b.g, c + V(s * 2.6, y, z) * b.k, r * b.k, folds, b.d, 1, 1)
    lump(b.g, c + V(0, -3.4 * b.k, 4 * b.k), 2.2 * b.k, folds, b.d, .8, 1)
    if b.full:
        for s in (-1, 1):
            q = c + V(s * 3.4, -2.4, -4.6)
            tube(b.g, arc(c + V(s * 2, -3, -2), q, 2, (0, -2, 0)), .9, .8, wet(NERVE, None, CLOT, .1))
            eye(b.g, q + V(0, 0, -1.2), (s * .2, -.1, -1), 1.9, '#d08a2a', 1, lids=False)


@plant('open_eyeblossom')
def open_eyeblossom(b):
    """It was called that because of what was in it. It has opened further than it should."""
    p, _ = neck(b, 17, 2.5, 2., wet(NERVE, None, CLOT, .12))
    w = way(0, 34)
    c = p + V(0, 3.4, 0)
    eye(b.g, c, w, 4 * b.k, '#e07818', 1, lids=False, slit=True)
    f = b.g.child('f', c, look(w))
    for j in range(4):
        q = f.child('p', (0, 0, 2.4), (0, 0, 45 + 90 * j)).child('p', (0, 3 * b.k, 0), (24, 0, 0))
        q.box(-4, 0, -.5, 8, int(7 * b.k), 1, lambda x: (skin(PALE, .3, .12)(x), x.fill(CLOT, x.edge == 0)))
        for i in (-1, 0, 1):
            rod(q.child('h', (i * 2.4, 7 * b.k, 0), (18, 0, -i * 16)), 4.4, .5, flat(HAIR))


@plant('closed_eyeblossom')
def closed_eyeblossom(b):
    """Somebody has sewn it shut. It moves under the thread."""
    p, _ = neck(b, 16, 3.5, 2., wet(NERVE, None, CLOT, .12))
    w = way(0, 5)
    c = p + V(0, 2.4, 0)
    lump(b.g, c, 4.3 * b.k, skin(PALE, .25, .12), b.d, 1, 3)
    f = b.g.child('f', c, look(w))
    rod(f.child('s', (-4 * b.k, 0, -4.4 * b.k), (0, 0, -90)), 8 * b.k, 1., flat(CLOT, -.1))
    for i in range(5):
        x = (i - 2) * 1.7 * b.k
        rod(f.child('t', (x, -1.8, -4.8 * b.k), (0, 0, b.r(-24, 24))), 3.8, .6, flat(DARK, .1))
    if b.full:
        rod(f.child('d', (3 * b.k, 0, -4.7 * b.k), (180, 0, 0)), 6, .9, flat(CLOT, .15))


@plant('sunflower', tall=True, looks=2)
def sunflower(b):
    """It always turned to the sun. Now it turns to whoever is there, and it has something to say."""
    gold = dyed('#d8a020')
    h = 45 * b.k
    pts = arc((0, 0, 4), (0, h, 3), 7, (2.5, 0, 1.5))
    tube(b.g, pts, 4.4, 3., wet(SINEW, MEAT, VESSEL, .1, -.05))
    w = V(0, .12, -1)
    c = V(0, h + 2, -.5)
    face(b.g, c, w, 15 * b.k, 17 * b.k, SKIN, .95, 'holes', 6)
    f = b.g.child('f', c, look(w))
    n = 17 if b.full else 11
    for j in range(n):
        a = 360 * j / n
        q = f.child('p', (0, 0, 2.4), (0, 0, a))
        finger(q, (0, 8.2 * b.k, 0), (0, 1, -.1), (9.5 + (j % 3)) * b.k, 2.7, -9 + (j % 2) * 7, gold)
    for y, a in ((16, 80), (26, -75)):  # leaves: ears
        ear(b.g, (np.sign(a) * 6, y * b.k, 2), way(a * .4, 10), 10 * b.k, roll=-a * .7)
        tube(b.g, [(0, y * b.k - 3, 4), (np.sign(a) * 5, y * b.k - 2, 3)], 1.6, 1.3, SKINS)


@plant('lilac', tall=True, looks=2)
def lilac(b):
    """Bunches of blisters. In the larger ones you can see what they are for."""
    mauve = dyed('#a878b0')
    turn = b.spin()
    trunk = arc((0, 0, 0), (0, 36 * b.k, 0), 5, (2, 0, 1))
    tube(b.g, trunk, 3.4, 2., wet(STAIN, SINEW, CLOT, .1))
    for j, (i, up) in enumerate(((5, 70), (4, 30), (4, 25), (3, 20), (2, 15))[:5 if b.full else 3]):
        a = turn + 137 * j
        p = trunk[i]
        q = p + way(a, up) * (8 if j else 5) * b.k
        tube(b.g, [p, q], 1.6, 1.2, wet(STAIN, None, CLOT, .1))
        for m in range(9 if j < 2 else 7):
            o = q + way(a + 137 * m, 0) * (3.8 - .32 * m) + V(0, 1.5 * m - 2, 0) * (.9 if j else 1.1)
            big = m % 4 == 0
            paint = wet(mauve, None, VESSEL, .1, .12) if not big else (lambda f: (wet(GUT, None, VESSEL, .1, .2)(f), f.fill(CLOT, np.hypot(f.i - f.w / 2 + .5, (f.j - f.h / 2 + .5) * .7) < f.w * .24, -.15)))
            lump(b.g, o, 2.7 if big else b.r(1.6, 2.2), paint, b.d, 1, 1)


@plant('rose_bush', tall=True, looks=2)
def rose_bush(b):
    """Every rose has its tongue. The thorns are what it bit off."""
    turn = b.spin()
    red = dyed('#b01820')
    for j in range(4 if b.full else 3):
        a = turn + 90 * j
        h = (45, 34, 26, 38)[j] * b.k
        pts = arc(way(a, 0) * 2, way(a, 0) * (7 + j) + V(0, h, 0), 5, way(a + 90, 0) * 3)
        tube(b.g, pts, 2.6, 1.6, bony(0, .7, .4, STAIN))
        for i, p in enumerate(pts[1:-1]):
            tooth(b.g, p, way(a + 100 * i, 20), 4.2, 1.3)
        w = way(a, 40)
        m = mouth(b.g, pts[-1] + V(0, 1.6, 0), w, 4.2 * b.k, 7, wet(red, None, CLOT, .08, .08), 2, 2.4, 3)
        lump(m, (0, 0, 3), 3.4 * b.k, wet(red, None, CLOT, .1), b.d, 1, 1)
        q = tongue(m, (0, -1.4, 0), (0, -.25, -1), 13 * b.k, 3.2, -19, dyed('#c03848'), n=4)
        tooth(q, (0, 2.4, .6), (0, .5, 1), 2.6, 1)


@plant('peony', tall=True, looks=2)
def peony(b):
    """Bowels, neatly folded into a flower."""
    turn = b.spin()
    pink = dyed('#d8a0b4')
    for j in range(3 if b.full else 2):
        a = turn + 120 * j
        h = (39, 28, 21)[j] * b.k
        pts = arc(way(a, 0) * 2, way(a, 0) * (6 if j else 1) + V(0, h, 0), 4, way(a + 90, 0) * 3)
        tube(b.g, pts, 2.6, 1.8, wet(SINEW, None, CLOT, .1))
        c, r = pts[-1] + V(0, 3.5, 0), (7.4, 6, 5)[j] * b.k
        lump(b.g, c, r * .62, wet(MEAT), b.d, 1, 1)
        run = []
        for m in range(17):
            y = 1 - 2 * m / 16
            e = m * 1.25
            run.append(c + V(np.cos(e) * np.sqrt(max(0, 1 - y * y) + .08), y * .75, np.sin(e) * np.sqrt(max(0, 1 - y * y) + .08)) * r)
        tube(b.g, run, 3.2, 3.2, wet(pink, None, VESSEL, .09, .05))
        if j == 0 and b.full:
            tube(b.g, arc(run[-1], run[-1] + V(3, -14, 2), 4, (4, 0, 0)), 2.8, 2.2, wet(pink, None, VESSEL, .1))


@plant('pitcher_plant', tall=True, looks=2)
def pitcher_plant(b):
    """A stomach that stands upright and waits with its mouth open. Whoever was in it last did not quite make it out."""
    teal = dyed('#5a8f96')
    k = b.k
    body = [(0, 0, 0), (0, 6, 0), (1, 14, 0), (1, 23, 0), (0, 32, 0), (0, 38, 0)]
    for (a, c, w) in zip(body, body[1:], (4, 9, 14, 15, 12)):
        tube(b.g, [V(*a) * k, V(*c) * k], w * k, w * k, wet(teal if w > 10 else GUT, None, CLOT, .1, -.02))
    mouth(b.g, (0, 39 * k, 0), (0, 1, -.22), 7.6 * k, 10, wet(CLOT, GUT, VESSEL, .08, .1), 1, 3, 4, L=6 * k)
    if b.full:
        hand(b.g, (2, 38, -4), way(20, 55), 5, 18, 44, mat=PALE, wrist=5, L=1.6, roll=180)
        for s in (-1, 1):
            tube(b.g, arc((s * 5, 8, 0), (s * 12, 25, 2), 4, (s * 5, -2, 0)), 2.8, 1.8, wet(VESSEL, None, CLOT, .12))


@plant('pink_petals', kind='facing', by='flower_amount', steps=[0, 1, 2, 3], looks=1)
def pink_petals(b):
    """Fingernails. They have been pulled out, and they have taken root."""
    pink = dyed('#e8a8b8')
    for j in range(b.s + 1):
        x, z = ((-8, -8), (8, -8), (8, 8), (-8, 8))[j]
        for c in range(2 if b.full else 1):
            o = V(x + b.r(-4, 4), 0, z + b.r(-4, 4))
            rod(b.g.child('m', o - V(0, .4, 0)), 1.6, 4.6, wet(CLOT, None, VESSEL, .1))
            for m in range(5):
                a = 72 * m + b.r(-12, 12)
                q = b.g.child('n', o + way(a, 0) * 2 + V(0, .8, 0), (0, -a, 0)).child('n', (0, 0, 0), (-b.r(18, 48), 0, 0))
                rod(q, b.r(4, 5.6), 3., lambda f: (f.fill(pink, bias=.08), f.fill(CLOT, f.j < 1), f.fill(TOOTH, f.j > f.h - 2, .2)), .7)


@plant('wildflowers', kind='facing', by='flower_amount', steps=[0, 1, 2, 3], looks=1)
def wildflowers(b):
    """Something is teething down there."""
    for j in range(b.s + 1):
        x, z = ((-8, -8), (8, -8), (8, 8), (-8, 8))[j]
        p = b.g.child('q', (x, 0, z), (0, b.r(-40, 40), 0))
        for m in range(6 if b.full else 4):  # half a jaw
            a = -75 + 150 * m / (5 if b.full else 3)
            o = way(a, 0) * 5 - V(0, 0, -2.5)
            rod(p.child('g', o - V(0, .5, 0), (0, -a, 0)), 2.6, 3.8, wet(CLOT, GUT, VESSEL, .1, .08), 3)
            tooth(p, o + V(0, 1.5, 0), V(b.r(-.12, .12), 1, b.r(-.12, .12)), b.r(3, 5.4), 2.6, mat=PUS if m == 2 else TOOTH)


@plant('cactus_flower')
def cactus_flower(b):
    """A navel. The cord is still wet."""
    pink = dyed('#d85a80')
    lump(b.g, (0, 1.5, 0), 6 * b.k, wet(pink, None, VESSEL, .1), b.d, .5, 2)
    mouth(b.g, (0, 4 * b.k, 0), (0, 1, 0.001), 4 * b.k, 8, wet(pink, None, CLOT, .1, .05), 0, 2, 3)
    pts = arc((0, 3 * b.k, 0), (9, 8 * b.k, 5), 6, (-5, 8, 1))
    tube(b.g, pts, 2.6, 2., lambda i, n: wet(PALE if i % 2 else GUT, None, VESSEL, .16))
    tube(b.g, [pts[-1], pts[-1] + V(1, -4, .5)], 2, 1, wet(CLOT, None, None, 0))


@plant('spore_blossom', kind='ground', looks=1)
def spore_blossom(b):
    """A chest that has been opened from inside. The lungs hang out and still fill."""
    pink = dyed('#c878a0')
    top = 32
    rod(b.g.child('m', (0, top, 0), (180, 0, 0)), 3, 17, wet(MEAT, SINEW, VESSEL, .1))
    for j in range(8 if b.full else 6):
        a = 360 * j / (8 if b.full else 6)
        tube(b.g, [V(0, top - 1.5, 0) + way(a, 0) * 5, V(0, top - 3, 0) + way(a, 0) * 13 * b.k, V(0, top - 9 * b.k, 0) + way(a, 0) * 18 * b.k, V(0, top - 17 * b.k, 0) + way(a, 0) * 19 * b.k], 2.3, 1.2, lambda i, n: bony(i / n, (i + 1) / n, .25))
    for s in (-1, 1):
        lump(b.g, (s * 4.4, top - 10 * b.k, 0), 4.6 * b.k, wet(pink, None, VESSEL, .13, .02), b.d, 1.9, 2)
    tube(b.g, [(0, top - 2, 0), (0, top - 9, 0)], 3, 3, rings(NERVE, CLOT, 3))
    tube(b.g, arc((0, top - 10, 0), (1, top - 27 * b.k, 1), 4, (2, 0, 0)), 1.6, .8, wet(CLOT, None, VESSEL, .1))


# ================================================================ crops. They stand on farmland, which is one unit and a half lower than other ground
LOW = -2


@plant('wheat', by='age', steps=[0, 0, 1, 1, 2, 2, 3, 3], looks=2)
def wheat(b):
    """Every ear is a jaw. It grew more teeth than any mouth needs."""
    h = (9, 16, 22, 27)[b.s] * b.k
    for j in range(5 if b.full else 4):
        x, z = ((-8, -7), (7, -9), (-7, 8), (9, 7), (0, 0))[j]
        p0 = V(x + b.r(-2, 2), LOW, z + b.r(-2, 2))
        p1 = p0 + V(b.r(-2, 2), h, b.r(-2, 2))
        tube(b.g, [p0, (p0 + p1) / 2 + b.d.uniform(-1, 1, 3), p1], 1.5, 1.1, lambda i, n: bony(i / n, (i + 1) / n, .25))
        rows = (0, 1, 3, 4)[b.s]
        turn = b.spin()
        for i in range(rows):
            for s in (-1, 1):
                tooth(b.g, p1 + V(0, 2.4 * i - 2, 0), way(turn, 0) * s + V(0, .85, 0), 3.4, 1.7, mat=PUS if (i + j) % 3 == 0 else TOOTH)
        if rows:
            tooth(b.g, p1 + V(0, 2.4 * rows - 2, 0), (0, 1, 0), 4, 1.5)


@plant('carrots', by='age', steps=[0, 0, 1, 1, 2, 2, 2, 3], looks=2)
def carrots(b):
    """Pull, and it pulls back."""
    orange = dyed('#c8703a')
    for j in range((2, 3, 4, 5)[b.s]):
        x, z = ((-7, -6), (7, 5), (-6, 8), (8, -8), (0, 0))[j]
        up = (3, 6, 10, 15)[b.s] * b.k + b.r(0, 2)
        o = V(x, LOW, z)
        a = b.spin()
        finger(b.g, o - V(0, 2, 0), way(a, 80), up + 3, 3.6 if b.s > 1 else 2.8, 20 if b.s < 3 else 28, orange, fine=b.s > 1)
        tuft(b.g, o + V(0, -.5, 0), 10, int(8 + 2 * b.s), 5, HAIR, 1.4, 2, j, 0, a)


@plant('potatoes', by='age', steps=[0, 0, 1, 1, 2, 2, 2, 3], looks=2)
def potatoes(b):
    """Everybody knows that they have eyes. These ones use them."""
    earth = dyed('#b08a58')
    for j in range((1, 2, 3, 4)[b.s]):
        x, z = ((-6, -6), (7, 4), (-5, 8), (7, -8))[j]
        r = (2.2, 2.8, 3.6, 4.4)[b.s] * b.k
        c = V(x, LOW + r * .5, z)
        lump(b.g, c, r, skin(earth, .5, .06), b.d, .85, 2)
        for i in range(3 if b.full else 2):
            w = way(b.spin(), b.r(20, 70))
            eye(b.g, c + w * r * .9, w, b.r(1.2, 1.9), '#6a8a3a' if i else '#a8641c', .7, lid=skin(earth, .4, .1, -.1), lids=i == 0)
        pts = arc(c, c + V(b.r(-2, 2), (4, 8, 12, 17)[b.s] * b.k, b.r(-2, 2)), 3, b.d.uniform(-1.5, 1.5, 3))
        tube(b.g, pts, 1.4, .8, wet(NERVE, None, CLOT, .12))
        for s in (-1, 1):
            tube(b.g, [pts[2], pts[2] + V(s * 3, 2, b.r(-2, 2))], .9, .6, wet(NERVE, None, CLOT, .12))


@plant('beetroots', by='age', steps=[0, 1, 2, 3], looks=2)
def beetroots(b):
    """Small hearts, planted in rows. The field has a pulse."""
    red = dyed('#8a1c30')
    for j in range((2, 3, 4, 4)[b.s]):
        x, z = ((-7, -7), (7, 6), (-6, 7), (7, -7))[j]
        r = (1.6, 2.4, 3.4, 4.6)[b.s] * b.k
        c = V(x, LOW + r * .55, z)
        lump(b.g, c, r, wet(red, None, VESSEL, .13, .05), b.d, 1.1, 2)
        for i in range(3):
            a = 120 * i + 40 * j
            top = c + way(a, 0) * (1.5 + b.s) + V(0, (5, 9, 13, 17)[b.s] * b.k + b.r(-2, 2), 0)
            tube(b.g, arc(c, top, 2, way(a, 0) * -1), 1.7, 1.1, wet(CLOT if i else dyed('#4a4a8a'), None, VESSEL, .12, .06))
            rod(b.g.child('c', top, aim((top - c) + V(0, 6, 0))), .8, 1.7, lambda f: (f.fill(red), f.fill(DARK, f.edge > 0)))


@plant('nether_wart', by='age', steps=[0, 1, 1, 2], looks=2)
def nether_wart(b):
    """Warts. In each of them something small turns around."""
    red = dyed('#8a1a1a')
    for j in range((4, 6, 9)[b.s]):
        a = 137 * j
        r = (1.6, 2.4, 3)[b.s] * b.r(.7, 1.15) * b.k
        o = way(a, 0) * (3 + 1.1 * j)
        h = (3, 7, 13)[b.s] * b.k * b.r(.6, 1)
        tube(b.g, [o, o + V(0, h, 0)], r * .9, r * 1.1, wet(GUT, None, CLOT, .12, -.05))
        c = o + V(0, h, 0)
        lump(b.g, c, r, wet(red, None, VESSEL, .1, .05), b.d, .9, 1)
        if j % 2 == 0:
            mouth(b.g, c + V(0, r * .7, 0), way(a, 62), r * .62, 5, wet(red, None, None, 0, .1), 0, 1, 1.4)
            p = c + V(0, r * .7, 0)
            tube(b.g, [p, p + way(a, 62) * 2.4, p + way(a + 60, 40) * 4.4], 1.3, .9, wet(PALE, None, STAIN, .1, .1))


@plant('melon_stem', 'pumpkin_stem', by='age', steps=[0, 0, 0, 1, 1, 1, 2, 2], looks=2)
def melon_stem(b):
    """A cord. At its other end something is being fed."""
    paint = lambda i, n: wet(PALE if i % 2 else GUT, None, VESSEL, .18)
    h = (6, 13, 22)[b.s] * b.k
    turn, pts = b.spin(), []
    for i in range(9):
        a = turn + 62 * i
        pts.append(way(a, 0) * (2.6 + .2 * i) + V(0, LOW + h * i / 8, 0))
    p, to = tube(b.g, pts, 2.7, 2., paint)
    lump(b.g, p + to, 1.7, wet(CLOT, None, VESSEL, .1), b.d, 1, 1)
    if b.s == 2:
        tube(b.g, arc(p, p + way(turn + 200, -30) * 9, 3, (0, 4, 0)), 1.7, 1.1, paint)


@plant('attached_melon_stem', 'attached_pumpkin_stem', kind='facing', looks=1)
def attached_stem(b):
    """The cord has found the belly."""
    paint = lambda i, n: wet(PALE if i % 2 else GUT, None, VESSEL, .18)
    pts = [V(0, LOW, 2), V(3, 4, 4), V(1, 9, 1), V(-4, 11, -2), V(-3, 13, -7), V(1, 14, -12), V(0, 14, -17)]
    tube(b.g, pts, 3., 3.4, paint)
    for s in (-1, 1):
        tube(b.g, arc((s * 1, 13, -8), (s * 6, 8 + s * 4, -16.5), 3, (0, 3, 0)), 1.4, .9, wet(VESSEL, None, CLOT, .1, .1))


@plant('sweet_berry_bush', by='age', steps=[0, 1, 2, 3], looks=2)
def sweet_berry_bush(b):
    """Ticks. They sit on the thorns and wait until they are full."""
    turn = b.spin()
    R = (6, 12, 15, 16)[b.s] * b.k
    n = (3, 6, 7, 8)[b.s]
    for j in range(n):
        a = turn + 137.5 * j
        up = 30 + (j * 23) % 50
        pts = arc((0, 0, 0), way(a, up) * R, 3, V(0, 3, 0))
        tube(b.g, pts, 2., 1.2, wet(STAIN, SINEW, CLOT, .1))
        for i in (1, 2, 3):
            tooth(b.g, pts[i], way(a + 90 * i, 30), 3.4, 1, mat=RIB)
        if b.s > 1 and j < (4 if b.s == 2 else 7):
            c = pts[-1] + V(0, -1.4, 0)
            r = (1.7, 2.7)[b.s - 2]
            lump(b.g, c, r, wet(dyed('#a01020'), None, DARK, .06, .12), b.d, 1.15, 1)
            rod(b.g.child('h', c + V(0, r, 0)), 1.2, r * .9, flat(DARK, .15))
            for s in (-1, 1):
                for q in (-1, 0, 1):
                    tube(b.g, [c + V(s * r * .7, r * .5, q), c + V(s * (r + 1.8), r * 1.3, q * 1.7)], .6, .5, flat(DARK, .2))


@plant('torchflower_crop', by='age', steps=[0, 1], looks=2)
def torchflower_crop(b):
    """A thought begins."""
    warm = dyed('#c8683a')
    end = spine(b.g, arc((0, LOW, 0), (1, (6, 13)[b.s] * b.k, 0), 3 + b.s * 2, (1, 0, 1)), 2., 2.6, 1, .8, .7)
    for s in (-1, 1):
        lump(b.g, end + V(s * 1.2, 1.4, 0), (1.5, 2.5)[b.s] * b.k, wet(warm, None, CLOT, .16, .05), b.d, 1, 2)


@plant('pitcher_crop', by='age', steps=[0, 1, 2, 3, 4], tall=True, looks=1)
def pitcher_crop(b):
    """The stomach is born closed."""
    teal = dyed('#5a8f96')
    if b.s == 4:
        return pitcher_plant(b)
    r = (4, 5, 6, 7)[b.s] * b.k
    h = (4, 9, 17, 27)[b.s] * b.k
    lump(b.g, (0, LOW + 3, 0), r, wet(GUT, SINEW, CLOT, .1), b.d, .8, 2)
    if b.s:
        tube(b.g, arc((0, 2, 0), (0, h, 0), 3, (1.6, 0, 0)), r * .8, r * .7, wet(GUT, None, CLOT, .1))
        lump(b.g, (0, h + r * .5, 0), r * 1.1, wet(teal, None, VESSEL, .12), b.d, 1.3, 2)
        p = b.g.child('s', (0, h + r * 1.7, 0))
        rod(p.child('s', (-r * .8, 0, 0), (0, 0, -90)), r * 1.6, 1, flat(CLOT))
        for i in range(4):
            rod(p.child('t', ((i - 1.5) * r * .42, -.8, 0), (68, 0, 0), ), 3, .6, flat(DARK))


@plant('cocoa', kind='facing', by='age', steps=[0, 1, 2], looks=1)
def cocoa(b):
    """A cocoon. It is warm, and it kicks."""
    brown = dyed('#9a5a34')
    r = (3.6, 5.4, 7.4)[b.s] * b.k
    top = 27
    c = V(0, top - r * 1.6 - 2, -15.5 + r)
    tube(b.g, [(0, top + 2, -15), (0, top - 1, -14 + r * .5), c + V(0, r * 1.2, 0)], 2.4, 2., wet(SINEW, None, CLOT, .1))
    lump(b.g, c, r, wet(brown, STAIN, VESSEL, .13), b.d, 1.35, 3)
    for i in range(3):  # threads that hold it
        a = -60 + 60 * i
        tube(b.g, arc(c + way(180 + a, 10) * r * .9 + V(0, 2 - 3 * i, 0), (np.sin(a) * 9, top - 7 * i, -16), 2), .8, .6, flat(NERVE))
    if b.s:
        face(b.g, c + V(0, r * .3, r * .72), (0, .1, 1), r * .95, r * 1.2, brown, .3, 'closed', 3)
        hand(b.g, c + V(r * .5, -r * .55, r * .7), (.3, .75, .5), r * .42, 18, 6, mat=brown, L=1.2)


# ================================================================ what grows piece upon piece. Step 0 is a piece in the middle, 1 the end
@plant('sugar_cane', kind='column', looks=3)
def sugar_cane(b):
    """Shins, knee upon knee."""
    for j in range(3):
        x, z = ((-8, -5), (7, -7), (1, 8))[j]
        cut = 22 + b.r(-4, 4) if b.s else 32
        cut = cut * (1 if b.full else .96)
        y = 8 + 7 * j
        w = 3 if b.full else 2.4
        tube(b.g, [(x, 0, z), (x + .8, min(y, cut) * .5, z), (x, min(y, cut), z)], w * .8, w, bony(.6, .8, .1))
        if y < cut:
            lump(b.g, (x, y, z), w * .85, bony(.5, .7, .3), b.d, .8, 1)
            tube(b.g, [(x, y, z), (x - .8, (y + cut) / 2, z), (x, cut, z)], w, w * .8, bony(.6, .9, .1))
            sheet(b.g, (x, y - 1, z), (180, b.spin(), 0), 7, 11, rag(MEAT, .3))
        if b.s:
            rod(b.g.child('m', (x, cut, z)), .7, w * .8, lambda f: (f.fill(RIB), f.fill(CLOT, f.edge > 0)))


@plant('bamboo', kind='column', looks=2)
def bamboo(b):
    """One finger, as long as the forest is high."""
    paint = skin(SKIN, .4, .06)
    w = 4.6 if b.full else 3.8
    if b.s:
        parts = joints(b.g.child('f', (0, 0, 0)), [(13, w), (9, w * .92), (7.5, w * .84)], (0, 13, 20), paint)
        for q in parts[1:]:
            rod(q.child('k', (0, -1.4, 0)), 2.8, w * 1.2, skin(SKIN, .2, .08, -.12), sink=0)
        rod(parts[-1].child('n', (0, 3, -w * .4), (-7, 0, 0)), 7.5, w * .74, lambda f: (f.fill(TOOTH, bias=.05), f.fill(CLOT, f.j < 1), f.fill(STAIN, f.edge == 0)), .8)
    else:
        rod(b.g.child('f', (0, 0, 0)), 32, w, paint)
        for y in (6, 22):
            rod(b.g.child('k', (0, y, 0)), 3.4, w * 1.24, skin(SKIN, .2, .08, -.12), sink=0)
            for i in (-1, 0, 1):
                rod(b.g.child('l', (0, y + 1.7 + i, -w * .63), (0, 0, 90)).child('l', (0, -w * .4, 0)), w * .8, .4, flat(STAIN, -.2))
    if b.i:
        hand(b.g, (w * .4, 24, 0), way(90, 42), 4.4, 18, 16, mat=SKIN, wrist=4, roll=b.spin())


@plant('bamboo_sapling', looks=2)
def bamboo_sapling(b):
    """The tip of a finger. Do not touch the nail."""
    finger(b.g, (0, -4, 0), way(b.spin(), 82), 20 * b.k, 4.6, 14)
    rod(b.g.child('m', (0, -.6, 0)), 2, 9, wet(CLOT, GUT, VESSEL, .1))


@plant('cactus', kind='column', looks=2)
def cactus(b):
    """A trunk without arms, legs or head. Its ribs have come through."""
    paint = skin(dyed('#8f8a5a'), .35, .08) if not b.full else skin(SKIN, .4, .09)
    rod(b.g.child('b', (0, 0, 0)), 29.5 if b.s else 32, 27, paint, 24, sink=0)
    for s in (-1, 1):
        rod(b.g.child('b', (s * 6, 0, 0)), 29.5 if b.s else 32, 13, paint, 28, sink=0)
    for i, y in enumerate((5, 13, 21, 28)[:3 + (not b.s)]):
        for s in (-1, 1):
            for z in (-1, 1):
                a = (0 if z < 0 else 180) + s * 52
                o = V(s * 11, y, z * 12)
                tube(b.g, [o, o + way(a, -8) * 4.5, o + way(a - s * z * -46, 14) * 7.5], 1.9, .9, lambda j, n: bony(j / n, (j + 1) / n, .34))
    if b.i == 0:
        lump(b.g, (0, 9, -13.2), 3, wet(CLOT, GUT, VESSEL, .1), b.d, 1, 1)
        rod(b.g.child('n', (0, 7.6, -16), (-90, 0, 0)), .6, 2, hole)
    else:
        for i in range(6):
            rod(b.g.child('t', (0, 4 + 4 * i, -14.3), (0, 0, 90 + b.r(-14, 14))).child('t', (0, -2.6, 0)), 5.2, .7, flat(DARK, .1))
        rod(b.g.child('w', (0, 2, -14)), 25, 1., flat(CLOT))
    if b.s:
        rod(b.g.child('t', (0, 28.6, 0)), 1.6, 22, wet(CLOT, MEAT, VESSEL, .1), 19)
        for s in (-1, 1):
            rod(b.g.child('t', (s * 5, 29, 1), (0, 0, -s * 24)), 5.4, 3.4, bony(.2, .8, .35))


@plant('kelp', 'kelp_plant', kind='column', looks=2)
def kelp(b):
    """The backbone of a long fish. Its skin still moves in the current, and at the top it looks up."""
    y1 = 18 if b.s else 32
    pts = [V(1.6 * np.sin(y / 32 * 2 * np.pi), y, 0) for y in np.linspace(0, y1, 5)]
    spine(b.g, pts, 2.6, 2.6, 1, 1.2, 0)
    for i, p in enumerate(pts[:-1]):
        for s in (-1, 1):
            q = p + V(s * 1, 3, 0)
            tube(b.g, [q, q + V(s * 5, 2.5, 0), q + V(s * 8.5, 6.5, 0)], 1.1, .7, bony(.4, 1, .1))
    for s in (-1, 1):
        sheet(b.g, (s * 3, 0, .2), (0, 0, -s * 8), 9, int(y1 - 1), rag(dyed('#4a5a44'), .22))
    if b.s:
        skull(b.g, pts[-1] + V(0, 4, 0), (.05, 1, -.25), 7 * b.k, 34, RIB, .9)


@plant('twisting_vines', 'twisting_vines_plant', kind='column', looks=2)
def twisting_vines(b):
    """It screws itself upwards and feels for a mouth to climb into."""
    teal = dyed('#2f8a80')
    y1 = 22 if b.s else 32
    pts = [way(90 * i, 0) * 4.2 + V(0, y1 * i / 8, 0) for i in range(9)] if not b.s else [way(90 * i, 0) * (4.2 - .4 * i) + V(0, y1 * i / 8, 0) for i in range(9)]
    p, to = tube(b.g, pts, 3., 3. if not b.s else 2., wet(teal, None, VESSEL, .12))
    for i in range(1, 8, 2):
        lump(b.g, pts[i] + way(90 * i, 0) * 1.2, 1.3, wet(PALE, None, CLOT, .14), b.d, .7, 1)  # suckers
    if b.s:
        mouth(b.g, p + V(0, 1, 0), (.2, 1, -.4), 3 * b.k, 6, wet(teal, None, CLOT, .1), 1, 2, 2)


@plant('weeping_vines', 'weeping_vines_plant', kind='hang', looks=2)
def weeping_vines(b):
    """Tongues, sewn end to end. They drip when you walk below."""
    pink = dyed('#b03038')
    y0 = 9 if b.s else 0
    for j in range(2):
        x, z = ((-5, -3), (6, 4))[j]
        stop = y0 + (5 * j if b.s else 0)
        pts = [V(x + 1.5 * np.sin(y / 32 * 2 * np.pi + j), y, z) for y in np.linspace(32, stop, 5)]
        tube(b.g, pts, 5.4, 5.4 if not b.s else 3.4, tonguey(pink), .4)
        for y in (30, 14):
            if y > stop:
                rod(b.g.child('s', (x - 3, y, z - 1.2), (0, 0, -90)), 6, .7, flat(DARK, .1))
        if b.s:
            rod(b.g.child('d', pts[-1], (180, 0, 0)), 5, .7, wet(PALE, None, None, 0, .1))


@plant('cave_vines', 'cave_vines_plant', kind='hang', by='berries', steps=[0, 1], looks=2)
def cave_vines(b):
    """The nerves of eyes that somebody let down from the ceiling."""
    lit, tip = b.s >= 2, b.s % 2
    y0 = 6 if tip else 0
    for j in range(3):
        x, z = ((-6, -4), (5, -5), (1, 7))[j]
        stop = y0 + (4 * j if tip else 0)
        pts = [V(x + 1.4 * np.sin(y / 32 * 2 * np.pi + 2 * j), y, z) for y in np.linspace(32, stop, 5)]
        tube(b.g, pts, 1.5, 1.5 if not tip else 1., wet(NERVE, None, CLOT, .14))
        if lit:
            q = pts[2 + j % 2]
            w = way(120 * j + 30, -22)
            eye(b.g, q + w * 2.6, w, (3.4, 2.6, 3)[j] * b.k, '#e09a28', .85, lids=j == 0)
        else:
            sheet(b.g, pts[1], (180, b.spin(), 0), 5, 9, rag(SKIN, .3))


@plant('pale_hanging_moss', kind='hang', looks=2)
def pale_hanging_moss(b):
    """The hair of an old woman. She is still above the branch."""
    for i in range(2):
        q = b.g.child('s', (0, 32, 0), (180, 40 + 90 * i + 30 * b.i, 0))
        q.box(-13, 0, 0, 26, 24 if b.s else 32, 0, strands(16, dyed('#b8b4ae'), .8 if b.s else .25, i + b.i, .6 if b.s else .1), faces=('north', 'south'))
    if b.s and b.i:
        hand(b.g, (2, 19, 0), (0, -1, -.1), 4.4, 12, 9, mat=PALE, wrist=13, L=2)


@plant('hanging_roots', looks=2)
def hanging_roots(b):
    """Fingers of those who were buried above you."""
    q = b.g.child('s', (0, 32, 0), (180, b.spin(), 0))
    q.box(-12, 0, 0, 24, 22, 0, strands(12, HAIR, 1.2, 3), faces=('north', 'south'))
    for j in range(4 if b.full else 2):
        a = b.spin()
        finger(b.g, way(a, 0) * (2 + 2 * j) + V(0, 33, 0), way(a, -80), b.r(13, 21), 2.5, b.r(-26, 26), PALE, black=True)


# ================================================================ on walls: y runs away from the wall, z down
@plant('vine', kind='cling', looks=3)
def vine(b):
    """Vessels that run over the wall because the house has none of its own."""
    p = b.g.child('v', (0, .7, 0), (90, 0, 0))

    def net(f):
        for j in range(5):
            x0 = f.w * (j + .5) / 5
            line = x0 + 2.6 * np.sin(2 * np.pi * (f.j / f.h * (1 + j % 2)) + j * 1.7)  # it goes on in the next block
            f.fill(VESSEL if j % 2 else CLOT, np.abs(f.i - line) < (1.1 if j % 2 else .7), .2)
        f.fill(VESSEL, (np.abs(f.j - f.h * .5 - 5 * np.sin(f.i * .35 + b.i)) < .7) & (f.noise(f.P, 5, 2) > -.1), .1)
        f.fill(SKIN, (f.rgba[..., 3] == 0) & (f.noise(f.P, 4, 3 + b.i) > .35), -.05)
    p.box(-16, -16, 0, 32, 32, 0, net, faces=('north', 'south'))
    pts = [V(6 * np.sin(2 * np.pi * z / 32), 1.3, z) for z in np.linspace(-16, 16, 7)]
    tube(b.g, pts, 2.2, 2.2, wet(VESSEL, None, CLOT, .14, .06))
    if b.i == 1 and b.full:
        eye(b.g, (-7, 1.6, 4), (0, 1, .1), 2.8, '#7a8f8c', .8)
    if b.i == 2 and b.full:
        for j in range(3):
            finger(b.g, (-9 + 3 * j, 0, -2), (.05, .8, .6), 9, 2, 26, PALE, fine=False)


@plant('glow_lichen', kind='cling', looks=2)
def glow_lichen(b):
    """A rash. It itches when you look at it."""
    for j in range(9 if b.full else 6):
        o = V(b.r(-12, 12), .4, b.r(-12, 12))
        lump(b.g, o, b.r(1.6, 3.2), wet((GUT, PUS, SKIN)[j % 3], None, CLOT, .12), b.d, .6, 1)
        if j % 3 == 1:
            rod(b.g.child('h', o + V(0, 1.2, 0)), .5, 1.2, hole)


# ================================================================ mushrooms
@plant('red_mushroom', looks=2)
def red_mushroom(b):
    """The cap is a scalp. The white spots are where the skull shows."""
    red = dyed('#b0231c')
    p, _ = tube(b.g, arc((0, 0, 0), (0, 9 * b.k, 0), 3, (.8, 0, 0)), 4.4, 3.8, skin(PALE, .4, .08))
    w = 15 * b.k

    def cap(f):
        wet(red, None, CLOT, .08, .05)(f)
        k = f.noise(f.P, 1.9, 7) > .38
        f.fill(TOOTH, k)
        f.fill(DARK, k & (f.noise(f.P, 1.1, 8) > .45), .1)
    rod(b.g.child('c', p), 5 * b.k, w, cap)
    rod(b.g.child('c', p + V(0, 4.6 * b.k, 0)), 3.4 * b.k, w * .72, cap)
    for j in range(8 if b.full else 4):  # the gills: teeth
        a = 45 * j
        tooth(b.g, p + way(a, 0) * w * .38, (0, -1, 0), 4, 1.8)
    if b.full:
        eye(b.g, p + V(-2.4, 2.6, -w * .48), (-.1, .05, -1), 1.6, '#7a8f8c', .7, lids=False)
        eye(b.g, p + V(3, 2.2, -w * .48), (.15, 0, -1), 1.3, '#7a8f8c', .7, lids=False)


@plant('brown_mushroom', looks=2)
def brown_mushroom(b):
    """Ears. The cellar has been listening to you."""
    tan = dyed('#a07a5c')
    for j in range(3 if b.full else 2):
        a = b.spin() if j else 10
        x, z, h, s = ((0, -1, 9, 11), (-7, 3, 5, 7.5), (7, 4, 4, 6.5))[j]
        o = V(x, 0, z)
        tube(b.g, arc(o, o + V(0, h * b.k, 0), 2, (.6, 0, 0)), 2.6, 2.2, skin(tan, .4, .08))
        ear(b.g, o + V(0, (h + s * .5) * b.k, 0), way(a, 12), s * b.k, tan, roll=b.r(-12, 12))


@plant('crimson_fungus', looks=2)
def crimson_fungus(b):
    """A liver on a stalk. It filters whatever this forest breathes."""
    red = dyed('#7a1418')
    p, _ = tube(b.g, arc((0, 0, 0), (0, 11 * b.k, 0), 3, (1.4, 0, 0)), 3.8, 3.2, wet(GUT, None, CLOT, .12))
    for x, y, z, r in ((-3, 2, 0, 5.4), (4, 1.4, 1, 4.6), (0, 4.6, -1, 4.6), (1, 1, -4, 3.6)):
        lump(b.g, p + V(x, y, z) * b.k, r * b.k, wet(red, None, VESSEL, .1), b.d, .75, 2)
    for j in range(4 if b.full else 2):
        rod(b.g.child('d', p + V(b.r(-6, 6), 0, b.r(-5, 5)), (180, 0, 0)), b.r(3, 8), 1., wet(PUS, None, None, 0, .02))
    lump(b.g, p + V(3, 1, -5) * b.k, 2, wet(dyed('#6a8a2a'), None, None, 0, .1), b.d, 1.3, 1)


@plant('warped_fungus', looks=2)
def warped_fungus(b):
    """It carries its eyes on stalks, like a snail, and pulls them in when you come close."""
    teal = dyed('#2f9a88')
    lump(b.g, (0, 5 * b.k, 0), 5.6 * b.k, wet(teal, None, VESSEL, .1), b.d, .9, 3)
    tube(b.g, [(0, 0, 0), (0, 5, 0)], 6, 5, wet(GUT, None, CLOT, .1))
    for j, (x, y, z) in enumerate(((-5, 18, -3), (4, 21, -1), (8, 13, 3), (-7, 11, 4))[:4 if b.full else 2]):
        q = V(x, y, z) * b.k
        tube(b.g, arc((x * .3, 7 * b.k, z * .3), q, 4, (x * .3, -1, 0)), 1.9, 1.3, wet(teal, None, CLOT, .1))
        eye(b.g, q + V(0, 1.4, 0), way(np.degrees(np.arctan2(x, 6)), 12), (2.9, 2.5, 2, 1.9)[j], '#e07a28', .85, lids=j < 2, lid=wet(teal, None, None, 0), slit=True)


@plant('shelf_mushroom', kind='facing', by='age', steps=[0, 1], looks=2)
def shelf_mushroom(b):
    """The tree sticks out its tongues."""
    pink = dyed('#c06a5a')
    n = (2, 4)[b.s]
    for j in range(n):
        x, y, L = ((0, 15, 14), (-7, 24, 10), (8, 8, 10), (6, 26, 8))[j]
        o = V(x, y, 16)
        q = b.g.child('l', o)
        rod(q.child('l', (0, 0, 0), (-90, 0, 0)), 3, 8, wet(CLOT, GUT, VESSEL, .08, .06), 6)
        tongue(b.g, o + V(0, .6, -1), (b.r(-.2, .2), .3, -1), L * b.k, 6.4, 24, pink, n=4)
        for i in range(3):
            tooth(b.g, o + V(-2.4 + 2.4 * i, 2.8, -2.4), (0, -1, -.1), 2.8, 1.4)


@plant('crimson_roots', looks=2)
def crimson_roots(b):
    """Muscles without a bone. They twitch when it rains blood."""
    turn = b.spin()
    red = dyed('#a81c20')
    for j in range(6 if b.full else 4):
        a = turn + 60 * j
        top = way(a, 0) * b.r(5, 10) + V(0, b.r(12, 24) * b.k, 0)
        tube(b.g, arc(way(a, 0) * 2, top, 3, way(a + 70, 0) * 3), 2.3, .7, wet(red, SINEW, CLOT, .1))


@plant('warped_roots', looks=2)
def warped_roots(b):
    """Nerves, looking for somebody to feel something."""
    turn = b.spin()
    teal = dyed('#3aa898')
    for j in range(5 if b.full else 3):
        a = turn + 72 * j
        mid = way(a, 0) * b.r(2, 4) + V(0, b.r(8, 13) * b.k, 0)
        tube(b.g, [way(a, 0), mid], 1.5, 1.1, wet(teal, None, NERVE, .16))
        for s in (-1, 0, 1):
            tube(b.g, arc(mid, mid + way(a + 55 * s, 60) * b.r(5, 10) * b.k, 2, way(a, 0)), .9, .5, wet(teal, None, NERVE, .16, .1))


@plant('nether_sprouts', looks=3)
def nether_sprouts(b):
    """Children's fingers."""
    turn = b.spin()
    for j in range(5 if b.full else 3):
        a = turn + 137 * j
        finger(b.g, way(a, 0) * (2.4 + 1.7 * j), way(a + 40, 72), b.r(5, 9), 1.9, 16, dyed('#8ab0a4'), fine=False)


# ================================================================ water, caves and the End
@plant('lily_pad', looks=2)
def lily_pad(b):
    """It floats on its back and looks at the sky. Do not step on it."""
    p = b.g.child('p', (0, 1.2, 0), (0, b.spin(), 0))
    face(p, (0, 0, 0), (0, 1, .001), 16, 20, dyed('#a8b89a'), .7, 'white', 3)
    for j in range(8):
        q = p.child('s', (0, -.3, 0), (0, 45 * j, 0)).child('s', (0, 0, -8), (-88, 0, 0))
        q.box(-7, 0, 0, 14, 8, 0, strands(7, dyed('#3a5240'), 1.6, j), faces=('north', 'south'))


@plant('sea_pickle', by='pickles', steps=[0, 1, 2, 3], looks=1)
def sea_pickle(b):
    """Toes."""
    for j in range(b.s + 1):
        x, z, s = ((0, 0, 7), (-8, -7, 5.6), (8, -5, 5), (3, 9, 5.4))[j] if b.s else (0, 0, 7)
        h = s * 1.5 * b.k
        q = b.g.child('t', (x, 0, z), (b.r(-6, 6), b.r(-30, 30), b.r(-6, 6)))
        rod(q, h * .55, s * .84, skin(dyed('#8a9a78'), .4, .08))
        rod(q.child('t', (0, h * .5, 0), (6, 0, 0)), h * .5, s, skin(dyed('#8a9a78'), .4, .08, .05))
        rod(q.child('n', (0, h * .58, -s * .5), (4, 0, 0)), h * .42, s * .66, flat(PUS, -.1), .7)


@plant('big_dripleaf', kind='facing', looks=1)
def big_dripleaf(b):
    """An open hand that asks you to stand on it."""
    green_ = dyed('#8a9a6a')
    p = b.g.child('h', (0, 25, 13), (-88, 0, 0))
    paint = skin(green_, .4, .07)
    rod(p, 17, 25, paint, 4)
    for j in range(4):
        k = j - 1.5
        parts = joints(p.child('f', (k * 6.4, 16, 0), (0, 0, -k * 5)), [(6.4, 5), (5, 4.7), (4.4, 4.2)], (0, 26 if b.full else 14, 34 if b.full else 16), paint)
        rod(parts[-1].child('n', (0, 1.2, 1.8)), 3.4, 3.2, flat(DARK, .2), .7)
    joints(p.child('f', (12, 4, 0), (0, 0, -58)), [(6, 5), (5.6, 4.4)], (0, 40), paint)
    tube(b.g, [(0, 0, 8), (0, 12, 9), (0, 25, 8)], 5, 4.4, paint)
    for s in (-1, 1):
        tube(b.g, arc((s * 1.4, 0, 6), (s * 1.8, 24, 6.4), 3, (s, 0, 0)), 1, 1, wet(VESSEL, None, CLOT, .1))


@plant('big_dripleaf_stem', kind='facing', looks=1)
def big_dripleaf_stem(b):
    """The arm below."""
    paint = skin(dyed('#8a9a6a'), .4, .07)
    tube(b.g, [(0, 0, 8), (.8, 11, 8), (0, 21, 8), (0, 32, 8)], 4.6, 4.8, paint)
    lump(b.g, (0, 15, 8.4), 3.3, paint, b.d, .8, 1)
    for s in (-1, 1):
        tube(b.g, arc((s * 1.8, 0, 6), (s * 1.8, 32, 6), 4, (s * .8, 0, 0)), 1, 1, wet(VESSEL, None, CLOT, .1))


@plant('small_dripleaf', kind='facing', tall=True, looks=1)
def small_dripleaf(b):
    """Two that hold hands."""
    m = dyed('#8a9a6a')
    paint = skin(m, .4, .07)
    for s in (-1, 1):
        top = V(s * 5, 34 * b.k + 4 * s, -2)
        tube(b.g, arc((s * 2.5, 0, 0), top, 4, (s * 5, 0, 1)), 2.8, 2.1, paint)
        hand(b.g, top, (-s * .9, .55, -.2), 6, 14, 16, mat=m, L=1.5, roll=90, fine=True)


@plant('chorus_flower', by='age', steps=[0, 0, 0, 0, 0, 1], looks=2)
def chorus_flower(b):
    """The head of something that had only just learned to have one."""
    violet = dyed('#8a6a94')
    skull(b.g, (0, 13, 0), way(b.spin(), 6), 20 * b.k, 26, violet, .25)
    for j in range(6 if not b.s else 3):
        a = 60 * j + 15
        o = V(0, 18, 0) + way(a, 0) * 8 * b.k
        tube(b.g, [o, o + way(a, 50) * 6, o + way(a - 30, 80) * 11 * b.k], 2.6, .9, lambda i, n: bony(i / n, (i + 1) / n, .2, violet))
    if not b.s:
        lump(b.g, (0, 25 * b.k, 0), 5, wet(dyed('#c8a0d0'), None, CLOT, .12, .05), b.d, .8, 3)


@plant('chorus_plant', kind='joint', looks=1)
def chorus_plant(b):
    """Joints without a body. Step 0 is the joint, step 1 the bone that leaves it upwards."""
    violet = dyed('#8a6a94')
    if b.s == 0:
        lump(b.g, (0, 16, 0), 6.6, bony(.4, .9, .1, violet), b.d, 1, 3)
        lump(b.g, (3, 19, -4), 3, wet(CLOT, None, VESSEL, .1), b.d, 1, 1)
    else:
        rod(b.g.child('b', (0, 19, 0)), 13, 6.4, bony(.5, 1, .1, violet))
        for s in (-1, 1):
            tube(b.g, arc((s * 4, 18, 0), (s * 3, 32, 0), 2, (s * 2, 0, 0)), 1.7, 1.7, wet(SINEW, None, CLOT, .12))


def coral(name, make):
    """The coral, its fan on the ground and its fan on the wall."""
    plant(name, name + '_fan', 'dead_' + name, f'dead_{name}_fan', looks=2)(make)
    plant(name + '_wall_fan', f'dead_{name}_wall_fan', kind='facing', looks=1)(lambda b: make(type('Wall', (), dict(vars(b), g=b.g.child('w', (0, 10, 16), (-68, 0, 0)), r=staticmethod(b.r), spin=staticmethod(lambda: 180.), full=b.full, k=b.k * .85))()))


def tube_coral(b):
    """Windpipes. On a still night you hear the reef breathe."""
    blue = dyed('#3a58c0')
    for j in range(6 if b.full else 4):
        a = b.spin() if j == 0 else 60 * j
        o = way(a, 0) * (3 + j)
        p, to = tube(b.g, arc(o, o * 1.4 + V(0, b.r(9, 24) * b.k, 0), 3, way(a, 0)), 3.4, 4, rings(blue, CLOT, 3))
        rod(b.g.child('e', p, aim(to)), 1, 5, lambda f: (f.fill(blue, bias=.1), f.fill(DARK, f.edge > 0, -.2)))


def brain_coral(b):
    """They called it that long before it was one."""
    pink = dyed('#c85a94')

    def folds(f):
        f.fill(pink, bias=.08)
        f.fill(CLOT, np.abs(np.sin(f.P[..., 0] * 1.5 + 5 * f.noise(f.P, 3, 2)) * np.sin(f.P[..., 1] * 1.7 + 5 * f.noise(f.P, 3, 5))) < .16)
    for s in (-1, 1):
        for y, z, r in ((9, -5, 5), (11, 1, 5.6), (7, 6, 5), (4, -1, 5)):
            lump(b.g, V(s * 4.6, y, z) * b.k, r * b.k, folds, b.d, 1, 1)
    spine(b.g, [(0, -2, 6), (0, 3, 8), (0, 6, 12)], 3, 2)


def bubble_coral(b):
    """Every bubble has somebody's last breath in it."""
    violet = dyed('#a03ab0')
    for j in range(11 if b.full else 7):
        a = 137 * j
        r = b.r(2.2, 4.4) * b.k
        c = way(a, 0) * (1.6 + .75 * j) + V(0, 3 + (j * 7) % 17 * b.k, 0)
        lump(b.g, c, r, lambda f: (wet(violet, None, VESSEL, .08, .1)(f), f.fill(PALE, np.hypot(f.i - f.w * .3, f.j - f.h * .7) < 1.2, .3)), b.d, 1, 1)
        if j % 3 == 0:
            face(b.g, c + way(a, 0) * r * .4, way(a, 5), r * 1.3, r * 1.5, PALE, 1, 'holes', 2, nose=False)


def fire_coral(b):
    """Fingers that were held in a flame, and still are."""
    char = dyed('#c0281c', (8, 3, 3))
    turn = b.spin()
    for j in range(7 if b.full else 5):
        a = turn + 360 * j / 7
        finger(b.g, way(a, 0) * 3, way(a, 58 + 12 * (j % 2)), b.r(15, 25) * b.k, 3, b.r(8, 26), char, black=True)


def horn_coral(b):
    """Antlers. The rest of the stag is below."""
    gold = dyed('#d0b83a')
    skull(b.g, (0, 5, 0), (0, .3, -1), 9 * b.k, 14, RIB, .9)
    for s in (-1, 1):
        pts = [V(s * 2.5, 8, 2), V(s * 7, 14, 3), V(s * 9, 21, 1), V(s * 7, 28, -2)]
        pts = [p * b.k for p in pts]
        tube(b.g, pts, 2.4, 1., bony(.2, 1, .2, gold))
        for i in (1, 2):
            tube(b.g, [pts[i], pts[i] + V(s * 4, 4, -3) * b.k, pts[i] + V(s * 5, 8, -4) * b.k], 1.7, .8, bony(.4, 1, 0, gold))


for _n, _f in (('tube_coral', tube_coral), ('brain_coral', brain_coral), ('bubble_coral', bubble_coral), ('fire_coral', fire_coral), ('horn_coral', horn_coral)):
    coral(_n, _f)


# ================================================================ trees. What a side grows out of itself: y runs away from the bark, z down the trunk.
# Step 0 is a side, step 1 what hangs from below (there y runs down), step 2 what stands on top.
def side(*names, chance=(.3, .55), looks=3, steps=1):
    return plant(*names, kind='side', chance=chance, looks=looks, steps=list(range(steps)))


def slit(b, w, h, paint=None, y=.5):
    """The torn place in the bark that something came out of."""
    q = b.g.child('s', (0, 0, 0), (90, 0, 0))
    q.box(-w // 2, -h // 2, -y - 1, int(w), int(h), 1, paint or wet(CLOT, MEAT, VESSEL, .1), faces=('north', 'east', 'west', 'up', 'down'))


@side('oak_log', 'oak_wood')
def oak_log(b):
    """The trunk is a chest. Something in it wanted out and bent the ribs apart."""
    slit(b, 15, 29)
    for i in range(4):
        z = -11 + 7.5 * i
        for s in (-1, 1):
            up = b.r(.8, 1.15) * (1 if b.i != 1 else .75)
            tube(b.g, [(s * 8.5, 0, z), (s * 10 * up, 6 * b.k, z + 1), (s * 5 * up, 11 * b.k * up, z + 2.5)], 2.6, 1.4, lambda j, n: bony(j / n, (j + 1) / n, .3))
    if b.i == 0 and b.full:
        lump(b.g, (0, 2.5, 1), 4.4, wet(dyed('#a8181c'), SINEW, VESSEL, .12, .05), b.d, 1, 2)
    elif b.i == 2:
        hand(b.g, (0, 2, 4), (.1, .75, -.6), 6, 20, 24, wrist=4, L=1.6, black=True)


@side('spruce_log', 'spruce_wood', chance=(.4, .75))
def spruce_log(b):
    """Its backbone stands out, one thorn above the other."""
    for i in range(4):
        z = -14 + 8 * i
        q = b.g.child('v', (0, 1.6, z), (90, 0, 0))
        rod(q, 6, 6 * b.k, bony(.4, .8, .1), 5)
        rod(b.g.child('t', (0, 3, z + 3), (42, 0, 0)), 9 * b.k, 2.4, bony(.2, 1, .2))
        for s in (-1, 1):
            rod(b.g.child('t', (s * 2, 1, z + 3), (0, 0, -s * 66)), 7.5 * b.k, 2, bony(.2, 1, .2))
        rod(b.g.child('d', (0, 1.2, z + 5.6), (90, 0, 0)), 2.6, 5, wet(CLOT, None, VESSEL, .1))


@side('birch_log', 'birch_wood')
def birch_log(b):
    """The black marks were lids. All of them are open now."""
    for x, z, r in (((-5, -8, 5), (5, 4, 4), (-6, 11, 2.6)), ((3, 2, 6.4),), ((-6, -10, 3), (4, -5, 3.6), (-4, 4, 4.4), (6, 11, 3)))[b.i][:1 if b.t == 2 and b.i != 1 else 9]:
        w = V(b.r(-.35, .35), 1, b.r(-.1, .5))
        eye(b.g, (x, r * .35, z), w, r * b.k, ('#7a8f8c', '#a8781c', '#5a7a3a')[int(abs(x)) % 3], .72, lid=skin(dyed('#c8c4b8'), .3, .08))
        tube(b.g, [(x, .5, z + r), (x + 1, .7, z + r + 5), (x, .5, z + r + 9)], 1.4, .8, flat(CLOT, .1))


@side('jungle_log', 'jungle_wood', chance=(.4, .75))
def jungle_log(b):
    """Skinned. Every muscle of the trunk is tense."""
    for i, x in enumerate((-9, -3.4, 3, 9)):
        pts = [V(x + 1.6 * np.sin(z / 16 * np.pi + i), .6 + 1.6 * np.cos(z / 16 * np.pi + 1.7 * i), z) for z in np.linspace(-16, 16, 5)]
        tube(b.g, pts, 5.2 * b.k, 5.2 * b.k, wet(MEAT, SINEW, None, 0, .04 * (i % 2)))
    if b.i == 1 and b.full:
        tongue(b.g, (0, 1, 0), (.1, .6, .8), 19, 6.5, 16, GUT, n=4)
    if b.i == 2 and b.full:
        for z in (-9, 7):
            tube(b.g, arc((-9, 2, z), (9, 2, z + 3), 3, (0, 3.5, 0)), 1.8, 1.4, wet(SINEW, None, None, 0, .1))


@side('acacia_log', 'acacia_wood')
def acacia_log(b):
    """It bites whoever leans on it."""
    q = b.g.child('m', (0, .8, 0), (0, (0, 22, -16)[b.i], 0))
    long_ = 11.5
    for s in (-1, 1):
        tube(q, [(0, .6, -long_), (s * 5.5 * b.k, 1.6, -5), (s * 5.8 * b.k, 1.8, 5), (0, .6, long_)], 3, 3, wet(CLOT, GUT, VESSEL, .08, .1))
        for i in range(5):
            z = -8 + 4 * i
            tooth(q, (s * (4.6 - abs(z) * .22) * b.k, 1.8, z), (-s * .75, .8, 0), 5.5 * b.k, 2.3)
    p = q.child('h', (0, 0, 0), (90, 0, 0))
    p.box(-4, -9, -.8, 8, 18, 1, hole, faces=('north',))
    if b.i == 2 and b.full:
        tongue(q, (0, 0, 2), (0, .7, .7), 15, 4.4, 22, n=4)


@side('dark_oak_log', 'dark_oak_wood', chance=(.22, .42))
def dark_oak_log(b):
    """Those who got lost in this wood are still in it."""
    paint = skin(dyed('#8a7060'), .4, .07)
    slit(b, 11, 17)
    if b.i == 0:
        pts = [V(1, 0, 3), V(2, 9 * b.k, 1), V(-2, 17 * b.k, 7)]
        tube(b.g, pts, 5, 3.6, paint)
        hand(b.g, pts[-1], (-.25, .8, .5), 6.4, 17, 22, mat=dyed('#8a7060'), L=1.8, black=True)
    elif b.i == 1:
        face(b.g, (0, 2.4, 0), (0, 1, .12), 12, 16, dyed('#8a7060'), 1, 'holes', 4, turn=180)
        for s in (-1, 1):
            hand(b.g, (s * 10, .6, 7), (-s * .15, .35, -.9), 5, 16, 30, mat=dyed('#8a7060'), L=1.6)
    else:
        for j in range(4 if b.full else 3):
            finger(b.g, (-6 + 4 * j, 0, -3 + 2.5 * (j % 2)), (.05 * (j - 1.5), .7, .55), 14 * b.k, 3, 26, dyed('#8a7060'), black=True, fine=False)


@side('mangrove_log', 'mangrove_wood', 'mangrove_roots', 'muddy_mangrove_roots')
def mangrove_log(b):
    """It cannot hold its bowels in any more."""
    pink = wet(dyed('#b0707a'), None, VESSEL, .1, .04)
    slit(b, 9, 25)
    runs = ([(-2, 0, -12), (-6, 4, -7), (4, 7, -3), (5, 6, 5), (-4, 8, 8), (-5, 3, 14)], [(3, 0, -11), (6, 5, -5), (-3, 8, 0), (-6, 9, 9), (0, 9, 15), (5, 6, 12), (4, 1, 6)], [(0, 0, -9), (-6, 3, -2), (-3, 6, 6), (4, 5, 4), (5, 3, -4), (0, 0, -8)])
    pts = [V(x, y * b.k, z) for x, y, z in runs[b.i]]
    tube(b.g, pts, 4.4 * b.k, 4 * b.k, pink)
    if b.full:
        lump(b.g, pts[2], 3.2, pink, b.d, 1, 1)


@side('cherry_log', 'cherry_wood')
def cherry_log(b):
    """Somebody has opened it, put something in, and closed it again."""
    pink = dyed('#c89aa4')
    lump(b.g, (0, 0, 0), 9 * b.k, skin(pink, .3, .1), b.d, .62, 2)
    lean = (0, 14, -20)[b.i]
    q = b.g.child('s', (0, 5.4 * b.k, 0), (0, lean, 0))
    rod(q.child('c', (0, 0, -11), (90, 0, 0)), 22, 1.8, flat(CLOT))
    for i in range(6):
        q2 = q.child('t', (0, .6, -9 + 3.6 * i), (0, b.r(-16, 16), 0))
        rod(q2.child('t', (-4.4, 0, 0), (0, 0, -90)), 8.8, .9, flat(DARK, .1))
    if b.i == 1 and b.full:
        for j in (-1, 0, 1):
            finger(b.g, (j * 2.6, 4, 2), (j * .25, 1, .2), 8, 2.2, 18, pink, fine=False)


@side('pale_oak_log', 'pale_oak_wood', chance=(.22, .42))
def pale_oak_log(b):
    """They press their faces against the bark from inside. It gives a little more every night."""
    pale = dyed('#c8c4bc')
    w, h, open_ = ((13, 18, .9), (11, 15, .3), (14, 19, 1))[b.i]
    face(b.g, (0, 1.6 + 1.6 * b.k, -1), (0, 1, (.1, -.12, .22)[b.i]), w, h, pale, open_, ('holes', 'closed', 'white')[b.i], 5, turn=180 + (0, 9, -7)[b.i])


@side('crimson_stem', 'crimson_hyphae', chance=(.4, .7))
def crimson_stem(b):
    """Arteries as thick as arms. Lay your hand on it and you feel the forest's heart."""
    red = dyed('#a01418')
    for i, x in enumerate((-7, 1, 8)):
        pts = [V(x + 3.2 * np.sin(z / 16 * np.pi + 2 * i), 1.2 + (2.4 * b.k if abs(z) < 9 else 0), z) for z in np.linspace(-16, 16, 5)]
        tube(b.g, pts, (4.6, 6.4, 3.8)[i] * b.k, (4.6, 6.4, 3.8)[i] * b.k, wet(red if i != 1 else CLOT, None, VESSEL, .14, .05))
    if b.i == 1:
        lump(b.g, (2, 4, -2), 6 * b.k, wet(red, SINEW, VESSEL, .12, .05), b.d, .9, 2)
    if b.i == 2:
        rod(b.g.child('o', (8, 2, 3), (28, 0, 24)), 5, 3.6, lambda f: (f.fill(red), f.fill(DARK, f.edge > 0) if f.name == 'up' else None))


@side('warped_stem', 'warped_hyphae', chance=(.4, .7))
def warped_stem(b):
    """Bare nerves. It has felt every step you took in here."""
    teal = dyed('#2f9a90')
    for i in range(3 if b.full else 2):
        x = (-8, 0, 8)[i]
        pts = [V(x + 3 * np.sin(z / 16 * np.pi + i), 1.4, z) for z in np.linspace(-16, 16, 5)]
        tube(b.g, pts, 2.6, 2.6, wet(teal, None, NERVE, .16, .05))
        o = pts[1 + (i + b.i) % 3]
        for s in (-1, 1):
            tube(b.g, arc(o, o + V(s * 5, b.r(8, 14) * b.k, b.r(-3, 7)), 3, (0, 0, -3)), 1.4, .6, wet(teal, None, NERVE, .16, .1))
        if i == b.i and b.full:
            eye(b.g, o + V(0, 3.4, 0), (.1, 1, .2), 3, '#e07a28', .8, slit=True, lid=wet(teal, None, None, 0))


@side('poplar_log', 'poplar_wood')
def poplar_log(b):
    """It is eaten from inside. They have reached the bark."""
    grub = dyed('#d8c890')
    for x, z, L in (((-5, -9, 10), (6, 0, 13), (-4, 9, 9)), ((3, -6, 15), (-6, 6, 10)), ((-7, -4, 8), (0, 4, 14), (7, -10, 9)))[b.i]:
        rod(b.g.child('h', (x, 0, z)), 1, 5.4, lambda f: (f.fill(CLOT), f.fill(DARK, f.edge > 0, -.2)))
        pts = arc((x, 0, z), (x + b.r(-3, 3), L * .55 * b.k, z + L * .6 * b.k), 4, (0, 2.5, 0))
        p, to = tube(b.g, pts, 3.4, 3, lambda i, n: skin(grub, .6, .05, .05 - .12 * (i % 2)))
        rod(b.g.child('h', p, aim(to)), 1.4, 2.6, flat(STAIN, -.1))
        for s in (-1, 1):
            rod(b.g.child('j', p + to * 1.2, aim(to + V(s * .4, 0, 0))), 1.6, .7, flat(DARK, .1))


@side('mushroom_stem', looks=2)
def mushroom_stem(b):
    """Lungs that never stop breathing out."""
    for x, z, r in ((-6, -8, 5), (6, -2, 6), (-4, 8, 6.4)):
        lump(b.g, (x, .5, z), r * b.k, wet(PALE, GUT, VESSEL, .1), b.d, .8, 1)
        rod(b.g.child('h', (x, r * .8 * b.k, z)), 1, 2, hole)


@side('red_mushroom_block', looks=3, chance=(.4, .7))
def red_mushroom_block(b):
    """Under the scalp there are teeth."""
    red = dyed('#b0231c')
    lump(b.g, (0, 0, 0), 9 * b.k, wet(red, None, CLOT, .1), b.d, .4, 2)
    if b.i:
        for i in range(8):
            tooth(b.g, V(0, 1.5, 0) + way(45 * i, 0) * 7 * b.k, way(45 * i + 180, 55), 5, 2.2)
    else:
        rod(b.g.child('b', (0, 0, 0), (12, 30, 0)), 5 * b.k, 9, lambda f: (f.fill(TOOTH, bias=.05), f.fill(CLOT, np.abs(f.noise(f.P, 3, 2)) < .08)))


@side('brown_mushroom_block', looks=2, chance=(.35, .6))
def brown_mushroom_block(b):
    """It hears you."""
    ear(b.g, (0, 2, 0), (0, 1, .1), 17 * b.k, dyed('#a07a5c'), roll=180 + (12, -20)[b.i])


@side('nether_wart_block', looks=3, chance=(.35, .6))
def nether_wart_block(b):
    """Tumours. They were small once."""
    red = dyed('#8a1a1a')
    for i in range((3, 5, 2)[b.i]):
        r = b.r(3, 5.6) * b.k
        lump(b.g, (b.r(-10, 10), .5, b.r(-10, 10)), r, wet(red, None, VESSEL, .12), b.d, .9, 1)
    if b.i == 2:
        mouth(b.g, (0, 3, 0), (0, 1, .1), 5.4 * b.k, 8, wet(red, None, CLOT, .1), 1, 2)


@side('warped_wart_block', looks=3, chance=(.35, .6))
def warped_wart_block(b):
    """Frogspawn, and something is already looking out of it."""
    teal = dyed('#1f8a88')
    for i in range((3, 4, 2)[b.i]):
        o, r = V(b.r(-10, 10), .5, b.r(-10, 10)), b.r(3, 5) * b.k
        lump(b.g, o, r, wet(teal, None, VESSEL, .12, .1), b.d, .95, 1)
        if i == 0:
            eye(b.g, o + V(0, r * .5, 0), (b.r(-.3, .3), 1, b.r(-.3, .3)), r * .62, '#d8a83a', 1, lids=False)


# ---------------------------------------------------------------- leaves
def leaves(*names, chance=(.3, .5), looks=3):
    return side(*names, chance=chance, looks=looks, steps=3)


def down(b):
    """The direction in which things hang: along the side, or straight away from what is above."""
    return V(0, 1, 0) if b.s == 1 else V(0, .25, 1)


@leaves('oak_leaves')
def oak_leaves(b):
    """The crown breathes. Bunches of its lungs hang out of it."""
    if b.s == 2:
        for i in range(3):
            lump(b.g, (b.r(-10, 10), 0, b.r(-10, 10)), b.r(3, 5), wet(GUT, None, VESSEL, .12), b.d, .9, 1)
        return
    d = down(b)
    o = V(b.r(-5, 5), 1.5, -9 if b.s == 0 else 0)
    run = o + d * 15 * b.k
    tube(b.g, arc(o, run, 3, (2, 1.5, 0)), 2.4, 1.6, rings(NERVE, CLOT, 3))
    for i in range(6 if b.full else 4):
        a, k = 137 * i, .35 + .13 * i
        lump(b.g, o + (run - o) * k + V(np.cos(a) * 3.4, abs(np.sin(a)) * 2.4 if b.s == 0 else 0, np.sin(a) * 3.4 if b.s else 0), (2.2, 3, 3.6)[i % 3] * b.k, wet(dyed('#b06a78'), None, VESSEL, .13), b.d, 1, 1)


@leaves('spruce_leaves', chance=(.45, .75))
def spruce_leaves(b):
    """Hair, combed downwards. It is wet."""
    d = down(b)
    for i in range(2 if b.s != 2 else 1):
        x = -6 + 12 * i + b.r(-3, 3) if b.s != 2 else 0
        q = b.g.child('h', (x, 1, -10 if b.s == 0 else 0), aim(d if b.s != 2 else V(0, 1, 0), b.r(-30, 30)))
        L = int(b.r(20, 30) * b.k) if b.s != 2 else 12
        q.box(-9, 0, 0, 18, L, 0, strands(13, HAIR, .35 if b.s != 2 else 1.2, b.i * 2 + i, .5), faces=('north', 'south'))
    if b.i == 0 and b.s == 1 and b.full:  # somebody is still under it
        face(b.g, (0, 12, 0), (0, -.1, -1), 8, 10, PALE, .8, 'holes', 4, turn=180)


@leaves('birch_leaves')
def birch_leaves(b):
    """It is moulting. Every flake has pores and a little hair."""
    d = down(b)
    for i in range(3 if b.full else 2):
        o = V(b.r(-10, 10), .6, b.r(-12, 2) if b.s != 1 else b.r(-9, 9))
        q = b.g.child('s', o, aim(d + V(b.r(-.4, .4), .45 if b.s != 1 else 0, 0) if b.s != 2 else V(b.r(-1, 1), .9, b.r(-1, 1)), b.spin()))
        q.box(-6, 0, 0, 12, int(b.r(12, 19) * b.k), 0, rag(SKIN if i % 2 else dyed('#d8b8a0'), .16), faces=('north', 'south'))


@leaves('jungle_leaves')
def jungle_leaves(b):
    """Leaves as long as your arm that lick the rain from each other."""
    for i in range(2 if b.full and b.s != 2 else 1):
        o = V(b.r(-9, 9), .4, b.r(-11, 0) if b.s != 1 else b.r(-8, 8))
        to = V(b.r(-.35, .35), .8, .55) if b.s == 0 else V(b.r(-.2, .2), 1, 0) if b.s == 1 else V(b.r(-.7, .7), .6, b.r(-.7, .7))
        tongue(b.g, o, to, b.r(15, 23) * b.k, 6.4, (18 if b.s == 0 else b.r(-10, 10)) if b.s != 2 else 24, dyed('#b8505c') if i else GUT, n=4, side=b.r(-5, 5))


@leaves('acacia_leaves')
def acacia_leaves(b):
    """It had thorns before. These ones have roots, and they ache."""
    for i in range(4 if b.full else 3):
        o = V(b.r(-11, 11), 0, b.r(-11, 11))
        rod(b.g.child('g', o), 1.6, 5, wet(CLOT, GUT, VESSEL, .1))
        tooth(b.g, o + V(0, 1, 0), (b.r(-.4, .4), 1, b.r(-.4, .4)), b.r(6, 11) * b.k, 3.2, mat=PUS if i == 1 else TOOTH)


@leaves('dark_oak_leaves')
def dark_oak_leaves(b):
    """Hands. In the dark they feel for your hair."""
    mat = dyed('#7a6858')
    d = down(b)
    o = V(b.r(-6, 6), 0, -6 if b.s == 0 else 0)
    e = o + (V(0, 6, 5) if b.s == 0 else V(0, 9, 0) if b.s == 1 else V(1, 5, 0)) * b.k
    tube(b.g, [o, e], 3, 2.4, skin(mat, .4, .07))
    hand(b.g, e, d + V(b.r(-.3, .3), .2, 0) if b.s != 2 else V(b.r(-.5, .5), 1, b.r(-.5, .5)), 5, 17, (24, 8, 40)[b.i], mat=mat, L=1.9, black=True, roll=b.r(-50, 50))


@leaves('mangrove_leaves')
def mangrove_leaves(b):
    """Loops of bowel that the tide has washed into the branches."""
    pink = wet(dyed('#a8606c'), None, VESSEL, .11)
    d = down(b)
    if b.s == 2:
        tube(b.g, arc((-10, 0, -4), (9, 0, 5), 4, (0, 5, 3)), 3.4, 3.2, pink)
        return
    a, c = V(-8, 0, -8 if b.s == 0 else -2), V(7, 0, -6 if b.s == 0 else 3)
    tube(b.g, arc(a, c, 6, d * b.r(13, 20) * b.k), 3.4, 3.2, pink)
    if b.i == 1:
        tube(b.g, arc(c, c + d * 18 * b.k, 3, (3, 1, 0)), 3, 2, pink)


@leaves('cherry_leaves')
def cherry_leaves(b):
    """It is in full bloom: every blister is about to open."""
    pink = dyed('#e0a0b0')
    for i in range(5 if b.full else 3):
        r = b.r(2, 4.6) * b.k
        o = V(b.r(-11, 11), r * .3, b.r(-11, 11))
        lump(b.g, o, r, lambda f: (wet(pink, None, VESSEL, .08, .06)(f), f.fill(PUS, np.hypot(f.i - f.w / 2 + .5, f.j - f.h / 2 + .5) < f.w * .2, .2) if f.name == 'up' else None), b.d, .9, 1)
        if i == 0 and b.s != 2:
            tube(b.g, [o + V(0, r * .5, 1), o + V(0, r * .6, 1) + down(b) * 9], 1.4, .8, wet(PUS, None, None, 0, .1))


@leaves('pale_oak_leaves', chance=(.4, .65))
def pale_oak_leaves(b):
    """An old woman's hair, and somewhere in it her fingers."""
    white = dyed('#c8c4bc')
    d = down(b) if b.s != 2 else V(.4, .7, .4)
    q = b.g.child('h', (b.r(-4, 4), .8, -11 if b.s == 0 else 0), aim(d, b.r(-40, 40)))
    q.box(-11, 0, 0, 22, int((29 if b.s != 2 else 13) * b.k), 0, strands(17, white, .3, b.i, .4), faces=('north', 'south'))
    if b.i == 1 and b.s != 2:
        hand(b.g, V(3, 1, -8 if b.s == 0 else 0) + d * 5, d, 4.4, 9, 10, mat=PALE, wrist=5, L=2.1, black=True)


@leaves('red_poplar_leaves', 'orange_poplar_leaves', 'yellow_poplar_leaves')
def poplar_leaves(b):
    """Cocoons. The autumn has not come for the leaves."""
    d = down(b) if b.s != 2 else V(0, 1, 0)
    for i in range(2 if b.full else 1):
        o = V(b.r(-9, 9), .5, (-8 if b.s == 0 else b.r(-8, 8)))
        e = o + d * b.r(4, 9) + V(0, 2, 0)
        tube(b.g, [o, e], .9, .7, flat(NERVE))
        c = e + d * 5 * b.k
        q = b.g.child('c', c, aim(d, b.spin()))
        for L, w in ((11, 4.6), (7.6, 6.2)):
            rod(q.child('b', (0, -L * b.k / 2, 0)), L * b.k, w * b.k, lambda f: (f.fill(dyed('#c89a50'), bias=-.06), f.fill(NERVE, (f.j + f.i // 2) % 3 == 0, .1), f.fill(CLOT, f.noise(f.P, 3, 2) > .4)))
        if i == 0 and b.full:
            for s in (-1, 1):
                rod(b.g.child('l', c + d * 5, aim(d + V(s * .7, .3, 0))), 5, .8, flat(STAIN, -.1))


@leaves('azalea_leaves', 'flowering_azalea_leaves')
def azalea_leaves(b):
    """Lids without lashes. They open one after the other when you walk past."""
    for i in range(3 if b.full else 2):
        o, r = V(b.r(-10, 10), 0, b.r(-10, 10)), b.r(2.6, 4.4) * b.k
        eye(b.g, o + V(0, r * .3, 0), (b.r(-.3, .3), 1, b.r(-.2, .5)), r, ('#b05a9a', '#5a8a3a', '#a8781c')[(i + b.i) % 3], (.25, .8, .55)[(i + b.i) % 3], lid=skin(dyed('#8a9a5a'), .3, .1))


# ---------------------------------------------------------------- fruit
@side('melon', looks=3, chance=(.6, .95))
def melon(b):
    """A belly in the ninth month."""
    green_ = dyed('#a8a878')
    lump(b.g, (0, 0, 0), 12.5 * b.k, skin(green_, .35, .1), b.d, .5, 1)
    if b.i == 0:
        rod(b.g.child('n', (0, 6 * b.k, 2)), 1.4, 3.4, wet(CLOT, GUT, None, 0, .1))
    elif b.i == 1:  # a hand presses from inside
        for j in range(4):
            a = -36 + 24 * j
            tube(b.g, [V(0, 5.6 * b.k, 4) + way(a, 0) * 3, V(0, 5.8 * b.k, 4) + way(a, 0) * 10], 2.4, 2, skin(green_, .35, .1, .08))
        lump(b.g, (0, 5.4 * b.k, 5), 4, skin(green_, .35, .1, .08), b.d, .4, 1)
    else:
        rod(b.g.child('c', (0, 6 * b.k, -9), (90, 0, 0)), 18, 1.6, flat(CLOT))
        for i in range(5):
            rod(b.g.child('t', (-3.4, 6.5 * b.k, -7 + 3.6 * i), (0, b.r(-14, 14), -90)), 6.8, .8, flat(DARK, .1))


@side('pumpkin', looks=3, chance=(.6, .95))
def pumpkin(b):
    """A head that nobody had to carve."""
    orange = dyed('#c87830')
    if b.i == 0:
        face(b.g, (0, 1.6, 0), (0, 1, .05), 19, 20, orange, .9 * b.k, 'holes', 4, turn=180)
    elif b.i == 1:
        ear(b.g, (0, 1.6, 0), (0, 1, .1), 15 * b.k, orange, roll=180)
    else:
        for i in range(5):
            x = -11 + 5.5 * i
            tube(b.g, [V(x, .4, -14), V(x * 1.08, 2.4 * b.k, -3), V(x, 1.4, 12)], 4.6, 4.4, skin(orange, .4, .08, .05 * (i % 2)))


# ---------------------------------------------------------------- saplings: what the tree will be
def sprout(b, h, w=2.2, paint=None, lean=2.):
    """Its stem. Returns points along it."""
    pts = arc((0, 0, 0), way(b.spin(), 0) * lean + V(0, h * b.k, 0), 4, way(b.spin(), 0) * 1.6)
    tube(b.g, pts, w * 1.2, w * .8, paint or wet(STAIN, SINEW, CLOT, .1))
    return pts


@plant('oak_sapling')
def oak_sapling(b):
    """The windpipe is there already, and the first two lungs."""
    p = sprout(b, 21, 2.6, rings(NERVE, CLOT, 3), 1)
    for s, y in ((-1, 0), (1, 2)):
        o = p[3] + V(s * 5, y, 0)
        tube(b.g, [p[2], o], 1.6, 1.4, rings(NERVE, CLOT, 3))
        lump(b.g, o + V(s, 0, 0), 4 * b.k, wet(dyed('#b06a78'), None, VESSEL, .13), b.d, 1.6, 2)


@plant('spruce_sapling')
def spruce_sapling(b):
    """The end of a tail, with its first hair."""
    spine(b.g, arc((0, 0, 0), (1, 26 * b.k, 0), 6, (1.4, 0, 1)), 3.6, 1.4, 1, 1.3, 1.1)
    for i, y in enumerate((8, 16)):
        tuft(b.g, (0, y * b.k, 0), 20 - 5 * i, 9, 11, HAIR, 1.8, 2, i, 0, b.spin())


@plant('birch_sapling')
def birch_sapling(b):
    """Its first eye. It does not know yet what it sees."""
    p = sprout(b, 18, 2.6, skin(dyed('#c8c4b8'), .1, .05), 2)
    eye(b.g, p[-1] + V(0, 3, 0), way(b.spin(), 20), 3.8 * b.k, '#7a8f8c', .6, lid=skin(dyed('#c8c4b8'), .3, .08))
    for s in (-1, 1):
        sheet(b.g, p[2], (0, b.spin(), s * 60), 7, 11, rag(SKIN, .15))


@plant('jungle_sapling')
def jungle_sapling(b):
    """It licks the rain."""
    p = sprout(b, 12, 3.4, wet(MEAT))
    for i in range(4 if b.full else 3):
        a = 90 * i + b.r(-20, 20)
        tongue(b.g, p[-1], way(a, 62), 15 * b.k, 4.6, 22, GUT if i % 2 else dyed('#b8505c'), n=4)


@plant('acacia_sapling')
def acacia_sapling(b):
    """Its milk teeth came first."""
    p = sprout(b, 17, 2.4, None, 4)
    m = mouth(b.g, p[-1] + V(0, 1.5, 0), way(b.spin(), 55), 4.6 * b.k, 8, wet(CLOT, GUT, VESSEL, .08, .1), 1, 3, 3)
    lump(m, (0, 0, 3), 3.6, wet(CLOT, GUT, VESSEL, .1), b.d, 1, 1)
    for i in (1, 2, 3):
        for s in (-1, 1):
            tooth(b.g, p[i], way(120 * i, 25) * s + V(0, .4, 0), 5, 1.5)


@plant('dark_oak_sapling')
def dark_oak_sapling(b):
    """Someone was buried here, and not deep enough."""
    mat = dyed('#8a7060')
    hand(b.g, (0, 11 * b.k, 0), (.1, 1, -.1), 7, 17, (16, 38)[b.i], mat=mat, wrist=13, L=1.8, black=True, roll=b.spin())
    rod(b.g.child('m', (0, -.6, 0), (0, b.spin(), 0)), 2.4, 13, wet(CLOT, STAIN, VESSEL, .1), 11)


@plant('mangrove_propagule', by='hanging', steps=[0, 1])
def mangrove_propagule(b):
    """An unborn thing on its cord."""
    pink = wet(dyed('#a8606c'), None, VESSEL, .11)
    if b.s:
        p, _ = tube(b.g, arc((0, 32, 0), (0, 20, 0), 3, (2, 0, 1)), 2, 2, pink)
        lump(b.g, p + V(0, -4, 0), 5 * b.k, skin(dyed('#d0909a'), .5, .1), b.d, 1.3, 2)
        eye(b.g, p + V(1.4, -3, -4 * b.k), (.2, -.2, -1), 1.5, '#1a0a10', .15)
        tube(b.g, arc(p + V(0, -9, 0), p + V(2, -16, 0), 3, (2, 0, 0)), 1.8, .8, pink)
    else:
        tube(b.g, arc((0, 0, 0), (0, 22 * b.k, 0), 4, (3, 0, 0)), 3.4, 2, pink)
        lump(b.g, (0, 23 * b.k, 0), 4 * b.k, skin(dyed('#d0909a'), .5, .1), b.d, 1.2, 2)
        eye(b.g, (.8, 24 * b.k, -3.4 * b.k), (.2, 0, -1), 1.4, '#1a0a10', .15)


@plant('cherry_sapling')
def cherry_sapling(b):
    """A swab, a stitch, and the first blisters."""
    pink = dyed('#e0a0b0')
    p = sprout(b, 20, 2.4)
    for i in range(8 if b.full else 5):
        o = p[2 + i % 3] + way(137 * i, 10 + 9 * i) * b.r(3, 6)
        tube(b.g, [p[2 + i % 3], o], 1, .8, wet(CLOT, None, None, 0))
        lump(b.g, o, b.r(1.8, 3.2) * b.k, wet(pink, None, VESSEL, .1, .1), b.d, 1, 1)


@plant('pale_oak_sapling')
def pale_oak_sapling(b):
    """A small pale face on a long neck. It moves only when you do not look."""
    p = sprout(b, 17, 2.6, rings(PALE, CLOT, 4), 1)
    a = b.spin()
    face(b.g, p[-1] + V(0, 4.4 * b.k, 0), way(a, 4), 7.6 * b.k, 10 * b.k, dyed('#c8c4bc'), .7, 'holes', 4)
    q = b.g.child('h', p[-1] + V(0, 9.4 * b.k, 0) - way(a, 0) * 2.4, (180, -a, 0))
    q.box(-5, 0, 0, 10, 17, 0, strands(12, dyed('#c8c4bc'), .3, b.i, .5), faces=('north', 'south'))


@plant('poplar_sapling')
def poplar_sapling(b):
    """Three grubs that stand on their tails and wait to be fed."""
    grub = dyed('#d8c890')
    turn = b.spin()
    for i in range(3):
        a = turn + 120 * i
        o = way(a, 0) * 3.4
        pts = arc(o, o * 1.9 + V(0, (22, 16, 12)[i] * b.k, 0), 5, way(a, 0) * (3 if i % 2 else -2))
        p, to = tube(b.g, pts, 4.4, 3.2, lambda j, n: skin(grub, .6, .05, .05 - .12 * (j % 2)))
        rod(b.g.child('m', p, aim(to)), .8, 2.6, lambda f: (f.fill(STAIN), f.fill(DARK, f.edge > 0)))
        for s in (-1, 1):
            rod(b.g.child('j', p + to * .4, aim(to + way(a + 90, 0) * s * .5)), 2.4, .8, flat(DARK, .1))


@plant('azalea', 'flowering_azalea')
def azalea(b):
    """It sleeps with most of its eyes."""
    green_ = dyed('#7a8a4a')
    tube(b.g, [(0, 0, 0), (0, 14, 0)], 6, 5, wet(STAIN, SINEW, CLOT, .1))
    for x, y, z, r in ((0, 24, 0, 8), (-8, 20, -5, 7), (8, 21, 5, 7), (7, 20, -7, 6), (-7, 21, 7, 6)):
        lump(b.g, (x, y, z), r * (.8 + .2 * b.k), skin(green_, .3, .12, -.05), b.d, .9, 1)
    for i in range(7 if b.full else 4):
        w = way(b.spin() if i == 0 else 51 * i, 8 + (i * 31) % 60)
        eye(b.g, V(0, 21, 0) + w * V(13.4, 9.6, 12.4), w, b.r(2.2, 3.4), ('#b05a9a', '#a8781c')[i % 2], (.8, .2, .5)[i % 3], lid=skin(green_, .3, .1, .05))
