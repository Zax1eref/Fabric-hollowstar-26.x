"""Skeletons, zombies of the desert and the sea, the giant, the zombie villager and the enderman."""
from anatomy import *  # noqa: F401,F403
from taken import taken
from taken.flyers import COAL, coal, shards  # noqa: F401

ICE = Mat('#1c4a78 #2f7ab8 #5cb0e4 #9ad8f8 #d4f2ff #ffffff', base=.6, noise=.2)
SAND = Mat('#5c4526 #8a6a3c #b8935a #d8b87c #eed7a4 #fbeccb', base=.55, noise=.2)
KELP = Mat('#0a2a1c #14462a #22683a #3a8c4a #6ab464', base=.5, noise=.25)
SHELL = Mat('#5c4a44 #8c7468 #b89c8a #d8c2ae #f0e2d2', base=.55, noise=.2)
CAPS = Mat('#5a0c10 #8e1a1c #c2302a #e45a44 #ff9a78', base=.5, noise=.2)
BROWN = Mat('#2c1a10 #4a2e1c #6e4a2e #94694a #be946c', base=.5, noise=.2)
CLOTH = Mat('#241a28 #38283c #4e3a50 #665068 #84708a', base=.5, noise=.2)
LEGS = ('right_leg', 'left_leg')
ARMS = ('right_arm', 'left_arm')
S_EYES = [(9, 12), (10, 12), (13, 12), (14, 12)]


def sinew(m, b, z, n=3, w=1.3, phase=0):
    """Muscle that has begun to wind around a bare bone."""
    P = [z(np.sin(i * 2.1 + phase) * .9, .06 + .88 * i / n, np.cos(i * 2.1 + phase) * .9) for i in range(n + 1)]
    return limb(b, 'sinew', P, [w * (1 - .15 * i) for i in range(n)], m.dark)


def ice(k=5):
    return sac(ICE, Mat('#123a60 #1c5488 #3c86c0', base=.5), k)


def crystal(b, at, to, l, w, phase=0):
    """A shard of ice."""
    q = b.child('crystal', at, aim(to))
    a, c = max(1, int(round(w))), max(1, int(round(l * .6)))
    q.box(-a / 2, -1, -a / 2, a, c + 1, a, ice())
    e = max(1, int(round(w * .55)))
    q.box(-e / 2, c, -e / 2, e, max(1, int(round(l * .4))), e, core(ICE))
    return q


# ================================================================ skeleton: every rib is an arrow
@taken('skeleton', 1)
def skeleton1():
    m = Sculpt('skeleton', 1, [((2, -4, -4), 3), ((0, 4, -2), 4), ((-5, 4, 0), 3)], S_EYES)
    b, h = m.on('body'), m.on('head')
    for n, l in enumerate((*ARMS, *LEGS)):
        if n != 2:
            sinew(m, m.on(l), m.zone(l), 3, 1.2, n)
    m.eyes(h, ((1.8, -4.4, -4), (.1, 0, -1), 3))
    b.child('heart', (0, 4.6, -.6)).anim('pulse', 'x', .12, .26).mid(3, 4, 3, m.raw).mid(2, 2, 1, core(m.lum), 0, (0, 0, -1.6))
    # two ribs have pulled loose, ready to be shot
    for x, y in ((-1, 3), (1, 6), (-1, 8)):
        limb(b, 'rib', [(x * 3, y, -1.4), (x * 4, y - .6, -4), (x * 2.4, y - 1, -8)], [1.2, .9], bones(.2), hinge=[('sway', 'y', x * 5, .1, y)])
    m.whips(b, [((2, 1, 2), (.5, -1, .8)), ((-1.6, 3, 2), (-.6, -.7, 1))], 4, 2, 1.5)
    return m


@taken('skeleton', 2)
def skeleton2():
    m = Sculpt('skeleton', 2, [((2, -4, -4), 4), ((0, 4, -2), 7), ((-5, 4, 0), 5), ((2, 16, 0), 4)], S_EYES)
    m.pose('head', (0, -1, -1), (8, 0, -8))
    b, h = m.on('body'), m.on('head')
    m.chest(b, m.zone('body'), 5, .1, .85, 5, 1.2, sway=6)
    # a quiver that grows on its back
    for i, (x, y) in enumerate(((-3, 1), (-1, -.4), (1.2, .4), (3, 1.6), (0, 3), (-2, 4))):
        q = b.child('arrow', (x, y + 4, 2.4), (-16 - 4 * i % 3, 0, x * 7))
        limb(q, 'shaft', [(0, 4, 0), (0, -4, 0), (0, -10 - i % 3, 0)], [1.1, .9], bones(.2))
        for r in (45, 135):
            q.child('fletch', (0, -9 - i % 3, 0), (0, r, 0)).mid(3, 4, 0, membrane(FLESH, .1))
    b.child('quiver', (0, 6, 3)).mid(8, 9, 3, m.raw).mid(9, 2, 4, m.hard, 0, (0, -4, 0))
    m.jaw(h, (0, -1.6, 0), 6, 5, bone(.1, 1, .2), 26, teeth_h=1, tongue=4)
    m.eyes(h, ((0, -7.4, -4), (0, -.3, -1), 3), ((4, -4, -2), (1, 0, -.4), 2))
    for x in SIDES:
        limb(h, 'horn', [(x * 3, -7, 0), (x * 6, -10, 1), (x * 6, -14, -1)], [2, 1.2], bones(.12))
    for n, l in enumerate((*ARMS, *LEGS)):
        sinew(m, m.on(l), m.zone(l), 4, 1.7, n)
    m.arm(b, (3, 4, 2), (9, 1, 5), (12, 8, 1), 1.6, 3, 4, bones(.2)(0, 1), phase=1)
    m.feet(*LEGS, length=4)
    return m


@taken('skeleton', 3)
def skeleton3():
    m = Sculpt('skeleton', 3, [((0, 4, 0), 8)], S_EYES)
    m.hide('head', 'body', *ARMS)
    m.pose('head', (0, -11, -5))
    b, h = m.on('body'), m.on('head')
    # the spine has grown long, and one arm is a great bow
    m.neck(b, [(0, 11, 0), (0, 3, 3), (0, -5, 1), (0, -10, -3)], 4, 3, bones(.1), 7)
    m.spine(b, [(0, 8, 2.4), (0, 1, 5), (0, -7, 3)], 6, 5, 1.6, 4, up=(0, -.4, 1))
    for i in range(5):
        for x in SIDES:
            o = 7 - .7 * i
            limb(b, 'rib', [(x, -4 + 2.8 * i, 3), (x * o, -4 + 2.8 * i, 1), (x * o * .8, -3 + 2.8 * i, -5), (x * 1.6, -2 + 2.8 * i, -7)], [1.7, 1.4, 1], bones(.12), hinge=[('sway', 'y', x * 5, .1, i), ('attack', 'y', x * -16)])
    b.child('heart', (0, 1, -1)).anim('pulse', 'x', .1, .24).mid(5, 8, 5, m.raw).mid(3, 4, 7, core(m.lum))
    s = m.skull(h, (0, 0, 4), 8, 8, 8, 2, turn=(8, 0, 0), eyes=3)
    m.jaw(h, (0, .4, 2), 6, 9, bone(.1, 1, .2), 30, teeth_h=2, tongue=5)
    m.horns(s, (3, -7, -2), 6, 9, 3, 2.4)
    e = m.arm(b, (5, -3, 0), (13, 0, -5), (12, 3, -14), 2.6, 0, 3, bones(.12)(0, 1), 0)
    m.bow(b, (12, 3, -16), 15, 2.6, 6, .4)
    m.arm(b, (-5, -3, 0), (-14, -3, 1), (3, 1, -4), 2.4, 4, 5, bones(.12)(0, 1), -14)
    m.arm(b, (-4, 2, 1), (-12, 8, -1), (-10, 14, -8), 2, 4, 5, None, -34, 2)
    for i, x in enumerate((-4, -1.6, .8, 3.2)):
        limb(b, 'arrow', [(x * .5, 6, 5), (x, -6, 8), (x * 1.5, -17 - 2 * (i % 2), 9)], [1.4, 1.1], bones(.2))
        b.child('fletch', (x * 1.4, -15 - 2 * (i % 2), 9), (0, 40, 0)).mid(4, 5, 0, membrane(FLESH, .1))
    for l in LEGS:
        m.stride(l, 2, 1, 0, 3, 'hock', 2, skins=(bones(.1)(0, 1), m.dark, bones(.1)(0, 1)), claw_len=5, spikes=4)
    return m


@taken('skeleton', 4)
def skeleton4():
    v = VIOLET
    m = Sculpt('skeleton', 4, [((0, 4, 0), 12)], S_EYES)
    m.hide('head', 'body', *ARMS)
    m.pose('head', (0, -33, -7))
    b, h = m.on('body'), m.on('head')
    # an archer with the body of a centipede of ribs
    m.neck(b, [(0, 7, 24), (0, 1, 13), (0, 0, 2), (0, -10, -3), (0, -22, -1), (0, -30, -5)], 8, 5, bones(.08), 13)
    m.spine(b, [(0, -3, 21), (0, -5, 6), (0, -14, 3), (0, -27, 4)], 9, 10, 3, 8, up=(0, -.7, .8), sides=5)
    for i in range(6):
        for x in SIDES:
            o = 14 - 1.3 * abs(i - 1)
            y = -26 + 4.4 * i
            limb(b, 'rib', [(x * 2, y, 1), (x * o, y - 1, -2), (x * o * .8, y + 2, -11), (x * 3, y + 4, -14)], [3, 2.6, 1.7], bones(.08), hinge=[('sway', 'y', x * 4, .09, i), ('attack', 'y', x * -14)])
    c = b.child('heart', (0, -15, -6)).anim('pulse', 'x', .07, .2)
    c.mid(10, 14, 9, sac(v, NECRO, 5)).mid(6, 8, 13, core(v))
    for i in range(4):
        z = 6 + 6 * i
        for x in SIDES:
            limb(b, 'rib', [(x * 2, 1 + i, z), (x * 10, 3 + i, z), (x * 8, 12, z - 1), (x * 3, 14, z - 1)], [2.6, 2.2, 1.5], bones(.08))
            m.stilt(b, (x * 5, 5, z), 13, 13 - 2 * i, (x * (20 + 3 * (i % 2)), 24, -8 + 13 * i), 3.4, x + i * 1.6, 16)
    # three skulls watch three directions
    for x, y, z, t, k in ((0, 0, 0, 0, 1.0), (7, 4, 4, -40, .78), (-7, 4, 4, 40, .78)):
        q = h.child('head', (x, y, z), (0, t, 0), k)
        s = m.skull(q, (0, 0, 6), 13, 12, 12, 3, turn=(8, 0, 0), eyes=4, teeth_h=3)
        m.jaw(q, (0, .6, 3), 10, 14, bone(.1, 1, .2), 32, teeth_h=3, tongue=5 if x == 0 else 0)
        m.horns(s, (5, -11, -3), 9, 15, 4, 3.6, second=x == 0)
    # two bows, each as tall as a house
    for x in SIDES:
        m.arm(b, (x * 11, -25, -2), (x * 25, -20, -10), (x * 24, -14, -24), 5, 0, 3, bones(.08)(0, 1), 0)
        m.bow(b, (x * 24, -14, -27), 30, 5, 11, .34)
        m.arm(b, (x * 11, -20, -3), (x * 27, -13, 0), (x * 23, -13, -8), 4.4, 4, 7, bones(.08)(0, 1), -10, x)
        m.arm(b, (x * 9, -12, -5), (x * 17, -3, -10), (x * 11, 4, -20), 3.6, 4, 8, None, -34, x + 2)
    for i in range(9):
        x = -8 + 2 * i
        P = V(x * 1.3, -39 - 5 * (i % 3), 15)
        limb(b, 'arrow', [(x * .5, -14, 6), (x, -27, 11), P], [2.4, 1.8], bones(.15))
        b.child('fletch', P, (0, 40, x * 2)).mid(7, 9, 0, membrane(FLESH, .1))
    m.tail(b, [(0, 7, 24), (0, 3, 35), (0, -8, 42), (0, -20, 36)], 7, 3, 'sting')
    for l in LEGS:
        hip = m.stride(l, 0, 3, -2, 5, 'hock', 4, skins=(bones(.1)(0, 1), m.dark, bones(.1)(0, 1)), claw_len=8)[0]
        m.on(l).child('haunch', hip + V(0, -4, 0)).mid(7, 13, 8, m.raw).mid(8, 9, 7, bone(.1, .9, .1))
    return m


# ================================================================ stray: the cold keeps it together
@taken('stray', 1)
def stray1():
    m = Sculpt('stray', 1, [((2, -4, -4), 3), ((0, 4, -2), 4), ((-5, 4, 0), 3)], S_EYES)
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    for i, (x, y, z, d, k, w) in enumerate(((3.6, 0, 1, (.7, -1, .4), 6, 2), (2, .4, 2, (.3, -1, .6), 5, 1.6), (4.4, 2, .4, (1, -.4, .2), 4, 1.6))):
        crystal(b, (x, y, z), d, k, w)
    z = m.zone('left_arm')
    for i in range(3):
        crystal(l, z(.6, .2 + .28 * i, 0), (1, -.5, .2 * (i - 1)), 4 - i * .5, 1.4)
        claw(l, z(.6 * (i - 1), .97, -.4), (.2 * (i - 1), 1, -.3), 3.4, 1)
    m.eyes(h, ((-1.8, -4.4, -4), (-.1, 0, -1), 3))
    crystal(h, (2.6, -8, 1), (.4, -1, .2), 5, 1.8)
    b.child('heart', (0, 5, -1.6)).anim('pulse', 'x', .1, .2).mid(3, 4, 2, core(ICE))
    return m


