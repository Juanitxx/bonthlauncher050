// Cosmeticos de alta resolucion (estilo tienda de Lunar Client): alas con plumas, gorros esculpidos, capas con pliegues y mascotas.
// Se generan con sculpt.js (voxeles finos fusionados en cajas, con las caras tapadas ocultas) para que se vean bien sin costar FPS.
'use strict';
const { sculpt, solid, ell, cap, mix, shade, hash, ramp, lit } = require('./sculpt');
const noise = () => 0.5; // sin ruido: superficies lisas

const D = Math.PI / 180;
const smooth = (a, b, x) => { const t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); };
const pal = (a, b, n = 6) => Array.from({ length: n }, (_, i) => mix(a, b, i / (n - 1)));

// ======================= ALAS =======================
// Alas de plumas: plumas grandes en abanico y plumas pequenas (coberteras) cerca del hombro, en dos capas para que se solapen.
function featherWing(side, main, tip, sc = 1) {
  const L = 17 * sc, S = [1.6, 23.2];
  const colors = pal(main, tip, 4);
  const box = side > 0 ? [1, 11, 2.3, 2 + L, 36, 3.3] : [-(2 + L), 11, 2.3, -1, 36, 3.3];
  return sculpt('Body', box, [0.7, 0.7, 0.5], (x, y, z, i, j, k) => {
    const u = x * side - S[0], v = y - S[1];
    if (u < -0.2) return null;
    const r = Math.hypot(u, v), phi = Math.atan2(v, Math.max(u, 0.001)) / D;
    if (phi < -82 || phi > 64) return null;
    const dphi = 8.2, idx = Math.floor((phi + 82) / dphi), fc = -82 + (idx + 0.5) * dphi, off = (phi - fc) / (dphi / 2);
    const lenF = L * (0.4 + 0.6 * Math.max(0, Math.cos((fc - 16) / 86 * Math.PI / 2)));
    const cov = 0.4 * L;
    if (r > lenF * (1 - 0.16 * off * off)) return null;
    let c;
    if (r < cov) {
      // coberteras: escamas pequenas
      c = ramp(colors, 0.05 + 0.3 * (r / cov));
      if (phi > 46) c = shade(main, 0.62);
    } else {
      if (k !== idx % 2) return null;
      const tt = (r - cov) / (lenF - cov);
      c = ramp(colors, 0.18 + 0.82 * Math.pow(Math.max(0, Math.min(1, r / L)), 1.3));
      if (Math.abs(off) < 0.17) c = mix(c, '#ffffff', 0.35);
      else if (Math.abs(off) > 0.78) c = shade(c, 0.8);
      if (idx % 2) c = shade(c, 0.94);
    }
    return c;
  });
}

// Alas de murcielago / dragon: hueso del brazo, cuatro dedos y membrana con borde festoneado.
function batWing(side, mem, bone, sc = 1) {
  const S = [1.6, 23.6], W = [1.6 + 7 * sc, 30.4], H = [1.8, 16.8];
  const T = [[1.6 + 16.5 * sc, 34], [1.6 + 17.8 * sc, 26.5], [1.6 + 14.6 * sc, 19.2], [1.6 + 8.6 * sc, 14.2]];
  const mid = (a, b) => [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2];
  const V = [mid(T[0], T[1]), mid(T[1], T[2]), mid(T[2], T[3])].map(m => [m[0] + (W[0] - m[0]) * 0.34, m[1] + (W[1] - m[1]) * 0.34]);
  const poly = [S, W, T[0], V[0], T[1], V[1], T[2], V[2], T[3], H];
  const inside = (px, py) => { let c = false; for (let a = 0, b = poly.length - 1; a < poly.length; b = a++) { const [xa, ya] = poly[a], [xb, yb] = poly[b]; if ((ya > py) !== (yb > py) && px < (xb - xa) * (py - ya) / (yb - ya) + xa) c = !c; } return c; };
  const segd = (px, py, a, b) => { const abx = b[0] - a[0], aby = b[1] - a[1], t = Math.max(0, Math.min(1, ((px - a[0]) * abx + (py - a[1]) * aby) / (abx * abx + aby * aby))); return Math.hypot(px - a[0] - abx * t, py - a[1] - aby * t); };
  const memP = pal(shade(mem, 0.7), mem, 3), boneP = pal(shade(bone, 0.6), bone, 4);
  const box = side > 0 ? [1, 12.5, 2.3, 3 + 18.5 * sc, 35.5, 3.3] : [-(3 + 18.5 * sc), 12.5, 2.3, -1, 35.5, 3.3];
  return sculpt('Body', box, [0.8, 0.8, 0.5], (x, y, z, i, j, k) => {
    const px = x * side, py = y;
    let d = segd(px, py, S, W) - 0.2; // brazo, mas grueso
    for (const t of T) d = Math.min(d, segd(px, py, W, t) + 0.12 * Math.hypot(px - W[0], py - W[1]) / 10 - 0.0);
    const thumb = segd(px, py, W, [W[0] - 1.2, W[1] + 3.4]);
    if (thumb < 0.45) return ramp(boneP, 0.5 + 0.5 * (1 - thumb / 0.45));
    const bone = d < 0.55;
    if (bone) return ramp(boneP, 0.35 + 0.65 * lit([0, 1, -1 + (z - 2.8) * 3]));
    if (k === 1) return null;
    if (!inside(px, py)) return null;
    const t = Math.min(1, Math.hypot(px - W[0], py - W[1]) / (13 * sc));
    return ramp(memP, 0.15 + 0.7 * t);
  });
}

