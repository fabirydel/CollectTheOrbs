// Everything that moves below the demo: sky, orbs, score, power-ups, ships, galaxies and the closing banner.
import { BLUE, RED, GOLD, PURPLE, TAU, rnd, clamp, stage, dot, orb, tail, plume, flicker, Embers, Bolts, Shield } from './fx.js?v=3';

const $ = (q, el = document) => el.querySelector(q), $$ = (q, el = document) => [...el.querySelectorAll(q)];
// Puts a canvas in an element in place of its still picture.
function canvasIn(el) {
  const c = document.createElement('canvas');
  c.setAttribute('aria-hidden', 'true');
  el.classList.add('live'); el.append(c);
  return c;
}
const ease = u => u * u * (3 - 2 * u);

// Behind the whole page: dust clouds, three depths of twinkling stars that slide past as you scroll, shooting stars.
export function sky() {
  const cv = document.createElement('canvas');
  cv.className = 'sky'; cv.setAttribute('aria-hidden', 'true');
  document.body.prepend(cv);
  let stars = [], shot = null, next = 3;
  const clouds = [[BLUE, .15, .3, .10], [RED, .9, .65, .085], [PURPLE, .5, .95, .10]];
  stage(cv, (g, t, dt, w, h) => {
    const sc = scrollY;
    clouds.forEach(([k, x, y, a], i) => dot(g, k, w * (x + .08 * Math.sin(t * .07 + i * 2)), h * (y + .1 * Math.cos(t * .05 + i)), Math.max(w, h) * 1.1, a * (.85 + .15 * Math.sin(t * .4 + i))));
    for (const s of stars) {
      const y = (((s.y * h + t * s.d * 5 - sc * s.d * .12) % h) + h) % h;
      dot(g, s.k, s.x * w, y, s.s, s.a * (.6 + .4 * Math.sin(t * s.r + s.p)));
    }
    if ((next -= dt) < 0) { next = rnd(3, 8); const d = rnd() < .5 ? -1 : 1; shot = { x: rnd(.2, .8) * w, y: rnd(.5) * h, vx: d * rnd(500, 800), vy: rnd(180, 320), u: 0 }; }
    if (shot && (shot.u += dt / .8) < 1) {
      const a = Math.sin(shot.u * Math.PI);
      shot.x += shot.vx * dt; shot.y += shot.vy * dt;
      for (let i = 0; i < 22; i++) dot(g, i ? BLUE : 4, shot.x - shot.vx * i * .006, shot.y - shot.vy * i * .006, 9 * (1 - i / 24), a * (1 - i / 22) * .8);
    }
  }, { fps: 30, dpr: 1.5, resize: (w, h) => {
    if (!stars.length) stars = Array.from({ length: Math.min(230, Math.round(w * h / 5200)) }, () => { const d = rnd() ** 2 * 2.6 + .4; return { x: rnd(), y: rnd(), d, s: 2.2 + d * 1.9, a: rnd(.35, .95), r: rnd(.6, 2.6), p: rnd(TAU), k: rnd() < .12 ? PURPLE : rnd() < .2 ? BLUE : 4 }; });
  } });
}

// The four orbs: breathing light, embers in orbit, and a surge when touched.
export function orbs(art) {
  $$('.orbs i').forEach((el, k) => {
    const em = new Embers(), bits = Array.from({ length: 9 }, () => ({ a: rnd(TAU), r: rnd(1.15, 1.9), v: rnd(.5, 1.5) * (rnd() < .3 ? -1 : 1), tilt: rnd(.25, 1), s: rnd(3, 7) }));
    let surge = 0, spin = 0;
    const s = stage(canvasIn(el), (g, t, dt, w) => {
      const c = w / 2, r = w * .2 * (1 + .03 * Math.sin(t * 2.2 + k) + .16 * surge);
      surge = Math.max(0, surge - dt * 1.4);
      spin += dt * (1 + surge * 3);
      dot(g, k, c, c, w * (.98 + .02 * Math.sin(t * 2.2 + k)), .5 + .1 * Math.sin(t * 2.2 + k) + .3 * surge);
      dot(g, k, c, c, r * 3.4, .35);
      const at = b => { const a = b.a + spin * b.v; return [c + Math.cos(a) * r * b.r, c + Math.sin(a) * r * b.r * b.tilt, Math.sin(a)]; };
      const ring = front => bits.forEach(b => { const [x, y, z] = at(b); if ((z > 0) === front) { dot(g, k, x, y, b.s * 2, .8); dot(g, 4, x, y, b.s * .8, .9); } });
      ring(false);
      orb(g, art.orbs, k, c, c, r, spin * .8 + k * .2);
      dot(g, 4, c, c, r * 1.1, .3 + .15 * Math.sin(t * 5) + surge * .5);
      ring(true);
      if (rnd() < dt * 9) { const a = rnd(TAU); em.add(k, c + Math.cos(a) * r, c + Math.sin(a) * r, Math.cos(a) * rnd(12, 40), Math.sin(a) * rnd(12, 40) - 12, rnd(.5, 1.1), rnd(3, 7)); }
      em.draw(g, dt);
    });
    el.parentElement.addEventListener('pointerenter', () => { surge = 1; em.burst(k, s.w / 2, s.h / 2, 26, s.w * .8, 8); });
  });
}

