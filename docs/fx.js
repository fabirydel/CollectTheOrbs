// Neon drawing kit for the page: the game's own effects (Fx.java, Ball.renderTail, ShipPlume, Lightning, Bloom), redone for canvas.
export const BLUE = 0, RED = 1, GOLD = 2, PURPLE = 3;
export const RGB = ['33,212,237', '255,59,92', '255,191,46', '168,84,247'];
export const TAU = Math.PI * 2;
export const still = matchMedia('(prefers-reduced-motion: reduce)');
export const rnd = (a = 1, b) => b === undefined ? Math.random() * a : a + Math.random() * (b - a);
export const clamp = (v, a = 0, b = 1) => Math.max(a, Math.min(b, v));
export const load = src => new Promise((ok, no) => { const i = new Image(); i.onload = () => ok(i); i.onerror = no; i.src = src; });

function canvas(w, h, paint) {
  const c = document.createElement('canvas');
  c.width = w; c.height = h;
  paint(c.getContext('2d'));
  return c;
}

// Soft round glow, one per color plus white (index 4). Everything that shines is built from these.
export const glows = [...RGB, '255,255,255'].map(c => canvas(64, 64, g => {
  const r = g.createRadialGradient(32, 32, 0, 32, 32, 32);
  for (let i = 0; i <= 8; i++) r.addColorStop(i / 8, `rgba(${c},${(1 - i / 8) ** 2.2})`);
  g.fillStyle = r; g.fillRect(0, 0, 64, 64);
}));

// Engine flame hanging down from the top edge.
const plumes = [...RGB, '255,255,255'].map(c => canvas(32, 128, g => {
  for (let y = 0; y < 128; y++) {
    const f = y / 128, w = 15 * (1 - f * .8), l = g.createLinearGradient(16 - w, 0, 16 + w, 0), a = (1 - f) ** 1.5 * Math.min(1, y / 5);
    l.addColorStop(0, `rgba(${c},0)`); l.addColorStop(.5, `rgba(${c},${a})`); l.addColorStop(1, `rgba(${c},0)`);
    g.fillStyle = l; g.fillRect(0, y, 32, 1);
  }
}));

export function dot(g, kind, x, y, size, a) {
  if (a <= 0 || size <= 0) return;
  g.globalAlpha = Math.min(1, a);
  g.drawImage(glows[kind], x - size / 2, y - size / 2, size, size);
}

// The orb's 16-frame energy loop, blended between frames so it flows. `r` is the radius of its body.
export function orb(g, sheet, kind, x, y, r, t, a = 1) {
  const s = r / .5625, f = ((t * 1.05) % 1 + 1) % 1 * 16, i = Math.floor(f), k = f - i;
  g.globalAlpha = a * (1 - k);
  g.drawImage(sheet, i % 16 * 160, kind * 160, 160, 160, x - s, y - s, s * 2, s * 2);
  g.globalAlpha = a * k;
  g.drawImage(sheet, (i + 1) % 16 * 160, kind * 160, 160, 160, x - s, y - s, s * 2, s * 2);
}

// Comet tail along the path the orb has flown (newest point first), so it bends after a bounce.
export function tail(g, kind, pts, r, t, a = 1, max = 26) {
  const flick = .94 + .05 * Math.sin(t * 19 + pts[0][0]), head = r * 6 * flick, n = pts.length;
  dot(g, kind, pts[0][0], pts[0][1], r * 5.4 * flick, .4 * a);
  for (let k = 0; k < n - 1; k++) for (let m = 0; m < 2; m++) {
    const f = m / 2, u = (k + f) / max, left = Math.max(0, 1 - u);
    const x = pts[k][0] + (pts[k + 1][0] - pts[k][0]) * f, y = pts[k][1] + (pts[k + 1][1] - pts[k][1]) * f;
    const w = head * left ** .75, fade = left ** 1.3 * (.35 + .65 * Math.min(1, u / .16)) * a;
    dot(g, kind, x, y, w, .3 * fade);
    dot(g, kind, x, y, w * .5, .55 * fade);
    if (u < .5) dot(g, 4, x, y, w * .22, .35 * fade);
  }
}

// A finished comet as one picture, for the many small ones in the background. Head at (48, 372), flying down.
export const comets = sheet => [0, 1, 2, 3].map(k => canvas(96, 420, g => {
  g.globalCompositeOperation = 'lighter';
  tail(g, k, Array.from({ length: 26 }, (_, i) => [48, 372 - i * 14]), 15, 0);
  orb(g, sheet, k, 48, 372, 15, .3);
}));

