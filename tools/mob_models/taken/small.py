"""Cat, ocelot, fox, rabbit, armadillo, turtle, chicken, parrot, bat, bee, frog, tadpole, axolotl."""
from anatomy import *  # noqa: F401,F403
from taken import taken

LEGS4 = ('right_front_leg', 'left_front_leg', 'right_hind_leg', 'left_hind_leg')
FRONT, HIND = LEGS4[:2], LEGS4[2:]
SIDES = (-1, 1)


# ================================================================ cat: the tail does the thinking
@taken('cat', 1)
def cat1():
    m = Sculpt('cat', 1, [((2, 16, -2), 4), ((-2, 17, 5), 4), ((0, 14, 2), 4), ((1, 13, -12), 2)])
    m.hide('tail1', 'tail2')
    b, h, r = m.on('body'), m.on('head'), m.on('')
    m.tail(r, [(0, 15, 8), (0, 12, 13), (0, 5, 14), (0, 0, 9)], 2, 1.4, 'sting', -30, n=5)
    m.eyes(h, ((0, 12.4, -11.6), (0, -.5, -1), 2), ((2.4, 14, -11), (1, -.1, -.6), 2))
    for x in SIDES:
        spike(h, (x * 1.6, 12.2, -8.6), (x * .5, -1, .2), 3, 1.3)
        tentacle(h, (x * 1.6, 15.8, -13), (x, .2, -.5), 3, 2, .9, .5, (0, 8 * x), 14, x)
    m.spine(b, [(0, 14, -5), (0, 14, 7)], 6, 3, 1.1)
    m.bulge(b, m.zone('body'), (.8, .5, .3), 2)
    return m


@taken('cat', 2)
def cat2():
    m = Sculpt('cat', 2, [((2, 16, -2), 6), ((-2, 17, 5), 6), ((0, 14, 2), 5), ((1, 13, -12), 3)])
    m.hide('tail1', 'tail2').lift(FRONT, 2, .6, 1.4).lift(HIND, 1, .6, 1.4)
    m.pose('body', (0, -1.6, 0)).pose('head', (0, -2.6, -.4))
    b, h = m.on('body'), m.on('head')
    m.tail(b, [(0, 15, 8), (0, 11, 15), (0, 1, 18), (0, -8, 12), (0, -9, 4)], 3.4, 2, 'sting', -34, n=6)
    for x in SIDES:
        m.jaw(h, (x * .9, 15.4, -9), 2, 5, m.pelt('head', .4), 28, turn=x * -18)
        m.eyes(h, ((x * 2.2, 13.6, -11.6), (x * .8, -.2, -1), 2))
        limb(h, 'horn', [(x * 1.6, 12.4, -9), (x * 3, 9, -9), (x * 2.6, 6, -11)], [1.8, 1.2], bones(.12))
        plate(b, (x * 1.8, 14.6, -4.6), (0, 0, x * 24), 4, 2, 5, .3, glow_mat=m.lum)
    m.eyes(h, ((0, 12.2, -12), (0, -.4, -1), 3))
    m.ribs(b, m.zone('body'), 5, .2, .95, -.5, .7, 1.6, .9, .5, 3)
    m.brawn(*FRONT, grow=1)
    m.feet(*LEGS4, length=3, w=.9)
    return m


@taken('cat', 3)
def cat3():
    m = Sculpt('cat', 3, [((0, 16, 0), 12)])
    m.hide('tail1', 'tail2', 'head').lift(LEGS4, 3, 1.4, 1.6)
    m.legs('crab', *LEGS4, w=1.1, spikes=4)
    m.pose('body', (0, -3, 0), (0, 0, 0), (1.5, 1.2, 1.1)).pose('head', (0, -3, -2))
    b, h = m.on('body'), m.on('head')
    # half scorpion
    for i in range(5):
        plate(b, (0, 14 - (i % 2) * .4, -5 + 3.2 * i), (8, 0, 0), 5, 2, 4, .25, glow_mat=m.lum)
    for x in SIDES:
        for i in range(2):
            m.stilt(b, (x * 2, 18, -1 + 5 * i), 5, 4, (x * 9, 26, -3 + 9 * i), 1.5, x + i, spikes=False)
        # pincers
        P = [(x * 2, 18, -6), (x * 8, 14, -9), (x * 9, 17, -15)]
        e = limb(b, 'pincer', P, [2.6, 2.4], lambda i, n: (m.raw, m.hard)[i], joint=m.raw, sway=4, hinge=[('attack', 'y', x * 24)])[-1]
        q = e.child('claw', (0, 6, 0), aim_down(0))
        q.mid(4, 3, 4, m.hard)
        limb(q, 'nip', [(-1.4, 0, -1), (-3, 0, -5), (-.6, 0, -9)], [2, 1.3], bones(.1))
        limb(q, 'nip', [(1.4, 0, -1), (3, 0, -5), (.6, 0, -9)], [2, 1.3], bones(.1))
    m.tail(b, [(0, 15, 8), (0, 12, 16), (0, 0, 21), (0, -13, 15), (0, -16, 5)], 5, 3, 'sting', -34, n=7)
    s = m.skull(h, (0, 17, -8), 6, 6, 5, 3, turn=(8, 0, 0), eyes=2)
    for x in SIDES:
        spike(s, (x * 2, -5.4, -1), (x * .6, -1, .1), 5, 2)
        m.eyes(s, ((x * 3, -3, -3), (x, -.1, -.4), 2))
    m.jaw(h, (0, 17.4, -8.6), 5, 7, m.pelt('head', .5), 28)
    m.ribs(b, m.zone('body'), 5, .3, 1, -.5, .7, 1.8, 1, .4, 3)
    return m


@taken('cat', 4)
def cat4():
    v = VIOLET
    m = Sculpt('cat', 4, [((0, 16, 0), 16)])
    m.hide('tail1', 'tail2', 'head', 'body', *LEGS4)
    r = m.on('')
    # the cat rides on what its tail turned into
    m.mass(r, (0, 8, -2), 17, 11, 16)
    m.mass(r, (0, 8, 10), 14, 10, 12, phase=2)
    for i in range(6):
        w = 17 - i * 1.4
        plate(r, (0, 2.4 - (i % 2) * .8, -8 + 4.4 * i), (8, 0, 0), w, 4, 6, .22, glow_mat=v)
        spike(r, (0, 1, -7 + 4.4 * i), (0, -1, .7), 7, 2.4)
    for x in SIDES:
        for i in range(4):
            m.stilt(r, (x * 7, 10, -7 + 6 * i), 11, 11, (x * (22 + 2 * (i in (1, 2))), 24, -16 + 13 * i), 3, x + i)
        P = [(x * 7, 9, -8), (x * 19, 0, -14), (x * 21, 5, -26)]
        e = limb(r, 'pincer', P, [5.4, 5], lambda i, n: (m.raw, m.hard)[i], joint=m.raw, sway=4, hinge=[('attack', 'y', x * 26)])[-1]
        q = e.child('claw', (0, 13, 0), aim_down(0))
        q.mid(10, 7, 9, m.hard)
        for s in SIDES:
            limb(q, 'nip', [(s * 3, 0, -3), (s * 8, 0, -11), (s * 5, 0, -18), (s * .8, 0, -22)], [5, 4, 2.4], bones(.08), hinge=[('sway', 'y', s * 7, .1), ('attack', 'y', s * -20)])
    m.tail(r, [(0, 6, 15), (0, 0, 27), (0, -16, 33), (0, -32, 25), (0, -38, 10), (0, -34, 0)], 9, 5, 'sting', -36, n=9)
    # face
    m.neck(r, [(0, 7, -8), (0, 3, -14), (0, 1, -17)], 9, 7)
    s = m.skull(r, (0, 3, -15), 11, 10, 8, 5, turn=(6, 0, 0), eyes=4, teeth_h=3)
    for x in SIDES:
        limb(s, 'ear', [(x * 4, -9, -2), (x * 7, -16, -2), (x * 6, -23, -5)], [4, 2.6], bones(.12))
        m.eyes(s, ((x * 5.6, -5, -5), (x, -.1, -.4), 4), ((x * 2, -9.4, -7), (x * .2, -.6, -1), 3))
        m.jaw(r, (x * 2.6, 3.6, -15), 5, 13, m.pelt('head', .5), 32, turn=x * -18, teeth_h=3)
    r.child('fur', (0, 1, -3)).mid(13, 6, 10, m.pelt('body', .35))
    m.sacs(r, [((4, 13, 0), 3.4), ((-4, 13, 2), 3.4), ((0, 13, 9), 4)], v)
    return m


# ================================================================ ocelot: made of edges
def blade(b, p, d, length, w=2.0, **k):
    """A flat curved sword of bone."""
    d = unit(np.array(d, float))
    p = np.array(p, float)
    side = unit(np.cross(d, V(0, 0, 1)) if abs(d[2]) < .9 else np.cross(d, V(0, 1, 0)))
    up = np.cross(side, d)
    return limb(b, 'blade', [p, p + d * length * .55 + up * length * .1, p + d * length], [w, w * .7], bones(.1), flat=.4, **k)


@taken('ocelot', 1)
def ocelot1():
    m = Sculpt('ocelot', 1, [((2, 16, -2), 4), ((-2, 17, 5), 4), ((0, 14, 2), 4), ((-1, 13, -12), 2)])
    b, h = m.on('body'), m.on('head')
    for i in range(4):
        blade(b, (0, 14.4, -5 + 3.6 * i), (0, -.7, 1), 5, 1.6)
    for l in FRONT:
        z = m.zone(l)
        blade(m.on(l), z(0, .5, .8), (0, -.4, 1), 4, 1.4)
    for x in SIDES:
        m.eyes(h, ((x * 2.2, 14, -11), (x, -.1, -.7), 2))
        blade(h, (x * 2, 12.6, -8), (x * .5, -.8, .8), 4, 1.3)
    fang_row(h, (0, 16.4, -13.2), (0, 0, 0), 3, 2, 1)
    m.sacs(b, [((2.2, 17, 3), 1.2), ((2.3, 18, 5), 1)])
    return m


@taken('ocelot', 2)
def ocelot2():
    m = Sculpt('ocelot', 2, [((2, 16, -2), 6), ((-2, 17, 5), 6), ((0, 14, 2), 5), ((-1, 13, -12), 3)])
    m.lift(LEGS4, 2, .6, 1.3)
    m.pose('body', (0, -2, 0)).pose('head', (0, -2, -.4)).pose('tail1', (0, -2, 0)).pose('tail2', (0, -2, 0))
    b, h = m.on('body'), m.on('head')
    for x in SIDES:
        m.scythe(b, (x * 1.6, 15, -4), 5, 6, 5, 9, 1.8)
        m.jaw(h, (x * .9, 15.4, -9), 2, 6, m.pelt('head', .3), 26, turn=x * -20)
        m.eyes(h, ((x * 2.2, 13.8, -11), (x, -.1, -.8), 2), ((x * 1.4, 12.4, -11.8), (x * .4, -.4, -1), 2))
        blade(h, (x * 2, 12.6, -8), (x * .5, -.8, .8), 7, 1.8)
    for i in range(5):
        blade(b, (0, 14.4, -5 + 3 * i), (0, -.7, 1), 7, 2)
    t = m.on('tail2')
    blade(t, (0, 19, 20), (0, -.1, 1), 8, 2.2)
    for i in range(3):
        blade(t, (0, 18.4, 14 + 2.4 * i), (0, -1, .8), 4, 1.4)
    m.ribs(b, m.zone('body'), 5, .2, .95, -.5, .7, 1.4, .8, .5, 3)
    m.feet(*LEGS4, length=3, w=.8)
    return m


@taken('ocelot', 3)
def ocelot3():
    m = Sculpt('ocelot', 3, [((0, 16, 0), 8)])
    m.hide('head', 'tail1', 'tail2').lift(LEGS4, 7, 1.4, 1.4)
    m.legs('hock', *LEGS4, w=1.2, spikes=5)
    m.pose('body', (0, -7, 0), (-8, 0, 0), (1.3, 1.1, 1.25)).pose('head', (0, -10, -3))
    b, h = m.on('body'), m.on('head')
    # the face is a flower of knives
    m.neck(h, [(0, 17, -6), (0, 14, -10), (0, 14, -13)], 5, 4)
    q = h.child('face', (0, 14, -14), (8, 0, 0))
    q.mid(5, 5, 3, m.pelt('head', .4)).mid(3, 3, 1, core(m.lum), 0, (0, 0, -1.8))
    for i in range(6):
        a = 60 * i + 30
        p = q.child('ring', (0, 0, -1), (0, 0, a)).child('petal', (0, -2, 0), (-46, 0, 0)).anim('attack', 'x', 34).anim('sway', 'x', 5, .13, i)
        p.box(-1.5, -1, -5, 3, 1, 5, m.pelt('head', .4)).box(-1, -.4, -5, 2, 1, 5, maw)
        limb(p, 'blade', [(0, -.4, -4.6), (0, -.6, -8), (0, .8, -11)], [2.2, 1.5], bones(.1), flat=.5)
    for x in SIDES:
        m.eyes(h, ((x * 2.6, 12, -12.4), (x, -.4, -.6), 2), ((x * 2.8, 15, -11), (x, .1, -.4), 2))
        m.scythe(b, (x * 1.6, 15, -5), 8, 8, 8, 15, 2.6)
        m.scythe(b, (x * 1.6, 15, 0), 9, 4, 3, 13, 2.2, phase=2)
        blade(h, (x * 2, 12, -11), (x * .5, -.9, .6), 10, 2.4)
    for i in range(6):
        blade(b, (0, 14.4, -6 + 2.8 * i), (0, -.7, 1), 9 - abs(i - 2), 2.4)
    m.tail(b, [(0, 15, 8), (0, 14, 15), (0, 9, 21), (0, 2, 23)], 2.6, 2, 'blade', plates=False)
    return m


