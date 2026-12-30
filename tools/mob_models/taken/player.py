"""The infected player, and the dead one that gets up again. The own face, skin, armour and held items stay visible:
the right hand never changes shape so much that it can't hold something."""
from anatomy import *  # noqa: F401,F403
from taken import taken

EYES = [(9, 12), (10, 12), (13, 12), (14, 12)]
SKIN = Mat('#7d5a48 #96705a #b0866b #c49a7c #d3ab8c #e2bfa1', base=.5, noise=.2)


@taken('player', 1)
def player1():
    m = Sculpt('player', 1, [((3, -6, -4), 4), ((-6, 3, 0), 3), ((3, 4, -2), 4.4), ((6, 8, 0), 5), ((-2, 16, -2), 3.4), ((0, 6, 2), 4)], EYES, tint=(236, 226, 236))
    b, h, l, g = m.on('body'), m.on('head'), m.on('left_arm'), m.on('left_leg')
    # one side of the face is no longer theirs
    m.bulge(h, m.zone('head'), (.62, .12, -.55), 2.8)
    m.eyes(h, ((2.6, -5, -5), (.2, 0, -1), 4), ((4.4, -7.4, -2.4), (1, -.7, -.3), 2), ((4.6, -3, -1.6), (1, .1, -.4), 2))
    for x in (-1.2, .4, 2):
        tentacle(h, (x, -1, -4), (x * .1, 1, -.35), 3, 2, 1.1, .6, (-8, 0), 12, x)
    # ribs show on the left, with something bright under them
    b.child('hole', (2, 5, -2.2)).mid(4, 6, 1, maw).anim('pulse', 'x', .04, .2).mid(2, 4, 1, core(TEAL), 0, (0, 0, -.3))
    for i in range(3):
        limb(b, 'rib', [(.2, 2.6 + 2.2 * i, -2), (2.4, 3 + 2.2 * i, -3.8), (4.4, 2.6 + 2.2 * i, -2)], [1, 1], bones(.2))
    m.whips(b, [((3, 1.4, 2), (.8, -1, .8)), ((1.6, 5, 2.2), (.4, -.1, 1)), ((-2.6, 3, 2), (-.9, -.5, .8))], 5, 3, 2)
    m.spine(b, [(0, 0, 2.2), (0, 9, 2.4)], 4, 3, 1.2, up=(0, -.4, 1))
    # the left hand has turned into claws
    m.brawn('left_arm', grow=1.4, y0=.45, y1=.95)
    spike(l, (7.6, 2, 0), (1, -.9, .2), 5, 1.6)
    spike(l, (7.8, 6, .6), (1, -.6, .3), 4, 1.3)
    for q in (-1.5, 0, 1.5):
        claw(l, (6 + q, 11.4, -1.4), (q * .14, 1, -.3), 5, 1.3, attack=6)
    m.sacs(g, [((3.8, 15, 0), 1.5), ((4, 17, 1.4), 1.2), ((3, 16, -2), 1.1)])
    return m


@taken('player', 2)
def player2():
    m = Sculpt('player', 2, [((0, -6, -4), 5), ((-6, 3, 0), 4), ((0, 6, -2), 7), ((6, 8, 0), 7), ((-2, 16, -2), 5)], EYES)
    m.pose('head', (0, 0, -1), (6, 0, 14)).pose('left_arm', (.6, 0, 0), (0, 0, -8), (1.3, 1.24, 1.3))
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    # the jaw hangs open to the chest and the skull has burst on one side
    m.jaw(h, (0, -2, -.6), 7, 5, hide(SKIN, .35), 34, teeth_h=2, tongue=6)
    fang_row(h, (0, -2.4, -4.1), (0, 0, 0), 8, 2, 1)
    h.child('gape', (0, -1.6, -3.6)).box(-3.5, 0, 0, 7, 2, 3, maw)
    m.bulge(h, m.zone('head'), (.5, 0, 0), 3.8)
    m.eyes(h, ((2, -5, -5), (.1, 0, -1), 4), ((4.8, -7, -2), (1, -.5, -.4), 3), ((1.4, -9.4, -2), (.2, -1, -.5), 3), ((4.8, -4, 1), (1, 0, .1), 2))
    for i, (x, y, z) in enumerate(((3.4, -9, 1.6), (5, -6, 2.6), (1, -10, 2.6))):
        spike(h, (x, y, z), (x * .18, -1, .5), 6 - i, 1.8, -8)
    # the ribcage opens like a hand
    m.chest(b, m.zone('body'), 4, .12, .78, 4, 1.2, sway=5)
    b.child('hole', (0, 5.4, -2)).box(-3, -4, -.6, 6, 8, 1, maw)
    m.whips(b, [((1.4, 5, -2.4), (.3, .3, -1)), ((-1.4, 7.4, -2.4), (-.4, .4, -1))], 5, 2, 1.5, attack=8)
    m.spine(b, [(0, -.4, 2), (0, 5, 3), (0, 11, 2.4)], 6, 5, 1.6, 4, up=(0, -.4, 1))
    # the left arm is a weapon
    m.brawn('left_arm', grow=1.6, y0=.42, y1=.98, skin=m.raw)
    l.child('cuff', (6, 6.4, 0)).mid(5, 5, 5, m.hard, .3)
    for y in (2, 5, 8):
        spike(l, (8, y, 0), (1, -.9, .1), 6 - y * .3, 1.8)
    for q in (-1.6, 0, 1.6):
        claw(l, (6 + q, 11.4, -1.4), (q * .14, 1, -.35), 7, 1.6, attack=8)
    claw(l, (4.4, 9.4, -1.6), (-.6, .7, -.8), 5, 1.4)
    m.arm(b, (-3.4, 2.4, 2), (-9, -2, 5), (-10, 6, 1), 2, 3, 5, phase=2)
    m.whips(b, [((3, 1, 2), (.9, -1, .7)), ((2.4, 8, 2.2), (.7, .1, 1))], 6, 3, 2.3)
    m.feet('left_leg', 'right_leg', length=3)
    m.greaves('left_leg', at=.42, spikes=4)
    return m


