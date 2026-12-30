"""Piglins, illagers, the witch and the wandering trader."""
from anatomy import *  # noqa: F401,F403
from taken import taken
from taken.undead import CLOTH, LEGS, ware
from taken.flyers import COAL, coal  # noqa: F401

AU = Mat('#5e3806 #a06a10 #dca222 #ffd34a #fff0a0 #fffbe0', base=.55, noise=.16)
CRIM = Mat('#2e0508 #5c0a10 #94141c #c62a2c #ee5a4a', base=.5, noise=.22)
HOOD = Mat('#12304c #1d4a72 #2c6a9c #4a90c4 #86bfe4', base=.5, noise=.18)
FELT = Mat('#140c1a #22142c #34203f #4a3058 #674a78', base=.5, noise=.18)
IRON_ = Mat('#2c2a30 #4c4a52 #74727c #a09ea8 #ccccd4 #f2f2f6', base=.55, noise=.16)
TOTEM = Mat('#6a4a0a #a87c18 #dcb438 #f6e07a #fffbd0', base=.6, noise=.12)
I_EYES = [(9, 14), (10, 14), (13, 14), (14, 14)]
FOLDED = ('arms', 'left_arm', 'right_arm')


def gold(wound=.1):
    def paint(f):
        f.fill(AU, bias=np.where(f.edge == 0, .14, 0))
        n = f.noise(f.P, 4, 61)
        f.fill(FLESH, n > 1 - 2 * wound)
        f.fill(VEIN, np.abs(f.noise(f.P, 5, 62)) < .04)
    return paint


def metal(wound=.1):
    def paint(f):
        f.fill(IRON_, bias=np.where(f.edge == 0, .16, 0))
        f.fill(FLESH, f.noise(f.P, 4, 63) > 1 - 2 * wound)
    return paint


def nugget(b, at, r, i=0, wound=.06):
    q = b.child('nugget', at, (17 * i % 60, 41 * i % 90, 23 * i % 50))
    a = max(1, int(round(r * 2)))
    q.mid(a, max(1, a - 1), a, gold(wound))
    return q


def tusks(m, h, at, out, l, w, n=1, up=1.0, skin=None):
    """Tusks that curl out of the lower jaw."""
    for x in SIDES:
        for i in range(n):
            p = V(at[0] + i * w * .9, at[1], at[2] + i * w * 1.3)
            P = [p, p + V(out * .7, l * .12, -l * .34), p + V(out, -l * .3 * up, -l * .5), p + V(out * .6, -l * .8 * up, -l * .36)]
            limb(h, 'tusk', [q * V(x, 1, 1) for q in P], [w, w * .8, w * .45], skin or bones(.1), hinge=[('attack', 'y', x * 10)])


def axe(m, b, at, to, l, w, edge=None, double=False, eye_=0, haft=None, turn=0):
    """`w` is how far the blade reaches. The blade points along the x axis of the part."""
    d = unit(V(*to))
    side = V(0, 0, 1) if abs(d[2]) < .7 else V(-1, 0, 0)  # held out in front, the edge looks down
    q = b.child('axe', at, frame_y(d, np.cross(d, side)))
    if turn:
        q = q.child('axe', (0, 0, 0), (0, turn, 0))
    k = max(1.0, w * .2)
    limb(q, 'haft', [(0, -l * .1, 0), (0, l * .55, 0), (0, l, 0)], [k, k * .9], haft or bones(.2))
    e = edge or metal(.12)
    t = max(1, int(round(w * .22)))
    for s in (SIDES if double else (1,)):
        a, h0 = int(round(w * .5)), int(round(w * .62))
        q.box(0 if s > 0 else -a, l * .82 - h0 / 2, -t / 2, a, h0, t, e)
        c, h1 = int(round(w * .32)), int(round(w * 1.05))
        q.box(a - .2 if s > 0 else -a - c + .2, l * .82 - h1 / 2, -t / 2, c, h1, t, e, -.05)
        f, h2 = max(1, int(round(w * .22))), int(round(w * 1.45))
        q.box(a + c - .4 if s > 0 else -a - c - f + .4, l * .82 - h2 / 2, -max(1, t // 2) / 2, f, h2, max(1, t // 2), bone(.4, 1, .3) if e is not edge else e)
    q.child('knot', (0, l * .82, 0)).mid(int(k + 2), int(w * .5), int(k + 2), m.raw)
    if eye_:
        eye(q, (0, l * .82, -k / 2 - 1), (0, 0, -1), eye_)
        eye(q, (0, l * .82, k / 2 + 1), (0, 0, 1), eye_)
    return q


def visage(b, at, to, s, skin, mood='smile', phase=0, eyes=0):
    """Somebody's face."""
    q = b.child('visage', at, look(to)).anim('sway', 'z', 5, .05, phase)
    a, h = int(round(s * .8)), int(round(s))
    q.box(-a / 2, -h / 2, -1, a, h, 2, skin)
    q.box(-s * .11, -s * .06, -1 - s * .2, max(1, int(round(s * .22))), max(1, int(round(s * .36))), max(1, int(round(s * .22))), skin)
    for x in SIDES:
        q.child('brow', (x * s * .2, -s * .2, -1.2), (0, 0, x * (14 if mood == 'cry' else -16))).mid(max(1, int(s * .3)), max(1, int(s * .08)), 1, NECRO_)
        if eyes:
            eye(q, (x * s * .2, -s * .08, -1), (0, 0, -1), eyes, lid=False)
        else:
            q.child('lid', (x * s * .2, -s * .08, -1)).mid(max(1, int(s * .2)), max(1, int(s * .12)), 1, maw)
    o = q.child('mouth', (0, s * .36, -1))
    if mood == 'scream':
        o.anim('pulse', 'x', .1, .1, phase).mid(max(2, int(s * .34)), max(2, int(s * .3)), 1, maw)
    else:
        n = -1 if mood == 'smile' else 1
        for x in SIDES:
            o.child('mouth', (x * s * .12, 0, 0), (0, 0, x * n * 20)).mid(max(1, int(s * .28)), max(1, int(s * .1)), 1, maw)
    return q


def NECRO_(f):
    f.fill(NECRO)


# ================================================================ piglin: what it wanted most grows out of it
@taken('piglin', 1)
def piglin1():
    m = Sculpt('piglin', 1, [((2, -5, -5), 3), ((2, 4, -2), 4), ((-6, 3, 0), 4), ((2, 16, 0), 4)])
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    tusks(m, h, (2.6, -1, -5), 2.4, 6, 1.6)
    for i, (x, y, z, r) in enumerate(((2, 3, -2.4, 1.2), (3.4, 5, -2, 1), (-1, 6, -2.4, 1), (-2.6, 9, -2.2, .8))):
        nugget(b, (x, y, z), r, i)
    m.eyes(h, ((3, -6, -5), (.2, -.2, -1), 2), ((-5, -5, -1), (-1, 0, -.2), 3))
    z = m.zone('left_arm')
    for i in range(3):
        nugget(l, z(.9, .1 + .26 * i, -.3), 1.3 - .2 * i, i + 3)
        claw(l, z((i - 1) * .6, .97, -.6), ((i - 1) * .2, 1, -.4), 4, 1.3)
    m.sacs(h, [((4.6, -2, 0), 1.2)])
    return m


@taken('piglin', 2)
def piglin2():
    m = Sculpt('piglin', 2, [((2, -5, -5), 5), ((2, 4, -2), 6), ((-6, 3, 0), 6), ((2, 16, 0), 5)])
    m.pose('left_arm', (1, 0, 0), (0, 0, -6), (1.4, 1.15, 1.4)).pose('head', (0, 0, -1), (6, 0, 0))
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    m.jaw(h, (0, -1.6, -1), 8, 6, m.pelt('head', .3), 26, teeth_h=2)
    tusks(m, h, (3, 0, -5), 3.6, 9, 2, 2)
    m.eyes(h, ((0, -6.6, -5), (0, -.2, -1), 3), ((-5, -5, -1), (-1, 0, -.2), 3), ((5, -6, 1), (1, -.1, 0), 2))
    for i in range(7):
        a = i * 2.4
        nugget(b, (np.sin(a) * 3.6, 1 + 1.4 * i, -2.4 if i % 2 else 2.4), 1.6 - .1 * i, i)
    # an arm of gold
    z = m.zone('left_arm')
    l.child('glove', z(0, .66, 0)).mid(7, 8, 7, gold()).mid(8, 3, 8, gold(.02), 0, (0, -3, 0))
    for i in range(4):
        claw(l, z((i - 1.5) * .5, 1, -.5), ((i - 1.5) * .2, 1, -.4), 6, 1.7)
        spike(l, z(1, .2 + .2 * i, 0), (1, -.5, 0), 4, 1.6)
    ring(l, z(0, .3, 0), 3.8, 10, 1.4, gold(.02), (90, 0, 0))
    m.chest(b, m.zone('body'), 4, .15, .85, 3.4, 1.1)
    m.feet(*LEGS, length=4)
    m.greaves('left_leg', spikes=4)
    return m


def boar(m, h, at, s, own, horns_=True, tongue=5, eyes=3, tusk_n=2, crown=False):
    """A boar's head, `s` wide."""
    q = h.child('boar', at)
    q.box(-s * .5, -s * .85, -s * .6, s, s * .85, s * .95, own)
    q.box(-s * .32, -s * .46, -s * .98, s * .64, s * .46, s * .42, own)
    q.box(-s * .36, -s * .5, -s * 1.06, s * .72, s * .4, s * .12 + 1, m.raw)
    for x in SIDES:
        q.child('nostril', (x * s * .15, -s * .3, -s * 1.08)).mid(max(1, int(s * .12)), max(1, int(s * .14)), 1, maw)
        e = q.child('ear', (x * s * .48, -s * .74, 0), (0, 0, x * -24)).anim('sway', 'z', x * 8, .08)
        e.box(0 if x > 0 else -s * .42, -s * .08, -s * .2, s * .42, s * .14 + 1, s * .4, own)
        ring(e, (x * s * .44, s * .16, 0), s * .1, 6, max(1, s * .06), gold(0))
        m.eyes(q, ((x * s * .3, -s * .58, -s * .6), (x * .15, -.05, -1), eyes), ((x * s * .5, -s * .66, -s * .2), (x, -.1, -.3), max(2, eyes - 1)))
    m.jaw(q, (0, .3, -s * .1), s * .7, s * .92, own, 24, thick=max(1, int(s * .16)), teeth_h=max(2, int(s * .22)), tongue=tongue)
    tusks(m, q, (s * .3, s * .1, -s * .7), s * .3, s * .95, s * .18, tusk_n, 1, bones(.08))
    if crown:
        ring(q, (0, -s * .92, -s * .1), s * .46, 12, max(1.5, s * .13), gold(.02), (90, 0, 0), each=lambda r, i, p, o: spike(r, p, (o[0] * .15, o[1] * .15, 1), s * .36, s * .12) if i % 2 == 0 else eye(r, p + o * s * .08, tuple(o), max(2, int(s * .16)), lid=False))
    return q


@taken('piglin', 3)
def piglin3():
    m = Sculpt('piglin', 3, [((0, 4, 0), 8)])
    m.hide('head', 'body', 'left_arm')
    m.pose('head', (0, -7, -7)).pose('right_arm', (-3, -4, -2), (10, 0, 8), (1.5, 1.45, 1.5))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .28)
    m.mass(b, (0, 2, 0), 16, 12, 12, own)
    m.mass(b, (0, 9, 1), 13, 9, 11, m.raw, phase=1)
    m.neck(b, [(0, 0, -3), (0, -5, -7)], 8, 7, m.raw, 2)
    boar(m, h, (0, 2, -1), 10, own, crown=True)
    # it swallowed the hoard to keep it safe
    m.gape(b, (0, 6, -6.4), 9, 6, n=6, fang=3.4, core_mat=AU, lip=2)
    for i in range(9):
        a = i * 2.4
        nugget(b, (np.sin(a) * 3.4, 6 + np.cos(a) * 1.6, -7), 1.4 - .06 * i, i)
    for i in range(10):
        a = i * 2.4
        r = 6 * np.sqrt(i / 10)
        nugget(b, (np.sin(a) * r * 1.2, -4 + r * .3, 2 + np.cos(a) * r), 2.4 - .1 * i, i + 4)
    e = limb(b, 'arm', [(7, 0, 0), (14, 4, -2), (13, 14, -7)], [5, 6], lambda i, n: (own, gold())[i], joint=gold(), hinge=[('attack', 'x', -50), ('sway', 'x', 4, .1)])
    q = e[0].child('fist', (6, 16, -8)).mid(8, 7, 8, gold(.05))
    for i in range(4):
        claw(q, (-3 + 2 * i, 3, -2), ((i - 1.5) * .15, 1, -.5), 7, 1.9)
    for i in range(3):
        spike(e[0], (7 + i * .4, 5 + 3.6 * i, -2 - 2 * i), (1, -.4, .2), 6, 2)
    for l in LEGS:
        m.stride(l, 1, 2, 0, 5, 'bow', 1.4, claw_len=4, skins=(own, m.dark, gold()), spikes=4)
    return m


@taken('piglin', 4)
def piglin4():
    v = VIOLET
    m = Sculpt('piglin', 4, [((0, 4, 0), 12)])
    m.hide('head', 'body', *('left_arm', 'right_arm'))
    m.pose('head', (0, -30, -14))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .3)
    # the vault
    m.mass(b, (0, -4, 1), 34, 30, 28, own)
    m.mass(b, (0, -21, 2), 30, 16, 22, own, phase=1)
    m.neck(b, [(0, -22, -6), (0, -28, -13)], 15, 13, m.raw, 2)
    boar(m, h, (0, 6, -2), 19, own, eyes=5, tusk_n=3, tongue=6, crown=True)
    b.child('vault', (0, -3, -13)).mid(24, 22, 3, maw)
    b.child('glow', (0, -2, -13.4)).anim('pulse', 'x', .04, .1).mid(18, 14, 3, sac(AU, NECRO, 5)).mid(9, 8, 5, core(v))
    for i in range(26):
        a = i * 2.4
        r = 10 * np.sqrt(i / 26)
        nugget(b, (np.sin(a) * r, 2 + np.cos(a) * r * .6, -14.6 + .3 * (i % 3)), 2.6 - .05 * i, i)
    for x in SIDES:
        for i in range(5):
            y = -14 + 5.4 * i
            limb(b, 'bar', [(x * 14, y, -11), (x * 13, y + 1, -18), (x * 4, y + 2, -21)], [3, 2.2], gold(.06) if i % 2 else bones(.08), hinge=[('sway', 'y', x * 4, .09, i), ('attack', 'y', x * -18), ('aggro', 'y', x * -8)])
        for k, (P, w) in enumerate(((((x * 16, -21, 0), (x * 32, -14, -4), (x * 29, 7, -18)), 11), (((x * 13, -12, -9), (x * 24, -3, -16), (x * 13, 2, -30)), 6))):
            e = limb(b, 'arm', P, [w, w * 1.1], lambda i, n: (own, gold())[i], joint=gold(.04), hinge=[('attack', 'x', -46), ('sway', 'x', 3, .08, x + k), ('walk', 'x', 10, .6662, x * PI / 2)])
            q = e[0].child('fist', V(*P[2]) - V(*P[0])).mid(int(w * 1.4), int(w * 1.2), int(w * 1.4), gold(.04))
            for i in range(4):
                claw(q, ((i - 1.5) * w * .34, w * .4, -w * .3), ((i - 1.5) * .15, 1, -.6), w * 1.2, w * .3)
            for i in range(2):
                ring(e[0], (V(*P[1]) - V(*P[0])) * (.4 + .4 * i), w * .74, 10, w * .2, gold(.0), tuple(aim_ring(V(*P[1]) - V(*P[0]))))
        for i in range(3):
            limb(b, 'spire', [(x * (15 - 3 * i), -26, 2 + 3 * i), (x * (23 - 5 * i), -37 - 4 * i, 5 + 3 * i), (x * (22 - 5 * i), -47 - 7 * i, 2 + 3 * i)], [5, 3], gold(.08) if i % 2 == 0 else bones(.08))
        m.eyes(b, ((x * 17, -8, -4), (x, 0, -.3), 6), ((x * 17, 1, 3), (x, 0, 0), 5))
    for i in range(16):
        a = i * 2.4
        r = 13 * np.sqrt(i / 16)
        nugget(b, (np.sin(a) * r * 1.1, -28 + r * .4, 6 + np.cos(a) * r * .8), 5 - .16 * i, i + 9)
    for l in LEGS:
        m.stride(l, 3, 9, 0, 12, 'bow', 2, claw_len=8, skins=(own, m.dark, gold()), spikes=8)
    return m


