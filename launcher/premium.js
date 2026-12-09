// Cosmeticos premium "de tienda": mallas lisas con color por vertice, luz suave y brillo (nada de cubitos pixelados).
// Reemplazan a los modelos viejos del mismo id. Las medidas estan pensadas para la cabeza de Minecraft (8x8x8, y 24..32, frente en -z).
'use strict';
const R = require('./real');
const { surf, ball, tube, lathe, quadOf, lc } = R;
const { mix, shade, hash, sculpt } = require('./sculpt');

const D = Math.PI / 180;
const lerp = (a, b, t) => a + (b - a) * t;
const lerp3 = (a, b, t) => [lerp(a[0], b[0], t), lerp(a[1], b[1], t), lerp(a[2], b[2], t)];
const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
const norm = v => { const l = Math.hypot(...v) || 1; return [v[0] / l, v[1] / l, v[2] / l]; };
const smooth = (a, b, x) => { const t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); };
const clamp01 = x => Math.max(0, Math.min(1, x));

// ---------- piezas basicas ----------
// Tubo a lo largo de una curva path(t) con radio rad(t) (cuernos, astas, colas, bigotes). Se cierra en la punta si rad(1) = 0.
function sweep(part, path, rad, col, o = {}) {
  const nu = o.nu || 8, nv = o.nv || 10, frames = [];
  let prevN = null;
  for (let j = 0; j <= nv; j++) {
    const t = j / nv, p = path(t), q = path(Math.min(1, t + 0.01)), q0 = path(Math.max(0, t - 0.01));
    const d = norm(sub(q, q0));
    let n = prevN ? norm(sub(prevN, d.map(x => x * (prevN[0] * d[0] + prevN[1] * d[1] + prevN[2] * d[2])))) : norm(cross(d, Math.abs(d[1]) > 0.9 ? [1, 0, 0] : [0, 1, 0]));
    prevN = n;
    frames.push({ p, n, b: cross(d, n) });
  }
  return surf(part, nu, nv, (u, v) => {
    const j = Math.round(v * nv), f = frames[j], a = u * 2 * Math.PI, r = rad(v), sx = o.flat ? o.flat : 1;
    return [f.p[0] + r * (Math.cos(a) * f.n[0] * sx + Math.sin(a) * f.b[0]), f.p[1] + r * (Math.cos(a) * f.n[1] * sx + Math.sin(a) * f.b[1]), f.p[2] + r * (Math.cos(a) * f.n[2] * sx + Math.sin(a) * f.b[2])];
  }, (u, v, p, n) => lc(typeof col === 'function' ? col(u, v, p, n) : col, n, o.spec || 0), { wrap: true, center: (u, v) => frames[Math.round(v * nv)].p, extra: o.extra });
}
// Elipsoide girado: eje mayor a lo largo de "dir" (gemas, orejas, pupilas que miran a un lado).
function blob(part, c, r, dir, col, o = {}) {
  const d = norm(dir), up = Math.abs(d[1]) > 0.9 ? [1, 0, 0] : [0, 1, 0], s = norm(cross(up, d)), t = cross(d, s);
  const nu = o.nu || 10, nv = o.nv || 7;
  return surf(part, nu, nv, (u, v) => {
    const a = u * 2 * Math.PI, b = v * Math.PI, x = r[0] * Math.sin(b) * Math.cos(a), y = r[1] * Math.sin(b) * Math.sin(a), z = r[2] * Math.cos(b);
    return [c[0] + x * s[0] + y * t[0] + z * d[0], c[1] + x * s[1] + y * t[1] + z * d[1], c[2] + x * s[2] + y * t[2] + z * d[2]];
  }, (u, v, p, n) => lc(typeof col === 'function' ? col(u, v, p, n) : col, n, o.spec || 0), { wrap: true, center: () => c, extra: o.extra });
}
// Toro (aro) horizontal.
function torus(part, c, R0, r0, col, o = {}) {
  return surf(part, o.nu || 32, o.nv || 8, (u, v) => { const a = u * 2 * Math.PI, b = v * 2 * Math.PI, rr = R0 + r0 * Math.cos(b); return [c[0] + rr * Math.cos(a), c[1] + r0 * Math.sin(b) * (o.sy || 1), c[2] + rr * Math.sin(a)]; },
    (u, v, p, n) => lc(typeof col === 'function' ? col(u, v, p, n) : col, n, o.spec || 0), { wrap: true, center: u => [c[0] + R0 * Math.cos(u * 2 * Math.PI), c[1], c[2] + R0 * Math.sin(u * 2 * Math.PI)], extra: o.extra });
}
// Placa curva alrededor de la cabeza (angulos en grados, 270 = frente). rf(a,y) da el radio; se dibuja por los dos lados.
function shell(part, a0, a1, y0, y1, rf, col, o = {}) {
  return surf(part, o.nu || 16, o.nv || 6, (u, v) => { const a = lerp(a0, a1, u) * D, y = lerp(y0, y1, v), r = rf(lerp(a0, a1, u), y, u, v); return [r * Math.cos(a), y + (o.dy ? o.dy(u, v) : 0), r * Math.sin(a)]; },
    (u, v, p, n) => lc(typeof col === 'function' ? col(u, v, p, n) : col, n, o.spec || 0), { center: (u, v) => [0, lerp(y0, y1, v), 0], extra: o.extra, flat: o.flat });
}
// Radio de un cuadrado redondeado (para que las piezas abracen la cabeza cuadrada sin quedar enormes).
const sq = (aDeg, half, p = 12) => { const a = aDeg * D, c = Math.abs(Math.cos(a)), s = Math.abs(Math.sin(a)); return half / Math.pow(Math.pow(c, p) + Math.pow(s, p), 1 / p); };

// ======================= CORONAS =======================
// Aro a la medida de la cabeza, puntas curvas alternadas con perlas, gemas talladas, borde de perlitas y terciopelo dentro.
function crown({ metal, metalDark, gem, gem2, velvet }) {
  const out = [];
  const M = (u, v, p, n) => mix(metalDark, metal, 0.35 + 0.65 * clamp01(n[1] * 0.4 + 0.6));
  const half = 4.8, Y0 = 31.9, H = 1.9; // por fuera de la segunda capa de la skin (4.5)
  // aro (un poco abierto hacia arriba) con molduras arriba y abajo
  out.push(...shell('Head', 0, 360, Y0, Y0 + H, (a, y) => sq(a, half + 0.08 * (y - Y0)), (u, v, p, n) => (v < 0.15 || v > 0.85 ? metal : M(u, v, p, n)), { nu: 36, nv: 3, spec: 0.9 }));
  out.push(...shell('Head', 0, 360, Y0 + 0.2, Y0 + H - 0.1, (a, y) => sq(a, half - 0.25), metalDark, { nu: 24, nv: 1 }));
  out.push(...torus('Head', [0, Y0, 0], half + 0.05, 0.22, metal, { nu: 32, nv: 4, spec: 0.9, sy: 1 }).map(q => fitSquare(q, half + 0.05)));
  out.push(...torus('Head', [0, Y0 + H, 0], half + 0.2, 0.2, metal, { nu: 32, nv: 4, spec: 0.9 }).map(q => fitSquare(q, half + 0.2)));
  // puntas: 8 hojas curvas (altas y bajas), cada una con una perla
  for (let k = 0; k < 8; k++) {
    const ac = 270 + k * 45, tall = k % 2 === 0, h = tall ? 3.4 : 2.3, w = tall ? 13 : 10;
    out.push(...surf('Head', 4, 5, (u, v) => {
      const a = (ac + (u - 0.5) * 2 * w * Math.pow(1 - v, 0.85)) * D, y = Y0 + H + h * v, r = sq(ac + (u - 0.5) * 2 * w * (1 - v), half + 0.2) + 0.35 * v * v;
      return [r * Math.cos(a), y, r * Math.sin(a)];
    }, (u, v, p, n) => lc(mix(metal, metalDark, Math.abs(u - 0.5) * 0.9), n, 0.9), { center: (u, v) => [0, Y0 + H + h * v, 0] }));
    const rt = sq(ac, half + 0.2) + 0.35, at = ac * D;
    out.push(...ball('Head', [rt * Math.cos(at), Y0 + H + h + 0.32, rt * Math.sin(at)], [0.42, 0.42, 0.42], '#f7f3ea', { nu: 6, nv: 4, spec: 0.8 }));
    // gema en la base de cada punta alta, y piedras pequenas en las bajas
    const rg = sq(ac, half) + 0.12, gp = [rg * Math.cos(at), Y0 + H * 0.5, rg * Math.sin(at)];
    out.push(...blob('Head', gp, tall ? [0.62, 0.62, 0.26] : [0.4, 0.4, 0.2], [Math.cos(at), 0, Math.sin(at)], tall ? gem : gem2, { nu: 6, nv: 4, spec: 1 }));
  }
  // perlitas en el borde de arriba
  // terciopelo (gorrito) dentro del aro
  if (velvet) out.push(...lathe('Head', [0, 0, 0], [[4.45, Y0 + 0.4], [4.4, Y0 + 2.2], [3.6, Y0 + 3.3], [2.2, Y0 + 3.85], [0, Y0 + 4.0]], (u, v, p, n) => mix(shade(velvet, 0.7), velvet, 0.5 + 0.5 * Math.cos(u * 2 * Math.PI * 8)), { nu: 20, spec: 0.15, flat: false }),
    ...ball('Head', [0, Y0 + 4.3, 0], [0.55, 0.55, 0.55], metal, { nu: 8, nv: 6, spec: 0.9 }));
  return out;
}
// Lleva los puntos de un aro redondo a la forma de la cabeza (cuadrado redondeado).
function fitSquare(q, half) {
  const v = q.poly.slice();
  for (let i = 0; i < 4; i++) {
    const x = v[i * 3], z = v[i * 3 + 2], r = Math.hypot(x, z) || 1, a = Math.atan2(z, x) / D, k = sq(a, half) / half;
    v[i * 3] = x * k; v[i * 3 + 2] = z * k;
  }
  return { ...q, poly: v };
}

