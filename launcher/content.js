// Contenido remoto desde GitHub: novedades, cosmeticos y emotes asignados por jugador.
const fs = require('fs');
const URL_ = require('./content-url');
const cosmetics = require('./cosmetics');
const TTL = 10 * 60e3;
let mem = null, at = 0, cacheFile = null;

const slug = s => String(s || '').toLowerCase().replace(/[^a-z0-9_-]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 40) || 'x';
const txt = (s, n) => String(s || '').replace(/[\u0000-\u001f]/g, ' ').slice(0, n);
const num3 = a => Array.isArray(a) && a.length === 3 && a.every(v => Number.isFinite(Number(v))) ? a.map(Number) : null;

function who(list) { return (Array.isArray(list) ? list : []).map(x => String(x).toLowerCase()); }
const allowed = (item, name) => { const p = who(item.players); return p.includes('*') || (!!name && p.includes(String(name).toLowerCase())); };

async function raw(dir) {
  cacheFile = cacheFile || require('path').join(dir, 'content.json');
  if (mem && Date.now() - at < TTL) return mem;
  if (URL_) {
    try {
      const r = await fetch(`${URL_}?t=${Math.floor(Date.now() / TTL)}`, { signal: AbortSignal.timeout(8000), headers: { 'User-Agent': 'BonthLauncher/0.3' } });
      if (r.ok) { mem = await r.json(); at = Date.now(); try { fs.writeFileSync(cacheFile, JSON.stringify(mem)); } catch {} return mem; }
    } catch {}
  }
  if (!mem) { try { mem = JSON.parse(fs.readFileSync(cacheFile, 'utf8')); } catch { mem = {}; } }
  at = Date.now() - TTL + 60e3; // si no hay red, reintenta en un minuto
  return mem;
}

// Traducciones opcionales en el JSON remoto: title_en / text_en / name_en (o pt).
function trs(o) { const r = {}; for (const l of ['en', 'pt']) { const x = { title: txt(o['title_' + l], 80), text: txt(o['text_' + l], 160), name: txt(o['name_' + l], 30), body: txt(o['body_' + l], 1500) }; if (x.title || x.text || x.name || x.body) r[l] = x; } return r; }
const IMG = /^https:\/\/(raw\.githubusercontent\.com|user-images\.githubusercontent\.com)\//;
async function news(dir) {
  const c = await raw(dir);
  // "until": fecha ISO en la que la noticia deja de salir (promociones con fin)
  return (Array.isArray(c.news) ? c.news : []).filter(n => !(n && n.until && Date.now() >= Date.parse(n.until))).slice(0, 24).map((n, i) => ({ id: txt(n.id || i, 30), title: txt(n.title, 80), text: txt(n.text, 160),
    tr: trs(n), image: IMG.test(n.image || '') ? n.image : '', link: /^https:\/\//i.test(n.link || '') ? n.link : '', body: txt(n.body, 1500), date: txt(n.date, 20), popup: !!n.popup,
    // Botones de la noticia: canjear un codigo, ver algo en la tienda, abrir un link o elegir una version
    actions: (Array.isArray(n.actions) ? n.actions : []).slice(0, 3).map(a => ({ type: txt(a.type, 10), code: txt(a.code, 24), id: txt(a.id, 60), url: /^https:\/\//i.test(a.url || '') ? a.url : '', label: txt(a.label, 40), label_en: txt(a.label_en, 40), label_pt: txt(a.label_pt, 40) }))
      .filter(a => ['code', 'store', 'link', 'version', 'plus'].includes(a.type)) })).filter(n => n.title);
}

// Cosmeticos que le tocan a este jugador (los "*" son para todos).
async function items(dir, name) {
  const c = await raw(dir), out = [];
  for (const i of Array.isArray(c.cosmetics) ? c.cosmetics : []) {
    if (!allowed(i, name) || !cosmetics.SLOTS[i.slot]) continue;
    const it = { id: `remote:${slug(i.id || i.name)}`, slot: i.slot, name: txt(i.name, 30) || 'Cosmetico', remote: true, tr: trs(i) };
    if (i.slot === 'aura') { if (!cosmetics.PARTICLES.includes(i.particle)) continue; it.particle = i.particle; it.color = cosmetics.HEX[i.color] ? i.color : 'blanco'; }
    else {
      it.cubes = (Array.isArray(i.cubes) ? i.cubes : []).slice(0, 120).map(q => ({ part: q.part, from: num3(q.from), to: num3(q.to), color: cosmetics.HEX[q.color] ? q.color : 'gris' }))
        .filter(q => cosmetics.PARTS.includes(q.part) && q.from && q.to);
      if (!it.cubes.length) continue;
    }
    out.push(it);
  }
  return out;
}

async function emotes(dir, name) {
  const c = await raw(dir), out = [];
  for (const e of Array.isArray(c.emotes) ? c.emotes : []) {
    if (!allowed(e, name)) continue;
    try { const x = cosmetics.cleanEmote(e, `remote:${slug(e.id || e.name)}`); x.remote = true; x.custom = false; x.tr = trs(e); out.push(x); } catch {}
  }
  return out;
}
module.exports = { news, items, emotes, refresh: () => { at = 0; } };
