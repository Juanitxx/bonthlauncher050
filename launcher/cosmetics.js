// Cosmeticos y emotes de Bonth: genera un avatar para el mod Figura / NoFigura.
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const TEX = require('./textures.json');
const { EMOTES } = require('./ui/emotes-data.js');
const EM = require('./emote-meta');
for (const e of EMOTES) { e.cat = EM.catOf(e.id); if (EM.SOUND.includes(e.id)) e.sound = true; if (EM.EXCLUSIVE.has(e.id)) e.excl = true; }
// Emotes de Bonth+: bloqueados para los demas (el servidor se los da a los Bonth+ con store.json plus.exclusive)
const PLUS_EMOTES = new Set(['bote']);
for (const e of EMOTES) if (PLUS_EMOTES.has(e.id)) { e.excl = true; e.plus = true; }
const COLORS = Object.keys(TEX);
const SLOTS = { hat: 'Cabeza', face: 'Rostro', back: 'Espalda', cape: 'Capas', gloves: 'Guantes', shoes: 'Zapatos', aura: 'Compañeros' }; // aura: ahi va el Mini-Me (las auras de particulas ya no se venden)
const PIVOT = { Head: [0, 24, 0], Body: [0, 24, 0], RightArm: [5, 22, 0], LeftArm: [-5, 22, 0], RightLeg: [1.9, 12, 0], LeftLeg: [-1.9, 12, 0] };

const PARTS = Object.keys(PIVOT);
const customEmotes = [];
const KEEP_EMOTES = new Set(['tiritar', 'campanas', 'jojojo', 'regalo', 'muneco', 'villancico', 'patinaje', 'trineo', 'sesenta-siete', 'scooba', 'twerk', 'jamal']); // el resto se quito del catalogo (tambien si aun esta en el servidor)
// Los emotes viejos se quitaron del cliente entero (dic 2026). Solo quedan los nuevos de esta lista (el resto sigue fuera).
const ACTIVE_EMOTES = new Set(['bote', 'jamal', 'scooba']); // jamal = Brazil Dance, scooba = Scuba (300 monedas cada uno en la tienda)
const allEmotes = () => EMOTES.filter(e => ACTIVE_EMOTES.has(e.id));
function setCustomEmotes(list) { customEmotes.length = 0; customEmotes.push(...list); }

// Valida y limpia un emote importado (se escribe dentro de un script Lua, asi que nada de comillas ni caracteres raros).
function cleanEmote(raw, id) {
  if (!raw || typeof raw !== 'object' || !raw.parts || typeof raw.parts !== 'object') throw new Error('El emote no tiene "parts"');
  const num = v => { v = Number(v); return Number.isFinite(v) ? Math.max(-3600, Math.min(3600, v)) : 0; };
  const parts = {};
  for (const [k, tracks] of Object.entries(raw.parts)) {
    if (!PARTS.includes(k) || !Array.isArray(tracks)) continue;
    parts[k] = [0, 1, 2].map(i => { const t = Array.isArray(tracks[i]) ? tracks[i] : []; return [0, 1, 2, 3, 4].map(j => num(t[j])); });
  }
  if (!Object.keys(parts).length) throw new Error('El emote no mueve ninguna parte (Head, Body, RightArm, LeftArm, RightLeg, LeftLeg)');
  const name = String(raw.name || id).replace(/[^\p{L}\p{N} _-]/gu, '').slice(0, 24).trim() || 'Emote';
  const item = /^minecraft:[a-z_]{2,40}$/.test(raw.item) ? raw.item : 'minecraft:feather';
  return { id, name, item, dur: Math.max(0.5, Math.min(30, Number(raw.dur) || 3)), loop: !!raw.loop, parts, custom: true };
}

// Cubos de un modelo .bbmodel de Blockbench para la vista previa 3D (grupos que empiezan por Head, Body, RightArm...).
function bbCubes(file) {
  try {
    const m = JSON.parse(fs.readFileSync(file, 'utf8'));
    const els = new Map((m.elements || []).map(e => [e.uuid, e]));
    const out = [];
    const walk = (nodes, part) => {
      for (const n of nodes || []) {
        if (typeof n === 'string') { const e = els.get(n); if (e && Array.isArray(e.from) && Array.isArray(e.to) && part) out.push({ part, from: e.from, to: e.to, color: 'gris' }); }
        else walk(n.children, PARTS.find(p => String(n.name || '').startsWith(p)) || part);
      }
    };
    walk(m.outliner, null);
    return out;
  } catch { return []; }
}

const MUSH = [[[-3.0, 35.4, -4.04], [4.0, 36.4, -4], '#bf4e3d'],
    [[-4.0, 32.4, -4.04], [-3.0, 36.4, -4], '#973236'],
    [[3.0, 32.4, -4.04], [4.0, 35.4, -4], '#973236'],
    [[0.0, 33.4, -4.04], [3.0, 35.4, -4], '#ebc29d'],
    [[-1.0, 33.4, -4.04], [0.0, 35.4, -4], '#bf4e3d'],
    [[-3.0, 34.4, -4.04], [-1.0, 35.4, -4], '#ebc29d'],
    [[-2.0, 33.4, -4.04], [-1.0, 34.4, -4], '#bf4e3d'],
    [[-3.0, 32.4, -4.04], [-2.0, 34.4, -4], '#973236'],
    [[2.0, 32.4, -4.04], [3.0, 33.4, -4], '#bf4e3d'],
    [[1.0, 32.4, -4.04], [2.0, 33.4, -4], '#ebc29d'],
    [[0.0, 32.4, -4.04], [1.0, 33.4, -4], '#bf4e3d'],
    [[-2.0, 32.4, -4.04], [0.0, 33.4, -4], '#973236'],
    [[4, 35.4, -4.0], [4.04, 36.4, 4.0], '#bf4e3d'],
    [[4, 32.4, 3.0], [4.04, 35.4, 4.0], '#973236'],
    [[4, 34.4, 0.0], [4.04, 35.4, 3.0], '#bf4e3d'],
    [[4, 33.4, -1.0], [4.04, 35.4, 0.0], '#973236'],
    [[4, 33.4, -3.0], [4.04, 35.4, -1.0], '#ebc29d'],
    [[4, 32.4, -4.0], [4.04, 35.4, -3.0], '#973236'],
    [[4, 32.4, 1.0], [4.04, 34.4, 3.0], '#ebc29d'],
    [[4, 32.4, 0.0], [4.04, 34.4, 1.0], '#973236'],
    [[4, 32.4, -2.0], [4.04, 33.4, 0.0], '#bf4e3d'],
    [[4, 32.4, -3.0], [4.04, 33.4, -2.0], '#973236'],
    [[-4.0, 35.4, 4], [4.0, 36.4, 4.04], '#bf4e3d'],
    [[-4.0, 33.4, 4], [-3.0, 35.4, 4.04], '#973236'],
    [[-3.0, 34.4, 4], [-1.0, 35.4, 4.04], '#ebc29d'],
    [[-1.0, 34.4, 4], [2.0, 35.4, 4.04], '#bf4e3d'],
    [[2.0, 34.4, 4], [4.0, 35.4, 4.04], '#973236'],
    [[-3.0, 32.4, 4], [-2.0, 34.4, 4.04], '#bf4e3d'],
    [[-2.0, 33.4, 4], [-1.0, 34.4, 4.04], '#ebc29d'],
    [[-1.0, 32.4, 4], [0.0, 34.4, 4.04], '#973236'],
    [[0.0, 33.4, 4], [3.0, 34.4, 4.04], '#ebc29d'],
    [[3.0, 32.4, 4], [4.0, 34.4, 4.04], '#973236'],
    [[-4.0, 32.4, 4], [-3.0, 33.4, 4.04], '#bf4e3d'],
    [[-2.0, 32.4, 4], [-1.0, 33.4, 4.04], '#973236'],
    [[0.0, 32.4, 4], [1.0, 33.4, 4.04], '#ebc29d'],
    [[1.0, 32.4, 4], [3.0, 33.4, 4.04], '#bf4e3d'],
    [[-4.04, 32.4, -4.0], [-4, 36.4, -3.0], '#973236'],
    [[-4.04, 35.4, -3.0], [-4, 36.4, 4.0], '#bf4e3d'],
    [[-4.04, 34.4, -3.0], [-4, 35.4, -1.0], '#ebc29d'],
    [[-4.04, 34.4, -1.0], [-4, 35.4, 0.0], '#bf4e3d'],
    [[-4.04, 33.4, 0.0], [-4, 35.4, 3.0], '#ebc29d'],
    [[-4.04, 33.4, 3.0], [-4, 35.4, 4.0], '#bf4e3d'],
    [[-4.04, 33.4, -3.0], [-4, 34.4, -2.0], '#ebc29d'],
    [[-4.04, 33.4, -2.0], [-4, 34.4, -1.0], '#bf4e3d'],
    [[-4.04, 32.4, -1.0], [-4, 34.4, 0.0], '#973236'],
    [[-4.04, 32.4, -3.0], [-4, 33.4, -1.0], '#973236'],
    [[-4.04, 32.4, 0.0], [-4, 33.4, 1.0], '#bf4e3d'],
    [[-4.04, 32.4, 1.0], [-4, 33.4, 2.0], '#ebc29d'],
    [[-4.04, 32.4, 2.0], [-4, 33.4, 3.0], '#bf4e3d'],
    [[-4.04, 32.4, 3.0], [-4, 33.4, 4.0], '#973236'],
    [[-4.0, 36.4, 3.0], [4.0, 36.44, 4.0], '#bf4e3d'],
    [[2.0, 36.4, 2.0], [4.0, 36.44, 3.0], '#bf4e3d'],
    [[1.0, 36.4, 1.0], [2.0, 36.44, 3.0], '#973236'],
    [[-1.0, 36.4, -1.0], [1.0, 36.44, 3.0], '#bf4e3d'],
    [[-3.0, 36.4, 2.0], [-1.0, 36.44, 3.0], '#ebc29d'],
    [[-4.0, 36.4, -4.0], [-3.0, 36.44, 3.0], '#bf4e3d'],
    [[3.0, 36.4, -4.0], [4.0, 36.44, 2.0], '#bf4e3d'],
    [[2.0, 36.4, 0.0], [3.0, 36.44, 2.0], '#973236'],
    [[-2.0, 36.4, 1.0], [-1.0, 36.44, 2.0], '#ebc29d'],
    [[-3.0, 36.4, -1.0], [-2.0, 36.44, 2.0], '#bf4e3d'],
    [[1.0, 36.4, 0.0], [2.0, 36.44, 1.0], '#bf4e3d'],
    [[-2.0, 36.4, -1.0], [-1.0, 36.44, 1.0], '#bf4e3d'],
    [[1.0, 36.4, -1.0], [3.0, 36.44, 0.0], '#ebc29d'],
    [[2.0, 36.4, -3.0], [3.0, 36.44, -1.0], '#ebc29d'],
    [[1.0, 36.4, -2.0], [2.0, 36.44, -1.0], '#bf4e3d'],
    [[0.0, 36.4, -3.0], [1.0, 36.44, -1.0], '#ebc29d'],
    [[-1.0, 36.4, -2.0], [0.0, 36.44, -1.0], '#bf4e3d'],
    [[-3.0, 36.4, -2.0], [-1.0, 36.44, -1.0], '#973236'],
    [[1.0, 36.4, -3.0], [2.0, 36.44, -2.0], '#ebc29d'],
    [[-2.0, 36.4, -3.0], [0.0, 36.44, -2.0], '#973236'],
    [[-3.0, 36.4, -4.0], [-2.0, 36.44, -2.0], '#bf4e3d'],
    [[-2.0, 36.4, -4.0], [3.0, 36.44, -3.0], '#bf4e3d'],
    [[6.0, 29.4, -7.04], [7.0, 32.4, -7], '#973236'],
    [[4.0, 31.4, -7.04], [6.0, 32.4, -7], '#ebc29d'],
    [[-4.0, 31.4, -7.04], [4.0, 32.4, -7], '#bf4e3d'],
    [[-5.0, 29.4, -7.04], [-4.0, 32.4, -7], '#973236'],
    [[-7.0, 31.4, -7.04], [-5.0, 32.4, -7], '#ebc29d'],
    [[5.0, 30.4, -7.04], [6.0, 31.4, -7], '#bf4e3d'],
    [[4.0, 30.4, -7.04], [5.0, 31.4, -7], '#ebc29d'],
    [[2.0, 29.4, -7.04], [4.0, 31.4, -7], '#973236'],
    [[-3.0, 30.4, -7.04], [2.0, 31.4, -7], '#bf4e3d'],
    [[-4.0, 29.4, -7.04], [-3.0, 31.4, -7], '#973236'],
    [[-6.0, 30.4, -7.04], [-5.0, 31.4, -7], '#ebc29d'],
    [[-7.0, 30.4, -7.04], [-6.0, 31.4, -7], '#bf4e3d'],
    [[4.0, 29.4, -7.04], [6.0, 30.4, -7], '#973236'],
    [[-3.0, 29.4, -7.04], [2.0, 30.4, -7], '#973236'],
    [[-7.0, 29.4, -7.04], [-5.0, 30.4, -7], '#973236'],
    [[7, 31.4, 5.0], [7.04, 32.4, 7.0], '#ebc29d'],
    [[7, 31.4, 4.0], [7.04, 32.4, 5.0], '#bf4e3d'],
    [[7, 29.4, 3.0], [7.04, 32.4, 4.0], '#973236'],
    [[7, 31.4, -1.0], [7.04, 32.4, 3.0], '#bf4e3d'],
    [[7, 31.4, -4.0], [7.04, 32.4, -1.0], '#ebc29d'],
    [[7, 30.4, -6.0], [7.04, 32.4, -4.0], '#bf4e3d'],
    [[7, 29.4, -7.0], [7.04, 32.4, -6.0], '#973236'],
    [[7, 30.4, 5.0], [7.04, 31.4, 7.0], '#bf4e3d'],
    [[7, 30.4, 4.0], [7.04, 31.4, 5.0], '#ebc29d'],
    [[7, 30.4, 0.0], [7.04, 31.4, 3.0], '#bf4e3d'],
    [[7, 29.4, -1.0], [7.04, 31.4, 0.0], '#973236'],
    [[7, 30.4, -2.0], [7.04, 31.4, -1.0], '#bf4e3d'],
    [[7, 30.4, -3.0], [7.04, 31.4, -2.0], '#ebc29d'],
    [[7, 29.4, -4.0], [7.04, 31.4, -3.0], '#973236'],
    [[7, 29.4, 4.0], [7.04, 30.4, 7.0], '#973236'],
    [[7, 29.4, 0.0], [7.04, 30.4, 3.0], '#973236'],
    [[7, 29.4, -3.0], [7.04, 30.4, -1.0], '#973236'],
    [[7, 29.4, -6.0], [7.04, 30.4, -4.0], '#973236'],
    [[-7.0, 29.4, 7], [-5.0, 32.4, 7.04], '#973236'],
    [[-5.0, 31.4, 7], [-4.0, 32.4, 7.04], '#bf4e3d'],
    [[-4.0, 31.4, 7], [-1.0, 32.4, 7.04], '#ebc29d'],
    [[-1.0, 31.4, 7], [2.0, 32.4, 7.04], '#bf4e3d'],
    [[2.0, 29.4, 7], [3.0, 32.4, 7.04], '#973236'],
    [[3.0, 31.4, 7], [5.0, 32.4, 7.04], '#bf4e3d'],
    [[5.0, 31.4, 7], [7.0, 32.4, 7.04], '#ebc29d'],
    [[-5.0, 29.4, 7], [-4.0, 31.4, 7.04], '#973236'],
    [[-4.0, 30.4, 7], [-3.0, 31.4, 7.04], '#ebc29d'],
    [[-3.0, 30.4, 7], [1.0, 31.4, 7.04], '#bf4e3d'],
    [[1.0, 29.4, 7], [2.0, 31.4, 7.04], '#973236'],
    [[3.0, 29.4, 7], [4.0, 31.4, 7.04], '#973236'],
    [[4.0, 30.4, 7], [6.0, 31.4, 7.04], '#ebc29d'],
    [[6.0, 30.4, 7], [7.0, 31.4, 7.04], '#bf4e3d'],
    [[-4.0, 29.4, 7], [1.0, 30.4, 7.04], '#973236'],
    [[4.0, 29.4, 7], [7.0, 30.4, 7.04], '#973236'],
    [[-7.04, 31.4, -7.0], [-7, 32.4, -5.0], '#ebc29d'],
    [[-7.04, 29.4, -5.0], [-7, 32.4, -4.0], '#973236'],
    [[-7.04, 31.4, -4.0], [-7, 32.4, 1.0], '#bf4e3d'],
    [[-7.04, 31.4, 1.0], [-7, 32.4, 2.0], '#973236'],
    [[-7.04, 31.4, 2.0], [-7, 32.4, 6.0], '#bf4e3d'],
    [[-7.04, 29.4, 6.0], [-7, 32.4, 7.0], '#973236'],
    [[-7.04, 30.4, -7.0], [-7, 31.4, -6.0], '#bf4e3d'],
    [[-7.04, 30.4, -6.0], [-7, 31.4, -5.0], '#ebc29d'],
    [[-7.04, 30.4, -4.0], [-7, 31.4, 0.0], '#bf4e3d'],
    [[-7.04, 29.4, 0.0], [-7, 31.4, 1.0], '#973236'],
    [[-7.04, 30.4, 1.0], [-7, 31.4, 4.0], '#ebc29d'],
    [[-7.04, 30.4, 4.0], [-7, 31.4, 6.0], '#bf4e3d'],
    [[-7.04, 29.4, -7.0], [-7, 30.4, -5.0], '#973236'],
    [[-7.04, 29.4, -4.0], [-7, 30.4, 0.0], '#973236'],
    [[-7.04, 29.4, 1.0], [-7, 30.4, 2.0], '#ebc29d'],
    [[-7.04, 29.4, 2.0], [-7, 30.4, 4.0], '#bf4e3d'],
    [[-7.04, 29.4, 4.0], [-7, 30.4, 6.0], '#973236'],
    [[5.0, 32.4, 5.0], [7.0, 32.44, 7.0], '#ebc29d'],
    [[3.0, 32.4, 6.0], [5.0, 32.44, 7.0], '#bf4e3d'],
    [[2.0, 32.4, 4.0], [3.0, 32.44, 7.0], '#973236'],
    [[-1.0, 32.4, 5.0], [2.0, 32.44, 7.0], '#bf4e3d'],
    [[-4.0, 32.4, 6.0], [-1.0, 32.44, 7.0], '#ebc29d'],
    [[-5.0, 32.4, 5.0], [-4.0, 32.44, 7.0], '#bf4e3d'],
    [[-7.0, 32.4, 6.0], [-5.0, 32.44, 7.0], '#973236'],
    [[4.0, 32.4, 5.0], [5.0, 32.44, 6.0], '#ebc29d'],
    [[3.0, 32.4, 5.0], [4.0, 32.44, 6.0], '#bf4e3d'],
    [[-4.0, 32.4, 4.0], [-1.0, 32.44, 6.0], '#973236'],
    [[-7.0, 32.4, 3.0], [-5.0, 32.44, 6.0], '#bf4e3d'],
    [[6.0, 32.4, 4.0], [7.0, 32.44, 5.0], '#bf4e3d'],
    [[5.0, 32.4, 4.0], [6.0, 32.44, 5.0], '#ebc29d'],
    [[3.0, 32.4, 4.0], [5.0, 32.44, 5.0], '#973236'],
    [[-1.0, 32.4, 4.0], [2.0, 32.44, 5.0], '#973236'],
    [[-5.0, 32.4, -7.0], [-4.0, 32.44, 5.0], '#973236'],
    [[4.0, 32.4, 3.0], [7.0, 32.44, 4.0], '#973236'],
    [[5.0, 32.4, -2.0], [7.0, 32.44, 3.0], '#bf4e3d'],
    [[4.0, 32.4, -6.0], [5.0, 32.44, 3.0], '#973236'],
    [[-6.0, 32.4, 0.0], [-5.0, 32.44, 3.0], '#973236'],
    [[-7.0, 32.4, 2.0], [-6.0, 32.44, 3.0], '#bf4e3d'],
    [[-7.0, 32.4, 1.0], [-6.0, 32.44, 2.0], '#973236'],
    [[-7.0, 32.4, -4.0], [-6.0, 32.44, 1.0], '#bf4e3d'],
    [[-6.0, 32.4, -3.0], [-5.0, 32.44, 0.0], '#bf4e3d'],
    [[6.0, 32.4, -6.0], [7.0, 32.44, -2.0], '#bf4e3d'],
    [[5.0, 32.4, -4.0], [6.0, 32.44, -2.0], '#973236'],
    [[-6.0, 32.4, -5.0], [-5.0, 32.44, -3.0], '#973236'],
    [[5.0, 32.4, -6.0], [6.0, 32.44, -4.0], '#bf4e3d'],
    [[-4.0, 32.4, -5.0], [4.0, 32.44, -4.0], '#973236'],
    [[-7.0, 32.4, -5.0], [-6.0, 32.44, -4.0], '#973236'],
    [[1.0, 32.4, -7.0], [4.0, 32.44, -5.0], '#bf4e3d'],
    [[0.0, 32.4, -6.0], [1.0, 32.44, -5.0], '#973236'],
    [[-3.0, 32.4, -7.0], [0.0, 32.44, -5.0], '#bf4e3d'],
    [[-4.0, 32.4, -6.0], [-3.0, 32.44, -5.0], '#973236'],
    [[-6.0, 32.4, -6.0], [-5.0, 32.44, -5.0], '#bf4e3d'],
    [[-7.0, 32.4, -7.0], [-6.0, 32.44, -5.0], '#ebc29d'],
    [[6.0, 32.4, -7.0], [7.0, 32.44, -6.0], '#973236'],
    [[5.0, 32.4, -7.0], [6.0, 32.44, -6.0], '#ebc29d'],
    [[4.0, 32.4, -7.0], [5.0, 32.44, -6.0], '#bf4e3d'],
    [[0.0, 32.4, -7.0], [1.0, 32.44, -6.0], '#bf4e3d'],
    [[-4.0, 32.4, -7.0], [-3.0, 32.44, -6.0], '#bf4e3d'],
    [[-6.0, 32.4, -7.0], [-5.0, 32.44, -6.0], '#ebc29d'],
    [[-7.0, 29.36, -7.0], [7.0, 29.4, -6.0], '#973236'],
    [[6.0, 29.36, -6.0], [7.0, 29.4, 7.0], '#973236'],
    [[-6.0, 29.36, -6.0], [6.0, 29.4, -4.0], '#ebc29d'],
    [[-7.0, 29.36, -6.0], [-6.0, 29.4, 7.0], '#973236'],
    [[4.0, 29.36, -4.0], [6.0, 29.4, 6.0], '#ebc29d'],
    [[-6.0, 29.36, -4.0], [-4.0, 29.4, 6.0], '#ebc29d'],
    [[-4.0, 29.36, 4.0], [4.0, 29.4, 6.0], '#ebc29d'],
    [[-6.0, 29.36, 6.0], [6.0, 29.4, 7.0], '#973236']];
const cube = (part, from, to, color) => ({ part, from, to, color });
// Crea la caja y su espejo (x negativa) en otra parte.
const pair = (a, b, boxes) => boxes.flatMap(([f, t, c]) => [cube(a, f, t, c), cube(b, [-t[0], f[1], f[2]], [-f[0], t[1], t[2]], c)]);
const head = (...boxes) => boxes.map(([f, t, c]) => cube('Head', f, t, c));
const body = (...boxes) => boxes.map(([f, t, c]) => cube('Body', f, t, c));