// ======================= CASCO SAMURAI (kabuto con mascara menpo) =======================
function samurai() {
  const out = [];
  const LAC = '#16161b', LAC2 = '#2c2c35', RED = '#8e1a1f', GOLD = '#e2b13c', GOLD2 = '#9c6f17', CORD = '#2a4c9a';
  // cuenco con costillas verticales y remaches (cuadrado redondeado abajo para tapar la cabeza, redondo arriba)
  const BP = [[4.95, 30.6], [4.98, 31.6], [4.88, 32.7], [4.3, 34.1], [3.2, 35.3], [1.7, 36.05], [0.05, 36.25]];
  const bowlR = (a, v) => { const k = Math.min(BP.length - 2, Math.floor(v * (BP.length - 1))), t = v * (BP.length - 1) - k, r = lerp(BP[k][0], BP[k + 1][0], t); return sq(a, r, lerp(8, 2, smooth(0.2, 0.7, v))); };
  const bowlY = v => { const k = Math.min(BP.length - 2, Math.floor(v * (BP.length - 1))), t = v * (BP.length - 1) - k; return lerp(BP[k][1], BP[k + 1][1], t); };
  out.push(...surf('Head', 48, 9, (u, v) => { const a = u * 360, r = bowlR(a, v); return [r * Math.cos(a * D), bowlY(v), r * Math.sin(a * D)]; },
    (u, v, p, n) => { const rib = Math.abs(Math.sin(u * Math.PI * 24)); return lc(rib > 0.92 ? '#5a5a66' : mix(LAC, LAC2, rib * 0.6), n, 0.55); }, { wrap: true, center: (u, v) => [0, bowlY(v) - 1, 0] }));
  for (let k = 0; k < 16; k++) { const a = k / 16 * 360 + 11.25; for (const v of [0.14]) { const r = bowlR(a, v) + 0.05; out.push(...ball('Head', [r * Math.cos(a * D), bowlY(v), r * Math.sin(a * D)], [0.15, 0.15, 0.15], '#c8c8d2', { nu: 4, nv: 2, spec: 0.8 })); } }
  // tehen (adorno de arriba)
  out.push(...torus('Head', [0, 36.1, 0], 0.75, 0.22, GOLD, { nu: 14, nv: 5, spec: 0.9 }));
  // banda dorada del borde
  out.push(...shell('Head', 0, 360, 30.35, 30.85, a => sq(a, 5.02, 8), GOLD, { nu: 32, nv: 1, spec: 0.9 }));
  // visera (mabizashi) al frente
  out.push(...surf('Head', 16, 3, (u, v) => { const a = lerp(200, 340, u) * D, r = sq(a / D, 5.02, 8) + 1.4 * v, y = 30.7 + 0.5 * v - 0.9 * v * v; return [r * Math.cos(a), y, r * Math.sin(a)]; },
    (u, v, p, n) => lc(v > 0.8 ? GOLD : LAC2, n, 0.6), { center: () => [0, 29, 0] }));
  // cubrenuca (shikoro): 4 laminas lacadas en escalon, cubiertas de cordon de seda (odoshi) y borde dorado
  for (let i = 0; i < 5; i++) {
    const yt = 30.45 - i * 1.15, r0 = 5.08 + i * 0.3, r1 = 5.32 + i * 0.32;
    out.push(...surf('Head', 24, 2, (u, v) => { const a = lerp(-58, 238, u) * D, r = sq(a / D, lerp(r0, r1, v), 8), y = yt - 1.3 * v; return [r * Math.cos(a), y, r * Math.sin(a)]; },
      (u, v, p, n) => { const col = Math.floor(u * 24) % 2 ? '#141418' : '#1d1d23'; return lc(v > 0.66 && i === 4 ? GOLD : (v > 0.66 ? '#2c2c34' : col), n, 0.45); }, { center: () => [0, yt, 0], flat: true }));
  }
  // fukigaeshi: aletas que se doblan hacia atras a los lados de la cara
  for (const s of [-1, 1]) out.push(...surf('Head', 3, 3, (u, v) => [s * lerp(5.25, 6.6, u), lerp(30.5, 27.9, v), lerp(-3.0, -1.6, u) + 0.4 * v],
    (u, v, p, n) => lc(u > 0.8 ? GOLD : '#16161b', n, 0.5), { center: () => [s * 3, 29, 0], flat: true }));
  // kuwagata: cuernos dorados en V y disco del clan en el centro
  for (const s of [-1, 1]) out.push(...surf('Head', 3, 12, (u, v) => {
    const t = v, x = s * (0.8 + 4.4 * Math.pow(t, 1.15)), y = 31.4 + 8.6 * t - 0.9 * t * t, z = -5.1 - 1.0 * t + 0.7 * t * t, w = 1.15 * Math.pow(1 - t, 0.55) + 0.14;
    return [x + s * (u - 0.5) * w * 0.6, y + (u - 0.5) * w * -0.4, z];
  }, (u, v, p, n) => lc(mix(GOLD2, GOLD, 0.4 + 0.6 * (1 - Math.abs(u - 0.5) * 2)), n, 1), { center: () => [0, 33, -3] }));
  out.push(...blob('Head', [0, 31.7, -5.2], [1.3, 1.3, 0.34], [0, 0, -1], GOLD, { nu: 14, nv: 6, spec: 1 }), ...blob('Head', [0, 31.7, -5.48], [0.62, 0.62, 0.12], [0, 0, -1], RED, { nu: 12, nv: 4, spec: 0.5 }));
  // menpo: mascara que tapa la mitad de abajo de la cara (nariz marcada, pomulos, bigote y abertura de la boca)
  out.push(...surf('Head', 20, 8, (u, v) => {
    const a = lerp(140, 400, u), y = lerp(23.6, 27.2, v), base = sq(a, 4.8, 12), ar = a * D;
    const fx = Math.cos(ar) * base, fz = Math.sin(ar) * base;
    const front = Math.max(0, -Math.sin(ar));
    const nose = 0.9 * Math.exp(-Math.pow(fx / 0.9, 2)) * smooth(25.4, 26.6, y) * (1 - smooth(26.8, 27.2, y)) * front;
    const cheek = 0.3 * Math.exp(-Math.pow((Math.abs(fx) - 2.6) / 1.2, 2)) * smooth(25.0, 26.5, y) * front;
    const chin = 0.45 * smooth(25.2, 23.8, y) * front;
    return [fx, y, fz - nose - cheek - chin * Math.exp(-Math.pow(fx / 2.6, 2))];
  }, (u, v, p, n) => { const mouth = Math.abs(p[0]) < 1.3 && p[1] > 24.75 && p[1] < 25.2 && p[2] < -4.3; return lc(mouth ? '#060608' : mix('#1d1d24', '#3a1418', 0.35), n, 0.6); }, { center: () => [0, 26, 0] }));
  for (const s of [-1, 1]) out.push(...sweep('Head', t => [s * (0.25 + 2.0 * t), 25.55 + 0.2 * t - 0.75 * t * t, -5.6 + 0.6 * t * t], t => 0.26 * (1 - t) + 0.05, '#d9d9df', { nu: 6, nv: 8 }));
  // yodare-kake: laminas que cuelgan bajo la barbilla
  for (let i = 0; i < 3; i++) out.push(...surf('Head', 18, 2, (u, v) => { const a = lerp(150, 390, u) * D, r = sq(a / D, 4.9 + i * 0.12, 12), y = 23.9 - i * 0.65 - 0.65 * v; return [r * Math.cos(a), y, r * Math.sin(a)]; },
    (u, v, p, n) => lc(Math.floor(u * 14) % 2 ? '#141418' : '#1d1d23', n, 0.4), { center: () => [0, 24, 0], flat: true }));
  return out;
}