def aim_ring(d):
    """Rotation of a ring that is worn on a limb that runs along d."""
    d = unit(d)
    return frame(d, (0, -1, .01) if abs(d[1]) < .9 else (0, 0, 1))


# ================================================================ piglin brute: the axe swings the brute
@taken('piglin_brute', 1)
def brute1():
    m = Sculpt('piglin_brute', 1, [((2, -5, -5), 3), ((2, 4, -2), 4), ((-6, 3, 0), 4), ((2, 16, 0), 4)])
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    tusks(m, h, (2.6, -1, -5), 2.6, 7, 1.8)
    m.eyes(h, ((-2.6, -6, -5), (-.2, -.2, -1), 3))
    z = m.zone('left_arm')
    axe(m, l, z(0, .9, 0), (.1, .25, -1), 9, 6, gold(.12), False, 0)
    m.brawn('left_arm', grow=1.4, y1=.5)
    for x in SIDES:
        plate(b, (x * 5, 0, 0), (0, 0, x * 22), 5, 2, 6, .2)
        spike(b, (x * 6, -.8, 0), (x, -1, 0), 5, 1.6)
    m.spine(b, [(0, 0, 2), (0, 9, 2)], 4, 3, 1.3, up=(0, -.4, 1))
    return m


@taken('piglin_brute', 2)
def brute2():
    m = Sculpt('piglin_brute', 2, [((2, -5, -5), 5), ((2, 4, -2), 6), ((-6, 3, 0), 6), ((2, 16, 0), 5)])
    m.hide('left_arm')
    m.pose('body', (0, -1, 0), (10, 0, 0), (1.35, 1.1, 1.5)).pose('head', (0, -1, -3)).pose('right_arm', (-2, -1, 0), (0, 0, 6), (1.3, 1.2, 1.3))
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    m.jaw(h, (0, -1.6, -1), 8, 6, m.pelt('head', .3), 24, teeth_h=2)
    tusks(m, h, (3, 0, -5), 4, 11, 2.4)
    m.eyes(h, ((-2.6, -6, -5), (-.2, -.2, -1), 3), ((2.6, -6, -5), (.2, -.2, -1), 3), ((0, -7.6, -5), (0, -.4, -1), 2))
    e = limb(l, 'arm', [(6, 1, 0), (11, 5, 0), (10, 12, -4)], [5, 5], lambda i, n: (m.raw, m.hard)[i], joint=m.raw)
    axe(m, l, (10, 14, -5), (.05, .2, -1), 15, 11, gold(.1), False, 3)
    for x in SIDES:
        plate(b, (x * 7, -1, 0), (0, 0, x * 22), 7, 3, 8, .2)
        spike(b, (x * 8, -2.4, 0), (x, -1, 0), 7, 2.2)
    m.spine(b, [(0, -1, 3), (0, 5, 4), (0, 11, 3)], 6, 6, 2, 6, up=(0, -.4, 1))
    m.greaves(*LEGS, spikes=5, size=1.2)
    m.feet(*LEGS, length=5, w=1.6)
    return m


@taken('piglin_brute', 3)
def brute3():
    m = Sculpt('piglin_brute', 3, [((0, 4, 0), 8)])
    m.hide('head', 'body', 'left_arm', 'right_arm')
    m.pose('head', (0, -5, -11))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .25)
    m.mass(b, (0, -3, -1), 24, 15, 15, own)
    m.mass(b, (0, 7, 3), 13, 12, 11, m.raw, phase=1)
    boar(m, h, (0, 5, 0), 11, own, eyes=3, tusk_n=1, tongue=0)
    tusks(m, h, (4, 5, -7), 5, 16, 3.4)
    m.spine(b, [(0, -10, -4), (0, -11, 2), (0, -3, 8), (0, 8, 9)], 8, 9, 2.8, 9, up=(0, -.7, .8), sides=5)
    # it leans on two axes and walks on them
    for x in SIDES:
        P = [(x * 11, -5, -2), (x * 19, 1, -2), (x * 17, 11, -9)]
        e = limb(b, 'arm', P, [8, 7], lambda i, n: (own, m.hard)[i], joint=m.raw, hinge=[('attack', 'x', -54), ('walk', 'x', 16, .6662, x * PI / 2), ('sway', 'x', 3, .08, x)])
        axe(m, e[0], V(*P[2]) - V(*P[0]) + V(0, 1, 0), (x * .12, .12, -1), 22, 17, gold(.1), True, 4, bones(.12))
        plate(b, (x * 13, -10, -1), (0, 0, x * 24), 11, 4, 13, .25)
        for i in range(3):
            spike(b, (x * (12 + 2 * i), -11.6 + i, -5 + 4 * i), (x * .8, -1, 0), 10 - 2 * i, 3)
        nugget(b, (x * 6, -2, -8.4), 2, x)
    m.gape(b, (0, 0, -8.4), 11, 5, roll=90, n=6, fang=3.4, core_mat=m.lum, lip=2)
    for l in LEGS:
        m.stride(l, -1, 2, 4, 5, 'hock', 2, claw_len=5, skins=(own, m.dark, bones(.1)(0, 1)), spikes=5)
    return m


@taken('piglin_brute', 4)
def brute4():
    v = VIOLET
    m = Sculpt('piglin_brute', 4, [((0, 4, 0), 12)])
    m.hide('head', 'body', 'left_arm', 'right_arm')
    m.pose('head', (0, -34, -17))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .28)
    # a war beast and its rider that can not get off
    m.mass(b, (0, -4, 21), 25, 22, 36, own)
    m.mass(b, (0, -7, 38), 21, 20, 16, m.raw, phase=2)
    m.mass(b, (0, -14, 1), 27, 26, 21, m.raw, phase=1)
    m.mass(b, (0, -29, -3), 40, 21, 23, own)
    boar(m, h, (0, 8, -1), 18, own, eyes=5, tusk_n=1, tongue=0)
    tusks(m, h, (7, 8, -11), 9, 30, 6)
    m.gape(b, (0, -14, -9.6), 22, 9, roll=90, n=9, fang=7, core_mat=v, lip=4)
    for x in SIDES:
        P = [(x * 18, -32, -3), (x * 33, -24, -5), (x * 30, -6, -18)]
        e = limb(b, 'arm', P, [13, 11], lambda i, n: (own, m.hard)[i], joint=m.raw, hinge=[('attack', 'x', -54), ('sway', 'x', 3, .07, x)])
        axe(m, e[0], V(*P[2]) - V(*P[0]) + V(0, 1, 0), (x * .22, -.22, -1), 44, 32, gold(.1), True, 7, bones(.1))
        plate(b, (x * 21, -41, -2), (0, 0, x * 24), 18, 6, 21, .3, glow_mat=v)
        for i in range(4):
            spike(b, (x * (17 + 3.4 * i), -44 + 1.6 * i, -8 + 5 * i), (x * .8, -1, 0), 17 - 2 * i, 4.4)
        P = [(x * 13, -17, 3), (x * 26, -8, 5), (x * 24, 6, -7)]
        e = limb(b, 'arm', P, [7, 6], lambda i, n: (m.raw, m.hard)[i], joint=m.raw, hinge=[('attack', 'x', -40), ('sway', 'x', 4, .09, x + 2)])
        axe(m, e[0], V(*P[2]) - V(*P[0]), (x * .3, .12, -1), 22, 15, gold(.1), False, 4, bones(.1))
        for i, (z, f, w) in enumerate(((11, 6, 9), (40, 44, 9))):
            k = b.child('hip', (x * 11, 1, z)).anim('walk', 'x', 26, .6662, (x > 0) * PI + i * PI)
            Q = [(0, -4, 0), (x * 5, 8, -5 if i == 0 else 5), (x * 5, 16, 2 if i == 0 else -3), (x * 5, 22, -1)]
            limb(k, 'leg', Q, [w * 1.3, w, w * .7], lambda j, n: (own, m.dark, gold(.1))[j], joint=m.raw)
            spike(k, Q[1], (x * .5, -.6, -1 if i == 0 else 1), 10, 3)
            for s in (-1, 0, 1):
                claw(k, (x * 5 + s * 2.6, 21.6, -3), (s * .3, .1, -1), 6, 2.6)
    for i in range(3):
        limb(b, 'banner', [((i - 1) * 9, -10, 34), ((i - 1) * 13, -32, 40), ((i - 1) * 13, -52 - 5 * (i == 1), 38)], [3.6, 2.4], bones(.1))
        q = b.child('flag', ((i - 1) * 13, -50 - 5 * (i == 1), 38)).anim('sway', 'x', 6, .08, i)
        q.box(-5, 0, 1.4, 10, 20, 0, membrane(CRIM, .16))
        visage(q, (0, 7, 1), (0, 0, -1), 7, own, 'scream', i)
    m.spine(b, [(0, -40, 4), (0, -30, 10), (0, -15, 18), (0, -16, 32), (0, -14, 44)], 10, 13, 4, 12, up=(0, -.8, .6), sides=7)
    m.tail(b, [(0, -9, 44), (0, -14, 54), (0, -26, 58)], 5, 3, 'club')
    for l in LEGS:
        m.hide(l)
    return m