// Alas de mariposa: dos lobulos con borde oscuro, venas y manchas.
function butterflyWing(side, c1, c2, edge, spot, sc = 1) {
  const lobes = [{ c: [1.6 + 8.2 * sc, 28.6], r: [8.6 * sc, 8.2] }, { c: [1.6 + 6 * sc, 19.2], r: [6 * sc, 5.8] }];
  const colors = pal(c1, c2, 3);
  const box = side > 0 ? [1, 12, 2.4, 3 + 17.5 * sc, 38, 3.2] : [-(3 + 17.5 * sc), 12, 2.4, -1, 38, 3.2];
  return sculpt('Body', box, [0.8, 0.8, 0.4], (x, y) => {
    const px = x * side;
    let best = null, dmin = 9;
    lobes.forEach((l, n) => { const d = Math.hypot((px - l.c[0]) / l.r[0], (y - l.c[1]) / l.r[1]); if (d < dmin) { dmin = d; best = n; } });
    if (dmin > 1) return null;
    const ang = Math.atan2(y - 23.5, px - 1.6) / D;
    if (dmin > 0.84) return edge;
    if (dmin > 0.74 && dmin < 0.8) return spot;
    if (Math.abs(((ang + 360) % 16) - 8) < 0.7 && dmin < 0.84) return shade(ramp(colors, dmin), 0.78);
    for (let s = 0; s < 2; s++) { // manchas
      const cx = 1.6 + (3 + hash(s, best, 1) * 11) * sc, cy = best ? 16 + hash(s, 9, 2) * 6 : 25 + hash(s, 8, 3) * 8;
      if (Math.hypot(px - cx, y - cy) < 0.9 + 0.8 * hash(s, best, 4) && dmin > 0.18) return spot;
    }
    return ramp(colors, Math.min(0.99, dmin * 1.05));
  });
}

// ======================= CABEZA =======================
const WHITE = ['#cfd5e2', '#e6eaf2', '#f6f8fc', '#ffffff'];
const REDS = ['#6e0b11', '#9a1218', '#c71f24', '#e53d36', '#f26c5c'];
const GOLD = ['#7a5410', '#a8771a', '#d4a02b', '#f2c94c', '#fff0a0'];

function santaHat() {
  const axis = t => [4.6 * t * t * t + 0.5 * t, 33.0 + 9.4 * t - 6.4 * t * t, 0.1 + 1.2 * t * t];
  const A = Array.from({ length: 37 }, (_, i) => axis(i / 36));
  const rad = t => 4.5 * Math.pow(1 - t, 0.9) + 0.85;
  const tip = axis(1), pom = [tip[0] + 0.2, tip[1] - 1.2, tip[2] + 0.6];
  return sculpt('Head', [-6.2, 31.6, -6.2, 8.6, 40.5, 6.8], 0.8, (x, y, z) => {
    const rho = Math.pow(Math.abs(x) ** 3 + Math.abs(z) ** 3, 1 / 3);
    const dp = Math.hypot(x - pom[0], y - pom[1], z - pom[2]);
    if (dp < 1.85) { const n = noise(x, y, z, 0.5); return ramp(WHITE, lit([x - pom[0], y - pom[1], z - pom[2]])); }
    const db = Math.hypot(rho - 4.95, y - 32.8);
    if (db < 1.05) { const n = noise(x, y, z, 0.55); return ramp(WHITE, lit([x * 0.4, (y - 32.8) * 2 + 0.5, z * 0.4])); }
    if (y < 32.4) return null;
    let bestIn = -1, bi = 0;
    for (let q = 0; q < A.length; q++) { const t = q / 36, m = rad(t) - Math.hypot(x - A[q][0], y - A[q][1], z - A[q][2]); if (m > bestIn) { bestIn = m; bi = q; } }
    if (bestIn < 0) return null;
    const a = A[bi];
    let c = ramp(REDS, lit([x - a[0], y - a[1] + 0.3, z - a[2]]));
        return c;
  });
}

