// Discord Rich Presence sin dependencias: habla directo con el IPC de Discord (tuberia en Windows, socket en Linux/Mac).
const net = require('net');
const os = require('os');
const path = require('path');
const CLIENT_ID = require('./discord-id');

let sock = null, ready = false, wantAct = null, timer = null, stopped = false, buf = Buffer.alloc(0), nonce = 0;

function frame(op, obj) {
  const d = Buffer.from(JSON.stringify(obj));
  const h = Buffer.alloc(8);
  h.writeInt32LE(op, 0); h.writeInt32LE(d.length, 4);
  return Buffer.concat([h, d]);
}
function paths(i) {
  if (process.platform === 'win32') return `\\\\?\\pipe\\discord-ipc-${i}`;
  const base = process.env.XDG_RUNTIME_DIR || process.env.TMPDIR || process.env.TMP || process.env.TEMP || '/tmp';
  return path.join(base, `discord-ipc-${i}`);
}
function trySock(i) {
  if (stopped || sock) return;
  if (i > 9) { retry(); return; }
  const s = net.createConnection(paths(i));
  let ok = false;
  s.once('connect', () => { ok = true; sock = s; buf = Buffer.alloc(0); s.write(frame(0, { v: 1, client_id: CLIENT_ID })); });
  s.on('data', d => {
    buf = Buffer.concat([buf, d]);
    while (buf.length >= 8) {
      const len = buf.readInt32LE(4);
      if (buf.length < 8 + len) break;
      let m = null; try { m = JSON.parse(buf.slice(8, 8 + len).toString()); } catch {}
      buf = buf.slice(8 + len);
      if (m && m.evt === 'READY') { ready = true; push(); }
    }
  });
  s.on('error', () => { if (!ok) trySock(i + 1); });
  s.on('close', () => { if (sock === s) { sock = null; ready = false; retry(); } });
}
function retry() { if (stopped || timer) return; timer = setTimeout(() => { timer = null; trySock(0); }, 15000); }
function push() {
  if (!ready || !sock) return;
  try {
    sock.write(frame(1, { cmd: 'SET_ACTIVITY', args: { pid: process.pid, activity: wantAct || undefined }, nonce: String(++nonce) }));
  } catch {}
}

// Ajustes (desde la ventana de configuracion): activado, ocultar cuando esta en el launcher sin jugar, idioma.
let cfg = { enabled: true, hideIdle: false, lang: 'es' }, last = ['Launcher', null], srv = { server: '', single: false };
const IDLE = { es: 'En el launcher', en: 'In the launcher', pt: 'No launcher' }, PLAY = { es: 'Jugando', en: 'Playing', pt: 'Jogando' };
const ON = { es: 'En Minecraft', en: 'On Minecraft', pt: 'No Minecraft' }, SINGLE = { es: 'Un jugador', en: 'Singleplayer', pt: 'Um jogador' }, MENU = { es: 'En el menu', en: 'In the menus', pt: 'No menu' };
// Nombres bonitos de servidores conocidos; si no, la parte principal del dominio (play.drakense.com -> Drakense).
const KNOWN = { hypixel: 'Hypixel', minemen: 'Minemen Club', pvpland: 'PvP Land', mineplex: 'Mineplex', cubecraft: 'CubeCraft', '2b2t': '2b2t', mccentral: 'MC Central', hoplite: 'Hoplite', pika: 'Pika Network', 'pika-network': 'Pika Network', universocraft: 'UniversoCraft', mineland: 'MineLand', lunar: 'Lunar Network' };
function serverName(addr) {
  const host = String(addr || '').toLowerCase().replace(/:\d+$/, '').trim();
  if (!host) return '';
  if (/^[\d.]+$/.test(host)) return host;
  const parts = host.split('.').filter(Boolean);
  const main = parts.length >= 2 ? parts[parts.length - 2] : parts[0];
  if (KNOWN[main]) return KNOWN[main];
  return main.charAt(0).toUpperCase() + main.slice(1);
}
function configure(c) { cfg = { ...cfg, ...c }; if (!cfg.enabled) { wantAct = null; push(); return; } set(last[0], last[1]); }
/** Lo que el mod dice que esta jugando ahora (servidor o un jugador). Lo lee main.js de bonth-status.json. */
function server(info) {
  const n = { server: String((info && info.server) || ''), single: !!(info && info.single), menu: !!(info && info.menu) };
  if (n.server === srv.server && n.single === srv.single && n.menu === srv.menu) return;
  srv = n;
  set(last[0], last[1]);
}
/** Como Lunar: arriba "Jugando <servidor>", abajo "En Minecraft <version>", el icono del servidor grande y el logo de Bonth chiquito. */
function set(state, since) {
  if (!CLIENT_ID) return;
  last = [state, since];
  const L = ['es', 'en', 'pt'].includes(cfg.lang) ? cfg.lang : 'es', idle = !state || state === 'Launcher';
  if (!cfg.enabled || (idle && cfg.hideIdle)) { wantAct = null; push(); return; }
  if (idle) {
    srv = { server: '', single: false, menu: false };
    wantAct = { details: 'Bonth Client', state: IDLE[L], timestamps: { start: Math.floor((since || Date.now()) / 1000) }, assets: { large_image: 'logo', large_text: 'Bonth Client' } };
  } else {
    const version = String(state).replace(/^Minecraft\s*/, '');
    const name = serverName(srv.server);
    const details = name ? `${PLAY[L]} ${name}` : srv.single ? `${PLAY[L]} ${SINGLE[L]}` : srv.menu ? MENU[L] : `${PLAY[L]} Minecraft`;
    const assets = name
      ? { large_image: `https://api.mcsrvstat.us/icon/${encodeURIComponent(srv.server.replace(/:\d+$/, ''))}`, large_text: srv.server, small_image: 'logo', small_text: 'Bonth Client' }
      : { large_image: 'logo', large_text: 'Bonth Client' };
    wantAct = { details, state: `${ON[L]} ${version}`, timestamps: { start: Math.floor((since || Date.now()) / 1000) }, assets };
  }
  if (!sock && !timer) trySock(0); else push();
}
function start() { if (!CLIENT_ID) return; stopped = false; set('Launcher'); }
function stop() { stopped = true; try { if (sock) sock.destroy(); } catch {} sock = null; ready = false; clearTimeout(timer); timer = null; }

module.exports = { start, set, stop, configure, server, enabled: !!CLIENT_ID };
