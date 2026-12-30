"""The ender dragon. Everything hangs on its own bones, in the coordinates of the bone, so it flies as it always did."""
from anatomy import *  # noqa: F401,F403
from taken import taken

VOID = Mat('#07040c #0f0a18 #1a1228 #2a1d3e #44305e', base=.45, noise=.2)
ENDER = Mat('#5a0f8a #9428c8 #cc5cff #eaa4ff #ffe4ff', base=.6)
NECKS, TAILS = ['neck%d' % i for i in range(5)], ['tail%d' % i for i in range(12)]


def own(m, bone):
    """Grows on a bone, in the coordinates of that bone."""
    b = m.find(bone)
    if b.path not in m.anchors:
        m.anchors[b.path] = b.child('on_' + b.path)
    return m.anchors[b.path]


def dragon(stage, spots=(), **k):
    m = Sculpt('ender_dragon', stage, spots, glow=(0, .035, .045, .055, .06)[stage], **k)
    m.size = 1.0
    if stage == 4:
        m.lum = VIOLET
    return m


def scale_plate(m, b, at, w, l, h=3, seam=.3):
    """An armour plate with a spike on it, on top of a neck or tail."""
    q = b.child('plate', at, (-10, 0, 0)).anim('sway', 'x', 3, .09, at[2])
    q.mid(int(w), int(h), int(l), m.hard)
    q.mid(int(w * .6), int(h) + 2, int(l * .7), m.hard)
    return q


def ribcage(m, b, x0, y0, y1, zs, out, w, hinge=8):
    for i, z in enumerate(zs):
        for x in SIDES:
            limb(b, 'rib', [(x * x0, y0, z), (x * (x0 + out), (y0 + y1) / 2 - 2, z - 1), (x * (x0 + out * .6), y1, z - 2), (x * x0 * .25, y1 + 5, z - 3)], [w, w * .9, w * .6], bones(.1), hinge=[('sway', 'z', x * 3, .08, i), ('attack', 'z', x * hinge)])


def web_wing(m, side, holes, eyes_=0, claws=0, w=8, mats=None):
    """New wings: a bone arm, four fingers, and skin that is mostly holes."""
    name = 'left' if side > 0 else 'right'
    mat = mats or m.mat('left_wing')
    n = 0
    for part, (w0, w1), X in ((name + '_wing', (w, w * .8), (6, 22, 39, 55)), (name + '_wing_tip', (w * .8, w * .4), (14, 30, 44, 56))):
        b = own(m, part)
        limb(b, 'arm', [(0, 0, 0), (side * 28, -w * .3, -2), (side * 57, 0, 0)], [w0, w1], lambda i, k: m.hard if i else m.raw, joint=m.raw)
        last = 0
        for i, x in enumerate(X):
            L = 58 - 7 * (i % 2) - (14 * i / 3 if part.endswith('tip') else 0)
            limb(b, 'finger', [(side * x, 0, 1), (side * (x + 1), -2.4, L * .5), (side * (x + 3), 1.6, L)], [w1 * .5, w1 * .34], bones(.1), sway=1.5, phase=i)
            span = int(x - last)
            q = b.child('web', (side * (last + x) / 2, .3, 2)).anim('sway', 'x', 2, .1, i)
            q.box(-span / 2, 0, 0, span, 0, int(L * .5), membrane(mat, holes * .5))
            q.box(-span / 2, 0, int(L * .5), span, 0, int(L * .42), membrane(mat, holes))
            if eyes_ and span > 9:
                for dy in SIDES:
                    eye(q, (0, dy * .2, L * (.2 + .13 * (i % 2))), (0, dy, .001), eyes_ + (i % 2) * 2, ENDER)
            last = x
        for i in range(claws):
            r = w0 if 18 + 19 * i < 28 else w1  # the arm gets thinner behind the elbow
            limb(b, 'claw', [(side * (18 + 19 * i), -r * .3, -r * .4), (side * (22 + 19 * i), -r * .3 - w0 * .7, -r * .4 - w0 * .9), (side * (20 + 19 * i), -r * .3, -r * .4 - w0 * 1.8)], [w0 * .5, w0 * .3], bones(.12))
            n += 1


