"""Mob models: a tree of boxes that grows on a vanilla skeleton, painted and exported for the game.

Space is the game's model space: one unit is one texel, x runs to the mob's left, y runs DOWN
(the ground is y=24) and the mob faces -z. Angles are degrees and are applied z, y, x like ModelPart.
"""
import json
import os
import sys

import numpy as np
from PIL import Image

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'item_models'))

SUN = np.array([-.3, -.85, -.42]) / np.linalg.norm([-.3, -.85, -.42])


# ---------------------------------------------------------------- maths
def euler(rx, ry, rz):
    rx, ry, rz = np.radians([rx, ry, rz])
    c, s = np.cos, np.sin
    X = np.array([[1, 0, 0], [0, c(rx), -s(rx)], [0, s(rx), c(rx)]])
    Y = np.array([[c(ry), 0, s(ry)], [0, 1, 0], [-s(ry), 0, c(ry)]])
    Z = np.array([[c(rz), -s(rz), 0], [s(rz), c(rz), 0], [0, 0, 1]])
    return Z @ Y @ X


def to_euler(R):
    ry = np.arcsin(np.clip(-R[2, 0], -1, 1))
    if abs(R[2, 0]) > 1 - 1e-9:  # exactly sideways: the other two turn round the same axis, so one of them does it all
        return float(np.degrees(np.arctan2(R[0, 1] * np.sign(ry), R[1, 1]))), float(np.degrees(ry)), 0.0
    return tuple(np.degrees([np.arctan2(R[2, 1], R[2, 2]), ry, np.arctan2(R[1, 0], R[0, 0])]))


def aim(d, roll=0):
    """Rotation that turns the part's +y axis towards direction d."""
    y = np.array(d, float) / np.linalg.norm(d)
    ref = np.array([1.0, 0, 0]) if abs(y[0]) < .9 else np.array([0, 0, 1.0])
    z = np.cross(ref, y)
    z /= np.linalg.norm(z)
    x = np.cross(y, z)
    return to_euler(np.stack([x, y, z], 1) @ euler(0, roll, 0))


def matrix(pos, rot, scale):
    M = np.eye(4)
    M[:3, :3] = euler(*rot) * np.array(scale, float)
    M[:3, 3] = pos
    return M


def seen(part, b, at, rot=(0, 0, 0)):
    """Place and turn for a child of `part`, so that it is where it would be as a child of `b`."""
    M = np.linalg.inv(part.world()) @ b.world() @ matrix(at, rot, 1)
    R = M[:3, :3] / np.linalg.norm(M[:3, :3], axis=0)
    return M[:3, 3], to_euler(R)


class Noise:
    """Smooth value noise in -1..1 that can be sampled at any points."""

    def __init__(self, seed):
        lat = np.random.default_rng(seed).random((32, 32, 32)) * 2 - 1
        self.lat = np.pad(lat, (0, 1), mode='wrap').ravel()

    def __call__(self, P, scale, k=0):
        q = P / scale + (100.5 + k * 7.31)
        i = np.floor(q)
        f = q - i
        f = f * f * (3 - 2 * f)
        at = ((i % 32) @ (1089., 33., 1.)).astype(np.intp)
        x, y, z = f[..., 0], f[..., 1], f[..., 2]
        lat = self.lat

        def row(o):
            p, r = lat.take(at + o), lat.take(at + o + 1)
            return p + (r - p) * z
        p, r = row(0), row(1089)
        p, r = p + (row(33) - p) * y, r + (row(1122) - r) * y
        return p + (r - p) * x


# ---------------------------------------------------------------- parts
class Box:
    def __init__(self, o, d, skin, grow=0, mirror=False, faces=None, uv=None):
        self.o, self.d, self.skin, self.mirror, self.faces, self.uv = tuple(map(float, o)), tuple(map(int, d)), skin, mirror, faces, uv
        self.grow = (grow,) * 3 if np.isscalar(grow) else tuple(grow)


