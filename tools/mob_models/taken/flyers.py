"""Vex, allay, phantom, ghasts, blaze, breeze and wither."""
from anatomy import *  # noqa: F401,F403
from taken import taken

COAL = Mat('#09070b #141117 #221d26 #332c38 #4a4150 #6d6274', base=.5, noise=.22)
PALE = Mat('#4c5a66 #8496a3 #b4c5cf #d8e4ea #f0f7fa #ffffff', base=.6, noise=.15)
SKY = Mat('#143a5e #1f66a0 #38a0dc #7accf4 #c2ecff #ffffff', base=.55, noise=.2)


def coal(lum, crack=.07):
    """Burnt bone with light in the cracks."""
    def paint(f):
        f.fill(COAL, bias=np.where(f.edge == 0, .16, 0))
        f.fill(lum, np.abs(f.noise(f.P, 4, 33)) < crack * .5)
    return paint


# ================================================================ vex: every wing beat is a cut
VH = ('body/left_arm', 'body/right_arm')


@taken('vex', 1)
def vex1():
    m = Sculpt('vex', 1, [((1, 21, -1), 2), ((-1, 23, 0), 2), ((1.6, 17, -2.5), 1.6)])
    b, h, r = m.on('body'), m.on('head'), m.on('body/right_arm')
    # the sword has grown into the hand
    z = m.zone('body/right_arm')
    sword(m, r, z(-.6, .9, -.3), (-.35, .7, -1), 9, 2)
    m.eyes(h, ((-1.2, 15.6, -2.4), (-.2, -.4, -1), 2))
    for x in SIDES:
        spike(h, (x * 1.8, 15.2, .4), (x * .7, -1, .3), 4, 1.2)
    fang_row(h, (0, 19.4, -2.6), (0, 0, 0), 4, 1, 1)
    m.spine(b, [(0, 20, 1), (0, 24, 1.4)], 3, 2.4, 1, up=(0, -.3, 1))
    return m


@taken('vex', 2)
def vex2():
    m = Sculpt('vex', 2, [((1, 21, -1), 3), ((-1, 23, 0), 3), ((1.6, 17, -2.5), 2.4)])
    m.hide('body/left_wing', 'body/right_wing')
    b, h = m.on('body'), m.on('head')
    for n, a in enumerate(VH):
        x = 1 if 'left' in a else -1
        z = m.zone(a)
        sword(m, m.on(a), z(x * .5, .85, -.2), (x * .5, .6, -1), 13, 2.4, 2 if x < 0 else 0)
        pinion(m, m.on('body/left_wing' if x > 0 else 'body/right_wing'), (x * .8, 20.6, 1.4), [(x * 5, -4, 1), (x * 10, -4, 2)], 5, 9, 1.8, membrane(m.mat('body'), .15), 0, 22, .5, 0, 1.3)
        limb(h, 'horn', [(x * 1.8, 15.4, .4), (x * 4.4, 13, .4), (x * 4, 9.6, -1.4)], [1.7, 1.1], bones(.12))
    m.jaw(h, (0, 19.2, 0), 4, 4, m.pelt('head', .3), 28, thick=1, teeth_h=1)
    fang_row(h, (0, 19.2, -2.6), (0, 0, 0), 5, 2, 1)
    m.eyes(h, ((0, 15.6, -2.5), (0, -.2, -1), 2))
    m.tail(b, [(0, 25, 0), (0, 29, .6), (0, 32, -1.4)], 1.8, 1, 'blade')
    m.ribs(b, m.zone('body'), 3, .1, .7, -.6, .4, .9, .7, .4)
    return m


@taken('vex', 3)
def vex3():
    m = Sculpt('vex', 3, [((0, 20, 0), 5)])
    m.hide('body/left_wing', 'body/right_wing', 'head', 'body', *VH)
    b, h = m.on('body'), m.on('head')
    s = m.skull(h, (0, 16.4, 2), 5, 5, 5, 1, turn=(8, 0, 0), eyes=2, skin=coal(m.lum, .05))
    m.jaw(h, (0, 16.6, 1), 4, 6, m.dark, 34, thick=1, teeth_h=2)
    m.horns(s, (1.8, -4.6, -2), 4, 8, 3, 1.8)
    limb(b, 'neck', [(0, 20, 1), (0, 17, 1)], [2], m.raw)
    m.mass(b, (0, 22, 1), 5, 5, 4)
    m.chest(b, Zone_((-2.5, 19.6, -1), (2.5, 26, 3)), 3, .1, .8, 2, .9)
    m.tail(b, [(0, 24, 1), (0, 29, 2), (0, 34, 0), (0, 37, -4)], 2.6, 1.3, 'blade')
    for x in SIDES:
        for i, (y, d, l) in enumerate(((20, (1, .2, -1), 15), (22, (.7, .9, -.9), 13))):
            P = [(x * 2.4, y, 1), (x * 5.4, y - 1.6 + i * 2, .4), (x * 7, y + .4 + i * 2.4, -3)]
            e = limb(b, 'arm', P, [1.7, 1.4], m.raw, joint=m.raw, hinge=[('attack', 'x', -50), ('sway', 'x', 6, .13, x + i)])
            sword(m, e[0], V(*P[-1]) - V(*P[0]), (x * d[0], d[1], d[2]), l, 2.4, 2 if i == 0 else 0)
        pinion(m, b, (x * 1.6, 20, 2.6), [(x * 6, -7, 1), (x * 14, -8, 3)], 7, 15, 2.2, membrane(m.mat('body'), .12), 0, 20, .4, 0, 1.8)
    return m


@taken('vex', 4)
def vex4():
    v = VIOLET
    m = Sculpt('vex', 4, [((0, 20, 0), 7)])
    m.hide('body/left_wing', 'body/right_wing', 'head', 'body', *VH)
    b, h = m.on('body'), m.on('head')
    # an armoury that hates
    s = m.skull(h, (0, 2, 4), 9, 9, 9, 2, turn=(8, 0, 0), eyes=3, skin=coal(v, .06), teeth_h=3)
    m.jaw(h, (0, 2.4, 2), 7, 10, m.dark, 36, teeth_h=3, tongue=5)
    m.horns(s, (3.4, -8, -3), 8, 16, 5, 3.4)
    spike(s, (0, -8.6, -7), (0, -1, -.5), 9, 2.6)
    limb(b, 'neck', [(0, 10, 3), (0, 3, 3)], [5], m.raw)
    m.mass(b, (0, 12, 3), 12, 11, 9)
    m.chest(b, Zone_((-6, 7, -2), (6, 24, 7)), 5, .05, .9, 4.6, 1.8)
    m.neck(b, [(0, 15, 3), (0, 21, 4), (0, 26, 4)], 7, 5, m.hard)
    m.tail(b, [(0, 25, 4), (0, 34, 7), (0, 42, 3), (0, 46, -6)], 5, 2.6, 'blade')
    halo = ring(b, (0, 8, 10), 13, 12, 2.4, m.hard, speed=.05)
    for i in range(12):
        a = 2 * PI * i / 12
        o = V(np.sin(a), -np.cos(a), 0)
        sword(m, halo, o * 13, o + V(0, 0, .1), 24 if i % 2 else 18, 4, 3 if i % 2 == 0 else 0)
    for x in SIDES:
        for i, (y, d, l) in enumerate(((8, (1, -.2, -1), 30), (12, (1, .5, -1), 28), (16, (.6, 1, -.9), 24))):
            P = [(x * 5.4, y, 3), (x * 13, y - 4 + i * 3, 1), (x * 16, y + i * 4, -7)]
            e = limb(b, 'arm', P, [3.6, 3], m.raw, joint=m.raw, hinge=[('attack', 'x', -50), ('sway', 'x', 6, .11, x + i)])
            sword(m, e[0], V(*P[-1]) - V(*P[0]), (x * d[0], d[1], d[2]), l, 4.4, 4 if i == 0 else 0)
        plate(b, (x * 7, 5, 3), (0, 0, x * 28), 8, 3, 9, .3, glow_mat=v)
        m.eyes(b, ((x * 3, 9, -1.4), (x * .2, -.1, -1), 3))
    return m


# ================================================================ allay: be not afraid
def feather(mat, k=.12):
    return lambda f: (f.fill(mat, bias=np.where(f.i == 0, .1, 0)), f.fill(NECRO, f.noise(f.P, 3, 41) > 1 - 2 * k), f.fill(VEIN, np.abs(f.noise(f.P, 5, 42)) < .05))[0]


@taken('allay', 1)
def allay1():
    m = Sculpt('allay', 1, [((1, -2, -1), 1.8), ((-1.4, -7, -2.5), 1.6)])
    b, h = m.on('body'), m.on('head')
    # a halo of milk teeth
    ring(h, (0, -11, 0), 3.4, 8, .9, bones(.15), (78, 0, 0), .04, lambda q, i, p, o: spike(q, p, (0, 0, -1), 1.6, .8))
    m.eyes(h, ((0, -7.6, -2.5), (0, -.1, -1), 2))
    m.sacs(h, [((2.4, -5.4, -1), .9)])
    for a in ('body/left_arm', 'body/right_arm'):
        z = m.zone(a)
        for i in range(2):
            claw(m.on(a), z((i - .5) * .8, .95, -.4), (0, .7, -1), 2.4, .7)
    return m


