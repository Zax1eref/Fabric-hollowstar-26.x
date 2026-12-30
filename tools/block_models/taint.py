"""The brushes for infected blocks. A block keeps its own texture; what is painted here lies over it.

Nothing in here copies a picture of the game: it only looks at one to see where its stones, boards and leaves are.
Every picture is painted for three stages. What has been taken in one stage stays taken in the next.
"""
import numpy as np
from scipy import ndimage

from voxel import Mat

MEAT = Mat('#1a070b #2b0d12 #3f141a #551d22 #6c2a2c #83403a')
SINEW = Mat('#4a1a1e #6b2c2c #8a4640 #a5655a #bd8272')
DARK = Mat('#070205 #0c0409 #17080d #250d14 #36151c')
CLOT = Mat('#1d0408 #3d080f #640d17 #8b1620 #b0282c')
VESSEL = Mat('#240a14 #3c0f1c #6a1420 #8e1a24 #a31f26 #d23a34')
RIB = Mat('#4f4038 #75655a #978672 #b3a48c #c9bca2 #dccfb6')
TOOTH = Mat('#5e4530 #94795a #c4ad86 #e3d5b4 #f8f0dc')
GUT = Mat('#34121a #5e2429 #8d403f #b5675d #d08c7d #e3ab99')
SKIN = Mat('#4d282d #74433f #9c6358 #be8573 #d8a993 #e8c5b0')
PALE = Mat('#4b444e #6f666c #968b8a #b9ada4 #d6ccbe #ebe4d6')
HAIR = Mat('#0d0709 #1a0f14 #2b1a20 #40292d #5a3e3e')
PUS = Mat('#5b4a20 #8d7a34 #c0ad55 #e0d384 #f4edb8')
NERVE = Mat('#4e3344 #7d5868 #ab8590 #d2b4b4 #ecd9d2')
STAIN = Mat('#1f0e0d #37190f #562a18 #7a4326 #9c6238')
BALL = Mat('#8f6f62 #bfa48f #dccbb4 #efe5d2 #fbf5e8')
AMBER = ((214, 128, 30), (255, 190, 60))
COVER = {1: .3, 2: .66, 3: 1.01}


def rgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


