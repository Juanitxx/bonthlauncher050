const { app, BrowserWindow, ipcMain, dialog, shell, safeStorage } = require('electron');
const fs = require('fs');
const path = require('path');
const auth = require('./auth');
const game = require('./game');
const cosmetics = require('./cosmetics');
const { spawn } = require('child_process');

// Pone "Bonth Launcher <version>" en el titulo de la ventana del juego (Windows), sea cual sea la version de Minecraft.
let titler = null;
function titleWindow(pid, text) {
  stopTitler();
  if (process.platform !== 'win32' || !pid) return;
  const safe = String(text).replace(/[^A-Za-z0-9 ._·-]/g, '');
  const script = `Add-Type 'using System;using System.Runtime.InteropServices;public class BW{[DllImport("user32.dll",CharSet=CharSet.Unicode)]public static extern bool SetWindowText(IntPtr h,string t);}';
$p=Get-Process -Id ${Number(pid)} -ErrorAction SilentlyContinue;
while($p -and -not $p.HasExited){$p.Refresh();$h=$p.MainWindowHandle;if($h -ne 0 -and $p.MainWindowTitle -ne '${safe}'){[void][BW]::SetWindowText($h,'${safe}')};Start-Sleep -Milliseconds 700}`;
  try { titler = spawn('powershell.exe', ['-NoProfile', '-NonInteractive', '-WindowStyle', 'Hidden', '-Command', script], { windowsHide: true, stdio: 'ignore' }); titler.on('error', () => {}); } catch {}
}
function stopTitler() { try { titler && titler.kill(); } catch {} titler = null; }

let win, busy = false, watcher = null, gameDir = null, processing = false;
const root = () => path.join(app.getPath('userData'), 'minecraft');
const file = n => path.join(app.getPath('userData'), n);
const bundled = () => app.isPackaged ? path.join(process.resourcesPath, 'bundled') : path.join(__dirname, 'bundled');
const send = (channel, data) => win && !win.isDestroyed() && win.webContents.send(channel, data);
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
const publicAccounts = () => ({ active: store.active, list: store.list.map(({ uuid, name }) => ({ uuid, name })) });

function remember(r, activate) {
  const { uuid, name } = r.auth;
  sessions.set(uuid, { auth: r.auth, at: Date.now() });
  const entry = { uuid, name, refresh: seal(r.refresh) };
  const i = store.list.findIndex(a => a.uuid === uuid);
  if (i >= 0) store.list[i] = entry; else store.list.push(entry);
  if (activate) store.active = uuid;
  saveStore();
}

// Devuelve una sesion de Minecraft vigente para esa cuenta (renueva si tiene mas de 1 hora).
async function ensure(uuid) {
  const cached = sessions.get(uuid);
  if (cached && Date.now() - cached.at < 3600e3) return cached.auth;
  const acc = store.list.find(a => a.uuid === uuid);
  const token = acc && unseal(acc.refresh);
  if (!token) throw new Error(`Vuelve a iniciar sesion con ${acc ? acc.name : 'la cuenta'}`);
  const r = await auth.refresh(token);
  remember(r, false);
  return r.auth;
}