// ======================= ASTAS DE RENO =======================
function antlers() {
  const out = [], A = '#5a3a1e', B = '#c9a477';
  const col = (u, v) => mix(A, B, smooth(0, 1, v));
  for (const s of [-1, 1]) {
    const beam = t => [s * (2.3 + 3.6 * t + 0.6 * Math.sin(t * Math.PI)), 32.3 + 8.0 * t - 1.6 * t * t, 0.4 + 1.6 * t - 2.4 * t * t * t];
    out.push(...sweep('Head', beam, t => 0.78 * (1 - t) + 0.2, col, { nu: 8, nv: 14 }));
    out.push(...ball('Head', beam(0), [0.85, 0.5, 0.85], '#4a2e16', { nu: 8, nv: 5 }));
    // puntas que salen hacia delante y arriba
    for (const [t0, len, up, fw] of [[0.18, 2.9, 0.5, -1], [0.42, 3.4, 0.9, -0.8], [0.66, 2.9, 1, -0.4], [0.86, 2.1, 1, 0.2]]) {
      const b = beam(t0), tip = [b[0] + s * 0.4, b[1] + len * up, b[2] + len * fw];
      out.push(...sweep('Head', t => [lerp(b[0], tip[0], t), lerp(b[1], tip[1], t) - 0.4 * Math.sin(t * Math.PI) * (1 - up), lerp(b[2], tip[2], t) - 0.3 * Math.sin(t * Math.PI)], t => 0.46 * (1 - t) + 0.12, (u, v) => mix(col(0, t0), B, v), { nu: 6, nv: 6 }));
    }
    // orejitas de reno
    out.push(...blob('Head', [s * 5.15, 30.6, 0.4], [0.55, 1.35, 0.95], [s, 0.6, 0.2], '#8a5a30', { nu: 10, nv: 6 }), ...blob('Head', [s * 5.25, 30.6, 0.1], [0.3, 0.95, 0.6], [s, 0.6, 0.2], '#e7a3a0', { nu: 8, nv: 5 }));
  }
  // diadema roja con cascabel dorado
  out.push(...surf('Head', 18, 1, (u, v) => { const a = lerp(0, 180, u) * D; return [4.8 * Math.cos(a), 30 + 2.8 * Math.sin(a) + (v - 0.5) * 0.02, lerp(-0.35, 0.65, v)]; }, (u, v, p, n) => lc('#b3141c', n, 0.4), { center: () => [0, 30, 0.15] }));
  out.push(...ball('Head', [2.9, 32.75, -0.2], [0.55, 0.55, 0.55], '#e8b930', { nu: 8, nv: 6, spec: 1 }));
  return out;
}

// ======================= BARBA DE SANTA =======================
function santaBeard() {
  const out = [], W = '#fbfcff', G = '#c9cfdb';
  // barba: concha que envuelve la mandibula, con mechones ondulados que terminan en punta redondeada
  out.push(...surf('Head', 28, 14, (u, v) => {
    const a = lerp(185, 355, u), ar = a * D, front = Math.max(0, -Math.sin(ar)), side = 1 - front;
    const top = 25.4 + 1.4 * side * side, bot = 19.2 + 3.6 * Math.pow(Math.abs(Math.cos(ar)), 1.6) + 2.6 * side;
    const y = lerp(top, bot, v);
    const base = sq(a, 4.75, 12) + 0.3 + 0.9 * Math.sin(v * Math.PI) * front * (0.6 + 0.4 * v);
    const curl = 0.28 * Math.sin(u * Math.PI * 22 + v * 3) * smooth(0.15, 0.6, v);
    const taper = 1 - 0.55 * smooth(0.55, 1, v) * (0.4 + 0.6 * Math.abs(Math.cos(ar)));
    const r = (base + curl) * (0.25 + 0.75 * taper) + (1 - (0.25 + 0.75 * taper)) * 0.6;
    return [r * Math.cos(ar), y, r * Math.sin(ar) * (front > 0.3 ? 1 : 1)];
  }, (u, v, p, n) => { const groove = 0.5 + 0.5 * Math.sin(u * Math.PI * 22 + v * 3); return lc(mix(G, W, 0.55 + 0.45 * groove), n, 0.15); }, { center: (u, v) => [0, lerp(26, 21, v), 0.3], flat: false }));
  // bigote: dos mechones gruesos que se enrollan hacia arriba
  for (const s of [-1, 1]) {
    const path = t => { const a = t * Math.PI * 1.15; return [s * (0.3 + 2.6 * t + 0.6 * Math.sin(a) * t), 26.0 - 0.55 * Math.sin(t * Math.PI) + 1.0 * Math.pow(t, 3), -5.2 - 0.35 * Math.sin(t * Math.PI) + 0.5 * t * t]; };
    out.push(...sweep('Head', path, t => 0.72 * (1 - t * 0.75) * (0.75 + 0.25 * Math.sin(t * Math.PI + 0.3)), (u, v) => mix(W, G, 0.25 * Math.abs(Math.sin(u * Math.PI * 3))), { nu: 10, nv: 12, spec: 0.1 }));
  }
  // boca (sombra) entre bigote y barba
  out.push(...blob('Head', [0, 25.05, -5.3], [1.0, 0.32, 0.2], [0, 0, -1], '#7a2a2a', { nu: 10, nv: 4 }));
  return out;
}


// Gafas de sol: lentes redondeados con brillo, puente y patillas por fuera de la segunda capa de la skin.
function sunglasses() {
  const out = [], F = '#101014';
  for (const s of [-1, 1]) {
    out.push(...surf('Head', 10, 4, (u, v) => { const a = u * 2 * Math.PI, rx = 1.65 * v, ry = 1.0 * v, k = Math.pow(Math.abs(Math.cos(a)) ** 3 + Math.abs(Math.sin(a)) ** 3, -1 / 3); return [s * 2.05 + rx * Math.cos(a) * k, 27.45 + ry * Math.sin(a) * k, -5.0 - 0.12 * (1 - v)]; },
      (u, v, p, n) => mix('#2a2f3a', '#07080b', 0.4 + 0.6 * v) , { wrap: true, center: () => [s * 2.05, 27.45, -3] }));
    out.push(...torus('Head', [0, 0, 0], 1.0, 0.16, F, { nu: 16, nv: 4, spec: 0.6 }).map(q => { const v = q.poly.slice(); for (let i = 0; i < 4; i++) { const x = v[i * 3], y = v[i * 3 + 1], z = v[i * 3 + 2]; v[i * 3] = s * 2.05 + x * 1.7; v[i * 3 + 1] = 27.45 + z * 1.05; v[i * 3 + 2] = -5.0 + y; } return { ...q, poly: v }; }));
    out.push(quadOf('Head', [[s * 1.2, 28.05, -5.06], [s * 2.4, 28.2, -5.06], [s * 2.1, 27.85, -5.06], [s * 1.1, 27.75, -5.06]], Array(4).fill('#5b6372')));
    out.push(...sweep('Head', t => [s * lerp(3.7, 4.82, Math.min(1, t * 3)), 27.95, lerp(-4.95, 3.4, t)], () => 0.13, F, { nu: 5, nv: 6, spec: 0.5 }));
  }
  out.push(...sweep('Head', t => [lerp(-0.45, 0.45, t), 27.9 + 0.12 * Math.sin(t * Math.PI), -5.05], () => 0.12, F, { nu: 5, nv: 4, spec: 0.5 }));
  return out;
}
// Parche pirata: parche de cuero sobre el ojo derecho y cinta que rodea la cabeza en diagonal.
function eyePatch() {
  const out = [];
  out.push(...blob('Head', [2.05, 27.45, -4.98], [1.35, 1.15, 0.22], [0, 0, -1], (u, v, p, n) => mix('#0b0b0e', '#2a2a30', 0.3 + 0.4 * Math.max(0, n[1])), { nu: 14, nv: 6, spec: 0.35 }));
  out.push(...surf('Head', 40, 1, (u, v) => { const a = u * 360, r = sq(a, 4.82, 12), y = 28.3 + 1.1 * Math.cos((a - 290) * D) + (v - 0.5) * 0.5; return [r * Math.cos(a * D), y, r * Math.sin(a * D)]; },
    () => '#141418', { wrap: true, center: () => [0, 28.5, 0] }));
  out.push(...ball('Head', [2.05, 27.6, -5.2], [0.28, 0.28, 0.1], '#9a8f7a', { nu: 6, nv: 3, spec: 0.8 }));
  return out;
}

