// Funciones nuevas del proceso principal: registros, carpetas de cada version (mods, packs, shaders, mundos, servidores, capturas),
// cambio de skin/capa con la cuenta de Microsoft y ajustes de Discord. Se registran desde main.js con sus ayudantes.
'use strict';
const fs = require('fs');
const path = require('path');
const net = require('net');
const zlib = require('zlib');

module.exports = function extras(ctx) {
  const { handle, safe, root, read, game, ensure, store, send, getWin, manualCheck, app, shell, dialog, nativeImage, clipboard, discord } = ctx;
  const instDir = (v, l) => game.instanceDir(root(), v, l);
  const SUB = { mods: 'mods', resourcepacks: 'resourcepacks', shaders: 'shaderpacks', screenshots: 'screenshots', saves: 'saves', logs: 'logs', root: '' };
  const subDir = (v, l, k, mk = true) => { const d = path.join(instDir(v, l), SUB[k] ?? ''); if (mk) fs.mkdirSync(d, { recursive: true }); return d; };
  const safeName = f => path.basename(String(f || ''));

  // ---------- Registros del launcher ----------
  const logDir = path.join(app.getPath('userData'), 'logs');
  fs.mkdirSync(logDir, { recursive: true });
  const logFile = path.join(logDir, 'launcher.log');
  try { if (fs.existsSync(logFile) && fs.statSync(logFile).size > 2e6) fs.renameSync(logFile, path.join(logDir, 'launcher.old.log')); } catch {}
  ctx.logLine = m => { try { fs.appendFileSync(logFile, `[${new Date().toISOString()}] ${String(m).slice(0, 2000)}\n`); } catch {} };
  ctx.logLine(`Bonth Client ${app.getVersion()} iniciado`);
  handle('launcherLogs', () => shell.openPath(logDir));
  handle('gameLogs', (v, l) => shell.openPath(subDir(v, l, 'logs')));
  // Sube el ultimo registro del juego a mclo.gs (para pedir ayuda) y copia el enlace.
  handle('uploadLogs', safe(async (v, l) => {
    const d = subDir(v, l, 'logs');
    let f = path.join(d, 'latest.log');
    if (!fs.existsSync(f)) f = path.join(d, 'launcher-output.txt'); // consola del juego que guarda el launcher
    if (!fs.existsSync(f)) f = logFile; // registro del launcher: tambien trae la consola del juego
    if (!fs.existsSync(f)) throw new Error('nolog');
    const content = fs.readFileSync(f, 'utf8').slice(-9e5);
    const r = await fetch('https://api.mclo.gs/1/log', { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body: new URLSearchParams({ content }), signal: AbortSignal.timeout(20000) });
    const j = await r.json();
    if (!j.success) throw new Error(j.error || 'upload');
    try { clipboard.writeText(j.url); } catch {}
    shell.openExternal(j.url);
    return { url: j.url };
  }));
  handle('restartApp', () => { app.relaunch(); app.exit(0); });
  handle('checkUpdate', () => { manualCheck(); return true; });
  handle('sysInfo', () => { const os = require('os'); return { totalMb: Math.floor(os.totalmem() / 1048576), freeMb: Math.floor(os.freemem() / 1048576), screens: require('electron').screen.getAllDisplays().map(d => d.size) }; });

  // ---------- Discord ----------
  const applyDiscord = () => { try { const st = read(); discord.configure({ enabled: st.discordRpc !== false, hideIdle: !!st.discordHideIdle, lang: st.discordLang || st.lang || 'es' }); } catch {} };
  ctx.applyDiscord = applyDiscord;
  handle('discordApply', () => { applyDiscord(); return true; });

  // ---------- Contenido de cada version (mods, resource packs, shaders) ----------
  const EXT = { mods: /\.jar(\.disabled)?$/i, resourcepacks: /\.zip(\.disabled)?$|^[^.]+$/i, shaders: /\.zip(\.disabled)?$|^[^.]+$/i };
  // Nombre, version, descripcion e icono sacados del propio archivo (fabric.mod.json, mods.toml, mcmod.info o pack.png),
  // para que salga la foto de cada mod aunque no se haya instalado desde el launcher. Se guarda por fecha del archivo.
  const infoCache = new Map();
  const txtOf = v => typeof v === 'string' ? v : Array.isArray(v) ? v.map(txtOf).join('') : v && typeof v === 'object' ? txtOf(v.text || '') + txtOf(v.extra || '') : '';
  function fileInfo(full, st) {
    const key = full + ':' + st.mtimeMs;
    if (infoCache.has(key)) return infoCache.get(key);
    const out = {};
    try {
      let read;
      if (st.isDirectory()) read = n => { try { return fs.readFileSync(path.join(full, n)); } catch { return null; } };
      else { const z = new (require('adm-zip'))(full); read = n => { const e = z.getEntry(n); return e ? e.getData() : null; }; }
      let icon = null;
      const fj = read('fabric.mod.json') || read('quilt.mod.json');
      if (fj) {
        const j = JSON.parse(fj.toString('utf8').replace(/^\uFEFF/, '')), q = j.quilt_loader ? { ...(j.quilt_loader.metadata || {}), version: j.quilt_loader.version } : j;
        out.title = q.name; out.ver = q.version; out.desc = q.description; icon = q.icon;
        if (icon && typeof icon === 'object') { const ks = Object.keys(icon).sort((a, b) => +a - +b); icon = icon[ks.filter(k => +k <= 128).pop() || ks[0]]; }
      } else {
        const toml = read('META-INF/mods.toml') || read('META-INF/neoforge.mods.toml');
        if (toml) {
          const t = toml.toString('utf8'), g = k => (new RegExp('^\\s*' + k + '\\s*=\\s*"([^"]*)"', 'm').exec(t) || [])[1];
          out.title = g('displayName'); out.ver = g('version'); out.desc = g('description'); icon = g('logoFile');
        } else {
          const mc = read('mcmod.info');
          if (mc) { const j = JSON.parse(mc.toString('utf8')), m = Array.isArray(j) ? j[0] : (j.modList || [])[0]; if (m) { out.title = m.name; out.ver = m.version; out.desc = m.description; icon = m.logoFile; } }
          const pm = read('pack.mcmeta');
          if (pm) { try { out.desc = txtOf(JSON.parse(pm.toString('utf8').replace(/^\uFEFF/, '')).pack.description).replace(/§./g, ''); } catch {} }
        }
      }
      const img = read(String(icon || 'pack.png').replace(/^\/+/, ''));
      if (img && img.length < 300000 && img[0] === 0x89 && img[1] === 0x50) out.icon = 'data:image/png;base64,' + img.toString('base64');
    } catch {}
    for (const k of ['title', 'ver', 'desc']) if (typeof out[k] !== 'string' || !out[k].trim() || /\$\{/.test(out[k])) delete out[k]; else out[k] = out[k].trim().slice(0, 200);
    if (infoCache.size > 600) infoCache.clear();
    infoCache.set(key, out);
    return out;
  }

  handle('instContent', safe((v, l, kind) => {
    const kinds = kind === 'all' ? ['mods', 'resourcepacks', 'shaders'] : [kind];
    const out = [];
    for (const k of kinds) {
      const d = subDir(v, l, k), meta = k === 'mods' ? game.readMeta(d) : {};
      for (const f of fs.readdirSync(d)) {
        if (!EXT[k].test(f) || f === 'bonth-client.jar' || f.startsWith('.')) continue;
        let st; try { st = fs.statSync(path.join(d, f)); } catch { continue; }
        const base = f.replace(/\.disabled$/, '');
        const mm = meta[base] || {}, fi = fileInfo(path.join(d, f), st);
        out.push({ kind: k, file: f, enabled: !f.endsWith('.disabled'), size: st.isDirectory() ? 0 : st.size, dir: st.isDirectory(), mtime: st.mtimeMs, ...fi, ...mm, icon: mm.icon || fi.icon });
      }
    }
    return out.sort((a, b) => (a.title || a.file).localeCompare(b.title || b.file));
  }));
  handle('instToggle', safe((v, l, kind, file) => {
    const d = subDir(v, l, kind), f = safeName(file), to = f.endsWith('.disabled') ? f.slice(0, -9) : `${f}.disabled`;
    fs.renameSync(path.join(d, f), path.join(d, to)); return true;
  }));
  handle('instRemove', safe((v, l, kind, file, world) => { const d = kind === 'datapacks' ? path.join(subDir(v, l, 'saves'), safeName(world), 'datapacks') : subDir(v, l, kind); if (!safeName(file)) return false; fs.rmSync(path.join(d, safeName(file)), { recursive: true, force: true }); return true; }));
  handle('instOpen', safe((v, l, kind, file) => {
    const d = kind === 'datapack' ? path.join(subDir(v, l, 'saves'), safeName(file), 'datapacks') : subDir(v, l, kind);
    fs.mkdirSync(d, { recursive: true });
    return shell.openPath(file && kind === 'screenshots' ? path.join(d, safeName(file)) : d);
  }));
  handle('instAdd', safe(async (v, l, kind, world) => {
    const filters = kind === 'mods' ? [{ name: 'Mods', extensions: ['jar'] }] : [{ name: 'Zip', extensions: ['zip'] }];
    const r = await dialog.showOpenDialog(getWin(), { properties: ['openFile', 'multiSelections'], filters });
    if (r.canceled) return { added: 0 };
    const d = kind === 'datapacks' ? path.join(subDir(v, l, 'saves'), safeName(world), 'datapacks') : subDir(v, l, kind);
    fs.mkdirSync(d, { recursive: true });
    for (const f of r.filePaths) fs.copyFileSync(f, path.join(d, path.basename(f)));
    return { added: r.filePaths.length };
  }));

  // ---------- Mundos y data packs ----------
  const iconUrl = (f, w = 64) => { try { if (!fs.existsSync(f)) return ''; const im = nativeImage.createFromPath(f); return im.isEmpty() ? '' : im.resize({ width: w, quality: 'good' }).toDataURL(); } catch { return ''; } };
  handle('instWorlds', safe((v, l) => {
    const d = subDir(v, l, 'saves');
    return fs.readdirSync(d).filter(f => fs.existsSync(path.join(d, f, 'level.dat'))).map(f => {
      const w = path.join(d, f), st = fs.statSync(path.join(w, 'level.dat'));
      let packs = 0; try { packs = fs.readdirSync(path.join(w, 'datapacks')).length; } catch {}
      return { id: f, name: f, last: st.mtimeMs, icon: iconUrl(path.join(w, 'icon.png')), packs };
    }).sort((a, b) => b.last - a.last);
  }));
  handle('instDatapacks', safe((v, l, world) => {
    const d = path.join(subDir(v, l, 'saves'), safeName(world), 'datapacks');
    if (!fs.existsSync(d)) return [];
    return fs.readdirSync(d).map(f => { const st = fs.statSync(path.join(d, f)); return { file: f, size: st.isDirectory() ? 0 : st.size, dir: st.isDirectory() }; });
  }));

  // ---------- Servidores (servers.dat en NBT) ----------
  function nbtRead(buf) {
    let o = 0;
    const u8 = () => buf[o++], i16 = () => { const v = buf.readInt16BE(o); o += 2; return v; }, i32 = () => { const v = buf.readInt32BE(o); o += 4; return v; };
    const str = () => { const n = buf.readUInt16BE(o); o += 2; const s = buf.toString('utf8', o, o + n); o += n; return s; };
    function payload(t) {
      switch (t) {
        case 1: return { t, v: buf.readInt8(o++) };
        case 2: return { t, v: i16() };
        case 3: return { t, v: i32() };
        case 4: { const v = buf.readBigInt64BE(o); o += 8; return { t, v }; }
        case 5: { const v = buf.readFloatBE(o); o += 4; return { t, v }; }
        case 6: { const v = buf.readDoubleBE(o); o += 8; return { t, v }; }
        case 7: { const n = i32(); const v = buf.slice(o, o + n); o += n; return { t, v }; }
        case 8: return { t, v: str() };
        case 9: { const et = u8(), n = i32(), v = []; for (let i = 0; i < n; i++) v.push(payload(et)); return { t, et, v }; }
        case 10: { const v = {}; for (;;) { const ct = u8(); if (ct === 0) break; const k = str(); v[k] = payload(ct); } return { t, v }; }
        case 11: { const n = i32(), v = []; for (let i = 0; i < n; i++) v.push(i32()); return { t, v }; }
        case 12: { const n = i32(), v = []; for (let i = 0; i < n; i++) { v.push(buf.readBigInt64BE(o)); o += 8; } return { t, v }; }
        default: throw new Error('nbt ' + t);
      }
    }
    const t = u8(); str(); return payload(t);
  }
  function nbtWrite(rootTag) {
    const parts = [];
    const u8 = n => parts.push(Buffer.from([n & 255]));
    const str = s => { const b = Buffer.from(String(s), 'utf8'); const h = Buffer.alloc(2); h.writeUInt16BE(b.length); parts.push(h, b); };
    const num = (size, fn) => { const b = Buffer.alloc(size); fn(b); parts.push(b); };
    function payload(tag) {
      const { t, v } = tag;
      switch (t) {
        case 1: num(1, b => b.writeInt8(v)); break;
        case 2: num(2, b => b.writeInt16BE(v)); break;
        case 3: num(4, b => b.writeInt32BE(v)); break;
        case 4: num(8, b => b.writeBigInt64BE(BigInt(v))); break;
        case 5: num(4, b => b.writeFloatBE(v)); break;
        case 6: num(8, b => b.writeDoubleBE(v)); break;
        case 7: num(4, b => b.writeInt32BE(v.length)); parts.push(Buffer.from(v)); break;
        case 8: str(v); break;
        case 9: u8(tag.et || (v[0] ? v[0].t : 10)); num(4, b => b.writeInt32BE(v.length)); for (const x of v) payload(x); break;
        case 10: for (const [k, x] of Object.entries(v)) { u8(x.t); str(k); payload(x); } u8(0); break;
        case 11: num(4, b => b.writeInt32BE(v.length)); for (const x of v) num(4, b => b.writeInt32BE(x)); break;
        case 12: num(4, b => b.writeInt32BE(v.length)); for (const x of v) num(8, b => b.writeBigInt64BE(BigInt(x))); break;
      }
    }
    u8(10); str(''); payload(rootTag);
    return Buffer.concat(parts);
  }
  const serversFile = (v, l) => path.join(instDir(v, l), 'servers.dat');
  function readServers(v, l) {
    const f = serversFile(v, l);
    if (!fs.existsSync(f)) return [];
    let b = fs.readFileSync(f); if (b[0] === 0x1f && b[1] === 0x8b) b = zlib.gunzipSync(b);
    const r = nbtRead(b), list = (r.v.servers && r.v.servers.v) || [];
    return list.map(x => ({ name: x.v.name ? x.v.name.v : '', ip: x.v.ip ? x.v.ip.v : '', icon: x.v.icon ? 'data:image/png;base64,' + x.v.icon.v : '' }));
  }
  function writeServers(v, l, list) {
    const tag = { t: 10, v: { servers: { t: 9, et: 10, v: list.slice(0, 200).map(x => ({ t: 10, v: {
      name: { t: 8, v: String(x.name || 'Minecraft Server').slice(0, 60) }, ip: { t: 8, v: String(x.ip || '').trim().slice(0, 120) },
      ...(x.icon && x.icon.startsWith('data:image/png;base64,') ? { icon: { t: 8, v: x.icon.slice(22) } } : {}) } })) } } };
    fs.mkdirSync(instDir(v, l), { recursive: true });
    fs.writeFileSync(serversFile(v, l), nbtWrite(tag));
  }
  handle('instServers', safe((v, l) => readServers(v, l)));
  handle('instServersSave', safe((v, l, list) => { writeServers(v, l, Array.isArray(list) ? list : []); return true; }));
  // Copiar la lista de servidores de otra version
  handle('instServersImport', safe((v, l, fromV, fromL) => { const a = readServers(fromV, fromL), b = readServers(v, l); for (const x of a) if (!b.some(y => y.ip === x.ip)) b.push(x); writeServers(v, l, b); return b; }));

  // Ping a un servidor de Minecraft (Server List Ping): jugadores, latencia e icono.
  function varint(n) { const out = []; do { let b = n & 0x7f; n >>>= 7; if (n) b |= 0x80; out.push(b); } while (n); return Buffer.from(out); }
  function ping(addr) {
    return new Promise(resolve => {
      let [host, port] = String(addr).trim().split(':'); port = +port || 25565;
      const t0 = Date.now(); let buf = Buffer.alloc(0), done = false;
      const fin = r => { if (done) return; done = true; try { s.destroy(); } catch {} resolve(r); };
      const s = net.createConnection({ host, port, timeout: 5000 }, () => {
        const hb = Buffer.from(host, 'utf8');
        const data = Buffer.concat([varint(0), varint(767), varint(hb.length), hb, Buffer.from([port >> 8, port & 255]), varint(1)]);
        s.write(Buffer.concat([varint(data.length), data, Buffer.from([1, 0])]));
      });
      s.on('data', d => {
        buf = Buffer.concat([buf, d]);
        try {
          let o = 0; const rv = () => { let n = 0, sh = 0, b; do { b = buf[o++]; if (b === undefined) throw 0; n |= (b & 0x7f) << sh; sh += 7; } while (b & 0x80); return n; };
          const len = rv(); if (buf.length < o + len) return;
          rv(); const sl = rv(); const j = JSON.parse(buf.toString('utf8', o, o + sl));
          fin({ ok: true, ms: Date.now() - t0, online: j.players ? j.players.online : 0, max: j.players ? j.players.max : 0, icon: typeof j.favicon === 'string' ? j.favicon : '', version: j.version ? j.version.name : '' });
        } catch (e) { if (e !== 0) fin({ ok: false }); }
      });
      s.on('timeout', () => fin({ ok: false })); s.on('error', () => fin({ ok: false }));
    });
  }
  handle('pingServer', addr => ping(addr));

  // ---------- Capturas ----------
  handle('instGallery', safe((v, l) => {
    const d = subDir(v, l, 'screenshots');
    return fs.readdirSync(d).filter(f => /\.png$/i.test(f)).map(f => ({ file: f, mtime: fs.statSync(path.join(d, f)).mtimeMs })).sort((a, b) => b.mtime - a.mtime).slice(0, 60)
      .map(x => ({ ...x, thumb: iconUrl(path.join(d, x.file), 320) }));
  }));

  // ---------- Skins y capas (API de Minecraft con la cuenta activa) ----------
  const MS = 'https://api.minecraftservices.com/minecraft/profile';
  const tok = async () => { if (!store.active) throw new Error('noacc'); return (await ensure(store.active)).access_token; };
  const mcFetch = async (url, opt = {}) => {
    const r = await fetch(url, { ...opt, headers: { Authorization: `Bearer ${await tok()}`, ...(opt.headers || {}) }, signal: AbortSignal.timeout(20000) });
    const txt = await r.text(); let j = {}; try { j = txt ? JSON.parse(txt) : {}; } catch {}
    if (!r.ok) throw new Error(j.errorMessage || j.error || `HTTP ${r.status}`);
    return j;
  };
  const toData = async url => { const r = await fetch(url, { signal: AbortSignal.timeout(15000) }); if (!r.ok) throw new Error('skin'); return 'data:image/png;base64,' + Buffer.from(await r.arrayBuffer()).toString('base64'); };
  handle('skinProfile', safe(async () => {
    const p = await mcFetch(MS);
    const sk = (p.skins || []).find(x => x.state === 'ACTIVE') || (p.skins || [])[0];
    return { name: p.name, id: p.id, skin: sk ? await toData(sk.url).catch(() => '') : '', variant: sk ? String(sk.variant || 'CLASSIC').toUpperCase() : 'CLASSIC',
      capes: await Promise.all((p.capes || []).map(async c => ({ id: c.id, alias: c.alias, active: c.state === 'ACTIVE', img: await toData(c.url).catch(() => '') }))) };
  }));
  handle('skinApply', safe(async (dataUrl, variant) => {
    const b = Buffer.from(String(dataUrl).replace(/^data:image\/png;base64,/, ''), 'base64');
    if (b.length < 100 || b.length > 1e6) throw new Error('png');
    const fd = new FormData();
    fd.append('variant', String(variant).toLowerCase() === 'slim' ? 'slim' : 'classic');
    fd.append('file', new Blob([b], { type: 'image/png' }), 'skin.png');
    await mcFetch(MS + '/skins', { method: 'POST', body: fd });
    if (ctx.onSkinChanged) ctx.onSkinChanged();
    return true;
  }));
  handle('skinReset', safe(async () => { await mcFetch(MS + '/skins/active', { method: 'DELETE' }); if (ctx.onSkinChanged) ctx.onSkinChanged(); return true; }));
  handle('capeSet', safe(async id => { if (id) await mcFetch(MS + '/capes/active', { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ capeId: String(id) }) }); else await mcFetch(MS + '/capes/active', { method: 'DELETE' }); return true; }));
  handle('skinOfUser', safe(async name => {
    const r = await fetch(`https://api.mojang.com/users/profiles/minecraft/${encodeURIComponent(String(name).trim())}`, { signal: AbortSignal.timeout(10000) });
    if (!r.ok) throw new Error('nouser');
    const { id } = await r.json();
    const p = await (await fetch(`https://sessionserver.mojang.com/session/minecraft/profile/${id}`, { signal: AbortSignal.timeout(10000) })).json();
    const tex = JSON.parse(Buffer.from(p.properties.find(x => x.name === 'textures').value, 'base64').toString());
    const s = tex.textures.SKIN; if (!s) throw new Error('noskin');
    return { skin: await toData(s.url), variant: s.metadata && s.metadata.model === 'slim' ? 'SLIM' : 'CLASSIC' };
  }));
  handle('skinPick', safe(async () => {
    const r = await dialog.showOpenDialog(getWin(), { properties: ['openFile'], filters: [{ name: 'PNG', extensions: ['png'] }] });
    if (r.canceled || !r.filePaths[0]) return null;
    const b = fs.readFileSync(r.filePaths[0]);
    const im = nativeImage.createFromBuffer(b), sz = im.getSize();
    if (!(sz.width === 64 && (sz.height === 64 || sz.height === 32))) throw new Error('size');
    return { skin: 'data:image/png;base64,' + b.toString('base64') };
  }));
  // Skins por defecto de Minecraft (las mismas que trae el juego)
  const DEFAULTS = { steve: 'CLASSIC', alex: 'SLIM', zuri: 'CLASSIC', sunny: 'CLASSIC', noor: 'SLIM', makena: 'SLIM', kai: 'CLASSIC', efe: 'SLIM', ari: 'CLASSIC' };
  // La textura se saca del .jar del juego que ya esta descargado (no hay que bajar nada).
  const skinCache = {};
  handle('defaultSkins', safe(() => {
    let jar = null;
    try { const vd = path.join(root(), 'versions'); for (const v of fs.readdirSync(vd).sort().reverse()) { const j = path.join(vd, v, v + '.jar'); if (fs.existsSync(j) && /^\d/.test(v)) { jar = j; break; } } } catch {}
    let zip = null; try { if (jar) zip = new (require('adm-zip'))(jar); } catch {}
    return Object.entries(DEFAULTS).map(([id, variant]) => {
      if (!skinCache[id] && zip) {
        for (const p of [`assets/minecraft/textures/entity/player/${variant === 'SLIM' ? 'slim' : 'wide'}/${id}.png`, `assets/minecraft/textures/entity/player/wide/${id}.png`, `assets/minecraft/textures/entity/player/slim/${id}.png`, `assets/minecraft/textures/entity/${id}.png`]) {
          const e = zip.getEntry(p); if (e) { skinCache[id] = 'data:image/png;base64,' + e.getData().toString('base64'); break; }
        }
      }
      return { id, variant, skin: skinCache[id] || '' };
    });
  }));
  // Texturas de items para los emotes (Rock Paper Scissors: piedra, papel, tijeras), sacadas del .jar del juego ya descargado.
  const ITEM_TEX = ['block/stone', 'item/paper', 'item/shears'], itemCache = {};
  handle('itemTextures', safe(() => {
    if (ITEM_TEX.every(k => itemCache[k])) return itemCache;
    // el .jar mas nuevo que haya (las versiones con Fabric estan en fabric-loader-...); la 1.8.9 solo si no hay otra
    let jar = null;
    try {
      const vd = path.join(root(), 'versions'), js = [];
      for (const v of fs.readdirSync(vd)) { const j = path.join(vd, v, v + '.jar'); try { const st = fs.statSync(j); if (st.size > 1e6) js.push({ j, old: /(^|-)1\.8(\.|$)/.test(v), t: st.mtimeMs }); } catch {} }
      js.sort((a, b) => (a.old - b.old) || (b.t - a.t)); jar = js.length ? js[0].j : null;
    } catch {}
    let zip = null; try { if (jar) zip = new (require('adm-zip'))(jar); } catch {}
    if (zip) for (const k of ITEM_TEX) {
      if (itemCache[k]) continue;
      const [kind, name] = k.split('/');
      for (const p of [`assets/minecraft/textures/${kind}/${name}.png`, `assets/minecraft/textures/${kind}s/${name}.png`]) { const e = zip.getEntry(p); if (e) { itemCache[k] = 'data:image/png;base64,' + e.getData().toString('base64'); break; } }
    }
    return itemCache;
  }));
};