// 41 and 56 in the game's neon digits. The lower one, the score, burns bright; the other glows low and flickers.
export function score(art) {
  const el = $('.score [role=img]');
  let dim = .4, target = .4, wait = 0;
  stage(canvasIn(el), (g, t, dt, w, h) => {
    if ((wait -= dt) < 0) { target = rnd() < .3 ? .15 : rnd(.36, .46); wait = target < .2 ? rnd(.04, .1) : rnd(.1, 1.6); }
    dim += (target - dim) * Math.min(1, dt * 30);
    [['41', BLUE, .25, .92 + .08 * Math.sin(t * 2.4)], ['56', RED, .75, dim]].forEach(([s, k, at, a]) => {
      const u = h / 180, cx = w * at;
      const wide = [...s].reduce((n, d) => n + art.meta.digits[d] * u, 0);
      dot(g, k, cx, h / 2, h, .5 * a);
      let x = cx - wide / 2;
      for (const d of s) {
        const adv = art.meta.digits[d] * u;
        g.globalAlpha = a; g.drawImage(art.digits, d * 130, k * 180, 130, 180, x + adv / 2 - 65 * u, 0, 130 * u, h);
        x += adv;
      }
    });
  });
}

// Each power-up acts out what it does.
export function powers(art) {
  const twins = (kind, n) => (g, t, dt, w) => {
    const c = w / 2, beat = Math.max(0, Math.sin(t * 2.6)) ** 6;
    dot(g, kind, c, c, w * .95, .3 + .3 * beat);
    for (let i = 0; i < n; i++) {
      const a = t * 1.1 + i / n * TAU, d = w * (n === 2 ? .13 : .16) * (1 + .25 * beat);
      orb(g, art.orbs, kind, c + Math.cos(a) * d, c + Math.sin(a) * d, w * .115 * (1 + .12 * beat), t + i * .3);
    }
  };
  const morph = (from, to) => {
    const em = new Embers(); let was = 0;
    return (g, t, dt, w) => {
      const c = w / 2, u = t * .45 % 1, m = ease(clamp((u - .12) / .66)), x = w * (.2 + .6 * m), y = c - Math.sin(m * Math.PI) * w * .09, a = clamp(u * 9) * clamp((1 - u) * 9), mix = ease(clamp((m - .4) / .2));
      if (was < .5 && m >= .5) em.burst(to, x, y, 18, w * .8, 6);
      was = m;
      dot(g, from, w * .22, c, w * .55, .3); dot(g, to, w * .78, c, w * .55, .3);
      orb(g, art.orbs, from, x, y, w * .13, t, a * (1 - mix)); orb(g, art.orbs, to, x, y, w * .13, t, a * mix);
      dot(g, 4, x, y, w * .5, Math.max(0, 1 - Math.abs(m - .5) * 9) * a);
      em.draw(g, dt);
    };
  };
  const guard = (kind, cell) => {
    const em = new Embers(); let was = 0, flash = 0;
    return (g, t, dt, w) => {
      const c = w / 2, u = t * .55 % 1, y = w * (-.1 + u * 1.1), hit = w * .3, k = kind === GOLD ? (Math.floor(t * .55) % 2 ? RED : BLUE) : kind;
      if (was < hit && y >= hit) { flash = 1; em.burst(k, c, hit, 16, w * .7, 6); }
      was = y; flash = Math.max(0, flash - dt * 1.8);
      dot(g, kind, c, c, w, .32 + .5 * flash);
      if (y < hit) { tail(g, k, Array.from({ length: 12 }, (_, i) => [c, y - i * w * .03]), w * .04, t, clamp(y / (w * .14)), 12); orb(g, art.orbs, k, c, y, w * .05, t, clamp(y / (w * .14))); }
      const s = w * (1 + .1 * flash);
      g.globalAlpha = 1; g.drawImage(art.powers, cell % 5 * 200, Math.floor(cell / 5) * 200, 200, 200, c - s / 2, c - s / 2, s, s);
      g.globalAlpha = .35 + .65 * flash; g.drawImage(art.powers, cell % 5 * 200, Math.floor(cell / 5) * 200, 200, 200, c - s / 2, c - s / 2, s, s);
      em.draw(g, dt);
    };
  };
  const hourglass = (g, t, dt, w) => {
    const c = w / 2, u = t * .22 % 1, turn = ease(clamp((u - .8) / .2)) * Math.PI;
    dot(g, 4, c, c, w * .9, .16 + .05 * Math.sin(t * 2));
    for (let i = 0; i < 3; i++) {   // time rings that spread slowly
      const q = (t * .25 + i / 3) % 1;
      g.globalAlpha = 1; g.lineWidth = 2; g.strokeStyle = `rgba(200,225,255,${.4 * (1 - q)})`; g.beginPath(); g.arc(c, c, w * (.2 + .28 * q), 0, TAU); g.stroke();
    }
    g.save(); g.translate(c, c); g.rotate(turn); g.globalAlpha = 1; g.drawImage(art.powers, 800, 0, 200, 200, -c, -c, w, w); g.restore();
    if (!turn) for (let i = 0; i < 4; i++) dot(g, GOLD, c + Math.sin(i * 9) * w * .01, c - w * .06 + (t * .5 + i / 4) % 1 * w * .15, 5, .9);
  };
  const list = [morph(BLUE, RED), morph(RED, BLUE), twins(BLUE, 2), twins(RED, 2), hourglass, guard(BLUE, 5), guard(RED, 6), twins(BLUE, 3), twins(RED, 3), guard(GOLD, 9)];
  $$('.powers i').forEach((el, i) => stage(canvasIn(el), list[i]));
}

