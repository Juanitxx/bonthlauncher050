// Bonth Client - funciones nuevas de la pantalla: noticias que se abren, barra de arriba (menu, historial, Discord),
// ajustes como ventana (estilo Lunar), configuracion de cada version, amigos y mensajes, y cambiador de skin.
'use strict';
// Avisos del grupo ("Bonth creo el grupo"): el servidor los manda en espanol y aqui se traducen.
const SYS_RE = [[/^(\S+) creo el grupo$/, 'gr.sys.create'], [/^(\S+) agrego a (\S+)$/, 'gr.sys.add'], [/^(\S+) cambio el nombre a (.+)$/, 'gr.sys.rename'], [/^(\S+) salio del grupo$/, 'gr.sys.leave']];
function sysText(x) { for (const [re, k] of SYS_RE) { const m = re.exec(String(x || '')); if (m) return t(k, m[1], m[2] || ''); } return x; }
// append/replaceChildren ignoran null/undefined/false (si no, escriben "null" en pantalla)
for (const fn of ['append', 'replaceChildren', 'prepend']) {
  const orig = Element.prototype[fn];
  Element.prototype[fn] = function (...kids) { return orig.apply(this, kids.filter(k => k !== null && k !== undefined && k !== false)); };
}
const DISCORD_URL = 'https://discord.gg/TMe2AQu2M7';
const L3 = (o, k) => (o && (o[k + '_' + I18N.lang] || (o.tr && o.tr[I18N.lang] && o.tr[I18N.lang][k]))) || (o && o[k]) || '';
const xDate = ms => { try { return new Date(ms).toLocaleDateString(I18N.lang === 'en' ? 'en-US' : I18N.lang === 'pt' ? 'pt-BR' : 'es-ES', { day: 'numeric', month: 'short', year: 'numeric' }); } catch { return ''; } };
const agoTxt = ms => { const m = Math.max(1, Math.round((Date.now() - ms) / 60000)); return m < 60 ? t('ago.min', m) : m < 1440 ? t('ago.h', Math.round(m / 60)) : m < 43200 ? t('ago.d', Math.round(m / 1440)) : t('ago.mo', Math.round(m / 43200)); };
// Ventana flotante con titulo y X (se borra al cerrar)
function modal(cls, title) {
  const d = el('dialog', { className: 'xdlg ' + (cls || '') });
  const head = el('div', { className: 'xhead' }, el('h2', { textContent: title || '' }), el('button', { className: 'x xclose', textContent: '✕', onclick: () => d.close() }));
  d.append(head); d.onclose = () => d.remove();
  document.body.append(d);
  return d;
}
const gearIcon = () => icon('settings');

// =================== Noticias que se abren (con botones: canjear codigo, ver en la tienda...) ===================
// Noticias con "popup": true salen solas una vez (la primera vez que se abre el launcher despues de publicarlas); despues quedan en Noticias.
let popupChecked = false;
function newsPopup(items) {
  if (popupChecked) return; popupChecked = true;
  let seen = []; try { seen = JSON.parse(localStorage.getItem('bonthPopups') || '[]'); } catch {}
  const n = items.find(x => x.popup && x.id && !seen.includes(x.id));
  if (!n) return;
  seen.push(n.id); try { localStorage.setItem('bonthPopups', JSON.stringify(seen)); } catch {}
  setTimeout(() => openNews(n), 900);
}
async function paintNews() {
  const items = await api.news();
  try { newsPopup(items); } catch {}
  $('#newsGrid').replaceChildren(...(items.length ? items.map(n => {
    const c = el('div', { className: 'news click', onclick: () => openNews(n) }, n.date ? el('i', { className: 'newsDate', textContent: n.date }) : null,
      el('b', { textContent: L3(n, 'title') }), L3(n, 'text') ? el('small', { textContent: L3(n, 'text') }) : null);
    if (n.image) c.style.backgroundImage = `linear-gradient(180deg,rgba(0,0,0,0) 35%,rgba(0,0,0,.85)),url("${n.image}")`;
    return c;
  }) : [el('p', { className: 'muted', textContent: t('news.none') })]));
}
function openNews(n) {
  const d = modal('newsDlg', '');
  const btns = (n.actions || []).map(a => el('button', { className: a.type === 'code' ? 'primary' : 'soft', textContent: L3(a, 'label') || t('news.a.' + a.type), onclick: () => { d.close(); newsAction(a); } }));
  if (!btns.length && n.link) btns.push(el('button', { className: 'primary', textContent: t('news.open'), onclick: () => api.openExternal(n.link) }));
  d.append(n.image ? el('img', { className: 'newsImg', src: n.image, alt: '' }) : null,
    el('div', { className: 'newsBody' }, n.date ? el('span', { className: 'tag', textContent: n.date }) : null, el('h2', { textContent: L3(n, 'title') }),
      ...String(L3(n, 'body') || L3(n, 'text')).split('\n').filter(Boolean).map(p => el('p', { textContent: p })), btns.length ? el('div', { className: 'row' }, ...btns) : null));
  d.showModal();
}
async function newsAction(a) {
  if (a.type === 'code') { openSettings('codes', a.code); return; }
  if (a.type === 'store') { go('store'); await new Promise(r => setTimeout(r, 400)); try { if (!shop || shop.error) shop = await api.shop(); const en = shopEntry(a.id); if (en) openShopItem(en); } catch {} return; }
  if (a.type === 'version') { if (all.some(v => v.id === a.id)) { setVersion(a.id); go('versions'); } return; }
  if (a.type === 'link' && a.url) api.openExternal(a.url);
  if (a.type === 'plus') { go('store'); await new Promise(r => setTimeout(r, 400)); try { if (!shop || shop.error) shop = await api.shop(); openPlus(); } catch {} }
}

// =================== Barra de arriba: menu "Bonth Client", atras/adelante, ruta, Discord ===================
const hist = { list: ['launchpad'], i: 0 };
window.navPush = tab => { if (hist.list[hist.i] === tab) return; hist.list = hist.list.slice(0, hist.i + 1); hist.list.push(tab); hist.i = hist.list.length - 1; navBtns(); };
function navBtns() { $('#navBack').disabled = hist.i <= 0; $('#navFwd').disabled = hist.i >= hist.list.length - 1; }
window.paintCrumb = tab => {
  $('#crumbPath').textContent = t('tab.' + tab) + ' / Bonth Client';
  // al salir del cambiador de skin, los muñecos vuelven a tu skin real
  if (tab !== 'skins' && skinState.dirty) { skinState.dirty = false; try { skinViewer && skinViewer.stop(); } catch {} skinKey = ''; refreshSkin(); }
};
function crumbMenu() {
  const m = $('#crumbMenu'), sub = el('div', { className: 'subPop', hidden: true },
    el('button', { onclick: () => { m.hidden = true; api.launcherLogs(); } }, '🚀 ', t('menu.launcherLogs')),
    el('button', { onclick: () => { m.hidden = true; api.gameLogs(s.version, s.loader); } }, '🎮 ', t('menu.gameLogs')));
  const logs = el('div', { className: 'hasSub' }, el('button', { onclick: e => { e.stopPropagation(); sub.hidden = !sub.hidden; } }, icon('folder'), ' ', t('menu.openLogs'), el('span', { className: 'grow' }), '▸'), sub);
  m.replaceChildren(
    el('button', { onclick: () => { m.hidden = true; api.checkUpdate(); toast(t('menu.checking')); } }, '⟳ ', t('menu.checkUpdates')),
    el('hr'), logs,
    el('button', { onclick: run(async () => { m.hidden = true; toast(t('menu.uploading')); const r = await api.uploadLogs(s.version, s.loader); if (r && r.error) throw new Error(r.error === 'nolog' ? t('menu.noLog') : r.error); toast(t('menu.uploaded')); }) }, '⇪ ', t('menu.uploadLogs')),
    el('hr'),
    el('button', { onclick: () => { m.hidden = true; legal('privacy'); } }, '🛡 ', t('menu.privacy')),
    el('button', { onclick: () => { m.hidden = true; legal('terms'); } }, '📄 ', t('menu.terms')),
    el('hr'),
    el('button', { onclick: () => { m.hidden = true; api.restartApp(); } }, '↻ ', t('menu.restart')),
    el('button', { onclick: () => { m.hidden = true; openSettings(); } }, gearIcon(), ' ', t('tab.settings')));
}
function legal(kind) {
  const d = modal('legalDlg', t('menu.' + kind));
  d.append(el('div', { className: 'legalBody' }, ...t('legal.' + kind).split('\n').map(p => el('p', { textContent: p }))));
  d.showModal();
}