@taken('allay', 2)
def allay2():
    m = Sculpt('allay', 2, [((1, -2, -1), 2.6), ((-1.4, -7, -2.5), 2.4)])
    m.hide('body/left_wing', 'body/right_wing')
    b, h = m.on('body'), m.on('head')
    ring(h, (0, -12, .6), 5, 10, 1.2, bones(.12), (70, 0, 0), .04, lambda q, i, p, o: eye(q, p + o * .4, tuple(o), 2, lid=False) if i % 2 else spike(q, p, tuple(o), 3.4, .9))
    # the face opened politely
    m.gape(h, (0, -6.2, -2.4), 2.6, 3.4, roll=90, n=3, fang=1.7, core_mat=m.lum, lip=1)
    m.eyes(h, ((-1.6, -8, -2.5), (-.2, -.1, -1), 2), ((1.6, -8, -2.5), (.2, -.1, -1), 2))
    own = feather(m.mat('body'))
    for x in SIDES:
        g = m.on('body/left_wing' if x > 0 else 'body/right_wing')
        pinion(m, g, (x * .8, -3, 1), [(x * 4, -5, 1), (x * 9, -6, 2)], 5, 9, 1.9, own, 0, 18, .4, 0, 1.2)
        pinion(m, g, (x * .8, -1.4, 1), [(x * 4, 0, 1), (x * 7, 1, 2)], 4, 7, 1.7, own, 0, 14, .4, 1, 1)
        m.arm(b, (x * 1.4, -2.6, 0), (x * 4.6, .4, -1), (x * 3, 2, -5), 1.1, 3, 3, None, -30, x)
    return m


def prayer(m, b, x, at, elbow, palm, w, fingers, l):
    """An arm whose hand lies flat against the other one."""
    e = limb(b, 'arm', [V(*at) * V(x, 1, 1), V(*elbow) * V(x, 1, 1), V(*palm) * V(x, 1, 1)], [w, w * .8], m.raw, joint=m.raw, hinge=[('sway', 'x', 3, .06), ('attack', 'x', -30)])
    q = e[0].child('palm', (V(*palm) - V(*at)) * V(x, 1, 1))
    k = max(1, int(round(w * .5)))
    q.mid(k, max(2, int(w * 1.6)), max(2, int(w * 1.6)), m.raw)
    for i in range(fingers):
        chain(q, 'finger', (0, -w * .6, (i - (fingers - 1) / 2) * w * .5), (-x * .05, -1, -.1 + .1 * i), 2, max(1, int(l / 2)), max(.8, w * .4), .7, lambda i, n: bone(i / n, 1, .1), (4, 0))


@taken('allay', 3)
def allay3():
    m = Sculpt('allay', 3, [((0, -4, 0), 5)])
    m.hide('body/left_wing', 'body/right_wing', 'head', 'body/left_arm', 'body/right_arm')
    m.pose('body', (0, -3, 0), (0, 0, 0), (1.3, 1.4, 1.3))
    b, h = m.on('body'), m.on('head')
    own = feather(m.mat('body'))
    # there is no face under the hood, only light
    q = h.child('hood', (0, -10, .6))
    q.mid(6, 8, 2, own, 0, (0, -1, 3)).box(-4, -5, -2, 1, 9, 6, own).box(3, -5, -2, 1, 9, 6, own).box(-4, -6, -3, 8, 1, 7, own)
    q.child('light', (0, 0, 0)).anim('pulse', 'x', .06, .1).mid(5, 7, 3, sac(m.lum, NECRO, 4)).mid(2, 4, 4, core(m.lum))
    ring(h, (0, -12, 4), 8.4, 14, 1.4, bones(.1), (0, 0, 0), .02, lambda q, i, p, o: eye(q, p + V(0, 0, -.7), (0, 0, -1), 2) if i % 2 else spike(q, p, tuple(o), 5, 1.1))
    for i in range(7):
        a = 2 * PI * i / 7
        t = b.child('robe', (np.sin(a) * 2, -3, np.cos(a) * 2), (0, np.degrees(a), 0)).child('robe', (0, 0, 0), (12, 0, 0)).anim('sway', 'x', 5, .09, i)
        t.box(-1.5, 0, -.5, 3, 7, 1, own).box(-1.5, 7, 0, 3, 5, 0, membrane(m.mat('body'), .3))
    for x in SIDES:
        prayer(m, b, x, (2.4, -6, 0), (6, -3, -2), (.7, -5, -6), 1.5, 4, 4)
        for i, (y, ry, l) in enumerate(((-7, -9, 13), (-6, -2, 12), (-4, 4, 10))):
            pinion(m, b, (x * 1.6, y, 2.4), [(x * 6, ry * .7, 1), (x * (15 - i * 2), ry, 2)], 6, l, 2.1, own, 2 if i == 1 else 0, 13, .22, i, 1.4)
    return m


@taken('allay', 4)
def allay4():
    v = VIOLET
    m = Sculpt('allay', 4, [((0, -4, 0), 7)])
    m.hide('body/left_wing', 'body/right_wing', 'head', 'body/left_arm', 'body/right_arm', 'body')
    b, h = m.on('body'), m.on('head')
    own = feather(m.mat('body'), .1)
    q = h.child('hood', (0, -40, 1))
    limb(h, 'nape', [(0, -36, 4), (0, -30, 4), (0, -22, 3)], [6, 5], m.raw, joint=m.dark)
    q.mid(11, 15, 3, own, 0, (0, -1, 5)).box(-7, -9, -4, 2, 17, 11, own).box(5, -9, -4, 2, 17, 11, own).box(-7, -11, -5, 14, 2, 12, own)
    q.child('light', (0, 0, 0)).anim('pulse', 'x', .05, .08).mid(9, 13, 5, sac(v, NECRO, 5)).mid(4, 8, 7, core(v))
    eye(q, (0, -1, -3.6), (0, 0, -1), 4)
    # wheels within wheels
    for k, (r, n, w, t, s) in enumerate(((21, 20, 3, (0, 0, 0), .012), (27, 24, 2.6, (64, 24, 0), -.017), (32, 28, 2.4, (-52, 68, 0), .014))):
        ring(h, (0, -36, 4), r, n, w, bones(.08) if k else m.hard, t, s,
             lambda q, i, p, o: (eye(q, p + V(0, 0, -1.6), (0, 0, -1), 4), eye(q, p + V(0, 0, 1.6), (0, 0, 1), 4)) if i % 2 else spike(q, p + o, tuple(o), 6, 2))
    m.mass(b, (0, -23, 2), 12, 16, 9, own)
    m.chest(b, Zone_((-6, -31, -3), (6, -14, 6)), 5, .1, .9, 3.6, 1.5)
    for i in range(12):
        a = 2 * PI * i / 12
        t = b.child('robe', (np.sin(a) * 5, -17, 2 + np.cos(a) * 4), (0, np.degrees(a), 0)).child('robe', (0, 0, 0), (13, 0, 0)).anim('sway', 'x', 4, .08, i)
        t.box(-2, 0, -.5, 4, 17, 1, own if i % 2 else sac(v, NECRO, 5)).box(-2, 17, 0, 4, 11, 0, membrane(m.mat('body'), .28))
        if i % 3 == 0:
            eye(t, (0, 10, .7), (0, 0, 1), 3)
    for x in SIDES:
        prayer(m, b, x, (6, -28, 0), (15, -19, -5), (1.6, -26, -15), 3, 5, 9)
        prayer(m, b, x, (6, -22, 0), (13, -11, -6), (1.3, -14, -13), 2.4, 4, 7)
        for i, (y, ry, o, l) in enumerate(((-30, -27, 34, 30), (-27, -9, 40, 27), (-22, 9, 33, 22))):
            pinion(m, b, (x * 4, y, 6), [(x * o * .4, ry * .75, 2), (x * o, ry, 4)], 9, l, 4, own, 4 if i != 1 else 5, 9, .13, i, 3.4)
    return m


# ================================================================ phantom: the night itself, stretched
PW = {1: ('body/left_wing_base', 'body/left_wing_base/left_wing_tip'), -1: ('body/right_wing_base', 'body/right_wing_base/right_wing_tip')}


@taken('phantom', 1)
def phantom1():
    m = Sculpt('phantom', 1, [((2, -2, -4), 4), ((-3, -2, 0), 4), ((14, -2, -3), 4), ((-12, -2, -4), 4)])
    b, h = m.on('body'), m.on('body/head')
    for x in SIDES:
        g, t = m.on(PW[x][0]), m.on(PW[x][1])
        m.eyes(g, ((x * 6, -3, -4), (0, -1, -.3), 3))
        m.eyes(t, ((x * 12, -3.4, -4), (0, -1, -.3), 2))
        for i in range(3):
            claw(t, (x * (20 - i * 2.4), -2.4, -7.4), (x * .3, .2, -1), 4, 1.2)
        fang_row(h, (x * 1.7, 1.2, -12.1), (0, 0, 0), 3, 2, 1)
    m.spine(b, [(-.5, -2.6, -7), (-.5, -2.4, 0)], 4, 3, 1.2)
    m.tail(m.on('body/tail_base/tail_tip'), [(-.5, 0, 11), (-.5, 0, 15), (-.5, -2, 18)], 1.6, 1, 'sting')
    return m