@taken('stray', 2)
def stray2():
    m = Sculpt('stray', 2, [((2, -4, -4), 4), ((0, 4, -2), 6), ((-5, 4, 0), 5), ((2, 16, 0), 4)], S_EYES)
    m.pose('body', (0, 0, -1), (12, 0, 0)).pose('head', (0, 0, -3))
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    # the breath froze on its jaw, and the ice went on growing
    for i in range(5):
        x = -3 + 1.5 * i
        crystal(h, (x, -.6, -3.8), (x * .06, 1, -.2), 5 + 2 * (i % 2), 1.4)
    for i in range(7):
        x = -4 + 1.35 * i
        crystal(b, (x, 1 + i % 2, 2), (x * .16, -1, .9 - .1 * (i % 3)), 8 + 3 * (i % 3), 2.2)
    m.eyes(h, ((1.8, -4.4, -4), (.1, 0, -1), 3), ((-1.8, -4.4, -4), (-.1, 0, -1), 2), ((0, -7.4, -4), (0, -.3, -1), 2))
    m.chest(b, m.zone('body'), 4, .15, .8, 3.4, 1.1)
    z = m.zone('left_arm')
    l.child('block', z(.2, .8, 0)).mid(6, 7, 6, ice())
    for i in range(4):
        crystal(l, z(-.6 + .5 * i, 1, -.3), (-.3 + .2 * i, 1, -.3), 7, 1.8)
    robe(b, (0, 9, 0), 4, 2.4, 9, 11, 3, hide(CLOTH, .2), 8, membrane(CLOTH, .3), 25)
    m.feet(*LEGS, length=4)
    return m


@taken('stray', 3)
def stray3():
    m = Sculpt('stray', 3, [((0, 4, 0), 8)], S_EYES)
    m.hide('head', *ARMS)
    m.pose('body', (0, -4.5, -3), (34, 0, 0), (1.5, 1.2, 1.5)).pose('head', (0, -2, -12))
    b, h = m.on('body'), m.on('head')
    # it walks on its fists of ice under a hill of ice
    m.neck(b, [(0, -2, -4), (0, -3, -9), (0, -2, -12)], 5, 4, m.raw, 3)
    m.skull(h, (0, 1, 3), 8, 8, 7, 1, turn=(4, 0, 0), eyes=3)
    h.child('ice', (0, -4, 1)).mid(11, 11, 8, ice(6))
    m.jaw(h, (0, 1.4, 1), 6, 7, m.dark, 26, teeth_h=2)
    for i in range(6):
        x = -4 + 1.6 * i
        crystal(h, (x, 5, -5), (x * .06, 1, -.1), 7 + 3 * (i % 2), 1.7)
    for i in range(13):
        a = i * 2.4
        r = 5.4 * np.sqrt(i / 13)
        x, z = np.sin(a) * r * 1.5, 4 + np.cos(a) * r * 1.3
        crystal(b, (x, -3 + z * .5, z), (x * .1, -1, .28 + z * .04), 17 - 1.1 * i, 4 - .15 * i)
    for x in SIDES:
        limb(b, 'arm', [(x * 6, 0, -4), (x * 15, 2, -8), (x * 14, 14, -13)], [4, 4], lambda i, n: (m.raw, ice())[i], joint=m.hard, hinge=[('walk', 'x', 22, .6662, x * PI / 2), ('attack', 'x', -44)])
        q = b.child('fist', (x * 14, 17.4, -13)).anim('walk', 'pz', 5, .6662, x * PI / 2)
        q.mid(9, 9, 9, ice(6)).mid(7, 11, 7, ice(6))
        for i in range(3):
            crystal(q, (x * 2, -3 + 2 * i, -3 + 3 * i), (x, -.7, .3 * (i - 1)), 7, 2.4)
        m.eyes(b, ((x * 5, 1, -7), (x * .3, 0, -1), 3))
    robe(b, (0, 8, 5), 7, 6, 11, 15, 4, hide(CLOTH, .2), 8, membrane(CLOTH, .3), 40)
    for l in LEGS:
        m.stride(l, 1, 1.4, 5, 3.4, 'hock', 2, claw_len=5, skins=(m.raw, m.dark, ice()), spikes=0)
    return m


@taken('stray', 4)
def stray4():
    v = VIOLET
    m = Sculpt('stray', 4, [((0, 4, 0), 12)], S_EYES)
    m.hide('head', *ARMS, 'body')
    m.pose('head', (0, -20, -21))
    b, h = m.on('body'), m.on('head')
    # winter has shoulders now
    m.mass(b, (0, -14, 0), 30, 24, 26)
    m.mass(b, (0, -4, 11), 22, 20, 18, m.dark, phase=1)
    m.neck(b, [(0, -14, -8), (0, -20, -15), (0, -20, -20)], 11, 9, m.raw, 3)
    m.skull(h, (0, 1, 5), 15, 14, 13, 2, turn=(4, 0, 0), eyes=5, teeth_h=4)
    h.child('ice', (0, -8, 2)).mid(20, 20, 15, ice(7)).mid(17, 24, 12, ice(7))
    m.jaw(h, (0, 1.6, 2), 12, 14, m.dark, 26, teeth_h=4)
    for i in range(9):
        x = -8 + 2 * i
        crystal(h, (x, 9, -9 + abs(x) * .3), (x * .04, 1, -.1), 15 + 7 * (i % 2), 3)
    for i in range(7):
        a = np.radians(-60 + 20 * i)
        crystal(h, (np.sin(a) * 9, -17, 1), (np.sin(a) * .9, -np.cos(a), .1), 19 - 5 * (i % 2), 4)
    for i in range(20):
        a = i * 2.4
        r = 15 * np.sqrt(i / 20)
        x, z = np.sin(a) * r * 1.2, 5 + np.cos(a) * r
        crystal(b, (x, -22 + r * .5, z), (x * .05, -1, .2 + z * .02), 42 - 1.5 * i, 9 - .25 * i)
    # what it caught is still in there
    for i, (x, y, z, s) in enumerate(((-13, -22, -9, 1.1), (14, -18, -8, 1), (9, -28, 4, .9))):
        q = b.child('caught', (x, y, z), (0, x * -2, x), s)
        m.skull(q, (0, 3, 3), 6, 6, 6, 0, crown=False, eyes=2)
        q.mid(10, 11, 10, ice(6))
    for x in SIDES:
        limb(b, 'arm', [(x * 13, -16, -5), (x * 33, -14, -14), (x * 31, 9, -25)], [10, 9], lambda i, n: (m.raw, ice(6))[i], joint=m.hard, hinge=[('walk', 'x', 16, .6662, x * PI / 2), ('attack', 'x', -40)])
        q = b.child('fist', (x * 31, 13, -25)).anim('walk', 'pz', 8, .6662, x * PI / 2)
        q.mid(19, 19, 19, ice(7)).mid(15, 23, 15, ice(7)).mid(23, 14, 14, ice(7))
        for i in range(5):
            crystal(q, (x * 5, -7 + 3 * i, -8 + 4 * i), (x, -.7, .3 * (i - 2)), 15, 4.4)
        plate(b, (x * 17, -23, -4), (0, 0, x * 26), 14, 5, 15, .3, glow_mat=v)
        m.arm(b, (x * 11, -8, -11), (x * 19, -1, -19), (x * 11, 5, -28), 4, 4, 9, None, -34, x)
        m.eyes(b, ((x * 10, -17, -12.6), (x * .2, 0, -1), 5), ((x * 7, -9, -13), (x * .1, 0, -1), 4))
    b.child('heart', (0, -10, -12)).anim('pulse', 'x', .06, .16).mid(11, 11, 4, sac(v, NECRO, 5)).mid(6, 6, 6, core(v))
    robe(b, (0, -2, 8), 13, 13, 15, 26, 6, hide(CLOTH, .2), 7, membrane(CLOTH, .3), 45)
    for l in LEGS:
        m.stride(l, 8, 6, 10, 7, 'hock', 4, claw_len=9, skins=(m.raw, m.dark, ice()), spikes=0)
    return m


# ================================================================ bogged: a garden that looks back
def toadstool(m, b, at, to, h, r, eye_=0, red=True, phase=0):
    return m.mushroom(b, at, to, h, r, hide(CAPS if red else BROWN, .12), eye_, phase)


@taken('bogged', 1)
def bogged1():
    m = Sculpt('bogged', 1, [((2, -4, -4), 3), ((0, 4, -2), 4), ((-5, 4, 0), 3)], S_EYES)
    b, h = m.on('body'), m.on('head')
    for i, (x, y, z, d, l, r) in enumerate(((3, .4, 0, (.6, -1, 0), 4, 2), (-3, 1, 1, (-.7, -.8, .4), 3, 1.6), (2, 5, 2, (.4, -.3, 1), 3, 1.8), (-2, 8, -2, (-.4, -.2, -1), 2, 1.3))):
        toadstool(m, b, (x, y, z), d, l, r, 2 if i in (0, 2) else 0, i % 2 == 0, i)
    m.eyes(h, ((1.8, -4.4, -4), (.1, 0, -1), 3))
    for x in (-1.5, 0, 1.5):
        tentacle(h, (x, -.6, -3.8), (x * .1, 1, -.2), 3, 2, 1, .6, (-5, 0), 12, x)
    for n, l in enumerate(LEGS):
        sinew(m, m.on(l), m.zone(l), 3, 1.3, n)
    return m


@taken('bogged', 2)
def bogged2():
    m = Sculpt('bogged', 2, [((2, -4, -4), 4), ((0, 4, -2), 7), ((-5, 4, 0), 5)], S_EYES)
    m.hide('head/mushrooms')
    m.pose('head', (0, 0, -1), (6, 0, 12))
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    # the caps lift the lid of the skull
    for i, (x, z, d, k, r) in enumerate(((0, 0, (0, -1, -.1), 6, 3.4), (3, 1, (.8, -1, .2), 5, 2.4), (-3, 1, (-.8, -1, .2), 4, 2.2), (0, 3, (.1, -.8, 1), 4, 2.4))):
        toadstool(m, h, (x, -7.4, z), d, k, r, 3 if i == 0 else 2, i % 2 == 0, i)
    m.jaw(h, (0, -1.4, 0), 6, 5, m.pelt('head', .3), 26, teeth_h=1, tongue=4)
    for i, (x, y, z, d) in enumerate(((3.6, 1, 1, (1, -1, .3)), (-3.6, 2, 1, (-1, -1, .4)), (2, 5, 2, (.4, -.4, 1)), (-2, 8, 2, (-.4, -.2, 1)))):
        toadstool(m, b, (x, y, z), d, 4, 2.2, 2, i % 2 == 1, i)
    m.chest(b, m.zone('body'), 4, .15, .85, 3.6, 1.1)
    z = m.zone('left_arm')
    for i in range(5):
        a = i * 1.257
        limb(l, 'root', [z(0, .3, 0), z(np.sin(a) * 1.4, .7, np.cos(a) * 1.4), z(np.sin(a) * 1.7, 1.25, np.cos(a) * 1.7 - .8)], [1.7, 1], m.dark if i % 2 else m.raw, hinge=[('sway', 'x', 4, .1, i)])
    m.legs('root', 'left_leg', w=1.3)
    m.feet('right_leg', length=4)
    return m


@taken('bogged', 3)
def bogged3():
    m = Sculpt('bogged', 3, [((0, 4, 0), 8)], S_EYES)
    m.hide('head', 'body', *ARMS)
    m.pose('head', (0, -8, -2))
    b, h = m.on('body'), m.on('head')
    # a stump with the skull in a hollow of it
    limb(b, 'trunk', [(0, 15, 0), (0, 5, 1), (0, -5, 0), (0, -14, 2)], [10, 9, 8], strata(NECRO, FLESH, 2), joint=m.raw)
    for i in range(7):
        a = i * .9
        limb(b, 'bark', [(np.sin(a) * 5, 15, np.cos(a) * 5), (np.sin(a + .5) * 5.4, 2, 1 + np.cos(a + .5) * 5.4), (np.sin(a + 1) * 4.6, -13, 2 + np.cos(a + 1) * 4.6)], [2, 1.7], m.dark, joint=m.raw)
    b.child('hollow', (0, -5, -4)).mid(8, 11, 2, maw)
    s = m.skull(h, (0, 5, -1), 7, 7, 5, 1, turn=(6, 0, 0), eyes=3, crown=False)
    m.jaw(h, (0, 5.4, -2), 6, 6, m.pelt('head', .3), 30, teeth_h=2, tongue=5)
    toadstool(m, b, (0, -13, 2), (0, -1, -.06), 7, 9.4, 5, True, 0)
    for i, (x, y, z, d, k, r) in enumerate(((5, -7, 0, (1, -.8, -.1), 7, 4), (-5, -4, 1, (-1, -.7, 0), 6, 3.6), (3, -1, 6, (.4, -.6, 1), 6, 3.4), (-4, 4, 4, (-.7, -.4, 1), 4, 2.6), (5, 5, -2, (1, -.3, -.5), 4, 2.4))):
        toadstool(m, b, (x, y, z), d, k, r, 3, i % 2 == 1, i)
    for x in SIDES:
        P = [(x * 4, 0, -2), (x * 13, -3, -5), (x * 13, 8, -13)]
        limb(b, 'branch', P, [3.4, 2.6], m.dark, joint=m.raw, hinge=[('attack', 'x', -44), ('sway', 'x', 4, .1, x)])
        for i in range(4):
            limb(b, 'twig', [P[-1], V(*P[-1]) + V(x * (i - 1.5) * 1.6, 4, -2), V(*P[-1]) + V(x * (i - 1.5) * 2.4, 9, -5)], [1.4, .9], m.raw, hinge=[('sway', 'x', 5, .12, i)])
    for i in range(6):
        a = i * PI / 3 + .5
        limb(b, 'root', [(np.sin(a) * 4, 13, np.cos(a) * 4), (np.sin(a) * 9, 15, np.cos(a) * 9), (np.sin(a) * 12, 23.4, np.cos(a) * 12), (np.sin(a) * 17, 24, np.cos(a) * 17)], [3, 2.4, 1.4], m.dark if i % 2 else m.raw, joint=m.raw, hinge=[('walk', 'y', 14, .6662, i * PI)])
    m.legs('root', *LEGS, w=1.4)
    return m


