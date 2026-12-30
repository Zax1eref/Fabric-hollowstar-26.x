"""Sheep, villager, creeper, iron golem, wolf and warden."""
from anatomy import *  # noqa: F401,F403
from taken import taken

LEGS4 = ('right_front_leg', 'left_front_leg', 'right_hind_leg', 'left_hind_leg')
WOOL = Mat('#8d8078 #b3a79c #cfc6bb #e4ddd2 #f3eee6 #fbf8f2', base=.62, noise=.24)


# ================================================================ sheep: the fleece is a nest
def fleece(b, at, r, seed=0):
    return tumour(b, at, r, hide(WOOL, .16, 8 + seed), .02, seed)


@taken('sheep', 1)
def sheep1():
    m = Sculpt('sheep', 1, [((6, 6, -3), 5), ((-6, 9, 4), 4), ((0, 4, 3), 4), ((2, 3, -14), 2.6)], [(8, 10), (9, 10), (13, 10), (14, 10)])
    b, h = m.on('body'), m.on('head')
    # the wool has opened over something that looks out
    for x, y, z in ((4.6, 4, -5), (6, 7.6, -4), (5.6, 5, -.4)):
        fleece(b, (x, y, z), 1.7, int(z))
    m.bulge(b, m.zone('body'), (1.15, -.05, -.38), 2.6)
    m.eyes(b, ((5.9, 5.2, -3.6), (1, -.5, -.5), 3), ((4, 3.4, -1.4), (.5, -1, -.2), 2), ((-5.8, 6.4, 3), (-1, -.2, .1), 2))
    m.whips(b, [((5.6, 6.6, -1.6), (1, .2, .4)), ((3, 3.8, -4), (.3, -1, .2)), ((-5.6, 8.6, 5), (-1, .3, .5))], 4, 2, 1.8)
    horn(h, (2.8, 2.2, -10), (.9, -.8, .2), 7, 2, 22, 4, 10)
    for x in (-1.4, .2, 1.6):
        tentacle(h, (x, 7.6, -13.6), (x * .1, 1, -.35), 3, 2, 1, .6, (-8, 0), 12, x)
    m.sacs(b, [((-4.8, 4.6, -4.6), 1.5), ((-5.8, 6.4, -3), 1.2), ((2, 4, 7), 1.4)])
    return m


@taken('sheep', 2)
def sheep2():
    m = Sculpt('sheep', 2, [((6, 6, -1), 7), ((-6, 8, 2), 6), ((0, 4, 3), 6), ((0, 4, -14), 4)], [(8, 10), (9, 10), (13, 10), (14, 10)])
    b, h = m.on('body'), m.on('head')
    m.hide_layer('SheepFurModel', 'head')
    m.pose('head', (0, -1, -1.4), (8, 0, 0))
    # half of the fleece is gone and the ribs breathe on their own
    z = Zone_((-5.6, 4, -8), (5.6, 13, 8))
    m.ribs(b, z, 5, .2, .95, -.62, .72, 2.2, 1.1, .7, 4)
    for i, (x, y, q) in enumerate(((-4, 3.4, -5), (3.6, 3, -6), (-2, 2.6, 5.6), (4.4, 3.6, 6), (0, 2.6, -7), (-5.4, 5, 7))):
        fleece(b, (x, y, q), 2.4, i)
    m.spine(b, [(0, 3, -6), (0, 2.2, 0), (0, 3.4, 7)], 6, 5, 1.8)
    m.eyes(b, ((-3.4, 3, -8), (-.4, -.4, -1), 3), ((4.6, 4, -8), (.5, -.2, -1), 2), ((6, 6, -2), (1, -.3, -.2), 3))
    m.ram_horns(h, (2.6, 3, -8.6), 3.4, .95, 2.4, 3)
    m.jaw(h, (0, 6.6, -9), 5, 6, m.pelt('head', .4), 26, tongue=4)
    fang_row(h, (0, 7.6, -13.9), (0, 0, 0), 5, 2, 1)
    m.eyes(h, ((-2.6, 2.4, -13.4), (-.5, -.6, -1), 3))
    m.whips(b, [((3, 2.6, 1.6), (.6, -1, .3)), ((-3.6, 2.8, 0), (-.8, -1, .2)), ((0, 5, 9), (.1, -.5, 1))], 5, 3, 2.3)
    m.sacs(b, [((5.6, 4.8, 3), 2), ((6, 7.4, 5), 1.6), ((-5.6, 5.4, 3), 1.7)])
    m.feet('right_front_leg', 'left_front_leg')
    m.brawn('right_front_leg', 'left_hind_leg', y1=.5)
    return m


@taken('sheep', 3)
def sheep3():
    m = Sculpt('sheep', 3, [((0, 8, 0), 9)])
    m.hide('head').hide_layer('SheepFurModel', 'body', *LEGS4)
    m.pose('body', (0, -2, 0), (-8, 0, 0)).pose('head', (0, -5, -2))
    b, h = m.on('body'), m.on('head')
    # a long neck carries a ram's skull
    limb(h, 'neck', [(0, 9, -6), (0, 5, -10), (0, 0, -11), (0, -3, -13)], [6, 5, 4.4], m.raw, joint=m.raw)
    m.whips(h, [((2, 4, -9), (1, -.4, .3)), ((-2, 3, -10), (-1, -.5, .2))], 4, 2, 1.7)
    s = m.skull(h, (0, -.4, -11), 6, 6, 6, 4, turn=(14, 0, 0))
    m.ram_horns(s, (2.6, -5, -2), 5, 1.15, 3.4, 5)
    m.jaw(h, (0, .2, -12), 4, 8, m.pelt('head', .5), 34, tongue=5)
    # what is left of the fleece hides the brood
    z = Zone_((-5, 4, -8), (5, 12, 8))
    m.ribs(b, z, 6, .25, 1.15, -.8, .8, 3, 1.2, .5, 3)
    m.bulge(b, z, (0, .1, 0), 5.4, squash=.7)
    for i, (x, y, q, r) in enumerate(((-4.4, 3.4, -6, 2.8), (4.6, 3, -5, 3), (0, .6, -4, 3.2), (-3.6, 2, 5, 3), (4, 2.6, 6, 2.6), (0, 2, 8, 2.6))):
        fleece(b, (x, y, q), r, i)
    for p, r, d in (((3.4, .6, 0), 2.6, (.6, -1, -.4)), ((-3.6, .2, 1), 2.8, (-.7, -1, 0)), ((0, 0, 4.4), 2.4, None), ((5.4, 4, 2), 2.1, None)):
        egg(b, p, r, p[0], hatch=d)
    m.whips(b, [((-4, 3, 6.6), (-.8, -.7, .8)), ((4, 3, 6.6), (.8, -.7, .8))], 6, 3, 2.6, attack=-10)
    m.belly = b.child('belly', (0, 12.6, 0)).anim('pulse', 'x', .05, .12)
    m.belly.mid(7, 4, 12, sac(VENOM, NECRO, 6))
    for l in LEGS4:
        m.pose(l, (.8 if 'left' in l else -.8, -2, 0), (0, 0, 0), (1, 1.17, 1))
    m.feet(*LEGS4, length=5)
    m.greaves(*LEGS4)
    return m


