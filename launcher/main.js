const { app, BrowserWindow, ipcMain, dialog, shell, safeStorage, Tray, Menu, Notification, nativeImage } = require('electron');
const fs = require('fs');
const path = require('path');
const auth = require('./auth');
const game = require('./game');
const cosmetics = require('./cosmetics');
const { spawn } = require('child_process');

// (Antes un PowerShell oculto cambiaba el titulo de la ventana; Windows Defender lo marcaba como amenaza. El titulo lo pone el mod.)
function titleWindow() {}
function stopTitler() {}

let afterGame = { quit: false, show: true };
let win, busy = false, watcher = null, gameDir = null, processing = false;
const root = () => path.join(app.getPath('userData'), 'minecraft');
const file = n => path.join(app.getPath('userData'), n);
const bundled = () => app.isPackaged ? path.join(process.resourcesPath, 'bundled') : path.join(__dirname, 'bundled');
const send = (channel, data) => { if (channel === 'log' && xctx.logLine) xctx.logLine(data); return win && !win.isDestroyed() && win.webContents.send(channel, data); };
const xctx = {};
const readJson = (n, fallback) => { try { return JSON.parse(fs.readFileSync(file(n), 'utf8')); } catch { return fallback; } };
const writeJson = (n, v) => fs.writeFileSync(file(n), JSON.stringify(v, null, 2));
const read = () => readJson('settings.json', {});

// ---- Cuentas de Microsoft (varias a la vez) ----
// accounts.json guarda { active, list: [{ uuid, name, refresh }] }; el token de refresco va cifrado con el sistema.
let store = readJson('accounts.json', { active: null, list: [] });
const sessions = new Map(); // uuid -> { auth, at }
const saveStore = () => writeJson('accounts.json', store);
const seal = t => safeStorage.isEncryptionAvailable() ? safeStorage.encryptString(t).toString('base64') : '';
const unseal = b => { try { return safeStorage.decryptString(Buffer.from(b, 'base64')); } catch { return ''; } };
const publicAccounts = () => ({ active: store.active, list: store.list.map(({ uuid, name, expired }) => ({ uuid, name, expired: !!expired })) });

function remember(r, activate) {
  const { uuid, name } = r.auth;
  sessions.set(uuid, { auth: r.auth, at: Date.now() });
  const entry = { uuid, name, refresh: seal(r.refresh) };
  const i = store.list.findIndex(a => a.uuid === uuid);
  const renamed = i >= 0 && store.list[i].name !== name; // se cambio el nombre de Minecraft: misma cuenta (UUID), solo cambia como se ve
  if (i >= 0) store.list[i] = entry; else store.list.push(entry);
  if (activate) { const prev = store.active; store.active = uuid; try { switchAccountData(prev, uuid); } catch {} }
  saveStore();
  if (renamed) { try { send('accounts', publicAccounts()); } catch {} }
}

// Devuelve una sesion de Minecraft vigente para esa cuenta (renueva si tiene mas de 1 hora).
async function ensure(uuid) {
  const cached = sessions.get(uuid);
  if (cached && Date.now() - cached.at < 3600e3) return cached.auth;
  const acc = store.list.find(a => a.uuid === uuid);
  const token = acc && unseal(acc.refresh);
  if (!token) { if (acc) { acc.expired = true; saveStore(); send('accounts', publicAccounts()); } throw new Error(`Vuelve a iniciar sesion con ${acc ? acc.name : 'la cuenta'}`); }
  let r;
  try { r = await auth.refresh(token); }
  catch (e) {
    // Microsoft ya no acepta el token (cambio de clave, sesion cerrada...): la cuenta queda marcada en rojo para volver a iniciar sesion.
    if (/invalid_grant|expir|revoked|not valid|interaction_required|AADSTS/i.test(String(e && e.message))) { acc.expired = true; saveStore(); send('accounts', publicAccounts()); }
    throw e;
  }
  remember(r, false);
  return r.auth;
}

function signIn() {
  return new Promise((resolve, reject) => {
    const w = new BrowserWindow({ parent: win, modal: true, width: 480, height: 720, autoHideMenuBar: true, title: bt('msTitle'), webPreferences: { partition: `login-${Date.now()}` } });
    let done = false;
    const finish = (err, code) => { if (done) return; done = true; w.destroy(); err ? reject(err) : resolve(code); };
    const watch = (e, url) => {
      const u = (e && e.url) || url;
      if (!u || !u.startsWith(auth.REDIRECT)) return;
      if (e && e.preventDefault) e.preventDefault();
      const q = new URL(u).searchParams;
      q.get('code') ? finish(null, q.get('code')) : finish(new Error(q.get('error_description') || 'Inicio de sesion cancelado'));
    };
    w.webContents.on('will-redirect', watch);
    w.webContents.on('will-navigate', watch);
    w.webContents.on('did-navigate', (_e, url) => watch(null, url));
    w.on('closed', () => finish(new Error('Cerraste la ventana de inicio de sesion')));
    w.loadURL(auth.loginUrl());
  });
}

function handle(name, fn) { ipcMain.handle(name, (_e, ...a) => fn(...a)); }

const activeName = () => (store.list.find(a => a.uuid === store.active) || {}).name || null;
const content = require('./content');

const cloud = require('./cloud');
const discord = require('./discord');
const cloudAcc = async () => { const uuid = store.active; if (!uuid) return null; const a = await ensure(uuid); return { name: a.name, uuid: a.uuid, accessToken: a.access_token }; };
let cloudInfo = { server: cloud.hasServer, owner: false, error: null };
function writeGameFiles() {}
const slug = s => String(s).replace(/\.[^.]*$/, '').toLowerCase().replace(/[^a-z0-9_-]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 33) || 'x';
const pubId = id => (String(id).startsWith('remote:') ? `owner:${String(id).slice(7)}` : id);
// Solo el owner publica sus modelos y emotes propios; el servidor rechaza a cualquiera que no lo sea.
async function publishCatalog(acc) {
  const items = (await remoteItems()).map(i => ({ id: pubId(i.id), slot: i.slot, name: i.name, cubes: i.cubes.map(q => ({ p: q.part, f: q.from, t: q.to, c: cosmetics.hexOf(q.color) })) }));
  const em = (await remoteEmotes()).map(e => ({ id: pubId(e.id), name: e.name, dur: e.dur, loop: e.loop, parts: e.parts }));
  if (!items.length && !em.length) return;
  try { await cloud.call(acc, '/catalog', { items, emotes: em }); } catch (e) { if (e.status !== 403) throw e; }
}
const MCLANG = { es: 'es_es', en: 'en_us', pt: 'pt_br', fr: 'fr_fr', de: 'de_de' };
function writeGameSettings(dir, st, first) {
  try {
    const lang = st.lang || 'es';
    fs.writeFileSync(path.join(dir, 'bonth-settings.json'), JSON.stringify({ music: st.gameMusic !== false, musicVolume: typeof st.gameVolume === 'number' ? st.gameVolume : 0.5, emoteSound: st.emoteSound !== false, emoteVolume: typeof st.emoteVolume === 'number' ? st.emoteVolume : 0.8, perfMods: true, lang, msgNotify: st.msgNotify !== false }));
    const code = MCLANG[lang] || 'en_us';
    // 1.8.9 escribe los idiomas como es_ES (las versiones nuevas, es_es)
    game.setOption(dir, 'lang', /1\.8\.9-/.test(path.basename(dir)) ? code.replace(/_(\w+)$/, (_, r) => '_' + r.toUpperCase()) : code); // el idioma del launcher manda en cada inicio
  } catch (e) { send('log', `No se pudo guardar los ajustes del juego: ${e.message}`); }
}
// Lo que cambias en el menu del juego (Shift derecho) vuelve al launcher al cerrar Minecraft.
function readGameSettings(dir) {
  try {
    const o = JSON.parse(fs.readFileSync(path.join(dir, 'bonth-settings.json'), 'utf8')), st = read();
    if (typeof o.music === 'boolean') st.gameMusic = o.music;
    if (typeof o.musicVolume === 'number') st.gameVolume = o.musicVolume;
    if (typeof o.emoteSound === 'boolean') st.emoteSound = o.emoteSound;
    if (typeof o.emoteVolume === 'number') st.emoteVolume = o.emoteVolume;
    if (typeof o.msgNotify === 'boolean') st.msgNotify = o.msgNotify;
    st.perfMods = true; // el boost de FPS siempre va activado
    writeJson('settings.json', st); send('settings', st);
  } catch {}
}
async function writeLook(dir, settings) {
  const file_ = path.join(dir, 'bonth-look.json');
  let look;
  try {
    let slim = false; try { const sk = store.active ? await skinOf(store.active) : null; slim = !!(sk && sk.slim); } catch {}
    try { const st = { ...read(), equipped: { ...(settings.equipped || {}) }, emotes: [...(settings.emotes || [])] }; if (await dropLocked(st)) { settings = { ...settings, equipped: st.equipped, emotes: st.emotes }; } } catch {}
    look = cosmetics.lookData(settings.equipped, await remoteItems(), settings.emotes, slim);
    fs.writeFileSync(file_, JSON.stringify({ name: activeName(), look, plus: (read().plus || {}).months || 0 }));
  } catch (e) { send('log', `No se pudo guardar tu look: ${e.message}`); return; }
  if (!cloud.hasServer || !activeName()) return;
  try {
    const acc = await cloudAcc();
    await publishCatalog(acc);
    const eq = {}; for (const [slot, id] of Object.entries(settings.equipped || {})) if (id) eq[slot] = pubId(id);
    await cloud.call(acc, '/look', { equipped: eq, emotes: (settings.emotes || []).map(pubId) });
    fs.writeFileSync(file_, JSON.stringify({ name: activeName(), url: cloud.BASE, token: cloud.token(acc.name), look }));
  } catch (e) { send('log', `Cosmeticos compartidos no disponibles: ${e.message}`); }
}

