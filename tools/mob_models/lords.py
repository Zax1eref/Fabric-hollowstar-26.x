"""Stage 6: the lords. Each of them has swallowed the heart of a hive, and has become something that is built round it.
Everything stands on y = 24 and looks along -z."""
from apex import *  # noqa: F401,F403
from apex import APEX, HOLE, LIPS, ROBE, V, burntbone, char, cinder, coals, cobbles, corpse, drowned, feathered, frame_matrix, gullet, gum, hand, iron, log, pelt, planks, rings, scaled, shingles, singer, skinveil, solid, window, wrapped  # noqa: F401
from hive import CLOT, DARK, GRISTLE, MEAT, SLOW, egg_, lids, lobe, meat, stare, vessel
from anatomy import curve, unit
from flesh import *  # noqa: F401,F403
from items import AMBER, FIRE  # noqa: F401
from rig import Model, aim, euler, to_euler
from voxel import Mat

PALL = Mat('#1b0508 #34090f #521019 #741b25 #96303a #b8505a', base=.48, noise=.16)


def pall(i=0, hem=True):
    """The cloth on the bier: dark red, heavy, wet at the lower edge."""
    def paint(f):
        f.fill(PALL, bias=.13 * np.sin(f.i * 1.15 + i) + .06 * f.noise(f.P, 6, 700 + i))
        f.fill(ROBE, f.noise(f.P, 6, 710 + i) > .5, .05)
        if hem:
            f.fill(DARK, f.j > f.h - 5 - 3 * f.noise(f.P, 3, 720 + i), -.05)
            f.rgba[f.j > f.h - 1 - 2.2 * (1 + f.noise(f.P, 1.8, 730 + i))] = 0
    return paint


def core(b, at, r, look_=(0, 0, -1), eyes=True, fat=.14, cage_=0):
    """The heart it swallowed. It still beats once in three seconds, and it still looks."""
    h = b.child('core', at)
    lobe(h, 'left', (-r * .30, 0, 0), r * .86, (1, 1.08, 1), fat=fat)
    lobe(h, 'right', (r * .34, r * .12, r * .1), r * .78, (1, 1.0, 1), fat=fat, late=.35)
    lobe(h, 'top', (r * .05, -r * .56, r * .1), r * .52, (1, .9, 1), meat(DARK, bias=.05), late=.7)
    for i, (x, z) in enumerate(((-.35, .1), (.3, -.1), (.02, .4))):
        P = curve([V(x, -.8, z) * r, V(x * 1.4, -1.35, z * 1.2) * r, V(x * 2.1, -1.5, z * 1.9) * r], 3)
        limb(h, 'vessel', P, [r * .30, r * .27, r * .24], lambda j, n: vessel(MEAT if j % 2 else CLOT), joint=vessel(MEAT), sway=1.6, speed=.04, phase=i)
    if eyes:
        e = h.child('gaze', (0, r * .05, -r * .28)).anim('look', 'x', .8)
        s = int(round(r * .95))
        e.box(-s / 2, -s / 2, -r * .86, s, s, 4, stare(7))
        e.mid(s + 3, s + 3, 3, maw, 0, (0, 0, -r * .5))
        lids(e, (0, 0, 0), r * .74, meat(DARK, bias=.06), 24)
    return h


# ---------------------------------------------------------------- people

def bearer(b, x, z, i):
    """One of those who carry it. The pole went into the shoulder long ago, and the cloth over the head is not cloth."""
    p = b.child('bearer', (x, 0, z)).anim('walk', 'z', 2.2, .3331, i * .7)
    s = 1 if x > 0 else -1
    skin = corpse(i, .2)
    t = p.child('torso', (0, 10, 0), (13, 0, s * 3)).anim('sway', 'x', 2, .031, i)
    t.box(-4.5, -12, -2.5, 9, 7, 5, corpse(i + 2)).box(-3.5, -5, -2, 7, 6, 4, corpse(i + 4, .4))
    for k in range(3):
        for y in SIDES:
            limb(t, 'rib', [(y * 4, -10.5 + 2.3 * k, -1), (y * 4.2, -10 + 2.3 * k, -3.4), (y * .9, -9.2 + 2.3 * k, -3.7)], [1, .8], bones(.3))
    h = t.child('head', (-s * 1.5, -12, -1), (22, s * 6, -s * 14)).anim('sway', 'z', 6, .037, i * 1.3).anim('sway', 'x', 4, .029, i).anim('attack', 'x', -30)
    if i % 3 == 0:
        singer(h, (0, 0, 0), (0, 0, 0), 7, i, .55)
    else:
        h.box(-3.5, -7, -3.5, 7, 8, 7, corpse(i + 6, .3))
        cloth = pall(i)
        h.box(-4, -7.8, -4, 8, 2, 8, pall(i, False))
        for k, (a, w) in enumerate(((0, 8), (90, 8), (180, 9), (270, 8))):
            q = h.child('hood', (0, -6.6, 0), (0, a, 0)).child('hood', (0, 0, -4.1), (-7, 0, 0)).anim('sway', 'x', 4, .045, i + k)
            q.box(-w / 2, 0, 0, w, 13 + (i + k) % 3 * 2 - (2 if k == 0 else 0), 0, cloth)
    # one arm holds the pole, the other hangs or prays
    a = limb(p, 'arm', [(s * 4.4, .5, -1.5), (s * 8.4, 4, -4.5), (s * 5.8, -3, -6)], [2.7, 2.2], lambda j, n: corpse(i + j), hinge=[('attack', 'x', 9)])
    hand(a[-1], (0, 7, 0), (0, 0, 0), .8, corpse(i), 34)
    parts = limb(p, 'arm', [(-s * 4.6, .5, -1.5), (-s * 6.2, 9, 0), (-s * 5.0, 17, -4)], [2.6, 2.1], lambda j, n: corpse(i + 3 + j), hinge=[('sway', 'x', 7, .041, i), ('walk', 'x', 15, .6662, i * 1.9), ('attack', 'x', -62)])
    hand(parts[-1], (0, 8, 0), (0, 0, 0), .85, corpse(i + 1), 12, attack=-12)
    for k, y in enumerate(SIDES):
        ph = PI * k + i * 2.1
        q = limb(p, 'leg', [(y * 2.2, 10.5, 0), (y * 2.7, 17, -2.4), (y * 2.5, 23, .8)], [3.4, 2.7], lambda j, n: corpse(i + j + 1, .3), hinge=[('walk', 'x', 24, .6662, ph)])
        q[-1].child('foot', (0, 6.2, 0), to_euler(np.linalg.inv(q[-1].world()[:3, :3]))).box(-1.5, -.6, -4.2, 3, 2, 6, corpse(i + 8))
    return p


