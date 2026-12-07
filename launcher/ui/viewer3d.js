// Visor 3D ligero (canvas 2D, sin librerias): muestra el muneco con cosmeticos y reproduce emotes.
(function () {
  const PAL = { rojo: '#e0261b', negro: '#44444f', blanco: '#eeeef2', oro: '#f5b82e', azul: '#3078eb', verde: '#2ebe60', morado: '#8c50e6', rosa: '#f472b6',
    naranja: '#f98228', cian: '#28c8dc', gris: '#9696a5', oscuro: '#18181e', marron: '#784e2e' };
  const PIV = { Head: [0, 24, 0], Body: [0, 24, 0], RightArm: [5, 22, 0], LeftArm: [-5, 22, 0], RightLeg: [1.9, 12, 0], LeftLeg: [-1.9, 12, 0] };
  const SKIN = '#d8a477', SHIRT = '#3b6fbe', PANTS = '#34366b';
  const B = (part, f, t, color) => ({ part, from: f, to: t, color });
  const MAN = [
    B('Head', [-4, 24, -4], [4, 32, 4], SKIN), B('Head', [-4.1, 31, -4.1], [4.1, 32.2, 4.1], '#4b2e1a'), B('Head', [-4.1, 25.5, 3.1], [4.1, 32.2, 4.1], '#4b2e1a'),
    B('Head', [-2.8, 27.6, -4.07], [-1.2, 28.8, -4], '#23232d'), B('Head', [1.2, 27.6, -4.07], [2.8, 28.8, -4], '#23232d'), B('Head', [-1, 25.6, -4.07], [1, 26.2, -4], '#a0603e'),
    B('Body', [-4, 12, -2], [4, 24, 2], SHIRT),
    B('RightArm', [4, 18, -2], [8, 24, 2], SHIRT), B('RightArm', [4, 12, -2], [8, 18, 2], SKIN),
    B('LeftArm', [-8, 18, -2], [-4, 24, 2], SHIRT), B('LeftArm', [-8, 12, -2], [-4, 18, 2], SKIN),
    B('RightLeg', [0, 0, -2], [4, 12, 2], PANTS), B('LeftLeg', [-4, 0, -2], [0, 12, 2], PANTS)
  ];
  // Muneco con la skin de la cuenta (UV estandar de 64x64; las skins viejas de 64x32 usan el brazo/pierna derechos en ambos lados).
  let SK = null;
  // Skin slim: el brazo mide 3 px, asi que lo que va en el brazo se acerca 1 px por fuera (igual que en el juego).
  function slimFit(q) {
    if (!SK || !SK.slim || (q.part !== 'RightArm' && q.part !== 'LeftArm')) return q;
    const f = q.from.slice(), t = q.to.slice();
    if (q.part === 'RightArm') t[0] = Math.max(f[0] + 0.4, t[0] - 1); else f[0] = Math.min(t[0] - 0.4, f[0] + 1);
    return { ...q, from: f, to: t };
  }
  function skinMan(img, slim) {
    const aw = slim ? 3 : 4, legacy = img.height < 64;
    const mk = (part, b, tex, grow = 0) => ({ part, from: [b[0] - grow, b[1] - grow, b[2] - grow], to: [b[3] + grow, b[4] + grow, b[5] + grow], tex, over: grow > 0 });
    const T = (u, v, w, h, d) => ({ u, v, w, h, d });
    const out = [
      mk('Head', [-4, 24, -4, 4, 32, 4], T(0, 0, 8, 8, 8)), mk('Head', [-4, 24, -4, 4, 32, 4], T(32, 0, 8, 8, 8), 0.5),
      mk('Body', [-4, 12, -2, 4, 24, 2], T(16, 16, 8, 12, 4)),
      mk('RightArm', [4, 12, -2, 4 + aw, 24, 2], T(40, 16, aw, 12, 4)),
      mk('LeftArm', [-4 - aw, 12, -2, -4, 24, 2], legacy ? T(40, 16, aw, 12, 4) : T(32, 48, aw, 12, 4)),
      mk('RightLeg', [0, 0, -2, 4, 12, 2], T(0, 16, 4, 12, 4)),
      mk('LeftLeg', [-4, 0, -2, 0, 12, 2], legacy ? T(0, 16, 4, 12, 4) : T(16, 48, 4, 12, 4))
    ];
    if (!legacy) out.push(mk('Body', [-4, 12, -2, 4, 24, 2], T(16, 32, 8, 12, 4), 0.25), mk('RightArm', [4, 12, -2, 4 + aw, 24, 2], T(40, 32, aw, 12, 4), 0.25),
      mk('LeftArm', [-4 - aw, 12, -2, -4, 24, 2], T(48, 48, aw, 12, 4), 0.25), mk('RightLeg', [0, 0, -2, 4, 12, 2], T(0, 32, 4, 12, 4), 0.25), mk('LeftLeg', [-4, 0, -2, 0, 12, 2], T(0, 48, 4, 12, 4), 0.25));
    return out;
  }
  // Rectangulo de textura de cada cara (mismo orden que FACES: frente, atras, -x, +x, arriba, abajo).
  const texRect = (t, fi) => [[t.u + t.d, t.v + t.d, t.w, t.h], [t.u + 2 * t.d + t.w, t.v + t.d, t.w, t.h], [t.u + t.d + t.w, t.v + t.d, t.d, t.h], [t.u, t.v + t.d, t.d, t.h], [t.u + t.d, t.v, t.w, t.d], [t.u + t.d + t.w, t.v, t.w, t.d]][fi];
  const FACES = [
    { n: [0, 0, -1], v: b => [[b[0], b[1], b[2]], [b[3], b[1], b[2]], [b[3], b[4], b[2]], [b[0], b[4], b[2]]] },
    { n: [0, 0, 1], v: b => [[b[3], b[1], b[5]], [b[0], b[1], b[5]], [b[0], b[4], b[5]], [b[3], b[4], b[5]]] },
    { n: [-1, 0, 0], v: b => [[b[0], b[1], b[5]], [b[0], b[1], b[2]], [b[0], b[4], b[2]], [b[0], b[4], b[5]]] },
    { n: [1, 0, 0], v: b => [[b[3], b[1], b[2]], [b[3], b[1], b[5]], [b[3], b[4], b[5]], [b[3], b[4], b[2]]] },
    { n: [0, 1, 0], v: b => [[b[0], b[4], b[2]], [b[3], b[4], b[2]], [b[3], b[4], b[5]], [b[0], b[4], b[5]]] },
    { n: [0, -1, 0], v: b => [[b[0], b[1], b[5]], [b[3], b[1], b[5]], [b[3], b[1], b[2]], [b[0], b[1], b[2]]] }
  ];
  const rx = (v, a) => { const c = Math.cos(a), s = Math.sin(a); return [v[0], v[1] * c - v[2] * s, v[1] * s + v[2] * c]; };
  const ry = (v, a) => { const c = Math.cos(a), s = Math.sin(a); return [v[0] * c + v[2] * s, v[1], -v[0] * s + v[2] * c]; };
  const rz = (v, a) => { const c = Math.cos(a), s = Math.sin(a); return [v[0] * c - v[1] * s, v[0] * s + v[1] * c, v[2]]; };
  const D2R = Math.PI / 180;
  const hex = c => { c = PAL[c] || c; return [1, 3, 5].map(i => parseInt(c.slice(i, i + 2), 16)); };
  const L = (() => { const v = [-0.35, 0.8, -0.55], m = Math.hypot(...v); return v.map(x => x / m); })();

  // Angulos (grados, convencion Minecraft) de un emote en el instante t.
  function emotePose(e, t) {
    if (!e) return null;
    const span = e.dur + 0.6, tt = e.loop ? t : t % span;
    let k = Math.min(1, tt / 0.25);
    if (!e.loop && tt > e.dur) k = Math.max(0, 1 - (tt - e.dur) / 0.3);
    const tc = Math.min(tt, e.loop ? tt : e.dur), pose = {};
    for (const [part, tracks] of Object.entries(e.parts)) {
      pose[part] = tracks.map(([b, a, f, p, r]) => (b + a * Math.sin(2 * Math.PI * f * tc + p) + r * tc) * k);
    }
    return pose;
  }

  class Viewer {
    constructor(canvas, opt = {}) {
      this.c = canvas; this.g = canvas.getContext('2d');
      this.items = []; this.aura = null; this.emote = null; this.yaw = opt.yaw ?? 0.5; this.pitch = 0.12; this.auto = opt.auto !== false;
      this.focus = opt.focus || { cy: 17, size: 50 }; this.mannequin = opt.mannequin !== false; this.t0 = performance.now(); this.drag = null; this.raf = 0;
      if (opt.interactive) {
        canvas.style.cursor = 'grab';
        canvas.addEventListener('pointerdown', e => { this.drag = { x: e.clientX, yaw: this.yaw }; canvas.setPointerCapture(e.pointerId); canvas.style.cursor = 'grabbing'; });
        canvas.addEventListener('pointermove', e => { if (this.drag) this.yaw = this.drag.yaw + (e.clientX - this.drag.x) * 0.012; });
        const up = () => { this.drag = null; canvas.style.cursor = 'grab'; };
        canvas.addEventListener('pointerup', up); canvas.addEventListener('pointercancel', up);
      }
    }
    set({ items, aura, emote }) { if (items) this.items = items; if (aura !== undefined) this.aura = aura; if (emote !== undefined) { this.emote = emote; this.t0 = performance.now(); } }
    start() { clearTimeout(this.raf); const tick = () => { if (!document.hidden && this.c.isConnected && this.c.offsetParent !== null) this.draw(); this.raf = setTimeout(tick, 40); }; tick(); }
    stop() { clearTimeout(this.raf); }

    draw(now = performance.now(), fixed) {
      const t = (now - this.t0) / 1000;
      if (this.auto && !this.drag && fixed === undefined) this.yaw += 0.006;
      const { c, g } = this, W = c.width, H = c.height;
      g.clearRect(0, 0, W, H);
      const pose = emotePose(this.emote, t) || {};
      const boxes = [...(this.mannequin ? (SK ? SK.man : MAN) : []), ...this.items.flatMap(i => (i.cubes || []).map(q => i.slot === 'cape' ? { ...slimFit(q), cl: 1 } : slimFit(q)))];
      const k = H / this.focus.size, cam = 90, faces = [];
      const place = (v, part) => {
        const p = pose[part];
        if (p) { const pv = PIV[part]; v = [v[0] - pv[0], v[1] - pv[1], v[2] - pv[2]]; v = rz(ry(rx(v, -p[0] * D2R), -p[1] * D2R), p[2] * D2R); v = [v[0] + pv[0], v[1] + pv[1], v[2] + pv[2]]; }
        return v;
      };
      const view = (v) => { v = [v[0], v[1] - this.focus.cy, v[2]]; return rx(ry(v, this.yaw), this.pitch); };
      const viewN = (n, part) => { const p = pose[part]; if (p) n = rz(ry(rx(n, -p[0] * D2R), -p[1] * D2R), p[2] * D2R); return rx(ry(n, this.yaw), this.pitch); };
      for (const b of boxes) {
        if (b.poly) { // malla lisa: cuadrilatero con degradado de color por vertice
          const ang = (b.spin || 0) * (now / 1000) * D2R, bobY = (b.bob || 0) * Math.sin(now / 1000 * 2.618);
          const q = [0, 1, 2, 3].map(i => { let v = [b.poly[i * 3], b.poly[i * 3 + 1], b.poly[i * 3 + 2]]; if (ang) v = ry(v, ang); if (bobY) v = [v[0], v[1] + bobY, v[2]]; return view(place(v, b.part)); });
          const e1 = [q[1][0] - q[0][0], q[1][1] - q[0][1], q[1][2] - q[0][2]], e2 = [q[3][0] - q[0][0], q[3][1] - q[0][1], q[3][2] - q[0][2]];
          faces.push({ vs: q, z: (q[0][2] + q[1][2] + q[2][2] + q[3][2]) / 4, late: 0, light: 1, rect: null, grad: b.pc.map(hex), fill: null, e1, e2, cl: b.cl });
          continue;
        }
        const bb = [Math.min(b.from[0], b.to[0]), Math.min(b.from[1], b.to[1]), Math.min(b.from[2], b.to[2]), Math.max(b.from[0], b.to[0]), Math.max(b.from[1], b.to[1]), Math.max(b.from[2], b.to[2])];
        const col = hex(b.color || '#888888');
        // Dibujos finos pegados a otra caja (pixel art de las capas): se pintan despues para que no los tape la caja de abajo.
        // Accesorios que giran / flotan (el platillo): se mueven con el reloj, no con el emote.
        const ang = (b.spin || 0) * (now / 1000) * D2R, bobY = (b.bob || 0) * Math.sin(now / 1000 * 2.618);
        const late = Math.min(bb[3] - bb[0], bb[4] - bb[1], bb[5] - bb[2]) <= 0.2 ? 1 : 0;
        for (let fi = 0; fi < 6; fi++) {
          if (b.m && (b.m & (1 << [0, 1, 2, 3, 5, 4][fi]))) continue; // cara tapada por otra caja (modelos detallados)
          const f = FACES[fi];
          const vs = f.v(bb).map(v => { if (ang) v = ry(v, ang); if (bobY) v = [v[0], v[1] + bobY, v[2]]; return view(place(v, b.part)); });
          const n = viewN(ang ? ry(f.n, ang) : f.n, b.part);
          const cx = (vs[0][0] + vs[2][0]) / 2, cy = (vs[0][1] + vs[2][1]) / 2, cz = (vs[0][2] + vs[2][2]) / 2;
          if (n[0] * (0 - cx) + n[1] * (0 - cy) + n[2] * (-cam - cz) <= 0) continue; // cara que mira hacia otro lado
          const light = 0.5 + 0.5 * Math.max(0, n[0] * L[0] + n[1] * L[1] + n[2] * L[2]);
          faces.push({ vs, z: cz - late * 0.45 - (b.over ? 0.6 : 0), late, light, rect: b.tex && SK ? texRect(b.tex, fi) : null, fill: `rgb(${col.map(x => Math.round(x * light)).join(',')})` });
        }
      }
      // La tela de la capa nunca se mezcla con el cuerpo al ordenar: va entera delante o entera detras segun el lado desde el que la miras (asi el brazo ya no la "atraviesa").
      { let zc = 0, nc = 0, zb = 0, nb = 0; for (const f of faces) { if (f.cl) { zc += f.z; nc++; } else { zb += f.z; nb++; } }
        if (nc && nb) { const bias = zc / nc < zb / nb ? -1000 : 1000; for (const f of faces) if (f.cl) f.z += bias; } }
      faces.sort((a, b) => b.z - a.z); // los dibujos finos solo se acercan un poquito a la camara: ya no se pintan encima de todo (las capas se veian a traves del cuerpo)
      const proj = v => { const s = cam / (cam + v[2]); return [W / 2 - v[0] * k * s, H / 2 - v[1] * k * s]; };
      g.lineJoin = 'round'; g.lineWidth = 1;
      for (const f of faces) {
        const P = f.vs.map(proj);
        if (f.grad) {
          const e1 = f.e1, e2 = f.e2; let nn = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]];
          const nl = Math.hypot(nn[0], nn[1], nn[2]) || 1, lt = 0.66 + 0.34 * Math.abs((nn[0] * L[0] + nn[1] * L[1] + nn[2] * L[2]) / nl);
          const cc = f.grad.map(c => c.map(x => Math.round(x * lt)));
          const av = (a, b) => [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2];
          const c01 = av(cc[0], cc[1]), c32 = av(cc[3], cc[2]);
          const m01 = [(P[0][0] + P[1][0]) / 2, (P[0][1] + P[1][1]) / 2], m32 = [(P[3][0] + P[2][0]) / 2, (P[3][1] + P[2][1]) / 2];
          const gr = g.createLinearGradient(m01[0], m01[1], m32[0], m32[1]);
          const rgb = c => `rgb(${c.map(x => Math.max(0, Math.min(255, Math.round(x) || 0)))})`;
          gr.addColorStop(0, rgb(c01)); gr.addColorStop(1, rgb(c32));
          g.beginPath(); P.forEach((p, i) => i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1])); g.closePath();
          g.fillStyle = gr; g.fill(); g.strokeStyle = gr; g.lineWidth = 0.8; g.stroke(); g.lineWidth = 1;
          continue;
        }
        if (f.rect) {
          const [sx, sy, sw, sh] = f.rect, tx = sx + sw, ty = sy + sh, dx = -sw, dy = -sh;
          const a = (P[1][0] - P[0][0]) / dx, b2 = (P[1][1] - P[0][1]) / dx, c2 = (P[3][0] - P[0][0]) / dy, d = (P[3][1] - P[0][1]) / dy;
          g.save(); g.setTransform(a, b2, c2, d, P[0][0] - a * tx - c2 * ty, P[0][1] - b2 * tx - d * ty);
          g.imageSmoothingEnabled = false; g.drawImage(SK.img, sx, sy, sw, sh, sx, sy, sw, sh); g.restore();
          g.beginPath(); P.forEach((p, i) => i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1])); g.closePath();
          g.fillStyle = `rgba(0,0,0,${((1 - f.light) * 0.8).toFixed(3)})`; g.fill();
          continue;
        }
        g.beginPath();
        P.forEach((p, i) => i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1]));
        g.closePath(); g.fillStyle = f.fill; g.fill(); g.strokeStyle = 'rgba(0,0,0,.28)'; g.stroke();
      }
      if (this.aura) {
        g.fillStyle = PAL[this.aura] || '#fff';
        for (let i = 0; i < 16; i++) {
          const a = t * 2 + i * 0.4, y = (i * 2.7 + t * 9) % 36, r = 9;
          const [x, yy] = proj(view([Math.cos(a) * r, y, Math.sin(a) * r]));
          g.globalAlpha = Math.max(0.1, 1 - y / 36); g.fillRect(x - 2, yy - 2, 4, 4);
        }
        g.globalAlpha = 1;
      }
    }
  }

  const FOCUS = { hat: { cy: 31, size: 22 }, face: { cy: 28, size: 18 }, back: { cy: 19, size: 40 }, cape: { cy: 14, size: 40 }, gloves: { cy: 16, size: 24 }, shoes: { cy: 5, size: 20 }, aura: { cy: 17, size: 48 } };
  const cache = new Map();
  // Encuadre automatico: la miniatura se ajusta al tamano real del cosmetico (asi nunca sale chiquito ni cortado).
  function fit(item) {
    const base = FOCUS[item.slot] || FOCUS.aura;
    if (!['hat', 'face', 'gloves', 'shoes'].includes(item.slot) || !(item.cubes || []).length) return base;
    let lo = Infinity, hi = -Infinity;
    for (const c of item.cubes) { if (c.poly) { for (let i = 1; i < 12; i += 3) { lo = Math.min(lo, c.poly[i]); hi = Math.max(hi, c.poly[i]); } continue; } lo = Math.min(lo, c.from[1], c.to[1]); hi = Math.max(hi, c.from[1], c.to[1]); }
    if (item.slot === 'hat') lo = Math.min(lo, 27);
    if (item.slot === 'face') { lo = Math.min(lo, 25); hi = Math.max(hi, 31); }
    return { cy: (lo + hi) / 2, size: Math.max(base.size * 0.8, (hi - lo) * 1.35 + 4) };
  }
  // Miniatura estatica de un cosmetico (se dibuja una vez y se guarda).
  function thumb(item, size = 120) {
    const key = item.id + size;
    if (cache.has(key)) return cache.get(key);
    const cv = document.createElement('canvas'); cv.width = cv.height = size;
    const v = new Viewer(cv, { auto: false, yaw: item.slot === 'back' || item.slot === 'cape' ? 3.14 + 0.5 : 0.6, focus: fit(item) });
    v.set({ items: [item], aura: item.particle ? item.color : null });
    v.draw(performance.now() + 700, 0);
    const url = cv.toDataURL(); cache.set(key, url); return url;
  }

  // Carga la skin de la cuenta; los muñecos (y las miniaturas) pasan a usarla.
  Viewer.setSkin = (dataUrl, slim) => new Promise(done => {
    const img = new Image();
    img.onload = () => { SK = { img, slim, man: skinMan(img, slim) }; cache.clear(); done(true); };
    img.onerror = () => done(false);
    img.src = dataUrl;
  });
  // Imagen fija del personaje (con tu skin) a mitad del emote, para las tarjetas de emotes.
  // Momento del emote en que el cuerpo esta mas "abierto" (mas movimiento): asi la miniatura se entiende.
  function bestTime(e) {
    const dur = e.dur || 3; let best = 0, score = -1;
    for (let k = 0; k < 24; k++) {
      const t = dur * k / 24; let sc = 0;
      for (const ax of Object.values(e.parts || {})) for (const tr of ax) if (tr) sc += Math.abs(tr[0] + tr[1] * Math.sin(2 * Math.PI * tr[2] * t + tr[3]) + (tr[4] || 0) * t);
      if (sc > score) { score = sc; best = t; }
    }
    return best;
  }
  // Imagen 3D del personaje (con tu skin) en la pose mas clara del emote, para las tarjetas.
  function emoteThumb(e, w = 170, h = 230) {
    const key = 'emo:' + e.id + w;
    if (cache.has(key)) return cache.get(key);
    const cv = document.createElement('canvas'); cv.width = w; cv.height = h;
    const vw = new Viewer(cv, { auto: false, yaw: 0.6, focus: { cy: 20, size: 47 } });
    vw.set({ emote: e });
    vw.draw(performance.now() + bestTime(e) * 1000, 0);
    const url = cv.toDataURL(); cache.set(key, url); return url;
  }
  // Hoja de fotogramas (para el mod): `frames` imagenes del personaje con su skin y su outfit, ya sea girando (yaw) o haciendo un emote.
  function sheet({ items = [], emote = null, frames = 12, cols = 4, fw = 128, fh = 170, yawStart = 0.45, spin = false, size = 46, cy = 19 }) {
    const rows = Math.ceil(frames / cols);
    const out = document.createElement('canvas'); out.width = fw * cols; out.height = fh * rows;
    const og = out.getContext('2d');
    const tmp = document.createElement('canvas'); tmp.width = fw; tmp.height = fh;
    const vw = new Viewer(tmp, { auto: false, yaw: yawStart, focus: { cy, size } });
    vw.set({ items, emote });
    const dur = emote ? (emote.dur || 3) : 0;
    for (let k = 0; k < frames; k++) {
      if (spin) vw.yaw = yawStart + (k / frames) * Math.PI * 2;
      vw.draw(performance.now() + (emote ? dur * k / frames * 1000 : 0), 0);
      og.drawImage(tmp, (k % cols) * fw, Math.floor(k / cols) * fh);
    }
    return out.toDataURL('image/png');
  }
  // Una sola imagen con el emote en su pose mas clara, usando tu outfit.
  function emoteStill(e, items, fw = 128, fh = 170) {
    const cv = document.createElement('canvas'); cv.width = fw; cv.height = fh;
    const vw = new Viewer(cv, { auto: false, yaw: 0.6, focus: { cy: 19, size: 46 } });
    vw.set({ items, emote: e });
    vw.draw(performance.now() + bestTime(e) * 1000, 0);
    return cv.toDataURL('image/png');
  }
  window.viewerSheet = sheet; window.viewerEmoteStill = emoteStill;
  window.emoteThumb = emoteThumb;
  window.Viewer = Viewer; window.thumb3d = thumb; window.PAL3D = PAL;
})();