const wings = (main, tip, scale = 1) => pair('Body', 'Body', [
  [[1, 17, 2.2], [8 * scale, 25, 3], main], [[8 * scale, 20, 2.2], [13 * scale, 28, 3], main], [[13 * scale, 25, 2.2], [16 * scale, 30, 3], tip]]);


// ---- Ayudas para capas con diseno: degradados, pixel art y dobladillos ----
const hx = (a, b, t) => { const p = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16)); const A = p(a), B = p(b); return '#' + A.map((v, i) => Math.round(v + (B[i] - v) * t).toString(16).padStart(2, '0')).join(''); };
// Franjas horizontales de color (de abajo hacia arriba) o verticales (de izquierda a derecha).
const gradV = (bot, top, n = 8, y0 = 8, y1 = 23.6) => Array.from({ length: n }, (_, i) => [[-5, y0 + (y1 - y0) * i / n, 3.05], [5, y0 + (y1 - y0) * (i + 1) / n, 3.8], hx(bot, top, i / (n - 1))]);
const gradH = (a, b, n = 10, y0 = 8, y1 = 23.6) => Array.from({ length: n }, (_, i) => [[-5 + i, y0, 3.05], [-4 + i, y1, 3.8], hx(a, b, i / (n - 1))]);
// Dibujo en cuadritos: cada letra es un color; los tramos iguales se juntan en una sola caja.
const pix = (rows, map, x0, yTop, z0 = 3.8, z1 = 3.95) => { const out = []; rows.forEach((r, j) => { let i = 0; while (i < r.length) { const ch = r[i]; let k = i; while (k < r.length && r[k] === ch) k++; if (ch !== '.' && map[ch]) out.push([[x0 + i, yTop - j - 1, z0], [x0 + k, yTop - j, z1], map[ch]]); i = k; } }); return out; };
const sides = c => [[[-5.35, 8, 3.0], [-4.7, 23.8, 3.9], c], [[4.7, 8, 3.0], [5.35, 23.8, 3.9], c]];
const collar = c => [[[-5.4, 22.2, 2.9], [5.4, 24.2, 4.0], c]];
const hem = (c, hs) => hs.map((h, i) => [[-5 + i, 8 - h, 3.05], [-4 + i, 8.4, 3.8], c]);
const cape = (...boxes) => body(...boxes);

const ITEMS = [
  // ---- Cabeza ----
  { id: 'copa', slot: 'hat', name: 'Sombrero de copa', cubes: head([[-6, 32, -6], [6, 33, 6], 'negro'], [[-4, 33, -4], [4, 41, 4], 'negro'], [[-4.2, 34, -4.2], [4.2, 36, 4.2], 'rojo']) },
  { id: 'corona', slot: 'hat', name: 'Corona', cubes: head([[-4.5, 32, -4.5], [4.5, 34, 4.5], 'oro'], ...[[-4.5, -4.5], [2.5, -4.5], [-4.5, 2.5], [2.5, 2.5], [-1, -4.5]].map(([x, z]) => [[x, 34, z], [x + 2, 37, z + 2], 'oro'])) },
  // Sombrero de hongo: la textura del modelo original convertida a cubos de color (un rectangulo por zona del mismo color).
  { id: 'hongo', slot: 'hat', name: 'Sombrero de hongo', cubes: head(...MUSH) },
  { id: 'navidad', slot: 'hat', name: 'Gorro navideno', cubes: head([[-4.6, 31.4, -4.6], [4.6, 33.6, 4.6], 'blanco'], [[-4, 33.6, -4], [4, 36, 4], 'rojo'], [[-3, 36, -3], [3, 38, 3], 'rojo'], [[-2, 38, -2], [2, 40, 2], 'rojo'], [[-1.4, 40, -1.4], [1.4, 42.6, 1.4], 'blanco']) },
  { id: 'gato', slot: 'hat', name: 'Orejas de gato', cubes: pair('Head', 'Head', [[[1.2, 32, -2], [4, 34, 0.5], 'negro'], [[1.8, 34, -1.5], [3.4, 35.4, 0], 'negro'], [[2, 32.2, -2.1], [3.4, 33.8, -1.9], 'rosa']]) },
  { id: 'conejo', slot: 'hat', name: 'Orejas de conejo', cubes: pair('Head', 'Head', [[[1, 32, -1], [3, 41, 1], 'blanco'], [[1.4, 33, -1.15], [2.6, 39.5, -0.95], 'rosa']]) },
  { id: 'cuernos', slot: 'hat', name: 'Cuernos', cubes: pair('Head', 'Head', [[[2, 32, -1], [3.6, 34, 0.6], 'rojo'], [[2.6, 34, -0.8], [4, 36.4, 0.4], 'rojo'], [[3.2, 36.4, -0.6], [4.2, 38, 0.2], 'blanco']]) },
  { id: 'halo', slot: 'hat', name: 'Halo', cubes: head([[-3, 35, -3.4], [3, 36, -2.4], 'oro'], [[-3, 35, 2.4], [3, 36, 3.4], 'oro'], [[-3.4, 35, -3], [-2.4, 36, 3], 'oro'], [[2.4, 35, -3], [3.4, 36, 3], 'oro']) },
  // ---- Rostro ----
  // ---- Espalda ----
  { id: 'alas-blancas', slot: 'back', name: 'Alas blancas', cubes: wings('blanco', 'blanco') },
  { id: 'alas-rojas', slot: 'back', name: 'Alas rojas', cubes: wings('rojo', 'negro') },
  { id: 'alas-demonio', slot: 'back', name: 'Alas de demonio', cubes: wings('morado', 'oscuro', 1.15) },
  { id: 'alas-mariposa', slot: 'back', name: 'Alas de mariposa', cubes: pair('Body', 'Body', [[[1, 20, 2.2], [9, 30, 3], 'cian'], [[9, 22, 2.2], [14, 29, 3], 'rosa'], [[1, 12, 2.2], [7, 20, 3], 'rosa'], [[7, 14, 2.2], [11, 19, 3], 'cian']]) },
  { id: 'bruja', slot: 'hat', name: 'Sombrero de bruja', cubes: head([[-5.5, 32, -5.5], [5.5, 33, 5.5], 'morado'], [[-3, 33, -3], [3, 37, 3], 'morado'], [[-1.6, 37, -1.6], [1.6, 41, 1.6], 'morado'], [[-3.1, 33.2, -3.1], [3.1, 34.4, 3.1], 'oro']) },
  { id: 'pirata', slot: 'hat', name: 'Sombrero pirata', cubes: head([[-5, 32, -3], [5, 33.2, 3], 'negro'], [[-3.5, 33.2, -3.5], [3.5, 36, 3.5], 'negro'], [[-5.5, 32, -3.2], [5.5, 34.6, -2.6], 'negro'], [[-1, 33.8, -3.7], [1, 35.4, -3.5], 'blanco'], [[-0.3, 34.2, -3.75], [0.3, 35, -3.55], 'negro']) },
  { id: 'flores', slot: 'hat', name: 'Corona de flores', cubes: head([[-4.4, 32, -4.4], [4.4, 32.8, 4.4], 'verde'], [[-3.6, 32.6, -4.6], [-2.2, 34, -4.2], 'rosa'], [[-0.7, 32.6, -4.6], [0.7, 34.2, -4.2], 'oro'], [[2.2, 32.6, -4.6], [3.6, 34, -4.2], 'blanco'], [[-4.6, 32.6, -0.7], [-4.2, 34, 0.7], 'rojo'], [[4.2, 32.6, -0.7], [4.6, 34, 0.7], 'rosa']) },
  { id: 'diamante', slot: 'hat', name: 'Diamante flotante', cubes: head([[-1.6, 35, -1.6], [1.6, 36.6, 1.6], 'cian'], [[-1, 36.6, -1], [1, 38, 1], 'cian'], [[-1, 33.6, -1], [1, 35, 1], 'cian'], [[-0.5, 34.8, -0.5], [0.5, 37, 0.5], 'blanco']) },
  { id: 'katana', slot: 'back', name: 'Katana', cubes: body([[-0.5, 6, 2.1], [0.5, 26, 2.9], 'gris'], [[-1.2, 20.6, 2.0], [1.2, 21.6, 3.0], 'oro'], [[-0.6, 17.6, 2.0], [0.6, 20.6, 3.0], 'rojo']) },
  { id: 'carcaj', slot: 'back', name: 'Carcaj', cubes: body([[-1.6, 12, 2.2], [1.6, 24, 4.6], 'marron'], [[-1.4, 24, 2.6], [-0.6, 27, 3.4], 'blanco'], [[0.6, 24, 3.4], [1.4, 27.4, 4.2], 'rojo'], [[-0.2, 24, 4.0], [0.4, 26.4, 4.5], 'oro']) },
  { id: 'alas-dragon', slot: 'back', name: 'Alas de dragon', cubes: wings('verde', 'oscuro', 1.3) },
  { id: 'alas-neon', slot: 'back', name: 'Alas neon', cubes: wings('cian', 'morado', 1.1) },
  { id: 'guantes-diamante', slot: 'gloves', name: 'Guantes de diamante', cubes: pair('RightArm', 'LeftArm', [[[3.6, 11.6, -2.4], [8.4, 14.2, 2.4], 'cian'], [[3.5, 14.2, -2.5], [8.5, 14.8, 2.5], 'blanco']]) },
  { id: 'botas-ciber', slot: 'shoes', name: 'Botas cyber', cubes: pair('RightLeg', 'LeftLeg', [[[0, 0, -2.4], [3.9, 3.2, 2.4], 'oscuro'], [[-0.1, 3.2, -2.5], [4, 3.9, 2.5], 'cian'], [[0, 0, -2.5], [3.9, 0.6, 2.5], 'morado']]) },
  { id: 'capa-galaxia', slot: 'cape', name: 'Capa galaxia', cubes: body([[-5, 8, 3.05], [5, 23.6, 3.8], 'oscuro'], [[-5.2, 22.4, 2.95], [5.2, 24, 3.9], 'cian'], [[-3.5, 14, 3.85], [-2.7, 14.8, 3.95], 'blanco'], [[2.2, 18, 3.85], [3, 18.8, 3.95], 'blanco'], [[-1, 20.5, 3.85], [-0.2, 21.3, 3.95], 'oro'], [[1, 11, 3.85], [1.8, 11.8, 3.95], 'rosa']) },
  { id: 'capa-arcoiris', slot: 'cape', name: 'Capa arcoiris', cubes: body([[-5, 8.0, 3.05], [5, 10.6, 3.8], 'rojo'], [[-5, 10.6, 3.05], [5, 13.2, 3.8], 'naranja'], [[-5, 13.2, 3.05], [5, 15.8, 3.8], 'oro'], [[-5, 15.8, 3.05], [5, 18.4, 3.8], 'verde'], [[-5, 18.4, 3.05], [5, 21.0, 3.8], 'azul'], [[-5, 21.0, 3.05], [5, 23.6, 3.8], 'morado'], [[-5.2, 22.4, 2.95], [5.2, 24, 3.9], 'blanco']) },

  { id: 'capa-dragon', slot: 'cape', name: 'Capa del dragon', cubes: cape(...gradV('#5a0909', '#e0261b'), ...sides('#f5b82e'), ...collar('#f5b82e'), ...hem('#3b0707', [1.4, 0.6, 1.8, 0.6, 1.4, 1.4, 0.6, 1.8, 0.6, 1.4]), ...pix(['a.....a', 'aa...aa', 'abaaaba', '.abbba.', '.bcbcb.', '..bbb..', '..b.b..'], { a: '#f5b82e', b: '#2a0505', c: '#ffffff' }, -3.5, 21)) },
  { id: 'capa-fenix', slot: 'cape', name: 'Capa del fenix', cubes: cape(...gradV('#e0261b', '#ffd04a', 8), ...hem('#f98228', [3, 1.5, 2.6, 1, 3.2, 3.2, 1, 2.6, 1.5, 3]), ...hem('#ffd04a', [1.6, 0.6, 1.2, 0.4, 1.6, 1.6, 0.4, 1.2, 0.6, 1.6]).map(([f, t, c]) => [[f[0], f[1], 3.8], [t[0], t[1], 3.9], c]), ...collar('#7a0c0c'), ...pix(['..a.a..', '.aaaaa.', 'aabbbaa', '.aabaa.', '..aaa..', '...a...'], { a: '#fff3b0', b: '#e0261b' }, -3.5, 20)) },
  { id: 'capa-creeper', slot: 'cape', name: 'Capa creeper', cubes: cape(...gradV('#1d7a3c', '#3ddc6a', 8), ...sides('#145a2b'), ...collar('#145a2b'), ...pix(['........', '.dd..dd.', '.dd..dd.', '...dd...', '..dddd..', '..dddd..', '..d..d..', '........'], { d: '#0b2e17' }, -4, 21)) },
  { id: 'capa-corazon', slot: 'cape', name: 'Capa corazon', cubes: cape(...gradV('#ec4899', '#f9a8d4', 7), ...hem('#ffffff', [1.2, 0.5, 1.2, 0.5, 1.2, 1.2, 0.5, 1.2, 0.5, 1.2]), ...sides('#ffffff'), ...pix(['.rr.rr.', 'rrrrrrr', 'rwwrrrr', 'rrrrrrr', '.rrrrr.', '..rrr..', '...r...'], { r: '#e0261b', w: '#ffd9e8' }, -3.5, 20)) },
  { id: 'capa-ajedrez', slot: 'cape', name: 'Capa de ajedrez', cubes: cape([[-5, 8, 3.05], [5, 23.6, 3.8], '#e5e7eb'], ...Array.from({ length: 5 }, (_, c) => Array.from({ length: 7 }, (_, r) => (c + r) % 2 ? null : [[-5 + c * 2, 8 + r * 2.2, 3.8], [-3 + c * 2, 10.2 + r * 2.2, 3.92], '#1f2937']).filter(Boolean)).flat(), ...sides('#e0261b'), ...collar('#e0261b')) },
  { id: 'capa-rey', slot: 'cape', name: 'Capa del rey', cubes: cape(...gradV('#3b1580', '#7c3aed', 7), ...collar('#f4f1ea'), ...[-4.6, -2.4, -0.2, 2, 4.2].map(x => [[x - 0.35, 22.5, 4.0], [x + 0.35, 23.6, 4.1], '#18181e']), ...sides('#f4f1ea'), ...[10, 14, 18].flatMap(y => [[[-5.2, y, 3.9], [-4.8, y + 0.9, 4.0], '#18181e'], [[4.8, y, 3.9], [5.2, y + 0.9, 4.0], '#18181e']]), ...pix(['a.a.a.a', 'aaaaaaa', 'abababa', 'aaaaaaa'], { a: '#f5b82e', b: '#e0261b' }, -3.5, 20)) },
  { id: 'capa-aurora', slot: 'cape', name: 'Capa aurora', cubes: cape(...gradH('#22d3ee', '#a855f7', 10), ...hem('#ffffff', [0.6, 1.4, 0.6, 1.4, 0.6, 0.6, 1.4, 0.6, 1.4, 0.6]), ...[[-3, 20], [2, 18], [-1, 13], [3, 11.5], [-4, 10]].map(([x, y]) => [[x, y, 3.8], [x + 0.9, y + 0.9, 3.95], '#ffffff']), ...collar('#0f172a')) },
  { id: 'capa-sol', slot: 'cape', name: 'Capa del sol', cubes: cape(...gradV('#0b1b4a', '#1d3f9a', 7), ...sides('#f5b82e'), ...collar('#f5b82e'), ...pix(['a..a..a', '.a.a.a.', '..aaa..', 'aaabaaa', '..aaa..', '.a.a.a.', 'a..a..a'], { a: '#f5b82e', b: '#ffd04a' }, -3.5, 21)) },
  // ---- Guantes ----
  // ---- Zapatos ----
  // ---- Auras (particulas) ----
  // ---- Mas cabeza ----
  { id: 'casco', slot: 'hat', name: 'Casco espacial', cubes: head([[-5, 27.4, -5], [5, 28.6, 5], 'gris'], [[-5, 28.6, -5], [5, 37, -4.2], 'gris'], [[-5, 28.6, 4.2], [5, 37, 5], 'gris'], [[-5, 28.6, -5], [-4.2, 37, 5], 'gris'], [[4.2, 28.6, -5], [5, 37, 5], 'gris'], [[-5, 36.2, -5], [5, 37, 5], 'gris'], [[-3, 33, -5.1], [3, 35.4, -4.9], 'cian']) },
  { id: 'vikingo', slot: 'hat', name: 'Casco vikingo', cubes: head([[-4.6, 31.4, -4.6], [4.6, 34.4, 4.6], 'gris'], [[-4.9, 32, -4.9], [4.9, 33, 4.9], 'marron'], ...pair('Head', 'Head', [[[4.6, 33, -1], [6, 35, 1], 'blanco'], [[5.4, 35, -0.8], [6.6, 37.4, 0.8], 'blanco']]).map(q => [q.from, q.to, q.color])) },
  // ---- Mas rostro ----
  // ---- Mas espalda ----
  { id: 'alas-angel', slot: 'back', name: 'Alas de angel', cubes: wings('blanco', 'oro', 1.1) },
  { id: 'jetpack', slot: 'back', name: 'Jetpack', cubes: body([[-3.4, 12, 2], [-0.4, 23, 5.4], 'gris'], [[0.4, 12, 2], [3.4, 23, 5.4], 'gris'], [[-3.2, 10.6, 2.2], [-0.6, 12, 5.2], 'naranja'], [[0.6, 10.6, 2.2], [3.2, 12, 5.2], 'naranja']) },
  { id: 'escudo', slot: 'back', name: 'Escudo a la espalda', cubes: body([[-4, 10, 2], [4, 22, 3], 'azul'], [[-3, 11, 3], [3, 21, 3.4], 'blanco'], [[-0.6, 11, 3.4], [0.6, 21, 3.6], 'rojo']) },
  { id: 'cola-demonio', slot: 'back', name: 'Cola de demonio', cubes: body([[-0.6, 9, 2], [0.6, 12, 4], 'rojo'], [[-0.6, 7.4, 3.8], [0.6, 10, 6.4], 'rojo'], [[-1.2, 6, 6], [1.2, 8.4, 7.6], 'oscuro']) },
  // ---- Mas guantes y zapatos ----
  { id: 'guantes-hielo', slot: 'gloves', name: 'Guantes de hielo', cubes: pair('RightArm', 'LeftArm', [[[3.6, 11.6, -2.4], [8.4, 16, 2.4], 'cian'], [[3.5, 15.2, -2.5], [8.5, 16, 2.5], 'blanco']]) },
  { id: 'botas-fuego', slot: 'shoes', name: 'Botas de fuego', cubes: pair('RightLeg', 'LeftLeg', [[[0.05, -0.3, -2.8], [4.4, 6, 2.4], 'rojo'], [[0.02, 5, -2.9], [4.5, 6.2, 2.5], 'naranja'], [[0.05, 6.2, -2.4], [4.4, 7.4, 2.4], 'oro']]) },
  // ---- Mas auras ----
];


// ---- Bandanas con banderas: aro alrededor de la frente y la bandera al frente (9x3 cuadritos) ----
const bandana = (rows, map, base, base2 = base) => {
  const dark = hx(base, '#000000', 0.35), tails = [[28.4, 27.0, 1.6, 0.2, 4.9], [27.0, 25.6, 1.9, 0.5, 5.0], [25.6, 24.4, 2.2, 0.9, 5.1]];
  return head(
    [[-4.75, 28.4, -4.75], [-4.5, 31.6, 4.7], base], [[4.5, 28.4, -4.75], [4.75, 31.6, 4.7], base], [[-4.7, 28.4, 4.5], [4.7, 31.6, 4.75], base],
    // Ribetes arriba y abajo (enmarcan la bandera) y nudo en dos capas con pliegue oscuro
    [[-4.85, 31.5, -4.85], [4.85, 31.9, 4.85], base2], [[-4.85, 28.15, -4.85], [4.85, 28.5, 4.85], base2],
    [[-1.5, 28.2, 4.7], [1.5, 30.6, 5.5], base2], [[-0.5, 28.8, 5.5], [0.5, 30.0, 5.7], dark],
    ...tails.flatMap(([y1, y0, w1, w0, z]) => [[[-w1, y0, z], [-w0, y1, z + 0.35], base2], [[w0, y0, z], [w1, y1, z + 0.35], base2]]),
    ...pix(rows, map, -4.5, 31.5, -4.78, -4.5));
};
const FL = {
  gt: ['Guatemala', ['bbbwwwbbb', 'bbbwgwbbb', 'bbbwwwbbb'], { b: '#4997d0', w: '#ffffff', g: '#2f8a3c' }, '#4997d0'],
  mx: ['Mexico', ['gggwwwrrr', 'gggwywrrr', 'gggwwwrrr'], { g: '#006847', w: '#ffffff', r: '#ce1126', y: '#8a5a2b' }, '#006847', '#ce1126'],
  ar: ['Argentina', ['lllllllll', 'wwwwywwww', 'lllllllll'], { l: '#74acdf', w: '#ffffff', y: '#f6b40e' }, '#74acdf'],
  es: ['Espana', ['rrrrrrrrr', 'yyyyyyyyy', 'rrrrrrrrr'], { r: '#aa151b', y: '#f1bf00' }, '#aa151b', '#f1bf00'],
  us: ['Estados Unidos', ['bbbbrrrrr', 'bbbbwwwww', 'bbbbrrrrr'], { b: '#3c3b6e', r: '#b22234', w: '#ffffff' }, '#3c3b6e', '#b22234'],
  br: ['Brasil', ['ggggygggg', 'gyyybyyyg', 'ggggygggg'], { g: '#009c3b', y: '#ffdf00', b: '#002776' }, '#009c3b', '#ffdf00'],
  co: ['Colombia', ['yyyyyyyyy', 'bbbbbbbbb', 'rrrrrrrrr'], { y: '#fcd116', b: '#003893', r: '#ce1126' }, '#003893', '#ce1126'],
  cl: ['Chile', ['bbbwwwwww', 'rrrrrrrrr', 'rrrrrrrrr'], { b: '#0039a6', w: '#ffffff', r: '#d52b1e' }, '#d52b1e', '#0039a6'],
  pe: ['Peru', ['rrrwwwrrr', 'rrrwwwrrr', 'rrrwwwrrr'], { r: '#d91023', w: '#ffffff' }, '#d91023'],
  jp: ['Japon', ['wwwwwwwww', 'wwwrrrwww', 'wwwwwwwww'], { w: '#ffffff', r: '#bc002d' }, '#ffffff', '#bc002d'],
  fr: ['Francia', ['bbbwwwrrr', 'bbbwwwrrr', 'bbbwwwrrr'], { b: '#0055a4', w: '#ffffff', r: '#ef4135' }, '#0055a4', '#ef4135'],
  it: ['Italia', ['gggwwwrrr', 'gggwwwrrr', 'gggwwwrrr'], { g: '#009246', w: '#ffffff', r: '#ce2b37' }, '#009246', '#ce2b37'],
  de: ['Alemania', ['kkkkkkkkk', 'rrrrrrrrr', 'yyyyyyyyy'], { k: '#111111', r: '#dd0000', y: '#ffce00' }, '#111111', '#dd0000'],
  ca: ['Canada', ['rrwwwwwrr', 'rrwwrwwrr', 'rrwwwwwrr'], { r: '#d52b1e', w: '#ffffff' }, '#d52b1e'],
  hn: ['Honduras', ['bbbbbbbbb', 'wwbwbwbww', 'bbbbbbbbb'], { b: '#0073cf', w: '#ffffff' }, '#0073cf'],
  cr: ['Costa Rica', ['bbbbbbbbb', 'wrrrrrrrw', 'bbbbbbbbb'], { b: '#002b7f', w: '#ffffff', r: '#ce1126' }, '#002b7f', '#ce1126'],
  ve: ['Venezuela', ['yyyyyyyyy', 'bbbwbwbbb', 'rrrrrrrrr'], { y: '#ffcc00', b: '#00247d', r: '#cf142b', w: '#ffffff' }, '#00247d', '#cf142b'],
  pt: ['Portugal', ['ggrrrrrrr', 'ggyyrrrrr', 'ggrrrrrrr'], { g: '#006600', r: '#ff0000', y: '#ffcc00' }, '#006600', '#ff0000'],
  ec: ['Ecuador', ['yyyyyyyyy', 'bbbbbbbbb', 'rrrrrrrrr'], { y: '#ffdd00', b: '#034ea2', r: '#ed1c24' }, '#034ea2', '#ffdd00'],
  uy: ['Uruguay', ['wywbbbbbb', 'wwwwwwwww', 'bbbbbbbbb'], { w: '#ffffff', b: '#0038a8', y: '#fcd116' }, '#0038a8', '#ffffff'],
  py: ['Paraguay', ['rrrrrrrrr', 'wwwwbwwww', 'bbbbbbbbb'], { r: '#d52b1e', w: '#ffffff', b: '#0038a8' }, '#d52b1e', '#0038a8'],
  pa: ['Panama', ['wwbwwrrrr', 'wwwwwrrrr', 'bbbbbwwww'], { w: '#ffffff', b: '#005293', r: '#d21034' }, '#005293', '#d21034'],
  sv: ['El Salvador', ['bbbbbbbbb', 'wwwwgwwww', 'bbbbbbbbb'], { b: '#0f47af', w: '#ffffff', g: '#2f8a3c' }, '#0f47af', '#ffffff'],
  ni: ['Nicaragua', ['bbbbbbbbb', 'wwwwgwwww', 'bbbbbbbbb'], { b: '#0067c6', w: '#ffffff', g: '#e0b400' }, '#0067c6', '#ffffff'],
  kr: ['Corea del Sur', ['wwwwwwwww', 'wwwrbwwww', 'wwwwwwwww'], { w: '#ffffff', r: '#cd2e3a', b: '#0047a0' }, '#ffffff', '#cd2e3a'],
  cn: ['China', ['ryyrrrrrr', 'rryrrrrrr', 'rrrrrrrrr'], { r: '#de2910', y: '#ffde00' }, '#de2910', '#ffde00'],
  ie: ['Irlanda', ['gggwwwooo', 'gggwwwooo', 'gggwwwooo'], { g: '#169b62', w: '#ffffff', o: '#ff883e' }, '#169b62', '#ff883e'],
  cu: ['Cuba', ['bbbbbbbbb', 'rrwwwwwww', 'bbbbbbbbb'], { b: '#002a8f', r: '#cf142b', w: '#ffffff' }, '#002a8f', '#cf142b'],
  do: ['Republica Dominicana', ['bbbwwwrrr', 'rrrwwwbbb', 'rrrwwwbbb'], { b: '#002d62', w: '#ffffff', r: '#ce1126' }, '#002d62', '#ce1126'],
  pr: ['Puerto Rico', ['rrrrrrrrr', 'bbbwwwwww', 'rrrrrrrrr'], { r: '#ed0000', b: '#0050f0', w: '#ffffff' }, '#0050f0', '#ed0000'],
  uk: ['Reino Unido', ['bwbrrrbwb', 'rrrrrrrrr', 'bwbrrrbwb'], { b: '#012169', w: '#ffffff', r: '#c8102e' }, '#012169', '#c8102e']
};
const BANDANAS = Object.entries(FL).map(([k, [n, rows, map, b1, b2]]) => ({ id: 'bandana-' + k, slot: 'hat', name: 'Bandana de ' + n, cubes: bandana(rows, map, b1, b2) }));

