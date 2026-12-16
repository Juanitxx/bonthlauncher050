// Bonth Client — la tienda (catalogo, precios, tarjetas, ventana de detalle y compra). La usan la portada, la tienda y la cuenta.
(() => {
  const { t, el, fmt, coinSvg, api, toast, modal, RAW } = Site;
  const SLOT = { cape: ['Capas', 'Capes', 'Capas'], hat: ['Cabeza', 'Head', 'Cabeça'], face: ['Rostro', 'Face', 'Rosto'], back: ['Espalda', 'Back', 'Costas'], gloves: ['Guantes', 'Gloves', 'Luvas'], shoes: ['Zapatos', 'Shoes', 'Sapatos'], aura: ['Auras', 'Auras', 'Auras'] };
  const T = {
    free: ['Gratis', 'Free', 'Grátis'], bundle: ['Pack', 'Bundle', 'Pacote'], items: n => [`${n} cosméticos`, `${n} cosmetics`, `${n} cosméticos`],
    animated: ['Animada', 'Animated', 'Animada'], incl: ['Incluye', 'Includes', 'Inclui'], save: ['Ahorras', 'You save', 'Economize'],
    drag: ['Arrastra para girar', 'Drag to rotate', 'Arraste para girar'], owned: ['Lo tienes', 'Owned', 'Você tem'],
    buy: ['Comprar', 'Buy', 'Comprar'], getFree: ['Obtener gratis', 'Get for free', 'Pegar grátis'], loginBuy: ['Inicia sesión para comprar', 'Sign in to buy', 'Entre para comprar'],
    noCoins: ['Te faltan {0} Bonth Coins', 'You need {0} more Bonth Coins', 'Faltam {0} Bonth Coins'], getCoins: ['Conseguir monedas', 'Get coins', 'Conseguir moedas'],
    bought: ['¡Listo! Ya es tuyo. Póntelo en el launcher (Armario).', 'Done! It\'s yours. Equip it in the launcher (Wardrobe).', 'Pronto! Já é seu. Equipe no launcher (Armário).'],
    plusPrice: ['Precio Bonth+ (-15%)', 'Bonth+ price (-15%)', 'Preço Bonth+ (-15%)'], have: ['Tienes', 'You have', 'Você tem'],
    coinsTitle: ['Bonth Coins', 'Bonth Coins', 'Bonth Coins'], coinsSub: ['Las monedas caen en tu cuenta al momento y sirven en el launcher y aquí.', 'Coins land in your account instantly and work in the launcher and here.', 'As moedas caem na sua conta na hora e servem no launcher e aqui.'],
    bonus: ['+{0} de regalo', '+{0} bonus', '+{0} de bônus'], popular: ['Popular', 'Popular', 'Popular'], best: ['Mejor precio', 'Best value', 'Melhor preço'],
    simulated: ['Los pagos todavía están en modo de prueba: aún no se cobra nada. Muy pronto podrás comprar monedas aquí.', "Payments are still in test mode: nothing is charged yet. You'll be able to buy coins here very soon.", 'Os pagamentos ainda estão em modo de teste: nada é cobrado ainda. Em breve você poderá comprar moedas aqui.'],
    err: ['No se pudo comprar: {0}', "Couldn't buy: {0}", 'Não foi possível comprar: {0}'],
    or: ['o', 'or', 'ou'], released: ['Lanzado:', 'Released:', 'Lançado:'],
    dCape: ['Esta capa se ve en tu personaje dentro del juego, en todas las versiones de Bonth Client, y la ven los demás jugadores que usan Bonth Client.', 'This cloak shows on your character in game, in every Bonth Client version, and other Bonth Client players can see it.', 'Esta capa aparece no seu personagem no jogo, em todas as versões do Bonth Client, e os outros jogadores do Bonth Client podem vê-la.'],
    dItem: ['Este cosmético se ve en tu personaje dentro del juego y lo ven los demás jugadores que usan Bonth Client.', 'This cosmetic shows on your character in game and other Bonth Client players can see it.', 'Este cosmético aparece no seu personagem no jogo e os outros jogadores do Bonth Client podem vê-lo.'],
    dBundle: ['Pack de cosméticos, más barato que comprarlos por separado.', 'Cosmetics bundle, cheaper than buying them one by one.', 'Pacote de cosméticos, mais barato do que comprar separado.'],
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
      fetch('catalog.json').then(r => r.json()),
      fetch(Site.API + '/store', { signal: AbortSignal.timeout(9000) }).then(r => { if (!r.ok) throw 0; return r.json(); })
        .catch(() => fetch('store.json?t=' + tick()).then(r => { if (!r.ok) throw 0; return r.json(); }))
        .catch(() => fetch(RAW + 'server/store.json?t=' + tick()).then(r => r.json()))
    ]).then(([c, s]) => {
      const live = id => !(s.expira && s.expira[id] && Date.now() >= Date.parse(s.expira[id]));
      s.bundles = (s.bundles || []).filter(b => live(b.id) && (b.items || []).length); s.sections = (s.sections || []).filter(x => live(x.id)); s.featured = (s.featured || []).filter(live);
      s.items = Object.fromEntries(Object.entries(s.items || {}).filter(([id]) => !id.startsWith('_') && c.items.some(i => i.id === id)));
      CAT = c; ST = s; return { CAT, ST };
    });
    return ready;
  }
  const itemById = id => CAT.items.find(i => i.id === id);
  const nameOf = o => o.kind === 'b' ? (o.b['name_' + I18N.lang] || o.b.name) : TN(o.x.name, o.x.tr);
  function entry(id) {
    const b = ST.bundles.find(x => x.id === id);
    if (b) { const items = (b.items || []).map(itemById).filter(Boolean); return { kind: 'b', id, b, price: b.price, items, worth: items.map(i => ST.items[i.id] || 0).reduce((a, c) => a + c, 0) }; }
    const x = itemById(id); if (x && ST.items[id] !== undefined) return { kind: 'i', id, x, price: ST.items[id] };
    return null;
  }
  const owned = o => { const me = Site.me; if (!me || !me.items) return false; return o.kind === 'b' ? o.items.every(i => me.items.includes(i.id)) : me.items.includes(o.id); };
  const payPrice = p => { const me = Site.me; return me && me.discount && p > 0 ? Math.ceil(p * (1 - me.discount)) : p; };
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
  const thumbOf = (x, size = 220) => lazyImg(() => thumb3d(x, size));
  // capas: solas, de pie y en diagonal sobre un cuadro claro (como en Lunar)
  const capeOf = (x, size = 220) => el('div', { className: 'lightSq' }, lazyImg(() => (window.capeThumb3d || thumb3d)(x, size)));
  const kindOf = o => o.kind === 'b' ? tt('bundle') + ' · ' + tt('items', o.items.length) : t(SLOT[o.x.slot] || ['']);

  function card(o) {
    if (!o) return null;
    const pic = o.kind === 'b' ? el('div', { className: 'pic multi' }, o.items.slice(0, 4).map(x => thumbOf(x, 140))) : el('div', { className: 'pic' }, o.x.slot === 'cape' ? capeOf(o.x) : thumbOf(o.x));
    const have = owned(o);
    return el('button', { className: 'card' + (have ? ' have' : ''), onclick: () => open(o) }, pic,
      have ? el('i', { className: 'owned', textContent: '✓ ' + tt('owned') }) : o.kind === 'b' && o.worth > o.price ? el('i', { className: 'save', textContent: '-' + Math.round((1 - o.price / o.worth) * 100) + '%' }) : null,
      o.kind === 'i' && o.x.anim ? el('i', { className: 'anim', textContent: '✦ ' + tt('animated') }) : null,
      el('div', { className: 'meta' }, el('span', { className: 'nm', textContent: nameOf(o) }), el('span', { className: 'kind', textContent: kindOf(o) }), priceEl(o.price, o.worth)));
  }

  /** Muneco 3D en vivo con el cosmetico puesto */
  function liveViewer(cv, o, extra = {}) {
    const items = o ? (o.kind === 'b' ? o.items : [o.x]) : [];
    const back = items.length === 1 && (items[0].slot === 'cape' || items[0].slot === 'back');
    const v = new Viewer(cv, { interactive: true, ss: 1.5, yaw: back ? 3.64 : 0.5, focus: { cy: 18, size: 46 }, ...extra });
    const aura = items.find(i => i.particle);
    v.set({ items, aura: aura ? aura.color : null }); v.start(); return v;
  }

  function open(o) {
    const cv = el('canvas', { width: 480, height: 640 }), side = el('div', { className: 'side' });
    // Bonth+: un icono redondo abajo a la derecha; al pasar el raton (o tocarlo) se abre la tarjeta con las recompensas pasando
    const perks = (T.perks[['es', 'en', 'pt'].indexOf(I18N.lang)] || T.perks[0]);
    const fab = Site.me && Site.me.plus ? null : el('div', { className: 'plusFab', onclick: e => { if (!e.target.closest('a')) fab.classList.toggle('open'); } },
      el('div', { className: 'plusCard' }, el('b', { textContent: tt('plusTitle') }), el('p', { className: 'hint', textContent: tt('plusSub') }),
        el('div', { className: 'promoView' }, el('div', { className: 'promoStrip' }, [...perks, ...perks].map(p => el('span', { className: 'promoPerk', textContent: p })))),
        el('a', { className: 'btn main', href: 'plus.html', textContent: '➜ ' + tt('learn') })),
      el('button', { className: 'plusBtn', title: 'Bonth+' }, el('img', { src: 'logo.png', alt: '' }), el('i', { textContent: '+' })));
    const m = modal(el('div', { className: 'box', style: 'position:relative' }, el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }), el('div', { className: 'stage' }, cv), side, fab));
    const v = liveViewer(cv, o); m.addEventListener('closed', () => v.stop());
    const paint = () => {
      const me = Site.me, have = owned(o), pay = payPrice(o.price);
      let action;
      if (have) action = el('button', { className: 'btn soft', disabled: true, textContent: '✓ ' + tt('owned') });
      else if (!me) action = el('button', { className: 'btn main', textContent: tt('loginBuy'), onclick: () => Site.openLogin(paint) });
      else if (!me.owner && pay > (me.coins || 0)) action = el('div', { className: 'row' }, el('span', { className: 'hint', textContent: tt('noCoins', fmt(pay - (me.coins || 0))) }), el('button', { className: 'btn main', textContent: tt('getCoins'), onclick: coins }));
      else action = el('button', { className: 'btn main', textContent: pay > 0 ? tt('buy') : tt('getFree'), onclick: async e => {
        e.target.disabled = true;
        try { const r = await api('/buy', { id: o.id }); await Site.loadMe(true); toast(tt('bought')); document.dispatchEvent(new Event('bonth:bought')); paint(); }
        catch (er) { toast(tt('err', er.message)); e.target.disabled = false; }
      } });
      const rel = ST.released && ST.released[o.id];
      side.replaceChildren(...[
        el('span', { className: 'tag', textContent: o.kind === 'b' ? tt('bundle') : t(SLOT[o.x.slot] || ['']) }), el('h3', { textContent: nameOf(o) }),
        o.price > 0 && !have ? el('div', { className: 'usdLine' }, el('b', { textContent: usd(pay) }), ' ' + tt('or') + ' ', priceEl(o.price, o.worth, true)) : priceEl(o.price, o.worth, true),
        rel ? el('div', { className: 'hint' }, '📅 ' + tt('released') + ' ', el('b', { textContent: new Date(rel).toLocaleDateString(I18N.lang === 'en' ? 'en-US' : I18N.lang === 'pt' ? 'pt-BR' : 'es-ES', { year: 'numeric', month: 'long', day: 'numeric', timeZone: 'UTC' }) })) : null,
        el('p', { className: 'muted', textContent: o.kind === 'b' ? tt('dBundle') : o.x.slot === 'cape' ? tt('dCape') : tt('dItem') }),
        pay < o.price ? el('span', { className: 'hint', textContent: tt('plusPrice') }) : o.kind === 'b' && o.worth > o.price ? el('span', { className: 'hint', textContent: tt('save') + ' ' + fmt(o.worth - o.price) + ' Bonth Coins' }) : null,
        o.kind === 'b' ? el('div', {}, el('div', { className: 'hint', textContent: tt('incl') }), el('div', { className: 'inc' }, o.items.map(x => el('div', {}, thumbOf(x, 120), TN(x.name, x.tr))))) : null,
        me ? el('div', { className: 'balance' }, coinSvg(), tt('have') + ' ' + fmt(me.coins)) : null,
        action, el('span', { className: 'hint', textContent: '↻ ' + tt('drag') })].filter(Boolean));
    };
    paint();
  }

  /** Paquetes de monedas. Los pagos estan en modo de prueba: no cobra ni da monedas todavia. */
  function coins() {
    const packs = (ST && ST.packs) || [];
    const side = el('div', { className: 'side' });
    const m = modal(el('div', { className: 'box small', style: 'position:relative;width:min(620px,100%)' }, el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }), side));
    side.replaceChildren(el('h3', { textContent: tt('coinsTitle') }), el('p', { className: 'muted', textContent: tt('coinsSub') }),
      el('div', { className: 'packGrid' }, packs.map((p, i) => el('button', { className: 'pack' + (p.tag ? ' ' + p.tag : ''), onclick: async () => {
        if (!Site.needLogin(coins)) return;
        try { const r = await api('/pay/create', { pack: i }); if (r.simulated) toast(tt('simulated')); else if (r.url) location.href = r.url; } catch { toast(t('offline')); }
      } }, p.tag ? el('em', { textContent: tt(p.tag) }) : null, el('span', { className: 'price big' }, coinSvg(), el('b', { textContent: fmt(p.coins + (p.bonus || 0)) })), p.bonus ? el('small', { textContent: tt('bonus', fmt(p.bonus)) }) : el('small', { textContent: ' ' }), el('b', { className: 'usd', textContent: p.price })))),
      el('p', { className: 'hint', textContent: '🧪 ' + tt('simulated') }));
  }

  window.Shop = { load, entry, card, open, coins, liveViewer, nameOf, priceEl, thumbOf, kindOf, owned, SLOT, itemById, get CAT() { return CAT; }, get ST() { return ST; } };
})();
