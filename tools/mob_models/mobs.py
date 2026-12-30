"""Every parasite look. `MOBS[name]` is a list of stages; each entry builds a Model."""
from flesh import *  # noqa: F401,F403
from rig import Model

MOBS = {}


def mob(name):
    def reg(fn):
        MOBS.setdefault(name, []).append(fn)
        return fn
    return reg


def walk_cycle(m, legs, amp=80):
    """Vanilla four-legged gait."""
    for b, ph in legs.items():
        m.anim(b, 'walk', 'x', amp, .6662, ph)


PI = np.pi
QUAD = {'right_hind_leg': 0, 'left_hind_leg': PI, 'right_front_leg': PI, 'left_front_leg': 0}


# ================================================================ larva
@mob('larva')
def larva():
    m = Model('stage1', seed=4)
    fl = flesh(base=LARVA, vein=.05, necro=.55, glow=.02)
    th = m.root('thorax', (0, 20, -4))
    th.anim('walk', 'py', .5, 1.6, 0).anim('attack', 'x', -28).anim('sway', 'px', .15, .3)
    th.box(-2.5, -2, -2, 5, 4, 4, fl)
    plate(th, (0, -2, -.2), (4, 0, 0), 6, 2, 4, .2)
    spike(th, (0, -2.8, .5), (0, -1, .6), 3, 1.4)
    head = th.child('head', (0, .2, -2)).anim('look', 'x', .6)
    head.box(-2, -2, -3, 4, 4, 3, fl)
    plate(head, (0, -2, -1.4), (10, 0, 0), 5, 1, 4, .2)
    for x in (-1, 1):
        eye(head, (x * 1.35, -.7, -2.8), (x * .35, -.1, -1), 2, lid=False)
        eye(head, (x * 2.1, -.5, -1.4), (x, -.2, -.3), 1, lid=False)
        limb(head, 'mandible', [(x * 1.7, 1.2, -2.6), (x * 2.7, 1.9, -5), (x * .7, 2.2, -7)], [1.3, .9], bones(.15),
             hinge=[('attack', 'y', x * 38), ('sway', 'y', x * 7, .35), ('aggro', 'y', x * -16)])
        tentacle(head, (x * .6, 1.6, -2.8), (x * .3, .5, -1), 3, 2, 1, .6, (18, 0), 14, x)
    head.child('mouth', (0, 1.2, -3.05)).box(-1, -.7, 0, 2, 2, 0, maw, faces=('north',))
    p, z = th, 2
    for i, (w, h, l) in enumerate(((5, 4, 4), (4, 4, 4), (4, 3, 3), (3, 3, 3))):
        p = p.child('segment', (0, .15 + .18 * i, z - .6), (0, 0, 0))
        p.anim('walk', 'x', 16, 1.6, -1.1 * (i + 1)).anim('walk', 'y', 9, .8, -.9 * i).anim('sway', 'y', 4, .13, -i * .8).anim('pulse', 'x', .03, .2, -i)
        p.box(-w / 2, -h / 2, 0, w, h, l, fl)
        plate(p, (0, -h / 2, l / 2 + .1), (6, 0, 0), w + 1, 2 if i < 2 else 1, l, .22)
        if i < 3:
            spike(p, (0, -h / 2 - .8, l / 2), (0, -1, .8), 3 - .4 * i, 1.2)
        z = l
    st = p.child('sting', (0, -.3, 2.4), (0, 0, 0)).anim('attack', 'x', 40)
    limb(st, 'tail', [(0, 0, 0), (0, -.6, 2.6), (0, -2.6, 4.2), (0, -5, 3.6)], [2, 1.5, 1], lambda i, n: fl if i < 2 else bone(0, 1, .2), sway=8)
    for k, z in enumerate((-1, 1.2, 4.2)):
        for x in (-1, 1):
            limb(th, 'leg', [(x * 2.2, .8, z), (x * 4.6, -.6, z - .4 + k * .5), (x * 5.6, 4, z - .8 + k * .9)], [1.2, .9], lambda i, n: solid(NECRO) if i == 0 else bone(0, 1, .3),
                 hinge=[('walk', 'y', 26, 1.6, k * 2.1 + (x > 0) * PI), ('step', 'z', x * -16, .8, k * 1.05 + (x > 0) * PI / 2)])
    return m


# ================================================================ cow
def cow(n, seed, tint, size, cover, spots, **k):
    m = Model(f'stage{n}', 'cow', seed, tint, size)
    m.skin = infect(cover, spots, **k)
    walk_cycle(m, QUAD, 80 if n < 3 else 62)
    m.anim('head', 'look', 'x', 1)
    m.anim('head', 'attack', 'x', 32)
    m.anim('body', 'pulse', 'x', .012, .11)
    return m


@mob('infected_cow')
def cow1():
    m = cow(1, 11, (222, 212, 224), 1, .32, [(6, 5, 3, 5.5), (-6, 4, -4, 4), (0, 2, -5, 4), (4, 2, -11, 3.6), (-6, 9, 6, 4)])
    b, h = m.on('body'), m.on('head')
    tumour(b, (4.6, 2.8, 1), 2.3, flesh(glow=.05), phase=1)
    tumour(b, (-4.4, 2.2, -4.5), 1.9, flesh(glow=.05), phase=3)
    tumour(b, (6, 7.4, 5.5), 1.4, sac(), .09)
    tumour(b, (3, 2, 5.4), 1.2, sac(), .09, 2)
    eye(b, (-6, 5.4, -3.4), (-1, -.2, -.35), 3)
    for i, (at, to) in enumerate((((6, 6, 1), (1, .5, .2)), ((6, 4.6, 3.6), (1, -.1, .5)), ((2, 2, 2.6), (.4, -1, .3)))):
        tentacle(b, at, to, 4, 3, 2, .8, (16, 0), 11, i * 2)
    horn(h, (4.3, .4, -12.4), (.8, -1, -.3), 8, 2, 12, 3)
    for x in (-1.6, .4, 1.8):
        tentacle(h, (x, 7.6, -14), (x * .1, 1, -.2), 3, 2, 1, .6, (-8, 0), 12, x)
    tumour(h, (-3.6, 1, -9.6), 1.5, flesh(glow=.05), phase=2)
    return m


@mob('infected_cow')
def cow2():
    m = cow(2, 12, (204, 188, 206), 1.14, .40, [(6, 5, 3, 6), (-6, 5, 2, 6), (0, 2, -5, 7), (3, 2, -12, 4), (-4, 16, -5, 3), (4, 20, 7, 3)], glow=.035)
    b, h = m.on('body'), m.on('head')
    tumour(b, (0, 2, -4), 4.4, flesh(glow=.045), .03, squash=.8)
    tumour(b, (3.8, 2.2, .6), 2.6, flesh(glow=.05), .05, 2)
    tumour(b, (-3.4, 1.8, 4.6), 2, sac(), .08, 1)
    tumour(b, (4.8, 3, 6.6), 1.7, sac(), .08, 3)
    eye(b, (-3.4, -.6, -6), (-.6, -.25, -1), 4)
    eye(b, (2.2, -1.6, -6.4), (.35, -.4, -1), 3)
    eye(b, (4.6, .8, -4), (1, -.2, -.5), 2)
    for i in range(4):
        z = -3.6 + 3 * i
        limb(b, 'rib', [(-5.4, 3, z), (-8, 5, z + .3), (-8.2, 8.6, z + .3), (-6, 12, z)], [1.1, 1.0, .8], bones(.12))
    for i, (at, to) in enumerate((((2, 1, 1.5), (.5, -1, .5)), ((-2, 1, -1), (-.7, -1, .4)), ((5.6, 7, 0), (1, .2, .3)), ((0, 2, 8.6), (.1, -.7, 1)))):
        tentacle(b, at, to, 5, 4, 2.6, .9, (17, 5 * (-1) ** i), 10, i * 1.7, tip='bone' if i < 2 else None)
    for x in (-1, 1):
        limb(h, 'horn', [(x * 3.4, 1.4, -11), (x * 7.4, .4, -11.6), (x * 9, -2, -15), (x * 7, -4.6, -19)], [3, 2.4, 1.5], bones(.14))
        limb(h, 'horn', [(x * 3, .2, -9.4), (x * 5, -3, -9), (x * 5.4, -6, -11)], [2, 1.2], bones(.2))
    j = h.child('jaw', (0, 7.4, -8.6), (24, 0, 0)).anim('attack', 'x', 30).anim('sway', 'x', 4, .17).anim('aggro', 'x', 12)
    j.box(-3, -.6, -6, 6, 2, 6, hide(COWHIDE, .4)).box(-2.5, -.8, -5.5, 5, 1, 5, maw)
    fang_row(j, (0, -.5, -5.9), (0, 0, 0), 6, 2, 1, up=True)
    for x in (-1, 1):
        fang_row(j, (x * 2.9, -.5, -3), (0, 90 * x, 0), 6, 2, 1, up=True)
    fang_row(h, (0, 7.8, -14.6), (0, 0, 0), 6, 2, 1)
    tentacle(j, (0, -1, -3.4), (.1, .1, -1), 4, 3, 1.8, .8, (14, 6), 12, 1)
    for leg, x in (('right_front_leg', -1), ('left_front_leg', 1)):
        g = m.on(leg)
        spike(g, (x * 5.6, 15, -5), (x, -.7, .3), 6, 1.8, 10)
        spike(g, (x * 4, 17.5, -6.8), (0, -.3, -1), 4, 1.5)
        for q in (-1.4, 0, 1.4):
            claw(g, (x * 4 + q, 22.6, -6.6), (q * .15, .35, -1), 4, 1.3)
    return m


def petal(parent, at, rot, w, l, outer, open_=22, teeth_w=None, tip=True):
    """One jaw of a flower mouth: hinged at `at`, pointing to -z, its toothed inner side facing +y."""
    p = parent.child('petal', at, rot)
    p = p.child('petal_hinge').anim('attack', 'x', -open_).anim('aggro', 'x', -open_ * .45).anim('sway', 'x', 3.5, .15, at[0] + at[1])
    p.box(-w / 2, -2, -l, w, 2, l, outer).box(-w / 2 + .5, -.7, -l + .5, w - 1, 1, l - 1, maw)
    for x in (-1, 1):
        fang_row(p, (x * (w / 2 - .3), 0, -l / 2), (0, 90 * x, 0), l, 2, 2)
    q = p.child('petal_tip', (0, -.4, -l + .6), (22, 0, 0)).anim('attack', 'x', open_ * .8)
    t = max(2, w - 2)
    q.box(-t / 2, -1.5, -4, t, 2, 4, outer)
    fang_row(q, (0, .4, -3.9), (0, 0, 0), t, 2, 1)
    if tip:
        limb(q, 'hook', [(0, -.6, -3.6), (0, -.4, -6), (0, 2.4, -7.4)], [1.6, 1], bones(.2))
    return p