function halo(pale) {
  const P = pale ? ['#c9b46a', '#efe0a0', '#fff6c8', '#ffffff'] : GOLD;
  return sculpt('Head', [-5.2, 36.4, -5.2, 5.2, 39.4, 5.2], 0.5, (x, y, z) => {
    const rho = Math.hypot(x, z);
    const dy = y - 37.9, d = Math.hypot(rho - 4, dy * (pale ? 1.2 : 1.45));
    if (d > 0.62) return null;
    return ramp(P, 0.35 + 0.65 * (1 - d / 0.62) * 0.6 + 0.4 * lit([x * 0.2, (dy) * 4, z * 0.2]));
  }, { bob: 0.8 });
}

function crown() {
  const gems = [['#d6232b', '#ff6a6a'], ['#2158d6', '#7fb0ff'], ['#16a34a', '#7be39a']];
  return sculpt('Head', [-5.6, 31.6, -5.6, 5.6, 38.4, 5.6], 0.6, (x, y, z) => {
    const rho = Math.hypot(x, z), ang = Math.atan2(z, x);
    const k = Math.round(ang / (Math.PI / 4)), da = Math.abs(ang - k * Math.PI / 4) * rho; // distancia lateral al pico mas cercano
    // aro
    if (rho > 3.9 && rho < 4.85 && y >= 32 && y < 34.2) {
      if (y > 32.7 && y < 33.6 && rho > 4.55) { // gemas incrustadas en los cuatro lados
        const q = Math.round(ang / (Math.PI / 2)), dg = Math.abs(ang - q * Math.PI / 2) * 4.7;
        if (dg < 0.8) return ramp(gems[((q % 3) + 3) % 3], lit([x, y - 33 + 0.3, z]));
      }
      const band = y < 32.45 || y > 33.85;
      return ramp(GOLD, band ? 0.75 : 0.25 + 0.5 * lit([x, 0.4, z]));
    }
    // picos
    const hP = 34.2 + 3.2 * (k % 2 ? 0.72 : 1);
    if (rho > 4.0 && rho < 4.8 && y >= 34.2 && y < hP) {
      const w = 1.25 * (1 - (y - 34.2) / (hP - 34.2));
      if (da < w) return ramp(GOLD, 0.2 + 0.7 * lit([x, 0.6, z]));
    }
    // perlas en las puntas
    const tipY = hP + 0.25, tx = 4.4 * Math.cos(k * Math.PI / 4), tz = 4.4 * Math.sin(k * Math.PI / 4);
    if (Math.hypot(x - tx, y - tipY, z - tz) < 0.6) return ramp(WHITE, lit([x - tx, y - tipY, z - tz]));
    return null;
  }, { bob: 0 });
}

function topHat() {
  const BLK = ['#0b0b0f', '#16161c', '#23232d', '#34343f', '#4a4a58'];
  return sculpt('Head', [-6.6, 31.6, -6.6, 6.6, 42, 6.6], 0.8, (x, y, z) => {
    const rho = Math.hypot(x, z);
    // ala curvada hacia arriba en el borde
    const lift = rho > 4.6 ? (rho - 4.6) * 0.18 : 0;
    if (rho < 6.4 && y >= 32 + lift && y < 33 + lift && !(rho < 4.1 && false)) return ramp(BLK, 0.15 + 0.7 * lit([x, 1, z]) + 0.1 * (x < -2 ? 0.5 : 0));
    if (y >= 33 && y < 41.4) {
      const rr = 4.0 + 0.35 * ((y - 33) / 8.4);
      if (rho < rr) {
        if (y > 33.6 && y < 35.8 && rho > rr - 0.6) { // cinta roja con hebilla dorada al frente
          if (z < -2.9 && Math.abs(x) < 1.5 && y > 34.0 && y < 35.4) return Math.abs(x) < 0.6 && y > 34.5 && y < 34.9 ? '#2a2210' : ramp(GOLD, 0.4 + 0.5 * lit([x, 1, -1]));
          return ramp(REDS, 0.3 + 0.5 * lit([x, 0.5, z]));
        }
        const hl = Math.abs(x + 1.8) < 0.45 && z < 0 ? 0.35 : 0; // brillo vertical
        return ramp(BLK, 0.1 + 0.55 * lit([x, 0.2, z]) + hl);
      }
    }
    if (y >= 41.4 && y < 42 && rho < 3.9) return ramp(BLK, 0.3 + 0.5 * lit([x, 1, z]));
    return null;
  });
}