def spare(m, b, P, w, s, k=0, burnt=None):
    """Another head on another neck."""
    skin = m.pelt('head', .3)
    Q = curve(P, 6)
    limb(b, 'neck', Q, [w * (1 - .06 * i) for i in range(6)], lambda i, n: m.hard if i % 2 else m.raw, joint=m.raw, sway=4, phase=k)
    for i in range(1, 6):
        spike(b, Q[i] + V(0, -w * .45, 0), (0, -1, .5), w * .9, w * .26)
    d = unit(Q[-1] - Q[-2])
    q = b.child('spare', Q[-1], (np.degrees(np.arcsin(np.clip(d[1], -1, 1))) * .5, -np.degrees(np.arctan2(d[0], -d[2])) * .6, 0), s).anim('sway', 'y', 9, .06, k).anim('sway', 'x', 6, .05, k).anim('attack', 'x', -18)
    if k % 2:
        t = m.skull(q, (0, 4, 8), 15, 14, 13, 13, turn=(4, 0, 0), eyes=5, teeth_h=4)
    else:
        q.box(-8, -9, -9, 16, 14, 16, skin).box(-6, -4, -23, 12, 7, 15, skin)
        fang_row(q, (0, 3, -23), (0, 0, 0), 12, 4, 2)
        for x in SIDES:
            fang_row(q, (x * 6, 3, -16), (0, 90 * x, 0), 14, 3, 2)
            m.eyes(q, ((x * 4.6, -5, -9), (x * .2, 0, -1), 5), ((x * 8, -4, -3), (x, 0, -.3), 4), iris=ENDER)
        t = q
    m.jaw(q, (0, 4.6, 0), 11, 21, m.dark, 28, thick=3, teeth_h=4, tongue=6)
    for x in SIDES:
        limb(q, 'horn', [(x * 5, -8, 2), (x * 11, -13, 9), (x * 11, -21, 17)], [4, 2.4], bones(.1))
        limb(q, 'horn', [(x * 7, -3, 4), (x * 14, -3, 10), (x * 15, -8, 18)], [3, 1.8], bones(.1))
    return q


def orbit(m, b, at, R, n, tilt, speed):
    """Pieces of the towers that used to heal it."""
    def each(p, i, a, o):
        q = p.child('crystal', a).spin('y', .05).spin('x', .03)
        if i % 2:
            q.child('core', (0, 0, 0), (45, 0, 35)).mid(12, 12, 12, core(ENDER))
            q.child('cage', (0, 0, 0), (35, 0, 45)).mid(18, 5, 18, m.hard).mid(5, 18, 5, m.raw)
        else:
            q.mid(14, 22, 14, solid(VOID)).mid(16, 5, 16, m.hard)
            eye(q, (0, 0, -7), (0, 0, -1), 9, ENDER)
            eye(q, (0, 0, 7), (0, 0, 1), 9, ENDER)
    return ring(b, at, R, n, 0, None, tilt, speed, each)