@taken('phantom', 2)
def phantom2():
    m = Sculpt('phantom', 2, [((2, -2, -4), 6), ((-3, -2, 0), 6), ((14, -2, -3), 6), ((-12, -2, -4), 6)])
    b, h = m.on('body'), m.on('body/head')
    m.lamprey(h, (-.5, 1.4, -11), (0, .5, -1), 3.2, 3)
    for x in SIDES:
        g, t = m.on(PW[x][0]), m.on(PW[x][1])
        limb(g, 'edge', [(x * 2, -2.6, -7.6), (x * 8, -3.4, -8.4)], [2.4], bones(.12))
        limb(t, 'edge', [(x * 8, -3.4, -8.4), (x * 15, -3.4, -10), (x * 25, -2.4, -6)], [2.2, 1.6], bones(.12))
        for i in range(4):
            q = t.child('rag', (x * (9 + 3.4 * i), -2.4, .8)).anim('sway', 'x', 9, .15, i)
            q.box(-1.5, 0, 0, 3, 0, 7 - i, membrane(m.mat('body'), .2))
            m.eyes(g if i < 1 else t, ((x * (6 + 4 * i), -3.6, -3.4), (0, -1, -.4), 3 - i % 2))
        claw(t, (x * 15, -3.4, -10), (x * .3, .3, -1), 6, 1.8)
        m.eyes(h, ((-.5 + x * 3.4, -1.4, -10), (x, -.6, -.7), 2))
    m.spine(b, [(-.5, -2.6, -7), (-.5, -2.4, 0), (-.5, -1.6, 6)], 6, 4.4, 1.5, 4)
    m.tail(m.on('body/tail_base/tail_tip'), [(-.5, 0, 9), (-.5, 0, 16), (-.5, -3, 21)], 2.2, 1.4, 'sting')
    m.ribs(b, Zone_((-3, -2, -7), (2, 2, 1)), 4, .2, 1.1, -.8, .8, 1, .9, .3)
    return m


def sheet(g, x, x0, x1, z0, z1, y, mat, holes, dark):
    """A piece of flat wing between x0 and x1 that gets shorter outwards."""
    n = 3
    for i in range(n):
        a, b = x0 + (x1 - x0) * i / n, x0 + (x1 - x0) * (i + 1) / n
        t0, t1 = z0[0] + (z0[1] - z0[0]) * (i + .5) / n, z1[0] + (z1[1] - z1[0]) * (i + .5) / n
        w = int(np.ceil(b - a))
        g.child('skin', (x * (a + b) / 2, y, t0)).box(-w / 2, 0, 0, w, 1, int((t1 - t0) * .6), mat).child('rag', (0, 0, int((t1 - t0) * .6))).anim('sway', 'x', 7, .12, i + x0).box(-w / 2, .4, 0, w, 0, int((t1 - t0) * .5), holes)


@taken('phantom', 3)
def phantom3():
    m = Sculpt('phantom', 3, [((0, -1, 0), 9)])
    m.hide('body', 'body/head', *PW[1], *PW[-1], 'body/tail_base', 'body/tail_base/tail_tip')
    b, h = m.on('body'), m.on('body/head')
    own, thin = m.pelt('body', .35), membrane(m.mat('body'), .2)
    # a ray that swims through the dark, all of it mouth
    m.mass(b, (-.5, -1, -1), 11, 6, 20, own)
    m.gape(b, (-.5, 1.6, -9), 14, 5, (0, .8, -1), n=7, fang=5, core_mat=m.lum, tongue=5, lip=3)
    m.lamprey(b, (-.5, 2.6, 1), (0, 1, 0), 3.4, 2)
    for x in SIDES:
        g, t = m.on(PW[x][0]), m.on(PW[x][1])
        c = x * .5 - .5
        sheet(g, x, 4, 13, (-11, -12), (11, 9), -1.6, own, thin, None)
        sheet(t, x, 13, 31, (-12, -4), (8, 0), -1.8, own, thin, None)
        limb(g, 'edge', [(x * 4, -1.6, -11), (x * 13, -2, -13)], [3], bones(.1))
        limb(t, 'edge', [(x * 13, -2, -13), (x * 23, -2.4, -12), (x * 36, -1, -2)], [2.8, 1.8], bones(.1))
        for i in range(3):
            m.eyes(g if i == 0 else t, ((x * (8 + 6.4 * i), -2, -5 + i), (0, -1, -.35), 4 - i))
        limb(b, 'horn', [(x * 5, -1.4, -9), (x * 7.4, -.6, -16), (x * 4.4, 2, -21)], [3, 2], bones(.1), hinge=[('attack', 'y', x * 24), ('sway', 'y', x * 5, .13)])
        m.eyes(b, ((x * 5 - .5, -3.4, -8), (x * .6, -1, -.8), 3))
        claw(t, (x * 23, -2.4, -12), (x * .3, .4, -1), 8, 2.2)
    m.spine(b, [(-.5, -4, -8), (-.5, -4, 0), (-.5, -3, 9)], 7, 6, 2, 5, sides=4)
    m.tail(m.on('body/tail_base'), [(-.5, -1, 8), (-.5, -1, 18), (-.5, -4, 27), (-.5, -10, 31)], 4, 1.8, 'sting')
    return m


@taken('phantom', 4)
def phantom4():
    v = VIOLET
    m = Sculpt('phantom', 4, [((0, -1, 0), 14)])
    m.hide('body', 'body/head', *PW[1], *PW[-1], 'body/tail_base', 'body/tail_base/tail_tip')
    b, h = m.on('body'), m.on('body/head')
    own, thin = m.pelt('body', .32), membrane(m.mat('body'), .18)
    m.mass(b, (0, -4, -2), 25, 13, 42, own)
    m.mass(b, (0, -7, -10), 18, 13, 22, own, phase=1)
    m.gape(b, (0, 0, -22), 32, 12, (0, .5, -1), n=11, fang=11, core_mat=v, tongue=7, lip=5)
    m.lamprey(b, (0, 2.6, -2), (0, 1, 0), 8, 3, 3)
    for i in range(3):
        m.sacs(b, [((-5 + 5 * i, 3, 11 + 2 * (i % 2)), 3)], v)
    for x in SIDES:
        g, t = m.on(PW[x][0]), m.on(PW[x][1])
        sheet(g, x, 9, 27, (-22, -24), (24, 21), -4.6, own, thin, None)
        sheet(t, x, 26, 63, (-24, -6), (18, 2), -5, own, thin, None)
        limb(g, 'edge', [(x * 9, -4.6, -21), (x * 27, -6, -26)], [6], bones(.08))
        limb(t, 'edge', [(x * 27, -6, -26), (x * 46, -8, -24), (x * 72, -3, -2)], [5.6, 3.6], bones(.08))
        for i, (px, pz, s) in enumerate(((16, -11, 8), (31, -10, 7), (44, -8, 5), (24, 6, 5), (54, -4, 4))):
            m.eyes(g if px < 27 else t, ((x * px, -5.4, pz), (0, -1, -.35), s))
            q = (g if px < 27 else t).child('under', (x * px, -3, pz))
            eye(q, (0, 0, 0), (0, 1, -.35), max(3, s - 2))
        for i, (px, pz) in enumerate(((27, -26), (46, -24))):
            for j in range(3):
                claw(t, (x * (px + 2.4 * j), -5.6, pz), (x * (.2 + .2 * j), .5, -1), 13 - j * 2, 3.2)
        for i in range(4):
            limb(g, 'strut', [(x * 9, -5.4, -14 + 9 * i), (x * 26, -6, -16 + 9 * i)], [2.6], bones(.1))
            limb(t, 'strut', [(x * 26, -6, -16 + 9 * i), (x * (58 - 6 * i), -5.4, -8 + 6 * i)], [2], bones(.1))
        limb(b, 'horn', [(x * 11, -5, -20), (x * 18, -4, -36), (x * 11, 3, -50)], [6.4, 4.4], bones(.08), hinge=[('attack', 'y', x * 24), ('sway', 'y', x * 4, .12)])
        m.eyes(b, ((x * 9, -10.6, -20), (x * .5, -1, -.8), 6), ((x * 4, -13, -19), (x * .2, -1, -1), 4))
        k = m.on('body/tail_base')
        m.tail(k, [(x * 5, -4, 18), (x * 9, -4, 36), (x * 4, -11, 53), (x * 9, -23, 62)], 8, 4, 'maw' if x > 0 else 'sting', n=7)
    m.spine(b, [(0, -13, -18), (0, -13.4, -4), (0, -9.6, 17)], 9, 13, 4, 11, sides=8)
    return m


# ================================================================ ghast: it was never crying for itself
GT = tuple(f'tentacle{i}' for i in range(9))


@taken('ghast', 1)
def ghast1():
    m = Sculpt('ghast', 1, [((8, 14, -3), 6), ((-5, 11, -8), 4), ((0, 9.6, 2), 6), ((-8, 20, 3), 5)])
    b = m.on('body')
    m.eyes(b, ((0, 12.4, -8), (0, -.1, -1), 4), ((8, 14, -3), (1, 0, -.2), 3), ((8, 17, 0), (1, 0, 0), 2))
    for x in SIDES:
        for i in range(2):
            b.child('tear', (x * (3.6 + i * .8), 19.4 + i, -8.1)).box(-.5, -2, 0, 1, 5 + i, 0, membrane(NECRO, .15))
    fang_row(b, (0, 21.6, -8.2), (0, 0, 0), 6, 2, 1)
    for t in GT[::2]:
        z = m.zone(t)
        spike(m.on(t), z(0, .97, .6), (0, 1, .2), 4, 1.2)
    m.sacs(b, [((-8, 19, 2), 1.8), ((-8.2, 21.6, 4), 1.4)])
    m.spine(b, [(0, 9.6, -4), (0, 9.6, 6)], 4, 3, 1.3)
    return m


