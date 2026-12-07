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

const activeName = () => (store.list.find(a => a.uuid === store.active) || {}).name || null;
const content = require('./content');

const cloud = require('./cloud');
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
    fs.writeFileSync(path.join(dir, 'bonth-settings.json'), JSON.stringify({ music: st.gameMusic !== false, musicVolume: typeof st.gameVolume === 'number' ? st.gameVolume : 0.5, lang }));
    if (first) game.setOption(dir, 'lang', MCLANG[lang] || 'en_us');
  } catch (e) { send('log', `No se pudo guardar los ajustes del juego: ${e.message}`); }
}
async function writeLook(dir, settings) {
  const file_ = path.join(dir, 'bonth-look.json');
  let look;
  try {
    let slim = false; try { const sk = store.active ? await skinOf(store.active) : null; slim = !!(sk && sk.slim); } catch {}
    look = cosmetics.lookData(settings.equipped, await remoteItems(), settings.emotes, slim);
    fs.writeFileSync(file_, JSON.stringify({ name: activeName(), look }));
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

// Rueda de 8 espacios: cada emote ocupa el espacio que elijas (wheelSlots) y settings.emotes sigue la misma lista sin huecos.
function normSlots(st) {
  const em = Array.isArray(st.emotes) ? st.emotes : [];
  let sl = Array.isArray(st.wheelSlots) ? st.wheelSlots.slice(0, 8).map(x => (em.includes(x) ? x : '')) : [];
  while (sl.length < 8) sl.push('');
  for (const id of em) if (!sl.includes(id)) { const i = sl.indexOf(''); if (i >= 0) sl[i] = id; }
  st.wheelSlots = sl; st.emotes = sl.filter(Boolean);
  return sl;
}
// Lo que tiene la cuenta, para elegir cosmeticos y emotes desde dentro del juego (bonth-closet.json).
async function writeCloset(dir, settings) {
  try {
    const items = (await closet()).items.map(i => ({ id: i.id, slot: i.slot, name: i.name }));
    const emotes = (await emoteList()).map(e => ({ id: e.id, name: e.name, dur: e.dur, loop: !!e.loop, parts: e.parts }));
    const eq = {}; for (const [slot, id] of Object.entries(settings.equipped || {})) if (id) eq[slot] = id;
    fs.writeFileSync(path.join(dir, 'bonth-closet.json'), JSON.stringify({ slots: Object.entries(cosmetics.SLOTS).map(([id, name]) => ({ id, name })), items, emotes, equipped: eq, wheel: (settings.emotes || []).filter(id => emotes.some(e => e.id === id)), slots8: normSlots(settings) }));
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
      if (m && m[1].length < 1200000) fs.writeFileSync(path.join(d, 'cos-' + id.toLowerCase().replace(/[^a-z0-9_-]/g, '_') + '.png'), Buffer.from(m[1], 'base64'));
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
          const st = read(), ok = new Set((await closet()).items.map(i => i.id));
          if (r.type === 'equip') {
            if (!cosmetics.SLOTS[r.slot]) continue;
            st.equipped = st.equipped || {};
            if (!r.id) delete st.equipped[r.slot]; else if (ok.has(String(r.id))) st.equipped[r.slot] = String(r.id);
          } else {
            const em = (await emoteList()).map(e => e.id), id = String(r.id || '');
            st.emotes = (st.emotes || []).filter(x => em.includes(x));
            const sl = normSlots(st);
            if (Number.isInteger(r.slot) && r.slot >= 0 && r.slot < 8) {
              if (!id) sl[r.slot] = '';
              else if (em.includes(id)) { const o = sl.indexOf(id); if (o >= 0) sl[o] = ''; sl[r.slot] = id; }
              st.wheelSlots = sl; st.emotes = sl.filter(Boolean);
            } else if (st.emotes.includes(id)) st.emotes = st.emotes.filter(x => x !== id);
            else if (em.includes(id) && st.emotes.length < 8) st.emotes.push(id);
            normSlots(st);
          }
          writeJson('settings.json', st); lastLookKey = JSON.stringify([st.equipped, st.emotes]); await syncGame(st); send('settings', st);
        }
        else if (r.type === 'removeAccount') { store.list = store.list.filter(a => a.uuid !== r.uuid); sessions.delete(r.uuid); if (store.active === r.uuid) store.active = store.list.length ? store.list[0].uuid : null; saveStore(); await writeAccounts(); send('accounts', publicAccounts()); }
      } catch (e) { send('log', `Pedido del juego: ${e.message}`); }
    }
  } finally { processing = false; }
}
// Si el juego se cierra con error, se lee el registro y se muestran las lineas importantes (sirven para saber que version falla y por que).
function diagnose(dir, code) {
  try {
    if (!dir) return;
    // Si el juego llego a "Stopping!" y la caida fue al cerrar (fallo nativo de SDL/LWJGL en 26.x), no es un error del juego: no se asusta al jugador.
    try {
      const lf0 = path.join(dir, 'logs', 'latest.log');
      if (fs.existsSync(lf0) && /Stopping!/.test(fs.readFileSync(lf0, 'utf8').split(/\r?\n/).slice(-15).join('\n')) && [3221226505, 3221225477, -1073740791, -1073741819].includes(Number(code))) { send('log', `El juego se cerro bien, con un fallo nativo al salir (${code})`); return; }
    } catch {}
    const out = [];
    const crashDir = path.join(dir, 'crash-reports');
    if (fs.existsSync(crashDir)) {
      const f = fs.readdirSync(crashDir).filter(x => x.endsWith('.txt')).map(x => ({ x, t: fs.statSync(path.join(crashDir, x)).mtimeMs })).sort((a, b) => b.t - a.t)[0];
      if (f && Date.now() - f.t < 5 * 60e3) out.push('== ' + f.x, ...fs.readFileSync(path.join(crashDir, f.x), 'utf8').split(/\r?\n/).slice(0, 40));
    }
    // Si Java se cae por dentro (codigos como 3221226505 / 3221225477) deja un hs_err con el motivo; el launcher lo pide en logs/.
    try {
      const ld = path.join(dir, 'logs');
      const hs = fs.existsSync(ld) ? fs.readdirSync(ld).filter(x => /^hs_err/.test(x)).map(x => ({ x, t: fs.statSync(path.join(ld, x)).mtimeMs })).sort((a, b) => b.t - a.t)[0] : null;
      if (hs && Date.now() - hs.t < 10 * 60e3) {
        const hl = fs.readFileSync(path.join(ld, hs.x), 'utf8').split(/\r?\n/);
        out.push('== ' + hs.x + ' (caida nativa de Java)', ...hl.filter(l => /^# (Problematic frame|[CJVv] |EXCEPTION|SIGSEGV|A fatal|Java VM|Native frames)|^#\s+(C|J|V)\s+\[|Current thread|^Host:|^# Java|^# JRE|vulkan|opengl|nvoglv|atio|ig\d|amdxx|\.dll/i.test(l)).slice(0, 40));
      }
      const lo = path.join(ld, 'launcher-output.txt');
      if (fs.existsSync(lo)) out.push('== salida del juego (final)', ...fs.readFileSync(lo, 'utf8').split(/\r?\n/).slice(-25));
    } catch {}
    const lf = path.join(dir, 'logs', 'latest.log');
    if (fs.existsSync(lf)) {
      const lines = fs.readFileSync(lf, 'utf8').split(/\r?\n/);
      const bad = lines.filter(l => /(\/ERROR\]|Exception|Caused by|Mixin apply failed|Incompatible|crash|Could not execute entrypoint|NoSuchMethodError|NoClassDefFoundError)/i.test(l));
      out.push('== latest.log (lineas con error)', ...bad.slice(0, 40), '== final del log', ...lines.slice(-25));
    }
    const text = `Codigo de salida: ${code}\nVersion: ${path.basename(path.dirname(dir))} / ${path.basename(dir)}\n` + out.join('\n');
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
    if (lines.some(l => l.includes('Mod 26.x iniciado') || l.includes('HUD 26.x activo'))) return;
    const rel = lines.filter(l => /bonth|fabric-api|Incompatible|Mixin apply failed|Could not execute entrypoint|ModResolution|requires/i.test(l)).slice(0, 60);
    const mods = fs.existsSync(path.join(dir, 'mods')) ? fs.readdirSync(path.join(dir, 'mods')).join(', ') : '(sin carpeta mods)';
    const text = `El Bonth Mod no dibujo su HUD en ${version}. Copia este texto y mandalo.\nMods instalados: ${mods}\n== lineas relacionadas\n` + (rel.join('\n') || '(ninguna)') + '\n== final del log\n' + lines.slice(-30).join('\n');
    fs.writeFileSync(path.join(app.getPath('userData'), 'diagnostico-26x.txt'), text);
    send('crash', text.slice(0, 12000));
  } catch {}
}
function watchGame(dir) { gameDir = dir; clearInterval(watcher); watcher = setInterval(() => { handleRequests().catch(() => {}); }, 1000); }
function unwatchGame() { clearInterval(watcher); watcher = null; gameDir = null; }

// ---- Mods e inventario ----
const remoteItems = () => content.items(app.getPath('userData'), activeName()).catch(() => []);
const remoteEmotes = () => content.emotes(app.getPath('userData'), activeName()).catch(() => []);
const emoteList = async () => { cosmetics.setCustomEmotes(await remoteEmotes()); return cosmetics.allEmotes(); };
const closet = async () => ({ slots: cosmetics.SLOTS, items: [...cosmetics.ITEMS, ...(await remoteItems())] });
const modsDir = (v, l) => { const d = path.join(game.instanceDir(root(), v, l), 'mods'); fs.mkdirSync(d, { recursive: true }); return d; };
async function pickFiles(filters, many) {
  const r = await dialog.showOpenDialog(win, { properties: many ? ['openFile', 'multiSelections'] : ['openFile'], filters });
  return r.canceled ? [] : r.filePaths;
}

// Solo se ofrecen las versiones que traen el Bonth Mod (las demas se quitan). Sin ningun jar (modo desarrollo) se muestran todas.
handle('load', async () => {
  const all = (await game.versions()).map(v => ({ ...v, bonth: !!game.modJar(bundled(), v.id) }));
  const withMod = all.filter(v => v.bonth);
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
let lastLookKey = '';
handle('save', s => {
  writeJson('settings.json', s);
  const key = JSON.stringify([s.equipped, s.emotes]);
  if (gameDir) writeGameSettings(gameDir, s, false);
  if (gameDir && key !== lastLookKey) syncGame(s).catch(() => {});
  lastLookKey = key;
});
handle('accounts', () => publicAccounts());
handle('restore', async () => { if (store.active) await ensure(store.active); return publicAccounts(); });
handle('addAccount', async () => { remember(await auth.exchange(await signIn()), true); content.refresh(); return publicAccounts(); });
handle('switchAccount', async uuid => { if (!store.list.some(a => a.uuid === uuid)) throw new Error('Cuenta desconocida'); await ensure(uuid); store.active = uuid; saveStore(); content.refresh(); return publicAccounts(); });
handle('removeAccount', uuid => {
  store.list = store.list.filter(a => a.uuid !== uuid); sessions.delete(uuid);
  if (store.active === uuid) store.active = store.list.length ? store.list[0].uuid : null;
  saveStore(); return publicAccounts();
});
handle('play', async settings => {
  if (/^\d+\./.test(String(settings.version)) && !/^1\./.test(String(settings.version))) throw new Error('Las versiones 26.x estan en mantenimiento. Usa 1.21.11 o anterior.');
  await emoteList(); // deja cargados los emotes de esta cuenta
  if (!store.active) throw new Error('Primero agrega una cuenta (arriba a la derecha)');
  if (busy) throw new Error('El juego ya esta abierto o iniciando');
  busy = true;
  try {
    const current = await ensure(store.active);
    const accounts = await gameAccounts();
    send('progress', { label: 'Preparando...', pct: 2 });
    await game.play({
      root: root(), auth: current, accounts, settings, bundled: bundled(),
      log: m => send('log', m),
      progress: (label, pct) => send('progress', { label, pct }),
      ready: () => send('game-ready'),
      started: pid => titleWindow(pid, `Bonth Launcher ${settings.version}`),
      prepare: dir => { writeGameSettings(dir, settings, true); writeLook(dir, settings); writeCloset(dir, settings); writeSkins(dir); watchGame(dir); writeThumbs(dir); },
      closed: c => { const gd = gameDir; busy = false; stopTitler(); unwatchGame(); if (c) diagnose(gd, c); else diagnoseBonth(gd, settings.version); send('log', `Juego cerrado (${c})`); send('game-closed'); }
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
  fs.copyFileSync(f, path.join(modsDir(v, 'forge'), name));
  return true;
});
handle('openMods', (v, l) => shell.openPath(modsDir(v, l)));
handle('optifineWeb', () => shell.openExternal('https://optifine.net/downloads'));
handle('openExternal', url => { if (/^https?:\/\//i.test(url)) return shell.openExternal(url); });
handle('wardrobe', () => closet());
handle('emotes', () => emoteList());
handle('cloudStatus', () => cloudInfo);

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

ipcMain.on('win', (_e, action) => {
  if (!win) return;
  if (action === 'min') win.minimize();
  else if (action === 'max') win.isMaximized() ? win.unmaximize() : win.maximize();
  else if (action === 'close') win.close();
});

// Actualizaciones automaticas (GitHub Releases). Solo en la app instalada; descarga sola y se instala al cerrar o con el boton.
let updater = null;
function startUpdater() {
  if (!app.isPackaged) return;
  try {
    updater = require('electron-updater').autoUpdater;
    updater.autoDownload = true; updater.autoInstallOnAppQuit = true;
    updater.on('update-available', i => send('update', { state: 'downloading', version: i.version, pct: 0 }));
    updater.on('download-progress', p => send('update', { state: 'downloading', pct: Math.round(p.percent || 0) }));
    updater.on('update-downloaded', i => send('update', { state: 'ready', version: i.version }));
    updater.on('error', e => console.log('updater: ' + (e && e.message)));
    const check = () => updater.checkForUpdates().catch(() => {});
    check(); setInterval(check, 30 * 60 * 1000);
  } catch (e) { console.log('updater: ' + e.message); }
}
ipcMain.on('installUpdate', () => { if (updater) updater.quitAndInstall(false, true); });
app.whenReady().then(() => {
  app.setAppUserModelId('gg.bonth.launcher');
  win = new BrowserWindow({
    width: 1180, height: 720, minWidth: 980, minHeight: 620, frame: false, backgroundColor: '#0b0d12',
    title: 'Bonth Launcher', icon: path.join(__dirname, 'build', 'icon.png'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), autoplayPolicy: 'no-user-gesture-required' }
  });
  win.setMenuBarVisibility(false);
  win.on('maximize', () => send('maximized', true));
  win.on('unmaximize', () => send('maximized', false));
  win.loadFile(path.join('ui', 'index.html'));
  startUpdater();
});
app.on('window-all-closed', () => { stopTitler(); app.quit(); });
