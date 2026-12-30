"""Makes what somebody sees who has a face hugger on: the inside of its skin, with holes where its eyes and its mouth are.
Run it from the mod folder: python tools/screen/second_face.py"""
import numpy as np
from PIL import Image
from scipy.ndimage import distance_transform_edt, gaussian_filter

from build import ASSETS, rgb

W, H = 480, 270
#         far away from any light ...                              ... to where it shines through the thin rim
SKIN = ['0c0508', '150a0d', '201013', '2e171a', '3e2022', '4f2b2a', '633a35', '7b4e44']
VEIN = ['12040f', '260a26', '3b1038']


def noise(rng, *sizes):
    out = np.zeros((H, W))
    for size in sizes:
        layer = gaussian_filter(rng.standard_normal((H, W)), size)
        out += layer / layer.std()
    return out / len(sizes)


def edge():
    """Where its skin ends above the forehead. It is only seen while it slides on and off: torn skin, and the feelers it pulls itself along with."""
    rng = np.random.default_rng(8)
    high = 54
    y, x = np.mgrid[0:high, 0:W].astype(float)
    rows = noise(rng, 5, 16)[0], noise(rng, 1.2, 3)[0]
    skin = y > high - 15 - 7 * rows[0] - 2.5 * rows[1]
    for i in range(9):
        foot = (i + .5) * W / 9 + rng.uniform(-14, 14)
        long, lean, bow = rng.uniform(24, 48), rng.uniform(-14, 14), rng.uniform(-7, 7)
        up = np.clip((high - y) / long, 0, 1)
        thick = 6.5 * (1 - up) ** .8 + 1.1 + .9 * (np.cos(up * 14) > .55)  # knuckles
        skin |= (np.abs(x - foot - lean * up - bow * np.sin(up * np.pi)) < thick) & (high - y < long)
    inside = distance_transform_edt(np.pad(skin, ((0, 40), (0, 0)), constant_values=True))[:high]
    level = np.exp(-inside / 2.6) * .5 + np.exp(-inside / 9) * .22 + .05 * noise(rng, 1.2, 4)[:high]
    colour = np.array([rgb(c) for c in SKIN])[np.clip(level * len(SKIN), 0, len(SKIN) - 1).astype(int)]
    colour[(noise(rng, 1, 1.5)[:high] > 2) & (inside < 6)] = rgb('a57f70')
    Image.fromarray(np.dstack([colour, np.where(skin, 255, 0)]).astype(np.uint8)).save(ASSETS / 'textures/misc/second_face_edge.png')


def main():
    edge()
    rng = np.random.default_rng(5)
    y, x = np.mgrid[0:H, 0:W].astype(float)
    ragged = noise(rng, 3, 9)

    def hole(cx, cy, rx, ry, tilt):
        a = np.radians(tilt)
        u, v = (x - cx) * np.cos(a) + (y - cy) * np.sin(a), (y - cy) * np.cos(a) - (x - cx) * np.sin(a)
        return np.hypot(u / rx, v / ry) + .055 * ragged < 1

    # they sit where its eyes are, not where yours are
    holes = hole(140, 112, 82, 46, 9) | hole(338, 106, 76, 49, -8) | hole(246, 226, 58, 9, 2) | hole(222, 172, 7, 11, 20) | hole(258, 171, 7, 11, -20)
    # lids that did not go all the way back, and what holds them together
    for cx, cy, reach in ((140, 112, 82), (338, 106, 76)):
        for i in range(6):
            at = cx - reach + (i + .5) * reach / 3 + rng.uniform(-6, 6)
            long = rng.uniform(8, 24)
            strand = np.abs(x - at - 3 * np.sin(y / 9 + i)) < 1.3 * (1 - np.clip((y - cy + 48) / long, 0, 1)) + .4
            holes &= ~(strand & (y < cy - 48 + long))
        at = cx + rng.uniform(-30, 30)
        holes &= ~(np.abs(x - at - (y - cy) * .25 - 4 * np.sin(y / 14)) < .8)

    near = distance_transform_edt(~holes)
    light = np.exp(-near / 3.2) * .34 + np.exp(-near / 26) * .52  # it is thin where it ends, and some light comes through
    folds = .5 + .5 * np.sin(near / 5.5 + 1.6 * noise(rng, 14, 30))
    # fibres run round the holes, as muscles round an eye do
    gy, gx = np.gradient(gaussian_filter(near, 4))
    round_it = np.arctan2(gy, gx)
    fibre = np.sin(near * 1.15 + 3 * noise(rng, 7, 18)) * np.exp(-near / 45)
    level = light + .13 * folds * np.exp(-near / 70) + .05 * fibre + .055 * noise(rng, 1.2, 4) + .02 * np.sin(round_it * 9)
    index = np.clip(level * len(SKIN) * .92, 0, len(SKIN) - 1).astype(int)
    colour = np.array([rgb(c) for c in SKIN])[index]

    flow = noise(rng, 10, 24)
    line = np.abs(flow) < .035 + .02 * np.exp(-near / 30)
    vein = line & (near > 5) & (near < 95)
    colour[vein] = np.array([rgb(c) for c in VEIN])[np.clip((level * 6).astype(int), 0, 2)][vein]
    glint = (noise(rng, 1, 1.5) > 2.35) & (near < 26) & ~holes  # wet
    colour[glint] = rgb('a57f70')

    alpha = np.where(holes, 0, 255)
    alpha = np.where(~holes & (near < 1.5), 225, alpha)
    out = np.dstack([colour, alpha]).astype(np.uint8)
    path = ASSETS / 'textures/misc/second_face.png'
    Image.fromarray(out).save(path)
    return path


if __name__ == '__main__':
    print(main())
