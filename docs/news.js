// Noticias: las mismas del launcher (content/content.json). /news?id=xxx abre una.
(() => {
  const { t, el, RAW } = Site;
  const T = { title: ['Noticias', 'News', 'Notícias'], sub: ['Lo nuevo de Bonth Client: actualizaciones, eventos y la tienda.', "What's new in Bonth Client: updates, events and the store.", 'O que há de novo no Bonth Client: atualizações, eventos e a loja.'], back: ['← Todas las noticias', '← All news', '← Todas as notícias'], none: ['No hay noticias todavía.', 'No news yet.', 'Ainda não há notícias.'], nf: ['No encontramos esa noticia.', "We couldn't find that article.", 'Não encontramos essa notícia.'] };
  const main = document.getElementById('main');
  let news = null;
  const tr = (n, f) => n[f + '_' + I18N.lang] || n[f] || '';
  const card = n => el('a', { className: 'newsCard', href: 'news?id=' + encodeURIComponent(n.id) }, el('div', { className: 'img', style: n.image ? `background-image:url("${n.image}")` : '' }), el('div', { className: 'b' }, el('small', { textContent: n.date || '' }), el('h3', { textContent: tr(n, 'title') }), el('p', { className: 'muted', style: 'font-size:14px', textContent: tr(n, 'text') })));
  function paint() {
    if (!news) return;
    const id = new URLSearchParams(location.search).get('id');
    if (id) {
      const n = news.find(x => x.id === id);
      document.title = (n ? tr(n, 'title') : t(T.title)) + ' — Bonth Client';
      main.replaceChildren(el('article', { className: 'article' }, el('a', { className: 'muted', href: 'news', textContent: t(T.back) }),
        n ? [el('h1', { textContent: tr(n, 'title') }), el('small', { className: 'muted', textContent: n.date || '' }), n.image ? el('img', { src: n.image, alt: '', style: 'margin-top:18px' }) : null, ...(tr(n, 'body') || tr(n, 'text')).split('\n').filter(Boolean).map(p => el('p', { textContent: p }))]
          : el('p', { className: 'empty', textContent: t(T.nf) })));
      return;
    }
    document.title = t(T.title) + ' — Bonth Client';
    main.replaceChildren(el('div', { className: 'pageHead' }, el('h1', { textContent: t(T.title) }), el('p', { textContent: t(T.sub) })),
      news.length ? el('div', { className: 'newsGrid' }, news.map(card)) : el('p', { className: 'empty', textContent: t(T.none) }));
  }
  fetch(RAW + 'content/content.json?t=' + Math.floor(Date.now() / 60000)).then(r => r.json()).then(j => { news = j.news || []; paint(); }).catch(() => { news = []; paint(); });
  document.addEventListener('bonth:lang', paint);
})();