// ---- Capas de paises: la bandera ocupa toda la capa, con cuello y bordes del color del pais ----
const flagCape = (rows, map, b1, b2 = b1) => cape(...rows.flatMap((r, j) => {
  const out = [], h = 15.6 / rows.length, yTop = 23.6 - j * h, w = 10 / r.length; let i = 0;
  while (i < r.length) { const ch = r[i]; let k = i; while (k < r.length && r[k] === ch) k++; out.push([[-5 + i * w, yTop - h, 3.05], [-5 + k * w, yTop, 3.8], map[ch]]); i = k; }
  return out;
}), ...sides(b2), ...collar(b1));
const FLAGS = require('./flags');
const FLAGCAPES = Object.entries(FL).map(([k, [n, rows, map, b1, b2]]) => ({ id: 'capa-pais-' + k, slot: 'cape', name: 'Capa de ' + n, cubes: FLAGS.has(k) ? body(...FLAGS.capeBoxes(k)) : flagCape(rows, map, b1, b2) }));

// ---- Navidad ----
const SANTA = cape(...gradV('#7a0c12', '#e0261b', 7), ...sides('#ffffff'), ...collar('#ffffff'), [[-5.2, 8, 3.05], [5.2, 9.6, 3.95], '#ffffff'],
  [[-5, 14.6, 3.85], [5, 16.2, 3.97], '#17171d'], [[-1.2, 14.4, 3.97], [1.2, 16.4, 4.1], '#f5b82e'], [[-0.5, 14.9, 4.1], [0.5, 15.9, 4.15], '#17171d'],
  ...[[-3.5, 18.5], [2.5, 20], [-1.5, 11.5], [3, 12]].map(([x, y]) => [[x, y, 3.85], [x + 0.8, y + 0.8, 3.95], '#ffffff']));
const XTREE = cape(...gradV('#0c4a2a', '#1f9d55', 7), ...sides('#f5b82e'), ...collar('#e0261b'),
  ...pix(['...y...', '..ggg..', '.gggrg.', '..ggg..', '.ggbgg.', 'gggggrg', '...t...'], { y: '#ffd04a', g: '#0a3a1e', r: '#e0261b', b: '#4aa3ff', t: '#6b3f1d' }, -3.5, 21),
  ...[[-4.4, 11], [3.4, 10], [3.6, 18.5], [-4.4, 17]].map(([x, y]) => [[x, y, 3.85], [x + 0.9, y + 0.9, 3.95], '#ffffff']));
const FROST = cape(...gradV('#7dd3fc', '#e0f2fe', 8), ...sides('#ffffff'), ...collar('#ffffff'), ...hem('#ffffff', [1.8, 0.6, 1.4, 0.6, 1.8, 1.8, 0.6, 1.4, 0.6, 1.8]),
  ...pix(['..w..', '.www.', 'wwwww', '.www.', '..w..'], { w: '#ffffff' }, -2.5, 21), ...pix(['.w.', 'www', '.w.'], { w: '#ffffff' }, -4.5, 15), ...pix(['.w.', 'www', '.w.'], { w: '#ffffff' }, 2.5, 13));
const mittens = (a, b) => pair('RightArm', 'LeftArm', [[[3.6, 11.6, -2.4], [8.4, 14.6, 2.4], a], [[3.5, 14.6, -2.5], [8.5, 16.2, 2.5], '#ffffff'], [[3.55, 12.4, -2.45], [8.45, 13.2, 2.45], b]]);

// ---- Coleccion grande: rostro, cabeza, espalda, guantes, zapatos, capas y auras ----
const hp = boxes => head(...pair('Head', 'Head', boxes).map(c => [c.from, c.to, c.color]));
const hand = (...boxes) => pair('RightArm', 'LeftArm', boxes);
const foot = (...boxes) => pair('RightLeg', 'LeftLeg', boxes);
const fist = (main, cuff, trim) => hand([[3.5, 11.3, -2.7], [8.5, 15.2, 2.7], main], [[3.4, 15, -2.8], [8.6, 16.4, 2.8], cuff], [[3.5, 12.2, -2.8], [8.5, 12.8, 2.8], trim]);
const boot = (main, sole, top, trim) => foot([[0, 0, -2.6], [3.9, 4.2, 2.5], main], [[-0.05, -0.4, -2.75], [3.95, 0.7, 2.6], sole], [[-0.1, 4.2, -2.65], [4, 5.4, 2.6], top], [[0.3, 2.2, -2.75], [3.6, 2.8, -2.6], trim]);
const wingsOf = (a, b, sc = 1.1) => ({ cubes: wings(a, b, sc) });

