// Servidor de Bonth Client (Node 18+, sin dependencias).  Ejecuta:  node presence.js
//
// Variables de entorno:
//   OWNERS=TuNombreDeMinecraft        owner(s) que pueden publicar modelos y emotes nuevos (separados por coma). Vacio = nadie.
//   PORT=3000                         puerto
//   DATA_FILE=/ruta/data.json         donde se guardan las cosas del owner (opcional)
//   GIST_ID / GITHUB_TOKEN            Gist privado con admin.json (monedas, codigos, regalos) y state.json (compras). Ver LEEME-TIENDA.md
//   PAYPAL_CLIENT_ID / PAYPAL_SECRET  pagos con PayPal (monedas y Bonth+). Sin ellos los pagos quedan en modo de prueba. Ver LEEME-PAYPAL.md
//   PAYPAL_MODE=live                  cobrar de verdad. Cualquier otro valor (o vacio) = sandbox de PayPal (dinero de mentira para probar)
//   SITE_URL=https://bonthclient.site a donde vuelve el jugador despues de pagar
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

// ---------- Bonth Coins, tienda, codigos y accesos ----------
// Lo que escribe el OWNER (monedas que da, codigos y regalos) vive en admin.json: el launcher no puede crear codigos ni monedas.
// Lo que escribe el SERVIDOR (compras, codigos usados, gastos) vive en state.json.
// Con GIST_ID + GITHUB_TOKEN los dos se guardan en un Gist privado de GitHub (no se pierden cuando Render reinicia el servidor).
//   admin.json: { coins: { nombre: total_dado }, grants: { nombre: { items, emotes } }, codes: { CODIGO: { items, emotes, coins, max } } }
//   state.json: { uses: { CODIGO: [nombres] }, bought: { nombre: { items, emotes } }, codeCoins: { nombre: n }, spent: { nombre: n }, log: [...] }
const GIST_ID = process.env.GIST_ID || '', GH_TOKEN = process.env.GITHUB_TOKEN || '';
const STATE_FILE = process.env.STATE_FILE || path.join(__dirname, 'state.json');
const ADMIN_FILE = process.env.ADMIN_FILE || path.join(__dirname, 'admin.json');
let admin = { coins: {}, grants: {}, codes: {}, plus: {} };
let state = { uses: {}, bought: {}, codeCoins: {}, spent: {}, log: [], seen: {}, social: { friends: {}, req: {}, chats: {}, read: {} } };
let STORE = { items: {}, emotes: {}, bundles: [], packs: [], featured: [], sections: [] };
// Promociones con fecha de fin (store.json "expira": id -> fecha ISO). Pasada la fecha, el pack/seccion/destacado ya no sale.
const expired = id => { const t = STORE.expira && STORE.expira[id]; return !!t && Date.now() >= Date.parse(t); };
try { STORE = { ...STORE, ...JSON.parse(fs.readFileSync(path.join(__dirname, 'store.json'), 'utf8')) }; } catch (e) { console.log('Aviso: store.json invalido', e.message); }
const normCode = c => String(c || '').toUpperCase().replace(/[^A-Z0-9_-]/g, '').slice(0, 24);
const lowerKeys = o => Object.fromEntries(Object.entries(o && typeof o === 'object' ? o : {}).filter(([k]) => !k.startsWith('_')).map(([k, v]) => [key(k), v]));
let adminVer = 0;
function setAdmin(a) {
  a = a && typeof a === 'object' ? a : {};
  const codes = {};
  for (const [c, v] of Object.entries(a.codes || {})) if (!c.startsWith('_') && v && typeof v === 'object') codes[normCode(c)] = { items: Array.isArray(v.items) ? v.items.map(String) : [], emotes: Array.isArray(v.emotes) ? v.emotes.map(String) : [], coins: Math.max(0, Math.min(1e6, Number(v.coins) || 0)), max: Math.max(0, Number(v.max) || 0) };
  if (!codes.EARLYTESTER) codes.EARLYTESTER = { items: ['capa-early-tester'], emotes: [], coins: 0, max: 0 };
  admin = { coins: lowerKeys(a.coins), grants: lowerKeys(a.grants), codes, plus: lowerKeys(a.plus), cuentas: Object.fromEntries(Object.entries(lowerKeys(a.cuentas)).map(([k, v]) => [k.replace(/-/g, ''), key(v)])) };
  adminVer++;
}

// ---------- Bonth+ ----------
// admin.json "plus": { nombre: valor }. Valor puede ser:
//   "permanente"                 -> para siempre
//   "2027-01-12"                 -> hasta esa fecha (se quita sola)
//   { "meses": 1 } / { "dias": 15 } -> ese tiempo contado desde que el servidor lo ve por primera vez
//   { "desde": "2026-12-12", "hasta": "2027-01-12" } (o "hasta": "permanente")
// El servidor recuerda cuando empezo cada uno (state.plusStart) para el color del + (cambia cada mes, 12 colores).
const DAY = 864e5, MONTH = 30 * DAY;
function plusAdmin(k) {
  const v = A().plus[k];
  if (v === undefined || v === null || v === false || v === '') return { active: false };
  const ps = state.plusStart ||= {};
  if (!ps[k]) { ps[k] = Date.now(); saveState(); }
  let since = ps[k], until = null;
  const perm = x => typeof x === 'string' && /^(perm|siempre|forever|true)/i.test(x.trim());
  if (v === true || perm(v)) until = null;
  else if (typeof v === 'string') { until = Date.parse(v.length === 10 ? v + 'T23:59:59Z' : v); if (!Number.isFinite(until)) return { active: false }; }
  else if (typeof v === 'object') {
    if (v.desde || v.since) { const d = Date.parse(v.desde || v.since); if (Number.isFinite(d)) since = d; }
    const h = v.hasta ?? v.until;
    if (h !== undefined) { if (perm(h)) until = null; else { until = Date.parse(String(h).length === 10 ? h + 'T23:59:59Z' : h); if (!Number.isFinite(until)) return { active: false }; } }
    else if (v.meses || v.months) until = since + Math.max(0, Number(v.meses || v.months)) * MONTH;
    else if (v.dias || v.days) until = since + Math.max(0, Number(v.dias || v.days)) * DAY;
    else if (v.permanente || v.permanent) until = null;
  }
  if (until !== null && Date.now() > until) return { active: false, expired: true };
  const months = Math.max(1, Math.min(12, Math.floor((Date.now() - since) / MONTH) + 1));
  return { active: true, months, since, until, permanent: until === null };
}
// Bonth+ comprado con PayPal (state.paidPlus: nombre -> fecha en que se acaba). Se suma a lo que des en admin.json.
function plusOf(k) {
  const a = plusAdmin(k), paid = Number(state.paidPlus && state.paidPlus[k]) || 0;
  if (paid <= Date.now() || (a.active && a.permanent)) return a;
  if (a.active) return { ...a, until: Math.max(a.until, paid) };
  const ps = state.plusStart ||= {};
  if (!ps[k] || a.expired) { ps[k] = paid - MONTH; saveState(); }
  const since = ps[k], months = Math.max(1, Math.min(12, Math.floor((Date.now() - since) / MONTH) + 1));
  return { active: true, months, since, until: paid, permanent: false };
}
const PLUS_DISCOUNT = 0.15, PLUS_WHEEL = 16, FREE_EVERY = 14 * DAY;
const wheelMax = k => plusOf(k).active ? PLUS_WHEEL : 8;
// Cosmeticos solo de Bonth+ (store.json "plus.exclusive") y el regalo cada 2 semanas (store.json "plus.biweekly", en orden).
const plusExclusive = () => Array.isArray(STORE.plus && STORE.plus.exclusive) ? STORE.plus.exclusive.map(String) : [];
setAdmin({});
const gh = (method, body) => fetch(`https://api.github.com/gists/${GIST_ID}`, { method, signal: AbortSignal.timeout(10000),
  headers: { Authorization: `Bearer ${GH_TOKEN}`, Accept: 'application/vnd.github+json', 'User-Agent': 'bonth-server', ...(body ? { 'Content-Type': 'application/json' } : {}) }, body: body ? JSON.stringify(body) : undefined });
