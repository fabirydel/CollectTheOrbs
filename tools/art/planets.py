"""Draws the maps of the planets that drift through the background (android/assets/res/sky): noise and physics only, no
source images. A map is 2048 x 1024: red = how light the ground is, green = its height (the shader turns it into relief).

Run from the repo root:  python3 tools/art/planets.py [NAME ...]
"""
import os, sys
import numpy as np
from PIL import Image
from scipy.ndimage import map_coordinates, gaussian_filter, distance_transform_edt

OUT = os.environ.get('SKY_OUT') or os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'android', 'assets', 'res', 'sky')
W, H = 2048, 1024
F = np.float32
lon, lat = [a.astype(F) for a in np.meshgrid((np.arange(W) + .5) / W * 2 * np.pi, np.pi / 2 - (np.arange(H) + .5) / H * np.pi)]


def ball(lon, lat):
    return np.stack([np.cos(lat) * np.sin(lon), np.sin(lat), np.cos(lat) * np.cos(lon)]).astype(F)


P = ball(lon, lat)


def noise(r, p, f):
    g = r.normal(0, 1, (32, 32, 32)).astype(F)
    return map_coordinates(g, (p * f + r.uniform(0, 32, (3, 1, 1))).astype(F).reshape(3, -1), order=2, mode='grid-wrap', prefilter=False).reshape(p.shape[1:]) * 1.9


def norm(v):
    return (v - v.mean()) / v.std()


def fbm(r, p, f, n=9, gain=.55):
    return norm(sum(gain ** i * noise(r, p, f * 2 ** i) for i in range(n)))


def ridged(r, p, f, n=8, gain=.55):
    out, w = 0, 1
    for i in range(n):
        v = np.clip(1 - np.abs(noise(r, p, f * 2 ** i)), 0, 1) ** 2
        out = out + gain ** i * v * w
        w = np.clip(v * 1.6, 0, 1)
    return norm(out)


def warp(r, p, f, k, n=5):
    return p + k * np.stack([fbm(r, p, f, n) for _ in range(3)])