const ITEMS3 = [
  // ---- Rostro ----
  { id: 'gafas-sol', slot: 'face', name: 'Gafas de sol', cubes: head([[-3.9, 27.5, -4.7], [-0.35, 29.5, -4.1], '#0d0d12'], [[0.35, 27.5, -4.7], [3.9, 29.5, -4.1], '#0d0d12'], [[-0.4, 28.7, -4.7], [0.4, 29.2, -4.1], '#0d0d12'], [[-4.2, 28.6, -4.5], [-3.9, 29.2, 3.6], '#0d0d12'], [[3.9, 28.6, -4.5], [4.2, 29.2, 3.6], '#0d0d12'], [[-3.5, 28.7, -4.8], [-2.5, 29.3, -4.7], '#6b7280'], [[0.9, 28.7, -4.8], [1.9, 29.3, -4.7], '#6b7280']) },
  { id: 'gafas-oro', slot: 'face', name: 'Gafas redondas doradas', cubes: head(...[-1, 1].flatMap(sg => { const x0 = sg < 0 ? -3.9 : 0.7, x1 = x0 + 3.2; return [[[x0, 29.3, -4.75], [x1, 29.7, -4.2], 'oro'], [[x0, 27.4, -4.75], [x1, 27.8, -4.2], 'oro'], [[x0, 27.4, -4.75], [x0 + 0.4, 29.7, -4.2], 'oro'], [[x1 - 0.4, 27.4, -4.75], [x1, 29.7, -4.2], 'oro']]; }), [[-0.7, 28.5, -4.75], [0.7, 28.9, -4.2], 'oro'], [[-4.2, 28.6, -4.5], [-3.9, 29, 3.6], 'oro'], [[3.9, 28.6, -4.5], [4.2, 29, 3.6], 'oro']) },
  { id: 'antifaz', slot: 'face', name: 'Antifaz de heroe', cubes: head([[-4.2, 29.2, -4.5], [4.2, 29.9, -4.1], '#17171d'], [[-4.2, 27.4, -4.5], [4.2, 27.9, -4.1], '#17171d'], [[-0.9, 27.9, -4.5], [0.9, 29.2, -4.1], '#17171d'], [[-4.2, 27.9, -4.5], [-3.5, 29.2, -4.1], '#17171d'], [[3.5, 27.9, -4.5], [4.2, 29.2, -4.1], '#17171d'], [[-4.2, 29.9, -4.55], [4.2, 30.2, -4.1], '#e0261b']) },
  { id: 'bigote', slot: 'face', name: 'Bigote', cubes: head([[-2.6, 25.4, -4.5], [2.6, 26.2, -4.1], '#4a2e17'], [[-3.4, 24.8, -4.4], [-2.4, 25.8, -4.1], '#4a2e17'], [[2.4, 24.8, -4.4], [3.4, 25.8, -4.1], '#4a2e17'], [[-0.6, 25.8, -4.55], [0.6, 26.6, -4.1], '#35200f']) },
  { id: 'barba', slot: 'face', name: 'Barba', cubes: head([[-3.9, 24, -4.6], [3.9, 26.2, -4.1], '#3b2410'], [[-3, 22.6, -4.4], [3, 24, -3.4], '#3b2410'], [[-2, 21.6, -4], [2, 22.6, -3], '#2c1a0a'], [[-1.4, 24.6, -4.65], [1.4, 25.2, -4.55], '#ffffff']) },
  { id: 'parche', slot: 'face', name: 'Parche pirata', cubes: head([[0.5, 27.5, -4.6], [3.5, 29.7, -4.1], '#111114'], [[-4.2, 29.5, -4.4], [4.2, 30.1, -4.1], '#111114'], [[3.5, 29.5, -4.4], [4.2, 30.1, 3.6], '#111114'], [[1.2, 28.2, -4.65], [2.8, 29, -4.6], '#3a3a44']) },
  { id: 'nariz-payaso', slot: 'face', name: 'Nariz de payaso', cubes: head([[-1.3, 25.4, -5.3], [1.3, 27.6, -4.1], '#e0261b'], [[-0.8, 26.8, -5.35], [-0.1, 27.3, -5.2], '#ffb3ab']) },
  { id: 'visor', slot: 'face', name: 'Visor cyber', cubes: head([[-4.3, 27.4, -4.8], [4.3, 29.4, -4.2], '#0b1220'], [[-4, 27.8, -4.9], [4, 29, -4.8], '#22d3ee'], [[-3.6, 28.4, -4.95], [-0.6, 28.7, -4.9], '#e0f7ff'], [[-4.5, 27.6, -4.6], [-4.3, 29.2, 3.6], '#0b1220'], [[4.3, 27.6, -4.6], [4.5, 29.2, 3.6], '#0b1220']) },
  { id: 'colmillos', slot: 'face', name: 'Colmillos de vampiro', cubes: head([[-1.8, 24.4, -4.5], [-0.9, 25.8, -4.1], '#ffffff'], [[0.9, 24.4, -4.5], [1.8, 25.8, -4.1], '#ffffff'], [[-1.8, 24.4, -4.6], [-1.5, 24.9, -4.5], '#e0261b']) },
  { id: 'cicatriz', slot: 'face', name: 'Cicatriz', cubes: head([[1.8, 26.6, -4.4], [2.6, 30.6, -4.05], '#8a2323'], [[1.4, 27.8, -4.5], [3, 28.3, -4.4], '#f3c4c4'], [[1.4, 29, -4.5], [3, 29.5, -4.4], '#f3c4c4']) },
  { id: 'mejillas', slot: 'face', name: 'Mejillas rosadas', cubes: head([[-3.8, 25.6, -4.15], [-2.2, 26.8, -4.05], '#f9a8d4'], [[2.2, 25.6, -4.15], [3.8, 26.8, -4.05], '#f9a8d4'], [[-3.3, 26.2, -4.2], [-2.7, 26.4, -4.15], '#ffffff'], [[2.7, 26.2, -4.2], [3.3, 26.4, -4.15], '#ffffff']) },
  // ---- Cabeza ----
  { id: 'gorro-santa', slot: 'hat', name: 'Gorro de Papa Noel', cubes: head([[-4.7, 32, -4.7], [4.7, 33.3, 4.7], '#ffffff'], [[-4.1, 33.3, -4.1], [4.1, 35.2, 4.1], '#e0261b'], [[-3.2, 35.2, -3.2], [3.2, 36.8, 3.2], '#e0261b'], [[-2.2, 36.8, -2.2], [2.2, 38.2, 2.2], '#e0261b'], [[0, 38, -1.4], [3.6, 39.4, 1.4], '#e0261b'], [[2.8, 37.6, -1.6], [5.2, 40, 1.6], '#ffffff']) },
  { id: 'aureola', slot: 'hat', name: 'Aureola', cubes: head([[-3.6, 37.4, -3.6], [3.6, 38, -2.8], '#ffe27a'], [[-3.6, 37.4, 2.8], [3.6, 38, 3.6], '#ffe27a'], [[-3.6, 37.4, -2.8], [-2.8, 38, 2.8], '#ffe27a'], [[2.8, 37.4, -2.8], [3.6, 38, 2.8], '#ffe27a'], [[-3.6, 38, -3.6], [3.6, 38.2, -3.3], '#fff6c8']) },
  { id: 'gorra-roja', slot: 'hat', name: 'Gorra roja', cubes: head([[-4.6, 32, -4.6], [4.6, 35, 4.6], '#e0261b'], [[-4.4, 35, -4.4], [4.4, 35.5, 4.4], '#b3121a'], [[-4.6, 32, -8], [4.6, 32.8, -4.6], '#b3121a'], [[-1.2, 33.6, -4.7], [1.2, 34.4, -4.6], '#ffffff']) },
  { id: 'gorra-azul', slot: 'hat', name: 'Gorra azul', cubes: head([[-4.6, 32, -4.6], [4.6, 35, 4.6], '#2563eb'], [[-4.4, 35, -4.4], [4.4, 35.5, 4.4], '#1d4ed8'], [[-4.6, 32, -8], [4.6, 32.8, -4.6], '#1d4ed8'], [[-1.2, 33.6, -4.7], [1.2, 34.4, -4.6], '#ffffff']) },
  { id: 'gorro-lana', slot: 'hat', name: 'Gorro de lana', cubes: head([[-4.7, 31.6, -4.7], [4.7, 35.4, 4.7], '#3b82f6'], [[-4.8, 31.6, -4.8], [4.8, 32.8, 4.8], '#ffffff'], [[-4.75, 33.6, -4.75], [4.75, 34.2, 4.75], '#ffffff'], [[-1.4, 35.4, -1.4], [1.4, 37.6, 1.4], '#ffffff']) },
  { id: 'auriculares', slot: 'hat', name: 'Auriculares gamer', cubes: head([[-5, 32.2, -0.8], [5, 33.2, 0.8], '#18181e'], [[-5.1, 29.8, -0.8], [-4.3, 32.4, 0.8], '#18181e'], [[4.3, 29.8, -0.8], [5.1, 32.4, 0.8], '#18181e'], [[-6, 26.6, -2], [-4.3, 30.2, 2], '#27272f'], [[4.3, 26.6, -2], [6, 30.2, 2], '#27272f'], [[-6.1, 27.6, -1.2], [-5.9, 29.2, 1.2], '#e0261b'], [[5.9, 27.6, -1.2], [6.1, 29.2, 1.2], '#e0261b']) },
  { id: 'cuernos-diablo', slot: 'hat', name: 'Cuernos de diablo', cubes: hp([[[1.8, 32, -1], [3.4, 34.6, 0.6], '#e0261b'], [[2.4, 34.6, -0.6], [3.6, 36.4, 0.2], '#b3121a'], [[3, 36.4, -0.3], [3.8, 37.6, 0], '#7a0c12']]) },
  { id: 'casco-minero', slot: 'hat', name: 'Casco de minero', cubes: head([[-4.6, 31.8, -4.6], [4.6, 35, 4.6], '#f5b82e'], [[-5, 31.8, -5], [5, 32.6, 5], '#d99a12'], [[-1.4, 33, -5.2], [1.4, 34.6, -4.6], '#18181e'], [[-0.9, 33.4, -5.3], [0.9, 34.2, -5.2], '#fff6c8'], [[-0.6, 35, -3], [0.6, 35.6, 3], '#d99a12']) },
  { id: 'sombrero-mago', slot: 'hat', name: 'Sombrero de mago', cubes: head([[-6.4, 32, -6.4], [6.4, 32.8, 6.4], '#4c1d95'], [[-4.4, 32.8, -4.4], [4.4, 35, 4.4], '#6d28d9'], [[-3.4, 35, -3.4], [3.4, 37.4, 3.4], '#6d28d9'], [[-2.4, 37.4, -2.4], [2.4, 39.6, 2.4], '#6d28d9'], [[-1.4, 39.6, -1.4], [1.4, 41.6, 1.4], '#6d28d9'], [[0, 41.4, -1], [2.8, 42.8, 1], '#6d28d9'], [[-4.5, 33.2, -4.5], [4.5, 33.9, 4.5], '#f5b82e'], [[-0.6, 34, -4.5], [0.6, 35.2, -4.4], '#fde68a'], [[1.2, 36, -3.45], [2.2, 37, -3.4], '#fde68a']) },
  { id: 'tiara', slot: 'hat', name: 'Tiara', cubes: head([[-4.4, 32, -4.5], [4.4, 33, -3.9], '#f5b82e'], [[-1.4, 33, -4.5], [1.4, 35.4, -3.9], '#f5b82e'], [[-3.4, 33, -4.5], [-2.2, 34.2, -3.9], '#f5b82e'], [[2.2, 33, -4.5], [3.4, 34.2, -3.9], '#f5b82e'], [[-0.6, 33.6, -4.6], [0.6, 34.8, -4.5], '#ef4444'], [[-3, 33.2, -4.6], [-2.6, 33.8, -4.5], '#38bdf8'], [[2.6, 33.2, -4.6], [3, 33.8, -4.5], '#38bdf8']) },
  { id: 'chef', slot: 'hat', name: 'Gorro de chef', cubes: head([[-4.2, 32, -4.2], [4.2, 33.6, 4.2], '#f1f5f9'], [[-4.8, 33.6, -4.8], [4.8, 38, 4.8], '#ffffff'], [[-5, 36, -5], [5, 39, 5], '#ffffff'], [[-4.4, 33.6, -4.85], [4.4, 34.2, -4.8], '#e2e8f0']) },
  { id: 'tricornio', slot: 'hat', name: 'Tricornio pirata', cubes: head([[-5, 32, -5], [5, 33.2, 5], '#17171d'], [[-6, 33.2, -2], [6, 34.6, 2], '#17171d'], [[-4.4, 33.2, -4.4], [4.4, 35.6, 4.4], '#26262e'], [[-5, 32, -5.2], [5, 33.2, -5], '#f5b82e'], [[-1, 34.2, -5], [1, 35.4, -4.4], '#f1f5f9'], [[-0.4, 34.6, -5.1], [0.4, 35, -5], '#17171d']) },
  { id: 'cinta-ninja', slot: 'hat', name: 'Cinta ninja', cubes: head([[-4.75, 29.4, -4.75], [4.75, 31, 4.75], '#e0261b'], [[-1.2, 29.6, -4.78], [1.2, 30.8, -4.76], '#f5b82e'], [[-1.4, 27.6, 4.7], [-0.2, 30, 5.4], '#e0261b'], [[0.2, 26.6, 4.9], [1.4, 29.6, 5.6], '#e0261b'], [[0.6, 24.8, 5.1], [1.6, 26.8, 5.7], '#b3121a']) },
  { id: 'orejas-oso', slot: 'hat', name: 'Orejas de oso', cubes: hp([[[1.6, 32, -1.4], [4.2, 34.6, 1.2], '#8a5a2b'], [[2.2, 32.8, -1.5], [3.6, 34, -1.3], '#d6a56a']]) },
  { id: 'corona-flores', slot: 'hat', name: 'Corona de flores', cubes: head([[-4.6, 32, -4.6], [4.6, 32.7, 4.6], '#2e8b3d'], ...[[-3.6, -4.8, '#f472b6'], [-1.2, -4.9, '#ffffff'], [1.4, -4.8, '#fde047'], [3.6, -4.2, '#c084fc']].map(([x, z, c]) => [[x - 0.8, 32.2, z - 0.4], [x + 0.8, 33.6, z + 0.6], c]), ...[[-4.8, -2, '#fde047'], [-4.8, 2, '#f472b6'], [4.8, 0, '#ffffff'], [0, 4.8, '#c084fc']].map(([x, z, c]) => [[x - 0.7, 32.2, z - 0.7], [x + 0.7, 33.4, z + 0.7], c])) },
  { id: 'sombrero-paja', slot: 'hat', name: 'Sombrero de paja', cubes: head([[-7, 32, -7], [7, 32.7, 7], '#e8c668'], [[-4.4, 32.7, -4.4], [4.4, 35.4, 4.4], '#f0d484'], [[-4.5, 33.1, -4.5], [4.5, 33.9, 4.5], '#e0261b'], [[-6.6, 32.7, -6.6], [6.6, 32.9, -6.2], '#c9a548']) },
  // ---- Espalda ----
  { id: 'mochila', slot: 'back', name: 'Mochila', cubes: body([[-3.6, 10, 2.2], [3.6, 21, 6], '#3b82f6'], [[-2.6, 10.6, 6], [2.6, 15, 6.8], '#1d4ed8'], [[-3.7, 19.6, 2.1], [3.7, 20.6, 6.1], '#1d4ed8'], [[-3.2, 12, -2.4], [-2, 22.4, -2.05], '#1d4ed8'], [[2, 12, -2.4], [3.2, 22.4, -2.05], '#1d4ed8'], [[-0.5, 16.6, 6], [0.5, 17.8, 6.5], '#f5b82e']) },
  { id: 'katana-cruzada', slot: 'back', name: 'Katana cruzada', cubes: body(...Array.from({ length: 8 }, (_, i) => [[-5.6 + i * 1.5, 11 + i * 2.4, 2.4], [-4.4 + i * 1.5, 13.6 + i * 2.4, 3.2], '#cbd5e1']), [[-6.4, 9.4, 2.3], [-4.8, 12, 3.3], '#7f1d1d'], [[-6.6, 12, 2.2], [-4.2, 12.8, 3.4], '#f5b82e']) },
  { id: 'alas-sombra', slot: 'back', name: 'Alas de sombra', cubes: wings('#2a0505', '#e0261b', 1.2) },
  { id: 'alas-hielo', slot: 'back', name: 'Alas de hielo', cubes: wings('#bfe9ff', '#ffffff', 1.2) },
  { id: 'alas-fenix', slot: 'back', name: 'Alas de fenix', cubes: wings('#f98228', '#ffd04a', 1.25) },
  { id: 'alas-hada', slot: 'back', name: 'Alas de hada', cubes: wings('#ec4899', '#22d3ee', 1.1) },
  { id: 'alas-dragon-jade', slot: 'back', name: 'Alas de dragon de jade', cubes: wings('#14532d', '#4ade80', 1.3) },
  { id: 'saco-regalos', slot: 'back', name: 'Saco de regalos', cubes: body([[-4, 9, 2.2], [4, 19, 6.4], '#9a1b1b'], [[-3, 19, 2.8], [3, 21, 5.8], '#9a1b1b'], [[-3.2, 20, 2.6], [3.2, 20.8, 6], '#f5b82e'], [[-3.4, 12, 6.4], [-1.2, 14.4, 6.9], '#22c55e'], [[1, 14, 6.4], [3.4, 16.4, 6.9], '#38bdf8'], [[-1, 10.4, 6.4], [1.2, 12.4, 6.9], '#f472b6']) },
  { id: 'guitarra', slot: 'back', name: 'Guitarra', cubes: body([[-3.4, 9, 2.2], [3.4, 15.6, 3.4], '#b45309'], [[-2.4, 15.6, 2.2], [2.4, 18.6, 3.4], '#b45309'], [[-1, 18.6, 2.4], [1, 29, 3.2], '#5b3a1a'], [[-0.9, 29, 2.3], [0.9, 31.4, 3.3], '#18181e'], [[-1.2, 11.6, 3.4], [1.2, 13.6, 3.6], '#18181e'], [[-4, 15, -2.3], [4, 16, -2.1], '#e0261b']) },
  { id: 'tanque-buceo', slot: 'back', name: 'Tanque de buceo', cubes: body([[-2.2, 9, 2.2], [2.2, 22, 5.6], '#f5b82e'], [[-2.3, 20.6, 2.1], [2.3, 22.4, 5.7], '#52525b'], [[-1.2, 22, 3.2], [1.2, 24.4, 4.6], '#52525b'], [[-2.3, 12, 2.1], [2.3, 12.8, 5.7], '#18181e'], [[-2.3, 16.5, 2.1], [2.3, 17.3, 5.7], '#18181e']) },
  { id: 'arco', slot: 'back', name: 'Arco y flechas', cubes: body([[-0.5, 8, 2.4], [0.5, 25, 3.2], '#7c4a1e'], [[-3, 22, 2.4], [-0.5, 25, 3.2], '#7c4a1e'], [[-3, 8, 2.4], [-0.5, 11, 3.2], '#7c4a1e'], [[2.6, 12, 3.6], [3.4, 26, 4.4], '#e8c668'], [[2.4, 26, 3.5], [3.6, 28, 4.5], '#cbd5e1'], [[2.4, 12, 3.5], [3.6, 13.8, 4.5], '#e0261b']) },
  // ---- Guantes ----
  { id: 'guantes-boxeo', slot: 'gloves', name: 'Guantes de boxeo rojos', cubes: fist('#e0261b', '#ffffff', '#b3121a') },
  { id: 'guantes-boxeo-azul', slot: 'gloves', name: 'Guantes de boxeo azules', cubes: fist('#2563eb', '#ffffff', '#1d4ed8') },
  { id: 'guantes-oro', slot: 'gloves', name: 'Guantes de oro', cubes: fist('#f5b82e', '#fff6c8', '#d99a12') },
  { id: 'guantes-neon', slot: 'gloves', name: 'Guantes neon', cubes: hand([[3.5, 11.4, -2.6], [8.5, 15, 2.6], '#18181e'], [[3.4, 14.6, -2.7], [8.6, 15.4, 2.7], '#22d3ee'], [[3.4, 12.6, -2.7], [8.6, 13.2, 2.7], '#f472b6'], [[3.6, 11.4, -2.7], [4.4, 14.6, -2.6], '#22d3ee']) },
  { id: 'guantes-garras', slot: 'gloves', name: 'Guantes con garras', cubes: hand([[3.5, 11.4, -2.6], [8.5, 15, 2.6], '#27272f'], [[3.4, 14.6, -2.7], [8.6, 16, 2.7], '#52525b'], [[3.7, 10, -2.7], [4.5, 11.6, -2.4], '#e5e7eb'], [[5.2, 10, -2.7], [6, 11.6, -2.4], '#e5e7eb'], [[6.7, 10, -2.7], [7.5, 11.6, -2.4], '#e5e7eb']) },
  { id: 'guantes-ninja', slot: 'gloves', name: 'Guantes ninja', cubes: hand([[3.5, 11.4, -2.6], [8.5, 15.4, 2.6], '#17171d'], [[3.4, 14.2, -2.7], [8.6, 15, 2.7], '#e0261b'], [[3.4, 15, -2.7], [8.6, 16.2, 2.7], '#26262e']) },
  { id: 'guantes-arcoiris', slot: 'gloves', name: 'Guantes arcoiris', cubes: hand(...['#e0261b', '#f98228', '#f5b82e', '#2ebe60', '#3078eb', '#8c50e6'].map((c, i) => [[3.5, 11.4 + i * 0.85, -2.65], [8.5, 12.25 + i * 0.85, 2.65], c])) },
  { id: 'guantes-nieve', slot: 'gloves', name: 'Guantes de piel blanca', cubes: hand([[3.5, 11.4, -2.6], [8.5, 15, 2.6], '#cbd5e1'], [[3.3, 14.6, -2.9], [8.7, 16.6, 2.9], '#ffffff'], [[3.2, 15.4, -3.0], [8.8, 16, 3.0], '#f1f5f9']) },
  { id: 'guantes-vampiro', slot: 'gloves', name: 'Guantes de vampiro', cubes: hand([[3.5, 11.4, -2.6], [8.5, 16, 2.6], '#17171d'], [[3.4, 15, -2.7], [8.6, 16.6, 2.7], '#7f1d1d'], [[3.4, 11.4, -2.7], [8.6, 12, 2.7], '#7f1d1d']) },
  // ---- Zapatos ----
  { id: 'botas-oro', slot: 'shoes', name: 'Botas de oro', cubes: boot('#f5b82e', '#b45309', '#fff6c8', '#d99a12') },
  { id: 'botas-neon', slot: 'shoes', name: 'Botas neon', cubes: boot('#18181e', '#22d3ee', '#f472b6', '#22d3ee') },
  { id: 'botas-ninja', slot: 'shoes', name: 'Botas ninja', cubes: boot('#17171d', '#26262e', '#e0261b', '#3a3a44') },
  { id: 'botas-vaquero', slot: 'shoes', name: 'Botas de vaquero', cubes: foot([[0, 0, -2.7], [3.9, 5.4, 2.5], '#7c4a1e'], [[-0.1, 5.4, -2.65], [4, 6.4, 2.6], '#5b3410'], [[0, -0.3, -2.7], [3.9, 0.8, 2.6], '#3a2410'], [[0.4, 3.2, -2.8], [3.5, 3.8, -2.7], '#f5b82e'], [[1.4, 0, 2.5], [2.4, 1.2, 3.4], '#cbd5e1']) },
  { id: 'botas-cohete', slot: 'shoes', name: 'Botas cohete', cubes: foot([[0, 0, -2.6], [3.9, 5, 2.5], '#e5e7eb'], [[-0.1, 5, -2.65], [4, 6, 2.6], '#e0261b'], [[0.2, -1.6, -2.1], [3.7, 0, 2], '#f98228'], [[0.8, -2.6, -1.4], [3.1, -1.6, 1.4], '#ffd04a'], [[0.3, 2, -2.7], [3.6, 2.6, -2.6], '#3078eb']) },
  { id: 'zapas-rosa', slot: 'shoes', name: 'Zapatillas rosas', cubes: foot([[0, 0, -2.7], [3.9, 1, 2.5], '#ffffff'], [[0, 1, -2.6], [3.9, 3.4, 2.4], '#f9a8d4'], [[0.2, 3.4, -2.5], [3.7, 4.2, 2.3], '#ec4899'], [[0.5, 1.2, -2.75], [3.4, 2, -2.65], '#ffffff']) },
  { id: 'botas-lava', slot: 'shoes', name: 'Botas de lava', cubes: foot([[0, 0, -2.6], [3.9, 4.4, 2.5], '#2b0d0d'], [[0.4, 0.8, -2.7], [1.6, 1.8, -2.6], '#ff7a1a'], [[2.2, 2.4, -2.7], [3.4, 3.4, -2.6], '#ffd04a'], [[-0.1, -0.4, -2.7], [4, 0.5, 2.6], '#ff7a1a'], [[-0.1, 4.4, -2.65], [4, 5.2, 2.6], '#7a1d1d']) },
  { id: 'patines', slot: 'shoes', name: 'Patines de hielo', cubes: foot([[0, 1, -2.4], [3.9, 5, 2.4], '#ffffff'], [[-0.1, 4.6, -2.45], [4, 5.6, 2.5], '#e2e8f0'], [[1.4, -0.8, -3.4], [2.5, 1, 3.4], '#cbd5e1'], [[1.4, -0.8, -3.4], [2.5, -0.2, -3.2], '#94a3b8']) },
  // ---- Capas ----
  { id: 'capa-vampiro', slot: 'cape', name: 'Capa de vampiro', cubes: cape(...gradV('#1a0507', '#4a0d12', 8), ...sides('#7f1d1d'), [[-5.5, 21.6, 2.8], [5.5, 25, 4.1], '#17171d'], [[-5.5, 23.8, 2.6], [-4.3, 26.6, 4.1], '#17171d'], [[4.3, 23.8, 2.6], [5.5, 26.6, 4.1], '#17171d'], ...hem('#7f1d1d', [1.6, 0.6, 1.8, 0.6, 1.8, 1.8, 0.6, 1.8, 0.6, 1.6])) },
  { id: 'capa-mago', slot: 'cape', name: 'Capa de mago', cubes: cape(...gradV('#2e1065', '#6d28d9', 8), ...sides('#f5b82e'), ...collar('#f5b82e'), ...pix(['..a....a..', '.......', '...aaa.', '..aabaa', '...aaa.', '.......'].map(r => r.padEnd(7, '.').slice(0, 7)), { a: '#fde68a', b: '#ffffff' }, -3.5, 21), [[2.4, 12, 3.85], [3.2, 12.8, 3.95], '#fde68a'], [[-3.4, 10.6, 3.85], [-2.6, 11.4, 3.95], '#fde68a']) },
  { id: 'capa-pirata', slot: 'cape', name: 'Capa pirata', cubes: cape(...gradV('#111114', '#2a2a33', 6), ...sides('#e0261b'), ...collar('#e0261b'), ...hem('#111114', [2.2, 0.8, 2.4, 0.8, 2.6, 2.6, 0.8, 2.4, 0.8, 2.2]), ...pix(['.a...a.', '..aaa..', '.aabaa.', '..aaa..', '.a.a.a.'], { a: '#f1f5f9', b: '#111114' }, -3.5, 20)) },
  { id: 'capa-noche', slot: 'cape', name: 'Capa de la noche', cubes: cape(...gradV('#020617', '#1e1b4b', 8), ...sides('#c7d2fe'), ...collar('#c7d2fe'), ...[[-3.8, 20], [-1.2, 17.6], [2.6, 21.2], [3.4, 14.2], [-3, 12.4], [0.4, 10.4], [-0.4, 19.6]].map(([x, y]) => [[x, y, 3.82], [x + 0.8, y + 0.8, 3.95], '#ffffff']), [[1.4, 15.4, 3.82], [3, 17, 3.95], '#fde68a'], [[1.9, 15.9, 3.9], [3.3, 17.3, 4.05], '#1e1b4b']) },
  { id: 'capa-oceano', slot: 'cape', name: 'Capa del oceano', cubes: cape(...gradV('#0c4a6e', '#38bdf8', 8), ...sides('#e0f2fe'), ...collar('#e0f2fe'), ...hem('#7dd3fc', [1.4, 0.6, 1.6, 0.6, 1.4, 1.4, 0.6, 1.6, 0.6, 1.4]), ...[[-3.8, 18], [0, 14.4], [3.2, 19]].map(([x, y]) => [[x, y, 3.82], [x + 1.6, y + 0.6, 3.95], '#e0f2fe']), ...pix(['..a.a..', '.aaaaa.', '..aaa..'], { a: '#f9a8d4' }, -3.5, 12)) },
  { id: 'capa-bosque', slot: 'cape', name: 'Capa del bosque', cubes: cape(...gradV('#14532d', '#4ade80', 8), ...sides('#78350f'), ...collar('#78350f'), ...pix(['...a...', '..aaa..', '.aaaaa.', '...b...', '...b...'], { a: '#052e16', b: '#78350f' }, -3.5, 22), ...pix(['.a.', 'aaa', '.b.'], { a: '#bbf7d0', b: '#78350f' }, 0.5, 14.5)) },
  { id: 'capa-lava', slot: 'cape', name: 'Capa de lava', cubes: cape(...gradV('#1c0a0a', '#3b0d0d', 7), ...sides('#ff7a1a'), ...collar('#ff7a1a'), ...[[-3.6, 20, 2.4], [-1.2, 17, 3], [1.6, 13.4, 2.6], [-3.4, 11.4, 2.2], [2.8, 19.6, 1.8]].map(([x, y, w]) => [[x, y, 3.82], [x + w, y + 0.7, 3.95], '#ff7a1a']), ...[[-2.4, 19.2, 0.7, 1.4], [0.4, 16, 0.7, 1.4], [3, 12.4, 0.7, 1.4]].map(([x, y, w, h]) => [[x, y, 3.82], [x + w, y + h, 3.95], '#ffd04a'])) },
  { id: 'capa-sakura', slot: 'cape', name: 'Capa sakura', cubes: cape(...gradV('#f9a8d4', '#fdf2f8', 8), ...sides('#ffffff'), ...collar('#ec4899'), ...[[-3.8, 20], [-1.4, 17], [1.6, 20.6], [3, 15.4], [-2.8, 12.4], [0.2, 10.6]].map(([x, y]) => [[x, y, 3.82], [x + 1, y + 1, 3.95], '#ec4899']), ...[[-0.6, 14.4], [3.4, 11.6], [-4, 16.4]].map(([x, y]) => [[x, y, 3.82], [x + 0.8, y + 0.8, 3.95], '#ffffff'])) },
  { id: 'capa-neon', slot: 'cape', name: 'Capa neon', cubes: cape(...gradV('#0f172a', '#1e1b4b', 6), ...sides('#22d3ee'), ...collar('#f472b6'), ...[10, 13, 16, 19].map(y => [[-5, y, 3.82], [5, y + 0.3, 3.95], '#22d3ee']), ...[-3, -1, 1, 3].map(x => [[x, 8.4, 3.82], [x + 0.3, 23, 3.95], '#f472b6']), [[-5, 8, 3.82], [5, 8.3, 3.95], '#f472b6']) },
  { id: 'capa-bonth', slot: 'cape', name: 'Capa Bonth', cubes: cape(...gradV('#8f0f12', '#ff4a3d', 8), ...sides('#ffffff'), ...collar('#ffffff'), ...hem('#ffffff', [1.2, 0.5, 1.2, 0.5, 1.2, 1.2, 0.5, 1.2, 0.5, 1.2]), ...pix(['bbbbbb.', 'bb...bb', 'bb...bb', 'bbbbbb.', 'bb...bb', 'bb...bb', 'bbbbbb.'], { b: '#ffffff' }, -3.5, 22.4)) },
  { id: 'capa-oro', slot: 'cape', name: 'Capa de oro', cubes: cape(...gradV('#b45309', '#fde68a', 8), ...sides('#7c2d12'), ...collar('#7c2d12'), ...hem('#fbbf24', [1.6, 0.6, 1.6, 0.6, 1.6, 1.6, 0.6, 1.6, 0.6, 1.6]), ...pix(['a.a.a.a', 'aaaaaaa', '.a.a.a.'], { a: '#fff6c8' }, -3.5, 21)) },
  { id: 'capa-diamante', slot: 'cape', name: 'Capa de diamante', cubes: cape(...gradV('#0e7490', '#67e8f9', 8), ...sides('#ecfeff'), ...collar('#ecfeff'), ...pix(['..aaa..', '.aabaa.', 'aabbbaa', '.aabaa.', '..aaa..'], { a: '#a5f3fc', b: '#ffffff' }, -3.5, 21)) },
  { id: 'capa-halloween', slot: 'cape', name: 'Capa de Halloween', cubes: cape(...gradV('#1c1917', '#431407', 7), ...sides('#f98228'), ...collar('#f98228'), ...hem('#f98228', [1.6, 0.6, 1.8, 0.6, 1.6, 1.6, 0.6, 1.8, 0.6, 1.6]), ...pix(['..a.a..', '.aaaaa.', 'abaaaba', 'aaaaaaa', 'abbbbba', '.aaaaa.'], { a: '#f98228', b: '#1c1917' }, -3.5, 21)) },
  // ---- Auras ----
  { id: 'aura-sakura', slot: 'aura', name: 'Aura sakura', particle: 'minecraft:happy_villager+minecraft:heart', color: 'rosa' },
  { id: 'aura-nieve', slot: 'aura', name: 'Aura de nieve', particle: 'minecraft:snowflake+minecraft:cloud', color: 'cian' },
  { id: 'aura-musical', slot: 'aura', name: 'Aura musical', particle: 'minecraft:note+minecraft:firework', color: 'verde' },
  { id: 'aura-rayo', slot: 'aura', name: 'Aura de rayos', particle: 'minecraft:electric_spark+minecraft:crit', color: 'oro' },
  { id: 'aura-esmeralda', slot: 'aura', name: 'Aura esmeralda', particle: 'minecraft:happy_villager+minecraft:end_rod', color: 'verde' },
  { id: 'aura-sangre', slot: 'aura', name: 'Aura de sangre', particle: 'minecraft:crit+minecraft:soul_fire_flame', color: 'rojo' }
];

