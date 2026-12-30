"""Strider, hoglin, zoglin, ravager, polar bear, panda, sniffer."""
from anatomy import *  # noqa: F401,F403
from taken import taken

LEGS4 = ('right_front_leg', 'left_front_leg', 'right_hind_leg', 'left_hind_leg')
FRONT, HIND = LEGS4[:2], LEGS4[2:]
SIDES = (-1, 1)


# ================================================================ strider: a furnace on stilts
BRISTLES = tuple(f'body/{s}_{h}_bristle' for s in ('left', 'right') for h in ('top', 'middle', 'bottom'))


def strider_hair(m, b, rows, n, length, w):
    for x in SIDES:
        for k in range(rows):
            for i in range(3):
                tentacle(b, (x * 8, -3 + 5 * k, -5 + 5 * i), (x, -.3 + .3 * k, (i - 1) * .3), n, length, w, .7, (-8, 6 * x), 14, i + k * 2, m.dark if (i + k) % 2 else m.raw, 'bone')


@taken('strider', 1)
def strider1():
    m = Sculpt('strider', 1, [((6, -2, -8), 5), ((-6, 6, -8), 6), ((8, 2, 3), 6), ((0, -4, 4), 6)])
    b = m.on('body')
    # the bristles are alive
    for x in SIDES:
        for i in range(4):
            tentacle(b, (x * 8, -2 + 3 * (i % 3), -6 + 4 * i), (x, .1, 0), 4, 3, 1.4, .7, (-9, 6 * x), 14, i, m.dark)
    b.child('crack', (0, 9.4, 0)).anim('pulse', 'x', .04, .13).mid(10, 3, 10, sac(FIRE, NECRO, 5))
    m.eyes(b, ((-4, 1, -8), (-.1, -.1, -1), 5), ((5.4, -1.6, -8), (.2, -.1, -1), 3))
    fang_row(b, (0, 7, -8.2), (0, 0, 0), 10, 3, 2)
    m.spine(b, [(0, -4, -5), (0, -4, 6)], 5, 5, 2)
    for l in ('left_leg', 'right_leg'):
        z = m.zone(l)
        limb(m.on(l), 'vein', [z(-1, .1, -1), z(1, .4, .4), z(-.8, .7, -1), z(.6, .95, .6)], [1.4, 1.2, 1], m.dark)
    return m


@taken('strider', 2)
def strider2():
    m = Sculpt('strider', 2, [((6, -2, -8), 8), ((-6, 6, -8), 9), ((8, 2, 3), 8), ((0, -4, 4), 9)])
    m.hide(*BRISTLES).lift(('left_leg', 'right_leg'), 5)
    m.pose('body', (0, -5, 0))
    b = m.on('body')
    m.gape(b, (0, 6, -8), 12, 5, n=6, fang=4, core_mat=FIRE)
    m.eyes(b, ((-4.6, -1, -8), (-.1, -.1, -1), 5), ((4.6, -1, -8), (.1, -.1, -1), 5), ((0, -2.6, -8), (0, -.2, -1), 3))
    strider_hair(m, b, 2, 4, 3, 1.9)
    b.child('belly', (0, 10, 0)).anim('pulse', 'x', .04, .13).mid(12, 5, 12, sac(FIRE, NECRO, 5))
    m.spine(b, [(0, -4, -6), (0, -5, 0), (0, -4, 7)], 6, 7, 2.6, 7, sides=5)
    m.feet('left_leg', 'right_leg', length=6, w=1.6)
    for l in ('left_leg', 'right_leg'):
        z = m.zone(l)
        spike(m.on(l), z(0, .45, 1), (0, -.7, 1), 6, 2)
        m.on(l).child('knee', z(0, .45, 0)).mid(6, 5, 6, m.hard)
    return m


@taken('strider', 3)
def strider3():
    m = Sculpt('strider', 3, [((0, 2, 0), 14)])
    m.hide(*BRISTLES).lift(('left_leg', 'right_leg'), 14, 2)
    m.legs('crab', 'left_leg', 'right_leg', w=1.1)
    m.pose('body', (0, -14, 0))
    b = m.on('body')
    # four more legs, and a mouth all the way across
    for x in SIDES:
        m.stilt(b, (x * 7, 6, -5), 12, 8, (x * 19, 38, -11), 3, x)
        m.stilt(b, (x * 7, 6, 6), 12, 8, (x * 18, 38, 13), 3, x + 2)
    m.gape(b, (0, 5, -8), 15, 7, n=7, fang=6, core_mat=FIRE, tongue=5)
    m.eyes(b, ((-5, -2, -8), (-.1, -.1, -1), 5), ((5, -2, -8), (.1, -.1, -1), 5), ((0, -2.4, -8), (0, -.2, -1), 4), ((-8, 1, -4), (-1, 0, -.2), 3), ((8, 1, -4), (1, 0, -.2), 3))
    strider_hair(m, b, 1, 6, 3, 2.2)
    b.child('belly', (0, 11, 1)).anim('pulse', 'x', .04, .13).mid(13, 7, 13, sac(FIRE, NECRO, 5)).mid(9, 10, 9, sac(FIRE, NECRO, 5))
    # chimneys
    for i, (x, z, h) in enumerate(((-4, -2, 9), (4, 0, 12), (-3, 5, 13), (3, 6, 8))):
        c = b.child('chimney', (x, -3, z), (4, 0, x * 3)).anim('pulse', 'x', .03, .12, i)
        c.box(-2, -h, -2, 4, h, 4, m.hard).box(-1, -h - .4, -1, 2, 1, 2, core(FIRE)).box(-2.5, -h + 2, -2.5, 5, 2, 5, m.raw)
    m.spine(b, [(0, -4, -6), (0, -5, 7)], 5, 7, 2.6)
    return m


@taken('strider', 4)
def strider4():
    m = Sculpt('strider', 4, [((0, 2, 0), 18)])
    m.hide(*BRISTLES, 'body').lift(('left_leg', 'right_leg'), 26, 4, 1.3)
    m.legs('crab', 'left_leg', 'right_leg', w=1.2, spikes=8)
    m.pose('body', (0, -26, 0))
    b = m.on('body')
    # the shell is the lid of a kiln
    m.mass(b, (0, 6, 0), 22, 9, 22)
    b.child('bed', (0, 1.6, 0)).anim('pulse', 'x', .02, .14).mid(18, 3, 18, sac(FIRE, NECRO, 6)).mid(12, 6, 12, core(FIRE))
    lid = b.child('lid', (0, 0, 10), (-20, 0, 0)).anim('attack', 'x', 22).anim('sway', 'x', 3, .08).anim('aggro', 'x', -8)
    lid.box(-12, -10, -22, 24, 10, 24, m.pelt('body', .45)).box(-10, -13, -19, 20, 3, 18, m.pelt('body', .55)).box(-10, -.4, -20, 20, 1, 20, maw)
    for i in range(9):
        t = (i - 4) / 4
        spike(lid, (t * 11, -.4, -21.4 + abs(t) * 1.4), (0, 1, -.15), 8 - 2 * (i % 2), 2.4, 10)
        spike(b, (t * 10, 2.4, -10.4 + abs(t)), (0, -1, -.2), 7 - 2 * ((i + 1) % 2), 2.2, -10)
    for i, (x, y, r) in enumerate(((-7, -5, 6), (7, -5, 6), (0, -6, 5), (-3.6, -9, 3), (3.6, -9, 3))):
        m.eyes(lid, ((x, y, -22), (x * .02, -.05, -1), r))
    for x in SIDES:
        for z, f in ((-7, -20), (1, 2), (8, 22)):
            m.stilt(b, (x * 10, 6, z), 16, 12, (x * 30, 50, f), 4, x + z)
        for i in range(3):
            m.eyes(lid, ((x * 12, -5, -17 + 6 * i), (x, 0, -.2), 4))
        spike(lid, (x * 11, -9, -20), (x * .8, -1, -.5), 13, 4, -14)
    for i, (x, z, h) in enumerate(((-7, -12, 11), (7, -10, 14), (-6, -3, 16), (6, -2, 12), (0, -7, 19))):
        c = lid.child('chimney', (x, -11, z), (-20, 0, x * 2)).anim('pulse', 'x', .03, .12, i)
        c.box(-2.5, -h, -2.5, 5, h, 5, m.hard).box(-1.5, -h - .4, -1.5, 3, 1, 3, core(FIRE)).box(-3.5, -h + 2, -3.5, 7, 3, 7, m.raw).box(-3, -5, -3, 6, 2, 6, m.raw)
    for i in range(5):
        a = i * 1.257
        tentacle(b, (np.sin(a) * 6, 10, np.cos(a) * 6), (np.sin(a) * .3, 1, np.cos(a) * .3), 6, 4, 2.8, 1, (6, 4), 9, i, m.dark, 'bone')
    return m