@taken('bogged', 4)
def bogged4():
    v = VIOLET
    m = Sculpt('bogged', 4, [((0, 4, 0), 12)], S_EYES)
    m.hide('head', 'body', *ARMS)
    m.pose('head', (0, -22, -8))
    b, h = m.on('body'), m.on('head')
    # the swamp stood up
    limb(b, 'trunk', [(0, 10, 0), (0, -6, 3), (0, -22, 1), (0, -38, 5)], [22, 19, 15], strata(NECRO, FLESH, 3), joint=m.raw)
    for i in range(10):
        a = i * .63
        limb(b, 'bark', [(np.sin(a) * 11, 12, np.cos(a) * 11), (np.sin(a + .5) * 11, -10, 2 + np.cos(a + .5) * 11), (np.sin(a + 1) * 8.6, -36, 4 + np.cos(a + 1) * 8.6)], [4, 3.2], m.dark, joint=m.raw)
    b.child('hollow', (0, -13, -8)).mid(16, 24, 3, maw)
    s = m.skull(h, (0, 12, -1), 14, 14, 9, 2, turn=(6, 0, 0), eyes=5, crown=False, teeth_h=4)
    m.jaw(h, (0, 13, -2), 11, 12, m.pelt('head', .3), 32, teeth_h=4, tongue=7)
    c = toadstool(m, b, (0, -36, 5), (0, -1, -.05), 14, 23, 11, True, 0)
    for i in range(9):
        a = i * 2 * PI / 9
        eye(c, (np.sin(a) * 15, 14.4, np.cos(a) * 15), (np.sin(a) * .5, 1, np.cos(a) * .5), 5 if i % 2 else 4)
        tentacle(c, (np.sin(a + .3) * 17, .4, np.cos(a + .3) * 17), (0, -1, 0), 5, 5, 2.2, .8, (3, 3), 8, i, m.dark, 'bone')
    for i, (x, y, z, d, k, r) in enumerate(((11, -22, 0, (1, -.9, -.1), 17, 10), (-11, -14, 2, (-1, -.8, 0), 15, 9), (6, -10, 13, (.4, -.7, 1), 14, 8), (-9, 0, 10, (-.8, -.5, 1), 9, 6), (11, 1, -4, (1, -.4, -.5), 9, 5.4), (-10, 3, -5, (-1, -.4, -.6), 7, 4.4))):
        toadstool(m, b, (x, y, z), d, k, r, 6 if r > 7 else 4, i % 2 == 1, i)
    m.sacs(b, [((6, -28, -6), 3.4), ((-7, -27, -5), 3), ((9, -8, -8), 3)], v)
    for x in SIDES:
        P = [(x * 8, -20, -4), (x * 27, -27, -10), (x * 29, -4, -27)]
        limb(b, 'branch', P, [7.4, 6], m.dark, joint=m.raw, hinge=[('attack', 'x', -44), ('sway', 'x', 3, .09, x)])
        for i in range(5):
            k = (i - 2)
            limb(b, 'twig', [P[-1], V(*P[-1]) + V(x * k * 3.4, 9, -4), V(*P[-1]) + V(x * k * 5, 19, -11)], [3.2, 2], bones(.1) if i % 2 else m.raw, hinge=[('sway', 'x', 5, .1, i)])
        m.scythe(b, (x * 9, -3, -5), 14, 5, 18, 20, 4.6)
    for i in range(9):
        a = i * 2 * PI / 9 + .35
        limb(b, 'root', [(np.sin(a) * 9, 6, np.cos(a) * 9), (np.sin(a) * 21, 6, np.cos(a) * 21), (np.sin(a) * 28, 22, np.cos(a) * 28), (np.sin(a) * 38, 24, np.cos(a) * 38)], [6.4, 5.2, 3], m.dark if i % 2 else m.raw, joint=m.raw, hinge=[('walk', 'y', 10, .6662, i * PI)])
    m.legs('root', *LEGS, w=2.4)
    return m


# ================================================================ parched: the sand was never empty
def sandy(k=.2):
    return hide(SAND, k)


@taken('parched', 1)
def parched1():
    m = Sculpt('parched', 1, [((2, -4, -4), 3), ((0, 4, -2), 4), ((-5, 4, 0), 3)], S_EYES)
    b, h = m.on('body'), m.on('head')
    band = strata(SAND, NECRO, 1)
    for n, l in enumerate((*ARMS, 'left_leg')):
        z = m.zone(l)
        P = [z(np.sin(i * 1.7 + n) * 1.05, .1 + .13 * i, np.cos(i * 1.7 + n) * 1.05) for i in range(7)]
        limb(m.on(l), 'worm', P, [1.7] * 6, band, joint=m.dark)
    m.worm(h, [(2, -5, -3.4), (3.4, -6, -6), (2.4, -9, -8)], 1.9, 1.6, 1, band, 8, 2, 4)
    m.eyes(h, ((-1.8, -4.4, -4), (-.1, 0, -1), 3))
    for x, y in ((-2, 3), (1.6, 6), (-1, 9)):
        b.child('hole', (x, y, -2)).mid(2, 2, 1, maw)
    return m


@taken('parched', 2)
def parched2():
    m = Sculpt('parched', 2, [((2, -4, -4), 4), ((0, 4, -2), 6), ((-5, 4, 0), 5)], S_EYES)
    m.pose('head', (0, 0, -1), (-8, 0, -10))
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    band = strata(SAND, NECRO, 1)
    for i, (x, y, z, d, e) in enumerate(((2, 2, 2, (6, -5, 6), (9, -10, 2)), (-2, 4, 2, (-7, 0, 7), (-11, -5, 3)), (0, 8, 2, (1, 6, 9), (4, 1, 13)))):
        m.worm(b, [(x, y, z), d, e], 3, 2.4, 1, band, 8, 2, 5)
    m.worm(h, [(0, -1.6, -2), (0, 0, -7), (0, -3, -11)], 3.2, 2.6, 1, band, 6, 2, 4)
    m.jaw(h, (0, -1, 0), 6, 5, m.pelt('head', .3), 40, teeth_h=1)
    m.eyes(h, ((1.8, -4.4, -4), (.1, 0, -1), 3), ((-1.8, -4.4, -4), (-.1, 0, -1), 3))
    z = m.zone('left_arm')
    m.worm(l, [z(0, .5, 0), z(0, .9, -.4), z(.3, 1.35, -1.8)], 3.4, 3, 1.2, band, 5, 3, 4)
    m.chest(b, m.zone('body'), 4, .15, .85, 3.6, 1.1)
    robe(b, (0, 10, 0), 4, 2.4, 8, 9, 3, sandy(.2), 8, membrane(SAND, .3), 25)
    m.feet(*LEGS, length=4)
    return m


@taken('parched', 3)
def parched3():
    m = Sculpt('parched', 3, [((0, 4, 0), 8)], S_EYES)
    m.hide(*LEGS, *ARMS, 'head')
    m.pose('body', (0, -9, -2), (10, 0, 0)).pose('head', (0, -11, -4))
    b, h, r = m.on('body'), m.on('head'), m.on('')
    band = strata(SAND, NECRO, 2)
    # a nest of worms wears the bones like a coat
    s = m.skull(h, (0, 0, 4), 8, 8, 8, 1, turn=(10, 0, 0), eyes=3)
    m.jaw(h, (0, .4, 2), 6, 7, m.dark, 40, teeth_h=2)
    m.worm(h, [(0, 0, 1), (0, 1, -6), (0, -3, -12), (0, -1, -17)], 4.6, 3.6, 1.2, band, 6, 3, 6)
    for x in SIDES:
        m.worm(h, [(x * 2.6, -6, 0), (x * 7, -12, 2), (x * 10, -11, -6)], 3, 2.4, 1.1, band, 8, 2, 5)
        m.worm(b, [(x * 3, -6, 1), (x * 12, -8, 1), (x * 15, 2, -8), (x * 12, 4, -17)], 4.4, 3.6, 1.2, band, 6, 3, 7)
        limb(b, 'arm', [(x * 4, -7, 0), (x * 11, -3, 0), (x * 13, 7, -7)], [1.8, 1.5], bones(.15), hinge=[('attack', 'x', -30)])
        m.worm(b, [(x * 2, -2, 3), (x * 9, -9, 8), (x * 8, -19, 3)], 3.8, 3, 1.1, band, 7, 2, 6)
    m.chest(b, m.zone('body'), 5, .1, .9, 4.4, 1.4)
    for i in range(7):
        a = i * 2 * PI / 7 + .3
        limb(r, 'coil', curve([(np.sin(a) * 2, 5, np.cos(a) * 2), (np.sin(a) * 6, 14, np.cos(a) * 6), (np.sin(a + .5) * 11, 22, np.cos(a + .5) * 11), (np.sin(a + 1) * 17, 22.6, np.cos(a + 1) * 17)], 6), [4.4, 4.6, 4.4, 4, 3.4, 2.4], band, joint=m.dark, sway=3, phase=i, hinge=[('walk', 'y', 16, .6662, i * PI)])
    robe(b, (0, 4, 0), 5, 4, 10, 12, 3, sandy(.2), 14, membrane(SAND, .3), 20)
    return m


@taken('parched', 4)
def parched4():
    v = VIOLET
    m = Sculpt('parched', 4, [((0, 4, 0), 12)], S_EYES)
    m.hide(*LEGS, *ARMS, 'head', 'body')
    b, h, r = m.on('body'), m.on('head'), m.on('')
    band, dune = strata(SAND, NECRO, 3), hide(SAND, .28)
    # the skeleton is the bait. this is what holds it out
    P = curve([(0, 22, 34), (-9, 19, 20), (-6, 13, 4), (5, -2, 1), (3, -24, 6), (0, -42, -2), (0, -44, -16)], 15)
    n = len(P) - 1
    for i in range(n):
        c, d = (P[i] + P[i + 1]) / 2, P[i + 1] - P[i]
        w = [7, 10, 13, 16, 18, 20, 21, 21, 20, 20, 20, 20, 20, 21, 22][i]
        q = r.child('segment', c, look(d)).anim('sway', 'y', 2.5, .07, i * .5)
        L = int(np.linalg.norm(d)) + 2
        q.mid(w, int(w * .8), L, dune if i % 2 else band).mid(int(w * .8), w, L, dune if i % 2 else band).mid(int(w * .9), int(w * .9), max(2, L - 3), m.dark)
        for k in range(5):
            a = np.radians(-80 + 40 * k)
            if i % 2 == 0:
                spike(q, (np.sin(a) * w * .5, -np.cos(a) * w * .5, 0), (np.sin(a), -np.cos(a), .7), 8, 2.6)
    e = P[-1]
    q = h.child('maw', e, (8, 0, 0))
    q.mid(24, 24, 3, m.raw).mid(20, 20, 4, maw).child('light', (0, 0, -1)).anim('pulse', 'x', .04, .2).mid(9, 9, 3, core(v))
    q.child('gullet', (0, 0, 9)).mid(18, 17, 20, m.dark).mid(15, 20, 18, m.raw)  # so that no gap opens when it looks round
    for i in range(4):
        petal(q.child('ring', (0, 0, 0), (0, 0, 45 + 90 * i)), (0, -11, 0), (-34, 0, 0), 17, 26, dune, 26)
    for k, (R, c, l) in enumerate(((9.6, 14, 8), (6.4, 9, 6))):
        for i in range(c):
            a = 2 * PI * (i + .5 * k) / c
            spike(q, (np.cos(a) * R, np.sin(a) * R, -1), (-np.cos(a) * .6, -np.sin(a) * .6, -1), l, 2)
    for i in range(6):
        a = i * PI / 3 + PI / 6
        eye(r, V(0, -43, -8) + V(np.sin(a) * 11.4, -np.cos(a) * 11.4, 0), (np.sin(a), -np.cos(a), -.5), 5)
    # the archer on the tongue
    t = limb(q, 'tongue', [(0, 2, 0), (0, 5, -10), (0, 3, -20)], [5, 4], m.raw, joint=m.raw, sway=4)
    k = q.child('bait', (0, 0, -22)).anim('sway', 'z', 8, .06).anim('sway', 'x', 6, .05)
    k.child('spine', (0, 1, 0)).mid(2, 12, 2, bone(0, 1, .2))
    m.skull(k, (0, -5, 3), 7, 7, 7, 0, crown=False, eyes=3)
    m.jaw(k, (0, -4.6, 1), 5, 6, bone(.1, 1, .2), 34, teeth_h=1)
    for i in range(4):
        for x in SIDES:
            limb(k, 'rib', [(0, -3 + 2.2 * i, 1), (x * 4, -3 + 2.2 * i, 0), (x * 1.4, -2 + 2.2 * i, -3.6)], [1.1, .9], bones(.2))
    for x in SIDES:
        m.arm(k, (x * 3, -3, 0), (x * 9, -1, -2), (x * 8, -1, -10), 1.6, 3, 4, bones(.2)(0, 1), 0, x)
    for i in range(9):
        a = i * 2 * PI / 9
        x, z = np.sin(a), np.cos(a)
        S = 13 + 4 * (i % 3)
        m.worm(r, [(x * S, 24, 5 + z * S), (x * (S + 4), 12 - 4 * (i % 2), 5 + z * (S + 4)), (x * (S + 1), 2 - 8 * (i % 2), 3 + z * (S - 1)), (x * (S + 5), -4 - 10 * (i % 2), -2 + z * (S + 2))], 6, 4.4, 1.2, band, 5, 3, 7)
    return m


# ================================================================ wither skeleton: a knight of soot
@taken('wither_skeleton', 1)
def wskeleton1():
    m = Sculpt('wither_skeleton', 1, [((2, -4, -4), 3), ((0, 4, -2), 3), ((-5, 4, 0), 3)], S_EYES)
    b, h = m.on('body'), m.on('head')
    b.child('core', (0, 4.6, -.4)).anim('pulse', 'x', .14, .2).mid(3, 5, 3, core(VIOLET)).mid(5, 2, 2, core(VIOLET))
    m.eyes(h, ((1.8, -4.4, -4), (.1, 0, -1), 3))
    for x in SIDES:
        plate(m.on('left_arm' if x > 0 else 'right_arm'), (x * 5.6, .4, 0), (0, 0, x * 20), 5, 2, 5, .3, glow_mat=VIOLET)
        spike(m.on('left_arm' if x > 0 else 'right_arm'), (x * 6.6, -.4, 0), (x, -1, 0), 5, 1.6)
    for i in range(3):
        spike(h, (-2 + 2 * i, -8, 0), (-.3 + .3 * i, -1, .1), 4 + (i == 1) * 2, 1.4)
    z = m.zone('left_arm')
    sword(m, m.on('left_arm'), z(0, .85, -.3), (.2, .5, -1), 10, 2)
    m.spine(b, [(0, 1, 2), (0, 9, 2)], 4, 3, 1.2, up=(0, -.4, 1))
    return m


