const $ = s => document.querySelector(s);
const NAMES = { fabric: 'Fabric', forge: 'Forge', optifine: 'OptiForge', vanilla: 'Vanilla' };
const ICONS = {
  home: '<path d="M3 10.5L12 3l9 7.5"/><path d="M5 9v11a1 1 0 0 0 1 1h4v-6h4v6h4a1 1 0 0 0 1-1V9"/>',
  rocket: '<path d="M4.5 16.5c-1.5 1.3-2 5-2 5s3.7-.5 5-2c.7-.8.7-2.1-.1-2.9a2.2 2.2 0 0 0-2.9-.1z"/><path d="M12 15l-3-3a22 22 0 0 1 2-4A12.9 12.9 0 0 1 22 2c0 2.7-.8 7.5-6 11a22 22 0 0 1-4 2z"/><path d="M9 12H4s.6-3 2-4c1.6-1.1 5 0 5 0M12 15v5s3-.6 4-2c1.1-1.6 0-5 0-5"/>',
  gamepad: '<rect x="2" y="6" width="20" height="12" rx="3"/><path d="M6 12h4M8 10v4"/><circle cx="15" cy="11" r="1"/><circle cx="18" cy="13" r="1"/>',
  puzzle: '<path d="M20.5 11H19V7a2 2 0 0 0-2-2h-4V3.5a2.5 2.5 0 0 0-5 0V5H4a2 2 0 0 0-2 2v3.8h1.5a2.7 2.7 0 0 1 0 5.4H2V20a2 2 0 0 0 2 2h3.8v-1.5a2.7 2.7 0 0 1 5.4 0V22H17a2 2 0 0 0 2-2v-4h1.5a2.5 2.5 0 0 0 0-5z"/>',
  gift: '<rect x="3" y="8" width="18" height="4" rx="1"/><path d="M12 8v13M19 12v7a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-7M7.5 8a2.5 2.5 0 0 1 0-5C11 3 12 8 12 8s1-5 4.5-5a2.5 2.5 0 0 1 0 5"/>',
  run: '<circle cx="14" cy="4" r="1.6"/><path d="M5 12l4-2 3 1 2 4 4 1M9 10l-1 5-3 4M12 11l-2 4 3 3v4"/>',
  users: '<path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8"/>',
  settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>',
  bag: '<path d="M6 7h12l1.2 13a1 1 0 0 1-1 1.1H5.8a1 1 0 0 1-1-1.1z"/><path d="M9 10V6a3 3 0 0 1 6 0v4"/>',
  music: '<path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>',
  chat: '<path d="M21 12a8 8 0 0 1-11.6 7.1L4 20.5l1.4-4.6A8 8 0 1 1 21 12z"/><path d="M8.5 11h.01M12 11h.01M15.5 11h.01"/>',
  shirt: '<path d="M8 3l-5 3 2 5 3-1v11h8V10l3 1 2-5-5-3a4 4 0 0 1-8 0z"/>',
  discord: '<path d="M8.5 7.5c2.3-.7 4.7-.7 7 0M7.6 16.6c2.8 1.2 6 1.2 8.8 0M9 4.6l-.9 1.6A16 16 0 0 0 4.6 8 17 17 0 0 0 3 16.8 13 13 0 0 0 7.2 19l1-1.6M15 4.6l.9 1.6A16 16 0 0 1 19.4 8a17 17 0 0 1 1.6 8.8 13 13 0 0 1-4.2 2.2l-1-1.6"/><circle cx="9.3" cy="12.6" r="1.3"/><circle cx="14.7" cy="12.6" r="1.3"/>',
  back: '<path d="M15 18l-6-6 6-6"/>', fwd: '<path d="M9 18l6-6-6-6"/>', folder: '<path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>',
  trash: '<path d="M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3"/>', dots: '<circle cx="12" cy="5" r="1.2"/><circle cx="12" cy="12" r="1.2"/><circle cx="12" cy="19" r="1.2"/>', search: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/>', ext: '<path d="M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/>',
  min: '<path d="M5 12h14"/>', max: '<rect x="5" y="5" width="14" height="14" rx="1"/>', close: '<path d="M6 6l12 12M18 6L6 18"/>'
};
const icon = n => { const sp = document.createElement('span'); sp.innerHTML = `<svg viewBox="0 0 24 24">${ICONS[n]}</svg>`; return sp.firstChild; };
const TABS = [['launchpad', 'home'], ['versions', 'gamepad'], ['mods', 'puzzle'], ['store', 'bag'], ['cosmetics', 'gift'], ['emotes', 'run'], ['chats', 'chat'], ['skins', 'shirt'], ['gap'], ['settings', 'settings']];
const DEFAULTS = { coins: 0, unlocked: { items: [], emotes: [] }, version: '1.21.1', loader: 'fabric', ram: 4, equipped: {}, emotes: [], profiles: [], accent: '#e5262f', perfMods: true, volume: 0.5, ambient: false, loadMusic: false, gameMusic: true, gameVolume: 0.5, snow: true, emoteSound: true, emoteVolume: 0.8 };
const ACCENTS = ['#e0261b', '#2fd072', '#3b82f6', '#8b5cf6', '#f59e0b', '#ec4899', '#22d3ee'];

let s, all = [], bonthVersion = '1.21.1', logged = false, acc = { active: null, list: [] }, closet = null, slot = 'hat', modTab = 'explore', loaderFilter = 'all', ramGb = 8;
let emoteList = [], cosViewer, emoViewer, setTab = 'game', loadTimer = 0, modSel = null, skinKey = '', pics = {};

function el(tag, props = {}, ...kids) { const e = Object.assign(document.createElement(tag), props); e.append(...kids.filter(k => k !== null && k !== undefined && k !== false)); return e; }
function toast(m) { const k = 'err.' + String(m || '').replace(/^(Error: )?(error:?\s*)?/i, '').trim(); if (I18N.t(k) !== k) m = I18N.t(k); else m = trErr(String(m)); const t = $('#toast'); t.textContent = m; t.style.display = 'block'; clearTimeout(t.timer); t.timer = setTimeout(() => t.style.display = 'none', 5000); }
const ERRS = {
  'Inicio de sesion cancelado': ['Sign-in canceled', 'Login cancelado'], 'Microsoft rechazo el inicio de sesion': ['Microsoft rejected the sign-in', 'A Microsoft recusou o login'],
  'Mojang rechazo la sesion': ['Mojang rejected the session', 'A Mojang recusou a sessão'], 'sin servidor': ['No server', 'Sem servidor'],
  'XSTS (la cuenta puede no tener Xbox o ser de menor de edad)': ['XSTS (the account may not have Xbox or may belong to a minor)', 'XSTS (a conta pode não ter Xbox ou ser de menor de idade)'],
  'Cerraste la ventana de inicio de sesion': ['You closed the sign-in window', 'Você fechou a janela de login'], 'archivo invalido': ['Invalid file', 'Arquivo inválido'], 'enlace no encontrado': ['Link not found', 'Link não encontrado'],
  'sin cuenta': ['Add an account first', 'Adicione uma conta primeiro'], 'sin respuesta del servidor': ['No response from the server', 'Sem resposta do servidor'],
  'Cuenta desconocida': ['Unknown account', 'Conta desconhecida'], 'Primero agrega una cuenta (arriba a la derecha)': ['Add an account first (top right)', 'Adicione uma conta primeiro (canto superior direito)'],
  'El juego ya esta abierto o iniciando': ['The game is already open or starting', 'O jogo já está aberto ou iniciando'], 'Version o cargador invalido': ['Invalid version or loader', 'Versão ou loader inválido'],
  'No se pudo descargar Forge': ['Could not download Forge', 'Não foi possível baixar o Forge'], 'Version no encontrada': ['Version not found', 'Versão não encontrada'],
  'Elige Fabric o Forge para usar mods': ['Pick Fabric or Forge to use mods', 'Escolha Fabric ou Forge para usar mods'], 'Proyecto no valido': ['Invalid project', 'Projeto inválido'],
  'Minecraft no pudo iniciar': ['Minecraft could not start', 'O Minecraft não conseguiu iniciar'], 'Esta cuenta no tiene Minecraft Java': ['This account does not own Minecraft Java', 'Esta conta não tem Minecraft Java']
};
// Errores con datos dentro (version, archivo, cuenta): se reconocen por su forma y se traducen.
const ERR_RE = [
  [/^Vuelve a iniciar sesion con (.+)$/, 'Sign in again with $1', 'Entre de novo com $1'],
  [/^No hay Forge para (.+)$/, 'There is no Forge for $1', 'Não há Forge para $1'],
  [/^No se encontro Java (.+)$/, 'Java $1 was not found', 'O Java $1 não foi encontrado'],
  [/^Fabric no existe para (.+?)\. Desactivalo\.$/, 'Fabric does not exist for $1. Turn it off.', 'O Fabric não existe para $1. Desative-o.'],
  [/^Ese mod no tiene version para (.+)$/, 'That mod has no version for $1', 'Esse mod não tem versão para $1'],
  [/^No hay version para (.+)$/, 'There is no version for $1', 'Não há versão para $1'],
  [/^No se pudo descargar (.+)$/, 'Could not download $1', 'Não foi possível baixar $1'],
  [/^Error (\d+) al consultar (.+)$/, 'Error $1 while contacting $2', 'Erro $1 ao consultar $2'],
  [/^Elige el \.jar de OptiFine para (.+)$/, 'Pick the OptiFine .jar for $1', 'Escolha o .jar do OptiFine para $1'],
  [/^La sesion expiro, vuelve a iniciar sesion \((.*)\)$/, 'The session expired, sign in again ($1)', 'A sessão expirou, entre de novo ($1)'],
  [/^error (\d+)$/, 'error $1', 'erro $1']
];
const trErr = m => {
  const i = I18N.lang === 'en' ? 0 : I18N.lang === 'pt' ? 1 : -1; if (i < 0) return m;
  const r = ERRS[m]; if (r) return r[i];
  for (const [re, en, pt] of ERR_RE) if (re.test(m)) return m.replace(re, i ? pt : en);
  return m;
};
const run = fn => async (...a) => { try { await fn(...a); } catch (e) { toast(trErr(String(e.message || e).replace(/^Error invoking remote method '\w+': (Error: )?/, ''))); } };
const save = () => api.save(s);

// ---------- Fondo: imagen nocturna (+ nieve solo en navidad) ----------
// Tema de navidad (nieve, luces y colinas): cambia a true en diciembre.
const XMAS = false;
if (XMAS) document.body.classList.add('xmas');
function startFx() {
  const cv = $('#bgfx'), g = cv.getContext('2d'), img = new Image(); img.src = 'background.jpg';
  const flakes = Array.from({ length: 90 }, () => ({ x: Math.random(), y: Math.random(), r: 0.8 + Math.random() * 2.2, v: 0.02 + Math.random() * 0.05, d: Math.random() * 6 }));
  let last = performance.now();
  (function frame(now) {
    // con el juego abierto y el launcher sin foco (o minimizado) el fondo no se dibuja: asi no gasta CPU ni GPU mientras juegas
    if (document.hidden || (window.BONTH_GAME && !document.hasFocus())) { setTimeout(() => requestAnimationFrame(frame), 1500); return; }
    setTimeout(() => requestAnimationFrame(frame), 40);
    const w = cv.clientWidth, h = cv.clientHeight, dt = Math.min(0.1, (now - last) / 1000); last = now;
    if (cv.width !== w || cv.height !== h) { cv.width = w; cv.height = h; }
    g.fillStyle = '#05080c'; g.fillRect(0, 0, w, h);
    if (img.complete && img.naturalWidth) { const k = Math.max(w / img.naturalWidth, h / img.naturalHeight), iw = img.naturalWidth * k, ih = img.naturalHeight * k; g.drawImage(img, (w - iw) / 2, (h - ih) / 2, iw, ih); }
    const grad = g.createLinearGradient(0, 0, w, 0); grad.addColorStop(0, 'rgba(4,6,10,.72)'); grad.addColorStop(1, 'rgba(4,6,10,.38)'); g.fillStyle = grad; g.fillRect(0, 0, w, h);
    const A = window.ACCENT_RGB; if (A) { const rg = g.createRadialGradient(w * 0.8, h * 0.15, 0, w * 0.8, h * 0.15, Math.max(w, h) * 0.85); rg.addColorStop(0, `rgba(${A[0]},${A[1]},${A[2]},.30)`); rg.addColorStop(1, `rgba(${A[0]},${A[1]},${A[2]},0)`); g.fillStyle = rg; g.fillRect(0, 0, w, h); }
    if (XMAS && s && s.snow) {
      g.fillStyle = 'rgba(255,255,255,.8)';
      for (const f of flakes) { f.y += f.v * dt; f.d += dt; if (f.y > 1.02) { f.y = -0.02; f.x = Math.random(); } g.beginPath(); g.arc((f.x + Math.sin(f.d) * 0.01) * w, f.y * h, f.r, 0, 7); g.fill(); }
    }
  })(performance.now());
}

// ---------- Versiones (agrupadas: 26.x, 1.21.x, 1.20.x...) ----------
// Cada grupo lleva su propio emblema dibujado a mano (formas originales inspiradas en el tema de cada actualizacion).
const ERAS = { 21: ['Tricky Trials', 18], 20: ['Trails & Tales', 340], 19: ['The Wild Update', 160], 18: ['Caves & Cliffs II', 270], 17: ['Caves & Cliffs I', 285],
  16: ['Nether Update', 355], 15: ['Buzzy Bees', 45], 14: ['Village & Pillage', 30], 13: ['Update Aquatic', 195], 12: ['World of Color', 330], 8: ['Combat', 215], 7: ['Classic', 25] };
const EMBLEM = {
  new: '<path d="M32 5l7 20 20 7-20 7-7 20-7-20-20-7 20-7z"/>',
  21: '<rect x="13" y="13" width="38" height="38" rx="7"/><circle cx="32" cy="28" r="6"/><path d="M32 34v11M32 40h5"/>',
  20: '<g>' + [0, 72, 144, 216, 288].map(r => `<ellipse cx="32" cy="17" rx="8" ry="12" transform="rotate(${r} 32 32)"/>`).join('') + '</g><circle cx="32" cy="32" r="4"/>',
  19: '<path d="M32 6c11 8 15 19 0 27-15-8-11-19 0-27z"/><path d="M32 33v23M32 44l-11 9M32 44l11 9"/>',
  18: '<path d="M4 54L24 18l10 16 8-10 18 30z"/><path d="M24 18l-6 10 6-3 5 6"/>',
  17: '<path d="M32 5l13 17-7 34H26l-7-34z"/><path d="M19 22h26M26 56l6-51 6 51"/>',
  16: '<path d="M32 5c4 11 15 15 15 29a15 15 0 0 1-30 0c0-9 5-11 7-18 3 4 5 6 8-11z"/>',
  15: '<path d="M32 5l21 12v26L32 55 11 43V17z"/><path d="M32 21l11 6v12l-11 6-11-6V27z"/>',
  14: '<path d="M6 32L32 9l26 23M15 27v27h34V27"/><rect x="27" y="37" width="10" height="17"/>',
  13: '<path d="M3 34c9-11 13-11 22 0s13 11 22 0 12-9 14-4M3 50c9-11 13-11 22 0s13 11 22 0 12-9 14-4M20 20c4-10 14-12 22-4"/>',
  12: '<path d="M17 15h30l-4 40H21z"/><path d="M14 15h36M20 30h24"/>',
  8: '<path d="M10 10l32 32M54 10L22 42M8 56l9-9M56 56l-9-9"/>',
  7: '<path d="M32 5l23 13v28L32 59 9 46V18z"/><path d="M32 31v28M32 31L9 18M32 31l23-13"/>'
};
// 26.x esta en mantenimiento: se puede ver en la lista pero no se juega hasta que el mod 26.x este completo.
const inMaint = () => false; // 26.x ya esta activo: aparece en la lista si trae el mod
const groupOf = id => { const m = /^1\.(\d+)/.exec(id); if (m) return `1.${m[1]}.x`; const n = /^(\d+)\./.exec(id); return n ? `${n[1]}.x` : id; };
function eraOf(group) {
  const m = /^1\.(\d+)\.x$/.exec(group);
  if (!m) return { key: 'new', name: t('ver.newGen'), hue: 205, info: t('ver.newGenInfo') };
  const n = +m[1], e = ERAS[n] || ['Minecraft', 200];
  return { key: EMBLEM[n] ? n : (n <= 7 ? 7 : n < 12 ? 8 : 12), name: e[0], hue: e[1], info: ERAS[n] ? t('era.' + n) : t('ver.default') };
}
const emblem = (key, size = 64) => `<svg class="emblem" width="${size}" height="${size}" viewBox="0 0 64 64">${EMBLEM[key] || EMBLEM[7]}</svg>`;
const art = (hue, big) => `linear-gradient(${big ? 140 : 160}deg,hsl(${hue} 72% 46%),hsl(${(hue + 40) % 360} 60% 16%))`;

