"""The vanilla skeleton of every mob, as the game itself builds it.

The file is made by SkeletonDump (a client game test, SHOWCASE=dump). After an update of the game run it again and then
    python tools/mob_models/skeletons.py <skeletons.json> <folder with assets/minecraft/textures of the game>
"""
import functools
import gzip
import json
import os
import sys

FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'skeletons.json.gz')


def r(v):
    return [round(x, 4) for x in v]


def pack(raw, textures):
    from PIL import Image
    sizes = {}

    def part(p):
        d = {'pos': r(p['pos']), 'rot': r(p['rot']), 'scale': r(p['scale'])}
        if p.get('hidden') or p.get('skip'):
            d['hidden'] = 1
        if p['cubes']:
            d['cubes'] = [[r(f) for f in c['faces']] for c in p['cubes']]
        if p['children']:
            d['children'] = {n: part(c) for n, c in sorted(p['children'].items())}
        return d
    def colours(models):
        """Six colours from dark to light for every bone, so that new parts can wear the skin of their host."""
        import numpy as np
        m = models[-1] if models[0]['model'] == 'SheepModel' else models[0]
        a = np.array(Image.open(os.path.join(textures, 'assets', 'minecraft', m['texture'])).convert('RGBA'))
        H, W = a.shape[:2]
        ramps = {}

        def ramp(px):
            px = px[px[:, 3] > 200][:, :3].astype(float)
            if len(px) < 6:
                return None
            light = px @ [.3, .59, .11]
            px = px[np.argsort(light)]
            n = len(px)
            return ['#%02x%02x%02x' % tuple(int(c) for c in px[int(n * lo):max(int(n * lo) + 1, int(n * hi))].mean(0)) for lo, hi in ((0, .06), (.06, .25), (.25, .5), (.5, .75), (.75, .94), (.94, 1))]
        every = ramp(a.reshape(-1, 4))

        def walk(p, path):
            px = []
            for cube in p.get('cubes', ()):
                for f in cube:
                    uv = np.array(f[:20]).reshape(4, 5)[:, 3:] * [W, H]
                    (u0, v0), (u1, v1) = np.round(uv.min(0)).astype(int), np.round(uv.max(0)).astype(int)
                    px.append(a[max(v0, 0):v1, max(u0, 0):u1].reshape(-1, 4))
            ramps[path] = px and ramp(np.concatenate(px)) or every
            for n, c in p.get('children', {}).items():
                walk(c, f'{path}/{n}' if path else n)
        walk(m['root'], '')
        return ramps
    out = {}
    for name, mob in raw.items():
        models = []
        for m in mob['models']:
            t = m['texture'].replace('minecraft:', '')
            if t not in sizes:
                sizes[t] = Image.open(os.path.join(textures, 'assets', 'minecraft', t)).size
            models.append({'model': m['model'], 'texture': t, 'size': sizes[t], 'pose': r(m['pose']), 'root': part(m['root'])})
        out[name] = {'width': round(mob['width'], 3), 'height': round(mob['height'], 3), 'models': models, 'colours': colours(models)}
    with gzip.open(FILE, 'wt', encoding='utf-8') as f:
        json.dump(out, f, separators=(',', ':'))
    return out


@functools.lru_cache
def load():
    with gzip.open(FILE, 'rt', encoding='utf-8') as f:
        return json.load(f)


if __name__ == '__main__':
    with open(sys.argv[1]) as f:
        print(len(pack(json.load(f), sys.argv[2])), 'skeletons,', os.path.getsize(FILE) // 1024, 'KB')