// ======================= ALAS DE PLUMAS =======================
// Ala de ave medio abierta detras de la espalda: borde de ataque (hombro-muneca-punta), remeras primarias y secundarias largas,
// dos filas de cobertoras encima y escapulares pequenas en la raiz. Cada pluma es redondeada, con raquis brillante y punta de color.
function featherWing(side, pal, sc = 1) {
  const out = [];
  const S = [1.6, 21.6], Wr = [6.6 * sc + 1.4, 30.8], T = [11.8 * sc + 1.4, 33.6];
  const lead = t => t < 0.62 ? (k => [lerp(S[0], Wr[0], k), lerp(S[1], Wr[1], k) + 1.4 * Math.sin(k * Math.PI)])(t / 0.62) : (k => [lerp(Wr[0], T[0], k), lerp(Wr[1], T[1], k) + 0.6 * Math.sin(k * Math.PI)])((t - 0.62) / 0.38);
  const feather = (root, ang, len, wid, cA, cB, z, curl, k) => {
    const pt = v => { let a = ang * D, x = root[0], y = root[1]; const n = 6, st = len / n; for (let i = 0; i < n * v; i++) { const f = Math.min(1, n * v - i); x += Math.cos(a) * st * f; y += Math.sin(a) * st * f; a -= curl * D / n; } return [x, y, a]; };
    out.push(...surf('Body', 2, 5, (u, v) => {
      const [x, y, a] = pt(v), w = wid * Math.pow(Math.sin(Math.PI * Math.pow(Math.min(v, 0.985), 0.62)), 0.6) * (u - 0.5) * 2;
      const X = x - Math.sin(a) * w; return [side * X, y + Math.cos(a) * w, z + 0.32 * Math.max(0, X - 1.6) + 0.55 * v * v + (0.18 - 0.18 * Math.abs(u - 0.5) * 2)];
    }, (u, v, p, n) => {
      let c = mix(cA, cB, Math.pow(v, 1.4));
      c = shade(c, (0.9 + 0.1 * hash(k, 3, 7)) * (1 - 0.18 * Math.abs(u - 0.5) * 2) * (0.82 + 0.18 * Math.min(1, v * 2)));
      if (Math.abs(u - 0.5) < 0.01) c = mix(c, '#ffffff', 0.32 * (1 - v * 0.6));
      return lc(c, n, 0.25);
    }, { extra: {} }));
  };
  const row = (n, t0, t1, a0, a1, l0, l1, wid, cA, cB, z, curl, hue) => {
    for (let i = 0; i < n; i++) {
      const k = n === 1 ? 0.5 : i / (n - 1), t = lerp(t0, t1, k), r = lead(t), A = typeof cA === 'function' ? cA(k) : cA, B = typeof cB === 'function' ? cB(k) : cB;
      feather(r, lerp(a0, a1, k), lerp(l0, l1, k) * sc, wid * sc, A, B, z + i * 0.012, curl, i + hue);
    }
  };
  row(10, 0.62, 1.0, -96, -38, 13.5, 12.0, 1.9, pal.a, pal.tip, 2.35, 8, 0);   // primarias
  row(11, 0.04, 0.62, -100, -96, 9.0, 12.8, 1.9, pal.a, pal.mid, 2.5, 4, 20);   // secundarias
  row(10, 0.08, 0.98, -98, -50, 6.0, 7.2, 1.7, pal.b, pal.mid2 || pal.mid, 2.72, 4, 40); // cobertoras grandes
  row(9, 0.06, 0.96, -96, -55, 3.6, 4.2, 1.45, pal.c, pal.b, 2.9, 3, 60);      // cobertoras pequenas
  row(4, 0.0, 0.2, -110, -100, 3.2, 4.4, 1.4, pal.c, pal.b, 3.0, 3, 80);       // escapulares
  return out;
}
const WING_PAL = {
  'alas-blancas': { a: '#f2f5fb', tip: '#d6e4f7', mid: '#e8eef8', b: '#ffffff', c: '#ffffff' },
  'alas-angel': { a: '#fbfbfd', tip: '#f2c94c', mid: '#fff3cf', b: '#ffffff', c: '#ffffff', mid2: '#fff7e0' },
  'alas-fenix': { a: '#ff9a1f', tip: '#c2120c', mid: '#ff5a14', b: '#ffd23f', c: '#fff1a8', mid2: '#ff8a1a' },
  'alas-obsidiana': { a: '#2a2338', tip: '#0b0910', mid: '#3b2b5c', b: '#4a3a70', c: '#7a5cff', mid2: '#2c2340' },
  'alas-oro-blanco': { a: '#ffffff', tip: '#e2b24a', mid: '#f7e7b8', b: '#ffffff', c: '#fffaf0' },
  'alas-prisma': { a: k => hsl(k * 300, 0.85, 0.72), tip: k => hsl(k * 300 + 40, 0.9, 0.55), mid: k => hsl(k * 300 + 20, 0.85, 0.62), b: k => hsl(k * 300 + 60, 0.7, 0.85), c: '#ffffff' }
};
function hsl(h, s, l) { h = ((h % 360) + 360) % 360; const c = (1 - Math.abs(2 * l - 1)) * s, x = c * (1 - Math.abs((h / 60) % 2 - 1)), m = l - c / 2; const [r, g, b] = h < 60 ? [c, x, 0] : h < 120 ? [x, c, 0] : h < 180 ? [0, c, x] : h < 240 ? [0, x, c] : h < 300 ? [x, 0, c] : [c, 0, x]; return '#' + [r, g, b].map(v => Math.round((v + m) * 255).toString(16).padStart(2, '0')).join(''); }

// ======================= ALAS DE DRAGON =======================
// Huesos de verdad (brazo, antebrazo, garra del pulgar y cuatro dedos) con articulaciones, y membrana festoneada entre los dedos
// que se abomba hacia atras, mas oscura cerca de los huesos y con venas.
function dragonWing(side, P) {
  const out = [], X = p => [side * p[0], p[1], p[2]];
  const S = [1.7, 21.6, 2.4], E = [6.2, 26.4, 3.0], W = [9.6, 30.6, 3.6];
  const F = [[19.5, 31.4, 5.2], [19.2, 23.0, 5.6], [15.2, 16.0, 5.2], [10.0, 13.2, 4.4]], H = [3.0, 14.8, 2.6];
  const bend = (a, b, k) => t => { const q = lerp3(a, b, t); return [q[0], q[1] + k * Math.sin(t * Math.PI), q[2] + 0.3 * Math.sin(t * Math.PI)]; };
  // membrana
  const rays = [...F, H];
  for (let g = 0; g < rays.length - 1; g++) {
    const A = rays[g], B = rays[g + 1], chord = Math.hypot(A[0] - B[0], A[1] - B[1]);
    out.push(...surf('Body', 8, 6, (u, v) => {
      const e = lerp3(A, B, u), dW = [W[0] - e[0], W[1] - e[1]], L = Math.hypot(...dW) || 1, sc = 0.22 * chord * Math.sin(Math.PI * u);
      const edge = [e[0] + dW[0] / L * sc, e[1] + dW[1] / L * sc, e[2]];
      const p = lerp3(W, edge, v);
      return X([p[0], p[1], p[2] + 0.9 * Math.sin(Math.PI * u) * Math.sin(Math.PI * v * 0.8)]);
    }, (u, v, p, n) => {
      const nearBone = Math.min(u, 1 - u), vein = Math.abs(Math.sin(u * Math.PI * 3)) < 0.12 && v > 0.15;
      let c = mix(P.memDark, P.mem, smooth(0, 0.35, nearBone) * (0.4 + 0.6 * v));
      if (v > 0.85) c = mix(c, P.edge, smooth(0.85, 1, v));
      if (vein) c = mix(c, P.memDark, 0.45);
      return lc(c, n, 0.2);
    }, { extra: {} }));
  }
  // membrana interior (hombro-codo-muneca hasta el costado)
  out.push(...surf('Body', 6, 4, (u, v) => { const top = u < 0.5 ? lerp3(S, E, u * 2) : lerp3(E, W, u * 2 - 1), bot = lerp3(H, F[3], u); return X(lerp3(top, bot, v * 0.98)); },
    (u, v, p, n) => lc(mix(P.memDark, P.mem, 0.35 + 0.4 * v), n, 0.2), {}));
  // huesos y articulaciones
  const bone = (a, b, r0, r1, k = 0.4) => out.push(...sweep('Body', t => X(bend(a, b, k)(t)), t => lerp(r0, r1, t), (u, v) => mix(P.bone, P.boneHi, 0.3 + 0.4 * Math.abs(Math.cos(u * Math.PI))), { nu: 7, nv: 6, spec: 0.35 }));
  bone(S, E, 0.62, 0.5, 0.3); bone(E, W, 0.5, 0.4, 0.5);
  for (const f of F) bone(W, f, 0.34, 0.07, 0.6);
  for (const j of [E, W]) out.push(...ball('Body', X(j), [0.62, 0.62, 0.62], P.bone, { nu: 8, nv: 6, spec: 0.35 }));
  // garra del pulgar y puas en el codo
  out.push(...sweep('Body', t => X([W[0] + 0.2 * t, W[1] + 2.3 * t, W[2] - 0.5 * t * t]), t => 0.32 * (1 - t) + 0.02, P.claw, { nu: 6, nv: 5, spec: 0.6 }));
  for (const [k, l] of [[0.3, 1.1], [0.65, 0.9]]) { const b = lerp3(S, E, k); out.push(...sweep('Body', t => X([b[0] - 0.4 * t, b[1] + l * t, b[2] + 0.3 * t]), t => 0.24 * (1 - t) + 0.02, P.claw, { nu: 5, nv: 3 })); }
  return out;
}
const DRAGON_WING = {
  'alas-dragon': { mem: '#3ccf74', memDark: '#145c33', edge: '#0b3a1f', bone: '#1d6b3c', boneHi: '#52d68a', claw: '#efe6cf' }
};

