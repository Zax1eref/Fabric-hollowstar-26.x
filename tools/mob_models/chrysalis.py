"""Three bodies that melt into one. They stand back to back in a skin that all three grew, and each of them still wants to get out."""
from anatomy import *  # noqa: F401,F403
from anatomy import V, curve
from apex import CLOT, DARK, HOLE, MEAT, NECRO, PALE, VEIL, bone, bones, corpse, hand, wrapped
from flesh import *  # noqa: F401,F403
from hive import HIVE, lobe, meat, pipe, vessel
from items import AMBER
from rig import Model


def taut(i=0):
    """Skin that somebody presses against from the inside: light where it is stretched most, and full of veins."""
    def paint(f):
        c = 1 - np.clip(f.edge / max(1, min(f.w, f.h) / 2), 0, 1)
        f.fill(VEIL, bias=.34 - .26 * c + .06 * f.noise(f.P, 6, 200 + i))
        f.fill(PALE, (f.noise(f.P, 5, 210 + i) > .25) & (c < .45), -.02)
        f.fill(CLOT, np.abs(f.noise(f.P, 7, 220 + i)) < .03)
    return paint


def gathered(i=0):
    """The sack itself: old skin in long folds that all run up to the knot."""
    def paint(f):
        a = np.arctan2(f.P[..., 0], -f.P[..., 2])
        n = f.noise(f.P, 8, 230 + i)
        f.fill(VEIL, bias=-.16 + .15 * np.sin(a * 13 + 2.5 * n) + .05 * n)
        f.fill(CLOT, np.abs(f.noise(f.P, 9, 240)) < .035)
    return paint


def smothered(i=0):
    """A face under that skin. It is drawn into the mouth when it tries to breathe."""
    def paint(f):
        taut(i)(f)
        if f.name != 'north':
            return
        x, y = np.abs(f.i - (f.w - 1) / 2) / (f.w / 2), f.j / f.h
        f.fill(VEIL, ((x - .48) / .26) ** 2 + ((y - .36) / .17) ** 2 < 1, -.42)
        f.fill(HOLE, ((x - .48) / .15) ** 2 + ((y - .38) / .09) ** 2 < 1, .1)
        f.fill(VEIL, (x / .42) ** 2 + ((y - .76) / .2) ** 2 < 1, -.4)
        f.fill(HOLE, (x / .24) ** 2 + ((y - .77) / .13) ** 2 < 1, .1)
    return paint


