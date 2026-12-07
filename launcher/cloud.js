// Conexion segura con el servidor de Bonth: demuestra tu identidad ante Mojang y recibe un token temporal.
const crypto = require('crypto');
const BASE = String(require('./server-url') || '').replace(/\/+$/, '');
const SESSION = 'https://sessionserver.mojang.com';
let sess = null; // { name, token, owner, at }

const post = async (path, body, token) => {
  const r = await fetch(BASE + path, { method: 'POST', signal: AbortSignal.timeout(9000),
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) }, body: JSON.stringify(body) });
  const j = await r.json().catch(() => ({}));
  if (!r.ok) { const e = new Error(j.error || r.status); e.status = r.status; throw e; }
  return j;
};

// Equivalente al "join" de un servidor de Minecraft: Mojang apunta que ESTA cuenta pidio entrar a ESTE reto.
async function login(account) {
  const { serverId } = await post('/auth/challenge', { name: account.name });
  const r = await fetch(`${SESSION}/session/minecraft/join`, { method: 'POST', signal: AbortSignal.timeout(9000), headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ accessToken: account.accessToken, selectedProfile: String(account.uuid).replace(/-/g, ''), serverId }) });
  if (r.status !== 204 && r.status !== 200) throw new Error('Mojang rechazo la sesion');
  const j = await post('/auth/login', { name: account.name, serverId });
  sess = { name: j.name, token: j.token, owner: !!j.owner, at: Date.now() };
  return sess;
}

// account: { name, uuid, accessToken }. Reutiliza el token mientras sea la misma cuenta.
async function call(account, path, body) {
  if (!BASE) throw new Error('sin servidor');
  if (!account || !account.accessToken) throw new Error('sin cuenta');
  for (let i = 0; i < 2; i++) {
    if (!sess || sess.name.toLowerCase() !== account.name.toLowerCase() || Date.now() - sess.at > 10 * 3600e3) await login(account);
    try { return await post(path, body, sess.token); }
    catch (e) { if (e.status === 401) { sess = null; continue; } throw e; }
  }
  throw new Error('sesion invalida');
}
const token = name => (sess && name && sess.name.toLowerCase() === name.toLowerCase() ? sess.token : '');
const isOwner = () => !!(sess && sess.owner);
module.exports = { BASE, call, token, isOwner, hasServer: !!BASE, crypto };
