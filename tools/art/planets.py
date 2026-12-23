"""Draws the surfaces of the planets, moons and suns that drift through the background (android/assets/res/sky/*.jpg):
1024 x 512 world maps from noise and maths only, no source images. SkyBodies.java wraps them around turning spheres.

Run from the repo root:  python3 tools/art/planets.py [NAME ...]
"""
import os, sys
import numpy as np
from PIL import Image
from scipy.ndimage import map_coordinates

W, H = 1024, 512
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'android', 'assets', 'res', 'sky')
lon, lat = np.meshgrid((np.arange(W) + .5) / W * 2 * np.pi, np.pi / 2 - (np.arange(H) + .5) / H * np.pi)
# the point on the unit sphere behind every pixel: noise taken there has no seam and does not pinch at the poles
P = np.stack([np.cos(lat) * np.sin(lon), np.sin(lat), np.cos(lat) * np.cos(lon)]).astype(np.float32)


def noise(rng, p, f):
    g = rng.normal(0, 1, (32, 32, 32)).astype(np.float32)
    return map_coordinates(g, (p * f + 16).reshape(3, -1), order=3, mode='grid-wrap', prefilter=False).reshape(p.shape[1:]) * 2.2


def fbm(rng, p, f, octaves=7, gain=.5):
    out = sum(gain ** i * noise(rng, p, f * 2 ** i) for i in range(octaves))
    return (out - out.mean()) / out.std()


def ridged(rng, p, f, octaves=5, gain=.55):
    return sum(gain ** i * np.clip(1 - np.abs(noise(rng, p, f * 2 ** i)), 0, 1) ** 2 for i in range(octaves)) / 2.2