# ================================================================ hoglin: a battering ram that grows
@taken('hoglin', 1)
def hoglin1():
    m = Sculpt('hoglin', 1, [((7, 4, -6), 6), ((-8, 8, 4), 7), ((0, 0, 4), 6), ((5, 5, -16), 4)])
    b, h = m.on('body'), m.on('head')
    # the mane has turned to bone, and the tusks keep growing
    m.spine(b, [(0, .6, -14), (0, .2, -4), (0, .4, 6)], 9, 7, 1.9)
    for x in SIDES:
        limb(h, 'tusk', [(x * 6, 13, -24), (x * 10, 10, -28), (x * 11, 3, -29)], [2.6, 1.8], bones(.12))
        m.sacs(h, [((x * 7, 5, -13), 1.6), ((x * 7.2, 8, -14.6), 1.3)])
    m.eyes(h, ((5.6, 5, -17), (.8, -.6, -.3), 4), ((-3, 6.6, -19), (-.3, -1, -.5), 3))
    m.bulge(b, m.zone('body'), (.95, .3, .2), 4)
    m.sacs(b, [((-8.2, 5, -3), 2.4), ((-8.4, 8.6, -1), 2), ((-8.2, 6, 1.4), 1.6)])
    return m


@taken('hoglin', 2)
def hoglin2():
    m = Sculpt('hoglin', 2, [((7, 4, -6), 9), ((-8, 8, 4), 10), ((0, 0, 4), 9), ((5, 5, -16), 6)])
    m.pose('head', (0, -1, -1), (-6, 0, 0))
    b, h = m.on('body'), m.on('head')
    m.spine(b, [(0, .6, -14), (0, -.6, -4), (0, .4, 9)], 10, 11, 2.6, 7, sides=5)
    for x in SIDES:
        limb(h, 'tusk', [(x * 6, 13, -23), (x * 12, 11, -28), (x * 14, 3, -31), (x * 11, -4, -31)], [3.4, 2.8, 1.8], bones(.12))
        limb(h, 'tusk', [(x * 6.4, 10, -18), (x * 11, 6, -20), (x * 12, 0, -21)], [2.6, 1.7], bones(.12))
        plate(h, (x * 3.4, 3.4, -16.4), (38, 0, x * 8), 6, 2, 8, .3, glow_mat=m.lum)
        m.eyes(h, ((x * 6.4, 5.4, -17), (x, -.5, -.4), 4))
        m.jaw(h, (x * 3, 16, -14), 4, 10, m.pelt('head', .4), 20, turn=x * -12)
    m.ribs(b, m.zone('body'), 5, .15, .95, -.4, .8, 2.6, 1.6, .5, 3)
    m.brawn(*FRONT, grow=2, y1=.5)
    m.hooves(*LEGS4)
    return m


@taken('hoglin', 3)
def hoglin3():
    m = Sculpt('hoglin', 3, [((0, 7, 0), 16)])
    m.hide('head/left_ear', 'head/right_ear', 'body/mane').lift(FRONT, 5, 2, 1.25).lift(HIND, 1, 1, 1.2)
    m.pose('body', (0, -3, 0), (-9, 0, 0)).pose('head', (0, -6, -1), (6, 0, 0))
    b, h = m.on('body'), m.on('head')
    # a shield of skull bone, two storeys of tusks
    for i, (y, z, w) in enumerate(((1, -11, 14), (4.6, -16, 12), (9, -21, 10))):
        plate(h, (0, y, z), (40, 0, 0), w, 3, 7, .25, glow_mat=m.lum)
        spike(h, (0, y - 1.6, z - 1), (0, -1, -.5), 8 - i * 2, 2.6)
    for x in SIDES:
        limb(h, 'tusk', [(x * 6, 13, -23), (x * 15, 13, -28), (x * 17, 3, -34), (x * 12, -5, -37)], [4.6, 3.8, 2.4], bones(.1))
        limb(h, 'tusk', [(x * 6, 8, -17), (x * 14, 5, -19), (x * 17, -4, -22), (x * 14, -10, -25)], [3.6, 3, 1.9], bones(.1))
        limb(h, 'tusk', [(x * 6, 3, -12), (x * 11, -2, -12), (x * 12, -8, -14)], [3, 1.9], bones(.1))
        m.eyes(h, ((x * 7, 7, -20), (x, -.2, -.5), 4), ((x * 7, 10.6, -17), (x, .1, -.3), 3))
        m.jaw(h, (x * 3.4, 16.4, -13), 5, 13, m.pelt('head', .45), 26, turn=x * -14, teeth_h=3)
    m.spine(b, [(0, .4, -13), (0, -1.6, -3), (0, .4, 11)], 11, 14, 3.4, 10, sides=6)
    m.ribs(b, m.zone('body'), 6, .1, 1.05, -.6, .85, 3.6, 2, .35, 3)
    b.child('gut', (0, 14, 1)).anim('pulse', 'x', .05, .12).mid(11, 6, 18, sac(VENOM, NECRO, 6))
    m.brawn(*FRONT, grow=2.4, y1=.5)
    m.feet(*LEGS4, length=5, w=1.8)
    return m


@taken('hoglin', 4)
def hoglin4():
    v = VIOLET
    m = Sculpt('hoglin', 4, [((0, 7, 0), 22)])
    m.hide('head', 'body').lift(FRONT, 10, 5, 1.7).lift(HIND, 5, 3, 1.6)
    m.legs('hock', *HIND, spikes=8)
    m.pose('body', (0, -9, 0)).pose('head', (0, -11, -3))
    b, h = m.on('body'), m.on('head')
    m.mass(b, (0, 4, -6), 28, 22, 20)
    m.mass(b, (0, -6, -5), 19, 8, 16, phase=1)
    m.mass(b, (0, 8, 9), 20, 16, 17, phase=2)
    # the ram: one plate of bone from brow to snout
    m.mass(h, (0, 8, -15), 17, 17, 12)
    for i, (y, z, w, d) in enumerate(((-2, -14, 20, 9), (5, -20, 18, 9), (12, -25, 14, 8))):
        plate(h, (0, y, z), (44, 0, 0), w, 5, d, .2, glow_mat=v)
        for x in (-1, 0, 1):
            spike(h, (x * w * .36, y - 2.6, z - 2), (x * .4, -1, -.6), 11 - i * 2, 3.4)
    for x in SIDES:
        for k, (y, z, o, u, f, w) in enumerate(((15, -21, 16, 22, 18, 6.6), (9, -17, 18, 24, 9, 5.4), (2, -12, 15, 20, 2, 4.4))):
            limb(h, 'tusk', [(x * 7, y, z), (x * (7 + o), y + 1, z - f * .35), (x * (7 + o * 1.12), y - u * .55, z - f * .85), (x * (7 + o * .5), y - u, z - f * 1.2)], [w, w * .85, w * .55], bones(.08))
        m.eyes(h, ((x * 8.6, 7, -20), (x, -.2, -.5), 5), ((x * 8.6, 12.6, -18), (x, .1, -.3), 4))
        m.jaw(h, (x * 4, 16, -14), 6, 17, m.pelt('head', .5), 30, turn=x * -15, teeth_h=4)
        plate(b, (x * 13, -5, -7), (0, 0, x * 34), 13, 5, 16, .25, glow_mat=v)
        for i in range(3):
            spike(b, (x * 15, -7, -13 + 6 * i), (x, -1, -.2), 13 - i * 2, 4)
    m.gape(h, (0, 18, -22), 9, 5, n=5, fang=4, core_mat=v)
    m.spine(b, [(0, -9, -12), (0, -10, -3), (0, -1, 8), (0, 2, 17)], 10, 17, 4.4, 14, sides=7)
    m.ribs(b, Zone_((-11, 0, -2), (11, 16, 17)), 6, .15, 1.05, -.8, .9, 5, 2.6, .3, 3)
    m.sacs(b, [((0, 16, -4), 4.4), ((4, 16, 5), 4), ((-4, 16, 6), 4), ((0, 15.6, 13), 3.6)], v)
    m.tail(b, [(0, 6, 17), (0, 4, 25), (0, -4, 31)], 5, 3, 'club')
    m.brawn(*FRONT, grow=2, y1=.55)
    m.feet(*FRONT, length=6, w=2)
    m.greaves(*FRONT, spikes=8)
    return m