@taken('sheep', 4)
def sheep4():
    m = Sculpt('sheep', 4, [((0, 8, 0), 12)])
    m.hide('head').hide_layer('SheepFurModel', 'body', *LEGS4)
    m.pose('body', (0, -7, 0), (-12, 0, 0)).pose('head', (0, -12, 0))
    b, h = m.on('body'), m.on('head')
    limb(h, 'neck', [(0, 12, -5), (0, 6, -11), (0, -1, -12), (0, -5, -14)], [8, 7, 6], m.raw, joint=m.raw)
    m.spine(h, [(0, 9, -4), (0, 3, -7.6), (0, -3, -9)], 4, 7, 2.2, 6, up=(0, -.6, 1))
    s = m.skull(h, (0, -1, -12), 8, 7, 7, 5, turn=(16, 0, 0), eyes=3)
    m.ram_horns(s, (3.4, -6, -2), 8, 1.35, 5, 8, 10)
    m.horns(s, (2.4, -7, -1), 5, 11, 3, 3, second=False)
    for x in (-1, 1):
        j = m.jaw(h, (x * 2, .4, -13), 3, 10, m.pelt('head', .7), 30, turn=x * -14)
    tentacle(h, (0, .4, -14), (0, .2, -1), 7, 3, 2.4, .8, (8, 7), 14, 0, m.dark, 'bone', attack=9)
    # the back has opened like a flower of ribs around one huge eye
    z = Zone_((-6, 4, -9), (6, 13, 9))
    m.bulge(b, z, (0, .1, 0), 7.4, squash=.7, pulse=.02)
    g = b.child('nest', (0, -1.4, 1), look((0, -1, -.25))).anim('sway', 'x', 4, .05).anim('sway', 'y', 5, .037)
    g.box(-4, -4, -2, 8, 8, 4, eyeball(IRIS)).box(-3, -3, -2.8, 6, 6, 1, eyeball(IRIS))
    for i in range(10):
        a = 2 * PI * i / 10
        c, q = np.cos(a), np.sin(a)
        limb(b, 'petal_rib', [(c * 5.4, .4, 1 + q * 6.4), (c * 9.6, -3, 1 + q * 11), (c * 10, -9, 1 + q * 11.6), (c * 6.4, -13.6, 1 + q * 7.4)], [2.4, 2, 1.2], bones(.12), hinge=[('sway', 'x', 3 * q, .06, i), ('sway', 'z', -3 * c, .06, i)])
        fleece(b, (c * 6.6, 1.4, 1 + q * 7.6), 3, i)
    m.ribs(b, z, 5, .4, 1.3, -.8, .8, 3.4, 1.5, .4, 3)
    m.sacs(b, [((0, 14, 0), 4), ((3, 14, 5), 2.8), ((-3, 14, 5), 2.8), ((0, 13.6, -5), 2.8)], VIOLET)
    for x in (-1, 1):
        m.stilt(b, (x * 5, 8, -4), 9, 9, (x * 15, 31, -14), 3.4, x)
        m.stilt(b, (x * 5, 8, 6), 9, 8, (x * 15, 32, 15), 3.4, x + 2)
    for l in LEGS4:
        m.pose(l, (1.4 if 'left' in l else -1.4, -4, 0), (0, 0, 0), (1.2, 1.34, 1.2))
    m.feet(*LEGS4, length=5, w=1.6)
    m.greaves(*LEGS4, spikes=7)
    return m


# ================================================================ villager: polite until the face opens
V_EYES = [(9, 14), (14, 14), (10, 14), (13, 14)]


@taken('villager', 1)
def villager1():
    m = Sculpt('villager', 1, [((2, -8, -4), 4), ((-4, 3, 0), 4), ((5, 4, -2), 3), ((0, 14, -3), 4)], V_EYES)
    m.hide('nose')
    b, h, a = m.on('body'), m.on('head'), m.on('arms')
    # the nose is not a nose any more
    tentacle(h, (0, -2.6, -4.2), (0, .8, -1), 5, 2, 2.4, .8, (-14, 4), 13, 0, tip='bone')
    m.bulge(h, m.zone('head'), (.5, .02, -.5), 2.6)
    m.eyes(h, ((1.6, -8.6, -4), (.2, -.2, -1), 3), ((3.6, -6.6, -3.6), (.7, 0, -1), 1), ((3.8, -9, -2), (1, -.6, -.4), 2))
    for x in (-1.8, 1.9):
        tentacle(h, (x, -.6, -3.8), (x * .2, 1, -.2), 3, 2, 1, .6, (-6, 0), 12, x)
    m.whips(b, [((3.6, 1, 2.8), (.6, -.8, 1)), ((-3, 4, 3), (-.7, -.3, 1)), ((2, 8, 3.2), (.4, .2, 1))], 4, 3, 2)
    m.arm(a, (-6.4, 6, -5), (-8.4, 9.4, -8), (-6, 10, -11.6), 1.7, 3, 3, m.pelt('arms', .4))
    m.sacs(b, [((3.8, 10, 2.4), 1.6), ((4.2, 12.6, 1), 1.3), ((-4, 9, 2), 1.5)])
    return m


@taken('villager', 2)
def villager2():
    m = Sculpt('villager', 2, [((0, -6, -4), 5), ((-4, 3, 0), 5), ((5, 4, -2), 4), ((0, 12, -3), 6)], V_EYES)
    m.hide('nose')
    m.pose('head', (0, 0, -1), (6, 0, 10))
    b, h, a = m.on('body'), m.on('head'), m.on('arms')
    # the forehead has split and the parasite sits in the gap
    for x in (-1, 1):
        q = h.child('flap', (x * 1.4, -7, -4), (0, x * 18, x * 26)).anim('attack', 'z', x * 20).anim('sway', 'z', x * 4, .13)
        q.box(-2 if x < 0 else -1, -5, -.6, 3, 6, 1, m.pelt('head', .35))
        for k in range(3):
            spike(q, (-x * 1.1, -4 + 1.8 * k, 0), (-x, .1, -.7), 2.2, .9)
    m.bulge(h, m.zone('head'), (0, .02, -.2), 3.6)
    m.eyes(h, ((0, -8.2, -5), (0, -.1, -1), 4), ((-2.6, -10.4, -3), (-.5, -1, -.5), 2), ((2.8, -10, -2), (.7, -1, -.2), 2))
    m.jaw(h, (0, -1.4, -.6), 6, 4, m.pelt('head', .3), 30, tongue=5)
    fang_row(h, (0, -1.8, -4.1), (0, 0, 0), 7, 2, 1)
    tentacle(h, (0, -3, -4.2), (.2, .6, -1), 6, 2, 2.2, .8, (-16, 8), 14, 2, tip='bone')
    # the folded arms have grown a second pair that does not stay folded
    m.arm(b, (5, 2.6, 1), (11, 6, -3), (9, 11, -10), 2.6, 4, 5)
    m.arm(b, (-5, 3.6, 1), (-10, 9, 0), (-9, 15, -6), 2.2, 3, 5)
    m.chest(b, Zone_((-4, 9, -3.6), (4, 21, 3)), 4, .1, .8, 3, 1, sway=4)
    m.spine(b, [(0, 0, 3), (0, 6, 3.6), (0, 14, 3.6)], 5, 4, 1.6, up=(0, -.3, 1))
    m.whips(b, [((3, 1, 3), (.7, -1, .8)), ((-3, 2, 3), (-.8, -.8, .8)), ((0, 16, 3.6), (0, .4, 1))], 5, 3, 2.2)
    m.feet('right_leg', 'left_leg', length=3)
    return m


@taken('villager', 3)
def villager3():
    m = Sculpt('villager', 3, [((0, 6, 0), 8), ((0, -5, 0), 6)])
    m.hide('head', 'arms')
    m.pose('body', (0, -1, -2), (16, 0, 0)).pose('head', (0, -4, -4))
    b, h = m.on('body'), m.on('head')
    # the whole head has opened down the middle, on a neck that is too long
    limb(h, 'neck', [(0, 5, 2), (0, 1, 1), (0, -4, 0)], [5, 4.4], m.raw, joint=m.raw)
    h.child('throat', (0, -5.4, -.6)).box(-1.5, -4, -1.6, 3, 8, 2, maw).mid(1, 5, 1, core(m.lum), .2, (0, 0, -1.6))
    for x in (-1, 1):
        q = h.child('half', (x * .8, -1, 2.4), (0, x * -34, x * 14)).anim('attack', 'y', x * -26).anim('sway', 'y', x * 5, .15).anim('aggro', 'y', x * -10)
        q.box(0 if x > 0 else -4, -9, -8, 4, 10, 8, m.pelt('head', .3))
        q.box(-.6 if x > 0 else -.4, -8.4, -7.4, 1, 9, 7, maw)
        for k in range(5):
            spike(q, (0, -7.8 + 1.9 * k, -7.8), (-x, 0, -.7), 3.4, 1.2)
        for k in range(2):
            spike(q, (0, -8.8, -5.6 + 2.6 * k), (-x * .9, -.8, 0), 3, 1.1)
        m.eyes(q, ((x * 2.2, -5, -8), (x * .2, 0, -1), 3), ((x * 4, -7.4, -5), (x, -.3, -.4), 2))
    tentacle(h, (0, -5, -1.4), (0, -.2, -1), 7, 3, 2.6, .9, (7, 6), 15, 0, m.dark, 'bone', attack=10)
    # the robe hangs open over a second mouth
    z = m.zone('jacket')
    m.chest(b, z, 6, .1, .82, 4.6, 1.3, sway=6)
    b.child('gut', (0, 9, -1.8)).anim('pulse', 'x', .06, .14).mid(6, 14, 4, m.raw).mid(4, 11, 5, sac(VENOM, NECRO, 5))
    m.arm(b, (5, 2, 0), (12, 7, -1), (11, 17, -8), 3.2, 4, 7, m.pelt('arms', .4), -46)
    m.arm(b, (-5, 2, 0), (-12, 6, 0), (-12, 16, -7), 3.2, 4, 7, m.pelt('arms', .4), -46, 2)
    m.arm(b, (4, 7, -1), (8, 10, -7), (4, 8, -12), 2, 3, 4, phase=1)
    m.arm(b, (-4, 8, -1), (-8, 11, -6), (-4, 11, -12), 2, 3, 4, phase=3)
    m.spine(b, [(0, -1, 3), (0, 5, 4.4), (0, 13, 4), (0, 20, 3.6)], 7, 7, 2.2, 6, up=(0, -.3, 1))
    m.whips(b, [((3.6, 1, 3), (.9, -1, .7)), ((-3.6, 1, 3), (-.9, -1, .7))], 6, 3, 2.6, attack=-10)
    m.feet('right_leg', 'left_leg', length=5)
    return m


