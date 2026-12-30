"""The star. It has hung over the world since the first day, and now it is here. It never had a body, so it has made one of six others:
people, beasts, wings, water, fire and houses. Each of them is one ray. Whoever tears them off is left with the eye.
Drawn at half size and shown at double. Everything stands on y = 24 and looks along -z."""
from ruin import *  # noqa: F401,F403
from ruin import AMBER, BALL, CHAR_, CLOT, DARK, HOLE, LIPS, MEAT, ROBE, STARS, V, beast, bone, bones, burntbone, bust, char, cinder, coals, corpse, cottage, curve, drowned, eye, face, fang_row, feathered, frame_matrix, gullet, hand, limb, lobe, log, look, meat, membrane, nightskin, pall, pelt, scaled, singer, solid_, spike, stare, tentacle, unit, vessel, worn_  # noqa: F401
from anatomy import frame_y

from anatomy import frame, ray_fin
from apex import HERD, HOOF, HORSE, WAX, villager  # noqa: F401
from brood import CORD, NERVE, RAW
from items import FIRE
from lords import pinion
from rig import Model, aim, euler, to_euler
import numpy as np

HIVEMIND = {}
R = 21      # of the eye
PI = np.pi


def ray(deg, r, z=0.0):
    """A point on the star. 0 is up, 90 is its left side (+x)."""
    a = np.radians(deg)
    return V(np.sin(a) * r, -np.cos(a) * r, z)


def lid(i=0):
    """Black, wet, and torn at the edge, as it looks from below."""
    def paint(f):
        f.fill(DARK, bias=.14 * np.sin(f.j * 1.3 + 2 * f.noise(f.P, 7, 950 + i)) + .04)
        f.fill(PALL, f.noise(f.P, 6, 955 + i) > .35, -.05)
        f.fill(CLOT, np.abs(f.noise(f.P, 6, 960 + i)) < .05)
    return paint


def sees(f, rim=.98, inner=.30, outer=.64):
    """The iris: it burns, and the hole in it is a star. The same one as in the sky."""
    if f.name != 'north':
        f.rgba[:] = 0
        return
    x, y = f.i - (f.w - 1) / 2, f.j - (f.h - 1) / 2
    r, a = np.hypot(x, y) / (15 if f.w > 25 else 15), np.arctan2(x, -y)
    f.fill(CLOT, r < rim, .05 * f.noise(f.P, 3, 5))
    f.fill(AMBER, r < rim - .09, -.42 + .36 * np.abs(np.sin(a * 12 + 2 * f.noise(f.P, 4, 6))) + .28 * (r - .4))
    w = np.abs((a / (PI / 4)) % 1 - .5) * 2  # eight points
    f.fill(CLOT, r < inner + (outer - inner) * w ** 1.25 + .07)
    f.fill(HOLE, r < inner + (outer - inner) * w ** 1.25)
    f.rgba[r >= rim] = 0


def sees2(f):
    """The hole goes in deeper than the eye is thick, so its middle stands out a little and swallows the light."""
    if f.name != 'north':
        f.rgba[:] = 0
        return
    x, y = f.i - (f.w - 1) / 2, f.j - (f.h - 1) / 2
    r, a = np.hypot(x, y) / 15, np.arctan2(x, -y)
    w = np.abs((a / (PI / 4)) % 1 - .5) * 2
    f.fill(HOLE)
    f.rgba[r >= .30 + .34 * w ** 1.25] = 0


def frame_z(o, up, az):
    """A plate that lies on a ball: its -z points outwards."""
    if abs(o[1]) > .97:
        up = V(-np.sin(np.radians(az)), 0, np.cos(np.radians(az))) * -np.sign(o[1])
    return frame(-o, up)


def folds(i=0):
    """What it thinks with."""
    def paint(f):
        n = np.sin(2.1 * f.noise(f.P, 6.5, 970 + i) * 2.4)
        f.fill(LUNG_, bias=.22 * n - .14)
        f.fill(DARK, n < -.86)
        f.fill(CLOT, np.abs(f.noise(f.P, 9, 975 + i)) < .035, .05)
    return paint


from brood import LUNG as LUNG_, upright  # noqa: E402


def arm(b, name, deg, i, amp=2.2):
    """One ray: the part everything of it hangs on, so that all of it can be torn off at once."""
    q = b.child(name, ray(deg, R + 1, 5))
    q.anim('sway', 'z', amp, .021, i * 1.05).anim('sway', 'x', amp * .8, .017, i * 1.9)
    return q