function signIn() {
  return new Promise((resolve, reject) => {
    const w = new BrowserWindow({ parent: win, modal: true, width: 480, height: 720, autoHideMenuBar: true, title: 'Iniciar sesion con Microsoft', webPreferences: { partition: `login-${Date.now()}` } });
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

// ---- Amigos (lista local + presencia opcional por servidor propio) ----
const NAME_RE = /^[A-Za-z0-9_]{3,16}$/;
const friends = () => readJson('friends.json', { list: [] }).list;
const saveFriends = list => writeJson('friends.json', { list });
let presence = {}, presenceOk = false;
const activeName = () => (store.list.find(a => a.uuid === store.active) || {}).name || null;

const cloud = require('./cloud');
const cloudAcc = async () => { const uuid = store.active; if (!uuid) return null; const a = await ensure(uuid); return { name: a.name, uuid: a.uuid, accessToken: a.access_token }; };
let cloudInfo = { server: cloud.hasServer, owner: false, error: null };
async function syncPresence() {
  if (!cloud.hasServer || !activeName()) { presenceOk = false; presence = {}; return; }
  try {
    const acc = await cloudAcc();
    presence = (await cloud.call(acc, '/sync', { playing: busy ? (read().version || true) : null, friends: friends() })).friends || {};
    presenceOk = true; cloudInfo = { server: true, owner: cloud.isOwner(), error: null };
  } catch (e) { presenceOk = false; cloudInfo = { server: true, owner: false, error: String(e.message || e) }; }
}
const friendView = () => ({ presence: presenceOk, list: friends().map(name => ({ name, online: !!(presence[name.toLowerCase()] && presence[name.toLowerCase()].online), playing: (presence[name.toLowerCase()] || {}).playing || null })) });

function writeGameFiles() {
  if (!gameDir) return;
  try { fs.writeFileSync(path.join(gameDir, 'bonth-friends.json'), JSON.stringify(friendView())); } catch {}
}
const slug = s => String(s).replace(/\.[^.]*$/, '').toLowerCase().replace(/[^a-z0-9_-]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 33) || 'x';
const pubId = id => (String(id).startsWith('propio:') ? `owner:${slug(String(id).slice(7))}` : id);
// Solo el owner publica sus modelos y emotes propios; el servidor rechaza a cualquiera que no lo sea.
async function publishCatalog(acc) {
  const items = own().map(i => ({ id: pubId(i.id), slot: i.slot, name: i.name, cubes: i.cubes.map(q => ({ p: q.part, f: q.from, t: q.to, c: cosmetics.HEX[q.color] || cosmetics.HEX.gris })) }));
  const em = ownEmotes().map(e => ({ id: pubId(e.id), name: e.name, dur: e.dur, loop: e.loop, parts: e.parts }));
  if (!items.length && !em.length) return;
  try { await cloud.call(acc, '/catalog', { items, emotes: em }); } catch (e) { if (e.status !== 403) throw e; }
}
async function writeLook(dir, settings) {
  const file_ = path.join(dir, 'bonth-look.json');
  let look;
  try {
    look = cosmetics.lookData(settings.equipped, uploads(), settings.emotes);
    fs.writeFileSync(file_, JSON.stringify({ name: activeName(), look }));
  } catch (e) { send('log', `No se pudo guardar tu look: ${e.message}`); return; }
  if (!cloud.hasServer || !activeName()) return;
  try {
    const acc = await cloudAcc();
    await cloud.call(acc, '/sync', { friends: [] });
    await publishCatalog(acc);
    const eq = {}; for (const [slot, id] of Object.entries(settings.equipped || {})) if (id) eq[slot] = pubId(id);
    await cloud.call(acc, '/look', { equipped: eq, emotes: (settings.emotes || []).map(pubId) });
    fs.writeFileSync(file_, JSON.stringify({ name: activeName(), url: cloud.BASE, token: cloud.token(acc.name), look }));
  } catch (e) { send('log', `Cosmeticos compartidos no disponibles: ${e.message}`); }
}
async function pushFriends() { await syncPresence(); send('friends', friendView()); writeGameFiles(); }
setInterval(() => { pushFriends().catch(() => {}); }, 25000);

function addFriend(name) {
  name = String(name || '').trim();
  if (!NAME_RE.test(name)) throw new Error('Nombre de Minecraft no valido (3-16 letras, numeros o _)');
  const list = friends();
  if (list.some(n => n.toLowerCase() === name.toLowerCase())) throw new Error('Ya esta en tu lista');
  list.push(name); saveFriends(list);
}
const removeFriend = name => saveFriends(friends().filter(n => n.toLowerCase() !== String(name).toLowerCase()));

// ---- Noticias / banners propios (sin anuncios: tu decides que va aqui) ----
const newsItems = () => readJson('news.json', { items: [] }).items;
const saveNews = items => writeJson('news.json', { items });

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
        else if (r.type === 'removeAccount') { store.list = store.list.filter(a => a.uuid !== r.uuid); sessions.delete(r.uuid); if (store.active === r.uuid) store.active = store.list.length ? store.list[0].uuid : null; saveStore(); await writeAccounts(); send('accounts', publicAccounts()); }
        else if (r.type === 'addFriend') { addFriend(r.name); await pushFriends(); }
        else if (r.type === 'removeFriend') { removeFriend(r.name); await pushFriends(); }
      } catch (e) { send('log', `Pedido del juego: ${e.message}`); }
    }
  } finally { processing = false; }
}
function watchGame(dir) { gameDir = dir; clearInterval(watcher); watcher = setInterval(() => { handleRequests().catch(() => {}); }, 1000); }
function unwatchGame() { clearInterval(watcher); watcher = null; gameDir = null; }

