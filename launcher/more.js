// Mas cosmeticos realistas (variantes de color y de forma) + categorias para ordenar el armario.
'use strict';
const R = require('./real');
const { mix, hash, smooth } = R;

const pairs = f => [...f(1), ...f(-1)];
const feather = (a, b, s = 1.15) => pairs(sd => R.featherWing(sd, a, b, s));
const bat = (m, b, s = 1.15) => pairs(sd => R.batWing(sd, m, b, s));
const fly = (a, b, e, sp = '#ffffff', s = 1.05) => pairs(sd => R.butterflyWing(sd, a, b, e, sp, s));

// [id, slot, nombre (es), en, pt, cubos]
const L = [];
const add = (id, slot, es, en, pt, cubes) => L.push({ id, slot, name: es, tr: { en, pt }, cubes });

// ---- Alas de plumas ----
[
  ['rosas', 'Alas rosas', 'Pink wings', 'Asas rosa', '#ffe3f0', '#ff7ab8'],
  ['doradas', 'Alas doradas', 'Golden wings', 'Asas douradas', '#fff3c4', '#e0a21c'],
  ['esmeralda', 'Alas esmeralda', 'Emerald wings', 'Asas esmeralda', '#8af0bd', '#0e7a52'],
  ['medianoche', 'Alas de medianoche', 'Midnight wings', 'Asas da meia-noite', '#3b4fb8', '#a9bdff'],
  ['cristal', 'Alas de cristal', 'Crystal wings', 'Asas de cristal', '#e3f8ff', '#6fd0ff'],
  ['ceniza', 'Alas de ceniza', 'Ash wings', 'Asas de cinza', '#8a8f99', '#eceef2'],
  ['magma', 'Alas de magma', 'Magma wings', 'Asas de magma', '#6e1208', '#ff8a1f'],
  ['sakura', 'Alas sakura', 'Sakura wings', 'Asas sakura', '#ffe1ec', '#ff9bc2'],
  ['oro-blanco', 'Alas de oro blanco', 'White gold wings', 'Asas de ouro branco', '#ffffff', '#e6c364'],
  ['coral', 'Alas coral', 'Coral wings', 'Asas coral', '#ff8a7a', '#ffe0d2'],
  ['tormenta', 'Alas de tormenta', 'Storm wings', 'Asas de tempestade', '#3b4a63', '#c3d4ff'],
  ['prisma', 'Alas prisma', 'Prism wings', 'Asas prisma', '#ff6bd6', '#6bd6ff'],
  ['jade', 'Alas de jade', 'Jade wings', 'Asas de jade', '#2fbf8a', '#d9fff0'],
  ['obsidiana', 'Alas de obsidiana', 'Obsidian wings', 'Asas de obsidiana', '#15121c', '#7a5cff']
].forEach(([k, es, en, pt, a, b]) => add('alas-' + k, 'back', es, en, pt, feather(a, b)));

// ---- Alas de murcielago ----
add('alas-sangre', 'back', 'Alas de sangre', 'Blood wings', 'Asas de sangue', bat('#a50f1b', '#2b0508'));
add('alas-noche-azul', 'back', 'Alas de noche azul', 'Blue night wings', 'Asas da noite azul', bat('#2c5fd0', '#0b1a3c'));
add('alas-ceniza-oscura', 'back', 'Alas de ceniza oscura', 'Dark ash wings', 'Asas de cinza escura', bat('#6b7280', '#1f2937'));
add('alas-neon-oscuro', 'back', 'Alas neon oscuras', 'Dark neon wings', 'Asas neon escuras', bat('#00d8ff', '#12122b'));
add('alas-fuego-oscuro', 'back', 'Alas de fuego oscuro', 'Dark fire wings', 'Asas de fogo escuro', bat('#ff6a1a', '#2b0f08'));

// ---- Mariposas ----
add('alas-morpho', 'back', 'Alas morpho azul', 'Blue morpho wings', 'Asas morpho azul', fly('#1d6fff', '#7fe3ff', '#0a1230'));
add('alas-mariposa-rosa', 'back', 'Alas de mariposa rosa', 'Pink butterfly wings', 'Asas de borboleta rosa', fly('#ff5fb0', '#ffc1e3', '#3b0a2a'));
add('alas-mariposa-esmeralda', 'back', 'Alas de mariposa esmeralda', 'Emerald butterfly wings', 'Asas de borboleta esmeralda', fly('#16c784', '#c8ffe0', '#052a1c'));
add('alas-mariposa-noche', 'back', 'Alas de mariposa nocturna', 'Night butterfly wings', 'Asas de borboleta noturna', fly('#4b2fb3', '#c9a8ff', '#0d0720'));