// ======================= CAPAS =======================
// Capa con degradado en franjas, pliegues verticales con relieve, ribete y dobladillo festoneado.
function hdCape({ top, bot, trim, collar = trim, deco, hemTrim = true, scallop = 0.55, steps = 5 }) {
  return sculpt('Body', [-5.2, 7.2, 3.05, 5.2, 24.2, 3.95], [0.8, 1.0, 0.45], (x, y, z, i, j, k) => {
    const fold = Math.sin(x * 1.35 + 0.4), ridge = fold > 0.35;
    const yb = 8.0 + scallop * (0.5 + 0.5 * Math.sin(x * 2.4)) - 0.4;
    if (y < yb) return null;
    const isCollar = y > 22.3;
    if (k === 1 && !ridge && !isCollar && Math.abs(x) < 4.6) return null;
    const t = Math.max(0, Math.min(1, (y - 8) / 15.5));
    let c = mix(bot, top, Math.floor(t * steps) / (steps - 1));
    if (fold > 0.6) c = shade(c, 1.1); else if (fold < -0.6) c = shade(c, 0.86);
    if (k === 1) c = shade(c, 1.06);
    if (deco) { const d = deco(x, y, k, t); if (d) c = d; }
    if (Math.abs(x) > 4.55) c = trim;
    else if (hemTrim && y < 9.3) c = trim;
    if (isCollar) c = collar;
    return c;
  });
}

const star = (x, y, k, t, d = 0.955) => { const h = hash(Math.round(x * 2), Math.round(y * 2), 3); return h > d ? (h > 0.985 ? '#ffffff' : '#9ad7ff') : null; };

// ======================= MASCOTAS =======================
function pet(prims, box, res = 0.8) { return sculpt('Body', box, res, solid(prims), { bob: 1.1 }); }
const ELL = (c, r) => ell(c, r);

function dragonPet() {
  const G = ['#1b5e34', '#27824a', '#3fae66', '#6bd88a'], BELLY = ['#b8964a', '#dcbc6a', '#f0da96'], H = ['#d9d3c2', '#f4efe2'];
  const c = [10.3, 27.2, 0];
  return pet([
    { s: ELL([9.5, 28.8, -3.5], [0.5, 0.5, 0.5]), pal: ['#0a0a0a'], fixed: 0 },
    { s: ELL([11.1, 28.8, -3.5], [0.5, 0.5, 0.5]), pal: ['#0a0a0a'], fixed: 0 },
    { s: ELL([9.5, 28.8, -3.2], [0.8, 0.8, 0.8]), pal: ['#f7e04a'], fixed: 0 },
    { s: ELL([11.1, 28.8, -3.2], [0.8, 0.8, 0.8]), pal: ['#f7e04a'], fixed: 0 },
    { s: cap([9.5, 30.4, -2.2], [9.2, 32.4, -1.2], 0.42, 0.1), pal: H, c: [9.5, 30.4, -2.2] },
    { s: cap([11.1, 30.4, -2.2], [11.4, 32.4, -1.2], 0.42, 0.1), pal: H, c: [11.1, 30.4, -2.2] },
    { s: ELL([10.3, 28.2, -4.5], [1.0, 0.7, 1.0]), pal: G, c: [10.3, 28.2, -3] },
    { s: ELL([10.3, 29.2, -2.7], [1.9, 1.7, 1.9]), pal: G, c: [10.3, 29.2, -2.7] },
    { s: (x, y, z) => (z < -0.4 && y < 27.2 && Math.abs(x - 10.3) < 1.6 ? ELL([10.3, 26.5, -0.5], [2.1, 2.2, 2.4])(x, y, z) : 0), pal: BELLY, c: [10.3, 26.5, -3] },
    { s: ELL([10.3, 26.6, 0.3], [2.6, 2.4, 3.1]), pal: G, c: c },
    { s: cap([10.3, 25.8, 2.6], [10.3, 25, 7.4], 1.3, 0.2), pal: G, c: [10.3, 25.5, 4] },
    { s: ELL([10.3, 29.4, 1.2], [0.35, 0.7, 0.35]), pal: ['#e5d9ad'], fixed: 0 },
    { s: ELL([10.3, 28.5, 3], [0.35, 0.6, 0.35]), pal: ['#e5d9ad'], fixed: 0 },
    // alas pequenas
    { s: (x, y, z) => (Math.abs(x - 10.3) > 2.0 && Math.abs(x - 10.3) < 5.6 && Math.abs(z - 0.8 - (y - 28) * 0.4) < 0.25 ? ELL([10.3 + 3.8 * Math.sign(x - 10.3), 29, 0.8], [2.2, 2.8, 1])(x, y, z) : 0), pal: ['#2b9a57', '#57cc83', '#8ae8aa'], c: [10.3, 28, 0] }
  ], [4.6, 22.6, -6, 16, 33.6, 8], 0.8);
}

