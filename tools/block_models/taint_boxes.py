"""The blocks that the game does not draw from block textures: chests, shulker boxes, pots, bells, banners, the conduit and the enchanting book.

    python tools/block_models/taint_boxes.py <folder with the game's textures/entity> <assets/hollowstar>
"""
import os
import sys
import zlib

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'item_models'))
import taint_book as book  # noqa: E402
from taint_build import write_index
from taint import CLOT, DARK, GUT, HAIR, MEAT, NERVE, PALE, RIB, SINEW, SKIN, STAIN, TOOTH, Canvas, lay  # noqa: E402


def sides(u, v, w, h, d):
    """Where the six sides of a box lie on its sheet."""
    return {'down': (u + d, v, w, d), 'up': (u + d + w, v, w, d), 'west': (u, v + d, d, h), 'north': (u + d, v + d, w, h), 'east': (u + d + w, v + d, d, h), 'south': (u + d + w + d, v + d, w, h)}


class Sheet:
    def __init__(self, name, base, t):
        self.name, self.base, self.t = name, base, t
        self.seed = zlib.crc32(name.replace('_left', '').replace('_right', '').encode()) % 100000
        self.over = np.zeros_like(base)

    def side(self, rect, paint, flip=False, extra=0):
        x, y, w, h = rect
        cut = self.base[y:y + h, x:x + w]
        cut = cut[::-1] if flip else cut
        if not (cut[..., 3] > 0).any():
            return
        c = Canvas(self.name, cut, self.t, self.seed + extra)
        paint(c)
        px = c.pixels()
        self.over[y:y + h, x:x + w] = px[::-1] if flip else px


# ---------------------------------------------------------------- chests: they have always looked like a mouth
def chest(s):
    half = s.name.endswith(('_left', '_right'))
    w = 15 if half else 14
    lid, box = sides(0, 0, w, 5, 14), sides(0, 19, w, 10, 14)
    eyes = (7.5,) if half else (3.5, 10.5)

    def brow(c):
        c.ill((66, 20, 32), (.08, .16, .24))
        c.mat(c.rect(0, 4 if c.t < 3 else 3, w, 5), MEAT, .5 + .2 * c.soft(5, 3))
        for x in eyes:
            c.eye(x, 1.6, 1)
        teeth(c, 4, -1)
        c.veins(4, 2, 5)

    def jaw(c):
        c.ill((66, 20, 32), (.08, .16, .24))
        c.mat(c.rect(0, 0, w, c.t), MEAT, .5 + .2 * c.soft(5, 3))
        teeth(c, 0, 1)
        c.bleed(c.rect(1, c.t - 1, w - 1, c.t), 5, {1: 0, 2: .25, 3: .55}[c.t], 5)
        c.stitch(1, 8, w - 1, 8, 3) if c.t > 1 else None
        c.veins(3, 3, 7)

    def teeth(c, y, up):
        for x in range(c.W):
            late = (x * 7 + c.seed) % 10 / 10
            if x % 2 == (y == 0) and late < {1: .35, 2: .8, 3: 1.1}[c.t]:
                for j in range(1 + (c.t == 3) + (c.t > 1 and x % 4 == 1)):
                    c.dot(x, y + up * j, c.ramp(TOOTH, .9 - .16 * j))

    def flank(c):
        c.ill((66, 20, 32), (.08, .16, .24))
        k = c.rect(2, 1, c.W - 2, c.H - 1) & (c.inf | (c.t == 3))
        c.flesh(k, .38, 5)
        for x in range(3, c.W - 2, 3):
            c.mat(k & (c.X == x), RIB, .8 - .04 * c.Y)
            c.mat(k & (c.X == x + 1), DARK, .5, .7)
        c.veins(4, 2, 6)

    def crown(c):
        c.ill((66, 20, 32), (.08, .16, .24))
        c.strands(8 * c.t, 5, HAIR, None, 4)
        c.stitch(1, 7, c.W - 1, 7, 3)
        c.veins(4, 3, 8)

    def palate(c):  # what you see when it opens
        k = c.rect(1, 1, c.W - 1, c.H - 1)
        c.mat(k & (c.inf | (c.t > 1)), CLOT, .42 + .14 * np.cos(c.Y * np.pi / 1.5) + .1 * c.soft(4, 3))
        c.mat(k & (np.abs(c.X - c.W / 2 + .5) < .8) & (c.t > 1), DARK, .5)
        rim(c)

    def tongue(c):
        k = c.rect(1, 1, c.W - 1, c.H - 1)
        c.mat(k & (c.inf | (c.t > 1)), DARK, .12 + .1 * c.soft(4, 3))
        u = (c.H - c.Y) / c.H
        wide = {1: 0, 2: 2.6, 3: 4.4}[c.t] * (1 - .25 * u)
        m = np.abs(c.X + .5 - c.W / 2) < wide
        c.mat(m & k, GUT, .62 + .2 * c.soft(4, 4) - .3 * u)
        c.mat(m & k & (np.abs(c.X + .5 - c.W / 2) < .6), CLOT, .5)
        c.mat(m & k & ((c.X + c.Y) % 3 == 0) & (c.t == 3), SKIN, .8)
        rim(c)

    def rim(c):
        edge = np.minimum(np.minimum(c.X, c.W - 1 - c.X), np.minimum(c.Y, c.H - 1 - c.Y))
        c.mat((edge == 0) & (c.inf | (c.t == 3)), MEAT, .5)
        c.mat((edge == 0) & ((c.X + c.Y) % 2 == 0) & (c.inf | (c.t == 3)), TOOTH, .85)

    s.side(lid['south'], brow, True)
    s.side(box['south'], jaw, True, 1)
    for i, f in enumerate(('west', 'north', 'east')):
        s.side(lid[f], flank, True, 2 + i)
        s.side(box[f], flank, True, 5 + i)
    s.side(lid['up'], crown, False, 9)
    s.side(lid['down'], palate, False, 10)
    s.side(box['up'], tongue, True, 11)
    s.side(box['down'], crown, False, 12)
    lock = sides(0, 0, 1 if half else 2, 4, 1)
    for f in ('south', 'west', 'east', 'north'):
        s.side(lock[f], lambda c: c.mat(c.inf | (c.t > 1), PALE, .85 - .1 * c.Y))