def procession():
    """People. They carry the heart as one carries a saint. Nobody told them to, and nobody can put it down."""
    m = Model('people', seed=821)
    b = m.root('body', (0, -4, 0)).anim('sway', 'z', 1.6, .029).anim('walk', 'py', .8, 1.3324).anim('walk', 'z', 1.6, .3331)
    X, Z = 15, (-27, -9, 9, 27)

    # ---- the ones underneath, shoulder to shoulder
    for i, z in enumerate(Z):
        for x in SIDES:
            bearer(b, x * (X + (i % 2) * .8), z + x * 1.5, i * 2 + (x > 0))

    # ---- the poles: spines of those who carried it before
    for x in SIDES:
        P = [V(x * X, -4 - .012 * (z * z) * .25, z) for z in np.linspace(-42, 42, 13)]
        parts = limb(b, 'pole', P, [3.6] * 12, lambda j, n: bone(.2, .9, .2) if j % 2 else bone(.5, 1, .25), joint=meat(CLOT))
        for j in range(1, 13):
            spike(parts[j], (0, 3.4, 0), (x * .5, 0, .9 if j % 2 else -.3), 3.6, 1.6)
        for e, d in ((P[0], -1), (P[-1], 1)):  # a face at each end
            singer(b, e + V(0, 3, d * 3), (0, 0 if d < 0 else 180, 0), 7, 3 + d, .4)

    # ---- the bier
    for i in range(9):
        z = -24 + 6 * i
        limb(b, 'slat', [(-X, -5, z), (-6, -6.4, z), (6, -6.4, z), (X, -5, z)], [2.6, 2.2, 2.6], bones(.15))
    f = b.child('bier', (0, -7, 0))
    f.mid(27, 3, 46, pall(1, False)).mid(24, 5, 43, pall(2, False)).mid(21, 7, 39, meat(DARK, bias=.06))
    for i in range(5):  # cloth that hangs down between them
        for x in SIDES:
            q = f.child('pall', (x * 13.6, 0, -18 + 9 * i), (0, 0, x * -5)).anim('sway', 'z', x * 3, .041, i * .8)
            q.box(0, 0, -4.8, 0, 14 + 3 * (i % 2), 10, pall(i + 3))
    for z in SIDES:
        q = f.child('pall', (0, 0, z * 23.2), (z * 6, 0, 0)).anim('sway', 'x', 4, .043, z)
        q.box(-13, 0, 0, 26, 17, 0, pall(9 + z))

    # ---- the heart, on a cushion of hands
    for i in range(12):
        a = 2 * PI * (i + .5) / 12
        o = V(np.sin(a), 0, -np.cos(a))
        q = limb(b, 'offer', [o * 13 + V(0, -9, 0), o * 16 + V(0, -16, 0), o * 11.5 + V(0, -24, 0)], [2.6, 2.1], worn_(i), hinge=[('sway', 'y', 4, .037, i), ('attack', 'y', 9)])
        w = o * -4.5 + V(0, -8, 0)
        R = euler(*aim(w))
        hand(q[-1], (0, np.linalg.norm(w) - .5, 0), to_euler(R.T @ frame_matrix(unit(V(0, -1, 0) - o * .35), np.cross(unit(V(0, -1, 0) - o * .35), o))), .95, corpse(i), -9)
    core(b, (0, -28, 0), 13)

    # ---- the canopy over it, as over a king: posts of arms, and roofs that get smaller to the top
    for x in SIDES:
        for z in SIDES:
            P = curve([V(x * 12, -8, z * 19), V(x * 14.5, -26, z * 18), V(x * 12.5, -47, z * 15)], 5)
            parts = limb(b, 'post', P, [4.2, 3.8, 3.4, 3.4, 3.8], worn_(int(3 + x + 2 * z)), joint=meat(DARK), sway=.8, speed=.029)
            for j in (2, 4):
                hand(parts[j], (0, 3, 0), (0, 40 * j, 24), .9, corpse(j), 38)
    y, w, d = -47.0, 21.0, 24.0
    for i in range(5):
        r = b.child('roof', (0, y, 0), (0, 0, 0)).anim('sway', 'y', .8 + .5 * i, .029, -i * .4)
        r.mid(int(2 * w * .82), 3, int(2 * d * .82), pall(20 + i, False)).mid(int(2 * w * .62), 6, int(2 * d * .62), pall(30 + i, False), 0, (0, -2, 0))
        for x in SIDES:
            for z in SIDES:  # the corners turn up like claws, and a head hangs from each like a bell
                horn(r, (x * w * .74, 0, z * d * .74), (x * .85, -.1, z * .85), 9 - i, 2.6, 0, 3, 0)
                spike(r, (x * w * .98, -.8, z * d * .98), (x * .45, -1, z * .45), 6 - .6 * i, 1.8, 0)
                if i in (0, 2):
                    q = r.child('bell', (x * w * .84, 1.6, z * d * .84)).anim('sway', 'x', 9, .051, i + x).anim('sway', 'z', 8, .043, i + z).anim('walk', 'x', 12, .3331, x)
                    q.box(-.5, 0, -.5, 1, 6, 1, rings())
                    s = 6 if i == 0 else 5
                    singer(q, (0, 6 + s * .8, 0), (0, 0 if z < 0 else 180, 0), s, i + int(2 * x + z) + 4, .3, hair=False)
        for k in range(7):  # a fringe of fingers
            for z in SIDES:
                t = (k - 3) / 3
                spike(r, (t * w * .72, 1.4, z * d * .80), (t * .1, 1, z * .2), 3.4, 1.2, 0)
        y -= (9.5, 8, 6.5, 5.5, 5)[i]
        w, d = w * .70, d * .68
    P = [V(0, y + 4 - 5.5 * j, 0) for j in range(6)]
    parts = limb(b, 'spire', P, [4.2, 3.4, 2.8, 2.2, 1.6], bones(.15), joint=meat(CLOT), sway=2.0, speed=.029)
    hand(parts[-1], (0, 5, 0), (0, 0, 0), .9, corpse(3), 4)
    return m


def worn_(i):
    return lambda j, n: corpse(i + 3 * j, .3)


# ---------------------------------------------------------------- beasts

def calf(b, at, turn, i, kind):
    """It drinks. It has never stood on the ground."""
    q = b.child('calf', at, turn).anim('sway', 'z', 9, .043, i).anim('sway', 'x', 7, .037, i * 1.3)
    skin = pelt(HERD_[kind], i, .4)
    q.box(-2.5, 3, -2.5, 5, 9, 5, skin).box(-2, -1, -2, 4, 5, 4, pelt(HERD_[kind], i + 2, .2)).box(-1.5, -2.5, -1.5, 3, 3, 3, meat(CLOT))
    for x in SIDES:
        for k in (4.5, 10.5):
            l = q.child('leg', (x * 2, k, -1), (28 if k > 6 else -24, 0, x * -16)).anim('sway', 'x', 15, .061, i + k + x)
            l.box(-.8, 0, -.8, 2, 6, 2, skin).box(-.8, 6, -.8, 2, 1, 2, solid(HOOF_))


