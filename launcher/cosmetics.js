// Cosmeticos y emotes de Bonth: genera un avatar para el mod Figura / NoFigura.
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const TEX = require('./textures.json');
const { EMOTES } = require('./ui/emotes-data.js');
const COLORS = Object.keys(TEX);
const SLOTS = { hat: 'Cabeza', face: 'Rostro', back: 'Espalda', cape: 'Capas', gloves: 'Guantes', shoes: 'Zapatos', aura: 'Auras' };
const PIVOT = { Head: [0, 24, 0], Body: [0, 24, 0], RightArm: [5, 22, 0], LeftArm: [-5, 22, 0], RightLeg: [1.9, 12, 0], LeftLeg: [-1.9, 12, 0] };

const PARTS = Object.keys(PIVOT);
const customEmotes = [];
const allEmotes = () => [...EMOTES, ...customEmotes];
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
const bandana = (rows, map, base, base2 = base) => head(
  [[-4.75, 28.4, -4.75], [-4.5, 31.6, 4.7], base], [[4.5, 28.4, -4.75], [4.75, 31.6, 4.7], base], [[-4.7, 28.4, 4.5], [4.7, 31.6, 4.75], base],
  [[-1.2, 28.2, 4.7], [1.2, 30.4, 5.4], base2], [[-1.8, 26.2, 4.9], [-0.3, 28.4, 5.25], base2], [[0.3, 26.7, 4.9], [1.8, 28.4, 5.25], base2],
  ...pix(rows, map, -4.5, 31.5, -4.78, -4.5));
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
  uk: ['Reino Unido', ['bwbrrrbwb', 'rrrrrrrrr', 'bwbrrrbwb'], { b: '#012169', w: '#ffffff', r: '#c8102e' }, '#012169', '#c8102e']
};
const BANDANAS = Object.entries(FL).map(([k, [n, rows, map, b1, b2]]) => ({ id: 'bandana-' + k, slot: 'hat', name: 'Bandana de ' + n, cubes: bandana(rows, map, b1, b2) }));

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

const ITEMS2 = [
  ...BANDANAS,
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

// ---- Auras: combinan varias particulas y giran en espiral ----
ITEMS.push(
  { id: 'aura-arcana', slot: 'aura', name: 'Aura arcana', particle: 'minecraft:enchant+minecraft:end_rod', color: 'morado' },
  { id: 'aura-infierno', slot: 'aura', name: 'Aura del infierno', particle: 'minecraft:flame+minecraft:soul_fire_flame', color: 'naranja' },
  { id: 'aura-almas', slot: 'aura', name: 'Aura de almas', particle: 'minecraft:soul+minecraft:soul_fire_flame', color: 'azul' },
  { id: 'aura-tormenta', slot: 'aura', name: 'Aura de tormenta', particle: 'minecraft:electric_spark+minecraft:cloud', color: 'cian' },
  { id: 'aura-totem', slot: 'aura', name: 'Aura del totem', particle: 'minecraft:totem_of_undying', color: 'oro' },
  { id: 'aura-dragon', slot: 'aura', name: 'Aura del dragon', particle: 'minecraft:dragon_breath+minecraft:portal', color: 'morado' },
  { id: 'aura-bosque', slot: 'aura', name: 'Aura del bosque', particle: 'minecraft:happy_villager+minecraft:note', color: 'verde' },
  { id: 'aura-amor', slot: 'aura', name: 'Aura de amor', particle: 'minecraft:heart+minecraft:firework', color: 'rosa' },
  { id: 'aura-cosmica', slot: 'aura', name: 'Aura cosmica', particle: 'minecraft:portal+minecraft:end_rod', color: 'morado' },
  { id: 'aura-bruja', slot: 'aura', name: 'Aura de bruja', particle: 'minecraft:witch+minecraft:enchant', color: 'morado' },
  { id: 'aura-fiesta', slot: 'aura', name: 'Aura de fiesta', particle: 'minecraft:firework+minecraft:note', color: 'oro' },
  { id: 'aura-navidad', slot: 'aura', name: 'Aura navidena', particle: 'minecraft:snowflake+minecraft:happy_villager+minecraft:firework', color: 'blanco' },
  { id: 'aura-escarcha', slot: 'aura', name: 'Aura de escarcha', particle: 'minecraft:snowflake+minecraft:cloud', color: 'cian' }
);

function bbmodel(cubes) {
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
  const out = ['-- Bonth: generado por Bonth Launcher'];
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
      const parts = Object.entries(e.parts).map(([k, v]) => `${k}={${v.map(track).join(',')}}`).join(',');
      return `  {name="${e.name}",item="${e.item}",dur=${e.dur},loop=${e.loop},parts={${parts}}}`;
    }).join(',\n');
    out.push(`local EMOTES = {\n${data}\n}
local VP = { Head = vanilla_model.HEAD, Body = vanilla_model.BODY, RightArm = vanilla_model.RIGHT_ARM, LeftArm = vanilla_model.LEFT_ARM, RightLeg = vanilla_model.RIGHT_LEG, LeftLeg = vanilla_model.LEFT_LEG }
local active, clock = nil, 0
local function ang(tr, tt) return tr[1] + tr[2] * math.sin(2 * math.pi * tr[3] * tt + tr[4]) + tr[5] * tt end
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
const PARTICLES = ['minecraft:flame', 'minecraft:soul_fire_flame', 'minecraft:end_rod', 'minecraft:heart', 'minecraft:snowflake', 'minecraft:note', 'minecraft:totem_of_undying', 'minecraft:enchant', 'minecraft:happy_villager', 'minecraft:witch', 'minecraft:dragon_breath', 'minecraft:electric_spark', 'minecraft:firework', 'minecraft:portal', 'minecraft:cloud', 'minecraft:soul', 'minecraft:crit'];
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
      const f = q.from.map(r2), t = q.to.map(r2);
      // Skin slim: el brazo mide 3 px en vez de 4, asi que lo que va en el brazo se acerca 1 px por el lado de afuera.
      if (slim && q.part === 'RightArm') t[0] = Math.max(f[0] + 0.4, t[0] - 1);
      if (slim && q.part === 'LeftArm') f[0] = Math.min(t[0] - 0.4, f[0] + 1);
      cubes.push({ p: q.part, f, t, c: hexOf(q.color), ...(slot === 'cape' ? { k: 1 } : {}), ...(q.spin ? { s: Math.round(q.spin * 10) / 10 } : {}), ...(q.bob ? { b: q.bob } : {}) });
    }
  }
  const emotes = (emoteIds || []).map(id => allEmotes().find(e => e.id === id)).filter(Boolean).slice(0, 8)
    .map(e => ({ id: e.id, name: e.name, dur: e.dur, loop: !!e.loop, parts: e.parts }));
  return { cubes: cubes.slice(0, 500), particle, emotes, cape };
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

module.exports = { hexOf, PARTS, HEX, PARTICLES, lookData, ITEMS, SLOTS, EMOTES, allEmotes, setCustomEmotes, cleanEmote, bbCubes, TEX, build, script };
