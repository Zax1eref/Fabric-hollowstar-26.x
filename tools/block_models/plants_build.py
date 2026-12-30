"""Writes every infected plant for the game: assets/hollowstar/plants/<name>.bin with its shapes, a texture sheet for each, and plants.json with the rules.
usage: plants_build.py [names]    without names all of them are made anew
"""
import json
import os
import struct
import sys
import time
import zlib
from multiprocessing import Pool

import numpy as np
from scipy import ndimage

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import plants  # noqa: E402
from plants_book import BOOK, Bed  # noqa: E402

ASSETS = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'hollowstar')


def crc(*what):
    return zlib.crc32('|'.join(map(str, what)).encode())


def shape(name, rule, t, s, i):
    m = plants.Plant(name, crc(name, s, i) % 100000)
    rule['make'](Bed(m.g, name, t, s, i, np.random.default_rng(crc(name, s, i, 'd'))))
    return m


def steps(rule):
    n = max(rule['steps'] or [0]) + 1
    if rule['kind'] in ('column', 'hang'):
        n *= 2  # a piece in the middle, and the end
    return 2 if rule['kind'] == 'joint' else n


def square(img):
    """The game can only make a texture coarser as often as its sides can be halved."""
    h, w = img.shape[:2]
    H, W = -(-h // 16) * 16, -(-w // 16) * 16
    out = np.zeros((H, W, 4), np.uint8)
    out[:h, :w] = img
    used = np.zeros((H, W), bool)
    used[:h, :w] = True
    i, j = ndimage.distance_transform_edt(~used, return_distances=False, return_indices=True)
    return out[i, j]


def make(name):
    rule = BOOK[name]
    models = [shape(name, rule, t, s, i) for t in (2, 3) for s in range(steps(rule)) for i in range(rule['looks'])]
    img = square(plants.paint_all(models))
    plants.save(img, os.path.join(ASSETS, 'textures', 'block', 'plant', name + '.png'))
    data = [struct.pack('>HHHHH', img.shape[1], img.shape[0], int((img[..., 3] == 0).any()), steps(rule), rule['looks'])]
    for m in models:
        data.append(struct.pack('>H', len(m.quads)))
        for o, u, v, uv in m.quads:
            nums = [int(round(float(a) / 16 * 4096)) for a in (*o, *u, *v)]
            assert max(map(abs, nums)) < 32768, name
            data.append(struct.pack('>13h', *nums, *map(int, uv)))
    path = os.path.join(ASSETS, 'plants', name + '.bin')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(b''.join(data))
    return name, img.shape[1] * img.shape[0], [len(m.quads) for m in models[len(models) // 2:]], bool((img[..., 3] == 0).any())


def main(names):
    t0 = time.time()
    files = sorted({r['file'] for r in BOOK.values()})
    todo = [f for f in files if not names or f in names]
    with Pool(4) as pool:
        done = pool.map(make, todo, chunksize=1)
    rules = {}
    for name, r in sorted(BOOK.items()):
        one = {'file': r['file'], 'kind': r['kind']}
        if r['tall']:
            one['tall'] = True
        if r['by']:
            one['by'], one['steps'] = r['by'], r['steps']
        if r['kind'] == 'side':
            one['chance'] = list(r['chance'])
        if r['weights']:
            one['weights'] = list(r['weights'])
        rules[name] = one
    with open(os.path.join(ASSETS, 'plants', 'plants.json'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('{\n' + ',\n'.join(f'  "{k}": {json.dumps(v)}' for k, v in rules.items()) + '\n}\n')
    if not names:  # what is no longer in the book
        for folder, end in ((os.path.join(ASSETS, 'plants'), '.bin'), (os.path.join(ASSETS, 'textures', 'block', 'plant'), '.png')):
            for f in os.listdir(folder):
                if f.endswith(end) and f[:-4] not in files:
                    os.remove(os.path.join(folder, f))
    print(f'{len(todo)} shapes for {len(BOOK)} blocks in {time.time() - t0:.0f} s, {sum(d[1] for d in done) / 1e6:.2f} million texels')
    for name, _, q, _ in sorted(done, key=lambda d: -max(d[2]))[:12]:
        print(f'  {name}: up to {max(q)} faces')


if __name__ == '__main__':
    main(sys.argv[1:])