@taken('wither_skeleton', 2)
def wskeleton2():
    m = Sculpt('wither_skeleton', 2, [((2, -4, -4), 4), ((0, 4, -2), 5), ((-5, 4, 0), 4)], S_EYES)
    b, h = m.on('body'), m.on('head')
    burnt = coal(VIOLET, .08)
    m.chest(b, m.zone('body'), 5, .08, .85, 4.4, 1.3)
    b.child('core', (0, 5, -1)).anim('pulse', 'x', .1, .2).mid(5, 7, 4, sac(VIOLET, NECRO, 4)).mid(3, 4, 6, core(VIOLET))
    m.jaw(h, (0, -1.4, 0), 6, 5, burnt, 24, teeth_h=1)
    m.eyes(h, ((1.8, -4.4, -4), (.1, 0, -1), 3), ((-1.8, -4.4, -4), (-.1, 0, -1), 3))
    for i in range(5):
        a = np.radians(-60 + 30 * i)
        limb(h, 'crown', [(np.sin(a) * 4, -7.6, 0), (np.sin(a) * 6, -8 - np.cos(a) * 4, .6), (np.sin(a) * 6.4, -9 - np.cos(a) * 8, -.6)], [1.7, 1.1], burnt)
    for x in SIDES:
        g = m.on('left_arm' if x > 0 else 'right_arm')
        plate(g, (x * 5.8, .2, 0), (0, 0, x * 22), 6, 3, 6, .3, glow_mat=VIOLET)
        spike(g, (x * 7, -1, 0), (x, -1, 0), 7, 2)
    z = m.zone('left_arm')
    sword(m, m.on('left_arm'), z(0, .8, -.3), (.2, .4, -1), 17, 3, 2, burnt)
    robe(b, (0, .6, 1.6), 4.4, 1.6, 7, 20, 3, coal(VIOLET, .04), 10, membrane(COAL, .3), 80)
    m.greaves(*LEGS, spikes=4, size=1.2)
    m.feet(*LEGS, length=4)
    return m


@taken('wither_skeleton', 3)
def wskeleton3():
    m = Sculpt('wither_skeleton', 3, [((0, 4, 0), 7)], S_EYES)
    m.lum = VIOLET
    burnt = coal(VIOLET, .08)
    m.hide('head', 'body', 'left_arm')
    m.pose('head', (0, -12, -1)).pose('right_arm', (-3.4, -9, 0), (0, 0, 8), (1.6, 1.5, 1.6))
    b, h = m.on('body'), m.on('head')
    m.neck(b, [(0, 13, 1), (0, 4, 2), (0, -5, 2), (0, -11, 0)], 5, 4, burnt, 6)
    for i in range(5):
        for x in SIDES:
            o = 8 - .8 * i
            limb(b, 'rib', [(x, -7 + 3 * i, 2), (x * o, -7 + 3 * i, 1), (x * o * .8, -6 + 3 * i, -5), (x * 1.4, -4.6 + 3 * i, -6.6)], [2, 1.7, 1.2], burnt if i % 2 else bones(.1), hinge=[('sway', 'y', x * 4, .1, i), ('attack', 'y', x * -14)])
    c = b.child('core', (0, -1, -1.4)).anim('pulse', 'x', .08, .2)
    c.mid(6, 10, 6, sac(VIOLET, NECRO, 4)).mid(4, 6, 8, core(VIOLET))
    s = m.skull(h, (0, 0, 4), 8, 8, 8, 0, turn=(6, 0, 0), eyes=3, skin=burnt, crown=False)
    m.jaw(h, (0, .4, 2), 7, 7, burnt, 24, teeth_h=2)
    # the helmet grew
    for i in range(7):
        a = np.radians(-75 + 25 * i)
        limb(h, 'crown', [(np.sin(a) * 4, -6, 1), (np.sin(a) * 7.4, -6.6 - np.cos(a) * 5, 1.6), (np.sin(a) * 8, -8 - np.cos(a) * 12, -.6)], [2.4, 1.5], burnt)
    h.child('visor', (0, -7.4, -4.4), (12, 0, 0)).mid(10, 3, 2, m.hard)
    for x in SIDES:
        plate(b, (x * 9, -9, 1), (0, 0, x * 24), 9, 3, 10, .3, glow_mat=VIOLET)
        plate(b, (x * 11, -6, 1), (0, 0, x * 38), 7, 2, 9, .3, glow_mat=VIOLET)
        limb(b, 'spike', [(x * 10, -10, 1), (x * 15, -15, 2), (x * 15, -21, 0)], [2.6, 1.6], burnt)
    e = limb(b, 'arm', [(8, -7, 1), (15, -1, 0), (14, 7, -6)], [3.4, 3], m.hard, joint=burnt, hinge=[('attack', 'x', -56), ('sway', 'x', 4, .09)])
    sword(m, e[0], (6, 14, -7), (.1, -.25, -1), 32, 4.4, 4, burnt)
    e = limb(b, 'arm', [(-6, -2, 2), (-13, 1, 3), (-14, 8, -4)], [2.6, 2.2], m.raw, joint=burnt, hinge=[('attack', 'x', -44), ('sway', 'x', 4, .1, 2)])
    sword(m, e[0], (-8, 10, -5), (-.3, .3, -1), 20, 3, 2, burnt)
    robe(b, (0, -9, 4), 8, 2.4, 9, 32, 4, coal(VIOLET, .04), 9, membrane(COAL, .3), 95)
    for l in LEGS:
        m.stride(l, 1, 1.4, 0, 3.4, 'post', 2, claw_len=5, skins=(m.hard, burnt), spikes=5)
    return m


@taken('wither_skeleton', 4)
def wskeleton4():
    v = VIOLET
    m = Sculpt('wither_skeleton', 4, [((0, 4, 0), 9)], S_EYES)
    m.size = 1.25
    burnt = coal(v, .08)
    m.hide('head', 'body', *ARMS)
    m.pose('head', (0, -44, -4))
    b, h = m.on('body'), m.on('head')
    m.neck(b, [(0, 4, 2), (0, -10, 5), (0, -26, 4), (0, -42, 0)], 9, 7, burnt, 9)
    for i in range(7):
        for x in SIDES:
            o = 17 - 1.6 * i
            y = -36 + 5 * i
            limb(b, 'rib', [(x * 2, y, 4), (x * o, y - 1, 2), (x * o * .8, y + 2, -9), (x * 3, y + 4, -12)], [3.6, 3.2, 2.2], burnt if i % 2 else bones(.08), hinge=[('sway', 'y', x * 3, .09, i), ('attack', 'y', x * -14)])
    c = b.child('core', (0, -23, -3)).anim('pulse', 'x', .06, .18)
    c.mid(12, 20, 11, sac(v, NECRO, 5)).mid(8, 12, 15, core(v))
    eye(c, (0, -1, -8), (0, 0, -1), 7)
    s = m.skull(h, (0, 0, 7), 15, 14, 14, 0, turn=(6, 0, 0), eyes=5, skin=burnt, crown=False, teeth_h=4)
    m.jaw(h, (0, .8, 3), 13, 12, burnt, 24, teeth_h=4)
    h.child('visor', (0, -13, -7.6), (12, 0, 0)).mid(18, 5, 4, m.hard)
    for i in range(9):
        a = np.radians(-80 + 20 * i)
        limb(h, 'crown', [(np.sin(a) * 7, -10, 2), (np.sin(a) * 13, -11 - np.cos(a) * 10, 3), (np.sin(a) * 15, -13 - np.cos(a) * 25, -1)], [4.4, 2.8], burnt if i % 2 else m.hard)
    # its banner is a ring of the swords it has broken
    ring(b, (0, -30, 12), 19, 14, 3, burnt, speed=.02, each=lambda q, i, p, o: sword(m, q, p, tuple(o + V(0, 0, .05)), 21 if i % 2 else 15, 4, 0, burnt if i % 2 else None))
    for x in SIDES:
        for k in range(3):
            plate(b, (x * (17 + 3.4 * k), -40 + 6 * k, 3), (0, 0, x * (22 + 14 * k)), 17 - 3 * k, 5, 18 - 2 * k, .3, glow_mat=v)
        limb(b, 'spike', [(x * 19, -42, 3), (x * 29, -51, 5), (x * 29, -64, 1)], [5.4, 3.4], burnt)
        limb(b, 'spike', [(x * 14, -42, 4), (x * 19, -55, 7), (x * 17, -68, 4)], [4.6, 2.8], burnt)
        e = limb(b, 'arm', [(x * 17, -36, 3), (x * 31, -24, 1), (x * 28, -10, -13)], [7, 6.4], m.hard, joint=burnt, hinge=[('attack', 'x', -56), ('sway', 'x', 3, .08, x)])
        sword(m, e[0], (x * 11, 27, -16), (x * .15, -.3 if x > 0 else .1, -1), 62, 9, 8, burnt)
        e = limb(b, 'arm', [(x * 13, -24, 4), (x * 26, -13, 7), (x * 27, 3, -4)], [5, 4.4], m.raw, joint=burnt, hinge=[('attack', 'x', -44), ('sway', 'x', 4, .09, x + 2)])
        sword(m, e[0], (x * 14, 27, -8), (x * .5, .12, -1), 40, 6, 5, burnt)
    robe(b, (0, -38, 9), 17, 5, 13, 64, 7, coal(v, .04), 8, membrane(COAL, .3), 95)
    m.spine(b, [(0, -40, 9), (0, -22, 10), (0, -4, 7)], 7, 12, 3.6, 10, up=(0, -.3, 1))
    robe(b, (0, 0, 1), 8, 6, 9, 14, 5, m.hard, 14, membrane(COAL, .3), 0)
    for l in LEGS:
        m.stride(l, 13, 5, 1, 8, 'post', 4, claw_len=10, skins=(m.hard, burnt), spikes=11)
    return m


# ================================================================ husk: dry outside, busy inside
def bug(m, b, at, to, s, phase=0):
    """One of the swarm."""
    q = b.child('bug', at, look(to), s).anim('sway', 'z', 14, .4, phase)
    q.mid(2, 2, 4, m.hard).mid(3, 1, 2, m.dark, 0, (0, 0, 1))
    q.child('eye', (0, -.2, -2)).mid(2, 1, 1, core(VENOM))
    for x in SIDES:
        q.child('wing', (x * .8, -1, 0), (0, 0, x * -24)).anim('sway', 'z', 34, 1.4, phase).box(0 if x > 0 else -3, 0, 0, 3, 0, 2, membrane(NECRO, .15))
    return q


def swarm(m, b, y, r, n, s, speed, tilt=0):
    return ring(b, (0, y, 0), r, n, 0, m.dark, (90 + tilt, 0, 0), speed, lambda q, i, p, o: bug(m, q, p + V(0, 0, 2.4 * np.sin(i * 2.4)), (-o[1] * np.sign(speed), o[0] * np.sign(speed), .1), s * (1 + .2 * (i % 3)), i), 'swarm')


@taken('husk', 1)
def husk1():
    m = Sculpt('husk', 1, [((2, -4, -4), 3.4), ((2, 5, -2), 4), ((-6, 2, -4), 4), ((2, 16, 0), 4)], S_EYES)
    b, h = m.on('body'), m.on('head')
    for i, (x, y, s) in enumerate(((1.6, 3, 3), (-2, 5, 2), (1, 8, 2), (3, 6, 1), (-1.4, 9.6, 1))):
        b.child('hole', (x, y, -2)).mid(s, s, 1, maw)
        if s > 1:
            eye(b, (x, y, -1.8), (0, 0, -1), s - 1, lid=False)
    m.eyes(h, ((1.8, -4.4, -4), (.1, 0, -1), 3))
    h.child('hole', (-4, -5, 0)).mid(1, 3, 4, maw)
    for i, (x, y, z) in enumerate(((-4.6, -5, -1), (3, 1.4, -2.6), (-2.6, 3, -2.6))):
        bug(m, h if i == 0 else b, (x, y, z), (0, -1, -.2), .7, i)
    swarm(m, m.on(''), -9, 6, 4, .7, .09, 8)
    return m


@taken('husk', 2)
def husk2():
    m = Sculpt('husk', 2, [((2, -4, -4), 5), ((2, 5, -2), 6), ((-6, 2, -4), 6), ((2, 16, 0), 6)], S_EYES)
    m.pose('head', (0, 0, 0), (-14, 0, 0))
    b, h = m.on('body'), m.on('head')
    # the chest is a comb
    b.child('hole', (0, 6, -2)).mid(6, 10, 1, maw)
    for i in range(3):
        for j in range(2 + i % 2):
            x, y = (j - (1 + i % 2) / 2) * 2.4, 3 + 3 * i
            b.child('cell', (x, y, -2.6)).anim('pulse', 'x', .08, .15, i + j).mid(2, 2, 1, core(VENOM) if (i + j) % 2 else maw)
    m.jaw(h, (0, -2, 0), 7, 5, m.pelt('head', .3), 44, teeth_h=2)
    fang_row(h, (0, -2.4, -4.1), (0, 0, 0), 8, 2, 1)
    m.eyes(h, ((1.8, -5, -4), (.1, 0, -1), 3), ((-1.8, -5, -4), (-.1, 0, -1), 3))
    for i in range(6):
        bug(m, h, (np.sin(i * 1.05) * 2.4, -2, -5 - 1.2 * i), (.2 * np.sin(i), -.3, -1), .7, i)
    for x in SIDES:
        g = m.on('left_arm' if x > 0 else 'right_arm')
        for i in range(3):
            g.child('hole', (x * 7, 1 + i % 2, -2 - 3 * i)).mid(1, 2, 2, maw)
        for i in range(3):
            claw(g, (x * 5.6 + (i - 1) * 1.4, 4.6, -10), ((i - 1) * .15, .4, -1), 5, 1.3)
    m.ribs(b, m.zone('body'), 4, .1, .9, -.9, .4, 1.4, 1.1, .7, 4)
    swarm(m, m.on(''), -4, 9, 6, .9, .08, 10)
    swarm(m, m.on(''), 6, 10, 6, .8, -.07, -8)
    m.feet(*LEGS, length=4)
    return m


