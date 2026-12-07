// Esculpido de alta resolucion: se evalua una forma (funcion de x,y,z -> color) sobre una rejilla fina de voxeles
// y se fusionan los voxeles contiguos del mismo color en cajas grandes. Ademas cada caja guarda que caras quedan
// tapadas por vecinas ("m"), asi el juego no las dibuja. Resultado: modelos detallados que cuestan pocos vertices.
'use strict';

const rgb = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
const toHex = c => '#' + c.map(v => Math.max(0, Math.min(255, Math.round(v))).toString(16).padStart(2, '0')).join('');
const mix = (a, b, t) => { const A = rgb(a), B = rgb(b); return toHex(A.map((v, i) => v + (B[i] - v) * t)); };
const shade = (h, f) => toHex(rgb(h).map(v => v * f));
// Ruido determinista (no cambia entre ejecuciones): mismo modelo para todos los jugadores.
const hash = (a, b = 0, c = 0) => { let h = (a * 374761393 + b * 668265263 + c * 2147483647) | 0; h = (h ^ (h >>> 13)) * 1274126177 | 0; h ^= h >>> 16; return (h >>> 0) / 4294967296; };
const noise = (x, y, z, s = 1) => hash(Math.floor(x / s), Math.floor(y / s), Math.floor(z / s));
// Elige un tono de una paleta (de oscuro a claro) segun t en 0..1.
const ramp = (pal, t) => pal[Math.max(0, Math.min(pal.length - 1, Math.floor(t * pal.length)))];
// Fuente de luz: arriba, a la izquierda y de frente.
const LIGHT = (() => { const l = [-0.45, 0.8, -0.4], n = Math.hypot(...l); return l.map(v => v / n); })();
const lit = n => { const d = Math.hypot(...n) || 1; return Math.max(0, Math.min(1, 0.5 + 0.5 * (n[0] * LIGHT[0] + n[1] * LIGHT[1] + n[2] * LIGHT[2]) / d)); };

/**
 * box: [x0,y0,z0,x1,y1,z1] zona a muestrear; res: tamano de voxel (numero o [rx,ry,rz]);
 * fn(x,y,z,i,j,k) -> '#rrggbb' o null. opts: { bob, spin }.
 */
function sculpt(part, box, res, fn, opts = {}) {
  const [x0, y0, z0, x1, y1, z1] = box;
  const r = Array.isArray(res) ? res : [res, res, res];
  const nx = Math.max(1, Math.round((x1 - x0) / r[0])), ny = Math.max(1, Math.round((y1 - y0) / r[1])), nz = Math.max(1, Math.round((z1 - z0) / r[2]));
  const dx = (x1 - x0) / nx, dy = (y1 - y0) / ny, dz = (z1 - z0) / nz;
  const g = new Array(nx * ny * nz).fill(null);
  const id = (i, j, k) => (k * ny + j) * nx + i;
  for (let k = 0; k < nz; k++) for (let j = 0; j < ny; j++) for (let i = 0; i < nx; i++) g[id(i, j, k)] = fn(x0 + (i + 0.5) * dx, y0 + (j + 0.5) * dy, z0 + (k + 0.5) * dz, i, j, k) || null;
  const used = new Uint8Array(g.length), out = [];
  const full = (a, b, c, d, e, f2) => { // todos los voxeles de la region existen
    if (a < 0 || c < 0 || e < 0 || b >= nx || d >= ny || f2 >= nz) return false;
    for (let k = e; k <= f2; k++) for (let j = c; j <= d; j++) for (let i = a; i <= b; i++) if (!g[id(i, j, k)]) return false;
    return true;
  };
  const same = (a, b, c, d, e, f2, col) => {
    for (let k = e; k <= f2; k++) for (let j = c; j <= d; j++) for (let i = a; i <= b; i++) if (g[id(i, j, k)] !== col || used[id(i, j, k)]) return false;
    return true;
  };
  for (let k = 0; k < nz; k++) for (let j = 0; j < ny; j++) for (let i = 0; i < nx; i++) {
    const col = g[id(i, j, k)];
    if (!col || used[id(i, j, k)]) continue;
    let a = i, b = j, c = k;
    while (a + 1 < nx && same(a + 1, a + 1, j, j, k, k, col)) a++;
    while (b + 1 < ny && same(i, a, b + 1, b + 1, k, k, col)) b++;
    while (c + 1 < nz && same(i, a, j, b, c + 1, c + 1, col)) c++;
    for (let kk = k; kk <= c; kk++) for (let jj = j; jj <= b; jj++) for (let ii = i; ii <= a; ii++) used[id(ii, jj, kk)] = 1;
    let m = 0;
    if (c + 1 < nz && full(i, a, j, b, c + 1, c + 1)) m |= 2;
    if (k - 1 >= 0 && full(i, a, j, b, k - 1, k - 1)) m |= 1;
    if (i - 1 >= 0 && full(i - 1, i - 1, j, b, k, c)) m |= 4;
    if (a + 1 < nx && full(a + 1, a + 1, j, b, k, c)) m |= 8;
    if (j - 1 >= 0 && full(i, a, j - 1, j - 1, k, c)) m |= 16;
    if (b + 1 < ny && full(i, a, b + 1, b + 1, k, c)) m |= 32;
    const q = { part, from: [x0 + i * dx, y0 + j * dy, z0 + k * dz], to: [x0 + (a + 1) * dx, y0 + (b + 1) * dy, z0 + (c + 1) * dz], color: col };
    if (m) q.m = m;
    if (opts.bob) q.bob = opts.bob;
    if (opts.spin) q.spin = opts.spin;
    out.push(q);
  }
  return out;
}

// ---- Formas para combinar: devuelven la "profundidad" (1 = centro, 0 = borde) o 0 si el punto esta fuera ----
const ell = (c, r) => (x, y, z) => { const d = Math.sqrt(((x - c[0]) / r[0]) ** 2 + ((y - c[1]) / r[1]) ** 2 + ((z - c[2]) / r[2]) ** 2); return d < 1 ? 1 - d : 0; };
const cap = (a, b, r0, r1 = r0) => (x, y, z) => { // capsula / cono truncado entre a y b
  const ab = [b[0] - a[0], b[1] - a[1], b[2] - a[2]], ap = [x - a[0], y - a[1], z - a[2]];
  const l2 = ab[0] ** 2 + ab[1] ** 2 + ab[2] ** 2 || 1;
  const t = Math.max(0, Math.min(1, (ap[0] * ab[0] + ap[1] * ab[1] + ap[2] * ab[2]) / l2));
  const d = Math.hypot(ap[0] - ab[0] * t, ap[1] - ab[1] * t, ap[2] - ab[2] * t), r = r0 + (r1 - r0) * t;
  return d < r ? 1 - d / r : 0;
};
/**
 * Une varias formas: prims = [{ s: forma, pal: [oscuro..claro], c: centro (para la luz), at: (x,y,z)->color opcional }]
 * La primera que contiene el punto manda (orden = prioridad). La luz sale de la direccion desde el centro de la forma.
 */
function solid(prims) {
  return (x, y, z) => {
    for (const p of prims) {
      if (!p.s(x, y, z)) continue;
      if (p.at) { const c = p.at(x, y, z); if (c) return c; continue; }
      const c = p.c || [0, 0, 0];
      const t = lit([x - c[0], y - c[1], z - c[2]]);
      return ramp(p.pal, p.fixed !== undefined ? p.fixed : t);
    }
    return null;
  };
}

module.exports = { sculpt, solid, ell, cap, mix, shade, hash, noise, ramp, lit, rgb, toHex };
