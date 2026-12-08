// Cosmeticos "realistas": en vez de cubos, mallas de poligonos con color suave por vertice (plumas, membranas, telas, gorros redondeados).
// Cada poligono es un cuadrilatero { part, poly:[x,y,z x4], pc:[4 colores] }. Cuestan pocos vertices y no se ven como Minecraft.
'use strict';
const { mix, shade, hash, lit } = require('./sculpt');

const D = Math.PI / 180;
const r3 = v => Math.round(v * 1000) / 1000;
const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
const norm = v => { const l = Math.hypot(...v) || 1; return [v[0] / l, v[1] / l, v[2] / l]; };
const lerp = (a, b, t) => a + (b - a) * t;
const lerp3 = (a, b, t) => [lerp(a[0], b[0], t), lerp(a[1], b[1], t), lerp(a[2], b[2], t)];
const smooth = (a, b, x) => { const t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); };
const clamp01 = x => Math.max(0, Math.min(1, x));
const lightF = n => 0.5 + 0.62 * lit(n);
// Color iluminado segun la normal (con brillo opcional).
const lc = (base, n, spec = 0) => { let c = shade(base, lightF(n)); if (spec) { const d = Math.max(0, lit(n) - 0.82) / 0.18; if (d > 0) c = mix(c, '#ffffff', spec * d); } return c; };

const quadOf = (part, P, C, extra) => ({ part, poly: P.flat().map(r3), pc: C, ...extra });

/**
 * Superficie parametrica: P(u,v) -> [x,y,z]; C(u,v,pos,n) -> color. Rejilla (nu x nv) con color suave por vertice
 * (o plano por cara con o.flat). o.wrap cierra la costura en u; o.center(u,v) da un punto interior para orientar las normales hacia afuera.
 */
function surf(part, nu, nv, P, C, o = {}) {
  const pts = [], nrm = [];
  const cols = nu + (o.wrap ? 0 : 1);
  for (let i = 0; i <= nu; i++) { pts[i] = []; for (let j = 0; j <= nv; j++) pts[i][j] = P(i / nu, j / nv); }
  const nAt = (i, j) => {
    const ia = Math.max(0, i - 1), ib = Math.min(nu, i + 1), ja = Math.max(0, j - 1), jb = Math.min(nv, j + 1);
    let n = norm(cross(sub(pts[ib][j], pts[ia][j]), sub(pts[i][jb], pts[i][ja])));
    if (o.wrap && (i === 0 || i === nu)) { const a = pts[1][j], b = pts[nu - 1][j]; n = norm(cross(sub(a, b), sub(pts[i][jb], pts[i][ja]))); }
    if (o.center) { const c = o.center(i / nu, j / nv); if (n[0] * (pts[i][j][0] - c[0]) + n[1] * (pts[i][j][1] - c[1]) + n[2] * (pts[i][j][2] - c[2]) < 0) n = [-n[0], -n[1], -n[2]]; }
    else if (o.flip) n = [-n[0], -n[1], -n[2]];
    return n;
  };
  for (let i = 0; i <= nu; i++) { nrm[i] = []; for (let j = 0; j <= nv; j++) nrm[i][j] = nAt(i, j); }
  const out = [];
  for (let i = 0; i < nu; i++) for (let j = 0; j < nv; j++) {
    const idx = [[i, j], [i + 1, j], [i + 1, j + 1], [i, j + 1]];
    const ps = idx.map(([a, b]) => pts[a][b]);
    if (new Set(ps.map(p => p.join())).size < 3) continue;
    let cs;
    if (o.flat) {
      let n = norm(cross(sub(ps[1], ps[0]), sub(ps[3], ps[0])));
      if (o.center) { const c = o.center((i + 0.5) / nu, (j + 0.5) / nv), m = lerp3(lerp3(ps[0], ps[1], 0.5), lerp3(ps[3], ps[2], 0.5), 0.5); if (n[0] * (m[0] - c[0]) + n[1] * (m[1] - c[1]) + n[2] * (m[2] - c[2]) < 0) n = [-n[0], -n[1], -n[2]]; }
      const c = C((i + 0.5) / nu, (j + 0.5) / nv, ps[0], n); cs = [c, c, c, c];
    } else cs = idx.map(([a, b]) => C(a / nu, b / nv, pts[a][b], nrm[a][b]));
    out.push(quadOf(part, ps, cs, o.extra));
  }
  return out;
}

