"""Achievement icons and texts for Play Games (512x512) and for Game Center (1024x1024, English and Spanish).

Run from the repo root:
  python3 tools/art/achievements.py         -> store/achievements/*.png, achievements.csv and the Play Console import zips
  python3 tools/art/achievements.py --ios   -> store/ios/achievements/*.jpg and achievements.csv, to enter in App Store Connect
"""
import csv, os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(__file__))
import neon as N
import neon_ui as UI
import store as S

OUT = os.path.join(UI.ROOT, 'store', 'achievements')
os.makedirs(OUT, exist_ok=True)
CYAN, RED, GOLD, PURPLE, WHITE = (40, 200, 255), (255, 40, 60), (255, 190, 40), (180, 90, 255), (235, 235, 240)
PLATINUM = (170, 205, 255)

# (key, group word, threshold, color, name, description, points)
ACH = [
    ('score_25', 'ORBS', 25, CYAN, 'First Glow', 'Collect 25 orbs of each color in a single game.', 10),
    ('score_50', 'ORBS', 50, CYAN, 'Rising Star', 'Collect 50 orbs of each color in a single game.', 15),
    ('score_75', 'ORBS', 75, CYAN, 'Orb Hunter', 'Collect 75 orbs of each color in a single game.', 20),
    ('score_100', 'ORBS', 100, CYAN, 'Century', 'Collect 100 orbs of each color in a single game.', 30),
    ('score_200', 'ORBS', 200, CYAN, 'Orb Master', 'Collect 200 orbs of each color in a single game.', 45),
    ('score_300', 'ORBS', 300, CYAN, 'Orb Legend', 'Collect 300 orbs of each color in a single game.', 60),
    ('ships_1', 'SHIPS', 1, WHITE, 'Hangar Door', 'Unlock your first extra ship.', 5),
    ('ships_5', 'SHIPS', 5, WHITE, 'Small Squadron', 'Unlock 5 ships.', 10),
    ('ships_10', 'SHIPS', 10, WHITE, 'Fleet Captain', 'Unlock 10 ships.', 15),
    ('ships_25', 'SHIPS', 25, WHITE, 'Admiral', 'Unlock 25 ships.', 25),
    ('ships_50', 'SHIPS', 50, WHITE, 'Armada', 'Unlock 50 ships.', 40),
    ('ships_74', 'SHIPS', 74, WHITE, 'Complete Fleet', 'Unlock 74 ships.', 60),
    ('galaxies_1', 'GALAXIES', 1, PURPLE, 'Stargazer', 'Unlock your first extra galaxy.', 15),
    ('galaxies_5', 'GALAXIES', 5, PURPLE, 'Voyager', 'Unlock 5 galaxies.', 30),
    ('galaxies_9', 'GALAXIES', 9, PURPLE, 'Galaxy Hopper', 'Unlock 9 galaxies.', 50),
    ('games_1', 'GAMES', 1, RED, 'Lift Off', 'Play your first game.', 5),
    ('games_10', 'GAMES', 10, RED, 'Getting Hooked', 'Play 10 games.', 10),
    ('games_25', 'GAMES', 25, RED, 'Regular', 'Play 25 games.', 15),
    ('games_50', 'GAMES', 50, RED, 'Dedicated Pilot', 'Play 50 games.', 25),
    ('games_100', 'GAMES', 100, RED, 'Veteran', 'Play 100 games.', 40),
    ('games_500', 'GAMES', 500, RED, 'Orbital Lifer', 'Play 500 games.', 60),
    ('upgrades_1', 'UPGRADES', 1, GOLD, 'Tinkerer', 'Buy your first upgrade.', 10),
    ('upgrades_5', 'UPGRADES', 5, GOLD, 'Mechanic', 'Buy 5 upgrades.', 20),
    ('upgrades_10', 'UPGRADES', 10, GOLD, 'Engineer', 'Buy 10 upgrades.', 40),
    ('upgrades_18', 'UPGRADES', 18, GOLD, 'Fully Upgraded', 'Buy 18 upgrades.', 60),
    ('platinum', 'PLATINUM', 0, PLATINUM, 'Platinum', 'Unlock all the other achievements.', 100),
]


