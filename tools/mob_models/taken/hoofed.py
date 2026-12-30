"""Goat, horses, llamas, camels and mooshroom."""
from anatomy import *  # noqa: F401,F403
from taken import taken

LEGS4 = ('right_front_leg', 'left_front_leg', 'right_hind_leg', 'left_hind_leg')
FRONT, HIND = LEGS4[:2], LEGS4[2:]
SIDES = (-1, 1)


# ================================================================ goat: the crown grows, the head only carries it
@taken('goat', 1)
def goat1():
    m = Sculpt('goat', 1, [((5, 10, -4), 4), ((-5, 12, 4), 5), ((1, 6, 2), 5), ((0, 6, -12), 3)])
    b, h = m.on('body'), m.on('head')
    limb(h, 'horn', [(.5, 3.6, -11), (.5, -1, -13), (.5, -6, -12), (.5, -9, -8)], [2.4, 2, 1.2], bones(.2))
    for x in SIDES:
        spike(h, (.5 + x * 2.4, 2.4, -9.6), (x, -.7, .2), 5, 1.6, 14)
    m.eyes(h, ((3.4, 6, -12.6), (.8, -.2, -1), 3), ((-2.4, 5, -12), (-.8, -.4, -.8), 2))
    for x in (-1, .5, 2):
        tentacle(h, (x, 13.6, -13), (x * .1, 1, -.3), 4, 2, 1.1, .6, (-8, 0), 12, x)
    m.spine(b, [(.5, 6, -6), (.5, 6, 7)], 6, 4, 1.7)
    m.bulge(b, m.zone('body'), (.9, .25, -.3), 2.6)
    m.sacs(b, [((-5, 9, 2), 1.7), ((-5.4, 12, 4.4), 1.4), ((-5.2, 8.6, 5.4), 1.2)])
    return m


@taken('goat', 2)
def goat2():
    m = Sculpt('goat', 2, [((5, 10, -2), 7), ((-5, 12, 4), 7), ((1, 6, 2), 7), ((0, 6, -12), 4)])
    m.pose('head', (0, -1, -1), (-8, 0, 0))
    b, h = m.on('body'), m.on('head')
    # the horns have branched
    for x in SIDES:
        a = [(.5 + x * 1.4, 2.6, -9.6), (.5 + x * 4, -4, -10), (.5 + x * 8, -9, -8), (.5 + x * 7, -14, -4)]
        limb(h, 'horn', a, [2.8, 2.2, 1.4], bones(.16))
        spike(h, a[1], (x * .2, -1, -.7), 6, 1.8, 10)
        spike(h, a[2], (x, -.4, .2), 5, 1.5, 10)
        m.jaw(h, (.5 + x * 1.2, 12, -10), 2, 6, m.pelt('head', .3), 30, teeth_h=2, turn=x * -16)
    limb(h, 'horn', [(.5, 3.6, -11), (.5, -3, -14), (.5, -9, -13), (.5, -12, -8)], [3, 2.4, 1.4], bones(.2))
    m.eyes(h, ((3.4, 6, -12.6), (.8, -.2, -1), 3), ((-2.4, 6, -12.6), (-.8, -.2, -1), 3), ((.5, 4.4, -13.4), (0, -.3, -1), 2))
    tentacle(h, (.5, 12.4, -11), (0, .5, -1), 5, 2, 1.8, .7, (8, 4), 14)
    m.ribs(b, Zone_((-5, 6, -6), (6, 16, 7)), 5, .1, 1, -.9, .8, 1.8, 1, .5, 3)
    m.spine(b, [(.5, 6, -7), (.5, 5, 0), (.5, 6, 8)], 7, 6, 2, 5)
    m.whips(b, [((5, 8, 5), (1, -.8, .7)), ((-4, 8, 6), (-1, -.8, .7))], 5, 3, 2)
    m.hooves(*LEGS4)
    return m


@taken('goat', 3)
def goat3():
    m = Sculpt('goat', 3, [((0, 12, 0), 9)])
    m.hide('head').lift(FRONT, 6, 1.4, 1.3).lift(HIND, 2, 1.2, 1.4)
    m.pose('body', (0, -4, 0), (-16, 0, 0)).pose('head', (0, -8, -1))
    b, h = m.on('body'), m.on('head')
    m.neck(h, [(.5, 11, -5), (.5, 6, -10), (.5, 2, -12)], 6, 5)
    s = m.skull(h, (.5, 5, -10), 5, 6, 5, 5, turn=(18, 0, 0))
    for x in SIDES:
        for k, (o, u, q) in enumerate(((8, 8, 1), (11, 15, 5), (6, 18, -2))):
            a = np.array([x * 1.8, -5.6, -1 - k])
            limb(s, 'horn', [a, a + V(x * o * .7, -u * .3, q * .3), a + V(x * o, -u * .75, q * .7), a + V(x * o * .6, -u, q)], [3 - .4 * k, 2.2, 1.3], bones(.12))
        m.jaw(h, (.5 + x * 1.2, 5.4, -10), 2, 9, m.pelt('head', .5), 32, turn=x * -12)
        m.stilt(b, (x * 4, 14, 2), 7, 11, (x * 11, 31, 4), 2.6, x)
        m.whips(b, [((x * 4, 8, 7), (x, -.7, .9))], 5, 3, 2.2)
    m.spine(b, [(.5, 6, -7), (.5, 4.6, 0), (.5, 6, 9)], 7, 8, 2.4, 7, sides=5)
    m.ribs(b, Zone_((-5, 6, -7), (6, 17, 8)), 6, .15, 1.1, -.9, .85, 3, 1.2, .3, 3)
    b.child('gut', (.5, 16, 0)).anim('pulse', 'x', .06, .13).mid(7, 5, 12, sac(VENOM, NECRO, 5))
    m.legs('hock', *LEGS4, spikes=6)
    return m


@taken('goat', 4)
def goat4():
    v = VIOLET
    m = Sculpt('goat', 4, [((0, 12, 0), 14)])
    m.hide('head', *FRONT).lift(HIND, 7, 3, 2.3)
    m.pose('body', (0, -12, 4), (-58, 0, 0), (1.15, 1.15, 1.1)).pose('head', (0, -26, 7))
    b, h, r = m.on('body'), m.on('head'), m.on('')
    # it stands upright under its own crown
    m.neck(h, [(.5, 14, -4), (.5, 8, -5), (.5, 3, -7)], 8, 6)
    s = m.skull(h, (.5, 4, -6), 7, 7, 6, 6, turn=(12, 0, 0), eyes=3)
    c = s.child('star', *seen(s, h, (.5, -15, -5))).anim('sway', 'y', 40, .05).anim('sway', 'py', 1, .07)
    c.mid(5, 5, 5, sac(v, NECRO, 5)).mid(3, 7, 3, core(v)).mid(7, 3, 3, core(v)).mid(3, 3, 7, core(v))
    for x in SIDES:  # it hangs between the horns
        for P, w, k in (((V(.5, -15, -5), V(.5 + x * 5, -12.6, -4.4), V(.5 + x * 9.6, -13, -4)), 1.6, m.raw), ((V(.5, -15, -5), V(.5 + x * 2.6, -9, -5.4), V(.5 + x * 2, -2, -6)), 1.4, m.dark)):
            limb(s, 'cord', [seen(s, h, p)[0] for p in P], [w, w * .8], k)
        for k, (o, u, q, w) in enumerate(((11, 11, 2, 4), (15, 20, 5, 4), (12, 28, 0, 3.6), (6, 27, -7, 3), (9, 18, -9, 2.6))):
            a = np.array([x * 2.2, -6.4, -k * 1.1])
            limb(s, 'horn', [a, a + V(x * o * .7, -u * .22, q * .3), a + V(x * o, -u * .65, q * .7), a + V(x * o * .55, -u, q)], [w, w * .8, w * .45], bones(.1))
        m.jaw(h, (.5 + x * 1.6, 4.4, -6), 3, 11, m.pelt('head', .6), 32, teeth_h=3, turn=x * -14)
        m.scythe(r, (x * 5, -10, 0), 9, 4, 14, 15, 4)
        m.arm(r, (x * 5, -4, -2), (x * 11, 2, -4), (x * 8, 10, -12), 3, 3, 7, None, -38, x)
        plate(r, (x * 6, -13, 2), (0, 0, x * 26), 7, 3, 8, .3, glow_mat=v)
        spike(r, (x * 7, -14, 2), (x, -1.2, .2), 9, 2.6)
    m.chest(r, Zone_((-5, -10, -4), (6, 8, 5)), 6, .05, .85, 5, 1.5, sway=5)
    limb(r, 'waist', [(.3, -3, -2), (.5, 3, 5), (.6, 6, 15)], [8, 11], m.raw, joint=m.dark)
    for x in SIDES:
        limb(r, 'cord', [(.5, -2, -4), (.5 + x * 1.6, -3.4, -2), (.5 + x * 2, -4, 1)], [1.8, 1.5], m.raw)
    m.spine(b, [(.5, 6, -9), (.5, 4, 0), (.5, 6, 9)], 9, 10, 3, 9, sides=6)
    m.tail(b, [(.5, 10, 8), (.5, 8, 15), (.5, 2, 20), (.5, -2, 26)], 4, 2.4, 'club')
    m.legs('hock', *HIND, spikes=7)
    return m


# ================================================================ horses
H = 'head_parts'


def horse_neck(m, wound=.3, open_=0, pairs=5, core_mat=None):
    """The throat has opened from the chin to the chest and carries teeth on both sides."""
    h = m.on(H)
    g = h.child('throat', (0, 2, -13), (-60, 0, 0))
    g.box(-1.5, -9, -.6, 3, 17, 2, maw)
    for i in range(3):
        g.child('gland', (0, -6 + 5 * i, -.7)).anim('pulse', 'x', .1, .25, i).mid(1, 2, 1, core(core_mat or m.lum))
    for x in SIDES:
        q = g.child('lip', (x * 1.4, 0, 0), (0, x * -open_, 0)).anim('attack', 'y', x * -26).anim('sway', 'y', x * 5, .13)
        q.box(-.5 if x > 0 else -1.5, -9, -2, 2, 17, 3, m.pelt(H, wound))
        for k in range(pairs):
            spike(q, (x * .4, -7.6 + 15 * k / (pairs - 1), -1.8), (-x * .9, 0, -.9), 3.4, 1.2)
    return g


@taken('horse', 1)
def horse1():
    m = Sculpt('horse', 1, [((5, 6, -6), 5), ((-5, 8, 4), 5), ((0, 3, 4), 5), ((2, -5, -16), 3)])
    b, h, k = m.on('body'), m.on(H), m.on('head')
    # the mane stands up: it is made of bone
    m.spine(h, [(0, -8.6, -12), (0, -4, -9), (0, 2, -5)], 7, 5, 1.5, up=(0, -.8, 1))
    m.eyes(k, ((3, -5.6, -15), (1, -.2, -.3), 3), ((2.4, -2.6, -17.6), (1, 0, -.6), 2), ((-3, -5, -14), (-1, -.2, -.3), 2))
    for i in range(3):
        m.eyes(h, ((2, 1 + 2.6 * i, -11 + i * 1.4), (1, 0, -.4), 2))
    m.jaw(k, (0, -.4, -16), 3, 7, m.pelt('head', .3), 22, teeth_h=1, tongue=3)
    m.bulge(b, m.zone('body'), (.95, .2, -.4), 3)
    m.whips(b, [((4.6, 4, -4), (.9, -1, .3)), ((-4.6, 5, 5), (-1, -.6, .5)), ((-3, 3, 7), (-.5, -1, .7))], 5, 3, 2)
    m.sacs(b, [((-5.2, 6, -2), 1.8), ((-5.4, 8.8, .6), 1.5), ((-5.2, 7, 3), 1.3)])
    return m