@mob('infected_cow')
def cow3():
    m = cow(3, 13, (176, 158, 184), 1.3, .80, [(0, 4, 3, 9), (0, 14, -5, 5)], glow=.045, vein=.07)
    m.hide('head')
    b, h = m.on('body'), m.on('head')
    dark = flesh(vein=.13, necro=.12, bias=-.06, glow=.03)
    # neck and flower mouth
    h.box(-3.5, .5, -10.5, 7, 8, 5, flesh(glow=.04), .4)
    throat = h.child('throat', (0, 4.6, -10.4))
    throat.box(-2.5, -2.5, -.6, 5, 5, 1, maw).mid(3, 3, 2, core(VIOLET), 0, (0, 0, -.2))
    petal(h, (0, 1.4, -9.6), (-46, 0, 0), 7, 7, hide(COWHIDE, .3))
    petal(h, (0, 8, -9.6), (44, 0, 180), 6, 7, hide(COWHIDE, .4))
    petal(h, (3.6, 4.6, -9.8), (0, -50, 90), 6, 6, flesh(glow=.04), 24)
    petal(h, (-3.6, 4.6, -9.8), (0, 50, -90), 6, 6, flesh(glow=.04), 24)
    tentacle(h, (0, 4.8, -10.6), (0, .15, -1), 5, 3, 2, .8, (10, 5), 13, 0, tip='bone')
    for x in (-1, 1):
        limb(h, 'horn', [(x * 3.4, .8, -8), (x * 7.6, -2, -8.4), (x * 9.6, -6, -12), (x * 8.4, -8.6, -17)], [3.2, 2.6, 1.6], bones(.12))
        eye(h, (x * 3.6, 1.8, -7), (x, -.3, -.2), 3)
    # back: plates, spikes, whips
    tumour(b, (0, 2.4, -4.6), 5, flesh(glow=.05), .025, squash=.7)
    for i, z in enumerate((-6.4, -2.8, .8, 4.4, 8)):
        w = (9, 11, 11, 10, 8)[i]
        y = (-1, -.2, .6, 1, 1.6)[i]
        plate(b, (0, y, z), (14, 0, 0), w, 3, 5, .16)
        spike(b, (0, y - 1.2, z + .6), (0, -1, .55), (8, 9, 8, 7, 5)[i], 2.4, -8)
        for x in (-1, 1):
            spike(b, (x * w * .38, y - .8, z + .8), (x * .6, -1, .5), 4, 1.5, -6)
    eye(b, (-6.2, 4, -4.4), (-1, -.1, -.5), 4)
    eye(b, (6.2, 5, -5), (1, 0, -.5), 3)
    eye(b, (6.3, 2.6, -2.4), (1, -.3, -.2), 2)
    for i, (x, y, z) in enumerate(((-4.6, 2, -1), (4.6, 2, -1), (-4.4, 2.4, 5), (4.4, 2.4, 5))):
        s = 1 if x > 0 else -1
        tentacle(b, (x, y, z), (s * 1, -.9, .1 + .1 * i), 7, 4, 3, 1, (15, 6 * s), 9, i * 1.6, dark, 'bone', attack=-14)
    for i in range(4):
        for x in (-1, 1):
            z = -3 + 3 * i
            limb(b, 'rib', [(x * 5.4, 4.5, z), (x * 7.8, 6.5, z + .3), (x * 7.6, 10, z + .3), (x * 4.6, 13.4, z)], [1.1, 1.0, .8], bones(.12))
    tentacle(b, (0, 4, 9.6), (0, -.3, 1), 6, 3, 2.6, .9, (-10, 6), 11, 3, dark, 'bone')
    legs(m, 1.16, plates=True)
    return m


def legs(m, thick, plates=False, x0=4, top=12, foot=23, z_front=-5, z_hind=7, claw_len=5, glow_mat=TEAL, rise=0):
    """Clawed feet and armoured knees for four-legged hosts."""
    for leg, x, z in (('right_front_leg', -x0, z_front), ('left_front_leg', x0, z_front), ('right_hind_leg', -x0, z_hind), ('left_hind_leg', x0, z_hind)):
        s = 1 if x > 0 else -1
        m.pose(leg, (s * .6, -rise, 0), (0, 0, 0), (thick, 1 + rise / (24 - top), thick))
        g = m.on(leg)
        for q in (-1.5, 0, 1.5):
            claw(g, (x + q, foot - .6, z - 1.6), (q * .2, .3, -1), claw_len, 1.4)
        if plates:
            k = g.child('knee', (x, top + 3.4, z))
            k.mid(5, 5, 5, chitin(3, .16, glow_mat=glow_mat), .1)
            spike(g, (x, top + 2.4, z - (2.2 if z < 0 else -2.2)), (s * .4, -.6, -1 if z < 0 else 1), 5, 1.7, 8)
            spike(g, (x + s * 2, top + 4, z), (s, -.5, .1), 4, 1.5, 8)
        else:
            claw(g, (x, foot - 2, z + 1.8), (0, .1, 1), 3, 1.2)


@mob('infected_cow')
def cow4():
    v = VIOLET
    m = cow(4, 14, (140, 122, 156), 1.55, 1.05, [(0, 6, 0, 12)], glow=.05, vein=.08, glow_mat=v)
    m.hide('head')
    m.pose('body', (0, -5, 0), (-10, 0, 0))
    m.pose('head', (0, -7.5, -1.5))
    b, h = m.on('body'), m.on('head')
    raw = flesh(glow=.05, glow_mat=v)
    dark = flesh(vein=.13, necro=.0, bias=-.08, glow=.03, glow_mat=v)
    # skull with a crown of horns and a split jaw
    h.box(-4, 0, -9.5, 8, 9, 6, raw, .4)
    s = h.child('skull', (0, 2.4, -9))
    s.box(-4, -4, -7, 8, 6, 8, bone(-.2, .9, .12)).box(-3, -1, -11, 6, 3, 4, bone(.2, 1, .1))
    plate(s, (0, -4, -3), (6, 0, 0), 7, 2, 7, .25, glow_mat=v)
    fang_row(s, (0, 2, -10.9), (0, 0, 0), 6, 3, 2)
    for x in (-1, 1):
        fang_row(s, (x * 2.9, 2, -9), (0, 90 * x, 0), 4, 3, 1)
        eye(s, (x * 4, -1.4, -4.6), (x, -.1, -.7), 3, iris=IRIS)
        eye(s, (x * 2, -2.6, -7), (x * .3, -.3, -1), 2, lid=False)
        limb(s, 'horn', [(x * 3.4, -2, -2), (x * 9, -3.6, -2), (x * 12, -8, -6), (x * 10, -12, -11)], [4, 3.2, 1.8], bones(.1))
        limb(s, 'horn', [(x * 2.4, -3.6, -1), (x * 4.4, -9, 1), (x * 3.6, -14, -1)], [2.8, 1.8], bones(.1))
        limb(s, 'tusk', [(x * 3, 1.6, -7), (x * 5, 4, -10), (x * 3.4, 3.4, -14)], [2, 1.3], bones(.1))
        j = h.child('jaw', (x * 2, 6.8, -9), (18, x * -16, 0)).anim('attack', 'x', 26).anim('attack', 'y', -x * 22).anim('aggro', 'x', 10).anim('sway', 'y', x * 5, .14)
        j.box(-1.5, -1, -9, 3, 3, 9, hide(COWHIDE, .7)).box(-1, -1.4, -8.5, 2, 1, 8, maw)
        fang_row(j, (x * 1.4, -.9, -4.5), (0, 90 * x, 0), 9, 3, 2, up=True)
        limb(j, 'hook', [(0, 0, -8.6), (0, -1, -11.6), (-x * 1, -4, -12.6)], [1.8, 1.1], bones(.15))
    tentacle(h, (0, 5.8, -10), (0, .2, -1), 6, 3, 2.4, .8, (9, 7), 14, 0, dark, 'bone', attack=10)
    # shoulders and back
    tumour(b, (0, 1, -4), 7.4, raw, .02, squash=.72)
    for i, z in enumerate((-7, -3.2, .6, 4.4, 8)):
        w, y = (12, 14, 13, 11, 9)[i], (-3.6, -3.6, -1.4, .4, 1.6)[i]
        plate(b, (0, y, z), (16, 0, 0), w, 3, 5, .3, glow_mat=v)
        spike(b, (0, y - 1, z + .6), (0, -1, .5), (11, 13, 11, 9, 6)[i], 3, -8)
        for x in (-1, 1):
            spike(b, (x * w * .4, y - .6, z + .8), (x * .8, -1, .4), (7, 8, 7, 5, 4)[i], 2, -6)
    for x in (-1, 1):
        tumour(b, (x * 6.4, 4.6, 3), 3.2, raw, .04, x)
        c = b.child('core', (x * 7, 1.6, -3.4), look((x, -.35, -.35)))
        c.anim('pulse', 'x', .07, .16)
        c.box(-2, -2, -1.5, 4, 4, 2, core(v)).box(-3, -3, -.8, 6, 6, 2, chitin(3, .2, glow_mat=v), -.1)
        # scythe arms from the shoulders
        limb(b, 'scythe', [(x * 6, 3, -6.6), (x * 12, -3, -7), (x * 14, 5, -13), (x * 11.4, 12, -19), (x * 8, 17, -21.6)], [4, 3.2, 2.6, 1.5],
             lambda i, n: (raw, chitin(3, .2, glow_mat=v), bone(0, .6, .2), bone(.6, 1, 0))[i],
             hinge=[('attack', 'x', -46), ('sway', 'x', 4, .09, x), ('walk', 'x', 14, .6662, x * PI / 2), ('aggro', 'z', -x * 10)])
        for i, z in enumerate((-1, 3.4, 7.4)):
            tentacle(b, (x * 4.8, 1.6, z), (x, -.8 + .25 * i, .1 + .3 * i), 8, 4, 3.6, 1, (14, 6 * x), 9, i * 1.9 + x, dark, 'bone', attack=-12)
        for i in range(5):
            z = -6 + 3 * i
            limb(b, 'rib', [(x * 5.8, 5, z), (x * 8.8, 7, z + .2), (x * 8.4, 11.6, z), (x * 3.4, 15 - .3 * i, z - .4)], [1.4, 1.2, .9], bones(.1))
    belly = b.child('belly', (0, 12, 1)).anim('pulse', 'x', .04, .12)
    belly.mid(9, 4, 13, sac(v, NECRO))
    limb(b, 'tail', [(0, 4, 9), (0, 1, 15), (0, -5, 19), (0, -12, 19), (0, -17, 14)], [4, 3.4, 2.8, 2.2],
         lambda i, n: chitin(2, .3, glow_mat=v), sway=5, hinge=[('attack', 'x', -18), ('sway', 'y', 9, .07)], joint=raw)[-1].child('stinger', (0, 5.6, 0), (24, 0, 0)).box(-1, 0, -1, 2, 5, 2, bone(0, 1, .2))
    legs(m, 1.4, plates=True, claw_len=4, glow_mat=v, rise=3)
    return m


