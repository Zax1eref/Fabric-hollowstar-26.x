"""Writes the parasite journal: its texts, what stands on which page, and the pictures of the book itself.
python tools/journal/build.py"""
import json
import re
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
ASSETS = HERE.parents[1] / 'src/main/resources/assets/hollowstar'
GROUPS = {
    'own': ('Never anything else', 'hollowstar:parasite_egg'),
    'pure': ('The small Hollow', 'hollowstar:hugger_spawn_egg'),
    'farm': ('Farm animals and mounts', 'minecraft:wheat'),
    'wild': ('Wild animals', 'minecraft:oak_sapling'),
    'wings': ('Wings and insects', 'minecraft:feather'),
    'water': ('Out of the water', 'minecraft:cod'),
    'people': ('People and the dead', 'minecraft:rotten_flesh'),
    'nether': ('The Nether', 'minecraft:netherrack'),
    'merged': ('The Hollow', 'hollowstar:apex_core'),
    'merged_too': ('More of the Hollow', 'hollowstar:chitin_plate'),
    'others': ('The others', 'minecraft:ender_eye'),
}
CHAPTERS = {
    'world': ('The world', 'minecraft:clock'),
    'parasites': ('Parasites', 'hollowstar:larva_sample'),
    'hives': ('Meteors and hives', 'hollowstar:hive_core'),
    'body': ('Your body', 'hollowstar:sampling_syringe'),
    'tools': ('Tools', 'hollowstar:dissection_knife'),
}
WORDS = {
    'seen': 'Seen %s of %s',
    'taken': 'Hollow %s',
    'stage': 'Stage %s',
    'unseen': 'Never seen',
    'unseen.text': 'There are bite marks and blood on this page, but nobody has come back to write it.',
    'unknown': 'Only its face is known. Scan it, take a sample or kill %s of them to learn how to survive it.',
    'does': 'What it does',
    'counter': 'How to survive it',
    'early': 'At stage 1 it has no special move. Kill it before it grows.',
    'killed': 'Killed: %s',
    'health': 'Health %s',
    'damage': 'Damage %s',
    'phase': 'Phase %s',
    'quiet': 'The sky is still empty. Not for long.',
    'over': 'The star is dead. Nothing looks down any more, and nothing here can live without it.',
    'later': 'Still to come',
    'infection': 'The infection in you: %s%%',
    'clean': 'Your body is still clean',
    'page': '%s / %s',
    'whisper.1': 'it reads over your shoulder',
    'whisper.2': 'this is not your handwriting',
    'whisper.3': 'do not turn the page',
    'whisper.4': 'soon you will be in this book',
    'whisper.5': 'hungry',
    'whisper.6': 'open the door for us',
}
PURE = ('hugger', 'burrower', 'spitter', 'screamer', 'bloater', 'stalker', 'bulwark', 'healer', 'flyer', 'queen', 'tendril', 'sunface', 'ribtrap', 'lungbloom')
LAST = {'larva': 1, 'chrysalis': 0, 'hive_mind': 0} | dict.fromkeys(PURE, 0)  # those that do not grow up to stage 4
MESSAGES = {
    'new': 'New in the journal: %s',
    'stage': 'Written down: %s, stage %s',
    'known': 'You know how to survive this one now: %s',
}
ABOUT = 'Keeps notes on every one you see, scan, sample or kill, and how to survive it'


def rows(name):
    for line in (HERE / name).read_text(encoding='utf-8').splitlines():
        if line.strip() and not line.startswith('#'):
            yield [cell.strip() for cell in line.split('|')]