// =================== Ajustes como ventana (Lunar): categorias a la izquierda + buscador ===================
const SET_CATS = [['game', '🎮'], ['general', '⚙'], ['account', '👤'], ['look', '🎨'], ['codes', '🎁'], ['discord', 'discord'], ['storage', '📁'], ['privacy', '🔒']];
let setCat = 'game', setQuery = '';
function openSettings(cat, code) {
  if (cat) setCat = cat;
  let d = document.querySelector('.setDlg');
  if (!d) {
    d = el('dialog', { className: 'xdlg setDlg' });
    d.append(el('div', { className: 'setWrap' },
      el('nav', { className: 'setNav' }, el('div', { className: 'setSearch' }, el('input', { id: 'setFind', placeholder: t('set.search'), oninput: e => { setQuery = e.target.value.trim().toLowerCase(); paintSettings(); } })),
        el('div', { id: 'setNavList' }), el('div', { className: 'grow' }), el('small', { className: 'muted', textContent: '© Bonth Client 2026' }), el('small', { className: 'muted', textContent: t('set.notAffiliated') })),
      el('div', { className: 'setMain' }, el('div', { className: 'setTop' }, el('h2', { id: 'setTitle' }), el('button', { className: 'x xclose', textContent: '✕', onclick: () => d.close() })), el('div', { id: 'setScroll', className: 'setScroll' }))));
    d.onclose = () => d.remove();
    document.body.append(d); d.showModal();
  }
  paintSettings().then(() => { if (code) { const i = document.querySelector('.setDlg .codeInput'); if (i) { i.value = code; i.focus(); } } });
}
window.openSettings = openSettings;
// Seccion con titulo, descripcion y (opcional) contenido apagado con desenfoque
function sect(title, desc, ...kids) { return el('section', { className: 'xsect' }, el('h3', { textContent: title }), desc ? el('p', { className: 'muted', textContent: desc }) : null, ...kids); }
function memoryBox(getMb, setMb) {
  const box = el('div', { className: 'memBox' });
  api.sysInfo().then(info => {
    const total = info.totalMb, freeMb = info.freeMb, max = Math.max(2048, total - 1024);
    const inp = el('input', { type: 'number', min: 512, max, step: 256, value: getMb() }), rng = el('input', { type: 'range', min: 512, max, step: 256, value: getMb(), className: 'memRange' });
    const set = v => { v = Math.max(512, Math.min(max, Math.round(+v || 0))); inp.value = v; rng.value = v; rng.style.setProperty('--p', ((v - 512) / (max - 512) * 100) + '%'); setMb(v); };
    inp.onchange = () => set(inp.value); rng.oninput = () => set(rng.value); set(getMb());
    box.append(el('div', { className: 'memTop' }, el('div', { className: 'memIn' }, '🖴 ', inp, el('span', { textContent: 'MB' })),
      el('small', { className: 'muted', textContent: t('mem.info', (total / 1024).toFixed(1), (freeMb / 1024).toFixed(1)) })), rng,
      el('div', { className: 'memEnds' }, el('small', { textContent: '512 MB' }), el('small', { textContent: (total / 1024).toFixed(1) + ' GB' })));
  });
  return box;
}
function resBox(o, onChange) {
  const W = el('input', { type: 'number', min: 0, max: 7680, value: o.w || '', placeholder: 'Auto' }), H = el('input', { type: 'number', min: 0, max: 4320, value: o.h || '', placeholder: 'Auto' });
  const ch = () => { o.w = Math.max(0, +W.value || 0); o.h = Math.max(0, +H.value || 0); onChange(); };
  W.oninput = () => { if (o.lock && o.w && o.h) H.value = Math.round(+W.value * o.h / o.w); ch(); }; H.oninput = () => { if (o.lock && o.w && o.h) W.value = Math.round(+H.value * o.w / o.h); ch(); };
  const presets = el('select', { onchange: e => { const [w, h] = e.target.value.split('x').map(Number); if (w) { W.value = w; H.value = h; ch(); } e.target.value = ''; } }, el('option', { value: '', textContent: '▦ ' + t('res.preset') }),
    ...['854x480', '1280x720', '1366x768', '1600x900', '1920x1080', '2560x1440', '3840x2160'].map(v => el('option', { value: v, textContent: v.replace('x', ' × ') })));
  const cb = (k, label) => { const c = el('input', { type: 'checkbox', checked: !!o[k] }); c.onchange = () => { o[k] = c.checked; onChange(); }; return el('label', { className: 'inline' }, c, ' ', label); };
  return el('div', { className: 'resBox' }, el('div', { className: 'resIn' }, el('span', { textContent: 'W' }), W, el('b', { textContent: '×' }), el('span', { textContent: 'H' }), H),
    el('div', { className: 'row' }, el('small', { className: 'muted', textContent: t('res.actions') }), presets),
    cb('fullscreen', t('res.full')), cb('maximized', t('res.max')), cb('lock', t('res.lock')));
}
function radio(name, opts, cur, onPick) {
  return el('div', { className: 'radios' }, ...opts.map(([v, label, hint, badge]) => {
    const r = el('input', { type: 'radio', name, checked: v === cur }); r.onchange = () => onPick(v);
    return el('label', { className: 'radio' }, r, el('div', {}, el('b', {}, label, badge ? el('span', { className: 'rec', textContent: badge }) : null), hint ? el('small', { className: 'muted', textContent: hint }) : null));
  }));
}
async function paintSettings() {
  const d = document.querySelector('.setDlg'); if (!d) return;
  $('#setNavList').replaceChildren(...SET_CATS.map(([id, ic]) => el('button', { className: 'setNavBtn' + (id === setCat && !setQuery ? ' on' : ''), onclick: () => { setCat = id; setQuery = ''; $('#setFind').value = ''; paintSettings(); } },
    el('span', { className: 'ic' }, ic === 'discord' ? icon('discord') : ic), t('setc.' + id))));
  const cats = setQuery ? SET_CATS.map(c => c[0]) : [setCat];
  $('#setTitle').textContent = setQuery ? t('set.results') : t('setc.' + setCat + '.title');
  const out = [];
  for (const c of cats) {
    const secs = await settingsCat(c);
    for (const sec of secs) { if (!setQuery || sec.textContent.toLowerCase().includes(setQuery)) out.push(sec); }
  }
  $('#setScroll').replaceChildren(...(out.length ? out : [el('p', { className: 'muted', textContent: t('set.noResults') })]));
}
window.paintSettings = paintSettings;
async function settingsCat(c) {
  const out = [];
  if (c === 'game') {
    out.push(sect(t('set.mem'), t('set.memDesc'), memoryBox(() => s.ramMb || s.ram * 1024, v => { s.ramMb = v; s.ram = Math.max(1, Math.round(v / 1024)); save(); })));
    s.resolution ||= { w: 0, h: 0 };
    out.push(sect(t('set.res'), t('set.resDesc'), resBox(s.resolution, () => save())));
    out.push(sect(t('set.onLaunch'), t('set.onLaunchDesc'), radio('onl', [['keep', t('set.keepOpen'), t('set.keepOpenHint'), t('set.recommended')], ['hide', t('set.hide'), t('set.hideHint')]], s.launcherOnPlay || 'keep', v => { s.launcherOnPlay = v; save(); })));
    out.push(sect(t('set.quitClose'), t('set.quitCloseDesc'), check(t('set.quitClose2'), 'quitOnClose')));
    if (s.showOnClose === undefined) s.showOnClose = true;
    out.push(sect(t('set.showClose'), t('set.showCloseDesc'), check(t('set.showClose2'), 'showOnClose')));
    out.push(sect(t('set.emoteSound'), '', check(t('set.emoteSound'), 'emoteSound'), slider(t('set.emoteVolume'), 'emoteVolume', 0, 1, v => Math.round(v * 100) + '%')));
  }
  if (c === 'general') {
    out.push(sect(t('web.setTitle'), t('web.setDesc'), webCodeBox()));
    if (s.msgNotify === undefined) s.msgNotify = true;
    out.push(sect(t('set.msgNotify'), t('set.msgNotifyDesc'), check(t('set.msgNotify'), 'msgNotify')));
    const asOn = await api.autostart();
    if (asOn === 'store') out.push(sect(t('set.autostart'), t('set.autostartStore'), el('button', { className: 'soft', textContent: t('set.autostartOpen'), onclick: () => api.autostart(true) })));
    else {
      const asChk = el('input', { type: 'checkbox', checked: !!asOn }); asChk.onchange = async () => { asChk.checked = await api.autostart(asChk.checked); };
      out.push(sect(t('set.autostart'), t('set.autostartDesc'), el('label', { className: 'inline' }, asChk, ' ', t('set.autostart'))));
    }
    const lang = el('select', {}, ...I18N.LANGS.map(([cc, n]) => el('option', { value: cc, textContent: n, selected: cc === I18N.lang })));
    lang.onchange = async () => { I18N.set(lang.value); s.lang = lang.value; await api.save(s); location.reload(); };
    out.push(sect(t('set.language'), t('set.languageDesc'), lang));
    out.push(sect(t('set.music'), '', check(t('set.loadMusic'), 'loadMusic'), check(t('set.ambient'), 'ambient', () => applyAmbient()), slider(t('set.volume'), 'volume', 0, 1, v => Math.round(v * 100) + '%'),
      check(t('set.gameMusicOn'), 'gameMusic'), slider(t('set.gameVolume'), 'gameVolume', 0, 1, v => Math.round(v * 100) + '%')));
  }
  if (c === 'account') {
    out.push(sect(t('set.msAccounts'), t('set.msHelp'), ...acc.list.map(a => el('div', { className: 'friendRow' + (a.uuid === acc.active ? ' online' : '') + (a.expired ? ' expired' : '') }, headImg(a.name),
      el('div', { className: 'info' }, el('b', { textContent: a.name }), el('small', { textContent: a.expired ? t('acct.expired') : a.uuid === acc.active ? t('acct.inUse') : t('acct.saved') })),
      a.expired ? el('button', { className: 'primary', textContent: t('acct.relogin'), onclick: run(addAccount) }) : a.uuid === acc.active ? null : el('button', { className: 'soft', textContent: t('acct.use'), onclick: run(async () => { paintAccounts(await api.switchAccount(a.uuid)); paintSettings(); }) }),
      el('button', { className: 'x', textContent: '✕', onclick: run(async () => { paintAccounts(await api.removeAccount(a.uuid)); paintSettings(); }) }))),
      el('button', { className: 'primary', textContent: t('acct.addMs'), onclick: run(async () => { await addAccount(); paintSettings(); }) })));
    if (s.allowRequests === undefined) s.allowRequests = true;
    out.push(sect(t('set.allowReq'), '', check(t('set.allowReq2'), 'allowRequests')));
  }
  if (c === 'look') out.push(sect(t('set.color'), t('set.colorHelp'), colorRow()), ...(XMAS ? [sect(t('set.effects'), '', check(t('set.snow'), 'snow'))] : []));
  if (c === 'codes') out.push(...await codesCards());
  if (c === 'discord') {
    if (s.discordRpc === undefined) s.discordRpc = true;
    const ap = () => api.discordApply();
    out.push(sect(t('dc.rpc'), '', check(t('dc.rpc2'), 'discordRpc', ap)), sect(t('dc.idle'), '', check(t('dc.idle2'), 'discordHideIdle', ap)));
    const sel = el('select', { onchange: e => { s.discordLang = e.target.value; save(); ap(); } }, el('option', { value: '', textContent: t('dc.auto', I18N.LANGS.find(l => l[0] === I18N.lang)[1]) }), ...I18N.LANGS.map(([cc, n]) => el('option', { value: cc, textContent: n, selected: s.discordLang === cc })));
    out.push(sect(t('dc.lang'), t('dc.langDesc'), sel), sect(t('dc.server'), t('dc.serverDesc'), el('button', { className: 'primary discordJoin', onclick: () => api.openExternal(DISCORD_URL) }, icon('discord'), ' ', t('dc.join'))));
  }
  if (c === 'storage') {
    out.push(sect(t('st.folders'), t('st.foldersDesc'), el('div', { className: 'row wrap' },
      el('button', { className: 'soft', onclick: () => api.instOpen(s.version, s.loader, 'root') }, icon('folder'), ' ', t('st.instance', s.version)),
      el('button', { className: 'soft', onclick: () => api.launcherLogs() }, icon('folder'), ' ', t('menu.launcherLogs')),
      el('button', { className: 'soft', onclick: () => api.gameLogs(s.version, s.loader) }, icon('folder'), ' ', t('menu.gameLogs')))));
    out.push(sect(t('set.version', $('#appVer').textContent.replace('v', '')), t('set.aboutText'), el('button', { className: 'soft', textContent: t('menu.checkUpdates'), onclick: () => { api.checkUpdate(); toast(t('menu.checking')); } })));
  }
  if (c === 'privacy') out.push(sect(t('menu.privacy'), '', ...t('legal.privacy').split('\n').map(p => el('p', { className: 'muted', textContent: p }))), sect(t('menu.terms'), '', el('button', { className: 'soft', textContent: t('menu.terms'), onclick: () => legal('terms') })));
  return out;
}

