"""Things that were built, things that crawl and things that are mostly jelly."""
from anatomy import *  # noqa: F401,F403
from taken import taken
from taken.flyers import coal  # noqa: F401

SNOW = Mat('#6f8fb4 #9db9d6 #c6dbee #e4f0fa #f7fcff #ffffff', base=.66, noise=.14)
BARK = Mat('#1b1614 #2f2723 #473b35 #63544b #857367', base=.5, noise=.24)
RESIN = Mat('#7a2404 #b84a0a #f0801c #ffb04a #ffe2a0', base=.6, noise=.14)
COPPER = Mat('#5a2415 #8c3c24 #bd5f3c #e0835a #f7ad85 #ffd9bd', base=.55, noise=.16)
RUST = Mat('#123f38 #1f6455 #35917a #5cbd9c #98e2c2', base=.5, noise=.22)
SLIME = Mat('#1d4a14 #2f7a22 #4fae38 #7bd65c #b6f59a #e6ffd8', base=.6, noise=.14)
LAVA = Mat('#2a0d08 #4a160c #7a2410 #b83c12 #f07a1c #ffc858', base=.35, noise=.24)
SULFUR = Mat('#5e5208 #94830f #ccb922 #eee052 #fbf79a #fffee0', base=.58, noise=.16)
STONE = Mat('#2b2b30 #45454c #65656d #888891 #adadb5', base=.5, noise=.2)
PURPUR = Mat('#3c2440 #5e3b63 #855a8a #ab80ae #d2aed2 #f0daf0', base=.55, noise=.16)
VOID_ = Mat('#0e0716 #1b0f2a #2d1a42 #472b63 #6c4590', base=.45, noise=.2)


WALL = {id(SLIME): Mat('#123410 #1d4a14 #2a6a1e #3c8a2c', base=.5, noise=.15), id(SULFUR): Mat('#4a3f06 #6e5f0a #94830f #b8a41a', base=.5, noise=.15)}


def jelly(mat=SLIME, k=6):
    return sac(mat, WALL.get(id(mat), NECRO), k)


def snow(wound=.12):
    return hide(SNOW, wound)


# ================================================================ snow golem: three mouths rolled into one
def snowball(m, b, at, r, mouth=0, to=(0, 0, -1), phase=0, teeth_=None):
    q = b.child('snowball', at).anim('sway', 'z', 3, .07, phase)
    a = int(round(r * 2))
    k = max(1, int(round(r * .3)))
    q.mid(a, a - 2 * k, a - 2 * k, snow()).mid(a - 2 * k, a, a - 2 * k, snow()).mid(a - 2 * k, a - 2 * k, a, snow()).mid(a - k, a - k, a - k, snow())
    if mouth:
        m.gape(q, V(*unit(V(*to))) * (r - .4), r * 1.35, r * .8, to, n=max(4, int(r * .9)), fang=max(2, r * .36), core_mat=m.lum, tongue=4 if r > 6 else 0, lip=max(1, r * .16))
    return q


def branch(m, b, P, w, twigs=4, leaf=0, phase=0, swing=-30):
    """An arm that is a dead branch."""
    skin = lambda i, n: (hide(BARK, .12), hide(BARK, .2), bones(.2)(0, 1))[min(i, 2)]
    limb(b, 'branch', P, [w, w * .8, w * .6], skin, joint=m.raw, hinge=[('attack', 'x', swing), ('sway', 'z', 4, .08, phase), ('walk', 'x', 12, .6662, phase)])
    e, d = V(*P[-1]), unit(V(*P[-1]) - V(*P[-2]))
    for i in range(twigs):
        t = (i - (twigs - 1) / 2)
        v = unit(d + V(t * .34, -.12 * abs(t), -.2))
        limb(b, 'twig', [e, e + v * w * 2.2, e + v * w * 4 + V(0, w * .8, 0)], [w * .5, w * .34], hide(BARK, .1), hinge=[('attack', 'x', swing * .4), ('sway', 'x', 5, .12, phase + i)])


@taken('snow_golem', 1)
def snow1():
    m = Sculpt('snow_golem', 1, [((2, 7, -4), 3.4), ((-2, 17, -5), 4), ((3, 0, -2), 2.4)])
    u, lo = m.on('upper_body'), m.on('lower_body')
    m.gape(u, (0, 8, -4.4), 6, 2.6, n=5, fang=2, core_mat=m.lum, lip=1)
    m.eyes(lo, ((2.4, 16, -5.5), (.1, 0, -1), 3), ((-3, 19, -5.5), (-.1, 0, -1), 2))
    for i in range(3):
        spike(u, (-2.6 + 2.6 * i, 4, 2.6), ((i - 1) * .3, -1, .7), 5 - abs(i - 1), 1.4)
    for x in SIDES:
        a = 'left_arm' if x > 0 else 'right_arm'
        for i in range(3):
            limb(m.on(a), 'twig', [(x * 9.6, 14, 0), (x * (11 + i * .6), 17 - i, (i - 1) * 2)], [1], hide(BARK, .1), hinge=[('sway', 'z', 6, .12, i)])
    return m


@taken('snow_golem', 2)
def snow2():
    m = Sculpt('snow_golem', 2, [((2, 7, -4), 5), ((-2, 17, -5), 6), ((3, 0, -2), 3)])
    m.pose('head', (1, -2, -1), (6, 0, 10))
    u, lo, r = m.on('upper_body'), m.on('lower_body'), m.on('')
    m.gape(u, (0, 8, -4.4), 8, 5, n=6, fang=3, core_mat=m.lum, lip=1.6, tongue=4)
    m.gape(lo, (0, 18, -5.4), 10, 4, n=7, fang=3.4, core_mat=m.lum, lip=1.6)
    m.eyes(lo, ((4, 13.8, -5), (.2, -.1, -1), 3), ((-4, 13.8, -5), (-.2, -.1, -1), 2))
    m.neck(r, [(0, 5, 0), (1, 0, -1)], 4, 3, m.raw, 2)
    for x in SIDES:
        branch(m, u, [(x * 4, 5, 0), (x * 10, 2, 1), (x * 13, 9, -5)], 1.8, 4, phase=x)
        limb(r, 'root', [(x * 4, 21, 1), (x * 9, 20, 2), (x * 11, 24, -1)], [2, 1.4], hide(BARK, .2), joint=m.raw, hinge=[('walk', 'x', 16, .6662, x)])
        m.eyes(u, ((x * 4.4, 6, -2), (x, 0, -.4), 2))
    for i in range(5):
        spike(u, (-3.4 + 1.7 * i, 4, 3), ((i - 2) * .2, -1, .8), 7 - abs(i - 2), 1.7)
    return m


@taken('snow_golem', 3)
def snow3():
    m = Sculpt('snow_golem', 3)
    m.hide('upper_body', 'lower_body', 'left_arm', 'right_arm')
    m.pose('head', (3, -19, -5), (10, -8, 12), 1.25)
    r = m.on('')
    # it kept rolling
    snowball(m, r, (0, 15, 1), 9, 1, (0, -.05, -1), 0)
    snowball(m, r, (-2, 1, 0), 7, 1, (.2, 0, -1), 1)
    snowball(m, r, (2, -10, -2), 5.4, 1, (-.15, .05, -1), 2)
    m.eyes(r, ((4.4, 9.6, -7), (.2, -.2, -1), 3), ((-6, 11, -6), (-.4, -.2, -1), 3), ((-8.4, 0, -2.6), (-1, 0, -.4), 3), ((4.4, -1.4, -5.6), (.4, 0, -1), 2))
    for x in SIDES:
        branch(m, r, [(x * 5, -1, 0), (x * 15, -8, 2), (x * 20, 3, -8)], 2.6, 5, phase=x)
        branch(m, r, [(x * 7, 11, 0), (x * 15, 9, -3), (x * 17, 20, -10)], 2.2, 4, phase=x + 2)
        limb(r, 'antler', [(2 + x * 2, -14, 0), (2 + x * 7, -22, 3), (2 + x * 6, -30, 1)], [2, 1.3], hide(BARK, .12), sway=2)
        limb(r, 'antler', [(2 + x * 6, -21, 3), (2 + x * 11, -25, 2)], [1.4], hide(BARK, .12), sway=2)
    for i in range(5):
        limb(r, 'rib', [(-7 + 3.4 * i, 4 + i % 2, 6), (-9 + 4.4 * i, -4, 11), (-8 + 4 * i, -12 + abs(i - 2) * 2, 10)], [1.8, 1.1], bones(.12))
    q = r.child('caught', (7, 13, -4), (0, -50, 20))
    m.skull(q, (0, 2, 1), 5, 5, 5, 0, crown=False, eyes=2, teeth_h=1)
    return m


@taken('snow_golem', 4)
def snow4():
    m = Sculpt('snow_golem', 4)
    m.hide('upper_body', 'lower_body', 'left_arm', 'right_arm')
    m.pose('head', (0, -49, -14), (8, 0, 0), 2.5)
    r, v = m.on(''), VIOLET
    # an avalanche with a face on top
    snowball(m, r, (0, 4, 4), 20, 0)
    m.gape(r, (0, 5, -15.4), 30, 19, n=11, fang=9, core_mat=v, lip=4, tongue=9)
    snowball(m, r, (0, -23, 3), 14, 1, (0, .05, -1), 1)
    snowball(m, r, (-20, 13, 7), 10, 1, (-.4, -.1, -1), 2)
    snowball(m, r, (21, 14, 5), 9, 1, (.4, -.1, -1), 3)
    m.neck(r, [(0, -33, 1), (0, -42, -6), (0, -47, -12)], 10, 8, m.raw, 3)
    for x in SIDES:
        branch(m, r, [(x * 11, -27, 2), (x * 31, -42, 6), (x * 40, -14, -15)], 6, 6, phase=x)
        branch(m, r, [(x * 16, -7, 0), (x * 33, -13, -6), (x * 35, 9, -23)], 5, 5, phase=x + 2)
        for k in range(2):
            P = [V(x * (4 + 4 * k), -36, 6), V(x * (13 + 9 * k), -51 + 6 * k, 12), V(x * (15 + 12 * k), -70 + 15 * k, 8), V(x * (11 + 12 * k), -84 + 20 * k, 2)]
            limb(r, 'antler', P, [4.6, 3.6, 2.2], hide(BARK, .1), sway=1.5)
            for j in (1, 2):
                limb(r, 'antler', [P[j], P[j] + V(x * 8, -6, -3), P[j] + V(x * 11, -14, -5)], [2.6, 1.7], hide(BARK, .1), sway=2)
        m.eyes(r, ((x * 12, -11, -10), (x * .3, -.2, -1), 6), ((x * 18, -2, -8), (x * .7, 0, -1), 5), ((x * 9, -31, -9), (x * .4, -.2, -1), 4))
    # whoever stood in the way
    for i, (x, y, z, t) in enumerate(((17, -9, 5, 70), (-17, -8, 9, -80), (12, 14, -13, 20), (-13, 17, -12, -24), (3, -34, 13, 170), (-10, -20, 14, 200))):
        q = r.child('caught', (x, y, z), (0, -t, x)).anim('sway', 'z', 4, .06, i)
        m.skull(q, (0, 3, -1), 7, 7, 7, 0, crown=False, eyes=3)
        m.jaw(q, (0, 3.2, -3), 5, 6, bones(.2)(0, 1), 34, thick=1, teeth_h=1)
        m.arm(q, (4, 4, 0), (9, 0, -5), (7, -4, -10), 2, 4, 4, bones(.2)(0, 1), -10, i)
    for i in range(7):
        limb(r, 'rib', [(-13 + 4.4 * i, -10, 18), (-17 + 5.6 * i, -29, 27), (-15 + 5 * i, -46 + abs(i - 3) * 4, 24)], [4, 2.6], bones(.1))
    for i in range(12):
        a = 2 * PI * i / 12
        spike(r, (np.sin(a) * 18, 20, 4 + np.cos(a) * 18), (np.sin(a), -.35, np.cos(a)), 13 - 3 * (i % 2), 4)
    return m


# ================================================================ copper golem: somebody keeps winding it
def patina(k=.3, wound=.08):
    def paint(f):
        f.fill(COPPER, bias=np.where(f.edge == 0, .12, 0))
        n = f.noise(f.P, 5, 41)
        f.fill(RUST, n > 1 - 2 * k)
        f.fill(FLESH, f.noise(f.P, 4, 43) > 1 - 2 * wound)
    return paint