def texts():
    said, book = {}, {'groups': [], 'chapters': {}}

    def say(key, text):
        said['journal.hollowstar.' + key] = text

    for name, (text, icon) in CHAPTERS.items():
        say(f'chapter.{name}', text)
    book['ribbons'] = {name: icon for name, (_, icon) in CHAPTERS.items()}
    for name, (text, icon) in GROUPS.items():
        say(f'group.{name}', text)
        book['groups'].append({'name': name, 'icon': icon, 'mobs': []})
    for mob, group, does, counter in rows('moves.txt'):
        mobs = next(g for g in book['groups'] if g['name'] == group)['mobs']
        entry = {'name': mob}
        if '.' in mob:  # one of the Hollow: which of the three of its kin it is
            entry |= {'first': 0, 'last': 0}
        elif mob in LAST:
            entry |= {'first': min(1, LAST[mob]), 'last': LAST[mob]}
        for part, text in (('does', does), ('counter', counter)):
            per_stage = r'\d+(?:/\d+){2}'
            numbers = re.findall(per_stage, text)
            say(f'mob.{mob}.{part}', re.sub(per_stage, '%s', text.replace('%', '%%')))
            if numbers:
                entry[part] = [n.split('/') for n in numbers]
        mobs.append(entry)
    for chapter, key, icon, title, text in rows('pages.txt'):
        say(f'{chapter}.{key}', text.replace('%', '%%'))
        if chapter == 'world':
            continue
        entry = {'key': key, 'icon': icon}
        if title:  # the others are called what the item is called
            say(f'{chapter}.{key}.title', title)
            entry['titled'] = True
        book['chapters'].setdefault(chapter, []).append(entry)
    for key, text in WORDS.items():
        say(key, text)
    for key, text in MESSAGES.items():
        said[f'message.hollowstar.journal.{key}'] = text
    said['item.hollowstar.parasite_journal.about'] = ABOUT
    (ASSETS / 'journal.json').write_text(json.dumps(book, indent=1) + '\n', encoding='utf-8')
    file = ASSETS / 'lang/en_us.json'
    old = {k: v for k, v in json.loads(file.read_text(encoding='utf-8')).items() if not k.startswith(('journal.hollowstar.', 'message.hollowstar.journal.'))}
    file.write_text(json.dumps(old | said, indent=2, ensure_ascii=False) + '\n', encoding='utf-8', newline='\n')
    print(sum(len(g['mobs']) for g in book['groups']), 'parasites,', sum(map(len, book['chapters'].values())), 'notes')


# ------------------------------------------------------------------ the book

W, H = 312, 204  # the open book
rng = np.random.default_rng(77)


def cloud(w, h, size, octaves=3):
    """Soft noise from 0 to 1."""
    total, weight = np.zeros((h, w)), 0
    for o in range(octaves):
        s = max(2, size / 2 ** o)
        gw, gh = int(w / s) + 3, int(h / s) + 3
        grid = rng.random((gh, gw))
        y, x = np.mgrid[0:h, 0:w] / s
        i, j = y.astype(int), x.astype(int)
        fy, fx = y - i, x - j
        fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
        value = (grid[i, j] * (1 - fx) + grid[i, j + 1] * fx) * (1 - fy) + (grid[i + 1, j] * (1 - fx) + grid[i + 1, j + 1] * fx) * fy
        total += value / 2 ** o
        weight += 1 / 2 ** o
    return total / weight


def ramp(colors, value):
    stops = np.array(colors, float)
    v = np.clip(value, 0, 1) * (len(stops) - 1)
    return stops[np.round(v).astype(int)]  # hard steps, the way the game is drawn


PAPER = [(118, 96, 66), (146, 122, 86), (170, 146, 106), (189, 166, 124), (203, 181, 139), (213, 192, 152)]
COVER = [(22, 11, 14), (36, 17, 21), (52, 24, 28), (71, 33, 36), (88, 42, 42)]


def book():
    img = np.zeros((256, 512, 4), np.uint8)
    y, x = np.mgrid[0:H, 0:W].astype(float)
    # the cover is hide, worn at the edges
    hide = .42 + .5 * (cloud(W, H, 9) - .5) + .22 * (rng.random((H, W)) - .5)
    edge = np.minimum.reduce([x, y, W - 1 - x, H - 1 - y])
    hide += .3 * (edge < 1) - .25 * ((edge >= 1) & (edge < 2))
    img[:H, :W, :3] = ramp(COVER, hide)
    img[:H, :W, 3] = 255
    for cx, cy in ((0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1)):  # round corners
        far = np.abs(x - cx) + np.abs(y - cy)
        img[:H, :W, 3][far < 3] = 0
    # two stacks of pages, with torn edges
    middle = W / 2
    for side in (0, 1):
        x0, x1 = (7, middle - 1) if side == 0 else (middle + 1, W - 7)
        ragged = np.round(1.6 * cloud(W, H, 7, 2)[:, :1] + (rng.random((H, 1)) < .06) * 2)
        inside = (y >= 6) & (y < H - 7) & (x >= x0 + (ragged if side == 0 else 0)) & (x < x1 - (ragged if side else 0))
        fold = np.abs(x - middle)
        light = .82 + .3 * (cloud(W, H, 34) - .5) + .1 * (rng.random((H, W)) - .5)
        light -= .5 * np.exp(-fold / 7) + .28 * np.exp(-np.minimum(np.minimum(y - 6, H - 8 - y), np.where(side == 0, x - 7, W - 8 - x)) / 5)
        colors = ramp(PAPER, light)
        damp = cloud(W, H, 46, 4)  # brown rims where it got wet
        rim = np.exp(-((damp - .6) / .012) ** 2) * .5 + (damp > .6) * .12
        colors = colors * (1 - rim[..., None] * .45) + np.array([92, 58, 40]) * rim[..., None] * .45
        img[:H, :W, :3][inside] = colors[inside]
        for k in (1, 2):  # the pages below it
            row = (y == H - 7 + k) & (x >= x0 + k) & (x < x1 - k)
            img[:H, :W, :3][row] = PAPER[1] if k == 1 else PAPER[0]
    # a few drops of old blood
    for cx, cy, r in ((148, 186, 5), (141, 192, 2), (296, 20, 4), (289, 27, 1.6), (171, 14, 2)):
        blot = np.hypot(x - cx, y - cy) + 2.4 * (cloud(W, H, 5) - .5)
        spot = blot < r
        img[:H, :W, :3][spot] = np.where((blot < r - 1.3)[..., None], np.array([92, 26, 24]), np.array([124, 58, 44]))[spot]
    Image.fromarray(img).save(ASSETS / 'textures/gui/journal.png')