# ================================================================ zoglin: turned inside out
@taken('zoglin', 1)
def zoglin1():
    m = Sculpt('zoglin', 1, [((8, 7, 0), 9), ((-8, 8, 8), 6), ((0, 0, 4), 6), ((-5, 4, -14), 6)])
    b, h = m.on('body'), m.on('head')
    # one side has fallen open
    b.child('hole', (8.2, 6, 1)).mid(1, 9, 15, maw)
    for i in range(5):
        limb(b, 'rib', [(7, .8, -6 + 3.6 * i), (10, 6, -6 + 3.6 * i), (7.6, 12.4, -6 + 3.6 * i)], [1.8, 1.6], bones(.08))
    for i, (y, z, r) in enumerate(((5, -3, 3), (8, 2, 3.4), (4.6, 5, 2.6))):
        b.child('organ', (8, y, z)).anim('pulse', 'x', .09, .18, i).mid(3, int(r * 1.6), int(r * 1.8), sac((m.lum, VENOM, FLESH)[i]))
    # half the skull is off: the brain has outgrown it
    q = h.child('brain', (-3, 3, -15), (38, 0, 0)).anim('pulse', 'x', .05, .16)
    q.mid(7, 4, 9, sac(FLESH, NECRO, 3)).mid(5, 6, 7, sac(FLESH, NECRO, 3))
    m.eyes(h, ((4, 5.6, -18), (.5, -.9, -.5), 4))
    tentacle(h, (-4, 1, -13), (-.4, -1, .2), 4, 3, 1.8, .8, (6, 5), 12)
    m.spine(b, [(0, .4, -10), (0, .4, 8)], 7, 5, 2)
    return m


@taken('zoglin', 2)
def zoglin2():
    m = Sculpt('zoglin', 2, [((8, 7, 0), 12), ((-8, 7, 0), 12), ((0, 0, 4), 9), ((0, 4, -14), 8)])
    m.hide('body/mane')
    b, h = m.on('body'), m.on('head')
    for x in SIDES:
        b.child('hole', (x * 8.2, 6, 1)).mid(1, 10, 19, maw)
        for i in range(6):
            limb(b, 'rib', [(x * 7, .6, -8 + 3.6 * i), (x * 12, 5, -8 + 3.6 * i), (x * 11, 12, -8 + 3.6 * i)], [2, 1.6], bones(.08), hinge=[('sway', 'z', x * 4, .09, i)])
        for i, (y, z, r) in enumerate(((5, -5, 3.4), (8, 1, 4), (4.6, 6, 3))):
            b.child('organ', (x * 8.6, y, z)).anim('pulse', 'x', .09, .18, i + x).mid(4, int(r * 1.6), int(r * 1.8), sac((m.lum, VENOM, FLESH)[i]))
        m.jaw(h, (x * 3, 16, -14), 5, 11, m.pelt('head', .5), 28, turn=x * -16)
        m.eyes(h, ((x * 7, 8, -19), (x, -.3, -.5), 4))
        # shoulder blade
        plate(b, (x * 6, .6, -9), (0, 0, x * 24), 6, 2, 8, .3)
    q = h.child('brain', (0, 2.4, -15), (38, 0, 0)).anim('pulse', 'x', .05, .16)
    q.mid(12, 5, 11, sac(FLESH, NECRO, 3)).mid(9, 8, 8, sac(FLESH, NECRO, 3))
    for i, x in enumerate((-3, 0, 3)):
        t = tentacle(h, (x, -.6, -15), (x * .16, -1, -.1), 4, 3, 1.9, 1.2, (6, 4), 12, i, m.dark)
        eye(t[-1], (0, 2.8, 0), (0, 1, -.8), 3)
    m.spine(b, [(0, .4, -12), (0, 0, 0), (0, .4, 11)], 9, 7, 2.6, 6)
    m.hooves(*LEGS4)
    return m


@taken('zoglin', 3)
def zoglin3():
    m = Sculpt('zoglin', 3, [((0, 7, 0), 18)])
    m.hide('body/mane', 'head').lift(LEGS4, 3, 1.4, 1.2)
    m.pose('body', (0, -3, 0)).pose('head', (0, -4, 0))
    b, h = m.on('body'), m.on('head')
    # the head has split down the middle, and each half still chews
    m.mass(h, (0, 7, -12), 11, 13, 7)
    for x in SIDES:
        q = h.child('half', (x * 4, 7, -13), (24, x * -34, 0)).anim('attack', 'y', x * 28).anim('sway', 'y', x * 5, .12).anim('aggro', 'y', x * -9)
        q.box(-3, -7, -17, 6, 14, 17, m.pelt('head', .3)).box(-3 - x * .6, -6, -16.4, 6, 12, 16, maw)
        for i in range(5):
            spike(q, (-x * 2.4, -5.4 + 2.7 * i, -16.6), (-x * .7, 0, -1), 5, 1.7)
            spike(q, (-x * 3, 6.6, -3 - 3 * i), (-x, .3, 0), 4, 1.5)
        limb(q, 'tusk', [(x * 2, 4, -14), (x * 7, 4, -17), (x * 9, -4, -20), (x * 6, -10, -21)], [3.6, 3, 1.8], bones(.1))
        m.eyes(q, ((x * 3, -2, -9), (x, -.2, -.4), 5))
        for i in range(6):
            limb(b, 'rib', [(x * 6, 1, -9 + 3.8 * i), (x * 14, 0, -9 + 3.8 * i), (x * 19, -7, -9 + 3.8 * i), (x * 18, -14, -8 + 3.8 * i)], [2.6, 2.3, 1.6], bones(.08), hinge=[('sway', 'z', x * 4, .08, i * .5), ('attack', 'z', x * -20)])
    c = h.child('brain', (0, 0, -14)).anim('pulse', 'x', .05, .16)
    c.mid(11, 9, 12, sac(FLESH, NECRO, 3)).mid(8, 12, 9, sac(FLESH, NECRO, 3)).mid(13, 6, 9, sac(FLESH, NECRO, 3))
    for i in range(5):
        a = i * 1.257
        t = tentacle(h, (np.sin(a) * 3.6, -5, -14 + np.cos(a) * 3.6), (np.sin(a) * .5, -1, np.cos(a) * .5), 4, 3.4, 2, 1.2, (5, 5), 12, i, m.dark)
        eye(t[-1], (0, 3.2, 0), (0, 1, -.8), 3 + i % 2)
    b.child('hole', (0, .2, 1)).mid(12, 2, 21, maw)
    for i, (x, z, r, q) in enumerate(((0, -6, 6, m.lum), (3.4, 0, 5, VENOM), (-3.4, 1, 5.4, FLESH), (0, 6, 6.6, m.lum), (3.4, 9, 4, FLESH), (-3, 10, 4, VENOM))):
        b.child('organ', (x, -1, z)).anim('pulse', 'x', .09, .18, i).mid(int(r), int(r), int(r * 1.2), sac(q))
    m.feet(*LEGS4, length=5, w=1.8)
    m.greaves(*LEGS4, spikes=6)
    return m