function ghostPet() {
  const P = ['#9db9de', '#c6dbf2', '#e8f2ff', '#ffffff'];
  return pet([
    { s: ELL([9.8, 28.5, -2.1], [0.35, 0.55, 0.3]), pal: ['#14202e'], fixed: 0 },
    { s: ELL([11.8, 28.5, -2.1], [0.35, 0.55, 0.3]), pal: ['#14202e'], fixed: 0 },
    { s: ELL([10.8, 26.9, -2.2], [0.5, 0.55, 0.3]), pal: ['#14202e'], fixed: 0 },
    { s: ELL([9.3, 27.6, -1.9], [0.5, 0.3, 0.3]), pal: ['#ffb3c1'], fixed: 0 },
    { s: ELL([12.3, 27.6, -1.9], [0.5, 0.3, 0.3]), pal: ['#ffb3c1'], fixed: 0 },
    { s: (x, y, z) => (y > 24.4 + 0.5 * Math.sin((x - 10.8) * 3.1) + 0.5 * Math.sin((z) * 3.3) ? ELL([10.8, 28, 0], [3, 4, 2.7])(x, y, z) : 0), pal: P, c: [10.8, 28, 0] },
    { s: ELL([8, 26.5, 0], [0.9, 1.3, 0.9]), pal: P, c: [8, 26.5, 0] }, { s: ELL([13.6, 26.5, 0], [0.9, 1.3, 0.9]), pal: P, c: [13.6, 26.5, 0] }
  ], [6.6, 23.2, -3.2, 15.2, 32.4, 3.4], 0.75);
}

function slimePet() {
  const G = ['#1f8a3c', '#35b955', '#62dc7c', '#a6f2b4'];
  const sq = (c, r) => (x, y, z) => { const d = (Math.abs((x - c[0]) / r[0]) ** 3 + Math.abs((y - c[1]) / r[1]) ** 3 + Math.abs((z - c[2]) / r[2]) ** 3); return d < 1 ? 1 - d : 0; };
  return pet([
    { s: ELL([9.6, 27.2, -2.9], [0.45, 0.65, 0.3]), pal: ['#0b1f10'], fixed: 0 }, { s: ELL([11.6, 27.2, -2.9], [0.45, 0.65, 0.3]), pal: ['#0b1f10'], fixed: 0 },
    { s: ELL([10.6, 25.9, -3], [0.6, 0.25, 0.3]), pal: ['#0b1f10'], fixed: 0 },
    { s: ELL([9.2, 29.6, -2], [0.7, 0.4, 0.5]), pal: ['#ffffff'], fixed: 0 },
    { s: sq([10.6, 27, 0], [3, 2.6, 2.9]), pal: G, c: [10.6, 27, 0] }
  ], [7, 23.8, -3.4, 14.4, 30.4, 3.4], 0.75);
}

