"""Builds the two asteroids and the derelict station that drift through the background (android/assets/res/sky) as real
3D models, from noise and geometry only, and lights them with a small ray tracer: hard sun, true shadows, light that
bounces from one part to the next.

NAME.jpg: red = lit by a sun at the upper right, green = by a sun behind at the upper left, blue = by the glow of the sky
all around; each is the square root of the light. NAME-mask.png: where the thing is.

Run from the repo root:  python3 tools/art/hulks.py [boulder] [shard] [station]      (needs numpy, scipy, pillow, embreex)
SKY_OUT: another folder for the pictures. HULK_SIZE: smaller, for a quick look (2048 is the real one)
"""
import os, sys
import multiprocessing as mp
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from PIL import Image
from scipy.ndimage import map_coordinates
from embreex.rtcore_scene import EmbreeScene
from embreex.mesh_construction import TriangleMesh

OUT = os.environ.get('SKY_OUT') or os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'android', 'assets', 'res', 'sky')
SIZE = int(os.environ.get('HULK_SIZE', 2048))
F = np.float32
SUNS = [np.array(v, F) / np.linalg.norm(v) for v in ((.64, .60, .48), (-.72, .50, -.34))]
EYE = 5.5


def unit(v):
    return v / (np.linalg.norm(v, axis=-1, keepdims=True) + 1e-12)