def veins():
    """The infection creeps over the pages while the world falls: three pictures, each with more of it."""
    y, x = np.mgrid[0:H, 0:W].astype(float)
    paper = (x > 9) & (x < W - 10) & (y > 7) & (y < H - 9)
    roots = []
    for k in range(34):  # they come from the edges and from the fold, never through the middle of a page
        side = k % 5
        start = [(9, rng.uniform(20, H - 20), 0), (W - 10, rng.uniform(20, H - 20), np.pi), (rng.uniform(20, W - 20), H - 9, -np.pi / 2), (rng.uniform(20, W - 20), 7, np.pi / 2),
                 (W / 2 + rng.choice([-2, 2]), rng.uniform(20, H - 20), rng.choice([0, np.pi]))][side]
        roots.append(start)
    for level, (n, length) in enumerate(((9, 17), (20, 27), (34, 40)), 1):
        img = np.zeros((256, 512, 4), np.uint8)
        wander = np.random.default_rng(5)

        def grow(px, py, angle, steps, thick):
            for s in range(steps):
                r = thick * (1 - s / steps) + .35
                near = np.hypot(x - px, y - py)
                skin = (near < r + .8) & paper & (img[:H, :W, 3] < 150)
                img[:H, :W][skin] = (96, 40, 52, 120)
                img[:H, :W][(near < r) & paper] = (74, 18, 40, 235) if (s // 3) % 3 else (108, 28, 50, 235)
                angle += wander.normal(0, .28)
                px, py = px + np.cos(angle), py + np.sin(angle)
                if wander.random() < .09 and steps - s > 7:
                    grow(px, py, angle + wander.choice([-.9, .9]), int((steps - s) * .7), thick * .7)

        for px, py, angle in roots[:n]:
            grow(px, py, angle, int(length * wander.uniform(.6, 1.15)), .55 + .3 * level)
        inside = np.zeros((H, W))  # what is written there has to stay readable
        for left in (18, 167):
            deep = np.minimum.reduce([x - left + 3, left + 130 - x, y - 11, 196 - y])
            inside = np.maximum(inside, np.clip(deep / 5, 0, 1))
        img[:H, :W, 3] = (img[:H, :W, 3] * (1 - .8 * inside)).astype(np.uint8)
        Image.fromarray(img).save(ASSETS / f'textures/gui/journal_veins_{level}.png')


def ribbon():
    """A strip of skin that marks a chapter: closed, and pulled out."""
    img = np.zeros((64, 64, 4), np.uint8)
    for k, length in enumerate((24, 30)):
        h = 20
        grain = .5 + .8 * (cloud(length, h, 6) - .5) + .2 * (rng.random((h, length)) - .5)
        skin = ramp([(60, 26, 32), (84, 36, 40), (110, 50, 50), (136, 68, 62), (158, 90, 78)] if k else [(40, 20, 26), (56, 27, 32), (76, 36, 38), (94, 46, 46), (110, 58, 54)], grain)
        part = img[k * 24:k * 24 + h, :length]
        part[..., :3], part[..., 3] = skin, 255
        part[0, :, :3] = part[0, :, :3] * .6 + 60
        part[-1, :, :3] = part[-1, :, :3] * .45
        for row in range(h):  # frayed where it hangs out
            cut = int(rng.integers(0, 3)) + (abs(row - h / 2) < 3) * 2
            part[row, :cut, 3] = 0
    Image.fromarray(img).save(ASSETS / 'textures/gui/journal_ribbon.png')


if __name__ == '__main__':
    texts()
    (ASSETS / 'textures/gui').mkdir(exist_ok=True)
    book()
    veins()
    ribbon()