// ---- Capas ----
const C = R.cloth;
const stripes = (a, b, n = 10) => (p, u, v) => (Math.floor(u * n) % 2 ? b : a);
add('capa-azul-real', 'cape', 'Capa azul real', 'Royal blue cape', 'Capa azul real', C({ top: '#2f56d6', bot: '#0b1a5e', trim: '#f6f2ea', collar: '#f6f2ea' }));
add('capa-early-tester', 'cape', 'Capa Early Tester', 'Early Tester cape', 'Capa Early Tester', require('./capesart').capeOf('early-tester'));
add('capa-carmesi', 'cape', 'Capa carmesi', 'Crimson cape', 'Capa carmesim', C({ top: '#c0182a', bot: '#4a0710', trim: '#f2c94c', collar: '#f2c94c' }));
add('capa-esmeralda', 'cape', 'Capa esmeralda', 'Emerald cape', 'Capa esmeralda', C({ top: '#19b57a', bot: '#054030', trim: '#e9d98a', collar: '#e9d98a' }));
add('capa-negra', 'cape', 'Capa negra elegante', 'Elegant black cape', 'Capa preta elegante', C({ top: '#2a2a33', bot: '#08080b', trim: '#c7ced9', collar: '#c7ced9', wave: 0.38 }));
add('capa-rosa', 'cape', 'Capa rosa', 'Pink cape', 'Capa rosa', C({ top: '#ff7ab8', bot: '#b32a72', trim: '#ffffff', collar: '#ffffff' }));
add('capa-oro-real', 'cape', 'Capa dorada real', 'Royal gold cape', 'Capa dourada real', C({ top: '#f6d35a', bot: '#a8741a', trim: '#7a1fa8', collar: '#7a1fa8' }));
add('capa-hielo-azul', 'cape', 'Capa de hielo', 'Ice cape', 'Capa de gelo', C({ top: '#cfeeff', bot: '#4a8fd0', trim: '#ffffff', collar: '#ffffff' }));
add('capa-fuego', 'cape', 'Capa de fuego', 'Fire cape', 'Capa de fogo', C({ top: '#ffb12b', bot: '#8e1208', trim: '#2b0a05', collar: '#2b0a05', deco: (p, u, v) => (v > 0.55 && Math.floor(u * 20) % 3 === 0 && v < 0.55 + 0.35 * hash(Math.floor(u * 20), 3, 9) ? '#ffd86a' : null) }));
add('capa-bosque-hojas', 'cape', 'Capa del bosque', 'Forest cape', 'Capa da floresta', C({ top: '#3a8f3a', bot: '#123d1c', trim: '#6b4423', collar: '#6b4423', deco: (p, u, v) => (hash(Math.floor(u * 8), Math.floor(v * 10), 4) > 0.86 ? '#7ad06a' : null) }));
add('capa-olas', 'cape', 'Capa de olas', 'Wave cape', 'Capa de ondas', C({ top: '#46c2e8', bot: '#0a3d78', trim: '#ffffff', collar: '#ffffff', deco: (p, u, v) => (Math.abs(Math.sin(u * 14 + v * 9)) > 0.93 ? '#d9f6ff' : null) }));
add('capa-amatista', 'cape', 'Capa amatista', 'Amethyst cape', 'Capa ametista', C({ top: '#b06cff', bot: '#3a1070', trim: '#e9d4ff', collar: '#e9d4ff' }));
add('capa-solar', 'cape', 'Capa solar', 'Solar cape', 'Capa solar', C({ top: '#ffe27a', bot: '#ff7a1a', trim: '#fff6d0', collar: '#fff6d0' }));
add('capa-ceniza', 'cape', 'Capa de ceniza', 'Ash cape', 'Capa de cinza', C({ top: '#9aa0ab', bot: '#3a3f48', trim: '#e5e7eb', collar: '#e5e7eb' }));
add('capa-nebulosa', 'cape', 'Capa nebulosa', 'Nebula cape', 'Capa nebulosa', [...C({ top: '#ff7ad9', bot: '#1c0a4a', trim: '#b9a0ff', collar: '#8f6cff', deco: (p, u, v) => { const n = Math.sin(p[0] * 0.5 + p[1] * 0.3) * Math.cos(p[1] * 0.45); return n > 0.3 ? mix('#ff7ad9', '#4a1fa8', 0.4 + 0.3 * n) : null; } }), ...R.starQuads(R.stars(40, 11, ['#ffffff', '#ffd6f5', '#bfe3ff']), (x, y) => 3.2 + 0.32 * Math.sin(x * 1.25 + 0.5) + 0.1 * Math.sin(x * 2.6 + y * 0.3) + 0.3)]);
add('capa-estrellada', 'cape', 'Capa estrellada', 'Starry cape', 'Capa estrelada', [...C({ top: '#1a2a6e', bot: '#04061a', trim: '#f2c94c', collar: '#f2c94c' }), ...R.starQuads(R.stars(52, 21, ['#ffffff', '#ffe9a8']), (x, y) => 3.2 + 0.32 * Math.sin(x * 1.25 + 0.5) + 0.1 * Math.sin(x * 2.6 + y * 0.3) + 0.3)]);
add('capa-prisma', 'cape', 'Capa prisma', 'Prism cape', 'Capa prisma', C({ top: '#ff5f8f', bot: '#5f8fff', trim: '#ffffff', collar: '#ffffff', deco: (p, u, v) => { const h = (v * 300 + 340) % 360; return mix(['#ff5f5f', '#ffb15f', '#fff25f', '#5fe08a', '#5fb8ff', '#a05fff'][Math.min(5, Math.floor(v * 6))], '#ffffff', 0.12); } }));
add('capa-caramelo', 'cape', 'Capa de caramelo', 'Candy cape', 'Capa de doce', C({ top: '#ff4a5e', bot: '#d92a42', trim: '#ffffff', collar: '#ffffff', deco: (p, u, v) => (Math.floor(u * 10 + v * 6) % 2 ? '#fff5f5' : null) }));