// Rueda de 8 espacios (16 con Bonth+): cada emote ocupa el espacio que elijas (wheelSlots) y settings.emotes sigue la misma lista sin huecos.
const wheelMaxOf = st => (Number(st && st.wheelMax) === 16 ? 16 : 8);
function normSlots(st) {
  const max = wheelMaxOf(st);
  let em = Array.isArray(st.emotes) ? st.emotes : [];
  // Wave (gratis): cada cuenta lo tiene en la rueda desde el principio, una sola vez (si luego lo quitas, no vuelve)
  if (!st.waveGiven) { st.waveGiven = 1; if (!em.includes('wave') && em.length < max) em = [...em, 'wave']; }
  let sl = Array.isArray(st.wheelSlots) ? st.wheelSlots.slice(0, max).map(x => (em.includes(x) ? x : '')) : [];
  while (sl.length < max) sl.push('');
  for (const id of em) if (!sl.includes(id)) { const i = sl.indexOf(''); if (i >= 0) sl[i] = id; }
  st.wheelSlots = sl; st.emotes = sl.filter(Boolean);
  return sl;
}
// Exclusivos: se desbloquean reclamando un codigo (o siendo owner).

// Datos por cuenta: cosmeticos puestos, emotes, rueda y exclusivos desbloqueados se guardan en cada cuenta (no en el dispositivo).
const ACC_KEYS = ['equipped', 'emotes', 'wheelSlots', 'unlocked', 'waveGiven'];
function switchAccountDataFrom(oldU, newU) { switchAccountData(oldU, newU); }
function switchAccountData(oldU, newU) {
  if (oldU === newU) return;
  const st = read(); st.perAccount ||= {};
  if (oldU) { const o = {}; for (const k of ACC_KEYS) if (st[k] !== undefined) o[k] = st[k]; st.perAccount[oldU] = o; }
  if (newU && !oldU && !st.perAccount[newU] && !Object.keys(st.perAccount).length) { st.perAccount[newU] = {}; for (const k of ACC_KEYS) if (st[k] !== undefined) st.perAccount[newU][k] = st[k]; } // primera cuenta: se queda con lo que ya tenias
  const n = (newU && st.perAccount[newU]) || {};
  st.equipped = n.equipped || {}; st.emotes = n.emotes || []; st.wheelSlots = n.wheelSlots || []; st.unlocked = n.unlocked || { items: [], emotes: [] }; st.waveGiven = n.waveGiven || 0;
  cloudInfo.owner = !!(newU && st.ownerUuids && st.ownerUuids[newU]); // se vuelve a comprobar con la cuenta nueva (grants)
  grantsP = null;
  // Monedas y Bonth+ son de cada cuenta: se borran al cambiar y se piden otra vez al servidor con la cuenta nueva.
  st.coins = 0; st.plus = null; st.wheelMax = 8; st.plusDiscount = 0; storeCache = null;
  normSlots(st);
  writeJson('settings.json', st); lastLookKey = JSON.stringify([st.equipped, st.emotes]);
  if (gameDir) syncGame(st).catch(() => {});
  send('settings', st);
  grantsReady(15000).then(r => { if (r) { storeCache = null; send('grants', { coins: r.coins, unlocked: { items: r.items || [], emotes: r.emotes || [] }, gained: 0, newItems: 0, plus: r.plus || null, wheelMax: r.wheelMax || 8 }); } }).catch(() => {});
}
const unlockedOf = st => ({ items: (st && st.unlocked && st.unlocked.items) || [], emotes: (st && st.unlocked && st.unlocked.emotes) || [] });
// Owner: lo que dijo el servidor o, mientras responde, lo que se recordo de la ultima vez (asi los exclusivos salen desde el primer momento).
const isOwnerNow = st => cloudInfo.owner || !!(st && st.ownerUuids && store.active && st.ownerUuids[store.active]);
const lockedItem = (it, st) => !!it.excl && !isOwnerNow(st) && !unlockedOf(st).items.includes(it.id);
const lockedEmote = (e, st) => !!e.excl && !isOwnerNow(st) && !unlockedOf(st).emotes.includes(e.id);
/** Quita de lo puesto (y de la rueda) los cosmeticos y emotes de pago que la cuenta ya no tiene. Devuelve true si cambio algo. */
async function dropLocked(st) {
  if (isOwnerNow(st)) return false;
  let changed = false;
  const bad = new Set((await closet()).items.filter(i => lockedItem(i, st)).map(i => i.id));
  for (const [slot, id] of Object.entries(st.equipped || {})) if (id && bad.has(id)) { delete st.equipped[slot]; changed = true; }
  const badE = new Set((await emoteList()).filter(e => lockedEmote(e, st)).map(e => e.id));
  if (Array.isArray(st.emotes)) { const n = st.emotes.filter(id => !badE.has(id)); if (n.length !== st.emotes.length) { st.emotes = n; changed = true; } }
  if (Array.isArray(st.wheelSlots)) { const n = st.wheelSlots.map(id => (id && badE.has(id) ? '' : id)); if (n.some((x, i) => x !== st.wheelSlots[i])) { st.wheelSlots = n; changed = true; } }
  return changed;
}
// Exclusivos de la cuenta (owner y codigos canjeados): se piden al abrir el launcher y antes de abrir Minecraft,
// para que no aparezcan primero los gratis y despues los de pago.
let grantsP = null;
async function refreshGrants() {
  const acc = await cloudAcc(); if (!acc) { grantsP = null; return null; }
  const r = await cloud.call(acc, '/grants', {}); cloudInfo.owner = !!r.owner;
  const st = read(); st.ownerUuids = { ...(st.ownerUuids || {}) };
  if (r.owner) st.ownerUuids[acc.uuid] = true; else delete st.ownerUuids[acc.uuid];
  st.unlocked = { items: r.items || [], emotes: r.emotes || [] }; // el servidor manda la lista completa de la cuenta
  st.coins = Number(r.coins) || 0; // Bonth Coins (las da el owner desde su archivo; se ven al reiniciar el launcher)
  // Bonth+: meses (para el color del +), 16 espacios en la rueda y 15% menos en la tienda
  st.plus = r.plus || null; st.wheelMax = Number(r.wheel) || 8; st.plusDiscount = Number(r.discount) || 0;
  // lo que ya no tiene (reinicio de la tienda, regalo quitado...) se le quita de encima y de la rueda de emotes
  try { await dropLocked(st); } catch {}
  writeJson('settings.json', st);
  return { items: r.items, emotes: r.emotes, owner: !!r.owner, coins: st.coins, plus: st.plus, wheelMax: st.wheelMax };
}
// Cada 2 minutos se vuelve a preguntar al servidor: las monedas o cosmeticos que da el owner llegan solos, sin reiniciar el launcher.
setInterval(async () => {
  try {
    const before = read(), oldCoins = Number(before.coins) || 0, oldN = unlockedOf(before).items.length + unlockedOf(before).emotes.length;
    grantsP = null; const r = await grantsReady(15000); if (!r) return;
    const n = (r.items || []).length + (r.emotes || []).length;
    if (r.coins !== oldCoins || n !== oldN || JSON.stringify(r.plus || null) !== JSON.stringify(before.plus || null)) { storeCache = null; send('grants', { coins: r.coins, unlocked: { items: r.items || [], emotes: r.emotes || [] }, gained: r.coins - oldCoins, newItems: n - oldN, plus: r.plus || null, wheelMax: r.wheelMax || 8 }); }
  } catch {}
}, 120000);
const grantsReady = (ms = 4000) => {
  if (!grantsP) grantsP = refreshGrants().catch(() => { grantsP = null; return null; });
  return Promise.race([grantsP, new Promise(r => setTimeout(() => r(null), ms))]);
};
// Lo que tiene la cuenta, para elegir cosmeticos y emotes desde dentro del juego (bonth-closet.json).
async function writeCloset(dir, settings) {
  try {
    const lang = (settings && settings.lang) || 'es', TN = require('./names-node');
    // cosmeticos de Bonth+ (marcados en el catalogo o en store.json plus.exclusive): el juego les pone el icono de Bonth+
    const plusIds = new Set(((storeCache && storeCache.data && storeCache.data.plus) || {}).exclusive || []);
    const items = (await closet()).items.filter(i => !lockedItem(i, settings)).map(i => ({ id: i.id, slot: i.slot, name: TN(i.name, lang, i.tr), cat: i.cat || cosmetics.catOf(i), locked: lockedItem(i, settings), ...(i.plus || plusIds.has(i.id) ? { plus: true } : {}) }));
    const cats = cosmetics.CATS.map(c => ({ id: c.id, name: TN(c.name, lang), slot: c.slot }));
    const emotes = (await emoteList()).filter(e => !lockedEmote(e, settings)).map(e => ({ id: e.id, name: TN(e.name, lang, e.tr), cat: e.cat || 'gratis', locked: lockedEmote(e, settings), dur: e.dur, loop: !!e.loop, parts: e.parts }));
    const emoteCats = cosmetics.EMOTE_CATS.map(c => ({ id: c.id, name: TN(c.name, lang) }));
    const eq = {}; for (const [slot, id] of Object.entries(settings.equipped || {})) if (id) eq[slot] = id;
    fs.writeFileSync(path.join(dir, 'bonth-closet.json'), JSON.stringify({ slots: Object.entries(cosmetics.SLOTS).map(([id, name]) => ({ id, name: TN(name, lang) })), cats, emoteCats, items, emotes, equipped: eq, wheel: (settings.emotes || []).filter(id => emotes.some(e => e.id === id)), slots8: normSlots(settings), wheelMax: wheelMaxOf(settings) }));
  } catch (e) { send('log', `No se pudo escribir el closet: ${e.message}`); }
}
// Skins de todas las cuentas guardadas: el juego las usa para dibujar tu cabeza y el mini cuerpo de los emotes.
async function writeSkins(dir) {
  try {
    const d = path.join(dir, 'bonth-skins'); fs.mkdirSync(d, { recursive: true });
    for (const a of store.list) {
      const sk = await skinOf(a.uuid, a.name);
      if (sk) fs.writeFileSync(path.join(d, `${a.name.toLowerCase().replace(/[^a-z0-9_]/g, '')}.png`), Buffer.from(sk.data.split(',')[1], 'base64'));
    }
  } catch {}
}
// Vistas previas de los cosmeticos (las dibuja el launcher) para mostrarlas dentro del juego.
let thumbs = {};
function writeThumbs(dir) {
  try {
    const d = path.join(dir, 'bonth-skins'); fs.mkdirSync(d, { recursive: true });
    for (const [id, url] of Object.entries(thumbs)) {
      const m = /^data:image\/png;base64,(.+)$/.exec(String(url));
      if (m && m[1].length < 4000000) { // hojas mas grandes (vistas previas mas nitidas)
        const f = path.join(d, 'cos-' + id.toLowerCase().replace(/[^a-z0-9_-]/g, '_') + '.png'), buf = Buffer.from(m[1], 'base64');
        // Solo se reescribe si cambio (el juego recarga la imagen cuando el archivo cambia).
        try { if (fs.existsSync(f) && fs.statSync(f).size === buf.length && fs.readFileSync(f).equals(buf)) continue; } catch {}
        fs.writeFileSync(f, buf);
      }
    }
  } catch {}
}
handle('thumbs', (o) => { if (o && typeof o === 'object') { thumbs = { ...thumbs, ...o }; if (gameDir) writeThumbs(gameDir); } return true; });
async function syncGame(settings) { if (!gameDir) return; await writeLook(gameDir, settings); await writeCloset(gameDir, settings); }