@taken('ghast', 2)
def ghast2():
    m = Sculpt('ghast', 2, [((8, 14, -3), 8), ((-5, 11, -8), 6), ((0, 9.6, 2), 8), ((-8, 20, 3), 7)])
    m.size = 1.08
    b = m.on('body')
    m.gape(b, (0, 18.4, -7.8), 12, 4, roll=90, n=6, fang=3.4, core_mat=m.lum, lip=2, tongue=5)
    for x in SIDES:
        m.eyes(b, ((x * 4.6, 14.6, -8), (x * .2, 0, -1), 4), ((x * 8, 13, -1), (x, 0, -.2), 3), ((x * 5.6, 20.4, -8), (x * .2, .1, -1), 2))
        limb(b, 'horn', [(x * 5, 10, -3), (x * 8.6, 6, -3), (x * 8, 1.4, -5.6)], [2.4, 1.5], bones(.12))
        for i in range(3):
            limb(b, 'rib', [(x * 7.8, 12 + 4 * i, 5), (x * 10, 13.4 + 4 * i, 1), (x * 8, 15 + 4 * i, -4)], [1.3, 1], bones(.12))
    for i, t in enumerate(GT):
        z = m.zone(t)
        if i % 2:
            tentacle(m.on(t), z(0, .6, .3), (0, 1, .2), 3, 3, 2, .9, (6, 4), 9, i, m.raw, 'bone')
        else:
            for j in range(3):
                claw(m.on(t), z(.6 * (j - 1), .9, .4), ((j - 1) * .3, 1, -.3), 3.6, 1)
    m.spine(b, [(0, 9.6, -5), (0, 9.4, 7)], 5, 5, 1.8, 5)
    return m


@taken('ghast', 3)
def ghast3():
    m = Sculpt('ghast', 3, [((0, 18, 0), 14)])
    m.size = 1.1
    m.hide('body')
    b = m.on('body')
    own = m.pelt('body', .3)
    ball(b, (0, 14, 0), 9.4, own, pulse=.02)
    # behind the closed eyes there was only ever one
    eye(b, (0, 13, -9), (0, 0, -1), 9)
    for i in range(9):
        a = 2 * PI * i / 9
        q = b.child('ring', (0, 13, -8.6), (0, 0, 360 * i / 9)).child('lid', (0, -5.4, 0), (-40, 0, 0)).anim('aggro', 'x', -14).anim('sway', 'x', 4, .1, i)
        q.box(-2, -1, -4, 4, 1, 5, own)
        spike(q, (-1, -.6, -4), (0, .4, -1), 2.6, .9)
        spike(q, (1, -.6, -4), (0, .4, -1), 2.6, .9)
    for x in SIDES:
        wail(b, (x * 9.2, 12.6, 0), (x, 0, -.25), 8, own, x)
        wail(b, (x * 5, 4.8, 1), (x * .5, -1, -.4), 6, own, x + 2)
        limb(b, 'horn', [(x * 6, 7, -4), (x * 11, 2.4, -4), (x * 10.6, -4, -7)], [3, 2], bones(.1))
    m.jaw(b, (0, 21, -3), 11, 8, own, 20, thick=2, teeth_h=2)
    m.mass(b, (0, 19, 1), 20, 9, 20, m.raw)
    for i, t in enumerate(GT):
        z = m.zone(t)
        m.hide(t)
        tentacle(m.on(t), z(0, 0, 0) - V(0, 5, 0), (z.c[0] * .03, 1, .05), 7, 3, 3, 1, (4, 3), 9, i, m.dark if i % 2 else own, 'bone')
    m.sacs(b, [((3, 5, 6), 2), ((-3, 22, 6), 2), ((7, 20, 5), 1.8)])
    return m


@taken('ghast', 4)
def ghast4():
    v = VIOLET
    m = Sculpt('ghast', 4, [((0, 18, 0), 18)])
    m.size = 1.15
    m.hide('body', *GT)
    b = m.on('body')
    own = m.pelt('body', .32)
    ball(b, (0, 6, 1), 14, own, pulse=.02)
    ball(b, (0, -8, 3), 9.6, own, pulse=.02, phase=1)
    # a mourning veil of faces around a mouth from brow to chin
    m.gape(b, (0, 2, -13), 29, 9, roll=90, n=12, fang=7, core_mat=v, tongue=7, lip=4)
    for x in SIDES:
        eye(b, (x * 8.4, -.6, -12.4), (x * .3, -.05, -1), 7)
        m.eyes(b, ((x * 9.6, 8.4, -12), (x * .3, .1, -1), 4), ((x * 7, -9.6, -7), (x * .5, -.2, -1), 4), ((x * 4.4, -14, -5), (x * .3, -.6, -1), 3))
        for i, (p, d, s) in enumerate((((14, 1, -1), (1, -.05, -.3), 11), ((13.6, 11, 5), (1, .1, .1), 9), ((9.4, -9, 4), (1, -.2, 0), 8), ((7, 4, 14.6), (.5, 0, 1), 11))):
            wail(b, V(*p) * V(x, 1, 1), (d[0] * x, d[1], d[2]), s, own, i + x, .4)
        for i, (o, u, z, w) in enumerate(((9, 15, -5, 4), (12, 11, 3, 3.6), (6, 21, 1, 3.4))):
            limb(b, 'crown', [(x * (4 + i), -13, 2 + i), (x * (4 + i + o), -13 - u * .45, z), (x * (3 + i + o * .8), -13 - u, z - 5)], [w, w * .6], bones(.08))
        m.arm(b, (x * 11, 13, -6), (x * 21, 19, -11), (x * 15, 27, -20), 4, 4, 9, None, -30, x)
    m.jaw(b, (0, 15, -4), 17, 13, own, 18, thick=4, teeth_h=3)
    for i, t in enumerate(GT):
        z = m.zone(t)
        q = m.on(t)
        x0, z0 = z.c[0] * 1.6, z(0, 0, -.6)[2] * 1.5
        tentacle(q, (x0, 17, z0), (z.c[0] * .04, 1, z0 * .02), 8, 5, 4.4 if i % 2 else 5.4, 1.2, (3, 3), 7, i, m.dark if i % 2 else own, 'bone')
        if i % 3 == 1:
            e = tentacle(q, (x0 * .7, 18, z0 * .7), (0, 1, 0), 3, 5, 1.6, 1.2, (2, 2), 7, i + 2, m.dark)[-1]
            wail(e, (0, 7, 0), (np.sign(x0) * .3, 0, -1), 6, own, i)
    m.sacs(b, [((0, 20, 4), 4), ((5, 19, 8), 3.4), ((-5, 19, 8), 3.4)], v)
    return m


# ================================================================ happy ghast: it is still smiling. it can not stop
HT = tuple(f'body/tentacle{i}' for i in range(9))
STRAP = Mat('#3a1c0c #64321a #8f4d28 #b8703c #dc9a5c', base=.5, noise=.2)
GLASS = Mat('#5a3a05 #9a6a0c #d8a420 #ffd552 #fff2a8', base=.55, noise=.15)


