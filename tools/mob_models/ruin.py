"""Stage 7: what comes when one of them has eaten enough. These are not animals any more. Each is a disaster: a giant, a flood of beasts,
a night that comes down, a sea that walks, a mountain, a village. They are drawn at half size and shown at double.
Everything stands on y = 24 and looks along -z."""
from lords import *  # noqa: F401,F403
from lords import CHAR_, CLOT, DARK, DROWN_, GILT, HERD_, HOOF_, LIPS, MEAT, NACRE, PALL, SHELL, SLIME_, V, core, nacre, pall, pelted, solid_, worn_  # noqa: F401
from apex import APEX, AMBER, HOLE, PLUME, ROBE, SCALES, WOOL, burntbone, char, cinder, coals, cobbles, corpse, drowned, face, feathered, frame_matrix, gullet, gum, hand, iron, log, pelt, planks, scaled, shingles, singer, skinveil, window, wrapped, beast, bone, bones, limb, membrane, spike, tentacle, eye, fang_row, horn, claw  # noqa: F401
from hive import BALL, lids, lobe, meat, stare, vessel
from anatomy import curve, unit
from flesh import look
from items import FIRE
from rig import Model, aim, euler, to_euler
from voxel import Mat
import numpy as np

PI = np.pi
SIDES = (-1, 1)


def bust(b, at, rot, i, s=5, arms=True, skin=None):
    """Somebody who is stuck in it up to the chest."""
    skin = skin or corpse
    p = b.child('bust', at, rot).anim('sway', 'z', 7, .037, i * 1.7).anim('sway', 'x', 6, .043, i)
    p.box(-s * .7, -s * .9, -s * .4, int(round(s * 1.4)), int(round(s * 1.3)), max(2, int(round(s * .8))), skin(i, .3))
    h = p.child('head', (0, -s * .9, 0), (-14 + 9 * (i % 4), 17 * (i % 3 - 1), 8 * (i % 5 - 2))).anim('sway', 'x', 8, .051, i * 2.1).anim('attack', 'x', -16)
    h.box(-s / 2, -s, -s / 2, s, int(round(s * .9)), s, face(i))
    h.child('jaw', (0, -.4, s * .1), (22, 0, 0)).anim('sway', 'x', 9, .051, i).box(-s / 2 + .5, 0, -s * .6, s - 1, 1, int(round(s * .6)), skin(i + 1))
    h.box(-s / 2 + 1, -.3, -s * .3, s - 2, 2, 1, solid_(HOLE))
    if arms:
        for x in SIDES:
            q = p.child('arm', (x * s * .75, -s * .7, 0), (-52 - 17 * ((i + x) % 3), 0, x * (-14 - 11 * (i % 2)))).anim('sway', 'x', 13, .047, i * 1.3 + x)
            q.box(-.9, 0, -.9, 2, s, 2, skin(i + 2)).child('arm', (0, s, 0), (-34, 0, 0)).anim('sway', 'x', 11, .047, i * 1.3 + x - .7).box(-.8, 0, -.8, 2, s, 2, skin(i + 3))
    return p


# ---------------------------------------------------------------- people