// Elipsoide (esfera): centro, radios, color base con luz.
function ball(part, c, r, base, o = {}) {
  const nu = o.nu || 12, nv = o.nv || 8;
  return surf(part, nu, nv, (u, v) => { const a = u * 2 * Math.PI, b = v * Math.PI; return [c[0] + r[0] * Math.sin(b) * Math.cos(a), c[1] + r[1] * Math.cos(b), c[2] + r[2] * Math.sin(b) * Math.sin(a)]; },
    (u, v, p, n) => { let col = typeof base === 'function' ? base(u, v, p, n) : base; return lc(col, n, o.spec || 0); }, { wrap: true, center: () => c, extra: o.extra });
}
// Cono / cilindro entre dos puntos.
function tube(part, a, b, ra, rb, base, o = {}) {
  const d = norm(sub(b, a)), up = Math.abs(d[1]) > 0.9 ? [1, 0, 0] : [0, 1, 0], s = norm(cross(d, up)), t = cross(d, s);
  return surf(part, o.nu || 8, o.nv || 1, (u, v) => { const ang = u * 2 * Math.PI, r = lerp(ra, rb, v), q = lerp3(a, b, v); return [q[0] + r * (Math.cos(ang) * s[0] + Math.sin(ang) * t[0]), q[1] + r * (Math.cos(ang) * s[1] + Math.sin(ang) * t[1]), q[2] + r * (Math.cos(ang) * s[2] + Math.sin(ang) * t[2])]; },
    (u, v, p, n) => lc(typeof base === 'function' ? base(u, v, p, n) : base, n, o.spec || 0), { wrap: true, center: (u, v) => lerp3(a, b, v), extra: o.extra });
}
// Pieza de revolucion alrededor del eje vertical (perfil: [[radio, y], ...]).
function lathe(part, c, profile, base, o = {}) {
  const n = profile.length - 1, nu = o.nu || 20;
  return surf(part, nu, n, (u, v) => { const k = Math.min(n - 1, Math.floor(v * n + 1e-6)), t = v * n - k, a = profile[k], b = profile[k + 1] || a, r = lerp(a[0], b[0], t), y = lerp(a[1], b[1], t), ang = u * 2 * Math.PI; return [c[0] + r * Math.cos(ang), c[1] + y, c[2] + r * Math.sin(ang)]; },
    (u, v, p, nn) => lc(typeof base === 'function' ? base(u, v, p, nn) : base, nn, o.spec || 0), { wrap: true, flat: o.flat !== false, center: (u, v) => { const k = Math.min(n - 1, Math.floor(v * n + 1e-6)); return [c[0], c[1] + lerp(profile[k][1], (profile[k + 1] || profile[k])[1], v * n - k), c[2]]; }, extra: o.extra });
}

// ======================= ALAS DE PLUMAS =======================
// Una pluma: eje curvo y contorno redondeado; color que cambia desde la raiz y mas oscuro en los bordes; el eje central brilla.
function feather(side, root, ang, len, wid, curl, cA, cB, z0, o = {}) {
  const segs = o.segs || 4, LAT = [-1, -0.5, 0, 0.5, 1];
  const center = s => { // punto del eje en x/y
    let a = ang * D, x = root[0], y = root[1];
    const steps = 6;
    for (let i = 0; i < steps * s; i++) { x += Math.cos(a) * len / steps; y += Math.sin(a) * len / steps; a -= (curl * D) / steps; }
    const frac = steps * s - Math.floor(steps * s);
    if (frac > 0 && Math.floor(steps * s) < steps) { x += Math.cos(a) * len / steps * frac; y += Math.sin(a) * len / steps * frac; }
    return { x, y, a };
  };
  const width = s => wid * Math.pow(Math.max(0, Math.sin(Math.PI * Math.pow(Math.min(s, 0.999), 0.72))), 0.55);
  const P = (u, v) => { // u: a lo ancho, v: a lo largo
    const c = center(v), w = width(v) * LAT[Math.round(u * 4)], nx = -Math.sin(c.a), ny = Math.cos(c.a);
    return [side * (c.x + nx * w), c.y + ny * w, z0 + 0.9 * v * v + Math.abs(LAT[Math.round(u * 4)]) * 0.12];
  };
  const base = hash(Math.round(root[0] * 7), Math.round(root[1] * 7), Math.round(ang)) * 0.1 + 0.95;
  const C = (u, v) => {
    const l = LAT[Math.round(u * 4)];
    let col = mix(cA, cB, Math.pow(v, o.pow || 1.2));
    col = shade(col, base * (1 - 0.16 * Math.abs(l) * Math.abs(l)) * (o.dark || 1) * (0.86 + 0.14 * Math.min(1, v * 2.2)));
    if (l === 0) col = mix(col, '#ffffff', 0.28 * (1 - v * 0.5));
    return col;
  };
  return surf('Body', 4, segs, (u, v) => P(u, v), (u, v) => C(u, v), { extra: o.extra });
}