def gear(b, at, r, w, axis='z', speed=.06, n=8, tilt=(0, 0, 0), eye_=0, m=None):
    """A cog. It turns about the axis that `tilt` leaves it."""
    q = b.child('gear', at, tilt).spin('z', speed)
    a = max(2, int(round(r * 1.5)))
    for t in (0, 45):
        q.child('disc', (0, 0, 0), (0, 0, t)).mid(a, a, max(1, int(w)), patina(.2))
    for i in range(n):
        t = 360 * i / n
        q.child('tooth', (np.sin(np.radians(t)) * r, -np.cos(np.radians(t)) * r, 0), (0, 0, t)).mid(max(1, int(r * .42)), max(1, int(r * .46)), max(1, int(w)), patina(.3))
    if eye_:
        eye(q, (0, 0, -w / 2), (0, 0, -1), eye_)
    else:
        q.child('hub', (0, 0, 0)).mid(max(1, int(r * .5)), max(1, int(r * .5)), int(w) + 1, bone(0, 1, .2))
    return q


CG = ('body/left_arm', 'body/right_arm', 'left_leg', 'right_leg')


@taken('copper_golem', 1)
def cgolem1():
    m = Sculpt('copper_golem', 1, [((2, -15, -5), 3), ((-2, -8, -3), 2.6), ((5, -6, 0), 2)])
    b, h = m.on('body'), m.on('body/head')
    gear(b, (2, -8, -3.4), 2, 1, speed=.05)
    m.eyes(h, ((2.4, -13, -5), (.1, 0, -1), 3))
    m.neck(h, [(0, -20, 0), (0, -24, 0)], 1.4, 1.2, m.raw, 2)
    star(h, (0, -26, 0), 1.6, m.lum, 'y', .1)
    fang_row(h, (0, -10.6, -5.1), (0, 0, 0), 5, 1, 1)
    for x in SIDES:
        g = m.on('body/left_arm' if x > 0 else 'body/right_arm')
        for i in range(3):
            claw(g, (x * 5.6 + (i - 1) * 1.2, -2.4, -1), ((i - 1) * .2, 1, -.4), 3, 1)
    return m


@taken('copper_golem', 2)
def cgolem2():
    m = Sculpt('copper_golem', 2, [((2, -15, -5), 4), ((-2, -8, -3), 4), ((5, -6, 0), 3)])
    m.pose('body/head', (0, -2, 0))
    b, h = m.on('body'), m.on('body/head')
    m.neck(b, [(0, -10, 0), (0, -14, 0)], 4, 4, m.raw, 2)
    m.jaw(h, (0, -11, -1), 8, 6, patina(), 30, teeth_h=2, tongue=4)
    fang_row(h, (0, -11.6, -5.1), (0, 0, 0), 8, 2, 1)
    m.eyes(h, ((2.4, -15, -5), (.1, 0, -1), 3), ((-2.4, -15, -5), (-.1, 0, -1), 3))
    gear(b, (3.4, -9, -3.6), 2.6, 1, speed=.06)
    gear(b, (-1.4, -6, -3.8), 2, 1, speed=-.08, n=6)
    b.child('core', (0, -8, -1)).anim('pulse', 'x', .1, .24).mid(3, 3, 5, core(m.lum))
    # the key in its back has not stopped
    k = b.child('key', (0, -8, 3)).spin('z', .09)
    k.box(-.5, -.5, 0, 1, 1, 4, patina(.1)).box(-3, -1.5, 3, 6, 3, 1, patina(.2))
    for x in SIDES:
        g = m.on('body/left_arm' if x > 0 else 'body/right_arm')
        spike(g, (x * 6.6, -11, 0), (x, -1, 0), 4, 1.4)
        for i in range(3):
            claw(g, (x * 5.6 + (i - 1) * 1.4, -2.4, -1), ((i - 1) * .2, 1, -.4), 4, 1.3)
        lamp(m, h, [(x * 3, -20, 0), (x * 5, -24, 0), (x * 6, -26, -2)], 1.1, 2, m.lum)
    return m


@taken('copper_golem', 3)
def cgolem3():
    m = Sculpt('copper_golem', 3)
    m.hide('body', 'body/head', *CG)
    r = m.on('')
    pat = patina(.3)
    # a furnace that walks
    b = r.child('trunk', (0, -17, 0)).anim('sway', 'z', 2, .1)
    b.mid(13, 11, 11, pat).mid(15, 3, 13, patina(.1), 0, (0, -5, 0)).mid(15, 3, 13, patina(.1), 0, (0, 5, 0))
    m.gape(b, (0, 0, -5.6), 10, 6, n=6, fang=3, core_mat=RESIN, lip=1.6, tongue=0)
    gear(b, (7.4, -1, 0), 4, 1.6, speed=.05, tilt=(0, 90, 0))
    gear(b, (-7.4, 1, 0), 4, 1.6, speed=.05, tilt=(0, 90, 0))
    gear(b, (0, -1, 7), 5, 1.6, speed=.04, n=10)
    h = r.child('top', (0, -24, 0)).anim('sway', 'y', 12, .05).anim('attack', 'x', -14)
    limb(h, 'neck', [(0, 1, 0), (0, -4, 0)], [5], m.raw)
    h.child('dome', (0, -8, 0)).mid(10, 8, 9, pat).mid(8, 10, 7, pat)
    h.child('nose', (0, -6, -6)).mid(2, 3, 3, patina(0))
    m.eyes(h, ((-2.6, -9, -4.6), (-.1, 0, -1), 4), ((2.6, -9, -4.6), (.1, 0, -1), 4))
    m.jaw(h, (0, -4, 0), 9, 7, pat, 26, teeth_h=2)
    limb(h, 'rod', [(0, -13, 0), (0, -20, 0)], [2], patina(.1))
    star(h, (0, -23, 0), 3, m.lum, 'y', .12)
    for x in SIDES:
        P = [(x * 6, -20, 0), (x * 13, -18, 0), (x * 12, -8, -5)]
        e = limb(r, 'arm', P, [3.4, 3], pat, joint=m.raw, hinge=[('attack', 'x', -56), ('sway', 'x', 4, .1, x), ('walk', 'x', 14, .6662, x * PI / 2)])
        if x > 0:
            q = e[-1].child('drill', *seen(e[-1], r, V(*P[2]) + V(0, .4, -.4), aim((0, .4, -1)))).spin('y', .25)
            for i in range(4):
                a = 6 - i * 1.6
                q.child('bit', (0, i * 2.6, 0), (0, 30 * i, 0)).box(-a / 2, 0, -a / 2, a, 3, a, patina(.1) if i % 2 else bone(0, 1, .1))
        else:
            pincer_ = e[-1].child('grip', *seen(e[-1], r, P[2]))
            for s in (-1, 0, 1):
                claw(pincer_, (s * 1.8, 1, -.6), (s * .4, 1, -.5), 6, 1.8)
        for z, w in ((-4, -1), (4, 1)):
            m.stilt(r, (x * 4, -12, z), 6, 5, (x * 10, 0, z * 2.4), 2.4, x + w, 18)
    return m


@taken('copper_golem', 4)
def cgolem4():
    m = Sculpt('copper_golem', 4)
    m.hide('body', 'body/head', *CG)
    r, v = m.on(''), VIOLET
    pat = patina(.28)
    # a clock tower that counts down to something
    b = r.child('trunk', (0, -31, 0)).anim('sway', 'z', 1.4, .08)
    b.mid(22, 20, 18, pat).mid(26, 4, 22, patina(.1), 0, (0, -10, 0)).mid(26, 4, 22, patina(.1), 0, (0, 9, 0))
    for x in SIDES:
        limb(b, 'pillar', [(x * 11, 9, -9), (x * 11, -10, -9)], [3], patina(.1))
    b.child('works', (0, 0, -8)).mid(16, 14, 3, maw)
    b.child('core', (0, 0, -8)).anim('pulse', 'x', .06, .2).mid(8, 8, 4, core(v))
    gear(b, (-4, -3, -10.4), 5.4, 1.6, speed=.03, n=10, eye_=4)
    gear(b, (5, 2.4, -10.8), 4, 1.6, speed=-.042, n=8)
    gear(b, (-2, 6, -11), 2.6, 1.4, speed=.06, n=6)
    for x in SIDES:
        for i in range(4):
            limb(b, 'rib', [(x * 11, -7 + 4.6 * i, -6), (x * 12, -6 + 4.6 * i, -13), (x * 5, -5 + 4.6 * i, -16)], [2, 1.4], bones(.1), hinge=[('sway', 'y', x * 5, .09, i), ('attack', 'y', x * -22)])
        gear(b, (x * 14, 1, 1), 8, 2.4, speed=.03 * x, n=10, tilt=(0, 90, 0))
        gear(b, (x * 14.4, -9, 9), 4.4, 2, speed=-.055 * x, n=8, tilt=(0, 90, 0))
    gear(b, (0, -2, 13), 11, 2.6, speed=.02, n=14)
    k = b.child('key', (0, -2, 14)).spin('z', .05)
    k.box(-1.5, -1.5, 0, 3, 3, 9, patina(.1)).box(-9, -4, 7, 18, 8, 2, patina(.2)).box(-6, -2, 6.8, 12, 4, 3, maw)
    h = r.child('top', (0, -43, -2)).anim('sway', 'y', 14, .04).anim('attack', 'x', -14)
    m.neck(h, [(0, 2, 1), (0, -4, 1), (0, -8, 0)], 8, 7, m.raw, 2)
    h.child('dome', (0, -16, 0)).mid(18, 13, 16, pat).mid(15, 17, 13, pat)
    h.child('nose', (0, -12, -9.6)).mid(3, 6, 4, patina(0))
    m.eyes(h, ((-4.6, -17, -8), (-.1, 0, -1), 6), ((4.6, -17, -8), (.1, 0, -1), 6), ((0, -22.6, -7), (0, -.2, -1), 4))
    m.jaw(h, (0, -8.6, 0), 16, 11, pat, 28, teeth_h=4, tongue=6)
    fang_row(h, (0, -9.4, -8.1), (0, 0, 0), 15, 3, 2)
    limb(h, 'rod', [(0, -24, 0), (0, -39, 0)], [3], patina(.1))
    star(h, (0, -43, 0), 5, v, 'y', .1)
    ring(h, (0, -34, 0), 9, 12, 1.4, patina(.1), (90, 0, 0), .04, lambda p, i, a, o: spike(p, a, tuple(o), 5, 1.6) if i % 2 else None)
    for x in SIDES:
        limb(h, 'horn', [(x * 7, -22, 0), (x * 15, -28, 1), (x * 16, -40, -2)], [3.6, 2.2], pat)
        P = [(x * 12, -38, 0), (x * 26, -36, -1), (x * 24, -17, -11)]
        e = limb(r, 'arm', P, [6.4, 5.6], pat, joint=m.raw, hinge=[('attack', 'x', -56), ('sway', 'x', 3, .09, x), ('walk', 'x', 12, .6662, x * PI / 2)])
        T = V(*P[2]) - V(*P[0])
        if x > 0:
            q = e[0].child('drill', T + V(0, 2, -2), aim((0, .3, -1))).spin('y', .2)
            for i in range(6):
                a = 12 - i * 2
                q.child('bit', (0, i * 3.6, 0), (0, 30 * i, 0)).box(-a / 2, 0, -a / 2, a, 4, a, patina(.1) if i % 2 else bone(0, 1, .1))
        else:
            q = e[0].child('grip', T)
            q.mid(8, 6, 8, pat)
            for s in (-1, 0, 1, 2):
                claw(q, ((s - .5) * 3, 2, -2), ((s - .5) * .24, 1, -.6), 11, 3)
        P = [(x * 10, -28, -5), (x * 19, -23, -12), (x * 12, -20, -22)]
        m.arm(r, *P, 3.6, 4, 7, m.raw, -36, x)
        for i, z in enumerate((-9, 1, 11)):
            m.stilt(r, (x * 8, -20, z * .7), 13 + 3 * (i == 1), 9, (x * (21 + 5 * (i == 1)), 0, z * 2.1), 4.2, x + i * 1.7, 15)
    return m


# ================================================================ creaking: the forest got up
CR = ('root/upper_body/body', 'root/upper_body/head', 'root/upper_body/left_arm', 'root/upper_body/right_arm', 'root/left_leg', 'root/right_leg')


def wood(k=.12):
    def paint(f):
        f.fill(BARK, bias=np.where(f.noise(f.P * V(1, .25, 1), 2.4, 51) > .55, .16, -.04))
        n = f.noise(f.P, 5, 52)
        f.fill(FLESH, n > 1 - 2 * k)
        f.fill(RESIN, np.abs(f.noise(f.P, 5, 53)) < .035)
    return paint


def fruit(m, b, at, l, s, phase=0):
    """An eye that hangs from a branch."""
    q = b.child('stem', at).anim('sway', 'z', 9, .08, phase).anim('sway', 'x', 7, .06, phase)
    q.box(-.5, 0, -.5, 1, int(l), 1, m.dark)
    e = q.child('fruit', (0, int(l) + s * .5, 0))
    e.mid(int(s), int(s), int(s), hide(RESIN, .3))
    eye(e, (0, 0, -s * .5), (0, 0, -1), max(2, int(s * .8)), RESIN)