# ================================================================ pig
def pig(n, seed, tint, size, cover, spots, **k):
    m = Model(f'stage{n}', 'pig', seed, tint, size)
    m.skin = infect(cover, spots, **k)
    walk_cycle(m, QUAD, 80 if n < 3 else 55)
    m.anim('head', 'look', 'x', 1).anim('head', 'attack', 'x', 28)
    m.anim('body', 'pulse', 'x', .018 + .006 * n, .13)
    return m


def hatchling(parent, at, to, s=1.0, phase=0):
    """A larva pushing its head out of an egg."""
    p = parent.child('hatchling', at, look(to), s)
    p.anim('sway', 'x', 14, .14, phase).anim('sway', 'y', 18, .1, phase * 2).anim('sway', 'pz', .5, .19, phase)
    fl = flesh(base=LARVA, vein=.05, necro=.6)
    p.box(-1.5, -1.5, -2, 3, 3, 4, fl)
    h = p.child('hatch_head', (0, -.2, -2))
    h.box(-2, -1.7, -3, 4, 3, 3, fl).box(-2, -2.2, -2.6, 4, 1, 3, chitin(3, .2), .1)
    for x in (-1, 1):
        eye(h, (x * 1.1, -.4, -2.7), (x * .3, -.1, -1), 1, lid=False)
        limb(h, 'fang', [(x * 1.5, 1, -2.6), (x * 2, 1.6, -4.2), (x * .5, 1.8, -5.4)], [1, .7], bones(.1), hinge=[('sway', 'y', x * 16, .3, phase)])
    return p


def egg(parent, at, r, phase=0, mat=VENOM, hatch=None, wall=NECRO):
    """Glowing egg in a fleshy cup; `hatch` is the direction a larva comes out."""
    p = parent.child('egg', at).anim('pulse', 'x', .07, .15, phase)
    d = max(2, int(round(r * 2)))
    p.mid(d, d, d, sac(mat, wall), -.1).mid(max(d - 2, 1), d + 2, max(d - 2, 1), sac(mat, wall), -.2).mid(d + 2, max(d - 2, 1), max(d - 2, 1), sac(mat, wall), -.2)
    if hatch:
        h = np.array(hatch, float) / np.linalg.norm(hatch)
        hatchling(p, h * r * 1.05, hatch, min(1, r / 3.2), phase)
    return p


@mob('infected_pig')
def pig1():
    m = pig(1, 21, (228, 208, 214), 1, .30, [(5, 13, 1, 5), (-5, 14, -5, 4), (0, 10, 4, 4), (-3, 9, -10, 3.4), (-3, 21, 7, 3)])
    b, h = m.on('body'), m.on('head')
    egg(b, (3.4, 10, .6), 1.6, 0)
    egg(b, (4.8, 12.4, 3.4), 1.3, 2)
    egg(b, (-2.4, 10.2, 5), 1.4, 4)
    tumour(b, (-3.8, 10.8, -4.6), 2, flesh(glow=.05), phase=2)
    eye(b, (-5, 13.4, -4), (-1, -.2, -.3), 3)
    b.child('gut', (0, 17.4, .6)).anim('pulse', 'x', .05, .13).mid(8, 3, 11, flesh(base=PIGSKIN, vein=.09, necro=.5), .2)
    for x in (-1, 1):
        limb(h, 'tusk', [(x * 2.6, 14.4, -13.4), (x * 4, 13.6, -15.4), (x * 4, 11.2, -16)], [1.3, .9], bones(.25))
        tentacle(h, (x * 1.4, 15.4, -13.6), (x * .2, 1, -.3), 3, 2, 1, .6, (-10, 0), 12, x)
    tentacle(b, (0, 12, 8), (.1, -.4, 1), 6, 2, 1.8, .7, (26, 22), 10, 0)
    tentacle(b, (5, 14, -1), (1, .3, .2), 4, 2, 1.7, .7, (15, 0), 12, 1)
    return m


@mob('infected_pig')
def pig2():
    m = pig(2, 22, (214, 184, 196), 1.16, .40, [(5, 13, 1, 6), (-5, 13, -4, 6), (0, 10, 3, 7), (3, 9, -11, 4), (3, 20, -5, 3)], glow=.035)
    b, h = m.on('body'), m.on('head')
    tumour(b, (0, 11.4, 1.6), 5.2, flesh(glow=.05), .03, squash=.7)
    egg(b, (2.8, 7.6, 2.6), 2.7, 0, hatch=(.5, -1, .3))
    egg(b, (-3.2, 8.2, 4.6), 2.2, 2)
    egg(b, (-2.6, 8, -1.4), 2, 3.5)
    egg(b, (4.4, 10.4, -2), 1.6, 5)
    egg(b, (5.4, 12.6, 5), 1.7, 1)
    egg(b, (.2, 8.4, 7), 1.6, 4)
    b.child('gut', (0, 17.6, .4)).anim('pulse', 'x', .06, .13).mid(10, 4, 13, flesh(base=PIGSKIN, vein=.12, necro=.35, glow=.03), .3).mid(8, 5, 10, flesh(base=PIGSKIN, vein=.12, necro=.35))
    eye(b, (-5, 12.4, -5.2), (-1, -.2, -.5), 4)
    eye(b, (3.4, 9.4, -6.6), (.6, -.3, -1), 3)
    for x in (-1, 1):
        limb(h, 'tusk', [(x * 3, 14.6, -11), (x * 6, 14.6, -14), (x * 6.6, 11, -17), (x * 5, 7.6, -17.4)], [2.2, 1.8, 1.1], bones(.2))
        limb(h, 'tusk', [(x * 2, 15, -13.6), (x * 3, 14.6, -16.6), (x * 2.6, 12.6, -18)], [1.4, .9], bones(.25))
        tentacle(b, (x * 4.6, 12, 1), (x, -.6, .3), 5, 3, 2.2, .8, (17, 4 * x), 11, x, tip='bone' if x > 0 else None)
    j = h.child('jaw', (0, 15.4, -8), (22, 0, 0)).anim('attack', 'x', 26).anim('sway', 'x', 4, .19).anim('aggro', 'x', 12)
    j.box(-3.5, -.6, -7, 7, 2, 7, hide(PIGSKIN, .4)).box(-3, -.8, -6.5, 6, 1, 6, maw)
    fang_row(j, (0, -.5, -6.9), (0, 0, 0), 7, 2, 1, up=True)
    fang_row(h, (0, 15.8, -13.8), (0, 0, 0), 7, 2, 1)
    for x in (-1, 1):
        fang_row(j, (x * 3.4, -.5, -3.5), (0, 90 * x, 0), 7, 2, 1, up=True)
    tentacle(j, (0, -1, -4), (0, .1, -1), 4, 2, 1.7, .8, (12, 8), 14)
    tentacle(b, (0, 12, 8), (.1, -.6, 1), 7, 3, 2.2, .7, (22, 16), 10, 0, tip='bone')
    return m


@mob('infected_pig')
def pig3():
    m = pig(3, 23, (190, 152, 172), 1.35, .72, [(0, 12, 2, 9)], glow=.045, vein=.07)
    m.hide('head')
    m.pose('body', (0, -3, 0), (-6, 0, 0)).pose('head', (0, -3.6, 0))
    b, h = m.on('body'), m.on('head')
    raw = flesh(glow=.045)
    # the head has split down the middle into two toothed halves
    h.box(-3.5, 8.6, -9, 7, 7, 4, raw, .3)
    h.child('throat', (0, 12, -9)).box(-2, -3, -.6, 4, 6, 1, maw).mid(2, 3, 2, core(VENOM))
    for x in (-1, 1):
        g = h.child('half', (x * 1, 12, -8.4), (0, x * -24, 0)).anim('attack', 'y', x * -24).anim('aggro', 'y', x * -12).anim('sway', 'y', x * 4, .16)
        g.box(-3 if x < 0 else 0, -4, -8, 3, 8, 8, hide(PIGSKIN, .3))
        g.box(-.6 if x < 0 else -.4, -3.4, -7.6, 1, 7, 7, maw)
        g.box(-2 if x < 0 else 0, -1, -9.4, 2, 4, 2, hide(PIGSKIN, .3))
        eye(g, (x * 3, -1.6, -5.6), (x, -.2, -.6), 3)
        eye(g, (x * 1.6, -3.4, -6.8), (x * .4, -.6, -1), 1, lid=False)
        q = g.child('teeth', (x * .3, 0, -4), (0, 90 * x, 0))
        for k in range(5):
            spike(g, (x * .4, -3 + 1.5 * k, -7.6), (-x * 1, .1 * (k - 2), -.55), 3, 1.1)
        for k in range(3):
            spike(g, (x * .4, -3.6, -6 + 2.2 * k), (-x * .8, -.8, -.2), 2.4, 1)
            spike(g, (x * .4, 3.6, -6 + 2.2 * k), (-x * .8, .8, -.2), 2.4, 1)
        limb(g, 'tusk', [(x * 2.4, 2.8, -6.6), (x * 5.4, 2.4, -10), (x * 5, -2, -13), (x * 2.4, -5, -13.6)], [2.4, 1.9, 1.1], bones(.15))
    tentacle(h, (0, 12.4, -9), (0, .1, -1), 5, 3, 2, .8, (10, 6), 14, 0, tip='bone')
    # brood on the back
    tumour(b, (0, 11, 1), 6.4, raw, .025, squash=.75)
    egg(b, (0, 5.4, 1.4), 3.6, 0, hatch=(-.4, -1, -.5))
    egg(b, (4.6, 7, -2.6), 2.8, 2, hatch=(1, -.6, -.6))
    egg(b, (-4.8, 7.2, 3.6), 2.9, 3.5, hatch=(-1, -.6, .5))
    egg(b, (3.8, 7.4, 5.4), 2.5, 1)
    egg(b, (-4, 8, -3.4), 2.2, 5)
    egg(b, (0, 8.4, 8), 2.3, 4, hatch=(0, -.3, 1))
    egg(b, (6, 11.6, 3), 1.9, 2.4)
    egg(b, (-5.8, 12, -.6), 1.8, 0.7)
    for i, z in enumerate((-6, -3)):
        plate(b, (0, 9.4 - i * .8, z), (20, 0, 0), 9, 2, 4, .2)
        spike(b, (0, 8.6 - i, z), (0, -1, .2), 6, 2)
    # bone legs that carry the swollen body
    for x in (-1, 1):
        for i, (z, to) in enumerate(((-3, -9), (3.4, 8.5))):
            limb(b, 'stilt', [(x * 4.6, 12, z), (x * 11, 5.6, z * 1.3), (x * 13.6, 15, to), (x * 12.6, 27, to * 1.15)], [2.8, 2.4, 1.4],
                 lambda i, n: (raw, chitin(3, .2), bone(.1, 1, .25))[i], joint=raw,
                 hinge=[('walk', 'y', 20, .6662, (x > 0) * PI + i * PI / 2), ('step', 'z', -x * 13, .3331, (x > 0) * PI / 2 + i * PI / 4)])
        tentacle(b, (x * 4.6, 14.6, 6), (x, .1, .7), 5, 3, 2.2, .8, (14, 5 * x), 11, x)
    b.child('gut', (0, 17.6, .4)).anim('pulse', 'x', .07, .13).mid(11, 5, 13, sac(VENOM, NECRO, 6)).mid(9, 6, 10, sac(VENOM, NECRO, 6))
    for q in ('right_front_leg', 'left_front_leg', 'right_hind_leg', 'left_hind_leg'):
        g, x = m.on(q), -3 if 'right' in q else 3
        z = -5 if 'front' in q else 7
        m.pose(q, (0, -2.4, 0), (0, 0, 0), (1.15, 1.35, 1.15))
        for k in (-1.4, 0, 1.4):
            claw(g, (x + k, 22.6, z - 1.6), (k * .2, .3, -1), 3, 1.2)
    return m