// The hangar: every ship idles on its engines and changes color in its own time. The ship flying in the demo wears its shield here
// too; clicking another one sends that ship, with the shield it has, up to the demo.
export function ships(art, game) {
  const el = $('.ships'), cv = canvasIn(el), note = $('.picked');
  const mine = new Shield(art, game.color), peek = new Shield(art), bolts = new Bolts();
  const fleet = Array.from({ length: 75 }, () => ({ k: rnd() < .5 ? BLUE : RED, wait: rnd(6), glow: 0 }));
  let cols = 15, cell = 70, pad = 60, over = -1, up = 0;
  // The canvas reaches past the grid on every side, so shields on the outer ships are drawn whole.
  const lay = () => {
    const w = el.clientWidth;
    cols = w > 700 ? 15 : w > 480 ? 10 : 6; cell = w / cols; pad = Math.ceil(cell * .9);
    el.style.height = Math.ceil(75 / cols) * cell * 1.14 + 'px';
    cv.style.cssText = `left:${-pad}px;top:${-pad}px;width:calc(100% + ${2 * pad}px);height:calc(100% + ${2 * pad}px)`;
  };
  lay();
  addEventListener('resize', lay);
  const place = i => {
    const row = Math.floor(i / cols), rows = Math.ceil(75 / cols), n = row === rows - 1 ? 75 - row * cols : cols;
    return [((i % cols) + .5 + (cols - n) / 2) * cell, (row + .5) * cell * 1.14];
  };
  const s = stage(cv, (g, t, dt) => {
    const z = cell * .84, u = z / 128, at = i => { const [x, y] = place(i); return [x, y + Math.sin(t * 1.6 + i * 1.7) * cell * .025]; };
    g.save(); g.translate(pad, pad);
    up = clamp(up + (over >= 0 ? dt * 7 : -dt * 7));
    fleet.forEach((f, i) => {
      if (i === game.ship) f.k = game.color;
      else if ((f.wait -= dt) < 0) { f.wait = rnd(1.5, 8); f.k = 1 - f.k; f.glow = 1; }
      f.glow = Math.max(0, f.glow - dt * 1.6);
      const [x, y] = at(i), n = art.meta.nozzles[i], big = i === over || i === game.ship ? 1.4 : 1;
      dot(g, f.k, x, y, cell * 1.35, .12 + .45 * f.glow);
      for (let j = 0; j + 2 < n.length; j += 3) plume(g, f.k, x + (n[j] - 64) * u, y + (n[j + 1] - 64) * u, z * .42 * flicker(t, i + j) * (1 + f.glow * .8) * big, (8 + n[j + 2] * 1.3) * u * 1.5, 0, .8);
    });
    mine.aura(g, ...at(game.ship), cell * .56, t);
    if (over >= 0 && over !== game.ship) peek.aura(g, ...at(over), cell * .56, t, up * .75);
    g.globalCompositeOperation = 'source-over'; g.globalAlpha = 1;
    for (let i = 0; i < 75; i++) { const [x, y] = at(i); g.drawImage(art.ships, i % 15 * 128, Math.floor(i / 15) * 128, 128, 128, x - z / 2, y - z / 2, z, z); }
    g.globalCompositeOperation = 'lighter';
    const wear = (sh, i, a) => { const [x, y] = at(i); if (sh.kind !== fleet[i].k) sh.flip(fleet[i].k); sh.draw(g, x, y, cell * .56 * (.7 + .3 * a), t, dt, a); return [x, y]; };
    const [x, y] = wear(mine, game.ship, 1);
    if (rnd() < dt * 3) bolts.add();
    bolts.draw(g, mine.kind, x, y, cell * .56, dt);
    if (over >= 0 && over !== game.ship) wear(peek, over, up * .75);
    g.restore();
  }, { fps: 40 });
  function find(e) {
    const b = el.getBoundingClientRect(), px = e.clientX - b.left, py = e.clientY - b.top;
    let best = -1, dist = cell * .7;
    for (let i = 0; i < 75; i++) { const [x, y] = place(i), d = Math.hypot(px - x, py - y); if (d < dist) { dist = d; best = i; } }
    return best;
  }
  function look(i) { if (i !== over) { over = i; up = 0; peek.sweep = 1; } }
  function pick(i) {
    if (i < 0) return;
    game.pick(i, fleet[i].k);
    mine.kind = fleet[i].k; mine.sweep = 0; mine.hit(-Math.PI / 2, mine.kind);
    note.hidden = false;
    $('span', note).textContent = `Ship ${i + 1} is in the demo.`;
    s.repaint();
  }
  el.addEventListener('pointermove', e => { if (e.pointerType === 'mouse') look(find(e)); });
  el.addEventListener('pointerleave', () => look(-1));
  el.addEventListener('click', e => pick(find(e)));
  // Keyboard: arrows move along the grid, Enter picks.
  el.tabIndex = 0; el.setAttribute('role', 'group');
  el.setAttribute('aria-label', 'All 75 ships. Use the arrow keys to move and Enter to fly one in the demo.');
  el.addEventListener('keydown', e => {
    const d = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -cols, ArrowDown: cols }[e.key];
    if (d) { e.preventDefault(); e.stopPropagation(); look(clamp((over < 0 ? game.ship : over) + d, 0, 74)); s.repaint(); }
    else if (e.key === 'Enter') pick(over);
  });
  el.addEventListener('blur', () => look(-1));
}