def ss(a, b, v):
    t = np.clip((v - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def stretch(p, k):
    return p * np.array([1, k, 1], F)[:, None, None]


def craters(r, n, rmin, rmax, h, tone):
    for R in np.sort((rmin ** -1.9 + r.random(n) * (rmax ** -1.9 - rmin ** -1.9)) ** (-1 / 1.9))[::-1]:
        la, lo = np.arcsin(r.uniform(-1, 1)), r.uniform(0, 2 * np.pi)
        young = R < .05 and r.random() < .03
        reach = R * (7 if young else 2.4)
        y0, y1 = [int(np.clip((np.pi / 2 - la + s * reach) / np.pi * H, 0, H)) for s in (-1, 1)]
        y1 = max(y1, y0 + 1)
        c = max(np.cos(la) - reach, 1e-3)
        half = int(min(W // 2, reach / c / (2 * np.pi) * W + 2)) if abs(la) + reach < 1.5 else W // 2
        x = np.arange(int(lo / (2 * np.pi) * W) - half, int(lo / (2 * np.pi) * W) + half) % W
        p = P[:, y0:y1][:, :, x]
        d = np.arccos(np.clip(np.tensordot(ball(lo, la), p, 1), -1, 1)) / R
        depth = min(R, .02 + .25 * R) * r.uniform(.35, 1)
        flat = .45 if R > .035 else 0                           # big ones have flat floors and a central peak
        bowl = np.where(d < 1, np.maximum(d, flat) ** 2 * 1.25 - 1, .25 * np.exp(-(d - 1) * 3.5))
        if flat:
            bowl = bowl + .3 * np.exp(-(d / .13) ** 2)
        k = np.ix_(range(y0, y1), x)
        keep = .75 * np.clip(1.15 - d, 0, 1)                    # a new crater wipes out what was there
        h[k] = h[k] * (1 - keep) + depth * bowl * (d < 2.4)
        if young:
            a = np.arctan2(p[1] - np.sin(la), np.sin((np.arctan2(p[0], p[2]) - lo)) * np.cos(la))
            s = r.uniform(0, 6.3, 4)
            ray = np.clip(.45 + .5 * np.sin(a * 5 + s[0]) * np.sin(a * 11 + s[1]) + .3 * np.sin(a * 23 + s[2]), 0, 1)
            tone[k] += .2 * np.exp(-d * .6) * (.35 + .65 * ray) * np.clip((7 - d) / 3, 0, 1)


def rock():
    r = np.random.default_rng(3)
    h = .012 * fbm(r, P, 2, 9, .6)
    tone = np.zeros((H, W), F)
    craters(r, 9000, .0045, .22, h, tone)
    sea = ss(.35, 1.1, fbm(r, warp(r, P, 1.5, .1), 1.1, 6))
    h = h * (1 - .6 * sea) + .0025 * fbm(r, P, 24, 5, .7)
    return .5 - .24 * sea + .07 * fbm(r, P, 3, 9, .65) + tone * .8, h, 9


def dust():
    r = np.random.default_rng(12)
    q = warp(r, P, 1.4, .13)
    land = fbm(r, q, 1.2, 10, .55)
    hills = ridged(r, q, 2.6)
    cut = ss(1.1, 2.4, ridged(r, warp(r, P, 2, .09), 1.1, 6))
    h = .03 * land + .014 * hills * ss(-.6, .8, land) - .05 * cut + .002 * fbm(r, P, 30, 5, .7)
    tone = np.zeros((H, W), F)
    craters(r, 900, .005, .07, h, tone)
    wind = fbm(r, stretch(warp(r, P, 2, .05), 4), 3, 7, .6)
    return .5 + .13 * land + .08 * wind - .16 * cut + .05 * hills + tone * .2 + .35 * ss(1.33, 1.42, np.abs(lat) + .03 * land), h, 8


def ice():
    r = np.random.default_rng(21)
    q = warp(r, P, 1.8, .12)
    crag = ridged(r, q, 2.2, 9, .6)
    sea = ss(.3, 1.2, fbm(r, q, 1.1, 7))
    h = .024 * crag * (1 - .75 * sea) + .012 * fbm(r, q, 2, 9, .6)
    tone = np.zeros((H, W), F)
    craters(r, 300, .005, .05, h, tone)
    return .6 + .12 * crag * (1 - .5 * sea) - .24 * sea + .06 * fbm(r, P, 5, 8, .65), h, 8


def flow(r, jets, eddies, f, steps, start):
    """carries a pattern along with the wind, like weather: returns where the air of every pixel came from"""
    psi = eddies * fbm(r, stretch(P, 1.7), f, 2, .35) * np.cos(lat) ** .5
    u = np.gradient(psi, axis=0) * H / np.pi + jets
    v = np.gradient(psi, axis=1) * W / (2 * np.pi) / np.maximum(np.cos(lat), .15)
    x, y = np.meshgrid(np.arange(W, dtype=F), np.arange(H, dtype=F))
    for _ in range(steps):
        c = [np.clip(y, 0, H - 1), x % W]
        uu, vv = [map_coordinates(a, c, order=1, mode='grid-wrap') for a in (u, v)]
        x = x - uu / np.maximum(np.cos(np.pi / 2 - y / H * np.pi), .15)
        y = np.clip(y - vv, 0, H - 1)
    return ball((x + .5) / W * 2 * np.pi, np.pi / 2 - (y + .5) / H * np.pi), np.pi / 2 - (y + .5) / H * np.pi


def storm():
    r = np.random.default_rng(34)
    q, _ = flow(r, 1.6 * np.sin(lat * 5), .16, 1.5, 34, 0)
    c = .62 * fbm(r, q, 1.7, 10, .62) + .5 * fbm(r, warp(r, q, 3, .05), 5, 7, .65) + .35 * np.cos(lat * 6) * np.cos(lat)
    cloud = ss(-.7, 1.9, c)
    return cloud ** 1.15 + .03 * fbm(r, P, 3, 8), .02 * gaussian_filter(cloud, .8), 6


def giant():
    r = np.random.default_rng(58)
    g = np.random.default_rng(5)
    jets = sum(a * np.sin(lat * k + p) for k, a, p in zip((7, 13, 21), (1.5, 1.1, .7), g.uniform(0, 6.3, 3)))
    q, la = flow(r, jets, .03, 3.6, 40, 0)
    band = sum(a * np.sin(la * k + p) for k, a, p in zip((6, 11, 19, 33, 57, 90), (.5, .42, .34, .26, .17, .1), g.uniform(0, 6.3, 6)))
    v = .52 + .2 * band + .06 * fbm(r, stretch(q, 6), 2.5, 9, .62)
    return v - .12 * ss(.9, 1.5, np.abs(lat)), .003 * v, 6


def lava():
    """a dark crust that has cracked; what glows in the cracks shares the map with the light and dark of the crust"""
    r = np.random.default_rng(71)
    q = warp(r, P, 2.2, .10)
    plates = fbm(r, q, 1.5, 8)
    crack = sum(k * np.exp(-(noise(r, warp(r, P, f, .16 / f ** .5, 6), f) / w) ** 2) * ss(-.9, .9, noise(r, P, 1.7) + b)
                for f, w, k, b in ((1.6, .075, 1, .5), (3.4, .085, .9, .25), (7, .10, .7, .1)))
    pools = ss(1.35, 2.1, fbm(r, q, 1.3, 7))
    hot = np.clip(np.maximum(crack, pools * (.55 + .2 * fbm(r, P, 9, 6))), 0, 1)
    hot = np.clip(np.maximum(hot, .9 * gaussian_filter(hot, 5, mode='wrap')) + .35 * gaussian_filter(hot, 14, mode='wrap'), 0, 1)
    h = .02 * plates + .012 * ridged(r, q, 4) - .035 * gaussian_filter(hot, 3)
    # the lower third is the crust, all above it glows
    return .54 * np.clip(.4 + .1 * plates + .06 * fbm(r, P, 8, 7, .65), 0, .7) + .62 * hot, h, 8


def cracked():
    """an ocean under ice: smooth and pale, crossed by long dark lines"""
    r = np.random.default_rng(83)
    q = warp(r, P, 1.2, .07, 6)
    lines, ridge = 0, 0
    for i in range(46):
        n = r.normal(0, 1, 3)
        n = n / np.linalg.norm(n)
        off, w = r.uniform(-.75, .75), r.uniform(.0022, .008)
        d = np.tensordot(n.astype(F), q, 1) - off
        on = ss(-.4, .5, noise(r, P, 1.3) + r.uniform(-.3, .5)) * r.uniform(.3, 1)
        lines = np.maximum(lines, on * np.exp(-(d / w) ** 2))
        ridge = ridge + on * (np.exp(-((np.abs(d) - w * .8) / (w * .45)) ** 2) - .8 * np.exp(-(d / (w * .4)) ** 2))
    chaos = ss(.7, 1.5, fbm(r, q, 1.4, 8))
    h = .0065 * np.clip(ridge, -1.5, 1.5) + .006 * fbm(r, P, 3, 9, .6) + .012 * chaos * ridged(r, P, 9, 5)
    tone = np.zeros((H, W), F)
    craters(r, 60, .006, .035, h, tone)
    return .74 - .42 * lines - .25 * chaos + .05 * fbm(r, P, 4, 9, .65) + .2 * tone, h, 9


def canyons():
    """a dry world cut by branching valleys, with fields of dunes in the plains"""
    r = np.random.default_rng(96)
    q = warp(r, P, 1.6, .16)
    high = fbm(r, q, 1.1, 9, .5)
    net = np.maximum(ss(.55, 1.0, 1 - np.abs(noise(r, warp(r, P, 1.8, .22, 7), 1.9)) * 4), .8 * ss(.5, 1, 1 - np.abs(noise(r, warp(r, P, 4, .10, 6), 4.6)) * 4) * ss(-.2, .8, high))
    steps = .5 * high + .25 * np.round(high * 3) / 3
    dunes = np.sin((q[0] * 95 + q[1] * 40 + 5 * fbm(r, P, 3, 4))) * ss(.2, 1, -high)
    h = .035 * steps - .05 * net + .0022 * dunes + .002 * fbm(r, P, 28, 5, .7)
    tone = np.zeros((H, W), F)
    craters(r, 350, .005, .05, h, tone)
    return .5 + .17 * high - .2 * net + .05 * dunes + .05 * np.sin(high * 16) + .05 * fbm(r, P, 6, 8, .65), h, 8


def maria():
    """a moon of two halves: dark plains of old lava, and bright highlands with rays"""
    r = np.random.default_rng(107)
    h = .010 * fbm(r, P, 2, 9, .6)
    tone = np.zeros((H, W), F)
    craters(r, 5200, .005, .13, h, tone)
    sea = ss(.0, .35, fbm(r, warp(r, P, 1.6, .2), .9, 8, .5))
    h = h * (1 - .82 * sea) + .012 * ridged(r, warp(r, P, 2, .1), 1.6, 6) * sea * .5
    craters(r, 700, .004, .03, h, tone)
    return .66 - .42 * sea + .06 * fbm(r, P, 3, 9, .65) + tone * 1.1, h, 9


def eyes():
    """a giant of turbulent bands with great storms, like eyes, along them"""
    r = np.random.default_rng(118)
    g = np.random.default_rng(15)
    jets = sum(a * np.sin(lat * k + p) for k, a, p in zip((5, 9, 17), (2.2, 1.5, .8), g.uniform(0, 6.3, 3)))
    q, la = flow(r, jets, .11, 3.2, 40, 0)
    band = sum(a * np.sin(la * k + p) for k, a, p in zip((5, 8, 15, 27, 48, 80), (.5, .45, .36, .28, .18, .1), g.uniform(0, 6.3, 6)))
    v = .52 + .2 * band + .09 * fbm(r, stretch(q, 3), 2.5, 9, .64)
    for lo, a, R, k in ((.8, -.38, .23, -.2), (3.1, .30, .12, .28), (4.4, -.62, .085, .3), (5.3, .62, .07, .26), (2.2, -.2, .06, .24)):
        x, y = (lon - lo + np.pi) % (2 * np.pi) - np.pi, lat - a
        d = np.hypot(x * np.cos(a) * .62, y) / R
        turn = np.arctan2(y, x * .62) + 5.5 * np.exp(-d * .9)
        rings = .5 + .5 * np.sin(d * 9 + 2 * turn + .5 * fbm(r, P, 6, 5))
        inside = 1 - ss(.75, 1.25, d)
        v = v * (1 - inside) + inside * (.5 + k * (1 - .5 * d) + .10 * rings) + .12 * np.exp(-((d - 1.2) / .16) ** 2)
    return v - .12 * ss(.9, 1.5, np.abs(lat)), .003 * v, 6


def ring():
    """across a ring, inside to outside: how much light it holds back. Every four rows are another ring"""
    r = np.random.default_rng(7)
    x = np.linspace(0, 1, 1024)

    def grit(k, f=7):
        return 1 + k * sum(.62 ** i * np.interp(x * f * 2 ** i, np.arange(1200), r.normal(0, 1, 1200)) for i in range(7))
    lines = lambda *at: sum(a * np.exp(-((x - c) / w) ** 2) for c, w, a in at)
    rows = [np.interp(x, (0, .02, .22, .27, .4, .62, .645, .655, .7, .715, .93, .95, 1), (0, .1, .22, .62, .8, .74, .7, .05, .04, .5, .42, .12, 0)) * grit(.3) * (1 - .9 * np.exp(-((x - .87) / .004) ** 2)),
            lines((.12, .006, .4), (.24, .004, .35), (.31, .005, .45), (.45, .009, .5), (.58, .004, .3), (.93, .018, .8)) + .03 * grit(.3),        # a few thin threads
            np.interp(x, (0, .05, .5, .95, 1), (0, .55, .7, .5, 0)) * grit(.22, 11),                                                          # one broad sheet
            np.interp(x, (0, .3, .32, .42, .44, .56, .58, .8, .82, .97, 1), (0, .02, .7, .75, .02, .02, .6, .55, .03, .2, 0)) * grit(.3),      # three bands
            np.interp(x, (0, .1, .75, .8, .84, .88, 1), (0, .08, .2, .75, .8, .1, 0)) * grit(.35),                                            # haze with a bright rim
            np.interp(x, (0, .03, .2, .23, .3, .33, .6, .63, .7, .73, .97, 1), (0, .75, .7, .03, .03, .5, .6, .04, .04, .4, .3, 0)) * grit(.3),
            np.clip(.42 + .5 * np.sin(x ** 1.5 * 75), 0, 1) * np.interp(x, (0, .05, .9, 1), (0, .8, .6, 0)) * grit(.2),                         # grooves
            np.interp(x, (0, .55, .6, .9, .95, 1), (0, .0, .8, .6, .1, 0)) * grit(.3)]                                                        # far out, with a wide gap
    v = np.repeat(np.clip(np.stack(rows), 0, 1), 4, 0)
    Image.fromarray((v * 255).astype(np.uint8)).convert('RGB').save(os.path.join(OUT, 'ring.png'))


def asteroid(name, seed, shape, lumps):
    """a mountain that flies: its outline and which way every piece of it faces (red, green), its hollows (blue)"""
    r = np.random.default_rng(seed)
    n = 1024
    x, y = [a.astype(F) for a in np.meshgrid((np.arange(n) + .5) / n * 2 - 1, 1 - (np.arange(n) + .5) / n * 2)]
    ground = 1 + lumps * norm(noise(r, P, .9) + .5 * noise(r, P, 1.8)) * .8 + .035 * fbm(r, P, 3, 8, .55) - .05 * np.abs(fbm(r, P, 1.6, 4))
    tone = np.zeros((H, W), F)
    dents = np.zeros((H, W), F)
    craters(r, 330, .02, .4, dents, tone)
    ground = ground + .5 * gaussian_filter(dents, 1.5)
    ground = ground / np.sqrt(((P / np.array(shape, F)[:, None, None]) ** 2).sum(0))
    ground = np.pad(ground, ((0, 0), (0, 1)), mode='wrap')
    alive, far = np.arange(n * n), np.full(n * n, np.nan, F)
    before = np.full(n * n, -1, F)
    X, Y, step = x.ravel(), y.ravel(), .012
    for z in np.arange(1.3, -1.3, -step):                        # look straight in, layer by layer, until the ground is reached
        px, py = X[alive], Y[alive]
        l = np.sqrt(px * px + py * py + z * z) + 1e-6
        u = np.arctan2(px, z) / (2 * np.pi) % 1 * W
        v = (.5 - np.arcsin(py / l) / np.pi) * H - .5
        over = map_coordinates(ground, [np.clip(v, 0, H - 1), u], order=1, prefilter=False) * .74 - l
        hit = over > 0
        far[alive[hit]] = z + step * over[hit] / (over[hit] - before[hit] + 1e-6)
        alive, before = alive[~hit], over[~hit]
    z = far.reshape(n, n)
    a = np.isfinite(z)
    idx = distance_transform_edt(~a, return_distances=False, return_indices=True)
    z = z[tuple(idx)]
    z = gaussian_filter(z, 1.1)
    gx, gy = np.gradient(z, axis=1) * n / 2, -np.gradient(z, axis=0) * n / 2
    l = np.sqrt(gx ** 2 + gy ** 2 + 1)
    hollow = np.clip(.5 + (z - gaussian_filter(z, 26)) * 7, 0, 1)
    out = np.dstack([-gx / l * .5 + .5, -gy / l * .5 + .5, hollow, np.clip(gaussian_filter(a.astype(F), .8) * 1.4 - .2, 0, 1)])
    Image.fromarray((out * 255 + .5).astype(np.uint8), 'RGBA').save(os.path.join(OUT, name + '.png'), optimize=True)


def boulder():
    asteroid('boulder', 5, (1.12, .86, .9), .16)


def shard():
    asteroid('shard', 12, (1.28, .62, .66), .20)


def sun():
    """the skin of a star: bright cells between dark lanes, a few dark spots; green = the great dark threads on it"""
    r = np.random.default_rng(131)
    cell = lambda f: np.minimum(np.abs(noise(r, warp(r, P, f * .6, .35 / f, 2), f)), 1.1) ** .7
    v = norm(cell(13) + .8 * cell(27) + .35 * cell(54))
    wide = fbm(r, warp(r, P, 1.6, .2), 1.6, 8, .6)
    spots = ss(1.7, 2.5, fbm(r, P, 3.2, 5, .5)) * (1 - ss(.6, .95, np.abs(lat)))
    thread = ridged(r, warp(r, P, 2, .2), 2.4, 8)
    return np.clip(.46 + .16 * v + .10 * wide, 0, 1) * (1 - .85 * spots), thread, .17


def spiral():
    """another galaxy seen from right above: light, and (as cover) the hot young knots in its arms"""
    r = np.random.default_rng(142)
    n = 1024
    x, y = [a.astype(F) for a in np.meshgrid((np.arange(n) + .5) / n * 2 - 1, 1 - (np.arange(n) + .5) / n * 2)]
    p = np.stack([x, y, np.zeros_like(x)])
    w = p + .035 * np.stack([fbm(r, p, 2.5, 6) for _ in range(3)])
    d, a = np.hypot(w[0], w[1]) + 1e-4, np.arctan2(w[1], w[0])
    wind = 4.6 * np.log(d + .03)
    arm = lambda m, off, sharp: np.exp(sharp * (np.cos(m * a - wind * m / 2 + off) - 1))
    arms = arm(2, 0, 2.2) + .5 * arm(4, 1.1, 2.5) * ss(.2, .5, d)
    lane = arm(2, .85, 7) + .5 * arm(4, 2.2, 6)
    cloud = fbm(r, w * np.array([1, 1, 1], F)[:, None, None], 5, 8, .68)
    disc = np.exp(-d * 3.1) * (1 - ss(.62, .97, np.hypot(x, y) + .04 * cloud))
    light = disc * (.22 + 1.15 * arms * np.clip(.75 + .38 * cloud, .1, 2)) * (1 - .75 * np.clip(lane * (.7 + .4 * cloud), 0, 1) * ss(.05, .16, d))
    light += .9 * np.exp(-(d / .075) ** 1.1) + .25 * np.exp(-d / .11)
    knots = np.zeros((n, n), F)
    at = r.random((60000, 2)) * n
    i, k = at[:, 0].astype(int), at[:, 1].astype(int)
    keep = r.random(len(i)) < np.clip(arms[i, k] ** 2 * disc[i, k] * 2.2, 0, 1)
    knots[i[keep], k[keep]] = r.random(keep.sum()) ** 5
    knots = np.clip(gaussian_filter(knots, .8) * 5 + gaussian_filter(knots, 3) * 16, 0, 1)
    stars = gaussian_filter((r.random((n, n)) < .10 * disc) * r.random((n, n)) ** 4, .6) * 1.6
    light = 1 - np.exp(-1.5 * (light + stars))
    Image.fromarray((np.dstack([np.clip(light, 0, 1), knots]) * 255).astype(np.uint8), 'LA').save(os.path.join(OUT, 'spiral.png'), optimize=True)


def station():
    """a derelict station: a broken wheel around a long hub, with torn solar wings. Same kind of picture as an asteroid"""
    n = 2048
    r = np.random.default_rng(153)
    turn = lambda ax, t: np.array({0: [[1, 0, 0], [0, np.cos(t), -np.sin(t)], [0, np.sin(t), np.cos(t)]], 1: [[np.cos(t), 0, np.sin(t)], [0, 1, 0], [-np.sin(t), 0, np.cos(t)]]}[ax], F)
    M = (turn(0, .95) @ turn(1, .55)).T.astype(F)                # from the picture to the station, whose axis is z

    def box(x, y, z, a, b, c, e=.004):
        qx, qy, qz = np.abs(x) - a, np.abs(y) - b, np.abs(z) - c
        return np.sqrt(np.maximum(qx, 0) ** 2 + np.maximum(qy, 0) ** 2 + np.maximum(qz, 0) ** 2) + np.minimum(np.maximum(qx, np.maximum(qy, qz)), 0) - e

    def fold(a, m):
        s = 2 * np.pi / m
        return (a + s / 2) % s - s / 2, np.floor((a + s / 2) / s) % m

    def body(p):
        x, y, z = M @ p
        d, a = np.hypot(x, y), np.arctan2(y, x)
        gone = np.minimum(np.abs((a - 1.9 + np.pi) % (2 * np.pi) - np.pi) - .42, .5) * .62       # the piece of the wheel that is missing
        wheel = np.hypot(np.maximum(np.abs(d - .62) - .022, 0), np.maximum(np.abs(z) - .02, 0)) - .012
        b, i = fold(a, 18)
        big = np.where(i % 3 == 0, .058, .042)
        mod = box(d * np.cos(b) - .62, d * np.sin(b), z, .046, big, .052)
        c, i = fold(a, 72)
        ribs = box(d * np.cos(c) - .62, d * np.sin(c), z, .053, .006, .058, .002)
        out = np.maximum(np.minimum(np.minimum(wheel, mod), ribs), -gone)
        s, i = fold(a - .3, 4)
        sx, sy = d * np.cos(s), d * np.sin(s)
        reach = np.where(i == 1, .17, .30)
        rail = box(sx - reach, np.abs(sy) - .016, np.abs(z) - .016, reach, .0035, .0035, .001)
        step = (sx % .045) - .0225
        rung = np.maximum(box(step, sy, z, .003, .018, .018, .001), sx - 2 * reach)
        out = np.minimum(out, np.minimum(rail, rung))
        hub = np.maximum(d - np.where(np.abs(z) < .10, .105, np.where(z > 0, .062, .075)), np.abs(z - .02) - .34) * .8
        rings = np.maximum(np.abs(d - .088) - .008, np.abs(((z + .4) % .085) - .0425) - .008)
        rings = np.maximum(rings, np.abs(z - .02) - .33)
        dock = np.maximum(d - .038, np.abs(z - .44) - .10)
        mast = np.maximum(np.maximum(np.abs(x), np.abs(y)) - .011, np.abs(z + .60) - .28)
        out = np.minimum(np.minimum(np.minimum(out, hub), np.minimum(rings, dock)), mast)
        for side, wz, l, bend in ((1, -.55, .36, .10), (-1, -.55, .22, -.35), (1, -.78, .27, -.12), (-1, -.78, .36, .06)):       # wings, some of them short and bent
            u = side * x
            v = z - wz
            h = y - bend * np.maximum(u - .05, 0)
            wing = box(u - .05 - l, h, v, l, .0025, .078, .001)
            frame = np.maximum(box((u % .072) - .036, h, v, .0025, .006, .082, .001), np.maximum(u - .05 - 2 * l, -u))
            lost = np.sin(np.floor(u / .072) * 12.99 + np.floor(v / .04) * 78.23 + side * 3 + wz * 9) * 43758.5 % 1 < np.where(u > 1.3 * l, .5, .10)      # panels that have come off
            edge = np.minimum(np.minimum(u % .072, .072 - u % .072), np.minimum(v % .04, .04 - v % .04))
            hole = np.where(lost, np.minimum(edge, .01), -.004)
            out = np.minimum(out, np.minimum(np.maximum(wing, hole), frame) * .8)
        return out
    x, y = np.meshgrid((np.arange(n) + .5) / n * 2.3 - 1.17, 1.13 - (np.arange(n) + .5) / n * 2.3)
    X, Y = x.ravel().astype(F), y.ravel().astype(F)
    Z = np.full(n * n, 1.25, F)
    live, done = np.arange(n * n), np.zeros(n * n, bool)
    for _ in range(110):
        d = body(np.stack([X[live], Y[live], Z[live]])).astype(F)
        hit = d < .0012
        done[live[hit]] = True
        Z[live] -= np.maximum(d, .0012) * .85
        live = live[~hit & (Z[live] > -1.25)]
        if not len(live):
            break
    i = np.flatnonzero(done)
    p = np.stack([X[i], Y[i], Z[i]])
    e = .0015
    g = np.stack([body(p + e * np.eye(3, dtype=F)[k][:, None]) - body(p - e * np.eye(3, dtype=F)[k][:, None]) for k in range(3)])
    g = g / (np.linalg.norm(g, axis=0) + 1e-9)
    g = np.where(g[2] < 0, -g, g)
    ao = np.clip(1 - sum(k * np.maximum(h - body(p + g * h), 0) for h, k in ((.02, 14), (.06, 5), (.14, 2.2))), .08, 1)
    q = M @ p
    plate = r.random((64, 64, 64)).astype(F)[tuple((np.floor(q * 21).astype(int)) % 64)]            # panels of different age
    ao = ao * (.62 + .38 * plate) * np.where(np.max(np.abs((q * 21) % 1 - .5), axis=0) > .475, .72, 1)
    out = np.zeros((4, n * n), F)
    out[:, i] = np.stack([g[0] * .5 + .5, g[1] * .5 + .5, ao, np.ones(len(i), F)])
    out = out.reshape(4, n, n)
    cover = out[3].reshape(n // 2, 2, n // 2, 2).mean((1, 3))
    small = [(o.reshape(n // 2, 2, n // 2, 2).mean((1, 3)) / np.maximum(cover, 1e-3)) for o in out[:3]]
    at = tuple(distance_transform_edt(cover == 0, return_distances=False, return_indices=True))
    small = [o[at] for o in small]
    Image.fromarray((np.clip(np.dstack(small + [cover]), 0, 1) * 255 + .5).astype(np.uint8), 'RGBA').save(os.path.join(OUT, 'station.png'), optimize=True)


def hole():
    """a black hole: light rays followed backwards from the eye through bent space, past a thin disc of hot dust"""
    n, m = 4096, 2048                                         # large: on a phone it is drawn some 6000 pixels wide
    r = np.random.default_rng(9)
    x, y = [a.astype(F) for a in np.meshgrid(np.linspace(-13.5, 13.5, n), np.linspace(6.75, -6.75, m))]
    tilt = np.radians(7.5)
    eye = 40.
    fwd, up = np.array([0, -np.sin(tilt), -np.cos(tilt)]), np.array([0, np.cos(tilt), -np.sin(tilt)])
    pos = np.broadcast_to((-fwd * eye)[:, None, None], (3, m, n)).astype(F).copy()
    vel = fwd[:, None, None] * eye + np.stack([x, y * up[1], y * up[2]])
    vel = (vel / np.linalg.norm(vel, axis=0)).astype(F)
    pos += vel * (eye - 16)
    h2 = (np.cross(pos, vel, axis=0) ** 2).sum(0)
    light, clear, dead = np.zeros((m, n), F), np.ones((m, n), F), np.zeros((m, n), bool)
    ph = r.normal(0, 1, (24, 512)).astype(F)

    def dust(rad, ang):
        """streaks wound up by the turning: stretched along the orbit"""
        s = 0
        for i, (fr, fa) in enumerate(((3, 2), (7, 3), (15, 5), (31, 9), (60, 17))):
            t = gaussian_filter(np.random.default_rng(90 + i).normal(0, 1, (fa * 4, 1024)), .8, mode='wrap').astype(F)
            s = s + .68 ** i * map_coordinates(t, [((ang + 5 * rad ** -.5 * 3) / (2 * np.pi) * fa * 4) % (fa * 4), (rad * fr) % 1024], order=1, mode='grid-wrap') * 2.6
        return s
    where, best, clean = np.zeros((3, m, n), F), np.zeros((m, n), F), np.ones((m, n), F)
    seen = np.zeros((m, n), np.uint8)
    for _ in range(520):
        rr = np.sqrt((pos ** 2).sum(0))
        dt = np.clip(rr * .045, .02, .6)
        a = -1.5 * h2 / rr ** 5
        vel += a * pos * dt
        new = pos + vel * dt
        hit = (pos[1] * new[1] < 0) & ~dead
        seen += hit
        hit &= seen < 3                                         # later images of the disc are thinner than a pixel
        if hit.any():
            t = pos[1][hit] / (pos[1][hit] - new[1][hit])
            hx, hz = [pos[i][hit] + t * (new[i] - pos[i])[hit] for i in (0, 2)]
            rad = np.hypot(hx, hz)
            on = (rad > 2.6) & (rad < 12)
            s = dust(rad, np.arctan2(hz, hx))
            dens = ss(2.6, 3.3, rad) * (1 - ss(6.5, 12, rad)) * np.clip(.62 + .5 * s, .05, 1.6) * on
            glow = dens * (3. / np.maximum(rad, 2.6)) ** 2.1 * (1 - .38 * hx / np.maximum(rad, 1))       # the side that comes toward us is brighter
            light[hit] += clear[hit] * glow
            even = ss(2.6, 3.3, rad) * (1 - ss(6.5, 12, rad)) * .62                                   # the dust without its streaks: clean borders
            new_best = clean[hit] * ss(2.0, 3.0, rad) * (1 - ss(11, 13.2, rad)) * (.02 + even)        # the piece of disc that is brightest here
            clean[hit] *= np.exp(-1.5 * even)
            top = new_best > best[hit]
            at = np.stack([hx / rad * .5 + .5, hz / rad * .5 + .5, np.clip((rad - 2) / 11, 0, 1)])
            for i in range(3):
                where[i][hit] = np.where(top, at[i], where[i][hit])
            best[hit] = np.maximum(best[hit], new_best)
            clear[hit] *= np.exp(-1.5 * dens)
        pos = new
        dead |= rr < 1.02
        pos[:, dead] = 1.
        vel[:, dead] = 0
    # where on the disc every pixel looks (direction, distance), so that the game can let the dust circle
    where = np.where(best > 0, where, np.stack([where[i][tuple(distance_transform_edt(best <= 0, return_distances=False, return_indices=True))] for i in range(3)]))
    where = [gaussian_filter(w, 5) for w in where]
    # where two pieces of disc meet, the direction fades to nothing: the game lets the dust rest there
    sure = ss(.25, .47, np.hypot(*[gaussian_filter(w, 45) - .5 for w in where[:2]]))
    where[:2] = [.5 + (w - .5) * sure for w in where[:2]]
    small = (np.dstack(list(where)) * 255 + .5).astype(np.uint8)[::4, ::4]
    Image.fromarray(small).save(os.path.join(OUT, 'hole-where.png'), optimize=True)
    lum = light + .32 * gaussian_filter(light, 20) + .22 * gaussian_filter(light, 88) + .16 * gaussian_filter(light, 220)
    fade = 1 - ss(10.5, 13.4, np.hypot(x, y * 1.95))
    lum = (1 - np.exp(-1.35 * lum)) * fade
    # only its shadow hides what is behind; the dust is a glow, or it would look like a dark smear on a bright galaxy
    a = np.maximum(gaussian_filter(dead.astype(F), 2), .75 * lum)
    lum = np.clip(gaussian_filter(lum, .7), 0, 1)
    Image.fromarray((np.dstack([lum, a]) * 255).astype(np.uint8), 'LA').save(os.path.join(OUT, 'hole.png'), optimize=True)


def comet():
    """a comet: a hazy head a twelfth into the picture, a broad bent tail of dust in fine streaks and a thin straight one of gas"""
    n, m = 2048, 1024
    r = np.random.default_rng(17)
    x, y = [a.astype(F) for a in np.meshgrid((np.arange(n) + .5) / n - 1 / 12, ((np.arange(m) + .5) / m - .5) / 2)]
    s = np.maximum(x, 0) / (11 / 12)

    def streaks(v, f, n=6):                                      # long along the tail, fine across it
        return sum(.7 ** i * map_coordinates(r.normal(0, 1, (4096, 24)).astype(F), [v * f * 1.8 ** i + 2048, s * (3 + i) + 4], order=3, mode='grid-wrap', prefilter=False) for i in range(n))
    bend = .15 * s ** 1.7
    wide = .012 + .13 * s ** .85
    v = (y - bend) / wide
    dust = np.exp(-np.where(v < 0, v * 1.5, v * .8) ** 2) * np.exp(-2.6 * s) * np.clip(1 + .22 * streaks(v, 9), .1, 2) * (.03 / wide) ** .45
    g = (y + .035 * s + .004 * np.sin(s * 19) * s) / (.004 + .022 * s)
    gas = np.exp(-g ** 2) * np.exp(-1.7 * s) * np.clip(1 + .45 * streaks(g, 3), 0, 2.4) * .3
    d = np.hypot(x, y)
    tail = (dust * .85 + gas) * ss(-.004, .02, x) * (1 - ss(.72, 1, s)) * (1 - ss(.19, .245, np.abs(y)))
    head = .5 * np.exp(-(d / .006) ** 1.2) + .36 * np.exp(-d / .013) + .13 * np.exp(-d / .035)
    lum = 1 - np.exp(-1.2 * (gaussian_filter(tail, 1.5) + head))
    lum = np.clip(lum + r.normal(0, .006, (m, n)) * lum ** .5, 0, 1) * (1 - ss(.06, .083, -x))
    Image.fromarray((np.dstack([lum, lum * 0]) * 255).astype(np.uint8), 'LA').save(os.path.join(OUT, 'comet.png'), optimize=True)


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    for name in sys.argv[1:] or ('rock', 'dust', 'ice', 'storm', 'giant', 'lava', 'cracked', 'canyons', 'maria', 'eyes', 'ring', 'boulder', 'shard', 'station', 'sun', 'spiral', 'hole', 'comet'):
        out = globals()[name]()
        if out:
            tone, h, k = out
            h = np.clip(.5 + (h - np.median(h)) * k, 0, 1)
            a = np.dstack([np.clip(tone, 0, 1), h, h])
            Image.fromarray((a * 255).astype(np.uint8)).save(os.path.join(OUT, name + '.jpg'), quality=90, subsampling=0)
        print(name, [os.path.getsize(os.path.join(OUT, f)) // 1024 for f in os.listdir(OUT) if f.startswith(name)], 'KB', flush=True)