@mob('infected_pig')
def pig4():
    m = pig(4, 24, (158, 120, 146), 1.6, 1.1, [(0, 12, 2, 12)], glow=.05, vein=.08)
    m.hide('head')
    m.pose('body', (0, -5, 2)).pose('head', (0, -6, 0))
    b, h = m.on('body'), m.on('head')
    raw, dark = flesh(glow=.045), flesh(vein=.13, necro=0, bias=-.08, glow=.03)
    # a bloated mound: flesh above, a glowing brood sac below
    mound = b.child('mound', (0, 10, 1)).anim('pulse', 'x', .03, .11)
    mound.mid(16, 10, 17, raw).mid(13, 13, 14, raw).mid(18, 7, 13, raw).mid(12, 8, 20, raw)
    belly = b.child('belly', (0, 17, 1)).anim('pulse', 'x', .05, .11, .6)
    belly.mid(15, 7, 16, sac(VENOM, NECRO, 6)).mid(12, 9, 13, sac(VENOM, NECRO, 6)).mid(17, 5, 12, sac(VENOM, NECRO, 6))
    # ring mouth
    neck = h.child('neck', (0, 11, -8.5))
    neck.box(-4.5, -4.5, -3, 9, 9, 6, raw).box(-3.5, -5.5, -2.6, 7, 11, 5, raw).box(-5.5, -3.5, -2.6, 11, 7, 5, raw)
    neck.box(-3, -3, -3.4, 6, 6, 1, maw).mid(3, 3, 2, core(VENOM), 0, (0, 0, -3))
    for i in range(6):
        a = i * 60 + 30
        s = neck.child('ring', (0, 0, -2.6), (0, 0, a))
        petal(s, (0, -3.8, 0), (-42, 0, 0), 5, 6, hide(PIGSKIN, .35) if i % 2 else raw, 26)
    for i in range(10):
        a = np.radians(i * 36)
        spike(neck, (np.cos(a) * 2.6, np.sin(a) * 2.6, -3.2), (-np.cos(a) * .5, -np.sin(a) * .5, -1), 2.4, 1.1)
    tentacle(neck, (0, 0, -3.4), (0, .2, -1), 7, 3, 2.4, .8, (8, 6), 14, 0, dark, 'bone', attack=9)
    for x in (-1, 1):
        limb(neck, 'tusk', [(x * 4.4, 3, -1), (x * 10, 5, -5), (x * 11.6, 1, -12), (x * 8, -4, -16.4)], [3.4, 2.8, 1.6], bones(.12))
        eye(neck, (x * 4.8, -4, -2.4), (x * .8, -.6, -1), 4)
        eye(neck, (x * 6, -.6, -2), (x, 0, -.8), 2)
    eye(neck, (0, -6.4, -2), (0, -.5, -1), 5)
    # brood
    for i, (x, y, z, r, d) in enumerate(((0, .6, 1, 4.6, (.2, -1, -.6)), (7, 3.6, -3, 3.6, (1, -.7, -.6)), (-7, 3.4, -2, 3.8, (-1, -.7, -.3)), (6.4, 4, 6, 3.4, (1, -.6, .7)),
                                       (-6.4, 4, 6.4, 3.3, (-1, -.5, .8)), (0, 4.6, 9.6, 3.4, (0, -.6, 1)), (9, 9.4, 1.6, 2.8, (1, 0, .1)), (-9, 9.6, 3, 2.7, (-1, 0, .3)),
                                       (3.4, 2, -6.4, 2.4, None), (-3.6, 2.2, -6.6, 2.2, None), (8.6, 12, -5, 2, None), (-8.6, 12, -5, 2.2, None), (5, 12, 10, 2.4, None), (-5, 12, 10, 2.4, None))):
        egg(b, (x, y, z), r, i * 1.3, hatch=d)
    for i, z in enumerate((-7.4, -3.6)):
        plate(b, (0, 3.8 - i * 1.2, z), (24, 0, 0), 12, 3, 5, .3)
        for x in (-4, 0, 4):
            spike(b, (x, 2.8 - i, z), (x * .12, -1, -.1), 8 - abs(x) * .5, 2.4)
    # vents
    for i, (x, z) in enumerate(((3.4, 4.4), (-3.2, 5), (4, -.8), (-4, .8))):
        v = b.child('vent', (x, 4, z), aim((x * .16, -1, z * .05))).anim('pulse', 'x', .09, .22, i * 1.5)
        v.box(-1.5, -1, -1.5, 3, 5, 3, dark).box(-2, 3.6, -2, 4, 2, 4, chitin(2, .4)).box(-1, 5, -1, 2, 1, 2, core(VENOM))
    for x in (-1, 1):
        for i, z in enumerate((-5, 0, 5)):
            limb(b, 'stilt', [(x * 7, 11, z), (x * 16, 1 + i, z * 1.5), (x * 20, 13, z * 2.1), (x * 18.4, 29, z * 2.4)], [3.8, 3.2, 1.9],
                 lambda i, n: (raw, chitin(3, .25), bone(0, 1, .2))[i], joint=raw,
                 hinge=[('walk', 'y', 18, .6662, (x > 0) * PI + i * PI * .7), ('step', 'z', -x * 12, .3331, (x > 0) * PI / 2 + i * PI * .35), ('attack', 'z', -x * (22 if i == 0 else 0))])
            tentacle(b, (x * 7.4, 14 + i * .4, z - 1), (x, .3, .1 * i), 6, 3, 2.6, .8, (12, 5 * x), 12, i * 2 + x, dark)
    tentacle(b, (0, 9, 10), (0, -.7, 1), 8, 4, 3.4, .9, (20, 14), 9, 0, dark, 'bone')
    for q in ('right_front_leg', 'left_front_leg', 'right_hind_leg', 'left_hind_leg'):
        g, x = m.on(q), -3 if 'right' in q else 3
        z = -5 if 'front' in q else 7
        m.pose(q, (2.4 * np.sign(x), -5, 1), (0, 0, 0), (1.7, 1.84, 1.7))
        g.child('knee', (x, 20.6, z)).mid(5, 2, 5, chitin(2, .3), -.2)
        for k in (-1.4, 0, 1.4):
            claw(g, (x + k, 22.8, z - 1.6), (k * .2, .2, -1), 2, 1.2)
    return m


# ================================================================ zombie
def zombie(n, seed, tint, size, cover, spots, arms=(-80, -80), **k):
    m = Model(f'stage{n}', 'zombie', seed, tint, size)
    m.skin = infect(cover, spots, **k)
    for b, ph in {'right_leg': 0, 'left_leg': PI}.items():
        m.anim(b, 'walk', 'x', 80 if n < 3 else 55, .6662, ph)
    m.anim('head', 'look', 'x', 1).anim('head', 'sway', 'z', 4, .07).anim('head', 'twitch', 'z', 22, .11).anim('head', 'twitch', 'y', 18, .083, 3)
    for b, a, s in (('right_arm', arms[0], -1), ('left_arm', arms[1], 1)):
        m.pose(b, (0, 0, 0), (a, s * -5, 0))
        m.anim(b, 'sway', 'x', 3, .067, s).anim(b, 'sway', 'z', 2.5, .09, s).anim(b, 'walk', 'x', 10, .6662, 0 if s > 0 else PI)
        m.anim(b, 'attack', 'x', -34 if n < 3 else -62).anim(b, 'aggro', 'x', -14)
    return m


@mob('infected_zombie')
def zombie1():
    m = zombie(1, 31, (214, 214, 224), 1, .30, [(2, 4, -2, 4.6), (-3, -5, -4, 3), (6, 1, 0, 4), (-6, 9, 0, 3), (0, 5, 2, 4), (-2, 16, 0, 3.4)], arms=(-78, -52))
    b, h, ra, la = m.on('body'), m.on('head'), m.on('right_arm'), m.on('left_arm')
    # the parasite sits in the opened skull
    tumour(h, (-1.8, -7.6, .4), 2.6, flesh(glow=.05), .06)
    eye(h, (-2.4, -9.4, -1.6), (-.3, -.35, -1), 3)
    spike(h, (-3.4, -6.6, -2.4), (-1, -.7, -.3), 3, 1.2)
    spike(h, (.4, -8, -2), (.2, -1, -.3), 3, 1.2)
    for x in (-1.6, 0, 1.5):
        tentacle(h, (x, -1.6, -3.8), (x * .15, 1, -.35), 4, 2, 1, .6, (-9, 0), 12, x)
    tumour(la, (6.6, .4, 0), 2.4, flesh(glow=.05), phase=1)
    eye(la, (7.6, -1.2, -1), (.7, -.6, -.6), 2)
    tumour(b, (1.8, 4.4, -1.8), 1.8, sac(), .1, 2)
    tentacle(b, (2.6, 3, 1.8), (.5, -.5, 1), 5, 3, 1.8, .8, (15, 4), 12, 0)
    tentacle(b, (-1.6, 6, 1.8), (-.5, -.1, 1), 4, 3, 1.6, .7, (14, -5), 12, 2)
    for x in (-7.4, -6, -4.6):
        claw(ra, (x, 11.6, -.6), (x * .02, 1, -.25), 3, 1.1)
    return m