from apex import HERD as HERD_, HOOF as HOOF_, WOOL, beast, leg  # noqa: E402


def mother():
    """Beasts. One animal that all of them are the inside of. It does not hunt: it feeds, and what it feeds hunts."""
    m = Model('beasts', seed=822)
    b = m.root('body', (0, -18, 0)).anim('sway', 'z', 1.7, .025).anim('walk', 'z', 2.0, .3331).anim('walk', 'py', .9, .6662)

    # ---- the trunk: high at the shoulders, open along the back
    Z = np.linspace(-26, 30, 7)
    W = (22, 28, 31, 32, 30, 25, 18)
    H = (22, 25, 27, 28, 26, 22, 16)
    for i, z in enumerate(Z):
        q = b.child('trunk', (0, 1.5 * abs(i - 2.5) - 2, z), (0, 0, 2 * (i % 2) - 1)).anim('pulse', 'x', .012, .07, -i * .6)
        s = pelt(HERD_[(0, 0, 3, 1, 1, 0, 3)[i]], 40 + i, .16)
        q.mid(W[i], H[i] - 7, 11, s).mid(W[i] - 6, H[i], 11, s).mid(W[i] - 3, H[i] - 3, 10, s)
        if 0 < i < 6:  # the wound along the back
            q.box(-7, -H[i] / 2 - .4, -5.5, 14, 2, 11, gullet(i))

    # ---- the heart lies in the open back, as in a boat, and the ribs stand round it
    core(b, (0, -19, 2), 11.5)
    for i in range(7):
        z = -17 + 6.6 * i
        k = np.sin(PI * (i + .8) / 7.6)
        for x in SIDES:
            P = curve([V(x * 9, -11, z), V(x * (13 + 4 * k), -19 - 4 * k, z - 1), V(x * (12 + 2 * k), -28 - 8 * k, z), V(x * (4 + 2 * k), -33 - 10 * k, z + 3)], 5)
            limb(b, 'rib', P, [3.2, 2.9, 2.5, 2.1, 1.6], bones(.3), joint=meat(MEAT), hinge=[('sway', 'z', x * 2.2, .031, -i * .5), ('aggro', 'z', x * 9), ('attack', 'z', x * 6)])

    # ---- what it feeds with
    for i in range(5):
        for x in SIDES:
            z = -17 + 9 * i + x * 1.5
            r = 5.2 - .5 * abs(i - 2)
            q = b.child('udder', (x * 7.4, 13, z)).anim('sway', 'z', 4, .037, i + x).anim('walk', 'x', 7, .6662, i)
            egg_(q, (0, 2.5, 0), r, i * 2 + (x > 0))
            t = q.child('teat', (0, 2.5 + r, 0))
            t.mid(3, 5, 3, meat(CLOT), 0, (0, 1.5, 0))
            if (i + (x > 0)) % 2 == 0:
                calf(t, (0, 5, 0), (0, 40 * i + 20 * x, 6 * x), i * 2 + (x > 0), (i + (x > 0)) % 4)

    # ---- it walks on all the legs it ever had
    for i in range(8):
        for x in SIDES:
            z = -27 + 8 * i + (x > 0) * 3
            kind = (i * 3 + (x > 0)) % 4
            hip, knee, foot = V(x * (13 - .3 * abs(i - 3.5)), 1, z), V(x * (20 + 2.4 * (i % 2)), 18, z - 3), V(x * (18 + 3 * (i % 2)), 41.2, z + 1)
            ph = i * 1.05 + (PI if x > 0 else 0)
            parts = limb(b, 'leg', [hip, knee, foot], [7.2, 4.4], pelted(kind, i), joint=pelt(HERD_[kind], i, .3), hinge=[('walk', 'x', 20, .6662, ph), ('step', 'z', -x * 5, .3331, ph / 2)])
            L = np.linalg.norm(foot - knee)
            parts[-1].child('hoof', (0, L - 2, 0)).mid(6, 4, 6, lambda f: f.fill(HOOF_, bias=np.where(f.j == 0, .2, 0) + .1 * f.noise(f.P, 2, 4)))

    # ---- the front: heads like the petals of a flower, round the way in
    f = b.child('neck', (0, -3, -30)).anim('look', 'x', .35).anim('sway', 'y', 3, .031)
    f.mid(17, 19, 9, meat(fat=.1)).mid(20, 14, 7, meat(DARK, bias=.06)).mid(12, 15, 1, gullet(9), 0, (0, 0, -4.7))
    for i in range(9):
        a = 2 * PI * i / 9
        spike(f, (np.sin(a) * 5.4, -np.cos(a) * 6.6, -4.6), (-np.sin(a) * .7, np.cos(a) * .7, -.6), 5 + i % 3, 1.9, 0)
    for i in range(7):
        a = 2 * PI * (i + .5) / 7
        o = V(np.sin(a), -np.cos(a), 0)
        P = [o * 8 + V(0, 0, -1), o * 15 + V(0, 0, -6), o * 17 + V(0, 0, -13)]
        parts = limb(f, 'stem', P, [7, 6], pelted((i * 3) % 4, i + 9), joint=meat(MEAT), sway=2.5, speed=.035, phase=i, hinge=[('attack', 'x', 14 * o[1]), ('attack', 'y', -14 * o[0])])
        e = parts[-1].child('nape', (0, np.linalg.norm(P[2] - P[1]), 0), to_euler(np.linalg.inv(parts[-1].world()[:3, :3])))
        beast(e, (0, 0, 0), (o[0] * .7, o[1] * .55, -1), 8.5, i, (i * 3) % 4)
    # ---- a tail of tails
    for i in range(5):
        tentacle(b, ((i - 2) * 3, -4 + abs(i - 2) * 2, 35), ((i - 2) * .3, .2, 1), 6, 5, 3, 1.2, (-13, (i - 2) * 3), 8, i, pelt(HERD_[i % 4], i, .3), None, .045)
    return m


def pelted(kind, i):
    return lambda j, n: pelt(HERD_[kind], i, .34) if j == 0 else pelt(HERD_[kind], i + 1, .12)


# ---------------------------------------------------------------- wings

def chick(b, at, to, i):
    """A beak that asks for food, on a neck without feathers."""
    q = tentacle(b, at, to, 3, 5, 2.6, 2.0, (8, 6 * (i % 3 - 1)), 7, i, flesh(base=MEAT), None, .06)
    h = q[-1].child('head', (0, 5, 0)).anim('sway', 'x', 9, .071, i)
    h.mid(5, 5, 5, flesh(base=MEAT), 0, (0, 1.5, 0))
    for x in SIDES:
        k = h.child('beak', (0, 3, x * 1.4), (x * 24, 0, 0)).anim('sway', 'x', x * 15, .083, i * 1.7).anim('aggro', 'x', x * 14)
        k.box(-2, 0, -1, 4, 5, 2, bone(.2, 1, .2)).box(-1, 5, -.5, 2, 2, 1, bone(.8, 1, 0))
        h.child('blind', (x * 2.5, 1.5, 0)).box(-.5, -1, -1, 1, 2, 2, solid(HOLE))
    h.mid(3, 1, 3, solid(CLOT, .1), 0, (0, 4.2, 0))