def ss(a, b, v):
    t = np.clip((v - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


class Noise:
    def __init__(self, seed):
        self.r = np.random.default_rng(seed)
        self.g = self.r.normal(0, 1, (32, 32, 32)).astype(F)

    def __call__(self, p, f, k=0):
        off = np.array([7.3, 17.9, 3.1]) * (k + 1) * 1.37
        return map_coordinates(self.g, (p.T * f + off[:, None]) % 32, order=2, mode='grid-wrap', prefilter=False) * 1.9

    def fbm(self, p, f, n, gain=.5, k=0):
        return sum(gain ** i * self(p, f * 2.03 ** i, k + i) for i in range(n))


# ---- the ray tracer ----

class Model:
    def __init__(self):
        self.v, self.f, self.n, self.a, self.g, self.count = [], [], [], [], [], 0

    def add(self, v, f, albedo, gloss=0., normals=None):
        """normals: one per vertex for something round; none for flat faces"""
        v, f = np.asarray(v, F), np.asarray(f, np.int32)
        if normals is None:
            n = unit(np.cross(v[f[:, 1]] - v[f[:, 0]], v[f[:, 2]] - v[f[:, 0]]))
            n = np.repeat(n[:, None], 3, 1)
        else:
            n = np.asarray(normals, F)[f]
        self.v.append(v)
        self.f.append(f + self.count)
        self.n.append(n.astype(F))
        self.a.append(np.broadcast_to(np.asarray(albedo, F), len(f)))
        self.g.append(np.broadcast_to(np.asarray(gloss, F), len(f)))
        self.count += len(v)

    def done(self):
        self.v, self.f, self.n, self.a, self.g = [np.concatenate(x) for x in (self.v, self.f, self.n, self.a, self.g)]
        return self


def look(scene, o, d):
    h = scene.run(o.astype(F), d.astype(F), output=True)
    return h['primID'], h['tfar'], h['u'], h['v']


def blocked(scene, o, d):
    return scene.run(o.astype(F), d.astype(F), query='OCCLUDED') != -1


def rows(job):
    y0, y1 = job
    m, grain = MODEL, GRAIN
    r = np.random.default_rng(y0 + 1)
    out = np.zeros((y1 - y0, SIZE, 4), F)
    ys, xs = [a.ravel() for a in np.mgrid[y0:y1, 0:SIZE]]
    for sy in (.25, .75):
        for sx in (.25, .75):
            x, y = (xs + sx) / SIZE * 2 - 1, 1 - (ys + sy) / SIZE * 2
            to = np.stack([x, y, np.zeros_like(x)], 1) * SPAN
            o = np.tile(np.array([[0, 0, EYE]]), (len(x), 1))
            d = unit(to - o)
            i, t, u, v = look(SCENE, o, d)
            hit = np.flatnonzero(i >= 0)
            if not len(hit):
                continue
            i, t, u, v, d = i[hit], t[hit][:, None], u[hit][:, None], v[hit][:, None], d[hit]
            p = o[hit] + d * t
            n = unit(m.n[i, 0] * (1 - u - v) + m.n[i, 1] * u + m.n[i, 2] * v)
            n = np.where((n * d).sum(1, keepdims=True) > 0, n - 1.02 * (n * d).sum(1, keepdims=True) * d, n)
            n, alb = grain(p, unit(n), m.a[i], i)
            gloss = m.g[i]
            q = p + n * 1.2e-3 - d * 6e-4
            light = np.zeros((len(hit), 3), F)
            for k, s in enumerate(SUNS):
                to = unit(s + r.normal(0, .006, (len(hit), 3)))
                lam = np.maximum((n * to).sum(1), 0)
                half = unit(to - d)
                shine = gloss * (.22 * np.maximum((n * half).sum(1), 0) ** 24 + .9 * np.maximum((n * half).sum(1), 0) ** 200) * (lam > 0)
                see = np.zeros(len(hit), bool)
                w = np.flatnonzero(lam > 0)
                see[w] = ~blocked(SCENE, q[w], to[w])
                light[:, k] += see * (alb * lam + shine)
            around = 7
            for _ in range(around):
                w = r.normal(size=(len(hit), 3))
                w = unit(n * 1.001 + unit(w))
                j, tt, _, _ = look(SCENE, q, w)
                away = j < 0
                light[:, 2] += away * alb / around
                h = np.flatnonzero(~away)
                if len(h):
                    pp, nn = q[h] + w[h] * tt[h][:, None], m.n[j[h], 0]
                    nn = np.where((nn * w[h]).sum(1, keepdims=True) > 0, -nn, nn)
                    pp = pp + nn * 1.5e-3
                    for k, s in enumerate(SUNS):
                        lam = np.maximum((nn * s).sum(1), 0) * m.a[j[h]]
                        g = np.flatnonzero(lam > .02)
                        if len(g):
                            lit = ~blocked(SCENE, pp[g], np.tile(s, (len(g), 1)))
                            light[h[g], k] += lit * lam[g] * alb[h[g]] * 1.3 / around
                    light[h, 2] += .25 * alb[h] * m.a[j[h]] / around
            at = np.unravel_index(hit, (y1 - y0, SIZE))
            out[at[0], at[1], :3] += np.minimum(light, 1.6)
            out[at[0], at[1], 3] += 1
    return out


def render(name, model, grain, span=1.):
    global MODEL, GRAIN, SPAN, SCENE
    MODEL, GRAIN, SPAN, SCENE = model.done(), grain, span, EmbreeScene()
    TriangleMesh(SCENE, MODEL.v, MODEL.f)
    look(SCENE, np.array([[0, 0, 9.]]), np.array([[0, 0, -1.]]))      # builds its search tree now, which the workers then share
    print(name, len(MODEL.f), 'triangles', flush=True)
    jobs = [(y, min(y + 64, SIZE)) for y in range(0, SIZE, 64)]
    with ProcessPoolExecutor(min(4, os.cpu_count()), mp_context=mp.get_context('fork')) as pool:
        out = np.concatenate(list(pool.map(rows, jobs)))
    cover = out[..., 3] / 4
    pic = np.sqrt(np.clip(out[..., :3] / np.maximum(out[..., 3:], 1), 0, 1))
    if (cover > 0).any():                                       # the colour goes on past the edge, or the edge would darken
        from scipy.ndimage import distance_transform_edt
        pic = pic[tuple(distance_transform_edt(cover == 0, return_distances=False, return_indices=True))]
    Image.fromarray((pic * 255 + .5).astype(np.uint8)).save(os.path.join(OUT, name + '.jpg'), quality=88, subsampling=0, optimize=True)
    Image.fromarray((cover * 255 + .5).astype(np.uint8)).save(os.path.join(OUT, name + '-mask.png'), optimize=True)
    print(name, [os.path.getsize(os.path.join(OUT, name + e)) // 1024 for e in ('.jpg', '-mask.png')], 'KB')


# ---- asteroids ----

def ico(level):
    t = (1 + 5 ** .5) / 2
    v = unit(np.array([[-1, t, 0], [1, t, 0], [-1, -t, 0], [1, -t, 0], [0, -1, t], [0, 1, t], [0, -1, -t], [0, 1, -t], [t, 0, -1], [t, 0, 1], [-t, 0, -1], [-t, 0, 1]]))
    f = np.array([[0, 11, 5], [0, 5, 1], [0, 1, 7], [0, 7, 10], [0, 10, 11], [1, 5, 9], [5, 11, 4], [11, 10, 2], [10, 7, 6], [7, 1, 8], [3, 9, 4], [3, 4, 2], [3, 2, 6],
                  [3, 6, 8], [3, 8, 9], [4, 9, 5], [2, 4, 11], [6, 2, 10], [8, 6, 7], [9, 8, 1]])
    for _ in range(level):
        e = np.sort(np.concatenate([f[:, [0, 1]], f[:, [1, 2]], f[:, [2, 0]]]), 1)
        key, back = np.unique(e[:, 0].astype(np.int64) * len(v) + e[:, 1], return_inverse=True)
        mid = back.reshape(3, -1) + len(v)
        v = np.concatenate([v, unit(v[key // len(v)] + v[key % len(v)])])
        a, b, c = f.T
        ab, bc, ca = mid
        f = np.concatenate([np.stack(x, 1) for x in ((a, ab, ca), (b, bc, ab), (c, ca, bc), (ab, bc, ca))])
    return v.astype(F), f.astype(np.int32)


def round_normals(v, f):
    c = np.cross(v[f[:, 1]] - v[f[:, 0]], v[f[:, 2]] - v[f[:, 0]])
    n = np.stack([sum(np.bincount(f[:, k], c[:, a], len(v)) for k in range(3)) for a in range(3)], 1)
    return unit(n).astype(F)


def chunk(r, d, axes, cuts, sharp, near=(.62, .95)):
    """a lump with broken faces: an ellipsoid with slices taken off, the edges worn round"""
    k = 1 / np.sqrt(((d / axes) ** 2).sum(1))
    total = np.exp(-sharp * k)
    for _ in range(cuts):
        c = unit(r.normal(size=3) / axes)
        at = r.uniform(*near) * np.sqrt(((c * axes) ** 2).sum())
        dot = d @ c
        total += np.where(dot > .05, np.exp(-sharp * at / np.maximum(dot, .05)), 0)
    return -np.log(total) / sharp


def asteroid(name, seed, axes, cuts, turn):
    r, noise = np.random.default_rng(seed), Noise(seed)
    axes = np.array(axes)
    d, f = ico(9 if SIZE > 1024 else 8)
    p = d * (chunk(r, d, axes, cuts, 16) * (1 + .055 * noise.fbm(d, 1.1, 3, .5)))[:, None]
    a, b = turn
    R = np.array([[np.cos(a), -np.sin(a), 0], [np.sin(a), np.cos(a), 0], [0, 0, 1]]) @ np.array([[np.cos(b), 0, np.sin(b)], [0, 1, 0], [-np.sin(b), 0, np.cos(b)]])
    p = p @ R.T
    # hollows and craters, measured on the ground itself, so nothing is stretched
    n = round_normals(p, f)
    p = p + n * (.030 * noise.fbm(p, 2.3, 3, .5, 9))[:, None]
    p = p - (p.max(0) + p.min(0)) / 2
    p = p / (np.abs(p[:, :2]).max() * 1.05)
    n = round_normals(p, f)
    up = np.zeros(len(p))
    soft = np.zeros(len(p))
    from scipy.spatial import cKDTree
    tree = cKDTree(p)
    count = 420
    size = .012 * (1 - r.random(count) * (1 - (.012 / .30) ** 1.55)) ** (-1 / 1.55)
    size[:5] = (.36, .27, .21, .17, .14)
    for R0 in np.sort(size)[::-1]:
        c = r.integers(len(p))
        i = np.array(tree.query_ball_point(p[c], R0 * 1.9))
        q = np.linalg.norm(p[i] - p[c], axis=1) / R0 * (1 + .10 * noise(p[i], 1.6 / R0 * .5, 3))
        fresh = r.uniform(.35, 1)
        bowl = np.where(q < 1, (q * q - 1) * .30 * (1 - .25 * ss(.45, 0, q)), 0) + .055 * np.exp(-((q - 1.02) / .17) ** 2)
        up[i] = up[i] * np.where(q < 1, .35 + .65 * q ** 3, 1) + bowl * R0 * fresh * 1.15
        soft[i] = np.maximum(soft[i], ss(.75, .2, q) * min(1, R0 / .10))
    p = p + n * up[:, None]
    low = noise.fbm(p, 1.7, 4, .55, 20)
    soft = np.clip(np.maximum(soft, ss(.5, 1.3, low)), 0, 1)                # dust has gathered here
    n = round_normals(p, f)
    crag = 1 - np.abs(noise.fbm(p, 3.1, 4, .5, 31)) / 1.2
    p = p + n * ((1 - .82 * soft) * (.016 * noise.fbm(p, 6, 8, .56, 40) + .020 * np.clip(crag, 0, 1) ** 3) + soft * .0012 * noise.fbm(p, 50, 3, .5, 50))[:, None]
    n = round_normals(p, f)
    m = Model()
    fa = f[:, 0]
    tone = .30 + .035 * noise.fbm(p, 2.2, 5, .55, 60) + .05 * soft
    m.add(p, f, np.clip(tone, .14, .5)[fa], 0, n)
    # boulders: a few like houses, thousands like cars, half sunk into the ground, more of them outside the dusty hollows
    rocks = []
    for k in range(25):                                          # small ones need fewer faces
        dv, df = ico(1 if k < 11 else 3 if k < 22 else 5)
        rr = np.random.default_rng(seed * 100 + k)
        ax = rr.uniform(.5, 1.2, 3)
        q = dv * (chunk(rr, dv, ax, 13, 60, (.42, .85)) * (1 + .05 * noise.fbm(dv, 2.1, 4, .55, 70 + k)))[:, None]
        rocks.append((q, df, round_normals(q, df)))
    count = 15000
    size = .0032 * (1 - r.random(count) * (1 - (.0032 / .060) ** 2.1)) ** (-1 / 2.1)
    crowd = ss(-.6, 1.6, noise.fbm(p, 2.6, 4, .6, 80)) * (1 - .75 * soft) * (p[:, 2] > -.25)
    at = r.choice(len(p), count, p=crowd / crowd.sum())
    vs, fs, ns, al, base = [], [], [], [], 0
    for c, s in zip(at, size):
        q, df, qn = rocks[r.integers(11) + (0 if s < .007 else 11) if s < .03 else 22 + r.integers(3)]
        z = unit(n[c] + r.normal(0, .25, 3))
        x = unit(np.cross(z, r.normal(size=3)))
        M = np.stack([x, np.cross(z, x), z], 1)
        g = s * r.uniform(.75, 1.25, 3)
        vs.append((q * g) @ M.T + p[c] + z * s * r.uniform(-.45, .2))
        ns.append(unit(qn / g) @ M.T)
        fs.append(df + base)
        al.append(np.full(len(df), np.clip(.31 + r.normal(0, .055), .15, .52)))
        base += len(q)
    m.add(np.concatenate(vs), np.concatenate(fs), np.concatenate(al), 0, np.concatenate(ns))

    def grain(p, n, a, i):
        e = .0011
        g = np.stack([sum(k * (noise(p + e * ax, f, 90) - noise(p - e * ax, f, 90)) for f, k in ((130, .9), (290, .5))) for ax in np.eye(3)], 1) / (2 * e) * .0011
        n = unit(n - (g - (g * n).sum(1, keepdims=True) * n))
        return n, np.clip(a * (1 + .13 * noise(p, 210, 95) + .10 * noise(p, 60, 96)), .05, .8)
    render(name, m, grain)


def boulder():
    asteroid('boulder', 5, (1.06, .84, .86), 13, (.4, .3))


def shard():
    asteroid('shard', 23, (1.30, .62, .66), 12, (.12, .35))


# ---- the derelict station ----

class Kit:
    """parts of a station: every part is placed by a frame (3 axes as columns, and an origin)"""

    def __init__(self, seed):
        self.m, self.r = Model(), np.random.default_rng(seed)

    def put(self, T, v, f, alb, gloss=.2, n=None):
        A, o = T
        self.m.add(np.asarray(v) @ A.T + o, f, alb, gloss, None if n is None else np.asarray(n) @ A.T)

    def box(self, T, c, h, alb=.5, gloss=.2, bevel=None):
        """a box with worn edges"""
        h = np.asarray(h, float)
        b = min(h) * .25 if bevel is None else min(bevel, min(h) * .9)
        s = np.array([[x, y, z] for x in (-1, 1) for y in (-1, 1) for z in (-1, 1)], float)
        v = np.concatenate([s * (h - b * (np.arange(3) != k)) for k in range(3)])       # v[8k + corner]: the corner on the face across axis k
        f = []
        for k in range(3):
            i, j = (k + 1) % 3, (k + 2) % 3
            for sg in (-1, 1):
                q = [next(n for n in range(8) if s[n][k] == sg and s[n][i] == a and s[n][j] == e) for a, e in ((-1, -1), (1, -1), (1, 1), (-1, 1))]
                q = [8 * k + n for n in (q if sg > 0 else q[::-1])]
                f += [[q[0], q[1], q[2]], [q[0], q[2], q[3]]]
            for a in (-1, 1):                                    # the edge that runs along axis k
                for e in (-1, 1):
                    lo = next(n for n in range(8) if s[n][k] == -1 and s[n][i] == a and s[n][j] == e)
                    hi = next(n for n in range(8) if s[n][k] == 1 and s[n][i] == a and s[n][j] == e)
                    f += [[8 * i + lo, 8 * i + hi, 8 * j + hi], [8 * i + lo, 8 * j + hi, 8 * j + lo]]
        f += [[n, 8 + n, 16 + n] for n in range(8)]
        f = np.array(f)
        mid = v[f].mean(1)
        nn = np.cross(v[f[:, 1]] - v[f[:, 0]], v[f[:, 2]] - v[f[:, 0]])
        f = np.where(((nn * mid).sum(1) < 0)[:, None], f[:, ::-1], f)
        self.put(T, v + c, f, alb, gloss)

    def lathe(self, T, profile, alb=.5, gloss=.2, n=40, a0=0., a1=2 * np.pi):
        """turned around the z axis; profile: (z, radius) pairs"""
        t = np.linspace(a0, a1, n + 1)
        c = np.stack([np.cos(t), np.sin(t)], 1)
        for k, ((z0, r0), (z1, r1)) in enumerate(zip(profile, profile[1:])):
            v = np.concatenate([np.column_stack([c * r0, np.full(n + 1, z0)]), np.column_stack([c * r1, np.full(n + 1, z1)])])
            i = np.arange(n)
            f = np.concatenate([np.stack([i, i + 1, i + n + 2], 1), np.stack([i, i + n + 2, i + n + 1], 1)])
            nn = unit(np.column_stack([c * (z1 - z0), np.full(n + 1, r0 - r1)]) * (1 if z1 >= z0 else 1))
            self.put(T, v, f, alb[k] if np.ndim(alb) else alb, gloss, np.concatenate([nn, nn]))

    def tube(self, T, pts, rad, alb=.45, gloss=.3, n=6):
        pts = np.asarray(pts, float)
        d = unit(np.gradient(pts, axis=0))
        ref = np.where(np.abs(d[:, 2:]) < .9, np.array([[0, 0, 1.]]), np.array([[1., 0, 0]]))
        x = unit(np.cross(d, ref))
        y = np.cross(d, x)
        t = np.arange(n) / n * 2 * np.pi
        nn = x[:, None] * np.cos(t)[None, :, None] + y[:, None] * np.sin(t)[None, :, None]
        v = pts[:, None] + nn * rad
        i, j = [a.ravel() for a in np.mgrid[0:len(pts) - 1, 0:n]]
        a, b, c, e = i * n + j, i * n + (j + 1) % n, (i + 1) * n + (j + 1) % n, (i + 1) * n + j
        self.put(T, v.reshape(-1, 3), np.concatenate([np.stack([a, b, c], 1), np.stack([a, c, e], 1)]), alb, gloss, nn.reshape(-1, 3))

    def plate(self, T, z0, z1, a0, a1, rad, thick, alb, gloss=.2):
        """a curved piece of skin"""
        n = max(2, int(np.ceil((a1 - a0) / .16)))
        t = np.linspace(a0, a1, n + 1)
        c = np.stack([np.cos(t), np.sin(t)], 1)
        o0, o1 = [np.column_stack([c * (rad + thick), np.full(n + 1, z)]) for z in (z0, z1)]
        i0, i1 = [np.column_stack([c * rad, np.full(n + 1, z)]) for z in (z0, z1)]
        i = np.arange(n)
        quad = lambda a, b: np.concatenate([np.stack([a + i, a + i + 1, b + i + 1], 1), np.stack([a + i, b + i + 1, b + i], 1)])
        self.put(T, np.concatenate([o0, o1]), quad(0, n + 1), alb, gloss, np.tile(np.column_stack([c, 0 * t]), (2, 1)))
        rim = np.concatenate([i0, o0, o1, i1])
        k = n + 1
        self.put(T, rim, np.concatenate([quad(0, k), quad(2 * k, 3 * k), [[0, k, 2 * k], [0, 2 * k, 3 * k], [n, k + n, 2 * k + n], [n, 2 * k + n, 3 * k + n]]]), alb * .7, gloss)

    def truss(self, T, z0, z1, w, bay, rad, alb=.5, lost=0.):
        """a lattice beam along z"""
        n = max(1, int(round((z1 - z0) / bay)))
        z = np.linspace(z0, z1, n + 1)
        c = np.array([[1, 1], [-1, 1], [-1, -1], [1, -1]]) * w
        for k in range(4):
            self.tube(T, [[*c[k], z0], [*c[k], z1]], rad * 1.5, alb)
            for i in range(n + 1):
                self.tube(T, [[*c[k], z[i]], [*c[(k + 1) % 4], z[i]]], rad, alb * .9, n=5)
                if i < n and self.r.random() >= lost:
                    a, b = (k, (k + 1) % 4) if i % 2 else ((k + 1) % 4, k)
                    self.tube(T, [[*c[a], z[i]], [*c[b], z[i + 1]]], rad * .75, alb * .8, n=5)
                if i % 2 == 0:
                    self.box(T, [*c[k], z[i]], [rad * 2.4] * 3, alb * .8)

    def clutter(self, T, z0, z1, rad, count, big=.012, a0=0., a1=2 * np.pi):
        """boxes, valves and conduits that sit on a round hull"""
        r = self.r
        for _ in range(count):
            a, z = r.uniform(a0, a1), r.uniform(z0, z1)
            u = np.array([np.cos(a), np.sin(a), 0])
            A = np.column_stack([u, [-u[1], u[0], 0], [0, 0, 1]])
            h = big * r.uniform(.12, 1, 3) ** 1.5 + .0012
            h[0] *= .6
            G = (T[0] @ A, T[1] + T[0] @ (u * (rad + h[0] * .8) + [0, 0, z]))
            kind, alb = r.random(), r.choice([.12, .3, .45, .6, .7])
            if kind < .6:
                self.box(G, [0, 0, 0], h, alb, .25)
            elif kind < .75:
                q = big * r.uniform(.15, .5)
                self.lathe((T[0] @ A[:, [1, 2, 0]], T[1] + T[0] @ (u * rad + [0, 0, z])), [(0, q), (q * 1.6, q), (q * 1.6, 0)], alb, .3, 14)
            else:
                run, t = r.uniform(.02, .10), np.linspace(0, 1, 8)
                bend = r.uniform(-.25, .25) * ss(.4, .6, t)
                R = rad + .0028
                self.tube(T, np.column_stack([np.cos(a + bend) * R, np.sin(a + bend) * R, np.clip(z + run * (t - .5), z0, z1)]), r.uniform(.0009, .0022), alb, .3)

    def hull(self, T, z0, z1, rad, white=.62, lost=.03, detail=1., bands=None):
        """a pressure hull under plates that have aged differently; some are gone and show the ribs"""
        r = self.r
        self.lathe(T, [(z0, rad * .93), (z1, rad * .93)], .10, .1, 48)
        n = bands or max(2, int(round((z1 - z0) / .034)))
        edge = np.linspace(z0, z1, n + 1)
        for a, b in zip(edge, edge[1:]):
            self.lathe(T, [(a - .0014, rad * .985), (a + .0014, rad * .985)], .3, .3, 48)
            m = int(r.choice([8, 10, 12, 16]))
            off, tone = r.random(), white * r.choice([1, 1, .93, .75])
            for k in range(m):
                if r.random() < lost:
                    for q in range(3):                           # stringers
                        t = (k + off + (q + .5) / 3) / m * 2 * np.pi
                        self.tube(T, [[np.cos(t) * rad * .945, np.sin(t) * rad * .945, a], [np.cos(t) * rad * .945, np.sin(t) * rad * .945, b]], .0014, .35)
                    continue
                alb = np.clip(tone * r.normal(1, .055) * (r.random() > .035 or .5), .06, .82)
                g = .0009 / rad
                self.plate(T, a + .0010, b - .0010, (k + off) / m * 2 * np.pi + g, (k + 1 + off) / m * 2 * np.pi - g, rad * .955, rad * .045 + r.uniform(-.0008, .0010), alb, .22)
        self.clutter(T, z0 + .006, z1 - .006, rad, int(detail * 700 * (z1 - z0) * rad / .06), min(.012, rad * .2))
        for _ in range(int(3 * detail)):                         # handrails on little posts
            a, R = r.uniform(0, 2 * np.pi), rad + .0065
            p, q = z0 + .1 * (z1 - z0), z1 - .1 * (z1 - z0)
            self.tube(T, [[np.cos(a) * R, np.sin(a) * R, p], [np.cos(a) * R, np.sin(a) * R, q]], .0010, .7)
            for z in np.arange(p, q, .02):
                self.tube(T, [[np.cos(a) * rad, np.sin(a) * rad, z], [np.cos(a) * R, np.sin(a) * R, z]], .0008, .6, n=4)

    def ends(self, T, z, rad, side, neck=.55):
        """a domed end with a docking collar"""
        q = rad * neck
        s = side
        self.lathe(T, [(z, rad), (z + s * rad * .10, rad * .99), (z + s * rad * .42, rad * .80), (z + s * rad * .58, q * 1.12), (z + s * rad * .62, q * 1.12), (z + s * rad * .62, q),
                       (z + s * rad * .95, q), (z + s * rad * .95, q * 1.18), (z + s * rad * 1.05, q * 1.18), (z + s * rad * 1.05, q * .7), (z + s * rad * .9, q * .6), (z + s * rad * .9, 0)],
                   [.55, .5, .42, .3, .3, .5, .35, .6, .5, .2, .06], .25, 40)
        for k in range(12):
            t = k / 12 * 2 * np.pi
            self.tube(T, [[np.cos(t) * rad * .995, np.sin(t) * rad * .995, z + s * rad * .1], [np.cos(t) * rad * .81, np.sin(t) * rad * .81, z + s * rad * .43]], .0012, .35)

    def window(self, T, a, z, rad, q):
        u = np.array([np.cos(a), np.sin(a), 0])
        G = (T[0] @ np.column_stack([[-u[1], u[0], 0], [0, 0, 1], u]), T[1] + T[0] @ (u * rad + [0, 0, z]))
        self.lathe(G, [(0, q * 1.5), (.004, q * 1.4), (.004, q), (.0015, q), (.0015, 0)], [.5, .6, .3, .015], .8, 20)

    def wing(self, T, count, wide, lost, droop, white=.0):
        """a solar wing that reaches out along x: hinged panels full of cells, some gone, the end bent"""
        r = self.r
        A, o = T[0].copy(), T[1].copy()
        step = .064
        for i in range(count):
            bend = droop * (i / count) ** 2 + r.normal(0, .012)
            R = np.array([[np.cos(bend), 0, -np.sin(bend)], [0, 1, 0], [np.sin(bend), 0, np.cos(bend)]])
            A = A @ R
            G = (A, o)
            for s in (-1, 1):
                self.tube(G, [[0, s * .004, -.004], [step, s * .004, -.004]], .0016, .5)
                if r.random() < lost * (.35 + 1.6 * i / count):
                    if r.random() < .6:                          # only the frame is left
                        self.tube(G, [[.002, s * .012, 0], [.002, s * wide, 0], [step - .002, s * wide, 0], [step - .002, s * .012, 0]], .0010, .5)
                    continue
                tw = r.normal(0, .05)
                B = (A @ np.array([[1, 0, 0], [0, np.cos(tw), -np.sin(tw)], [0, np.sin(tw), np.cos(tw)]]), o)
                self.box(B, [step / 2, s * (wide + .010) / 2, 0], [step / 2 - .0018, (wide - .010) / 2, .0012], .55 if white else .30, .2)
                nx, ny = 5, int(round(wide / .0135))
                for a in range(nx):
                    for b in range(ny):
                        if r.random() < .006 + .07 * lost * (i / count):
                            continue
                        cx, cy = .0035 + (a + .5) * (step - .007) / nx, s * (.0125 + (b + .5) * (wide - .015) / ny)
                        hx, hy = (step - .007) / nx / 2 - .0006, (wide - .015) / ny / 2 - .0006
                        z = .0024 + r.uniform(0, .0002)
                        tilt = r.normal(0, .0003, 2)
                        v = [[cx + p * hx, cy + q * hy, z + p * tilt[0] + q * tilt[1]] for p, q in ((-1, -1), (1, -1), (1, 1), (-1, 1))]
                        self.put(B, v, [[0, 1, 2], [0, 2, 3]], (white or .045) * r.uniform(.7, 1.4), .1 if white else .9)
            o = o + A @ np.array([step, 0, 0])

    def dish(self, T, rad):
        p = [(rad * .42 * (q / rad) ** 2, q) for q in np.linspace(.0001, rad, 10)]
        self.lathe(T, p, .66, .2, 48)
        self.lathe(T, [(z - .002, q) for z, q in p][::-1], .3, .1, 48)
        for k in range(16):
            t = k / 16 * 2 * np.pi
            self.tube(T, [[np.cos(t) * q, np.sin(t) * q, z - .003] for z, q in p[1::2]], .0010, .4)
        for k in range(3):
            t = k / 3 * 2 * np.pi
            self.tube(T, [[np.cos(t) * rad * .95, np.sin(t) * rad * .95, rad * .38], [0, 0, rad * .85]], .0013, .5)
        self.lathe(T, [(rad * .8, 0), (rad * .8, .007), (rad * .95, .005), (rad * .95, 0)], .4, .3, 14)
        self.lathe(T, [(-.035, .008), (-.002, .012)], .3, .3, 14)


def turned(ax, t):
    c, s = np.cos(t), np.sin(t)
    return np.array({0: [[1, 0, 0], [0, c, -s], [0, s, c]], 1: [[c, 0, s], [0, 1, 0], [-s, 0, c]], 2: [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[ax])


def station():
    """a wheel that once turned, around a spine of modules: a quarter of the wheel has been torn off"""
    k = Kit(31)
    r = k.r
    I, zero = np.eye(3), np.zeros(3)
    at = lambda *o: (I, np.array(o, float))
    # the spine
    k.hull(at(0, 0, 0), -.13, .13, .098, .60, .05, 1.2)
    k.ends(at(0, 0, 0), .13, .098, 1, .6)
    k.ends(at(0, 0, 0), -.13, .098, -1, .6)
    k.hull(at(0, 0, 0), .235, .43, .062, .66, .04)
    k.ends(at(0, 0, 0), .43, .062, 1)
    k.ends(at(0, 0, 0), .235, .062, -1, .7)
    k.hull(at(0, 0, 0), -.40, -.235, .070, .50, .07)
    k.ends(at(0, 0, 0), -.40, .070, -1, .5)
    k.ends(at(0, 0, 0), -.235, .070, 1, .7)
    for q in range(16):
        k.window(at(0, 0, 0), q / 16 * 2 * np.pi, .10, .099, .0055)
        k.window(at(0, 0, 0), q / 16 * 2 * np.pi + .1, .40, .063, .0042)
    for t in (.4, 2.3, 4.1):                                     # side ports of the front node, one with a small ship's stump
        A = turned(2, t) @ turned(1, np.pi / 2)
        k.hull((A, zero + A @ [0, 0, 0] + [0, 0, .50]), .03, .075, .026, .6, .05, .6, 1)
        k.ends((A, np.array([0, 0, .50])), .075, .026, 1, .6)
    k.hull(at(0, 0, 0), .487, .56, .036, .55, .04, .8)
    k.ends(at(0, 0, 0), .56, .036, 1, .6)
    for q in range(6):                                           # tanks around the waist
        t = q / 6 * 2 * np.pi + .3
        c = np.array([np.cos(t) * .105, np.sin(t) * .105, -.31])
        if q == 2:
            continue
        s = [(z, np.sqrt(max(.031 ** 2 - max(abs(z) - .035, 0) ** 2, 0))) for z in np.linspace(-.066, .066, 17)]
        k.lathe((I, c), s, float(r.uniform(.42, .7)), .35, 28)
        for z in (-.03, 0, .03):
            k.lathe((I, c), [(z - .003, .0325), (z + .003, .0325)], .25, .3, 28)
        k.tube(at(0, 0, 0), [c + [0, 0, .06], c * [.8, .8, 1] + [0, 0, .085], c * [.6, .6, 1] + [0, 0, .09]], .004, .4)
    # the long lattice behind, with the wings and radiators
    k.truss(at(0, 0, 0), -1.02, -.44, .026, .042, .0024, .5, .06)
    k.clutter(at(0, 0, 0), -.98, -.46, .024, 130, .016)
    for z in (-.60, -.90):
        k.lathe(at(0, 0, z), [(-.014, .034), (-.014, .043), (.014, .043), (.014, .034)], [.3, .5, .3], .3, 32)
        for side in (0, 1):
            A = turned(2, np.pi * side + (.10 if z < -.7 else -.06)) @ turned(0, .55 if side else .38)
            T = (A, np.array([0, 0, z]) + A @ [.052, 0, 0])
            k.truss((A @ turned(1, np.pi / 2), np.array([0, 0, z])), .03, .06, .008, .015, .0012, .5)
            n, lost, droop = {(-.60, 0): (10, .22, -.05), (-.60, 1): (7, .5, .30), (-.90, 0): (6, .55, -.34), (-.90, 1): (10, .16, .06)}[(z, side)]
            k.wing(T, n, .098, lost, droop)
    for t, n in ((1.35, 5), (1.35 + np.pi, 3)):                  # white radiators
        A = turned(2, t) @ turned(0, np.pi / 2 - .15)
        k.wing((A, np.array([0, 0, -.75]) + A @ [.03, 0, 0]), n, .055, .12, .1, .6)
    k.lathe(at(0, 0, -1.02), [(0, .03), (-.02, .034), (-.03, .018), (-.085, .046), (-.085, .043), (-.035, .012), (-.035, 0)], [.4, .4, .25, .3, .08, .05], .3, 40)
    A = turned(1, .5) @ turned(0, -.5)
    k.dish((A, np.array([.03, .05, .62]) + A @ [0, 0, .03]), .085)
    k.tube(at(0, 0, 0), [[0, 0, .58], [.02, .03, .61], [.03, .05, .62]], .004, .4)
    for q in range(5):                                           # whip aerials
        a = r.uniform(0, 6.28)
        k.tube(at(0, 0, 0), [[np.cos(a) * .03, np.sin(a) * .03, .55], [np.cos(a) * .10, np.sin(a) * .10, .55 + r.uniform(.05, .2)]], .0010, .6)
    # the wheel
    R, slots = .64, 26
    gap = (1.15, 2.95)
    inside = lambda t: gap[0] < t % (2 * np.pi) < gap[1]
    for dz in (-.030, .030):
        for dr in (-.036, .030):
            t = np.linspace(gap[1], gap[0] + 2 * np.pi, 260)
            j = np.minimum(t - gap[1], gap[0] + 2 * np.pi - t)   # the torn ends curl
            curl = np.maximum(.16 - j, 0) ** 2 * r.uniform(-2.5, 3.5, 2)[:, None] * 1.2
            k.tube(at(0, 0, 0), np.column_stack([np.cos(t) * (R + dr + curl[0]), np.sin(t) * (R + dr + curl[0]), dz + curl[1]]), .0036, .5)
    for q in range(slots * 5):
        t = q / slots / 5 * 2 * np.pi
        if inside(t):
            continue
        c, s = np.cos(t), np.sin(t)
        ring = [[c * (R + dr), s * (R + dr), dz] for dr, dz in ((-.036, -.030), (-.036, .030), (.030, .030), (.030, -.030), (-.036, -.030))]
        k.tube(at(0, 0, 0), ring, .0019, .45, n=5)
        t2 = t + 2 * np.pi / slots / 5
        if not inside(t2):
            k.tube(at(0, 0, 0), [ring[q % 2], [np.cos(t2) * (R - .036), np.sin(t2) * (R - .036), ring[1 - q % 2][2]]], .0014, .4, n=5)
    kinds = r.permutation(np.resize([0, 0, 1, 0, 2, 0, 1, 3], slots))
    for q in range(slots):
        t = (q + .5) / slots * 2 * np.pi
        half = np.pi / slots
        if inside(t - half * .7) or inside(t + half * .7):
            continue
        u, w = np.array([np.cos(t), np.sin(t), 0]), np.array([-np.sin(t), np.cos(t), 0])
        T = (np.column_stack([u, np.cross(w, u), w]), u * R)
        near = min(abs(t - gap[0]), abs(t - gap[1])) < .5
        L = R * half
        lost = .30 if near else .035
        if kinds[q] == 0:                                        # living quarters
            rad = r.uniform(.046, .056)
            k.hull(T, -L * .70, L * .70, rad, r.choice([.66, .6, .5]), lost, .9)
            k.lathe(T, [(-L * .70, rad), (-L * .86, rad * .72), (-L * 1.05, rad * .70)], [.45, .35], .2, 36)
            k.lathe(T, [(L * .70, rad), (L * .86, rad * .72), (L * 1.05, rad * .70)], [.45, .35], .2, 36)
            for z in np.linspace(-L * .5, L * .5, 5):
                k.window(T, 0. + r.normal(0, .02), z, rad + .001, .0046)
                k.window(T, .55, z, rad + .001, .0046)
        elif kinds[q] == 1:                                      # a machine room: boxes within boxes
            k.box(T, [0, 0, 0], [.042, .040, L * .80], .34, .2, .008)
            for _ in range(46):
                face, sg = r.integers(2), r.choice([-1, 1])
                h = np.array([r.uniform(.002, .008), r.uniform(.005, .018), r.uniform(.005, .022)])
                p = np.array([sg * (.042 if face == 0 else .040), r.uniform(-.026, .026), r.uniform(-.6, .6) * L])
                if face:
                    h, p = h[[1, 0, 2]], p[[1, 0, 2]]
                k.box(T, p, h, r.choice([.12, .3, .5, .62, .7]), .25)
            for _ in range(7):
                x = r.uniform(-.03, .03)
                k.tube(T, [[.049, x, -L * .8], [.052, x, -L * .3], [.052, x + r.normal(0, .01), L * .3], [.049, x, L * .8]], r.uniform(.0014, .003), r.choice([.2, .5, .65]))
            k.lathe(T, [(-L * 1.05, .030), (L * 1.05, .030)], .3, .2, 28)
        elif kinds[q] == 2:                                      # stores: tanks side by side
            for dx, dy in ((-.021, -.021), (.021, -.021), (-.021, .021), (.021, .021)):
                s = [(z, np.sqrt(max(.0195 ** 2 - max(abs(z) - L * .55, 0) ** 2, 0))) for z in np.linspace(-L * .55 - .0195, L * .55 + .0195, 15)]
                k.lathe((T[0], T[1] + T[0] @ [dx, dy, 0]), s, float(r.uniform(.4, .72)), .4, 24)
            for z in (-L * .4, 0, L * .4):
                k.box(T, [0, 0, z], [.044, .044, .0035], .3)
            k.lathe(T, [(-L * 1.05, .012), (L * 1.05, .012)], .3, .2, 16)
        else:                                                    # bare lattice, whatever it held is gone
            k.truss(T, -L, L, .034, L * .5, .0022, .5, .15)
            k.clutter(T, -L * .8, L * .8, .012, 26, .016)
    for n, t in enumerate((.35, 1.92, 3.49, 5.06)):              # spokes: a lattice with a lift shaft in it; one has snapped
        A = turned(2, t) @ turned(1, np.pi / 2)
        end = .30 if inside(t) else R - .045
        k.truss((A, zero), .10, end, .019, .034, .0017, .5, .05)
        k.lathe((A, zero), [(.09, .0125), (end * .97, .0125)], .42, .2, 20)
        for z in np.arange(.13, end, .06):
            k.lathe((A, zero), [(z - .003, .0145), (z + .003, .0145)], .25, .2, 20)
        if inside(t):
            for _ in range(9):
                b = r.normal(0, .022, 2)
                k.tube((A, zero), [[r.uniform(-.019, .019), r.uniform(-.019, .019), end - .01], [b[0], b[1], end + .02], [b[0] * 2.4, b[1] * 2.4, end + r.uniform(.03, .08)]], .0014, .4)
    for a in gap:                                                # torn ends: bent bars and flaps of skin
        for _ in range(26):
            s = 1 if a == gap[0] else -1
            t = a - s * r.uniform(.0, .10)
            c = np.array([np.cos(t) * R, np.sin(t) * R, 0]) + r.normal(0, .024, 3)
            w = np.array([-np.sin(t), np.cos(t), 0]) * s
            tip = c + w * r.uniform(.03, .10) + r.normal(0, .025, 3)
            if r.random() < .6:
                k.tube(at(0, 0, 0), [c, (c + tip) / 2 + r.normal(0, .008, 3), tip], r.uniform(.0012, .003), r.uniform(.15, .5))
            else:
                G = np.linalg.qr(r.normal(size=(3, 3)))[0]
                k.plate((G, (c + tip) / 2 - G @ [.045, 0, 0]), -.015, .015, -.3, .3, .045, .0012, r.uniform(.2, .6))
    for _ in range(150):                                         # what broke off still drifts along
        t, q = r.uniform(gap[0] + .05, gap[1] - .05), r.exponential(.35)
        c = np.array([np.cos(t), np.sin(t), 0]) * R * r.normal(1.03, .09) + r.normal(0, .05, 3)
        G = np.linalg.qr(r.normal(size=(3, 3)))[0]
        h = np.minimum(r.lognormal(-5.6, .7, 3), .02)
        k.box((G, c), [0, 0, 0], h, r.choice([.1, .3, .5, .65]), .3)

    m = k.m
    M = turned(2, .42) @ turned(0, -.92) @ turned(1, -.42)
    v = np.concatenate(m.v)
    lo, hi = (v @ M.T).min(0), (v @ M.T).max(0)
    big = max(hi[0] - lo[0], hi[1] - lo[1]) / 2 * 1.03
    mid = (hi + lo) / 2
    hurt = np.array([[np.cos(a) * R, np.sin(a) * R, 0] for a in gap]) @ M.T
    hurt = (hurt - mid) / big
    m.v = [((x @ M.T - mid) / big).astype(F) for x in m.v]
    m.n = [(x @ M.T).astype(F) for x in m.n]
    noise = Noise(9)
    lamp = (np.array([0, 0, .56 + .036]) @ M.T - mid) / big
    print('lamp at', (lamp[:2] * EYE / (EYE - lamp[2]) * [1, -1] * .5 + .5).round(4))

    def grain(p, n, a, i):
        dirt = 1 - .30 * ss(-.2, 1.4, noise.fbm(p, 9, 5, .6, 3)) - .10 * noise(p, 160, 9)
        near = np.min([np.linalg.norm(p - h, axis=1) for h in hurt], 0)
        soot = ss(.26, .02, near + .05 * noise.fbm(p, 14, 3, .6, 12))
        return n, np.clip(a * dirt * (1 - .72 * soot), .02, .85)
    render('station', m, grain)


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    for name in sys.argv[1:] or ('boulder', 'shard', 'station'):
        globals()[name]()
