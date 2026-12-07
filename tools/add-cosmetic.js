#!/usr/bin/env node
// Agrega un cosmetico (modelo de Blockbench) a content/content.json y elige a que jugadores se les da.
//   node tools/add-cosmetic.js <modelo.bbmodel> <categoria> "<Nombre>" <jugadores>
//   categoria: hat | face | back | cape | gloves | shoes
//   jugadores: nombres de Minecraft separados por coma, o *  para todos
// Ejemplo:  node tools/add-cosmetic.js gorra.bbmodel hat "Gorra especial" Xanaxeado,OtroJugador
// Despues sube content/content.json a GitHub (commit + push): aparece solo en los launchers de esos jugadores.
const fs = require('fs');
const path = require('path');
const cosmetics = require('../launcher/cosmetics');
const [file, slot, name, players] = process.argv.slice(2);
if (!file || !slot || !name || !players || !cosmetics.SLOTS[slot] || slot === 'aura') {
  console.log('Uso: node tools/add-cosmetic.js <modelo.bbmodel> <hat|face|back|cape|gloves|shoes> "<Nombre>" <jugador1,jugador2|*>');
  process.exit(1);
}
const cubes = cosmetics.bbCubes(file).map(c => ({ part: c.part, from: c.from, to: c.to, color: c.color }));
if (!cubes.length) { console.log('El modelo no tiene cubos dentro de grupos llamados Head, Body, RightArm, LeftArm, RightLeg o LeftLeg.'); process.exit(1); }
const out = path.join(__dirname, '..', 'content', 'content.json');
const data = fs.existsSync(out) ? JSON.parse(fs.readFileSync(out, 'utf8')) : { news: [], cosmetics: [], emotes: [] };
data.cosmetics ||= [];
const id = name.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
const list = players.split(',').map(x => x.trim()).filter(Boolean);
const i = data.cosmetics.findIndex(c => c.id === id);
const entry = { id, slot, name, players: list, cubes };
if (i >= 0) data.cosmetics[i] = entry; else data.cosmetics.push(entry);
fs.writeFileSync(out, JSON.stringify(data, null, 2));
console.log(`Listo: "${name}" (${slot}) para ${list.join(', ')}. Ahora sube content/content.json a GitHub.`);
