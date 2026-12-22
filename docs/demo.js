// The playable demo at the top. The ship flies itself until the visitor takes over with the arrow keys, the on-screen
// arrows or a tap, and goes back to flying itself after a while without input.
import { BLUE, RED, rnd, clamp, stage, dot, orb, tail, plume, flicker, bloom, Embers, Bolts, Shield } from './fx.js?v=3';

const IDLE = 9;         // seconds without input before the ship flies itself again

export function demo(art) {
  const hero = document.querySelector('.hero'), cv = hero.querySelector('canvas'), lane = hero.querySelector('.lane');
  const flipBtn = hero.querySelector('.flip'), arrows = [...hero.querySelectorAll('.steer')];
  const embers = new Embers(), bolts = new Bolts(), shield = new Shield(art), glow = bloom(cv);
  let L = { x: 0, y: 0, w: 1, h: 1 }, R = 50, top = -60, shipY = 0, W = 0, H = 0;
  let x = 0, vx = 0, orbs = [], far = [], count = [0, 0], bump = [0, 0], wait = 0, hurt = 0, surge = 0, t = 0;
  let steered = -99, flipped = -99, slow = 0, useBloom = true, laid = false;
  let ship = 0, same = 0;           // ship number; how many more orbs match a freshly picked ship's shield
  const keys = [false, false];      // left, right
  const manual = () => t - steered < IDLE, handFlip = () => t - Math.max(steered, flipped) < IDLE;

  function layout(w, h) {
    const a = hero.getBoundingClientRect(), b = lane.getBoundingClientRect(), old = L;
    W = w; H = h;
    L = { x: b.left - a.left, y: b.top - a.top, w: b.width, h: b.height };
    R = Math.min(56, L.w * .14);
    shipY = L.y + L.h - R - 118;
    top = L.y > 100 ? L.y - 30 : -40;     // on phones the orbs start below the text
    x = laid ? L.x + (x - old.x) / old.w * L.w : L.x + L.w / 2;
    orbs = []; far = Array.from({ length: 6 }, () => stray(rnd(h)));
    if (!laid) { laid = true; for (let i = 0; i < 70; i++) step(.04); }
  }
  const stray = y => ({ x: rnd(W), y, vx: rnd(-30, 30), v: rnd(90, 180), k: rnd() < .5 ? BLUE : RED, s: rnd(.16, .34) });

  // Side to side between the walls: where an orb will be after `s` more seconds.
  function ahead(o, s) {
    const m = 14, a = L.x + m, span = L.w - 2 * m, p = ((o.x - a + o.vx * s) % (2 * span) + 2 * span) % (2 * span);
    return a + (p > span ? 2 * span - p : p);
  }
  function spawn() {
    const v = (shipY - top) / (top < 0 ? 2.6 : 2) * (1 + Math.min(.6, (count[0] + count[1]) / 110));
    orbs.push({ x: L.x + rnd(20, L.w - 20), y: top, vx: rnd(-.45, .45) * v, v, k: same-- > 0 ? shield.kind : rnd() < .5 ? BLUE : RED, ph: rnd(), path: [], a: 0 });
  }
  function flip(k) {
    shield.flip(k);
    flipBtn.classList.toggle('red', k === RED);
  }
  function land(o) {
    const a = Math.atan2(o.y - shipY, o.x - x);
    if (o.k === shield.kind) {
      count[o.k]++; bump[o.k] = 1; surge = 1;
      shield.hit(a, o.k);
      embers.burst(o.k, o.x, o.y, 14, 170, 8);
    } else {
      hurt = 1;
      for (let i = 0; i < 7; i++) bolts.add(a + rnd(-1, 1));
      embers.burst(o.k, o.x, o.y, 34, 380, 9);
    }
  }

  function step(dt) {
    t += dt;
    if ((wait -= dt) <= 0) { spawn(); wait = (manual() ? .62 : .95) / (1 + Math.min(.5, (count[0] + count[1]) / 110)); }
    let next = null;
    for (const o of orbs) {
      o.x += o.vx * dt; o.y += o.v * dt; o.a = Math.min(1, o.a + dt * 3);
      const lo = L.x + 14, hi = L.x + L.w - 14;
      if (o.x < lo) { o.x = lo; o.vx = Math.abs(o.vx); } else if (o.x > hi) { o.x = hi; o.vx = -Math.abs(o.vx); }
      const p = o.path[0], gap = R * .155;
      if (!p || Math.hypot(p[0] - o.x, p[1] - o.y) >= gap) { o.path.unshift([o.x, o.y]); if (o.path.length > 26) o.path.pop(); }
      if (o.y < shipY - R * .3 && (!next || o.y > next.y)) next = o;
      if (rnd() < dt * 7 && o.path.length > 3) {
        const q = o.path[Math.floor(rnd(o.path.length))];
        embers.add(rnd() < .3 ? 4 : o.k, q[0] + rnd(-4, 4), q[1], rnd(-22, 22), rnd(-26, 10), rnd(.3, .7), rnd(3, 6));
      }
    }
    const lim = R + 4;
    let want = 0;
    if (manual()) {
      want = ((keys[1] ? 1 : 0) - (keys[0] ? 1 : 0)) * L.w * 1.05;
      if (keys[0] || keys[1]) steered = t;
    } else if (next) {
      const goal = clamp(ahead(next, (shipY - R * .6 - next.y) / next.v), L.x + lim, L.x + L.w - lim);
      want = clamp((goal - x) * 6, -L.w * .9, L.w * .9);
    }
    vx += (want - vx) * Math.min(1, dt * 13);
    x += vx * dt;
    if (x < L.x + lim) { x = L.x + lim; vx = 0; } else if (x > L.x + L.w - lim) { x = L.x + L.w - lim; vx = 0; }
    if (next && !handFlip() && next.y > shipY - R * 4.6 && next.k !== shield.kind) flip(next.k);
    orbs = orbs.filter(o => {
      if (Math.hypot(o.x - x, o.y - shipY) < R * 1.02) { land(o); return false; }
      return o.y < H + R * 5;
    });
    for (const o of far) { o.x += o.vx * dt; o.y += o.v * dt; if (o.y > H + 160) Object.assign(o, stray(-20)); }
    if (rnd() < dt * .5) bolts.add();
    hurt = Math.max(0, hurt - dt * 2);
    surge = Math.max(0, surge - dt * 3);
    for (const k of [0, 1]) bump[k] = Math.max(0, bump[k] - dt * 4);
  }

  function number(g, k) {
    const s = String(count[k]), h = Math.min(120, L.w * .25), w = h * 130 / 180, u = h / 180;
    const wide = [...s].reduce((n, d) => n + art.meta.digits[d] * u, 0), cy = L.y + L.h * .36, z = 1 + .35 * bump[k];
    let px = k === BLUE ? L.x : L.x + L.w - wide;
    const mid = px + wide / 2;
    dot(g, k, mid, cy, h * 2, .16 + .5 * bump[k]);
    g.save(); g.translate(mid, cy); g.scale(z, z); g.translate(-mid, -cy);
    g.globalAlpha = .95;
    for (const d of s) {
      const a = art.meta.digits[d] * u;
      g.drawImage(art.digits, d * 130, k * 180, 130, 180, px + a / 2 - w / 2, cy - h / 2, w, h);
      px += a;
    }
    g.restore();
  }

  let s;
  s = stage(cv, (g, _, dt) => {
    // Without bloom if the machine can't keep up, as in the game.
    if (useBloom && s && s.seen) { slow = dt > .03 ? slow + 1 : Math.max(0, slow - .5); if (slow > 45) useBloom = false; }
    step(dt);
    for (const o of far) {
      g.save(); g.globalAlpha = .5; g.translate(o.x, o.y); g.rotate(-Math.atan2(o.vx, o.v)); g.scale(o.s, o.s);
      g.drawImage(art.comets[o.k], -48, -372); g.restore();
    }
    number(g, BLUE); number(g, RED);
    const r = R * .2;
    for (const o of orbs) if (o.path.length) tail(g, o.k, [[o.x, o.y], ...o.path], r, t, o.a);
    for (const o of orbs) orb(g, art.orbs, o.k, o.x, o.y, r * 1.15, t + o.ph, o.a);
    const sx = x + Math.sin(t * 75) * hurt * 7, k = shield.kind, lat = clamp(vx / (L.w || 1), -1, 1), u = R * 1.3 / 128, n = art.meta.nozzles[ship];
    shield.aura(g, sx, shipY, R, t);
    for (let i = 0; i < n.length; i += 3)
      plume(g, k, sx + (n[i] - 64) * u, shipY + (n[i + 1] - 64) * u, R * 1.75 * flicker(t, i) * (1 + .35 * Math.abs(lat) + .3 * surge), (9 + n[i + 2] * 1.4) * u * 1.5, lat * .3);
    g.globalCompositeOperation = 'source-over'; g.globalAlpha = 1;
    g.save(); g.translate(sx, shipY); g.rotate(lat * .12);
    g.drawImage(art.ships, ship % 15 * 128, Math.floor(ship / 15) * 128, 128, 128, -64 * u, -64 * u, 128 * u, 128 * u); g.restore();
    g.globalCompositeOperation = 'lighter';
    shield.draw(g, sx, shipY, R, t, dt);
    bolts.draw(g, k, sx, shipY, R, dt);
    embers.draw(g, dt);
    if (hurt > 0) dot(g, RED, sx, shipY, R * 9, hurt * .4);
    if (useBloom) glow(g, W, H);
  }, { resize: layout });

  // Input
  const take = () => { if (!handFlip()) count = [0, 0]; s.wake(); };
  function steer(i, on) {
    if (on) { take(); steered = t; }
    keys[i] = on;
    arrows[i].classList.toggle('on', on);
  }
  function press() { take(); flipped = t; flip(1 - shield.kind); }
  lane.addEventListener('click', e => { if (!e.target.closest('.steer')) press(); });
  arrows.forEach((b, i) => {
    b.addEventListener('pointerdown', e => { if (e.button === 0) { b.setPointerCapture(e.pointerId); steer(i, true); } });
    for (const n of ['pointerup', 'pointercancel', 'lostpointercapture']) b.addEventListener(n, () => steer(i, false));
    b.addEventListener('contextmenu', e => e.preventDefault());
  });
  addEventListener('keydown', e => {
    if (!s.seen || e.altKey || e.ctrlKey || e.metaKey || e.shiftKey) return;
    const i = ['ArrowLeft', 'ArrowRight'].indexOf(e.key);
    if (i >= 0) { e.preventDefault(); if (!e.repeat) steer(i, true); }
    // Space flips while someone is flying; otherwise it scrolls the page as usual. A focused button or link handles its own Space.
    else if (e.key === ' ' && manual() && !(document.activeElement && document.activeElement.closest('a, button:not(.steer)'))) { e.preventDefault(); if (!e.repeat) press(); }
  });
  addEventListener('keyup', e => { const i = ['ArrowLeft', 'ArrowRight'].indexOf(e.key); if (i >= 0 && keys[i]) steer(i, false); });
  addEventListener('blur', () => { for (const i of [0, 1]) if (keys[i]) steer(i, false); });

  // The hangar further down the page picks the ship, and shows the same shield on it.
  return {
    get ship() { return ship; },
    get color() { return shield.kind; },
    pick(i, k) { ship = i; orbs = []; wait = 0; same = 3; flip(k); s.repaint(); },
  };
}
