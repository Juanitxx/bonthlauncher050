// Pagina de la tienda: destacado, packs, secciones y catalogo completo con filtros.
(() => {
  const { t, el, fmt, coinSvg } = Site;
  const T = {
    store: ['Tienda', 'Store', 'Loja'], featured: ['Destacado', 'Featured', 'Destaque'], packs: ['Packs', 'Bundles', 'Pacotes'], all: ['Todo', 'All', 'Tudo'],
    view: ['Ver', 'View', 'Ver'], catalog: ['Todo el catálogo', 'Full catalog', 'Catálogo completo'], search: ['Buscar…', 'Search…', 'Buscar…'],
    none: ['No hay nada con ese filtro.', 'Nothing matches that filter.', 'Nada com esse filtro.'],
    heroTxt: ['Lo más nuevo de la tienda. Gíralo para verlo por todos lados.', 'The newest thing in the store. Drag it to see every side.', 'O mais novo da loja. Gire para ver de todos os lados.'],
    error: ['No se pudo cargar la tienda. Prueba otra vez en un rato.', "Couldn't load the store. Try again in a bit.", 'Não foi possível carregar a loja. Tente de novo daqui a pouco.'],
    coins: ['Conseguir monedas', 'Get coins', 'Conseguir moedas'], mine: ['Lo que no tengo', "What I don't own", 'O que não tenho'],
    owned: ['Lo que ya tengo', 'What I own', 'O que já tenho'], count: ['Tienes {0} de {1} cosméticos de la tienda', 'You own {0} of {1} store cosmetics', 'Você tem {0} de {1} cosméticos da loja'],
    login: ['Inicia sesión para ver lo que ya tienes y no comprarlo dos veces.', 'Sign in to see what you already own and avoid buying it twice.', 'Entre para ver o que você já tem e não comprar duas vezes.'], signIn: ['Iniciar sesión', 'Sign in', 'Entrar']
  };
  let filter = '', query = '', notMine = false, onlyMine = false, heroV;
  const main = document.getElementById('main');
  document.title = t(T.store) + ' — Bonth Client';

  function paint() {
    if (!Shop.ST) return;
    const { ST, entry, card, nameOf, priceEl, liveViewer, open, SLOT } = Shop;
    if (heroV) heroV.stop();
    const me = Site.me, parts = [];
    parts.push(el('div', { className: 'storeTop' }, el('h1', { textContent: t(T.store) }),
      me ? el('div', { className: 'balance' }, coinSvg(), fmt(me.coins)) : null,
      el('button', { className: 'btn soft', textContent: '＋ ' + t(T.coins), onclick: Shop.coins }), ShopPage.basketButton()));
    // categorias con su cosmetico (como Lunar): filtran el catalogo y bajan hasta el
    parts.push(ShopPage.catStrip(k => { filter = k; paint(); const a = document.getElementById('all'); if (a) a.scrollIntoView({ behavior: 'smooth' }); }));
    const feat = ST.featured.map(entry).filter(Boolean), hero = feat[0];
    if (hero) {
      const cv = el('canvas', { width: 480, height: 640 });
      parts.push(el('div', { className: 'storeHero' },
        el('div', { className: 'info' }, el('span', { className: 'tag', textContent: t(T.featured) }), el('h1', { textContent: nameOf(hero) }),
          el('p', { textContent: hero.kind === 'b' ? t(['{0} cosméticos', '{0} cosmetics', '{0} cosméticos'], hero.items.length) : t(T.heroTxt) }),
          el('div', { className: 'row' }, priceEl(hero.price, hero.worth, true), el('button', { className: 'btn main', textContent: t(T.view), onclick: () => Shop.route(hero) }))),
        el('div', { className: 'stage' }, cv)));
      requestAnimationFrame(() => { heroV = liveViewer(cv, hero); });
    }
    const sec = (title, ids, packs) => { const cards = ids.map(entry).filter(Boolean).map(card); return cards.length ? el('section', { className: 'st' }, el('div', { className: 'sh' }, el('h2', { textContent: title })), el('div', { className: 'grid' + (packs ? ' packs' : '') }, cards)) : null; };
    parts.push(sec(t(T.featured), feat.slice(1).map(o => o.id)));
    parts.push(sec(t(T.packs), ST.bundles.map(b => b.id), true));
    for (const s of ST.sections) parts.push(sec(s['name_' + I18N.lang] || s.name, (s.ids || []).filter(id => entry(id))));
    const allIds = [...ST.bundles.map(b => b.id), ...Object.keys(ST.items), ...Object.keys(ST.emotes || {})];
    const kinds = [['', t(T.all)], ['b', t(T.packs)], ...Object.keys(SLOT).filter(s => [...Object.keys(ST.items), ...Object.keys(ST.emotes || {})].some(id => { const o = Shop.entry(id), x = o && o.x; return x && (x.group || x.slot) === s; })).map(s => [s, t(SLOT[s])])];
    const grid = el('div', { className: 'grid' });
    const fill = () => {
      const q = query.trim().toLowerCase();
      const list = allIds.map(entry).filter(Boolean).filter(o => (!filter || (filter === 'b' ? o.kind === 'b' : o.kind === 'i' && (o.x.group || o.x.slot) === filter)) && (!q || nameOf(o).toLowerCase().includes(q)) && (!notMine || !Shop.owned(o)) && (!onlyMine || Shop.owned(o) || (o.kind === 'b' && Shop.rest(o).have > 0)));
      grid.replaceChildren(...(list.length ? list.map(card) : [el('p', { className: 'empty', textContent: t(T.none) })]));
    };
    const chips = el('div', { className: 'chips' }, kinds.map(([k, n]) => el('button', { className: 'chip' + (filter === k ? ' on' : ''), textContent: n, onclick: e => { filter = k; chips.querySelectorAll('.chip').forEach(c => c.classList.toggle('on', c === e.target)); fill(); } })),
      me ? el('button', { className: 'chip mineChip' + (notMine ? ' on' : ''), textContent: t(T.mine), onclick: e => { notMine = !notMine; onlyMine = false; chips.querySelectorAll('.mineChip').forEach(c => c.classList.toggle('on', c === e.target && notMine)); fill(); } }) : null,
      me ? el('button', { className: 'chip mineChip' + (onlyMine ? ' on' : ''), textContent: '✓ ' + t(T.owned), onclick: e => { onlyMine = !onlyMine; notMine = false; chips.querySelectorAll('.mineChip').forEach(c => c.classList.toggle('on', c === e.target && onlyMine)); fill(); } }) : null);
    // cuantos cosmeticos de la tienda tienes (o aviso de iniciar sesion para verlo)
    const storeIds = Object.keys(ST.items), ownedN = me && me.items ? storeIds.filter(id => me.items.includes(id)).length : 0;
    const mineBar = me ? el('div', { className: 'mineBar' }, el('b', { textContent: '✓ ' }), t(T.count, ownedN, storeIds.length))
      : el('div', { className: 'mineBar login' }, '🔒 ' + t(T.login) + ' ', el('button', { className: 'btn soft', textContent: t(T.signIn), onclick: () => Site.openLogin() }));
    const search = el('input', { className: 'search', type: 'search', placeholder: t(T.search), value: query, oninput: e => { query = e.target.value; fill(); } });
    fill();
    parts.push(el('section', { className: 'st', id: 'all' }, el('div', { className: 'sh' }, el('h2', { textContent: t(T.catalog) })), mineBar, el('div', { className: 'tools' }, chips, search), grid));
    main.replaceChildren(...parts.filter(Boolean));
  }
  // /store?item=id: pagina propia de ese cosmetico (asi tambien lo abre el launcher)
  function render() {
    const want = new URLSearchParams(location.search).get('item'), o = want && Shop.ST ? Shop.entry(want) : null;
    if (o) { if (heroV) heroV.stop(); ShopPage.page(o, main, () => { history.pushState(null, '', 'store'); render(); }); document.title = Shop.nameOf(o) + ' — Bonth Client'; return; }
    document.title = t(T.store) + ' — Bonth Client';
    paint();
  }
  Shop.route = o => { history.pushState({ item: o.id }, '', 'store?item=' + encodeURIComponent(o.id)); render(); };
  addEventListener('popstate', render);
  Shop.load().then(x => { render(x); try { if (new URLSearchParams(location.search).get('coins')) { history.replaceState(null, '', location.pathname); Shop.coins(); } } catch {} }).catch(e => { console.error(e); main.replaceChildren(el('div', { className: 'loading', textContent: t(T.error) })); });
  ['bonth:lang', 'bonth:me', 'bonth:bought'].forEach(ev => document.addEventListener(ev, () => { if (!new URLSearchParams(location.search).get('item')) paint(); }));
})();
