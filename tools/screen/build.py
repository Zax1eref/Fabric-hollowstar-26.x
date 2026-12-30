"""Makes what an infected player sees: the cells above the food bar, the icons of the medicine, the veins around the
screen and the post effects that blur the sight. Run it from the mod folder: python tools/screen/build.py"""
import json
from pathlib import Path

import numpy as np
from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/hollowstar'

# The same colours as in tools/item_models/items.py.
FLESH = ['2a0a1c', '4a1028', '741a35', '9c2b44', 'c24a58', 'e07a78', 'f5b3a6']
VEIN = ['1b0826', '34104a', '55217a', '7a3aa6']
TEAL = ['11808a', '1fc2b8', '6ff5dc']
VIOLET = ['6a1fc0', 'a24bf0', 'd694ff']
STRONGEST = 14  # as in SickSight


def rgb(h):
    return [int(h[i:i + 2], 16) for i in (0, 2, 4)]


def save(image, path):
    path = ASSETS / path
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def pixels(rows, colours):
    image = Image.new('RGBA', (len(rows[0]), len(rows)))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                image.putpixel((x, y), (*rgb(colours[c]), 255))
    return image


# ---------------------------------------------------------------- the row of cells

CELL = ['..#####..',
        '.#ddddd#.',
        '#ddmmmdd#',
        '#dmlhlmd#',
        '#dmhPhmd#',
        '#dmlhlmd#',
        '#ddmmmdd#',
        '.#ddddd#.',
        '..#####..']
FILLED = {'#': '000000', 'd': FLESH[2], 'm': FLESH[3], 'l': FLESH[4], 'h': TEAL[1], 'P': '10040f'}
CALM = {'#': '000000', 'd': '1d3f6e', 'm': '2f63a3', 'l': '5b93d6', 'h': 'a8d4ff', 'P': '10203a'}
HOLLOW = {'#': '000000', 'd': '2b1a2c', 'm': '1e1220', 'l': '1e1220', 'h': '1e1220', 'P': '1e1220'}


def cells():
    save(pixels(CELL, HOLLOW), 'textures/gui/sprites/hud/infection_empty.png')
    for colours, end in ((FILLED, ''), (CALM, '_suppressed')):
        full = pixels(CELL, colours)
        save(full, f'textures/gui/sprites/hud/infection_full{end}.png')
        half = full.copy()  # the row fills from the right, like the food bar
        half.paste((0, 0, 0, 0), (0, 0, 4, 9))
        save(half, f'textures/gui/sprites/hud/infection_half{end}.png')


# ---------------------------------------------------------------- effect icons

SUPPRESSED = ['..................',
              '......######......',
              '......#gggg#......',
              '......######......',
              '.......#ww#.......',
              '.......#ww#.......',
              '......##ww##......',
              '.....#wwwwww#.....',
              '.....#wBBBBw#.....',
              '....#wBbbbbBw#....',
              '....#wbbllbbw#....',
              '....#wblwwlbw#....',
              '....#wbbllbbw#....',
              '....#wBbbbbBw#....',
              '....#wwBBBBww#....',
              '.....########.....',
              '..................',
              '..................']
VACCINATED = ['..................',
              '...############...',
              '..#yyyyyyyyyyyy#..',
              '..#yoooooooooov#..',
              '..#yoooowwoooov#..',
              '..#yoooowwoooov#..',
              '..#yoooowwoooov#..',
              '..#yowwwwwwwwov#..',
              '..#yowwwwwwwwov#..',
              '..#yoooowwoooov#..',
              '...#yooowwooov#...',
              '...#yooowwooov#...',
              '....#yooooooo#....',
              '.....#yoooov#.....',
              '......#yoov#......',
              '.......#vv#.......',
              '........##........',
              '..................']

KIN = ['..................',  # a mouth that says what they want to hear
       '....##########....',
       '..##tTtTtTtTtT##..',
       '.#dT#t#T#t#T#tTd#.',
       '#dd#t#T#t#T#t#Tdd#',
       '#d##############d#',
       '#d#####bbbb#####d#',
       '#dd###bBBBBb###dd#',
       '.#dd##bBllBb##dd#.',
       '..#d##bBllBb##d#..',
       '..#tT#bBlBBb#tT#..',
       '...#tTbBlBBbtT#...',
       '....##bBlBBb##....',
       '......bBlBBb......',
       '......bBlBBb......',
       '.......bBBb.......',
       '........bb........',
       '..................']