// Ala plegada: borde de ataque (hombro-codo-muneca), remeras grandes en abanico y cobertoras pequenas encima.
function featherWing(side, main, tip, sc = 1) {
  sc *= 0.64;
  const S = [1.9, 22.8], E = [6.6 * sc + 0.6, 28.2], Wr = [13.6 * sc, 30.2];
  const lead = t => { // t 0..1 a lo largo de hombro -> codo -> muneca
    if (t < 0.5) { const k = t / 0.5; return [lerp(S[0], E[0], k), lerp(S[1], E[1], k) + 1.1 * Math.sin(k * Math.PI)]; }
    const k = (t - 0.5) / 0.5; return [lerp(E[0], Wr[0], k), lerp(E[1], Wr[1], k) + 0.8 * Math.sin(k * Math.PI)];
  };
  const out = [];
  const pearl = mix(main, '#ffffff', 0.15);
  const row = (n, t0, t1, a0, a1, len0, len1, wid, cA, cB, z, shadow, curl) => {
    for (let i = 0; i < n; i++) {
      const k = n === 1 ? 0.5 : i / (n - 1), t = lerp(t0, t1, k), r = lead(t);
      const ang = lerp(a0, a1, Math.pow(k, 0.9)), len = lerp(len0, len1, Math.sin(k * Math.PI * 0.9 + 0.15) * 0.8 + 0.2 * k) * sc;
      out.push(...feather(side, r, ang, len, wid * sc, curl, cA, cB, z + i * 0.014, { dark: shadow, pow: 1.5, segs: 4 }));
    }
  };
  // capa de atras: remeras primarias y secundarias (largas y claras con la punta de color)
  row(8, 0.52, 1.0, -52, 6, 17, 14, 2.0, pearl, tip, 2.30, 0.84, 9);
  row(9, 0.04, 0.55, -96, -62, 13, 17, 2.1, pearl, mix(main, tip, 0.55), 2.52, 0.9, 7);
  // capa media: cobertoras medianas
  row(8, 0.08, 0.98, -88, -12, 8.2, 9.6, 1.9, mix(main, '#ffffff', 0.25), mix(main, tip, 0.2), 2.78, 0.96, 6);
  // cobertoras pequenas, en el borde de ataque
  row(9, 0.04, 1.0, -84, -2, 4.4, 5.2, 1.5, mix(main, '#ffffff', 0.4), mix(main, '#ffffff', 0.2), 3.02, 1.04, 5);
  return out;
}

// ======================= ALAS DE MURCIELAGO / DRAGON =======================
function batWing(side, mem, bone, sc = 1) {
  const S = [1.7, 23.4], W = [1.7 + 7.4 * sc, 31.2];
  const T = [[1.7 + 17 * sc, 35.4], [1.7 + 18.4 * sc, 27.6], [1.7 + 15.2 * sc, 19.8], [1.7 + 9.2 * sc, 14.8]];
  const H = [2.3, 17.2];
  const X = (p, z) => [side * p[0], p[1], z];
  const out = [];
  const zOf = (r) => 2.4 + 0.7 * r;
  // membrana entre dedos: sectores desde la muneca hasta el borde festoneado
  const rays = [...T.map(t => t), H];
  const valley = (a, b) => { const m = lerp3([...a, 0], [...b, 0], 0.5), q = lerp3(m, [...W, 0], 0.3); return [q[0], q[1]]; };
  for (let g = 0; g < rays.length - 1; g++) {
    const a = rays[g], b = rays[g + 1], v = valley(a, b), R = 3;
    for (let i = 0; i < R; i++) for (let h = 0; h < 2; h++) {
      // dos mitades del sector (a-v y v-b): el borde exterior forma el festoneado
      const e0 = h ? v : a, e1 = h ? b : v;
      const p = (k, r) => { const base = lerp3([...W, 0], [...e0, 0], r), base2 = lerp3([...W, 0], [...e1, 0], r); return lerp3(base, base2, k); };
      const r0 = i / R, r1 = (i + 1) / R;
      const q = [p(0, r0), p(0, r1), p(1, r1), p(1, r0)].map(pp => X(pp, zOf(Math.hypot(pp[0] - W[0], pp[1] - W[1]) / (14 * sc))));
      const col = r => mix(shade(mem, 0.55), mem, 0.35 + 0.65 * r);
      out.push(quadOf('Body', q, [col(r0), col(r1), col(r1), col(r0)]));
    }
  }
  const boneC = shade(bone, 1);
  const strip = (a, b, w0, w1, c) => { // hueso: tira con ancho
    const d = norm([b[0] - a[0], b[1] - a[1], 0]), nx = -d[1], ny = d[0];
    out.push(quadOf('Body', [[side * (a[0] + nx * w0), a[1] + ny * w0, 2.35], [side * (b[0] + nx * w1), b[1] + ny * w1, 2.35], [side * (b[0] - nx * w1), b[1] - ny * w1, 2.35], [side * (a[0] - nx * w0), a[1] - ny * w0, 2.35]], [mix(c, '#ffffff', 0.12), shade(c, 0.8), shade(c, 0.8), mix(c, '#ffffff', 0.12)]));
  };
  strip(S, W, 0.85, 0.65, boneC);
  for (const t of T) strip(W, t, 0.5, 0.12, boneC);
  strip(W, [W[0] - 1.4, W[1] + 3.6], 0.4, 0.08, boneC);
  return out;
}