// =================== Configuracion de una version (pestanas como Lunar) ===================
const INST_TABS = ['content', 'worlds', 'datapacks', 'servers', 'files', 'gallery', 'java'];
let instTab = 'content', instKind = 'all';
function instKey() { return `${s.version}-${s.loader}`; }
function instCfg() { s.inst ||= {}; return (s.inst[instKey()] ||= {}); }
function openInstance(tab) {
  if (tab) instTab = tab;
  const v = s.version, l = s.loader, d = modal('instDlg', '');
  const head = d.querySelector('.xhead');
  head.replaceChildren(el('div', { className: 'instTitle' }, el('div', { className: 'instArt' }, el('img', { src: 'logo.png', alt: '' })), el('h2', { textContent: `MINECRAFT ${v}` }), el('span', { className: 'tag', textContent: l })),
    el('nav', { className: 'instTabs', id: 'instTabs' }), el('button', { className: 'x xclose', textContent: '✕', onclick: () => d.close() }));
  d.append(el('div', { id: 'instBody', className: 'instBody' }));
  d.showModal();
  paintInstance();
}
window.openInstance = openInstance;
const IT_ICON = { content: '📂', worlds: '🌍', datapacks: '🗄', servers: '🖧', files: '🗂', gallery: '📷', java: '☕' };
async function paintInstance() {
  const v = s.version, l = s.loader;
  $('#instTabs').replaceChildren(...INST_TABS.map(id => el('button', { className: id === instTab ? 'on' : '', onclick: () => { instTab = id; paintInstance(); } }, t('it.' + id))));
  const body = $('#instBody'); body.replaceChildren(el('div', { className: 'muted pad', textContent: t('loading') }));
  const out = [];
  if (instTab === 'content') {
    const kindSel = el('select', { onchange: e => { instKind = e.target.value; paintInstance(); } }, ...['all', 'mods', 'resourcepacks', 'shaders'].map(k => el('option', { value: k, textContent: t('ik.' + k), selected: k === instKind })));
    const q = el('input', { placeholder: t('it.searchContent') });
    const list = el('div', { className: 'mtTable' });
    const items = await api.instContent(v, l, instKind);
    const picked = new Set();
    const bulk = el('div', { className: 'mtBulk', hidden: true });
    const KIND_IC = { mods: '🧩', resourcepacks: '🖼', shaders: '✨' };
    const draw = () => {
      const f = q.value.trim().toLowerCase(), rows = (items.error ? [] : items).filter(x => !f || (x.title || x.file).toLowerCase().includes(f));
      for (const k of [...picked]) if (!rows.some(x => x.file === k)) picked.delete(k);
      const all = el('input', { type: 'checkbox', checked: rows.length > 0 && rows.every(x => picked.has(x.file)), onchange: e => { rows.forEach(x => e.target.checked ? picked.add(x.file) : picked.delete(x.file)); draw(); } });
      const head = el('div', { className: 'mtRow mtHead' }, el('label', { className: 'mtChk' }, all), el('span', { textContent: t('it.project') }), el('span', { textContent: t('it.version') }), el('span', { className: 'mtAct', textContent: t('it.actions') }));
      const body = rows.map(x => {
        const ic = x.icon && /^(https:\/\/cdn\.modrinth\.com\/|data:image\/png;base64,)/.test(x.icon) ? el('img', { className: 'mtIcon', src: x.icon, alt: '', onload: e => { if (e.target.naturalWidth <= 64) e.target.classList.add('px'); } }) : el('div', { className: 'mtIcon', textContent: KIND_IC[x.kind] });
        const name = x.title || prettyName(x.file);
        const more = el('button', { className: 'mtBtn', title: t('mp.more') }, icon('dots'));
        more.onclick = ev => { ev.stopPropagation(); rowMenu(more, x); };
        return el('div', { className: 'mtRow' + (x.enabled ? '' : ' off') + (picked.has(x.file) ? ' sel' : '') },
          el('label', { className: 'mtChk' }, el('input', { type: 'checkbox', checked: picked.has(x.file), onchange: e => { e.target.checked ? picked.add(x.file) : picked.delete(x.file); draw(); } })),
          el('div', { className: 'mtProj' }, ic, el('div', { className: 'mtTxt' }, el('b', { textContent: name }), el('small', { className: 'muted', textContent: x.desc ? x.desc : t('ik.' + x.kind) }))),
          el('div', { className: 'mtVer' }, el('b', { textContent: x.ver || (x.dir ? t('it.folderItem') : '—') }), el('small', { className: 'muted', textContent: x.file + (x.size ? ' · ' + (x.size / 1048576).toFixed(1) + ' MB' : '') })),
          el('div', { className: 'mtAct' },
            el('label', { className: 'switch', title: t('it.toggle') }, el('input', { type: 'checkbox', checked: x.enabled, onchange: run(async () => { await api.instToggle(v, l, x.kind, x.file); paintInstance(); }) }), el('i')),
            el('button', { className: 'mtBtn del', title: t('it.remove'), onclick: run(async () => { if (!(await askConfirm(t('it.removeQ', name), { title: t('it.remove'), ok: t('confirm.del') }))) return; await api.instRemove(v, l, x.kind, x.file); paintInstance(); }) }, icon('trash')),
            more));
      });
      list.replaceChildren(head, ...(body.length ? body : [el('div', { className: 'empty' }, el('p', { className: 'muted', textContent: t('it.noContent') }))]));
      const sel = rows.filter(x => picked.has(x.file));
      bulk.hidden = !sel.length;
      bulk.replaceChildren(el('b', { textContent: t('it.selected', sel.length) }), el('span', { className: 'grow' }),
        el('button', { className: 'soft', onclick: run(async () => { for (const x of sel) if (!x.enabled) await api.instToggle(v, l, x.kind, x.file); paintInstance(); }) }, t('it.enable')),
        el('button', { className: 'soft', onclick: run(async () => { for (const x of sel) if (x.enabled) await api.instToggle(v, l, x.kind, x.file); paintInstance(); }) }, t('it.disable')),
        el('button', { className: 'askOk', onclick: run(async () => { if (!(await askConfirm(t('it.removeManyQ', sel.length), { title: t('it.remove'), ok: t('confirm.del') }))) return; for (const x of sel) await api.instRemove(v, l, x.kind, x.file); paintInstance(); }) }, icon('trash'), ' ', t('confirm.del')));
    };
    // menu de una fila: abrir en Modrinth y abrir su carpeta
    const rowMenu = (btn, x) => {
      document.querySelectorAll('.packPop').forEach(z => z.remove());
      const pop = el('div', { className: 'packPop' });
      const close = () => { pop.remove(); document.removeEventListener('mousedown', away, true); };
      const away = e => { if (!pop.contains(e.target)) close(); };
      if (x.slug || x.id) pop.append(el('button', { onclick: () => { close(); api.openExternal(`https://modrinth.com/project/${x.slug || x.id}`); } }, t('it.onModrinth')));
      pop.append(el('button', { onclick: () => { close(); api.instOpen(v, l, x.kind); } }, t('it.folder')));
      const r = btn.getBoundingClientRect(); pop.style.top = (r.bottom + 6) + 'px'; pop.style.left = Math.max(8, r.right - 190) + 'px';
      document.body.append(pop); setTimeout(() => document.addEventListener('mousedown', away, true), 0);
    };
    q.oninput = draw; draw();
    const addKind = instKind === 'all' ? 'mods' : instKind;
    out.push(el('div', { className: 'instBar' }, kindSel, q, el('button', { className: 'soft', onclick: run(async () => { await api.instAdd(v, l, addKind); paintInstance(); }) }, '+ ', t('it.addFile')),
      el('button', { className: 'soft', onclick: () => api.instOpen(v, l, addKind) }, icon('folder'), ' ', t('it.folder')),
      el('button', { className: 'primary', onclick: () => { document.querySelector('.instDlg').close(); modTab = 'explore'; go('mods'); } }, icon('search'), ' ', t('it.explore'))), bulk, list);
  }
  if (instTab === 'worlds') {
    const w = await api.instWorlds(v, l);
    out.push(el('div', { className: 'instBar' }, el('span', { className: 'muted', textContent: t('it.worldsN', (w.error ? [] : w).length) }), el('span', { className: 'grow' }), el('button', { className: 'soft', onclick: () => api.instOpen(v, l, 'saves') }, icon('folder'), ' ', t('it.folder'))),
      el('div', { className: 'instList' }, ...((w.error ? [] : w).length ? w.map(x => el('div', { className: 'instRow' }, x.icon ? el('img', { className: 'icon', src: x.icon, alt: '' }) : el('div', { className: 'icon', textContent: '🌍' }),
        el('div', { className: 'info' }, el('b', { textContent: x.name }), el('small', { className: 'muted', textContent: t('it.lastPlayed', agoTxt(x.last)) + ' · ' + t('it.packsN', x.packs) })),
        el('button', { className: 'soft', textContent: t('it.datapacks'), onclick: () => { instTab = 'datapacks'; instWorld = x.id; paintInstance(); } }),
        el('button', { className: 'x', title: t('it.remove'), textContent: '✕', onclick: run(async () => { if (!(await askConfirm(t('it.removeWorldQ', x.name)))) return; await api.instRemove(v, l, 'saves', x.id); paintInstance(); }) })))
        : [el('div', { className: 'empty' }, el('p', { className: 'muted', textContent: t('it.noWorlds') }))])));
  }
  if (instTab === 'datapacks') {
    const w = await api.instWorlds(v, l), worlds = w.error ? [] : w;
    if (!worlds.length) out.push(el('div', { className: 'empty' }, el('p', { className: 'muted', textContent: t('it.noWorldsDp') })));
    else {
      if (!worlds.some(x => x.id === instWorld)) instWorld = worlds[0].id;
      const sel = el('select', { onchange: e => { instWorld = e.target.value; paintInstance(); } }, ...worlds.map(x => el('option', { value: x.id, textContent: x.name, selected: x.id === instWorld })));
      const packs = await api.instDatapacks(v, l, instWorld);
      out.push(el('div', { className: 'instBar' }, el('span', { className: 'muted', textContent: t('it.world') }), sel, el('span', { className: 'grow' }),
        el('button', { className: 'soft', onclick: run(async () => { await api.instAdd(v, l, 'datapacks', instWorld); paintInstance(); }) }, '+ ', t('it.addFile')),
        el('button', { className: 'soft', onclick: () => api.instOpen(v, l, 'datapack', instWorld) }, icon('folder'), ' ', t('it.folder'))),
        el('div', { className: 'instList' }, ...((packs.error ? [] : packs).length ? packs.map(p => el('div', { className: 'instRow' }, el('div', { className: 'icon', textContent: '🗄' }),
          el('div', { className: 'info' }, el('b', { textContent: p.file.replace(/\.zip$/i, '') }), el('small', { className: 'muted', textContent: p.size ? (p.size / 1048576).toFixed(2) + ' MB' : t('it.folderPack') })),
          el('button', { className: 'x', textContent: '✕', onclick: run(async () => { await api.instRemove(v, l, 'datapacks', p.file, instWorld); paintInstance(); }) })))
          : [el('div', { className: 'empty' }, el('p', { className: 'muted', textContent: t('it.noPacks') }))])));
    }
  }
  if (instTab === 'servers') out.push(...await serversTab(v, l));
  if (instTab === 'files') {
    const F = [['root', '🗂'], ['mods', '🧩'], ['resourcepacks', '🖼'], ['shaders', '✨'], ['saves', '🌍'], ['screenshots', '📷'], ['logs', '📜']];
    out.push(el('div', { className: 'fileGrid' }, ...F.map(([k, ic]) => el('button', { className: 'fileTile', onclick: () => api.instOpen(v, l, k) }, el('span', { className: 'big', textContent: ic }), el('b', { textContent: t('if.' + k) }), el('small', { className: 'muted', textContent: t('if.open') })))));
  }
  if (instTab === 'gallery') {
    const g = await api.instGallery(v, l), pics = g.error ? [] : g;
    out.push(el('div', { className: 'instBar' }, el('span', { className: 'muted', textContent: t('it.picsN', pics.length) }), el('span', { className: 'grow' }), el('button', { className: 'soft', onclick: () => api.instOpen(v, l, 'screenshots') }, icon('folder'), ' ', t('it.folder'))),
      pics.length ? el('div', { className: 'gallery' }, ...pics.map(p => el('button', { className: 'shot', title: p.file, onclick: () => api.instOpen(v, l, 'screenshots', p.file) }, el('img', { src: p.thumb, alt: '' }), el('small', { textContent: xDate(p.mtime) }))))
        : el('div', { className: 'empty' }, el('p', { className: 'muted', textContent: t('it.noPics') })));
  }
  if (instTab === 'java') out.push(...javaTab());
  body.replaceChildren(...out);
}
let instWorld = '';
// Seccion de la configuracion de la version con "Usar ajuste propio": apagada se ve borrosa y usa el ajuste general.
function ovSect(key, title, desc, build, label) {
  const cfg = instCfg(), o = (cfg[key] ||= { on: false });
  const content = el('div', { className: 'ovBody' + (o.on ? '' : ' off') }, build(o));
  const cb = el('input', { type: 'checkbox', checked: !!o.on }); cb.onchange = () => { o.on = cb.checked; content.classList.toggle('off', !o.on); save(); };
  return el('section', { className: 'xsect ov' }, el('div', { className: 'ovHead' }, el('div', {}, el('h3', { textContent: title }), el('p', { className: 'muted', textContent: desc })),
    el('label', { className: 'ovChk' }, el('span', { textContent: label || t('ov.override') }), cb, el('i'))), content);
}
function javaTab() {
  const out = [el('h2', { className: 'secTitle', textContent: t('it.javaTitle') })];
  out.push(ovSect('memory', '🖴 ' + t('set.mem'), t('set.memDescInst'), o => { if (!o.mb) o.mb = s.ramMb || s.ram * 1024; return memoryBox(() => o.mb, v => { o.mb = v; save(); }); }));
  out.push(ovSect('resolution', '🖵 ' + t('set.res'), t('set.resDescInst'), o => { if (!o.w) { o.w = 1280; o.h = 720; } return resBox(o, () => save()); }));
  out.push(ovSect('join', '🖧 ' + t('it.join'), t('it.joinDesc'), o => { const a = el('textarea', { className: 'joinIn', rows: 2, placeholder: t('it.joinPh'), value: o.address || '' }); a.oninput = () => { o.address = a.value.trim(); save(); }; return a; }, t('it.joinChk')));
  out.push(ovSect('account', '👤 ' + t('it.account'), t('it.accountDesc'), o => { if (!o.uuid) o.uuid = acc.active; return radio('acc', acc.list.map(a => [a.uuid, a.name]), o.uuid, v => { o.uuid = v; save(); }); }, t('it.accountChk')));
  out.push(ovSect('closeQuit', '🚀 ' + t('set.quitClose'), t('set.quitCloseDesc'), o => { const c = el('input', { type: 'checkbox', checked: !!o.v }); c.onchange = () => { o.v = c.checked; save(); }; return el('label', { className: 'inline' }, c, ' ', t('set.quitClose2')); }));
  out.push(ovSect('closeShow', '🚀 ' + t('set.showClose'), t('set.showCloseDesc'), o => { if (o.v === undefined) o.v = true; const c = el('input', { type: 'checkbox', checked: !!o.v }); c.onchange = () => { o.v = c.checked; save(); }; return el('label', { className: 'inline' }, c, ' ', t('set.showClose2')); }));
  return out;
}
async function serversTab(v, l) {
  let list = await api.instServers(v, l); if (list.error) list = [];
  const box = el('div', { className: 'instList servers' }), q = el('input', { placeholder: t('srv.search', list.length) });
  const saveList = run(async () => { await api.instServersSave(v, l, list); });
  const draw = () => {
    const f = q.value.trim().toLowerCase();
    box.replaceChildren(...(list.length ? list.map((x, i) => ({ x, i })).filter(({ x }) => !f || (x.name + x.ip).toLowerCase().includes(f)).map(({ x, i }) => {
      const stat = el('div', { className: 'srvStat' }, el('small', { className: 'muted', textContent: '…' }));
      api.pingServer(x.ip).then(p => {
        if (!p.ok) { stat.replaceChildren(el('small', { className: 'bad', textContent: t('srv.offline') })); return; }
        const bars = p.ms < 80 ? 5 : p.ms < 150 ? 4 : p.ms < 250 ? 3 : p.ms < 400 ? 2 : 1;
        stat.replaceChildren(el('div', { className: 'ping' }, el('span', { className: 'bars b' + bars }, ...[1, 2, 3, 4, 5].map(() => el('i'))), el('b', { textContent: p.ms + ' ms' })), el('small', { className: 'muted', textContent: t('srv.players', p.online.toLocaleString(), p.max.toLocaleString()) }));
        if (p.icon && !x.icon) { x.icon = p.icon; ic.replaceWith(ic = el('img', { className: 'icon', src: p.icon, alt: '' })); }
      });
      let ic = x.icon ? el('img', { className: 'icon', src: x.icon, alt: '' }) : el('div', { className: 'icon', textContent: '🖧' });
      return el('div', { className: 'instRow srv' }, el('span', { className: 'grip', textContent: '⋮⋮', title: t('srv.move') }), ic,
        el('div', { className: 'info' }, el('b', { textContent: x.name || 'Minecraft Server' }), el('small', { className: 'muted', textContent: x.ip })), stat,
        el('button', { className: 'iconBtn play', title: t('srv.join'), textContent: '▶', onclick: () => { const c = instCfg(); c.join = { on: true, address: x.ip, once: true }; save(); document.querySelector('.instDlg').close(); play(); setTimeout(() => { if (c.join && c.join.once) { c.join.on = false; delete c.join.once; save(); } }, 15000); } }),
        el('button', { className: 'iconBtn', title: t('srv.up'), textContent: '↑', disabled: i === 0, onclick: () => { [list[i - 1], list[i]] = [list[i], list[i - 1]]; saveList(); draw(); } }),
        el('button', { className: 'iconBtn', title: t('srv.edit'), textContent: '✎', onclick: () => editServer(x, () => { saveList(); draw(); }) }),
        el('button', { className: 'x', title: t('it.remove'), textContent: '✕', onclick: () => { list.splice(i, 1); saveList(); draw(); } }));
    }) : [el('div', { className: 'empty' }, el('p', { className: 'muted', textContent: t('srv.none') }))]));
  };
  q.oninput = draw; draw();
  const others = all.filter(x => x.id !== v);
  const imp = el('select', { onchange: run(async e => { const [fv, fl] = e.target.value.split('|'); e.target.value = ''; if (!fv) return; const r = await api.instServersImport(v, l, fv, fl); if (!r.error) { list = r; draw(); toast(t('srv.imported')); } }) },
    el('option', { value: '', textContent: '⇩ ' + t('srv.import') }), ...others.flatMap(x => x.loaders.map(lo => el('option', { value: x.id + '|' + lo, textContent: `${x.id} (${lo})` }))));
  return [el('div', { className: 'notice', textContent: t('srv.notice') }),
    el('div', { className: 'instBar' }, q, el('button', { className: 'iconBtn', title: t('srv.refresh'), textContent: '⟳', onclick: draw }), imp,
      el('button', { className: 'primary', onclick: () => { const x = { name: '', ip: '' }; editServer(x, () => { if (x.ip) { list.push(x); saveList(); draw(); } }); } }, '+ ', t('srv.add'))), box];
}
function editServer(x, done) {
  const d = modal('miniDlg', x.ip ? t('srv.edit') : t('srv.add'));
  const n = el('input', { value: x.name || '', placeholder: 'Minecraft Server' }), a = el('input', { value: x.ip || '', placeholder: 'play.example.net' });
  d.append(el('label', {}, el('span', { textContent: t('srv.name') }), n), el('label', {}, el('span', { textContent: t('srv.address') }), a),
    el('div', { className: 'row end' }, el('button', { className: 'soft', textContent: t('cancel'), onclick: () => d.close() }), el('button', { className: 'primary', textContent: t('save'), onclick: () => { if (!a.value.trim()) return; x.name = n.value.trim() || 'Minecraft Server'; x.ip = a.value.trim(); d.close(); done(); } })));
  d.showModal(); a.focus();
}