// ---- Cabeza ----
add('copa-blanca', 'hat', 'Sombrero de copa blanco', 'White top hat', 'Cartola branca', R.topHat('#ececf2', '#7a1fb0'));
add('copa-roja', 'hat', 'Sombrero de copa rojo', 'Red top hat', 'Cartola vermelha', R.topHat('#9a1218', '#f2c94c'));
add('copa-azul', 'hat', 'Sombrero de copa azul', 'Blue top hat', 'Cartola azul', R.topHat('#1b2f7a', '#e6e6ee'));
add('corona-plata', 'hat', 'Corona de plata', 'Silver crown', 'Coroa de prata', R.crown('#c7ced9', ['#2158d6', '#7fb0ff', '#2158d6', '#7fb0ff']));
add('corona-esmeralda', 'hat', 'Corona esmeralda', 'Emerald crown', 'Coroa esmeralda', R.crown('#e0aa24', ['#16a34a', '#7be39a', '#16a34a', '#7be39a']));
add('corona-rubi', 'hat', 'Corona de rubi', 'Ruby crown', 'Coroa de rubi', R.crown('#d4a02b', ['#d6232b', '#ff6a6a', '#d6232b', '#ff6a6a']));
add('halo-azul', 'hat', 'Halo azul', 'Blue halo', 'Halo azul', R.halo(false, ['#cfe9ff', '#5aa4ee']));
add('halo-rosa', 'hat', 'Halo rosa', 'Pink halo', 'Halo rosa', R.halo(false, ['#ffd6ec', '#ee5aa4']));
add('halo-oscuro', 'hat', 'Halo oscuro', 'Dark halo', 'Halo escuro', R.halo(false, ['#8a7cff', '#2a1f66']));
add('gorro-elfo', 'hat', 'Gorro de elfo', 'Elf hat', 'Gorro de elfo', R.santaHat('#1f8a3c', '#3bbf5c', '#f2c94c'));
add('gorro-santa-azul', 'hat', 'Gorro azul de invierno', 'Blue winter hat', 'Gorro azul de inverno', R.santaHat('#2f56d6', '#5a86ff', '#ffffff'));
add('sombrero-mago', 'hat', 'Sombrero de mago', 'Wizard hat', 'Chapeu de mago', R.wizardHat('#3a2bb0', '#f2c94c', '#ffe27a'));
add('mago-rojo', 'hat', 'Sombrero de mago rojo', 'Red wizard hat', 'Chapeu de mago vermelho', R.wizardHat('#b0162a', '#f2c94c', '#ffe27a'));
add('bruja', 'hat', 'Sombrero de bruja', 'Witch hat', 'Chapeu de bruxa', R.wizardHat('#1b1226', '#7a1fa8', '#b58cff'));

// ---- Mascotas ----
add('mascota-dragon-rojo', 'aura', 'Dragoncito rojo', 'Red baby dragon', 'Dragaozinho vermelho', R.dragonPet('#d9382b', '#f0cf9a'));
add('mascota-dragon-azul', 'aura', 'Dragoncito azul', 'Blue baby dragon', 'Dragaozinho azul', R.dragonPet('#2f6fd6', '#cfe0ff'));
add('mascota-slime-rosa', 'aura', 'Slime rosa', 'Pink slime', 'Slime rosa', R.slimePet('#e05cb0', '#ffb3de'));
add('mascota-slime-azul', 'aura', 'Slime azul', 'Blue slime', 'Slime azul', R.slimePet('#3b82f6', '#a5c8ff'));
add('mascota-fantasma-violeta', 'aura', 'Fantasma violeta', 'Violet ghost', 'Fantasma violeta', R.ghostPet('#d9ccff', '#7a5ce0'));

