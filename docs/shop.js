// Bonth Client — la tienda (catalogo, precios, tarjetas, ventana de detalle y compra). La usan la portada, la tienda y la cuenta.
(() => {
  const { t, el, fmt, coinSvg, api, toast, modal, RAW } = Site;
  const SLOT = { cape: ['Capas', 'Capes', 'Capas'], hat: ['Cabeza', 'Head', 'Cabeça'], face: ['Rostro', 'Face', 'Rosto'], back: ['Espalda', 'Back', 'Costas'], gloves: ['Guantes', 'Gloves', 'Luvas'], shoes: ['Zapatos', 'Shoes', 'Sapatos'], aura: ['Compañeros', 'Companions', 'Companheiros'], emote: ['Emotes', 'Emotes', 'Emotes'], country: ['Países', 'Countries', 'Países'] };
  const T = {
    free: ['Gratis', 'Free', 'Grátis'], bundle: ['Pack', 'Bundle', 'Pacote'], items: n => [`${n} cosméticos`, `${n} cosmetics`, `${n} cosméticos`],
    animated: ['Animada', 'Animated', 'Animada'], cBasket: ['Añadir a la cesta', 'Add to basket', 'Adicionar à cesta'], cAdded: ['{0} está en tu cesta', '{0} is in your basket', '{0} está na sua cesta'], cTry: ['Probármelo', 'Try it on', 'Experimentar'], incl: ['Incluye', 'Includes', 'Inclui'], save: ['Ahorras', 'You save', 'Economize'],
    drag: ['Arrastra para girar', 'Drag to rotate', 'Arraste para girar'], owned: ['Lo tienes', 'Owned', 'Você tem'],
    buy: ['Comprar', 'Buy', 'Comprar'], getFree: ['Obtener gratis', 'Get for free', 'Pegar grátis'], loginBuy: ['Inicia sesión para comprar', 'Sign in to buy', 'Entre para comprar'],
    noCoins: ['Te faltan {0} Bonth Coins', 'You need {0} more Bonth Coins', 'Faltam {0} Bonth Coins'], getCoins: ['Conseguir monedas', 'Get coins', 'Conseguir moedas'],
    bought: ['¡Listo! Ya es tuyo. Póntelo en el launcher (Armario).', 'Done! It\'s yours. Equip it in the launcher (Wardrobe).', 'Pronto! Já é seu. Equipe no launcher (Armário).'],
    gift: ['Regalar', 'Gift', 'Presentear'], giftTo: ['Regalar a un amigo', 'Gift to a friend', 'Presentear um amigo'], giftPick: ['Elige a un amigo', 'Pick a friend', 'Escolha um amigo'],
    giftFor: ['Regalar a {0}', 'Gift to {0}', 'Presentear {0}'], gifted: ['Le regalaste {0} a {1}', 'You gifted {0} to {1}', 'Você presenteou {0} para {1}'],
    giftNone: ['Todavía no tienes amigos. Agrégalos desde el launcher (Amigos).', "You don't have friends yet. Add them in the launcher (Friends).", 'Você ainda não tem amigos. Adicione pelo launcher (Amigos).'],
    plusPrice: ['Precio Bonth+ (-15%)', 'Bonth+ price (-15%)', 'Preço Bonth+ (-15%)'], have: ['Tienes', 'You have', 'Você tem'],
    coinsTitle: ['Bonth Coins', 'Bonth Coins', 'Bonth Coins'], coinsSub: ['Las monedas caen en tu cuenta al momento y sirven en el launcher y aquí.', 'Coins land in your account instantly and work in the launcher and here.', 'As moedas caem na sua conta na hora e servem no launcher e aqui.'],
    bonus: ['+{0} de regalo', '+{0} bonus', '+{0} de bônus'], popular: ['Popular', 'Popular', 'Popular'], best: ['Mejor precio', 'Best value', 'Melhor preço'],
    viaPaypal: ['Pago seguro con PayPal (o tarjeta a través de PayPal). Las monedas llegan al volver aquí.', 'Secure payment with PayPal (or card through PayPal). Coins arrive when you come back here.', 'Pagamento seguro com PayPal (ou cartão pelo PayPal). As moedas chegam quando você voltar aqui.'],
    simulated: ['Los pagos todavía están en modo de prueba: aún no se cobra nada. Muy pronto podrás comprar monedas aquí.', "Payments are still in test mode: nothing is charged yet. You'll be able to buy coins here very soon.", 'Os pagamentos ainda estão em modo de teste: nada é cobrado ainda. Em breve você poderá comprar moedas aqui.'],
    err: ['No se pudo comprar: {0}', "Couldn't buy: {0}", 'Não foi possível comprar: {0}'],
    or: ['o', 'or', 'ou'], released: ['Lanzado:', 'Released:', 'Lançado:'],
    dCape: ['Esta capa se ve en tu personaje dentro del juego, en todas las versiones de Bonth Client, y la ven los demás jugadores que usan Bonth Client.', 'This cloak shows on your character in game, in every Bonth Client version, and other Bonth Client players can see it.', 'Esta capa aparece no seu personagem no jogo, em todas as versões do Bonth Client, e os outros jogadores do Bonth Client podem vê-la.'],
    dEmote: ['Este emote lo haces dentro del juego desde la rueda de emotes, y lo ven los demás jugadores que usan Bonth Client.', 'Play this emote in game from the emote wheel. Other Bonth Client players can see it.', 'Faça este emote no jogo pela roda de emotes. Os outros jogadores do Bonth Client podem vê-lo.'],
    dItem: ['Este cosmético se ve en tu personaje dentro del juego y lo ven los demás jugadores que usan Bonth Client.', 'This cosmetic shows on your character in game and other Bonth Client players can see it.', 'Este cosmético aparece no seu personagem no jogo e os outros jogadores do Bonth Client podem vê-lo.'],
    dBundle: ['Pack de cosméticos, más barato que comprarlos por separado.', 'Cosmetics bundle, cheaper than buying them one by one.', 'Pacote de cosméticos, mais barato do que comprar separado.'],
    partial: ['Ya tienes {0} de {1}: solo pagas lo que te falta.', 'You already own {0} of {1}: you only pay for the rest.', 'Você já tem {0} de {1}: paga só o que falta.'], loginOwned: ['Inicia sesión para ver si ya lo tienes (así no lo compras dos veces).', "Sign in to see if you already own it (so you don't buy it twice).", 'Entre para ver se você já tem (assim não compra duas vezes).'],
    showTitle: ['Lo que te llevas con Bonth+', 'What you get with Bonth+', 'O que você ganha com Bonth+'], showItem: ['Cosmético exclusivo', 'Exclusive cosmetic', 'Cosmético exclusivo'], showEmote: ['Emote exclusivo', 'Exclusive emote', 'Emote exclusivo'],
    plusTitle: ['Conoce Bonth+', 'Introducing Bonth+', 'Conheça o Bonth+'], plusSub: ['Cosméticos exclusivos, descuentos en la tienda, un cosmético gratis cada 2 semanas y más.', 'Exclusive cosmetics, store savings, a free cosmetic every 2 weeks and more.', 'Cosméticos exclusivos, descontos na loja, um cosmético grátis a cada 2 semanas e mais.'],
    learn: ['Saber más', 'Learn more', 'Saiba mais'],
    perks: [['Icono +', 'Descuentos', 'Cosmético gratis', 'Exclusivos', 'Rueda de emotes', 'Colores del +', 'Ventajas en Discord'], ['+ Icon', 'Store savings', 'Free cosmetic', 'Exclusive cosmetics', 'Emote wheel', '+ Colors', 'Discord perks'], ['Ícone +', 'Descontos', 'Cosmético grátis', 'Exclusivos', 'Roda de emotes', 'Cores do +', 'Vantagens no Discord']]
  };
  const usd = c => '$' + Math.max(0, c / 100 - 0.01).toFixed(2);
  const tt = (k, ...a) => t(typeof T[k] === 'function' ? T[k](...a) : T[k], ...a);

  let CAT, ST, ready;
  const tick = () => Math.floor(Date.now() / 60000);
  /** Carga catalogo y precios una vez. Los precios salen del servidor (los mismos del launcher); si no responde, del repo. */
  function load() {
    if (ready) return ready;
    ready = Promise.all([
      fetch('catalog.json').then(r => r.json()).then(c => (window.BonthSkin || Promise.resolve()).then(() => c)), // las miniaturas ya con la skin de Bonth
      fetch(Site.API + '/store', { signal: AbortSignal.timeout(9000) }).then(r => { if (!r.ok) throw 0; return r.json(); })
        .catch(() => fetch('store.json?t=' + tick()).then(r => { if (!r.ok) throw 0; return r.json(); }))
        .catch(() => fetch(RAW + 'server/store.json?t=' + tick()).then(r => r.json()))
    ]).then(([c, s]) => {
      const live = id => !(s.expira && s.expira[id] && Date.now() >= Date.parse(s.expira[id]));
      s.bundles = (s.bundles || []).filter(b => live(b.id) && (b.items || []).length); s.sections = (s.sections || []).filter(x => live(x.id)); s.featured = (s.featured || []).filter(live);
      s.items = Object.fromEntries(Object.entries(s.items || {}).filter(([id]) => !id.startsWith('_') && c.items.some(i => i.id === id)));
      s.emotes = Object.fromEntries(Object.entries(s.emotes || {}).filter(([id]) => !id.startsWith('_') && (c.emotes || []).some(e => e.id === id)));
      for (const it of c.items) if (/(^|-)pais(-|$)/.test(it.id)) it.group = 'country'; else if (it.slot === 'face') it.group = 'hat'; // cara y cabeza: un solo apartado // lo de paises va en su propio apartado
      CAT = c; ST = s; return { CAT, ST };
    });
    return ready;
  }
  const emoteX = e => ({ id: e.id, slot: 'emote', name: e.name, tr: e.tr, cubes: e.prop || [], emote: e });
  const itemById = id => CAT.items.find(i => i.id === id);
  const nameOf = o => o.kind === 'b' ? (o.b['name_' + I18N.lang] || o.b.name) : TN(o.x.name, o.x.tr);
  function entry(id) {
    const b = ST.bundles.find(x => x.id === id);
    if (b) { const items = (b.items || []).map(itemById).filter(Boolean); return { kind: 'b', id, b, price: b.price, items, worth: items.map(i => ST.items[i.id] || 0).reduce((a, c) => a + c, 0) }; }
    const x = itemById(id); if (x && ST.items[id] !== undefined) return { kind: 'i', id, x, price: ST.items[id] };
    // Emotes: van como un cosmetico mas (slot "emote"); el muneco los baila en la miniatura y en la pagina
    const e = (CAT.emotes || []).find(q => q.id === id); if (e && ST.emotes && ST.emotes[id] !== undefined) return { kind: 'i', id, x: emoteX(e), price: ST.emotes[id] };
    return null;
  }
  const owned = o => { const me = Site.me; if (!me || !me.items) return false; return o.kind === 'b' ? o.items.every(i => me.items.includes(i.id)) : o.x.emote ? (me.emotes || []).includes(o.id) : me.items.includes(o.id); };
  const payPrice = p => { const me = Site.me; return me && me.discount && p > 0 ? Math.ceil(p * (1 - me.discount)) : p; };
  /** Pack del que ya tienes una parte: pagas solo lo que te falta (el servidor cobra lo mismo), asi nadie compra doble. */
  const rest = o => {
    const me = Site.me;
    if (!o || o.kind !== 'b' || !me || !me.items || me.owner || !(o.price > 0)) return { price: o ? o.price : 0, have: 0, total: 0 };
    const total = o.items.length, haveL = o.items.filter(i => me.items.includes(i.id)), have = haveL.length;
    if (!have || have === total) return { price: o.price, have, total };
    const w = i => ST.items[i.id] || 0, tw = o.items.reduce((a, i) => a + w(i), 0), mw = o.items.filter(i => !me.items.includes(i.id)).reduce((a, i) => a + w(i), 0);
    return { price: Math.ceil(o.price * (tw > 0 ? mw / tw : (total - have) / total)), have, total };
  };
  const priceEl = (p, worth, big) => {
    if (!(p > 0)) return el('span', { className: 'price free' + (big ? ' big' : ''), textContent: tt('free') });
    const pay = payPrice(p);
    return el('span', { className: 'price' + (big ? ' big' : '') }, coinSvg(), el('b', { textContent: fmt(pay) }), pay < p ? el('s', { textContent: fmt(p) }) : worth > p ? el('s', { textContent: fmt(worth) }) : null, pay < p ? el('i', { className: 'pm', textContent: '+' }) : null);
  };

  // Miniaturas 3D: se dibujan de a poco y solo cuando se ven
  const queue = []; let busy = false;
  const io = new IntersectionObserver(es => { for (const e of es) if (e.isIntersecting) { io.unobserve(e.target); queue.push(e.target); } pump(); }, { rootMargin: '300px' });
  function pump() { if (busy || !queue.length) return; busy = true; const go = () => { const img = queue.shift(); try { img.src = img._make(); } catch {} busy = false; if (queue.length) setTimeout(pump, 0); }; window.requestIdleCallback ? requestIdleCallback(go, { timeout: 120 }) : setTimeout(go, 0); }
  const lazyImg = make => { const i = el('img', { alt: '' }); i._make = make; i.src = 'data:image/gif;base64,R0lGODlhAQABAAAAACH5BAEKAAEALAAAAAABAAEAAAICTAEAOw=='; io.observe(i); return i; };
  const thumbOf = (x, size = 220) => x.emote && window.emoteThumb ? el('div', { className: 'lightSq' }, lazyImg(() => window.emoteThumb(x.emote, size, size))) : lazyImg(() => thumb3d(x, size));
  // capas: solas, de pie y en diagonal sobre un cuadro claro (como en Lunar)
  const capeOf = (x, size = 220) => el('div', { className: 'lightSq' }, lazyImg(() => (window.capeThumb3d || thumb3d)(x, size)));
  const kindOf = o => o.kind === 'b' ? tt('bundle') + ' · ' + tt('items', o.items.length) : t(SLOT[o.x.group || o.x.slot] || ['']);

  // ---- Cosmeticos animados en las tarjetas que se ven (sin trabar la pagina) ----
  // Cada cosmetico animado se dibuja UNA vez en cuadros (de a uno, cuando el navegador esta libre) y luego solo se pasan
  // los cuadros como un flipbook, 15 veces por segundo, nada mas en las tarjetas que estan en pantalla.
  const Anim = (() => {
    const cache = new Map(), vis = new Set(), todo = [];
    let pumping = false;
    const isAnim = x => !!x && !x.emote && !(x.cubes || []).some(c => typeof c.img === 'string' && /^(minime|minighost|brownbear|pandabear|polarbear):/.test(c.img))
      && (x.cubes || []).some(c => c.an > 1 || c.spin || (c.img && +String(c.img).split(':')[1] > 1));
    const evict = () => {   // no mas de 10 guardados: se suelta el que no se ve hace mas tiempo
      if (cache.size <= 10) return;
      const old = [...cache.values()].filter(a => !a.users.some(p => vis.has(p))).sort((a, b) => a.seen - b.seen);
      for (const a of old.slice(0, cache.size - 10)) { cache.delete(a.key); a.frames = []; a.done = false; a.queued = false; }
    };
    const pump = () => {
      if (pumping || !todo.length) return; pumping = true;
      const step = deadline => {
        const t0 = performance.now();
        let did = 0;   // al menos un cuadro por vuelta (si el navegador nunca esta libre, igual avanza poco a poco)
        while (todo.length && (did++ === 0 || (deadline && !deadline.didTimeout ? deadline.timeRemaining() > 6 : performance.now() - t0 < 8))) {
          const a = todo[0];
          if (!a.users.some(p => vis.has(p))) { todo.shift(); a.queued = false; continue; }   // ya no se ve: luego
          try {
            if (!a.tA) a.tA = window.thumbAnim3d ? window.thumbAnim3d(a.x, a.size, a.cape) : null;
            if (!a.tA) { a.done = true; todo.shift(); continue; }
            if (!a.tA.ready()) { todo.push(todo.shift()); break; }
            if (!a.n) a.n = Math.max(8, Math.min(24, Math.round(a.tA.period / 90)));
            a.frames.push(a.tA.frame(a.frames.length, a.n));
            if (a.frames.length >= a.n) { a.done = true; a.tA = null; todo.shift(); a.queued = false; }
          } catch (e) { a.done = true; todo.shift(); }
        }
        pumping = false;
        if (todo.length) (window.requestIdleCallback ? requestIdleCallback(pump, { timeout: 250 }) : setTimeout(pump, 30));
      };
      window.requestIdleCallback ? requestIdleCallback(d => step(d), { timeout: 250 }) : setTimeout(() => step(null), 0);
    };
    const io2 = new IntersectionObserver(es => {
      for (const e of es) {
        const pic = e.target, a = pic._anim; if (!a) continue;
        if (e.isIntersecting) { vis.add(pic); a.seen = performance.now(); if (!a.done && !a.queued) { a.queued = true; todo.push(a); pump(); } }
        else vis.delete(pic);
      }
      evict();
    }, { rootMargin: '80px' });
    setInterval(() => {
      if (document.hidden) return;
      const now = performance.now();
      for (const pic of vis) {
        const a = pic._anim;
        if (!a || !a.done || !a.frames.length || pic.classList.contains('live') || !document.body.contains(pic)) { if (!document.body.contains(pic)) vis.delete(pic); continue; }
        const i = Math.floor(now / (a.period / a.frames.length)) % a.frames.length;
        if (pic._fi === i) continue; pic._fi = i;
        if (!pic._cv) {   // el canvas toma el lugar de la imagen quieta, con el mismo tamano
          const img = pic.querySelector('img'); if (!img) continue;
          const cv = el('canvas', { className: 'flipCv', width: a.size, height: a.size }); img.after(cv); img.style.display = 'none'; pic._cv = cv;
        }
        const g = pic._cv.getContext('2d'); g.clearRect(0, 0, a.size, a.size); g.drawImage(a.frames[i], 0, 0);
      }
    }, 1000 / 15);
    return {
      attach(pic, x, cape, size) {
        if (!isAnim(x) || !window.thumbAnim3d) return;
        const key = (cape ? 'c:' : 'i:') + x.id + ':' + size;
        let a = cache.get(key);
        if (!a) { a = { key, x, cape, size, frames: [], done: false, queued: false, users: [], seen: 0, period: 1000 }; cache.set(key, a); }
        if (window.thumbAnim3d) { const p0 = (x.cubes || []).reduce((m, c) => Math.max(m, c.an > 1 ? c.an * (c.ad || 180) : 0, c.spin ? 360 / Math.abs(c.spin) * 1000 : 0, c.img && +String(c.img).split(':')[1] > 1 ? +String(c.img).split(':')[1] * Math.max(30, +String(c.img).split(':')[2] || 180) : 0), 0); a.period = Math.min(6000, p0 || 1000); }
        a.users = a.users.filter(p => document.body.contains(p)); a.users.push(pic);
        pic._anim = a; io2.observe(pic);
      }
    };
  })();

  // Iconos propios de la tienda (SVG de linea, mismo grosor): cesta, regalo y probador
  const ICONS = {
    cart: '<path d="M3 4h2.2l2.1 10a1.6 1.6 0 0 0 1.6 1.3h8.3a1.6 1.6 0 0 0 1.5-1.1L21 8H6.3"/><circle cx="9.5" cy="19.5" r="1.4"/><circle cx="17" cy="19.5" r="1.4"/>',
    gift: '<rect x="3.5" y="8.5" width="17" height="4.5" rx="1.2"/><path d="M5.5 13v6.2c0 .7.6 1.3 1.3 1.3h10.4c.7 0 1.3-.6 1.3-1.3V13M12 8.5v12M12 8.5C10.6 5 7 4.6 7 6.7S9.9 8.5 12 8.5zM12 8.5c1.4-3.5 5-3.9 5-1.8S14.1 8.5 12 8.5z"/>',
    person: '<circle cx="12" cy="7.2" r="3.4"/><path d="M5.2 20.2c.6-3.9 3.3-6.3 6.8-6.3s6.2 2.4 6.8 6.3"/>',
    shirt: '<path d="M8.6 3.8 3.5 6.6l1.9 4.1 2.1-1v10.1h9V9.7l2.1 1 1.9-4.1-5.1-2.8c-.6 1.6-1.9 2.5-3.4 2.5S9.2 5.4 8.6 3.8z"/>'
  };
  const ico = (n, cls = '') => el('span', { className: 'ico ' + cls, innerHTML: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + ICONS[n] + '</svg>' });

  function card(o) {
    if (!o) return null;
    const pic = o.kind === 'b' ? el('div', { className: 'pic multi' }, o.items.slice(0, 4).map(x => thumbOf(x, 140))) : el('div', { className: 'pic' }, o.x.slot === 'cape' ? capeOf(o.x, 260) : thumbOf(o.x, 260));
    if (o.kind === 'i') Anim.attach(pic, o.x, o.x.slot === 'cape', 260);
    const have = owned(o), r = rest(o), SP = () => window.ShopPage;
    // botones de la tarjeta (siempre visibles): cesta, regalar y probador. No abren la pagina del cosmetico.
    const act = (icon, title, fn, on) => { const b = el('button', { className: 'cAct a-' + icon + (on ? ' on' : ''), title, onclick: e => { e.stopPropagation(); fn(b); } }, ico(icon)); b.setAttribute('aria-label', title); return b; };
    const acts = el('div', { className: 'cActs' },
      !have && o.price > 0 ? act('cart', tt('cBasket'), b => { const B = SP() && SP().Basket; if (!B) return; if (B.has(o.id)) { B.remove(o.id); b.classList.remove('on'); } else { B.add(o.id); b.classList.add('on'); toast(tt('cAdded', nameOf(o))); } }, SP() && SP().Basket && SP().Basket.has(o.id)) : null,
      o.kind === 'i' && o.price > 0 ? act('gift', tt('giftTo'), () => { if (Site.needLogin(() => {})) gift(o); }) : null,
      act('shirt', tt('cTry'), b => { const F = SP() && SP().Fitting; if (F) b.classList.toggle('on', F.toggle(o)); }, SP() && SP().Fitting && SP().Fitting.has(o)));
    const c = el('div', { className: 'card' + (have ? ' have' : ''), role: 'button', tabIndex: 0, onclick: () => (window.Shop && Shop.route ? Shop.route(o) : open(o)), onkeydown: e => { if (e.key === 'Enter') c.click(); } }, pic, acts,
      have ? el('i', { className: 'owned', textContent: '✓ ' + tt('owned') }) : r.have ? el('i', { className: 'owned part', textContent: '✓ ' + r.have + '/' + r.total }) : o.kind === 'b' && o.worth > o.price ? el('i', { className: 'save', textContent: '-' + Math.round((1 - o.price / o.worth) * 100) + '%' }) : null,
      el('div', { className: 'meta' }, el('span', { className: 'nm', textContent: nameOf(o) }), el('span', { className: 'kind', textContent: kindOf(o) }), have ? el('span', { className: 'price owned', textContent: '✓ ' + tt('owned') }) : priceEl(r.price, r.have ? o.price : o.worth)));
    // al pasar el raton: el cosmetico se pone en vivo (con su animacion) en vez de la miniatura quieta
    let hv = null, hcv = null, ht = 0;
    c.addEventListener('mouseenter', () => {
      clearTimeout(ht);
      ht = setTimeout(() => {
        if (hv || !window.Viewer) return;
        const items = o.kind === 'b' ? o.items : [o.x], one = items.length === 1 ? items[0] : null;
        const cape = one && one.slot === 'cape', back = one && one.slot === 'back', em = one && one.emote, head = one && ['hat', 'face'].includes(one.slot);
        hcv = el('canvas', { className: 'hoverCv', width: 300, height: 300 });
        pic.append(hcv); pic.classList.add('live');
        hv = new Viewer(hcv, { auto: true, ss: 1, yaw: cape || back ? 3.14 + 0.55 : 0.55, focus: head ? { cy: 29, size: 16 } : cape ? { cy: 16, size: 30 } : { cy: 18, size: 42 } });
        const aura = items.find(i => i.particle);
        hv.set({ items, aura: aura ? aura.color : null, emote: em || null }); hv.start();
      }, 120);
    });
    c.addEventListener('mouseleave', () => { clearTimeout(ht); if (hv) { hv.stop(); hv = null; } if (hcv) { hcv.remove(); hcv = null; } pic.classList.remove('live'); });
    return c;
  }

  /** Muneco 3D en vivo con el cosmetico puesto */
  function liveViewer(cv, o, extra = {}) {
    const items = o ? (o.kind === 'b' ? o.items : [o.x]) : [];
    const back = items.length === 1 && (items[0].slot === 'cape' || items[0].slot === 'back');
    const v = new Viewer(cv, { interactive: true, ss: 1.5, yaw: back ? 3.64 : 0.5, focus: { cy: 18, size: 46 }, ...extra });
    const aura = items.find(i => i.particle), em = items.length === 1 && items[0].emote;
    v.set({ items, aura: aura ? aura.color : null, emote: em || null }); v.start(); return v;
  }

  function open(o) {
    const cv = el('canvas', { width: 480, height: 640 }), side = el('div', { className: 'side' });
    // Bonth+: un icono redondo abajo a la derecha; al pasar el raton (o tocarlo) se abre la tarjeta con las recompensas pasando
    const perks = (T.perks[['es', 'en', 'pt'].indexOf(I18N.lang)] || T.perks[0]);
    const fab = Site.me && Site.me.plus ? null : el('div', { className: 'plusFab', onclick: e => { if (!e.target.closest('a')) fab.classList.toggle('open'); } },
      el('div', { className: 'plusCard' }, el('b', { textContent: tt('plusTitle') }), el('p', { className: 'hint', textContent: tt('plusSub') }),
        plusShow(true),
        el('div', { className: 'promoView' }, el('div', { className: 'promoStrip' }, [...perks, ...perks].map(p => el('span', { className: 'promoPerk', textContent: p })))),
        el('a', { className: 'btn main', href: 'plus.html', textContent: '➜ ' + tt('learn') })),
      el('button', { className: 'plusBtn', title: 'Bonth+' }, el('img', { src: 'logo.png', alt: '' }), el('i', { textContent: '+' })));
    const m = modal(el('div', { className: 'box', style: 'position:relative' }, el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }), el('div', { className: 'stage' }, cv), side, fab));
    const v = liveViewer(cv, o); m.addEventListener('closed', () => v.stop());
    const paint = () => {
      const me = Site.me, have = owned(o), r = rest(o), pay = payPrice(r.price);
      let action;
      if (have) action = el('button', { className: 'btn soft', disabled: true, textContent: '✓ ' + tt('owned') });
      else if (!me) action = el('button', { className: 'btn main', textContent: tt('loginBuy'), onclick: () => Site.openLogin(paint) });
      else if (!me.owner && pay > (me.coins || 0)) action = el('div', { className: 'row' }, el('span', { className: 'hint', textContent: tt('noCoins', fmt(pay - (me.coins || 0))) }), el('button', { className: 'btn main', textContent: tt('getCoins'), onclick: coins }));
      else action = el('button', { className: 'btn main', textContent: pay > 0 ? tt('buy') : tt('getFree'), onclick: async e => {
        e.target.disabled = true;
        try { const r = await api('/buy', { id: o.id }); await Site.loadMe(true); toast(tt('bought')); document.dispatchEvent(new Event('bonth:bought')); paint(); }
        catch (er) { toast(tt('err', er.message)); e.target.disabled = false; }
      } });
      // regalar a un amigo (aunque tu ya lo tengas)
      if (o.price > 0) action = el('div', { className: 'row buyRow' }, action, el('button', { className: 'btn soft icoBtn', title: tt('giftTo'), onclick: () => { if (Site.needLogin(paint)) gift(o); } }, ico('gift', 'amber'), tt('gift')));
      const rel = ST.released && ST.released[o.id];
      side.replaceChildren(...[
        el('span', { className: 'tag', textContent: o.kind === 'b' ? tt('bundle') : t(SLOT[o.x.group || o.x.slot] || ['']) }), el('h3', { textContent: nameOf(o) }),
        have ? el('span', { className: 'price big owned', textContent: '✓ ' + tt('owned') }) : o.price > 0 ? el('div', { className: 'usdLine' }, el('b', { textContent: usd(pay) }), ' ' + tt('or') + ' ', priceEl(r.price, r.have ? o.price : o.worth, true)) : priceEl(o.price, o.worth, true),
        r.have && !have ? el('div', { className: 'partialNote' }, '✓ ' + tt('partial', r.have, r.total)) : null,
        rel ? el('div', { className: 'hint' }, '📅 ' + tt('released') + ' ', el('b', { textContent: new Date(rel).toLocaleDateString(I18N.lang === 'en' ? 'en-US' : I18N.lang === 'pt' ? 'pt-BR' : 'es-ES', { year: 'numeric', month: 'long', day: 'numeric', timeZone: 'UTC' }) })) : null,
        el('p', { className: 'muted', textContent: o.kind === 'b' ? tt('dBundle') : o.x.slot === 'cape' ? tt('dCape') : o.x.emote ? tt('dEmote') : tt('dItem') }),
        pay < r.price ? el('span', { className: 'hint', textContent: tt('plusPrice') }) : r.have ? null : o.kind === 'b' && o.worth > o.price ? el('span', { className: 'hint', textContent: tt('save') + ' ' + fmt(o.worth - o.price) + ' Bonth Coins' }) : null,
        o.kind === 'b' ? el('div', {}, el('div', { className: 'hint', textContent: tt('incl') }), el('div', { className: 'inc' }, o.items.map(x => { const got = me && me.items && me.items.includes(x.id); return el('div', { className: got ? 'got' : '', title: got ? tt('owned') : '' }, thumbOf(x, 120), (got ? '✓ ' : '') + TN(x.name, x.tr)); }))) : null,
        me ? el('div', { className: 'balance' }, coinSvg(), tt('have') + ' ' + fmt(me.coins)) : el('span', { className: 'hint', textContent: '🔒 ' + tt('loginOwned') }),
        action, el('span', { className: 'hint', textContent: '↻ ' + tt('drag') })].filter(Boolean));
    };
    paint();
  }

  /** Paquetes de monedas: se pagan con PayPal (si el servidor tiene PayPal configurado; si no, modo de prueba). */
  /** Regalar: eliges a un amigo y se lo compras con tus Bonth Coins (precio completo; con Bonth+ un 15% menos). */
  async function gift(o) {
    const me = Site.me || {}, price = me.discount > 0 && !me.owner ? Math.ceil(o.price * (1 - me.discount)) : o.price;
    const list = el('div', { className: 'giftList' }, el('p', { className: 'hint', textContent: '…' }));
    let pick = null;
    const go = el('button', { className: 'btn main', disabled: true });
    const setGo = () => { go.replaceChildren(pick ? tt('giftFor', pick) : tt('giftPick'), ' · ', coinSvg(), fmt(price)); go.disabled = !pick; };
    setGo();
    const m = modal(el('div', { className: 'box small', style: 'position:relative' }, el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }),
      el('div', { className: 'side' }, el('h3', { textContent: tt('giftTo') }), el('p', { className: 'muted', textContent: nameOf(o) + ' · ' + usd(price) + ' ' + tt('or') + ' ' + fmt(price) + ' Bonth Coins' }), list,
        el('div', { className: 'balance' }, coinSvg(), tt('have') + ' ' + fmt(me.coins || 0)), el('div', { className: 'row' }, go))));
    go.onclick = async () => {
      if (!me.owner && price > (me.coins || 0)) { m.close(); coins(); return; }
      go.disabled = true;
      try { const r = await api('/gift', { id: o.id, to: pick }); await Site.loadMe(true); m.close(); toast(tt('gifted', nameOf(o), r.to || pick)); }
      catch (er) { toast(Site.errText ? Site.errText(er.message) : er.message); go.disabled = false; }
    };
    let fr = [];
    try { fr = ((await api('/social/list', {})).friends) || []; } catch {}
    if (!fr.length) { list.replaceChildren(el('p', { className: 'hint', textContent: tt('giftNone') })); return; }
    const rows = fr.map(f => el('button', { className: 'giftRow', onclick: () => { pick = f.name; rows.forEach((x, i) => x.classList.toggle('on', fr[i].name === pick)); setGo(); } },
      el('img', { src: 'https://mc-heads.net/avatar/' + encodeURIComponent(f.name) + '/32', alt: '' }), el('b', { textContent: f.name }), el('i', { className: 'dot' + (f.online ? ' on' : '') })));
    list.replaceChildren(...rows);
  }

  function coins() {
    const packs = (ST && ST.packs) || [];
    const side = el('div', { className: 'side' });
    const m = modal(el('div', { className: 'box small', style: 'position:relative;width:min(620px,100%)' }, el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }), side));
    side.replaceChildren(el('h3', { textContent: tt('coinsTitle') }), el('p', { className: 'muted', textContent: tt('coinsSub') }),
      el('div', { className: 'packGrid' }, packs.map((p, i) => el('button', { className: 'pack' + (p.tag ? ' ' + p.tag : ''), onclick: async () => {
        if (!Site.needLogin(coins)) return;
        try { const r = await api('/pay/create', { pack: i }); if (r.simulated) toast(tt('simulated')); else if (r.url) location.href = r.url; } catch { toast(t('offline')); }
      } }, p.tag ? el('em', { textContent: tt(p.tag) }) : null, el('span', { className: 'price big' }, coinSvg(), el('b', { textContent: fmt(p.coins + (p.bonus || 0)) })), p.bonus ? el('small', { textContent: tt('bonus', fmt(p.bonus)) }) : el('small', { textContent: ' ' }), el('b', { className: 'usd', textContent: p.price })))),
      ST && ST.payReady ? el('p', { className: 'hint', textContent: '🔒 ' + tt('viaPaypal') }) : el('p', { className: 'hint', textContent: '🧪 ' + tt('simulated') }));
  }

  /** Vitrina de Bonth+: los cosmeticos y emotes exclusivos van pasando uno por uno, girando en 3D. */
  function plusShow(small) {
    const cv = el('canvas', { width: small ? 240 : 360, height: small ? 200 : 330 });
    const name = el('b'), kind = el('small', { className: 'psKind' }), dots = el('div', { className: 'psDots' });
    const box = el('div', { className: 'plusShow' + (small ? ' small' : '') }, el('div', { className: 'psStage' }, cv),
      el('div', { className: 'psInfo' }, el('small', { className: 'hint', textContent: tt('showTitle') }), name, kind, dots));
    load().then(() => {
      const ex = (ST.plus && Array.isArray(ST.plus.exclusive)) ? ST.plus.exclusive : [];
      const list = ex.map(id => {
        const it = CAT.items.find(i => i.id === id);
        if (it) return { name: TN(it.name, it.tr), kind: tt('showItem'), items: [it], back: it.slot === 'cape' || it.slot === 'back', behind: it.view === 'back', head: it.slot === 'hat' || it.slot === 'face' };
        const e = (CAT.emotes || []).find(x => x.id === id);
        if (e) return { name: TN(e.name, e.tr), kind: tt('showEmote'), items: e.prop ? [{ cubes: e.prop }] : [], emote: e };
        return null;
      }).filter(Boolean);
      if (!list.length) { box.remove(); return; }
      dots.replaceChildren(...list.map(() => el('i')));
      const v = new Viewer(cv, { ss: 1.5, yaw: 0.5, focus: { cy: 16, size: small ? 40 : 44 } }); // behind: lo que va atras de la cabeza (Frost Ribbon) se ve por detras
      let i = -1;
      const next = () => {
        i = (i + 1) % list.length;
        const o = list[i];
        v.set({ items: o.items, aura: null, emote: o.emote || null });
        v.yaw = o.behind ? Math.PI - 0.2 : o.back ? 3.64 : 0.5; v.focus = o.head ? { cy: 27, size: 24 } : { cy: 16, size: small ? 40 : 44 }; // lo de la cabeza se ve de cerca
        name.textContent = o.name; kind.textContent = o.kind;
        [...dots.children].forEach((d, k) => d.classList.toggle('on', k === i));
        box.classList.remove('swap'); void box.offsetWidth; box.classList.add('swap');
      };
      next(); v.start();
      const timer = setInterval(() => { if (!box.isConnected) { clearInterval(timer); v.stop(); return; } if (list.length > 1) next(); }, 3500);
    }).catch(() => box.remove());
    return box;
  }

  window.Shop = { ico, load, entry, card, open, coins, plusShow, rest, liveViewer, nameOf, priceEl, thumbOf, kindOf, owned, SLOT, itemById, gift, tt, capeImg: capeOf, TN: x => TN(x.name, x.tr), T_bundles: () => t(['Packs', 'Bundles', 'Pacotes']), route: null, get CAT() { return CAT; }, get ST() { return ST; } };
})();