// =================== Amigos y mensajes ===================
let social = { friends: [], incoming: [], outgoing: [], online: 0, groups: [] }, socialTimer = 0, openChat = null;
const B_LOGO = '<svg viewBox="0 0 100 100" class="bLogo"><path d="M18 18h18v64H18z" transform="skewX(-8)"/><path d="M42 18h24c11 0 18 6 18 15 0 6-3 10-8 12 7 2 11 7 11 14 0 10-8 17-20 17H42V62h20c3 0 5-2 5-5s-2-5-5-5H42V40h18c3 0 5-2 5-5s-2-5-5-5H42z"/></svg>';
async function loadSocial() {
  if (!logged) return;
  const r = await api.social('list');
  if (r && !r.error) { const old = social; social = { groups: [], ...r }; paintFriends(); badge(); try { msgToasts(old, social); } catch {} }
}
// Aviso pequeno cuando llega un mensaje (de un amigo o de un grupo) y no tienes ese chat abierto. Se apaga en Ajustes.
let socialSeen = false;
function msgToasts(old, now) {
  if (!socialSeen) { socialSeen = true; return; } // la primera carga no avisa de lo viejo
  if (s.msgNotify === false || window.BONTH_GAME) return;
  for (const f of now.friends || []) {
    const o = (old.friends || []).find(x => x.name === f.name);
    if (f.unread > ((o && o.unread) || 0) && f.lastMsg && !f.lastMsg.mine && openChat !== f.name) toast(t('fr.newMsg', f.name) + ': ' + f.lastMsg.text);
  }
  for (const g of now.groups || []) {
    const o = (old.groups || []).find(x => x.id === g.id);
    if (g.unread > ((o && o.unread) || 0) && g.lastMsg && !g.lastMsg.mine) toast(t('gr.newMsg', g.name) + ': ' + (g.lastMsg.from ? g.lastMsg.from + ': ' : '') + (g.lastMsg.from ? g.lastMsg.text : sysText(g.lastMsg.text)));
  }
  for (const n of now.incoming || []) if (!(old.incoming || []).includes(n)) toast(t('fr.newReq', n));
}
function badge() {
  const n = social.friends.reduce((a, f) => a + (f.unread || 0), 0) + social.incoming.length + (social.groups || []).reduce((a, g) => a + (g.unread || 0), 0);
  const b = document.querySelector('#rail button[data-tab="chats"]'); if (!b) return;
  let dot = b.querySelector('.railBadge'); if (!dot) { dot = el('i', { className: 'railBadge' }); b.append(dot); }
  dot.textContent = n > 9 ? '9+' : n; dot.hidden = !n;
}
let frTab = 'friends';
// Lista de solicitudes: recibidas (aceptar / rechazar) y enviadas (cancelar)
function requestsView(after) {
  const done = () => loadSocial().then(() => after && after());
  const recv = social.incoming.map(n => el('div', { className: 'frRow req' }, headImg(n), el('div', { className: 'info' }, el('b', { textContent: n }), el('small', { className: 'muted', textContent: t('fr.wantsFriend') })),
    el('button', { className: 'iconBtn ok', title: t('fr.accept'), textContent: '✓', onclick: run(async () => { await api.social('accept', { name: n }); toast(t('fr.accepted', n)); done(); }) }),
    el('button', { className: 'iconBtn', title: t('fr.decline'), textContent: '✕', onclick: run(async () => { await api.social('decline', { name: n }); done(); }) })));
  const sent = social.outgoing.map(n => el('div', { className: 'frRow req' }, headImg(n), el('div', { className: 'info' }, el('b', { textContent: n }), el('small', { className: 'muted', textContent: t('fr.waiting') })),
    el('button', { className: 'soft small', textContent: t('fr.cancelReq'), onclick: run(async () => { await api.social('cancel', { name: n }); toast(t('fr.canceled', n)); done(); }) })));
  return el('div', { className: 'frReqView' },
    el('h4', { className: 'frSub', textContent: t('fr.received', social.incoming.length) }),
    ...(recv.length ? recv : [el('small', { className: 'muted frNone', textContent: t('fr.noReceived') })]),
    el('h4', { className: 'frSub', textContent: t('fr.sentTitle', social.outgoing.length) }),
    ...(sent.length ? sent : [el('small', { className: 'muted frNone', textContent: t('fr.noSent') })]));
}
function paintFriends() {
  const p = $('#friendsPanel'); if (!p) return;
  const add = el('button', { className: 'iconBtn', title: t('fr.add'), textContent: '+', onclick: addFriend });
  const head = el('div', { className: 'frHead' }, el('b', { textContent: t('fr.head', social.online) }), add);
  if (!logged) { p.replaceChildren(head, el('div', { className: 'frEmpty' }, el('div', { className: 'bLogoWrap', innerHTML: B_LOGO }), el('small', { className: 'muted', textContent: t('fr.login') }))); return; }
  const nReq = social.incoming.length;
  const tabs = el('div', { className: 'seg wide frTabs' },
    el('button', { className: frTab === 'friends' ? 'on' : '', onclick: () => { frTab = 'friends'; paintFriends(); } }, t('fr.tabFriends', social.friends.length)),
    el('button', { className: frTab === 'groups' ? 'on' : '', onclick: () => { frTab = 'groups'; paintFriends(); } }, t('gr.tab'), groupUnread() ? el('i', { className: 'unread', textContent: groupUnread() }) : null),
    el('button', { className: frTab === 'requests' ? 'on' : '', onclick: () => { frTab = 'requests'; paintFriends(); } }, t('fr.tabRequests'), nReq ? el('i', { className: 'unread', textContent: nReq }) : null));
  if (frTab === 'requests') { p.replaceChildren(head, tabs, requestsView()); return; }
  if (frTab === 'groups') { p.replaceChildren(head, tabs, groupsView()); return; }
  const list = social.friends.length ? el('div', { className: 'frList' }, ...social.friends.map(f => el('div', { className: 'frRow' + (f.online ? ' on' : ''), onclick: () => chatWith(f.name), oncontextmenu: e => { e.preventDefault(); friendMenu(e, f); } },
      el('div', { className: 'frHeadWrap' }, headImg(f.name), el('i', { className: 'st' })),
      el('div', { className: 'info' }, el('b', { textContent: f.name }), el('small', { className: 'muted', textContent: f.online ? (f.playing ? t('fr.playing', f.playing) : t('fr.on')) : f.last ? t('fr.lastSeen', agoTxt(f.last)) : t('fr.offline') })),
      f.unread ? el('i', { className: 'unread', textContent: f.unread }) : null)))
    : el('div', { className: 'frEmpty' }, el('div', { className: 'bLogoWrap', innerHTML: B_LOGO }), el('small', { className: 'muted', textContent: t('fr.empty') }));
  const hint = nReq ? el('button', { className: 'frReqHint', onclick: () => { frTab = 'requests'; paintFriends(); } }, t('fr.requests', nReq), ' →') : null;
  p.replaceChildren(head, tabs, hint, list);
}
function friendMenu(e, f) {
  document.querySelectorAll('.ctxMenu').forEach(m => m.remove());
  const m = el('div', { className: 'pop ctxMenu' },
    el('button', { onclick: () => { m.remove(); chatWith(f.name); } }, '💬 ', t('fr.message')),
    el('button', { className: 'danger', onclick: run(async () => { m.remove(); if (!(await askConfirm(t('fr.removeQ', f.name)))) return; await api.social('remove', { name: f.name }); toast(t('fr.removed', f.name)); loadSocial(); }) }, '🗑 ', t('fr.remove')));
  m.style.left = Math.min(e.clientX, innerWidth - 200) + 'px'; m.style.top = Math.min(e.clientY, innerHeight - 100) + 'px';
  document.body.append(m);
  setTimeout(() => document.addEventListener('click', () => m.remove(), { once: true }), 0);
}
function addFriend() {
  if (!logged) { toast(t('acct.needLogin')); return; }
  const d = modal('miniDlg', t('fr.add'));
  const inp = el('input', { placeholder: t('fr.addPh'), maxLength: 16 });
  const send = run(async () => {
    const n = inp.value.trim(); if (!/^[A-Za-z0-9_]{3,16}$/.test(n)) { toast(t('fr.badName')); return; }
    const r = await api.social('request', { name: n });
    if (r && r.error) throw new Error({ 'no usa Bonth Client': t('fr.e.noClient', n), 'ya son amigos': t('fr.e.already'), 'nombre invalido': t('fr.badName') }[r.error] || r.error);
    toast(r.accepted ? t('fr.accepted', n) : t('fr.sent', n)); d.close(); loadSocial();
  });
  inp.onkeydown = e => { if (e.key === 'Enter') send(); };
  d.append(el('p', { className: 'muted', textContent: t('fr.addHelp') }), inp, el('div', { className: 'row end' }, el('button', { className: 'soft', textContent: t('cancel'), onclick: () => d.close() }), el('button', { className: 'primary', textContent: t('fr.send'), onclick: send })));
  d.showModal(); inp.focus();
}
// =================== Iniciar sesion en la web (bonthclient.site) con el launcher ===================
function webLoginAsk(code) {
  if (!code) return;
  document.querySelectorAll('.webLoginDlg').forEach(x => x.close());
  const d = modal('miniDlg webLoginDlg', t('web.title'));
  const who = (typeof acc !== 'undefined' && acc.list && acc.list.find(a => a.uuid === acc.active)) || null;
  if (!logged || !who) { d.append(el('p', { className: 'muted', textContent: t('web.needLogin') }), el('div', { className: 'row end' }, el('button', { className: 'primary', textContent: 'OK', onclick: () => d.close() }))); d.showModal(); return; }
  const ok = run(async () => { const r = await api.webApprove(code); if (r && r.error) throw new Error(r.error === 'codigo vencido' ? t('web.expired') : r.error); toast(t('web.done')); d.close(); });
  d.append(el('div', { className: 'chatWho' }, headImg(who.name), el('div', {}, el('b', { textContent: who.name }), el('small', { className: 'muted', textContent: t('web.asWho') }))),
    el('p', { className: 'muted', textContent: t('web.desc') }), el('div', { className: 'webCode', textContent: code }),
    el('div', { className: 'row end' }, el('button', { className: 'soft', textContent: t('cancel'), onclick: () => d.close() }), el('button', { className: 'primary', textContent: t('web.confirm'), onclick: ok })));
  d.showModal();
}
window.webLoginAsk = webLoginAsk;
api.on('webLogin', d => webLoginAsk(d && d.code));
setTimeout(async () => { try { webLoginAsk(await api.webLoginPending()); } catch {} }, 2500);
function webCodeBox() {
  const inp = el('input', { placeholder: 'ABC123', maxLength: 8, style: 'max-width:160px;text-transform:uppercase' });
  return el('div', { className: 'row' }, inp, el('button', { className: 'soft', textContent: t('web.linkBtn'), onclick: () => { const c = inp.value.trim().toUpperCase().replace(/[^A-Z0-9]/g, ''); if (c.length >= 6) webLoginAsk(c); else toast(t('web.badCode')); } }));
}