def pinion(b, side, at, turn, L, n, i, beat, fold=0):
    """A wing: an arm, and along it long feathers that grow longer to the outside."""
    w = b.child('wing', at, turn)
    for a in beat:
        w.anim(*a)
    pts = curve([V(0, 0, 0), V(side * L * .30, -L * .10, 1), V(side * L * .62, -L * (.02 - .1 * fold), 2), V(side * L, L * (.16 + .2 * fold), 1)], n)
    parts = limb(w, 'arm', pts, [6.0 - 3.6 * j / n for j in range(n)], lambda j, k: meat(MEAT) if j % 3 == 0 else bone(.1, .9, .4), joint=meat(DARK), sway=1.6, speed=.041, phase=i)
    for j in range(1, n + 1):
        t = j / n
        l = np.linalg.norm(pts[j] - pts[j - 1])
        down = np.linalg.inv(parts[j].world()[:3, :3]) @ w.world()[:3, :3]
        for k in range(2):  # two rows, the long ones behind
            f = L * (.30 + .34 * t) if k else L * (.17 + .14 * t)
            q = parts[j].child('plume', (0, l * .5, 0), to_euler(down @ euler(3 + 4 * k, 0, -side * (8 + 26 * t)))).anim('sway', 'x', 4, .05, i + j * .7 + k)
            for s in (-1, 1):
                q.child('plume', (s * l * .27, 0, k * .9 - .5), (0, 0, side * s * -3)).box(-l * .27 - .8, -.6, 0, int(round(l * .54 + 1.6)), int(round(f)), 0, feathered(i * 9 + j * 2 + s + k))
    return parts


def nest():
    """Wings. A nest that never came down again. Two wings hide what it is, two hide where it stands, and with two it flies."""
    m = Model('wings', seed=823)
    b = m.root('body', (0, -22, 0)).anim('sway', 'py', 2.2, .039).anim('sway', 'z', 2.2, .023).anim('sway', 'x', 1.6, .029, 1)

    # ---- the bowl: woven of long bones
    rng = np.random.default_rng(5)
    for r in range(4):
        n = 11
        R, y = (9.5, 14.0, 17.0, 18.6)[r], (15, 11, 6, 1)[r]
        for i in range(n):
            a = 2 * PI * (i + .5 * (r % 2)) / n
            c = a + 2 * PI / n * 1.35
            p, q = V(np.sin(a) * R, y + rng.uniform(-1, 1), -np.cos(a) * R), V(np.sin(c) * (R + 1.2), y - rng.uniform(1, 3.4), -np.cos(c) * (R + 1.2))
            mid = (p + q) / 2 * V(1.09, 1, 1.09)
            limb(b, 'twig', [p, mid, q], [2.4, 2.0], bones(.12 if (i + r) % 3 else .4))
    b.child('bed', (0, 9, 0)).mid(24, 5, 24, meat(DARK, bias=.05)).mid(29, 4, 20, pall(3, False)).mid(20, 4, 29, pall(4, False)).mid(17, 9, 17, meat(DARK, bias=.05), 0, (0, 3, 0))
    for i in range(9):  # those who did not fly away
        a = 2 * PI * (i + .5) / 9
        if abs(np.sin(a / 2)) > .32:
            chick(b, (np.sin(a) * 14.5, 3, -np.cos(a) * 14.5), (np.sin(a) * .5, -1, -np.cos(a) * .5), i)
    core(b, (0, -6, 0), 12.5)

    # ---- six wings
    slow = lambda x, k: [('sway', 'z', x * 13, .067, k), ('sway', 'x', 3, .067, k + 1.2), ('attack', 'z', x * 26)]
    for x in SIDES:
        pinion(b, x, (x * 9, -9, 7), (6, x * 14, x * -10), 62, 8, 1, slow(x, 0))
        pinion(b, x, (x * 5, -17, 6), (-6, x * 24, x * -63), 44, 6, 20, [('sway', 'z', x * 4, .067, 1.4), ('aggro', 'z', x * 12)])
        pinion(b, x, (x * 11, 3, -4), (-10, x * -38, x * 50), 40, 6, 40, [('sway', 'z', x * 4, .067, 2.6), ('attack', 'z', x * -20), ('aggro', 'y', x * 16)], 1)

    # ---- below it: the feet of all of them, that hold on to nothing
    for i in range(9):
        a = 2 * PI * i / 9
        o = V(np.sin(a), 0, -np.cos(a))
        k = 1 + .22 * ((i * 4) % 3)
        parts = limb(b, 'leg', [o * 7 + V(0, 15, 0), o * 10 * k + V(0, 24, 1), o * 6 * k + V(0, 22 + 13 * k, 0)], [2.8, 1.7], lambda j, n: feathered(j) if j == 0 else bone(.2, .9, .35), joint=meat(DARK), sway=5, speed=.043, phase=i * 1.2)
        e = np.linalg.norm(o * 6 * k + V(0, 22 + 13 * k, 0) - o * 10 * k - V(0, 24, 1))
        for j in range(4):
            claw(parts[-1], (0, e - .5, 0), (np.sin(j * PI / 2 + .6) * .8, 1, np.cos(j * PI / 2 + .6) * .8), 5.4, 1.5, 22, attack=-14)
    for i in range(3):  # and what it brings home
        a = 2 * PI * (i + .2) / 3
        q = b.child('cord', (np.sin(a) * 9, 13, -np.cos(a) * 9)).anim('sway', 'x', 7, .037, i * 2).anim('sway', 'z', 6, .029, i)
        tentacle(q, (0, 0, 0), (0, 1, 0), 4, 4 + i, 1.8, 1.2, (2, 0), 3, i, vessel(CLOT))
        d = q.child('caught', (0, 15 + 4 * i, 0), (6, i * 70, 0))
        d.box(-3, 0, -2, 6, 9, 4, wrapped(i)).box(-2.5, 9, -1.5, 5, 9, 3, wrapped(i + 1), -.1).box(-2.5, -5, -2.5, 5, 5, 5, wrapped(i + 2), -.1)
    return m


# ---------------------------------------------------------------- water

SHELL = Mat('#141b1c #273433 #41524e #64776f #8e9d91 #bcc4b3', base=.5, noise=.16)
NACRE = Mat('#4b3c4a #7a6675 #a8949c #ccbcbb #e6dcd2 #f8f3e8', base=.6, noise=.10)


