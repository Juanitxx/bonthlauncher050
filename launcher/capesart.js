// Capas con dibujo en pixel art (40x64 pixeles sobre la capa de 10x16). Cada tramo del mismo color es una caja finita
// pegada a la capa; las animadas (navidad, rosa) traen cuadros que solo pintan lo que cambia sobre el fondo.
'use strict';
const ART = require('./capes-art.json');
const PX = 10 / 40;
const LIST = [
  ['angel-caido-blanco', 'capa-angel-celestial', 'Capa angel celestial'],
  ['angel-caido-oscuro', 'capa-angel-caido', 'Capa angel caido'],
  ['espada-serpiente', 'capa-espada-serpiente', 'Capa espada serpiente'],
  ['luna-carmesi', 'capa-luna-carmesi', 'Capa luna carmesi'],
  ['calavera-humo', 'capa-calavera', 'Capa calavera'],
  ['rosa-blanca', 'capa-rosa', 'Capa rosa'],
  ['latido', 'capa-latido', 'Capa latido'],
  ['corona-real', 'capa-corona-real', 'Capa corona real'],
  ['gato-luna', 'capa-gato-lunar', 'Capa gato lunar'],
  ['bosque-aurora', 'capa-aurora-navidena', 'Capa aurora navidena 2026'],
  // Secreta: no sale en la tienda; solo el owner y quien canjee un codigo que la incluya
  ['valentine-2026', 'capa-valentine-2026', "Valentine's Day 2026", { secret: true }],
  // Capas con imagen de verdad (ilustracion animada): la tira de cuadros esta en ui/capes/<img>.png
  ['', 'capa-angel-sakura', 'Capa angel sakura', { img: 'anime-sakura-angel', frames: 9, d: 180 }],
  ['', 'capa-tarde-sakura', 'Capa tarde de sakura', { img: 'anime-sakura-school', frames: 9, d: 180 }],
  ['', 'capa-anime-girl', 'Anime Girl Cape', { img: 'anime-girl', frames: 9, d: 180 }],
  ['', 'capa-egirl-carry', 'Capa egirl uwu', { img: 'egirl-uwu', frames: 1, d: 1000, lining: '#0a0a0a' }],
  // Secreta: solo para el owner y quien canjee un codigo (no sale en la tienda)
  ['', 'capa-katana-carmesi', 'Capa Katana Carmesi', { img: 'crimson-katana', frames: 33, d: 80, lining: '#141414', secret: true }]
];
const NAMES = {
  'Capa angel celestial': ['Celestial angel cape', 'Capa anjo celestial'], 'Capa angel caido': ['Fallen angel cape', 'Capa anjo caido'],
  'Capa espada serpiente': ['Serpent sword cape', 'Capa espada serpente'], 'Capa luna carmesi': ['Crimson moon cape', 'Capa lua carmesim'],
  'Capa calavera': ['Skull cape', 'Capa caveira'], 'Capa rosa': ['Rose cape', 'Capa rosa'], 'Capa latido': ['Heartbeat cape', 'Capa batimento'],
  'Capa corona real': ['Royal crown cape', 'Capa coroa real'], 'Capa gato lunar': ['Moon cat cape', 'Capa gato lunar'],
  'Capa aurora navidena 2026': ['Christmas aurora cape 2026', 'Capa aurora natalina 2026'],
  "Valentine's Day 2026": ["Valentine's Day 2026", "Valentine's Day 2026"],
  'Capa angel sakura': ['Moonlit Sakura Angel cape', 'Capa anjo sakura'], 'Capa tarde de sakura': ['Sakura Afternoon cape', 'Capa tarde de sakura'],
  'Anime Girl Cape': ['Anime Girl Cape', 'Anime Girl Cape'],
  'Capa Katana Carmesi': ['Crimson Katana cape', 'Capa Katana Carmesim'],
  'Capa egirl uwu': ['Egirl uwu cape', 'Capa egirl uwu']
};
const r3 = n => Math.round(n * 1000) / 1000;
const dark = (h, k) => '#' + [1, 3, 5].map(i => Math.round(parseInt(h.slice(i, i + 2), 16) * k).toString(16).padStart(2, '0')).join('');
function boxes(rects, pal, z0, z1, extra, w = 40, h = 64) {
  const pw = 10 / w, ph = 16 / h;
  return rects.map(([x0, y0, x1, y1, c]) => ({ part: 'Body', from: [r3(-5 + x0 * pw), r3(24 - y1 * ph), z0], to: [r3(-5 + x1 * pw), r3(24 - y0 * ph), z1], color: pal[c], thin: 1, ...extra }));
}
function capeOf(key, src = ART) {
  const a = src[key]; if (!a) return [];
  // Color de fondo de la tela (el mas usado): forro y bordes de la capa.
  const area = {}; for (const [x0, y0, x1, y1, c] of a.r) area[c] = (area[c] || 0) + (x1 - x0) * (y1 - y0);
  const main = a.pal[+Object.keys(area).sort((p, q) => area[q] - area[p])[0]];
  const out = [{ part: 'Body', from: [-5, 8, 3.0], to: [5, 24, 4.0], color: dark(main, 0.55), m: 2, thin: 1 }];
  out.push(...boxes(a.r, a.pal, 4.02, 4.04, {}, a.w || 40, a.h || 64));
  (a.f || []).forEach((fr, i) => out.push(...boxes(fr, a.pal, 4.05, 4.07, { af: i, an: a.f.length, ...(a.d ? { ad: a.d } : {}) })));
  return out;
}
// Tela lisa por dentro y una cara con la imagen por fuera (el mod y el visor la pintan con la textura).
const imgCape = o => [
  { part: 'Body', from: [-5, 8, 3.0], to: [5, 24, 4.0], color: o.lining || '#2a2030', m: 2, thin: 1 },
  { part: 'Body', from: [-5, 8, 4.02], to: [5, 24, 4.04], color: '#ffffff', thin: 1, img: `${o.img}:${o.frames || 1}:${o.d || 180}` }
];
const ITEMS = LIST.map(([key, id, name, o = {}]) => ({ id, slot: 'cape', name, cubes: o.img ? imgCape(o) : capeOf(key), tier: o.secret ? 'secret' : 'premium', excl: true, ...(o.secret ? { secret: true } : {}), ...((ART[key] && ART[key].f) || o.frames > 1 ? { anim: 1 } : {}) }));
// Capas de paises en alta definicion (60x96, banderas redibujadas con escudos suaves).
const FLAGS = require('./flags-art.json');
const flagCape = k => (FLAGS[k] ? capeOf(k, FLAGS) : null);
module.exports = { ITEMS, NAMES, flagCape, capeOf };