# ================================================================ zombified piglin: hurt one and you hurt all
def blade(m, b, at, to, l, w):
    return sword(m, b, at, to, l, w, 0, gold(.1))


def swine(m, b, at, turn, s, own, bare=False, phase=0, jaw=True):
    """One of the many heads."""
    q = b.child('swine', at, turn, s).anim('sway', 'y', 8, .06, phase).anim('sway', 'x', 5, .05, phase)
    if bare:
        q.box(-4, -8, -4, 8, 7, 8, bone(-.2, .9, .16)).box(-2.5, -4.6, -8, 5, 4, 5, bone(.1, 1, .16))
        for x in SIDES:
            q.child('nostril', (x * 1, -3, -8)).mid(1, 1, 1, maw)
    else:
        q.box(-5, -8, -4, 10, 8, 8, own).box(-2, -4, -5, 4, 4, 1, own).box(-2.6, -4.4, -5.4, 5, 3, 1, m.raw)
        e = q.child('ear', (4.6, -6, 0), (0, 0, -30)).box(0, 0, -2, 1, 5, 4, own)
    for x in SIDES:
        m.eyes(q, ((x * 2.4, -5.6, -4), (x * .1, 0, -1), 3 if not bare else 2))
    if jaw:
        m.jaw(q, (0, -.4, -1), 7, 6 if bare else 4, m.dark, 26, thick=1, teeth_h=2)
    tusks(m, q, (2.6, 0, -4), 2.4, 6, 1.6)
    return q


@taken('zombified_piglin', 1)
def zpiglin1():
    m = Sculpt('zombified_piglin', 1, [((2, -5, -5), 3), ((2, 4, -2), 4), ((-6, 2, -4), 4), ((2, 16, 0), 4)])
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    # another snout pushes out of the ribs
    q = swine(m, b, (2, 7, -.6), (0, -8, 10), .55, m.pelt('head', .4), False, 1)
    tusks(m, h, (2.6, -1, -5), 2.4, 6, 1.5)
    m.eyes(h, ((-3, -6, -5), (-.2, -.2, -1), 3))
    for i in range(3):
        claw(l, (5.6 + (i - 1) * 1.4, 4, -10), ((i - 1) * .15, .4, -1), 4, 1.2)
    for i, (x, y) in enumerate(((-3, 3), (-2, 6), (-3.4, 8))):
        tumour(b, (x, y, -2), 1.3, hide(CRIM, .1), .05, i)
    m.spine(b, [(0, 0, 2), (0, 9, 2)], 4, 3, 1.2, up=(0, -.4, 1))
    return m


@taken('zombified_piglin', 2)
def zpiglin2():
    m = Sculpt('zombified_piglin', 2, [((2, -5, -5), 5), ((2, 4, -2), 6), ((-6, 2, -4), 6), ((2, 16, 0), 5)])
    m.pose('head', (-3, 0, -1), (4, 8, -14))
    b, h, l = m.on('body'), m.on('head'), m.on('left_arm')
    own = m.pelt('head', .3)
    limb(b, 'neck', [(2, 2, 0), (4.4, -2, 0)], [5], m.raw)
    swine(m, b, (5, -2, 0), (4, -12, 16), .85, own, True, 0)
    m.jaw(h, (0, -1.6, -1), 8, 5, own, 26, thick=1, teeth_h=2)
    tusks(m, h, (3, 0, -5), 3, 8, 1.9)
    for x in SIDES:
        m.arm(b, (x * 3, 5, 0), (x * 9, 8, -3), (x * 7, 9, -10), 2.2, 0 if x > 0 else 3, 4, own, -36, x)
    blade(m, b, (7, 9, -10), (.2, -.2, -1), 15, 2.6)
    for i in range(7):
        a = i * 2.4
        tumour(b, (np.sin(a) * 3.6, 1.4 + 1.4 * i, 2 * np.cos(a)), 1.7, hide(CRIM, .1), .05, i)
    m.chest(b, m.zone('body'), 4, .3, .9, 3.2, 1.1)
    m.spine(b, [(0, 0, 2), (0, 5, 3), (0, 11, 2)], 5, 5, 1.6, 4, up=(0, -.4, 1))
    m.feet(*LEGS, length=4)
    return m


@taken('zombified_piglin', 3)
def zpiglin3():
    m = Sculpt('zombified_piglin', 3, [((0, 4, 0), 8)])
    m.hide('head', 'body', 'left_arm', 'right_arm')
    m.pose('head', (0, -7, -1))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .3)
    # three that touched, and did not let go
    m.mass(b, (0, 9, 1), 12, 9, 11)
    m.neck(b, [(0, 8, 1), (0, -2, 1), (0, -7, 0)], 9, 6, m.raw, 3)
    swine(m, h, (0, -6, 0), (4, 0, 0), 1.05, own, False, 0)
    for i, x in enumerate(SIDES):
        q = b.child('other', (x * 4, 4, 0), (0, x * -34, x * 34)).anim('sway', 'z', 4, .06, x)
        q.box(-4, -11, -2.5, 8, 12, 5, m.raw if x > 0 else own)
        for k in range(3):
            for s in SIDES:
                limb(q, 'rib', [(s * 3.6, -9 + 3 * k, -1), (s * 4.4, -8.4 + 3 * k, -4), (s * 1.4, -8 + 3 * k, -5.4)], [1.3, 1], bones(.14))
        swine(m, q, (0, -11, -.4), (6, 0, x * -18), .95, own, x > 0, i + 1)
        P = [(x * 4.6, -9, 0), (x * 10, -5, -3), (x * 9, -4, -11)]
        e = limb(q, 'arm', P, [3.4, 3], own, joint=m.raw, hinge=[('attack', 'x', -50), ('sway', 'x', 5, .1, x)])
        blade(m, e[0], V(*P[2]) - V(*P[0]), (x * .2, -.4, -1), 19, 3.4)
        m.arm(q, (-x * 4, -7, -1), (-x * 6, -3, -6), (-x * 2, -4, -12), 2.4, 3, 5, own, -30, x + 2)
        P = [(x * 5, -1, -1), (x * 12, 3, -4), (x * 9, 6, -12)]
    e = limb(b, 'arm', [(0, 3, -4), (0, 7, -9), (0, 3, -14)], [3, 2.6], m.raw, joint=m.raw, hinge=[('attack', 'x', -40)])
    blade(m, e[0], (0, 0, -10), (0, -.8, -1), 20, 3.4)
    for i in range(9):
        a = i * 2.4
        tumour(b, (np.sin(a) * 6, 5 + i, 1 + np.cos(a) * 5), 2.2, hide(CRIM, .1), .05, i)
    for x in SIDES:
        m.stilt(b, (x * 5, 11, 3), 7, 4, (x * 12, 24, 11), 3, x)
    m.sacs(b, [((3, 13, -4), 1.8), ((-3, 12, -4), 2)])
    for l in LEGS:
        m.stride(l, 0, 1.4, -1, 4, 'hock', 2, claw_len=5, skins=(own, m.dark, bones(.1)(0, 1)), spikes=4)
    return m


@taken('zombified_piglin', 4)
def zpiglin4():
    v = VIOLET
    m = Sculpt('zombified_piglin', 4, [((0, 4, 0), 12)])
    m.hide('head', 'body', 'left_arm', 'right_arm')
    m.pose('head', (0, -44, -4))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .3)
    # a tower of swine with one grudge
    for i, (y, w) in enumerate(((7, 28), (-7, 25), (-20, 21), (-32, 16))):
        m.mass(b, (0, y, 2), w, 16, w * .85, m.raw if i % 2 else own, phase=i)
    m.neck(b, [(0, -36, 2), (0, -46, 0)], 11, 10, m.raw, 2)
    swine(m, h, (0, -3, 0), (4, 0, 0), 2.1, own, False, 0)
    ring(h, (0, -22, 1), 9, 12, 2.4, gold(.04), (90, 0, 0), each=lambda r, i, p, o: spike(r, p, (o[0] * .2, o[1] * .2, 1), 9 if i % 2 else 6, 2.6))
    n = 0
    for k, (y, R, c, s) in enumerate(((-28, 11, 3, 1.35), (-12, 14, 5, 1.45), (4, 15, 5, 1.4))):
        for i in range(c):
            a = 2 * PI * (i + .5 * (k % 2)) / c + (PI / c if k == 0 else 0)
            x, z = np.sin(a), -np.cos(a)
            swine(m, b, (x * R, y, 2 + z * R * .85), (0, -np.degrees(np.arctan2(x, -z)), 12 * np.sin(i * 2 + k)), s, own, n % 2 == 1, n)
            n += 1
    for k, (y, R) in enumerate(((-33, 9), (-20, 12), (-5, 14))):
        for x in SIDES:
            for j, f in enumerate((-.9, .5)):
                P = [(x * R, y, 2 + 5 * f), (x * (R + 13), y - 6 + 6 * k, 2 + 13 * f), (x * (R + 15), y - 4 + 7 * k, -8 + 19 * f)]
                e = limb(b, 'arm', P, [6, 5], own if (k + j) % 2 else m.raw, joint=m.raw, hinge=[('attack', 'x', -50 if j == 0 else -20), ('sway', 'x', 5, .09, x + k + j)])
                if j == 0:
                    blade(m, e[0], V(*P[2]) - V(*P[0]), (x * .5, -.5 + .3 * k, -1), 38 - 3 * k, 6.4)
                else:
                    m.arm(e[0], V(*P[2]) - V(*P[0]), V(*P[2]) - V(*P[0]) + V(x * 3, 3, -5), V(*P[2]) - V(*P[0]) + V(x * 2, 6, -11), 4, 4, 9, own, -10, k)
    for i in range(20):
        a = i * 2.4
        y = 12 - 2.4 * i
        r = 14 - .3 * i
        tumour(b, (np.sin(a) * r, y, 2 + np.cos(a) * r * .85), 4 - .08 * i, hide(CRIM, .1) if i % 3 else sac(v, NECRO, 4), .05, i)
    for i in range(6):
        a = 2 * PI * (i + .5) / 6
        x, z = np.sin(a), np.cos(a)
        m.stilt(b, (x * 11, 8, 2 + z * 10), 14 if abs(x) > .6 else 5, 10, (x * 31, 24, 2 + z * 31), 5.6, i * 1.3, 14)
    m.spine(b, [(0, -38, 8), (0, -20, 13), (0, 0, 15)], 8, 12, 3.6, 10, up=(0, -.3, 1))
    for l in LEGS:
        m.stride(l, 0, 5, 0, 7, 'hock', 3, claw_len=8, skins=(own, m.dark, bones(.08)(0, 1)), spikes=6)
    return m


# ================================================================ wandering trader: everything has a price
@taken('wandering_trader', 1)
def trader1():
    m = Sculpt('wandering_trader', 1, [((2, -5, -4), 3), ((3, 6, -3), 4), ((-4, 14, -3), 4)], I_EYES)
    m.hide('head/nose')
    b, h, a = m.on('body'), m.on('head'), m.on('arms')
    # one good eye for business
    eye(h, (0, -4.4, -4), (0, 0, -1), 5)
    for x in (-1.6, 0, 1.6):
        tentacle(h, (x, -1, -4), (x * .1, 1, -.3), 3, 2, 1.1, .6, (-6, 0), 12, x)
    e = m.arm(a, (-5, 6, -5), (-8, 9, -8), (-5, 9, -13), 1.6, 4, 3, m.pelt('head', .3), -20)[-1]
    ware(m, e.child('grip', *seen(e, a, (-5, 9, -12.6))), (0, 0, 0), 1, .5, 1, 1)
    for i, k in enumerate((2, 0, 1)):
        ware(m, b, (-3 + 3 * i, 10, -3.6), 3 + i % 2, .42, k, i)
    m.sacs(b, [((4, 3, 2), 1.5)])
    return m


