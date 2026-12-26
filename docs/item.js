// Tienda web: pagina de cada cosmetico (como la de Lunar), fondos de biomas para la vista previa, cesta (add to basket),
// regalar, pagar con monedas o con PayPal, y comprar como invitado (solo con tu nombre de Minecraft).
// Los fondos de biomas se dibujan aqui mismo con pixeles (no son capturas de ningun juego ni de otra tienda).
(() => {
  const { t, el, fmt, coinSvg, api, toast, modal } = Site;
  const T = {
    products: ['Productos', 'Products', 'Produtos'], store: ['Tienda', 'Store', 'Loja'],
    addBasket: ['Añadir a la cesta', 'Add to Basket', 'Adicionar à cesta'], inBasket: ['En la cesta ✓', 'In basket ✓', 'Na cesta ✓'],
    basket: ['Cesta', 'Basket', 'Cesta'], empty: ['Tu cesta está vacía.', 'Your basket is empty.', 'Sua cesta está vazia.'], remove: ['Quitar', 'Remove', 'Remover'],
    total: ['Total', 'Total', 'Total'], payCoins: ['Pagar con Bonth Coins', 'Pay with Bonth Coins', 'Pagar com Bonth Coins'], payPaypal: ['Pagar con PayPal', 'Pay with PayPal', 'Pagar com PayPal'],
    checkout: ['Comprar', 'Checkout', 'Finalizar compra'], biome: ['Elige un bioma', 'Select a Biome', 'Escolha um bioma'], none: ['Ninguno', 'None', 'Nenhum'],
    zoomIn: ['Acercar', 'Zoom in', 'Aproximar'], zoomOut: ['Alejar', 'Zoom out', 'Afastar'], spin: ['Girar solo', 'Auto rotate', 'Girar sozinho'], reset: ['Reiniciar vista', 'Reset view', 'Redefinir vista'], bg: ['Fondo', 'Background', 'Fundo'],
    loginT: ['Inicia sesión para continuar', 'Login to Store', 'Entre para continuar'], loginBar: ['Inicia sesión para continuar', 'Please login to continue!', 'Entre para continuar!'],
    loginLauncher: ['Con Bonth Client', 'Login with Bonth Client', 'Com o Bonth Client'], rec: ['Recomendado', 'Recommended', 'Recomendado'],
    loginBtn: ['Iniciar sesión con el launcher', 'Login with the launcher', 'Entrar com o launcher'], or: ['O', 'OR', 'OU'],
    guest: ['Comprar como invitado', 'Login as Guest', 'Comprar como convidado'], guestPh: ['Tu nombre de Minecraft', 'Enter your username', 'Seu nome do Minecraft'],
    diff: ['¿Cuál es la diferencia?', "What's the difference?", 'Qual é a diferença?'],
    diffSub: ['Con tu cuenta de Bonth Client tienes más cosas:', 'Logging in with your Bonth Client account unlocks a range of extra features:', 'Com sua conta do Bonth Client você tem mais coisas:'],
    dGuest: ['Invitado', 'Guest', 'Convidado'], dLogged: ['Con sesión', 'Logged In', 'Com sessão'],
    fBuy: ['Comprar cosméticos', 'Purchase cosmetics', 'Comprar cosméticos'], fGift: ['Regalar', 'Gift purchases', 'Presentear'], fHist: ['Ver lo que ya tienes', 'See what you own', 'Ver o que você tem'],
    fCoins: ['Usar Bonth Coins', 'Use coins', 'Usar Bonth Coins'], fPlus: ['Descuento de Bonth+', 'Bonth+ discount', 'Desconto do Bonth+'],
    guestAs: ['Comprando como {0}', 'Buying as {0}', 'Comprando como {0}'], change: ['Cambiar', 'Change', 'Trocar'],
    guestNote: ['Los cosméticos llegan a la cuenta {0}. Revisa bien el nombre.', 'The cosmetics go to the account {0}. Double-check the name.', 'Os cosméticos vão para a conta {0}. Confira o nome.'],
    badName: ['Escribe un nombre de Minecraft válido (3-16 letras, números o _).', 'Enter a valid Minecraft username (3-16 letters, numbers or _).', 'Digite um nome do Minecraft válido (3-16 letras, números ou _).'],
    paidCart: ['¡Pago listo! Los cosméticos ya están en la cuenta.', 'Payment done! The cosmetics are on the account.', 'Pagamento feito! Os cosméticos já estão na conta.'],
    noCoins: ['No te alcanzan las monedas ({0} de {1}).', "You don't have enough coins ({0} of {1}).", 'Moedas insuficientes ({0} de {1}).'],
    boughtAll: ['¡Listo! Ya es tuyo todo lo de la cesta.', 'Done! Everything in your basket is yours.', 'Pronto! Tudo da cesta é seu.'],
    added: ['Añadido a la cesta', 'Added to basket', 'Adicionado à cesta'], owned: ['Lo tienes', 'Owned', 'Você tem'],
    giftT: ['Regalar', 'Gift', 'Presentear'], buyNow: ['Comprar ya', 'Buy now', 'Comprar agora'], category: ['Categoría', 'Category', 'Categoria'],
    viewAll: ['Ver todo', 'View all', 'Ver tudo'],
    custom: ['Personalizar vista previa', 'Customize preview', 'Personalizar prévia'], resetP: ['Reiniciar', 'Reset', 'Redefinir'],
    pTex: ['Skin del jugador', 'Player texture', 'Skin do jogador'], arms: ['Brazos', 'Arms', 'Braços'], armsN: ['Normales (Steve)', 'Classic (Steve)', 'Normais (Steve)'], armsS: ['Finos (Alex)', 'Slim (Alex)', 'Finos (Alex)'],
    skinBonth: ['Bonth (por defecto)', 'Bonth (default)', 'Bonth (padrão)'], skinMine: ['Mi skin ({0})', 'My skin ({0})', 'Minha skin ({0})'], skinOther: ['Buscar jugador…', 'Search player…', 'Buscar jogador…'],
    skinPh: ['Nombre de Minecraft', 'Minecraft username', 'Nome do Minecraft'], skinGo: ['Buscar', 'Search', 'Buscar'], skinFail: ['No se encontró la skin de {0}', "Couldn't find {0}'s skin", 'Não foi encontrada a skin de {0}'],
    pNote: ['Es solo una vista previa: el cosmético se ve igual con tu skin en el juego.', 'This is only a preview: the cosmetic looks the same with your skin in game.', 'É só uma prévia: o cosmético fica igual com sua skin no jogo.'],
    recip: ['Destinatario', 'Recipient', 'Destinatário'], loginReq: ['Inicia sesión', 'Login required', 'Login necessário'], loginReqSub: ['Inicia sesión para comprar', 'Sign in to purchase items', 'Entre para comprar'], signIn: ['Iniciar sesión', 'Sign in', 'Entrar'],
    forYou: ['Para tu cuenta', 'For your account', 'Para sua conta'],
    visGame: ['Visible en Minecraft para todos los usuarios de Bonth Client', 'Visible in Minecraft to all Bonth Client users', 'Visível no Minecraft para todos os usuários do Bonth Client'],
    visProf: ['Visible en tu perfil de Bonth', 'Visible on your Bonth profile', 'Visível no seu perfil Bonth'],
    secure: ['Pago seguro con PayPal', 'Secure payment via PayPal', 'Pagamento seguro via PayPal'], instant: ['Disponible al instante', 'Available instantly', 'Disponível na hora'],
    lifetime: ['Para siempre', 'Lifetime', 'Para sempre'], addCart: ['Añadir al carrito', 'Add to Cart', 'Adicionar ao carrinho'], inCart: ['En el carrito ✓', 'In cart ✓', 'No carrinho ✓'],
    trySkin: ['Probar en el personaje', 'Try on skin', 'Experimentar na skin'],
    fitting: ['Probador', 'Try-on room', 'Provador'], fitOpen: ['Abrir probador', 'Open try-on room', 'Abrir provador'], fitAdded: ['{0} está en tu probador', '{0} is in your try-on room', '{0} está no seu provador'],
    fitSub: ['Mira cómo se ven juntos en tu muñeco antes de comprar. Uno por espacio: si agregas otro sombrero, cambia el que tenías.', 'See how they look together on your character before you buy. One per spot: adding another hat swaps the one you had.', 'Veja como ficam juntos no seu boneco antes de comprar. Um por espaço: outro chapéu troca o que você tinha.'],
    fitEmpty: ['Todavía no hay nada. Toca el botón de la camisa en cualquier cosmético o búscalo aquí arriba.', 'Nothing here yet. Tap the shirt button on any cosmetic or search for it above.', 'Ainda não tem nada. Toque no botão da camisa em qualquer cosmético ou procure acima.'],
    fitSearch: ['Buscar cosméticos para probar…', 'Search cosmetics to try on…', 'Buscar cosméticos para experimentar…'], fitNone: ['No hay nada con ese nombre.', 'Nothing with that name.', 'Nada com esse nome.'],
    fitToBasket: ['Pasar {0} a la cesta', 'Move {0} to basket', 'Passar {0} para a cesta'], fitClear: ['Vaciar probador', 'Clear try-on room', 'Esvaziar provador'], back: ['Volver a la tienda', 'Back to store', 'Voltar à loja']
  };
  const tt = (k, ...a) => t(T[k], ...a);
  const usd = c => '$' + Math.max(0, c / 100 - 0.01).toFixed(2); // como el resto de la tienda: 100 monedas = 0.99, 400 = 3.99
  const usdSum = list => '$' + (list.reduce((a, p) => a + Math.max(0, p - 1), 0) / 100).toFixed(2); // varios: igual que el servidor
  const NAME_RE = /^[A-Za-z0-9_]{3,16}$/;

  // ---------------- Cesta ----------------
  const KEY = 'bonthBasket';
  const Basket = {
    get() { try { const a = JSON.parse(localStorage.getItem(KEY) || '[]'); return Array.isArray(a) ? a.filter(x => typeof x === 'string').slice(0, 30) : []; } catch { return []; } },
    set(a) { try { localStorage.setItem(KEY, JSON.stringify([...new Set(a)].slice(0, 30))); } catch {} document.dispatchEvent(new Event('bonth:basket')); },
    has(id) { return Basket.get().includes(id); },
    add(id) { Basket.set([...Basket.get(), id]); },
    remove(id) { Basket.set(Basket.get().filter(x => x !== id)); },
    clear() { Basket.set([]); }
  };
  const guestName = () => { try { return localStorage.getItem('bonthGuest') || ''; } catch { return ''; } };
  const setGuest = n => { try { n ? localStorage.setItem('bonthGuest', n) : localStorage.removeItem('bonthGuest'); } catch {} };

  // Boton de la cesta (arriba a la derecha de la tienda), con el numero de cosas
  function basketButton() {
    const n = el('i', { className: 'bCount' });
    const b = el('button', { className: 'basketBtn', title: tt('basket'), onclick: openBasket }, Shop.ico('cart', 'green'), el('b', { textContent: tt('basket') }), n);
    const upd = () => { const k = Basket.get().filter(id => Shop.entry(id)).length; n.textContent = k; n.hidden = !k; b.classList.toggle('has', k > 0); };
    upd(); document.addEventListener('bonth:basket', upd);
    return b;
  }

  function openBasket() {
    const box = el('div', { className: 'box small basketBox', style: 'position:relative' });
    const m = modal(box);
    const paint = () => {
      const me = Site.me, list = Basket.get().map(id => Shop.entry(id)).filter(Boolean);
      const own = o => Shop.owned(o), payable = list.filter(o => !own(o));
      const each = payable.map(o => { const p = Shop.rest(o).price; return me && me.discount ? Math.ceil(p * (1 - me.discount)) : p; }), pay = each.reduce((a, p) => a + p, 0);
      const rows = list.length ? list.map(o => el('div', { className: 'bRow' + (own(o) ? ' got' : '') },
        el('div', { className: 'bThumb' }, o.kind === 'b' ? Shop.thumbOf(o.items[0], 96) : Shop.thumbOf(o.x, 96)),
        el('div', { className: 'bInfo' }, el('b', { textContent: Shop.nameOf(o) }), el('small', { className: 'hint', textContent: own(o) ? '✓ ' + tt('owned') : Shop.kindOf(o) })),
        el('div', { className: 'bPrice' }, el('b', { textContent: usd(Shop.rest(o).price) }), el('small', {}, coinSvg(), fmt(Shop.rest(o).price))),
        el('button', { className: 'x small', title: tt('remove'), textContent: '✕', onclick: () => { Basket.remove(o.id); paint(); } })))
        : [el('p', { className: 'hint emptyB', textContent: tt('empty') })];
      const actions = [];
      if (payable.length) {
        actions.push(el('div', { className: 'bTotal' }, el('span', { textContent: tt('total') }), el('b', { textContent: usdSum(each) }), el('small', { className: 'hint' }, ' · ', coinSvg(), fmt(pay))));
        if (me) {
          actions.push(el('button', { className: 'btn main', onclick: e => payWithCoins(e.target, payable, pay, m) }, coinSvg(), ' ', tt('payCoins')));
          actions.push(el('button', { className: 'btn paypal', textContent: tt('payPaypal'), onclick: e => payPaypal(e.target, payable, null) }));
        } else if (guestName()) {
          actions.push(el('div', { className: 'guestAs' }, '👤 ', tt('guestAs', guestName()), ' ', el('button', { className: 'linkBtn', textContent: tt('change'), onclick: () => { setGuest(''); paint(); } })));
          actions.push(el('p', { className: 'hint', textContent: tt('guestNote', guestName()) }));
          actions.push(el('button', { className: 'btn paypal', textContent: tt('payPaypal'), onclick: e => payPaypal(e.target, payable, guestName()) }));
        } else actions.push(el('button', { className: 'btn main', textContent: tt('checkout'), onclick: () => storeLogin(paint) }));
      }
      box.replaceChildren(el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }),
        el('div', { className: 'side' }, el('h3', { className: 'icoH' }, Shop.ico('cart', 'green'), tt('basket')), el('div', { className: 'bList' }, ...rows), ...actions));
    };
    paint();
    document.addEventListener('bonth:me', paint);
    m.addEventListener('closed', () => document.removeEventListener('bonth:me', paint));
  }

  // ---------------- Probador ----------------
  // Lista de cosmeticos para verlos todos juntos en tu muneco antes de comprar (uno por espacio: sombrero, capa, ...).
  const FKEY = 'bonthFitting';
  const fItem = id => { const x = Shop.itemById(id); if (x) return x; const e = Shop.entry(id); return e && e.kind === 'i' ? e.x : null; };
  const fIds = o => o.kind === 'b' ? o.items.map(i => i.id) : [o.id];
  const Fitting = {
    get() { try { const a = JSON.parse(localStorage.getItem(FKEY) || '[]'); return Array.isArray(a) ? a.filter(x => typeof x === 'string').slice(0, 20) : []; } catch { return []; } },
    set(a) { try { localStorage.setItem(FKEY, JSON.stringify([...new Set(a)].slice(0, 20))); } catch {} document.dispatchEvent(new Event('bonth:fitting')); },
    has(o) { const cur = Fitting.get(); return fIds(o).every(id => cur.includes(id)); },
    addIds(ids) {
      let cur = Fitting.get();
      for (const id of ids) {
        const x = fItem(id); if (!x) continue;
        const slot = x.emote ? 'emote' : x.slot;
        cur = cur.filter(k => { const y = fItem(k); return y && (y.emote ? 'emote' : y.slot) !== slot; });   // uno por espacio
        cur.push(id);
      }
      Fitting.set(cur);
    },
    toggle(o) {
      if (Fitting.has(o)) { const rm = fIds(o); Fitting.set(Fitting.get().filter(id => !rm.includes(id))); return false; }
      Fitting.addIds(fIds(o)); fitToast(Shop.nameOf(o)); return true;
    }
  };
  function fitToast(name) {
    document.querySelectorAll('.toast').forEach(x => x.remove());
    const n = el('div', { className: 'toast fitToast' }, el('span', { textContent: tt('fitAdded', name) }), el('button', { className: 'btn soft', onclick: () => { n.remove(); openFitting(); } }, Shop.ico('shirt', 'blue'), tt('fitOpen')));
    document.body.append(n); setTimeout(() => n.remove(), 5000);
  }
  function fittingButton() {
    const n = el('i', { className: 'bCount' });
    const b = el('button', { className: 'basketBtn fitBtn', title: tt('fitting'), onclick: openFitting }, Shop.ico('shirt', 'blue'), el('b', { textContent: tt('fitting') }), n);
    const upd = () => { const k = Fitting.get().filter(fItem).length; n.textContent = k; n.hidden = !k; b.classList.toggle('has', k > 0); };
    upd(); document.addEventListener('bonth:fitting', upd);
    return b;
  }
  function openFitting() {
    const cv = el('canvas', { width: 520, height: 640 }), side = el('div', { className: 'side fitSide' });
    const m = modal(el('div', { className: 'box fitBox', style: 'position:relative' }, el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }), el('div', { className: 'stage' }, cv), side));
    const v = new Viewer(cv, { interactive: true, ss: 1.5, yaw: 0.5, focus: { cy: 18, size: 46 } }); v.start();
    let q = '';
    const priceOf = id => { const e = Shop.entry(id); return e ? Shop.rest(e).price : 0; };
    const paint = () => {
      const ids = Fitting.get().filter(fItem), items = ids.map(fItem);
      const aura = items.find(i => i.particle), em = items.find(i => i.emote);
      v.set({ items: items.filter(i => !i.emote), aura: aura ? aura.color : null, emote: em ? em.emote : null });
      const me = Site.me, ownId = id => { const e = Shop.entry(id); return e ? Shop.owned(e) : false; };
      const payIds = ids.filter(id => !ownId(id) && priceOf(id) > 0), total = payIds.reduce((a, id) => a + priceOf(id), 0);
      const rows = ids.length ? ids.map(id => { const x = fItem(id), e = Shop.entry(id), got = ownId(id);
        return el('div', { className: 'bRow' + (got ? ' got' : '') },
          el('div', { className: 'bThumb' }, Shop.thumbOf(x, 96)),
          el('div', { className: 'bInfo' }, el('b', { textContent: Shop.TN(x) }), el('small', { className: 'hint', textContent: got ? '✓ ' + tt('owned') : e ? Shop.kindOf(e) : '' })),
          el('div', { className: 'bPrice' }, got ? null : el('small', {}, coinSvg(), fmt(priceOf(id)))),
          el('button', { className: 'x small', title: tt('remove'), textContent: '✕', onclick: () => { Fitting.set(Fitting.get().filter(k => k !== id)); } })); })
        : [el('p', { className: 'hint emptyB', textContent: tt('fitEmpty') })];
      // buscar para agregar mas cosas
      const results = el('div', { className: 'fitRes' });
      const search = el('input', { className: 'search', type: 'search', placeholder: tt('fitSearch'), value: q, oninput: e => { q = e.target.value; fillRes(); } });
      const fillRes = () => {
        const s = q.trim().toLowerCase();
        if (!s) { results.replaceChildren(); return; }
        const all = [...Object.keys(Shop.ST.items), ...Object.keys(Shop.ST.emotes || {})].map(id => Shop.entry(id)).filter(e => e && e.kind === 'i' && !ids.includes(e.id) && Shop.nameOf(e).toLowerCase().includes(s)).slice(0, 6);
        results.replaceChildren(...(all.length ? all.map(e => el('button', { className: 'fitPick', onclick: () => { Fitting.addIds([e.id]); q = ''; } }, el('div', { className: 'bThumb' }, Shop.thumbOf(e.x, 64)), el('span', { textContent: Shop.nameOf(e) }), el('b', { textContent: '＋' })))
          : [el('p', { className: 'hint', textContent: tt('fitNone') })]));
      };
      const acts = [];
      if (payIds.length) {
        acts.push(el('div', { className: 'bTotal' }, el('span', { textContent: tt('total') }), el('b', { textContent: usdSum(payIds.map(priceOf)) }), el('small', { className: 'hint' }, ' · ', coinSvg(), fmt(me && me.discount ? Math.ceil(total * (1 - me.discount)) : total))));
        acts.push(el('button', { className: 'btn main', textContent: tt('fitToBasket', payIds.length), onclick: () => { Basket.set([...Basket.get(), ...payIds]); m.close(); openBasket(); } }));
      }
      if (ids.length) acts.push(el('button', { className: 'linkBtn fitClear', textContent: tt('fitClear'), onclick: () => Fitting.set([]) }));
      side.replaceChildren(el('h3', { className: 'icoH' }, Shop.ico('shirt', 'blue'), tt('fitting')), el('p', { className: 'hint', textContent: tt('fitSub') }), search, results, el('div', { className: 'bList' }, ...rows), ...acts);
      fillRes();
      if (q) { search.focus(); search.setSelectionRange(q.length, q.length); }
    };
    paint();
    const on = () => paint();
    document.addEventListener('bonth:fitting', on); document.addEventListener('bonth:me', on);
    m.addEventListener('closed', () => { v.stop(); document.removeEventListener('bonth:fitting', on); document.removeEventListener('bonth:me', on); });
  }

  async function payWithCoins(btn, list, total, m) {
    const me = Site.me;
    if (!me.owner && (me.coins || 0) < total) { toast(tt('noCoins', fmt(me.coins || 0), fmt(total))); m.close(); Shop.coins(); return; }
    btn.disabled = true;
    try {
      for (const o of list) { await api('/buy', { id: o.id }); Basket.remove(o.id); }
      await Site.loadMe(true); toast(tt('boughtAll')); document.dispatchEvent(new Event('bonth:bought')); m.close();
    } catch (er) { toast(Site.errText(er.message)); btn.disabled = false; }
  }

  async function payPaypal(btn, list, guest, to) {
    btn.disabled = true;
    try {
      const r = await api('/pay/cart', { items: list.map(o => o.id), name: guest || undefined, to: to || undefined }, !guest);
      if (r.simulated) { toast(Shop.tt('simulated')); btn.disabled = false; return; }
      if (r.url) { try { sessionStorage.setItem('bonthCartPaying', JSON.stringify(list.map(o => o.id))); } catch {} location.href = r.url; }
    } catch (er) { toast(Site.errText(er.message)); btn.disabled = false; }
  }

  /** Ventana como la de Lunar: iniciar sesion con el launcher (recomendado) o comprar como invitado con tu nombre. */
  function storeLogin(after) {
    const inp = el('input', { className: 'guestIn', placeholder: tt('guestPh'), maxLength: 16, value: guestName() });
    const head = el('img', { className: 'guestHead', src: 'https://mc-heads.net/avatar/MHF_Steve/32', alt: '' });
    let tmr = 0;
    inp.oninput = () => { clearTimeout(tmr); tmr = setTimeout(() => { head.src = 'https://mc-heads.net/avatar/' + encodeURIComponent(NAME_RE.test(inp.value) ? inp.value : 'MHF_Steve') + '/32'; }, 350); };
    const go = () => { const n = inp.value.trim(); if (!NAME_RE.test(n)) { toast(tt('badName')); return; } setGuest(n); m.close(); after && after(); };
    inp.onkeydown = e => { if (e.key === 'Enter') go(); };
    const box = el('div', { className: 'box small storeLogin', style: 'position:relative' },
      el('div', { className: 'loginBar' }, Shop.ico('cart', 'green'), tt('loginBar')),
      el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }),
      el('div', { className: 'side' },
        el('h3', { textContent: tt('loginT') }),
        el('div', { className: 'slRow' }, el('span', {}, el('img', { src: 'logo.png', alt: '', className: 'slLogo' }), ' ', tt('loginLauncher')), el('em', { className: 'recTag', textContent: '✦ ' + tt('rec') })),
        el('button', { className: 'btn main wide', textContent: tt('loginBtn'), onclick: () => { m.close(); Site.openLogin(after); } }),
        el('div', { className: 'orLine' }, el('span', { textContent: tt('or') })),
        el('div', { className: 'slRow' }, el('span', { textContent: '👤 ' + tt('guest') }), el('button', { className: 'linkBtn', textContent: 'ⓘ ' + tt('diff'), onclick: diffInfo })),
        el('div', { className: 'guestBox' }, head, inp, el('button', { className: 'guestGo', textContent: '➜', onclick: go }))));
    const m = modal(box);
    setTimeout(() => inp.focus(), 50);
  }
  function diffInfo() {
    const ok = '✓', no = '✕', rows = [['fBuy', ok, ok], ['fGift', no, ok], ['fHist', no, ok], ['fCoins', no, ok], ['fPlus', no, ok]];
    const m = modal(el('div', { className: 'box small', style: 'position:relative' }, el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }),
      el('div', { className: 'side' }, el('h3', { textContent: tt('diff') }), el('p', { className: 'muted', textContent: tt('diffSub') }),
        el('table', { className: 'diffT' }, el('tr', {}, el('th'), el('th', { textContent: '👤 ' + tt('dGuest') }), el('th', { textContent: tt('dLogged') })),
          ...rows.map(([k, a, b]) => el('tr', {}, el('td', { textContent: tt(k) }), el('td', { className: a === ok ? 'ok' : 'no', textContent: a }), el('td', { className: b === ok ? 'ok' : 'no', textContent: b })))))));
  }

  // Vuelta de PayPal de la cesta: ?cart=paid&token=ORDEN
  async function cartReturn() {
    const q = new URLSearchParams(location.search);
    if (q.get('cart') !== 'paid' || !q.get('token')) return;
    const order = q.get('token');
    try { history.replaceState(null, '', location.pathname); } catch {}
    const wait = el('div', { className: 'payWait' }, el('div', { className: 'bar' }), el('b', { textContent: '…' }));
    document.body.append(wait);
    for (let i = 0; i < 4; i++) {
      try {
        await api('/pay/cart/capture', { order }, !!Site.token);
        wait.remove();
        try { const ids = JSON.parse(sessionStorage.getItem('bonthCartPaying') || '[]'); Basket.set(Basket.get().filter(x => !ids.includes(x))); sessionStorage.removeItem('bonthCartPaying'); } catch {}
        if (Site.token) { await Site.loadMe(true); document.dispatchEvent(new Event('bonth:bought')); }
        toast(tt('paidCart')); return;
      } catch (e) {
        if (e.status === 409) { await new Promise(r => setTimeout(r, 2500)); continue; }
        wait.remove(); toast(Site.errText(e.message)); return;
      }
    }
    wait.remove();
  }

  // ---------------- Fondos de biomas (dibujados con pixeles) ----------------
  // Escena de 160x100 "pixeles" que se agranda sin suavizar: cielo, lejanias, suelo de bloques y detalles de cada bioma.
  const BIOMES = [
    ['desert', ['Desierto', 'Desert', 'Deserto']], ['plains', ['Llanura', 'Plains', 'Planície']], ['mountains', ['Montañas', 'Mountains', 'Montanhas']],
    ['forest', ['Bosque', 'Forest', 'Floresta']], ['ocean', ['Océano', 'Ocean', 'Oceano']], ['badlands', ['Badlands', 'Badlands', 'Badlands']],
    ['swamp', ['Pantano', 'Swamp', 'Pântano']], ['ice', ['Picos de hielo', 'Ice Spikes', 'Picos de gelo']]
  ];
  const cache = {};
  function biomeUrl(id) {
    if (cache[id]) return cache[id];
    const W = 160, H = 100, c = document.createElement('canvas'); c.width = W; c.height = H;
    const g = c.getContext('2d');
    let seed = [...id].reduce((a, ch) => a * 31 + ch.charCodeAt(0), 7) >>> 0;
    const rnd = () => { seed = (seed * 1664525 + 1013904223) >>> 0; return seed / 4294967296; };
    const px = (x, y, col) => { g.fillStyle = col; g.fillRect(x | 0, y | 0, 1, 1); };
    const rect = (x, y, w, h, col) => { g.fillStyle = col; g.fillRect(x | 0, y | 0, w | 0, h | 0); };
    const sky = (a, b) => { const gr = g.createLinearGradient(0, 0, 0, H); gr.addColorStop(0, a); gr.addColorStop(0.7, b); g.fillStyle = gr; g.fillRect(0, 0, W, H); };
    const shade = (hex, k) => { const n = parseInt(hex.slice(1), 16), f = v => Math.max(0, Math.min(255, Math.round(v * k))); return `rgb(${f(n >> 16)},${f((n >> 8) & 255)},${f(n & 255)})`; };
    const noisy = (x, y, w, h, base, amt = 0.12) => { for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) px(x + i, y + j, shade(base, 1 - amt + rnd() * amt * 2)); };
    // nubes redondeadas con sombra abajo, siempre dentro de lo que se ve (el fondo se recorta a los lados: antes una nube
    // quedaba cortada en el borde y parecia un rectangulo blanco pegado arriba a la derecha)
    const clouds = (n, col = '#ffffff') => { for (let i = 0; i < n; i++) { const w = 12 + rnd() * 14 | 0, x = 30 + rnd() * (100 - w) | 0, y = 7 + rnd() * 18 | 0;
      rect(x, y, w, 3, col); rect(x + 2, y - 2, w - 6, 2, col); rect(x + 4 + (rnd() * (w - 12) | 0), y - 4, 5, 2, col); rect(x + 1, y + 3, w - 2, 1, shade(col.length === 7 ? col : '#ffffff', 0.86)); } };
    const hills = (y0, amp, col, step = 4) => { g.fillStyle = col; for (let x = 0; x < W; x += step) { const h = y0 - Math.round((Math.sin(x * 0.05 + rnd() * 0.4) + 1) * amp / 2 + rnd() * 2); g.fillRect(x, h, step, H - h); } };
    const ground = (y, top, under, topH = 2) => { noisy(0, y, W, topH, top, 0.1); noisy(0, y + topH, W, H - y - topH, under, 0.14); };
    const tree = (x, y, trunk, leaf, h = 9, r = 5) => { rect(x, y - h, 2, h, trunk); for (let j = -r; j <= r; j++) for (let i = -r; i <= r; i++) if (i * i + j * j <= r * r + 1) px(x + 1 + i, y - h - 2 + j, shade(leaf, 0.85 + rnd() * 0.3)); };
    const GY = 72;
    switch (id) {
      case 'desert':
        sky('#7fb8ff', '#d9ecff'); rect(122, 10, 9, 9, '#fff6b0'); clouds(3); hills(GY - 2, 10, '#d8c38a'); hills(GY + 2, 6, '#e3d09a');
        ground(GY, '#e9d79f', '#d7c184', 3);
        for (const x of [24, 70, 128]) { const h = 9 + (rnd() * 6 | 0); noisy(x, GY - h, 3, h, '#3f8a3a', 0.15); rect(x - 2, GY - h + 4, 2, 2, '#3f8a3a'); rect(x + 3, GY - h + 6, 2, 2, '#3f8a3a'); }
        for (const x of [45, 98, 150]) { rect(x, GY - 3, 1, 3, '#8a5a2b'); px(x - 1, GY - 4, '#8a5a2b'); px(x + 1, GY - 5, '#8a5a2b'); }
        break;
      case 'plains':
        sky('#6fb2ff', '#cfe8ff'); rect(20, 10, 9, 9, '#fff6b0'); clouds(5); hills(GY - 6, 12, '#5d9a4a'); hills(GY - 1, 6, '#6aaa52');
        ground(GY, '#73b84f', '#8b6440', 3);
        for (const x of [36, 112]) tree(x, GY, '#6b4a2b', '#3f8f34');
        for (let i = 0; i < 26; i++) { const x = rnd() * W | 0; px(x, GY - 1, ['#e8e23a', '#e0453a', '#ffffff', '#c86cf0'][i % 4]); }
        break;
      case 'mountains':
        sky('#8ec1ff', '#e2f0ff'); clouds(4);
        for (const [cx, hh, w] of [[40, 52, 46], [100, 62, 56], [150, 44, 40]]) for (let y = 0; y < hh; y++) { const half = (y / hh) * w / 2; for (let x = -half; x <= half; x++) px(cx + x, GY - hh + y, y < hh * 0.28 ? shade('#f2f6fb', 0.95 + rnd() * 0.08) : shade('#8b9096', 0.85 + rnd() * 0.25)); }
        ground(GY, '#6c9f4e', '#7e8388', 2);
        break;
      case 'forest':
        sky('#79b0ee', '#cfe3f5'); clouds(3); hills(GY - 6, 10, '#2f6a2c');
        ground(GY, '#4f8f3a', '#7a5636', 3);
        for (let i = 0; i < 12; i++) tree(6 + i * 13 + (rnd() * 4 | 0), GY, '#5a3d22', i % 3 ? '#2f7a2a' : '#3f8b2f', 10 + (rnd() * 6 | 0), 6);
        break;
      case 'ocean': {
        const gr = g.createLinearGradient(0, 0, 0, H); gr.addColorStop(0, '#1a6fb6'); gr.addColorStop(1, '#0b2f5e'); g.fillStyle = gr; g.fillRect(0, 0, W, H);
        for (let i = 0; i < 40; i++) rect(rnd() * W, rnd() * 50, 3 + rnd() * 6, 1, 'rgba(160,220,255,.25)');
        ground(GY + 6, '#d9c98f', '#c4b37a', 2);
        for (const [x, col] of [[18, '#e0457a'], [44, '#f08a3a'], [76, '#c94bd8'], [104, '#e0457a'], [132, '#4fd0b0'], [150, '#f0d040']]) { const h = 8 + (rnd() * 10 | 0); for (let j = 0; j < h; j++) { rect(x + Math.round(Math.sin(j * 0.7) * 1.5), GY + 6 - j, 2, 1, shade(col, 0.8 + rnd() * 0.3)); if (j % 3 === 0) rect(x - 2, GY + 6 - j, 6, 1, shade(col, 0.9)); } }
        for (let i = 0; i < 14; i++) { const x = rnd() * W | 0; for (let j = 0; j < 6 + rnd() * 8; j++) px(x + Math.round(Math.sin(j) ), GY + 5 - j, '#3fa04a'); }
        break; }
      case 'badlands':
        sky('#8fc0f0', '#f2dcc0'); clouds(2);
        for (const [cx, hh, w] of [[34, 40, 50], [118, 48, 70]]) for (let y = 0; y < hh; y++) { const half = w / 2 - Math.max(0, (hh * 0.4 - y)) * 0.3; for (let x = -half; x <= half; x++) { const band = ['#b8643a', '#d08a4a', '#a24a2e', '#e0a35a', '#c27248', '#8f3f2a'][Math.floor((GY - hh + y) / 3) % 6]; px(cx + x, GY - hh + y, shade(band, 0.9 + rnd() * 0.15)); } }
        ground(GY, '#c7743f', '#b5652f', 2);
        for (const x of [70, 150]) { rect(x, GY - 3, 1, 3, '#7a4a20'); px(x + 1, GY - 4, '#7a4a20'); }
        break;
      case 'swamp':
        sky('#7a9ab0', '#b9c7b4'); clouds(3, '#e8ece4'); hills(GY - 4, 8, '#3d5a33');
        noisy(0, GY, W, 4, '#3e5a3a', 0.12); noisy(0, GY + 4, W, H - GY - 4, '#4a6b4f', 0.1);
        for (let i = 0; i < 12; i++) rect(rnd() * W, GY + 1 + rnd() * 3, 4, 1, '#5c8f3a');
        for (const x of [30, 92, 140]) { tree(x, GY, '#4a3a26', '#4b6a2e', 12, 7); for (let k = 0; k < 6; k++) rect(x - 6 + k * 3, GY - 14, 1, 6 + (rnd() * 5 | 0), '#55782f'); }
        break;
      case 'ice':
        sky('#a9cfff', '#eef6ff'); clouds(3);
        for (const [x, h] of [[18, 40], [42, 26], [70, 52], [96, 30], [126, 46], [150, 24]]) for (let y = 0; y < h; y++) { const w = Math.max(1, Math.round((y / h) * 6)); for (let i = -w; i <= w; i++) px(x + i, GY - h + y, shade('#bfe0ff', 0.88 + rnd() * 0.18)); }
        ground(GY, '#f4f8fc', '#cfe0f0', 3);
        break;
    }
    // un poco de luz arriba y oscuro abajo para que el personaje resalte
    const v = g.createLinearGradient(0, 0, 0, H); v.addColorStop(0, 'rgba(255,255,255,0.04)'); v.addColorStop(1, 'rgba(0,0,0,0.28)'); g.fillStyle = v; g.fillRect(0, 0, W, H);
    return cache[id] = c.toDataURL();
  }
  const BG_KEY = 'bonthBiome';
  const curBiome = () => { try { const b = localStorage.getItem(BG_KEY); return b === null ? 'plains' : b; } catch { return 'plains'; } };
  function applyBiome(stage, id) {
    stage.classList.toggle('noBiome', !id);
    stage.style.backgroundImage = id ? `url("${biomeUrl(id)}")` : '';
  }
  function pickBiome(stage) {
    const grid = el('div', { className: 'biomeGrid' }, ...BIOMES.map(([id, nm]) => el('button', { className: 'biome' + (curBiome() === id ? ' on' : ''), onclick: () => choose(id) }, el('div', { className: 'bImg', style: `background-image:url("${biomeUrl(id)}")` }), el('b', { textContent: t(nm) }))),
      el('button', { className: 'biome none' + (!curBiome() ? ' on' : ''), onclick: () => choose('') }, el('div', { className: 'bImg' }, el('span', { textContent: '✕' })), el('b', { textContent: tt('none') })));
    const m = modal(el('div', { className: 'box small biomeBox', style: 'position:relative' }, el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }), el('div', { className: 'side' }, el('h3', {}, '🖼 ', tt('biome')), grid)));
    function choose(id) { try { localStorage.setItem(BG_KEY, id); } catch {} applyBiome(stage, id); m.close(); }
  }

  // ---------------- Pagina del cosmetico ----------------
  let pageViewer = null;
  function page(o, main, back) {
    if (pageViewer) { pageViewer.stop(); pageViewer = null; }
    // El lienzo toma el tamano real del recuadro (antes 520x520 estirado: el muneco se veia borroso y con dientes).
    // Tope de pixeles para que siga fluido, porque el muneco se dibuja pixel a pixel.
    const cv = el('canvas', { width: 640, height: 480 });
    const stage = el('div', { className: 'pStage' }, cv);
    const fit = () => { const w = stage.clientWidth, h = stage.clientHeight; if (!w || !h) return;
      const q = Math.min(window.devicePixelRatio || 1, Math.sqrt(520000 / (w * h))), W2 = Math.round(w * q), H2 = Math.round(h * q);
      if (cv.width !== W2 || cv.height !== H2) { cv.width = W2; cv.height = H2; } };
    try { new ResizeObserver(fit).observe(stage); } catch { addEventListener('resize', fit); }
    applyBiome(stage, curBiome());
    const items = o.kind === 'b' ? o.items : [o.x];
    const backView = items.length === 1 && (items[0].slot === 'cape' || items[0].slot === 'back' || items[0].view === 'back');
    const mini = items.length === 1 && (items[0].id === 'mini-me' || /^(brown|panda|polar)-bear$/.test(items[0].id));
    const em = items.length === 1 && items[0].emote, aura = items.find(i => i.particle);
    // Primero se ve el cosmetico solo (sin el muneco); el boton de la persona lo pone en el personaje de Bonth.
    // Emotes y Mini-Me/osos siempre van con el personaje (sin el no se entienden).
    const needBody = !!em || mini || items.some(i => i.slot === 'gloves' || i.slot === 'shoes');
    let onSkin = needBody;
    const alone = items.map(x => (x.slot === 'cape' || x.slot === 'back') ? { ...x, cubes: (x.cubes || []).map(q => q.from && q.to ? { ...q, from: [q.from[0], q.from[1], q.from[2] - 3.5], to: [q.to[0], q.to[1], q.to[2] - 3.5] } : q) } : x);
    const soloFocus = (() => {   // encuadre del cosmetico solo: lo alto y ancho de sus cubos
      let lo = 99, hi = -99, w = 0;
      for (const x of alone) for (const q of x.cubes || []) {
        const ys = q.poly ? [q.poly[1], q.poly[4], q.poly[7], q.poly[10]] : q.from && q.to ? [q.from[1], q.to[1]] : [];
        const xs = q.poly ? [q.poly[0], q.poly[3], q.poly[6], q.poly[9]] : q.from && q.to ? [q.from[0], q.to[0]] : [];
        for (const y of ys) { lo = Math.min(lo, y); hi = Math.max(hi, y); }
        for (const xx of xs) w = Math.max(w, Math.abs(xx));
      }
      if (hi < lo) return { cy: 18, size: 46 };
      return { cy: (lo + hi) / 2, size: Math.max(12, (hi - lo) * 1.5 + 4, w * 2 * 1.35 + 4) };
    })();
    const bodyBase = { cy: 18, size: mini ? 40 : 46 };
    let base = onSkin ? bodyBase : soloFocus;
    const v = new Viewer(cv, { interactive: true, ss: 1, auto: false, yaw: backView ? 3.64 : 0.5, focus: { ...base }, mannequin: onSkin });
    const setLook = () => { v.mannequin = onSkin; v.set({ items: onSkin ? items : alone, aura: aura ? aura.color : null, emote: em || null }); base = onSkin ? bodyBase : soloFocus; v.focus = { ...base }; };
    setLook();
    // Bucle con requestAnimationFrame (antes 20 cuadros por segundo con setTimeout: se veia a saltos). El giro va por tiempo,
    // no por cuadro, y si la PC tarda en dibujar se baja la calidad un poco en vez de trabarse.
    let spin = true, raf = 0, last = performance.now(), slow = 0;
    const loop = now => {
      if (!cv.isConnected) return;
      raf = requestAnimationFrame(loop);
      const dt = Math.min(100, now - last); last = now;
      if (document.hidden) return;
      if (spin && !v.drag) v.yaw += dt * 0.0005;
      const t0 = performance.now(); v.draw(now, true); const ms = performance.now() - t0;
      slow = slow * 0.9 + ms * 0.1;
      if (slow > 24 && v.ss > 0.75) { v.ss = Math.max(0.75, v.ss - 0.05); slow = 14; } else if (slow < 10 && v.ss < 1) { v.ss = Math.min(1, v.ss + 0.05); slow = 14; }
    };
    raf = requestAnimationFrame(loop);
    pageViewer = { stop: () => cancelAnimationFrame(raf) };
    const ctl = (ic, tip, fn) => el('button', { className: 'pCtl', title: tip, onclick: fn }, ic);
    const zoom = k => { v.focus = { ...v.focus, size: Math.max(14, Math.min(70, v.focus.size * k)) }; };
    stage.append(el('div', { className: 'pCtls' },
      ctl('＋', tt('zoomIn'), () => zoom(0.85)), ctl('－', tt('zoomOut'), () => zoom(1.18)),
      ctl('⟳', tt('spin'), e => { spin = !spin; e.currentTarget.classList.toggle('on', spin); }),
      ctl('🖼', tt('bg'), () => pickBiome(stage)),
      ctl('↺', tt('reset'), () => { v.focus = { ...base }; v.yaw = backView ? 3.64 : 0.5; })));
    stage.querySelectorAll('.pCtl')[2].classList.add('on');
    if (!needBody) {   // boton para ponerlo en el personaje de Bonth
      const skinBtn = el('button', { className: 'skinTry', onclick: () => { onSkin = !onSkin; skinBtn.classList.toggle('on', onSkin); setLook(); } }, Shop.ico('person'), el('span', { textContent: tt('trySkin') }));
      stage.append(skinBtn);
    }

    const side = el('div', { className: 'pSide pCard' });
    const svgI = d => { const x = document.createElementNS('http://www.w3.org/2000/svg', 'svg'); x.setAttribute('viewBox', '0 0 24 24'); x.setAttribute('class', 'si'); x.innerHTML = d; return x; };
    const IC = { users: '<path d="M16 19v-1.5a3.5 3.5 0 0 0-3.5-3.5h-5A3.5 3.5 0 0 0 4 17.5V19M10 10.5a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM20 19v-1.5a3.5 3.5 0 0 0-2.6-3.4M15.5 4.6a3 3 0 0 1 0 5.8"/>', user: '<path d="M18 20v-1.5A3.5 3.5 0 0 0 14.5 15h-5A3.5 3.5 0 0 0 6 18.5V20M12 11.5a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7z"/>',
      card: '<rect x="3" y="6" width="18" height="13" rx="2"/><path d="M3 10.5h18M7 15h3"/>', bolt: '<path d="M13 3L5 13.5h6L10 21l8-10.5h-6z"/>', login: '<path d="M10 17l5-5-5-5M15 12H4M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4"/>', inf: '<path d="M7.5 15.5C5.6 15.5 4 13.9 4 12s1.6-3.5 3.5-3.5c3.5 0 5.5 7 9 7 1.9 0 3.5-1.6 3.5-3.5s-1.6-3.5-3.5-3.5c-3.5 0-5.5 7-9 7z"/>' };
    const paintSide = () => {
      const me = Site.me, have = Shop.owned(o), r = Shop.rest(o), pay = me && me.discount && r.price > 0 ? Math.ceil(r.price * (1 - me.discount)) : r.price;
      const inB = Basket.has(o.id), rel = Shop.ST.released && Shop.ST.released[o.id];
      // boton grande de carrito y debajo, mitad y mitad: regalar y comprar ya
      const btns = have ? [el('button', { className: 'btn soft big wide', disabled: true, textContent: '✓ ' + tt('owned') })] : o.price > 0 ? [
        el('button', { className: 'btn cartBig' + (inB ? ' done' : ''), onclick: () => { if (inB) { openBasket(); return; } Basket.add(o.id); toast(tt('added')); paintSide(); } }, Shop.ico('cart'), inB ? tt('inCart') : tt('addCart')),
        el('div', { className: 'halfRow' },
          el('button', { className: 'btn half giftH', onclick: () => { if (Site.needLogin(paintSide)) Shop.gift(o); } }, Shop.ico('gift'), tt('giftT')),
          el('button', { className: 'btn half buyH', onclick: () => Shop.open(o) }, svgI(IC.bolt), tt('buyNow')))
      ] : [el('button', { className: 'btn cartBig', textContent: Shop.tt('getFree'), onclick: () => Shop.open(o) })];
      const recip = me ? el('div', { className: 'recip' }, el('img', { src: Site.head(me.name, 32), alt: '' }), el('div', {}, el('b', { textContent: me.name }), el('small', { textContent: tt('forYou') })))
        : el('div', { className: 'recip' }, el('div', { className: 'rIco' }, svgI(IC.login)), el('div', {}, el('b', { textContent: tt('loginReq') }), el('small', { textContent: tt('loginReqSub') })), el('button', { className: 'btn main sm', textContent: tt('signIn'), onclick: () => Site.openLogin(paintSide) }));
      side.replaceChildren(...[
        me && me.discount && r.price > 0 ? el('span', { className: 'offTag', textContent: '🏷 -' + Math.round(me.discount * 100) + '% Bonth+' }) : null,
        el('h1', { textContent: Shop.nameOf(o) }),
        o.price > 0 && !have ? el('div', { className: 'pLife' }, svgI(IC.inf), tt('lifetime')) : null,
        o.price > 0 && !have ? el('div', { className: 'pPrice' }, pay < r.price ? el('s', { textContent: usd(r.price) }) : null, el('b', { textContent: usd(pay) }), el('span', { className: 'or', textContent: ' ' + Shop.tt('or') + ' ' }), el('span', { className: 'coinsP' }, coinSvg(), fmt(pay)))
          : have ? el('div', { className: 'pPrice owned', textContent: '✓ ' + tt('owned') }) : el('div', { className: 'pPrice', textContent: Shop.tt('free') }),
        el('div', { className: 'pMeta' }, el('div', {}, '🎨 ', el('b', { textContent: Shop.kindOf(o) })),
          rel ? el('div', {}, '📅 ' + Shop.tt('released') + ' ', el('b', { textContent: new Date(rel).toLocaleDateString(I18N.lang === 'en' ? 'en-US' : I18N.lang === 'pt' ? 'pt-BR' : 'es-ES', { year: 'numeric', month: 'long', day: 'numeric', timeZone: 'UTC' }) })) : null),
        o.kind === 'b' ? el('div', { className: 'inc' }, o.items.map(x => el('div', {}, Shop.thumbOf(x, 120), Shop.TN(x)))) : null,
        el('hr', { className: 'pSep' }),
        o.price > 0 && !have ? el('div', { className: 'pLbl', textContent: tt('recip') }) : null,
        o.price > 0 && !have ? recip : null,
        el('div', { className: 'pVis' }, el('span', {}, svgI(IC.users), tt('visGame')), el('span', {}, svgI(IC.user), tt('visProf'))),
        el('div', { className: 'pBtns col' }, ...btns),
        o.price > 0 && !have ? el('div', { className: 'pTrust' }, el('span', {}, svgI(IC.card), tt('secure')), el('span', {}, svgI(IC.bolt), tt('instant'))) : null].filter(Boolean));
    };
    // Personalizar la vista previa (como Laby): elegir la skin del muñeco (la de Bonth, la tuya o la de cualquier jugador) y el tipo de brazos
    const SKIN_KEY = 'bonthPreviewSkin';
    let skinName = (() => { try { return localStorage.getItem(SKIN_KEY) || ''; } catch { return ''; } })(), slim = false;
    const fetchSkin = async name => {
      for (const u of [`https://mc-heads.net/skin/${encodeURIComponent(name)}`, `https://minotar.net/skin/${encodeURIComponent(name)}`]) {
        try { const r = await fetch(u, { signal: AbortSignal.timeout(8000) }); if (!r.ok) continue; const b = await r.blob(); return await new Promise(ok => { const fr = new FileReader(); fr.onload = () => ok(fr.result); fr.readAsDataURL(b); }); } catch {}
      }
      return null;
    };
    const applySkin = async (name, quiet) => {
      if (!name) { await Viewer.setSkin('bonth-skin.png', slim); skinName = ''; }
      else { const url = await fetchSkin(name); if (!url) { if (!quiet) toast(tt('skinFail', name)); return false; } await Viewer.setSkin(url, slim); skinName = name; }
      try { skinName ? localStorage.setItem(SKIN_KEY, skinName) : localStorage.removeItem(SKIN_KEY); } catch {}
      if (!onSkin && !needBody) { onSkin = true; setLook(); const sb = stage.querySelector('.skinTry'); if (sb) sb.classList.add('on'); }
      paintCustom(); return true;
    };
    const custom = el('div', { className: 'pCustom pCard' });
    const paintCustom = () => {
      const me = Site.me, opts = [['', tt('skinBonth')]];
      if (me) opts.push([me.name, tt('skinMine', me.name)]);
      if (skinName && (!me || skinName !== me.name)) opts.push([skinName, skinName]);
      opts.push(['?', tt('skinOther')]);
      const sel = el('select', { onchange: e => { const v = e.target.value; if (v === '?') { search.hidden = false; inp.focus(); e.target.value = skinName; return; } applySkin(v); } }, ...opts.map(([v, n]) => el('option', { value: v, textContent: n, selected: v === skinName })));
      const inp = el('input', { placeholder: tt('skinPh'), maxLength: 16, onkeydown: e => { if (e.key === 'Enter') go.click(); } });
      const go = el('button', { className: 'btn main sm', textContent: tt('skinGo'), onclick: async () => { const n = inp.value.trim(); if (!NAME_RE.test(n)) { toast(tt('badName')); return; } go.disabled = true; await applySkin(n); go.disabled = false; } });
      const search = el('div', { className: 'skinSearch', hidden: true }, inp, go);
      const arms = el('select', { onchange: async e => { slim = e.target.value === 's'; await applySkin(skinName, true); } }, el('option', { value: 'n', textContent: tt('armsN'), selected: !slim }), el('option', { value: 's', textContent: tt('armsS'), selected: slim }));
      const head = skinName ? el('img', { className: 'selHead', src: Site.head(skinName, 24), alt: '' }) : el('img', { className: 'selHead', src: 'logo.png', alt: '' });
      custom.replaceChildren(
        el('div', { className: 'cTop' }, el('b', {}, '🎨 ', tt('custom')), el('button', { className: 'cReset', onclick: () => { slim = false; applySkin(''); } }, '↺ ', tt('resetP'))),
        el('div', { className: 'cGrid' },
          el('label', {}, el('span', { textContent: tt('pTex') }), el('div', { className: 'selWrap' }, head, sel)),
          el('label', {}, el('span', { textContent: tt('arms') }), arms)),
        search,
        el('p', { className: 'hint', textContent: tt('pNote') }));
    };
    paintCustom();
    if (skinName) applySkin(skinName, true);
    paintSide();
    const crumbs = el('div', { className: 'crumbs' }, el('a', { href: 'store', textContent: '⌂ ' + tt('store'), onclick: e => { e.preventDefault(); back(); } }), ' / ', el('span', { textContent: tt('products') }), ' / ', el('b', { textContent: Shop.nameOf(o) }));
    main.replaceChildren(el('div', { className: 'pTop' }, crumbs, basketButton()), el('div', { className: 'pWrap' }, el('div', { className: 'pLeft' }, stage, custom), side));
    const upd = () => { if (side.isConnected) { paintSide(); paintCustom(); } else ['bonth:me', 'bonth:basket', 'bonth:bought'].forEach(ev => document.removeEventListener(ev, upd)); };
    ['bonth:me', 'bonth:basket', 'bonth:bought'].forEach(ev => document.addEventListener(ev, upd));
    window.scrollTo({ top: 0 });
  }

  // ---------------- Tira de categorias (como Lunar) ----------------
  function catStrip(onPick) {
    const ST = Shop.ST, slots = {};
    for (const id of Object.keys(ST.items)) { const x = Shop.itemById(id), g = x && (x.group || x.slot); if (x && !slots[g]) slots[g] = x; }
    const order = ['aura', 'cape', 'country', 'hat', 'back', 'face', 'gloves', 'shoes'];
    const tiles = [];
    if (ST.bundles.length) tiles.push(['b', Shop.T_bundles(), ST.bundles[0].items && Shop.itemById(ST.bundles[0].items[0])]);
    for (const s of order) if (slots[s]) tiles.push([s, t(Shop.SLOT[s]), slots[s]]);
    const em = Object.keys(ST.emotes || {}).map(id => Shop.entry(id)).find(Boolean);
    if (em) tiles.push(['emote', t(Shop.SLOT.emote), em.x]);
    return el('div', { className: 'catStrip' }, ...tiles.map(([k, name, x]) => el('button', { className: 'catTile', onclick: () => onPick(k) },
      el('div', { className: 'ctImg' }, x ? (x.slot === 'cape' && window.capeThumb3d ? Shop.capeImg(x, 120) : Shop.thumbOf(x, 120)) : null), el('b', { textContent: name }))));
  }

  window.ShopPage = { page, basketButton, openBasket, catStrip, Basket, cartReturn, biomeUrl, Fitting, fittingButton, openFitting };
  document.addEventListener('DOMContentLoaded', cartReturn);
})();