def effects():
    save(pixels(KIN, {'#': '14060d', 'd': '7a2033', 't': 'd9cfae', 'T': 'a8946c', 'b': '16245c', 'B': '2a48c0', 'l': '6f92f0'}), 'textures/mob_effect/kin.png')
    save(pixels(SUPPRESSED, {'#': '0d1a2e', 'g': '9aa4ad', 'w': 'd8ecff', 'B': '1f4f9c', 'b': '3b7bd6', 'l': '8dc0ff'}), 'textures/mob_effect/suppressed.png')
    save(pixels(VACCINATED, {'#': '2e1c05', 'y': 'ffe08a', 'o': 'd99a2b', 'v': '94601a', 'w': 'fff6dd'}), 'textures/mob_effect/vaccinated.png')


# ---------------------------------------------------------------- veins around the screen

W, H = 480, 270
YY, XX = np.mgrid[0:H, 0:W].astype(float)
#: 0 at the edge of the screen, 1 in the middle, the same distance on all sides
INSIDE = np.minimum(np.minimum(XX, W - 1 - XX), np.minimum(YY, H - 1 - YY)) / (H / 2)


def noise(size, seed):
    rng = np.random.default_rng(seed)
    gw, gh = int(W / size) + 3, int(H / size) + 3
    grid = rng.random((gh, gw)) * 2 - 1
    u, v = XX / size, YY / size
    i, j = u.astype(int), v.astype(int)
    a, b = u - i, v - j
    a, b = a * a * (3 - 2 * a), b * b * (3 - 2 * b)
    return (grid[j, i] * (1 - a) + grid[j, i + 1] * a) * (1 - b) + (grid[j + 1, i] * (1 - a) + grid[j + 1, i + 1] * a) * b


def ramp(colours, shade):
    table = np.array([rgb(c) for c in colours], float)
    return table[np.clip((shade * len(colours)).astype(int), 0, len(colours) - 1)]


def vein(field, rng, x, y, angle, width, length, depth=0):
    """Walks inwards and splits. field keeps how deep inside a vein each pixel is, 0 to 1."""
    turn = 0
    for step in range(int(length)):
        w = width * (1 - step / length) ** .7 + .35
        r = int(w + 2)
        x0, x1, y0, y1 = max(0, int(x) - r), min(W, int(x) + r + 1), max(0, int(y) - r), min(H, int(y) + r + 1)
        if x0 >= x1 or y0 >= y1:
            if step > 6:
                return
        else:
            d = np.hypot(XX[y0:y1, x0:x1] - x, YY[y0:y1, x0:x1] - y)
            part = field[y0:y1, x0:x1]
            np.maximum(part, np.clip(1 - d / (w + .5), 0, 1) * (.55 + .45 * min(1, w / 2)), out=part)
        turn = turn * .72 + rng.normal(0, .075)
        angle += turn
        x += np.cos(angle)
        y += np.sin(angle)
        if depth < 3 and step > 5 and rng.random() < .05:
            vein(field, rng, x, y, angle + rng.choice([-1, 1]) * rng.uniform(.5, 1), w * .7, (length - step) * rng.uniform(.4, .75), depth + 1)


def network(seed, count, width, length):
    rng = np.random.default_rng(seed)
    field = np.zeros((H, W))
    around = 2 * (W + H)
    for k in range(count):
        p = (k + rng.uniform(-.35, .35)) / count * around % around
        x, y = ((p, 0) if p < W else (W - 1, p - W) if p < W + H else (2 * W + H - p, H - 1) if p < 2 * W + H else (0, around - p))
        aim = np.arctan2(H / 2 - y + rng.normal(0, 40), W / 2 - x + rng.normal(0, 70))
        corner = min(x, W - x) / W + min(y, H - y) / H  # longer from the corners, so the middle stays free
        vein(field, rng, x, y, aim, width * rng.uniform(.7, 1.3), length * rng.uniform(.6, 1.25) * (1.35 - corner))
    return field


def picture(colour, alpha):
    data = np.dstack([colour, np.clip(alpha, 0, 1) * 255]).round().astype(np.uint8)
    return Image.fromarray(data, 'RGBA')


def over(below, above):
    """Puts one (colour, alpha) on top of another."""
    (c0, a0), (c1, a1) = below, above
    a = a1 + a0 * (1 - a1)
    return np.where(a[..., None] > 0, (c1 * a1[..., None] + c0 * (a0 * (1 - a1))[..., None]) / np.maximum(a, 1e-6)[..., None], 0), a


def veins(field, colours, strength):
    return ramp(colours, np.clip(field * 1.05 + noise(3, 9) * .08, 0, .99)), np.clip(field * 2.6, 0, 1) * strength


def shadow(reach, strength, colour, seed):
    edge = np.clip(1 - INSIDE / reach + noise(38, seed) * .22 + noise(15, seed + 1) * .1, 0, 1)
    return np.broadcast_to(np.array(rgb(colour), float), (H, W, 3)), edge ** 1.6 * strength