@taken('husk', 3)
def husk3():
    m = Sculpt('husk', 3, [((0, 4, 0), 8)], S_EYES)
    m.hide('head', 'body')
    m.pose('head', (0, -12, 0)).pose('right_arm', (-5, -7, 0), (30, 0, 8), (1.4, 1.5, 1.4)).pose('left_arm', (5, -7, 0), (30, 0, -8), (1.4, 1.5, 1.4))
    b, h, r = m.on('body'), m.on('head'), m.on('')
    own = m.pelt('body', .25)
    # nobody is in there. the skin stands open and the swarm moves it
    for x in SIDES:
        q = b.child('half', (x * 5, 2, 3), (0, x * -24, x * 5)).anim('sway', 'y', x * 5, .07).anim('attack', 'y', x * -22).anim('aggro', 'y', x * -8)
        q.box(-2 if x < 0 else 0, -9, -8, 2, 20, 9, own).box(-5 if x > 0 else 2, -9, -.4, 4, 20, 1, own)
        for i in range(6):
            spike(q, (0, -7.6 + 3.2 * i, -8), (-x * .8, .1, -1), 5 - (i % 2), 1.4)
        for i in range(4):
            q.child('cell', (x * -.4, -6 + 4.4 * i, -4)).anim('pulse', 'x', .1, .15, i).mid(2, 3, 5, sac(VENOM, NECRO, 4))
        c = h.child('half', (x * 1, 0, 3), (0, x * -20, x * 16)).anim('attack', 'y', x * -26).anim('sway', 'y', x * 5, .13)
        c.box(0 if x > 0 else -4, -8, -7, 4, 8, 8, m.pelt('head', .25)).box(-.6 if x > 0 else -.4, -7.4, -6.4, 1, 7, 7, maw)
        for i in range(4):
            spike(c, (0, -7 + 1.9 * i, -6.8), (-x, 0, -.7), 3, 1.1)
        m.eyes(c, ((x * 2, -4.4, -7), (x * .1, 0, -1), 3))
        g = m.on('left_arm' if x > 0 else 'right_arm')
        z = m.zone('left_arm' if x > 0 else 'right_arm')
        for i in range(3):
            claw(g, z((i - 1) * .6, .8, -1), ((i - 1) * .2, .5, -1), 8, 1.8)
            g.child('hole', z(x, .5, .5 - .5 * i)).mid(1, 3, 3, maw)
    m.neck(b, [(0, 13, 2), (0, 2, 4), (0, -8, 3), (0, -13, 1)], 4, 3, bones(.1), 7)
    c = b.child('hive', (0, 0, 0)).anim('pulse', 'x', .06, .3)
    c.mid(7, 12, 6, sac(VENOM, NECRO, 4)).mid(4, 8, 8, core(m.lum))
    for i in range(8):
        a = i * 2.4
        bug(m, b, (np.sin(a) * 3, -9 + 2.6 * i, -6 - 3 * abs(np.cos(a))), (np.sin(a), -.3, -1), 1, i)
    for i, (y, R, n) in enumerate(((-19, 8, 4), (-7, 17, 6), (6, 15, 5))):
        swarm(m, r, y, R, n, .9, .06 * (-1) ** i, 9 * (-1) ** i)
    for l in LEGS:
        m.stride(l, 2, 1, 1, 3.6, 'post', 1.6, skins=(own, bones(.1)(0, 1)), claw_len=5, spikes=4)
    return m


@taken('husk', 4)
def husk4():
    v = VIOLET
    m = Sculpt('husk', 4, [((0, 4, 0), 12)], S_EYES)
    m.hide('head', 'body', *ARMS)
    m.pose('head', (0, -38, 2))
    b, h, r = m.on('body'), m.on('head'), m.on('')
    own = m.pelt('body', .28)
    # a temple of skin
    m.neck(b, [(0, 8, 4), (0, -10, 9), (0, -28, 7), (0, -40, 3)], 8, 6, bones(.08), 11)
    for x in SIDES:
        q = b.child('half', (x * 12, -10, 8), (0, x * -26, x * 5)).anim('sway', 'y', x * 3, .06).anim('attack', 'y', x * -20).anim('aggro', 'y', x * -8)
        q.box(-4 if x < 0 else 0, -24, -21, 4, 48, 22, own).box(-13 if x > 0 else 4, -24, -1, 9, 48, 3, own)
        for i in range(10):
            spike(q, (0, -21 + 4.6 * i, -21), (-x * .8, .1, -1), 13 - 4 * (i % 2), 3)
        for i in range(6):
            for j in range(2):
                q.child('cell', (x * -.6, -18 + 7.4 * i, -14 + 8 * j + 3 * (i % 2))).anim('pulse', 'x', .1, .13, i + j).mid(4, 6, 6, sac(VENOM if (i + j) % 3 else v, NECRO, 4))
        for i in range(4):
            eye(q, (x * (4 if x > 0 else 4), -17 + 11 * i, -10 + 4 * (i % 2)), (x, 0, -.2), 5 if i % 2 else 4)
        c = h.child('half', (x * 2, 0, 5), (0, x * -24, x * 18)).anim('attack', 'y', x * -26).anim('sway', 'y', x * 5, .1)
        c.box(0 if x > 0 else -9, -17, -15, 9, 18, 17, m.pelt('head', .28)).box(-.8 if x > 0 else -.2, -16, -14, 1, 16, 15, maw)
        for i in range(6):
            spike(c, (0, -15 + 2.8 * i, -14.8), (-x, 0, -.7), 7, 2)
        m.eyes(c, ((x * 4.6, -9, -15), (x * .1, 0, -1), 5), ((x * 9, -11, -7), (x, -.1, -.3), 4))
        limb(c, 'horn', [(x * 6, -16, -4), (x * 15, -23, -3), (x * 15, -35, -7)], [4.4, 2.8], bones(.08))
        m.arm(b, (x * 14, -28, 3), (x * 34, -20, -2), (x * 32, 3, -17), 7, 4, 13, own, -44, x)
        m.arm(b, (x * 13, -10, 4), (x * 27, 2, 2), (x * 22, 13, -14), 5, 4, 9, None, -34, x + 2)
    c = b.child('hive', (0, -12, 1)).anim('pulse', 'x', .04, .24)
    c.mid(14, 30, 12, sac(VENOM, NECRO, 5)).mid(20, 18, 12, sac(VENOM, NECRO, 5)).mid(9, 20, 16, core(v))
    for i in range(6):
        hatchling(b, (np.sin(i * 2.4) * 6, -26 + 6 * i, -9), (np.sin(i * 2.4) * .5, -.2, -1), 1.5, i)
    for i, (y, R, n, s) in enumerate(((-62, 17, 5, 1.3), (-42, 37, 7, 1.5), (-20, 45, 8, 1.6), (2, 39, 6, 1.5))):
        swarm(m, r, y, R, n, s, .04 * (-1) ** i, 9 * (-1) ** i)
    m.spine(b, [(0, -34, 11), (0, -18, 14), (0, 0, 10)], 8, 11, 3.2, 9, up=(0, -.3, 1))
    for l in LEGS:
        m.stride(l, 8, 4, 5, 7.4, 'post', 4, skins=(own, bones(.08)(0, 1)), claw_len=10, spikes=9)
    return m


# ================================================================ drowned: the sea gave back something else
def barnacle(b, at, to, r, phase=0, eye_=0):
    q = b.child('barnacle', at, aim(to)).anim('pulse', 'x', .04, .1, phase)
    a = max(2, int(round(r * 2)))
    skin = lambda f: (f.fill(SHELL, bias=np.where(f.i % 2 == 0, .1, -.1)))
    q.box(-a / 2, -.6, -a / 2, a, max(1, int(r)), a, skin)
    c = max(1, a - 2)
    q.box(-c / 2, max(1, int(r)) - .6, -c / 2, c, max(1, int(r * .7)), c, skin).box(-c / 2 + .3, max(1, int(r)) - .4 + max(1, int(r * .7)), -c / 2 + .3, max(1, c - 1), 0, max(1, c - 1), maw)
    top = max(1, int(r)) + max(1, int(r * .7)) - .6
    if eye_:
        eye(q, (0, top, 0), (0, 1, -.2), eye_, lid=False)
    else:
        for i in range(3):
            tentacle(q, (np.sin(i * 2.1) * r * .3, top, np.cos(i * 2.1) * r * .3), (np.sin(i * 2.1) * .5, 1, np.cos(i * 2.1) * .5), 2, max(1, int(r)), max(.8, r * .3), .6, (9, 9), 16, i + phase)
    return q


def weed(b, at, l, w=2, phase=0):
    q = b
    p = at
    for i in range(3):
        q = q.child('weed', p, (0, 40 if i == 0 else 0, 0)).anim('sway', 'x', 8, .09, phase - i * .7).anim('sway', 'z', 6, .07, phase - i * .7)
        h = max(1, int(round(l / 3)))
        q.box(-w / 2, 0, 0, w, h, 0, membrane(KELP, .16))
        p = (0, h, 0)


def pincer(m, b, elbow, at, to, l, w, skin, hinge=()):
    """A crab claw. `at` is the wrist."""
    d = unit(V(*to))
    limb(b, 'arm', [elbow, at], [w * .5], m.raw, joint=m.hard)
    q = b.child('pincer', at, frame_y(d, V(1, 0, 0)))
    for a in hinge:
        q.anim(*a)
    a, c, e = int(round(w)), int(round(l * .45)), int(round(w * .8))
    q.box(-a / 2, 0, -e / 2, a, c, e, skin).box(-a / 2 - 1, 2, -e / 2 + 1, a + 2, max(1, c - 3), max(1, e - 2), skin)
    for s, big in ((-1, 1), (1, .72)):
        p = q.child('finger', (s * a * .26, c - .6, 0), (0, 0, s * -13)).anim('attack', 'z', s * 20).anim('sway', 'z', s * 5, .14).anim('aggro', 'z', s * -9)
        k, L = max(2, int(round(a * .46 * (.7 + .3 * big)))), int(round(l * .55 * (.7 + .3 * big)))
        p.box(-k / 2, 0, -e / 2 + .5, k, int(L * .6), max(1, e - 1), skin)
        r = p.child('tip', (0, int(L * .6) - .4, 0), (0, 0, s * 20))
        r.box(-k * .4, 0, -e / 2 + 1, max(1, int(k * .8)), int(L * .5), max(1, e - 2), skin)
        for i in range(4):
            spike(p, (-s * k * .45, L * (.1 + .14 * i), 0), (-s, .3, 0), max(2, w * .28), max(1, w * .16))
    return q


CRAB = Mat('#3a0f16 #661c22 #9a3230 #c8584a #ea8c74', base=.5, noise=.2)


@taken('drowned', 1)
def drowned1():
    m = Sculpt('drowned', 1, [((2, -4, -4), 3.4), ((2, 5, -2), 4), ((-6, 2, -4), 4), ((2, 16, 0), 4)], S_EYES)
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    for i, (x, y, z, d, r) in enumerate(((3, 1, -2, (.3, -.2, -1), 1.6), (1, 3, -2, (0, 0, -1), 1.2), (3.4, 4, -2, (.4, .1, -1), 1.3), (4, 2, 0, (1, -.2, 0), 1.5), (-2, 7, -2, (-.1, .2, -1), 1.4))):
        barnacle(b, (x, y, z), d, r, i, 1 if i == 0 else 0)
    barnacle(h, (3.8, -6, 0), (1, -.6, 0), 1.7, 2)
    barnacle(h, (2, -8, 1), (.2, -1, .1), 1.5, 3)
    m.eyes(h, ((-1.8, -4.4, -4), (-.1, 0, -1), 3))
    for x in (-1.6, 0, 1.6):
        tentacle(h, (x, -1.4, -4), (x * .1, 1, -.3), 3, 2, 1.2, .6, (-6, 0), 12, x)
    weed(b, (-4, 2, -1), 9, 2, 1)
    weed(l, (6, 5, -5), 7, 2, 2)
    weed(h, (-4, -6, 1), 8, 2, 3)
    return m


@taken('drowned', 2)
def drowned2():
    m = Sculpt('drowned', 2, [((2, -4, -4), 5), ((2, 5, -2), 6), ((-6, 2, -4), 6), ((2, 16, 0), 6)], S_EYES)
    m.hide('left_arm')
    m.pose('head', (0, 0, -1), (4, 0, -10))
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    crab = shell(CRAB, 3, .1)
    limb(l, 'arm', [(5, 2, 0), (8.6, 4, -3)], [4], m.raw, joint=m.raw)
    pincer(m, l, (8.6, 4, -3), (8.6, 4.6, -8), (0, .1, -1), 15, 7, crab)
    # an anemone where the hair was
    for i in range(9):
        a = i * 2.4
        r = 3.4 * np.sqrt(i / 9)
        tentacle(h, (np.sin(a) * r, -7.8, np.cos(a) * r), (np.sin(a) * .5, -1, np.cos(a) * .5), 4, 2, 1.5, 1.1, (7, 5), 13, i, sac(CAPS, NECRO, 4))
    m.jaw(h, (0, -2, 0), 7, 5, m.pelt('head', .3), 26, teeth_h=2)
    fang_row(h, (0, -2.4, -4.1), (0, 0, 0), 8, 2, 1)
    m.eyes(h, ((1.8, -4.8, -4), (.1, 0, -1), 3), ((-4, -5, -2), (-1, 0, -.4), 2))
    for i, (x, y, d, r) in enumerate(((-3, 2, (-.3, -.2, -1), 2), (0, 4, (0, 0, -1), 1.6), (2.4, 7, (.2, .1, -1), 2), (-2, 9, (-.1, .2, -1), 1.5))):
        barnacle(b, (x, y, -2), d, r, i, 2 if i % 2 == 0 else 0)
    m.spine(b, [(0, 0, 2), (0, 5, 3), (0, 11, 2)], 5, 5, 1.7, 5, up=(0, -.4, 1))
    for i, p in enumerate(((4, 3, 1), (-4, 4, 1), (-2, 11, -2), (3, 11, 2))):
        weed(b, p, 10, 2, i)
    m.greaves(*LEGS, spikes=4)
    m.feet(*LEGS, length=4)
    return m