// ======================= GORROS Y SOMBREROS =======================
// Gorra de beisbol: copa de 6 gajos con costuras, boton arriba, visera curva y parche con la B de Bonth.
function cap(colA, colB, logo = '#ffffff') {
  const out = [], Y0 = 29.7, Y1 = 35.0;
  // pared recta hasta pasar las esquinas de la cabeza (y 32.3) y despues la copa redonda
  const capR = (a, v) => v < 0.62 ? sq(a, 4.85, 12) : sq(a, 4.85, lerp(12, 3.2, (v - 0.62) / 0.38)) * Math.pow(Math.cos((v - 0.62) / 0.38 * Math.PI / 2), 0.45);
  const capY = v => v < 0.62 ? lerp(Y0, 33.6, v / 0.62) : 33.6 + (Y1 + 0.3 - 33.6) * Math.sin((v - 0.62) / 0.38 * Math.PI / 2);
  out.push(...surf('Head', 48, 10, (u, v) => { const a = u * 360, r = capR(a, v); return [r * Math.cos(a * D), capY(v), r * Math.sin(a * D)]; },
    (u, v, p, n) => { const seam = v > 0.2 && Math.abs(((u * 6 + 0.25) % 1) - 0.5) > 0.47; return lc(seam ? shade(colA, 0.72) : colA, n, 0.25); }, { wrap: true, center: () => [0, 28.5, 0] }));
  out.push(...ball('Head', [0, Y1 + 0.42, 0], [0.45, 0.25, 0.45], colA, { nu: 8, nv: 4, spec: 0.4 }));
  // visera
  out.push(...surf('Head', 14, 5, (u, v) => { const x = lerp(-4.65, 4.65, u), ext = 3.9 * Math.sqrt(Math.max(0, 1 - Math.pow(x / 4.8, 2))) * v, curve = 0.55 * Math.pow(x / 4.65, 2); return [x * (1 + 0.06 * v), Y0 + 0.2 - 0.25 * v * v - curve * v * 0.4, -4.85 - ext * 1.12 + curve * 0.4]; },
    (u, v, p, n) => lc(v > 0.92 ? shade(colB, 0.8) : colB, [Math.abs(n[0]), Math.abs(n[1]), Math.abs(n[2])], 0.3), { center: () => [0, Y0 + 3, -4] }));
  // parche redondo con una estrella
  out.push(...blob('Head', [0, 31.9, -4.97], [1.55, 1.45, 0.14], [0, 0, -1], logo, { nu: 14, nv: 4, spec: 0.3 }), ...torus('Head', [0, 0, 0], 1.5, 0.12, shade(colA, 0.6), { nu: 18, nv: 4 }).map(q => ({ ...q, poly: q.poly.map((v, i) => i % 3 === 0 ? v : i % 3 === 1 ? 31.9 + q.poly[i + 1] : -5.02 - q.poly[i - 1] * 0) })));
  for (let k = 0; k < 5; k++) { const a0 = (90 + k * 72) * D, a1 = a0 + 36 * D, a2 = a0 - 36 * D, c = [0, 31.9, -5.13];
    out.push(quadOf('Head', [c, [c[0] + 0.32 * Math.cos(a2), c[1] + 0.32 * Math.sin(a2), c[2]], [c[0] + 0.78 * Math.cos(a0), c[1] + 0.78 * Math.sin(a0), c[2]], [c[0] + 0.32 * Math.cos(a1), c[1] + 0.32 * Math.sin(a1), c[2]]], Array(4).fill(colA))); }
  return out;
}
// Gorro de lana: punto acanalado, vuelta gruesa abajo, franja y pompon esponjoso.
function beanie(main, stripe, pom) {
  const out = [];
  // pared recta hasta pasar las esquinas de la cabeza y despues la copa redonda (como las gorras)
  const bR = (a, v) => v < 0.42 ? sq(a, 4.88, 12) : sq(a, 4.88, lerp(12, 2.2, (v - 0.42) / 0.58)) * Math.pow(Math.cos((v - 0.42) / 0.58 * Math.PI / 2 * 0.98), 0.5);
  const bY = v => v < 0.42 ? lerp(30.0, 33.4, v / 0.42) : 33.4 + 2.6 * Math.sin((v - 0.42) / 0.58 * Math.PI / 2);
  const isStripe = y => y > 31.9 && y < 33.1;
  out.push(...surf('Head', 48, 10, (u, v) => { const a = u * 360, r = bR(a, v) + 0.12 * Math.cos(u * Math.PI * 48); return [r * Math.cos(a * D), bY(v), r * Math.sin(a * D)]; },
    (u, v, p, n) => { const rib = 0.5 + 0.5 * Math.cos(u * Math.PI * 48), c = isStripe(p[1]) ? stripe : main; return lc(mix(shade(c, 0.78), c, rib), n, 0.1); }, { wrap: true, center: () => [0, 29, 0] }));
  out.push(...surf('Head', 48, 3, (u, v) => { const a = u * 360, r = sq(a, 5.05, 12) + 0.22 * Math.sin(v * Math.PI) + 0.08 * Math.cos(u * Math.PI * 48); return [r * Math.cos(a * D), 28.4 + 1.9 * v, r * Math.sin(a * D)]; },
    (u, v, p, n) => lc(mix(shade(main, 0.75), main, 0.5 + 0.5 * Math.cos(u * Math.PI * 48)), n, 0.1), { wrap: true, center: () => [0, 29.6, 0] }));
  out.push(...surf('Head', 16, 10, (u, v) => { const a = u * 2 * Math.PI, b = v * Math.PI, f = 1 + 0.16 * Math.sin(a * 7 + b * 5) * Math.sin(b * 6); return [1.85 * f * Math.sin(b) * Math.cos(a), 37.2 + 1.7 * f * Math.cos(b), 1.85 * f * Math.sin(b) * Math.sin(a)]; },
    (u, v, p, n) => lc(mix(pom, shade(pom, 0.82), hash(Math.round(u * 16), Math.round(v * 10), 4) * 0.7), n, 0.05), { wrap: true, center: () => [0, 37.1, 0] }));
  return out;
}
// Auriculares: diadema acolchada y dos cascos con almohadilla, tapa de color y luz.
function headphones(body, pad, accent, catEars) {
  const out = [];
  const arc = t => { const a = lerp(0, 180, t) * D; return [-5.15 * Math.cos(a), 29.6 + 3.55 * Math.sin(a), 0.2]; };
  out.push(...sweep('Head', arc, () => 0.42, body, { nu: 8, nv: 18, spec: 0.5, flat: 1.6 }));
  out.push(...sweep('Head', t => { const p = arc(lerp(0.12, 0.88, t)); return [p[0] * 0.93, p[1] - 0.35, p[2]]; }, () => 0.36, pad, { nu: 8, nv: 14, spec: 0.1 }));
  for (const s of [-1, 1]) {
    out.push(...lathe('Head', [0, 0, 0], [[0, 0], [1.95, 0], [2.15, 0.25], [2.2, 0.9], [2.0, 1.25], [0, 1.3]], body, { nu: 22, spec: 0.6, flat: false }).map(q => rotSide(q, s, [s * 4.6, 28.2, 0.1])));
    out.push(...torus('Head', [0, 0, 0], 1.55, 0.45, pad, { nu: 20, nv: 6, spec: 0.05 }).map(q => rotSide(q, s, [s * 4.7, 28.2, 0.1])));
    out.push(...lathe('Head', [0, 0, 0], [[0, 1.3], [1.25, 1.3], [1.3, 1.42], [0, 1.45]], shade(body, 1.4), { nu: 18, spec: 0.8, flat: false }).map(q => rotSide(q, s, [s * 4.6, 28.2, 0.1])));
    out.push(...torus('Head', [0, 0, 0], 1.75, 0.2, accent, { nu: 22, nv: 4, spec: 0.9 }).map(q => rotSide(q, s, [s * 5.95, 28.2, 0.1])));
    out.push(...sweep('Head', t => [s * lerp(5.25, 5.9, t), lerp(29.6, 29.9, t), 0.2], () => 0.3, body, { nu: 6, nv: 2 }));
    if (catEars) {
      const base = [s * 2.7, 33.3, 0.2];
      out.push(...surf('Head', 4, 5, (u, v) => { const w = (1 - v) * 1.6; return [base[0] + s * (0.9 * v) + (u - 0.5) * 2 * w, base[1] + 2.6 * v, base[2] + (u - 0.5) * 0.2 - 0.25 * Math.abs(u - 0.5) * (1 - v)]; },
        (u, v, p, n) => lc(Math.abs(u - 0.5) < 0.3 && v < 0.75 && v > 0.08 ? mix(accent, '#ffffff', 0.35) : body, n, 0.35), { center: () => [base[0], base[1] + 1, 1.5] }));
    }
  }
  return out;
}
// Gira una pieza modelada sobre el eje Y para que apunte hacia un lado (x) y la mueve a su sitio.
function rotSide(q, s, at) {
  const v = q.poly.slice();
  for (let i = 0; i < 4; i++) { const x = v[i * 3], y = v[i * 3 + 1], z = v[i * 3 + 2]; v[i * 3] = at[0] + s * y; v[i * 3 + 1] = at[1] + x; v[i * 3 + 2] = at[2] + z; }
  return { ...q, poly: v };
}
// Diadema con orejas redondas de oso.
function bearEars(fur, inner) {
  const out = [];
  out.push(...sweep('Head', t => { const a = lerp(0, 180, t) * D; return [-4.85 * Math.cos(a), 29.4 + 3.35 * Math.sin(a), 0.4]; }, () => 0.28, shade(fur, 0.6), { nu: 6, nv: 16, flat: 1.8 }));
  for (const s of [-1, 1]) {
    out.push(...blob('Head', [s * 3.2, 33.6, 0.4], [1.75, 1.75, 0.75], [0, 0, 1], (u, v, p, n) => mix(shade(fur, 0.85), fur, 0.6 + 0.4 * hash(Math.round(u * 14), Math.round(v * 9), 2)), { nu: 14, nv: 8, spec: 0.05 }));
    out.push(...blob('Head', [s * 3.2, 33.5, -0.2], [1.05, 1.05, 0.3], [0, 0, 1], inner, { nu: 12, nv: 5, spec: 0.1 }));
  }
  return out;
}
// Sombrero de mago: ala ancha ondulada, cono torcido con arrugas, cinta con hebilla dorada, estrellas y luna.
function wizard(body, band, deco) {
  const out = [];
  out.push(...surf('Head', 40, 4, (u, v) => { const a = u * 360, r = lerp(sq(a, 4.85, 12), 7.6, v), y = 31.9 + 0.35 * v - 0.5 * v * v + 0.18 * Math.sin(a * D * 5) * v; return [r * Math.cos(a * D), y, r * Math.sin(a * D)]; },
    (u, v, p, n) => lc(v > 0.88 ? shade(body, 0.75) : body, n, 0.2), { wrap: true, center: () => [0, 29, 0] }));
  const ax = t => [2.2 * t * t * t, 32.1 + 9.6 * t - 1.4 * t * t * t, 1.8 * t * t + 1.8 * Math.pow(t, 4)];
  out.push(...surf('Head', 32, 14, (u, v) => { const c = ax(v), a = u * 360, wr = 1 + 0.05 * Math.sin(v * 22) * (1 - v), r = (v < 0.02 ? sq(a, 4.8, 12) : lerp(4.7, 0.12, Math.pow(v, 0.85))) * wr; return [c[0] + r * Math.cos(a * D), c[1], c[2] + r * Math.sin(a * D)]; },
    (u, v, p, n) => { const st = deco && hash(Math.round(u * 18), Math.round(v * 14), 9) > 0.93; return lc(st ? deco : (v > 0.04 && v < 0.13 ? band : body), n, 0.2); }, { wrap: true, center: (u, v) => ax(v) }));
  out.push(...blob('Head', [0, 32.85, -4.9], [0.85, 0.75, 0.16], [0, 0, -1], '#e8b930', { nu: 10, nv: 4, spec: 1 }), ...blob('Head', [0, 32.85, -5.0], [0.45, 0.35, 0.1], [0, 0, -1], band, { nu: 8, nv: 3 }));
  // luna
  out.push(...surf('Head', 10, 1, (u, v) => { const a = lerp(-70, 200, u) * D, r = lerp(0.55, 0.95, v); return [1.6 + r * Math.cos(a) * 0.9, 35.6 + r * Math.sin(a), -3.2]; }, () => '#fff1a8', {}));
  return out;
}
// Aureola: aro que brilla y flota (la oscura lleva pinchos).
function halo2(dark) {
  const out = [];
  const A = dark ? '#d9b8ff' : '#fff6c8', B = dark ? '#7a2cff' : '#f7b928';
  out.push(...torus('Head', [0, 37.6, 0], 3.7, 0.62, (u, v, p, n) => mix(B, A, 0.5 + 0.5 * n[1]), { nu: 40, nv: 8, spec: 0.9, extra: { b: 0.8 } }));
  out.push(...torus('Head', [0, 37.6, 0], 3.7, 0.85, (u, v) => mix(B, '#ffffff', dark ? 0.1 : 0.4), { nu: 32, nv: 4, extra: { b: 0.8 } }).map(q => ({ ...q, pc: q.pc.map(c => mix(c, dark ? '#b07cff' : '#fff6cf', 0.6)) })).filter((q, i) => i % 2 === 0));
  if (false) for (let k = 0; k < 10; k++) { const a = k / 10 * 2 * Math.PI; out.push(...sweep('Head', t => [Math.cos(a) * (3.9 + 0.2 * t), 37.6 + 1.5 * t, Math.sin(a) * (3.9 + 0.2 * t)], t => 0.28 * (1 - t) + 0.02, '#1a0b26', { nu: 5, nv: 3, spec: 0.6, extra: { b: 0.8 } })); }
  return out;
}
// Gorro de Papa Noel: cono blando que cae hacia atras y a un lado, ribete de piel esponjosa y pompon.
function santaHat2(lo) {
  const K = lo ? 0.6 : 1, N = n => Math.max(4, Math.round(n * K));
  const out = [], RED = '#d01a22', RED2 = '#8f0e14', FUR = '#f8fafe';
  const ax = t => [3.0 * t * t * t + 0.3 * t, 31.9 + 7.8 * t - 3.4 * t * t * t, 0.4 + 2.6 * t * t];
  out.push(...surf('Head', N(32), N(14), (u, v) => { const c = ax(v), a = u * 360, r = (v < 0.02 ? sq(a, 4.55, 10) : lerp(4.45, 0.45, Math.pow(v, 0.8))) * (1 + 0.04 * Math.sin(v * 18)); return [c[0] + r * Math.cos(a * D), c[1] + 0.25 * Math.sin(a * D) * v, c[2] + r * Math.sin(a * D)]; },
    (u, v, p, n) => lc(mix(RED2, RED, 0.45 + 0.55 * Math.max(0, n[1] * 0.5 + 0.5)), n, 0.25), { wrap: true, center: (u, v) => ax(v) }));
  out.push(...surf('Head', N(48), N(8), (u, v) => { const a = u * 360, b = v * 2 * Math.PI, f = 1 + 0.12 * Math.sin(a * D * 13 + b * 3) * Math.sin(b * 2), R = sq(a, 4.65, 10) + 0.62 * Math.cos(b) * f; return [R * Math.cos(a * D), 31.9 + 0.75 * Math.sin(b) * f, R * Math.sin(a * D)]; },
    (u, v, p, n) => lc(mix(FUR, '#d5dce8', hash(Math.round(u * 48), Math.round(v * 8), 5) * 0.55), n, 0.05), { wrap: true, center: u => [sq(u * 360, 4.65, 10) * Math.cos(u * 2 * Math.PI), 31.9, sq(u * 360, 4.65, 10) * Math.sin(u * 2 * Math.PI)] }));
  const tip = ax(1);
  out.push(...surf('Head', N(14), N(10), (u, v) => { const a = u * 2 * Math.PI, b = v * Math.PI, f = 1 + 0.15 * Math.sin(a * 6 + b * 4) * Math.sin(b * 5); return [tip[0] + 0.3 + 1.25 * f * Math.sin(b) * Math.cos(a), tip[1] - 0.6 + 1.25 * f * Math.cos(b), tip[2] + 0.3 + 1.25 * f * Math.sin(b) * Math.sin(a)]; },
    (u, v, p, n) => lc(mix(FUR, '#d5dce8', hash(Math.round(u * 14), Math.round(v * 10), 6) * 0.5), n, 0.05), { wrap: true, center: () => [tip[0] + 0.3, tip[1] - 0.6, tip[2] + 0.3] }));
  return out;
}
// Gorro de Papa Noel estilo tienda (voxeles finos con textura): ribete de piel grueso alrededor de la cabeza, copa roja baja que cae
// hacia atras y pompon cuadrado inclinado colgando detras. Cada pixel lleva un tono distinto, como los cosmeticos de Lunar.
function santaVoxel() {
  const REDS = ['#8f0a1c', '#a90d22', '#c01226', '#d4192b', '#e42734', '#ef3a44'];
  const FURS = ['#b9c6d8', '#ccd6e4', '#dee5ef', '#edf2f8', '#f8fbfe', '#ffffff'];
  const pick = (pal, t, x, y, z) => pal[Math.max(0, Math.min(pal.length - 1, Math.round(t * (pal.length - 1) + (hash(Math.round(x * 2), Math.round(y * 2), Math.round(z * 2)) - 0.5) * 2.2)))];
  const se = (x, z, r, p) => Math.pow(Math.abs(x / r), p) + Math.pow(Math.abs(z / r), p);
  const band = (x, y, z) => { if (y < 30.2 || y > 33.0) return false; const e = Math.min(y - 30.2, 33.0 - y), r = 5.15 - (e < 0.5 ? (0.5 - e) * 0.6 : 0); return se(x, z, r, 8) <= 1 && se(x, z, 4.45, 8) > 1; };
  const top = (x, y, z) => {
    if (y < 32.7 || y > 36.6) return false;
    const h = (y - 32.7) / 3.9, cz = 1.7 * h * h + 0.3, r = 4.85 - 1.05 * h * h - 0.2 * h;
    return se(x, z - cz, r, 3.2) <= 1 && (y < 35.9 || se(x, z - cz, r - 0.8, 3) <= 1);
  };
  // la punta cae por detras
  const flopC = t => [0.6 * t, 35.6 - 3.6 * t * t, 3.6 + 2.6 * t - 0.5 * t * t], flopR = t => 2.1 - 0.95 * t;
  const flop = (x, y, z) => { for (let q = 0; q <= 12; q++) { const t = q / 12, c = flopC(t); if (Math.hypot(x - c[0], y - c[1], z - c[2]) < flopR(t)) return true; } return false; };
  const red = (x, y, z) => top(x, y, z) || flop(x, y, z);
  const inner = (f, x, y, z, d) => f(x + d, y, z) && f(x - d, y, z) && f(x, y + d, z) && f(x, y - d, z) && f(x, y, z + d) && f(x, y, z - d);
  const out = sculpt('Head', [-5.5, 30.0, -5.5, 6.0, 38.0, 8.0], 0.5, (x, y, z) => {
    if (band(x, y, z)) { if (inner(band, x, y, z, 0.5)) return null; const t = 0.55 + 0.45 * clamp01((y - 30.2) / 2.8) - (Math.abs(x) > 4.7 || Math.abs(z) > 4.7 ? 0.1 : 0); return pick(FURS, t, x, y, z); }
    if (red(x, y, z)) { if (inner(red, x, y, z, 0.5)) return null; const t = 0.35 + 0.5 * clamp01((y - 32.7) / 3.9) - 0.25 * clamp01((z - 3) / 4); return pick(REDS, t, x, y, z); }
    return null;
  });
  // pompon: cubo inclinado con textura de piel, colgando detras
  const C = flopC(1), pc = [C[0] + 0.2, C[1] - 1.6, C[2] + 0.4], hs = 1.35;
  const rx = 28 * D, rz = 22 * D;
  const rot = v => { let [x, y, z] = v; [y, z] = [y * Math.cos(rx) - z * Math.sin(rx), y * Math.sin(rx) + z * Math.cos(rx)]; [x, y] = [x * Math.cos(rz) - y * Math.sin(rz), x * Math.sin(rz) + y * Math.cos(rz)]; return [pc[0] + x, pc[1] + y, pc[2] + z]; };
  const faces = [[[1, 0, 0], [0, 1, 0], [0, 0, 1]], [[-1, 0, 0], [0, 0, 1], [0, 1, 0]], [[0, 1, 0], [0, 0, 1], [1, 0, 0]], [[0, -1, 0], [1, 0, 0], [0, 0, 1]], [[0, 0, 1], [1, 0, 0], [0, 1, 0]], [[0, 0, -1], [0, 1, 0], [1, 0, 0]]];
  faces.forEach(([n, a, b], fi) => {
    const N = 4;
    for (let i = 0; i < N; i++) for (let j = 0; j < N; j++) {
      const P = (u, v) => rot([0, 1, 2].map(k => hs * (n[k] + a[k] * (u * 2 - 1) + b[k] * (v * 2 - 1))));
      const u0 = i / N, u1 = (i + 1) / N, v0 = j / N, v1 = (j + 1) / N;
      const rn = rot(n).map((x, k) => x - pc[k]), lit = 0.6 + 0.4 * Math.max(0, rn[1] * 0.8 - rn[2] * 0.2 + rn[0] * 0.3);
      const c = shade(FURS[Math.min(5, Math.round(hash(i + fi * 7, j, 3) * 3 + 2))], lit);
      out.push(quadOf('Head', [P(u0, v0), P(u1, v0), P(u1, v1), P(u0, v1)], [c, c, c, c]));
    }
  });
  return out;
}