// Galaxies: the picture drifts, stars twinkle, and shooting stars cross in the color the game gives each one.
export function galaxies() {
  const tint = ['204,230,255', '255,194,87', '255,115,217', '255,117,77', '102,255,199', '255,158,245', '140,242,255', '255,230,148', '179,224,255', '184,255,179'];
  $$('.gal img').forEach((img, i) => {
    img.loading = 'eager';
    const box = document.createElement('span'); img.replaceWith(box); box.append(img);
    const stars = Array.from({ length: 20 }, () => [rnd(), rnd(), rnd(2, 7), rnd(.8, 3), rnd(TAU)]);
    let shot = null, next = rnd(4);
    stage(canvasIn(box), (g, t, dt, w, h) => {
      const c = tint[i], m = w * .1, rx = w / 2 - m, ry = h / 2 - m, oval = r => { g.beginPath(); g.ellipse(w / 2, h / 2, rx * r, ry * r, 0, 0, TAU); };
      g.save(); oval(1); g.clip();
      if (img.complete && img.naturalWidth) {
        const z = 1.42 + .08 * Math.sin(t * .13 + i), iw = w * z, ih = h * z;
        g.globalAlpha = 1;
        g.drawImage(img, (w - iw) / 2 + Math.sin(t * .11 + i) * w * .05, (h - ih) / 2 + Math.cos(t * .09 + i) * h * .05, iw, ih);
      }
      for (const [x, y, s, r, p] of stars) dot(g, 4, x * w, (y * h + t * s * .5) % h, s, .25 + .75 * Math.max(0, Math.sin(t * r + p)));
      if ((next -= dt) < 0) { next = rnd(2.5, 7); shot = { x: rnd(w), y: rnd(h * .4), vx: (rnd() < .5 ? -1 : 1) * w * 1.1, vy: h * .7, u: 0 }; }
      if (shot && (shot.u += dt / .75) < 1) {
        shot.x += shot.vx * dt; shot.y += shot.vy * dt;
        const l = g.createLinearGradient(shot.x, shot.y, shot.x - shot.vx * .22, shot.y - shot.vy * .22), a = Math.sin(shot.u * Math.PI);
        l.addColorStop(0, `rgba(${c},${a})`); l.addColorStop(1, `rgba(${c},0)`);
        g.globalAlpha = 1; g.strokeStyle = l; g.lineWidth = 2; g.beginPath(); g.moveTo(shot.x, shot.y); g.lineTo(shot.x - shot.vx * .22, shot.y - shot.vy * .22); g.stroke();
        dot(g, 4, shot.x, shot.y, 9, a);
      }
      g.restore();
      const b = .8 + .2 * Math.sin(t * 1.5 + i * .8);
      g.globalAlpha = 1;
      for (const [lw, a] of [[.11, .1], [.06, .22], [.03, .5], [.012, 1]]) { oval(1); g.lineWidth = w * lw; g.strokeStyle = `rgba(${c},${a * b})`; g.stroke(); }
    }, { fps: 30 });
  });
}

