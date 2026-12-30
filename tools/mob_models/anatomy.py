"""Organs for taken mobs. Everything is placed with zones (see body.Zone), so it fits mobs of any shape and size.

Stages 1 to 3 glow teal, stage 4 glows violet. `b` is always a part from Sculpt.on(bone), laid out in the space of the mob.
"""
from body import Body, Zone
from flesh import *  # noqa: F401,F403
from rig import seen  # noqa: F401
from items import FIRE, GOLD, RED, ROCK, STEEL, BRASS, BLUE  # noqa: F401
from mobs import egg, hatchling, petal  # noqa: F401
from voxel import Mat

PI = np.pi
Zone_ = Zone
STAGE_TINT = (None, (226, 218, 228), (206, 192, 210), (178, 160, 188), (144, 126, 160))
STAGE_SIZE = (1, 1, 1.12, 1.25, 1.45)
STAGE_COVER = (0, .30, .42, .76, 1.05)


def V(*p):
    return np.array(p, float)


def unit(v):
    v = np.array(v, float)
    return v / np.linalg.norm(v)


def curve(pts, n):
    """n + 1 points on a smooth line through pts."""
    pts = np.array(pts, float)
    if len(pts) < 3:
        return [pts[0] + (pts[-1] - pts[0]) * i / n for i in range(n + 1)]
    h = np.linalg.norm(np.diff(pts, axis=0), axis=1)
    t = np.r_[0, np.cumsum(h)]
    k = len(pts)
    A, B = np.eye(k), np.zeros((k, pts.shape[1]))  # natural cubic spline
    for i in range(1, k - 1):
        A[i, i - 1:i + 2] = h[i - 1], 2 * (h[i - 1] + h[i]), h[i]
        B[i] = 6 * ((pts[i + 1] - pts[i]) / h[i] - (pts[i] - pts[i - 1]) / h[i - 1])
    M = np.linalg.solve(A, B)
    out = []
    for x in np.linspace(0, t[-1], n + 1):
        i = min(max(int(np.searchsorted(t, x, 'right')) - 1, 0), k - 2)
        a, b = t[i + 1] - x, x - t[i]
        out.append((M[i] * a ** 3 + M[i + 1] * b ** 3) / (6 * h[i]) + (pts[i] / h[i] - M[i] * h[i] / 6) * a + (pts[i + 1] / h[i] - M[i + 1] * h[i] / 6) * b)
    return out


def membrane(mat=FLESH, holes=.3, veins=VEIN):
    """Thin skin with holes in it, for flat boxes."""
    def paint(f):
        n = f.noise(f.P, 3.4, 11)
        k = n < 1 - 2 * holes
        f.fill(mat, k, -.12 + .1 * np.sin(f.i * 1.3))
        f.fill(NECRO, k & (n > 1 - 2 * holes - .2))
        f.fill(veins, k & (np.abs(f.noise(f.P, 4, 12)) < .1))
    return paint


def strata(a, b, rows=2, bias=0):
    """Two materials in bands."""
    def paint(f):
        side = f.name not in ('up', 'down')
        r = (f.j if side else f.i) // rows % 2 == 0
        f.fill(a, r, bias)
        f.fill(b, ~r, bias)
    return paint


def shell(mat, rows=3, seam=0.0, glow_mat=TEAL, wear=.12):
    """Plates like chitin, but in the colours of the mob itself."""
    def paint(f):
        r = f.j if f.name not in ('up', 'down') else f.i
        band = r % rows
        f.fill(mat, bias=np.where(band == 0, .16, 0) - np.where(band == rows - 1, .26, 0))
        f.fill(NECRO, f.noise(f.P, 4, 21) > 1 - 2 * wear)
        if seam:
            f.fill(glow_mat, (band == rows - 1) & (f.noise(f.P, 3.5, 5) > 1 - 2 * seam))
    return paint


