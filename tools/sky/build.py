"""Draws the Hollow Star as it hangs in the sky, one picture for every phase. Run it from the mod folder:
python tools/sky/build.py [sheet.png]

Coordinates are in radii of the star: the picture reaches from -2 to 2, x to the right and y up."""
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/hollowstar'
SIZE = [0, 12, 16, 24, 32, 56, 80, 112, 160, 208, 256]  # pixels, about the same size on the screen for every phase
HOLE = [0, 0, 0.12, 0.24, 0.34, 0.42, 0.5, 0.56, 0.6, 0.64, 0.68]
ROOTS = [0, 0, 0, 0, 2, 5, 9, 13, 18, 24, 32]
OPEN = {8: 0.3, 9: 0.62, 10: 0.95}  # how far the lids are apart
MIDDLE = (0.1, -0.06)  # the hole is not quite in the middle
SLANT = 0.22  # the eye lies a little askew
OVER = 3

SHELL = ['06040a', '0c0812', '15101d', '221a2c', '33283e', '4d3e56', '716078']
BLOODY = ['080307', '12070d', '1e0c14', '30131c', '491d26', '6e2c33', '96474a']
FLESH = ['0a0206', '1a050c', '2e0a14', '47111c', '651c26', '873034']
BALL = ['3c2a26', '5a4438', '7d6550', 'a08a6c', 'bfab8a', 'd3c4a4']
IRIS = ['12040a', '2c0a12', '4a1218', '6e1e1c', '8f3420', 'ad5528']
BLACK = '020103'


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


def noise(x, y, seed, scale):
    """Smooth value noise between -1 and 1."""
    rng = np.random.default_rng(seed)
    table = rng.uniform(-1, 1, (64, 64))
    x, y = x * scale + 31.7, y * scale + 17.3
    xi, yi = np.floor(x).astype(int), np.floor(y).astype(int)
    fx, fy = x - xi, y - yi
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    at = lambda a, b: table[a % 64, b % 64]
    return (at(xi, yi) * (1 - fx) + at(xi + 1, yi) * fx) * (1 - fy) + (at(xi, yi + 1) * (1 - fx) + at(xi + 1, yi + 1) * fx) * fy


def rough(x, y, seed, scale, octaves=3):
    return sum(noise(x, y, seed + k, scale * 2 ** k) / 2 ** k for k in range(octaves)) / 1.5


def ramp(colours, v):
    """Hard steps, as in any other texture of the game."""
    v = np.clip(v, 0, 0.9999) * len(colours)
    return np.array([rgb(c) for c in colours])[v.astype(int)]


class Picture:
    def __init__(self, n):
        self.n = n
        m = n * OVER
        axis = (np.arange(m) + 0.5) / m * 4 - 2
        self.x, y = np.meshgrid(axis, axis)
        self.y = -y
        self.colour = np.zeros((m, m, 3))
        self.alpha = np.zeros((m, m))

    def put(self, mask, colour, alpha=1.0):
        colour = np.broadcast_to(colour, self.colour.shape)[mask]
        a = np.broadcast_to(alpha, mask.shape)[mask]
        under = self.alpha[mask] * (1 - a)
        self.colour[mask] = (colour * a[:, None] + self.colour[mask] * under[:, None]) / np.maximum(a + under, 1e-6)[:, None]
        self.alpha[mask] = a + under

    def dab(self, cx, cy, size, colour, where=None):
        """A round spot. Only touches the pixels around it."""
        m = len(self.x)
        i0, i1 = (int(np.clip((c + 2) / 4 * m, 0, m)) for c in (cx - size, cx + size + 4 / m))
        j0, j1 = (int(np.clip((2 - c) / 4 * m, 0, m)) for c in (cy + size, cy - size - 4 / m))
        box = np.s_[j0:j1, i0:i1]
        mask = np.hypot(self.x[box] - cx, self.y[box] - cy) < size
        if where is not None:
            mask &= where[box]
        self.colour[box][mask] = colour
        self.alpha[box][mask] = 1

    def clear(self, mask):
        self.alpha = np.where(mask, 0, self.alpha)

    def image(self):
        n = self.n
        a = self.alpha.reshape(n, OVER, n, OVER)
        weight = a.sum((1, 3))
        c = (self.colour.reshape(n, OVER, n, OVER, 3) * a[..., None]).sum((1, 3)) / np.where(weight > 0, weight, 1)[..., None]
        alpha = weight / OVER ** 2
        alpha = np.where(alpha > 0.55, 1.0, np.round(alpha * 8) / 8)  # a hard edge, and a few steps for the dust
        return Image.fromarray(np.dstack([np.round(c / 6) * 6, alpha * 255]).clip(0, 255).astype(np.uint8), 'RGBA')


