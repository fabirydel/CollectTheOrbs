"""Draws the ten galaxy backgrounds (android/assets/res/bgs/bg*.jpg, used on Android and iPhone) from noise and maths
only: no photos or other source images, so there is nothing to license.

Run from the repo root:  python3 tools/art/galaxies.py [N ...]     N = 1..10, all of them by default (about 10 s each)
Then:                    python3 tools/art/neon_ui.py galaxies     the round windows on the Galaxies page
                         python3 tools/art/web.py                  the same windows on the web page

Each galaxy is one 784 x 2320 picture that wraps around vertically, cut into the two halves the game scrolls in a loop.
Its bright parts are held to a set brightness (expose) so that the orbs stay easy to see. Another seed draws another sky.
"""
import os, sys
import numpy as np
from PIL import Image
from scipy.ndimage import map_coordinates, gaussian_filter
W, H = 784, 1160
P = 2 * H            # vertical period in pixels; noise uses y in [0, 2)

def lattice(rng, f):
    n = max(2, int(round(2 * f)))
    return rng.normal(0, 1, (n, n)).astype(np.float32), n / 2.0

def noise(rng, x, y, f):
    g, s = lattice(rng, f)
    return map_coordinates(g, [y * s, x * s], order=3, mode='grid-wrap', prefilter=False)*1.6

def fbm(rng, x, y, f, octaves=7, gain=.5):
    out, a, t = 0, 1.0, 0
    for i in range(octaves):
        out = out + a * noise(rng, x, y, f * 2 ** i); t += a * a; a *= gain
    return (out - out.mean()) / out.std() * .8

def ridged(rng, x, y, f, octaves=6, gain=.55):
    out, a, t, w = 0, 1.0, 0, 1
    for i in range(octaves):
        r = np.clip(1 - np.abs(noise(rng, x, y, f * 2 ** i)) * 1.1, 0, 1) ** 2
        out = out + a * r * w; w = np.clip(r * 1.6, 0, 1); t += a; a *= gain
    return out / t

def ss(a, b, v):
    t = np.clip((v - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)

def rgb(h):
    return (np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], np.float32) / 255) ** 2.2

def blob(x, y, cx, cy, rx, ry, ang=0):
    """soft ellipse, wrapping in y"""
    dy = (y - cy + 1) % 2 - 1; dx = x - cx; c, s = np.cos(ang), np.sin(ang)
    return np.exp(-(((dx * c + dy * s) / rx) ** 2 + ((-dx * s + dy * c) / ry) ** 2))

def stars(rng, img, n, colors, density=None, size=1.0, bright=1.0, big=6, halo=None):
    layer = np.zeros((P, W, 3), np.float32)
    k = 0
    pal = [rgb(c) for c in colors]
    while k < n:
        x, y = rng.uniform(0, W), rng.uniform(0, P)
        if density is not None and rng.random() > density[int(y), int(x)]: continue
        k += 1
        m = min(rng.pareto(1.5) * .11 + .05, 1.6)                       # few bright, many faint
        r = (.62 + .55 * min(m, 1)) * size
        put(layer, x, y, r, pal[rng.integers(len(pal))] * m * 1.5 * bright)
    for _ in range(big):
        x, y = rng.uniform(20, W - 20), rng.uniform(0, P); c = pal[rng.integers(len(pal))]; r = rng.uniform(1.7, 2.6) * size
        put(layer, x, y, r, (c * .4 + .6) * 1.7 * bright)
        put(layer, x, y, r * 3.2, (halo if halo is not None else c) * .10 * bright)
        put(layer, x, y, r * 8, (halo if halo is not None else c) * (.03 if halo is not None else .006) * bright)
    return img + layer