@taken('horse', 2)
def horse2():
    m = Sculpt('horse', 2, [((5, 6, -4), 8), ((-5, 8, 4), 8), ((0, 3, 4), 7), ((2, -5, -16), 4)])
    m.pose(H, (0, 0, 0), (-10, 0, 0))
    b, h, k = m.on('body'), m.on(H), m.on('head')
    horse_neck(m, .3, 24)
    m.spine(h, [(0, -8.6, -12), (0, -4, -8.6), (0, 2, -4.6)], 7, 7, 1.9, 4, up=(0, -.8, 1))
    m.jaw(k, (0, -.4, -15), 4, 8, m.pelt('head', .4), 32, tongue=5)
    fang_row(k, (0, .6, -22.6), (0, 0, 0), 4, 2, 1)
    m.eyes(k, ((3, -5.6, -15), (1, -.2, -.3), 3), ((-3, -5.6, -15), (-1, -.2, -.3), 3), ((0, -8, -15.6), (0, -1, -.6), 2))
    m.ribs(b, m.zone('body'), 6, .1, .95, -.7, .8, 2.2, 1.2, .5, 3)
    m.spine(b, [(0, 3, -9), (0, 2, 0), (0, 3, 9)], 7, 7, 2.2, 6)
    for i, x in enumerate((-1, 0, 1)):
        tentacle(b, (x, 5, 9.6), (x * .6, .1, 1), 6, 3, 2.2, .7, (-9, 6 * x), 11, i, tip='bone')
    m.whips(b, [((4.4, 3.6, -6), (.8, -1, .3)), ((-4.4, 3.6, -6), (-.8, -1, .3))], 6, 3, 2.4)
    m.hooves(*LEGS4)
    m.brawn(*FRONT, y1=.5)
    return m


@taken('horse', 3)
def horse3():
    m = Sculpt('horse', 3, [((0, 8, 0), 12)])
    m.hide('head_parts', 'body/tail').lift(LEGS4, 2, .8, 1.3)
    m.pose('body', (0, -2, 0)).pose(H, (0, -3, 0))
    b, h = m.on('body'), m.on(H)
    # the neck is one long upright mouth; the skull has been pushed back over it
    m.neck(h, [(0, 6, -8), (0, 0, -9), (0, -7, -8)], 7, 5)
    h.child('gullet', (0, -1, -12), (-14, 0, 0)).box(-2, -9, 0, 4, 19, 3, maw).mid(2, 12, 1, core(m.lum), .1, (0, 0, -.2))
    for x in SIDES:
        q = h.child('half', (x * 2.4, -1, -10), (-14, x * -36, 0)).anim('attack', 'y', x * -30).anim('sway', 'y', x * 5, .13).anim('aggro', 'y', x * -10)
        q.box(-1.5, -10, -7, 3, 20, 7, m.pelt(H, .3)).box(-1.5 - x * .6, -9, -6.4, 3, 18, 6, maw)
        for k in range(7):
            spike(q, (-x * .4, -8.6 + 2.9 * k, -6.8), (-x * .8, 0, -.8), 4.4, 1.5)
        for k in range(3):
            m.eyes(q, ((x * 1.5, -7 + 5 * k, -4), (x, 0, -.4), 3 - k % 2))
    s = m.skull(h, (0, -8, -7), 6, 6, 5, 6, turn=(-34, 0, 0))
    m.jaw(s, (0, .6, -1), 5, 10, m.dark, 26, tongue=4)
    m.spine(h, [(0, -13, -4), (0, -6, -4), (0, 2, -3)], 7, 8, 2.4, 5, up=(0, -.5, 1))
    m.ribs(b, m.zone('body'), 7, .1, 1.1, -.8, .85, 3, 1.4, .35, 3)
    b.child('gut', (0, 13, 1)).anim('pulse', 'x', .05, .13).mid(7, 5, 16, sac(VENOM, NECRO, 5))
    m.spine(b, [(0, 3, -10), (0, 1.6, 0), (0, 3, 10)], 8, 9, 2.8, 8, sides=5)
    for i, x in enumerate((-1, 0, 1)):
        tentacle(b, (x, 5, 9.6), (x * .8, -.3, 1), 7, 3, 2.8, .8, (-8, 6 * x), 11, i, m.dark, 'bone')
    m.legs('hock', *LEGS4, spikes=6)
    return m


@taken('horse', 4)
def horse4():
    v = VIOLET
    m = Sculpt('horse', 4, [((0, 8, 0), 16)])
    m.hide('head_parts', 'body/tail').lift(LEGS4, 6, 2, 1.5)
    m.pose('body', (0, -6, 0), (0, 0, 0), (1.25, 1.1, 1.05)).pose(H, (0, -6, -3), (24, 0, 0))
    b, h = m.on('body'), m.on(H)
    # the mount: a skull with a jaw in two halves
    m.neck(h, [(0, 5, -7), (0, 0, -11), (0, -4, -15)], 8, 6)
    s = m.skull(h, (0, -1, -13), 7, 7, 6, 7, turn=(4, 0, 0), eyes=3)
    for x in SIDES:
        m.jaw(h, (x * 1.8, -.6, -13), 3, 12, m.dark, 30, teeth_h=3, turn=x * -12)
        spike(s, (x * 3, -6, -2), (x * .7, -1, .8), 8, 2.4, -10)
    m.spine(h, [(0, -8, -14), (0, -5, -9), (0, 1, -4)], 6, 8, 2.6, 5, up=(0, -.8, 1))
    # the rider grew out of its back and has no legs of its own
    m.mass(b, (0, -4, -3), 9, 13, 7)
    m.mass(b, (0, -12, -4), 13, 8, 8, phase=2)
    m.chest(b, Zone_((-6, -14, -7), (6, 2, 0)), 5, .05, .85, 5, 1.6, sway=5)
    m.neck(b, [(0, -14, -3), (0, -18, -4), (0, -21, -7)], 5, 4)
    k = m.skull(b, (0, -19, -5), 6, 6, 6, 2, turn=(8, 0, 0), eyes=2)
    m.jaw(b, (0, -18.6, -6), 5, 7, m.dark, 26)
    m.horns(k, (2.4, -5.4, -2), 7, 13, 3, 3)
    for x in SIDES:
        plate(b, (x * 8, -16, -3), (0, 0, x * 26), 8, 3, 8, .3, glow_mat=v)
        spike(b, (x * 9, -17, -3), (x, -1.2, .2), 9, 2.6)
        m.scythe(b, (x * 7, -13, -4), 9, 2, 15, 20, 4)
        m.arm(b, (x * 5, -7, -5), (x * 10, -2, -9), (x * 5, 0, -16), 2.6, 3, 6, None, -30, x)
    m.spine(b, [(0, -16, 1), (0, -8, 2), (0, 0, 2), (0, 2, 9)], 8, 9, 2.8, 8, up=(0, -.6, 1), sides=5)
    m.ribs(b, m.zone('body'), 6, .15, 1.15, -.7, .85, 3.4, 1.6, .3, 3)
    m.sacs(b, [((0, 13.4, -4), 3), ((0, 13.6, 2), 3.4), ((0, 13.2, 7), 2.6)], v)
    m.tail(b, [(0, 5, 9), (0, 3, 17), (0, -6, 22), (0, -16, 20)], 4.4, 2.2, 'blade')
    m.legs('hock', *LEGS4, spikes=7)
    return m


# ---------------------------------------------------------------- donkey: it still carries things
def ear_feeler(m, k, x, n, length, w, eye_, up=1.0):
    parts = tentacle(k, (x * 2, -7, -13), (x * .7, -up, .1), n, length, w, max(1, w * .5), (-6, 7 * x), 12, x, m.dark)
    eye(parts[-1], (0, length - .4, 0), (0, 1, -.8), eye_)


@taken('donkey', 1)
def donkey1():
    m = Sculpt('donkey', 1, [((5, 6, -6), 5), ((-5, 8, 2), 6), ((0, 3, 4), 5), ((2, -5, -16), 3)])
    m.hide('left_ear', 'right_ear')
    b, h, k = m.on('body'), m.on(H), m.on('head')
    for x in SIDES:
        ear_feeler(m, k, x, 5, 2, 2, 2)
    m.eyes(k, ((-3, -5, -15), (-1, -.2, -.3), 3))
    m.jaw(k, (0, -.4, -16), 3, 7, m.pelt('head', .3), 20, teeth_h=1)
    # first load
    for p, r in (((5.4, 5, 2), 2.4), ((5.8, 8.4, 4), 1.9), ((5.6, 8, -.4), 1.6), ((-5.4, 5.6, 4), 2.2), ((-5.6, 8.6, 1.6), 1.7)):
        egg(b, p, r, p[1])
    m.bulge(b, m.zone('body'), (0, -.02, .3), 3.4)
    m.whips(b, [((3, 3, 7), (.6, -1, .6)), ((-4, 4, -8), (-.9, -.8, -.2))], 5, 3, 2)
    m.spine(h, [(0, -6, -10), (0, 3, -4.6)], 5, 4, 1.3, up=(0, -.8, 1))
    return m


@taken('donkey', 2)
def donkey2():
    m = Sculpt('donkey', 2, [((5, 6, -6), 7), ((-5, 8, 2), 8), ((0, 3, 4), 8), ((2, -5, -16), 4)])
    m.hide('left_ear', 'right_ear')
    m.pose(H, (0, 1, -1), (12, 0, 0))
    b, h, k = m.on('body'), m.on(H), m.on('head')
    for x in SIDES:
        ear_feeler(m, k, x, 6, 3, 2.8, 3)
        m.jaw(k, (x * 1.2, -.4, -15), 2, 8, m.pelt('head', .4), 28, turn=x * -14)
        # saddlebags of flesh
        c = b.child('bag', (x * 6.4, 7, 3)).anim('pulse', 'x', .04, .1, x)
        c.mid(4, 9, 11, m.raw).mid(5, 7, 9, m.raw)
        for i in range(3):
            limb(b, 'strap', [(x * 3, 2.6, -1 + 4 * i), (x * 8, 3.4, -1 + 4 * i), (x * 9, 8, -1 + 4 * i), (x * 5, 12.4, -1 + 4 * i)], [1.4, 1.3, 1.1], bones(.1))
        egg(b, (x * 8.6, 6, 1), 2.2, x, hatch=(x, -.3, -.3) if x > 0 else None)
        egg(b, (x * 8.8, 8.6, 5), 1.9, x + 1)
    tentacle(k, (0, -.6, -17), (0, .4, -1), 6, 2, 1.8, .7, (8, 4), 14)
    m.eyes(k, ((3, -5, -15), (1, -.2, -.3), 3), ((-3, -5, -15), (-1, -.2, -.3), 3))
    m.spine(h, [(0, -8, -11), (0, 3, -4.6)], 6, 6, 1.8, 4, up=(0, -.8, 1))
    m.spine(b, [(0, 3, -10), (0, 3, -2)], 3, 6, 2.2, 6)
    m.bulge(b, m.zone('body'), (0, -.05, .35), 4.6, squash=.6)
    m.feet(*LEGS4, length=4)
    return m


@taken('donkey', 3)
def donkey3():
    m = Sculpt('donkey', 3, [((0, 8, 0), 12)])
    m.hide('head_parts').lift(LEGS4, 1, 1.4, 1.5)
    m.pose('body', (0, -1, 0)).pose(H, (0, 1, 0))
    b, h = m.on('body'), m.on(H)
    # the ears have become jaws and the head between them only looks
    m.neck(h, [(0, 5, -8), (0, 1, -12), (0, -3, -13)], 7, 6)
    m.mass(h, (0, -4, -15), 8, 8, 8, m.pelt('head', .5))
    for x in SIDES:
        q = h.child('ear_jaw', (x * 3, -6, -16), (-52, x * -26, x * 14)).anim('attack', 'x', 40).anim('attack', 'y', x * 22).anim('sway', 'x', 5, .14, x)
        q.box(-2.5, -1.5, -15, 5, 3, 15, m.pelt('left_ear', .3)).box(-2 - x * .4, -1, -14.4, 4, 2, 14, maw)
        for k in range(6):
            spike(q, (-x * 2.4, 0, -2.6 - 2.3 * k), (-x, .2, -.4), 3.6, 1.3)
        spike(q, (0, 0, -14.6), (-x * .4, .5, -1), 6, 2.2, 12)
        m.eyes(h, ((x * 2.2, -5, -19), (x * .3, -.2, -1), 3), ((x * 1.6, -1.6, -18.8), (x * .2, .3, -1), 2))
        # cages on both sides
        for i in range(4):
            limb(b, 'cage', [(x * 4, 1, -4 + 4 * i), (x * 11, 2, -4 + 4 * i), (x * 12, 9, -4 + 4 * i), (x * 5, 14, -4 + 4 * i)], [1.8, 1.7, 1.4], bones(.12))
        egg(b, (x * 8, 5, -1), 3, x, hatch=(x, -.4, -.5))
        egg(b, (x * 8, 9, 4), 3.2, x + 1, hatch=(x, .1, .3))
        egg(b, (x * 7.6, 4.4, 6), 2.4, x + 2)
    fang_row(h, (0, -.6, -18.9), (0, 0, 0), 6, 3, 1)
    m.spine(h, [(0, -8, -12), (0, 2, -4)], 5, 7, 2.2, 5, up=(0, -.8, 1))
    m.bulge(b, m.zone('body'), (0, -.1, .2), 6, squash=.7)
    for p, r in (((0, -2, 2), 3.4), ((3, -.4, 6), 2.6), ((-3, -.6, -1), 2.6)):
        egg(b, p, r, p[2], hatch=(p[0] * .2, -1, 0))
    m.tail(b, [(0, 5, 9), (0, 6, 15), (0, 2, 20), (0, -5, 21)], 3.4, 2, 'eye')
    m.legs('pillar', *LEGS4, spikes=6)
    return m