def stump(b, deg, i):
    """What is left where a ray was. The ray covers it as long as it is there."""
    s = b.child('stump', ray(deg, R + .5, 5), (0, 0, deg))
    s.mid(13, 6, 13, meat(DARK, bias=.04)).mid(10, 8, 10, meat(MEAT)).mid(5, 10, 5, bone(.2, .9, .6))
    for k in range(4):
        a = 2 * PI * k / 4 + i
        spike(s, (np.sin(a) * 4, -3, np.cos(a) * 4), (np.sin(a) * .5, -1, np.cos(a) * .5), 5 + k % 3, 1.8, 6, blood=.6)


def somebody(b, at):
    """The one it speaks with. It has kept him since the beginning."""
    v = b.child('speaker', at).anim('sway', 'z', 4, .027).anim('sway', 'x', 3, .021, 1)
    skin = corpse(3, .06)
    v.box(-4, -6, -2, 8, 7, 4, skin).box(-3, 1, -1.5, 6, 6, 3, skin).box(-3.5, 6, -2, 7, 3, 4, skin)
    for k in range(4):
        for x in SIDES:
            limb(v, 'rib', [(x * .6, -4.6 + 1.9 * k, -2.2), (x * 3.4, -4.4 + 1.9 * k, -2.5), (x * 4.4, -3.8 + 1.9 * k, 0)], [1, 1], bones(.2))
    v.box(-1.5, 1.4, -1.9, 3, 4, 1, solid_(HOLE))
    singer(v, (0, -7, -.6), (14, 0, 7), 7, 5, .9, False)
    for x in SIDES:  # hung up by its own nerves
        A = [V(x * 4.4, -5, 0), V(x * 10, -8 if x > 0 else -3, -3), V(x * 13, -17 if x > 0 else 4, -5)]
        parts = limb(v, 'arm', A, [2.6, 2.2], lambda j, n: corpse(8 + j, .1), joint=corpse(11), hinge=[('sway', 'z', x * 5, .027, 1), ('attack', 'x', -50)])
        hand(parts[-1], (0, np.linalg.norm(A[2] - A[1]) - .4, 0), (0, 90, 0), 1.0, corpse(9, .1), 12, attack=16)
        limb(v, 'nerve', curve([A[1], A[1] + V(x * 1, -8, 2), V(x * 7, -26, 6)], 3), [1], lambda j, n: solid_(NERVE), joint=solid_(NERVE), sway=2, speed=.027)
        limb(v, 'nerve', curve([V(x * 1.6, -13, 0), V(x * 3, -18, 2), V(x * 4, -27, 6)], 3), [1], lambda j, n: solid_(CORD), joint=solid_(CORD), sway=2, speed=.031)
        L = [V(x * 2, 8, 0), V(x * 2.6, 17, -2), V(x * 2.2, 26, 1)]
        legs = limb(v, 'leg', L, [3, 2.4], lambda j, n: corpse(14 + j, .12), joint=corpse(15), hinge=[('sway', 'x', 6, .033, x)])
        legs[-1].child('foot', (0, 8.6, 0), (28, 0, 0)).box(-1.2, 0, -1.2, 2, 4, 2, corpse(16))
    return v