@taken('zoglin', 4)
def zoglin4():
    v = VIOLET
    m = Sculpt('zoglin', 4, [((0, 7, 0), 22)])
    m.hide('body/mane', 'head', 'body').lift(LEGS4, 8, 4, 1.6)
    m.legs('bone', *LEGS4, spikes=8, w=1.3)
    m.pose('body', (0, -9, 0)).pose('head', (0, -10, -3))
    b, h = m.on('body'), m.on('head')
    m.mass(b, (0, 8, 0), 22, 14, 30)
    # the ribs stand up around the organs like a crown
    for x in SIDES:
        for i in range(8):
            z = -13 + 4 * i
            s = 1 + .25 * np.sin(i / 7 * PI)
            limb(b, 'rib', [(x * 9, 6, z), (x * 19 * s, 2, z), (x * 22 * s, -12 * s, z), (x * 13 * s, -24 * s, z)], [3.6, 3.2, 2.2], bones(.06), hinge=[('sway', 'z', x * 3, .08, i * .5), ('attack', 'z', x * 16)])
        q = h.child('half', (x * 6, 5, -14), (18, x * -30, 0)).anim('attack', 'y', x * 30).anim('sway', 'y', x * 5, .12).anim('aggro', 'y', x * -9)
        q.box(-4, -10, -24, 8, 20, 24, m.pelt('head', .4)).box(-4 - x * .7, -9, -23, 8, 18, 22, maw)
        for i in range(6):
            spike(q, (-x * 3.4, -8 + 3.2 * i, -23.4), (-x * .7, 0, -1), 8, 2.4)
            spike(q, (-x * 4, 9, -3 - 3.8 * i), (-x, .3, 0), 6, 2)
        limb(q, 'tusk', [(x * 3, 6, -19), (x * 12, 6, -24), (x * 15, -7, -29), (x * 9, -17, -30)], [5.6, 4.6, 2.8], bones(.08))
        limb(q, 'tusk', [(x * 3, 0, -12), (x * 11, -3, -14), (x * 13, -14, -17)], [4.4, 2.8], bones(.08))
        m.eyes(q, ((x * 4, -4, -14), (x, -.2, -.4), 6), ((x * 4, 3, -8), (x, 0, -.2), 4))
    b.child('hole', (0, .8, 0)).mid(17, 2, 27, maw)
    for i, (x, y, z, r, q) in enumerate(((0, -4, -7, 11, v), (6, -2, -1, 8, VENOM), (-6, -3, 1, 8.6, FLESH), (0, -6, 6, 11, v), (6, -2, 11, 7, FLESH), (-5, -2, 12, 7, VENOM))):
        o = b.child('organ', (x, y, z)).anim('pulse', 'x', .08, .18, i)
        r = int(r)
        o.mid(r, r - 2, r - 1, sac(q)).mid(r - 3, r + 1, r - 3, sac(q))
    c = h.child('brain', (0, -8, -15)).anim('pulse', 'x', .04, .16)
    c.mid(17, 12, 17, sac(FLESH, NECRO, 4)).mid(13, 17, 13, sac(FLESH, NECRO, 4)).mid(20, 8, 13, sac(FLESH, NECRO, 4))
    for i in range(7):
        a = i * .898
        t = tentacle(h, (np.sin(a) * 6, -15, -15 + np.cos(a) * 6), (np.sin(a) * .6, -1, np.cos(a) * .6), 5, 4.4, 2.8, 1.6, (4, 4), 10, i, m.dark)
        eye(t[-1], (0, 4.2, 0), (0, 1, -.8), 4 + i % 3)
    m.spine(b, [(0, 14, -12), (0, 15, 0), (0, 14, 12)], 7, 8, 3, up=(0, 1, 0))
    m.tail(b, [(0, 8, 15), (0, 6, 24), (0, -4, 31), (0, -14, 30)], 6, 3, 'maw')
    return m


# ================================================================ ravager: the siege tower
@taken('ravager', 1)
def ravager1():
    m = Sculpt('ravager', 1, [((7, -4, 4), 8), ((-7, 0, 14), 8), ((0, -12, 6), 7), ((-6, -4, -22), 6)])
    b, h = m.on('body'), m.on('neck/head')
    for x in SIDES:
        limb(h, 'horn', [(x * 9, -8, -29), (x * 13, -10, -35), (x * 12, -17, -39)], [3, 2], bones(.12))
        plate(b, (x * 5, -12, -3), (0, 0, x * 18), 8, 3, 9, .3, glow_mat=m.lum)
    m.eyes(h, ((6, -4, -29.5), (.3, -.1, -1), 5), ((-8, -6, -20), (-1, -.2, -.2), 4))
    # eggs on its back, where the saddle was
    for p, r in (((0, -13, 8), 4), ((3.6, -12.6, 12), 3.2), ((-3.4, -12.6, 12.6), 3.4), ((0, -12.6, 16), 2.8)):
        egg(b, p, r, p[2], hatch=(0, -1, -.3) if r == 4 else None)
    m.sacs(h, [((-8.4, 2, -16), 2.4), ((-8.6, -1.4, -14), 2)])
    m.bulge(b, m.zone('body'), (.95, .5, .2), 5)
    m.brawn(*FRONT, grow=1.6, y0=.05, y1=.4)
    return m


@taken('ravager', 2)
def ravager2():
    m = Sculpt('ravager', 2, [((7, -4, 4), 12), ((-7, 0, 14), 12), ((0, -12, 6), 10), ((-6, -4, -22), 9)])
    b, h = m.on('body'), m.on('neck/head')
    # a plough of horns
    for x in SIDES:
        limb(h, 'horn', [(x * 9, -8, -28), (x * 17, -8, -35), (x * 19, -1, -43), (x * 14, 5, -46)], [5, 4, 2.4], bones(.1))
        limb(h, 'horn', [(x * 8, -10, -18), (x * 14, -17, -20), (x * 14, -25, -26)], [4, 2.4], bones(.1))
        m.eyes(h, ((x * 5.6, -4.6, -29.5), (x * .2, -.1, -1), 5), ((x * 8, -4, -20), (x, -.2, -.2), 4))
        m.jaw(h, (x * 4, 9, -17), 6, 14, m.pelt('neck/head', .4), 22, turn=x * -10, teeth_h=3)
        plate(b, (x * 6, -12, -3), (0, 0, x * 22), 10, 4, 11, .3, glow_mat=m.lum)
        spike(b, (x * 8, -13.6, -4), (x, -1, -.2), 10, 3.4)
    fang_row(h, (0, 7, -29.4), (0, 0, 0), 14, 5, 3)
    m.gape(b, (0, -12, 9), 13, 6, to=(0, -1, .01), roll=90, n=5, fang=5, core_mat=m.lum)
    m.ribs(b, m.zone('body'), 6, .15, 1, -.2, .9, 3.6, 2.2, .5, 3)
    m.brawn(*FRONT, grow=2.4, y0=.02, y1=.45)
    m.feet(*LEGS4, length=6, w=2.2)
    return m


