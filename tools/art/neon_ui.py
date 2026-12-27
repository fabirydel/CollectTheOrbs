"""Neon restyle of cards, touch pads, HUD pieces and fonts for Collect The Orbs.

Run from the repo root:  python3 tools/art/neon_ui.py [fonts|hud|cards|galaxies|pads]
Inputs that are restyled in place (fonts, HUD, ship art) are always read from the last
commit before the neon work (BASE), so the script can be re-run without compounding changes.
"""
import io, math, os, re, subprocess, sys
import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(__file__))
import neon as N
from galaxies import NAMES as GALAXIES
from neon_tube import tube_rgba, centre_line
from neon import TUBE_WHITE
from neon import CYAN, RED, GOLD, PURPLE, WHITE, NEUTRAL, tint, glow, radial

BASE = 'fcb590d'
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
ASSETS = os.path.join(ROOT, 'android', 'assets')
NAVY = (13, 13, 15)


def orig_bytes(path):
    return subprocess.check_output(['git', 'show', '%s:android/assets/%s' % (BASE, path)], cwd=ROOT)


def orig(path):
    return Image.open(io.BytesIO(orig_bytes(path))).convert('RGBA')


def save_same_size(im, path):
    im.save(os.path.join(ASSETS, path))


def ramp(lum, stops):
    xs = [p for p, _ in stops]
    return np.stack([np.interp(lum, xs, [c[i] for _, c in stops]) for i in range(3)], -1)


def recolor(im, stops, hot=None, all_hot=False):
    """Map luminance through `stops`. Saturated pixels (or all, if all_hot) go through the `hot` ramp."""
    arr = np.asarray(im, dtype=np.float32)
    rgb, a = arr[..., :3] / 255.0, arr[..., 3]
    lum = 0.299 * rgb[..., 0] + 0.587 * rgb[..., 1] + 0.114 * rgb[..., 2]
    out = ramp(lum, stops)
    if hot:
        mx, mn = rgb.max(-1), rgb.min(-1)
        w = np.clip(((mx - mn) / (mx + 1e-6) - 0.2) / 0.2, 0, 1)[..., None]
        if all_hot:
            w = np.ones_like(w)
        out = out * (1 - w) + ramp(lum, hot) * w
    out = out * (a[..., None] > 0)
    return Image.fromarray(np.dstack([out, a]).clip(0, 255).astype(np.uint8))


GREY = [(0, (36, 36, 40)), (0.45, (150, 152, 158)), (0.75, (222, 223, 226)), (1, (252, 252, 252))]
BLUE = [(0, (0, 70, 110)), (0.5, (20, 190, 225)), (0.8, (120, 240, 255)), (1, (235, 252, 255))]
REDR = [(0, (70, 0, 18)), (0.35, (200, 20, 55)), (0.7, (255, 70, 100)), (1, (255, 200, 210))]
GOLDR = [(0, (110, 50, 0)), (0.5, (255, 160, 20)), (0.8, (255, 210, 90)), (1, (255, 245, 200))]
NEUT = [(0, (30, 30, 33)), (0.5, (150, 152, 158)), (1, (240, 240, 242))]


def build_fonts():
    for name, st in [('prototype128blueWhite', BLUE), ('prototype64blueWhite', BLUE), ('prototype128redBlack', REDR),
                     ('prototype64redBlack', REDR), ('prototype64yellowOrange', GOLDR),
                     ('prototype96grey1', GREY), ('prototype96grey2', GREY)]:
        save_same_size(recolor(orig('fonts/%s.png' % name), st), 'fonts/%s.png' % name)


TUBE = [(0, (16, 16, 18)), (0.5, (66, 68, 72)), (0.85, (128, 130, 135)), (1, (206, 208, 212))]


def build_hud():
    jobs = [('arrowLeft', NEUT, None, False), ('arrowRight', NEUT, None, False),
            ('upgradeBarEmpty', TUBE, None, False), ('upgradeBarFull', TUBE, GOLDR, True), ('progress_bar', TUBE, GOLDR, False)]
    for n in (3, 4, 5):
        jobs.append(('lifeBar%dLifes' % n, TUBE, None, False))
        jobs.append(('lifeEnergy%dLifes' % n, TUBE, GOLDR, True))
    for n, st, hot, all_hot in jobs:
        save_same_size(recolor(orig('res/hud/%s.png' % n), st, hot, all_hot), 'res/hud/%s.png' % n)


