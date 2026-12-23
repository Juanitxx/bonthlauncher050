// Genera server/builtin.json con los cosmeticos y emotes de Bonth (el servidor los reparte a todos).
// Vuelve a ejecutarlo si cambias los cosmeticos o emotes incluidos:  node launcher/export-builtin.js
const fs = require('fs');
const path = require('path');
const C = require('./cosmetics');
const items = C.ITEMS.map(i => ({
  id: i.id, slot: i.slot, name: i.name, ...(i.excl ? { excl: true } : {}), particle: i.particle || null,
  cubes: (i.cubes || []).map(q => (q.poly ? { p: q.part, v: q.poly, c: q.pc.map(C.hexOf), ...(q.b ? { b: q.b } : {}), ...(q.wing ? { k: 2 } : {}), ...(q.an ? { a: q.af, n: q.an, ...(q.ad ? { d: q.ad } : {}) } : {}) } : { p: q.part, f: q.from, t: q.to, c: C.hexOf(q.color), ...(q.spin ? { s: q.spin } : {}), ...(q.bob ? { b: q.bob } : {}), ...(q.m ? { m: q.m } : {}), ...(q.wing ? { k: 2 } : {}), ...(q.an ? { a: q.af, n: q.an, ...(q.ad ? { d: q.ad } : {}) } : {}), ...(Array.isArray(q.win) ? { w: q.win } : {}), ...(q.img ? { x: q.img } : {}) }))
}));
const emotes = C.allEmotes().map(e => ({ id: e.id, name: e.name, dur: e.dur, loop: !!e.loop, parts: e.parts, ...(e.intro ? { intro: e.intro } : {}), ...(e.props ? { pal: e.pal, props: e.props } : {}), ...(e.variants ? { variants: e.variants } : {}), ...(e.rcube ? { rcube: 1 } : {}), ...(e.excl ? { excl: true } : {}) }));
fs.writeFileSync(path.join(__dirname, '..', 'server', 'builtin.json'), JSON.stringify({ items, emotes }));
console.log(`builtin.json: ${items.length} cosmeticos, ${emotes.length} emotes`);

// ---------- Tienda web (GitHub Pages, carpeta docs/) ----------
// Copia el visor 3D y los nombres traducidos, y deja en docs/catalog.json los cosmeticos que se pueden ver en la tienda.
try {
  const docs = path.join(__dirname, '..', 'docs');
  fs.mkdirSync(docs, { recursive: true });
  const store = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'server', 'store.json'), 'utf8'));
  const inStore = new Set([...Object.keys(store.items || {}), ...(store.bundles || []).flatMap(b => b.items || [])]);
  const webItems = C.ITEMS.filter(i => inStore.has(i.id) || i.tier !== 'secret').map(i => ({ ...i }));
  const emoIds = new Set([...Object.keys(store.emotes || {}), ...(store.bundles || []).flatMap(b => b.emotes || [])]);
  // tambien los emotes de Bonth+ (para mostrarlos en la pagina de Bonth+), con su bote/accesorio de vista previa
  for (const id of (store.plus && store.plus.exclusive) || []) emoIds.add(id);
  const webEmotes = C.allEmotes().filter(e => emoIds.has(e.id)).map(e => ({ id: e.id, name: e.name, dur: e.dur, loop: !!e.loop, parts: e.parts, ...(e.tr ? { tr: e.tr } : {}), ...(e.prop ? { prop: e.prop } : {}), ...(e.intro ? { intro: e.intro } : {}), ...(e.props ? { pal: e.pal, props: e.props } : {}), ...(e.variants ? { variants: e.variants } : {}), ...(e.rcube ? { rcube: 1 } : {}), ...(e.plus ? { plus: true } : {}) }));
  fs.writeFileSync(path.join(docs, 'catalog.json'), JSON.stringify({ items: webItems, emotes: webEmotes, slots: C.SLOTS }));
  for (const f of ['viewer3d.js', 'names.js', 'capes-data.js', 'logo.png', 'bonth-skin.png']) fs.copyFileSync(path.join(__dirname, 'ui', f), path.join(docs, f));
  // copia de los precios para la web (Cloudflare Pages la vuelve a copiar en cada push con su comando de build)
  fs.copyFileSync(path.join(__dirname, '..', 'server', 'store.json'), path.join(docs, 'store.json'));
  console.log(`docs/: tienda web con ${webItems.length} cosmeticos y ${webEmotes.length} emotes`);
} catch (e) { console.log('Aviso: no se pudo generar la tienda web: ' + e.message); }