class Part:
    def __init__(self, model, name, pos=(0, 0, 0), rot=(0, 0, 0), scale=1, parent=None):
        self.model, self.parent = model, parent
        n = name
        while n in model.names:
            model.count += 1
            n = f'{name}_{model.count}'
        model.names.add(n)
        self.name, self.pos, self.rot = n, tuple(map(float, pos)), tuple(map(float, rot))
        self.scale = (float(scale),) * 3 if np.isscalar(scale) else tuple(map(float, scale))
        self.boxes, self.children, self.anims = [], [], []
        if parent:
            parent.children.append(self)

    def child(self, name, pos=(0, 0, 0), rot=(0, 0, 0), scale=1):
        return Part(self.model, name, pos, rot, scale, self)

    def box(self, x, y, z, w, h, d, skin, grow=0, mirror=False, faces=None):
        self.boxes.append(Box((x, y, z), (w, h, d), skin, grow, mirror, faces))
        return self

    def mid(self, w, h, d, skin, grow=0, at=(0, 0, 0)):
        """Box centred on the part."""
        return self.box(at[0] - w / 2, at[1] - h / 2, at[2] - d / 2, w, h, d, skin, grow)

    def anim(self, kind, axis='x', amp=0, speed=0, phase=0):
        self.anims.append((kind, axis, float(amp), float(speed), float(phase)))
        return self

    def spin(self, axis='y', speed=.03, phase=0):
        """Turns round and round, `speed` radians per tick."""
        return self.anim('spin', axis, np.degrees(1), speed, phase)

    def world(self):
        M = matrix(self.pos, self.rot, self.scale)
        return self.parent.world() @ M if self.parent else M


HOSTS = {}  # name -> vanilla skeleton, copied from the game's model classes


def host(name, layer, texture, size, bones, eyes=()):
    HOSTS[name] = dict(layer=layer, texture=texture, size=size, bones=bones, eyes=eyes)


_leg = [(0, 16, -2, 0, -2, 4, 12, 4)]
_leg6 = [(0, 16, -2, 0, -2, 4, 6, 4)]
host('cow', 'minecraft:cow', 'minecraft:textures/entity/cow/cow_temperate.png', (64, 64), {
    'head': ((0, 4, -8), (0, 0, 0), [(0, 0, -4, -4, -6, 8, 8, 6), (1, 33, -3, 1, -7, 6, 3, 1), (22, 0, -5, -5, -5, 1, 3, 1), (22, 0, 4, -5, -5, 1, 3, 1)]),
    'body': ((0, 5, 2), (90, 0, 0), [(18, 4, -6, -10, -7, 12, 18, 10), (52, 0, -2, 2, -8, 4, 6, 1)]),
    'right_hind_leg': ((-4, 12, 7), (0, 0, 0), _leg), 'left_hind_leg': ((4, 12, 7), (0, 0, 0), _leg, 1),
    'right_front_leg': ((-4, 12, -5), (0, 0, 0), _leg), 'left_front_leg': ((4, 12, -5), (0, 0, 0), _leg, 1),
}, [(6, 9), (7, 9), (12, 9), (13, 9)])
host('pig', 'minecraft:pig', 'minecraft:textures/entity/pig/pig_temperate.png', (64, 64), {
    'head': ((0, 12, -6), (0, 0, 0), [(0, 0, -4, -4, -8, 8, 8, 8), (16, 16, -2, 0, -9, 4, 3, 1)]),
    'body': ((0, 11, 2), (90, 0, 0), [(28, 8, -5, -10, -7, 10, 16, 8)]),
    'right_hind_leg': ((-3, 18, 7), (0, 0, 0), _leg6), 'left_hind_leg': ((3, 18, 7), (0, 0, 0), _leg6, 1),
    'right_front_leg': ((-3, 18, -5), (0, 0, 0), _leg6), 'left_front_leg': ((3, 18, -5), (0, 0, 0), _leg6, 1),
}, [(8, 11), (9, 11), (14, 11), (15, 11)])
host('zombie', 'minecraft:zombie', 'minecraft:textures/entity/zombie/zombie.png', (64, 64), {
    'head': ((0, 0, 0), (0, 0, 0), [(0, 0, -4, -8, -4, 8, 8, 8)]),
    'body': ((0, 0, 0), (0, 0, 0), [(16, 16, -4, 0, -2, 8, 12, 4)]),
    'right_arm': ((-5, 2, 0), (0, 0, 0), [(40, 16, -3, -2, -2, 4, 12, 4)]), 'left_arm': ((5, 2, 0), (0, 0, 0), [(40, 16, -1, -2, -2, 4, 12, 4)], 1),
    'right_leg': ((-1.9, 12, 0), (0, 0, 0), _leg), 'left_leg': ((1.9, 12, 0), (0, 0, 0), _leg, 1),
}, [(9, 12), (10, 12), (13, 12), (14, 12)])
_sr, _sl = [(18, 0, -15, -1, -1, 16, 2, 2)], [(18, 0, -1, -1, -1, 16, 2, 2)]
_a, _b = 45, np.degrees(0.58119464)
host('spider', 'minecraft:spider', 'minecraft:textures/entity/spider/spider.png', (64, 32), {
    'head': ((0, 15, -3), (0, 0, 0), [(32, 4, -4, -4, -8, 8, 8, 8)]),
    'body0': ((0, 15, 0), (0, 0, 0), [(0, 0, -3, -3, -3, 6, 6, 6)]),
    'body1': ((0, 15, 9), (0, 0, 0), [(0, 12, -5, -4, -6, 10, 8, 12)]),
    'right_hind_leg': ((-4, 15, 2), (0, 45, -_a), _sr), 'left_hind_leg': ((4, 15, 2), (0, -45, _a), _sl, 1),
    'right_middle_hind_leg': ((-4, 15, 1), (0, 22.5, -_b), _sr), 'left_middle_hind_leg': ((4, 15, 1), (0, -22.5, _b), _sl, 1),
    'right_middle_front_leg': ((-4, 15, 0), (0, -22.5, -_b), _sr), 'left_middle_front_leg': ((4, 15, 0), (0, 22.5, _b), _sl, 1),
    'right_front_leg': ((-4, 15, -1), (0, -45, -_a), _sr), 'left_front_leg': ((4, 15, -1), (0, 45, _a), _sl, 1),
}, [(41, 12), (46, 12), (40, 14), (47, 14), (40, 15), (47, 15), (43, 15), (44, 15)])