class BMFont:
    def __init__(self, name):
        txt = orig_bytes(name + '.fnt').decode('latin-1')
        self.chars, self.pages = {}, {}
        for line in txt.splitlines():
            kv = dict((k, v) for k, v in re.findall(r'(\w+)=("[^"]*"|-?\d+)', line))
            if line.startswith('common'):
                self.line_h, self.base = int(kv['lineHeight']), int(kv['base'])
            elif line.startswith('page'):
                self.pages[int(kv['id'])] = orig('fonts/' + kv['file'].strip('"'))
            elif line.startswith('char '):
                self.chars[int(kv['id'])] = {k: int(v) for k, v in kv.items()}
        self.size = int(re.search(r'size=(\d+)', txt).group(1))

    def width(self, text, size):
        return sum(self.chars[ord(c)]['xadvance'] for c in text if ord(c) in self.chars) * size * N.U / self.size

    def mask(self, text, size, align='center'):
        """L mask of text at nominal font size `size` logical px (drawn at the current art scale)."""
        s = size * N.U / self.size
        lines = text.split('\n')
        widths = [sum(self.chars[ord(c)]['xadvance'] for c in l if ord(c) in self.chars) * s for l in lines]
        W, H = int(max(widths)) + 4, int(self.line_h * s * len(lines)) + 4
        out = Image.new('L', (W, H), 0)
        for li, l in enumerate(lines):
            x = (max(widths) - widths[li]) / 2 if align == 'center' else 0
            for c in l:
                g = self.chars.get(ord(c))
                if not g:
                    continue
                if g['width'] > 0 and g['height'] > 0:
                    a = self.pages[g['page']].crop((g['x'], g['y'], g['x'] + g['width'], g['y'] + g['height'])).split()[3]
                    a = a.resize((max(1, int(g['width'] * s)), max(1, int(g['height'] * s))), Image.LANCZOS)
                    out.paste(a, (int(x + g['xoffset'] * s), int(li * self.line_h * s + g['yoffset'] * s)), a)
                x += g['xadvance'] * s
        return out


def light(color, t=0.55):
    return tuple(int(c + (255 - c) * t) for c in color)


def neon_text(mask, color, glow_r=2.0):
    layer = Image.new('RGBA', mask.size, (0, 0, 0, 0))
    layer.putalpha(mask)
    halo = glow(layer, glow_r, color, 1.0)
    core = Image.new('RGBA', mask.size, light(color, 0.7) + (255,))
    core.putalpha(mask)
    return Image.alpha_composite(halo, core)


def pad_canvas(layer, margin):
    out = Image.new('RGBA', (layer.width + 2 * margin, layer.height + 2 * margin), (0, 0, 0, 0))
    out.paste(layer, (margin, margin))
    return out


def put_text(dst, mask, x, y, color, glow_r=2.0, size=None):
    if size is not None:                          # neon-alphabet text: mask is already tube-width
        tf = TubeFont.shared()
        m = tf.margin(size)
        t = tf.light(pad_canvas(mask, m).convert('L'), color, size)
        dst.alpha_composite(t, (int(x - m), int(y - m)))
        return
    m = int((6 + 2 * glow_r) * N.U)
    t = neon_text(pad_canvas(Image.merge('L', [mask]) if False else mask, m).convert('L'), color, glow_r)
    dst.alpha_composite(t, (int(x - m), int(y - m)))


def center_text(dst, mask, cx, cy, color, glow_r=2.0, size=None):
    """Draw text so the center of its actual ink bounds lands on (cx, cy)."""
    box = mask.getbbox()
    mask = mask.crop(box)
    put_text(dst, mask, cx - mask.width / 2, cy - mask.height / 2, color, glow_r, size)


def rounded_mask(w, h, r, inset=0):
    m = Image.new('L', (int(w * N.U), int(h * N.U)), 0)
    ImageDraw.Draw(m).rounded_rectangle((inset * N.U, inset * N.U, (w - inset) * N.U, (h - inset) * N.U), radius=r * N.U, fill=255)
    return m