def antler(b, P, w, skin, tines=2, up=8, out=1):
    P = [V(*p) for p in P]
    limb(b, 'antler', P, [w * (1 - .22 * i) for i in range(len(P) - 1)], skin, sway=1.5)
    for i in range(1, len(P) - 1):
        for j in range(tines):
            d = V(out * (.7 - .9 * j), -1, -.4 + .5 * j)
            limb(b, 'tine', [P[i], P[i] + unit(d) * up * .5 + V(out * up * .2, 0, 0), P[i] + unit(d) * up * (1.1 - .15 * i)], [w * .6, w * .36], skin, sway=2)


@taken('creaking', 1)
def creaking1():
    m = Sculpt('creaking', 1, [((-3, -10, -3), 3), ((0, 1, -2), 4), ((6, 4, 0), 3)])
    b, h = m.on(CR[0]), m.on(CR[1])
    m.eyes(h, ((-6, -13, -3), (0, 0, -1), 3), ((-2, -9, -3), (0, 0, -1), 2), iris=RESIN)
    m.eyes(b, ((2, -3, -2), (0, 0, -1), 3), ((-3, 2, -2), (0, 0, -1), 2), iris=RESIN)
    antler(h, [(1, -17, 0), (6, -21, 1), (8, -26, 0)], 1.4, wood(), 1, 4, 1)
    b.child('sap', (1, 3, -2)).mid(2, 5, 1, core(RESIN))
    for x, a in ((1, CR[2]), (-1, CR[3])):
        z = m.zone(a)
        for i in range(3):
            limb(m.on(a), 'twig', [z((i - 1) * .5, .96, 0), z((i - 1) * 1.4, 1.14, -1.6)], [1], wood(), hinge=[('sway', 'x', 5, .1, i)])
    return m


@taken('creaking', 2)
def creaking2():
    m = Sculpt('creaking', 2, [((-3, -10, -3), 5), ((0, 1, -2), 6), ((6, 4, 0), 4)])
    m.pose(CR[1], (2, -2, -1), (6, 0, 0))
    b, h = m.on(CR[0]), m.on(CR[1])
    m.jaw(h, (-3, -5.6, 0), 7, 6, wood(), 36, teeth_h=2)
    fang_row(h, (-3, -6, -3.1), (0, 0, 0), 7, 2, 1)
    m.eyes(h, ((-6, -13, -3), (0, 0, -1), 3), ((-1.4, -11, -3), (0, 0, -1), 3), ((-4, -17, -3), (0, 0, -1), 2), iris=RESIN)
    antler(h, [(1, -17, 0), (7, -23, 1), (10, -31, 0), (7, -37, -2)], 1.9, wood(), 2, 6, 1)
    antler(h, [(-8, -17, 0), (-14, -22, 1), (-17, -30, 0), (-14, -35, -2)], 1.9, wood(), 2, 6, -1)
    # the heart is in there, still ticking
    b.child('hollow', (-1, 1, -2)).mid(6, 10, 1, maw)
    b.child('heart', (-1, 1, -2)).anim('pulse', 'x', .12, .2).mid(4, 5, 3, core(RESIN)).mid(5, 3, 2, hide(RESIN, .3))
    for i in range(4):
        for x in SIDES:
            limb(b, 'rib', [(-1 + x * 4, -4 + 3 * i, 0), (-1 + x * 4.4, -3 + 3 * i, -4), (-1 + x * 1, -2 + 3 * i, -5)], [1.3, 1], wood(.04), hinge=[('sway', 'y', x * 5, .1, i)])
    for x, a in ((1, CR[2]), (-1, CR[3])):
        z = m.zone(a)
        for i in range(4):
            k = i - 1.5
            limb(m.on(a), 'twig', [z(k * .5, .94, 0), z(k * 1.5, 1.12, -1.4), z(k * 1.7, 1.3, -4)], [1.3, .9], wood(), hinge=[('attack', 'x', -12), ('sway', 'x', 5, .1, i)])
        spike(m.on(a), z(x, .05, 0), (x, -1, .2), 6, 1.6)
    fruit(m, h, (12, -28, 0), 4, 3, 0)
    fruit(m, h, (-17, -27, 0), 5, 3, 1)
    return m


@taken('creaking', 3)
def creaking3():
    m = Sculpt('creaking', 3)
    m.hide(*CR)
    r = m.on('')
    b, h = m.on('root/upper_body'), m.on(CR[1])
    m.pose(CR[1], (0, 0, 0))
    w = wood(.1)
    # half a stag, half the tree it was hiding behind
    limb(b, 'trunk', [(0, 10, 2), (1, 0, 3), (0, -11, 0), (0, -18, -4)], [9, 10, 7], w, joint=m.raw)
    for i in range(6):
        a = i * 1.05
        limb(b, 'bark', [(np.sin(a) * 5, 11, 2 + np.cos(a) * 5), (np.sin(a + .4) * 5.6, -1, 3 + np.cos(a + .4) * 5.6), (np.sin(a + .8) * 4, -13, np.cos(a + .8) * 4)], [2.2, 1.7], hide(BARK, .2))
    m.gape(b, (0, -2, -3), 11, 7, roll=90, n=7, fang=3.6, core_mat=RESIN, lip=2)
    s = m.skull(h, (0, -18, -2), 8, 8, 8, 8, turn=(12, 0, 0), eyes=3)
    m.jaw(h, (0, -17.4, -4), 6, 12, w, 26, teeth_h=2, tongue=5)
    m.eyes(h, ((-2, -26.4, -6), (-.1, -.4, -1), 2), ((2, -26.4, -6), (.1, -.4, -1), 2), iris=RESIN)
    for x in SIDES:
        antler(h, [(x * 3, -26, -2), (x * 10, -32, 1), (x * 17, -42, 1), (x * 14, -53, -3)], 2.8, w, 2, 10, x)
        for i, (px, py) in enumerate(((10, -32), (17, -42), (20, -47))):
            fruit(m, h, (x * px, py, 1), 5 + 2 * i, 3.4, i + x)
        P = [(x * 5, -10, 0), (x * 14, -14, 3), (x * 17, 2, -6)]
        limb(b, 'arm', P, [3.6, 2.8], w, joint=m.raw, hinge=[('attack', 'x', -50), ('sway', 'x', 4, .08, x), ('walk', 'x', 14, .6662, x * PI / 2)])
        for i in range(5):
            k = i - 2
            limb(b, 'twig', [P[2], V(*P[2]) + V(k * 1.7, 5, -2), V(*P[2]) + V(k * 2.2, 11, -6)], [1.7, 1.1], w if i % 2 else bones(.1), hinge=[('sway', 'x', 5, .1, i)])
        l = CR[4] if x > 0 else CR[5]
        q = m.on(l)
        limb(q, 'leg', [(x * 3, 8, 2), (x * 7, 13, -4), (x * 6, 19, 3), (x * 7, 23, -1)], [4.4, 3.4, 2.6], w, joint=m.raw)
        for i in range(4):
            a = np.radians(-60 + 40 * i)
            limb(q, 'root', [(x * 7, 22, -1), (x * 7 + np.sin(a) * 4, 23, -1 - np.cos(a) * 4), (x * 7 + np.sin(a) * 8, 24, -1 - np.cos(a) * 8)], [1.8, 1.1], w)
    return m


@taken('creaking', 4)
def creaking4():
    m = Sculpt('creaking', 4)
    m.hide(*CR)
    b, h, v = m.on('root/upper_body'), m.on(CR[1]), VIOLET
    w = wood(.1)
    limb(b, 'trunk', [(0, 4, 6), (2, -12, 10), (0, -31, 6), (0, -46, -3)], [19, 21, 15], w, joint=m.raw)
    for i in range(9):
        a = i * .7
        limb(b, 'bark', [(np.sin(a) * 10, 7, 6 + np.cos(a) * 10), (np.sin(a + .4) * 12, -13, 10 + np.cos(a + .4) * 12), (np.sin(a + .8) * 8.6, -37, 3 + np.cos(a + .8) * 8.6)], [4, 3], hide(BARK, .2))
    # everyone who went in the woods
    m.gape(b, (0, -17, -3), 25, 14, roll=90, n=10, fang=7, core_mat=RESIN, lip=3.4)
    b.child('heart', (0, -17, 0)).anim('pulse', 'x', .06, .16).mid(9, 13, 8, core(RESIN)).mid(12, 8, 7, hide(RESIN, .3))
    face = hide(BARK, .3)
    for i, (x, y, z, t) in enumerate(((12, -24, 3, 52), (-12, -21, 4, -56), (12, -6, 4, 50), (-12, -4, 4, -48), (0, -36, -5, 4))):
        wail(b, (x, y, z), (np.sin(np.radians(t)), 0, -np.cos(np.radians(t))), 8, face, i)
    s = m.skull(h, (0, -44, -3), 14, 14, 14, 15, turn=(14, 0, 0), eyes=5, teeth_h=4)
    m.jaw(h, (0, -43, -7), 11, 21, w, 28, teeth_h=4, tongue=8)
    m.eyes(h, ((-3.6, -59, -10), (-.1, -.4, -1), 4), ((3.6, -59, -10), (.1, -.4, -1), 4), ((0, -62, -8), (0, -.6, -1), 3), iris=RESIN)
    for x in SIDES:
        A = [(x * 5, -58, -3), (x * 17, -68, 3), (x * 32, -82, 5), (x * 38, -101, 0), (x * 31, -116, -8)]
        antler(h, A, 5.6, w, 2, 19, x)
        B = [(x * 4, -60, 1), (x * 11, -76, 9), (x * 14, -94, 11), (x * 9, -108, 6)]
        antler(h, B, 4.4, w, 2, 13, x)
        for i, (px, py, pz, l) in enumerate(((17, -68, 3, 9), (25, -75, 4, 15), (32, -82, 5, 10), (41, -88, 3, 16), (38, -100, 0, 8), (14, -92, 11, 9))):
            fruit(m, h, (x * px, py, pz), l, 6 - (i % 3), i + x)
        for k, (P, wd, n) in enumerate((([(x * 9, -33, 4), (x * 31, -43, 9), (x * 40, -13, -13)], 7.4, 6), ([(x * 10, -18, 3), (x * 27, -17, -6), (x * 29, 3, -25)], 5.4, 5))):
            limb(b, 'arm', P, [wd, wd * .8], w, joint=m.raw, hinge=[('attack', 'x', -48), ('sway', 'x', 3, .07, x + k), ('walk', 'x', 12, .6662, x * PI / 2)])
            for i in range(n):
                j = i - (n - 1) / 2
                limb(b, 'twig', [P[2], V(*P[2]) + V(j * wd * .55, wd * 1.3, -wd * .6), V(*P[2]) + V(j * wd * .7, wd * 3, -wd * 1.7)], [wd * .46, wd * .3], w if i % 2 else bones(.1), hinge=[('sway', 'x', 5, .1, i)])
        for k, (z, f) in enumerate(((0, -12), (10, 25))):
            q = m.on(CR[4] if (x > 0) == (k == 0) else CR[5])
            P = [(x * 8, 0, z), (x * 22, 0, z + (f - z) * .35), (x * 20, 14, z + (f - z) * .9), (x * 23, 22, f)]
            limb(q, 'leg', P, [9, 7, 5.4], w, joint=m.raw)
            for i in range(5):
                a = np.radians(-80 + 40 * i)
                limb(q, 'root', [P[3], V(*P[3]) + V(np.sin(a) * 7, .8, -np.cos(a) * 7), V(*P[3]) + V(np.sin(a) * 14, 2, -np.cos(a) * 14)], [3.4, 2], w)
    m.spine(b, [(0, -40, 12), (0, -22, 21), (0, -2, 18)], 7, 13, 4, 0, up=(0, -.4, 1), sides=6)
    m.sacs(b, [((9, -31, 0), 3.4), ((-10, -12, 0), 4)], v)
    return m


# ================================================================ slime: it has not finished digesting
@taken('slime', 1)
def slime1():
    m = Sculpt('slime', 1, [((2, 19, -3), 2), ((-3, 22, 0), 2)])
    m.size = 1.0
    c = m.on('cube')
    m.hide('mouth')
    # you can see what it ate
    m.skull(c, (0, 22.6, 1), 4, 4, 3, 0, crown=False, eyes=1, teeth_h=1)
    m.eyes(c, ((-3.6, 19, -2), (-1, 0, -.3), 2), ((2.4, 16.4, -1), (.2, -1, -.2), 2))
    for i, (x, z) in enumerate(((3, 2), (-2.4, 2.6), (0, -2))):
        limb(c, 'bone', [(x, 17, z), (x * 1.5, 14 + i, z * 1.4)], [1], bones(.2))
    return m


