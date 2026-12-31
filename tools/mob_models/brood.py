"""The small Hollow. None of them was ever an animal: they are parts of people that learned to live alone.
Everything stands on y = 24 and looks along -z."""
from anatomy import *  # noqa: F401,F403
from anatomy import V, curve, frame_y, unit
from apex import CLOT, DARK, GRISTLE, HOLE, LIPS, MEAT, PALE, VEIL, WAX, bone, bones, corpse, face, hand, rings, singer, wrapped  # noqa: F401
from flesh import *  # noqa: F401,F403
from hive import SLOW, lobe, meat, pipe, vessel  # noqa: F401
from items import AMBER
from rig import Model, aim, euler, to_euler
from voxel import Mat

BROOD = {}
RAW = Mat('#4a1a20 #7c3036 #a94d4a #cf7a68 #e8a88c #f7d2b6', base=.55, noise=.16)
CORD = Mat('#4d5468 #7a8398 #a3abb8 #c6cad0 #e2e2e0 #f4f1ea', base=.55, noise=.14)
NERVE = Mat('#8a7a58 #b8a678 #ddcd9c #f2e6bf #fdf8e2', base=.6, noise=.14)
LUNG = Mat('#3a1420 #64283a #95485a #bd7078 #dba09a #f0c9bc', base=.55, noise=.18)
BILE = Mat('#4c4a0c #7d7a14 #b0a81e #dccf3a #f7ee86', glow=9, base=.55, noise=.2)
BELLY = Mat('#4b3a3e #7a5c5c #a88480 #cdaaa0 #e6cbbb #f6e4d2', base=.58, noise=.12)


def brood(f):
    BROOD[f.__name__] = [f]
    return f


def torn(i=0, base=WAX):
    """The edge of skin that was pulled off something."""
    def paint(f):
        f.fill(base, bias=.07 * f.noise(f.P, 5, 40 + i) + np.where(f.edge == 0, -.1, 0))
        f.fill(RAW, f.noise(f.P, 3, 44 + i) > .1, -.08)
        f.fill(CLOT, f.noise(f.P, 3, 46 + i) > .55)
    return paint


def gut(i=0, mat=RAW):
    """Wet, in folds."""
    def paint(f):
        side = f.name not in ('up', 'down')
        w = np.sin((f.P[..., 1] if not side else f.j) * 1.9 + 1.4 * f.noise(f.P, 5, 60 + i))
        f.fill(mat, bias=.12 * w + .05)
        f.fill(MEAT, w < -.8)
        f.fill(VEIN, np.abs(f.noise(f.P, 6, 62 + i)) < .05, .05)
    return paint


def window(mat=BILE, wall=RAW, i=0, open_=.18):
    """A wall so thin that one can see what is inside."""
    def paint(f):
        c = 1 - np.clip(f.edge / max(1, min(f.w, f.h) / 2), 0, 1)
        n = f.noise(f.P, 5, 70 + i)
        f.fill(wall, bias=.1 * n + .12 * c - .05)
        f.fill(mat, (c < .62) & (n > -open_ * 2), .1 - .3 * c)
        f.fill(MEAT, np.abs(f.noise(f.P, 5.5, 74 + i)) < .07)
    return paint


# ================================================================ 2: the one that jumps at faces
@brood
def hugger():
    """A face that came off, and runs on the fingers that tore it off. The eyes are still in it."""
    m = Model('stage1', seed=1301)
    b = m.root('body', (0, 15.5, 0)).anim('sway', 'x', 3, .07).anim('walk', 'z', 4, .6662)
    h = b.child('mask', (0, 0, -1), (-24, 0, 0)).anim('look', 'x', .4).anim('attack', 'x', -34).anim('sway', 'z', 3, .043)

    def features(f):
        torn(1)(f) if f.name != 'north' else f.fill(WAX, bias=.05 * f.noise(f.P, 6, 40) + .02)
        if f.name != 'north':
            return
        x, y = np.abs(f.i - (f.w - 1) / 2) / (f.w / 2), f.j / f.h
        f.fill(WAX, (np.abs(x - .5) < .4) & (y > .52) & (y < .72), -.2)  # cheeks that have nothing behind them
        f.fill(NECRO, ((x - .48) / .36) ** 2 + ((y - .36) / .16) ** 2 < 1, .1)
        f.fill(LIPS, (x < .42) & (np.abs(y - .82) < .09), .05)
        f.fill(HOLE, (x < .34) & (np.abs(y - .83) < .035))
        f.fill(RAW, f.edge == 0)
        f.fill(CLOT, (f.edge == 0) & (f.noise(f.P, 2, 3) > .1))
    h.mid(12, 14, 2, features).mid(10, 16, 2, features)
    h.child('nose', (0, .6, -1.2), (-12, 0, 0)).box(-1.2, -3, -1.6, 2, 5, 2, lambda f: f.fill(WAX, bias=.08 - .1 * (f.name == 'down')))
    for x in SIDES:  # they never close
        eye(h, (x * 2.9, -2.3, -1.1), (x * -.05, .08, -1), 3, AMBER, lid_skin=torn(3))
        h.child('brow', (x * 3, -4.6, -1.2), (0, 0, x * -15)).anim('aggro', 'z', x * 20).box(-2.5, -.6, -.6, 5, 1, 1, torn(4))
        h.child('ear', (x * 6.2, -.6, .8), (0, x * 24, 0)).box(-.5, -2.2, -.5, 1, 4, 2, torn(5))
    # what is behind a face: a mouth of its own
    b2 = h.child('inside', (0, 0, 1.2))
    b2.mid(9, 11, 2, meat(CLOT, bias=.05)).mid(6, 7, 3, vessel(MEAT))
    ring(b2, (0, 1.5, 1.4), 2.4, 8, 0, None, each=lambda q, i, p, o: spike(q, p, (o[0] * -.45, o[1] * -.45, 1), 3, 1, 0, 2, .4), name='suck')
    for i in range(6):  # hair that came along
        x = (i - 2.5) / 2.5
        h.child('hair', (x * 4.6, -7.4, .4), (30 + 6 * (i % 2), 0, x * -16)).anim('sway', 'x', 8, .06, i).box(-1, 0, 0, 2, 9 + 2 * (i % 3), 0, membrane(DARK, .25))
    # eight fingers
    for x in SIDES:
        for i in range(4):
            z = -4.2 + i * 2.9
            far = (13, 15.5, 15.5, 13)[i]
            fz = (-10, -4.4, 3.6, 10.5)[i]
            p = [(x * 5, .5, z * .8), (x * far * .52, -7.6 - (i in (1, 2)) * 1.6, z + fz * .22), (x * far * .86, -2.0, z + fz * .6), (x * far, 8.5, z + fz * .8)]
            k = limb(b, 'leg', p, [2.3, 1.9, 1.6], lambda j, n: corpse(i + j, .2), joint=corpse(i + 4, .5),
                     hinge=[('walk', 'y', 24, .6662, PI * (i % 2) + (0 if x > 0 else PI)), ('step', 'z', -x * 12, .3331, (PI * (i % 2) + (0 if x > 0 else PI)) / 2), ('sway', 'z', x * 2, .06, i)])
            L = np.linalg.norm(V(*p[3]) - V(*p[2]))
            k[-1].child('nail', (0, L - 2.6, -1.1)).box(-.6, 0, 0, 1, 3, 1, bone(.4, 1, .1))
    # the spine came along, down to the last bone
    P = curve([(0, 1.5, 2.5), (0, -1, 9), (0, -6, 15), (0, -13.5, 16.5), (0, -18, 11.5), (0, -17, 6.5)], 9)
    parts = limb(b, 'tail', P, [2.6 - .17 * i for i in range(9)], bones(.35), sway=6, speed=.07, hinge=[('attack', 'x', 26), ('aggro', 'x', 8)])
    for i, q in enumerate(parts[1:-1]):
        q.child('thorn', (0, 1.6, 1.2), (52, 0, 0)).box(-.5, 0, -.5, 1, 3, 1, bone(0, 1, .3))
        for x in SIDES:
            q.child('wing_', (x * .9, 1.6, 0), (0, 0, x * -70)).box(-.5, 0, -.5, 1, 2, 1, bone(0, 1, .4))
    spike(parts[-1], (0, 1.6, 0), (0, 1, .25), 7, 1.8, 10, 3, .2)
    return m