# Game Center: (name in Spanish, before earning it in Spanish, after earning it in Spanish). Words as in the game's own Spanish.
ES = {
    'score_25': ('Primer brillo', 'Recoge 25 orbes de cada color en una sola partida.', 'Recogiste 25 orbes de cada color en una sola partida.'),
    'score_50': ('Estrella naciente', 'Recoge 50 orbes de cada color en una sola partida.', 'Recogiste 50 orbes de cada color en una sola partida.'),
    'score_75': ('Cazador de orbes', 'Recoge 75 orbes de cada color en una sola partida.', 'Recogiste 75 orbes de cada color en una sola partida.'),
    'score_100': ('Centenar', 'Recoge 100 orbes de cada color en una sola partida.', 'Recogiste 100 orbes de cada color en una sola partida.'),
    'score_200': ('Maestro de los orbes', 'Recoge 200 orbes de cada color en una sola partida.', 'Recogiste 200 orbes de cada color en una sola partida.'),
    'score_300': ('Leyenda de los orbes', 'Recoge 300 orbes de cada color en una sola partida.', 'Recogiste 300 orbes de cada color en una sola partida.'),
    'ships_1': ('Puerta del hangar', 'Desbloquea tu primera nave extra.', 'Desbloqueaste tu primera nave extra.'),
    'ships_5': ('Pequeño escuadrón', 'Desbloquea 5 naves.', 'Desbloqueaste 5 naves.'),
    'ships_10': ('Capitán de flota', 'Desbloquea 10 naves.', 'Desbloqueaste 10 naves.'),
    'ships_25': ('Almirante', 'Desbloquea 25 naves.', 'Desbloqueaste 25 naves.'),
    'ships_50': ('Armada', 'Desbloquea 50 naves.', 'Desbloqueaste 50 naves.'),
    'ships_74': ('Flota completa', 'Desbloquea 74 naves.', 'Desbloqueaste 74 naves.'),
    'galaxies_1': ('Observador de estrellas', 'Desbloquea tu primera galaxia extra.', 'Desbloqueaste tu primera galaxia extra.'),
    'galaxies_5': ('Viajero', 'Desbloquea 5 galaxias.', 'Desbloqueaste 5 galaxias.'),
    'galaxies_9': ('Saltador de galaxias', 'Desbloquea 9 galaxias.', 'Desbloqueaste 9 galaxias.'),
    'games_1': ('Despegue', 'Juega tu primera partida.', 'Jugaste tu primera partida.'),
    'games_10': ('Enganchado', 'Juega 10 partidas.', 'Jugaste 10 partidas.'),
    'games_25': ('Habitual', 'Juega 25 partidas.', 'Jugaste 25 partidas.'),
    'games_50': ('Piloto dedicado', 'Juega 50 partidas.', 'Jugaste 50 partidas.'),
    'games_100': ('Veterano', 'Juega 100 partidas.', 'Jugaste 100 partidas.'),
    'games_500': ('Toda una vida en órbita', 'Juega 500 partidas.', 'Jugaste 500 partidas.'),
    'upgrades_1': ('Aprendiz', 'Compra tu primera mejora.', 'Compraste tu primera mejora.'),
    'upgrades_5': ('Mecánico', 'Compra 5 mejoras.', 'Compraste 5 mejoras.'),
    'upgrades_10': ('Ingeniero', 'Compra 10 mejoras.', 'Compraste 10 mejoras.'),
    'upgrades_18': ('Todo mejorado', 'Compra 18 mejoras.', 'Compraste 18 mejoras.'),
    'platinum': ('Platino', 'Desbloquea todos los demás logros.', 'Desbloqueaste todos los demás logros.'),
}
PAST = {'Collect': 'collected', 'Unlock': 'unlocked', 'Play': 'played', 'Buy': 'bought'}


def earned(desc):
    """'Unlock 5 ships.' -> 'You unlocked 5 ships.' (Game Center shows another text once it is earned)"""
    verb, rest = desc.split(' ', 1)
    return 'You %s %s' % (PAST[verb], rest)


SINGULAR = {'SHIPS': 'SHIP', 'GALAXIES': 'GALAXY', 'GAMES': 'GAME', 'UPGRADES': 'UPGRADE', 'ORBS': 'ORB'}


