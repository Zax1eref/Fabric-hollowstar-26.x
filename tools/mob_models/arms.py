"""What parasites shoot, and what breaks out of the ground. The middle of a shot is at (0, 24, 0) and it flies along -z.
Things from the ground stand on (0, 24, 0) and are made for a radius of about one block."""
from anatomy import *  # noqa: F401,F403
from anatomy import V, ball, ring, star, unit
from flesh import *  # noqa: F401,F403
from rig import Model
from voxel import Mat

ARMS = {}
FIRE_ = Mat('#a32203 #e2520a #ff8f1c #ffd257 #fff6c8', glow=15, base=.6)
ICE_ = Mat('#1c262e #33434e #566a74 #7f949b #aebdc0 #d5dedd', base=.5, noise=.26)
FROST_ = Mat('#7f949b #a9b9bc #cfd8d6 #eef0ea', base=.6, noise=.2)
CLOT_ = Mat('#1d0408 #3d080f #640d17 #8b1620 #b0282c', base=.5, noise=.26)
PALE_ = Mat('#4b3a44 #7b6570 #a8929a #cbb8bb #e2d4d2 #f2e9e4', base=.6, noise=.14)
RUST_ = Mat('#1a100d #35201a #57331f #7a4a2a #8f8178 #b5aaa2', base=.45, noise=.3)
EMBER_ = Mat('#4a0606 #8f0f0c #d4281a #ff6a3c', glow=8, base=.55)
AU_ = Mat('#5e3806 #a06a10 #dca222 #ffd34a #fff0a0 #fffbe0', base=.55, noise=.16)
STEEL_ = Mat('#23262e #3d434f #626b79 #8f99a6 #bcc5cd #eef4f5', noise=.08, base=.55)
SOOT_ = Mat('#050407 #0c0a10 #17131d #241e2c #3a3144', base=.45, noise=.25)
SULFUR_ = Mat('#4b4208 #7d6f10 #b8a51c #e6d437 #fbf39a', base=.55, noise=.22)
GAS_ = Mat('#8c9a10 #c8d820 #f0ff70', glow=11, base=.6)
CLOTH_ = Mat('#8d8078 #b3a79c #cfc6bb #e4ddd2 #f3eee6 #fbf8f2', base=.62, noise=.24)
CAP_ = Mat('#4d0a10 #7d1218 #a81c1f #cc2a2a #e2493f #f2e9e0', base=.5, noise=.2)
TEAR_ = Mat('#5f8f0c #a3cf22 #dcff6a #faffd0', glow=11, base=.55)
PEARL_ = Mat('#4a2c58 #76508a #a47cb4 #cda9d6 #ecd6f0', base=.55, noise=.14)
BARK_ = Mat('#120d10 #1f171b #30252a #45383c #5e4f52 #7b6b6c', base=.45, noise=.24)
RESIN_ = Mat('#a83c04 #ee7a12 #ffb84a #ffe9a8', glow=13, base=.6)
STONE_ = Mat('#17151b #28252d #3b3742 #524d59 #6d6774 #8b8592', base=.5, noise=.24)
LIME_ = Mat('#1f3a0c #35621a #559a28 #7fce3e #b8f07a', base=.5, noise=.2)
SAND_ = Mat('#5a4a30 #83703f #ab9558 #cdb878 #e6d6a0', base=.5, noise=.24)
EGG_ = Mat('#8a7a6a #b8a68e #dccbae #f0e4cc #fbf5e6', base=.6, noise=.16)


def arm(name, seed):
    def reg(fn):
        def make():
            m = Model('stage1', seed=seed)
            fn(m, m.root('core', (0, 24, 0)))
            return m
        ARMS.setdefault(name, []).append(make)
        return fn
    return reg


def crystal(b, at, to, l, w, mat, tip=None, glow=None):
    """A long shard with a point."""
    q = b.child('shard', at, look(unit(V(*to))))
    a, c = max(1, int(round(w))), max(1, int(round(l * .68)))
    q.box(-a / 2, -a / 2, -c, a, a, c, solid(mat))
    e = max(1, int(round(w * .55)))
    d = max(1, int(round(l * .36)))
    q.box(-e / 2, -e / 2, -c - d + .3, e, e, d, solid(tip or mat, .1))
    if glow and w >= 2:
        q.child('light', (0, 0, -c * .5), (0, 0, 45)).mid(max(1, int(w * .7)), max(1, int(w * .7)), max(1, int(c * .8)), core(glow))
    return q


# ================================================================ shots
@arm('shot_spine', 201)
def spine(m, b):
    spike(b, (0, 0, 4), (0, 0, -1), 13, 2, 0, 3, .2)
    b.child('root', (0, 0, 4)).mid(3, 3, 3, flesh())
    for i in range(3):
        a = i * 2 * PI / 3
        spike(b, (np.sin(a) * .7, np.cos(a) * .7, 1.5), (np.sin(a), np.cos(a), .8), 3, 1)


@arm('shot_rib', 202)
def rib_(m, b):
    limb(b, 'rib', [(0, 1.6, 6), (0, 0, 2), (0, -.4, -3), (0, .6, -8)], [1.6, 1.5, 1.1], bones(.25))
    spike(b, (0, .5, -7.4), (0, .15, -1), 4, 1.3)
    for x in SIDES:
        limb(b, 'splinter', [(0, 1, 4.4), (x * 1.8, 1.4, 6.6)], [.8], bones(.3))
    b.child('knob', (0, 1.8, 6.4)).mid(2, 2, 2, flesh(necro=.6))


