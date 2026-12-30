"""Flat pictures for special moves: puddles on the ground, the warning before something happens, and what parasites hold
their prey with. Called by build.py."""
import os

import numpy as np
from PIL import Image


def ramp(text):
    return np.array([[int(c[i:i + 2], 16) for i in (1, 3, 5)] for c in text.split()], float)


def noise(rng, n, cell):
    """Smooth noise from 0 to 1 that repeats at the edges."""
    k = n // cell
    g = rng.random((k, k))
    y, x = np.mgrid[0:n, 0:n] / cell
    i, j = x.astype(int), y.astype(int)
    f, h = x - i, y - j
    f, h = f * f * (3 - 2 * f), h * h * (3 - 2 * h)
    a = g[j % k, i % k] * (1 - f) + g[j % k, (i + 1) % k] * f
    b = g[(j + 1) % k, i % k] * (1 - f) + g[(j + 1) % k, (i + 1) % k] * f
    return a * (1 - h) + b * h


def cloud(rng, n, *cells):
    out = sum(noise(rng, n, c) * .6 ** i for i, c in enumerate(cells))
    return (out - out.min()) / (out.max() - out.min())


N = 64
Y, X = (np.mgrid[0:N, 0:N] + .5) / N * 2 - 1
R = np.hypot(X, Y)
A = np.arctan2(Y, X)


def paint(value, colours, alpha):
    c = ramp(colours)
    i = np.clip((value * len(c)).astype(int), 0, len(c) - 1)
    out = np.zeros((*value.shape, 4))
    out[..., :3] = c[i]
    out[..., 3] = np.clip(alpha, 0, 1) * 255
    return out


def puddle(seed, colours, edge=.28, alpha=.9, bubbles=0, bubble='#ffffff'):
    rng = np.random.default_rng(seed)
    rim = .96 - edge * cloud(rng, N, 16, 8)
    v = np.clip(cloud(rng, N, 16, 8, 4) * .75 + (R / rim) ** 6 * .3, 0, .999)
    a = np.where(R < rim, alpha, 0)
    out = paint(v, colours, a)
    line = (R < rim) & (R > rim - .07)
    out[line, :3] = ramp(colours)[0] * .7
    for _ in range(bubbles):
        d, q = .7 * np.sqrt(rng.random()), rng.random() * 6.3
        s = rng.uniform(.04, .1)
        r = np.hypot(X - d * np.cos(q), Y - d * np.sin(q))
        out[(r < s) & (R < rim), :3] = ramp(bubble)[0]
        out[(r < s * .55) & (R < rim), :3] = ramp(colours)[-2]
    return out


def web():
    rng = np.random.default_rng(3)
    out = np.zeros((N, N, 4))
    spokes = np.sort(rng.random(11) * .3 + np.arange(11)) * 2 * np.pi / 11 - np.pi
    d = np.min([np.abs((A - s + np.pi) % (2 * np.pi) - np.pi) * R for s in spokes], 0)
    k = np.argmin([(A - s) % (2 * np.pi) for s in spokes], 0)
    next_ = np.array([(np.roll(spokes, -1)[i] - spokes[i]) % (2 * np.pi) for i in range(11)])
    t = ((A - spokes[k]) % (2 * np.pi)) / next_[k]
    sag = R * (1 + .32 * np.sin(np.pi * t))
    rings = np.abs((sag * 5.5) % 1 - .5) < .13
    on = ((d < .028) | rings) & (R < .97)
    out[on] = (232, 228, 222, 235)
    dirt = on & (cloud(rng, N, 8, 4) > .62)
    out[dirt] = (150, 92, 120, 240)
    for _ in range(9):  # knots of slime
        q, r = rng.random() * 6.3, rng.uniform(.2, .8)
        out[np.hypot(X - r * np.cos(q), Y - r * np.sin(q)) < .06] = (190, 206, 90, 255)
    return out


def spores():
    rng = np.random.default_rng(5)
    v = cloud(rng, N, 16, 8, 4)
    a = np.clip(1.15 - R * 1.15, 0, 1) * (v > .33) * .85
    out = paint(v, '#2a0a1c #4d1230 #7d1c3c #a83248 #d2604e', a)
    dots = (rng.random((N, N)) > .965) & (R < .85)
    out[dots] = (238, 206, 160, 255)
    return out


def fire():
    rng = np.random.default_rng(7)
    v = cloud(rng, N, 8, 4) * .8 + (1 - R) * .4
    a = np.where((R < .95 - .35 * cloud(rng, N, 8, 4)), 1, 0)
    out = paint(np.clip(v, 0, .999), '#1a0f10 #3a1410 #8a2208 #e2520a #ff8f1c #ffd257', a)
    return out


