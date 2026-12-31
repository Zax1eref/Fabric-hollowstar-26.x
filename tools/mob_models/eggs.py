"""Spawn egg icons (16x16), one per stage: the host's skin is eaten by flesh from below as the stage rises."""
import json
import os

import numpy as np
from PIL import Image

from rig import Noise  # first: it makes tools/item_models importable
from flesh import COWHIDE, FUR, LARVA, PIGSKIN, ROT, Mat
from items import BONE, FLESH, TEAL, VENOM, VIOLET, WHITE

# half-width of the egg on each pixel row, top to bottom
EGG = {2: 2, 3: 3, 4: 4, 5: 4, 6: 5, 7: 5, 8: 6, 9: 6, 10: 6, 11: 6, 12: 5, 13: 5, 14: 3}
SPIKES = [(4, 3, -1), (11, 3, 1), (2, 7, -1), (13, 7, 1), (6, 1, 0), (9, 1, 0)]

LOOKS = {
    'larva': (LARVA, TEAL, 1), 'infected_cow': (COWHIDE, TEAL, 4), 'infected_pig': (PIGSKIN, VENOM, 4),
    'infected_zombie': (ROT, VIOLET, 4), 'infected_spider': (FUR, TEAL, 4),
    'risen_player': (Mat('#6e4a34 #9c6e50 #c4946e #e0b898'), VIOLET, 4)}


# Those that are more than one: the three skins it is made of, and what shines in it.
APEXES = {
    'apex_people': (('#5b4648 #8d7370 #b99c90 #dcc4b4', '#3b4538 #64705a #8f9a7c #b9bf9e', '#4a3a48 #77637a #a48fa2 #cdbcc8'), '#8f1626 #d23344 #ff8080'),
    'apex_beasts': (('#2f1d14 #54361f #7d5530 #a87a4a', '#8d8078 #b3a79c #d6cdc2 #f3eee6', '#7a4a48 #a86c66 #cf948a #eebdb0'), '#a8620c #e8a21c #ffe27a'),
    'apex_wings': (('#15121c #282233 #40384f #5e5570', '#3a2a30 #5f4650 #8a6a72 #b59498', '#1c2430 #303c4e #4a5a70 #70829a'), '#8f8ab8 #cfcaf0 #ffffff'),
    'apex_water': (('#122a2e #23484a #3d6c68 #66988c', '#4a2c58 #76508a #a47cb4 #d8b6e0', '#5a6660 #869488 #b0bcac #dce2d0'), '#0f8f7c #3fd8b8 #c8fff0'),
    'apex_nether': (('#120c0c #241817 #3a2724 #573c36', '#3c1512 #64231c #8e362a #b85a40', '#5e5650 #8d8276 #bdb09e #e8dcc8'), '#c23a06 #ff8a1c #ffe08a'),
    'apex_things': (('#3a2718 #5d4027 #85603c #ae8656', '#33333a #54545e #7a7a86 #a4a4b0', '#4b3a2c #6f5a40 #7f8a4a #a8b46a'), '#c88a14 #ffc84a #fff2b0'),
}