def flesh(reach, seed):
    """Lumps of raw flesh that grow over the edge of the sight, lit from the middle of the screen."""
    height = reach - INSIDE + noise(44, seed) * .13 + noise(17, seed + 1) * .07 + noise(7, seed + 2) * .03
    gy, gx = np.gradient(np.clip(height, 0, .2) * 60 + noise(5, seed + 3) * .5)
    toward = -(gx * np.sign(W / 2 - XX) * .7 + gy * np.sign(H / 2 - YY))
    shade = np.clip(.4 + toward * .22 + noise(9, seed + 4) * .12 - np.clip(.06 - height, 0, .06) * 3, 0, .99)
    return ramp(FLESH[:6], shade), (height > 0).astype(float) * .96


def eye(layer, x, y, r, seed):
    """Looks at the middle of the screen."""
    colour, alpha = layer
    rng = np.random.default_rng(seed)
    dx, dy = XX - x, YY - y
    d = np.hypot(dx, dy)
    tilt = np.arctan2(H / 2 - y, W / 2 - x) + rng.normal(0, .3)
    lid = np.hypot(dx * np.cos(tilt + np.pi / 2) + dy * np.sin(tilt + np.pi / 2), (dx * np.cos(tilt) + dy * np.sin(tilt)) * 1.35)
    px, py = x + np.cos(tilt) * r * .3, y + np.sin(tilt) * r * .22
    p = np.hypot(XX - px, YY - py)
    light = np.clip(.75 - (dx + dy) / r * .25, 0, .99)
    for mask, colours, shade in ((lid < r * 1.5, FLESH[:5], light * .7), (lid < r * 1.12, FLESH[:2], light), (lid < r, ['8f7f6a', 'c9b795', 'e9dcc0'], light),
                                 (p < r * .56, TEAL, np.clip(1.05 - p / r * 1.3, 0, .99)), (p < r * .28, ['0b0310'], light),
                                 (np.hypot(XX - px + r * .2, YY - py + r * .22) < r * .13, ['f2fffb'], light)):
        colour = np.where(mask[..., None], ramp(colours, shade), colour)
        alpha = np.where(mask, 1, alpha)
    return colour, alpha


def screen():
    thin = network(11, 34, 1.1, 74)
    thick = network(12, 40, 2.1, 104)
    violet = network(13, 26, 1.0, 96)
    first = over(shadow(.42, .5, '22061c', 1), veins(thin, VEIN[1:], .8))
    second = over(shadow(.62, .62, '2c0718', 3), veins(thick, FLESH[1:5], .9))
    third = over(shadow(.8, .5, '1a0614', 5), flesh(.17, 20))
    third = over(third, veins(violet * (INSIDE < .5), VIOLET, .75))
    fourth = over(shadow(.9, .45, '0c0410', 7), flesh(.25, 30))
    fourth = over(fourth, veins(network(14, 30, 1.2, 80), TEAL, .6))
    for k, (x, y, r) in enumerate(((44, 40, 13), (437, 33, 15), (29, 196, 12), (452, 214, 14), (150, 15, 8), (331, 13, 9), (96, 253, 10), (373, 254, 9), (463, 122, 9), (15, 112, 8))):
        fourth = eye(fourth, x, y, r, k)
    for n, layer in enumerate((first, second, third, fourth), 1):
        save(picture(*layer), f'textures/misc/infection_veins_{n}.png')


# ---------------------------------------------------------------- blurred sight

def blur():
    def step(source, target, direction, radius, ghost):
        return {
            'vertex_shader': 'minecraft:core/screenquad',
            'fragment_shader': 'hollowstar:post/sick_sight',
            'inputs': [{'sampler_name': 'In', 'target': source, 'bilinear': True}],
            'output': target,
            'uniforms': {'SickConfig': [
                {'name': 'Direction', 'type': 'vec2', 'value': direction},
                {'name': 'Radius', 'type': 'float', 'value': radius},
                {'name': 'Ghost', 'type': 'float', 'value': ghost}]}}
    folder = ASSETS / 'post_effect'
    folder.mkdir(exist_ok=True)
    for n in range(1, STRONGEST + 1):
        passes = []
        for k, part in enumerate((.6, .4)):  # two box blurs look smoother than one
            radius = round(max(1.0, n * part * 1.3), 2)
            passes.append(step('minecraft:main', 'swap', [1.0, 0.0], radius, round(n * .5, 2) if k == 0 else 0.0))
            passes.append(step('swap', 'minecraft:main', [0.0, 1.0], radius, 0.0))
        (folder / f'sick_sight_{n}.json').write_text(json.dumps({'targets': {'swap': {}}, 'passes': passes}, indent=2) + '\n')


if __name__ == '__main__':
    cells()
    effects()
    screen()
    blur()