// =================== Grupos ===================
const groupUnread = () => (social.groups || []).reduce((a, g) => a + (g.unread || 0), 0);
const GR_ERR = { 'elige amigos': 'gr.e.pick', 'solo puedes agregar a tus amigos': 'gr.e.friends', 'ya esta en el grupo': 'gr.e.inGroup', 'grupo lleno': 'gr.e.full', 'demasiados grupos': 'gr.e.many', 'grupo no existe': 'gr.e.gone', 'vas muy rapido': 'chat.slow' };
const grErr = e => (GR_ERR[e] ? t(GR_ERR[e]) : e);
function groupRow(g, after) {
  const last = g.lastMsg ? (g.lastMsg.mine ? t('chats.you') + ' ' : g.lastMsg.from ? g.lastMsg.from + ': ' : '') + (g.lastMsg.from ? g.lastMsg.text : sysText(g.lastMsg.text)) : t('gr.members', g.members.length);
  return el('div', { className: 'frRow click', onclick: () => { if (after) after(); groupChat(g.id); } },
    el('div', { className: 'grAvatar', textContent: (g.name || 'G').slice(0, 1).toUpperCase() }),
    el('div', { className: 'info' }, el('b', { textContent: g.name }), el('small', { className: 'muted', textContent: last })),
    g.unread ? el('i', { className: 'unread', textContent: g.unread }) : null);
}
function groupsView(after) {
  const gs = social.groups || [];
  return el('div', { className: 'frList' }, el('button', { className: 'primary small grNew', onclick: () => { if (after) after(); createGroup(); } }, '+ ', t('gr.new')),
    ...(gs.length ? gs.map(g => groupRow(g, after)) : [el('div', { className: 'frEmpty' }, el('small', { className: 'muted', textContent: t('gr.empty') }))]));
}
// Crear grupo: nombre y amigos (o agregar amigos a un grupo que ya existe)
function createGroup(addTo) {
  if (!logged) { toast(t('acct.needLogin')); return; }
  const g = addTo ? (social.groups || []).find(x => x.id === addTo) : null;
  const d = modal('miniDlg grDlg', addTo ? t('gr.addTitle') : t('gr.new'));
  const picked = new Set();
  const name = addTo ? null : el('input', { placeholder: t('gr.namePh'), maxLength: 32 });
  const list = el('div', { className: 'grPick' }, ...social.friends.filter(f => !g || !g.members.some(m => m.toLowerCase() === f.name.toLowerCase())).map(f => {
    const row = el('label', { className: 'frRow click' }, el('input', { type: 'checkbox', onchange: e => { if (e.target.checked) picked.add(f.name); else picked.delete(f.name); } }), headImg(f.name), el('div', { className: 'info' }, el('b', { textContent: f.name })));
    return row;
  }));
  if (!list.children.length) list.append(el('small', { className: 'muted', textContent: addTo ? t('gr.allIn') : t('fr.empty') }));
  const ok = run(async () => {
    if (!picked.size) { toast(t('gr.e.pick')); return; }
    if (addTo) {
      for (const n of picked) { const r = await api.social('group-add', { id: addTo, name: n }); if (r && r.error) throw new Error(grErr(r.error)); }
      toast(t('gr.added', picked.size)); d.close(); loadSocial(); return;
    }
    const r = await api.social('group-create', { name: name.value.trim(), members: [...picked] });
    if (r && r.error) throw new Error(grErr(r.error));
    d.close(); await loadSocial(); groupChat(r.id);
  });
  d.append(name, el('p', { className: 'muted', textContent: t('gr.pickHelp') }), list, el('div', { className: 'row end' }, el('button', { className: 'soft', textContent: t('cancel'), onclick: () => d.close() }), el('button', { className: 'primary', textContent: addTo ? t('gr.add') : t('gr.create'), onclick: ok })));
  d.showModal(); if (name) name.focus();
}
// Chat de grupo: muestra quien escribio cada mensaje; arriba, agregar amigos y salir del grupo
// Boton para volver a la lista de chats (en vez de cerrar todo)
function chatBack(d) {
  const b = el('button', { className: 'x chatBack', title: t('chat.back'), innerHTML: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M15 18l-6-6 6-6"/></svg>', onclick: () => { d.close(); openChats(); } });
  d.querySelector('.xhead').prepend(b);
}
function groupChat(id) {
  document.querySelectorAll('.chatDlg').forEach(x => x.close());
  const d = modal('chatDlg', '');
  const g = (social.groups || []).find(x => x.id === id) || { id, name: t('gr.group'), members: [] };
  const who = el('small', { className: 'muted', textContent: t('gr.members', g.members.length) + ' · ' + g.members.join(', ') });
  const title = el('b', { textContent: g.name });
  chatBack(d);
  d.querySelector('.xhead h2').replaceWith(el('div', { className: 'chatWho' }, el('div', { className: 'grAvatar', textContent: (g.name || 'G').slice(0, 1).toUpperCase() }), el('div', {}, title, who),
    el('button', { className: 'soft small', textContent: '+ ' + t('gr.add'), onclick: () => { d.close(); createGroup(id); } }),
    el('button', { className: 'soft small danger', textContent: t('gr.leave'), onclick: run(async () => { if (!(await askConfirm(t('gr.leaveQ', g.name)))) return; const r = await api.social('group-leave', { id }); if (r && r.error) throw new Error(grErr(r.error)); toast(t('gr.left', g.name)); d.close(); loadSocial(); }) })));
  const log = el('div', { className: 'chatLog' }), inp = el('input', { placeholder: t('gr.msgPh', g.name), maxLength: 500 });
  let last = '';
  const load = async () => {
    const r = await api.social('group-history', { id }); if (!r || r.error) { if (r && r.error === 'grupo no existe') d.close(); return; }
    title.textContent = r.name; who.textContent = t('gr.members', r.members.length) + ' · ' + r.members.join(', ');
    const key = JSON.stringify(r.messages.map(m => m.at));
    if (key === last) return; last = key;
    const atBottom = log.scrollHeight - log.scrollTop - log.clientHeight < 40;
    log.replaceChildren(...(r.messages.length ? r.messages.map(m => m.system ? el('div', { className: 'msgSys', textContent: sysText(m.text) })
      : el('div', { className: 'msg' + (m.mine ? ' mine' : '') }, m.mine ? null : el('i', { className: 'msgFrom', textContent: m.from }), el('span', { textContent: m.text }), el('small', { textContent: new Date(m.at).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) })))
      : [el('div', { className: 'frEmpty' }, el('small', { className: 'muted', textContent: t('gr.hi') }))]));
    if (atBottom || !log.dataset.init) { log.scrollTop = log.scrollHeight; log.dataset.init = 1; }
  };
  const send = run(async () => { const text = inp.value.trim(); if (!text) return; inp.value = ''; const r = await api.social('group-send', { id, text }); if (r && r.error) { inp.value = text; throw new Error(grErr(r.error)); } await load(); });
  inp.onkeydown = e => { if (e.key === 'Enter') send(); };
  d.append(log, el('div', { className: 'chatInput' }, inp, el('button', { className: 'primary', textContent: '➤', onclick: send })));
  d.showModal(); inp.focus();
  load().then(() => loadSocial());
  const tm = setInterval(load, 4000);
  d.addEventListener('close', () => { clearInterval(tm); loadSocial(); });
}
window.groupChat = groupChat;

// Lista de chats y solicitudes (icono de la barra izquierda)
function openChats() {
  const d = modal('chatsDlg', t('chats.title'));
  const body = el('div', { className: 'chatsBody' });
  const draw = () => {
    body.replaceChildren(
      el('div', { className: 'row' }, el('button', { className: 'primary', onclick: () => { d.close(); addFriend(); } }, '+ ', t('fr.add')), el('button', { className: 'soft', onclick: () => { d.close(); createGroup(); } }, '+ ', t('gr.new'))),
      (social.incoming.length || social.outgoing.length) ? requestsView(draw) : null,
      (social.groups || []).length ? el('h4', { textContent: t('gr.tab') }) : null,
      ...(social.groups || []).map(g => groupRow(g, () => d.close())),
      el('h4', { textContent: t('chats.conv') }),
      ...(social.friends.length ? [...social.friends].sort((a, b) => ((b.lastMsg && b.lastMsg.at) || 0) - ((a.lastMsg && a.lastMsg.at) || 0)).map(f => el('div', { className: 'frRow click' + (f.online ? ' on' : ''), onclick: () => { d.close(); chatWith(f.name); } },
        el('div', { className: 'frHeadWrap' }, headImg(f.name), el('i', { className: 'st' })),
        el('div', { className: 'info' }, el('b', { textContent: f.name }), el('small', { className: 'muted', textContent: f.lastMsg ? (f.lastMsg.mine ? t('chats.you') + ' ' : '') + f.lastMsg.text : t('chats.noMsgs') })),
        f.unread ? el('i', { className: 'unread', textContent: f.unread }) : null))
        : [el('div', { className: 'frEmpty' }, el('div', { className: 'bLogoWrap', innerHTML: B_LOGO }), el('small', { className: 'muted', textContent: t('fr.empty') }))]),
  );
  };
  d.append(body); draw(); d.showModal();
  loadSocial().then(draw);
}
window.openChats = openChats;
// Ventana de chat con un amigo (se actualiza sola mientras esta abierta)
function chatWith(name) {
  document.querySelectorAll('.chatDlg').forEach(x => x.close());
  const d = modal('chatDlg', '');
  const f = social.friends.find(x => x.name === name) || { name };
  chatBack(d);
  d.querySelector('.xhead h2').replaceWith(el('div', { className: 'chatWho' }, headImg(name), el('div', {}, el('b', { textContent: name }), el('small', { className: 'muted', textContent: f.online ? t('fr.on') : t('fr.offline') }))));
  const log = el('div', { className: 'chatLog' }), inp = el('input', { placeholder: t('chat.ph', name), maxLength: 500 });
  let last = '';
  const load = async () => {
    const r = await api.social('history', { name }); if (!r || r.error) return;
    const key = JSON.stringify(r.messages.map(m => m.at));
    if (key === last) return; last = key;
    const atBottom = log.scrollHeight - log.scrollTop - log.clientHeight < 40;
    log.replaceChildren(...(r.messages.length ? r.messages.map(m => el('div', { className: 'msg' + (m.mine ? ' mine' : '') }, el('span', { textContent: m.text }), el('small', { textContent: new Date(m.at).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) })))
      : [el('div', { className: 'frEmpty' }, el('small', { className: 'muted', textContent: t('chat.empty', name) }))]));
    if (atBottom || !log.dataset.init) { log.scrollTop = log.scrollHeight; log.dataset.init = 1; }
  };
  const send = run(async () => { const text = inp.value.trim(); if (!text) return; inp.value = ''; const r = await api.social('send', { name, text }); if (r && r.error) { inp.value = text; throw new Error(r.error === 'vas muy rapido' ? t('chat.slow') : r.error); } await load(); });
  inp.onkeydown = e => { if (e.key === 'Enter') send(); };
  d.append(log, el('div', { className: 'chatInput' }, inp, el('button', { className: 'primary', textContent: '➤', onclick: send })));
  d.showModal(); inp.focus();
  load().then(() => loadSocial());
  const tm = setInterval(load, 4000); openChat = name;
  d.addEventListener('close', () => { clearInterval(tm); openChat = null; loadSocial(); });
}