@taken('wandering_trader', 2)
def trader2():
    m = Sculpt('wandering_trader', 2, [((2, -5, -4), 5), ((3, 6, -3), 6), ((-4, 14, -3), 6)], I_EYES)
    m.hide('head/nose', 'arms')
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .28)
    h.child('dark', (0, -4.6, -4)).mid(6, 8, 1, maw)
    eye(h, (0, -5, -4.2), (0, 0, -1), 5)
    m.eyes(h, ((-2, -1.6, -4.2), (0, 0, -1), 2), ((2, -1.6, -4.2), (0, 0, -1), 2))
    # the robe opens. have a look
    for x in SIDES:
        q = b.child('lapel', (x * 4, 10, -3.6), (0, x * -34, x * 4)).anim('attack', 'y', x * -20).anim('sway', 'y', x * 5, .07)
        q.box(-4 if x > 0 else 0, -9, -.5, 4, 19, 1, hide(HOOD, .16))
        for i in range(3):
            ware(m, q, (-x * 2, -7 + 5 * i, .8), 2, .4, (i + (x > 0)) % 3, i)
        for i, (y, E, W) in enumerate(((3, (10, 2, -2), (8, 3, -10)), (7, (9, 9, -4), (5, 9, -11)))):
            m.arm(b, (x * 4, y, -1), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), 2, 4, 4, own if i == 0 else None, -30, x + i)
            ware(m, b, (x * W[0], W[1] + 1, W[2] - 1), 2, .5, (i * 2 + (x > 0)) % 4, i)
    b.child('inside', (0, 10, -3.4)).mid(6, 18, 1, maw)
    m.chest(b, Zone_((-3.6, 3, -3.4), (3.6, 19, 3)), 5, .05, .9, 2.6, 1)
    m.feet(*LEGS, length=4)
    return m


def drama(m, b, P, w, s, own, k=0):
    """One of the animals on the lead: a long neck with a skull."""
    m.neck(b, P, w, w * .7, own, 6, sway=4)
    e = V(*P[-1])
    q = b.child('beast', e, (8, -14 * np.sign(e[0]), 0), s).anim('sway', 'y', 9, .06, k).anim('sway', 'x', 5, .05, k)
    m.skull(q, (0, 1, 3), 7, 7, 6, 5, eyes=3)
    m.jaw(q, (0, 1.4, 1), 5, 10, own, 28, thick=1, teeth_h=2, tongue=5)
    for x in SIDES:
        q.child('ear', (x * 2.6, -6, 1), (0, 0, x * 14)).box(-1, -5, -.5, 2, 5, 1, own)
    return q


FUR_ = Mat('#4a3420 #7a5c3a #a88658 #d0b282 #eed8b0', base=.55, noise=.22)


@taken('wandering_trader', 3)
def trader3():
    m = Sculpt('wandering_trader', 3, [((0, 4, 0), 8)], I_EYES)
    m.hide('head', 'arms', 'body')
    m.pose('head', (0, -11, -2))
    b, h = m.on('body'), m.on('head')
    own, cloth = m.pelt('head', .28), hide(HOOD, .16)
    robe(b, (0, -9, 1), 5, 4, 12, 32, 5, cloth, 11, membrane(HOOD, .25), 28)
    b.child('dark', (0, 5, 1)).mid(8, 28, 6, maw)
    # a hood with nothing to say and an eye that says it
    h.child('hood', (0, -4, 1)).box(-6, -8, -6, 2, 14, 11, cloth).box(4, -8, -6, 2, 14, 11, cloth).box(-6, -10, -7, 12, 3, 12, cloth).box(-5, -8, 3, 10, 14, 2, cloth).box(-4, -7, -3, 8, 13, 5, maw)
    limb(h, 'peak', [(0, -13, 0), (0, -17, 3), (0, -17, 8)], [6, 3.4], cloth)
    eye(h, (0, -4, -4), (0, 0, -1), 6)
    for i in range(5):
        a = np.radians(-60 + 30 * i)
        m.eyes(h, ((np.sin(a) * 3.4, 2.4 - abs(i - 2) * .6, -4), (0, 0, -1), 1))
    for x in SIDES:
        drama(m, b, [(x * 4, 2, -1), (x * 13, 3, -6), (x * 14, -8, -10), (x * 13, -12, -15)], 4, .8, hide(FUR_, .2), x)
        for i, (y, E, W) in enumerate(((-6, (13, -9, 0), (11, -8, -12)), (-1, (10, 3, -6), (5, 2, -14)), (7, (11, 11, -5), (7, 9, -14)))):
            m.arm(b, (x * 4, y, -1), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), 2.2, 4, 5, own if i % 2 == 0 else None, -30, x + i)
            ware(m, b, (x * W[0], W[1] + 1, W[2] - 1), 3, .7, (i * 2 + (x > 0)) % 4, i)
    for i in range(5):
        ware(m, b, (-6 + 3 * i, 14 - abs(i - 2), -6), 3, .55, i % 4, i)
    for l in LEGS:
        m.stride(l, 0, 0, 0, 3, 'post', 1, claw_len=5, spikes=0)
    return m


@taken('wandering_trader', 4)
def trader4():
    v = VIOLET
    m = Sculpt('wandering_trader', 4, [((0, 4, 0), 12)], I_EYES)
    m.hide('head', 'arms', 'body')
    m.pose('head', (0, -44, -6))
    b, h = m.on('body'), m.on('head')
    own, cloth = m.pelt('head', .28), hide(HOOD, .14)
    robe(b, (0, -38, 3), 15, 10, 16, 64, 9, cloth, 9, membrane(HOOD, .22), 34)
    robe(b, (0, -40, 3), 19, 13, 14, 26, 10, hide(CRIM, .14), 14, membrane(CRIM, .2), 40, 2)
    b.child('dark', (0, -8, 3)).mid(24, 54, 14, maw)
    # in the coat: stars, for sale
    for i in range(22):
        a = i * 2.4
        x, y = 10 * np.sin(a) * np.sqrt((i % 7) / 7), -32 + 2.2 * i
        b.child('star', (x, y, -4.4)).anim('pulse', 'x', .3, .1, i).mid(2 if i % 3 == 0 else 1, 2 if i % 3 == 0 else 1, 1, core((v, TEAL, VENOM)[i % 3]))
    q = h.child('hood', (0, -6, 2))
    q.box(-13, -17, -13, 4, 30, 24, cloth).box(9, -17, -13, 4, 30, 24, cloth).box(-13, -21, -15, 26, 5, 26, cloth).box(-10, -17, 7, 20, 30, 4, cloth).box(-9, -16, -5, 18, 28, 10, maw)
    limb(h, 'peak', [(0, -26, 0), (0, -36, 6), (0, -38, 17), (0, -31, 25)], [14, 9, 5], cloth)
    lamp(m, h, [(0, -31, 25), (0, -26, 28), (0, -21, 27)], 2, 4, v)
    eye(h, (0, -9, -5), (0, 0, -1), 13)
    for i in range(7):
        a = np.radians(-72 + 24 * i)
        m.eyes(h, ((np.sin(a) * 7, 2 - (1 - np.cos(a)) * 7, -4), (0, 0, -1), 3 if i % 2 else 2))
    for x in SIDES:
        drama(m, b, [(x * 12, -14, 0), (x * 29, -12, -8), (x * 33, -34, -14), (x * 29, -48, -24)], 9, 1.75, hide(FUR_, .2), x)
        drama(m, b, [(x * 11, 6, 0), (x * 28, 10, -5), (x * 36, -4, -14), (x * 34, -12, -25)], 7, 1.35, hide(FUR_, .2), x + 2)
        for i, (y, E, W) in enumerate(((-34, (25, -44, 4), (21, -36, -21)), (-25, (22, -20, -6), (13, -19, -29)), (-13, (20, -4, -10), (9, -4, -31)), (0, (22, 13, -7), (14, 9, -27)))):
            m.arm(b, (x * 11, y, 0), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), 4.4, 5, 9, own if i % 2 == 0 else None, -28, x + i)
            ware(m, b, (x * W[0], W[1] + 2, W[2] - 2), 5, 1.4, (i * 3 + (x > 0)) % 4, i + x)
    for i in range(7):
        ware(m, b, (-15 + 5 * i, 2 - abs(i - 3) * 1.4, -14), 6 + 3 * (i % 2), 1.1, i % 4, i)
    ring(b, (0, -36, 14), 25, 16, 2, bones(.08), speed=.012, each=lambda p, i, a, o: ware(m, p.child('hook', a, (0, 0, np.degrees(np.arctan2(a[0], -a[1])) + 180)), (0, 0, 0), 4, 1.1, i % 3, i) if i % 2 else spike(p, a, tuple(o), 6, 2))
    for l in LEGS:
        m.stride(l, 0, 3, 2, 6, 'post', 2, claw_len=9, spikes=0)
    return m


# ================================================================ witch: the hat was in charge all along
HAT = 'head/hat'


@taken('witch', 1)
def witch1():
    m = Sculpt('witch', 1, [((2, -5, -4), 3), ((3, 6, -3), 4), ((-4, 14, -3), 4)], I_EYES)
    b, h, t = m.on('body'), m.on('head'), m.on(HAT)
    # the hat band opens
    fang_row(t, (0, -10.4, -5.2), (0, 0, 0), 8, 2, 1)
    t.child('gape', (0, -10, -5)).mid(8, 1, 1, maw)
    m.eyes(t, ((0, -12, -3.4), (0, -.1, -1), 3))
    m.eyes(h, ((-3.8, -6, -1), (-1, 0, -.3), 2))
    for i in range(4):
        tentacle(t, (-3.6 + 2.4 * i, -9.4, -5), (0, 1, -.2), 3, 2, 1, .6, (-6, 0), 12, i)
    m.sacs(b, [((3.6, 9, -3), 1.7), ((1, 11, -3.4), 1.4), ((-3, 8, -3.2), 1.5)])
    ware(m, b, (-4, 11, -3), 3, .45, 2, 1)
    return m


@taken('witch', 2)
def witch2():
    m = Sculpt('witch', 2, [((2, -5, -4), 5), ((3, 6, -3), 6), ((-4, 14, -3), 6)], I_EYES)
    m.hide('head/nose', 'arms')
    m.pose(HAT, (0, -2.4, 1), (-20, 0, 0), 1.15)
    b, h, t = m.on('body'), m.on('head'), m.on(HAT)
    own = m.pelt('head', .28)
    # it lifts like a lid
    h.child('brain', (0, -9.4, -.4)).anim('pulse', 'x', .05, .16).mid(7, 3, 7, m.raw).mid(5, 4, 5, sac(VENOM, NECRO, 4))
    for i in range(6):
        spike(t, (-4 + 1.6 * i, -10.4, -4.4 - .4 * (i % 2)), (0, 1, -.2), 3.4 - (i % 2), 1.1)
        spike(h, (-3.4 + 1.36 * i, -9.6, -4), (0, -1, -.2), 2.6, 1)
    m.eyes(t, ((-1.8, -13.4, -3.6), (-.1, -.1, -1), 3), ((2, -13.6, -3.4), (.1, -.1, -1), 3))
    tentacle(h, (0, -9.6, -3), (0, -.2, -1), 6, 2, 2, .8, (6, 5), 14, 0, None, 'bone', attack=8)
    limb(h, 'nose', [(0, -3, -4), (0, -2, -8), (0, 1, -10)], [2.4, 1.6], own)
    m.eyes(h, ((-2, -5, -4), (-.1, 0, -1), 2), ((2, -5, -4), (.1, 0, -1), 2))
    # the belly is a cauldron
    b.child('pot', (0, 13, -1)).anim('pulse', 'x', .04, .13).mid(9, 9, 8, sac(VENOM, NECRO, 5)).mid(7, 11, 7, sac(VENOM, NECRO, 5))
    for i in range(3):
        for x in SIDES:
            limb(b, 'rib', [(x * 3, 8 + 3.4 * i, 2), (x * 6, 9 + 3.4 * i, -2), (x * 1.6, 10 + 3.4 * i, -6)], [1.4, 1], bones(.12))
    for x in SIDES:
        m.arm(b, (x * 4, 2, 0), (x * 10, 5, -2), (x * 8, 7, -9), 2, 4, 5, own, -40, x)
        ware(m, b, (x * 8, 8, -9.6), 2, .6, 2, x)
    m.feet(*LEGS, length=4)
    return m


