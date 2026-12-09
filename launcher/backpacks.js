// Mochila, saco de regalos y mochila de astronauta: modelos voxel con correas, bolsillos y textura de pixeles (como los de la tienda).
'use strict';
const cube = (from, to, color) => ({ part: 'Body', from, to, color });
const sh = (h, k) => '#' + [1, 3, 5].map(i => Math.max(0, Math.min(255, Math.round(parseInt(h.slice(i, i + 2), 16) * k))).toString(16).padStart(2, '0')).join('');
// Ruido fijo por posicion: cada "pixel" de la cara trasera tiene un tono un poco distinto.
const hash = (x, y, s) => { const v = Math.sin(x * 127.1 + y * 311.7 + s * 74.7) * 43758.5453; return v - Math.floor(v); };
function texture(x0, x1, y0, y1, z, col, seed, n = 7, m = 9, amp = 0.09) {
  const out = [], dx = (x1 - x0) / n, dy = (y1 - y0) / m;
  for (let i = 0; i < n; i++) for (let j = 0; j < m; j++) {
    const k = 1 + (hash(i, j, seed) - 0.5) * 2 * amp - (j === 0 ? 0.06 : 0) + (j === m - 1 ? 0.04 : 0);
    out.push(cube([x0 + i * dx, y0 + j * dy, z], [x0 + (i + 1) * dx, y0 + (j + 1) * dy, z + 0.03], sh(col, k)));
  }
  return out;
}
function straps(col) {
  const o = [];
  for (const s of [-1, 1]) {
    const a = s * 1.5, b = s * 2.7, lo = Math.min(a, b), hi = Math.max(a, b);
    o.push(cube([lo, 21.6, 2.0], [hi, 24.3, 2.55], col));          // de la mochila al hombro
    o.push(cube([lo, 24.0, -2.3], [hi, 24.35, 2.55], col));        // por encima del hombro
    o.push(cube([lo, 18.2, -2.35], [hi, 24.35, -2.02], col));      // baja por el pecho
    o.push(cube([lo + 0.25, 18.8, -2.4], [hi - 0.25, 19.3, -2.3], sh(col, 1.35))); // hebilla
  }
  return o;
}
function body(C, seed, { w = 3.6, y0 = 13, y1 = 22.4, d = 4.4 } = {}) {
  const D = sh(C, 0.72), L = sh(C, 1.15);
  return [
    cube([-w, y0, 2.0], [w, y1, d], C),
    cube([-w + 0.4, y1, 2.2], [w - 0.4, y1 + 0.6, d - 0.25], sh(C, 0.95)),          // tapa redondeada
    cube([-w + 0.3, y0 - 0.4, 2.2], [w - 0.3, y0, d - 0.2], D),                     // base
    cube([-w - 0.05, y0 + 0.3, d - 0.35], [-w + 0.25, y1 - 0.2, d + 0.02], D),       // biseles laterales
    cube([w - 0.25, y0 + 0.3, d - 0.35], [w + 0.05, y1 - 0.2, d + 0.02], D),
    ...texture(-w + 0.25, w - 0.25, y0 + 0.2, y1 - 0.2, d, C, seed),
    cube([-w - 0.55, y0 + 1, 2.5], [-w, y0 + 5.5, d - 0.4], D), cube([-w - 0.6, y0 + 4.9, 2.45], [-w, y0 + 5.5, d - 0.35], L), // bolsillos laterales
    cube([w, y0 + 1, 2.5], [w + 0.55, y0 + 5.5, d - 0.4], D), cube([w, y0 + 4.9, 2.45], [w + 0.6, y0 + 5.5, d - 0.35], L),
    cube([-0.8, y1 + 0.5, 2.9], [0.8, y1 + 1.0, 3.5], D),                           // asa
    ...straps(D)
  ];
}
function mochila() {
  const C = '#1f5fd8', D = sh(C, 0.72), L = sh(C, 1.18);
  return [
    ...body(C, 1),
    cube([-3.55, 19.3, 4.4], [3.55, 22.6, 4.95], L), ...texture(-3.3, 3.3, 19.6, 22.4, 4.95, L, 2, 7, 3, 0.07),  // solapa
    cube([-3.6, 19.1, 4.4], [3.6, 19.5, 5.0], D),
    cube([-0.55, 19.9, 4.95], [0.55, 21.0, 5.15], '#e8a92a'), cube([-0.35, 20.1, 5.15], [0.35, 20.8, 5.2], '#ffd56a'), // hebilla
    cube([-2.5, 13.6, 4.4], [2.5, 17.8, 5.4], sh(C, 0.92)), ...texture(-2.3, 2.3, 13.8, 17.4, 5.4, sh(C, 0.92), 3, 5, 4, 0.07), // bolsillo
    cube([-2.6, 17.4, 4.4], [2.6, 17.85, 5.45], L)
  ];
}
function saco() {
  const C = '#c01e1e';
  return [
    ...body(C, 4),
    cube([-3.1, 22.4, 2.1], [3.1, 23.2, 4.5], '#f2c21b'), cube([-3.0, 23.2, 2.2], [3.0, 23.35, 4.4], '#ffdb4d'),   // banda dorada
    cube([1.0, 19.2, 4.43], [2.8, 21.0, 4.6], '#22b8e8'), cube([1.15, 20.6, 4.6], [2.65, 20.85, 4.63], '#7fdcfa'),  // parches
    cube([-2.8, 16.6, 4.43], [-1.0, 18.4, 4.6], '#1fae4f'), cube([-2.65, 18.0, 4.6], [-1.15, 18.25, 4.63], '#6fe08f'),
    cube([-0.2, 14.2, 4.43], [1.6, 16.0, 4.6], '#f06ab4'), cube([-0.05, 15.6, 4.6], [1.45, 15.85, 4.63], '#ffa8d8')
  ];
}
function astronauta() {
  const W = '#e7e8ec', G = '#8d929c', K = '#3d4149';
  return [
    ...body(W, 7, { w: 3.2, y0: 13.2, y1: 22.6, d: 4.6 }).map(q => (q.color === sh(W, 0.72) && q.from[1] > 18 && q.from[2] < -1 ? { ...q, color: K } : q)),
    cube([-2.5, 15.0, 4.63], [2.5, 20.6, 4.73], '#cfd2d8'), cube([-2.5, 15.0, 4.63], [2.5, 15.25, 4.75], G), cube([-2.5, 20.35, 4.63], [2.5, 20.6, 4.75], '#f6f7f9'), // panel
    cube([-1.9, 18.4, 4.73], [-0.8, 19.5, 4.88], '#d8262c'), cube([-1.75, 19.15, 4.88], [-1.4, 19.4, 4.9], '#ff8a8a'),       // ojos
    cube([0.8, 18.4, 4.73], [1.9, 19.5, 4.88], '#2a6fe0'), cube([0.95, 19.15, 4.88], [1.3, 19.4, 4.9], '#9cc4ff'),
    cube([-1.9, 16.0, 4.73], [1.9, 16.9, 4.85], '#24272d'),                                                                   // boca
    cube([-3.85, 15.2, 2.6], [-3.2, 19.4, 4.0], K), cube([-3.9, 16.4, 2.8], [-3.2, 16.8, 3.8], '#5c616b'), cube([-3.9, 17.8, 2.8], [-3.2, 18.2, 3.8], '#5c616b'), // modulo lateral
    cube([3.2, 15.6, 2.8], [3.6, 18.6, 3.9], G),
    cube([-2.5, 11.0, 2.7], [-0.7, 13.2, 4.2], '#f2b81b'), cube([-2.5, 11.0, 2.7], [-0.7, 11.5, 4.2], '#c98e0c'),              // propulsores
    cube([0.7, 11.0, 2.7], [2.5, 13.2, 4.2], '#f2b81b'), cube([0.7, 11.0, 2.7], [2.5, 11.5, 4.2], '#c98e0c'),
    ...[cube([2.15, 23.1, 4.0], [2.5, 26.2, 4.35], '#9aa0aa'), cube([1.95, 26.2, 3.8], [2.7, 26.95, 4.55], '#e3262c'), cube([2.05, 26.65, 4.4], [2.35, 26.9, 4.58], '#ff8080')].map(q => ({ ...q, keep: 1 })) // antena
  ];
}
// Mas gordas: 1 px mas de grosor hacia atras y un poco mas anchas (las correas no cambian).
function fat(list, dz = 1.1, sx = 1.1) {
  return list.map(q => {
    let [fx, fy, fz] = q.from, [tx, ty, tz] = q.to;
    if (q.keep) { const { keep, ...r } = q; return { ...r, from: [fx * sx, fy, fz], to: [tx * sx, ty, tz] }; }
    if (fz >= 4.3) { fz += dz; tz += dz; } else if (tz >= 3.8) tz += dz;
    if (fz > 0) { fx *= sx; tx *= sx; }
    return { ...q, from: [fx, fy, fz], to: [tx, ty, tz] };
  });
}
module.exports = { build: () => ({ 'mochila': fat(mochila()), 'saco-regalos': fat(saco()), 'mochila-astronauta': fat(astronauta()) }) };
