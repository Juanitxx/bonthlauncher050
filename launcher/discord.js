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

/** Muestra "Jugando Bonth Client" en Discord. state: texto de la segunda linea (ej. la version). */
function set(state, since) {
  if (!CLIENT_ID) return;
  wantAct = {
    details: 'Bonth Client',
    state: state || undefined,
    timestamps: { start: Math.floor((since || Date.now()) / 1000) },
    assets: { large_image: 'logo', large_text: 'Bonth Client' }
  };
  if (!sock && !timer) trySock(0); else push();
}
function start() { if (!CLIENT_ID) return; stopped = false; set('Launcher'); }
function stop() { stopped = true; try { if (sock) sock.destroy(); } catch {} sock = null; ready = false; clearTimeout(timer); timer = null; }

module.exports = { start, set, stop, enabled: !!CLIENT_ID };