def void():
    """Tar with eyes in it, and not one of them blinks."""
    rng = np.random.default_rng(9)
    out = puddle(9, '#020103 #070308 #0f060c #1c0a12 #35101a', .3, .97)
    taken = []
    for _ in range(400):
        q, d, s = rng.random() * 6.3, .74 * np.sqrt(rng.random()), rng.uniform(.06, .15)
        x, y = d * np.cos(q), d * np.sin(q)
        if any(np.hypot(x - u, y - v) < s + w + .05 for u, v, w in taken) or len(taken) > 12:
            continue
        taken.append((x, y, s))
        turn = rng.random() * 3.1
        a = (X - x) * np.cos(turn) + (Y - y) * np.sin(turn)
        b = -(X - x) * np.sin(turn) + (Y - y) * np.cos(turn)
        lid = np.abs(b) < s * .62 * np.clip(1 - (a / s) ** 2, 0, 1)
        r = np.hypot(a, b)
        out[lid] = (206, 190, 170, 255)
        out[lid & (np.abs(b) > s * .42 * np.clip(1 - (a / s) ** 2, 0, 1))] = (120, 26, 30, 255)
        out[lid & (r < s * .42)] = (150, 40, 14, 255)
        out[lid & (r < s * .22)] = (6, 2, 4, 255)
    return out


def gas():
    rng = np.random.default_rng(11)
    v = cloud(rng, N, 16, 8, 4)
    return paint(v, '#5a5a10 #8c8a18 #bdb424 #e0d640', np.clip(1.2 - R * 1.2, 0, 1) * (.35 + .55 * v))


def fog():
    """What was in a bag. Red and grey, and it does not move like smoke."""
    rng = np.random.default_rng(23)
    v = cloud(rng, N, 20, 9, 4)
    return paint(v, '#1d0a10 #3a1319 #5d2428 #8a4a46', np.clip(1.2 - R * 1.2, 0, 1) * (.4 + .5 * v))


def soot():
    rng = np.random.default_rng(13)
    v = cloud(rng, N, 16, 8, 4)
    rays = np.sin(A * 9 + 4 * cloud(rng, N, 16)) * .12
    return paint(v, '#050407 #0c0a10 #17131d #2a2034 #4b2a6a', np.where(R < .8 + rays, .95, 0))


def frost():
    rng = np.random.default_rng(15)
    star = np.abs(np.sin(A * 4 + .5 * np.sin(R * 9))) ** 4
    v = np.clip(.35 + .4 * star + .4 * cloud(rng, N, 8, 4) - R * .2, 0, .999)
    out = paint(v, '#33434e #566a74 #7f949b #aebdc0 #e6ebe8', np.where(R < .7 + .27 * star, .88, 0))
    red = vessels(48, 5, .8, .035)
    out[red > .3] = (92, 22, 30, 225)
    return out


def ink():
    rng = np.random.default_rng(17)
    out = puddle(17, '#07050f #0e0a1e #181034 #261a4e #40307a', .5, .95)
    drops = np.zeros((N, N), bool)
    for _ in range(12):
        q, r = rng.random() * 6.3, rng.uniform(.75, .95)
        drops |= np.hypot(X - r * np.cos(q), Y - r * np.sin(q)) < rng.uniform(.03, .07)
    out[drops] = (14, 10, 30, 240)
    return out


def vessels(seed, n, wild=.5, thick=.05):
    """Distance field of veins that branch from the middle to the rim: 1 in the middle of a vein, 0 outside."""
    rng = np.random.default_rng(seed)
    v = np.zeros((N, N))

    def grow(x, y, angle, width, left):
        while left > 0 and width > .008:
            angle += rng.normal(0, wild * .35)
            back = np.arctan2(y, x)  # always on its way out
            angle += .25 * np.sin(back - angle)
            x, y = x + .035 * np.cos(angle), y + .035 * np.sin(angle)
            if np.hypot(x, y) > .97:
                return
            np.maximum(v, np.clip(1.4 - np.hypot(X - x, Y - y) / width, 0, 1), out=v)
            left -= .035
            width *= .985
            if rng.random() < .075:
                grow(x, y, angle + rng.choice((-1, 1)) * rng.uniform(.5, 1.1), width * .72, left * .8)
    for i in range(n):
        q = 2 * np.pi * (i + rng.uniform(-.3, .3)) / n
        grow(.05 * np.cos(q), .05 * np.sin(q), q, thick, 1.3)
    return v


def veins():
    """Under the skin of the ground. This shows how far it is going to reach."""
    v = vessels(41, 7, .95, .045)
    out = paint(np.clip(v * .8 + .1, 0, .999), '#16040a #2a0610 #4a0a14 #74121a #96242a', np.where(v > .12, .55 + .45 * v, 0))
    ragged = R / (.99 - .3 * cloud(np.random.default_rng(42), N, 16, 8))
    rim = (ragged > .88) & (ragged < 1) & (cloud(np.random.default_rng(43), N, 4) > .3)
    out[rim & (v < .12)] = (58, 8, 16, 190)
    pale = (ragged < .88) & (v < .12)
    out[pale] = (34, 6, 12, 70)
    return out