// Casco de osito navideno: la cabeza queda dentro de una cabeza de oso redonda (hocico, nariz, ojos con brillo, mejillas, orejas),
// mono rojo en el cuello, ribete de pelo blanco y gorro de Papa Noel pequeno.
function bearHelmet() {
  const out = [], FUR = '#b97c45', FUR2 = '#7e4d24', LIGHT = '#f0d2a8';
  const C = [0, 28.1, -0.1], h = 5.0, pw = 6;
  const se = (x, p) => Math.sign(x) * Math.pow(Math.abs(x), 2 / p);
  out.push(...surf('Head', 24, 14, (u, v) => { const a = u * 2 * Math.PI, b = v * Math.PI; return [C[0] + h * se(Math.sin(b) * Math.cos(a), pw), C[1] + h * 0.98 * se(Math.cos(b), pw), C[2] + h * se(Math.sin(b) * Math.sin(a), pw)]; },
    (u, v, p, n) => lc(mix(FUR2, FUR, 0.55 + 0.45 * hash(Math.round(u * 24), Math.round(v * 14), 3) * 0.4 + 0.3 * Math.max(0, n[1])), n, 0.08), { wrap: true, center: () => C }));
  out.push(...blob('Head', [0, 26.6, -5.0], [2.55, 1.85, 1.25], [0, 0, -1], LIGHT, { nu: 16, nv: 8, spec: 0.1 }));
  out.push(...blob('Head', [0, 27.7, -6.15], [1.0, 0.65, 0.55], [0, 0, -1], '#2a170d', { nu: 12, nv: 6, spec: 0.7 }));
  out.push(...sweep('Head', t => [Math.sin((t - 0.5) * Math.PI) * 0.95, 26.25 - 0.35 * Math.cos((t - 0.5) * Math.PI * 2) * 0.5, -6.12 + 0.2 * Math.abs(t - 0.5)], () => 0.11, '#2a170d', { nu: 5, nv: 8 }));
  out.push(...sweep('Head', t => [0, lerp(27.15, 26.25, t), -6.2], () => 0.1, '#2a170d', { nu: 5, nv: 2 }));
  for (const s of [-1, 1]) {
    out.push(...blob('Head', [s * 2.05, 29.25, -4.92], [0.72, 0.82, 0.38], [0, 0, -1], '#0e0c0d', { nu: 12, nv: 6, spec: 0.9 }));
    out.push(...ball('Head', [s * 2.05 + 0.28, 29.6, -5.25], [0.22, 0.22, 0.12], '#ffffff', { nu: 6, nv: 4 }));
    out.push(...blob('Head', [s * 3.45, 27.15, -4.4], [0.85, 0.55, 0.3], [s * 0.4, 0, -1], '#f19aa0', { nu: 10, nv: 4 }));
    out.push(...blob('Head', [s * 4.15, 32.75, -0.4], [1.75, 1.75, 0.85], [0, 0, -1], FUR, { nu: 14, nv: 8, spec: 0.05 }));
    out.push(...blob('Head', [s * 4.15, 32.7, -1.05], [1.05, 1.05, 0.35], [0, 0, -1], LIGHT, { nu: 12, nv: 5 }));
  }
  // mono rojo y ribete blanco
  for (const s of [-1, 1]) out.push(...blob('Head', [s * 1.45, 23.6, -5.0], [1.35, 0.92, 0.5], [s, 0.15, -0.6], '#cf2230', { nu: 12, nv: 6, spec: 0.35 }));
  out.push(...blob('Head', [0, 23.6, -5.35], [0.6, 0.62, 0.45], [0, 0, -1], '#a8141e', { nu: 10, nv: 5, spec: 0.3 }));
  out.push(...surf('Head', 32, 5, (u, v) => { const a = u * 360, b = v * 2 * Math.PI, f = 1 + 0.14 * Math.sin(a * D * 11 + b * 3), R = sq(a, 4.95, 6) + 0.55 * Math.cos(b) * f; return [R * Math.cos(a * D), 23.3 + 0.6 * Math.sin(b) * f, R * Math.sin(a * D)]; },
    (u, v, p, n) => lc(mix('#f8fafe', '#d6dde9', hash(Math.round(u * 40), Math.round(v * 6), 2) * 0.5), n, 0.05), { wrap: true, center: u => [sq(u * 360, 4.95, 6) * Math.cos(u * 2 * Math.PI), 23.3, sq(u * 360, 4.95, 6) * Math.sin(u * 2 * Math.PI)] }));
  // gorrito de Papa Noel encima, entre las orejas
  out.push(...santaHat2(true).map(q => { const v = q.poly.slice(); for (let i = 0; i < 4; i++) { v[i * 3] *= 0.72; v[i * 3 + 1] = 32.6 + (v[i * 3 + 1] - 31.9) * 0.8; v[i * 3 + 2] = v[i * 3 + 2] * 0.72 + 0.5; } return { ...q, poly: v }; }));
  return out;
}

