import { load, comets } from './fx.js?v=3';
import { demo } from './demo.js?v=3';
import * as scenes from './scenes.js?v=3';

// The privacy policy is folded away at the end of the page. A link to #privacy, from here or from the app stores, opens it.
const policy = document.querySelector('#privacy details');
const showPolicy = () => { if (location.hash === '#privacy') { policy.open = true; policy.parentElement.scrollIntoView(); } };
document.querySelectorAll('a[href="#privacy"]').forEach(a => a.addEventListener('click', () => { policy.open = true; }));
addEventListener('hashchange', showPolicy);
showPolicy();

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

// CSS animations (badges, headings) also rest while off screen.
const rest = new IntersectionObserver(list => { for (const e of list) e.target.classList.toggle('on', e.isIntersecting); });
document.querySelectorAll('.badges, h2').forEach(el => rest.observe(el));

const sheets = ['orbs', 'shield', 'glow', 'fx', 'ships', 'digits', 'powerups', 'ship'];
const [meta, ...img] = await Promise.all([fetch('img/meta.json').then(r => r.json()), ...sheets.map(n => load(`img/${n}.webp`))]);
const [orbs, field, rim, fx, ships, digits, powers, ship] = img;
const art = { meta, orbs, field, rim, fx, ships, digits, powers, ship, comets: comets(orbs) };
document.documentElement.classList.add('lit');
scenes.sky();
const game = demo(art);
for (const part of ['orbs', 'score', 'powers', 'ships', 'galaxies', 'finale']) scenes[part](art, game);