@taken('ocelot', 4)
def ocelot4():
    v = VIOLET
    m = Sculpt('ocelot', 4, [((0, 16, 0), 10)])
    m.hide('head', 'tail1', 'tail2', 'body').lift(LEGS4, 14, 4, 2.6)
    m.legs('hock', *LEGS4, w=1.2, spikes=5)
    r = m.on('')
    # lean, long, and every edge has been sharpened
    for i, (y, z, w, h_, d) in enumerate(((2, -8, 13, 13, 12), (0, 2, 10, 10, 12), (2, 11, 12, 11, 10))):
        m.mass(r, (0, y, z), w, h_, d, m.pelt('body', .35) if i == 1 else None, phase=i)
    m.neck(r, [(0, -1, -12), (0, -7, -18), (0, -8, -24)], 8, 6)
    q = r.child('face', (0, -8, -25), (8, 0, 0)).anim('attack', 'z', 40)
    q.mid(8, 8, 5, m.pelt('head', .4)).mid(5, 5, 1, core(v), 0, (0, 0, -3)).anim('sway', 'z', 8, .05)
    for i in range(8):
        a = 45 * i + 22
        p = q.child('ring', (0, 0, -2), (0, 0, a)).child('petal', (0, -3.4, 0), (-44, 0, 0)).anim('attack', 'x', 34).anim('sway', 'x', 4, .13, i)
        p.box(-2, -1, -8, 4, 2, 8, m.pelt('head', .45)).box(-1.5, .6, -8, 3, 1, 8, maw)
        limb(p, 'blade', [(0, 0, -7), (0, -.6, -13), (0, 1.6, -19 + 3 * (i % 2))], [3.4, 2.4], bones(.08), flat=.5)
    for x in SIDES:
        m.eyes(r, ((x * 4.4, -11, -22), (x, -.5, -.6), 3), ((x * 4.6, -7, -20), (x, 0, -.4), 4), ((x * 3, -13, -19), (x * .7, -1, -.3), 3))
        for k, (o, u, f, d, w) in enumerate(((15, 17, 18, 30, 4.6), (18, 11, 10, 26, 4), (18, 5, 0, 22, 3.4))):
            m.scythe(r, (x * 5, -3, -10 + 5 * k), o, u, f, d, w, phase=k * 1.4 + x)
        plate(r, (x * 6, -5, -8), (0, 0, x * 26), 7, 3, 11, .25, glow_mat=v)
        blade(r, (x * 3, -11, -18), (x * .5, -.9, .7), 20, 4)
        blade(r, (x * 5, -5, 9), (x * .7, -.6, 1), 14, 3.4)
    for i in range(8):
        blade(r, (0, -5 + (i > 1) * 1.4, -11 + 3.4 * i), (0, -.75, 1), 18 - abs(i - 3) * 1.6, 4)
    m.ribs(r, Zone_((-5, -4, -3), (5, 6, 8)), 5, .2, 1.05, -.8, .8, 2.6, 1.4, .4, 3)
    m.tail(r, [(0, 0, 15), (0, -1, 26), (0, -9, 36), (0, -22, 38)], 5, 3.4, 'blade', plates=False)
    return m


# ================================================================ fox: follow the light
def lure(m, b, pts, w0, w1, petals, l, mat=None, n=None, phase=0):
    """A bushy tail that opens at the end."""
    P = curve(pts, n or max(3, len(pts)))
    k = len(P) - 1
    fur = m.pelt('body/tail', .22)
    parts = limb(b, 'tail', P, [w0 + (w1 - w0) * np.sin((i + .6) / k * PI) for i in range(k)], fur, sway=6, speed=.07, phase=phase, joint=fur, hinge=[('sway', 'y', 9, .06, phase), ('attack', 'x', -14)])
    L = np.linalg.norm(P[-1] - P[-2])
    e = parts[-1].child('lure', (0, L, 0), aim_down(phase * 40))
    r = max(1.2, w0 * .45)
    m.flower(e, (0, 0, 0), (0, 0, -1), r, l, petals, m.raw, None, 50, 24, mat or m.lum, tongue=0)
    return e


@taken('fox', 1)
def fox1():
    m = Sculpt('fox', 1, [((3, 15, 3), 4), ((-3, 17, 6), 4), ((0, 13.4, 1), 4), ((-2, 16, -8), 2)])
    b, h, t = m.on('body'), m.on('head'), m.on('body/tail')
    # the tip of the tail looks back
    eye(t, (0, 15.6, 18), (0, -.1, 1), 4)
    for i in range(4):
        a = i * PI / 2 + .8
        spike(t, (np.sin(a) * 2, 15.7 + np.cos(a) * 2, 17), (np.sin(a) * .7, np.cos(a) * .7, 1), 4, 1.3)
    m.eyes(h, ((3.6, 16.6, -7), (1, -.1, -.5), 3), ((0, 14.4, -7), (0, -.7, -1), 2))
    m.jaw(h, (0, 20, -6), 4, 5, m.pelt('head', .3), 16, teeth_h=1)
    m.spine(b, [(0, 13.4, -1), (0, 13.4, 8)], 5, 3, 1.2)
    for x in SIDES:
        tentacle(h, (x * 2, 19.6, -10), (x, .3, -.6), 3, 2, .9, .5, (0, 8 * x), 13, x)
    m.bulge(b, m.zone('body'), (.9, .4, .3), 2)
    return m


@taken('fox', 2)
def fox2():
    m = Sculpt('fox', 2, [((3, 15, 3), 6), ((-3, 17, 6), 6), ((0, 13.4, 1), 6), ((-2, 16, -8), 4)])
    m.hide('body/tail').lift(LEGS4, 2, .4, 1.4)
    m.pose('body', (0, -2, 0)).pose('head', (0, -2.4, -.4))
    b, h = m.on('body'), m.on('head')
    lure(m, b, [(0, 15, 8.6), (0, 14, 14), (0, 7, 18), (0, -1, 16)], 4, 6, 5, 5)
    for x in SIDES:
        m.jaw(h, (x * 1.2, 19.4, -6), 2, 7, m.pelt('head', .4), 26, turn=x * -14)
        m.eyes(h, ((x * 3.4, 16.8, -7.4), (x, -.1, -.7), 3))
        limb(h, 'horn', [(x * 3, 13, -6), (x * 4.6, 9, -5), (x * 4, 6, -7)], [2, 1.3], bones(.12))
    m.eyes(h, ((0, 14.4, -7.4), (0, -.6, -1), 3))
    m.ribs(b, m.zone('body'), 4, .1, .95, -.6, .6, 1.8, 1, .5, 3)
    m.spine(b, [(0, 13.4, -1), (0, 13.4, 8)], 5, 5, 1.6, 4)
    m.feet(*LEGS4, length=3, w=.9)
    return m


@taken('fox', 3)
def fox3():
    m = Sculpt('fox', 3, [((0, 16, 2), 9)])
    m.hide('body/tail', 'head').lift(LEGS4, 6, 1.4, 1.6)
    m.legs('hock', *LEGS4, w=1.1, spikes=4)
    m.pose('body', (0, -6, 0), (0, 0, 0), (1.25, 1.15, 1.2)).pose('head', (0, -9, -3))
    b, h = m.on('body'), m.on('head')
    # three lights, and only one of them is the way out
    lure(m, b, [(0, 15, 8), (0, 12, 15), (0, 2, 19), (0, -8, 14)], 5, 7, 5, 6, FIRE)
    for i, x in enumerate(SIDES):
        lure(m, b, [(x * 1.6, 15.6, 8), (x * 8, 13, 15), (x * 14, 5, 18), (x * 14, -3, 14)], 4.4, 6, 5, 5, TEAL if x > 0 else VENOM, phase=i + 1)
    m.neck(h, [(0, 18, -1), (0, 17, -4), (0, 17, -6)], 6, 5)
    s = m.skull(h, (0, 19, -4), 7, 6, 5, 6, turn=(6, 0, 0), eyes=2)
    m.jaw(h, (0, 19.4, -4.6), 5, 10, m.pelt('head', .45), 28, tongue=4)
    for x in SIDES:
        q = s.child('ear', (x * 2.6, -5, -1), (-8, 0, x * 16))
        q.box(-1.5, -6, -.5, 3, 7, 1, m.pelt('head/left_ear', .3)).box(-1, -5, -.8, 2, 5, 1, maw)
        m.eyes(s, ((x * 3.4, -3, -3), (x, -.1, -.4), 2))
        limb(s, 'horn', [(x * 1.4, -5.6, -3), (x * 2.4, -10, -3), (x * 1.6, -14, -6)], [2, 1.3], bones(.12))
    m.ribs(b, m.zone('body'), 5, .1, 1, -.7, .7, 2.2, 1.2, .4, 3)
    m.spine(b, [(0, 13.4, -2), (0, 13.2, 8)], 6, 7, 2, 5)
    m.sacs(b, [((0, 19.6, 1), 2), ((0, 19.6, 5), 2.2)])
    return m


@taken('fox', 4)
def fox4():
    v = VIOLET
    m = Sculpt('fox', 4, [((0, 16, 2), 14)])
    m.hide('body/tail', 'head', 'body').lift(LEGS4, 14, 5, 2.4)
    m.legs('hock', *LEGS4, w=1.2, spikes=5)
    r = m.on('')
    fur = m.pelt('body', .3)
    m.mass(r, (0, 2, -3), 14, 13, 12)
    m.mass(r, (0, 2, 7), 12, 11, 12, fur, phase=1)
    # nine tails. each one shows somebody something they want
    mats = (FIRE, TEAL, VENOM, VIOLET, FIRE, TEAL, VENOM, VIOLET, FIRE)
    for i in range(9):
        a = np.radians(-84 + 21 * i)
        c, e = np.sin(a), np.cos(a)
        lure(m, r, [(c * 3, 1 - e * 2, 11), (c * 13, -3 - e * 7, 21), (c * 25, -7 - e * 20, 23), (c * 31, -10 - e * 31, 15)], 5, 7.6, 5, 7, mats[i], n=4, phase=i)
    m.neck(r, [(0, 0, -7), (0, -5, -12), (0, -7, -17)], 8, 7, fur)
    s = m.skull(r, (0, -5, -15), 11, 10, 8, 9, turn=(8, 0, 0), eyes=4, teeth_h=3)
    m.eyes(s, ((0, -8.4, -8), (0, -.5, -1), 4))
    for x in SIDES:
        m.jaw(r, (x * 2.4, -4.4, -16), 4, 15, m.pelt('head', .5), 32, turn=x * -13, teeth_h=3)
        q = s.child('ear', (x * 4.4, -8, -1), (-8, 0, x * 20))
        q.box(-2.5, -11, -1, 5, 12, 2, m.pelt('head/left_ear', .3)).box(-1.5, -9, -1.6, 3, 9, 1, maw)
        limb(s, 'horn', [(x * 2.4, -9.4, -4), (x * 5, -17, -4), (x * 3, -25, -9)], [3.4, 2.2], bones(.1))
        m.eyes(s, ((x * 5.6, -5, -5), (x, -.1, -.4), 3))
        m.scythe(r, (x * 6, -1, -7), 9, 7, 13, 17, 3.2)
        plate(r, (x * 6.4, -4, -3), (0, 0, x * 26), 7, 3, 9, .25, glow_mat=v)
    m.ribs(r, Zone_((-6, -3, 0), (6, 8, 12)), 5, .15, 1.05, -.8, .8, 3, 1.6, .35, 3)
    m.sacs(r, [((0, 8.6, -4), 3), ((0, 8.4, 2), 3.4), ((0, 8, 8), 3)], v)
    m.spine(r, [(0, -4, -8), (0, -4, 2), (0, -3, 10)], 7, 9, 2.8, 8)
    return m


# ================================================================ rabbit: it heard them coming first
EARS = ('body/head/left_ear', 'body/head/right_ear')
RF = ('body/frontlegs/right_front_leg', 'body/frontlegs/left_front_leg')
RH = ('backlegs/right_hind_leg/right_haunch', 'backlegs/left_hind_leg/left_haunch')


@taken('rabbit', 1)
def rabbit1():
    m = Sculpt('rabbit', 1, [((3, 17, 3), 4), ((-3, 19, 0), 4), ((0, 14, 4), 4), ((2, 13, -5), 2)])
    b, h = m.on('body'), m.on('body/head')
    for x in SIDES:
        e = m.on(EARS[x < 0])
        blade(e, (x * 1.5, 7.6, 0), (x * .3, -1, .3), 7, 2)
        m.eyes(e, ((x * 1.5, 10, -1.4), (x * .2, 0, -1), 2))
    m.eyes(h, ((2.6, 13.4, -4), (1, -.1, -.5), 2))
    fang_row(h, (0, 16.4, -6.2), (0, 0, 0), 2, 3, 1)
    m.bulge(b, m.zone('body'), (.5, .1, .5), 2.6)
    m.sacs(b, [((-3.8, 17, 2), 1.5), ((-4, 19, 4), 1.2)])
    m.spine(b, [(0, 14.4, 1), (0, 16, 6)], 4, 3, 1.2)
    return m


@taken('rabbit', 2)
def rabbit2():
    m = Sculpt('rabbit', 2, [((3, 17, 3), 6), ((-3, 19, 0), 6), ((0, 14, 4), 6), ((2, 13, -5), 3)])
    m.hide(*EARS)
    m.pose('body', (0, -1, 0), (-12, 0, 0))
    b, h = m.on('body'), m.on('body/head')
    for x in SIDES:
        # ears that cut
        P = [(x * 1.4, 11.4, 0), (x * 4, 5, 1), (x * 5, -1, -2), (x * 3.4, -5, -8)]
        limb(h, 'ear', P, [2.4, 2.6, 1.8], lambda i, n: (m.pelt('body/head', .3), bones(.2)(i, n), bones(.1)(i, n))[i], flat=.5, hinge=[('attack', 'x', 50), ('sway', 'x', 5, .1, x)])
        m.eyes(h, ((x * 2.6, 13.4, -4), (x, -.1, -.6), 3))
        m.jaw(h, (x * .9, 15.6, -3.4), 2, 4, m.pelt('body/head', .4), 30, turn=x * -20)
        # hind legs like a locust's
        m.stilt(b, (x * 3.4, 19, 4), 5, 8, (x * 7, 25, 0), 2.4, x, spread=8)
    m.ribs(b, m.zone('body'), 4, .2, .9, -.3, .7, 1.8, 1, .5, 3)
    m.spine(b, [(0, 14.4, 1), (0, 15, 4), (0, 17, 7)], 5, 5, 1.6, 4)
    b.child('belly', (0, 21, 1)).anim('pulse', 'x', .08, .14).mid(5, 4, 6, sac(VENOM))
    m.feet(*RF, length=2.6, w=.8)
    return m