@taken('slime', 2)
def slime2():
    m = Sculpt('slime', 2, [((2, 19, -3), 3), ((-3, 22, 0), 3)])
    m.size = 1.05
    m.hide('mouth', 'left_eye', 'right_eye')
    c = m.on('cube')
    m.gape(c, (0, 21, -4.2), 6, 3, n=5, fang=1.8, core_mat=m.lum, lip=1, skin=jelly())
    m.eyes(c, ((-2, 17.4, -4), (-.1, 0, -1), 2), ((2, 17.4, -4), (.1, 0, -1), 2), ((0, 15.8, -2), (0, -.8, -1), 2))
    # the arms of somebody who tried to get out
    for x in SIDES:
        m.arm(c, (x * 3, 19, 0), (x * 7, 16, -1), (x * 8, 20, -5), 1.3, 3, 2.4, bones(.2)(0, 1), -30, x)
    m.skull(c, (1, 16.6, 3), 4, 4, 4, 0, crown=False, eyes=1, teeth_h=1, turn=(-14, 0, 10))
    for i in range(4):
        limb(c, 'rib', [((i - 1.5) * 1.6, 17, 3), ((i - 1.5) * 2.2, 13.6, 4.4), ((i - 1.5) * 2, 12, 2)], [1, .8], bones(.2))
    for i in range(6):
        a = i * PI / 3
        c.child('drip', (np.sin(a) * 4, 22, np.cos(a) * 4)).anim('pulse', 'x', .1, .14, i).mid(2, 3, 2, jelly())
    return m


def blob(m, b, at, r, h=1.0, phase=0, mat=SLIME):
    """A lump of jelly."""
    q = b.child('blob', at).anim('pulse', 'x', .035, .13, phase)
    a, c, k = int(round(r * 2)), int(round(r * 2 * h)), max(1, int(round(r * .3)))
    j = jelly(mat, max(3, r * .8))
    q.mid(a, c - 2 * k, a - 2 * k, j).mid(a - 2 * k, c, a - 2 * k, j).mid(a - 2 * k, c - 2 * k, a, j)
    return q


@taken('slime', 3)
def slime3():
    m = Sculpt('slime', 3)
    m.size = 1.0
    m.hide('cube', 'mouth', 'left_eye', 'right_eye')
    r = m.on('')
    # it wears its dinner the right way up now
    blob(m, r, (0, 20, 0), 6, .7)
    blob(m, r, (0, 13, 0), 4.6, 1, 1)
    q = r.child('rider', (0, 9, 0)).anim('sway', 'z', 6, .1).anim('sway', 'x', 4, .08)
    limb(q, 'spine', [(0, 4, 0), (0, -5, 0)], [1.6], bones(.1))
    for i in range(3):
        for x in SIDES:
            limb(q, 'rib', [(0, -3 + 2 * i, .6), (x * 3, -3 + 2 * i, 0), (x * 1.2, -2.4 + 2 * i, -3)], [1, .8], bones(.12), hinge=[('sway', 'y', x * 6, .1, i)])
    m.skull(q, (0, -5, 2.6), 5, 5, 5, 0, crown=False, eyes=2, teeth_h=1)
    m.jaw(q, (0, -4.8, .6), 4, 5, bones(.1)(0, 1), 30, thick=1, teeth_h=1)
    blob(m, q, (0, -10, .4), 2.6, .8, 2)
    m.eyes(q, ((0, -11, -2), (0, -.2, -1), 2))
    for x in SIDES:
        m.arm(q, (x * 2, -3, 0), (x * 7, -2, 1), (x * 8, 1, -5), 1.4, 3, 3, bones(.1)(0, 1), -40, x)
        m.arm(q, (x * 1.6, 0, 0), (x * 6, 3, 0), (x * 6, 5, -5), 1.2, 3, 3, jelly(), -30, x + 2)
        m.eyes(r, ((x * 3.4, 18, -6), (x * .1, 0, -1), 3), ((x * 6, 20, -1), (x, 0, -.2), 2))
    m.gape(r, (0, 21, -6), 8, 3.4, n=6, fang=2, core_mat=m.lum, lip=1, skin=jelly())
    return m


@taken('slime', 4)
def slime4():
    m = Sculpt('slime', 4)
    m.size = 1.0
    m.hide('cube', 'mouth', 'left_eye', 'right_eye')
    r, v = m.on(''), VIOLET
    # a stomach with a village in it
    blob(m, r, (0, 16, 1), 11, .75)
    blob(m, r, (0, 5, 2), 8.4, .9, 1)
    blob(m, r, (0, -5, 2), 5.6, .9, 2)
    m.gape(r, (0, 16, -10), 17, 8, n=9, fang=4, core_mat=v, lip=1.6, skin=jelly(), tongue=6)
    m.eyes(r, ((-5, 7, -6), (-.1, 0, -1), 4), ((5, 8, -6), (.1, 0, -1), 3), ((0, 4, -6.6), (0, -.1, -1), 5), ((-9, 12, -5), (-.7, 0, -1), 3), ((9.4, 13, -4), (.8, 0, -1), 4), ((2, -8, -2.6), (.1, -.2, -1), 3), ((-2.6, -5, -3.6), (-.1, 0, -1), 3))
    r.child('heart', (0, -5, 0)).anim('pulse', 'x', .14, .2).mid(4, 5, 12, core(v))
    for i, (x, y, z, t, s) in enumerate(((0, -12, 1, 0, 1.0), (-8, 1, 0, -30, .8), (8, 0, 1, 34, .85), (-10, 11, 5, -80, .8), (10.4, 10, 6, 80, .8))):
        q = r.child('guest', (x, y, z), (0, -t, x * 1.6), s).anim('sway', 'z', 7, .08, i).anim('sway', 'py', .8, .1, i)
        m.skull(q, (0, 2, 3), 6, 6, 5, 0, crown=i == 0, eyes=2, teeth_h=1)
        m.jaw(q, (0, 2.2, 1), 5, 5, bones(.12)(0, 1), 34, thick=1, teeth_h=1)
        for x_ in SIDES:
            m.arm(q, (x_ * 2.6, 4, 1), (x_ * 7, 2, -1), (x_ * 6, 0, -7), 1.5, 3, 3.4, bones(.12)(0, 1), -26, i + x_)
    for x in SIDES:
        P = [(x * 7, 5, 2), (x * 18, -1, 1), (x * 19, 13, -9)]
        limb(r, 'arm', P, [5, 4.4], jelly(), joint=jelly(), hinge=[('attack', 'x', -46), ('sway', 'x', 4, .09, x)])
        fist = blob(m, r, (x * 19, 16, -10), 4, .9, x)
        for i in range(4):
            claw(fist, ((i - 1.5) * 2, 2.6, -2), ((i - 1.5) * .2, .5, -1), 5, 1.4)
    for i in range(8):
        a = i * PI / 4 + .3
        blob(m, r, (np.sin(a) * 13, 22, 1 + np.cos(a) * 13), 2.4 + (i % 2), .8, i)
    for i in range(6):
        limb(r, 'rib', [((i - 2.5) * 2.6, 2, 8), ((i - 2.5) * 3.6, -9, 13), ((i - 2.5) * 3.2, -17 + abs(i - 2.5), 10)], [1.8, 1.2], bones(.12))
    return m


# ================================================================ magma cube: the plates are only the teeth
MC = tuple('cube%d' % i for i in range(8))


def crust(k=.18):
    return coal(FIRE, k)


@taken('magma_cube', 1)
def magma1():
    m = Sculpt('magma_cube', 1, [((2, 18, -4), 2.4), ((-4, 21, 0), 2.4)])
    m.size = 1.0
    for i, c in enumerate(MC):
        m.pose(c, (0, -.5 * (7 - i) * (i < 4), 0))
    c = m.on('cube3')
    m.eyes(c, ((2, 19, -4), (.1, 0, -1), 3))
    fang_row(c, (0, 20, -4), (0, 0, 0), 7, 1, 1)
    for x in SIDES:
        for z in SIDES:
            spike(m.on('cube0'), (x * 3, 16, z * 3), (x * .5, -1, z * .5), 4, 1.4)
    m.on('inside_cube').child('core', (0, 20, 0)).anim('pulse', 'x', .1, .24).mid(6, 4, 6, core(FIRE))
    return m


@taken('magma_cube', 2)
def magma2():
    m = Sculpt('magma_cube', 2, [((2, 18, -4), 3.4), ((-4, 21, 0), 3)])
    m.size = 1.05
    # the middle opens
    for i, c in enumerate(MC):
        m.pose(c, (0, -5 if i < 4 else 0, 0), (-7 if i < 4 else 0, 0, 0))
    t, lo, n = m.on('cube3'), m.on('cube4'), m.on('inside_cube')
    fang_row(t, (0, 19.6, -4), (0, 0, 0), 8, 3, 2)
    fang_row(lo, (0, 20.4, -4), (0, 0, 0), 8, 3, 2, True)
    n.child('core', (0, 17.5, 0)).anim('pulse', 'x', .08, .24).mid(6, 7, 6, sac(FIRE, NECRO, 4)).mid(4, 5, 7, core(FIRE))
    for x in SIDES:
        for z in SIDES:
            limb(n, 'string', [(x * 3, 20.4, z * 3), (x * 3.6, 17.6, z * 3.4), (x * 3, 15, z * 3)], [1, .8], m.raw)
        m.eyes(m.on('cube1'), ((x * 2.2, 17.6, -4), (x * .1, 0, -1), 2))
    tentacle(n, (0, 19.6, -1), (0, 0, -1), 6, 2, 2, .7, (-5, 6), 13, 0, None, 'bone', attack=8)
    for i in range(5):
        spike(m.on('cube0'), (-3 + 1.5 * i, 16, 2), ((i - 2) * .2, -1, .4), 6 - abs(i - 2), 1.6)
    return m


def slab(m, b, at, w, t, rot=(0, 0, 0), speed=0, teeth_=2, phase=0, eyes_=0):
    """One plate of the shell, with teeth on its edge."""
    q = b.child('slab', at, rot)
    if speed:
        q.spin('y', speed, phase)
    q.mid(int(w), int(t), int(w), crust()).mid(int(w) - 2, int(t) + 1, int(w) - 2, core(FIRE))
    for k in range(4):
        s = q.child('side', (0, 0, 0), (0, 90 * k, 0))
        n = max(3, int(w / 3))
        for i in range(n):
            spike(s, ((i - (n - 1) / 2) * w / n, 0, -w / 2 + .4), (0, .5 if i % 2 else -.5, -1), teeth_ * (1.2 if i % 2 else .9), max(1, teeth_ * .32))
        if eyes_ and k % 2 == 0:
            eye(s, (0, 0, -w / 2), (0, 0, -1), eyes_, FIRE)
    return q


@taken('magma_cube', 3)
def magma3():
    m = Sculpt('magma_cube', 3)
    m.size = 1.0
    m.hide(*MC, 'inside_cube')
    r = m.on('')
    m.lum = FIRE
    m.neck(r, [(0, 24, 0), (0, 14, 0), (0, 3, 0), (0, -5, 0)], 4, 3, m.raw, 8)
    for i, (y, w, a) in enumerate(((22.4, 13, 0), (18.6, 11, 24), (14.6, 12, 6), (10.6, 10, 34), (6.6, 10, 14), (2.6, 8, 40))):
        slab(m, r, (0, y, 0), w, 2, (4 * np.sin(i * 2), a, 4 * np.cos(i * 2)), .02 * (-1) ** i, 2.6, i, 3 if i in (2, 4) else 0)
    h = r.child('top', (0, -1, 0)).anim('sway', 'y', 14, .06).anim('attack', 'x', -20)
    h.child('fire', (0, -4, 0)).anim('pulse', 'x', .08, .24).mid(6, 6, 6, sac(FIRE, NECRO, 4)).mid(4, 9, 4, core(FIRE))
    u = h.child('lid', (0, -7, 3), (-24, 0, 0)).anim('attack', 'x', -18).anim('sway', 'x', 5, .12)
    u.box(-5, -3, -9, 10, 3, 10, crust()).box(-4, -5, -8, 8, 2, 8, crust())
    fang_row(u, (0, 0, -9), (0, 0, 0), 10, 4, 2)
    m.eyes(u, ((-2.4, -2.6, -9), (-.1, 0, -1), 3), ((2.4, -2.6, -9), (.1, 0, -1), 3))
    lo = h.child('base', (0, -1, 3), (6, 0, 0))
    lo.box(-5, -1, -9, 10, 3, 10, crust())
    fang_row(lo, (0, -1, -9), (0, 0, 0), 10, 3, 2, True)
    for x in SIDES:
        limb(u, 'horn', [(x * 4, -4, -3), (x * 8, -8, -2), (x * 8, -14, -5)], [2.2, 1.3], crust(.1))
    return m