def grin(b, at, to, w, h, up, teeth_h, mat=None, n=7, phase=0):
    """A smile that is made of pieces, so that it can bend."""
    q = b.child('grin', at, look(to)).anim('sway', 'y', 1.5, .07, phase)
    for i in range(n):
        t = i / (n - 1) * 2 - 1
        a = np.degrees(np.arctan(2 * up * t / (w / 2)))
        k = h * (1 - .45 * t * t)
        s = q.child('part', (t * w / 2, -up * t * t, 0), (0, 0, -a))
        c, e = int(np.ceil(w / (n - 1))) + 1, max(1, int(round(k)))
        s.box(-c / 2, -e / 2, -.4, c, e, 2, maw)
        if mat:
            s.box(-c / 2 + .3, -max(1, e // 3) / 2, -.6, c, max(1, e // 3), 1, core(mat))
        fang_row(s, (0, -e / 2, -.8 - .05 * (i % 2)), (0, 0, 0), c, teeth_h, 1 if teeth_h < 3 else 2)
        fang_row(s, (0, e / 2, -.8 - .05 * (i % 2)), (0, 0, 0), c, teeth_h, 1 if teeth_h < 3 else 2, up=True)
    return q


@taken('happy_ghast', 1)
def happy1():
    m = Sculpt('happy_ghast', 1, [((8, 12, -3), 5), ((-5, 9, -8), 3), ((0, 8, 2), 5)])
    b = m.on('body')
    grin(b, (0, 19.4, -8.1), (0, 0, -1), 12, 2, 2.4, 1)
    m.eyes(b, ((8, 13, -3), (1, 0, -.3), 3), ((-8, 15, 1), (-1, 0, -.1), 2))
    m.sacs(b, [((8.2, 17, 2), 1.6), ((-4, 8, 3), 1.6), ((3, 8, -4), 1.2)])
    for t in HT[::3]:
        z = m.zone(t)
        for j in range(3):
            claw(m.on(t), z(.7 * (j - 1), .95, .4), ((j - 1) * .4, 1, -.3), 2.4, .8)
    return m


@taken('happy_ghast', 2)
def happy2():
    m = Sculpt('happy_ghast', 2, [((8, 12, -3), 7), ((-5, 9, -8), 5), ((0, 8, 2), 7)])
    m.size = 1.08
    b = m.on('body')
    grin(b, (0, 19, -8.2), (0, 0, -1), 15, 4, 3, 2, m.lum)
    for x in SIDES:
        grin(b, (x * 8.2, 15.4, -1), (x, 0, 0), 11, 3, 0, 1, None, 5, x)
        m.eyes(b, ((x * 5, 11.4, -8), (x * .2, -.1, -1), 3), ((x * 8, 11, -4), (x, -.1, -.2), 3))
        # arms, to hold its riders
        m.arm(b, (x * 7, 22, -4), (x * 13, 25, -7), (x * 8, 26, -14), 2.4, 4, 4.4, m.pelt('body', .3), -36, x)
        for i in range(2):
            b.child('strap', (x * (3 + 3 * i), 16, 8.2)).mid(1, 15, 1, m.dark)
    m.spine(b, [(0, 8, -5), (0, 8, 6)], 5, 4, 1.6)
    m.sacs(b, [((3, 8, 3), 2), ((-3.4, 8, -2), 2)])
    for i, t in enumerate(HT[::2]):
        z = m.zone(t)
        tentacle(m.on(t), z(0, .5, .2), (0, 1, .2), 3, 3, 1.9, .9, (6, 4), 9, i, m.raw, 'bone')
    return m


@taken('happy_ghast', 3)
def happy3():
    m = Sculpt('happy_ghast', 3, [((0, 18, 0), 14)])
    m.size = 1.1
    m.hide('body')
    b = m.on('body')
    own = m.pelt('body', .22)
    # the smile went all the way round
    low = b.child('low', (0, 19, 0))
    low.mid(18, 8, 18, own).mid(16, 10, 16, own, 0, (0, .6, 0)).box(-8, -4.3, -8, 16, 1, 16, maw)
    up = b.child('up', (0, 12, 8), (-17, 0, 0)).anim('attack', 'x', -16).anim('sway', 'x', 3, .08).anim('aggro', 'x', -6)
    up.box(-9, -11, -17, 18, 10, 18, own).box(-8, -13, -16, 16, 2, 16, own).box(-8, -1.2, -16, 16, 1, 16, maw)
    for p, y, s in ((low, -4, True), (up, -1, False)):
        z0 = 0 if s else -8
        for i in range(8):
            t = (i - 3.5) / 3.5
            spike(p, (t * 8, y, z0 - 8.6), (0, -1 if s else 1, -.1), 4.4 if (i + s) % 2 else 3, 1.5)
            for x in SIDES:
                spike(p, (x * 8.6, y, z0 + t * 8), (x * .1, -1 if s else 1, 0), 4 if (i + s) % 2 else 2.8, 1.4)
    b.child('light', (0, 14.6, 1)).anim('pulse', 'x', .04, .1).mid(12, 3, 12, sac(m.lum, NECRO, 5))
    tentacle(low, (0, -4.4, -4), (.1, -.1, -1), 6, 3, 3.4, 1.4, (4, 6), 13, 0, m.raw, 'bone', attack=-12)
    for x in SIDES:
        q = up.child('eye_arc', (x * 5, -6.4, -17.1), (0, 0, 0))
        eye(q, (0, 0, 0), (0, 0, -1), 4)
        q.child('brow', (0, -3, -.6), (0, 0, x * 14)).mid(6, 1, 1, m.dark)
        for i in range(2):
            m.arm(b, (x * 8, 21, -5 + 9 * i), (x * 15, 24, -9 + 10 * i), (x * 10, 27, -17 + 12 * i), 2.6, 4, 5, own, -36, x + i)
        low.child('strap', (x * 5, 0, 9.2)).mid(2, 10, 1, lambda f: f.fill(STRAP))
        limb(up, 'horn', [(x * 6, -11, -10), (x * 10, -15, -10), (x * 9, -20, -13)], [2.8, 1.8], bones(.1))
    for i, t in enumerate(HT):
        z = m.zone(t)
        m.hide(t)
        tentacle(m.on(t), z(0, 0, 0) + V(0, .6, 0), (z.c[0] * .03, 1, .05), 5, 3, 2.6, 1, (4, 3), 9, i, own if i % 2 else m.dark, 'bone' if i % 2 else None)
    return m


@taken('happy_ghast', 4)
def happy4():
    v = VIOLET
    m = Sculpt('happy_ghast', 4, [((0, 18, 0), 18)])
    m.size = 1.15
    m.hide('body', *HT)
    b = m.on('body')
    own = m.pelt('body', .22)
    low = b.child('low', (0, 14, 0))
    low.mid(28, 12, 28, own).mid(24, 16, 24, own, 0, (0, 1, 0)).box(-13, -6.4, -13, 26, 1, 26, maw)
    up = b.child('up', (0, 4, 13), (-24, 0, 0)).anim('attack', 'x', -20).anim('sway', 'x', 2.4, .07).anim('aggro', 'x', -7)
    up.box(-14, -17, -27, 28, 16, 28, own).box(-12, -20, -25, 24, 3, 24, own).box(-13, -1.2, -26, 26, 1, 26, maw)
    for p, y, s in ((low, -6, True), (up, -1, False)):
        z0 = 0 if s else -13
        for i in range(10):
            t = (i - 4.5) / 4.5
            f = 9 if (i + s) % 2 else 6
            spike(p, (t * 12.4, y, z0 - 13.2), (0, -1 if s else 1, -.12), f, 2.6)
            for x in SIDES:
                spike(p, (x * 13.2, y, z0 + t * 12.4), (x * .12, -1 if s else 1, 0), f * .9, 2.4)
    # its riders are safe inside
    b.child('light', (0, 7, 2)).anim('pulse', 'x', .03, .09).mid(20, 4, 18, sac(v, NECRO, 6))
    for i, (x, z, s) in enumerate(((-7, -6, 1), (7.4, -5, 1), (-2, -9, .8), (4, 2, .9), (-6, 5, 1.1))):
        q = low.child('rider', (x, -6, z), (-16, x * -4, x * 2), s).anim('sway', 'x', 7, .09, i).anim('sway', 'z', 5, .07, i)
        limb(q, 'neck', [(0, 2, 2), (0, -3, 1.4)], [2.4], m.raw)
        m.skull(q, (0, -3, 3), 6, 6, 6, 0, crown=False, eyes=2)
        m.arm(q, (3, 0, 0), (5, -5, -3), (4, -11, -5), 1.7, 3, 3.4, bones(.2)(0, 1), 0, i)
    tentacle(low, (0, -6.4, -9), (.1, -.1, -1), 8, 4, 5, 1.8, (4, 6), 12, 0, m.raw, 'bone', attack=-10)
    for x in SIDES:
        # goggles
        g = up.child('goggle', (x * 7, -9.6, -27.4))
        ring(g, (0, 0, -.4), 5, 10, 2, lambda f: f.fill(GLASS))
        eye(g, (0, 0, -.6), (0, 0, -1), 7, lid=False)
        up.child('band', (x * 14.2, -9.6, -13)).mid(1, 4, 26, lambda f: f.fill(STRAP))
        limb(up, 'horn', [(x * 9, -18, -16), (x * 17, -25, -16), (x * 16, -35, -22)], [4.6, 3], bones(.08))
        limb(up, 'horn', [(x * 7, -18, -7), (x * 12, -26, -4), (x * 9, -34, -5)], [3.8, 2.4], bones(.08))
        for i in range(3):
            w = 4.4 - .5 * i
            m.arm(b, (x * 13, 17, -9 + 9 * i), (x * (25 - i), 22, -15 + 11 * i), (x * (17 + 3 * i), 29, -29 + 16 * i), w, 4, 9, own, -36, x + i)
        for i in range(2):
            low.child('strap', (x * (6 + 6 * i), 0, 14.4)).mid(3, 15, 1, lambda f: f.fill(STRAP))
        m.eyes(low, ((x * 14, 0, -6), (x, 0, -.2), 5), ((x * 14, 1, 5), (x, 0, .1), 4))
    ring(up, (0, -24, -13), 9, 12, 2, bones(.1), (84, 0, 0), .02, lambda q, i, p, o: spike(q, p, (o[0], o[1], .5), 5, 1.6))
    for i, t in enumerate(HT):
        z = m.zone(t)
        x0, z0 = z.c[0] * 1.6, z(0, 0, -.6)[2] * 1.5
        tentacle(m.on(t), (x0, 21, z0), (z.c[0] * .04, 1, z0 * .02), 6, 5, 4.4, 1.2, (3, 3), 8, i, m.dark if i % 2 else own, 'bone')
    return m


# ================================================================ blaze: a star with a ribcage
RODS = tuple(f'part{i}' for i in range(12))
ASH = (232, 214, 210)


def rods(m, names, up, down, w, tip=5, skin=None):
    """Longer rods that keep flying their rounds."""
    for i, n in enumerate(names):
        g, z = m.on(n), m.zone(n)
        a, c = z(0, 0, 0) - V(0, up, 0), z(0, 1, 0) + V(0, down, 0)
        limb(g, 'rod', [a, z(0, .5, 0), c], [w, w * .85], skin or (lambda i, n: (coal(FIRE, .16), bones(.1)(1, 2))[i]))
        spike(g, c, (0, 1, 0), tip, w * .8)
        if tip > 5:
            g.child('ember', z(0, .5, 0)).anim('pulse', 'x', .1, .2, i).mid(int(w + 1), int(w * 1.5), int(w + 1), core(FIRE))


@taken('blaze', 1)
def blaze1():
    m = Sculpt('blaze', 1, [((3, -2, -4), 3), ((-4, 1, 0), 3), ((0, -4, 1), 3)], tint=(255, 250, 246))
    h = m.on('head')
    m.eyes(h, ((-1.6, -2.4, -4), (-.1, -.2, -1), 2), ((4, 0, -1), (1, 0, -.2), 2))
    fang_row(h, (0, 3, -4.2), (0, 0, 0), 6, 2, 1)
    for i in (0, 3, 5, 6, 9, 10):
        g, z = m.on(f'part{i}'), m.zone(f'part{i}')
        spike(g, z(0, .95, 0), (0, 1, 0), 5, 1.8)
        spike(g, z(0, .05, 0), (0, -1, 0), 4, 1.6)
    q = m.on('').child('ember', (0, 9, 0)).anim('pulse', 'x', .12, .2)
    q.mid(3, 3, 3, core(FIRE)).mid(5, 1, 1, core(FIRE)).mid(1, 5, 1, core(FIRE)).mid(1, 1, 5, core(FIRE))
    m.spine(h, [(0, -4, -3), (0, -4, 3)], 4, 3, 1.2)
    return m


@taken('blaze', 2)
def blaze2():
    m = Sculpt('blaze', 2, [((3, -2, -4), 5), ((-4, 1, 0), 5), ((0, -4, 1), 5)], tint=(250, 240, 236))
    r, h = m.on(''), m.on('head')
    rods(m, RODS[::2], 1, 2, 2.4)
    # it has started to build a body
    m.neck(r, [(0, 4, 2), (0, 9, 3), (0, 14, 2), (0, 18, 0)], 2.6, 1.4, coal(FIRE, .14), 4)
    for i in range(3):
        for x in SIDES:
            limb(r, 'rib', [(x * .8, 6.4 + 3 * i, 2.6), (x * (5 - i * .6), 6 + 3 * i, 0), (x * 1.6, 8 + 3 * i, -4)], [1.4, 1], bones(.1), hinge=[('sway', 'y', x * 5, .1, i)])
    r.child('heart', (0, 10, -.6)).anim('pulse', 'x', .12, .24).mid(4, 5, 4, sac(FIRE, NECRO, 4)).mid(2, 3, 5, core(FIRE))
    m.jaw(h, (0, 3.4, 0), 6, 6, coal(FIRE), 26, teeth_h=2)
    fang_row(h, (0, 3.6, -4.1), (0, 0, 0), 7, 2, 1)
    m.eyes(h, ((0, -2.4, -4), (0, -.2, -1), 3))
    for x in SIDES:
        limb(h, 'horn', [(x * 3.4, -3, 0), (x * 7, -6, 0), (x * 6.4, -11, -2)], [2.4, 1.5], coal(FIRE, .12))
    return m


@taken('blaze', 3)
def blaze3():
    m = Sculpt('blaze', 3, [((0, 0, 0), 6)], tint=(240, 226, 222))
    m.hide('head', *RODS)
    m.pose('head', (0, -4, -1))
    r, h = m.on(''), m.on('head')
    burnt = coal(FIRE, .14)
    s = m.skull(h, (0, 0, 4), 8, 8, 8, 3, turn=(8, 0, 0), eyes=3, skin=burnt, crown=False)
    m.jaw(h, (0, .4, 2), 6, 10, burnt, 32, teeth_h=3, tongue=0)
    h.child('fire', (0, -3, 1)).anim('pulse', 'x', .05, .3).mid(6, 5, 7, core(FIRE))
    for i in range(7):
        a = np.radians(-72 + 24 * i)
        limb(h, 'flame', [(np.sin(a) * 3.6, -7.4, 1), (np.sin(a) * 6, -9 - np.cos(a) * 4, 2), (np.sin(a) * 6.4, -10 - np.cos(a) * 11, 3)], [2.4, 1.5], lambda i, n: (burnt, core(FIRE))[i], sway=6, phase=i)
    m.neck(r, [(0, -2, 3), (0, 5, 4), (0, 13, 3), (0, 20, 0), (0, 25, -3)], 4, 1.8, burnt, 6)
    for i in range(5):
        for x in SIDES:
            o = 8.6 - 1.1 * i
            limb(r, 'rib', [(x * 1.4, 1 + 3.4 * i, 3.6), (x * o, .6 + 3.4 * i, 1), (x * o * .8, 2 + 3.4 * i, -4.6), (x * 1.6, 3.6 + 3.4 * i, -6)], [2, 1.7, 1.2], bones(.1), hinge=[('sway', 'y', x * 4, .1, i), ('attack', 'y', x * -14)])
    c = r.child('heart', (0, 7, -.6)).anim('pulse', 'x', .08, .24)
    c.mid(7, 9, 7, sac(FIRE, NECRO, 5)).mid(9, 5, 5, core(FIRE)).mid(5, 5, 9, core(FIRE))
    rods(m, RODS, 3, 5, 2.8, 7)
    ring(r, (0, 9, 0), 13, 16, 1.7, burnt, (90, 0, 0), .05, lambda q, i, p, o: spike(q, p, tuple(o), 4.4, 1.5) if i % 2 else None)
    return m


@taken('blaze', 4)
def blaze4():
    m = Sculpt('blaze', 4, [((0, 0, 0), 9)], tint=(236, 220, 216))
    m.hide('head', *RODS)
    r, h = m.on(''), m.on('head')
    burnt = coal(FIRE, .14)
    C = V(0, -14, 0)
    # it fell in on itself, and something looks out of the light
    ball(r, C, 11, sac(FIRE, NECRO, 6), pulse=.05)
    k = r.child('sun', C).spin('y', .03)
    k.mid(12, 12, 24, core(FIRE)).mid(24, 12, 12, core(FIRE)).mid(12, 24, 12, core(FIRE))
    for i in range(18):
        y = 1 - 2 * (i + .5) / 18
        s = np.sqrt(1 - y * y)
        d = V(np.cos(i * 2.4) * s, y, np.sin(i * 2.4) * s)
        limb(k, 'ray', [d * 10, d * 17, d * (26 if i % 2 else 21)], [4, 2.4], lambda i, n: (burnt, core(FIRE))[i])
    for j, (R, n, w, t, sp) in enumerate(((25, 20, 3.4, (90, 0, 0), .03), (30, 24, 3, (62, 38, 0), -.035), (35, 26, 2.8, (118, -34, 0), .028))):
        ring(r, C, R, n, w, burnt, t, sp, lambda q, i, p, o, j=j: limb(q, 'spear', [p - o * 3, p + o * 5, p + o * (15 if j != 1 else 11)], [2.8, 1.9], lambda i, n: (burnt, bones(.08)(1, 2))[i]) if i % 2 else None)
    # six skulls keep watch
    for i in range(6):
        a = 2 * PI * i / 6
        q = r.child('watch', C + V(np.sin(a) * 13, 0, -np.cos(a) * 13), (0, -np.degrees(a), 0)) if i else h.child('watch', C + V(0, 0, -13))
        s = m.skull(q, (0, 4.4, 4), 9, 9, 8, 2, turn=(6, 0, 0), eyes=3, skin=burnt, crown=False, teeth_h=3)
        m.jaw(q, (0, 4.8, 2), 7, 9, burnt, 34, teeth_h=3)
        m.horns(s, (3.4, -8, -3), 5, 11, 2, 2.8, second=False)
    m.neck(r, [(0, -4, 0), (0, 5, 2), (0, 15, 1), (0, 24, -3), (0, 29, -9)], 8, 2.4, burnt, 8)
    for i in range(6):
        for x in SIDES:
            o = 14 - 1.9 * i
            limb(r, 'rib', [(x * 2.4, 1 + 3.8 * i, 2), (x * o, 0 + 3.8 * i, 0), (x * o * .8, 2.4 + 3.8 * i, -8), (x * 2, 5 + 3.8 * i, -9)], [3, 2.6, 1.8], bones(.08), hinge=[('sway', 'y', x * 4, .1, i), ('attack', 'y', x * -14)])
    rods(m, RODS, 4, 8, 3.6, 9)
    return m


# ================================================================ breeze: the wind has bones in it
def shards(m, b, y, r, n, size, speed, w=0.0, kinds=('plate', 'spike', 'tooth'), tilt=0, phase=0):
    """A turning ring of loose bone."""
    def one(q, i, p, o):
        k = kinds[i % len(kinds)]
        t = V(-o[1], o[0], 0) * np.sign(speed)
        if k == 'plate':
            q.child('plate', p, frame(V(0, 0, 1), tuple(o))).child('plate', (0, 0, 0), (0, 0, 18)).mid(max(2, int(size)), max(1, int(size * .3)), max(2, int(size * 1.3)), m.hard)
        elif k == 'spike':
            spike(q, p, tuple(t + o * .5), size * 2, max(1, size * .4))
        elif k == 'tooth':
            limb(q, 'shard', [p - t * size * .6, p + t * size * .6 + V(0, 0, size * .3)], [max(1, size * .5)], bones(.1))
        elif k == 'eye':
            eye(q, p, tuple(o), max(2, int(size * .7)))
        elif k == 'skull':
            e = q.child('caught', p, frame_y(V(0, 0, 1), V(-o[1], o[0], 0)), size / 6)
            m.skull(e, (0, 3, 3), 6, 6, 6, 0, crown=False, eyes=2)
        elif k == 'ice':
            q.child('shard', p, frame(V(0, 0, 1), tuple(o))).mid(max(1, int(size * .5)), max(1, int(size * .5)), max(2, int(size * 1.5)), sac(SKY, NECRO, 4))
    return ring(b, (0, y, 0), r, n, w, m.dark, (90 + tilt, 0, 0), speed, one, 'wind')


@taken('breeze', 1)
def breeze1():
    m = Sculpt('breeze', 1, [((3, -2, -4), 3), ((-4, 1, 0), 3), ((0, -4, 1), 3)])
    r, h = m.on(''), m.on('body/head')
    m.eyes(h, ((2, -3, -4), (.2, -.3, -1), 2), ((-5, -1, -1), (-1, 0, -.2), 2))
    fang_row(h, (0, 3.6, -4.3), (0, 0, 0), 7, 2, 1)
    shards(m, r, 9, 8, 7, 2.4, .12)
    for x in SIDES:
        spike(h, (x * 4, -3.6, 1), (x * .6, -1, .4), 5, 1.6)
    return m


@taken('breeze', 2)
def breeze2():
    m = Sculpt('breeze', 2, [((3, -2, -4), 5), ((-4, 1, 0), 5), ((0, -4, 1), 5)])
    r, h = m.on(''), m.on('body/head')
    m.pose('body/head', (0, -2, 0))
    m.jaw(h, (0, 3.4, 1), 8, 7, m.pelt('body/head', .3), 26, teeth_h=2)
    fang_row(h, (0, 3.8, -4.3), (0, 0, 0), 9, 3, 2)
    m.eyes(h, ((0, -2.6, -4), (0, -.2, -1), 3), ((4.6, -1, -2), (1, 0, -.4), 2))
    for x in SIDES:
        limb(h, 'horn', [(x * 4, -3, 0), (x * 8, -5, 1), (x * 9, -10, 4)], [2.6, 1.7], bones(.12))
    m.neck(r, [(0, 3, 0), (0, 10, 1), (0, 17, 0)], 3, 1.4, m.dark, 4)
    m.ribs(r, Zone_((-2, 4, -2), (2, 13, 2)), 3, 0, .8, -.2, .2, 2.6, 1, .6)
    shards(m, r, 7, 11, 9, 3, .1)
    shards(m, r, 14, 8, 7, 2.6, -.14, kinds=('tooth', 'ice', 'spike'))
    return m


@taken('breeze', 3)
def breeze3():
    m = Sculpt('breeze', 3, [((0, 0, 0), 7)])
    m.hide('body/head', 'body/rods')
    m.pose('body/head', (0, -9, 0))
    r, h = m.on(''), m.on('body/head')
    s = m.skull(h, (0, 1, 4), 9, 8, 9, 3, turn=(4, 0, 0), eyes=3)
    m.jaw(h, (0, 1.4, 3), 7, 11, m.pelt('body/head', .4), 32, teeth_h=3, tongue=5)
    for x in SIDES:
        # the wind pulls the horns out long
        limb(h, 'horn', [(x * 4, -5.4, -1), (x * 9, -8, 1), (x * 11, -10, 8), (x * 9, -10, 17)], [3.6, 3, 1.9], bones(.1))
        limb(h, 'horn', [(x * 4, -2, 0), (x * 9, -2, 3), (x * 10, -3, 11)], [2.6, 1.7], bones(.1))
        m.scythe(r, (x * 3, 0, 0), 9, 4, 11, 11, 2.8)
    m.neck(r, [(0, -7, 1), (0, 2, 2), (0, 11, 0), (0, 22, 0)], 5, 1.6, m.dark, 6)
    m.ribs(r, Zone_((-3, -5, -3), (3, 10, 3)), 4, .1, 1, -.4, .4, 4, 1.4, .5)
    r.child('heart', (0, 1, -1)).anim('pulse', 'x', .1, .25).mid(5, 6, 5, sac(SKY, NECRO, 4)).mid(3, 3, 7, core(m.lum))
    for i, (y, R, n, k) in enumerate(((-1, 17, 12, 4), (6, 14, 10, 3.6), (13, 10, 9, 3), (19, 6.4, 7, 2.6))):
        shards(m, r, y, R, n, k, (.09 + .02 * i) * (-1) ** i, kinds=(('plate', 'spike', 'eye'), ('tooth', 'ice', 'spike'))[i % 2], tilt=(-1) ** i * 5)
    return m


@taken('breeze', 4)
def breeze4():
    v = VIOLET
    m = Sculpt('breeze', 4, [((0, 0, 0), 9)])
    m.hide('body/head', 'body/rods')
    r, h = m.on(''), m.on('body/head')
    # everything it ever threw is still turning
    for i, (y, R, n, k) in enumerate(((-30, 36, 18, 8), (-20, 32, 16, 7.4), (-10, 27, 14, 7), (-1, 22, 13, 6), (8, 16, 11, 5), (15, 11, 9, 4), (21, 7, 7, 3))):
        shards(m, r, y, R, n, k, (.05 + .015 * i) * (-1) ** i, w=0, kinds=(('plate', 'spike', 'skull', 'ice'), ('tooth', 'ice', 'eye', 'spike', 'plate'))[i % 2], tilt=(-1) ** i * 6)
    m.neck(r, [(0, -38, 3), (0, -24, 6), (0, -8, 3), (0, 8, -2), (0, 23, 0)], 9, 2.4, m.hard, 9)
    m.ribs(r, Zone_((-5, -34, -4), (5, -8, 8)), 6, .05, 1, -.5, .5, 7, 2.4, .5)
    c = r.child('heart', (0, -22, -2)).anim('pulse', 'x', .08, .22)
    c.mid(10, 12, 10, sac(SKY, NECRO, 5)).mid(6, 7, 14, core(v)).mid(14, 7, 6, core(v))
    q = h.child('high', (0, -44, 0))
    limb(q, 'nape', [(0, 0, 3), (0, 6, 4), (0, 16, 5)], [10, 8], m.raw)
    s = m.skull(q, (0, 2, 7), 16, 15, 14, 5, turn=(6, 0, 0), eyes=5, teeth_h=4)
    m.eyes(s, ((0, -12, -14), (0, -.2, -1), 4))
    for x in SIDES:
        m.jaw(q, (x * 3.6, 2.6, 4), 7, 19, m.pelt('body/head', .4), 32, teeth_h=4, turn=x * -12)
        limb(q, 'horn', [(x * 7, -9, -1), (x * 17, -15, 2), (x * 24, -18, 14), (x * 21, -17, 31)], [6.4, 5.4, 3.4], bones(.08))
        limb(q, 'horn', [(x * 7, -3, 1), (x * 17, -4, 7), (x * 20, -5, 22)], [4.6, 3], bones(.08))
        limb(q, 'horn', [(x * 4, -12, 0), (x * 7, -23, 3), (x * 6, -30, 13)], [4.4, 2.8], bones(.08))
        m.scythe(r, (x * 6, -30, 0), 21, 10, 26, 27, 6)
        m.scythe(r, (x * 5, -17, 0), 16, 3, 20, 20, 4.6, phase=2)
    tentacle(q, (0, 2, -2), (0, .1, -1), 7, 5, 4, 1.2, (6, 6), 13, 0, m.dark, 'bone', attack=8)
    return m


# ================================================================ wither: it was made of the dead. now they have made it
WC, WL, WR = 'center_head', 'left_head', 'right_head'


@taken('wither', 1)
def wither1():
    m = Sculpt('wither', 1, [((5, 5, -1), 5), ((-6, 5, 1), 4), ((2, -2, -4), 3), ((0, 10, 1), 4)])
    r, h = m.on(''), m.on(WC)
    for i, (x, y, z, s) in enumerate(((5, 4, 0, 2), (-6, 5, 1, 1.8), (1, 8, 2, 2), (-2, 12, 3, 1.6))):
        tumour(r, (x, y, z), s, m.raw, .05, i)
    m.eyes(r, ((4.6, 4.6, -1.6), (.1, 0, -1), 3), ((-6.4, 5, -.8), (-.1, 0, -1), 2), ((1, 8.4, 0), (0, 0, -1), 2))
    m.eyes(h, ((2, -3, -4), (.2, -.4, -1), 2))
    m.jaw(h, (0, 3.6, 0), 6, 5, m.pelt(WC, .3), 24, teeth_h=1)
    m.whips(m.on('tail'), [((-.5, 17, 6), (0, .8, 1))], 4, 3, 2, 'bone')
    m.spine(r, [(-8, 4, 2), (0, 4, 2.6), (8, 4, 2)], 6, 4, 1.4, up=(0, -1, .5))
    return m


@taken('wither', 2)
def wither2():
    m = Sculpt('wither', 2, [((5, 5, -1), 7), ((-6, 5, 1), 6), ((2, -2, -4), 4), ((0, 10, 1), 6)])
    r = m.on('')
    burnt = coal(m.lum, .05)
    # two more heads
    for x in SIDES:
        m.neck(r, [(x * 9, 5, 1), (x * 14, 8, 0), (x * 16, 10, -3)], 3, 2.4, m.raw, 3)
        q = r.child('new', (x * 16, 13, -3), (0, x * -14, x * 8)).anim('sway', 'y', 9, .06, x).anim('sway', 'x', 6, .05)
        m.skull(q, (0, 0, 3), 5, 5, 5, 0, eyes=2, skin=burnt, crown=False)
        m.jaw(q, (0, .4, 2), 4, 5, m.dark, 26, thick=1, teeth_h=1)
        for i in range(3):
            limb(r, 'rib', [(x * 1, 8 + 3 * i, 4), (x * 7, 8 + 3 * i, 2), (x * 5, 10 + 3 * i, -3)], [1.7, 1.2], bones(.15), hinge=[('sway', 'y', x * 4, .1, i)])
    for n, s in ((WC, 6), (WL, 4), (WR, 4)):
        g, z = m.on(n), m.zone(n)
        m.jaw(g, z(0, .92, .2), s, s, m.pelt(n, .3), 26, thick=1, teeth_h=2)
        fang_row(g, z(0, .96, -1.03), (0, 0, 0), s + 1, 2, 1)
        m.eyes(g, (z(.1, .2, -1), (0, -.2, -1), 2))
    m.horns(m.on(WC), (3, -3, 0), 5, 9, 2, 2.4)
    r.child('heart', (-.5, 10, 1)).anim('pulse', 'x', .12, .2).mid(5, 5, 4, m.raw).mid(3, 3, 5, core(m.lum))
    m.spine(r, [(-9, 4, 2), (0, 4, 2.6), (9, 4, 2)], 7, 6, 2, up=(0, -1, .5))
    m.tail(m.on('tail'), [(-.5, 15, 5), (-.5, 20, 9), (-.5, 23, 15), (-.5, 19, 20)], 3, 1.8, 'sting')
    return m


@taken('wither', 3)
def wither3():
    m = Sculpt('wither', 3, [((0, 5, 0), 9)])
    m.size = 1.15
    m.hide('ribcage', 'tail', 'shoulders', WC, WL, WR)
    r = m.on('')
    burnt = coal(m.lum, .06)
    m.mass(r, (0, 4, 3), 20, 6, 6, burnt)
    m.neck(r, [(0, 4, 4), (0, 12, 6), (0, 19, 5), (0, 24, 1)], 6, 4, burnt, 6)
    for i in range(5):
        for x in SIDES:
            o = 11 - i
            limb(r, 'rib', [(x * 2, 6 + 3.2 * i, 5), (x * o, 5.6 + 3.2 * i, 3), (x * o * .8, 7 + 3.2 * i, -4), (x * 2, 9 + 3.2 * i, -6)], [2.2, 1.9, 1.3], burnt if i % 2 else bones(.1), hinge=[('sway', 'y', x * 4, .1, i), ('attack', 'y', x * -14)])
    c = r.child('heart', (0, 12, 0)).anim('pulse', 'x', .1, .2)
    c.mid(8, 9, 7, sac(m.lum, NECRO, 5)).mid(5, 5, 9, core(m.lum))
    # a parliament
    def head(b, at, s, turn=(0, 0, 0), horns_=0, new=False):
        q = b.child('head', at, turn, s)
        if new:
            q.anim('sway', 'y', 9, .06, at[0]).anim('sway', 'x', 6, .05, at[1])
        k = m.skull(q, (0, 4, 4), 8, 8, 8, 1, eyes=3, skin=burnt, crown=not new, teeth_h=2)
        m.jaw(q, (0, 4.4, 2), 6, 8, m.dark, 32, teeth_h=2, tongue=4 if s > .9 else 0)
        if horns_:
            m.horns(k, (3, -7, -3), horns_ * .5, horns_, 3, 2.6)
        return q
    m.neck(m.on(WC), [(0, 3, 3), (0, -3, 3)], 5, 5, m.raw, 2)
    head(m.on(WC), (0, -5, -1), 1.15, (4, 0, 0), 11)
    head(m.on(WL), (11, -1, 0), .9, (0, -6, 6), 6)
    head(m.on(WR), (-10.4, -1, 0), .9, (0, 6, -6), 6)
    for x in SIDES:
        m.neck(r, [(x * 9, 5, 3), (x * 17, 4, 2), (x * 20, 8, -2)], 4, 3, m.raw, 4)
        head(r, (x * 20, 9, -4), .8, (0, x * -10, x * 10), 0, True)
        m.scythe(r, (x * 8, 7, 2), 10, 4, 13, 14, 3)
        limb(r, 'spar', [(x * 9, 3, 5), (x * 19, -6, 9), (x * 22, -17, 8)], [3.6, 2.2], burnt)
        limb(r, 'spar', [(x * 7, 3, 5), (x * 12, -8, 10), (x * 12, -20, 10)], [3.2, 2], burnt)
    m.tail(r, [(0, 22, 3), (0, 29, 5), (0, 33, 12), (0, 28, 20)], 5, 2.4, 'blade')
    return m


@taken('wither', 4)
def wither4():
    v = VIOLET
    m = Sculpt('wither', 4, [((0, 5, 0), 12)])
    m.size = 1.2
    m.hide('ribcage', 'tail', 'shoulders', WC, WL, WR)
    r = m.on('')
    burnt = coal(v, .07)
    m.mass(r, (0, -8, 5), 34, 10, 11, burnt)
    m.mass(r, (0, -5, 5), 20, 14, 12, m.raw, phase=1)
    m.neck(r, [(0, -4, 6), (0, 8, 9), (0, 19, 7), (0, 27, 0)], 10, 6, burnt, 7)
    for i in range(7):
        for x in SIDES:
            o = 19 - 1.7 * i
            limb(r, 'rib', [(x * 3, -2 + 4 * i, 8), (x * o, -3 + 4 * i, 5), (x * o * .85, 0 + 4 * i, -7), (x * 3, 3 + 4 * i, -11)], [3.4, 3, 2], burnt if i % 2 else bones(.08), hinge=[('sway', 'y', x * 3, .09, i), ('attack', 'y', x * -14)])
    c = r.child('heart', (0, 9, -1)).anim('pulse', 'x', .08, .18)
    c.mid(14, 16, 12, sac(v, NECRO, 6)).mid(9, 9, 16, core(v)).mid(18, 9, 8, core(v))
    eye(c, (0, 0, -8), (0, 0, -1), 6)

    def head(b, at, s, turn=(0, 0, 0), horns_=0, new=False, tongue=0):
        q = b.child('head', at, turn, s)
        if new:
            q.anim('sway', 'y', 9, .05, at[0]).anim('sway', 'x', 6, .04, at[1])
        k = m.skull(q, (0, 4, 4), 8, 8, 8, 2, eyes=3, skin=burnt, crown=not new, teeth_h=2)
        m.jaw(q, (0, 4.4, 2), 6, 9, m.dark, 34, teeth_h=2, tongue=tongue)
        if horns_:
            m.horns(k, (3, -7, -3), horns_ * .5, horns_, 3, 2.6)
        return q
    m.neck(m.on(WC), [(0, -10, 5), (0, -22, 5)], 9, 8, m.raw, 2)
    q = head(m.on(WC), (0, -28, -2), 2.1, (4, 0, 0), 10, tongue=5)
    # the crown of the first king of the soul sand
    for i in range(7):
        a = np.radians(-66 + 22 * i)
        limb(m.on(WC), 'crown', [(np.sin(a) * 8, -36, 3), (np.sin(a) * 15, -40 - np.cos(a) * 9, 5), (np.sin(a) * 17, -44 - np.cos(a) * 22, 3)], [3.6, 2.2], burnt if i % 2 else bones(.08))
    head(m.on(WL), (19, -20, -1), 1.6, (0, -6, 8), 9)
    head(m.on(WR), (-19, -20, -1), 1.6, (0, 6, -8), 9)
    for x in SIDES:
        m.neck(m.on(WL if x > 0 else WR), [(x * 13, -8, 5), (x * 18, -15, 4)], 7, 6, m.raw, 2)
        for i, (px, py, pz, s) in enumerate(((34, -10, -5, 1.3), (31, 8, -8, 1.15))):
            m.neck(r, [(x * 14, -7 + 8 * i, 5), (x * 26, -9 + 14 * i, 4), (x * px, py - 1, pz + 4)], 6, 4.6, m.raw, 5)
            head(r, (x * px, py, pz), s, (0, x * -12, x * 10), 7 if i == 0 else 0, True)
        m.scythe(r, (x * 14, -4, 3), 19, 8, 25, 27, 5.6)
        for i, (o, u) in enumerate(((44, 16), (40, 34), (26, 48))):
            limb(r, 'spar', [(x * 12, -9, 9), (x * (12 + o * .6), -12 - u * .6, 17), (x * (12 + o), -10 - u, 15)], [6, 3.6], burnt)
        ray_fin(r, (x * 12, -9, 11), [(x * 55, -26, 17), (x * 51, -43, 17), (x * 37, -57, 17)], 1.6, NECRO, .22, 3)
    ring(r, (0, -26, 13), 23, 16, 3, burnt, speed=.012, each=lambda q, i, p, o: spike(q, p, tuple(o), 9, 2.8) if i % 2 else head(q, p + V(0, 0, -2), .8, (0, 0, 0)))
    m.tail(r, [(0, 25, 3), (0, 34, 7), (0, 41, 18), (0, 36, 34), (0, 25, 40)], 9, 4, 'blade', n=8)
    return m