def shell(i=0):
    """The outside: ridges that grew year by year, with what settled on them."""
    def paint(f):
        f.fill(SHELL, bias=.13 * np.sin(f.j * .9 + .8 * f.noise(f.P, 7, 800 + i)) + .08 * f.noise(f.P, 4, 805 + i) + np.where((f.i == 0) | (f.i == f.w - 1), -.16, 0))
        f.fill(DROWN_, f.noise(f.P, 4, 810 + i) > .62, .05)
        f.fill(SLIME_, f.noise(f.P, 6, 815 + i) > .58, -.02)
        f.fill(CLOT, np.abs(f.noise(f.P, 9, 820 + i)) < .03)
    return paint


def nacre(i=0):
    def paint(f):
        f.fill(NACRE, bias=.10 * np.sin(f.j * .5 + 2 * f.noise(f.P, 9, 825 + i)))
        f.fill(LIPS, f.noise(f.P, 6, 830 + i) > .5, .12)
        f.fill(CLOT, np.abs(f.noise(f.P, 8, 835 + i)) < .04)
    return paint


from apex import DROWN as DROWN_, SLIME as SLIME_, membrane, villager  # noqa: E402


def pearl():
    """Water. A shell so old that it has forgotten the sea. What it closes round becomes smooth, and then it becomes part of the pearl."""
    m = Model('water', seed=824)
    b = m.root('body', (0, 6, 0)).anim('sway', 'z', 1.2, .023).anim('walk', 'z', 1.8, .3331).anim('walk', 'py', .8, .6662)
    HINGE = V(0, 0, 25)
    n = 11

    def valve(top):
        s = -1 if top else 1
        v = b.child('valve', HINGE, (0, 0, 0) if not top else (-47, 0, 0))
        if top:
            v.anim('sway', 'x', 3.4, .037).anim('attack', 'x', 44).anim('aggro', 'x', -11)
        for i in range(n):
            a = (i - (n - 1) / 2) / ((n - 1) / 2) * 74
            L = 48 - 13 * (abs(a) / 74) ** 2
            r = v.child('ridge', (0, 0, 0), (0, -a, 0))
            for k in range(4):  # the ridge bows outwards and comes back at the edge
                z0, z1 = L * k / 4, L * (k + 1) / 4
                h0, h1 = 15 * np.sin(PI * (.10 + .80 * k / 4)) - 4, 15 * np.sin(PI * (.10 + .80 * (k + 1) / 4)) - 4
                w = max(4, 2 * z1 * np.tan(np.radians(74 / (n - 1))) * 1.06)
                p = r.child('plate', (0, s * h0, -z0), (s * np.degrees(np.arctan2(h1 - h0, z1 - z0)), 0, 0))
                d = int(round(np.hypot(h1 - h0, z1 - z0) + 1))
                up = 3 if i % 2 else 2
                p.box(-w / 2, 0 if not top else -up, -d, int(round(w)), up, d, shell(i + 20 * top))
                p.box(-w / 2, -1 if not top else 0, -d, int(round(w)), 1, d, nacre(i + 20 * top))
            e = r.child('rim', (0, s * (15 * np.sin(PI * .9) - 4), -L))
            for k in range(3):  # teeth where the halves meet, turned towards each other
                spike(e, ((k - 1) * w * .32, 0, .6), ((k - 1) * .1, -s, -.25), (7, 10, 6)[(k + i) % 3], 2.4, 0)
        return v

    low, high = valve(False), valve(True)

    # ---- the soft part, with eyes along its edge as such animals have them
    for i in range(16):
        a = np.radians(-108 + 216 * i / 15)
        o = V(np.sin(a), 0, -np.cos(a))
        at = V(0, 1, 4) + o * V(25, 0, 24)
        q = b.child('mantle', at, (0, -np.degrees(a), 0)).anim('sway', 'x', 7, .047, i * .8)
        q.mid(12, 5, 11, meat(CLOT if i % 2 else MEAT, bias=.08), 0, (0, 1, 3)).mid(11, 3, 7, solid_(LIPS), 0, (0, -1.5, -2))
        for k in range(2):
            t = tentacle(q, ((k - .5) * 6, -2, -4), ((k - .5) * .3, -.8, -1), 3, 3, 2, 1.5, (12, 0), 11, i + k * .6, vessel(MEAT), None, .06)
            if (i + k) % 2 == 0:
                eye(t[-1].child('tip', (0, 3.6, 0)), (0, 0, 0), (0, .9, -.5), 3 if k else 4, AMBER)
    b.child('floor', (0, 3, 2)).mid(40, 5, 36, meat(fat=.12)).mid(30, 6, 44, meat(DARK, bias=.05))

    # ---- the pearl
    c = core(b, (0, -11, 3), 12)
    for i, (x, y, z, r) in enumerate(((-10, 8, -9, 4), (11, 9, -7, 3), (-14, 7, 3, 3.4), (13, 6, 6, 4.4), (4, 11, -13, 2.6))):  # smaller ones: heads, already half smooth
        q = c.child('small', (x, y, z), (12 * i, 50 * i, 0))
        s = int(round(r * 2))
        q.mid(s, s, s - 2, nacre(i)).mid(s - 2, s, s, nacre(i + 3)).mid(s, s - 2, s, nacre(i + 5))
        for y_ in SIDES:
            q.child('eye', (y_ * r * .45, -r * .2, -r)).box(-1, -1, -.3, 2, 2, 1, solid_(HOLE))
        q.child('mouth', (0, r * .5, -r)).box(-1, 0, -.3, 2, 2, 1, solid_(HOLE))

    # ---- on the back: a reef of hands
    rng = np.random.default_rng(6)
    for i in range(15):
        a, r = np.radians(rng.uniform(-60, 60)), rng.uniform(15, 40)
        at = V(np.sin(a) * r, -11 - 3 * np.sin(PI * r / 48), -np.cos(a) * r)
        d = unit(V(rng.uniform(-.5, .5), -1, rng.uniform(-.3, .6)))
        L = rng.uniform(6, 13)
        if i % 3:
            parts = limb(high, 'coral', [at, at + d * L * .5 + V(1.5, 0, 0), at + d * L], [3, 2.4], drownedlimb(i), sway=3, speed=.037, phase=i)
            hand(parts[-1], (0, L * .5 - .5, 0), (0, 40 * i, 0), .85, drowned(i), 6 + 5 * (i % 4))
        else:
            for k in range(3):
                spike(high, at + V(k * 1.6 - 1.6, 0, k % 2), d + V((k - 1) * .4, 0, .2 * (k % 2)), L * (.6 + .2 * k), 2.2, 6)
            high.child('barnacle', at).mid(5, 4, 5, shell(i + 50)).mid(3, 5, 3, solid_(HOLE))

    # ---- the foot: the drowned, who carry it over the land
    for i in range(12):
        a = 2 * PI * (i + .5) / 12
        o = V(np.sin(a), 0, -np.cos(a))
        far = 1 + .14 * (i % 2)
        hip, elbow, wrist = o * V(20, 0, 19) + V(0, 7, 2), o * 34 * far + V(0, 1 - 3 * (i % 2), 2), o * 36 * far + V(0, 17.2, 2)
        x = 1 if o[0] > 0 else -1
        ph = PI * (i % 2) + i * .6
        parts = limb(b, 'leg', [hip, elbow, wrist], [4.8, 3.6], drownedlimb(i), joint=drowned(i, .4), hinge=[('walk', 'y', 13, .6662, ph), ('step', 'z', -x * 10, .3331, ph / 2)])
        w = wrist - elbow
        hand(parts[-1], (0, np.linalg.norm(w) - .6, 0), to_euler(euler(*aim(w)).T @ frame_matrix(o * .98 + V(0, .2, 0), np.cross(o, V(0, 1, 0)))), 1.5, drowned(i + 1), 6, flat=True)
    # ---- weed, that drags behind
    for i in range(7):
        q = b.child('weed', ((i - 3) * 6, 6, 27 - abs(i - 3)), (24, (3 - i) * -7, 0)).anim('sway', 'x', 6, .041, i).anim('walk', 'x', 7, .3331, i)
        q.box(-3, 0, 0, 6, 17 + 3 * (i % 2), 0, membrane(SLIME_, .3))
    return m


