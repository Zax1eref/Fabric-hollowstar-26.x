"""The parasite kit: skins that paint box faces, and shapes built from boxes (tentacles, spikes, eyes, tumours...)."""
import numpy as np

from items import AMBER, BONE, CHITIN, FLESH, IRIS, IRIS_T, NECRO, PUPIL, TEAL, VEIN, VENOM, VIOLET, VOID, WHITE
from rig import aim, to_euler
from voxel import Mat

LARVA = Mat('#4a1530 #7a2a45 #a84a5c #cf7378 #eb9f98 #f9c9bb', base=.55)
COWHIDE = Mat('#1d1410 #2c1f18 #3f3024 #443626 #595046', base=.5)
PIGSKIN = Mat('#7a3040 #b04a52 #d0686a #e6918b #eea5a4 #f6c0b8', base=.6)
ROT = Mat('#1c2a18 #2f4423 #3e692d #497135 #5a7b48 #71955b', base=.5)
FUR = Mat('#0f0b0a #1c1613 #26201b #322b26 #4f453c #605448', base=.45)
GUM = Mat('#1a0514 #3a0a20 #6a1430 #94263e #b83c4c', base=.45)


# ---------------------------------------------------------------- skins
def flesh(vein=.10, necro=.42, glow=0.0, bias=0, base=FLESH, glow_mat=TEAL):
    """Raw muscle with dark veins, bruises and (optionally) glowing capillaries."""
    def paint(f):
        fibre = .10 * np.sin(f.P[..., 0] * 1.3 + f.P[..., 1] * 1.9 + 4 * f.noise(f.P, 6, 9))
        rim = np.where((f.edge == 0) & (min(f.w, f.h) > 3), -.07, .03)
        f.fill(base, bias=bias + fibre + rim)
        f.fill(NECRO, f.noise(f.P, 4.5, 1) > necro)
        f.fill(VEIN, np.abs(f.noise(f.P, 5, 2)) < vein, .05)
        if glow:
            f.fill(glow_mat, (np.abs(f.noise(f.P, 5, 2)) < glow) & (f.noise(f.P, 7, 4) > .05))
    return paint


def chitin(rows=3, seam=0.0, bias=0, glow_mat=TEAL):
    """Overlapping plates; `seam` lets light out between them."""
    def paint(f):
        side = f.name not in ('up', 'down')
        r = f.j if side else f.i
        band = r % rows
        f.fill(CHITIN, bias=bias + np.where(band == 0, .20, 0) - np.where(band == rows - 1, .16, 0))
        if seam:
            f.fill(glow_mat, (band == rows - 1) & (f.noise(f.P, 3.5, 5) > 1 - 2 * seam))
    return paint


def bone(t0=0.0, t1=1.0, blood=.25):
    """Bone that is bloody where it breaks out of the skin (t=0) and clean at the tip (t=1)."""
    def paint(f):
        v = (f.j + .5) / f.h if f.name not in ('up', 'down') else np.full((f.h, f.w), 1.0 if f.name == 'up' else 0.0)
        t = t0 + (t1 - t0) * v
        f.fill(BONE, bias=.2 * t - .1 - (.12 if f.name == 'up' and t1 < .99 else 0))
        f.fill(GUM, t + .25 * f.noise(f.P, 1.7, 6) < blood)
    return paint


def sac(mat=VENOM, wall=NECRO, size=4.5):
    """Taut translucent-looking skin with a glow behind it."""
    def paint(f):
        a, b = f.noise(f.P, size, 1), f.noise(f.P, size, 2)
        w = np.minimum(np.abs(a), np.abs(b))
        f.fill(mat, bias=.25 * np.clip(w * 2, 0, 1) - .1 + np.where(f.edge == 0, -.14, 0))
        f.fill(wall, (w < .07) | ((f.edge == 0) & (f.noise(f.P, 3, 4) > 0)))
    return paint


def maw(f):
    """Inside of a mouth: ribbed and dark."""
    f.fill(GUM, bias=np.where(f.j % 2 == 0, .05, -.18))
    f.fill(VOID, (np.minimum(f.i, f.w - 1 - f.i) > 1) & (np.minimum(f.j, f.h - 1 - f.j) > 1))


def core(mat=VIOLET):
    def paint(f):
        f.fill(mat, bias=.35 - .16 * np.hypot(f.i - (f.w - 1) / 2, f.j - (f.h - 1) / 2))
    return paint


def solid(mat, bias=0):
    return lambda f: f.fill(mat, bias=bias)


def hide(mat, wound=.25, k=8):
    """Skin of the host, torn open in places."""
    raw = flesh()

    def paint(f):
        raw(f)
        n = f.noise(f.P, 5, k)
        keep = n < 1 - 2 * wound
        f.fill(mat, keep)
        f.fill(NECRO, keep & (n > 1 - 2 * wound - .16))
    return paint