@taken('donkey', 4)
def donkey4():
    v = VIOLET
    m = Sculpt('donkey', 4, [((0, 8, 0), 16)])
    m.hide('head_parts', 'body').lift(LEGS4, 3, 3, 1.8)
    m.pose('body', (0, -6, 0)).pose(H, (0, -3, -4))
    b, h = m.on('body'), m.on(H)
    # a walking brood house: the load has swallowed the animal
    m.mass(b, (0, 6, 0), 18, 13, 25)
    m.mass(b, (0, -4, 2), 15, 12, 18, phase=1)
    m.mass(b, (0, -13, 3), 10, 10, 12, phase=2)
    rng = np.random.default_rng(4)
    for i in range(16):
        a, y = i * 2.4, -15 + 20 * (i / 15)
        r = 5.4 + 4.6 * (i / 15)
        p = V(np.sin(a) * r, y, 2 + np.cos(a) * (r + 2))
        egg(b, p, 2.2 + 1.2 * rng.random(), i, v if i % 3 else VENOM, hatch=(p[0], -2, p[2] - 2) if i % 3 == 0 else None)
    for x in SIDES:
        for i in range(5):
            z = -9 + 5 * i
            limb(b, 'cage', [(x * 8, 11, z), (x * 14, 5, z), (x * 12.6, -6, z * .8 + 1), (x * 5, -17, z * .5 + 2)], [2.4, 2.1, 1.4], bones(.1), hinge=[('sway', 'z', x * 3, .07, i)])
        m.stilt(b, (x * 8, 8, -4), 12, 12, (x * 21, 30, -14), 3.6, x)
        m.stilt(b, (x * 8, 8, 9), 12, 12, (x * 21, 30, 16), 3.6, x + 2)
        q = h.child('ear_jaw', (x * 4, -5, -16), (-40, x * -34, x * 14)).anim('attack', 'x', 36).anim('attack', 'y', x * 26).anim('sway', 'x', 5, .14, x)
        q.box(-3, -2, -20, 6, 4, 20, m.pelt('left_ear', .4)).box(-2.5 - x * .4, -1.4, -19, 5, 3, 19, maw)
        for k in range(8):
            spike(q, (-x * 3, 0, -2.6 - 2.3 * k), (-x, .2, -.4), 5, 1.7)
        spike(q, (0, 0, -19.6), (-x * .4, .5, -1), 9, 3, 12)
        m.on(HIND[0 if x < 0 else 1]).child('haunch', m.zone(HIND[0 if x < 0 else 1])(0, 0, 0) + V(0, -2, 0)).mid(8, 13, 9, m.raw).mid(7, 15, 7, m.dark)
    m.mass(h, (0, -3, -15), 11, 11, 10)
    for i in range(7):
        a = np.radians(-90 + i * 30)
        m.eyes(h, ((np.sin(a) * 4.2, -4 - np.cos(a) * 3.2, -19.6), (np.sin(a) * .4, -np.cos(a) * .4, -1), 3 if i % 2 == 0 else 2))
    m.lamprey(h, (0, 0, -20), (0, .1, -1), 2.4, 2)
    m.legs('pillar', *LEGS4, spikes=7)
    return m


# ---------------------------------------------------------------- mule: two animals in one, and neither agrees
@taken('mule', 1)
def mule1():
    m = Sculpt('mule', 1, [((5, 6, -8), 6), ((-5, 8, 4), 6), ((0, 3, 0), 5), ((-3, 2, -10), 4)])
    b, h, k = m.on('body'), m.on(H), m.on('head')
    # a second face looks out of the neck
    q = h.child('face', (2, 3, -11), (10, -58, 0)).anim('sway', 'y', 6, .08)
    q.box(-2.5, -3, -5, 5, 6, 6, m.pelt('head', .4)).box(-1.5, -.6, -8, 3, 3, 4, m.pelt('head', .5))
    m.eyes(q, ((1.4, -1.4, -5), (.2, 0, -1), 2), ((-1.4, -1.4, -5), (-.2, 0, -1), 2))
    fang_row(q, (0, 2, -8), (0, 0, 0), 3, 2, 1)
    m.eyes(k, ((-3, -5, -15), (-1, -.2, -.3), 3))
    m.spine(b, [(0, 3, -8), (0, 3, 8)], 6, 4, 1.7)
    m.whips(b, [((4.6, 5, 3), (1, -.6, .3)), ((-4.6, 4, -4), (-1, -.8, .3))], 5, 3, 2)
    m.jaw(k, (0, -.4, -16), 3, 7, m.pelt('head', .3), 20, teeth_h=1)
    m.sacs(b, [((-5.2, 7, 2), 1.7), ((-5.4, 9.6, 4), 1.4)])
    return m


def small_head(m, h, pts, w0, w1, yaw, size=1.0, skull=False, eyes=2):
    """A neck with a mule's head on it."""
    parts = m.neck(h, pts, w0, w1, sway=4)
    e = parts[-1].child('small_head', (0, np.linalg.norm(np.subtract(pts[-1], pts[-2])) * .5, 0), aim_down(0), size)
    if skull:
        s = m.skull(e, (0, 1.6, -1), 5, 6, 5, 5, turn=(16, yaw, 0), eyes=eyes)
        m.jaw(e, (0, 2, -2), 4, 9, m.dark, 32, tongue=4)
        return s
    q = e.child('mule', (0, 0, 0), (16, yaw, 0))
    q.box(-3, -4, -6, 6, 6, 7, m.pelt('head', .3)).box(-2, -2, -11, 4, 4, 6, m.pelt('head', .3))
    for x in SIDES:
        q.child('ear', (x * 1.8, -3.6, -.6), (-14, 0, x * 16)).box(-1, -6, -.5, 2, 6, 1, m.pelt('left_ear', .3))
    m.eyes(q, ((3, -2, -4), (1, -.1, -.4), eyes), ((-3, -2, -4), (-1, -.1, -.4), eyes))
    fang_row(q, (0, 1.6, -10.9), (0, 0, 0), 4, 2, 1)
    m.jaw(q, (0, 2, -4), 4, 7, m.pelt('head', .4), 28)
    return q


@taken('mule', 2)
def mule2():
    m = Sculpt('mule', 2, [((5, 6, -8), 8), ((-5, 8, 4), 8), ((0, 3, 0), 7), ((-3, 2, -10), 5)])
    m.pose(H, (-1.6, 0, 0), (0, 14, 6))
    b, h, k = m.on('body'), m.on(H), m.on('head')
    small_head(m, b, [(3, 6, -9), (7, 1, -14), (9, -3, -18)], 5, 4, 0, .9)
    m.jaw(k, (0, -.4, -16), 4, 8, m.pelt('head', .4), 30, tongue=4)
    m.eyes(k, ((-3, -5, -15), (-1, -.2, -.3), 3), ((3, -5.4, -15), (1, -.2, -.3), 3))
    m.spine(b, [(0, 3, -10), (0, 2, 0), (0, 3, 9)], 7, 6, 2.1, 6)
    m.spine(h, [(0, -8, -11), (0, 3, -4.6)], 5, 5, 1.6, 4, up=(0, -.8, 1))
    m.ribs(b, m.zone('body'), 5, .1, .95, -.3, .85, 2.2, 1.2, .5, 3)
    m.whips(b, [((4.6, 4, 4), (1, -.8, .4)), ((-4.6, 4, 4), (-1, -.8, .4))], 6, 3, 2.3)
    m.bulge(b, m.zone('body'), (.9, .1, -.8), 3.6)
    m.feet(*LEGS4, length=4)
    m.brawn(*FRONT, y1=.45)
    return m


@taken('mule', 3)
def mule3():
    m = Sculpt('mule', 3, [((0, 8, 0), 12)])
    m.hide('head_parts', 'body/tail').lift(LEGS4, 2, 1, 1.4)
    m.pose('body', (0, -2, 0))
    b = m.on('body')
    # two in front, one behind: it never has to turn around
    for x in SIDES:
        s = small_head(m, b, [(x * 2, 7, -10), (x * 6, 0, -14), (x * 8, -7, -18)], 6, 4.6, 0, 1.05, x < 0, 3)
        limb(s, 'horn', [(0, -5.4, -3), (0, -9, -5), (0, -13, -4)], [2.4, 1.5], bones(.12))
    small_head(m, b, [(0, 6, 9), (0, 0, 15), (0, -5, 20)], 5, 4, 180, 1.0, False, 3)
    m.mass(b, (0, 6, -9), 11, 11, 8)
    m.spine(b, [(0, 2, -11), (0, 1, 0), (0, 2, 9)], 9, 9, 2.8, 8, sides=5)
    m.ribs(b, m.zone('body'), 6, .1, 1.1, -.4, .85, 3, 1.4, .35, 3)
    b.child('gut', (0, 13, 1)).anim('pulse', 'x', .05, .13).mid(7, 5, 15, sac(VENOM, NECRO, 5))
    m.lamprey(b, (0, 7, -13.4), (0, 0, -1), 2.8, 3)
    m.feet(*LEGS4, length=5)
    m.greaves(*LEGS4, spikes=6)
    return m


@taken('mule', 4)
def mule4():
    v = VIOLET
    m = Sculpt('mule', 4, [((0, 8, 0), 16)])
    m.hide('head_parts', 'body/tail', 'body').lift(LEGS4, 6, 2.4, 1.6)
    m.pose('body', (0, -7, 0))
    b = m.on('body')
    m.mass(b, (0, 7, -7), 17, 14, 13)
    m.mass(b, (0, 7, 5), 14, 12, 15, phase=2)
    # four heads face each other in the middle, around what they all serve
    c = b.child('star', (0, -13, 0)).anim('sway', 'y', 60, .04).anim('sway', 'py', 1.4, .06)
    c.box(-1, 2, -1, 2, 14, 2, m.raw)  # it grew out of the back
    c.mid(6, 6, 6, sac(v, NECRO, 5)).mid(3, 9, 3, core(v)).mid(9, 3, 3, core(v)).mid(3, 3, 9, core(v))
    for x in SIDES:
        s = small_head(m, b, [(x * 4, 3, -10), (x * 10, -8, -16), (x * 11, -18, -17), (x * 8, -23, -21)], 6.4, 5, x * -14, 1.25, True, 3)
        m.horns(s, (2, -5.6, -2), 5, 9, 3, 2.6, False)
        k = small_head(m, b, [(x * 4, 3, 9), (x * 9, -6, 15), (x * 9, -14, 17), (x * 7, -18, 21)], 5.6, 4.4, 180 + x * 14, 1.1, False, 3)
        limb(k, 'horn', [(0, -4, -3), (0, -9, -5), (0, -13, -3)], [2.4, 1.5], bones(.12))
        m.stilt(b, (x * 7, 10, 0), 10, 10, (x * 18, 31, 2), 3.4, x)
        plate(b, (x * 8, 0, -7), (0, 0, x * 30), 8, 3, 11, .3, glow_mat=v)
        spike(b, (x * 9, -1, -8), (x, -1.2, -.1), 9, 2.8)
    m.flower(b, (0, 7, -13), (0, .1, -1), 4.4, 8, 6, None, 5, 46, 26, tongue=7)
    m.ribs(b, Zone_((-7, 1, 0), (7, 13, 12)), 5, .2, 1.1, -.9, .9, 3.4, 1.7, .3, 3)
    m.spine(b, [(0, 0, -10), (0, 0, 0), (0, 1, 10)], 7, 5, 3, 11, sides=6)
    m.sacs(b, [((0, 14, -4), 3), ((0, 14, 3), 3.4), ((0, 13.4, 9), 2.6)], v)
    m.legs('pillar', *LEGS4, spikes=7)
    return m