def drownedlimb(i):
    return lambda j, n: drowned(i + 3 * j)


def solid_(mat, bias=.0):
    return lambda f: f.fill(mat, bias=bias + .06 * f.noise(f.P, 4, 3))


# ---------------------------------------------------------------- nether

GILT = Mat('#3d2408 #6f4710 #a8741c #d9a634 #f6d96a', base=.55, noise=.16)


def throne():
    """The Nether. They made it a king, because it burnt longer than the others. It has not stood up since."""
    m = Model('nether', seed=825)
    b = m.root('body', (0, 2, 0)).anim('sway', 'z', 1.2, .023).anim('walk', 'z', 2.0, .3331).anim('walk', 'py', 1.0, .6662)

    # ---- the steps: black stone, and in the cracks what is under it
    for i, (w, h, d, y) in enumerate(((46, 7, 48, 4), (40, 7, 42, -2), (34, 6, 36, -8))):
        b.child('step', (0, y, 1), (0, (i % 2) * 3 - 1, 0)).mid(w, h, d, char(200 + i, .022 + .02 * (i == 0)))
        for x in SIDES:
            for z in SIDES:
                b.child('stud', (x * (w / 2 - 3), y - h / 2, 1 + z * (d / 2 - 3))).mid(5, 2, 5, solid_(GILT, -.05 * i))
    for i in range(17):  # those who brought gifts
        a = np.radians(-80 + 160 * i / 16)
        r = 25 + 3 * (i % 2)
        s = 6 + (i * 5) % 3
        cinder(b, (np.sin(a) * r, 1.6 - 5 * (i % 3 == 0), -np.cos(a) * r + 1), (np.sin(a) + .2 * (i % 3 - 1), -.2 + .2 * (i % 2), -np.cos(a)), s, i, i % 3 != 1)

    # ---- the seat
    s = b.child('seat', (0, -11, 6))
    s.box(-13, -13, -10, 26, 13, 22, char(210, .012)).box(-14, -15, -11, 28, 3, 23, pall(41, False))
    for x in SIDES:
        s.box(x * 15 - 3.5, -25, -11, 7, 25, 21, char(212 + x, .012))
        limb(s, 'arm', [(x * 15, -26, 10), (x * 15.4, -27, -4), (x * 15, -25, -14)], [6, 5.4], burntlimb(5), joint=solid_(GILT))
        cinder(s, (x * 15, -22.5, -15), (x * .15, .1, -1), 8, 9 + x)
    # the back: ribs of something that was larger than all of them, spread like a fan, with fire behind
    s.child('back', (0, -14, 11), (-5, 0, 0)).box(-13, -34, 0, 26, 36, 4, char(214, .03)).box(-10, -31, -.6, 20, 29, 1, coals(31))
    for i in range(11):
        t = (i - 5) / 5
        P = curve([V(t * 9, -14, 13), V(t * 18, -38, 15), V(t * (24 + 6 * abs(t)), -62 + 20 * t * t, 13), V(t * 30, -74 + 27 * t * t, 7)], 5)
        parts = limb(s, 'fan', P, [4.6, 4, 3.4, 2.7, 1.7], burntlimb(i), joint=char(220 + i, .03), sway=1.0, speed=.027, phase=i * .6, hinge=[('aggro', 'x', 4), ('attack', 'x', 5)])
        if i % 2 == 0:
            parts[3].child('band', (0, 3, 0)).mid(6, 2, 6, solid_(GILT))
            q = parts[4].child('chain', (0, 2, -1.5), to_euler(np.linalg.inv(parts[4].world()[:3, :3]))).anim('sway', 'x', 8, .047, i).anim('sway', 'z', 7, .039, i * 2)
            for k in range(3):
                q.child('link', (0, 3 * k, 0), (0, 90 * (k % 2), 0)).box(-1, 0, -.5, 2, 3, 1, solid_(GILT, -.05 * k))
            cinder(q, (0, 15, 0), (0, 0, -1), 5, i, True)

    # ---- the king: very thin, very tall, and where the head should be there is the heart
    k = s.child('king', (0, -15, 0)).anim('sway', 'x', 1.8, .025).anim('sway', 'z', 1.4, .019, 1)
    k.box(-7, -7, -5, 14, 7, 10, char(230, .02)).box(-5, -14, -3.5, 10, 8, 7, char(231, .05))
    t = k.child('chest', (0, -14, 0), (5, 0, 0)).anim('pulse', 'x', .015, .07)
    t.box(-9, -13, -4, 18, 8, 8, char(232, .02)).box(-11, -16, -3.5, 22, 5, 7, burntbone(233)).mid(9, 12, 5, coals(33), 0, (0, -5, 0))
    for i in range(5):
        for x in SIDES:
            limb(t, 'rib', [(x * 2, -12 + 2.8 * i, 3), (x * (9 - .6 * i), -11.4 + 2.8 * i, 0), (x * 1.4, -9.6 + 2.8 * i, -6)], [1.9, 1.5], burntlimb(i + 3), hinge=[('attack', 'y', x * -16)])
    h = core(t, (0, -27, 0), 10.5, fat=.04)
    for i in range(9):  # the crown went in from above, and it will not come off
        a = 2 * PI * i / 9
        o = V(np.sin(a), 0, -np.cos(a))
        q = h.child('crown', o * 8.6 + V(0, -7.4, 0), (0, -np.degrees(a), 0)).child('crown', (0, 0, 0), (13, 0, 0))
        q.box(-3.4, -4, -1, 7, 5, 2, solid_(GILT, -.03)).box(-1.5, -10 - 3 * (i % 2 == 0), -1, 3, 8 + 3 * (i % 2 == 0), 2, solid_(GILT, .04)).box(-1, -2.4, -1.5, 2, 2, 1, solid_(CLOT if i % 2 else FIRE, .1))
        spike(q, (0, 1, 0), (0, 1, .8), 4.6, 1.6, 0)
    # his robe burns at the edge, and never burns down
    for i in range(7):
        x = (i - 3) * 4.2
        q = k.child('robe', (x, -3, -5 - .3 * (3 - abs(i - 3))), (-24 + 2 * abs(i - 3), 0, 0)).anim('sway', 'x', 2.5, .037, i)
        q = q.child('robe', (0, 0, 0)); q.box(-2.4, 0, 0, 5, 10, 1, ember(i))
        q.child('robe', (0, 9.6, 0), (26, 0, 0)).anim('sway', 'x', 5, .037, i - .6).box(-2.4, 0, 0, 5, 17 - abs(i - 3), 1, ember(i + 8, True))
    # arms: one rests, one holds the poker as a sceptre
    P = [V(-11, -28, 0), V(-24, -17, -3), V(-15.4, -14, -17)]
    parts = limb(k, 'arm', P, [4.4, 3.4], charlimb(240), joint=burntbone(241), hinge=[('sway', 'x', 2, .031), ('attack', 'x', -44), ('attack', 'z', 14)])
    hand(parts[-1], (0, np.linalg.norm(P[2] - P[1]) - .5, 0), (0, 90, 0), 1.6, burntbone(242), 13, attack=-14)
    P = [V(11, -28, 0), V(25, -19, -4), V(20, -22, -19)]
    parts = limb(k, 'arm', P, [4.4, 3.4], charlimb(244), joint=burntbone(245), hinge=[('sway', 'x', 2, .031, 2), ('attack', 'x', -36), ('aggro', 'x', -8)])
    g = hand(parts[-1], (0, np.linalg.norm(P[2] - P[1]) - .5, 0), (0, -90, 0), 1.6, burntbone(246), 32)
    r = g.child('sceptre', (0, 5, -1.5), to_euler(np.linalg.inv(g.world()[:3, :3]) @ euler(4, 0, -5)))
    r.box(-1.5, -33, -1.5, 3, 62, 3, burntbone(247)).mid(5, 3, 5, solid_(GILT), 0, (0, -20, 0)).mid(5, 3, 5, solid_(GILT), 0, (0, 10, 0))
    cinder(r, (0, -31, 0), (0, 0, -1), 9, 3)
    for x in SIDES:
        horn(r, (x * 4, -38, 0), (x, -.5, 0), 9, 2.6, 0, 3, x * -18)

    # ---- under it they still carry
    for i in range(10):
        x, z = (1 if i % 2 else -1), -20 + 10.4 * (i // 2)
        hip, elbow, wrist = V(x * 17, 6, z), V(x * (30 + 2 * (i // 2 % 2)), 3, z * 1.12), V(x * (28 + 3 * (i // 2 % 2)), 17.6, z * 1.2 - 2)
        ph = PI * ((i // 2 + i) % 2) + i * .4
        parts = limb(b, 'leg', [hip, elbow, wrist], [7.4, 6], charlimb(250 + i), joint=char(262, .05), hinge=[('walk', 'y', 12, .6662, ph), ('step', 'z', -x * 9, .3331, ph / 2)])
        f = parts[-1].child('fist', (0, np.linalg.norm(wrist - elbow) - 2, 0))
        f.mid(8, 7, 9, char(270 + i, .02))
        for q in range(3):
            f.child('knuckle', (-2.6 + 2.6 * q, 3, -3.6)).mid(2, 4, 3, burntbone(280 + q))
    return m


def ember(i, hem=False):
    def paint(f):
        f.fill(PALL, bias=-.16 + .12 * np.sin(f.i * 1.4 + i))
        f.fill(CHAR_, f.noise(f.P, 5, 840 + i) > .15)
        if hem:
            n = f.j + 3 * f.noise(f.P, 2.4, 850 + i)
            f.fill(CLOT, n > f.h - 6, .1)
            f.fill(FIRE, n > f.h - 4, -.15)
            f.rgba[n > f.h - 1.4] = 0
    return paint


from apex import CHAR as CHAR_  # noqa: E402


def burntlimb(i):
    return lambda j, n: burntbone(300 + i + j)


def charlimb(i):
    return lambda j, n: char(i + j, .012)


# ---------------------------------------------------------------- things

def belfry():
    """Golems, slimes and all the rest. A bell tower. When it rings, everybody in the village looks up, and then they come."""
    m = Model('things', seed=826)
    b = m.root('body', (0, 0, 0)).anim('sway', 'z', 1.0, .021).anim('sway', 'x', .8, .017, 1).anim('walk', 'z', 2.0, .3331)
    W = 15

    # ---- the shaft, in three lengths that do not stand quite straight on each other
    base = b.child('shaft', (0, 0, 0))
    base.box(-W - 4, -6, -W - 4, 2 * W + 8, 9, 2 * W + 8, cobbles(40)).box(-W - 1, -30, -W - 1, 2 * W + 2, 25, 2 * W + 2, cobbles(41))
    mid = base.child('shaft', (0, -30, 0), (1.5, 5, -2)).anim('sway', 'z', .9, .025, 1)
    mid.box(-W, -27, -W, 2 * W, 28, 2 * W, cobbles(42, .22)).box(-W - 2, -3, -W - 2, 2 * W + 4, 3, 2 * W + 4, log(41))
    loft = mid.child('shaft', (0, -27, 0), (-1, -7, 4)).anim('sway', 'z', 1.2, .029, 2)
    loft.box(-W - 3, -4, -W - 3, 2 * W + 6, 5, 2 * W + 6, planks(42, .3))
    for x in SIDES:
        for z in SIDES:
            base.child('buttress', (x * (W + 1), -5, z * (W + 1)), (z * -4, 0, x * 4)).box(-3, -22, -3, 6, 25, 6, cobbles(44 + x + z))
            loft.box(x * (W - 1) - 2.5, -31, z * (W - 1) - 2.5, 5, 28, 5, log(45 + x + 2 * z))
    # a spine climbs up on the outside, where there was a stair
    P = [V(np.sin(t) * (W + 5.4), -4 - 7.4 * i * .62, -np.cos(t) * (W + 5.4)) * V(1.02, 1, 1.02) for i, t in enumerate(np.linspace(.9, .9 + 2 * PI * 1.05, 12))]
    parts = limb(b, 'stair', P, [5, 5, 4.8, 4.6, 4.4, 4.2, 4, 3.8, 3.6, 3.4, 3.2], bones(.2), joint=meat(MEAT))
    for j in range(1, 12):
        for x in SIDES:
            spike(parts[j], (x * 1.6, 4, 0), (x, .2, .2), 6 - .2 * j, 1.7, 8)

    # ---- the roof
    r = loft.child('roof', (0, -30, 0), (0, 0, -3)).anim('sway', 'z', 1.1, .031).anim('attack', 'x', 4)
    for i in range(7):
        w = W + 7 - 3.1 * i
        r.mid(int(2 * w), 5, int(2 * w), shingles(40 + i), 0, (0, -2 - 4.6 * i, 0))
    for i in range(4):
        a = i * PI / 2 + PI / 4
        spike(r, (np.sin(a) * 28, -1, np.cos(a) * 28), (np.sin(a), -.5, np.cos(a)), 9, 2.6, 0)
    parts = limb(r, 'spire', [(0, -32, 0), (1, -40, 0), (0, -48, 1), (2, -55, 0)], [4, 3, 2], bones(.2), joint=meat(CLOT), sway=2, speed=.029)
    for i in range(12):  # what hangs from the eaves
        a = 2 * PI * i / 12
        x, z = np.clip(np.sin(a) * 27, -19, 19), np.clip(-np.cos(a) * 27, -19, 19)
        spike(r, (x, 0, z), (0, 1, 0), 5 + 2 * (i % 3), 1.8, 0)

    # ---- the bell: it swings, and with every swing it looks at somebody else
    y = loft.child('yoke', (0, -29, 0)).anim('sway', 'x', 13, .052).anim('sway', 'z', 4, .037).anim('attack', 'x', -38).anim('aggro', 'x', 8)
    y.box(-12, -2, -1.5, 24, 3, 3, log(50)).box(-1.5, 0, -1.5, 3, 5, 3, iron(70))
    for i in range(4):
        a = 2 * PI * (i + .5) / 4
        limb(y, 'sinew', [(np.sin(a) * 1.5, 0, np.cos(a) * 1.5), (np.sin(a) * 5, 4, np.cos(a) * 5), (np.sin(a) * 7, 9, np.cos(a) * 7)], [2, 2.2], lambda j, n: vessel(CLOT))
    core(y, (0, 12.5, 0), 9)
    for i in range(10):  # the rim of the bell went round it like a corset
        a = 2 * PI * i / 10
        if i == 0:
            continue
        q = y.child('rim', (np.sin(a) * 9.4, 16, -np.cos(a) * 9.4), (0, -np.degrees(a), 0)).child('rim', (0, 0, 0), (-16, 0, 0))
        q.box(-3.2, -5, -1, 6.4 // 1, 9, 2, solid_(GILT, -.10)).box(-3.6, 3.4, -1.5, 7, 3, 3, solid_(GILT, .02))
    t = tentacle(y, (0, 20, 0), (0, 1, 0), 3, 4, 3, 2.4, (0, 0), 6, 0, vessel(LIPS), None, .052)
    hand(t[-1], (0, 4, 0), (0, 0, 0), 1.2, corpse(3), 40)

    # ---- the way in
    d = base.child('doorway', (0, -5, -W - 1))
    d.box(-7, -20, -.6, 14, 20, 1, gullet(11))
    for x in SIDES:
        d.box(x * 8.5 - 2, -21, -2.4, 4, 21, 4, log(52 + x))
        for i in range(4):
            spike(d, (x * 7, -17 + 4.4 * i, -1.4), (-x, .06, -.3), 5 + 2 * (i % 2), 1.9)
    d.box(-11, -25, -2.8, 22, 5, 5, log(55))
    for i in range(5):
        spike(d, ((i - 2) * 3, -20, -1.4), (0, 1, -.25), 6 + 2 * (i * 2 % 3), 2, -5)
        spike(d, ((i - 2) * 3, -.2, -1.4), (0, -1, -.25), 4 + (i % 2), 1.9, 5)

    # ---- windows, and those who lean out of them
    window(mid, (0, -14, -W - .2), 0, 11, .5)
    for x in SIDES:
        window(mid, (x * (W + .2), -13, 2), x * -90, 12 + x, .2)
        window(base, (x * (W + 1.2), -18, -2), x * -90, 15 + x, .2)
    window(mid, (0, -14, W + .2), 180, 17, .1)
    for i in range(6):  # it was full when it closed the door
        a = 2 * PI * (i + .5) / 6
        o = V(np.sin(a), 0, -np.cos(a))
        at = V(np.clip(o[0] * 26, -17.6, 17.6), -3, np.clip(o[2] * 26, -17.6, 17.6))
        P = [at, at + o * 9 + V(0, 3, 0), at + o * 12 + V(0, 11, 0)]
        q = limb(loft, 'reach', P, [3.2, 2.6], worn_(i), hinge=[('sway', 'x', 6, .037, i), ('sway', 'z', 6, .029, i * 2)])
        hand(q[-1], (0, 8, 0), (0, 60 * i, 0), .95, corpse(i), 12)

    # ---- eight legs under it, and two arms of iron to put things in with
    for i in range(8):
        x, k = (1 if i % 2 else -1), i // 2
        z = -15 + 10 * k
        hip, knee, shin, foot = V(x * 14, 0, z), V(x * (36 + 2 * (k % 2)), -20 - 5 * (k % 2), z * 1.8), V(x * (46 + 2 * (k % 2)), 4, z * 2.2), V(x * (45 + 4 * (k % 2)), 24, z * 2.5)
        ph = PI * ((k + i) % 2) + k * .5
        parts = limb(b, 'leg', [hip, knee, shin, foot], [8, 6.6, 4.4], plated_(i), joint=meat(MEAT), hinge=[('walk', 'y', 12, .6662, ph), ('step', 'z', -x * 9, .3331, ph / 2)])
        for j in range(3):
            spike(parts[2], (0, 2 + 6 * j, 3), (0, -.4, 1), 6 - j, 2, 5)
    for x in SIDES:
        A = [V(x * (W + 2), -24, -W + 2), V(x * 33, -14, -W - 13), V(x * 20, 3, -W - 25)]
        parts = limb(base, 'arm', A, [8.4, 7.6], plated_(60 + x), joint=meat(MEAT), hinge=[('sway', 'x', 3, .031, x), ('attack', 'x', -40), ('attack', 'y', x * 20), ('aggro', 'x', -12)])
        w = A[2] - A[1]
        palm = parts[-1].child('palm', (0, np.linalg.norm(w), 0))
        palm.mid(12, 9, 9, iron(80 + x))
        for i in range(4):
            f = palm.child('finger', ((i - 1.5) * 3.1, 4, -1), (16, 0, (1.5 - i) * 5)).anim('sway', 'x', 5, .041, i).anim('attack', 'x', 30)
            f.box(-1.4, 0, -1.4, 3, 7, 3, iron(84 + i)).child('finger', (0, 6.4, 0), (34, 0, 0)).box(-1.2, 0, -1.2, 2, 7, 2, bone(.1, 1, .3))
    return m


def plated_(i):
    return lambda j, n: iron(i * 3 + j) if j < n - 1 else bone(.0, 1, .3)


APEX['apex_people'].append(procession)
APEX['apex_beasts'].append(mother)
APEX['apex_wings'].append(nest)
APEX['apex_water'].append(pearl)
APEX['apex_nether'].append(throne)
APEX['apex_things'].append(belfry)