@taken('drowned', 3)
def drowned3():
    m = Sculpt('drowned', 3, [((0, 4, 0), 8)], S_EYES)
    m.hide('head', *ARMS)
    m.pose('body', (0, -4, -2), (28, 0, 0), (1.5, 1.2, 1.7)).pose('head', (0, -4, -8))
    b, h = m.on('body'), m.on('head')
    crab = shell(CRAB, 3, .14)
    # it carries a reef
    b.child('carapace', (0, 0, 4), (26, 0, 0)).mid(18, 6, 16, crab).mid(14, 9, 13, crab).mid(20, 3, 12, crab)
    for i in range(9):
        a = i * 2.4
        r = 7 * np.sqrt((i + .5) / 9)
        x, z = np.sin(a) * r, 5 + np.cos(a) * r
        barnacle(b, (x, -5 + z * .42, z), (x * .1, -1, .5), 2.6 - .1 * i, i, 2 if i % 3 == 0 else 0)
    m.neck(b, [(0, 0, -4), (0, -3, -8)], 6, 5, m.raw, 2)
    # the head has become an anemone with a mouth
    q = h.child('anemone', (0, -3, -3), look((0, -.2, -1)))
    q.mid(8, 8, 6, m.pelt('head', .3)).mid(6, 6, 7, maw)
    q.child('light', (0, 0, -3)).anim('pulse', 'x', .05, .2).mid(3, 3, 2, core(m.lum))
    for i in range(12):
        a = i * PI / 6
        tentacle(q, (np.sin(a) * 3.4, np.cos(a) * 3.4, -3), (np.sin(a) * .8, np.cos(a) * .8, -1), 4, 3, 1.8, 1.2, (8, 0), 12, i, sac(CAPS, NECRO, 4), attack=-14)
        spike(q, (np.sin(a) * 2.6, np.cos(a) * 2.6, -3.4), (-np.sin(a) * .5, -np.cos(a) * .5, -1), 3, 1)
    for x in SIDES:
        lamp(m, h, [(x * 3, -6, 1), (x * 5, -11, -1), (x * 6, -13, -4)], 1.6, 1, m.lum)
        eye(h, (x * 6, -13, -6), (0, 0, -1), 3)
        limb(b, 'arm', [(x * 6, 1, -4), (x * 14, -1, -7)], [4], m.raw, joint=m.hard)
        for i in range(3):
            m.stilt(b, (x * 6, 6, 1 + 3 * i), 10, 6, (x * (17 + 2 * (i == 1)), 24, -4 + 10 * i), 2.8, x + i * 2, 16)
    pincer(m, b, (14, -1, -7), (15, 3, -14), (-.2, .2, -1), 24, 11, crab, [('attack', 'x', -30)])
    pincer(m, b, (-14, -1, -7), (-14, 4, -13), (.2, .2, -1), 16, 7, crab, [('attack', 'x', -30)])
    for i, p in enumerate(((8, 0, 8), (-8, 0, 8), (5, 1, 13), (-4, 1, 13), (9, 2, 2))):
        weed(b, p, 14, 3, i)
    for l in LEGS:
        m.stride(l, 1, 1, 2, 3.4, 'hock', 2, claw_len=5, spikes=4)
    return m


@taken('drowned', 4)
def drowned4():
    v = VIOLET
    m = Sculpt('drowned', 4, [((0, 4, 0), 12)], S_EYES)
    m.hide('head', *ARMS, 'body')
    m.pose('head', (0, -12, -20))
    b, h = m.on('body'), m.on('head')
    crab = shell(CRAB, 4, .2, v)
    # a crab that drowned with a harbour on its back
    b.child('carapace', (0, -9, 4), (8, 0, 0)).mid(46, 14, 36, crab).mid(36, 20, 30, crab).mid(52, 7, 26, crab).mid(28, 25, 22, m.hard)
    m.mass(b, (0, 1, 2), 32, 12, 28, m.raw)
    for i in range(16):
        a = i * 2.4
        r = 18 * np.sqrt((i + .5) / 16)
        x, z = np.sin(a) * r * 1.15, 5 + np.cos(a) * r * .9
        barnacle(b, (x, -22 + r * .55, z), (x * .03, -1, .1), 5.4 - .16 * i, i, 5 if i % 3 == 0 else 0)
    # wreckage
    WOODEN = strata(BROWN, NECRO, 3)
    limb(b, 'mast', [(5, -20, 9), (8, -44, 11), (7, -62, 9)], [4.4, 3.2], WOODEN)
    limb(b, 'yard', [(-9, -47, 11), (8, -49, 9), (24, -52, 10)], [2.6], WOODEN)
    for i in range(4):
        s = b.child('sail', (-6 + 9 * i, -48 - i, 10)).anim('sway', 'x', 5, .06, i)
        s.box(-4, 0, 0, 8, 17 - 3 * (i % 2), 0, membrane(CLOTH, .3))
    lamp(m, b, [(7, -61, 9), (8, -66, 3), (8, -61, -2)], 2.4, 5, v)
    for i in range(5):
        limb(b, 'hull', [(-19 + 3 * i, -14, 17), (-24 + 2 * i, -26, 18), (-20 + 3 * i, -36 + 2 * i, 14)], [3.2, 2.2], WOODEN)
    q = h.child('anemone', (0, 0, -3), look((0, -.12, -1)))
    q.mid(21, 19, 12, m.pelt('head', .3)).mid(17, 15, 13, maw)
    q.child('light', (0, 0, -6)).anim('pulse', 'x', .04, .18).mid(8, 7, 3, core(v))
    for i in range(18):
        a = i * PI / 9
        tentacle(q, (np.sin(a) * 9, np.cos(a) * 8, -6), (np.sin(a) * .8, np.cos(a) * .8, -1), 5, 6, 3.6, 2.2, (8, 0), 11, i, sac(CAPS if i % 2 else VIOLET, NECRO, 4), attack=-14)
        spike(q, (np.sin(a) * 7.4, np.cos(a) * 6.4, -6.6), (-np.sin(a) * .5, -np.cos(a) * .5, -1), 7, 2)
    for x in SIDES:
        for i, (o, u) in enumerate(((9, 17), (16, 12))):
            limb(h, 'stalk', [(x * (5 + 3 * i), -9, 2), (x * o, -9 - u * .6, 0), (x * o * 1.1, -9 - u, -5)], [3.4, 2.6], m.dark, sway=5, phase=x + i)
            eye(h, (x * o * 1.1, -10 - u, -7), (x * .1, 0, -1), 7 - 2 * i)
        for i in range(4):
            m.stilt(b, (x * 19, -4, -6 + 7 * i), 21, 15, (x * (45 + 5 * (i in (1, 2))), 24, -21 + 20 * i), 6, x + i * 1.7, 13)
        limb(b, 'arm', [(x * 18, -5, -12), (x * 37, -14, -22)], [9], m.raw, joint=m.hard)
    pincer(m, b, (37, -14, -22), (38, -8, -34), (-.25, .1, -1), 50, 25, crab, [('attack', 'x', -26)])
    pincer(m, b, (-37, -14, -22), (-36, -8, -33), (.25, .16, -1), 33, 15, crab, [('attack', 'x', -26)])
    for i in range(11):
        a = -PI / 2 + PI * i / 10
        weed(b, (np.sin(a) * 24, -5, 6 + np.cos(a) * 17), 26 - 4 * (i % 3), 6, i)
    m.sacs(b, [((8, 7, -4), 4), ((-8, 7, 0), 4), ((0, 8, 8), 4.4)], v)
    for l in LEGS:
        m.stride(l, 3, 5, 0, 6, 'hock', 4, claw_len=8)
    return m


# ================================================================ giant: it is made of everyone
def torso(m, b, at, turn, s, own, head=True, phase=0):
    """Half of somebody who is stuck in there, still reaching out."""
    q = b.child('somebody', at, turn, s).anim('sway', 'x', 6, .07, phase).anim('sway', 'z', 5, .05, phase)
    q.box(-2.5, -5, -1.5, 5, 6, 3, own)
    if head:
        q.child('head', (0, -5, 0), (0, 0, 14 * np.sin(phase))).box(-2, -4, -2, 4, 4, 4, own).box(-1.5, -2.6, -2.2, 1, 1, 1, maw).box(.5, -2.6, -2.2, 1, 1, 1, maw).box(-1, -1.4, -2.2, 2, 1, 1, maw)
    for x in SIDES:
        limb(q, 'arm', [(x * 2.6, -4, 0), (x * 5, -4 - 1.6 * np.cos(phase + x), -3), (x * 4, -5 - 2 * np.cos(phase + x), -7)], [1.4, 1.2], own, hinge=[('sway', 'x', 14, .09, phase + x)])
    return q


@taken('giant', 1)
def giant1():
    m = Sculpt('giant', 1, [((2, -4, -4), 3.4), ((2, 5, -2), 4), ((-6, 2, -4), 4), ((2, 16, 0), 4)], S_EYES)
    m.size = 1.0
    b, h, l = m.on('body'), m.on('head'), m.on('left_leg')
    own = m.pelt('head', .25)
    wail(b, (2, 4, -2.2), (.1, 0, -1), 3, own, 1)
    wail(b, (-2, 8, -2.2), (-.1, 0, -1), 3, own, 2)
    wail(l, (3.8, 16, -.4), (1, 0, -.2), 3, own, 3)
    torso(m, b, (4, 1, 1), (0, -30, 60), .5, own, True, 0)
    m.eyes(h, ((1.8, -4.4, -4), (.1, 0, -1), 3))
    fang_row(h, (0, -1.6, -4.1), (0, 0, 0), 5, 1, 1)
    m.spine(b, [(0, 0, 2), (0, 10, 2)], 5, 2.4, 1, up=(0, -.4, 1))
    return m


@taken('giant', 2)
def giant2():
    m = Sculpt('giant', 2, [((2, -4, -4), 5), ((2, 5, -2), 6), ((-6, 2, -4), 6), ((2, 16, 0), 6)], S_EYES)
    m.size = 1.03
    m.pose('head', (-1.6, 0, 0), (0, 0, -8))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .25)
    # a second head that is not a zombie's
    q = b.child('second', (3.6, -.4, 0), (0, -10, 24)).anim('sway', 'z', 5, .06)
    limb(q, 'neck', [(0, 1, 0), (0, -2, 0)], [2.6], m.raw)
    m.skull(q, (0, -2, 2.4), 5, 5, 5, 0, crown=False, eyes=2, teeth_h=1)
    m.jaw(q, (0, -1.8, 1), 4, 5, own, 26, thick=1, teeth_h=1)
    m.jaw(h, (0, -2, 0), 7, 5, own, 28, thick=1, teeth_h=1)
    m.eyes(h, ((1.8, -4.6, -4), (.1, 0, -1), 2), ((-1.8, -4.6, -4), (-.1, 0, -1), 2), ((-4, -6, -1), (-1, -.2, -.2), 2))
    for i, (p, t, s) in enumerate((((-4, 3, 0), (0, 40, -70), .55), ((4, 7, 0), (0, -40, 80), .5), ((0, 9, -2), (60, 0, 8), .5), ((-1.6, 2, 2), (-50, 160, 0), .5))):
        torso(m, b, p, t, s, own, True, i)
    for i, (x, y) in enumerate(((-2, 4), (1.6, 5.4))):
        wail(b, (x, y, -2.2), (x * .06, 0, -1), 3, own, i)
    for x in SIDES:
        g = m.on('left_arm' if x > 0 else 'right_arm')
        wail(g, (x * 5.4, .4, -6), (0, -1, -.2), 3, own, x)
        for i in range(3):
            claw(g, (x * 5.6 + (i - 1) * 1.3, 4, -10), ((i - 1) * .15, .4, -1), 3.4, 1)
    m.greaves(*LEGS, spikes=3)
    return m


@taken('giant', 3)
def giant3():
    m = Sculpt('giant', 3, [((0, 4, 0), 8)], S_EYES)
    m.size = 1.06
    m.pose('body', (0, -1, 0), (8, 0, 0), (1.5, 1.05, 1.6)).pose('head', (-4, .6, -2), (0, 6, -10)).pose('left_arm', (3.4, 0, -1), (0, 0, 0), (1.5, 1.4, 1.5)).pose('right_arm', (-3.4, 0, -1), (0, 0, 0), (1.3, 1.2, 1.3))
    m.pose('left_leg', (1, 0, 0), (0, 0, 0), (1.3, 1, 1.3)).pose('right_leg', (-1, 0, 0), (0, 0, 0), (1.3, 1, 1.3))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .22)
    for i, (x, y, z, s, t) in enumerate(((3.4, -1, -1, 1.1, -8), (0, -4.6, 1, .8, 4))):
        q = b.child('head', (x, y, z), (0, t, x * 3), s).anim('sway', 'y', 7, .05, i)
        limb(q, 'neck', [(0, 2, 1), (0, -1, 1)], [4], m.raw)
        if i == 0:
            m.skull(q, (0, 0, 3), 7, 7, 7, 0, eyes=3, teeth_h=2)
        else:
            q.box(-3.5, -7, -3.5, 7, 7, 7, own)
            m.eyes(q, ((1.6, -4, -3.5), (.1, 0, -1), 2), ((-1.6, -4, -3.5), (-.1, 0, -1), 2))
        m.jaw(q, (0, .2, 1), 6, 6, own, 30, thick=1, teeth_h=1)
    m.jaw(h, (0, -2, 0), 7, 5, own, 30, thick=1, teeth_h=1)
    # the belly is a pit
    m.gape(b, (0, 7, -3.4), 9, 5, roll=90, n=6, fang=3, core_mat=m.lum, lip=2)
    for i in range(9):
        a = i * 2.4
        x = np.sin(a) * 6
        torso(m, b, (x, 1 + 1.1 * i, 3.4 * np.cos(a)), (30 * np.cos(a), -np.degrees(np.arctan2(x, -np.cos(a) * 3)), 40 * np.sin(a)), .55, own, True, i)
    for x in SIDES:
        g, z = m.on('left_arm' if x > 0 else 'right_arm'), m.zone('left_arm' if x > 0 else 'right_arm')
        for i in range(3):
            wail(g, z(x * (.2 + .3 * i), .1, .3 - .5 * i), (x * .5, -1, 0), 3, own, i)
            claw(g, z((i - 1) * .6, .8, -1), ((i - 1) * .15, .4, -1), 5, 1.4)
        wail(m.on('left_leg' if x > 0 else 'right_leg'), (x * 4.6, 17, -1), (x, 0, -.4), 3, own, x)
    m.spine(b, [(0, 0, 4), (0, 6, 5), (0, 12, 3)], 6, 4, 1.4, 4, up=(0, -.4, 1))
    m.greaves(*LEGS, spikes=3)
    return m