def stain():
    """Blood that comes up through the ground."""
    rng = np.random.default_rng(45)
    edge = .97 - .3 * cloud(rng, N, 16, 8) - .1 * cloud(rng, N, 4)
    v = np.clip(cloud(rng, N, 16, 8, 4) * .7 + .1 + .25 * (R / edge) ** 4, 0, .999)
    out = paint(v, '#1a0307 #2c050b #470911 #650f17 #8a1b20', np.where(R < edge, .86, 0))
    for _ in range(26):  # drops
        q, d, s = rng.random() * 6.3, rng.uniform(.72, .95), rng.uniform(.012, .04)
        out[np.hypot(X - d * np.cos(q), Y - d * np.sin(q)) < s] = (84, 12, 18, 230)
    shine = (cloud(rng, N, 8, 4) > .78) & (R < edge * .8)
    out[shine, :3] = (168, 52, 50)
    return out


def shadow():
    """Something hangs above you, and it has fingers."""
    a = np.clip(1.25 - R / .5, 0, 1)
    for i in range(7):
        q = i * 2 * np.pi / 7 + .2
        for k in np.linspace(.25, .95, 26):
            bend = q + .35 * (k - .4) ** 2 * (1 if i % 2 else -1)
            w = .115 * (1.15 - k) + .02 + .02 * (abs(k - .6) < .06)
            a = np.maximum(a, np.clip(1.5 - np.hypot(X - k * np.cos(bend), Y - k * np.sin(bend)) / w, 0, 1))
    out = np.zeros((N, N, 4))
    out[..., :3] = (6, 2, 5)
    out[..., 3] = a * 225
    return out


# ================================================================ lines: u across, v along; they repeat along v
def line(seed, colours, w=16, h=32):
    rng = np.random.default_rng(seed)
    x = np.abs((np.arange(w) + .5) / w * 2 - 1)
    v = np.clip(.75 - .55 * x[None] ** 2 + (noise(rng, 32, 4)[:h, :w] - .5) * .5, 0, .999)
    return paint(v, colours, np.ones((h, w))), rng


def tongue():
    t, rng = line(31, '#3a0a20 #6a1430 #94263e #b83c4c #e0707a')
    t[rng.random((32, 16)) > .93] = (246, 190, 180, 255)
    return t


def tentacle():
    t, _ = line(33, '#1b0826 #34104a #55217a #7a3aa6 #a86ad0')
    for y in range(2, 32, 6):
        for x in (5, 9):
            t[y:y + 3, x:x + 3] = (232, 170, 180, 255)
            t[y + 1, x + 1] = (74, 16, 40, 255)
    return t


def worm():
    t, _ = line(35, '#4a1530 #7a2a45 #a84a5c #cf7378 #eb9f98')
    t[::5] = (54, 18, 44, 255)
    t[1::5, 6:10] = (31, 194, 184, 255)
    return t


def chain():
    t = np.zeros((32, 16, 4))
    for i in range(4):
        y = i * 8
        if i % 2 == 0:
            t[y:y + 9, 4:12] = (74, 76, 84, 255)
            t[y:y + 9, 5:7] = (143, 153, 166, 255)
            t[y + 2:y + 7, 7:9] = 0
        else:
            t[y - 1:y + 9, 7:9] = (98, 107, 121, 255)
            t[y - 1:y + 9, 7] = (188, 197, 205, 255)
    t[3:6, 10:12] = (122, 26, 34, 255)
    t[20:22, 7:9] = (122, 26, 34, 255)
    return t


def sting():
    t, _ = line(39, '#07060f #110f20 #1c1935 #2b264f #56609c')
    t[::6] = (134, 180, 204, 255)
    t[3::6, 7:9] = (201, 224, 58, 255)
    return t


def nerve():
    """A bundle of wet cords."""
    t, rng = line(47, '#3a0812 #6d1520 #9c2c33 #c4585a #e39a92')
    for k, (colour, off) in enumerate((((236, 214, 190, 255), 0), ((104, 14, 26, 255), 2.1), ((214, 120, 116, 255), 4.2))):
        for y in range(32):
            x = 7.5 + 5 * np.sin(y / 32 * 2 * np.pi * (1 + k % 2) + off)
            t[y, int(round(x))] = colour
    return t


MARKS = {
    'acid': lambda: puddle(1, '#2c3a08 #56700d #8fb016 #c9e03a #f4fb9a', .3, .92, 9, '#f4fb9a'), 'web': web, 'spores': spores, 'fire': fire, 'frost': frost, 'ink': ink, 'gas': gas, 'soot': soot,
    'fog': fog, 'slime': lambda: puddle(19, '#1f4a14 #35761f #56a634 #84d25a #baf088', .3, .85, 6, '#d6ffb0'), 'void': void, 'veins': veins, 'stain': stain, 'shadow': shadow,
    'tether_tongue': tongue, 'tether_tentacle': tentacle, 'tether_worm': worm, 'tether_chain': chain, 'tether_sting': sting, 'tether_nerve': nerve}


def build(assets):
    folder = os.path.join(assets, 'textures', 'entity', 'moves')
    os.makedirs(folder, exist_ok=True)
    for name, make in MARKS.items():
        Image.fromarray(np.clip(make(), 0, 255).astype(np.uint8)).save(os.path.join(folder, name + '.png'))