// ======================= ALAS DE MARIPOSA =======================
// Ala delantera (triangulo redondeado) y trasera (gota), con venas finas, banda de color, borde oscuro y puntos blancos.
function butterflyWing(side, c1, c2, edge, spot, sc = 1) {
  const out = [];
  const B = [1.8, 24.2], K0 = 0.95;
  const wings = [
    { a0: -2, a1: 98, R: a => K0 * 16.5 * sc * (0.55 + 0.45 * Math.pow(Math.sin(Math.PI * (a + 2) / 100 * 0.92 + 0.12), 0.8)), z: 2.4, dots: 7 },
    { a0: -104, a1: -8, R: a => K0 * 12 * sc * (0.6 + 0.4 * Math.sin(Math.PI * (a + 104) / 96 * 0.95 + 0.1)), z: 2.5, dots: 5 }
  ];
  wings.forEach((w, wi) => {
    const NU = 44, NV = 6, K = 0.62;
    out.push(...surf('Body', NU, NV, (u, v) => { const a = lerp(w.a0, w.a1, u) * D, r = w.R(lerp(w.a0, w.a1, u)) * v; return [side * (B[0] + r * Math.cos(a)), B[1] + r * Math.sin(a), w.z + 0.35 * v * v]; },
      (u, v, p, n) => {
        let col = mix(c1, c2, smooth(0.0, 0.75, v));
        if (v < 0.22) col = mix(shade(c1, 0.55), col, v / 0.22);
        const vein = Math.round(u * NU) % 7 === 0 && v > 0.25 && v < 0.88;
        if (vein) col = mix(col, edge, 0.3);
        if (v > 0.8) col = mix(col, edge, smooth(0.8, 0.96, v));
        return col;
      }, { flip: false }));
    for (let i = 0; i < w.dots; i++) { // puntos blancos en el borde oscuro
      const aa = lerp(w.a0, w.a1, (i + 0.8) / (w.dots + 0.6)), r = w.R(aa) * 0.9, cx = side * (B[0] + r * Math.cos(aa * D)), cy = B[1] + r * Math.sin(aa * D), q = 0.42;
      out.push(quadOf('Body', [[cx - q, cy, w.z + 0.34], [cx, cy + q, w.z + 0.34], [cx + q, cy, w.z + 0.34], [cx, cy - q, w.z + 0.34]], [spot, spot, spot, spot]));
    }
  });
  return out;
}

// ======================= CABEZA =======================
const GOLD = '#e8b930';
function santaHat(redA = '#c4161c', redB = '#e8362f', fur = '#f4f6fb') {
  const axis = t => [4.8 * t * t * t + 0.4 * t, 33.0 + 12.6 * t - 7.4 * t * t, 0.1 + 1.0 * t * t];
  const rad = t => 4.55 * Math.pow(1 - t, 0.92) + 0.8;
  const out = [];
  out.push(...surf('Head', 28, 16, (u, v) => { const c = axis(v), a = u * 2 * Math.PI, r = rad(v), dx = Math.cos(a), dz = Math.sin(a); return [c[0] + r * dx, c[1] + r * (Math.abs(dx) < 2 ? 0.2 * v : 0) + 0.0, c[2] + r * dz]; },
    (u, v, p, n) => lc(mix(redA, redB, 0.5), n, 0.3), { wrap: true, center: (u, v) => axis(v) }));
  out.push(...surf('Head', 32, 10, (u, v) => { const a = u * 2 * Math.PI, b = v * 2 * Math.PI, R = 4.95 + 0.98 * Math.cos(b); return [R * Math.cos(a), 32.7 + 0.95 * Math.sin(b), R * Math.sin(a)]; },
    (u, v, p, n) => lc(mix(fur, shade(fur, 0.88), hash(Math.round(u * 32), Math.round(v * 10), 1) * 0.6), n), { wrap: true, center: (u) => [4.95 * Math.cos(u * 2 * Math.PI), 32.7, 4.95 * Math.sin(u * 2 * Math.PI)] }));
  const tip = axis(1);
  out.push(...ball('Head', [tip[0] + 0.1, tip[1] - 1.3, tip[2] + 0.4], [1.9, 1.9, 1.9], (u, v) => mix('#ffffff', '#e1e7f2', hash(Math.round(u * 12), Math.round(v * 8), 2) * 0.7), { nu: 14, nv: 9 }));
  return out;
}

function halo(pale, custom) {
  const c = custom || (pale ? ['#fff6c8', '#ffe9a0'] : ['#ffd75a', '#d9a21c']);
  return surf('Head', 40, 10, (u, v) => { const a = u * 2 * Math.PI, b = v * 2 * Math.PI, R = 3.9 + 0.5 * Math.cos(b); return [R * Math.cos(a), 38 + 0.42 * Math.sin(b) * (pale ? 1 : 1.2), R * Math.sin(a)]; },
    (u, v, p, n) => mix(lc(c[1], n, 0.5), c[0], 0.35), { wrap: true, center: (u) => [3.9 * Math.cos(u * 2 * Math.PI), 38, 3.9 * Math.sin(u * 2 * Math.PI)], extra: { b: 0.8 } });
}

