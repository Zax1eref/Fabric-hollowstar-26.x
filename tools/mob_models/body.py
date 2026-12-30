"""Looks for mobs that keep their own entity: a sculpt on top of the skeleton the game itself uses.

The mob is still animated by the game. A look can bend, stretch and hide its bones and lets things grow on them.
Space is the same as in rig.py: one unit is one texel of the mob, y runs down, the ground is y=24, it faces -z.
"""
import os
import zlib

import numpy as np
from PIL import Image

import skeletons
from rig import Box, Face, Model, Noise, Part, bake_growth, dump_part, matrix, r4, save_png, to_euler, write_json


class HostCube:
    """One box of the game's model. Its faces come from the game, so odd layouts and puffed up layers just work."""

    def __init__(self, faces, size):
        self.faces, self.points = [], []
        self.pivot = None
        for f in faces:
            q = np.array(f[:20]).reshape(4, 5)
            n = np.array(f[20:])
            pts, uv = q[:, :3], q[:, 3:] * size
            self.points += list(pts)
            lo, hi = uv.min(0), uv.max(0)
            u0, v0 = np.floor(lo + 1e-3)
            u1, v1 = np.ceil(hi - 1e-3)
            if u1 <= u0 or v1 <= v0 or (hi - lo).min() < 1e-3:
                continue
            # the corner with the lowest u and v, and one step along each
            at = {(round(float(b[0] - lo[0] > .5 * (hi[0] - lo[0]))), round(float(b[1] - lo[1] > .5 * (hi[1] - lo[1])))): a for a, b in zip(pts, uv)}
            if len(at) < 4:
                continue
            U = (at[1, 0] - at[0, 0]) / (hi[0] - lo[0])
            V = (at[0, 1] - at[0, 0]) / (hi[1] - lo[1])
            c = at[0, 0] + U * (u0 - lo[0]) + V * (v0 - lo[1])
            ax = int(np.argmax(np.abs(n)))
            name = ('west', 'east', 'down', 'up', 'north', 'south')[2 * ax + (n[ax] > 0)]
            if u0 < 0 or v0 < 0 or u1 > size[0] or v1 > size[1]:
                continue  # such faces repeat the texture; no mob shows them
            self.faces.append((name, (int(u0), int(v0), int(u1 - u0), int(v1 - v0), c, U, V, n)))


class Bone(Part):
    def __init__(self, model, path, spec, parent):
        super().__init__(model, path or 'root', spec['pos'] if path else (0, 0, 0), np.degrees(spec['rot']) if path else (0, 0, 0), spec['scale'] if path else 1, parent)
        self.path, self.hidden = path, 'hidden' in spec
        self.cubes = [HostCube(c, model.size_of_skin) for c in spec.get('cubes', ())]
        self.bones = {n: Bone(model, f'{path}/{n}' if path else n, c, self) for n, c in spec.get('children', {}).items()}


class Zone:
    """The space a bone fills. zone(x, y, z) gives a point: x from -1 (right) to 1 (left), y from 0 (top) to 1 (bottom), z from -1 (front) to 1 (back)."""

    def __init__(self, lo, hi):
        self.lo, self.hi = np.array(lo, float), np.array(hi, float)
        self.w, self.h, self.d = self.hi - self.lo
        self.c = (self.lo + self.hi) / 2

    def __call__(self, x=0, y=.5, z=0):
        return np.array([self.c[0] + x * self.w / 2, self.lo[1] + y * self.h, self.c[2] + z * self.d / 2])