# ---------------------------------------------------------------- skeleton horse: a lantern that runs
@taken('skeleton_horse', 1)
def skeleton_horse1():
    m = Sculpt('skeleton_horse', 1, [((0, 8, -4), 5), ((2, -5, -16), 3)], cover=.16)
    b, h, k = m.on('body'), m.on(H), m.on('head')
    c = b.child('lantern', (0, 8.6, -4)).anim('pulse', 'x', .1, .16)
    c.mid(4, 5, 6, sac(TEAL, NECRO, 4)).mid(2, 7, 3, sac(TEAL, NECRO, 4))
    for i, (p, q) in enumerate((((0, 5, -8), (0, -2, -13)), ((2, 5, 0), (4.6, 3, 8)), ((-2, 6, 0), (-4.6, 5, 7)), ((2, 11, -4), (4, 15, -8)), ((-2, 11, -4), (-4, 15, -8)))):
        limb(b, 'root', [p, tuple((V(*p) + V(*q)) / 2 + V(0, 1.4, 0)), q], [1.6, 1.1], m.dark)
    m.eyes(k, ((2.6, -5, -15), (1, -.1, -.5), 3), ((-2.6, -5, -15), (-1, -.1, -.5), 2))
    m.spine(h, [(0, -8, -11), (0, 2, -5)], 6, 5, 1.3, up=(0, -.8, 1))
    m.whips(b, [((0, 4, 8), (.3, -.8, 1)), ((3, 4, 4), (.9, -1, .2))], 5, 3, 1.7)
    for l in FRONT:
        z = m.zone(l)
        tumour(m.on(l), z(0, .35, 0), 2.2, m.raw, .04)
    return m


@taken('skeleton_horse', 2)
def skeleton_horse2():
    m = Sculpt('skeleton_horse', 2, [((0, 8, -4), 8), ((2, -5, -16), 4)], cover=.24)
    b, h, k = m.on('body'), m.on(H), m.on('head')
    c = b.child('lantern', (0, 8, -3)).anim('pulse', 'x', .08, .16)
    c.mid(6, 7, 9, sac(TEAL, NECRO, 4)).mid(4, 9, 6, sac(TEAL, NECRO, 4)).mid(3, 3, 11, core(TEAL))
    m.ribs(b, m.zone('body'), 6, 0, 1.1, -.85, .6, 3.4, 1.2, .3, 6)
    m.jaw(k, (0, -.4, -15), 4, 8, bone(.1, .9, .2), 34, tongue=6)
    m.eyes(k, ((2.6, -5, -15), (1, -.1, -.5), 3), ((-2.6, -5, -15), (-1, -.1, -.5), 3))
    m.spine(h, [(0, -8, -11), (0, -2, -7), (0, 3, -4)], 7, 8, 1.8, 3, up=(0, -.8, 1))
    m.spine(b, [(0, 3, -9), (0, 3, 9)], 7, 7, 2, 4)
    for i, x in enumerate((-1.4, 0, 1.4)):
        tentacle(b, (x, 4, 9), (x * .4, 0, 1), 6, 3, 1.8, .6, (-8, 5 * x), 12, i, tip='bone')
    for l in LEGS4:
        z = m.zone(l)
        g = m.on(l)
        limb(g, 'sinew', [z(-.6, 0, -.6), z(.9, .35, .7), z(-.8, .65, -.5), z(.5, .95, .5)], [1.4, 1.2, 1], m.dark)
    m.feet(*LEGS4, length=4, w=1.1)
    return m


def bone_wings(m, b, at, s=1.0, web=True, up=0, holes=.32, w=2.4):
    for x in SIDES:
        p = V(at[0] * x, at[1], at[2])
        ends = [p + V(x * 9, -17 - up, -3) * s, p + V(x * 17, -13 - up, 3) * s, p + V(x * 20, -4 - up, 9) * s, p + V(x * 15, 4, 13) * s]
        if web:
            m.wing(b, p, ends, w, holes=holes)
        else:
            for i, e in enumerate(ends):
                limb(b, 'wing_bone', [p, (p + e) / 2 + V(0, -3, 0) * s, e], [w - .2 * i, w * .6], bones(.15), hinge=[('sway', 'z', x * 4, .08, i * .5), ('attack', 'z', -x * 22)])


@taken('skeleton_horse', 3)
def skeleton_horse3():
    m = Sculpt('skeleton_horse', 3, [((0, 8, -4), 12)], cover=.36)
    m.lift(LEGS4, 3, .6, 1.2)
    m.pose('body', (0, -3, 0)).pose(H, (0, -3, 0), (-14, 0, 0))
    b, h, k = m.on('body'), m.on(H), m.on('head')
    c = b.child('lantern', (0, 8, -2)).anim('pulse', 'x', .07, .16)
    c.mid(8, 8, 12, sac(TEAL, NECRO, 5)).mid(6, 11, 8, sac(TEAL, NECRO, 5)).mid(4, 4, 15, core(TEAL))
    m.ribs(b, m.zone('body'), 7, 0, 1.2, -.95, .7, 4.4, 1.5, .25, 6)
    bone_wings(m, b, (4, 3, -5), .9, False)
    for x in SIDES:
        m.jaw(k, (x * 1.3, -.4, -15), 2, 9, bone(.1, .9, .2), 32, turn=x * -14, teeth_h=3)
        spike(k, (x * 2.4, -7.6, -13), (x * .8, -1, .5), 8, 2, -10)
        m.eyes(k, ((x * 2.8, -5, -15), (x, -.1, -.6), 3))
    tentacle(k, (0, -.6, -16), (0, .4, -1), 7, 2, 1.8, .7, (8, 5), 15, 0, m.dark, 'bone')
    m.eyes(k, ((0, -8, -15.4), (0, -1, -.7), 3))
    m.spine(h, [(0, -8, -11), (0, -2, -7), (0, 3, -4)], 7, 10, 2.4, 5, up=(0, -.8, 1))
    m.spine(b, [(0, 3, -10), (0, 2, 0), (0, 3, 10)], 9, 9, 2.6, 6)
    for i, x in enumerate((-1.4, 0, 1.4)):
        tentacle(b, (x, 4, 9), (x * .5, -.2, 1), 8, 3, 2.4, .7, (-6, 5 * x), 12, i, m.dark, 'bone')
    m.legs('bone', *LEGS4, spikes=6)
    return m