function crown(metal = '#e0aa24', gemList = ['#d6232b', '#2158d6', '#16a34a', '#9b30e8']) {
  const out = [];
  const gold = (u, v, p, n) => metal;
  out.push(...lathe('Head', [0, 0, 0], [[4.1, 32], [4.9, 32], [5.0, 32.5], [5.0, 33.7], [4.9, 34.2], [4.15, 34.2], [4.15, 32]], gold, { nu: 32, spec: 0.7 }));
  for (let k = 0; k < 8; k++) {
    const a = k * Math.PI / 4, x = 4.55 * Math.cos(a), z = 4.55 * Math.sin(a), h = k % 2 ? 3.4 : 4.4;
    out.push(...tube('Head', [x, 34.1, z], [x * 0.95, 34.1 + h, z * 0.95], 0.95, 0.18, gold, { nu: 6, spec: 0.7 }));
    out.push(...ball('Head', [x * 0.95, 34.1 + h + 0.3, z * 0.95], [0.5, 0.5, 0.5], '#f6f2ea', { nu: 8, nv: 6, spec: 0.6 }));
  }
  gemList.map((g, q) => [g, q]).forEach(([col, q]) => { const a = q * Math.PI / 2; out.push(...ball('Head', [4.95 * Math.cos(a), 33, 4.95 * Math.sin(a)], [0.65, 0.65, 0.65], col, { nu: 8, nv: 6, spec: 0.8 })); });
  return out;
}

function topHat(blk = '#17171d', band = '#b3141c') {
  const out = [];
  out.push(...lathe('Head', [0, 0, 0], [[3.5, 32.1], [6.3, 32.1], [6.45, 32.6], [6.3, 33.2], [4.1, 33], [4.0, 33]], blk, { nu: 36, spec: 0.4 }));
  out.push(...lathe('Head', [0, 0, 0], [[4.0, 33], [4.0, 34.2], [4.04, 36], [4.2, 41], [3.4, 41.4], [0, 41.4]], (u, v, p, n) => (p[1] > 34.2 && p[1] < 36 ? band : blk), { nu: 36, spec: 0.5 }));
  return out;
}

function wizardHat(body, band, star) {
  const prof = [[3.6, 32.1], [6.4, 32.1], [6.5, 32.6], [6.2, 33.1], [4.3, 33.4], [3.9, 34.4], [3.2, 37.6], [2.4, 40.2], [1.5, 42.4], [0.6, 44.2], [0, 44.8]];
  return lathe('Head', [0, 0, 0], prof, (u, v, p, n) => (p[1] > 33.5 && p[1] < 34.7 ? band : (star && hash(Math.round(u * 14), Math.round(p[1] * 1.5), 8) > 0.93 ? star : body)), { nu: 32, spec: 0.35, flat: false });
}

// ======================= CAPAS =======================
function cloth({ top, bot, trim, collar = trim, wave = 0.32, deco, sc = 0.45 }) {
  const out = [];
  const X0 = -5, X1 = 5, NU = 20, NV = 16;
  const ybot = x => 8.0 + 0.7 * (0.5 + 0.5 * Math.sin(x * 1.9));
  const zf = (x, y) => 3.2 + wave * Math.sin(x * 1.25 + 0.5) + 0.1 * Math.sin(x * 2.6 + y * 0.3) + 0.0 * y;
  out.push(...surf('Body', NU, NV, (u, v) => { const x = lerp(X0, X1, u), yb = ybot(x), y = lerp(23.9, yb, v); return [x, y, zf(x, y) + 0.5 * (1 - v) * 0.0]; },
    (u, v, p, n) => {
      let col = mix(top, bot, Math.pow(v, 1.1));
      if (u < 0.06 || u > 0.94) col = trim;
      else if (v > 0.93) col = mix(col, trim, smooth(0.93, 0.99, v));
      if (v < 0.11) col = mix(collar, shade(collar, 0.82), hash(Math.round(u * 20), Math.round(v * 16), 7));
      if (deco) { const d = deco(p, u, v); if (d) col = d; }
      return lc(col, n, 0.15);
    }, { flip: false }));
  return out;
}

