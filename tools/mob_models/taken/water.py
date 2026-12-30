"""Fish, squids, dolphin, nautiluses and guardians."""
from anatomy import *  # noqa: F401,F403
from taken import taken

# ================================================================ cod: the light at the bottom of the sea
CF = ('left_fin', 'right_fin')


@taken('cod', 1)
def cod1():
    m = Sculpt('cod', 1, [((1, 21, 3), 3), ((-1, 22, 5), 3), ((0, 20, -2), 2)])
    b, h = m.on('body'), m.on('head')
    lamp(m, h, [(0, 20, -1), (0, 17, -2), (0, 16.6, -5)], 1, 1, m.lum)
    m.eyes(h, ((1, 21, -1.6), (1, -.1, -.4), 2))
    m.jaw(h, (0, 23.4, -1), 2, 4, m.pelt('head', .3), 24, thick=1, teeth_h=1)
    for i in range(3):
        spike(b, (0, 20, 1 + 2 * i), (0, -1, .7), 3, 1)
    m.sacs(b, [((-1.2, 22, 2), 1)])
    return m


@taken('cod', 2)
def cod2():
    m = Sculpt('cod', 2, [((1, 21, 3), 4), ((-1, 22, 5), 4), ((0, 20, -2), 3)])
    m.hide('nose')
    b, h = m.on('body'), m.on('head')
    m.mass(h, (0, 21, -1), 5, 6, 5, m.pelt('head', .3))
    lamp(m, h, [(0, 18.4, 0), (0, 13, -2), (0, 12, -7), (0, 14, -9)], 1.4, 2, m.lum)
    m.jaw(h, (0, 23.4, 1.4), 5, 7, m.pelt('head', .35), 30, thick=1, teeth_h=3)
    for i in range(4):
        spike(h, (-1.8 + 1.2 * i, 22.6, -3.4), (0, 1, -.3), 3, .9)
    for x in SIDES:
        m.eyes(h, ((x * 2.5, 20, -2), (x, -.2, -.6), 2))
        ray_fin(b, (x * 1, 23, 2), [(x * 6, 22, 5), (x * 6, 25, 7), (x * 3, 27, 7)], 1, m.mat('body'))
    m.ribs(b, m.zone('body'), 3, .1, .9, -.6, .6, 1.2, .7, .5)
    m.spine(b, [(0, 20, 1), (0, 20, 7)], 4, 4, 1.2)
    return m


@taken('cod', 3)
def cod3():
    m = Sculpt('cod', 3, [((0, 21, 3), 6)])
    m.hide('nose', 'head', 'body', 'top_fin', *CF)
    b, h, t = m.on('body'), m.on('head'), m.on('tail_fin')
    own = m.pelt('body', .35)
    m.mass(b, (0, 18, 2), 10, 11, 11, own)
    m.mass(b, (0, 19, 9), 6, 7, 6, own, phase=1)
    up = b.child('upper', (0, 18, -2), (-14, 0, 0)).anim('attack', 'x', -18).anim('sway', 'x', 3, .12)
    up.box(-5, -5, -6, 10, 5, 8, own).box(-4, -.4, -5, 8, 1, 6, maw)
    for i in range(5):
        spike(up, (-4 + 2 * i, -.4, -5.4), (0, 1, -.15), 7 - 2 * (i % 2), 1.4, 6)
    m.jaw(b, (0, 20, 1), 11, 11, own, 24, thick=3, teeth_h=1)
    for i in range(6):
        spike(b, (-4.4 + 1.76 * i, 20.6, -8), (0, -1, -.3), 7 - 2 * ((i + 1) % 2), 1.4, -6)
    lamp(m, up, [(0, -5, 0), (0, -12, -3), (0, -14, -10), (0, -9, -14)], 2, 4, m.lum)
    for x in SIDES:
        m.eyes(up, ((x * 5, -3, -3), (x, -.2, -.5), 3))
        ray_fin(b, (x * 4.6, 20, 4), [(x * 13, 17, 7), (x * 14, 22, 10), (x * 10, 26, 11), (x * 6, 27, 9)], 1.7, m.mat('body'))
    ray_fin(b, (0, 13, 3), [(0, 5, 3), (0, 6, 9), (0, 10, 12)], 1.7, m.mat('body'))
    ray_fin(t, (0, 19, 11), [(0, 9, 19), (0, 15, 22), (0, 22, 22), (0, 28, 18)], 1.8, m.mat('body'), sway=14)
    m.sacs(b, [((5, 20, 6), 1.8), ((-5, 19, 7), 1.8)])
    return m


@taken('cod', 4)
def cod4():
    v = VIOLET
    m = Sculpt('cod', 4, [((0, 21, 3), 9)])
    m.hide('nose', 'head', 'body', 'top_fin', 'tail_fin', *CF)
    b = m.on('body')
    own = m.pelt('body', .4)
    # the light came first. then the teeth
    m.mass(b, (0, 7, 5), 28, 28, 26, own)
    m.mass(b, (0, 9, 21), 17, 19, 15, own, phase=1)
    m.mass(b, (0, 10, 32), 9, 11, 12, own, phase=2)
    up = b.child('upper', (0, 6, -5), (-14, 0, 0)).anim('attack', 'x', -18).anim('sway', 'x', 2, .1)
    up.box(-14, -13, -14, 28, 13, 18, own).box(-12, -.4, -12, 24, 1, 14, maw).box(-9, -16, -10, 18, 3, 13, own)
    for i in range(8):
        t_ = (i - 3.5) / 3.5
        spike(up, (t_ * 12, -.4, -13 + abs(t_) * 2), (0, 1, -.15), 18 - 6 * (i % 2), 3.2, 6)
    m.jaw(b, (0, 11, 2), 29, 26, own, 24, thick=6, teeth_h=2)
    for i in range(9):
        t_ = (i - 4) / 4
        spike(b, (t_ * 12.6, 15, -20 + abs(t_) * 3), (0, -1, -.3), 18 - 6 * ((i + 1) % 2), 3.2, -6)
    e = lamp(m, up, [(0, -14, 0), (0, -31, -6), (0, -37, -22), (0, -27, -34)], 4.4, 8, v)
    for i in range(5):
        a = i * 1.257
        tentacle(e, (np.sin(a) * 2, 12, np.cos(a) * 2), (np.sin(a) * .6, 1, np.cos(a) * .6), 4, 3, 1.4, .6, (5, 5), 13, i, m.dark)
    # smaller lights for smaller fish
    for x in SIDES:
        lamp(m, up, [(x * 9, -12, -4), (x * 16, -23, -8), (x * 18, -23, -18)], 2.4, 4, TEAL if x > 0 else VENOM)
        m.eyes(up, ((x * 14, -7, -6), (x, -.2, -.5), 7), ((x * 11, -12, -10), (x * .6, -.6, -1), 4))
        ray_fin(b, (x * 13, 12, 8), [(x * 32, 1, 14), (x * 38, 11, 20), (x * 33, 22, 24), (x * 22, 28, 22)], 4, m.mat('body'), .2)
        m.arm(b, (x * 11, 19, 3), (x * 20, 25, -4), (x * 13, 28, -17), 4, 4, 10, None, -30, x)
        for i in range(4):
            plate(b, (x * 14, 0 + 6 * i, 9 + i), (0, x * 90, 0), 9, 6, 3, .25, glow_mat=v)
    ray_fin(b, (0, -7, 6), [(0, -29, 5), (0, -29, 17), (0, -20, 26), (0, -9, 29)], 4, m.mat('body'), .2)
    ray_fin(b, (0, 10, 36), [(0, -17, 52), (0, -5, 60), (0, 10, 58), (0, 25, 58), (0, 34, 48)], 4.4, m.mat('body'), .2, sway=14)
    m.sacs(b, [((0, 22, 6), 5), ((6, 21, 14), 4), ((-6, 21, 14), 4)], v)
    return m


# ================================================================ salmon: it carries the next generation, of something
ROE = Mat('#6b1c05 #a83808 #e06414 #ff9430 #ffc46a #fff0c8', base=.5, noise=.2)