class Body(Model):
    def __init__(self, mob, stage, tint=(255, 255, 255), size=1.0, seed=None):
        self.mob, self.stage, self.name, self.host = mob, stage, f'stage{stage}', None
        self.seed = zlib.crc32(mob.encode()) % 9973 + stage if seed is None else seed
        self.tint, self.size = tint, size
        self.names, self.count, self.noise = set(), 0, Noise(self.seed)
        self.anchors, self.hidden, self.skin, self.skins = {}, set(), None, {}
        self.poses, self.bone_anims, self.host_eyes = {}, {}, ()
        self.layers = skeletons.load()[mob]['models']
        first = self.layers[0]
        self.size_of_skin = np.array(first['size'], float)
        spec = first['root']
        self.base = matrix(spec['pos'], np.degrees(spec['rot']), spec['scale'])  # how the game scales the whole mob
        self.base_scale = spec['scale'][0]
        self.trunk = Bone(self, '', spec, None)
        self.roots = {'root': self.trunk}
        self.bones = {}

        def walk(b):
            self.bones[b.path] = b
            for c in b.bones.values():
                walk(c)
        walk(self.trunk)

    def find(self, name):
        if name in self.bones:
            return self.bones[name]
        hits = [b for p, b in self.bones.items() if p.endswith('/' + name)]
        if len(hits) != 1:
            raise KeyError(f'{self.mob}: bone {name}, there are {list(self.bones)}')
        return hits[0]

    def on(self, bone=''):
        b = self.find(bone)
        if b.path not in self.anchors:
            R = np.linalg.inv(b.world())
            s = np.cbrt(np.linalg.det(R[:3, :3]))
            self.anchors[b.path] = b.child('on_' + (b.path or 'root'), R[:3, 3], to_euler(R[:3, :3] / s), s)
        return self.anchors[b.path]

    def zone(self, *bones, deep=False):
        pts = []

        def walk(b):
            M = b.world()
            for c in b.cubes:
                pts.extend(M[:3, :3] @ p + M[:3, 3] for p in c.points)
            if deep or not b.cubes:
                for k in b.bones.values():
                    if not k.hidden:
                        walk(k)
        for n in bones:
            walk(self.find(n))
        return Zone(np.min(pts, 0), np.max(pts, 0))

    def pose(self, bone, move=(0, 0, 0), turn=(0, 0, 0), scale=1):
        super().pose(self.find(bone).path, move, turn, scale)
        return self

    def hide(self, *bones):
        def walk(b):
            self.hidden.add(b.path)
            for c in b.bones.values():
                walk(c)
        for n in bones:
            walk(self.find(n))
        return self

    def hide_layer(self, model, *bones):
        """Hides bones of one of the models drawn over the first, such as the wool of a sheep."""
        for n in bones:
            self.hidden.add(f'{model}:{self.find(n).path}')
        return self

    def anim(self, bone, *a):
        return super().anim(self.find(bone).path, *a)

    def posed(self, part):
        pos, rot, scale = part.pos, part.rot, part.scale
        if isinstance(part, Bone) and part.path in self.poses:
            m, t, s = self.poses[part.path]
            pos, rot, scale = tuple(np.add(pos, m)), tuple(np.add(rot, t)), tuple(np.multiply(scale, s))
        return pos, rot, scale

    def anims_of(self, part):
        return part.anims + (self.bone_anims.get(part.path, []) if isinstance(part, Bone) else [])


def layer_bones(model, spec):
    """(path, cubes) of a second model the game draws over the first, such as wool."""
    def walk(s, path):
        yield path, s
        for n, c in s.get('children', {}).items():
            yield from walk(c, f'{path}/{n}' if path else n)
    return list(walk(spec['root'], ''))


def bake(m):
    bake_growth(m)
    m.overlays, m.skin_of, known = [], {}, []
    for layer in m.layers:
        size = tuple(layer['size'])
        cubes = [(p, HostCube(c, np.array(size, float))) for p, s in layer_bones(m, layer) for c in s.get('cubes', ())]
        layout = (size, tuple((p, n, f[:4]) for p, c in cubes for n, f in c.faces))
        for i, (other, o) in enumerate(known):
            if other == layout:
                m.skin_of[layer['texture']] = i
                break
        else:
            m.skin_of[layer['texture']] = len(known)
            W, H = size
            over, glow, done = np.zeros((H, W, 4), np.uint8), np.zeros((H, W, 4), np.uint8), np.zeros((H, W), bool)
            skin = m.skins.get(len(known), m.skin)
            for path, cube in cubes:
                bone = m.bones.get(path)
                if bone is None or skin is None:
                    continue
                M = bone.world()
                for name, (u, v, w, h, c, U, V, N) in cube.faces:
                    todo = ~done[v:v + h, u:u + w]  # both legs often share their texture
                    if not todo.any():
                        continue
                    f = Face(m, cube, name, M, (u, v, w, h, c, U, V, N))
                    f.bone, f.uv = path, (u, v)
                    skin(f)
                    over[v:v + h, u:u + w][todo] = f.rgba[todo]
                    glow[v:v + h, u:u + w][todo] = f.glow[todo]
                    done[v:v + h, u:u + w] = True
            known.append((layout, None))
            m.overlays.append((over, glow))
    return m


def export(m, assets):
    folder = os.path.join('taken', m.mob)
    out = {'texture_size': list(m.tex_size), 'tint': list(m.tint), 'size': m.size}
    if m.hidden:
        out['hide'] = sorted(m.hidden)
    if m.poses:
        out['pose'] = {p: r4(mv) + r4(np.radians(t)) + r4(s) for p, (mv, t, s) in m.poses.items()}
    anim = {}
    for p in m.bone_anims:
        anim[p] = dump_part(m, m.bones[p], anims_only=True)
    if anim:
        out['anim'] = anim
    out['grow'] = {p: dump_part(m, a) for p, a in m.anchors.items()}
    if len(m.overlays) > 1:
        out['skins'] = {t: i for t, i in m.skin_of.items() if i}
    write_json(out, os.path.join(assets, 'mob_models', folder), m.name)
    tdir = os.path.join(assets, 'textures', 'entity', folder)
    os.makedirs(tdir, exist_ok=True)
    files = {'growth': m.growth, 'growth_glow': m.growth_glow}
    for i, (over, glow) in enumerate(m.overlays):
        files[f'overlay{i or ""}'], files[f'overlay{i or ""}_glow'] = over, glow
    for k, a in files.items():
        save_png(a, os.path.join(tdir, f'{m.name}_{k}.png'))
    return sum(len(p.boxes) for p in m.all_parts())