// Capa "Early Tester": tela roja lisa y gastada (como la capa Minecon 2012 envejecida) con la B dorada dibujada en la propia tela.
function earlyCape(NU = 30, NV = 40) {
  const X0 = -5, X1 = 5;
  const ybot = x => 8.0 + 0.55 * (0.5 + 0.5 * Math.sin(x * 2.3 + 1)) + 0.5 * hash(Math.round(x * 3), 5, 9) * (x > -4.6 && x < 4.6 ? 1 : 0.2);
  const zf = (x, y) => 3.2 + 0.26 * Math.sin(x * 1.1 + 0.4) + 0.07 * Math.sin(x * 2.9 + y * 0.35);
  // Distancia con signo (negativa dentro) de la B: un palo, dos panzas y tres barras.
  const sdBox = (x, y, cx, cy, hx, hy) => { const dx = Math.abs(x - cx) - hx, dy = Math.abs(y - cy) - hy; return Math.hypot(Math.max(dx, 0), Math.max(dy, 0)) + Math.min(Math.max(dx, dy), 0); };
  const ring = (x, y, cx, cy, rx, ry, th) => { const e = Math.hypot((x - cx) / rx, (y - cy) / ry); return Math.max(e - 1, 1 - th - e) * Math.min(rx, ry) * 0.9; };
  const inB = (x, y) => {
    const stem = sdBox(x, y, -1.75, 16.9, 0.85, 5.0);
    const top = x < -1.3 ? 9 : ring(x, y, -1.3, 19.4, 2.9, 2.5, 0.4);
    const bot = x < -1.3 ? 9 : ring(x, y, -1.3, 14.4, 3.3, 2.85, 0.38);
    const bars = Math.min(sdBox(x, y, -0.8, 21.45, 1.6, 0.45), sdBox(x, y, -0.8, 16.9, 1.6, 0.42), sdBox(x, y, -0.8, 11.95, 1.9, 0.45));
    return Math.min(stem, top, bot, bars);
  };
  const out = [];
  out.push(...surf('Body', NU, NV, (u, v) => { const x = lerp(X0, X1, u), yb = ybot(x), y = lerp(23.9, yb, v); return [x, y, zf(x, y)]; },
    (u, v, p, n) => {
      const x = p[0], y = p[1];
      // tela: rojo que se oscurece hacia abajo, pliegues verticales suaves y manchas de desgaste
      let col = mix('#bc1624', '#5c0a13', Math.pow(v, 1.05));
      const fold = 0.5 + 0.5 * Math.sin(x * 2.1 + 0.8);
      col = mix(col, shade(col, 0.78), fold * 0.5);
      col = mix(col, shade(col, 0.72), hash(Math.round(x * 2.2), Math.round(y * 2.2), 3) * 0.5);
      // bordes mas oscuros y desgastados
      const edge = Math.min(u, 1 - u) * 10;
      col = mix(shade(col, 0.55), col, smooth(0, 1.3, edge));
      if (v > 0.9) col = mix(col, shade(col, 0.6), smooth(0.9, 1, v));
      if (v < 0.07) col = mix('#e0a82e', '#8e5f10', hash(Math.round(u * 24), 2, 4) * 0.6 + 0.2); // cuello dorado
      // la B: sombra oscura debajo y dorado con degradado encima
      const sh = inB(x - 0.28, y + 0.28), g = inB(x, y);
      col = mix(col, '#2a0307', 1 - smooth(-0.05, 0.3, sh) > 0 ? (1 - smooth(-0.05, 0.3, sh)) * 0.75 : 0);
      const gold = mix('#d99a14', '#fff0a0', clamp01((y - 11) / 11));
      col = mix(col, gold, 1 - smooth(-0.12, 0.2, g));
      return g < 0.1 ? shade(gold, 0.85 + 0.15 * lit(n)) : lc(col, n, 0.1);
    }, { flip: false }));
  // Grosor de capa real (~1 px): dorso y cantos, para que de lado no sea una tela de grosor cero.
  const T = 1.0, back = '#4a0810';
  out.push(...surf('Body', NU, NV, (u, v) => { const x = lerp(X0, X1, u), yb = ybot(x), y = lerp(23.9, yb, v); return [x, y, zf(x, y) - T]; },
    (u, v, p, n) => lc(mix(back, shade(back, 0.7), v), n, 0.1), { flip: false }));
  for (const side of [0, 1]) out.push(...surf('Body', 2, NV, (u, v) => { const x = side ? X1 : X0, yb = ybot(x), y = lerp(23.9, yb, v); return [x, y, zf(x, y) - T * u]; },
    (u, v, p, n) => lc(shade(back, 0.85), n, 0.1), { flip: !!side }));
  out.push(...surf('Body', NU, 2, (u, v) => { const x = lerp(X0, X1, u), y = 23.9; return [x, y, zf(x, y) - T * v]; },
    (u, v, p, n) => lc('#d99a14', n, 0.1), { flip: false }));
  return out;
}
const stars = (n, seed, cols) => Array.from({ length: n }, (_, i) => { const x = -4.6 + 9.2 * hash(i, seed, 1), y = 9 + 14 * hash(i, seed, 2), q = 0.18 + 0.3 * hash(i, seed, 3); return { x, y, q, c: cols[i % cols.length] }; });
function starQuads(list, zf) { return list.map(s => quadOf('Body', [[s.x - s.q, s.y, zf(s.x, s.y)], [s.x, s.y + s.q, zf(s.x, s.y)], [s.x + s.q, s.y, zf(s.x, s.y)], [s.x, s.y - s.q, zf(s.x, s.y)]], [s.c, s.c, s.c, s.c])); }