@taken('ravager', 3)
def ravager3():
    m = Sculpt('ravager', 3, [((0, 0, 0), 26)])
    m.hide('neck/head').lift(FRONT, 6, 3, 1.15).lift(HIND, 2, 2, 1.1)
    m.pose('body', (0, -4, 0), (-6, 0, 0), (1.15, 1, 1)).pose('neck', (0, -6, -2))
    b, h = m.on('body'), m.on('neck/head')
    s = m.skull(h, (0, 4, -12), 16, 15, 12, 9, turn=(6, 0, 0), eyes=5, teeth_h=5)
    for x in SIDES:
        m.jaw(h, (x * 4, 5, -13), 7, 21, m.pelt('neck/head', .4), 26, turn=x * -12, teeth_h=4)
        limb(s, 'horn', [(x * 7, -11, -8), (x * 17, -12, -15), (x * 22, -3, -25), (x * 15, 5, -31)], [7, 5.6, 3.4], bones(.08))
        limb(s, 'horn', [(x * 6, -14, -2), (x * 14, -22, -4), (x * 15, -32, -11)], [5.4, 3.4], bones(.08))
        m.eyes(s, ((x * 8, -5, -8), (x, 0, -.4), 4))
        plate(b, (x * 8, -12, -3), (0, 0, x * 26), 13, 5, 14, .25, glow_mat=m.lum)
        for i in range(2):
            spike(b, (x * 10, -14, -7 + 8 * i), (x, -1, -.1), 14, 4.4)
    # the back is a mouth, and the horde sits around it
    m.gape(b, (0, -13, 9), 22, 9, to=(0, -1, .01), roll=90, n=7, fang=9, core_mat=m.lum, tongue=6, lip=4)
    for p, d in (((8, -8, 10), (1, -.4, 0)), ((-8, -6, 15), (-1, -.3, .2)), ((8, -2, 16), (1, 0, .2))):
        hatchling(b, p, d, 1.5, p[2])
    m.ribs(b, m.zone('body'), 7, .1, 1.05, -.3, .95, 5, 2.8, .35, 3)
    b.child('gut', (0, 8, 6)).anim('pulse', 'x', .04, .12).mid(12, 8, 20, sac(VENOM, NECRO, 7))
    m.brawn(*FRONT, grow=2.4, y0=.02, y1=.45)
    m.feet(*LEGS4, length=7, w=2.6)
    m.greaves(*HIND, spikes=8)
    return m


@taken('ravager', 4)
def ravager4():
    v = VIOLET
    m = Sculpt('ravager', 4, [((0, 0, 0), 34)])
    m.hide('neck/head', 'neck', 'body').lift(FRONT, 8, 8, 1.45).lift(HIND, 6, 6, 1.4)
    m.legs('pillar', *LEGS4, spikes=12)
    m.pose('body', (0, -8, 0)).pose('neck', (0, -10, -4))
    b, h = m.on('body'), m.on('neck/head')
    m.mass(b, (0, -2, -1), 34, 26, 24)
    m.mass(b, (0, 0, 16), 28, 22, 18, phase=2)
    # the tower: mouths on every floor and an eye at the top
    m.mass(b, (0, -20, 5), 22, 14, 22, phase=1)
    m.mass(b, (0, -33, 5), 17, 14, 17, phase=2)
    for i in range(4):
        a = i * PI / 2
        d = V(np.sin(a), 0, -np.cos(a))
        m.gape(b, V(0, -20, 5) + d * 11, 15, 7, to=tuple(d), n=6, fang=5, core_mat=v)
        m.eyes(b, (V(0, -33, 5) + d * 8.4, tuple(d), 7))
        for x in SIDES:
            c = V(-d[2], 0, d[0]) * x
            limb(b, 'tower_rib', [V(0, -14, 5) + (d + c) * 10.4, V(0, -24, 5) + (d + c) * 12, V(0, -36, 5) + (d + c) * 9, V(0, -46, 5) + (d + c) * 6.4], [3.6, 3.2, 2.2], bones(.1))
    m.flower(b, (0, -39, 5), (0, -1, -.1), 6, 13, 6, None, 6, 30, 22, core_mat=v, tongue=3)
    # and the ram in front of it
    s = m.skull(h, (0, 6, -14), 21, 19, 15, 12, turn=(6, 0, 0), eyes=6, teeth_h=6)
    for x in SIDES:
        m.jaw(h, (x * 5, 7, -15), 9, 29, m.pelt('neck/head', .45), 28, turn=x * -12, teeth_h=5)
        limb(s, 'horn', [(x * 9, -13, -10), (x * 25, -14, -20), (x * 32, -1, -34), (x * 22, 11, -43)], [10, 8, 5], bones(.06))
        limb(s, 'horn', [(x * 8, -17, -4), (x * 20, -28, -6), (x * 22, -42, -16)], [7.6, 4.8], bones(.06))
        limb(s, 'horn', [(x * 9, -5, -12), (x * 20, -3, -20), (x * 22, 7, -30)], [6, 3.8], bones(.06))
        m.eyes(s, ((x * 10.6, -7, -10), (x, 0, -.4), 5), ((x * 10.6, -13, -8), (x, -.2, -.4), 4))
        plate(b, (x * 17, -12, -4), (0, 0, x * 30), 18, 6, 22, .22, glow_mat=v)
        for i in range(3):
            spike(b, (x * 19, -15, -12 + 8 * i), (x, -1, -.1), 18 - i * 2, 5.4)
        m.scythe(b, (x * 14, -4, -10), 14, 12, 22, 26, 6)
    m.neck(h, [(0, -2, 2), (0, -1, -6), (0, 0, -14)], 17, 15)
    m.ribs(b, Zone_((-15, -10, 6), (15, 11, 25)), 5, .15, 1.05, -.8, .9, 6, 3.4, .3, 3)
    m.sacs(b, [((0, 12, -4), 6), ((6, 11.4, 7), 5), ((-6, 11.4, 8), 5), ((0, 11, 17), 5)], v)
    m.tail(b, [(0, -2, 24), (0, -5, 36), (0, -16, 44)], 7, 4, 'club')
    return m


# ================================================================ polar bear: it stood up
ICE = Mat('#1b3a57 #2f6288 #5796bb #8cc5dc #c4e8f0 #f4fdff', base=.5, noise=.2)


def icicle(b, p, d, length, w):
    """A splinter of ice with a bone core."""
    q = b.child('ice', p, aim(d))
    w = max(1, int(round(w)))
    n = 3
    for i in range(n):
        k = max(1, w - i)
        q.box(-k / 2, i * length / n - .3, -k / 2, k, int(round(length / n)) + 1, k, lambda f: (f.fill(ICE), f.fill(core_mat_ice, f.noise(f.P, 3, 9) > .42))[0], -.05 * i)
    return q


core_mat_ice = Mat('#bdf6ff #dcfbff #ffffff', base=.6)


@taken('polar_bear', 1)
def polar_bear1():
    m = Sculpt('polar_bear', 1, [((7, 9, -2), 6), ((-7, 11, 6), 7), ((0, 5, 2), 6), ((-3, 8, -20), 3)])
    b, h = m.on('body'), m.on('head')
    # the frost grows inwards
    for i, (x, z, l) in enumerate(((0, -8, 6), (2.4, -4, 8), (-2.6, -1, 7), (1, 3, 9), (-1.6, 7, 6))):
        icicle(b, (x, 5.6, z), (x * .12, -1, .35), l, 2.6)
    m.eyes(h, ((3.4, 7.4, -19), (.8, -.6, -.6), 3), ((-4.4, 8.6, -16), (-1, -.2, -.2), 3))
    m.jaw(h, (0, 13.4, -14), 5, 8, m.pelt('head', .3), 16)
    for x in SIDES:
        icicle(h, (x * 2, 13, -21.6), (x * .1, 1, -.2), 4, 1.6)
    m.sacs(b, [((-7.2, 9, -3), 2), ((-7.4, 12, -1), 1.7)], TEAL)
    m.bulge(b, m.zone('body'), (.95, .4, .1), 3.6)
    return m