@taken('player', 3)
def player3():
    m = Sculpt('player', 3, [((0, 6, 0), 9), ((0, 18, 0), 7), ((3, -6, 0), 5)], EYES, cover=.62)
    # the head has fallen to one side; what killed them grows from the neck
    m.keep('head', cover=.34)
    m.pose('head', (4.6, 2.6, -2.4), (16, -8, 58)).pose('body', (0, -1, 0), (10, 0, 0))
    m.pose('left_arm', (2.6, 0, 0), (0, 0, -12), (1.5, 1.45, 1.5)).pose('right_arm', (-1.4, -.4, 0), (0, 0, 6), (1.2, 1.1, 1.2))
    b, h, l, r = m.on('body'), m.on('head'), m.on('left_arm'), m.on('right_arm')
    limb(b, 'neck', [(-1, 3, 2), (-2, -3, 2), (-1.6, -9, -1)], [6, 5], m.raw, joint=m.raw)
    m.flower(b, (-1.4, -10, -2), (0, -.05, -1), 3.4, 7, 5, hide(SKIN, .4), 4, 44, 26, tongue=7)
    for x, y in ((1.8, -13.4), (-4.4, -13), (-1.2, -14.6)):
        m.eyes(b, ((x, y, -.6), ((x + 1.3) * .2, -.7, -1), 3))
    m.spine(b, [(-1.6, -9, 2.4), (-1.6, -4, 5), (0, 2, 4.4), (0, 10, 3.6)], 6, 6, 2, 6, up=(0, -.5, 1))
    limb(b, 'strand', [(1, 0, 0), (3, -1.4, -2), (4.4, .4, -3)], [2.4, 2], m.dark)
    m.eyes(h, ((-3.9, -5, -1), (-1, 0, -.3), 3))
    # open ribs
    m.chest(b, m.zone('body'), 5, .1, .9, 5, 1.4, sway=5)
    b.child('gut', (0, 7, -.6)).anim('pulse', 'x', .06, .14).mid(6, 9, 4, m.raw).mid(4, 7, 5, sac(TEAL, NECRO, 4))
    # left arm: a club of plates and claws
    m.brawn('left_arm', grow=1.4, y0=.04, y1=.4)
    l.child('cuff', (6, 7.4, 0)).mid(5, 6, 5, m.hard, .4)
    for y in (1, 4, 7, 9.6):
        spike(l, (8.2, y, 0), (1, -.8, .1), 7 - y * .3, 2)
    for q in (-1.6, 0, 1.6):
        claw(l, (6 + q, 11.4, -1.4), (q * .14, 1, -.35), 8, 1.7, attack=8)
    claw(l, (4.4, 9.4, -1.6), (-.6, .7, -.8), 6, 1.5)
    # right arm keeps its hand
    m.brawn('right_arm', grow=1.2, y0=.04, y1=.42)
    for y in (0, 3, 6):
        spike(r, (-8, y, .4), (-1, -.8, .3), 6 - y * .4, 1.7)
    m.arm(b, (-3.6, 3, 2), (-11, -3, 6), (-14, 6, 0), 2.6, 4, 6, phase=2)
    m.scythe(b, (3.6, 3, 2), 8, 9, 13, 10, 2.8)
    m.feet('left_leg', 'right_leg', length=5)
    m.greaves('left_leg', 'right_leg', at=.42, spikes=5)
    return m