function curVersion() { return all.find(v => v.id === s.version) || all[0]; }
function setVersion(id, loader) {
  const v = all.find(x => x.id === id); if (!v) return;
  s.version = v.id; s.loader = loader && v.loaders.includes(loader) ? loader : (v.loaders.includes(s.loader) ? s.loader : v.loaders[0]); s.modpack = '';
  const ap = s.profiles.find(p => p.id === s.profile); if (ap) { ap.version = s.version; ap.loader = s.loader; }
  save(); paint(); paintVersions();
}
window.paintVersionsPub = () => paintVersions();
function paintVersions() {
  const q = $('#verSearch').value.trim().toLowerCase();
  $('#loaderFilter').replaceChildren(...['all', 'fabric', 'optifine', 'forge', 'vanilla'].map(l => el('button', { className: 'chipBtn' + (loaderFilter === l ? ' on' : ''), textContent: l === 'all' ? t('ver.all') : NAMES[l], onclick: () => { loaderFilter = l; paintVersions(); } })));
  const groups = new Map();
  for (const v of all) {
    if ((q && !v.id.includes(q)) || (loaderFilter !== 'all' && !v.loaders.includes(loaderFilter))) continue;
    const g = groupOf(v.id); if (!groups.has(g)) groups.set(g, []); groups.get(g).push(v);
  }
  // Una seccion por grupo (1.21.x, 26.x...) con una tarjeta por version: Jugar y "···" (ajustes de esa version).
  $('#verGrid').replaceChildren(...[...groups].map(([g, list]) => {
    const e = eraOf(g);
    const cards = list.map(v => {
      const on = v.id === s.version, pic = pics[v.id];
      const ban = el('div', { className: 'vBan' + (pic ? ' hasimg' : '') }, el('b', { textContent: v.id }));
      ban.style.background = pic ? `linear-gradient(0deg,rgba(0,0,0,.8),rgba(0,0,0,.1) 70%),url("${pic}") center/cover` : on ? 'linear-gradient(135deg,#2a1012,#111114 75%)' : 'linear-gradient(135deg,#1c1c21,#111114 75%)';
      if (v.id === (all.find(x => x.bonth) || {}).id) ban.append(el('em', { className: 'vRec', textContent: t('ver.rec') }));
      const sub = v.loaders.map(l => NAMES[l] || l).join(' / ') + (v.bonth ? ' · Bonth Mod' : '');
      return el('div', { className: 'vCard' + (on ? ' on' : ''), onclick: () => setVersion(v.id) }, ban,
        el('div', { className: 'vBody' }, el('small', { className: 'muted', textContent: sub }),
          el('div', { className: 'row' },
            el('button', { className: (on ? 'primary' : 'soft') + ' grow', onclick: ev => { ev.stopPropagation(); setVersion(v.id); const b = $('#verPlay'); if (b && !b.disabled) b.click(); } }, '▶ ', t('mp.play')),
            el('button', { className: 'soft dots', title: t('ver.settings'), onclick: ev => { ev.stopPropagation(); setVersion(v.id); const b = $('#verInstSet'); if (b) b.click(); } }, '···'))));
    });
    return el('div', { className: 'vSec' }, el('h4', { className: 'vSecH', textContent: `▾ ${g} · ${e.name}` }), el('div', { className: 'vCards' }, ...cards));
  }));
  const v = curVersion(), g = groupOf(v.id), e = eraOf(g);
  const cover = $('#verCover'), cpic = pics[v.id];
  cover.style.background = cpic ? `linear-gradient(0deg,rgba(0,0,0,.7),rgba(0,0,0,.05) 70%),url("${cpic}") center/cover` : art(e.hue, true);
  cover.classList.toggle('hasimg', !!cpic); cover.innerHTML = emblem(e.key, 84) + `<b>${v.id}</b>`;
  $('#verName').textContent = e.name; $('#verInfo').textContent = e.info;
  $('#verSel').replaceChildren(...all.filter(x => groupOf(x.id) === g).map(x => el('option', { value: x.id, textContent: x.id, selected: x.id === v.id })));
  $('#verSel').onchange = e2 => setVersion(e2.target.value);
  $('#loaders').replaceChildren(...v.loaders.map(l => el('button', { className: 'chipBtn' + (s.loader === l ? ' on' : ''), textContent: NAMES[l], onclick: () => { s.loader = l; const ap = s.profiles.find(p => p.id === s.profile); if (ap) ap.loader = l; save(); paint(); paintVersions(); } })));
  if (window.paintPackRow) paintPackRow();
}

// ---------- Inicio ----------
function paint() {
  const cur = acc.list.find(a => a.uuid === acc.active), h = new Date().getHours();
  const part = h < 6 ? 'night' : h < 12 ? 'morning' : h < 19 ? 'afternoon' : h < 22 ? 'evening' : 'night';
  $('#greet').textContent = `${t('greet.' + part)}${cur ? ', ' + cur.name : ''}`;
  $('#playSub').textContent = inMaint(s.version) ? t('ver.maint') : `Minecraft ${s.version} · ${NAMES[s.loader]}`;
  $('#play').classList.toggle('maint', inMaint(s.version));
  $('#heroSub').textContent = t('hero.mod');
  paintOnline();
  if (window.paintPackRow) paintPackRow();
}
// Usuarios de Bonth Client en linea (como Lunar). Se pide al servidor como mucho cada 60 s.
let onlineAt = 0, onlineN = null;
async function paintOnline() {
  const box = $('#onlineCount');
  if (!box) return;
  if (Date.now() - onlineAt > 60000) { onlineAt = Date.now(); try { const n = await api.onlineCount(); if (typeof n === 'number') onlineN = n; } catch {} }
  box.hidden = onlineN == null;
  if (onlineN != null) box.querySelector('b').textContent = t('online.count', onlineN.toLocaleString(I18N.lang === 'en' ? 'en-US' : I18N.lang === 'pt' ? 'pt-BR' : 'es-ES'));
}
setInterval(() => { try { if (!document.hidden) paintOnline(); } catch {} }, 61000);
async function paintNews() {
  const items = await api.news();
  $('#newsGrid').replaceChildren(...(items.length ? items.map(n => {
    const c = el('div', { className: 'news', onclick: () => n.link && api.openExternal(n.link) }, el('b', { textContent: ((n.tr || {})[I18N.lang] || {}).title || n.title }), (((n.tr || {})[I18N.lang] || {}).text || n.text) ? el('small', { textContent: ((n.tr || {})[I18N.lang] || {}).text || n.text }) : null);
    if (n.image) c.style.backgroundImage = `url("${n.image}")`;
    return c;
  }) : [el('p', { className: 'muted', textContent: t('news.none') })]));
}

// ---------- Cabezas ----------
function headImg(name, cls = 'head') {
  const i = el('img', { className: cls, alt: '', src: `https://minotar.net/helm/${encodeURIComponent(name)}/32.png` });
  i.onerror = () => i.replaceWith(el('div', { className: cls, textContent: (name[0] || '?').toUpperCase() }));
  return i;
}

// ---------- Cuentas ----------
async function syncGrants() {
  try { const g = await api.grants(); if (g && !g.error) { s.unlocked = { items: g.items || [], emotes: g.emotes || [] }; if (typeof g.coins === 'number') s.coins = g.coins; paintCoins(); await save(); if (g.owner || (g.items || []).length || (g.emotes || []).length) { closet = null; try { if ($('#cosmetics').classList.contains('on')) showWardrobe(); else if ($('#emotes').classList.contains('on')) run(paintEmotes)(); } catch {} } } } catch {}
}
function paintAccounts(data) {
  acc = data; const cur = acc.list.find(a => a.uuid === acc.active); logged = !!cur; try { paintCoins(); } catch {}
  const b = $('#acctBtn'); b.className = 'chip' + (cur ? '' : ' login') + (cur && cur.expired ? ' expired' : '');
  b.title = cur && cur.expired ? t('acct.expiredTip') : '';
  b.replaceChildren(...(cur ? [headImg(cur.name), el('b', { textContent: cur.name }), cur.expired ? el('small', { className: 'reauth', textContent: t('acct.relogin') }) : '', el('span', { textContent: '▾' })] : [el('span', { textContent: t('acct.add') })]));
  $('#acctMenu').replaceChildren(
    ...acc.list.map(a => el('div', { className: 'acctRow' + (a.uuid === acc.active ? ' on' : '') },
      el('button', { className: 'acctPick' + (a.expired ? ' expired' : ''), onclick: run(async () => { if (a.expired) { await addAccount(); return; } paintAccounts(await api.switchAccount(a.uuid)); $('#acctMenu').hidden = true; await syncGrants(); toast(t('acct.now', a.name)); }) }, headImg(a.name), el('b', { textContent: a.name }), el('small', { textContent: a.expired ? t('acct.expired') : a.uuid === acc.active ? t('acct.inUse') : '' })),
      el('button', { className: 'x', title: t('acct.remove'), textContent: '✕', onclick: run(async () => paintAccounts(await api.removeAccount(a.uuid))) }))),
    el('button', { className: 'soft', textContent: t('acct.addMs'), onclick: run(addAccount) }));
  paint(); if ($('#settings').classList.contains('on') && setTab === 'accounts') paintSettings();
  refreshSkin(); refreshAccountView();
}
async function addAccount() { $('#acctMenu').hidden = true; paintAccounts(await api.addAccount()); await syncGrants(); toast(t('acct.signed', acc.list.find(a => a.uuid === acc.active).name)); }

// Al cambiar de cuenta se recarga lo que es de cada cuenta (cosmeticos, emotes, novedades) sin cerrar el launcher. Los mods y ajustes se quedan.
let viewAcc = null;
async function refreshAccountView() {
  if (viewAcc === acc.active) return;
  const first = viewAcc === null; viewAcc = acc.active;
  if (first) return;
  for (const k of Object.keys(s.equipped)) if (String(s.equipped[k]).startsWith('remote:')) delete s.equipped[k];
  s.emotes = s.emotes.filter(id => !String(id).startsWith('remote:')); save();
  closet = null; skinKey = '';
  paintNews().catch(() => {});
  const on = document.querySelector('.page.on');
  if (on && on.id === 'cosmetics') run(paintCosmetics)(); else if (on && on.id === 'emotes') run(paintEmotes)();
}

// ---------- Skin de la cuenta en las vistas previas ----------
async function refreshSkin() {
  if (!acc.active || skinKey === acc.active) return;
  skinKey = acc.active;
  try { const sk = await api.skin(); if (sk) { await Viewer.setSkin(sk.data, sk.slim); if (cosViewer) showWardrobe(); } } catch {}
  prewarm();
}
// Prepara en segundo plano las miniaturas de todos los cosmeticos (con tu skin) para que equiparse no tenga que dibujar nada.
let warmId = 0;
async function prewarm() {
  const id = ++warmId;
  try {
    await new Promise(r => setTimeout(r, 1500));
    const c = closet || await api.wardrobe(); if (!closet) closet = c;
    const todo = c.items.filter(i => (i.cubes && i.cubes.length) || i.particle);
    for (let k = 0; k < todo.length; k += 4) {
      if (id !== warmId) return; // la skin cambio: se vuelve a empezar
      for (const i of todo.slice(k, k + 4)) { thumb3d(i); thumb3d(i, 96); }
      await new Promise(r => setTimeout(r, 25));
    }
  } catch {}
}