@taken('polar_bear', 2)
def polar_bear2():
    m = Sculpt('polar_bear', 2, [((7, 9, -2), 9), ((-7, 11, 6), 10), ((0, 5, 2), 10), ((-3, 8, -20), 5)])
    m.lift(FRONT, 3, 1, 1.25)
    m.pose('body', (0, -1.6, 0), (-7, 0, 0)).pose('head', (0, -3.4, -.6))
    b, h = m.on('body'), m.on('head')
    for i, (x, z, l) in enumerate(((-2, -9, 10), (3, -7, 12), (-3.6, -3, 13), (2, 0, 15), (-2, 4, 12), (3, 7, 9), (-1, 10, 7))):
        icicle(b, (x, 5.6, z), (x * .14, -1, .3), l, 3.6)
    for x in SIDES:
        m.jaw(h, (x * 2, 13, -14), 3, 10, m.pelt('head', .4), 26, turn=x * -14)
        m.eyes(h, ((x * 4, 8, -18), (x, -.4, -.7), 3))
        # a second pair of arms
        m.arm(b, (x * 7, 9, -8), (x * 14, 10, -10), (x * 12, 15, -17), 3, 3, 5, None, -34, x)
    for i in range(3):
        icicle(h, (-2.4 + 2.4 * i, 12.6, -21.6), (0, 1, -.2), 5, 1.6)
    m.ribs(b, m.zone('body'), 5, .2, 1, -.4, .8, 2.8, 1.6, .5, 3)
    m.brawn(*FRONT, grow=2, y1=.6)
    m.feet(*LEGS4, length=5, w=1.6)
    return m


@taken('polar_bear', 3)
def polar_bear3():
    m = Sculpt('polar_bear', 3, [((0, 10, 0), 16)])
    m.hide('head', 'body', *FRONT).lift(HIND, 4, 2, 1.5)
    r = m.on('')
    # upright, four arms, and winter in its back
    m.mass(r, (0, 6, 3), 17, 15, 13)
    m.mass(r, (0, -5, 1), 21, 14, 14, phase=1)
    r.child('fur', (0, -2, 8.4)).mid(18, 22, 2, m.pelt('body', .3))
    m.gape(r, (0, 1, -6.2), 14, 6, roll=90, n=6, fang=5, core_mat=m.lum)
    h = m.on('head')
    m.pose('head', (0, -20, 11))
    m.neck(h, [(0, 9, -9), (0, 7, -14), (0, 7, -17)], 10, 8)
    s = m.skull(h, (0, 9, -14), 10, 9, 8, 8, turn=(8, 0, 0), eyes=3, teeth_h=3)
    for x in SIDES:
        m.jaw(h, (x * 2.4, 9.6, -15), 4, 14, m.pelt('head', .45), 30, turn=x * -14, teeth_h=3)
        icicle(s, (x * 4, -8, -2), (x * .6, -1, .3), 9, 3)
        m.arm(r, (x * 10, -8, 0), (x * 20, -2, -2), (x * 19, 11, -9), 6, 4, 8, m.pelt('left_front_leg', .4), -40, x)
        m.arm(r, (x * 9, 1, -3), (x * 16, 7, -7), (x * 10, 9, -15), 3.6, 3, 6, None, -34, x + 2)
        plate(r, (x * 11, -12, 1), (0, 0, x * 26), 10, 4, 11, .3, glow_mat=m.lum)
    for i in range(9):
        x = (-1) ** i * (1.6 + 1.1 * (i % 4))
        icicle(r, (x, -11 + 2.4 * i, 8), (x * .1, -.8, 1), 17 - abs(i - 3) * 1.4, 5)
    m.feet(*HIND, length=5, w=1.8)
    m.greaves(*HIND, at=.2, spikes=6)
    return m


@taken('polar_bear', 4)
def polar_bear4():
    v = VIOLET
    m = Sculpt('polar_bear', 4, [((0, 10, 0), 20)])
    m.hide('head', 'body', *FRONT).lift(HIND, 13, 5, 2.4)
    m.legs('hock', *HIND, w=1.2, spikes=8)
    r = m.on('')
    m.mass(r, (0, -4, 4), 24, 20, 18)
    m.mass(r, (0, -20, 1), 34, 18, 20, phase=1)
    r.child('fur', (0, -14, 11)).mid(28, 34, 3, m.pelt('body', .3))
    h = m.on('head')
    m.pose('head', (0, -39, 10))
    m.neck(h, [(0, 9, -7), (0, 6, -14), (0, 6, -18)], 15, 12)
    s = m.skull(h, (0, 9, -15), 14, 12, 11, 11, turn=(8, 0, 0), eyes=4, teeth_h=4)
    m.eyes(s, ((0, -10, -10), (0, -.4, -1), 4))
    for x in SIDES:
        m.jaw(h, (x * 3.4, 10, -16), 6, 20, m.pelt('head', .5), 32, turn=x * -15, teeth_h=4)
        for k in range(3):
            icicle(s, (x * (3 + 2 * k), -11 + k * 2, -2 - k), (x * (.3 + .4 * k), -1, .3), 17 - 3 * k, 4.4)
        # arms that reach the ground, with glaciers for fists
        m.arm(r, (x * 17, -23, 0), (x * 33, -12, 0), (x * 32, 10, -11), 10, 4, 13, m.pelt('left_front_leg', .4), -44, x)
        icicle(r, (x * 24, -24, 0), (x * .7, -1, .1), 20, 7)
        icicle(r, (x * 18, -28, 3), (x * .4, -1, .2), 24, 7)
        icicle(r, (x * 29, -17, 1), (x, -.6, .2), 14, 6)
        m.arm(r, (x * 13, -8, -5), (x * 23, 1, -11), (x * 13, 4, -23), 5, 3, 9, None, -36, x + 2)
        m.scythe(r, (x * 9, -26, 8), 12, 16, 26, 20, 5)
    m.chest(r, Zone_((-13, -26, -9), (13, 2, 0)), 6, .05, .95, 7, 2.6, sway=5)
    r.child('frozen', (0, -10, -7)).anim('pulse', 'x', .05, .14).mid(9, 13, 6, sac(v, NECRO, 5)).mid(6, 16, 4, core(v))
    for i in range(14):
        x = (-1) ** i * (2.4 + 2.2 * (i % 5))
        icicle(r, (x, -27 + 2.6 * i, 11), (x * .06, -.8, 1), 27 - abs(i - 5) * 1.8, 7)
    m.sacs(r, [((0, 6, -2), 4.6), ((6, 5, -3), 3.6), ((-6, 5, -3), 3.6)], v)
    return m


# ================================================================ panda: always hungry
@taken('panda', 1)
def panda1():
    m = Sculpt('panda', 1, [((9, 9, 0), 6), ((-9, 10, 6), 7), ((0, 3.6, 4), 6), ((5, 8, -22), 4)])
    b, h = m.on('body'), m.on('head')
    # the black patches were never patches
    m.eyes(h, ((4, 9, -21.4), (.1, 0, -1), 5), ((-4, 9, -21.4), (-.1, 0, -1), 5), ((4.6, 5, -21.2), (.2, -.2, -1), 3), ((-4.8, 13, -21.2), (-.2, .2, -1), 3))
    for x in SIDES:
        spike(h, (x * 6, 4, -17), (x * .6, -1, 0), 5, 2)
    fang_row(h, (0, 14.4, -22.6), (0, 0, 0), 7, 2, 1)
    b.child('belly', (0, 16.6, 0)).anim('pulse', 'x', .05, .12).mid(15, 4, 19, m.pelt('body', .4)).mid(11, 6, 14, m.pelt('body', .5))
    m.eyes(b, ((9.6, 8, -8), (1, 0, -.3), 4), ((-9.6, 7, -7), (-1, 0, -.3), 3), ((-9.6, 11, -9), (-1, 0, -.3), 4))
    m.spine(b, [(0, 3.6, -8), (0, 3.6, 9)], 6, 5, 2.2)
    m.sacs(b, [((9.6, 11, 3), 2.4), ((9.8, 8, 6), 2)])
    return m