const ITEMS2 = [
  ...BANDANAS,
  ...FLAGCAPES,
  { id: 'reno', slot: 'hat', name: 'Cuernos de reno', cubes: head(...pair('Head', 'Head', [[[1.4, 32, -0.5], [2.6, 37.4, 0.7], 'marron'], [[2.6, 34, -0.5], [4.8, 35.2, 0.7], 'marron'], [[4, 35.2, -0.5], [5.2, 38.6, 0.7], 'marron'], [[2.4, 36.2, -0.5], [3.8, 37.4, 0.7], 'marron']]).map(c => [c.from, c.to, c.color])) },
  { id: 'nariz-reno', slot: 'face', name: 'Nariz de reno', cubes: head([[-1.1, 25.6, -5.2], [1.1, 27.6, -4.5], '#e0261b'], [[-0.6, 27, -5.25], [0, 27.5, -5.1], '#ff8a8a']) },
  { id: 'arbolito', slot: 'hat', name: 'Arbolito de Navidad', cubes: head([[-0.8, 32, -0.8], [0.8, 33, 0.8], 'marron'], [[-3.6, 33, -3.6], [3.6, 35.2, 3.6], '#1c8a3d'], [[-2.7, 35.2, -2.7], [2.7, 37.2, 2.7], '#1c8a3d'], [[-1.8, 37.2, -1.8], [1.8, 39, 1.8], '#1c8a3d'],
    [[-0.9, 39, -0.9], [0.9, 41, 0.9], 'oro'], [[-3.7, 33.6, -1], [-3.1, 34.2, -0.4], 'rojo'], [[3.1, 33.6, 0.8], [3.7, 34.2, 1.4], 'azul'], [[-0.4, 33.6, -3.7], [0.2, 34.2, -3.1], 'oro'], [[1.2, 35.8, -2.8], [1.8, 36.4, -2.2], 'rojo'], [[-2.8, 35.8, 0.6], [-2.2, 36.4, 1.2], 'azul']) },
  { id: 'luces', slot: 'hat', name: 'Guirnalda de luces', cubes: head([[-4.6, 31.7, -4.6], [4.6, 32.2, 4.6], '#14532d'], ...[[-3.6, -4.8], [-1.2, -4.8], [1.2, -4.8], [3.6, -4.8], [-4.8, -2], [-4.8, 1], [4.2, -2], [4.2, 1], [-3.6, 4.2], [-1.2, 4.2], [1.2, 4.2], [3.6, 4.2]].map(([x, z], i) => [[x - 0.35, 30.9, z - 0.2], [x + 0.35, 31.8, z + 0.6], ['#ff3b3b', '#ffd23b', '#3bd16a', '#3b9bff'][i % 4]])) },
  { id: 'bufanda-navidad', slot: 'face', name: 'Bufanda navidena', cubes: body(...Array.from({ length: 6 }, (_, i) => [[-4.5, 22 + i * 0.4, -2.6], [4.5, 22.4 + i * 0.4, 2.6], i % 2 ? '#ffffff' : '#e0261b']).slice(0, 4),
    [[-4.5, 22, -2.65], [4.5, 24.4, -2.4], '#e0261b'], [[-4.55, 22, -2.65], [-4.3, 24.4, 2.65], '#ffffff'], [[3, 14, -2.8], [4.8, 22.2, -2.5], '#e0261b'], [[3, 17, -2.85], [4.8, 18.2, -2.55], '#ffffff'], [[3, 14.4, -2.85], [4.8, 15.6, -2.55], '#ffffff'], [[3, 12.6, -2.8], [4.8, 14, -2.5], '#14532d']) },
  { id: 'baston', slot: 'back', name: 'Baston de caramelo', cubes: body(...Array.from({ length: 9 }, (_, i) => [[-5.4, 6 + i * 1.8, 2.2], [-4.2, 7.8 + i * 1.8, 3.4], i % 2 ? '#ffffff' : '#e0261b']), [[-5.4, 22.2, 2.2], [-1, 23.4, 3.4], '#e0261b'], [[-2.2, 20.6, 2.2], [-1, 23.4, 3.4], '#ffffff']) },
  { id: 'capa-santa', slot: 'cape', name: 'Capa de Santa', cubes: SANTA },
  { id: 'capa-navidad', slot: 'cape', name: 'Capa del arbol', cubes: XTREE },
  { id: 'capa-escarcha', slot: 'cape', name: 'Capa de escarcha', cubes: FROST },
  { id: 'guantes-navidad', slot: 'gloves', name: 'Guantes navidenos', cubes: mittens('#e0261b', '#14532d') },
  { id: 'guantes-fuego', slot: 'gloves', name: 'Guantes de lava', cubes: pair('RightArm', 'LeftArm', [[[3.6, 11.6, -2.4], [8.4, 15, 2.4], '#3a0d0d'], [[3.5, 14.2, -2.5], [8.5, 15.2, 2.5], '#ff7a1a'], [[3.7, 12.4, -2.5], [4.6, 13.4, -2.4], '#ffd04a'], [[6.2, 12.8, -2.5], [7.2, 13.8, -2.4], '#ff7a1a']]) },
  { id: 'botas-santa', slot: 'shoes', name: 'Botas de Santa', cubes: pair('RightLeg', 'LeftLeg', [[[0, 0, -2.6], [3.9, 4.6, 2.5], '#17171d'], [[-0.1, 4.6, -2.65], [4, 6, 2.55], '#ffffff'], [[0.5, 3, -2.7], [3.4, 3.8, -2.6], '#f5b82e'], [[0, 0, -2.7], [3.9, 0.6, 2.6], '#3a2a1a']]) },
  { id: 'botas-navidad', slot: 'shoes', name: 'Botas navidenas', cubes: pair('RightLeg', 'LeftLeg', [[[0, 0, -2.5], [3.9, 1.6, 2.5], '#e0261b'], [[0, 1.6, -2.5], [3.9, 3.2, 2.5], '#ffffff'], [[0, 3.2, -2.5], [3.9, 4.8, 2.5], '#1c8a3d'], [[-0.1, 4.8, -2.55], [4, 5.8, 2.55], '#ffffff']]) },
  { id: 'botas-hielo', slot: 'shoes', name: 'Botas de hielo', cubes: pair('RightLeg', 'LeftLeg', [[[0, 0, -2.5], [3.9, 4, 2.5], '#9bdcff'], [[-0.1, 4, -2.55], [4, 5, 2.55], '#ffffff'], [[0.4, 0, -3.4], [1.4, 2.6, -2.5], '#e0f7ff'], [[2.5, 0, -3.4], [3.5, 2.2, -2.5], '#e0f7ff'], [[0, -0.4, -2.6], [3.9, 0.3, 2.6], '#3b82f6']]) },
  { id: 'zapas-retro', slot: 'shoes', name: 'Zapatillas retro', cubes: pair('RightLeg', 'LeftLeg', [[[0, 0, -2.7], [3.9, 1, 2.5], '#ffffff'], [[0, 1, -2.6], [3.9, 3.4, 2.4], '#f5f5f5'], [[0, 1.6, -2.65], [3.9, 2.3, 2.45], '#e0261b'], [[0.2, 3.4, -2.5], [3.7, 4, 2.3], '#e0261b'], [[0.5, 1, -2.8], [3.4, 2.2, -2.65], '#ffffff']]) },
  { id: 'botas-dragon', slot: 'shoes', name: 'Botas de dragon', cubes: pair('RightLeg', 'LeftLeg', [[[0, 0, -2.6], [3.9, 4.4, 2.5], '#14532d'], [[0.3, 4.4, -2.5], [3.6, 5.2, 2.4], '#f5b82e'], [[0.4, 0.8, -2.7], [1.5, 1.8, -2.6], '#4ade80'], [[2.4, 2.2, -2.7], [3.5, 3.2, -2.6], '#4ade80'], [[1.2, 3.4, -2.7], [2.3, 4.2, -2.6], '#4ade80'], [[0.3, 0, -3.3], [3.6, 0.9, -2.6], '#f5b82e']]) },
  { id: 'botas-alas', slot: 'shoes', name: 'Botas aladas', cubes: pair('RightLeg', 'LeftLeg', [[[0, 0, -2.5], [3.9, 3.8, 2.5], '#f5f5f5'], [[-0.1, 3.8, -2.55], [4, 4.6, 2.55], '#f5b82e'], [[3.9, 2.2, 0.2], [5.8, 5.6, 0.8], '#ffffff'], [[3.9, 4.2, 0.2], [6.6, 6.6, 0.8], '#ffffff'], [[3.9, 5.8, 0.2], [7, 7.8, 0.8], '#e0f2fe']]) },
  { id: 'samurai', slot: 'hat', name: 'Casco samurai', cubes: head([[-4.7, 31, -4.7], [4.7, 33.4, 4.7], '#7a0c12'], [[-4.3, 33.4, -4.3], [4.3, 35, 4.3], '#a31622'], [[-5.4, 28.6, -4.9], [-4.6, 32, 4.9], '#17171d'], [[4.6, 28.6, -4.9], [5.4, 32, 4.9], '#17171d'], [[-0.5, 35, -5.2], [0.5, 39.5, -4.4], '#f5b82e'], [[-3, 34.8, -5.3], [-0.5, 36, -4.3], '#f5b82e'], [[0.5, 34.8, -5.3], [3, 36, -4.3], '#f5b82e'], [[-4.8, 31.2, -5], [4.8, 31.8, -4.6], '#17171d']) },
  { id: 'calabaza', slot: 'hat', name: 'Cabeza de calabaza', cubes: head([[-4.8, 24, -4.8], [4.8, 32.6, 4.8], '#f08a1f'], [[-0.8, 32.6, -0.8], [0.8, 34.4, 0.8], '#2f6b2a'], [[-3.4, 28, -4.9], [-1.4, 30.2, -4.8], '#1a1008'], [[1.4, 28, -4.9], [3.4, 30.2, -4.8], '#1a1008'], [[-2.6, 25.2, -4.9], [2.6, 26.6, -4.8], '#1a1008'], [[-1.2, 26.6, -4.9], [1.2, 27, -4.8], '#1a1008']) },
  { id: 'vaquero', slot: 'hat', name: 'Sombrero vaquero', cubes: head([[-7, 32, -6], [7, 33, 6], '#8a5a2b'], [[-4.6, 33, -4.6], [4.6, 36.2, 4.6], '#a06a35'], [[-4.7, 33, -4.7], [4.7, 34, 4.7], '#3a2a1a'], [[-6.6, 33, -5.6], [-4.6, 34.4, 5.6], '#8a5a2b'], [[4.6, 33, -5.6], [6.6, 34.4, 5.6], '#8a5a2b'], [[-1, 33.2, -4.8], [1, 33.8, -4.7], '#f5b82e']) },
  { id: 'corona-hielo', slot: 'hat', name: 'Corona de hielo', cubes: head([[-4.6, 32, -4.6], [4.6, 33.2, 4.6], '#bde7ff'], ...[[-4.4, -4.4, 3], [-1.2, -4.4, 4.6], [1.6, -4.4, 3], [-4.4, 1.6, 3.4], [3.6, 1.6, 3.4], [-1.2, 3.6, 4.2]].map(([x, z, h]) => [[x, 33.2, z], [x + 1, 33.2 + h, z + 1], '#e8f8ff'])) }
];
ITEMS.push(...ITEMS2);
ITEMS.push(...ITEMS3);
// Modelos de alta resolucion (hd.js): reemplazan a los simples del mismo id y agregan mascotas.
{
  const HD = require('./hd'), models = HD.build();
  for (const [id, cubes] of Object.entries(models)) {
    const it = ITEMS.find(x => x.id === id);
    if (it) it.cubes = cubes; else { const n = HD.NEW.find(x => x.id === id); if (n) ITEMS.push({ ...n, cubes }); }
  }
  // Mallas lisas (plumas, telas, gorros redondeados): reemplazan a los cubos cuando existen.
  for (const [id, polys] of Object.entries(require('./real').build())) { const it = ITEMS.find(x => x.id === id); if (it) it.cubes = polys; }
  require('./more').apply(ITEMS);
}

// ---- Auras: combinan varias particulas y giran en espiral ----
ITEMS.push(
  { id: 'aura-arcana', slot: 'aura', name: 'Aura arcana', particle: 'minecraft:enchant+minecraft:end_rod', color: 'morado' },
  { id: 'aura-infierno', slot: 'aura', name: 'Aura del infierno', particle: 'minecraft:flame+minecraft:soul_fire_flame', color: 'naranja' },
  { id: 'aura-almas', slot: 'aura', name: 'Aura de almas', particle: 'minecraft:soul+minecraft:soul_fire_flame', color: 'azul' },
  { id: 'aura-tormenta', slot: 'aura', name: 'Aura de tormenta', particle: 'minecraft:electric_spark+minecraft:cloud', color: 'cian' },
  { id: 'aura-totem', slot: 'aura', name: 'Aura del totem', particle: 'minecraft:totem_of_undying', color: 'oro' },
  { id: 'aura-dragon', slot: 'aura', name: 'Aura del dragon', particle: 'minecraft:portal+minecraft:witch', color: 'morado' },
  { id: 'aura-bosque', slot: 'aura', name: 'Aura del bosque', particle: 'minecraft:happy_villager+minecraft:note', color: 'verde' },
  { id: 'aura-amor', slot: 'aura', name: 'Aura de amor', particle: 'minecraft:heart+minecraft:firework', color: 'rosa' },
  { id: 'aura-cosmica', slot: 'aura', name: 'Aura cosmica', particle: 'minecraft:portal+minecraft:end_rod', color: 'morado' },
  { id: 'aura-bruja', slot: 'aura', name: 'Aura de bruja', particle: 'minecraft:witch+minecraft:enchant', color: 'morado' },
  { id: 'aura-fiesta', slot: 'aura', name: 'Aura de fiesta', particle: 'minecraft:firework+minecraft:note', color: 'oro' },
  { id: 'aura-navidad', slot: 'aura', name: 'Aura navidena', particle: 'minecraft:snowflake+minecraft:happy_villager+minecraft:firework', color: 'blanco' },
  { id: 'aura-escarcha', slot: 'aura', name: 'Aura de escarcha', particle: 'minecraft:snowflake+minecraft:cloud', color: 'cian' }
);

function bbmodel(cubes) {
  cubes = (cubes || []).filter(c => c.from && c.to);
  const elements = [], groups = {};
  for (const c of cubes) {
    const uuid = crypto.randomUUID();
    const face = { uv: [0, 0, 16, 16], texture: COLORS.indexOf(c.color) };
    elements.push({ type: 'cube', name: 'cubo', uuid, from: c.from, to: c.to, origin: PIVOT[c.part], box_uv: false, faces: { north: face, south: face, east: face, west: face, up: face, down: face } });
    (groups[c.part] ||= []).push(uuid);
  }
  return {
    meta: { format_version: '4.5', model_format: 'free', box_uv: false },
    name: 'bonth', resolution: { width: 16, height: 16 }, elements,
    outliner: Object.entries(groups).map(([part, children]) => ({ name: `${part}Bonth`, origin: PIVOT[part], uuid: crypto.randomUUID(), export: true, children })),
    textures: COLORS.map((n, i) => ({ name: `${n}.png`, id: String(i), uuid: crypto.randomUUID(), width: 16, height: 16, uv_width: 16, uv_height: 16, source: `data:image/png;base64,${TEX[n]}` }))
  };
}

const lua = n => Number(n.toFixed(4));
const track = t => `{${t.map(lua).join(',')}}`;

// Script de Figura: aura de particulas + emotes en la rueda de acciones (tecla B por defecto en Figura).
function script(particle, emoteIds) {
  const list = (emoteIds || []).map(id => allEmotes().find(e => e.id === id)).filter(Boolean).slice(0, 8);
  const out = ['-- Bonth: generado por Bonth Client'];
  if (particle) out.push(`local auraT = 0
events.TICK:register(function()
  auraT = auraT + 1
  if auraT % 3 ~= 0 then return end
  local a = auraT * 0.25
  local p = player:getPos()
  particles:newParticle("${particle}", p + vec(math.cos(a) * 0.8, 0.2 + (auraT % 40) / 20, math.sin(a) * 0.8))
end)
`);
  if (list.length) {
    const data = list.map(e => {
      const parts = Object.entries(e.parts).filter(([k]) => PARTS.includes(k)).map(([k, v]) => `${k}={${v.map(track).join(',')}}`).join(',');
      return `  {name="${e.name}",item="${e.item}",dur=${e.dur},loop=${e.loop},parts={${parts}}}`;
    }).join(',\n');
    out.push(`local EMOTES = {\n${data}\n}
local VP = { Head = vanilla_model.HEAD, Body = vanilla_model.BODY, RightArm = vanilla_model.RIGHT_ARM, LeftArm = vanilla_model.LEFT_ARM, RightLeg = vanilla_model.RIGHT_LEG, LeftLeg = vanilla_model.LEFT_LEG }
local active, clock = nil, 0
local function ang(tr, tt)
  local n = math.floor((#tr - 5) / 2)
  if n < 2 then return tr[1] + tr[2] * math.sin(2 * math.pi * tr[3] * tt + tr[4]) + tr[5] * tt end
  -- fotogramas clave {base, 0, periodo, 0, 0, t1, v1, t2, v2, ...} que se repiten cada periodo (curva suave)
  local P = tr[3] > 0 and tr[3] or 1
  local x = tt % P
  local function T(i) local j = i % n; return tr[6 + 2 * j] + P * math.floor(i / n) end
  local function V(i) return tr[7 + 2 * (i % n)] end
  local i = -1
  for j = 0, n - 1 do if T(j) <= x then i = j end end
  local h = T(i + 1) - T(i); if h == 0 then h = 1e-6 end
  local u = (x - T(i)) / h
  local m0 = (V(i + 1) - V(i - 1)) / (T(i + 1) - T(i - 1)) * h
  local m1 = (V(i + 2) - V(i)) / (T(i + 2) - T(i)) * h
  local u2, u3 = u * u, u * u * u
  return tr[1] + (2 * u3 - 3 * u2 + 1) * V(i) + (u3 - 2 * u2 + u) * m0 + (-2 * u3 + 3 * u2) * V(i + 1) + (u3 - u2) * m1
end
local function reset() for _, v in pairs(VP) do v:setRot(nil) end end
function pings.bonthEmote(i)
  clock = 0
  if i == 0 then active = nil; reset() else active = EMOTES[i] end
end
events.TICK:register(function()
  if not active then return end
  clock = clock + 0.05
  local v = player:getVelocity()
  if (not active.loop and clock > active.dur) or player:isCrouching() or (v.x * v.x + v.z * v.z) > 0.01 then active = nil; reset() end
end)
events.RENDER:register(function(delta)
  if not active then return end
  local tt = clock + delta * 0.05
  local k = math.min(1, tt / 0.25)
  for name, tr in pairs(active.parts) do
    VP[name]:setRot(vec(ang(tr[1], tt) * k, ang(tr[2], tt) * k, ang(tr[3], tt) * k))
  end
end)
local page = action_wheel:newPage()
for i, e in ipairs(EMOTES) do
  page:newAction():title(e.name):item(e.item):onLeftClick(function() pings.bonthEmote(i) end)
end
page:newAction():title("Parar"):item("minecraft:barrier"):onLeftClick(function() pings.bonthEmote(0) end)
action_wheel:setPage(page)
`);
  }
  return out.join('\n');
}

const HEX = { rojo: '#e0261b', negro: '#44444f', blanco: '#eeeef2', oro: '#f5b82e', azul: '#3078eb', verde: '#2ebe60', morado: '#8c50e6', rosa: '#f472b6',
  naranja: '#f98228', cian: '#28c8dc', gris: '#9696a5', oscuro: '#18181e', marron: '#784e2e' };