// ---------- Mods (por version) ----------
function modRow(ic, title, text, off, ...buttons) {
  const img = ic && ic.startsWith('https://cdn.modrinth.com/') ? el('img', { src: ic, className: 'icon', alt: '' }) : el('div', { className: 'icon', textContent: title[0].toUpperCase() });
  return el('div', { className: 'modRow' + (off ? ' off' : '') }, img, el('div', { className: 'info' }, el('b', { textContent: title }), el('small', { textContent: text })), ...buttons);
}
// Nombre legible cuando el mod se puso a mano y no hay ficha: quita .jar, la version y el loader del nombre del archivo.
function prettyName(file) {
  const base = String(file).replace(/\.disabled$/, '').replace(/\.jar$/, '');
  const words = base.split(/[-_+ ]+/).filter(w => w && !/^(mc)?\d[\w.]*$/i.test(w) && !/^(fabric|forge|quilt|mc|universal|all)$/i.test(w));
  const name = (words.length ? words : [base]).join(' ');
  return name.replace(/([a-z])([A-Z])/g, '$1 $2').replace(/^./, x => x.toUpperCase());
}
function modTarget() {
  const v = curVersion(), lo = s.loader !== 'vanilla' && v.loaders.includes(s.loader) ? s.loader : (v.loaders.find(l => l !== 'vanilla') || 'fabric');
  modSel = { version: v.id, loader: lo };
  ex.version = v.id;
  return all.filter(x => x.loaders.some(l => l !== 'vanilla'));
}
const CATS = {
  mod: ['adventure', 'decoration', 'economy', 'equipment', 'food', 'game-mechanics', 'library', 'magic', 'management', 'minigame', 'mobs', 'optimization', 'social', 'storage', 'technology', 'transportation', 'utility', 'worldgen'],
  resourcepack: ['combat', 'cursed', 'decoration', 'environment', 'equipment', 'fonts', 'gui', 'items', 'locale', 'models', 'realistic', 'simplistic', 'themed', 'tweaks', 'utility', 'vanilla-like', '16x', '32x', '64x', '128x'],
  shader: ['cartoon', 'cursed', 'fantasy', 'realistic', 'semi-realistic', 'vanilla-like', 'atmosphere', 'bloom', 'colored-lighting', 'foliage', 'path-tracing', 'reflections'],
  datapack: ['adventure', 'cursed', 'decoration', 'economy', 'equipment', 'food', 'game-mechanics', 'library', 'magic', 'management', 'minigame', 'mobs', 'optimization', 'social', 'storage', 'technology', 'transportation', 'utility', 'worldgen']
};
const ex = { type: 'mod', sort: 'downloads', cats: new Set(), version: null, offset: 0 };
const catName = c => c.replace(/-/g, ' ').replace(/^./, x => x.toUpperCase());
const fmtNum = n => n >= 1e6 ? (n / 1e6).toFixed(1) + 'M' : n >= 1e3 ? (n / 1e3).toFixed(1) + 'K' : String(n);
async function paintMods() {
  const modable = modTarget();
  $('#modsFor').textContent = t('mods.for', modSel.version, NAMES[modSel.loader]);
  const explore = modTab === 'explore';
  $('#tabInstalled').className = 'chipBtn' + (!explore ? ' on' : ''); $('#tabExplore').className = 'chipBtn' + (explore ? ' on' : '');
  $('#modType').hidden = $('#modSort').hidden = $('#query').hidden = $('#search').hidden = !explore;
  $('#add').hidden = $('#folder').hidden = explore;
  $('#modFilters').hidden = !explore;
  document.querySelector('.exploreWrap').classList.toggle('withFilters', explore);
  if (!explore) {
    const list = await api.mods(modSel.version, modSel.loader);
    $('#modList').replaceChildren(...(list.length ? list.map(m => modRow(m.icon, m.title || prettyName(m.file), (m.ver ? `v${m.ver} · ` : '') + (m.desc || t('mods.manual')), !m.enabled,
      el('button', { className: 'soft', textContent: m.enabled ? t('mods.disable') : t('mods.enable'), onclick: run(async () => { await api.toggleMod(modSel.version, modSel.loader, m.file); paintMods(); }) }),
      el('button', { className: 'soft', textContent: t('mods.remove'), onclick: run(async () => { await api.removeMod(modSel.version, modSel.loader, m.file); paintMods(); }) }))) : [el('p', { className: 'muted', textContent: t('mods.none') })]));
    return;
  }
  $('#modType').replaceChildren(...['mod', 'resourcepack', 'shader', 'datapack'].map(k => el('option', { value: k, textContent: t('mods.t.' + k), selected: ex.type === k })));
  $('#modSort').replaceChildren(...['downloads', 'relevance', 'updated', 'newest'].map(k => el('option', { value: k, textContent: t('mods.s.' + k), selected: ex.sort === k })));
  $('#modType').onchange = e => { ex.type = e.target.value; ex.cats.clear(); ex.offset = 0; run(paintMods)(); };
  $('#modSort').onchange = e => { ex.sort = e.target.value; ex.offset = 0; run(paintMods)(); };
  $('#catChips').replaceChildren(...CATS[ex.type].map(c => el('button', { className: 'chipBtn' + (ex.cats.has(c) ? ' on' : ''), textContent: catName(c), onclick: () => { ex.cats.has(c) ? ex.cats.delete(c) : ex.cats.add(c); ex.offset = 0; run(paintMods)(); } })));
  await findMods(false);
}
let installedTitles = new Set(), searchTimer = 0;
// Pregunta en que version de Minecraft instalar y ofrece solo las versiones donde el mod existe.
function chooseTarget(title, gv) {
  const ok = all.filter(v => v.loaders.some(l => l !== 'vanilla') && (!gv || !gv.length || gv.includes(v.id)));
  if (!ok.length) return Promise.resolve(null);
  let sel = ok.find(v => v.id === modSel.version) || ok[0];
  return new Promise(res => {
    const dlg = $('#verPick');
    const paint = () => $('#vpChips').replaceChildren(...ok.map(v => el('button', { className: 'chipBtn' + (sel.id === v.id ? ' on' : ''), textContent: v.id, onclick: () => { sel = v; paint(); } })));
    $('#vpTitle').textContent = t('mods.pickTitle', title);
    paint();
    let done = false;
    const fin = v => { if (done) return; done = true; dlg.close(); res(v); };
    $('#vpOk').onclick = () => fin({ version: sel.id, loader: modSel.loader !== 'vanilla' && sel.loaders.includes(modSel.loader) ? modSel.loader : (sel.loaders.find(l => l !== 'vanilla') || 'fabric') });
    $('#vpCancel').onclick = () => fin(null);
    dlg.oncancel = () => { done = true; res(null); };
    dlg.showModal();
  });
}
async function findMods(append) {
  try { installedTitles = new Set((await api.mods(modSel.version, modSel.loader)).map(m => String(m.title || '').toLowerCase())); } catch { installedTitles = new Set(); }
  const r = await api.search({ type: ex.type, query: $('#query').value, version: ex.version, categories: [...ex.cats], sort: ex.sort, offset: ex.offset });
  // Tarjetas grandes (como CurseForge/Modrinth): icono, nombre, autor, descripcion, categorias, descargas, actualizado y botones.
  const ago = d => { const m = Math.max(1, Math.round((Date.now() - new Date(d).getTime()) / 60000)); return m < 60 ? t('ago.min', m) : m < 1440 ? t('ago.h', Math.round(m / 60)) : m < 43200 ? t('ago.d', Math.round(m / 1440)) : t('ago.mo', Math.round(m / 43200)); };
  const rows = r.hits.map(h => {
    const install = el('button', { className: 'primary inst', onclick: run(async () => {
      const tg = await chooseTarget(h.title, h.versions); if (!tg) return;
      toast(t('mods.installing', h.title));
      const where = await api.install(tg.version, tg.loader, h.project_id, ex.type);
      toast(typeof where === 'string' ? t('mods.noWorld', where) : t('mods.installedOk', h.title));
    }) }, '⤓ ', t('mods.install'));
    const ic = h.icon_url && h.icon_url.startsWith('https://cdn.modrinth.com/') ? el('img', { src: h.icon_url, className: 'bigIcon', alt: '' }) : el('div', { className: 'bigIcon', textContent: (h.title || '?')[0].toUpperCase() });
    const has = ex.type === 'mod' && installedTitles.has(String(h.title).toLowerCase());
    const row = el('div', { className: 'modCard click' }, ic,
      el('div', { className: 'mcInfo' }, el('div', { className: 'mcTitle' }, el('b', { textContent: h.title }), has ? el('span', { className: 'tag ok', textContent: t('mods.has') }) : null),
        el('small', { className: 'mcDesc', textContent: h.description }),
        el('div', { className: 'mcMeta' }, h.author ? el('span', { className: 'mcAuthor' }, el('i', { className: 'mini', textContent: String(h.author)[0].toUpperCase() }), h.author) : null,
          ...(h.categories || []).filter(c => !['fabric', 'forge', 'neoforge', 'quilt'].includes(c)).slice(0, 3).map(c => el('span', { className: 'mcTag', textContent: catName(c) })))),
      el('div', { className: 'mcSide' }, el('small', { className: 'muted', textContent: '⤓ ' + fmtNum(h.downloads || 0) + (h.date_modified ? ' · ⏱ ' + ago(h.date_modified) : '') }),
        el('div', { className: 'row' }, el('button', { className: 'soft', textContent: '👁 ' + t('mods.view'), onclick: () => openDetail(h) }), install)));
    row.onclick = e => { if (!e.target.closest('button')) openDetail(h); };
    return row;
  });
  const more = r.hits.length >= 20 ? [el('button', { className: 'soft', textContent: t('mods.more'), onclick: run(async () => { ex.offset += 20; const keep = [...$('#modList').children].filter(n => !n.classList.contains('moreBtn')); $('#modList').replaceChildren(...keep); await findMods(true); }) })] : [];
  more.forEach(b => b.classList.add('moreBtn'));
  if (append) { [...$('#modList').querySelectorAll('.moreBtn')].forEach(n => n.remove()); $('#modList').append(...rows, ...more); }
  else $('#modList').replaceChildren(...(rows.length ? [...rows, ...more] : [el('p', { className: 'muted', textContent: t('mods.noResults') })]));
}

// ---------- Cosmeticos y emotes (3D, con tu skin) ----------
const wornItems = () => Object.values(s.equipped).filter(Boolean).map(id => closet.items.find(i => i.id === id)).filter(Boolean);
function refreshLook() {
  const items = wornItems(), aura = items.find(i => i.particle);
  cosViewer.set({ items, aura: aura ? aura.color : null });
  queueSheets();
}
let cosCat = '', cosQ = '';
function showWardrobe() {
  const cats = (closet.cats || []).filter(c => closet.items.some(i => i.cat === c.id));
  const inTab = (i, id) => !id || (id === '@free' ? i.tier === 'free' : id === '@code' ? i.tier !== 'free' : i.cat === id);
  const tabs = [{ id: '', name: 'Todo' }, ...cats].filter(c => !c.id || closet.items.some(i => inTab(i, c.id)));
  $('#slots').replaceChildren(...tabs.map(c => el('button', { className: 'chipBtn' + (c.id === cosCat ? ' on' : ''), onclick: () => { cosCat = c.id; showWardrobe(); } },
    TN(c.name), el('small', { textContent: ' ' + closet.items.filter(i => inTab(i, c.id)).length }))));
  const q = cosQ.trim().toLowerCase();
  const list = closet.items.filter(i => inTab(i, cosCat) && (!q || TN(i.name, i.tr).toLowerCase().includes(q)));
  $('#items').replaceChildren(...(list.length ? list.map(i => {
    const on = s.equipped[i.slot] === i.id;
    const view = (i.cubes && i.cubes.length) || i.particle ? el('img', { src: thumb3d(i), alt: TN(i.name, i.tr) }) : el('div', { className: 'ico', textContent: '📦' });
    const c = el('div', { className: 'itemCard click' + (on ? ' worn' : '') + (i.locked ? ' locked' : '') }, view, el('span', { textContent: TN(i.name, i.tr) }),
      on ? el('i', { className: 'tick', textContent: '✓' }) : null, i.locked ? el('i', { className: 'lockBadge', textContent: '🔒' }) : null);
    c.onclick = () => {
      if (i.locked) { toast(t('cos.locked')); return; }
      if (on) delete s.equipped[i.slot];
      else {
        // espalda y capa no van juntas; un casco que tapa la cara quita lo de la cara (y al reves)
        const catOf = id => (closet.items.find(x => x.id === id) || {}).cat;
        s.equipped[i.slot] = i.id;
        if (i.slot === 'back') delete s.equipped.cape;
        if (i.slot === 'cape') delete s.equipped.back;
        const helmet = id => /^(casco|vikingo|samurai|tricornio)/.test(String(id || ''));
        if (i.slot === 'hat' && helmet(i.id)) delete s.equipped.face;
        if (i.slot === 'face' && s.equipped.hat && helmet(s.equipped.hat)) delete s.equipped.hat;
      }
      slot = i.slot; save(); showWardrobe(); refreshLook();
    };
    return c;
  }) : [el('p', { className: 'muted', textContent: t('mods.noResults') })]));
  refreshLook();
}
// Imagenes 3D para el juego: tu outfit girando y cada emote (animado y en pose fija) con tu skin y tus cosmeticos.
// El launcher las dibuja y el mod las muestra, asi se ven igual en todas las versiones de Minecraft.
let sheetTimer = 0, sheetBusy = false, sheetAgain = false, outTimer = 0;
function queueSheets() { clearTimeout(sheetTimer); sheetTimer = setTimeout(() => sendSheets().catch(() => {}), 2500); queueOutfit(); }
// El outfit (lo que ves girar en el menu del juego) se vuelve a dibujar casi al instante, aparte del resto: asi el preview del juego se actualiza al equipar.
function queueOutfit() { clearTimeout(outTimer); outTimer = setTimeout(() => sendOutfit().catch(e => { try { console.error('outfit', e); api.log && api.log('preview: ' + e.message); } catch {} }), 60); }
const equippedItems = c => Object.values(s.equipped || {}).map(id => c.items.find(i => i.id === id)).filter(i => i && i.cubes && i.cubes.length);
async function sendOutfit() {
  const c = closet || await api.wardrobe(); closet = c;
  try { await refreshSkin(); } catch {}
  const items = equippedItems(c);
  // el encuadre se ajusta a lo ancho de lo que llevas (alas grandes ya no se salen del cuadro)
  let ext = 0;
  for (const i of items) for (const q of i.cubes) { if (q.poly) for (let k = 0; k < 12; k += 3) ext = Math.max(ext, Math.abs(q.poly[k])); else ext = Math.max(ext, Math.abs(q.from[0]), Math.abs(q.to[0])); }
  const size = Math.max(50, (2 * ext + 8) * 190 / 128);
  await api.thumbs({ 'sheet-outfit': viewerSheet({ items, frames: 24, cols: 6, fw: 192, fh: 285, spin: true, size, cy: 20 }) });
}
async function sendSheets() {
  if (sheetBusy) { sheetAgain = true; return; }
  sheetBusy = true;
  try {
    const c = closet || await api.wardrobe(); closet = c;
    const items = equippedItems(c);
    try { await refreshSkin(); } catch {}
    const list = emoteList.length ? emoteList : await api.emotes();
    for (let i = 0; i < list.length; i += 3) {
      const o = {};
      for (const e of list.slice(i, i + 3)) {
        o['emo-' + e.id] = viewerEmoteStill(e, items);
        // La hoja animada (12 cuadros) solo se dibuja para los emotes de la rueda: hacerla para todos tardaba segundos cada vez que te equipabas algo.
        if ((s.emotes || []).includes(e.id)) o['sheet-emo-' + e.id] = viewerSheet({ items, emote: e, frames: 12, cols: 4, fw: 192, fh: 255 });
      }
      await api.thumbs(o);
      await new Promise(r => setTimeout(r, window.BONTH_GAME ? 150 : 40)); // deja respirar a la interfaz (y al juego) entre tandas
    }
  } finally { sheetBusy = false; if (sheetAgain) { sheetAgain = false; queueSheets(); } }
}
async function sendThumbs() {
  // fotos del armario del juego: 256 px (antes 96 y se veian pixeladas); las capas, solas y en diagonal como en la tienda
  try { const c = closet || await api.wardrobe(); const o = {}; for (const i of c.items) if ((i.cubes && i.cubes.length) || i.particle) o[i.id] = i.slot === 'cape' && window.capeThumb3d ? capeThumb3d(i, 256) : thumb3d(i, 256); await api.thumbs(o); } catch {}
  queueSheets();
}
async function paintCosmetics() {
  closet = await api.wardrobe(); await refreshSkin(); sendThumbs();
  if (!cosViewer) { cosViewer = new Viewer($('#cosCanvas'), { interactive: true, focus: { cy: 20, size: 58 } }); cosViewer.start(); }
  showWardrobe();
}
let hoverViewer = null, hoverCv = null, emoCat = '';
let pvBox = null, pvCv = null, pvViewer = null, pvName = null;
const EMO_CATS = [['', 'Todos'], ['navidad', 'Navidad']];
const wheelMax = () => (Number(s.wheelMax) === 16 ? 16 : 8); // 16 espacios con Bonth+
function wheelSlots() {
  let a = Array.isArray(s.wheelSlots) ? s.wheelSlots.slice(0, wheelMax()) : [];
  while (a.length < wheelMax()) a.push('');
  a = a.map(x => (s.emotes.includes(x) ? x : ''));
  for (const id of s.emotes) if (!a.includes(id)) { const k = a.indexOf(''); if (k >= 0) a[k] = id; }
  return a;
}
function setWheel(a) { s.wheelSlots = a; s.emotes = a.filter(Boolean); save(); run(paintEmotes)(); }
async function paintEmotes() {
  emoteList = await api.emotes(); await refreshSkin();
  if (!emoViewer) { emoViewer = new Viewer($('#emoCanvas'), { interactive: true, auto: false, yaw: 0.45, focus: { cy: 20, size: 58 } }); emoViewer.start(); }
  if (!hoverViewer) { hoverCv = document.createElement('canvas'); hoverCv.width = 170; hoverCv.height = 230; hoverCv.className = 'emoLive'; hoverViewer = new Viewer(hoverCv, { auto: false, yaw: 0.6, focus: { cy: 20, size: 47 } }); hoverViewer.start(); }
  s.emotes = s.emotes.filter(id => emoteList.some(e => e.id === id));
  const ws = wheelSlots(); s.wheelSlots = ws;
  $('#wheelCount').textContent = t('emo.wheel', s.emotes.length);
  const byId = id => emoteList.find(e => e.id === id);
  // Rueda: 8 espacios donde se sueltan los emotes (o se cambian de sitio entre si)
  $('#wheelStrip').replaceChildren(...ws.map((id, i) => {
    const e = id && byId(id);
    const sl = el('div', { className: 'wslot' + (e ? ' full' : '') }, el('small', { textContent: String(i + 1) }),
      e ? el('img', { src: emoteThumb(e), alt: '' }) : el('span', { className: 'wempty', textContent: '+' }), e ? el('b', { textContent: TN(e.name, e.tr) }) : null);
    if (e) { sl.draggable = true; sl.ondragstart = ev => ev.dataTransfer.setData('text/plain', 'slot:' + i);
      sl.append(el('button', { className: 'x', textContent: '✕', onclick: ev => { ev.stopPropagation(); const a = ws.slice(); a[i] = ''; setWheel(a); } })); }
    sl.ondragover = ev => { ev.preventDefault(); sl.classList.add('over'); }; sl.ondragleave = () => sl.classList.remove('over');
    sl.ondrop = ev => {
      ev.preventDefault(); const d = (ev.dataTransfer.getData('text/plain') || '').split(':'), a = ws.slice();
      if (d[0] === 'slot') { const f = +d[1]; [a[f], a[i]] = [a[i], a[f]]; }
      else if (d[0] === 'emo') { const m = byId(d[1]); if (!m || m.locked) return; const o = a.indexOf(d[1]); if (o >= 0) a[o] = ''; a[i] = d[1]; }
      setWheel(a);
    };
    return sl;
  }));
  // Categorias
  $('#emoCats').replaceChildren(...EMO_CATS.filter(([id]) => !id || emoteList.some(e => e.cat === id)).map(([id, name]) => el('button', { className: 'chipBtn' + (id === emoCat ? ' on' : ''), onclick: () => { emoCat = id; run(paintEmotes)(); } },
    TN(name), el('small', { textContent: ' ' + emoteList.filter(e => !id || e.cat === id).length }))));
  $('#emoGrid').replaceChildren(...emoteList.filter(e => !emoCat || e.cat === emoCat).map(e => {
    const on = s.emotes.includes(e.id);
    const stage = el('div', { className: 'emoStage' }, el('img', { src: emoteThumb(e), alt: TN(e.name, e.tr) }));
    const card = el('div', { className: 'itemCard emoCard click' + (on ? ' worn' : '') + (e.locked ? ' locked' : '') }, stage, el('b', { textContent: TN(e.name, e.tr) }),
      on ? el('i', { className: 'tick', textContent: '✓' }) : null, e.locked ? el('i', { className: 'lockBadge', textContent: '🔒' }) : null);
    card.draggable = !e.locked; card.ondragstart = ev => ev.dataTransfer.setData('text/plain', 'emo:' + e.id);
    // Al pasar el mouse el personaje hace el emote en la propia tarjeta; clic = a la rueda (o fuera); arrastra a un espacio
    card.onmouseenter = () => { hoverViewer.set({ emote: e, items: e.prop ? [{ cubes: e.prop }] : [] }); stage.replaceChildren(hoverCv); };
    card.onmouseleave = () => { if (hoverCv.parentNode === stage) stage.replaceChildren(el('img', { src: emoteThumb(e), alt: TN(e.name, e.tr) })); };
    card.onclick = () => {
      emoViewer.set({ emote: e, items: e.prop ? [{ cubes: e.prop }] : [] }); $('#emoName').textContent = TN(e.name, e.tr);
      if (e.locked) { toast(t('cos.locked')); return; }
      const a = ws.slice();
      if (on) a[a.indexOf(e.id)] = ''; else { const k = a.indexOf(''); if (k < 0) { toast(t('emo.full')); return; } a[k] = e.id; }
      setWheel(a);
    };
    return card;
  }));
}