def tile(w, h, colors, split=None, radius=14, alpha=255, bw=3.0, glow_r=2.2):
    """Dark glass card with neon border. colors: one color, or two for a split tile.
    split: None, 'diag' (top-left/bottom-right) or 'horiz' (top/bottom)."""
    size = (int(w * N.U), int(h * N.U))
    outer = rounded_mask(w, h, radius)
    inner = rounded_mask(w, h, radius, bw)
    ring = ImageChops.subtract(outer, inner)
    base = Image.new('RGBA', size, NAVY + (alpha,))
    if split is None:
        regions = [Image.new('L', size, 255)]
    else:
        a = Image.new('L', size, 0)
        d = ImageDraw.Draw(a)
        if split == 'diag':
            d.polygon([(0, 0), (size[0], 0), (0, size[1])], fill=255)
        else:
            d.rectangle((0, 0, size[0], size[1] // 2), fill=255)
        regions = [a, ImageChops.invert(a)]
    out = Image.new('RGBA', size, (0, 0, 0, 0))
    out.paste(base, (0, 0), outer)
    for col, reg in zip(colors, regions):
        wash = radial(max(size), [(0, col + (90,)), (0.9, col + (26,)), (1.0, col + (8,))]).crop((0, 0) + size)
        wash.putalpha(ImageChops.multiply(wash.split()[3], ImageChops.multiply(reg, inner)))
        out = Image.alpha_composite(out, wash)
        border = Image.new('RGBA', size, light(col, 0.15) + (255,))
        border.putalpha(ImageChops.multiply(ring, reg))
        out = Image.alpha_composite(out, border)
        out = Image.alpha_composite(glow(border, glow_r, col, 0.8), out)
    if split is not None:
        line = Image.new('RGBA', size, (0, 0, 0, 0))
        d = ImageDraw.Draw(line)
        if split == 'diag':
            d.line((size[0], 0, 0, size[1]), fill=WHITE + (230,), width=int(bw * 0.55 * N.U))
        else:
            d.line((0, size[1] // 2, size[0], size[1] // 2), fill=WHITE + (230,), width=int(bw * 0.55 * N.U))
        line.putalpha(ImageChops.multiply(line.split()[3], inner))
        out = Image.alpha_composite(out, Image.alpha_composite(glow(line, 1.6, WHITE, 0.6), line))
    return out


def stamp(dst, tile_img, i, tw):
    dst.alpha_composite(tile_img, (int(i * tw * N.U), 0))


def price_tile(font, w, h, red, blue, flip=False, radius=14, horiz=False, size=44):
    if red and blue:
        cols = (RED, CYAN) if not flip else (CYAN, RED)
        amts = (red, blue) if not flip else (blue, red)
        t = tile(w, h, cols, 'horiz' if horiz else 'diag', radius)
        sz = size * (0.8 if not horiz else 1.0)
        m1, m2 = font.mask(str(amts[0]), sz), font.mask(str(amts[1]), sz)
        pad = 9 * N.U
        if horiz:
            put_text(t, m1, w * N.U - pad - m1.width, h * N.U / 2 - pad - m1.height, cols[0], size=sz)
            put_text(t, m2, pad, h * N.U - pad - m2.height, cols[1], size=sz)
        else:
            put_text(t, m1, pad, pad * 0.8, cols[0], size=sz)
            put_text(t, m2, w * N.U - pad - m2.width, h * N.U - pad * 0.8 - m2.height, cols[1], size=sz)
        return t
    col = RED if red else CYAN
    t = tile(w, h, (col,), None, radius)
    m = font.mask(str(red or blue), size)
    pad = 10 * N.U
    put_text(t, m, w * N.U - pad - m.width, h * N.U - pad - m.height, col, size=size)
    return t


def ship_sprite(i):
    sheet = orig('res/ships/ships%d.png' % (i // 15 + 1))
    f = i % 15
    return sheet.crop((f * 128, 0, f * 128 + 128, 128))


def bought_ship_tile(i, size=149):
    t = tile(size, size, (NEUTRAL,), None, 18)
    n = int(size * N.U)
    back = radial(n, [(0, NEUTRAL + (80,)), (0.55, NEUTRAL + (24,)), (0.8, NEUTRAL + (0,)), (1, NEUTRAL + (0,))])
    t = Image.alpha_composite(t, back)
    sp = ship_sprite(i).resize((int(120 * N.U), int(120 * N.U)), Image.LANCZOS)
    t.alpha_composite(sp, ((n - sp.width) // 2, (n - sp.height) // 2))
    return t


def parse_prices():
    src = open(os.path.join(ROOT, 'core/src/com/spaceship/main/Main.java'), encoding='latin-1').read()
    ships = {int(i): (int(r), int(b)) for i, r, b in re.findall(r'INSERT INTO ships \(id, bought, reds, blues\) VALUES \((\d+), \d+, (\d+), (\d+)\)', src)}
    gal = {int(i): (int(r), int(b)) for i, r, b in re.findall(r'INSERT INTO galaxies \(id, bought, reds, blues\) VALUES \((\d+), \d+, (\d+), (\d+)\)', src)}
    ups = [int(x) for x in re.findall(r'INSERT INTO upgradesPrice \(id, bought, lifeBalls\) VALUES \(\d+, \d+, (\d+)\)', src)]
    return ships, gal, ups


def galaxy_thumb(i):
    """galaxy i (0..9) as drawn by galaxies.py, cut to the shape of the round window"""
    return Image.open(os.path.join(ASSETS, 'res', 'bgs', 'bg%s1.jpg' % GALAXIES[i])).convert('RGB').crop((0, 42, 784, 1107))


def bought_galaxy_tile(i):
    t = tile(220, 298, (NEUTRAL,), None, 22)
    th = galaxy_thumb(i)
    w, h = int(184 * N.U), int(250 * N.U)
    th = th.resize((w, h), Image.LANCZOS).convert('RGBA')
    m = Image.new('L', (w, h), 0)
    ImageDraw.Draw(m).ellipse((0, 0, w - 1, h - 1), fill=255)
    th.putalpha(m)
    ring = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(ring).ellipse((0, 0, w - 1, h - 1), outline=light(NEUTRAL, 0.2) + (255,), width=int(2.2 * N.U))
    th = Image.alpha_composite(Image.alpha_composite(glow(ring, 3, NEUTRAL, 0.9), th), ring)
    t.alpha_composite(th, (int((220 * N.U - w) / 2), int((298 * N.U - h) / 2)))
    return t


def build_galaxy_cards():
    N.set_scale(2)
    font = TubeFont()
    gal = parse_prices()[1]
    for s in (1, 2):
        price = N.canvas(1100, 298)
        bought = N.canvas(1100, 298)
        for j in range(5):
            i = (s - 1) * 5 + j
            bt = bought_galaxy_tile(i)
            stamp(bought, bt, j, 220)
            r, b = gal[i] if i in gal else (0, 0)
            stamp(price, bt if i == 0 else price_tile(font, 220, 298, r, b, flip=(i % 2 == 0), radius=22, horiz=True, size=52), j, 220)
        N.finish(price, 1100, 298, 'bgs/bgsPrice%d.png' % s)
        N.finish(bought, 1100, 298, 'bgs/bgsBought%d.png' % s)


def build_cards():
    N.set_scale(2)
    font = TubeFont()
    ships, gal, ups = parse_prices()
    for s in range(8):
        n = 5 if s == 7 else 10
        name = 'shipsPrice%d' % (75 if s == 7 else s + 1)
        bname = name.replace('Price', 'Bought')
        W = 149 * n
        price = N.canvas(W, 149)
        bought = N.canvas(W, 149)
        for j in range(n):
            i = s * 10 + j
            r, b = ships[i]
            bt = bought_ship_tile(i)
            stamp(bought, bt, j, 149)
            stamp(price, bt if i == 0 else price_tile(font, 149, 149, r, b, flip=(i % 2 == 0)), j, 149)
        N.finish(price, W, 149, 'ships/%s.png' % name)
        N.finish(bought, W, 149, 'ships/%s.png' % bname)
    build_galaxy_cards()
    sheet = N.canvas(745, 149)
    for j, v in enumerate([25, 50, 100, 150, 200]):
        t = tile(149, 149, (GOLD,), None, 14)
        m = font.mask(str(v), 44)
        put_text(t, m, 149 * N.U - 10 * N.U - m.width, 149 * N.U - 10 * N.U - m.height, GOLD, size=44)
        stamp(sheet, t, j, 149)
    N.finish(sheet, 745, 149, 'upgrades/upgradesPrice.png')


def tube_text(canvas_size, mask, size):
    """single-line tube mask of `mask` (a font.mask) centred on a canvas"""
    box = mask.getbbox()
    mask = mask.crop(box)
    out = Image.new('L', canvas_size, 0)
    out.paste(mask, ((canvas_size[0] - mask.width) // 2, (canvas_size[1] - mask.height) // 2))
    return out


def build_play():
    N.set_scale(4)
    font = TubeFont()
    w, h = 196, 98
    bw_, bh_ = 124, 68     # the lit box itself: snug around GO (the image keeps its size, the rest is room for the glow)
    mx, my = (w - bw_) // 2, (h - bh_) // 2
    size = (int(w * N.U), int(h * N.U))
    outer = rounded_mask(bw_, bh_, 20)
    inner = rounded_mask(bw_, bh_, 20, 3.4)
    ring = Image.new('L', size, 0)
    ring.paste(ImageChops.subtract(outer, inner), (mx * N.U, my * N.U))
    fill = Image.new('L', size, 0)
    fill.paste(outer, (mx * N.U, my * N.U))
    text = tube_text(size, font.mask('GO', 50), 50)
    mask = ImageChops.lighter(ring, text)
    tube = tube_rgba(mask, TUBE_WHITE, 0.055 * 50 * N.U, sig=(0.3, 0.9, 2.2), fade=6 * N.U, strength=1.15)
    base = Image.new('RGBA', size, NAVY + (0,))
    base.putalpha(fill.point(lambda v: int(v * 0.85)))
    # a wide soft halo behind everything so the button reads as the main call to action
    halo = glow(Image.alpha_composite(Image.new('RGBA', size, (0, 0, 0, 0)), Image.merge('RGBA', (ring, ring, ring, ring))), 5, TUBE_WHITE, 0.55)
    out = Image.alpha_composite(halo, base)
    out = Image.alpha_composite(out, tube)
    N.finish(out, w, h, 'gui/bGo.png')
    for name, w, h, text in [('bQuestionEN', 311, 80, 'Are you sure you\nwant to leave?'),
                             ('bQuestionES', 320, 80, 'Estas seguro de\nque quieres irte?')]:
        size = (int(w * N.U), int(h * N.U))
        m = font.mask(text, 29)
        t = tube_text(size, m, 29)
        N.finish(tube_rgba(t, TUBE_WHITE, 0.055 * 29 * N.U, sig=(0.3, 0.8, 1.4), fade=3 * N.U), w, h, 'gui/%s.png' % name)


def glass_pad(w, h):
    return tile(w, h, (NEUTRAL,), None, 40, alpha=150)


def chevron(t, w, h, direction):
    cx, cy = w * N.U / 2, h * N.U / 2
    s = 22 * N.U * 1.6
    pts = [(cx - direction * s * 0.45, cy - s), (cx + direction * s * 0.45, cy), (cx - direction * s * 0.45, cy + s)]
    layer = Image.new('RGBA', t.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.line(pts, fill=WHITE + (255,), width=int(9 * N.U), joint='curve')
    for x, y in pts:
        r = 4.5 * N.U
        d.ellipse((x - r, y - r, x + r, y + r), fill=WHITE + (255,))
    t.alpha_composite(Image.alpha_composite(glow(layer, 5, NEUTRAL, 1.0), layer))


def guide_pad(w, h, col):
    """the control overlay in the Help page's style: dark glass with a thin lit border in the pad's colour"""
    return tile(w, h, (col,), None, 32, alpha=165, bw=4.2, glow_r=3)


def build_pads():
    N.set_scale(2)
    font = TubeFont()
    # same look as the Help page overlays: neutral side pads and shield pad, purple power-up pad
    for name, mirror in [('padsLeft', None), ('padsIzq', None), ('padsRight', 'padsLeft'), ('padsDer', 'padsIzq')]:
        w, h = 160, 576
        if mirror is None:
            t = guide_pad(w, h, NEUTRAL)
            chevron(t, w, h, -1)
            N.finish(t, w, h, 'hud/%s.png' % name)
        else:
            src = Image.open(os.path.join(ASSETS, 'res/hud/%s.png' % mirror)).convert('RGBA')
            from PIL import ImageOps
            ImageOps.mirror(src).save(os.path.join(ASSETS, 'res/hud/%s.png' % name))
    for name, w, h in [('padVertical', 160, 576), ('padHorizontal', 392, 284)]:
        N.finish(glass_pad(w, h), w, h, 'hud/%s.png' % name)
    for name, text, col in [('padsShield', 'switch\nshield', NEUTRAL), ('padsItem', 'use\npower-up', PURPLE),
                            ('padsShieldEsp', 'cambiar\nescudo', NEUTRAL), ('padsItemEsp', 'usar\npoder', PURPLE)]:
        t = guide_pad(392, 284, col)
        m = font.mask(text, 40)
        # the two-line Switch Shield label sits higher so the energy bar under the pad never covers it
        center_text(t, m, t.width / 2, t.height * (0.34 if text.startswith(('switch', 'cambiar')) else 0.5), col, size=40)
        N.finish(t, 392, 284, 'hud/%s.png' % name)
    # short screens: one line at the bottom of the pad, below the energy bar
    for name, text in [('padsShieldLow', 'switch shield'), ('padsShieldLowEsp', 'cambiar escudo')]:
        t = guide_pad(392, 284, NEUTRAL)
        center_text(t, font.mask(text, 40), t.width / 2, t.height * 0.84, NEUTRAL, size=40)
        N.finish(t, 392, 284, 'hud/%s.png' % name)


def build_lightning():
    """Brighter, shinier versions of the original menu-shield bolt sprites (same shapes)."""
    from PIL import ImageFilter
    N.set_scale(2)
    for name, col in (('lightningBlue', CYAN), ('lightningRed', RED)):
        src = orig('res/shapes/%s.png' % name)
        big = src.resize((src.width * N.U, src.height * N.U), Image.LANCZOS)
        a = np.asarray(big.split()[3], dtype=np.float32) / 255.0
        hard = Image.fromarray(((a > 0.55) * 255).astype(np.uint8))
        thin = hard.filter(ImageFilter.MinFilter(5)).filter(ImageFilter.GaussianBlur(0.7 * N.U / 2))
        mid = hard.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(0.8 * N.U / 2))
        core = np.asarray(thin, dtype=np.float32) / 255.0
        body = np.asarray(mid, dtype=np.float32) / 255.0
        halo1 = np.asarray(hard.filter(ImageFilter.GaussianBlur(1.6 * N.U)), dtype=np.float32) / 255.0
        halo2 = np.asarray(hard.filter(ImageFilter.GaussianBlur(4.2 * N.U)), dtype=np.float32) / 255.0
        glow_a = np.clip(halo1 * 0.8 + halo2 * 1.1, 0, 1)
        rgb = np.zeros(a.shape + (3,), dtype=np.float32)
        for i in range(3):
            tint = col[i] / 255.0
            lite = tint + (1 - tint) * 0.55
            white = 1.0
            c = tint * glow_a * (1 - body) + lite * body * (1 - core) + white * core
            w = glow_a * (1 - body) + body * (1 - core) + core
            rgb[..., i] = np.clip(c / np.maximum(w, 1e-3), 0, 1)
        alpha = np.clip(glow_a * 0.85 + body, 0, 1)
        alpha = np.maximum(alpha, core)
        im = Image.fromarray(np.dstack([rgb * 255, alpha * 255]).astype(np.uint8))
        im.save(os.path.join(ASSETS, 'res/shapes/%s.png' % name))
        N.logical_sizes['res/shapes/%s.png' % name] = (src.width, src.height)



sys.path.insert(0, os.path.expanduser('~/.claude/skills/claude-drawing/lib'))
from cyberpunk import sign_font
from scipy import ndimage as ndi
SS_ALPHA = 4
_REF = sign_font('neon', 1000)
CAP_RATIO = -_REF.getbbox('H', anchor='ls')[1] / 1000.0     # cap height of the hairline alphabet, in em


def _font(em_px):
    return sign_font('neon', int(round(em_px * SS_ALPHA)))


def glyph_stretch(chars, em_px):
    """one horizontal stretch for the whole alphabet (the game's old letters are wider than the hairline face), so every
    letter keeps the same proportions"""
    f = _font(em_px)
    ratios = []
    for c in chars:
        ch = chr(c['id'])
        if ch.isalpha() and c['width'] > 0:
            l, t, r, b = f.getbbox(ch, anchor='ls')
            ratios.append(c['width'] * SS_ALPHA / max(r - l, 1))
    return float(np.clip(0.9 * np.median(ratios), 0.9, 1.4))


def alphabet_glyph(ch, c, base_px, P, em_px, sx, tube_w):
    """tube mask for one letter, drawn on a canvas that covers the old glyph box plus margin P: same baseline and same
    horizontal centre for every use of the letter"""
    S = SS_ALPHA
    w, h = c['width'], c['height']
    Wc, Hc = (w + 2 * P) * S, (h + 2 * P) * S
    f = _font(em_px)
    l, t, r, b = f.getbbox(ch, anchor='ls')
    tw = int(r - l + 8 * S)
    tmp = Image.new('L', (tw, Hc), 0)
    yb = (base_px - c['yoffset'] + P) * S
    ImageDraw.Draw(tmp).text((4 * S - l, yb), ch, font=f, fill=255, anchor='ls')
    tmp = tmp.resize((max(1, int(tw * sx)), Hc), Image.LANCZOS)
    can = Image.new('L', (Wc, Hc), 0)
    ink_c = (4 * S + (r - l) / 2.0) * sx                    # ink centre inside tmp
    can.paste(tmp, (int(round((w / 2.0 + P) * S - ink_c)), 0))
    hard = np.asarray(can, np.float32) > 60
    tube = ndi.distance_transform_edt(~hard) <= tube_w * S / 2.0
    tube = ndi.gaussian_filter(tube.astype(np.float32), 0.6)
    return Image.fromarray((np.clip(tube, 0, 1) * 255).astype(np.uint8)).resize((w + 2 * P, h + 2 * P), Image.LANCZOS)


class TubeFont(BMFont):
    """BMFont-compatible text source that draws with the neon alphabet (hairline face, same stretch, same even
    spacing as the in-game fonts), returning tube-width masks for baked-text images. Pair with `tube_rgba`."""

    def __init__(self, name='fonts/prototype128blueWhite'):
        BMFont.__init__(self, name)
        self.em = self.chars[72]['height'] / CAP_RATIO
        self.sx = glyph_stretch(list(self.chars.values()), self.em)
        self._ink = {}

    _shared = None

    @classmethod
    def shared(cls):
        if cls._shared is None:
            cls._shared = cls()
        return cls._shared

    def tube_w(self, size):
        return 0.055 * size * N.U

    def _scale(self, size):
        return size * N.U / self.size

    def _meta(self, ch):
        """metrics entry for a letter; accented letters use their base letter's (the hairline face draws the accent)"""
        if ord(ch) in self.chars:
            return self.chars[ord(ch)]
        import unicodedata
        base = unicodedata.normalize('NFD', ch)[0]
        return self.chars.get(ord(base)) if base != ch else None

    def _adv(self, ch, size):
        """advance of one letter in output px"""
        s = self._scale(size)
        m = None if ch == ' ' else self._meta(ch)
        if m is None:
            return self.chars.get(32, {'xadvance': self.size * 0.3})['xadvance'] * s
        return m['xadvance'] * s

    def width(self, text, size):
        return sum(self._adv(c, size) for c in text)

    def mask(self, text, size, align='center'):
        s, S = self._scale(size), SS_ALPHA
        lines = text.split('\n')
        widths = [self.width(l, size) for l in lines]
        W, H = int(max(widths)) + 4, int(self.line_h * s * len(lines)) + 4
        big = Image.new('L', (W * S, H * S), 0)
        f = _font(self.em * s)
        for li, l in enumerate(lines):
            x = (max(widths) - widths[li]) / 2 if align == 'center' else 0
            yb = (li * self.line_h + self.base) * s
            for c in l:
                adv = self._adv(c, size)
                if c != ' ' and self._meta(c) is not None:
                    l_, t_, r_, b_ = f.getbbox(c, anchor='ls')
                    tw = int(r_ - l_ + 8 * S)
                    tmp = Image.new('L', (tw, H * S), 0)
                    ImageDraw.Draw(tmp).text((4 * S - l_, yb * S), c, font=f, fill=255, anchor='ls')
                    tmp = tmp.resize((max(1, int(tw * self.sx)), H * S), Image.LANCZOS)
                    ink_c = (4 * S + (r_ - l_) / 2.0) * self.sx
                    big.paste(tmp, (int(round((x + adv / 2.0) * S - ink_c)), 0), tmp)
                x += adv
        hard = np.asarray(big, np.float32) > 60
        tube = ndi.distance_transform_edt(~hard) <= self.tube_w(size) * S / 2.0
        tube = ndi.gaussian_filter(tube.astype(np.float32), 0.6)
        return Image.fromarray((np.clip(tube, 0, 1) * 255).astype(np.uint8)).resize((W, H), Image.LANCZOS)

    def light(self, mask, color, size, fade=True):
        """the lit tube layer for a mask made by this font"""
        return tube_rgba(mask, color, self.tube_w(size), sig=(0.3, 0.9, 2.2), fade=(self.margin(size) if fade else 0))

    def margin(self, size):
        return int(0.3 * size * N.U) + 2


FONT_COLORS = {'grey': TUBE_WHITE, 'blueWhite': CYAN, 'redBlack': RED, 'yellowOrange': GOLD}


def build_neon_fonts():
    """Re-renders every bitmap font as neon (white-hot core, tinted body, glow halo).

    Glyph shapes and metrics come from the original atlases (BASE commit). Each glyph gets a transparent
    margin for its glow, so the new atlases are re-packed and the .fnt files rewritten with offsets and
    sizes adjusted (xadvance is unchanged, so text layout is identical).
    """
    from PIL import ImageFilter
    names = [n[:-4] for n in subprocess.check_output(['git', 'ls-tree', '--name-only', BASE, 'android/assets/fonts/'], cwd=ROOT).decode().split()
             if n.endswith('.fnt')]
    for path in names:
        fnt = os.path.basename(path)
        txt = orig_bytes('fonts/' + fnt + '.fnt').decode('latin-1')
        color = next(c for k, c in FONT_COLORS.items() if k in fnt)
        size = int(re.search(r'size=(\d+)', txt).group(1))
        pages = {}
        header, chars, tail = [], [], []
        for line in txt.splitlines():
            if line.startswith('page'):
                kv = dict(re.findall(r'(\w+)=("[^"]*"|-?\d+)', line))
                pages[int(kv['id'])] = orig('fonts/' + kv['file'].strip('"'))
            elif line.startswith('char '):
                chars.append({k: int(v) for k, v in re.findall(r'(\w+)=(-?\d+)', line)})
            elif line.startswith('kerning') or line.startswith('chars'):
                if line.startswith('kerning'):
                    tail.append(line)
            else:
                header.append(line)
        P = int(size * 0.3) + 2
        base_px = int(re.search(r'base=(\d+)', txt).group(1))
        cap_old = next(c['height'] for c in chars if c['id'] == 72)
        em_px = cap_old / (CAP_RATIO)
        sx = glyph_stretch(chars, em_px)
        glyphs = []
        for c in chars:
            if c['id'] != 32 and c['width'] > 0:
                # keep the original advances (so every layout stays as wide as before), the letter centred on its advance
                c['xoffset'] = int(round(c['xadvance'] / 2.0 - c['width'] / 2.0))
            w, h = c['width'], c['height']
            W, H = w + 2 * P, h + 2 * P
            if w > 0 and h > 0:
                m = alphabet_glyph(chr(c['id']), c, base_px, P, em_px, sx, 0.055 * size)
                glyphs.append((c, tube_rgba(m, color, 0.055 * size, sig=(0.3, 0.9, 2.2), fade=P), W, H))
            else:
                glyphs.append((c, Image.new('RGBA', (W, H), (0, 0, 0, 0)), W, H))
        # shelf-pack into one page
        AW = 1024
        x = y = rowh = 0
        placed = []
        for c, im, W, H in glyphs:
            if x + W > AW:
                x, y, rowh = 0, y + rowh + 2, 0
            placed.append((c, im, x, y, W, H))
            x += W + 2
            rowh = max(rowh, H)
        AH = 256
        while AH < y + rowh + 2:
            AH *= 2
        atlas = Image.new('RGBA', (AW, AH), (0, 0, 0, 0))
        out = []
        for c, im, px, py, W, H in placed:
            atlas.paste(im, (px, py))
            out.append(('char id=%d x=%d y=%d width=%d height=%d xoffset=%d yoffset=%d xadvance=%d page=0 chnl=0' %
                        (c['id'], px, py, W, H, c['xoffset'] - P, c['yoffset'] - P, c['xadvance'])))
        png = 'neon_%s.png' % fnt
        atlas.save(os.path.join(ASSETS, 'fonts', png))
        lines = []
        for h in header:
            if h.startswith('info'):
                # tell libGDX about the glow margin: it subtracts padding from width, cap height and line height
                h = re.sub(r'padding=[\d,\-]+', 'padding=%d,%d,%d,%d' % (P, P, P, P), h)
            if h.startswith('common'):
                h = re.sub(r'lineHeight=(\d+)', lambda m: 'lineHeight=%d' % (int(m.group(1)) + 2 * P), h)
                h = re.sub(r'base=(\d+)', lambda m: 'base=%d' % (int(m.group(1)) + 0), h)
                h = re.sub(r'scaleW=\d+', 'scaleW=%d' % AW, h)
                h = re.sub(r'scaleH=\d+', 'scaleH=%d' % AH, h)
                h = re.sub(r'pages=\d+', 'pages=1', h)
            lines.append(h)
        lines.append('page id=0 file="%s"' % png)
        lines.append('chars count=%d' % len(out))
        lines += out
        if tail:
            lines.append('kernings count=%d' % len(tail))
            lines += tail
        with open(os.path.join(ASSETS, 'fonts', fnt + '.fnt'), 'w', encoding='latin-1') as fh:
            fh.write('\n'.join(lines) + '\n')


if __name__ == '__main__':
    parts = sys.argv[1:] or ['fonts', 'hud', 'cards', 'pads', 'play', 'lightning']
    if 'fonts' in parts:
        build_fonts()
    if 'hud' in parts:
        build_hud()
    if 'cards' in parts:
        build_cards()
    if 'galaxies' in parts:
        build_galaxy_cards()
    if 'pads' in parts:
        build_pads()
    if 'play' in parts:
        build_play()
    if 'lightning' in parts:
        build_lightning()
    if 'neonfonts' in parts:
        build_neon_fonts()
    N.write_manifest()
    print('done', parts)