class Canvas:
    """What is painted over one texture. `base` is the first picture of the texture, `t` the stage."""

    def __init__(self, name, base, t, seed, tint=None, variant=0):
        """The same block may look in four ways. In two of them (`calm`) nothing looks back at you."""
        self.name, self.t, self.root, self.variant, self.calm = name, t, seed, variant, variant > 1
        self.seed = seed = seed + 100003 * variant
        b = base.astype(float)
        if tint is not None:
            b = b.copy()
            b[..., :3] *= np.array(tint) / 255
        self.base = b
        self.H, self.W = b.shape[:2]
        self.Y, self.X = np.mgrid[:self.H, :self.W]
        self.A = b[..., 3] > 25
        self.full = self.A.mean() > .995
        self.rgb = np.zeros((self.H, self.W, 3))
        self.a = np.zeros((self.H, self.W))
        lum = b[..., :3] @ (.3, .59, .11)
        self.lum = lum
        inside = lum[self.A] if self.A.any() else np.array([0., 1.])
        lo, hi = np.percentile(inside, (4, 96))
        self.L = np.clip((lum - lo) / max(hi - lo, 14), 0, 1)
        self.mean = inside.mean()  # how bright it is
        w = np.where(self.A, self.L, 0)
        k = ndimage.uniform_filter(self.A.astype(float), 3, mode='wrap')
        self.low = self.L - ndimage.uniform_filter(w, 3, mode='wrap') / np.maximum(k, .01)  # below zero in a groove
        self.dice = np.random.default_rng(seed)
        tone = b[self.A][:, :3].mean(0) if self.A.any() else np.array([90., 90, 90])
        self.tone = tone
        # the eyes of a coloured block have its colour, those of a grey one are ill
        c = tone * min(1.5, 215 / max(tone.max(), 1))
        c = c + (c - c.mean()) * .9
        self.look = (tuple(np.clip(c * .8, 0, 255)), tuple(np.clip(c * 1.15 + 34, 0, 255))) if tone.max() - tone.min() > 34 else (AMBER, ((120, 150, 160), (196, 220, 222)), ((150, 24, 22), (226, 84, 60)), ((112, 128, 40), (190, 204, 90)))[self.root % 4]
        self.field = self.grow(seed)
        self.inf = self.field < COVER[t]

    # ------------------------------------------------------------ where
    def soft(self, cells, seed):
        """Smooth noise from -1 to 1 that wraps around."""
        lat = np.random.default_rng([self.seed, seed]).random((cells, cells))
        ty, tx = (np.arange(self.H) + .5) * cells / self.H, (np.arange(self.W) + .5) * cells / self.W
        iy, ix, fy, fx = ty.astype(int), tx.astype(int), ty % 1, tx % 1
        fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
        a = lat[iy % cells] * (1 - fy)[:, None] + lat[(iy + 1) % cells] * fy[:, None]
        return (a[:, ix % cells] * (1 - fx) + a[:, (ix + 1) % cells] * fx) * 2 - 1

    def grain(self, seed):
        return np.random.default_rng([self.seed, seed]).uniform(-1, 1, (self.H, self.W))

    def rank(self, f, where=None):
        """The same field, but every value comes equally often, from 0 to 1."""
        where = self.A if where is None else where
        out = np.full(f.shape, 2.)
        n = where.sum()
        if n:
            out[where] = np.argsort(np.argsort(f[where], kind='stable'), kind='stable') / n
        return out

    def grow(self, seed, along=.5):
        """Which part is taken first. It creeps along the grooves."""
        return self.rank(self.soft(3, 1) + .45 * self.soft(6, 2) + along * np.clip(self.low * 3, -1, 1) + .12 * self.grain(3))

    def cells(self, count, seed):
        """Distance to the borders between random cells, and the number of the cell."""
        r = np.random.default_rng([self.seed, seed])
        p = r.random((count, 2)) * (self.W, self.H)
        q = np.concatenate([p + [dx * self.W, dy * self.H] for dx in (-1, 0, 1) for dy in (-1, 0, 1)])
        x, y = self.X + .5 + 1.2 * self.soft(4, seed + 1), self.Y + .5 + 1.2 * self.soft(4, seed + 2)
        d = np.hypot(x[..., None] - q[:, 0], y[..., None] - q[:, 1])
        s = np.sort(d, -1)
        return s[..., 1] - s[..., 0], np.argmin(d, -1) % count

    def stones(self, least=6):
        """The lighter pieces between darker grooves: a list of masks, the largest first."""
        k = self.A & (self.low > -.09) & (self.L > .22)
        lab, n = ndimage.label(k)
        parts = [lab == i for i in range(1, n + 1)]
        return sorted((p for p in parts if p.sum() >= least), key=lambda p: -p.sum())

    @staticmethod
    def box(mask):
        y, x = np.where(mask)
        return x.min(), y.min(), x.max() + 1, y.max() + 1

    def holes(self, least=4):
        """See-through parts that are closed in on all sides."""
        lab, n = ndimage.label(~self.A)
        out = []
        for i in range(1, n + 1):
            p = lab == i
            x0, y0, x1, y1 = self.box(p)
            if p.sum() >= least and x0 > 0 and y0 > 0 and x1 < self.W and y1 < self.H:
                out.append(p)
        return out

    def rect(self, x0, y0, x1, y1):
        return (self.X >= x0) & (self.X < x1) & (self.Y >= y0) & (self.Y < y1)

    def disc(self, x, y, r):
        return np.hypot(self.X + .5 - x, self.Y + .5 - y) < r

    # ------------------------------------------------------------ paint
    def over(self, where, colour, a=1.0):
        """Lays a colour over what is there. It never paints outside of the block's own shape; see `out`."""
        self._put(where & self.A, colour, a)

    def out(self, where, colour, a=1.0):
        """The same, but it may stand out from the shape of the texture."""
        self._put(where, colour, a)

    def _put(self, where, colour, a):
        c = np.broadcast_to(np.asarray(colour, float), self.rgb.shape)
        a = np.broadcast_to(np.asarray(a, float), self.a.shape)[where]
        old = self.a[where]
        new = a + old * (1 - a)
        self.rgb[where] = (c[where] * a[:, None] + self.rgb[where] * (old * (1 - a))[:, None]) / np.maximum(new, 1e-6)[:, None]
        self.a[where] = new

    @staticmethod
    def ramp(m, v):
        r = np.asarray(m.ramp, float)
        return r[np.clip((np.asarray(v) * len(r)).astype(int), 0, len(r) - 1)]

    def mat(self, where, m, v, a=1.0, out=False):
        v = np.broadcast_to(np.asarray(v, float), self.a.shape)
        self._put(where if out else where & self.A, self.ramp(m, v), a)

    def dot(self, x, y, colour, a=1.0, out=False):
        x, y = int(x), int(y)
        if self.full:
            x, y = x % self.W, y % self.H
        if 0 <= x < self.W and 0 <= y < self.H and (out or self.A[y, x]):
            m = np.zeros(self.a.shape, bool)
            m[y, x] = True
            self._put(m, colour, a)

    def stamp(self, rows, x, y, key, out=False):
        """A small picture made of letters. `key` says which colour (and how much of it) a letter is."""
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in key and key[ch] is not None:
                    c = key[ch]
                    self.dot(x + i, y + j, c[:3], c[3] if len(c) > 3 else 1, out)

    def ill(self, colour=(66, 20, 32), a=(.1, .2, .32)):
        """The whole block loses its healthy colour."""
        self.over(self.A, colour, a[self.t - 1])

    # ------------------------------------------------------------ flesh
    def flesh(self, where, v=.42, seed=0, m=MEAT, fibre=True, rim=True, out=False):
        """Wet meat. It lies deeper than the block, so its upper edge is in shadow."""
        where = where if out else where & self.A
        s = np.sin(2 * np.pi * (self.Y * 2 + self.X) / self.W + np.pi * self.soft(2, seed + 40))
        big = self.soft(3, seed + 41)
        self.mat(where, m, v + (.12 * s if fibre else 0) + .14 * big + .06 * self.grain(seed + 42), out=out)
        if fibre and m is MEAT:
            self.mat(where & (s > .86) & (big > -.1), SINEW, .3 + .25 * big, out=out)
        if rim:
            up = np.roll(where, 1, 0) if self.full else np.vstack([where[:1], where[:-1]])
            self.mat(where & ~up, DARK, .5, .85, out=out)

    def lip(self, where, m=SINEW, v=.62, a=.9):
        """A pale swollen edge below and beside a wound."""
        w = where
        self.mat((np.roll(w, 1, 1) | np.roll(w, -1, 1)) & ~w, m, v - .3, a * .6)
        self.mat(np.roll(w, 1, 0) & ~w, m, v, a)

    def bleed(self, where, seed=5, chance=.4, far=3, m=CLOT, v=.5):
        """Blood runs down from here."""
        dice = np.random.default_rng([self.seed, seed])
        end = where & ~(np.roll(where, -1, 0))
        for y, x in zip(*np.where(end)):
            if dice.random() < chance:
                for i in range(1, 1 + dice.integers(1, far + 1)):
                    self.dot(x, y + i, self.ramp(m, v - .05 * i), .85 - .12 * i)

    def veins(self, seed=0, count=3, far=14, m=VESSEL, v=None, start=None, a=.92, branch=.25, out=False):
        """Vessels that grow longer with every stage."""
        dice = np.random.default_rng([self.seed, seed, 77])
        v = (.78 if self.mean < 95 else .42) if v is None else v
        ys, xs = np.where(self.A)
        if not len(xs):
            return
        todo = []
        for i in range(count):
            if start:
                x, y, angle = start[i % len(start)]
            else:
                j = dice.integers(len(xs))
                x, y, angle = xs[j], ys[j], dice.uniform(0, 2 * np.pi)
            todo.append((x + .5, y + .5, angle, far, 0))
        reach = {1: .4, 2: .72, 3: 1}[self.t]
        while todo:
            x, y, angle, left, depth = todo.pop()
            steps = int(left * reach)
            for i in range(left):
                angle += dice.uniform(-.55, .55)
                split = dice.random() < branch and depth < 2 and i > 1
                turn = dice.choice((-1, 1)) * dice.uniform(.7, 1.2)
                if i < steps:
                    shade = v - .2 * (i / max(left, 1)) - .12 * depth + dice.uniform(-.06, .06)
                    self.dot(np.floor(x), np.floor(y), self.ramp(m, shade), a, out)
                    if split:
                        todo.append((x, y, angle + turn, max(2, (left - i) // 2), depth + 1))
                x, y = x + np.cos(angle), y + np.sin(angle)

    def tube(self, points, r, m=GUT, v=.62, part=1.0, ring=3.2, out=False, wrap=True):
        """A bowel, a worm or a finger: round, lit from above, with folds across it."""
        p = np.asarray(points, float)
        seg = np.hypot(*np.diff(p, axis=0).T)
        at = np.concatenate([[0], np.cumsum(seg)])
        s = np.linspace(0, at[-1] * part, max(2, int(at[-1] * part * 3)))
        px, py = np.interp(s, at, p[:, 0]), np.interp(s, at, p[:, 1])
        dx = self.X[..., None] + .5 - px
        dy = self.Y[..., None] + .5 - py
        if wrap and self.full:
            dx, dy = (dx + self.W / 2) % self.W - self.W / 2, (dy + self.H / 2) % self.H - self.H / 2
        d = np.hypot(dx, dy)
        i = d.argmin(-1)
        near = np.take_along_axis(d, i[..., None], -1)[..., 0]
        side = np.take_along_axis(dy, i[..., None], -1)[..., 0]
        k = near < r
        fold = (np.abs((s[i] % ring) - ring / 2) < .55) if ring else np.zeros(k.shape, bool)
        shadow = np.roll(k, 1, 0) & ~k
        self.mat(shadow, DARK, .5, .7, out)
        self.mat(k, m, v - .32 * side / r - .16 * fold, out=out)
        return k

    # ------------------------------------------------------------ organs
    def eye(self, x, y, size=1, open_=None, iris=None, out=False, ball=BALL):
        """`size` 0 to 3. It is closed in the first stage, half open in the second and stares in the third."""
        o = (self.t - 1) if open_ is None else open_
        if self.calm:
            return
        iris = iris or self.look
        lid, low = self.ramp(DARK, .6), self.ramp(MEAT, .8)
        own = np.clip(self.tone * .62, 0, 170)  # the lid is still half of the block it was
        key = {'L': lid, 'l': low, 'w': self.ramp(ball, .9), 'v': (214, 150, 132), 'i': iris[0], 'h': iris[1], 'p': (12, 4, 8), 's': .5 * own + .5 * self.ramp(SKIN, .5), 'S': .55 * own * .7 + .45 * self.ramp(SKIN, .15), 'd': (*self.ramp(DARK, .5), .45)}
        pics = {
            0: (('...', 'LLL', '...'), ('LLL', 'LpL', '...'), ('LLL', 'wpi', '...')),
            1: (('.....', '.sss.', 'LLLLL', '.d.d.'), ('.LLL.', 'SsssS', 'LipwL', '.lll.'), ('.LLL.', 'LwihL', 'LvpiL', '.lll.')),
            2: (('..ddd..', '.sssss.', 'LsssssL', '.LLLLL.', '..d.d..'), ('.LLLLL.', 'SsssssS', 'LSSSSSL', 'LvipiwL', '.lllll.'), ('.LLLLL.', 'LwiihvL', 'wiippiw', 'LviiiwL', '.lllll.')),
            3: (('..ddddd..', '.dsssssd.', '.sssssss.', 'LSsssssSL', '.LLLLLLL.', '..d.d.d..', '.........'),
                ('..LLLLL..', '.LsssssL.', 'LsssssssL', 'LLLLLLLLL', 'LviippiwL', '.LviiiwL.', '..lllll..'),
                ('..LLLLL..', '.LviiivL.', 'LwiihhiwL', 'wviipppvw', 'LwiippiwL', '.LviiivL.', '..lllll..')),
        }[size][o]
        self.stamp(pics, round(x - len(pics[0]) / 2), round(y - len(pics) / 2), key, out)

    def mouth(self, x0, y0, x1, y1, open_=None, up=False, gum=True, teeth=TOOTH, seed=0, long=1.0, out=False):
        """Teeth from both sides over a dark throat. `up` turns it upright."""
        o = {1: .12, 2: .5, 3: 1}[self.t] if open_ is None else open_
        if self.calm:
            return np.zeros(self.a.shape, bool)
        X, Y = (self.Y, self.X) if up else (self.X, self.Y)
        if up:
            x0, y0, x1, y1 = y0, x0, y1, x1
        cx, cy, hw, hh = (x0 + x1) / 2, (y0 + y1) / 2, (x1 - x0) / 2, max(.5, (y1 - y0) / 2 * o)
        fx = np.abs(X + .5 - cx) / hw
        edge = hh * np.sqrt(np.clip(1 - fx ** 2.6, 0, 1))
        dy = Y + .5 - cy
        k = (fx < 1) & (np.abs(dy) < np.maximum(edge, .5))
        if gum:
            g = (fx < 1.12) & (np.abs(dy) < np.maximum(edge, .5) + 1.1) & ~k
            self.mat(g, SINEW, .55 - .12 * np.sign(dy) + .12 * self.grain(seed + 60), out=out)
        self.mat(k, DARK, .12 + .25 * np.abs(dy) / max(hh, 1), out=out)
        if o < .25:
            return k
        i = np.floor(X - x0).astype(int)
        dice = np.random.default_rng([self.seed, seed, 5])
        length = dice.uniform(.45, .95, 64)
        n = np.clip(i // 1, 0, 63)
        reach = np.maximum(1, np.round(edge * length[n] * long))
        top = (dy < 0) & (np.abs(dy) > edge - reach) & (i % 2 == 0)
        low = (dy > 0) & (np.abs(dy) > edge - np.maximum(1, np.round(edge * length[(n + 31) % 64] * long))) & (i % 2 == 1)
        self.mat(k & (top | low), teeth, .5 + .45 * np.clip(1 - np.abs(dy) / (edge + .01), 0, 1) + .1 * (i % 3 == 0), out=out)
        return k

    def endless(self, y, high, seed=0, wave=1.0):
        """A mouth that runs on through the next block and never ends."""
        o = {1: .5, 2: high * .55, 3: high}[self.t]
        if self.calm:  # here it is shut
            o = max(.5, o * .3) * np.ones(self.W)
        else:  # and there it opens
            o = np.maximum(.5, o * (.3 + .7 * np.sin(np.pi * (np.arange(self.W) + .5) / self.W) ** .5))
        o = o[self.X]
        mid = y + wave * np.sin(2 * np.pi * (self.X + .5) / self.W + self.root % 7)
        dy = self.Y + .5 - mid
        k = np.abs(dy) < o
        self.mat((np.abs(dy) < o + 1) & ~k, SINEW, .55 - .15 * np.sign(dy) + .1 * self.grain(seed + 3))
        self.mat(k, DARK, .1 + .2 * np.abs(dy) / o)
        if self.t > 1 and not self.calm:
            dice = np.random.default_rng([self.seed, seed, 9])
            up, down = dice.uniform(.5, 1.15, self.W) * o[0], dice.uniform(.5, 1.15, self.W) * o[0]
            x = self.X
            self.mat(k & (dy < 0) & (x % 2 == 0) & (-dy > o - up[x]), TOOTH, .55 + .1 * (x % 3))
            self.mat(k & (dy > 0) & (x % 2 == 1) & (dy > o - down[x]), TOOTH, .55 + .1 * (x % 3))
        return k

    def ribs(self, x0, y0, x1, y1, step=4, spine=False, v=.75, up=False):
        """Bars of bone across a wound."""
        n = 0
        a, b = (x0, x1) if up else (y0, y1)
        for p in range(int(a) + 1, int(b), step):
            r = self.rect(p, y0, p + 1, y1) if up else self.rect(x0, p, x1, p + 1)
            s = self.rect(p + 1, y0, p + 2, y1) if up else self.rect(x0, p + 1, x1, p + 2)
            self.mat(r, RIB, v + .12 * self.grain(n + 7))
            self.mat(s, RIB, .22, .9)
            n += 1
        if spine:
            c = (x0 + x1) / 2
            self.spine(c, y0, y1, 4)

    def spine(self, x, y0, y1, step=4, wide=2, v=.8):
        """Vertebrae, one below the other."""
        for y in range(int(y0), int(y1), step):
            self.mat(self.rect(x - wide, y + 1, x + wide, y + 3), RIB, v)
            self.mat(self.rect(x - wide - 1, y + 1, x - wide, y + 2) | self.rect(x + wide, y + 1, x + wide + 1, y + 2), RIB, v - .2)
            self.mat(self.rect(x - wide, y + 3, x + wide, y + 4), RIB, .25)
            self.mat(self.rect(x - wide + 1, y, x + wide - 1, y + 1), CLOT, .6)

    def boils(self, count, seed=0, r=1.6, head=PUS, rim=CLOT, where=None):
        """Blisters with something in them."""
        dice = np.random.default_rng([self.seed, seed, 13])
        n = max(1, round(count * {1: .35, 2: .7, 3: 1}[self.t]))
        spots = []
        ys, xs = np.where(self.A if where is None else where & self.A)
        for _ in range(count * 12):
            if len(spots) >= count or not len(xs):
                break
            j = dice.integers(len(xs))
            p = (xs[j] + .5, ys[j] + .5)
            if all(max(min(abs(p[0] - q[0]), self.W - abs(p[0] - q[0])), min(abs(p[1] - q[1]), self.H - abs(p[1] - q[1]))) > r * 2 for q in spots):
                spots.append(p)
        for i, (x, y) in enumerate(spots[:n]):
            q = r * (1.15 if i % 3 == 0 else .8) * {1: .75, 2: .9, 3: 1}[self.t]
            dx, dy = (self.X + .5 - x + self.W / 2) % self.W - self.W / 2, (self.Y + .5 - y + self.H / 2) % self.H - self.H / 2
            d = np.hypot(dx, dy)
            self.mat(d < q + .8, rim, .45 + .15 * (dy < 0))
            self.mat(d < q, head, .55 - .25 * (dx + dy) / (q + .5))
        return spots[:n]

    def burrows(self, count, seed=0, big=True):
        """Holes with a grub in them."""
        dice = np.random.default_rng([self.seed, seed, 17])
        n = max(1, round(count * {1: .35, 2: .7, 3: 1}[self.t]))
        spots = []
        for _ in range(count * 14):
            p = dice.integers(0, self.W), dice.integers(0, self.H)
            if all(max(min(abs(p[0] - q[0]), self.W - abs(p[0] - q[0])), min(abs(p[1] - q[1]), self.H - abs(p[1] - q[1]))) > 3 for q in spots):
                spots.append(p)
            if len(spots) == count:
                break
        d0, d1, rim, lit = self.ramp(DARK, .1), self.ramp(DARK, .5), self.ramp(SKIN, .3), self.ramp(SKIN, .72)
        grub, head = self.ramp(PALE, .92), (120, 60, 40)
        for i, (x, y) in enumerate(spots[:n]):
            if big and i % 3 != 2:
                self.stamp(('.rrr.', 'rdddr', 'rdddr', '.lll.'), x, y, {'r': rim, 'd': d0, 'l': lit})
                if self.t > 1 and i % 2 == 0:
                    self.stamp(('gg', '.b') if i % 4 else ('bg', 'g.'), x + 1, y + 1, {'g': grub, 'b': head})
            else:
                self.stamp(('.r.', 'rdr', '.l.'), x, y, {'r': rim, 'd': d1, 'l': lit})
                if self.t == 3:
                    self.dot(x + 1, y + 1, grub)

    def strands(self, count, far=5, m=HAIR, where=None, seed=0, turn=None, v=.4, a=1.0, out=False):
        """Hair that lies in one direction and swirls."""
        dice = np.random.default_rng([self.seed, seed, 23])
        flow = self.soft(2, seed + 70) * np.pi * 1.1 + (dice.uniform(0, 2 * np.pi) if turn is None else turn)
        ys, xs = np.where(self.A if where is None else where & self.A)
        for i in range(count):
            if not len(xs):
                return
            j = dice.integers(len(xs))
            x, y, shade = xs[j] + .5, ys[j] + .5, v + dice.uniform(-.25, .3)
            for k in range(int(dice.integers(max(2, far - 2), far + 2))):
                self.dot(np.floor(x), np.floor(y), self.ramp(m, shade + .05 * k), a, out)
                w = flow[int(y) % self.H, int(x) % self.W]
                x, y = x + np.cos(w), y + np.sin(w)

    def stitch(self, x0, y0, x1, y1, step=3, gap=True, seed=0):
        """A cut that somebody has sewn up. It opens again."""
        n = int(max(abs(x1 - x0), abs(y1 - y0)))
        flat = abs(x1 - x0) >= abs(y1 - y0)
        for i in range(n + 1):
            x, y = x0 + (x1 - x0) * i / max(n, 1), y0 + (y1 - y0) * i / max(n, 1)
            self.dot(x, y, self.ramp(CLOT, .35 + .3 * (i % 3 == 0)))
            if gap and self.t == 3 and i % step:
                self.dot(x + (not flat), y + flat, self.ramp(MEAT, .3))
        for i in range(1, n + 1, step):
            x, y = x0 + (x1 - x0) * i / max(n, 1), y0 + (y1 - y0) * i / max(n, 1)
            for j in (-1, 0, 1) + ((2,) if self.t == 3 else ()):
                self.dot(x + (0 if flat else j), y + (j if flat else 0), self.ramp(HAIR, .15 if j else .5))

    HAND = ('..#.#....', '#.#.#.#..', '#.#.#.#..', '#.#.#.#.#', '#######.#', '#########', '.#######.', '..#####..', '...###...')

    def hand(self, x, y, how='press', flip=False, a=None):
        """A hand: `press` pushes from the inside, `print` was left in blood, `under` lies deep below."""
        if self.variant == 3:
            return np.zeros(self.a.shape, bool)
        rows = [r[::-1] if flip else r for r in self.HAND]
        k = np.zeros(self.a.shape, bool)
        for j, r in enumerate(rows):
            for i, ch in enumerate(r):
                if ch == '#' and 0 <= y + j < self.H and 0 <= x + i < self.W:
                    k[y + j, x + i] = True
        a = {1: .28, 2: .55, 3: .85}[self.t] if a is None else a
        if how == 'print':
            self.mat(k & (self.grain(31) > -.75), CLOT, .5 + .25 * self.grain(32), a)
            self.bleed(k, 33, .3, 3)
        elif how == 'under':
            self.over(k, self.ramp(PALE, .5), a * .75)
            self.over(np.roll(k, 1, 0) & ~k, (8, 6, 18), a * .5)
        else:
            up = k & ~np.roll(k, 1, 0) | k & ~np.roll(k, 1, 1)
            down = np.roll(np.roll(k, 1, 0), 1, 1) & ~k
            self.over(k, (255, 235, 225), a * .22)
            self.over(up, (255, 245, 235), a * .5)
            self.over(down, (10, 0, 6), a * .7)
        return k

    def face(self, cx, cy, s=1.0, a=None, scream=True, teeth=True):
        """Somebody presses their face against it from the inside. The block keeps its colour."""
        a = {1: .3, 2: .6, 3: 1}[self.t] if a is None else a
        if self.calm:  # only a hand, or nobody
            self.hand(3, 4, 'press', bool(self.seed % 2))
            return
        x, y = (self.X + .5 - cx) / s, (self.Y + .5 - cy) / s
        head = np.hypot(x / 5.4, (y + .2) / 6.9)
        light = np.clip(1 - head, 0, 1)
        dark = self.mean < 104
        glow = (205, 180, 176) if dark else (255, 240, 230)
        self.over(head < 1, glow, a * ((.2 + .45 * light) if dark else .3 * light))
        self.over((head > .86) & (head < 1.12) & (y > -3), (8, 0, 5), a * .34)
        for side in (-1, 1):
            e = np.hypot((x - 2.3 * side) / 1.55, (y + 1.6) / 1.25)
            self.over(e < 1, (8, 0, 6), a * .74)
            self.over((e >= 1) & (e < 1.75) & (y < -1.6), glow, a * .3)
        self.over((np.abs(x) < .6) & (y > -1.6) & (y < 1.4), (255, 245, 238), a * .42)
        self.over((np.abs(x - .9) < .5) & (y > -.6) & (y < 1.5), (8, 0, 6), a * .3)
        m = np.hypot(x / 1.9, (y - 3.8) / (2.1 if scream else .8) / {1: .55, 2: .8, 3: 1}[self.t])
        self.over(m < 1, (6, 0, 4), min(1, a * .95))
        self.over((m >= 1) & (m < 1.5), (255, 235, 225), a * .22)
        if teeth and self.t == 3:
            row = (m < 1) & (np.floor(self.X) % 2 == 0)
            edge = row & ~np.roll(m < 1, 1, 0)
            self.mat(edge, TOOTH, .7)

    def pixels(self):
        out = np.zeros((self.H, self.W, 4), np.uint8)
        out[..., :3] = np.clip(np.round(self.rgb), 0, 255)
        out[..., 3] = np.clip(np.round(self.a * 255), 0, 255)
        out[out[..., 3] == 0] = 0
        return out


def lay(base, over, tint=None):
    """What the player sees: the texture of the game with this over it."""
    b = base.astype(float).copy()
    if tint is not None:
        b[..., :3] *= np.array(tint) / 255
    a, o = b[..., 3:] / 255, over.astype(float)
    c = o[..., 3:] / 255
    alpha = c + a * (1 - c)
    rgb_ = (o[..., :3] * c + b[..., :3] * a * (1 - c)) / np.maximum(alpha, 1e-6)
    return np.concatenate([rgb_, alpha * 255], -1).round().clip(0, 255).astype(np.uint8)