# ================================================================ 3: the one below the floor
@brood
def burrower():
    """A backbone that digs. Every rib has become an arm, and every arm ends in a hand with broken nails."""
    m = Model('stage1', seed=1302)
    b = m.root('body', (0, 17, 0)).anim('sway', 'y', 2, .05)
    n = 9
    P = curve([(0, -5, -15), (0, -1.5, -9), (-2.4, 1.5, -2), (2.4, 2, 8), (-1.5, 2.5, 17), (0, 3.5, 25)], n)
    seg = b
    prev = V(0, 0, 0)
    for i in range(n):
        a, c = P[i], P[i + 1]
        d = c - a
        q = b.child('ring', (a + c) / 2, look(-d)).anim('walk', 'px', 1.8, .3331, -i * .8).anim('sway', 'px', .8, .06, -i * .7)
        w = (8.5, 9.5, 9.5, 9, 8.4, 7.6, 6.6, 5.4, 4)[i]
        L = int(np.ceil(np.linalg.norm(d))) + 1
        q.mid(int(w), int(w * .8), L, gut(i, PALE if i % 2 else BELLY)).mid(int(w * .7), int(w * .98), L - 1, corpse(i, .3))
        back = q.child('vertebra', (0, -w * .5, 0))
        back.mid(3, 2, 4, bone(.3, 1, .3))
        back.child('thorn', (0, -.6, .5), (-38, 0, 0)).box(-.5, -5 + i * .3, -1, 1, 5, 2, bone(1, .1, .3))
        if i < 7:
            for x in SIDES:
                far, up = (12.5 - i * .75) * (1 if i else .84), -3.5 + i * .25
                y0, ground = 1.5, 24 - 17 - (a + c)[1] / 2
                w0 = [(x * w * .42, y0, 0), (x * far * .74, up, -1.6), (x * far, ground - .8, -3.8)]
                arm = limb(q, 'leg', w0, [2.3, 1.8], lambda j, k: corpse(i + j + 2, .25), joint=corpse(i + 7, .5),
                           hinge=[('walk', 'y', x * 26, .6662, i * 1.25 + (0 if x > 0 else PI)), ('step', 'z', -x * 13, .3331, (i * 1.25 + (0 if x > 0 else PI)) / 2), ('sway', 'z', x * 3, .06, i * .8)])
                e = V(*w0[2]) - V(*w0[1])
                R = euler(*aim(e))
                hand(arm[-1], (0, np.linalg.norm(e) - .4, 0), to_euler(R.T @ frame_y_matrix(V(x * .35, .45, -1), V(1, 0, 0))), .8, corpse(i), 16, phase=i)
    # a mouth that is all throat: rings of teeth that turn against each other
    h = b.child('head', P[0] + V(0, 0, -1), (-14, 0, 0)).anim('look', 'x', .4).anim('sway', 'x', 7, .05).anim('sway', 'y', 8, .037, 1).anim('attack', 'x', 16)
    h.mid(11, 11, 5, gut(3, RAW)).mid(9, 13, 4, torn(6, PALE)).mid(13, 9, 4, torn(7, PALE))
    h.child('throat', (0, 0, -2.6)).mid(8, 8, 1, maw)
    for k, (r, c, l, z) in enumerate(((5.2, 12, 4.4, -2.6), (3.6, 9, 3.2, -2.2), (2.0, 6, 2.2, -1.8))):
        q = h.child('teeth_', (0, 0, z)).anim('sway', 'z', (14, -20, 26)[k], .045, k)
        for i in range(c):
            a = 2 * PI * i / c
            o = V(np.sin(a), -np.cos(a), 0)
            spike(q, o * r, (o[0] * -.35, o[1] * -.35, -1), l, 1.5 - .25 * k, 12, 2, .4)
    for i in range(6):  # lips with nails in them
        a = 2 * PI * (i + .5) / 6
        o = V(np.sin(a), -np.cos(a), 0)
        f = h.child('lip', o * 5.6 + V(0, 0, -1.6), (0, 0, np.degrees(a))).child('lip', (0, 0, 0), (38, 0, 0)).anim('attack', 'x', -44).anim('aggro', 'x', -16).anim('sway', 'x', 6, .06, i)
        f.box(-2, -6.5, -1, 4, 7, 2, torn(i, RAW))
        spike(f, (0, -6, -.6), (0, -.75, -.7), 4, 1.5, 14, 2, .3)
    # it still has a tail bone
    t = b.child('tail', P[-1]).anim('sway', 'y', 9, .06)
    spike(t, (0, 0, 0), (0, .12, 1), 9, 2.4, -6, 3, .2)
    return m


def upright(pts, rot=(0, 0, 0)):
    """The turn for a part on the last piece of a limb through `pts`, so that it faces forward and its y points down again."""
    d = V(*pts[-1]) - V(*pts[-2])
    return to_euler(euler(*aim(d)).T @ euler(*rot))


def frame_y_matrix(y, x):
    return euler(*frame_y(y, x))