def edge(p, angle, seed, amount):
    """How far the rim is from the middle in this direction."""
    c, s = np.cos(angle), np.sin(angle)
    return 1 + amount * rough(c * 1.6, s * 1.6, seed, 1.7) + amount * 0.5 * rough(c * 3, s * 3, seed + 9, 3.1)


def hole(phase, x, y):
    """Below 1 inside the hole. It is a break and not a circle."""
    dx, dy = x - MIDDLE[0], (y - MIDDLE[1]) * 1.12
    angle = np.arctan2(dy, dx)
    c, s = np.cos(angle), np.sin(angle)
    size = HOLE[phase] * (1 + 0.2 * rough(c * 2, s * 2, 40, 2.2) + 0.1 * rough(c * 4, s * 4, 47, 4))
    return np.hypot(dx, dy) / np.maximum(size, 1e-6)


def dust(p, phase):
    r = np.hypot(p.x, p.y)
    smoke = rough(p.x * 0.8 + 0.3 * rough(p.x, p.y, 70, 2), p.y * 0.55, 71, 1.9, 4)
    reach = 0.35 + 0.035 * phase
    density = np.clip((1 + reach - r) / reach, 0, 1) ** 1.6 * np.clip(0.55 + smoke, 0, 1)
    p.put(density > 0.03, rgb('0d060d' if phase < 7 else '1c070b'), np.clip(density * 0.75, 0, 0.6))


def roots(p, phase, behind):
    """What hangs out of it, down towards the world. The longest ones have been growing for a while."""
    rng = np.random.default_rng(500)
    colours = SHELL if phase < 7 else BLOODY
    for k in range(ROOTS[phase]):
        start = rng.uniform(np.pi * 1.08, np.pi * 1.92) if k % 5 else rng.uniform(np.pi * 0.9, np.pi * 2.1)
        length = (0.35 + 0.75 * rng.random()) * (0.55 + 0.05 * phase)
        bend, wave, late = rng.uniform(-0.5, 0.5), rng.uniform(0.03, 0.1), rng.uniform(0, 6.3)
        thick = rng.uniform(0.018, 0.045) * (0.8 + 0.03 * phase)
        if (k % 2 == 0) != behind:
            continue
        x, y = np.cos(start) * 0.93, np.sin(start) * 0.93
        way = np.array([np.cos(start) * 0.55, np.sin(start) * 0.6 - 0.45])
        steps = 90
        # every root ends in a tip of its own before the picture does
        ways = np.arange(steps) / steps
        fall = ((way[1] * (1 - ways) - ways * 1.25) * length / steps * 1.5).sum()
        lowest = -1.5 - 0.43 * (k * 0.618 % 1)
        if y + fall < lowest:
            length *= (lowest - y) / fall
        for i in range(steps):
            t = i / steps
            down = np.array([bend * 0.45 * np.sin(t * 2.4), -1])
            step = way * (1 - t) + down * t * 1.25
            x += step[0] * length / steps * 1.5
            y += step[1] * length / steps * 1.5
            at = x + wave * np.sin(t * 7 + late) * t
            w = thick * (1 - 0.82 * t) * (1 + 0.35 * np.sin(t * 26 + late))
            p.dab(at, y, w, rgb(colours[1 if behind else 2]))
            if not behind:
                p.dab(at - w * 0.55, y, w * 0.4, rgb(colours[4]))