// ---------- Ajustes ----------
const SET_TABS = ['game', 'accounts', 'look', 'codes', 'about'];
function card(...kids) { return el('div', { className: 'setCard' }, ...kids); }
function slider(label, key, min, max, fmt = v => v) {
  const val = el('b', { textContent: fmt(s[key]) }), inp = el('input', { type: 'range', min, max, step: key === 'volume' || key === 'gameVolume' || key === 'emoteVolume' ? 0.05 : 1, value: s[key] });
  inp.oninput = () => { s[key] = +inp.value; val.textContent = fmt(s[key]); save(); if (key === 'volume') applyVolume(); };
  return el('label', {}, el('span', {}, `${label}: `, val), inp);
}
function check(label, key, after) { const c = el('input', { type: 'checkbox', checked: !!s[key] }); c.onchange = () => { s[key] = c.checked; save(); after && after(); }; return el('label', { className: 'inline' }, c, ' ', label); }
async function paintSettings() {
  $('#setTabs').replaceChildren(...SET_TABS.map(id => el('button', { className: id === setTab ? 'on' : '', textContent: t('set.' + id), onclick: () => { setTab = id; paintSettings(); } })));
  const body = [];
  if (setTab === 'game') {
    const asOn = await api.autostart();
    const asChk = el('input', { type: 'checkbox', checked: !!asOn }); asChk.onchange = async () => { asChk.checked = await api.autostart(asChk.checked); };
    body.push(card(el('label', { className: 'inline' }, asChk, ' ', t('set.autostart'))));
  }
  if (setTab === 'game') body.push(card(check(t('set.emoteSound'), 'emoteSound'), slider(t('set.emoteVolume'), 'emoteVolume', 0, 1, v => Math.round(v * 100) + '%'), slider(t('set.ram'), 'ram', 2, Math.max(2, Math.min(32, Math.floor(ramGb * 0.75))), v => v + ' GB'), el('p', { className: 'help', textContent: t('set.ramInfo', ramGb, Math.min(4, Math.max(2, Math.floor(ramGb / 2)))) })));
  if (setTab === 'accounts') body.push(card(el('h3', { textContent: t('set.msAccounts') }),
    ...acc.list.map(a => el('div', { className: 'friendRow' + (a.uuid === acc.active ? ' online' : '') }, headImg(a.name), el('div', { className: 'info' }, el('b', { textContent: a.name }), el('small', { textContent: a.uuid === acc.active ? t('acct.inUse') : t('acct.saved') })),
      a.uuid === acc.active ? null : el('button', { className: 'soft', textContent: t('acct.use'), onclick: run(async () => paintAccounts(await api.switchAccount(a.uuid))) }), el('button', { className: 'x', textContent: '✕', onclick: run(async () => paintAccounts(await api.removeAccount(a.uuid))) }))),
    el('button', { className: 'primary', textContent: t('acct.addMs'), onclick: run(addAccount) }),
    el('p', { className: 'help', textContent: t('set.msHelp') })));
  if (setTab === 'look') {
    const lang = el('select', {}, ...I18N.LANGS.map(([c, n]) => el('option', { value: c, textContent: n, selected: c === I18N.lang })));
    lang.onchange = async () => { I18N.set(lang.value); s.lang = lang.value; await api.save(s); location.reload(); };
    body.push(card(el('label', {}, el('span', { textContent: t('set.language') }), lang), el('h3', { textContent: t('set.color') }), colorRow(),
      XMAS ? check(t('set.snow'), 'snow') : null, check(t('set.loadMusic'), 'loadMusic'), check(t('set.ambient'), 'ambient', () => applyAmbient()), slider(t('set.volume'), 'volume', 0, 1, v => Math.round(v * 100) + '%'), el('h3', { textContent: t('set.gameMusic') }), check(t('set.gameMusicOn'), 'gameMusic'), slider(t('set.gameVolume'), 'gameVolume', 0, 1, v => Math.round(v * 100) + '%')));
  }
  if (setTab === 'codes') body.push(...await codesCards());
  if (setTab === 'about') body.push(card(el('h3', { textContent: 'Bonth Client' }), el('p', { className: 'muted', textContent: t('set.version', $('#appVer').textContent.replace('v', '')) }), el('p', { className: 'help', textContent: t('set.aboutText') }),
    el('button', { className: 'soft', textContent: t('set.logs'), onclick: run(() => api.openLogs(s.version, s.loader)) })));
  $('#setBody').replaceChildren(...body);
}