// ======================= MASCOTAS: DRAGONCITOS =======================
// Dragoncito que flota junto al hombro: cuerpo con barriga a placas, cuello, cabeza con hocico, ojos grandes con brillo, cuernos curvos,
// puas en el lomo, cola larga con punta de flecha, patitas con garras y alas de murcielago.
function babyDragon(P) {
  const out = [], C = [10.4, 26.6, 0.4], o = { extra: { b: 1.2 } };
  const Ob = (x) => ({ ...o, ...x });
  out.push(...blob('Body', C, [2.2, 2.0, 2.8], [0, 0.25, 1], (u, v, p, n) => mix(P.dark, P.main, 0.5 + 0.5 * Math.max(0, n[1])), Ob({ nu: 12, nv: 8, spec: 0.35 })));
  out.push(...blob('Body', [C[0], C[1] - 0.6, C[2] - 1.5], [1.6, 1.5, 1.4], [0, 0.4, -1], (u, v, p) => (Math.round(p[1] * 2.2) % 2 ? P.belly : shade(P.belly, 0.88)), Ob({ nu: 12, nv: 8, spec: 0.2 })));
  // cuello y cabeza
  out.push(...sweep('Body', t => [C[0], C[1] + 0.8 + 2.2 * t, C[2] - 1.4 - 1.2 * t], t => lerp(1.25, 0.95, t), P.main, Ob({ nu: 10, nv: 4, spec: 0.3 })));
  const Hh = [C[0], C[1] + 3.6, C[2] - 2.9];
  out.push(...blob('Body', Hh, [1.65, 1.45, 1.7], [0, 0, -1], (u, v, p, n) => mix(P.dark, P.main, 0.55 + 0.45 * Math.max(0, n[1])), Ob({ nu: 12, nv: 7, spec: 0.35 })));
  out.push(...blob('Body', [Hh[0], Hh[1] - 0.45, Hh[2] - 1.65], [1.05, 0.75, 1.15], [0, -0.15, -1], P.main, Ob({ nu: 12, nv: 7, spec: 0.3 })));
  out.push(...blob('Body', [Hh[0], Hh[1] - 0.85, Hh[2] - 1.55], [0.85, 0.32, 0.95], [0, 0, -1], P.belly, Ob({ nu: 10, nv: 4 })));
  for (const s of [-1, 1]) {
    out.push(...ball('Body', [Hh[0] + s * 0.4, Hh[1] - 0.15, Hh[2] - 2.72], [0.12, 0.1, 0.08], '#101010', Ob({ nu: 5, nv: 3 })));
    out.push(...blob('Body', [Hh[0] + s * 0.82, Hh[1] + 0.35, Hh[2] - 1.15], [0.55, 0.62, 0.32], [s * 0.35, 0.1, -1], '#ffffff', Ob({ nu: 10, nv: 6, spec: 0.5 })));
    out.push(...blob('Body', [Hh[0] + s * 0.9, Hh[1] + 0.3, Hh[2] - 1.38], [0.36, 0.44, 0.14], [s * 0.35, 0.1, -1], P.eye, Ob({ nu: 8, nv: 4, spec: 0.8 })));
    out.push(...ball('Body', [Hh[0] + s * 0.98, Hh[1] + 0.48, Hh[2] - 1.5], [0.11, 0.11, 0.05], '#ffffff', Ob({ nu: 4, nv: 3 })));
    // cuernos curvos hacia atras
    out.push(...sweep('Body', t => [Hh[0] + s * (0.75 + 0.35 * t), Hh[1] + 1.0 + 1.3 * t - 0.2 * t * t, Hh[2] + 0.2 + 1.5 * t * t], t => 0.34 * (1 - t) + 0.03, (u, v) => mix(P.horn, '#ffffff', v * 0.3), Ob({ nu: 6, nv: 6, spec: 0.5 })));
    // aleta de oreja
    out.push(...surf('Body', 2, 3, (u, v) => [Hh[0] + s * (1.45 + 0.7 * v), Hh[1] + 0.4 + 0.3 * v + (u - 0.5) * (1 - v) * 0.9, Hh[2] + 0.4 + 0.5 * v], () => P.wing, o));
    // patitas con garras
    for (const fz of [-1.2, 1.4]) {
      const top = [C[0] + s * 1.3, C[1] - 1.0, C[2] + fz], foot = [C[0] + s * 1.45, C[1] - 2.5, C[2] + fz - 0.3];
      out.push(...sweep('Body', t => lerp3(top, foot, t), t => lerp(0.62, 0.45, t), P.main, Ob({ nu: 8, nv: 2, spec: 0.3 })));
      out.push(...blob('Body', [foot[0], foot[1] - 0.15, foot[2] - 0.2], [0.55, 0.3, 0.7], [0, 0, -1], P.main, Ob({ nu: 8, nv: 4 })));
      for (const cx of [-0.25, 0.25]) out.push(...ball('Body', [foot[0] + cx, foot[1] - 0.25, foot[2] - 0.82], [0.1, 0.1, 0.14], P.horn, Ob({ nu: 4, nv: 2 })));
    }
    // alas
    const root = [C[0] + s * 1.2, C[1] + 1.4, C[2] + 0.4];
    const tipA = [C[0] + s * 4.6, C[1] + 4.4, C[2] + 1.5], tipB = [C[0] + s * 5.6, C[1] + 1.2, C[2] + 2.2], tipC = [C[0] + s * 3.6, C[1] - 0.9, C[2] + 2.0];
    out.push(...sweep('Body', t => lerp3(root, tipA, t), t => 0.2 * (1 - t) + 0.05, P.dark, Ob({ nu: 5, nv: 3 })));
    for (const [A, B] of [[tipA, tipB], [tipB, tipC]]) out.push(...surf('Body', 5, 3, (u, v) => { const e = lerp3(A, B, u), w = lerp3(root, e, v); const sc = 0.18 * Math.sin(Math.PI * u) * v; return [lerp(w[0], root[0], sc), lerp(w[1], root[1], sc), w[2]]; },
      (u, v, p, n) => lc(mix(P.dark, P.wing, 0.3 + 0.7 * v), n, 0.15), o));
  }
  // puas del lomo y cola
  const tail = t => [C[0] + 0.6 * Math.sin(t * Math.PI * 1.4), C[1] - 0.8 - 1.0 * t + 0.9 * Math.sin(t * Math.PI), C[2] + 2.4 + 4.4 * t];
  out.push(...sweep('Body', tail, t => 1.15 * Math.pow(1 - t, 0.9) + 0.1, (u, v, p, n) => mix(P.dark, P.main, 0.5 + 0.5 * Math.max(0, n[1])), Ob({ nu: 8, nv: 8, spec: 0.3 })));
  const te = tail(1), tq = tail(0.95);
  out.push(...surf('Body', 2, 2, (u, v) => { const w = (1 - v) * 0.85 * (u - 0.5) * 2; return [te[0] + w, te[1] + 0.05, te[2] + v * 1.2]; }, () => P.dark, o));
  for (let k = 0; k < 7; k++) {
    const t = k / 7, p = k < 3 ? [C[0], Hh[1] + 0.9 - k * 1.1, Hh[2] + 0.6 + k * 1.0] : (q => [q[0], q[1] + 1.1 * (1 - (k - 3) / 4) + 0.2, q[2]])(tail((k - 3) / 4.2));
    out.push(...sweep('Body', tt => [p[0], p[1] + 0.75 * tt * (1 - k * 0.05), p[2] + 0.25 * tt], tt => 0.3 * (1 - tt) + 0.02, P.horn, Ob({ nu: 5, nv: 2 })));
  }
  return out;
}
const DRAGON_PET = {
  'mascota-dragon': { main: '#36b866', dark: '#17693a', belly: '#f2d98c', horn: '#f3ead2', wing: '#7fe0a2', eye: '#2a1a08' },
  'mascota-dragon-azul': { main: '#3a7ee8', dark: '#173f8a', belly: '#c7e6ff', horn: '#eef4ff', wing: '#8fc4ff', eye: '#1a0a2a' }
};

