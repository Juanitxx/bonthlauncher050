// Catalogo final de Bonth: pocos cosmeticos gratis y sencillos, y los buenos solo por codigo (como en Lunar).
// Las capas de paises y la Early Tester son secretas: solo las ve quien reclama un codigo (o el owner).
'use strict';
const R = require('./real');

const cube = (part, from, to, color) => ({ part, from, to, color });
const head = (...b) => b.map(([f, t, c]) => cube('Head', f, t, c));
const body = (...b) => b.map(([f, t, c]) => cube('Body', f, t, c));
const mirror = (part, boxes) => boxes.flatMap(([f, t, c]) => [cube(part, f, t, c), cube(part, [-t[0], f[1], f[2]], [-f[0], t[1], t[2]], c)]);

// ---- Cosmeticos nuevos (inspirados en los mas populares de Lunar) ----
const NEW = [];
const add = (id, slot, name, cubes, extra = {}) => NEW.push({ id, slot, name, cubes, ...extra });

// Barba de Santa: mejillas, bigote y perilla esponjosos
{
  const w = '#f7f9fd', sh = (u, v, p, n) => w, o = { extra: { b: 0 }, spec: 0.1, nu: 10, nv: 7 };
  const out = [];
  for (const s of [-1, 1]) {
    out.push(...R.ball('Head', [s * 2.5, 25.4, -4.2], [2.3, 2.5, 1.2], sh, o));
    out.push(...R.ball('Head', [s * 4.2, 25.6, -1.2], [0.7, 2.6, 2.6], sh, o));
    out.push(...R.ball('Head', [s * 1.3, 26.5, -4.7], [1.5, 0.85, 0.8], sh, o));
    out.push(...R.ball('Head', [s * 1.4, 22.6, -4.1], [1.9, 2.2, 1.1], sh, o));
  }
  out.push(...R.ball('Head', [0, 21.4, -4.1], [2.3, 2.6, 1.2], sh, o));
  out.push(...R.ball('Head', [0, 19.6, -3.8], [1.5, 1.8, 1.0], sh, o));
  add('santa-beard', 'face', 'Barba de Santa', out);
}

// Mochila de astronauta
add('mochila-astronauta', 'back', 'Mochila de astronauta', body(
  [[-3.8, 9.6, 2.2], [3.8, 21.6, 6.4], '#e6e9ef'], [[-3.8, 9.6, 2.2], [3.8, 11, 6.4], '#b8bfcc'], [[-3.2, 19.6, 2.2], [3.2, 21.6, 6.4], '#cfd5df'],
  [[-3, 12.6, 6.4], [3, 18.4, 6.8], '#8f99ab'], [[-2.4, 16.8, 6.8], [-1.2, 17.8, 7.1], '#e0261b'], [[1.2, 16.8, 6.8], [2.4, 17.8, 7.1], '#2f7bff'], [[-2.4, 14.2, 6.8], [2.4, 15.2, 7.1], '#2b3140'],
  [[-3.2, 7.2, 3.2], [-1.2, 9.6, 5.6], '#f5a623'], [[1.2, 7.2, 3.2], [3.2, 9.6, 5.6], '#f5a623'],
  [[-3.9, 14, 2.1], [-3.3, 20.6, 2.5], '#b8bfcc'], [[3.3, 14, 2.1], [3.9, 20.6, 2.5], '#b8bfcc'],
  [[2.6, 21.6, 4], [3, 24.8, 4.4], '#4b5262'], [[2.45, 24.8, 3.85], [3.15, 25.5, 4.55], '#e0261b']));

// Auriculares de gato rosa
add('orejas-gato-rosa', 'hat', 'Auriculares de gato rosa', head(
  [[-5.2, 31.8, -0.8], [-4.4, 33.6, 0.8], '#ff8ac2'], [[4.4, 31.8, -0.8], [5.2, 33.6, 0.8], '#ff8ac2'], [[-5.2, 33.6, -0.8], [5.2, 34.4, 0.8], '#ff6fb5'],
  [[-5.9, 26.6, -2], [-4.3, 30.8, 2], '#ff8ac2'], [[4.3, 26.6, -2], [5.9, 30.8, 2], '#ff8ac2'], [[-6.1, 27.4, -1.4], [-5.9, 30, 1.4], '#ffd1e8'], [[5.9, 27.4, -1.4], [6.1, 30, 1.4], '#ffd1e8'],
  [[-4.4, 30.8, -0.8], [-4.2, 31.8, 0.8], '#ff8ac2'], [[4.2, 30.8, -0.8], [4.4, 31.8, 0.8], '#ff8ac2'],
  ...[-1, 1].flatMap(s => [[[s > 0 ? 1.0 : -4.4, 34.4, -0.9], [s > 0 ? 4.4 : -1.0, 36.0, 0.9], '#ff6fb5'], [[s > 0 ? 1.6 : -3.8, 36.0, -0.9], [s > 0 ? 3.8 : -1.6, 37.4, 0.9], '#ff6fb5'], [[s > 0 ? 2.3 : -3.1, 37.4, -0.9], [s > 0 ? 3.1 : -2.3, 38.4, 0.9], '#ff6fb5'], [[s > 0 ? 1.8 : -3.4, 34.6, -1.0], [s > 0 ? 3.4 : -1.8, 36.2, -0.9], '#ffd1e8']])));