def star_(stage=1):
    m = Model('stage1', seed=1401)
    b = m.root('body', (0, -52, 0)).anim('sway', 'py', 2.6, .021).anim('sway', 'z', 1.8, .013)

    # ---- the eye. It is the one from the sky
    e = b.child('gaze', (0, 0, 0)).anim('look', 'x', .7).anim('sway', 'y', 3, .017).anim('sway', 'x', 2, .023, 1)
    white = lambda f: (f.fill(BALL, bias=.03), f.fill(BALL, f.noise(f.P, 6, 941) > .3, -.2), f.fill(CLOT, np.abs(f.noise(f.P, 8, 940)) < .045, .05), f.fill(LIPS, f.P[..., 1] ** 2 > 210 + 60 * f.noise(f.P, 5, 942), -.05))
    rows = 11
    for k in range(rows):  # round, slice by slice
        y0 = -R + 2 * R * k / rows
        y = abs(y0 + R / rows)
        c = np.sqrt(max(R * R - y * y, 9))
        for u, v in ((1, .42), (.92, .72), (.72, .92), (.42, 1)):
            e.box(-c * u, y0, -c * v, int(round(2 * c * u)), 4, int(round(2 * c * v)), white)
    e.box(-15, -15, -R - .3, 30, 30, 3, sees)
    e.box(-11, -11, -R - .9, 22, 22, 1, sees2)
    for k in range(9):  # vessels that lie on it
        a = 2 * PI * k / 9 + .3
        o = V(np.sin(a), -np.cos(a), 0)
        limb(e, 'vessel', [o * 13.6 + V(0, 0, -18), o * 17.6 + V(0, 0, -13), o * 21 + V(0, 0, -4)], [1.4, 2], lambda j, n: vessel(CLOT), joint=vessel(CLOT))

    # ---- the lids: night on the outside. They lie round it like petals
    lids_ = b.child('lids', (0, 0, 0))
    for s in SIDES:
        l = lids_.child('lid', (0, 0, 0), (s * 4, 0, 0)).anim('sway', 'x', s * 5, .019).anim('aggro', 'x', s * 13).anim('attack', 'x', s * 8)
        for j in range(9):
            az = (j - 4) * 19.5
            edge = 12 + 27 * np.cos(np.radians(az * 1.05))  # an almond
            for i in range(4):
                el = edge + 9 + i * 20
                if el > 104:
                    break
                r = R + 3.4 + .7 * i + .5 * (j % 2)
                a, c = np.radians(az), np.radians(min(el, 96))
                o = V(np.sin(a) * np.cos(c), -s * np.sin(c), -np.cos(a) * np.cos(c))
                w = int(round(np.clip(2 * r * np.sin(np.radians(9.75)) * max(np.cos(c), .35) + 3, 6, 12)))
                q = l.child('fold', o * r, frame_z(o, V(0, -1, 0), az))
                q.box(-w / 2, -5.5, -1.5, w, 11, 4, lid(i + 5 * (s > 0) + j))
                if i == 0:  # its lashes are arms that want to be let in
                    parts = tentacle(q, (0, s * 4.6, -1), (.10 * (j - 4) / 4, s * -.1, -1), 3, 3 + (j * 5) % 3 * .8, 2.2, 1.6, (-s * 13, 0), 7, j * .9 + s, corpse(j + 20, .25), None, .031, attack=-s * 9)
                    hand(parts[-1], (0, 3.6, 0), (0, 90 * (j % 2), 0), .9, corpse(j + 21, .2), 14, phase=j)

    # ---- the socket all six have grown together in
    for i in range(18):
        a0, a1 = 20 * i, 20 * (i + 1)
        w = 11 + (i * 7) % 4
        limb(b, 'socket', [ray(a0, R + 3, 4), ray(a1, R + 3, 4)], [w], lambda j, n: (meat(DARK, bias=.05), meat(MEAT), corpse(i + 30, .4))[i % 3])
        if i % 2:
            spike(b, ray(a0, R + 7, -1), V(np.sin(np.radians(a0)), -np.cos(np.radians(a0)), -.9), 7 + i % 5, 2.6, 8, blood=.4)
        else:
            singer(b, ray(a0 + 6, R + 5.4, -3), (6, 0, a0 + 6 if a0 < 100 or a0 > 250 else a0 + 186), 5, i, .3 + .1 * (i % 4), False)

    # ---- behind it: what it thinks with, open to the night
    c = b.child('mind', (0, -2, 14))
    for k, (x, y, z, r) in enumerate(((-11, -6, 4, 11.5), (10, -8, 5, 12), (-9, 9, 6, 10), (9, 8, 4, 11), (-2, -1, 14, 10), (1, -17, 6, 8), (-19, 2, 3, 7), (18, 1, 4, 7.5), (0, 17, 7, 7))):
        lobe(c, 'lobe', (x, y, z), r, (1, 1, 1), folds(k), late=.22 * k, amount=.035)
    for k in range(6):
        a = 60 * k + 30
        P = curve([ray(a, 11, 12), ray(a, 23, 13), ray(a + 8, 30, 6)], 3)
        limb(c, 'vessel', P, [4.4, 3.8, 3.2], lambda j, n: vessel(MEAT if (j + k) % 2 else CLOT), joint=vessel(MEAT), sway=1.4, speed=.03, phase=k)
    for k in range(12):  # a broken crown, the first thing anybody saw of it
        a = 30 * k + 15
        d = unit(ray(a, 1) + V(0, 0, .25))
        q = b.child('crown', ray(a, R + 6, 8)).anim('sway', 'x', 1.6, .019, k)
        spike(q, (0, 0, 0), d, (34, 22, 44, 27)[k % 4], 4.6, 5 * (-1) ** k, 4, blood=.15)

    # ---- one: people
    q = arm(b, 'arm_people', 84, 0).anim('attack', 'x', -44).anim('attack', 'z', 12)
    A = [V(0, 0, 0), V(24, -12, -2), V(47, 3, -8), V(55, 30, -18)]
    parts = limb(q, 'arm', A, [15, 13, 11], lambda j, n: corpse(j + 30, .3), joint=corpse(33, .45))
    for j in (1, 2, 3):
        L = np.linalg.norm(A[j] - A[j - 1])
        for k in range(4):
            a = 2 * PI * k / 4 + .7 * j
            r = (15, 13, 11)[j - 1] * .46
            n_ = V(np.sin(a), 0, np.cos(a))
            up = unit(V(-n_[0] * .4, .8, -n_[2] * .4))
            bust(parts[j], n_ * r + V(0, L * (.2 + .2 * k), 0), to_euler(frame_matrix(up, np.cross(up, n_))), k + 5 * j, 5, k % 2 == 0)
    hand(parts[-1], (0, np.linalg.norm(A[3] - A[2]) - 1, 0), (-10, 70, 0), 4.2, corpse(40, .25), 11, 5, attack=22)

    # ---- two: beasts
    q = arm(b, 'arm_beasts', -128, 1).anim('attack', 'x', -34).anim('attack', 'z', -10)
    A = [V(0, 0, 0), V(-15, 8, -5), V(-21, 30, -13), V(-15, 54, -9)]
    parts = limb(q, 'arm', A, [16, 13, 9], lambda j, n: pelt(HERD[(0, 3, 0)[j]], j + 3, .3), joint=pelt(HERD[1], 6, .4))
    parts[-1].child('hoof', (0, 24, 0)).mid(13, 7, 13, lambda f: f.fill(HOOF, bias=np.where(f.j == 0, .2, 0) + .1 * f.noise(f.P, 3, 4))).mid(3, 8, 14, solid_(DARK), 0, (0, .6, 0))
    beast(parts[1], (-5, 12, -4), (-.3, .5, -1), 9, 1, 0)
    beast(parts[1], (4, 4, 6), (.4, .1, 1), 8, 2, 3)
    beast(parts[2], (3, 6, -6), (.5, .6, -1), 8, 3, 1)
    beast(parts[2], (-6, 18, 0), (-1, .5, -.3), 8, 4, 2)

    # ---- three: wings
    q = arm(b, 'arm_wings', -38, 2, 3)
    parts = pinion(q, -1, (0, 0, 2), (0, 14, 44), 66, 6, 3, [('sway', 'z', -10, .043), ('attack', 'z', 26), ('attack', 'y', -18)], .25)
    for k in range(3):  # on the bones, or they would stay behind when it beats
        way = np.linalg.inv(parts[k + 2].world()[:3, :3]) @ V(-.1, .1, -1)
        eye(parts[k + 2], V(0, 5, 0) + way * (2.6 - .3 * k), way, 4 - k * .5, AMBER)

    # ---- four: fire
    q = arm(b, 'arm_nether', 34, 3).anim('attack', 'x', -30).anim('attack', 'z', 16)
    A = [V(0, 0, 0), V(9, -22, -1), V(27, -38, -7), V(31, -60, -14)]
    parts = limb(q, 'arm', A, [15, 12, 9], lambda j, n: char(j + 5, .05, .2), joint=coals(3))
    for j in (1, 2, 3):
        L = np.linalg.norm(A[j] - A[j - 1])
        for k in range(3):
            a = 2 * PI * k / 3 + j
            o = V(np.sin(a), 0, np.cos(a))
            spike(parts[j], o * 5 + V(0, L * (.3 + .2 * k), 0), o + V(0, .5, 0), 11 - 2 * j, 2.8, 14, 3, blood=0)
        cinder(parts[j], (0, L * .6, -7 + j), (.1, .2, -1), 9 - j, j)
    for k in range(5):
        t = (k - 2) / 2
        spike(parts[-1], (t * 4, 21, 0), (t * .8, 1, -.3), 17 - 4 * abs(t), 3, 8, 4, blood=0)
    parts[-1].child('coal', (0, 21, 0)).anim('pulse', 'x', .06, .06).mid(9, 7, 9, coals(8))

    # ---- five: water
    q = arm(b, 'arm_water', 140, 4, 3)
    A = curve([V(0, 0, 0), V(12, 16, -4), V(33, 24, -10), V(43, 41, -6), V(33, 57, -12)], 7)
    parts = limb(q, 'arm', A, [15, 13.6, 12, 10.4, 8.8, 7, 5], lambda j, n: scaled(j + 3) if j % 3 else drowned(j, .2), joint=drowned(5, .3), sway=5, speed=.027, hinge=[('attack', 'z', -22)])
    for j in range(1, 8):
        L, w = np.linalg.norm(A[j] - A[j - 1]), (15, 13.6, 12, 10.4, 8.8, 7, 5)[j - 1]
        for x in SIDES:  # suckers with teeth in them
            c_ = parts[j].child('sucker', (x * w * .24, L * .5, -w / 2 - .4))
            s_ = max(2, int(round(w * .34)))
            c_.mid(s_ + 1, s_ + 1, 1, drowned(j + 9)).mid(s_, s_, 2, gullet(j)).mid(max(1, s_ - 2), max(1, s_ - 2), 3, bone(.3, 1, .4))
        if j < 6:
            ray_fin(parts[j], (0, L * .5, w * .4), [(-3, -4, w * .5 + 8), (0, 1, w * .5 + 11), (3, 7, w * .5 + 8)], 1.4, DROWN_, .2, 5, j)
    hand(parts[-1], (0, 7, 0), (0, 0, 0), 2, drowned(20), 20, attack=20)

    # ---- six: houses
    q = arm(b, 'arm_things', -84, 5).anim('attack', 'x', -38).anim('attack', 'z', -18)
    A = [V(0, 0, 0), V(-27, -13, -3), V(-58, -13, -8)]
    parts = limb(q, 'arm', A, [13, 11], lambda j, n: log(j + 2), joint=meat(MEAT))
    for j in (1, 2):
        for k in range(3):
            limb(parts[j], 'sinew', [V(5, 1 + 8 * k, -5), V(7.4, 6 + 8 * k, 0), V(5, 10 + 8 * k, 5)], [2, 2], lambda i_, n: vessel(MEAT), joint=vessel(CLOT))
        spike(parts[j], (0, 16, -5), (.2, -.2, -1), 9, 2.4, 4)
    L = np.linalg.norm(A[2] - A[1])
    parts[-1].box(-6.5, L - 6, -6.5, 13, 4, 13, iron(7))
    # the house hangs on the end of the arm, wherever that goes. HiveMindRenderer keeps the ring hanging down
    end = parts[-1].child('ring', (0, L - 4, 0), upright(A)).child('chain', (0, 4, 0)).anim('sway', 'z', 7, .027).anim('sway', 'x', 6, .023, 1).anim('attack', 'x', -30)
    for k in range(5):  # it swings one of them
        end.child('link', (0, 2 + 5.4 * k, 0), (0, 90 * (k % 2), 0)).box(-2.5, -3, -1, 5, 1, 2, iron(k)).box(-2.5, 2, -1, 5, 1, 2, iron(k)).box(-2.5, -2, -1, 1, 4, 2, iron(k)).box(1.5, -2, -1, 1, 4, 2, iron(k))
    cottage(end, (0, 52, 0), (4, 24, 5), 1, 11, 13)

    for k, a in enumerate((84, -128, -38, 34, 140, -84)):
        stump(b, a, k)

    # ---- what hung out of the sky
    for k in range(13):
        t = (k - 6) / 6
        long = 7 + (k * 5) % 4
        parts = tentacle(b, (t * 21, R - 2 - 9 * t * t, 6 + 4 * (k % 2)), (t * .22, 1, .02), long, 6, 3.6 - abs(t), 1.1, (1.4 * (-1) ** k, 0), 4, k * .8, (vessel(DARK_), lid(k), vessel(CLOT))[k % 3], None, .023)
        if k % 3 == 1:
            bust(parts[-2], (0, 5, 0), (180, 40 * k, 0), k, 4)
        elif k % 3 == 2:
            hand(parts[-1], (0, 5.5, 0), (0, 50 * k, 0), 1.3, corpse(k), 22)
    somebody(b, (0, R + 25, -15))
    return m


from hive import DARK as DARK_  # noqa: E402
from ruin import DROWN_, iron  # noqa: E402

HIVEMIND['hive_mind'] = [star_]