@taken('giant', 4)
def giant4():
    v = VIOLET
    m = Sculpt('giant', 4, [((0, 4, 0), 11)], S_EYES)
    m.size = 1.1
    m.hide('body', 'head', *ARMS)
    m.pose('head', (0, -10, -3))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .22)
    m.mass(b, (0, -4, 0), 19, 13, 12, own)
    m.mass(b, (0, 6, 0), 14, 12, 10, own, phase=1)
    m.gape(b, (0, 0, -6), 15, 7, roll=90, n=9, fang=4.4, core_mat=v, lip=3, tongue=5)
    # everyone it ever met
    q = h.child('head', (0, 1, 0))
    s = m.skull(q, (0, 0, 4), 9, 9, 8, 1, eyes=3, teeth_h=2)
    m.jaw(q, (0, .4, 2), 7, 8, own, 32, thick=2, teeth_h=2)
    for i in range(7):
        a = np.radians(-66 + 22 * i)
        limb(s, 'crown', [(np.sin(a) * 4, -8, -4), (np.sin(a) * 6.4, -9 - np.cos(a) * 4, -4), (np.sin(a) * 6.6, -10 - np.cos(a) * 9, -5)], [1.8, 1.1], bones(.1))
    for x in SIDES:
        q = b.child('head', (x * 8, -11, -1), (0, x * -16, x * 14), .85).anim('sway', 'y', 7, .05, x)
        limb(q, 'neck', [(0, 3, 1), (0, -1, 1)], [4.4], m.raw)
        q.box(-4, -8, -4, 8, 8, 8, own)
        m.eyes(q, ((1.8, -4.6, -4), (.1, 0, -1), 3), ((-1.8, -4.6, -4), (-.1, 0, -1), 3))
        m.jaw(q, (0, .2, 1), 7, 7, own, 32, thick=1, teeth_h=2)
        # two pairs of arms, knotted from smaller ones
        for k, (P, w) in enumerate(((((x * 9, -7, 0), (x * 18, -4, -2), (x * 17, 7, -10)), 6), (((x * 7, 1, -2), (x * 13, 6, -5), (x * 8, 11, -13)), 4))):
            e = limb(b, 'arm', P, [w, w * .9], (lambda i, n: own) if k == 0 else (lambda i, n: m.raw), joint=m.raw, hinge=[('attack', 'x', -40), ('sway', 'x', 3, .07, x + k), ('walk', 'x', 12, .6662, x * PI / 2)])
            hand = e[0].child('hand', V(*P[2]) - V(*P[0]))
            hand.mid(int(w), 3, int(w), own)
            for i in range(4):
                torso(m, hand, ((i - 1.5) * w * .3, 1, -1), (160, 0, (i - 1.5) * 16), .5 if k == 0 else .36, own, k == 0, i)
            if k == 0:
                for i in range(3):
                    wail(e[0], (V(*P[1]) - V(*P[0])) * (.3 + .3 * i) + V(0, -3, 0), (x * .2, -1, -.3), 3.4, own, i)
                torso(m, e[0], V(*P[1]) - V(*P[0]) + V(x * 2, -2, 0), (0, x * -40, x * 40), .6, own, True, x)
    for i in range(12):
        a = i * 2.4
        x, z = np.sin(a) * (8.4 - .2 * i), np.cos(a) * 5.4
        if z > -4:
            torso(m, b, (x, -8 + 1.6 * i, z), (34 * np.cos(a), -np.degrees(np.arctan2(x, -z)), 44 * np.sin(a)), .62, own, True, i)
    for i, (x, y) in enumerate(((-6.4, -5), (6.4, -6), (-5.6, 3), (5.6, 4), (0, 10.4))):
        wail(b, (x, y, -6 if y < 0 else -5.2), (x * .04, 0, -1), 4, own, i)
    m.spine(b, [(0, -9, 5), (0, 0, 7), (0, 10, 5)], 7, 6, 2, 6, up=(0, -.4, 1))
    for l in LEGS:
        P = m.stride(l, 0, 2.4, 0, 6, 'post', 1.4, skins=(own, m.raw), claw_len=5, spikes=4)
        g = m.on(l)
        wail(g, (P[0] + P[1]) / 2 + V(0, 0, -3), (0, 0, -1), 4, own, 1)
        wail(g, (P[1] + P[2]) / 2 + V(0, 0, -2.6), (0, 0, -1), 3.4, own, 2)
    return m


# ================================================================ zombie villager: it still wants to trade
Z_EYES = [(9, 14), (10, 14), (13, 14), (14, 14)]
WOOD = Mat('#2a1a0e #46301c #6a4a2c #8e6840 #b48c5c', base=.5, noise=.2)


def ware(m, b, at, l, s, kind=0, phase=0):
    """Something for sale, on a string."""
    q = b.child('string', at).anim('sway', 'z', 9, .08, phase).anim('sway', 'x', 7, .06, phase)
    q.box(-.5, 0, -.5, 1, int(l), 1, m.dark)
    e = q.child('ware', (0, int(l), 0), (0, 0, 0), s)
    if kind == 0:
        m.skull(e, (0, 7, 3), 6, 6, 6, 0, crown=False, eyes=2)
    elif kind == 1:
        eye(e, (0, 2.6, 0), (0, 0, -1), 5)
    elif kind == 2:
        e.mid(4, 6, 4, sac(VENOM, NECRO, 4), 0, (0, 3, 0)).mid(2, 4, 5, core(TEAL), 0, (0, 3, 0))
    else:
        e.mid(2, 6, 2, m.raw, 0, (0, 3, 0))
        for i in range(4):
            claw(e, ((i - 1.5) * .8, 6, 0), ((i - 1.5) * .2, 1, -.2), 4, .9)
    return q


@taken('zombie_villager', 1)
def zvillager1():
    m = Sculpt('zombie_villager', 1, [((2, -4, -4), 3.4), ((2, 5, -3), 4), ((-6, 2, -4), 4), ((2, 16, 0), 4)], Z_EYES)
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    # the nose split in two; one half sniffs, the other tastes
    for x in SIDES:
        tentacle(h, (x * .8, -2, -5.6), (x * .5, .6, -1), 4, 2, 1.6, .8, (-10, x * 5), 12, x, tip='bone')
    m.eyes(h, ((2.6, -8, -4), (.3, -.4, -1), 2), ((3.8, -5, -1), (1, 0, -.2), 3))
    ware(m, l, (6, 5, -5), 3, .5, 1, 1)
    ware(m, l, (7, 5, -2), 4, .45, 2, 2)
    ware(m, b, (-4, 8, -3), 3, .45, 2, 3)
    m.sacs(b, [((3.4, 4, -3), 1.6), ((1, 6, -3.2), 1.3)])
    for x in (-1, 0, 1):
        claw(l, (5.6 + x * 1.4, 4, -10), (x * .15, .5, -1), 3.4, 1.1)
    return m


@taken('zombie_villager', 2)
def zvillager2():
    m = Sculpt('zombie_villager', 2, [((2, -4, -4), 5), ((2, 5, -3), 6), ((-6, 2, -4), 6), ((2, 16, 0), 6)], Z_EYES)
    m.pose('body', (0, 0, 0), (14, 0, 0)).pose('head', (0, 0, -2), (4, 0, 0))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .3)
    # a second villager grows out of the back
    q = b.child('twin', (0, 1, 4), (-34, 180, 0)).anim('sway', 'x', 6, .06)
    q.box(-3, -5, -2, 6, 7, 4, m.raw)
    q.child('head', (0, -5, 0), (0, 0, 12)).box(-3, -7, -3, 6, 7, 6, own).box(-1, -3, -4.4, 2, 3, 2, own)
    m.eyes(q, ((-1.8, -8.6, -3), (-.1, 0, -1), 2), ((1.4, -9, -3), (.1, 0, -1), 2))
    for x in SIDES:
        m.arm(q, (x * 3, -4, 0), (x * 6, 0, -3), (x * 4, 2, -9), 1.6, 3, 3, own, -20, x)
        ware(m, m.on('left_arm' if x > 0 else 'right_arm'), (x * 6, 5, -5), 4, .55, 0 if x > 0 else 3, x)
        ware(m, m.on('left_arm' if x > 0 else 'right_arm'), (x * 5, 5, -8), 3, .5, 1 if x > 0 else 2, x + 2)
    m.jaw(h, (0, -.6, 0), 7, 5, own, 26, teeth_h=2, tongue=5)
    fang_row(h, (0, -.8, -4.1), (0, 0, 0), 8, 2, 1)
    m.eyes(h, ((0, -8, -4), (0, -.3, -1), 3))
    m.chest(b, Zone_((-4, 8, -3.4), (4, 20, 3)), 4, .05, .85, 3, 1)
    m.feet(*LEGS, length=4)
    return m


def stall(m, b, y, w, l, s, rows):
    """A frame of wood and bone that is full of things."""
    plank = strata(WOOD, NECRO, 2)
    for x in SIDES:
        limb(b, 'post', [(x * w, y + l, 0), (x * w * 1.05, y, 0)], [s * 1.6], plank)
    for i in range(rows):
        limb(b, 'beam', [(-w * 1.3, y + l * i / rows, 0), (w * 1.3, y + l * i / rows + (i % 2) * s, 0)], [s * 1.5], plank)


@taken('zombie_villager', 3)
def zvillager3():
    m = Sculpt('zombie_villager', 3, [((0, 4, 0), 8)], Z_EYES)
    m.hide('head')
    m.pose('body', (0, -2, -3), (34, 0, 0), (1.3, 1, 1.3)).pose('head', (0, 1, -12)).pose('right_arm', (-3, 1, -4), (24, 0, 0), (1.2, 1.3, 1.2)).pose('left_arm', (3, 1, -4), (24, 0, 0), (1.2, 1.3, 1.2))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .28)
    # it bends under its shop
    m.neck(b, [(0, 1, -4), (0, -3, -9), (0, -2, -13)], 5, 4, m.raw, 3)
    h.box(-4, -9, -6, 8, 10, 8, own)
    tentacle(h, (0, -2, -6), (0, .5, -1), 5, 3, 2.6, 1, (-12, 5), 12, 0, None, 'bone', attack=-10)
    for x in SIDES:
        m.eyes(h, ((x * 2, -5, -6), (x * .1, 0, -1), 3), ((x * 4, -7, -2), (x, -.2, -.3), 2))
    m.jaw(h, (0, 1, -1), 7, 6, own, 30, teeth_h=2)
    k = b.child('shop', (0, -6, 6), (-16, 0, 0))
    k.child('hump', (0, 5, 0)).mid(13, 10, 9, m.raw)
    stall(m, k, -18, 9, 22, 1.2, 3)
    k.child('roof', (0, -20, 0), (12, 0, 0)).mid(26, 1, 13, strata(CAPS, WOOD, 3))
    for i in range(6):
        ware(m, k, (-10 + 4 * i, -17, -3 + 2 * (i % 2)), 3 + i % 3, .75, (0, 1, 2, 0, 3, 1)[i], i)
    for i in range(4):
        ware(m, k, (-7 + 4.6 * i, -10, 3), 3 + i % 2, .7, (2, 0, 1, 2)[i], i + 4)
    for x in SIDES:
        g, z = m.on('left_arm' if x > 0 else 'right_arm'), m.zone('left_arm' if x > 0 else 'right_arm')
        for i in range(3):
            claw(g, z((i - 1) * .6, .8, -1), ((i - 1) * .15, .6, -1), 6, 1.5)
        m.arm(b, (x * 5, 6, -2), (x * 11, 10, -5), (x * 6, 10, -13), 2, 4, 4, own, -20, x)
        ware(m, b, (x * 6, 10, -13), 3, .6, 1 if x > 0 else 2, x)
    m.chest(b, Zone_((-5, 5, -7), (5, 17, 1)), 4, .1, .9, 3.4, 1.2)
    for l in LEGS:
        m.stride(l, 1, 1, 4, 3.6, 'hock', 2, claw_len=5, spikes=4)
    return m