@mob('infected_zombie')
def zombie2():
    m = zombie(2, 32, (198, 194, 208), 1.12, .42, [(1, 5, -2, 5), (-6, 0, 0, 5), (3, -4, -4, 3.4), (6, 8, 0, 3), (0, 3, 2, 6), (2, 18, 0, 4)], arms=(-48, -66), glow=.04)
    m.hide('right_arm')
    m.pose('body', (0, 0, 0), (7, 0, 0)).pose('head', (0, .6, -.4))
    b, h, ra, la = m.on('body'), m.on('head'), m.on('right_arm'), m.on('left_arm')
    raw = flesh(glow=.045)
    # head: burst skull, jaw torn down to the chest
    tumour(h, (1, -8, .6), 3.3, raw, .05)
    eye(h, (-.6, -9.6, -2.6), (-.1, -.3, -1), 4)
    eye(h, (3, -9, -1.4), (.6, -.3, -1), 2)
    for x, y, z in ((-3.4, -7.4, -2.6), (-3.2, -7.6, 2), (3.8, -7, 2.6), (3.8, -6.6, -2.4)):
        spike(h, (x, y, z), (x * .35, -1, z * .2), 4, 1.5)
    j = h.child('jaw', (0, -1.6, -1), (30, 0, 0)).anim('attack', 'x', 26).anim('sway', 'x', 5, .15).anim('aggro', 'x', 12)
    j.box(-3.5, 0, -4, 7, 3, 5, hide(ROT, .45)).box(-3, -.3, -3.5, 6, 1, 4, maw)
    fang_row(j, (0, .2, -3.95), (0, 0, 0), 7, 2, 1, up=True)
    fang_row(h, (0, -1.2, -4.05), (0, 0, 0), 7, 2, 1)
    h.child('gullet', (0, -1, -2.6)).box(-3, 0, -1, 6, 3, 3, maw)
    for x in (-1.2, 1.2):
        tentacle(j, (x, 0, -2.6), (x * .2, .2, -1), 4, 2, 1.4, .7, (13, x * 6), 15, x)
    # right arm: a long butcher's limb
    tumour(ra, (-6, 1, 0), 3.6, raw, .04)
    eye(ra, (-8.6, -.4, -1.4), (-1, -.3, -.8), 3)
    limb(ra, 'bigarm', [(-6, 2, 0), (-8.6, 9.6, 1), (-7.4, 18.4, -.6)], [4, 4.6], raw, joint=raw)
    fist = ra.child('fist', (-7.4, 18.6, -.6))
    fist.mid(5, 4, 5, hide(ROT, .5))
    for i, x in enumerate((-2, 0, 2)):
        limb(fist, 'talon', [(x, 1.4, -1), (x * 1.25, 5, -2.6), (x * 1.1, 9.4, -.6)], [1.7, 1.1], bones(.12), hinge=[('attack', 'x', -24), ('sway', 'x', 6, .13, i)])
    limb(fist, 'talon', [(2.2, 0, .6), (4.6, 2.4, .6), (4, 5.6, -.6)], [1.5, 1], bones(.12))
    limb(ra, 'elbow_blade', [(-9.2, 9, 1.4), (-11, 5.6, 5), (-10.6, 0, 8.4)], [2.2, 1.3], bones(.15))
    for y in (12, 15):
        spike(ra, (-9.6, y, .8), (-1, -.5, .6), 4, 1.5)
    # chest torn open
    for i in range(3):
        for x in (-1, 1):
            limb(b, 'rib', [(x * 3.8, 2.6 + 2.6 * i, -1.6), (x * 4.6, 2.8 + 2.6 * i, -4), (x * 2.4, 3.6 + 2.6 * i, -5.4)], [1.1, .9], bones(.2), hinge=[('sway', 'y', x * 5, .1, i)])
    b.child('heart', (0, 5.4, -2.2)).anim('pulse', 'x', .12, .3).mid(3, 4, 2, core(TEAL))
    for i, (x, y, to) in enumerate(((2.6, 1.6, (.7, -.8, 1)), (-2, 2.6, (-.6, -.8, 1)), (1, 6.4, (.4, -.1, 1)))):
        tentacle(b, (x, y, 1.8), to, 6, 3, 2.3, .8, (17, 5 * np.sign(x)), 11, i * 2, tip='bone')
    for y in (.6, 3.4, 6.2, 9):
        spike(b, (0, y, 1.8), (0, -.5, 1), 4, 1.7)
    tumour(la, (6.4, .6, 0), 2.3, sac(), .08, 2)
    for x in (4.8, 6.2, 7.6):
        claw(la, (x, 11.6, -.6), (0, 1, -.25), 4, 1.2)
    return m


@mob('infected_zombie')
def zombie3():
    m = zombie(3, 33, (166, 156, 182), 1.28, .78, [(0, 5, 0, 7)], arms=(-20, -20), glow=.05, vein=.07)
    m.hide('head', 'right_arm', 'left_arm', 'right_leg', 'left_leg')
    m.pose('body', (0, -1.5, -3), (34, 0, 0), (1.15, 1.05, 1.3)).pose('head', (0, 1, -5))
    m.pose('right_arm', (-.6, 1, -3.6), (-26, 6, 0)).pose('left_arm', (.6, 1, -3.6), (-26, -6, 0))
    b, h = m.on('body'), m.on('head')
    raw, dark = flesh(glow=.045), flesh(vein=.13, necro=.1, bias=-.07, glow=.03)
    # eyeless elongated skull
    h.box(-3, -5, -3, 6, 5, 7, raw, .2)
    s = h.child('skull', (0, -4, -1), (14, 0, 0))
    s.box(-3, -3.4, -9, 6, 5, 9, bone(-.1, .9, .14)).box(-3.5, -4.4, -4, 7, 6, 8, chitin(3, .2), .1).box(-2.5, -3.4, 3.6, 5, 4, 5, chitin(3, .2)).box(-2, -1.6, -11, 4, 3, 2, bone(.2, 1, .1))
    for x in (-1, 1):
        fang_row(s, (x * 2.95, 1.5, -5.6), (0, 90 * x, 0), 7, 3, 2)
        for k in range(3):
            eye(s, (x * (2.9 - .2 * k), -1.8 - .5 * k, -4.6 - 1.9 * k), (x, -.3, -.5), 2 if k == 0 else 1, lid=False)
        limb(s, 'crest', [(x * 3, -3, 2), (x * 5.4, -5.4, 6), (x * 4.6, -9.4, 9.6)], [2.2, 1.3], bones(.12))
        for k in range(3):
            tentacle(h, (x * (1.2 + k * .8), -1.6 + k * .5, 3.6), (x * (.3 + .25 * k), .1 + .3 * k, 1), 5, 3, 1.7, .7, (-13, 4 * x), 12, k * 1.4 + x, dark)
    fang_row(s, (0, 1.4, -10.9), (0, 0, 0), 4, 3, 1)
    j = h.child('jaw', (0, -2, -1.6), (30, 0, 0)).anim('attack', 'x', 24).anim('sway', 'x', 4, .17).anim('aggro', 'x', 10)
    for x in (-1, 1):
        q = j.child('mandible', (x * 2, .4, 0), (0, x * -7, 0)).anim('attack', 'y', x * -20)
        q.box(-1, -.8, -9, 2, 2, 9, hide(ROT, .6))
        fang_row(q, (0, -.7, -4.6), (0, 90 * x, 0), 8, 2, 2, up=True)
        limb(q, 'hook', [(0, 0, -8.6), (0, -.8, -11), (-x * .8, -3, -11.8)], [1.4, .9], bones(.15))
    tentacle(j, (0, -.4, -2), (0, 0, -1), 5, 3, 1.6, .7, (9, 5), 15, tip='bone')
    # spine
    for i, y in enumerate((-.4, 2.4, 5.2, 8, 10.6)):
        plate(b, (0, y, 2), (68, 0, 0), (7, 9, 8, 7, 5)[i], 2, 4, .22)
        spike(b, (0, y, 2.4), (0, -.75, 1), (6, 9, 8, 6, 4)[i], 2.2, -7)
        for x in (-1, 1):
            spike(b, (x * 2.8, y + .4, 2.2), (x * .8, -.6, 1), 4, 1.4)
    for i in range(4):
        for x in (-1, 1):
            limb(b, 'rib', [(x * 3.6, 2.6 + 2.2 * i, 1), (x * 5.6, 3.6 + 2.2 * i, -1), (x * 2, 5 + 2.2 * i, -3.4)], [1.1, .9], bones(.15))
    b.child('heart', (0, 6, -1.8)).anim('pulse', 'x', .12, .3).mid(4, 5, 2, core(TEAL))
    for x in (-1, 1):
        a = m.on('right_arm' if x < 0 else 'left_arm')
        tumour(a, (x * 6, 1.4, 0), 3, raw, .03, x)
        plate(a, (x * 7, -.4, 0), (0, 0, x * 32), 5, 3, 6, .25)
        spike(a, (x * 7.4, -1.6, 0), (x, -1.2, .2), 6, 2)
        # arm ends in a scythe
        limb(a, 'arm', [(x * 6, 2, 0), (x * 10, 9, 3.4), (x * 8, 18, -2)], [3.2, 2.7], lambda i, n: raw if i == 0 else chitin(3, .2), joint=raw)
        limb(a, 'scythe', [(x * 8, 17.4, -1.6), (x * 8, 14, -8), (x * 7.2, 17.4, -15), (x * 6.4, 24, -19)], [3, 2.6, 1.6], bones(.14), hinge=[('attack', 'x', -30), ('sway', 'x', 4, .1, x)])
        for q in (-1.2, 1.2):
            claw(a, (x * 8 + q, 18.6, -1.6), (q * .1, 1, -.3), 5, 1.2)
        # digitigrade legs
        l = m.on('right_leg' if x < 0 else 'left_leg')
        limb(l, 'leg', [(x * 2.2, 10.6, 0), (x * 3.8, 14.6, -5), (x * 3.8, 19, 3), (x * 3.8, 23, -.6)], [4.2, 3, 2.4], lambda i, n: (raw, chitin(3, .2), dark)[i], joint=raw)
        for q in (-1.3, 0, 1.3):
            claw(l, (x * 3.8 + q, 22.8, -1), (q * .22, .12, -1), 5, 1.4)
        claw(l, (x * 3.8, 22.4, 0), (0, .3, 1), 3, 1.2)
        spike(l, (x * 4, 14, -5.6), (x * .3, -.7, -1), 4, 1.5)
        # whips
        tentacle(b, (x * 3, 1.4, 2), (x * 1.1, -.7, .7), 7, 4, 2.7, .9, (15, 7 * x), 10, x, dark, 'bone', attack=-13)
        tentacle(b, (x * 3, 5, 2), (x * 1.1, .1, .9), 6, 4, 2.4, .9, (15, 6 * x), 10, x + 2, dark, 'bone', attack=-13)
    return m