def chrysalis():
    m = Model('stage1', seed=905)
    b = m.root('core', (0, 24, 0))

    # ---- what ran out of them, and what it took root with
    lobe(b, 'mound', (0, 2.5, 0), 16, (1, .2, 1), meat(DARK, bias=.03), amount=.015, late=1.5)
    rng = np.random.default_rng(12)
    for i in range(9):
        a = 2 * PI * (i + rng.uniform(-.3, .3)) / 9
        o, s = V(np.sin(a), 0, -np.cos(a)), V(np.cos(a), 0, np.sin(a)) * rng.uniform(-4, 4)
        k = rng.uniform(.85, 1.2)
        pipe(b, 'root', [o * 12 + V(0, -4, 0), o * 19 * k + V(0, -2, 0) + s, o * 26 * k + V(0, 1.4, 0) + s * 2], 3.4, 1.3, 3, vessel(MEAT if i % 2 else CLOT), late=2, amount=.1)

    # ---- the skin, gathered at the top like a sack
    sack = b.child('sack', (0, 0, 0)).anim('sway', 'z', 1.4, .041).anim('sway', 'x', 1.0, .033, 1)
    for i, (y, w, h, turn) in enumerate(((-7, 23, 15, 0), (-19, 25, 13, 24), (-30, 23, 13, -14), (-40, 18, 11, 16), (-48, 13, 9, -10), (-54.5, 8, 7, 8))):
        q = sack.child('skin_layer', (0, y, 0), (0, turn, 0)).anim('pulse', 'x', .016, .09, i * .8)
        d = int(round(w * .78))
        q.mid(w, h, d, gathered(i)).mid(d, h - 1, w, gathered(i + 7)).mid(int(w * .9), h + 1, int(w * .9), gathered(i + 3))
    for i in range(6):  # the folds that run up to the knot
        a = i * PI / 3 + .3
        o = V(np.sin(a), 0, -np.cos(a))
        limb(sack, 'fold', [o * 13.2 + V(0, -4, 0), o * 13.6 + V(0, -22, 0), o * 11 + V(0, -38, 0), o * 7 + V(0, -48, 0), o * 2.4 + V(0, -58, 0)], [2.6, 2.4, 2, 1.6], gathered(i))
    knot = sack.child('knot', (0, -59, 0)).anim('sway', 'z', 4, .05)
    knot.mid(7, 5, 7, meat(DARK)).mid(5, 7, 5, vessel(CLOT))
    for i in range(6):
        a = i * PI / 3
        tentacle(knot, (np.sin(a) * 2, -2, -np.cos(a) * 2), (np.sin(a) * .7, -1, -np.cos(a) * .7), 4, 3, 1.8, .6, (13, 0), 9, i, vessel(MEAT), speed=.06)
    for i in range(5):  # cords that hold it upright
        a = i * 2 * PI / 5 + .62
        o = V(np.sin(a), 0, -np.cos(a))
        pipe(b, 'cord', [o * 2.5 + V(0, -58, 0), o * 15 + V(0, -47, 0), o * 23 + V(0, -24, 0), o * 28 + V(0, 1, 0)], 2.0, 1.6, 6, vessel(CLOT if i % 2 else MEAT), late=.6 + i * .3, amount=.22)

    # ---- the three
    for i, a in enumerate((0, 122, 238)):
        side = sack.child('one', (0, 0, 0), (0, a, 0))
        p = side.child('press', (0, -29, -10)).anim('sway', 'pz', 1.0, .047, i * 2.1).anim('sway', 'x', 3, .039, i * 1.7).anim('aggro', 'pz', -5.5)
        p.mid(14, 17, 9, taut(i + 3)).mid(11, 21, 8, taut(i + 6)).box(-9, -9, -2.5, 18, 5, 6, taut(i + 8))
        for x in SIDES:  # ribs that stand out under the skin
            for k in range(4):
                limb(p, 'rib', [(x * 6.6, -3.5 + k * 2.8, -2.5), (x * 5.6, -2.8 + k * 2.8, -5.1), (x * 1.2, -1.6 + k * 2.8, -5.7)], [1.3, 1.1], taut(k))
        if i != 1:
            h = p.child('head', (1.5 if i else -1.0, -12, -4.5), (-16 if i else 14, 9 if i else -12, 14 if i else -9)).anim('sway', 'z', 7, .043, i).anim('sway', 'x', 5, .057, i * 2).anim('aggro', 'x', -9)
            h.mid(10, 12, 8, smothered(i)).box(-3.5, 4, -3.4, 7, 3, 5, taut(i + 9))
            for x in SIDES:  # the skin between the face and the sack
                h.child('web', (x * 4.4, 1, -1), (0, x * 40, x * 4)).box(0 if x > 0 else -8, -5, 0, 8, 11, 1, gathered(i + 12))
        else:  # it was an animal once
            h = p.child('head', (0, -11, -4), (20, 0, -7)).anim('sway', 'z', 6, .037, 2).anim('sway', 'x', 6, .051).anim('aggro', 'x', -10)
            h.mid(9, 9, 8, taut(20)).box(-3, -1.5, -13, 6, 6, 10, taut(21))
            j = h.child('jaw', (0, 4, -3), (16, 0, 0)).anim('aggro', 'x', 14).anim('sway', 'x', 6, .057, 1)
            j.box(-2.5, 0, -9, 5, 2, 9, taut(22))
            fang_row(j, (0, .2, -8.9), (0, 0, 0), 5, 2, 1, up=True)
            for x in SIDES:
                h.child('socket', (x * 3.2, -1.6, -4.1)).box(-1, -1, -.3, 2, 2, 1, lambda f: f.fill(HOLE))
                horn(h, (x * 3.6, -4, 0), (x, -.7, -.2), 11, 2.4, 13, 4, x * 6)  # these have gone through already
        for s, (x, y, turn) in enumerate(((-10.5, -5 if i else 3, 14), (10.5, 5 if i else -8, -16))):  # palms against the skin
            if i == 2 and s == 1:
                continue
            g = side.child('push', (x, -25 + y, -14.5), (-8, -turn * 1.2, 0)).anim('sway', 'pz', 1.3, .061, i * 1.3 + s * 2.4).anim('aggro', 'pz', -5)
            g.child('sleeve', (0, 5, 3), (28, 0, 0)).mid(5, 10, 6, taut(i + s))
            hand(g, (0, 1, -.4), (180, 0, turn), 2.0, taut(i + s + 4), -5, phase=i + s)

    # ---- one arm is out already, and gropes for something to hold on to
    out = sack.child('torn', (11, -34, 9), (0, -128, 0))
    out.mid(9, 11, 3, lambda f: (f.fill(CLOT, bias=.1), f.fill(HOLE, f.edge > 2)))
    for i in range(8):
        a = i * PI / 4
        out.child('flap_', (np.sin(a) * 4.2, np.cos(a) * 5.2, -1.4), (0, 0, -np.degrees(a))).box(-1.5, 0, -.6, 3, 3 + i % 2, 1, taut(i))
    parts = limb(out, 'arm', [(0, 0, 0), (3, 3, -9), (-1, -5, -17)], [3.6, 2.9], lambda j, n: corpse(j + 2, .4), joint=meat(CLOT), hinge=[('sway', 'y', 9, .037), ('sway', 'x', 7, .053, 1), ('aggro', 'x', -12)])
    hand(parts[-1], (0, 8.6, 0), (0, 40, 0), 1.4, corpse(5), 14)

    # ---- the seam where they began to grow together. It opens when they are done.
    seam = sack.child('seam', (0, -13, -15.5))
    seam.child('wound', (0, 0, 1.2)).box(-4, -9, 0, 8, 19, 2, lambda f: (f.fill(CLOT, bias=.05 * f.noise(f.P, 3, 1)), f.fill(HOLE, f.edge > 1)))
    eye(seam, (0, 1, .6), (0, 0, -1), 5, AMBER)
    for x in SIDES:
        l = seam.child('lid_', (x * 4.6, 0, 1), (0, x * 5, 0)).anim('aggro', 'y', x * -34).anim('sway', 'y', x * 3, .05)
        l.box(-4.6 if x > 0 else 0, -10, -1.6, 5, 21, 2, taut(30 + x))
        for k in range(6):  # stitches of bone
            spike(l, (x * -3.6, -8 + k * 3.3, -1.2), (x * -1, .12, -.35), 5, 1.2, 0, 2, .3)
    return m


HIVE['chrysalis'] = [chrysalis]