@taken('magma_cube', 4)
def magma4():
    m = Sculpt('magma_cube', 4)
    m.size = 1.0
    m.hide(*MC, 'inside_cube')
    r, v = m.on(''), VIOLET
    # a small volcano, awake
    slab(m, r, (0, 22, 0), 27, 3, (0, 0, 0), 0, 5)
    slab(m, r, (0, 18, 0), 22, 4, (0, 22, 0), .008, 5, 0, 5)
    c = r.child('heart', (0, 0, 0)).anim('pulse', 'x', .05, .2)
    c.mid(12, 32, 12, sac(FIRE, NECRO, 5)).mid(8, 38, 8, core(FIRE)).mid(15, 12, 15, sac(FIRE, NECRO, 5)).mid(6, 8, 18, core(v))
    eye(c, (0, 0, -9), (0, 0, -1), 8, FIRE)
    for i in range(6):
        a = i * PI / 3
        limb(r, 'string', [(np.sin(a) * 9, 17, np.cos(a) * 9), (np.sin(a + .5) * 10, 0, np.cos(a + .5) * 10), (np.sin(a + 1) * 8, -17, np.cos(a + 1) * 8)], [2.6, 2], m.raw if i % 2 else bones(.1), sway=2, phase=i)
    # the shell drifts round it
    for k, (y, R, n, s, sp) in enumerate(((9, 16, 5, 8, .02), (-3, 20, 6, 9, -.016), (-14, 16, 5, 8, .022))):
        g = r.child('orbit', (0, y, 0), (5 * (-1) ** k, 0, 0)).spin('y', sp, k)
        for i in range(n):
            a = 2 * PI * i / n
            q = g.child('piece', (np.sin(a) * R, 0, np.cos(a) * R), (0, np.degrees(a), 0))
            q.mid(int(s * 1.2), int(s), 3, crust()).mid(int(s * .9), int(s * .7), 4, core(FIRE))
            for x in SIDES:
                spike(q, (x * s * .5, 0, 0), (x, -.3, .4), 5, 1.8)
            spike(q, (0, -s * .5, 0), (0, -1, .4), 5, 1.8)
            if i % 2 == 0:
                eye(q, (0, 0, 2), (0, 0, 1), 4, FIRE)
    h = r.child('top', (0, -20, 0)).anim('sway', 'y', 10, .05).anim('attack', 'x', -18)
    lo = h.child('base', (0, 0, 8), (6, 0, 0))
    lo.box(-10, -3, -20, 20, 6, 21, crust()).box(-8, -4, -18, 16, 2, 16, core(FIRE))
    fang_row(lo, (0, -3, -20), (0, 0, 0), 20, 7, 3, True)
    h.child('hinge', (0, -6, 6)).mid(16, 9, 5, sac(FIRE, NECRO, 4)).mid(12, 11, 7, crust())
    u = h.child('lid', (0, -9, 8), (-26, 0, 0)).anim('attack', 'x', -20).anim('sway', 'x', 4, .1)
    u.box(-10, -5, -20, 20, 5, 21, crust()).box(-8, -9, -17, 16, 5, 17, crust()).box(-5, -12, -13, 10, 3, 11, core(FIRE)).box(-9, -.4, -19, 18, 1, 19, maw)
    fang_row(u, (0, 0, -20), (0, 0, 0), 20, 8, 3)
    m.eyes(u, ((-5.4, -4.4, -20), (-.1, 0, -1), 6), ((5.4, -4.4, -20), (.1, 0, -1), 6), ((0, -8, -17), (0, -.2, -1), 4))
    tentacle(h, (0, -4, -2), (0, -.1, -1), 7, 4, 4, 1.2, (-5, 7), 12, 0, sac(FIRE, NECRO, 4), 'bone', attack=8)
    for x in SIDES:
        limb(u, 'horn', [(x * 8, -7, -6), (x * 18, -14, -4), (x * 19, -27, -10)], [4.6, 2.8], crust(.1))
        limb(u, 'horn', [(x * 5, -10, -3), (x * 9, -20, 1), (x * 7, -32, -2)], [3.6, 2.2], crust(.1))
    for i in range(7):
        a = np.radians(-60 + 20 * i)
        limb(u, 'flame', [(np.sin(a) * 4, -12, -8), (np.sin(a) * 8, -16 - np.cos(a) * 5, -7), (np.sin(a) * 8, -18 - np.cos(a) * 15, -4)], [3.4, 2], lambda j, n: (sac(FIRE, NECRO, 4), core(FIRE))[j], sway=7, phase=i)
    return m


# ================================================================ sulfur cube: a geode that breathes
def spar(b, at, to, l, w, mat=SULFUR):
    q = b.child('spar', at, aim(to))
    a, c = max(1, int(round(w))), max(1, int(round(l * .62)))
    j = sac(mat, WALL.get(id(mat), NECRO), 4)
    q.box(-a / 2, -1, -a / 2, a, c + 1, a, j)
    e = max(1, int(round(w * .55)))
    q.box(-e / 2, c, -e / 2, e, max(1, int(round(l * .38))), e, core(mat))
    return q


@taken('sulfur_cube', 1)
def sulfur1():
    m = Sculpt('sulfur_cube', 1, [((4, -2, -9), 5), ((-9, 3, 0), 5), ((0, -9, 2), 4)])
    m.size = 1.0
    c = m.on('cube')
    m.eyes(c, ((3, -2, -9), (.1, 0, -1), 6))
    for i, (x, y, z, d, l) in enumerate(((-5, -9, 2, (-.4, -1, .1), 7), (-2, -9, 5, (0, -1, .4), 9), (5, -9, 4, (.4, -1, .3), 6), (9, 2, 3, (1, -.3, .2), 6), (-9, -3, 4, (-1, -.4, .3), 7))):
        spar(c, (x, y, z), d, l, 2.4)
    m.sacs(c, [((-5, 4, -9), 2.4), ((-2, 6, -9), 1.8), ((-6, 0, -9), 1.6)], SULFUR)
    return m


@taken('sulfur_cube', 2)
def sulfur2():
    m = Sculpt('sulfur_cube', 2, [((4, -2, -9), 8), ((-9, 3, 0), 8), ((0, -9, 2), 6)])
    m.size = 1.0
    c = m.on('cube')
    # a seam opens across the front
    m.gape(c, (0, 2, -9.2), 16, 7, n=9, fang=4, core_mat=SULFUR, lip=2, skin=hide(SULFUR, .3), tongue=5)
    m.eyes(c, ((-4.6, -5.4, -9), (-.1, 0, -1), 4), ((4.6, -5.4, -9), (.1, 0, -1), 4), ((0, -7, -9), (0, -.1, -1), 3))
    for i in range(12):
        a = i * 2.4
        q = 7 * np.sqrt((i + .5) / 12)
        x, z = np.sin(a) * q, 1 + np.cos(a) * q
        spar(c, (x, -8.6, z), (x * .08, -1, z * .06), 14 - 1.1 * q, 3)
    for x in SIDES:
        for i in range(3):
            spar(c, (x * 9, -4 + 4 * i, 2 + 2 * (i % 2)), (x, -.4 + .1 * i, .2), 9 - i, 2.6)
        m.stilt(c, (x * 7, 6, -4), 6, 0, (x * 15, 9, -9), 2.4, x)
        m.stilt(c, (x * 7, 6, 5), 6, 0, (x * 15, 9, 10), 2.4, x + 2)
    return m


@taken('sulfur_cube', 3)
def sulfur3():
    m = Sculpt('sulfur_cube', 3)
    m.size = 1.0
    m.hide('cube')
    c = m.on('')
    rock = hide(SULFUR, .28)
    # the geode has hatched, and nothing left it
    lo = c.child('base', (0, 5, 8))
    lo.box(-11, -3, -19, 22, 8, 21, rock).box(-9, -4, -17, 18, 2, 17, maw)
    u = c.child('lid', (0, 0, 9), (-36, 0, 0)).anim('sway', 'x', 4, .08).anim('attack', 'x', 26)
    u.box(-11, -9, -19, 22, 8, 21, rock).box(-9, -1.6, -17, 18, 2, 17, maw)
    for i in range(11):
        t = (i - 5) / 5
        spike(lo, (t * 9.6, -3, -18.4 + abs(t) * 1.5), (0, -1, -.1), 5 if i % 2 else 3.6, 1.7)
        spike(u, (t * 9.6, -1, -18.4 + abs(t) * 1.5), (0, 1, -.1), 6 if i % 2 else 4, 1.7)
    for i in range(12):
        a = i * 2.4
        q = 7 * np.sqrt((i + .5) / 12)
        x, z = np.sin(a) * q, -8 + np.cos(a) * q
        spar(u, (x, -8.6, z), (x * .1, -1, .2 + (z + 8) * .06), 17 - 1.2 * q, 3.4)
        if i % 2:
            spar(lo, (x, -3, z), (-x * .03, -1, 0), 5, 2)
    s = c.child('stalk', (0, 2, 0)).anim('sway', 'z', 5, .09)
    limb(s, 'stalk', [(0, 0, 3), (0, -5, 2), (0, -7, -5)], [5, 4], m.raw, joint=m.raw)
    eye(s, (0, -7, -7), (0, .05, -1), 9)
    for x in SIDES:
        m.stilt(c, (x * 9, 5, -7), 10, 9, (x * 22, 9, -15), 3.6, x)
        m.stilt(c, (x * 9, 5, 1), 12, 10, (x * 25, 9, 2), 3.6, x + 1.4)
        m.stilt(c, (x * 9, 5, 7), 10, 9, (x * 21, 9, 18), 3.6, x + 2.8)
        m.sacs(c, [((x * 11, 2, -12), 2.6), ((x * 11, 3, -3), 2.2)], SULFUR)
    return m


@taken('sulfur_cube', 4)
def sulfur4():
    m = Sculpt('sulfur_cube', 4)
    m.size = 1.0
    m.hide('cube')
    c, v = m.on(''), VIOLET
    rock = hide(SULFUR, .26)
    # a sun of poison, held between two halves of a rock
    for s, y in ((1, 0), (-1, -27)):
        q = c.child('half', (0, y, 0), (0, 0, 0)).anim('sway', 'py', -1.4 * s, .07).anim('attack', 'py', s * -5)
        q.mid(34, 7, 34, rock).mid(28, 11, 28, rock, 0, (0, s * 1.5, 0)).mid(26, 2, 26, maw, 0, (0, -s * 3.4, 0))
        for k in range(4):
            e = q.child('side', (0, 0, 0), (0, 90 * k, 0))
            for i in range(9):
                spike(e, ((i - 4) * 3.8, -s * 3, -16), (0, -s, -.1), 9 if i % 2 else 6, 2.4)
        for i in range(17):
            a = i * 2.4
            R = 14 * np.sqrt((i + .5) / 17)
            x, z = np.sin(a) * R, np.cos(a) * R
            if s < 0:
                spar(q, (x, -5, z), (x * .05, -1, z * .05), 31 - 1.2 * R, 5 - .1 * R)
            elif R > 8:
                spar(q, (x, 4, z), (x * .1, .5, z * .1), 9, 3)
    e = c.child('sun', (0, -13.5, 0)).anim('pulse', 'x', .04, .16)
    e.mid(15, 15, 15, sac(SULFUR, NECRO, 5)).mid(12, 18, 12, sac(SULFUR, NECRO, 5)).mid(18, 12, 12, sac(SULFUR, NECRO, 5)).mid(12, 12, 18, sac(SULFUR, NECRO, 5)).mid(8, 24, 8, core(v))
    for k in range(4):
        q = e.child('side', (0, 0, 0), (0, 90 * k, 0))
        eye(q, (0, 0, -9), (0, 0, -1), 9 if k == 0 else 6)
    for i in range(8):
        a = i * PI / 4 + .4
        limb(c, 'string', [(np.sin(a) * 12, -2, np.cos(a) * 12), (np.sin(a) * 15, -13, np.cos(a) * 15), (np.sin(a) * 12, -25, np.cos(a) * 12)], [2.2, 1.8], m.raw, sway=2, phase=i)
    ring(c, (0, -13.5, 0), 27, 12, 0, None, (78, 0, 0), .014, lambda p, i, a, o: spar(p, a, tuple(o + V(0, 0, .6 * (-1) ** i)), 9 + 3 * (i % 3), 3.4) if i % 3 else ball(p, a, 3.4, sac(SULFUR, NECRO, 4), 0))
    for x in SIDES:
        for i, (hz, fz, fx) in enumerate(((-12, -28, 32), (-3, -8, 40), (6, 14, 39), (13, 32, 30))):
            m.stilt(c, (x * 14, 1, hz), 16, 14, (x * fx, 9, fz), 5, x + i * 1.6, 13)
        m.arm(c, (x * 15, -1, -14), (x * 25, 3, -23), (x * 15, 4, -34), 4, 4, 8, None, -30, x)
    return m


