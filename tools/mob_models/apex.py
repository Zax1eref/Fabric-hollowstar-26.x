"""What three grown parasites become when they melt into one. One form for each kind of host, and each is one idea, not a pile of parts.
Everything stands on y = 24 and looks along -z."""
from anatomy import *  # noqa: F401,F403
from anatomy import V, curve, frame_y, unit, wail
from flesh import *  # noqa: F401,F403
from hive import CLOT, DARK, GRISTLE, MEAT, PALE, meat, vessel
from items import AMBER
from rig import Model, aim, euler, to_euler
from voxel import Mat

APEX = {}
ROBE = Mat('#120c0e #21171a #33242a #47333a #5c454b', base=.45, noise=.2)
LIPS = Mat('#2a0d14 #4a1a22 #6e2c34 #934a4c #b46f68', base=.5, noise=.18)


def corpse(i=0, wound=.24):
    """Skin of somebody who has been dead for a while, with the seams where others were sewn on by growing."""
    def paint(f):
        f.fill(PALE, bias=.05 + .10 * f.noise(f.P, 9, 3 + i) + np.where((f.edge == 0) & (min(f.w, f.h) > 3), -.08, .02))
        f.fill(NECRO, f.noise(f.P, 5, 11 + i) > .55, -.05)
        f.fill(LIPS, f.noise(f.P, 4, 21 + i) > 1 - 2 * wound, -.05)
        f.fill(DARK, np.abs(f.noise(f.P, 7, 31 + i)) < .035)
    return paint


def rings():
    """The windpipe: rings of gristle with dark flesh between them."""
    def paint(f):
        f.fill(GRISTLE, bias=.12)
        f.fill(CLOT, f.j % 2 == 1, -.1)
    return paint


def mixed(i):
    return lambda j, n: vessel(MEAT) if (i + j) % 3 == 0 else corpse(i + 1, .16)


def worn(i):
    return lambda j, n: corpse(i + 3 * j, .3)


def hand(b, at, rot, s=1.0, skin=None, curl=8, fingers=4, attack=0, phase=0.0, flat=False):
    """A hand along +y. `flat` presses it on the ground."""
    skin = skin or corpse()
    h = b.child('hand', at, rot)
    h.mid(max(2, int(round(4 * s))), max(2, int(round(4 * s))), max(1, int(round(1.6 * s))), skin, 0, (0, 1.6 * s, 0))
    for i in range(fingers):
        x = (i - (fingers - 1) / 2)
        L = (3.4, 4.2, 4.0, 3.1)[i % 4] * s
        w = max(1, int(round(s)))
        f = h.child('finger', (x * 1.15 * s, 3.3 * s, 0), (curl, 0, -x * (9 if flat else 5))).anim('sway', 'x', 4, .06, i * .9 + phase)
        if attack:
            f.anim('attack', 'x', attack)
        f.box(-w / 2, 0, -w / 2, w, max(1, int(round(L * .6))), w, skin)
        f.child('finger', (0, L * .56, 0), (curl * 1.6, 0, 0)).anim('sway', 'x', 5, .06, i * .9 + phase - .5).box(-w / 2, 0, -w / 2, w, max(1, int(round(L * .6))), w, bone(.1, 1, .5), -.1)
    t = h.child('thumb', (-2.1 * s, 1.0 * s, 0), (curl, 0, 38))
    t.box(-.5, 0, -.5, max(1, int(round(s))), max(2, int(round(3.2 * s))), max(1, int(round(s))), skin)
    return h


HOLE = Mat('#020103 #060307 #0b060c #120a12', base=.4, noise=.2)
WAX = Mat('#5d4c4b #86726c #a8948a #c6b4a6 #dccdbd #ece1d2', base=.6, noise=.12)


def face(i=0, front=True):
    """The front of a head, painted as one piece: hollow eyes, sunken cheeks, no nose left."""
    def paint(f):
        f.fill(WAX, bias=.06 * f.noise(f.P, 6, 40 + i) + np.where(f.edge == 0, -.10, 0))
        f.fill(NECRO, f.noise(f.P, 4, 50 + i) > .72, -.02)
        if f.name != 'north' or not front:
            f.fill(LIPS, f.noise(f.P, 4, 60 + i) > .62)
            f.fill(DARK, np.abs(f.noise(f.P, 7, 31 + i)) < .03)
            return
        x, y = np.abs(f.i - (f.w - 1) / 2) / (f.w / 2), f.j / f.h
        f.fill(WAX, (y > .2) & (y < .8) & (np.abs(x - .5) < .36), -.22)
        f.fill(HOLE, ((x - .5) / .27) ** 2 + ((y - .5) / .27) ** 2 < 1)
        f.fill(HOLE, (x < .16) & (y > .76) & (y < .95))
        f.fill(CLOT, (np.abs(x - .5) < .13) & (y > .72) & (f.noise(f.P, 2, 70 + i) > -.35), .05)
    return paint


def singer(b, at, rot, s, i, wide=.5, hair=True):
    """A head that sings. The jaw hangs far too low."""
    h = b.child('head', at, rot).anim('sway', 'z', 5, .031, i * 1.3).anim('sway', 'x', 4, .043, i * .8).anim('look', 'x', .25)
    s = int(round(s))
    skull, skin = int(round(s * .8)), face(i, False)
    h.box(-s / 2, -skull, -s / 2, s, skull, s, face(i))
    h.box(-s / 2 + 1, -skull - 1, -s / 2 + 1, s - 2, 1, s - 2, skin)
    h.box(-s / 2 + .5, -.2, 0, s - 1, int(round(s * .5)), int(round(s * .45)), skin)  # what the jaw hangs on
    h.box(-s / 2 + 1, 0, -s * .1, s - 2, int(round(s * .62)), 1, lambda f: f.fill(HOLE))
    fang_row(h, (0, 0, -s / 2 + .15), (0, 0, 0), s - 2, 2, 1)
    drop = s * (.34 + .22 * wide)
    for x in SIDES:  # the cheeks tore when the mouth opened
        for k in range(2):
            h.child('cheek', (x * (s / 2 - .6), -.4, -s * (.36 - .3 * k)), (4, 0, x * -3)).box(-.5, 0, -.5, 1, int(round(drop + 1)), 1, flesh(base=MEAT)).anim('attack', 'z', x * -5)
    j = h.child('jaw', (0, drop, s * .08), (12 + 10 * wide, 0, 0)).anim('sway', 'x', 8, .043, i * 1.1).anim('attack', 'x', 16).anim('aggro', 'x', 9)
    j.box(-s / 2 + .5, 0, -s * .58, s - 1, max(2, int(round(s * .26))), int(round(s * .58)), skin)
    fang_row(j, (0, .1, -s * .56), (0, 0, 0), s - 2, 2, 1, up=True)
    tentacle(j, (0, .2, -s * .2), (0, -.2, -1), 3, max(2, int(s * .26)), 1.7, .8, (20, 3), 9, i, flesh(base=LIPS))
    if hair:
        for k in range(5):
            x = (k - 2) / 2
            h.child('hair', (x * s * .4, -skull - .6, s * .5), (5, 0, -x * 6)).anim('sway', 'x', 5, .05, k + i).box(-1, 0, 0, 2, int(round(s * (.8 + .3 * ((k * 3 + i) % 3)))), 0, membrane(ROBE, .3))
    return h