const PARTICLES = ['minecraft:flame', 'minecraft:soul_fire_flame', 'minecraft:end_rod', 'minecraft:heart', 'minecraft:snowflake', 'minecraft:note', 'minecraft:totem_of_undying', 'minecraft:enchant', 'minecraft:happy_villager', 'minecraft:witch', 'minecraft:electric_spark', 'minecraft:firework', 'minecraft:portal', 'minecraft:cloud', 'minecraft:soul', 'minecraft:crit'];
const hexOf = c => HEX[c] || (/^#[0-9a-f]{6}$/i.test(c || '') ? c : HEX.gris);
const r2 = n => Math.round(Number(n) * 100) / 100;

// Lo que lee el Bonth Mod: cubos ya resueltos por parte del cuerpo, particula del aura y emotes de la rueda.
function lookData(equipped, extra, emoteIds, slim) {
  const cubes = [];
  let particle = null, cape = false;
  for (const [slot, id] of Object.entries(equipped || {})) {
    if (!id) continue;
    const item = ITEMS.find(i => i.id === id) || (extra || []).find(i => i.id === id);
    if (!item || !SLOTS[slot]) continue;
    if (item.particle && item.particle.split('+').every(x => PARTICLES.includes(x))) particle = item.particle;
    if (slot === 'cape') cape = true;
    for (const q of item.cubes || []) if (PARTS.includes(q.part)) {
      if (q.poly) { cubes.push({ p: q.part, v: q.poly, c: q.pc.map(hexOf), ...(slot === 'cape' ? { k: 1 } : q.wing ? { k: 2 } : {}), ...(q.b ? { b: q.b } : {}), ...(q.s ? { s: q.s } : {}), ...(q.an ? { a: q.af, n: q.an, ...(q.ad ? { d: q.ad } : {}) } : {}) }); continue; }
      const f = q.from.map(r2), t = q.to.map(r2);
      // Skin slim: el brazo mide 3 px en vez de 4, asi que lo que va en el brazo se acerca 1 px por el lado de afuera.
      if (slim && q.part === 'RightArm') t[0] = Math.max(f[0] + 0.4, t[0] - 1);
      if (slim && q.part === 'LeftArm') f[0] = Math.min(t[0] - 0.4, f[0] + 1);
      cubes.push({ p: q.part, f, t, c: hexOf(q.color), ...(slot === 'cape' ? { k: 1 } : q.wing ? { k: 2 } : {}), ...(q.spin ? { s: Math.round(q.spin * 10) / 10 } : {}), ...(q.bob ? { b: q.bob } : {}), ...(q.m ? { m: q.m } : {}), ...(q.an ? { a: q.af, n: q.an, ...(q.ad ? { d: q.ad } : {}) } : {}), ...(q.img ? { x: q.img } : {}) });
    }
  }
  const emotes = (emoteIds || []).map(id => allEmotes().find(e => e.id === id)).filter(Boolean).slice(0, 8)
    .map(e => ({ id: e.id, name: e.name, dur: e.dur, loop: !!e.loop, parts: e.parts }));
  return { cubes: cubes.slice(0, 8000), particle, emotes, cape };
}

// equipped: { slot: id }. Los ids "propio:archivo.bbmodel" son modelos subidos. emotes: [ids] (maximo 8).
function build(instance, equipped, uploads, emotes) {
  const dir = path.join(instance, 'figura', 'avatars', 'Bonth');
  fs.rmSync(dir, { recursive: true, force: true });
  const ids = Object.entries(equipped || {}).filter(([, id]) => id);
  const wheel = (emotes || []).filter(id => allEmotes().some(e => e.id === id));
  if (!ids.length && !wheel.length) return false;
  fs.mkdirSync(dir, { recursive: true });
  const cubes = [];
  let particle;
  for (const [slot, id] of ids) {
    if (id.startsWith('propio:')) {
      const name = path.basename(id.slice(7));
      const src = path.join(uploads, slot, name);
      if (SLOTS[slot] && fs.existsSync(src)) fs.copyFileSync(src, path.join(dir, `${slot}-${name}`));
      continue;
    }
    const item = ITEMS.find(i => i.id === id);
    if (!item) continue;
    if (item.cubes) cubes.push(...item.cubes);
    if (item.particle) particle = item.particle;
  }
  fs.writeFileSync(path.join(dir, 'avatar.json'), JSON.stringify({ name: 'Bonth', authors: ['Bonth'] }));
  if (cubes.length) fs.writeFileSync(path.join(dir, 'bonth.bbmodel'), JSON.stringify(bbmodel(cubes)));
  const lu = script(particle, wheel);
  if (lu.trim().length > 40) fs.writeFileSync(path.join(dir, 'script.lua'), lu);
  return true;
}

require('./curate').apply(ITEMS); // catalogo final: gratis sencillos + premium por codigo + capas secretas
// Modelos premium nuevos (mallas lisas, a la medida de la cabeza): reemplazan a los del mismo id.
{
  const PM = require('./premium').build();
  for (const it of ITEMS) if (PM[it.id]) it.cubes = PM[it.id];
  for (const it of ITEMS) {
    // Alas: se mueven con el jugador (aleteo suave y se pliegan al correr), como una capa.
    if (it.slot === 'back' && it.id.startsWith('alas-')) for (const q of it.cubes || []) q.wing = 1;
    // Mascotas: flotan subiendo y bajando, como un fantasma.
    if (it.id.startsWith('mascota-')) for (const q of it.cubes || []) { if (q.poly) q.b = q.b || 1.2; else q.bob = q.bob || 1.2; }
  }
}
// Capas con dibujo en pixel art (premium por codigo); la de navidad es animada.
for (const it of require('./capesart').ITEMS) if (!ITEMS.some(i => i.id === it.id)) ITEMS.push(it);
for (const it of ITEMS) if (it.id.startsWith('capa-pais-')) { const hd = require('./capesart').flagCape(it.id.slice(10)); if (hd) it.cubes = hd; }
// Mochila, saco y mochila de astronauta: modelos voxel detallados a la altura de los hombros.
{ const BP = require('./backpacks').build(); for (const it of ITEMS) if (BP[it.id]) it.cubes = BP[it.id]; }
// Zapatos: la bota debe sobresalir de la pierna tambien por los lados (si no, de perfil la pierna la tapa y se ve z-fighting).
for (const it of ITEMS) if (it.slot === 'shoes') (it.cubes || []).forEach((q, n) => { if (!q.poly && q.from && q.to && !q.wide) {
  q.from = [q.from[0] - 0.3, q.from[1] - (n % 2 && q.from[1] === 0 ? 0.03 : 0), q.from[2]]; q.to = [q.to[0] + 0.3, q.to[1], q.to[2]]; q.wide = 1;
} });
// Capas con el grosor de la capa de Minecraft (~1 px): se ven mas limpias y se separan del cuerpo.
for (const it of ITEMS) if (it.slot === 'cape') for (const q of it.cubes || []) if (!q.poly && q.from && q.to && !q.thin) {
  const z = v => Math.round((3.0 + (v - 3.05) * 1.8) * 100) / 100;
  q.from = [q.from[0], q.from[1], z(q.from[2])]; q.to = [q.to[0], q.to[1], z(q.to[2])]; q.thin = 1;
}
// Quitados del catalogo (dic 2026): mascotas, auras y otros que ya no van.
{
  // Los de navidad (gorro, casco osito, cuernos, botas y capa aurora) se quedan para quien los tiene, pero no se venden.
  const GONE = new Set(['santa-beard', 'saco-regalos',
    'samurai', 'gorro-lana', 'auriculares', 'orejas-gato-rosa', 'gafas-sol', 'bigote', 'parche', 'jetpack', 'mochila-astronauta', 'guantes-boxeo',
    'capa-luna-carmesi', 'capa-angel-celestial', 'capa-angel-caido', 'capa-latido', 'capa-corona-real']);
  const keep = ITEMS.filter(i => !GONE.has(i.id) && i.slot !== 'aura' && !i.id.startsWith('mascota-') && !i.id.startsWith('aura-'));
  ITEMS.length = 0; ITEMS.push(...keep);
}
// Bandana 俺様 (Bonth+): bandana blanca LISA y curva por los 4 lados (vista desde arriba cada lado se abomba hacia afuera
// y el borde baja un poco en el centro de cada lado), mas baja delante y mas alta atras. Delante 俺様 en negro, una rama de cerezo rosa en cada lado y atras un sello rojo con 自我 ("ego") y dos cintas
// largas que cuelgan y se mecen (como la de Lunar). Todo con cuadrilateros lisos; el texto y el cerezo son pixeles.
{
  // AA/NE: la esquina redonda tiene que quedar FUERA de la segunda capa de la skin (cubo de 9x9, esquina en 4.5,4.5),
  // si no, las esquinas de la capa de la skin atraviesan la bandana. DZ: cuanto se movio la parte de atras.
  const A = require('./bandana-art.json'), H = 1.95, AA = 4.9, NE = 12, SLOPE = 0.2, Y0 = 29.45, DZ = AA - 4.62;
  const INK = '#0b0b10', WHITE = '#fafafc';
  const r3 = n => Math.round(n * 1000) / 1000;
  const cubes = [], C = (from, to, color, extra = {}) => cubes.push({ part: 'Head', from: from.map(r3), to: to.map(r3), color, ...extra });
  const shade = (k, hex = 0xfafafc) => '#' + [16, 8, 0].map(sh => Math.min(255, Math.round(((hex >> sh) & 255) * k)).toString(16).padStart(2, '0')).join('');
  const Q2 = (P, c, extra = {}) => { cubes.push({ part: 'Head', poly: P.flat().map(r3), pc: c, ...extra }); cubes.push({ part: 'Head', poly: [P[3], P[2], P[1], P[0]].flat().map(r3), pc: [c[3], c[2], c[1], c[0]], ...extra }); };
  // superelipse |x|^n + |z|^n = a^n: lados abombados y esquinas redondas
  const sp = (t, a) => { const c = Math.cos(t), s2 = Math.sin(t); return [a * Math.sign(c) * Math.abs(c) ** (2 / NE), a * Math.sign(s2) * Math.abs(s2) ** (2 / NE)]; };
  const sideX = z => (AA ** NE - Math.min(AA ** NE, Math.abs(z) ** NE)) ** (1 / NE), frontZ = x => -sideX(x);
  // altura del borde de abajo: sube hacia atras y delante baja un poco en el centro (curva)
  // cada lado (delante, atras, izquierda y derecha) baja un poco en su centro: la tela hace curva en los 4 lados
  const yAt = (x, z) => { const u = Math.abs(z) >= Math.abs(x) ? x / AA : z / AA; return Y0 + SLOPE * Math.min(1, Math.max(0, (z + AA) / (2 * AA))) - 0.32 * (1 - u * u); };
  const SEG = 72, ring = a => Array.from({ length: SEG }, (_, i) => sp(-Math.PI / 2 + 2 * Math.PI * i / SEG, a));
  const out = ring(AA), inn = ring(AA - 0.6);
  for (let i = 0; i < SEG; i++) {
    const p = out[i], q = out[(i + 1) % SEG], pi = inn[i], qi = inn[(i + 1) % SEG];
    const yp = yAt(p[0], p[1]), yq = yAt(q[0], q[1]);
    // luz: delante mas clara; de arriba a abajo un degradado suave para que se vea redonda
    const lp = 0.93 + 0.07 * Math.max(0, -p[1] / AA), lq = 0.93 + 0.07 * Math.max(0, -q[1] / AA);
    Q2([[p[0], yp + H, p[1]], [q[0], yq + H, q[1]], [q[0], yq, q[1]], [p[0], yp, p[1]]], [shade(lp * 1.02), shade(lq * 1.02), shade(lq * 0.86), shade(lp * 0.86)]);
    Q2([[pi[0], yp + H - 0.04, pi[1]], [qi[0], yq + H - 0.04, qi[1]], [q[0], yq + H, q[1]], [p[0], yp + H, p[1]]], [shade(0.9), shade(0.9), shade(1), shade(1)]);
    Q2([[p[0], yp, p[1]], [q[0], yq, q[1]], [qi[0], yq + 0.04, qi[1]], [pi[0], yp + 0.04, pi[1]]], [shade(0.78), shade(0.78), shade(0.7), shade(0.7)]);
  }
  // ---- pixeles (texto y cerezo): tramos juntados en cajas finas pegadas a la tela curva ----
  const rects = (mask, y0 = 0, y1 = mask.length, dx = 0, ch = '1') => {
    const W = mask[0].length, res = [], open = new Map();
    for (let y = y0; y <= y1; y++) {
      const row = new Set();
      if (y < y1) { let x = 0; while (x < W) { if (mask[y][x] === ch) { const s0 = x; while (x < W && mask[y][x] === ch) x++; row.add(s0 + ',' + x); } else x++; } }
      for (const [k, top] of open) if (!row.has(k)) { const [p0, p1] = k.split(',').map(Number); res.push([p0 + dx, top, p1 + dx, y]); open.delete(k); }
      for (const k of row) if (!open.has(k)) open.set(k, y);
    }
    return res;
  };
  // los tramos largos se parten para seguir la curva de la tela
  const split = (r, max) => { const o = []; for (let u = r[0]; u < r[2]; u += max) o.push([u, r[1], Math.min(r[2], u + max), r[3]]); return o; };
  const big = A.big, BW = big[0].length, BH = big.length, P = 0.066;
  const front = ([x0, y0, x1, y1], color, d, extra) => {
    for (const [a0, b0, a1, b1] of split([x0, y0, x1, y1], 3)) {
      const xa = BW * P / 2 - a1 * P, xb = BW * P / 2 - a0 * P, xm = (xa + xb) / 2, z = frontZ(xm), fy = yAt(xm, z) + H / 2 + BH * P / 2;
      C([xa, fy - b1 * P, z - d - 0.01], [xb, fy - b0 * P, z - d], color, { thin: 1, ...extra });
    }
  };
  const T = rects(big);
  for (const r of T) front(r, INK, 0.06);
  const sak = A.sakura, KW = sak[0].length, KH = sak.length, KL = 6.2, Q = KL / KW, KZ0 = -KL / 2, KS = (H - 0.45) / KH;
  const COL = { b: '#5a3228', p: '#ff96c3', l: '#ffcde2', c: '#eb508c' };
  for (const sx of [1, -1]) for (const ch of Object.keys(COL)) for (const r of rects(sak, 0, KH, 0, ch)) for (const [u0, v0, u1, v1] of split(r, 2)) {
    const zA = KZ0 + u0 * Q, zB = KZ0 + u1 * Q, zm = (zA + zB) / 2, x = sx * (sideX(zm) + 0.03), top = yAt(x, zm) + H - 0.22;
    C([Math.min(x, x + sx * 0.01), top - v1 * KS, zA], [Math.max(x, x + sx * 0.01), top - v0 * KS, zB], COL[ch], { thin: 1 });
  }
  // ---- atras, en el centro: sello rojo (como un hanko) con 自我 ("ego"); marco rojo con esquinas redondas y tinta gastada ----
  {
    const ego = A.ego, EP = 0.068, SRED = '#c8102e', cy = yAt(0, AA) + H / 2;
    const GW = ego[0][0].length + ego[1][0].length + 2, GH = ego[0].length, SW2 = (GW * EP) / 2 + 0.22, SH2 = (GH * EP) / 2 + 0.2;
    // pieza fina pegada a la parte de atras (curva): x de izquierda a derecha vista desde atras
    const back = (xa, xb, ya, yb, color, d) => { for (let x = xa; x < xb - 1e-6; x += 0.25) { const x2 = Math.min(xb, x + 0.25), z = sideX((x + x2) / 2); C([x, ya, z + d], [x2, yb, z + d + 0.01], color, { thin: 1 }); } };
    const T2 = 0.12, CR = 0.16; // grosor del marco y recorte de las esquinas
    back(-SW2 + CR, SW2 - CR, cy + SH2 - T2, cy + SH2, SRED, 0.03); back(-SW2 + CR, SW2 - CR, cy - SH2, cy - SH2 + T2, SRED, 0.03);
    back(-SW2, -SW2 + T2, cy - SH2 + CR, cy + SH2 - CR, SRED, 0.03); back(SW2 - T2, SW2, cy - SH2 + CR, cy + SH2 - CR, SRED, 0.03);
    for (const [sx2, sy2] of [[-1, 1], [1, 1], [-1, -1], [1, -1]]) { const x = sx2 > 0 ? SW2 - CR - 0.02 : -SW2 + T2 - 0.02, y = sy2 > 0 ? cy + SH2 - CR - 0.02 : cy - SH2 + T2 - 0.02; back(x, x + 0.18, y, y + 0.18, SRED, 0.03); }
    // tinta gastada: unos huecos blancos en el marco
    for (const [x, y] of [[-0.6, cy + SH2 - 0.1], [0.45, cy - SH2 + 0.02], [-SW2 + 0.02, cy + 0.15], [SW2 - 0.1, cy - 0.3]]) back(x, x + 0.09, y, y + 0.08, WHITE, 0.045);
    let gx = -(GW * EP) / 2;
    for (const g of ego) {
      for (const [u0, v0, u1, v1] of rects(g)) back(gx + u0 * EP, gx + u1 * EP, cy + (GH * EP) / 2 - v1 * EP, cy + (GH * EP) / 2 - v0 * EP, SRED, 0.04);
      gx += (g[0].length + 2) * EP;
    }
  }
  // ---- dos cintas largas que salen de abajo del sello, cuelgan por la nuca y la espalda y se mecen (4 cuadros) ----
  const TOP = yAt(0, AA) + 0.05, BOT = 19.4, STEPS = 9, w = 1.05;
  const tailZ = y => y > 24 ? 4.25 + DZ + Math.max(0, y - 29) * 0.08 : Math.max(2.45, 4.25 + DZ - (24 - y) * 0.42);
  for (let fr = 0; fr < 4; fr++) {
    const ext = { af: fr, an: 4, ad: 220 }, ph = fr * Math.PI / 2;
    for (const sd of [-1, 1]) {
      // vaiven: cuanto mas abajo, mas se mueve (la punta se balancea), cada cinta un poco desfasada
      const tx = y => { const t = (TOP - y) / (TOP - BOT); return sd * (0.62 + 0.18 * t) + 0.55 * t * t * Math.sin(ph + (sd > 0 ? 0.7 : 0)); };
      const tz = y => { const t = (TOP - y) / (TOP - BOT); return tailZ(y) + 0.25 * t * t * Math.cos(ph + (sd > 0 ? 0.7 : 0)); };
      for (let k = 0; k < STEPS; k++) {
        const y0 = TOP - (TOP - BOT) * k / STEPS, y1 = TOP - (TOP - BOT) * (k + 1) / STEPS, x0 = tx(y0), x1 = tx(y1), z0 = tz(y0), z1 = tz(y1);
        const c0 = 0.98 - 0.08 * Math.abs(Math.sin(k * 1.1)), c1 = 0.98 - 0.08 * Math.abs(Math.sin((k + 1) * 1.1));
        Q2([[x0 - w / 2, y0, z0], [x0 + w / 2, y0, z0], [x1 + w / 2, y1, z1], [x1 - w / 2, y1, z1]], [shade(c0), shade(c0 * 0.93), shade(c1 * 0.93), shade(c1)], ext);
        Q2([[x0 - w / 2, y0, z0], [x1 - w / 2, y1, z1], [x1 - w / 2, y1, z1 - 0.12], [x0 - w / 2, y0, z0 - 0.12]], [shade(0.8), shade(0.8), shade(0.74), shade(0.74)], ext);
        Q2([[x0 + w / 2, y0, z0 - 0.12], [x1 + w / 2, y1, z1 - 0.12], [x1 + w / 2, y1, z1], [x0 + w / 2, y0, z0]], [shade(0.74), shade(0.74), shade(0.8), shade(0.8)], ext);
      }
      const xe = tx(BOT), ze = tz(BOT), c = 0.9;
      Q2([[xe - w / 2, BOT, ze], [xe, BOT + 0.45, ze], [xe, BOT + 0.45, ze], [xe - w / 2, BOT - 0.55, ze - 0.06]], [shade(c), shade(c), shade(c), shade(c * 0.9)], ext);
      Q2([[xe, BOT + 0.45, ze], [xe + w / 2, BOT, ze], [xe + w / 2, BOT - 0.55, ze - 0.06], [xe, BOT + 0.45, ze]], [shade(c * 0.95), shade(c * 0.95), shade(c * 0.85), shade(c * 0.95)], ext);
      Q2([[xe - w / 2, BOT, ze], [xe + w / 2, BOT, ze], [xe + w / 2, BOT, ze], [xe, BOT + 0.45, ze]], [shade(c), shade(c), shade(c), shade(c)], ext);
    }
  }
  // nudo chiquito donde salen las cintas
  Q2([[-0.55, TOP + 0.1, 4.32 + DZ], [0.55, TOP + 0.1, 4.32 + DZ], [0.5, TOP - 0.5, 4.4 + DZ], [-0.5, TOP - 0.5, 4.4 + DZ]], [shade(0.95), shade(0.9), shade(0.85), shade(0.9)]);
  ITEMS.push({ id: 'bandana-oresama', slot: 'hat', name: 'Bandana 俺様', cubes, tier: 'premium', excl: true, plus: true,
    tr: { en: { name: 'Bandana 俺様' }, pt: { name: 'Bandana 俺様' } } });
}
// Mini-Me: una copia pequena del jugador (con SU skin) sentada en su hombro derecho, con animaciones propias.
// No lleva cubos: la marca "minime" le dice al mod (y al visor) que lo dibuje con la skin de quien lo lleva.
ITEMS.push({ id: 'mini-me', slot: 'aura', name: 'Mini-Me', mini: true, cubes: [{ part: 'Body', from: [0, 0, 0], to: [0, 0, 0], color: '#000000', img: 'minime:1:1000' }],
  tr: { en: { name: 'Mini-Me' }, pt: { name: 'Mini-Me' } } });
// Brown Bear: osito pardo de hombro (siempre en el hombro derecho), con su bolsita de galletas: 2 minutos comiendo y 1 de espera.
// Sin cubos: la marca "brownbear" le dice al mod (BearAnim / MiniMe) y al visor que lo dibujen.
ITEMS.push({ id: 'brown-bear', slot: 'aura', name: 'Brown Bear', bear: true, cubes: [{ part: 'Body', from: [0, 0, 0], to: [0, 0, 0], color: '#000000', img: 'brownbear:1:1000' }],
  tr: { en: { name: 'Brown Bear' }, pt: { name: 'Brown Bear' } } });
// Panda Bear y Polar Bear: el mismo osito con otro pelaje; el panda come bambu y el polar un pescado (marcas pandabear / polarbear).
ITEMS.push({ id: 'panda-bear', slot: 'aura', name: 'Panda Bear', bear: 'panda', cubes: [{ part: 'Body', from: [0, 0, 0], to: [0, 0, 0], color: '#000000', img: 'pandabear:1:1000' }],
  tr: { en: { name: 'Panda Bear' }, pt: { name: 'Urso Panda' } } });
ITEMS.push({ id: 'polar-bear', slot: 'aura', name: 'Polar Bear', bear: 'polar', cubes: [{ part: 'Body', from: [0, 0, 0], to: [0, 0, 0], color: '#000000', img: 'polarbear:1:1000' }],
  tr: { en: { name: 'Polar Bear' }, pt: { name: 'Urso Polar' } } });
// 3D Glasses: gafas 3D de carton (marco blanco con textura de pixeles, lente azul y roja con brillo), pegadas a la cara.
ITEMS.push({ id: 'gafas-3d', slot: 'face', name: '3D Glasses', tier: 'premium', excl: true, cubes: [{"part":"Head","from":[-4.1,28.93,-4.72],"to":[4.1,29.35,-4.32],"color":"#eeedf3"},{"part":"Head","from":[-4.1,26.95,-4.72],"to":[-3.68,28.93,-4.32],"color":"#eeedf3"},{"part":"Head","from":[3.68,26.95,-4.72],"to":[4.1,28.93,-4.32],"color":"#eeedf3"},{"part":"Head","from":[-3.68,26.95,-4.72],"to":[-0.5,27.37,-4.32],"color":"#eeedf3"},{"part":"Head","from":[0.5,26.95,-4.72],"to":[3.68,27.37,-4.32],"color":"#eeedf3"},{"part":"Head","from":[-0.5,28.1,-4.72],"to":[0.5,28.93,-4.32],"color":"#eeedf3"},{"part":"Head","from":[-4.1,28.93,-4.732],"to":[-3.68,29.35,-4.72],"color":"#f4f3f9"},{"part":"Head","from":[-3.68,28.93,-4.732],"to":[-3.26,29.35,-4.72],"color":"#f4f3f9"},{"part":"Head","from":[-3.26,28.93,-4.732],"to":[-2.84,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[-2.84,28.93,-4.732],"to":[-2.42,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[-2.42,28.93,-4.732],"to":[-2,29.35,-4.72],"color":"#f4f3f9"},{"part":"Head","from":[-2,28.93,-4.732],"to":[-1.58,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[-1.58,28.93,-4.732],"to":[-1.16,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[-1.16,28.93,-4.732],"to":[-0.74,29.35,-4.72],"color":"#f4f3f9"},{"part":"Head","from":[-0.74,28.93,-4.732],"to":[-0.32,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[-0.32,28.93,-4.732],"to":[0.1,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[0.1,28.93,-4.732],"to":[0.52,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[0.52,28.93,-4.732],"to":[0.94,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[0.94,28.93,-4.732],"to":[1.36,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[1.36,28.93,-4.732],"to":[1.78,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[1.78,28.93,-4.732],"to":[2.2,29.35,-4.72],"color":"#f4f3f9"},{"part":"Head","from":[2.2,28.93,-4.732],"to":[2.62,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[2.62,28.93,-4.732],"to":[3.04,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[3.04,28.93,-4.732],"to":[3.46,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[3.46,28.93,-4.732],"to":[3.88,29.35,-4.72],"color":"#f4f3f9"},{"part":"Head","from":[3.88,28.93,-4.732],"to":[4.1,29.35,-4.72],"color":"#ffffff"},{"part":"Head","from":[-4.1,27.37,-4.732],"to":[-3.68,27.79,-4.72],"color":"#f4f3f9"},{"part":"Head","from":[-4.1,27.79,-4.732],"to":[-3.68,28.21,-4.72],"color":"#ffffff"},{"part":"Head","from":[-4.1,28.21,-4.732],"to":[-3.68,28.63,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[-4.1,28.63,-4.732],"to":[-3.68,28.93,-4.72],"color":"#ffffff"},{"part":"Head","from":[3.68,27.37,-4.732],"to":[4.1,27.79,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[3.68,27.79,-4.732],"to":[4.1,28.21,-4.72],"color":"#f4f3f9"},{"part":"Head","from":[3.68,28.21,-4.732],"to":[4.1,28.63,-4.72],"color":"#ffffff"},{"part":"Head","from":[3.68,28.63,-4.732],"to":[4.1,28.93,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[-4.1,26.95,-4.732],"to":[-3.68,27.37,-4.72],"color":"#dcdae5"},{"part":"Head","from":[-3.68,26.95,-4.732],"to":[-3.26,27.37,-4.72],"color":"#dcdae5"},{"part":"Head","from":[-3.26,26.95,-4.732],"to":[-2.84,27.37,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[-2.84,26.95,-4.732],"to":[-2.42,27.37,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[-2.42,26.95,-4.732],"to":[-2,27.37,-4.72],"color":"#dcdae5"},{"part":"Head","from":[-2,26.95,-4.732],"to":[-1.58,27.37,-4.72],"color":"#dcdae5"},{"part":"Head","from":[-1.58,26.95,-4.732],"to":[-1.16,27.37,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[-1.16,26.95,-4.732],"to":[-0.74,27.37,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[-0.74,26.95,-4.732],"to":[-0.5,27.37,-4.72],"color":"#dcdae5"},{"part":"Head","from":[0.5,26.95,-4.732],"to":[0.92,27.37,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[0.92,26.95,-4.732],"to":[1.34,27.37,-4.72],"color":"#dcdae5"},{"part":"Head","from":[1.34,26.95,-4.732],"to":[1.76,27.37,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[1.76,26.95,-4.732],"to":[2.18,27.37,-4.72],"color":"#dcdae5"},{"part":"Head","from":[2.18,26.95,-4.732],"to":[2.6,27.37,-4.72],"color":"#dcdae5"},{"part":"Head","from":[2.6,26.95,-4.732],"to":[3.02,27.37,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[3.02,26.95,-4.732],"to":[3.44,27.37,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[3.44,26.95,-4.732],"to":[3.86,27.37,-4.72],"color":"#dcdae5"},{"part":"Head","from":[3.86,26.95,-4.732],"to":[4.1,27.37,-4.72],"color":"#dcdae5"},{"part":"Head","from":[-0.5,28.1,-4.732],"to":[-0.08,28.52,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[-0.5,28.52,-4.732],"to":[-0.08,28.93,-4.72],"color":"#ffffff"},{"part":"Head","from":[-0.08,28.1,-4.732],"to":[0.34,28.52,-4.72],"color":"#e8e6ef"},{"part":"Head","from":[-0.08,28.52,-4.732],"to":[0.34,28.93,-4.72],"color":"#ffffff"},{"part":"Head","from":[0.34,28.1,-4.732],"to":[0.5,28.52,-4.72],"color":"#ffffff"},{"part":"Head","from":[0.34,28.52,-4.732],"to":[0.5,28.93,-4.72],"color":"#f4f3f9"},{"part":"Head","from":[-4.1,29.29,-4.725],"to":[4.1,29.38,-4.32],"color":"#ffffff"},{"part":"Head","from":[-4.1,26.92,-4.725],"to":[-0.5,27,-4.32],"color":"#9f9cad"},{"part":"Head","from":[0.5,26.92,-4.725],"to":[4.1,27,-4.32],"color":"#9f9cad"},{"part":"Head","from":[0.5,28.79,-4.7],"to":[3.68,28.93,-4.64],"color":"#8f8c9e"},{"part":"Head","from":[0.5,27.37,-4.7],"to":[3.68,27.49,-4.64],"color":"#c4c2cf"},{"part":"Head","from":[0.5,27.37,-4.7],"to":[0.62,28.93,-4.64],"color":"#a8a5b6"},{"part":"Head","from":[3.56,27.37,-4.7],"to":[3.68,28.93,-4.64],"color":"#b6b3c3"},{"part":"Head","from":[-3.68,28.79,-4.7],"to":[-0.5,28.93,-4.64],"color":"#8f8c9e"},{"part":"Head","from":[-3.68,27.37,-4.7],"to":[-0.5,27.49,-4.64],"color":"#c4c2cf"},{"part":"Head","from":[-3.68,27.37,-4.7],"to":[-3.56,28.93,-4.64],"color":"#a8a5b6"},{"part":"Head","from":[-0.62,27.37,-4.7],"to":[-0.5,28.93,-4.64],"color":"#b6b3c3"},{"part":"Head","from":[0.62,27.49,-4.62],"to":[3.56,28.79,-4.4],"color":"#1469d4"},{"part":"Head","from":[0.62,27.49,-4.64],"to":[1.11,27.923,-4.62],"color":"#0b55b8"},{"part":"Head","from":[0.62,27.923,-4.64],"to":[1.11,28.357,-4.62],"color":"#1469d4"},{"part":"Head","from":[0.62,28.357,-4.64],"to":[1.11,28.79,-4.62],"color":"#1469d4"},{"part":"Head","from":[1.11,27.49,-4.64],"to":[1.6,27.923,-4.62],"color":"#1469d4"},{"part":"Head","from":[1.11,27.923,-4.64],"to":[1.6,28.357,-4.62],"color":"#1469d4"},{"part":"Head","from":[1.11,28.357,-4.64],"to":[1.6,28.79,-4.62],"color":"#1d80ea"},{"part":"Head","from":[1.6,27.49,-4.64],"to":[2.09,27.923,-4.62],"color":"#1469d4"},{"part":"Head","from":[1.6,27.923,-4.64],"to":[2.09,28.357,-4.62],"color":"#1d80ea"},{"part":"Head","from":[1.6,28.357,-4.64],"to":[2.09,28.79,-4.62],"color":"#1d80ea"},{"part":"Head","from":[2.09,27.49,-4.64],"to":[2.58,27.923,-4.62],"color":"#1469d4"},{"part":"Head","from":[2.09,27.923,-4.64],"to":[2.58,28.357,-4.62],"color":"#1469d4"},{"part":"Head","from":[2.09,28.357,-4.64],"to":[2.58,28.79,-4.62],"color":"#1d80ea"},{"part":"Head","from":[2.58,27.49,-4.64],"to":[3.07,27.923,-4.62],"color":"#0b55b8"},{"part":"Head","from":[2.58,27.923,-4.64],"to":[3.07,28.357,-4.62],"color":"#1d80ea"},{"part":"Head","from":[2.58,28.357,-4.64],"to":[3.07,28.79,-4.62],"color":"#3398f5"},{"part":"Head","from":[3.07,27.49,-4.64],"to":[3.56,27.923,-4.62],"color":"#1469d4"},{"part":"Head","from":[3.07,27.923,-4.64],"to":[3.56,28.357,-4.62],"color":"#1d80ea"},{"part":"Head","from":[3.07,28.357,-4.64],"to":[3.56,28.79,-4.62],"color":"#3398f5"},{"part":"Head","from":[0.97,28.465,-4.646],"to":[1.87,28.638,-4.64],"color":"#7cc0ff"},{"part":"Head","from":[1.92,28.465,-4.646],"to":[2.12,28.638,-4.64],"color":"#7cc0ff"},{"part":"Head","from":[-3.56,27.49,-4.62],"to":[-0.62,28.79,-4.4],"color":"#c8161f"},{"part":"Head","from":[-3.56,27.49,-4.64],"to":[-3.07,27.923,-4.62],"color":"#c8161f"},{"part":"Head","from":[-3.56,27.923,-4.64],"to":[-3.07,28.357,-4.62],"color":"#e0242a"},{"part":"Head","from":[-3.56,28.357,-4.64],"to":[-3.07,28.79,-4.62],"color":"#ef3d42"},{"part":"Head","from":[-3.07,27.49,-4.64],"to":[-2.58,27.923,-4.62],"color":"#c8161f"},{"part":"Head","from":[-3.07,27.923,-4.64],"to":[-2.58,28.357,-4.62],"color":"#c8161f"},{"part":"Head","from":[-3.07,28.357,-4.64],"to":[-2.58,28.79,-4.62],"color":"#ef3d42"},{"part":"Head","from":[-2.58,27.49,-4.64],"to":[-2.09,27.923,-4.62],"color":"#c8161f"},{"part":"Head","from":[-2.58,27.923,-4.64],"to":[-2.09,28.357,-4.62],"color":"#c8161f"},{"part":"Head","from":[-2.58,28.357,-4.64],"to":[-2.09,28.79,-4.62],"color":"#ef3d42"},{"part":"Head","from":[-2.09,27.49,-4.64],"to":[-1.6,27.923,-4.62],"color":"#c8161f"},{"part":"Head","from":[-2.09,27.923,-4.64],"to":[-1.6,28.357,-4.62],"color":"#e0242a"},{"part":"Head","from":[-2.09,28.357,-4.64],"to":[-1.6,28.79,-4.62],"color":"#e0242a"},{"part":"Head","from":[-1.6,27.49,-4.64],"to":[-1.11,27.923,-4.62],"color":"#a5101a"},{"part":"Head","from":[-1.6,27.923,-4.64],"to":[-1.11,28.357,-4.62],"color":"#c8161f"},{"part":"Head","from":[-1.6,28.357,-4.64],"to":[-1.11,28.79,-4.62],"color":"#e0242a"},{"part":"Head","from":[-1.11,27.49,-4.64],"to":[-0.62,27.923,-4.62],"color":"#a5101a"},{"part":"Head","from":[-1.11,27.923,-4.64],"to":[-0.62,28.357,-4.62],"color":"#c8161f"},{"part":"Head","from":[-1.11,28.357,-4.64],"to":[-0.62,28.79,-4.62],"color":"#e0242a"},{"part":"Head","from":[-1.87,28.465,-4.646],"to":[-0.97,28.638,-4.64],"color":"#ff8a8e"},{"part":"Head","from":[-0.92,28.465,-4.646],"to":[-0.72,28.638,-4.64],"color":"#ff8a8e"},{"part":"Head","from":[-4.22,28.93,-4.67],"to":[-4.1,29.3,-4.32],"color":"#dcdae5"},{"part":"Head","from":[-4.22,28.95,-4.32],"to":[-4.02,29.22,0.6],"color":"#e8e6ef"},{"part":"Head","from":[-4.225,28.95,-4.32],"to":[-4.215,29.03,0.6],"color":"#b9b6c6"},{"part":"Head","from":[4.1,28.93,-4.67],"to":[4.22,29.3,-4.32],"color":"#dcdae5"},{"part":"Head","from":[4.02,28.95,-4.32],"to":[4.22,29.22,0.6],"color":"#e8e6ef"},{"part":"Head","from":[4.215,28.95,-4.32],"to":[4.225,29.03,0.6],"color":"#b9b6c6"}],
  tr: { en: { name: '3D Glasses' }, pt: { name: 'Óculos 3D' } } });
// Knight Helmet (Black): yelmo cerrado de metal negro (rendija, careta con 4 ranuras, cresta y placas a los lados). Gratis para todos.
ITEMS.push({ id: 'knight-helmet-black', slot: 'hat', name: 'Knight Helmet (Black)', tier: 'free', cubes: [{"part":"Head","from":[-4.6,23.6,-4.6],"to":[4.6,32.8,4.6],"color":"#1f1f25"},{"part":"Head","from":[-3.95,28.25,-4.64],"to":[3.95,29.3,-4.4],"color":"#060608"},{"part":"Head","from":[-4.75,29.3,-4.95],"to":[4.75,31.7,-4.6],"color":"#25252c"},{"part":"Head","from":[-4.75,29.3,-4.97],"to":[-3.6,30.45,-4.95],"color":"#1f1f25"},{"part":"Head","from":[-4.75,30.45,-4.97],"to":[-3.6,31.6,-4.95],"color":"#25252c"},{"part":"Head","from":[-4.75,31.6,-4.97],"to":[-3.6,31.7,-4.95],"color":"#19191e"},{"part":"Head","from":[-3.6,29.3,-4.97],"to":[-2.45,30.45,-4.95],"color":"#19191e"},{"part":"Head","from":[-3.6,30.45,-4.97],"to":[-2.45,31.6,-4.95],"color":"#2c2c34"},{"part":"Head","from":[-3.6,31.6,-4.97],"to":[-2.45,31.7,-4.95],"color":"#2c2c34"},{"part":"Head","from":[-2.45,29.3,-4.97],"to":[-1.3,30.45,-4.95],"color":"#2c2c34"},{"part":"Head","from":[-2.45,30.45,-4.97],"to":[-1.3,31.6,-4.95],"color":"#2c2c34"},{"part":"Head","from":[-2.45,31.6,-4.97],"to":[-1.3,31.7,-4.95],"color":"#19191e"},{"part":"Head","from":[-1.3,29.3,-4.97],"to":[-0.15,30.45,-4.95],"color":"#19191e"},{"part":"Head","from":[-1.3,30.45,-4.97],"to":[-0.15,31.6,-4.95],"color":"#19191e"},{"part":"Head","from":[-1.3,31.6,-4.97],"to":[-0.15,31.7,-4.95],"color":"#34343d"},{"part":"Head","from":[-0.15,29.3,-4.97],"to":[1,30.45,-4.95],"color":"#19191e"},{"part":"Head","from":[-0.15,30.45,-4.97],"to":[1,31.6,-4.95],"color":"#19191e"},{"part":"Head","from":[-0.15,31.6,-4.97],"to":[1,31.7,-4.95],"color":"#2c2c34"},{"part":"Head","from":[1,29.3,-4.97],"to":[2.15,30.45,-4.95],"color":"#1f1f25"},{"part":"Head","from":[1,30.45,-4.97],"to":[2.15,31.6,-4.95],"color":"#19191e"},{"part":"Head","from":[1,31.6,-4.97],"to":[2.15,31.7,-4.95],"color":"#2c2c34"},{"part":"Head","from":[2.15,29.3,-4.97],"to":[3.3,30.45,-4.95],"color":"#19191e"},{"part":"Head","from":[2.15,30.45,-4.97],"to":[3.3,31.6,-4.95],"color":"#25252c"},{"part":"Head","from":[2.15,31.6,-4.97],"to":[3.3,31.7,-4.95],"color":"#1f1f25"},{"part":"Head","from":[3.3,29.3,-4.97],"to":[4.45,30.45,-4.95],"color":"#19191e"},{"part":"Head","from":[3.3,30.45,-4.97],"to":[4.45,31.6,-4.95],"color":"#1f1f25"},{"part":"Head","from":[3.3,31.6,-4.97],"to":[4.45,31.7,-4.95],"color":"#25252c"},{"part":"Head","from":[4.45,29.3,-4.97],"to":[4.75,30.45,-4.95],"color":"#2c2c34"},{"part":"Head","from":[4.45,30.45,-4.97],"to":[4.75,31.6,-4.95],"color":"#25252c"},{"part":"Head","from":[4.45,31.6,-4.97],"to":[4.75,31.7,-4.95],"color":"#25252c"},{"part":"Head","from":[-4.75,29.3,-4.98],"to":[4.75,29.5,-4.95],"color":"#3e3e48"},{"part":"Head","from":[-4.05,23.5,-5.05],"to":[4.05,28.25,-4.6],"color":"#25252c"},{"part":"Head","from":[-4.05,23.5,-5.07],"to":[-2.9,24.65,-5.05],"color":"#25252c"},{"part":"Head","from":[-4.05,24.65,-5.07],"to":[-2.9,25.8,-5.05],"color":"#1f1f25"},{"part":"Head","from":[-4.05,25.8,-5.07],"to":[-2.9,26.95,-5.05],"color":"#1f1f25"},{"part":"Head","from":[-4.05,26.95,-5.07],"to":[-2.9,27.7,-5.05],"color":"#34343d"},{"part":"Head","from":[-2.9,23.5,-5.07],"to":[-1.75,24.65,-5.05],"color":"#1f1f25"},{"part":"Head","from":[-2.9,24.65,-5.07],"to":[-1.75,25.8,-5.05],"color":"#1f1f25"},{"part":"Head","from":[-2.9,25.8,-5.07],"to":[-1.75,26.95,-5.05],"color":"#19191e"},{"part":"Head","from":[-2.9,26.95,-5.07],"to":[-1.75,27.7,-5.05],"color":"#34343d"},{"part":"Head","from":[-1.75,23.5,-5.07],"to":[-0.6,24.65,-5.05],"color":"#1f1f25"},{"part":"Head","from":[-1.75,24.65,-5.07],"to":[-0.6,25.8,-5.05],"color":"#25252c"},{"part":"Head","from":[-1.75,25.8,-5.07],"to":[-0.6,26.95,-5.05],"color":"#19191e"},{"part":"Head","from":[-1.75,26.95,-5.07],"to":[-0.6,27.7,-5.05],"color":"#25252c"},{"part":"Head","from":[-0.6,23.5,-5.07],"to":[0.55,24.65,-5.05],"color":"#25252c"},{"part":"Head","from":[-0.6,24.65,-5.07],"to":[0.55,25.8,-5.05],"color":"#19191e"},{"part":"Head","from":[-0.6,25.8,-5.07],"to":[0.55,26.95,-5.05],"color":"#1f1f25"},{"part":"Head","from":[-0.6,26.95,-5.07],"to":[0.55,27.7,-5.05],"color":"#34343d"},{"part":"Head","from":[0.55,23.5,-5.07],"to":[1.7,24.65,-5.05],"color":"#25252c"},{"part":"Head","from":[0.55,24.65,-5.07],"to":[1.7,25.8,-5.05],"color":"#1f1f25"},{"part":"Head","from":[0.55,25.8,-5.07],"to":[1.7,26.95,-5.05],"color":"#25252c"},{"part":"Head","from":[0.55,26.95,-5.07],"to":[1.7,27.7,-5.05],"color":"#2c2c34"},{"part":"Head","from":[1.7,23.5,-5.07],"to":[2.85,24.65,-5.05],"color":"#1f1f25"},{"part":"Head","from":[1.7,24.65,-5.07],"to":[2.85,25.8,-5.05],"color":"#1f1f25"},{"part":"Head","from":[1.7,25.8,-5.07],"to":[2.85,26.95,-5.05],"color":"#1f1f25"},{"part":"Head","from":[1.7,26.95,-5.07],"to":[2.85,27.7,-5.05],"color":"#1f1f25"},{"part":"Head","from":[2.85,23.5,-5.07],"to":[4,24.65,-5.05],"color":"#2c2c34"},{"part":"Head","from":[2.85,24.65,-5.07],"to":[4,25.8,-5.05],"color":"#1f1f25"},{"part":"Head","from":[2.85,25.8,-5.07],"to":[4,26.95,-5.05],"color":"#19191e"},{"part":"Head","from":[2.85,26.95,-5.07],"to":[4,27.7,-5.05],"color":"#19191e"},{"part":"Head","from":[4,23.5,-5.07],"to":[4.05,24.65,-5.05],"color":"#1f1f25"},{"part":"Head","from":[4,24.65,-5.07],"to":[4.05,25.8,-5.05],"color":"#2c2c34"},{"part":"Head","from":[4,25.8,-5.07],"to":[4.05,26.95,-5.05],"color":"#1f1f25"},{"part":"Head","from":[4,26.95,-5.07],"to":[4.05,27.7,-5.05],"color":"#25252c"},{"part":"Head","from":[-4.2,27.65,-5.22],"to":[4.2,28.3,-4.6],"color":"#2c2c34"},{"part":"Head","from":[-4.2,28.1,-5.24],"to":[4.2,28.3,-5.22],"color":"#4a4a56"},{"part":"Head","from":[-3.11,24.25,-5.1],"to":[-2.39,27.15,-5.05],"color":"#3e3e48"},{"part":"Head","from":[-2.99,24.4,-5.12],"to":[-2.51,27,-5.1],"color":"#060608"},{"part":"Head","from":[-1.28,24.25,-5.1],"to":[-0.56,27.15,-5.05],"color":"#3e3e48"},{"part":"Head","from":[-1.16,24.4,-5.12],"to":[-0.68,27,-5.1],"color":"#060608"},{"part":"Head","from":[0.56,24.25,-5.1],"to":[1.28,27.15,-5.05],"color":"#3e3e48"},{"part":"Head","from":[0.68,24.4,-5.12],"to":[1.16,27,-5.1],"color":"#060608"},{"part":"Head","from":[2.39,24.25,-5.1],"to":[3.11,27.15,-5.05],"color":"#3e3e48"},{"part":"Head","from":[2.51,24.4,-5.12],"to":[2.99,27,-5.1],"color":"#060608"},{"part":"Head","from":[-4.05,23.48,-5.07],"to":[4.05,23.75,-5.05],"color":"#141418"},{"part":"Head","from":[-0.95,31.7,-4.95],"to":[0.95,33.35,-4.4],"color":"#2c2c34"},{"part":"Head","from":[-0.95,32.8,-4.4],"to":[0.95,33.35,4.1],"color":"#2c2c34"},{"part":"Head","from":[-0.95,33.35,-4.95],"to":[0.95,33.42,4.1],"color":"#3e3e48"},{"part":"Head","from":[-0.95,31.7,-4.97],"to":[0.95,33.35,-4.95],"color":"#3e3e48"},{"part":"Head","from":[-4,32.8,-4],"to":[4,33.1,4],"color":"#25252c"},{"part":"Head","from":[-4,33.1,-4],"to":[-2.85,33.12,-2.85],"color":"#25252c"},{"part":"Head","from":[-4,33.1,-2.85],"to":[-2.85,33.12,-1.7],"color":"#1f1f25"},{"part":"Head","from":[-4,33.1,-1.7],"to":[-2.85,33.12,-0.55],"color":"#25252c"},{"part":"Head","from":[-4,33.1,-0.55],"to":[-2.85,33.12,0.6],"color":"#34343d"},{"part":"Head","from":[-4,33.1,0.6],"to":[-2.85,33.12,1.75],"color":"#1f1f25"},{"part":"Head","from":[-4,33.1,1.75],"to":[-2.85,33.12,2.9],"color":"#1f1f25"},{"part":"Head","from":[-4,33.1,2.9],"to":[-2.85,33.12,4],"color":"#1f1f25"},{"part":"Head","from":[-2.85,33.1,-4],"to":[-1.7,33.12,-2.85],"color":"#1f1f25"},{"part":"Head","from":[-2.85,33.1,-2.85],"to":[-1.7,33.12,-1.7],"color":"#1f1f25"},{"part":"Head","from":[-2.85,33.1,-1.7],"to":[-1.7,33.12,-0.55],"color":"#2c2c34"},{"part":"Head","from":[-2.85,33.1,-0.55],"to":[-1.7,33.12,0.6],"color":"#1f1f25"},{"part":"Head","from":[-2.85,33.1,0.6],"to":[-1.7,33.12,1.75],"color":"#1f1f25"},{"part":"Head","from":[-2.85,33.1,1.75],"to":[-1.7,33.12,2.9],"color":"#2c2c34"},{"part":"Head","from":[-2.85,33.1,2.9],"to":[-1.7,33.12,4],"color":"#2c2c34"},{"part":"Head","from":[-1.7,33.1,-4],"to":[-0.55,33.12,-2.85],"color":"#2c2c34"},{"part":"Head","from":[-1.7,33.1,-2.85],"to":[-0.55,33.12,-1.7],"color":"#1f1f25"},{"part":"Head","from":[-1.7,33.1,-1.7],"to":[-0.55,33.12,-0.55],"color":"#2c2c34"},{"part":"Head","from":[-1.7,33.1,-0.55],"to":[-0.55,33.12,0.6],"color":"#25252c"},{"part":"Head","from":[-1.7,33.1,0.6],"to":[-0.55,33.12,1.75],"color":"#1f1f25"},{"part":"Head","from":[-1.7,33.1,1.75],"to":[-0.55,33.12,2.9],"color":"#1f1f25"},{"part":"Head","from":[-1.7,33.1,2.9],"to":[-0.55,33.12,4],"color":"#2c2c34"},{"part":"Head","from":[-0.55,33.1,-4],"to":[0.6,33.12,-2.85],"color":"#1f1f25"},{"part":"Head","from":[-0.55,33.1,-2.85],"to":[0.6,33.12,-1.7],"color":"#2c2c34"},{"part":"Head","from":[-0.55,33.1,-1.7],"to":[0.6,33.12,-0.55],"color":"#19191e"},{"part":"Head","from":[-0.55,33.1,-0.55],"to":[0.6,33.12,0.6],"color":"#1f1f25"},{"part":"Head","from":[-0.55,33.1,0.6],"to":[0.6,33.12,1.75],"color":"#25252c"},{"part":"Head","from":[-0.55,33.1,1.75],"to":[0.6,33.12,2.9],"color":"#2c2c34"},{"part":"Head","from":[-0.55,33.1,2.9],"to":[0.6,33.12,4],"color":"#1f1f25"},{"part":"Head","from":[0.6,33.1,-4],"to":[1.75,33.12,-2.85],"color":"#2c2c34"},{"part":"Head","from":[0.6,33.1,-2.85],"to":[1.75,33.12,-1.7],"color":"#25252c"},{"part":"Head","from":[0.6,33.1,-1.7],"to":[1.75,33.12,-0.55],"color":"#25252c"},{"part":"Head","from":[0.6,33.1,-0.55],"to":[1.75,33.12,0.6],"color":"#1f1f25"},{"part":"Head","from":[0.6,33.1,0.6],"to":[1.75,33.12,1.75],"color":"#25252c"},{"part":"Head","from":[0.6,33.1,1.75],"to":[1.75,33.12,2.9],"color":"#2c2c34"},{"part":"Head","from":[0.6,33.1,2.9],"to":[1.75,33.12,4],"color":"#1f1f25"},{"part":"Head","from":[1.75,33.1,-4],"to":[2.9,33.12,-2.85],"color":"#19191e"},{"part":"Head","from":[1.75,33.1,-2.85],"to":[2.9,33.12,-1.7],"color":"#25252c"},{"part":"Head","from":[1.75,33.1,-1.7],"to":[2.9,33.12,-0.55],"color":"#19191e"},{"part":"Head","from":[1.75,33.1,-0.55],"to":[2.9,33.12,0.6],"color":"#25252c"},{"part":"Head","from":[1.75,33.1,0.6],"to":[2.9,33.12,1.75],"color":"#25252c"},{"part":"Head","from":[1.75,33.1,1.75],"to":[2.9,33.12,2.9],"color":"#25252c"},{"part":"Head","from":[1.75,33.1,2.9],"to":[2.9,33.12,4],"color":"#34343d"},{"part":"Head","from":[2.9,33.1,-4],"to":[4,33.12,-2.85],"color":"#34343d"},{"part":"Head","from":[2.9,33.1,-2.85],"to":[4,33.12,-1.7],"color":"#1f1f25"},{"part":"Head","from":[2.9,33.1,-1.7],"to":[4,33.12,-0.55],"color":"#25252c"},{"part":"Head","from":[2.9,33.1,-0.55],"to":[4,33.12,0.6],"color":"#25252c"},{"part":"Head","from":[2.9,33.1,0.6],"to":[4,33.12,1.75],"color":"#25252c"},{"part":"Head","from":[2.9,33.1,1.75],"to":[4,33.12,2.9],"color":"#19191e"},{"part":"Head","from":[2.9,33.1,2.9],"to":[4,33.12,4],"color":"#2c2c34"},{"part":"Head","from":[-4.95,24.3,-3.3],"to":[-4.6,30.8,3.7],"color":"#25252c"},{"part":"Head","from":[-4.97,24.3,-3.3],"to":[-4.95,25.45,-2.15],"color":"#2c2c34"},{"part":"Head","from":[-4.97,25.45,-3.3],"to":[-4.95,26.6,-2.15],"color":"#25252c"},{"part":"Head","from":[-4.97,26.6,-3.3],"to":[-4.95,27.75,-2.15],"color":"#2c2c34"},{"part":"Head","from":[-4.97,27.75,-3.3],"to":[-4.95,28.9,-2.15],"color":"#25252c"},{"part":"Head","from":[-4.97,28.9,-3.3],"to":[-4.95,30.05,-2.15],"color":"#1f1f25"},{"part":"Head","from":[-4.97,30.05,-3.3],"to":[-4.95,30.8,-2.15],"color":"#1f1f25"},{"part":"Head","from":[-4.97,24.3,-2.15],"to":[-4.95,25.45,-1],"color":"#19191e"},{"part":"Head","from":[-4.97,25.45,-2.15],"to":[-4.95,26.6,-1],"color":"#1f1f25"},{"part":"Head","from":[-4.97,26.6,-2.15],"to":[-4.95,27.75,-1],"color":"#19191e"},{"part":"Head","from":[-4.97,27.75,-2.15],"to":[-4.95,28.9,-1],"color":"#25252c"},{"part":"Head","from":[-4.97,28.9,-2.15],"to":[-4.95,30.05,-1],"color":"#25252c"},{"part":"Head","from":[-4.97,30.05,-2.15],"to":[-4.95,30.8,-1],"color":"#19191e"},{"part":"Head","from":[-4.97,24.3,-1],"to":[-4.95,25.45,0.15],"color":"#25252c"},{"part":"Head","from":[-4.97,25.45,-1],"to":[-4.95,26.6,0.15],"color":"#1f1f25"},{"part":"Head","from":[-4.97,26.6,-1],"to":[-4.95,27.75,0.15],"color":"#25252c"},{"part":"Head","from":[-4.97,27.75,-1],"to":[-4.95,28.9,0.15],"color":"#1f1f25"},{"part":"Head","from":[-4.97,28.9,-1],"to":[-4.95,30.05,0.15],"color":"#34343d"},{"part":"Head","from":[-4.97,30.05,-1],"to":[-4.95,30.8,0.15],"color":"#19191e"},{"part":"Head","from":[-4.97,24.3,0.15],"to":[-4.95,25.45,1.3],"color":"#25252c"},{"part":"Head","from":[-4.97,25.45,0.15],"to":[-4.95,26.6,1.3],"color":"#2c2c34"},{"part":"Head","from":[-4.97,26.6,0.15],"to":[-4.95,27.75,1.3],"color":"#25252c"},{"part":"Head","from":[-4.97,27.75,0.15],"to":[-4.95,28.9,1.3],"color":"#25252c"},{"part":"Head","from":[-4.97,28.9,0.15],"to":[-4.95,30.05,1.3],"color":"#25252c"},{"part":"Head","from":[-4.97,30.05,0.15],"to":[-4.95,30.8,1.3],"color":"#1f1f25"},{"part":"Head","from":[-4.97,24.3,1.3],"to":[-4.95,25.45,2.45],"color":"#2c2c34"},{"part":"Head","from":[-4.97,25.45,1.3],"to":[-4.95,26.6,2.45],"color":"#1f1f25"},{"part":"Head","from":[-4.97,26.6,1.3],"to":[-4.95,27.75,2.45],"color":"#1f1f25"},{"part":"Head","from":[-4.97,27.75,1.3],"to":[-4.95,28.9,2.45],"color":"#2c2c34"},{"part":"Head","from":[-4.97,28.9,1.3],"to":[-4.95,30.05,2.45],"color":"#1f1f25"},{"part":"Head","from":[-4.97,30.05,1.3],"to":[-4.95,30.8,2.45],"color":"#19191e"},{"part":"Head","from":[-4.97,24.3,2.45],"to":[-4.95,25.45,3.6],"color":"#34343d"},{"part":"Head","from":[-4.97,25.45,2.45],"to":[-4.95,26.6,3.6],"color":"#34343d"},{"part":"Head","from":[-4.97,26.6,2.45],"to":[-4.95,27.75,3.6],"color":"#19191e"},{"part":"Head","from":[-4.97,27.75,2.45],"to":[-4.95,28.9,3.6],"color":"#2c2c34"},{"part":"Head","from":[-4.97,28.9,2.45],"to":[-4.95,30.05,3.6],"color":"#2c2c34"},{"part":"Head","from":[-4.97,30.05,2.45],"to":[-4.95,30.8,3.6],"color":"#19191e"},{"part":"Head","from":[-4.97,24.3,3.6],"to":[-4.95,25.45,3.7],"color":"#19191e"},{"part":"Head","from":[-4.97,25.45,3.6],"to":[-4.95,26.6,3.7],"color":"#25252c"},{"part":"Head","from":[-4.97,26.6,3.6],"to":[-4.95,27.75,3.7],"color":"#25252c"},{"part":"Head","from":[-4.97,27.75,3.6],"to":[-4.95,28.9,3.7],"color":"#25252c"},{"part":"Head","from":[-4.97,28.9,3.6],"to":[-4.95,30.05,3.7],"color":"#2c2c34"},{"part":"Head","from":[-4.97,30.05,3.6],"to":[-4.95,30.8,3.7],"color":"#25252c"},{"part":"Head","from":[-4.95,30.6,-3.3],"to":[-4.6,30.8,3.7],"color":"#3e3e48"},{"part":"Head","from":[-5.2,25.6,-1.6],"to":[-4.95,28.9,1.6],"color":"#2c2c34"},{"part":"Head","from":[-5.2,26,-1.98],"to":[-4.95,28.5,1.98],"color":"#2c2c34"},{"part":"Head","from":[-5.2,28.75,-1.6],"to":[-4.95,28.9,1.6],"color":"#4a4a56"},{"part":"Head","from":[-4.88,23.5,-4.6],"to":[-4.6,27,-3.3],"color":"#25252c"},{"part":"Head","from":[-4.88,27,-4.6],"to":[-4.6,28.25,-3.9],"color":"#2c2c34"},{"part":"Head","from":[-4.88,26.85,-4.6],"to":[-4.6,27,-3.3],"color":"#3e3e48"},{"part":"Head","from":[-4.8,29.3,-4.6],"to":[-4.6,31.7,-3.3],"color":"#25252c"},{"part":"Head","from":[4.6,24.3,-3.3],"to":[4.95,30.8,3.7],"color":"#25252c"},{"part":"Head","from":[4.95,24.3,-3.3],"to":[4.97,25.45,-2.15],"color":"#2c2c34"},{"part":"Head","from":[4.95,25.45,-3.3],"to":[4.97,26.6,-2.15],"color":"#1f1f25"},{"part":"Head","from":[4.95,26.6,-3.3],"to":[4.97,27.75,-2.15],"color":"#2c2c34"},{"part":"Head","from":[4.95,27.75,-3.3],"to":[4.97,28.9,-2.15],"color":"#1f1f25"},{"part":"Head","from":[4.95,28.9,-3.3],"to":[4.97,30.05,-2.15],"color":"#1f1f25"},{"part":"Head","from":[4.95,30.05,-3.3],"to":[4.97,30.8,-2.15],"color":"#1f1f25"},{"part":"Head","from":[4.95,24.3,-2.15],"to":[4.97,25.45,-1],"color":"#19191e"},{"part":"Head","from":[4.95,25.45,-2.15],"to":[4.97,26.6,-1],"color":"#1f1f25"},{"part":"Head","from":[4.95,26.6,-2.15],"to":[4.97,27.75,-1],"color":"#2c2c34"},{"part":"Head","from":[4.95,27.75,-2.15],"to":[4.97,28.9,-1],"color":"#1f1f25"},{"part":"Head","from":[4.95,28.9,-2.15],"to":[4.97,30.05,-1],"color":"#2c2c34"},{"part":"Head","from":[4.95,30.05,-2.15],"to":[4.97,30.8,-1],"color":"#25252c"},{"part":"Head","from":[4.95,24.3,-1],"to":[4.97,25.45,0.15],"color":"#1f1f25"},{"part":"Head","from":[4.95,25.45,-1],"to":[4.97,26.6,0.15],"color":"#19191e"},{"part":"Head","from":[4.95,26.6,-1],"to":[4.97,27.75,0.15],"color":"#25252c"},{"part":"Head","from":[4.95,27.75,-1],"to":[4.97,28.9,0.15],"color":"#34343d"},{"part":"Head","from":[4.95,28.9,-1],"to":[4.97,30.05,0.15],"color":"#1f1f25"},{"part":"Head","from":[4.95,30.05,-1],"to":[4.97,30.8,0.15],"color":"#19191e"},{"part":"Head","from":[4.95,24.3,0.15],"to":[4.97,25.45,1.3],"color":"#34343d"},{"part":"Head","from":[4.95,25.45,0.15],"to":[4.97,26.6,1.3],"color":"#1f1f25"},{"part":"Head","from":[4.95,26.6,0.15],"to":[4.97,27.75,1.3],"color":"#2c2c34"},{"part":"Head","from":[4.95,27.75,0.15],"to":[4.97,28.9,1.3],"color":"#1f1f25"},{"part":"Head","from":[4.95,28.9,0.15],"to":[4.97,30.05,1.3],"color":"#1f1f25"},{"part":"Head","from":[4.95,30.05,0.15],"to":[4.97,30.8,1.3],"color":"#2c2c34"},{"part":"Head","from":[4.95,24.3,1.3],"to":[4.97,25.45,2.45],"color":"#19191e"},{"part":"Head","from":[4.95,25.45,1.3],"to":[4.97,26.6,2.45],"color":"#25252c"},{"part":"Head","from":[4.95,26.6,1.3],"to":[4.97,27.75,2.45],"color":"#1f1f25"},{"part":"Head","from":[4.95,27.75,1.3],"to":[4.97,28.9,2.45],"color":"#25252c"},{"part":"Head","from":[4.95,28.9,1.3],"to":[4.97,30.05,2.45],"color":"#25252c"},{"part":"Head","from":[4.95,30.05,1.3],"to":[4.97,30.8,2.45],"color":"#1f1f25"},{"part":"Head","from":[4.95,24.3,2.45],"to":[4.97,25.45,3.6],"color":"#25252c"},{"part":"Head","from":[4.95,25.45,2.45],"to":[4.97,26.6,3.6],"color":"#1f1f25"},{"part":"Head","from":[4.95,26.6,2.45],"to":[4.97,27.75,3.6],"color":"#25252c"},{"part":"Head","from":[4.95,27.75,2.45],"to":[4.97,28.9,3.6],"color":"#34343d"},{"part":"Head","from":[4.95,28.9,2.45],"to":[4.97,30.05,3.6],"color":"#2c2c34"},{"part":"Head","from":[4.95,30.05,2.45],"to":[4.97,30.8,3.6],"color":"#25252c"},{"part":"Head","from":[4.95,24.3,3.6],"to":[4.97,25.45,3.7],"color":"#25252c"},{"part":"Head","from":[4.95,25.45,3.6],"to":[4.97,26.6,3.7],"color":"#34343d"},{"part":"Head","from":[4.95,26.6,3.6],"to":[4.97,27.75,3.7],"color":"#25252c"},{"part":"Head","from":[4.95,27.75,3.6],"to":[4.97,28.9,3.7],"color":"#34343d"},{"part":"Head","from":[4.95,28.9,3.6],"to":[4.97,30.05,3.7],"color":"#2c2c34"},{"part":"Head","from":[4.95,30.05,3.6],"to":[4.97,30.8,3.7],"color":"#19191e"},{"part":"Head","from":[4.6,30.6,-3.3],"to":[4.95,30.8,3.7],"color":"#3e3e48"},{"part":"Head","from":[4.95,25.6,-1.6],"to":[5.2,28.9,1.6],"color":"#2c2c34"},{"part":"Head","from":[4.95,26,-1.98],"to":[5.2,28.5,1.98],"color":"#2c2c34"},{"part":"Head","from":[4.95,28.75,-1.6],"to":[5.2,28.9,1.6],"color":"#4a4a56"},{"part":"Head","from":[4.6,23.5,-4.6],"to":[4.88,27,-3.3],"color":"#25252c"},{"part":"Head","from":[4.6,27,-4.6],"to":[4.88,28.25,-3.9],"color":"#2c2c34"},{"part":"Head","from":[4.6,26.85,-4.6],"to":[4.88,27,-3.3],"color":"#3e3e48"},{"part":"Head","from":[4.6,29.3,-4.6],"to":[4.8,31.7,-3.3],"color":"#25252c"},{"part":"Head","from":[-4.6,25.2,4.6],"to":[-3.45,26.35,4.62],"color":"#19191e"},{"part":"Head","from":[-4.6,26.35,4.6],"to":[-3.45,27.5,4.62],"color":"#1f1f25"},{"part":"Head","from":[-4.6,27.5,4.6],"to":[-3.45,28.65,4.62],"color":"#2c2c34"},{"part":"Head","from":[-4.6,28.65,4.6],"to":[-3.45,29.8,4.62],"color":"#19191e"},{"part":"Head","from":[-4.6,29.8,4.6],"to":[-3.45,30.95,4.62],"color":"#25252c"},{"part":"Head","from":[-4.6,30.95,4.6],"to":[-3.45,32.1,4.62],"color":"#19191e"},{"part":"Head","from":[-4.6,32.1,4.6],"to":[-3.45,32.8,4.62],"color":"#25252c"},{"part":"Head","from":[-3.45,25.2,4.6],"to":[-2.3,26.35,4.62],"color":"#19191e"},{"part":"Head","from":[-3.45,26.35,4.6],"to":[-2.3,27.5,4.62],"color":"#25252c"},{"part":"Head","from":[-3.45,27.5,4.6],"to":[-2.3,28.65,4.62],"color":"#1f1f25"},{"part":"Head","from":[-3.45,28.65,4.6],"to":[-2.3,29.8,4.62],"color":"#19191e"},{"part":"Head","from":[-3.45,29.8,4.6],"to":[-2.3,30.95,4.62],"color":"#25252c"},{"part":"Head","from":[-3.45,30.95,4.6],"to":[-2.3,32.1,4.62],"color":"#34343d"},{"part":"Head","from":[-3.45,32.1,4.6],"to":[-2.3,32.8,4.62],"color":"#1f1f25"},{"part":"Head","from":[-2.3,25.2,4.6],"to":[-1.15,26.35,4.62],"color":"#2c2c34"},{"part":"Head","from":[-2.3,26.35,4.6],"to":[-1.15,27.5,4.62],"color":"#2c2c34"},{"part":"Head","from":[-2.3,27.5,4.6],"to":[-1.15,28.65,4.62],"color":"#2c2c34"},{"part":"Head","from":[-2.3,28.65,4.6],"to":[-1.15,29.8,4.62],"color":"#1f1f25"},{"part":"Head","from":[-2.3,29.8,4.6],"to":[-1.15,30.95,4.62],"color":"#1f1f25"},{"part":"Head","from":[-2.3,30.95,4.6],"to":[-1.15,32.1,4.62],"color":"#1f1f25"},{"part":"Head","from":[-2.3,32.1,4.6],"to":[-1.15,32.8,4.62],"color":"#1f1f25"},{"part":"Head","from":[-1.15,25.2,4.6],"to":[0,26.35,4.62],"color":"#2c2c34"},{"part":"Head","from":[-1.15,26.35,4.6],"to":[0,27.5,4.62],"color":"#1f1f25"},{"part":"Head","from":[-1.15,27.5,4.6],"to":[0,28.65,4.62],"color":"#19191e"},{"part":"Head","from":[-1.15,28.65,4.6],"to":[0,29.8,4.62],"color":"#25252c"},{"part":"Head","from":[-1.15,29.8,4.6],"to":[0,30.95,4.62],"color":"#25252c"},{"part":"Head","from":[-1.15,30.95,4.6],"to":[0,32.1,4.62],"color":"#1f1f25"},{"part":"Head","from":[-1.15,32.1,4.6],"to":[0,32.8,4.62],"color":"#25252c"},{"part":"Head","from":[0,25.2,4.6],"to":[1.15,26.35,4.62],"color":"#25252c"},{"part":"Head","from":[0,26.35,4.6],"to":[1.15,27.5,4.62],"color":"#25252c"},{"part":"Head","from":[0,27.5,4.6],"to":[1.15,28.65,4.62],"color":"#19191e"},{"part":"Head","from":[0,28.65,4.6],"to":[1.15,29.8,4.62],"color":"#25252c"},{"part":"Head","from":[0,29.8,4.6],"to":[1.15,30.95,4.62],"color":"#1f1f25"},{"part":"Head","from":[0,30.95,4.6],"to":[1.15,32.1,4.62],"color":"#25252c"},{"part":"Head","from":[0,32.1,4.6],"to":[1.15,32.8,4.62],"color":"#2c2c34"},{"part":"Head","from":[1.15,25.2,4.6],"to":[2.3,26.35,4.62],"color":"#1f1f25"},{"part":"Head","from":[1.15,26.35,4.6],"to":[2.3,27.5,4.62],"color":"#2c2c34"},{"part":"Head","from":[1.15,27.5,4.6],"to":[2.3,28.65,4.62],"color":"#19191e"},{"part":"Head","from":[1.15,28.65,4.6],"to":[2.3,29.8,4.62],"color":"#34343d"},{"part":"Head","from":[1.15,29.8,4.6],"to":[2.3,30.95,4.62],"color":"#1f1f25"},{"part":"Head","from":[1.15,30.95,4.6],"to":[2.3,32.1,4.62],"color":"#2c2c34"},{"part":"Head","from":[1.15,32.1,4.6],"to":[2.3,32.8,4.62],"color":"#2c2c34"},{"part":"Head","from":[2.3,25.2,4.6],"to":[3.45,26.35,4.62],"color":"#1f1f25"},{"part":"Head","from":[2.3,26.35,4.6],"to":[3.45,27.5,4.62],"color":"#25252c"},{"part":"Head","from":[2.3,27.5,4.6],"to":[3.45,28.65,4.62],"color":"#19191e"},{"part":"Head","from":[2.3,28.65,4.6],"to":[3.45,29.8,4.62],"color":"#19191e"},{"part":"Head","from":[2.3,29.8,4.6],"to":[3.45,30.95,4.62],"color":"#1f1f25"},{"part":"Head","from":[2.3,30.95,4.6],"to":[3.45,32.1,4.62],"color":"#25252c"},{"part":"Head","from":[2.3,32.1,4.6],"to":[3.45,32.8,4.62],"color":"#25252c"},{"part":"Head","from":[3.45,25.2,4.6],"to":[4.6,26.35,4.62],"color":"#19191e"},{"part":"Head","from":[3.45,26.35,4.6],"to":[4.6,27.5,4.62],"color":"#1f1f25"},{"part":"Head","from":[3.45,27.5,4.6],"to":[4.6,28.65,4.62],"color":"#1f1f25"},{"part":"Head","from":[3.45,28.65,4.6],"to":[4.6,29.8,4.62],"color":"#2c2c34"},{"part":"Head","from":[3.45,29.8,4.6],"to":[4.6,30.95,4.62],"color":"#1f1f25"},{"part":"Head","from":[3.45,30.95,4.6],"to":[4.6,32.1,4.62],"color":"#1f1f25"},{"part":"Head","from":[3.45,32.1,4.6],"to":[4.6,32.8,4.62],"color":"#19191e"},{"part":"Head","from":[-4.4,23.1,4.6],"to":[4.4,25.2,4.95],"color":"#25252c"},{"part":"Head","from":[-4.4,23.1,4.95],"to":[-3.25,24.25,4.97],"color":"#2c2c34"},{"part":"Head","from":[-4.4,24.25,4.95],"to":[-3.25,25.2,4.97],"color":"#25252c"},{"part":"Head","from":[-3.25,23.1,4.95],"to":[-2.1,24.25,4.97],"color":"#1f1f25"},{"part":"Head","from":[-3.25,24.25,4.95],"to":[-2.1,25.2,4.97],"color":"#1f1f25"},{"part":"Head","from":[-2.1,23.1,4.95],"to":[-0.95,24.25,4.97],"color":"#25252c"},{"part":"Head","from":[-2.1,24.25,4.95],"to":[-0.95,25.2,4.97],"color":"#1f1f25"},{"part":"Head","from":[-0.95,23.1,4.95],"to":[0.2,24.25,4.97],"color":"#1f1f25"},{"part":"Head","from":[-0.95,24.25,4.95],"to":[0.2,25.2,4.97],"color":"#19191e"},{"part":"Head","from":[0.2,23.1,4.95],"to":[1.35,24.25,4.97],"color":"#19191e"},{"part":"Head","from":[0.2,24.25,4.95],"to":[1.35,25.2,4.97],"color":"#25252c"},{"part":"Head","from":[1.35,23.1,4.95],"to":[2.5,24.25,4.97],"color":"#25252c"},{"part":"Head","from":[1.35,24.25,4.95],"to":[2.5,25.2,4.97],"color":"#2c2c34"},{"part":"Head","from":[2.5,23.1,4.95],"to":[3.65,24.25,4.97],"color":"#19191e"},{"part":"Head","from":[2.5,24.25,4.95],"to":[3.65,25.2,4.97],"color":"#25252c"},{"part":"Head","from":[3.65,23.1,4.95],"to":[4.4,24.25,4.97],"color":"#1f1f25"},{"part":"Head","from":[3.65,24.25,4.95],"to":[4.4,25.2,4.97],"color":"#25252c"},{"part":"Head","from":[-4.4,25,4.95],"to":[4.4,25.2,4.98],"color":"#3e3e48"}],
  tr: { en: { name: 'Knight Helmet (Black)' }, pt: { name: 'Elmo de Cavaleiro (Preto)' } } });
// Frost Ribbon (Bonth+): lazo blanco perla con sombras lavanda y gema azul hielo en la parte de atras de la cabeza. Malla lisa
// (cuadrilateros con color por vertice); las cintas se mecen con el viento en 10 cuadros (af/an/ad: solo se dibuja el cuadro actual).
try { ITEMS.push({ id: 'frost-ribbon', slot: 'hat', name: 'Frost Ribbon', cubes: require('./frost-ribbon.json'), tier: 'premium', excl: true, plus: true, view: 'back',
  tr: { en: { name: 'Frost Ribbon' }, pt: { name: 'Laço Glacial' } } }); } catch (e) { console.log('Frost Ribbon no se pudo cargar', e.message); }
for (const it of ITEMS) it.cat = require('./more').catOf(it);
// Nombres traducidos (en / pt) para la tienda y el armario.
{ const NM = require('./more').NAMES; for (const it of ITEMS) if (!it.tr && NM[it.name]) it.tr = { en: { name: NM[it.name][0] }, pt: { name: NM[it.name][1] } }; }
// Zonas que chocan: espalda y capa no se ponen juntas, y un casco que tapa la cara quita lo de la cara (y al reves).
function equipWith(equipped, item) {
  const eq = { ...(equipped || {}) }, cat = id => { const it = ITEMS.find(i => i.id === id); return it ? (it.cat || require('./more').catOf(it)) : ''; };
  eq[item.slot] = item.id;
  if (item.slot === 'back') delete eq.cape;
  if (item.slot === 'cape') delete eq.back;
  const helmet = require('./more').isHelmet;
  if (item.slot === 'hat' && helmet(item.id)) delete eq.face;
  if (item.slot === 'face' && eq.hat && helmet(eq.hat)) delete eq.hat;
  return eq;
}
module.exports = { equipWith, EMOTE_CATS: EM.CATS, CATS: require('./more').CATS, catOf: require('./more').catOf, CAT_NAMES: require('./more').NAMES, hexOf, PARTS, HEX, PARTICLES, lookData, ITEMS, SLOTS, EMOTES, allEmotes, setCustomEmotes, cleanEmote, bbCubes, TEX, build, script };
