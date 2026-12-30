"""The heart of a hive, in four ages. It stands on (0, 24, 0) and looks along -z.
Everything that lives in the hive came out of it, and everything that dies in the hive goes back into it."""
from anatomy import *  # noqa: F401,F403
from anatomy import V, curve, unit, wail
from flesh import *  # noqa: F401,F403
from items import AMBER, FIRE  # noqa: F401
from rig import Model
from voxel import Mat

HIVE = {}
MEAT = Mat('#1c0510 #380a1a #5c1226 #832036 #a93a48 #c95c5e #dc8a80', base=.42, noise=.2)
DARK = Mat('#0c0409 #190913 #2a0f1f #3f1a2d #57283c', base=.45, noise=.22)
CLOT = Mat('#1d0408 #3d080f #640d17 #8b1620 #b0282c', base=.5, noise=.24)
GRISTLE = Mat('#5b4149 #8b6f70 #b59b90 #d6c2ae #ece0cb', base=.5, noise=.2)
SLOW = 2 * PI / 60  # one beat every three seconds, like the blocks of the hive
BALL = Mat('#8f6f62 #bfa48f #dccbb4 #efe5d2 #fbf5e8', base=.62, noise=.12)


def meat(base=MEAT, fat=.0, bias=0):
    """Muscle that winds round the heart, with vessels on it and fat between the strands."""
    def paint(f):
        wind = f.P[..., 1] * .85 + 2.6 * np.sin(np.arctan2(f.P[..., 0], -f.P[..., 2]) * 2 + f.P[..., 1] * .06) + 1.6 * f.noise(f.P, 7, 5)
        strand = np.sin(wind * 1.25)
        rim = np.where((f.edge == 0) & (min(f.w, f.h) > 3), -.05, .02)
        f.fill(base, bias=bias + .15 * strand + rim)
        f.fill(CLOT, strand < -.86)
        f.fill(NECRO, f.noise(f.P, 6, 1) > .7)
        if fat:
            f.fill(GRISTLE, (f.noise(f.P, 5, 8) > 1 - fat) & (strand > .1), -.1)
        n = np.abs(f.noise(f.P, 6.5, 2))
        f.fill(DARK, n < .06, -.1)
    return paint


def vessel(base=MEAT):
    """A pipe with rings in its wall."""
    def paint(f):
        side = f.name not in ('up', 'down')
        f.fill(base, bias=np.where(side & (f.j % 3 == 0), -.17, .06))
        f.fill(VEIN, np.abs(f.noise(f.P, 5, 2)) < .045, .08)
        f.fill(NECRO, f.noise(f.P, 4, 7) > .68)
    return paint


def stare(points=7):
    """The same eye that opens in the sky."""
    def paint(f):
        if f.name != 'north':
            f.fill(CLOT, bias=.1)
            return
        x, y = f.i - (f.w - 1) / 2, f.j - (f.h - 1) / 2
        r, a = np.hypot(x, y) / (f.w / 2), np.arctan2(x, -y)
        f.fill(BALL, bias=.14 - .3 * np.clip(r - .55, 0, 1))
        f.fill(CLOT, (r > .62) & (np.abs(np.sin(a * 5.5 + 2.2 * f.noise(f.P, 3, 3))) < .2 + .5 * (r - .62)), .15)
        f.fill(AMBER, r < .66, -.3 + .35 * np.abs(np.sin(a * points)) - .1 * r)
        f.fill(PUPIL, r < .60)
        w = np.abs(((a / (2 * PI / points)) + .5) % 1 - .5) * 2
        f.fill(AMBER, (r < .60) & (r > .24 + .34 * (1 - w) ** 1.1), -.12 + .2 * w)
    return paint