# ================================================================ 4: the one in the air
@brood
def flyer():
    """A chest that opened, and flies with its ribs. The lungs still breathe between them."""
    m = Model('stage1', seed=1303)
    b = m.root('body', (0, 6, 0)).anim('sway', 'py', 1.6, .09).anim('sway', 'x', 4, .05)
    # the backbone carries everything
    P = curve([(0, -5, -7), (0, -2.5, -1), (0, 0, 6), (0, 5, 13), (0, 12, 17), (0, 20, 16), (0, 26, 19)], 11)
    parts = limb(b, 'tail', P, [3.4 - .2 * i for i in range(11)], bones(.35), sway=4, speed=.06, joint=meat(CLOT))
    for i, q in enumerate(parts[1:]):
        q.child('thorn', (0, 1.8, -1.4), (-56, 0, 0)).box(-.5, 0, -.5, 1, 4 - i // 4, 1, bone(0, 1, .3))
        if i > 5:
            for x in SIDES:
                tentacle(q, (x * .8, 1, 0), (x * .9, .8, .1), 3, 3, .9, .5, (8, x * 6), 10, i + x, solid(NERVE), speed=.07)
    # ribs, five on each side, with the skin of the back between them
    for x in SIDES:
        w = b.child('wing', (x * 1.6, -2, 0)).anim('sway', 'z', x * 22, .24).anim('attack', 'z', x * -30).anim('aggro', 'z', x * -6)
        ends = [V(x * 13, -13, -8), V(x * 21, -9, -4.5), V(x * 25, -3, 1.5), V(x * 23, 3.5, 7), V(x * 16, 8, 11)]
        roots = [V(0, -1.6, -6), V(0, -.8, -3.4), V(0, 0, -.6), V(0, .8, 2.4), V(0, 1.8, 5.2)]
        curves = []
        for i, (r, e) in enumerate(zip(roots, ends)):
            c = curve([r, r * .5 + e * .5 + V(0, -5.5 + i * .6, 0), e], 4)
            curves.append(c)
            limb(w, 'rib', c, [2.2, 1.9, 1.5, 1.1], bones(.3), hinge=[('sway', 'z', x * (2 + i), .24, -.5 - i * .25)])
        for i in range(4):
            for k in range(1, 4):
                p, q_, r, s = curves[i][k], curves[i][k + 1], curves[i + 1][k + 1], curves[i + 1][k]
                mid0, mid1 = (p + s) / 2, (q_ + r) / 2
                along, across = mid1 - mid0, (s - p + r - q_) / 2
                W, L = max(2, int(round(np.linalg.norm(across) * 1.02))), max(2, int(round(np.linalg.norm(along) * 1.1)))
                w.child('skin', mid0, frame_y(along, across)).anim('sway', 'z', x * (2 + i), .24, -.6 - i * .25).box(-W / 2, 0, 0, W, L, 0, membrane(LUNG if k < 3 else FLESH, .1 + .14 * (k == 3) * (i % 2 + 1)))
    # the lungs hang between them and fill
    for x in SIDES:
        l = b.child('lung', (x * 4.4, 3.4, -.6), (8, 0, x * -9)).anim('pulse', 'x', .13, .12, 0 if x > 0 else .5)
        for y, w, h, d in ((-3.4, 5, 4, 6), (0, 7, 5, 8), (4, 7, 5, 9), (7.6, 5, 3, 6)):
            l.child('lobe', (0, y, 0)).mid(w, h, d, gut(int(y) + 5, LUNG)).mid(w - 2, h + 1, d - 2, window(LUNG, LUNG, 3))
    c = b.child('heart_', (0, 3, -4)).anim('beat', 'x', .16, 2 * PI / 26)
    c.mid(4, 5, 4, meat(CLOT)).mid(3, 6, 3, vessel(MEAT))
    # the windpipe is its neck, and the voice box its head
    N = curve([(0, -4, -6.5), (0, -8, -11), (0, -8.5, -17), (0, -4.5, -21)], 6)
    k = limb(b, 'neck', N, [3.6, 3.4, 3.2, 3.0, 3.0, 3.2], rings_(), sway=6, speed=.07, joint=rings_(), hinge=[('attack', 'x', -12)])
    h = k[-1].child('head', (0, 3.4, 0), (-62, 0, 0)).anim('look', 'x', .4)
    h.mid(7, 6, 6, lambda f: (f.fill(GRISTLE, bias=.1 * f.noise(f.P, 4, 3)), f.fill(CLOT, f.noise(f.P, 3, 4) > .5))).box(-4.5, -4.5, -2, 9, 3, 6, solid(GRISTLE, .05))
    eye(h, (0, -.8, -3.2), (0, .1, -1), 5, AMBER, lid_skin=meat(CLOT))
    for x in SIDES:
        j = h.child('jaw', (x * 2.2, 2.6, -1), (24, x * -10, x * -24)).anim('sway', 'x', 6, .06, x).anim('attack', 'x', -30).anim('aggro', 'x', 14)
        j.box(-1.2, -.5, -8, 2, 2, 9, bone(.2, 1, .3))
        fang_row(j, (x * -.6, -.4, -7.9), (0, 90, 0), 7, 2, 1, up=True)
        spike(j, (0, .4, -7.6), (x * -.35, -.5, -1), 5, 1.5, 14, 2, .2)
    return m


def rings_():
    def paint(f):
        f.fill(GRISTLE, bias=.14 + .06 * f.noise(f.P, 5, 1))
        f.fill(CLOT, f.j % 3 == 2, -.05)
        f.fill(MEAT, (f.name == 'south') & (f.j % 3 != 2) & (np.abs(f.i - (f.w - 1) / 2) < 1), .1)
    return paint


# ================================================================ 5: the one that spits
@brood
def spitter():
    """A stomach. It walks on its own bowels, and what it has not digested yet it throws up at you."""
    m = Model('stage1', seed=1304)
    b = m.root('body', (0, 8, 1)).anim('sway', 'z', 4, .05).anim('sway', 'x', 3, .037, 1).anim('walk', 'z', 5, .3331)
    s = b.child('bag', (0, 0, 0), (0, 0, 14)).anim('pulse', 'x', .045, .08)
    for i, (x, y, w, h, d) in enumerate(((0, -7, 9, 5, 9), (-.5, -2.5, 13, 6, 12), (.5, 2.5, 15, 6, 13), (2.5, 7, 13, 4, 11))):
        q = s.child('fold', (x, y, 0)).anim('sway', 'px', .7, .08, i * .9)
        q.mid(w, h, d - 2, window(BILE, RAW, i, .06 + .1 * i)).mid(w - 3, h + 1, d, gut(i))
    for k, (x, y, z) in enumerate(((-4, -1, -5.6), (4.6, 4, -5.4), (-1, 5.6, -5.8))):  # what it ate looks out
        h = s.child('press', (x, y, z), (0, 0, (-24, 18, 4)[k])).anim('sway', 'pz', .8, .061, k * 2).anim('sway', 'z', 5, .047, k)
        h.mid(5, 6, 2, lambda f: eaten(f, k))
    # the gullet: it lifts it like a cannon
    N = curve([(-2.5, -8.5, -1), (-3, -14, 1.5), (-1, -20, .5), (0, -22.5, -5.5), (0, -20.5, -11)], 7)
    p = limb(b, 'neck', N, [6, 5.4, 5, 4.8, 4.8, 5.2, 6], lambda j, n: gut(j), sway=4, speed=.06, joint=gut(8), hinge=[('attack', 'x', -20), ('aggro', 'x', -8)])
    for i in range(1, 7):
        p[i].child('ring', (0, 2, 0)).anim('beat', 'x', .13, 2 * PI / 44, -i * .55).mid(7 if i < 6 else 8, 2, 7 if i < 6 else 8, vessel(MEAT))
    h = p[-1].child('mouth', (0, 5, 0), aim_down(0)).anim('look', 'x', .3)
    h.mid(10, 10, 3, gut(4, LIPS)).mid(8, 12, 3, gut(5, LIPS)).mid(12, 8, 3, gut(6, LIPS))
    h.child('hole', (0, 0, -1.4)).mid(7, 7, 1, lambda f: (f.fill(BILE, bias=.2 - .12 * np.hypot(f.i - 3, f.j - 3) / 3), f.fill(HOLE, np.hypot(f.i - 3, f.j - 3) < 2)))
    for i in range(10):
        a = 2 * PI * i / 10
        o = V(np.sin(a), -np.cos(a), 0)
        spike(h, o * 4.5 + V(0, 0, -1.2), (o[0] * .3, o[1] * .3, -1), 4 + i % 2, 1.4, -10, 2, .45)
    for i, x in enumerate((-2.6, .4, 2.8)):  # it cannot keep it in
        d = h.child('drool', (x, 4.4, -1.6)).anim('sway', 'x', 6, .06, i)
        d.box(-.5, 0, -.5, 1, 4 + 2 * i, 1, solid(BILE, .1))
    # bowels, in loops, that it walks on
    for i, (x, z) in enumerate(((-1, -1), (1, -1), (-1, 1), (1, 1))):
        far = 9.5 if z < 0 else 10.5
        P = curve([(x * 4, 5.5, z * 3), (x * 11, 2.5, z * 5), (x * (far + 3), 8.5, z * 8), (x * far, 14.6, z * 9.5), (x * (far + 3.4), 15, z * 12.5)], 7)
        limb(b, 'leg', P, [4.4, 4.3, 4.1, 3.9, 3.7, 3.4, 3], lambda j, n: gut(j + i * 3), joint=gut(i + 2),
             hinge=[('walk', 'x', 24, .6662, 0 if x * z > 0 else PI), ('step', 'z', -x * 9, .3331, (0 if x * z > 0 else PI) / 2), ('sway', 'z', x * 2.5, .06, i)])
    G = curve([(4, 7, 3), (9, 9, 4), (7.5, 12.5, -2), (-2, 12, -4), (-7.5, 11.5, 0), (-3, 13, 4), (4, 12.5, 5), (3, 15.5, 9.5), (6, 15.6, 15)], 16)
    limb(b, 'bowel', G, [3.6 - .06 * i for i in range(16)], lambda j, n: gut(j), sway=1.5, speed=.07, joint=gut(1))
    return m


def eaten(f, i=0):
    """Somebody's face on the other side of a stomach wall."""
    gut(i)(f)
    if f.name != 'north':
        return
    x, y = np.abs(f.i - (f.w - 1) / 2), f.j
    f.fill(RAW, bias=.3)
    f.fill(MEAT, f.edge == 0)
    f.fill(HOLE, (x == 1) & (y == 2))
    f.fill(HOLE, (x < 1) & (y >= 4) & (y < 6))


def taut(i=0, sick=BILE):
    """Skin blown up until it is thin. What is inside shines through where it is thinnest."""
    def paint(f):
        c = 1 - np.clip(f.edge / max(1, min(f.w, f.h) / 2), 0, 1)
        n = f.noise(f.P, 7, 80 + i)
        f.fill(BELLY, bias=.08 * n + .1 - .22 * c)
        f.fill(sick, (c < .42) & (n > .12) & (f.name != 'north'), -.15)
        f.fill(NECRO, np.abs(f.noise(f.P, 6, 82 + i)) < .055)
        f.fill(RAW, f.noise(f.P, 4, 84 + i) > .74, .05)
    return paint


def brain():
    def paint(f):
        w = np.sin(f.i * 1.7 + 2.2 * f.noise(f.P, 3.5, 90)) * np.sin(f.j * 1.9 + 2.2 * f.noise(f.P, 3.5, 91))
        f.fill(LUNG, bias=.2 + .16 * w)
        f.fill(CLOT, np.abs(w) < .12, -.05)
    return paint


def nerve(i=0):
    def paint(f):
        f.fill(NERVE, bias=.05 + .14 * f.noise(f.P, 3, 95 + i))
        f.fill(CORD, f.noise(f.P, 4, 97 + i) > .5, .05)
    return paint


# ================================================================ 6: the one that must not burst
@brood
def bloater():
    """A skin that was sewn shut and blown up. It walks on its toes, because it nearly floats, and it holds its breath."""
    m = Model('stage1', seed=1305)
    b = m.root('body', (0, 8, 0)).anim('sway', 'z', 6, .05).anim('sway', 'py', 1.4, .07).anim('walk', 'z', 7, .3331)
    s = b.child('bag', (0, 0, 0)).anim('pulse', 'x', .05, .07)
    for w, h, d in ((14, 14, 14), (19, 9, 9), (9, 20, 9), (9, 9, 19), (17, 13, 9), (17, 9, 13), (13, 17.6, 9), (9, 17.6, 13), (13, 9, 17), (9, 13, 17), (15, 11, 15), (11, 16, 15), (15, 16, 11)):
        s.mid(int(w), int(round(h)), int(d), taut(int(w + h)))
    # the face was pulled apart when the skin filled
    for x in SIDES:  # the holes for the eyes run up to the knot
        e = s.child('socket', (x * 3.7, -3.4, -8.75), (-9, x * -12, x * 9)).anim('sway', 'z', 2, .037, x)
        e.box(-1.5, -4.5, -.5, 3, 8, 1, lambda f: f.fill(HOLE)).box(-1, -5.5, -.4, 2, 10, 1, lambda f: f.fill(HOLE))
        e.child('white', (0, 2.2, -.35)).anim('sway', 'py', .5, .05, x).box(-1, -1, -.3, 2, 2, 1, solid(WAX, .25)).box(-.5, -.5, -.45, 1, 1, 1, solid(DARK, -.3))
        for j in range(3):  # and what ran out of them
            e.child('tear', ((j - 1) * 1.0, 3.4, -.3)).box(-.5, 0, 0, 1, 4 + (j * 5) % 4, 0, membrane(CLOT, .2))
        s.child('cheek', (x * 6.7, 2.4, -7.0), (0, x * -34, x * 6)).mid(2, 6, 1, torn(int(x + 2)))
    k = s.child('mouth', (0, 2.6, -9.4)).anim('pulse', 'x', .07, .07, .5)
    k.box(-5, -1, -.2, 10, 2, 1, lambda f: (f.fill(LIPS, bias=.05), f.fill(HOLE, f.j == 1)))
    for i in range(5):  # stitches, and they give
        k.child('stitch', (-4 + 2 * i, 0, -.5), (0, 0, (-14, 10, -6, 16, -10)[i])).box(-.5, -2.5, 0, 1, 5, 1, solid(DARK, .1))
    for i in range(7):  # the seam goes all the way round
        a = np.radians(-62 + i * 34 + 90)
        q = s.child('seam', (.4, -10.6 * np.sin(a) * .98, 9.4 * np.cos(a) * .98), (np.degrees(a) - 90 + 180, 0, 0))
        q.child('stitch', (0, 0, .4), (0, 0, (18, -15)[i % 2])).box(-2.5, -.5, -.5, 5, 1, 1, solid(DARK, .12))
    # tied off at the top with its own hair
    n = s.child('knot', (0, -10.4, 0), (6, 0, 0)).anim('sway', 'x', 6, .05)
    n.mid(5, 3, 5, torn(3)).mid(7, 1, 7, solid(DARK, .15))
    for i in range(8):
        a = 2 * PI * i / 8
        n.child('hair', (np.sin(a) * 1.4, -1.4, np.cos(a) * 1.4), (np.cos(a) * 62 + 180, 0, -np.sin(a) * 62)).anim('sway', 'x', 7, .06, i).box(-1, 0, 0, 2, 8 + i % 3, 0, membrane(DARK, .25))
    # empty arms, and feet that hardly touch the ground
    for x in SIDES:
        A = [(x * 8.6, -2.5, 0), (x * 13, 3.5, .5), (x * 12.2, 10.5, -1.5)]
        a = limb(b, 'arm', A, [2.6, 2.1], lambda j, k_: corpse(j + 2, .22), joint=corpse(5, .4), sway=9, speed=.05, phase=x, hinge=[('walk', 'x', 16, .3331, 0 if x > 0 else PI), ('attack', 'z', x * -38)])
        hand(a[-1], (0, 7, 0), (0, 90, 0), .7, corpse(4), 10, phase=x)
        L = [(x * 3.6, 7.4, 0), (x * 4.4, 11.2, -1.6), (x * 4.1, 14.4, .4)]
        g = limb(b, 'leg', L, [2.6, 2.0], lambda j, k_: corpse(j + 7, .22), joint=corpse(6, .4), hinge=[('walk', 'x', 30, .6662, 0 if x > 0 else PI)])
        g[-1].child('foot', (0, 3.2, 0), (-28, 0, 0)).box(-1.5, 0, -1.6, 3, 2, 2, corpse(8, .3))
    return m


# ================================================================ 7: the one nobody sees
@brood
def stalker():
    """All the nerves of a man, pulled out in one piece. There is so little of it that one looks through it."""
    m = Model('stage1', seed=1306)
    b = m.root('body', (0, 2, 0)).anim('sway', 'z', 3, .031).anim('sway', 'x', 2, .043)
    C = curve([(0, 1, 2), (.6, -5, 3.4), (-.4, -11, 1.6), (0, -16.5, -1.5)], 8)
    cord = limb(b, 'spine', C, [2.2 - .1 * i for i in range(8)], nerve(1), sway=2.4, speed=.04, joint=solid(CORD, .08))
    for i, q in enumerate(cord[2:]):  # fine threads where the ribs would be
        for x in SIDES:
            tentacle(q, (x * .6, 1.6, 0), (x, .7, -.5), 4, 2.6, .9, .5, (14, x * 9), 7, i * .8 + x, nerve(i), speed=.05)
    h = cord[-1].child('head', (0, 3.2, 0), upright(C, (10, 0, 0))).anim('look', 'x', .5).anim('look', 'y', .6)
    h.mid(7, 5, 8, brain(), 0, (0, -1.6, 0)).mid(8, 4, 6, brain(), 0, (0, -1.9, .4)).mid(5, 6, 7, brain(), 0, (0, -1.4, 0))
    for x in SIDES:  # the eyes hang on their nerves
        st = limb(h, 'stalk', [(x * 1.4, -1, -3), (x * 2.6, -.2, -5.6), (x * 2.5, 3.2, -6.4)], [1.1, 1], nerve(3), sway=5, speed=.05, phase=x)
        eye(st[-1].child('ball', (0, 4.4, 0), upright([(x * 2.6, -.2, -5.6), (x * 2.5, 3.2, -6.4)])), (0, 0, 0), (x * .1, .1, -1), 3, AMBER, lid=False)
    for x in SIDES:
        A = curve([(x * .8, -12.5, .6), (x * 5.4, -11.4, .8), (x * 7.4, -2, 2.4), (x * 7, 8, -2.2)], 6)
        a = limb(b, 'arm', A, [1.7, 1.5, 1.4, 1.3, 1.2, 1.1], nerve(2), sway=3.4, speed=.04, phase=x, joint=solid(CORD, .1), hinge=[('walk', 'x', 14, .3331, 0 if x > 0 else PI), ('attack', 'x', -58), ('aggro', 'x', -20)])
        for k in range(5):  # fingers without anything on them
            tentacle(a[-1], (0, 3.4, 0), ((k - 2) * .32, 1, -.16), 4, 3 + (k in (1, 2, 3)), 1, .5, (7, (k - 2) * -5), 6, k + x, nerve(k), speed=.05)
        for k in (2, 4):
            tentacle(a[k], (0, 1, 0), (x * .8, .6, .5), 4, 2.4, .8, .5, (12, x * 8), 8, k + x, nerve(k), speed=.05)
        L = curve([(x * .8, 1, 2), (x * 3.4, 4, 1), (x * 4, 12, -1.4), (x * 3.8, 21.4, 1.2)], 6)
        g = limb(b, 'leg', L, [2, 1.8, 1.6, 1.4, 1.3, 1.2], nerve(4), joint=solid(CORD, .1), sway=1.4, speed=.04, hinge=[('walk', 'x', 24, .6662, 0 if x > 0 else PI)])
        for k in range(3):
            tentacle(g[-1], (0, 2.4, 0), ((k - 1) * .6, .5, -1), 3, 1.8, .9, .5, (4, 0), 4, k + x, nerve(k), speed=.05)
        for k in (2, 3, 5):
            tentacle(g[k], (0, 1.4, 0), (x * .9, .7, .4), 3, 2.6, .8, .5, (10, x * 6), 7, k * 1.4 + x, nerve(k), speed=.05)
    return m


# ================================================================ 8: the one that calls the others
@brood
def screamer():
    """A mouth that opened too far and turned inside out. Everything behind it is lung."""
    m = Model('stage1', seed=1307)
    b = m.root('body', (0, 6, 1)).anim('sway', 'x', 4, .05).anim('sway', 'z', 3, .037, 1)
    h = b.child('horn', (0, -1, -1), (-12, 0, 0)).anim('look', 'x', .4).anim('look', 'y', .4).anim('attack', 'x', -18).anim('aggro', 'x', -8)
    n = 12
    for k, (r0, z0, r1, z1) in enumerate(((3, 4, 4.4, -1), (4.4, -1, 7.2, -5.6), (7.2, -5.6, 11.6, -8.8))):
        for i in range(n):
            a = 2 * PI * i / n
            o = V(np.sin(a), -np.cos(a), 0)
            p, q = o * r0 + V(0, 0, z0), o * r1 + V(0, 0, z1)
            W = int(np.ceil(2 * PI * (r0 + r1) / 2 / n + .8))
            L = np.linalg.norm(q - p)
            t = h.child('throat', (p + q) / 2, frame_y(q - p, (np.cos(a), np.sin(a), 0))).anim('sway', 'x', 2 + k, .06, i * .5)
            t.mid(W, int(round(L + 1)), 1 + (k < 2), gut(i + k, (RAW, LIPS, RAW)[k]) if k < 2 else torn(i, RAW))
    for i in range(n):  # the rim: teeth outside, eyes that are closed in pain between them
        a = 2 * PI * (i + .5) / n
        o = V(np.sin(a), -np.cos(a), 0)
        spike(h, o * 10.8 + V(0, 0, -8.6), (o[0] * .5, o[1] * .5, -1), 4 + 2 * (i % 2), 1.8, 12, 2, .4)
        if i % 3 == 0:
            spike(h, o * 6.6 + V(0, 0, -5.4), (o[0] * -.4, o[1] * -.4, -1), 3, 1.4, 0, 2, .4)
    h.child('hole', (0, 0, 2.4)).mid(6, 6, 1, lambda f: f.fill(HOLE))
    for i in range(3):  # three tongues, because there were three of them
        a = 2 * PI * i / 3 + PI
        tentacle(h, (np.sin(a) * 2.4, -np.cos(a) * 2.4, 1), (np.sin(a) * .2, -np.cos(a) * .2, -1), 5, 3, 2.2, 1, (6 * -np.cos(a), 5 * np.sin(a)), 11, i * 2, flesh(base=LIPS), speed=.07)
    for x in SIDES:
        l = b.child('lung', (x * 5.4, 1, 8), (0, x * 12, x * -10)).anim('pulse', 'x', .13, .1)
        for y, w, k, d in ((-6, 6, 5, 7), (-1.6, 8, 6, 10), (3.4, 8, 6, 10), (7.6, 6, 3, 8)):
            l.child('lobe', (0, y, 0)).mid(w, k, d, gut(int(y) + 9, LUNG)).mid(w - 2, k + 1, d - 2, window(LUNG, LUNG, int(y) + 9))
    limb(b, 'pipe', curve([(0, -1.5, 4), (0, -3.5, 8), (0, 0, 12.5)], 4), [5, 5, 4.6, 4], rings_(), joint=rings_())
    for x, z, ph in ((-1, -1, 0), (1, -1, PI), (0, 1, PI / 2)):  # it stands on three arms
        A = [(x * 3.4, 3.5, 2 + z * 3), (x * 9.5, 5.5, 2 + z * (6 if x else 12)), (x * 11, 16.8, 2 + z * (8 if x else 15))]
        g = limb(b, 'leg', A, [2.8, 2.3], lambda j, k: corpse(j + 3, .24), joint=corpse(6, .5), hinge=[('walk', 'x', 22, .6662, ph), ('step', 'z', -(x or 1) * 9, .3331, ph / 2)])
        d = unit(V(*A[2]) - V(*A[1]))
        R = euler(*aim(d))
        hand(g[-1], (0, np.linalg.norm(V(*A[2]) - V(*A[1])) - .4, 0), to_euler(R.T @ frame_y_matrix(V(x * .4, .4, z if not x else -1), V(1, 0, 0))), .85, corpse(int(x + 4)), 14, phase=ph)
    return m


# ================================================================ 9: the one that mends the others
@brood
def healer():
    """A drip stand made of a backbone. The bags are stomachs, and what is in them is somebody."""
    m = Model('stage1', seed=1308)
    b = m.root('body', (0, 12, 0)).anim('sway', 'z', 3, .043).anim('sway', 'x', 2.4, .031)
    P = curve([(0, 3, 0), (0, -6, 2.2), (0, -16, 1), (0, -25, -1.6), (0, -29.5, -6)], 10)
    sp = limb(b, 'spine', P, [3.2 - .13 * i for i in range(10)], bones(.35), sway=1.8, speed=.04, joint=meat(CLOT))
    for i, q in enumerate(sp[1:]):
        q.child('thorn', (0, 1.6, 1.3), (54, 0, 0)).box(-.5, 0, -.5, 1, 4 - i // 4, 1, bone(0, 1, .3))
    e = sp[-1].child('face', (0, 4.6, 0), upright(P, (16, 0, 0))).anim('look', 'x', .4).anim('look', 'y', .5)  # it needs no more than eyes and a nose for blood
    e.mid(7, 8, 6, face(3)).mid(8, 4, 5, face(4, False), 0, (0, -2.4, .6)).mid(5, 2, 1, lambda f: f.fill(HOLE), 0, (0, 3.1, -2.8))
    fang_row(e, (0, 2.4, -3.4), (0, 0, 0), 5, 2, 1)
    # ribs that carry the bags
    hooks = ((-1, 8, 9.5, 0), (1, 7, 10.5, 1), (-1, 5, 11, 2), (1, 4, 8.5, 3))
    for x, at, far, i in hooks:
        base = P[at]
        R_ = curve([base, base + V(x * far * .6, -3.6, -1), base + V(x * far, 1.2, -2.5)], 4)
        r = limb(b, 'rib', R_, [1.8, 1.6, 1.4, 1.2], bones(.3), sway=1.6, speed=.04, phase=i)
        g = b.child('bag', R_[-1] + V(0, .4, 0)).anim('sway', 'z', 9, .06, i * 1.7).anim('sway', 'x', 6, .047, i)
        g.child('string', (0, 0, 0)).box(-.5, -.5, -.5, 1, 3, 1, vessel(MEAT))
        k = g.child('sack', (0, 6, 0)).anim('beat', 'x', .07, 2 * PI / 40, -i * .8)
        k.mid(5, 8, 4, window(MEAT, LUNG, i, .4)).mid(7, 5, 5, window(MEAT, LUNG, i + 1, .4)).mid(3, 10, 3, gut(i, LUNG))
        # the line that runs out of it, with a needle of bone
        c = V(x * 1.0, 0, -1)
        t = tentacle(k, (0, 4.6, 0), (x * .25, 1, -.35), 7, 3.6, 1.2, 1, (-13, x * -5), 11, i * 1.3, vessel(MEAT), speed=.05)
        spike(t[-1], (0, 3.4, 0), (0, 1, -.2), 6, 1.2, -6, 3, .4)
    # it stands on what is left of the pelvis, on veins as thick as arms
    p = b.child('pelvis', (0, 3.4, 0))
    p.mid(8, 3, 5, bone(.1, .9, .35))
    for x in SIDES:
        p.child('wing_', (x * 4.4, -1.6, .6), (0, x * 24, x * 28)).mid(5, 6, 2, bone(.2, 1, .3))
    for i in range(5):
        a = 2 * PI * i / 5 + .3
        o = V(np.sin(a), 0, -np.cos(a))
        L = curve([o * 2.4 + V(0, 4, 0), o * 8 + V(0, 1.6, 0), o * 11.5 + V(0, 7, 0), o * 13 + V(0, 11.4, 0)], 6)
        limb(b, 'leg', L, [2.8, 2.6, 2.4, 2.1, 1.8, 1.5], vessel(MEAT), joint=vessel(CLOT), hinge=[('walk', 'y', 16 * (1 if o[0] > 0 else -1), .6662, i * 2.5), ('step', 'z', -9 * (1 if o[0] > 0 else -1), .3331, i * 1.25), ('sway', 'z', 2, .05, i)])
    return m


# ================================================================ 10: the one the others hide behind
@brood
def bulwark():
    """Three people who hold a wall in front of them. The wall is their own bones, and they cannot let go of it."""
    m = Model('stage1', seed=1309)
    b = m.root('body', (0, 6, 2)).anim('sway', 'x', 2, .05).anim('walk', 'z', 3, .3331)
    w = b.child('wall', (0, 1, -9), (-8, 0, 0)).anim('sway', 'x', 1.6, .037).anim('attack', 'x', 24).anim('aggro', 'x', 6)
    for row, (y, n, W, H, tilt) in enumerate(((11.5, 3, 11, 13, 6), (2, 4, 9, 13, 10), (-8, 3, 11, 12, 14), (-16, 2, 10, 9, 18))):
        for i in range(n):  # shoulder blades, one over the other like tiles
            x = (i - (n - 1) / 2)
            p = w.child('blade', (x * W * .82, y, -abs(x) * -1.1 - row * .5), (-tilt, x * -9, x * 7 + (4 if i % 2 else -4)))
            p.mid(W, H, 2, bone(.05, .75, .22)).mid(W - 3, H + 2, 1, bone(.2, .95, .3))
            p.child('ridge', (0, -H * .1, -1.4), (0, 0, 62 + 12 * (i % 2))).box(-.5, -H * .42, -.5, 1, int(H * .84), 1, bone(.4, 1, .15))
    for i, (x, y, s, t) in enumerate(((-6, -4.5, 7, -14), (6.6, -1.2, 7, 12), (.2, 7, 8, 4))):  # they look over it, through it
        h = w.child('skull', (x, y, -2.6), (4, x * -2, t)).anim('sway', 'z', 4, .047, i * 1.8)
        h.box(-s / 2, -s * .5, -2, s, s, 4, face(i + 5))
        fang_row(h, (0, s * .5, -1.8), (0, 0, 0), s - 2, 2, 1)
    for x in SIDES:
        for i in range(4):
            spike(w, (x * (14.5 - i * .7), 12 - i * 8, -.6), (x * 1, -.25 - .1 * i, -.55), 7 - i % 2, 2, 8, 3, .25)
    # the ones behind it
    for i, (x, z) in enumerate(((-8, 1), (0, 4.5), (8, 1))):
        T = curve([(x, 5.5, z + 6), (x * .96, -1.5, z + 6.5), (x * .85, -7, z + 1.5)], 4)
        t = limb(b, 'back', T, [7, 7.6, 7.4, 6], lambda j, k: corpse(i * 3 + j, .24), joint=corpse(i + 2, .4), sway=1.4, speed=.05, phase=i)
        for q in t[1:]:
            q.child('thorn', (0, 1, 3.6), (58, 0, 0)).box(-.5, 0, -.5, 1, 3, 1, bone(0, 1, .4))
        hd = b.child('head', V(*T[-1]) + V(0, -.6, -2), (34, 0, x)).anim('sway', 'x', 5, .043, i)
        hd.mid(5, 6, 5, face(i + 9, False))
        for y in SIDES:  # arms grown into the wall
            A = [(x + y * 3.6, -5, z + 1), (x + y * 5, -.5, z - 3.4), (x + y * 3.2, -2.5 + 4 * (i == 1), -6.4)]
            limb(b, 'arm', A, [2.6, 2.2], lambda j, k: corpse(i + j + 4, .26), joint=corpse(i + 6, .5))
            G = [(x + y * 2.2, 6, z + 6), (x + y * 3.4, 9.5, z + .6), (x + y * 3.0, 16.6, z + 5.4)]
            g = limb(b, 'leg', G, [3.4, 2.8], lambda j, k: corpse(i + j + 8, .24), joint=corpse(i + 1, .4), hinge=[('walk', 'x', 20, .6662, (0 if y > 0 else PI) + i * .7)])
            g[-1].child('foot', (0, 8, 0), (-34, 0, 0)).box(-1.5, -1, -3.6, 3, 2, 5, corpse(i + 9, .3))
    return m


# ================================================================ 11: the mother
@brood
def queen():
    """Somebody who was never allowed to stop giving birth. What is behind her is longer than she is, and one sees them move in it."""
    m = Model('stage1', seed=1310)
    b = m.root('body', (0, 4, -4)).anim('sway', 'z', 2, .037).anim('sway', 'x', 2, .05)
    # she
    T = curve([(0, 4, 2), (0, -5, 3), (0, -13, .5), (0, -18, -3)], 5)
    t = limb(b, 'torso', T, [9, 7.4, 8, 9, 6], lambda j, n: corpse(j, .18), joint=corpse(3, .3), sway=1.6, speed=.045)
    for i, q in enumerate(t[1:5]):
        for x in SIDES:
            rib(q, (x * 3.4, 1.4, -1), (x * .8, .1, -1), 3, 3, 1.3, 24, x * -6, 1.5, i)
    N = curve([(0, -18, -3), (0, -22, -3.4), (0, -25, -6)], 3)
    n = limb(b, 'neck', N, [3.6, 3.2, 3.2], corpse(5, .3), sway=3, speed=.045)
    h = n[-1].child('head', (0, 3, 0), upright(N, (8, 0, 0))).anim('look', 'x', .5).anim('look', 'y', .5)
    singer(h, (0, 1.4, 0), (0, 0, 0), 8, 3, .1, hair=False)
    for i in range(7):  # the crown is a pelvis, and it grew
        a = np.radians(-78 + i * 26)
        spike(h, (np.sin(a) * 4, -5.4 - np.cos(a) * 1.4, 1.4), (np.sin(a) * .9, -np.cos(a) - .25, .34), 8 + 4 * (i % 2) + (i == 3) * 4, 2.2, 8 * np.sign(3 - i or 1) * -.6, 3, .2)
    for i in range(5):  # a veil, of herself
        x = (i - 2) / 2
        v = h.child('veil', (x * 4.4, -5, 4.2), (12, 0, x * -10)).anim('sway', 'x', 5, .05, i)
        v.box(-2, 0, 0, 4, 12, 0, membrane(WAX, .14)).child('veil', (0, 12, 0), (6, 0, 0)).anim('sway', 'x', 6, .05, i - .8).box(-2, 0, 0, 4, 9 + 3 * (i % 2), 0, membrane(WAX, .32))
    for x in SIDES:
        for i, (y, far, up) in enumerate(((-15, 12, -6), (-10, 10.5, 3))):
            A = [(x * 4.6, y, .5), (x * far, y + 6 + up * .3, 1 - i), (x * (far - 3.5), y + up + 5, -10 + i * 2)]
            a = limb(b, 'arm', A, [2.8, 2.2], lambda j, k: corpse(i + j + 6, .22), joint=corpse(7, .4), sway=4, speed=.05, phase=i + x, hinge=[('attack', 'x', -26), ('aggro', 'x', -10)])
            hand(a[-1], (0, np.linalg.norm(V(*A[2]) - V(*A[1])) - .3, 0), (0, x * 60, 0), 1.0, corpse(i + 2), 12, attack=22, phase=i)
    # the rest of her
    G = curve([(0, 4, 2), (0, 5, 10), (0, 3, 20), (0, 5, 31), (0, 9, 40)], 7)
    W = (11, 16, 20, 21, 19, 14, 8)
    for i in range(7):
        a, c = G[i], G[i + 1]
        L = int(np.ceil(np.linalg.norm(c - a))) + 1
        q = b.child('egg_sac', (a + c) / 2, look(-(c - a))).anim('pulse', 'x', .035, .06, -i * .9).anim('sway', 'px', .9, .05, -i * .7)
        q.mid(W[i], int(W[i] * .72), L, window(AMBER, LUNG, i, .3)).mid(int(W[i] * .74), int(W[i] * .94), L - 1, window(AMBER, LUNG, i + 5, .3)).mid(int(W[i] * .9), int(W[i] * .86), L - 3, gut(i, LUNG))
        if 0 < i < 6:  # one sees them
            for x in SIDES:
                g = q.child('egg', (x * W[i] * .46, -1.5 + 3 * (i % 2), 0)).anim('sway', 'py', 1.4, .061, i * 2 + x).anim('pulse', 'x', .09, .08, i + x)
                g.mid(4, 5, 4, window(AMBER, BELLY, i, .5)).mid(3, 6, 3, taut(i, AMBER))
    e = b.child('birth', G[-1] + V(0, .6, .6), (24, 0, 0)).anim('pulse', 'x', .1, .09)
    e.mid(8, 8, 3, gut(4, LIPS)).child('hole', (0, 0, 1.4)).mid(5, 5, 1, lambda f: f.fill(HOLE))
    ring(e, (0, 0, 1.6), 3.4, 8, 0, None, each=lambda q, i, p, o: tentacle(q, p, (o[0] * .5, o[1] * .5, 1), 3, 2.4, 1.2, .7, (0, 0), 12, i, flesh(base=LIPS)), name='rim')
    # and what has to carry it
    for x in SIDES:
        for i in range(5):
            z = 3 + i * 7.6
            w0 = np.interp(z, (0, 12, 20, 34), (4, 8, 9.5, 7))
            A = [(x * w0, 7, z), (x * (w0 + 9), 1.5, z - 2 + i), (x * (w0 + 12), 19.2, z - 5 + 2.4 * i)]
            ph = i * 1.25 + (0 if x > 0 else PI)
            g = limb(b, 'leg', A, [3.4, 2.7], lambda j, k: corpse(i + j + 1, .24), joint=corpse(i + 4, .5), hinge=[('walk', 'y', x * 17, .6662, ph), ('step', 'z', -x * 9, .3331, ph / 2), ('sway', 'z', x * 1.6, .05, i)])
            d = unit(V(*A[2]) - V(*A[1]))
            hand(g[-1], (0, np.linalg.norm(V(*A[2]) - V(*A[1])) - .5, 0), to_euler(euler(*aim(d)).T @ frame_y_matrix(V(x * .7, .4, -.8), V(1, 0, .8))), 1.0, corpse(i), 14, phase=i)
    return m


# ================================================================ 12: what grows out of a hive
@brood
def tendril():
    """An arm that holds an arm that holds an arm. It feels for you, and the last hand has an eye in it."""
    m = Model('stage1', seed=1311)
    b = m.root('body', (0, 24, 0))
    for i in range(9):  # where it broke through
        a = 2 * PI * i / 9
        o = V(np.sin(a), 0, -np.cos(a))
        b.child('lip', o * 5.4 + V(0, 1, 0), (-np.cos(a) * -28, 0, -np.sin(a) * -28)).anim('sway', 'x', 3, .05, i).box(-2.5, -6 - i % 3, -1, 5, 8 + i % 3, 2, gut(i, RAW))
        if i % 2:
            spike(b, o * 6.6, (o[0], -.8, o[2]), 7, 2, 12, 3, .3)
    b.child('pit', (0, -1.4, 0)).mid(9, 3, 9, meat(CLOT))
    q, L = b.child('root', (0, -1, 0), (180, 0, 0)), 0
    n = 5
    for i in range(n):  # stump, elbow, forearm, wrist, and a hand round the next stump
        k = 1.5 - .16 * i
        skin, sore = corpse(i * 5, .10), torn(i, PALE)
        q = q.child('tail', (0, L, 0), ((-10, 16, -22, 18, 12)[i], (0, 70, 50, -60, 40)[i], (12, -20, 22, -18, 10)[i])).anim('sway', 'x', 4 + i, .05, -i * .8).anim('sway', 'z', 5 + i, .037, -i * .7).anim('attack', 'x', (0, 16, 24, 28, 24)[i])
        w = lambda u: max(2, int(round(u * k)))  # noqa: B023
        q.box(-w(5) / 2, -w(3), -w(5) / 2, w(5), w(7), w(5), sore)  # torn off above the elbow
        q.child('bone', (0, -w(3), 0)).box(-w(1.6) / 2, -w(2), -w(1.6) / 2, w(1.6), w(2.4), w(1.6), bone(.1, .9, .5))
        a = q.child('forearm', (0, w(4), 0), ((26, -24, 28, -22, 20)[i], 0, 0)).anim('sway', 'x', 3, .05, -i * .8 - .4)
        a.mid(w(5), w(4), w(5), skin)
        a.box(-w(4.6) / 2, 0, -w(4) / 2, w(4.6), w(5), w(4), skin).box(-w(3.6) / 2, w(4.6), -w(3) / 2, w(3.6), w(5.4), w(3), skin)
        up = w(9.6)
        if i < n - 1:
            h = a.child('palm', (0, up, 0))
            h.box(-w(5.6) / 2, 0, w(1.6), w(5.6), w(5), w(1.8), skin)  # the back of the hand lies against the next one
            for j in range(4):
                for x, turn in ((1, 1),):
                    f = h.child('finger', (w(2.6), w(.8) + j * w(1.35), w(2.2)), (0, 0, 0)).anim('sway', 'y', 2, .06, j + i)
                    d = max(1, int(round(1.15 * k)))
                    f.box(-.5, -d / 2, -w(5.6), d, d, w(6.4), skin)  # round the side
                    f.child('finger', (.2, 0, -w(5.4)), (0, 8, 0)).box(-w(4.4), -d / 2, -d / 2, w(4.6), d, d, bone(.1, 1, .35))  # and across the front
            t = h.child('thumb', (-w(2.8), w(1.6), w(2)), (0, 0, 14))
            t.box(-.5, -w(.7), -w(5.2), w(1.2), w(1.4), w(5.6), skin)
            q, L = a, up + w(3.4)
        else:
            h = hand(a, (0, up, 0), (0, 0, 0), 2.2, corpse(3, .1), 14, attack=26)
            eye(h, (0, 3.8, -1.8), (0, 0, -1), 5, AMBER, lid_skin=torn(2))
            for f in [f for f in h.children if f.name.startswith('finger')]:  # claws, at the ends of the fingers
                end = f.children[0]
                spike(end, (0, end.boxes[0].d[1] - 1, 0), (0, 1, -.25), 5, 1.8, 12, 2, .3)
    return m


# ================================================================ the ones that grow round a hive
def upright_(part, tilt=0):
    """The turn that makes something look along -z again, whatever it hangs on. `tilt` lowers the head."""
    return to_euler(part.world()[:3, :3].T @ euler(tilt, 0, 0))


@brood
def sunface():
    """A sunflower. The petals are fingers, the seeds are teeth, and it never turns to the sun."""
    m = Model('stage1', seed=1321)
    b = m.root('body', (0, 24, 0))
    for i in range(7):  # it holds on to the ground
        a = 2 * PI * i / 7 + .3
        o = V(np.sin(a), 0, -np.cos(a))
        limb(b, 'grip', curve([o * 1.2 + V(0, -4, 0), o * 4.5 + V(0, -4.6, 0), o * (8 + i % 3), o * (9.5 + i % 3) + V(0, 1.5, 0)], 4), [2.4, 2, 1.7, 1.3], lambda j, n: corpse(i + j, .2) if j < 3 else bone(.1, 1, .5))
    S = curve([(0, 1, 0), (1.6, -9, 1.5), (-1.4, -20, 2.6), (.8, -31, 1.8), (0, -38, -1.4)], 9)
    # The names of the parts matter: the game swings a 'root' or a 'stalk' like a tentacle, see Limb.java
    p = limb(b, 'column', S, [4.4, 4.1, 3.9, 3.7, 3.5, 3.4, 3.3, 3.3, 3.2], lambda j, n: gut(j) if j % 3 == 1 else vessel(MEAT), sway=1.3, speed=.035, joint=vessel(MEAT), hinge=[('attack', 'x', -5)])
    for k, (j, x) in enumerate(((3, 1), (5, -1))):  # two leaves of skin, with the hand still at the end
        q = p[j].child('leaf', (x * 1.5, 1, 0), (0, x * -20, x * -58)).anim('sway', 'z', 5, .04, k * 2)
        q.box(-2.5, 0, 0, 5, 9, 0, membrane(PALE, .06))
        r = q.child('leaf', (0, 8.8, 0), (14, 0, x * -26)).anim('sway', 'z', 6, .04, k * 2 - .8)
        r.box(-3.5, 0, 0, 7, 7, 0, membrane(PALE, .1))
        hand(r, (0, 5.5, 0), (8, 0, 0), .8, corpse(k + 3, .14), 16, phase=k)
    h = p[-1].child('neck', (0, 5, 0), upright_(p[-1], 8)).anim('look', 'x', .8).anim('aggro', 'x', -7).anim('sway', 'z', 4, .031)
    h.mid(9, 9, 3, torn(1), at=(0, 0, 2.6)).mid(6, 6, 3, gut(2), at=(0, 0, 4.4))
    for ring_, (n, r, l, w, out) in enumerate(((15, 6.4, 10, 2, 16), (15, 5.8, 7, 2, -12))):  # fingers, two rows of them
        for i in range(n):
            a = 2 * PI * (i + .5 * ring_) / n
            f = h.child('ray', (np.sin(a) * r, -np.cos(a) * r, 1.2 - 1.2 * ring_), (0, 0, np.degrees(a) + 180))
            g = f.child('finger', (0, 0, 0), (out, 0, 0)).anim('sway', 'x', 4, .05, i * 1.7 + ring_).anim('aggro', 'x', 14 - 8 * ring_).anim('attack', 'x', -34)
            e = l - (i * 5) % 3
            g.box(-w / 2, 0, -w / 2, w, int(round(e * .55)), w, corpse(i + 9 * ring_, .06))
            g.child('finger', (0, e * .52, 0), (-20, 0, 0)).anim('sway', 'x', 6, .05, i * 1.7 - .6).anim('attack', 'x', -18).box(-w / 2, 0, -w / 2, w, int(round(e * .5)), w, bone(.12, 1, .42), -.15)
    h.box(-6, -7, -1.5, 12, 14, 4, face(3)).box(-7, -5, -1.2, 14, 10, 3, face(4, False))
    for x in SIDES:  # nothing is left in its eyes but a point that follows you
        e = h.child('socket', (x * 3, -2.8, -1.6), (0, 0, x * 8))
        e.mid(4, 4, 1, lambda f: f.fill(HOLE)).mid(3, 6, 1, lambda f: f.fill(HOLE))
        e.child('white', (0, .3, -.4)).anim('sway', 'px', .5, .031).anim('sway', 'py', .4, .043, 1).mid(1, 1, 1, solid(WAX, .3))
        for j in range(2):
            e.child('tear', (x * (j - .6) * 1.1, 2.6, -.4)).box(-.5, 0, 0, 1, 5 - 2 * j, 0, membrane(CLOT, .1))
    q = h.child('mouth', (0, 2.6, -1.7)).anim('pulse', 'x', .05, .05)
    q.mid(8, 7, 1, lambda f: f.fill(HOLE)).mid(6, 9, 1, lambda f: f.fill(HOLE))
    for r, n, l in ((4.2, 11, 3),):  # teeth all the way round, like seeds
        for i in range(n):
            a = 2 * PI * i / n
            spike(q, (np.sin(a) * r, -np.cos(a) * r * 1.05, -.5), (-np.sin(a) * .9, np.cos(a) * .9, -.55), l, 1.4, 0, 1, .2)
    return m


@brood
def ribtrap():
    """A chest that was opened, and grows. Both halves lie flat on the ground until somebody stands on the heart."""
    m = Model('stage1', seed=1322)
    b = m.root('body', (0, 24, 0))
    b.child('bed', (0, -.6, 0)).mid(9, 3, 26, gut(0)).mid(12, 2, 20, torn(2, MEAT)).mid(7, 3, 30, gut(1))
    for i in range(9):  # the spine is below, and shows
        b.child('knuckle', (0, -2.2, -13.2 + 3.3 * i), ((i * 37) % 13 - 6, 0, 0)).mid(3, 2, 2, bone(.4, .9, .3))
    h = lobe(b, 'heart', (0, -4, .5), 3.4, (1, .85, 1.25), meat(CLOT), late=.2, amount=.12)
    for k, (x, z) in enumerate(((1, -1), (-1, -1), (1, 1), (-1, 1))):
        limb(h, 'vessel', curve([(x * 1.5, 0, z * 2.5), (x * 3.4, 1.5, z * 5.5), (x * 1.6, 3, z * 9)], 4), [1.5, 1.3, 1.1, 1], vessel(CLOT))
    for x in SIDES:
        s = b.child('half', (x * 2.6, -1.4, 0)).anim('aggro', 'z', x * -78).anim('attack', 'z', x * 12).anim('sway', 'z', 1.5, .04, x)
        lo = 0 if x > 0 else -17
        s.box(lo, -1, -11, 17, 1, 22, gut(3 + int(x), LUNG)).box(lo + (0 if x > 0 else 4), -.7, -14, 13, 1, 28, torn(4))
        for i in range(7):
            z = -12.6 + 4.2 * i
            k = 1 - .05 * abs(i - 3)
            R = curve([(0, -1.2, z), (x * 9 * k, -3.2, z * 1.05), (x * 18 * k, -3.6, z * 1.03), (x * 25 * k, -8, z * .92), (x * 27 * k, -14, z * .8)], 6)
            limb(s, 'rib', R, [2.6, 2.4, 2.2, 1.9, 1.6, 1.1], bones(.24), sway=.6, speed=.04, phase=i)
        for i in range(5):  # hair that feels steps, like that of a flytrap
            s.child('hair', (x * (5 + (i * 7) % 9), -1, -9 + 4.5 * i), (180 + 12 * (i % 3 - 1), 0, x * 9)).anim('sway', 'x', 7, .05, i).box(-.5, 0, 0, 1, 5 + i % 3, 0, membrane(DARK, .1))
    return m


@brood
def lungbloom():
    """Two lungs that went on breathing. What they breathe out is not air."""
    m = Model('stage1', seed=1323)
    b = m.root('body', (0, 24, 0))
    for i in range(6):
        a = 2 * PI * i / 6 + .5
        o = V(np.sin(a), 0, -np.cos(a))
        limb(b, 'grip', curve([o + V(0, -3, 0), o * 5 + V(0, -3.4, 0), o * (9 + i % 2 * 2) + V(0, .8, 0)], 3), [2.6, 2.1, 1.5], lambda j, n: gut(i + j))
    p = limb(b, 'pipe', curve([(0, 1, 0), (-.8, -9, 1), (.8, -20, 1.6), (0, -29, -.4)], 8), [4.6, 4.4, 4.2, 4, 4, 4, 4.2, 4.6], rings(), sway=1.2, speed=.035, joint=vessel(GRISTLE), hinge=[('attack', 'x', 5)])
    for x in SIDES:  # a lung on each side
        c = p[4].child('bronchus', (x * 1.6, 1.6, 0), (0, 0, x * -62))
        c.box(-1.5, 0, -1.5, 3, 6, 3, rings())
        g = c.child('lung', (0, 5.5, 0), upright_(c)).anim('pulse', 'x', .13, .05, .4 * x)
        for i, (px, y, z, w, h, d) in enumerate(((3, -3, 0, 7, 8, 8), (4, 2.5, .5, 9, 8, 10), (3.6, 7.5, 0, 9, 6, 9), (2.6, -7, 0, 4, 4, 5), (5.4, 4.5, 2.6, 6, 8, 5))):
            g.child('lobe', (x * px, y, z), ((i * 31) % 17 - 8, (i * 47) % 40 - 20, x * ((i * 23) % 15 - 7))).anim('pulse', 'x', .05, .05, i * .4).mid(w, h, d, alveoli(i))
        for i in range(3):  # what drips out of it
            g.child('drip', (x * (1.5 + 2.4 * i), 10, (i - 1) * 2)).anim('sway', 'x', 5, .05, i).box(-.5, 0, 0, 1, 4 + 2 * (i % 2), 0, membrane(CLOT, .15))
    h = p[-1].child('neck', (0, 4, 0), upright_(p[-1], -38)).anim('look', 'x', .4).anim('sway', 'z', 4, .033)
    h.mid(7, 7, 4, vessel(GRISTLE)).mid(9, 5, 3, gut(5, LIPS)).mid(5, 9, 3, gut(6, LIPS))
    h.child('hole', (0, 0, -1.7)).mid(5, 5, 1, lambda f: f.fill(HOLE))
    for i in range(6):  # tongues, open like a lily
        a = 2 * PI * i / 6 + .5
        t = h.child('ray', (np.sin(a) * 3, -np.cos(a) * 3, -1.2), (0, 0, np.degrees(a) + 180))
        u = t.child('blade', (0, 0, 0), (-38, 0, 0)).anim('sway', 'x', 5, .05, i).anim('aggro', 'x', -14).anim('attack', 'x', 40)
        u.box(-2, 0, -.5, 4, 6, 1, solid(LIPS, .12)).box(-.5, .3, -.8, 1, 5, 1, solid(CLOT, .1))
        v = u.child('blade', (0, 5.8, 0), (32, 0, 0)).anim('sway', 'x', 7, .05, i - .7).anim('attack', 'x', 26)
        v.box(-1.5, 0, -.5, 3, 5, 1, solid(LIPS, .2))
        v.child('blade', (0, 4.8, 0), (40, 0, 0)).anim('sway', 'x', 9, .05, i - 1.4).box(-1, 0, -.5, 2, 4, 1, solid(LIPS, .28))
    return m


def alveoli(i=0):
    """A lung from outside: bubbles with threads of blood between them."""
    def paint(f):
        w = np.sin(f.i * 1.9 + 2.4 * f.noise(f.P, 3.2, 100 + i)) * np.sin(f.j * 2.1 + 2.4 * f.noise(f.P, 3.2, 101 + i))
        f.fill(LUNG, bias=.12 + .2 * w)
        f.fill(CLOT, np.abs(w) < .09)
        f.fill(NECRO, f.noise(f.P, 5, 104 + i) > .62, .05)
    return paint


BROOD_ORDER = ['hugger', 'burrower', 'flyer', 'spitter', 'bloater', 'stalker', 'screamer', 'healer', 'bulwark', 'queen', 'tendril', 'sunface', 'ribtrap', 'lungbloom']
