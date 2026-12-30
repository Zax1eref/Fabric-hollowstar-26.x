"""Rebuilds the block textures, models and block states:  python tools/block_models/build.py"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blocks import build  # noqa: E402

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'hollowstar')

if __name__ == '__main__':
    print('eggs, sacs and knots: %s quads' % ', '.join(map(str, build(ASSETS))))
