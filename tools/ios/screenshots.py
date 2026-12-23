"""Takes iPhone screenshots (1320 x 2868, Apple's 6.9" size) of the desktop build with the iPhone layout.

Run from anywhere:  python3 tools/ios/screenshots.py [--load SECONDS] [--jobs N] [NAME ...]

The game is played on a copy of the assets with a staged save, so your own desktop saves are not touched. Orbs fall at
random: every gameplay scene gives several pictures. Look at them in /tmp/cto_screenshots/NAME/ and copy the best ones to
store/ios/screenshots/.
  --load   seconds from the start of the game to the main menu (default 35; about 75 without a graphics card)
  --jobs   how many games to run at once (default 1)
"""
import argparse, os, shutil, signal, sqlite3, struct, subprocess, sys, time
from concurrent.futures import ThreadPoolExecutor

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = '/tmp/cto_screenshots'
SIZE = (1320, 2868)

# Collect both colors for a while first, at a higher speed (more orbs), then go back to one where the trails are short
PLAY = ['tap 224 304', 'wait 9000', 'god', 'tier 4'] + ['hold 60 800 5', 'wait 2500', 'tap 224 900', 'hold 400 800 5', 'wait 2500',
        'hold 400 800 4', 'tap 224 900', 'wait 1500'] * 20 + ['tier 1']
# From "smooth" on, "wait" is game time. 5 s fill the screen with evenly spaced orbs.
SMOOTH = ['smooth', 'hold 60 800 25', 'wait 5000']


def shots(n, gap):
    return [c for i in range(1, n + 1) for c in ('shot %d' % i, 'wait %d' % gap)]


# "sky KIND Y" brings up a planet, black hole or comet, so that every picture has one
# name: (galaxy 0..9, ship 0..74, power-ups held, commands after the main menu shows)
SCENES = {
    'menu': (5, 25, None, ['sky giant 0.8', 'wait 500', 'shot menu1', 'wait 1500', 'shot menu2', 'wait 1500', 'shot menu3', 'tap 109 494', 'wait 8000', 'shot ships']),
    'galaxies': (8, 25, None, ['tap 163 595', 'wait 8000', 'sky rock 0.3', 'wait 500', 'shot galaxies']),
    'blue': (7, 20, '2,4,9', PLAY + SMOOTH + ['sky storm 0.66'] + shots(6, 450)),
    'red': (5, 73, '3,4,9', PLAY + SMOOTH[:1] + ['tap 224 900'] + SMOOTH[1:] + ['sky hole 0.7'] + shots(6, 450)),
    'gold': (9, 46, '9,4,2', PLAY + SMOOTH + ['tap 224 680', 'wait 700', 'sky ice 0.66'] + shots(6, 450)),
}


def start(out, work, **extra):
    env = dict(os.environ, CTO_DEV_DIR=out, CTO_WORKDIR=work, CTO_IOS='1', **extra)
    subprocess.run([os.path.join(ROOT, 'tools', 'dev', 'desktop.sh'), 'start'], env=env, check=True)


def signal_to(pid, sig):
    """False if that process is gone."""
    try:
        os.kill(pid, sig)
        return True
    except ProcessLookupError:
        return False


def running(pid):
    return signal_to(pid, 0)


def stop(out):
    """Asks the game to quit; if it does not within 20 s (frozen), stops that process."""
    try:
        with open(os.path.join(out, 'pid')) as fh:
            pid = int(fh.read())
        os.remove(os.path.join(out, 'pid'))
    except (OSError, ValueError):
        return      # it never started
    with open(os.path.join(out, 'cmd'), 'w') as fh:
        fh.write('quit\n')
    for sig, seconds in ((signal.SIGTERM, 20), (signal.SIGKILL, 5)):
        end = time.time() + seconds
        while running(pid):
            if time.time() > end:
                signal_to(pid, sig)
                break
            time.sleep(0.2)


def new_game():
    """A copy of the assets, without your own saves: the game makes new ones on its first start."""
    base = os.path.join(OUT, 'new-game')
    shutil.rmtree(base, ignore_errors=True)
    shutil.copytree(os.path.join(ROOT, 'android', 'assets'), base, ignore=shutil.ignore_patterns('*.db', '*.db-journal'))
    first = os.path.join(OUT, 'first-start')
    try:
        start(first, base)
    finally:
        stop(first)