// =================== Cambiador de skin ===================
let skinState = { profile: null, preview: null, variant: 'CLASSIC', tab: 'skin', defaults: null }, skinViewer = null;
async function paintSkins() {
  const body = $('#skinsBody');
  if (!logged) { body.replaceChildren(el('div', { className: 'empty' }, el('p', { className: 'muted', textContent: t('acct.needLogin') }))); return; }
  const S = skinState;
  if (!S.profile) { body.replaceChildren(el('p', { className: 'muted pad', textContent: t('loading') })); const p = await api.skinProfile(); if (p && !p.error) { S.profile = p; S.preview = p.skin; S.variant = p.variant; } else S.profileError = p && p.error; }
  const cur = acc.list.find(a => a.uuid === acc.active);
  // izquierda: buscar, subir, modelo, skins por defecto, looks guardados
  const q = el('input', { placeholder: t('sk.searchPh') });
  const search = run(async () => { const n = q.value.trim(); if (!n) return; const r = await api.skinOfUser(n); if (r.error) throw new Error(t('sk.noUser', n)); S.preview = r.skin; S.variant = r.variant; paintSkins(); });
  q.onkeydown = e => { if (e.key === 'Enter') search(); };
  const model = el('div', { className: 'seg' }, ...[['CLASSIC', t('sk.classic')], ['SLIM', t('sk.slim')]].map(([v, l]) => el('button', { className: S.variant === v ? 'on' : '', textContent: l, onclick: () => { S.variant = v; paintSkins(); } })));
  if (!S.defaults) { S.defaults = []; api.defaultSkins().then(r => { S.defaults = r && !r.error ? r : []; if ($('#skins').classList.contains('on')) paintSkins(); }); }
  const defGrid = el('div', { className: 'skinGrid' }, ...(S.defaults || []).filter(x => x.skin).map(x => skinTile(x.skin, x.variant, x.id[0].toUpperCase() + x.id.slice(1), t(x.variant === 'SLIM' ? 'sk.slim' : 'sk.classic'))));
  s.looks ||= [];
  const looks = el('div', { className: 'skinGrid' }, ...s.looks.map((lk, i) => { const tile = skinTile(lk.skin, lk.variant, lk.name, t(lk.variant === 'SLIM' ? 'sk.slim' : 'sk.classic'), () => { if (lk.cape !== undefined) S.cape = lk.cape; });
    tile.append(el('button', { className: 'x tileX', textContent: '✕', title: t('it.remove'), onclick: e => { e.stopPropagation(); s.looks.splice(i, 1); save(); paintSkins(); } })); return tile; }));
  const left = el('div', { className: 'skinLeft' },
    el('div', { className: 'skinTop' }, el('h2', { textContent: t('sk.title') }), el('span', { className: 'grow' }),
      el('button', { className: 'soft', onclick: run(async () => { const r = await api.skinReset(); if (r && r.error) throw new Error(r.error); S.profile = null; toast(t('sk.resetOk')); paintSkins(); }) }, '↺ ', t('sk.reset')),
      el('button', { className: 'primary applyBtn', disabled: !S.preview, onclick: run(async () => { const r = await api.skinApply(S.preview, S.variant); if (r && r.error) throw new Error(t('sk.applyErr', r.error)); if (S.cape !== undefined) await api.capeSet(S.cape); S.profile = null; skinKey = ''; toast(t('sk.applied')); refreshSkin(); paintSkins(); }) }, t('sk.apply'))),
    el('div', { className: 'skinSearch' }, el('div', { className: 'searchIn' }, '🔍', q, el('button', { className: 'soft', textContent: t('sk.search'), onclick: search })),
      el('button', { className: 'soft', onclick: run(async () => { const r = await api.skinPick(); if (!r) return; if (r.error) throw new Error(r.error === 'size' ? t('sk.badSize') : r.error); S.preview = r.skin; paintSkins(); }) }, '⇪ ', t('sk.upload'))),
    sect(t('sk.model'), t('sk.modelDesc'), model),
    S.profileError ? el('div', { className: 'notice warn', textContent: t('sk.profileErr') }) : null,
    s.looks.length ? sect(t('sk.saved'), t('sk.savedDesc'), looks) : null,
    (S.defaults || []).some(x => x.skin) ? sect(t('sk.defaults'), t('sk.defaultsDesc'), defGrid) : null);
  // derecha: vista 3D, capas y guardar look
  const cv = el('canvas', { width: 340, height: 440, className: 'skinCv' });
  const tabs = el('div', { className: 'seg wide' }, ...['skin', 'cape'].map(id => el('button', { className: S.tab === id ? 'on' : '', textContent: t('sk.tab.' + id), onclick: () => { S.tab = id; paintSkins(); } })));
  const capes = S.tab === 'cape' ? el('div', { className: 'capeGrid' },
    el('button', { className: 'capeTile' + (S.cape === null || (S.cape === undefined && !(S.profile && S.profile.capes.some(c => c.active))) ? ' on' : ''), onclick: () => { S.cape = null; paintSkins(); } }, el('span', { className: 'none', textContent: '∅' }), el('small', { textContent: t('sk.noCape') })),
    ...((S.profile && S.profile.capes) || []).map(c => el('button', { className: 'capeTile' + ((S.cape === undefined ? c.active : S.cape === c.id) ? ' on' : ''), onclick: () => { S.cape = c.id; paintSkins(); } }, capeImg(c.img), el('small', { textContent: c.alias || 'Cape' }))),
    !(S.profile && S.profile.capes.length) ? el('small', { className: 'muted', textContent: t('sk.noCapes') }) : null) : null;
  const right = el('div', { className: 'skinRight panel' }, tabs, S.tab === 'skin' ? cv : capes,
    el('button', { className: 'soft wide', disabled: !S.preview, onclick: () => { const name = prompt(t('sk.lookName'), t('sk.lookDefault', s.looks.length + 1)); if (!name) return; s.looks.unshift({ name: name.slice(0, 24), skin: S.preview, variant: S.variant, cape: S.cape }); s.looks = s.looks.slice(0, 24); save(); toast(t('sk.lookSaved')); paintSkins(); } }, '🔖 ', t('sk.saveLook')),
    el('div', { className: 'skinWho' + (cur && cur.expired ? ' expired' : '') }, cur ? headImg(cur.name) : null, el('b', { textContent: cur ? cur.name : '' })));
  body.replaceChildren(el('div', { className: 'skinWrap' }, left, right));
  if (S.tab === 'skin') {
    try { skinViewer && skinViewer.stop && skinViewer.stop(); } catch {}
    skinViewer = new Viewer(cv, { interactive: true, yaw: 0.5, focus: { cy: 17, size: 44 } });
    if (S.preview) { try { await Viewer.setSkin(S.preview, S.variant === 'SLIM'); S.dirty = true; } catch {} }
    skinViewer.set({ items: [] }); skinViewer.start && skinViewer.start();
  }
}
window.paintSkins = paintSkins;
// Miniatura de una skin (cara frontal) dibujada desde la textura
function skinTile(data, variant, name, sub, extra) {
  const S = skinState, c = el('canvas', { width: 64, height: 128, className: 'skinThumb' });
  const im = new Image(); im.onload = () => { const g = c.getContext('2d'); g.imageSmoothingEnabled = false; const sw = variant === 'SLIM' ? 3 : 4;
    g.drawImage(im, 8, 8, 8, 8, 16, 0, 32, 32); g.drawImage(im, 40, 8, 8, 8, 16, 0, 32, 32); g.drawImage(im, 20, 20, 8, 12, 16, 32, 32, 48);
    g.drawImage(im, 44, 20, sw, 12, 16 - sw * 4, 32, sw * 4, 48); g.drawImage(im, im.height === 64 ? 36 : 44, im.height === 64 ? 52 : 20, sw, 12, 48, 32, sw * 4, 48);
    g.drawImage(im, 4, 20, 4, 12, 16, 80, 16, 48); g.drawImage(im, im.height === 64 ? 20 : 4, im.height === 64 ? 52 : 20, 4, 12, 32, 80, 16, 48); };
  im.src = data;
  return el('button', { className: 'skinTile' + (S.preview === data ? ' on' : ''), onclick: () => { S.preview = data; S.variant = variant || 'CLASSIC'; extra && extra(); S.tab = 'skin'; paintSkins(); } }, c, el('b', { textContent: name }), el('small', { className: 'muted', textContent: sub }));
}
function capeImg(data) {
  const c = el('canvas', { width: 40, height: 64 }); const im = new Image();
  im.onload = () => { const g = c.getContext('2d'); g.imageSmoothingEnabled = false; const k = im.width / 64; g.drawImage(im, 1 * k, 1 * k, 10 * k, 16 * k, 0, 0, 40, 64); };
  im.src = data; return c;
}