class Model:
    """One look of one mob: the vanilla skeleton (if any), poses, and everything that grew on it."""

    def __init__(self, name, host=None, seed=1, tint=(255, 255, 255), size=1.0):
        self.name, self.host, self.seed, self.tint, self.size = name, host, seed, tint, size
        self.names, self.count, self.noise = set(), 0, Noise(seed)
        self.roots, self.anchors, self.hidden, self.skin = {}, {}, set(), None
        self.poses, self.bone_anims = {}, {}
        self.host_eyes = HOSTS[host]["eyes"] if host else ()
        if host:
            for b, spec in HOSTS[host]['bones'].items():
                self.roots[b] = Part(self, b, spec[0], spec[1])

    def root(self, name, pos=(0, 0, 0), rot=(0, 0, 0), scale=1):
        p = Part(self, name, pos, rot, scale)
        self.roots[p.name] = p
        return p

    def on(self, bone):
        """A part that follows `bone` but is laid out in plain model space."""
        if bone not in self.anchors:
            R = np.linalg.inv(self.roots[bone].world())
            self.anchors[bone] = self.roots[bone].child(bone + '_growth', R[:3, 3], to_euler(R[:3, :3]))
        return self.anchors[bone]

    def pose(self, bone, move=(0, 0, 0), turn=(0, 0, 0), scale=1):
        """Changes how a bone stands. Host boxes and growths move together."""
        self.poses[bone] = (tuple(map(float, move)), tuple(map(float, turn)), (float(scale),) * 3 if np.isscalar(scale) else tuple(map(float, scale)))
        return self

    def hide(self, *bones):
        self.hidden |= set(bones)
        return self

    def anim(self, bone, *a):
        self.bone_anims.setdefault(bone, []).append((a[0], a[1], *map(float, a[2:]), *([0.0] * (5 - len(a)))))
        return self

    def posed(self, part):
        """Exported rest pose of a part, with pose changes applied to root bones."""
        pos, rot, scale = part.pos, part.rot, part.scale
        if part.name in self.poses and part.parent is None:
            m, t, s = self.poses[part.name]
            pos, rot, scale = tuple(np.add(pos, m)), tuple(np.add(rot, t)), tuple(np.multiply(scale, s))
        return pos, rot, scale

    def anims_of(self, part):
        return part.anims + (self.bone_anims.get(part.name, []) if part.parent is None else [])

    def all_parts(self):
        def walk(p):
            yield p
            for c in p.children:
                yield from walk(c)
        for r in self.roots.values():
            yield from walk(r)