def apex_icon(name, stage):
    """5: three skins with seams between them. 6: a heart behind ribs. 7: it has burst, and something looks out."""
    skins, glow = APEXES[name]
    skins, glow = [Mat(c) for c in skins], Mat(glow)
    noise = Noise(sum(map(ord, name)))
    a = np.zeros((16, 16, 4), np.uint8)
    egg = {y: min(7, w + (stage >= 6)) for y, w in EGG.items()} | ({1: 3, 15: 4} if stage >= 6 else {}) | ({0: 1} if stage == 7 else {})

    def put(x, y, m, v):
        if 0 <= x < 16 and 0 <= y < 16:
            a[y, x] = (*m.ramp[int(np.clip(v * len(m.ramp), 0, len(m.ramp) - 1))], 255)

    inside = lambda x, y: y in egg and 8 - egg[y] <= x < 8 + egg[y]
    for y in range(16):
        for x in range(16):
            if not inside(x, y):
                continue
            rim = not all(inside(x + i, y + j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            light = .7 - .035 * (y - 4) - .03 * (x - 6) - (.4 if rim else 0) + .12 * float(noise(np.array([x, y, 0.]), 1.5, 1))
            turn = (np.arctan2(y - 8.5, x - 7.5) / (2 * np.pi) + .08 * np.hypot(x - 7.5, y - 8.5) + stage * .11) * 3
            put(x, y, skins[int(np.floor(turn)) % 3], light)
            if not rim and (turn % 1 < .17 or turn % 1 > .93):
                put(x, y, FLESH, .3 if turn % 1 < .17 else .7)
    if stage == 6:
        for y in range(6, 13):
            for x in range(5, 11):
                if np.hypot(x - 7.5, (y - 9) * .9) < 2.9:
                    put(x, y, FLESH, .15 + .5 * (np.hypot(x - 7, y - 8) < 1.8))
        for y in (7, 9, 11):
            for x in (4, 5, 10, 11):
                put(x, y, BONE, .9 if x in (5, 10) else .6)
        for x, y in ((7, 8), (8, 9), (7, 10)):
            put(x, y, glow, .55)
        put(8, 8, glow, 1)
    elif stage == 7:
        for y, (l, r) in enumerate(((7, 8), (6, 9), (6, 9), (5, 9), (5, 10), (5, 10), (6, 10), (6, 9), (7, 9), (7, 8)), 3):
            for x in range(l, r + 1):
                put(x, y, FLESH, .02)
            put(l - 1, y, BONE if y % 2 else FLESH, .95 if y % 2 else .5)
            put(r + 1, y, FLESH if y % 2 else BONE, .5 if y % 2 else .85)
        for x, y in ((7, 6), (8, 6), (7, 7), (8, 7), (6, 10), (9, 9), (8, 11)):
            put(x, y, glow, .6)
        put(7, 6, WHITE, .95)
        put(8, 7, FLESH, 0)
    else:
        for x, y in ((5, 6), (10, 7), (7, 11)):
            put(x, y, glow, .95)
            put(x, y + 1, glow, .3)
            put(x + 1, y, FLESH, 0)
    return a

# The small Hollow: skin, light, and what lies on the shell. Darkness '.', flesh 'f', bone 'b', light 'g', white 'w', skin ' '.
BROODS = {
    'hugger': ('#8a6a5c #b8947e #dcbda4 #f2dcc6', '#a8620c #e8a21c #ffe27a', (
        '          ', '  ..  ..  ', ' .gg..gg. ', ' .g.  .g. ', '  ..  ..  ', '          ', '  ffffff  ', '  f....f  ', '   ffff   ')),
    'burrower': ('#5a4246 #86686a #b0928c #d6beb0', '#8f1626 #d23344 #ff8080', (
        '    bb    ', ' bb bb bb ', 'b  bbbb  b', '    bb    ', ' bbbbbbbb ', 'b   bb   b', '    bb    ', '  bbbbbb  ', ' b  bb  b ')),
    'flyer': ('#3a1420 #64283a #95485a #bd7078', '#8f8ab8 #cfcaf0 #ffffff', (
        'b        b', ' b  bb  b ', 'b b bb b b', ' b bbbb b ', 'b bf..fb b', '  f.gg.f  ', '   f..f   ', '    bb    ', '     b    ')),
    'spitter': ('#6d3038 #9c4c4c #c47a68 #e6ae90', '#7d7a14 #dccf3a #f7ee86', (
        '   f..f   ', '  f....f  ', '   gggg   ', '  gg..gg  ', ' gg.gg.gg ', ' g.gggg.g ', ' gg.gg.gg ', '   g  g   ', '   g      ')),
    'bloater': ('#7a5c5c #a88480 #cdaaa0 #e6cbbb', '#7d7a14 #dccf3a #f7ee86', (
        '    ..    ', '   f..f   ', '  b.  .b  ', '   b  b   ', '    bb    ', '   b  b   ', '  .b  b.  ', '  . bb .  ', '   b  b   ')),
    'stalker': ('#1c1a22 #302c38 #484252 #645c6c', '#8a7a58 #ddcd9c #fdf8e2', (
        '  w    w  ', '  .    .  ', '  gg  gg  ', '   g  g   ', '    gg    ', ' gg gg gg ', '   gggg   ', '    gg    ', '   g  g   ')),
    'screamer': ('#64283a #95485a #bd7078 #dba09a', '#8f1626 #d23344 #ff8080', (
        '   bbbb   ', '  b....b  ', ' b..ff..b ', ' b.f..f.b ', ' b.f..f.b ', ' b..ff..b ', '  b....b  ', '   bbbb   ', '          ')),
    'healer': ('#a08c84 #c4b0a2 #e0d0c0 #f6ecde', '#8f1626 #d23344 #ff8080', (
        '    bb    ', ' bbbbbbbb ', ' .  bb  . ', 'fff bb fff', 'fgf bb fgf', 'fgf bb fgf', 'fff bb fff', ' .  bb  . ', ' .  bb    ')),
    'bulwark': ('#6a6258 #948a7a #bcb09c #e2d8c4', '#8f1626 #d23344 #ff8080', (
        'bbb.bbb.bb', 'bb..bb..b.', '.bbb.bbb.b', '.bb..bb..b', 'bbb.bbb.bb', 'bb..bb..b.', '.bbb.bbb.b', '.bb..bb..b', '  f    f  ')),
    'queen': ('#7a4a58 #a87684 #d0a4a8 #f0d2cc', '#a8620c #e8a21c #ffe27a', (
        ' b  bb  b ', ' bb bb bb ', '  bbbbbb  ', '          ', '  ff  ff  ', ' fggffggf ', ' fg.ffg.f ', '  ffggff  ', '   fg.f   ')),
    'hive_mind': ('#0c0a10 #1a161e #2c2530 #463a48', '#8f1626 #e8a21c #ffe27a', (
        ' f  bb  b ', '  f    f  ', '   gggg   ', 'b ggwwgg f', '  gw..wg  ', 'f ggwwgg b', '   gggg   ', '  b    f  ', ' b  ff  b ')),
    'hive_heart': ('#3c0b16 #64182a #95303c #c25a5c', '#8f1626 #d23344 #ff8080', (
        '  bb  bb  ', '  ff  ff  ', ' fggffggf ', ' fgwggggf ', ' fggggggf ', '  fggggf  ', '   fggf   ', '    ff    ', ' f  ..  f ')),
    'chrysalis': ('#5a3a2c #8a5e44 #bc8c64 #e0bc8c', '#a8620c #e8a21c #ffe27a', (
        '    ..    ', '   .ff.   ', '  .fggf.  ', '  .fgff.  ', '  .ffgf.  ', '  .fgff.  ', '  .ffgf.  ', '   .ff.   ', '    ..    ')),
    'tendril': ('#4b3a3e #7a5c5c #a88480 #cdaaa0', '#a8620c #e8a21c #ffe27a', (
        ' b  b  b  ', ' f  f  f b', ' f  f  f f', ' ff f ff f', '  ffffff f', '  f.gg.ff ', '  fg..gf  ', '   f.gf   ', '    ff    ')),
    'sunface': ('#5d4c4b #86726c #a8948a #dccdbd', '#8f1626 #d23344 #ff8080', (
        'b  b  b  b', ' b bbbb b ', '  b    b  ', 'bb ..   bb', ' b ..  .b ', 'bb  ... bb', '  b ... b ', ' b bbbb b ', 'b   ff   b')),
    'ribtrap': ('#3a1420 #64283a #95485a #bd7078', '#8f1626 #d23344 #ff8080', (
        'b        b', 'b b    b b', 'b b b  b b', ' bb b bb b', ' b bffb bb', '  bfggfb b', ' bbfggfbb ', '   ffff   ', '    ff    ')),
    'lungbloom': ('#64283a #95485a #bd7078 #dba09a', '#6e2c34 #b46f68 #e0a094', (
        ' g  gg  g ', '  g gg g  ', ' gg....gg ', '   g..g   ', '    bb    ', ' ff bb ff ', 'fff bb fff', 'fff bb fff', ' f      f ')),
}


def brood_icon(name, stage):
    skin, glow, motif = BROODS[name]
    skin, glow = Mat(skin), Mat(glow)
    noise = Noise(sum(map(ord, name)))
    a = np.zeros((16, 16, 4), np.uint8)
    inside = lambda x, y: y in EGG and 8 - EGG[y] <= x < 8 + EGG[y]
    for y in range(16):
        for x in range(16):
            if not inside(x, y):
                continue
            rim = not all(inside(x + i, y + j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            light = .72 - .045 * (y - 4) - .03 * (x - 6) - (.36 if rim else 0) + .12 * float(noise(np.array([x, y, 0.]), 1.5, 1))
            m, v = skin, light
            if 0 <= y - 5 < 9 and 0 <= x - 3 < 10 and not (rim and y > 12):
                c = motif[y - 5][x - 3]
                m, v = {' ': (skin, light), '.': (FLESH, .02), 'f': (FLESH, .3 + .4 * light), 'b': (BONE, .45 + .5 * light), 'g': (glow, .3 + .6 * light), 'w': (WHITE, .95)}[c]
            a[y, x] = (*m.ramp[int(np.clip(v * len(m.ramp), 0, len(m.ramp) - 1))], 255)
    return a



def icon(name, stage):
    skin, glow, stages = LOOKS[name]
    noise = Noise(sum(map(ord, name)))
    a = np.zeros((16, 16, 4), np.uint8)

    def put(x, y, mat, v):
        a[y, x] = (*mat.ramp[int(np.clip(v * len(mat.ramp), 0, len(mat.ramp) - 1))], 255)

    inside = lambda x, y: y in EGG and 8 - EGG[y] <= x < 8 + EGG[y]
    level = {1: 12.2, 2: 9.6, 3: 7, 4: 4.2}[stage] if stages > 1 else 99
    for y in range(16):
        for x in range(16):
            if not inside(x, y):
                continue
            rim = not all(inside(x + i, y + j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            light = .62 - .05 * (y - 4) - .035 * (x - 6) - (.34 if rim else 0)
            p = np.array([x, y, 0.])
            edge = y - level + 2.2 * float(noise(p, 3.0))
            if edge > 0:
                put(x, y, FLESH, light + .1 * float(noise(p, 1.6, 2)))
                crack = noise(p, 3.4, 5) * noise(p + (1, 0, 0), 3.4, 5) < 0  # one texel wide
                if not rim and crack and noise(p, 5, 8) > .5 - .2 * stage:
                    put(x, y, glow, .55)
            elif edge > -1 and stages > 1:
                put(x, y, FLESH, .12)
            else:
                spot = name == 'infected_cow' and float(noise(p, 2.6, 7)) > .28
                put(x, y, WHITE if spot else skin, light + .12 * float(noise(p, 1.5, 1)))
                if name == 'larva' and (y % 3) == 0:
                    put(x, y, skin, light - .3)
    if stages > 1:
        for x, y, d in SPIKES[:2 * (stage - 1)]:
            put(x, y, BONE, .75)
            if d:
                put(x + d, y - 1, BONE, 1)
            else:
                put(x, y - 1, BONE, 1)
    eyes = {'infected_spider': [(5, 7), (10, 7), (6, 9), (9, 9)], 'larva': [(5, 8), (7, 9), (9, 9), (10, 8)]}.get(name, [(5, 8), (10, 8)])
    for x, y in eyes:
        put(x, y, glow, .8)
        put(x, y + 1, FLESH, 0)
    return a, stages


# The game has no egg for these.
BORROWED = {'giant': 'zombie', 'illusioner': 'evoker'}


def growth(name, stage, folder):
    """What has grown over the egg of a mob that keeps its own body. The egg below it is the game's own picture and is not shipped."""
    egg = np.array(Image.open(os.path.join(folder, 'assets/minecraft/textures/item', BORROWED.get(name, name) + '_spawn_egg.png')).convert('RGBA'))[..., 3] > 0
    noise = Noise(sum(map(ord, name)))
    glow = (TEAL, VENOM, VIOLET)[sum(map(ord, name)) % 3]
    a = np.zeros((16, 16, 4), np.uint8)

    def put(x, y, mat, v):
        a[y, x] = (*mat.ramp[int(np.clip(v * len(mat.ramp), 0, len(mat.ramp) - 1))], 255)

    inside = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and egg[y, x]
    rows = np.flatnonzero(egg.any(1))
    top, tall = rows[0], rows[-1] - rows[0] + 1
    level = top + tall * (.80, .60, .40, .18)[stage - 1]
    for y in range(16):
        for x in range(16):
            if not inside(x, y):
                continue
            rim = not all(inside(x + i, y + j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            p = np.array([x, y, 0.])
            edge = y - level + 2.2 * float(noise(p, 3.0))
            if edge > 0:
                put(x, y, FLESH, .62 - .05 * (y - 4) - .035 * (x - 6) - (.34 if rim else 0) + .1 * float(noise(p, 1.6, 2)))
                crack = noise(p, 3.4, 5) * noise(p + (1, 0, 0), 3.4, 5) < 0
                if not rim and crack and noise(p, 5, 8) > .5 - .2 * stage:
                    put(x, y, glow, .55)
            elif edge > -1:
                put(x, y, FLESH, .12)
    for i in range(2 * (stage - 1)):  # bones out of its sides, one after the other from below
        y = int(top + tall * (.62 - .16 * (i // 2)))
        side = np.flatnonzero(egg[y])
        x, d = (side[0] - 1, -1) if i % 2 else (side[-1] + 1, 1)
        for x, y, v in ((x, y, .75), (x + d, y - 1, 1)):
            if 0 <= x < 16 and y >= 0 and not egg[y, x]:
                put(x, y, BONE, v)
    y = int(top + tall * .45)
    for x in (5, 10):
        if inside(x, y) and inside(x, y + 1):
            put(x, y, glow, .8)
            put(x, y + 1, FLESH, 0)
    return a


def build(assets):
    def write(path, data):
        with open(os.path.join(assets, path), 'w') as f:
            json.dump(data, f, indent=2)

    def egg(name, stages, draw, below=None):
        names = []
        for s in stages:
            n = f'{name}_spawn_egg' + (f'_{s}' if len(stages) > 1 else '')
            names.append({'type': 'minecraft:model', 'model': 'hollowstar:item/' + n})
            Image.fromarray(draw(name, s)).save(os.path.join(assets, 'textures', 'item', n + '.png'), optimize=True)
            layers = [below, 'hollowstar:item/' + n] if below else ['hollowstar:item/' + n]
            write(f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {f'layer{i}': layer for i, layer in enumerate(layers)}})
        model = names[0] if len(names) == 1 else {
            'type': 'minecraft:range_dispatch', 'property': 'minecraft:custom_model_data', 'fallback': names[0],
            'entries': [{'threshold': i, 'model': m} for i, m in zip(stages, names)]}
        write(f'items/{name}_spawn_egg.json', {'model': model})

    for name in LOOKS:
        egg(name, range(1, LOOKS[name][2] + 1), lambda n, s: icon(n, s)[0])
    for name in APEXES:
        egg(name, (5, 6, 7), apex_icon)
    for name in BROODS:
        egg(name, (1,), brood_icon)
    folder = os.environ.get('HOLLOWSTAR_TEXTURES')
    if not folder:
        print('HOLLOWSTAR_TEXTURES is not set, so the eggs of the taken mobs stay as they are')
        return
    for name in sorted(os.listdir(os.path.join(assets, 'mob_models', 'taken'))):
        if name != 'player':
            egg('infected_' + name, (1, 2, 3, 4), lambda n, s, name=name: growth(name, s, folder), f'minecraft:item/{BORROWED.get(name, name)}_spawn_egg')
