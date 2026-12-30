"""How large every taken mob is: python tools/mob_models/bodies.py [names]
Measures the looks in taken/ and writes into each look how large it is drawn and how far it reaches, and into bodies.json
how large the hitbox gets, so that a chicken the size of a horse can be hit like one."""
import os
for _v in ('OPENBLAS_NUM_THREADS', 'OMP_NUM_THREADS'):
    os.environ.setdefault(_v, '1')
import json
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np

import skeletons
from rig import matrix
from taken import TAKEN

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources')
LOOKS = os.path.join(RES, 'assets', 'hollowstar', 'mob_models', 'taken')
TABLE = os.path.join(RES, 'hollowstar_bodies.json')
GROWTH = (1, 1.12, 1.25, 1.45)
OWN_SCALE = {'ghast', 'happy_ghast', 'giant', 'slime', 'magma_cube', 'sulfur_cube', 'ender_dragon', 'wither'}  # these keep the size they were sculpted for
DRAWN = {'ghast': 4.5, 'happy_ghast': 4, 'giant': 6, 'wither': 2, 'elder_guardian': 2.35}  # the game draws them larger than their model
GROUND = {'frog': 0, 'allay': 0, 'copper_golem': 0, 'phantom': 0, 'sulfur_cube': 9}  # where the feet are in the model, usually at 24
TICKS = np.array([(a, b, c) for a in (.1, .37, .63, .9) for b in (.1, .37, .63, .9) for c in (.1, .37, .63, .9)])


def measure(m):
    """(height of most of the body, how high that is above the ground, width and height of everything) in blocks at size 1."""
    P, W = [], []

    def walk(p, M):
        M = M @ matrix(*m.posed(p))
        A, k = M[:3, :3], abs(np.linalg.det(M[:3, :3]))
        for b in p.boxes:
            d = np.array(b.d, float)
            P.append((np.array(b.o) + TICKS * d) @ A.T + M[:3, 3])
            W.append(np.full(len(TICKS), np.prod(np.maximum(d, .3)) * k))
        if hasattr(p, 'cubes') and p.path not in m.hidden:
            for c in p.cubes:
                q = np.array([A @ x + M[:3, 3] for x in c.points])
                P.append(q.min(0) + TICKS * np.ptp(q, 0))
                W.append(np.full(len(TICKS), np.prod(np.ptp(q, 0))))
        for c in p.children:
            walk(c, M)
    walk(m.trunk, np.eye(4))
    P, W = np.concatenate(P) / 16, np.concatenate(W)
    up = GROUND.get(m.mob, 24) / 16 - P[:, 1]
    o = np.argsort(up)
    c = np.cumsum(W[o]) / W.sum()
    low, top = (up[o][np.searchsorted(c, x)] for x in (.03, .97))
    return top - low, top, max(np.ptp(P[:, 0]), np.ptp(P[:, 2])), np.abs(P[:, [0, 2]]).max(), up.max()


def body(mob):
    spec = skeletons.load()[mob]
    w, h = spec['width'], spec['height']
    base, hits, sizes = max(h, .75 * w), [], []
    for i, look in enumerate(TAKEN[mob], 1):
        m = look()
        tall, top, wide, reach, high = (v * DRAWN.get(mob, 1) for v in measure(m))
        size = m.size
        if mob not in OWN_SCALE:  # small mobs become large, but not as large as those that were large before
            most = ((1.2 + base, 9), (.9 + 1.2 * base, 9), (1.5 + 1.4 * base, 3.5 + 2 * base), (2.6 + 2.4 * base, 6 + 3 * base))[i - 1]
            size = max((1, 1, .9, .8)[i - 1], min(size, most[0] / tall, most[1] / wide))
        grown = GROWTH[i - 1]
        if mob not in OWN_SCALE:
            room = ((.9, 2.2), (1.2, 2.4), (1.5, 2.9), (2, 3.4))[i - 1]  # wider or taller ones would get stuck everywhere
            grown = max(grown, min(room[0] / w, room[1] / h, .75 * top * size / h)) if i > 1 else 1
        hits.append(round(float(grown), 3))
        sizes.append((round(float(size), 3), round(float(max(reach, high) * size), 2)))
    return mob, hits, sizes


def main(names=()):
    old = json.load(open(TABLE)) if names and os.path.exists(TABLE) else {}
    with ProcessPoolExecutor(12) as pool:
        for mob, hits, sizes in pool.map(body, sorted(names or TAKEN)):
            old['risen_player' if mob == 'player' else mob] = hits
            for i, (size, reach) in enumerate(sizes, 1):
                path = os.path.join(LOOKS, mob, f'stage{i}.json')
                look = json.load(open(path))
                look['size'], look['reach'] = size, reach
                with open(path, 'w', newline='\n') as f:
                    json.dump(look, f, separators=(',', ':'))
            print(f'{mob:18s} drawn', *(s[0] for s in sizes), ' hitbox', *hits, ' reach', *(s[1] for s in sizes))
    with open(TABLE, 'w', newline='\n') as f:
        f.write('{\n' + ',\n'.join(f'  "{k}": {json.dumps(old[k])}' for k in sorted(old)) + '\n}\n')


if __name__ == '__main__':
    main(' '.join(sys.argv[1:]).replace(',', ' ').split())
