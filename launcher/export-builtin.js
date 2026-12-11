// Genera server/builtin.json con los cosmeticos y emotes de Bonth (el servidor los reparte a todos).
// Vuelve a ejecutarlo si cambias los cosmeticos o emotes incluidos:  node launcher/export-builtin.js
const fs = require('fs');
const path = require('path');
const C = require('./cosmetics');
const items = C.ITEMS.map(i => ({
  id: i.id, slot: i.slot, name: i.name, ...(i.excl ? { excl: true } : {}), particle: i.particle || null,
  cubes: (i.cubes || []).map(q => (q.poly ? { p: q.part, v: q.poly, c: q.pc.map(C.hexOf), ...(q.b ? { b: q.b } : {}), ...(q.wing ? { k: 2 } : {}) } : { p: q.part, f: q.from, t: q.to, c: C.hexOf(q.color), ...(q.spin ? { s: q.spin } : {}), ...(q.bob ? { b: q.bob } : {}), ...(q.m ? { m: q.m } : {}), ...(q.wing ? { k: 2 } : {}), ...(q.an ? { a: q.af, n: q.an, ...(q.ad ? { d: q.ad } : {}) } : {}), ...(q.img ? { x: q.img } : {}) }))
}));
const emotes = C.allEmotes().map(e => ({ id: e.id, name: e.name, dur: e.dur, loop: !!e.loop, parts: e.parts, ...(e.excl ? { excl: true } : {}) }));
fs.writeFileSync(path.join(__dirname, '..', 'server', 'builtin.json'), JSON.stringify({ items, emotes }));
console.log(`builtin.json: ${items.length} cosmeticos, ${emotes.length} emotes`);
