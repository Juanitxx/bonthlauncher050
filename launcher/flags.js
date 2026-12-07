// Banderas para las capas de paises. Cada bandera se dibuja con sus proporciones reales (3:2) y se pasa a una
// rejilla de 20x31 cuadritos. Las que tienen franjas horizontales se giran 90 grados (como en Lunar) para que
// las franjas queden de izquierda a derecha; las de franjas verticales se dejan como son.
const CW = 20, CH = 31, SS = 3;
const hex = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
const toHex = c => '#' + c.map(v => Math.max(0, Math.min(255, Math.round(v / 8) * 8)).toString(16).padStart(2, '0')).join('');

const circle = (x, y, cx, cy, r) => (x - cx) ** 2 + (y - cy) ** 2 <= r * r;
const poly = (x, y, p) => { let o = false; for (let i = 0, j = p.length - 1; i < p.length; j = i++) { const [xi, yi] = p[i], [xj, yj] = p[j]; if ((yi > y) !== (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) o = !o; } return o; };
const starPts = (cx, cy, R, rot = -Math.PI / 2, n = 5, k = 0.382) => Array.from({ length: n * 2 }, (_, i) => { const r = i % 2 ? R * k : R, a = rot + i * Math.PI / n; return [cx + r * Math.cos(a), cy + r * Math.sin(a)]; });
const star = (x, y, cx, cy, R, rot) => poly(x, y, starPts(cx, cy, R, rot));
const rect = (x, y, x0, y0, x1, y1) => x >= x0 && x <= x1 && y >= y0 && y <= y1;
const band = (y, list) => { let a = 0; for (const [w, c] of list) { a += w; if (y <= a + 1e-9) return c; } return list[list.length - 1][1]; };

// ---- Banderas horizontales (se giran): X de 0 a 1.5, Y de 0 a 1 (arriba = 0) ----
const ROT = {
  ve: (x, y) => {
    for (let i = 0; i < 8; i++) { const a = (-56 + i * 16) * Math.PI / 180, sx = 0.75 + 0.33 * Math.sin(a), sy = 0.74 - 0.33 * Math.cos(a); if (star(x, y, sx, sy, 0.085)) return '#ffffff'; }
    return band(y, [[1 / 3, '#ffcc00'], [1 / 3, '#00247d'], [1 / 3, '#cf142b']]);
  },
  ar: (x, y) => {
    const dx = x - 0.75, dy = y - 0.5, r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
    if (r < 0.1) return r < 0.035 && Math.abs(dx) < 0.02 ? '#b9741a' : '#f6b40e';
    if (r < 0.2 && Math.abs(((a * 16 / (2 * Math.PI)) % 1 + 1) % 1 - 0.5) < 0.5 - (r - 0.1) * 5) return '#f6b40e';
    return band(y, [[1 / 3, '#74acdf'], [1 / 3, '#ffffff'], [1 / 3, '#74acdf']]);
  },
  es: (x, y) => {
    if (rect(x, y, 0.34, 0.36, 0.6, 0.66)) { if (rect(x, y, 0.4, 0.42, 0.54, 0.6)) return (x < 0.47) === (y < 0.51) ? '#f1bf00' : '#aa151b'; return '#8a6a1f'; }
    return band(y, [[0.25, '#aa151b'], [0.5, '#f1bf00'], [0.25, '#aa151b']]);
  },
  us: (x, y) => {
    const cw = 0.6, ch = 7 / 13;
    if (x < cw && y < ch) {
      for (let r = 0; r < 9; r++) { const n = r % 2 ? 5 : 6, py = 0.06 + r * (ch - 0.1) / 8; for (let c = 0; c < n; c++) { const px = n === 6 ? 0.055 + c * 0.1 : 0.105 + c * 0.1; if (circle(x, y, px, py, 0.03)) return '#ffffff'; } }
      return '#3c3b6e';
    }
    return Math.floor(y * 13) % 2 ? '#ffffff' : '#b22234';
  },
  br: (x, y) => {
    const dx = x - 0.75, dy = y - 0.5;
    if (circle(x, y, 0.75, 0.5, 0.25)) {
      const c = dy + 0.13 * (dx / 0.25) ** 2 - 0.05; // franja blanca curva
      if (Math.abs(c) < 0.03) return '#ffffff';
      for (const [sx, sy] of [[0.66, 0.6], [0.8, 0.62], [0.72, 0.42], [0.86, 0.47], [0.6, 0.48], [0.76, 0.7]]) if (circle(x, y, sx, sy, 0.012)) return '#ffffff';
      return '#002776';
    }
    if (Math.abs(dx) / 0.66 + Math.abs(dy) / 0.43 < 1) return '#ffdf00';
    return '#009c3b';
  },
  co: (x, y) => band(y, [[0.5, '#fcd116'], [0.25, '#003893'], [0.25, '#ce1126']]),
  cl: (x, y) => {
    if (x < 0.5 && y < 0.5) return star(x, y, 0.25, 0.26, 0.15) ? '#ffffff' : '#0039a6';
    return y < 0.5 ? '#ffffff' : '#d52b1e';
  },
  jp: (x, y) => circle(x, y, 0.75, 0.5, 0.3) ? '#bc002d' : '#ffffff',
  hn: (x, y) => {
    for (const [sx, sy] of [[0.75, 0.5], [0.6, 0.44], [0.9, 0.44], [0.6, 0.56], [0.9, 0.56]]) if (star(x, y, sx, sy, 0.06)) return '#0073cf';
    return band(y, [[1 / 3, '#0073cf'], [1 / 3, '#ffffff'], [1 / 3, '#0073cf']]);
  },
  cr: (x, y) => band(y, [[1 / 6, '#002b7f'], [1 / 6, '#ffffff'], [1 / 3, '#ce1126'], [1 / 6, '#ffffff'], [1 / 6, '#002b7f']]),
  ec: (x, y) => {
    if (circle(x, y, 0.75, 0.5, 0.15)) return circle(x, y, 0.75, 0.5, 0.075) ? '#7a4a22' : '#5fa8d3';
    if (circle(x, y, 0.75, 0.5, 0.17)) return '#8a6a1f';
    return band(y, [[0.5, '#ffdd00'], [0.25, '#034ea2'], [0.25, '#ed1c24']]);
  },
  uy: (x, y) => {
    if (x < 0.55 && y < 4 / 9) {
      const dx = x - 0.27, dy = y - 0.22, r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
      if (r < 0.085) return '#fcd116';
      if (r < 0.16 && Math.floor(((a + Math.PI) / (2 * Math.PI) * 16) % 2) === 0) return '#fcd116';
      return '#ffffff';
    }
    return Math.floor(y * 9) % 2 ? '#0038a8' : '#ffffff';
  },
  py: (x, y) => {
    if (circle(x, y, 0.75, 0.5, 0.12)) return circle(x, y, 0.75, 0.5, 0.085) ? (circle(x, y, 0.75, 0.5, 0.03) ? '#f1c232' : '#6aa84f') : '#8a6a1f';
    return band(y, [[1 / 3, '#d52b1e'], [1 / 3, '#ffffff'], [1 / 3, '#0038a8']]);
  },
  pa: (x, y) => {
    if (x < 0.75 && y < 0.5) return star(x, y, 0.375, 0.25, 0.14) ? '#005293' : '#ffffff';
    if (x >= 0.75 && y >= 0.5) return star(x, y, 1.125, 0.75, 0.14) ? '#d21034' : '#ffffff';
    return x >= 0.75 ? '#d21034' : '#005293';
  },
  sv: (x, y) => {
    if (poly(x, y, [[0.75, 0.38], [0.87, 0.6], [0.63, 0.6]])) return circle(x, y, 0.75, 0.55, 0.035) ? '#f1c232' : '#3b8f4a';
    return band(y, [[1 / 3, '#0f47af'], [1 / 3, '#ffffff'], [1 / 3, '#0f47af']]);
  },
  ni: (x, y) => {
    if (poly(x, y, [[0.75, 0.38], [0.87, 0.6], [0.63, 0.6]])) return y > 0.54 ? '#2f8a3c' : '#f1c232';
    return band(y, [[1 / 3, '#0067c6'], [1 / 3, '#ffffff'], [1 / 3, '#0067c6']]);
  },
  kr: (x, y) => {
    const dx = x - 0.75, dy = y - 0.5;
    if (circle(x, y, 0.75, 0.5, 0.25)) {
      if (circle(x, y, 0.625, 0.5, 0.125)) return '#0047a0';
      if (circle(x, y, 0.875, 0.5, 0.125)) return '#cd2e3a';
      return dx < 0 ? '#0047a0' : '#cd2e3a';
    }
    // trigramas en las esquinas (3 barras)
    for (const [sx, sy] of [[0.2, 0.2], [1.3, 0.2], [0.2, 0.8], [1.3, 0.8]]) for (let i = -1; i <= 1; i++) if (rect(x, y, sx - 0.09, sy + i * 0.045 - 0.012, sx + 0.09, sy + i * 0.045 + 0.012)) return '#111111';
    return '#ffffff';
  },
  cn: (x, y) => {
    if (star(x, y, 0.25, 0.25, 0.15)) return '#ffde00';
    for (const [sx, sy, a] of [[0.5, 0.1, 0.5], [0.6, 0.2, 0.3], [0.6, 0.35, 0.1], [0.5, 0.45, 0.4]]) if (star(x, y, sx, sy, 0.05, a)) return '#ffde00';
    return '#de2910';
  },
  cu: (x, y) => {
    if (poly(x, y, [[0, 0], [0, 1], [0.87, 0.5]])) return star(x, y, 0.28, 0.5, 0.13) ? '#ffffff' : '#cf142b';
    return Math.floor(y * 5) % 2 ? '#ffffff' : '#002a8f';
  },
  do: (x, y) => {
    if (rect(x, y, 0.69, 0.43, 0.81, 0.57)) return '#2f8a3c';
    if (Math.abs(x - 0.75) < 0.07 || Math.abs(y - 0.5) < 0.07) return '#ffffff';
    return (x < 0.75) === (y < 0.5) ? '#002d62' : '#ce1126';
  },
  pr: (x, y) => {
    if (poly(x, y, [[0, 0], [0, 1], [0.87, 0.5]])) return star(x, y, 0.28, 0.5, 0.13) ? '#ffffff' : '#0050f0';
    return Math.floor(y * 5) % 2 ? '#ffffff' : '#ed0000';
  },
  uk: (x, y) => {
    const nx = x / 1.5, ny = y, d1 = Math.abs(ny - nx), d2 = Math.abs(ny - (1 - nx));
    if (Math.abs(nx - 0.5) < 0.04 || Math.abs(ny - 0.5) < 0.1) return '#c8102e';
    if (Math.abs(nx - 0.5) < 0.1 || Math.abs(ny - 0.5) < 0.17) return '#ffffff';
    if (Math.min(d1, d2) < 0.035) return '#c8102e';
    if (Math.min(d1, d2) < 0.1) return '#ffffff';
    return '#012169';
  },
  de: (x, y) => band(y, [[1 / 3, '#111111'], [1 / 3, '#dd0000'], [1 / 3, '#ffce00']])
};

// ---- Banderas verticales (no se giran): x de 0 a 0.645, y de 0 a 1 (arriba = 0) ----
const AR = CW / CH;
const col = (x, list) => band(x / AR, list);
const LEAF = ['....r....', '...rrr...', '.r.rrr.r.', 'rrrrrrrrr', '.rrrrrrr.', '..rrrrr..', '.rrrrrrr.', '....r....', '....r....'];
const UP = {
  gt: (x, y) => {
    if (circle(x, y, 0.3225, 0.5, 0.115)) return circle(x, y, 0.3225, 0.5, 0.09) ? (circle(x, y, 0.3225, 0.5, 0.035) ? '#e8c23a' : '#ffffff') : '#2f8a3c';
    return col(x, [[0.25, '#4997d0'], [0.5, '#ffffff'], [0.25, '#4997d0']]);
  },
  mx: (x, y) => {
    if (circle(x, y, 0.3225, 0.5, 0.11)) return circle(x, y, 0.3225, 0.5, 0.075) ? (circle(x, y, 0.3225, 0.5, 0.035) ? '#c8923a' : '#8a5a2b') : '#3b8f4a';
    return col(x, [[1 / 3, '#006847'], [1 / 3, '#ffffff'], [1 / 3, '#ce1126']]);
  },
  fr: (x, y) => col(x, [[1 / 3, '#0055a4'], [1 / 3, '#ffffff'], [1 / 3, '#ef4135']]),
  it: (x, y) => col(x, [[1 / 3, '#009246'], [1 / 3, '#ffffff'], [1 / 3, '#ce2b37']]),
  ie: (x, y) => col(x, [[1 / 3, '#169b62'], [1 / 3, '#ffffff'], [1 / 3, '#ff883e']]),
  pe: (x, y) => {
    if (circle(x, y, 0.3225, 0.5, 0.06)) return circle(x, y, 0.3225, 0.5, 0.03) ? '#d91023' : '#3b8f4a';
    return col(x, [[0.25, '#d91023'], [0.5, '#ffffff'], [0.25, '#d91023']]);
  },
  pt: (x, y) => {
    const cx = AR * 0.4;
    if (circle(x, y, cx, 0.5, 0.15)) return circle(x, y, cx, 0.5, 0.1) ? (circle(x, y, cx, 0.5, 0.055) ? '#ffffff' : '#d4272e') : '#ffcc00';
    return col(x, [[0.4, '#006600'], [0.6, '#ff0000']]);
  },
  ca: (x, y) => {
    if (x >= AR * 0.25 && x <= AR * 0.75) {
      const lx = Math.floor((x - AR * 0.25) / (AR * 0.5) * 9), ly = Math.floor((y - 0.32) / 0.36 * 9);
      if (lx >= 0 && lx < 9 && ly >= 0 && ly < 9 && LEAF[ly][lx] === 'r') return '#d52b1e';
      return '#ffffff';
    }
    return '#d52b1e';
  }
};

const has = k => !!(ROT[k] || UP[k]);
/** Cubitos de la capa de un pais: lista [[from],[to],color] en el formato de cosmetics.js. */
function capeBoxes(k) {
  const rot = !!ROT[k], fn = ROT[k] || UP[k];
  const grid = [];
  for (let cy = 0; cy < CH; cy++) {
    const row = [];
    for (let cx = 0; cx < CW; cx++) {
      let r = 0, g = 0, b = 0;
      for (let sy = 0; sy < SS; sy++) for (let sx = 0; sx < SS; sx++) {
        const u = (cx + (sx + 0.5) / SS) / CW, v = (cy + (sy + 0.5) / SS) / CH;
        const c = hex(rot ? fn(v * 1.5, 1 - u) : fn(u * AR, v));
        r += c[0]; g += c[1]; b += c[2];
      }
      const n = SS * SS;
      let c = [r / n, g / n, b / n];
      if (cy >= CH - 2) c = c.map(x => x * (cy === CH - 1 ? 0.78 : 0.9)); // borde de abajo un poco mas oscuro, como tela
      row.push(toHex(c));
    }
    grid.push(row);
  }
  // une cuadritos iguales: primero en tiras horizontales y luego hacia abajo
  const used = grid.map(r => r.map(() => false)), out = [];
  const w = 10 / CW, h = 15.6 / CH;
  for (let cy = 0; cy < CH; cy++) for (let cx = 0; cx < CW; cx++) {
    if (used[cy][cx]) continue;
    const c = grid[cy][cx]; let x1 = cx; while (x1 + 1 < CW && !used[cy][x1 + 1] && grid[cy][x1 + 1] === c) x1++;
    let y1 = cy; for (;;) { const ny = y1 + 1; if (ny >= CH) break; let ok = true; for (let x = cx; x <= x1; x++) if (used[ny][x] || grid[ny][x] !== c) { ok = false; break; } if (!ok) break; y1 = ny; }
    for (let y = cy; y <= y1; y++) for (let x = cx; x <= x1; x++) used[y][x] = true;
    out.push([[-5 + cx * w, 23.6 - (y1 + 1) * h, 3.05], [-5 + (x1 + 1) * w, 23.6 - cy * h, 3.8], c]);
  }
  return out;
}
module.exports = { capeBoxes, has };