class Sculpt(Body):
    def __init__(self, mob, stage, spots=(), eyes=(), cover=None, tint=None, glow=None, vein=None):
        super().__init__(mob, stage, tint or STAGE_TINT[stage], STAGE_SIZE[stage])
        self.lum = VIOLET if stage == 4 else TEAL
        g = (0, .03, .035, .045, .05)[stage] if glow is None else glow
        self.host_eyes = eyes
        self.skin = infect(STAGE_COVER[stage] if cover is None else cover, [(*p, r) for p, r in spots], glow=g, vein=vein or (0, .05, .055, .07, .08)[stage], glow_mat=self.lum)
        self.raw = flesh(glow=g, glow_mat=self.lum)
        self.dark = flesh(vein=.13, necro=.12 if stage < 4 else 0, bias=-.07, glow=.03 if stage > 1 else 0, glow_mat=self.lum)
        self.seam = (0, .10, .14, .2, .28)[stage]
        self.hard = chitin(3, self.seam, glow_mat=self.lum)

    # ------------------------------------------------------------ skins
    def keep(self, *bones, cover=.25, spots=()):
        """Leaves more of the mob's own skin on these bones."""
        paths = {self.find(b).path for b in bones}
        other, own = self.skin, infect(cover, [(*p, r) for p, r in spots], glow=.03, glow_mat=self.lum)
        self.skin = lambda f: (own if any(f.bone == p or f.bone.startswith(p + '/') for p in paths) else other)(f)

    def mat(self, bone):
        """The colours of the mob's own skin on a bone."""
        import skeletons
        ramps = skeletons.load()[self.mob]['colours']
        return Mat(' '.join(ramps[self.find(bone).path]), base=.5, noise=.22)

    def pelt(self, bone, wound=.3):
        return hide(self.mat(bone), wound)

    def shell(self, bone, rows=3, wear=.12):
        """Armour in the colours of the mob."""
        return shell(self.mat(bone), rows, self.seam, self.lum, wear)

    # ------------------------------------------------------------ stance
    def lift(self, legs, up, spread=0, w=1.0, z=0):
        """Longer, thicker legs that stay on the ground while the hips move `up`."""
        for l in legs:
            q = self.zone(l)
            self.pose(l, ((1 if q.c[0] > 0 else -1) * spread, -up, z * (1 if q.c[2] > 0 else -1)), (0, 0, 0), (w, (q.h + up) / q.h, w))
        return self

    def neck(self, b, pts, w0, w1, skin=None, n=None, sway=0):
        P = curve(pts, n or max(2, len(pts)))
        k = len(P) - 1
        return limb(b, 'neck', P, [w0 + (w1 - w0) * i / max(k - 1, 1) for i in range(k)], skin or self.raw, sway=sway, speed=.07, joint=self.raw)

    def mass(self, b, at, w, h, d, skin=None, pulse=.015, phase=0):
        """A big lump of body with rounded corners."""
        s = skin or self.raw
        p = b.child('mass', at).anim('pulse', 'x', pulse, .11, phase)
        w, h, d = int(w), int(h), int(d)
        c = max(1, round(min(w, h, d) * .16))
        return p.mid(w, h - 2 * c, d - 2 * c, s).mid(w - 2 * c, h, d - 2 * c, s).mid(w - 2 * c, h - 2 * c, d, s)

    def worm(self, b, pts, w0, w1, mouth=1.0, skin=None, sway=5, depth=3, n=None):
        """A thick segmented worm with a round mouth at its end."""
        P = curve(pts, n or max(4, len(pts) + 2))
        k = len(P) - 1
        band = skin or strata(FLESH, NECRO, 2)
        out = limb(b, 'worm', P, [w0 + (w1 - w0) * i / (k - 1) for i in range(k)], band, sway=sway, speed=.08, joint=self.hard, hinge=[('attack', 'x', -14)])
        L = np.linalg.norm(P[-1] - P[-2])
        e = out[-1].child('worm_head', (0, L, 0), aim_down(0))
        self.lamprey(e, (0, 0, 0), (0, 0, -1), w1 * .62 * mouth, depth)
        return e

    def mushroom(self, b, at, to, h, r, cap, eye_=0, phase=0):
        """A stalk with a cap. Teeth instead of gills."""
        q = b.child('mushroom', at, aim(to)).anim('sway', 'x', 5, .07, phase).anim('sway', 'z', 4, .053, phase * 1.7)
        w = max(1, int(round(r * .6)))
        q.box(-w / 2, -.6, -w / 2, w, int(h) + 1, w, self.dark)
        c = q.child('cap', (0, h, 0)).anim('pulse', 'x', .05, .1, phase)
        d = max(3, int(round(r * 2)))
        c.box(-d / 2, 0, -d / 2, d, max(1, int(r * .6)), d, cap).box(-d / 2 + 1, max(1, int(r * .6)), -d / 2 + 1, d - 2, max(1, int(r * .45)), d - 2, cap)
        for i in range(4):
            c.child('gill', (0, .1, 0), (0, 90 * i, 0)).child('gill', (0, 0, -d / 2 + .2), (180, 0, 0)).box(-d / 2, 0, 0, d, 2, 0, teeth(1 if d < 7 else 2, False), faces=('north',))
        if eye_:
            eye(c, (0, max(1, int(r * .6)) + max(1, int(r * .45)) - .4, 0), (0, 1, -.35), eye_)
        return c

    # ------------------------------------------------------------ back and body
    def spine(self, b, pts, n, length=6, w=2, plate_w=0, thick=2, lean=.5, sides=0, taper=.5, up=(0, -1, 0)):
        """Spikes (and plates under them) along a line on the back. Longest in the middle front."""
        P = curve(pts, max(n - 1, 1)) if n > 1 else [np.array(pts[0], float)]
        for i, p in enumerate(P):
            t = i / max(n - 1, 1)
            k = 1 - taper * abs(t - .3) / .7
            along = unit(P[min(i + 1, n - 1)] - P[max(i - 1, 0)]) if n > 1 else V(0, 0, 1)
            out = unit(np.array(up, float) - along * (np.array(up, float) @ along))
            if plate_w:
                pw = max(2, int(round(plate_w * k)))
                step = np.linalg.norm(P[1] - P[0]) if n > 1 else 4
                q = b.child('plate', p, frame(along, out))
                q.child('plate_in', (0, 0, 0), (12, 0, 0)).mid(pw, thick, max(2, int(np.ceil(step + 1))), self.hard)
                for x in (-1, 1) if sides else ():
                    spike(b, p + V(x * pw * .42, 0, 0) + out * thick * .3, out + V(x * .8, 0, 0) + along * lean, sides * k, max(1, w * .7), -6)
            if length:
                spike(b, p + out * (thick * .3 if plate_w else -.4), out + along * lean, max(2, length * k), w, -7)

    def ribs(self, b, z, n=4, y0=.1, y1=.85, front=-.8, back=.6, out=2.4, w=1.1, close=.35, sway=0):
        """Bare ribs that stand off the sides of a zone."""
        for i in range(n):
            t = i / max(n - 1, 1)
            zz = front + (back - front) * t
            for x in (-1, 1):
                a, d = z(x * .96, y0, zz), z(x * close, y1, zz)
                m1, m2 = z(x, y0 + (y1 - y0) * .33, zz) + V(x * out, 0, .2), z(x, y0 + (y1 - y0) * .72, zz) + V(x * out * .85, 0, .2)
                limb(b, 'rib', [a, m1, m2, d], [w, w * .92, w * .72], bones(.14), hinge=[('sway', 'y', x * sway, .1, i)] if sway else ())

    def chest(self, b, z, n=3, y0=.15, y1=.7, open_=3.4, w=1.1, heart=True, face=-1, sway=5):
        """A torn open chest: ribs stick out of the front and something glows inside. For mobs that stand upright."""
        zf = z.lo[2] if face < 0 else z.hi[2]
        for i in range(n):
            y = z.lo[1] + z.h * (y0 + (y1 - y0) * i / max(n - 1, 1))
            for x in (-1, 1):
                limb(b, 'rib', [(x * z.w * .46, y - .8, zf - face * .4), (x * (z.w * .5 + 1), y, zf + face * open_ * .7), (x * z.w * .22, y + .8, zf + face * open_)],
                     [w, w * .8], bones(.2), hinge=[('sway', 'y', x * sway, .1, i), ('attack', 'y', x * -16)])
        if heart:
            c = b.child('heart', (0, z.lo[1] + z.h * (y0 + y1) / 2, zf)).anim('pulse', 'x', .12, .28)
            c.mid(max(2, int(z.w * .4)), max(2, int(z.h * .3)), 2, core(self.lum))

    def bulge(self, b, z, at, r, skin=None, squash=.8, pulse=.03, phase=0):
        return tumour(b, z(*at), r, skin or self.raw, pulse, phase, squash=squash)

    def eyes(self, b, *spots, lid=True, iris=IRIS):
        """Each spot is (point, direction, size)."""
        for p, d, s in spots:
            eye(b, p, d, s, iris, lid=lid and s > 1)

    def sacs(self, b, spots, mat=VENOM):
        for i, (p, r) in enumerate(spots):
            if r < 2:
                tumour(b, p, r, sac(mat), .08, i * 1.7)
            else:
                d = max(2, int(round(r * 2)))
                q = b.child('sac', p).anim('pulse', 'x', .06, .15, i * 1.7)
                q.mid(d, d, d, sac(mat), -.1).mid(d - 2, d + 2, d - 2, sac(mat), -.2).mid(d + 2, d - 2, d - 2, sac(mat), -.2)

    def whips(self, b, spots, n=5, length=3, w=2.4, tip='bone', curl=(15, 5), attack=0, sway=10):
        for i, (at, to) in enumerate(spots):
            tentacle(b, at, to, n, length, w, max(.7, w * .33), (curl[0], curl[1] * (1 if at[0] > 0 else -1)), sway, i * 1.7, self.dark if self.stage > 1 else None, tip if self.stage > 1 else None, attack=attack)

    # ------------------------------------------------------------ mouths
    def jaw(self, h, at, w, l, skin, open_=22, thick=2, teeth_h=2, tongue=0, bite=28, turn=0, roll=0):
        """A lower jaw on a hinge, with teeth all around."""
        j = h.child('jaw', at, (open_, turn, roll)).anim('attack', 'x', bite).anim('sway', 'x', 4, .17).anim('aggro', 'x', bite * .4)
        w, l = int(w), int(l)
        j.box(-w / 2, -.4, -l, w, thick, l, skin)
        if w > 2 and l > 2:
            j.box(-w / 2 + .5, -.7, -l + .5, w - 1, 1, l - 1, maw)
        fang_row(j, (0, -.3, -l + .1), (0, 0, 0), w, teeth_h, 1 if w < 7 else 2, up=True)
        for x in (-1, 1):
            fang_row(j, (x * (w / 2 - .1), -.3, -l / 2), (0, 90 * x, 0), l, teeth_h, 1 if l < 7 else 2, up=True)
        if tongue:
            tentacle(j, (0, -.8, -l * .5), (.1, .05, -1), tongue, max(2, int(l * .4)), max(1.4, w * .3), .8, (13, 6), 13, 1, self.dark, 'bone' if self.stage > 2 else None, attack=6)
        return j

    def mandibles(self, h, at, spread, reach, w=2, hook=.4, bite=30, drop=0):
        """A pair of bone pincers beside the mouth."""
        for x in (-1, 1):
            p = at * V(x, 1, 1) if at[0] else at + V(x * spread * .4, 0, 0)
            limb(h, 'mandible', [p, p + V(x * spread, drop * .4, -reach * .42), p + V(x * spread * .8, drop, -reach * .8), p + V(-x * abs(p[0]) * hook, drop, -reach)], [w, w * .8, w * .5],
                 bones(.13), hinge=[('attack', 'y', x * bite), ('sway', 'y', x * 7, .26), ('aggro', 'y', -x * bite * .4)])

    def flower(self, h, at, to, r, l, n=5, skin=None, w=None, open_=42, bite=26, core_mat=None, tongue=5):
        """A round mouth with petals that all carry teeth."""
        t = h.child('flower', at, look(to))
        q = max(2, int(round(r * 2)))
        t.box(-q / 2, -q / 2, -.6, q, q, 2, self.raw, .2)
        t.box(-q / 2 + .5, -q / 2 + .5, -.9, max(1, q - 1), max(1, q - 1), 1, maw)
        t.mid(max(1, q // 3), max(1, q // 3), 1, core(core_mat or self.lum), 0, (0, 0, -.8)).anim('pulse', 'x', .04, .2)
        w = w or max(2, int(round(2 * PI * r / n * .85)))
        for i in range(n):
            s = t.child('ring', (0, 0, 0), (0, 0, i * 360 / n))
            petal(s, (0, -r * .8, .2), (-open_, 0, 0), w, l, (skin or self.raw) if i % 2 == 0 or n < 4 else self.raw, bite, tip=l > 3)
        if tongue:
            tentacle(t, (0, 0, -.8), (0, .12, -1), tongue, max(2, int(l * .55)), max(1.2, r * .7), .8, (9, 6), 14, 0, self.dark, 'bone', attack=8)
        return t

    def lamprey(self, h, at, to, r, depth=3, rings=2):
        """A round hole full of teeth."""
        t = h.child('lamprey', at, look(to)).anim('pulse', 'x', .05, .2)
        q = max(3, int(round(r * 2)))
        t.box(-q / 2, -q / 2 - 1, -1, q, q + 2, depth, self.raw).box(-q / 2 - 1, -q / 2, -1, q + 2, q, depth, self.raw)
        t.box(-q / 2 + .5, -q / 2 + .5, -1.3, q - 1, q - 1, 1, maw).mid(max(1, q // 3), max(1, q // 3), 1, core(self.lum), 0, (0, 0, -1.1))
        for k in range(rings):
            rr = r * (1 - .36 * k)
            c = max(5, int(rr * 3.2))
            for i in range(c):
                a = 2 * PI * (i + .5 * k) / c
                spike(t, (np.cos(a) * rr, np.sin(a) * rr, -1.1), (-np.cos(a) * .7, -np.sin(a) * .7, -1), max(1.6, r * .6), max(.7, r * .22))
        return t

    def gape(self, b, at, w, h, to=(0, 0, -1), roll=0, n=None, fang=4, skin=None, tongue=0, core_mat=None, bite=24, lip=3):
        """A wide mouth in a flat part of the body. roll=90 makes it upright."""
        q = b.child('gape', at, look(to))
        if roll:
            q = q.child('gape', (0, 0, 0), (0, 0, roll))
        w, h = int(round(w)), int(round(h))
        q.box(-w / 2, -h / 2, -.5, w, h, 2, maw)
        n = n or max(3, int(w / 2.4))
        for s in (-1, 1):
            e = q.child('lip', (0, s * h / 2, 0), (s * -10, 0, 0)).anim('attack', 'x', s * bite).anim('sway', 'x', s * 4, .13).anim('aggro', 'x', s * -10)
            e.box(-w / 2 - 1, -lip / 2, -lip, w + 2, lip, lip + 1, skin or self.raw)
            for i in range(n):
                t = (i + .5) / n * 2 - 1
                f = fang * (.7 + .5 * ((i * 7 + (s > 0) * 3) % 5) / 4)
                spike(e, (t * w / 2, -s * lip * .3, -lip * .8), (-t * .12, -s, -.28), f, max(1.1, fang * .3), 8 * -s)
        if core_mat:
            q.child('core', (0, 0, -.8)).anim('pulse', 'x', .06, .2).mid(max(1, int(w * .4)), max(1, int(h * .45)), 1, core(core_mat))
        if tongue:
            tentacle(q, (0, h * .2, -.5), (0, .3, -1), tongue, max(2, h * .3), max(1.6, h * .28), .8, (8, 5), 13, 0, self.raw, 'bone', attack=-30)
        return q

    def skull(self, h, at, w, hh, l, snout=0, crown=True, turn=(0, 0, 0), sockets=True, teeth_h=2, look_=.0, eyes=2, skin=None):
        """A bare skull: `at` is the back of its lower edge; it faces -z. Returns the part, for horns and jaws."""
        s = h.child('skull', at, turn)
        w, hh, l = int(w), int(hh), int(l)
        s.box(-w / 2, -hh, -l, w, hh, l, skin or bone(-.2, .9, .14))
        if snout:
            sw, sh = max(2, int(w * .66)), max(2, int(hh * .5))
            s.box(-sw / 2, -sh, -l - snout, sw, sh, int(snout) + 1, skin or bone(.2, 1, .1))
            fang_row(s, (0, -.2, -l - snout + .05), (0, 0, 0), sw, teeth_h, 1)
        else:
            fang_row(s, (0, -.2, -l + .05), (0, 0, 0), w, teeth_h, 1 if w < 7 else 2)
        for x in (-1, 1):
            fang_row(s, (x * (w / 2 - .05), -.2, -l / 2), (0, 90 * x, 0), l, teeth_h, 1 if l < 7 else 2)
            if sockets:
                eye(s, (x * w * .27, -hh * .62, -l), (x * .15, -.1, -1), eyes, lid=eyes > 1)
        if crown:
            plate(s, (0, -hh, -l * .4), (7, 0, 0), w + 1, 2, max(3, int(l * .8)), self.seam, glow_mat=self.lum)
        return s

    def horns(self, h, at, out, up, back, w=3, second=True, blood=.12):
        """A pair of curved horns from `at` (the left one)."""
        at = np.array(at, float)
        for x in (-1, 1):
            f = V(x, 1, 1)
            limb(h, 'horn', [at * f, (at + V(out * .7, -up * .25, back * .3)) * f, (at + V(out, -up * .65, back * .5)) * f, (at + V(out * .8, -up, back)) * f], [w, w * .75, w * .45], bones(blood))
            if second:
                limb(h, 'horn', [at * f, (at + V(out * .25, -up * .5, -back * .1)) * f, (at + V(out * .2, -up * .85, -back * .35)) * f], [w * .65, w * .4], bones(blood))

    def ram_horns(self, h, at, r=4, turns=1.1, w=3, out=3.5, n=8, tilt=0):
        """Horns that curl beside the head. `at` is where the left one starts."""
        at = np.array(at, float)
        for x in (-1, 1):
            pts = []
            for i in range(n + 1):
                t = i / n
                a = t * turns * 2 * PI
                k = r * (1 - .45 * t)
                pts.append((at + V(out * t + .4, -np.sin(a) * k + tilt * t, (1 - np.cos(a)) * k * .9 - r * .1)) * V(x, 1, 1))
            limb(h, 'horn', pts, [w * (1 - .68 * i / (n - 1)) for i in range(n)], bones(.1))

    # ------------------------------------------------------------ limbs
    def scythe(self, b, at, out, up, fwd, down, w=3, walk=0, phase=0, swing=-46):
        """An arm that ends in a blade of bone. `at` is a point on the side it grows from."""
        at = np.array(at, float)
        x = 1 if at[0] > 0 else -1
        e = at + V(x * out, -up, -fwd * .15)
        p = at + V(x * out * 1.1, -up * .45, -fwd * .62)
        q = p + V(-x * out * .2, down * .6, -fwd * .32)
        t = q + V(-x * out * .3, down * .5, -fwd * .1)
        hinge = [('attack', 'x', swing), ('sway', 'x', 4, .09, x), ('aggro', 'z', -x * 8)]
        if walk:
            hinge.append(('walk', 'x', walk, .6662, x * PI / 2 + phase))
        return limb(b, 'scythe', [at, e, p, q, t], [w, w * .85, w * .72, w * .42], lambda i, n: (self.raw, self.hard, bone(0, .6, .2), bone(.6, 1, 0))[i], hinge=hinge, joint=self.raw)

    def arm(self, b, at, elbow, wrist, w=2.6, fingers=3, claw_len=5, skin=None, swing=-34, phase=0, armour=False):
        """An arm with a clawed hand."""
        at, elbow, wrist = (np.array(p, float) for p in (at, elbow, wrist))
        x = 1 if at[0] >= 0 else -1
        s = skin or self.raw
        parts = limb(b, 'arm', [at, elbow, wrist], [w, w * .8], (lambda i, n: s if i == 0 else self.hard) if armour else (lambda i, n: s if i == 0 else self.dark), joint=self.raw,
                     hinge=[('attack', 'x', swing), ('sway', 'x', 4, .1, phase), ('sway', 'z', 3, .07, phase + x)])
        L = np.linalg.norm(wrist - elbow)
        hand = parts[-1].child('hand', (0, L, 0))
        hand.mid(max(2, int(w * 1.2)), 2, max(2, int(w)), s)
        for i in range(fingers):
            q = (i - (fingers - 1) / 2) * max(1, w * .5)
            chain(hand, 'finger', (q, .8, 0), (q * .22, 1, -.15), 2, max(1, int(round(claw_len / 2))), max(1, w * .4), .7, lambda i, k: bone(i / k, (i + 1) / k, .12), (-20, 0), attack=8)
        return parts

    def stilt(self, b, hip, out, up, foot, w=2.8, phase=0, spread=18, spikes=True):
        """A long insect leg from the hip to `foot`."""
        hip, foot = np.array(hip, float), np.array(foot, float)
        x = 1 if foot[0] > hip[0] else -1
        knee = hip + V(x * out, -up, (foot[2] - hip[2]) * .4)
        ank = foot + V(-x * out * -.02, -(foot[1] - knee[1]) * .45, -(foot[2] - knee[2]) * .15)
        parts = limb(b, 'stilt', [hip, knee, ank, foot], [w, w * .85, w * .5], lambda i, n: (self.raw, self.hard, bone(.05, 1, .22))[i], joint=self.raw,
                     hinge=[('walk', 'y', spread, .6662, phase), ('step', 'z', -x * 12, .3331, phase / 2)])
        if spikes:
            spike(b, knee - V(0, .5, 0), (x * .7, -1, 0), w * 1.8, w * .5)
        return parts

    def feet(self, *legs, toes=3, length=4, w=1.3, heel=True):
        """Claws on the feet of a mob's own legs."""
        for leg in legs:
            g, z = self.on(leg), self.zone(leg)
            for i in range(toes):
                t = (i - (toes - 1) / 2) / max((toes - 1) / 2, 1) * .72
                claw(g, z(t, .95, -.7), (t * .25, .28, -1), length, w)
            if heel:
                claw(g, z(0, .88, .8), (0, .2, 1), max(2, length * .6), w * .85)

    def hooves(self, *legs, w=1.0, mat=None):
        """Cloven hooves of bone."""
        for leg in legs:
            g, z = self.on(leg), self.zone(leg)
            for i in (-1, 1):
                k = max(2, int(round(z.w * .55 * w)))
                h = max(2, int(round(z.h * .2)))
                q = g.child('hoof', z(i * .5, 1, -.25), (0, i * -9, 0))
                q.box(-k / 2, -h, -k * .9, k, h, int(round(k * 1.5)), mat or bone(.06, 1, .1)).box(-k / 2, -h - 1, -k * .5, k, 1, k, self.dark)
                spike(g, z(i * .5, .96, -.9), (i * .15, .1, -1), k * .9, k * .7)

    def legs(self, style, *names, w=1.0, spikes=5):
        """New legs on the bones of the old ones, so that they walk like them.
        hock: bent like a goat's; bone: bare; pillar: an elephant's; root: a braid of roots; crab: thin and pointed."""
        self.hide(*names)
        for n, leg in enumerate(names):
            g, z = self.on(leg), self.zone(leg)
            x, front = (1 if z.c[0] > 0 else -1), z.c[2] < 2
            k = max(2.0, min(z.w, 5)) * w
            if style == 'hock':
                P = [z(0, 0, .2), z(x * .3, .36, .9), z(0, .62, -.5), z(0, .9, .3)] if front else [z(0, 0, -.1), z(x * .3, .32, -1.3), z(0, .62, 1.2), z(0, .9, .1)]
                limb(g, 'leg', P, [k * 1.1, k * .72, k * .5], lambda i, _: (self.raw, self.dark, bones(.12))[i], joint=self.hard)
                spike(g, P[2], (x * .3, -.5, -1 if front else 1), spikes, k * .5)
                spike(g, P[1], (x * .6, -.7, 1 if front else -1), spikes * .7, k * .5)
                h = max(2, int(round(z.h * .13)))
                for i in (-1, 1):
                    q = g.child('hoof', z(i * .42, 1, 0), (0, i * -10, 0))
                    c = max(2, int(round(k * .55)))
                    q.box(-c / 2, -h, -c * 1.1, c, h, int(round(c * 1.7)), self.hard)
                    spike(q, (0, -h * .4, -c), (i * .1, .25, -1), c * 1.4, c * .8)
            elif style == 'bone':
                P = [z(0, 0, 0), z(x * .3, .46, -.7 if not front else .5), z(0, .92, 0)]
                limb(g, 'leg', P, [k * .7, k * .5], bones(.08))
                g.child('knob', P[1]).mid(int(round(k * .85)), int(round(k * .8)), int(round(k * .85)), bone(.12, 1, .1))
                g.child('light', P[1]).mid(1, int(round(k * .5)), int(round(k * .95)), core(self.lum)).mid(int(round(k * .95)), int(round(k * .5)), 1, core(self.lum))
                limb(g, 'sinew', [z(-.7, .02, -.6), z(.6, .3, .5), z(-.6, .6, -.6), z(.4, .9, .4)], [k * .4, k * .32, k * .25], self.dark)
                spike(g, P[1], (x * .4, -.5, -1 if not front else 1), spikes, k * .4)
                self.feet(leg, length=max(3, k), w=k * .3)
            elif style == 'pillar':
                a, d = int(round(z.w * 1.1 * w)), int(round(z.d * 1.1 * w))
                h = int(round(z.h))
                g.child('leg', z(0, .3, 0)).mid(a, int(h * .62), d, self.raw)
                g.child('leg', z(0, .74, 0)).mid(max(3, a - 1), int(h * .5), max(3, d - 1), strata(NECRO, FLESH, 2))
                for i in range(3):
                    plate(g, z(0, .16 + .2 * i, -1.1), (-14, 0, 0), a - i, max(2, int(h * .2)), 1, .2, glow_mat=self.lum)
                for i in (-1, 0, 1):
                    g.child('nail', z(i * .66, 1, -1)).box(-a * .16, -h * .16, -1.4, max(1, int(round(a * .33))), max(2, int(round(h * .16))), 2, bone(.1, 1, .1))
                spike(g, z(x * .9, .22, 0), (x, -.7, 0), spikes, a * .35, 8)
            elif style == 'root':
                for i in range(5):
                    a = 2 * PI * i / 5 + n
                    c, e = np.sin(a), np.cos(a)
                    P = [z(c * .5, -.02, e * .5), z(-e * .7, .35, c * .7), z(c * .8, .7, e * .8), z(c * 1.5, .96, e * 1.5), z(c * 2.4, 1.0, e * 2.4)]
                    limb(g, 'root', P, [k * .55, k * .5, k * .42, k * .28], self.dark if i % 2 else self.raw, joint=self.raw)
                g.child('leg', z(0, .3, 0)).mid(int(round(k * .8)), int(z.h * .7), int(round(k * .8)), self.raw)
            elif style == 'crab':
                P = [z(0, 0, 0), z(x * 1.6, .1, -.6 if front else .6), z(x * 2.2, .55, -1.2 if front else 1.2), z(x * 1.7, 1, -1.3 if front else 1.3)]
                limb(g, 'leg', P, [k * .9, k * .8, k * .5], lambda i, _: (self.raw, self.hard, bones(.15))[i], joint=self.raw)
                spike(g, P[1], (x * .5, -1, 0), spikes, k * .5)
                spike(g, P[2], (x, -.3, 0), spikes * .8, k * .4)

    def stride(self, leg, lift, out=0, z=0, w=4.0, style='hock', spread=2.0, toes=3, claw_len=6, skins=None, spikes=6):
        """A new leg for something that stands `lift` higher than the mob did. It swings with the old one.
        hock: a goat's; bird: knees to the back; post: straight; bow: wide and bent."""
        x = 1 if self.zone(leg).c[0] > 0 else -1
        self.hide(leg)
        self.pose(leg, (x * out, -lift, z))
        g, q = self.on(leg), self.zone(leg)
        hip = q(0, 0, 0)
        H = 24 - hip[1]
        A = {'hock': ((.5, .36, -.24), (1, .72, .17), (1, .97, -.02)), 'bird': ((.3, .3, .2), (.9, .72, -.14), (1, .97, .06)),
             'post': ((.6, .48, -.05), (1, .97, 0)), 'bow': ((2.2, .3, -.12), (2.6, .7, .06), (1.7, .97, -.03))}[style]
        P = [hip, *(hip + V(x * spread * a, H * b, H * c) for a, b, c in A)]
        sk = skins or (self.raw, self.hard, bones(.1))
        limb(g, 'leg', P, [w, w * .82, w * .6][:len(P) - 1], lambda i, n: sk[i], joint=self.raw)
        for i, k in enumerate(P[1:-1]):
            if spikes:
                spike(g, k, (x * .4, -.6, -1 if P[i][2] > k[2] else 1), spikes, w * .42)
        f = P[-1] + V(0, .4, 0)
        g.child('foot', f).mid(max(2, int(w * .9)), max(2, int(w * .6)), max(2, int(w * 1.1)), sk[1])
        for i in range(toes):
            t = (i - (toes - 1) / 2) / max((toes - 1) / 2, 1)
            claw(g, f + V(t * w * .4, 0, -w * .4), (t * .45, .1, -1), claw_len, max(1, w * .4))
        if toes > 1:
            claw(g, f + V(0, 0, w * .4), (0, .1, 1), claw_len * .6, max(1, w * .36))
        return P

    def bow(self, b, at, h, w, depth, draw=.55, arrow=True, turn=(0, 0, 0), mat=None):
        """A bow of bone with a string of sinew. It points along -z."""
        q = b.child('bow', at, turn)
        limb(q, 'bow', [(0, -h, depth), (0, -h * .62, 0), (0, 0, -depth * .35), (0, h * .62, 0), (0, h, depth)], [w * .6, w, w, w * .6], mat or bones(.1), joint=self.hard)
        nock = V(0, 0, depth + draw * h)
        limb(q, 'string', [(0, -h, depth), nock, (0, h, depth)], [max(.6, w * .22)], self.raw, hinge=[('attack', 'pz', -draw * h * .5)])
        if arrow:
            a = q.child('arrow').anim('attack', 'pz', -h)
            limb(a, 'shaft', [nock, nock * .3, (0, 0, -depth * 1.2)], [max(.8, w * .34)], bones(.2))
            spike(a, (0, 0, -depth * 1.2), (0, 0, -1), max(3, w * 1.6), max(1.2, w * .7))
            for r in (45, 135):
                a.child('fletch', nock - V(0, 0, h * .12), (0, 0, r)).mid(max(3, int(w * 1.4)), 0, max(3, int(h * .22)), membrane(FLESH, .1))
        return q

    def greaves(self, *legs, at=.35, size=1.0, spikes=5, thick=None):
        """Thick armoured knees."""
        for leg in legs:
            g, z = self.on(leg), self.zone(leg)
            x = 1 if z.c[0] > 0 else -1
            q = int(round(max(z.w, z.d) * size)) + 1
            g.child('knee', z(0, at, 0)).mid(q, max(3, int(z.h * .3)), q, self.hard, .1)
            f = -1 if z.c[2] < 2 else 1
            spike(g, z(0, at - .1, f * .8), (x * .3, -.6, f), spikes, max(1.3, q * .32), 8)
            spike(g, z(x * .9, at, 0), (x, -.5, 0), spikes * .8, max(1.2, q * .28), 8)

    def brawn(self, *bones, grow=1.0, y0=0, y1=.6, skin=None):
        """Swollen muscle around a limb, which breaks up its boxy outline."""
        for i, n in enumerate(bones):
            g, z = self.on(n), self.zone(n)
            h = z.h * (y1 - y0)
            q = g.child('brawn', z(0, (y0 + y1) / 2, 0), (0, 14 * (-1) ** i, 0)).anim('pulse', 'x', .02, .12, i)
            q.mid(int(round(z.w + grow)), max(2, int(round(h))), int(round(z.d + grow)), skin or self.raw)
            q.child('brawn', (0, h * .1, 0), (0, 40, 0)).mid(int(round(z.w + grow * .6)), max(2, int(round(h * .6))), int(round(z.d + grow * .6)), skin or self.raw)

    def tail(self, b, pts, w0=4, w1=2, end='sting', swing=-18, plates=True, n=None):
        """A long tail that ends in a sting, an eye, a club or a mouth."""
        P = curve(pts, n or max(4, len(pts) + 1))
        k = len(P) - 1
        widths = [w0 + (w1 - w0) * i / (k - 1) for i in range(k)]
        two = chitin(2, self.seam, glow_mat=self.lum)
        last = limb(b, 'tail', P, widths, lambda i, n: two if plates and i % 2 == 0 else self.raw, sway=4, joint=self.raw, hinge=[('attack', 'x', swing), ('sway', 'y', 8, .07)])[-1]
        L = np.linalg.norm(P[-1] - P[-2])
        e = last.child('tip', (0, L, 0))
        if end == 'sting':
            e.mid(int(w1) + 2, int(w1) + 2, int(w1) + 2, sac(self.lum if self.stage == 4 else VENOM)).anim('pulse', 'x', .06, .2)
            limb(e, 'sting', [(0, w1 * .6, 0), (0, w1 * 1.6 + 1, .4), (0, w1 * 2.4 + 2, -w1 * .7)], [w1 * .8, w1 * .5], bones(.1))
        elif end == 'eye':
            eye(e, (0, w1 * .8, -w1 * .5), (0, .3, -1), max(3, int(w1 * 1.6)))
            e.mid(int(w1) + 2, int(w1) + 2, int(w1) + 2, self.raw)
        elif end == 'club':
            e.mid(int(w1) + 3, int(w1) + 3, int(w1) + 3, self.hard)
            for d in ((1, .4, 0), (-1, .4, 0), (0, .6, 1), (0, .6, -1), (.3, 1, .2)):
                spike(e, unit(d) * (w1 * .5 + 1), d, w1 * 1.6, w1 * .6)
        elif end == 'maw':
            for i in range(3):
                petal(e.child('ring', (0, 0, 0), aim_down(i * 120)), (0, -w1 * .3, 0), (-26, 0, 0), max(2, int(w1)), max(3, int(w1 * 1.8)), self.raw, 24, tip=False)
        elif end == 'blade':
            limb(e, 'blade', [(0, 0, 0), (0, w1 * 1.6, -w1 * .3), (0, w1 * 3.6, -w1 * 1.6)], [w1 * 1.1, w1 * .7], bones(.12), flat=.5)
        return e

    def wing(self, b, at, fingers, w=2, mat=FLESH, holes=.3, flap=16, speed=.0, hinge=(), web=4):
        """Fingers of bone with torn skin between them. `fingers` are end points, in order."""
        at = np.array(at, float)
        root = b.child('wing', at)
        x = 1 if at[0] >= 0 else -1
        root.anim('sway', 'z', x * (4 if not speed else flap), speed or .08, 0).anim('attack', 'z', -x * 26)
        for a in hinge:
            root.anim(*a)
        ends = [np.array(f, float) - at for f in fingers]
        for i, e in enumerate(ends):
            mid = e * .5 + V(0, -np.linalg.norm(e) * .12, 0)
            limb(root, 'finger', [(0, 0, 0), mid, e], [w * (1 - .1 * i), w * .55], bones(.18))
            if i < len(ends) - 1:
                f = ends[i + 1]
                half = (e + f) / 2
                L = np.linalg.norm(half) * .92
                across = unit(f - e)
                q = root.child('web', (0, 0, 0), frame_y(half, across))
                span = max(2, int(np.linalg.norm(f - e) * .8))
                top, low = int(L * .55), int(np.ceil(L)) - int(L * .55)
                q.box(-span * .3, 1, 0, max(2, int(span * .6)), max(1, top), 0, membrane(mat, holes * .7))
                q.box(-span / 2, 1 + top, 0, span, max(1, low), 0, membrane(mat, holes))
        return root


# ================================================================ shared by many mobs
SIDES = (-1, 1)


def ring(b, at, r, n, w, skin, tilt=(0, 0, 0), speed=0.0, each=None, name='halo'):
    """A ring of short beams around the z axis of the part, which turns if `speed` is set.
    `each(part, i, point, out)` puts something on every joint."""
    q = b.child(name, at, tilt).child(name)
    if speed:
        q.spin('z', speed)
    P = [V(np.sin(2 * PI * i / n), -np.cos(2 * PI * i / n), 0) for i in range(n)]
    for i in range(n):
        if w:
            limb(q, 'beam', [P[i] * r, P[(i + 1) % n] * r], [w], skin)
        if each:
            each(q, i, P[i] * r, P[i])
    return q


def sword(m, b, at, to, l, w, eye_=0, skin=None):
    """A blade of bone with a grip of flesh. It lies in the plane that has z as its normal."""
    d = unit(to)
    side = V(0, 0, 1) if abs(d[2]) < .9 else V(0, 1, 0)
    q = b.child('sword', at, frame_y(d, np.cross(d, side)))
    a, k = max(1, int(round(w))), max(1, int(round(w * .32)))
    g, c, t = int(round(l * .2)), int(round(l * .55)), int(round(l * .28))
    q.mid(max(1, int(round(w * .4))), g + 1, max(1, int(round(w * .4))), m.dark, 0, (0, g / 2, 0))
    q.mid(int(round(w * 2.1)), max(1, int(round(w * .5))), k + 1, m.hard, 0, (0, g, 0))
    s = skin or bones(.12)
    q.box(-a / 2, g, -k / 2, a, c, k, s(0, 2) if s.__code__.co_argcount == 2 else s)
    e = max(1, int(round(w * .6)))
    q.box(-e / 2, g + c, -k / 2, e, t, k, s(1, 2) if s.__code__.co_argcount == 2 else s, -.05)
    if w >= 3:
        q.mid(1, int(c * .7), k, core(m.lum), .12, (0, g + c * .45, 0))
    if eye_:
        eye(q, (0, g, -k / 2 - .6), (0, 0, -1), eye_)
    return q


def pinion(m, b, at, pts, n, l, w, skin, eyes=0, flap=12, speed=.1, phase=0, arm=2.0, tips=True):
    """A wing of single feathers that hang on an arm. `pts` are the joints of the arm, seen from `at`."""
    x = 1 if pts[-1][0] > 0 else -1
    root = b.child('pinion', at).anim('sway', 'z', x * flap, speed, phase).anim('attack', 'y', x * 24)
    P = curve([(0, 0, 0), *pts], max(n - 1, 2))
    limb(root, 'arm', [P[0], P[len(P) // 2], P[-1]], [arm, arm * .7], m.raw, joint=m.raw)
    for i in range(n):
        t = i / max(n - 1, 1)
        d = unit(V(x * .1, 1, .2) * (1 - t) + V(x * 1.0, .25, .1) * t)
        L = l * (.62 + .5 * np.sin(PI * (.2 + .62 * t)))
        q = root.child('feather', P[min(i, len(P) - 1)] + V(0, 0, .35 * (i % 2)), frame_y(d, np.cross(d, V(0, 0, 1))))
        q.anim('sway', 'z', 2.5, speed * 1.3, phase + i * .5)
        a, c, k = int(round(L * .62)), int(round(L * .4)), max(1, int(round(w)))
        s = skin(i) if callable(skin) and skin.__code__.co_varnames[:1] == ('i',) else skin
        q.box(-k / 2, -.5, -.5, k, a, 1, s)
        if tips:
            e = max(1, int(round(w * .6)))
            q.box(-e / 2, a - .8, -.5, e, c, 1, bone(.2, 1, .1), -.1)
        if eyes and i % 2 == 0:
            eye(q, (0, L * .42, -.8), (0, 0, -1), eyes)
    return root


def ray_fin(b, at, ends, w, mat, holes=.15, sway=5, phase=0):
    """A fin or a sail: spines with skin between them."""
    q = b.child('fin', at).anim('sway', 'y', sway, .11, phase)
    at = V(*at)
    P = [V(*e) - at for e in ends]
    for e in P:
        limb(q, 'spine', [(0, 0, 0), e * .55, e], [w, w * .6], bones(.2))
    for a, c in zip(P, P[1:]):
        half = (a + c) / 2
        L = np.linalg.norm(half)
        s = c - a - half * ((c - a) @ half) / L ** 2
        W = np.linalg.norm(s)
        if W < 1:
            continue
        p = q.child('skin', (0, 0, 0), frame_y(half, s))
        for i in range(3):
            k, h = max(1, int(round(W * (i + .8) / 3))), max(1, int(round(L * .92 / 3)))
            p.box(-k / 2, L * .92 * i / 3, 0, k, h, 0, membrane(mat, holes))
    return q


def ball(b, at, r, skin, n=0, spike_l=5, spike_w=1.5, phase=0, skip=None, pulse=.03):
    """A round body, with spikes if wanted. Leaves out the ones that point close to `skip`."""
    q = b.child('ball', at).anim('pulse', 'x', pulse, .1, phase)
    a, c, d = (max(1, int(round(k * r))) for k in (2, 1.5, 1.05))
    q.mid(c, c, a, skin).mid(c, a, c, skin).mid(a, c, c, skin)
    if r > 5:
        q.mid(int(c * 1.13), int(c * 1.13), int(c * 1.13), skin)
    for i in range(n):
        y = 1 - 2 * (i + .5) / n
        s = np.sqrt(1 - y * y)
        v = V(np.cos(i * 2.39996) * s, y, np.sin(i * 2.39996) * s)
        if skip is None or v @ unit(skip) <= .72:
            spike(q, v * r * .92, v, spike_l * (1 + .35 * ((i * 5) % 3 - 1)), spike_w, 0)
    return q


def lamp(m, b, pts, w, r, mat, sway=8):
    """A light on a stalk."""
    e = limb(b, 'stalk', pts, [w * (1 - .15 * i) for i in range(len(pts) - 1)], m.dark, sway=sway, speed=.07)[-1]
    L, r = np.linalg.norm(V(*pts[-1]) - V(*pts[-2])), int(round(r))
    q = e.child('lamp', (0, L + r * .3, 0)).anim('pulse', 'x', .12, .13)
    q.mid(r, r, r, core(mat)).mid(r + 1, max(1, r - 1), max(1, r - 1), sac(mat, NECRO, 4)).mid(max(1, r - 1), r + 1, max(1, r - 1), sac(mat, NECRO, 4))
    return e


def robe(b, at, rx, rz, n, l, w, skin, flare=12, rag=None, open_=0, phase=0):
    """Strips of cloth or skin that hang in a ring. `open_` leaves a gap at the front, in degrees to each side."""
    out = []
    for i in range(n):
        a = -180 + (open_ + (360 - 2 * open_) * (i + .5) / n)  # 0 is the front
        c, e = np.sin(np.radians(a + 180)), -np.cos(np.radians(a + 180))
        t = b.child('robe', V(*at) + V(c * rx, 0, e * rz), (0, -np.degrees(np.arctan2(c, -e)), 0)).child('robe', (0, 0, 0), (-flare, 0, 0)).anim('sway', 'x', 4, .08, phase + i * .9)
        L, k = int(round(l * (1 + .14 * ((i * 3) % 4 - 1.5)))), int(round(w))
        a_ = int(L * .66)
        t.box(-k / 2, 0, -.5, k, a_, 1, skin(i) if skin.__code__.co_varnames[:1] == ('i',) else skin)
        t.box(-k / 2, a_, 0, k, L - a_, 0, rag or membrane(FLESH, .3))
        out.append(t)
    return out


def star(b, at, r, mat, axis='y', speed=.04, shell_=None):
    """A light with four points that turns."""
    q = b.child('star', at).spin(axis, speed)
    a, k = max(2, int(round(r))), max(1, int(round(r * .5)))
    q.mid(a, a, a, shell_ or core(mat))
    for d in ((2, 1, 1), (1, 2, 1), (1, 1, 2)):
        q.mid(*(int(round(r * 1.8)) if i == 2 else k for i in d), core(mat))
    return q


def wail(b, at, to, s, skin, phase=0, open_=.36):
    """A crying face."""
    s = int(round(s))
    q = b.child('wail', at, look(to)).anim('sway', 'z', 4, .05, phase)
    q.box(-s / 2, -s / 2, -1, s, s, 3, skin)
    for x in SIDES:
        q.child('lid', (x * s * .25, -s * .14, -1), (0, 0, x * 16)).box(-s * .15, -s * .06, -.3, max(1, int(round(s * .3))), max(1, int(round(s * .13))), 1, maw)
        q.child('tear', (x * s * .28, s * .1, -1.1)).box(-.5, -s * .1, -.1, 1, max(1, int(s * .4)), 0, membrane(NECRO, .2))
    o = q.child('mouth', (0, s * .24, -1)).anim('pulse', 'x', .1, .09, phase)
    w, h = max(2, int(round(s * .32))), max(2, int(round(s * open_)))
    o.box(-w / 2, -h / 2, -.4, w, h, 1, maw)
    fang_row(o, (0, -h / 2, -.6), (0, 0, 0), w, max(1, h // 3), 1)
    fang_row(o, (0, h / 2, -.6), (0, 0, 0), w, max(1, h // 3), 1, up=True)
    return q


def frame(z, up):
    """Rotation whose z axis runs along z and whose -y points up."""
    z = unit(z)
    y = -unit(np.array(up, float) - z * (np.array(up, float) @ z))
    return to_euler(np.stack([np.cross(y, z), y, z], 1))


def frame_y(y, x):
    """Rotation whose y axis runs along y and whose x axis is close to x."""
    y = unit(y)
    x = unit(np.array(x, float) - y * (np.array(x, float) @ y))
    return to_euler(np.stack([x, y, np.cross(x, y)], 1))


def aim_down(roll):
    """For mouths at the end of a limb, which runs along +y: petals point along -z."""
    from rig import euler
    return to_euler(euler(90, 0, 0) @ euler(0, 0, roll))
