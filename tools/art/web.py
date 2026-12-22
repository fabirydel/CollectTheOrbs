"""Images for the web page in docs/ (served at fabirydel.com/CollectTheOrbs).

Run from anywhere:  python3 tools/art/web.py   (needs numpy, scipy and Pillow)
Reads the game's own sprites and the store art, writes compressed copies to docs/img/.
trailer.webp (a frame of the trailer), short.webp, shot-*.webp and upgrades.webp come from files that are not in the repo, so they are not made here.
"""
import csv, json, os, re, sys
from PIL import Image, ImageFilter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import neon as N
import orb

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'android', 'assets')
RES = os.path.join(ASSETS, 'res')
STORE = os.path.join(ROOT, 'store')
OUT = os.path.join(ROOT, 'docs', 'img')
os.makedirs(OUT, exist_ok=True)


def load(*path):
    return Image.open(os.path.join(*path)).convert('RGBA')


def frame(sheet, i, w=None):
    w = w or sheet.height
    return sheet.crop((i * w, 0, i * w + w, sheet.height))


def fit(im, w, h=None):
    return im.resize((w, h or round(im.height * w / im.width)), Image.LANCZOS)


def save(im, name, q=80, alpha=True):
    if not alpha:
        im = im.convert('RGB')
    im.save(os.path.join(OUT, name), quality=q, method=6)