def pipe(b, name, pts, w0, w1, n, skin=None, late=0.0, amount=.16, sway=0, phase=0):
    """A vessel through `pts`. Every beat runs along it as a swelling, from its first point to its last."""
    P = curve([V(*p) for p in pts], n)
    parts = limb(b, name, P, [w0 + (w1 - w0) * i / max(n - 1, 1) for i in range(n)], skin or vessel(), joint=skin or vessel(), sway=sway, speed=.05, phase=phase)
    # A swelling must not blow up everything that hangs on this piece, so it sits on a part of its own.
    for i, q in enumerate(parts[1:]):
        lump = q.child('swell').anim('beat', 'x', amount, SLOW, -late - i * .32)
        lump.boxes, q.boxes = q.boxes, []
    return parts


def lobe(b, name, at, r, squash=(1, 1, 1), skin=None, turn=(0, 0, 0), late=0.0, amount=.05, fat=0.0):
    """A round chamber that beats by itself."""
    q = b.child(name, at, turn).anim('beat', 'x', amount, SLOW, -late)
    s = skin or meat(fat=fat)
    x, y, z = (r * k for k in squash)
    for w, h, d in ((2, 1.42, 1.42), (1.42, 2, 1.42), (1.42, 1.42, 2), (1.76, 1.76, 1.0), (1.0, 1.76, 1.76), (1.76, 1.0, 1.76)):
        q.mid(max(1, int(round(x * w))), max(1, int(round(y * h))), max(1, int(round(z * d))), s)
    return q


def lids(b, at, r, skin, open_=9, n=3):
    """Slices of a shell above and below an eye. They stay a little open, and tear wide when it is angry."""
    for s in (-1, 1):
        e = b.child('lid', at, (s * open_, 0, 0)).anim('aggro', 'x', s * 26).anim('attack', 'x', s * 14).anim('sway', 'x', 3, .037)
        for i in range(n):
            a = (i + .5) / n * 62
            q = e.child('fold', (0, 0, 0), (s * a, 0, 0))
            w = int(round(2 * r * np.cos(np.radians(max(0, a - 14))) + 2))
            q.box(-w / 2, -r * .2, -r - 1.2 + .3 * i, w, max(2, int(round(r * .42))), 3, skin)
            if i == 0:
                k = max(4, int(w / 2.6))
                for j in range(k):
                    t = (j + .5) / k * 2 - 1
                    spike(q, (t * w * .46, -s * r * .16, -r - .4 + abs(t) * r * .18), (t * -.1, -s, -.75), 3.4 + 1.8 * ((j * 5) % 3) / 2, 1.3, 8 * -s, blood=.35)


def cage(b, n, r, h, w, lean=.62, skip=30, seed=0):
    """Ribs that broke out of the ground round the heart and close over it like fingers."""
    rng = np.random.default_rng(seed)
    for i in range(n):
        a = np.radians(skip + (360 - 2 * skip) * (i + .5) / n)  # 0 is the front
        o = V(np.sin(a), 0, -np.cos(a))
        side = V(np.cos(a), 0, np.sin(a)) * rng.uniform(-.12, .12)
        k = rng.uniform(.84, 1.14)
        root = o * r + V(0, 2.5, 0)
        pts = [root, root + o * 3.4 * k + V(0, -h * .34 * k, 0), root + (o * .4 + side) * r * .32 + V(0, -h * .72 * k, 0), root - (o - side) * r * lean * .62 + V(0, -h * k, 0), root - (o - side) * r * lean + V(0, -h * 1.05 * k, 0)]
        P = curve(pts, 6)
        limb(b, 'cage', P, [w * (1 - .13 * j) for j in range(6)], bones(.2), sway=.9, speed=.035, phase=i * 1.3, hinge=[('attack', 'x', -5 * np.cos(a)), ('attack', 'z', 5 * np.sin(a))])
        tumour(b, root + V(0, -1.6, 0), w * 1.05, flesh(base=DARK), 0, seed=i, squash=.7)