// =================== Arranque de todo lo nuevo ===================
window.extraInit = () => {
  paintNews().catch(() => {}); // las noticias con boton para abrirlas
  // Discord
  const db = $('#discordBtn'); db.replaceChildren(icon('discord')); db.title = t('dc.tooltip'); db.onclick = () => api.openExternal(DISCORD_URL);
  // Menu Bonth Client + historial
  $('#crumbMenuBtn').onclick = e => { e.stopPropagation(); crumbMenu(); $('#crumbMenu').hidden = !$('#crumbMenu').hidden; };
  document.addEventListener('click', e => { if (!e.target.closest('.crumbs')) $('#crumbMenu').hidden = true; });
  $('#navBack').replaceChildren(icon('back')); $('#navFwd').replaceChildren(icon('fwd'));
  $('#navBack').onclick = () => { if (hist.i > 0) { hist.i--; go(hist.list[hist.i], true); navBtns(); } };
  $('#navFwd').onclick = () => { if (hist.i < hist.list.length - 1) { hist.i++; go(hist.list[hist.i], true); navBtns(); } };
  document.addEventListener('mouseup', e => { if (e.button === 3) $('#navBack').click(); if (e.button === 4) $('#navFwd').click(); });
  paintCrumb('launchpad'); navBtns();
  // Botones de configuracion de la version
  try { initPacks(); } catch (e) { console.error(e); }
  for (const id of ['#heroInstSet', '#verInstSet']) { const b = $(id); if (b) { b.replaceChildren(icon('settings'), el('span', { textContent: ' ' + t('inst.settings') })); b.title = t('inst.settingsTip'); b.onclick = () => openInstance(); } }
  // Amigos: al iniciar y cada 25 s (solo con la ventana visible y sin jugar)
  paintFriends(); loadSocial().catch(() => {});
  clearInterval(socialTimer);
  socialTimer = setInterval(() => { if (!document.hidden && !window.BONTH_GAME) loadSocial().catch(() => {}); }, 25000);
  api.on('accounts', () => { skinState.profile = null; setTimeout(() => loadSocial().catch(() => {}), 1500); });
};
if (window.__bootDone) { try { window.extraInit(); } catch (e) { console.error(e); } }

// =================== Modpacks (.bnt) ===================
// Un modpack es como una instancia propia: sus mods, configs, resource packs y shaders para una version.
// Se elige en "Modpack" (inicio y versiones), se crea / importa / exporta en el boton Modpacks y se pasa como archivo .bnt.
let packs = [];
async function loadPacks() { const r = await api.modpacks(); packs = Array.isArray(r) ? r : []; paintPackRow(); if (initVerTabs.show) initVerTabs.show(); return packs; }
const packFits = p => p && p.version === s.version && p.loader === s.loader;
function paintPackRow() {
  if (s.modpack && !packFits(packs.find(p => p.id === s.modpack))) { s.modpack = ''; save(); }
  // Versiones: una sola linea chiquita (icono + modpack elegido); al tocarla se abre un menu con los modpacks de esta version
  const box = $('#packRowVer');
  if (box) {
    const mine = packs.filter(packFits), cur = mine.find(p => p.id === s.modpack);
    box.classList.toggle('on', !!cur);
    const menu = el('div', { className: 'packMenu', hidden: true },
      ...[{ id: '', name: t('mp.none') }, ...mine].map(p => el('button', { className: 'packOpt' + ((p.id || '') === (s.modpack || '') ? ' on' : ''), onclick: e => { e.stopPropagation(); s.modpack = p.id; save(); paintPackRow(); paint(); } },
        el('i', { className: 'dot' }), el('span', { textContent: p.name }), p.id ? el('small', { textContent: t('mp.mods', p.mods) }) : '')),
      el('div', { className: 'packSep' }),
      el('button', { className: 'packOpt manage', onclick: e => { e.stopPropagation(); menu.hidden = true; openPacks(); } }, '⚙ ', t('mp.manage'), '…'));
    box.replaceChildren(el('button', { className: 'packChip', title: t('mp.pick'), onclick: e => { e.stopPropagation(); menu.hidden = !menu.hidden; } },
      el('span', { className: 'packIcoS', textContent: cur ? (cur.name[0] || '?').toUpperCase() : '📦' }),
      el('span', { className: 'packTxt' }, el('small', { textContent: t('mp.title') }), el('b', { textContent: cur ? cur.name : t('mp.noneShort') })),
      el('span', { className: 'chev', textContent: '▾' })), menu);
    if (!paintPackRow.closer) { paintPackRow.closer = true; document.addEventListener('click', () => document.querySelectorAll('.packMenu').forEach(m => { m.hidden = true; })); }
  }
  // 1.8.9: config propia o la misma de las otras versiones
  const cfg = $('#cfg189Row');
  if (cfg) {
    cfg.hidden = s.version !== '1.8.9';
    cfg.replaceChildren(el('span', { textContent: t('mp.cfg') }), el('select', { onchange: e => { s.cfg189 = e.target.value; save(); } },
      el('option', { value: 'own', textContent: t('mp.cfgOwn'), selected: s.cfg189 !== 'copy' }), el('option', { value: 'copy', textContent: t('mp.cfgCopy'), selected: s.cfg189 === 'copy' })));
  }
  const sub = $('#playSub'); const cur = packs.find(p => p.id === s.modpack);
  if (sub && cur && !sub.textContent.includes(cur.name)) sub.textContent += ' · 📦 ' + cur.name;
}
window.paintPackRow = paintPackRow;

