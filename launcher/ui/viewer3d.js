// Visor 3D ligero (canvas 2D, sin librerias): muestra el muneco con cosmeticos y reproduce emotes.
(function () {
  const PAL = { rojo: '#e0261b', negro: '#44444f', blanco: '#eeeef2', oro: '#f5b82e', azul: '#3078eb', verde: '#2ebe60', morado: '#8c50e6', rosa: '#f472b6',
    naranja: '#f98228', cian: '#28c8dc', gris: '#9696a5', oscuro: '#18181e', marron: '#784e2e' };
  const PIV = { Head: [0, 24, 0], Body: [0, 24, 0], RightArm: [5, 22, 0], LeftArm: [-5, 22, 0], RightLeg: [1.9, 12, 0], LeftLeg: [-1.9, 12, 0] };
  const SKIN = '#d8a477', SHIRT = '#3b6fbe', PANTS = '#34366b';
  const B = (part, f, t, color) => ({ part, from: f, to: t, color });
  // Muneco blanco: solo si la skin de Bonth no se pudiera leer (normalmente nunca se usa).
  const W1 = '#f4f4f7', W2 = '#e9eaef', W3 = '#dedfe6';
  // Codos y rodillas: brazos y piernas van en dos mitades; la de abajo (seg 1) gira en el codo / la rodilla
  // con las pistas RightForearm / LeftForearm / RightShin / LeftShin del emote.
  const UPPER = { Head: 1, Body: 1, RightArm: 1, LeftArm: 1 };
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
  // Skin oficial de Bonth (64x64, RGBA en base64, igual que ui/bonth-skin.png): es la del muneco cuando no hay skin de cuenta,
  // en las miniaturas y en la web. Va dentro del archivo para que exista desde el primer cuadro (nunca sale el muneco blanco).
  const BONTH_SKIN = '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AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAHBwk/yAgKP8cHCT/HR0l/yEhKf8cHCT/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAB0dJf8dHSX/ISEp/x8fJ/8eHib/HBwk/wAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAcHCT/Hx8n/xwcJP8fHyf/ISEp/x0dJf8AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAB4eJv8dHSX/HR0l/yEhKf8AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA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';
  const DEF = (() => { try { const b = atob(BONTH_SKIN), px = new Uint8ClampedArray(b.length); for (let i = 0; i < b.length; i++) px[i] = b.charCodeAt(i); const img = { width: 64, height: 64 }; return { img, slim: false, man: skinMan(img, false), px, w: 64 }; } catch { return null; } })();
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
    if (name === 'minime' || name === 'minighost' || /^(brown|panda|polar)bear$/.test(name)) return null; // marca del Mini-Me / Brown Bear, no es una imagen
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
  const HEXC = new Map(); // colores ya convertidos (una capa de pixel art tiene miles de cubos: antes se convertia cada uno en cada cuadro)
  const hex = c => { let r = HEXC.get(c); if (r) return r; const h = PAL[c] || c; r = [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16)); if (HEXC.size < 4096) HEXC.set(c, r); return r; };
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

  // Pelota de un emote (pistas Ball = centro en pixeles y BallK = [giro/10, escala]): bola de cubitos con manchas.
  const BALL = (() => {
    const R = 2, CS = 0.33, g = (1 + Math.sqrt(5)) / 2, V = [];
    for (const [a, b] of [[1, g], [-1, g], [1, -g], [-1, -g]]) V.push([0, a, b], [a, b, 0], [b, 0, a]);
    const vn = V.map(v => { const m = Math.hypot(...v); return v.map(x => x / m); }), n = Math.ceil(R / CS), out = [];
    for (let i = -n; i < n; i++) for (let j = -n; j < n; j++) for (let k = -n; k < n; k++) {
      const x = (i + 0.5) * CS, y = (j + 0.5) * CS, z = (k + 0.5) * CS, d = Math.hypot(x, y, z); if (d > R || d <= R - 1.05 * CS) continue;
      out.push([x, y, z, d]);
    }
    return { out, vn, CS };
  })();
  // Objetos de un emote (props: el saxofon, la cuerda, la luz, las notas...): cada uno con su malla y pistas
  // P_<id> = posicion (pixeles), R_<id> = giro (grados, Rz(Ry(Rx))), K_<id> = [escala, transparencia].
  const propCache = new WeakMap();
  // Items de Minecraft (Rock Paper Scissors): texturas originales que el launcher saca del juego ya descargado
  // ({ 'item/paper': {w, h, px: Uint8ClampedArray} }). Sin ellas (la web) se usa el dibujo propio del emote.
  const ITEX = {}; let ITEX_V = 0;
  const hex6 = (r, g, b) => '#' + [r, g, b].map(v => v.toString(16).padStart(2, '0')).join('');
  function itemVox(kind, name) { // igual que ItemVox.java del mod
    const T = ITEX[kind + '/' + name]; if (!T) return null;
    const out = [], at = (x, y) => { const i = (y * T.w + x) * 4; return [T.px[i], T.px[i + 1], T.px[i + 2], T.px[i + 3]]; };
    if (kind === 'block') {
      const n = 8, s = Math.max(1, Math.floor(T.w / n)), S = 5.8, h = S / 2, cs = S / n, col = [];
      for (let gy = 0; gy < n; gy++) { col.push([]); for (let gx = 0; gx < n; gx++) { let r = 0, g = 0, b = 0, k = 0; for (let yy = 0; yy < s; yy++) for (let xx = 0; xx < s; xx++) { const q = at(Math.min(T.w - 1, gx * s + xx), Math.min(T.w - 1, gy * s + yy)); r += q[0]; g += q[1]; b += q[2]; k++; } col[gy].push(hex6(Math.floor(r / k), Math.floor(g / k), Math.floor(b / k))); } }
      const add = (a, b, c) => out.push({ c: [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2], h: [Math.abs(b[0] - a[0]) / 2, Math.abs(b[1] - a[1]) / 2, Math.abs(b[2] - a[2]) / 2], color: c });
      for (let i = 0; i < n; i++) for (let j = 0; j < n; j++) {
        const u0 = -h + i * cs, u1 = u0 + cs, v0 = h - (j + 1) * cs, v1 = v0 + cs, c = col[j][i];
        add([u0, v0, -h], [u1, v1, -h + cs], c); add([-u1, v0, h - cs], [-u0, v1, h], c); add([-h, v0, -u1], [-h + cs, v1, -u0], c);
        add([h - cs, v0, u0], [h, v1, u1], c); add([u0, h - cs, -v1], [u1, h, -v0], c); add([u0, -h, v0], [u1, -h + cs, v1], c);
      }
      return out;
    }
    const w = Math.min(64, T.w), hh = w, px = 8 / w, th = 0.45;
    for (let y = 0; y < hh; y++) { let x = 0; while (x < w) { const a = at(x, y); if (a[3] < 128) { x++; continue; } let e = x; while (e + 1 < w) { const b = at(e + 1, y); if (b[0] !== a[0] || b[1] !== a[1] || b[2] !== a[2] || b[3] !== a[3]) break; e++; }
      out.push({ c: [((x + e + 1) / 2 - w / 2) * px, (hh / 2 - y - 0.5) * px, 0], h: [(e + 1 - x) * px / 2, px / 2, th / 2], color: hex6(a[0], a[1], a[2]) }); x = e + 1; } }
    return out.length ? out : null;
  }
  function propMeshes(e) {
    let m = propCache.get(e); if (m && m.v === ITEX_V) return m;
    const pal = (e.pal || []).map(c => c);
    m = (e.props || []).map(pr => ({ id: pr.id, cubes: ((pr.item || pr.block) && itemVox(pr.block ? 'block' : 'item', pr.block || pr.item)) || (pr.cubes || []).map(c => ({ c: [(c[0] + c[3]) / 2, (c[1] + c[4]) / 2, (c[2] + c[5]) / 2], h: [Math.abs(c[3] - c[0]) / 2, Math.abs(c[4] - c[1]) / 2, Math.abs(c[5] - c[2]) / 2], color: pal[c[6]] || '#888888' })),
      polys: (pr.polys || []).map(q => ({ v: [0, 1, 2, 3].map(i => [q[i * 3], q[i * 3 + 1], q[i * 3 + 2]]), pc: [12, 13, 14, 15].map(i => pal[q[i]] || '#ffffff'), pa: [16, 17, 18, 19].map(i => q[i]) })) }));
    m.v = ITEX_V; propCache.set(e, m); return m;
  }
  // Caras de un cubo girado (emotes con rcube: la mano del Rock Paper Scissors): 6 cuadrilateros con su sombra.
  const CUBE_F = [[[1, -1, -1], [1, 1, -1], [1, 1, 1], [1, -1, 1], [1, 0, 0]], [[-1, -1, 1], [-1, 1, 1], [-1, 1, -1], [-1, -1, -1], [-1, 0, 0]],
    [[-1, 1, -1], [-1, 1, 1], [1, 1, 1], [1, 1, -1], [0, 1, 0]], [[-1, -1, 1], [-1, -1, -1], [1, -1, -1], [1, -1, 1], [0, -1, 0]],
    [[-1, -1, 1], [1, -1, 1], [1, 1, 1], [-1, 1, 1], [0, 0, 1]], [[1, -1, -1], [-1, -1, -1], [-1, 1, -1], [1, 1, -1], [0, 0, -1]]];
  const shadeHex = (c, f) => '#' + [1, 3, 5].map(i => Math.max(0, Math.min(255, Math.round(parseInt(c.slice(i, i + 2), 16) * f))).toString(16).padStart(2, '0')).join('');
  // Emotes con variantes (variants: n): los objetos "v<n>..." solo salen en la variante que toco esta vez.
  const propOn = (e, id, variant) => { const m = e.variants > 1 && /^v(\d)/.exec(id); return !m || Number(m[1]) === variant; };
  function propBoxes(e, pose, variant = 0) {
    if (!e || !e.props) return [];
    const out = [];
    for (const pr of propMeshes(e)) {
      if (!propOn(e, pr.id, variant)) continue;
      const P = pose['P_' + pr.id], R = pose['R_' + pr.id] || [0, 0, 0], K = pose['K_' + pr.id] || [1, 1, 0];
      if (!P || !(K[0] > 0.02)) continue;
      const k = Math.min(1.5, K[0]), al = Math.max(0, Math.min(1, K[1]));
      const rot = v => rz(ry(rx(v, R[0] * D2R), R[1] * D2R), R[2] * D2R);
      const tf = v => { const w = rot([v[0] * k, v[1] * k, v[2] * k]); return [w[0] + P[0], w[1] + P[1], w[2] + P[2]]; };
      if (e.rcube) for (const c of pr.cubes) for (const f of CUBE_F) {
        const n = rot(f[4]), sh = 0.8 + 0.2 * Math.max(0, n[1] * 0.8 - n[2] * 0.45 + n[0] * 0.2), col = shadeHex(c.color, sh);
        out.push({ part: 'World', poly: f.slice(0, 4).flatMap(q => tf([c.c[0] + q[0] * c.h[0], c.c[1] + q[1] * c.h[1], c.c[2] + q[2] * c.h[2]])), pc: [col, col, col, col] });
      }
      else for (const c of pr.cubes) { const q = tf(c.c), h = c.h.map(x => x * k); out.push({ part: 'World', from: [q[0] - h[0], q[1] - h[1], q[2] - h[2]], to: [q[0] + h[0], q[1] + h[1], q[2] + h[2]], color: c.color }); }
      if (al > 0.01) for (const p of pr.polys) out.push({ part: 'World', poly: p.v.map(tf).flat(), pc: p.pc, pa: p.pa.map(a => a * al), glow: 1 });
    }
    return out;
  }
  function ballBoxes(pose) {
    const p = pose.Ball, bk = pose.BallK; if (!p || !bk || !(bk[1] > 0.02)) return [];
    const sp = bk[0] * 10 * D2R, c = Math.cos(sp), s = Math.sin(sp), k = Math.min(1, bk[1]), q = BALL.CS * k * 0.51, res = [];
    for (const [x, y, z, d] of BALL.out) {
      const dy = y * c - z * s, dz = y * s + z * c, dir = [x / d, dy / d, dz / d];
      let dot = -1; for (const v of BALL.vn) dot = Math.max(dot, v[0] * dir[0] + v[1] * dir[1] + v[2] * dir[2]);
      const color = dot > 0.93 ? '#18181c' : dot > 0.9 ? '#5a5a62' : (dir[1] > 0.3 ? '#ffffff' : '#e6e6ea');
      const px = p[0] + x * k, py = p[1] + y * k, pz = p[2] + z * k;
      res.push({ part: 'World', from: [px - q, py - q, pz - q], to: [px + q, py + q, pz + q], color });
    }
    return res;
  }

  // Angulos (grados, convencion Minecraft) de un emote en el instante t.
  function emotePose(e, t) {
    if (!e) return null;
    const span = e.dur + 0.6, tt = e.loop ? t : t % span;
    let k = Math.min(1, tt / 0.25);
    if (!e.loop && tt > e.dur) k = Math.max(0, 1 - (tt - e.dur) / 0.3);
    let tc = Math.min(tt, e.loop ? tt : e.dur);
    // emote con intro: la intro va una sola vez y despues se repite solo el tramo [intro, dur)
    if (e.loop && e.intro > 0 && e.dur > e.intro && tc >= e.intro) tc = e.intro + (tc - e.intro) % (e.dur - e.intro);
    const pose = {};
    for (const [part, tracks] of Object.entries(e.parts)) {
      const free = part === 'Ball' || part === 'BallK' || /^[PRK]_/.test(part); // pelota y objetos del emote: van en su sitio (no se mezclan)
      pose[part] = tracks.map(tr => trackAngle(tr, tc) * (free ? 1 : k));
    }
    if (pose.BallK && !e.loop && tt > e.dur) pose.BallK[1] = 0;
    return pose;
  }


  // ---------------- Mini-Me: copia pequena del jugador (su propia skin) sentada en su hombro DERECHO ----------------
  // Angulos [pitch, yaw, roll] con la convencion de Minecraft; codos/rodillas con RightForearm/LeftForearm/RightShin/LeftShin;
  // root = inclinacion de todo el mini; seat = donde se sienta (hombro derecho = +x en este visor). Los brazos que tocan algo
  // (barbilla, libreta, boca) salen de cinematica inversa (mismas cuentas que el mod, que tiene una copia de estas poses).
  const MINI_IK = {"think_R":[[-72.0,-8.5,4.2],[-87.5,-39.3,0]],"rest_R":[[-23.3,-13.1,-7.7],[-3.1,-29.9,0]],"rest_L":[[-8.1,19.9,-15.4],[-48.0,36.1,0]],"write_L":[[-93.4,18.1,-114.1],[-63.4,27.6,0]],"write_R":[[-93.2,-16.4,114.5],[-63.6,-19.7,0]],"write_R2":[[-96.2,-18.9,115.2],[-62.4,-14.0,0]],"wave_a":[[-170.1,2.0,-4.5],[-13.5,85.2,0]],"wave_b":[[-166.2,15.3,-19.8],[-14.0,85.0,0]],"up_R":[[-175.4,-7.0,-2.2],[-0.3,1.5,0]],"up_L":[[-175.5,7.2,2.2],[-0.1,-1.3,0]],"yawn_L":[[-71.9,7.4,-2.5],[-86.7,40.1,0]],"sleep_R":[[-24.3,-20.5,-7.7],[-0.0,-28.5,0]],"sleep_L":[[-1.7,26.1,-12.6],[-53.7,25.9,0]]};
  function miniScenes(IK, lidColor) {
  const sm = x => x * x * (3 - 2 * x);
  const lerpA = (a, b, k) => a.map((v, i) => v + (b[i] - v) * k);
  const SIT = {
    Head: [0, 0, 0], Body: [0, 0, 0],
    RightLeg: [-88, 6, 2], LeftLeg: [-88, -6, -2], RightShin: [82, 0, 0], LeftShin: [82, 0, 0],
    RightArm: [-26, -14, -6], RightForearm: [-8, -25, 0], LeftArm: [-26, 14, 6], LeftForearm: [-8, 25, 0]
  };
  const ik = k => ({ arm: IK[k][0], fore: IK[k][1] });
  const armR = k => ({ RightArm: ik(k).arm, RightForearm: ik(k).fore }), armL = k => ({ LeftArm: ik(k).arm, LeftForearm: ik(k).fore });
  const P = o => ({ ...SIT, ...o });
  // keyframes: [[t, pose, extra], ...] -> pose suave en t (smoothstep entre claves)
  function track(keys, t) {
    let i = 0; while (i < keys.length - 2 && t >= keys[i + 1][0]) i++;
    const [t0, a] = keys[i], [t1, b] = keys[Math.min(i + 1, keys.length - 1)];
    const k = t1 > t0 ? sm(Math.max(0, Math.min(1, (t - t0) / (t1 - t0)))) : 1;
    const out = {};
    for (const part of new Set([...Object.keys(a), ...Object.keys(b)])) out[part] = lerpA(a[part] || SIT[part] || [0, 0, 0], b[part] || SIT[part] || [0, 0, 0], k);
    return out;
  }
  const add = (pose, part, d) => { pose[part] = (pose[part] || [0, 0, 0]).map((v, i) => v + (d[i] || 0)); };
  const LIDS = [{ part: 'Head', from: [1, 27, -4.08], to: [3, 28, -4.01], color: lidColor }, { part: 'Head', from: [-3, 27, -4.08], to: [-1, 28, -4.01], color: lidColor }];
  const MOUTH = [{ part: 'Head', from: [-1, 25, -4.08], to: [1, 26.2, -4.01], color: '#3a1d1d' }];
  const breathe = t => 0.06 * Math.sin(t * 2.2);

  const SC = {
    sit(t) { // sentado en el hombro: mira alrededor y respira
      const pose = P({}); add(pose, 'Head', [6 * Math.sin(t * 0.9), 30 * Math.sin(t * 0.6), 4 * Math.sin(t * 0.7)]);
      return { pose, bob: breathe(t) };
    },
    thinking(t) {
      const think = P({ ...armR('think_R'), Head: [-15, -10, 8], LeftArm: [-30, 10, 8] });
      const pose = track([[0, P({})], [0.8, think], [3.4, think], [4.3, P({})], [5, P({})]], t);
      if (t > 0.8 && t < 3.4) add(pose, 'Head', [2 * Math.sin(t * 2), 6 * Math.sin(t * 1.3), 0]);
      return { pose, bob: breathe(t) };
    },
    writing(t) {
      const w = P({ ...armL('write_L'), ...armR('write_R'), Head: [24, -4, 0] });
      const pose = track([[0, P({})], [0.7, w], [4.3, w], [5.0, P({})], [5.5, P({})]], t);
      if (t > 0.8 && t < 4.2) { const s = Math.sin(t * 14), k = (Math.sin(t * 3.1) + 1) / 2; add(pose, 'RightArm', [3 * s, -4 * k, 0]); add(pose, 'RightForearm', [4 * s, 6 * k, 0]); add(pose, 'Head', [3 * Math.sin(t * 2.5), 4 * Math.sin(t * 1.7), 0]); }
      // libreta: aparece abierta en la mano izquierda, al final se cierra y se guarda
      const open = t < 0.5 ? sm(t / 0.5) : t > 4.3 ? Math.max(0, 1 - (t - 4.3) / 0.4) : 1;
      const props = [];
      if (open > 0.02) {
        const cx = -0.3, cy = 16.4, z = -6.0, hw = 1.6 * open, hh = 1.25;   // libreta delante del pecho, donde llegan las dos manos
        props.push({ part: 'Body', from: [cx - hw - 0.15, cy - hh - 0.15, z + 0.05], to: [cx + hw + 0.15, cy + hh + 0.15, z + 0.35], color: '#6a3fb5' });  // tapa (violeta)
        props.push({ part: 'Body', from: [cx - hw, cy - hh, z - 0.1], to: [cx + hw, cy + hh, z + 0.05], color: '#f4f1e6' });                          // hojas
        if (open > 0.6) props.push({ part: 'Body', from: [cx - 1.2, cy + 0.5, z - 0.14], to: [cx + 1.1, cy + 0.65, z - 0.1], color: '#8a8a98' }, { part: 'Body', from: [cx - 1.2, cy - 0.1, z - 0.14], to: [cx + 0.6, cy + 0.05, z - 0.1], color: '#8a8a98' }, { part: 'Body', from: [cx - 0.08, cy - hh, z - 0.14], to: [cx + 0.08, cy + hh, z - 0.1], color: '#c9c2e6' });
        props.push({ part: 'RightArm', from: [5.8, 11.2, -0.2], to: [6.2, 14.2, 0.2], color: '#f2c14e' }); // lapiz en la mano
      }
      return { pose, bob: breathe(t), props };
    },
    legs(t) { // sentado moviendo las piernas
      const pose = P({});
      add(pose, 'RightShin', [26 * Math.sin(t * 4.2), 0, 0]); add(pose, 'LeftShin', [26 * Math.sin(t * 4.2 + 2.2), 0, 0]);
      add(pose, 'RightLeg', [4 * Math.sin(t * 4.2), 0, 0]); add(pose, 'LeftLeg', [4 * Math.sin(t * 4.2 + 2.2), 0, 0]);
      add(pose, 'Head', [5 * Math.sin(t * 1.1), 35 * Math.sin(t * 0.8), 6 * Math.sin(t * 1.6)]);
      return { pose, root: [0, 0, 3 * Math.sin(t * 1.6)], bob: breathe(t) };
    },
    waving(t) {
      const a = P({ ...armR('wave_a'), Head: [0, -12, -10] }), b = P({ ...armR('wave_b'), Head: [0, -12, -10] });
      let pose;
      if (t < 0.6) pose = track([[0, P({})], [0.6, a]], t);
      else if (t < 3.0) { const k = (Math.sin((t - 0.6) * 9) + 1) / 2; pose = track([[0, a], [1, b]], k); }
      else pose = track([[3.0, a], [3.8, P({})], [4.5, P({})]], t);
      return { pose, bob: breathe(t) };
    },
    sleeping(t) {
      const sleep = P({ ...armR('sleep_R'), ...armL('sleep_L'), Head: [30, -6, 18] });
      const yawn = P({ ...armL('yawn_L'), Head: [-14, 0, 0] });
      const stretch = P({ ...armR('up_R'), ...armL('up_L'), Head: [-10, 0, 0] });
      const pose = track([[0, P({})], [0.9, sleep], [4.0, sleep], [4.6, yawn], [5.4, yawn], [6.0, stretch], [6.6, stretch], [7.3, P({})], [7.6, P({})]], t);
      let root = [0, 0, t < 0.9 ? 10 * sm(t / 0.9) : t < 4 ? 10 : Math.max(0, 10 * (1 - (t - 4) / 0.6))];
      const asleep = t > 0.7 && t < 4.1;
      const props = [];
      if (asleep) props.push(...LIDS);
      if (t > 4.5 && t < 5.5) props.push(...MOUTH, ...LIDS);
      return { pose, root, bob: asleep ? 0.12 * Math.sin(t * 1.6) : breathe(t), props };
    },
    curious(t) {
      const away = P({ Head: [0, -50, -6] }), toward = P({ Head: [0, 50, 6] }), peek = P({ Head: [-6, 55, 10], LeftArm: [-70, 30, 20], LeftForearm: [-40, 10, 0] });
      const pose = track([[0, P({})], [0.6, away], [1.4, away], [2.0, toward], [2.6, toward], [3.1, peek], [3.9, peek], [4.5, P({})], [5, P({})]], t);
      const r = t < 2.6 ? 0 : t < 3.1 ? sm((t - 2.6) / 0.5) : t < 3.9 ? 1 : t < 4.5 ? 1 - sm((t - 3.9) / 0.6) : 0;
      // se desliza hacia la parte de atras del hombro y se asoma por detras de la cabeza (sin atravesarla)
      return { pose, root: [-12 * r, -20 * r, 16 * r], seat: [7.0 + 0.4 * r, 24.75, -0.4 + 3.2 * r], bob: breathe(t) };
    },
    excited(t) {
      const up = P({ ...armR('up_R'), ...armL('up_L') });
      const pose = track([[0, P({})], [0.4, up], [3.4, up], [4.0, P({})], [4.4, P({})]], t);
      const on = t > 0.4 && t < 3.4 ? 1 : 0;
      add(pose, 'RightArm', [0, 0, -12 * on * Math.sin(t * 12)]); add(pose, 'LeftArm', [0, 0, 12 * on * Math.sin(t * 12)]);
      add(pose, 'RightShin', [on * 30 * Math.sin(t * 10), 0, 0]); add(pose, 'LeftShin', [on * 30 * Math.sin(t * 10 + 3), 0, 0]);
      add(pose, 'Head', [on * 12 * Math.sin(t * 10), 0, on * 8 * Math.sin(t * 5)]);
      return { pose, bob: on * 0.55 * Math.abs(Math.sin(t * 6)) };
    }
  };
  return SC;
}
  // Orden de la vista previa (en el juego las elige solo, segun lo que hagas)
  const MINI_SHOW = [['sit', 3], ['thinking', 5], ['legs', 4.5], ['waving', 4.5], ['writing', 5.5], ['curious', 5], ['sleeping', 7.6], ['excited', 4.4]];
  const MINI_TOTAL = MINI_SHOW.reduce((a, s) => a + s[1], 0);
  let MINI_SC = null, MINI_LID = '';
  function miniAuto(t, S) {
    const q = S && S.px ? ((13 * S.w + 11) * 4) : -1, lid = q >= 0 ? '#' + [0, 1, 2].map(i => S.px[q + i].toString(16).padStart(2, '0')).join('') : '#d8a477';
    if (!MINI_SC || lid !== MINI_LID) { MINI_SC = miniScenes(MINI_IK, lid); MINI_LID = lid; }
    let x = ((t % MINI_TOTAL) + MINI_TOTAL) % MINI_TOTAL;
    for (const [name, d] of MINI_SHOW) { if (x < d) return MINI_SC[name](x); x -= d; }
    return MINI_SC.sit(0);
  }
  const isMiniMark = c => typeof c.img === 'string' && (c.img.startsWith('minime:') || c.img.startsWith('minighost:') || /^(brown|panda|polar)bear:/.test(c.img));
  const isGhostMark = c => typeof c.img === 'string' && c.img.startsWith('minighost:');
  const BEAR_MARKS = { brownbear: 'brown', pandabear: 'panda', polarbear: 'polar' };
  const bearOf = c => typeof c.img === 'string' ? BEAR_MARKS[c.img.split(':')[0]] : undefined;
  const isBearMark = c => !!bearOf(c);
  // ---------------- Brown Bear: osito de hombro (mismo esqueleto que el Mini-Me, cajas de color). El mod tiene la misma pose (BearAnim).
  const BEAR_IK = {"pouch_R":[[-59.2,-2.4,0.4],[-45.7,-107.3,0]],"mouth_R":[[-90.0,-23.2,32.8],[-56.3,-8.9,0]],"mouth_R2":[[-91.1,-24.4,32.9],[-55.5,-9.0,0]],"wave_a":[[-151.6,15.2,-15.6],[-28.8,12.8,0]],"wave_b":[[-150.6,18.5,-22.4],[-28.6,14.8,0]],"pat_L":[[1.4,-43.5,-98.5],[-100.5,-35.3,0]],"pat_L2":[[1.8,-43.9,-98.2],[-103.8,-34.9,0]],"rest_R":[[-23.1,4.5,-7.5],[-1.8,-15.6,0]],"rest_L":[[-8.6,51.2,-18.1],[-36.7,-12.4,0]],"up_R":[[-169.2,7.1,-7.5],[-10.1,-24.8,0]],"up_L":[[-168.3,-7.3,7.8],[-11.7,24.1,0]]};
  // Pelajes del oso de hombro: pardo (Brown Bear), panda y polar. Mismo modelo y animaciones, solo cambian los colores.
  const BEAR_PAL = {
    brown: {},
    panda: { HEADC: '#f3f2ee', FUR3: '#ffffff', BODYC: '#f3f2ee', BODY3: '#17171b', ARMC: '#17171b', LEGC: '#17171b', FUR2: '#0f0f12', EARC: '#17171b', EARIN: '#2c2c33',
      TAN: '#ffffff', TAN2: '#e4e4e0', LIP: '#cfcfca', PAD: '#3a3a42', TAILC: '#f3f2ee', CHEEK: '#f0b9b9', PATCH: '#17171b', DARK: '#0b0b0d', FOOD: 'bamboo', POUCHC: '#6fae3c' },
    polar: { HEADC: '#f1ede3', FUR3: '#faf8f2', BODYC: '#f1ede3', BODY3: '#faf8f2', ARMC: '#f1ede3', LEGC: '#f1ede3', FUR2: '#dcd6c8', EARC: '#f1ede3', EARIN: '#e6cfc8',
      TAN: '#fffdf8', TAN2: '#e8e2d4', LIP: '#d6cfbf', PAD: '#4a4a52', TAILC: '#dcd6c8', CHEEK: '#f2c4bd', DARK: '#141416', FOOD: 'fish', POUCHC: '#8fb4d2' }
  };
  function bearScenes(IK, pal = {}) {
  const C = { HEADC: '#8b5a33', BODYC: '#8b5a33', BODY3: '#9c6a40', ARMC: '#8b5a33', LEGC: '#8b5a33', EARC: '#8b5a33', EARIN: '#bf956a', TAILC: '#6f4526', CHEEK: '#c98a7a', PATCH: null,
    FUR2: '#6f4526', FUR3: '#9c6a40', TAN: '#d8b184', TAN2: '#bf956a', LIP: '#a77b50', DARK: '#21150f', PAD: '#3a271d', ...pal };
  const FUR = C.HEADC, FUR2 = C.FUR2, FUR3 = C.FUR3, TAN = C.TAN, TAN2 = C.TAN2, LIP = C.LIP, DARK = C.DARK, PAD = C.PAD, WHITE = '#ffffff';
  const CK = '#c98a45', CK2 = '#b07436', CHIP = '#4a2a18';
  const B = (part, f, t, color) => ({ part, from: f, to: t, color });
  const mir = b => ({ ...b, part: b.part.replace('Right', 'Left'), from: [-b.to[0], b.from[1], b.from[2]], to: [-b.from[0], b.to[1], b.to[2]] });
  const sym = list => [...list, ...list.map(mir)];
  // ---- modelo (coordenadas del Mini-Me: cabeza sobre y=24, cadera en y=12, +x = derecha del oso)
  const HEAD = [
    B('Head', [-4, 22.5, -3.6], [4, 29.5, 3.6], FUR), B('Head', [-4.4, 23, -3], [4.4, 27.6, 3], FUR), B('Head', [-3.4, 29.5, -3], [3.4, 30.2, 3], FUR3),
    B('Head', [-2, 22.8, -5], [2, 25.6, -3.5], TAN), B('Head', [-1.5, 25.6, -4.6], [1.5, 26.1, -3.5], TAN),                       // hocico
    B('Head', [-0.9, 24.8, -5.32], [0.9, 25.8, -4.95], DARK), B('Head', [-0.15, 24.1, -5.06], [0.15, 24.8, -5.0], DARK),           // nariz y raya
    B('Head', [-0.9, 23.7, -5.06], [0.9, 23.95, -5.0], DARK),                                                                  // boca cerrada
    ...sym([
      B('RightHead', [2.4, 29, -1], [4.4, 31.3, 0.7], C.EARC), B('RightHead', [2.85, 29.4, -1.12], [3.95, 30.8, -0.99], C.EARIN), // orejas
      ...(C.PATCH ? [B('RightHead', [0.7, 25.6, -3.68], [2.9, 28.0, -3.6], C.PATCH)] : []),                                     // manchas del panda
      B('RightHead', [1.2, 26.2, -3.72], [2.4, 27.6, -3.56], DARK), B('RightHead', [1.3, 27.0, -3.78], [1.7, 27.4, -3.71], WHITE), // ojos con brillo
      B('RightHead', [0.9, 25.4, -3.66], [2.6, 25.9, -3.56], C.CHEEK)                                                         // mejillas
    ]).map(b => ({ ...b, part: 'Head' }))
  ];
  const BODY = [
    B('Body', [-4.5, 11, -3.2], [4.5, 22.5, 2.8], C.BODYC), B('Body', [-4, 22.3, -2.8], [4, 23, 2.4], C.BODY3),
    B('Body', [-3.4, 11.5, -3.7], [3.4, 20.5, -3.2], TAN), B('Body', [-2.6, 12.5, -4.0], [2.6, 19, -3.7], TAN),                  // panza
    B('Body', [-2.2, 13.2, -4.4], [2.2, 16.4, -4.0], TAN2), B('Body', [-2.3, 16.3, -4.55], [2.3, 16.8, -4.0], LIP),              // bolsita
    B('Body', [-0.8, 11.5, 2.8], [0.8, 13, 3.6], C.TAILC)                                                                         // colita
  ];
  const ARM = sym([B('RightArm', [4.3, 14.2, -1.6], [7.1, 21.8, 1.6], C.ARMC), B('RightArm', [4.4, 13.4, -1.5], [7.0, 14.4, 1.5], FUR2), B('RightArm', [4.9, 13.3, -1.0], [6.5, 13.42, 1.0], PAD)]);
  const LEG = sym([B('RightLeg', [0.1, 6.2, -2.2], [3.9, 12, 2.2], C.LEGC), B('RightLeg', [0.2, 5, -2.2], [3.8, 6.4, 2.2], FUR2),
    B('RightLeg', [0.7, 4.88, -1.0], [3.3, 5.0, 1.5], PAD), B('RightLeg', [0.5, 4.88, -2.0], [1.3, 5.0, -1.4], PAD), B('RightLeg', [1.6, 4.88, -2.1], [2.4, 5.0, -1.5], PAD), B('RightLeg', [2.7, 4.88, -2.0], [3.5, 5.0, -1.4], PAD)]);
  const MODEL = [...HEAD, ...BODY, ...ARM, ...LEG];
  const LIDS = sym([B('RightHead', [1.1, 26.1, -3.8], [2.5, 27.7, -3.73], C.PATCH || FUR)]).map(b => ({ ...b, part: 'Head' }));
  const MOUTH = [B('Head', [-0.8, 23.25, -5.07], [0.8, 23.95, -5.0], '#3a1414')];
  const POUCH_COOKIE = [B('Body', [-0.9, 16.5, -4.35], [0.7, 17.1, -4.1], C.POUCHC || CK)];
  const cookie = (k) => { // galleta en la mano derecha; k = cuanto queda (1 entera .. 0). El panda come bambu y el polar un pescado.
    if (k <= 0.02) return [];
    if (C.FOOD === 'bamboo') { // tallo verde con nudos y una hoja arriba: se va acortando
      const x0 = 5.0, y0 = 10.6, L = 5.6 * k, out = [B('RightArm', [x0, y0, -2.25], [x0 + 0.8, y0 + L, -1.45], '#6fae3c')];
      for (let y = y0 + 1.4; y < y0 + L - 0.2; y += 1.6) out.push(B('RightArm', [x0 - 0.06, y, -2.31], [x0 + 0.86, y + 0.22, -1.39], '#4e8a2a'));
      if (k > 0.55) out.push(B('RightArm', [x0 + 0.8, y0 + L - 1.2, -1.95], [x0 + 2.0, y0 + L - 0.7, -1.75], '#8bcb52'));
      return out;
    }
    if (C.FOOD === 'fish') { // pescado plateado agarrado del medio: se come desde la cabeza, la cola queda al final
      const x0 = 4.2, w = 2.2 * k, out = [];
      if (w > 0.15) out.push(B('RightArm', [x0 + 2.2 - w, 12.0, -2.2], [x0 + 2.2, 13.4, -1.5], '#8fb4d2'), B('RightArm', [x0 + 2.2 - w, 12.0, -2.24], [x0 + 2.2, 12.35, -1.46], '#d9e6ef'));
      if (k > 0.85) out.push(B('RightArm', [x0 + 0.3, 12.85, -2.26], [x0 + 0.6, 13.15, -2.2], '#141416'));
      out.push(B('RightArm', [x0 + 2.2, 11.6, -2.0], [x0 + 2.9, 13.8, -1.7], '#5c84a6'));
      return out;
    }
    const w = 2.3 * k, x0 = 4.6, out = [B('RightArm', [x0, 11.6, -2.1], [x0 + w, 13.9, -1.6], CK), B('RightArm', [x0 + 0.1, 11.7, -1.6], [x0 + w - 0.1, 13.8, -1.45], CK2)];
    for (const [cx, cy] of [[0.4, 13.2], [1.3, 12.3], [0.9, 13.4], [1.8, 13.0], [0.5, 12.2]]) if (cx < w - 0.2) out.push(B('RightArm', [x0 + cx, cy, -2.16], [x0 + cx + 0.35, cy + 0.35, -2.08], CHIP));
    return out;
  };

  // ---- poses
  const sm = x => { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); };
  const lerpA = (a, b, k) => a.map((v, i) => v + (b[i] - v) * k);
  const SIT = { Head: [0, 0, 0], Body: [0, 0, 0], RightArm: [-18, -8, -12], LeftArm: [-18, 8, 12], RightForearm: [-30, 0, 0], LeftForearm: [-30, 0, 0],
    RightLeg: [-80, 12, 0], LeftLeg: [-80, -12, 0], RightShin: [0, 0, 0], LeftShin: [0, 0, 0] };
  const P = o => ({ ...SIT, ...o });
  const ik = (k, side) => side === 'R' ? { RightArm: IK[k][0], RightForearm: IK[k][1] } : { LeftArm: IK[k][0], LeftForearm: IK[k][1] };
  function track(keys, t) {
    let i = 0; while (i < keys.length - 2 && t >= keys[i + 1][0]) i++;
    const [t0, a] = keys[i], [t1, b] = keys[Math.min(i + 1, keys.length - 1)];
    const k = t1 > t0 ? sm((t - t0) / (t1 - t0)) : 1, out = {};
    for (const p of Object.keys(SIT)) out[p] = lerpA(a[p] || SIT[p], b[p] || SIT[p], k);
    return out;
  }
  const add = (pose, part, d) => { pose[part] = pose[part].map((v, i) => v + (d[i] || 0)); };
  const blink = t => (t % 3.3) < 0.14;
  const alive = (pose, t) => { // respira, mira un poco y ladea la cabeza
    add(pose, 'Head', [3 * Math.sin(t * 0.9), 10 * Math.sin(t * 0.55), 3 * Math.sin(t * 0.7)]);
    add(pose, 'RightLeg', [3 * Math.sin(t * 1.3), 0, 0]); add(pose, 'LeftLeg', [3 * Math.sin(t * 1.3 + 1.7), 0, 0]);
  };
  const out = (pose, t, extra = {}) => {
    const props = [...(extra.props || [])];
    if (extra.lids || blink(t)) props.push(...LIDS);
    if (extra.mouth) props.push(...MOUTH);
    if (!extra.noPouch) props.push(...POUCH_COOKIE);
    return { model: MODEL, scale: 0.42, pose, props, bob: 0.07 * Math.sin(t * 2.0) + (extra.bob || 0), root: extra.root, seat: [7.0, 24.6, -0.3] };
  };

  const MOUTHPOSE = P({ ...ik('mouth_R', 'R'), Head: [-6, 0, 0] }), MOUTH2 = P({ ...ik('mouth_R2', 'R'), Head: [-8, 0, 0] });
  const HOLD = P({ RightArm: [-55, -25, 10], RightForearm: [-55, 0, 0] });     // galleta en el pecho mientras mastica
  const POUCH = P({ ...ik('pouch_R', 'R'), Head: [22, 0, 0] });
  const SC = {
    idle(t) { const pose = P({}); alive(pose, t); return out(pose, t); },
    waving(t) {
      const a = P({ ...ik('wave_a', 'R'), Head: [0, -10, -12] }), b = P({ ...ik('wave_b', 'R'), Head: [0, -10, -12] });
      let pose;
      if (t < 0.6) pose = track([[0, P({})], [0.6, a]], t);
      else if (t < 3) pose = track([[0, a], [1, b]], (Math.sin((t - 0.6) * 9) + 1) / 2);
      else pose = track([[3, a], [3.8, P({})], [4.3, P({})]], t);
      return out(pose, t);
    },
    curious(t) {
      const tilt = P({ Head: [-8, 38, 22] }), other = P({ Head: [-4, -30, -16] });
      const pose = track([[0, P({})], [0.6, tilt], [2.0, tilt], [2.6, other], [3.6, other], [4.2, P({})], [4.6, P({})]], t);
      return out(pose, t);
    },
    pat(t) { // le da palmaditas en la cabeza al jugador
      const a = P({ ...ik('pat_L', 'L'), Head: [-6, 40, 12] }), b = P({ ...ik('pat_L2', 'L'), Head: [-6, 40, 12] });
      let pose;
      if (t < 0.7) pose = track([[0, P({})], [0.7, a]], t);
      else if (t < 2.9) pose = track([[0, a], [1, b]], (Math.sin((t - 0.7) * 11) + 1) / 2);
      else pose = track([[2.9, a], [3.7, P({})], [4.2, P({})]], t);
      return out(pose, t, { mouth: t > 0.8 && t < 2.9 && Math.sin(t * 6) > 0 });
    },
    // galleta (en el juego: 2 minutos comiendo con mordidas de vez en cuando y 1 minuto de espera; aqui va acelerado)
    cookie(t) {
      const BITES = [3.0, 5.6, 8.2], END = 9.4;
      let pose, left = 1, holding = t > 1.0 && t < END + 0.2;
      if (t < 1.0) pose = track([[0, P({})], [0.9, POUCH], [1.0, POUCH]], t);
      else if (t < 1.8) pose = track([[1.0, POUCH], [1.8, HOLD]], t);
      else {
        // entre mordidas la galleta queda en el pecho; en cada mordida sube a la boca
        let k = 0;
        for (const b of BITES) { const d = t - b; if (d > -0.5 && d < 0.6) k = Math.max(k, d < 0 ? sm((d + 0.5) / 0.5) : 1 - sm((d - 0.2) / 0.4)); }
        pose = track([[0, HOLD], [1, MOUTHPOSE]], k);
        if (t > END) pose = track([[END, HOLD], [END + 0.8, P({})], [END + 1.2, P({})]], t);
      }
      for (const b of BITES) if (t > b) left -= 0.3;
      if (t > END) left = 0;
      const chew = holding && t > 2.0 && t < END + 0.4;
      if (chew) { add(pose, 'Head', [2.5 * Math.sin(t * 13), 8 * Math.sin(t * 0.8), 0]); }
      const pose2 = pose; alive(pose2, t);
      return out(pose2, t, { props: holding ? cookie(left) : [], mouth: chew && Math.sin(t * 13) > 0.2, noPouch: t > 0.95 && t < END + 0.5 });
    },
    walking(t) { // el jugador camina y luego corre: se mece y se agarra
      const run = t > 3 ? sm((t - 3) / 0.5) : 0;
      const pose = P({}); alive(pose, t);
      const hold = P({ LeftArm: [-10, 0, -80], LeftForearm: [-25, 0, 0], RightArm: [-40, -10, 20], Head: [10, 20, 0] });
      for (const k of Object.keys(pose)) pose[k] = lerpA(pose[k], hold[k], run);
      return out(pose, t, { root: [10 * run, 0, 5 * Math.sin(t * 8) * (1 - run) + 6 * run], bob: 0.15 * Math.abs(Math.sin(t * (8 + 4 * run))) });
    }
  };
  return { SC, MODEL };
}
  const BEAR_SHOW = [['idle', 3], ['waving', 4.3], ['cookie', 10.6], ['curious', 4.6], ['pat', 4.2]];
  const BEAR_TOTAL = BEAR_SHOW.reduce((a, s) => a + s[1], 0);
  const BEARS = {};
  function bearAuto(t, kind = 'brown') {
    const BEAR = BEARS[kind] ||= bearScenes(BEAR_IK, BEAR_PAL[kind] || {}).SC;
    let x = ((t % BEAR_TOTAL) + BEAR_TOTAL) % BEAR_TOTAL;
    for (const [name, d] of BEAR_SHOW) { if (x < d) return BEAR[name](x); x -= d; }
    return BEAR.idle(0);
  }

  // ---------------------------------------------------------------- Ghost: fantasmita enojado con cuchillo junto a la cabeza. El mod tiene la misma pose (GhostAnim).
  const GHOST = (() => {

  const sm = x => { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); };
  const B = (part, f, t, color) => ({ part, from: f, to: t, color });
  // caja con esquinas redondeadas (3 cajas cruzadas)
  const RB = (part, f, t, color, r) => [
    B(part, [f[0] + r, f[1], f[2] + r], [t[0] - r, t[1], t[2] - r], color),
    B(part, [f[0], f[1] + r, f[2] + r], [t[0], t[1] - r, t[2] - r], color),
    B(part, [f[0] + r, f[1] + r, f[2]], [t[0] - r, t[1] - r, t[2]], color),
    B(part, [f[0] + r * 0.45, f[1] + r * 0.45, f[2] + r * 0.45], [t[0] - r * 0.45, t[1] - r * 0.45, t[2] - r * 0.45], color)];
  const hsh = (a, b, c) => { const x = Math.sin(a * 12.9898 + b * 78.233 + c * 37.719) * 43758.5453; return x - Math.floor(x); };
  const ICE = ['#effefe', '#e2f8fa', '#d3f1f5', '#c4e8ef'];
  const ice = (a, b, c, d = 0) => ICE[Math.min(3, Math.floor(hsh(a, b, c) * 3) + d)];
  // cabeza cubica con textura de pixeles (cuadritos de 2) en las 6 caras
  const HEAD = [B('Head', [-4, 22, -4], [4, 30, 4], ICE[1])];
  for (let i = 0; i < 4; i++) for (let j = 0; j < 4; j++) {
    const u = -4 + i * 2, v = 22 + j * 2;
    HEAD.push(B('Head', [u, v, -4.04], [u + 2, v + 2, -4], ice(i, j, 1)), B('Head', [u, v, 4], [u + 2, v + 2, 4.04], ice(i, j, 2, 1)),
      B('Head', [-4.04, v, u], [-4, v + 2, u + 2], ice(i, j, 3, 1)), B('Head', [4, v, u], [4.04, v + 2, u + 2], ice(i, j, 4)),
      B('Head', [u, 30, -4 + j * 2], [u + 2, 30.04, -2 + j * 2], ice(i, j, 5)), B('Head', [u, 21.96, -4 + j * 2], [u + 2, 22, -2 + j * 2], ICE[3]));
  }
  // sabana: un vuelo debajo de la cabeza con picos que cuelgan
  const SKIRT = [B('Body', [-4.6, 19.8, -4.6], [4.6, 22.2, 4.6], ICE[1]), B('Body', [-4.64, 21.2, -4.64], [4.64, 22.2, 4.64], ICE[0])];
  const ARMS = [B('RightArm', [4.4, 18.6, -1.4], [6.4, 21.6, 1.4], ICE[1]), B('RightArm', [5.4, 17.4, -1.1], [6.9, 19.0, 1.1], ICE[2]),
    B('LeftArm', [-6.4, 18.6, -1.4], [-4.4, 21.6, 1.4], ICE[1]), B('LeftArm', [-6.9, 17.4, -1.1], [-5.4, 19.0, 1.1], ICE[2])];
  const MODEL = [...HEAD, ...SKIRT, ...ARMS];
  // cuchillo en la manita derecha (hoja plateada, guarda oscura y mango de madera)
  const KNIFE = [
    B('RightArm', [6.95, 16.4, -0.45], [7.75, 19.0, 0.45], '#5a3520'), B('RightArm', [6.93, 17.0, -0.47], [7.77, 17.3, 0.47], '#3a2012'), B('RightArm', [6.93, 18.1, -0.47], [7.77, 18.4, 0.47], '#3a2012'),
    B('RightArm', [6.55, 19.0, -0.5], [8.15, 19.4, 0.5], '#2e2e36'),
    B('RightArm', [6.75, 19.4, -0.16], [8.15, 25.6, 0.16], '#d4d9e2'), B('RightArm', [6.73, 19.4, -0.18], [7.0, 25.6, 0.18], '#9aa1ad'), B('RightArm', [7.93, 19.4, -0.18], [8.17, 25.6, 0.18], '#ffffff'),
    B('RightArm', [6.75, 25.6, -0.16], [7.75, 26.6, 0.16], '#d4d9e2'), B('RightArm', [6.75, 26.6, -0.16], [7.25, 27.4, 0.16], '#d4d9e2')];
  const flaps = t => { // picos del borde que se mueven como tela
    const out = [];
    for (let k = 0; k < 16; k++) {
      const side = Math.floor(k / 4), i = k % 4, a = -4.6 + i * 2.3, L = (i % 2 ? 1.1 : 2.0) + 0.45 * Math.sin(t * 3 + k * 1.3), y1 = 19.9, y0 = y1 - L, c = ice(k, 0, 9, 1);
      if (side === 0) out.push(B('Body', [a, y0, -4.6], [a + 2.3, y1, -3.6], c)); if (side === 1) out.push(B('Body', [a, y0, 3.6], [a + 2.3, y1, 4.6], c));
      if (side === 2) out.push(B('Body', [-4.6, y0, a], [-3.6, y1, a + 2.3], c)); if (side === 3) out.push(B('Body', [3.6, y0, a], [4.6, y1, a + 2.3], c));
    }
    return out;
  };
  const Z = -4.06, EYE = '#0d0d12', PINK = '#f4b6cf', MOUTH = '#0d0d12', TONGUE = '#ef7f9f';
  const sq = (ex, y0, y1, w) => B('Head', [ex - w, y0, Z - 0.06], [ex + w, y1, Z], EYE);
  const shine = (ex, y) => B('Head', [ex - 0.9, y - 0.7, Z - 0.09], [ex - 0.2, y, Z - 0.06], '#ffffff');
  // ojos enojados: cuadrados con cejas inclinadas hacia adentro (y la esquina de adentro cortada)
  const brow = (ex, y) => { const sg = ex < 0 ? 1 : -1; return [0, 1, 2].map(k => { const x = ex - sg * 1.35 + sg * k * 0.9; const yy = y + 0.8 - k * 0.4; return B('Head', [Math.min(x, x + sg * 0.95), yy, Z - 0.08], [Math.max(x, x + sg * 0.95), yy + 0.55, Z], EYE); }); };
  const cut = (ex, y) => { const sg = ex < 0 ? 1 : -1, xi = ex + sg * 1.15; return B('Head', [Math.min(xi, xi - sg * 0.8), y - 0.7, Z - 0.07], [Math.max(xi, xi - sg * 0.8), y + 0.02, Z - 0.05], ICE[0]); };
  const eyeOpen = ex => [sq(ex, 25.0, 27.0, 1.15), cut(ex, 27.0), B('Head', [ex - 0.5, 25.5, Z - 0.09], [ex + 0.05, 26.05, Z - 0.06], '#ffffff'), ...brow(ex, 27.0)];
  const eyeMad = ex => [sq(ex, 25.3, 26.5, 1.2), cut(ex, 26.5), ...brow(ex, 26.6)];
  const eyeBig = ex => [sq(ex, 24.6, 28.0, 1.45), B('Head', [ex - 0.9, 27.1, Z - 0.09], [ex - 0.2, 27.8, Z - 0.06], '#ffffff')];
  const eyeShut = ex => [B('Head', [ex - 1.2, 25.6, Z - 0.06], [ex + 1.2, 26.2, Z], EYE), ...brow(ex, 26.6)];
  const eyeHalf = ex => [sq(ex, 25.0, 26.2, 1.15), ...brow(ex, 26.4)];
  const EYES = { open: [...eyeOpen(-2.1), ...eyeOpen(2.1)], big: [...eyeBig(-2.1), ...eyeBig(2.1)], happy: [...eyeMad(-2.1), ...eyeMad(2.1)], shut: [...eyeShut(-2.1), ...eyeShut(2.1)], half: [...eyeHalf(-2.1), ...eyeHalf(2.1)] };
  const CHEEKS = [];
  // marca de enojo (la cruz roja de los animes) en la esquina de la frente
  const ANGER = [[0, 0.5], [0.5, 0], [0, -0.5], [-0.5, 0]].map(([dx, dy]) => B('Head', [2.6 + dx * 1.2 - 0.35, 28.6 + dy * 1.2 - 0.35, Z - 0.1], [2.6 + dx * 1.2 + 0.35, 28.6 + dy * 1.2 + 0.35, Z - 0.04], '#e0262f'))
    .concat([B('Head', [2.6 - 0.9, 28.45, Z - 0.1], [2.6 + 0.9, 28.75, Z - 0.04], '#e0262f'), B('Head', [2.45, 27.7, Z - 0.1], [2.75, 29.5, Z - 0.04], '#e0262f')]);
  const MOUTHS = {
    smile: [B('Head', [-0.6, 23.45, Z - 0.06], [0.6, 23.85, Z], MOUTH), B('Head', [-1.0, 23.05, Z - 0.06], [-0.55, 23.5, Z], MOUTH), B('Head', [0.55, 23.05, Z - 0.06], [1.0, 23.5, Z], MOUTH)],
    open: [B('Head', [-1.1, 22.6, Z - 0.06], [1.1, 24.1, Z], MOUTH), B('Head', [-0.95, 23.6, Z - 0.08], [-0.45, 24.1, Z - 0.06], '#ffffff'), B('Head', [0.45, 23.6, Z - 0.08], [0.95, 24.1, Z - 0.06], '#ffffff'),
      B('Head', [-0.25, 22.6, Z - 0.08], [0.25, 23.1, Z - 0.06], '#ffffff')],
    o: [B('Head', [-0.55, 22.8, Z - 0.06], [0.55, 24.0, Z], MOUTH)],
    sleep: [B('Head', [-0.4, 23.4, Z - 0.06], [0.4, 23.8, Z], MOUTH)]
  };
  // cola de humo oscuro (morado), sale de debajo de la sabana y se mece
  const TAILC = ['#7a66b6', '#6a57a2', '#5b4a8e', '#4d3f7a', '#403466', '#342a55'];
  const tail = t => {
    const out = []; let x = 0, z = 0.4, y = 20.4;
    for (let i = 0; i < 6; i++) {
      const w = 3.8 - i * 0.42, h = 2.5;
      x += 0.55 + 0.55 * Math.sin(t * 2.2 - i * 0.8) * (0.4 + i * 0.25); z += 0.8 + 0.3 * Math.sin(t * 1.7 - i * 0.7);
      y -= 1.85;
      out.push(B('Body', [x - w / 2, y - h / 2, z - w / 2], [x + w / 2, y + h / 2, z + w / 2], TAILC[i]));
      out.push(B('Body', [x - w / 2 - 0.05, y + h / 2 - 0.6, z - w / 2 - 0.05], [x + w / 2 + 0.05, y + h / 2, z - w / 2 + 0.6], TAILC[Math.max(0, i - 1)]));
    }
    return out;
  };
  const hash = n => { const x = Math.sin(n * 127.1) * 43758.5453; return x - Math.floor(x); };
  // chispitas blancas de vez en cuando (pocas)
  const sparkles = (t, many) => {
    const out = [], n = many ? 7 : 3;
    for (let k = 0; k < n; k++) {
      const per = many ? 1.1 : 3.2, ph = (t / per + hash(k + 3)) , cyc = Math.floor(ph), u = ph - cyc;
      if (!many && u > 0.4) continue;
      const g = many ? u : u / 0.4, a = hash(cyc * 7 + k) * 6.28, r = 7 + hash(cyc * 3 + k) * 3;
      const x = Math.cos(a) * r, z = Math.sin(a) * r * 0.7, y = 14 + hash(cyc * 11 + k) * 16 + g * 5, s = 0.55 * Math.sin(g * Math.PI);
      if (s > 0.05) out.push(B('Body', [x - s, y - s, z - s], [x + s, y + s, z + s], g < 0.5 ? '#ffffff' : '#dfe8ff'));
    }
    return out;
  };
  const zzz = t => { // Z que suben al dormir
    const out = [];
    for (let k = 0; k < 2; k++) {
      const u = ((t * 0.45) + k * 0.5) % 1, s = 0.5 + u * 0.7, x = 4 + u * 4, y = 31 + u * 8, a = Math.sin(u * Math.PI);
      if (a < 0.15) continue;
      const c = u < 0.6 ? '#ffffff' : '#d6defa', z = -1;
      out.push(B('Head', [x - 1.4 * s, y + 1.2 * s, z], [x + 1.4 * s, y + 1.7 * s, z + 0.4], c), B('Head', [x - 1.4 * s, y - 1.7 * s, z], [x + 1.4 * s, y - 1.2 * s, z + 0.4], c),
        ...[-1, 0, 1].map(j => B('Head', [x - j * 0.75 * s - 0.4 * s, y + j * 0.75 * s - 0.4 * s, z], [x - j * 0.75 * s + 0.4 * s, y + j * 0.75 * s + 0.4 * s, z + 0.4], c)));
    }
    return out;
  };

  const BASE = { Head: [0, 0, 0], Body: [0, 0, 0], RightArm: [-8, 0, -14], LeftArm: [-8, 0, 14], RightForearm: [-10, 0, 0], LeftForearm: [-10, 0, 0], RightLeg: [0, 0, 0], LeftLeg: [0, 0, 0], RightShin: [0, 0, 0], LeftShin: [0, 0, 0] };
  const add = (p, k, d) => { p[k] = p[k].map((v, i) => v + (d[i] || 0)); };
  const blinkAt = t => { const c = t % 3.7; return c < 0.13 || (Math.floor(t / 3.7) % 3 === 1 && c > 0.3 && c < 0.42); };
  // estado comun: flota, se mece, aletea los bracitos
  function frame(t, o = {}) {
    const pose = JSON.parse(JSON.stringify(BASE));
    const fl = o.calm ? 0.45 : 1;
    add(pose, 'RightArm', [6 * Math.sin(t * 2.6) * fl, 0, -6 * Math.sin(t * 2.6 + 0.6) * fl]);
    add(pose, 'LeftArm', [6 * Math.sin(t * 2.6 + 1.2) * fl, 0, 6 * Math.sin(t * 2.6 + 1.8) * fl]);
    add(pose, 'Head', [2 * Math.sin(t * 1.3), 4 * Math.sin(t * 0.7), 3 * Math.sin(t * 0.9)]);
    for (const k in o.pose || {}) add(pose, k, o.pose[k]);
    const eyes = o.eyes || (blinkAt(t) ? 'shut' : 'open');
    const props = [...EYES[eyes], ...CHEEKS, ...MOUTHS[o.mouth || 'smile'], ...flaps(t * (o.calm ? 0.55 : 1)), ...KNIFE, ...sparkles(t, o.many), ...(o.zzz ? zzz(t) : [])];
    const bob = (o.calm ? 0.35 : 0.7) * Math.sin(t * 2.0) + (o.bob || 0);
    const root = [(o.root || [0, 0, 0])[0], (o.root || [0, 0, 0])[1], 4 * Math.sin(t * 1.1) * fl + (o.root || [0, 0, 0])[2]];
    return { model: MODEL, scale: 0.66 * (o.k || 1), pose, props, bob, root, seat: [9.0, 21.4, 1.2] };
  }
  const SC = {
    idle: t => frame(t),
    look: t => { // mira alrededor, ladea la cabeza y luego mira al jugador
      const keys = [[0, [0, 0, 0]], [0.6, [-6, 42, 14]], [1.6, [-6, 42, 14]], [2.2, [4, -18, -10]], [2.9, [4, -18, -10]], [3.5, [-4, -46, 10]], [4.8, [-4, -46, 10]], [5.4, [0, 0, 0]]];
      let i = 0; while (i < keys.length - 2 && t >= keys[i + 1][0]) i++;
      const [t0, a] = keys[i], [t1, b] = keys[i + 1], k = sm((t - t0) / (t1 - t0)), h = a.map((v, j) => v + (b[j] - v) * k);
      const atPlayer = t > 3.6 && t < 4.8;
      const f = frame(t, { pose: { Head: h }, eyes: atPlayer && t > 4.0 ? 'happy' : undefined }); if (atPlayer && t > 4.0) f.props.push(...ANGER); return f;
    },
    happy: t => { // se enoja: tiembla, salta y da cuchilladas al aire, con la marca roja
      const on = sm(t / 0.3) * sm((3.6 - t) / 0.4), stab = Math.max(0, Math.sin(t * 9)) * on, hop = Math.abs(Math.sin(t * Math.PI * 2.2)) * on;
      const f = frame(t, { eyes: 'happy', mouth: 'open', bob: 1.6 * hop, k: 1 + 0.05 * Math.sin(t * 17) * on, many: false,
        pose: { RightArm: [-95 * stab - 10, 0, -10], LeftArm: [-30 * on, 0, 30], Head: [6 * on, 6 * Math.sin(t * 31) * on, 0] }, root: [8 * on, 0, 4 * Math.sin(t * 27) * on] });
      if (on > 0.3) f.props.push(...ANGER);
      return f;
    },
    sleepy: t => { // le da sueno, cabecea, se duerme un ratito y se despierta
      const d = sm(t / 1.6), wake = t > 6.0 ? sm((t - 6.0) / 0.5) : 0, s = d * (1 - wake);
      const nod = t > 1.0 && t < 2.2 ? 8 * Math.sin((t - 1.0) / 1.2 * Math.PI) * (t < 1.6 ? 1 : 0.6) : 0;
      const eyes = t < 0.8 ? 'open' : t < 1.9 ? (Math.sin(t * 9) > 0.6 ? 'shut' : 'half') : t < 6.1 ? 'shut' : t < 6.4 ? 'big' : 'open';
      const shake = t > 6.0 && t < 6.6 ? 9 * Math.sin((t - 6.0) * 30) * (1 - (t - 6.0) / 0.6) : 0;
      return frame(t, { calm: s > 0.5, eyes, mouth: eyes === 'shut' ? 'sleep' : eyes === 'big' ? 'o' : 'smile', zzz: t > 2.2 && t < 6.0, root: [16 * s + nod, 0, -5 * s],
        pose: { Head: [4 * s, shake, 5 * s], RightArm: [10 * s, 0, 8 * s], LeftArm: [10 * s, 0, -8 * s] }, bob: -0.8 * s });
    }
  };
  // el jugador salta: se queda un pelito atras, abre los ojos y rebota al caer
  const JUMPS = [0.5, 2.1], JD = 0.6, JH = 9;
  const jumpY = t => { let y = 0; for (const a of JUMPS) { const u = (t - a) / JD; if (u > 0 && u < 1) y = JH * 4 * u * (1 - u); } return y; };
  SC.jump = t => {
    let land = 0, air = false;
    for (const a of JUMPS) { const d = t - a - JD; if (d > 0 && d < 0.7) land = Math.max(land, Math.exp(-d * 6) * Math.sin(d * 16)); if (t > a && t < a + JD) air = true; }
    const lag = jumpY(t - 0.09) - jumpY(t);
    return frame(t, { eyes: air ? 'big' : land > 0.2 ? 'happy' : undefined, mouth: air ? 'o' : 'smile', bob: jumpY(t) + lag * 0.8 - 1.6 * land, k: 1 + 0.06 * land,
      pose: { RightArm: air ? [-70, 0, -30] : [0, 0, 0], LeftArm: air ? [-70, 0, 30] : [0, 0, 0] }, root: [air ? -8 : 6 * land, 0, 0] });
  };
  SC.walk = t => { const st = Math.sin(t * 7.5); return frame(t, { bob: 0.5 * Math.abs(st), root: [4, 0, 5 * st], pose: { Head: [0, -10 * Math.sin(t * 0.9), 0] } }); };
  const PLAYER = { jump: t => ({ Root: [0, jumpY(t), 0], RightArm: [-20 * Math.sin(Math.min(1, jumpY(t) / JH) * 3.14), 0, 6], LeftArm: [-20 * Math.sin(Math.min(1, jumpY(t) / JH) * 3.14), 0, -6] }),
    walk: t => { const sw = Math.sin(t * 7.5); return { RightArm: [-30 * sw, 0, 0], LeftArm: [30 * sw, 0, 0], RightLeg: [30 * sw, 0, 0], LeftLeg: [-30 * sw, 0, 0], Body: [0, 4 * sw, 0] }; } };
  const SHOW = [['idle', 6], ['look', 5.6], ['happy', 3.8], ['sleepy', 7.4]]; // en la tienda el jugador no se mueve: sin caminar ni saltar
  const TOTAL = SHOW.reduce((a, s) => a + s[1], 0);
  function ghostAuto(t) { let x = ((t % TOTAL) + TOTAL) % TOTAL; for (const [n, d] of SHOW) { if (x < d) return SC[n](x); x -= d; } return SC.idle(0); }
  function playerAuto(t) { let x = ((t % TOTAL) + TOTAL) % TOTAL; for (const [n, d] of SHOW) { if (x < d) return PLAYER[n] ? PLAYER[n](x) : {}; x -= d; } return {}; }
  return { ghostAuto };
  })();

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
    // Variante del emote (Rock Paper Scissors): al azar cada vez que empieza (y en cada repeticion de la vista previa).
    variantAt(t) {
      const e = this.emote; if (!e || !(e.variants > 1)) return 0;
      if (this.variant != null) return this.variant;
      const cyc = e.loop ? 0 : Math.floor(Math.max(0, t) / (e.dur + 0.6));
      if (this._vc !== cyc || this._ve !== e) { this._vc = cyc; this._ve = e; this._vv = Math.floor(Math.random() * e.variants); }
      return this._vv;
    }
    start() { clearTimeout(this.raf); const tick = () => { const idle = document.hidden || (window.BONTH_GAME && !document.hasFocus()); if (!idle && this.c.isConnected && this.c.getClientRects().length) this.draw(); this.raf = setTimeout(tick, idle ? 1500 : 50); }; tick(); }
    stop() { clearTimeout(this.raf); }

    draw(now = performance.now(), fixed) {
      // noSkin: este muñeco va con la skin de Bonth aunque la cuenta tenga skin (se elige en la tienda)
      if (this.noSkin && SK) { const keep = SK; SK = null; try { return this.draw(now, fixed); } finally { SK = keep; } }
      const t = (now - this.t0) / 1000;
      if (this.auto && !this.drag && fixed === undefined) this.yaw += 0.006;
      const { c, g } = this, W = c.width, H = c.height;
      g.clearRect(0, 0, W, H);
      const pose = (this.poseFn ? this.poseFn(t) : emotePose(this.emote, t)) || {}; // poseFn: pose del jugador hecha a mano (vista previa del Kart Mini-Me)
      const S = SK || DEF;
      // Mini-Me: copia de la skin del jugador (35-40%) sentada en el hombro derecho; this.mini(t) da su pose
      const bearIt = this.items.find(i => i.bear || (i.cubes || []).some(isBearMark)), wantBear = !!bearIt,
        bearKind = bearIt ? (typeof bearIt.bear === 'string' ? bearIt.bear : (bearIt.cubes || []).map(bearOf).find(Boolean) || 'brown') : null, wantGhost = !wantBear && this.items.some(i => i.ghost || (i.cubes || []).some(isGhostMark)), wantMini = !wantBear && !wantGhost && this.items.some(i => i.mini || (i.cubes || []).some(isMiniMark));
      const MI = S && (this.mini || wantMini || wantBear || wantGhost) ? (this.mini ? this.mini(t) : wantBear ? bearAuto(t, bearKind) : wantGhost ? GHOST.ghostAuto(t) : miniAuto(t, S)) : null;
      const miniBoxes = MI ? [...(MI.model ? MI.model.flatMap(b => halves({ ...b, mini: 1 }).map(h => ({ ...h, mini: 1 }))) : S.man.map(b => ({ ...b, mini: 1 }))), ...(MI.props || []).flatMap(q => halves({ ...q, mini: 1 }).map(h => ({ ...h, mini: 1 })))] : [];
      // los cubos de los cosmeticos se preparan una vez (no en cada cuadro): solo cambian si cambian los cosmeticos o la skin
      if (this._ik !== this.items || this._iS !== S) { this._ik = this.items; this._iS = S; this._ib = this.items.flatMap(i => (i.cubes || []).filter(q => !isMiniMark(q)).flatMap(q => i.slot === 'cape' ? [{ ...slimFit(q), cl: 1 }] : (q.poly ? [q] : halves(slimFit(q))))); }
      const boxes = [...miniBoxes, ...(this.mannequin ? (S ? S.man : MAN).filter(b => !this.headOnly || b.part === 'Head') : []), ...this._ib, ...ballBoxes(pose), ...propBoxes(this.emote, pose, this.variantAt(t))];
      const k = H / this.focus.size, cam = this.focus.cam || 90, faces = [];
      // Las capas cuelgan inclinadas hacia atras desde los hombros (mas separadas abajo), con un vaiven suave; en un emote se levantan mas.
      const capeA = (9 + (this.emote ? 7 : 0) + 1.6 * Math.sin(t * 1.7)) * D2R, cs = Math.cos(capeA), sn = Math.sin(capeA);
      const capeRot = v => { const dy = v[1] - 24, dz = v[2] - 2; return [v[0], 24 + dy * cs + dz * sn, 2 + dz * cs - dy * sn]; };
      const SC = MI ? MI.scale || 0.38 : 1, SEAT = MI ? MI.seat || [7.0, 24.75, -0.4] : null;
      const rotP = (v, p, pv) => { v = [v[0] - pv[0], v[1] - pv[1], v[2] - pv[2]]; v = rz(ry(rx(v, -p[0] * D2R), -p[1] * D2R), p[2] * D2R); return [v[0] + pv[0], v[1] + pv[1], v[2] + pv[2]]; };
      const miniPlace = (v, part, seg) => {
        const mp = MI.pose;
        if (seg && JOINT[part]) { const j = JOINT[part], q = mp[j[3]]; if (q) v = rotP(v, q, j); }
        const p = mp[part]; if (p) v = rotP(v, p, (MI.piv && MI.piv[part]) || PIV[part]);
        if (MI.xf) return MI.xf([v[0], v[1] - 12, v[2]], part); // el mini y su vehiculo van por su cuenta en el mundo (Kart Mini-Me)
        // cadera del mini en el origen, giro de todo el cuerpo (root: inclinacion), escala y al hombro
        v = [v[0], v[1] - 12, v[2]];
        if (MI.root) v = rz(ry(rx(v, -MI.root[0] * D2R), -MI.root[1] * D2R), MI.root[2] * D2R);
        v = [v[0] * SC + SEAT[0], v[1] * SC + SEAT[1] + (MI.bob || 0), v[2] * SC + SEAT[2]];
        // sigue al torso del jugador
        const bp = pose.Body; if (bp) v = rotP(v, bp, PIV.Body);
        if (pose.Waist) v = rotP(v, pose.Waist, [0, 12, 0]);
        if (pose.RootR) v = rotP(v, pose.RootR, [0, 12, 0]);
        return v;
      };
      const miniN = (n, part, seg) => {
        const mp = MI.pose;
        if (seg && JOINT[part]) { const q = mp[JOINT[part][3]]; if (q) n = rz(ry(rx(n, -q[0] * D2R), -q[1] * D2R), q[2] * D2R); }
        const p = mp[part]; if (p) n = rz(ry(rx(n, -p[0] * D2R), -p[1] * D2R), p[2] * D2R);
        if (MI.xfN) return rx(ry(MI.xfN(n, part), this.yaw), this.pitch);
        if (MI.root) n = rz(ry(rx(n, -MI.root[0] * D2R), -MI.root[1] * D2R), MI.root[2] * D2R);
        const bp = pose.Body; if (bp) n = rz(ry(rx(n, -bp[0] * D2R), -bp[1] * D2R), bp[2] * D2R);
        const wq = pose.Waist; if (wq) n = rz(ry(rx(n, -wq[0] * D2R), -wq[1] * D2R), wq[2] * D2R);
        const rq = pose.RootR; if (rq) n = rz(ry(rx(n, -rq[0] * D2R), -rq[1] * D2R), rq[2] * D2R);
        return rx(ry(n, this.yaw), this.pitch);
      };
      const place = (v, part, cl, seg, mini) => {
        if (mini) return miniPlace(v, part, seg);
        if (cl) v = capeRot(v);
        const p = pose[part];
        if (seg && JOINT[part]) { const j = JOINT[part], q = pose[j[3]]; if (q) { v = [v[0] - j[0], v[1] - j[1], v[2] - j[2]]; v = rz(ry(rx(v, -q[0] * D2R), -q[1] * D2R), q[2] * D2R); v = [v[0] + j[0], v[1] + j[1], v[2] + j[2]]; } }
        if (p) { const pv = PIV[part]; v = [v[0] - pv[0], v[1] - pv[1], v[2] - pv[2]]; v = rz(ry(rx(v, -p[0] * D2R), -p[1] * D2R), p[2] * D2R); v = [v[0] + pv[0], v[1] + pv[1], v[2] + pv[2]]; }
        // emote con pista Waist: el torso (con cabeza y brazos) se dobla desde la cadera
        const wa = pose.Waist; if (wa && UPPER[part]) v = rotP(v, wa, [0, 12, 0]);
        // emote con pista RootR: todo el cuerpo gira alrededor de la cadera (montado en el toro)
        const rr = pose.RootR; if (rr && part !== 'World') v = rotP(v, rr, [0, 12, 0]);
        // emote con pista Root: mueve todo el cuerpo (en pixeles), p. ej. un salto; lo de 'World' (una pelota) se queda en su sitio
        const rt = pose.Root; if (rt && part !== 'World') v = [v[0] + rt[0], v[1] + rt[1], v[2] + rt[2]];
        return v;
      };
      // Alas: aletean desde su bisagra en la espalda (como en el juego).
      const wA = (9 + 7 * Math.sin(t * 2.3)) * D2R;
      const wing = (v, sd) => { const a = sd * wA, dx = v[0] - sd, dz = v[2] - 2.2; return [sd + dx * Math.cos(a) - dz * Math.sin(a), v[1], 2.2 + dx * Math.sin(a) + dz * Math.cos(a)]; };
      const view = (v) => { v = [v[0] - (this.focus.cx || 0), v[1] - this.focus.cy, v[2] - (this.focus.cz || 0)]; return rx(ry(v, this.yaw), this.pitch); };
      const viewN = (n, part, seg) => { const p = pose[part]; if (seg && JOINT[part]) { const q = pose[JOINT[part][3]]; if (q) n = rz(ry(rx(n, -q[0] * D2R), -q[1] * D2R), q[2] * D2R); } if (p) n = rz(ry(rx(n, -p[0] * D2R), -p[1] * D2R), p[2] * D2R); const wa = pose.Waist; if (wa && UPPER[part]) n = rz(ry(rx(n, -wa[0] * D2R), -wa[1] * D2R), wa[2] * D2R); const rr = pose.RootR; if (rr && part !== 'World') n = rz(ry(rx(n, -rr[0] * D2R), -rr[1] * D2R), rr[2] * D2R); return rx(ry(n, this.yaw), this.pitch); };
      const NC = new Map(); // normales por parte y cara (iguales para todos los cubos de esa parte en este cuadro)
      for (const b of boxes) {
        if (b.win) { const r = now % b.win[0]; let ok = false; for (let i = 1; i + 1 < b.win.length; i += 2) if (r >= b.win[i] && r < b.win[i + 1]) ok = true; if (!ok) continue; } // solo en su momento (Duck Hat)
        if (b.poly) { // malla lisa: cuadrilatero con degradado de color por vertice
          if (b.an > 1 && b.af !== Math.floor(now / (b.ad || 125)) % b.an) continue; // animada: solo el cuadro actual
          const ang = (b.spin || 0) * (now / 1000) * D2R, bobY = (b.bob || b.b || 0) * Math.sin(now / 1000 * 2.618);
          const sd = b.wing ? (b.poly[0] + b.poly[3] + b.poly[6] + b.poly[9] >= 0 ? 1 : -1) : 0;
          const q = [0, 1, 2, 3].map(i => { let v = [b.poly[i * 3], b.poly[i * 3 + 1], b.poly[i * 3 + 2]]; if (sd) v = wing(v, sd); if (ang) v = ry(v, ang); if (bobY) v = [v[0], v[1] + bobY, v[2]]; return view(place(v, b.part, b.cl, polySeg(b))); });
          const e1 = [q[1][0] - q[0][0], q[1][1] - q[0][1], q[1][2] - q[0][2]], e2 = [q[3][0] - q[0][0], q[3][1] - q[0][1], q[3][2] - q[0][2]];
          faces.push({ vs: q, z: (q[0][2] + q[1][2] + q[2][2] + q[3][2]) / 4, late: 0, light: 1, rect: null, grad: b.pc.map(hex), fill: null, e1, e2, cl: b.cl, pa: b.pa || null, glow: !!b.glow });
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
          // primero dos esquinas opuestas y la normal: si la cara mira hacia otro lado no se calculan las otras dos (mucho mas rapido)
          const raw = f.v(bb), tv = v => { if (ang) v = ry(v, ang); if (bobY) v = [v[0], v[1] + bobY, v[2]]; return view(place(v, b.part, b.cl, b.seg, b.mini)); };
          const v0 = tv(raw[0]), v2 = tv(raw[2]);
          let n; if (b.mini || ang) n = b.mini ? miniN(f.n, b.part, b.seg) : viewN(ry(f.n, ang), b.part, b.seg); else { const nk = b.part + (b.seg ? '|s' : '') + fi; n = NC.get(nk); if (!n) { n = viewN(f.n, b.part, b.seg); NC.set(nk, n); } }
          const cx = (v0[0] + v2[0]) / 2, cy = (v0[1] + v2[1]) / 2, cz = (v0[2] + v2[2]) / 2;
          if (n[0] * (0 - cx) + n[1] * (0 - cy) + n[2] * (-cam - cz) <= 0) continue; // cara que mira hacia otro lado
          const vs = [v0, tv(raw[1]), v2, tv(raw[3])];
          const light = 0.5 + 0.5 * Math.max(0, n[0] * L[0] + n[1] * L[1] + n[2] * L[2]);
          const ci = b.img && fi === 1 ? capeImg(b.img) : null;
          faces.push({ vs, z: cz - late * 0.45 - (b.over ? 0.6 : 0), late, light, ci, cf: ci ? Math.floor(now / ci.ms) % ci.n : 0, rect: b.tex && S ? texRect(b.tex, fi, b.half) : null, rgb: [Math.round(col[0] * light), Math.round(col[1] * light), Math.round(col[2] * light)] });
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
      const sk = S && S.px ? S : null;
      const PV = [[0, 0], [1, 0], [1, 1], [0, 1]];
      const tri = (f, A, Bv, Cv, ia, ib, ic) => { // A,Bv,Cv: [sx, sy, 1/w]; ia.. indices de esquina (0..3)
        const minX = Math.max(0, Math.floor(Math.min(A[0], Bv[0], Cv[0]))), maxX = Math.min(bw - 1, Math.ceil(Math.max(A[0], Bv[0], Cv[0])));
        const minY = Math.max(0, Math.floor(Math.min(A[1], Bv[1], Cv[1]))), maxY = Math.min(bh - 1, Math.ceil(Math.max(A[1], Bv[1], Cv[1])));
        const den = (Bv[1] - Cv[1]) * (A[0] - Cv[0]) + (Cv[0] - Bv[0]) * (A[1] - Cv[1]);
        if (Math.abs(den) < 1e-9) return;
        const bias = 1 + 0.005 * f.late, EPS = -0.0006;
        // por fila solo se recorre el tramo que de verdad cae dentro del triangulo (antes toda la caja: el doble de trabajo)
        const a0 = (Bv[1] - Cv[1]) / den, b0 = (Cv[0] - Bv[0]) / den, a1 = (Cv[1] - A[1]) / den, b1 = (A[0] - Cv[0]) / den, a2 = -a0 - a1;
        for (let y = minY; y <= maxY; y++) {
          const Y = y + 0.5, d0 = b0 * (Y - Cv[1]) - a0 * Cv[0], d1 = b1 * (Y - Cv[1]) - a1 * Cv[0], d2 = 1 - d0 - d1;
          let lo = minX + 0.5, hi = maxX + 0.5, ok = true;
          for (const [a, d] of [[a0, d0], [a1, d1], [a2, d2]]) {
            if (Math.abs(a) < 1e-12) { if (d < EPS) { ok = false; break; } continue; }
            const xc = (EPS - d) / a; if (a > 0) { if (xc > lo) lo = xc; } else if (xc < hi) hi = xc;
          }
          if (!ok || lo > hi) continue;
          const xs = Math.max(minX, Math.ceil(lo - 0.5 - 1e-9)), xe = Math.min(maxX, Math.floor(hi - 0.5 + 1e-9));
          for (let x = xs; x <= xe; x++) {
          const X = x + 0.5;
          const l0 = a0 * X + d0, l1 = a1 * X + d1, l2 = 1 - l0 - l1;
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
          if (f.pa) { // luz / vidrio: se mezcla con lo de atras y no tapa lo que venga despues
            const a = (w0 * f.pa[ia] + w1 * f.pa[ib] + w2 * f.pa[ic]) / ws, p = o * 4, ia2 = 1 - a;
            px[p] = px[p] * ia2 + r * a; px[p + 1] = px[p + 1] * ia2 + gg * a; px[p + 2] = px[p + 2] * ia2 + bl * a; px[p + 3] = Math.max(px[p + 3], Math.round(255 * Math.min(1, a * 2.2)));
            continue;
          }
          zb[o] = iw; const p = o * 4; px[p] = r; px[p + 1] = gg; px[p + 2] = bl; px[p + 3] = 255;
          }
        }
      };
      // lo transparente (rayos de luz) al final y de atras para adelante
      faces.sort((a, b) => (a.pa ? 1 : 0) - (b.pa ? 1 : 0) || (a.pa ? b.z - a.z : 0));
      for (const f of faces) {
        if (f.grad && f.glow) { /* brilla sola: sin sombreado */ } else
        if (f.grad) {
          // luz segun la orientacion de la cara (igual que antes)
          const e1 = f.e1, e2 = f.e2; const nn = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]];
          const nl = Math.hypot(nn[0], nn[1], nn[2]) || 1, lt = 0.66 + 0.34 * Math.abs((nn[0] * L[0] + nn[1] * L[1] + nn[2] * L[2]) / nl);
          f.grad = f.grad.map(c => c.map(x => Math.max(0, Math.min(255, Math.round(x * lt)))));
        } else if (f.rect && !sk) f.rect = null;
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
  // Con la skin de la cuenta si ya se cargo (en el launcher); si no, con la skin de Bonth (la web no carga skins de cuenta).
  // Miniaturas que ya estan en pantalla: al cargar la skin de la cuenta se rehacen con ella (url -> como volver a hacerla).
  const ISSUED = new Map();
  const track = (url, fn) => { if (ISSUED.size > 600) ISSUED.clear(); ISSUED.set(url, fn); return url; };
  function thumb(item, size = 120) { return track(thumbWhite(item, size), () => thumb(item, size)); }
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
    const mini = item.mini || item.bear || (item.cubes || []).some(isMiniMark);
    if (mini) focus = { cx: 3.4, cy: 26.2, size: 15 };
    if (item.ghost || (item.cubes || []).some(isGhostMark)) focus = { cx: 5.0, cy: 28.2, size: 20 };
    const v = new Viewer(cv, { auto: false, ss: 1.4, yaw: back || cape ? 3.14 + 0.55 : item.view === 'back' ? 3.14 + 0.45 : mini ? 0.62 : 0.55, focus, headOnly: head, mannequin: !(item.slot === 'gloves' || item.slot === 'shoes') });
    if (head) v.pitch = /^halo/.test(item.id) ? 0.42 : 0.26;
    v.set({ items: [item], aura: item.particle ? item.color : null });
    v.draw(mini ? v.t0 + 1000 : performance.now() + 700, 0); // el Mini-Me sale sentado tranquilo
    const url = cv.toDataURL();
    const miss = (item.cubes || []).some(c => c.img && !isMiniMark(c) && !capeImg(c.img));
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

  function redoThumbs() {
    const old = new Map(ISSUED); ISSUED.clear();
    for (const im of document.querySelectorAll('img')) { const fn = old.get(im.src); if (fn) try { im.src = fn(); } catch {} }
  }
  // Carga la skin de la cuenta; los muñecos (y las miniaturas) pasan a usarla.
  Viewer.setSkin = (dataUrl, slim) => new Promise(done => {
    const img = new Image();
    img.onload = () => { let px = null; try { const cv = document.createElement('canvas'); cv.width = img.width; cv.height = img.height; const cx = cv.getContext('2d'); cx.drawImage(img, 0, 0); px = cx.getImageData(0, 0, img.width, img.height).data; } catch {} SK = { img, slim, man: skinMan(img, slim), px, w: img.width }; cache.clear(); redoThumbs(); done(true); };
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
  function emoteThumb(e, w = 170, h = 230) { return track(emoteThumbWhite(e, w, h), () => emoteThumb(e, w, h)); }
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
  function sheet({ items = [], emote = null, frames = 12, cols = 4, fw = 128, fh = 170, yawStart = 0.45, spin = false, size = 46, cy = 19, ss = 1.5 }) {
    const rows = Math.ceil(frames / cols);
    const out = document.createElement('canvas'); out.width = fw * cols; out.height = fh * rows;
    const og = out.getContext('2d');
    const tmp = document.createElement('canvas'); tmp.width = fw; tmp.height = fh;
    const vw = new Viewer(tmp, { auto: false, ss, yaw: yawStart, focus: emote && emote.prop ? { cy: 15, size: Math.max(size, 62) } : { cy, size } });
    vw.set({ items: emote && emote.prop ? [...items, { cubes: emote.prop }] : items, emote }); // con el bote del emote "bote" y otros objetos de vista previa
    const dur = emote ? (emote.dur || 3) : 0;
    for (let k = 0; k < frames; k++) {
      if (spin) vw.yaw = yawStart + (k / frames) * Math.PI * 2;
      vw.draw(performance.now() + (emote ? dur * k / frames * 1000 : 0), 0);
      og.drawImage(tmp, (k % cols) * fw, Math.floor(k / cols) * fh);
    }
    return out.toDataURL('image/png');
  }
  // Una sola imagen con el emote en su pose mas clara, usando tu outfit.
  // Mas grande y suavizada (antes 128 px y en el juego se veia pixelada)
  function emoteStill(e, items, fw = 256, fh = 340) {
    const cv = document.createElement('canvas'); cv.width = fw; cv.height = fh;
    const vw = new Viewer(cv, { auto: false, ss: 1.5, yaw: 0.6, focus: e.prop ? { cy: 15, size: 62 } : { cy: 19, size: 46 } }); // con objeto grande (bote) se aleja un poco
    vw.set({ items: e.prop ? [...items, { cubes: e.prop }] : items, emote: e });
    vw.draw(performance.now() + bestTime(e) * 1000, 0);
    return cv.toDataURL('image/png');
  }
  window.viewerSheet = sheet; window.viewerEmoteStill = emoteStill;
  window.emoteThumb = emoteThumb;
  // Miniatura animada (tienda web): mismo encuadre que la miniatura quieta, pero se puede dibujar en cualquier momento.
  // Devuelve { period, frame(i, n) -> canvas } y la tienda guarda los cuadros (flipbook) para no redibujar el 3D cada vez.
  function animPeriod(item) {
    let p = 0;
    for (const c of item.cubes || []) {
      if (c.an > 1) p = Math.max(p, c.an * (c.ad || 180));
      if (c.spin) p = Math.max(p, 360 / Math.abs(c.spin) * 1000);
      if (c.img) { const a = String(c.img).split(':'); if (+a[1] > 1) p = Math.max(p, +a[1] * Math.max(30, +a[2] || 180)); }
    }
    return Math.min(p, 6000);
  }
  function thumbAnim(item, size, capeOnly) {
    const period = animPeriod(item); if (!period) return null;
    const cv = document.createElement('canvas'); cv.width = cv.height = size;
    let v;
    if (capeOnly) {
      v = new Viewer(cv, { auto: false, ss: 1.2, yaw: 3.14 + 0.62, focus: { cy: 16.4, size: 21 }, mannequin: false }); v.pitch = 0.08;
      v.set({ items: [{ ...item, cubes: (item.cubes || []).map(q => q.from && q.to ? { ...q, from: [q.from[0], q.from[1], q.from[2] - 3.5], to: [q.to[0], q.to[1], q.to[2] - 3.5] } : q) }] });
    } else {
      const head = item.slot === 'hat' || item.slot === 'face', cape = item.slot === 'cape', back = item.slot === 'back';
      let focus = fit(item);
      if (head) focus = { cy: focus.cy + 0.6, size: focus.size * 0.86 };
      if (cape) focus = { cy: 16, size: 21 };
      if (back) focus = { cy: 18.5, size: 23 };
      v = new Viewer(cv, { auto: false, ss: 1.2, yaw: back || cape ? 3.14 + 0.55 : item.view === 'back' ? 3.14 + 0.45 : 0.55, focus, headOnly: head, mannequin: !(item.slot === 'gloves' || item.slot === 'shoes') });
      if (head) v.pitch = /^halo/.test(item.id) ? 0.42 : 0.26;
      v.set({ items: [item], aura: item.particle ? item.color : null });
    }
    const base = Math.ceil(performance.now() / period) * period;   // empieza en el inicio del ciclo
    return {
      period,
      ready: () => !(item.cubes || []).some(c => c.img && !isMiniMark(c) && !capeImg(c.img)),
      frame(i, n) {
        v.draw(base + period * i / n, 0);
        const out = document.createElement('canvas'); out.width = out.height = size; out.getContext('2d').drawImage(cv, 0, 0); return out;
      }
    };
  }
  window.thumbAnim3d = thumbAnim;
  // El launcher pasa las texturas de items del juego descargado: { 'item/paper': 'data:image/png;base64,...' }
  Viewer.itemTex = async map => {
    for (const [k, url] of Object.entries(map || {})) {
      if (!/^(item|block)\/[a-z0-9_]{1,40}$/.test(k) || typeof url !== 'string' || !url.startsWith('data:image/png')) continue;
      try { const img = new Image(); img.src = url; await img.decode(); const c = document.createElement('canvas'); c.width = img.width; c.height = img.height; const g = c.getContext('2d'); g.drawImage(img, 0, 0); ITEX[k] = { w: img.width, h: img.height, px: g.getImageData(0, 0, img.width, img.height).data }; } catch {}
    }
    ITEX_V++;
  };
  window.Viewer = Viewer; window.thumb3d = thumb; window.PAL3D = PAL;
})();
