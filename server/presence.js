// Servidor de Bonth Client (Node 18+, sin dependencias).  Ejecuta:  node presence.js
//
// Variables de entorno:
//   OWNERS=TuNombreDeMinecraft        owner(s) que pueden publicar modelos y emotes nuevos (separados por coma). Vacio = nadie.
//   PORT=3000                         puerto
//   DATA_FILE=/ruta/data.json         donde se guardan las cosas del owner (opcional)
//
// Seguridad:
//  - Todo lo que se escribe exige haber demostrado ser ese jugador ante Mojang (sessionserver hasJoined). Nadie puede usar el nombre de otro.
//  - Los jugadores normales solo ELIGEN items del catalogo (los de Bonth y los que publique el owner). No pueden subir contenido.
//  - Solo el owner puede publicar contenido nuevo (/catalog). Todo se valida y se limita.
//  - Todo vive en memoria; solo el contenido del owner se guarda en DATA_FILE.
const http = require('http');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const PORT = process.env.PORT || 3000;
const SESSION_URL = process.env.SESSION_URL || 'https://sessionserver.mojang.com';
const DATA_FILE = process.env.DATA_FILE || path.join(__dirname, 'data.json');
const OWNERS = new Set((process.env.OWNERS || '').split(',').map(s => s.trim().toLowerCase()).filter(Boolean));
const RE = /^[A-Za-z0-9_]{3,16}$/;
const PARTS = ['Head', 'Body', 'RightArm', 'LeftArm', 'RightLeg', 'LeftLeg'];
const PARTICLES = ['minecraft:flame', 'minecraft:soul_fire_flame', 'minecraft:end_rod', 'minecraft:heart', 'minecraft:snowflake', 'minecraft:note', 'minecraft:totem_of_undying', 'minecraft:enchant', 'minecraft:happy_villager', 'minecraft:witch', 'minecraft:electric_spark', 'minecraft:firework', 'minecraft:portal', 'minecraft:cloud', 'minecraft:soul', 'minecraft:crit'];
const key = n => String(n).toLowerCase();
const rnd = n => crypto.randomBytes(n).toString('hex');

// ---------- catalogo ----------
const num = (v, lim) => { v = Number(v); return Number.isFinite(v) ? Math.max(-lim, Math.min(lim, Math.round(v * 100) / 100)) : 0; };
const cleanName = (s, fallback) => String(s || fallback).replace(/[^\p{L}\p{N} _-]/gu, '').slice(0, 24).trim() || fallback;