// The blue fighter from the store banner, flying, with comets falling past.
export function finale(art) {
  const em = new Embers(); let falling = [];
  const M = 90, SW = 1039, SH = 848, eng = [[395, 62], [52, 238], [52, 422]], ang = Math.atan2(-.43, -.9);
  const drop = (w, h, y) => { const near = rnd() ** 3; return { x: rnd(w * 1.15), y, k: rnd() < .5 ? BLUE : RED, z: .22 + near * 1.3, v: 150 + near * 420 }; };
  stage($('.end canvas'), (g, t, dt, w, h) => {
    const phone = w < 760, s = phone ? w * 1.04 / SW : Math.min(w * .56, 760) / SW;
    const x = (phone ? w * -.03 : w * .5 - Math.min(w * .5, 620)) + Math.sin(t * .7) * 8, y = (phone ? h - SH * s * .98 : (h - SH * s) / 2) + Math.sin(t * 1.1) * 9;
    const comet = o => {
      o.y += o.v * dt; o.x -= o.v * .42 * dt;
      if (o.y > h + 420 * o.z) Object.assign(o, drop(w, h, -30));
      g.save(); g.globalAlpha = .55 + .45 * Math.min(1, o.z); g.translate(o.x, o.y); g.rotate(.4); g.scale(o.z, o.z); g.drawImage(art.comets[o.k], -48, -372); g.restore();
    };
    falling.filter(o => o.z < .8).forEach(comet);
    dot(g, BLUE, x + SW * s * .5, y + SH * s * .5, SW * s * 1.25, .28 + .04 * Math.sin(t * 2));
    eng.forEach(([nx, ny], i) => {
      const ex = x + (nx + M) * s, ey = y + (ny + M) * s, f = flicker(t, i * 2);
      dot(g, BLUE, ex, ey, 190 * s, .8 * f);
      plume(g, BLUE, ex + 14 * s, ey + 7 * s, 300 * s * f, 92 * s, ang - Math.PI / 2, 1);
      if (rnd() < dt * 16) em.add(rnd() < .4 ? 4 : BLUE, ex, ey, -rnd(120, 300) * s * 2, -rnd(40, 150) * s * 2, rnd(.4, 1), rnd(4, 9));
    });
    em.draw(g, dt);
    g.globalCompositeOperation = 'source-over'; g.globalAlpha = 1;
    g.drawImage(art.ship, x, y, SW * s, SH * s);
    g.globalCompositeOperation = 'lighter';
    falling.filter(o => o.z >= .8).forEach(comet);
  }, { resize: (w, h) => { falling = Array.from({ length: w < 760 ? 9 : 16 }, () => drop(w, h, rnd(h))); } });
}