@taken('villager', 4)
def villager4():
    m = Sculpt('villager', 4, [((0, 6, 0), 12)])
    m.hide('head', 'arms', 'right_leg', 'left_leg')
    m.pose('body', (0, -13, 0), (10, 0, 0), (1.2, 1.1, 1.2)).pose('head', (0, -19, -5))
    b, h = m.on('body'), m.on('head')
    # an elder with a crown of petals; the old face is one of them
    limb(h, 'neck', [(0, 6, 5), (0, 0, 3), (0, -5, 0)], [7, 6], m.raw, joint=m.raw)
    m.flower(h, (0, -7, -1), (0, -.12, -1), 4.6, 9, 6, m.pelt('head', .35), 6, 48, 24, tongue=7)
    h.child('brow', (0, -10.4, 2)).mid(9, 5, 5, m.raw).mid(7, 6, 4, m.dark)
    for i, (x, y) in enumerate(((3.4, -12), (-3.6, -11.6), (0, -13.4))):
        m.eyes(h, ((x, y, 0), (x * .15, -.6, -1), 3 if i < 2 else 4))
    m.horns(h, (3.6, -10, 2), 9, 14, 3, 3.4)
    # below it a cage of ribs with a light in it
    z = m.zone('jacket')
    m.chest(b, z, 7, .05, .86, 6.4, 1.6, sway=5)
    b.child('gut', (0, 9, 0)).anim('pulse', 'x', .05, .12).mid(8, 17, 6, m.raw).mid(5, 13, 8, sac(VIOLET, NECRO, 5))
    for x in (-1, 1):
        plate(b, (x * 6, -1, 0), (0, 0, x * 24), 6, 3, 8, .3, glow_mat=m.lum)
        spike(b, (x * 7, -2.4, 0), (x, -1.2, .1), 8, 2.4)
        m.scythe(b, (x * 5, 1, 1), 9, 5, 14, 14, 4)
        m.arm(b, (x * 4.6, 5, 0), (x * 12, 9, -2), (x * 10, 19, -9), 3, 4, 7, m.pelt('arms', .5), -40, x)
        m.arm(b, (x * 4, 10, -1), (x * 8, 14, -6), (x * 3, 11, -12), 2.2, 3, 4, None, -24, x + 2)
        for i, zz in enumerate((-8, 1, 10)):
            m.stilt(b, (x * 3, 19, (-1, 0, 1)[i]), 9 + i % 2, 5, (x * (13 + i % 2 * 3), 35.4, zz), 3, x + i * 2)
        m.whips(b, [((x * 4, 2, 4), (x, -1, .6))], 8, 4, 3.2, attack=-10)
    m.spine(b, [(0, -2, 3), (0, 5, 5), (0, 13, 4.6), (0, 21, 4)], 8, 11, 3, 8, up=(0, -.4, 1), sides=5)
    b.child('skirt', (0, 20.6, 0)).mid(10, 4, 8, m.hard, .2)
    return m


# ================================================================ creeper: a bomb that learned to walk
C_LEGS = LEGS4
C_EYES = [(9, 10), (10, 10), (9, 11), (10, 11), (13, 10), (14, 10), (13, 11), (14, 11)]


@taken('creeper', 1)
def creeper1():
    m = Sculpt('creeper', 1, [((2, 0, -4), 3.4), ((0, 10, -2), 4), ((-3, 14, 2), 4), ((2, 6, 2), 3)], C_EYES)
    b, h = m.on('body'), m.on('head')
    # the pressure shows
    m.sacs(b, [((2.6, 10, -2), 2.2), ((-1.6, 12.6, -2.2), 1.7), ((-3.6, 9.6, 0), 1.6), ((1, 14.6, 2), 2), ((3.8, 13.4, .6), 1.4)])
    m.jaw(h, (0, 3.6, -1), 4, 4, m.pelt('head', .3), 24, teeth_h=1)
    fang_row(h, (0, 3.6, -4.1), (0, 0, 0), 4, 2, 1)
    m.eyes(h, ((-3.6, -1.4, -3), (-.7, -.5, -1), 2), ((4, 2, 1), (1, -.1, .1), 3))
    m.bulge(h, m.zone('head'), (.6, 0, .4), 2)
    m.whips(h, [((2.6, -1.8, 1.6), (.4, -1, .3)), ((-2, -1.8, 2), (-.5, -1, .5))], 4, 2, 1.7)
    m.whips(b, [((3.6, 7.6, 1), (1, -.2, .5)), ((-3.4, 8, 1.6), (-1, .2, .8))], 4, 3, 1.9)
    m.feet('right_front_leg', 'left_front_leg', length=3, heel=False)
    return m


@taken('creeper', 2)
def creeper2():
    m = Sculpt('creeper', 2, [((0, 2, -4), 5), ((0, 11, 0), 6)], C_EYES)
    m.pose('head', (0, -1, -1), (0, 0, 8))
    b, h = m.on('body'), m.on('head')
    # the sad mouth has torn into four corners
    t = h.child('mouth', (0, 3, -4), look((0, .1, -1)))
    t.box(-2.5, -2.5, -.4, 5, 5, 1, maw).mid(2, 2, 1, core(m.lum), 0, (0, 0, -.5))
    for i in range(4):
        s = t.child('ring', (0, 0, 0), (0, 0, 45 + 90 * i))
        q = s.child('lip', (0, -2.4, 0), (-34, 0, 0)).anim('attack', 'x', -24).anim('sway', 'x', 4, .15, i)
        q.box(-1.5, -1, -4, 3, 1, 4, m.pelt('head', .3))
        fang_row(q, (0, 0, -3.9), (0, 0, 0), 3, 2, 1)
        for x in (-1, 1):
            fang_row(q, (x * 1.4, 0, -2), (0, 90 * x, 0), 4, 2, 1)
    m.eyes(h, ((-3, -2, -3.4), (-.4, -.5, -1), 3), ((3.9, 0, -2), (1, -.2, -.6), 3), ((3, -2.2, .4), (.5, -1, 0), 2))
    m.sacs(b, [((0, 11, -2.4), 3), ((3.4, 13, 0), 2.4), ((-3.4, 12, 1), 2.6), ((0, 14, 2.6), 2.6), ((2, 8.4, 2), 2)])
    m.ribs(b, m.zone('body'), 3, .1, .95, -.5, .8, 2.6, 1.1, .4, 4)
    m.spine(b, [(0, 6.6, 2), (0, 11, 2.8), (0, 16, 2)], 5, 5, 1.7, up=(0, -.3, 1))
    m.whips(h, [((2.6, -1.8, 2), (.6, -1, .4)), ((-2.6, -1.8, 1), (-.7, -1, .3)), ((0, -1.8, 3), (0, -.8, 1))], 5, 2, 2)
    m.whips(b, [((3.6, 7.6, 1), (1, -.4, .5)), ((-3.4, 8, 1.6), (-1, -.2, .8))], 5, 3, 2.2)
    m.brawn(*C_LEGS, y1=.7)
    m.feet(*C_LEGS, length=4)
    return m


@taken('creeper', 3)
def creeper3():
    m = Sculpt('creeper', 3, [((0, 11, 0), 9)])
    m.hide('head')
    m.pose('body', (0, -5, 1), (14, 0, 0)).pose('head', (0, -6, -3))
    b, h = m.on('body'), m.on('head')
    # the head is four quarters of the old face around a fuse
    m.flower(h, (0, 1.6, -.4), (0, -.2, -1), 3.6, 7, 4, m.pelt('head', .25), 6, 44, 28, core_mat=VENOM, tongue=6)
    limb(h, 'neck', [(0, 7, 2), (0, 4, 1), (0, 2, 0)], [6, 5], m.raw, joint=m.raw)
    for x in (-1, 1):
        m.eyes(h, ((x * 3.4, -2.4, 0), (x * .7, -.7, -1), 3), ((x * 4, 1.6, 1.4), (x, 0, -.2), 2))
        m.whips(h, [((x * 2.6, -1.6, 2.6), (x * .8, -1, .6))], 6, 3, 2.4)
    # powder sacs swell between the ribs
    z = m.zone('body')
    for i, (p, r) in enumerate((((0, 12, -2.6), 4), ((4, 10, 0), 3), ((-4, 11, 0), 3.2), ((0, 12, 3.4), 3.8), ((3, 15, 2), 2.6), ((-3, 15.6, -1), 2.6))):
        egg(b, p, r, i)
    m.ribs(b, Zone_((-5, 6, -4), (5, 18, 4)), 4, .05, 1, -.8, .9, 3.2, 1.3, .35, 3)
    m.spine(b, [(0, 6, 2), (0, 11, 5.6), (0, 17, 4)], 6, 7, 2.2, 6, up=(0, -.3, 1))
    # a second set of legs that is longer than the first
    for x in (-1, 1):
        m.stilt(b, (x * 3, 16, -1), 8, 9, (x * 11, 29, -10), 2.8, x)
        m.stilt(b, (x * 3, 16, 2), 8, 9, (x * 11, 29, 11), 2.8, x + 2)
    for l in C_LEGS:
        m.pose(l, (1 if 'left' in l else -1, -2, 0), (0, 0, 0), (1.1, 1.33, 1.1))
    m.feet(*C_LEGS, length=5, w=1.5)
    m.greaves(*C_LEGS, at=.2, spikes=4)
    return m


