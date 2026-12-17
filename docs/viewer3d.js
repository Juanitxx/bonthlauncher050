// Visor 3D ligero (canvas 2D, sin librerias): muestra el muneco con cosmeticos y reproduce emotes.
(function () {
  const PAL = { rojo: '#e0261b', negro: '#44444f', blanco: '#eeeef2', oro: '#f5b82e', azul: '#3078eb', verde: '#2ebe60', morado: '#8c50e6', rosa: '#f472b6',
    naranja: '#f98228', cian: '#28c8dc', gris: '#9696a5', oscuro: '#18181e', marron: '#784e2e' };
  const PIV = { Head: [0, 24, 0], Body: [0, 24, 0], RightArm: [5, 22, 0], LeftArm: [-5, 22, 0], RightLeg: [1.9, 12, 0], LeftLeg: [-1.9, 12, 0] };
  const SKIN = '#d8a477', SHIRT = '#3b6fbe', PANTS = '#34366b';
  const B = (part, f, t, color) => ({ part, from: f, to: t, color });
  // Muneco para las vistas previas de cosmeticos y emotes: todo blanco (como un maniqui), asi se ve bien cualquier cosmetico.
  const W1 = '#f4f4f7', W2 = '#e9eaef', W3 = '#dedfe6';
  // Codos y rodillas: brazos y piernas van en dos mitades; la de abajo (seg 1) gira en el codo / la rodilla
  // con las pistas RightForearm / LeftForearm / RightShin / LeftShin del emote.
  const JOINT = { RightArm: [6, 18, 0, 'RightForearm'], LeftArm: [-6, 18, 0, 'LeftForearm'], RightLeg: [2, 6, 0, 'RightShin'], LeftLeg: [-2, 6, 0, 'LeftShin'] };
  const halves = b => {
    const j = JOINT[b.part]; if (!j) return [b];
    const lo = Math.min(b.from[1], b.to[1]), hi = Math.max(b.from[1], b.to[1]);
    if (!(lo < j[1] - 0.01 && hi > j[1] + 0.01)) return [{ ...b, seg: (lo + hi) / 2 < j[1] ? 1 : 0 }];
    const cut = j[1] + (b.over ? 0 : 0);
    // la mitad de abajo sube 1 px dentro de la de arriba (un poco mas fina): al doblar no se abre hueco en el codo / la rodilla
    const o = b.over ? 0 : 1, x0 = Math.min(b.from[0], b.to[0]) + 0.03, x1 = Math.max(b.from[0], b.to[0]) - 0.03, z0 = Math.min(b.from[2], b.to[2]) + 0.03, z1 = Math.max(b.from[2], b.to[2]) - 0.03;
    return [{ ...b, from: [b.from[0], cut, b.from[2]], to: [b.to[0], hi, b.to[2]], seg: 0, half: 'up' }, { ...b, from: [x0, lo, z0], to: [x1, Math.min(hi, cut + o), z1], seg: 1, half: 'lo' }];
  };
  const polySeg = b => { const j = JOINT[b.part]; return j && (b.poly[1] + b.poly[4] + b.poly[7] + b.poly[10]) / 4 < j[1] ? 1 : 0; };
  const MAN = [
    B('Head', [-4, 24, -4], [4, 32, 4], W1),
    B('Body', [-4, 12, -2], [4, 24, 2], W2),
    B('RightArm', [4, 12, -2], [8, 24, 2], W1), B('LeftArm', [-8, 12, -2], [-4, 24, 2], W1),
    B('RightLeg', [0, 0, -2], [4, 12, 2], W3), B('LeftLeg', [-4, 0, -2], [0, 12, 2], W3)
  ].flatMap(halves);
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
    return out.flatMap(halves);
  }
  // Rectangulo de textura de cada cara (mismo orden que FACES: frente, atras, -x, +x, arriba, abajo).
  const texRect = (t, fi, half) => { const r = texRect0(t, fi); if (!half || fi > 3) return r; const h = r[3] / 2; return [r[0], r[1] + (half === 'lo' ? h : 0), r[2], h]; };
  const texRect0 = (t, fi) => [[t.u + t.d, t.v + t.d, t.w, t.h], [t.u + 2 * t.d + t.w, t.v + t.d, t.w, t.h], [t.u + t.d + t.w, t.v + t.d, t.d, t.h], [t.u, t.v + t.d, t.d, t.h], [t.u + t.d, t.v, t.w, t.d], [t.u + t.d + t.w, t.v, t.w, t.d]][fi];
  const FACES = [
    { n: [0, 0, -1], v: b => [[b[0], b[1], b[2]], [b[3], b[1], b[2]], [b[3], b[4], b[2]], [b[0], b[4], b[2]]] },
    { n: [0, 0, 1], v: b => [[b[3], b[1], b[5]], [b[0], b[1], b[5]], [b[0], b[4], b[5]], [b[3], b[4], b[5]]] },
    { n: [-1, 0, 0], v: b => [[b[0], b[1], b[5]], [b[0], b[1], b[2]], [b[0], b[4], b[2]], [b[0], b[4], b[5]]] },
    { n: [1, 0, 0], v: b => [[b[3], b[1], b[2]], [b[3], b[1], b[5]], [b[3], b[4], b[5]], [b[3], b[4], b[2]]] },
    { n: [0, 1, 0], v: b => [[b[0], b[4], b[2]], [b[3], b[4], b[2]], [b[3], b[4], b[5]], [b[0], b[4], b[5]]] },
    { n: [0, -1, 0], v: b => [[b[0], b[1], b[5]], [b[3], b[1], b[5]], [b[3], b[1], b[2]], [b[0], b[1], b[2]]] }
  ];
  // Capas con imagen (ilustraciones animadas): tira vertical de cuadros en ui/capes/<nombre>.png. spec = "nombre:cuadros:ms".
  const CAPE_IMG = new Map(), PENDING = [];
  function capeImg(spec) {
    const [name, fr, ms] = String(spec).split(':');
    if (!/^[a-z0-9-]{1,40}$/.test(name)) return null;
    let e = CAPE_IMG.get(name);
    if (!e) {
      e = { px: null, w: 0, h: 0 }; CAPE_IMG.set(name, e);
      const im = new Image();
      im.onload = () => {
        try { const cv = document.createElement('canvas'); cv.width = im.width; cv.height = im.height; const cx = cv.getContext('2d'); cx.drawImage(im, 0, 0); e.px = cx.getImageData(0, 0, im.width, im.height).data; e.w = im.width; e.h = im.height; } catch {}
        // las miniaturas que se hicieron sin la imagen se rehacen y se cambian en pantalla
        const todo = PENDING.splice(0);
        for (const t of todo) { cache.delete(t.key); const url = t.fn ? t.fn() : thumb(t.item, t.size); for (const el of document.querySelectorAll('img')) if (el.src === t.url) el.src = url; }
      };
      im.src = (window.CAPE_DATA && window.CAPE_DATA[name]) || ('capes/' + name + '.png');
    }
    return e.px ? { e, n: Math.max(1, +fr || 1), ms: Math.max(30, +ms || 180) } : null;
  }
  const rx = (v, a) => { const c = Math.cos(a), s = Math.sin(a); return [v[0], v[1] * c - v[2] * s, v[1] * s + v[2] * c]; };
  const ry = (v, a) => { const c = Math.cos(a), s = Math.sin(a); return [v[0] * c + v[2] * s, v[1], -v[0] * s + v[2] * c]; };
  const rz = (v, a) => { const c = Math.cos(a), s = Math.sin(a); return [v[0] * c - v[1] * s, v[0] * s + v[1] * c, v[2]]; };
  const D2R = Math.PI / 180;
  const hex = c => { c = PAL[c] || c; return [1, 3, 5].map(i => parseInt(c.slice(i, i + 2), 16)); };
  const L = (() => { const v = [-0.35, 0.8, -0.55], m = Math.hypot(...v); return v.map(x => x / m); })();

  // Un eje de un emote: [base, amplitud, frecuencia, fase, grados/s] (una onda) o, con mas de 8 numeros,
  // fotogramas clave [base, 0, periodo, 0, 0, t0, v0, t1, v1, ...] que se repiten cada periodo (curva suave Hermite).
  function trackAngle(tr, t) {
    if (tr.length < 9) return tr[0] + tr[1] * Math.sin(2 * Math.PI * tr[2] * t + tr[3]) + (tr[4] || 0) * t;
    const n = (tr.length - 5) >> 1, P = tr[2] > 0 ? tr[2] : 1, x = ((t % P) + P) % P;
    const T = i => tr[5 + 2 * (((i % n) + n) % n)] + P * Math.floor(i / n), V = i => tr[6 + 2 * (((i % n) + n) % n)];
    let i = -1;
    for (let j = 0; j < n; j++) if (T(j) <= x) i = j;
    const h = T(i + 1) - T(i) || 1e-6, u = (x - T(i)) / h;
    const m0 = (V(i + 1) - V(i - 1)) / (T(i + 1) - T(i - 1)) * h, m1 = (V(i + 2) - V(i)) / (T(i + 2) - T(i)) * h;
    const u2 = u * u, u3 = u2 * u;
    return tr[0] + (2 * u3 - 3 * u2 + 1) * V(i) + (u3 - 2 * u2 + u) * m0 + (-2 * u3 + 3 * u2) * V(i + 1) + (u3 - u2) * m1;
  }

  // Angulos (grados, convencion Minecraft) de un emote en el instante t.
  function emotePose(e, t) {
    if (!e) return null;
    const span = e.dur + 0.6, tt = e.loop ? t : t % span;
    let k = Math.min(1, tt / 0.25);
    if (!e.loop && tt > e.dur) k = Math.max(0, 1 - (tt - e.dur) / 0.3);
    const tc = Math.min(tt, e.loop ? tt : e.dur), pose = {};
    for (const [part, tracks] of Object.entries(e.parts)) {
      pose[part] = tracks.map(tr => trackAngle(tr, tc) * k);
    }
    return pose;
  }

  class Viewer {
    constructor(canvas, opt = {}) {
      this.c = canvas; this.g = canvas.getContext('2d');
      this.items = []; this.aura = null; this.emote = null; this.yaw = opt.yaw ?? 0.5; this.pitch = 0.12; this.auto = opt.auto !== false;
      this.ss = opt.ss || 0; this.focus = opt.focus || { cy: 17, size: 50 }; this.mannequin = opt.mannequin !== false; this.headOnly = !!opt.headOnly; this.t0 = performance.now(); this.drag = null; this.raf = 0;
      if (opt.interactive) {
        canvas.style.cursor = 'grab';
        canvas.addEventListener('pointerdown', e => { this.drag = { x: e.clientX, yaw: this.yaw }; canvas.setPointerCapture(e.pointerId); canvas.style.cursor = 'grabbing'; });
        canvas.addEventListener('pointermove', e => { if (this.drag) this.yaw = this.drag.yaw + (e.clientX - this.drag.x) * 0.012; });
        const up = () => { this.drag = null; canvas.style.cursor = 'grab'; };
        canvas.addEventListener('pointerup', up); canvas.addEventListener('pointercancel', up);
      }
    }
    set({ items, aura, emote }) { if (items) this.items = items; if (aura !== undefined) this.aura = aura; if (emote !== undefined) { this.emote = emote; this.t0 = performance.now(); } }
    start() { clearTimeout(this.raf); const tick = () => { const idle = document.hidden || (window.BONTH_GAME && !document.hasFocus()); if (!idle && this.c.isConnected && this.c.getClientRects().length) this.draw(); this.raf = setTimeout(tick, idle ? 1500 : 50); }; tick(); }
    stop() { clearTimeout(this.raf); }

    draw(now = performance.now(), fixed) {
      // noSkin: este muñeco va en blanco aunque la cuenta tenga skin (se elige en la tienda)
      if (this.noSkin && SK) { const keep = SK; SK = null; try { return this.draw(now, fixed); } finally { SK = keep; } }
      const t = (now - this.t0) / 1000;
      if (this.auto && !this.drag && fixed === undefined) this.yaw += 0.006;
      const { c, g } = this, W = c.width, H = c.height;
      g.clearRect(0, 0, W, H);
      const pose = emotePose(this.emote, t) || {};
      const boxes = [...(this.mannequin ? (SK ? SK.man : MAN).filter(b => !this.headOnly || b.part === 'Head') : []), ...this.items.flatMap(i => (i.cubes || []).flatMap(q => i.slot === 'cape' ? [{ ...slimFit(q), cl: 1 }] : (q.poly ? [q] : halves(slimFit(q)))))];
      const k = H / this.focus.size, cam = 90, faces = [];
      // Las capas cuelgan inclinadas hacia atras desde los hombros (mas separadas abajo), con un vaiven suave; en un emote se levantan mas.
      const capeA = (9 + (this.emote ? 7 : 0) + 1.6 * Math.sin(t * 1.7)) * D2R, cs = Math.cos(capeA), sn = Math.sin(capeA);
      const capeRot = v => { const dy = v[1] - 24, dz = v[2] - 2; return [v[0], 24 + dy * cs + dz * sn, 2 + dz * cs - dy * sn]; };
      const place = (v, part, cl, seg) => {
        if (cl) v = capeRot(v);
        const p = pose[part];
        if (seg && JOINT[part]) { const j = JOINT[part], q = pose[j[3]]; if (q) { v = [v[0] - j[0], v[1] - j[1], v[2] - j[2]]; v = rz(ry(rx(v, -q[0] * D2R), -q[1] * D2R), q[2] * D2R); v = [v[0] + j[0], v[1] + j[1], v[2] + j[2]]; } }
        if (p) { const pv = PIV[part]; v = [v[0] - pv[0], v[1] - pv[1], v[2] - pv[2]]; v = rz(ry(rx(v, -p[0] * D2R), -p[1] * D2R), p[2] * D2R); v = [v[0] + pv[0], v[1] + pv[1], v[2] + pv[2]]; }
        return v;
      };
      // Alas: aletean desde su bisagra en la espalda (como en el juego).
      const wA = (9 + 7 * Math.sin(t * 2.3)) * D2R;
      const wing = (v, sd) => { const a = sd * wA, dx = v[0] - sd, dz = v[2] - 2.2; return [sd + dx * Math.cos(a) - dz * Math.sin(a), v[1], 2.2 + dx * Math.sin(a) + dz * Math.cos(a)]; };
      const view = (v) => { v = [v[0], v[1] - this.focus.cy, v[2]]; return rx(ry(v, this.yaw), this.pitch); };
      const viewN = (n, part, seg) => { const p = pose[part]; if (seg && JOINT[part]) { const q = pose[JOINT[part][3]]; if (q) n = rz(ry(rx(n, -q[0] * D2R), -q[1] * D2R), q[2] * D2R); } if (p) n = rz(ry(rx(n, -p[0] * D2R), -p[1] * D2R), p[2] * D2R); return rx(ry(n, this.yaw), this.pitch); };
      for (const b of boxes) {
        if (b.poly) { // malla lisa: cuadrilatero con degradado de color por vertice
          if (b.an > 1 && b.af !== Math.floor(now / (b.ad || 125)) % b.an) continue; // animada: solo el cuadro actual
          const ang = (b.spin || 0) * (now / 1000) * D2R, bobY = (b.bob || b.b || 0) * Math.sin(now / 1000 * 2.618);
          const sd = b.wing ? (b.poly[0] + b.poly[3] + b.poly[6] + b.poly[9] >= 0 ? 1 : -1) : 0;
          const q = [0, 1, 2, 3].map(i => { let v = [b.poly[i * 3], b.poly[i * 3 + 1], b.poly[i * 3 + 2]]; if (sd) v = wing(v, sd); if (ang) v = ry(v, ang); if (bobY) v = [v[0], v[1] + bobY, v[2]]; return view(place(v, b.part, b.cl, polySeg(b))); });
          const e1 = [q[1][0] - q[0][0], q[1][1] - q[0][1], q[1][2] - q[0][2]], e2 = [q[3][0] - q[0][0], q[3][1] - q[0][1], q[3][2] - q[0][2]];
          faces.push({ vs: q, z: (q[0][2] + q[1][2] + q[2][2] + q[3][2]) / 4, late: 0, light: 1, rect: null, grad: b.pc.map(hex), fill: null, e1, e2, cl: b.cl });
          continue;
        }
        if (b.an > 1 && b.af !== Math.floor(now / (b.ad || 125)) % b.an) continue; // capa animada: solo el cuadro actual
        const bb = [Math.min(b.from[0], b.to[0]), Math.min(b.from[1], b.to[1]), Math.min(b.from[2], b.to[2]), Math.max(b.from[0], b.to[0]), Math.max(b.from[1], b.to[1]), Math.max(b.from[2], b.to[2])];
        const col = hex(b.color || '#888888');
        // Dibujos finos pegados a otra caja (pixel art de las capas): se pintan despues para que no los tape la caja de abajo.
        // Accesorios que giran / flotan (el platillo): se mueven con el reloj, no con el emote.
        const ang = (b.spin || 0) * (now / 1000) * D2R, bobY = (b.bob || 0) * Math.sin(now / 1000 * 2.618);
        const late = Math.min(bb[3] - bb[0], bb[4] - bb[1], bb[5] - bb[2]) <= 0.2 ? 1 : 0;
        for (let fi = 0; fi < 6; fi++) {
          if (b.m && (b.m & (1 << [0, 1, 2, 3, 5, 4][fi]))) continue; // cara tapada por otra caja (modelos detallados)
          const f = FACES[fi];
          const vs = f.v(bb).map(v => { if (ang) v = ry(v, ang); if (bobY) v = [v[0], v[1] + bobY, v[2]]; return view(place(v, b.part, b.cl, b.seg)); });
          const n = viewN(ang ? ry(f.n, ang) : f.n, b.part, b.seg);
          const cx = (vs[0][0] + vs[2][0]) / 2, cy = (vs[0][1] + vs[2][1]) / 2, cz = (vs[0][2] + vs[2][2]) / 2;
          if (n[0] * (0 - cx) + n[1] * (0 - cy) + n[2] * (-cam - cz) <= 0) continue; // cara que mira hacia otro lado
          const light = 0.5 + 0.5 * Math.max(0, n[0] * L[0] + n[1] * L[1] + n[2] * L[2]);
          const ci = b.img && fi === 1 ? capeImg(b.img) : null;
          faces.push({ vs, z: cz - late * 0.45 - (b.over ? 0.6 : 0), late, light, ci, cf: ci ? Math.floor(now / ci.ms) % ci.n : 0, rect: b.tex && SK ? texRect(b.tex, fi, b.half) : null, fill: `rgb(${col.map(x => Math.round(x * light)).join(',')})` });
        }
      }
      // ---- Dibujo con buffer de profundidad: cada pixel muestra lo que de verdad esta mas cerca, asi que las texturas
      // no cambian ni parpadean aunque muevas o gires el personaje (antes se ordenaban las caras y fallaba segun el angulo). ----
      const SS = this.ss || (W * H <= 100000 ? 2 : 1.4), bw = Math.max(1, Math.round(W * SS)), bh = Math.max(1, Math.round(H * SS));
      if (!this.buf || this.buf.w !== bw || this.buf.h !== bh) {
        const cv = document.createElement('canvas'); cv.width = bw; cv.height = bh;
        const cx = cv.getContext('2d'); this.buf = { w: bw, h: bh, cv, cx, img: cx.createImageData(bw, bh), z: new Float32Array(bw * bh) };
      }
      const B = this.buf, px = B.img.data, zb = B.z; px.fill(0); zb.fill(0);
      const sk = SK && SK.px ? SK : null;
      const PV = [[0, 0], [1, 0], [1, 1], [0, 1]];
      const tri = (f, A, Bv, Cv, ia, ib, ic) => { // A,Bv,Cv: [sx, sy, 1/w]; ia.. indices de esquina (0..3)
        const minX = Math.max(0, Math.floor(Math.min(A[0], Bv[0], Cv[0]))), maxX = Math.min(bw - 1, Math.ceil(Math.max(A[0], Bv[0], Cv[0])));
        const minY = Math.max(0, Math.floor(Math.min(A[1], Bv[1], Cv[1]))), maxY = Math.min(bh - 1, Math.ceil(Math.max(A[1], Bv[1], Cv[1])));
        const den = (Bv[1] - Cv[1]) * (A[0] - Cv[0]) + (Cv[0] - Bv[0]) * (A[1] - Cv[1]);
        if (Math.abs(den) < 1e-9) return;
        const bias = 1 + 0.005 * f.late, EPS = -0.0006;
        for (let y = minY; y <= maxY; y++) for (let x = minX; x <= maxX; x++) {
          const X = x + 0.5, Y = y + 0.5;
          const l0 = ((Bv[1] - Cv[1]) * (X - Cv[0]) + (Cv[0] - Bv[0]) * (Y - Cv[1])) / den, l1 = ((Cv[1] - A[1]) * (X - Cv[0]) + (A[0] - Cv[0]) * (Y - Cv[1])) / den, l2 = 1 - l0 - l1;
          if (l0 < EPS || l1 < EPS || l2 < EPS) continue;
          const iw = (l0 * A[2] + l1 * Bv[2] + l2 * Cv[2]) * bias, o = y * bw + x;
          if (iw <= zb[o]) continue;
          // coordenadas (u,v) de la cara con correccion de perspectiva
          const w0 = l0 * A[2], w1 = l1 * Bv[2], w2 = l2 * Cv[2], ws = w0 + w1 + w2;
          let r, gg, bl;
          if (f.ci) {
            const pu = (w0 * PV[ia][0] + w1 * PV[ib][0] + w2 * PV[ic][0]) / ws, pv = (w0 * PV[ia][1] + w1 * PV[ib][1] + w2 * PV[ic][1]) / ws;
            const E = f.ci.e, fh = Math.floor(E.h / f.ci.n);
            const tx = Math.min(E.w - 1, Math.max(0, Math.floor((1 - pu) * E.w))), ty = f.cf * fh + Math.min(fh - 1, Math.max(0, Math.floor((1 - pv) * fh)));
            const q = (ty * E.w + tx) * 4, m = 0.82 + 0.18 * f.light;
            r = E.px[q] * m; gg = E.px[q + 1] * m; bl = E.px[q + 2] * m;
          } else if (f.rect) {
            const pu = (w0 * PV[ia][0] + w1 * PV[ib][0] + w2 * PV[ic][0]) / ws, pv = (w0 * PV[ia][1] + w1 * PV[ib][1] + w2 * PV[ic][1]) / ws;
            const [sx, sy, sw, sh] = f.rect;
            const tx = Math.min(sx + sw - 1, Math.max(sx, Math.floor(sx + sw - pu * sw))), ty = Math.min(sy + sh - 1, Math.max(sy, Math.floor(sy + sh - pv * sh)));
            const q = (ty * sk.w + tx) * 4;
            if (sk.px[q + 3] < 128) continue; // hueco de la capa exterior de la skin
            const m = 1 - (1 - f.light) * 0.8;
            r = sk.px[q] * m; gg = sk.px[q + 1] * m; bl = sk.px[q + 2] * m;
          } else if (f.grad) {
            const ca = f.grad[ia], cb = f.grad[ib], cc2 = f.grad[ic];
            r = (w0 * ca[0] + w1 * cb[0] + w2 * cc2[0]) / ws; gg = (w0 * ca[1] + w1 * cb[1] + w2 * cc2[1]) / ws; bl = (w0 * ca[2] + w1 * cb[2] + w2 * cc2[2]) / ws;
          } else { r = f.rgb[0]; gg = f.rgb[1]; bl = f.rgb[2]; }
          zb[o] = iw; const p = o * 4; px[p] = r; px[p + 1] = gg; px[p + 2] = bl; px[p + 3] = 255;
        }
      };
      for (const f of faces) {
        if (f.grad) {
          // luz segun la orientacion de la cara (igual que antes)
          const e1 = f.e1, e2 = f.e2; const nn = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]];
          const nl = Math.hypot(nn[0], nn[1], nn[2]) || 1, lt = 0.66 + 0.34 * Math.abs((nn[0] * L[0] + nn[1] * L[1] + nn[2] * L[2]) / nl);
          f.grad = f.grad.map(c => c.map(x => Math.max(0, Math.min(255, Math.round(x * lt)))));
        } else if (f.rect && !sk) { f.rect = null; f.rgb = f.fill.match(/\d+/g).map(Number); }
        else if (!f.rect) f.rgb = f.fill.match(/\d+/g).map(Number);
        const V = f.vs.map(v => { const s = cam / (cam + v[2]); return [(W / 2 - v[0] * k * s) * SS, (H / 2 - v[1] * k * s) * SS, 1 / (cam + v[2])]; });
        tri(f, V[0], V[1], V[2], 0, 1, 2); tri(f, V[0], V[2], V[3], 0, 2, 3);
      }
      B.cx.putImageData(B.img, 0, 0);
      g.imageSmoothingEnabled = true; g.imageSmoothingQuality = 'high';
      g.drawImage(B.cv, 0, 0, W, H);
      const proj = v => { const s = cam / (cam + v[2]); return [W / 2 - v[0] * k * s, H / 2 - v[1] * k * s]; };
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
    if (item.slot === 'aura' && (item.cubes || []).some(c => (c.poly ? Math.max(c.poly[1], c.poly[4], c.poly[7], c.poly[10]) : c.to[1]) > 38)) return { cy: 28, size: 62 }; // globos que flotan sobre la cabeza
    if (!['hat', 'face', 'gloves', 'shoes'].includes(item.slot) || !(item.cubes || []).length) return base;
    let lo = Infinity, hi = -Infinity;
    for (const c of item.cubes) { if (c.poly) { for (let i = 1; i < 12; i += 3) { lo = Math.min(lo, c.poly[i]); hi = Math.max(hi, c.poly[i]); } continue; } lo = Math.min(lo, c.from[1], c.to[1]); hi = Math.max(hi, c.from[1], c.to[1]); }
    if (item.slot === 'hat') lo = Math.min(lo, 27);
    if (item.slot === 'face') { lo = Math.min(lo, 25); hi = Math.max(hi, 31); }
    return { cy: (lo + hi) / 2, size: Math.max(base.size * 0.8, (hi - lo) * 1.35 + 4) };
  }
  // Miniatura estatica de un cosmetico (se dibuja una vez y se guarda).
  function thumb(item, size = 120) { const keep = SK; SK = null; try { return thumbWhite(item, size); } finally { SK = keep; } }
  function thumbWhite(item, size) {
    const key = item.id + size;
    if (cache.has(key)) return cache.get(key);
    const cv = document.createElement('canvas'); cv.width = cv.height = size;
    // Encuadre de tienda: lo de la cabeza se ve solo con la cabeza (mas grande); las capas y mochilas, de cerca y por detras.
    const head = item.slot === 'hat' || item.slot === 'face', cape = item.slot === 'cape', back = item.slot === 'back';
    let focus = fit(item);
    if (head) focus = { cy: focus.cy + 0.6, size: focus.size * 0.86 };
    if (cape) focus = { cy: 16, size: 21 };
    if (back) focus = { cy: 18.5, size: 23 };
    const v = new Viewer(cv, { auto: false, ss: 1.4, yaw: back || cape ? 3.14 + 0.55 : item.view === 'back' ? 3.14 + 0.45 : 0.55, focus, headOnly: head, mannequin: !(item.slot === 'gloves' || item.slot === 'shoes') });
    if (head) v.pitch = /^halo/.test(item.id) ? 0.42 : 0.26;
    v.set({ items: [item], aura: item.particle ? item.color : null });
    v.draw(performance.now() + 700, 0);
    const url = cv.toDataURL();
    const miss = (item.cubes || []).some(c => c.img && !capeImg(c.img));
    if (miss) PENDING.push({ key, item, size, url }); else cache.set(key, url);
    return url;
  }

  // Miniatura de tienda de una capa sola, de pie y en diagonal (como las de Lunar), sin el muñeco.
  function capeThumb(item, size = 220) {
    const key = 'capeonly:' + item.id + size;
    if (cache.has(key)) return cache.get(key);
    const keep = SK; SK = null;
    try {
      const cv = document.createElement('canvas'); cv.width = cv.height = size;
      const v = new Viewer(cv, { auto: false, ss: 1.4, yaw: 3.14 + 0.62, focus: { cy: 16.4, size: 21 }, mannequin: false });
      v.pitch = 0.08;
      // la capa se centra en el eje de giro (va detras del cuerpo), asi queda en medio del cuadro
      const centered = { ...item, cubes: (item.cubes || []).map(q => q.from && q.to ? { ...q, from: [q.from[0], q.from[1], q.from[2] - 3.5], to: [q.to[0], q.to[1], q.to[2] - 3.5] } : q) };
      v.set({ items: [centered] });
      v.draw(performance.now(), 0);
      const url = cv.toDataURL();
      const miss = (item.cubes || []).some(c => c.img && !capeImg(c.img));
      if (miss) PENDING.push({ key, item, size, url, fn: () => capeThumb(item, size) }); else cache.set(key, url);
      return url;
    } finally { SK = keep; }
  }
  window.capeThumb3d = capeThumb;

  // Carga la skin de la cuenta; los muñecos (y las miniaturas) pasan a usarla.
  Viewer.setSkin = (dataUrl, slim) => new Promise(done => {
    const img = new Image();
    img.onload = () => { let px = null; try { const cv = document.createElement('canvas'); cv.width = img.width; cv.height = img.height; const cx = cv.getContext('2d'); cx.drawImage(img, 0, 0); px = cx.getImageData(0, 0, img.width, img.height).data; } catch {} SK = { img, slim, man: skinMan(img, slim), px, w: img.width }; cache.clear(); done(true); };
    img.onerror = () => done(false);
    img.src = dataUrl;
  });
  // Imagen fija del personaje (con tu skin) a mitad del emote, para las tarjetas de emotes.
  // Momento del emote en que el cuerpo esta mas "abierto" (mas movimiento): asi la miniatura se entiende.
  function bestTime(e) {
    const dur = e.dur || 3; let best = 0, score = -1;
    for (let k = 0; k < 24; k++) {
      const t = dur * k / 24; let sc = 0;
      for (const ax of Object.values(e.parts || {})) for (const tr of ax) if (tr) sc += Math.abs(trackAngle(tr, t));
      if (sc > score) { score = sc; best = t; }
    }
    return best;
  }
  // Imagen 3D del personaje (con tu skin) en la pose mas clara del emote, para las tarjetas.
  function emoteThumb(e, w = 170, h = 230) { const keep = SK; SK = null; try { return emoteThumbWhite(e, w, h); } finally { SK = keep; } }
  function emoteThumbWhite(e, w, h) {
    const key = 'emo:' + e.id + w;
    if (cache.has(key)) return cache.get(key);
    const cv = document.createElement('canvas'); cv.width = w; cv.height = h;
    const vw = new Viewer(cv, { auto: false, ss: 1, yaw: 0.6, focus: { cy: 20, size: 47 } });
    vw.set({ emote: e, items: e.prop ? [{ cubes: e.prop }] : [] }); // el bote del emote "bote" (vista previa)
    vw.draw(performance.now() + bestTime(e) * 1000, 0);
    const url = cv.toDataURL(); cache.set(key, url); return url;
  }
  // Hoja de fotogramas (para el mod): `frames` imagenes del personaje con su skin y su outfit, ya sea girando (yaw) o haciendo un emote.
  function sheet({ items = [], emote = null, frames = 12, cols = 4, fw = 128, fh = 170, yawStart = 0.45, spin = false, size = 46, cy = 19 }) {
    const rows = Math.ceil(frames / cols);
    const out = document.createElement('canvas'); out.width = fw * cols; out.height = fh * rows;
    const og = out.getContext('2d');
    const tmp = document.createElement('canvas'); tmp.width = fw; tmp.height = fh;
    const vw = new Viewer(tmp, { auto: false, ss: 1, yaw: yawStart, focus: { cy, size } });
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
    const vw = new Viewer(cv, { auto: false, ss: 1, yaw: 0.6, focus: { cy: 19, size: 46 } });
    vw.set({ items, emote: e });
    vw.draw(performance.now() + bestTime(e) * 1000, 0);
    return cv.toDataURL('image/png');
  }
  window.viewerSheet = sheet; window.viewerEmoteStill = emoteStill;
  window.emoteThumb = emoteThumb;
  window.Viewer = Viewer; window.thumb3d = thumb; window.PAL3D = PAL;
})();