def put(layer, x, y, r, c):
    R = int(r * 3.5) + 1; xi, yi = int(x), int(y)
    xs = np.arange(max(0, xi - R), min(W, xi + R + 1)); ys = np.arange(yi - R, yi + R + 1)
    g = np.exp(-((ys - y) ** 2)[:, None] / (2 * r * r)) * np.exp(-((xs - x) ** 2)[None] / (2 * r * r))
    layer[np.ix_(ys % P, xs)] += g[..., None] * c

def nebula(rng, x, y, *, colors, mask, warp=.35, f=1.6, dust=1.3, dust_f=1.4, edge=.45, cover=.35, rim=None, rim_k=0, light=(.6, -.8), gas=1.0, filament=.6, detail=.55):
    """glowing gas (colors: deep, mid, hot), dark dust clouds in front of it, their edges lit from one side"""
    wx, wy = fbm(rng, x, y, f * .7, 5), fbm(rng, x, y, f * .7, 5)
    x1, y1 = x + warp * wx * .17, y + warp * wy * .17
    d = fbm(rng, x1, y1, f, 9, .56)
    x2, y2 = x1 + .014 * d, y1 - .014 * d
    fil = ridged(rng, x2, y2, f * 1.8, 7)
    fine = fbm(rng, x2, y2, f * 3.5, 7, .68)
    fil2 = ridged(rng, x2 + .01 * fine, y2 - .01 * fine, f * 4.5, 6, .62)
    v = np.maximum(mask * (1 + .8 * d) + mask * (fil - .3) * filament, 0) / 1.6
    glow = v / (1 + v ** 3) ** (1 / 3)               # 0..1
    lum = v ** 1.35 * np.exp(detail * (.95 * fine + .3 * d)) * (.5 + 1.1 * filament * fil + .9 * filament * fil2)
    hue = ss(-1.0, 1.0, fbm(rng, x1, y1, f * .7, 5))[..., None]
    c = [rgb(k) for k in colors]
    hot = ss(.35, 1.25, lum)[..., None]
    col = (c[0] * (1 - hue) + c[1] * hue) * lum[..., None] * 1.5 + c[2] * hot * lum[..., None] * .8
    # dust: big shapes with a crisp, ragged outline
    big = fbm(rng, x1 + 3.3, y1, dust_f, 3, .5)
    D = big + .28 * fbm(rng, x2, y2, dust_f * 6, 6, .6) - (1 - 2 * cover)
    solid = ss(-edge, edge, D)
    t = np.exp(-dust * 2.6 * solid * (.8 + .25 * d))
    out = col * gas * t[..., None]
    if rim_k:
        gy, gx = np.gradient(gaussian_filter(big, 14, mode=('wrap', 'nearest')))
        n = np.hypot(gx, gy) + 1e-6; lit = ss(-.3, .9, (gx * light[0] + gy * light[1]) / n)
        line = np.exp(-np.abs(D + edge * .55) / .10) + .45 * np.exp(-np.abs(D + edge * .55) / .32)
        out = out + rgb(rim) * (line * lit * (glow + .03) * (1 + .4 * fine).clip(.2))[..., None] * rim_k
    return out, t, glow

def expose(a, level, top=3.2):
    """scales the gas so that its bright parts (95 %) land on this brightness (0..255): orbs must stay easy to see"""
    lum = a @ np.array([.2126, .7152, .0722], np.float32)
    want = -np.log(1 - (level / 255) ** 2.2) / 1.25
    k = want / np.percentile(lum, 95); a = a * k
    m = (a @ np.array([.2126, .7152, .0722], np.float32)) / (want * top)
    return a / (1 + m ** 1.5)[..., None] ** (1 / 1.5)            # soft shoulder instead of flat white patches

def rich(a, k):
    l = (a @ np.array([.2126, .7152, .0722], np.float32))[..., None]
    return np.maximum(l + (a - l) * k, 0)