def hat(m, b, at, s, turn=(0, 0, 0), eyes_=True, tongue=6):
    """The hat, as wide as `s`, with its mouth under the brim."""
    felt = hide(FELT, .14)
    q = b.child('hat', at, turn).anim('attack', 'x', -16).anim('sway', 'x', 3, .08).anim('aggro', 'x', -7)
    q.box(-s * .5, -s * .1, -s * .5, s, max(1, int(s * .1)), s, felt).box(-s * .42, 0, -s * .42, s * .84, 1, s * .84, maw)
    q.child('throat', (0, .8, 0)).anim('pulse', 'x', .05, .2).mid(int(s * .3), 1, int(s * .3), core(m.lum))
    n = 7
    for i in range(n):
        t = (i - (n - 1) / 2) / ((n - 1) / 2)
        f = s * (.2 if i % 2 else .14)
        spike(q, (t * s * .44, .2, -s * .46), (0, 1, -.12), f, s * .05)
        for x in SIDES:
            spike(q, (x * s * .46, .2, t * s * .44), (x * .12, 1, 0), f * .9, s * .05)
    P = [(0, -s * .06, 0), (0, -s * .34, s * .02), (s * .05, -s * .6, s * .08), (s * .16, -s * .8, s * .2), (s * .3, -s * .84, s * .3)]
    limb(q, 'cone', P, [s * .52, s * .38, s * .24, s * .13], felt, joint=felt, sway=2)
    ring(q, (0, -s * .16, 0), s * .28, 10, s * .07, hide(CRIM, .1), (90, 0, 0))
    if eyes_:
        m.eyes(q, ((-s * .12, -s * .27, -s * .27), (-.1, -.05, -1), max(3, int(s * .13))), ((s * .12, -s * .27, -s * .27), (.1, -.05, -1), max(3, int(s * .13))), ((0, -s * .42, -s * .2), (0, -.1, -1), max(2, int(s * .1))))
    lamp(m, q, [P[-1], (s * .38, -s * .76, s * .3), (s * .4, -s * .64, s * .28)], max(1, s * .04), max(2, int(s * .09)), VENOM if m.stage < 4 else VIOLET)
    if tongue:
        tentacle(q, (0, 1, -s * .1), (0, .5, -1), tongue, max(2, int(s * .12)), s * .12, s * .03, (-7, 6), 13, 0, None, 'bone', attack=8)
    return q


@taken('witch', 3)
def witch3():
    m = Sculpt('witch', 3, [((0, 4, 0), 8)], I_EYES)
    m.hide('head', 'arms', 'body', *LEGS)
    m.pose('head', (0, -12, 0))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .28)
    hat(m, h, (0, -10, 0), 26, (-13, 0, 0))
    # what is left of the wearer
    m.neck(b, [(0, 8, 2), (0, -2, 3), (0, -14, 2), (0, -20, 1)], 5, 4, m.raw, 5)
    q = h.child('face', (0, -3, -3), (12, 0, 0))
    q.box(-4, -5, -4, 8, 9, 7, own)
    limb(q, 'nose', [(0, 0, -4), (0, 1, -8), (0, 4, -10)], [2.4, 1.6], own)
    for x in SIDES:
        q.child('stitch', (x * 2, -1, -4.1), (0, 0, x * 12)).mid(3, 1, 1, maw)
    fang_row(q, (0, 2.4, -4.2), (0, 0, 0), 5, 1, 1)
    b.child('pot', (0, 8, 0)).anim('pulse', 'x', .04, .13).mid(14, 11, 13, metal(.16)).mid(11, 13, 11, metal(.16)).mid(16, 2, 15, metal(.1), 0, (0, -5, 0)).mid(12, 1, 11, core(VENOM), 0, (0, -5.8, 0))
    for i in range(5):
        b.child('bubble', (np.sin(i * 2.4) * 4, 1.4 - i % 2, np.cos(i * 2.4) * 4)).anim('pulse', 'x', .25, .2, i).mid(2 + i % 2, 2 + i % 2, 2 + i % 2, core(VENOM))
    for x in SIDES:
        for i, (y, E, W) in enumerate(((-10, (12, -12, 0), (14, -3, -10)), (-5, (10, 0, -3), (8, 0, -13)))):
            m.arm(b, (x * 3, y, 2), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), 2.4, 4, 6, own if i == 0 else None, -38, x + i)
            ware(m, b, (x * W[0], W[1] + 1, W[2] - 1), 2, .8, 2 if (i + x) % 2 else 0, i + x)
    # it has stood on hen's legs for a while
    for n, l in enumerate(LEGS):
        m.stride(l, 0, 3, 0, 3, 'bird', 2, claw_len=8, skins=(m.raw, bones(.15)(0, 1), bones(.1)(0, 1)), spikes=5)
    return m


@taken('witch', 4)
def witch4():
    v = VIOLET
    m = Sculpt('witch', 4, [((0, 4, 0), 12)], I_EYES)
    m.hide('head', 'arms', 'body')
    m.pose('head', (0, -44, 0))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .28)
    hat(m, h, (0, -6, 0), 54, (-15, 0, 0), True, 9)
    m.neck(b, [(0, -18, 3), (0, -34, 6), (0, -48, 3)], 9, 8, m.raw, 5)
    q = h.child('face', (0, 9, -6), (12, 0, 0))
    q.box(-8, -10, -7, 16, 17, 13, own)
    limb(q, 'nose', [(0, 0, -7), (0, 2, -15), (0, 8, -19)], [4.6, 3], own)
    for x in SIDES:
        q.child('stitch', (x * 4, -2, -7.2), (0, 0, x * 12)).mid(5, 1, 1, maw)
        for i in range(3):
            q.child('thread', (x * (2.6 + 1.4 * i), -2, -7.4), (0, 0, 20)).mid(1, 3, 1, m.dark)
    fang_row(q, (0, 4.4, -7.2), (0, 0, 0), 10, 2, 1)
    b.child('pot', (0, -8, 2)).anim('pulse', 'x', .02, .1).mid(38, 20, 36, metal(.16)).mid(32, 26, 30, metal(.16)).mid(42, 4, 40, metal(.1), 0, (0, -11, 0)).mid(34, 1, 32, core(VENOM), 0, (0, -13, 0))
    m.gape(b, (0, -6, -16.4), 24, 10, n=8, fang=8, core_mat=VENOM, lip=4, skin=metal(.2))
    for i in range(11):
        r = 3 + i % 4
        b.child('bubble', (np.sin(i * 2.4) * 13, -22 - 2 * (i % 3), 2 + np.cos(i * 2.4) * 12)).anim('pulse', 'x', .2, .16, i).anim('sway', 'py', 1.4, .1, i).mid(r, r, r, core(VENOM) if i % 3 else sac(v, NECRO, 4))
    # stew
    for i, (x, z) in enumerate(((-11, -8), (11, -7), (12, 9), (-10, 11))):
        k = b.child('guest', (x, -22, z), (0, x * -4, x)).anim('sway', 'py', 1.6, .08, i)
        m.skull(k, (0, 3, 4), 8, 8, 8, 0, crown=False, eyes=3)
        m.arm(k, (5, 2, 0), (9, -3, -2), (8, -9, -6), 2.4, 4, 5, bones(.2)(0, 1), 0, i)
    for x in SIDES:
        m.eyes(b, ((x * 9, -13, -16.6), (x * .1, 0, -1), 5), ((x * 19, -7, -4), (x, 0, -.2), 5))
        for i, (y, E, W, w) in enumerate(((-34, (27, -42, 0), (33, -20, -17), 5), (-29, (24, -21, -8), (22, -15, -31), 4.4), (-23, (31, -14, 8), (37, 4, -4), 4.4))):
            m.arm(b, (x * 5, y, 4), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), w, 5, 12, own if i % 2 == 0 else None, -36, x + i)
            if i < 2:
                ware(m, b, (x * W[0], W[1] + 3, W[2] - 2), 4, 1.7, 2 if (i + x) % 2 else 1, i + x)
        m.arm(b, (x * 18, 2, 6), (x * 27, 9, 8), (x * 24, 16, -1), 4, 4, 8, None, -20, x)
    for l in LEGS:
        P = m.stride(l, 11, 9, 2, 9, 'bird', 5, claw_len=17, skins=(m.raw, bones(.12)(0, 1), bones(.08)(0, 1)), spikes=11)
    m.spine(b, [(0, -44, 9), (0, -32, 11), (0, -22, 9)], 5, 10, 3, 8, up=(0, -.3, 1))
    return m


# ================================================================ evoker: so many hands to pray with
def fangs(m, b, at, turn, s, skin=None, phase=0):
    """A jaw that bites out of the floor."""
    q = b.child('fangs', at, turn, s)
    for z in SIDES:
        p = q.child('jaw', (0, 0, z * 2), (z * 16, 0, 0)).anim('sway', 'x', z * 13, .13, phase).anim('attack', 'x', z * -20)
        p.box(-3, -7, -1 if z > 0 else 0, 6, 7, 1, skin or bone(.1, 1, .2))
        for i in range(3):
            spike(p, (-2 + 2 * i, -6.6, 0), (0, -1, -z * .3), 4, 1.3)
    q.box(-4, -1, -4, 8, 2, 8, m.raw)
    return q


@taken('evoker', 1)
def evoker1():
    m = Sculpt('evoker', 1, [((2, -5, -4), 3), ((3, 6, -3), 4), ((-4, 14, -3), 4)], I_EYES)
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .28)
    m.eyes(h, ((0, -8, -4), (0, -.2, -1), 3))
    for x in SIDES:
        m.arm(b, (x * 3.6, 2, 1.6), (x * 8, -3, 2), (x * 7, -10, -1), 1.6, 4, 3.4, own, -14, x)
        m.eyes(b, ((x * 7, -9, -2), (x * .1, 0, -1), 1))
    fangs(m, b, (3.6, 9, -3), (90, 0, 0), .4, None, 1)
    fangs(m, b, (-2, 14, -3.4), (90, 0, 0), .34, None, 2)
    m.sacs(b, [((-4.4, 6, 0), 1.6)])
    return m


@taken('evoker', 2)
def evoker2():
    m = Sculpt('evoker', 2, [((2, -5, -4), 5), ((3, 6, -3), 6), ((-4, 14, -3), 6)], I_EYES)
    m.hide(*FOLDED)
    m.pose('head', (0, -1, 0))
    b, h, r = m.on('body'), m.on('head'), m.on('')
    own = m.pelt('head', .28)
    m.eyes(h, ((0, -8, -4), (0, -.2, -1), 3), ((-2, -5, -4), (-.1, 0, -1), 2), ((2, -5, -4), (.1, 0, -1), 2))
    m.jaw(h, (0, -.8, -.6), 6, 4, own, 28, teeth_h=1, tongue=4)
    for x in SIDES:
        for i, (y, E, W) in enumerate(((1, (10, -2, 1), (10, -11, -2)), (4, (10, 5, -3), (8, 0, -9)))):
            e = m.arm(b, (x * 4, y, 0), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), 2.2, 4, 5, own if i == 0 else None, -20, x + i)[-1]
            e.child('spell', (0, np.linalg.norm(V(*W) - V(*E)) + 3.4, 0)).anim('pulse', 'x', .2, .2, i + x).mid(2, 2, 2, core(m.lum))
    # the totem has taken root
    t = b.child('totem', (0, 8, -3.6)).anim('pulse', 'x', .05, .14)
    t.mid(4, 6, 2, lambda f: f.fill(TOTEM)).mid(8, 2, 1, lambda f: f.fill(TOTEM), 0, (0, 1, 0))
    for x in SIDES:
        t.child('eye', (x * 1, -1.4, -1.2)).mid(1, 1, 1, core(VENOM))
    m.chest(b, Zone_((-4, 3, -3.4), (4, 19, 3)), 4, .05, .8, 3, 1)
    for i in range(6):
        a = 2 * PI * i / 6
        fangs(m, r, (np.sin(a) * 12, 24, np.cos(a) * 12), (0, np.degrees(a), 0), .5, None, i)
    m.feet(*LEGS, length=4)
    return m