async function loadData(first) {
  if (GIST_ID && GH_TOKEN) {
    try {
      const r = await gh('GET'); if (!r.ok) throw new Error('gist ' + r.status);
      const g = await r.json(), f = g.files || {};
      const txt = async x => (x && x.truncated && x.raw_url ? (await fetch(x.raw_url, { headers: { Authorization: `Bearer ${GH_TOKEN}` } })).text() : x && x.content);
      if (f['admin.json']) setAdmin(JSON.parse(await txt(f['admin.json'])));
      if (first && f['state.json']) state = { ...state, ...JSON.parse(await txt(f['state.json'])) };
      return;
    } catch (e) { console.log('No se pudo leer el Gist', e.message); }
  }
  try { setAdmin(JSON.parse(fs.readFileSync(ADMIN_FILE, 'utf8'))); } catch {}
  if (first) try { state = { ...state, ...JSON.parse(fs.readFileSync(STATE_FILE, 'utf8')) }; } catch {}
}
let saveTimer = null;
function saveState() {
  try { fs.writeFileSync(STATE_FILE, JSON.stringify(state)); } catch {}
  if (!(GIST_ID && GH_TOKEN) || saveTimer) return;
  saveTimer = setTimeout(async () => { saveTimer = null; try { const r = await gh('PATCH', { files: { 'state.json': { content: JSON.stringify(state, null, 1) }, 'balances.json': { content: JSON.stringify(balances(), null, 1) } } }); if (!r.ok) console.log('No se pudo guardar en el Gist', r.status); } catch (e) { console.log('No se pudo guardar en el Gist', e.message); } }, 8000);
}
const ready = loadData(true).then(() => {
  // codigos y regalos viejos (codes.json de antes) pasan al estado nuevo
  try { const old = JSON.parse(fs.readFileSync(path.join(__dirname, 'codes.json'), 'utf8')); for (const [k, g] of Object.entries(old.grants || {})) { const b = state.bought[k] ||= { items: [], emotes: [] }; b.items = [...new Set([...b.items, ...(g.items || [])])]; b.emotes = [...new Set([...b.emotes, ...(g.emotes || [])])]; } } catch {}
});
setInterval(() => loadData(false).catch(() => {}), 60000); // el owner edita admin.json y en 1 minuto ya vale
// ---------- cuentas por UUID ----------
// Todo (monedas, cosmeticos, Bonth+, amigos, compras...) se guarda bajo una llave FIJA por cuenta de Minecraft: el nombre con el que entro
// la primera vez (o "u-<uuid>" si ese nombre ya era de otra cuenta). Si alguien se cambia el nombre, su UUID sigue siendo el mismo y conserva todo.
//   state.ids: uuid -> llave   state.keyOwner: llave -> uuid   state.byName: nombre actual -> llave
// En admin.json se puede escribir el nombre actual, el nombre viejo (la llave) o el UUID. "cuentas": { "<uuid o nombre nuevo>": "<nombre viejo>" }
// une a quien ya se habia cambiado el nombre antes de que esto existiera.
const normUuid = u => String(u || '').toLowerCase().replace(/[^0-9a-f]/g, '');
const looksUuid = x => /^[0-9a-f]{8}-?[0-9a-f]{4}-?[0-9a-f]{4}-?[0-9a-f]{4}-?[0-9a-f]{12}$/i.test(String(x || ''));
let idsVer = 0;
function acctKey(uuid, name) {
  const u = normUuid(uuid), n = key(name);
  state.ids ||= {}; state.keyOwner ||= {}; state.byName ||= {};
  if (u.length !== 32) return kOf(n); // sesiones viejas de la web (sin uuid): por el nombre actual
  let k = state.ids[u], changed = false;
  if (!k) {
    const alias = admin.cuentas[u] || admin.cuentas[n], want = alias || n;
    k = state.keyOwner[want] && state.keyOwner[want] !== u ? 'u-' + u : want;
    state.ids[u] = k; state.keyOwner[k] = u; changed = true;
  }
  if (state.byName[n] !== k) { // nombre nuevo (o primera vez): el indice de nombres apunta a esta cuenta
    for (const [nm, kk] of Object.entries(state.byName)) if (kk === k) delete state.byName[nm];
    state.byName[n] = k; changed = true;
  }
  if (changed) { idsVer++; saveState(); }
  return k;
}
// Llave de un nombre escrito por alguien (amigos, regalos, jugadores del mundo): manda quien tiene ese nombre AHORA.
// Si el nombre es la llave de una cuenta que ya se lo cambio, no es de nadie (asi otro jugador con ese nombre no hereda sus cosas).
function kOf(name) {
  const n = key(name), bn = state.byName || {}, ko = state.keyOwner || {};
  if (bn[n]) return bn[n];
  return ko[n] ? '~' + n : n;
}
// admin.json escrito por el owner (nombres viejos, nuevos o UUID) -> por cuenta
function adminKeyOf(x) {
  if (looksUuid(x)) { const u = normUuid(x); return (state.ids || {})[u] || 'u-' + u; }
  if ((state.keyOwner || {})[x]) return x;
  return ((state.byName || {})[x]) || x;
}
let admRes = null, admResVer = '';
function A() {
  const v = adminVer + ':' + idsVer;
  if (admRes && admResVer === v) return admRes;
  const coins = {}, grants = {}, plus = {};
  for (const [x, c] of Object.entries(admin.coins)) { const k = adminKeyOf(x); coins[k] = (Number(coins[k]) || 0) + (Number(c) || 0); }
  for (const [x, g] of Object.entries(admin.grants)) { const k = adminKeyOf(x), o = grants[k] ||= { items: [], emotes: [] }; if (g && typeof g === 'object') { o.items.push(...(Array.isArray(g.items) ? g.items : [])); o.emotes.push(...(Array.isArray(g.emotes) ? g.emotes : [])); } }
  for (const [x, p] of Object.entries(admin.plus)) plus[adminKeyOf(x)] = p;
  admRes = { coins, grants, plus }; admResVer = v;
  return admRes;
}
const isOwner = k => OWNERS.has(k) || OWNERS.has(key(((state.seen || {})[k] || {}).name || '-')) || OWNERS.has((state.keyOwner || {})[k] || '-');
const coinsOf = k => Math.max(0, (Number(A().coins[k]) || 0) + (Number(state.codeCoins[k]) || 0) + (Number(state.paidCoins && state.paidCoins[k]) || 0) - (Number(state.spent[k]) || 0));
const grantOf = k => {
  const a = A().grants[k] || {}, b = state.bought[k] || {};
  const px = plusOf(k).active ? plusExclusive() : [];
  return { items: [...new Set([...(a.items || []), ...(b.items || []), ...px.filter(x => items.has(x))])], emotes: [...new Set([...(a.emotes || []), ...(b.emotes || []), ...px.filter(x => emoteMap.has(x))])] };
};
// Copia de solo lectura en el Gist (balances.json): cuantas monedas tiene cada jugador ahora, cuanto le diste y cuanto gasto.
function balances() {
  const names = new Set([...Object.keys(A().coins), ...Object.keys(state.spent || {}), ...Object.keys(state.codeCoins || {}), ...Object.keys(state.paidCoins || {})]);
  const out = { _ayuda: 'Solo para ver (lo escribe el servidor). Para dar monedas edita admin.json > coins.', actualizado: new Date().toISOString(), jugadores: {} };
  for (const k of [...names].sort()) out.jugadores[(state.seen && state.seen[k] && state.seen[k].name) || k] = { tiene: coinsOf(k), dadas: Number(A().coins[k]) || 0, deCodigos: Number(state.codeCoins[k]) || 0, compradas: Number(state.paidCoins && state.paidCoins[k]) || 0, gastadas: Number(state.spent[k]) || 0, plus: plusOf(k).active };
  return out;
}
const fails = new Map(); // nombre -> { n, at } intentos fallidos de codigos
// Usuarios del cliente: el launcher pregunta /grants al abrir y cada 2 minutos; asi se sabe quien lo tiene y quien esta conectado.
async function touch(k, name) {
  await ready; state.seen ||= {};
  const now = Date.now(), sv = state.seen[k], o = online.get(k);
  online.set(k, { name, playing: o ? o.playing : null, at: now });
  if (!sv || now - sv.last > 3600e3 || sv.name !== name) { state.seen[k] = { name, first: sv ? sv.first : now, last: now }; saveState(); } else sv.last = now; // nombre nuevo: se ve al instante
}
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
    for (const c of it.cubes || []) if (cubes.length < 8000) cubes.push({ p: c.p, ...(c.v ? { v: c.v } : { f: c.f, t: c.t }), c: c.c, ...(it.slot === 'cape' ? { k: 1 } : c.k === 2 ? { k: 2 } : {}), ...(c.s ? { s: c.s } : {}), ...(c.b ? { b: c.b } : {}), ...(c.m ? { m: c.m } : {}), ...(c.n ? { a: c.a, n: c.n, ...(c.d ? { d: c.d } : {}) } : {}), ...(Array.isArray(c.w) ? { w: c.w.slice(0, 13).map(Number) } : {}), ...(typeof c.x === 'string' && /^[a-z0-9-]{1,40}:\d{1,2}:\d{2,5}$/.test(c.x) ? { x: c.x } : {}) });
    if (it.particle) particle = it.particle;
  }
  const em = sel.emotes.map(id => emoteMap.get(id)).filter(Boolean).slice(0, PLUS_WHEEL).map(e => ({ id: e.id, name: e.name, dur: e.dur, loop: !!e.loop, parts: e.parts, ...(e.intro ? { intro: e.intro } : {}), ...(e.props ? { pal: e.pal, props: e.props } : {}), ...(e.variants ? { variants: e.variants } : {}), ...(e.rcube ? { rcube: 1 } : {}) })); // intro y objetos (Saxophone)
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
// Sesiones de la web (bonthclient.site): duran 30 dias y se guardan (solo el hash del token) para que no se pierdan cuando Render reinicia.
const WEB_TTL = 30 * 864e5;
const hashTok = t => crypto.createHash('sha256').update(String(t)).digest('hex');
function webSession(token) {
  const ws = state.webSessions || {}, h = hashTok(token), s = ws[h];
  if (!s) return null;
  if (Date.now() - s.at > WEB_TTL) { delete ws[h]; saveState(); return null; }
  return { name: s.name, uuid: s.uuid, at: Date.now(), web: true };
}
const authed = req => {
  const m = /^Bearer ([0-9a-f]{48})$/.exec(req.headers.authorization || ''); if (!m) return null;
  const s = sessions.get(m[1]);
  if (s && Date.now() - s.at < SESSION_TTL) return s;
  return webSession(m[1]);
};
// Inicio de sesion en la web con el launcher: la web pide un codigo, el launcher lo confirma con su sesion y la web recoge su token.
const webLogins = new Map(); // codigo -> { at, token?, name? }
// ---------- PayPal (Orders v2, sin dependencias) ----------
// El precio y lo que se da SIEMPRE salen de store.json en el servidor: el navegador solo dice "pack 2" o "plus".
// La compra se da UNA sola vez por orden (state.orders) y solo si PayPal dice COMPLETED con el monto y la moneda exactos.
const PP_ID = process.env.PAYPAL_CLIENT_ID || '', PP_SECRET = process.env.PAYPAL_SECRET || '';
const PP_LIVE = String(process.env.PAYPAL_MODE || '').toLowerCase() === 'live';
const PP_API = PP_LIVE ? 'https://api-m.paypal.com' : 'https://api-m.sandbox.paypal.com';
const SITE = (process.env.SITE_URL || 'https://bonthclient.site').replace(/\/+$/, '');
const payReady = () => !!(PP_ID && PP_SECRET);
let ppTok = null;
async function ppToken() {
  if (ppTok && Date.now() < ppTok.exp) return ppTok.v;
  const r = await fetch(PP_API + '/v1/oauth2/token', { method: 'POST', signal: AbortSignal.timeout(15000), body: 'grant_type=client_credentials',
    headers: { Authorization: 'Basic ' + Buffer.from(PP_ID + ':' + PP_SECRET).toString('base64'), 'Content-Type': 'application/x-www-form-urlencoded' } });
  const j = await r.json().catch(() => ({}));
  if (!r.ok || !j.access_token) throw new Error('paypal token ' + r.status);
  ppTok = { v: j.access_token, exp: Date.now() + Math.max(60, (Number(j.expires_in) || 300) - 120) * 1000 };
  return ppTok.v;
}
async function pp(method, p, body) {
  const r = await fetch(PP_API + p, { method, signal: AbortSignal.timeout(20000), headers: { Authorization: 'Bearer ' + await ppToken(), 'Content-Type': 'application/json', Prefer: 'return=representation' }, body: body ? JSON.stringify(body) : undefined });
  return { status: r.status, j: await r.json().catch(() => ({})) };
}
const usdOf = s => { const m = /(\d+(?:[.,]\d{1,2})?)/.exec(String(s || '')); const v = m ? Number(m[1].replace(',', '.')) : NaN; return Number.isFinite(v) && v > 0 && v < 1000 ? v.toFixed(2) : null; };
// Lo que se compra: "pack-N" (Bonth Coins) o "plus" (1 mes de Bonth+)
function product(ref) {
  const m = /^pack-(\d{1,2})$/.exec(ref);
  if (m) { const p = (STORE.packs || [])[Number(m[1])]; const value = p && usdOf(p.price), coins = p ? Math.floor(Number(p.coins) || 0) + Math.floor(Number(p.bonus) || 0) : 0;
    return value && coins > 0 ? { ref, value, coins, desc: coins + ' Bonth Coins' } : null; }
  if (ref === 'plus') { const pl = STORE.plus || {}, value = pl.available ? usdOf(pl.price) : null; return value ? { ref, value, plus: 1, desc: 'Bonth+ (1 mes)' } : null; }
  return null;
}
// Da lo comprado (una sola vez)
function deliver(o, prod) {
  if (prod.coins) { const pc = state.paidCoins ||= {}; pc[o.k] = (Number(pc[o.k]) || 0) + prod.coins; }
  if (prod.plus) { const pp2 = state.paidPlus ||= {}; pp2[o.k] = Math.max(Date.now(), Number(pp2[o.k]) || 0) + prod.plus * MONTH; }
  state.log.push({ who: o.k, id: 'paypal:' + prod.ref, usd: prod.value, at: Date.now() }); if (state.log.length > 5000) state.log.splice(0, state.log.length - 5000);
}
// Web: solo estos sitios pueden llamar al servidor desde el navegador (CORS)
const ORIGINS = /^https:\/\/((www\.)?bonthclient\.(site|live)|([a-z0-9-]+\.)?bonthclient[a-z0-9-]*\.(pages\.dev|netlify\.app))$|^https:\/\/juanitxx\.github\.io$|^http:\/\/(localhost|127\.0\.0\.1)(:\d+)?$/;
function limited(name) { const k = key(name), now = Date.now(); let r = rate.get(k); if (!r || now - r.at > 60000) r = { n: 0, at: now }; r.n++; rate.set(k, r); return r.n > 90; }