def strip(frames, name, cols=None, q=80):
    """Equal square frames packed into one sheet."""
    cols = cols or len(frames)
    s = frames[0].width
    out = Image.new('RGBA', (cols * s, -(-len(frames) // cols) * s))
    for i, f in enumerate(frames):
        out.paste(f, (i % cols * s, i // cols * s))
    save(out, name, q)


def wordmark(lines, name, width):
    """Text set in the game's own neon font (a bitmap font, 40 px of glow around each letter)."""
    base = os.path.join(ASSETS, 'fonts')
    sheet = load(base, 'neon_prototype96grey.png')
    glyphs = {}
    for ln in open(os.path.join(base, 'prototype96grey.fnt'), encoding='latin-1'):
        if ln.startswith('char '):
            g = {k: int(v) for k, v in re.findall(r'(\w+)=(-?\d+)', ln)}
            glyphs[g['id']] = g
    pad, lead = 60, 100
    sizes = [sum(glyphs[ord(c)]['xadvance'] for c in t) for t in lines]
    out = Image.new('RGBA', (max(sizes) + 2 * pad, lead * len(lines) + 2 * pad + 40))
    for n, t in enumerate(lines):
        x = pad
        for c in t:
            g = glyphs[ord(c)]
            if c != ' ':
                box = (g['x'], g['y'], g['x'] + g['width'], g['y'] + g['height'])
                layer = Image.new('RGBA', out.size)
                layer.paste(sheet.crop(box), (x + g['xoffset'], pad + n * lead + g['yoffset']))
                out = Image.alpha_composite(out, layer)
            x += g['xadvance']
    out = out.crop(out.getbbox())
    save(fit(out, min(width, out.width)), name, 88)


wordmark(['Collect', 'The Orbs'], 'wordmark.webp', 900)

ships = [frame(load(RES, 'ships', 'ships%d.png' % n), i) for n in range(1, 6) for i in range(15)]
strip(ships, 'ships.webp', 15, 78)

# The orbs' 16-frame energy loop, drawn larger than in the game: one row per color (blue, red, gold, purple).
strip([orb.render(160, c, f / orb.FRAMES, ss=2) for c in (N.CYAN, N.RED, N.GOLD, N.PURPLE) for f in range(orb.FRAMES)], 'orbs.webp', orb.FRAMES, 76)

# Shield highlight and shock ring.
strip([fit(load(RES, 'fx', n + '.png'), 256) for n in ('shield_glint', 'ring_wave')], 'fx.webp', q=85)

for n in ('forceFields', 'glows'):
    s = load(RES, 'shapes', n + '.png')
    strip([fit(frame(s, i), 320) for i in (0, 1)], 'shield.webp' if n == 'forceFields' else 'glow.webp', q=80)

items = load(RES, 'objects', 'objects.png')
strip([fit(frame(items, i), 200) for i in range(10)], 'powerups.webp', 5, 82)

# Galaxies: the inside of each oval window on the Galaxies page.
gal = [load(RES, 'bgs', 'bgsBought%d.png' % n).crop((i * 440 + 40, 54, i * 440 + 400, 542)) for n in (1, 2) for i in range(5)]
for i, g in enumerate(gal):
    save(fit(g, 300), 'galaxy-%d.webp' % (i + 1), 72)

rows = list(csv.DictReader(open(os.path.join(STORE, 'achievements', 'achievements.csv'))))
strip([fit(load(STORE, 'achievements', r['icon']), 200) for r in rows], 'badges.webp', 7, 80)

# The blue fighter from the store banner on its own, with the glow that hugs its outline.
src = Image.open(os.path.join(ROOT, 'tools', 'art', 'src', 'original_ship.png')).convert('RGBA')
m = 90
ship = Image.new('RGBA', (src.width + 2 * m, src.height + 2 * m))
ship.paste(src, (m, m))
out = Image.new('RGBA', ship.size, (70, 185, 255, 0))
for radius, strength in ((34, 0.4), (16, 0.6), (7, 0.8), (3, 1.0)):
    a = ship.split()[3].filter(ImageFilter.GaussianBlur(radius)).point(lambda v: min(255, int(v * 1.6 * strength)))
    glow = Image.new('RGBA', ship.size, (70, 185, 255, 0))
    glow.putalpha(a)
    out = Image.alpha_composite(out, glow)
save(Image.alpha_composite(out, ship), 'ship.webp', 80)
print('ship.webp', ship.size, 'margin', m)

# Score digits in the game's neon font, blue on the first row and red on the second, each centred in a 130 x 180 cell.
digits = Image.new('RGBA', (1300, 360))
adv = []
for row, name in enumerate(('blueWhite', 'redBlack')):
    sheet = load(ASSETS, 'fonts', 'neon_prototype128%s.png' % name)
    adv.append([0] * 10)
    for ln in open(os.path.join(ASSETS, 'fonts', 'prototype128%s.fnt' % name), encoding='latin-1'):
        if ln.startswith('char '):
            c = {k: int(v) for k, v in re.findall(r'(\w+)=(-?\d+)', ln)}
            d = c['id'] - 48
            if 0 <= d <= 9:
                g = sheet.crop((c['x'], c['y'], c['x'] + c['width'], c['y'] + c['height']))
                adv[row][d] = c['xadvance']
                g = g.crop((max(0, (g.width - 130) // 2), 0, min(g.width, (g.width + 130) // 2), g.height))
                digits.paste(g, (d * 130 + (130 - g.width) // 2, row * 180 + (180 - g.height) // 2))
save(digits, 'digits.webp', 85)

# Engine positions of the 75 ships (x, y, width in a 128 px frame) and the digit widths.
nozzles = [[float(v) for v in ln.split()[1:]] for ln in open(os.path.join(RES, 'ships', 'nozzles.txt')) if ln.strip()]
with open(os.path.join(OUT, 'meta.json'), 'w') as f:
    json.dump({'nozzles': nozzles, 'digits': adv[0]}, f, separators=(',', ':'))

load(STORE, 'feature-1024x500.png').convert('RGB').save(os.path.join(OUT, 'share.jpg'), quality=86, optimize=True)
icon = load(STORE, 'icon-512.png').convert('RGB')
fit(icon, 180).save(os.path.join(OUT, 'icon-180.png'), optimize=True)
fit(icon, 48).save(os.path.join(OUT, 'icon-48.png'), optimize=True)