@arm('shot_tooth', 226)
def tooth(m, b):
    b.child('crown', (0, 0, -1)).mid(3, 3, 3, bone(.5, 1, .1)).box(-1.5, -1.5, -2.5, 1, 1, 1, bone(.8, 1, 0)).box(.5, .5, -2.5, 1, 1, 1, bone(.8, 1, 0))
    for x in SIDES:  # with the roots it had in the jaw
        spike(b, (x * .9, 0, .4), (x * .25, .1, 1), 5, 1.4, 0, 2, .7)


@arm('shot_ice', 203)
def ice(m, b):
    """Dirty ice, frozen round a finger."""
    b.spin('z', .25)
    crystal(b, (0, 0, 3), (0, 0, -1), 11, 3, ICE_, FROST_)
    limb(b, 'finger', [(0, 0, 6), (.6, -.4, 2), (.2, .5, -3)], [2, 1.7], solid(PALE_))
    b.child('clot', (0, 0, 2)).mid(4, 4, 2, solid(CLOT_))
    for i in range(5):
        a = i * 2 * PI / 5
        crystal(b, (np.sin(a) * .8, np.cos(a) * .8, 2 - i % 2), (np.sin(a), np.cos(a), .6 + .3 * (i % 2)), 5, 1.4, ICE_, FROST_)


@arm('shot_spore', 204)
def spore(m, b):
    q = b.child('ball').spin('x', .12)
    ball(q, (0, 0, 0), 4, flesh(base=CAP_, glow=.03, necro=.1))
    for i in range(9):
        y = 1 - 2 * (i + .5) / 9
        s = np.sqrt(1 - y * y)
        v = V(np.cos(i * 2.4) * s, y, np.sin(i * 2.4) * s)
        q.child('wart', v * 3.7, look(v)).box(-1, -1, -1, 2, 2, 2, sac(TEAL, NECRO, 2.5))
    for i in range(3):
        tentacle(b, (0, 0, 3), (np.sin(i * 2.1), np.cos(i * 2.1), 1.6), 3, 3, 1, .5, (14, 0), 18, i)


@arm('shot_venom', 205)
def venom(m, b):
    b.anim('pulse', 'x', .12, .6)
    b.mid(4, 4, 5, core(VENOM)).child('skin', (0, 0, .4)).mid(5, 5, 5, sac(VENOM, NECRO, 3))
    for i, (x, y) in enumerate(((1, 0), (-1, .6), (.2, -1))):
        q = b.child('drop', (x * 1.4, y * 1.4, 4 + i)).anim('sway', 'px', .5, .5, i)
        q.mid(2 - i % 2, 2 - i % 2, 3, core(VENOM))


@arm('shot_web', 206)
def web(m, b):
    q = b.child('ball').spin('z', .2)
    for i, r in enumerate(((0, 0, 0), (40, 30, 0), (10, 60, 45))):
        q.child('knot', (0, 0, 0), r).mid(5 - i % 2, 5 - i % 2, 5, solid(CLOTH_))
    for i in range(7):
        a = i * 2 * PI / 7
        limb(q, 'thread', [(np.sin(a) * 2, np.cos(a) * 2, 0), (np.sin(a) * 5, np.cos(a) * 5, 2 - i % 3), (np.sin(a + .4) * 6.6, np.cos(a + .4) * 6.6, 5)], [.7, .5], solid(CLOTH_, .1), sway=10, phase=i)
    b.child('grub', (0, 0, -2.4)).mid(2, 2, 2, flesh())


@arm('shot_ember', 207)
def ember(m, b):
    q = b.child('rock').spin('x', .2)
    q.mid(4, 4, 4, solid(SOOT_)).child('rock', (0, 0, 0), (45, 30, 0)).mid(4, 4, 4, core(FIRE_))
    q.child('rock', (0, 0, 0), (20, 60, 45)).mid(3, 5, 3, core(FIRE_))
    for i in range(3):
        b.child('flame', (0, 0, 3 + 1.6 * i)).anim('pulse', 'x', .2, .8, i).mid(3 - i, 3 - i, 2, core(FIRE_))


@arm('shot_gold', 208)
def gold(m, b):
    b.spin('z', .6)
    b.child('nugget').mid(2, 2, 4, solid(AU_)).child('nugget', (0, 0, -1), (20, 30, 40)).mid(2, 2, 3, solid(AU_, .1))
    spike(b, (0, 0, -1.6), (0, 0, -1), 3, 1.4)


@arm('shot_axe', 209)
def axe(m, b):
    q = b.child('axe').spin('x', .9)
    limb(q, 'handle', [(0, 9, 0), (0, 0, .6), (0, -8, 0)], [1.6, 1.5], bones(.3))
    for z in SIDES:
        h = q.child('blade', (0, -5, z * 1), (0, 0 if z < 0 else 180, 0))
        h.box(-.5, -3, -3, 1, 6, 3, solid(AU_))
        h.box(-.5, -4.5, -5.6, 1, 9, 3, solid(AU_, .1), (-.1, 0, 0))
        h.box(-.5, -5.5, -7, 1, 11, 2, bone(.3, 1, .4), (-.25, 0, 0))
    q.child('knot', (0, -5, 0)).mid(3, 4, 3, flesh())
    eye(q, (1.4, -5, 0), (1, 0, 0), 2)


@arm('shot_bolt', 210)
def bolt(m, b):
    limb(b, 'shaft', [(0, 0, 12), (0, 0, 0), (0, 0, -9)], [1.8, 1.6], bones(.3))
    b.child('head', (0, 0, -9)).box(-1.5, -1.5, -4, 3, 3, 4, solid(STEEL_)).box(-1, -1, -8, 2, 2, 4, solid(STEEL_, .1)).box(-.5, -.5, -11, 1, 1, 3, solid(STEEL_, .2))
    for i in range(4):
        a = i * PI / 2 + PI / 4
        s, c = np.sin(a), np.cos(a)
        limb(b, 'hook', [(s, c, -11), (s * 3.4, c * 3.4, -8.4), (s * 4.4, c * 4.4, -5)], [1.2, .8], solid(STEEL_))
        q = b.child('vane', (0, 0, 8), (0, 0, np.degrees(a)))
        q.box(0, 1, 0, 0, 3, 6, membrane(FLESH, .25))
    ball(b, (0, 0, 4), 1.8, flesh())


