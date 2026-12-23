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


def ring():
    """across the ring, inside to outside: how much light it holds back"""
    r = np.random.default_rng(7)
    x = np.linspace(0, 1, 1024)
    n = sum(.62 ** i * np.interp(x * 7 * 2 ** i, np.arange(1200), r.normal(0, 1, 1200)) for i in range(7))
    v = np.interp(x, (0, .02, .22, .27, .4, .62, .645, .655, .7, .715, .93, .95, 1), (0, .1, .22, .62, .8, .74, .7, .05, .04, .5, .42, .12, 0))
    v = np.clip(v * (1 + .3 * n), 0, 1) * (1 - .9 * np.exp(-((x - .87) / .004) ** 2))
    Image.fromarray((np.repeat(v[None], 4, 0) * 255).astype(np.uint8)).convert('RGB').save(os.path.join(OUT, 'ring.png'))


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
    for name in sys.argv[1:] or ('rock', 'dust', 'ice', 'storm', 'giant', 'ring', 'hole', 'comet'):
        out = globals()[name]()
        if out:
            tone, h, k = out
            h = np.clip(.5 + (h - np.median(h)) * k, 0, 1)
            a = np.dstack([np.clip(tone, 0, 1), h, h])
            Image.fromarray((a * 255).astype(np.uint8)).save(os.path.join(OUT, name + '.jpg'), quality=90, subsampling=0)
        print(name, [os.path.getsize(os.path.join(OUT, f)) // 1024 for f in os.listdir(OUT) if f.startswith(name)], 'KB', flush=True)