def trophy_layer(h, color):
    """A filled, glowing platinum trophy (cup with handles and a star, stem, base), about h px tall; RGBA with transparent background."""
    import math
    W = 1000
    ss = 2
    m = Image.new('L', (W * ss, W * ss), 0)
    d = ImageDraw.Draw(m)
    X = lambda v: v * ss
    cx = 500
    top, bot = 120, 430
    pts = []
    for i in range(0, 101):
        t = i / 100.0
        y = top + (bot - top) * t
        hw = 46 + 150 * math.sqrt(max(0.0, 1 - t ** 2.0))
        pts.append((cx - hw, y))
    right = [(2 * cx - x, y) for x, y in pts]
    d.polygon([(X(x), X(y)) for x, y in pts + right[::-1]], fill=255)
    for sgn in (-1, 1):   # handles: open rings hugging the cup
        x0 = cx + sgn * 150
        d.arc((X(x0 - 120), X(150), X(x0 + 120), X(360)), 90 if sgn < 0 else 270, 270 if sgn < 0 else 90, fill=255, width=X(34))
    d.rectangle((X(cx - 30), X(bot - 10), X(cx + 30), X(bot + 120)), fill=255)
    d.rounded_rectangle((X(cx - 120), X(bot + 105), X(cx + 120), X(bot + 148)), radius=X(14), fill=255)
    m = m.resize((W, W), Image.LANCZOS)
    # silver gradient with a bright left edge
    yy, xx = np.mgrid[0:W, 0:W].astype(np.float32)
    v = np.clip((yy - 110) / 480.0, 0, 1)
    base = np.stack([245 - 90 * v, 248 - 70 * v, 255 - 30 * v], -1)
    spec = np.exp(-((xx - (cx - 95)) / 28.0) ** 2) * (yy > 150) * (yy < 440) * 0.55
    base = np.clip(base + spec[..., None] * 90, 0, 255)
    fill = Image.fromarray(np.dstack([base, np.asarray(m, dtype=np.float32)]).astype(np.uint8))
    # star emblem cut into the cup
    star = Image.new('L', (W, W), 0)
    sd = ImageDraw.Draw(star)
    # a small fighter (nose up) instead of a star
    half = [(0, -92), (14, -52), (18, -14), (74, 46), (74, 74), (24, 44), (16, 76), (0, 62)]
    k = 1.2
    sp = [(cx + k * x, 280 + k * y) for x, y in half] + [(cx - k * x, 280 + k * y) for x, y in half[::-1]]
    sd.polygon(sp, fill=255)
    fa = np.asarray(fill, dtype=np.float32).copy()
    fa[..., :3] = np.where(np.asarray(star)[..., None] > 0, np.array([90, 125, 190], np.float32), fa[..., :3])
    fill = Image.fromarray(fa.astype(np.uint8))
    halo = m.filter(ImageFilter.GaussianBlur(20)).point(lambda a: min(255, int(a * 1.2)))
    out = Image.new('RGBA', (W, W), (0, 0, 0, 0))
    glow = Image.new('RGBA', (W, W), color + (0,))
    glow.putalpha(halo)
    out = Image.alpha_composite(out, glow)
    out = Image.alpha_composite(out, fill)
    box = out.getbbox()
    out = out.crop((box[0] - 60, box[1] - 60, box[2] + 60, box[3] + 60))
    k = h / (box[3] - box[1] + 120)
    return out.resize((int(out.width * k), int(out.height * k)), Image.LANCZOS)


def platinum_icon(color, k=1):
    size = 512 * k
    im = S.background(size, size, seed=77, stars=0.6)
    for inset, width in ((40 * k, 12 * k), (74 * k, 8 * k)):
        ring = Image.new('L', (size, size), 0)
        ImageDraw.Draw(ring).ellipse((inset, inset, size - inset, size - inset), outline=255, width=width)
        im = S.add(im, UI.neon_text(ring, color, 8.0), (size / 2, size / 2))
    im = S.add(im, trophy_layer(236 * k, color), (size / 2, 212 * k))
    f = UI.BMFont('fonts/prototype128blueWhite')
    t = UI.neon_text(S.pad(f.mask('PLATINUM', 26), 40 * k), color, 3.0)
    im = S.add(im, t, (size / 2, 352 * k))
    return im.convert('RGB')