@taken('player', 4)
def player4():
    v = VIOLET
    m = Sculpt('player', 4, [((0, 6, 0), 12), ((0, 18, 0), 9)], EYES, cover=.7)
    # their own face is still there, in the chest
    m.keep('head', cover=.3)
    m.pose('head', (0, 6.4, -5.4), (-4, 0, 0), .92).pose('body', (0, -12, 0), (12, 0, 0), (1.35, 1.25, 1.35))
    m.pose('left_arm', (6, -9, 1), (0, 0, -14), (1.9, 1.8, 1.9)).pose('right_arm', (-5.4, -9, 1), (0, 0, 10), (1.7, 1.55, 1.7))
    m.pose('left_leg', (2.4, -8.6, 1), (0, 0, 0), (1.7, 1.72, 1.7)).pose('right_leg', (-2.4, -8.6, 1), (0, 0, 0), (1.7, 1.72, 1.7))
    b, h, l, r = m.on('body'), m.on('head'), m.on('left_arm'), m.on('right_arm')
    m.eyes(h, ((3.2, -8.2, -3), (.4, -1, -.6), 3))
    for x in (-1, 1):
        for i in range(4):
            # the ribs hold the face like fingers
            limb(b, 'rib', [(x * 4, 1 + 2.7 * i, -1), (x * 8, 1.4 + 2.7 * i, -5), (x * 7, 1.8 + 2.6 * i, -9), (x * 4.4, 2 + 2.6 * i, -10.2)], [1.8, 1.5, 1], bones(.15), hinge=[('sway', 'y', x * 5, .09, i), ('attack', 'y', x * -14)])
    m.whips(b, [((3.6, 11.4, -3), (.7, .8, -1)), ((-3.6, 11.4, -3), (-.7, .8, -1))], 5, 3, 2.2, attack=8)
    # the new head
    limb(b, 'neck', [(0, 2, 4), (0, -4, 4), (0, -9, 0)], [8, 7], m.raw, joint=m.raw)
    s = m.skull(b, (0, -6.6, 1.6), 8, 7, 7, 2, turn=(-6, 0, 0), eyes=3, teeth_h=3)
    m.eyes(s, ((0, -5.4, -7), (0, -.2, -1), 2))
    for x in (-1, 1):
        m.jaw(b, (x * 2, -6, .6), 3, 9, m.dark, 32, teeth_h=3, turn=x * -14)
        limb(s, 'horn', [(x * 3.4, -6, -2), (x * 8, -9, -1), (x * 10, -15, 0), (x * 7, -21, -2)], [3.4, 2.7, 1.8], bones(.1))
        limb(s, 'horn', [(x * 2, -7, -3), (x * 3.4, -12, -3.6), (x * 2.6, -17, -5)], [2.4, 1.6], bones(.1))
        plate(b, (x * 6.6, -1.4, 1), (0, 0, x * 24), 7, 3, 8, .3, glow_mat=v)
        spike(b, (x * 7.6, -2.6, 1), (x, -1.2, .1), 8, 2.6)
        m.scythe(b, (x * 4, 2, 3), 12, 10, 15, 13, 3.6)
        for k in range(3):
            horn(b, (x * (3.6 - .8 * k), 1 + 4 * k, 4), (x * .8, -.7 + .3 * k, 1), 13 - 2 * k, 3.2, 14, 5, 6)
    tentacle(b, (0, -6, -2), (0, .2, -1), 4, 3, 2.4, .8, (-6, 7), 14, 0, m.dark, 'bone')
    m.spine(b, [(0, -9, 4.4), (0, -3, 7), (0, 4, 6), (0, 11, 4.6)], 7, 9, 2.8, 8, up=(0, -.5, 1), sides=5)
    m.sacs(b, [((3.4, 12, 1), 2.4), ((-3.4, 12, 1), 2.4), ((0, 12.6, 1), 2.8)], v)
    # arms
    m.brawn('left_arm', grow=1.4, y0=.04, y1=.4)
    m.brawn('right_arm', grow=1.2, y0=.04, y1=.42)
    l.child('cuff', (6, 7.4, 0)).mid(6, 7, 6, m.hard, .3)
    r.child('cuff', (-6, 5.6, 0)).mid(5, 4, 5, m.hard, .3)
    for y in (0, 3.4, 6.8, 9.6):
        spike(l, (8.6, y, 0), (1, -.8, .1), 7 - y * .3, 2)
        if y < 7:
            spike(r, (-8.2, y, .4), (-1, -.8, .3), 6 - y * .4, 1.8)
    for q in (-1.6, 0, 1.6):
        claw(l, (6 + q, 11.4, -1.4), (q * .14, 1, -.35), 8, 1.7, attack=8)
    claw(l, (4.4, 9.4, -1.6), (-.6, .7, -.8), 6, 1.5)
    m.feet('left_leg', 'right_leg', length=4, w=1.2)
    m.greaves('left_leg', 'right_leg', at=.4, spikes=5)
    return m