def shell(p, phase):
    r = np.hypot(p.x, p.y)
    angle = np.arctan2(p.y, p.x)
    rim = edge(p, angle, 3, 0.035 + 0.006 * phase)
    inside = r < rim
    z = np.sqrt(np.clip(1 - (r / rim) ** 2, 0, 1))
    nx, ny = p.x / rim, p.y / rim
    # the light comes from behind it: only a thin edge of the ground can be seen
    side = np.clip(nx * -0.55 + ny * 0.75, -1, 1)
    light = 0.12 + 0.3 * np.clip(side, 0, 1) * (1 - z) + 0.75 * np.clip(side + 0.25, 0, 1) * np.clip(1 - z * 1.7, 0, 1) ** 2
    ground = rough(nx * 1.5, ny * 1.5, 11, 2.6, 4)
    light = light + 0.13 * ground * (0.35 + light)
    cracks = np.abs(rough(nx + 0.2 * ground, ny, 23, 2.1, 3))
    light = np.where(cracks < 0.035 + 0.004 * phase, light * 0.35, light)
    p.put(inside, ramp(SHELL if phase < 7 else BLOODY, light))
    return inside


def hollow(p, phase, inside):
    """One broken wall behind the other, and behind the last one nothing."""
    h = hole(phase, p.x, p.y)
    lip = (h < 1.13) & inside
    colours = SHELL if phase < 7 else BLOODY
    above = p.y > MIDDLE[1]
    p.put(lip, np.where(above[..., None], rgb(colours[1]), rgb(colours[5 if phase > 3 else 4])))
    for k in range(4):
        dx, dy = p.x - MIDDLE[0], (p.y - MIDDLE[1]) * 1.12
        angle = np.arctan2(dy, dx) + k * 0.7
        teeth = np.abs(((angle * (7 + 2 * k) / (2 * np.pi)) % 1) - 0.5) * 2
        wall = h * (1 + (0.16 + 0.05 * k) * teeth) < 1 - 0.17 * k
        lit = (0.62 - 0.17 * k) * (0.75 + 0.35 * rough(p.x, p.y, 60 + k, 6)) * np.where(above, 0.55, 1.0)
        p.put(wall & inside, ramp(FLESH, lit) if k < 3 else rgb(BLACK))
    if phase == 6:  # a skin has grown over it, and it is not empty any more
        veins = np.abs(rough(p.x + 0.15 * rough(p.x, p.y, 81, 4), p.y, 80, 3.4, 3))
        skin = (h < 0.98) & inside
        p.put(skin, ramp(FLESH, 0.42 - 0.3 * h + 0.2 * rough(p.x, p.y, 82, 5)), 0.9)
        p.put(skin & (veins < 0.05), rgb(FLESH[4]))


def slit(phase, x, y, opening):
    """Below 0 between the lids. """
    a = SLANT
    dx, dy = x - MIDDLE[0], y - MIDDLE[1]
    u, v = dx * np.cos(a) + dy * np.sin(a), -dx * np.sin(a) + dy * np.cos(a)
    w = HOLE[phase] * 0.99
    k = np.clip(1 - (u / w) ** 2, 0, 1)
    upper = w * opening * 0.85 * k ** 0.8 + 0.012 * rough(u, v, 90, 9)
    lower = -w * opening * 0.62 * k ** 0.9 + 0.012 * rough(u, v, 91, 9)
    return np.maximum(v - upper, lower - v), u, v, w