@mob('infected_zombie')
def zombie4():
    v = VIOLET
    m = zombie(4, 34, (150, 140, 160), 1.6, .62, [(3, -4, -4, 3)], arms=(-14, -14), glow=.05, vein=.07, glow_mat=v)
    m.hide('body', 'right_arm', 'left_arm', 'right_leg', 'left_leg')
    m.pose('head', (7.4, -3.4, -4.5), (8, -14, 24), .9)
    m.pose('body', (0, -4, 0), (12, 0, 0)).pose('right_arm', (-4, -5.4, -2)).pose('left_arm', (4, -5.4, -2)).pose('right_leg', (-2.4, 0, 0)).pose('left_leg', (2.4, 0, 0))
    b, h = m.on('body'), m.on('head')
    raw = flesh(glow=.05, glow_mat=v)
    dark = flesh(vein=.13, necro=0, bias=-.08, glow=.03, glow_mat=v)
    # what is left of the host hangs off the left shoulder
    eye(h, (-2.6, -8.4, -2), (-.3, -.4, -1), 3)
    tumour(h, (0, -8, 1), 2.6, raw, .05)
    for x in (-1.4, .2, 1.6):
        tentacle(h, (x, -1.4, -3.8), (0, 1, -.35), 4, 2, 1.1, .6, (-9, 0), 13, x)
    # torso split by a vertical mouth
    for x in (-1, 1):
        c = b.child('chest', (x * 5.8, 4, 0), (0, x * 18, x * -5)).anim('attack', 'y', x * 16).anim('aggro', 'y', x * 7).anim('sway', 'y', x * 2.5, .1)
        c.mid(7, 14, 10, raw).mid(8, 10, 8, raw, .2)
        for i in range(5):
            y = -5.6 + 2.8 * i
            limb(c, 'chest_tooth', [(x * -2.4, y, -4.6), (x * -2, y + .2, -8), (x * -5.6, y + .6, -9)], [1.8, 1.2], bones(.15))
        plate(c, (x * 2.4, -4.6, -4.4), (16, 0, x * -6), 6, 6, 3, .3, glow_mat=v)
        plate(c, (x * 2.6, 1.4, -4.6), (4, 0, x * -4), 5, 5, 3, .3, glow_mat=v)
        for i in range(3):
            limb(c, 'rib', [(x * 3.4, -3 + 4 * i, 2), (x * 6, -1.6 + 4 * i, -1), (x * 4.4, 0 + 4 * i, -5)], [1.7, 1.2], bones(.12))
    b.box(-4, -3, -1, 8, 14, 6, dark)
    b.child('gullet', (0, 4, -2)).box(-3, -6.5, -1, 6, 13, 2, maw)
    hc = b.child('heart', (0, 4, -3.4)).anim('pulse', 'x', .1, .24)
    hc.mid(4, 6, 3, core(v)).mid(5, 4, 2, core(v))
    b.box(-4.5, 10, -3.5, 9, 4, 7, raw)
    # small parasite skull sunk between the shoulders
    k = b.child('crown', (-1.6, -5.4, -4)).anim('look', 'x', .7).anim('attack', 'x', 24).anim('twitch', 'z', 14, .1, 5)
    k.box(-3.5, -3, -6, 7, 6, 8, bone(-.2, .9, .12))
    plate(k, (0, -3.2, -2), (6, 0, 0), 8, 2, 8, .3, glow_mat=v)
    k.child('grin', (0, 3, -5.95)).box(-3.5, -1.4, 0, 7, 4, 0, teeth(2), faces=('north',))
    j = k.child('jaw', (0, 3, -.6), (26, 0, 0)).anim('attack', 'x', 26).anim('sway', 'x', 4, .16)
    j.box(-3, 0, -5.4, 6, 2, 6, raw)
    fang_row(j, (0, .1, -5.3), (0, 0, 0), 6, 2, 1, up=True)
    for x in (-1, 1):
        eye(k, (x * 1.9, -1, -5.9), (x * .3, 0, -1), 2, lid=False)
        eye(k, (x * 3.5, -.6, -3.4), (x, 0, -.5), 2, lid=False)
        limb(k, 'horn', [(x * 3, -2.4, -1), (x * 6.4, -6, -1), (x * 6, -11, -4)], [2.8, 1.7], bones(.1))
        limb(k, 'horn', [(x * 1.4, -3.4, 0), (x * 2.6, -8, 2), (x * 2, -12.6, 1)], [2.2, 1.3], bones(.1))
    # back
    tumour(b, (0, -1.6, 4), 7, raw, .02, squash=.8)
    for i, y in enumerate((-4.6, -.4, 3.8, 8)):
        plate(b, (0, y, 7.6 - i * .6), (62, 0, 0), (13, 14, 12, 9)[i], 3, 5, .3, glow_mat=v)
        spike(b, (0, y, 8), (0, -.9, 1), (12, 13, 10, 7)[i], 3, -7)
        for x in (-1, 1):
            spike(b, (x * 4.6, y + .4, 7.6), (x * .7, -.8, 1), (8, 8, 6, 5)[i], 2.2, -5)
    for x in (-1, 1):
        for i, y in enumerate((-2, 4)):
            tentacle(b, (x * 5, y, 5.6), (x, -.6 + .6 * i, .9), 8, 4, 3.4, 1, (14, 6 * x), 9, i * 2 + x, dark, 'bone', attack=-12)
        l = m.on('right_leg' if x < 0 else 'left_leg')
        limb(l, 'leg', [(x * 2.4, 8, 0), (x * 3.4, 15.6, -2.6), (x * 3, 23, .4)], [6.4, 5.6], lambda i, n: raw if i == 0 else chitin(3, .28, glow_mat=v), joint=raw)
        l.box(x * 3 - 3.5, 21, -4, 7, 3, 7, chitin(3, .25, glow_mat=v))
        for q in (-2.2, 0, 2.2):
            claw(l, (x * 3 + q, 22.6, -3.6), (q * .15, .16, -1), 4, 1.8)
        spike(l, (x * 3.6, 14.6, -5.4), (x * .3, -.8, -1), 6, 2.2)
    # right arm: siege club
    a = m.on('right_arm')
    tumour(a, (-7, 1, 0), 5.4, raw, .03)
    plate(a, (-8.6, -3, 0), (0, 0, -30), 9, 4, 10, .3, glow_mat=v)
    for z, l in ((-3, 8), (0, 11), (3, 8)):
        spike(a, (-9, -4.4, z), (-1, -1.3, z * .08), l, 2.8)
    limb(a, 'club', [(-7, 2, 0), (-12, 10, 2), (-11, 21, -3)], [6.4, 7.4], lambda i, n: raw if i == 0 else dark, joint=raw)
    f = a.child('maul', (-11, 23, -3.4), (10, 0, 0))
    f.mid(10, 9, 10, chitin(3, .3, glow_mat=v)).mid(8, 11, 8, raw)
    for d in ((-1, -.2, 0), (-1, .6, -.6), (-.8, .5, .8), (0, .2, -1), (0, 1, -.4), (.8, .8, -.4), (.2, 1, .7), (1, .1, .2), (0, -.2, 1)):
        q = np.array(d) / np.linalg.norm(d)
        spike(f, q * 4.4, d, 6, 2.6)
    # left arm: a knot of tentacles
    a = m.on('left_arm')
    tumour(a, (7, 2, 0), 4.6, raw, .04, 2)
    plate(a, (8.4, -1.6, 0), (0, 0, 30), 7, 3, 8, .3, glow_mat=v)
    spike(a, (8.6, -2.8, 0), (1, -1.2, 0), 8, 2.6)
    for i, (x, z, to) in enumerate(((6, -2, (.2, 1, -.4)), (9.4, -1, (.6, 1, -.2)), (8, 2, (.3, 1, .4)), (5.4, 1.4, (0, 1, .1)))):
        tentacle(a, (x, 4, z), to, 7, 4, 3.6, 1, (-9, (-4, 5, 3, -3)[i]), 9, i * 1.7, dark if i % 2 else raw, 'bone', attack=-14)
    return m


# ================================================================ spider
SPIDER_LEGS = [(s + n, x, i) for s, x in (('right_', -1), ('left_', 1)) for i, n in enumerate(('hind_leg', 'middle_hind_leg', 'middle_front_leg', 'front_leg'))]


def spider(n, seed, tint, size, cover, spots, **k):
    m = Model(f'stage{n}', 'spider', seed, tint, size)
    m.skin = infect(cover, spots, **k)
    swing, step = (0, PI, PI / 2, PI * 1.5), (0, PI, PI / 2, PI * 1.5)
    for b, x, i in SPIDER_LEGS:
        m.anim(b, 'walk', 'y', x * 23, 1.3324, swing[i]).anim(b, 'step', 'z', -x * 23, .6662, step[i]).anim(b, 'sway', 'z', x * 1.2, .1, i + x)
    m.anim('head', 'look', 'x', 1).anim('head', 'attack', 'x', -22)
    m.anim('body1', 'pulse', 'x', .015 + .005 * n, .14).anim('body1', 'sway', 'x', 2, .09)
    return m


def shin(m, bone_name, x, at, to, length=6, w=1.6, bend=0):
    """Spike placed in the leg's own space, where the leg runs along x and its foot is at x=15."""
    return spike(m.roots[bone_name], (x * at[0], at[1], at[2]), (x * to[0], to[1], to[2]), length, w, bend)


@mob('infected_spider')
def spider1():
    m = spider(1, 41, (226, 212, 226), 1, .34, [(3, 11, 8, 5), (-4, 13, 12, 4), (2, 12, -6, 3.4), (-3, 17, 5, 3)])
    a, h = m.on('body1'), m.on('head')
    egg(a, (2.6, 11, 9.4), 2, 0, VENOM)
    egg(a, (-2.4, 11, 6.4), 1.5, 2, VENOM)
    egg(a, (-3.6, 11.6, 11), 1.6, 4, VENOM)
    tumour(a, (4.6, 13.4, 5), 1.9, flesh(glow=.05), phase=1)
    eye(a, (0, 11.2, 13.6), (0, -.8, .8), 3)
    for i, (x, y, z, to) in enumerate(((1, 11, 5, (.3, -1, .3)), (-4.6, 13, 8, (-1, -.7, .2)), (0, 14, 15, (.2, -.4, 1)))):
        tentacle(a, (x, y, z), to, 4, 3, 1.9, .8, (16, 4), 12, i * 2)
    for x in (-1, 1):
        limb(h, 'fang', [(x * 2.2, 17.6, -10.6), (x * 3, 19, -13), (x * 1.6, 22, -13.4)], [1.9, 1.2], bones(.2), hinge=[('attack', 'x', -30), ('sway', 'y', x * 6, .2)])
    tumour(h, (2.4, 11.4, -6), 1.7, flesh(glow=.05), phase=3)
    eye(h, (2, 10.6, -7.8), (.2, -.5, -1), 2)
    for b, x, i in SPIDER_LEGS:
        if (i + (x > 0)) % 2:
            shin(m, b, x, (7, -.8, 0), (.5, -1, 0), 3, 1.2)
    return m