function snowmanPet() {
  const W = ['#b9c6dc', '#dbe5f3', '#f4f8ff', '#ffffff'];
  return pet([
    { s: cap([10.6, 31.6, -1.4], [10.6, 31.6, -4.1], 0.34, 0.06), pal: ['#e56a1c', '#ff8c3a'], c: [10.6, 31.6, -2] },
    { s: ELL([9.8, 32.2, -1.8], [0.28, 0.28, 0.2]), pal: ['#111'], fixed: 0 }, { s: ELL([11.4, 32.2, -1.8], [0.28, 0.28, 0.2]), pal: ['#111'], fixed: 0 },
    { s: ELL([10.6, 28.6, -2.4], [0.3, 0.3, 0.25]), pal: ['#111'], fixed: 0 }, { s: ELL([10.6, 27.2, -2.8], [0.3, 0.3, 0.25]), pal: ['#111'], fixed: 0 },
    { s: (x, y, z) => (y > 30.3 && y < 31 ? ELL([10.6, 30.6, 0], [2.1, 0.55, 2.1])(x, y, z) : 0), pal: ['#8d1018', '#c4202a', '#e5424b'], c: [10.6, 30.6, 0] },
    { s: (x, y, z) => (y > 33.2 && y < 34.4 && Math.hypot(x - 10.6, z) < 1.55 ? 1 : (y > 32.6 && y < 33.2 && Math.hypot(x - 10.6, z) < 2.3 ? 1 : 0)), pal: ['#0d0d12', '#1c1c24', '#2c2c38'], c: [10.6, 33, 0] },
    { s: ELL([10.6, 31.8, 0], [1.9, 1.7, 1.9]), pal: W, c: [10.6, 31.8, 0] },
    { s: ELL([10.6, 28.7, 0], [2.4, 2.1, 2.4]), pal: W, c: [10.6, 28.7, 0] },
    { s: ELL([10.6, 25.4, 0], [3, 2.6, 3]), pal: W, c: [10.6, 25.4, 0] },
    { s: ELL([7.4, 28.8, 0], [1.1, 0.25, 0.25]), pal: ['#5a3a1a'], fixed: 0 }, { s: ELL([13.8, 28.8, 0], [1.1, 0.25, 0.25]), pal: ['#5a3a1a'], fixed: 0 }
  ], [6.8, 22.4, -4.6, 14.8, 34.6, 4], 0.75);
}