function openPacks() {
  const d = modal('packDlg', t('mp.title'));
  const body = el('div', { className: 'packBody' });
  d.append(body); d.showModal();
  const draw = async () => {
    await loadPacks();
    const name = el('input', { placeholder: t('mp.name'), maxLength: 40 });
    const copy = el('input', { type: 'checkbox', checked: true });
    const create = el('div', { className: 'packCreate' },
      el('div', { className: 'packCreateHead' }, el('b', { textContent: t('mp.new') }), el('small', { className: 'muted', textContent: `Minecraft ${s.version} · ${NAMES[s.loader]}` })),
      el('div', { className: 'row' }, name, el('button', { className: 'primary', onclick: run(async () => {
        const r = await api.modpackCreate({ name: name.value, version: s.version, loader: s.loader, copy: copy.checked });
        if (r && r.error) throw new Error(r.error);
        s.modpack = r.id; save(); toast(t('mp.created', r.name)); draw(); paint();
      }) }, '+ ', t('mp.create'))),
      el('label', { className: 'packCopy' }, copy, ' ', t('mp.copy')));
    const imp = el('div', { className: 'packImport', onclick: run(() => importPack()) }, el('b', { textContent: '⬇ ' + t('mp.import') }), el('small', { className: 'muted', textContent: t('mp.importTip') }));
    const list = packs.length ? packs.map(p => el('div', { className: 'packCard' + (p.id === s.modpack ? ' on' : '') },
      el('div', { className: 'packIco', textContent: (p.name[0] || '?').toUpperCase() }),
      el('div', { className: 'packInfo' }, el('b', { textContent: p.name }), el('small', { className: 'muted', textContent: `${p.version} · ${NAMES[p.loader] || p.loader} · ${t('mp.mods', p.mods)}${p.author ? ' · ' + p.author : ''}` })),
      p.id === s.modpack ? el('span', { className: 'tag packUsing', textContent: '✓ ' + t('mp.using') })
        : el('button', { className: 'primary', onclick: () => { s.version = p.version; s.loader = p.loader; s.modpack = p.id; save(); paint(); if (window.paintVersionsPub) paintVersionsPub(); paintPackRow(); d.close(); toast(t('mp.nowUsing', p.name)); } }, t('mp.use')),
      el('button', { className: 'soft', title: t('mp.folder'), onclick: () => api.modpackOpen(p.id) }, icon('folder')),
      el('button', { className: 'soft', onclick: run(async () => { const r = await api.modpackExport(p.id); if (r && r.error) throw new Error(r.error); if (r) toast(t('mp.exported')); }) }, '⬆ ', t('mp.export')),
      el('button', { className: 'x', title: t('mp.remove'), textContent: '✕', onclick: run(async () => { if (!(await askConfirm(t('mp.removeQ', p.name), { title: t('mp.remove'), ok: t('confirm.del') }))) return; const r = await api.modpackRemove(p.id); if (r && r.error) throw new Error(r.error); if (s.modpack === p.id) { s.modpack = ''; save(); } draw(); paint(); }) })))
      : [el('div', { className: 'empty' }, el('p', { className: 'muted', textContent: t('mp.empty') }))];
    body.replaceChildren(el('p', { className: 'muted packIntro', textContent: t('mp.intro') }), el('div', { className: 'packTop' }, create, imp), el('h4', { textContent: t('mp.yours') }), el('div', { className: 'packList' }, ...list));
  };
  draw();
}
window.openPacks = openPacks;

async function importPack(file) {
  const r = await api.modpackImport(file || null);
  if (!r) return;
  if (r.error) throw new Error(r.error);
  await loadPacks();
  // al pasarlo: aviso para usarlo ya
  const d = modal('packDlg small', t('mp.importedT'));
  d.append(el('div', { className: 'packBody' }, el('div', { className: 'packCard on' }, el('div', { className: 'packIco', textContent: (r.name[0] || '?').toUpperCase() }),
    el('div', { className: 'packInfo' }, el('b', { textContent: r.name }), el('small', { className: 'muted', textContent: `${r.version} · ${NAMES[r.loader] || r.loader} · ${t('mp.mods', r.mods)}` }))),
    el('div', { className: 'row end' }, el('button', { className: 'soft', onclick: () => d.close() }, t('mp.later')),
      el('button', { className: 'primary', onclick: () => { s.version = r.version; s.loader = r.loader; s.modpack = r.id; save(); paint(); if (window.paintVersionsPub) paintVersionsPub(); paintPackRow(); d.close(); } }, '📦 ', t('mp.useNow')))));
  d.showModal();
  document.querySelectorAll('.packDlg:not(.small)').forEach(x => x.close());
}

// Pestanas de Versiones: "Versiones" (las de Bonth Mod) y "Modpacks" (los tuyos, cada uno con sus mods)
let verTab = 'ver';
function initVerTabs() {
  const main = document.querySelector('#versions .verMain'); if (!main || $('#verTabs')) return;
  // cabecera: titulo y botones a la derecha, debajo las pestañas (como el diseño)
  const head = el('div', { className: 'verHead' },
    el('h2', { textContent: t('tab.versions') }), el('div', { className: 'grow' }),
    el('button', { className: 'soft', onclick: run(() => importPack()) }, t('mp.import')),
    el('button', { className: 'primary', onclick: () => openPacks() }, '+ ', t('mp.newBtn')));
  const tabs = el('div', { id: 'verTabs', className: 'segTabs', role: 'tablist' });
  const grid = el('div', { id: 'packGrid', className: 'packGrid', hidden: true });
  main.prepend(head, tabs); main.append(grid);
  const show = () => {
    tabs.replaceChildren(...[['ver', t('mp.tabVer'), all ? all.length : null], ['packs', t('mp.tabPacks'), packs.length]].map(([id, name, n]) => el('button', { role: 'tab', className: verTab === id ? 'on' : '', onclick: () => { verTab = id; show(); } }, name, n != null ? el('small', { textContent: ' · ' + n }) : '')));
    const onPacks = verTab === 'packs';
    main.querySelector('.verBar').hidden = onPacks; $('#verGrid').hidden = onPacks; grid.hidden = !onPacks;
    if (onPacks) paintPackGrid(grid);
  };
  setTimeout(() => { initVerTabs.show = show; show(); }, 0); // despues de que carguen los modpacks
}
// Ventanita de confirmar con el estilo del launcher (en vez del cuadro de Windows)
function askConfirm(msg, o = {}) {
  return new Promise(res => {
    document.querySelectorAll('.packPop').forEach(x => x.remove());
    const d = el('dialog', { className: 'askBox' });
    const done = v => { d.close(); res(v); };
    const ico = el('div', { className: 'askIco' }); ico.innerHTML = '<svg viewBox="0 0 24 24"><path d="M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3"/></svg>';
    d.append(ico, el('h3', { textContent: o.title || t('confirm.title') }), el('p', { className: 'muted', textContent: msg }),
      el('div', { className: 'askBtns' },
        el('button', { className: 'soft', textContent: t('confirm.no'), onclick: () => done(false) }),
        el('button', { className: 'askOk', textContent: o.ok || t('confirm.yes'), onclick: () => done(true) })));
    d.addEventListener('cancel', e => { e.preventDefault(); done(false); });
    d.addEventListener('click', e => { if (e.target === d) done(false); });
    d.onclose = () => d.remove();
    document.body.append(d); d.showModal(); d.querySelector('.askOk').focus();
  });
}
window.askConfirm = askConfirm;
// menu "···" de un modpack: carpeta, exportar y borrar
function packMenu(btn, p) {
  document.querySelectorAll('.packPop').forEach(x => x.remove());
  const close = () => { pop.remove(); document.removeEventListener('mousedown', away, true); };
  const away = e => { if (!pop.contains(e.target) && e.target !== btn) close(); };
  const item = (txt, fn, cls = '') => el('button', { className: cls, onclick: run(async () => { close(); await fn(); }) }, txt);
  const pop = el('div', { className: 'packPop' },
    item(t('mp.folder'), () => api.modpackOpen(p.id)),
    item(t('mp.export'), async () => { const r = await api.modpackExport(p.id); if (r && r.error) throw new Error(r.error); if (r) toast(t('mp.exported')); }),
    item(t('mp.remove'), async () => { if (!(await askConfirm(t('mp.removeQ', p.name), { title: t('mp.remove'), ok: t('confirm.del') }))) return; const r = await api.modpackRemove(p.id); if (r && r.error) throw new Error(r.error); if (s.modpack === p.id) { s.modpack = ''; save(); } await loadPacks(); }, 'danger'));
  const r = btn.getBoundingClientRect();
  pop.style.top = (r.bottom + 6) + 'px'; pop.style.left = Math.max(8, r.right - 190) + 'px';
  document.body.append(pop); setTimeout(() => document.addEventListener('mousedown', away, true), 0);
}
function paintPackGrid(grid) {
  const cards = packs.map(p => {
    const on = p.id === s.modpack;
    const dots = el('button', { className: 'soft dots', title: t('mp.more') }, '···');
    dots.onclick = ev => { ev.stopPropagation(); packMenu(dots, p); };
    return el('div', { className: 'packTile' + (on ? ' on' : '') },
      el('div', { className: 'packBanner' }, el('span', { className: 'packBig', textContent: (p.name[0] || '?').toUpperCase() }), el('b', { textContent: p.version })),
      el('div', { className: 'packTileBody' },
        el('b', { textContent: p.name }), el('small', { className: 'muted', textContent: `${NAMES[p.loader] || p.loader} · ${t('mp.mods', p.mods)}` }),
        el('div', { className: 'row' },
          el('button', { className: (on ? 'primary' : 'soft') + ' grow', onclick: () => { s.version = p.version; s.loader = p.loader; s.modpack = p.id; save(); paint(); if (window.paintVersionsPub) paintVersionsPub(); paintPackRow(); const b = $('#verPlay'); if (b && !b.disabled) b.click(); } }, '▶ ', t('mp.play')),
          dots)));
  });
  grid.replaceChildren(packs.length ? el('div', { className: 'packTiles' }, ...cards) : el('div', { className: 'empty' }, el('p', { className: 'muted', textContent: t('mp.empty') })));
}

function initPacks() {
  initVerTabs();
  // solo en Versiones (en el inicio no)
  if (!$('#packRowVer')) { const a = $('#verPlay'); if (a) a.before(el('div', { id: 'packRowVer', className: 'packRow' })); }
  if (!$('#cfg189Row')) { const v = $('#verPlay'); if (v) v.before(el('div', { id: 'cfg189Row', className: 'kv', hidden: true })); }
  loadPacks().catch(() => {});
  // arrastrar un .bnt a la ventana lo importa
  document.addEventListener('dragover', e => { if ([...(e.dataTransfer.items || [])].some(i => i.kind === 'file')) e.preventDefault(); });
  document.addEventListener('drop', e => {
    const f = [...(e.dataTransfer.files || [])].find(x => /\.bnt$/i.test(x.name)); if (!f) return;
    e.preventDefault(); run(() => importPack(api.pathOf(f)))();
  });
  api.on('modpackFile', f => run(() => importPack(f))());
  api.modpackPending().then(f => { if (f) run(() => importPack(f))(); }).catch(() => {});
}
window.initPacks = initPacks;