def lamp(a, cx, cy, size, color, k):
    """a hot spot that lights the gas around it"""
    b = blob(X, Y, cx, cy, size, size) + .5 * blob(X, Y, cx, cy, size * 2.2, size * 2.2)
    core = blob(X, Y, cx, cy, size * .35, size * .35)
    return a * (1 + k * b)[..., None] + (a + .02) * rgb(color) * (k * 2.2 * core)[..., None]

def finish(img, grain, rng, k=1.0):
    img = 1 - np.exp(-np.maximum(img, 0) * k * 1.25)
    img = img ** (1 / 2.2) * 255 + rng.normal(0, grain, img.shape[:2])[..., None] + rng.uniform(-.5, .5, img.shape)
    return np.clip(img, 0, 255).astype(np.uint8)

yy, xx = np.mgrid[0:P, 0:W].astype(np.float32); X, Y = xx / H, yy / H     # x 0..0.676, y 0..2
WHITE = ['ffffff', 'dfe8ff', 'fff1dc', 'cfdcff']

def g1():       # deep black: stars and a barely visible band of star dust
    r = np.random.default_rng(101)
    band = np.exp(-((X - .34 - .13 * np.sin(np.pi * Y + .6)) / .15) ** 2) * (1 + .5 * fbm(r, X, Y, 2.2, 6))
    a, t, g = nebula(r, X, Y, colors=('161c2b', '1f2230', '3a4052'), mask=band * .9, dust=1.5)
    d = np.clip(.25 + .8 * band * t, 0, 1)
    a = stars(r, expose(a, 24), 5600, WHITE, d, .85, .85, 0); return finish(stars(r, a, 70, WHITE, None, 1.3, 1.6, 7), 0, r)

def g2():       # amber: dark dust cliffs with burning edges
    r = np.random.default_rng(238)
    m = .55 + .55 * blob(X, Y, .55, .5, .45, .5) + .5 * blob(X, Y, .1, 1.5, .4, .5)
    a, t, g = nebula(r, X, Y, colors=('5a2a08', '7a420e', 'd88020'), mask=m, dust=2.6, dust_f=1.1, edge=.3, cover=.48, rim='ffa030', rim_k=1.7, filament=.3, warp=.5, light=(.6, -.8), detail=.35)
    return finish(stars(r, rich(expose(lamp(a, .1, .52, .16, 'ffe0a0', 1.2), 98, 6), 1.15), 520, ['ffffff', 'ffe2b8', 'ffd9d0'], None, .9, 1, 5), 0, r)

def g3():       # crimson: dim wine clouds and red giants
    r = np.random.default_rng(303)
    m = .3 + .5 * blob(X, Y, .1, .5, .4, .5) + .5 * blob(X, Y, .6, 1.4, .35, .5)
    a, t, g = nebula(r, X, Y, colors=('38082a', '4a0c22', '8a1840'), mask=m, dust=1.8, cover=.4, filament=.9, f=1.5)
    a = stars(r, expose(a, 40), 900, ['ff8fb0', 'ffc0cc', 'ffffff', 'e080ff'], None, .85, .8, 0)
    return finish(stars(r, a, 0, ['ff5080', 'ff3a60'], None, .95, .9, 14, rgb('ff1050')), 0, r)

def g4():       # embers: near black with a glowing river of sparks
    r = np.random.default_rng(417)
    path = .36 + .2 * np.sin(np.pi * Y + 2.2) + .05 * fbm(r, X, Y, 1.5, 4)
    band = np.exp(-((X - path) / .12) ** 2); wide = np.exp(-((X - path) / .28) ** 2)
    a, t, g = nebula(r, X, Y, colors=('3a0c08', '4a1408', 'c83a10'), mask=.2 + .5 * wide + .55 * band, dust=1.8, filament=1.0, f=2.2)
    a = stars(r, expose(a, 56), 900, WHITE + ['ffb090'], None, .8, .75, 3)
    return finish(stars(r, a, 1700, ['ff5a20', 'ff8030', 'ff3010', 'ffb060'], np.clip(band * t * 1.3 - .1, 0, 1), .75, 1.1, 0), 0, r)