// ---------- Selector de color (cuadro de saturacion/brillo, barra de tono y HEX / RGB / HSL) ----------
const hsv2rgb = (h, sv, v) => { const f = n => { const k = (n + h / 60) % 6; return v - v * sv * Math.max(0, Math.min(k, 4 - k, 1)); }; return [f(5), f(3), f(1)].map(x => Math.round(x * 255)); };
const rgb2hsv = (r, g, b) => { r /= 255; g /= 255; b /= 255; const mx = Math.max(r, g, b), mn = Math.min(r, g, b), d = mx - mn; let h = 0; if (d) h = mx === r ? ((g - b) / d) % 6 : mx === g ? (b - r) / d + 2 : (r - g) / d + 4; return [(h * 60 + 360) % 360, mx ? d / mx : 0, mx]; };
const rgb2hsl = (r, g, b) => { r /= 255; g /= 255; b /= 255; const mx = Math.max(r, g, b), mn = Math.min(r, g, b), l = (mx + mn) / 2, d = mx - mn; const sl = d ? d / (1 - Math.abs(2 * l - 1)) : 0; return [Math.round(rgb2hsv(r * 255, g * 255, b * 255)[0]), Math.round(sl * 100), Math.round(l * 100)]; };
const hexOfRgb = a => '#' + a.map(x => Math.max(0, Math.min(255, x | 0)).toString(16).padStart(2, '0')).join('');
function colorPicker() {
  const rgb0 = [1, 3, 5].map(i => parseInt(s.accent.slice(i, i + 2), 16));
  let [h, sv, v] = rgb2hsv(...rgb0);
  const prev = el('div', { className: 'pkPrev' }), sq = el('div', { className: 'pkSV' }, el('i', { className: 'w' }), el('i', { className: 'b' })), dot = el('i', { className: 'pkDot' }); sq.append(dot);
  const hue = el('div', { className: 'pkHue' }), hdot = el('i', { className: 'pkDot' }); hue.append(hdot);
  const fHex = el('input', { maxLength: 7 }), fRgb = el('input'), fHsl = el('input');
  const presets = el('div', { className: 'pkPresets' }, ...ACCENTS.map(c => { const b = el('button', { onclick: () => setHex(c) }); b.style.background = c; b.dataset.c = c; return b; }));
  let tmr = 0;
  const paint = (skip) => {
    const rgb = hsv2rgb(h, sv, v), hex = hexOfRgb(rgb);
    prev.style.background = hex; sq.style.background = `hsl(${h},100%,50%)`;
    dot.style.left = sv * 100 + '%'; dot.style.top = (1 - v) * 100 + '%'; dot.style.background = hex;
    hdot.style.left = h / 360 * 100 + '%'; hue.style.setProperty('--pkc', `hsl(${h},100%,50%)`);
    if (skip !== 'hex') fHex.value = hex; if (skip !== 'rgb') fRgb.value = rgb.join(', '); if (skip !== 'hsl') fHsl.value = rgb2hsl(...rgb).map((x, i) => i ? x + '%' : x + '°').join(', ');
    presets.querySelectorAll('button').forEach(b => b.classList.toggle('on', b.dataset.c === hex));
    s.accent = hex; applyAccent(); clearTimeout(tmr); tmr = setTimeout(save, 300);
  };
  const setHex = hex => { if (!/^#[0-9a-f]{6}$/i.test(hex)) return; [h, sv, v] = rgb2hsv(...[1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16))); paint(); };
  const drag = (elm, fn) => elm.onpointerdown = e => { elm.setPointerCapture(e.pointerId); const mv = ev => { const r = elm.getBoundingClientRect(); fn(Math.max(0, Math.min(1, (ev.clientX - r.left) / r.width)), Math.max(0, Math.min(1, (ev.clientY - r.top) / r.height))); paint(); }; mv(e); elm.onpointermove = mv; elm.onpointerup = () => { elm.onpointermove = null; }; };
  drag(sq, (x, y) => { sv = x; v = 1 - y; }); drag(hue, x => { h = Math.min(359.9, x * 360); });
  fHex.oninput = () => { let x = fHex.value.trim(); if (!x.startsWith('#')) x = '#' + x; if (/^#[0-9a-f]{6}$/i.test(x)) { [h, sv, v] = rgb2hsv(...[1, 3, 5].map(i => parseInt(x.slice(i, i + 2), 16))); paint('hex'); } };
  fRgb.oninput = () => { const m = fRgb.value.match(/\d+/g); if (m && m.length >= 3) { [h, sv, v] = rgb2hsv(...m.slice(0, 3).map(n => Math.min(255, +n))); paint('rgb'); } };
  fHsl.oninput = () => { const m = fHsl.value.match(/\d+/g); if (m && m.length >= 3) { const [hh, ss, ll] = m.map(Number), sl = ss / 100, l = ll / 100, vv = l + sl * Math.min(l, 1 - l); h = hh % 360; v = vv; sv = vv ? 2 * (1 - l / vv) : 0; paint('hsl'); } };
  const wrap = el('div', { className: 'picker' }, el('div', { className: 'pkTop' }, prev, sq), hue,
    el('div', { className: 'pkFields' }, el('label', {}, 'HEX', fHex), el('label', {}, 'RGB', fRgb), el('label', {}, 'HSL', fHsl)), presets);
  paint();
  return wrap;
}

// Fila de ajustes: muestra el color actual y abre el selector en una ventanita.
function colorRow() {
  const sw = el('span', { className: 'colorNow' }), hexL = el('code', { textContent: s.accent });
  sw.style.background = s.accent;
  const open = () => {
    const d = el('dialog', { className: 'colorDlg' });
    d.append(el('h3', { textContent: t('set.colorTitle') }), el('p', { className: 'help', textContent: t('set.colorHelp') }), colorPicker(),
      el('div', { className: 'row end' }, el('button', { className: 'soft', textContent: t('set.colorReset'), onclick: () => { s.accent = DEFAULTS.accent; applyAccent(); save(); d.close(); open(); } }), el('button', { className: 'primary', textContent: t('set.colorDone'), onclick: () => d.close() })));
    d.onclose = () => { d.remove(); sw.style.background = s.accent; hexL.textContent = s.accent; };
    document.body.append(d); d.showModal();
  };
  return el('div', { className: 'colorRow' }, sw, el('div', { className: 'grow' }, el('b', { textContent: t('set.colorNow') }), el('br'), hexL), el('button', { className: 'primary', textContent: t('set.colorChange'), onclick: open }));
}

// ---------- Codigos: reclamar (todos) y crear (solo el owner) ----------
const CODE_ERR = { 'codigo invalido': 'codes.invalid', 'ya lo reclamaste': 'codes.used', 'codigo agotado': 'codes.gone', 'demasiados intentos': 'codes.many', 'elige al menos un cosmetico o emote': 'codes.pick' };
const codeErr = m => (CODE_ERR[m] ? t(CODE_ERR[m]) : m);
async function codesCards() {
  const g = await api.grants();
  if (g && !g.error) { s.unlocked = { items: g.items || [], emotes: g.emotes || [] }; save(); }
  const owner = !!(g && g.owner), out = [];
  const inp = el('input', { className: 'codeInput', placeholder: t('codes.ph'), maxLength: 40 });
  const claim = async () => {
    const r = await api.claim(inp.value);
    if (r.error) { toast(codeErr(r.error)); return; }
    s.unlocked = r.unlocked; if (typeof r.balance === 'number') s.coins = r.balance; save(); inp.value = ''; paintCoins();
    toast(r.coins ? t('codes.okCoins', r.coins, (r.items || []).length + (r.emotes || []).length) : t('codes.ok', (r.items || []).length + (r.emotes || []).length));
    closet = null; emoteList = [];
  };
  inp.onkeydown = e => { if (e.key === 'Enter') run(claim)(); };
  out.push(card(el('h3', { textContent: t('codes.title') }), el('p', { className: 'help', textContent: t('codes.help') }),
    el('div', { className: 'row' }, inp, el('button', { className: 'primary', textContent: t('codes.claim'), onclick: run(claim) }))));
  if (!owner) return out;
  // ----- Owner: solo ver. Los codigos y las monedas se crean en admin.json (archivo del owner), nunca desde el launcher. -----
  const listBox = el('div', { className: 'codeList' });
  const r = await api.codesList();
  listBox.replaceChildren(...((r && r.codes) || []).map(c => el('div', { className: 'friendRow' }, el('div', { className: 'info' }, el('b', { textContent: c.code }),
    el('small', { textContent: t('codes.row2', c.items.length, c.emotes.length, c.coins || 0, c.used, c.max || '∞') })),
    el('button', { className: 'soft', textContent: t('codes.copy'), onclick: () => { try { navigator.clipboard.writeText(c.code); } catch {} toast('OK'); } }))));
  out.push(card(el('h3', { textContent: t('codes.owner') }), el('p', { className: 'help', textContent: t('codes.fileHelp') }), listBox));
  // ----- Owner: quien tiene Bonth Client (conectados primero) -----
  const u = await api.adminUsers(), ago = ms => { const m = Math.round((Date.now() - ms) / 60000); return m < 60 ? t('users.min', m) : m < 1440 ? t('users.h', Math.round(m / 60)) : t('users.d', Math.round(m / 1440)); };
  const q = el('input', { className: 'codeInput', placeholder: t('users.search') }), box = el('div', { className: 'codeList userList' });
  const draw = () => { const f = q.value.trim().toLowerCase(); box.replaceChildren(...((u && u.users) || []).filter(x => !f || x.name.toLowerCase().includes(f)).map(x => el('div', { className: 'friendRow' + (x.online ? ' online' : '') }, headImg(x.name),
    el('div', { className: 'info' }, el('b', { textContent: x.name }), el('small', { textContent: (x.online ? '● ' + t('users.online') + (x.playing ? ' · ' + x.playing : '') : t('users.last', ago(x.last))) + ' · ' + t('users.since', new Date(x.first).toLocaleDateString()) })),
    el('span', { className: 'priceTag' }, coin(), el('b', { textContent: fmtCoins(x.coins) })),
    el('button', { className: 'soft', textContent: t('codes.copy'), onclick: () => { try { navigator.clipboard.writeText(x.name); } catch {} toast('OK'); } })))); };
  q.oninput = draw; draw();
  out.push(card(el('h3', { textContent: t('users.title', (u && u.total) || 0, (u && u.online) || 0) }), el('p', { className: 'help', textContent: u && u.error ? u.error : t('users.help') }), q, box));
  return out;
}

// ---------- Tienda (Bonth Coins) ----------
// Precios, packs y secciones vienen del servidor (store.json): se cambian sin actualizar el launcher. La compra la valida el servidor.
const COIN_SVG = '<svg viewBox="0 0 32 32" class="coinSvg"><defs><radialGradient id="cg" cx="38%" cy="32%" r="75%"><stop offset="0" stop-color="#fff4b8"/><stop offset=".45" stop-color="#ffcf3f"/><stop offset="1" stop-color="#c98a0c"/></radialGradient><linearGradient id="cr" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffe27a"/><stop offset="1" stop-color="#9a6206"/></linearGradient></defs><circle cx="16" cy="16" r="15" fill="url(#cr)"/><circle cx="16" cy="16" r="12.2" fill="url(#cg)"/><circle cx="16" cy="16" r="12.2" fill="none" stroke="#b07a08" stroke-width=".8" stroke-dasharray="1.6 1.4"/><path d="M12 9.2h5.3c2.5 0 3.9 1.2 3.9 3.1 0 1.3-.7 2.2-1.8 2.6 1.5.3 2.4 1.4 2.4 2.9 0 2.2-1.6 3.6-4.3 3.6H12z M14.6 11.3v3.1h2.3c1.1 0 1.7-.6 1.7-1.6 0-.9-.6-1.5-1.7-1.5z M14.6 16.4v3.3h2.6c1.2 0 1.9-.6 1.9-1.7 0-1-.7-1.6-1.9-1.6z" fill="#8a5300" fill-rule="evenodd"/><path d="M12.4 9.6h5c2.2 0 3.4 1 3.4 2.6" fill="none" stroke="#fff6c8" stroke-width=".6" opacity=".7"/></svg>';
const coin = (cls = '') => { const sp = document.createElement('span'); sp.className = 'coin ' + cls; sp.innerHTML = COIN_SVG; return sp; };
const fmtCoins = n => Number(n || 0).toLocaleString(I18N.lang === 'en' ? 'en-US' : 'es-ES');
let shop = null, shopCat = 'featured', shopViewer = null;
function paintCoins() {
  const pill = $('#coinPill'); if (!pill) return;
  pill.replaceChildren(coin(), el('b', { textContent: fmtCoins(s.coins) }), el('span', { className: 'plus', textContent: '+' }));
  pill.hidden = !logged;
}
const SHOP_CATS = [['featured', 'shop.c.featured'], ['bundles', 'shop.c.bundles'], ['capas', 'shop.c.capes'], ['paises', 'shop.c.countries'], ['sombreros', 'shop.c.hats'], ['emotes', 'shop.c.emotes']];
const trName = (o, base = 'name') => (o[base + '_' + I18N.lang] || o[base] || '');
const shopEntry = id => {
  const b = (shop.bundles || []).find(x => x.id === id);
  if (b) return { kind: 'b', id, name: trName(b), price: b.price, b, items: (b.items || []).map(x => shop.catalog.find(i => i.id === x)).filter(Boolean), emotes: (b.emotes || []).map(x => shop.emoteCatalog.find(e => e.id === x)).filter(Boolean) };
  const it = shop.catalog.find(i => i.id === id); if (it && shop.items[id] !== undefined) return { kind: 'i', id, name: TN(it.name, it.tr), price: shop.items[id], it };
  const e = shop.emoteCatalog.find(x => x.id === id); if (e && shop.emotes[id] !== undefined) return { kind: 'e', id, name: TN(e.name, e.tr), price: shop.emotes[id], e };
  return null;
};
const owns = en => shop.owner || (en.kind === 'i' ? s.unlocked.items.includes(en.id) : en.kind === 'e' ? s.unlocked.emotes.includes(en.id)
  : en.items.every(i => s.unlocked.items.includes(i.id)) && en.emotes.every(e => s.unlocked.emotes.includes(e.id)));
function entryArt(en, big) {
  // capas: solas, de pie y en diagonal sobre un cuadro claro (como en Lunar)
  if (en.kind === 'i' && en.it.slot === 'cape' && window.capeThumb3d) return el('div', { className: 'lightSq' + (big ? ' big' : '') }, el('img', { className: 'art capeArt', src: capeThumb3d(en.it, big ? 300 : 220), alt: '' }));
  if (en.kind === 'i') return el('img', { className: 'art', src: thumb3d(en.it, big ? 300 : 220), alt: '' });
  if (en.kind === 'e') return el('img', { className: 'art emo', src: emoteThumb(en.e, 170, 230), alt: '' });
  const wrap = el('div', { className: 'bundleArt n' + Math.min(4, en.items.length + en.emotes.length) });
  [...en.items.slice(0, 4).map(i => thumb3d(i, 200)), ...en.emotes.slice(0, Math.max(0, 4 - en.items.length)).map(e => emoteThumb(e, 170, 230))].forEach(src => wrap.append(el('img', { src, alt: '' })));
  return wrap;
}
// Bonth+: 15% menos en todo (el servidor cobra lo mismo que se muestra)
// Pack del que ya tienes una parte: pagas solo lo que te falta (el servidor cobra lo mismo), asi no compras doble
function packRest(en) {
  if (!en || en.kind !== 'b' || !(en.price > 0) || !shop || shop.owner) return { price: en ? en.price : 0, have: 0, total: 0 };
  const parts = [...en.items.map(i => ({ have: s.unlocked.items.includes(i.id), w: shop.items[i.id] || 0 })), ...en.emotes.map(e => ({ have: s.unlocked.emotes.includes(e.id), w: (shop.emotes || {})[e.id] || 0 }))];
  const have = parts.filter(x => x.have).length, total = parts.length;
  if (!have || have === total) return { price: en.price, have, total };
  const tw = parts.reduce((a, x) => a + x.w, 0), mw = parts.filter(x => !x.have).reduce((a, x) => a + x.w, 0);
  return { price: Math.ceil(en.price * (tw > 0 ? mw / tw : (total - have) / total)), have, total };
}
const payPrice = en => { const b = packRest(en).price; return b > 0 && shop && shop.discount > 0 && !shop.owner ? Math.ceil(b * (1 - shop.discount)) : b; };
function priceTag(en) {
  if (owns(en)) return el('span', { className: 'priceTag owned', textContent: '✓ ' + t('shop.owned') });
  if (!(en.price > 0)) return el('span', { className: 'priceTag free', textContent: t('shop.free') });
  const rest = packRest(en);
  if (rest.have) return el('span', { className: 'priceTag', title: t('shop.partial', rest.have, rest.total) }, coin(), el('b', { textContent: fmtCoins(payPrice(en)) }), el('s', { textContent: fmtCoins(en.price) }), el('i', { className: 'haveMini', textContent: rest.have + '/' + rest.total + ' ✓' }));
  if (payPrice(en) < en.price) return el('span', { className: 'priceTag plusPrice', title: t('plus.discountTip') }, coin(), el('b', { textContent: fmtCoins(payPrice(en)) }), el('s', { textContent: fmtCoins(en.price) }), el('i', { className: 'plusMini', textContent: 'B+' }));
  const worth = en.kind === 'b' ? [...en.items.map(i => shop.items[i.id] || 0), ...en.emotes.map(e => shop.emotes[e.id] || 0)].reduce((a, b) => a + b, 0) : 0;
  return el('span', { className: 'priceTag' }, coin(), el('b', { textContent: fmtCoins(en.price) }), worth > en.price ? el('s', { textContent: fmtCoins(worth) }) : null);
}
function shopCard(en) {
  const c = el('div', { className: 'shopCard ' + (en.kind === 'b' ? 'bundle' : '') + (owns(en) ? ' have' : '') }, el('div', { className: 'artBox' }, entryArt(en)),
    owns(en) ? el('i', { className: 'ownedTag', textContent: '✓ ' + t('shop.owned') }) : null,
    en.kind === 'i' && en.it.anim ? el('i', { className: 'animTag', textContent: '✦ ' + t('shop.animated') }) : null,
    el('div', { className: 'meta' }, el('span', { className: 'nm', textContent: en.name }), el('span', { className: 'kind', textContent: kindLabel(en) }), el('div', { className: 'priceRow' }, !owns(en) && en.price > 0 ? el('span', { className: 'usdTxt', textContent: usd(payPrice(en)) + ' ' + t('shop.or') }) : null, priceTag(en))));
  if (en.kind === 'b') { const worth = [...en.items.map(i => shop.items[i.id] || 0), ...en.emotes.map(e => shop.emotes[e.id] || 0)].reduce((a, b) => a + b, 0); if (worth > en.price) c.append(el('i', { className: 'save', textContent: '-' + Math.round((1 - en.price / worth) * 100) + '%' })); }
  c.onclick = () => openShopItem(en);
  return c;
}
function shopRow(title, ids) {
  const list = ids.map(shopEntry).filter(Boolean);
  if (!list.length) return null;
  return el('div', { className: 'shopSec' }, el('div', { className: 'sectionHead' }, el('h3', { textContent: title }), el('small', { className: 'muted', textContent: list.length })), el('div', { className: 'shopGrid' }, ...list.map(shopCard)));
}
// ---- Tienda (como la web): tira de categorias con su cosmetico, destacado en 3D, secciones y catalogo completo con filtros ----
// Grupo de cada cosa para la tira y los filtros: packs, emotes, paises (aparte de las capas) y cada slot.
const SHOP_GROUPS = [['bundles', 'shop.c.bundles'], ['aura', 'shop.c.auras'], ['cape', 'shop.c.capes'], ['country', 'shop.c.countries'], ['hat', 'shop.c.hats'], ['back', 'shop.c.back'], ['gloves', 'shop.c.gloves'], ['shoes', 'shop.c.shoes'], ['emotes', 'shop.c.emotes']];
const shopGroup = en => en.kind === 'b' ? 'bundles' : en.kind === 'e' ? 'emotes' : /(^|-)pais(-|$)/.test(en.id) ? 'country' : en.it.slot === 'face' ? 'hat' : en.it.slot; // cara y cabeza van juntos
const kindLabel = en => en.kind === 'b' ? t('shop.c.bundles') + ' · ' + t('shop.nItems', en.items.length + en.emotes.length) : t((SHOP_GROUPS.find(g => g[0] === shopGroup(en)) || [0, 'shop.k.item'])[1]);
let shopQ = '', shopNotMine = false, shopHeroV = null;
function shopAllIds() { return [...(shop.bundles || []).map(b => b.id), ...Object.keys(shop.items || {}), ...Object.keys(shop.emotes || {})]; }
function shopStrip() {
  const all = shopAllIds().map(shopEntry).filter(Boolean), tiles = [['featured', t('shop.c.featured'), null]];
  for (const [g, k] of SHOP_GROUPS) { const en = all.find(x => shopGroup(x) === g); if (en) tiles.push([g, t(k), en]); }
  return tiles.map(([g, name, en]) => el('button', { className: 'catTile' + (shopCat === g ? ' on' : ''), onclick: () => { shopCat = g; shopQ = ''; run(async () => { await paintStore(); try { $('#store').scrollTop = 0; $('#store').scrollIntoView({ block: 'start' }); } catch {} })(); } },
    el('div', { className: 'ctImg' + (en && (shopGroup(en) === 'cape' || shopGroup(en) === 'country' || en.kind === 'e') ? ' light' : '') },
      !en ? el('span', { className: 'ctStar', textContent: '★' }) : en.kind === 'b' ? el('img', { src: thumb3d(en.items[1] || en.items[0], 120), alt: '' }) : en.kind === 'e' ? el('img', { src: emoteThumb(en.e, 90, 120), alt: '' })
        : el('img', { src: en.it.slot === 'cape' && window.capeThumb3d ? capeThumb3d(en.it, 120) : thumb3d(en.it, 120), alt: '' })),
    el('b', { textContent: name })));
}
function shopGrid(list, packs) { return el('div', { className: 'shopGrid' + (packs ? ' packs' : '') }, ...list.map(shopCard)); }
function shopSection(title, ids, packs) {
  const list = ids.map(shopEntry).filter(Boolean);
  if (!list.length) return null;
  return el('div', { className: 'shopSec' }, el('div', { className: 'sectionHead' }, el('h2', { textContent: title }), el('small', { className: 'muted', textContent: list.length })), shopGrid(list, packs));
}
// Catalogo con buscador, "lo que no tengo" y filtros por grupo (en Destacado) o solo el grupo elegido
function shopCatalog(only) {
  const grid = el('div', { className: 'shopGrid' }), all = shopAllIds().map(shopEntry).filter(Boolean);
  let filter = only || '';
  const fill = () => {
    const q = shopQ.trim().toLowerCase();
    const list = all.filter(en => (!filter || shopGroup(en) === filter) && (!q || en.name.toLowerCase().includes(q)) && (!shopNotMine || !owns(en)));
    grid.replaceChildren(...(list.length ? list.map(shopCard) : [el('p', { className: 'muted emptyMsg', textContent: t('shop.empty') })]));
  };
  const chips = only ? null : el('div', { className: 'chips' }, ...[['', t('shop.all')], ...SHOP_GROUPS.filter(([g]) => all.some(en => shopGroup(en) === g)).map(([g, k]) => [g, t(k)])].map(([g, n]) =>
    el('button', { className: 'chipBtn' + (filter === g ? ' on' : ''), textContent: n, onclick: e => { filter = g; chips.querySelectorAll('.chipBtn').forEach(c => c.classList.toggle('on', c === e.currentTarget)); fill(); } })));
  const mine = el('button', { className: 'chipBtn mine' + (shopNotMine ? ' on' : ''), textContent: t('shop.notMine'), onclick: e => { shopNotMine = !shopNotMine; e.currentTarget.classList.toggle('on', shopNotMine); fill(); } });
  const q = el('input', { className: 'shopSearch', type: 'search', placeholder: t('shop.search'), value: shopQ, oninput: e => { shopQ = e.target.value; fill(); } });
  const pool = only ? all.filter(en => shopGroup(en) === only) : all, ownN = pool.filter(owns).length;
  fill();
  return el('div', { className: 'shopSec catalog' }, el('div', { className: 'sectionHead' }, el('h2', { textContent: only ? t((SHOP_GROUPS.find(g => g[0] === only) || [0, 'shop.c.featured'])[1]) : t('shop.catalog') }),
    el('small', { className: 'muted', textContent: t('shop.ownCount', ownN, pool.length) })),
    el('div', { className: 'shopTools' }, chips, mine, q), grid);
}
function shopHero(hero) {
  if (shopHeroV) { try { shopHeroV.stop(); } catch {} shopHeroV = null; }
  const cv = el('canvas', { width: 420, height: 460 });
  const items = hero.kind === 'b' ? hero.items : hero.kind === 'i' ? [hero.it] : [];
  const back = items.length === 1 && (items[0].slot === 'cape' || items[0].slot === 'back');
  const h = el('div', { className: 'shopHero' }, el('div', { className: 'heroCopy' }, el('span', { className: 'tag', textContent: t('shop.featured') }), el('h1', { textContent: hero.name }),
    el('p', { className: 'muted', textContent: hero.kind === 'b' ? t('shop.bundleOf', hero.items.length + hero.emotes.length) : t('shop.heroTxt') }),
    el('div', { className: 'row' }, priceTag(hero), el('button', { className: 'primary', textContent: owns(hero) ? t('shop.view') : t('shop.buy'), onclick: () => openShopItem(hero) }))),
    el('div', { className: 'heroArt live' }, cv));
  requestAnimationFrame(() => { try { shopHeroV = new Viewer(cv, { interactive: true, yaw: back ? 3.64 : 0.5, focus: { cy: 18, size: 44 } }); shopHeroV.set({ items, emote: hero.kind === 'e' ? hero.e : null }); shopHeroV.start(); } catch {} });
  return h;
}
async function paintStore() {
  shop = await api.shop();
  if (shop.error) { $('#storeBody').replaceChildren(el('p', { className: 'muted', textContent: t('shop.offline') })); return; }
  s.coins = shop.coins; if (shop.unlocked) s.unlocked = shop.unlocked; paintCoins();
  $('#storeBal').replaceChildren(coin('big'), el('div', {}, el('small', { className: 'muted', textContent: t('shop.balance') }), el('b', { textContent: fmtCoins(s.coins) })));
  if (!['featured', ...SHOP_GROUPS.map(g => g[0])].includes(shopCat)) shopCat = 'featured';
  if (shopHeroV) { try { shopHeroV.stop(); } catch {} shopHeroV = null; }
  $('#shopCats').className = 'catStrip'; $('#shopCats').replaceChildren(...shopStrip());
  const body = [];
  if (shopCat === 'featured') {
    const f = (shop.featured || []).map(shopEntry).filter(Boolean), hero = f[0];
    if (hero) body.push(shopHero(hero));
    if (f.length > 1) body.push(shopSection(t('shop.trending'), f.slice(1).map(x => x.id)));
    body.push(shopSection(t('shop.c.bundles'), (shop.bundles || []).map(b => b.id), true));
    for (const sec of shop.sections || []) if (sec.id !== 'paises' && sec.id !== 'nuevo') body.push(shopSection(trName(sec), sec.ids || []));
    body.push(plusBanner());
    body.push(shopCatalog(''));
    body.push(el('div', { className: 'coinBanner', onclick: openCoins }, coin('huge'), el('div', {}, el('h3', { textContent: t('shop.getCoins') }), el('p', { className: 'muted', textContent: t('shop.getCoinsSub') })), el('button', { className: 'primary', textContent: t('shop.seePacks') })));
  } else body.push(shopCatalog(shopCat));
  const b = body.filter(Boolean);
  $('#storeBody').replaceChildren(...(b.length ? b : [el('p', { className: 'muted', textContent: t('shop.empty') })]));
}
const BUY_ERR = { 'no te alcanza': 'shop.e.poor', 'ya lo tienes': 'shop.e.have', 'no esta en la tienda': 'shop.e.gone' };
// Precio en dolares de un precio en Bonth Coins (100 BC = $0.99, 300 BC = $2.99)
const usd = coins => '$' + Math.max(0, coins / 100 - 0.01).toFixed(2);
const PLUS_PERKS = [['🏷️', 'plus.p.icon'], ['💰', 'plus.p.discount'], ['🎁', 'plus.p.free'], ['✨', 'plus.p.excl'], ['💃', 'plus.p.wheel'], ['🎨', 'plus.p.colors'], ['💬', 'plus.p.discord']];
// Vitrina de Bonth+: los cosmeticos y emotes exclusivos (store.json plus.exclusive) se van mostrando uno por uno, girando en 3D.
function plusShowcase(small) {
  const ex = (shop && shop.plus && Array.isArray(shop.plus.exclusive)) ? shop.plus.exclusive : [];
  const list = ex.map(id => {
    const it = (shop.catalog || []).find(i => i.id === id);
    if (it) return { name: TN(it.name, it.tr), kind: t('plus.showItem'), items: [it], back: it.slot === 'cape' || it.slot === 'back', behind: it.view === 'back', head: it.slot === 'hat' || it.slot === 'face' };
    const e = (shop.emoteCatalog || []).find(x => x.id === id);
    if (e) return { name: TN(e.name, e.tr), kind: t('plus.showEmote'), items: e.prop ? [{ cubes: e.prop }] : [], emote: e };
    return null;
  }).filter(Boolean);
  if (!list.length) return null;
  const cv = el('canvas', { width: small ? 240 : 330, height: small ? 200 : 300 });
  const name = el('b'), kind = el('small', { className: 'psKind' }), dots = el('div', { className: 'psDots' }, ...list.map(() => el('i')));
  const box = el('div', { className: 'plusShow' + (small ? ' small' : '') }, el('div', { className: 'psStage' }, cv),
    el('div', { className: 'psInfo' }, el('small', { className: 'muted', textContent: t('plus.showTitle') }), name, kind, dots));
  const v = new Viewer(cv, { auto: true, yaw: 0.5, focus: { cy: 16, size: small ? 40 : 44 } });
  let i = -1;
  const next = () => {
    i = (i + 1) % list.length;
    const o = list[i];
    v.set({ items: o.items, aura: null, emote: o.emote || null });
    v.yaw = o.behind ? Math.PI - 0.2 : o.back ? 3.64 : 0.5; v.focus = o.head ? { cy: 27, size: 24 } : { cy: 16, size: small ? 40 : 44 }; // lo de la cabeza se ve de cerca
    name.textContent = o.name; kind.textContent = o.kind;
    [...dots.children].forEach((d, k) => d.classList.toggle('on', k === i));
    box.classList.remove('swap'); void box.offsetWidth; box.classList.add('swap');
  };
  next(); v.start();
  const timer = setInterval(() => { if (!box.isConnected) { clearInterval(timer); v.stop(); return; } if (list.length > 1) next(); }, 3500);
  return box;
}

// Tarjeta de Bonth+ con las recompensas pasando solas (abajo a la derecha de cada cosmetico)
function plusPromo(onLearn) {
  const strip = el('div', { className: 'promoStrip' }, ...[...PLUS_PERKS, ...PLUS_PERKS].map(([ic, k]) => el('div', { className: 'promoPerk' }, el('span', { className: 'ic', textContent: ic }), el('small', { textContent: t(k.replace('plus.p.', 'plus.s.')) }))));
  // icono redondo abajo a la derecha; al pasar el raton (o pulsarlo) se abre la tarjeta
  const fab = el('div', { className: 'plusFab', onclick: e => { if (!e.target.closest('.promoBtn')) fab.classList.toggle('open'); } },
    el('div', { className: 'plusPromo' },
      el('div', { className: 'promoHead' }, plusIcon(12, 22), el('b', {}, t('plus.introTitle') + ' ', 'Bonth', el('span', { className: 'plusTxt', textContent: '+' }))),
      el('p', { className: 'muted', textContent: t('plus.introSub') }),
      plusShowcase(true),
      el('div', { className: 'promoView' }, strip),
      el('button', { className: 'promoBtn', onclick: onLearn }, '➜ ', t('plus.learn'))),
    el('button', { className: 'plusFabBtn', title: 'Bonth+' }, plusIcon(12, 30)));
  return fab;
}
const KIND_DESC = { cape: 'shop.d.cape', hat: 'shop.d.hat', face: 'shop.d.hat', back: 'shop.d.back' };
function openShopItem(en) {
  const d = $('#shopDlg'), have = owns(en);
  const cv = el('canvas', { width: 420, height: 470, className: 'shopCv' });
  const me = acc.list.find(a => a.uuid === acc.active);
  // vista previa: en tu skin (si entraste con tu cuenta) o en la skin de Bonth
  let white = !me;
  const pick = me ? el('select', { className: 'skinPick', onchange: e => { white = e.target.value === 'w'; if (shopViewer) shopViewer.noSkin = white; } },
    el('option', { value: 'm', textContent: t('shop.skinMine', me.name) }), el('option', { value: 'w', textContent: t('shop.skinWhite') })) : null;
  const pay = payPrice(en), released = shop.released && shop.released[en.id];
  const kindTag = el('span', { className: 'tag', textContent: t(en.kind === 'b' ? 'shop.k.bundle' : en.kind === 'e' ? 'shop.k.emote' : 'shop.k.item') });
  const rest = packRest(en);
  const off = en.price > 0 && shop.discount > 0 && !shop.owner && pay < en.price ? el('span', { className: 'offTag', textContent: '🏷 ' + t('shop.off', Math.round((1 - pay / en.price) * 100)) }) : null;
  const priceLine = have ? el('div', { className: 'priceLine owned', textContent: '✓ ' + t('shop.owned') })
    : !(en.price > 0) ? el('div', { className: 'priceLine free', textContent: t('shop.free') })
    : el('div', { className: 'priceLine' }, pay < en.price ? el('s', { textContent: usd(en.price) }) : null, el('b', { textContent: usd(pay) }), el('span', { className: 'muted', textContent: ' ' + t('shop.or') + ' ' }), coin(), el('b', { className: 'coinAmt', textContent: fmtCoins(pay) }));
  const desc = en.kind === 'e' ? t('shop.d.emote') : en.kind === 'b' ? t('shop.d.bundle', en.items.length + en.emotes.length) : t(KIND_DESC[en.it.slot] || 'shop.d.item');
  const info = el('div', { className: 'shopInfo' }, el('div', { className: 'row tags' }, off, kindTag), el('h2', { textContent: en.name }), priceLine,
    released ? el('div', { className: 'released' }, '📅 ', el('span', { className: 'muted', textContent: t('shop.released') + ' ' }), el('b', { textContent: new Date(released).toLocaleDateString(I18N.lang === 'en' ? 'en-US' : I18N.lang === 'pt' ? 'pt-BR' : 'es-ES', { year: 'numeric', month: 'long', day: 'numeric', timeZone: 'UTC' }) })) : null,
    el('p', { className: 'desc', textContent: desc }),
    rest.have && !have ? el('div', { className: 'partialNote' }, '✓ ', t('shop.partial', rest.have, rest.total)) : null);
  if (en.kind === 'b') info.append(el('div', { className: 'incl' }, el('small', { className: 'muted', textContent: t('shop.includes') }),
    ...en.items.map(i => el('div', { className: 'inclRow' + (s.unlocked.items.includes(i.id) ? ' have' : '') }, el('img', { src: i.slot === 'cape' && window.capeThumb3d ? capeThumb3d(i, 80) : thumb3d(i, 80), alt: '' }), el('span', { textContent: TN(i.name, i.tr) }))),
    ...en.emotes.map(e => el('div', { className: 'inclRow' + (s.unlocked.emotes.includes(e.id) ? ' have' : '') }, el('img', { src: emoteThumb(e, 60, 80), alt: '' }), el('span', { textContent: TN(e.name, e.tr) })))));
  const bal = el('p', { className: 'muted balLine' }, t('shop.youHave') + ' ', coin(), el('b', { textContent: ' ' + fmtCoins(s.coins) }));
  const btn = el('button', { className: 'primary buyBtn' });
  let confirm = false;
  const setBtn = () => { btn.replaceChildren(...(have ? [t('shop.owned')] : confirm ? [t('shop.confirm'), ' ', coin(), ' ' + fmtCoins(pay)] : en.price > 0 ? [t('shop.buyFor'), ' ', coin(), ' ' + fmtCoins(pay)] : [t('shop.getFree')])); btn.disabled = have; btn.classList.toggle('confirm', confirm); };
  btn.onclick = run(async () => {
    if (!shop.owner && s.coins < pay) { toast(t('shop.e.poor')); openCoins(); return; }
    if (!confirm && en.price > 0) { confirm = true; setBtn(); return; }
    btn.disabled = true;
    const r = await api.buy(en.id);
    if (r.error) { toast(BUY_ERR[r.error] ? t(BUY_ERR[r.error]) : r.error); confirm = false; setBtn(); btn.disabled = false; return; }
    s.coins = r.coins; s.unlocked = r.unlocked; save(); closet = null; emoteList = []; paintCoins();
    d.close(); toast(t('shop.bought', en.name)); run(paintStore)();
  });
  setBtn();
  // Regalar a un amigo (aunque tu ya lo tengas): se paga el precio completo
  const giftBtn = en.price > 0 ? el('button', { className: 'soft giftBtn', title: t('shop.giftTo'), onclick: () => openGift(en) }, el('span', { textContent: '🎁 ' }), t('shop.gift')) : null;
  info.append(el('div', { className: 'buyBox' }, have ? null : bal, el('div', { className: 'row' }, btn, giftBtn, el('button', { className: 'soft', textContent: t('cancel'), onclick: () => d.close() }))));
  const stage = el('div', { className: 'shopStage' }, el('div', { className: 'stageBg' }), pick, cv, el('small', { className: 'dragHint', textContent: t('shop.drag') }));
  d.replaceChildren(el('button', { className: 'x detailX', textContent: '✕', onclick: () => d.close() }), el('div', { className: 'shopDetail' }, stage, info), s.plus ? null : plusPromo(() => { d.close(); openPlus(); }));
  d.showModal();
  if (shopViewer) shopViewer.stop && shopViewer.stop();
  const items = en.kind === 'i' ? [en.it] : en.kind === 'b' ? Object.values(Object.fromEntries(en.items.map(i => [i.slot, i]))) : [];
  const aura = items.find(i => i.particle);
  shopViewer = new Viewer(cv, { interactive: true, yaw: items.some(i => i.slot === 'cape' || i.slot === 'back') && en.kind === 'i' ? 3.14 + 0.5 : 0.5, focus: { cy: 18, size: 44 } });
  shopViewer.noSkin = white;
  shopViewer.set({ items, aura: aura ? aura.color : null, emote: en.kind === 'e' ? en.e : (en.kind === 'b' && en.emotes[0]) || null });
  shopViewer.start();
  d.onclose = () => { try { shopViewer.stop(); } catch {} };
}
// Regalo: eliges a un amigo y se lo compras con tus monedas; le llega al instante y le sale un mensaje en su chat contigo.
const GIFT_ERR = { 'no te alcanza': 'shop.e.poor', 'ya lo tiene': 'shop.giftHas', 'no son amigos': 'shop.giftNotFriend', 'no esta en la tienda': 'shop.e.gone' };
async function openGift(en) {
  const price = en.price > 0 && shop && shop.discount > 0 && !shop.owner ? Math.ceil(en.price * (1 - shop.discount)) : en.price;
  const d = el('dialog', { className: 'giftDlg' }), list = el('div', { className: 'giftList' }, el('p', { className: 'muted', textContent: '…' }));
  let pick = null;
  const go2 = el('button', { className: 'primary', disabled: true });
  const setGo = () => { go2.replaceChildren(pick ? t('shop.giftFor', pick) : t('shop.giftPick'), ' · ', coin(), ' ' + fmtCoins(price)); go2.disabled = !pick; };
  go2.onclick = run(async () => {
    if (!shop.owner && s.coins < price) { toast(t('shop.e.poor')); d.close(); openCoins(); return; }
    go2.disabled = true;
    const r = await api.gift(en.id, pick);
    if (!r || r.error) { toast(GIFT_ERR[r && r.error] ? t(GIFT_ERR[r.error]) : (r && r.error) || t('shop.e.gone')); go2.disabled = false; return; }
    s.coins = r.coins; save(); paintCoins();
    d.close(); toast(t('shop.gifted', en.name, r.to || pick));
  });
  setGo();
  d.append(el('button', { className: 'x', textContent: '✕', onclick: () => d.close() }), el('h2', { textContent: '🎁 ' + t('shop.giftTo') }),
    el('p', { className: 'muted', textContent: en.name + ' · ' + usd(price) + ' ' + t('shop.or') + ' ' + fmtCoins(price) + ' Bonth Coins' }), list,
    el('p', { className: 'muted small', textContent: t('shop.youHave') + ' ' + fmtCoins(s.coins) + ' Bonth Coins' }),
    el('div', { className: 'row center' }, el('button', { className: 'soft', textContent: t('cancel'), onclick: () => d.close() }), go2));
  d.onclose = () => d.remove(); document.body.append(d); d.showModal();
  let fr = [];
  try { const r = await api.social('list'); fr = (r && r.friends) || []; } catch {}
  if (!fr.length) { list.replaceChildren(el('p', { className: 'muted', textContent: t('shop.giftNone') })); return; }
  const rows = fr.map(f => el('button', { className: 'giftRow', onclick: () => { pick = f.name; rows.forEach(x => x.classList.toggle('on', x === row(f.name))); setGo(); } },
    headImg(f.name, 'giftHead'), el('b', { textContent: f.name }), el('i', { className: 'dot' + (f.online ? ' on' : '') })));
  const row = n => rows[fr.findIndex(f => f.name === n)];
  list.replaceChildren(...rows);
}
// =================== Bonth+ ===================
// 12 colores del + (uno por mes de suscripcion; el mes 12 es arcoiris). Los mismos que dibuja el mod.
const PLUS_COLORS = ['#FF4D4D', '#FF8A3D', '#FFD23F', '#7CFF6B', '#2EE6A6', '#39C5FF', '#4D7CFF', '#9B5CFF', '#FF5CE1', '#FFFFFF', '#FFB800', 'rainbow'];
function plusIcon(month, size) {
  const c = PLUS_COLORS[Math.max(1, Math.min(12, month || 1)) - 1];
  return el('span', { className: 'plusIcon' + (c === 'rainbow' ? ' rainbow' : ''), style: `--pc:${c === 'rainbow' ? '#fff' : c};--ps:${size || 22}px` }, el('img', { src: 'logo.png', alt: '' }), el('b', { textContent: '+' }));
}
function plusBanner() {
  const p = shop && shop.plus, mine = s.plus;
  const b = el('div', { className: 'plusBanner', onclick: openPlus }, el('div', { className: 'plusLogo' }, plusIcon(mine ? mine.months : 12, 46)),
    el('div', {}, el('h3', {}, 'Bonth', el('span', { className: 'plusTxt', textContent: '+' })), el('p', { className: 'muted', textContent: mine ? t('plus.active', mine.months) : t('plus.bannerSub', (p && p.price) || '$2.99') })),
    el('button', { className: 'primary', textContent: mine ? t('plus.manage') : t('plus.see') }));
  return b;
}
function openPlus() {
  const d = $('#shopDlg'), p = (shop && shop.plus) || {}, mine = s.plus;
  const perks = PLUS_PERKS;
  const months = el('div', { className: 'plusMonths' }, ...PLUS_COLORS.map((_, i) => el('div', { className: 'plusMonth' + (mine && mine.months === i + 1 ? ' on' : '') }, plusIcon(i + 1, 26), el('small', { textContent: t('plus.month', i + 1) }))));
  const status = mine
    ? el('div', { className: 'plusStatus' }, el('b', { textContent: t('plus.active', mine.months) }), el('small', { className: 'muted', textContent: mine.permanent ? t('plus.permanent') : t('plus.until', new Date(mine.until).toLocaleDateString()) }))
    : null;
  const freeBtn = mine ? el('button', { className: 'soft', textContent: mine.nextFree > 0 ? t('plus.freeIn', Math.ceil(mine.nextFree / 864e5)) : t('plus.claimFree'), disabled: mine.nextFree > 0,
    onclick: run(async () => { const r = await api.plusFree(); if (r.error) { toast(r.error === 'pronto' ? t('plus.freeSoon') : r.error === 'aun no' ? t('plus.freeIn', Math.ceil((r.wait || 0) / 864e5)) : r.error); return; } toast(t('plus.gotFree')); closet = null; emoteList = []; d.close(); run(paintStore)(); }) }) : null;
  const buy = el('button', { className: 'primary buyBtn', disabled: !p.available || !!mine, textContent: mine ? t('plus.youHave') : p.available ? t('plus.subscribe', p.price || '$2.99') : t('plus.soon') });
  d.replaceChildren(el('div', { className: 'plusDlg' },
    el('div', { className: 'plusHead' }, plusIcon(mine ? mine.months : 1, 56), el('div', {}, el('h2', {}, 'Bonth', el('span', { className: 'plusTxt', textContent: '+' })), el('p', { className: 'muted', textContent: t('plus.price', p.price || '$2.99') }))),
    status,
    el('div', { className: 'plusPerks' }, ...perks.map(([ic, k]) => el('div', { className: 'plusPerk' }, el('span', { textContent: ic }), el('span', { textContent: t(k) })))),
    plusShowcase(false),
    el('h4', { textContent: t('plus.colorsTitle') }), months,
    el('div', { className: 'row end' }, freeBtn, el('button', { className: 'soft', textContent: t('cancel'), onclick: () => d.close() }), buy)));
  d.showModal();
}
window.openPlus = openPlus;

// Aviso cuando llegan monedas o cosmeticos (pago aceptado o regalo del owner).
function thanks(coins, items) {
  const d = el('dialog', { className: 'thanksDlg' });
  const amount = coins > 0 ? el('div', { className: 'thxAmt' }, coin('huge'), el('b', { textContent: '+' + fmtCoins(coins) })) : null;
  d.append(el('div', { className: 'thxGlow' }), amount, el('h2', { textContent: t('thx.title') }),
    el('p', { className: 'muted', textContent: coins > 0 ? t('thx.coins', fmtCoins(coins)) + (items > 0 ? ' ' + t('thx.andItems', items) : '') : t('thx.items', items) }),
    el('p', { className: 'muted small', textContent: t('thx.balance', fmtCoins(s.coins)) }),
    el('div', { className: 'row center' }, el('button', { className: 'soft', textContent: t('crash.close'), onclick: () => d.close() }), el('button', { className: 'primary', textContent: t('thx.go'), onclick: () => { d.close(); go(coins > 0 ? 'store' : 'cosmetics'); } })));
  d.onclose = () => d.remove(); document.body.append(d); d.showModal();
}
function openCoins() {
  // La compra de Bonth Coins llega pronto; mientras tanto se consiguen en sorteos del Discord y con codigos
  const d = $('#shopDlg'), packs = (shop && shop.packs) || [];
  const discord = () => api.openExternal('https://discord.gg/TMe2AQu2M7');
  // Con PayPal listo en el servidor, los packs se pagan en la web (alli inicias sesion con el codigo del launcher)
  const pay = !!(shop && shop.payReady), web = () => api.openExternal('https://bonthclient.site/store?coins=1');
  const how = el('div', { className: 'howBuy soon' }, el('b', { textContent: t('shop.soonTitle') }), el('p', { className: 'help', textContent: t('shop.soonText') }),
    el('div', { className: 'row center' }, el('button', { className: 'primary', textContent: t('shop.giveaways'), onclick: discord }),
      el('button', { className: 'soft', textContent: t('shop.redeem'), onclick: () => { d.close(); window.openSettings ? window.openSettings('codes') : go('settings'); } })));
  d.replaceChildren(el('div', { className: 'coinsDlg' }, el('div', { className: 'coinsHead' }, coin('huge'), el('div', {}, el('h2', { textContent: 'Bonth Coins' }), el('p', { className: 'muted', textContent: t('shop.coinsSub') }))),
    el('div', { className: 'packs' }, ...packs.map((p, i) => el('div', { className: 'pack' + (pay ? '' : ' disabled') + (p.tag ? ' ' + p.tag : ''), title: pay ? t('shop.payWeb') : t('shop.soonTitle'), onclick: pay ? web : null }, pay ? null : el('i', { className: 'ptag soonTag', textContent: t('shop.soon') }),
      el('div', { className: 'stack s' + Math.min(5, i + 1) }, ...Array.from({ length: Math.min(5, i + 1) }, () => coin())),
      el('b', { className: 'amt', textContent: fmtCoins(p.coins + (p.bonus || 0)) }), p.bonus ? el('small', { className: 'bonus', textContent: '+' + fmtCoins(p.bonus) + ' ' + t('shop.bonus') }) : el('small', { className: 'bonus muted', textContent: ' ' }),
      el('span', { className: 'usd', textContent: pay ? p.price : t('shop.soon') })))),
    pay ? el('p', { className: 'help center', textContent: t('shop.payWeb') }) : how, el('button', { className: 'soft', textContent: t('crash.close'), onclick: () => d.close() })));
  if (!d.open) d.showModal();
}

// ---------- Musica y pantalla de carga (la musica de carga viene apagada) ----------
const audio = () => $('#music');
function applyVolume() { audio().volume = Math.max(0, Math.min(1, s.volume)); }
function applyAmbient() { applyVolume(); $('#musicBtn').className = 'ibtn' + (s.ambient && s.volume > 0 ? ' on' : ''); if (s.ambient && s.volume > 0) audio().play().catch(() => {}); else if ($('#loading').hidden) audio().pause(); save(); }
let starting = false;
// Barra de progreso grande (pantalla de carga y tarjeta de inicio) con el porcentaje dentro.
function setBar(pct) { const p = Math.max(0, Math.min(100, Math.round(+pct || 0))); for (const [b, n] of [['#loadBar', '#loadPct'], ['#heroBar', '#heroPct']]) { $(b).style.width = Math.max(p, 4) + '%'; $(n).textContent = p + '%'; } }
function setStarting(v) { starting = v; $('#starting').hidden = !v; document.querySelector('.launchRow').hidden = v; $('#verPlay').disabled = v; }
function showLoading() { setStarting(true); $('#loading').hidden = false; $('#loadVol').value = s.volume; setBar(0); $('#loadLabel').textContent = t('load.preparing'); $('#startSub').textContent = t('load.preparing'); applyVolume(); if (s.loadMusic && s.volume > 0) audio().play().catch(() => {}); clearTimeout(loadTimer); loadTimer = setTimeout(() => { hideLoading(); setStarting(false); }, 240000); }
function hideLoading() { clearTimeout(loadTimer); $('#loading').hidden = true; if (!(s.ambient && s.volume > 0)) audio().pause(); }
function applyAccent() {
  const hex = /^#[0-9a-f]{6}$/i.test(s.accent || '') ? s.accent : DEFAULTS.accent; s.accent = hex;
  const [r, g, b] = [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16)), root = document.documentElement.style;
  root.setProperty('--a', hex); root.setProperty('--a2', `rgb(${Math.round(r * .7)},${Math.round(g * .7)},${Math.round(b * .7)})`);
  root.setProperty('--ag', `rgba(${r},${g},${b},.55)`);
  root.setProperty('--tint', `rgba(${r},${g},${b},.14)`); // fondo del boton activo del menu y pestañas
  root.setProperty('--a-soft', `rgba(${r},${g},${b},.16)`); root.setProperty('--a-line', `rgba(${r},${g},${b},.42)`); root.setProperty('--a-deep', `rgba(${r},${g},${b},.26)`);
  root.setProperty('--on-a', (0.299 * r + 0.587 * g + 0.114 * b) > 170 ? '#111114' : '#ffffff'); // texto legible sobre el color elegido
  window.ACCENT_RGB = [r, g, b];
}

// ---------- Navegacion ----------
function go(tab, nav) {
  // Ajustes y chats se abren como ventanita encima (como Lunar); lo demas cambia de pagina y queda en el historial (flechas atras/adelante).
  if (tab === 'settings') { window.openSettings && window.openSettings(); return; }
  if (tab === 'chats') { window.openChats && window.openChats(); return; }
  if (!nav && window.navPush) window.navPush(tab);
  if (window.paintCrumb) window.paintCrumb(tab);
  if (tab === 'skins') run(() => window.paintSkins && window.paintSkins())();
  document.querySelectorAll('#rail button').forEach(b => b.classList.toggle('on', b.dataset.tab === tab));
  document.querySelectorAll('.page').forEach(p => p.classList.toggle('on', p.id === tab));
  if (tab === 'versions') paintVersions();
  if (tab === 'mods') run(paintMods)();
  if (tab === 'cosmetics') run(paintCosmetics)();
  if (tab === 'emotes') run(paintEmotes)();
  if (tab === 'store') run(paintStore)();
  if (tab === 'settings') run(paintSettings)();
  if (tab === 'launchpad') run(paintNews)();
}
const play = run(async () => {
  if (!logged) throw new Error(t('acct.needLogin'));
  if (inMaint(s.version)) throw new Error(t('ver.maintMsg'));
  showLoading();
  try { await sendThumbs(); await api.play(s); } catch (e) { hideLoading(); setStarting(false); throw e; }
});

// Pantalla de arranque: en vez de botones vacios se ve "Cargando launcher" hasta que todo esta listo.
try { $('#bootTxt').textContent = t('boot.loading'); $('#bootSub').textContent = t('boot.sub'); } catch {}
const bootDone = () => { const b = $('#boot'); if (b && !b.classList.contains('out')) { b.classList.add('out'); setTimeout(() => b.remove(), 400); } };
setTimeout(bootDone, 20000);
async function init() {
  try { api.itemTextures().then(m => { if (m && !m.error && Viewer.itemTex) Viewer.itemTex(m); }).catch(() => {}); } catch {} // items originales del juego para los emotes
  const data = await api.load();
  all = data.versions; bonthVersion = data.bonthVersion; ramGb = data.ramGb || 8;
  s = { ...DEFAULTS, ...data.settings };
  if (!s.theme2) { s.accent = DEFAULTS.accent; s.theme2 = 1; } // rediseño negro y rojo: vuelve al rojo una vez (luego se puede cambiar)
  s.equipped ||= {}; s.emotes ||= []; s.profiles ||= []; delete s.noBonth; s.perfMods = true;
  s.ram = Math.min(s.ram || 4, Math.max(2, Math.floor(ramGb * 0.75)));
  if (!all.some(v => v.id === s.version && v.loaders.includes(s.loader))) { const b = all.find(v => v.bonth) || all[0]; s.version = b.id; s.loader = b.loaders.includes('fabric') ? 'fabric' : b.loaders[0]; }
  s.lang = I18N.lang; applyI18n();
  $('#appVer').textContent = 'v' + data.appVersion;
  applyAccent(); applyVolume(); startFx();

  $('#musicBtn').replaceChildren(icon('music')); $('#musicBtn').onclick = () => { s.ambient = !s.ambient; applyAmbient(); };
  document.querySelectorAll('.winctl button').forEach(b => { b.replaceChildren(icon(b.dataset.win)); b.onclick = () => api.win(b.dataset.win); });
  $('#rail').replaceChildren(...TABS.map(([id, ic]) => { if (id === 'gap') return el('div', { className: 'gap' }); const b = el('button', { title: t('tab.' + id), onclick: () => go(id) }, icon(ic)); b.dataset.tab = id; return b; }));
  document.querySelector('#rail button').classList.add('on');

  $('#play').onclick = play; $('#verPlay').onclick = play;
  $('#coinPill').onclick = () => { go('store'); run(async () => { if (!shop || shop.error) shop = await api.shop(); openCoins(); })(); };
  $('#coinsBtn').onclick = () => run(async () => { if (!shop || shop.error) shop = await api.shop(); openCoins(); })();
  $('#changeVersion').onclick = () => go('versions');
  $('#verSearch').oninput = paintVersions;

  $('#tabInstalled').onclick = () => { modTab = 'installed'; run(paintMods)(); }; $('#tabExplore').onclick = () => { modTab = 'explore'; run(paintMods)(); };
  $('#search').onclick = () => { modTab = 'explore'; ex.offset = 0; run(paintMods)(); };
  $('#query').onkeydown = e => { if (e.key === 'Enter') { modTab = 'explore'; ex.offset = 0; run(paintMods)(); } };
  $('#query').oninput = () => { clearTimeout(searchTimer); searchTimer = setTimeout(() => { if (modTab === 'explore') { ex.offset = 0; run(() => findMods(false))(); } }, 350); };
  $('#add').onclick = run(async () => { await api.addMods(modSel.version, modSel.loader); modTab = 'installed'; await paintMods(); });
  $('#folder').onclick = run(() => api.openMods(modSel.version, modSel.loader));

  $('#cosSearch').oninput = e => { cosQ = e.target.value; showWardrobe(); };
  $('#unequip').onclick = () => { delete s.equipped[slot]; save(); showWardrobe(); };
  $('#cosClear').onclick = () => { s.equipped = {}; save(); showWardrobe(); };
  $('#cosSpin').onclick = () => { cosViewer.auto = !cosViewer.auto; };


  $('#acctBtn').onclick = run(async () => { if (!logged) await addAccount(); else $('#acctMenu').hidden = !$('#acctMenu').hidden; });
  document.addEventListener('click', e => { if (!e.target.closest('#account')) $('#acctMenu').hidden = true; });
  $('#loadHide').onclick = hideLoading;
  $('#loadVol').value = s.volume; $('#loadVol').oninput = e => { s.volume = +e.target.value; applyVolume(); save(); };

  // Actualizacion: pantalla completa con desenfoque, barra con % y mensajes; al terminar el launcher se reinicia y vuelve a abrirse solo.
  let updTimer = 0;
  const updMsgs = ['upd.m1', 'upd.m2', 'upd.m3'];
  api.on('update', u => {
    const b = $('#updBtn'), ov = $('#updOverlay'), pct = Math.max(0, Math.min(100, Math.round(u.pct || 0)));
    const bar = p => { $('#updBar').style.width = Math.max(p, 4) + '%'; $('#updPct').textContent = p + '%'; };
    if (u.state === 'downloading') {
      b.hidden = true;
      if (u.quiet) return; // si estas jugando no se tapa nada: se instala al cerrar el juego
      ov.hidden = false; bar(pct);
      $('#updMsg').textContent = t(updMsgs[Math.min(2, Math.floor(pct / 34))]);
    } else if (u.state === 'installing') {
      ov.hidden = false; bar(100); $('#updMsg').textContent = t('upd.restart'); b.hidden = true;
    } else if (u.state === 'ready') {
      ov.hidden = true; b.hidden = false; b.textContent = t('upd.ready', u.version); b.className = 'updBtn ready'; b.onclick = () => api.installUpdate();
    }
  });
  api.on('log', m => console.log(m));
  api.on('crash', txt => { $('#crashText').value = txt; if (!$('#crashBox').open) $('#crashBox').showModal(); });
  $('#crashClose').onclick = () => $('#crashBox').close();
  $('#crashCopy').onclick = () => { const a = $('#crashText'); a.select(); try { navigator.clipboard.writeText(a.value); } catch { document.execCommand('copy'); } toast('OK'); };
  const PLAB = { 'Preparando...': 'p.prep', 'Preparando Java...': 'p.java', 'Java listo': 'p.javaOk', 'Preparando Fabric...': 'p.fabric', 'Preparando Forge...': 'p.forge', 'Instalando OptiFine...': 'p.optifine', 'Instalando Bonth Mod...': 'p.mod', 'Instalando mejoras de FPS...': 'p.fps', 'Iniciando Minecraft...': 'p.start' };
  const trLabel = l => { if (PLAB[l]) return t(PLAB[l]); const m = /^Descargando (\w+)\.\.\.$/.exec(l); if (m) { const k = 'p.t.' + m[1]; const tt = t(k); return t('p.dl', tt === k ? m[1] : tt); } return l; };
  api.on('progress', ({ label, pct }) => { const l = trLabel(label); $('#loadLabel').textContent = l; $('#startSub').textContent = l; setBar(pct); });
  // En segundo plano (minimizado o en la bandeja) o con el juego abierto la musica del launcher se pausa: asi no consume nada.
  document.addEventListener('visibilitychange', () => { try { if (document.hidden || window.BONTH_GAME) audio().pause(); else applyAmbient(); } catch {} });
  api.on('game-ready', () => { window.BONTH_GAME = true; try { audio().pause(); } catch {} setBar(100); $('#loadLabel').textContent = t('load.ready'); $('#startSub').textContent = t('load.ready'); setTimeout(() => { hideLoading(); setStarting(false); }, 1200); });
  api.on('game-closed', () => { window.BONTH_GAME = false; hideLoading(); setStarting(false); if (!document.hidden) try { applyAmbient(); } catch {} });
  api.on('accounts', d => paintAccounts(d));
  // Monedas o cosmeticos nuevos (los da el owner o un pago aceptado): llegan solos cada 2 minutos, sin reiniciar.
  api.on('grants', d => {
    s.coins = d.coins; s.unlocked = d.unlocked; closet = null; emoteList = []; paintCoins();
    if ('plus' in d) { s.plus = d.plus; s.wheelMax = d.wheelMax || 8; }
    if (d.gained > 0 || d.newItems > 0) thanks(d.gained, d.newItems);
    if ($('#store').classList.contains('on')) run(paintStore)();
  });
  api.on('settings', d => {
    s.equipped = d.equipped || {}; s.emotes = d.emotes || []; s.wheelSlots = d.wheelSlots || []; s.unlocked = d.unlocked || { items: [], emotes: [] }; s.perAccount = d.perAccount; if (typeof d.coins === 'number') s.coins = d.coins; if ('plus' in d) { s.plus = d.plus; s.wheelMax = d.wheelMax || 8; } try { paintCoins(); } catch {}
    for (const k of ['gameMusic', 'gameVolume', 'emoteSound', 'emoteVolume']) if (d[k] !== undefined) s[k] = d[k];
    closet = null; emoteList = [];
    queueSheets(); // cambio hecho desde el juego: se regeneran las imagenes del preview
    const on = document.querySelector('.page.on');
    if (on && on.id === 'cosmetics') run(paintCosmetics)(); else if (on && on.id === 'emotes') run(paintEmotes)(); else if (on && on.id === 'settings') run(paintSettings)();
  });

  paint(); paintVersions(); paintNews(); applyAmbient();
  api.versionArt(all.map(v => v.id)).then(m => { pics = m || {}; paintVersions(); }).catch(() => {});
  paintAccounts(await api.accounts());
  bootDone();
  window.__bootDone = true; try { window.extraInit && window.extraInit(); } catch (e) { console.error(e); }
  await run(async () => { paintAccounts(await api.restore()); await syncGrants(); })();
}
init().catch(e => { console.error(e); bootDone(); });


// ---------- Ficha de un mod (como en Modrinth) ----------
const IMG_OK = /^https:\/\/(cdn\.modrinth\.com|raw\.githubusercontent\.com|user-images\.githubusercontent\.com)\//;
function inline(text) {
  const out = [];
  for (const part of String(text).split(/(\*\*[^*]+\*\*|`[^`]+`|\[[^\]]+\]\(https?:[^)\s]+\))/)) {
    if (!part) continue;
    let m;
    if ((m = /^\*\*(.+)\*\*$/.exec(part))) out.push(el('b', { textContent: m[1] }));
    else if ((m = /^`(.+)`$/.exec(part))) out.push(el('code', { textContent: m[1] }));
    else if ((m = /^\[([^\]]+)\]\((https?:[^)\s]+)\)$/.exec(part))) out.push(el('a', { textContent: m[1], onclick: () => api.openExternal(m[2]) }));
    else out.push(document.createTextNode(part));
  }
  return out;
}
function mdBlocks(md) {
  const nodes = [];
  for (let line of String(md).replace(/<!--[\s\S]*?-->/g, '').split(/\r?\n/)) {
    const imgs = [...line.matchAll(/!\[[^\]]*\]\((https:[^)\s]+)\)|<img[^>]+src="(https:[^"]+)"/g)].map(m => m[1] || m[2]).filter(u => IMG_OK.test(u));
    for (const u of imgs.slice(0, 3)) nodes.push(el('img', { src: u, alt: '' }));
    line = line.replace(/!\[[^\]]*\]\([^)]*\)/g, '').replace(/<[^>]+>/g, '').trim();
    let m;
    if (!line) continue;
    if ((m = /^#{1,6}\s+(.+)$/.exec(line))) nodes.push(el('h4', {}, ...inline(m[1])));
    else if ((m = /^[-*+]\s+(.+)$/.exec(line))) nodes.push(el('li', {}, ...inline(m[1])));
    else nodes.push(el('p', {}, ...inline(line)));
  }
  return nodes;
}
const fmtDate = d => { try { return new Date(d).toLocaleDateString(); } catch { return ''; } };
async function openDetail(h) {
  const dlg = $('#modDetail'), body = $('#mdBody');
  const head = (icn, title, sub) => el('div', { className: 'mdHead' }, icn, el('div', { className: 'info' }, el('h3', { textContent: title }), el('p', { textContent: sub })));
  const ic = u => u && IMG_OK.test(u) ? el('img', { src: u, className: 'icon', alt: '' }) : el('div', { className: 'icon', textContent: String(h.title || '?')[0].toUpperCase() });
  body.replaceChildren(head(ic(h.icon_url), h.title, h.description || ''), el('p', { className: 'muted pad', textContent: t('mods.loading') }));
  if (!dlg.open) dlg.showModal();
  dlg.onclick = e => { if (e.target === dlg) dlg.close(); };
  let p;
  try { p = await api.project(h.project_id, modSel.version, ex.type); }
  catch (e) { body.replaceChildren(head(ic(h.icon_url), h.title, h.description || ''), el('p', { className: 'muted pad', textContent: String(e.message || e) })); return; }
  const install = el('button', { className: 'primary', textContent: t('mods.install'), onclick: run(async () => {
    const tg = await chooseTarget(p.title, p.gameVersions); if (!tg) return;
    toast(t('mods.installing', p.title));
    const where = await api.install(tg.version, tg.loader, p.id, ex.type);
    toast(typeof where === 'string' ? t('mods.noWorld', where) : t('mods.installedOk', p.title));
    dlg.close(); if (ex.type === 'mod') findMods(false);
  }) });
  const stats = el('div', { className: 'mdStats' },
    el('span', {}, el('b', { textContent: fmtNum(p.downloads || 0) }), ' ' + t('mods.dl')), el('span', {}, el('b', { textContent: fmtNum(p.followers || 0) }), ' ' + t('mods.fol')),
    el('span', { textContent: t('mods.updated', fmtDate(p.updated)) }), p.author ? el('span', { textContent: t('mods.by', p.author) }) : '');
  const header = el('div', { className: 'mdHead' }, ic(p.icon), el('div', { className: 'info' }, el('h3', { textContent: p.title }), el('p', { textContent: p.description || '' }), stats),
    el('div', { className: 'mdActions' }, install, el('button', { className: 'soft', textContent: t('mods.web'), onclick: () => api.openExternal(p.links.page) }), el('button', { className: 'soft', textContent: '✕', onclick: () => dlg.close() })));
  const chips = list => el('div', { className: 'chips' }, ...list.map(x => el('span', { className: 'chipBtn', textContent: catName(String(x)) })));
  const side = el('div', { className: 'mdSide' },
    el('h5', { textContent: t('mods.compat') }), chips(p.versions.length ? p.versions : ['—']),
    ...(p.categories.length ? [el('h5', { textContent: t('mods.categories') }), chips(p.categories)] : []),
    el('h5', { textContent: t('mods.env') }), chips([p.client === 'unsupported' ? 'no client' : 'client', p.server === 'unsupported' ? 'no server' : 'server']),
    ...(p.license ? [el('h5', { textContent: t('mods.license') }), el('p', { className: 'muted', textContent: p.license })] : []),
    el('h5', { textContent: t('mods.builds', modSel.version) }),
    ...(p.builds.length ? p.builds.map(v => el('div', { className: 'mdBuild' }, el('b', { textContent: v.number }), el('small', { textContent: `${v.type} · ${fmtDate(v.date)} · ${fmtNum(v.downloads || 0)}` }))) : [el('p', { className: 'muted', textContent: t('mods.noBuild', modSel.version) })]),
    ...['source', 'issues', 'wiki', 'discord'].filter(k => p.links[k] && /^https?:/.test(p.links[k])).map(k => el('p', {}, el('a', { textContent: t('mods.l.' + k), onclick: () => api.openExternal(p.links[k]) }))));
  const main = el('div', { className: 'mdMain' }, ...(p.gallery.filter(u => IMG_OK.test(u)).length ? [el('div', { className: 'mdGallery' }, ...p.gallery.filter(u => IMG_OK.test(u)).map(u => el('img', { src: u, alt: '' })))] : []), ...mdBlocks(p.body));
  body.replaceChildren(header, el('div', { className: 'mdScroll' }, main, side));
}