http.createServer(async (req, res) => {
  const origin = req.headers.origin || '';
  const cors = ORIGINS.test(origin) ? { 'Access-Control-Allow-Origin': origin, 'Access-Control-Allow-Headers': 'Content-Type, Authorization', 'Access-Control-Allow-Methods': 'GET, POST, OPTIONS', 'Access-Control-Max-Age': '86400', Vary: 'Origin' } : {};
  const reply = (code, body) => { res.writeHead(code, { 'Content-Type': 'application/json', ...cors }); res.end(JSON.stringify(body)); };
  if (req.method === 'OPTIONS') { res.writeHead(204, cors); return res.end(); }
  try {
    const url = new URL(req.url, 'http://x');
    if (req.method === 'GET' && url.pathname === '/players') {
      const names = (url.searchParams.get('names') || '').split(',').filter(n => RE.test(n)).slice(0, 200);
      const have = Object.fromEntries((url.searchParams.get('have') || '').split(',').map(x => x.split(':')).filter(x => x.length === 2));
      const out = {};
      for (const n of names) {
        const kk = kOf(n), l = lookOf(kk), e = emotes.get(kk);
        const u = online.get(kk), isBonth = !!(l || e || (u && Date.now() - u.at < TTL * 5));
        if (!isBonth) continue;
        const pl = plusOf(kk);
        out[key(n)] = { bonth: true, ...(pl.active ? { plus: pl.months } : {}), v: l ? l.v : 0, look: l && String(l.v) !== have[key(n)] ? l.look : undefined, emote: e && Date.now() - e.at < 60000 ? { id: e.id, age: Date.now() - e.at } : null };
      }
      return reply(200, { players: out });
    }
    if (req.method === 'GET' && url.pathname === '/store') {
      const visible = id => items.has(id), out = { ...STORE }, live = x => !expired(typeof x === 'string' ? x : x && x.id);
      out.bundles = (STORE.bundles || []).filter(live); out.sections = (STORE.sections || []).filter(live); out.featured = (STORE.featured || []).filter(live);
      delete out.expira; delete out._expira; out.payReady = payReady();
      out.items = Object.fromEntries(Object.entries(STORE.items || {}).filter(([id]) => !id.startsWith('_') && visible(id)));
      out.emotes = Object.fromEntries(Object.entries(STORE.emotes || {}).filter(([id]) => emoteMap.has(id)));
      delete out._ayuda; delete out._lanzado;
      // Fecha de lanzamiento de cada cosmetico: la de store.json "lanzado" (id -> AAAA-MM-DD) o, si no hay, el dia en que salio por primera vez en la tienda.
      state.released = state.released || {};
      let newRel = false;
      for (const id of [...Object.keys(out.items), ...Object.keys(out.emotes), ...out.bundles.map(b => b.id)]) if (!state.released[id]) { state.released[id] = Date.now(); newRel = true; }
      if (newRel) saveState();
      out.released = { ...state.released };
      for (const [id, d] of Object.entries(STORE.lanzado || {})) { const t = Date.parse(d); if (!id.startsWith('_') && t) out.released[id] = t; }
      delete out.lanzado;
      return reply(200, out);
    }
    if (req.method === 'GET' && url.pathname === '/issues') {
      await ready;
      return reply(200, { issues: (state.issues || []).slice(-200).reverse().map(i => ({ id: i.id, title: i.title, text: i.text, version: i.version, status: i.status, by: i.by, at: i.at, votes: (i.votes || []).length })) });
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
      sessions.set(token, { name: j.name, uuid: normUuid(j.id), at: Date.now() });
      await ready;
      return reply(200, { token, name: j.name, owner: isOwner(acctKey(j.id, j.name)) });
    }

    // --- web: iniciar sesion con el launcher ---
    if (url.pathname === '/web/login/start') {
      if (webLogins.size > 2000) webLogins.clear();
      let code; do { code = Array.from(crypto.randomBytes(6), x => 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'[x % 32]).join(''); } while (webLogins.has(code));
      webLogins.set(code, { at: Date.now() });
      return reply(200, { code, expires: 300000 });
    }
    if (url.pathname === '/web/login/poll') {
      const w = webLogins.get(String(b.code || ''));
      if (!w || Date.now() - w.at > 300000) { webLogins.delete(String(b.code || '')); return reply(404, { error: 'vencido' }); }
      if (!w.token) return reply(200, { status: 'wait' });
      webLogins.delete(String(b.code));
      return reply(200, { status: 'ok', token: w.token, name: w.name });
    }

    // --- Cesta de la tienda web (con PayPal): sirve con sesion o como invitado (solo tu nombre de Minecraft) ---
    // El precio sale SIEMPRE de store.json aqui (100 monedas = 0.99 USD). Invitado: no puede regalar ni usar monedas.
    if (url.pathname === '/pay/cart') {
      if (!payReady()) return reply(200, { simulated: true, ok: false, message: 'pagos de prueba' });
      await ready;
      await ready;
      const me2 = authed(req), buyer = me2 ? acctKey(me2.uuid, me2.name) : null;
      const guestName = String(b.name || '');
      if (!buyer && !RE.test(guestName)) return reply(400, { error: 'nombre invalido' });
      if (limited('cart:' + (buyer || kOf(guestName)))) return reply(429, { error: 'demasiado rapido' });
      let target = buyer || kOf(guestName);
      if (b.to) {
        if (!buyer) return reply(403, { error: 'inicia sesion para regalar' });
        const to = kOf(String(b.to)), friends = ((state.social || {}).friends || {})[buyer] || [];
        if (!RE.test(String(b.to)) || to === buyer) return reply(400, { error: 'nombre invalido' });
        if (!friends.includes(to)) return reply(403, { error: 'no son amigos' });
        target = to;
      }
      const ids = [...new Set((Array.isArray(b.items) ? b.items : []).map(String))].slice(0, 30);
      const g = grantOf(target), addI = new Set(), addE = new Set();
      let coins = 0, cents = 0;
      for (const id of ids) {
        const bundle = (STORE.bundles || []).find(x => x.id === id && !expired(x.id));
        let price, ii = [], ee = [];
        if (bundle) { price = Number(bundle.price); ii = (bundle.items || []).filter(x => items.has(x)); ee = (bundle.emotes || []).filter(x => emoteMap.has(x)); }
        else if (STORE.items[id] !== undefined && items.has(id)) { price = Number(STORE.items[id]); ii = [id]; }
        else if (STORE.emotes && STORE.emotes[id] !== undefined && emoteMap.has(id)) { price = Number(STORE.emotes[id]); ee = [id]; }
        else continue;
        ii = ii.filter(x => !g.items.includes(x) && !addI.has(x)); ee = ee.filter(x => !g.emotes.includes(x) && !addE.has(x));
        if (!ii.length && !ee.length) continue; // ya lo tiene: no se cobra
        if (!Number.isFinite(price) || price <= 0) continue;
        ii.forEach(x => addI.add(x)); ee.forEach(x => addE.add(x));
        if (buyer && plusOf(buyer).active) price = Math.ceil(price * (1 - PLUS_DISCOUNT));
        coins += price; cents += Math.max(0, price - 1); // igual que la tienda: 100 monedas = 0.99, 400 = 3.99
      }
      if (!addI.size && !addE.size) return reply(409, { error: target === buyer || !b.to ? 'ya lo tienes' : 'ya lo tiene' });
      const value = (cents / 100).toFixed(2);
      if (!(Number(value) > 0) || Number(value) >= 1000) return reply(400, { error: 'precio' });
      const back = SITE + '/store?cart=paid', cancel = SITE + '/store?cancel=1';
      const { status, j } = await pp('POST', '/v2/checkout/orders', { intent: 'CAPTURE',
        purchase_units: [{ reference_id: 'cart', custom_id: 'cart|' + target, description: (addI.size + addE.size) + ' Bonth Client cosmetics', amount: { currency_code: 'USD', value } }],
        payment_source: { paypal: { experience_context: { brand_name: 'Bonth Client', user_action: 'PAY_NOW', shipping_preference: 'NO_SHIPPING', return_url: back, cancel_url: cancel } } } });
      const link = (j.links || []).find(l => l.rel === 'payer-action' || l.rel === 'approve');
      if (status >= 300 || !j.id || !link) { console.log('PayPal cart', status, JSON.stringify(j).slice(0, 400)); return reply(502, { error: 'paypal' }); }
      const os = state.orders ||= {};
      os[j.id] = { k: target, by: buyer || 'guest:' + kOf(guestName), ref: 'cart', items: [...addI], emotes: [...addE], value, at: Date.now(), status: 'created', gift: !!b.to };
      saveState();
      return reply(200, { ok: true, url: link.href, order: j.id, usd: value });
    }
    if (url.pathname === '/pay/cart/capture') {
      if (!payReady()) return reply(400, { error: 'pagos de prueba' });
      await ready;
      const id = String(b.order || '').slice(0, 40), o = state.orders && state.orders[id];
      if (!o || o.ref !== 'cart') return reply(404, { error: 'orden no existe' });
      if (o.status === 'done') return reply(200, { ok: true, already: true, to: o.k, items: o.items, emotes: o.emotes });
      if (o.busy) return reply(409, { error: 'procesando' });
      o.busy = true;
      try {
        let { status, j } = await pp('POST', '/v2/checkout/orders/' + encodeURIComponent(id) + '/capture', {});
        if (status === 422 || status === 409) ({ status, j } = await pp('GET', '/v2/checkout/orders/' + encodeURIComponent(id)));
        const pu = (j.purchase_units || [])[0] || {}, cap = ((pu.payments || {}).captures || [])[0] || {};
        const okPaid = j.status === 'COMPLETED' && cap.status === 'COMPLETED' && pu.custom_id === 'cart|' + o.k
          && cap.amount && cap.amount.currency_code === 'USD' && cap.amount.value === o.value;
        if (!okPaid) { console.log('PayPal cart capture', status, id, JSON.stringify(j).slice(0, 400)); if (j.status === 'VOIDED') o.status = 'void'; return reply(402, { error: 'pago no completado' }); }
        const bt = state.bought[o.k] ||= { items: [], emotes: [] };
        bt.items = [...new Set([...bt.items, ...(o.items || [])])]; bt.emotes = [...new Set([...bt.emotes, ...(o.emotes || [])])];
        state.log.push({ who: o.k, id: 'paypal:cart', by: o.by, usd: o.value, items: o.items, emotes: o.emotes, at: Date.now() }); if (state.log.length > 5000) state.log.splice(0, state.log.length - 5000);
        o.status = 'done'; o.capture = cap.id; o.done = Date.now();
        saveState();
        return reply(200, { ok: true, to: o.k, items: o.items, emotes: o.emotes, gift: !!o.gift });
      } finally { delete o.busy; }
    }

    // --- todo lo demas exige sesion verificada ---
    const who = authed(req);
    if (!who) return reply(401, { error: 'sin sesion' });
    if (limited(who.name)) return reply(429, { error: 'demasiado rapido' });
    await ready;
    const k = acctKey(who.uuid, who.name);
    // El launcher confirma el inicio de sesion de la web (con la sesion de Mojang de la cuenta abierta)
    if (url.pathname === '/web/login/approve') {
      if (who.web) return reply(403, { error: 'solo el launcher' });
      const w = webLogins.get(String(b.code || '').toUpperCase());
      if (!w || Date.now() - w.at > 300000) return reply(404, { error: 'codigo vencido' });
      if (w.token) return reply(409, { error: 'ya usado' });
      const token = rnd(24);
      (state.webSessions ||= {})[hashTok(token)] = { name: who.name, uuid: who.uuid, at: Date.now() };
      const ws = state.webSessions, keys = Object.keys(ws); if (keys.length > 5000) for (const x of keys.sort((a, c) => ws[a].at - ws[c].at).slice(0, keys.length - 5000)) delete ws[x];
      w.token = token; w.name = who.name; saveState();
      return reply(200, { ok: true });
    }
    if (url.pathname === '/web/logout') {
      const m = /^Bearer ([0-9a-f]{48})$/.exec(req.headers.authorization || '');
      if (m && state.webSessions) { delete state.webSessions[hashTok(m[1])]; saveState(); }
      return reply(200, { ok: true });
    }
    if (url.pathname === '/web/me') {
      await ready; await touch(k, who.name);
      const p = plusOf(k);
      return reply(200, { name: who.name, owner: isOwner(k), coins: coinsOf(k), ...grantOf(k), plus: p.active ? { months: p.months, until: p.until, permanent: p.permanent } : null, discount: p.active ? PLUS_DISCOUNT : 0 });
    }
    // Pagos con PayPal. Sin PAYPAL_CLIENT_ID/PAYPAL_SECRET siguen en modo de prueba (no cobra nada).
    if (url.pathname === '/pay/create') {
      if (!payReady()) return reply(200, { simulated: true, ok: false, message: 'pagos de prueba' });
      await ready;
      const prod = product(b.plus ? 'plus' : 'pack-' + Math.floor(Number(b.pack)));
      if (!prod) return reply(400, { error: 'no disponible' });
      const back = SITE + (prod.plus ? '/plus' : '/store') + '?paid=1', cancel = SITE + (prod.plus ? '/plus' : '/store') + '?cancel=1';
      const { status, j } = await pp('POST', '/v2/checkout/orders', { intent: 'CAPTURE',
        purchase_units: [{ reference_id: prod.ref, custom_id: k + '|' + prod.ref, description: prod.desc, amount: { currency_code: 'USD', value: prod.value } }],
        payment_source: { paypal: { experience_context: { brand_name: 'Bonth Client', user_action: 'PAY_NOW', shipping_preference: 'NO_SHIPPING', return_url: back, cancel_url: cancel } } } });
      const link = (j.links || []).find(l => l.rel === 'payer-action' || l.rel === 'approve');
      if (status >= 300 || !j.id || !link) { console.log('PayPal create', status, JSON.stringify(j).slice(0, 400)); return reply(502, { error: 'paypal' }); }
      const os = state.orders ||= {};
      os[j.id] = { k, ref: prod.ref, value: prod.value, at: Date.now(), status: 'created' };
      const ids = Object.keys(os); if (ids.length > 3000) for (const x of ids.sort((a, c) => os[a].at - os[c].at).slice(0, ids.length - 3000)) if (os[x].status !== 'done') delete os[x];
      saveState();
      return reply(200, { ok: true, url: link.href, order: j.id });
    }
    if (url.pathname === '/pay/capture') {
      if (!payReady()) return reply(400, { error: 'pagos de prueba' });
      await ready;
      const id = String(b.order || '').slice(0, 40), o = state.orders && state.orders[id];
      if (!o || o.k !== k) return reply(404, { error: 'orden no existe' });
      if (o.status === 'done') return reply(200, { ok: true, already: true, ref: o.ref, coins: coinsOf(k) });
      if (o.busy) return reply(409, { error: 'procesando' });
      o.busy = true;
      try {
        let { status, j } = await pp('POST', '/v2/checkout/orders/' + encodeURIComponent(id) + '/capture', {});
        if (status === 422 || status === 409) ({ status, j } = await pp('GET', '/v2/checkout/orders/' + encodeURIComponent(id))); // ya capturada antes
        const pu = (j.purchase_units || [])[0] || {}, cap = ((pu.payments || {}).captures || [])[0] || {};
        const okPaid = j.status === 'COMPLETED' && cap.status === 'COMPLETED' && pu.custom_id === k + '|' + o.ref
          && cap.amount && cap.amount.currency_code === 'USD' && cap.amount.value === o.value;
        if (!okPaid) { console.log('PayPal capture', status, id, JSON.stringify(j).slice(0, 400)); if (j.status === 'VOIDED') o.status = 'void'; return reply(402, { error: 'pago no completado' }); }
        const prod = product(o.ref) || (o.ref === 'plus' ? { ref: 'plus', value: o.value, plus: 1 } : null);
        if (!prod) return reply(500, { error: 'producto' });
        if (o.ref !== 'plus') { const p = (STORE.packs || [])[Number(o.ref.slice(5))]; prod.coins = p ? Math.floor(Number(p.coins) || 0) + Math.floor(Number(p.bonus) || 0) : prod.coins; }
        deliver(o, prod);
        o.status = 'done'; o.capture = cap.id; o.done = Date.now();
        saveState();
        return reply(200, { ok: true, ref: o.ref, coins: coinsOf(k), plus: !!prod.plus });
      } finally { delete o.busy; }
    }
    // Problemas (issues): reportar, votar y (el owner) cambiar el estado
    if (url.pathname === '/issues/new') {
      await ready;
      const title = String(b.title || '').replace(/[\u0000-\u001f]/g, ' ').trim().slice(0, 90), text = String(b.text || '').replace(/[\u0000-\u0009\u000b-\u001f]/g, ' ').trim().slice(0, 1500);
      if (title.length < 4) return reply(400, { error: 'titulo corto' });
      const list = state.issues ||= [];
      if (list.filter(i => i.by === who.name && Date.now() - i.at < 3600e3).length >= 5) return reply(429, { error: 'demasiados reportes' });
      const i = { id: rnd(4), title, text, version: String(b.version || '').slice(0, 20), status: 'open', by: who.name, at: Date.now(), votes: [k] };
      list.push(i); if (list.length > 500) list.splice(0, list.length - 500);
      saveState(); return reply(200, { ok: true, id: i.id });
    }
    if (url.pathname === '/issues/vote') {
      const i = (state.issues || []).find(x => x.id === String(b.id || ''));
      if (!i) return reply(404, { error: 'no existe' });
      i.votes ||= []; if (i.votes.includes(k)) i.votes = i.votes.filter(x => x !== k); else i.votes.push(k);
      saveState(); return reply(200, { ok: true, votes: i.votes.length });
    }
    if (url.pathname === '/issues/status') {
      if (!isOwner(k)) return reply(403, { error: 'solo el owner' });
      const i = (state.issues || []).find(x => x.id === String(b.id || ''));
      if (!i || !['open', 'working', 'fixed', 'closed'].includes(b.status)) return reply(400, { error: 'estado' });
      i.status = b.status; saveState(); return reply(200, { ok: true });
    }

    if (url.pathname === '/sync') {
      online.set(k, { name: who.name, playing: b.playing ? String(b.playing).slice(0, 30) : null, at: Date.now() });
      await touch(k, who.name);
      const out = {};
      for (const f of (Array.isArray(b.friends) ? b.friends : []).slice(0, 200)) {
        const u = RE.test(f) && online.get(kOf(f));
        out[key(f)] = u && Date.now() - u.at < TTL ? { online: true, playing: u.playing } : { online: false };
      }
      return reply(200, { friends: out });
    }
    // ---------- Amigos y mensajes (launcher) ----------
    if (url.pathname.startsWith('/social/')) {
      await touch(k, who.name);
      const so = state.social ||= { friends: {}, req: {}, chats: {}, read: {} };
      so.friends ||= {}; so.req ||= {}; so.chats ||= {}; so.read ||= {}; so.groups ||= {}; so.gread ||= {};
      const nameOf = x => (state.seen[x] && state.seen[x].name) || x;
      const fr = x => (so.friends[x] ||= []);
      const pair = (a, c) => [a, c].sort().join('|');
      const isOn = x => { const o = online.get(x); return !!(o && Date.now() - o.at < 180000); };
      const target = kOf(b.name || '');
      const act = url.pathname.slice(8);
      // ---------- Grupos ----------
      const myGroups = () => Object.entries(so.groups).filter(([, g]) => g.members.includes(k));
      const groupOut = ([id, g]) => { const rd = (so.gread[k] || {})[id] || 0, last = g.msgs[g.msgs.length - 1];
        return { id, name: g.name, owner: nameOf(g.owner), members: g.members.map(nameOf), unread: g.msgs.filter(m => m.f !== k && m.f !== '*' && m.at > rd).length,
          lastMsg: last ? { text: last.x.slice(0, 60), at: last.at, mine: last.f === k, from: last.f === '*' ? '' : nameOf(last.f) } : null }; };
      const gName = n => String(n || '').replace(/[\u0000-\u001f]/g, ' ').trim().slice(0, 32);
      const sys = (g, text) => { g.msgs.push({ f: '*', x: text, at: Date.now() }); if (g.msgs.length > 300) g.msgs.splice(0, g.msgs.length - 300); };
      if (act === 'groups') return reply(200, { groups: myGroups().map(groupOut).sort((a, c) => ((c.lastMsg || {}).at || 0) - ((a.lastMsg || {}).at || 0)) });
      if (act.startsWith('group-')) {
        if (act === 'group-create') {
          if (myGroups().length >= 20) return reply(429, { error: 'demasiados grupos' });
          const members = [...new Set((Array.isArray(b.members) ? b.members : []).map(key))].filter(x => RE.test(x) && fr(k).includes(x)).slice(0, 19);
          if (!members.length) return reply(400, { error: 'elige amigos' });
          const id = rnd(6), name = gName(b.name) || [who.name, ...members.map(nameOf)].join(', ').slice(0, 32);
          so.groups[id] = { name, owner: k, members: [k, ...members], msgs: [], created: Date.now() };
          sys(so.groups[id], who.name + ' creo el grupo');
          saveState(); return reply(200, { ok: true, id });
        }
        const g = so.groups[String(b.id || '')];
        if (!g || !g.members.includes(k)) return reply(404, { error: 'grupo no existe' });
        const id = String(b.id);
        if (act === 'group-history') {
          (so.gread[k] ||= {})[id] = Date.now();
          return reply(200, { messages: g.msgs.slice(-100).map(m => ({ mine: m.f === k, system: m.f === '*', from: m.f === '*' ? '' : nameOf(m.f), text: m.x, at: m.at })), members: g.members.map(nameOf), name: g.name, owner: nameOf(g.owner) });
        }
        if (act === 'group-send') {
          const text = String(b.text || '').replace(/[\u0000-\u001f]/g, ' ').trim().slice(0, 500);
          if (!text) return reply(400, { error: 'vacio' });
          if (g.msgs.filter(m => m.f === k && Date.now() - m.at < 10000).length >= 8) return reply(429, { error: 'vas muy rapido' });
          g.msgs.push({ f: k, x: text, at: Date.now() }); if (g.msgs.length > 300) g.msgs.splice(0, g.msgs.length - 300);
          (so.gread[k] ||= {})[id] = Date.now();
          saveState(); return reply(200, { ok: true });
        }
        if (act === 'group-add') {
          const t = kOf(b.name || '');
          if (!RE.test(t) || !fr(k).includes(t)) return reply(400, { error: 'solo puedes agregar a tus amigos' });
          if (g.members.includes(t)) return reply(409, { error: 'ya esta en el grupo' });
          if (g.members.length >= 20) return reply(429, { error: 'grupo lleno' });
          g.members.push(t); sys(g, who.name + ' agrego a ' + nameOf(t));
          saveState(); return reply(200, { ok: true });
        }
        if (act === 'group-rename') {
          const n = gName(b.name); if (!n) return reply(400, { error: 'nombre' });
          g.name = n; sys(g, who.name + ' cambio el nombre a ' + n);
          saveState(); return reply(200, { ok: true });
        }
        if (act === 'group-leave') {
          g.members = g.members.filter(x => x !== k);
          if (!g.members.length) delete so.groups[id];
          else { if (g.owner === k) g.owner = g.members[0]; sys(g, who.name + ' salio del grupo'); }
          if (so.gread[k]) delete so.gread[k][id];
          saveState(); return reply(200, { ok: true });
        }
        return reply(404, { error: 'no existe' });
      }
      if (act === 'list') {
        const mine = fr(k), rd = so.read[k] || {};
        const friends = mine.map(x => { const o = online.get(x), msgs = so.chats[pair(k, x)] || [], lastMsg = msgs[msgs.length - 1];
          return { name: nameOf(x), online: isOn(x), playing: isOn(x) && o ? o.playing : null, last: (state.seen[x] || {}).last || 0,
            unread: msgs.filter(m => m.f === x && m.at > (rd[x] || 0)).length, lastMsg: lastMsg ? { text: lastMsg.x.slice(0, 60), at: lastMsg.at, mine: lastMsg.f === k } : null }; })
          .sort((a, c) => (c.online - a.online) || a.name.localeCompare(c.name));
        const incoming = (so.req[k] || []).map(nameOf), outgoing = Object.entries(so.req).filter(([to, list]) => list.includes(k)).map(([to]) => nameOf(to));
        return reply(200, { friends, incoming, outgoing, online: friends.filter(f => f.online).length, groups: myGroups().map(groupOut) });
      }
      if (!RE.test(b.name || '') || target === k) return reply(400, { error: 'nombre invalido' });
      if (act === 'request') {
        if (!state.seen[target]) return reply(404, { error: 'no usa Bonth Client' });
        if (fr(k).includes(target)) return reply(409, { error: 'ya son amigos' });
        if ((so.req[k] || []).includes(target)) { // el otro ya te habia enviado: se aceptan los dos
          so.req[k] = so.req[k].filter(x => x !== target); fr(k).push(target); fr(target).push(k); saveState(); return reply(200, { ok: true, accepted: true });
        }
        const list = so.req[target] ||= [];
        if (list.length >= 100) return reply(429, { error: 'demasiadas solicitudes' });
        if (!list.includes(k)) list.push(k);
        saveState(); return reply(200, { ok: true });
      }
      if (act === 'accept' || act === 'decline') {
        const list = so.req[k] || [];
        if (!list.includes(target)) return reply(404, { error: 'sin solicitud' });
        so.req[k] = list.filter(x => x !== target);
        if (act === 'accept' && !fr(k).includes(target)) { fr(k).push(target); fr(target).push(k); }
        saveState(); return reply(200, { ok: true });
      }
      if (act === 'cancel') { so.req[target] = (so.req[target] || []).filter(x => x !== k); saveState(); return reply(200, { ok: true }); }
      if (act === 'remove') {
        so.friends[k] = fr(k).filter(x => x !== target); so.friends[target] = fr(target).filter(x => x !== k);
        saveState(); return reply(200, { ok: true });
      }
      if (!fr(k).includes(target)) return reply(403, { error: 'no son amigos' });
      const id = pair(k, target);
      if (act === 'history') {
        (so.read[k] ||= {})[target] = Date.now();
        return reply(200, { messages: (so.chats[id] || []).slice(-100).map(m => ({ mine: m.f === k, text: m.x, at: m.at })) });
      }
      if (act === 'send') {
        const text = String(b.text || '').replace(/[\u0000-\u001f]/g, ' ').trim().slice(0, 500);
        if (!text) return reply(400, { error: 'vacio' });
        const list = so.chats[id] ||= [];
        const recent = list.filter(m => m.f === k && Date.now() - m.at < 10000).length;
        if (recent >= 8) return reply(429, { error: 'vas muy rapido' });
        list.push({ f: k, x: text, at: Date.now() }); if (list.length > 200) list.splice(0, list.length - 200);
        (so.read[k] ||= {})[target] = Date.now();
        saveState(); return reply(200, { ok: true });
      }
      return reply(404, { error: 'no existe' });
    }
    if (url.pathname === '/look') {
      await touch(k, who.name);
      // solo ids del catalogo: nadie puede subir contenido propio por aqui
      const eq = {}, gr = grantOf(k), own = isOwner(k);
      const okItem = id => { const it = items.get(id); return !!it && (!it.excl || own || gr.items.includes(id)); };
      const okEmote = id => { const e = emoteMap.get(id); return !!e && (!e.excl || own || gr.emotes.includes(id)); };
      for (const [slot, id] of Object.entries(b.equipped && typeof b.equipped === 'object' ? b.equipped : {}).slice(0, 8)) if (typeof id === 'string' && okItem(id)) eq[String(slot).slice(0, 12)] = id;
      const em = (Array.isArray(b.emotes) ? b.emotes : []).filter(id => typeof id === 'string' && okEmote(id)).slice(0, wheelMax(k));
      if (selections.size > 5000) selections.delete(selections.keys().next().value);
      selections.set(k, { equipped: eq, emotes: em, v: counter++ });
      return reply(200, { ok: true, items: Object.keys(eq).length, emotes: em.length });
    }
    if (url.pathname === '/grants') {
      await touch(k, who.name);
      const p = plusOf(k), last = (state.plusFree || {})[k] || 0;
      return reply(200, { ...grantOf(k), owner: isOwner(k), coins: coinsOf(k), plus: p.active ? { months: p.months, until: p.until, permanent: p.permanent, nextFree: Math.max(0, last + FREE_EVERY - Date.now()) } : null, wheel: wheelMax(k), discount: p.active ? PLUS_DISCOUNT : 0 });
    }
    // Bonth+: un cosmetico gratis cada 2 semanas (de la lista store.json plus.biweekly, el siguiente que no tengas)
    if (url.pathname === '/plus/free') {
      await ready;
      const p = plusOf(k);
      if (!p.active) return reply(403, { error: 'sin plus' });
      const pf = state.plusFree ||= {}, last = pf[k] || 0;
      if (Date.now() - last < FREE_EVERY) return reply(429, { error: 'aun no', wait: last + FREE_EVERY - Date.now() });
      const pool = (Array.isArray(STORE.plus && STORE.plus.biweekly) ? STORE.plus.biweekly : []).map(String), g = grantOf(k);
      const id = pool.find(x => (items.has(x) && !g.items.includes(x)) || (emoteMap.has(x) && !g.emotes.includes(x)));
      if (!id) return reply(404, { error: 'pronto' });
      const bt = state.bought[k] ||= { items: [], emotes: [] };
      if (items.has(id)) bt.items = [...new Set([...bt.items, id])]; else bt.emotes = [...new Set([...bt.emotes, id])];
      pf[k] = Date.now(); saveState();
      return reply(200, { ok: true, id, ...grantOf(k) });
    }
    if (url.pathname === '/buy') {
      await ready;
      const id = String(b.id || ''), g = grantOf(k), own = isOwner(k);
      const bundle = (STORE.bundles || []).find(x => x.id === id && !expired(x.id));
      let price, addI = [], addE = [];
      if (bundle) { price = Number(bundle.price); addI = (bundle.items || []).filter(x => items.has(x)); addE = (bundle.emotes || []).filter(x => emoteMap.has(x)); }
      else if (STORE.items[id] !== undefined && items.has(id)) { price = Number(STORE.items[id]); addI = [id]; }
      else if (STORE.emotes && STORE.emotes[id] !== undefined && emoteMap.has(id)) { price = Number(STORE.emotes[id]); addE = [id]; }
      else return reply(404, { error: 'no esta en la tienda' });
      const allI = addI, allE = addE;
      addI = addI.filter(x => !g.items.includes(x)); addE = addE.filter(x => !g.emotes.includes(x));
      if (!addI.length && !addE.length) return reply(409, { error: 'ya lo tienes' });
      // Pack del que ya tienes una parte: solo pagas lo que te falta (proporcional al precio de cada cosa), asi nadie paga doble
      if (bundle && (addI.length + addE.length) < (allI.length + allE.length) && Number(price) > 0) {
        const w = x => Number(STORE.items[x] ?? (STORE.emotes || {})[x]) || 0;
        const tw = [...allI, ...allE].reduce((a, x) => a + w(x), 0), mw = [...addI, ...addE].reduce((a, x) => a + w(x), 0);
        price = Math.ceil(Number(price) * (tw > 0 ? mw / tw : (addI.length + addE.length) / (allI.length + allE.length)));
      }
      if (!Number.isFinite(price) || price < 0) return reply(400, { error: 'precio' });
      if (plusOf(k).active && price > 0) price = Math.ceil(price * (1 - PLUS_DISCOUNT)); // Bonth+: 15% menos
      if (!own && coinsOf(k) < price) return reply(402, { error: 'no te alcanza', coins: coinsOf(k), price });
      const bt = state.bought[k] ||= { items: [], emotes: [] };
      bt.items = [...new Set([...bt.items, ...addI])]; bt.emotes = [...new Set([...bt.emotes, ...addE])];
      if (!own) state.spent[k] = (Number(state.spent[k]) || 0) + price;
      state.log.push({ who: k, id, price: own ? 0 : price, at: Date.now() }); if (state.log.length > 5000) state.log.splice(0, state.log.length - 5000);
      saveState();
      return reply(200, { ok: true, items: addI, emotes: addE, coins: coinsOf(k), ...grantOf(k) });
    }
    // Regalar a un amigo: pagas tu (con tus monedas) y le llega a el, con un mensaje en su chat contigo.
    if (url.pathname === '/gift') {
      await ready;
      const id = String(b.id || ''), to = kOf(String(b.to || '')), own = isOwner(k);
      const so = state.social || {}, friends = (so.friends || {})[k] || [];
      if (!RE.test(String(b.to || '')) || to === k) return reply(400, { error: 'nombre invalido' });
      if (!friends.includes(to)) return reply(403, { error: 'no son amigos' });
      const bundle = (STORE.bundles || []).find(x => x.id === id && !expired(x.id));
      let price, addI = [], addE = [], name = id;
      if (bundle) { price = Number(bundle.price); addI = (bundle.items || []).filter(x => items.has(x)); addE = (bundle.emotes || []).filter(x => emoteMap.has(x)); name = bundle.name || id; }
      else if (STORE.items[id] !== undefined && items.has(id)) { price = Number(STORE.items[id]); addI = [id]; name = (items.get(id) || {}).name || id; }
      else if (STORE.emotes && STORE.emotes[id] !== undefined && emoteMap.has(id)) { price = Number(STORE.emotes[id]); addE = [id]; name = (emoteMap.get(id) || {}).name || id; }
      else return reply(404, { error: 'no esta en la tienda' });
      const g2 = grantOf(to);
      if (addI.every(x => g2.items.includes(x)) && addE.every(x => g2.emotes.includes(x))) return reply(409, { error: 'ya lo tiene' });
      if (!Number.isFinite(price) || price <= 0) return reply(400, { error: 'precio' });
      if (plusOf(k).active) price = Math.ceil(price * (1 - PLUS_DISCOUNT)); // Bonth+: 15% menos tambien al regalar
      if (!own && coinsOf(k) < price) return reply(402, { error: 'no te alcanza', coins: coinsOf(k), price });
      const bt = state.bought[to] ||= { items: [], emotes: [] };
      bt.items = [...new Set([...bt.items, ...addI])]; bt.emotes = [...new Set([...bt.emotes, ...addE])];
      if (!own) state.spent[k] = (Number(state.spent[k]) || 0) + price;
      state.log.push({ who: k, id, price: own ? 0 : price, gift: to, at: Date.now() }); if (state.log.length > 5000) state.log.splice(0, state.log.length - 5000);
      const chats = (state.social ||= { friends: {}, req: {}, chats: {}, read: {} }).chats ||= {}, pid = [k, to].sort().join('|');
      const list = chats[pid] ||= []; list.push({ f: k, x: '🎁 ' + name, at: Date.now() }); if (list.length > 200) list.splice(0, list.length - 200);
      saveState();
      return reply(200, { ok: true, coins: coinsOf(k), to: ((state.seen[to] || {}).name) || b.to });
    }
    if (url.pathname === '/claim') {
      await ready;
      const f = fails.get(k);
      if (f && Date.now() - f.at < 600000 && f.n >= 8) return reply(429, { error: 'demasiados intentos' });
      const code = normCode(b.code), c = admin.codes[code];
      const fail = msg => { const r = f && Date.now() - f.at < 600000 ? f : { n: 0, at: Date.now() }; r.n++; fails.set(k, r); return reply(404, { error: msg }); };
      if (!code || !c) return fail('codigo invalido');
      const used = state.uses[code] ||= [];
      if (used.includes(k)) return reply(409, { error: 'ya lo reclamaste' });
      if (c.max > 0 && used.length >= c.max) return reply(410, { error: 'codigo agotado' });
      used.push(k);
      const bt = state.bought[k] ||= { items: [], emotes: [] };
      bt.items = [...new Set([...bt.items, ...c.items])]; bt.emotes = [...new Set([...bt.emotes, ...c.emotes])];
      if (c.coins) state.codeCoins[k] = (Number(state.codeCoins[k]) || 0) + c.coins;
      saveState();
      return reply(200, { ok: true, items: c.items, emotes: c.emotes, coins: c.coins, balance: coinsOf(k) });
    }
    if (url.pathname === '/admin/users') {
      // solo el owner: quien tiene el cliente, quien esta conectado ahora y sus monedas
      if (!isOwner(k)) return reply(403, { error: 'solo el owner' });
      await ready; const now = Date.now();
      const users = Object.entries(state.seen || {}).map(([uk, v]) => { const o = online.get(uk); return { name: v.name, first: v.first, last: Math.max(v.last, o ? o.at : 0), online: !!(o && now - o.at < 180000), playing: o && now - o.at < 180000 ? o.playing : null, coins: coinsOf(uk), items: grantOf(uk).items.length, plus: plusOf(uk).active }; })
        .sort((a, b) => (b.online - a.online) || (b.last - a.last));
      return reply(200, { total: users.length, online: users.filter(u => u.online).length, users });
    }
    if (url.pathname === '/codes/list') {
      // solo para ver: los codigos se crean en admin.json (nunca desde el launcher)
      if (!isOwner(k)) return reply(403, { error: 'solo el owner' });
      return reply(200, { codes: Object.entries(admin.codes).map(([code, c]) => ({ code, items: c.items, emotes: c.emotes, coins: c.coins, max: c.max, used: (state.uses[code] || []).length })) });
    }
    if (url.pathname === '/emote') {
      if (b.id) emotes.set(k, { id: String(b.id).slice(0, 60), at: Date.now() }); else emotes.delete(k);
      return reply(200, { ok: true });
    }
    if (url.pathname === '/catalog') {
      if (!isOwner(k)) return reply(403, { error: 'solo el owner' });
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