def lids(p, phase, opening):
    h = hole(phase, p.x, p.y)
    gap, u, v, w = slit(phase, p.x, p.y, opening)
    inside = h < 0.99
    folds = np.abs(np.sin((np.abs(gap) / w) ** 0.8 * 13 + 1.6 * rough(p.x, p.y, 93, 3)))
    veins = np.abs(rough(p.x + 0.1 * rough(p.x, p.y, 95, 5), p.y, 94, 4.2, 3))
    light = 0.3 + 0.26 * folds * np.where(v > 0, 0.8, 1.05) - 0.24 * h ** 3 + 0.12 * rough(p.x, p.y, 96, 6)
    p.put(inside, ramp(FLESH, light))
    p.put(inside & (veins < 0.035) & (folds > 0.4), rgb('1a0410'))
    p.put(inside & (gap < 0.035 * w / 0.6), rgb('7a2a2e'))  # the wet edge
    p.put(inside & (gap < 0.012), rgb('16040a'))
    if opening > 0.02:
        p.clear(inside & (gap < 0))
        # thin legs where there should be lashes
        rng = np.random.default_rng(700)
        for k in range(18):
            t = rng.uniform(-0.9, 0.9)
            up = k % 3 != 0
            base = w * opening * (0.85 if up else -0.62) * (1 - t * t) ** 0.85
            long = rng.uniform(0.05, 0.13)
            lean = t * 0.5 + rng.uniform(-0.2, 0.2)
            for i in range(24):
                s = i / 24
                bu, bv = t * w + lean * long * s, base - (1 if up else -1) * long * s * (1 - 0.5 * s)
                x = MIDDLE[0] + bu * np.cos(SLANT) - bv * np.sin(SLANT)
                y = MIDDLE[1] + bu * np.sin(SLANT) + bv * np.cos(SLANT)
                p.dab(x, y, 0.013 * (1.2 - s), rgb('0a0206'), inside)


def ball(p, phase):
    """The white of the eye, which is not white."""
    h = hole(phase, p.x, p.y)
    dx, dy = p.x - MIDDLE[0], p.y - MIDDLE[1]
    r = np.hypot(dx, dy) / HOLE[phase]
    veins = np.abs(rough(dx + 0.08 * rough(dx, dy, 101, 6), dy, 100, 5, 3))
    light = 0.86 - 0.62 * r ** 2 + 0.1 * rough(dx, dy, 102, 5)
    p.put(h < 0.99, ramp(BALL, light))
    p.put((h < 0.99) & (veins < 0.05 * np.clip(r * 1.4 - 0.25, 0, 1)), rgb('6b1a1c'))


def iris(phase):
    """Its own picture, because it moves. The pupil is a hollow star."""
    p = Picture(SIZE[phase])
    r, angle = np.hypot(p.x, p.y), np.arctan2(p.y, p.x)
    size = HOLE[phase] * 0.56
    fibres = rough(np.cos(angle) * 5, np.sin(angle) * 5, 110, 3.5, 2)
    rim = size * (1 + 0.04 * fibres)
    light = 0.25 + 0.55 * np.clip(1 - np.abs(r / size - 0.62) * 2.1, 0, 1) + 0.3 * fibres * (r / size)
    p.put(r < rim, ramp(IRIS, light))
    p.put((r < rim) & (r > rim * 0.9), rgb(IRIS[0]))
    points = 7
    k = np.abs(((angle / (2 * np.pi) * points + 0.13) % 1) - 0.5) * 2
    star = size * (0.2 + (0.13 + 0.1 * (phase - 8)) + 0.36 * k ** 2.2 * (1 + 0.35 * noise(np.cos(angle) * 2, np.sin(angle) * 2, 120, 2)))
    p.put(r < star * 1.14, rgb(IRIS[0]))
    p.put(r < star, rgb(BLACK))
    return p.image()