@taken('creeper', 4)
def creeper4():
    v = VIOLET
    m = Sculpt('creeper', 4, [((0, 11, 0), 12)])
    m.hide('head', 'body', *C_LEGS)
    m.pose('body', (0, -9, 1)).pose('head', (0, -14, -5))
    b, h = m.on('body'), m.on('head')
    # one huge charge in a cage of ribs, carried by eight legs
    c = b.child('charge', (0, 12, 1)).anim('pulse', 'x', .06, .2)
    c.mid(12, 12, 12, sac(v, NECRO, 6)).mid(9, 15, 9, sac(v, NECRO, 6)).mid(15, 9, 9, sac(v, NECRO, 6)).mid(9, 9, 15, sac(v, NECRO, 6))
    c.child('ember', (0, -1, -7.6)).anim('pulse', 'x', .14, .3).mid(5, 5, 2, core(v))
    m.bulge(b, Zone_((-6, 4, -5), (6, 20, 7)), (0, .02, 0), 6.4, squash=.7)
    for i in range(5):
        a = -70 + 35 * i
        c, q = np.sin(np.radians(a)), np.cos(np.radians(a))
        for f in (-1, 1):
            limb(b, 'rib', [(c * 5, 4, 1 + f * q * 5), (c * 10, 8, 1 + f * q * 10), (c * 10.4, 15, 1 + f * q * 10.4), (c * 6, 21, 1 + f * q * 6)], [2, 1.8, 1.2], bones(.12), hinge=[('sway', 'x', f * 2, .08, i)])
    m.spine(b, [(0, 3, -2), (0, 2, 4), (0, 6, 9), (0, 13, 11)], 7, 10, 3, 8, up=(0, -.6, .8), sides=5)
    limb(h, 'neck', [(0, 13, 4), (0, 6, 2), (0, 2, 0)], [8, 7], m.raw, joint=m.raw)
    m.flower(h, (0, 0, -1), (0, -.12, -1), 5, 10, 4, m.pelt('head', .3), 8, 46, 26, tongue=8)
    for i in range(4):
        a = np.radians(i * 90)
        spike(h, (np.sin(a) * 5.4, -np.cos(a) * 5.4, 0), (np.sin(a), -np.cos(a), -.3), 9, 2.6)
    for x in (-1, 1):
        m.eyes(h, ((x * 4.4, -4.6, -1), (x * .8, -.8, -1), 4), ((x * 6.4, 1, 0), (x, 0, -.5), 3), ((x * 2, -6.6, 0), (x * .3, -1, -.8), 2))
        m.whips(h, [((x * 3, -3, 4), (x * .9, -1, .7))], 8, 4, 3.2)
        for i, zz in enumerate((-15, -5, 6, 16)):
            m.stilt(b, (x * 5, 15, -3 + i * 2.4), 11 + (i in (1, 2)) * 2, 10 - i % 2 * 2, (x * (16 + (i in (1, 2)) * 4), 32.8, zz), 3.6, x + i * PI / 2)
        egg(b, (x * 7, 17, 5), 3, x, v)
        egg(b, (x * 6.6, 8, 7), 2.6, x + 2, v)
        m.scythe(b, (x * 5.6, 6, -4), 7, 6, 13, 12, 3.2)
    return m


# ================================================================ iron golem: the iron is only the shell
G_EYES = [(9, 14), (10, 14), (13, 14), (14, 14)]
IRON = Mat('#4a4340 #75706a #9b958c #bdb6ab #d8d2c6 #efeae0', noise=.14, base=.55)


def iron(rust=.2):
    def paint(f):
        f.fill(IRON, bias=np.where(f.edge == 0, .1, 0))
        n = f.noise(f.P, 4, 8)
        f.fill(FLESH, n > 1 - 2 * rust)
        f.fill(VEIN, np.abs(f.noise(f.P, 5, 2)) < .05)
    return paint


def shard(b, at, to, length, w):
    return chain(b, 'shard', at, to, 2, max(1, int(round(length / 2))), w, w * .5, lambda i, k: iron(.1), (4, 0))


@taken('iron_golem', 1)
def golem1():
    m = Sculpt('iron_golem', 1, [((4, -4, -5), 5), ((-6, 4, -5), 4), ((-11, 2, 0), 5), ((3, -14, -8), 3), ((5, 14, 0), 4)], G_EYES)
    b, h, r, l = m.on('body'), m.on('head'), m.on('right_arm'), m.on('left_arm')
    # flesh pushes the plates apart
    for i, (x, y, z, s) in enumerate(((4, -3, -5.4, 3), (6.6, 0, -4, 2.2), (-5, 2, -4.6, 2.2))):
        tumour(b, (x, y, z), s, m.raw, .04, i)
    for at, to in (((1.6, -5, -5.6), (-.5, -.4, -1)), ((7, -4.4, -5), (.7, -.6, -1)), ((3.4, .4, -6), (0, .7, -1))):
        shard(b, at, to, 4, 3)
    m.eyes(b, ((4.2, -3.4, -8), (.1, -.1, -1), 4), ((-5.4, 1.6, -6.4), (-.3, 0, -1), 2))
    tumour(r, (-11, -5, -2), 3, m.raw, .04, 2)
    tumour(r, (-11.6, 4, 2), 2.6, m.raw, .04, 3)
    m.whips(r, [((-12, -7, 1), (-1, -1, .3)), ((-12.6, 3, 2), (-1, .2, .6)), ((-11, 10, 2.6), (-.3, .5, 1))], 4, 3, 2.2)
    m.whips(b, [((5, -8, 4), (.4, -1, 1)), ((-4, -7, 4), (-.6, -1, 1)), ((0, 2, 4.6), (.1, 0, 1))], 5, 3, 2.4)
    m.sacs(l, [((12.6, 0, -1), 1.8), ((12.4, 3.4, 1), 1.5), ((11, 6, -2.8), 1.4)])
    for x in (-2, 0, 2):
        tentacle(h, (x, -9, -9), (x * .1, 1, -.3), 4, 2, 1.3, .7, (-6, 0), 11, x)
    return m


@taken('iron_golem', 2)
def golem2():
    m = Sculpt('iron_golem', 2, [((0, -3, -5), 8), ((-11, 4, 0), 9), ((3, -14, -8), 4), ((5, 14, 0), 5)], G_EYES)
    m.pose('head', (0, -1, -2), (10, 0, 0)).pose('right_arm', (-2, 1, 0), (0, 0, 6), (1.25, 1.02, 1.25))
    b, h, r, l = m.on('body'), m.on('head'), m.on('right_arm'), m.on('left_arm')
    # the right arm outgrew its iron
    m.brawn('right_arm', grow=3, y0=.05, y1=.4)
    m.brawn('right_arm', grow=2.4, y0=.5, y1=.85)
    for y in (-8, -2, 4, 10):
        shard(r, (-12.4, y, -1), (-1, -.5, -.3), 5, 3)
    for i, q in enumerate((-1.8, 0, 1.8)):
        claw(r, (-11 + q, 19, -2.4), (q * .12, 1, -.35), 9, 2, -10, attack=8)
    claw(r, (-9.4, 16, -3), (.7, .7, -.8), 6, 1.8)
    # the chest is a door
    for x in (-1, 1):
        d = b.child('door', (x * 8, -4, -6), (0, x * -34, 0)).anim('attack', 'y', x * -20).anim('sway', 'y', x * 4, .1)
        d.box(-7 if x > 0 else 0, -4, -1, 7, 10, 2, iron(.16))
        for k in range(4):
            spike(d, (-x * 6.8, -3 + 2.6 * k, 0), (-x, 0, -.5), 3.4, 1.4)
    b.child('inside', (0, .6, -5.4)).box(-6, -4.6, -.8, 12, 10, 1, maw).anim('pulse', 'x', .02, .12)
    b.child('heart', (0, .4, -6)).anim('pulse', 'x', .1, .24).mid(5, 5, 3, m.raw).mid(3, 3, 1, core(m.lum), 0, (0, 0, -1.6))
    m.whips(b, [((-3, 3, -6), (-.4, .3, -1)), ((3, -2, -6), (.5, -.3, -1)), ((2.6, 4, -6), (.3, .6, -1))], 5, 3, 1.9)
    m.jaw(h, (0, -9.6, -3), 7, 7, iron(.2), 24, tongue=5)
    fang_row(h, (0, -9.6, -9.6), (0, 0, 0), 8, 3, 2)
    m.eyes(h, ((-4, -15, -7), (-1, -.2, -.6), 3), ((2.6, -18.6, -6), (.3, -1, -.6), 3))
    m.spine(b, [(0, -9, 3), (0, -4, 5.4), (0, 4, 5)], 5, 7, 2.6, 7, up=(0, -.4, 1))
    m.whips(b, [((6, -8, 4), (.7, -1, .8)), ((-6, -8, 4), (-.7, -1, .8))], 6, 4, 3)
    m.sacs(l, [((12.6, -2, 0), 2.4), ((12.8, 2, 1), 2), ((11, 6, -2.8), 2)])
    m.feet('right_leg', 'left_leg', length=5, w=1.8)
    return m