@taken('ender_dragon', 1)
def dragon1():
    m = dragon(1, [((12, 10, 10), 12), ((-12, 14, 36), 12), ((0, 0, 20), 9), ((6, 40, -60), 6), ((0, 18, -20), 6), ((30, 2, 10), 12)])
    b, h = own(m, 'body'), own(m, 'head')
    # something is already awake between its ribs
    for x in SIDES:
        for i in range(3):
            eye(b, (x * 12, -6 + 5 * (i % 2), -4 + 13 * i), (x, 0, -.1), 7 - 2 * (i % 2), ENDER)
    m.gape(b, (0, 8, 8), 34, 9, (0, 1, 0), 90, 8, 5, core_mat=m.lum, lip=3)
    m.eyes(h, ((4, -4, -10), (.2, -.1, -1), 5), ((-5, -5, -10), (-.2, -.1, -1), 3), ((8, 0, -2), (1, 0, -.2), 4), iris=ENDER)
    for x in SIDES:
        limb(h, 'horn', [(x * 5, -9, 1), (x * 10, -15, 6), (x * 10, -24, 12)], [3.4, 2], bones(.14))
    for i, t in enumerate(NECKS + TAILS[:8]):
        q = own(m, t)
        if i % 2 == 0:
            eye(q, (5 * (-1) ** (i // 2), -1, 0), ((-1) ** (i // 2), -.2, 0), 4, ENDER)
        else:
            spike(q, (3, -5, 0), (.5, -1, .4), 8, 2.4)
            spike(q, (-3, -5, 0), (-.5, -1, .4), 8, 2.4)
    for x in SIDES:
        w = own(m, ('left' if x > 0 else 'right') + '_wing')
        m.sacs(w, [((x * 18, -3, 5), 5), ((x * 31, -3, 8), 4), ((x * 44, -3, 4), 5)], m.lum)
        for i in range(3):
            limb(w, 'claw', [(x * (15 + 16 * i), -3, -3), (x * (19 + 16 * i), -8, -9), (x * (17 + 16 * i), -4, -16)], [3.4, 2], bones(.15))
    m.tail(own(m, 'tail11'), [(0, 0, -4), (0, -4, -14), (0, -12, -20)], 6, 3, 'sting')
    return m


@taken('ender_dragon', 2)
def dragon2():
    m = dragon(2, [((12, 10, 10), 16), ((-12, 14, 36), 16), ((0, 0, 20), 12), ((6, 40, -60), 8), ((0, 18, -20), 8), ((30, 2, 10), 18), ((-34, 2, 10), 16)])
    m.hide('head/jaw')
    b, h = own(m, 'body'), own(m, 'head')
    # the lower jaw has split
    for x in SIDES:
        m.jaw(h, (x * 3.4, 4, -6), 6, 20, m.dark, 26, thick=4, teeth_h=5, turn=x * -14)
        limb(h, 'horn', [(x * 5, -9, 1), (x * 12, -16, 7), (x * 13, -28, 14), (x * 9, -37, 12)], [4.4, 3.4, 2], bones(.12))
        limb(h, 'horn', [(x * 8, -2, 0), (x * 16, -1, 6), (x * 19, -7, 16)], [3.4, 2], bones(.12))
        m.eyes(h, ((x * 4.4, -4, -10), (x * .2, -.1, -1), 5), ((x * 8, -1, -3), (x, 0, -.2), 5), ((x * 3, -8, -6), (x * .2, -1, -.4), 3), iris=ENDER)
    tentacle(h, (0, 4, -6), (0, .3, -1), 7, 6, 4, 1.2, (-5, 6), 11, 0, None, 'bone', attack=8)
    fang_row(h, (0, 4, -24.1), (0, 0, 0), 12, 5, 2)
    ribcage(m, b, 11, -10, 12, [-9 + 9 * i for i in range(6)], 7, 3.4)
    b.child('heart', (0, 7, 4)).anim('pulse', 'x', .06, .16).mid(15, 9, 22, sac(ENDER, NECRO, 5)).mid(9, 13, 12, core(m.lum))
    m.spine(b, [(0, -16, -12), (0, -19, 12), (0, -16, 44)], 7, 16, 4.6, 12, sides=6)
    for i, t in enumerate(NECKS + TAILS):
        q = own(m, t)
        scale_plate(m, q, (0, -6, 0), 13 - .3 * i, 9)
        spike(q, (0, -8, 1), (0, -1, .5), 11 - .4 * i, 3)
        if i % 3 == 1:
            for x in SIDES:
                eye(q, (x * 5, 0, 0), (x, 0, -.1), 4, ENDER)
    for x in SIDES:
        web_wing(m, x, .34, 0, 2, 9)
        w = 'left' if x > 0 else 'right'
        m.hide(w + '_wing')
        for leg, z in (('_front_foot', -11), ('_hind_foot', -19)):
            f = own(m, w + leg)
            for i in range(3):
                claw(f, ((i - 1) * 5, 3, z), ((i - 1) * .25, .3, -1), 13, 3.4)
    m.tail(own(m, 'tail11'), [(0, 0, -4), (0, -4, -16), (0, -15, -24), (0, -28, -20)], 8, 4, 'maw')
    return m


@taken('ender_dragon', 3)
def dragon3():
    m = dragon(3, [((0, 0, 20), 20)])
    m.hide('head/jaw', 'left_wing', 'right_wing')
    b, h = own(m, 'body'), own(m, 'head')
    # two of the ones it ate would like a turn
    for x in SIDES:
        spare(m, b, [(x * 8, -8, -10), (x * 26, -26, -22), (x * 40, -22, -46), (x * 37, -4, -64)], 11, .95, x + 1 + (x > 0))
        web_wing(m, x, .4, 7, 3, 11)
        w = 'left' if x > 0 else 'right'
        for leg, z in (('_front_foot', -11), ('_hind_foot', -19)):
            f = own(m, w + leg)
            for i in range(4):
                claw(f, ((i - 1.5) * 4.6, 3, z), ((i - 1.5) * .22, .3, -1), 18, 4.2)
        m.jaw(h, (x * 3.6, 4, -4), 7, 25, m.dark, 32, thick=4, teeth_h=6, turn=x * -17)
        limb(h, 'horn', [(x * 5, -9, 1), (x * 14, -18, 8), (x * 17, -33, 16), (x * 11, -45, 13)], [5.4, 4.2, 2.6], bones(.1))
        limb(h, 'horn', [(x * 8, -2, 0), (x * 18, -1, 7), (x * 23, -8, 20)], [4.4, 2.8], bones(.1))
        m.eyes(h, ((x * 4.4, -4, -10), (x * .2, -.1, -1), 6), ((x * 8, -1, -3), (x, 0, -.2), 6), ((x * 3, -8, -6), (x * .2, -1, -.4), 4), ((x * 3, -1, -20), (x * .4, -1, -.3), 3), iris=ENDER)
        m.arm(b, (x * 10, 4, -8), (x * 24, 14, -20), (x * 13, 22, -38), 5.4, 5, 14, None, -30, x)
    fang_row(h, (0, 4, -24.1), (0, 0, 0), 12, 7, 2)
    tentacle(h, (0, 4, -6), (0, .3, -1), 8, 7, 5, 1.4, (-5, 6), 11, 0, None, 'bone', attack=8)
    ribcage(m, b, 13, -12, 15, [-10 + 9 * i for i in range(6)], 11, 4.4, 12)
    c = b.child('heart', (0, 9, 4)).anim('pulse', 'x', .06, .16)
    c.mid(20, 12, 26, sac(ENDER, NECRO, 5)).mid(12, 17, 15, core(m.lum))
    eye(c, (0, 7, -2), (0, 1, -.3), 12, ENDER)
    m.spine(b, [(0, -16, -12), (0, -21, 12), (0, -16, 44)], 8, 24, 6, 18, sides=9)
    for i, t in enumerate(NECKS + TAILS):
        q = own(m, t)
        k = 17 - .5 * i
        q.mid(int(k * .8), int(k * .8), 9, m.raw)
        scale_plate(m, q, (0, -k * .42, 0), k, 10, 4)
        spike(q, (0, -k * .5, 1), (0, -1, .5), k, k * .27)
        for x in SIDES:
            if i % 2:
                eye(q, (x * k * .42, 0, 0), (x, 0, -.1), 5, ENDER)
            else:
                spike(q, (x * k * .4, 0, 0), (x, .1, .5), k * .7, k * .2)
    m.tail(own(m, 'tail11'), [(0, 0, -4), (0, -5, -20), (0, -20, -30), (0, -38, -24)], 9, 5, 'maw')
    return m


@taken('ender_dragon', 4)
def dragon4():
    m = dragon(4, [((0, 0, 20), 30)])
    m.hide('head/jaw', 'head', 'left_wing', 'right_wing')
    v = VIOLET
    b, h = own(m, 'body'), own(m, 'head')
    # the end of the End. the head opens, and there is a sky in it
    q = h.child('maw', (0, 0, -2), (4, 0, 0))
    q.mid(26, 26, 14, m.hard).mid(20, 20, 20, m.raw).mid(17, 17, 22, maw)
    e = q.child('sun', (0, 0, -11)).anim('pulse', 'x', .05, .16)
    e.mid(13, 13, 4, core(v))
    eye(e, (0, 0, -2), (0, 0, -1), 12, ENDER)
    for i in range(6):
        petal(q.child('ring', (0, 0, -6), (0, 0, 30 + 60 * i)), (0, -11, 0), (-30, 0, 0), 13, 33, m.pelt('head', .25), 26)
    for i in range(14):
        a = 2 * PI * i / 14
        spike(q, (np.cos(a) * 9.4, np.sin(a) * 9.4, -11), (-np.cos(a) * .4, -np.sin(a) * .4, -1), 9, 2.4)
    for i in range(9):
        a = np.radians(-100 + 25 * i)
        P = [(np.sin(a) * 12, -np.cos(a) * 12, 3), (np.sin(a) * 25, -np.cos(a) * 25, 9), (np.sin(a) * 34, -np.cos(a) * 36, 22), (np.sin(a) * 31, -np.cos(a) * 43, 34)]
        limb(q, 'crown', P, [6.4, 5, 3], bones(.08) if i % 2 == 0 else m.hard)
    for x in SIDES:
        m.eyes(q, ((x * 10, -8, -7), (x * .5, -.3, -1), 6), ((x * 13, 2, 0), (x, 0, -.2), 7), iris=ENDER)
        spare(m, b, [(x * 9, -9, -10), (x * 32, -40, -18), (x * 52, -46, -48), (x * 46, -28, -76)], 14, 1.25, x + 1 + (x > 0))
        spare(m, b, [(x * 10, 2, -10), (x * 32, 10, -26), (x * 40, 20, -52), (x * 32, 22, -72)], 11, .95, x + 2)
        web_wing(m, x, .42, 10, 3, 14)
        w = 'left' if x > 0 else 'right'
        # a second pair of wings, too small to fly with, too large to ignore
        S = V(x * 12, -8, 30)
        m.wing(b, S, [S + V(x * 26, -52, 14), S + V(x * 56, -40, 34), S + V(x * 66, -12, 52), S + V(x * 48, 12, 62)], 6, m.mat('left_wing'), holes=.32)
        for leg, z in (('_front_foot', -11), ('_hind_foot', -19)):
            f = own(m, w + leg)
            f.mid(13, 8, 13, m.hard)
            for i in range(4):
                claw(f, ((i - 1.5) * 5.6, 3, z), ((i - 1.5) * .22, .3, -1), 25, 5.4)
        for leg in ('_front_leg', '_hind_leg'):
            g = own(m, w + leg)
            g.child('greave', (x * 2, 9, -3)).mid(19, 20, 17, m.hard)
            spike(g, (x * 9, 4, 0), (x, -.7, 0), 18, 5)
        m.arm(b, (x * 11, 4, -8), (x * 32, 20, -22), (x * 17, 32, -46), 7.4, 5, 20, None, -30, x)
        m.arm(b, (x * 11, 5, 12), (x * 34, 26, 6), (x * 20, 40, -18), 6.4, 5, 17, None, -30, x + 2)
    ribcage(m, b, 15, -14, 19, [-12 + 8 * i for i in range(7)], 16, 5.6, 14)
    c = b.child('heart', (0, 12, 6)).anim('pulse', 'x', .05, .14)
    c.mid(26, 17, 36, sac(ENDER, NECRO, 6)).mid(16, 23, 22, core(v))
    eye(c, (0, 10, -4), (0, 1, -.4), 17, ENDER)
    m.spine(b, [(0, -16, -12), (0, -24, 12), (0, -17, 46)], 9, 35, 8, 25, sides=13)
    for i, t in enumerate(NECKS + TAILS):
        q = own(m, t)
        k = 23 - .75 * i
        q.mid(int(k * .84), int(k * .84), 10, m.raw if i % 2 else m.dark)
        scale_plate(m, q, (0, -k * .44, 0), k * 1.05, 11, 5)
        spike(q, (0, -k * .5, 1), (0, -1, .5), k * 1.1, k * .28)
        for x in SIDES:
            if i % 2:
                eye(q, (x * k * .44, 0, 0), (x, 0, -.1), 7 if i < 9 else 5, ENDER)
            else:
                spike(q, (x * k * .42, 0, 0), (x, .1, .5), k * .85, k * .22)
        if i > 4 and i % 3 == 0:
            q.child('glow', (0, k * .4, 0)).anim('pulse', 'x', .1, .16, i).mid(int(k * .5), int(k * .3), 6, sac(v, NECRO, 4))
    t = own(m, 'tail11').child('end', (0, 0, -8), (0, 0, 0)).anim('sway', 'y', 10, .06).anim('sway', 'x', 8, .05)
    t.mid(15, 15, 8, m.hard).mid(12, 12, 10, maw).mid(6, 6, 12, core(v))
    for i in range(4):
        petal(t.child('ring', (0, 0, -3), (0, 0, 45 + 90 * i)), (0, -6, 0), (-30, 0, 0), 10, 22, m.raw, 26)
    orbit(m, b, (0, -62, 16), 78, 10, (82, 0, 0), .012)
    return m