def shulker(s):
    lid, base, head = sides(0, 0, 16, 12, 16), sides(0, 28, 16, 8, 16), sides(0, 52, 6, 6, 6)

    def shell(c, down):
        c.ill((90, 20, 50), (.08, .16, .24))
        edge = c.A & ~np.roll(c.A, -1 if down else 1, 0)
        edge[-1 if down else 0] = c.A[-1 if down else 0]
        c.mat(edge & (c.inf | (c.t > 1)), TOOTH, .85)
        c.mat(edge & (c.X % 3 == 2), CLOT, .4)
        c.mat(np.roll(edge, -1 if down else 1, 0) & c.A & (c.inf | (c.t == 3)), MEAT, .5)
        if down and c.t > 1:
            c.eye(8, 4, 1)
        c.veins(4, 3, 7)

    s.side(lid['down'], book.box)
    s.side(base['up'], book.rings, False, 1)
    for i, f in enumerate(('west', 'north', 'east', 'south')):
        s.side(lid[f], lambda c: shell(c, True), False, 2 + i)
        s.side(base[f], lambda c: shell(c, False), False, 6 + i)
        s.side(head[f], lambda c: (c.mat(c.inf | (c.t == 3), MEAT, .35 + .4 * c.L), c.eye(3, 3, 1)), False, 10 + i)
    s.side(head['down'], lambda c: c.mat(c.inf | (c.t == 3), MEAT, .35 + .4 * c.L))


def pot(s):
    """A pot: it was never empty."""
    def wall(c):
        c.ill((70, 14, 24), (.08, .16, .24))
        c.mat(c.A & (c.low < -.07) & (c.inf | (c.t == 3)), CLOT, .45, .85)
        book.fissure(c, 5 + c.seed % 6, (.5, 1.1, 2.3), True)
        if c.t > 1:
            c.eye(8, 6, 1)
        c.veins(4, 3, 7)

    def neck(c):
        c.ill((70, 14, 24), (.08, .16, .24))
        c.mat(c.A & (c.L < .25) & (c.inf | (c.t > 1)), DARK, .15)
        c.veins(3, 6, 8)
        c.boils(4, 3, 1.1)
    h, w = s.base.shape[:2]
    s.side((0, 0, w, h), neck if 'base' in s.name else wall)


def bell(s):
    """A bell: the clapper is a uvula."""
    def skin(c):
        c.mat(c.inf | (c.t == 3), SKIN, .3 + .4 * c.L, .75)
        c.veins(3, 3, 6)
    body, foot = sides(0, 0, 6, 7, 6), sides(0, 13, 8, 2, 8)
    for i, f in enumerate(body):
        s.side(body[f], skin, False, i)
        s.side(foot[f], skin, False, 7 + i)
    for f in ('west', 'north', 'east', 'south'):
        s.side(foot[f], lambda c: (c.mat((c.inf | (c.t > 1)) & (c.X % 2 == 0), TOOTH, .9 - .2 * c.Y), c.mat((c.inf | (c.t > 1)) & (c.X % 2 == 1), CLOT, .4)))
    s.side(foot['down'], lambda c: (c.mat(c.disc(4, 4, 3.4), DARK, .2), c.mat(c.disc(4, 4, 1.5), CLOT, .75)))


