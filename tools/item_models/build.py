"""Rebuilds every item model and texture:  python tools/item_models/build.py [item ...]"""
import os
import sys
import time
from concurrent.futures import ProcessPoolExecutor

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import armor  # noqa: E402
import icon  # noqa: E402
import living  # noqa: E402
from items import ITEMS  # noqa: E402
from voxel import export  # noqa: E402

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'hollowstar')


def one(name):
    fn, pulse = ITEMS[name]
    sculpt, display = fn()
    return name, sculpt.shape, export(sculpt, name, ASSETS, display, pulse)


if __name__ == '__main__':
    t = time.time()
    names = sys.argv[1:] or list(ITEMS)
    with ProcessPoolExecutor(min(6, len(names))) as ex:
        for r in ex.map(one, names):
            print('%-20s %-14s %d quads' % r)
    if any(n.startswith('watching_eye') for n in names):
        living.watch(ASSETS)
    armor.build(ASSETS)
    icon.build(ASSETS)
    print('%.1fs' % (time.time() - t))