def shards(p, phase):
    """Pieces of the shell that never fell down."""
    rng = np.random.default_rng(321)
    for k in range(max(0, phase - 3) * 3):
        angle, away, size = rng.uniform(-0.5, 1.9), rng.uniform(1.14, 1.75), rng.uniform(0.012, 0.055)
        cx, cy, turn = np.cos(angle) * away, np.sin(angle) * away, rng.uniform(0, 3)
        dx, dy = p.x - cx, p.y - cy
        u, v = dx * np.cos(turn) + dy * np.sin(turn), dy * np.cos(turn) - dx * np.sin(turn)
        piece = np.abs(u) / size + np.abs(v) / (size * 0.6) < 1 + 0.4 * np.sin(np.arctan2(v, u) * 5 + k)
        colours = SHELL if phase < 7 else BLOODY
        p.put(piece, rgb(colours[2]))
        p.put(piece & (dy - dx > size * 0.25), rgb(colours[5]))


def star(phase):
    p = Picture(SIZE[phase])
    if phase >= 3:
        dust(p, phase)
    roots(p, phase, True)
    shards(p, phase)
    inside = shell(p, phase)
    roots(p, phase, False)
    if phase >= 2:
        hollow(p, phase, inside)
    if phase == 7:
        lids(p, phase, 0.0)
    if phase >= 8:
        ball(p, phase)
    return p.image()


def lid(phase, opening):
    p = Picture(SIZE[phase])
    lids(p, phase, opening)
    return p.image()


def jobs():
    for phase in range(1, 11):
        yield f'star_{phase}', star, (phase,)
        if phase >= 8:
            yield f'iris_{phase}', iris, (phase,)
            for i, k in enumerate((1, 0.45, 0)):
                yield f'lids_{phase}_{i}', lid, (phase, OPEN[phase] * k)


def draw(job):
    name, how, what = job
    return name, how(*what)


def flakes():
    """Skin that drifts down from the sky."""
    rng = np.random.default_rng(9)
    names = []
    for i in range(4):
        image = Image.new('RGBA', (8, 8))
        x, y = 4.0, 4.0
        for k in range(5 + 2 * i):
            shade = rgb(['241018', '3a1a22', '54282c', '1a0b12'][int(rng.integers(4))]).astype(int)
            image.putpixel((int(np.clip(x, 1, 6)), int(np.clip(y, 1, 6))), (*map(int, shade), 255))
            x, y = x + rng.integers(-1, 2), y + rng.integers(-1, 2)
        image.save(ASSETS / f'textures/particle/flake_{i}.png')
        names.append(f'hollowstar:flake_{i}')
    (ASSETS / 'particles/flake.json').write_text('{\n  "textures": [\n' + ',\n'.join(f'    "{n}"' for n in names) + '\n  ]\n}\n', encoding='utf-8')


def main():
    out = ASSETS / 'textures/environment'
    out.mkdir(parents=True, exist_ok=True)
    with ProcessPoolExecutor(6) as pool:
        made = dict(pool.map(draw, jobs()))
    for name, image in made.items():
        image.save(out / f'{name}.png')
    flakes()
    if len(sys.argv) > 1:
        sheet = Image.new('RGB', (5 * 400, 2 * 400), (58, 74, 104))
        sheet.paste((110, 34, 34), (400, 400, 2000, 800))
        for phase in range(1, 11):
            whole = made[f'star_{phase}'].copy()
            if phase >= 8:
                moved = Image.new('RGBA', whole.size)
                n = SIZE[phase]
                moved.paste(made[f'iris_{phase}'], (round(MIDDLE[0] / 4 * n), round(-MIDDLE[1] / 4 * n)))
                whole = Image.alpha_composite(Image.alpha_composite(whole, moved), made[f'lids_{phase}_0'])
            whole = whole.resize((400, 400), Image.NEAREST)
            sheet.paste(whole, ((phase - 1) % 5 * 400, (phase - 1) // 5 * 400), whole)
        sheet.save(sys.argv[1])


if __name__ == '__main__':
    main()