function cleanItem(raw) {
  if (!raw || typeof raw !== 'object') throw new Error('item');
  const id = String(raw.id || '');
  if (!/^owner:[a-z0-9_-]{1,40}$/.test(id)) throw new Error('id de item');
  const cubes = (Array.isArray(raw.cubes) ? raw.cubes : []).slice(0, 5000).filter(c => c && PARTS.includes(c.p) && Array.isArray(c.f) && Array.isArray(c.t) && c.f.length === 3 && c.t.length === 3)
    .map(c => ({ p: c.p, f: c.f.map(v => num(v, 64)), t: c.t.map(v => num(v, 64)), c: /^#[0-9a-fA-F]{6}$/.test(c.c) ? c.c : '#9696a5' }));
  const particle = PARTICLES.includes(raw.particle) ? raw.particle : null;
  if (!cubes.length && !particle) throw new Error('item vacio');
  return { id, slot: ['hat', 'face', 'back', 'gloves', 'shoes', 'aura'].includes(raw.slot) ? raw.slot : 'hat', name: cleanName(raw.name, 'Item'), cubes, particle };
}

function cleanEmote(raw) {
  if (!raw || typeof raw !== 'object' || !raw.parts || typeof raw.parts !== 'object') throw new Error('emote');
  const id = String(raw.id || '');
  if (!/^owner:[a-z0-9_-]{1,40}$/.test(id)) throw new Error('id de emote');
  const parts = {};
  for (const [k, tr] of Object.entries(raw.parts)) {
    if (!PARTS.includes(k) || !Array.isArray(tr)) continue;
    parts[k] = [0, 1, 2].map(i => { const t = Array.isArray(tr[i]) ? tr[i] : []; return [0, 1, 2, 3, 4].map(j => num(t[j], 3600)); });
  }
  if (!Object.keys(parts).length) throw new Error('emote sin partes');
  return { id, name: cleanName(raw.name, 'Emote'), dur: Math.max(0.5, Math.min(30, Number(raw.dur) || 3)), loop: !!raw.loop, parts };
}

let builtin = { items: [], emotes: [] };
try { builtin = JSON.parse(fs.readFileSync(path.join(__dirname, 'builtin.json'), 'utf8')); } catch { console.log('Aviso: falta builtin.json (ejecuta node launcher/export-builtin.js)'); }
let owned = { items: [], emotes: [] };
try { owned = JSON.parse(fs.readFileSync(DATA_FILE, 'utf8')); } catch {}

// ---------- codigos y accesos ----------
// codes: CODIGO -> { items:[ids], emotes:[ids], max (0 = sin limite), used:[nombres] }   grants: nombre -> { items:[], emotes:[] }
const CODES_FILE = process.env.CODES_FILE || path.join(__dirname, 'codes.json');
let store = { codes: {}, grants: {} };
try { store = { codes: {}, grants: {}, ...JSON.parse(fs.readFileSync(CODES_FILE, 'utf8')) }; } catch {}
// Codigos que siempre existen (se crean solos al iniciar el servidor si faltan).
const FIXED_CODES = { EARLYTESTER: { items: ['capa-early-tester'], emotes: [], max: 0 } };
const saveStore = () => { try { fs.writeFileSync(CODES_FILE, JSON.stringify(store)); } catch (e) { console.log('No se pudieron guardar los codigos', e.message); } };
const normCode = c => String(c || '').toUpperCase().replace(/[^A-Z0-9_-]/g, '').slice(0, 24);
const grantOf = k => store.grants[k] || { items: [], emotes: [] };
const fails = new Map(); // nombre -> { n, at } intentos fallidos de codigos

for (const [code, c] of Object.entries(FIXED_CODES)) {
  const old = store.codes[code];
  store.codes[code] = { items: c.items, emotes: c.emotes, max: c.max, used: old ? old.used : [] };
}
saveStore();

let catalogVersion = 1;
const items = new Map(), emoteMap = new Map();
function rebuildCatalog() {
  items.clear(); emoteMap.clear();
  for (const i of builtin.items) items.set(i.id, i);
  for (const e of builtin.emotes) emoteMap.set(e.id, e);
  for (const i of owned.items) { try { const c = cleanItem(i); items.set(c.id, c); } catch {} }
  for (const e of owned.emotes) { try { const c = cleanEmote(e); emoteMap.set(c.id, c); } catch {} }
  catalogVersion++; lookCache.clear();
}

// ---------- estado ----------
const online = new Map();      // nombre -> { name, playing, at }
const selections = new Map();  // nombre -> { equipped, emotes, v }
const emotes = new Map();      // nombre -> { id, at }
const challenges = new Map();  // serverId -> { name, at }
const sessions = new Map();    // token -> { name, at }
const rate = new Map();        // nombre -> { n, at }
const lookCache = new Map();
const TTL = 70000, SESSION_TTL = 12 * 3600e3;
let counter = 1;
rebuildCatalog();

function resolve(sel) {
  const cubes = []; let particle = null, cape = false;
  for (const id of Object.values(sel.equipped)) {
    const it = items.get(id);
    if (!it) continue;
    if (it.slot === 'cape') cape = true;
    for (const c of it.cubes || []) if (cubes.length < 5000) cubes.push({ p: c.p, ...(c.v ? { v: c.v } : { f: c.f, t: c.t }), c: c.c, ...(it.slot === 'cape' ? { k: 1 } : {}), ...(c.s ? { s: c.s } : {}), ...(c.b ? { b: c.b } : {}), ...(c.m ? { m: c.m } : {}) });
    if (it.particle) particle = it.particle;
  }
  const em = sel.emotes.map(id => emoteMap.get(id)).filter(Boolean).slice(0, 8).map(e => ({ id: e.id, name: e.name, dur: e.dur, loop: !!e.loop, parts: e.parts }));
  return { cubes, particle, cape, emotes: em };
}
function lookOf(k) {
  const sel = selections.get(k);
  if (!sel) return null;
  const c = lookCache.get(k);
  if (c && c.v === sel.v) return c;
  const out = { v: (sel.v * 7919 + catalogVersion) % 2147483647, look: resolve(sel) };
  lookCache.set(k, { v: sel.v, ...out });
  return out;
}

// ---------- http ----------
const readBody = req => new Promise((ok, bad) => { let raw = ''; req.on('data', d => { raw += d; if (raw.length > 1500000) { bad(new Error('grande')); req.destroy(); } }); req.on('end', () => ok(raw)); req.on('error', bad); });
const authed = req => { const m = /^Bearer ([0-9a-f]{48})$/.exec(req.headers.authorization || ''); const s = m && sessions.get(m[1]); return s && Date.now() - s.at < SESSION_TTL ? s : null; };
function limited(name) { const k = key(name), now = Date.now(); let r = rate.get(k); if (!r || now - r.at > 60000) r = { n: 0, at: now }; r.n++; rate.set(k, r); return r.n > 90; }

http.createServer(async (req, res) => {
  const reply = (code, body) => { res.writeHead(code, { 'Content-Type': 'application/json' }); res.end(JSON.stringify(body)); };
  try {
    const url = new URL(req.url, 'http://x');
    if (req.method === 'GET' && url.pathname === '/players') {
      const names = (url.searchParams.get('names') || '').split(',').filter(n => RE.test(n)).slice(0, 200);
      const have = Object.fromEntries((url.searchParams.get('have') || '').split(',').map(x => x.split(':')).filter(x => x.length === 2));
      const out = {};
      for (const n of names) {
        const l = lookOf(key(n)), e = emotes.get(key(n));
        const u = online.get(key(n)), isBonth = !!(l || e || (u && Date.now() - u.at < TTL * 5));
        if (!isBonth) continue;
        out[key(n)] = { bonth: true, v: l ? l.v : 0, look: l && String(l.v) !== have[key(n)] ? l.look : undefined, emote: e && Date.now() - e.at < 60000 ? { id: e.id, age: Date.now() - e.at } : null };
      }
      return reply(200, { players: out });
    }
    if (req.method === 'GET') return reply(200, { ok: true, online: [...online.values()].filter(u => Date.now() - u.at < TTL).length, owners: OWNERS.size });
    if (req.method !== 'POST') return reply(404, { error: 'no' });
    const b = JSON.parse(await readBody(req) || '{}');

    // --- identidad: el launcher le dice a Mojang "entre a este servidor" y aqui se comprueba ---
    if (url.pathname === '/auth/challenge') {
      if (!RE.test(b.name)) return reply(400, { error: 'nombre' });
      if (challenges.size > 5000) challenges.clear();
      const serverId = rnd(20);
      challenges.set(serverId, { name: key(b.name), at: Date.now() });
      return reply(200, { serverId });
    }
    if (url.pathname === '/auth/login') {
      const c = challenges.get(String(b.serverId));
      challenges.delete(String(b.serverId));
      if (!c || Date.now() - c.at > 60000 || c.name !== key(b.name)) return reply(401, { error: 'reto' });
      const r = await fetch(`${SESSION_URL}/session/minecraft/hasJoined?username=${encodeURIComponent(b.name)}&serverId=${encodeURIComponent(b.serverId)}`, { signal: AbortSignal.timeout(8000) });
      if (r.status !== 200) return reply(401, { error: 'mojang' });
      const j = await r.json();
      if (key(j.name) !== c.name) return reply(401, { error: 'nombre' });
      if (sessions.size > 5000) sessions.clear();
      const token = rnd(24);
      sessions.set(token, { name: j.name, at: Date.now() });
      return reply(200, { token, name: j.name, owner: OWNERS.has(key(j.name)) });
    }

    // --- todo lo demas exige sesion verificada ---
    const who = authed(req);
    if (!who) return reply(401, { error: 'sin sesion' });
    if (limited(who.name)) return reply(429, { error: 'demasiado rapido' });
    const k = key(who.name);

    if (url.pathname === '/sync') {
      online.set(k, { name: who.name, playing: b.playing ? String(b.playing).slice(0, 30) : null, at: Date.now() });
      const out = {};
      for (const f of (Array.isArray(b.friends) ? b.friends : []).slice(0, 200)) {
        const u = RE.test(f) && online.get(key(f));
        out[key(f)] = u && Date.now() - u.at < TTL ? { online: true, playing: u.playing } : { online: false };
      }
      return reply(200, { friends: out });
    }
    if (url.pathname === '/look') {
      // solo ids del catalogo: nadie puede subir contenido propio por aqui
      const eq = {}, gr = grantOf(k), own = OWNERS.has(k);
      const okItem = id => { const it = items.get(id); return !!it && (!it.excl || own || gr.items.includes(id)); };
      const okEmote = id => { const e = emoteMap.get(id); return !!e && (!e.excl || own || gr.emotes.includes(id)); };
      for (const [slot, id] of Object.entries(b.equipped && typeof b.equipped === 'object' ? b.equipped : {}).slice(0, 8)) if (typeof id === 'string' && okItem(id)) eq[String(slot).slice(0, 12)] = id;
      const em = (Array.isArray(b.emotes) ? b.emotes : []).filter(id => typeof id === 'string' && okEmote(id)).slice(0, 8);
      if (selections.size > 5000) selections.delete(selections.keys().next().value);
      selections.set(k, { equipped: eq, emotes: em, v: counter++ });
      return reply(200, { ok: true, items: Object.keys(eq).length, emotes: em.length });
    }
    if (url.pathname === '/grants') return reply(200, { ...grantOf(k), owner: OWNERS.has(k) });
    if (url.pathname === '/claim') {
      const f = fails.get(k);
      if (f && Date.now() - f.at < 600000 && f.n >= 8) return reply(429, { error: 'demasiados intentos' });
      const code = normCode(b.code), c = store.codes[code];
      const fail = msg => { const r = f && Date.now() - f.at < 600000 ? f : { n: 0, at: Date.now() }; r.n++; fails.set(k, r); return reply(404, { error: msg }); };
      if (!code || !c) return fail('codigo invalido');
      if (c.used.includes(k)) return reply(409, { error: 'ya lo reclamaste' });
      if (c.max > 0 && c.used.length >= c.max) return reply(410, { error: 'codigo agotado' });
      c.used.push(k);
      const g = grantOf(k);
      g.items = [...new Set([...g.items, ...c.items])]; g.emotes = [...new Set([...g.emotes, ...c.emotes])];
      store.grants[k] = g; saveStore();
      return reply(200, { ok: true, items: c.items, emotes: c.emotes });
    }
    if (url.pathname.startsWith('/codes/')) {
      if (!OWNERS.has(k)) return reply(403, { error: 'solo el owner' });
      if (url.pathname === '/codes/list') return reply(200, { codes: Object.entries(store.codes).map(([code, c]) => ({ code, items: c.items, emotes: c.emotes, max: c.max, used: c.used.length })) });
      if (url.pathname === '/codes/delete') { delete store.codes[normCode(b.code)]; saveStore(); return reply(200, { ok: true }); }
      if (url.pathname === '/codes/save') {
        const code = normCode(b.code) || rnd(4).toUpperCase();
        const its = (Array.isArray(b.items) ? b.items : []).filter(id => typeof id === 'string' && items.has(id)).slice(0, 60);
        const ems = (Array.isArray(b.emotes) ? b.emotes : []).filter(id => typeof id === 'string' && emoteMap.has(id)).slice(0, 60);
        if (!its.length && !ems.length) return reply(400, { error: 'elige al menos un cosmetico o emote' });
        const old = store.codes[code];
        store.codes[code] = { items: its, emotes: ems, max: Math.max(0, Math.min(100000, Number(b.max) || 0)), used: old ? old.used : [] };
        saveStore();
        return reply(200, { ok: true, code });
      }
    }
    if (url.pathname === '/emote') {
      if (b.id) emotes.set(k, { id: String(b.id).slice(0, 60), at: Date.now() }); else emotes.delete(k);
      return reply(200, { ok: true });
    }
    if (url.pathname === '/catalog') {
      if (!OWNERS.has(k)) return reply(403, { error: 'solo el owner' });
      const ni = [], ne = [];
      for (const i of (Array.isArray(b.items) ? b.items : []).slice(0, 200)) { try { ni.push(cleanItem(i)); } catch {} }
      for (const e of (Array.isArray(b.emotes) ? b.emotes : []).slice(0, 60)) { try { ne.push(cleanEmote(e)); } catch {} }
      owned = { items: ni, emotes: ne };
      try { fs.writeFileSync(DATA_FILE, JSON.stringify(owned)); } catch (e) { console.log('No se pudo guardar', e.message); }
      rebuildCatalog();
      return reply(200, { ok: true, items: ni.length, emotes: ne.length });
    }
    reply(404, { error: 'no' });
  } catch { reply(400, { error: 'peticion' }); }
}).listen(PORT, () => console.log(`Servidor de Bonth en el puerto ${PORT}. Owners: ${[...OWNERS].join(', ') || '(ninguno)'}`));

setInterval(() => {
  const now = Date.now();
  for (const [k, u] of online) if (now - u.at > TTL * 5) online.delete(k);
  for (const [k, e] of emotes) if (now - e.at > 120000) emotes.delete(k);
  for (const [k, c] of challenges) if (now - c.at > 60000) challenges.delete(k);
  for (const [k, s] of sessions) if (now - s.at > SESSION_TTL) sessions.delete(k);
  for (const [k, r] of rate) if (now - r.at > 120000) rate.delete(k);
}, 60000);