@taken('skeleton_horse', 4)
def skeleton_horse4():
    v = VIOLET
    m = Sculpt('skeleton_horse', 4, [((0, 8, -4), 16)], cover=.5)
    m.hide('head_parts').lift(LEGS4, 7, 1.6, 1.4)
    m.pose('body', (0, -8, 0), (-14, 0, 0), 1.15).pose(H, (0, -13, 0))
    b, h = m.on('body'), m.on(H)
    c = b.child('lantern', (0, 8, -1)).anim('pulse', 'x', .06, .16)
    c.mid(10, 9, 15, sac(v, NECRO, 5)).mid(7, 13, 11, sac(v, NECRO, 5)).mid(5, 5, 19, core(v))
    m.ribs(b, m.zone('body'), 8, -.05, 1.25, -1, .8, 6, 1.9, .2, 6)
    # wings of bone and torn skin
    bone_wings(m, b, (4, 2, -6), 1.45, True, 4, w=3.4)
    P = [(0, 6, -8), (0, -1, -12), (0, -9, -12), (0, -14, -15)]
    for i, p in enumerate(curve(P, 8)):
        h.child('vertebra', p, (30 - i * 8, 0, 0)).mid(5 - i // 3, 2, 4, bone(.2, .9, .2))
        if i:
            spike(h, V(*p) + V(0, -.6, 1.6), (0, -.6, 1), 10 - i * .6, 2.2)
    limb(h, 'marrow', P, [2.6, 2.4, 2.2], sac(v, NECRO, 4))
    s = m.skull(h, (0, -11, -13), 7, 7, 6, 7, turn=(16, 0, 0), eyes=3, teeth_h=3)
    m.horns(s, (2.6, -6.4, -2), 9, 15, 6, 3.2)
    for x in SIDES:
        m.jaw(h, (x * 1.8, -10.4, -13), 3, 12, bone(.1, .9, .2), 34, turn=x * -14, teeth_h=3)
        spike(h, (x * 2.8, -11.6, -15), (x, .2, .3), 6, 2)
    m.eyes(s, ((0, -7, -5.6), (0, -.8, -1), 3))
    m.spine(b, [(0, 3, -9), (0, 2, 0), (0, 3, 10)], 8, 12, 3.2, 8, sides=6)
    m.tail(b, [(0, 4, 9), (0, 4, 18), (0, -2, 26), (0, -11, 30), (0, -20, 28)], 4, 2, 'blade', plates=False)
    m.legs('bone', *LEGS4, spikes=7)
    return m


# ---------------------------------------------------------------- zombie horse: rotten through, and something eats its way out
@taken('zombie_horse', 1)
def zombie_horse1():
    m = Sculpt('zombie_horse', 1, [((5, 10, 0), 6), ((-5, 9, 4), 6), ((0, 3, 4), 5), ((2, -5, -16), 3), ((0, 13, 0), 7)])
    b, h, k = m.on('body'), m.on(H), m.on('head')
    # the belly hangs and moves
    b.child('belly', (0, 13.4, 0)).anim('pulse', 'x', .06, .13).mid(8, 4, 13, m.pelt('body', .4)).mid(6, 6, 9, sac(VENOM, NECRO, 5))
    hatchling(b, (4.6, 11, -2), (1, .2, -.3), .7, 0)
    hatchling(b, (-4.6, 10, 4), (-1, .1, .2), .6, 2)
    m.ribs(b, Zone_((-5, 3, -4), (5, 13, 6)), 3, .3, .9, -.6, .6, 1, 1, .8)
    m.jaw(k, (1, -.4, -16), 3, 7, m.pelt('head', .5), 34, teeth_h=1, turn=14, roll=8)
    m.eyes(k, ((3, -5.4, -15), (1, -.2, -.3), 3))
    m.whips(b, [((3, 3, 6), (.6, -1, .6)), ((-4.6, 5, -5), (-1, -.7, .1))], 5, 3, 2)
    m.sacs(h, [((2, 2, -11), 1.5), ((2.2, 4.6, -9), 1.3), ((-2, 0, -12), 1.3)])
    return m


@taken('zombie_horse', 2)
def zombie_horse2():
    m = Sculpt('zombie_horse', 2, [((5, 10, 0), 9), ((-5, 9, 4), 9), ((0, 3, 4), 7), ((0, 8, -12), 6), ((0, 13, 0), 8)])
    m.pose(H, (0, 0, 0), (8, 0, 10))
    b, h, k = m.on('body'), m.on(H), m.on('head')
    # a mouth where the chest was
    g = b.child('chest_mouth', (0, 8.6, -12))
    g.box(-4, -3.6, -.4, 8, 8, 2, maw).mid(3, 3, 1, core(m.lum), 0, (0, 0, -.6)).anim('pulse', 'x', .03, .2)
    for x in SIDES:
        q = g.child('lip', (x * 4, 0, 0), (0, x * -30, 0)).anim('attack', 'y', x * -30).anim('sway', 'y', x * 5, .14)
        q.box(-3 if x > 0 else 0, -5, -3, 3, 10, 3, m.pelt('body', .3))
        for i in range(4):
            spike(q, (-x * 2.4, -3.6 + 2.4 * i, -2.6), (-x, 0, -.6), 3.4, 1.4)
    b.child('belly', (0, 13.6, 1)).anim('pulse', 'x', .06, .13).mid(9, 5, 15, sac(VENOM, NECRO, 5))
    for p, d in (((5, 11, 2), (1, .1, -.2)), ((-5, 9, 5), (-1, -.1, .3)), ((-4, 3.4, 2), (-.6, -1, .1)), ((3, 3, 6), (.4, -1, .4))):
        hatchling(b, p, d, .85, p[0])
    m.jaw(k, (1, -.4, -16), 4, 8, m.pelt('head', .5), 40, turn=14, roll=8, tongue=5)
    m.eyes(k, ((3, -5.4, -15), (1, -.2, -.3), 3), ((-3, -5, -14), (-1, -.2, -.3), 2), ((0, -8, -14), (0, -1, -.4), 3))
    m.spine(b, [(0, 3, -9), (0, 3, 0)], 4, 7, 2.2, 6)
    m.ribs(b, m.zone('body'), 5, .1, .9, -.6, .8, 1.8, 1.2, .6, 3)
    m.feet(*LEGS4, length=4)
    return m


@taken('zombie_horse', 3)
def zombie_horse3():
    m = Sculpt('zombie_horse', 3, [((0, 8, 0), 13)])
    m.hide('head', 'upper_mouth', 'mane').lift(LEGS4, 2, 1.4, 1.5)
    m.pose('body', (0, -2, 0)).pose(H, (0, -2, 0), (34, 0, 14))
    b, h = m.on('body'), m.on(H)
    # the neck hangs dead with its skull; the chest does the biting now
    s = m.skull(h, (0, -2, -12), 6, 6, 5, 6, turn=(20, 0, 0))
    m.jaw(s, (1, .6, -1), 4, 9, m.dark, 40, roll=14, turn=8)
    m.flower(b, (0, 7, -11.4), (0, -.04, -1), 5, 9, 6, m.pelt('body', .35), 6, 48, 28, core_mat=VENOM, tongue=8)
    # the back has split and the brood looks out
    for x in SIDES:
        for i in range(5):
            limb(b, 'rib', [(x * 4, 5, -5 + 3.6 * i), (x * 8, 0, -5 + 3.6 * i), (x * 7, -6, -5 + 3.6 * i)], [2, 1.5], bones(.12), hinge=[('sway', 'z', x * 4, .09, i)])
    b.child('hole', (0, 3.4, 2)).mid(8, 2, 17, maw)
    for p, d, k in (((0, 2, -4), (0, -1, -.5), 1.3), ((2.4, 2, 2), (.5, -1, 0), 1.2), ((-2.4, 2, 5), (-.5, -1, .1), 1.3), ((1, 2, 9), (.2, -1, .5), 1.1), ((-5, 10, 0), (-1, 0, -.2), 1.1), ((5, 10, 5), (1, 0, .2), 1.1)):
        hatchling(b, p, d, k, p[2])
    b.child('belly', (0, 13.6, 1)).anim('pulse', 'x', .06, .13).mid(9, 6, 16, sac(VENOM, NECRO, 5)).mid(7, 8, 11, sac(VENOM, NECRO, 5))
    for i, x in enumerate((-1, 1)):
        tentacle(b, (x, 5, 9.6), (x * .8, 0, 1), 7, 3, 2.8, .8, (-7, 6 * x), 11, i, m.dark, 'bone')
    m.feet(*LEGS4, length=5)
    m.greaves(*LEGS4, spikes=6)
    return m


@taken('zombie_horse', 4)
def zombie_horse4():
    v = VIOLET
    m = Sculpt('zombie_horse', 4, [((0, 8, 0), 18)])
    m.hide('head_parts', 'body', 'body/tail').lift(LEGS4, 5, 3.4, 1.8)
    m.pose('body', (0, -8, 0)).pose(H, (0, -9, 0))
    b = m.on('body')
    # the whole animal is one pair of jaws, lying open to the sky
    m.mass(b, (0, 11, 0), 19, 10, 27)
    b.child('mouth', (0, 6, 0)).mid(15, 2, 24, maw)
    for x in SIDES:
        q = b.child('side_jaw', (x * 9, 7, 0), (0, 0, x * 32)).anim('attack', 'z', x * -34).anim('sway', 'z', x * 4, .09).anim('aggro', 'z', x * 10)
        q.box(-1.5, -16, -12, 3, 17, 25, m.pelt('body', .35)).box(-1.5 - x * .8, -15, -11, 3, 16, 23, maw)
        for i in range(6):
            spike(q, (-x * .6, -15.4, -10 + 4.2 * i), (-x * .8, -1, 0), 8, 2.4, 10)
            if i < 5:
                spike(q, (-x * 1.6, -9, -8 + 4.2 * i), (-x, -.5, 0), 5, 1.8)
        for i in range(4):
            m.eyes(q, ((x * 1.6, -4 - 3 * (i % 2), -9 + 6 * i), (x, -.2, -.2), 4 - i % 2))
        m.stilt(b, (x * 8, 12, -8), 11, 10, (x * 19, 32, -18), 3.4, x)
        m.stilt(b, (x * 8, 12, 10), 11, 10, (x * 19, 32, 18), 3.4, x + 2)
    c = b.child('heart', (0, 3, 1)).anim('pulse', 'x', .08, .2)
    c.mid(6, 7, 8, sac(v, NECRO, 5)).mid(4, 9, 5, sac(v, NECRO, 5))
    for i in range(6):
        a = i * PI / 3
        m.worm(b, [(np.sin(a) * 4, 5, np.cos(a) * 7), (np.sin(a) * 5, -4, np.cos(a) * 9), (np.sin(a) * 4, -12 - i % 3 * 3, np.cos(a) * 10 - 3)], 3, 2.4, 1.1, sway=7, depth=1)
    s = m.skull(b, (0, 9, -13), 8, 8, 5, 7, turn=(14, 0, 0), eyes=3)
    m.horns(s, (3, -7, -2), 8, 10, 2, 3)
    m.jaw(b, (0, 9.6, -13), 7, 12, m.dark, 34, teeth_h=3, tongue=6)
    b.child('belly', (0, 16, 1)).anim('pulse', 'x', .05, .12).mid(12, 6, 18, sac(v, NECRO, 6))
    m.tail(b, [(0, 10, 13), (0, 10, 20), (0, 4, 27), (0, -4, 28)], 5, 2.6, 'maw')
    m.legs('crab', *LEGS4, spikes=7)
    return m


# ================================================================ llamas
@taken('llama', 1)
def llama1():
    m = Sculpt('llama', 1, [((4, -2, -12), 4), ((-3, 4, -11), 4), ((6, 6, 0), 5), ((-6, 8, 5), 5), ((0, 2, 2), 5)])
    b, h = m.on('body'), m.on('head')
    # the throat is full of something that it did not eat
    for p, r in (((0, -1.6, -12.6), 2.2), ((1.6, 2, -12.4), 1.9), ((-1.6, 5, -12.2), 2.1), ((1, 7.4, -11.8), 1.6)):
        egg(h, p, r, p[1])
    m.eyes(h, ((3.6, -8, -13), (1, -.2, -.6), 3), ((-4, -4, -9), (-1, 0, -.2), 2), ((4, 0, -9), (1, 0, -.1), 2), ((-4, 1, -8), (-1, 0, 0), 2))
    fang_row(h, (0, -4.4, -16), (0, 0, 0), 4, 2, 1)
    for x in SIDES:
        tentacle(h, (x * 1.5, -5, -15.8), (x * .4, 1, -.6), 3, 2, 1.1, .6, (-8, 0), 13, x)
    m.spine(h, [(0, -9, -6), (0, 6, -6)], 6, 3, 1.3, up=(0, -.3, 1))
    m.bulge(b, m.zone('body'), (.6, -.02, .2), 3.2)
    m.whips(b, [((5, 3, 4), (.8, -1, .4)), ((-5.4, 5, -3), (-1, -.6, .1))], 5, 3, 2)
    return m


def llama_head(m, h, pts, w0, w1, r, petals, l, open_=44, eyes=3, mat=VENOM, size=1.0):
    """A neck that ends in a lamprey's flower. Spit glands hang along it."""
    parts = m.neck(h, pts, w0, w1, sway=4, n=max(3, len(pts)))
    P = curve(pts, max(3, len(pts)))
    e = parts[-1].child('spitter', (0, np.linalg.norm(P[-1] - P[-2]), 0), aim_down(0), size)
    m.flower(e, (0, 0, -.6), (0, 0, -1), r, l, petals, m.pelt('head', .35), None, open_, 28, mat, tongue=5)
    for i in range(eyes):
        a = 2 * PI * i / eyes
        m.eyes(e, ((np.sin(a) * (r + .6), -np.cos(a) * (r + .6), .6), (np.sin(a), -np.cos(a), -.6), 2 if r < 3 else 3))
    for i, p in enumerate(P[1:-1]):
        d = unit(P[i + 2] - P[i])
        side = unit(np.cross(d, V(1, 0, 0)))
        egg(h, p - side * w1 * .55 * (1 if side[2] > 0 else -1), w1 * .42, i, mat)
        spike(h, p + side * w1 * .5 * (1 if side[2] > 0 else -1), side * (1 if side[2] > 0 else -1) + V(0, -.5, 0), w1 * 1.1, w1 * .35)
    return e


@taken('llama', 2)
def llama2():
    m = Sculpt('llama', 2, [((4, -2, -12), 6), ((-3, 4, -11), 6), ((6, 6, 0), 8), ((-6, 8, 5), 8), ((0, 2, 2), 7)])
    m.pose('head', (0, 0, -1), (10, 0, 0))
    b, h = m.on('body'), m.on('head')
    # the lips have come loose
    t = h.child('mouth', (0, -6, -15.4), look((0, .1, -1)))
    t.box(-2.5, -2.5, -.6, 5, 5, 2, maw).mid(2, 2, 1, core(VENOM), 0, (0, 0, -.8)).anim('pulse', 'x', .05, .25)
    for i in range(4):
        petal(t.child('ring', (0, 0, 0), (0, 0, 45 + 90 * i)), (0, -1.8, 0), (-40, 0, 0), 3, 5, m.pelt('head', .3), 26, tip=False)
    for p, r in (((0, .6, -12.8), 2.6), ((2, 4, -12.4), 2.2), ((-2, 5.4, -12.2), 2.4)):
        egg(h, p, r, p[1])
    for x in SIDES:
        for i in range(3):
            m.eyes(h, ((x * 4, -9 + 4.4 * i, -11 + i), (x, 0, -.4), 3 if i == 0 else 2))
    m.spine(h, [(0, -11, -7), (0, -2, -5.6), (0, 7, -5.6)], 7, 5, 1.8, 5, up=(0, -.3, 1))
    m.ribs(b, m.zone('body'), 5, .1, .95, -.8, .8, 2.2, 1.2, .5, 3)
    m.spine(b, [(0, 2, -6), (0, 2, 8)], 5, 6, 2.1, 6)
    m.whips(b, [((5, 3, 6), (.9, -1, .7)), ((-5, 3, 6), (-.9, -1, .7))], 6, 3, 2.4)
    m.hooves(*LEGS4)
    return m


@taken('llama', 3)
def llama3():
    m = Sculpt('llama', 3, [((0, 7, 0), 11)])
    m.hide('head').lift(LEGS4, 2, 1, 1.35)
    m.pose('body', (0, -2, 0)).pose('head', (0, -3, 0))
    b, h = m.on('body'), m.on('head')
    llama_head(m, h, [(0, 6, -6), (0, -3, -11), (0, -11, -10), (0, -15, -15)], 7, 5, 3, 5, 6)
    llama_head(m, b, [(4, 4, -4), (10, -2, -6), (12, -9, -10), (11, -11, -15)], 5, 3.6, 2, 4, 4)
    m.mass(b, (0, 6, -5), 14, 11, 9)
    m.ribs(b, m.zone('body'), 5, .1, 1.1, -.3, .85, 3, 1.4, .35, 3)
    for p, r in (((3, 1.6, 2), 3), ((-3, 1, 5), 3.4), ((-5, 4, -1), 2.4), ((5.4, 5, 7), 2.4)):
        egg(b, p, r, p[2])
    m.spine(b, [(0, 2, -3), (0, 1, 3), (0, 2, 10)], 5, 8, 2.6, 7)
    m.tail(b, [(0, 5, 9), (0, 4, 15), (0, -2, 18)], 3.4, 2, 'sting')
    m.legs('hock', *LEGS4, spikes=6)
    return m


@taken('llama', 4)
def llama4():
    v = VIOLET
    m = Sculpt('llama', 4, [((0, 7, 0), 15)])
    m.hide('head', 'body').lift(LEGS4, 5, 2.4, 1.6)
    m.pose('body', (0, -6, 0)).pose('head', (0, -6, 0))
    b, h = m.on('body'), m.on('head')
    m.mass(b, (0, 7, -3), 18, 14, 13)
    m.mass(b, (0, 7, 7), 14, 12, 11, phase=2)
    # three necks, three mouths, and all of them spit
    llama_head(m, h, [(0, 5, -8), (0, -6, -14), (0, -17, -11), (0, -22, -17)], 8.4, 6, 4, 6, 8, mat=v, eyes=5)
    for x in SIDES:
        llama_head(m, b, [(x * 6, 4, -6), (x * 14, -4, -9), (x * 17, -14, -8), (x * 15, -17, -15)], 6.4, 4.6, 2.8, 5, 6, mat=v, eyes=4)
        m.scythe(b, (x * 7, 8, -7), 8, 6, 12, 14, 3.2)
        plate(b, (x * 8, 0, 1), (0, 0, x * 28), 8, 3, 12, .3, glow_mat=v)
        spike(b, (x * 9, -1, 1), (x, -1.2, .2), 9, 2.8)
    for p, r in (((0, -1, 2), 4.4), ((5, 1, 8), 3.4), ((-5, 1, 8), 3.4), ((0, 1, 12), 3.4)):
        egg(b, p, r, p[0], v)
    m.ribs(b, Zone_((-8, 1, -6), (8, 14, 12)), 6, .2, 1.1, -.8, .95, 3.6, 1.8, .3, 3)
    m.tail(b, [(0, 6, 12), (0, 4, 20), (0, -6, 25), (0, -16, 22)], 4.6, 2.6, 'sting')
    m.feet(*LEGS4, length=5, w=1.5)
    m.greaves(*LEGS4, spikes=7)
    return m


# ---------------------------------------------------------------- trader llama: the goods have hatched
CARPET = Mat('#22294f #2f3b7d #3d55a8 #b1422f #d8a13a #f0dcae', base=.35, noise=.5)


def drape(m, b, x, z, w, h, y=3):
    """What is left of the carpet."""
    q = b.child('drape', (x * 6.4, y, z), (0, 0, x * -7)).anim('sway', 'z', x * 5, .07, z)
    q.box(0, 0, -w / 2, 0, h, w, membrane(CARPET, .28, GOLD))


@taken('trader_llama', 1)
def trader_llama1():
    m = Sculpt('trader_llama', 1, [((4, -2, -12), 4), ((-3, 4, -11), 4), ((6, 9, 0), 5), ((-6, 9, 5), 5)])
    b, h = m.on('body'), m.on('head')
    # the packs move
    for x in SIDES:
        b.child('pack', (x * 7, 6.6, 1)).anim('pulse', 'x', .04, .1, x).mid(3, 7, 8, hide(CARPET, .3)).mid(4, 5, 6, hide(CARPET, .3))
        egg(b, (x * 8.4, 5.6, -.6), 1.6, x)
        egg(b, (x * 8.4, 7.4, 3), 1.8, x + 1)
        m.whips(b, [((x * 8, 3.6, 2), (x, -1, .2))], 4, 2, 1.5)
    # eyes grow where the bells hung
    for i, (x, y) in enumerate(((0, 7), (2.4, 4.6), (-2.4, 5), (1.4, 1.4), (-1.6, 1))):
        m.eyes(h, ((x, y, -12), (x * .1, .1, -1), 2 if i else 3))
    m.eyes(h, ((-3.6, -8, -13), (-1, -.2, -.6), 3))
    fang_row(h, (0, -4.4, -16), (0, 0, 0), 4, 2, 1)
    m.spine(b, [(0, 2, -5), (0, 2, 8)], 5, 4, 1.7)
    return m


@taken('trader_llama', 2)
def trader_llama2():
    m = Sculpt('trader_llama', 2, [((4, -2, -12), 6), ((-3, 4, -11), 6), ((6, 9, 0), 7), ((-6, 9, 5), 7)])
    m.pose('head', (0, 0, -1), (6, 0, -8))
    b, h = m.on('body'), m.on('head')
    for x in SIDES:
        for i in range(3):
            limb(b, 'crate', [(x * 5, 2.6, -3 + 4 * i), (x * 10, 3, -3 + 4 * i), (x * 10, 10, -3 + 4 * i), (x * 5, 11, -3 + 4 * i)], [1.3, 1.3, 1.2], bones(.1))
        limb(b, 'crate', [(x * 10, 6.6, -4), (x * 10, 6.6, 6)], [1.2], bones(.1))
        egg(b, (x * 7.8, 5, -1), 2.4, x, hatch=(x, -.6, -.2))
        egg(b, (x * 7.8, 8.4, 3), 2.4, x + 1)
        drape(m, b, x, 7, 4, 7)
    m.jaw(h, (0, -5, -8), 5, 8, m.pelt('head', .4), 28, tongue=5)
    fang_row(h, (0, -4.6, -16), (0, 0, 0), 4, 2, 1)
    for i, (x, y) in enumerate(((0, 7), (2.4, 4.4), (-2.4, 5), (1.6, 1), (-1.8, .6), (0, 3.4), (3, -1.4))):
        m.eyes(h, ((x, y, -12), (x * .1, .1, -1), 3 if i % 2 == 0 else 2))
    m.mass(b, (0, 0, 3), 9, 6, 10, hide(CARPET, .4))
    egg(b, (0, -3.6, 1), 2.8, 0, hatch=(0, -1, -.5))
    egg(b, (2, -2.6, 6), 2.2, 2)
    m.spine(h, [(0, -11, -7), (0, 7, -5.6)], 6, 5, 1.7, 4, up=(0, -.3, 1))
    m.hooves(*LEGS4)
    return m


@taken('trader_llama', 3)
def trader_llama3():
    m = Sculpt('trader_llama', 3, [((0, 7, 0), 11)])
    m.hide('head').lift(LEGS4, 3, 1.4, 1.4)
    m.pose('body', (0, -3, 0)).pose('head', (0, -3, 0))
    b, h = m.on('body'), m.on('head')
    # a stalk of eyes looks for customers
    P = [(0, 6, -6), (0, -3, -11), (0, -12, -9), (0, -17, -12)]
    m.neck(h, P, 7, 5)
    m.mass(h, (0, -17, -13), 8, 8, 8, m.pelt('head', .5))
    for i, (x, y, z) in enumerate(((0, -19, -17), (2.8, -17, -17), (-2.8, -17.4, -17), (0, -15.6, -17), (4, -20, -14), (-4, -20, -14), (4, -15, -13), (-4, -15.4, -13))):
        m.eyes(h, ((x, y, z), (x * .3, (y + 17) * .2, -1), 3 if i < 4 else 2))
    for i, p in enumerate(curve(P, 6)[1:5]):
        for x in SIDES:
            m.eyes(h, (p + V(x * 2.6, 0, -1.4), (x, 0, -.7), 2 + i % 2))
    m.jaw(h, (0, -13.4, -11), 6, 7, m.dark, 30, tongue=5)
    # a market stall of bone
    for x in SIDES:
        for z in (-5, 9):
            limb(b, 'post', [(x * 5, 5, z), (x * 9, -4, z), (x * 8, -14, z * .9)], [2, 1.6], bones(.12))
        drape(m, b, x * 1.3, 2, 13, 12, -12)
        limb(b, 'beam', [(x * 8, -13.6, -5.4), (x * 8.6, -14.4, 2), (x * 8, -13.6, 8.6)], [1.5, 1.4], bones(.12))
        for i in range(3):
            egg(b, (x * 7.4, 1 - i * .6, -3 + 5 * i), 2.7, i + x, hatch=(x, -.5, 0) if i == 1 else None)
    roof = b.child('roof', (0, -15, 2)).anim('sway', 'z', 2, .06)
    roof.mid(18, 0, 16, membrane(CARPET, .2, GOLD)).mid(13, 1, 12, hide(CARPET, .3), 0, (0, -1, 0))
    for i in range(4):
        tentacle(b, ((-1) ** i * 4, -14, -3 + 3.4 * i), (0, 1, 0), 3, 3, 1.5, 1, (5, 5), 16, i)
        m.eyes(b, (((-1) ** i * 4, -5.4, -3 + 3.4 * i), (0, .2, -1), 3))
    m.mass(b, (0, 1, 3), 11, 6, 14)
    m.ribs(b, m.zone('body'), 5, .25, 1.1, -.8, .8, 3, 1.4, .35, 3)
    m.legs('root', *LEGS4, spikes=6)
    return m


@taken('trader_llama', 4)
def trader_llama4():
    v = VIOLET
    m = Sculpt('trader_llama', 4, [((0, 7, 0), 15)])
    m.hide('head', 'body').lift(LEGS4, 5, 2.8, 1.7)
    m.pose('body', (0, -6, 0)).pose('head', (0, -7, -2))
    b, h = m.on('body'), m.on('head')
    m.mass(b, (0, 7, 1), 18, 13, 22)
    P = [(0, 4, -8), (0, -8, -14), (0, -19, -11), (0, -25, -15)]
    m.neck(h, P, 8, 6)
    # its face is a tree of eyes
    m.mass(h, (0, -26, -16), 10, 10, 9)
    for i in range(11):
        a, r = i * 2.4, 1.3 * np.sqrt(i)
        m.eyes(h, ((np.sin(a) * r, -26 - np.cos(a) * r, -20.4), (np.sin(a) * r * .2, -np.cos(a) * r * .2, -1), 3 if i % 3 else 4))
    for i, p in enumerate(curve(P, 9)[1:8]):
        for x in SIDES:
            tentacle_eye = tentacle(h, p + V(x * 2.6, 0, 0), (x, -.5, -.3), 3, 2, 1.6, 1.2, (-6, 6 * x), 12, i + x, m.dark)
            eye(tentacle_eye[-1], (0, 1.8, 0), (0, 1, -.9), 2 + i % 2)
    m.flower(h, (0, -20, -15), (0, .5, -1), 3, 6, 5, None, 4, 46, 26, tongue=6)
    # a tower of crates that were eggs
    for k, (y, w) in enumerate(((-3, 9), (-13, 7.4), (-22, 5.6))):
        for x in SIDES:
            for z in SIDES:
                limb(b, 'post', [(x * w, y + 4, 2 + z * w), (x * (w + 1), y - 2, 2 + z * (w + 1)), (x * w * .86, y - 7, 2 + z * w * .86)], [2, 1.7], bones(.12))
            limb(b, 'beam', [(x * w, y - 5.6, 2 - w), (x * w, y - 5.6, 2 + w)], [1.6], bones(.12))
            egg(b, (x * w * .55, y, 2 - w * .5), 3.2 - k * .4, k + x, v, hatch=(x, -.2, -.6) if k != 1 else None)
            egg(b, (x * w * .55, y, 2 + w * .5), 3.2 - k * .4, k + x + 1, v, hatch=(x, -.2, .6) if k == 1 else None)
        b.child('floor', (0, y + 3.4, 2)).mid(int(w * 2), 1, int(w * 2), hide(CARPET, .35))
        for x in SIDES:
            q = b.child('drape', (x * (w + .6), y - 5, 2), (0, 0, x * -8)).anim('sway', 'z', x * 5, .07, k)
            q.box(0, 0, -w * .7, 0, 8, int(w * 1.4), membrane(CARPET, .3, GOLD))
    c = b.child('star', (0, -33, 2)).anim('sway', 'y', 60, .04)
    c.mid(5, 5, 5, sac(v, NECRO, 5)).mid(2, 8, 2, core(v)).mid(8, 2, 2, core(v)).mid(2, 2, 8, core(v))
    for x in SIDES:
        m.stilt(b, (x * 8, 9, -5), 12, 10, (x * 21, 30, -14), 3.6, x)
        m.stilt(b, (x * 8, 9, 9), 12, 10, (x * 21, 30, 17), 3.6, x + 2)
    m.legs('crab', *LEGS4, spikes=7)
    return m


# ================================================================ camels
C_FRONT = ('right_front_leg', 'left_front_leg')


@taken('camel', 1)
def camel1():
    m = Sculpt('camel', 1, [((0, -11, 0), 7), ((7, -3, -6), 6), ((-7, -2, 6), 6), ((2, -16, -26), 4), ((-3, -6, -20), 5)])
    b, h, p = m.on('body'), m.on('head'), m.on('hump')
    # something watches from the hump
    m.eyes(p, ((0, -11, -6), (0, -.2, -1), 4), ((4.5, -10.6, -2), (1, -.2, -.2), 3), ((-4.5, -11, 1), (-1, -.2, .1), 3))
    m.sacs(p, [((2, -13, 1), 2.4), ((-2, -13, -2), 2), ((0, -13, 4), 2)])
    m.eyes(h, ((3.4, -17, -23), (1, -.2, -.5), 3))
    m.jaw(h, (0, -14, -23), 4, 7, m.pelt('head', .3), 20, teeth_h=1, tongue=4)
    for i in range(4):
        tentacle(h, ((-1) ** i * 1.4, -9 + 3.4 * i, -21 + i * .4), (0, .5, -1), 4, 2, 1.4, .6, (-10, 0), 12, i)
    m.bulge(b, m.zone('body'), (.95, .4, -.4), 4)
    m.whips(b, [((7, -6, 5), (1, -.8, .3)), ((-7, -6, -6), (-1, -.8, 0)), ((-6, -7, 9), (-.7, -.8, .7))], 5, 4, 2.6)
    return m


@taken('camel', 2)
def camel2():
    m = Sculpt('camel', 2, [((0, -11, 0), 10), ((7, -3, -6), 9), ((-7, -2, 6), 9), ((2, -16, -26), 5), ((-3, -6, -20), 7)])
    b, h, p = m.on('body'), m.on('head'), m.on('hump')
    m.hide('hump')
    for q, r, d in (((0, -11, -5), 4, (0, -.6, -1)), ((3.4, -11, 1), 4, None), ((-3.4, -11.6, 0), 4.2, (-.7, -1, 0)), ((0, -12, 5), 4.2, None), ((0, -15.6, 0), 3.4, (.2, -1, -.2))):
        egg(p, q, r, q[0] + q[2], hatch=d)
    for x in SIDES:
        m.jaw(h, (x * 1.4, -14, -22), 2, 9, m.pelt('head', .4), 28, turn=x * -14)
        m.eyes(h, ((x * 3.4, -17.4, -23), (x, -.2, -.5), 3))
    tentacle(h, (0, -14, -24), (0, .3, -1), 6, 3, 2, .8, (8, 5), 14)
    m.spine(h, [(0, -19, -19), (0, -8, -15), (0, 0, -9)], 8, 7, 2.2, 5, up=(0, -.6, 1))
    m.ribs(b, m.zone('body'), 6, .1, 1, -.8, .8, 3, 1.6, .5, 3)
    m.whips(b, [((6, -7, 9), (.9, -1, .7)), ((-6, -7, 9), (-.9, -1, .7)), ((6, -7, -9), (.9, -1, -.1))], 6, 4, 3)
    m.brawn(*C_FRONT, y0=.02, y1=.4)
    m.feet(*LEGS4, length=6, w=1.8)
    return m


@taken('camel', 3)
def camel3():
    m = Sculpt('camel', 3, [((0, -4, 0), 14)])
    m.hide('head', 'hump').lift(LEGS4, 4, 1.4, 1.25)
    m.pose('body', (0, -4, 0))
    b, h = m.on('body'), m.on('head')
    m.neck(h, [(0, -2, -12), (0, 2, -20), (0, -8, -24), (0, -17, -23)], 8, 6)
    s = m.skull(h, (0, -15, -22), 7, 7, 7, 5, turn=(6, 0, 0), eyes=3)
    m.jaw(h, (0, -14.4, -22), 6, 11, m.pelt('head', .5), 34, teeth_h=3, tongue=6)
    m.horns(s, (2.6, -6.4, -2), 7, 9, 5, 2.8)
    m.spine(h, [(0, -20, -19), (0, -8, -20), (0, 0, -14)], 7, 8, 2.6, 6, up=(0, -.6, 1))
    # two humps have burst
    for z, k in ((-5, 1), (6, 1.1)):
        for i in range(6):
            a = 2 * PI * i / 6
            d = V(np.sin(a), 0, np.cos(a))
            limb(b, 'shell', [V(0, -7, z) + d * 4.6 * k, V(0, -12, z) + d * 6.4 * k, V(0, -18, z) + d * 4.4 * k], [3, 1.9], lambda i, n: (m.pelt('body', .4), bone(.2, 1, .1))[i], hinge=[('sway', 'x', 3 * d[2], .08, i), ('sway', 'z', -3 * d[0], .08, i)])
        egg(b, (0, -10, z), 4.6 * k, z, hatch=(.1, -1, -.4))
        egg(b, (2.6, -13.6, z + 1), 2.6, z + 1, hatch=(.7, -1, .1))
        egg(b, (-2.8, -13, z - 1), 2.4, z + 2)
    m.ribs(b, m.zone('body'), 7, .1, 1.1, -.85, .85, 4, 1.9, .35, 3)
    b.child('gut', (0, 4, 0)).anim('pulse', 'x', .04, .12).mid(11, 6, 20, sac(VENOM, NECRO, 6))
    for x in SIDES:
        m.stilt(b, (x * 7, 0, 0), 9, 9, (x * 18, 28, 1), 3.2, x)
    m.tail(b, [(0, -4, 13), (0, -5, 20), (0, -12, 24)], 4, 2.4, 'maw')
    m.feet(*LEGS4, length=7, w=2)
    m.greaves(*LEGS4, at=.42, spikes=7)
    return m


@taken('camel', 4)
def camel4():
    v = VIOLET
    m = Sculpt('camel', 4, [((0, -4, 0), 20)])
    m.hide('head', 'hump', 'body', 'body/tail').lift(LEGS4, 9, 3.4, 1.5)
    m.pose('body', (0, -9, 0))
    b, h = m.on('body'), m.on('head')
    m.mass(b, (0, -2, -7), 23, 17, 17)
    m.mass(b, (0, -1, 7), 19, 15, 16, phase=2)
    # the hump is a mouth now, and it opens towards the star it came from
    m.flower(b, (0, -12, 0), (0, -1, -.12), 7, 16, 7, m.pelt('body', .35), 7, 34, 24, tongue=4)
    for i in range(7):
        a = 2 * PI * (i + .5) / 7
        egg(b, (np.sin(a) * 9, -10, np.cos(a) * 9), 3.4, i, v)
    m.neck(h, [(0, -2, -14), (0, 3, -24), (0, -9, -30), (0, -21, -28)], 10, 7)
    s = m.skull(h, (0, -18, -26), 9, 9, 8, 7, turn=(8, 0, 0), eyes=4, teeth_h=3)
    m.ram_horns(s, (3.6, -7, -2), 6, 1.2, 4, 6)
    for x in SIDES:
        m.jaw(h, (x * 2.2, -17.4, -26), 4, 15, m.dark, 34, teeth_h=3, turn=x * -14)
        m.stilt(b, (x * 10, 0, -9), 14, 13, (x * 27, 33, -22), 4.4, x)
        m.stilt(b, (x * 10, 0, 10), 14, 13, (x * 27, 33, 22), 4.4, x + 2)
        plate(b, (x * 11, -10, -7), (0, 0, x * 26), 11, 4, 14, .3, glow_mat=v)
        spike(b, (x * 12.6, -11.4, -8), (x, -1.2, -.1), 12, 3.6)
        m.scythe(b, (x * 9, -2, -13), 10, 8, 18, 18, 4.4)
    m.eyes(s, ((0, -7.4, -8), (0, -.3, -1), 3))
    m.spine(h, [(0, -26, -23), (0, -12, -25), (0, 0, -17)], 7, 10, 3.2, 8, up=(0, -.6, 1), sides=5)
    m.ribs(b, Zone_((-10, -8, -12), (10, 7, 14)), 7, .2, 1.1, -.9, .9, 4.6, 2.3, .3, 3)
    m.sacs(b, [((0, 7, -6), 4), ((0, 7, 3), 4.6), ((0, 6.4, 11), 3.6)], v)
    m.tail(b, [(0, -3, 14), (0, -5, 24), (0, -16, 30), (0, -27, 26)], 6, 3, 'club')
    m.legs('pillar', *LEGS4, spikes=7)
    return m


# ---------------------------------------------------------------- camel husk: hollow, but not empty
@taken('camel_husk', 1)
def camel_husk1():
    m = Sculpt('camel_husk', 1, [((0, -11, 0), 7), ((7, -3, -2), 7), ((-7, -2, 4), 7), ((-3, -6, -20), 5)], cover=.2)
    b, h, p = m.on('body'), m.on('head'), m.on('hump')
    for x in SIDES:
        b.child('hole', (x * 7.4, -2, 0)).mid(1, 7, 15, maw)
        for i in range(5):
            limb(b, 'rib', [(x * 7, -6.6, -6 + 3 * i), (x * 8.6, -2, -6 + 3 * i), (x * 7, 2.6, -6 + 3 * i)], [1.4, 1.3], bones(.06))
        m.eyes(b, ((x * 7.4, -2.6, -4.4), (x, 0, -.2), 2), ((x * 7.4, -1, 4.6), (x, 0, .1), 3))
    for q, d in (((2, -13, -2), (.4, -1, -.2)), ((-2, -13, 2), (-.5, -1, .3)), ((-4.4, -10, -3), (-1, -.4, -.2))):
        hatchling(p, q, d, .8, q[0])
    m.eyes(h, ((3.4, -17, -23), (1, -.2, -.5), 3))
    m.jaw(h, (0, -14, -23), 4, 7, m.pelt('head', .5), 32, teeth_h=1, roll=6)
    m.worm(h, [(-2, -2, -17), (-5, -1, -21), (-6, 3, -22)], 2, 1.6, depth=1)
    m.spine(b, [(0, -8, -12), (0, -8, -7)], 3, 5, 2)
    return m


@taken('camel_husk', 2)
def camel_husk2():
    m = Sculpt('camel_husk', 2, [((0, -11, 0), 10), ((7, -3, -2), 9), ((-7, -2, 4), 9), ((-3, -6, -20), 7)], cover=.3)
    m.hide('hump')
    m.pose('head', (0, 0, 0), (6, 0, 12))
    b, h = m.on('body'), m.on('head')
    b.child('hole', (0, -7.6, 0)).mid(9, 2, 15, maw)
    for x in SIDES:
        for i in range(5):
            limb(b, 'hump_rib', [(x * 5, -7, -6 + 3 * i), (x * 7, -12, -6 + 3 * i), (x * 5, -16, -6 + 3 * i), (x * 1.4, -17, -6 + 3 * i)], [1.8, 1.6, 1.2], bones(.1), hinge=[('sway', 'z', x * 3, .08, i)])
        for i in range(4):
            limb(b, 'rib', [(x * 7, -7, -8 + 5 * i), (x * 10, -2, -8 + 5 * i), (x * 7, 4, -8 + 5 * i)], [1.8, 1.6], bones(.06))
        b.child('hole', (x * 7.4, -2, 0)).mid(1, 8, 19, maw)
    for i, (x, z) in enumerate(((0, -4), (2, 0), (-2, 2), (1, 5))):
        m.worm(b, [(x, -7, z), (x * 1.6, -11, z - 1), (x * 1.3, -14, z - 3)], 2.8, 2.2, depth=1)
    for x in SIDES:
        m.jaw(h, (x * 1.4, -14, -22), 2, 9, m.pelt('head', .5), 32, turn=x * -14)
        m.eyes(h, ((x * 3.4, -17.4, -23), (x, -.2, -.5), 3))
    m.worm(h, [(-2, -2, -17), (-7, -2, -22), (-8, 4, -25)], 3, 2.4, depth=1)
    m.worm(h, [(2, 0, -14), (7, 1, -18), (9, -4, -21)], 2.8, 2, depth=1)
    m.spine(h, [(0, -18, -19), (0, -8, -15), (0, 0, -9)], 7, 6, 2, 4, up=(0, -.6, 1))
    m.feet(*LEGS4, length=6, w=1.7)
    return m


@taken('camel_husk', 3)
def camel_husk3():
    m = Sculpt('camel_husk', 3, [((0, -4, 0), 14)], cover=.55)
    m.hide('hump', 'head').lift(LEGS4, 3, 1.2, 1.2)
    m.pose('body', (0, -3, 0))
    b, h = m.on('body'), m.on('head')
    # the head hangs by a strip of hide; a worm uses the neck as its burrow
    m.neck(h, [(0, -2, -11), (0, 0, -17), (0, -5, -20)], 8, 7, m.pelt('head', .5))
    for i in range(8):
        a = 2 * PI * i / 8
        spike(h, (np.sin(a) * 3.4, -6 - np.cos(a) * 1.4, -20 + np.cos(a) * 2.4), (np.sin(a), -1, np.cos(a)), 6, 1.9)
    m.worm(h, [(0, -4, -19), (0, -14, -21), (0, -23, -19), (0, -26, -26)], 6, 5, 1.2, depth=3)
    limb(h, 'strip', [(3, -3, -18), (7, 3, -21), (8, 12, -21)], [2, 1.6], m.dark)
    s = m.skull(h, (8, 15, -20), 6, 6, 6, 5, turn=(40, 10, 14))
    m.jaw(s, (0, .6, -1), 5, 9, m.dark, 46, roll=10)
    b.child('hole', (0, -7.6, 0)).mid(10, 2, 21, maw)
    for x in SIDES:
        for i in range(6):
            limb(b, 'hump_rib', [(x * 6, -7, -9 + 3.6 * i), (x * 10, -14, -9 + 3.6 * i), (x * 7, -21, -9 + 3.6 * i), (x * 2, -22, -9 + 3.6 * i)], [2.2, 1.9, 1.4], bones(.1), hinge=[('sway', 'z', x * 3, .08, i)])
            limb(b, 'rib', [(x * 7, -7, -10 + 4 * i), (x * 11, -2, -10 + 4 * i), (x * 6, 6, -10 + 4 * i)], [2, 1.7], bones(.06))
        b.child('hole', (x * 7.4, -2, 0)).mid(1, 9, 22, maw)
        m.worm(b, [(x * 6, -2, 5), (x * 14, -4, 6), (x * 18, -11, 2), (x * 20, -10, -4)], 3.6, 2.8, depth=2)
    for i, (x, z) in enumerate(((0, -6), (2, -1), (-2, 3), (1, 8))):
        m.worm(b, [(x, -7, z), (x * 2, -12, z - 1), (x * 1.6, -17, z - 3)], 3.4, 2.8, depth=1)
    m.legs('bone', *LEGS4, spikes=6)
    return m


@taken('camel_husk', 4)
def camel_husk4():
    v = VIOLET
    m = Sculpt('camel_husk', 4, [((0, -4, 0), 20)], cover=.8)
    m.hide('hump', 'head', 'body/tail').lift(LEGS4, 6, 2.4, 1.4)
    m.pose('body', (0, -6, 0), (0, 0, 0), (1.2, 1, 1.1))
    b, h = m.on('body'), m.on('head')
    # the camel is only the shell; this is what lives in it
    b.child('hole', (0, -7.6, 0)).mid(13, 2, 24, maw)
    e = m.worm(b, [(0, -4, 6), (0, -16, 9), (0, -29, 4), (0, -34, -8), (0, -31, -19)], 13, 9, 1.25, depth=4, sway=3, n=7)
    for i in range(4):
        petal(e.child('ring', (0, 0, 0), (0, 0, 45 + 90 * i)), (0, -5.4, .6), (-30, 0, 0), 7, 10, m.raw, 26)
    for i in range(6):
        a = 2 * PI * i / 6
        m.eyes(e, ((np.sin(a) * 6, -np.cos(a) * 6, 3), (np.sin(a), -np.cos(a), -.7), 3))
    P = curve([(0, -4, 6), (0, -16, 9), (0, -29, 4), (0, -34, -8)], 8)
    for i, p in enumerate(P[1:]):
        d = unit(P[i + 1] - P[i])
        side = unit(np.cross(V(1, 0, 0), d))
        for x in SIDES:
            claw(b, p + V(x * 5.6, 0, 0), V(x, 0, 0) + d * .3 + side * -.4, 7, 2)
        spike(b, p + side * 5.4 * (1 if side[2] >= -.3 else -1), side * (1 if side[2] >= -.3 else -1) + d * -.4, 8, 2.6)
    for x in SIDES:
        for i in range(7):
            z = -12 + 4 * i
            limb(b, 'shell_rib', [(x * 6, 4, z), (x * 11, -4, z), (x * 13, -12, z), (x * 9 + x * abs(i - 3), -19 + abs(i - 3), z)], [2.6, 2.4, 1.6], bones(.1), hinge=[('sway', 'z', x * 3, .07, i), ('attack', 'z', x * 12)])
        m.worm(b, [(x * 6, -2, -7), (x * 15, -5, -10), (x * 20, -14, -13), (x * 20, -14, -21)], 5, 3.8, depth=2)
        m.worm(b, [(x * 6, -1, 9), (x * 15, -2, 13), (x * 22, -9, 14), (x * 24, -12, 7)], 4.6, 3.4, depth=2)
        plate(b, (x * 8, -7.4, -11), (0, 0, x * 26), 8, 3, 8, .3, glow_mat=v)
    m.neck(h, [(0, -2, -12), (0, 3, -19), (0, 6, -24)], 8, 6, m.pelt('head', .6))
    s = m.skull(h, (0, 9, -21), 8, 8, 7, 7, turn=(34, 0, 0), eyes=3)
    m.jaw(s, (0, .8, -1), 7, 13, m.dark, 40, teeth_h=3)
    m.sacs(b, [((0, 4, -6), 3.6), ((0, 4, 2), 4), ((0, 4, 9), 3)], v)
    m.legs('bone', *LEGS4, spikes=7)
    return m


# ================================================================ mooshroom: the mushrooms look back
CAP = Mat('#4d0a10 #7d1218 #a81c1f #cc2a2a #e2493f #f2e9e0', base=.5, noise=.2)
DOT = Mat('#cfc4bb #e8ded4 #f5eee6 #fbf8f2 #ffffff', base=.6)


def cap(seam=0.0, mat=TEAL):
    def paint(f):
        f.fill(CAP)
        n = f.noise(f.P, 3.4, 31)
        f.fill(DOT, n > .45)
        if seam:
            f.fill(mat, np.abs(f.noise(f.P, 4, 32)) < seam)
    return paint


@taken('mooshroom', 1)
def mooshroom1():
    m = Sculpt('mooshroom', 1, [((6, 6, -2), 5), ((-6, 8, 5), 5), ((0, 2, 2), 6), ((3, 2, -15), 3)])
    b, h = m.on('body'), m.on('head')
    c = cap()
    for p, d, k, r, e in (((3.6, 2.4, -4), (.3, -1, -.1), 5, 2.4, 2), ((-3, 2.4, 1), (-.4, -1, .1), 4, 2, 2), ((5.8, 6, 5), (1, -.5, .2), 4, 2, 2), ((-6, 8, -3), (-1, -.3, 0), 3, 1.7, 0), ((2, 2.4, 7), (.2, -1, .3), 4, 1.7, 0)):
        m.mushroom(b, p, d, k, r, c, e, p[0])
    m.mushroom(h, (-2.6, 0, -11), (-.4, -1, -.1), 3, 2, c, 2, 3)
    m.eyes(h, ((4, 2.4, -15), (.4, -.1, -1), 3))
    for x in (-1.6, 0, 1.8):
        tentacle(h, (x, 7.6, -14.4), (x * .1, 1, -.3), 3, 2, 1.1, .6, (-6, 0), 12, x)
    m.whips(b, [((-5.6, 5, 7), (-1, -.4, .7))], 5, 3, 2)
    return m


@taken('mooshroom', 2)
def mooshroom2():
    m = Sculpt('mooshroom', 2, [((6, 6, -2), 8), ((-6, 8, 5), 8), ((0, 2, 2), 8), ((0, 6, -15), 5)])
    m.pose('head', (0, -.6, -1), (8, 0, 0))
    b, h = m.on('body'), m.on('head')
    c = cap(.03)
    for i, (p, d, k, r, e) in enumerate((((3.6, 2.4, -5), (.3, -1, -.2), 8, 3.4, 3), ((-3.4, 2.4, -1), (-.5, -1, .1), 6, 3, 3), ((5.8, 5, 4), (1, -.7, .2), 6, 2.6, 2), ((-6, 7, 5), (-1, -.6, .2), 5, 2.6, 2), ((1, 2.4, 7), (.1, -1, .4), 7, 3, 3), ((-6, 9, -4), (-1, -.2, 0), 3, 2, 0), ((6, 10, -2), (1, 0, 0), 3, 1.8, 0))):
        m.mushroom(b, p, d, k, r, c, e, i)
    m.mushroom(h, (0, -.6, -11), (0, -1, -.1), 5, 3, c, 3, 3)
    for x in SIDES:
        m.jaw(h, (x * 1.8, 6, -10), 3, 7, m.pelt('head', .4), 26, turn=x * -14)
        m.eyes(h, ((x * 4, 2, -15), (x * .4, -.1, -1), 3))
        tentacle(h, (x * 1.4, 6, -14), (x * .3, .8, -1), 5, 2, 1.6, .7, (-9, 5), 13, x)
    m.ribs(b, m.zone('body'), 5, .2, 1, -.8, .7, 2, 1.2, .5, 3)
    m.sacs(b, [((3, 12.6, 4), 2.2), ((-2, 13, 7), 2.4), ((2, 13, 0), 1.8)])
    m.hooves(*LEGS4)
    m.brawn(*FRONT, y1=.4)
    return m


@taken('mooshroom', 3)
def mooshroom3():
    m = Sculpt('mooshroom', 3, [((0, 8, 0), 12)])
    m.hide('head').lift(LEGS4, 2, .8, 1.3)
    m.pose('body', (0, -2, 0)).pose('head', (0, -4, -1))
    b, h = m.on('body'), m.on('head')
    c = cap(.05)
    # the head is a mushroom with a face full of gills
    m.neck(h, [(0, 7, -7), (0, 4, -11), (0, 1, -13)], 7, 5)
    q = h.child('cap_head', (0, 0, -15), (62, 0, 0)).anim('attack', 'x', 24).anim('sway', 'x', 3, .1)
    q.mid(16, 3, 16, c).mid(12, 5, 12, c, 0, (0, -2, 0)).mid(7, 6, 7, c, 0, (0, -3, 0))
    q.child('gills', (0, 1.6, 0)).mid(13, 1, 13, maw)
    m.lamprey(q, (0, 1.4, 0), (0, 1, 0), 4.4, 2, 3)
    for i in range(8):
        a = 2 * PI * i / 8
        m.eyes(q, ((np.sin(a) * 6.4, -2, np.cos(a) * 6.4), (np.sin(a), -1, np.cos(a)), 3 if i % 2 else 2))
        spike(q, (np.sin(a + .4) * 7.4, 1, np.cos(a + .4) * 7.4), (np.sin(a + .4) * .5, 1, np.cos(a + .4) * .5), 4, 1.4)
    for i, (p, d, k, r, e) in enumerate((((3, 2, -4), (.3, -1, -.2), 13, 5, 4), ((-4, 2, 2), (-.4, -1, .1), 10, 4.4, 3), ((5.8, 5, 6), (1, -.9, .3), 9, 3.6, 3), ((-6, 6, 8), (-1, -.7, .5), 7, 3, 2), ((-6, 6, -4), (-1, -.8, -.2), 7, 3, 2), ((2, 2, 8), (.2, -1, .4), 8, 3.4, 3))):
        m.mushroom(b, p, d, k, r, c, e, i)
    m.ribs(b, m.zone('body'), 6, .15, 1.1, -.85, .8, 3, 1.4, .4, 3)
    b.child('gut', (0, 13, 1)).anim('pulse', 'x', .05, .12).mid(8, 5, 13, sac(TEAL, NECRO, 5))
    m.legs('root', *LEGS4, spikes=6)
    return m


@taken('mooshroom', 4)
def mooshroom4():
    v = VIOLET
    m = Sculpt('mooshroom', 4, [((0, 8, 0), 16)])
    m.hide('head', 'body').lift(LEGS4, 5, 2.4, 1.7)
    m.pose('body', (0, -5, 0)).pose('head', (0, -6, -3))
    b, h = m.on('body'), m.on('head')
    c = cap(.07, v)
    m.mass(b, (0, 7, -3), 18, 14, 15)
    m.mass(b, (0, 8, 7), 15, 12, 12, phase=2)
    # a forest on legs, and the tallest tree is awake
    big = m.mushroom(b, (0, 1, 3), (0, -1, -.04), 24, 13, c, 0, 0)
    big.child('gills', (0, -.4, 0)).mid(22, 1, 22, maw)
    for i in range(9):
        a = 2 * PI * i / 9
        m.eyes(big, ((np.sin(a) * 13, 4, np.cos(a) * 13), (np.sin(a), .3, np.cos(a)), 4 if i % 2 else 3))
        t = tentacle(big, (np.sin(a + .3) * 9, 0, np.cos(a + .3) * 9), (np.sin(a + .3) * .3, -1, np.cos(a + .3) * .3), 5, 4, 2.2, .8, (5, 4), 9, i, m.dark, 'bone')
    big.child('eye', (0, 12, 0)).mid(8, 3, 8, eyeball(IRIS))
    eye(big, (0, 12.6, -1), (0, 1, -.35), 8)
    b.child('trunk', (0, -8, 3)).mid(9, 20, 9, m.raw).mid(11, 7, 7, m.raw, 0, (0, 6, 0)).mid(7, 7, 11, m.raw, 0, (0, 6, 0))
    for i, (p, d, k, r, e) in enumerate((((7, 2, -7), (.7, -1, -.3), 10, 4.4, 3), ((-7, 2, -6), (-.7, -1, -.3), 8, 4, 3), ((8, 4, 4), (1, -.7, .2), 9, 4, 3), ((-8, 4, 5), (-1, -.7, .3), 10, 4.4, 4), ((4, 3, 12), (.4, -1, .8), 7, 3.6, 3), ((-4, 3, 12), (-.4, -.7, 1), 6, 3, 2))):
        m.mushroom(b, p, d, k, r, c, e, i)
    m.neck(h, [(0, 9, -8), (0, 6, -13), (0, 3, -15)], 9, 7)
    s = m.skull(h, (0, 5, -13), 9, 8, 7, 4, turn=(8, 0, 0), eyes=3)
    m.horns(s, (3.6, -6, -2), 9, 8, -2, 3.4)
    m.mushroom(s, (0, -8, -3), (0, -1, 0), 4, 4, c, 3, 1)
    m.jaw(h, (0, 5.6, -13), 8, 10, m.dark, 32, teeth_h=3, tongue=6)
    m.ribs(b, Zone_((-8, 1, -8), (8, 14, 12)), 6, .25, 1.1, -.8, .9, 3.6, 1.8, .3, 3)
    m.sacs(b, [((0, 14.4, -3), 3.4), ((3, 14, 4), 3), ((-3, 14, 5), 3)], v)
    m.legs('root', *LEGS4, spikes=7)
    return m