def stage(folder, galaxy, ship):
    """The save of somebody who has played for a while."""
    shutil.copytree(os.path.join(OUT, 'new-game'), folder)
    def run(db, sql):
        con = sqlite3.connect(os.path.join(folder, db + '.db'))
        with con:
            con.execute(sql)
        con.close()
    ships = set(range(15)) | {ship}
    galaxies = {0, 1, 2, 4, 5, galaxy}
    run('ships', 'UPDATE ships SET bought = id IN (%s)' % ','.join(map(str, ships)))
    run('galaxies', 'UPDATE galaxies SET bought = id IN (%s)' % ','.join(map(str, galaxies)))
    run('upgrades', 'UPDATE upgrades SET shipSpeed = 3, lifesTotal = 4, lifesStarts = 3, objectsRoom = 3, objectsDuration = 2')
    run('stats', 'UPDATE stats SET games = 40')
    run('seleccionsAndNumbers', 'UPDATE seleccionsAndNumbers SET highScore = 128, redBalls = 655, blueBalls = 640, lifeBalls = 210, '
        'language = 1, shipSelected = %d, galaxySelected = %d, ships = %d, galaxies = %d, upgrades = 6' % (ship, galaxy, len(ships) - 1, len(galaxies) - 1))
    os.makedirs(os.path.join(folder, '.prefs'), exist_ok=True)
    with open(os.path.join(folder, '.prefs', 'tutorial'), 'w') as fh:     # the guided first run is done
        fh.write('<?xml version="1.0" encoding="UTF-8" standalone="no"?><!DOCTYPE properties SYSTEM "http://java.sun.com/dtd/properties.dtd">'
                 '<properties><entry key="done">true</entry></properties>')


def png_size(path):
    with open(path, 'rb') as fh:
        return struct.unpack('>II', fh.read(24)[16:24])


def take(name, load):
    """One scene; a problem in it is reported and does not stop the others."""
    try:
        return play(name, load)
    except Exception as e:
        return '%s: FAILED (%s), see %s/run.log' % (name, e, os.path.join(OUT, name))
    finally:
        stop(os.path.join(OUT, name))


def play(name, load):
    galaxy, ship, items, commands = SCENES[name]
    out, work = os.path.join(OUT, name), os.path.join(OUT, name + '-game')
    shutil.rmtree(out, ignore_errors=True)
    shutil.rmtree(work, ignore_errors=True)
    stage(work, galaxy, ship)
    start(out, work, CTO_SIZE='%dx%d' % SIZE, **({'CTO_ITEMS': items} if items else {}))
    os.remove(os.path.join(out, 'idle'))
    with open(os.path.join(out, 'cmd.tmp'), 'w') as fh:
        fh.write('\n'.join(['wait %d' % (load * 1000)] + commands) + '\n')
    os.rename(os.path.join(out, 'cmd.tmp'), os.path.join(out, 'cmd'))
    end = time.time() + 900
    while not os.path.exists(os.path.join(out, 'idle')) and time.time() < end:
        time.sleep(0.5)
    done = os.path.exists(os.path.join(out, 'idle'))
    stop(out)
    pictures = [os.path.join(out, f) for f in sorted(os.listdir(out)) if f.endswith('.png')]
    wrong = [p for p in pictures if png_size(p) != SIZE]
    if not done or wrong or len(pictures) != sum(c.startswith('shot') for c in commands):
        return '%s: FAILED (%s), see %s/run.log' % (name, 'wrong size %dx%d' % png_size(wrong[0]) if wrong else 'pictures missing', out)
    shutil.rmtree(work, ignore_errors=True)
    return '%s: %s' % (name, ' '.join(pictures))


if __name__ == '__main__':
    ap = argparse.ArgumentParser()
    ap.add_argument('names', nargs='*', metavar='NAME', help=', '.join(SCENES))
    ap.add_argument('--load', type=int, default=35)
    ap.add_argument('--jobs', type=int, default=1)
    a = ap.parse_args()
    unknown = [n for n in a.names if n not in SCENES]
    if unknown:
        ap.error('unknown scene: %s' % ' '.join(unknown))
    os.makedirs(OUT, exist_ok=True)
    new_game()
    with ThreadPoolExecutor(a.jobs) as pool:
        results = list(pool.map(lambda n: take(n, a.load), a.names or list(SCENES)))
    print('\n'.join(results))
    sys.exit(any('FAILED' in r for r in results))