def eyeball(iris=IRIS, ring=WHITE):
    def paint(f):
        if f.name != 'north':
            f.fill(GUM, bias=.12)
            return
        cx, cy = (f.w - 1) / 2, (f.h - 1) / 2
        d = np.maximum(np.abs(f.i - cx), np.abs(f.j - cy))
        if f.w <= 2:
            f.fill(iris, bias=.2 - .3 * (f.j > 0))
            return
        f.fill(iris, bias=.12)
        if f.w == 4:
            f.fill(iris, d == d.max(), -.12)
        elif f.w > 4:
            f.fill(ring, d == d.max(), .1)
        f.fill(PUPIL, (np.abs(f.i - cx) < .6) & (np.abs(f.j - cy) < f.h / 2 - (.6 if f.w == 3 else 1.1)))
    return paint


def teeth(step=2, up=False):
    """Cut-out row of fangs for a flat box. Fangs hang down unless `up`."""
    def paint(f):
        j = f.h - 1 - f.j if up else f.j
        n = np.minimum(f.i % (step + 1), step - f.i % (step + 1))
        length = f.h * np.where((f.i // (step + 1)) % 2 == 0, 1.0, .7) - (n == 0) * 1.0
        k = (j < length) & (f.i % (step + 1) < step)
        f.fill(BONE, k, .15 - .1 * (j == 0))
        f.fill(GUM, k & (j == 0))
    return paint


def infect(cover, spots=(), eyes=IRIS, glow=.03, vein=.05, glow_mat=TEAL):
    """Overlay for the host's own skin. `cover` 0..1; `spots` are (x, y, z, radius) where the flesh breaks open."""
    def paint(f):
        n = .62 * f.noise(f.P, 5.5, 1) + .38 * f.noise(f.P, 2.6, 2)
        s = np.zeros((f.h, f.w))
        for x, y, z, r in spots:
            s = np.maximum(s, np.clip(1.25 - np.linalg.norm(f.P - [x, y, z], axis=-1) / r, 0, 1))
        k = n + cover * 1.5 - .95 + s * .9
        net = np.abs(f.noise(f.P, 6.5, 6))
        reach = np.clip(k + .75, 0, 1)
        f.fill(VEIN, net < vein + .07 * reach * (reach > .1), .1)
        f.fill(NECRO, (k > -.17))
        fibre = .12 * np.sin(f.P[..., 1] * 2.1 + f.P[..., 0] * 1.1 + 3 * f.noise(f.P, 6, 9))
        f.fill(FLESH, k > 0, fibre + .05)
        f.fill(VEIN, (k > 0) & (np.abs(f.noise(f.P, 4.2, 3)) < .07))
        if glow:
            f.fill(glow_mat, (k > .12) & (np.abs(f.noise(f.P, 4.2, 3)) < glow))
        for u, v in f.model.host_eyes:
            i, j = u - f.uv[0], v - f.uv[1]
            if 0 <= i < f.w and 0 <= j < f.h:
                f.fill(eyes, (f.i == i) & (f.j == j), .2)
    return paint


# ---------------------------------------------------------------- shapes
def look(d):
    """Rotation that points a part's face (-z) along d, keeping it upright."""
    z = -np.array(d, float) / np.linalg.norm(d)
    y = np.array([0, 1.0, 0]) if abs(z[1]) < .95 else np.array([0, 0, 1.0])
    x = np.cross(y, z)
    x /= np.linalg.norm(x)
    return to_euler(np.stack([x, np.cross(z, x), z], 1))


def chain(parent, name, at, to, n, length, w0, w1, skin, curl=(0, 0), sway=0, speed=.12, phase=0, flare=0, flat=1.0, attack=0):
    """Bent, tapering row of boxes. `skin(i, n)` gives each piece its skin. `sway` in degrees makes it writhe."""
    p = parent.child(name, at, aim(to))
    parts = [p]
    for i in range(n):
        w = w0 + (w1 - w0) * i / max(n - 1, 1)
        q = max(1, int(np.ceil(w - .25)))
        g = (w - q) / 2
        d = max(1, int(round(q * flat)))
        p.box(-q / 2, -.2 if i else -.8, -d / 2, q, length, d, skin(i, n), (g, .2, g))
        if sway:
            k = .5 + i / n
            p.anim('sway', 'x', sway * k, speed, phase - i * .75)
            p.anim('sway', 'z', sway * k * .7, speed * .73, phase * 1.7 - i * .6)
        if flare and i < 3:
            p.anim('aggro', 'x', flare)
        if attack and i:
            p.anim('attack', 'x', attack)
        if i < n - 1:
            p = p.child(name, (0, length, 0), (curl[0], 0, curl[1]))
            parts.append(p)
    return parts


def tentacle(parent, at, to, n=5, length=4, w0=3, w1=1, curl=(12, 0), sway=9, phase=0, skin=None, tip=None, speed=.11, attack=0):
    skin = skin or flesh(vein=.13, necro=.2, bias=-.03)
    parts = chain(parent, 'tentacle', at, to, n, length, w0, w1, lambda i, k: skin, curl, sway, speed, phase, attack=attack)
    if tip == 'bone':
        q = parts[-1].child('barb', (0, length, 0), (curl[0], 0, curl[1]))
        q.box(-.5, -.6, -.5, 1, 4, 1, bone(0, 1, .2))
    return parts


def spike(parent, at, to, length=6, w=2, bend=0, n=None, blood=.25):
    n = n or (3 if length >= 7 else 2)
    seg = max(1, int(round(length / n)))
    return chain(parent, 'spike', at, to, n, seg, w, max(.6, w * .35), lambda i, k: bone(i / k, (i + 1) / k, blood), (bend, 0))


def horn(parent, at, to, length=12, w=3, bend=14, n=4, side=0):
    seg = max(1, int(round(length / n)))
    return chain(parent, 'horn', at, to, n, seg, w, .8, lambda i, k: bone(i / k, (i + 1) / k, .16), (bend, side))


def tumour(parent, at, r, skin=None, pulse=.05, phase=0, seed=0, squash=1.0):
    """Lump made of three boxes turned at odd angles."""
    skin = skin or flesh()
    rng = np.random.default_rng(seed + int(abs(at[0] * 7 + at[1] * 13 + at[2] * 29)))
    p = parent.child('tumour', at)
    if pulse:
        p.anim('pulse', 'x', pulse, .16, phase)
    d = max(2, int(round(r * 1.75)))
    for i, k in enumerate((1.0, .92, .86)):
        q = p.child('lump', rng.uniform(-.12, .12, 3) * r * i, rng.uniform(-38, 38, 3) if i else (0, 0, 0))
        e = max(2, int(round(d * k)))
        h = max(2, int(round(e * squash)))
        q.mid(e, h, e, skin)
    return p


def eye(parent, at, to, s=3, iris=IRIS, lid=True, lid_skin=None):
    p = parent.child('eye', at, look(to))
    p.box(-s / 2, -s / 2, -1, s, s, 2 if s < 4 else 3, eyeball(iris))
    if lid:
        p.box(-s / 2 - 1, -s / 2 - 1, -.4, s + 2, s + 2, 2 if s < 4 else 3, lid_skin or flesh(necro=.1), -.35)
    p.anim('sway', 'y', 7, .043, at[0] * 1.3 + at[1])
    p.anim('sway', 'x', 5, .031, at[2] + at[1] * .7)
    return p


def rib(parent, at, to, n=4, length=3, w=1.4, curl=22, side=0, sway=0, phase=0, attack=0):
    parts = chain(parent, 'rib', at, to, n, length, w, .8, lambda i, k: bone(i / k, (i + 1) / k, .2), (curl, side), sway, .08, phase, attack=attack)
    return parts


def plate(parent, at, rot, w, h, d, seam=.12, rows=3, glow_mat=TEAL):
    return parent.child('plate', at, rot).mid(w, h, d, chitin(rows, seam, glow_mat=glow_mat))


def claw(parent, at, to, length=5, w=1.6, bend=16, attack=0):
    return chain(parent, 'claw', at, to, 2 if length < 7 else 3, max(1, int(round(length / (2 if length < 7 else 3)))), w, .7,
                 lambda i, k: bone(i / k, (i + 1) / k, .12), (bend, 0), attack=attack)


def fang_row(parent, at, rot, w, h, step=2, up=False):
    """Flat jagged row of teeth."""
    return parent.child('teeth', at, rot).box(-w / 2, 0 if not up else -h, 0, w, h, 0, teeth(step, up), faces=('north',))


def limb(parent, name, pts, widths, skin, hinge=(), sway=0, speed=.1, phase=0, joint=None, flat=1.0):
    """Jointed limb through `pts` (in the parent's space). `hinge` holds animations for the whole limb.
    skin is one skin or skin(i, n). Returns the parts, hinge first."""
    pts = [np.array(p, float) for p in pts]
    n = len(pts) - 1
    root = parent.child(name, pts[0])
    for a in hinge:
        root.anim(*a)
    out, p, R = [root], root, np.eye(3)
    from rig import euler
    for i in range(n):
        d = pts[i + 1] - pts[i]
        L = np.linalg.norm(d)
        W = euler(*aim(d))
        q = p.child(name, (0, prev, 0) if i else (0, 0, 0), to_euler(R.T @ W))
        w = widths[min(i, len(widths) - 1)] if np.iterable(widths) else widths
        c = max(1, int(np.ceil(w - .25)))
        e = max(1, int(round(c * flat)))
        l = max(1, int(round(L)))
        s = skin
        while s.__code__.co_argcount == 2:
            s = s(i, n)
        q.box(-c / 2, (L - l) / 2, -e / 2, c, l, e, s, ((w - c) / 2, (L - l) / 2 + .25, (w - c) / 2))
        if joint and i:
            q.mid(c + 1, c + 1, e + 1, joint, (w - c) / 2 - .1)
        if sway:
            q.anim('sway', 'x', sway * (.4 + i / n), speed, phase - i * .8)
        out.append(q)
        p, R, prev = q, W, L
    return out


def bones(blood=.2):
    return lambda i, n: bone(i / n, (i + 1) / n, blood)