def choir(stage=5):
    """People. Necks like the pipes of an organ, each with a face that sings to the star. It prays with one pair of arms and walks on the others."""
    m = Model('people', seed=811)
    b = m.root('body', (0, -4, 0)).anim('sway', 'z', 1.8, .031).anim('sway', 'x', 1.2, .023, 1).anim('walk', 'z', 2.5, .3331)
    skin = corpse()

    # ---- the pillar: bodies that have grown into one
    for i, (at, w, h, d, turn) in enumerate((((0, 2, 1), 15, 10, 13, (0, 12, 0)), ((0, -7, 1), 17, 12, 12, (0, -8, 3)), ((0, -17, 1.5), 19, 11, 11, (0, 6, -3)), ((0, -25, 2.5), 21, 8, 9, (0, 0, 0)))):
        q = b.child('trunk', at, turn).anim('pulse', 'x', .012, .07, i * .7)
        q.mid(w, h, d - 3, meat() if i % 2 else skin).mid(w - 4, h + 1, d, meat(DARK, bias=.05) if i % 2 else skin)
    for i, (a, y, lean) in enumerate(((-52, -9, 12), (52, -11, 10), (-118, -6, 10), (118, -7, 8), (180, -10, 9))):  # the others, back to back
        r = np.radians(a)
        o = V(np.sin(r), 0, -np.cos(r))
        t = b.child('torso', o * 7.5 + V(0, y, 1), (0, -a, 0)).child('torso', (0, 0, 0), (lean, 0, 0)).anim('pulse', 'x', .02, .09, i * 1.3)
        t.box(-5, -8, -3, 10, 7, 5, corpse(i + 2)).box(-4.5, -1.5, -2.5, 9, 9, 4, corpse(i + 5, .4))
        for x in SIDES:
            for k in range(4):
                limb(t, 'rib', [(x * 4.4, -5 + k * 2.4, -1), (x * 4.6, -4.4 + k * 2.4, -3.6), (x * 1.0, -3.4 + k * 2.4, -4.0)], [1.1, .9], bones(.3))

    # ---- where the voices meet: a wound from the throat to the belly, with ribs like keys
    for i in range(8):
        y = -23 + i * 3.4
        w = 5.4 * np.sin(PI * (i + 1.2) / 9.6) + 1.5
        for x in SIDES:
            limb(b, 'key', [(x * (w + 2.6), y, -5), (x * (w + 1.6), y + .7, -8.4), (x * .7, y + 1.8, -9.6)], [1.7, 1.2], bones(.22), hinge=[('sway', 'y', x * 5, .062, i * .7), ('attack', 'y', x * -34), ('aggro', 'y', x * -12)])
    b.child('wound', (0, -11, -5.6)).box(-5, -13, 0, 10, 27, 1, maw)
    c = b.child('voice', (0, -12, -5.4)).anim('pulse', 'x', .09, .12)
    c.mid(5, 14, 3, meat(CLOT)).mid(3, 18, 2, vessel(MEAT))
    for i, (x, y, s) in enumerate(((0, -17, 4), (-1.2, -10.5, 3), (1.4, -5.5, 3))):
        eye(c, (x, y + 12, -1.6), (x * .1, 0, -1), s, AMBER)

    # ---- the pipes
    n = 9
    for i in range(n):
        x = (i - (n - 1) / 2) / ((n - 1) / 2)
        k = np.sqrt(max(0, 1 - .82 * x * x))
        front = i % 2 == 0
        root = V(x * 9, -27 + 3 * abs(x), 0 if front else 4)
        top = V(x * 23, -30 - (31 if front else 24) * k + (2 if front else -2), -2 if front else 6)
        P = curve([root, root * .55 + top * .45 + V(x * -3.4, 2, 3.2), top], 5)
        w = 3.3 if front else 2.8
        parts = limb(b, 'neck', P, [w * (1.25 - .08 * j) for j in range(5)], mixed(i), joint=meat(DARK, bias=.05), sway=2.2, speed=.031, phase=i * .55,
                     hinge=[('aggro', 'x', -7), ('attack', 'x', -16)])
        for j in range(1, 5):  # the windpipe shows through
            parts[j].box(-1, .4, -w * .62, 2, max(2, int(np.linalg.norm(P[j] - P[j - 1]) - 1)), 1, rings())
        L = np.linalg.norm(P[5] - P[4])
        d = unit(P[5] - P[4])
        e = parts[-1].child('nape', (0, L, 0), (180, 0, np.degrees(np.arctan2(d[0], -d[1])) * .7))
        singer(e, (0, 1, 0), (-34 - 6 * k + (8 if not front else 0), -x * 26, 0), 8 if front else 7, i, .5 + .5 * k)

    # ---- the hands that pray
    for x in SIDES:
        parts = limb(b, 'prayer', [(x * 9.5, -22, -2), (x * 15, -10, -9), (x * 1.1, -15, -20)], [4.2, 3.2], lambda j, c: corpse(7 + j), joint=skin, hinge=[('sway', 'x', 2, .031), ('attack', 'x', -30), ('attack', 'z', x * -34), ('aggro', 'z', x * -7)])
        w = V(x * 1.1, -15, -20) - V(x * 15, -10, -9)
        R = euler(*aim(w))
        up = R.T @ frame_matrix(V(0, -1, -.12), V(0, 0, x))
        hand(parts[-1], (0, np.linalg.norm(w) - .5, 0), to_euler(up), 1.35, corpse(9), 2, attack=-10)

    # ---- the hands it walks on
    spots = [(-148, 0), (-104, 1), (-62, 0), (-28, 1), (28, 0), (62, 1), (104, 0), (148, 1)]
    for i, (a, odd) in enumerate(spots):
        r = np.radians(a)
        o = V(np.sin(r), 0, -np.cos(r))
        far = 1.0 + .13 * odd
        hip, elbow, wrist = o * 6 + V(0, 3, 1), o * 19 * far + V(0, -9 - 3 * odd, 1), o * 23 * far + V(0, 26.4, 1)
        x = 1 if o[0] > 0 else -1
        parts = limb(b, 'leg', [hip, elbow, wrist], [4.6, 3.5], worn(i), joint=corpse(i, .5), hinge=[('walk', 'y', 13, .6662, PI * odd + i * .4), ('step', 'z', -x * 10, .3331, (PI * odd + i * .4) / 2)])
        spike(parts[2], (0, -.6, 1), (0, -.7, 1), 5, 1.6)
        w = wrist - elbow
        R = euler(*aim(w))
        hand(parts[-1], (0, np.linalg.norm(w) - .6, 0), to_euler(R.T @ frame_matrix(o * .98 + V(0, .2, 0), np.cross(o, V(0, 1, 0)))), 1.5, corpse(i + 1), 6, flat=True)

    # ---- what they were wearing
    robe(b, (0, 4, 1), 7.5, 6.5, 13, 17, 5, lambda f: f.fill(ROBE, bias=.12 * np.sin(f.i * 2.1) + np.where(f.j > f.h - 3, -.15, 0)), 10, membrane(ROBE, .4), 14)
    return m


WOOL = Mat('#3c3330 #5d524c #857871 #aa9d92 #c9beb1 #e2d9cc', base=.6, noise=.2)
HORSE = Mat('#1c100b #331d13 #4c2d1d #67402a #83583b', base=.5, noise=.2)
PIG = Mat('#4b242a #7a3f43 #a75f5e #c98479 #dfa898', base=.55, noise=.16)
COW = Mat('#120d0b #211814 #35271f #4d3a2e #6a5342', base=.45, noise=.2)
HOOF = Mat('#0e0a09 #1d1512 #30241e #493a30 #6b594a', base=.45, noise=.2)
HERD = (COW, PIG, WOOL, HORSE)


def pelt(mat, i=0, wound=.3):
    """The coat of an animal: worn, wet, and open where it was joined to the next one."""
    def paint(f):
        f.fill(mat, bias=.12 * f.noise(f.P, 5, 80 + i) + np.where((f.edge == 0) & (min(f.w, f.h) > 3), -.10, .02))
        if mat is COW:
            f.fill(WOOL, f.noise(f.P, 9, 85) > .28, -.06)
        f.fill(MEAT, f.noise(f.P, 5, 90 + i) > 1 - 2 * wound, -.06)
        f.fill(NECRO, f.noise(f.P, 5, 95 + i) > .66, -.05)
        f.fill(DARK, np.abs(f.noise(f.P, 6, 99 + i)) < .035)
    return paint