def ss(a, b, v):
    t = np.clip((v - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def ramp(v, *stops):
    """v 0..1 through colours given as (position, 'rrggbb')"""
    xs = [s[0] for s in stops]
    return np.stack([np.interp(v, xs, [int(s[1][i:i + 2], 16) for s in stops]) for i in (0, 2, 4)], -1)


def mix(a, b, k):
    return a + (np.array(b) - a) * k[..., None]


def craters(rng, n, rmin, rmax):
    """height: bowls with raised rims; and how bright the ejecta around the young ones is"""
    h, rays = np.zeros((H, W), np.float32), np.zeros((H, W), np.float32)
    for _ in range(n):
        c = rng.normal(0, 1, 3); c /= np.linalg.norm(c)
        r = rmin * (rmax / rmin) ** (rng.random() ** 2.6)
        d = np.arccos(np.clip(np.tensordot(c.astype(np.float32), P, 1), -1, 1)) / r
        near = d < 3
        x = d[near]
        h[near] += (np.where(x < 1, x * x * 1.3 - 1, .3 * np.exp(-((x - 1) / .22) ** 2)) * min(1, r / .05)).astype(np.float32)
        if rng.random() < .12:
            rays[near] += np.exp(-x * 1.4)
    return h, rays


def moon():
    r = np.random.default_rng(3)
    maria = ss(.1, 1.2, fbm(r, P, 1.3, 5))
    h, rays = craters(r, 750, .012, .2)
    v = .56 - .22 * maria + .05 * fbm(r, P, 6, 6) + .15 * h + .2 * np.clip(rays, 0, 1)
    return ramp(v, (0, '26262a'), (.5, '86847f'), (1, 'ded9cf'))


def desert():
    r = np.random.default_rng(12)
    q = P + .12 * np.stack([fbm(r, P, 1.6, 4) for _ in range(3)])
    v = .5 + .17 * fbm(r, q, 1.5, 8, .55) + .05 * fbm(r, P * np.array([1, 4, 1], np.float32)[:, None, None], 3, 5)
    canyon = ss(.55, .95, ridged(r, q, 1.7, 4))
    h, _ = craters(r, 160, .012, .09)
    c = ramp(v - .22 * canyon + .08 * h, (0, '2e100a'), (.35, '7c3416'), (.6, 'b8622c'), (1, 'eab27a'))
    return mix(c, (236, 226, 216), ss(1.28, 1.4, np.abs(lat) + .05 * fbm(r, P, 4, 5)))


def ice():
    r = np.random.default_rng(21)
    q = P + .06 * np.stack([fbm(r, P, 2, 5) for _ in range(3)])
    v = .66 + .1 * fbm(r, q, 1.4, 7) + .05 * fbm(r, P, 9, 5)
    crack = np.clip(ss(.93, 1, 1 - np.abs(noise(r, q, 2.2)) * .55) + .7 * ss(.93, 1, 1 - np.abs(noise(r, q, 4.6)) * .55), 0, 1)
    c = ramp(v, (0, '1c3c58'), (.5, '6fa4c0'), (.75, 'b4d8e4'), (1, 'f2fbff'))
    return mix(c, (70, 74, 96), crack * .6)


def ocean():
    r = np.random.default_rng(34)
    land = fbm(r, P + .1 * np.stack([fbm(r, P, 2, 4) for _ in range(3)]), 1.3, 9, .55)
    c = ramp(np.clip(.5 + .25 * land, 0, 1), (0, '03122e'), (.4, '08305c'), (.6, '14609a'), (1, '2a86b4'))
    green = ramp(np.clip(.5 + .22 * fbm(r, P, 3, 7) + .25 * (1 - np.abs(lat)), 0, 1), (0, '4a4636'), (.45, '7a6a40'), (.7, '3e5a2c'), (1, '1e4422'))
    k = ss(.42, .52, land)
    c = c * (1 - k[..., None]) + green * k[..., None]
    c = mix(c, (232, 240, 246), ss(1.12, 1.25, np.abs(lat) + .07 * land))
    swirl = P + .22 * np.stack([fbm(r, P, 1.4, 5) for _ in range(3)])
    cloud = ss(.25, 1.7, fbm(r, swirl * np.array([1, 1.8, 1], np.float32)[:, None, None], 2.2, 8, .56))
    return mix(c, (244, 247, 250), cloud * .9)


def lava():
    r = np.random.default_rng(45)
    q = P + .08 * np.stack([fbm(r, P, 2, 5) for _ in range(3)])
    v = .3 + .12 * fbm(r, q, 2, 8)
    c = ramp(v, (0, '0c0a0c'), (.5, '3a2c2a'), (1, '6a5450'))
    crack = np.maximum(ss(.8, 1, 1 - np.abs(noise(r, q, 2.0)) * .8), .8 * ss(.84, 1, 1 - np.abs(noise(r, q, 4.2)) * .8))
    crack = crack * ss(-.9, .8, fbm(r, P, 1.2, 4))
    return c * (1 - crack[..., None]) + ramp(crack, (0, '300400'), (.5, 'd83a06'), (1, 'ffc04a')) * crack[..., None]


def giant():
    r = np.random.default_rng(58)
    flat = P * np.array([1, 5, 1], np.float32)[:, None, None]
    wave = .035 * fbm(r, flat, 1.6, 6) + .012 * fbm(r, P * np.array([1, 2.5, 1], np.float32)[:, None, None], 6, 5, .6)
    storm = np.exp(-(((lon - 2.2) / .32) ** 2 + ((lat + .38) / .13) ** 2))
    y = lat + wave + .1 * storm * np.sin((lon - 2.2) * 5)
    g = np.random.default_rng(5)
    band = sum(a * np.sin(y * f + p) for f, a, p in zip((5, 9, 15, 24, 41), (.5, .45, .35, .22, .12), g.uniform(0, 6.3, 5)))
    v = np.clip(.52 + .28 * band + .05 * fbm(r, flat, 4, 6), 0, 1)
    c = ramp(v, (0, '5a3520'), (.3, '9c6a44'), (.55, 'cfa67c'), (.8, 'e8d3b0'), (1, 'f6ecd8'))
    return mix(c, (172, 74, 44), np.clip(storm * 1.3 - .25, 0, .8))


def sun():
    r = np.random.default_rng(66)
    q = P + .05 * np.stack([fbm(r, P, 3, 4) for _ in range(3)])
    v = .5 + .13 * fbm(r, q, 3, 7, .6) + .5 * (ridged(r, q, 7, 4) - .4) - .5 * ss(1.7, 2.4, fbm(r, P, 2.2, 4))
    return ramp(v, (0, '5a1000'), (.35, 'd04a08'), (.65, 'ff9a28'), (1, 'ffe9a0'))


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    for name in sys.argv[1:] or ('moon', 'desert', 'ice', 'ocean', 'lava', 'giant', 'sun'):
        Image.fromarray(np.clip(globals()[name](), 0, 255).astype(np.uint8)).save(os.path.join(OUT, name + '.jpg'), quality=88)
        print(name, os.path.getsize(os.path.join(OUT, name + '.jpg')) // 1024, 'KB', flush=True)