@taken('evoker', 3)
def evoker3():
    m = Sculpt('evoker', 3, [((0, 4, 0), 8)], I_EYES)
    m.hide(*FOLDED, 'body', 'head', *LEGS)
    m.pose('head', (0, -14, 0))
    b, h, r = m.on('body'), m.on('head'), m.on('')
    own, coat = m.pelt('head', .28), hide(COAL, .14)
    robe(b, (0, -8, 1), 4.4, 3.4, 11, 30, 4.4, coat, 10, membrane(AU, .3), 0)
    m.mass(b, (0, -5, 1), 11, 12, 7, own)
    h.box(-4, -10, -4, 8, 11, 8, own)
    # the crown of the head has opened like a chalice
    for i in range(6):
        petal(h.child('ring', (0, -9, 0), (0, 60 * i, 0)).child('ring', (0, 0, -3), (-90, 0, 0)), (0, 0, 0), (34, 0, 0), 4, 6, own, -12, tip=True)
    h.child('flame', (0, -13, 0)).anim('pulse', 'x', .1, .24).mid(4, 7, 4, core(m.lum)).mid(2, 11, 2, core(m.lum), 0, (0, -2, 0))
    m.eyes(h, ((0, -7, -4), (0, -.1, -1), 4), ((-2.4, -3, -4), (-.1, 0, -1), 2), ((2.4, -3, -4), (.1, 0, -1), 2))
    tentacle(h, (0, -2, -4), (0, .8, -1), 5, 2, 2, .8, (-12, 4), 12, 0, own, 'bone')
    t = b.child('totem', (0, -2, -3)).anim('pulse', 'x', .05, .14)
    g = lambda f: f.fill(TOTEM)
    t.mid(7, 5, 3, g, 0, (0, -3, 0)).mid(5, 7, 3, g, 0, (0, 3, 0)).mid(14, 3, 2, g, 0, (0, 1, 0))
    for x in SIDES:
        eye(t, (x * 1.8, -3.4, -1.6), (0, 0, -1), 2, VENOM)
        for i, (y, E, W, w) in enumerate(((-9, (11, -13, 2), (13, -26, -2), 2.8), (-6, (15, -5, 2), (20, -16, -2), 2.6), (-2, (12, 3, -3), (14, -4, -11), 2.6))):
            e = m.arm(b, (x * 5, y, 1), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), w, 4, 7, own if i != 1 else m.raw, -18, x + i)[-1]
            star(e, (0, np.linalg.norm(V(*W) - V(*E)) + 4.4, 0), 2.4, m.lum, 'y', .1)
        plate(b, (x * 6, -10, 1), (0, 0, x * 24), 7, 2, 8, .3, glow_mat=m.lum)
    for k, (R, n, s) in enumerate(((15, 9, .75),)):
        for i in range(n):
            a = 2 * PI * i / n
            fangs(m, r, (np.sin(a) * R, 24, np.cos(a) * R), (0, np.degrees(a), 0), s, None, i)
    return m


@taken('evoker', 4)
def evoker4():
    v = VIOLET
    m = Sculpt('evoker', 4, [((0, 4, 0), 12)], I_EYES)
    m.hide(*FOLDED, 'body', 'head', *LEGS)
    m.pose('head', (0, -50, 0))
    b, h, r = m.on('body'), m.on('head'), m.on('')
    own, coat = m.pelt('head', .28), hide(COAL, .12)
    g = lambda f: f.fill(TOTEM)
    robe(b, (0, -36, 2), 12, 9, 16, 60, 8, coat, 10, membrane(AU, .25), 0)
    robe(b, (0, -40, 2), 16, 12, 14, 20, 9, hide(AU, .14), 16, membrane(AU, .2), 0, 2)
    m.mass(b, (0, -32, 2), 25, 26, 17, own)
    q = h.child('head', (0, 5, 0))
    q.box(-9, -20, -9, 18, 22, 18, own)
    for i in range(8):
        petal(q.child('ring', (0, -19, 0), (0, 45 * i, 0)).child('ring', (0, 0, -7), (-90, 0, 0)), (0, 0, 0), (36, 0, 0), 8, 15, own, -12, tip=True)
    f = q.child('flame', (0, -27, 0)).anim('pulse', 'x', .08, .2)
    f.mid(9, 14, 9, sac(v, NECRO, 5)).mid(6, 22, 6, core(v), 0, (0, -3, 0)).mid(3, 32, 3, core(v), 0, (0, -5, 0))
    m.eyes(q, ((0, -14, -9), (0, -.1, -1), 8), ((-5.4, -6, -9), (-.1, 0, -1), 5), ((5.4, -6, -9), (.1, 0, -1), 5))
    m.jaw(q, (0, 1, -1), 15, 9, own, 30, teeth_h=4, tongue=7)
    fang_row(q, (0, 1, -9.1), (0, 0, 0), 17, 4, 2)
    # it will not stay dead
    t = b.child('totem', (0, -26, -8)).anim('pulse', 'x', .04, .12)
    t.mid(16, 12, 6, g, 0, (0, -7, 0)).mid(12, 17, 6, g, 0, (0, 7, 0)).mid(36, 6, 4, g, 0, (0, 3, 0)).mid(8, 4, 7, core(VENOM), 0, (0, 6, 0))
    for x in SIDES:
        eye(t, (x * 4, -8, -3.4), (0, 0, -1), 5, VENOM)
        t.child('wing', (x * 17, 3, 0), (0, 0, x * -24)).mid(5, 14, 4, g)
        for i, (y, E, W, w) in enumerate(((-43, (19, -55, 4), (20, -83, -2), 6), (-41, (31, -47, 5), (38, -73, -2), 6), (-34, (36, -29, 3), (50, -52, -4), 5.4), (-26, (30, -13, -2), (41, -25, -17), 5.4), (-19, (21, -5, -8), (22, -10, -28), 5))):
            e = m.arm(b, (x * 11, y, 2), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), w, 5, 14, own if i % 2 == 0 else m.raw, -14, x + i)[-1]
            star(e, (0, np.linalg.norm(V(*W) - V(*E)) + 8, 0), 4.4, (v, TEAL, VENOM)[i % 3], 'y', .08)
        for k in range(2):
            plate(b, (x * (14 + 4 * k), -44 + 5 * k, 2), (0, 0, x * (22 + 12 * k)), 14 - 2 * k, 4, 17, .3, glow_mat=v)
    ring(b, (0, -46, 13), 29, 22, 2.6, g, speed=.01, each=lambda p, i, a, o: eye(p, a + V(0, 0, -1.8), (0, 0, -1), 5) if i % 2 else spike(p, a, tuple(o), 11, 2.8))
    for k, (R, n, s) in enumerate(((25, 9, 1.3), (39, 14, 1.0))):
        for i in range(n):
            a = 2 * PI * (i + .5 * k) / n
            fangs(m, r, (np.sin(a) * R, 24, np.cos(a) * R), (0, np.degrees(a), 0), s, None, i)
    return m


# ================================================================ vindicator: no more room for a face
@taken('vindicator', 1)
def vindicator1():
    m = Sculpt('vindicator', 1, [((2, -5, -4), 3), ((3, 6, -3), 4), ((-4, 14, -3), 4)], I_EYES)
    b, h = m.on('body'), m.on('head')
    m.eyes(h, ((2, -5, -4), (.1, 0, -1), 3))
    fang_row(h, (0, -1.4, -4.1), (0, 0, 0), 5, 1, 1)
    P = [(4, 2, 1), (9, 5, 0), (8, 9, -5)]
    e = limb(b, 'arm', P, [2.4, 2], m.raw, joint=m.raw, hinge=[('attack', 'x', -50), ('sway', 'x', 4, .1)])
    axe(m, e[0], V(*P[2]) - V(*P[0]), (.1, .1, -1), 9, 6, metal(.12), False, 0)
    axe(m, h, (-2, -8, 0), (-.5, -1, -.1), 5, 4, metal(.12), False, 0)
    m.spine(b, [(0, 0, 3.4), (0, 12, 3.4)], 5, 3, 1.3, up=(0, -.3, 1))
    m.sacs(b, [((-4.4, 6, 0), 1.6)])
    return m


@taken('vindicator', 2)
def vindicator2():
    m = Sculpt('vindicator', 2, [((2, -5, -4), 5), ((3, 6, -3), 6), ((-4, 14, -3), 6)], I_EYES)
    m.hide(*FOLDED)
    m.pose('head', (0, 0, -2), (8, 0, -8)).pose('body', (0, 0, 0), (10, 0, 0))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .28)
    m.eyes(h, ((2, -5, -4), (.1, 0, -1), 3), ((-2, -5, -4), (-.1, 0, -1), 3))
    m.jaw(h, (0, -.8, -.6), 7, 5, own, 26, teeth_h=2)
    fang_row(h, (0, -.8, -4.1), (0, 0, 0), 8, 2, 1)
    # one axe went in and stayed
    axe(m, h, (1, -4, 0), (.3, -1, .1), 10, 8, metal(.12), False, 2)
    for x in SIDES:
        P = [(x * 4.6, 2, 0), (x * 10, 6, 0), (x * 9, 12, -6)]
        e = limb(b, 'arm', P, [3.6, 3], lambda i, n: (own, m.hard)[i], joint=m.raw, hinge=[('attack', 'x', -56), ('sway', 'x', 4, .1, x)])
        axe(m, e[0], V(*P[2]) - V(*P[0]), (x * .1, .1, -1), 13, 9 if x > 0 else 7, metal(.12), False, 2)
        plate(b, (x * 5, .4, 0), (0, 0, x * 22), 6, 2, 7, .2)
        spike(b, (x * 6, -.6, 0), (x, -1, 0), 6, 2)
    m.spine(b, [(0, 0, 3.4), (0, 8, 4), (0, 17, 3.4)], 6, 5, 1.8, 5, up=(0, -.3, 1))
    m.chest(b, Zone_((-4, 3, -3.4), (4, 19, 3)), 4, .05, .85, 3, 1.1)
    m.feet(*LEGS, length=4)
    m.greaves(*LEGS, spikes=4)
    return m


@taken('vindicator', 3)
def vindicator3():
    m = Sculpt('vindicator', 3, [((0, 4, 0), 8)], I_EYES)
    m.hide(*FOLDED, 'body', 'head')
    m.pose('head', (0, -10, -5))
    b, h = m.on('body'), m.on('head')
    own, coat = m.pelt('head', .28), m.pelt('body', .25)
    m.mass(b, (0, -3, 0), 19, 14, 12, coat)
    m.mass(b, (0, 7, 2), 12, 12, 9, m.raw, phase=1)
    m.neck(b, [(0, -6, -2), (0, -10, -4)], 7, 6, m.raw, 2)
    # the axe has split the head, and each half has a use for it
    for x in SIDES:
        q = h.child('half', (x * 1.4, 0, 2), (0, x * -10, x * 16)).anim('attack', 'z', x * 12).anim('sway', 'z', x * 4, .11)
        q.box(0 if x > 0 else -5, -10, -7, 5, 11, 9, own).box(-.6 if x > 0 else -.4, -9.4, -6.4, 1, 10, 8, maw)
        m.eyes(q, ((x * 2.6, -5, -7), (x * .1, 0, -1), 3))
        for i in range(4):
            spike(q, (0, -8.4 + 2.4 * i, -7), (-x, 0, -.6), 3, 1.1)
    axe(m, h, (0, 2, -1), (0, -1, .05), 20, 14, metal(.1), True, 4, bones(.12))
    for x in SIDES:
        P = [(x * 9, -5, 0), (x * 17, 0, 0), (x * 16, 10, -8)]
        e = limb(b, 'arm', P, [6, 5], lambda i, n: (coat, m.hard)[i], joint=m.raw, hinge=[('attack', 'x', -58), ('sway', 'x', 3, .08, x)])
        axe(m, e[0], V(*P[2]) - V(*P[0]), (x * .1, 0, -1), 20, 15, metal(.1), False, 3, bones(.12))
        plate(b, (x * 10, -9, 0), (0, 0, x * 24), 9, 3, 11, .25)
        spike(b, (x * 12, -10, -2), (x, -1, 0), 9, 2.8)
        spike(b, (x * 9, -11, 3), (x * .5, -1, .2), 8, 2.4)
        m.arm(b, (x * 5, 5, -2), (x * 10, 10, -5), (x * 5, 10, -12), 2.6, 4, 5, own, -34, x + 2)
    m.chest(b, Zone_((-7, -8, -6), (7, 8, 4)), 5, .05, .9, 3.4, 1.5)
    m.spine(b, [(0, -9, 5), (0, 0, 8), (0, 11, 6)], 7, 7, 2.2, 6, up=(0, -.3, 1), sides=4)
    for l in LEGS:
        m.stride(l, 0, 2, 1, 4.6, 'hock', 2, claw_len=5, skins=(coat, m.hard, bones(.1)(0, 1)), spikes=5)
    return m