def g5():       # emerald: hanging curtains of green light
    r = np.random.default_rng(541)
    sx = X + .07 * fbm(r, X, Y, 1.2, 5); path = .3 + .17 * np.sin(np.pi * Y + 5.2)
    curtain = np.exp(-np.clip((path - sx) / .05, 0, 9) ** 2) * np.exp(-np.clip(sx - path, 0, 9) / .2)
    amp = .45 + .6 * ss(-.8, .9, fbm(r, X * .5, Y, 1.0, 3))
    a, t, g = nebula(r, X, Y, colors=('06503a', '0a6a60', '68e868'), mask=.5 + .75 * curtain * amp + .3 * blob(X, Y, .1, 1.55, .3, .35), dust=1.8, cover=.38, filament=1.3, f=1.7, warp=.45, detail=.85)
    a = rich(expose(lamp(lamp(a, .22, .47, .13, 'f0ffa0', 2.2), .38, 1.9, .12, 'f0ffa0', 1.6), 88, 7), 1.08) + rgb('06283a') * (.4 + .5 * g[..., None])
    return finish(stars(r, a, 1200, WHITE + ['b8ffd8', '9fe8ff'], None, .85, .85, 5), 0, r)

def g6():       # violet: big soft purple clouds
    r = np.random.default_rng(613)
    m = .4 + .75 * blob(X, Y, .05, .35, .42, .5, .3) + .7 * blob(X, Y, .62, 1.3, .4, .5, -.4)
    a, t, g = nebula(r, X, Y, colors=('3418a0', '6a1c98', 'a868ff'), mask=m, dust=2.0, dust_f=1.3, cover=.38, filament=.9, f=1.7, rim='a060ff', rim_k=.2, detail=.85)
    a = expose(lamp(a, .3, .62, .15, 'ffd0ff', 1.5), 66, 6) + (rgb('1c0c60') * ss(-.6, .8, np.cos(np.pi * (Y - .6)))[..., None] + rgb('4a0a5c') * ss(-.4, .9, np.cos(np.pi * (Y - 1.45)))[..., None]) * (np.exp(.55 * fbm(r, X + .03 * fbm(r, X, Y, 3, 4), Y, 1.6, 9, .6)) * (.12 + .5 * gaussian_filter(t, 9, mode=('wrap', 'nearest')) * (.4 + g)))[..., None]
    return finish(stars(r, rich(a, 1.25), 1900, ['ffffff', 'f0c8ff', 'ffc0e8', 'c8c0ff'], None, .95, .95, 8), 0, r)

def g7():       # sapphire: a clear blue night, thin veils, many stars
    r = np.random.default_rng(701)
    m = .5 + .5 * blob(X, Y, .62, .3, .35, .5) + .5 * blob(X, Y, .1, 1.3, .4, .55)
    a, t, g = nebula(r, X, Y, colors=('063468', '0a4c8c', '3a9ce8'), mask=m, dust=1.1, dust_f=1.2, cover=.35, edge=.8, filament=.35, f=1.2, warp=.6)
    a = expose(a, 72) + rgb('04182e') * .45
    return finish(stars(r, a, 2300, WHITE + ['a8d0ff'], np.clip(.35 + g * .7, 0, 1), .95, 1.05, 9, rgb('4080ff')), 0, r)