// ======================= MASCOTAS =======================
function dragonPet(gc = '#34a85a', belly = '#e7cf86') {
  const g = (u, v, p, n) => gc, out = [], o = { extra: { b: 1.1 } };
  const C = [10.4, 27.2, 0];
  out.push(...ball('Body', C, [2.5, 2.3, 3.0], g, { ...o, spec: 0.35 }));
  out.push(...ball('Body', [10.4, 26.1, -1.1], [1.7, 1.5, 1.5], belly, o));
  out.push(...ball('Body', [10.4, 29.4, -2.8], [1.9, 1.7, 1.8], g, { ...o, spec: 0.35 }));
  out.push(...ball('Body', [10.4, 28.8, -4.3], [1.1, 0.8, 1.0], '#4cc171', o));
  out.push(...ball('Body', [9.3, 29.9, -3.9], [0.42, 0.42, 0.42], '#fbe14a', o), ...ball('Body', [11.5, 29.9, -3.9], [0.42, 0.42, 0.42], '#fbe14a', o));
  out.push(...tube('Body', [9.5, 30.8, -2.4], [8.9, 33.2, -1.4], 0.45, 0.06, '#e9e0c8', { ...o, nu: 6 }), ...tube('Body', [11.3, 30.8, -2.4], [11.9, 33.2, -1.4], 0.45, 0.06, '#e9e0c8', { ...o, nu: 6 }));
  out.push(...tube('Body', [10.4, 26, 2.6], [10.4, 25.2, 7.8], 1.3, 0.12, g, { ...o, nu: 8, nv: 3 }));
  for (const s of [-1, 1]) {
    const bx = 10.4 + s * 2.1;
    out.push(quadOf('Body', [[bx, 28.2, 0.4], [bx + s * 4.2, 31.8, 1.2], [bx + s * 5.4, 28.4, 1.6], [bx + s * 1.2, 25.6, 0.9]], ['#2b9a57', '#6ee09a', '#3fbf70', '#2b9a57'].map(c => c)), quadOf('Body', [[bx + s * 4.2, 31.8, 1.2], [bx + s * 6.4, 29.2, 1.8], [bx + s * 5.4, 28.4, 1.6], [bx + s * 4.2, 31.8, 1.2]], ['#6ee09a', '#3fbf70', '#2b9a57', '#6ee09a']));
  }
  return out;
}
function ghostPet(ca = '#f4f9ff', cb = '#b6cdea') {
  const out = [], o = { extra: { b: 1.1 } }, c = [10.8, 28, 0];
  out.push(...surf('Body', 20, 10, (u, v) => { const a = u * 2 * Math.PI, b = v * Math.PI * 0.92, bot = v > 0.8 ? 0.55 * Math.sin(a * 5) * smooth(0.8, 1, v) : 0; return [c[0] + 3 * Math.sin(b) * Math.cos(a), c[1] + 4 * Math.cos(b) + bot - (v > 0.8 ? 0.4 * (v - 0.8) * 5 : 0), c[2] + 2.8 * Math.sin(b) * Math.sin(a)]; },
    (u, v, p, n) => lc(mix(ca, cb, v * 0.7), n), { wrap: true, center: () => c, extra: o.extra }));
  out.push(...ball('Body', [9.4, 28.8, -2.5], [0.55, 0.85, 0.4], '#15202e', o), ...ball('Body', [12.2, 28.8, -2.5], [0.55, 0.85, 0.4], '#15202e', o), ...ball('Body', [10.8, 26.8, -2.6], [0.55, 0.6, 0.35], '#15202e', o));
  out.push(...ball('Body', [8.2, 25.8, 0], [0.9, 1.5, 0.9], '#e1ecfa', o), ...ball('Body', [13.4, 25.8, 0], [0.9, 1.5, 0.9], '#e1ecfa', o));
  return out;
}
function slimePet(c1 = '#3bbf5c', c2 = '#86e89d') {
  const out = [], o = { extra: { b: 1.1 } }, c = [10.6, 27, 0];
  const se = (a) => Math.sign(a) * Math.pow(Math.abs(a), 0.55);
  out.push(...surf('Body', 20, 12, (u, v) => { const a = u * 2 * Math.PI, b = v * Math.PI; return [c[0] + 3.2 * se(Math.sin(b) * Math.cos(a)), c[1] + 2.6 * se(Math.cos(b)), c[2] + 3.0 * se(Math.sin(b) * Math.sin(a))]; },
    (u, v, p, n) => lc(mix(c1, c2, 0.4 + 0.2 * Math.sin(u * 6)), n, 0.5), { wrap: true, center: () => c, extra: o.extra }));
  out.push(...ball('Body', [9.5, 27.5, -3.2], [0.55, 0.75, 0.3], '#0b1f10', o), ...ball('Body', [11.7, 27.5, -3.2], [0.55, 0.75, 0.3], '#0b1f10', o), ...ball('Body', [10.6, 25.9, -3.3], [0.7, 0.3, 0.3], '#0b1f10', o));
  return out;
}
function snowmanPet(scarf = '#c4202a') {
  const out = [], o = { extra: { b: 1.0 } }, w = (u, v) => '#f3f7ff';
  out.push(...ball('Body', [10.6, 25.4, 0], [2.9, 2.6, 2.9], w, { ...o, nu: 14, nv: 9 }), ...ball('Body', [10.6, 28.8, 0], [2.3, 2.1, 2.3], w, { ...o, nu: 14, nv: 9 }), ...ball('Body', [10.6, 31.8, 0], [1.8, 1.7, 1.8], w, { ...o, nu: 14, nv: 9 }));
  out.push(...tube('Body', [10.6, 31.7, -1.5], [10.6, 31.6, -4.2], 0.38, 0.05, '#ee6a1c', { ...o, nu: 6 }));
  out.push(...ball('Body', [9.8, 32.5, -1.5], [0.3, 0.3, 0.2], '#111', o), ...ball('Body', [11.4, 32.5, -1.5], [0.3, 0.3, 0.2], '#111', o));
  out.push(...surf('Body', 20, 6, (u, v) => { const a = u * 2 * Math.PI, b = v * 2 * Math.PI, R = 2.0 + 0.5 * Math.cos(b); return [10.6 + R * Math.cos(a), 30.4 + 0.5 * Math.sin(b), R * Math.sin(a)]; }, (u, v, p, n) => lc(scarf, n), { wrap: true, center: (u) => [10.6 + 2 * Math.cos(u * 2 * Math.PI), 30.4, 2 * Math.sin(u * 2 * Math.PI)], extra: o.extra }));
  out.push(...lathe('Body', [10.6, 0, 0], [[0, 33.1], [2.4, 33.1], [2.4, 33.4], [1.6, 33.4], [1.6, 35.2], [0, 35.2]], '#15151c', { ...o, nu: 16 }));
  return out;
}