@taken('vindicator', 4)
def vindicator4():
    v = VIOLET
    m = Sculpt('vindicator', 4, [((0, 4, 0), 12)], I_EYES)
    m.hide(*FOLDED, 'body', 'head')
    m.pose('head', (0, -38, -9))
    b, h = m.on('body'), m.on('head')
    own, coat = m.pelt('head', .28), m.pelt('body', .25)
    m.mass(b, (0, -25, -1), 40, 23, 23, coat)
    m.mass(b, (0, -8, 2), 24, 20, 18, m.raw, phase=1)
    m.mass(b, (0, 3, 3), 19, 10, 15, coat, phase=2)
    m.neck(b, [(0, -31, -3), (0, -40, -9)], 13, 11, m.raw, 2)
    # an axe for a head. it is all it ever thought about
    q = h.child('head', (0, 0, 0), (-8, 0, 0)).anim('attack', 'x', 26)
    limb(q, 'haft', [(0, 5, 2), (0, -11, 0), (0, -34, -2)], [7, 5.4], bones(.1))
    e = metal(.1)
    for x, k in ((-1, 1.0), (1, 1.0)):
        for i, (a, w, hh, t) in enumerate(((0, 11, 16, 6), (10.6, 8, 27, 5), (18, 5, 39, 3))):
            q.box(a if x > 0 else -a - w, -19 - hh / 2, -t / 2 - 1, w, hh, t, e if i < 2 else bone(.5, 1, .3))
        m.eyes(q, ((x * 7, -21, -4), (0, 0, -1), 7), ((x * 13, -15, -3.6), (0, 0, -1), 4))
        eye(q, (x * 9, -19, 2.4), (0, 0, 1), 6)
        for i in range(4):
            fang_row(q, (x * (3 + 3.4 * i), -11.4 + .5 * i, -4.2), (0, 0, 0), 4, 3, 1)
    q.child('mouth', (0, -10, -3.6)).mid(20, 3, 2, maw)
    q.child('knot', (0, -19, 0)).mid(9, 13, 9, m.raw)
    wail(q, (0, 0, -3), (0, 0, -1), 11, own, 0)
    n = 0
    for x in SIDES:
        for k, (P, w, l, wd) in enumerate(((((x * 19, -29, -1), (x * 35, -21, -1), (x * 34, -2, -17)), 11, 40, 29), (((x * 15, -16, 0), (x * 31, -5, 7), (x * 31, 11, -4)), 7, 26, 18), (((x * 11, -30, 9), (x * 24, -48, 12), (x * 26, -56, -5)), 7, 28, 20))):
            e_ = limb(b, 'arm', P, [w, w * .9], lambda i, n: (coat, m.hard)[i], joint=m.raw, hinge=[('attack', 'x', -58 if k < 2 else 60), ('sway', 'x', 3, .08, x + k)])
            axe(m, e_[0], V(*P[2]) - V(*P[0]), (x * (.15 if k == 0 else .5), (0, .1, -.5)[k], -1), l, wd, metal(.1), k == 0, 6 if k == 0 else 4, bones(.1))
            n += 1
        for i in range(2):
            plate(b, (x * (20 + 3 * i), -38 + 6 * i, -1), (0, 0, x * (24 + 12 * i)), 17 - 2 * i, 5, 21 - 2 * i, .3, glow_mat=v)
        for i in range(3):
            limb(b, 'spike', [(x * (14 + 4 * i), -38 + 2 * i, 4 - 4 * i), (x * (20 + 6 * i), -49 + 4 * i, 6 - 4 * i), (x * (21 + 7 * i), -60 + 7 * i, 3 - 4 * i)], [4.6, 2.8], bones(.08))
    m.chest(b, Zone_((-15, -34, -12), (15, -4, 8)), 7, .05, .95, 7, 2.8)
    for x in SIDES:
        limb(b, 'cord', [(x * 14, -18, -11), (x * 14.4, -10, -12.6), (x * 13.6, -5, -12.6)], [4, 3.4], m.raw)
    m.spine(b, [(0, -36, 10), (0, -18, 14), (0, 2, 11)], 8, 14, 4.4, 12, up=(0, -.3, 1), sides=8)
    robe(b, (0, 4, 3), 10, 8, 11, 17, 6, coat, 14, membrane(CLOTH, .25), 0)
    for l in LEGS:
        m.stride(l, 7, 6, 2, 10, 'hock', 4, claw_len=10, skins=(coat, m.hard, bones(.08)(0, 1)), spikes=10)
    return m


# ================================================================ pillager: a siege engine with a pulse
def ballista(m, b, at, s, turn=(0, 0, 0), eye_=0, mat=None):
    """A crossbow of bone that points along -z. `s` is the length of the stock."""
    q = b.child('ballista', at, turn)
    st = mat or strata(NECRO, FLESH, 2)
    w = max(2, int(s * .13))
    q.box(-w / 2, -w * .4, -s * .5, w, w, int(s), st)
    q.box(-w / 2 + .5, -w * .4 - .6, -s * .5, max(1, w - 1), 1, int(s), bone(.2, 1, .2))
    for x in SIDES:
        limb(q, 'bow', [(0, 0, -s * .42), (x * s * .3, 0, -s * .5), (x * s * .56, 0, -s * .36), (x * s * .66, 0, -s * .14)], [w * 1.0, w * .8, w * .5], bones(.08), joint=m.hard, hinge=[('attack', 'y', x * -12)])
        limb(q, 'string', [(x * s * .66, 0, -s * .14), (0, -w * .5, s * .26)], [max(.6, w * .2)], m.raw)
        spike(q, (x * s * .3, 0, -s * .5), (x * .3, 0, -1), s * .16, w * .5)
    a = q.child('bolt').anim('attack', 'pz', -s * .75)  # any further and it leaves the stock
    limb(a, 'shaft', [(0, -w * .7, s * .26), (0, -w * .7, -s * .3), (0, -w * .7, -s * .62)], [w * .45], bones(.15))
    spike(a, (0, -w * .7, -s * .6), (0, 0, -1), s * .22, w * .9)
    for r in (45, 135):
        a.child('fletch', (0, -w * .7, s * .18), (0, 0, r)).mid(max(3, int(w * 1.3)), 0, max(3, int(s * .14)), membrane(CRIM, .1))
    if eye_:
        eye(q, (0, -w * .7 - 1, -s * .1), (0, -1, -.6), eye_)
    return q


@taken('pillager', 1)
def pillager1():
    m = Sculpt('pillager', 1, [((2, -5, -4), 3), ((3, 6, -3), 4), ((-4, 14, -3), 4)], I_EYES)
    b, h = m.on('body'), m.on('head')
    m.eyes(h, ((2, -5, -4), (.1, 0, -1), 4))
    for x in (-1.4, 0, 1.4):
        tentacle(h, (x, -1, -4), (x * .1, 1, -.3), 3, 2, 1.1, .6, (-6, 0), 12, x)
    ballista(m, b, (6, 0, 0), 11, (-6, 0, 12))
    limb(b, 'root', [(3, 3, 1), (6, 1, 1)], [2.4], m.raw)
    for i in range(3):
        limb(b, 'bolt', [((i - 1) * 2, 6, 3.4), ((i - 1) * 3, -3 - i % 2, 5)], [1], bones(.2))
    m.sacs(b, [((-4.4, 6, 0), 1.6)])
    return m


@taken('pillager', 2)
def pillager2():
    m = Sculpt('pillager', 2, [((2, -5, -4), 5), ((3, 6, -3), 6), ((-4, 14, -3), 6)], I_EYES)
    m.hide('left_arm')
    m.pose('body', (0, 0, 0), (12, 0, 0)).pose('head', (0, 0, -3))
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .28)
    m.eyes(h, ((2, -5, -4), (.1, 0, -1), 4), ((-2, -5.4, -4), (-.1, 0, -1), 2), ((3.8, -8, -2), (1, -.4, -.4), 2))
    m.jaw(h, (0, -.8, -.6), 6, 4, own, 26, teeth_h=1)
    P = [(5, 3, 0), (10, 5, -1), (9, 5, -6)]
    limb(b, 'arm', P, [3.6, 3], m.raw, joint=m.raw)
    ballista(m, b, (9, 4, -10), 19, (0, 6, 0), 2)
    for i in range(5):
        x = -4 + 2 * i
        limb(b, 'bolt', [(x * .6, 8, 3.6), (x * 1.1, -6 - 2 * (i % 2), 7)], [1.4], bones(.2))
        b.child('fletch', (x * 1.05, -5 - 2 * (i % 2), 6.8), (0, 40, 0)).mid(3, 4, 0, membrane(CRIM, .1))
    b.child('quiver', (0, 8, 4)).mid(8, 9, 3, m.hard)
    m.arm(b, (-4, 6, -1), (-9, 9, -4), (-5, 9, -11), 2, 4, 4, None, -34, 2)
    m.chest(b, Zone_((-4, 3, -3.4), (4, 19, 3)), 4, .05, .85, 3, 1.1)
    m.feet(*LEGS, length=4)
    m.greaves('left_leg', spikes=4)
    return m


@taken('pillager', 3)
def pillager3():
    m = Sculpt('pillager', 3, [((0, 4, 0), 8)], I_EYES)
    m.hide(*FOLDED, 'body', 'head')
    m.pose('head', (0, -3, -8))
    b, h = m.on('body'), m.on('head')
    own, coat = m.pelt('head', .28), m.pelt('body', .25)
    # it bends down so the thing on its back can aim
    m.neck(b, [(0, 11, 9), (0, 3, 5), (0, 0, -3), (0, -4, -8)], 9, 6, coat, 5)
    m.mass(b, (0, 6, 6), 13, 11, 13, m.raw)
    h.box(-4, -9, -6, 8, 10, 8, own)
    m.eyes(h, ((-2, -5, -6), (-.1, 0, -1), 3), ((2, -5, -6), (.1, 0, -1), 3), ((0, -8, -6), (0, -.2, -1), 2))
    m.jaw(h, (0, 1, -2), 7, 6, own, 26, teeth_h=2, tongue=5)
    ballista(m, b, (0, -13, 0), 34, (4, 0, 0), 4)
    for x in SIDES:
        limb(b, 'mount', [(x * 4, 2, 7), (x * 6, -6, 8), (x * 2, -12, 6)], [3.4, 2.6], m.hard, joint=m.raw)
        limb(b, 'mount', [(x * 4, 1, -2), (x * 5, -6, -5), (x * 2, -12, -6)], [3, 2.2], m.raw, joint=m.raw)
        m.arm(b, (x * 5, 3, 2), (x * 13, -6, 8), (x * 4, -14, 10), 2.4, 3, 4, coat, 0, x)
        m.stilt(b, (x * 5, 6, -1), 11, 7, (x * 16, 24, -11), 3.6, x, 20)
        m.stilt(b, (x * 5, 9, 11), 11, 7, (x * 16, 24, 17), 3.6, x + 2, 20)
    for i in range(6):
        limb(b, 'bolt', [((i - 2.5) * 1.6, 2, 12), ((i - 2.5) * 2.4, -13 - 3 * (i % 2), 18)], [1.5], bones(.2))
    m.spine(b, [(0, 1, 2), (0, 2, 8), (0, 8, 13)], 5, 6, 2, 6, up=(0, -.7, .6))
    for l in LEGS:
        m.stride(l, 0, 1, 4, 3.4, 'hock', 2, claw_len=5, skins=(coat, m.hard, bones(.1)(0, 1)), spikes=4)
    return m