export function plume(g, kind, x, y, len, w, sway = 0, a = 1) {
  g.save();
  g.translate(x, y); g.rotate(sway);
  g.globalAlpha = .4 * a; g.drawImage(plumes[kind], -w * .8, 0, w * 1.6, len * 1.5);
  g.globalAlpha = .95 * a; g.drawImage(plumes[kind], -w / 2, 0, w, len);
  g.globalAlpha = .8 * a; g.drawImage(plumes[4], -w * .22, 0, w * .44, len * .6);
  g.restore();
}
export const flicker = (t, ph) => .92 + .05 * Math.sin(t * 16 + ph) + .04 * Math.sin(t * 34 + 2 * ph) + rnd(-.02, .02);

// Embers: small glowing specks with drag.
export class Embers {
  list = [];
  add(kind, x, y, vx, vy, life, size) { if (this.list.length < 260) this.list.push({ kind, x, y, vx, vy, life, size, age: 0 }); }
  burst(kind, x, y, n, speed, size = 7) {
    for (let i = 0; i < n; i++) { const a = rnd(TAU), v = rnd(.25, 1) * speed; this.add(rnd() < .25 ? 4 : kind, x, y, Math.cos(a) * v, Math.sin(a) * v, rnd(.35, .9), rnd(.5, 1.2) * size); }
  }
  draw(g, dt) {
    const drag = 1 - Math.min(1, dt * 1.8);
    this.list = this.list.filter(p => (p.age += dt) < p.life);
    for (const p of this.list) {
      p.x += p.vx * dt; p.y += p.vy * dt; p.vx *= drag; p.vy *= drag;
      const u = p.age / p.life;
      dot(g, p.kind, p.x, p.y, p.size * (1 - .55 * u) * 1.6, (1 - u) ** 2);
    }
  }
}

// Electricity that crawls along the shield or jumps across it.
export class Bolts {
  list = [];
  add(a = rnd(TAU)) { this.list.push({ a, span: rnd() < .6 ? rnd(.5, 1.5) : rnd(1.6, 3), age: 0, life: rnd(.16, .34) }); }
  draw(g, kind, cx, cy, r, dt) {
    this.list = this.list.filter(b => (b.age += dt) < b.life);
    g.lineJoin = g.lineCap = 'round';
    for (const b of this.list) {
      const on = Math.min(1, b.age / b.life * 9) * (1 - (b.age / b.life) ** 2), n = 11;
      g.beginPath();
      for (let k = 0; k <= n; k++) {
        const f = k / n, j = k && k < n ? rnd(-.5, .5) : 0;
        let x, y;
        if (b.span < 1.6) { const q = r * (.9 + j * .16); x = cx + Math.cos(b.a + b.span * f) * q; y = cy + Math.sin(b.a + b.span * f) * q; }
        else {
          const x0 = Math.cos(b.a), y0 = Math.sin(b.a), x1 = Math.cos(b.a + b.span), y1 = Math.sin(b.a + b.span), o = j * .4 * Math.sin(Math.PI * f);
          x = cx + r * .94 * (x0 + (x1 - x0) * f - (y1 - y0) * o); y = cy + r * .94 * (y0 + (y1 - y0) * f + (x1 - x0) * o);
        }
        k ? g.lineTo(x, y) : g.moveTo(x, y);
      }
      g.globalAlpha = 1;
      for (const [w, c, a] of [[.17, RGB[kind], .22], [.07, RGB[kind], .7], [.026, '255,255,255', 1]]) { g.lineWidth = r * w; g.strokeStyle = `rgba(${c},${a * on})`; g.stroke(); }
    }
  }
}