// ---- Mods e inventario ----
const uploads = () => file('cosmeticos');
const emotesDir = () => file('emotes');
const own = () => Object.keys(cosmetics.SLOTS).flatMap(slot => {
  const d = path.join(uploads(), slot);
  return fs.existsSync(d) ? fs.readdirSync(d).filter(n => n.endsWith('.bbmodel')).map(n => ({ id: `propio:${n}`, slot, name: n.replace('.bbmodel', ''), cubes: cosmetics.bbCubes(path.join(d, n)), own: true })) : [];
});
const ownEmotes = () => {
  const d = emotesDir();
  if (!fs.existsSync(d)) return [];
  return fs.readdirSync(d).filter(n => n.endsWith('.json')).flatMap(n => { try { return [cosmetics.cleanEmote(JSON.parse(fs.readFileSync(path.join(d, n), 'utf8')), `propio:${n}`)]; } catch { return []; } });
};
const emoteList = () => { const own = ownEmotes(); cosmetics.setCustomEmotes(own); return cosmetics.allEmotes(); };
const closet = () => ({ slots: cosmetics.SLOTS, items: [...cosmetics.ITEMS, ...own()] });
const modsDir = (v, l) => { const d = path.join(game.instanceDir(root(), v, l), 'mods'); fs.mkdirSync(d, { recursive: true }); return d; };
async function pickFiles(filters, many) {
  const r = await dialog.showOpenDialog(win, { properties: many ? ['openFile', 'multiSelections'] : ['openFile'], filters });
  return r.canceled ? [] : r.filePaths;
}