def icon(group, number, color, k=1):
    """k = 1: 512 px, k = 2: 1024 px (text and glow sizes follow the art scale)"""
    N.set_scale(k)
    if group == 'PLATINUM':
        return platinum_icon(color, k)
    if number == 1:
        group = SINGULAR[group]
    size = 512 * k
    im = S.background(size, size, seed=sum(map(ord, group[:3])) + number, stars=0.6)
    ring = Image.new('L', (size, size), 0)
    d = ImageDraw.Draw(ring)
    d.ellipse((46 * k, 46 * k, size - 46 * k, size - 46 * k), outline=255, width=14 * k)
    layer = UI.neon_text(ring, color, 9.0)
    im = S.add(im, layer, (size / 2, size / 2))
    f = UI.BMFont('fonts/prototype128blueWhite')
    num = str(number)
    h = 100 if len(num) < 3 else 78
    t = UI.neon_text(S.pad(f.mask(num, h), 40 * k), color, 3.0)
    im = S.add(im, t, (size / 2, size / 2 - 18 * k))
    lab = UI.neon_text(S.pad(f.mask(group, 22), 30 * k), color, 2.5)
    im = S.add(im, lab, (size / 2, size / 2 + 78 * k))
    return im.convert('RGB')


def build_zip(mapping_name):
    """ZIP for Play Console > Play Games Services > Achievements > Import (CSV files have no header row, no commas in text)."""
    import io, zipfile
    path = os.path.join(OUT, 'import-%s.zip' % ('console-name' if mapping_name == 'AchievementsIconsMappings.csv' else 'docs-name'))
    meta, maps = io.StringIO(), io.StringIO()
    for i, (key, group, n, color, name, desc, pts) in enumerate(ACH, 1):
        assert ',' not in name + desc
        meta.write('%s,%s,False,,Revealed,%d,%d\n' % (name, desc, pts, i))
        maps.write('%s,%s.png\n' % (name, key))
    with zipfile.ZipFile(path, 'w', zipfile.ZIP_DEFLATED) as z:
        z.writestr('AchievementsMetadata.csv', meta.getvalue())
        z.writestr(mapping_name, maps.getvalue())
        for a in ACH:
            z.write(os.path.join(OUT, a[0] + '.png'), a[0] + '.png')
    return path


def ios():
    """Game Center: 1024x1024 images and one row per achievement with everything App Store Connect asks for."""
    out = os.path.join(UI.ROOT, 'store', 'ios', 'achievements')
    os.makedirs(out, exist_ok=True)
    with open(os.path.join(out, 'achievements.csv'), 'w', newline='', encoding='utf-8') as fh:
        w = csv.writer(fh)
        w.writerow(['reference_name', 'id', 'points', 'image', 'name_en', 'before_en', 'earned_en', 'name_es', 'before_es', 'earned_es'])
        for key, group, n, color, name, desc, pts in ACH:
            icon(group, n, color, 2).save(os.path.join(out, key + '.jpg'), quality=92, dpi=(72, 72))
            w.writerow([name, key, pts, key + '.jpg', name, desc, earned(desc)] + list(ES[key]))
    print(len(ACH), 'achievements,', sum(a[6] for a in ACH), 'points')


if __name__ == '__main__' and '--ios' in sys.argv:
    ios()
elif __name__ == '__main__':
    rows = []
    for key, group, n, color, name, desc, pts in ACH:
        icon(group, n, color).save(os.path.join(OUT, key + '.png'))
        rows.append([key, name, desc, pts, key + '.png'])
    with open(os.path.join(OUT, 'achievements.csv'), 'w', newline='') as fh:
        w = csv.writer(fh)
        w.writerow(['key', 'name', 'description', 'points', 'icon'])
        w.writerows(rows)
    build_zip('AchievementsIconsMappings.csv')
    build_zip('AchievementsIconMappings.csv')
    print(len(rows), 'achievements,', sum(r[3] for r in rows), 'points')