@mob('infected_spider')
def spider2():
    m = spider(2, 42, (208, 190, 212), 1.16, .46, [(0, 11, 9, 7), (-4, 15, 5, 4), (0, 12, -8, 4)], glow=.04)
    a, h = m.on('body1'), m.on('head')
    raw = flesh(glow=.045)
    # venom glands swell out of the abdomen
    egg(a, (0, 10, 10.6), 3.7, 0)
    egg(a, (4.4, 12, 7.4), 2.6, 1.6)
    egg(a, (-4.4, 12, 8.4), 2.7, 3.2)
    egg(a, (3.4, 11.4, 14), 2, 4.6)
    egg(a, (-3, 11.4, 14.6), 2.1, .8)
    tumour(a, (0, 11.4, 4.4), 3, raw, .04)
    for i, (x, z, l) in enumerate(((0, 3.8, 7), (-2.6, 5, 5), (2.6, 5, 5), (0, 7, 8))):
        spike(a, (x, 9.8, z), (x * .2, -1, .25), l, 2, -6)
    # slime nozzle over the back
    limb(a, 'nozzle', [(0, 14, 14), (0, 11, 19), (0, 4, 20), (0, .6, 15)], [3.6, 3, 2.6], raw, sway=5, hinge=[('attack', 'x', -16)])[-1].child('spout', (0, 4.6, 0)).box(-2, -.4, -2, 4, 2, 4, chitin(2, .3)).box(-1, 1.2, -1, 2, 1, 2, core(VENOM))
    for i, (x, y, z, to) in enumerate(((-4.8, 14, 11, (-1, -.4, .5)), (4.8, 14, 11, (1, -.4, .5)), (3, 16, 14.6, (.5, .1, 1)), (-3, 16, 14.6, (-.5, .1, 1)))):
        tentacle(a, (x, y, z), to, 5, 3, 2.2, .8, (16, 4 * np.sign(x)), 12, i * 1.8, tip='bone' if i < 2 else None)
    for x in (-1, 1):
        limb(h, 'fang', [(x * 2.4, 17.6, -10), (x * 4.4, 19, -14), (x * 2.4, 23, -15.6)], [2.6, 1.7], bones(.18), hinge=[('attack', 'x', -34), ('sway', 'y', x * 6, .2)])
        limb(h, 'mandible', [(x * 3.6, 16, -9.6), (x * 7, 15.6, -13), (x * 4, 15, -17.6)], [2, 1.2], bones(.18), hinge=[('attack', 'y', x * 30), ('sway', 'y', x * 7, .26)])
        eye(h, (x * 3.9, 13.4, -8.8), (x, -.2, -.7), 3)
    tumour(h, (0, 11, -6), 3, raw, .04)
    eye(h, (0, 10, -9), (0, -.3, -1), 4)
    for b, x, i in SPIDER_LEGS:
        shin(m, b, x, (6, -.8, 0), (.45, -1, 0), 4, 1.5)
        shin(m, b, x, (10, -.8, 0), (.5, -1, 0), 3, 1.3)
        m.roots[b].box(-15 if x < 0 else 12, -1, -1, 3, 2, 2, bone(.2, .8, .1), .12)
        shin(m, b, x, (14.6, 0, 0), (1, .2, 0), 4, 1.5)
    return m


@mob('infected_spider')
def spider3():
    m = spider(3, 43, (176, 158, 186), 1.32, .80, [(0, 12, 8, 9)], glow=.05, vein=.07)
    m.hide('head', 'right_front_leg', 'left_front_leg')
    m.pose('body1', (0, -1.5, 0), (12, 0, 0)).pose('head', (0, -1.6, -1))
    a, h, t = m.on('body1'), m.on('head'), m.on('body0')
    raw, dark = flesh(glow=.045), flesh(vein=.13, necro=.05, bias=-.07, glow=.03)
    # armoured abdomen
    for i, z in enumerate((4.4, 7.4, 10.4, 13.4)):
        w, y = (10, 12, 11, 9)[i], (10.8, 10, 10.4, 11.6)[i]
        plate(a, (0, y, z), (16, 0, 0), w, 3, 4, .28)
        spike(a, (0, y - 1.2, z + .6), (0, -1, .5), (7, 9, 8, 6)[i], 2.4, -8)
        for x in (-1, 1):
            spike(a, (x * w * .4, y - .6, z + .6), (x * .8, -1, .5), (5, 6, 5, 4)[i], 1.7, -6)
    for x in (-1, 1):
        egg(a, (x * 5.4, 15, 7), 2.3, x)
        egg(a, (x * 5, 15.4, 11.6), 2.1, x + 2)
        egg(a, (x * 3, 18.4, 9.4), 2, x + 4)
    # scorpion tail
    tail = limb(a, 'tail', [(0, 13, 14), (0, 9, 20), (0, 1, 23), (0, -7, 20), (0, -11, 13), (0, -10, 7)], [4.6, 4, 3.6, 3.2, 3], lambda i, n: chitin(2, .3) if i % 2 == 0 else raw,
                hinge=[('attack', 'x', 30), ('sway', 'y', 7, .08), ('aggro', 'x', 6)], sway=3, joint=raw)[-1]
    g = tail.child('gland', (0, 6.4, 0), (22, 0, 0)).anim('pulse', 'x', .07, .2)
    g.mid(5, 5, 5, sac()).mid(4, 6, 4, sac())
    limb(g, 'stinger', [(0, 2.4, 0), (0, 6, .6), (0, 10, -1.6)], [2.4, 1.4], bones(.1))
    # head: four mandibles round a glowing throat
    h.box(-4, 10.6, -10, 8, 8, 8, raw)
    h.box(-4.5, 9.6, -9, 9, 4, 8, chitin(3, .25)).box(-2.5, 14, -10.5, 5, 4, 1, maw)
    h.child('throat', (0, 16, -10.6)).anim('pulse', 'x', .1, .25).mid(3, 2, 1, core(VENOM))
    for x in (-1, 1):
        limb(h, 'fang', [(x * 2.6, 17.4, -9), (x * 5.4, 20, -14), (x * 2.6, 24.4, -17.4)], [3, 2], bones(.14), hinge=[('attack', 'x', -34), ('sway', 'y', x * 6, .2)])
        limb(h, 'mandible', [(x * 3.8, 14.6, -9), (x * 9, 14.6, -13), (x * 8, 14, -19), (x * 3, 13.6, -22.6)], [2.8, 2.3, 1.4], bones(.12), hinge=[('attack', 'y', x * 34), ('sway', 'y', x * 7, .26), ('aggro', 'y', -x * 14)])
        for k, (ex, ey, ez, s) in enumerate(((1.7, 11.8, -10.2, 3), (3.9, 12.6, -8.6, 2), (4.3, 11, -6.4, 2), (1.2, 9.6, -8.6, 2))):
            eye(h, (x * ex, ey, ez), (x * (.15, .8, 1, .2)[k], (-.1, -.1, -.3, -1)[k], (-1, -1, -.4, -.8)[k]), s, lid=k < 2)
        limb(h, 'horn', [(x * 3.6, 10, -5), (x * 6.4, 6, -5), (x * 6, 1.6, -9)], [2.4, 1.5], bones(.12))
        # front legs have become raised scythes
        l = m.on(('right_' if x < 0 else 'left_') + 'front_leg')
        limb(l, 'scythe', [(x * 4, 14, -1), (x * 9, 4, -5), (x * 11, -1, -14), (x * 9.4, 8, -21), (x * 7.4, 16, -23)], [3, 2.8, 2.6, 1.5], lambda i, n: (raw, chitin(3, .25), bone(0, .6, .2), bone(.6, 1, 0))[i],
             joint=raw, hinge=[('attack', 'x', -44), ('sway', 'x', 4, .1, x), ('aggro', 'x', 8)])
        tentacle(t, (x * 2.6, 13, 0), (x * .8, -1, .2), 6, 3, 2.3, .8, (15, 7 * x), 11, x, dark, 'bone', attack=-12)
        tentacle(a, (x * 4.6, 14, 13), (x * .8, -.2, .8), 6, 3, 2.3, .8, (15, 5 * x), 11, x + 2, dark, 'bone')
    for b, x, i in SPIDER_LEGS:
        if 'front_leg' == b.split('_', 1)[1]:
            continue
        r = m.roots[b]
        r.box(-9 if x < 0 else 2, -1.5, -1.5, 7, 3, 3, chitin(3, .22), .1)
        r.box(-16 if x < 0 else 11, -1, -1, 5, 2, 2, bone(.2, .8, .1), .1)
        for at, l in ((3, 4), (6, 6), (9, 4)):
            shin(m, b, x, (at, -1.4, 0), (.5, -1, 0), l, 1.7)
        shin(m, b, x, (15.4, 0, 0), (1, .1, 0), 5, 1.8)
    return m