# ---------------------------------------------------------------- box faces, laid out like the game does
def box_faces(b):
    """-> name: (u, v, width, height, corner, u axis, v axis, normal); texel (i,j) sits at corner + i*U + j*V"""
    x, y, z = b.o
    w, h, d = b.d
    f = {
        'down': (d, 0, w, d, (x, y, z + d), (1, 0, 0), (0, 0, -1), (0, -1, 0)),  # top of the box, y runs down
        'up': (d + w, 0, w, d, (x, y + h, z + d), (1, 0, 0), (0, 0, -1), (0, 1, 0)),
        'west': (0, d, d, h, (x, y, z + d), (0, 0, -1), (0, 1, 0), (-1, 0, 0)),
        'north': (d, d, w, h, (x, y, z), (1, 0, 0), (0, 1, 0), (0, 0, -1)),
        'east': (d + w, d, d, h, (x + w, y, z), (0, 0, 1), (0, 1, 0), (1, 0, 0)),
        'south': (2 * d + w, d, w, h, (x + w, y, z + d), (-1, 0, 0), (0, 1, 0), (0, 0, 1)),
    }
    out = {}
    for n, (u, v, fw, fh, c, U, V, N) in f.items():
        if fw == 0 or fh == 0 or (b.faces and n not in b.faces):
            continue
        c, U, V, N = (np.array(q, float) for q in (c, U, V, N))
        if b.mirror:
            c[0] = 2 * x + w - c[0]
            U[0], N[0] = -U[0], -N[0]
        out[n] = (u, v, fw, fh, c, U, V, N)
    return out


class Face:
    """What a skin gets to paint: P is where each texel is in the model, L where it is in the box."""

    def __init__(self, model, box, name, M, spec):
        u, v, w, h, c, U, V, N = spec
        i, j = np.meshgrid(np.arange(w) + .5, np.arange(h) + .5)
        self.L = c + i[..., None] * U + j[..., None] * V
        self.P = self.L @ M[:3, :3].T + M[:3, 3]
        n = M[:3, :3] @ N
        self.N = n / np.linalg.norm(n)
        self.name, self.w, self.h, self.i, self.j, self.model, self.box = name, w, h, i - .5, j - .5, model, box
        self.lit = float(self.N @ SUN)
        self.noise = model.noise
        self.rng = np.random.default_rng([model.seed, int(abs(self.P.sum()) * 1000) % 2 ** 31, len(name)])
        self.rgba = np.zeros((h, w, 4), np.uint8)
        self.glow = np.zeros((h, w, 4), np.uint8)
        self.edge = np.minimum(np.minimum(self.i, w - 1 - self.i), np.minimum(self.j, h - 1 - self.j))

    def fill(self, mat, where=None, bias=0, light=.17):
        k = np.ones((self.h, self.w), bool) if where is None else where
        n = .85 * self.noise(self.P, 2.6, 3) + .22 * self.rng.uniform(-1, 1, (self.h, self.w))
        s = mat.base + light * self.lit + mat.noise * n + bias
        idx = np.clip((s * len(mat.ramp)).astype(int), 0, len(mat.ramp) - 1)
        self.rgba[k, :3] = mat.ramp[idx][k]
        self.rgba[k, 3] = 255
        self.glow[k] = self.rgba[k] if mat.glow else 0