@taken('pillager', 4)
def pillager4():
    v = VIOLET
    m = Sculpt('pillager', 4, [((0, 4, 0), 12)], I_EYES)
    m.hide(*FOLDED, 'body', 'head')
    m.pose('head', (0, -20, -20))
    b, h = m.on('body'), m.on('head')
    own, coat = m.pelt('head', .28), m.pelt('body', .25)
    m.mass(b, (0, -10, 6), 26, 20, 48, coat)
    m.mass(b, (0, -13, -13), 24, 21, 18, m.raw, phase=1)
    m.mass(b, (0, -9, 30), 22, 19, 16, m.raw, phase=2)
    # the crew: three heads for aim, wind and range
    for i, (x, y, t, k) in enumerate(((0, 0, 0, 1.0), (13, 5, -20, .8), (-13, 5, 20, .8))):
        q = h.child('head', (x, y, 0), (4, t, x * .4), k).anim('sway', 'y', 6, .05, i)
        limb(q, 'neck', [(0, 6, 11), (0, 1, 3)], [9], m.raw)
        q.box(-7, -15, -9, 14, 18, 14, own)
        q.box(-2, -4, -13, 4, 7, 4, own)
        m.eyes(q, ((-3.6, -8, -9), (-.1, 0, -1), 5), ((3.6, -8, -9), (.1, 0, -1), 5))
        if i == 0:
            m.eyes(q, ((0, -13, -9), (0, -.2, -1), 4))
        m.jaw(q, (0, 3.4, -2), 12, 9, own, 28, teeth_h=3, tongue=5)
    ballista(m, b, (0, -44, 0), 84, (3, 0, 0), 10)
    eye(b, (0, -49, 14), (0, -1, -.4), 7)
    for x in SIDES:
        for i, z in enumerate((-15, 4, 24)):
            limb(b, 'mount', [(x * 11, -16, z), (x * 17, -29, z + 2), (x * 5, -41, z)], [7, 5.4], m.hard if i % 2 == 0 else bones(.08), joint=m.raw)
        # they wind the string by hand
        m.arm(b, (x * 11, -17, 14), (x * 31, -33, 22), (x * 9, -46, 26), 5.4, 5, 9, coat, 0, x)
        m.arm(b, (x * 11, -17, 26), (x * 28, -36, 36), (x * 6, -46, 33), 4.6, 5, 9, m.raw, 0, x + 1)
        for i, (hz, fz, fx) in enumerate(((-15, -31, 34), (4, 2, 42), (22, 32, 42), (33, 54, 31))):
            m.stilt(b, (x * 11, -8, hz), 24, 15, (x * fx, 24, fz), 7.4, x + i * 1.6, 13)
        m.arm(b, (x * 10, -9, -19), (x * 20, 0, -27), (x * 10, 5, -40), 5, 4, 10, own, -34, x)
        for i in range(3):
            plate(b, (x * 12, -18, -8 + 15 * i), (0, 0, x * 34), 11, 4, 14, .3, glow_mat=v)
    for i in range(9):
        x = (i - 4) * 3
        P = [(x * .7, -16, 34), (x * 1.1, -32 - 5 * (i % 3), 44), (x * 1.4, -50 - 7 * (i % 3), 50)]
        limb(b, 'bolt', P, [2.8, 2.2], bones(.15))
        b.child('fletch', P[2], (0, 40, 0)).mid(8, 10, 0, membrane(CRIM, .1))
    # the banner still flies
    limb(b, 'pole', [(0, -16, 38), (0, -48, 46), (0, -80, 48)], [4, 3], bones(.1))
    b.child('beam', (0, -78, 48)).mid(30, 3, 3, bone(0, 1, .1))
    f = b.child('flag', (0, -77, 49)).anim('sway', 'x', 6, .07)
    f.box(-13, 0, .6, 26, 32, 0, membrane(PALE_, .1))
    visage(f, (0, 13, .4), (0, 0, -1), 15, own, 'smile', 0, 3)
    m.sacs(b, [((8, 3, 12), 4), ((-8, 3, 18), 4), ((0, 3, 2), 5)], v)
    for l in LEGS:
        hip = m.stride(l, 0, 5, -8, 7, 'hock', 3, claw_len=8, skins=(coat, m.hard, bones(.08)(0, 1)), spikes=6)[0]
        m.on(l).child('haunch', hip + V(0, -4, 0)).mid(12, 16, 14, m.raw).mid(10, 18, 12, coat)
    return m


PALE_ = Mat('#5c5a60 #8c8a90 #bcbac0 #e2e0e4 #ffffff', base=.6, noise=.15)
MOODS = ('smile', 'cry', 'scream')


# ================================================================ illusioner: which one of them is lying
@taken('illusioner', 1)
def illusioner1():
    m = Sculpt('illusioner', 1, [((2, -5, -4), 3), ((3, 6, -3), 4), ((-4, 14, -3), 4)], I_EYES)
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .25)
    # the face has slipped, and there is another one under it
    visage(h, (3.4, -4, -4.6), (.3, 0, -1), 7, own, 'cry', 0)
    visage(b, (-1.6, 8, -4), (-.1, 0, -1), 5, own, 'smile', 1)
    m.eyes(h, ((-2, -5, -4), (-.1, 0, -1), 3))
    m.sacs(b, [((4.4, 6, 0), 1.6)])
    star(b, (7, -6, -2), 1.6, HOOD, 'y', .1)
    m.whips(b, [((3, 1, 3), (.6, -1, .8)), ((-3, 2, 3), (-.6, -.8, .8))], 4, 3, 1.9)
    return m


@taken('illusioner', 2)
def illusioner2():
    m = Sculpt('illusioner', 2, [((2, -5, -4), 5), ((3, 6, -3), 6), ((-4, 14, -3), 6)], I_EYES)
    m.hide(*FOLDED, 'head/nose')
    b, h = m.on('body'), m.on('head')
    own = m.pelt('head', .25)
    for i, (x, t) in enumerate(((0, 0), (5, 50), (-5, -50))):
        visage(h, (x, -4.6, -5 + abs(x) * .4), (np.sin(np.radians(t)), 0, -np.cos(np.radians(t))), 9, own, MOODS[i], i, 2)
    for x in SIDES:
        for i, (y, E, W) in enumerate(((2, (11, -1, 1), (13, 5, -7)), (5, (9, 9, -2), (7, 9, -10)))):
            m.arm(b, (x * 4, y, 0), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), 2.1, 4, 5, hide(HOOD, .16) if i == 0 else None, -34, x + i)
        # copies that lag behind
        g = b.child('copy', (x * 5, 0, 3), (0, x * -10, x * 7)).anim('sway', 'px', x * 1.6, .06).anim('sway', 'z', 3, .05)
        g.box(-3, 0, 0, 6, 19, 0, membrane(HOOD, .3))
        visage(g, (0, -5, 0), (0, 0, -1), 7, own, MOODS[(x > 0) + 1], x)
    m.chest(b, Zone_((-4, 3, -3.4), (4, 19, 3)), 4, .1, .85, 3, 1)
    m.feet(*LEGS, length=4)
    return m


@taken('illusioner', 3)
def illusioner3():
    m = Sculpt('illusioner', 3, [((0, 4, 0), 8)], I_EYES)
    m.hide(*FOLDED, 'body', 'head', *LEGS)
    m.pose('head', (0, -13, 0))
    b, h = m.on('body'), m.on('head')
    own, cloth = m.pelt('head', .25), hide(HOOD, .14)
    robe(b, (0, -9, 1), 5, 4, 12, 30, 4.6, cloth, 10, membrane(HOOD, .3), 0)
    m.neck(b, [(0, 4, 1), (0, -8, 2), (0, -15, 0)], 6, 5, m.raw, 3)
    h.child('hood', (0, -5, 1)).mid(10, 13, 9, cloth).mid(8, 14, 10, cloth)
    limb(h, 'peak', [(0, -11, 1), (0, -17, 3), (0, -19, 8)], [7, 4], cloth)
    for i in range(5):
        t = -88 + 44 * i
        c, e = np.sin(np.radians(t)), -np.cos(np.radians(t))
        visage(h, (c * 6, -4.6 - (i == 2) * .6, 1 + e * 6), (c, 0, e), 9, own, MOODS[i % 3], i, 2)
    ring(h, (0, -5, 5), 15, 8, 0, None, speed=.02, each=lambda p, i, a, o: visage(p.child('hold', a).spin('z', -.02), (0, 0, 0), (0, 0, -1), 7, own if i % 2 else hide(HOOD, .2), MOODS[i % 3], i))
    for x in SIDES:
        for i, (y, E, W) in enumerate(((-7, (14, -11, 2), (18, 0, -7)), (-3, (13, 2, 0), (13, 11, -9)))):
            m.arm(b, (x * 5, y, 1), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), 2.6, 5, 7, cloth if i == 0 else None, -36, x + i)
        g = b.child('copy', (x * 9, -4, 7), (0, x * -14, x * 8)).anim('sway', 'px', x * 2.4, .05).anim('sway', 'z', 3, .04)
        g.box(-4, -3, 0, 8, 26, 0, membrane(HOOD, .34))
        visage(g, (0, -8, 0), (0, 0, -1), 8, own, MOODS[(x > 0) + 1], x, 2)
    m.bow(b, (0, 0, -16), 13, 2.2, 5, .4, turn=(0, 0, 70))
    return m


@taken('illusioner', 4)
def illusioner4():
    v = VIOLET
    m = Sculpt('illusioner', 4, [((0, 4, 0), 12)], I_EYES)
    m.hide(*FOLDED, 'body', 'head', *LEGS)
    m.pose('head', (0, -46, 0))
    b, h = m.on('body'), m.on('head')
    own, cloth = m.pelt('head', .25), hide(HOOD, .12)
    robe(b, (0, -34, 3), 13, 10, 16, 58, 8, cloth, 10, membrane(HOOD, .25), 0)
    robe(b, (0, -38, 3), 17, 13, 14, 26, 9, hide(FELT, .14), 15, membrane(FELT, .2), 0, 2)
    m.neck(b, [(0, -20, 3), (0, -36, 5), (0, -48, 2)], 13, 11, m.raw, 3)
    # a head with a face for everyone
    q = h.child('head', (0, -10, 0)).anim('sway', 'y', 26, .03)
    q.mid(20, 26, 20, cloth).mid(17, 29, 17, cloth)
    for i in range(6):
        t = 60 * i
        c, e = np.sin(np.radians(t)), -np.cos(np.radians(t))
        visage(q, (c * 12, 0 - 2 * (i % 2), e * 12), (c, 0, e), 18, own, MOODS[i % 3], i, 4)
    limb(h, 'peak', [(0, -22, 1), (0, -36, 6), (0, -43, 18), (0, -37, 28)], [15, 10, 6], cloth)
    lamp(m, h, [(0, -37, 28), (0, -31, 31), (0, -26, 30)], 2, 4, v)
    for k, (R, n, s, sp) in enumerate(((31, 9, 14, .014), (46, 13, 11, -.011))):
        ring(h, (0, -8, 11 + 4 * k), R, n, 0, None, speed=sp, each=lambda p, i, a, o, sp=sp, s=s, k=k: visage(p.child('hold', a).spin('z', -sp), (0, 0, 0), (0, 0, -1), s, own if (i + k) % 2 else hide(HOOD if i % 3 else CRIM, .2), MOODS[i % 3], i, 3 if i % 2 else 0))
    for x in SIDES:
        for i, (y, E, W, w) in enumerate(((-33, (33, -44, 4), (45, -18, -13), 5.4), (-26, (33, -14, 0), (33, 5, -20), 5.4), (-19, (22, -8, -9), (13, -10, -29), 4.6))):
            m.arm(b, (x * 11, y, 3), (x * E[0], E[1], E[2]), (x * W[0], W[1], W[2]), w, 5, 13, cloth if i % 2 == 0 else None, -34, x + i)
        for i in range(2):
            g = b.child('copy', (x * (21 + 13 * i), -26 + 7 * i, 13 + 6 * i), (0, x * -14, x * (6 + 5 * i))).anim('sway', 'px', x * 3, .05, i).anim('sway', 'z', 3, .04, i)
            g.box(-7, 0, 0, 14, 44 - 8 * i, 0, membrane(HOOD, .34)).box(-5, -5, -1, 10, 6, 1, cloth)
            visage(g, (0, -13, 0), (0, 0, -1), 14, own, MOODS[(i + (x > 0)) % 3], x + i, 3)
    m.bow(b, (0, -10, -33), 34, 5, 12, .34, turn=(0, 0, 66), mat=bones(.06))
    portal_ = b.child('mirror', (0, -14, -10)).anim('pulse', 'x', .03, .1)
    portal_.mid(14, 24, 2, sac(HOOD, NECRO, 5)).mid(8, 16, 4, core(v))
    eye(portal_, (0, 0, -2), (0, 0, -1), 8)
    return m