@mob('infected_spider')
def spider4():
    v = VIOLET
    m = spider(4, 44, (150, 130, 164), 1.6, 1.1, [(0, 13, 6, 12)], glow=.05, vein=.08, glow_mat=v)
    m.hide('head', *(b for b, _, _ in SPIDER_LEGS))
    m.pose('body0', (0, -7, 0)).pose('body1', (0, -7, 1), (14, 0, 0), 1.25).pose('head', (0, -7, 0))
    for b, _, _ in SPIDER_LEGS:
        m.pose(b, (0, -7, 0))
    a, h, t = m.on('body1'), m.on('head'), m.on('body0')
    raw = flesh(glow=.05, glow_mat=v)
    dark = flesh(vein=.13, necro=0, bias=-.08, glow=.03, glow_mat=v)
    # abdomen: one huge eye that never closes
    lids = a.child('great_eye', (0, 9.6, 9.6), look((0, -1, .42))).anim('sway', 'x', 4, .05).anim('sway', 'y', 5, .037)
    lids.box(-4.5, -4.5, -2, 9, 9, 4, eyeball(IRIS))
    lids.box(-3.5, -3.5, -2.8, 7, 7, 1, eyeball(IRIS))
    for x in (-1, 1):
        a.child('lid', (x * 5.2, 10.4, 9), (0, 0, x * 24)).anim('sway', 'z', x * 7, .05).mid(3, 5, 12, raw)
        a.child('lid', (0, 10.6, 9 + x * 5.6), (x * -20, 0, 0)).mid(10, 5, 3, raw)
        for z in (4, 7, 10, 13):
            spike(a, (x * 5.8, 9.6, z), (x * .9, -1, .15), 7 if 5 < z < 12 else 5, 2.2, -8)
        egg(a, (x * 5.6, 15, 6.6), 2.4, x, v)
        egg(a, (x * 5.4, 15.4, 12), 2.2, x + 2, v)
        egg(a, (x * 2.6, 18.6, 9.4), 2.4, x + 4, v)
        # twin tails
        tail = limb(a, 'tail', [(x * 2.4, 13, 14), (x * 7, 7, 20), (x * 9.4, -2, 21), (x * 8.4, -10, 16), (x * 6, -13, 8)], [4, 3.6, 3.2, 2.8], lambda i, n: chitin(2, .3, glow_mat=v) if i % 2 == 0 else raw,
                    hinge=[('attack', 'x', 28), ('sway', 'y', 7, .08, x)], sway=3, joint=raw)[-1]
        g = tail.child('gland', (0, 8.4, 0), (20, 0, 0)).anim('pulse', 'x', .07, .2, x)
        g.mid(4, 5, 4, sac(v, NECRO))
        limb(g, 'stinger', [(0, 2, 0), (0, 6, .6), (0, 9.6, -1.6)], [2.2, 1.3], bones(.1))
        for i, z in enumerate((5, 10)):
            tentacle(a, (x * 4.6, 15.6, z + 3), (x, .2 - .4 * i, .5), 6, 4, 2.8, .9, (13, 5 * x), 11, x + i * 2, dark, 'bone')
    # a torso has grown where the head was
    t.box(-3.5, 9, -5, 7, 9, 7, raw)
    u = h.child('torso', (0, 12, -4), (12, 0, 0)).anim('attack', 'x', 16).anim('sway', 'x', 2.5, .08).anim('sway', 'z', 2, .063)
    u.box(-4, -9, -3, 8, 10, 6, raw).box(-6, -16, -4, 12, 8, 8, raw).box(-5, -15.4, -5, 10, 6, 2, chitin(3, .3, glow_mat=v))
    u.child('heart', (0, -5, -3)).anim('pulse', 'x', .12, .26).mid(4, 5, 2, core(v))
    for i in range(4):
        for x in (-1, 1):
            limb(u, 'rib', [(x * 3.8, -7.4 + 2.1 * i, -1), (x * 5, -7 + 2.1 * i, -4), (x * 1.8, -6.4 + 2.1 * i, -5.6)], [1.2, .9], bones(.14), hinge=[('sway', 'y', x * 4, .1, i)])
    for i, y in enumerate((-14, -10, -6, -2)):
        plate(u, (0, y, 4), (70, 0, 0), (10, 10, 8, 7)[i], 3, 4, .3, glow_mat=v)
        spike(u, (0, y, 4.6), (0, -.8, 1), (11, 10, 8, 6)[i], 2.6, -7)
    # head
    k = u.child('face', (0, -16, -1.6)).anim('look', 'x', .8).anim('attack', 'x', 14).anim('twitch', 'z', 16, .1)
    k.box(-3.5, -6.6, -5, 7, 7, 7, bone(-.2, .8, .14))
    plate(k, (0, -7, -1.4), (8, 0, 0), 8, 2, 8, .3, glow_mat=v)
    for x in (-1, 1):
        for i, (ex, ey, s) in enumerate(((1.8, -4.4, 2), (1.2, -6, 1), (2.8, -2.6, 1))):
            eye(k, (x * ex, ey, -5), (x * .2, 0, -1), s, lid=False)
        eye(k, (x * 3.5, -4, -2.6), (x, 0, -.4), 2, lid=False)
        limb(k, 'mandible', [(x * 2.6, -.8, -4), (x * 6, .6, -7), (x * 4.4, 1.6, -11.6), (x * 1, 2, -13)], [2.2, 1.8, 1.1], bones(.12), hinge=[('attack', 'y', x * 32), ('sway', 'y', x * 7, .26), ('aggro', 'y', -x * 12)])
        limb(k, 'crown', [(x * 3, -6.4, 0), (x * 7.4, -10, 1), (x * 8, -16, -2)], [2.8, 1.7], bones(.1))
        limb(k, 'crown', [(x * 1.2, -7, 1), (x * 3, -12.6, 3), (x * 2.4, -18, 2)], [2.2, 1.3], bones(.1))
        # scythe arms
        tumour(u, (x * 6.4, -13.4, 0), 3.4, raw, .03, x)
        plate(u, (x * 7.4, -15.4, 0), (0, 0, x * 30), 6, 3, 7, .3, glow_mat=v)
        spike(u, (x * 8, -16.4, 0), (x, -1.2, .2), 8, 2.4)
        limb(u, 'scythe', [(x * 7, -13, 0), (x * 13, -8, -1), (x * 13, -10, -11), (x * 12, 0, -19), (x * 9, 9, -21.6)], [3.6, 3.2, 3, 1.8], lambda i, n: (raw, chitin(3, .25, glow_mat=v), bone(0, .6, .2), bone(.6, 1, 0))[i],
             joint=raw, hinge=[('attack', 'x', -58), ('sway', 'x', 4, .1, x), ('aggro', 'x', 10)])
        limb(u, 'arm', [(x * 5, -9.6, -1), (x * 9, -5, -4), (x * 6, -4, -10.6)], [2.6, 2.2], lambda i, n: raw if i == 0 else dark, joint=raw, hinge=[('attack', 'x', -30), ('sway', 'y', x * 6, .11, x)])
        for q in (-1.1, 0, 1.1):
            claw(u, (x * 6 + q, -4, -10.8), (q * .2 - x * .2, .2, -1), 4, 1.1)
        tentacle(k, (x * 2.6, -1.4, 1.6), (x * .4, .4, 1), 5, 3, 1.8, .7, (-12, 5 * x), 12, x, dark)
    fang_row(k, (0, 0, -4.95), (0, 0, 0), 7, 3, 1)
    # eight armoured legs rebuilt longer than the host's
    for b, x, i in SPIDER_LEGS:
        l = m.on(b)
        z0 = (2, 1, 0, -1)[i]
        dz = (11, 4.5, -3.5, -10)[i]
        out = (12, 15, 15, 12)[i]
        limb(l, 'leg', [(x * 3, 15, z0), (x * out * .72, 6.4, z0 + dz * .5), (x * (out + 3), 15, z0 + dz), (x * (out + 5.4), 31, z0 + dz * 1.35)], [3.8, 3.4, 2.2],
             lambda i, n: (raw, chitin(3, .28, glow_mat=v), bone(.05, 1, .2))[i], joint=raw)
        for f, ln in ((.45, 7), (.85, 6)):
            p = np.array([x * out * .72, 6.4, z0 + dz * .5]) * (1 - f) + np.array([x * (out + 3), 15, z0 + dz]) * f
            spike(l, p - [0, 1, 0], (x * .5, -1, dz * .03), ln, 2)
    return m


# ================================================================ cocoon and carcass
@mob('cocoon')
def cocoon():
    """What a parasite spins around itself to evolve. One block wide and one and a half high; the game stretches it to fit."""
    m = Model('stage1', seed=71)
    skin = flesh(base=NECRO, vein=.12, necro=.6, glow=.03, bias=.06)
    pod = m.root('pod', (0, 24, 0))
    pod.anim('pulse', 'x', .025, .14).anim('sway', 'z', 1.2, .07)
    rows = ((0, 9, 3), (3, 13, 4), (7, 15, 6), (13, 13, 4), (17, 10, 3), (20, 6, 3))
    for i, (y, w, h) in enumerate(rows):
        ring = pod.child('ring', (0, -y, 0), (0, i * 7, 0))
        ring.box(-w / 2, -h, -w / 2, w, h, w, skin)
        ring.child('ring', (0, 0, 0), (0, 45, 0)).box(-w / 2 + .5, -h + .3, -w / 2 + .5, w - 1, h - 1, w - 1, skin, .1)
    for k in range(4):  # windows with something moving behind them
        a = k * PI / 2 + .4
        w = pod.child('window', (np.sin(a) * 7.4, -10 - k % 2 * 2, np.cos(a) * 7.4), look((np.sin(a), 0, np.cos(a))))
        w.anim('pulse', 'x', .09, .28, k * 1.4)
        w.box(-2.5, -3, -.6, 5, 6, 2, sac(AMBER, NECRO, 3.2))
    for k in range(7):  # sinews that hold it to the ground
        a = k * 2 * PI / 7
        s, c = np.sin(a), np.cos(a)
        limb(pod, 'sinew', [(s * 1.5, -23.6, c * 1.5), (s * 5.6, -20, c * 5.6), (s * 8.1, -12, c * 8.1), (s * 7.6, -4, c * 7.6), (s * 10.5, .2, c * 10.5)],
             [1.4, 1.7, 1.8, 1.5], flesh(vein=.16, necro=.3))
    for k in range(5):
        a = k * 2 * PI / 5 + .5
        s, c = np.sin(a), np.cos(a)
        rib(pod, (s * 6.6, -5 - k % 2 * 3, c * 6.6), (s, -1.1, c), 3, 2, 1.3, -20)
    for k in range(3):
        a = k * 2 * PI / 3 + 1
        tentacle(pod, (np.sin(a) * 1.6, -22.6, np.cos(a) * 1.6), (np.sin(a) * .8, -1, np.cos(a) * .8), 3, 2, 1.6, .7, (22, 0), 16, k * 2)
    return m


@mob('carcass')
def carcass():
    """Leftovers of any mob, one block long. The game makes it as big as the mob was."""
    m = Model('stage1', seed=72)
    b = m.root('heap', (0, 24, 0))
    meat, rot = flesh(vein=.06, necro=.5), flesh(base=NECRO, vein=.1, necro=.5)
    b.box(-5, -2, -7, 10, 2, 13, rot)
    b.child('heap', (-1, -1.4, .6), (0, 16, 3)).box(-4, -2.6, -5, 8, 3, 9, meat)
    b.child('heap', (1.4, -3, 2.6), (6, -24, 0)).box(-2.5, -1.6, -2.5, 5, 2, 5, meat)
    b.child('heap', (-.6, -3.2, -5.6), (10, 12, -14)).box(-2.5, -2.2, -2.5, 5, 4, 5, meat)
    for i in range(4):
        for x in (-1, 1):
            h = 3.4 if x < 0 else 2.2 + i % 2
            limb(b, 'rib', [(x * 1.2, -3.4, -2.4 + i * 1.9), (x * 3.6, -3.4 - h, -2.6 + i * 1.9), (x * 4.4, -2 - h * .5, -2.7 + i * 1.9)], [1, .8], bones(.25))
    limb(b, 'spine', [(0, -3.8, -4), (.3, -4.2, 0), (-.2, -4, 4), (.8, -2.6, 8)], [1.4, 1.4, 1.1], bones(.3))
    spike(b, (3.8, -1.4, 4.6), (1, -.5, .6), 4, 1.3)
    spike(b, (-4, -1.4, -5), (-1, -.4, -.5), 4, 1.3)
    return m