function build() {
  const pairs = f => [...f(1), ...f(-1)], o = {};
  const fw = (a, b, s) => pairs(sd => featherWing(sd, a, b, s));
  o['alas-blancas'] = fw('#e6ebf5', '#ffffff', 1.1);
  o['alas-angel'] = fw('#f6f7fb', '#f2c94c', 1.2);
  o['alas-rojas'] = fw('#a3141a', '#ff6b5b', 1.1);
  o['alas-sombra'] = fw('#1b0407', '#e0261b', 1.2);
  o['alas-hielo'] = fw('#6fc0f0', '#f2fbff', 1.2);
  o['alas-neon'] = fw('#00c8ff', '#b53bff', 1.1);
  o['alas-fenix'] = fw('#c2410c', '#ffd23f', 1.2);
  const bw = (m, b, s) => pairs(sd => batWing(sd, m, b, s));
  o['alas-demonio'] = bw('#7a24c0', '#2a1238', 1.1);
  o['alas-dragon'] = bw('#26a05a', '#0d3a1f', 1.2);
  o['alas-dragon-jade'] = bw('#17b393', '#073b32', 1.2);
  const bt = (a, b, e, s, sc) => pairs(sd => butterflyWing(sd, a, b, e, s, sc));
  o['alas-mariposa'] = bt('#ff9a3c', '#ffd23f', '#2a1208', '#ffffff', 1.05);
  o['alas-hada'] = bt('#ff8ad8', '#8ae8ff', '#6a2c8f', '#ffffff', 1.0);
  o['gorro-santa'] = santaHat();
  o['aureola'] = halo(true);
  o['halo'] = halo(false);
  o['corona'] = crown();
  o['copa'] = topHat();
  const zf = (x, y) => 3.2 + 0.32 * Math.sin(x * 1.25 + 0.5) + 0.1 * Math.sin(x * 2.6 + y * 0.3) + 0.3;
  o['capa-santa'] = cloth({ top: '#e8362f', bot: '#8e0f15', trim: '#fbfbff', deco: (p, u, v) => null });
  o['capa-galaxia'] = [...cloth({ top: '#2a1a74', bot: '#070320', trim: '#9a76ff', collar: '#6a48d0', deco: (p, u, v) => { const n = Math.sin(p[0] * 0.6 + p[1] * 0.35) * Math.cos(p[1] * 0.5); return n > 0.35 ? mix('#3a1f8a', '#d046c8', 0.35 + 0.4 * n) : null; } }), ...starQuads(stars(46, 4, ['#ffffff', '#a8dcff', '#ffe9a8']), zf)];
  o['capa-rey'] = cloth({ top: '#7a26b8', bot: '#2c0a48', trim: '#f6f2ea', collar: '#f6f2ea', deco: (p, u, v) => (v > 0.88 && Math.floor(u * 20) % 3 === 1 ? '#15121a' : null) });
  o['capa-vampiro'] = cloth({ top: '#b8121f', bot: '#14040a', trim: '#0b0b10', collar: '#1b0509', wave: 0.4 });
  o['capa-dragon'] = cloth({ top: '#33b870', bot: '#0b3a22', trim: '#f0c030', deco: (p, u, v) => { const row = Math.floor(v * 14), cx = (u * 20 + (row % 2 ? 0.5 : 0)) % 1; return cx > 0.35 && cx < 0.65 && (v * 14) % 1 > 0.3 ? '#9af5c0' : null; } });
  o['mascota-dragon'] = dragonPet();
  o['mascota-fantasma'] = ghostPet();
  o['mascota-slime'] = slimePet();
  o['mascota-muneco'] = snowmanPet();
  return o;
}
module.exports = { surf, ball, tube, lathe, quadOf, lc, earlyCape, build, featherWing, batWing, butterflyWing, cloth, santaHat, halo, crown, topHat, wizardHat, dragonPet, ghostPet, slimePet, snowmanPet, mix, shade, hash, smooth, stars: (...a) => stars(...a), starQuads: (...a) => starQuads(...a) };