def giant():
    """People. They have climbed on each other until together they were one again. It has no legs. There were not enough of them yet."""
    m = Model('people', seed=831)
    b = m.root('body', (0, -14, 10)).anim('sway', 'z', 2.2, .019).anim('sway', 'x', 1.4, .015, 1).anim('walk', 'z', 3.4, .1666).anim('walk', 'x', 2.6, .3331)

    # ---- the back, from the shoulders down to where it was never finished
    P = [V(0, -18, -8), V(0, -13, 6), V(0, -3, 19), V(0, 9, 31), V(0, 21, 41), V(0, 30, 52)]
    W = (50, 46, 38, 31, 27, 20)
    D = (27, 27, 24, 20, 16, 12)
    trunk = []
    for i in range(6):
        d = unit(P[min(i + 1, 5)] - P[max(i - 1, 0)])
        q = b.child('trunk', P[i], (np.degrees(np.arctan2(d[1], d[2])) * -1, 0, 0)).anim('pulse', 'x', .01, .05, -i * .5)
        q.mid(W[i], D[i] - 7, 17, corpse(i, .3)).mid(W[i] - 9, D[i], 17, corpse(i + 9, .2)).mid(W[i] - 5, D[i] - 3, 15, meat(DARK, bias=.05))
        q.child('spine', (0, -D[i] / 2, 0)).mid(7, 5, 15, bone(.1, .9, .3))
        spike(q, (0, -D[i] / 2 - 2, 0), (0, -1, .45), 9, 4, 0)
        trunk.append(q)
        for k in range(5):  # they lie in rows, as they were stacked
            x = (k - 2) / 2
            if abs(x) > .1:
                bust(q, (x * W[i] * .42, -D[i] / 2 + 3.4 * x * x, 5 - 9 * ((k + i) % 2)), (-38 + 20 * (k % 2), 180 * ((i + k) % 2) + 30 * x, 24 * x), i * 5 + k, 5)
    for i in range(6):  # ribs: whole people, bent
        for x in SIDES:
            z = -9 + 6.4 * i
            y = -11 + .055 * (z + 9) ** 2 * .5
            Q = curve([V(x * (20 - i), y - 4, z), V(x * (25 - 1.6 * i), y + 6, z - 3), V(x * (18 - 1.4 * i), y + 16, z - 8), V(x * 4, y + 19, z - 10)], 4)
            limb(b, 'rib', Q, [4.6, 4.2, 3.6, 3], worn_(i), joint=corpse(i + 4, .5), sway=.8, speed=.025)
    for i in range(9):  # below the waist: what drags behind
        x = (i - 4) / 4
        parts = tentacle(b, (x * 8, 30 + 2 * (i % 2), 54), (x * .8, .12, 1), 6, 6, 3.4 - abs(x), 1.6, (-3, x * -5), 5, i, (vessel(MEAT), corpse(i, .5), vessel(CLOT))[i % 3], None, .031)
        if i % 3 == 1:
            bust(parts[-1], (0, 7, 0), (180, 0, 0), i, 5)

    # ---- the arms it pulls itself with
    for x in SIDES:
        reach = 0 if x > 0 else 9
        A = [V(x * 25, -24, -8), V(x * 45, -12, -16 - reach), V(x * 38, 33, -31 - reach)]
        ph = PI * (x > 0)
        parts = limb(b, 'arm', A, [19, 15], lambda j, n: corpse(j + 30, .3), joint=corpse(33, .45), hinge=[('walk', 'x', 21, .3331, ph), ('step', 'z', -x * 9, .1666, ph / 2), ('sway', 'z', x * 1.4, .021), ('attack', 'x', -58), ('attack', 'z', -x * 13)])
        for j in (1, 2):
            L = np.linalg.norm(A[j] - A[j - 1])
            for k in range(6):
                a = 2 * PI * k / 6 + j
                r = (19, 15)[j - 1] * .46
                bust(parts[j], (np.sin(a) * r, L * (.2 + .13 * k), np.cos(a) * r), to_euler(frame_matrix(unit(V(-np.sin(a), .7, -np.cos(a))), np.cross(unit(V(-np.sin(a), .7, -np.cos(a))), V(np.sin(a), 0, np.cos(a))))), k + 6 * j, 5, k % 2 == 0)
            for k in range(3):  # sinews: rows of arms that hold the next one's wrist
                a = 2 * PI * k / 3 + .6 + j
                r = (19, 15)[j - 1] * .52
                limb(parts[j], 'hold', [V(np.sin(a) * r, 1, np.cos(a) * r), V(np.sin(a) * (r + 1.6), L * .5, np.cos(a) * (r + 1.6)), V(np.sin(a + .3) * r, L - 1, np.cos(a + .3) * r)], [3, 2.6], worn_(k))
        w = A[2] - A[1]
        o = unit(V(x * .12, 0, -1))
        h = parts[-1].child('palm', (0, np.linalg.norm(w) - 1, 0), to_euler(euler(*aim(w)).T @ frame_matrix(o, np.cross(o, V(0, 1, 0)))))
        h.mid(20, 17, 8, corpse(40, .3), 0, (0, 6, 0)).mid(16, 19, 9, corpse(41, .2), 0, (0, 6, 0))
        for k in range(5):  # each finger is one of them, stretched out
            t = (k - 2) / 2
            L = (12, 16, 18, 16, 11)[k]
            f = h.child('finger', (t * 9.4, 13 - 3 * t * t, 0), (4, 0, -t * 15)).anim('sway', 'x', 2.4, .031, k).anim('attack', 'x', -12)
            f.box(-2.5, 0, -2.5, 5, int(L * .62), 5, corpse(42 + k, .3))
            g = f.child('finger', (0, L * .58, 0), (9, 0, 0)).anim('sway', 'x', 3, .031, k - .6)
            g.box(-2, 0, -2, 4, int(L * .5), 4, corpse(47 + k)).box(-2.5, L * .46, -2.5, 5, 5, 5, face(k, False))
            for s in SIDES:
                g.box(s * 1.8 - .5, L * .46 + 4, -2, 1, 5, 1, bone(.2, 1, .3))

    # ---- the neck and the head
    N = curve([V(0, -26, -12), V(0, -34, -24), V(0, -33, -36)], 3)
    neck = limb(b, 'neck', N, [22, 20, 19], lambda j, n: corpse(60 + j, .3), joint=meat(DARK, bias=.05), sway=1.2, speed=.023, hinge=[('look', 'x', .25), ('attack', 'x', -9)])
    for j in (1, 2, 3):
        for x in SIDES:
            bust(neck[j], (x * 9, 5, 2), (-90, 0, x * 60), j * 2 + (x > 0) + 70, 5)
    h = neck[-1].child('head', (0, np.linalg.norm(N[3] - N[2]) - 2, 0), to_euler(np.linalg.inv(neck[-1].world()[:3, :3]) @ euler(7, 0, 0))).anim('look', 'x', .5).anim('sway', 'z', 2.4, .023)
    h.box(-15, -29, -17, 30, 25, 27, corpse(64, .16)).box(-13, -33, -14, 26, 5, 22, corpse(65, .3)).box(-17, -24, -10, 34, 14, 16, corpse(66, .3))
    h.box(-15.6, -25, -18.6, 31, 4, 5, corpse(67, .1))  # brow
    for x in SIDES:
        s = h.child('socket', (x * 7.6, -15, -16.4))
        s.mid(12, 10, 2, solid_(HOLE))
        for k in range(5):  # the eyes are those who look out
            a = 2 * PI * k / 5 + x
            q = s.child('peer', (np.sin(a) * 3.4, np.cos(a) * 2.8, -.6), (0, 0, 24 * (k - 2))).anim('look', 'x', .3).anim('sway', 'z', 6, .041, k)
            q.box(-2, -2, -1.6, 4, 4, 3, face(k + 5 + int(x)))
        eye(s, (0, 0, -2), (0, .04, -1), 4, AMBER)
        limb(h, 'cheek', [(x * 14, -12, -14), (x * 13.6, -4, -16), (x * 12.4, 8, -13)], [5, 4.4], worn_(9), hinge=[('attack', 'z', x * -4)])
        bust(h, (x * 16, -20, 2), (-20, 0, x * 74), 80 + int(x), 6)
    h.box(-2, -14, -17.6, 4, 6, 2, solid_(HOLE))
    h.box(-13, -5, -16, 26, 2, 22, gum(4))
    h.box(-12, -4, -8, 24, 16, 14, gullet(12))
    jaw = h.child('jaw', (0, 4, 4), (19, 0, 0)).anim('sway', 'x', 5, .029).anim('attack', 'x', 17).anim('aggro', 'x', 9)
    jaw.box(-14, 1, -20, 28, 8, 22, corpse(68, .22)).box(-12, 0, -19, 24, 2, 20, gullet(13))
    for i in range(9):  # its teeth stand in line, and hold hands
        t = (i - 4) / 4
        for up in (True, False):
            q = (h if up else jaw).child('tooth', (t * 11.4, -3.4 if up else 1.4, (-14.6 if up else -18) + 4.6 * t * t), (0, -26 * t, 0 if not up else 180)).anim('sway', 'z', 4, .043, i + 4 * up)
            q.box(-1.2, -7, -1, 2.4 // 1, 7, 2, corpse(i + 90, .1)).box(-1.5, -10, -1.5, 3, 3, 3, face(i + 20 * up))
            for x in SIDES:
                q.child('arm', (x * 1, -6.4, 0), (0, 0, x * -52)).box(-.5, 0, -.5, 1, 3, 1, corpse(i))
    for i in range(9):  # hair
        x = (i - 4) / 4
        h.child('hair', (x * 13, -31, 9 - 2 * abs(x)), (9, 0, x * -9)).anim('sway', 'x', 4, .031, i).box(-2.5, 0, 0, 5, 27 + 5 * (i * 2 % 3), 0, membrane(ROBE, .28))
    return m


# ---------------------------------------------------------------- beasts

def wave():
    """Beasts. The herd has forgotten that it is made of animals. It stands up like water, and it breaks like water."""
    m = Model('beasts', seed=832)
    b = m.root('body', (0, 24, 0))
    # the curl, seen from the side: (y, z) from the back to the lip
    C = [V(0, 0, 58), V(0, -10, 40), V(0, -30, 27), V(0, -56, 20), V(0, -80, 8), V(0, -90, -12), V(0, -84, -33), V(0, -66, -43)]
    C = curve(C, 9)
    n = 7
    columns = []
    for c in range(n):
        t = (c - (n - 1) / 2) / ((n - 1) / 2)
        k = 1 - .30 * t * t
        col = b.child('water', (t * 52, 0, 8 * t * t), (0, t * -13, 0)).anim('sway', 'pz', 3.2, .043, c * .95).anim('sway', 'py', 1.6, .043, c * .95 + 1.3).anim('attack', 'x', 17)
        columns.append(col)
        for j in range(1, 10):
            p, q = C[j - 1] * k, C[j] * k
            w = q - p
            L = np.linalg.norm(w)
            thick = (9, 12, 14, 15, 14, 13, 11, 9, 7)[j - 1] * (.8 + .2 * k)
            kind = (c * 5 + j * 3) % 4
            s = col.child('swell', p, aim(w)).anim('pulse', 'x', .014, .06, c - j * .6)
            s.mid(17, int(round(L + 3)), int(round(thick)), pelt(HERD_[kind], c * 9 + j, .14), 0, (0, L / 2, 0)).mid(14, int(round(L + 5)), int(round(thick - 3)), pelt(HERD_[(kind + 1) % 4], c * 9 + j + 4, .2), 0, (0, L / 2, 0))
            hollow = V(0, 0, 0) + s.world()[:3, 2]
            inner = -1 if hollow @ V(0, .55 if j > 5 else 0, -1) < 0 else 1  # the side of the slab that looks into the hollow
            s.mid(15, int(round(L + 1)), 2, meat(CLOT if (c + j) % 2 else MEAT, .1), 0, (0, L / 2, inner * thick / 2))
            if j < 8:
                for x in SIDES:  # they still run
                    if (j + c + (x > 0)) % 2:
                        o = V(x * .25, .5, inner)
                        g = s.child('run', (x * 4.6, L * .4, inner * thick * .5), to_euler(frame_matrix(unit(o), np.cross(unit(o), V(1, 0, 0))))).anim('walk', 'x', 32, .6662, c * 1.7 + j * 1.1 + x).anim('sway', 'x', 9, .061, c * 1.7 + j)
                        s2 = pelt(HERD_[(kind + 2) % 4], j)
                        g.mid(3, 8, 3, s2, 0, (0, 3, 0)).child('run', (0, 7, 0), (-34, 0, 0)).mid(2, 8, 2, s2, 0, (0, 3.4, 0)).mid(3, 2, 3, solid_(HOOF_), 0, (0, 8, 0))
            elif j == 8:
                pass
            if j in (2, 4, 6) and (c + j) % 2 == 0:  # backs, horns and ribs that come to the surface
                for u in range(4):
                    limb(s, 'rib', [(-5 + 3.4 * u, L * .2, -inner * thick * .5), (-5 + 3.4 * u, L * .5, -inner * (thick * .5 + 4)), (-5 + 3.4 * u, L * .95, -inner * (thick * .5 + 1.4))], [1.9, 1.5], bones(.3))
        # the lip: heads, and white foam of wool and bone
        e = C[9] * k
        for h in range(2):
            beast(col, e + V((h - .5) * 8.6, -2 + 3 * (h % 2), 1), (.16 * t + (h - .5) * .2, .55, -.95), 13 if (c + h) % 2 else 11, c * 2 + h, (c + 2 * h + 1) % 4)
        for u in range(5):
            f = C[7 + u % 3] * k
            q = col.child('foam', f + V((u - 2) * 3.6, -7 * (u % 3 == 0) - 3, -4 + 2 * (u % 2)), (20 * u, 30 * u, 0)).anim('sway', 'x', 9, .053, u + c)
            q.mid(3, 3, 4, pelt(WOOL, u + c, .05)).mid(4, 2, 2, pelt(WOOL, u + c + 1, .05))
            spike(col, f + V((u - 2) * 3.4, -6, -3), ((u - 2) * .15, -.6, -1), 7 + 2 * (u % 3), 2.3, 8)
    # what runs ahead of it: the last wave, which has already broken. Backs, legs under them, and heads where it ends
    for c in range(n):
        t = (c - (n - 1) / 2) / ((n - 1) / 2)
        for j in range(5):
            wave_ = c * .95 - j * .7
            s = b.child('swash', (t * 52, -16 + .8 * abs(j - 1), 37 - 17 * j + 9 * t * t), (3 * (j % 2) - 1, t * -9, 0)).anim('sway', 'py', 1.5, .043, wave_).anim('walk', 'py', -2.2, .6662, wave_ * 1.4)
            kind = (c * 3 + j * 2 + 1) % 4
            s.mid(18, 8, 20, pelt(HERD_[kind], c * 7 + j + 40, .14)).mid(11 + 2 * (j % 2), 12, 16, pelt(HERD_[(kind + 1) % 4], c * 7 + j + 44, .22), 0, (2.4 * (-1) ** (c + j), 0, 0)).mid(16, 2, 19, meat(CLOT if (c + j) % 2 else MEAT, .1), 0, (0, 4.4, 0))
            if (c + j) % 2:
                for u in range(3):  # ribs through the hide
                    limb(s, 'rib', [(-6, -3, -5 + 5 * u), (-1, -8.4, -4 + 5 * u), (6, -3.4, -3 + 5 * u)], [1.8, 1.5], bones(.3))
            for x in SIDES:
                if j > 0 and (c + j + (x > 0)) % 3:
                    i = c * 10 + j * 2 + (x > 0)
                    parts = limb(s, 'run', [(x * 5, 2.4, 1), (x * 5, 8.4, -3), (x * 5, 13.4 + j % 2, 0)], [4.4, 3], pelted((kind + (x > 0)) % 4, i), hinge=[('walk', 'x', 38, .6662, i * 2.1), ('sway', 'x', 6, .05, i)])
                    parts[-1].child('hoof', (0, 5.2 + j % 2, 0)).mid(4, 3, 4, solid_(HOOF_))
            if j == 4:
                beast(s, (2.5 * (-1) ** c, -2, -9), (.12 * t, .28, -1), 12 if c % 2 else 10, c * 3 + 50, (kind + 2) % 4)
    # one eye in the hollow of the wave, that never closes
    e = columns[n // 2].child('gaze', V(0, -47, 10))
    e.mid(24, 22, 9, meat(DARK, bias=.05)).mid(20, 26, 8, meat(MEAT, .1)).mid(12, 14, 13, meat(CLOT, .1), 0, (0, 0, 5))
    g = e.child('gaze', (0, 0, 2)).anim('look', 'x', .7)
    g.box(-8, -8, -12, 16, 16, 8, stare(9)).mid(19, 19, 3, solid_(HOLE), 0, (0, 0, -5))
    lids(g, (0, 0, -1), 11, meat(DARK, bias=.06), 24)
    return m


# ---------------------------------------------------------------- wings

NIGHT = Mat('#020308 #050812 #0a0f20 #121a33 #1e2a4a', base=.42, noise=.16)
STARS = Mat('#6a5a3a #b89a5c #f0dc9a #fff7d8 #ffffff', glow=15, base=.7, noise=.2)


def nightskin(i=0, torn=0.0):
    """From below it looks like the sky at night. The stars move together."""
    def paint(f):
        f.fill(NIGHT, bias=.12 * f.noise(f.P, 13, 900 + i) + .06)
        f.fill(VEIN_, np.abs(f.noise(f.P, 11, 905 + i)) < .035, -.05)
        f.fill(NACRE, f.noise(f.P, 10, 910 + i) > .72, -.42)
        rng = np.random.default_rng(9000 + i + int(f.w * 31 + f.h))
        f.fill(STARS, rng.random((f.h, f.w)) > .986, rng.random() * .3 - .2)
        if torn:
            f.rgba[f.j > f.h - 1 - torn * 6 * (1 + f.noise(f.P, 3, 915 + i))] = 0
    return paint


VEIN_ = Mat('#1a0a2a #331247 #55206b #7a3390', base=.5, noise=.2)


def sky():
    """Wings. One evening the night came down a little lower than it should. What looks like stars are eyes, and what looks like wind is breath."""
    m = Model('wings', seed=833)
    b = m.root('body', (0, -46, 0)).anim('sway', 'py', 3.4, .023).anim('sway', 'z', 2.4, .015).anim('sway', 'x', 1.6, .019, 1)
    # ---- the middle
    for w, h, d, y in ((34, 7, 74, 0), (26, 11, 60, -1), (18, 15, 46, -3), (44, 5, 50, 1)):
        b.mid(w, h, d, nightskin(w), 0, (0, y, 2))
    for i in range(8):  # its back is not meant to be seen
        z = -26 + 8 * i
        b.child('spine', (0, -11 + abs(i - 3), z)).mid(7, 5, 7, bone(.1, .9, .4))
        spike(b, (0, -13 + abs(i - 3), z), (0, -1, .7), 11 - abs(i - 3), 3.4, 6)
        for x in SIDES:
            limb(b, 'rib', [(x * 2, -11 + abs(i - 3), z), (x * 12, -9 + abs(i - 3), z + 1), (x * 21, -2, z + 3)], [3.2, 2.4], bones(.3))

    # ---- the wings: seven lengths each, every one hangs on the one before
    for x in SIDES:
        q = b.child('wing', (x * 17, 0, -4))
        L, D = (15, 15, 15, 14, 13, 12, 11), (66, 62, 56, 48, 39, 29, 17)
        for j in range(7):
            q = q.child('wing', (x * L[j - 1], 0, 0) if j else (0, 0, 0), (0, x * -3.4, x * (4 if j < 3 else -3))).anim('sway', 'z', x * (3 + 1.5 * j), .046, -j * .62).anim('attack', 'z', x * 9)
            back = 4.4 * j
            q.child('sheet', (0, 0, back)).box(0 if x > 0 else -L[j] - 1, -1.5, -D[j] / 2, L[j] + 1, 3 if j < 5 else 2, D[j], nightskin(j + 10 * (x > 0)))
            limb(q, 'finger', [(0, -2, back - D[j] / 2 + 2), (x * L[j] * .5, -4, back - D[j] / 2 + 3), (x * (L[j] + 1), -2, back + 4.4 - D[min(j + 1, 6)] / 2 + 2)], [5.4 - .5 * j, 5 - .5 * j], bones(.22), joint=meat(DARK))
            for k in range(2):  # the edge behind: long feathers that hang down like a curtain
                f = q.child('hem', (x * L[j] * (.25 + .5 * k), 0, back + D[j] / 2 - 1), (62, 0, x * -4)).anim('sway', 'x', 9, .046, -j * .62 - 1.2 + k * .3)
                f.box(-L[j] * .28, 0, 0, int(L[j] * .56), 24 - j + 5 * k, 0, nightskin(20 + j + k, .8))
            for k in range(3 - (j > 4)):  # some of the stars are large enough to see what they are
                z = back + D[j] * (.27 * k - .22) + 3 * (j % 2)
                eye(q, (x * L[j] * (.3 + .2 * ((k + j) % 3)), 1.6, z), (.1 * x, 1, -.12), 3 + (j + k) % 3, AMBER)
            if j in (1, 3, 5):  # rain
                t = tentacle(q, (x * 5, 1, back + 6 - 8 * (j == 3)), (0, 1, 0), 6 + (j == 3) * 2, 6, 1.8, 1.0, (1, 1), 4, j + x, vessel(CLOT), None, .037)
                d = t[-1].child('caught', (0, 6, 0), (0, 40 * j, 0))
                d.box(-3, 0, -2, 6, 9, 4, wrapped(j)).box(-2.5, 9, -1.5, 5, 9, 3, wrapped(j + 1), -.1).box(-2.5, -5, -2.5, 5, 5, 5, wrapped(j + 2), -.1)

    # ---- underneath, in the middle: the way in. It is as wide as a house
    f = b.child('maw', (0, 5, -6))
    f.mid(28, 3, 38, solid_(DARK), 0, (0, 0, 0)).mid(23, 1, 33, gullet(20), 0, (0, 2, 0)).mid(13, 1, 21, solid_(HOLE), 0, (0, 2.6, 0))
    for r, (rx, rz, n, l) in enumerate(((14.5, 19.5, 22, 12), (10.5, 14.5, 15, 8))):
        for i in range(n):
            a = 2 * PI * (i + .5 * r) / n
            o = V(np.sin(a), 0, -np.cos(a))
            q = f.child('tooth', (o[0] * rx, 1.4, o[2] * rz), (0, -np.degrees(a), 0)).child('tooth', (0, 0, 0), (-16, 0, 0)).anim('sway', 'x', 8, .037, i * .29).anim('attack', 'x', 52)
            spike(q, (0, 0, 0), (0, 1, .1), l + 2 * (i % 2), 2.6, -6)
    for i in range(5):
        a = 2 * PI * i / 5
        t = tentacle(f, (np.sin(a) * 5, 2, -np.cos(a) * 8), (np.sin(a) * .3, 1, -np.cos(a) * .3), 7, 6, 3, 1.2, (3, 2), 9, i, vessel(LIPS), None, .041, attack=5)
        hand(t[-1], (0, 6, 0), (0, 60 * i, 0), 1.2, corpse(i), 26, attack=-14)
    # two eyes that are the moon, twice
    for x in SIDES:
        e = b.child('moon', (x * 13, 4, -30), (-62, x * -8, 0)).anim('look', 'x', .2)
        e.mid(15, 15, 5, meat(DARK, bias=.03)).box(-5.5, -5.5, -5, 11, 11, 4, stare(11)).mid(8, 13, 5, solid_(BALL, -.06), 0, (0, 0, -1.8)).mid(13, 8, 5, solid_(BALL, -.06), 0, (0, 0, -1.8))
        lids(e, (0, 0, 2.6), 7.4, nightskin(50), 20)
    # the tail
    P = curve([V(0, 0, 36), V(0, 2, 56), V(0, -3, 78), V(0, 4, 98)], 8)
    parts = limb(b, 'tail', P, [11, 9.4, 8, 6.6, 5.4, 4.2, 3.2, 2.2], lambda j, n: nightskin(60 + j), sway=3.4, speed=.037, joint=meat(DARK))
    for j in range(1, 9):
        spike(parts[j], (0, 4, 2), (0, .5, 1), 8 - .6 * j, 2.4, 6)
    return m


# ---------------------------------------------------------------- water

def whale():
    """Water. It carries its sea with it. The sea is inside, and everybody who drowned in it is still there."""
    m = Model('water', seed=834)
    b = m.root('body', (0, -14, 0)).anim('sway', 'x', 2.2, .021).anim('sway', 'z', 1.8, .017, 1).anim('walk', 'x', 3.2, .1666)
    Z = np.linspace(-26, 66, 9)
    W = (42, 46, 46, 42, 36, 29, 21, 14, 9)
    H = (38, 42, 42, 38, 32, 26, 19, 13, 9)
    Y = (2, 1, 1, 2, 3, 4, 4, 2, -2)
    prev, at0, back = b, V(0, 0, 0), []
    for i in range(9):  # the back: skin above, and below only ribs
        c = V(0, Y[i], Z[i])
        q = prev.child('trunk', c - at0).anim('sway', 'y', .5 + .5 * i, .029, -i * .5).anim('walk', 'x', .6 + .7 * i, .1666, -i * .5)
        w, h = W[i], H[i]
        back.append(q)
        q.child('hide', (0, -h * .30, 0)).mid(max(4, w - 12), max(3, int(h * .44)), 13, scaled(i)).mid(max(5, w - 5), max(3, int(h * .30)), 13, scaled(i + 9), 0, (0, 1.5, 0)).mid(w, max(2, int(h * .16)), 13, scaled(i + 18), 0, (0, 4, 0))
        spike(q, (0, -h * .5, 0), (0, -1, .8), 8 - .5 * i, 3.6, 8)
        if i < 7:
            for x in SIDES:
                for k in range(2):
                    z = -3 + 6 * k
                    P = curve([V(x * w * .47, -h * .16, z), V(x * w * .53, h * .10, z + 1), V(x * w * .42, h * .36, z + 1), V(x * w * .10, h * .47, z)], 4)
                    limb(q, 'rib', P, [4.2, 3.8, 3.2, 2.6], bones(.2), joint=scaled(3), sway=.7, speed=.029, phase=-i * .5)
                s = q.child('rag', (x * w * .485, -h * .12, 0), (0, 0, x * -4)).anim('sway', 'z', x * 5, .041, i)
                s.box(0, 0, -6, 0, max(3, int(h * (.22 + .16 * ((i * 3 + (x > 0)) % 3)))), 13, membrane(SCALES, .26))
            # the sea in it
            q.mid(int(w * .72), int(h * .52), 14, sea(i), 0, (0, h * .12, 0))
            for k in range(2):
                x = (1 if (i + k) % 2 else -1)
                bust(q, (x * w * .37, h * (.02 + .20 * k), -3 + 6 * k), (0, x * -90, x * (30 * k - 20)), i * 2 + k, 5, True, drowned)
        else:
            q.mid(w, h, 13, scaled(i + 3)).mid(w - 3, h + 2, 11, scaled(i + 5))
        prev, at0 = q, c
    for x in SIDES:  # the tail: two hands that were laid together
        f = prev.child('fluke', (x * 3, 0, 5), (0, x * 24, x * -7)).anim('sway', 'x', 9, .029, -4.4).anim('walk', 'x', 13, .1666, -4.4)
        for k in range(5):
            r = f.child('ray', (0, 0, 0), (0, x * (10 + 17 * k), 0))
            r.box(-1.5, -1.5, 0, 3, 3, 27 - 2 * k, bone(.2, 1, .2)).box(0 if x > 0 else -8, -.5, 3, 8, 1, 22 - 2 * k, membrane(SCALES, .16))

    # ---- the head: a door
    h = b.child('head', (0, 0, -31)).anim('look', 'x', .22)
    top = h.child('snout', (0, -4, 0), (-13, 0, 0)).anim('attack', 'x', -15).anim('aggro', 'x', -6).anim('sway', 'x', 1.5, .025)
    top.mid(42, 13, 20, scaled(31), 0, (0, -6, -8)).mid(36, 17, 18, scaled(32), 0, (0, -7, -6)).mid(35, 9, 20, scaled(33), 0, (0, -4, -25)).mid(26, 7, 14, scaled(34), 0, (0, -3, -40)).mid(28, 11, 14, scaled(35), 0, (0, -6, -22))
    top.box(-17, 0, -46, 34, 2, 46, gum(8))
    jaw = h.child('jaw', (0, 10, 2), (15, 0, 0)).anim('attack', 'x', 19).anim('aggro', 'x', 7).anim('sway', 'x', 2.4, .025, 1)
    jaw.mid(40, 7, 20, scaled(36, 10), 0, (0, 5, -8)).mid(33, 6, 20, scaled(37, 10), 0, (0, 5, -26)).mid(22, 5, 12, scaled(38, 10), 0, (0, 4, -41)).box(-16, .6, -44, 32, 2, 44, gullet(24))
    for x in SIDES:
        for i in range(11):  # through this it strains what it swallows
            z = -4 - 3.9 * i
            t = top.child('baleen', (x * (19 - .10 * i * i * .8), 1, z), (0, 0, x * 5)).anim('sway', 'z', x * 5, .033, i * .4).anim('attack', 'z', x * -9)
            t.box(-1.5, 0, -1.5, 3, 15 - (i % 3) * 2 - i // 3, 3, bone(.0, .8, .3)).box(0, 1, -2, 0, 20 - i // 2, 4, membrane(ROBE, .3))
            if i % 2:
                spike(jaw, (x * (17.4 - .08 * i * i * .8), 1.6, z), (x * .15, -1, -.1), 8 - i // 3, 2.8, 0)
        for k in range(4):  # eyes on the side of its head, in a row, like portholes
            eye(top, (x * (20.6 - .8 * k), -5 + .5 * k, -4 - 7.5 * k), (x, .05, -.35), 6 - k, AMBER)
        # it goes on its fins, that have become hands
        P = [V(x * 20, 12, -14), V(x * 42, 7, -20), V(x * 52, 36.6, -33)]
        parts = limb(b, 'fin', P, [13, 10], lambda j, n: scaled(40 + j), joint=scaled(43), hinge=[('walk', 'x', 24, .1666, PI * (x > 0)), ('step', 'z', -x * 11, .0833, PI * (x > 0) / 2), ('sway', 'z', x * 1.4, .025), ('attack', 'x', -30)])
        w = P[2] - P[1]
        o = unit(V(x * .5, 0, -1))
        q = parts[-1].child('palm', (0, np.linalg.norm(w) - 1, 0), to_euler(euler(*aim(w)).T @ frame_matrix(o, np.cross(o, V(0, 1, 0)))))
        q.mid(14, 13, 5, scaled(44), 0, (0, 5, 0))
        for k in range(5):
            r = q.child('ray', ((k - 2) * 3.2, 9, 0), (3, 0, (2 - k) * 11)).anim('sway', 'x', 2, .031, k)
            r.box(-1.5, 0, -1.5, 3, 19 - 2 * abs(k - 2), 3, bone(.2, 1, .3))
            if k < 4:
                r.box(0, 1, 0, 6, 15 - 2 * abs(k - 2), 0, membrane(SCALES, .18))
        P = [V(x * 14, 18, 24), V(x * 27, 15, 26), V(x * 31, 37, 33)]
        parts = limb(b, 'fin', P, [8, 6], lambda j, n: scaled(46 + j), joint=scaled(48), hinge=[('walk', 'x', 20, .1666, PI * (x < 0))])
        w = P[2] - P[1]
        hand(parts[-1], (0, np.linalg.norm(w) - .6, 0), to_euler(euler(*aim(w)).T @ frame_matrix(o, np.cross(o, V(0, 1, 0)))), 2.6, drowned(4), 5, flat=True)
    # ---- on its back stands what is left of a ship
    s = b.child('wreck', (3, -19, 8), (-6, 12, 9)).anim('sway', 'z', 1.6, .023)
    s.box(-13, -5, -17, 26, 8, 34, planks(70, .3)).box(-10, -6, -20, 20, 7, 40, planks(71, .3)).box(-15, -8, -16, 3, 7, 32, log(72)).box(12, -8, -16, 3, 7, 32, log(73))
    t = s.child('mast', (0, -5, 2), (4, 0, -5)).anim('sway', 'z', 1.8, .027)
    t.box(-2, -46, -2, 4, 46, 4, log(74)).box(-19, -37, -1, 38, 3, 3, log(75))
    for k in range(4):
        q = t.child('sail', (-14 + 9.4 * k, -34, 0)).anim('sway', 'x', 7, .037, k * .7)
        q.box(-4.7, 0, 0, 10, 20 + 4 * (k % 2), 0, skinveil(70 + k, .12))
    for k in range(3):
        d = t.child('hanged', (-13 + 12 * k, -34, -2)).anim('sway', 'x', 8, .043, k).anim('sway', 'z', 7, .037, k * 2)
        d.box(-.5, 0, -.5, 1, 9, 1, log(3)).box(-2.5, 9, -2.5, 5, 5, 5, face(k + 3)).box(-3, 14, -1.5, 6, 9, 3, drowned(k)).box(-2.6, 23, -1.2, 2, 8, 2, drowned(k + 1)).box(.6, 23, -1.2, 2, 8, 2, drowned(k + 2))
    for i in range(7):  # harpoons: somebody tried
        a = -.9 + .3 * i
        o = unit(V(np.sin(a), -np.cos(a), .25 * (i % 3 - 1)))
        k = (1, 1, 1, .97, .86, .74, .28)[i]  # it gets thinner towards the tail
        p = V(np.sin(a) * 19 * k, -4 - np.cos(a) * 15 * k, -14 + 11 * i)
        s = back[int(np.argmin(np.abs(Z - p[2])))]
        q = s.child('harpoon', *seen(s, b, p, to_euler(frame_matrix(o, np.cross(o, V(0, 0, 1))))))
        q.box(-.8, -3, -.8, 2, 19, 2, log(80 + i)).box(-1, 15, -1, 2, 3, 2, solid_(GILT, -.2))
    return m


SEA = Mat('#02090c #05161b #0a262c #123a40 #1f5355', base=.45, noise=.14)


def sea(i):
    """Black water. Something pale is always just behind it."""
    def paint(f):
        f.fill(SEA, bias=.12 * np.sin(f.P[..., 1] * .5 + 2.4 * f.noise(f.P, 9, 940 + i)))
        f.fill(DROWN_, f.noise(f.P, 5, 945 + i) > .52, -.24)
        f.fill(STARS, (f.noise(f.P, 1.6, 950 + i) > .86) & (f.noise(f.P, 9, 955) > .2), -.5)
    return paint


# ---------------------------------------------------------------- nether

def mountain():
    """The Nether. It was a fortress, and before that it was those who built it. Now it is a mountain, and it comes to you."""
    m = Model('nether', seed=835)
    b = m.root('body', (0, 24, 6)).anim('sway', 'z', .8, .017).anim('walk', 'z', 1.8, .1666).anim('walk', 'x', 1.4, .1666, 1.5)
    # ---- the cone: layers that were pressed on each other, none of them straight
    n = 9
    for i in range(n):
        t = i / (n - 1)
        r = 47 * (1 - t) ** 1.25 + 13
        y = -5 - 9.2 * i
        q = b.child('layer', (1.6 * np.sin(i * 2.1), y, 1.6 * np.cos(i * 1.7)), (0, 23 * i, 0)).anim('pulse', 'x', .006, .05, -i * .5)
        d = int(round(r * 1.52))
        q.mid(d, 11, d, char(400 + i, .012)).child('layer', (0, .4, 0), (0, 45, 0)).mid(d - 1, 10, d - 1, char(410 + i, .012))
        for k in range(7 - i // 2):  # columns of basalt
            a = 2 * PI * (k + .37 * i) / (7 - i // 2)
            o = V(np.sin(a), 0, -np.cos(a))
            c = b.child('column', o * r * .93 + V(0, y + 5, 0), (0, -np.degrees(a), 0)).child('column', (0, 0, 0), (-9, 0, 0))
            l = 12 + (k * 5 + i * 3) % 9
            c.box(-2.5, -l, -2.5, 5, l, 5, char(420 + k, 0)).box(-3.5, -l * .6, -3.5, 5, int(l * .6), 5, char(430 + k, 0))
    # ---- what runs out of it
    for i in range(7):
        a = 2 * PI * (i + .5) / 7 + .2
        if i == 3:
            a += .3
        prev = None
        for k in range(8):
            t = 1 - k / 8.0
            r = 47 * (1 - t) ** 1.25 + 14.6
            o = V(np.sin(a), 0, -np.cos(a))
            p = b.child('river', o * r + V(0, -10 - 74 * t, 0), (0, -np.degrees(a), 0)).child('river', (0, 0, 0), (-33 - 17 * (k < 3), 0, 0))
            w = (5, 5, 6, 7, 6, 8, 9, 7)[k]
            p.box(-w / 2, -1, -2, w, 13, 4, lava(i * 8 + k, .25 + .75 * k / 7))
            a += .09 * np.sin(k * 1.7 + i * 2)
        cinder(b, V(np.sin(a), 0, -np.cos(a)) * (47 - 6 * (i % 3)) + V(0, -13 - 9 * (i % 3), 0), (np.sin(a), .1, -np.cos(a)), 8, i)
    # ---- the crater
    c = b.child('crater', (0, -82, 0)).anim('pulse', 'x', .03, .09)
    c.mid(20, 5, 20, coals(40)).mid(15, 8, 15, coals(41))
    for i in range(11):
        a = 2 * PI * i / 11
        o = V(np.sin(a), 0, -np.cos(a))
        spike(b, o * 13 + V(0, -80, 0), o * .5 + V(0, -1, 0), 10 + 3 * (i % 3), 5, 0, blood=0)
    for i in range(7):
        a = 2 * PI * i / 7
        q = c.child('flame', (np.sin(a) * 5, 0, np.cos(a) * 5), (0, 40 * i, 0)).anim('sway', 'x', 9, .16, i * 1.3).anim('sway', 'z', 9, .19, i * .8)
        L = 13 + (i * 5) % 8
        q.mid(5, L, 5, coals(i + 45), 0, (0, -L / 2, 0)).child('flame', (0, -L, 0)).anim('sway', 'z', 13, .19, i * .8 - .8).mid(3, int(L * .6), 3, solid_(FIRE), 0, (0, -L * .25, 0))
    # ---- the gate of the fortress is its mouth
    f = b.child('face', (0, -20, -41))
    f.mid(48, 46, 18, char(440, .010), 0, (0, -4, 6)).mid(40, 53, 16, char(441, .010), 0, (0, -5, 6))
    f.box(-15, -15, -5, 30, 32, 3, coals(50))
    for x in SIDES:
        f.box(x * 18 - 5, -22, -8, 10, 42, 12, char(442 + x, .02))
        f.box(x * 18 - 6, -27, -9, 12, 6, 14, char(444 + x, 0))
        e = f.child('gaze', (x * 14, -29, -4), (6, x * -9, x * 13)).anim('look', 'x', .2)
        e.mid(17, 11, 4, solid_(HOLE)).box(-5, -3.4, -3.4, 10, 7, 3, coals(52)).box(-2, -3.4, -4, 4, 7, 2, solid_(HOLE))
        e.child('brow', (0, -5, -3), (0, 0, 0)).anim('aggro', 'x', 14).box(-10, -3, -3, 20, 5, 6, char(446, 0))
        horn(f, (x * 21, -30, 0), (x, -.7, -.5), 30, 9, -9, 5, x * -12)
    f.box(-24, -24, -8, 48, 9, 12, char(448, .015))
    for i in range(7):
        t = (i - 3) / 3
        spike(f, (t * 12, -16, -7), (t * -.06, 1, -.1), 15 - 4 * abs(t) + 2 * (i % 2), 5, 0, blood=0)
    j = f.child('jaw', (0, 17, 0), (13, 0, 0)).anim('sway', 'x', 3, .025).anim('attack', 'x', 17).anim('aggro', 'x', 8)
    j.box(-19, 0, -17, 38, 8, 22, char(449, .02)).box(-13, -1, -16, 26, 2, 20, coals(54))
    for i in range(7):
        t = (i - 3) / 3
        spike(j, (t * 14, .6, -15 + 3 * abs(t)), (t * .1, -1, -.15), 11 + 3 * (i % 2), 5, 0, blood=0)
    q = j
    for k in range(4):
        q = q.child('tongue', (0, 0 if k else -1, -15 if k == 0 else -9), (22 if k == 1 else 6, 0, 0)).anim('sway', 'x', 3, .037, -k)
        q.box(-7 + k, -1, -10, 14 - 2 * k, 3, 11, lava(70 + k, .2 + .2 * k))
    # ---- it pulls itself with what used to be towers
    for x in SIDES:
        A = [V(x * 38, -34, -14), V(x * 64, -27, -30 - 5 * (x > 0)), V(x * 52, -5, -57 - 5 * (x > 0))]
        ph = PI * (x > 0)
        parts = limb(b, 'arm', A, [20, 17], lambda j, k: char(460 + j, .018), joint=char(463, .05), hinge=[('walk', 'x', 19, .1666, ph), ('step', 'z', -x * 9, .0833, ph / 2), ('attack', 'x', -50), ('sway', 'z', x * 1.2, .021)])
        for j in (1, 2):
            for k in range(3):
                spike(parts[j], (x * 7, 6 + 8 * k, 5), (x, -.5, .6), 12 - 2 * k, 5, 0, blood=0)
        w = A[2] - A[1]
        o = unit(V(-x * .15, 0, -1))
        h = parts[-1].child('palm', (0, np.linalg.norm(w) - 4, 0), to_euler(np.linalg.inv(parts[-1].world()[:3, :3]) @ euler(0, x * 9, 0)))
        h.mid(23, 14, 21, char(466, .02), 0, (0, -3, 0)).mid(19, 17, 18, char(467, .02), 0, (0, -3, 0))
        for k in range(4):
            g = h.child('finger', ((k - 1.5) * 5.6, -3, -9), (24, (1.5 - k) * 7, 0)).anim('attack', 'x', 16)
            g.box(-2.6, -3, -12, 5, 6, 13, char(470 + k, .02)).child('finger', (0, 0, -11), (28, 0, 0)).box(-2.1, -2.5, -9, 4, 5, 10, burntbone(474 + k, .2))
    return m


def lava(i, cold=0.0):
    """It is white where it leaves the crater and has a skin of black where it has come far."""
    def paint(f):
        n = f.noise(f.P, 4, 960 + i)
        f.fill(FIRE, bias=.12 - .4 * cold + .12 * n)
        f.fill(CLOT, n > .55 - .5 * cold, .1)
        f.fill(CHAR_, n > .75 - .75 * cold)
    return paint


# ---------------------------------------------------------------- things

def cottage(b, at, turn, i, w=13, h=13, tower=False):
    """One of the houses. The lights are on."""
    c = b.child('cottage', at, turn).anim('sway', 'z', 1.4, .023, i).anim('attack', 'z', 3 * (i % 3 - 1))
    c.box(-w - 1, -3, -w * .8 - 1, 2 * w + 2, 5, int(1.6 * w) + 2, cobbles(90 + i)).box(-w, -h - 2, -w * .8, 2 * w, h, int(1.6 * w), planks(90 + i, .16) if i % 3 else cobbles(100 + i, .12))
    for x in SIDES:
        for z in SIDES:
            c.box(x * (w - .6) - 1.5, -h - 2, z * (w * .8 - .6) - 1.5, 3, h + 1, 3, log(90 + i))
    y = -h - 2
    k = 0
    while w + 3 - 3.6 * k > 1:
        q = w + 3 - 3.6 * k
        c.box(-q, y - 3 - 3 * k, -w * .8 - 3 + (k % 2) * .4, int(round(2 * q)), 4, int(1.6 * w) + 6 - (k % 2), shingles(90 + i + k))
        k += 1
    for x in SIDES:
        g = c.child('light', (x * w * .5, -h * .62, -w * .8 - .4))
        g.box(-2.5, -2.5, -.4, 5, 5, 1, solid_(HOLE)).box(-2, -2, -.8, 4, 4, 1, solid_(AMBER, -.05))
        g.child('pupil', (0, 0, -.9)).anim('sway', 'px', .8, .029, i).box(-.5, -1.5, -.3, 1, 3, 1, solid_(HOLE))
        g = c.child('light', (x * (w + .1), -h * .62, 0), (0, x * -90, 0))
        g.box(-2.5, -2.5, -.6, 5, 5, 1, solid_(HOLE)).box(-2, -2, -1, 4, 4, 1, solid_(AMBER, -.05)).box(-.5, -1.5, -1.3, 1, 3, 1, solid_(HOLE))
    d = c.child('door', (0, -1, -w * .8 - .4))
    d.box(-3, -8, -.5, 6, 8, 1, gullet(30 + i))
    fang_row(d, (0, -8, -.7), (0, 0, 0), 6, 3, 2)
    fang_row(d, (0, 0, -.7), (0, 0, 0), 6, 2, 2, up=True)
    return c


def village():
    """Golems, slimes and all the rest. The village got up. Everybody who lived in it was at home."""
    m = Model('things', seed=836)
    b = m.root('body', (0, -14, 4)).anim('sway', 'z', .9, .017).anim('sway', 'x', .7, .013, 1).anim('walk', 'z', 1.8, .1666).anim('walk', 'py', 1.4, .3331)
    # ---- the ground came with it
    for i, (w, h, d, y, s) in enumerate(((96, 7, 88, -2, soil(1, True)), (84, 9, 100, -1, soil(2, True)), (86, 9, 78, 6, soil(3)), (68, 10, 62, 14, soil(4)), (46, 9, 42, 22, meat(DARK, bias=.05)))):
        b.child('ground', (0, y, 0), (0, 4 * (i % 3) - 4, 0)).mid(w, h, d, s)
    for i in range(16):  # roots and those who lay in the churchyard
        a = 2 * PI * (i + .5) / 16
        o = V(np.sin(a), 0, -np.cos(a))
        at = o * V(41, 0, 38) + V(0, 7, 0)
        if i % 2:
            tentacle(b, at, o * .6 + V(0, 1, 0), 5, 5, 3.4, 1.2, (7, 3), 5, i, (vessel(MEAT), log(120 + i))[i % 4 // 2], None, .033)
        else:
            bust(b, at, (150 - 20 * (i % 3), -np.degrees(a), 0), i, 5)
    # ---- the houses, round a square
    cottage(b, (-27, -5, -17), (0, 16, 3), 0)
    cottage(b, (28, -5, -14), (0, -22, -3), 1, 12, 14)
    cottage(b, (-31, -5, 21), (0, 74, -2), 2, 12, 12)
    cottage(b, (30, -5, 23), (0, -64, 4), 3, 13, 12)
    cottage(b, (0, -5, 36), (0, 8, 2), 4, 14, 17)
    # ---- the church, with the heart in the tower
    t = b.child('church', (0, -5, 6), (0, 0, -2)).anim('sway', 'z', 1.3, .021)
    t.box(-12, -44, -12, 24, 45, 24, cobbles(110, .2)).box(-14, -8, -14, 28, 9, 28, cobbles(111)).box(-14, -47, -14, 28, 4, 28, log(112))
    for x in SIDES:
        for z in SIDES:
            t.box(x * 11 - 2, -66, z * 11 - 2, 4, 20, 4, log(113))
        window(t, (x * 12.2, -30, 0), x * -90, 30 + x, .2)
    window(t, (0, -31, -12.2), 0, 32, .5)
    for i in range(6):
        w = 18 - 3.2 * i
        t.mid(int(2 * w), 5, int(2 * w), shingles(110 + i), 0, (0, -68 - 4.6 * i, 0))
    limb(t, 'spire', [(0, -92, 0), (1, -101, 0), (-1, -111, 1)], [4, 2.6], bones(.2), joint=meat(CLOT), sway=2, speed=.027)
    y = t.child('yoke', (0, -65, 0)).anim('sway', 'x', 15, .046).anim('attack', 'x', -40)
    y.box(-11, -1, -1.5, 22, 3, 3, log(115))
    core(y, (0, 11, 0), 7.4)
    # ---- the square: a well that looks up, trees, lanterns, a field
    w = b.child('well', (-3, -6, -27))
    w.box(-7, -6, -7, 14, 7, 14, cobbles(116)).box(-5, -7, -5, 10, 1, 10, solid_(HOLE))
    eye(w, (0, -6.6, 0), (0, -1, -.25), 7, AMBER)
    for i, (x, z) in enumerate(((-43, -2), (44, 4), (-12, 44), (17, 46), (-40, 38))):  # the trees have hands
        P = curve([V(x, -5, z), V(x + 2, -16, z), V(x - 1, -29, z + 1)], 3)
        parts = limb(b, 'tree', P, [5.4, 4.6, 4], lambda j, n: log(130 + j), joint=log(133), sway=1.8, speed=.027, phase=i)
        for k in range(5):
            a = 2 * PI * k / 5 + i
            q = limb(parts[-1], 'branch', [(0, 6, 0), (np.sin(a) * 8, 10, np.cos(a) * 8), (np.sin(a) * 11, 17, np.cos(a) * 11)], [2.6, 2], lambda j, n: log(135) if j == 0 else corpse(k), sway=3, speed=.037, phase=k)
            hand(q[-1], (0, 7, 0), (0, 0, 0), 1.0, corpse(k + i), 11)
    for i, (x, z) in enumerate(((-13, -36), (15, -35), (-14, -8), (15, 27))):
        q = b.child('lantern', (x, -5, z), (4 * (i % 3 - 1), 0, 5 * (i % 2) - 2))
        q.box(-1, -17, -1, 2, 18, 2, log(140)).mid(5, 6, 5, iron(140), 0, (0, -19, 0)).mid(6, 3, 6, solid_(AMBER), -.4, (0, -19, 0))
    # ---- in front, the wall and the gate. It was made to let people in
    g = b.child('gate', (0, -4, -46)).anim('attack', 'x', 5)
    for x in SIDES:
        q = g.child('tower', (x * 23, 0, 0), (0, 0, x * 2))
        q.box(-9, -34, -9, 18, 46, 18, cobbles(150 + x, .2)).box(-11, -38, -11, 22, 6, 22, cobbles(152 + x))
        for a in SIDES:
            for c in SIDES:
                q.box(a * 8 - 2.5, -43, c * 8 - 2.5, 5, 6, 5, cobbles(154))
        window(q, (0, -20, -9.2), 0, 40 + x, .6)
    g.box(-16, -30, -6, 32, 9, 12, cobbles(156)).box(-15, -21, 0, 30, 32, 3, gullet(40))
    for i in range(7):  # the portcullis
        t_ = (i - 3) / 3
        c = g.child('bar', (t_ * 12.4, -22, -4)).anim('sway', 'py', 1.4, .029, i * .2).anim('attack', 'py', 9)
        spike(c, (0, 0, 0), (0, 1, 0), 21 - 5 * abs(t_) + 2 * (i % 2), 3.6, 0)
        spike(g, (t_ * 12.4 + 2, 11, -4), (0, -1, -.15), 8 + 2 * (i % 2), 3.4, 0)
    q = g
    for k in range(5):  # the road
        q = q.child('road', (0, 9 if k == 0 else 0, -4 if k == 0 else -9), ((30, 26, -9, -20, -13)[k], 0, 0)).anim('sway', 'x', 2.6, .033, -k * .8).anim('sway', 'y', 3, .027, -k * .7)
        q.box(-9 + k, -1.5, -10, 18 - 2 * k, 3, 11, road(k))
    # ---- six legs: every golem that ever guarded it
    for i in range(6):
        x, k = (1 if i % 2 else -1), i // 2
        z = -31 + 31 * k
        A = [V(x * 32, 8, z), V(x * 62, -9 - 5 * (k == 1), z * 1.12), V(x * 66, 37, z * 1.24)]
        ph = PI * ((k + i) % 2)
        parts = limb(b, 'leg', A, [19, 16], lambda j, n: iron(160 + j + i), joint=meat(MEAT), hinge=[('walk', 'y', 9, .3331, ph), ('step', 'z', -x * 7, .1666, ph / 2)])
        L = np.linalg.norm(A[2] - A[1])
        s = parts[2].child('face', (x * 1, 11, -8.4))  # their faces are still on them
        s.box(-6, -7, -2, 12, 13, 4, golem(i)).box(-1.5, -1, -5, 3, 7, 4, iron(170))
        f = parts[-1].child('foot', (0, L - 5, 0), to_euler(np.linalg.inv(parts[-1].world()[:3, :3])))
        f.box(-11, -1, -13, 22, 6, 24, iron(174 + i))
        for j in range(3):
            f.box(-9 + 6.6 * j, 0, -18, 5, 5, 6, iron(180 + j))
    return m


GRASS = Mat('#0d160b #182811 #26401b #3a5a29 #557a3c', base=.45, noise=.2)
SOIL = Mat('#120b08 #21150f #342218 #493123 #604433', base=.48, noise=.2)


def soil(i, top=False):
    def paint(f):
        f.fill(SOIL, bias=.12 * f.noise(f.P, 6, 970 + i))
        f.fill(MEAT, f.noise(f.P, 9, 975 + i) > .52, -.1)
        f.fill(BALL, f.noise(f.P, 2.4, 980 + i) > .84, -.2)
        if top:
            up = f.name == 'up'
            f.fill(GRASS, (np.ones_like(f.j, bool) if up else f.j < 2 + 1.6 * f.noise(f.P, 3, 985 + i)), .04 + .1 * f.noise(f.P, 4, 990))
            if up:
                f.fill(SOIL, np.abs(f.noise(f.P, 22, 992)) < .09, .15)
                f.fill(MEAT, f.noise(f.P, 10, 994 + i) > .6, -.1)
    return paint


def road(k):
    def paint(f):
        f.fill(SOIL if f.name == 'up' else LIPS, bias=.10 + .1 * f.noise(f.P, 3, 995 + k))
        f.fill(LIPS, f.noise(f.P, 5, 997 + k) > .05, .1)
        f.fill(CLOT, (f.i == 0) | (f.i == f.w - 1), .05)
    return paint


def golem(i):
    def paint(f):
        iron(i + 190)(f)
        if f.name == 'north':
            f.fill(HOLE, np.isin(f.i, (2, 3, 8, 9)) & np.isin(f.j, (5, 6)))
            f.fill(FIRE, np.isin(f.i, (3, 8)) & (f.j == 6), -.2)
            f.fill(DARK, (f.j == 3) & (f.i > 0) & (f.i < f.w - 1))
            f.fill(CLOT, np.isin(f.i, (2, 9)) & (f.j > 6))
    return paint


APEX['apex_people'].append(giant)
APEX['apex_beasts'].append(wave)
APEX['apex_wings'].append(sky)
APEX['apex_water'].append(whale)
APEX['apex_nether'].append(mountain)
APEX['apex_things'].append(village)