@taken('panda', 2)
def panda2():
    m = Sculpt('panda', 2, [((9, 9, 0), 10), ((-9, 10, 6), 10), ((0, 3.6, 4), 9), ((5, 8, -22), 6)])
    m.lift(FRONT, 4, 1.4, 1.2)
    m.pose('body', (0, -2, 0), (-12, 0, 0)).pose('head', (0, -5, 0), (4, 0, 0))
    b, h = m.on('body'), m.on('head')
    # it found something bigger to eat with
    m.gape(b, (0, 16.4, -4), 15, 8, to=(0, 1, -.35), n=6, fang=5, core_mat=m.lum)
    for i, (x, y, r) in enumerate(((4, 8, 5), (-4, 8, 5), (5.4, 4.4, 3), (-5.4, 4.4, 3), (0, 5.6, 3), (6, 12, 3), (-6, 12, 3))):
        m.eyes(h, ((x, y, -21.4), (x * .03, (y - 9) * .04, -1), r))
    m.jaw(h, (0, 15.6, -14), 9, 9, m.pelt('head', .4), 24, teeth_h=3, tongue=4)
    for x in SIDES:
        limb(h, 'horn', [(x * 6, 4, -17), (x * 9, 0, -17), (x * 8, -5, -18)], [3, 1.9], bones(.12))
        m.eyes(b, ((x * 9.6, 8, -8), (x, 0, -.3), 4), ((x * 9.6, 11.6, -5), (x, 0, -.2), 3))
    m.ribs(b, m.zone('body'), 5, .15, .9, -.3, .8, 3, 1.9, .55, 3)
    m.spine(b, [(0, 3.6, -10), (0, 3, 0), (0, 3.6, 11)], 7, 8, 3, 8)
    m.brawn(*FRONT, grow=2)
    m.feet(*LEGS4, length=5, w=1.8)
    return m


@taken('panda', 3)
def panda3():
    m = Sculpt('panda', 3, [((0, 10, 0), 18)])
    m.hide('body', *FRONT).lift(HIND, 1, 3, 1.5, -5)
    r = m.on('')
    # it sits, as pandas do, and opens
    m.mass(r, (0, 8, 2), 26, 24, 20)
    r.child('fur', (0, 7, 12)).mid(24, 25, 3, m.pelt('body', .3))
    m.gape(r, (0, 9, -8.4), 20, 11, n=8, fang=7, core_mat=m.lum, tongue=6, lip=4)
    h = m.on('head')
    m.pose('head', (0, -17, 13), (8, 0, 0))
    for i, (x, y, k) in enumerate(((4, 8, 5), (-4, 8, 5), (5.4, 4.4, 3), (-5.4, 4.4, 3), (0, 5.4, 4), (7, 12, 3), (-7, 12, 3), (0, 9.6, 3))):
        m.eyes(h, ((x, y, -21.6), (x * .03, (y - 9) * .04, -1), k))
    m.jaw(h, (0, 15.6, -13), 11, 11, m.pelt('head', .45), 30, teeth_h=3, tongue=5)
    for x in SIDES:
        limb(h, 'horn', [(x * 6, 4, -16), (x * 12, 0, -16), (x * 13, -7, -18), (x * 9, -12, -20)], [4, 3.4, 2], bones(.12))
        m.arm(r, (x * 12, 0, 0), (x * 22, 7, -3), (x * 17, 14, -15), 7, 4, 7, m.pelt('left_front_leg', .35), -40, x)
        m.eyes(r, ((x * 13.2, 6, -5), (x, 0, -.4), 5), ((x * 13.2, 12, -2), (x, .1, -.2), 4), ((x * 13, 1, -1), (x, -.2, -.1), 4))
    m.ribs(r, Zone_((-13, -2, 2), (13, 20, 13)), 3, .1, 1, -.7, .7, 3.4, 2.2, .5, 3)
    m.spine(r, [(0, -5, 8), (0, 4, 13), (0, 15, 13)], 7, 10, 3.4, 10, up=(0, -.5, 1))
    m.sacs(r, [((8, 20, -5), 3.4), ((-8, 20, -5), 3.4), ((0, 21, -7), 3)])
    m.feet(*HIND, length=5, w=1.8)
    return m


@taken('panda', 4)
def panda4():
    v = VIOLET
    m = Sculpt('panda', 4, [((0, 10, 0), 24)])
    m.hide('body', 'head', *FRONT).lift(HIND, 5, 9, 2.0, -3)
    m.legs('pillar', *HIND, spikes=9)
    r = m.on('')
    # one stomach. everything else serves it
    m.mass(r, (0, -4, 4), 42, 38, 32)
    m.mass(r, (0, -25, 4), 30, 10, 24, phase=2)
    r.child('fur', (0, -5, 20)).mid(38, 38, 4, m.pelt('body', .3))
    m.lamprey(r, (0, -2, -13), (0, .02, -1), 13, 8, 3)
    for i in range(8):
        a = 2 * PI * (i + .5) / 8
        petal(r.child('ring', (0, -2, -13), (0, 0, np.degrees(a))), (0, -12, 0), (-34, 0, 0), 9, 13, m.pelt('body', .35), 30)
    r.child('light', (0, -2, -9)).anim('pulse', 'x', .1, .15).mid(9, 9, 2, core(v))
    # the face it used to have, far too small now
    h = m.on('head')
    m.pose('head', (0, -40, 13), (10, 0, 0), .9)
    m.mass(h, (0, 10, -16), 17, 14, 12, m.pelt('head', .3))
    for i in range(9):
        a, k = i * 2.4, 1.9 * np.sqrt(i)
        m.eyes(h, ((np.sin(a) * k, 9 - np.cos(a) * k, -22), (np.sin(a) * k * .05, -np.cos(a) * k * .05, -1), 5 if i % 3 == 0 else 3))
    m.jaw(h, (0, 16, -13), 12, 13, m.pelt('head', .45), 34, teeth_h=4, tongue=5)
    for x in SIDES:
        limb(h, 'horn', [(x * 7, 5, -14), (x * 17, 0, -14), (x * 21, -11, -16), (x * 15, -21, -20)], [5.6, 4.6, 2.8], bones(.1))
        m.arm(r, (x * 19, -14, 0), (x * 36, -6, -4), (x * 28, 9, -22), 11, 4, 12, m.pelt('left_front_leg', .35), -44, x)
        m.arm(r, (x * 19, 2, -2), (x * 32, 8, -10), (x * 18, 13, -25), 7, 4, 9, m.pelt('left_front_leg', .5), -36, x + 2)
        for i in range(4):
            m.eyes(r, ((x * 21.2, -14 + 7 * i, -6 + 3 * (i % 2)), (x, 0, -.3), 6 - i % 2))
        plate(r, (x * 15, -27, 4), (0, 0, x * 24), 15, 5, 18, .25, glow_mat=v)
        for i in range(2):
            spike(r, (x * 18, -29, 0 + 9 * i), (x, -1, .1), 16, 5)
    m.spine(r, [(0, -29, 8), (0, -18, 20), (0, 0, 22), (0, 12, 20)], 9, 15, 4.6, 14, up=(0, -.5, 1), sides=6)
    m.sacs(r, [((13, 13, -8), 5), ((-13, 13, -8), 5), ((0, 15.4, -10), 5.4), ((7, 15, 3), 5), ((-7, 15, 3), 5)], v)
    return m


# ================================================================ sniffer: it has dug up the wrong seed
LEGS6 = tuple(f'bone/{s}_{p}_leg' for p in ('front', 'mid', 'hind') for s in ('right', 'left'))
SB, SH = 'bone/body', 'bone/body/head'