// Globo nave espacial (flota sobre la cabeza)
{
  const out = [], o = { extra: { b: 1.0 } }, cy = 43.5;
  out.push(...R.ball('Head', [0, cy, 0], [3.4, 1.5, 3.4], (u, v) => (v > 0.45 ? '#9aa6bd' : '#d9e0ee'), { ...o, spec: 0.4 }));
  out.push(...R.ball('Head', [0, cy + 1.2, 0], [1.9, 1.8, 1.9], '#58d4ff', { ...o, spec: 0.6 }));
  out.push(...R.ball('Head', [0, cy - 1.1, 0], [2.2, 0.8, 2.2], '#f5a623', o));
  for (const [x, z] of [[2.8, 0], [-2.8, 0], [0, 2.8], [0, -2.8]]) out.push(...R.ball('Head', [x, cy - 0.7, z], [0.55, 0.55, 0.55], '#e0261b', o));
  out.push(...R.tube('Head', [0, 41.4, 0], [0, 35.4, 0], 0.12, 0.12, '#d8dde8', { ...o, nu: 5 }));
  add('globo-nave', 'aura', 'Globo nave espacial', out);
}

// Abeja mascota
{
  const o = { extra: { b: 1.1 } }, C = [10.4, 27.0, 0];
  const stripes = (u, v, p) => (Math.floor((p[2] + 10) * 1.1) % 2 ? '#1c1c20' : '#ffc928');
  const out = [];
  out.push(...R.ball('Body', C, [2.1, 2.0, 2.9], stripes, { ...o, spec: 0.3 }));
  out.push(...R.ball('Body', [10.4, 27.4, -3.2], [1.6, 1.5, 1.5], '#ffc928', o));
  out.push(...R.ball('Body', [9.6, 27.9, -4.5], [0.38, 0.45, 0.3], '#101014', o), ...R.ball('Body', [11.2, 27.9, -4.5], [0.38, 0.45, 0.3], '#101014', o));
  out.push(...R.tube('Body', [9.9, 28.8, -3.9], [9.2, 30.6, -4.6], 0.12, 0.1, '#1c1c20', { ...o, nu: 4 }), ...R.tube('Body', [10.9, 28.8, -3.9], [11.6, 30.6, -4.6], 0.12, 0.1, '#1c1c20', { ...o, nu: 4 }));
  out.push(...R.tube('Body', [10.4, 26.8, 2.8], [10.4, 26.3, 4.2], 0.32, 0.02, '#1c1c20', { ...o, nu: 4 }));
  for (const s of [-1, 1]) {
    const bx = 10.4 + s * 1.2;
    out.push(R.quadOf('Body', [[bx, 29.0, -0.4], [bx + s * 3.4, 31.6, 0.2], [bx + s * 3.6, 30.4, 2.4], [bx + s * 0.4, 29.0, 1.6]], ['#eaf6ff', '#cfe8ff', '#cfe8ff', '#eaf6ff'], { b: 1.1 }),
      R.quadOf('Body', [[bx, 29.0, -0.4], [bx + s * 3.4, 31.6, 0.2], [bx + s * 3.6, 30.4, 2.4], [bx + s * 0.4, 29.0, 1.6]].reverse(), ['#eaf6ff', '#cfe8ff', '#cfe8ff', '#eaf6ff'], { b: 1.1 }));
  }
  add('mascota-abeja', 'aura', 'Abeja mascota', out);
}

// Aura de viento oscuro
NEW.push({ id: 'aura-viento', slot: 'aura', name: 'Aura de viento oscuro', particle: 'minecraft:cloud+minecraft:soul', color: 'oscuro' });

// ---- Que se queda y como ----
// Gratis: sencillos
const FREE = ['gorra-roja', 'gorra-azul', 'gorro-lana', 'auriculares', 'orejas-oso', 'gafas-sol', 'bigote', 'parche', 'mochila', 'guantes-boxeo', 'aura-musical'];
// Por codigo: los buenos
const PREMIUM = [
  'gorro-santa', 'casco-osito', 'santa-beard', 'reno', 'saco-regalos', 'mascota-muneco', 'botas-santa', 'aura-escarcha',
  'alas-obsidiana', 'alas-angel', 'alas-fenix', 'alas-dragon', 'alas-prisma', 'alas-oro-blanco', 'alas-morpho', 'alas-mariposa-noche', 'alas-blancas',
  'corona-rubi', 'corona-esmeralda', 'corona-plata', 'halo', 'halo-oscuro', 'sombrero-mago', 'samurai', 'orejas-gato-rosa',
  'mochila-astronauta', 'jetpack',
  'mascota-dragon', 'mascota-dragon-azul', 'mascota-fantasma-violeta', 'mascota-abeja', 'globo-nave',
  'aura-cosmica', 'aura-infierno', 'aura-arcana', 'aura-viento',
  'guantes-neon', 'botas-ciber'
];
// Secretas: no aparecen en el launcher de nadie hasta que reclame un codigo
const SECRET = id => id === 'capa-early-tester' || id.startsWith('capa-pais-');

function apply(ITEMS) {
  for (const n of NEW) if (!ITEMS.some(i => i.id === n.id)) ITEMS.push(n);
  const keep = new Set([...FREE, ...PREMIUM]);
  const out = ITEMS.filter(i => keep.has(i.id) || SECRET(i.id));
  for (const it of out) {
    it.tier = SECRET(it.id) ? 'secret' : PREMIUM.includes(it.id) ? 'premium' : 'free';
    if (it.tier !== 'free') it.excl = true; else delete it.excl;
    if (it.tier === 'secret') it.secret = true;
  }
  ITEMS.length = 0; ITEMS.push(...out);
}
module.exports = { apply, FREE, PREMIUM, SECRET };