def heart(age):
    m = Model('stage%d' % age, seed=700 + age)
    b = m.root('core', (0, 24, 0))
    k = (1.0, 1.28, 1.6, 1.95)[age - 1]
    lift = 15 * k + (0, 1, 3, 6)[age - 1]
    r = 8.6 * k
    skin, dark = meat(), meat(DARK, bias=.04)

    # ---- the ground: a mound of roots
    rng = np.random.default_rng(40 + age)
    lobe(b, 'mound', (0, 1.5, 0), 9.5 * k, (1, .36, 1), dark, amount=.012, late=2.2)
    for i in range(8 + 2 * age):
        a = 2 * PI * (i + rng.uniform(-.25, .25)) / (8 + 2 * age)
        o, s = V(np.sin(a), 0, -np.cos(a)), V(np.cos(a), 0, np.sin(a)) * rng.uniform(-3, 3)
        L = rng.uniform(.8, 1.25) * k
        pipe(b, 'root', [o * 5 * k + V(0, -3.5 * k, 0), o * 10 * L + V(0, -1.6 * k, 0) + s, o * 15 * L + V(0, .4, 0) + s * 2, o * 20 * L + V(0, 1.6, 0) + s * 2.6], 3.2 * k, 1.2, 4, vessel(DARK), late=2.6, amount=.09)

    # ---- the heart itself, hanging a little crooked
    h = b.child('heart', (0, -lift, 0), (0, 0, 9)).anim('sway', 'z', 1.6, .026).anim('sway', 'x', 1.1, .019, 1)
    lobe(h, 'left', (r * .2, r * .12, .4), r, (.98, 1.12, .96), skin, (0, 14, -14), amount=.055, fat=.12)
    lobe(h, 'right', (-r * .52, -r * .06, r * .1), r * .74, (.95, 1.1, .98), skin, (4, -20, 16), late=.35, amount=.075, fat=.2)
    lobe(h, 'atrium', (-r * .42, -r * .86, r * .12), r * .52, (1.05, .8, 1), dark, (8, 20, 22), late=-.7, amount=.12)
    lobe(h, 'atrium', (r * .52, -r * .84, r * .16), r * .47, (1.05, .84, 1), dark, (-6, -30, -18), late=-.55, amount=.12)
    lobe(h, 'tip', (r * .26, r * .98, 0), r * .56, (.95, 1.1, .95), skin, (0, 30, -20), late=.5, amount=.05)
    # it is tied to the ground by its lower end
    for i in range(3 + age):
        a = 2 * PI * i / (3 + age) + .4
        pipe(h, 'stem', [(r * .28, r * 1.15, 0), (r * .3 + np.sin(a) * r * .22, lift - 6 * k, np.cos(a) * r * .22), (np.sin(a) * r * .75, lift - 1 * k, np.cos(a) * r * .75)], 3.4 * k, 2.4 * k, 4, vessel(DARK), late=.9, amount=.13)

    # ---- the great vessels: up, over, and down into the ground on every side
    paths = [((.05, -1.0, .1), (.0, -2.0, .15), (-1.15, -2.25, .5), (-2.0, -1.0, 1.0), (-2.25, 1.0, 1.35)),
             ((.42, -1.0, .2), (.75, -1.75, .3), (1.75, -1.7, .5), (2.2, -.5, .8), (2.35, 1.0, 1.0)),
             ((.12, -1.05, .35), (.2, -1.9, .8), (.35, -1.6, 1.7), (.3, -.2, 2.1), (.5, 1.0, 2.3)),
             ((-.66, -1.0, .1), (-1.15, -1.55, .0), (-2.0, -1.2, .1), (-2.3, .0, .0), (-2.5, 1.0, -.2)),
             ((.8, -1.0, .1), (1.3, -1.3, .0), (2.0, -.8, -.1), (2.3, .1, -.3), (2.6, 1.0, -.6)),
             ((-.35, -1.0, .4), (-.6, -2.2, .9), (-1.2, -1.9, 1.9), (-1.3, -.2, 2.3), (-1.4, 1.0, 2.5))]
    for i, path in enumerate(paths[:3 + age - (age > 3)]):
        pts = [V(x * r, (y * r if y < 1 else lift + 4 - x * r * .16), z * r) for x, y, z in path]
        pipe(h, 'great', pts, (4.4 - .4 * i) * k, (2.3 - .15 * i) * k, 9, vessel(MEAT if i % 2 == 0 else DARK), late=.2 + .3 * i, amount=.15)

    # ---- arteries on the front, over the muscle
    for pts, w in ((((-.18, -.85, -.62), (-.34, -.3, -1.0), (-.66, .25, -.86), (-.6, .8, -.5)), 1.7), (((.72, -.6, -.6), (.95, 0, -.62), (.86, .55, -.55), (.5, 1.1, -.4)), 1.6), (((-1.1, -.4, -.3), (-1.3, .1, -.2), (-1.05, .6, -.2)), 1.4)):
        pipe(h, 'artery', [V(*p) * r for p in pts], w * k * .9, .8 * k, 5, vessel(CLOT), late=.15, amount=.2)

    # ---- the eye, in a wound that never closed
    e = h.child('socket', (r * .1, r * .05, -r * .56), (2, -3, -9))
    R = r * (.56, .6, .64, .7)[age - 1]
    q = max(5, int(round(R * 1.5)))
    e.mid(q + 3, q + 3, 3, maw, 0, (0, 0, -R * .3))
    g = e.child('eyeball').anim('look', 'x', .55).anim('sway', 'y', 5, .031).anim('sway', 'x', 3, .023, 2)
    g.box(-q / 2, -q / 2, -R * .98, q, q, max(2, int(R)), stare())
    for w, hh in ((int(q * .72), q + 2), (q + 2, int(q * .72))):
        g.box(-w / 2, -hh / 2, -R * .8, w, hh, max(2, int(R * .8)), solid(BALL, -.06))
    lids(e, (0, 0, 0), R, dark, (6, 15, 22, 30)[age - 1])

    # ---- what it is made of
    faces = [((-.96, .34, -.62), (-.75, .1, -1), .42), ((.98, .48, -.46), (.9, .25, -.8), .36), ((-.3, 1.02, -.62), (-.25, .5, -1), .34), ((.98, -.5, -.36), (1, -.4, -.7), .32),
             ((-1.2, -.42, .1), (-1, -.2, .1), .4), ((.66, .2, 1.0), (.4, 0, 1), .42)]
    for i, (p, to, s) in enumerate(faces[:(0, 2, 4, 6)[age - 1]]):
        wail(h, V(*p) * r, to, s * r * (.95 + .05 * i), hide(PALE, .3, i) if i % 2 == 0 else meat(DARK, bias=.08), i * 1.7)
    for i in range((2, 4, 6, 9)[age - 1]):
        a = 2 * PI * i / (2, 4, 6, 9)[age - 1] + .9
        o = V(np.sin(a), 0, -np.cos(a)) * (10.5 + 2.2 * (i % 2)) * k
        egg_(b, o + V(0, -2.2 * k, 0), (2.3 + .7 * (i % 3) * .6) * k, i)

    # ---- bones round it
    cage(b, (6, 8, 9, 11)[age - 1], 16.5 * k, (27, 34, 41, 50)[age - 1], 2.8 * k ** .7, seed=age, skip=24)
    if age >= 2:  # nerves that taste the air
        for i in range((0, 3, 5, 7)[age - 1]):
            x = (i / ((0, 3, 5, 7)[age - 1] - 1) * 2 - 1)
            tentacle(h, (x * r * .7, -r * 1.0, r * .3), (x * .8, -1, .15), 6, int(3.4 * k), 1.9 * k, .8, (9 - 4 * abs(x), -10 * x), 11, i * 1.9, vessel(DARK), 'bone', .06)
    if age >= 3:  # arms of the ones it swallowed
        for i, (p, el, wr) in enumerate((((-1.02, -.1, -.3), (-1.75, .1, -1.0), (-1.35, .78, -1.75)), ((1.02, .1, -.3), (1.78, -.1, -.95), (1.6, .62, -1.72)), ((-.9, -.62, -.2), (-1.55, -1.25, -.7), (-1.35, -.78, -1.55)), ((.92, -.68, -.2), (1.5, -1.42, -.62), (1.62, -.86, -1.4)))[:2 if age == 3 else 4]):
            p, el, wr = V(*p) * r, V(*el) * r, V(*wr) * r
            parts = limb(h, 'reach', [p, el, wr], [2.7 * k ** .6, 2.1 * k ** .6], lambda j, n: hide(PALE, .35, j), joint=meat(DARK), hinge=[('sway', 'x', 6, .041, i * 1.4), ('sway', 'z', 5, .033, i), ('attack', 'x', -26), ('aggro', 'x', -10)])
            hand = parts[-1].child('palm', (0, np.linalg.norm(wr - el), 0)).anim('sway', 'x', 12, .05, i * 2)
            hand.mid(4, 3, 2, hide(PALE, .3))
            for j in range(4):
                f = hand.child('finger', (-1.8 + 1.2 * j, 1, 0), (10, 0, 9 - 6 * j)).anim('sway', 'x', 12, .06, j * .8 + i)
                f.box(-.5, 0, -.5, 1, 4, 1, hide(PALE, .2)).child('finger', (0, 4, 0), (24, 0, 0)).anim('sway', 'x', 14, .06, j * .8 + i - .6).box(-.5, -.3, -.5, 1, 4, 1, bone(.2, 1, .3))
    if age == 4:  # and a crown for the one that has eaten a whole land
        for i in range(7):
            x = (i - 3) / 3
            root = V(x * r * .62, -r * (1.12 - .2 * abs(x)), r * .1)
            limb(h, 'crown', curve([root, root + V(x * 5, -8 - 3 * (1 - abs(x)), 3), root + V(x * 12, -17 - 9 * (1 - abs(x)), 1.5), root + V(x * 13, -24 - 14 * (1 - abs(x)), -4)], 5), [4, 3.4, 2.7, 1.9, 1.1], bones(.16), sway=1.2, speed=.03, phase=i)
        for x in SIDES:
            eye(h, (x * r * .62, -r * .42, -r * .78), (x * .5, -.3, -1), 5, AMBER)
            eye(h, (x * r * .42, r * .86, -r * .62), (x * .3, .3, -1), 4, AMBER)
    return m