# ---------------------------------------------------------------- export
def pack(sizes):
    order = sorted(range(len(sizes)), key=lambda i: (-sizes[i][1], -sizes[i][0]))
    W = 64
    while True:
        for H in (W // 2, W):
            pos, x, y, h, ok = {}, 0, 0, 0, True
            for i in order:
                w, bh = sizes[i]
                if x + w > W:
                    x, y, h = 0, y + h, 0
                if y + bh > H or w > W:
                    ok = False
                    break
                pos[i] = (x, y)
                x, h = x + w, max(h, bh)
            if ok:
                return W, H, pos
        W *= 2


def bake_growth(m):
    """Paints what grew. Fills m.growth and m.growth_glow (images as arrays)."""
    boxes = [(p, b) for p in m.all_parts() for b in p.boxes]
    W, H, pos = pack([(2 * (b.d[0] + b.d[2]), b.d[1] + b.d[2]) for _, b in boxes]) if boxes else (16, 16, {})
    m.tex_size = (W, H)
    m.growth, m.growth_glow = np.zeros((H, W, 4), np.uint8), np.zeros((H, W, 4), np.uint8)
    for i, (p, b) in enumerate(boxes):
        b.uv = pos[i]
        M = p.world()
        for name, spec in box_faces(b).items():
            f = Face(m, b, name, M, spec)
            b.skin(f)
            u, v = b.uv[0] + spec[0], b.uv[1] + spec[1]
            m.growth[v:v + f.h, u:u + f.w] = f.rgba
            m.growth_glow[v:v + f.h, u:u + f.w] = f.glow


def bake(m):
    """Paints everything. Fills m.overlay and m.overlay_glow too."""
    bake_growth(m)
    if m.host:
        hs = HOSTS[m.host]
        W, H = hs['size']
        m.overlay, m.overlay_glow = np.zeros((H, W, 4), np.uint8), np.zeros((H, W, 4), np.uint8)
        for bone, spec in hs['bones'].items():
            if m.skin is None or (len(spec) > 3 and spec[3]):  # mirrored limbs share their texture with the other side
                continue
            for b in host_boxes(spec):
                for name, fs in box_faces(b).items():
                    f = Face(m, b, name, m.roots[bone].world(), fs)
                    f.bone, f.uv = bone, (b.uv[0] + fs[0], b.uv[1] + fs[1])
                    m.skin(f)
                    u, v = f.uv
                    m.overlay[v:v + f.h, u:u + f.w] = f.rgba
                    m.overlay_glow[v:v + f.h, u:u + f.w] = f.glow
    return m


def host_boxes(spec):
    return [Box((x, y, z), (w, h, d), None, mirror=len(spec) > 3 and bool(spec[3]), uv=(u, v)) for u, v, x, y, z, w, h, d in spec[2]]


def r4(v):
    return [round(float(x), 4) + 0.0 for x in v]


def dump_part(m, p, anims_only=False):
    """A part and everything on it, as the game reads it."""
    out = []
    for kind, axis, amp, speed, phase in m.anims_of(p):
        rot = axis in 'xyz' and kind not in ('pulse', 'look') and (kind, axis) != ('beat', 'x')
        out.append([kind, axis, *r4([np.radians(amp) if rot else amp, speed, phase])])
    if anims_only:
        return out
    pos, rot, scale = m.posed(p)
    d = {'name': p.name, 'pos': r4(pos)}
    if any(abs(x) > 1e-4 for x in rot):
        d['rot'] = r4(np.radians(rot))
    if any(abs(x - 1) > 1e-4 for x in scale):
        d['scale'] = r4(scale)
    if out:
        d['anim'] = out
    if p.boxes:
        d['boxes'] = []
        for b in p.boxes:
            e = {'uv': list(b.uv), 'from': r4(b.o), 'size': list(b.d)}
            if any(b.grow):
                e['grow'] = r4(b.grow)
            if b.mirror:
                e['mirror'] = True
            if b.faces:
                e['faces'] = list(b.faces)
            u, v = b.uv
            if m.growth_glow[v:v + int(b.d[1] + b.d[2]), u:u + int(2 * (b.d[0] + b.d[2])), 3].any():
                e['glow'] = True  # drawn a second time at full brightness
            d['boxes'].append(e)
    if p.children:
        d['children'] = [dump_part(m, c) for c in p.children]
    return d


def write_json(data, folder, name):
    os.makedirs(folder, exist_ok=True)
    with open(os.path.join(folder, name + '.json'), 'w') as f:
        json.dump(data, f, separators=(',', ':'))


def save_png(a, path):
    """With a palette when that loses nothing, which makes the file about half as big."""
    colours, index = np.unique(a.reshape(-1, 4), axis=0, return_inverse=True)
    if len(colours) <= 256:
        im = Image.fromarray(index.reshape(a.shape[:2]).astype(np.uint8), 'P')
        im.putpalette(colours[:, :3].tobytes())
        im.save(path, optimize=True, transparency=bytes(colours[:, 3].tolist()))
    else:
        Image.fromarray(a).save(path, optimize=True)


def export(m, assets, folder):
    """Writes mob_models/<folder>/<name>.json and its textures. The game reads these at start-up."""
    tdir = os.path.join(assets, 'textures', 'entity', folder)
    os.makedirs(tdir, exist_ok=True)
    out = {'texture_size': list(m.tex_size)}
    if m.host:
        out['host'] = {'layer': HOSTS[m.host]['layer'], 'texture': HOSTS[m.host]['texture'], 'tint': list(m.tint), 'hide': sorted(m.hidden)}
    out['parts'] = [dump_part(m, r) for r in m.roots.values()]
    write_json(out, os.path.join(assets, 'mob_models', folder), m.name)
    files = {'growth': m.growth, 'growth_glow': m.growth_glow}
    if m.host:
        files.update(overlay=m.overlay, overlay_glow=m.overlay_glow)
    for k, a in files.items():
        save_png(a, os.path.join(tdir, f'{m.name}_{k}.png'))
    return sum(len(p.boxes) for p in m.all_parts())