// ======================= CATEGORIAS =======================
const CATS = [
  { id: 'bandanas', name: 'Bandanas', slot: 'hat' },
  { id: 'sombreros', name: 'Sombreros', slot: 'hat' },
  { id: 'cascos', name: 'Cascos', slot: 'hat' },
  { id: 'coronas', name: 'Coronas y aros', slot: 'hat' },
  { id: 'orejas', name: 'Orejas y cuernos', slot: 'hat' },
  { id: 'rostro', name: 'Rostro', slot: 'face' },
  { id: 'alas', name: 'Alas', slot: 'back' },
  { id: 'espalda', name: 'Espalda', slot: 'back' },
  { id: 'capas', name: 'Capas', slot: 'cape' },
  { id: 'paises', name: 'Países', slot: 'cape' },
  { id: 'guantes', name: 'Guantes', slot: 'gloves' },
  { id: 'zapatos', name: 'Zapatos', slot: 'shoes' },
  { id: 'mascotas', name: 'Mascotas', slot: 'aura' },
  { id: 'auras', name: 'Auras', slot: 'aura' }
];
function catOf(it) {
  const id = String(it.id || ''), slot = it.slot;
  if (slot === 'face') return 'sombreros'; // lo de la cara va junto con lo de la cabeza
  if (slot === 'gloves') return 'guantes';
  if (slot === 'shoes') return 'zapatos';
  if (/(^|-)pais(-|$)/.test(id)) return 'paises'; // todo lo de paises (capas y lo que venga) va en su propio apartado
  if (slot === 'cape') return 'capas';
  if (slot === 'back') return 'espalda'; // las alas van junto a lo de la espalda
  if (slot === 'aura') return id.startsWith('mascota-') || id === 'mini-me' || id === 'ghost' || it.mini || it.bear || it.ghost || /^(brown|panda|polar)-bear$/.test(id) ? 'mascotas' : 'auras'; // las mascotas (Mini-Me, ositos, Ghost) van en Mascotas
  if (slot === 'hat') return 'sombreros'; // cascos, coronas, aros, orejas y cuernos van todos en sombreros
  return slot === 'back' ? 'espalda' : 'auras';
}
const NAMES = Object.fromEntries(L.map(i => [i.name, [i.tr.en, i.tr.pt]]));
Object.assign(NAMES, {
  'Bandanas': ['Bandanas', 'Bandanas'], 'Países': ['Countries', 'Países'], 'Sombreros': ['Hats', 'Chapeus'], 'Cascos': ['Helmets', 'Capacetes'], 'Coronas y aros': ['Crowns & halos', 'Coroas e aureolas'], 'Orejas y cuernos': ['Ears & horns', 'Orelhas e chifres'],
  'Alas': ['Wings', 'Asas'], 'Capas de paises': ['Country capes', 'Capas de paises'], 'Mascotas': ['Pets', 'Mascotes'], 'Todo': ['All', 'Tudo'],
  'Dragoncito': ['Baby dragon', 'Dragaozinho'], 'Fantasma amigo': ['Friendly ghost', 'Fantasma amigo'], 'Slime saltarin': ['Bouncy slime', 'Slime saltitante'], 'Muneco de nieve': ['Snowman', 'Boneco de neve'], 'Casco osito navideno': ['Christmas teddy helmet', 'Capacete ursinho natalino']
});
Object.assign(NAMES, require('./capesart').NAMES);

// Cosmeticos exclusivos: solo se pueden usar si se reclama un codigo que los incluya (o eres el owner).
const EXCLUSIVE = new Set(['capa-early-tester', 'alas-obsidiana', 'alas-prisma', 'alas-oro-blanco', 'capa-nebulosa', 'capa-estrellada', 'capa-prisma', 'corona-esmeralda', 'corona-rubi', 'corona-plata', 'halo-oscuro', 'alas-morpho', 'alas-mariposa-noche', 'alas-fuego-oscuro',
  'mascota-dragon', 'mascota-dragon-rojo', 'mascota-dragon-azul', 'mascota-fantasma-violeta']);
// Cascos que tapan la cara (quitan lo de la cara al ponerlos).
const isHelmet = id => /^(casco|vikingo|samurai|tricornio)/.test(String(id || ''));
function apply(ITEMS) {
  for (const n of L) { const it = ITEMS.find(x => x.id === n.id); if (it) { it.cubes = n.cubes; it.name = n.name; } else ITEMS.push({ id: n.id, slot: n.slot, name: n.name, cubes: n.cubes }); }
  for (const it of ITEMS) { it.cat = catOf(it); if (EXCLUSIVE.has(it.id)) it.excl = true; }
}
module.exports = { apply, CATS, catOf, NAMES, isHelmet };