PALE = Mat('#33262c #57454a #7f6a6a #a68f88 #c5b2a6 #ddd0c2', base=.52, noise=.18)


SKIN = Mat('#2b0a10 #521218 #8a2c22 #bf5a35 #e2935a #f3c48c', base=.5, noise=.16)


def womb(i):
    """Thin skin with veins, and the shadow of something behind it."""
    def paint(f):
        c = f.P - f.model.womb[i]
        d = np.hypot(c[..., 1] + .8 * np.sin(c[..., 0]), np.where(np.abs(f.N[0]) > .5, c[..., 2], c[..., 0]))
        f.fill(SKIN, bias=.22 - .05 * d + np.where(f.edge == 0, -.12, 0))
        f.fill(DARK, np.abs(d - f.model.womb_r * .42) < .75)
        f.fill(CLOT, np.abs(f.noise(f.P, 4, i + 3)) < .08)
    return paint


def egg_(b, at, r, i):
    """A sac with something curled up in it."""
    b.model.womb = {**getattr(b.model, 'womb', {}), i: b.world()[:3, 3] + V(*at)}
    b.model.womb_r = r
    q = b.child('sac', at, (0, i * 50, 0)).anim('beat', 'x', .06, SLOW, -2.6 - i * .2)
    d = max(3, int(round(r * 2)))
    s = womb(i)
    q.mid(d, d, d, s).mid(d - 2, d + 2, d - 2, s, -.1).mid(d + 1, d - 2, d - 2, s, -.1).mid(d - 2, d - 2, d + 1, s, -.1)
    q.mid(d + 2, 2, d + 2, flesh(base=DARK), -.2, (0, d * .42, 0))


HIVE['hive_heart'] = [lambda a=a: heart(a) for a in (1, 2, 3, 4)]