// Casco de osito navideno: la cabeza entera queda dentro de una cabeza de oso redondeada, con hocico, orejas, mejillas,
// mono rojo en el cuello y un gorro de Papa Noel encima (cubre todo, como un casco).
function bearHelmet() {
  const FUR = ['#7a4a22', '#9a6232', '#b97c45', '#d39858', '#e2ad6e'];
  const LIGHT = ['#c99a6a', '#e0b88a', '#f0d2a8', '#f8e3c4'];
  const RED = ['#7d0c14', '#a8141e', '#cf2230', '#e9474f'];
  // superelipsoide (esquinas redondeadas pero cubre toda la cabeza 8x8x8)
  const sup = (c, r, n = 4) => (x, y, z) => { const d = Math.pow(Math.abs((x - c[0]) / r[0]) ** n + Math.abs((y - c[1]) / r[1]) ** n + Math.abs((z - c[2]) / r[2]) ** n, 1 / n); return d < 1 ? 1 - d : 0; };
  const head = sculpt('Head', [-6.8, 22.4, -6.8, 6.8, 35.6, 6.2], 0.55, solid([
    // ojos (negros con brillo)
    { s: ELL([-1.75, 29.55, -5.62], [0.22, 0.22, 0.2]), pal: ['#ffffff'], fixed: 0 },
    { s: ELL([2.25, 29.55, -5.62], [0.22, 0.22, 0.2]), pal: ['#ffffff'], fixed: 0 },
    { s: ELL([-2.0, 29.2, -5.25], [0.75, 0.85, 0.45]), pal: ['#0d0d10'], fixed: 0 },
    { s: ELL([2.0, 29.2, -5.25], [0.75, 0.85, 0.45]), pal: ['#0d0d10'], fixed: 0 },
    // nariz y boca
    { s: ELL([0, 27.75, -6.35], [0.95, 0.62, 0.55]), pal: ['#2a170d', '#4a2a18'], c: [0, 28.2, -6.0] },
    { s: cap([0, 27.2, -6.25], [0, 26.3, -6.2], 0.18), pal: ['#2a170d'], fixed: 0 },
    { s: cap([0, 26.3, -6.15], [-0.9, 25.9, -6.0], 0.17), pal: ['#2a170d'], fixed: 0 },
    { s: cap([0, 26.3, -6.15], [0.9, 25.9, -6.0], 0.17), pal: ['#2a170d'], fixed: 0 },
    // hocico claro
    { s: ELL([0, 26.7, -5.25], [2.5, 1.85, 1.25]), pal: LIGHT, c: [0, 27.4, -6.4] },
    // mejillas rosadas
    { s: ELL([-3.4, 27.1, -4.75], [0.85, 0.55, 0.5]), pal: ['#f07f86'], fixed: 0 },
    { s: ELL([3.4, 27.1, -4.75], [0.85, 0.55, 0.5]), pal: ['#f07f86'], fixed: 0 },
    // mono rojo en el cuello
    { s: ELL([0, 23.7, -5.85], [0.62, 0.62, 0.5]), pal: RED.slice(0, 3), c: [0, 24, -6.4] },
    { s: ELL([-1.5, 23.75, -5.55], [1.35, 0.95, 0.55]), pal: RED, c: [-1.5, 24.2, -6.2] },
    { s: ELL([1.5, 23.75, -5.55], [1.35, 0.95, 0.55]), pal: RED, c: [1.5, 24.2, -6.2] },
    // orejas (salen a los lados por debajo del gorro), interior claro
    { s: ELL([-4.5, 33.5, -0.75], [1.1, 1.1, 0.5]), pal: LIGHT, c: [-4.5, 33.8, -1.6] },
    { s: ELL([4.5, 33.5, -0.75], [1.1, 1.1, 0.5]), pal: LIGHT, c: [4.5, 33.8, -1.6] },
    { s: ELL([-4.6, 33.6, -0.2], [1.7, 1.7, 0.9]), pal: FUR, c: [-4.6, 34.1, -1.2] },
    { s: ELL([4.6, 33.6, -0.2], [1.7, 1.7, 0.9]), pal: FUR, c: [4.6, 34.1, -1.2] },
    // borde de pelo blanco en la base (cuello)
    { s: (x, y, z) => (y < 23.9 ? sup([0, 23.4, -0.1], [5.85, 0.75, 5.85], 3)(x, y, z) : 0), pal: WHITE, c: [0, 24.4, 0] },
    // cabeza
    { s: sup([0, 28.0, -0.1], [5.55, 5.35, 5.55], 6), pal: FUR, c: [0.4, 29.4, -2.2] } // cubre tambien la segunda capa de la skin
  ]));
  // Gorro de Papa Noel encima de la cabeza del oso, un poco mas grande y alto que el normal
  const Y0 = 33.2, axis = t => [3.8 * t * t * t + 0.4 * t, Y0 + 0.4 + 7.6 * t - 5.2 * t * t, 1.0 + 1.4 * t * t];
  const A = Array.from({ length: 37 }, (_, i) => axis(i / 36));
  const rad = t => 3.7 * Math.pow(1 - t, 0.9) + 0.8;
  const tip = axis(1), pom = [tip[0] + 0.2, tip[1] - 1.2, tip[2] + 0.6];
  const hat = sculpt('Head', [-6.8, 31.8, -6.6, 9.2, 41.8, 7.4], 0.75, (x, y, z) => {
    const rho = Math.pow(Math.abs(x) ** 3 + Math.abs(z - 1.0) ** 3, 1 / 3);
    const dp = Math.hypot(x - pom[0], y - pom[1], z - pom[2]);
    if (dp < 1.9) return ramp(WHITE, lit([x - pom[0], y - pom[1], z - pom[2]]));
    const db = Math.hypot(rho - 3.9, y - (Y0 - 0.1));
    if (db < 1.0) return ramp(WHITE, lit([x * 0.4, (y - Y0) * 2 + 0.5, z * 0.4]));
    if (y < Y0 - 0.4) return null;
    let bestIn = -1, bi = 0;
    for (let q = 0; q < A.length; q++) { const m = rad(q / 36) - Math.hypot(x - A[q][0], y - A[q][1], z - A[q][2]); if (m > bestIn) { bestIn = m; bi = q; } }
    if (bestIn < 0) return null;
    const a = A[bi];
    return ramp(REDS, lit([x - a[0], y - a[1] + 0.3, z - a[2]]));
  });
  // centrado sobre la cabeza (el hocico sobresale delante, asi que todo va un poco hacia atras)
  for (const q of [...head, ...hat]) { q.from = [q.from[0], q.from[1], q.from[2] + 0.45]; q.to = [q.to[0], q.to[1], q.to[2] + 0.45]; }
  return [...head, ...hat];
}

