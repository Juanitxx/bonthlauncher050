// Genera server/builtin.json con los cosmeticos y emotes de Bonth (el servidor los reparte a todos).
// Vuelve a ejecutarlo si cambias los cosmeticos o emotes incluidos:  node launcher/export-builtin.js
const fs = require('fs');
const path = require('path');
const C = require('./cosmetics');
const items = C.ITEMS.map(i => ({
  id: i.id, slot: i.slot, name: i.name, particle: i.particle || null,
  cubes: (i.cubes || []).map(q => ({ p: q.part, f: q.from, t: q.to, c: C.HEX[q.color] || C.HEX.gris }))
}));
const emotes = C.EMOTES.map(e => ({ id: e.id, name: e.name, dur: e.dur, loop: !!e.loop, parts: e.parts }));
fs.writeFileSync(path.join(__dirname, '..', 'server', 'builtin.json'), JSON.stringify({ items, emotes }));
console.log(`builtin.json: ${items.length} cosmeticos, ${emotes.length} emotes`);