// Solo se ofrecen las versiones que traen el Bonth Mod (las demas se quitan). Sin ningun jar (modo desarrollo) se muestran todas.
handle('load', async () => {
  const all = (await game.versions()).map(v => ({ ...v, bonth: !!game.modJar(bundled(), v.id) }));
  const withMod = all.filter(v => v.bonth);
  return { settings: read(), versions: withMod.length ? withMod : all, bonthVersion: game.BONTH_VERSION, appVersion: app.getVersion() };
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
        const e = list.find(x => x.version === id && x.image && x.image.url);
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
handle('save', s => { writeJson('settings.json', s); });
handle('accounts', () => publicAccounts());
handle('restore', async () => { if (store.active) await ensure(store.active); return publicAccounts(); });
handle('addAccount', async () => { remember(await auth.exchange(await signIn()), true); pushFriends().catch(() => {}); return publicAccounts(); });
handle('switchAccount', async uuid => { if (!store.list.some(a => a.uuid === uuid)) throw new Error('Cuenta desconocida'); await ensure(uuid); store.active = uuid; saveStore(); pushFriends().catch(() => {}); return publicAccounts(); });
handle('removeAccount', uuid => {
  store.list = store.list.filter(a => a.uuid !== uuid); sessions.delete(uuid);
  if (store.active === uuid) store.active = store.list.length ? store.list[0].uuid : null;
  saveStore(); return publicAccounts();
});
handle('play', async settings => {
  emoteList(); // deja cargados los emotes propios para el script
  if (!store.active) throw new Error('Primero agrega una cuenta (arriba a la derecha)');
  if (busy) throw new Error('El juego ya esta abierto o iniciando');
  busy = true;
  try {
    const current = await ensure(store.active);
    const accounts = await gameAccounts();
    send('progress', { label: 'Preparando...', pct: 2 });
    await game.play({
      root: root(), auth: current, accounts, settings, bundled: bundled(), uploads: uploads(),
      log: m => send('log', m),
      progress: (label, pct) => send('progress', { label, pct }),
      ready: () => send('game-ready'),
      started: pid => titleWindow(pid, `Bonth Launcher ${settings.version}`),
      prepare: dir => { writeLook(dir, settings); watchGame(dir); writeGameFiles(); pushFriends().catch(() => {}); },
      closed: c => { busy = false; stopTitler(); unwatchGame(); send('log', `Juego cerrado (${c})`); send('game-closed'); }
    });
  } catch (e) { busy = false; unwatchGame(); send('game-closed'); throw e; }
});
handle('search', (v, l, q) => game.search(v, l, q));
handle('install', (v, l, id) => game.installMod(root(), v, l, id));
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
  fs.copyFileSync(f, path.join(modsDir(v, 'forge'), name));
  return true;
});
handle('openMods', (v, l) => shell.openPath(modsDir(v, l)));
handle('optifineWeb', () => shell.openExternal('https://optifine.net/downloads'));
handle('openExternal', url => { if (/^https?:\/\//i.test(url)) return shell.openExternal(url); });
handle('wardrobe', () => closet());
handle('emotes', () => emoteList());
handle('importEmote', async () => {
  for (const f of await pickFiles([{ name: 'Emote (.json)', extensions: ['json'] }], true)) {
    const name = path.basename(f);
    cosmetics.cleanEmote(JSON.parse(fs.readFileSync(f, 'utf8')), `propio:${name}`); // valida antes de copiar
    fs.mkdirSync(emotesDir(), { recursive: true });
    fs.copyFileSync(f, path.join(emotesDir(), name));
  }
  return emoteList();
});
handle('removeOwn', (kind, id) => {
  const name = path.basename(String(id).replace(/^propio:/, ''));
  if (kind === 'emote') fs.rmSync(path.join(emotesDir(), name), { force: true });
  else for (const slot of Object.keys(cosmetics.SLOTS)) fs.rmSync(path.join(uploads(), slot, name), { force: true });
  return kind === 'emote' ? emoteList() : closet();
});
handle('openCosFolder', () => { fs.mkdirSync(uploads(), { recursive: true }); fs.mkdirSync(emotesDir(), { recursive: true }); return shell.openPath(file('')); });
handle('upload', async slot => {
  if (!cosmetics.SLOTS[slot] || slot === 'aura') throw new Error('Categoria invalida');
  for (const f of await pickFiles([{ name: 'Modelo de Blockbench', extensions: ['bbmodel'] }], true)) {
    JSON.parse(fs.readFileSync(f, 'utf8'));
    fs.mkdirSync(path.join(uploads(), slot), { recursive: true });
    fs.copyFileSync(f, path.join(uploads(), slot, path.basename(f)));
  }
  return closet();
});
handle('friends', async () => { await syncPresence(); return friendView(); });
handle('cloudStatus', () => cloudInfo);
handle('addFriend', async name => { addFriend(name); await pushFriends(); return friendView(); });
handle('removeFriend', async name => { removeFriend(name); await pushFriends(); return friendView(); });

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
handle('news', () => newsItems());
handle('pickNewsImage', async () => {
  const [f] = await pickFiles([{ name: 'Imagen', extensions: ['png', 'jpg', 'jpeg', 'webp', 'gif'] }]);
  if (!f) return null;
  if (fs.statSync(f).size > 3 * 1024 * 1024) throw new Error('La imagen pesa mas de 3 MB');
  const ext = path.extname(f).slice(1).toLowerCase().replace('jpg', 'jpeg');
  return `data:image/${ext};base64,${fs.readFileSync(f).toString('base64')}`;
});
handle('addNews', item => {
  const items = newsItems();
  items.unshift({ id: Date.now().toString(36), title: String(item.title || '').slice(0, 80), text: String(item.text || '').slice(0, 160), image: item.image || '', link: /^https?:\/\//i.test(item.link || '') ? item.link : '' });
  saveNews(items.slice(0, 24)); return newsItems();
});
handle('removeNews', id => { saveNews(newsItems().filter(n => n.id !== id)); return newsItems(); });

ipcMain.on('win', (_e, action) => {
  if (!win) return;
  if (action === 'min') win.minimize();
  else if (action === 'max') win.isMaximized() ? win.unmaximize() : win.maximize();
  else if (action === 'close') win.close();
});

app.whenReady().then(() => {
  win = new BrowserWindow({
    width: 1180, height: 720, minWidth: 980, minHeight: 620, frame: false, backgroundColor: '#0b0d12',
    title: 'Bonth Launcher', icon: path.join(__dirname, 'ui', 'logo.png'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), autoplayPolicy: 'no-user-gesture-required' }
  });
  win.setMenuBarVisibility(false);
  win.on('maximize', () => send('maximized', true));
  win.on('unmaximize', () => send('maximized', false));
  win.loadFile(path.join('ui', 'index.html'));
  win.webContents.once('did-finish-load', () => pushFriends().catch(() => {}));
});
app.on('window-all-closed', () => { stopTitler(); app.quit(); });