# ================================================================ shulker: a clam that learned to walk
SH = ('base', 'lid', 'head')


@taken('shulker', 1)
def shulker1():
    m = Sculpt('shulker', 1, [((4, 14, -8), 4), ((-8, 18, 0), 4)])
    m.size = 1.0
    lid, ba, h = m.on('lid'), m.on('base'), m.on('head')
    for i in range(7):
        x = -6 + 2 * i
        spike(lid, (x, 19.4, -7.6), (0, 1, -.35), 3.4 if i % 2 else 2.4, 1.2)
        spike(ba, (x + .8, 17, -8), (0, -1, -.35), 2.6, 1.1)
    m.eyes(lid, ((3, 12.6, -8), (.1, 0, -1), 4), ((-5, 14, -8), (-.1, 0, -1), 2))
    m.eyes(h, ((0, 14.6, -3.3), (0, 0, -1), 4))
    m.sacs(lid, [((8, 13, 2), 2), ((7, 11, 5), 1.6)])
    for i in range(3):
        spike(lid, (-4 + 4 * i, 8, 2), ((i - 1) * .3, -1, .3), 5, 1.7)
    return m


@taken('shulker', 2)
def shulker2():
    m = Sculpt('shulker', 2, [((4, 14, -8), 6), ((-8, 18, 0), 6)])
    m.size = 1.0
    m.pose('lid', (0, -4, 1), (-16, 0, 0))
    m.hide('head')
    lid, ba, h, r = m.on('lid'), m.on('base'), m.on('head'), m.on('')
    for i in range(8):
        x = -7 + 2 * i
        spike(lid, (x, 19.6, -7.6), (0, 1, -.3), 5 if i % 2 else 3.4, 1.6)
        spike(ba, (x + .7, 16.4, -7.6), (0, -1, -.3), 4 if i % 2 else 3, 1.5)
    r.child('flesh', (0, 15, 1)).anim('pulse', 'x', .04, .14).mid(13, 7, 11, m.raw).mid(9, 9, 9, sac(m.lum, NECRO, 4))
    eye(h, (0, 14, -5), (0, 0, -1), 6)
    tentacle(r, (-3.6, 16, -4), (-.3, 0, -1), 7, 3, 2.6, .8, (-4, -4), 13, 0, None, 'bone', attack=8)
    tentacle(r, (3.6, 16, -4), (.3, 0, -1), 6, 3, 2.4, .8, (-4, 5), 13, 2, None, 'bone', attack=8)
    m.eyes(lid, ((-5, 12, -8), (-.1, 0, -1), 3), ((5, 12, -8), (.1, 0, -1), 3))
    for x in SIDES:
        m.stilt(ba, (x * 6, 21, -5), 6, 4, (x * 14, 24, -11), 2.4, x)
        m.stilt(ba, (x * 6, 21, 5), 6, 4, (x * 14, 24, 11), 2.4, x + 2)
        for i in range(3):
            spike(lid, (x * 5, 8, -4 + 4 * i), (x * .6, -1, .1), 7 - i, 2)
    return m


def husk_(k=.16):
    return hide(PURPUR, k)


def clam(m, b, at, w, h, open_, turn=(0, 0, 0), n=7, fang=5, phase=0, eye_=0, step=1.0):
    """Half of a shulker's shell on another, with something inside."""
    q = b.child('clam', at, turn)
    a, t = int(round(w)), max(2, int(round(h)))
    q.box(-a / 2, -t, -a / 2, a, t, a, husk_()).box(-a / 2 - 1, -t * .5, -a / 2 - 1, a + 2, max(1, int(t * .3)), a + 2, husk_(.05)).box(-a / 2 + 1, -t - .4, -a / 2 + 1, a - 2, 1, a - 2, maw)
    u = q.child('lid', (0, -t - 1, a / 2), (-open_, 0, 0)).anim('sway', 'x', 5, .09, phase).anim('attack', 'x', open_ * .7)
    u.box(-a / 2, -t, -a, a, t, a, husk_()).box(-a / 2 - 1, -t * .6, -a - 1, a + 2, max(1, int(t * .3)), a + 2, husk_(.05)).box(-a / 2 + 2, -t * 1.5, -a + 2, a - 4, max(1, int(t * .5)) + 1, a - 4, husk_(.1)).box(-a / 2 + 1, -.6, -a + 1, a - 2, 1, a - 2, maw)
    for i in range(n):
        x = (i - (n - 1) / 2) * a / n
        spike(q, (x + a / n * .3, -t, -a / 2 + .6), (0, -1, -.15), fang * (1 if i % 2 else .7), fang * .32)
        spike(u, (x, 0, -a + .6), (0, 1, -.15), fang * (.75 if i % 2 else 1.05), fang * .32)
    if eye_:
        s = q.child('snail', (0, -t, 0)).anim('sway', 'y', 12, .06, phase)
        s.child('flesh', (0, -h * .2, 1)).anim('pulse', 'x', .05, .14).mid(int(a * .7), int(h * .8), int(a * .6), m.raw)
        limb(s, 'stalk', [(0, 0, 2), (0, -h * .7, 0), (0, -h * .75, -a * .24)], [a * .2, a * .17], m.raw, joint=m.raw)
        eye(s, (0, -h * .75, -a * .28), (0, 0, -1), eye_)
    return q, u