@taken('iron_golem', 3)
def golem3():
    m = Sculpt('iron_golem', 3, [((0, 0, 0), 14)])
    m.hide('head')
    m.pose('head', (0, -9, -4)).pose('body', (0, -1, -1), (10, 0, 0)).pose('right_arm', (-3, 0, -2), (0, 0, 8), (1.4, 1.05, 1.4)).pose('left_arm', (3, 0, -2), (0, 0, -8), (1.4, 1.05, 1.4))
    b, h, r, l = m.on('body'), m.on('head'), m.on('right_arm'), m.on('left_arm')
    # the head hangs in front on its own spine, and the helmet has come off
    limb(h, 'neck', [(0, 2, 6), (0, -5, 5), (0, -10, 1), (0, -11, -3)], [7, 6, 5], m.raw, joint=m.raw)
    m.spine(h, [(0, 0, 8), (0, -7, 7), (0, -12, 2)], 5, 5, 1.8, 5, up=(0, -.7, .8))
    s = m.skull(h, (0, -9, -1), 7, 7, 7, 2, turn=(6, 0, 0), eyes=2)
    s.box(-4.5, -9, -8, 9, 5, 9, iron(.22), .1)
    s.box(-1, -4, -10.4, 2, 5, 3, iron(.1))
    for x in (-1, 1):
        shard(s, (x * 4, -8, -3), (x, -1, .3), 7, 3)
        shard(s, (x * 2, -8.6, -6), (x * .4, -1, -.4), 5, 2.4)
    for x in (-1, 1):
        m.jaw(h, (x * 2, -8.6, -2), 3, 7, iron(.3), 30, turn=x * -15)
    tentacle(h, (0, -8.6, -4), (0, .3, -1), 6, 3, 2, .8, (9, 6), 14, 0, m.dark, 'bone')
    # iron ribs around a furnace
    z = m.zone('body')
    m.chest(b, Zone_((-9, -8, -6), (9, 8, 5)), 4, .1, .8, 6, 2, sway=4)
    b.child('hole', (0, -1, -6)).box(-6, -6, -.6, 12, 13, 1, maw).mid(6, 7, 3, sac(m.lum, NECRO, 4), 0, (0, 0, -.6)).anim('pulse', 'x', .04, .2)
    for i, (x, y) in enumerate(((-8, -9), (8, -9), (-4.6, -10), (4.6, -10))):
        shard(b, (x, y, 0), (x * .12, -1, .2), 9 - i // 2 * 2, 4)
    m.spine(b, [(0, -9, 3), (0, -4, 6), (0, 6, 5.4)], 6, 9, 3, 10, up=(0, -.4, 1), sides=5)
    for g, x in ((r, -1), (l, 1)):
        n = 'right_arm' if x < 0 else 'left_arm'
        m.brawn(n, grow=2.4, y0=.02, y1=.36)
        g.child('cuff', (x * 11, 11, 0)).mid(7, 8, 9, iron(.2), .2)
        for y in (6, 11):
            shard(g, (x * 13.6, y, 0), (x, -.7, .1), 6, 3)
        for q in (-1.8, 0, 1.8):
            claw(g, (x * 11 + q, 19.4, -2), (q * .12, 1, -.3), 9, 2.2, -12, attack=8)
        claw(g, (x * 9.4, 16, -2.6), (-x * .7, .7, -.8), 6, 1.9)
    m.whips(b, [((6, -8, 4), (.8, -1, .7)), ((-6, -8, 4), (-.8, -1, .7))], 6, 4, 3.2, attack=-8)
    m.feet('right_leg', 'left_leg', length=6, w=2.2)
    m.greaves('right_leg', 'left_leg', at=.3, spikes=6, size=.95)
    return m


@taken('iron_golem', 4)
def golem4():
    v = VIOLET
    m = Sculpt('iron_golem', 4, [((0, 0, 0), 18)])
    m.hide('head', 'body')
    m.pose('body', (0, -5, 0), (12, 0, 0)).pose('head', (0, -4, -3)).pose('right_leg', (-3, 0, 0), (0, 0, 0), (1.35, 1, 1.35)).pose('left_leg', (3, 0, 0), (0, 0, 0), (1.35, 1, 1.35))
    m.pose('right_arm', (-6, -4, -3), (0, 0, 10), (1.6, 1.12, 1.6)).pose('left_arm', (6, -4, -3), (0, 0, -10), (1.6, 1.12, 1.6))
    b, h, r, l = m.on('body'), m.on('head'), m.on('right_arm'), m.on('left_arm')
    # the whole torso is the mouth now
    b.child('trunk', (0, 0, 1)).mid(22, 16, 13, m.raw).mid(17, 22, 11, m.raw).mid(25, 9, 10, m.raw).anim('pulse', 'x', .012, .1)
    b.child('gullet', (0, 0, -6)).box(-8, -8, -.6, 16, 17, 2, maw).mid(7, 8, 3, sac(v, NECRO, 4), 0, (0, 0, -.6)).anim('pulse', 'x', .03, .2)
    for x in (-1, 1):
        d = b.child('door', (x * 10, 0, -6), (0, x * -40, 0)).anim('attack', 'y', x * -26).anim('sway', 'y', x * 3, .1).anim('aggro', 'y', x * -8)
        d.box(-9 if x > 0 else 0, -9, -2, 9, 18, 3, iron(.12)).box(-8.4 if x > 0 else .4, -8, .6, 8, 16, 1, maw)
        for k in range(6):
            spike(d, (-x * 8.6, -7.6 + 3.1 * k, 0), (-x, 0, .3), 6, 2.2)
        for k in range(3):
            shard(d, (-x * 4, -6 + 6 * k, -2), (x * .4, -.4, -1), 5, 3)
    tentacle(b, (0, 1, -6), (0, .1, -1), 8, 4, 4, 1.2, (6, 6), 14, 0, m.dark, 'bone', attack=9)
    m.whips(b, [((4, 5, -6), (.5, .4, -1)), ((-4, 5, -6), (-.5, .4, -1)), ((0, -5, -6), (0, -.4, -1))], 6, 3, 2.4)
    # the old head sits on top like a crown
    s = m.skull(h, (0, -9, 0), 8, 8, 8, 2, turn=(8, 0, 0), eyes=3)
    s.box(-5, -10, -9, 10, 5, 10, iron(.2), .1)
    s.box(-1, -4, -11, 2, 5, 3, iron(.1))
    m.jaw(h, (0, -8.6, -1), 6, 8, iron(.3), 28)
    for x in (-1, 1):
        for k, (a, q, n) in enumerate(((x * 4, -1, 10), (x * 3, -5, 8), (x * 1.4, 2, 12))):
            shard(s, (a, -9, q), (x * (.8 - .3 * k), -1, .15), n, 3.4)
        plate(b, (x * 11, -10, 0), (0, 0, x * 20), 10, 4, 12, .3, glow_mat=v)
        for k in range(3):
            shard(b, (x * (8 + 3 * k), -11 + k, -2 + 2 * k), (x * (.3 + .3 * k), -1, .1), 13 - 2 * k, 4.4)
        g, n = (r, 'right_arm') if x < 0 else (l, 'left_arm')
        m.brawn(n, grow=2.6, y0=.02, y1=.4)
        g.child('cuff', (x * 11, 10, 0)).mid(8, 11, 10, m.hard, .2).mid(6, 13, 8, iron(.2), .4)
        for y in (4, 9, 14):
            spike(g, (x * 13.8, y, 0), (x, -.8, .1), 8, 2.6)
        for q in (-2, 0, 2):
            claw(g, (x * 11 + q, 19.4, -2), (q * .12, 1, -.3), 11, 2.4, -12, attack=8)
        claw(g, (x * 9, 16, -2.6), (-x * .7, .7, -.8), 7, 2)
        # a second pair of arms, thin and quick
        m.scythe(b, (x * 9, 5, -2), 11, 6, 16, 14, 4)
        for k in range(3):
            shard(b, (x * (9 - 2 * k), -6 + 6 * k, 7), (x * (.9 - .2 * k), -.7 + .35 * k, 1), 12 - 2 * k, 4)
        egg(b, (x * 7, 8.6, 5), 3.4, x, v)
    m.spine(b, [(0, -11, 3), (0, -6, 8), (0, 2, 8.6), (0, 9, 6)], 7, 14, 4.4, 13, up=(0, -.4, 1), sides=7, thick=3)
    m.feet('right_leg', 'left_leg', length=7, w=2.6)
    m.greaves('right_leg', 'left_leg', at=.3, spikes=9, size=1.05)
    return m


# ================================================================ wolf: one pack in one body
W_EYES = [(4, 6), (5, 6), (8, 6), (9, 6)]


@taken('wolf', 1)
def wolf1():
    m = Sculpt('wolf', 1, [((3, 11, 3), 3.6), ((-4, 13, -3), 3.4), ((2, 9, -9), 2.4), ((0, 17, 4), 3)], W_EYES)
    b, u, h, t = m.on('body'), m.on('upper_body'), m.on('real_head'), m.on('real_tail')
    m.spine(u, [(0, 10.4, -5), (0, 10, -1)], 3, 3, 1.3)
    m.spine(b, [(0, 11.2, 1), (0, 11.4, 8)], 4, 2.6, 1.2)
    m.eyes(h, ((-2.4, 10.8, -9.2), (-.6, -.2, -1), 3), ((2.8, 10, -6.6), (1, -.4, -.2), 2))
    m.jaw(h, (0, 15.2, -7), 3, 5, m.pelt('real_head', .3), 20, teeth_h=1)
    for x in (-1, 1):
        spike(h, (x * 1.3, 15.6, -11.8), (x * .1, 1, -.1), 2.6, .9)
    m.bulge(b, m.zone('body'), (.9, .1, -.2), 1.8)
    m.sacs(b, [((2.6, 12, 5), 1.2), ((-2.6, 11.6, 2), 1.1)])
    m.whips(b, [((2.6, 11.4, 3), (.8, -.8, .3)), ((-2.8, 13, 5), (-1, -.2, .3))], 4, 2, 1.5)
    tentacle(t, (0, 18, 12.4), (0, .5, 1), 4, 2, 1.5, .6, (-14, 6), 12)
    return m


@taken('wolf', 2)
def wolf2():
    m = Sculpt('wolf', 2, [((3, 11, 3), 4.6), ((-4, 13, -3), 4.6), ((0, 9, -9), 3.2), ((0, 17, 4), 4)], W_EYES)
    m.pose('upper_body', (0, -.6, 0), (0, 0, 0), 1.12).pose('head', (0, -1, -1))
    b, u, h, t = m.on('body'), m.on('upper_body'), m.on('real_head'), m.on('real_tail')
    # the hackles are bone
    m.spine(u, [(0, 10, -5.6), (0, 9.6, -.6)], 4, 6, 1.7, 4, sides=3)
    m.spine(b, [(0, 11, 1), (0, 11.4, 8.4)], 4, 4, 1.4)
    m.ribs(b, m.zone('body'), 4, .15, 1.05, -.8, .5, 1.7, .9, .4, 4)
    # the muzzle has split and the lower jaw hangs in two halves
    fang_row(h, (0, 15.8, -11.9), (0, 0, 0), 3, 2, 1)
    for x in (-1, 1):
        m.jaw(h, (x * 1.5, 15.4, -6), 2, 7, m.pelt('real_head', .4), 24, teeth_h=2, turn=x * -14)
        m.eyes(h, ((x * 2.6, 10.6, -9), (x * .7, -.3, -1), 2), ((x * 2.9, 12.8, -7.6), (x, 0, -.4), 1))
        spike(h, (x * 2, 8.6, -7), (x * .6, -1, .4), 5, 1.5, -8)
    tentacle(h, (0, 15, -8), (0, .4, -1), 5, 2, 1.5, .6, (8, 5), 14)
    m.eyes(u, ((-3.8, 12, -4), (-1, -.3, -.6), 3))
    m.whips(u, [((2.8, 10.4, -1), (.8, -1, .3)), ((-2.8, 10.4, -1.6), (-.8, -1, .4))], 5, 2, 1.8)
    for i, d in enumerate(((.6, .1, 1), (-.6, 0, 1), (0, -.5, 1))):
        tentacle(t, (d[0], 13, 9), d, 5, 3, 1.7, .6, (8, 8 * d[0]), 12, i, tip='bone')
    m.feet(*LEGS4, length=3, w=1)
    return m


@taken('wolf', 3)
def wolf3():
    m = Sculpt('wolf', 3, [((0, 13, 2), 9)])
    m.hide('real_head', 'real_tail')
    m.pose('upper_body', (0, -1.6, 0), (0, 0, 0), (1.3, 1.3, 1.25)).pose('body', (0, -.6, 0), (-8, 0, 0)).pose('head', (0, -2.4, -3))
    b, u, h, t = m.on('body'), m.on('upper_body'), m.on('head'), m.on('tail')
    # three jaws, all from one head
    limb(h, 'neck', [(0, 13, -3), (0, 12, -6), (0, 12, -8)], [6, 5.4], m.raw, joint=m.raw)
    c = h.child('gape', (0, 12, -8))
    c.box(-2.5, -2.5, -1, 5, 5, 2, maw).mid(2, 2, 1, core(m.lum), 0, (0, 0, -1.2))
    for i in range(3):
        s = c.child('ring', (0, 0, 0), (0, 0, 120 * i))
        q = s.child('muzzle', (0, -2, 0), (-36, 0, 0)).anim('attack', 'x', -24).anim('sway', 'x', 4, .16, i * 2).anim('aggro', 'x', -8)
        q.box(-2, -2, -9, 4, 2, 9, m.pelt('real_head', .3)).box(-1.5, -.4, -8.6, 3, 1, 8, maw)
        fang_row(q, (0, 0, -8.9), (0, 0, 0), 4, 3, 1)
        for x in (-1, 1):
            fang_row(q, (x * 1.9, 0, -4.6), (0, 90 * x, 0), 8, 3, 2)
        m.eyes(q, ((0, -2, -3), (0, -1, -.5), 3))
        spike(q, (0, -1.6, -6.4), (0, -1, .5), 4, 1.4)
    tentacle(c, (0, 0, -1), (0, 0, -1), 6, 2, 1.8, .7, (8, 6), 14, 0, m.dark, 'bone', attack=8)
    for x in (-1, 1):
        spike(h, (x * 2.4, 9.8, -5), (x * .7, -1, .7), 8, 2, -9)
        m.eyes(u, ((x * 4.2, 12, -4.4), (x, -.2, -.5), 3))
        for f in (-1, 1):
            tentacle(t, (x * .8, 12.4, 8.4), (x * .7, -.4 * f, 1), 6, 3, 2, .7, (9, 7 * x), 12, x + f, m.dark, 'bone')
    m.spine(u, [(0, 9.6, -6), (0, 9, -.6)], 4, 9, 2.4, 6, sides=4)
    m.spine(b, [(0, 10.6, 1), (0, 11.2, 9)], 5, 6, 1.8, 5)
    m.ribs(b, m.zone('body'), 5, .1, 1.15, -.9, .6, 2.6, 1.1, .3, 4)
    b.child('gut', (0, 16.4, 4)).anim('pulse', 'x', .06, .13).mid(4, 3, 7, sac(VENOM, NECRO, 4))
    for l in LEGS4:
        m.pose(l, (.9 if 'left' in l else -.9, -.6, 0), (0, 0, 0), (1.5, 1.08, 1.5))
    m.feet(*LEGS4, length=4, w=1.2)
    m.greaves(*LEGS4, at=.25, spikes=4, size=1.2)
    return m


@taken('wolf', 4)
def wolf4():
    v = VIOLET
    m = Sculpt('wolf', 4, [((0, 13, 2), 12)])
    m.hide('real_head', 'real_tail', 'upper_body')
    m.pose('upper_body', (0, -7, 0)).pose('body', (0, -5, 2), (-14, 0, 0), (1.35, 1.3, 1.3)).pose('head', (0, -8, -3)).pose('tail', (0, -5, 4))
    b, u, h, t = m.on('body'), m.on('upper_body'), m.on('head'), m.on('tail')
    u.child('shoulders', (0, 12.6, -2)).mid(13, 10, 11, m.raw).mid(10, 13, 9, m.raw).mid(15, 7, 8, m.raw).anim('pulse', 'x', .015, .11)
    # three heads: two of them are only bone
    for x, yaw, s in ((0, 0, 1.0), (-1, 34, .86), (1, -34, .86)):
        n = h.child('neck', (x * 4, 12 + abs(x) * 1.6, -4), (0, yaw, 0), s).anim('sway', 'y', 5, .07, x * 2).anim('sway', 'x', 4, .09, x)
        if x:
            n.anim('attack', 'y', x * 14).anim('attack', 'x', -10)
        limb(n, 'throat', [(0, 1, 1), (0, -1.6, -4), (0, -3, -8)], [7, 5.6], m.raw, joint=m.raw)
        k = m.skull(n, (0, -.6, -6), 6, 6, 5, 5, turn=(6, 0, 0), eyes=3)
        if x == 0:
            k.box(-3.5, -7, -3, 7, 6, 4, m.pelt('real_head', .4), .3)
        for q in (-1, 1):
            limb(k, 'ear', [(q * 2.6, -6, -1), (q * 4, -10, 0), (q * 3, -14, 2)], [2.6, 1.5], bones(.12))
            spike(k, (q * 3, -4, -4), (q, -.4, .4), 5, 1.6)
        m.jaw(n, (0, -.6, -6.4), 5, 9, m.dark, 32, teeth_h=3, tongue=5 if x == 0 else 4)
        m.spine(n, [(0, -3.4, 1), (0, -5.6, -5)], 3, 5, 1.7, up=(0, -1, .3))
    m.spine(u, [(0, 7.4, -7), (0, 5.6, -2), (0, 7, 4)], 6, 14, 3.4, 10, sides=7, thick=3)
    m.spine(b, [(0, 10.4, 0), (0, 10.6, 9)], 6, 9, 2.4, 7, sides=4)
    m.ribs(b, m.zone('body'), 5, .1, 1.2, -.9, .7, 3.2, 1.3, .3, 3)
    m.sacs(b, [((0, 17, 2), 2.8), ((0, 17, 6), 2.4)], v)
    for x in (-1, 1):
        plate(u, (x * 6.6, 8.6, -1), (0, 0, x * 34), 7, 3, 9, .3, glow_mat=v)
        spike(u, (x * 7.6, 7.6, -2), (x, -1.2, .2), 9, 2.6)
        m.eyes(u, ((x * 6.8, 12, -5), (x, -.1, -.8), 4), ((x * 7.4, 14.6, -2), (x, .1, -.2), 2))
        m.tail(t, [(x * 1.4, 12, 8), (x * 5, 9, 14), (x * 7, 1, 17), (x * 6, -6, 14)], 3.4, 2, 'maw' if x > 0 else 'blade')
    for l in LEGS4:
        f = 'front' in l
        m.pose(l, ((5 if f else 2.6) * (1 if 'left' in l else -1), -3.6, -1 if f else 3), (0, 0, 0), (2.3 if f else 2, 1.46, 2.3 if f else 2))
    m.feet(*LEGS4, length=2.6, w=.8)
    m.greaves(*LEGS4, at=.3, spikes=3.4, size=.8)
    return m


# ================================================================ warden: it listens for its own kind now
@taken('warden', 1)
def warden1():
    m = Sculpt('warden', 1, [((5, -6, -4), 6), ((-12, 4, 0), 6), ((3, -22, -5), 4), ((6, 16, 0), 4)])
    b, h, r, l = m.on('body'), m.on('head'), m.on('right_arm'), m.on('left_arm')
    # red veins feed on the souls behind the ribs
    m.eyes(b, ((-4.4, -3, -4.8), (-.1, 0, -1), 3), ((4.6, 1, -4.8), (.1, 0, -1), 4), ((3, -6.6, -4.6), (0, -.2, -1), 2))
    m.whips(b, [((1.4, -4, -4.6), (.2, .2, -1)), ((-2, 3, -4.6), (-.3, .4, -1)), ((2, 6, -4.6), (.2, .5, -1))], 4, 3, 1.8)
    tumour(h, (4, -25.6, 0), 3.4, m.raw, .05)
    m.eyes(h, ((4.6, -28, -2.6), (.1, -.5, -1), 4), ((-5, -22, -5.6), (-.1, 0, -1), 3))
    fang_row(h, (0, -13.4, -5.8), (0, 0, 0), 10, 3, 2)
    for x in (-3, -1, 1.4, 3.4):
        tentacle(h, (x, -11, -5), (x * .06, 1, -.3), 4, 2, 1.4, .7, (-6, 0), 11, x)
    tumour(r, (-15, -6, 0), 4, m.raw, .04, 1)
    m.whips(r, [((-16, -7, 2), (-1, -1, .4)), ((-16.6, 2, 3), (-1, 0, .6)), ((-15, 10, 4), (-.6, .3, 1))], 5, 3, 2.4)
    m.sacs(l, [((16.6, -4, 0), 2.6), ((16.8, 0, 2), 2.2), ((16, 4, -2), 2)])
    m.whips(b, [((5, -8, 6.6), (.5, -.8, 1)), ((-5, -4, 7), (-.6, -.4, 1))], 5, 4, 2.8)
    for q in (-2.4, 0, 2.4):
        claw(l, (13 + q, 17.4, -2.4), (q * .1, 1, -.3), 4, 1.6)
    return m


@taken('warden', 2)
def warden2():
    m = Sculpt('warden', 2, [((0, -2, -4), 9), ((-12, 4, 0), 9), ((0, -20, -5), 7), ((6, 16, 0), 5)])
    m.pose('head', (0, 0, -2), (8, 0, 0)).pose('left_ribcage', (1, 0, 0), (0, -38, 0)).pose('right_ribcage', (-1, 0, 0), (0, 38, 0))
    b, h, r, l = m.on('body'), m.on('head'), m.on('right_arm'), m.on('left_arm')
    m.anim('left_ribcage', 'attack', 'y', -26).anim('right_ribcage', 'attack', 'y', 26)
    # the ribs are doors and something waits behind them
    b.child('inside', (0, 0, -4)).box(-7, -8, -.4, 14, 17, 1, maw)
    c = b.child('heart', (0, -1, -5)).anim('pulse', 'x', .1, .22)
    c.mid(6, 7, 3, m.raw).mid(4, 5, 1, core(m.lum), 0, (0, 0, -1.6))
    for x, g in ((-1, m.on('right_ribcage')), (1, m.on('left_ribcage'))):
        for k in range(5):
            spike(g, (x * .6, -8 + 4 * k, -4.4), (-x * .6, 0, -1), 5, 1.6)
        m.whips(b, [((x * 3.6, -5, -4.6), (x * .4, -.2, -1)), ((x * 3, 5, -4.6), (x * .3, .4, -1))], 6, 3, 2.2, attack=8)
    m.jaw(h, (0, -12, 0), 11, 7, m.pelt('head', .3), 24, thick=3, teeth_h=3, tongue=5)
    fang_row(h, (0, -13, -5.8), (0, 0, 0), 14, 4, 2)
    m.eyes(h, ((-4, -21, -5.8), (0, 0, -1), 4), ((4.4, -20, -5.8), (0, 0, -1), 3), ((0, -24, -5.8), (0, -.2, -1), 5), ((7, -25.6, -5), (.4, -.6, -1), 3))
    m.horns(h, (6, -25, 0), 9, 13, 2, 3)
    m.brawn('right_arm', grow=3, y0=.05, y1=.42)
    m.spine(r, [(-15, -9, 1), (-17, -2, 1), (-17, 6, 1)], 4, 7, 2.4, up=(-1, -.6, 0))
    for g, x in ((r, -1), (l, 1)):
        for q in (-2.6, 0, 2.6):
            claw(g, (x * 13 + q, 17, -2.4), (q * .1, 1, -.35), 7, 2, attack=6)
    m.spine(b, [(0, -9, 6), (0, -2, 7.4), (0, 8, 7)], 5, 8, 2.8, 8, up=(0, -.4, 1))
    m.whips(b, [((6, -8, 6.6), (.8, -1, .8)), ((-6, -8, 7), (-.8, -1, .8)), ((5, 3, 7), (.8, .1, 1))], 6, 4, 3.2)
    m.sacs(l, [((16.8, -5, 0), 3.2), ((17, 0, 2), 2.8), ((16, 5, -2), 2.4)])
    m.feet('right_leg', 'left_leg', length=6, w=2)
    return m


@taken('warden', 3)
def warden3():
    m = Sculpt('warden', 3, [((0, 0, 0), 16)])
    m.hide('head', 'left_ribcage', 'right_ribcage')
    m.pose('head', (0, -3, -6)).pose('body', (0, -2, -1), (14, 0, 0)).pose('right_arm', (-2, 0, -2), (0, 0, 8), (1.2, 1.05, 1.2)).pose('left_arm', (2, 0, -2), (0, 0, -8), (1.2, 1.05, 1.2))
    b, h, r, l = m.on('body'), m.on('head'), m.on('right_arm'), m.on('left_arm')
    # antlers of bone around a face that opens sideways
    limb(h, 'neck', [(0, -4, 6), (0, -11, 5), (0, -15, 2)], [11, 10], m.raw, joint=m.raw)
    h.child('throat', (0, -17, -1)).box(-3, -6, -1, 6, 12, 2, maw).mid(3, 6, 2, core(m.lum), 0, (0, 0, -1)).anim('pulse', 'x', .04, .2)
    for x in (-1, 1):
        q = h.child('half', (x * 3, -16, 1), (0, x * -30, x * 6)).anim('attack', 'y', x * -28).anim('sway', 'y', x * 4, .13).anim('aggro', 'y', x * -8)
        q.box(0 if x > 0 else -6, -8, -8, 6, 16, 9, m.pelt('head', .25)).box(-.8 if x > 0 else -.2, -7, -7.4, 1, 14, 8, maw)
        for k in range(6):
            spike(q, (0, -6.6 + 2.6 * k, -7.8), (-x, 0, -.7), 6, 1.9)
        m.eyes(q, ((x * 3, -3, -8), (x * .1, 0, -1), 4), ((x * 3.6, 2.4, -8), (x * .2, .1, -1), 3), ((x * 6, -5, -4), (x, -.2, -.4), 3))
        a = [(x * 4, -7, -2), (x * 11, -10, -1), (x * 16, -18, 0), (x * 15, -28, -2)]
        limb(q, 'antler', a, [4, 3.2, 2], bones(.12))
        for f, (dx, dy, dz) in ((1, (.2, -1, -.4)), (2, (-.6, -1, .2)), (2, (.9, -.6, -.3))):
            spike(q, a[f], (x * dx, dy, dz), 10 - 2 * f, 2)
    tentacle(h, (0, -16, -2), (0, .1, -1), 7, 4, 3.4, 1, (7, 6), 14, 0, m.dark, 'bone', attack=10)
    b.child('hole', (0, 0, -4.4)).box(-7, -8, -.4, 14, 17, 1, maw).mid(7, 9, 3, sac(m.lum, NECRO, 5), 0, (0, 0, -.6)).anim('pulse', 'x', .04, .2)
    m.chest(b, Zone_((-9, -9, -4.4), (9, 11, 7)), 5, .06, .85, 7, 2, heart=False, sway=4)
    for g, x, n in ((r, -1, 'right_arm'), (l, 1, 'left_arm')):
        m.brawn(n, grow=2.4, y0=.02, y1=.38)
        g.child('cuff', (x * 13, 8, 1)).mid(9, 9, 10, m.shell('left_arm', 4), .3)
        for y in (4, 9):
            spike(g, (x * 17, y, 1), (x, -.7, .1), 8, 2.6)
        for q in (-3, 0, 3):
            claw(g, (x * 13 + q, 17, -2.4), (q * .08, 1, -.35), 10, 2.6, attack=6)
    m.spine(b, [(0, -10, 5), (0, -3, 8.6), (0, 8, 8)], 6, 12, 3.6, 12, up=(0, -.4, 1), sides=6)
    m.whips(b, [((7, -8, 6.6), (.9, -1, .8)), ((-7, -8, 7), (-.9, -1, .8))], 7, 5, 4, attack=-8)
    m.feet('right_leg', 'left_leg', length=8, w=2.6)
    m.greaves('right_leg', 'left_leg', at=.3, spikes=7, size=1.0)
    return m


@taken('warden', 4)
def warden4():
    v = VIOLET
    m = Sculpt('warden', 4, [((0, 0, 0), 22)])
    m.hide('head', 'body')
    m.pose('body', (0, -8, 2), (20, 0, 0)).pose('head', (0, -4, -10), (-20, 0, 0))
    m.pose('right_arm', (-5, 2, -5), (-20, 0, 10), (1.5, 1.2, 1.5)).pose('left_arm', (5, 2, -5), (-20, 0, -10), (1.5, 1.2, 1.5))
    m.pose('right_leg', (-3, -4, 0), (0, 0, 0), (1.5, 1.32, 1.5)).pose('left_leg', (3, -4, 0), (0, 0, 0), (1.5, 1.32, 1.5))
    b, h, r, l = m.on('body'), m.on('head'), m.on('right_arm'), m.on('left_arm')
    b.child('trunk', (0, -1, 2)).mid(23, 18, 15, m.raw).mid(17, 25, 13, m.raw).mid(27, 11, 12, m.raw).anim('pulse', 'x', .012, .1)
    b.child('well', (0, 1, -6)).box(-7, -9, -.6, 14, 19, 2, maw).mid(8, 12, 3, sac(v, NECRO, 5), 0, (0, 0, -.8)).anim('pulse', 'x', .035, .2)
    m.chest(b, Zone_((-11, -11, -6), (11, 12, 9)), 6, .05, .88, 9, 2.6, heart=False, sway=4)
    m.whips(b, [((3, -4, -7), (.4, -.2, -1)), ((-3, -2, -7), (-.4, 0, -1)), ((2, 6, -7), (.3, .5, -1)), ((-3, 7, -7), (-.4, .5, -1))], 7, 4, 2.8, attack=8)
    # a skull under a cathedral of antlers
    limb(h, 'neck', [(0, -5, 6), (0, -12, 3), (0, -16, -2)], [13, 11], m.raw, joint=m.raw)
    s = m.skull(h, (0, -13, 0), 12, 11, 10, 5, turn=(10, 0, 0), eyes=4, teeth_h=4)
    m.eyes(s, ((0, -9, -10), (0, -.2, -1), 3), ((5.8, -5, -6), (1, 0, -.4), 3), ((-5.8, -5, -6), (-1, 0, -.4), 3))
    for x in (-1, 1):
        m.jaw(h, (x * 3, -12, -2), 5, 13, m.dark, 32, thick=3, teeth_h=4, turn=x * -14)
        a = [(x * 5, -9, -3), (x * 14, -13, -2), (x * 22, -23, 0), (x * 22, -36, -3), (x * 17, -46, -5)]
        limb(s, 'antler', a, [5.6, 4.6, 3.6, 2.2], bones(.1))
        for f, d, n in ((1, (.1, -1, -.3), 14), (1, (.5, -.4, -1), 9), (2, (-.7, -1, .1), 14), (2, (1, -.6, -.2), 11), (3, (-.8, -1, 0), 10), (3, (1, -.7, .1), 8)):
            spike(s, a[f], (x * d[0], d[1], d[2]), n, 2.8)
        limb(s, 'antler', [(x * 3, -10, 0), (x * 6, -20, 4), (x * 5, -31, 3)], [3.6, 2.2], bones(.1))
        plate(b, (x * 12, -12, 1), (0, 0, x * 22), 13, 4, 14, .3, glow_mat=v)
        for k in range(3):
            spike(b, (x * (9 + 3.4 * k), -13 + k * 1.4, -1 + 2 * k), (x * (.3 + .35 * k), -1, .1), 15 - 2 * k, 4)
        g, n = (r, 'right_arm') if x < 0 else (l, 'left_arm')
        m.brawn(n, grow=2.4, y0=.02, y1=.4)
        g.child('cuff', (x * 13, 8, 1)).mid(9, 12, 10, m.shell('left_arm', 4), .3)
        for y in (3, 8, 13):
            spike(g, (x * 17, y, 1), (x, -.8, .1), 10, 3)
        for q in (-3, 0, 3):
            claw(g, (x * 13 + q, 17, -2.4), (q * .08, 1, -.4), 11, 2.8, attack=6)
        m.scythe(b, (x * 10, 4, -4), 13, 8, 20, 16, 5)
        for k in range(4):
            horn(b, (x * (10 - k), -8 + 5.4 * k, 8), (x * .8, -.7 + .2 * k, 1), 15 - 2 * k, 4.6, 14, 6, 6)
        egg(b, (x * 7, 11, 6), 4, x, v)
    m.spine(b, [(0, -13, 4), (0, -6, 10), (0, 3, 10.4), (0, 12, 8)], 7, 18, 5, 16, up=(0, -.4, 1), sides=9, thick=4)
    m.feet('right_leg', 'left_leg', length=8, w=2.8)
    m.greaves('right_leg', 'left_leg', at=.3, spikes=9, size=1.0)
    return m