def conduit(s):
    whole = (0, 0, s.base.shape[1], s.base.shape[0])
    if 'eye' in s.name:
        s.side((0, 0, 16, 16), lambda c: (c.over(c.inf, (120, 10, 30), .35), c.veins(4, 5, 7, m=CLOT), c.eye(c.X[c.A].mean() + .5, c.Y[c.A].mean() + .5, 2, {1: 0, 2: 1, 3: 2}[c.t] if 'open' in s.name else 0)))
    else:
        s.side(whole, lambda c: (c.mat(c.inf | (c.t == 3), RIB, .25 + .6 * c.L), c.mat((c.inf | (c.t == 3)) & (c.L < .25), CLOT, .4), c.veins(3, 5, 8)))


def paper(s):
    """The book of spells: bound in skin, and the lines are vessels."""
    def cover(c):
        c.mat(c.inf | (c.t == 3), SKIN, .25 + .45 * c.L, .75)
        c.veins(4, 5, 8)
        c.eye(5, 5, 1)
    s.side((0, 0, 28, 10), cover)
    s.side((0, 10, 34, 9), lambda c: (c.mat(c.A & (c.L < .6) & (c.inf | (c.t == 3)), CLOT, .55), c.over(c.inf, (170, 90, 80), .25), c.veins(3, 6, 9, m=CLOT)))


def banner(s):
    """A banner: somebody was hung up here."""
    def cloth(c):
        c.mat(c.inf | (c.t == 3), SKIN, .42 + .5 * (c.L - .5) + .1 * c.soft(3, 4), .6)
        for i, y in enumerate((8, 30, 20)):
            if i < c.t:
                c.stitch(0, y, 20, y + (i - 1) * 2, 3)
        c.face(10, 17, 1.15)
        c.strands(5 * c.t, 5, HAIR, c.Y < 9, 3)
        c.bleed(c.rect(2, 22, 18, 23), 6, .25 * c.t, 3)
        c.over((c.Y > 36 - 2 * c.t) & (c.soft(4, 6) > .5 - .3 * c.t), CLOT.ramp[2], .7)
        c.veins(4, 6, 10)
    s.side((1, 1, 20, 40), cloth)
    s.side((22, 1, 20, 40), cloth, False, 1)
    if 'banner_base' in s.name:
        s.side((44, 0, 8, 44), lambda c: (c.mat(c.inf | (c.t == 3), RIB, .3 + .6 * c.L), c.mat((c.Y % 7 == 3) & (c.inf | (c.t == 3)), CLOT, .4)))
        s.side((0, 42, 44, 4), lambda c: (c.mat(c.inf | (c.t == 3), RIB, .3 + .6 * c.L), c.mat((c.X % 7 == 3) & (c.inf | (c.t == 3)), CLOT, .4)))


PAINT = [('chest/', chest), ('shulker/shulker', shulker), ('decorated_pot/', pot), ('bell/', bell), ('conduit/base', conduit), ('conduit/cage', conduit), ('conduit/closed_eye', conduit), ('conduit/open_eye', conduit),
         ('enchantment/', paper), ('banner/banner_base', banner), ('banner/base', banner)]


def build(src, assets=None):
    done = {}
    for group in sorted(os.listdir(src)):
        for f in sorted(os.listdir(f'{src}/{group}')):
            name = f'{group}/{f[:-4]}'
            paint = next((p for start, p in PAINT if name.startswith(start)), None)
            if not f.endswith('.png') or paint is None:
                continue
            base = np.asarray(Image.open(f'{src}/{name}.png').convert('RGBA'))
            done[name] = [base]
            rows = []
            for t in (1, 2, 3):
                s = Sheet(name, base, t)
                paint(s)
                rows.append(s.over)
                done[name].append(lay(base, s.over, None))
            if assets:  # the stages below each other
                out = f'{assets}/textures/infected/entity/{name}.png'
                os.makedirs(os.path.dirname(out), exist_ok=True)
                Image.fromarray(np.vstack(rows)).save(out, optimize=True)
    if assets:
        write_index(assets, 'entity', {f'entity/{n}': [r[0].shape[1], r[0].shape[0], 1] for n, r in done.items()})
    return done


if __name__ == '__main__':
    print(len(build(sys.argv[1], sys.argv[2])), 'sheets')