@taken('rabbit', 3)
def rabbit3():
    m = Sculpt('rabbit', 3, [((0, 17, 2), 9)])
    m.hide(*EARS, *RF, *RH, 'body/head')
    m.pose('body', (0, -7, 0), (-26, 0, 0), (1.3, 1.25, 1.3))
    b, r = m.on('body'), m.on('')
    for x in SIDES:
        # great folded legs
        limb(r, 'thigh', [(x * 4, 12, 4), (x * 9, 15, -5), (x * 8, 20, 7), (x * 7, 23, -1)], [5, 3.4, 2.4], lambda i, n: (m.pelt('body', .35), m.hard, bones(.1)(i, n))[i], joint=m.raw, hinge=[('walk', 'x', 40, 1.0, 0)])
        for i in range(3):
            claw(r, (x * 7 + (i - 1) * 1.4, 23.4, -1.4), ((i - 1) * .3, .2, -1), 5, 1.4)
        m.scythe(r, (x * 4, 9, -4), 5, 1, 7, 9, 2.2)
    h = r.child('head', (0, 5, -5)).anim('look', 'xy', 1) if False else r
    m.neck(r, [(0, 9, -2), (0, 4, -5), (0, 2, -7)], 5, 4)
    s = m.skull(r, (0, 3, -5), 6, 6, 5, 3, turn=(8, 0, 0), eyes=3)
    m.jaw(r, (0, 3.4, -5.6), 5, 7, m.pelt('body/head', .5), 32, tongue=3)
    fang_row(s, (0, 0, -7.6), (0, 0, 0), 2, 4, 1)
    for x in SIDES:
        limb(s, 'ear', [(x * 2, -5, 0), (x * 6, -13, 2), (x * 9, -21, -2), (x * 7, -27, -11)], [3, 3.8, 2.4], lambda i, n: (m.pelt('body/head', .3), bones(.15)(i, n), bones(.1)(i, n))[i], flat=.45, hinge=[('attack', 'x', 54), ('sway', 'x', 5, .1, x)])
        m.eyes(s, ((x * 3, -3, -3), (x, -.1, -.4), 2))
    m.chest(b, m.zone('body'), 4, .1, .8, 2.4, 1, sway=5)
    m.spine(b, [(0, 14, 0), (0, 14.6, 4), (0, 17, 7)], 6, 7, 2, 5)
    m.sacs(b, [((2, 22, 2), 2), ((-2, 22, 3), 2), ((0, 22.6, 5), 2)])
    return m


@taken('rabbit', 4)
def rabbit4():
    v = VIOLET
    m = Sculpt('rabbit', 4, [((0, 17, 2), 14)])
    m.hide(*EARS, *RF, *RH, 'body/head', 'body')
    r = m.on('')
    fur = m.pelt('body', .3)
    m.mass(r, (0, 0, 7), 17, 18, 15, fur)
    m.mass(r, (0, -10, 1), 16, 14, 12, phase=1)
    # something in the pouch wants to jump as well
    m.gape(r, (0, 1, -.6), 11, 7, to=(0, .1, -1), n=5, fang=4, core_mat=v)
    for i, x in enumerate((-3, 0, 3)):
        hatchling(r, (x, 1, -1.4), (x * .1, -.2, -1), 1.5, i)
    for x in SIDES:
        limb(r, 'thigh', [(x * 8, 3, 9), (x * 17, 5, -8), (x * 15, 17, 13), (x * 13, 23, -2)], [11, 7, 5], lambda i, n: (fur, m.hard, bones(.08)(i, n))[i], joint=m.raw, hinge=[('walk', 'x', 40, 1.0, 0)])
        spike(r, (x * 17, 4, -9), (x * .3, -.8, -1), 9, 3.4)
        spike(r, (x * 15, 17, 14), (x * .3, -.2, 1), 10, 3.4)
        for i in range(3):
            claw(r, (x * 13 + (i - 1) * 3, 22.6, -4), ((i - 1) * .3, .15, -1), 11, 2.8)
        m.scythe(r, (x * 8, -13, -2), 11, 5, 17, 24, 4.4)
        m.arm(r, (x * 7, -7, -4), (x * 13, -1, -9), (x * 6, 1, -16), 3, 3, 6, None, -34, x)
        plate(r, (x * 9, -17, 1), (0, 0, x * 26), 8, 3, 10, .25, glow_mat=v)
    m.neck(r, [(0, -14, -2), (0, -20, -6), (0, -22, -10)], 9, 7)
    s = m.skull(r, (0, -20, -8), 11, 10, 9, 5, turn=(10, 0, 0), eyes=4, teeth_h=3)
    m.jaw(r, (0, -19.4, -9), 9, 13, m.pelt('body/head', .5), 34, teeth_h=3, tongue=5)
    fang_row(s, (0, 0, -13.4), (0, 0, 0), 4, 7, 2)
    for x in SIDES:
        # ears long enough to hear the star, and sharp enough to answer
        limb(s, 'ear', [(x * 4, -8, 0), (x * 11, -22, 4), (x * 19, -37, 0), (x * 19, -48, -14), (x * 13, -50, -26)], [5, 7, 5.4, 3.4], lambda i, n: (m.pelt('body/head', .3), bones(.15)(i, n), bones(.1)(i, n), bones(.05)(i, n))[i], flat=.4, hinge=[('attack', 'x', 56), ('sway', 'x', 4, .09, x)])
        m.horns(s, (x * 2.4 if x > 0 else 2.4, -9.4, -4), 11, 14, 2, 3.4) if x > 0 else None
        m.eyes(s, ((x * 5.6, -5, -5), (x, -.1, -.4), 4), ((x * 2, -9.4, -7), (x * .2, -.7, -1), 3))
    m.spine(r, [(0, -16, 5), (0, -8, 12), (0, 2, 15)], 7, 11, 3.4, 9, up=(0, -.5, 1), sides=5)
    m.sacs(r, [((5, 8, 4), 4), ((-5, 8, 4), 4), ((0, 9, 9), 4.4)], v)
    return m


# ================================================================ armadillo: something else lives in the armour
@taken('armadillo', 1)
def armadillo1():
    m = Sculpt('armadillo', 1, [((4, 16, -2), 4), ((-4, 18, 3), 4), ((0, 14, 2), 4), ((0, 18, -8), 2)])
    b, h = m.on('body'), m.on('body/head/head_cube')
    # eyes between the bands
    for i, (x, y, z) in enumerate(((3, 14, -3), (-2, 13.7, -.4), (4.3, 17, 1), (-4.3, 16.4, 2.4), (1, 13.7, 3), (-4.3, 18, -3))):
        n = V(1 if x > 4 else -1 if x < -4 else x * .1, -1 if y < 14.5 else -.1, -.2)
        m.eyes(b, ((x, y, z), n, 3 if i % 2 == 0 else 2))
    for i, x in enumerate((-1, 0, 1)):
        tentacle(h, (x, 22, -9.4), (x * .3, .7, -1), 3, 2, 1, .5, (-6, 0), 13, i)
    b.child('gap', (0, 18, 0)).mid(9, 8, 1, core(m.lum), .1)
    m.spine(b, [(0, 14, -4), (0, 14, 5)], 4, 3, 1.4)
    return m


@taken('armadillo', 2)
def armadillo2():
    m = Sculpt('armadillo', 2, [((4, 16, -2), 6), ((-4, 18, 3), 6), ((0, 14, 2), 6), ((0, 18, -8), 4)])
    m.lift(LEGS4, 2, 1, 1.6)
    m.pose('body', (0, -2, 0))
    b, h = m.on('body'), m.on('body/head/head_cube')
    own = m.pelt('body', .15)
    # the bands no longer close
    for i in range(4):
        z = -5 + 3.4 * i
        for x in SIDES:
            q = b.child('band', (x * .6, 14, z), (-14, 0, x * (28 + 4 * i))).anim('sway', 'z', x * 5, .1, i).anim('attack', 'z', x * -22)
            q.box(0 if x > 0 else -6, -1, -1.5, 6, 2, 4, own).box(4 if x > 0 else -6, 0, -1.5, 2, 6, 4, own)
            spike(q, (x * 6, -.4, 0), (x, -.6, 0), 4, 1.5)
        b.child('flesh', (0, 14.6, z)).anim('pulse', 'x', .06, .14, i).mid(4, 3, 3, sac(m.lum if i % 2 else VENOM))
        m.eyes(b, ((0, 13.4, z - .6), (0, -1, -.6), 3 if i % 2 == 0 else 2))
    m.worm(h, [(0, 21, -8), (0, 20, -13), (0, 23, -17)], 3, 2.4, 1.1, depth=1)
    for x in SIDES:
        m.eyes(h, ((x * 1.5, 19, -8), (x, -.2, -.5), 2))
    m.tail(b, [(0, 18, 6), (0, 18, 10), (0, 14, 13)], 2, 1.4, 'club')
    m.feet(*LEGS4, length=3, w=.8)
    return m


@taken('armadillo', 3)
def armadillo3():
    m = Sculpt('armadillo', 3, [((0, 18, 0), 9)])
    m.hide('body/head/head_cube', 'body/head/left_ear/left_ear_cube', 'body/head/right_ear/right_ear_cube', 'body/tail', 'body', *LEGS4)
    r = m.on('')
    own = m.pelt('body', .12)
    # it uncoils: the shell was only ever the first seven segments
    P = curve([(0, 14, 12), (0, 13, 6), (0, 12, 0), (0, 9, -6), (0, 2, -10), (0, -5, -10), (0, -9, -14)], 9)
    for i in range(len(P) - 1):
        c, d = (P[i] + P[i + 1]) / 2, P[i + 1] - P[i]
        q = r.child('segment', c, look(-d if False else d)).anim('sway', 'y', 4, .09, i * .6)
        w = 9 - i * .35 if i > 1 else 7 + i
        q.mid(int(w), int(w * .8), int(np.linalg.norm(d)) + 1, m.raw)
        q.box(-w / 2 - 1, -w * .4 - 1.4, -2, int(w) + 2, 2, 6, own)
        for x in SIDES:
            q.box(x * (w / 2 + 1) - (2 if x > 0 else 0), -w * .4 - .4, -2, 2, int(w * .6), 6, own)
            spike(q, (x * (w / 2 + 1), -w * .3, 2), (x, -.5, .8), 4, 1.6)
            if i < 5:
                m.stilt(r, c + V(x * 3, 2, 0), 5, 3, (x * (9 + i % 2), 24, c[2] + (i % 2) * 2 - 1), 1.7, i + x, spikes=False)
            else:
                claw(q, (x * w * .5, w * .35, 0), (x * .8, .8, -.4), 6, 1.6)
        m.eyes(q, ((0, -w * .4 - 1.4, 1), (0, -1, -.3), 3 if i % 2 else 2))
    m.lamprey(r, (0, -10, -16), (0, .1, -1), 3.6, 3)
    for i in range(5):
        a = np.radians(-80 + 40 * i)
        m.eyes(r, ((np.sin(a) * 4, -10 - np.cos(a) * 3.6, -15), (np.sin(a), -np.cos(a), -.8), 2))
    m.mandibles(r, (3, -8, -15), 5, 7, 2)
    m.tail(r, [(0, 14, 13), (0, 14, 18), (0, 8, 22)], 4, 2.4, 'club')
    return m