// ---- Pedidos desde el juego (anadir cuenta, amigos...) ----
async function gameAccounts() {
  const out = [];
  for (const a of store.list) { try { const x = await ensure(a.uuid); out.push({ name: x.name, uuid: x.uuid, token: x.access_token }); } catch (e) { send('log', `Aviso: ${e.message}`); } }
  return out;
}
async function writeAccounts() {
  if (!gameDir) return;
  try { fs.writeFileSync(path.join(gameDir, 'bonth-accounts.json'), JSON.stringify({ accounts: await gameAccounts() })); } catch {}
}
async function handleRequests() {
  if (!gameDir || processing) return;
  const f = path.join(gameDir, 'bonth-request.json');
  if (!fs.existsSync(f)) return;
  processing = true;
  try {
    let reqs = [];
    try { reqs = JSON.parse(fs.readFileSync(f, 'utf8')); } catch {}
    fs.rmSync(f, { force: true });
    for (const r of Array.isArray(reqs) ? reqs : []) {
      try {
        if (r.type === 'addAccount') { win.show(); win.focus(); remember(await auth.exchange(await signIn()), false); await writeAccounts(); send('accounts', publicAccounts()); }
        else if (r.type === 'equip' || r.type === 'wheel') {
          const st = read(), ok = new Set((await closet()).items.filter(i => !lockedItem(i, st)).map(i => i.id));
          if (r.type === 'equip') {
            if (!cosmetics.SLOTS[r.slot]) continue;
            st.equipped = st.equipped || {};
            if (!r.id) delete st.equipped[r.slot]; else if (ok.has(String(r.id))) st.equipped = cosmetics.equipWith(st.equipped, { slot: r.slot, id: String(r.id) });
          } else {
            const em = (await emoteList()).filter(e => !lockedEmote(e, st)).map(e => e.id), id = String(r.id || '');
            st.emotes = (st.emotes || []).filter(x => em.includes(x));
            const sl = normSlots(st);
            if (Number.isInteger(r.slot) && r.slot >= 0 && r.slot < wheelMaxOf(st)) {
              if (!id) sl[r.slot] = '';
              else if (em.includes(id)) { const o = sl.indexOf(id); if (o >= 0) sl[o] = ''; sl[r.slot] = id; }
              st.wheelSlots = sl; st.emotes = sl.filter(Boolean);
            } else if (st.emotes.includes(id)) st.emotes = st.emotes.filter(x => x !== id);
            else if (em.includes(id) && st.emotes.length < wheelMaxOf(st)) st.emotes.push(id);
            normSlots(st);
          }
          writeJson('settings.json', st); lastLookKey = JSON.stringify([st.equipped, st.emotes]); await syncGame(st); send('settings', st);
        }
        else if (r.type === 'removeAccount') { store.list = store.list.filter(a => a.uuid !== r.uuid); sessions.delete(r.uuid); if (store.active === r.uuid) { const nx = store.list.length ? store.list[0].uuid : null; store.active = nx; switchAccountData(null, nx); } saveStore(); await writeAccounts(); send('accounts', publicAccounts()); }
      } catch (e) { send('log', `Pedido del juego: ${e.message}`); }
    }
  } finally { processing = false; }
}
// Si el juego se cierra con error, se lee el registro y se muestran las lineas importantes (sirven para saber que version falla y por que).
// Si un mod de FPS hace fallar el juego, se desactiva solo (queda como .disabled y no se vuelve a bajar) y el siguiente arranque va sin el.
// Se busca su nombre solo en las lineas del error (no en la lista de mods del reporte). En 26.x, si se cae antes de cargar, se quitan los de render.
let readyAt = 0, startedAt = 0;
const PERF_SIGS = { sodium: /caffeinemc|jellysquid|sodium/i, immediatelyfast: /immediatelyfast/i, entityculling: /entityculling/i, moreculling: /moreculling/i, badoptimizations: /badoptimizations/i,
  'dynamic-fps': /dynamic_?fps/i, krypton: /krypton/i, noisium: /noisium/i, scalablelux: /scalablelux/i, threadtweak: /threadtweak/i,
  'c2me-fabric': /c2me|ishland/i, 'particle-core': /particle_?core|particlecore/i, clumps: /blamejared\.clumps|clumps/i };