def bullet(b, at, r):
    q = b.child('bullet', at).spin('y', .12).spin('x', .09)
    a = max(1, int(r * 2))
    q.mid(a, a, max(1, a // 4), husk_(.05)).mid(max(1, a // 4), a, a, husk_(.05)).mid(a, max(1, a // 4), a, husk_(.05)).mid(max(1, a // 2), max(1, a // 2), max(1, a // 2), core(VIOLET))


@taken('shulker', 3)
def shulker3():
    m = Sculpt('shulker', 3)
    m.size = 1.0
    m.hide(*SH)
    r = m.on('')
    q, u = clam(m, r, (0, 12, 0), 19, 7, 40, fang=5, eye_=7)
    for x in SIDES:
        tentacle(q, (x * 5, -7, -4), (x * .4, 0, -1), 7, 4, 3, .9, (-4, x * 5), 13, x, None, 'bone', attack=8)
        for i in range(3):
            limb(u, 'horn', [(x * (7 - i), -7, -15 + 6 * i), (x * (13 - i), -12, -14 + 6 * i), (x * (14 - i), -19 + i, -16 + 7 * i)], [2.6, 1.6], bones(.1))
        for i, (hz, fz, fx) in enumerate(((-6, -16, 17), (0, 0, 22), (6, 16, 17))):
            m.stilt(r, (x * 8, 10, hz), 9, 9, (x * fx, 24, fz), 3.2, x + i * 1.5, 16)
        m.eyes(u, ((x * 5, -4, -19), (x * .1, 0, -1), 4))
    ring(r, (0, 0, 0), 19, 4, 0, None, (84, 0, 0), .03, lambda p, i, a, o: bullet(p, a, 2.2))
    return m


@taken('shulker', 4)
def shulker4():
    m = Sculpt('shulker', 4)
    m.size = 1.0
    m.hide(*SH)
    r, v = m.on(''), VIOLET
    # a city, and everyone is home
    q, u = clam(m, r, (0, 9, 0), 33, 11, 34, n=10, fang=9, eye_=12)
    for x in SIDES:
        tentacle(q, (x * 9, -11, -6), (x * .4, 0, -1), 8, 6, 5, 1.4, (-4, x * 5), 12, x, None, 'bone', attack=8)
        tentacle(q, (x * 4, -11, -9), (x * .1, .1, -1), 6, 5, 4, 1.2, (-3, x * 3), 12, x + 2, None, 'bone', attack=8)
        m.eyes(u, ((x * 9, -6, -33), (x * .1, 0, -1), 7), ((x * 16.6, -6, -20), (x, 0, -.1), 5))
    # smaller ones live on the roof
    for i, (x, y, z, w, t, o) in enumerate(((-7, -14, -12, 15, -14, 36), (9, -14, -20, 12, 18, 42), (6, -14, -6, 13, 8, 30))):
        a, b_ = clam(m, u, (x, y, z), w, w * .4, o, (22, -t, 0), 6, 4, i, int(w * .36))
        if i == 0:
            clam(m, b_, (0, -7, -7), 10, 4, 40, (20, 20, 0), 5, 3, 5, 4)
    for x in SIDES:
        for i in range(3):
            limb(u, 'horn', [(x * 14, -11, -27 + 11 * i), (x * 23, -19, -26 + 11 * i), (x * 24, -32 + 3 * i, -30 + 12 * i)], [4.6, 2.8], bones(.08))
        for i, (hz, fz, fx) in enumerate(((-13, -31, 30), (-4, -9, 40), (5, 14, 40), (13, 35, 30))):
            m.stilt(r, (x * 14, 5, hz), 17, 15, (x * fx, 24, fz), 5.4, x + i * 1.5, 13)
        m.arm(r, (x * 14, 1, -14), (x * 24, 6, -23), (x * 14, 9, -35), 4.4, 4, 9, None, -30, x)
    ring(r, (0, -14, 0), 37, 7, 0, None, (80, 0, 0), .018, lambda p, i, a, o: bullet(p, a, 3.6 if i % 2 else 5))
    m.sacs(r, [((13, 8, -15), 4), ((-13, 9, -15), 3.4)], v)
    return m


# ================================================================ endermite and silverfish
def crawler(m, b, P, w, n, skin, back=None, legs_=5, k=.5, spikes=0, phase=0, eyes_=0, belly=None, taper=.4):
    """A long body of n rings along P with a pair of legs on each. Returns the first ring."""
    Q = curve(P, n)
    out = []
    for i in range(n):
        c, d = (Q[i] + Q[i + 1]) / 2, Q[i] - Q[i + 1]
        t = i / max(n - 1, 1)
        s = w * (1 - taper * t) * (.86 if i % 2 else 1)
        L = int(np.linalg.norm(d)) + 1
        q = b.child('ring', c, look(d)).anim('sway', 'y', 5, .16, phase - i * .7).anim('walk', 'y', 7, .9, -i * .8)
        q.mid(max(1, int(s)), max(1, int(s * .66)), L, belly or m.raw).mid(max(1, int(s * 1.16)), max(1, int(s * .3)), max(1, L - 1), skin, 0, (0, -s * .24, 0))
        if back and i % 2 == 0:
            q.child('plate', (0, -s * .42, 0), (-9, 0, 0)).mid(max(1, int(s * 1.3)), max(1, int(s * .2)), L + 1, back)
        for x in SIDES:
            if legs_:
                g = q.child('leg', (x * s * .46, s * .1, 0)).anim('walk', 'y', x * 24, 1.2, -i * 1.1).anim('sway', 'z', 4, .2, i)
                l = legs_ * (1 - .4 * t)
                limb(g, 'leg', [(0, 0, 0), (x * l * .6, -l * k, 0), (x * l, l * .62, -l * .1)], [max(.7, s * .16), max(.6, s * .11)], bones(.15))
        if spikes and i % 2:
            spike(q, (0, -s * .4, 0), (0, -1, .7), spikes * (1 - .5 * t), max(1, spikes * .3))
        if eyes_ and i % 2 == 0:
            for x in SIDES:
                eye(q, (x * s * .56, -s * .16, 0), (x, -.2, -.2), eyes_)
        out.append(q)
    return out


MITE = ('segment0', 'segment1', 'segment2', 'segment3')


@taken('endermite', 1)
def mite1():
    m = Sculpt('endermite', 1, [((1, 20, 0), 2)], glow=.08)
    m.size = 1.2
    b, h, e = m.on('segment1'), m.on('segment0'), m.on('segment3')
    m.eyes(h, ((0, 21, -4.7), (0, -.1, -1), 2))
    m.mandibles(h, (0, 23, -4.6), 1.2, 3, 1)
    for i in range(3):
        spike(b, (0, 20, -1.6 + 1.6 * i), (0, -1, .5), 3, 1)
    crawler(m, e, [(0, 22.6, 4), (0, 22, 7), (0, 20, 10)], 2, 4, shell(VOID_, 2, .2, VIOLET), legs_=2)
    return m


@taken('endermite', 2)
def mite2():
    m = Sculpt('endermite', 2)
    m.size = 1.2
    m.hide(*MITE)
    r = m.on('')
    sk = shell(VOID_, 2, .2, VIOLET)
    crawler(m, r, [(0, 17, -5), (0, 20, -1), (0, 22, 5), (0, 21.6, 11), (0, 19, 16)], 4, 9, sk, shell(VOID_, 3, .3, VIOLET), 4, spikes=3)
    h = r.child('head', (0, 15.6, -6), (10, 0, 0)).anim('attack', 'x', -24).anim('sway', 'y', 9, .09)
    h.mid(5, 4, 4, sk)
    m.eyes(h, ((-1.4, -.4, -2), (-.2, 0, -1), 2), ((1.4, -.4, -2), (.2, 0, -1), 2), ((0, -2, -1), (0, -.6, -1), 1))
    m.mandibles(h, (0, 1.4, -1.6), 2, 5, 1.4)
    for x in SIDES:
        limb(h, 'feeler', [(x * 1.4, -2, -1), (x * 4, -6, -4), (x * 5, -5, -9)], [.9, .7], m.dark, sway=9)
    return m


@taken('endermite', 3)
def mite3():
    m = Sculpt('endermite', 3)
    m.size = 1.1
    m.hide(*MITE)
    r = m.on('')
    sk, pl = shell(VOID_, 3, .2, VIOLET), shell(VOID_, 3, .35, VIOLET)
    # it stands up now
    crawler(m, r, [(0, 1, -8), (0, 5, -2), (0, 16, 0), (0, 20, 8), (-5, 20, 18), (4, 20, 28), (0, 14, 36)], 7.4, 17, sk, pl, 7, spikes=5, eyes_=2)
    h = r.child('head', (0, -.6, -10), (12, 0, 0)).anim('attack', 'x', -26).anim('sway', 'y', 9, .07)
    h.mid(9, 6, 7, sk).mid(7, 8, 6, sk)
    m.eyes(h, ((-2.6, -1.4, -3.4), (-.2, 0, -1), 3), ((2.6, -1.4, -3.4), (.2, 0, -1), 3), ((-4.4, -2.4, 0), (-1, -.2, -.3), 2), ((4.4, -2.4, 0), (1, -.2, -.3), 2))
    m.mandibles(h, (0, 2.4, -3), 4, 10, 2.4)
    m.flower(h, (0, 1.6, -3.4), (0, .4, -1), 2, 5, 4, None, 3, 40)
    for x in SIDES:
        limb(h, 'feeler', [(x * 2.4, -4, -2), (x * 8, -12, -5), (x * 10, -10, -15)], [1.3, .9], m.dark, sway=8)
        m.scythe(r, (x * 3, 6, -3), 7, 4, 9, 10, 2.4)
    # and it brought a piece of the way it came by
    q = r.child('rift', (0, -9, 5), (0, 0, 0)).spin('z', .05)
    for i in range(3):
        q.child('arm', (0, 0, 0), (0, 0, 60 * i)).mid(17 - 2 * i, 2, 1, core(VIOLET))
    ring(r, (0, -9, 5), 8, 10, 1.6, sk, speed=-.03, each=lambda p, i, a, o: spike(p, a, tuple(o), 4, 1.4))
    return m


@taken('endermite', 4)
def mite4():
    m = Sculpt('endermite', 4)
    m.size = 1.1
    m.hide(*MITE)
    r = m.on('')
    v = VIOLET
    sk, pl = shell(VOID_, 3, .2, v), shell(VOID_, 4, .4, v)
    # it comes out of one door and goes in at another
    for x, y, z, t in ((-24, -14, 24, 30), (22, -8, 30, -32)):
        g = r.child('gate', (x, y, z), (0, t, 0))
        for k in (0, 45):
            g.child('dark', (0, 0, 0), (0, 0, k)).mid(18, 18, 1, solid(VOID_, -.4))
        s = g.child('swirl', (0, 0, -.8)).spin('z', .06)
        for i in range(3):
            s.child('arm', (0, 0, -.2 * i), (0, 0, 60 * i)).mid(19 - 4 * i, 2, 1, core(v))
        ring(g, (0, 0, 0), 13, 14, 3, sk, speed=-.02, each=lambda p, i, a, o: eye(p, a + V(0, 0, -1.8), (0, 0, -1), 3) if i % 2 else spike(p, a, tuple(o), 7, 2.2))
    crawler(m, r, [(0, -31, -15), (0, -23, -5), (0, -5, -3), (4, 13, 0), (17, 17, 9), (25, 5, 20), (22, -8, 30)], 14, 19, sk, pl, 14, spikes=9, eyes_=3, taper=.2)
    crawler(m, r, [(-24, -14, 24), (-29, 0, 12), (-21, 16, 0), (-26, 18, -16), (-18, 8, -26)], 9, 11, sk, pl, 9, spikes=6, taper=.7)
    m.tail(r, [(-18, 8, -26), (-15, 0, -31), (-15, -9, -29)], 3, 1.6, 'sting')
    limb(r, 'cord', [(4, 12, 0), (-9, 19, 1), (-21, 16, 0)], [4, 4], m.dark)  # both halves are one animal
    h = r.child('head', (0, -34, -20), (12, 0, 0)).anim('attack', 'x', -26).anim('sway', 'y', 8, .06)
    h.mid(18, 12, 14, sk).mid(14, 16, 12, sk).mid(21, 4, 11, pl, 0, (0, -5, 1))
    m.flower(h, (0, 2, -6), (0, .35, -1), 5, 12, 6, None, 6, 40, tongue=8, core_mat=v)
    m.mandibles(h, (0, 5, -6), 9, 21, 5)
    for x in SIDES:
        m.eyes(h, ((x * 5.4, -4, -7), (x * .2, 0, -1), 6), ((x * 9, -5, -1), (x, -.1, -.3), 5), ((x * 3, -8, -5), (x * .2, -.4, -1), 3))
        limb(h, 'feeler', [(x * 5, -8, -3), (x * 17, -26, -9), (x * 23, -23, -33)], [2.6, 1.7], m.dark, sway=7)
        limb(h, 'horn', [(x * 7, -7, 3), (x * 16, -14, 8), (x * 17, -27, 6)], [3.6, 2.2], bones(.08))
        m.scythe(r, (x * 6, -21, -5), 19, 12, 22, 25, 5.4)
        m.scythe(r, (x * 6, -11, -4), 15, 6, 17, 22, 4.6)
    r.child('heart', (0, -12, -9)).anim('pulse', 'x', .08, .2).mid(7, 9, 5, sac(v, NECRO, 4)).mid(4, 5, 7, core(v))
    return m


FISH = tuple('segment%d' % i for i in range(7)) + ('layer0', 'layer1', 'layer2')


@taken('silverfish', 1)
def fish1():
    m = Sculpt('silverfish', 1, [((1, 20, 1), 3), ((0, 22, 6), 2)])
    m.size = 1.1
    b, h = m.on('segment2'), m.on('segment0')
    m.mandibles(h, (0, 23, -4.8), 1.4, 3.4, 1.1)
    m.eyes(h, ((-1.2, 22, -4.6), (-.2, 0, -1), 1), ((1.2, 22, -4.6), (.2, 0, -1), 1))
    for x in SIDES:
        limb(h, 'feeler', [(x * 1, 22, -5), (x * 4, 19, -8), (x * 6, 20, -12)], [.8, .6], m.dark, sway=9)
        for i in range(3):
            limb(b, 'leg', [(x * 2.6, 22, i * 1.4 - .4), (x * 5, 20.6, i * 1.8 - .6), (x * 6.6, 24, i * 2.4 - 1)], [.9, .7], bones(.2), hinge=[('walk', 'y', 20, 1.2, i * 2)])
    # it still has pieces of the wall on it
    b.child('rock', (0, 19.4, 1), (0, 20, 0)).mid(4, 2, 4, hide(STONE, .15))
    eye(b, (0, 18.6, -1), (0, -.4, -1), 2)
    return m


@taken('silverfish', 2)
def fish2():
    m = Sculpt('silverfish', 2)
    m.size = 1.1
    m.hide(*FISH)
    r = m.on('')
    st = hide(STONE, .16)
    crawler(m, r, [(0, 21, -4), (0, 20, 2), (0, 21, 9), (0, 22, 15)], 8, 7, st, st, 5, taper=.6)
    h = r.child('head', (0, 21, -6)).anim('attack', 'x', -20).anim('sway', 'y', 7, .1)
    h.mid(7, 4, 4, st)
    m.eyes(h, ((-2, -.4, -2), (-.2, 0, -1), 2), ((2, -.4, -2), (.2, 0, -1), 2), ((0, -1.6, -1.8), (0, -.3, -1), 1))
    m.mandibles(h, (0, 1, -1.6), 2.6, 5, 1.6)
    for x in SIDES:
        limb(h, 'feeler', [(x * 2, -1.6, -1), (x * 6, -6, -4), (x * 8, -4, -10)], [1, .7], m.dark, sway=9)
        limb(r, 'feeler', [(x * 1, 22, 15), (x * 4, 20, 20), (x * 6, 22, 25)], [1, .7], m.dark, sway=9)
    # a nest in the back
    for i, (x, y, z, s) in enumerate(((-1.4, 16.4, 0, 1.7), (1.6, 16, 3, 2), (-1, 16.6, 6, 1.5))):
        egg(r, (x, y, z), s, i, VENOM, (.3, -1, -.4) if i == 1 else None)
    return m


def isopod(m, b, w, l, n, y, h_, st, legs_, spikes=0, eyes_=0):
    """Broad overlapping plates over many legs."""
    for i in range(n):
        t = i / (n - 1)
        s = w * (.72 + .28 * np.sin(PI * min(t * 1.25 + .12, 1)))
        z = -l / 2 + l * t
        H = h_ * (.7 + .3 * np.sin(PI * (t * .9 + .1)))
        q = b.child('plate', (0, y, z)).anim('sway', 'x', 2.4, .12, -i * .8).anim('walk', 'z', 3, .8, -i * .9)
        L = l / n
        q.box(-s * .42, -H * .5, -L * .5, s * .84, H * .7, L + .6, m.raw)
        q.box(-s * .34, -H, -L * .5 - .5, s * .68, max(1, H * .4), L + 2, st)
        for x in SIDES:
            e = q.child('flank', (x * s * .3, -H * .84, 0), (0, 0, x * 30))
            e.box(0 if x > 0 else -s * .34, 0, -L * .5 - .5, s * .34, max(1, H * .28), L + 2, st)
            f = e.child('flank', (x * s * .32, .2, 0), (0, 0, x * 30))
            f.box(0 if x > 0 else -s * .22, 0, -L * .5 - .5, s * .22, max(1, H * .24), L + 2, st)
            spike(f, (x * s * .2, 1, L * .3), (x * .7, .4, .7), max(2, s * .12), max(1, s * .05))
            g = b.child('leg', (x * s * .34, y - H * .1, z)).anim('walk', 'y', x * 20, 1.1, -i * 1.2)
            G = 24 - (y - H * .1)
            limb(g, 'leg', [(0, 0, 0), (x * legs_ * .6, -legs_ * .3, 0), (x * legs_, G, (t - .5) * legs_)], [max(1, s * .08), max(.8, s * .055)], bones(.12))
        if spikes and i % 2:
            spike(q, (0, -H, 0), (0, -1, .7), spikes, spikes * .3)
        if eyes_ and i % 2 == 0 and i < n - 2:
            for x in SIDES:
                eye(q, (x * s * .2, -H, -L * .3), (x * .3, -.8, -.7), eyes_)


@taken('silverfish', 3)
def fish3():
    m = Sculpt('silverfish', 3)
    m.size = 1.05
    m.hide(*FISH)
    r = m.on('')
    st = hide(STONE, .14)
    isopod(m, r, 19, 30, 8, 19, 9, st, 9, 0, 2)
    h = r.child('head', (0, 17, -17), (6, 0, 0)).anim('attack', 'x', -18).anim('sway', 'y', 6, .08)
    h.mid(15, 6, 6, st).mid(11, 8, 6, st)
    m.eyes(h, ((-3.4, -1, -3), (-.2, 0, -1), 3), ((3.4, -1, -3), (.2, 0, -1), 3), ((-6.4, -2, -2), (-.7, -.2, -1), 2), ((6.4, -2, -2), (.7, -.2, -1), 2), ((0, -3.6, -2.6), (0, -.4, -1), 2))
    m.mandibles(h, (0, 2, -3), 5, 11, 3)
    m.lamprey(h, (0, 2, -3), (0, .3, -1), 2.4)
    for x in SIDES:
        limb(h, 'feeler', [(x * 3, -4, -2), (x * 12, -13, -8), (x * 15, -10, -20)], [1.6, 1], m.dark, sway=8)
        limb(r, 'feeler', [(x * 2, 18, 17), (x * 8, 12, 25), (x * 12, 19, 35)], [1.6, 1], m.dark, sway=8)
    # it carries the wall it came from
    for i, (x, y, z, s, t) in enumerate(((-3, 7, 0, 8, 12), (4, 6, 5, 7, -20), (0, 2, 2, 6, 34), (3, 8, -5, 5, 8))):
        q = r.child('block', (x, y, z), (5 * (-1) ** i, t, 6 * (-1) ** i))
        q.mid(s, s, s, hide(STONE, .06)).mid(s + 1, 1, s + 1, hide(STONE, .2), 0, (0, s * .2, 0))
        if i in (0, 3):
            eye(q, (0, 0, -s / 2), (0, 0, -1), 3)
        else:
            q.child('hole', (0, 0, -s / 2)).mid(3, 3, 1, maw)
            hatchling(q, (0, 0, -s / 2), (0, 0, -1), .8, i)
    return m


@taken('silverfish', 4)
def fish4():
    m = Sculpt('silverfish', 4)
    m.size = 1.0
    m.hide(*FISH)
    r, v = m.on(''), VIOLET
    st = hide(STONE, .13)
    brick_ = lambda f: (f.fill(STONE, bias=np.where(((f.j % 4) == 3) | (((f.i + 4 * ((f.j // 4) % 2)) % 8) == 7), -.3, .06)), f.fill(FLESH, f.noise(f.P, 6, 77) > .8))[0]
    # a stronghold on the move
    isopod(m, r, 44, 66, 11, 12, 21, st, 21, 0, 5)
    h = r.child('head', (0, 6, -38), (8, 0, 0)).anim('attack', 'x', -16).anim('sway', 'y', 5, .06)
    h.mid(35, 13, 14, st).mid(27, 18, 14, st).mid(39, 5, 11, hide(STONE, .06), 0, (0, -6, 1))
    m.lamprey(h, (0, 4, -7), (0, .25, -1), 6.4, 4, 3)
    m.mandibles(h, (0, 5, -7), 12, 27, 7)
    for x in SIDES:
        m.eyes(h, ((x * 7, -3, -7), (x * .1, 0, -1), 7), ((x * 14, -3, -6), (x * .3, 0, -1), 5), ((x * 4, -9, -6), (x * .1, -.3, -1), 4))
        limb(h, 'feeler', [(x * 7, -9, -4), (x * 27, -33, -17), (x * 35, -27, -45)], [3.4, 2.2], m.dark, sway=6)
        limb(r, 'feeler', [(x * 5, 10, 36), (x * 19, -4, 53), (x * 27, 14, 73)], [3.4, 2.2], m.dark, sway=6)
    # towers, windows, tenants
    for i, (x, z, w, hh) in enumerate(((-10, -9, 13, 30), (10, -4, 12, 38), (-7, 11, 12, 23), (9, 14, 13, 26))):
        t = r.child('tower', (x, -8, z), (3 * (-1) ** i, 0, 4 * np.sign(x))).anim('sway', 'z', 1, .08, i)
        t.box(-w / 2, -hh, -w / 2, w, hh, w, brick_).box(-w / 2 - 1, -hh - 2, -w / 2 - 1, w + 2, 3, w + 2, brick_)
        for a in SIDES:
            for c in SIDES:
                t.box(a * w * .42 - 2, -hh - 5, c * w * .42 - 2, 4, 3, 4, brick_)
        for k in range(int(hh // 11)):
            y = -6 - 11 * k
            t.child('window', (0, y, -w / 2)).mid(6, 8, 1, maw)
            if (i + k) % 2:
                eye(t, (0, y, -w / 2), (0, 0, -1), 6)
            else:
                hatchling(t, (0, y, -w / 2), (0, 0, -1), 1.7, i + k)
            t.child('window', (np.sign(x) * w / 2, y, 0)).mid(1, 7, 5, maw)
        lamp(m, t, [(0, -hh - 3, 0), (np.sign(x) * 4, -hh - 10, -3), (np.sign(x) * 5, -hh - 9, -8)], 1.8, 4, v)
    for i in range(7):
        a = i * 2.4
        egg(r, (np.sin(a) * 6 * (1 + i * .16), -11, 4 + np.cos(a) * 6 * (1 + i * .16)), 4 - .2 * i, i, VENOM if i % 2 else v, (np.sin(a) * .6, -1, -.5) if i % 3 == 0 else None)
    return m


# ================================================================ cave spider: it became its venom
SL = tuple('%s_%s_leg' % (s, p) for s in ('left', 'right') for p in ('front', 'middle_front', 'middle_hind', 'hind'))


@taken('cave_spider', 1)
def cave1():
    m = Sculpt('cave_spider', 1, [((2, 13, -11), 3), ((3, 12, 8), 5), ((-3, 14, 0), 3)])
    b, h = m.on('body1'), m.on('head')
    m.sacs(b, [((-3, 11, 7), 2.6), ((2, 10.6, 10), 3.2), ((4, 12, 5), 2), ((-3, 12, 12), 2)])
    m.eyes(h, ((3, 12, -11), (.2, -.1, -1), 3))
    m.mandibles(h, (0, 18, -10.6), 3, 6, 1.6)
    for x in SIDES:
        spike(b, (x * 5, 13, 9), (x, -.6, .3), 5, 1.4)
    return m


@taken('cave_spider', 2)
def cave2():
    m = Sculpt('cave_spider', 2, [((2, 13, -11), 4), ((-3, 14, 0), 4)])
    m.hide('body1')
    b, h = m.on('body1'), m.on('head')
    # the abdomen is a flask
    f = b.child('flask', (0, 11, 11), (-14, 0, 0)).anim('pulse', 'x', .04, .13)
    f.mid(14, 12, 16, sac(VENOM, NECRO, 5)).mid(11, 14, 13, sac(VENOM, NECRO, 5)).mid(7, 7, 18, core(VENOM))
    for i in range(4):
        for x in SIDES:
            limb(b, 'rib', [(x * 2, 4 + i, 5 + 4 * i), (x * 8, 7 + i, 5 + 4 * i), (x * 6, 16 + i * .5, 5 + 4 * i)], [1.6, 1.2], bones(.12))
    q = f.child('meal', (0, -1, -3), (0, 0, 20))
    m.skull(q, (0, 2, 0), 5, 5, 5, 0, crown=False, eyes=2, teeth_h=1)
    m.tail(b, [(0, 12, 19), (0, 7, 25), (0, 0, 24)], 3, 1.6, 'sting')
    m.eyes(h, ((-2.4, 12, -11), (-.2, -.1, -1), 3), ((2.4, 12, -11), (.2, -.1, -1), 3), ((0, 11, -8), (0, -1, -.4), 2))
    m.mandibles(h, (0, 17.6, -10.6), 3.6, 9, 2.2)
    m.jaw(h, (0, 17, -8), 6, 5, m.pelt('head', .3), 24, thick=1, teeth_h=2)
    for l in SL:
        x = 1 if l.startswith('left') else -1
        z = m.zone(l)
        spike(m.on(l), z(x * .1, .05, .5 * (1 if 'hind' in l else -1) * -1), (x * .3, -1, 0), 5, 1.4)
    return m


@taken('cave_spider', 3)
def cave3():
    m = Sculpt('cave_spider', 3)
    m.hide(*SL, 'body0', 'body1', 'head')
    r = m.on('')
    black = hide(m.mat('body1'), .12)
    # long legs, small body, big appetite
    b = r.child('body', (0, -12, 0)).anim('sway', 'py', 1.2, .09)
    b.mid(9, 7, 10, black).mid(7, 9, 8, m.dark)
    h = b.child('head', (0, 1, -6), (10, 0, 0)).anim('attack', 'x', 20).anim('sway', 'y', 8, .07)
    h.mid(9, 7, 7, black)
    m.eyes(h, ((-2.4, -1, -3.4), (-.1, 0, -1), 3), ((2.4, -1, -3.4), (.1, 0, -1), 3), ((-4, -2.4, -1), (-.8, -.3, -1), 2), ((4, -2.4, -1), (.8, -.3, -1), 2), ((0, -3.4, -2.6), (0, -.5, -1), 2))
    m.flower(h, (0, 2.6, -2.6), (0, .7, -1), 2.4, 6, 5, None, 3.6, 40)
    m.mandibles(h, (0, 2.6, -2.6), 4.6, 12, 2.6)
    f = b.child('flask', (0, 3, 11), (24, 0, 0)).anim('pulse', 'x', .04, .13)
    f.mid(15, 17, 15, sac(VENOM, NECRO, 5)).mid(12, 20, 12, sac(VENOM, NECRO, 5)).mid(8, 9, 17, core(VENOM))
    for i in range(3):
        hatchling(f, ((i - 1) * 4, 2 + 3 * (i % 2), 6), ((i - 1) * .5, .4, 1), 1.1, i)
    for x in SIDES:
        for i in range(3):
            limb(f, 'rib', [(x * 1, -10, -4 + 5 * i), (x * 9, -6, -4 + 5 * i), (x * 8, 6, -4 + 5 * i)], [1.8, 1.3], bones(.12))
        for i, (hz, fz, fx) in enumerate(((-4, -27, 19), (-1, -9, 29), (2, 11, 29), (4, 30, 20))):
            m.stilt(r, (x * 4, -12, hz), 13, 22, (x * fx, 24, fz), 2.6, x + i * 1.6, 14)
    m.tail(b, [(0, 11, 14), (0, 19, 16), (0, 24, 11), (0, 24, 3)], 3.4, 1.8, 'sting')
    return m


@taken('cave_spider', 4)
def cave4():
    m = Sculpt('cave_spider', 4)
    m.size = 1.3
    m.hide(*SL, 'body0', 'body1', 'head')
    r, v = m.on(''), VIOLET
    black = hide(m.mat('body1'), .12)
    # you walk between its legs long before you see it
    b = r.child('body', (0, -39, 0)).anim('sway', 'py', 2, .07)
    b.mid(18, 13, 20, black).mid(14, 17, 16, m.dark)
    m.spine(b, [(0, -7, -8), (0, -9, 0), (0, -7, 9)], 5, 9, 3, 7, up=(0, -1, .3), sides=5)
    h = b.child('head', (0, 2, -13), (12, 0, 0)).anim('attack', 'x', 22).anim('sway', 'y', 7, .06)
    h.mid(18, 13, 13, black).mid(14, 15, 12, black)
    for x in SIDES:
        m.eyes(h, ((x * 4.4, -2, -6.6), (x * .1, 0, -1), 6), ((x * 8, -5, -4), (x * .6, -.3, -1), 4), ((x * 3, -7, -5), (x * .1, -.5, -1), 3), ((x * 9, 1, -2), (x, 0, -.4), 3))
        limb(h, 'horn', [(x * 5, -7, 0), (x * 12, -14, 2), (x * 12, -26, -1)], [3.4, 2], bones(.08))
    m.flower(h, (0, 5, -5), (0, .8, -1), 5, 12, 6, None, 6, 42, tongue=8)
    m.mandibles(h, (0, 5, -5), 9, 24, 5)
    f = b.child('flask', (0, -1, 24), (16, 0, 0)).anim('pulse', 'x', .03, .12)
    f.mid(31, 31, 31, sac(VENOM, NECRO, 5)).mid(25, 37, 25, sac(VENOM, NECRO, 5)).mid(16, 18, 35, core(VENOM)).mid(12, 40, 12, core(v))
    for x in SIDES:
        for i in range(4):
            limb(f, 'rib', [(x * 2, -20, -11 + 8 * i), (x * 18, -12, -11 + 8 * i), (x * 17, 9, -11 + 8 * i), (x * 7, 19, -11 + 8 * i)], [3.6, 3, 2], bones(.1))
        eye(f, (x * 16, -2, 2), (x, 0, 0), 7)
    for i in range(6):
        a = i * PI / 3
        hatchling(f, (np.sin(a) * 9, np.cos(a) * 9, 16), (np.sin(a) * .5, np.cos(a) * .5, 1), 1.9, i)
    m.tail(b, [(0, 14, 32), (0, 29, 36), (0, 39, 24), (0, 38, 6), (0, 33, -10)], 7, 3.4, 'sting')
    # the larder
    for i, (x, z, l) in enumerate(((-9, -4, 15), (9, 0, 21), (-7, 10, 25), (8, 13, 13))):
        q = b.child('thread', (x, 6, z)).anim('sway', 'z', 5, .06, i).anim('sway', 'x', 4, .05, i)
        q.box(-.5, 0, -.5, 1, l, 1, bone(0, 1, 0))
        k = q.child('cocoon', (0, l, 0))
        w = strata(STONE_WEB, NECRO, 2)
        k.box(-3, 0, -3, 6, 13, 6, w).box(-2, -2, -2, 4, 17, 4, w)
        m.skull(k, (0, 7, -1), 5, 5, 4, 0, crown=False, eyes=2, teeth_h=1)
    for x in SIDES:
        for i, (hz, fz, fx) in enumerate(((-7, -56, 33), (-2, -19, 52), (3, 21, 53), (7, 60, 36))):
            m.stilt(r, (x * 8, -38, hz), 26, 42, (x * fx, 24, fz), 5.4, x + i * 1.6, 11)
        m.scythe(b, (x * 7, 3, -8), 13, 5, 20, 24, 4.4)
    return m


STONE_WEB = Mat('#8a8698 #b4b0c0 #d6d3de #f0eef4 #ffffff', base=.55, noise=.16)
