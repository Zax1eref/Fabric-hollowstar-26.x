"""Paints the infected look of every block of the game.

    python tools/block_models/taint_build.py <folder with the game's textures/block> <assets/hollowstar> [name,name]
    python tools/block_models/taint_build.py <folder with the game's textures/item> <assets/hollowstar>    those that are flat in the hand
"""
import json
import os
import re
import sys
import zlib
from concurrent.futures import ProcessPoolExecutor

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'item_models'))
import taint_book as book  # noqa: E402
from taint import Canvas, lay  # noqa: E402


def first(path):
    """The first picture of a texture; the others of an animation get the same paint."""
    im = Image.open(path).convert('RGBA')
    w, h = im.size
    if os.path.exists(path + '.mcmeta') and h > w and h % w == 0:
        im = im.crop((0, 0, w, w))
    return np.asarray(im)


def moves(meta):
    return os.path.exists(meta) and 'animation' in open(meta).read()


def one(job):
    name, src, out = job
    base = first(f'{src}/{name}.png')
    painter = book.painter(book.flat(name) if src.rstrip('/').endswith('item') else name)
    if painter is None:
        return name, None, None
    if name in book.HOSTS:
        book.GROUND[name] = first(f'{src}/{book.HOSTS[name]}.png').astype(float)
    seed = zlib.crc32(book.sibling(name).encode()) % 100000
    tint = book.TINT.get(name)
    count = book.looks(name, (base[..., 3] > 25).mean() > .995, moves(f'{src}/{name}.png.mcmeta'))
    sheet = []
    for t in (1, 2, 3):
        row = []
        for v in range(count):
            c = Canvas(name, base, t, seed, tint, v)
            painter(c)
            row.append(c.pixels())
        sheet.append(np.hstack(row))
    sheet = np.vstack(sheet)
    if out:
        Image.fromarray(sheet).save(f'{out}/{name}.png', optimize=True)
    return name, painter.__name__, sheet


def write_index(assets, name, index):
    os.makedirs(f'{assets}/infected', exist_ok=True)
    with open(f'{assets}/infected/{name}.json', 'w', newline='\n') as f:
        f.write('{\n' + ',\n'.join(f'"{n}": {json.dumps(v)}' for n, v in index.items()) + '\n}\n')


def names(src):
    return sorted(f[:-4] for f in os.listdir(src) if f.endswith('.png'))


def build(src, assets=None, only=None, kind='block'):
    out = assets and f'{assets}/textures/infected/{kind}'
    if out:
        os.makedirs(out, exist_ok=True)
    jobs = [(n, src, out) for n in names(src) if not only or re.fullmatch(only, n)]
    with ProcessPoolExecutor(8) as pool:
        done = list(pool.map(one, jobs, chunksize=12))
    if out and (not only or kind == 'item'):  # what the game has to know about the sheets: how large a look is, how many there are, and the colour of the biome
        index = {}
        for name, _, sheet in done:
            if sheet is not None:
                h, w = sheet.shape[0] // 3, first(f'{src}/{name}.png').shape[1]
                index[f'{kind}/{name}'] = [w, h, sheet.shape[1] // w] + ([sum(v << s for v, s in zip(book.TINT[name], (16, 8, 0))), int(bool(re.fullmatch('.*(leaves|water).*', name)))] if name in book.TINT else [])
        write_index(assets, kind, index)
    return done


if __name__ == '__main__':
    if sys.argv[1].rstrip('/').endswith('item'):
        done = build(sys.argv[1], sys.argv[2], book.FLAT, 'item')
    else:
        done = build(sys.argv[1], sys.argv[2], sys.argv[3] if len(sys.argv) > 3 else None)
    print(sum(l is not None for _, _, l in done), 'textures,', sum(l.shape[1] // max(1, first(f'{sys.argv[1]}/{n}.png').shape[1]) * 3 for n, _, l in done if l is not None), 'looks; left alone:', ' '.join(n for n, _, l in done if l is None))