def g8():       # supernova: orange fire inside blue and violet gas
    r = np.random.default_rng(811)
    b1, t1, _ = nebula(r, X, Y, colors=('1c2c68', '502058', '6c90b8'), mask=.85 + .2 * np.sin(np.pi * Y), dust=1.2, cover=.35, edge=.7, filament=.6, f=1.5, warp=.5)
    fire = blob(X, Y, .24, .66, .34, .4, .5) * 1.7 + .6 * blob(X, Y, .55, .3, .22, .25) + .6 * blob(X, Y, .6, 1.6, .25, .32)
    b2, t2, g2_ = nebula(r, X, Y, colors=('8a2010', 'a84a14', 'ffb040'), mask=fire, dust=1.7, dust_f=2.2, cover=.35, filament=1.3, f=1.7, warp=.4, rim='ffb050', rim_k=.35, detail=.9)
    a = b1 * .5 * (1 - .7 * g2_[..., None]) + b2 * 1.1
    a = expose(lamp(lamp(a, .24, .66, .15, 'fff0b0', 2.0), .6, 1.62, .1, 'ffe0a0', 1.2), 116, 7) + rgb('1a1440') * (.35 + .5 * t1[..., None])
    return finish(stars(r, rich(a, 1.3), 3000, WHITE + ['ffd890', 'ffc070'], np.clip(.3 + g2_, 0, 1), .9, 1.0, 7), 0, r)

def g9():       # cobalt: electric blue gas torn by dark lanes, rust in the shadows
    r = np.random.default_rng(907)
    m = .3 + .75 * blob(X, Y, .5, .25, .36, .36) + .7 * blob(X, Y, .2, 1.25, .36, .4)
    b1, t1, g = nebula(r, X, Y, colors=('0a2490', '0c44a0', '3a80e8'), mask=m, dust=2.4, dust_f=1.9, cover=.42, filament=.7, f=2.0, warp=.4)
    b2, _, _ = nebula(r, X, Y, colors=('401408', '502408', 'a05018'), mask=.95 - .5 * m, dust=1.8, dust_f=2.0, cover=.4, filament=.9, f=2.0, rim='e07830', rim_k=.25)
    return finish(stars(r, expose(b1 * .5 + b2 * .4, 64), 1500, WHITE + ['80c8ff', 'ffc080', '90ffe0'], None, .9, 1.0, 8), 0, r)

def g10():      # nebula heart: teal and green gas around a warm core
    r = np.random.default_rng(1013)
    b1, t1, g = nebula(r, X, Y, colors=('06504a', '1a6a28', '50b870'), mask=.6 + .45 * blob(X, Y, .6, 1.5, .4, .5) + .4 * blob(X, Y, .1, .2, .35, .4), dust=1.6, cover=.38, filament=1.0, f=1.6, warp=.5, detail=.8)
    core = 1.7 * blob(X, Y, .33, .75, .2, .27, .5) + .65 * blob(X, Y, .05, 1.6, .16, .42)
    b2, _, gc = nebula(r, X, Y, colors=('8a4a14', '9a6018', 'ffd070'), mask=core, dust=1.8, dust_f=2.0, cover=.35, filament=1.2, f=1.8, warp=.4, rim='ffc060', rim_k=.4, detail=.85)
    a = b1 * .5 * (1 - .8 * gc[..., None]) + b2 * .9
    a = rich(expose(lamp(a, .33, .75, .13, 'fffbd0', 2.6), 100, 8), 1.3) + rgb('063a38') * (.22 + .6 * (t1 * g)[..., None])
    return finish(stars(r, a, 1200, WHITE + ['ffe8b0', 'b0ffe8'], None, .9, 1.0, 7), 0, r)

# file names, in the order of the Galaxies page
NAMES = ['Black', 'BrownDark', 'Purple', 'BlackRedDark', 'AquaDark', 'PinkDark', 'BlueDark', 'Dark', 'Blue', 'GreenBlue']
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'android', 'assets', 'res', 'bgs')

if __name__ == '__main__':
    for n in [int(v) for v in sys.argv[1:]] or range(1, 11):
        a = globals()['g%d' % n]()
        for k in (0, 1):
            Image.fromarray(a[k * H:(k + 1) * H]).save(os.path.join(OUT, 'bg%s%d.jpg' % (NAMES[n - 1], k + 1)), quality=92)
        print(n, NAMES[n - 1], flush=True)
