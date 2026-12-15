// Pagina de la tienda: destacado, packs, secciones y catalogo completo con filtros.
(() => {
  const { t, el, fmt, coinSvg } = Site;
  const T = {
    store: ['Tienda', 'Store', 'Loja'], featured: ['Destacado', 'Featured', 'Destaque'], packs: ['Packs', 'Bundles', 'Pacotes'], all: ['Todo', 'All', 'Tudo'],
    view: ['Ver', 'View', 'Ver'], catalog: ['Todo el catálogo', 'Full catalog', 'Catálogo completo'], search: ['Buscar…', 'Search…', 'Buscar…'],
    none: ['No hay nada con ese filtro.', 'Nothing matches that filter.', 'Nada com esse filtro.'],
    heroTxt: ['Lo más nuevo de la tienda. Gíralo para verlo por todos lados.', 'The newest thing in the store. Drag it to see every side.', 'O mais novo da loja. Gire para ver de todos os lados.'],
    error: ['No se pudo cargar la tienda. Prueba otra vez en un rato.', "Couldn't load the store. Try again in a bit.", 'Não foi possível carregar a loja. Tente de novo daqui a pouco.'],
    coins: ['Conseguir monedas', 'Get coins', 'Conseguir moedas'], mine: ['Lo que no tengo', "What I don't own", 'O que não tenho']
  };
  let filter = '', query = '', notMine = false, heroV;
  const main = document.getElementById('main');
  document.title = t(T.store) + ' — Bonth Client';

  function paint() {
    if (!Shop.ST) return;
    const { ST, entry, card, nameOf, priceEl, liveViewer, open, SLOT } = Shop;
    if (heroV) heroV.stop();
    const me = Site.me, parts = [];
    parts.push(el('div', { className: 'storeTop' }, el('h1', { textContent: t(T.store) }),
      me ? el('div', { className: 'balance' }, coinSvg(), fmt(me.coins)) : null,
      el('button', { className: 'btn soft', textContent: '＋ ' + t(T.coins), onclick: Shop.coins })));
    const feat = ST.featured.map(entry).filter(Boolean), hero = feat[0];
    if (hero) {
      const cv = el('canvas', { width: 480, height: 640 });
      parts.push(el('div', { className: 'storeHero' },
        el('div', { className: 'info' }, el('span', { className: 'tag', textContent: t(T.featured) }), el('h1', { textContent: nameOf(hero) }),
          el('p', { textContent: hero.kind === 'b' ? t(['{0} cosméticos', '{0} cosmetics', '{0} cosméticos'], hero.items.length) : t(T.heroTxt) }),
          el('div', { className: 'row' }, priceEl(hero.price, hero.worth, true), el('button', { className: 'btn main', textContent: t(T.view), onclick: () => open(hero) }))),
        el('div', { className: 'stage' }, cv)));
      requestAnimationFrame(() => { heroV = liveViewer(cv, hero); });
    }
    const sec = (title, ids, packs) => { const cards = ids.map(entry).filter(Boolean).map(card); return cards.length ? el('section', { className: 'st' }, el('div', { className: 'sh' }, el('h2', { textContent: title })), el('div', { className: 'grid' + (packs ? ' packs' : '') }, cards)) : null; };
    parts.push(sec(t(T.featured), feat.slice(1).map(o => o.id)));
    parts.push(sec(t(T.packs), ST.bundles.map(b => b.id), true));
    for (const s of ST.sections) parts.push(sec(s['name_' + I18N.lang] || s.name, (s.ids || []).filter(id => entry(id))));
    const allIds = [...ST.bundles.map(b => b.id), ...Object.keys(ST.items)];
    const kinds = [['', t(T.all)], ['b', t(T.packs)], ...Object.keys(SLOT).filter(s => Object.keys(ST.items).some(id => { const x = Shop.itemById(id); return x && x.slot === s; })).map(s => [s, t(SLOT[s])])];
    const grid = el('div', { className: 'grid' });
    const fill = () => {
      const q = query.trim().toLowerCase();
      const list = allIds.map(entry).filter(Boolean).filter(o => (!filter || (filter === 'b' ? o.kind === 'b' : o.kind === 'i' && o.x.slot === filter)) && (!q || nameOf(o).toLowerCase().includes(q)) && (!notMine || !Shop.owned(o)));
      grid.replaceChildren(...(list.length ? list.map(card) : [el('p', { className: 'empty', textContent: t(T.none) })]));
    };
    const chips = el('div', { className: 'chips' }, kinds.map(([k, n]) => el('button', { className: 'chip' + (filter === k ? ' on' : ''), textContent: n, onclick: e => { filter = k; chips.querySelectorAll('.chip').forEach(c => c.classList.toggle('on', c === e.target)); fill(); } })),
      me ? el('button', { className: 'chip' + (notMine ? ' on' : ''), textContent: t(T.mine), onclick: e => { notMine = !notMine; e.target.classList.toggle('on', notMine); fill(); } }) : null);
    const search = el('input', { className: 'search', type: 'search', placeholder: t(T.search), value: query, oninput: e => { query = e.target.value; fill(); } });
    fill();
    parts.push(el('section', { className: 'st', id: 'all' }, el('div', { className: 'sh' }, el('h2', { textContent: t(T.catalog) })), el('div', { className: 'tools' }, chips, search), grid));
    main.replaceChildren(...parts.filter(Boolean));
    // /store?item=id abre directo ese cosmetico (asi lo abre el launcher)
    const want = new URLSearchParams(location.search).get('item');
    if (want && !paint.opened) { paint.opened = true; const o = entry(want); if (o) open(o); }
  }
  Shop.load().then(paint).catch(e => { console.error(e); main.replaceChildren(el('div', { className: 'loading', textContent: t(T.error) })); });
  ['bonth:lang', 'bonth:me', 'bonth:bought'].forEach(ev => document.addEventListener(ev, paint));
})();