@taken('zombie_villager', 4)
def zvillager4():
    v = VIOLET
    m = Sculpt('zombie_villager', 4, [((0, 4, 0), 12)], Z_EYES)
    m.hide('head', 'body', *ARMS)
    m.pose('head', (0, -10, -27))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .28)
    # the whole market came along
    m.mass(b, (0, -12, 1), 26, 20, 24, own)
    m.mass(b, (0, -3, 10), 22, 18, 16, phase=1)
    m.neck(b, [(0, -12, -8), (0, -20, -18), (0, -13, -26)], 11, 8, m.raw, 5)
    h.child('head', (0, -4, 0)).box(-8, -13, -10, 16, 19, 15, own)
    tentacle(h, (0, -3, -10), (0, .5, -1), 7, 5, 5.4, 1.4, (-10, 5), 11, 0, None, 'bone', attack=-10)
    for x in SIDES:
        m.eyes(h, ((x * 4, -10, -10), (x * .1, 0, -1), 5), ((x * 8, -13, -4), (x, -.2, -.3), 4), ((x * 3, -15.6, -9.6), (x * .1, -.3, -1), 3))
        h.child('brow', (x * 4, -13.4, -10.4), (0, 0, x * -14)).mid(7, 2, 2, m.dark)
    m.jaw(h, (0, 2, -2), 14, 11, own, 30, teeth_h=4)
    fang_row(h, (0, 2, -10.1), (0, 0, 0), 15, 4, 2)
    k = b.child('shop', (0, -20, 5), (-7, 0, 0)).anim('sway', 'z', 2, .06)
    stall(m, k, -44, 19, 48, 2.4, 4)
    q = k.child('back', (0, 0, 13))
    stall(m, q, -44, 19, 46, 2.4, 4)
    for x in SIDES:
        for i in range(3):
            limb(k, 'shelf', [(x * 19, -34 + 14 * i, 0), (x * 19, -34 + 14 * i, 13)], [2.6], strata(WOOD, NECRO, 2))
    k.child('roof', (0, -48, 2), (15, 0, 0)).mid(56, 2, 18, strata(CAPS, WOOD, 4))
    k.child('roof', (0, -48, 15), (-15, 0, 0)).mid(56, 2, 14, strata(CAPS, WOOD, 4))
    for i in range(7):
        s = k.child('fringe', (-24 + 8 * i, -45.6, -7)).anim('sway', 'x', 8, .08, i)
        s.box(-4, 0, 0, 8, 6, 0, membrane(CAPS, .16))
    kinds = (0, 1, 2, 3, 0, 2, 1, 0)
    for r in range(3):
        for i in range(7 - r % 2):
            ware(m, k, (-20 + 6.6 * i + 3 * (r % 2), -42 + 13 * r, -5 + 3 * (i % 2)), 4 + (i * 3) % 4, 1.15, kinds[(i + 2 * r) % 8], i + r)
    for x in SIDES:
        for i in range(4):
            ware(m, k, (x * 24, -45, -2 + 5 * i), 6 + 4 * (i % 2), 1.2, kinds[(i + (x > 0) * 3) % 8], i + x)
        lamp(m, k, [(x * 26, -46, -6), (x * 31, -50, -11), (x * 31, -45, -15)], 2.4, 5, v)
        # the traders: they are all still smiling
        t = b.child('trader', (x * 12, -16, -8), (0, x * -24, x * 16)).anim('sway', 'z', 5, .06, x)
        t.box(-5, -8, -4, 10, 14, 8, m.raw)
        t.child('head', (0, -8, 0), (0, 0, x * 8)).box(-5, -12, -5, 10, 12, 10, own).box(-1.5, -5, -7.4, 3, 5, 3, own)
        m.eyes(t, ((-2.6, -14, -5), (-.1, 0, -1), 3), ((2.6, -14, -5), (.1, 0, -1), 3))
        m.arm(b, (x * 13, -9, -7), (x * 28, -4, -14), (x * 20, 1, -30), 5, 4, 10, own, -30, x)
        ware(m, b, (x * 20, 1, -30), 5, 1.2, 1 if x > 0 else 2, x)
        m.arm(b, (x * 11, -2, -8), (x * 19, 6, -13), (x * 12, 9, -23), 4, 4, 8, None, -30, x + 2)
        m.stilt(b, (x * 9, 2, 12), 17, 9, (x * 28, 24, 25), 5.4, x, 14)
        m.stilt(b, (x * 10, 0, -4), 18, 9, (x * 31, 24, -9), 5.4, x + 2, 14)
    m.chest(b, Zone_((-11, -20, -12), (11, 4, 4)), 6, .1, .95, 6, 2.4)
    for l in LEGS:
        m.stride(l, 7, 6, 6, 7, 'hock', 4, claw_len=9, spikes=8)
    return m


# ================================================================ enderman: you looked
E_EYES = [(8, 12), (9, 12), (10, 12), (13, 12), (14, 12), (15, 12)]
VOID = Mat('#050308 #0b0711 #140d1d #20162c #33244a', base=.45, noise=.2)
ENDER = Mat('#5a0f8a #9428c8 #cc5cff #eaa4ff #ffe4ff', base=.6)


def void(k=.12):
    def paint(f):
        f.fill(VOID)
        n = f.noise(f.P, 4, 71)
        f.fill(FLESH, n > 1 - 2 * k)
        f.fill(ENDER, np.abs(f.noise(f.P, 5, 72)) < .025)
    return paint


@taken('enderman', 1)
def enderman1():
    m = Sculpt('enderman', 1, [((2, -16, -4), 3), ((0, -8, -2), 4), ((-6, 0, 0), 3), ((2, 8, 0), 3)], E_EYES)
    b, h = m.on('body'), m.on('head')
    m.jaw(h, (0, -14, 0), 7, 5, void(), 26, thick=1, teeth_h=2)
    fang_row(h, (0, -14.4, -4.1), (0, 0, 0), 8, 2, 1)
    m.eyes(h, ((0, -19, -4), (0, -.2, -1), 3))
    for x in SIDES:
        a = 'left_arm' if x > 0 else 'right_arm'
        g, z = m.on(a), m.zone(a)
        for i in range(3):
            claw(g, z((i - 1) * .3 - x * .4, 1, -.5), ((i - 1) * .15, 1, -.2), 6, 1.1)
        spike(g, z(x * .2, .48, 0), (x, -.7, .3), 4, 1.2)
    m.arm(b, (3, -11, 1), (8, -4, 3), (9, 8, -1), 1.6, 3, 5, void(), phase=1)
    b.child('core', (0, -9, -2)).anim('pulse', 'x', .12, .2).mid(3, 4, 1, core(ENDER))
    return m


@taken('enderman', 2)
def enderman2():
    m = Sculpt('enderman', 2, [((2, -16, -4), 4), ((0, -8, -2), 6), ((-6, 0, 0), 5), ((2, 8, 0), 5)], E_EYES)
    m.pose('head', (0, -3, -1), (4, 0, 0))
    b, h = m.on('body'), m.on('head')
    # the jaw reaches down to the chest
    m.jaw(h, (0, -15, 1), 7, 13, void(), 62, thick=2, teeth_h=3, tongue=6)
    h.child('throat', (0, -13, -1), (0, 0, 0)).box(-3, -2, -2, 6, 10, 3, maw).mid(2, 6, 1, core(ENDER), 0, (0, 2, -2))
    fang_row(h, (0, -17.4, -4.1), (0, 0, 0), 8, 4, 2)
    m.neck(b, [(0, -13, 1), (0, -17, 1)], 3, 3, void(), 2)
    m.eyes(h, ((-3.9, -21, -1), (-1, -.1, -.3), 2), ((3.9, -21, -1), (1, -.1, -.3), 2), ((0, -23.4, -3.6), (0, -.4, -1), 3))
    for x in SIDES:
        m.arm(b, (x * 3.6, -11, 1), (x * 11, -6, 3), (x * 11, 10, -3), 1.8, 4, 6, void(), phase=x)
        limb(h, 'horn', [(x * 3, -23, 0), (x * 7, -27, 1), (x * 7, -33, -1)], [1.9, 1.1], void(.05))
        a = 'left_arm' if x > 0 else 'right_arm'
        g, z = m.on(a), m.zone(a)
        for i in range(4):
            claw(g, z((i - 1.5) * .3 - x * .4, 1, -.5), ((i - 1.5) * .15, 1, -.2), 7, 1.2)
    m.chest(b, m.zone('body'), 4, .15, .85, 3.4, 1.1)
    m.feet(*LEGS, length=5, w=1.2)
    return m


def portal(m, b, at, r, w, n, tilt=(0, 0, 0), eyes_=0, turn=.03):
    """A ring with the night behind it."""
    q = b.child('portal', at, tilt)
    k = int(round(r * 1.3))
    for i, t in enumerate((0, 45)):
        q.child('dark', (0, 0, .3 * i), (0, 0, t)).mid(k, k, 1, lambda f: (f.fill(VOID), f.fill(ENDER, f.noise(f.P, 1.6, 81) > .74), f.fill(TEAL, f.noise(f.P, 1.6, 82) > .8))[0])
    for i in range(3):
        c = q.child('swirl', (0, 0, -.8 - .3 * i), (0, 0, 40 * i)).spin('z', .05 + .03 * i)
        c.mid(max(1, int(r * (1.1 - .3 * i))), max(1, int(r * .16)), 1, core(ENDER)).mid(max(1, int(r * .16)), max(1, int(r * (1.1 - .3 * i))), 1, core(ENDER))
    ring(q, (0, 0, 0), r, n, w, void(.2), speed=turn, each=lambda p, i, a, o: (eye(p, a + V(0, 0, -w * .55), (0, 0, -1), eyes_, ENDER) if eyes_ and i % 2 else spike(p, a, tuple(o), w * 2.6, w * .7)))
    return q


@taken('enderman', 3)
def enderman3():
    m = Sculpt('enderman', 3, [((0, -8, 0), 6)], E_EYES)
    m.hide('body', 'head', *ARMS)
    m.pose('head', (0, -13, -4))
    b, h = m.on('body'), m.on('head')
    m.neck(b, [(0, -3, 0), (0, -12, 3), (0, -22, 2), (0, -28, -2)], 4, 3, void(), 8)
    # the hole in its chest leads somewhere
    portal(m, b, (0, -13, -1), 6, 1.8, 10, eyes_=2)
    for i in range(4):
        for x in SIDES:
            limb(b, 'rib', [(x, -22 + 6 * i, 3), (x * 8, -22 + 6 * i, 1), (x * 7, -21 + 6 * i, -4)], [1.8, 1.3], bones(.1), hinge=[('sway', 'y', x * 5, .1, i)])
    h.box(-4, -21.6, -4, 8, 7, 8, void())
    m.eyes(h, ((-2.2, -18, -4), (-.1, 0, -1), 3), ((2.2, -18, -4), (.1, 0, -1), 3), ((0, -20.6, -4), (0, -.2, -1), 2), iris=ENDER)
    for x in SIDES:
        m.jaw(h, (x * 2, -14.4, 1), 4, 16, void(), 54, thick=2, teeth_h=3, turn=x * -10)
        limb(h, 'horn', [(x * 3, -21, 0), (x * 8, -26, 1), (x * 9, -34, -1), (x * 6, -40, -3)], [2.4, 1.9, 1.2], void(.05))
    fang_row(h, (0, -14.8, -4.1), (0, 0, 0), 8, 5, 2)
    tentacle(h, (0, -14, -1), (0, .5, -1), 7, 3, 2, .8, (-5, 7), 13, 0, m.dark, 'bone', attack=9)
    # too many arms, all of them too long
    for x in SIDES:
        for i, (y, E, W, w) in enumerate(((-21, (14, -30, 2), (18, -8, -6), 2.6), (-19, (16, -14, 3), (17, 9, -3), 2.4), (-15, (11, -5, 5), (14, 18, 3), 2.2))):
            m.arm(b, (x * 3, y, 2), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), w, 4, 9, void(), -36, x + i * 2)
    m.spine(b, [(0, -26, 4), (0, -14, 5), (0, -4, 2)], 7, 5, 1.6, 3, up=(0, -.3, 1))
    for l in LEGS:
        m.stride(l, 0, 1.4, 0, 2.8, 'hock', 2, claw_len=7, skins=(void(), void(), bones(.1)(0, 1)), spikes=5)
    return m


@taken('enderman', 4)
def enderman4():
    v = VIOLET
    m = Sculpt('enderman', 4, [((0, -8, 0), 8)], E_EYES)
    m.size = 1.3
    m.hide('body', 'head', *ARMS)
    m.pose('head', (0, -40, -8))
    b, h = m.on('body'), m.on('head')
    # the place between places has a doorkeeper
    m.neck(b, [(0, -8, 2), (0, -22, 8), (0, -42, 7), (0, -58, -2)], 8, 5, void(), 12)
    portal(m, b, (0, -27, -9), 15, 4, 16, eyes_=4, turn=.02)
    limb(b, 'stem', [(0, -27, 9), (0, -27, -9)], [5], void())  # what holds it, behind it
    for i in range(5):
        for x in SIDES:
            y = -50 + 9 * i
            limb(b, 'rib', [(x * 2, y, 8), (x * 20, y - 1, 5), (x * 21, y + 2, -6), (x * 14, y + 4, -12)], [3.6, 3, 1.9], void(.05) if i % 2 else bones(.08), hinge=[('sway', 'y', x * 4, .08, i), ('attack', 'y', x * -12)])
    q = h.child('head', (0, -21, 0))
    limb(q, 'nape', [(0, -4, 2), (0, 3, 6), (0, 10, 10)], [8, 7], void())
    q.box(-7, -14, -7, 14, 14, 14, void(.08)).box(-6, -17, -6, 12, 3, 12, void(.08))
    for x in SIDES:
        m.eyes(q, ((x * 3.8, -7, -7), (x * .1, 0, -1), 5), ((x * 3, -12, -7), (x * .1, -.2, -1), 3), ((x * 7, -9, -2), (x, 0, -.3), 4), iris=ENDER)
        m.jaw(q, (x * 3.6, .4, 2), 7, 19, void(.1), 40, thick=3, teeth_h=5, turn=x * -14)
        limb(q, 'horn', [(x * 5, -15, 0), (x * 14, -22, 2), (x * 17, -36, 0), (x * 11, -50, -5)], [4.6, 3.6, 2.2], void(.05))
        limb(q, 'horn', [(x * 3, -16, 0), (x * 6, -28, 3), (x * 4, -40, 0)], [3.6, 2.2], void(.05))
    eye(q, (0, -3.6, -7), (0, 0, -1), 4, ENDER)
    fang_row(q, (0, 0, -7.1), (0, 0, 0), 14, 9, 2)
    ring(q, (0, -12, 6), 24, 20, 2, void(.2), speed=-.015, each=lambda p, i, a, o: eye(p, a + V(0, 0, -1.4), (0, 0, -1), 3, ENDER) if i % 4 == 0 else spike(p, a, tuple(o), 5, 1.6) if i % 2 else None)
    for i in range(3):
        tentacle(q, ((i - 1) * 2.4, .6, -2), ((i - 1) * .3, .2, -1), 5, 4, 2.6, 1, (-4, 6), 12, i, m.dark, 'bone', attack=8)
    for x in SIDES:
        for i, (y, E, W, w) in enumerate(((-52, (30, -76, 4), (46, -40, -14), 5.4), (-47, (39, -53, 7), (50, -13, -4), 5), (-40, (37, -32, 9), (44, 7, 3), 4.6), (-31, (28, -14, 11), (31, 21, 11), 4.2))):
            e = m.arm(b, (x * 7, y, 6), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), w, 4, 16, void(.08), -34, x + i * 1.7)[-1]
            if i < 2:
                # pieces of other places, held in its claws
                p = V(x * W[0], W[1], W[2])
                c = e.child('piece', *seen(e, b, p + unit(p - V(x * E[0], E[1], E[2])) * 10, (14, 30, 8))).anim('sway', 'py', 1.5, .07, i + x).anim('sway', 'y', 12, .04, i)
                c.mid(9, 9, 9, m.raw if i else void(.4))
                eye(c, (0, 0, -4.6), (0, 0, -1), 4, ENDER)
    m.spine(b, [(0, -54, 8), (0, -32, 12), (0, -10, 7)], 10, 12, 3, 7, up=(0, -.3, 1))
    for l in LEGS:
        m.stride(l, 5, 4, 2, 5.6, 'hock', 5, claw_len=12, skins=(void(), void(), bones(.08)(0, 1)), spikes=9)
    return m
