// Trailers load from YouTube only when someone presses play. Without JavaScript the links open YouTube.
for (const a of document.querySelectorAll('.vid')) {
  a.addEventListener('click', e => {
    if (e.ctrlKey || e.metaKey || e.shiftKey) return;
    e.preventDefault();
    const box = document.createElement('div'), f = document.createElement('iframe');
    box.className = a.className;
    f.src = 'https://www.youtube-nocookie.com/embed/' + a.dataset.id + '?autoplay=1&rel=0&playsinline=1';
    f.title = a.dataset.title;
    f.allow = 'autoplay; encrypted-media; fullscreen; picture-in-picture';
    f.allowFullscreen = true;
    f.referrerPolicy = 'strict-origin-when-cross-origin';
    box.append(f);
    a.replaceWith(box);
    f.focus();
  });
}

// Hero: a small playable version of the game. The ship steers itself, the visitor flips the shield.
// Until the first tap it also flips by itself.
(async () => {
  const hero = document.querySelector('.hero'), cv = hero.querySelector('canvas'), g = cv.getContext('2d');
  const lane = hero.querySelector('.lane'), btn = hero.querySelector('.flip');
  const nums = [hero.querySelector('.n.b'), hero.querySelector('.n.r')];
  const still = matchMedia('(prefers-reduced-motion: reduce)');
  const RGB = ['47,220,243', '255,71,102'];
  const load = src => new Promise((ok, no) => { const i = new Image(); i.onload = () => ok(i); i.onerror = no; i.src = src; });
  let art;
  try { art = await Promise.all(['img/orbs.webp', 'img/shield.webp', 'img/glow.webp', 'img/ships.webp'].map(load)); }
  catch (e) { btn.hidden = true; return; }
  const [orbImg, shieldImg, glowImg, shipImg] = art;

  // Comet: a tapered tail with the orb at its head, pointing down, drawn once per color.
  const comets = RGB.map((c, i) => {
    const s = document.createElement('canvas'), x = s.getContext('2d');
    s.width = 96; s.height = 420;
    for (const [w, a] of [[19, .16], [16, .18], [13, .2], [10, .24], [7, .3], [4, .4]]) {
      const l = x.createLinearGradient(0, 0, 0, 372);
      l.addColorStop(0, `rgba(${c},0)`); l.addColorStop(1, `rgba(${c},${a})`);
      x.fillStyle = l;
      x.beginPath(); x.moveTo(48, 0); x.lineTo(48 + w, 372); x.lineTo(48 - w, 372); x.fill();
    }
    x.globalCompositeOperation = 'lighter';
    x.drawImage(orbImg, i * 128, 0, 128, 128, 0, 324, 96, 96);
    return s;
  });

  let W, H, L, R, shipY, top, sky;
  let color = 0, mine = false, count = [0, 0], orbs = [], far = [], bits = [], rings = [];
  let x = 0, wait = 0, hurt = 0, turn = 0, t = 0;

  function size() {
    const h = hero.getBoundingClientRect(), l = lane.getBoundingClientRect(), d = Math.min(devicePixelRatio || 1, 2);
    const oldL = L;
    W = h.width; H = h.height;
    cv.width = W * d; cv.height = H * d;
    g.setTransform(d, 0, 0, d, 0, 0);
    L = { x: l.left - h.left, y: l.top - h.top, w: l.width, h: l.height };
    R = Math.min(62, L.w * .15);
    shipY = L.y + L.h - R - 110;
    top = L.y > 100 ? L.y - 40 : -60;   // on phones the orbs start below the text
    x = oldL ? L.x + (x - oldL.x) * L.w / oldL.w : L.x + L.w / 2;
    // Stars are drawn once on their own canvas.
    sky = document.createElement('canvas'); sky.width = cv.width; sky.height = cv.height;
    const s = sky.getContext('2d'); s.scale(d, d);
    for (let i = 0, n = W * H / 1500; i < n; i++) {
      const r = Math.random();
      s.fillStyle = `rgba(255,255,255,${.15 + r * r * .75})`;
      s.beginPath(); s.arc(Math.random() * W, Math.random() * H, r > .97 ? 1.6 : .7, 0, 7); s.fill();
    }
    orbs = []; far = [];
    for (let i = 0; i < 7; i++) far.push(stray(Math.random() * H));
  }
  const stray = y => ({ x: Math.random() * W, y, vx: (Math.random() - .5) * 60, v: 90 + Math.random() * 90, c: Math.random() < .5 ? 0 : 1, s: .16 + Math.random() * .16 });

  function spawn() {
    const m = R + 8, tx = L.x + m + Math.random() * (L.w - 2 * m);
    const v = (shipY - top) / (top < 0 ? 2.7 : 2) * (1 + Math.min(.6, (count[0] + count[1]) / 90));
    const from = Math.max(L.x, Math.min(L.x + L.w, tx + (Math.random() - .5) * L.w * .8));
    const time = (shipY - top) / v;
    orbs.push({ x: from, y: top, vx: (tx - from) / time, v, tx, c: Math.random() < .5 ? 0 : 1 });
  }

  function flip(to) {
    color = to; turn = 1;
    btn.classList.toggle('red', color === 1);
  }

  function catchOrb(o) {
    const ok = o.c === color;
    if (ok) { count[o.c]++; nums[o.c].textContent = count[o.c]; rings.push({ r: R, a: 1, c: o.c }); }
    else hurt = 1;
    for (let i = 0; i < (ok ? 10 : 26); i++) {
      const a = Math.random() * 6.28, v = 60 + Math.random() * (ok ? 120 : 300);
      bits.push({ x: o.x, y: o.y, vx: Math.cos(a) * v, vy: Math.sin(a) * v, a: 1, c: o.c });
    }
  }

  function step(dt) {
    t += dt;
    wait -= dt;
    if (wait <= 0) { spawn(); wait = 1.05 / (1 + Math.min(.6, (count[0] + count[1]) / 90)); }
    for (const o of orbs) { o.x += o.vx * dt; o.y += o.v * dt; }
    let next = null;
    for (const o of orbs) if (!next || o.y > next.y) next = o;
    if (next) {
      x += (next.tx - x) * Math.min(1, dt * 7);
      if (!mine && next.y > shipY - R * 4.5 && next.c !== color) flip(next.c);
    }
    orbs = orbs.filter(o => {
      if (Math.hypot(o.x - x, o.y - shipY) < R || o.y > shipY) { catchOrb(o); return false; }
      return true;
    });
    far = far.map(o => { o.x += o.vx * dt; o.y += o.v * dt; return o.y > H + 160 ? stray(-20) : o; });
    for (const b of bits) { b.x += b.vx * dt; b.y += b.vy * dt; b.a -= dt * 1.8; }
    bits = bits.filter(b => b.a > 0);
    for (const r of rings) { r.r += dt * 90; r.a -= dt * 2.2; }
    rings = rings.filter(r => r.a > 0);
    hurt = Math.max(0, hurt - dt * 2.4);
    turn = Math.max(0, turn - dt * 5);
  }

  function comet(o, s, a) {
    g.save();
    g.globalAlpha = a;
    g.translate(o.x, o.y);
    g.rotate(-Math.atan2(o.vx, o.v));
    g.scale(s, s);
    g.drawImage(comets[o.c], -48, -372);
    g.restore();
  }

  function draw() {
    g.globalCompositeOperation = 'source-over';
    g.clearRect(0, 0, W, H);
    g.drawImage(sky, 0, 0, W, H);
    g.globalCompositeOperation = 'lighter';
    for (const o of far) comet(o, o.s, .4);
    for (const o of orbs) comet(o, R / 95, top < 0 ? 1 : Math.min(1, (o.y - top) / 150));
    const sx = x + Math.sin(t * 70) * hurt * 6;
    for (const k of [-1, 1]) {
      const p = g.createLinearGradient(0, shipY + R * .5, 0, shipY + R * 1.9);
      p.addColorStop(0, `rgba(${RGB[color]},.95)`); p.addColorStop(1, `rgba(${RGB[color]},0)`);
      g.fillStyle = p;
      g.fillRect(sx + k * R * .17 - 2, shipY + R * .5, 4, R * (1.25 + Math.sin(t * 40 + k) * .12));
    }
    g.globalCompositeOperation = 'source-over';
    g.drawImage(shipImg, 3 * 128, 0, 128, 128, sx - R * .62, shipY - R * .62, R * 1.24, R * 1.24);
    g.globalCompositeOperation = 'lighter';
    const r = R * (1 + turn * .14), gr = r * 1.22;
    g.drawImage(shieldImg, color * 320, 0, 320, 320, sx - r, shipY - r, r * 2, r * 2);
    g.drawImage(glowImg, color * 320, 0, 320, 320, sx - gr, shipY - gr, gr * 2, gr * 2);
    for (const q of rings) {
      g.strokeStyle = `rgba(${RGB[q.c]},${q.a})`; g.lineWidth = 3;
      g.beginPath(); g.arc(sx, shipY, q.r, 0, 7); g.stroke();
    }
    for (const b of bits) { g.fillStyle = `rgba(${RGB[b.c]},${b.a})`; g.fillRect(b.x - 1.5, b.y - 1.5, 3, 3); }
  }

  // One tap anywhere in the lane flips; the button is there for keyboards and screen readers.
  let id = 0, last = 0, seen = true;
  lane.addEventListener('click', () => {
    if (!mine) { mine = true; count = [0, 0]; nums.forEach(n => n.textContent = 0); btn.textContent = 'Flip the shield'; }
    flip(1 - color);
    if (!id) draw();
  });
  function tick(now) {
    step(Math.min(.05, (now - last) / 1000)); last = now;
    draw();
    id = requestAnimationFrame(tick);
  }
  function run() {
    const go = seen && !document.hidden && !still.matches;
    if (go && !id) { last = performance.now(); id = requestAnimationFrame(tick); }
    if (!go && id) { cancelAnimationFrame(id); id = 0; }
  }
  // A still scene for reduced motion, and the opening scene for everyone else.
  function scene() {
    size();
    for (let i = 0; i < 40; i++) step(.05);
    draw();
  }
  scene();
  new ResizeObserver(() => { const h = hero.getBoundingClientRect(); if (Math.abs(h.width - W) > 1 || Math.abs(h.height - H) > 1) scene(); }).observe(hero);
  new IntersectionObserver(e => { seen = e[0].isIntersecting; run(); }).observe(lane);
  document.addEventListener('visibilitychange', run);
  still.addEventListener('change', run);
  run();
})();