// id -> cubos (reemplaza los modelos simples del mismo id)
function build() {
  const wingPair = f => [...f(1), ...f(-1)];
  const out = {};
  const fw = (a, b, s) => wingPair(sd => featherWing(sd, a, b, s));
  out['alas-blancas'] = fw('#dfe5f1', '#ffffff', 1.1);
  out['alas-angel'] = fw('#f4f6fb', '#f2c94c', 1.2);
  out['alas-rojas'] = fw('#a3141a', '#ff6b5b', 1.1);
  out['alas-sombra'] = fw('#1a0306', '#e0261b', 1.2);
  out['alas-hielo'] = fw('#7cc8f2', '#f2fbff', 1.2);
  out['alas-neon'] = fw('#00c8ff', '#b53bff', 1.1);
  out['alas-fenix'] = fw('#c2410c', '#ffd23f', 1.2);
  const bw = (m, b, s) => wingPair(sd => batWing(sd, m, b, s));
  out['alas-demonio'] = bw('#6a1fa8', '#241032', 1.1);
  out['alas-dragon'] = bw('#1f8a4c', '#0c2c18', 1.2);
  out['alas-dragon-jade'] = bw('#16a085', '#073b32', 1.2);
  const bt = (a, b, e, s, sc) => wingPair(sd => butterflyWing(sd, a, b, e, s, sc));
  out['alas-mariposa'] = bt('#ff9a3c', '#ffd23f', '#2a1208', '#ffffff', 1.05);
  out['alas-hada'] = bt('#ff8ad8', '#8ae8ff', '#6a2c8f', '#ffffff', 1.0);
  out['gorro-santa'] = santaHat();
  out['casco-osito'] = bearHelmet();
  out['aureola'] = halo(true);
  out['halo'] = halo(false);
  out['corona'] = crown();
  out['copa'] = topHat();
  out['capa-santa'] = hdCape({ top: '#e0261b', bot: '#7d0c12', trim: '#ffffff', deco: (x, y, k) => (y > 21.6 && y < 22.6 && Math.abs(x) > 3.3 && Math.abs(x) < 4.5 && k === 1 ? '#f2c94c' : null) });
  out['capa-galaxia'] = hdCape({ top: '#2a1a6e', bot: '#06031a', trim: '#8f6cff', collar: '#5a3cc2', deco: (x, y, k, t) => { const n = noise(x, y, 0, 3.2); return star(x, y, k, t) || (n > 0.62 ? mix('#2a1a6e', '#c24bd1', 0.35 + 0.25 * t) : null); } });
  out['capa-rey'] = hdCape({ top: '#6d1fa8', bot: '#2a0a45', trim: '#f4f1ea', collar: '#f4f1ea', deco: (x, y) => { const f = hash(Math.round(x / 1.5), Math.round(y / 1.5), 1) > 0.9 && y < 9.6; return f ? '#0e0e12' : null; } });
  out['capa-vampiro'] = hdCape({ top: '#b0121f', bot: '#14040a', trim: '#0a0a0e', collar: '#1b0509', scallop: 0.9 });
  out['capa-dragon'] = hdCape({ top: '#2fb36a', bot: '#0b3a22', trim: '#f2c94c', deco: (x, y) => { const row = Math.floor(y / 1.5), cx = (x + (row % 2 ? 0.75 : 0)) % 1.5; return Math.abs(cx - 0.75) < 0.2 && ((y % 1.5) < 0.5) ? '#9af5c0' : null; } });
  out['mascota-dragon'] = dragonPet();
  out['mascota-fantasma'] = ghostPet();
  out['mascota-slime'] = slimePet();
  out['mascota-muneco'] = snowmanPet();
  return out;
}

const NEW = [
  { id: 'mascota-dragon', slot: 'aura', name: 'Dragoncito' },
  { id: 'mascota-fantasma', slot: 'aura', name: 'Fantasma amigo' },
  { id: 'mascota-slime', slot: 'aura', name: 'Slime saltarin' },
  { id: 'mascota-muneco', slot: 'aura', name: 'Muneco de nieve' },
  { id: 'casco-osito', slot: 'hat', name: 'Casco osito navideno' }
];

module.exports = { build, NEW };