def roe(b, spots, k=1.0):
    for i, (p, r) in enumerate(spots):
        q = b.child('roe', p, (13 * i, 31 * i, 0)).anim('pulse', 'x', .07, .15, i)
        r = max(1, int(round(r * k)))
        q.mid(r, r, r, sac(ROE, NECRO, 5))
        if r > 2:
            q.mid(1 + r // 3, 1 + r // 3, r + .0 if False else r, core(INK_), .1)


INK_ = Mat('#120509 #1c0a12 #2a1020', base=.4)


@taken('salmon', 1)
def salmon1():
    m = Sculpt('salmon', 1, [((1.5, 19, -3), 4), ((-1.5, 21, 4), 4), ((0, 18, -9), 2)])
    f, k, h = m.on('body_front'), m.on('body_back'), m.on('head')
    # the hook on its jaw did not stop growing
    limb(h, 'kype', [(0, 21.6, -9), (0, 21.6, -12), (0, 18.6, -13)], [1.8, 1.2], bones(.15))
    limb(h, 'kype', [(0, 18.6, -9.6), (0, 19, -12), (0, 21, -13)], [1.6, 1.1], bones(.15))
    m.eyes(h, ((1, 19.4, -9), (1, -.1, -.4), 2))
    roe(f, (((1.6, 20, -2), 2), ((1.8, 21.6, -.4), 2), ((1.6, 21.6, -3.6), 1)))
    for i in range(3):
        spike(f, (0, 17.5, -6 + 2.4 * i), (0, -1, .7), 4, 1.2)
    spike(k, (0, 17.5, 6), (0, -1, .8), 3, 1)
    return m


@taken('salmon', 2)
def salmon2():
    m = Sculpt('salmon', 2, [((1.5, 19, -3), 6), ((-1.5, 21, 4), 6), ((0, 18, -9), 4)])
    f, k, h = m.on('body_front'), m.on('body_back'), m.on('head')
    for x in SIDES:
        limb(h, 'kype', [(x * .7, 21.6, -8), (x * 2, 23, -13), (x * 1.4, 19, -16), (x * .8, 16, -15)], [2, 1.7, 1.2], bones(.12))
        m.eyes(h, ((x * 1.2, 19.2, -9), (x, -.2, -.5), 2))
        roe(f, [((x * (1.8 + .5 * (i % 2)), 18.6 + 1.3 * (i % 4), -5.4 + 1.3 * i), 2 + i % 2) for i in range(5)])
        for i in range(3):
            limb(f, 'rib', [(x * 1.2, 17.6, -5 + 2.4 * i), (x * 4.4, 19, -5 + 2.4 * i), (x * 3.8, 22.6, -5 + 2.4 * i)], [1.2, .9], bones(.1), hinge=[('sway', 'z', x * 5, .1, i)])
        ray_fin(k, (x * 1.4, 21, 3), [(x * 6, 20, 7), (x * 6, 24, 8)], 1, m.mat('body_back'))
    m.jaw(h, (0, 21.4, -7.6), 3, 5, m.pelt('head', .4), 26, thick=1, teeth_h=2)
    m.spine(f, [(0, 17.5, -7), (0, 17, 0)], 4, 5, 1.5, 3)
    m.spine(k, [(0, 17, 1), (0, 17.5, 8)], 4, 4, 1.4, 3)
    return m


@taken('salmon', 3)
def salmon3():
    m = Sculpt('salmon', 3, [((0, 20, 0), 9)])
    m.hide('head', 'left_fin', 'right_fin', 'body_front/top_front_fin', 'body_back/top_back_fin')
    m.pose('body_front', (0, 0, 0), (0, 0, 0), (1.9, 1.7, 1.2)).pose('body_back', (0, 0, 1), (0, 0, 0), (1.6, 1.4, 1.2))
    f, k, h, r = m.on('body_front'), m.on('body_back'), m.on('head'), m.on('')
    # its belly is a net that holds more than it should
    for i in range(16):
        a = i * 2.4
        s = -7 + .9 * i
        p = V(np.sin(a) * 4, 24 + np.cos(a) * 1.6, s)
        roe(r, [(p, 3 + i % 3)])
    for i in range(5):
        for x in SIDES:
            limb(r, 'net', [(x * 3, 19, -7 + 3.4 * i), (x * 6.4, 24, -7 + 3.4 * i), (x * 2, 28, -7 + 3.4 * i)], [1.6, 1.2], bones(.1), hinge=[('sway', 'z', x * 3, .1, i)])
    s = m.skull(h, (0, 21, -6), 6, 6, 5, 6, turn=(6, 0, 0), eyes=2)
    m.jaw(h, (0, 21.6, -6), 5, 10, m.pelt('head', .4), 26, teeth_h=2)
    for x in SIDES:
        limb(h, 'kype', [(x * 1.6, 23, -12), (x * 5, 25, -18), (x * 5, 17, -22), (x * 2.6, 12, -20)], [3, 2.6, 1.7], bones(.1))
        ray_fin(r, (x * 4, 20, -2), [(x * 13, 15, 3), (x * 14, 21, 6), (x * 10, 26, 7)], 1.7, m.mat('body_back'))
        m.eyes(f, ((x * 1.6, 18.6, -5), (x, -.2, -.2), 2))
    ray_fin(f, (0, 17.4, -4), [(0, 11, -4), (0, 11, 1), (0, 14, 4)], 1.4, m.mat('body_back'))
    m.tail(k, [(0, 20, 9), (0, 20, 14), (0, 17, 20)], 3, 2, 'blade')
    return m


@taken('salmon', 4)
def salmon4():
    v = VIOLET
    m = Sculpt('salmon', 4, [((0, 20, 0), 13)])
    m.hide('head', 'left_fin', 'right_fin', 'body_front/top_front_fin', 'body_back/top_back_fin', 'body_front', 'body_back', 'body_back/back_fin')
    f, k, r = m.on('body_front'), m.on('body_back'), m.on('')
    own = m.pelt('body_back', .28)
    # a river of itself
    P = curve([(0, 0, -20), (0, 4, -10), (0, 12, 0), (0, 14, 12), (0, 8, 24), (0, 8, 36), (0, 15, 47), (0, 14, 58)], 13)
    for i in range(len(P) - 1):
        c, d = (P[i] + P[i + 1]) / 2, P[i + 1] - P[i]
        w = [11, 14, 16, 17, 16, 15, 13, 12, 10, 8, 6, 5, 4][i]
        q = r.child('segment', c, look(-d)).anim('sway', 'y', 5, .1, i * .55)
        q.mid(w, int(w * 1.15), int(np.linalg.norm(d)) + 3, own if i % 3 else m.raw)
        if i < 10:
            spike(q, (0, -w * .56, 0), (0, -1, .8), 10 - i * .5, 2.6)
        if 0 < i < 9:
            for x in SIDES:
                limb(q, 'net', [(x * w * .4, 0, 0), (x * w * .75, w * .6, 0), (x * w * .2, w * 1.05, 0)], [2.4, 1.6], bones(.1), hinge=[('sway', 'z', x * 3, .1, i)])
            roe(q, [((np.sin(j * 2.1 + i) * w * .3, w * .72 + np.cos(j * 2.1) * 1.6, -2 + 2.4 * j), 5 - j % 2) for j in range(3)])
            if i in (2, 5, 7):
                hatchling(q, (0, w * .95, 0), (0, 1, -.5), 1.6, i)
    e = P[0]
    s = m.skull(r, e + V(0, 2, -4), 13, 12, 10, 14, turn=(6, 0, 0), eyes=4, teeth_h=4)
    m.jaw(r, e + V(0, 3, -4), 11, 22, m.pelt('head', .4), 28, teeth_h=4, tongue=5)
    for x in SIDES:
        limb(r, 'kype', [e + V(x * 4, 8, -16), e + V(x * 14, 13, -28), e + V(x * 15, -6, -39), e + V(x * 8, -20, -36)], [6.4, 5.4, 3.4], bones(.08))
        limb(s, 'kype', [(x * 4, -4, -18), (x * 9, 2, -25), (x * 7, 9, -27)], [4, 2.6], bones(.1))
        m.eyes(s, ((x * 6.6, -6, -7), (x, -.1, -.4), 5), ((x * 3, -11, -8), (x * .2, -.7, -1), 3))
        for z, l in ((2, 1), (26, .7)):
            y = 13 if z == 2 else 9
            ray_fin(r, (x * 8, y, z), [(x * (8 + 22 * l), y - 13 * l, z + 9), (x * (8 + 28 * l), y - 1, z + 15), (x * (8 + 24 * l), y + 12 * l, z + 18), (x * (8 + 12 * l), y + 18 * l, z + 16)], 3.4, m.mat('body_back'), .18, phase=x + z)
    ray_fin(r, (0, 14, 57), [(0, -9, 72), (0, 4, 78), (0, 18, 78), (0, 34, 72)], 4, m.mat('body_back'), .18, sway=14)
    return m


# ================================================================ tropical fish: the reef wears it
CORAL = [Mat(c, base=.5, noise=.25) for c in ('#6b0f3a #a81a5a #e0408a #ff7ab4 #ffc0dc', '#5a3a05 #a86c0a #e8a81c #ffd552 #fff2b0', '#063a5a #0c66a0 #2a9ae0 #74cbff #c8f0ff', '#4a0f6b #7a1fa8 #ae4ae0 #d68cff #f2d0ff', '#6b1505 #a8300c #e05a24 #ff8f5a #ffd0b4')]


def coral(b, at, d, length, w, k=0, twigs=3, phase=0):
    """A branching coral whose polyps are mouths."""
    mat = CORAL[k % 5]
    skin = lambda f: (f.fill(mat), f.fill(CORAL[(k + 1) % 5], f.noise(f.P, 2, 51 + k) > .5))[0]
    d = unit(np.array(d, float))
    at = np.array(at, float)
    side = unit(np.cross(d, V(.3, .2, 1)))
    back = np.cross(d, side)
    P = [at, at + d * length * .5 + side * length * .06, at + d * length]
    tip = limb(b, 'coral', P, [w, w * .75], skin, sway=2, phase=phase)[-1]
    top = tip.child('polyp', *seen(tip, b, P[-1], aim(d)))
    r = max(2, int(round(w * 1.3)))
    top.mid(r, 2, r, skin).box(-r / 2 + .5, 1, -r / 2 + .5, r - 1, 0 + 1, r - 1, maw)
    for i in range(4):
        a = i * PI / 2
        spike(top, (np.sin(a) * r * .4, .8, np.cos(a) * r * .4), (-np.sin(a) * .2, 1, -np.cos(a) * .2), max(1.6, w * .7), max(.8, w * .3))
    for i in range(twigs):
        a = i * 2.4 + phase
        n = side * np.sin(a) + back * np.cos(a)
        p = at + d * length * (.3 + .5 * i / max(twigs, 1))
        e = p + (n + d * .8) * length * .34
        twig = limb(b, 'coral', [p, e], [max(1, w * .6)], skin, sway=3, phase=phase + i)[-1]
        twig.child('polyp', *seen(twig, b, e, aim(n + d * .8))).mid(max(2, int(w * .9)), 1, max(2, int(w * .9)), skin).mid(max(1, int(w * .9) - 1), 2, max(1, int(w * .9) - 1), maw if i % 2 else core(VENOM))


@taken('tropical_fish', 1)
def tropical1():
    m = Sculpt('tropical_fish', 1, [((1, 21, 0), 2), ((-1, 22, 1), 2)])
    b = m.on('body')
    coral(b, (.4, 20.6, 0), (.2, -1, .2), 4, 1.2, 0, 2)
    coral(b, (-.6, 20.6, 1.6), (-.6, -1, .4), 3, 1, 1, 1)
    m.eyes(b, ((1, 21.6, -2), (1, 0, -.4), 2))
    fang_row(b, (0, 22.4, -3.1), (0, 0, 0), 2, 1, 1)
    m.sacs(b, [((-1.2, 22, 0), 1)])
    return m


@taken('tropical_fish', 2)
def tropical2():
    m = Sculpt('tropical_fish', 2, [((1, 21, 0), 4), ((-1, 22, 1), 4)])
    m.hide('top_fin', 'left_fin', 'right_fin')
    m.pose('body', (0, -1, 0), (0, 0, 0), (1.7, 1.5, 1.2))
    b = m.on('body')
    for i, (x, z, k) in enumerate(((0, -1, 7), (.6, 1, 6), (-.6, 2, 5))):
        coral(b, (x * .6, 20.6, z), (x * .5, -1, .3), k * .8, 1.2, i, 2, i)
    for x in SIDES:
        ray_fin(b, (x * .9, 22, 0), [(x * 5, 20, 2), (x * 6, 22.4, 4), (x * 4, 25, 4)], .8, CORAL[0 if x > 0 else 2])
        m.eyes(b, ((x * 1, 21.4, -2), (x, -.1, -.5), 2))
    m.jaw(b, (0, 22.8, -1), 2, 4, m.pelt('body', .3), 28, thick=1, teeth_h=1)
    fang_row(b, (0, 22.6, -3.1), (0, 0, 0), 2, 2, 1)
    return m


@taken('tropical_fish', 3)
def tropical3():
    m = Sculpt('tropical_fish', 3, [((0, 21, 0), 4)])
    m.hide('top_fin', 'left_fin', 'right_fin', 'body', 'tail')
    b, t = m.on('body'), m.on('tail')
    own = m.pelt('body', .3)
    m.mass(b, (0, 17, 1), 8, 12, 12, own)
    for i in range(9):
        a = np.radians(-70 + 17.5 * i)
        z = -3 + (i % 3) * 3.4
        coral(b, (np.sin(a) * 3.4, 12.6 + abs(np.sin(a)) * 3, z), (np.sin(a), -np.cos(a), .25 * (i % 3 - 1)), 9 - 2 * (i % 2), 2, i, 3, i)
    m.gape(b, (0, 18, -5), 7, 6, n=5, fang=4, core_mat=m.lum, lip=2)
    for x in SIDES:
        m.eyes(b, ((x * 3.6, 14, -4.6), (x * .5, -.1, -1), 3))
        ray_fin(b, (x * 4, 18, 1), [(x * 14, 11, 4), (x * 17, 17, 8), (x * 14, 24, 10), (x * 8, 26, 9)], 1.6, CORAL[0 if x > 0 else 2])
    ray_fin(t, (0, 17, 7), [(0, 8, 15), (0, 14, 19), (0, 21, 19), (0, 27, 14)], 1.8, CORAL[1], sway=14)
    return m


@taken('tropical_fish', 4)
def tropical4():
    v = VIOLET
    m = Sculpt('tropical_fish', 4, [((0, 21, 0), 6)])
    m.hide('top_fin', 'left_fin', 'right_fin', 'body', 'tail')
    b, t = m.on('body'), m.on('tail')
    own = m.pelt('body', .35)
    m.mass(b, (0, 3, 2), 20, 30, 28, own)
    m.mass(b, (0, 4, 15), 14, 20, 14, own, phase=1)
    # a whole reef, and it is hungry
    for i in range(19):
        a = np.radians(-100 + 200 * (i * .618 % 1))
        z = -9 + 25 * (i / 18)
        coral(b, (np.sin(a) * 9, 3 - np.cos(a) * 14, z), (np.sin(a) * 1.1, -np.cos(a), .2 * np.sin(i)), 21 - 4 * (i % 4), 4.4, i, 4, i)
    m.gape(b, (0, 6, -12), 17, 12, n=8, fang=9, core_mat=v, lip=4, tongue=5)
    for i, x in enumerate((-9, -3.4, 3.4, 9)):
        m.eyes(b, ((x, -6 + abs(x) * .4, -12.4), (x * .04, -.1, -1), 5 if abs(x) > 5 else 4))
    for x in SIDES:
        ray_fin(b, (x * 10, 7, 2), [(x * 29, -12, 8), (x * 38, -1, 14), (x * 38, 13, 18), (x * 28, 25, 20), (x * 15, 28, 18)], 3.4, CORAL[0 if x > 0 else 2], .1)
        m.scythe(b, (x * 9, 13, -6), 11, 2, 14, 13, 3.6)
    ray_fin(t, (0, 4, 21), [(0, -21, 39), (0, -10, 48), (0, 5, 50), (0, 20, 47), (0, 30, 37)], 4, CORAL[1], .1, sway=12)
    for i in range(5):
        a = i * 1.257
        tentacle(b, (np.sin(a) * 6, 17, 3 + np.cos(a) * 7), (np.sin(a) * .3, 1, .3), 5, 4, 2.6, .9, (5, 5), 11, i, m.dark, 'bone')
    return m


# ================================================================ pufferfish: a mine with an eye in it
PF = ('back_fin', 'left_fin', 'right_fin', 'left_eye', 'right_eye')


@taken('pufferfish', 1)
def puffer1():
    m = Sculpt('pufferfish', 1, [((1, 21, 0), 2), ((-1, 22, 0), 2)])
    b = m.on('body')
    for i, (x, y, z) in enumerate(((1.5, 21.6, .6), (-1.5, 22, .4), (0, 21, 1), (.6, 23, 0), (0, 22, 1.6))):
        spike(b, (x, y, z), (x, y - 22, z), 2.6, .9)
    eye(b, (0, 21.8, -1.5), (0, 0, -1), 2)
    m.sacs(b, [((-1.2, 21.2, -.4), 1)])
    return m


@taken('pufferfish', 2)
def puffer2():
    m = Sculpt('pufferfish', 2, [((1, 21, 0), 3), ((-1, 22, 0), 3)])
    m.hide('body', *PF)
    b = m.on('body')
    q = ball(b, (0, 20, 0), 3.4, m.pelt('body', .35), 16, 4, 1.1, skip=(0, 0, -1))
    eye(q, (0, -.4, -3.2), (0, 0, -1), 4)
    fang_row(q, (0, 2.2, -3), (0, 0, 0), 4, 2, 1)
    for x in SIDES:
        ray_fin(q, (x * 3, .6, 0), [(x * 7, -1, 2), (x * 7, 2, 3)], 1, m.mat('body'))
    ray_fin(q, (0, 0, 3), [(0, -4, 7), (0, 0, 8), (0, 4, 7)], 1, m.mat('body'), sway=14)
    return m


@taken('pufferfish', 3)
def puffer3():
    m = Sculpt('pufferfish', 3, [((1, 21, 0), 4), ((-1, 22, 0), 4)])
    m.hide('body', *PF)
    b = m.on('body')
    q = ball(b, (0, 13, 0), 7.6, m.pelt('body', .4), 30, 8, 2, skip=(0, 0, -1))
    eye(q, (0, -2.4, -7.4), (0, 0, -1), 6)
    m.gape(q, (0, 4, -7), 10, 4, n=5, fang=4, core_mat=m.lum, lip=2)
    for i in range(6):
        a = i * PI / 3 + .5
        v = V(np.cos(a), .3 * np.sin(i * 2), np.sin(a))
        if v[2] > -.6:
            m.eyes(q, (v * 7.4, tuple(v), 3))
    for i in range(4):
        a = i * PI / 2 + .7
        tentacle(q, (np.sin(a) * 3, 6.6, np.cos(a) * 3), (np.sin(a) * .3, 1, np.cos(a) * .3), 5, 3, 1.9, .8, (5, 5), 13, i, m.dark, 'bone')
    m.sacs(q, [((6.6, 3, 2), 2), ((-6.6, 3, 1), 2), ((0, -7, 3), 2)])
    return m


@taken('pufferfish', 4)
def puffer4():
    v = VIOLET
    m = Sculpt('pufferfish', 4, [((1, 21, 0), 5), ((-1, 22, 0), 5)])
    m.hide('body', *PF)
    b = m.on('body')
    q = ball(b, (0, -6, 0), 20, m.pelt('body', .42), 46, 20, 4.4, skip=(0, 0, -1))
    # it bursts along the seams and closes again
    for k in range(3):
        for i in range(10):
            a = 2 * PI * i / 10
            p = [(np.sin(a), -np.cos(a), 0), (np.sin(a) * .7, -np.cos(a), np.sin(a) * .7), (np.sin(a) * -.7, -np.cos(a), np.sin(a) * .7)][k]
            if p[2] > -.5:
                q.child('seam', V(*p) * 17.6, look(p)).mid(5, 5, 3, sac(v if (i + k) % 2 else VENOM, NECRO, 4)).anim('pulse', 'x', .1, .14, i + k)
    eye(q, (0, -7, -19.4), (0, 0, -1), 13)
    for x in SIDES:
        eye(q, (x * 11, -10, -16), (x * .4, -.1, -1), 6)
        eye(q, (x * 9, -16, -13), (x * .4, -.6, -1), 5)
    m.gape(q, (0, 8, -19), 25, 10, n=9, fang=9, core_mat=v, lip=5)
    for i in range(8):
        a = i * PI / 4 + .4
        tentacle(q, (np.sin(a) * 9, 17, np.cos(a) * 9), (np.sin(a) * .3, 1, np.cos(a) * .3), 7, 5, 4, 1.1, (4, 4), 11, i, m.dark if i % 2 else None, 'bone')
    for i in range(4):
        a = i * PI / 2 + PI / 4
        P = V(np.sin(a) * 15, -13, np.cos(a) * 12 + 3)
        limb(q, 'horn', [P, P * 1.4 + V(0, -8, 0), P * 1.5 + V(0, -20, 0), P * 1.1 + V(0, -30, 0)], [5.4, 4.4, 2.8], bones(.08))
    return m


# ================================================================ squid: the kraken was always this
SQ = tuple(f'tentacle{i}' for i in range(8))


def arms(m, extra, w0, w1, tip, armour=False, every=1, glow=None):
    """Longer arms that move with the squid's own."""
    for i, t in enumerate(SQ[::every]):
        b, z = m.on(t), m.zone(t)
        skin = (chitin(2, m.seam, glow_mat=m.lum) if armour and i % 2 else m.dark if i % 2 else m.raw) if glow is None else (sac(glow, NECRO, 4) if i % 2 else m.dark)
        k = len(extra) if isinstance(extra, tuple) else 0
        n, l = extra
        tentacle(b, z(0, 0, 0), (z.c[0] * .06, 1, z.c[2] * .06), n, l, w0, w1, (3, 3), 6, i, skin, None if tip == 'hook' else tip)
        if tip == 'hook':
            for j in range(3):
                claw(b, z(0, .3 + .3 * j, 0), (z.c[0] * -.2, .3, z.c[2] * -.2 - .1), w0 * 2.4, w0 * .6)


@taken('squid', 1)
def squid1():
    m = Sculpt('squid', 1, [((6, 6, 0), 6), ((-6, 10, 2), 6), ((0, 0, 0), 6), ((2, 8, -6), 4)])
    b = m.on('body')
    m.eyes(b, ((2.4, 10, -6), (.1, 0, -1), 4), ((-3.6, 11, -6), (-.1, 0, -1), 3), ((6, 8, -2), (1, 0, -.3), 3))
    m.mandibles(b, (1.4, 15.6, -3), 1.4, 4, 2)
    for i in (0, 3, 5):
        z = m.zone(SQ[i])
        for j in range(3):
            claw(m.on(SQ[i]), z(0, .3 + .25 * j, 0), (z.c[0] * -.2, .4, z.c[2] * -.2), 4, 1.2)
    m.sacs(b, [((-6.2, 6, -1), 2.2), ((-6.4, 9, 1), 1.8)])
    m.spine(b, [(0, 1, 6), (0, 13, 6)], 5, 4, 1.7, up=(0, -.6, 1))
    return m


@taken('squid', 2)
def squid2():
    m = Sculpt('squid', 2, [((6, 6, 0), 9), ((-6, 10, 2), 9), ((0, 0, 0), 8), ((2, 8, -6), 6)])
    b = m.on('body')
    for x in SIDES:
        m.eyes(b, ((x * 6, 9, -2), (x, 0, -.4), 5), ((x * 2.6, 11, -6), (x * .1, 0, -1), 3))
        ray_fin(b, (x * 5, 3, 0), [(x * 15, -6, 1), (x * 18, 1, 2), (x * 14, 8, 2)], 1.9, m.mat('body'))
    m.gape(b, (0, 6, -6), 6, 9, n=3, fang=4, core_mat=m.lum, lip=2)
    arms(m, (5, 5), 2.4, .8, 'hook')
    top = b.child('top', (0, 0, 0))
    for i in range(6):
        a = i * PI / 3
        spike(top, (np.sin(a) * 4, .4, np.cos(a) * 4), (np.sin(a) * .5, -1, np.cos(a) * .5), 8, 2.4)
    m.sacs(b, [((0, 14, 6), 2.6), ((3, 10, 6), 2.2)])
    return m


@taken('squid', 3)
def squid3():
    m = Sculpt('squid', 3, [((0, 8, 0), 13)])
    m.hide('body', *SQ)
    b = m.on('body')
    own = m.pelt('body', .35)
    m.mass(b, (0, 6, 0), 16, 18, 16, own)
    m.mass(b, (0, -6, 2), 12, 12, 12, own, phase=1)
    m.mass(b, (0, -14, 4), 7, 10, 8, own, phase=2)
    # the mantle has split into a face
    m.gape(b, (0, 1, -8), 18, 9, roll=90, n=8, fang=6, core_mat=m.lum, tongue=4)
    for x in SIDES:
        m.eyes(b, ((x * 8.2, 8, -2), (x, 0, -.4), 7), ((x * 5.4, 12, -8), (x * .2, .1, -1), 3))
        ray_fin(b, (x * 5, -6, 3), [(x * 17, -21, 5), (x * 23, -11, 6), (x * 20, 0, 6), (x * 11, 5, 6)], 2.6, m.mat('body'))
        for i in range(3):
            plate(b, (x * 6, -4 + 5 * i, 6), (30, x * 24, 0), 6, 3, 5, .3, glow_mat=m.lum)
    arms(m, (7, 5), 3.6, 1, 'hook', True)
    m.mandibles(b, (3, 15, -6), 4, 9, 3)
    m.spine(b, [(0, -16, 8), (0, -4, 9), (0, 12, 8)], 7, 8, 2.8, up=(0, -.6, 1))
    return m


@taken('squid', 4)
def squid4():
    v = VIOLET
    m = Sculpt('squid', 4, [((0, 8, 0), 18)])
    m.hide('body', *SQ)
    b = m.on('body')
    own = m.pelt('body', .35)
    m.mass(b, (0, 2, 0), 32, 26, 32, own)
    m.mass(b, (0, -17, 4), 25, 20, 25, own, phase=1)
    m.mass(b, (0, -34, 9), 17, 20, 18, own, phase=2)
    m.mass(b, (0, -48, 13), 9, 14, 11, own, phase=3)
    for x in SIDES:
        # one eye on each side is as big as a man
        eye(b, (x * 16.4, 0, -5), (x, 0, -.5), 14)
        m.eyes(b, ((x * 12, -13, -8), (x, -.1, -.7), 6), ((x * 9, 9, -16), (x * .2, .1, -1), 5))
        ray_fin(b, (x * 8, -34, 9), [(x * 30, -63, 14), (x * 43, -47, 16), (x * 42, -28, 16), (x * 28, -14, 15), (x * 14, -10, 14)], 4.4, m.mat('body'), .15)
        plate(b, (x * 10, -20, 13), (30, x * 24, 0), 14, 5, 12, .25, glow_mat=v)
        # two arms reach much further than the others
        P = [(x * 12, 13, -8), (x * 34, 20, -22), (x * 40, 6, -40), (x * 30, -4, -54)]
        e = limb(b, 'reacher', curve(P, 6), [7, 6.4, 5.6, 5, 4.4, 4], lambda i, n: chitin(2, m.seam, glow_mat=v) if i % 2 else m.raw, joint=m.raw, sway=4, hinge=[('attack', 'y', x * 20)])[-1]
        q = e.child('club', (0, 10, 0))
        q.mid(9, 14, 6, m.hard)
        for i in range(4):
            for s in SIDES:
                claw(q, (s * 4, -5 + 4 * i, -1), (s, .4, -.7), 8, 2)
    m.gape(b, (0, -8, -14.6), 34, 13, roll=90, n=10, fang=10, core_mat=v, tongue=5, lip=5)
    arms(m, (8, 8), 6.4, 1.4, 'hook', True)
    m.mandibles(b, (6, 15, -11), 9, 18, 5)
    m.lamprey(b, (0, 15, 0), (0, 1, 0), 9, 3, 2)
    m.spine(b, [(0, -50, 19), (0, -28, 20), (0, -8, 19), (0, 10, 16)], 9, 14, 4.4, 12, up=(0, -.6, 1), sides=5)
    m.sacs(b, [((10, 8, 14), 5), ((-10, 8, 14), 5), ((0, 10, 16), 5.4)], v)
    return m


# ================================================================ glow squid: a lantern for the drowned
LIT = Mat('#04393d #06696c #12a6a0 #3fe0cc #a8fff0 #f0fffc', base=.55, noise=.25)


def bell(m, b, y, r, h, n, mat, skin, fr=4, phase=0):
    """An umbrella of segments with a frill."""
    q = b.child('bell', (0, y, 0)).anim('pulse', 'x', .05, .12, phase)
    k = int(round(r))
    q.mid(int(k * 1.3), 3, int(k * 1.3), skin, 0, (0, -h, 0)).mid(int(k * .8), 4, int(k * .8), sac(mat, NECRO, 5), 0, (0, -h - .6, 0))
    for i in range(n):
        a = 2 * PI * i / n
        p = q.child('segment', (np.sin(a) * r * .55, -h, np.cos(a) * r * .55), (0, np.degrees(a), 0)).child('segment', (0, 0, 0), (28, 0, 0)).anim('sway', 'x', 5, .12, phase)
        w = max(2, int(round(2 * PI * r * .86 / n)))
        l = int(round(h * 1.15))
        p.box(-w / 2, 0, -1, w, l, 2, skin if i % 2 else sac(mat, NECRO, 5))
        p.child('frill', (0, l, 0)).box(-w / 2, 0, 0, w, fr, 0, membrane(mat, .25))
        spike(p, (0, l - .4, .8), (0, .8, 1), fr * 1.4, max(1, fr * .3))
    return q


@taken('glow_squid', 1)
def glow1():
    m = Sculpt('glow_squid', 1, [((6, 6, 0), 6), ((-6, 10, 2), 6), ((0, 0, 0), 6), ((2, 8, -6), 4)])
    b = m.on('body')
    for i, p in enumerate(((6.2, 4, -2), (6.2, 9, 2), (-6.2, 6, 3), (-6.2, 11, -2), (1, 5, -6.2), (-2, 10, 6.2), (2, -.2, 1))):
        b.child('light', p).anim('pulse', 'x', .15, .1, i * 1.3).mid(3, 3, 3, core(m.lum)).mid(4, 2, 2, sac(LIT))
    m.eyes(b, ((-2.6, 11, -6), (-.1, 0, -1), 3), ((3, 10, -6), (.1, 0, -1), 2))
    for t in SQ[::2]:
        z = m.zone(t)
        q = m.on(t)
        for j in range(3):
            q.child('bead', z(0, .3 + .28 * j, 0)).anim('pulse', 'x', .15, .14, j).mid(3, 2, 3, sac(LIT, NECRO, 3))
    lamp(m, b, [(0, 0, 0), (0, -5, -2), (0, -6, -7)], 1.4, 2, m.lum)
    return m


@taken('glow_squid', 2)
def glow2():
    m = Sculpt('glow_squid', 2, [((0, 8, 0), 12)])
    m.hide('body')
    b = m.on('body')
    bell(m, b, 9, 9, 8, 10, m.lum, m.pelt('body', .3), 4)
    c = b.child('star', (0, 6, 0)).spin('y', .05)
    c.mid(4, 4, 4, core(m.lum)).mid(6, 2, 2, core(m.lum)).mid(2, 6, 2, core(m.lum)).mid(2, 2, 6, core(m.lum))
    m.mass(b, (0, 10, 0), 6, 8, 6)
    for x in SIDES:
        m.eyes(b, ((x * 2.6, 12, -3), (x * .5, .1, -1), 3))
    arms(m, (6, 4), 1.9, .7, None, glow=LIT)
    return m


@taken('glow_squid', 3)
def glow3():
    m = Sculpt('glow_squid', 3, [((0, 8, 0), 14)])
    m.hide('body', *SQ)
    b = m.on('body')
    bell(m, b, 4, 15, 13, 14, m.lum, m.pelt('body', .35), 6)
    bell(m, b, -9, 8, 7, 8, m.lum, m.pelt('body', .35), 4, 2)
    c = b.child('star', (0, 1, 0)).spin('y', .05)
    c.mid(7, 7, 7, core(m.lum)).mid(11, 4, 4, core(m.lum)).mid(4, 11, 4, core(m.lum)).mid(4, 4, 11, core(m.lum))
    # those who followed the light
    for i in range(6):
        a = i * PI / 3 + .3
        P = V(np.sin(a) * 9, -8.4, np.cos(a) * 9)
        e = tentacle(b, P, (np.sin(a) * .05, 1, np.cos(a) * .05), 6, 4, 1.8, 1.2, (3, 3), 9, i, m.dark)[-1]
        q = e.child('face', (0, 4, 0), (0, np.degrees(a) + 180, 0), .62)
        m.skull(q, (0, 6, 2), 6, 6, 6, 0, crown=False, eyes=2)
    m.mass(b, (0, 9, 0), 9, 13, 9)
    m.lamprey(b, (0, 15, 0), (0, 1, 0), 3.4, 2)
    for i in range(6):
        a = i * PI / 3
        m.eyes(b, ((np.sin(a) * 4.8, 9, np.cos(a) * 4.8), (np.sin(a), 0, np.cos(a)), 3))
    arms(m, (8, 4), 2.4, .8, None, glow=LIT)
    return m


@taken('glow_squid', 4)
def glow4():
    v = VIOLET
    m = Sculpt('glow_squid', 4, [((0, 8, 0), 18)])
    m.hide('body', *SQ)
    b = m.on('body')
    own = m.pelt('body', .35)
    # three skies, one under the other
    bell(m, b, -4, 32, 27, 20, TEAL, own, 11)
    bell(m, b, -29, 20, 17, 14, VIOLET, own, 8, 2)
    bell(m, b, -46, 11, 10, 9, TEAL, own, 5, 4)
    limb(b, 'stem', [(0, -33, 0), (0, 2, 0)], [6], m.dark)  # the light hangs from it
    c = b.child('star', (0, -9, 0)).spin('y', .035).anim('sway', 'py', 2, .06)
    c.mid(15, 15, 15, sac(v, NECRO, 6)).mid(23, 7, 7, core(TEAL)).mid(7, 23, 7, core(TEAL)).mid(7, 7, 23, core(TEAL)).mid(11, 18, 11, core(v))
    for i in range(10):
        a = i * PI / 5 + .2
        P = V(np.sin(a) * 19, -29, np.cos(a) * 19)  # from under the bell
        e = tentacle(b, P, (np.sin(a) * .07, 1, np.cos(a) * .07), 7 + i % 2, 7, 3, 2, (2, 2), 7, i, m.dark)[-1]
        q = e.child('face', (0, 7, 0), (0, np.degrees(a) + 180, 0), 1.0 if i % 2 else 1.25)
        m.skull(q, (0, 6, 2), 7, 7, 7, 0 if i % 2 else 5, crown=False, eyes=2)
    m.mass(b, (0, 12, 0), 17, 26, 17)
    m.lamprey(b, (0, 24, 0), (0, 1, 0), 7, 3, 3)
    for i in range(8):
        a = i * PI / 4
        m.eyes(b, ((np.sin(a) * 8.8, 8 + 6 * (i % 2), np.cos(a) * 8.8), (np.sin(a), .1, np.cos(a)), 6 if i % 2 == 0 else 4))
    arms(m, (9, 7), 4, 1.2, None, glow=LIT)
    for i in range(6):
        a = i * PI / 3 + .5
        tentacle(b, (np.sin(a) * 7, 22, np.cos(a) * 7), (np.sin(a) * .5, 1, np.cos(a) * .5), 7, 7, 4.6, 1.2, (3, 3), 8, i, m.dark, 'bone')
    return m


# ================================================================ dolphin: still smiling
DF = ('body/left_fin', 'body/right_fin')


@taken('dolphin', 1)
def dolphin1():
    m = Sculpt('dolphin', 1, [((4, 18, 0), 5), ((-4, 17, 5), 5), ((0, 15, 2), 5), ((2, 16, -9), 4)])
    b, h = m.on('body'), m.on('body/head')
    # the smile is wider
    for x in SIDES:
        h.child('grin', (x * 3.9, 20.4, -8.4), (0, x * 90, 0)).child('grin', (0, 0, 0), (0, 0, x * -10)).box(-3, -1, -.5, 6, 2, 1, maw).box(-3, -1, -.7, 6, 2, 0, teeth(1, False), faces=('north',))
        m.eyes(h, ((x * 4, 17.4, -8), (x, -.1, -.3), 3))
    fang_row(h, (0, 20.6, -15.1), (0, 0, 0), 2, 2, 1)
    m.eyes(h, ((1, 15, -9), (.1, -1, -.6), 2))
    m.spine(b, [(0, 15, -4), (0, 15, 7)], 5, 4, 1.6)
    m.bulge(b, m.zone('body'), (.9, .5, .3), 3)
    m.sacs(b, [((-4.2, 18, -2), 1.9), ((-4.4, 20, 0), 1.5)])
    return m


@taken('dolphin', 2)
def dolphin2():
    m = Sculpt('dolphin', 2, [((4, 18, 0), 8), ((-4, 17, 5), 8), ((0, 15, 2), 8), ((2, 16, -9), 6)])
    m.hide('body/head/nose')
    b, h = m.on('body'), m.on('body/head')
    m.jaw(h, (0, 20, -5), 8, 13, m.pelt('body/head', .3), 24, thick=2, teeth_h=2, tongue=4)
    up = h.child('upper', (0, 19, -10), (-10, 0, 0)).anim('attack', 'x', -14)
    up.box(-3, -3, -6, 6, 3, 7, m.pelt('body/head', .3)).box(-2.5, -.4, -5.6, 5, 1, 6, maw)
    for i in range(6):
        for x in SIDES:
            if i < 5:
                spike(up, (x * 2.6, -.2, -5.4 + 1.6 * i), (x * .2, 1, -.2), 3, 1)
    for x in SIDES:
        m.eyes(h, ((x * 4, 17, -8), (x, -.2, -.3), 3), ((x * 4, 16, -5), (x, -.2, 0), 2))
        f = m.on(DF[x < 0])
        blade_ = limb(f, 'blade', [(x * 5, 22, -1), (x * 10, 24, 1), (x * 13, 25, 6)], [2.4, 1.6], bones(.12), flat=.4)
    m.spine(b, [(0, 15, -4), (0, 14.6, 1), (0, 15, 7)], 6, 7, 2.2, 5)
    m.ribs(b, m.zone('body'), 4, .2, 1, -.5, .7, 2, 1.1, .5, 3)
    b.child('gill', (0, 21, -4)).mid(9, 3, 2, maw)
    return m


@taken('dolphin', 3)
def dolphin3():
    m = Sculpt('dolphin', 3, [((0, 18, 2), 12)])
    m.hide('body/head/nose', 'body/head', *DF)
    m.pose('body', (0, -2, 0), (0, 0, 0), (1.3, 1.25, 1.15))
    b, h = m.on('body'), m.on('body/head')
    own = m.pelt('body', .3)
    # four jaws, each with its own smile
    m.mass(h, (0, 18, -8), 9, 9, 8, own)
    q = h.child('face', (0, 18, -11))
    q.mid(6, 6, 1, maw).mid(3, 3, 1, core(m.lum), 0, (0, 0, -.6))
    for i in range(4):
        p = petal(q.child('ring', (0, 0, 0), (0, 0, 45 + 90 * i)), (0, -3, 0), (-26, 0, 0), 5, 13, own, 24)
    for x in SIDES:
        m.eyes(h, ((x * 4.6, 16, -9), (x, -.2, -.3), 4), ((x * 4.6, 20, -6), (x, .1, -.1), 3))
        m.scythe(b, (x * 3.6, 20, -2), 8, 2, 8, 10, 3)
        ray_fin(b, (x * 3.6, 20, 2), [(x * 13, 18, 7), (x * 15, 22, 11), (x * 11, 25, 12)], 1.9, m.mat('body'))
        m.arm(b, (x * 3, 21, -4), (x * 7, 25, -8), (x * 3, 26, -14), 2.4, 3, 5, None, -30, x)
    m.spine(b, [(0, 15, -4), (0, 14.6, 1), (0, 15, 7)], 7, 9, 2.6, 7, sides=5)
    m.ribs(b, m.zone('body'), 5, .15, 1, -.3, .8, 2.4, 1.3, .4, 3)
    m.sacs(b, [((0, 22, 0), 2.4), ((0, 22, 5), 2.4)])
    t = m.on('body/tail/tail_fin')
    for x in SIDES:
        limb(t, 'fluke', [(x * 2, 20.8, 17), (x * 9, 20, 20), (x * 14, 18, 26)], [3, 2], bones(.12), flat=.5)
    return m


@taken('dolphin', 4)
def dolphin4():
    v = VIOLET
    m = Sculpt('dolphin', 4, [((0, 18, 2), 18)])
    m.hide('body/head/nose', 'body/head', *DF, 'body', 'body/back_fin', 'body/tail', 'body/tail/tail_fin')
    b, h, t = m.on('body'), m.on('body/head'), m.on('body/tail')
    own = m.pelt('body', .32)
    m.mass(b, (0, 8, -2), 25, 24, 26, own)
    m.mass(b, (0, 8, 15), 19, 19, 18, own, phase=1)
    m.mass(h, (0, 6, -19), 21, 20, 14, own, phase=2)
    q = h.child('face', (0, 6, -26))
    q.mid(16, 16, 2, maw).mid(8, 8, 1, core(v), 0, (0, 0, -1)).anim('pulse', 'x', .03, .2)
    for i in range(4):
        petal(q.child('ring', (0, 0, 0), (0, 0, 45 + 90 * i)), (0, -8, 0), (-24, 0, 0), 13, 31, own, 26)
    for i in range(3):
        tentacle(q, (4 * np.sin(i * 2.1), 4 * np.cos(i * 2.1), -1), (.2 * np.sin(i * 2.1), .2 * np.cos(i * 2.1), -1), 6, 5, 3.4, 1, (4, 4), 13, i, None, 'bone', attack=-24)
    for x in SIDES:
        m.eyes(h, ((x * 10.6, 1, -20), (x, -.2, -.3), 7), ((x * 10.6, 8, -15), (x, 0, -.1), 5), ((x * 7, -4, -22), (x * .5, -1, -.4), 4))
        # flippers that became legs, then blades
        m.scythe(b, (x * 11, 13, -7), 22, 6, 24, 25, 6)
        m.scythe(b, (x * 11, 12, 3), 22, 2, 8, 22, 5, phase=2)
        ray_fin(b, (x * 11, 12, 10), [(x * 35, 3, 20), (x * 42, 13, 29), (x * 34, 23, 32), (x * 20, 26, 28)], 4, m.mat('body'), .18)
        plate(b, (x * 9, -2, -4), (0, 0, x * 30), 14, 5, 20, .22, glow_mat=v)
        limb(h, 'horn', [(x * 7, -2, -17), (x * 15, -10, -18), (x * 17, -23, -24), (x * 12, -32, -31)], [6, 5, 3], bones(.08))
        limb(t, 'fluke', [(x * 3, 8, 40), (x * 19, 6, 47), (x * 32, 2, 60)], [8, 5.4], lambda i, n: (own, bones(.06)(i, n))[i], flat=.4, hinge=[('sway', 'x', 12, .1)])
    limb(t, 'tail', [(0, 8, 20), (0, 9, 30), (0, 8, 41)], [13, 9], own, joint=own, sway=5, hinge=[('sway', 'x', 8, .1)])
    ray_fin(b, (0, -4, 0), [(0, -30, 7), (0, -31, 19), (0, -20, 26), (0, -6, 27)], 5, m.mat('body'), .18)
    m.spine(b, [(0, -3.6, -14), (0, -4, -4)], 4, 14, 4.4, 12, sides=7)
    m.spine(b, [(0, -1, 14), (0, 1, 26)], 4, 10, 3.4, 10)
    m.ribs(b, Zone_((-12, -3, -8), (12, 19, 22)), 7, .2, 1, -.8, .9, 4.4, 2.6, .35, 3)
    m.sacs(b, [((0, 20, -6), 5), ((0, 20, 4), 5.4), ((0, 18, 14), 5)], v)
    return m


# ================================================================ nautilus: it winds inward for ever
NB, NS = 'root/body', 'root/shell'
NM = (NB + '/inner_mouth', NB + '/lower_mouth', NB + '/upper_mouth')


def spiral(b, at, r, n, turns, w, skin, thorn=0, eyes=0, x=0, start=0.0, shrink=.86, glow=None):
    """A flat snail shell in the plane of x. Returns the centre part."""
    q = b.child('spiral', at)
    p, a, R = [], start, r
    for i in range(n + 1):
        t = i / n
        R = r * (1 - shrink * t)
        a = start + turns * 2 * PI * t
        p.append((V(x * t, -np.cos(a) * R, -np.sin(a) * R), R))
    for i in range(n):
        c, d = (p[i][0] + p[i + 1][0]) / 2, p[i + 1][0] - p[i][0]
        k = max(1.0, w * (1 - .72 * i / n))
        s = q.child('coil', c, look(d))
        W = int(round(k))
        s.mid(W, W, int(np.ceil(np.linalg.norm(d))) + 1, skin(i, n))
        o = unit(c - V(c[0], 0, 0))
        if thorn and i % 2 == 0:
            spike(q, c + o * k * .45, o, thorn * (1 - .6 * i / n), max(1, k * .28), 8)
        if eyes and i % eyes == 0:
            for e in SIDES:
                eye(q, c + V(e * k * .5, 0, 0), (e, 0, -.2), max(2, int(k * .55)))
    return q


@taken('nautilus', 1)
def nautilus1():
    m = Sculpt('nautilus', 1, [((7, 14, 0), 7), ((-7, 12, 4), 7), ((0, 6, 0), 7), ((4, 18, 10), 4)])
    s, b = m.on(NS), m.on(NB)
    # the shell looks where it is going
    eye(s, (0, 13, -8), (0, 0, -1), 6)
    for i in range(6):
        a = i * PI / 3 + .5
        spike(s, (np.sin(a) * 4.4, 13 - np.cos(a) * 4.4, -8), (np.sin(a), -np.cos(a), -.8), 4, 1.4)
    for x in SIDES:
        m.eyes(s, ((x * 7, 11, 2), (x, 0, 0), 3))
    for i in range(6):
        tentacle(b, (-4 + 1.6 * i, 18 + (i % 2) * 3, 17), ((i - 2.5) * .12, .1, 1), 4, 3, 1.5, .6, (4, 5), 12, i, m.dark if i % 2 else None)
    m.spine(s, [(0, 6, -7), (0, 6, 9)], 6, 4, 1.8)
    return m


@taken('nautilus', 2)
def nautilus2():
    m = Sculpt('nautilus', 2, [((7, 14, 0), 10), ((-7, 12, 4), 10), ((0, 6, 0), 9), ((4, 18, 10), 6)])
    s, b = m.on(NS), m.on(NB)
    own = m.pelt(NS, .15)
    # another turn of the shell on either side
    for x in SIDES:
        spiral(s, (x * 7.4, 15, 1), 8, 12, 1.6, 4, lambda i, n: own if i % 3 else bones(.1)(i, n), 4, 0, x * 3)
        eye(s, (x * 10.6, 15, 1), (x, 0, -.2), 3)
        m.eyes(s, ((x * 4.4, 9, -8), (x * .1, -.1, -1), 4))
    m.gape(s, (0, 16, -8), 11, 7, n=6, fang=5, core_mat=m.lum)
    m.spine(s, [(0, 6, -7), (0, 5.6, 1), (0, 6, 11)], 7, 7, 2.4, 6, sides=4)
    for i in range(8):
        tentacle(b, (-4 + 1.15 * i, 17 + (i % 3) * 2.4, 17), ((i - 3.5) * .14, (i % 3 - 1) * .2, 1), 5, 4, 2.1, .7, (4, 5), 12, i, m.dark if i % 2 else None, 'bone' if i % 3 == 0 else None)
    return m


@taken('nautilus', 3)
def nautilus3():
    m = Sculpt('nautilus', 3, [((0, 14, 2), 14)])
    m.hide(NS, *NM)
    r, b = m.on(''), m.on(NB)
    own = m.pelt(NS, .2)
    s = m.on(NS)
    spiral(s, (0, 6, 2), 15, 18, 1.8, 11, lambda i, n: own if i % 3 else chitin(2, m.seam, glow_mat=m.lum), 8, 3, 0, 2.6, .82)
    c = s.child('star', (0, 6, 2)).spin('x', .06)
    c.mid(5, 5, 5, core(m.lum)).mid(11, 3, 3, core(m.lum)).mid(3, 8, 3, core(m.lum)).mid(3, 3, 8, core(m.lum))
    m.mass(b, (0, 17, -6), 12, 11, 12)
    m.gape(b, (0, 18, -12), 12, 8, n=6, fang=6, core_mat=m.lum, tongue=5)
    for x in SIDES:
        m.eyes(b, ((x * 5, 12.6, -11), (x * .4, -.3, -1), 4))
        m.arm(b, (x * 5, 19, -8), (x * 12, 21, -13), (x * 8, 23, -21), 3, 3, 5, None, -34, x)
    for i in range(10):
        a = i * PI / 5
        tentacle(b, (np.sin(a) * 4, 18 + np.cos(a) * 3, 14), (np.sin(a) * .4, np.cos(a) * .4, 1), 6, 4.4, 2.8, .8, (3, 4), 11, i, m.dark if i % 2 else None, 'bone' if i % 3 == 0 else None)
    return m


@taken('nautilus', 4)
def nautilus4():
    v = VIOLET
    m = Sculpt('nautilus', 4, [((0, 14, 2), 20)])
    m.hide(NS, *NM, NB)
    b, s = m.on(NB), m.on(NS)
    own = m.pelt(NS, .2)
    # do not follow the turns with your eyes
    spiral(s, (0, -13, 4), 35, 30, 2.5, 22, lambda i, n: own if i % 3 else chitin(3, m.seam, glow_mat=v), 17, 3, 0, 2.7, .86)
    c = s.child('star', (0, -13, 4)).spin('x', .04)
    c.mid(9, 9, 9, core(v)).mid(23, 5, 5, core(v)).mid(5, 15, 5, core(v)).mid(5, 5, 15, core(v))
    m.mass(b, (0, 11, -16), 24, 22, 20)
    m.gape(b, (0, 13, -26), 22, 14, n=9, fang=10, core_mat=v, tongue=6, lip=5)
    for i in range(5):
        a = np.radians(-60 + 30 * i)
        m.eyes(b, ((np.sin(a) * 11, 6 - np.cos(a) * 5, -25), (np.sin(a) * .4, -np.cos(a) * .3, -1), 7 if i == 2 else 5))
    for x in SIDES:
        m.arm(b, (x * 11, 14, -18), (x * 26, 18, -26), (x * 18, 24, -44), 6, 4, 11, None, -34, x)
        m.scythe(b, (x * 11, 6, -14), 17, 12, 22, 24, 5)
        limb(b, 'horn', [(x * 9, 1, -21), (x * 19, -6, -26), (x * 21, -19, -34)], [5.4, 3.4], bones(.08))
    for i in range(14):
        a = i * PI / 7
        tentacle(b, (np.sin(a) * 9, 11 + np.cos(a) * 8, 3), (np.sin(a) * .5, np.cos(a) * .5 + .1, 1), 7, 7, 5.4, 1.2, (2, 3), 9, i, m.dark if i % 2 else None, 'bone' if i % 3 == 0 else None)
    m.sacs(b, [((0, 22, -14), 5), ((7, 20, -8), 4.4), ((-7, 20, -8), 4.4)], v)
    return m


# ---------------------------------------------------------------- zombie nautilus: the ones it dragged down are still inside
@taken('zombie_nautilus', 1)
def znautilus1():
    m = Sculpt('zombie_nautilus', 1, [((7, 14, 0), 7), ((-7, 12, 4), 7), ((0, 6, 0), 7), ((4, 18, 10), 4)])
    s, b = m.on(NS), m.on(NB)
    m.arm(s, (4, 12, -7), (8, 10, -12), (5, 14, -17), 2.4, 4, 3.4, None, -30, 0)
    s.child('hole', (4, 12, -8)).mid(5, 5, 1, maw)
    s.child('hole', (-7, 14, 2)).mid(1, 6, 6, maw)
    m.arm(s, (-6, 14, 2), (-12, 12, 0), (-13, 18, -4), 2.2, 4, 3.2, None, -30, 2)
    m.eyes(s, ((-3, 12, -8), (-.1, 0, -1), 4))
    for i in range(5):
        tentacle(b, (-4 + 2 * i, 20, 17), ((i - 2) * .14, .1, 1), 4, 3, 1.5, .6, (4, 5), 12, i, m.dark)
    m.sacs(s, [((7.2, 10, 2), 2.2), ((7.4, 13, 4), 1.8)])
    return m


@taken('zombie_nautilus', 2)
def znautilus2():
    m = Sculpt('zombie_nautilus', 2, [((7, 14, 0), 10), ((-7, 12, 4), 10), ((0, 6, 0), 9), ((4, 18, 10), 6)])
    s, b = m.on(NS), m.on(NB)
    g = s.child('hole', (0, 14, -8))
    g.mid(12, 14, 1, maw)
    m.skull(s, (0, 15, -6), 7, 7, 5, 1, eyes=2)
    for x in SIDES:
        for i in range(3):
            limb(s, 'edge', [(x * 6, 8 + 5 * i, -7), (x * 9, 9 + 5 * i, -10), (x * 6, 10 + 5 * i, -13)], [2.2, 1.5], bones(.1))
        m.arm(s, (x * 4, 18, -7), (x * 10, 19, -12), (x * 6, 22, -19), 2.8, 4, 4, None, -34, x)
        m.arm(s, (x * 6.4, 11, 2), (x * 13, 7, -1), (x * 15, 12, -7), 2.4, 4, 4, None, -30, x + 2)
        m.eyes(s, ((x * 7, 17, 6), (x, 0, 0), 4))
    m.spine(s, [(0, 6, -6), (0, 6, 10)], 6, 6, 2.2, 6)
    for i in range(7):
        tentacle(b, (-4 + 1.3 * i, 18 + (i % 2) * 3, 17), ((i - 3) * .14, .1, 1), 5, 4, 2, .7, (4, 5), 12, i, m.dark if i % 2 else None)
    return m


@taken('zombie_nautilus', 3)
def znautilus3():
    m = Sculpt('zombie_nautilus', 3, [((0, 14, 2), 14)])
    m.hide(*NM)
    m.pose(NS, (0, -3, 3), (-12, 0, 0), 1.35)
    s, b, r = m.on(NS), m.on(NB), m.on('')
    # half a drowned man pulls the shell along
    m.mass(r, (0, 8, -13), 11, 13, 8)
    m.chest(r, Zone_((-5, 2, -17), (5, 15, -9)), 5, .05, .95, 3.4, 1.3, sway=5)
    m.neck(r, [(0, 3, -13), (0, -2, -16), (0, -4, -19)], 5, 4)
    k = m.skull(r, (0, -2, -17), 8, 8, 7, 0, turn=(8, 0, 0), eyes=3)
    m.jaw(r, (0, -1.6, -18), 6, 8, m.dark, 40, tongue=4)
    for x in SIDES:
        m.arm(r, (x * 6, 4, -14), (x * 14, 9, -18), (x * 11, 20, -27), 4, 4, 6, None, -40, x)
        m.arm(r, (x * 5, 11, -14), (x * 11, 17, -17), (x * 6, 22, -25), 3, 4, 5, None, -34, x + 2)
        for i in range(3):
            limb(r, 'edge', [(x * 7, 4 + 6 * i, -7), (x * 12, 5 + 6 * i, -11), (x * 9, 6 + 6 * i, -15)], [2.6, 1.8], bones(.1))
        m.arm(s, (x * 6.4, 11, 4), (x * 12, 5, 1), (x * 14, 10, -4), 2.2, 4, 4, None, -30, x + 1)
        m.eyes(s, ((x * 7, 16, 5), (x, 0, -.1), 4))
    m.spine(s, [(0, 6, -6), (0, 6, 10)], 6, 7, 2.4, 6)
    for i in range(9):
        a = i * 2 * PI / 9
        tentacle(b, (np.sin(a) * 4, 19 + np.cos(a) * 3, 15), (np.sin(a) * .4, np.cos(a) * .4, 1), 6, 4.4, 2.6, .8, (3, 4), 11, i, m.dark if i % 2 else None)
    return m


@taken('zombie_nautilus', 4)
def znautilus4():
    v = VIOLET
    m = Sculpt('zombie_nautilus', 4, [((0, 14, 2), 20)])
    m.hide(NS, *NM, NB)
    s, b, r = m.on(NS), m.on(NB), m.on('')
    own = m.pelt(NS, .25)
    # a ship's worth of arms
    s.child('shell', (0, -6, 9)).mid(30, 40, 36, own).mid(35, 30, 30, own).mid(24, 47, 28, own)
    for i in range(5):
        a = np.radians(-70 + 35 * i)
        for x in SIDES:
            limb(s, 'keel', [(x * 4, -30 + 3 * abs(i - 2), -8 + 9 * i), (x * 19, -22 + 2 * abs(i - 2), -8 + 9 * i), (x * 22, -2, -8 + 9 * i), (x * 14, 16, -6 + 8 * i)], [4, 3.6, 2.6], bones(.08))
    s.child('hole', (0, -3, -10)).mid(26, 30, 2, maw)
    m.mass(r, (0, -4, -20), 22, 24, 14)
    m.chest(r, Zone_((-10, -15, -28), (10, 9, -14)), 6, .05, .95, 6, 2.2, sway=5)
    m.neck(r, [(0, -14, -20), (0, -22, -25), (0, -25, -30)], 9, 7)
    k = m.skull(r, (0, -22, -27), 15, 15, 12, 0, turn=(8, 0, 0), eyes=5, teeth_h=4)
    m.jaw(r, (0, -21, -29), 12, 15, m.dark, 42, teeth_h=4, tongue=6)
    m.horns(k, (5, -13, -3), 13, 20, 6, 5)
    n = 0
    for x in SIDES:
        for i, (y, o, f, w) in enumerate(((-13, 26, 24, 8), (-5, 30, 14, 6), (3, 25, 26, 6), (9, 17, 30, 5))):
            m.arm(r, (x * 11, y, -22), (x * (11 + o * .8), y + 3, -26 - f * .3), (x * (8 + o * .6), y + 14, -28 - f), w, 4, w * 1.5, None, -40, n)
            n += 1
        for i, (y, z) in enumerate(((-16, 3), (-4, 12), (6, 2), (-20, 18))):
            s.child('hole', (x * 17.4, y, z)).mid(1, 9, 9, maw)
            m.arm(s, (x * 16, y, z), (x * 29, y - 5, z - 6), (x * 32, y + 8, z - 18), 5, 4, 8, None, -30, n)
            n += 1
        m.eyes(s, ((x * 17.8, 4, 20), (x, 0, 0), 9), ((x * 17.8, -8, 26), (x, 0, 0), 6))
    for i in range(12):
        a = i * PI / 6
        tentacle(b, (np.sin(a) * 9, 2 + np.cos(a) * 9, 26), (np.sin(a) * .5, np.cos(a) * .5, 1), 6, 7, 5, 1.2, (3, 3), 10, i, m.dark if i % 2 else None)
    m.spine(s, [(0, -29, -6), (0, -30, 8), (0, -27, 24)], 8, 13, 4, 12, sides=6)
    return m


# ================================================================ guardian: it does not blink any more
GS = tuple(f'head/spike{i}' for i in range(12))


def quills(m, length, w, every=1):
    """Longer spikes that move in and out with the guardian's own."""
    for i, s in enumerate(GS[::every]):
        b, z = m.on(s), m.zone(s)
        c = V(*z.c) - V(0, 16, 0)
        d = unit(c)
        limb(b, 'quill', [V(0, 16, 0) + d * 6, V(0, 16, 0) + d * (9 + length * .55), V(0, 16, 0) + d * (9 + length)], [w, w * .6], bones(.15))


@taken('guardian', 1)
def guardian1():
    m = Sculpt('guardian', 1, [((8, 14, -3), 7), ((-8, 18, 3), 7), ((0, 8, 0), 7), ((4, 12, -8), 5)])
    h = m.on('head')
    for i in range(5):
        a = np.radians(-80 + 40 * i)
        m.eyes(h, ((np.sin(a) * 5.4, 15 - np.cos(a) * 5, -8), (np.sin(a) * .2, -np.cos(a) * .2, -1), 3 if i % 2 == 0 else 2))
    fang_row(h, (0, 20, -8.2), (0, 0, 0), 10, 3, 2)
    quills(m, 4, 2, 2)
    m.sacs(h, [((8, 18, 2), 2.2), ((8.2, 15, 4), 1.8)])
    m.tail(m.on('head/tail0/tail1/tail2'), [(6, 16, 24), (7, 16, 29), (7, 12, 33)], 2, 1.4, 'sting')
    return m


@taken('guardian', 2)
def guardian2():
    m = Sculpt('guardian', 2, [((8, 14, -3), 10), ((-8, 18, 3), 10), ((0, 8, 0), 10), ((4, 12, -8), 7)])
    h = m.on('head')
    # eyelids of teeth
    for i in range(12):
        a = 2 * PI * i / 12
        spike(h, (np.sin(a) * 5, 16 - np.cos(a) * 5, -8), (-np.sin(a) * .3, np.cos(a) * .3, -1), 5 if i % 2 else 3.6, 1.6)
    for x in SIDES:
        m.eyes(h, ((x * 6, 11, -8), (x * .2, -.1, -1), 3), ((x * 8, 14, -4), (x, 0, -.2), 4), ((x * 8, 19, 1), (x, 0, 0), 3))
        ray_fin(h, (x * 7, 17, 4), [(x * 18, 11, 9), (x * 20, 18, 13), (x * 15, 24, 14)], 1.9, m.mat('head'))
    m.gape(h, (0, 21, -7.6), 12, 4, n=6, fang=3, lip=2)
    quills(m, 9, 2.6)
    m.tail(m.on('head/tail0/tail1/tail2'), [(6, 16, 22), (7, 16, 30), (6, 10, 36)], 3, 2, 'sting')
    return m


@taken('guardian', 3)
def guardian3():
    m = Sculpt('guardian', 3, [((0, 16, 0), 13)])
    m.hide('head/eye')
    m.pose('head', (0, -2, 0), (0, 0, 0), 1.25)
    h = m.on('head')
    own = m.pelt('head', .4)
    # the shell opens like a flower around the beam
    for i in range(6):
        a = 60 * i + 30
        p = h.child('ring', (0, 16, -7), (0, 0, a)).child('petal', (0, -5, 0), (-24, 0, 0)).anim('attack', 'x', 20).anim('sway', 'x', 4, .11, i).anim('aggro', 'x', -14)
        p.box(-3.5, -2, -8, 7, 2, 9, own).box(-3, -.2, -7.4, 6, 1, 8, maw)
        for x in SIDES:
            spike(p, (x * 2.6, -.4, -7.4), (x * -.1, .6, -1), 5, 1.6)
    h.child('back', (0, 16, -7)).mid(11, 11, 2, maw)
    eye(h, (0, 16, -8), (0, 0, -1), 8)
    for i in range(6):
        a = i * PI / 3
        m.eyes(h, ((np.sin(a) * 8, 16 - np.cos(a) * 8, -1), (np.sin(a), -np.cos(a), -.2), 3))
    quills(m, 14, 3.2)
    m.tail(m.on('head/tail0/tail1/tail2'), [(6, 16, 20), (7, 16, 30), (5, 8, 37)], 4, 2.4, 'maw')
    for i in range(4):
        a = i * PI / 2 + .6
        tentacle(h, (np.sin(a) * 5, 23, np.cos(a) * 5), (np.sin(a) * .3, 1, np.cos(a) * .3 + .3), 5, 3.4, 2.2, .8, (4, 4), 12, i, m.dark, 'bone')
    return m


@taken('guardian', 4)
def guardian4():
    v = VIOLET
    m = Sculpt('guardian', 4, [((0, 16, 0), 18)])
    m.hide('head/eye', 'head', *GS, 'head/tail0', 'head/tail0/tail1', 'head/tail0/tail1/tail2')
    h = m.on('head')
    own = m.pelt('head', .42)
    # a sea urchin the size of a house, with one thought
    q = ball(h, (0, 0, 2), 17, own, 40, 26, 4, skip=(0, 0, -1))
    quills(m, 30, 5)
    for i in range(9):
        a = 40 * i
        p = h.child('ring', (0, 0, -13), (0, 0, a)).child('petal', (0, -10, 0), (-28, 0, 0)).anim('attack', 'x', 24).anim('sway', 'x', 3, .1, i).anim('aggro', 'x', -12)
        p.box(-4, -3, -14, 8, 3, 15, own if i % 2 else m.hard).box(-3, -.2, -13, 6, 1, 13, maw)
        spike(p, (0, -1, -13), (0, .5, -1), 13, 3.6)
        for x in SIDES:
            spike(p, (x * 3.4, -.4, -9), (x * -.1, 1, -.6), 7, 2)
    h.child('back', (0, 0, -13)).mid(21, 21, 3, maw)
    eye(h, (0, 0, -15), (0, 0, -1), 17)
    for i in range(7):
        a = i * 2 * PI / 7 + .4
        eye(h, (np.sin(a) * 16.6, -np.cos(a) * 16.6, -4), (np.sin(a), -np.cos(a), -.4), 6)
    P = [(0, 1, 18), (4, 2, 32), (-3, 0, 45), (2, -6, 58)]
    m.tail(h, P, 12, 6, 'maw', n=7)
    for i in range(8):
        a = i * PI / 4 + .3
        tentacle(h, (np.sin(a) * 9, 13, 2 + np.cos(a) * 9), (np.sin(a) * .4, 1, np.cos(a) * .4), 6, 6, 4, 1.1, (3, 3), 10, i, m.dark if i % 2 else None, 'bone')
    return m


# ---------------------------------------------------------------- elder guardian: it wears the temple
PRISM = Mat('#143a38 #245f58 #3f8f82 #6cb8a4 #a4dcc6 #dff8ea', base=.5, noise=.3)
GOLDEN = Mat('#5a3a05 #9a6a0c #d8a420 #ffd552 #fff2a8', base=.55, noise=.15)


def brick(f):
    """Prismarine courses."""
    f.fill(PRISM)
    P = f.P
    f.fill(INK_, (np.abs((P[..., 1] / 4) % 1 - .5) > .44) | (np.abs((P[..., 0] / 7 + P[..., 2] / 7 + np.floor(P[..., 1] / 4) * .5) % 1 - .5) > .46))
    f.fill(GOLDEN, f.noise(P, 3, 61) > .62)


@taken('elder_guardian', 1)
def elder1():
    m = Sculpt('elder_guardian', 1, [((8, 14, -3), 7), ((-8, 18, 3), 7), ((0, 8, 0), 7), ((4, 12, -8), 5)])
    h = m.on('head')
    # a crown of its own bone
    for i in range(7):
        a = i * 2 * PI / 7
        limb(h, 'crown', [(np.sin(a) * 6, 8.6, np.cos(a) * 6), (np.sin(a) * 7.4, 4, np.cos(a) * 7.4), (np.sin(a) * 6.4, -1 - 2 * (i % 2), np.cos(a) * 6.4)], [2, 1.3], bones(.15))
    m.eyes(h, ((5, 12, -8), (.2, -.1, -1), 3), ((-5, 12, -8), (-.2, -.1, -1), 3), ((0, 10, -8), (0, -.2, -1), 2))
    fang_row(h, (0, 20.4, -8.2), (0, 0, 0), 11, 3, 2)
    for x in SIDES:
        h.child('scale', (x * 8, 19, 0), (0, 0, x * 8)).mid(2, 7, 9, brick)
    return m


@taken('elder_guardian', 2)
def elder2():
    m = Sculpt('elder_guardian', 2, [((8, 14, -3), 10), ((-8, 18, 3), 10), ((0, 8, 0), 10), ((4, 12, -8), 7)])
    m.hide('head/eye')
    h = m.on('head')
    # three eyes share one sight
    eye(h, (0, 13, -8), (0, -.05, -1), 6)
    for x in SIDES:
        eye(h, (x * 5, 18.6, -8), (x * .15, .05, -1), 5)
        for i in range(3):
            limb(h, 'crown', [(x * (2 + 2.6 * i), 8.6, -5 + 4 * i), (x * (4 + 3 * i), 2, -5 + 4 * i), (x * (3 + 2.6 * i), -6 + 2 * i, -7 + 4 * i)], [2.8, 1.8], bones(.12))
        for z in (-3, 4):
            h.child('scale', (x * 8.6, 17, z), (0, 0, x * 10)).mid(3, 10, 6, brick)
        ray_fin(h, (x * 8, 17, 5), [(x * 20, 9, 11), (x * 23, 17, 15), (x * 17, 25, 16)], 2.2, m.mat('head'))
    spike(h, (0, 8.6, -6), (0, -1, -.1), 11, 3)
    quills(m, 7, 2.6, 2)
    m.tail(m.on('head/tail0/tail1/tail2'), [(6, 16, 22), (7, 16, 30), (6, 10, 36)], 3.4, 2.2, 'eye')
    return m


@taken('elder_guardian', 3)
def elder3():
    m = Sculpt('elder_guardian', 3, [((0, 16, 0), 13)])
    m.hide('head/eye')
    m.pose('head', (0, -2, 0), (0, 0, 0), 1.2)
    h = m.on('head')
    eye(h, (0, 15, -8), (0, 0, -1), 10)
    ring = h.child('ring', (0, 15, -9)).spin('z', .02)
    for i in range(10):
        a = 2 * PI * i / 10
        f = 2 * PI * (i + 1) / 10
        limb(ring, 'ring', [(np.sin(a) * 12, -np.cos(a) * 12, 0), (np.sin(f) * 12, -np.cos(f) * 12, 0)], [3], brick)
        if i % 2 == 0:
            eye(ring, (np.sin(a) * 12, -np.cos(a) * 12, -1.6), (0, 0, -1), 3)
        else:
            spike(ring, (np.sin(a) * 13, -np.cos(a) * 13, 0), (np.sin(a), -np.cos(a), -.3), 7, 2)
    # pillars it would not give back
    for x in SIDES:
        for z in (-3, 6):
            q = h.child('pillar', (x * 9.4, 15, z), (0, 0, x * 8))
            q.mid(4, 16, 4, brick).mid(6, 3, 6, brick, 0, (0, -8, 0)).mid(6, 3, 6, brick, 0, (0, 8, 0))
        limb(h, 'crown', [(x * 5, 8.4, -2), (x * 11, 1, -1), (x * 11, -9, -3), (x * 6, -15, -6)], [4, 3.4, 2], bones(.1))
        limb(h, 'crown', [(x * 5, 8.4, 5), (x * 9, 1, 8), (x * 8, -8, 9)], [3.4, 2.2], bones(.1))
    limb(h, 'crown', [(0, 8.4, 0), (0, -4, 0), (0, -15, -4)], [3.4, 2.2], bones(.1))
    m.gape(h, (0, 22.4, -7.4), 12, 4, n=6, fang=4, lip=2)
    quills(m, 9, 3, 3)
    m.tail(m.on('head/tail0/tail1/tail2'), [(6, 16, 20), (7, 16, 30), (5, 8, 37)], 4.4, 2.8, 'eye')
    return m


@taken('elder_guardian', 4)
def elder4():
    v = VIOLET
    m = Sculpt('elder_guardian', 4, [((0, 16, 0), 18)])
    m.hide('head/eye', 'head', *GS, 'head/tail0', 'head/tail0/tail1', 'head/tail0/tail1/tail2')
    h = m.on('head')
    own = m.pelt('head', .4)
    m.mass(h, (0, 0, 4), 30, 30, 28, own)
    # the monument stands on its back
    base = h.child('temple', (0, -15, 5))
    base.mid(36, 4, 34, brick)
    for k, (y, w) in enumerate(((-19, 28), (-34, 18))):
        for x in SIDES:
            for z in SIDES:
                q = base.child('pillar', (x * w * .42, y + 8, z * w * .42))
                q.mid(5, 14, 5, brick).mid(7, 2, 7, brick, 0, (0, -7, 0)).mid(7, 2, 7, brick, 0, (0, 7, 0))
        base.child('floor', (0, y - .4, 0)).mid(w + 4, 3, w + 4, brick)
        base.child('light', (0, y + 8, 0)).anim('pulse', 'x', .06, .13, k).mid(int(w * .4), 12, int(w * .4), sac(v, NECRO, 5)).mid(int(w * .2), 13, int(w * .2), core(v))
        for i in range(4):
            a = i * PI / 2
            eye(base, (np.sin(a) * w * .22, y + 8, np.cos(a) * w * .22), (np.sin(a), 0, np.cos(a)), 6 - k * 2)
    for i in range(8):
        a = i * PI / 4 + PI / 8
        limb(base, 'crown', [(np.sin(a) * 9, -35, np.cos(a) * 9), (np.sin(a) * 13, -44, np.cos(a) * 13), (np.sin(a) * 9, -55 - 5 * (i % 2), np.cos(a) * 9)], [4, 2.6], bones(.08))
    limb(base, 'cord', [(0, -46, 0), (1, -40, 0), (0, -33, 0)], [4, 5], m.raw, joint=m.dark)
    c = base.child('star', (0, -46, 0)).spin('y', .035).anim('sway', 'py', 2, .06)
    c.mid(8, 8, 8, sac(v, NECRO, 5)).mid(14, 4, 4, core(v)).mid(4, 14, 4, core(v)).mid(4, 4, 14, core(v))
    eye(h, (0, -1, -10), (0, 0, -1), 19)
    ring = h.child('ring', (0, -1, -12)).spin('z', .012)
    for i in range(14):
        a, f = 2 * PI * i / 14, 2 * PI * (i + 1) / 14
        limb(ring, 'ring', [(np.sin(a) * 22, -np.cos(a) * 22, 0), (np.sin(f) * 22, -np.cos(f) * 22, 0)], [5], brick)
        if i % 2 == 0:
            eye(ring, (np.sin(a) * 22, -np.cos(a) * 22, -2.6), (0, 0, -1), 6)
        else:
            spike(ring, (np.sin(a) * 24, -np.cos(a) * 24, 0), (np.sin(a), -np.cos(a), -.35), 13, 3.6)
    for x in SIDES:
        ray_fin(h, (x * 14, 4, 9), [(x * 39, -16, 20), (x * 50, -3, 28), (x * 46, 14, 32), (x * 30, 24, 30)], 4.6, m.mat('head'), .18)
        m.scythe(h, (x * 13, 9, -4), 17, 2, 20, 22, 5)
    m.gape(h, (0, 13, -10), 24, 6, n=9, fang=7, lip=4)
    m.tail(h, [(0, 1, 18), (4, 2, 32), (-3, 0, 45), (2, -6, 58)], 13, 7, 'eye', n=7)
    for i in range(6):
        a = i * PI / 3 + .3
        tentacle(h, (np.sin(a) * 10, 14, 4 + np.cos(a) * 9), (np.sin(a) * .3, 1, np.cos(a) * .3), 6, 6, 4, 1.1, (3, 3), 10, i, m.dark if i % 2 else None, 'bone')
    return m