def beast(b, at, to, s, i, kind):
    """The head of an animal that was still alive when it was taken in."""
    mat, skin = HERD[kind], pelt(HERD[kind], i, .12)
    h = b.child('beast', at, look(to)).anim('sway', 'x', 7, .037, i * 1.7).anim('sway', 'y', 9, .029, i).anim('attack', 'x', -14)
    long = (1.0, .75, .8, 1.35)[kind]
    s = float(s)
    w, d = int(round(s * .9)), int(round(s * .8))
    h.box(-w / 2, -s * .5, -d, w, int(round(s * .8)), d + 2, skin)
    m, l = int(round(s * (.62, .56, .6, .5)[kind])), int(round(s * .8 * long))
    h.box(-m / 2, -s * .26, -d - l, m, int(round(s * .38)), l, skin if kind != 3 else bone(.1, 1, .3))
    fang_row(h, (0, s * .12, -d - l + .1), (0, 0, 0), m, 2, 1)
    for x in SIDES:
        fang_row(h, (x * (m / 2 - .05), s * .12, -d - l / 2), (0, 90 * x, 0), l, 2, 1)
        h.child('socket', (x * w * .5, -s * .26, -d * .66), (0, x * 90, 0)).box(-1.5, -1, -.35, 3, 2, 1, lambda f: f.fill(HOLE))
        q = h.child('ear', (x * w * .46, -s * .38, 0), (0, 0, x * 62)).anim('sway', 'z', 9, .05, i + x)
        q.box(-1, -s * .5, -.5, 2, int(round(s * .5)), 1, skin)
        if kind == 0:
            horn(h, (x * w * .42, -s * .46, -d * .3), (x, -.35, -.2), s * 1.1, 2.4, 0, 3, x * -26)
        if kind == 2:
            for k in range(5):
                a = k * .95
                h.child('curl', (x * (w * .5 + 1.4), -s * .3 + np.sin(a) * s * .32 - .6, -d * .4 - np.cos(a) * s * .32), (np.degrees(a) * -1, 0, 0)).mid(max(1, 3 - k // 2), max(1, 3 - k // 2), 4, bone(k / 5, (k + 1) / 5, .1))
    if kind == 1:
        h.child('snout', (0, -s * .08, -d - l)).box(-m / 2 - .5, -s * .2, -1, m + 1, int(round(s * .4)), 1, lambda f: (f.fill(PIG, bias=.12), f.fill(HOLE, (np.abs(f.i - (f.w - 1) / 2) > .9) & (np.abs(f.i - (f.w - 1) / 2) < 2) & (f.j == f.h // 2)) if f.name == 'north' else None))
    j = h.child('jaw', (0, s * .16, -d * .3), (30, 0, 0)).anim('sway', 'x', 9, .041, i * 1.3).anim('attack', 'x', -22).anim('aggro', 'x', 8)
    j.box(-m / 2, 0, -d * .7 - l * .92, m, max(2, int(round(s * .2))), int(round(d * .7 + l * .92)), skin)
    fang_row(j, (0, .1, -d * .7 - l * .92 + .1), (0, 0, 0), m, 2, 1, up=True)
    tentacle(j, (0, .2, -d * .6), (0, .15, -1), 4, max(2, int(l * .4)), max(1.6, m * .4), 1, (11, 5), 8, i, flesh(base=LIPS))
    return h


def leg(b, at, out, along, l, i, kind, w=3.2):
    """A leg with a hoof, pointing away from the hub. The knee gives when it is on the ground."""
    at, out, along = V(*at), unit(out), unit(along)
    knee = at + out * l * .5 + along * l * .2
    foot = at + out * l
    parts = limb(b, 'leg', [at, knee, foot], [w, w * .72], lambda j, n: pelt(HERD[kind], i, .4) if j == 0 else pelt(HERD[kind], i + 1, .14), joint=pelt(HERD[kind], i, .2), hinge=[('sway', 'x', 4, .043, i * .9), ('walk', 'x', 9, .6662, i * 1.1)])
    L = np.linalg.norm(foot - knee)
    parts[-1].child('hoof', (0, L - 1.2, 0)).mid(int(round(w + 1)), 3, int(round(w + 1)), lambda f: f.fill(HOOF, bias=np.where(f.j == 0, .2, 0) + .1 * f.noise(f.P, 2, 4)))
    return parts


def wheel(stage=5):
    """Beasts. A herd that fled in every direction at once, and grew together. It rolls on its own legs, round an eye that never turns."""
    m = Model('beasts', seed=812)
    b = m.root('body', (0, -20, 0)).anim('sway', 'z', 2.4, .027)
    R, n, off = 28.0, 10, 8.5
    t = b.child('wheel').anim('roll', 'x', np.degrees(1), 16 / 44)  # its feet stay where they touch the ground

    def spot(a, r):
        """A place on the wheel; a = 0 is on top, and then it goes to the front."""
        return V(0, -np.cos(a) * r, -np.sin(a) * r)

    for side in SIDES:
        for i in range(n):
            k = i * 2 + (side > 0)
            a = 2 * PI * (i + .25 * side) / n
            kind = (i * 3 + (side > 0) * 2) % 4
            o, s = spot(a, 1), spot(a + PI / 2, 1)
            q = t.child('carcass', o * R + V(side * off, 0, 0), to_euler(frame_matrix(-o, V(1, 0, 0)))).anim('pulse', 'x', .018, .08, k * 1.3)
            wide, deep = 7 + k % 2, 7 + (k * 7) % 3
            q.mid(wide, deep, 15, pelt(HERD[kind], k)).mid(wide - 2, deep + 1, 13, pelt(HERD[kind], k))
            seam = 2 * PI * (i + .5 + .25 * side) / n
            tumour(t, spot(seam, R) + V(side * off, 0, 0), 4.4, meat(fat=.2), .03, k, seed=k, squash=.9)
            # each carcass is open on the outer side
            for j in range(4):
                c = a + (j - 1.5) * .105
                limb(t, 'rib', [spot(c, R - 4) + V(side * (off + 3), 0, 0), spot(c, R - 1) + V(side * (off + 6.4), 0, 0), spot(c, R + 3.4) + V(side * (off + 4.4), 0, 0)], [1.2, .9], bones(.3))
            leg(t, spot(a, R + 2.5) + V(side * (off + (1.5 if i % 2 else -1)), 0, 0), o + V(side * .08, 0, 0), s * (1 if i % 2 else -1), 13.2 + (k * 3) % 2, k, kind, 3.6)
    for i in range(6):  # six of them are still awake
        side = 1 if i % 2 else -1
        a = 2 * PI * (i + .35) / 6
        beast(t, spot(a, R + 1) + V(side * (off + 3.5), 0, 0), V(side * .75, 0, 0) + spot(a + .95, 1.0), 10, i, (0, 3, 1, 2, 3, 0)[i])

    # ---- between the two rims: spines, like the rungs of a cage
    for i in range(0, n):
        a = 2 * PI * (i + .1) / n
        o = spot(a, R + .5)
        limb(t, 'rung', [o + V(-off + 2, 0, 0), o + V(-2.6, 0, 0) + spot(a, 1.8), o + V(2.6, 0, 0) + spot(a, 1.8), o + V(off - 2, 0, 0)], [2.2, 1.8, 2.2], bones(.2))
        for x in (-2.6, 2.6):
            spike(t, o + V(x, 0, 0) + spot(a, 1.6), spot(a, 1) + V(x * .08, 0, 0), 4.5, 1.4)
        if i % 2 == 0:  # sinews to the hub, stretched like spokes
            for side in SIDES:
                c = a + side * .16
                limb(t, 'sinew', curve([spot(c, R - 3) + V(side * off, 0, 0), spot(c + .16, R * .62) + V(side * (off - .5), 0, 0), spot(c + .42, 7) + V(side * 7, 0, 0)], 4), [3.6, 2.4, 1.9, 2.8], strands, sway=1.5, speed=.04, phase=i)

    # ---- the hub does not turn
    from hive import BALL, lids, stare
    h = b.child('hub').anim('pulse', 'x', .02, .11)
    for w, hh, d in ((13, 12, 12), (11, 15, 11), (11, 11, 15), (12, 14, 10)):
        h.mid(w, hh, d, meat(fat=.12))
    e = h.child('gaze', (0, 0, -1)).anim('look', 'x', .8)
    e.mid(13, 13, 3, maw, 0, (0, 0, -6))
    e.box(-6, -6, -13, 12, 12, 8, stare(9))
    for w, hh in ((9, 14), (14, 9)):
        e.box(-w / 2, -hh / 2, -12, w, hh, 7, solid(BALL, -.06))
    lids(e, (0, 0, -3.5), 8.6, meat(DARK, bias=.06), 26)
    for x in SIDES:
        h.child('axle', (x * 7.5, 0, 0)).mid(4, 10, 10, meat(DARK, bias=.05)).mid(4, 7, 13, meat(DARK, bias=.05)).mid(4, 13, 7, meat(DARK, bias=.05))
        singer(h, (x * 11, 2, 0), (0, -x * 90, 0), 7, 3 + x, .4, hair=False)
    return m


def strands(j, n):
    return vessel(MEAT if j % 2 else CLOT)


VEIL = Mat('#1a0b14 #321422 #4f2133 #713548 #97525f #bd7b7c', base=.5, noise=.2)
PLUME = Mat('#08090e #11131c #1d202d #2d3143 #42485e', base=.45, noise=.22)


def skinveil(i=0, holes=.12, ragged=True):
    """Skin that was stretched until light comes through, with the shadows of veins. The lower edge is torn."""
    def paint(f):
        f.fill(VEIL, bias=.10 * f.noise(f.P, 8, 110 + i) + .10 * np.sin(f.i * .9))
        f.fill(CLOT, np.abs(f.noise(f.P, 9, 120 + i)) < .045, .05)
        f.fill(NECRO, f.noise(f.P, 7, 130 + i) > .6)
        gone = f.noise(f.P, 5, 140 + i) > 1 - 2.2 * holes
        if ragged:
            gone |= f.j > f.h - 1 - 2.5 * (1 + f.noise(f.P, 2.2, 150 + i))
        f.rgba[gone] = 0
    return paint


def feathered(i=0):
    def paint(f):
        f.fill(PLUME, bias=.16 * np.sin(f.j * 1.1 + 2 * f.noise(f.P, 5, i)) + np.where(np.abs(f.i - (f.w - 1) / 2) < .6, .2, 0))
        f.fill(NECRO, f.noise(f.P, 6, 160 + i) > .62)
        f.rgba[(f.j > f.h - 1 - 1.8 * (1 + f.noise(f.P, 1.6, 170 + i)))] = 0
    return paint


def shroud(stage=5):
    """Wings. Everything that could fly, spread out into one canopy. It hangs in the air, quite still, and then it comes down over somebody."""
    m = Model('wings', seed=813)
    b = m.root('body', (0, -18, 0)).anim('sway', 'py', 1.6, .045).anim('sway', 'x', 2, .027).anim('sway', 'z', 2.4, .021, 1)
    n = 9

    # ---- the crown: where the shoulders of all of them meet
    c = b.child('crown').anim('pulse', 'x', .015, .08)
    for w, h, d, y in ((13, 6, 13, -1), (17, 4, 17, 1), (9, 5, 9, -5)):
        c.mid(w, h, d, meat(DARK, bias=.05) if w == 17 else meat(fat=.1), 0, (0, y, 0))
    for i in range(n):  # shoulder blades
        a = 2 * PI * (i + .5) / n
        o = V(np.sin(a), 0, -np.cos(a))
        limb(c, 'blade', [o * 3 + V(0, -5, 0), o * 8 + V(0, -10, 0), o * 13 + V(0, -5, 0)], [3, 2.2], bones(.25))

    # ---- the canopy: long fingers, and between them skin
    for i in range(n):
        a = 2 * PI * i / n
        turn = -np.degrees(a)
        far = 1.0 + .12 * ((i * 4) % 3 - 1)
        w = b.child('finger', V(np.sin(a), 0, -np.cos(a)) * 7 + V(0, -1, 0), (0, turn, 0)).anim('sway', 'x', 5, .05, i * .55).anim('attack', 'x', 46).anim('aggro', 'x', -9)
        pts = curve([V(0, 0, 0), V(0, -5, -13 * far), V(0, 2, -27 * far), V(0, 17, -35 * far)], 5)
        parts = limb(w, 'bone', pts, [3.4, 2.8, 2.3, 1.8, 1.3], bones(.24), joint=meat(MEAT), sway=2.4, speed=.05, phase=i * .55)
        claw(parts[-1], (0, np.linalg.norm(pts[-1] - pts[-2]) - .5, 0), (0, 1, .3), 6, 1.8)
        # skin hangs from every piece of the finger, and each piece moves with its own bone
        gap = 2 * PI / n
        for j in range(1, 6):
            L = np.linalg.norm(pts[j] - pts[j - 1])
            r = 7 + abs(pts[j - 1][2]) * .5 + abs(pts[j][2]) * .5
            wide = r * gap * .53
            for side in SIDES:
                q = parts[j].child('veil', (side * .4, 0, .3), (0, side * (10 + 3 * j), 0)).anim('sway', 'y', side * 3, .05, i * .55 - j * .5)
                k = int(round(wide))
                q.box(0 if side > 0 else -k, -.6, 0, k, int(round(L + 1.6)), 0, skinveil(i * 7 + j, .05 + .03 * j, j == 5))
        # feathers that are left along the edge
        for j in (3, 4, 5):
            for side in SIDES:
                q = parts[j].child('plume', (side * .8, 1.5, 1), (-28, 0, side * -(34 + 6 * j))).anim('sway', 'x', 5, .06, i + j)
                q.box(-1.5, 0, 0, 3, 13 - j, 0, feathered(i + j))
        # what it caught before hangs under it
        if i % 3 == 1:
            hangs = parts[3].child('cord', (0, 4, 2), (90 - 20, 0, 0)).anim('sway', 'x', 7, .037, i).anim('sway', 'z', 6, .029, i * 2)
            tentacle(hangs, (0, 0, 0), (0, 1, 0), 4, 4, 1.7, 1.1, (2, 0), 3, i, vessel(CLOT))
            d = hangs.child('caught', (0, 15, 1), (6, i * 40, 0))
            d.box(-3, 0, -2, 6, 9, 4, wrapped(i)).box(-2.5, 9, -1.5, 5, 9, 3, wrapped(i + 1), -.1).box(-2.5, -5, -2.5, 5, 5, 5, wrapped(i + 2), -.1)

    # ---- under the canopy: a long neck of vertebrae that hangs down, and what it eats with
    P = curve([V(0, 3, 0), V(0, 12, 3), V(0, 22, 1), V(0, 30, -5)], 6)
    neck = limb(b, 'neck', P, [6, 5.4, 4.8, 4.4, 4, 3.6], lambda j, k: vessel(MEAT) if j % 2 else bone(.1, .9, .4), joint=meat(DARK), sway=3.4, speed=.041, hinge=[('look', 'x', .5), ('attack', 'x', -26)])
    for j in range(1, 7):
        for x in SIDES:
            rib(neck[j], (x * 2.4, 1.5, 0), (x, .35, -.35), 3, 3, 1.3, 18, 0, 3, j)
    h = neck[-1].child('head', (0, np.linalg.norm(P[-1] - P[-2]) + .5, 0), to_euler(np.linalg.inv(neck[-1].world()[:3, :3]) @ euler(14, 0, 0))).anim('look', 'x', .5)
    h.box(-4.5, -4, -5, 9, 8, 10, bone(.0, .9, .25)).box(-3.5, -5, -3, 7, 1, 7, bone(.3, 1, .1))
    for x in SIDES:
        h.child('socket', (x * 4.4, -1, -2)).box(-.4, -2.2, -2, 1, 4, 4, lambda f: f.fill(HOLE))
        eye(h, (x * 4.6, -.8, -1.8), (x, 0, -.25), 2, AMBER, lid=False)
        tentacle(h, (x * 3, -4, 4), (x * .5, -1, .5), 5, 4, 1.8, .8, (12, x * -6), 9, x, vessel(DARK), 'bone', .06)
    # a beak that opens in four
    for i, (x, y) in enumerate(((0, -1), (1, 0), (0, 1), (-1, 0))):
        q = h.child('beak', (x * 2.6, y * 2.4, -5), (0, 0, i * 90)).child('beak', (0, 0, 0), (-13, 0, 0)).anim('sway', 'x', -5, .06, i).anim('attack', 'x', -34).anim('aggro', 'x', -13)
        q.box(-2.5, -1.4, -8, 5, 3, 8, bone(.2, 1, .2)).box(-1.5, -1, -13, 3, 2, 5, bone(.5, 1, .0)).box(-.5, -.3, -16, 1, 1, 3, bone(.8, 1, 0))
        for j in range(3):
            spike(q, (0, 1, -3 - 3 * j), (0, 1, -.5), 2.6, 1.1)
    h.mid(5, 5, 1, maw, 0, (0, 0, -5.2))
    tentacle(h, (0, 0, -5), (0, .2, -1), 5, 4, 2, 1, (9, 4), 12, 0, flesh(base=LIPS), 'bone', .07, attack=-9)

    # ---- the legs of birds, folded, all with their claws out
    for i in range(7):
        a = 2 * PI * (i + .5) / 7
        o = V(np.sin(a), 0, -np.cos(a))
        L = 1 + .25 * (i % 3)
        parts = limb(b, 'leg', [o * 7 + V(0, 2, 0), o * 12 * L + V(0, 9, 0), o * 8 * L + V(0, 20 * L, 0)], [3, 1.8], lambda j, k: feathered(i) if j == 0 else bone(.2, .9, .35), joint=meat(DARK), sway=5, speed=.043, phase=i * 1.2, hinge=[('attack', 'x', 26 * np.cos(a)), ('attack', 'z', -26 * np.sin(a))])
        e = np.linalg.norm(o * 8 * L + V(0, 20 * L, 0) - o * 12 * L - V(0, 9, 0))
        for j in range(4):
            claw(parts[-1], (0, e - .5, 0), (np.sin(j * PI / 2 + .6) * .8, 1, np.cos(j * PI / 2 + .6) * .8), 6, 1.5, 20, attack=-14)
    # eyes on the upper side: it was made to be seen from below, but it watches the sky as well
    for i in range(5):
        a = 2 * PI * i / 5 + .3
        eye(c, (np.sin(a) * 4, -5.4, -np.cos(a) * 4), (np.sin(a) * .8, -1, -np.cos(a) * .8), 3 if i % 2 else 2, AMBER)
    return m


def wrapped(i):
    """Somebody in a cocoon of skin."""
    def paint(f):
        f.fill(VEIL, bias=.10 + .14 * np.sin((f.P[..., 1] + .6 * f.P[..., 0]) * 1.4 + i))
        f.fill(CLOT, np.abs(f.noise(f.P, 5, 180 + i)) < .06)
        f.fill(PALE, f.noise(f.P, 4, 190 + i) > .6)
    return paint


SCALES = Mat('#0a1114 #142126 #20343a #30494e #486566 #6d8a83', base=.45, noise=.2)
DROWN = Mat('#1f2a2b #37494a #55696a #76898a #9caaa5 #c0c8bd', base=.52, noise=.18)
BROWN = Mat('#1a100b #2f1e14 #48301f #61432c #7a583c', base=.5, noise=.14)
TAN = Mat('#5a382a #82553f #a87558 #c4947a #d9b196', base=.6, noise=.08)


def drowned(i=0, wound=.12):
    """Skin that was under water for weeks."""
    def paint(f):
        f.fill(DROWN, bias=.10 * f.noise(f.P, 7, 200 + i) + np.where((f.edge == 0) & (min(f.w, f.h) > 3), -.09, .02))
        f.fill(SCALES, f.noise(f.P, 5, 210 + i) > .5, .05)
        f.fill(LIPS, f.noise(f.P, 4, 220 + i) > 1 - 2 * wound)
        f.fill(DARK, np.abs(f.noise(f.P, 7, 230 + i)) < .04)
    return paint


def scaled(i=0, belly=0.0):
    def paint(f):
        shingle = (f.i + (f.j // 2) * 2) % 4 == 0
        f.fill(SCALES, bias=np.where(shingle, .16, 0) + np.where(f.j % 2 == 0, -.07, .04) + .12 * f.noise(f.P, 9, 240 + i))
        f.fill(MEAT, f.noise(f.P, 6, 250 + i) > .62, -.1)
        f.fill(NECRO, f.noise(f.P, 5, 260 + i) > .74)
        if belly:
            f.fill(DROWN, f.P[..., 1] > belly + 2 * f.noise(f.P, 4, 270 + i), .05)
    return paint


def gum(i=0):
    """The rim of a jaw: scales outside, raw gum where the teeth stand."""
    def paint(f):
        f.fill(SCALES, bias=np.where((f.i + (f.j // 2) * 2) % 4 == 0, .16, 0) + .12 * f.noise(f.P, 6, 290 + i) - .08)
        if f.name in ('up', 'down'):
            f.fill(LIPS, (f.P[..., 1] < 21) & (f.noise(f.P, 4, 300 + i) > -.45), -.05)
            f.fill(CLOT, (f.P[..., 1] < 21) & (np.abs(f.noise(f.P, 4, 310 + i)) < .12))
        else:
            f.fill(LIPS, (f.j < 2 + 1.5 * f.noise(f.P, 3, 320 + i)), -.1)
        f.fill(NECRO, f.noise(f.P, 5, 330 + i) > .66)
    return paint


def gullet(i=0):
    """The inside of a mouth: wet, ridged, with small hooks that point inwards."""
    def paint(f):
        f.fill(LIPS, bias=.10 * np.sin(f.P[..., 2] * 1.1 + .8 * f.noise(f.P, 5, i)) - .1)
        f.fill(CLOT, np.abs(f.noise(f.P, 6, 280 + i)) < .08)
        f.fill(HOLE, (np.abs(np.sin(f.P[..., 2] * .55)) < .12))
    return paint


def villager(b, at, i=0):
    """What it wants you to see. From the front it is nearly right."""
    v = b.child('bait', at).anim('sway', 'z', 3.5, .034).anim('sway', 'x', 2, .027, 1)
    cloth = lambda f: (f.fill(BROWN, bias=.10 * np.sin(f.i * 1.7) + np.where(f.j > f.h - 4, -.14, 0)), f.fill(SCALES, (f.j > f.h - 6 - 3 * f.noise(f.P, 3, 5)), -.1))  # wet from below
    v.box(-4, -12, -3, 8, 12, 6, cloth).box(-4.5, -9, -3.5, 9, 14, 7, cloth, .1)
    # the back is missing
    v.box(-3, -11, 3.1, 6, 14, 1, gullet(1))
    for k in range(5):
        for x in SIDES:
            limb(v, 'rib', [(x * 4.2, -9.5 + 2.6 * k, 2.6), (x * 4.0, -9 + 2.6 * k, 5.4), (x * 1.6, -8.4 + 2.6 * k, 6.8)], [1, .8], bones(.35))
    h = v.child('head', (0, -12, 0), (4, 0, 9)).anim('sway', 'y', 9, .021).anim('look', 'x', .7)

    def mask(f):
        f.fill(TAN, bias=np.where(f.edge == 0, -.08, 0) + .05 * f.noise(f.P, 5, 7))
        f.fill(DROWN, f.noise(f.P, 5, 8) > .5, -.1)
        if f.name == 'north':
            f.fill(HOLE, (np.isin(f.i, (1, 2, 5, 6))) & (f.j == 4))
            f.fill(BALL_, (np.isin(f.i, (1, 6))) & (f.j == 4), -.2)
            f.fill(BROWN, (f.j == 3) & (f.i > 0) & (f.i < f.w - 1))
            f.fill(HOLE, (f.j == 8) & (f.i > 1) & (f.i < f.w - 2))
    h.box(-4, -10, -4, 8, 10, 8, mask)
    h.box(-1, -4, -6, 2, 4, 2, solid(TAN, -.05))
    # it waves
    for x in SIDES:
        up = x > 0
        pts = [(x * 4.5, -10, 0), (x * 9, -8 if up else -4, -1), (x * 9.5, -17 if up else 2, -2.5)]
        parts = limb(v, 'arm', pts, [3.4, 2.8], lambda j, n: cloth, hinge=[('sway', 'z', x * 5, .034, 1)])
        if up:
            parts[-1].anim('sway', 'z', 17, .09)
        hand(parts[-1], (0, 8.6, 0), (0, 90, 0), .75, lambda f: f.fill(TAN, bias=.05), 5)
    return v


from hive import BALL as BALL_  # noqa: E402


def lure(stage=5):
    """Fish. It digs itself in and waits with its jaws open flat on the ground. What stands in the middle is part of it."""
    m = Model('water', seed=814)
    b = m.root('body', (0, 0, 8)).anim('sway', 'y', 1.6, .029)
    C = V(0, 21, -17)  # where the jaws meet
    R = 20.0

    # ---- the trap: two jaws that lie open like the pages of a book
    for x in SIDES:
        t = b.child('trap', C).anim('attack', 'z', -x * 82).anim('aggro', 'z', -x * 9).anim('sway', 'z', x * 1.4, .037)
        n = 7
        for i in range(n):
            a = -PI / 2 + PI * (i + .5) / n  # from the front to the throat
            o = V(x * np.cos(a), 0, np.sin(a))
            s = V(-x * np.sin(a), 0, np.cos(a))
            seg = t.child('jaw', o * R, to_euler(np.stack([o, V(0, 1, 0) if x > 0 else V(0, 1, 0), np.cross(o, V(0, 1, 0))], 1)))
            seg.mid(5, 5, 10, gum(i)).mid(4, 6, 8, gum(i + 9))
            for k in range(3):
                c = a + (k - 1) * PI / n / 3
                p = V(x * np.cos(c), 0, np.sin(c))
                L = (7, 11, 8)[(i * 2 + k) % 3]
                spike(t, p * (R - 1.5 + 2 * (k % 2)) + V(0, -2, 0), -p * .34 + V(0, -1, 0), L, 2.3, -5, 3, .16)
        # the floor of the mouth
        for i in range(5):
            z = (i - 2) * 6.6
            w = np.sqrt(max(0, (R - 1) ** 2 - z * z))
            t.child('floor', (0, .6, z)).box(0 if x > 0 else -int(w), -1, -3.4, int(w), 2, 7, gullet(i))
            for k in range(2):
                spike(t, (x * w * (.35 + .32 * k), -.6, z + 2 * (k - .5)), (-x * .8, -1, .3), 3.6, 1.2)
        fold = [(x * 3, -.5, -R + 3), (x * 6, -2.5, -8), (x * 5, -2.5, 6), (x * 2.5, -1, R - 5)]
        limb(t, 'vein', curve(fold, 5), [1.6] * 5, lambda j, k: vessel(CLOT), sway=1, speed=.04)

    # ---- the bait on its stalk
    stalk = limb(b, 'stalk', curve([C + V(0, 2, 15), C + V(0, -3, 7), C + V(0, -2, 0), C + V(0, -6, -1)], 5), [6, 5, 4.4, 4, 4.4], lambda j, k: vessel(MEAT if j % 2 else CLOT), joint=meat(), sway=1.6, speed=.034, hinge=[('attack', 'y', 14)])
    end = stalk[-1]
    turn = to_euler(np.linalg.inv(end.world()[:3, :3]))
    villager(end.child('bait', (0, np.linalg.norm(V(0, -4, -1)) * .6, 0), turn), (0, -4, 0))
    for i in range(7):  # it holds on to its own bait
        a = 2 * PI * i / 7
        tentacle(end, (np.sin(a) * 2, 1, np.cos(a) * 2), (np.sin(a) * .9, .8, np.cos(a) * .9), 4, 3, 1.8, .8, (-24, 0), 6, i, vessel(MEAT))

    # ---- the body behind it: a fish that walks
    P = curve([V(0, 15, 2), V(0, 9, 13), V(0, 11, 27), V(0, 16, 40), V(0, 19, 53)], 7)
    W = [23, 24, 21, 17, 12, 8, 5]
    trunk = limb(b, 'trunk', P, W, lambda j, k: scaled(j, 4), sway=1.3, speed=.037, flat=.72, joint=None)
    for j in range(1, 7):
        L = np.linalg.norm(P[j] - P[j - 1])
        for x in SIDES:  # gills, that open and close
            if j < 4:
                for k in range(2):
                    q = trunk[j].child('gill', (x * W[j - 1] * .5, 1.5 + k * L * .45, 0), (0, 0, x * -16)).anim('sway', 'z', x * 11, .06, j * .9 + k * .5)
                    q.box(-.5, 0, -5, 1, int(L * .5), 9, scaled(j + 3))
                    trunk[j].child('slit', (x * (W[j - 1] * .5 + .1), 2 + k * L * .45, 0)).box(-.2, 0, -4, 1, 2, 7, maw)
        k = 13 - 1.5 * j
        spike(trunk[j], (0, L * .5, W[j - 1] * .36), (0, .55, 1), k, 2.6, -8)
        spike(trunk[j], (0, 0, W[j - 1] * .36), (0, .45, 1), k * .8, 2.0, -8)
        q = trunk[j].child('sail', (0, 0, W[j - 1] * .3)).anim('sway', 'y', 5, .05, j)
        q.box(0, -1, 0, 0, int(L + 2), int(k * .75), membrane(SCALES, .16))
    tail = trunk[-1].child('tail', (0, np.linalg.norm(P[-1] - P[-2]), 0)).anim('sway', 'x', 9, .043)
    for x in SIDES:
        for k in range(3):
            q = tail.child('ray', (0, 0, 0), (0, 0, x * (14 + 20 * k)))
            q.box(-.5, 0, -.5, 1, 15 - 2 * k, 1, bone(.2, 1, .2)).box(0 if x > 0 else -4, 1, 0, 4, 13 - 2 * k, 0, membrane(SCALES, .2))
    # the brow: low, wide, with eyes that look at the bait, and then at you
    brow = b.child('brow', (0, 9, -1), (12, 0, 0))
    brow.mid(24, 8, 9, scaled(9)).mid(20, 10, 8, scaled(9))
    for x in SIDES:
        e = brow.child('mound', (x * 8.6, -5, -2), (0, x * -14, x * 10)).anim('look', 'x', .35)
        e.mid(8, 8, 8, scaled(12))
        eye(e, (0, -.4, -4), (0, -.1, -1), 5, AMBER)
        tentacle(brow, (x * 11.5, 2, -3), (x, .2, -.6), 6, 4, 2.2, .8, (6, x * 7), 9, x, vessel(DARK), None, .05)
    for k in range(5):
        spike(brow, ((k - 2) * 4.4, -4.6, 0), ((k - 2) * .16, -1, .5), 6 + 2 * (k % 2), 1.8, 9)

    # ---- the ones it caught pull it along
    for i in range(6):
        x, k = (1 if i % 2 else -1), i // 2
        hip, elbow, wrist = V(x * (11 - 1.5 * k), 13 + k, 6 + 11 * k), V(x * (24 - 2 * k), 1 + 2 * k, 1 + 13 * k), V(x * (29 - 3 * k), 23.4, -5 + 16 * k)
        parts = limb(b, 'leg', [hip, elbow, wrist], [5 - .5 * k, 3.6 - .3 * k], lambda j, n: drowned(3 + j), joint=drowned(5, .4), hinge=[('walk', 'y', 17, .6662, PI * (i % 2) + k * 2.1), ('step', 'z', -x * 9, .3331, (PI * (i % 2) + k * 2.1) / 2)])
        w = wrist - elbow
        o = unit(V(x * .55, 0, -1))
        hand(parts[-1], (0, np.linalg.norm(w) - .6, 0), to_euler(euler(*aim(w)).T @ frame_matrix(o, np.cross(o, V(0, 1, 0)))), 1.45, drowned(i), 6, flat=True)
        if k < 2:
            q = parts[2].child('web', (0, 1, 1), (0, 0, x * 8)).anim('sway', 'x', 5, .05, i)
            q.box(-3, 0, 0, 6, 13, 0, membrane(SCALES, .28))
    return m


CHAR = Mat('#070505 #110c0b #1e1614 #302522 #483934 #66544b', base=.42, noise=.24)
ASH = Mat('#2b2523 #463d39 #655a53 #887b71 #ada093 #cdc2b3', base=.55, noise=.2)
HOG = Mat('#2a120e #4a231b #6f392b #93533e #b27258', base=.48, noise=.2)
GILT = Mat('#3d2408 #6f4710 #a8741c #d9a634 #f6d96a', base=.55, noise=.16)


def char(i=0, crack=.05, skin=0.0):
    """Burnt through. Where it has split, the fire inside shows."""
    def paint(f):
        f.fill(CHAR, bias=.14 * f.noise(f.P, 5, 400 + i) + np.where((f.edge == 0) & (min(f.w, f.h) > 3), .10, -.02))
        f.fill(ASH, f.noise(f.P, 4, 410 + i) > .62, -.12)
        if skin:
            f.fill(HOG, f.noise(f.P, 6, 420 + i) > 1 - 2 * skin, -.05)
        n = np.abs(f.noise(f.P, 6, 430 + i))
        if crack:
            f.fill(CLOT, n < crack * 1.9, .05)
            f.fill(FIRE, n < crack, -.12)
    return paint


def burntbone(i=0, heat=0.0):
    """Bone from a fire: white where it is calcined, black at the ends. `heat` lets it glow at the lower end."""
    def paint(f):
        v = (f.j + .5) / f.h if f.name not in ('up', 'down') else np.full((f.h, f.w), .5)
        f.fill(ASH, bias=.10 * f.noise(f.P, 5, 440 + i) + .05)
        f.fill(CHAR, np.abs(v - .5) + .22 * f.noise(f.P, 3, 450 + i) > .40)
        f.fill(CHAR, np.abs(f.noise(f.P, 5, 460 + i)) < .05)
        if heat:
            f.fill(FIRE, v + .2 * f.noise(f.P, 3, 470 + i) > 1.05 - heat, -.1)
    return paint


def coals(i=0):
    def paint(f):
        n = f.noise(f.P, 2.6, 480 + i)
        f.fill(CHAR, bias=.1 * n)
        f.fill(CLOT, n > -.10, .1)
        f.fill(FIRE, n > .08, -.18 + .5 * np.clip(n, 0, .6))
    return paint


def cinder(b, at, to, s, i, lit=True):
    """A skull that has been in the fire for a long time."""
    h = b.child('cinder', at, look(to))
    s = int(round(s))

    def bone_(f):
        burntbone(i)(f)
        if f.name == 'north':
            x, y = np.abs(f.i - (f.w - 1) / 2) / (f.w / 2), f.j / f.h
            hole = (((x - .5) / .30) ** 2 + ((y - .5) / .26) ** 2 < 1) | ((x < .2) & (y > .72))
            f.fill(HOLE, hole)
            if lit:
                f.fill(FIRE, (((x - .5) / .16) ** 2 + ((y - .55) / .14) ** 2 < 1), -.05)
    h.box(-s / 2, -s, -s / 2, s, int(round(s * .8)), s, bone_)
    h.box(-s / 2 + 1, -s * .22, -s / 2, s - 2, max(1, int(s * .22)), s - 1, burntbone(i + 1))
    fang_row(h, (0, -s * .2, -s / 2 - .05), (0, 0, 0), s - 2, 2, 1)
    return h


def kiln(stage=5):
    """The Nether. A cage of burnt ribs with a fire in it that must not go out. Its arms feed it with heads."""
    m = Model('nether', seed=815)
    b = m.root('body', (0, -10, 2)).anim('sway', 'z', 1.8, .027).anim('sway', 'x', 1.3, .021, 1).anim('walk', 'z', 3, .3331)

    # ---- the grate, the coals and the fire
    g = b.child('grate', (0, 9, 0))
    g.mid(25, 6, 19, char(1, 0)).mid(21, 9, 15, char(2, 0)).mid(17, 11, 17, char(3, .02))
    c = b.child('coals', (0, 3.5, -1))
    c.mid(20, 4, 15, coals(1)).mid(15, 6, 11, coals(2))
    for i, (x, y, z, s) in enumerate(((-6, 1, -5, 6), (1.5, 1.5, -6, 5), (7, .5, -3, 6), (-2, -1, 1, 6), (5, -1, 3, 5), (-8, 0, 3, 5))):
        cinder(c, (x, y - 1, z), (x * .1 + .2 * (i % 3 - 1), -.1 - .2 * (i % 2), -1), s, i)
    f = b.child('fire', (0, -2, 0)).anim('pulse', 'x', .10, .19)
    for i in range(9):
        a = 2 * PI * i / 9
        r = 5.5 if i % 2 else 3
        q = f.child('flame', (np.sin(a) * r, 2, -np.cos(a) * r * .8), (0, i * 40, 0)).anim('sway', 'x', 8, .19, i * 1.3).anim('sway', 'z', 9, .23, i * .8)
        L = 9 + (i * 5) % 7
        q.mid(4, L, 4, coals(i + 5), 0, (0, -L / 2, 0)).child('flame', (0, -L, 0)).anim('sway', 'z', 12, .23, i * .8 - .8).mid(2, int(L * .6), 2, core(FIRE), 0, (0, -L * .25, 0))
    f.mid(6, 10, 6, core(FIRE), 0, (0, -3, 0))

    # ---- the cage
    for i in range(6):
        t = i / 5
        y = -21 + 5.2 * i
        w, d = 11.5 + 4.2 * np.sin(PI * (t * .8 + .16)), 9 + 2.6 * np.sin(PI * (t * .8 + .1))
        for x in SIDES:
            pts = curve([V(x * 2.5, y - 4, 10), V(x * w * .85, y - 3, 8), V(x * w, y, -1), V(x * w * .86, y + 1.6, -d + 2.4)], 5)
            limb(b, 'rib', pts, [3.2, 2.9, 2.6, 2.3, 2.1], lambda j, n: burntbone(i * 2 + j, .22 if j == 4 else 0) if j % 2 else char(i + j, 0), sway=0)
    # the doors: they swing open when it throws
    for x in SIDES:
        door = b.child('door', (x * 12.6, -8, -8)).anim('attack', 'y', x * 74).anim('aggro', 'y', x * 14).anim('sway', 'y', x * 4, .047)
        for i in range(4):
            y = -8 + 7.4 * i
            limb(door, 'bar', [(0, y, 0), (-x * 5.4, y + 1.6, -4.0), (-x * 11.2, y + 2.6, -4.4)], [1.9, 1.5], bars(i), sway=0)
        limb(door, 'sternum', [(-x * 11.2, -9, -4.4), (-x * 10.8, 4, -5.2), (-x * 11.2, 18, -4)], [1.7, 1.6], lambda j, n: burntbone(9 + j), sway=0)

    # ---- the chimneys: necks that end in open throats
    spine = curve([V(0, 12, 10), V(0, -4, 13.5), V(0, -20, 11), V(0, -31, 5)], 7)
    column = limb(b, 'spine', spine, [6, 6.4, 6.6, 6.4, 6, 5.6, 5], lambda j, n: char(j, .015) if j % 2 else burntbone(j), joint=char(20, .02))
    for j in range(1, 8):
        spike(column[j], (0, 1, 3), (0, .5, 1), 6 + (j % 3), 2.4, -10)
    for i, (x, h, z, w) in enumerate(((-9, 17, 5, 5.6), (1, 25, 7, 6.6), (9.5, 13, 4, 5.2), (-3.5, 11, 12, 4.8))):
        P = curve([V(x * .6, -24, 7), V(x * .95, -30 - h * .4, z + 4), V(x * 1.25, -30 - h, z)], 4)
        parts = limb(b, 'chimney', P, [w + 1, w, w - .4, w - .2], lambda j, n: char(30 + i + j, .012 + .014 * j, .3), joint=char(40 + i, .03), sway=2.2, speed=.033, phase=i * 1.4)
        e = parts[-1].child('throat', (0, np.linalg.norm(P[-1] - P[-2]), 0))
        q = int(round(w + 1))
        e.mid(q, 2, q, char(50 + i, .07)).mid(q - 2, 1, q - 2, coals(20 + i), 0, (0, 1.0, 0))
        for k in range(7):
            a = 2 * PI * k / 7
            spike(e, (np.sin(a) * q * .45, .6, np.cos(a) * q * .45), (np.sin(a) * .5, 1, np.cos(a) * .5), 3.4 + (k % 2) * 1.4, 1.4, 0)

    # ---- the head: the skull of a hoglin, hung over the fire like a hood
    h = b.child('head', (0, -27, -5), (12, 0, 0)).anim('look', 'x', .7).anim('sway', 'z', 3, .031)
    h.box(-8, -9, -9, 16, 9, 12, burntbone(60)).box(-7, -10, -7, 14, 1, 9, char(61, 0)).box(-5, -6, -20, 10, 7, 11, burntbone(62)).box(-4, -7, -18, 8, 1, 9, burntbone(63))
    h.box(-5.5, -4.5, -21, 11, 5, 2, char(64, 0, .6))
    fang_row(h, (0, .8, -20.4), (0, 0, 0), 10, 3, 2)
    for x in SIDES:
        fang_row(h, (x * 4.95, .8, -14), (0, 90 * x, 0), 11, 3, 2)
        s = h.child('socket', (x * 5.0, -5.4, -9), (0, x * -8, x * 14))
        s.box(-2.5, -1.5, -.4, 5, 3, 1, lambda f: (f.fill(HOLE), f.fill(FIRE, (np.abs(f.i - 2) < 1.1) & (f.j == 1))))
        tusk = limb(h, 'tusk', curve([V(x * 5, -1, -16), V(x * 11, 1, -19), V(x * 13, -6, -22), V(x * 10, -13, -22)], 5), [3.6, 3.2, 2.7, 2.1, 1.3], tusks)
        tusk[2].child('band', (0, 2, 0)).mid(5, 2, 5, solid(GILT))
        tusk[3].child('band', (0, 1, 0)).mid(4, 1, 4, solid(GILT))
        horn(h, (x * 7, -8, -1), (x, -.5, .35), 15, 4, -8, 4, x * -13)
        ear = h.child('ear', (x * 8, -6, 0), (0, 0, x * 104)).anim('sway', 'z', 7, .043, x)
        ear.box(-2, 0, -.5, 4, 9, 1, char(70, 0, .6))
    # chains it once wore
    for x in SIDES:
        q = h.child('chain', (x * 8, -1, -2)).anim('sway', 'x', 6, .05, x).anim('sway', 'z', 6, .041)
        for k in range(5):
            q = q.child('link', (0, 2.6 if k else 0, 0), (0, 90, 0)).anim('sway', 'x', 3, .05, x - k * .6)
            q.box(-1, 0, -.5, 2, 3, 1, solid(GILT, -.05 * k))

    # ---- it walks on its fists, like something that carries its own weight in stone
    for x in SIDES:
        hip, elbow, wrist = V(x * 13.5, -19, 2), V(x * 27, -7, 0), V(x * 24, 25, -9)
        parts = limb(b, 'leg', [hip, elbow, wrist], [8.4, 7], thick(80, x), joint=char(85, .06), hinge=[('walk', 'x', 24, .6662, PI * (x > 0)), ('step', 'z', -x * 6, .3331, PI * (x > 0) / 2), ('sway', 'z', x * 1.5, .031)])
        parts[1].box(-5.4, 2, -5, 11, 7, 10, char(86, 0, .4))
        for k in range(3):
            spike(parts[1], (x * 3, 3 + 4 * k, 3), (x * .9, -.4, .5), 7 - k, 2.4, 6)
        L = np.linalg.norm(wrist - elbow)
        fist = parts[-1].child('fist', (0, L - 3, 0))
        fist.mid(11, 9, 11, char(88, .015)).mid(9, 10, 9, char(89, .015))
        for k in range(4):
            fist.child('knuckle', (-4 + 2.7 * k, 4, -4.6)).mid(2, 5, 4, burntbone(90 + k))
        # hind legs
        hip, knee, foot = V(x * 8, 10, 6), V(x * 13, 18, 14), V(x * 11, 33.4, 9)
        parts = limb(b, 'leg', [hip, knee, foot], [7.6, 5], thick(92, x), joint=char(95, .04), hinge=[('walk', 'x', 22, .6662, PI * (x < 0))])
        parts[-1].child('hoof', (0, np.linalg.norm(foot - knee) - 1.6, 0)).mid(8, 4, 8, lambda f: f.fill(HOOF, bias=np.where(f.j == 0, .2, 0)))

    # ---- and with the thin ones it stokes
    left = limb(b, 'feeder', [V(-9, -26, 4), V(-22, -33, -8), V(-12, -21, -22)], [3.4, 2.7], thin(100), joint=char(103, .03), hinge=[('sway', 'x', 5, .036), ('sway', 'z', 4, .027, 1), ('attack', 'x', 46), ('attack', 'z', -12)])
    w = V(-12, -21, -22) - V(-22, -33, -8)
    hd = hand(left[-1], (0, np.linalg.norm(w) - .5, 0), (0, 40, 0), 1.3, burntbone(104), 16, attack=-20)
    cinder(hd, (0, 11, -2), (0, 0, -1), 7, 7)
    right = limb(b, 'feeder', [V(9, -26, 4), V(23, -31, -4), V(16, -17, -19)], [3.4, 2.7], thin(110), joint=char(113, .03), hinge=[('sway', 'x', 5, .036, 2), ('sway', 'z', 4, .027, 3), ('attack', 'x', -30)])
    w = V(16, -17, -19) - V(23, -31, -4)
    hd = hand(right[-1], (0, np.linalg.norm(w) - .5, 0), (0, -40, 0), 1.3, burntbone(114), 24)
    poker = hd.child('poker', (0, 4, -1.5), to_euler(np.linalg.inv(hd.world()[:3, :3]) @ euler(24, -28, 0)))
    poker.box(-1, -16, -1, 2, 34, 2, burntbone(115, .14)).mid(5, 4, 2, char(116, .2), 0, (0, 18, 0))
    return m


def bars(i):
    return lambda j, n: burntbone(120 + i, .3 if j else 0)


def tusks(j, n):
    return burntbone(130 + j)


def thick(i, x):
    return lambda j, n: char(i + j + (x > 0), .010, .45)


def thin(i):
    return lambda j, n: burntbone(i + j) if j else char(i, 0)


OAK = Mat('#2e2113 #4b3820 #6b522f #86693f #9f8052 #b59767', base=.55, noise=.10)
SPRUCE = Mat('#150d08 #261911 #39271a #4c3624 #5f4530', base=.5, noise=.14)
BARK = Mat('#17110c #2a2018 #3f3125 #554434 #6a5644', base=.5, noise=.2)
COBBLE = Mat('#262628 #3e3e41 #57575a #717174 #8b8b8d #a3a3a3', base=.5, noise=.12)
IRON = Mat('#3a3633 #5f5a55 #86807a #aaa49c #c9c3ba #e1dcd3', base=.58, noise=.1)
SLIME = Mat('#12230f #1f3d19 #305a26 #4a7c38 #6fa257', base=.5, noise=.18)


def grown(f, i, much=.3):
    """What lives in the wall comes through between the boards."""
    n = f.noise(f.P, 9, 500 + i)
    f.fill(MEAT, n > 1 - 2 * much, -.04 + .1 * np.sin(f.P[..., 1] * 1.3))
    f.fill(CLOT, (np.abs(n - (1 - 2 * much)) < .06))
    f.fill(CLOT, np.abs(f.noise(f.P, 11, 510 + i)) < .022, .05)


def planks(i=0, much=.24, mat=None):
    def paint(f):
        row = f.j // 4
        f.fill(mat or OAK, bias=.05 * ((row * 7 + i) % 3 - 1) + .07 * f.noise(f.P * np.array([.25, 2.2, .25]), 3, 520 + i))
        f.fill(SPRUCE, f.j % 4 == 3, .02)
        f.fill(SPRUCE, ((f.i + row * 11) % 23 == 0) & (f.j % 4 != 3), .05)
        grown(f, i, much)
    return paint


def cobbles(i=0, much=.16):
    def paint(f):
        a, b = f.noise(f.P, 3.4, 530 + i), f.noise(f.P, 3.4, 540 + i)
        w = np.minimum(np.abs(a), np.abs(b))
        f.fill(COBBLE, bias=.42 * np.clip(w * 2.2, 0, .55) - .14)
        f.fill(SLIME, f.noise(f.P, 8, 550 + i) > .56, -.05)
        grown(f, i + 3, much)
    return paint


def log(i=0):
    def paint(f):
        side = f.name not in ('up', 'down')
        f.fill(BARK if side else OAK, bias=.14 * np.sin(f.i * 2.2 + 1.4 * f.noise(f.P, 5, 560 + i)))
        grown(f, i + 6, .14)
    return paint


def shingles(i=0):
    def paint(f):
        f.fill(SPRUCE, bias=np.where(f.j % 5 == 0, .20, 0) + .09 * f.noise(f.P, 3, 570 + i) - np.where((f.i + (f.j // 5) * 4) % 8 == 0, .16, 0))
        f.fill(SLIME, f.noise(f.P, 7, 580 + i) > .62, -.1)
        grown(f, i + 9, .10)
    return paint


def iron(i=0):
    """Plates of a golem, rusted and cracked, with vines that have turned to vessels."""
    def paint(f):
        f.fill(IRON, bias=.10 * f.noise(f.P, 5, 590 + i) + np.where(f.edge == 0, -.10, .02))
        f.fill(HOG, f.noise(f.P, 4, 600 + i) > .58, -.05)
        f.fill(DARK, np.abs(f.noise(f.P, 6, 610 + i)) < .035)
        f.fill(CLOT, np.abs(f.noise(f.P, 8, 620 + i)) < .03, .1)
    return paint


def window(b, at, turn, i, look_=.5):
    """A window with somebody behind it. The shutters are its lids."""
    w = b.child('window', at, (0, turn, 0))
    w.box(-7, -7, -.4, 14, 14, 1, lambda f: f.fill(HOLE))
    for x, y, a, c in ((-8, -8, 16, 2), (-8, 6, 16, 2), (-8, -6, 2, 12), (6, -6, 2, 12)):
        w.box(x, y, -2, a, c, 3, planks(i, .1, SPRUCE))
    e = w.child('gaze', (0, 0, 1.6)).anim('look', 'x', look_).anim('sway', 'y', 5, .029, i).anim('sway', 'x', 3, .023, i * 2)
    e.box(-5, -5, -3.6, 10, 10, 5, stare_(7)).box(-4, -6, -3, 8, 12, 4, solid(BALL_, -.08)).box(-6, -4, -3, 12, 8, 4, solid(BALL_, -.08))
    for y in (-3, 3):
        fold = w.child('fold', (0, y * 2, -.4), (y * 4, 0, 0)).anim('sway', 'x', y * .8, .037, i)
        fold.box(-6, -1.5, -1.6, 12, 3, 2, flesh(base=MEAT))
    for x in SIDES:
        q = w.child('shutter', (x * 8, 0, -2), (0, x * (28 + (i * 13) % 24), x * ((i * 7) % 5 - 2))).anim('sway', 'y', x * 5, .033, i).anim('aggro', 'y', x * 46)
        q.box(0 if x > 0 else -7, -8, -1, 7, 16, 1, planks(i + 4, .12, SPRUCE))
        for k in (-5, 0, 5):
            q.box(1 if x > 0 else -6, k - .5, -1.4, 5, 1, 1, planks(i + 5, 0))
    return w


from hive import stare as stare_  # noqa: E402


def house(stage=5):
    """Golems, slimes and all the rest. It lives in a house, as a hermit crab lives in a shell, and it stands quite still among the others."""
    m = Model('things', seed=816)
    b = m.root('body', (0, -2, 0)).anim('sway', 'z', 1.1, .023).anim('sway', 'x', .8, .017, 1).anim('walk', 'z', 2.2, .3331).anim('aggro', 'py', -5)
    W, H = 25, 34

    # ---- the ground floor
    b.box(-W - 2, -5, -W - 2, 2 * W + 4, 7, 2 * W + 4, cobbles(1))
    b.box(-W, -5 - H, -W, 2 * W, H, 2 * W, planks(1))
    for x in SIDES:
        for z in SIDES:
            b.child('post', (x * W, -5, z * W), (z * -.8, 0, x * 1.2)).box(-3.5, -H - 1, -3.5, 7, H + 2, 7, log(x + 2 * z))
        b.child('beam', (x * (W + .5), -5 - H * .5, 0), (x * 0, 0, 0)).box(-1.5, -2, -W, 3, 4, 2 * W, log(5 + x))

    # ---- the roof, that sits crooked because something pushed it up from inside
    r = b.child('roof', (0, -5 - H, 0), (1.5, 4, -3.5)).anim('sway', 'z', 1.2, .029).anim('sway', 'x', .9, .021, 2).anim('attack', 'x', 7)
    for i in range(6):
        w = W + 6 - 5.6 * i
        r.child('step').box(-w, -4.4 * i - 4.4, -W - 5 + (i % 2) * .5, int(round(2 * w)), 5, 2 * W + 10 - (i % 2), shingles(i))
    for z in SIDES:  # the gables
        for i in range(4):
            w = W - 1 - 5.6 * i
            r.box(-w, -4.4 * i - 4.2, z * (W + .4) - (0 if z > 0 else 1), int(round(2 * w)), 5, 1, planks(20 + i, .3))
    r.child('ridge', (0, -27.6, 0)).box(-2, -1.5, -W - 7, 4, 3, 2 * W + 14, log(8))
    # the gap under the eaves is full of teeth
    for i in range(11):
        x = (i - 5) * 4.6
        spike(r, (x, 1.2, -W - 1.6), (x * .01, 1, -.18), 5 + 3 * (i % 3), 2, -4)

    # ---- the hole in the roof, and what stands in it
    hole = r.child('hole', (13, -15, 5), (0, 0, 38))
    hole.mid(20, 5, 22, meat(fat=.15)).mid(15, 7, 17, meat(DARK, bias=.06))
    for i in range(9):
        a = 2 * PI * i / 9
        q = hole.child('splinter', (np.sin(a) * 10, -1, np.cos(a) * 11), (np.degrees(np.cos(a)) * -.55, 0, np.degrees(np.sin(a)) * .55))
        q.box(-2, -8 - (i * 3) % 5, -.5, 4, 9 + (i * 3) % 5, 1, planks(30 + i, 0, SPRUCE))
    for i, (x, z, h, sz) in enumerate(((-4, -4, 21, 7), (3, 3, 29, 9), (6, -5, 15, 6))):
        P = curve([V(x * .6, 0, z * .6), V(x * 1.3, -h * .5, z * 1.4), V(x * .8, -h, z * .6 - 3)], 5)
        st = limb(hole, 'stalk', P, [5, 4.4, 3.8, 3.4, 3.2], lambda j, n: vessel(MEAT if (j + 1) % 2 else DARK), sway=3.4, speed=.031, phase=i * 1.9, hinge=[('aggro', 'x', -8)])
        end = st[-1]
        e = end.child('head', (0, np.linalg.norm(P[-1] - P[-2]) + 1, 0), to_euler(np.linalg.inv(end.world()[:3, :3]))).anim('look', 'x', .9)
        e.box(-sz / 2, -sz / 2, -sz * .62, sz, sz, max(4, int(sz * .8)), stare_(7))
        e.box(-sz / 2 - 1, -sz / 2 - 1, -sz * .2, sz + 2, sz + 2, int(sz * .7), meat(DARK, bias=.05))
        for y in SIDES:
            e.child('lid', (0, y * sz * .5, -sz * .3), (y * 14, 0, 0)).anim('sway', 'x', y * 5, .04, i).box(-sz / 2 - .5, -1, -sz * .4, sz + 1, 2, int(sz * .7), flesh(base=MEAT))

    # ---- the chimney breathes
    c = b.child('chimney', (-17, -36, 16), (-3, 0, -6)).anim('pulse', 'x', .02, .06)
    c.box(-6, -40, -6, 12, 42, 12, cobbles(5)).box(-7, -42, -7, 14, 4, 14, cobbles(6)).mid(8, 1, 8, gullet(5), 0, (0, -42.4, 0))
    for i in range(8):
        a = 2 * PI * i / 8
        spike(c, (np.sin(a) * 4.6, -42, np.cos(a) * 4.6), (-np.sin(a) * .5, -1, -np.cos(a) * .5), 4, 1.5)

    # ---- the door
    d = b.child('doorway', (0, -5, -W))
    d.box(-8, -27, -.5, 16, 27, 1, gullet(9))
    for x in SIDES:
        d.box(x * 9.5 - 1.5, -28, -2.5, 3, 28, 4, log(12 + x))
    d.box(-12, -31, -2.8, 24, 4, 5, log(14))
    for i in range(5):  # teeth on every side of it
        spike(d, ((i - 2) * 3.4, -27, -1.4), ((i - 2) * -.05, 1, -.25), 7 + 2 * ((i * 2) % 3), 2.2, -5)
        spike(d, ((i - 2) * 3.4, -.4, -1.6), ((i - 2) * -.05, -1, -.25), 4 + 2 * (i % 2), 2, 5)
        for x in SIDES:
            spike(d, (x * 8, -23 + 4.6 * i, -1.4), (-x, .06, -.3), 5 + 2 * ((i + (x > 0)) % 2), 1.9)
    leaf = d.child('leaf', (-8, -27, -2.6), (0, -66, 3)).anim('sway', 'y', 9, .027).anim('attack', 'y', -44).anim('aggro', 'y', -18)
    leaf.box(0, 0, -1, 15, 26, 2, planks(40, .2, SPRUCE)).box(1.5, 3, -1.4, 5, 7, 1, lambda f: f.fill(HOLE)).box(8.5, 3, -1.4, 5, 7, 1, lambda f: f.fill(HOLE)).box(12, 14, -2, 1, 2, 1, solid(GILT))
    # the carpet that rolls out for guests
    q = d.child('tongue', (0, -2, -1), (0, 0, 0)).anim('sway', 'y', 6, .031)
    drop = (62, 26, 4, -4, -8, -14, -20)
    at = 0
    for i, turn in enumerate(drop):
        q = q.child('tongue', (0, 0, -at), (turn if i == 0 else (turn - drop[i - 1]), 0, 0)) if i else q.child('tongue', (0, 0, 0), (turn, 0, 0))
        q.anim('sway', 'x', 3, .043, -i * .8).anim('sway', 'y', 4, .036, -i * .7).anim('attack', 'x', -9)
        at = (8, 9, 8, 7, 6, 5, 4)[i]
        w = (11, 11, 10, 9, 8, 6, 4)[i]
        q.box(-w / 2, -1, -at - .5, w, 2, at + 1, tongue_(i))

    # ---- windows
    for i, x in enumerate(SIDES):
        window(b, (x * 17, -21, -W - .2), 0, i)
        window(b, (x * (W + .2), -21, -10), x * -90, 2 + i, .2)
        window(b, (x * (W + .2), -21, 12), x * -90, 4 + i, .2)
        # those who still lived there
        for k, (z, y) in enumerate(((1, -30), (-19, -9))):
            parts = limb(b, 'reach', [(x * W, y, z), (x * (W + 9), y - 2 + 6 * k, z - 4), (x * (W + 14), y + 7, z - 11)], [3.4, 2.8], lambda j, n: corpse(j + 4), hinge=[('sway', 'x', 7, .037, k + i), ('sway', 'z', 6, .029, k * 2 + i), ('attack', 'x', -20)])
            w = V(5, 9 - 6 * k, -7)
            hand(parts[-1], (0, np.linalg.norm(w) - .5, 0), (0, 0, 0), .95, corpse(8 + k), 13)
    # lanterns under the eaves, still lit
    for x in SIDES:
        l = r.child('lantern', (x * 24, 1, -W - 3)).anim('sway', 'x', 7, .047, x).anim('sway', 'z', 6, .039)
        l.box(-.5, 0, -.5, 1, 5, 1, iron(3)).mid(5, 6, 5, iron(4), 0, (0, 8, 0)).mid(6, 3, 6, core(AMBER), -.4, (0, 8.4, 0)).mid(3, 3, 6, core(AMBER), 0, (0, 8, 0))

    # ---- the legs: they come out under the floor
    for i in range(8):
        x, k = (1 if i % 2 else -1), i // 2
        z = -20 + 13.4 * k
        hip, knee, shin, foot = V(x * 19, 2, z), V(x * (43 + 2 * (k % 2)), -17 - 5 * (k % 2), z * 1.45), V(x * (53 + 2 * (k % 2)), 6, z * 1.75), V(x * (52 + 4 * (k % 2)), 26, z * 1.95)
        parts = limb(b, 'leg', [hip, knee, shin, foot], [8, 6.6, 4.4], plated(i), joint=meat(MEAT), hinge=[('walk', 'y', 12, .6662, PI * ((i // 2 + i) % 2) + k * .5), ('step', 'z', -x * 9, .3331, (PI * ((i // 2 + i) % 2) + k * .5) / 2)])
        for j in range(3):
            spike(parts[2], (0, 2 + 6 * j, 3), (0, -.4, 1), 6 - j, 2, 5)
    # ---- the claws: one is a golem's arm, the other is what is left of the smithy
    for x in SIDES:
        a_, e_, w_ = V(x * 18, 0, -W + 3), V(x * 37, -4, -W - 14), V(x * 27, 6, -W - 33)
        parts = limb(b, 'claw', [a_, e_, w_], [9, 8], plated(50 + x), joint=meat(MEAT), hinge=[('sway', 'x', 3, .031, x), ('attack', 'x', -34), ('attack', 'y', x * 16), ('aggro', 'x', -13)])
        L = np.linalg.norm(w_ - e_)
        palm = parts[-1].child('palm', (0, L, 0), to_euler(np.linalg.inv(parts[-1].world()[:3, :3]) @ euler(8, x * 16, 0)))
        palm.mid(14, 13, 11, iron(60 + x)).mid(12, 15, 9, iron(62 + x))
        for y in SIDES:
            f = palm.child('pincer', (0, y * 5, -5), (y * 17, 0, 0)).anim('attack', 'x', y * -17).anim('sway', 'x', y * 5, .037, x)
            f.box(-4.5, -2.5, -13, 9, 5, 14, iron(64 + y)).box(-3.5, -2 - y * .8, -22, 7, 4, 10, iron(66 + y)).box(-2, -1.4 - y * 1.6, -28, 4, 3, 7, bone(.2, 1, .1))
            for j in range(4):
                spike(f, (0, -y * 2, -5 - 5 * j), (0, -y, -.2), 3.6, 2)
    return m


def tongue_(i):
    def paint(f):
        f.fill(LIPS, bias=.12 - .22 * (np.abs(f.i - (f.w - 1) / 2) < .8) + .08 * f.noise(f.P, 3, 630 + i))
        f.fill(CLOT, (f.i == 0) | (f.i == f.w - 1), .05)
        f.fill(GRISTLE, (f.noise(f.P, 2, 640 + i) > .62), -.1)
    return paint


def plated(i):
    return lambda j, n: iron(i * 3 + j) if j < n - 1 else bone(.0, 1, .3)


def frame_matrix(y, x):
    """Axes of a part: y runs along `y`, x is close to `x`."""
    y = unit(y)
    x = unit(V(*x) - y * (V(*x) @ y))
    return np.stack([x, y, np.cross(x, y)], 1)


APEX['apex_people'] = [choir]
APEX['apex_beasts'] = [wheel]
APEX['apex_wings'] = [shroud]
APEX['apex_water'] = [lure]
APEX['apex_nether'] = [kiln]
APEX['apex_things'] = [house]