@taken('armadillo', 4)
def armadillo4():
    v = VIOLET
    m = Sculpt('armadillo', 4, [((0, 18, 0), 14)])
    m.hide('body/head/head_cube', 'body/head/left_ear/left_ear_cube', 'body/head/right_ear/right_ear_cube', 'body/tail', 'body', *LEGS4)
    r = m.on('')
    own = m.pelt('body', .12)
    P = curve([(0, 13, 26), (0, 9, 18), (0, 7, 8), (0, 6, -2), (0, 0, -12), (0, -14, -17), (0, -27, -14), (0, -34, -20)], 13)
    for i in range(len(P) - 1):
        c, d = (P[i] + P[i + 1]) / 2, P[i + 1] - P[i]
        q = r.child('segment', c, look(d)).anim('sway', 'y', 3, .08, i * .5)
        w = 10 + 7 * np.sin(min(1, (i + 1) / 6) * PI / 2) - max(0, i - 8) * .8
        W = int(w)
        q.mid(W, int(w * .8), int(np.linalg.norm(d)) + 2, m.raw)
        q.box(-w / 2 - 2, -w * .4 - 3, -3, W + 4, 4, 10, own).box(-w / 4, -w * .4 - 4.4, -2, W // 2, 2, 8, m.hard)
        for x in SIDES:
            q.box(x * (w / 2 + 2) - (3 if x > 0 else 0), -w * .4 - 1, -3, 3, int(w * .62), 10, own)
            spike(q, (x * (w / 2 + 2), -w * .34, 4), (x, -.6, .8), 10, 3)
            if i < 7:
                m.stilt(r, c + V(x * w * .4, 3, 0), 10, 8, (x * (21 + 3 * (i % 2)), 24, c[2] + (i % 2) * 5 - 3), 3, i + x, spikes=i % 2 == 0)
            else:
                claw(q, (x * w * .5, w * .35, 0), (x * .8, .8, -.4), 13, 3)
        m.eyes(q, ((0, -w * .4 - 4.4, 2), (0, -1, -.3), 5 if i % 2 else 4))
        if 6 < i < 11:
            q.child('belly', (0, w * .4, 0)).anim('pulse', 'x', .05, .14, i).mid(int(w * .5), 2, 5, sac(v, NECRO, 4))
    e = P[-1]
    m.lamprey(r, e + V(0, 0, -3), (0, .15, -1), 7, 5, 3)
    for i in range(7):
        a = np.radians(-105 + 35 * i)
        m.eyes(r, (e + V(np.sin(a) * 7.4, -np.cos(a) * 6.4, -1), (np.sin(a), -np.cos(a), -.8), 4 if i % 2 == 0 else 3))
    m.mandibles(r, e + V(6, 3, -2), 11, 15, 4)
    m.tail(r, [(0, 13, 27), (0, 10, 36), (0, -2, 43), (0, -14, 40)], 8, 5, 'club')
    return m


# ================================================================ turtle: the island opens
@taken('turtle', 1)
def turtle1():
    m = Sculpt('turtle', 1, [((6, 16, -2), 6), ((-6, 17, 6), 6), ((0, 15, 4), 6), ((2, 18, -12), 3)])
    b, h = m.on('body'), m.on('head')
    # barnacles, some of which blink
    for i, (x, z, k) in enumerate(((-4, -3, 3), (3, 0, 4), (-1, 5, 3), (5.4, 7, 3), (-6, 8, 4), (0, -5, 2))):
        q = b.child('barnacle', (x, 15, z), (0, 20 * i, 0))
        q.box(-k / 2, -2, -k / 2, k, 2, k, bone(.1, .9, .3)).box(-k / 2 + .5, -2.4, -k / 2 + .5, k - 1, 1, k - 1, maw)
        if i % 2 == 0:
            eye(q, (0, -2.4, 0), (0, -1, -.4), max(2, k - 1), lid=False)
    m.eyes(h, ((3, 19.4, -11.6), (1, -.2, -.4), 3), ((-1.4, 18, -12), (-.2, -1, -.5), 2))
    m.jaw(h, (0, 22, -9), 4, 5, m.pelt('head', .3), 16)
    m.whips(b, [((8, 20, -6), (.8, .1, -1)), ((-8, 20, 11), (-.8, .1, 1))], 5, 3, 2)
    return m


@taken('turtle', 2)
def turtle2():
    m = Sculpt('turtle', 2, [((6, 16, -2), 9), ((-6, 17, 6), 9), ((0, 15, 4), 9), ((2, 18, -12), 4)])
    m.pose('head', (0, -1, -2))
    b, h = m.on('body'), m.on('head')
    # a crater, and light at the bottom of it
    b.child('crater', (0, 14.8, 3)).mid(9, 1, 10, maw).mid(6, 2, 7, sac(m.lum))
    for i in range(9):
        a = 2 * PI * i / 9
        d = V(np.sin(a), 0, np.cos(a))
        q = b.child('shard', V(0, 15, 3) + d * 5.4, (0, np.degrees(a), 0)).child('shard', (0, 0, 0), (-34, 0, 0)).anim('sway', 'x', 3, .08, i)
        q.box(-2, -4 - i % 3, -1, 4, 5 + i % 3, 2, m.pelt('body', .15))
        if i % 2:
            spike(b, V(0, 15.4, 3) + d * 7.4, d + V(0, -1, 0), 6, 1.9)
    for x in SIDES:
        m.eyes(h, ((x * 3, 19.4, -11.4), (x, -.2, -.5), 3))
        m.jaw(h, (x * 1.3, 22, -8), 3, 7, m.pelt('head', .4), 24, turn=x * -16)
        l = m.on(('right_front_leg', 'left_front_leg')[x > 0])
        for i in range(3):
            claw(l, (x * 17.4, 21.5, -5 + 2 * i), (x, .2, -.3 + .3 * i), 5, 1.5)
    tentacle(h, (0, 22, -11), (0, .2, -1), 4, 3, 1.8, .8, (5, 5), 13)
    m.tail(b, [(0, 20, 13), (0, 20, 18), (0, 16, 21)], 2.6, 1.8, 'sting')
    return m


@taken('turtle', 3)
def turtle3():
    m = Sculpt('turtle', 3, [((0, 18, 3), 9), ((0, 20, -11), 5)], cover=.6)
    m.hide('body', 'head', *LEGS4)
    r = m.on('')
    own = m.pelt('body', .12)
    m.mass(r, (0, 17, 3), 21, 7, 23)
    r.child('bed', (0, 13.6, 3)).mid(17, 2, 19, maw).mid(11, 4, 12, sac(m.lum, NECRO, 5))
    # the upper shell is the upper jaw
    q = r.child('lid', (0, 12.6, 13), (-24, 0, 0)).anim('attack', 'x', 26).anim('sway', 'x', 4, .08).anim('aggro', 'x', -8)
    q.box(-11, -5, -22, 22, 5, 23, own).box(-8, -8, -18, 16, 3, 16, own).box(-9, -.4, -21, 18, 1, 20, maw)
    for i in range(8):
        t = (i - 3.5) / 3.5
        spike(q, (t * 10, -.4, -21 + abs(t) * 2), (0, 1, -.2), 7 - 2 * (i % 2), 2, 10)
        spike(r, (t * 9.4, 13.6, -7.6 + abs(t)), (0, -1, -.2), 6 - 2 * ((i + 1) % 2), 1.9, -10)
    for i, (x, z) in enumerate(((-5, -15), (4, -12), (-1, -7), (6, -5), (-6, -4))):
        q.child('barnacle', (x, -8, z)).box(-2, -3, -2, 4, 3, 4, bone(.1, .9, .3))
        eye(q, (x, -11.2, z), (0, -1, -.4), 3, lid=False)
    for x in SIDES:
        m.eyes(q, ((x * 7, -3, -22), (x * .1, 0, -1), 4), ((x * 3, -4, -22), (x * .1, 0, -1), 3))
        m.stilt(r, (x * 9, 17, -4), 9, 6, (x * 21, 25, -10), 3.4, x)
        m.stilt(r, (x * 9, 17, 10), 9, 6, (x * 21, 25, 17), 3.4, x + 2)
    for i, x in enumerate((-4, 0, 4)):
        tentacle(r, (x, 14, -6), (x * .1, .1, -1), 5, 4, 2.6, .9, (6, 6 * (i - 1)), 13, i, m.dark, 'bone', attack=-22)
    m.tail(r, [(0, 17, 14), (0, 16, 21), (0, 8, 25)], 4, 2.6, 'sting')
    return m


@taken('turtle', 4)
def turtle4():
    v = VIOLET
    m = Sculpt('turtle', 4, [((0, 18, 3), 12), ((0, 20, -11), 7)], cover=.8)
    m.hide('body', 'head', *LEGS4)
    r = m.on('')
    own = m.pelt('body', .1)
    m.mass(r, (0, 9, 4), 36, 12, 38)
    r.child('rim', (0, 3, 4)).mid(38, 5, 40, own).mid(32, 9, 34, own)
    # a volcano with teeth, and the star in it
    for k, (y, n, rad, h_, w) in enumerate(((0, 11, 15, 12, 8), (-7, 9, 11, 13, 7), (-14, 8, 8, 13, 5))):
        for i in range(n):
            a = 2 * PI * (i + .5 * (k % 2)) / n
            d = V(np.sin(a), 0, np.cos(a))
            q = r.child('shard', V(0, y, 4) + d * rad, (0, np.degrees(a), 0)).child('shard', (0, 0, 0), (26 - 4 * k, 0, 0)).anim('sway', 'x', 2, .08, i)
            q.box(-w / 2, -h_, -2, w, h_ + 2, 4, own if (i + k) % 3 else m.hard)
            if i % 2 == k % 2:
                spike(q, (0, -h_ * .6, 2), (0, -.7, 1), 11, 3)
    c = r.child('star', (0, -24, 4)).anim('sway', 'y', 60, .04).anim('sway', 'py', 1.5, .06)
    c.mid(9, 9, 9, sac(v, NECRO, 5)).mid(5, 13, 5, core(v)).mid(13, 5, 5, core(v)).mid(5, 5, 13, core(v))
    # the old head was never the head
    P = [(0, 9, -14), (0, 6, -26), (0, -8, -32), (0, -20, -29), (0, -23.6, -36.6)]
    m.neck(r, P, 13, 9, m.pelt('head', .35), 6)
    for i, p in enumerate(curve(P, 8)[1:7]):
        spike(r, p + V(0, -4, 4), (0, -.7, 1), 9, 2.8)
    s = m.skull(r, (0, -22, -34), 13, 11, 9, 10, turn=(4, 0, 0), eyes=4, teeth_h=4)
    m.horns(s, (4, -9, -2), 8, 10, 8, 4)
    for x in SIDES:
        m.jaw(r, (x * 3, -21.4, -35), 5, 17, m.pelt('head', .5), 32, turn=x * -13, teeth_h=3)
        m.eyes(s, ((x * 6.6, -6, -5), (x, -.1, -.4), 4))
        # flippers with edges
        for z, f in ((-9, -20), (14, 26)):
            limb(r, 'flipper', [(x * 16, 9, z), (x * 27, 6, z + (f - z) * .4), (x * 36, 15, f), (x * 42, 23, f + (4 if f > 0 else -4))], [9, 10, 6], lambda i, n: (m.raw, m.pelt('left_front_leg', .3), bones(.05)(i, n))[i], flat=.45, joint=m.raw, hinge=[('walk', 'y', 20, 1.0, x + f), ('attack', 'y', x * 20)])
    for i in range(7):
        a = np.radians(-75 + 25 * i)
        m.eyes(r, ((np.sin(a) * 19.4, 3.6, 4 - np.cos(a) * 20.4), (np.sin(a), 0, -np.cos(a)), 5 if i % 2 == 0 else 4))
    for i, x in enumerate((-9, -3, 3, 9)):
        tentacle(r, (x, 13, -13), (x * .05, .4, -1), 5, 5, 3.4, 1, (4, 4 * (i - 1.5)), 11, i, m.dark, 'bone')
    m.tail(r, [(0, 9, 22), (0, 9, 32), (0, -2, 40), (0, -13, 37)], 7, 4, 'maw')
    return m


# ================================================================ chicken: it should have stayed an egg
CL, CW = ('right_leg', 'left_leg'), ('right_wing', 'left_wing')


@taken('chicken', 1)
def chicken1():
    m = Sculpt('chicken', 1, [((3, 15, 0), 4), ((-3, 16, 2), 4), ((0, 13, 2), 4), ((1, 10, -5), 2)])
    b, h = m.on('body'), m.on('head')
    m.eyes(h, ((2, 10.6, -4.6), (1, -.1, -.4), 3), ((0, 9, -5), (0, -1, -.6), 2), ((-2, 11.6, -4), (-1, 0, -.2), 2))
    m.jaw(h, (0, 13, -5.4), 3, 4, bone(.1, .8, .3), 18, teeth_h=1)
    fang_row(h, (0, 13, -8.1), (0, 0, 0), 4, 2, 1)
    for x in SIDES:
        w = m.on(CW[x > 0])
        for i in range(3):
            claw(w, (x * 3.6, 16.6, -2 + 2 * i), (x * .5, 1, -.2), 4, 1.1)
        limb(h, 'comb', [(x * .6, 9.4, -4), (x * 1.4, 6.6, -3.6), (x * 1, 4, -5)], [1.4, .9], bones(.2))
    b.child('egg', (0, 19, 2)).anim('pulse', 'x', .07, .14).mid(4, 4, 5, sac(VENOM, NECRO, 4))
    m.spine(b, [(0, 13.2, -2), (0, 13.4, 3)], 3, 3, 1.1)
    return m


@taken('chicken', 2)
def chicken2():
    m = Sculpt('chicken', 2, [((3, 15, 0), 6), ((-3, 16, 2), 6), ((0, 13, 2), 6), ((1, 10, -5), 3)])
    m.hide('head/beak', 'head/red_thing', *CW).lift(CL, 4, .6, 1.3)
    m.pose('body', (0, -4, 0)).pose('head', (0, -7, -1))
    b, h = m.on('body'), m.on('head')
    # the beak opens four ways
    q = h.child('beak', (0, 12.4, -6))
    q.box(-1.5, -1.5, -.4, 3, 3, 1, maw).mid(1, 1, 1, core(m.lum), .2, (0, 0, -.6))
    for i in range(4):
        petal(q.child('ring', (0, 0, 0), (0, 0, 45 + 90 * i)), (0, -1.2, 0), (-30, 0, 0), 2, 5, bone(.1, .8, .2), 26)
    m.neck(h, [(0, 18, -2), (0, 15, -4.6)], 4, 3)
    m.eyes(h, ((2, 10.6, -4.6), (1, -.1, -.5), 3), ((-2, 10.6, -4.6), (-1, -.1, -.5), 3), ((0, 9, -5), (0, -1, -.6), 2))
    for x in SIDES:
        limb(h, 'comb', [(x * .8, 9.4, -4), (x * 2, 5, -3.6), (x * 1.4, 1.6, -5)], [1.8, 1.1], bones(.2))
        m.arm(b, (x * 3, 14, -1), (x * 8, 12, 1), (x * 8, 17, -5), 2.4, 3, 4, m.pelt('left_wing', .3), -36, x)
        q = b.child('feathers', (x * 5.4, 13.4, 0), (0, 0, x * -10)).anim('sway', 'z', x * 6, .1)
        q.box(-2.5, 0, 0, 5, 6, 0, membrane(m.mat('left_wing'), .25))
    m.sacs(b, [((0, 19.4, 1), 2.4), ((1.8, 18.6, 3.4), 1.8), ((-1.8, 18.6, 3.4), 1.8)])
    m.spine(b, [(0, 13.2, -3), (0, 13.4, 3)], 4, 5, 1.6, 4)
    m.feet(*CL, length=4, w=1.1)
    return m


@taken('chicken', 3)
def chicken3():
    m = Sculpt('chicken', 3, [((0, 16, 0), 8)])
    m.hide('head/beak', 'head/red_thing', 'head', *CW).lift(CL, 11, 2, 1.7)
    m.legs('hock', *CL, w=1.2, spikes=5)
    m.pose('body', (0, -12, 0), (-10, 0, 0), (1.6, 1.4, 1.5)).pose('head', (0, -14, -2))
    b, h, r = m.on('body'), m.on('head'), m.on('')
    # a raptor again, after all this time
    m.neck(h, [(0, 17, -3), (0, 11, -7), (0, 4, -6), (0, 1, -9)], 5, 4, m.pelt('head', .3), 4)
    q = h.child('face', (0, 1, -11), (6, 0, 0))
    q.mid(6, 6, 5, m.pelt('head', .3)).child('core', (0, 0, -2.6)).mid(3, 3, 1, core(m.lum)).anim('pulse', 'x', .06, .2)
    for i in range(4):
        p = petal(q.child('ring', (0, 0, -2), (0, 0, 45 + 90 * i)), (0, -2, 0), (-34, 0, 0), 4, 9, bone(.1, .8, .2), 30)
    for x in SIDES:
        m.eyes(q, ((x * 3, -1, -.6), (x, -.1, -.4), 3), ((x * 2, -3, -1), (x * .5, -1, -.4), 2))
        limb(q, 'comb', [(x * 1.4, -3, 1), (x * 4, -8, 2), (x * 3, -13, 0)], [2.4, 1.5], bones(.2))
        P = V(x * 5, 2, -3)
        m.wing(r, P, [P + V(x * 9, -9, 3), P + V(x * 16, -4, 9), P + V(x * 15, 5, 13), P + V(x * 8, 11, 12)], 2.2, m.mat('left_wing'), holes=.3)
        m.arm(r, (x * 4.6, 4, -5), (x * 9, 7, -8), (x * 6, 10, -14), 2.4, 3, 5, None, -36, x)
    m.sacs(b, [((0, 19.4, -1), 2.2), ((1.6, 18.8, 2), 2), ((-1.6, 18.8, 2), 2)])
    m.ribs(b, m.zone('body'), 4, .15, .9, -.7, .6, 1.8, .9, .4, 3)
    m.tail(b, [(0, 15, 4), (0, 14, 9), (0, 9, 13)], 2.4, 1.6, 'blade')
    return m


@taken('chicken', 4)
def chicken4():
    v = VIOLET
    m = Sculpt('chicken', 4, [((0, 16, 0), 12)])
    m.hide('head/beak', 'head/red_thing', 'head', 'body', *CW).lift(CL, 25, 5, 2.8)
    m.legs('hock', *CL, w=1.2, spikes=6)
    r = m.on('')
    fe = m.pelt('body', .3)
    m.mass(r, (0, -10, 2), 17, 16, 18, fe)
    m.mass(r, (0, -13, -6), 13, 13, 9, phase=1)
    # the brood hangs below the ribs
    m.ribs(r, Zone_((-8, -16, -6), (8, 0, 11)), 6, .3, 1.15, -.85, .85, 3.4, 1.9, .3, 3)
    for i, (x, y, z, k) in enumerate(((0, 0, -3, 4.4), (4, -1, 2, 4), (-4, -1, 3, 4), (0, 1, 6, 4.4), (0, 4, 1, 3.6))):
        egg(r, (x, y, z), k, i, v, hatch=(x * .2, 1, -.4) if i in (0, 4) else None)
    P = [(0, -14, -8), (0, -20, -17), (0, -33, -18), (0, -42, -13), (0, -46, -19)]
    m.neck(r, P, 9, 6, fe, 6)
    for i, p in enumerate(curve(P, 8)[1:7]):
        spike(r, p + V(0, -2, 3), (0, -.7, 1), 8, 2.4)
    q = r.child('face', (0, -47, -22), (10, 0, 0))
    q.mid(12, 11, 9, m.pelt('head', .3)).child('core', (0, 0, -5)).mid(6, 6, 1, core(v)).anim('pulse', 'x', .06, .2)
    for i in range(4):
        petal(q.child('ring', (0, 0, -4), (0, 0, 45 + 90 * i)), (0, -4, 0), (-36, 0, 0), 7, 17, bone(.1, .8, .15), 34)
    tentacle(q, (0, 0, -5), (0, .1, -1), 5, 4, 2.6, .9, (6, 5), 14, 0, m.raw, 'bone', attack=-24)
    for x in SIDES:
        m.eyes(q, ((x * 6, -2, -1), (x, -.1, -.4), 5), ((x * 4, -5.4, -2), (x * .5, -1, -.4), 3), ((x * 6, 2.6, 1), (x, .2, -.2), 3))
        for k in range(3):
            limb(q, 'comb', [(x * (1 + k), -5, 2 + k), (x * (4 + 3 * k), -14 + k, 4 + 2 * k), (x * (3 + 4 * k), -23 + 3 * k, 1 + 3 * k)], [3.4, 2.1], bones(.2))
        S = V(x * 8, -15, -3)
        m.wing(r, S, [S + V(x * 14, -21, 4), S + V(x * 30, -15, 11), S + V(x * 34, 1, 18), S + V(x * 24, 14, 22), S + V(x * 10, 16, 21)], 3.8, m.mat('left_wing'), holes=.28)
        m.scythe(r, (x * 7, -12, -8), 10, 3, 15, 20, 3.6)
    m.tail(r, [(0, -10, 11), (0, -12, 20), (0, -21, 28), (0, -31, 27)], 5, 3.4, 'blade')
    return m


# ================================================================ parrot: every voice it ever copied
PW = ('right_wing', 'left_wing')


@taken('parrot', 1)
def parrot1():
    m = Sculpt('parrot', 1, [((1, 18, -2), 3), ((-1, 20, 0), 3), ((0, 15, -3), 2)])
    b, h = m.on('body'), m.on('head')
    m.eyes(h, ((1, 15.4, -3), (1, 0, -.3), 2), ((-1, 15, -3), (-1, 0, -.3), 2), ((0, 13.2, -4), (0, -1, -.6), 2))
    tentacle(h, (0, 16.4, -4.6), (0, .7, -1), 4, 2, 1, .5, (6, 6), 14)
    for x in SIDES:
        limb(h, 'crest', [(x * .6, 13.4, -2), (x * 1.4, 11, -1), (x * 1, 8.6, -2)], [1.2, .9], bones(.2))
        w = m.on(PW[x > 0])
        claw(w, (x * 1.6, 21.4, 0), (x * .3, 1, .2), 3, .9)
    m.sacs(b, [((0, 19.4, -4), 1.4), ((1.2, 21, -3), 1.1)])
    m.on('tail').child('spines', (0, 22, 3)).mid(1, 1, 1, m.raw)
    for i in (-1, 0, 1):
        spike(m.on('tail'), (i, 22.6, 3.4), (i * .3, .5, 1), 5, 1.1)
    return m


def beak(m, b, at, rot, s, core_mat, eyes=2):
    """A parrot's face: hooked upper beak, lower beak, crest."""
    q = b.child('beaked', at, rot, s)
    q.mid(5, 5, 5, m.pelt('body', .25))
    u = q.child('upper', (0, -.6, -2.4)).anim('attack', 'x', -14)
    u.box(-1.5, -1.5, -3, 3, 3, 3, bone(.1, .8, .15)).box(-1, -1, -5, 2, 3, 2, bone(.1, .8, .15))
    spike(u, (0, 1.6, -4.4), (0, 1, .3), 3, 1.6, 0)
    l = q.child('lower', (0, 1.6, -2), (18, 0, 0)).anim('attack', 'x', 26).anim('sway', 'x', 5, .14)
    l.box(-1, -.5, -3, 2, 1, 3, bone(.1, .8, .15))
    tentacle(l, (0, -.6, -1.4), (0, 0, -1), 3, 2, 1, .5, (5, 5), 14)
    for x in SIDES:
        m.eyes(q, ((x * 2.5, -.6, -1), (x, 0, -.3), eyes))
        limb(q, 'crest', [(x * 1.2, -2.4, .4), (x * 2.4, -6, 1.6), (x * 2, -9, .4)], [1.6, 1.1], bones(.2))
    q.child('core', (0, 1, -2.3)).mid(2, 1, 1, core(core_mat))
    return q


@taken('parrot', 2)
def parrot2():
    m = Sculpt('parrot', 2, [((1, 18, -2), 5), ((-1, 20, 0), 5), ((0, 15, -3), 3)])
    m.hide('head', *PW)
    m.pose('body', (0, -3, 0), (0, 0, 0), (1.4, 1.2, 1.3)).pose('head', (0, -4, 0))
    b, h, r = m.on('body'), m.on('head'), m.on('')
    beak(m, h, (0, 15, -4), (4, 0, 0), 1.0, m.lum)
    for x in SIDES:
        P = V(x * 2, 13.6, -2)
        m.wing(r, P, [P + V(x * 7, -7, 1), P + V(x * 12, -2, 4), P + V(x * 9, 5, 6)], 1.5, m.mat('left_wing'), holes=.2, flap=20, speed=.5)
        claw(m.on(('right_leg', 'left_leg')[x > 0]), (x * 1, 23.4, -.6), (x * .2, .3, -1), 3, 1)
    m.ribs(b, m.zone('body'), 3, .3, .9, -.8, .4, 1, .7, .4, 3)
    m.sacs(b, [((0, 20, -4.4), 1.5)])
    m.tail(r, [(0, 20, 1), (0, 22, 5), (0, 21, 10)], 1.8, 1.2, 'sting')
    return m


@taken('parrot', 3)
def parrot3():
    m = Sculpt('parrot', 3, [((0, 18, -1), 8)])
    m.hide('head', *PW, 'body', 'tail', 'left_leg', 'right_leg')
    r = m.on('')
    fe = m.pelt('body', .25)
    m.mass(r, (0, 9, 0), 9, 12, 9, fe)
    # three beaks and one sentence
    for x, y, z, yaw, k in ((0, -3, -9, 0, 1.3), (-7, 1, -7, 24, 1.1), (7, 1, -7, -24, 1.1)):
        m.neck(r, [(x * .3, 6, -3), (x * .8, 3, -5), (x, y + .6, z + 2)], 4, 3, fe)
        beak(m, r, (x, y, z), (6, yaw, 0), k, m.lum)
    for x in SIDES:
        P = V(x * 4, 6, 1)
        m.wing(r, P, [P + V(x * 10, -13, 2), P + V(x * 20, -8, 6), P + V(x * 20, 3, 10), P + V(x * 11, 8, 10)], 2.2, m.mat('left_wing'), holes=.2, flap=18, speed=.4)
        limb(r, 'leg', [(x * 2.4, 14, 1), (x * 4, 18, 3), (x * 3.4, 22, 0)], [2.6, 1.7], lambda i, n: (m.dark, bones(.1)(i, n))[i], joint=m.hard)
        for i in range(3):
            claw(r, (x * 3.4 + (i - 1), 22.4, -.6), ((i - 1) * .4, .3, -1), 5, 1.2)
    m.chest(r, Zone_((-4, 4, -5), (4, 14, 4)), 4, .1, .9, 2.2, .9, sway=5)
    m.tail(r, [(0, 13, 4), (0, 16, 9), (0, 16, 16), (0, 11, 20)], 3, 1.8, 'sting')
    m.spine(r, [(0, 3.6, 2), (0, 8, 5), (0, 13, 5)], 5, 6, 1.7, up=(0, -.4, 1))
    return m


@taken('parrot', 4)
def parrot4():
    v = VIOLET
    m = Sculpt('parrot', 4, [((0, 18, -1), 12)])
    m.hide('head', *PW, 'body', 'tail', 'left_leg', 'right_leg')
    r = m.on('')
    fe = m.pelt('body', .22)
    # a feathered serpent with five voices
    P = [(0, 20, 26), (0, 20, 14), (0, 14, 6), (0, 4, 4), (0, -8, 0)]
    limb(r, 'coil', curve(P, 6), [6, 8, 10, 12, 13, 13], lambda i, n: fe if i % 2 else m.raw, joint=fe, sway=2)
    m.mass(r, (0, -11, 0), 16, 13, 13, fe)
    for i, (x, y, z, yaw, k) in enumerate(((0, -34, -17, 0, 2.3), (-13, -27, -15, 20, 1.8), (13, -27, -15, -20, 1.8), (-21, -15, -12, 34, 1.5), (21, -15, -12, -34, 1.5))):
        q = [(x * .25, -14, -3), (x * .7, (y - 14) / 2 - 2, -4), (x, y - 1, z + 11), (x, y, z + 4)]
        m.neck(r, q, 6.4, 4.6, fe, 4)
        beak(m, r, (x, y, z), (8, yaw, 0), k, v, 2)
    for x in SIDES:
        S = V(x * 7, -13, 3)
        m.wing(r, S, [S + V(x * 15, -27, 5), S + V(x * 33, -23, 10), S + V(x * 42, -8, 16), S + V(x * 36, 8, 20), S + V(x * 20, 17, 20)], 4, m.mat('left_wing'), holes=.16, flap=12, speed=.25)
        limb(r, 'leg', [(x * 5, 4, 3), (x * 11, 10, 6), (x * 9, 20, -4)], [6, 4], lambda i, n: (m.dark, bones(.1)(i, n))[i], joint=m.hard, hinge=[('walk', 'x', 30, 1.0, x)])
        for i in range(3):
            claw(r, (x * 9 + (i - 1) * 2.4, 21, -5), ((i - 1) * .4, .3, -1), 10, 2.6)
    m.chest(r, Zone_((-8, -16, -7), (8, 2, 6)), 5, .1, .95, 5, 1.7, sway=5)
    for x in SIDES:
        limb(r, 'cord', [(x * 7.4, -8, -7), (x * 7.8, -3, -8), (x * 7.6, 1.6, -8.6)], [2.4, 2], m.raw)
    m.spine(r, [(0, -16, 5), (0, -4, 10), (0, 10, 11), (0, 16, 16)], 9, 12, 3, 8, up=(0, -.4, 1))
    m.tail(r, [(0, 20, 25), (0, 20, 36), (0, 10, 44), (0, -3, 42)], 5, 3, 'sting')
    return m


# ================================================================ bat: it could never see, so it was given eyes
BL, BR = 'body/left_wing', 'body/right_wing'
BLT, BRT = BL + '/left_wing_tip', BR + '/right_wing_tip'


@taken('bat', 1)
def bat1():
    m = Sculpt('bat', 1, [((0, 19, 0), 3), ((1, 15, 0), 2), ((7, 18, 0), 4), ((-7, 19, 0), 4)])
    b, h = m.on('body'), m.on('head')
    eye(h, (0, 15.4, -1.1), (0, 0, -1), 3)
    for x in SIDES:
        t = m.on(BLT if x > 0 else BRT)
        eye(t, (x * 6.4, 18.6, -.2), (0, 0, -1), 2)
        for i in range(3):
            claw(t, (x * (4.4 + 2.4 * i), 22.4 - i * .6, 0), (x * .2, 1, 0), 3, .9)
    fang_row(b, (0, 18, -1.1), (0, 0, 0), 3, 2, 1)
    tentacle(b, (0, 22, 0), (0, 1, .4), 4, 2, 1.1, .5, (6, 0), 14)
    m.sacs(b, [((0, 20.4, 1.2), 1.4)])
    return m


@taken('bat', 2)
def bat2():
    m = Sculpt('bat', 2, [((0, 19, 0), 5), ((1, 15, 0), 3), ((7, 18, 0), 6), ((-7, 19, 0), 6)])
    m.hide('head/left_ear', 'head/right_ear', 'body/feet')
    m.pose('head', (0, -.6, 0), (0, 0, 0), 1.3)
    b, h = m.on('body'), m.on('head')
    eye(h, (0, 15.4, -1.1), (0, 0, -1), 4)
    for x in SIDES:
        for k, (px, y, s) in enumerate(((5, 17.4, 2), (7.6, 18.6, 3), (6, 21, 2))):
            eye(m.on(BLT if x > 0 else BRT), (x * px, y, -.2), (0, 0, -1), s)
        limb(m.on(BLT if x > 0 else BRT), 'edge', [(x * 3.4, 15, 0), (x * 7, 13.6, 0), (x * 11, 16, 0), (x * 12, 22, 0)], [1.4, 1.2, .9], bones(.1))
        limb(h, 'ear', [(x * 1.6, 14, 0), (x * 3.6, 9, 0), (x * 3, 4.6, -1.4)], [1.7, 1.1], bones(.15))
        claw(b, (x * 1.2, 22, 0), (x * .4, 1, -.4), 5, 1.3)
    m.gape(b, (0, 19.4, -1), 4, 4, roll=90, n=3, fang=2.4, core_mat=m.lum, lip=1)
    m.tail(b, [(0, 22, 0), (0, 26, 1), (0, 29, 5)], 1.6, 1.1, 'sting')
    return m


def eyed_wing(m, b, at, ends, w, sizes, flap, speed, phase=0, mat=FLESH):
    m.wing(b, at, ends, w, mat, holes=.2, flap=flap, speed=speed)
    root = b.children[-1]
    at = V(*at)
    for i, s in enumerate(sizes):
        a, c = V(*ends[i % len(ends)]) - at, V(*ends[(i + 1) % len(ends)]) - at
        p = (a + c) * (.33 if i < len(ends) - 1 else .22)
        n = np.cross(a, c)
        n = unit(n * (-1 if n[2] > 0 else 1))
        eye(root, p + n * .8, tuple(n), s)


@taken('bat', 3)
def bat3():
    m = Sculpt('bat', 3, [((0, 19, 0), 6), ((0, 15, 0), 4)])
    m.hide('head/left_ear', 'head/right_ear', 'body/feet', 'body', 'head', BL, BR, BLT, BRT)
    b = m.on('body')
    # four wings, a dozen eyes, and the mouth they feed
    m.mass(b, (0, 14, 0), 7, 13, 6)
    m.gape(b, (0, 16, -3), 9, 5, roll=90, n=5, fang=4, core_mat=m.lum, lip=2)
    q = b.child('head', (0, 6, -1))
    q.mid(7, 6, 6, m.pelt('head', .4))
    eye(q, (0, 0, -3), (0, 0, -1), 5)
    for x in SIDES:
        limb(q, 'ear', [(x * 2.6, -2, 0), (x * 6, -9, 0), (x * 5, -16, -2)], [2.8, 1.7], bones(.12))
        P = (x * 3, 10, 1)
        eyed_wing(m, b, P, [(x * 13, -3, 2), (x * 23, 2, 3), (x * 25, 13, 4), (x * 15, 19, 4)], 1.9, (4, 5, 3), 22, .5, 0, m.mat(BLT))
        P = (x * 3, 16, 1.6)
        eyed_wing(m, b, P, [(x * 13, 14, 4), (x * 16, 22, 5), (x * 8, 29, 5)], 1.6, (3, 3), 18, .5, 1, m.mat(BLT))
        claw(b, (x * 2, 20, -1), (x * .4, 1, -.5), 8, 2)
    m.tail(b, [(0, 20, 1), (0, 27, 2), (0, 32, 7), (0, 31, 13)], 2.8, 1.8, 'sting')
    m.spine(b, [(0, 8, 2.6), (0, 19, 3)], 5, 5, 1.5, up=(0, -.4, 1))
    return m


@taken('bat', 4)
def bat4():
    v = VIOLET
    m = Sculpt('bat', 4, [((0, 19, 0), 8), ((0, 15, 0), 6)])
    m.hide('head/left_ear', 'head/right_ear', 'body/feet', 'body', 'head', BL, BR, BLT, BRT)
    b = m.on('body')
    # six wings around one eye. do not be afraid, it says
    ring = b.child('ring', (0, 0, -1)).anim('sway', 'z', 10, .04)
    for i in range(12):
        a = 2 * PI * i / 12
        c, e = np.sin(a), np.cos(a)
        f = 2 * PI * (i + 1) / 12
        limb(ring, 'ring', [(c * 12, -e * 12, 0), (np.sin(f) * 12, -np.cos(f) * 12, 0)], [3.4], m.hard)
        spike(ring, (c * 13, -e * 13, 0), (c, -e, -.2), 6 if i % 2 else 9, 2.4)
        if i % 2 == 0:
            eye(ring, (c * 12, -e * 12, -1.6), (c * .2, -e * .2, -1), 4)
    m.mass(b, (0, 0, 1), 13, 13, 10)
    eye(b, (0, 0, -4), (0, 0, -1), 9)
    for i in range(10):
        a = 2 * PI * i / 10
        spike(b, (np.sin(a) * 6.6, -np.cos(a) * 6.6, -3), (-np.sin(a) * .35, np.cos(a) * .35, -1), 5, 1.7)
    skin = m.mat(BLT)
    for x in SIDES:
        eyed_wing(m, b, (x * 5, -5, 3), [(x * 13, -34, 5), (x * 31, -36, 7), (x * 41, -23, 9), (x * 30, -8, 10)], 3.6, (5, 6, 5), 10, .2, 0, skin)
        eyed_wing(m, b, (x * 6, 0, 4), [(x * 30, -10, 8), (x * 46, -2, 10), (x * 44, 14, 12), (x * 26, 16, 12)], 3.4, (5, 6, 5), 12, .2, 1, skin)
        eyed_wing(m, b, (x * 5, 5, 5), [(x * 25, 17, 10), (x * 28, 31, 12), (x * 14, 38, 12)], 3, (5, 4), 10, .2, 2, skin)
        m.arm(b, (x * 6, 6, -1), (x * 13, 13, -5), (x * 6, 19, -14), 3, 4, 8, None, -36, x)
    # what is left of the bat
    q = b.child('bat', (0, 12, 0))
    q.mid(7, 6, 6, m.pelt('head', .4))
    m.gape(q, (0, 1, -3), 6, 3, n=4, fang=3, lip=2)
    m.tail(b, [(0, 14, 2), (0, 25, 3), (0, 34, 9), (0, 35, 18)], 5, 3, 'maw')
    return m


# ================================================================ bee: a queen needs no flowers
BB = 'bone/body'
BWG = ('bone/right_wing', 'bone/left_wing')
HONEY = Mat('#5a2a06 #9a560c #cf8a18 #efb52e #ffdf6a #fff6c2', base=.5, noise=.25)
COMB = Mat('#3a1d08 #6b3a10 #a5641c #cf9434 #e8bd62', base=.45, noise=.3)


def comb(f):
    f.fill(COMB)
    P = f.P if hasattr(f, 'P') else None
    f.fill(HONEY, f.noise(P, 2.2, 41) > .18)
    f.fill(INK, f.noise(P, 1.9, 42) > .42)


INK = Mat('#120509 #1c0a12 #2a1020', base=.4)


@taken('bee', 1)
def bee1():
    m = Sculpt('bee', 1, [((3, 16, 0), 4), ((-3, 18, 3), 4), ((0, 13.4, 1), 4)])
    b = m.on(BB)
    m.eyes(b, ((-2, 16.4, -5.6), (-.2, 0, -1), 3), ((2.4, 15, -5.6), (.3, -.2, -1), 2), ((3, 17.4, -5.4), (.4, 0, -1), 2))
    b.child('abdomen', (0, 18, 6)).anim('pulse', 'x', .06, .16).mid(6, 7, 4, sac(HONEY, NECRO, 4)).mid(4, 5, 6, sac(HONEY, NECRO, 4))
    limb(b, 'sting', [(0, 18, 8), (0, 18, 12), (0, 20, 15)], [1.6, 1], bones(.1))
    for x in SIDES:
        claw(b, (x * 1.4, 19.6, -5.6), (x * -.3, .6, -1), 3, 1.2)
        claw(b, (x * 3, 21.6, -1), (x * .6, 1, -.4), 4, 1.1)
        claw(b, (x * 3, 21.6, 2), (x * .6, 1, .2), 4, 1.1)
    m.spine(b, [(0, 13.4, -3), (0, 13.4, 4)], 4, 3, 1.3)
    return m


@taken('bee', 2)
def bee2():
    m = Sculpt('bee', 2, [((3, 16, 0), 6), ((-3, 18, 3), 6), ((0, 13.4, 1), 6)])
    m.hide('bone/back_legs', 'bone/middle_legs', 'bone/front_legs', BB + '/stinger')
    b = m.on(BB)
    m.mandibles(b, (1.6, 20, -5.4), 3, 5, 1.6)
    m.eyes(b, ((-2.2, 16.4, -5.8), (-.2, 0, -1), 3), ((2.2, 16.4, -5.8), (.2, 0, -1), 3), ((0, 14, -5.6), (0, -.4, -1), 2))
    # the abdomen hangs, long and full
    P = [(0, 17, 5), (0, 19, 9), (0, 23, 12), (0, 27, 11)]
    limb(b, 'abdomen', P, [7, 6, 4], lambda i, n: sac(HONEY, NECRO, 4) if i % 2 == 0 else m.pelt(BB, .2), joint=m.hard, sway=5, hinge=[('attack', 'x', -34)])
    limb(b, 'sting', [(0, 27, 11), (0, 31, 9), (0, 34, 5)], [2.4, 1.4], bones(.1), hinge=[('attack', 'x', -34)])
    for x in SIDES:
        for i in range(3):
            limb(b, 'leg', [(x * 3, 20.6, -3 + 3 * i), (x * 7, 19, -4 + 3.6 * i), (x * 7, 25, -5 + 4 * i)], [1.4, 1], lambda k, n: (m.dark, bones(.1)(k, n))[k], sway=5, phase=i)
        w = m.on(BWG[x > 0])
        limb(w, 'vein', [(x * 2, 14, -2), (x * 7, 11, -3), (x * 12, 9, 0)], [1.2, .8], bones(.2))
    m.sacs(b, [((3.6, 15, 1), 1.6), ((-3.6, 15, 2), 1.6)])
    m.spine(b, [(0, 13.4, -4), (0, 13.4, 4)], 5, 5, 1.7, 4)
    return m


def cell(b, at, d, r, larva, phase):
    """A cell of the comb, with somebody in it."""
    q = b.child('cell', at, look(d))
    q.box(-r, -r, -1.6, int(2 * r), int(2 * r), 2, comb).box(-r + 1, -r + 1, -1.8, int(2 * r) - 2, int(2 * r) - 2, 1, maw)
    if larva:
        hatchling(q, (0, 0, -1), (0, 0, -1), r * .36, phase)


@taken('bee', 3)
def bee3():
    m = Sculpt('bee', 3, [((0, 17, 0), 8)])
    m.hide('bone/back_legs', 'bone/middle_legs', 'bone/front_legs', BB + '/stinger', BB, BB + '/left_antenna', BB + '/right_antenna', *BWG)
    b = m.on(BB)
    # hive and queen are the same animal
    m.mass(b, (0, 6, -4), 11, 10, 10, m.pelt(BB, .25))
    b.child('hive', (0, 14, 7)).anim('pulse', 'x', .02, .12).mid(14, 14, 14, comb).mid(10, 18, 10, comb).mid(16, 9, 10, comb)
    for i, (x, y, z, d) in enumerate(((7.6, 12, 5, (1, 0, 0)), (-7.6, 15, 6, (-1, 0, 0)), (7.4, 17, 10, (1, .2, .2)), (-7.4, 10, 10, (-1, -.2, .2)), (3, 12, 14.4, (0, 0, 1)), (-3, 17, 14.4, (0, 0, 1)))):
        cell(b, (x, y, z), d, 2.4, i % 2 == 0, i)
    q = b.child('head', (0, 6, -10)).anim('sway', 'x', 3, .11)
    q.mid(9, 8, 5, m.pelt(BB, .3))
    m.mandibles(q, (2.4, 3, -2.4), 5, 8, 2.4)
    for x in SIDES:
        m.eyes(q, ((x * 3, -1, -2.6), (x * .3, 0, -1), 4), ((x * 1.6, -3.4, -2.4), (x * .1, -.4, -1), 2), ((x * 4.6, 2, -1), (x, .1, -.6), 2))
        limb(q, 'antenna', [(x * 2, -4, -1), (x * 5, -10, -4), (x * 6, -10, -10)], [1.4, 1], bones(.2), sway=6)
        for k, (u, o, z) in enumerate(((-15, 16, 4), (-6, 21, 9))):
            P = V(x * 3, 2, -3 + 3 * k)
            m.wing(b, P, [P + V(x * o * .5, u, z), P + V(x * o, u * .8, z + 3), P + V(x * o * .9, u * .2 + 3, z + 7)], 1.3, BLUE, holes=.3, flap=26, speed=1.1)
        m.scythe(b, (x * 4, 8, -6), 7, 2, 9, 12, 2.4)
        for i in range(2):
            limb(b, 'leg', [(x * 5, 10, -2 + 4 * i), (x * 13, 7, -4 + 7 * i), (x * 13, 20, -6 + 10 * i)], [2.4, 1.8], lambda k, n: (m.hard, bones(.1)(k, n))[k], sway=5, phase=i, joint=m.raw)
    limb(b, 'sting', [(0, 21, 8), (0, 28, 7), (0, 33, 1)], [4, 2.4], bones(.1), hinge=[('attack', 'x', -34)])
    m.spine(b, [(0, 1.4, -7), (0, 1.4, 0)], 4, 6, 2, 6)
    return m


@taken('bee', 4)
def bee4():
    v = VIOLET
    m = Sculpt('bee', 4, [((0, 17, 0), 12)])
    m.hide('bone/back_legs', 'bone/middle_legs', 'bone/front_legs', BB + '/stinger', BB, BB + '/left_antenna', BB + '/right_antenna', *BWG)
    b = m.on(BB)
    m.mass(b, (0, -16, -5), 18, 16, 15, m.pelt(BB, .25))
    h = b.child('hive', (0, 2, 12)).anim('pulse', 'x', .015, .1)
    for k, (y, w) in enumerate(((-14, 18), (-7, 25), (1, 28), (9, 23), (16, 15))):
        h.mid(w, 8, w, comb, 0, (0, y, 0)).mid(w - 6, 9, w + 3, comb, 0, (0, y, 0)).mid(w + 3, 9, w - 6, comb, 0, (0, y, 0))
    for i in range(13):
        a = i * 2.4
        y = -12 + 2.1 * i
        R = 15.4 - abs(y - 3) * .32
        d = V(np.sin(a), .05, np.cos(a))
        cell(b, V(0, y, 12) + d * R, d, 3.4 + i % 2, i % 3 != 2, i)
    for i in range(3):
        a = i * 2.1
        tentacle(h, (np.sin(a) * 5, 19, np.cos(a) * 5), (np.sin(a) * .2, 1, np.cos(a) * .2), 4, 4, 2.4, 1, (4, 4), 9, i, sacky)
    q = b.child('head', (0, -17, -14), (6, 0, 0)).anim('sway', 'x', 3, .1)
    q.mid(15, 13, 8, m.pelt(BB, .3))
    m.mandibles(q, (4, 5, -4), 9, 15, 4)
    m.lamprey(q, (0, 3, -4), (0, .1, -1), 3, 2)
    for x in SIDES:
        m.eyes(q, ((x * 5, -2, -4.4), (x * .3, 0, -1), 6), ((x * 2, -5.4, -4.2), (x * .1, -.3, -1), 3), ((x * 7.6, 3, -2), (x, .1, -.6), 4))
        limb(q, 'antenna', [(x * 3, -6, -2), (x * 9, -17, -6), (x * 12, -18, -17)], [2.6, 1.6], bones(.2), sway=6)
        limb(q, 'crown', [(x * 4, -6, 1), (x * 7, -13, 2), (x * 5, -20, 0)], [3, 1.9], bones(.12))
        limb(q, 'crown', [(x * 6.4, -4, 1), (x * 13, -8, 3), (x * 14, -14, 2)], [2.8, 1.7], bones(.12))
        for k, (u, o, z) in enumerate(((-33, 30, 7), (-19, 42, 13), (-3, 36, 19))):
            P = V(x * 6, -22 + 2 * k, -5 + 4 * k)
            m.wing(b, P, [P + V(x * o * .5, u, z), P + V(x * o, u * .8, z + 4), P + V(x * o * 1.05, u * .3 + 3, z + 10)], 2.4, BLUE, holes=.28, flap=22, speed=.9)
        m.scythe(b, (x * 8, -13, -8), 13, 5, 18, 26, 4.6)
        m.scythe(b, (x * 7, -8, -6), 13, 1, 9, 22, 3.6, phase=2)
        for i in range(2):
            limb(b, 'leg', [(x * 9, -8, -1 + 6 * i), (x * 25, -14, -3 + 12 * i), (x * 27, 12, -7 + 20 * i)], [4.4, 3], lambda k, n: (m.hard, bones(.1)(k, n))[k], sway=4, phase=i, joint=m.raw)
    limb(b, 'sting', [(0, 20, 11), (0, 31, 9), (0, 40, 1), (0, 43, -8)], [7, 5, 3], bones(.06), hinge=[('attack', 'x', -30)])
    m.spine(b, [(0, -24, -10), (0, -24, 0)], 5, 11, 3.6, 11, sides=6)
    return m


sacky = sac(HONEY, NECRO, 4)

# ================================================================ frog: the children sleep in its back
FL, FA = ('right_leg', 'left_leg'), ('body/right_arm', 'body/left_arm')
FE = ('body/head/eyes/right_eye', 'body/head/eyes/left_eye')


def pores(b, spots, larvae=True):
    """Holes in the skin with something in each of them."""
    for i, (p, r) in enumerate(spots):
        r = int(r)
        q = b.child('pore', p, (0, 24 * i, 0))
        q.box(-r / 2 - 1, -.6, -r / 2 - 1, r + 2, 1, r + 2, flesh(necro=.1)).box(-r / 2, -.8, -r / 2, r, 1, r, maw)
        if larvae and i % 2 == 0:
            hatchling(b, p, (0, -1, -.5), max(.4, r * .24), i)
        else:
            q.child('egg', (0, -.6, 0)).anim('pulse', 'x', .1, .15, i).mid(max(1, r - 1), max(1, r - 1), max(1, r - 1), sac(VENOM, NECRO, 4))


@taken('frog', 1)
def frog1():
    m = Sculpt('frog', 1, [((3, -4, 0), 4), ((-3, -2, 3), 4), ((0, -6, 2), 4)])
    h = m.on('body/head')
    pores(h, (((-2, -6, 2.4), 2), ((1.4, -6, 1.4), 2), ((-.4, -6, 4.2), 1), ((2.6, -6, 3.8), 1)))
    for x in SIDES:
        e = m.on(FE[x > 0])
        eye(e, (x * 2, -8, -1.4), (x * .2, -1, -.6), 3)
    m.eyes(h, ((-3.4, -4.6, -2), (-1, 0, -.4), 2))
    fang_row(h, (0, -3.2, -4.1), (0, 0, 0), 6, 1, 1)
    tentacle(m.on('body'), (0, -3, -4), (0, .2, -1), 4, 2, 1.5, .8, (5, 6), 14)
    return m


@taken('frog', 2)
def frog2():
    m = Sculpt('frog', 2, [((3, -4, 0), 6), ((-3, -2, 3), 6), ((0, -6, 2), 5)])
    m.hide(*FE)
    m.pose('body', (0, -1, 0), (-10, 0, 0))
    b, h = m.on('body'), m.on('body/head')
    # eyes on stalks, more of them
    for i, (x, z, k, s) in enumerate(((2.4, -1.6, 5, 3), (-2.4, -1.6, 4, 3), (0, -.4, 7, 2), (3, 1, 3, 2))):
        t = tentacle(h, (x, -6, z), (x * .2, -1, -.1), 3, k * .5, 1.7, 1.2, (4, 4), 10, i, m.dark)
        eye(t[-1], (0, k * .5, 0), (0, .6, -1), s)
    pores(h, (((-2, -6, 3), 2), ((1, -6, 3.4), 3), ((2.8, -6, 4.6), 1)))
    m.jaw(b, (0, -3, 2), 7, 7, m.pelt('body', .3), 26, tongue=0)
    fang_row(h, (0, -3, -4.1), (0, 0, 0), 7, 2, 1)
    for i, x in enumerate((-1.6, 1.6)):
        tentacle(b, (x, -3, -2), (x * .2, 0, -1), 5, 3, 1.8, .7, (4, 8 * (i - .5)), 14, i, None, 'bone', attack=-20)
    b.child('throat', (0, -1.4, -2)).anim('pulse', 'x', .12, .2).mid(5, 3, 3, sac(m.lum))
    for l in FL + FA:
        z = m.zone(l)
        spike(m.on(l), z(0, .1, .6), (0, -.6, 1), 3, 1.1)
    return m


@taken('frog', 3)
def frog3():
    m = Sculpt('frog', 3, [((0, -3, 0), 8)])
    m.hide(*FE, *FA, 'body/left_arm/left_hand', 'body/right_arm/right_hand', *FL, 'left_leg/left_foot', 'right_leg/right_foot', 'body', 'body/head', 'body/tongue')
    r = m.on('')
    own = m.pelt('body/head', .3)
    m.mass(r, (0, -7, 3), 15, 9, 15, own)
    # the mouth goes all the way around
    m.jaw(r, (0, -6, 3), 14, 13, m.pelt('body', .35), 28, thick=3, teeth_h=3)
    up = r.child('snout', (0, -7, 2), (-12, 0, 0)).anim('attack', 'x', -16).anim('sway', 'x', 3, .12)
    up.box(-7, -5, -13, 14, 5, 14, own).box(-6, -.4, -12, 12, 1, 12, maw)
    fang_row(up, (0, 0, -12.8), (0, 0, 0), 12, 4, 2)
    for i in range(3):
        spike(up, (-5 + 5 * i, -.4, -12.6), (0, 1, -.2), 5, 1.8)
    for i, (x, z, k, s) in enumerate(((5, -8, 7, 4), (-5, -8, 6, 4), (1.6, -6, 10, 3), (-2, -4, 8, 3), (6, -3, 4, 3))):
        t = tentacle(up, (x, -5, z), (x * .1, -1, -.1), 3, k * .5, 2.4, 1.6, (4, 4), 10, i, m.dark)
        eye(t[-1], (0, k * .5, 0), (0, .6, -1), s)
    pores(r, (((-4, -11.6, 4), 3), ((3, -11.6, 2.4), 4), ((0, -11.6, 7), 4), ((5, -11.6, 8), 3), ((-5, -11.6, 8.6), 3)))
    for i, x in enumerate((-3, 0, 3)):
        tentacle(r, (x, -5, -4), (x * .1, .1, -1), 5, 4, 2.6, .9, (3, 6 * (i - 1)), 14, i, None, 'bone', attack=-22)
    for x in SIDES:
        limb(r, 'thigh', [(x * 6, -6, 8), (x * 14, -13, 3), (x * 14, -4, 12), (x * 15, -1, 3)], [5, 3.6, 2.6], lambda i, n: (own, m.dark, bones(.1)(i, n))[i], joint=m.raw, hinge=[('walk', 'x', 30, 1.0, x)])
        m.arm(r, (x * 6, -6, -2), (x * 12, -6, -4), (x * 11, -1, -9), 3, 4, 4, own, -30, x)
        for i in range(3):
            claw(r, (x * 15 + (i - 1) * 1.6, -.8, 2), ((i - 1) * .4, .1, -1), 5, 1.4)
    r.child('throat', (0, -2, -1)).anim('pulse', 'x', .1, .2).mid(10, 4, 9, sac(m.lum, NECRO, 5))
    return m


@taken('frog', 4)
def frog4():
    v = VIOLET
    m = Sculpt('frog', 4, [((0, -3, 0), 12)])
    m.hide(*FE, *FA, 'body/left_arm/left_hand', 'body/right_arm/right_hand', *FL, 'left_leg/left_foot', 'right_leg/right_foot', 'body', 'body/head', 'body/tongue')
    r = m.on('')
    own = m.pelt('body/head', .3)
    m.mass(r, (0, -15, 7), 34, 20, 30, own)
    m.mass(r, (0, -26, 11), 26, 9, 22, own, phase=1)
    m.jaw(r, (0, -12, 6), 32, 28, m.pelt('body', .35), 26, thick=5, teeth_h=5)
    up = r.child('snout', (0, -15, 5), (-14, 0, 0)).anim('attack', 'x', -18).anim('sway', 'x', 2, .1)
    up.box(-16, -10, -28, 32, 10, 29, own).box(-14, -.4, -26, 28, 1, 26, maw).box(-12, -13, -23, 24, 3, 22, own)
    for i in range(8):
        t = (i - 3.5) / 3.5
        spike(up, (t * 14, -.4, -27 + abs(t) * 2), (0, 1, -.2), 11 - 3 * (i % 2), 3.2)
    for i, (x, z, k, s) in enumerate(((11, -19, 14, 8), (-11, -19, 12, 8), (3, -15, 20, 6), (-4, -9, 17, 6), (13, -7, 9, 5), (-14, -6, 10, 5))):
        t = tentacle(up, (x, -12, z), (x * .06, -1, -.1), 3, k * .5, 4.4, 3, (4, 4), 8, i, m.dark)
        eye(t[-1], (0, k * .5, 0), (0, .6, -1), s)
    # the nursery
    pores(r, (((-8, -30.4, 8), 6), ((3, -30.4, 5), 7), ((9, -30.4, 12), 6), ((-3, -30.4, 15), 7), ((-10, -30.4, 18), 5), ((6, -30.4, 20), 5)))
    for i, (x, y, z) in enumerate(((17, -20, 8), (-17, -18, 12), (17, -13, 16), (-17, -22, 3))):
        d = V(1 if x > 0 else -1, -.1, 0)
        q = r.child('pore', (x, y, z), look(d))
        q.box(-4, -4, -1, 8, 8, 2, flesh(necro=.1)).box(-3, -3, -1.4, 6, 6, 1, maw)
        hatchling(q, (0, 0, -1), (0, 0, -1), 1.7, i)
    for i, x in enumerate((-8, -3, 3, 8)):
        tentacle(r, (x, -11, -9), (x * .05, .05, -1), 6, 7, 4.6, 1.2, (2, 4 * (i - 1.5)), 12, i, None, 'bone', attack=-22)
    for x in SIDES:
        limb(r, 'thigh', [(x * 14, -13, 17), (x * 33, -31, 7), (x * 33, -10, 27), (x * 35, -2, 5)], [12, 8, 5.4], lambda i, n: (own, m.dark, bones(.08)(i, n))[i], joint=m.raw, hinge=[('walk', 'x', 26, 1.0, x)])
        spike(r, (x * 33, -31, 6), (x * .3, -1, -.3), 11, 4)
        for i in range(3):
            claw(r, (x * 35 + (i - 1) * 3.2, -1.6, 2.4), ((i - 1) * .4, .1, -1), 11, 3)
        m.arm(r, (x * 15, -14, -4), (x * 27, -13, -9), (x * 24, -2, -20), 7, 4, 9, own, -32, x)
    r.child('throat', (0, -5, -4)).anim('pulse', 'x', .08, .18).mid(23, 8, 20, sac(v, NECRO, 7))
    m.spine(r, [(0, -30, 23), (0, -22, 25), (0, -12, 23)], 4, 9, 3.4, 10, up=(0, -.5, 1))
    return m


# ================================================================ tadpole: an eye that learned to swim
@taken('tadpole', 1)
def tadpole1():
    m = Sculpt('tadpole', 1, [((0, 21, -1), 2), ((0, 22, 3), 3)])
    b, t = m.on('body'), m.on('tail')
    eye(b, (0, 22, -3), (0, 0, -1), 3)
    spike(t, (0, 21.6, 6), (0, -.1, 1), 3, 1)
    for x in SIDES:
        tentacle(b, (x * 1.4, 22.4, -.6), (x, .3, .5), 3, 1.6, .8, .5, (0, 8 * x), 14, x)
    b.child('sac', (0, 20.8, -1)).anim('pulse', 'x', .1, .15).mid(2, 1, 2, sac(VENOM))
    return m


@taken('tadpole', 2)
def tadpole2():
    m = Sculpt('tadpole', 2, [((0, 21, -1), 4), ((0, 22, 3), 4)])
    m.hide('body')
    b, t = m.on('body'), m.on('tail')
    m.mass(b, (0, 20.6, -1), 5, 5, 5, m.pelt('body', .4))
    eye(b, (0, 20.6, -3.4), (0, 0, -1), 4)
    for i in range(8):
        a = 2 * PI * i / 8
        spike(b, (np.sin(a) * 3, 20.6 - np.cos(a) * 3, -3), (-np.sin(a) * .2, np.cos(a) * .2, -1), 2.6, .9)
    for x in SIDES:
        tentacle(b, (x * 2, 21.4, 0), (x * .7, .2, 1), 4, 2.4, 1.3, .6, (0, 5 * x), 14, x, m.dark)
    m.tail(t, [(0, 21, 1), (0, 20.4, 5), (0, 19, 9)], 1.8, 1.2, 'blade')
    return m


@taken('tadpole', 3)
def tadpole3():
    m = Sculpt('tadpole', 3, [((0, 21, -1), 5), ((0, 22, 3), 5)])
    m.hide('body', 'tail')
    b, t = m.on('body'), m.on('tail')
    m.mass(b, (0, 14, 0), 10, 10, 9, m.pelt('body', .45))
    eye(b, (0, 14, -4.4), (0, 0, -1), 7)
    for i in range(10):
        a = 2 * PI * i / 10
        spike(b, (np.sin(a) * 5.6, 14 - np.cos(a) * 5.6, -4), (-np.sin(a) * .25, np.cos(a) * .25, -1), 5, 1.5)
    # legs came in, but not the ones it was promised
    for i in range(6):
        a = 2 * PI * (i + .5) / 6
        tentacle(b, (np.sin(a) * 4, 14 - np.cos(a) * 4, 3), (np.sin(a) * .7, -np.cos(a) * .7, 1), 6, 3.4, 2.2, .8, (0, 5), 13, i, m.dark if i % 2 else None, 'bone')
    m.eyes(b, ((5, 12, -1), (1, -.2, -.2), 3), ((-5, 15, -1), (-1, .1, -.2), 3), ((1, 9, -1), (0, -1, -.3), 3))
    m.tail(t, [(0, 14, 4), (0, 13, 11), (0, 9, 17)], 4, 2.4, 'blade')
    m.sacs(b, [((3, 18.4, 0), 1.7), ((-3, 18.4, 1), 1.7)])
    return m


@taken('tadpole', 4)
def tadpole4():
    v = VIOLET
    m = Sculpt('tadpole', 4, [((0, 21, -1), 7), ((0, 22, 3), 7)])
    m.hide('body', 'tail')
    b, t = m.on('body'), m.on('tail')
    # it never became a frog. it became what looked at the frog
    m.mass(b, (0, 0, 2), 24, 24, 20, m.pelt('body', .5))
    m.mass(b, (0, 0, 3), 27, 15, 14, phase=1)
    eye(b, (0, 0, -8), (0, 0, -1), 15)
    q = b.child('jaws', (0, 0, -7)).anim('sway', 'z', 8, .05).anim('attack', 'z', 50)
    for i in range(14):
        a = 2 * PI * i / 14
        spike(q, (np.sin(a) * 12.4, -np.cos(a) * 12.4, 0), (-np.sin(a) * .35, np.cos(a) * .35, -1), 12 if i % 2 else 8, 3)
    for i in range(9):
        a = np.radians(-100 + 25 * i)
        l = tentacle(b, (np.sin(a) * 11, -np.cos(a) * 11, 2), (np.sin(a), -np.cos(a), -.1), 3, 5, 3, 1.8, (3, 3), 9, i, m.dark)
        eye(l[-1], (0, 4.6, 0), (0, .5, -1), 5 if i % 2 == 0 else 4)
    for i in range(7):
        a = np.radians(115 + 21.6 * i)
        tentacle(b, (np.sin(a) * 9, -np.cos(a) * 9, 3), (np.sin(a) * .6, .8, .3), 7, 5, 4.4, 1.1, (4, 3 * (i - 3)), 10, i, m.dark if i % 2 else None, 'bone')
    m.tail(t, [(0, 0, 10), (0, -2, 22), (0, -10, 33), (0, -22, 36)], 9, 5, 'blade')
    for x in SIDES:
        m.scythe(b, (x * 10, 6, -2), 12, 3, 14, 16, 4)
    m.sacs(b, [((7, 11, 3), 4), ((-7, 11, 3), 4)], v)
    return m


# ================================================================ axolotl: it always grows back, and never less
AG = ('body/head/left_gills', 'body/head/right_gills', 'body/head/top_gills')
AL = ('body/right_front_leg', 'body/left_front_leg', 'body/right_hind_leg', 'body/left_hind_leg')


def frond(m, b, at, d, length, w, s, phase=0, twigs=2):
    """A gill that branches and ends in eyes."""
    d = unit(np.array(d, float))
    at = np.array(at, float)
    side = unit(np.cross(d, V(0, 0, 1)))
    P = [at, at + d * length * .5 + V(0, -length * .06, length * .06), at + d * length + V(0, -length * .2, 0)]
    limb(b, 'frond', P, [w, w * .7], m.pelt(AG[0], .3), sway=7, phase=phase, joint=m.raw)
    eye(b, P[2], tuple(d * .5 + V(0, 0, -1)), s)
    for k in range(twigs):
        for x in SIDES:
            p = at + d * length * (.35 + .3 * k)
            e = p + (d * .6 + side * x) * length * .3
            limb(b, 'twig', [p, e], [max(1, w * .5)], m.raw, sway=8, phase=phase + k)
            if s > 2 or k:
                eye(b, e, tuple(d * .3 + V(0, 0, -1)), 2 if s < 5 else 3)


@taken('axolotl', 1)
def axolotl1():
    m = Sculpt('axolotl', 1, [((4, 18, 0), 5), ((-4, 19, 4), 5), ((0, 16.6, 2), 5), ((2, 17, -8), 3)])
    b, h = m.on('body'), m.on('body/head')
    for x in SIDES:
        g = m.on(AG[x > 0])
        for i in range(3):
            eye(g, (x * 6.6, 15.4 + 2.4 * i, -5.2), (x * .4, 0, -1), 2)
        eye(h, (x * 2.6, 17.4, -9), (x * .2, 0, -1), 2)
    fang_row(h, (0, 19.6, -9.1), (0, 0, 0), 6, 2, 1)
    # a hand where there was none
    m.arm(b, (3.6, 18, 2), (7, 16, 1), (7, 19, -3), 1.7, 3, 3, m.pelt('body', .3), -30, 0)
    m.sacs(b, [((-4, 18, 1), 1.6), ((-4.2, 19.6, 3), 1.3)])
    m.spine(b, [(0, 16.6, -2), (0, 16.6, 6)], 4, 3, 1.2)
    return m


@taken('axolotl', 2)
def axolotl2():
    m = Sculpt('axolotl', 2, [((4, 18, 0), 7), ((-4, 19, 4), 7), ((0, 16.6, 2), 7), ((2, 17, -8), 4)])
    m.hide(*AG)
    b, h = m.on('body'), m.on('body/head')
    for x in SIDES:
        for i, (a, l) in enumerate(((-70, 7), (-30, 8), (10, 7))):
            frond(m, h, (x * 3.6, 17 + i * 1.2, -5), (x * np.cos(np.radians(a)), np.sin(np.radians(a)), .1), l, 1.8, 3 if i == 1 else 2, i, 1)
        m.eyes(h, ((x * 2.6, 17.6, -9), (x * .2, -.1, -1), 3))
        for i in range(2):
            m.arm(b, (x * 3.6, 18, -1 + 4 * i), (x * 8, 16, -2 + 4.6 * i), (x * 9, 21, -5 + 5 * i), 2, 3, 3.4, m.pelt('body', .3), -30, x + i)
    m.jaw(h, (0, 20, -5), 7, 6, m.pelt('body/head', .3), 26, tongue=3)
    fang_row(h, (0, 20, -9.1), (0, 0, 0), 7, 2, 1)
    m.spine(b, [(0, 16.6, -3), (0, 16.6, 6)], 5, 4, 1.7, 5)
    m.tail(b, [(0, 19, 6), (0, 18.6, 12), (0, 16, 18), (0, 12, 21)], 3, 2, 'eye')
    return m


@taken('axolotl', 3)
def axolotl3():
    m = Sculpt('axolotl', 3, [((0, 18, 0), 9)])
    m.hide(*AG, *AL, 'body/head', 'body/tail')
    m.pose('body', (0, -7, 0), (0, 0, 0), (1.4, 1.4, 1.3))
    b, r = m.on('body'), m.on('')
    own = m.pelt('body', .3)
    # it lost its head twice
    for i, (x, y, z, yaw, k) in enumerate(((-6, 5, -13, 12, 1.1), (6, 7, -12, -14, 1.0))):
        m.neck(r, [(x * .4, 11, -4), (x * .9, 8, -8), (x, y + 1, z + 4)], 6, 5, own)
        h = r.child('head', (x, y, z), (6, yaw, 0), k).anim('sway', 'x', 4, .1, i)
        h.mid(8, 5, 6, m.pelt('body/head', .25))
        for s in SIDES:
            m.eyes(h, ((s * 2.6, -1, -3), (s * .2, -.1, -1), 3))
            for j, a in enumerate((-64, -24, 14)):
                frond(m, h, (s * 3.6, -1 + j, 1), (s * np.cos(np.radians(a)), np.sin(np.radians(a)), .1), 7, 1.8, 2, j + i, 1)
        m.jaw(h, (0, 1.6, 1), 7, 7, m.pelt('body/head', .35), 28, tongue=3)
        fang_row(h, (0, 1.6, -3), (0, 0, 0), 7, 2, 1)
    for x in SIDES:
        for i in range(4):
            m.arm(r, (x * 5, 12, -3 + 4.4 * i), (x * 12, 9, -5 + 5.6 * i), (x * 12, 22, -7 + 6.4 * i), 3, 3, 4, own, -26, x + i)
    m.ribs(b, m.zone('body'), 4, .1, .9, -.6, .6, 1.4, 1, .5, 3)
    m.spine(b, [(0, 16.6, -3), (0, 16.6, 6)], 5, 5, 1.8, 6)
    m.tail(r, [(0, 11, 8), (0, 11, 16), (0, 6, 24), (0, -2, 26)], 5, 3, 'eye')
    return m


@taken('axolotl', 4)
def axolotl4():
    v = VIOLET
    m = Sculpt('axolotl', 4, [((0, 18, 0), 14)])
    m.hide(*AG, *AL, 'body/head', 'body/tail', 'body')
    r = m.on('')
    own = m.pelt('body', .25)
    m.mass(r, (0, 6, -1), 19, 14, 19, own)
    m.mass(r, (0, 7, 14), 15, 12, 14, own, phase=1)
    m.neck(r, [(0, 3, -8), (0, -6, -14), (0, -16, -13)], 14, 11, own)
    h = r.child('head', (0, -20, -18), (10, 0, 0)).anim('sway', 'x', 3, .08)
    h.mid(20, 13, 14, m.pelt('body/head', .22))
    m.gape(h, (0, 3, -7), 17, 7, n=8, fang=6, core_mat=v, tongue=5, lip=3)
    for x in SIDES:
        m.eyes(h, ((x * 6, -3, -7), (x * .2, -.1, -1), 5), ((x * 2, -4.4, -7), (x * .05, -.2, -1), 3), ((x * 10, -1, -2), (x, 0, -.3), 4))
        # a crown of gills, and every tip of it sees
        for j, (a, l) in enumerate(((-78, 26), (-50, 29), (-22, 27), (8, 22))):
            frond(m, h, (x * 8, -4 + 2.4 * j, 2), (x * np.cos(np.radians(a)), np.sin(np.radians(a)), .12), l, 4.4, 6 if j % 2 == 0 else 5, j, 2)
        for i in range(4):
            m.arm(r, (x * 8, 8, -8 + 7.4 * i), (x * 24, 2, -12 + 10 * i), (x * 23, 21, -16 + 12 * i), 6, 4, 7, own, -28, x + i)
        # small ones still growing
        m.arm(r, (x * 7, 0, -9), (x * 12, -5, -14), (x * 7, -3, -22), 3, 3, 5, None, -34, x)
    frond(m, h, (0, -6, 3), (0, -1, .1), 25, 4.4, 6, 9, 2)
    k = small = r.child('second', (6, 0, 17), (0, 168, 0)).anim('sway', 'y', 6, .08)
    k.mid(9, 6, 9, m.pelt('body/head', .3))
    m.jaw(k, (0, 2, 1), 8, 8, m.pelt('body/head', .4), 30)
    m.eyes(k, ((-3, -1, -4.6), (-.2, -.1, -1), 3), ((3, -1, -4.6), (.2, -.1, -1), 3))
    m.ribs(r, Zone_((-9, 0, -8), (9, 12, 18)), 6, .15, 1, -.9, .9, 3, 2, .4, 3)
    m.sacs(r, [((0, 13, -4), 4), ((0, 13, 4), 4.4), ((0, 13, 12), 4)], v)
    m.spine(r, [(0, -2, -6), (0, -2, 5), (0, 0, 19)], 8, 9, 3, 9)
    m.tail(r, [(0, 7, 20), (0, 6, 32), (0, -4, 42), (0, -17, 41)], 9, 5, 'eye')
    return m