@taken('sniffer', 1)
def sniffer1():
    m = Sculpt('sniffer', 1, [((13, 6, -8), 9), ((-13, 8, 8), 10), ((0, -9, 4), 10), ((4, 6, -30), 5)])
    b, h = m.on(SB), m.on(SH)
    # what grows on its back is no moss
    c = Mat('#0a2c30 #0f4a4a #1a7a70 #35b39a #7de8c4 #d8fff0', base=.45, noise=.3)
    flora = lambda f: f.fill(c)
    for i, (x, z, k, r) in enumerate(((-6, -12, 6, 3), (5, -6, 8, 3.4), (-4, 2, 7, 3), (7, 8, 6, 3), (-7, 12, 8, 3.4))):
        m.mushroom(b, (x, -9, z), (x * .03, -1, 0), k, r, flora, 3 if i % 2 else 0, i)
    m.eyes(h, ((6.6, 10, -25), (1, -.1, -.3), 4), ((-6.6, 8, -27), (-1, -.1, -.3), 3))
    for i, x in enumerate((-4, -1.4, 1.4, 4)):
        tentacle(h, (x, 7, -40), (x * .08, .6, -1), 4, 3, 1.9, .7, (-8, 4), 13, i, m.raw)
    m.bulge(b, m.zone(SB), (.96, .5, .1), 5)
    m.sacs(b, [((-13.2, 2, -6), 3), ((-13.4, 6, -2), 2.4), ((-13.2, 3, 2), 2)])
    return m


@taken('sniffer', 2)
def sniffer2():
    m = Sculpt('sniffer', 2, [((13, 6, -8), 14), ((-13, 8, 8), 14), ((0, -9, 4), 13), ((4, 6, -30), 8)])
    b, h = m.on(SB), m.on(SH)
    # the nose has become a trunk with a mouth
    m.worm(h, [(0, 6, -38), (0, 8, -46), (0, 15, -50), (0, 18, -57)], 8, 6, 1.1, sway=6, depth=2)
    for x in SIDES:
        m.eyes(h, ((x * 6.6, 10, -25), (x, -.1, -.3), 5), ((x * 6.6, 6.6, -29), (x, -.2, -.4), 3))
        m.jaw(h, (x * 3.4, 18, -28), 5, 13, m.pelt(SH + '/lower_beak', .4), 18, turn=x * -10, teeth_h=3)
    c = Mat('#0a2c30 #0f4a4a #1a7a70 #35b39a #7de8c4 #d8fff0', base=.45, noise=.3)
    flora = lambda f: f.fill(c)
    for i, (x, z, k, r) in enumerate(((-7, -13, 9, 4), (6, -8, 13, 5), (-4, 0, 11, 4.4), (8, 6, 9, 4), (-8, 11, 13, 5), (2, 14, 8, 3.6))):
        m.mushroom(b, (x, -9, z), (x * .04, -1, 0), k, r, flora, 4 if i % 2 else 3, i)
    m.ribs(b, m.zone(SB), 6, .3, 1, -.5, .85, 4, 2.6, .5, 3)
    m.sacs(b, [((-13.4, 0, -10), 4), ((13.4, 0, -6), 4), ((13.6, 4, 0), 3.4)])
    m.feet(*LEGS6, length=6, w=2)
    return m


@taken('sniffer', 3)
def sniffer3():
    m = Sculpt('sniffer', 3, [((0, 4, 0), 32)], cover=.75)
    m.hide(SH + '/lower_beak', SH + '/nose', SH + '/left_ear', SH + '/right_ear').lift(LEGS6, 7, 2, 1.0)
    m.legs('crab', *LEGS6, spikes=8)
    m.pose('bone/body', (0, -7, 0)).pose(SH, (0, -2, 0))
    b, h = m.on(SB), m.on(SH)
    # the garden on its back has roots all the way down
    for x in SIDES:
        m.worm(h, [(x * 3, 8, -30), (x * 9, 5, -42), (x * 12, 16, -50), (x * 9, 24, -58)], 7, 5.4, 1.1, sway=6, depth=2)
        m.eyes(h, ((x * 6.6, 9, -25), (x, -.1, -.3), 6), ((x * 4, 5, -31), (x * .2, -.4, -1), 4))
        for i in range(3):
            limb(b, 'root', [(x * 5, -9, -12 + 11 * i), (x * 14, -8, -12 + 11 * i), (x * 15, 4, -10 + 11 * i), (x * 12, 16, -12 + 11 * i)], [4, 3.4, 2.4], m.dark, joint=m.raw)
    m.gape(h, (0, 15, -31), 12, 8, n=6, fang=6, core_mat=m.lum, tongue=5)
    c = Mat('#0a2c30 #0f4a4a #1a7a70 #35b39a #7de8c4 #d8fff0', base=.45, noise=.3)
    flora = lambda f: f.fill(c)
    m.flower(b, (0, -8, 2), (0, -1, -.1), 8, 17, 7, flora, 8, 36, 24, core_mat=m.lum, tongue=3)
    for i, (x, z, k, r) in enumerate(((-8, -14, 13, 6), (8, -13, 17, 6.4), (9, 14, 14, 6), (-9, 14, 18, 7))):
        m.mushroom(b, (x, -9, z), (x * .04, -1, (z > 0) * .2 - .1), k, r, flora, 5, i)
    m.sacs(b, [((0, 20, -10), 5), ((5, 20, 1), 5), ((-5, 20, 6), 5), ((0, 20, 14), 4.4)])
    return m


@taken('sniffer', 4)
def sniffer4():
    v = VIOLET
    m = Sculpt('sniffer', 4, [((0, 4, 0), 40)], cover=.9)
    m.hide(SH, SB).lift(LEGS6, 20, 6, 1.25, 3)
    m.legs('crab', *LEGS6, spikes=12)
    m.pose('bone/body', (0, -20, 0))
    b, h = m.on(SB), m.on(SH)
    c = Mat('#1b0a2c #33124d #5a1f86 #8a3bc4 #c17bf0 #f3deff', base=.45, noise=.3)
    flora = lambda f: f.fill(c)
    # an ancient garden that carries its own soil
    m.mass(b, (0, 10, 0), 34, 18, 48)
    b.child('soil', (0, -1, 0)).mid(30, 8, 44, m.pelt(SB, .3)).mid(24, 12, 36, m.pelt(SB, .35))
    for i in range(18):
        a = i * 2 * PI / 18
        P = V(np.sin(a) * 15, 16, np.cos(a) * 21)
        tentacle(b, P, (np.sin(a) * .3, 1, np.cos(a) * .3), 4, 5 + i % 3 * 2, 3, .9, (6, 4), 9, i, m.dark if i % 2 else m.raw, 'bone')
    m.flower(b, (0, -7, 0), (0, -1, -.15), 11, 26, 8, flora, 11, 38, 26, core_mat=v, tongue=3)
    for i, (x, z, k, r) in enumerate(((-12, -17, 20, 8), (12, -16, 27, 9), (13, 4, 17, 7), (-13, 6, 23, 8), (11, 19, 28, 9), (-10, 20, 18, 8))):
        m.mushroom(b, (x, -6, z), (x * .03, -1, z * .01), k, r, flora, 7 if i % 2 else 6, i)
    # three trunks look for the next seed
    for k, (x, o) in enumerate(((-1, 1), (1, 1), (0, 0))):
        m.worm(h, [(x * 8, 10, -21), (x * 22, -4 - 10 * (o == 0), -36), (x * 26, 6 - 14 * (o == 0), -50), (x * 18, 24 - 26 * (o == 0), -58)], 12, 9, 1.2, sway=5, depth=3)
    m.mass(h, (0, 11, -23), 22, 18, 9)
    for i in range(7):
        a = np.radians(-90 + 30 * i)
        m.eyes(h, ((np.sin(a) * 9, 8 - np.cos(a) * 5, -27.6), (np.sin(a) * .3, -np.cos(a) * .3, -1), 6 if i % 2 == 0 else 4))
    m.gape(h, (0, 16, -27.6), 16, 8, n=7, fang=7, core_mat=v)
    m.ribs(b, Zone_((-17, 0, -20), (17, 20, 22)), 7, .1, 1, -.9, .9, 6, 3.4, .35, 3)
    return m
