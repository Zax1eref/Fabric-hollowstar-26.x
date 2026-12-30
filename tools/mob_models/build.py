"""Rebuilds the mob models and textures:  python tools/mob_models/build.py [mob ...]"""
import os
for _v in ('OPENBLAS_NUM_THREADS', 'OMP_NUM_THREADS'):
    os.environ.setdefault(_v, '1')
import sys
import time
from concurrent.futures import ProcessPoolExecutor

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import eggs  # noqa: E402
import growth  # noqa: E402
import marks  # noqa: E402
import motes  # noqa: E402
import bodies  # noqa: E402
import body  # noqa: E402
from rig import bake, export  # noqa: E402
import ruin  # noqa: E402,F401  adds stages 6 and 7
from apex import APEX  # noqa: E402
from arms import ARMS  # noqa: E402
from brood import BROOD  # noqa: E402
from hive import HIVE  # noqa: E402
from hivemind import HIVEMIND  # noqa: E402
import chrysalis  # noqa: E402,F401  adds the skin in which three become one
from mobs import MOBS  # noqa: E402
from taken import TAKEN  # noqa: E402

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'hollowstar')


def one(job):
    name, i = job
    if name in TAKEN:
        m = body.bake(TAKEN[name][i]())
        return name, m.name, body.export(m, ASSETS), m.tex_size
    m = bake({**MOBS, **ARMS, **HIVE, **APEX, **BROOD, **HIVEMIND}[name][i]())
    if name in APEX:
        m.name = 'stage%d' % (i + 5)
    return name, m.name, export(m, ASSETS, name), m.tex_size


if __name__ == '__main__':
    t = time.time()
    eggs.build(ASSETS)
    growth.build(ASSETS)
    marks.build(ASSETS)
    motes.build(ASSETS)
    looks = {**MOBS, **ARMS, **HIVE, **APEX, **BROOD, **HIVEMIND, **TAKEN}
    jobs = [(n, i) for n in (' '.join(sys.argv[1:]).replace(',', ' ').split() or looks) for i in range(len(looks[n]))]
    with ProcessPoolExecutor(min(12, len(jobs))) as ex:
        for r in ex.map(one, jobs, chunksize=4):
            print('%-16s %s %4d boxes, texture %s' % r)
    taken = sorted({n for n, _ in jobs if n in TAKEN})
    if taken:
        bodies.main(taken)
    print('%.1fs' % (time.time() - t))