@arm('shot_egg', 211)
def egg(m, b):
    q = b.child('egg').spin('x', .25)
    q.mid(5, 5, 6, solid(EGG_)).mid(4, 6, 5, solid(EGG_)).mid(4, 4, 8, solid(EGG_, .08))
    q.child('window', (0, -2.7, 0)).mid(3, 1, 3, sac(AMBER, NECRO, 2.4))
    q.child('window', (2.6, .4, 1)).mid(1, 3, 3, sac(AMBER, NECRO, 2.4))
    tentacle(q, (0, 0, 3.4), (.3, .2, 1), 3, 2, 1, .5, (16, 0), 20)


@arm('shot_larva', 212)
def larva_(m, b):
    fl = flesh(base=LARVA, vein=.05, necro=.55, glow=.02)
    q = b.child('coil').spin('x', .3)
    for i in range(6):
        a = i * 2 * PI / 7
        p = q.child('segment', (0, np.cos(a) * 3, np.sin(a) * 3), (np.degrees(-a), 0, 0))
        p.mid(4 - i // 2, 3, 3, fl)
        spike(p, (0, 1.6, 0), (0, 1, 0), 2, .9)
    for x in SIDES:
        eye(q, (x * 1.6, 3.4, -1.8), (x, .5, -.4), 1, lid=False)


@arm('shot_soot', 213)
def soot(m, b):
    """A black wing bone with an edge of teeth."""
    limb(b, 'spine', [(0, 9, 4), (0, 4.6, .6), (0, 0, -1), (0, -4.6, .6), (0, -9, 4)], [1.2, 1.9, 1.9, 1.2], solid(SOOT_))
    for i, y in enumerate((-8, -5.4, -2.7, 0, 2.7, 5.4, 8)):
        spike(b, (0, y, abs(y) * .4 - 1), (0, y * .06, -1), 4.6 - abs(y) * .25, 1.5, blood=.5)
    for i in range(7):
        y = (i - 3) * 2.6
        b.child('rag', (0, y, abs(y) * .4)).anim('sway', 'px', .7, .4, i).box(-.5, -1.5, 0, 0, 3, 7 - i % 3, membrane(SOOT_, .4))
    b.child('clot', (0, 0, 0)).mid(3, 5, 3, solid(CLOT_))


@arm('shot_sword', 214)
def sword_(m, b):
    """Rust, and the hand that would not let go."""
    q = b.child('sword', (0, 0, 7), (90, 0, 0))  # along -z
    q.box(-1, -15, -.5, 2, 12, 1, solid(RUST_)).box(-.5, -18, -.5, 1, 3, 1, solid(RUST_, .1), -.05)
    for i in range(3):
        q.child('notch', (1 if i % 2 else -1, -6 - 3 * i, 0), (0, 0, 45)).mid(1, 1, 1, solid(CLOT_))
    q.box(-3, -3.4, -1, 6, 1, 2, solid(RUST_)).box(-.5, -2.4, -.5, 1, 5, 1, bone(.2, 1, .4))
    hand_ = q.child('fist', (0, -.4, 0))
    hand_.mid(3, 3, 3, solid(PALE_))
    for i in range(3):
        hand_.child('finger', (-.2, -1 + i, -1.8)).mid(3, 1, 1, solid(PALE_, .08))
    limb(hand_, 'wrist', [(0, .6, .6), (.6, 3.4, 1), (0, 5.4, 2)], [2, 1.8], lambda k, n: solid(PALE_) if k < n - 1 else solid(CLOT_))


@arm('shot_shell', 215)
def shell_(m, b):
    """Two shells, and a mouth between them."""
    q = b.child('shell').spin('y', .2).spin('x', .13)
    for i in range(4):
        p = q.child('half', (0, 0, 0), (0, i * 45, 0))
        p.box(-3, -3.5, -3, 6, 2, 6, solid(PEARL_), -.15 * i).box(-3, 1.5, -3, 6, 2, 6, solid(PEARL_), -.15 * i)
    q.mid(4, 3, 4, flesh())
    for i in range(8):
        a = i * PI / 4
        for y in SIDES:
            spike(q, (np.sin(a) * 2.7, y * 1.6, np.cos(a) * 2.7), (np.sin(a) * .5, -y, np.cos(a) * .5), 2, 1)
    tentacle(q, (0, 0, -2), (.2, .1, -1), 4, 2, 1.4, .6, (14, 0), 24, skin=solid(GUM))


@arm('shot_star', 216)
def star_(m, b):
    """A stone from the sky with something inside that looks back."""
    q = b.child('star').spin('y', .16).spin('z', .11)
    ball(q, (0, 0, 0), 3.4, solid(STONE_))
    for i in range(8):
        v = unit(V((-1) ** i, (-1) ** (i // 2), (-1) ** (i // 4)))
        crystal(q, v * 1.8, v, 5 + i % 3, 2.4, STONE_, SOOT_)
        q.child('wound', unit(v * V(1, .2, 1)) * 3.4, (0, 45 * i, 45)).mid(2, 2, 2, core(EMBER_) if i % 2 else solid(CLOT_))
    for d in ((0, 0, -1), (1, .2, .3), (-.6, -.4, 1)):
        eye(q, unit(V(*d)) * 3.6, d, 3)
    for i in range(3):
        tentacle(b, (0, 0, 3), (np.sin(i * 2.1), np.cos(i * 2.1), 1.8), 4, 3, 1.4, .5, (14, 0), 22, i)


@arm('shot_sting', 217)
def sting(m, b):
    spike(b, (0, 0, 1), (0, 0, -1), 6, 1.3, 0, 2, .1)
    b.child('sac', (0, 0, 2)).anim('pulse', 'x', .15, .9).mid(2, 2, 3, core(VENOM))
    for x in SIDES:
        b.child('wing', (0, -.6, 1), (0, 0, x * 25)).anim('sway', 'z', x * 30, 2.6).box(0 if x > 0 else -4, 0, -1, 4, 0, 3, membrane(CLOTH_, .2))


@arm('shot_meat', 218)
def meat(m, b):
    q = b.child('meat').spin('x', .2)
    ball(q, (0, 0, 0), 3.6, flesh(base=ROT, vein=.1, necro=.4))
    limb(q, 'bone', [(0, 0, 0), (0, -4, 2), (0, -8, 3)], [1.6, 1.3], bones(.4))
    for x in SIDES:
        q.child('knob', (x * .8, -8.4, 3)).mid(2, 2, 2, bone(.4, .9, .2))
    eye(q, (2.8, 1, -1), (1, .2, -.4), 2)


@arm('shot_gas', 219)
def gas(m, b):
    q = b.child('sun').spin('y', .12)
    ball(q, (0, 0, 0), 3.4, solid(SULFUR_), 11, 3, 1.2)
    for i in range(4):
        q.child('vent', (np.sin(i * PI / 2) * 3.1, 0, np.cos(i * PI / 2) * 3.1)).mid(2, 2, 2, core(GAS_))


@arm('shot_powder', 220)
def powder(m, b):
    b.anim('pulse', 'x', .1, .7)
    ball(b, (0, 0, 0), 3.4, flesh(base=LIME_, vein=.1, necro=.3))
    b.child('fuse', (0, -3.4, 0)).mid(2, 2, 2, core(FIRE_))
    for i in range(4):
        a = i * PI / 2 + .6
        limb(b, 'strap', [(np.sin(a) * 2.6, -2.4, np.cos(a) * 2.6), (np.sin(a) * 4, .4, np.cos(a) * 4), (np.sin(a) * 5, 4, np.cos(a) * 5)], [1.2, .8], flesh(necro=.6))


@arm('shot_tear', 221)
def tear(m, b):
    b.mid(3, 3, 4, core(TEAR_)).child('tail', (0, 0, 3)).mid(2, 2, 3, core(TEAR_)).child('tail', (0, 0, 2.4)).mid(1, 1, 3, core(TEAR_))


@arm('shot_skull', 222)
def skull(m, b):
    b.anim('sway', 'z', 9, .3)
    b.box(-3, -4, -3, 6, 5, 6, solid(SOOT_)).box(-2, 1, -3, 4, 2, 4, solid(SOOT_, .08))
    for x in SIDES:
        b.child('socket', (x * 1.5, -1.4, -3)).box(-1, -.8, -.2, 2, 2, 1, core(EMBER_))
        horn(b, (x * 2.6, -3.4, -.4), (x, -.6, .3), 5, 1.6, 20, 3)
    fang_row(b, (0, 1.8, -3.1), (0, 0, 0), 4, 2, 1)
    for i in range(3):
        b.child('smoke', ((i - 1) * 1.8, -1 + i % 2, 3)).anim('sway', 'px', .6, .5, i).box(-1, -1, 0, 2, 2, 5, membrane(SOOT_, .3))


@arm('shot_scale', 223)
def scale(m, b):
    q = b.child('shard').spin('y', .7)
    q.box(-3, -.5, -4, 6, 1, 6, solid(PEARL_)).box(-2, -.5, -7, 4, 1, 3, solid(PEARL_, .1), -.05).box(-1, -.5, -9, 2, 1, 2, solid(PEARL_, .18), -.1)
    q.child('rot', (0, -.7, 0)).mid(4, 1, 4, flesh(base=ROT))


PLANK_ = Mat('#2a1a10 #452c1a #644227 #835a36 #a2764c #bd9468', base=.5, noise=.2)


@arm('shot_pearl', 224)
def pearl(m, b):
    """Somebody who was swallowed long ago. The clam laid one skin after the other round them, and the last one has cracked."""
    q = b.child('pearl').spin('x', -.13).spin('z', .05)

    def nacre(f):
        a, c = f.noise(f.P, 5.5, 1), f.noise(f.P, 5.5, 2)
        f.fill(PEARL_, bias=.16 + .12 * np.sin(f.P[..., 1] * .9 + 2 * a))
        f.fill(PALE_, a > .45, .1)
        crack = np.minimum(np.abs(a), np.abs(c + .1))
        f.fill(CLOT_, crack < .05)
        f.fill(SOOT_, crack < .02)
    ball(q, (0, 0, 0), 6.2, nacre)
    # the face pushed through on one side, a hand on the other
    f_ = q.child('head', (0, -.6, -5.6), (6, 0, 8))
    f_.box(-2.5, -3, -1.5, 5, 5, 3, solid(PALE_)).box(-2, 2, -1, 4, 1, 2, solid(PALE_, -.12))
    for x in SIDES:
        f_.child('socket', (x * 1.2, -.9, -1.5)).box(-.5, -.6, -.15, 1, 1, 1, solid(SOOT_))
    f_.child('mouth', (0, 1.2, -1.5)).box(-1, -.6, -.15, 2, 2, 1, solid(SOOT_))
    parts = limb(q, 'arm', [(3.4, 1.4, 3.6), (6.4, -.6, 6.0), (6.6, -5.0, 6.8)], [2, 1.6], lambda k, n: solid(PALE_), joint=solid(CLOT_), sway=5, speed=.21)
    for i in range(4):
        parts[-1].child('finger', ((i - 1.5) * .8, 4.0, 0), (14, 0, (1.5 - i) * 12)).anim('sway', 'x', 12, .3, i).box(-.5, 0, -.5, 1, 3, 1, solid(PALE_, .06))
    for i in range(3):
        a = 2.1 * i + .5
        tentacle(q, (np.sin(a) * 4.6, 4, np.cos(a) * 3), (np.sin(a) * .7, 1, np.cos(a) * .5), 4, 2, 1.5, .7, (12, 0), 16, i, solid(CLOT_), speed=.16)


@arm('shot_timber', 225)
def timber(m, b):
    """What stood in the house: planks, half a chair and a door hinge, tied together with what ran through the walls."""
    q = b.child('timber').spin('x', .19).spin('y', .04)
    wood = lambda k: (lambda f: (f.fill(PLANK_, bias=.10 * np.sin((f.P[..., 0] + f.P[..., 2]) * 2.3 + k) + (-.12 if k % 2 else .02)), f.fill(SOOT_, f.noise(f.P, 3, k) > .74)))
    for i, (at, rot, w, h, d) in enumerate((((0, 0, 0), (0, 0, 4), 4, 19, 2), ((1.6, -1, 1.6), (12, 20, -22), 3, 15, 1), ((-1.8, 1, -1.2), (-10, -30, 26), 3, 14, 1), ((.4, 2, -2.0), (24, 10, 62), 2, 12, 2))):
        p = q.child('plank', at, rot)
        p.mid(w, h, d, wood(i))
        for y in SIDES:  # snapped, not sawn
            for k in range(w):
                p.child('splinter', (k - w / 2 + .5, y * h / 2, 0)).box(-.5, 0 if y > 0 else -1 - (k * 3 + i) % 3, -.5, 1, 1 + (k * 3 + i) % 3, 1, wood(i + 4))
    for i, (x, y, z) in enumerate(((1.4, -6.5, -1.3), (-1.2, 5.8, 1.3), (2.2, 3.5, 2.2))):
        q.child('nail', (x, y, z), (70 if z < 0 else -70, 0, 12 * i)).box(-.5, -3, -.5, 1, 3, 1, solid(RUST_))
    chair = q.child('chair', (-3, -4, 3), (40, 30, 0))
    chair.mid(6, 1, 6, wood(6))
    for x in SIDES:
        chair.child('leg', (x * 2.4, .5, -2.4), (6, 0, x * -5)).box(-.5, 0, -.5, 1, 6 if x > 0 else 3, 1, wood(7))
    for i in range(4):  # sinews wound round all of it
        limb(q, 'sinew', [(np.sin(a) * 3.4, -7 + 4.2 * i + 1.1 * j, np.cos(a) * 3.2) for j, a in enumerate(np.linspace(i, i + 4.4, 5))], [1.3, 1.2, 1.1, 1.0], solid(CLOT_) if i % 2 else flesh(necro=.3))
    eye(q, (.4, -2, -3.0), (.1, 0, -1), 3)


# ================================================================ out of the ground
def crown(b, n, r, seed, make):
    """`make(at, out, size, i)` for one in the middle and a ring of smaller ones that lean outwards."""
    rng = np.random.default_rng(seed)
    make(V(0, 1, 0), V(.06, -1, -.08), 1.0, 0)
    for i in range(n):
        a = i * 2 * PI / n + rng.uniform(-.25, .25)
        o = V(np.sin(a), 0, np.cos(a))
        k = rng.uniform(.55, .8)
        make(o * r * rng.uniform(.75, 1.1) + V(0, 1, 0), unit(o * .5 + V(0, -1, 0)), k, i + 1)


@arm('blight_mine', 231)
def mine(m, b):
    b.anim('pulse', 'x', .05, .2)
    limb(b, 'stem', [(0, 0, 0), (.4, -3, 0), (0, -6, 0)], [3.4, 2.8], flesh(base=CLOTH_, vein=.06))
    cap = b.child('cap', (0, -6, 0), (4, 0, 3)).anim('sway', 'x', 4, .1)
    cap.box(-5, -2, -5, 10, 2, 10, solid(CAP_)).box(-4, -4, -4, 8, 2, 8, solid(CAP_)).box(-2.5, -5, -2.5, 5, 1, 5, solid(CAP_, .08))
    for i in range(6):
        a = i * 2.4
        cap.child('wart', (np.sin(a) * 3, -3.8 + i % 2 * .4, np.cos(a) * 3)).mid(2, 2, 2, core(TEAL))
    for i in range(6):
        a = i * PI / 3
        limb(b, 'root', [(np.sin(a), -.6, np.cos(a)), (np.sin(a) * 4, -.8, np.cos(a) * 4), (np.sin(a + .3) * 8, .2, np.cos(a + .3) * 8)], [1.4, 1], flesh())
    for i in range(3):
        a = i * 2.1 + 1
        s = b.child('small', (np.sin(a) * 5.5, 0, np.cos(a) * 5.5))
        s.box(-.5, -3, -.5, 1, 3, 1, solid(CLOTH_)).box(-1.5, -4, -1.5, 3, 1, 3, solid(CAP_))


@arm('blight_charge', 232)
def charge(m, b):
    b.anim('pulse', 'x', .14, .9)
    ball(b, (0, -4, 0), 4.6, flesh(base=LIME_, vein=.12, necro=.3))
    b.child('fuse', (0, -9, 0)).anim('pulse', 'x', .3, 1.3).mid(3, 3, 3, core(FIRE_))
    for i in range(6):
        a = i * PI / 3
        limb(b, 'strap', [(np.sin(a) * 3, -6, np.cos(a) * 3), (np.sin(a) * 5.4, -2, np.cos(a) * 5.4), (np.sin(a) * 9, .2, np.cos(a) * 9)], [1.6, 1], flesh(necro=.6))
        b.child('blister', (np.sin(a + .5) * 4.2, -4 - i % 2 * 2, np.cos(a + .5) * 4.2)).mid(2, 2, 2, core(FIRE_))


@arm('blight_bone', 233)
def bone_(m, b):
    crown(b, 8, 9, 3, lambda at, to, k, i: horn(b, at, to, int(26 * k), 5 * k, 5, 4))
    crown(b, 6, 6, 4, lambda at, to, k, i: tumour(b, at, 3 * k + 1, pulse=0, seed=i, squash=.6))


@arm('blight_ice', 234)
def ice_(m, b):
    """Somebody has been in there for a long time."""
    crown(b, 9, 9, 5, lambda at, to, k, i: crystal(b, at, to, 28 * k, 6 * k, ICE_, FROST_))
    crown(b, 7, 12, 6, lambda at, to, k, i: i and crystal(b, at, to, 11 * k, 3 * k, ICE_, FROST_))
    for i in range(3):
        a = i * 2.1 + .4
        o = V(np.sin(a), 0, np.cos(a))
        wail(b, o * 5.4 + V(0, -9 - 3 * i, 0), o + V(0, -.25, 0), 5.5 - i, solid(PALE_), i)
        limb(b, 'arm', [o * 5 + V(0, -5, 0), o * 9 + V(0, -10, 0), o * 11 + V(0, -16, 0)], [2.4, 1.8], solid(PALE_))
        for j in (-1, 0, 1):
            spike(b, o * 11 + V(0, -16, 0), unit(o * .4 + V(np.cos(a) * j * .5, -1, -np.sin(a) * j * .5)), 4, 1)


@arm('blight_root', 235)
def root(m, b):
    bark = flesh(base=BARK_, vein=0, necro=.35)
    for i in range(7):
        a = i * 2 * PI / 7
        o = lambda r, h, t=0.0: (np.sin(a + t) * r, -h, np.cos(a + t) * r)  # noqa: E731
        limb(b, 'root', [o(12, -1), o(11, 8, .15), o(7, 17, .4), o(2.5, 24, .7), o(1.5, 29, 1.6)], [4.4, 3.6, 2.6, 1.6], bark, sway=1.5, phase=i)
        limb(b, 'twig', [o(10.6, 9, .15), o(14, 14, .3), o(13, 18, .5)], [1.6, 1], bark)
        spike(b, o(9, 13, .3), o(1, .4, .3), 4, 1.4)
        if i % 2:
            b.child('resin', o(8.6, 14, .34)).anim('pulse', 'x', .15, .2, i).mid(3, 3, 3, core(RESIN_))
    limb(b, 'root', [(0, 1, 0), (1, -9, 1), (-1, -18, 0), (0, -26, 1)], [5, 4, 2.6], bark)


@arm('blight_hand', 236)
def hand(m, b):
    fl = flesh(vein=.12, necro=.35)
    limb(b, 'arm', [(0, 2, 2), (0, -8, 3), (0, -15, 1)], [6, 5], fl, sway=2)
    p = b.child('palm', (0, -17, 0), (18, 0, 0))
    p.box(-5, -5, -2, 10, 9, 5, fl)
    eye(p, (0, -1, -2.2), (0, 0, -1), 4)
    for i, x in enumerate((-4.2, -1.4, 1.4, 4.2)):
        limb(p, 'finger', [(x, -4.6, .4), (x * 1.35, -10, -.6), (x * 1.3, -13.5, -4.6), (x * 1.1, -13, -9)], [2.4, 2, 1.5], lambda k, n: fl if k < 2 else bone(0, 1, .2), hinge=[('sway', 'x', 9, .3, i * .6)])
    limb(p, 'thumb', [(5, 0, 0), (9.4, -3, -2), (9, -5.4, -7)], [2.4, 1.8], lambda k, n: fl if k < 1 else bone(0, 1, .2), hinge=[('sway', 'y', 9, .3)])
    for i in range(6):
        a = i * PI / 3
        spike(b, (np.sin(a) * 6, 1, np.cos(a) * 6), (np.sin(a) * .8, -1, np.cos(a) * .8), 6, 2)


@arm('blight_stone', 237)
def stone(m, b):
    rng = np.random.default_rng(8)

    def rock(at, to, k, i):
        q = crystal(b, at, to, 24 * k, 8 * k, STONE_)
        if i % 2 == 0:
            q.child('vein', (0, 0, -6 * k), (0, 0, 45)).mid(int(6 * k) + 1, int(6 * k) + 1, 3, flesh())
            spike(q, (0, -3 * k, -8 * k), (0, -1, -.3), 5, 1.6)
    crown(b, 7, 10, 9, rock)
    for i in range(8):
        a = rng.uniform(0, 6.3)
        r = rng.uniform(9, 15)
        s = int(rng.uniform(2, 5))
        b.child('rubble', (np.sin(a) * r, -s * .3, np.cos(a) * r), rng.uniform(-40, 40, 3)).mid(s, s, s, solid(STONE_))


@arm('blight_coral', 238)
def coral(m, b):
    """Stalks that end in mouths."""
    rng = np.random.default_rng(12)
    for i in range(7):
        a = i * 2 * PI / 6
        o = V(np.sin(a), 0, np.cos(a)) if i else V(0, 0, 0)
        r, h = (0, 21) if i == 0 else (6 + i % 2 * 2, 11 + i % 3 * 3)
        top = o * (r + 5) + V(0, -h, 0) + rng.uniform(-1, 1, 3)
        limb(b, 'stalk', [o * r + V(0, 1, 0), o * (r + 1) + V(0, -h * .5, 0), top], [3.6, 2.8], flesh(base=GUM, vein=.12), sway=4, phase=i)
        d = unit(o * .9 + V(0, -1, 0))
        q = b.child('mouth', top, look(d)).anim('sway', 'x', 9, .16, i)
        q.box(-2.5, -2.5, -2, 5, 5, 4, flesh()).box(-1.5, -1.5, -2.2, 3, 3, 1, maw)
        for j in range(8):
            c = j * PI / 4
            spike(q, (np.sin(c) * 2.3, np.cos(c) * 2.3, -1.6), (np.sin(c) * .3, np.cos(c) * .3, -1), 4, 1.2, blood=.4)


@arm('blight_teeth', 239)
def teeth_(m, b):
    """The ground closes its jaw."""
    gum = flesh(base=GUM, vein=.14, necro=.3)
    for i in range(10):
        a = i * 2 * PI / 10
        o = V(np.sin(a), 0, np.cos(a))
        b.child('gum', o * 9 + V(0, -1.5, 0), (0, np.degrees(a), 0)).anim('pulse', 'x', .05, .3, i).mid(6, 5, 5, gum)
        horn(b, o * 9 + V(0, -3, 0), unit(o * -.28 + V(0, -1, 0)), 19 if i % 3 == 0 else 13, 4.4, 9, 4)
    for i in range(6):
        a = i * PI / 3 + .3
        o = V(np.sin(a), 0, np.cos(a))
        horn(b, o * 4.4 + V(0, 0, 0), unit(o * -.1 + V(0, -1, 0)), 10, 3, 6, 3)
    b.child('tongue', (0, -1, 0)).anim('sway', 'x', 6, .2).mid(9, 3, 9, solid(GUM))
    for i in range(4):
        a = i * PI / 2 + .8
        eye(b, (np.sin(a) * 11.6, -3, np.cos(a) * 11.6), (np.sin(a), -.3, np.cos(a)), 3)


@arm('blight_worm', 240)
def worm(m, b):
    skin = flesh(base=SAND_, vein=.05, necro=.45)
    pts = [V(0, 2, 0), V(1, -9, 1), V(-1, -20, 0), V(0, -31, -2)]
    limb(b, 'worm', pts, [15, 14, 13], skin)
    for i in range(5):
        y = -3 - 6 * i
        ring(b, (.5 - i % 2, y, 0), 9.6 - .3 * i, 10, 2.6, chitin(2, .1), (90, 0, 0))
    h = b.child('head', (0, -31, -2), (-6, 0, 0))
    h.box(-6.5, -2, -6.5, 13, 3, 13, skin).child('gullet', (0, -2.2, 0)).box(-5, 0, -5, 10, 1, 10, maw)
    for i in range(10):
        a = i * 2 * PI / 10
        o = V(np.sin(a), 0, np.cos(a))
        claw(h, o * 6 + V(0, -1, 0), unit(o * .55 + V(0, -1, 0)), 9, 2.6, -14)
        spike(h, o * 4.2 + V(0, -2, 0), unit(o * -.3 + V(0, -1, 0)), 4, 1.4)
    for i in range(8):
        a = i * PI / 4 + .3
        b.child('clod', (np.sin(a) * 12, -1, np.cos(a) * 12), (i * 20, i * 33, 0)).mid(4, 3, 4, solid(SAND_))


@arm('blight_wound', 241)
def wound(m, b):
    """A cut in the air. The edges are lips, and something is coming through."""
    q = b.child('cut', (0, -18, 0))
    for i, (w, h) in enumerate(((2, 32), (5, 27), (8, 20), (10, 11))):
        q.child('dark', (0, 0, .1 * i)).mid(w, h, 1, solid(SOOT_, -.4))
    n = 9
    for x in SIDES:
        rim = [V(x * 5.6 * np.cos((k / n - .5) * PI) + x * .6, (k / n - .5) * 34, 0) for k in range(n + 1)]
        for d in (-1.6, 1.6):
            limb(q, 'lip', [p + V(0, 0, d) for p in rim], [2.6] * n, flesh(vein=.14), sway=1.5, phase=x)
        for k in range(1, n):
            for d in SIDES:
                spike(q, rim[k] + V(-x * .6, 0, d * 1.6), (-x, .1, d * .25), 4 + k % 3, 1.5, blood=.5)
        for k in range(3):  # it drips
            limb(q, 'thread', [rim[2 + 3 * k], rim[2 + 3 * k] + V(x * 1.4, 5, .5), rim[2 + 3 * k] + V(x * .8, 10 + 2 * k, 0)], [1.2, .7], solid(CLOT_), sway=6, phase=k)
    eye(q, (0, -6, -1), (0, 0, -1), 5)
    eye(q, (.6, 2, 1), (0, 0, 1), 4)
    for i, (x, y) in enumerate(((-1, -2), (1, 4), (-1, 9), (1, -9))):  # hands on both sides
        z = -1 if i % 2 == 0 else 1
        limb(q, 'arm', [(0, y, 0), (x * 4, y + 1, z * 6), (x * 6.4, y + 5, z * 9)], [2.4, 2], solid(PALE_), sway=7, phase=i)
        for j in (-1, 0, 1, 2):
            limb(q, 'finger', [(x * 6.4, y + 5, z * 9), (x * 7.6 + j, y + 7 + j * .3, z * 11), (x * 7.4 + j * 1.3, y + 10, z * 11.4)], [1.2, .8], solid(PALE_, .06), sway=7, phase=i)
    for i in range(6):
        a = i * PI / 3
        b.child('clot', (np.sin(a) * 6, 0, np.cos(a) * 6)).mid(4, 1, 4, solid(CLOT_))


# ================================================================ out of the sky
def fingers(b, at, n, r, l, mat, spread=1.0):
    """Fingers that stand on the ground round a palm at `at`."""
    for i in range(n):
        a = i * 2 * PI / n
        o = V(np.sin(a), 0, np.cos(a))
        p = V(*at)
        limb(b, 'finger', [p + o * 2, p + o * r * .55 + V(0, -l * .4, 0), p + o * r * .95 + V(0, l * .1, 0), V(0, 0, 0) + o * r * spread], [2.4, 2, 1.5], mat, sway=2, phase=i)
        spike(b, o * r * spread + V(0, -1, 0), unit(o * .5 + V(0, 1, 0)), 4, 1.6, blood=.6)


@arm('blight_limb', 242)
def limb_(m, b):
    """An arm that has no end. It hangs from the sky, and it feels its way over the ground."""
    pale = solid(PALE_)
    fingers(b, (0, -9, 0), 7, 13, 9, pale)
    p = b.child('palm', (0, -9, 0))
    p.mid(8, 4, 8, pale).mid(6, 6, 6, pale)
    eye(p, (0, .4, -4.2), (0, .3, -1), 4)
    eye(p, (0, .4, 4.2), (0, .3, 1), 3)
    limb(b, 'arm', [(0, -10, 0), (4, -30, 3), (-2, -52, -2), (3, -76, 2), (0, -104, 0), (2, -134, 1)], [5, 6, 5, 6, 5], pale, sway=1.2, speed=.2)
    for i, (x, y, z) in enumerate(((4, -30, 3), (-2, -52, -2), (3, -76, 2), (0, -104, 0))):  # too many elbows
        ball(b, (x, y, z), 4.4, flesh(vein=.14, necro=.3), pulse=0)
        spike(b, (x, y, z), (-1 if i % 2 else 1, -.2, .5), 7, 2.4)
    for i in range(9):  # torn sleeves of skin
        y = -16 - 12 * i
        b.child('rag', (np.sin(i * 2.4) * 3, y, np.cos(i * 2.4) * 3), (0, i * 137, 0)).anim('sway', 'x', 12, .12, i).box(-2.5, 0, 0, 5, 9, 0, membrane(PALE_, .35))


@arm('blight_spear', 243)
def spear(m, b):
    """A backbone that falls like lightning."""
    pts = [V(0, 2, 0), V(1.5, -18, 1), V(-1.5, -40, -1), V(1, -64, 1), V(0, -92, 0), V(1, -122, 0)]
    path = curve(pts, 22)
    for i, at in enumerate(path[1:]):
        w = 5 - (i < 3) * (3 - i) * 1.2
        q = b.child('vertebra', at, (i * 5 - 40, i * 31, i % 3 * 6))
        q.mid(w, 4, w, bone(0, 1, .5)).mid(w - 2, 6, w - 2, solid(CLOT_))
        if i % 2 == 0 and i > 1:
            for x in SIDES:
                rib(q, (x * 2, 0, 0), (x, -.7, .2), 3, 3.4 + i % 4 * .5, 1.5, 24, x)
    spike(b, (0, -3, 0), (0, 1, 0), 9, 3.4, blood=.7)
    for i in range(9):
        a = i * 2 * PI / 9
        o = V(np.sin(a), 0, np.cos(a))
        spike(b, o * 5 + V(0, 1, 0), unit(o + V(0, -.7, 0)), 8 + i % 3 * 2, 2, blood=.6)
        b.child('clod', o * 10 + V(0, -.6, 0), (i * 20, i * 33, 0)).mid(3, 3, 3, solid(STONE_))


@arm('blight_maw', 244)
def maw_(m, b):
    """The head of something that was buried here, and is hungry."""
    fur = Mat('#1c0d08 #3a1a0e #5e2c16 #84431f #a9683a #d9c3a8', base=.45, noise=.26)
    limb(b, 'neck', [(0, 2, 3), (0, -7, 4), (0, -13, 1)], [8, 7], flesh(base=fur, vein=.1, necro=.4), sway=2)
    h = b.child('head', (0, -14, 0), (38, 0, 0))
    up = h.child('upper', (0, 0, 2)).anim('sway', 'x', 16, .9)
    up.box(-4.5, -5, -5, 9, 5, 7, flesh(base=fur, vein=.06, necro=.4)).box(-2.5, -3, -14, 5, 3, 9, bone(.1, 1, .5)).box(-1.5, -4, -14.4, 3, 2, 2, solid(CLOT_))
    low = h.child('lower', (0, 0, 2), (34, 0, 0)).anim('sway', 'x', 16, .9, PI)
    low.box(-3.5, 0, -5, 7, 2, 7, flesh(necro=.4)).box(-2, 0, -13, 4, 2, 8, bone(.1, 1, .5))
    for x in SIDES:
        for k in range(5):
            spike(up, (x * 2.2, 0, -5 - 2 * k), (x * .1, 1, 0), 3.4 + (k == 3) * 2, 1.3, blood=.5)
            spike(low, (x * 1.7, 0, -4.6 - 2 * k), (x * .1, -1, 0), 3, 1.2, blood=.5)
        eye(up, (x * 4.2, -3, -3), (x, -.2, -.6), 3)
        q = up.child('ear', (x * 3, -5, 0), (-10, 0, x * 16))
        q.box(-2, -5, -.5, 4, 5, 1, flesh(base=fur, vein=.05)).box(-1, -7, -.5, 2, 2, 1, flesh(base=fur, vein=.05))
    tentacle(h, (0, 1, -3), (0, .2, -1), 5, 3, 2.4, 1, (8, 0), 16, skin=solid(GUM))
    for i in range(7):
        a = i * 2 * PI / 7
        o = V(np.sin(a), 0, np.cos(a))
        b.child('clod', o * 9 + V(0, -.6, 0), (i * 20, i * 33, 0)).mid(4, 3, 4, solid(STONE_))