// id -> malla nueva
function build() {
  const pair = f => [...f(1), ...f(-1)];
  const out = {
    'corona-rubi': crown({ metal: '#f2c14e', metalDark: '#a8741a', gem: '#d0162a', gem2: '#2b6ae0', velvet: '#9c1020' }),
    'corona-esmeralda': crown({ metal: '#f2c14e', metalDark: '#a8741a', gem: '#11a65a', gem2: '#d0162a', velvet: '#0d5a32' }),
    'corona-plata': crown({ metal: '#eef1f7', metalDark: '#8e97a8', gem: '#2b6ae0', gem2: '#d0162a', velvet: '#1d2a6e' }),
    'samurai': samurai(),
    'reno': antlers(),
    'santa-beard': santaBeard(),
    'gorra-roja': cap('#d32a2a', '#b31d1d'),
    'gorra-azul': cap('#2d63d8', '#1f4bb0'),
    'gorro-lana': beanie('#3b82f6', '#ffffff', '#ffffff'),
    'auriculares': headphones('#1c1d22', '#3a3b44', '#22d3ee', false),
    'orejas-gato-rosa': headphones('#ff8ac2', '#ffd1e8', '#ff4fa3', true),
    'orejas-oso': bearEars('#8a5a30', '#e7b08e'),
    'sombrero-mago': wizard('#4b2a8a', '#e8b930', '#ffe27a'),
    'halo': halo2(false),
    'halo-oscuro': halo2(true),
    'gorro-santa': santaVoxel(),
    'gafas-sol': sunglasses(),
    'parche': eyePatch()
  };
  for (const [id, pal] of Object.entries(WING_PAL)) out[id] = pair(s => featherWing(s, pal, 0.92));
  for (const [id, pal] of Object.entries(DRAGON_WING)) out[id] = pair(s => dragonWing(s, pal));
  for (const [id, pal] of Object.entries(DRAGON_PET)) out[id] = babyDragon(pal);
  return out;
}

module.exports = { sweep, blob, torus, shell, sq, fitSquare, crown, samurai, antlers, santaBeard, featherWing, dragonWing, babyDragon, build };