function perfGuard(dir, version, beforeReady) {
  try {
    if (!dir) return;
    const modsDir = path.join(dir, 'mods'), metaFile = path.join(modsDir, 'bonth-mods.json');
    let meta = {}; try { meta = JSON.parse(fs.readFileSync(metaFile, 'utf8')); } catch { return; }
    const texts = [];
    const crashDir = path.join(dir, 'crash-reports');
    if (fs.existsSync(crashDir)) { const f = fs.readdirSync(crashDir).filter(x => x.endsWith('.txt')).map(x => ({ x, t: fs.statSync(path.join(crashDir, x)).mtimeMs })).sort((a, b) => b.t - a.t)[0]; if (f && Date.now() - f.t < 5 * 60e3) texts.push(...fs.readFileSync(path.join(crashDir, f.x), 'utf8').split(/\r?\n/)); }
    const lf = path.join(dir, 'logs', 'latest.log'); if (fs.existsSync(lf)) texts.push(...fs.readFileSync(lf, 'utf8').split(/\r?\n/).slice(-400));
    const errLines = texts.filter(l => /^\s+at |Caused by|Exception|Mixin apply|mixin.*(failed|error)|Critical injection|InvalidInjection/i.test(l)).join('\n');
    let bad = Object.keys(PERF_SIGS).filter(id => PERF_SIGS[id].test(errLines));
    if (!bad.length && beforeReady && /^26\./.test(String(version))) bad = ['sodium', 'immediatelyfast', 'entityculling', 'moreculling'];
    const off = [];
    for (const id of bad) for (const [f, m] of Object.entries(meta)) {
      if (!m || (m.slug !== id && m.id !== id)) continue;
      const full = path.join(modsDir, f);
      if (fs.existsSync(full)) { try { fs.renameSync(full, full + '.disabled'); off.push(m.title || id); } catch {} }
    }
    if (off.length) send('log', `Se desactivo ${off.join(', ')} porque hizo fallar el juego. Vuelve a darle a Jugar.`);
  } catch {}
}
function diagnose(dir, code) {
  try {
    if (!dir) return;
    // Si el juego llego a "Stopping!" y la caida fue al cerrar (fallo nativo de SDL/LWJGL en 26.x), no es un error del juego: no se asusta al jugador.
    try {
      const lf0 = path.join(dir, 'logs', 'latest.log');
      if (fs.existsSync(lf0) && /Stopping!/.test(fs.readFileSync(lf0, 'utf8').split(/\r?\n/).slice(-15).join('\n')) && [3221226505, 3221225477, -1073740791, -1073741819].includes(Number(code))) { send('log', [`El juego se cerro bien, con un fallo nativo al salir (${code})`, `The game closed fine, with a native error on exit (${code})`, `O jogo fechou bem, com uma falha nativa ao sair (${code})`][{ es: 0, en: 1, pt: 2 }[read().lang || 'es'] ?? 0]); return; }
    } catch {}
    const L = { es: 0, en: 1, pt: 2 }[read().lang || 'es'] ?? 0, T = (es, en, pt) => [es, en, pt][L];
    const out = [];
    const crashDir = path.join(dir, 'crash-reports');
    if (fs.existsSync(crashDir)) {
      const f = fs.readdirSync(crashDir).filter(x => x.endsWith('.txt')).map(x => ({ x, t: fs.statSync(path.join(crashDir, x)).mtimeMs })).sort((a, b) => b.t - a.t)[0];
      if (f && Date.now() - f.t < 5 * 60e3) out.push('== ' + f.x, ...fs.readFileSync(path.join(crashDir, f.x), 'utf8').split(/\r?\n/).slice(0, 40));
    }
    // Si Java se cae por dentro (codigos como 3221226505 / 3221225477) deja un hs_err con el motivo; el launcher lo pide en logs/.
    try {
      const ld = path.join(dir, 'logs');
      // Se busca en logs/ y tambien en la carpeta de la instancia (si Java no pudo usar la ruta pedida, lo deja ahi).
      const hs = [ld, dir].filter(d => fs.existsSync(d)).flatMap(d => fs.readdirSync(d).filter(x => /^hs_err/.test(x)).map(x => ({ x, p: path.join(d, x), t: fs.statSync(path.join(d, x)).mtimeMs }))).sort((a, b) => b.t - a.t)[0] || null;
      if (hs && Date.now() - hs.t < 10 * 60e3) {
        const hl = fs.readFileSync(hs.p, 'utf8').split(/\r?\n/);
        out.push('== ' + hs.x + T(' (caida nativa de Java)', ' (Java native crash)', ' (falha nativa do Java)'), ...hl.filter(l => /^# (Problematic frame|[CJVv] |EXCEPTION|SIGSEGV|A fatal|Java VM|Native frames)|^#\s+(C|J|V)\s+\[|Current thread|^Host:|^# Java|^# JRE|vulkan|opengl|nvoglv|atio|ig\d|amdxx|\.dll/i.test(l)).slice(0, 40));
      }
      else out.push(T('== sin hs_err: Java no alcanzo a escribir el motivo (probable caida en un hilo nativo: driver de video, SDL, audio o un programa que se mete en el juego)', '== no hs_err: Java could not write the reason (likely a crash in a native thread: video driver, SDL, audio or a program hooking into the game)', '== sem hs_err: o Java nao conseguiu escrever o motivo (provavel falha em uma thread nativa: driver de video, SDL, audio ou um programa que se injeta no jogo)'));
      const lo = path.join(ld, 'launcher-output.txt');
      if (fs.existsSync(lo)) {
        const ol = fs.readFileSync(lo, 'utf8').split(/\r?\n/);
        // Programas que inyectan ganchos en el juego (grabadores/overlays como Medal) escriben "activate hook" y son una causa comun de caidas nativas
        if (ol.some(l => /activate hook/i.test(l))) out.push(T('== AVISO: otro programa se metio en el juego ("activate hook": grabador u overlay, por ejemplo Medal). Cierralo o desactiva su captura para Minecraft y prueba otra vez.', '== WARNING: another program hooked into the game ("activate hook": a recorder or overlay, e.g. Medal). Close it or disable its capture for Minecraft and try again.', '== AVISO: outro programa se injetou no jogo ("activate hook": gravador ou overlay, por exemplo Medal). Feche-o ou desative a captura para o Minecraft e tente de novo.'));
        out.push(T('== salida del juego (final)', '== game output (end)', '== saida do jogo (final)'), ...ol.slice(-25));
      }
    } catch {}
    const lf = path.join(dir, 'logs', 'latest.log');
    if (fs.existsSync(lf)) {
      const lines = fs.readFileSync(lf, 'utf8').split(/\r?\n/);
      const bad = lines.filter(l => /(\/ERROR\]|Exception|Caused by|Mixin apply failed|Incompatible|crash|Could not execute entrypoint|NoSuchMethodError|NoClassDefFoundError)/i.test(l));
      out.push(T('== latest.log (lineas con error)', '== latest.log (error lines)', '== latest.log (linhas com erro)'), ...bad.slice(0, 40), T('== final del log', '== end of log', '== final do log'), ...lines.slice(-25));
    }
    const text = `${T('Codigo de salida', 'Exit code', 'Codigo de saida')}: ${code}\n${T('Version', 'Version', 'Versao')}: ${path.basename(path.dirname(dir))} / ${path.basename(dir)}\n` + out.join('\n');
    fs.writeFileSync(path.join(app.getPath('userData'), 'ultimo-error.txt'), text);
    send('crash', text.slice(0, 12000));
  } catch {}
}
// En 26.x el mod escribe "[Bonth] HUD 26.x activo" al dibujar su primer HUD. Si el juego se cierra sin esa linea, se muestran las lineas de Bonth del registro para saber por que.
function diagnoseBonth(dir, version) {
  try {
    if (!dir || !/^26\./.test(String(version))) return;
    const lf = path.join(dir, 'logs', 'latest.log');
    if (!fs.existsSync(lf)) return;
    const lines = fs.readFileSync(lf, 'utf8').split(/\r?\n/);
    if (lines.some(l => /Mod 26\.x (iniciado|started)|HUD 26\.x (activo|active)/.test(l))) return;
    const rel = lines.filter(l => /bonth|fabric-api|Incompatible|Mixin apply failed|Could not execute entrypoint|ModResolution|requires/i.test(l)).slice(0, 60);
    const mods = fs.existsSync(path.join(dir, 'mods')) ? fs.readdirSync(path.join(dir, 'mods')).join(', ') : '(sin carpeta mods)';
    const L = { es: 0, en: 1, pt: 2 }[read().lang || 'es'] ?? 0, T = (es, en, pt) => [es, en, pt][L];
    const text = T(`El Bonth Mod no dibujo su HUD en ${version}. Copia este texto y mandalo.`, `Bonth Mod did not draw its HUD in ${version}. Copy this text and send it.`, `O Bonth Mod nao desenhou o HUD em ${version}. Copie este texto e envie.`) + `\n${T('Mods instalados', 'Installed mods', 'Mods instalados')}: ${mods}\n== ${T('lineas relacionadas', 'related lines', 'linhas relacionadas')}\n` + (rel.join('\n') || '-') + `\n== ${T('final del log', 'end of log', 'final do log')}\n` + lines.slice(-30).join('\n');
    fs.writeFileSync(path.join(app.getPath('userData'), 'diagnostico-26x.txt'), text);
    send('crash', text.slice(0, 12000));
  } catch {}
}
function applyThrottle() { try { if (win && !win.isDestroyed()) win.webContents.setBackgroundThrottling(!watcher); } catch {} }
// Discord: el mod deja en bonth-status.json el servidor en el que estas (o un jugador / menu); se lee cada 2 s.
let statusTick = 0, statusTime = 0;
function readStatus(dir) {
  try {
    const f = path.join(dir, 'bonth-status.json'), t = fs.statSync(f).mtimeMs;
    if (t === statusTime) return;
    statusTime = t;
    discord.server(JSON.parse(fs.readFileSync(f, 'utf8')));
  } catch {}
}
function watchGame(dir) {
  gameDir = dir; statusTime = 0;
  try { fs.unlinkSync(path.join(dir, 'bonth-status.json')); } catch {}
  try { require('./media').start(dir); } catch {}
  setTimeout(applyThrottle, 0); clearInterval(watcher);
  watcher = setInterval(() => { handleRequests().catch(() => {}); if (++statusTick % 8 === 0 && gameDir) readStatus(gameDir); }, 250);
}
function unwatchGame() { try { require('./media').stop(); } catch {} clearInterval(watcher); watcher = null; gameDir = null; applyThrottle(); }

// ---- Mods e inventario ----
const remoteItems = () => content.items(app.getPath('userData'), activeName()).catch(() => []);
const remoteEmotes = () => content.emotes(app.getPath('userData'), activeName()).catch(() => []);
const emoteList = async () => { cosmetics.setCustomEmotes(await remoteEmotes()); return cosmetics.allEmotes(); };
const closet = async () => ({ slots: cosmetics.SLOTS, cats: cosmetics.CATS, items: [...cosmetics.ITEMS, ...(await remoteItems())].map(i => (i.cat ? i : { ...i, cat: cosmetics.catOf(i) })) });
const modsDir = (v, l) => { const d = path.join(game.instanceDir(root(), v, l), 'mods'); fs.mkdirSync(d, { recursive: true }); return d; };
async function pickFiles(filters, many) {
  const r = await dialog.showOpenDialog(win, { properties: many ? ['openFile', 'multiSelections'] : ['openFile'], filters });
  return r.canceled ? [] : r.filePaths;
}

// Solo se ofrecen las versiones que traen el Bonth Mod (las demas se quitan). Sin ningun jar (modo desarrollo) se muestran todas.
handle('load', async () => {
  await Promise.all([grantsReady(4000), emoteList().catch(() => {}), closet().catch(() => {})]); // la primera pantalla ya trae todo
  const all = (await game.versions()).map(v => ({ ...v, bonth: !!game.modJar(bundled(), v.id) }));
  const withMod = all.filter(v => v.bonth);
  applyPack(read());
  return { settings: read(), versions: withMod.length ? withMod : all, bonthVersion: game.BONTH_VERSION, appVersion: app.getVersion(), ramGb: Math.max(2, Math.floor(require('os').totalmem() / 2 ** 30)) };
});

// ---- Imagen oficial de cada version (la misma que muestra el launcher de Mojang), descargada desde los servidores de Mojang y guardada en cache ----
const ART_HOST = 'launchercontent.mojang.com';
let patchNotes = null;
async function loadPatchNotes() {
  if (patchNotes) return patchNotes;
  const f = file('patchnotes.json');
  try { if (Date.now() - fs.statSync(f).mtimeMs < 864e5) return (patchNotes = JSON.parse(fs.readFileSync(f, 'utf8'))); } catch {}
  try {
    const r = await fetch(`https://${ART_HOST}/v2/javaPatchNotes.json`, { headers: { 'User-Agent': 'BonthLauncher/0.2' } });
    if (!r.ok) throw new Error(r.status);
    patchNotes = (await r.json()).entries || [];
    fs.writeFileSync(f, JSON.stringify(patchNotes));
  } catch { try { patchNotes = JSON.parse(fs.readFileSync(f, 'utf8')); } catch { patchNotes = []; } }
  return patchNotes;
}
const mimeOf = b => (b[0] === 0x89 ? 'image/png' : b[0] === 0xff ? 'image/jpeg' : b.slice(0, 4).toString() === 'RIFF' ? 'image/webp' : 'image/jpeg');
handle('versionArt', async ids => {
  const out = {}, list = await loadPatchNotes();
  fs.mkdirSync(file('art'), { recursive: true });
  await Promise.all((Array.isArray(ids) ? ids.slice(0, 80) : []).map(async id => {
    if (!/^[0-9.]+$/.test(String(id))) return;
    const cache = file(`art/${id}.img`);
    try {
      let buf;
      if (fs.existsSync(cache)) buf = fs.readFileSync(cache);
      else {
        // Versiones sin imagen propia en la lista de Mojang (como la 1.8.9): la imagen oficial de la version mas vieja que tenga
        const rel = list.filter(x => x.image && x.image.url && /^1\.\d+(\.\d+)?$/.test(x.version || ''));
        const old = rel.sort((a, b) => { const p = v => v.split('.').map(Number); const [x, y] = [p(a.version), p(b.version)]; return (x[1] - y[1]) || ((x[2] || 0) - (y[2] || 0)); })[0];
        const e = list.find(x => x.version === id && x.image && x.image.url) || old;
        if (!e) return;
        const u = new URL(e.image.url, `https://${ART_HOST}/`);
        if (u.hostname !== ART_HOST) return;
        const r = await fetch(u); if (!r.ok) return;
        buf = Buffer.from(await r.arrayBuffer());
        if (buf.length > 4e6) return;
        fs.writeFileSync(cache, buf);
      }
      out[id] = `data:${mimeOf(buf)};base64,${buf.toString('base64')}`;
    } catch {}
  }));
  return out;
});
handle('openLogs', (v, l) => shell.openPath(path.join(game.instanceDir(root(), v, l), 'logs')));
let lastLookKey = '';
handle('save', s => {
  writeJson('settings.json', s);
  applyPack(s);
  const key = JSON.stringify([s.equipped, s.emotes]);
  if (gameDir) writeGameSettings(gameDir, s, false);
  if (gameDir && key !== lastLookKey) syncGame(s).catch(() => {});
  lastLookKey = key;
});
handle('accounts', () => publicAccounts());
handle('restore', async () => { if (store.active) await ensure(store.active); return publicAccounts(); });
handle('addAccount', async () => { remember(await auth.exchange(await signIn()), true); content.refresh(); return publicAccounts(); });
handle('switchAccount', async uuid => { if (!store.list.some(a => a.uuid === uuid)) throw new Error('Cuenta desconocida'); await ensure(uuid); { const prev = store.active; store.active = uuid; switchAccountData(prev, uuid); } saveStore(); content.refresh(); return publicAccounts(); });
handle('removeAccount', uuid => {
  store.list = store.list.filter(a => a.uuid !== uuid); sessions.delete(uuid);
  if (store.active === uuid) { const nx = store.list.length ? store.list[0].uuid : null; store.active = nx; try { const st = read(); if (st.perAccount) delete st.perAccount[uuid]; writeJson('settings.json', st); } catch {} switchAccountDataFrom(null, nx); }
  saveStore(); return publicAccounts();
});
// ---- Modpacks (.bnt) ----
const modpacks = require('./modpacks');
// (safe se define mas abajo en este archivo: aqui va una copia para usarla ya al cargar)
const safeMp = fn => async (...a) => { try { return await fn(...a); } catch (e) { return { error: String((e && e.message) || e) }; } };
function applyPack(st) {
  try {
    const p = st && st.modpack ? modpacks.get(root(), st.modpack) : null;
    game.setActivePack(p && p.version === st.version && p.loader === st.loader ? { dir: modpacks.dirOf(root(), p.id), version: p.version, loader: p.loader } : null);
  } catch { game.setActivePack(null); }
}
handle('modpacks', safeMp(() => modpacks.list(root())));
handle('modpackCreate', safeMp(o => {
  o = o || {};
  if (!game.validVersion(o.version, o.loader)) throw new Error('Version o cargador invalido');
  const acc = store.list.find(a => a.uuid === store.active);
  return modpacks.create(root(), { name: o.name, version: o.version, loader: o.loader, author: acc ? acc.name : '', copyFrom: o.copy ? game.baseInstanceDir(root(), o.version, o.loader) : null, base: game.baseInstanceDir(root(), o.version, o.loader) });
}));
handle('modpackRename', safeMp((id, name) => modpacks.rename(root(), id, name)));
handle('modpackRemove', safeMp(id => { if (busy) throw new Error('Cierra el juego primero'); modpacks.remove(root(), id); return true; }));
handle('modpackOpen', safeMp(id => shell.openPath(modpacks.dirOf(root(), id))));
handle('modpackExport', safeMp(async id => {
  const p = modpacks.get(root(), id); if (!p) throw new Error('No existe ese modpack');
  const r = await dialog.showSaveDialog(win, { title: 'Exportar modpack', defaultPath: path.join(app.getPath('downloads'), `${p.name.replace(/[^\w\- ]+/g, '').trim() || 'modpack'}.bnt`), filters: [{ name: 'Modpack de Bonth Client', extensions: ['bnt'] }] });
  if (r.canceled || !r.filePath) return null;
  const out = await modpacks.exportTo(root(), id, /\.bnt$/i.test(r.filePath) ? r.filePath : r.filePath + '.bnt');
  shell.showItemInFolder(out);
  return out;
}));
handle('modpackImport', safeMp(async file => {
  if (!file) {
    const r = await dialog.showOpenDialog(win, { title: 'Importar modpack', properties: ['openFile'], filters: [{ name: 'Modpack de Bonth Client', extensions: ['bnt'] }] });
    if (r.canceled || !r.filePaths[0]) return null;
    file = r.filePaths[0];
  }
  return modpacks.importFrom(root(), String(file), game.validVersion, (v, l) => game.baseInstanceDir(root(), v, l));
}));
// .bnt abierto con doble clic (asociacion de archivos) o pasado al launcher ya abierto
let pendingBnt = null;
function bntArg(argv) {
  const f = (argv || []).find(a => /\.bnt$/i.test(String(a)) && fs.existsSync(String(a)));
  if (!f) return;
  if (win && uiReadyBnt) send('modpackFile', f); else pendingBnt = f;
}
let uiReadyBnt = false;
handle('modpackPending', () => { uiReadyBnt = true; const f = pendingBnt; pendingBnt = null; return f; });
// 1.8.9: config propia (por defecto) o la misma que en las otras versiones (se copia la de la ultima version que usaste)
function config189(st) {
  if (st.version !== '1.8.9' || st.cfg189 !== 'copy') return;
  try {
    const inst = path.join(root(), 'instances');
    let best = null;
    for (const d of fs.readdirSync(inst)) {
      if (d.startsWith('1.8.9')) continue;
      const f = path.join(inst, d, 'config', 'bonth', 'config.json');
      try { const m = fs.statSync(f).mtimeMs; if (!best || m > best.m) best = { f, m }; } catch {}
    }
    if (!best) return;
    const to = path.join(game.instanceDir(root(), st.version, st.loader), 'config', 'bonth');
    fs.mkdirSync(to, { recursive: true });
    fs.copyFileSync(best.f, path.join(to, 'config.json'));
    send('log', 'Config de Bonth copiada de ' + path.basename(path.dirname(path.dirname(path.dirname(best.f)))));
  } catch (e) { send('log', 'No se pudo copiar la config: ' + e.message); }
}
handle('play', async settings => {
  await Promise.all([emoteList(), closet(), grantsReady(5000)]); // todo cargado (gratis y exclusivos) antes de abrir el juego
  if (!store.active) throw new Error('Primero agrega una cuenta (arriba a la derecha)');
  if (busy) throw new Error('El juego ya esta abierto o iniciando');
  busy = true;
  try {
    // Ajustes de esta version (memoria, resolucion, servidor al abrir, cuenta) si estan activados en su configuracion; si no, los generales.
    const key = `${settings.version}-${settings.loader}`, ov = (settings.inst || {})[key] || {}, on = k => ov[k] && ov[k].on;
    const pick = (k, g) => on(k) ? ov[k] : g;
    const mem = pick('memory', { mb: settings.ramMb || settings.ram * 1024 }), res = pick('resolution', settings.resolution || {}), win2 = pick('closeQuit', { v: !!settings.quitOnClose }), show = pick('closeShow', { v: settings.showOnClose !== false });
    settings = { ...settings, effective: { ramMb: mem.mb, width: res.w, height: res.h, fullscreen: !!res.fullscreen, maximized: !!res.maximized, join: on('join') ? String(ov.join.address || '').trim() : '' } };
    if (res.maximized) { try { const wa = require('electron').screen.getPrimaryDisplay().workAreaSize; settings.effective.width = wa.width; settings.effective.height = wa.height; } catch {} }
    const useAcc = on('account') && store.list.some(a => a.uuid === ov.account.uuid) ? ov.account.uuid : store.active;
    const current = await ensure(useAcc);
    const accounts = await gameAccounts();
    afterGame = { quit: !!win2.v, show: show.v !== false };
    applyPack(settings);
    config189(settings);
    send('progress', { label: 'Preparando...', pct: 2 });
    startedAt = Date.now(); readyAt = 0;
    await game.play({
      root: root(), auth: current, accounts, settings, bundled: bundled(),
      log: m => send('log', m),
      progress: (label, pct) => send('progress', { label, pct }),
      ready: () => { readyAt = Date.now(); send('game-ready'); if (read().launcherOnPlay === 'hide' && win) win.hide(); },
      started: pid => titleWindow(pid, `Minecraft ${settings.version} - Bonth Client`),
      prepare: dir => { try { discord.set('Minecraft ' + settings.version, Date.now()); } catch {} writeGameSettings(dir, settings, true); writeLook(dir, settings); writeCloset(dir, settings); writeSkins(dir); watchGame(dir); writeThumbs(dir); },
      closed: c => { try { discord.set('Launcher'); } catch {} const gd = gameDir; readGameSettings(gd); busy = false; stopTitler(); unwatchGame(); if (c) { perfGuard(gd, settings.version, !readyAt); diagnose(gd, c); } else diagnoseBonth(gd, settings.version); send('log', `Juego cerrado (${c})`); send('game-closed'); updateAfterGame(); if (afterGame.quit) { quitting = true; app.quit(); } else if (afterGame.show) showWin(); }
    });
  } catch (e) { busy = false; unwatchGame(); send('game-closed'); throw e; }
});
handle('search', o => game.search(o));
handle('project', (id, v, type) => game.project(id, v, type));
handle('install', (v, l, id, type) => game.installPack(root(), v, l, id, type));
handle('mods', (v, l) => {
  const d = modsDir(v, l), meta = game.readMeta(d);
  return fs.readdirSync(d).filter(f => (f.endsWith('.jar') || f.endsWith('.jar.disabled')) && f !== 'bonth-client.jar')
    .map(f => { const base = f.replace(/\.disabled$/, ''); return { file: f, enabled: !f.endsWith('.disabled'), ...meta[base] }; });
});
handle('toggleMod', (v, l, n) => {
  const d = modsDir(v, l), f = path.basename(n);
  const to = f.endsWith('.disabled') ? f.slice(0, -9) : `${f}.disabled`;
  fs.renameSync(path.join(d, f), path.join(d, to));
});
handle('removeMod', (v, l, n) => fs.rmSync(path.join(modsDir(v, l), path.basename(n)), { force: true }));
handle('addMods', async (v, l) => {
  for (const f of await pickFiles([{ name: 'Mods', extensions: ['jar'] }], true)) fs.copyFileSync(f, path.join(modsDir(v, l), path.basename(f)));
});
handle('optifine', async v => {
  const [f] = await pickFiles([{ name: 'OptiFine', extensions: ['jar'] }]);
  if (!f) return false;
  const name = path.basename(f);
  if (!/optifine/i.test(name) || !name.includes(v)) throw new Error(`Elige el .jar de OptiFine para ${v}`);
  fs.copyFileSync(f, path.join(modsDir(v, v === '1.8.9' ? 'optifine' : 'forge'), name));
  return true;
});
handle('openMods', (v, l) => shell.openPath(modsDir(v, l)));
handle('optifineWeb', () => shell.openExternal('https://optifine.net/downloads'));
handle('openExternal', url => { if (/^https?:\/\//i.test(url)) return shell.openExternal(url); });
handle('wardrobe', async () => { await grantsReady(3000); const c = await closet(), st = read(); return { ...c, items: c.items.filter(i => !lockedItem(i, st)).map(i => ({ ...i, locked: lockedItem(i, st) })) }; });
handle('emotes', async () => { await grantsReady(3000); const st = read(); return (await emoteList()).filter(e => !lockedEmote(e, st)).map(e => ({ ...e, cat: e.cat || 'gratis', locked: lockedEmote(e, st) })); });
handle('cloudStatus', () => cloudInfo);
// ---- Codigos: reclamar (todos) y crear/borrar (solo el owner, el servidor lo comprueba) ----
const safe = fn => async (...a) => { try { return await fn(...a); } catch (e) { return { error: String((e && e.message) || e) }; } };
handle('claim', safe(async code => {
  const r = await cloud.call(await cloudAcc(), '/claim', { code: String(code || '') }), st = read(), u = unlockedOf(st);
  if (typeof r.balance === 'number') { st.coins = r.balance; writeJson('settings.json', st); }
  return { ok: true, items: r.items, emotes: r.emotes, coins: r.coins || 0, balance: r.balance, unlocked: { items: [...new Set([...u.items, ...r.items])], emotes: [...new Set([...u.emotes, ...r.emotes])] } };
}));
handle('grants', safe(async () => { grantsP = null; const r = await grantsReady(15000); if (!r) throw new Error('sin respuesta del servidor'); return r; }));
handle('codesList', safe(async () => cloud.call(await cloudAcc(), '/codes/list', {})));
handle('adminUsers', safe(async () => cloud.call(await cloudAcc(), '/admin/users', {})));
// ---- Tienda: precios y paquetes vienen del servidor (se cambian sin actualizar el launcher); la compra la valida el servidor ----
let storeCache = null;
handle('store', safe(async () => {
  if (storeCache && Date.now() - storeCache.at < 5 * 60e3) return storeCache.data;
  const r = await fetch(cloud.BASE + '/store', { signal: AbortSignal.timeout(9000) }); if (!r.ok) throw new Error('sin respuesta del servidor');
  const data = await r.json(); storeCache = { at: Date.now(), data }; return data;
}));
// La tienda completa para la pantalla: precios + los cosmeticos/emotes (aunque esten bloqueados) + saldo y lo que ya tienes.
handle('shop', safe(async () => {
  await grantsReady(5000);
  let data = storeCache && storeCache.data;
  if (!data || Date.now() - storeCache.at > 5 * 60e3) { const r = await fetch(cloud.BASE + '/store', { signal: AbortSignal.timeout(9000) }); if (!r.ok) throw new Error('sin respuesta del servidor'); data = await r.json(); storeCache = { at: Date.now(), data }; }
  const st = read(), c = await closet(), ems = await emoteList();
  const px = (data.plus && Array.isArray(data.plus.exclusive)) ? data.plus.exclusive : []; // lo exclusivo de Bonth+ (para la vitrina que va pasando)
  const ids = new Set([...Object.keys(data.items || {}), ...(data.bundles || []).flatMap(b => b.items || []), ...px]), eids = new Set([...Object.keys(data.emotes || {}), ...(data.bundles || []).flatMap(b => b.emotes || []), ...px]);
  return { ...data, catalog: c.items.filter(i => ids.has(i.id)), emoteCatalog: ems.filter(e => eids.has(e.id)), coins: Number(st.coins) || 0, owner: isOwnerNow(st), unlocked: unlockedOf(st), myPlus: st.plus || null, discount: Number(st.plusDiscount) || 0 };
}));
handle('buy', safe(async id => {
  const r = await cloud.call(await cloudAcc(), '/buy', { id: String(id || '') }), st = read();
  st.unlocked = { items: r.items || [], emotes: r.emotes || [] }; st.coins = Number(r.coins) || 0; writeJson('settings.json', st);
  return { ok: true, coins: st.coins, unlocked: st.unlocked };
}));

handle('gift', safe(async (id, to) => {
  const r = await cloud.call(await cloudAcc(), '/gift', { id: String(id || ''), to: String(to || '') }), st = read();
  st.coins = Number(r.coins) || 0; writeJson('settings.json', st);
  return { ok: true, coins: st.coins, to: r.to };
}));

// ---- Skin de la cuenta activa (para las vistas previas 3D) ----
const skinCache = new Map();
async function skinOf(uuid, name) {
  if (skinCache.has(uuid)) return skinCache.get(uuid);
  const cacheFile = file(`skin-${uuid}.json`);
  let out = null;
  try {
    const prof = await (await fetch(`https://sessionserver.mojang.com/session/minecraft/profile/${uuid}`)).json();
    const tex = JSON.parse(Buffer.from(prof.properties.find(p => p.name === 'textures').value, 'base64').toString('utf8')).textures.SKIN;
    const png = Buffer.from(await (await fetch(tex.url)).arrayBuffer());
    out = { data: `data:image/png;base64,${png.toString('base64')}`, slim: !!(tex.metadata && tex.metadata.model === 'slim') };
    fs.writeFileSync(cacheFile, JSON.stringify(out));
  } catch { out = readJson(`skin-${uuid}.json`, null); }
  if (out) skinCache.set(uuid, out);
  return out;
}
handle('skin', async () => { const uuid = store.active; return uuid ? skinOf(uuid) : null; });
handle('news', () => content.news(app.getPath('userData')).catch(() => []));
// Usuarios de Bonth Client conectados ahora (el servidor cuenta los que mandaron senal hace poco).
handle('onlineCount', async () => {
  try {
    const base = String(require('./server-url') || '').replace(/\/+$/, '');
    if (!base) return null;
    const r = await fetch(base + '/', { signal: AbortSignal.timeout(8000) });
    const j = await r.json();
    return typeof j.online === 'number' ? j.online : null;
  } catch { return null; }
});

ipcMain.on('win', (_e, action) => {
  if (!win) return;
  if (action === 'min') win.minimize();
  else if (action === 'max') win.isMaximized() ? win.unmaximize() : win.maximize();
  else if (action === 'close') win.close();
});

// ---------- Segundo plano: bandeja, inicio con Windows y aviso de actualizacion (como Lunar) ----------
let tray = null, quitting = false, bgNoticeShown = false;
const BG_TXT = {
  msTitle: ['Iniciar sesión con Microsoft', 'Sign in with Microsoft', 'Entrar com a Microsoft'],
  open: ['Abrir Bonth Client', 'Open Bonth Client', 'Abrir o Bonth Client'], quit: ['Salir', 'Quit', 'Sair'],
  chk: ['Buscar actualizaciones', 'Check for updates', 'Verificar atualizações'],
  uptodate: ['Ya tienes la última versión ({0})', 'You are on the latest version ({0})', 'Você está na versão mais recente ({0})'],
  found: ['Hay una versión nueva ({0}); se está descargando', 'A new version ({0}) is available; downloading it', 'Há uma nova versão ({0}); baixando'],
  fail: ['No se pudo buscar actualizaciones', 'Could not check for updates', 'Não foi possível verificar atualizações'],
  bg: ['Bonth Client sigue en segundo plano. Puedes cerrarlo desde el icono de la bandeja.', 'Bonth Client keeps running in the background. You can quit it from the tray icon.', 'O Bonth Client continua em segundo plano. Você pode fechá-lo pelo ícone da bandeja.'],
  upd: ['Launcher actualizado a la versión {0}', 'Launcher updated to version {0}', 'Launcher atualizado para a versão {0}']
};
const bt = (k, ...a) => { const i = { es: 0, en: 1, pt: 2 }[(read().lang) || 'es'] ?? 0; return (BG_TXT[k][i] || BG_TXT[k][0]).replace(/\{(\d+)\}/g, (_m, n) => a[n]); };
const showWin = () => { if (!win) return; if (win.isMinimized()) win.restore(); win.show(); win.focus(); };
function setupTray() {
  if (tray || process.platform === 'darwin') return;
  try {
    tray = new Tray(nativeImage.createFromPath(path.join(__dirname, 'build', 'icon.png')).resize({ width: 16, height: 16 }));
    tray.setToolTip('Bonth Client');
    tray.on('click', showWin);
    tray.setContextMenu(Menu.buildFromTemplate([{ label: bt('open'), click: showWin }, { label: bt('chk'), click: () => manualCheck() }, { type: 'separator' }, { label: bt('quit'), click: () => { quitting = true; app.quit(); } }]));
  } catch (e) { console.log('tray: ' + e.message); }
}
const loginArgs = { name: 'BonthClient', path: process.execPath, args: ['--hidden'] };
// Version de la Microsoft Store (paquete MSIX): sin registro de Windows ni auto-actualizador (eso lo hace la Store).
const STORE = !!process.windowsStore;
const STORE_ID = ''; // ID de producto de la Store (Partner Center -> Identidad del producto), p. ej. 9NXXXXXXXXXX
// Iniciar con Windows: se escribe directo en el registro (HKCU\...\Run). La API de Electron a veces no lo guardaba o decia que estaba apagado.
// Tambien se limpia el "deshabilitado" del Administrador de tareas (StartupApproved), si no Windows lo ignora aunque este en Run.
const RUN_KEY = 'HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run', APPROVED_KEY = 'HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\StartupApproved\\Run';
const regRun = args => new Promise(res => require('child_process').execFile('reg', args, { windowsHide: true }, (err, out) => res({ ok: !err, out: String(out || '') })));
async function autoStartOn() {
  if (process.platform !== 'win32') { try { return !!app.getLoginItemSettings(loginArgs).openAtLogin; } catch { return false; } }
  const r = await regRun(['query', RUN_KEY, '/v', 'BonthClient']);
  return r.ok && r.out.toLowerCase().includes(path.basename(process.execPath).toLowerCase());
}
handle('autostart', async v => {
  // En la Store, el inicio con Windows se activa en Configuracion > Aplicaciones > Inicio (tarea de inicio del paquete)
  if (STORE) { if (typeof v === 'boolean') shell.openExternal('ms-settings:startupapps'); return 'store'; }
  if (typeof v === 'boolean' && app.isPackaged) {
    if (process.platform === 'win32') {
      if (v) { await regRun(['add', RUN_KEY, '/v', 'BonthClient', '/t', 'REG_SZ', '/d', `"${process.execPath}" --hidden`, '/f']); await regRun(['delete', APPROVED_KEY, '/v', 'BonthClient', '/f']); }
      else { await regRun(['delete', RUN_KEY, '/v', 'BonthClient', '/f']); try { app.setLoginItemSettings({ ...loginArgs, openAtLogin: false }); } catch {} }
    } else { try { app.setLoginItemSettings({ ...loginArgs, openAtLogin: v }); } catch {} }
  }
  const on = await autoStartOn();
  // si el registro no se pudo escribir (permisos raros), se usa el metodo de Electron como respaldo
  if (typeof v === 'boolean' && app.isPackaged && on !== v) { try { app.setLoginItemSettings({ ...loginArgs, openAtLogin: v }); return !!app.getLoginItemSettings(loginArgs).openAtLogin || v; } catch {} }
  return on;
});
function afterUpdateNotice() {
  const st = read(), cur = app.getVersion();
  if (st.lastVersion && st.lastVersion !== cur && Notification.isSupported()) { try { const n = new Notification({ title: 'Bonth Client', body: bt('upd', cur), icon: path.join(__dirname, 'build', 'icon.png') }); n.on('click', showWin); n.show(); } catch {} }
  if (st.lastVersion !== cur || st.startHidden) { st.lastVersion = cur; delete st.startHidden; writeJson('settings.json', st); }
}

// Actualizaciones automaticas (GitHub Releases). Cada cambio que se sube a GitHub y compila bien se publica solo; el launcher instalado lo descarga en segundo plano.
// Nunca cierra el juego: la actualizacion se instala (en silencio, y el launcher vuelve a abrirse solo) cuando abres el launcher o cuando cierras el juego.
// Si llega con el launcher ya abierto y nadie lo toco, queda lista y se instala al cerrar el juego o al cerrar el launcher.
let manual = false;
const note = body => { if (Notification.isSupported()) { try { new Notification({ title: 'Bonth Client', body, icon: path.join(__dirname, 'build', 'icon.png') }).show(); } catch {} } };
function manualCheck() {
  if (STORE) { shell.openExternal(STORE_ID ? 'ms-windows-store://pdp/?productid=' + STORE_ID : 'ms-windows-store://downloadsandupdates'); return; }
  if (!updater) { note(app.isPackaged ? bt('fail') : bt('uptodate', app.getVersion())); return; }
  manual = true;
  updater.checkForUpdates().catch(() => { manual = false; note(bt('fail')); });
}
let updater = null, updReady = false, applyNext = true, checkNow = () => {};
function installNow() {
  if (!updater || !updReady) return;
  updReady = false; applyNext = false;
  if (win && !win.isVisible()) { const st = read(); st.startHidden = true; writeJson('settings.json', st); }
  send('update', { state: 'installing' });
  send('log', 'Instalando la actualizacion...');
  setTimeout(() => {
    try {
      // Plan B por si el instalador no reabre el launcher: 20 s despues, si no hay ninguno abierto, lo abre de nuevo.
      // Usa wscript (sin ventana de consola) para que no se vea nada.
      if (process.platform === 'win32') {
        const exe = process.execPath, name = path.basename(exe), vbs = path.join(require('os').tmpdir(), 'bonth-reopen.vbs');
        fs.writeFileSync(vbs, ['WScript.Sleep 20000', 'Set sh = CreateObject("WScript.Shell")', 'Set wmi = GetObject("winmgmts:\\\\.\\root\\cimv2")',
          'Set c = wmi.ExecQuery("select * from Win32_Process where Name=\'' + name.replace(/'/g, "''") + '\'")', 'If c.Count = 0 Then sh.Run """' + exe + '""", 1, False'].join('\r\n'));
        require('child_process').spawn('wscript.exe', ['//B', '//Nologo', vbs], { detached: true, stdio: 'ignore', windowsHide: true }).unref();
      }
      updater.quitAndInstall(true, true);
    } catch (e) { console.log('updater: ' + e.message); }
  }, 1500);
}
function tryApplyUpdate() {
  if (!updater || !updReady || !applyNext || busy) return;
  installNow();
}
// Al cerrar el juego: es buen momento para buscar e instalar lo nuevo.
function updateAfterGame() { applyNext = true; checkNow(); tryApplyUpdate(); }
function startUpdater() {
  if (!app.isPackaged || STORE) return;
  try {
    updater = require('electron-updater').autoUpdater;
    updater.autoDownload = true; updater.autoInstallOnAppQuit = true;
    updater.on('update-available', i => { if (manual) { manual = false; note(bt('found', i.version)); } });
    updater.on('update-not-available', () => { if (manual) { manual = false; note(bt('uptodate', app.getVersion())); } });
    updater.on('update-available', i => send('update', { state: 'downloading', version: i.version, pct: 0, quiet: busy }));
    updater.on('download-progress', p => send('update', { state: 'downloading', pct: Math.round(p.percent || 0), quiet: busy }));
    updater.on('update-downloaded', i => { updReady = true; send('update', { state: 'ready', version: i.version }); tryApplyUpdate(); });
    updater.on('error', e => console.log('updater: ' + (e && e.message)));
    checkNow = () => updater.checkForUpdates().catch(() => {});
    // Los primeros minutos tras abrir el launcher se instala nada mas descargarse; despues espera a que cierres el juego.
    setTimeout(() => { applyNext = false; }, 4 * 60 * 1000);
    checkNow(); setInterval(checkNow, 20 * 60 * 1000);
  } catch (e) { console.log('updater: ' + e.message); }
}
ipcMain.on('installUpdate', () => { if (updater && updReady) installNow(); });
// Una sola ventana del launcher (evita que se abran dos si el instalador y el plan B lo reabren a la vez).
const gotLock = app.requestSingleInstanceLock();
// Enlaces bonthclient://login?code=XXXX desde la web (bonthclient.site): "Iniciar sesion con el Launcher".
try { if (process.defaultApp) app.setAsDefaultProtocolClient('bonthclient', process.execPath, [path.resolve(process.argv[1] || '.')]); else app.setAsDefaultProtocolClient('bonthclient'); } catch {}
let pendingWebLogin = null, uiReady = false;
function webLink(argv) {
  const u = (argv || []).find(a => /^bonthclient:\/\//i.test(String(a)));
  if (!u) return;
  try { const q = new URL(u); const code = (q.searchParams.get('code') || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 8); if (code) { pendingWebLogin = code; if (uiReady) { send('webLogin', { code }); pendingWebLogin = null; } } } catch {}
}
webLink(process.argv);
bntArg(process.argv);
app.on('open-url', (e, u) => { e.preventDefault(); webLink([u]); if (win) { win.show(); win.focus(); } });
if (!gotLock) app.quit(); else app.on('second-instance', (e, argv) => { webLink(argv); bntArg(argv); if (win) { if (win.isMinimized()) win.restore(); win.show(); win.focus(); } });
// El launcher confirma el inicio de sesion de la web con la cuenta abierta
handle('webApprove', safe(async code => { const acc = await cloudAcc(); if (!acc) throw new Error('sin cuenta'); return cloud.call(acc, '/web/login/approve', { code: String(code || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 8) }); }));
handle('webLoginPending', () => { uiReady = true; const c = pendingWebLogin; pendingWebLogin = null; return c; });
app.whenReady().then(() => {
  if (!gotLock) return;
  app.setAppUserModelId('gg.bonth.launcher');
  try { discord.start(); } catch {}
  const startHidden = process.argv.includes('--hidden') || !!read().startHidden;
  // Abre grande como Lunar: ~88% del area util de la pantalla (entre 1180x720 y 1560x940).
  const wa = require('electron').screen.getPrimaryDisplay().workAreaSize;
  const WIN_W = Math.max(1180, Math.min(1560, Math.round(wa.width * 0.88))), WIN_H = Math.max(720, Math.min(940, Math.round(wa.height * 0.88)));
  win = new BrowserWindow({
    show: !startHidden, width: WIN_W, height: WIN_H, minWidth: 980, minHeight: 620, frame: false, backgroundColor: '#0b0d12',
    title: 'Bonth Client', icon: path.join(__dirname, 'build', 'icon.png'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), autoplayPolicy: 'no-user-gesture-required', backgroundThrottling: true }
  });
  win.setMenuBarVisibility(false);
  win.on('maximize', () => send('maximized', true));
  win.on('unmaximize', () => send('maximized', false));
  win.on('close', e => {
    if (quitting) return;
    e.preventDefault(); win.hide();
    if (!bgNoticeShown && Notification.isSupported()) { bgNoticeShown = true; try { new Notification({ title: 'Bonth Client', body: bt('bg'), icon: path.join(__dirname, 'build', 'icon.png') }).show(); } catch {} }
  });
  // Oculta o minimizada: sin juego abierto el renderizador se duerme (sin ventiladores); con juego abierto sigue vivo para las vistas previas.
  for (const ev of ['hide', 'minimize', 'show', 'restore']) win.on(ev, applyThrottle);
  applyThrottle();
  setupTray();
  win.loadFile(path.join('ui', 'index.html'));
  afterUpdateNotice();
  startUpdater();
});
// Si cierras el launcher con el juego abierto, la actualizacion NO se instala en ese momento (no se toca el juego); queda para la proxima vez.
app.on('before-quit', () => { try { discord.stop(); } catch {} quitting = true; if (busy && updater) updater.autoInstallOnAppQuit = false; });
app.on('window-all-closed', () => { stopTitler(); app.quit(); });

// ---------- Funciones nuevas: registros, contenido de cada version, servidores, capturas, skins y Discord ----------
Object.assign(xctx, { handle, safe, root, read, game, ensure, store, send, getWin: () => win, manualCheck, app, shell, dialog, nativeImage, clipboard: require('electron').clipboard, discord });
require('./extras-main')(xctx);
// Amigos y mensajes: todo pasa por el servidor de Bonth con la sesion de la cuenta activa
handle('plusFree', safe(async () => { const r = await cloud.call(await cloudAcc(), '/plus/free', {}); grantsP = null; storeCache = null; return r; }));
handle('social', safe(async (act, body) => { if (!/^(list|request|accept|decline|cancel|remove|history|send|groups|group-(create|add|leave|send|history|rename))$/.test(String(act))) throw new Error('act'); return cloud.call(await cloudAcc(), '/social/' + act, body || {}); }));
xctx.onSkinChanged = () => { try { skinCache && skinCache.clear && skinCache.clear(); } catch {} };
setTimeout(() => { try { xctx.applyDiscord(); } catch {} }, 1500);