// Force field with everything the game does to it: breathing, the sweep of light on a switch, rings and ripples on a catch.
export class Shield {
  constructor(art, kind = BLUE) { this.art = art; this.kind = kind; this.sweep = 1; this.rings = []; this.hits = []; }
  flip(kind) { this.kind = kind; this.sweep = 0; }
  hit(angle, kind) { this.hits.push({ angle, u: 0 }); this.rings.push({ kind, u: 0 }); }
  glint(g, x, y, r, angle, a) {
    g.save(); g.translate(x, y); g.rotate(angle); g.globalAlpha = clamp(a);
    g.drawImage(this.art.fx, 0, 0, 256, 256, -r, -r, r * 2, r * 2); g.restore();
  }
  // The light around the shield. Drawn before the ship, so the ship keeps its own colors.
  aura(g, x, y, r, t, a = 1) { dot(g, this.kind, x, y, r * 4.6, (.3 + .05 * Math.sin(t * 3)) * a); }
  draw(g, x, y, r, t, dt, a = 1) {
    const k = this.kind, pop = Math.max(0, 1 - this.sweep * 1.6), b = 1 + .015 * Math.sin(t * 3) + .1 * pop, q = r * b;
    if (k < 2) {
      g.globalAlpha = a * .6;
      g.drawImage(this.art.field, k * 320, 0, 320, 320, x - q, y - q, q * 2, q * 2);
      g.globalAlpha = a * (.88 + .12 * Math.sin(t * 3));
      g.drawImage(this.art.rim, k * 320, 0, 320, 320, x - q * 1.2, y - q * 1.2, q * 2.4, q * 2.4);
    }
    this.glint(g, x, y, q * 1.03, t * 1.1, .4 * a);
    if (this.sweep < 1) {
      const u = this.sweep;
      for (let i = 0; i < 5; i++) this.glint(g, x, y, q * 1.04, -TAU * u + i * .35 * (1 - .5 * u), (1 - u) * (1 - i * .17));
      this.ring(g, k, x, y, r * (1 + .7 * u), (1 - u) * .9);
      this.sweep += dt / .36;
    }
    this.hits = this.hits.filter(h => (h.u += dt / .55) < 1);
    for (const h of this.hits) for (const s of [-1, 1]) this.glint(g, x, y, q * 1.03, h.angle + Math.PI / 2 + s * h.u * Math.PI, 1 - h.u);
    this.rings = this.rings.filter(h => (h.u += dt / .5) < 1);
    for (const h of this.rings) this.ring(g, h.kind, x, y, r * (1 + 1.1 * (1 - (1 - h.u) ** 2)), (1 - h.u) * .9);
  }
  ring(g, k, x, y, r, a) {
    g.globalAlpha = 1;
    for (const [w, o, c] of [[.16, .2, RGB[k]], [.07, .5, RGB[k]], [.02, .9, '255,255,255']]) {
      g.lineWidth = r * w; g.strokeStyle = `rgba(${c},${o * a})`; g.beginPath(); g.arc(x, y, r, 0, TAU); g.stroke();
    }
  }
}

// Bloom: the finished picture is shrunk twice and added back over itself, so bright parts bleed light.
export function bloom(cv) {
  const a = document.createElement('canvas'), b = document.createElement('canvas'), ga = a.getContext('2d'), gb = b.getContext('2d');
  return (g, w, h) => {
    const aw = Math.ceil(w / 5), ah = Math.ceil(h / 5), bw = Math.ceil(w / 14), bh = Math.ceil(h / 14);
    if (a.width !== aw || a.height !== ah) { a.width = aw; a.height = ah; b.width = bw; b.height = bh; }
    ga.clearRect(0, 0, aw, ah); ga.drawImage(cv, 0, 0, aw, ah);
    gb.clearRect(0, 0, bw, bh); gb.drawImage(a, 0, 0, bw, bh);
    g.globalAlpha = .4; g.drawImage(a, 0, 0, w, h);
    g.globalAlpha = .45; g.drawImage(b, 0, 0, w, h);
  };
}

// One animation loop for the whole page. A canvas is drawn only while it is on screen; with reduced motion it shows a still picture.
const stages = new Set();
let id = 0, last = 0;
const live = s => s.seen && (!still.matches || s.awake);
export function stage(cv, draw, { fps = 60, dpr = 2, resize } = {}) {
  const s = { cv, g: cv.getContext('2d'), draw, t: rnd(20), due: 0, gap: fps < 60 ? 1000 / fps - 4 : 0, seen: false, awake: false, w: 0, h: 0 };
  const fit = () => {
    const w = cv.clientWidth, h = cv.clientHeight, d = Math.min(devicePixelRatio || 1, dpr);
    if (!w || !h || (w === s.w && h === s.h)) return;
    s.w = w; s.h = h; cv.width = w * d; cv.height = h * d;
    s.g.setTransform(d, 0, 0, d, 0, 0);
    if (resize) resize(w, h);
    paint(s, 1 / 60);
  };
  s.wake = () => { s.awake = true; run(); };
  s.repaint = () => paint(s, 1 / 60);
  fit();
  new ResizeObserver(fit).observe(cv);
  new IntersectionObserver(e => { s.seen = e[e.length - 1].isIntersecting; run(); }, { rootMargin: '60px' }).observe(cv);
  stages.add(s);
  return s;
}
function paint(s, dt) {
  const g = s.g;
  s.t += dt;
  g.globalCompositeOperation = 'source-over'; g.globalAlpha = 1;
  g.clearRect(0, 0, s.w, s.h);
  g.globalCompositeOperation = 'lighter';
  s.draw(g, s.t, dt, s.w, s.h);
}
function tick(now) {
  id = 0;
  if (document.hidden) return;
  let any = false;
  for (const s of stages) if (live(s)) {
    any = true;
    if (now - s.due < s.gap) continue;
    const dt = Math.min(.05, (now - s.due) / 1000);
    s.due = now;
    if (s.w) paint(s, dt);
  }
  if (any) id = requestAnimationFrame(tick);
}
function run() { if (!id) id = requestAnimationFrame(tick); }
document.addEventListener('visibilitychange', run);
still.addEventListener('change', run);
