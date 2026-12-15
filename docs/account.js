// Mi cuenta: monedas, Bonth+, canjear codigo y lo que tienes.
(() => {
  const { t, el, fmt, coinSvg, api, toast, head } = Site;
  const T = {
    title: ['Mi cuenta', 'My account', 'Minha conta'], need: ['Inicia sesión con el launcher para ver tu cuenta.', 'Sign in with the launcher to see your account.', 'Entre com o launcher para ver sua conta.'], login: ['Iniciar sesión', 'Sign in', 'Entrar'],
    coins: ['Bonth Coins', 'Bonth Coins', 'Bonth Coins'], plus: ['Bonth+', 'Bonth+', 'Bonth+'], items: ['Cosméticos', 'Cosmetics', 'Cosméticos'],
    noPlus: ['No tienes', "You don't have it", 'Você não tem'], month: ['Mes {0}', 'Month {0}', 'Mês {0}'], forever: ['Para siempre', 'Forever', 'Para sempre'], until: ['hasta {0}', 'until {0}', 'até {0}'],
    getCoins: ['Conseguir monedas', 'Get coins', 'Conseguir moedas'], store: ['Ir a la tienda', 'Go to the store', 'Ir para a loja'],
    redeem: ['Canjear un código', 'Redeem a code', 'Resgatar um código'], code: ['Código', 'Code', 'Código'], ok: ['Canjear', 'Redeem', 'Resgatar'], done: ['¡Código canjeado!', 'Code redeemed!', 'Código resgatado!'],
    mine: ['Lo que tienes', 'What you own', 'O que você tem'], empty: ['Todavía no tienes cosméticos. ¡Mira la tienda!', "You don't have any cosmetics yet. Check the store!", 'Você ainda não tem cosméticos. Veja a loja!'],
    equip: ['Póntelos en el launcher → Armario. Todo lo que compras aquí aparece allí al momento.', 'Equip them in the launcher → Wardrobe. Anything you buy here shows up there instantly.', 'Equipe no launcher → Armário. Tudo que você compra aqui aparece lá na hora.'],
    owner: ['Owner', 'Owner', 'Owner'], logout: ['Cerrar sesión', 'Sign out', 'Sair']
  };
  const main = document.getElementById('main');
  let done = false;
  function paint() {
    document.title = t(T.title) + ' — Bonth Client';
    const me = Site.me;
    if (!me) {
      if (!done) { main.replaceChildren(el('div', { className: 'loading', textContent: '…' })); return; }
      main.replaceChildren(el('div', { className: 'loading' }, el('p', { style: 'margin-bottom:18px', textContent: t(T.need) }), el('button', { className: 'btn main big', textContent: t(T.login), onclick: () => Site.openLogin() })));
      return;
    }
    const p = me.plus, code = el('input', { maxLength: 40, placeholder: 'ABCD-1234', style: 'text-transform:uppercase' });
    const grid = el('div', { className: 'grid' });
    main.replaceChildren(
      el('div', { className: 'acctHead' }, el('img', { src: head(me.name, 128), alt: '' }),
        el('div', {}, el('h1', {}, me.name, p ? el('span', { className: 'plusBadge', textContent: 'Bonth+' }) : null, me.owner ? el('span', { className: 'status fixed', textContent: t(T.owner) }) : null), el('p', { className: 'muted', textContent: t(T.equip) })),
        el('div', { className: 'grow' }), el('button', { className: 'btn soft', textContent: t(T.logout), onclick: () => Site.logout() })),
      el('div', { className: 'statGrid' },
        el('div', { className: 'stat' }, el('small', { textContent: t(T.coins) }), el('b', { className: 'price', style: 'font-size:28px' }, coinSvg(), fmt(me.coins)), el('button', { className: 'btn soft', style: 'margin-top:12px', textContent: '＋ ' + t(T.getCoins), onclick: () => Shop.load().then(Shop.coins) })),
        el('div', { className: 'stat' }, el('small', { textContent: t(T.plus) }), el('b', { className: p ? 'plusTxt' : '', textContent: p ? (p.permanent ? t(T.forever) : t(T.month, p.months)) : t(T.noPlus) }), p && p.until && !p.permanent ? el('small', { className: 'muted', textContent: t(T.until, new Date(p.until).toLocaleDateString(I18N.lang)) }) : el('a', { className: 'btn soft', style: 'margin-top:12px', href: 'plus', textContent: 'Bonth+' })),
        el('div', { className: 'stat' }, el('small', { textContent: t(T.items) }), el('b', { textContent: (me.items || []).length }), el('a', { className: 'btn soft', style: 'margin-top:12px', href: 'store', textContent: t(T.store) }))),
      el('div', { className: 'panel', style: 'margin-bottom:30px' }, el('h3', { style: 'margin-bottom:10px', textContent: t(T.redeem) }),
        el('div', { className: 'row' }, el('label', { className: 'field', style: 'flex:1;margin:0' }, code), el('button', { className: 'btn main', textContent: t(T.ok), onclick: async e => {
          if (!code.value.trim()) return; e.target.disabled = true;
          try { await api('/claim', { code: code.value }); toast(t(T.done)); code.value = ''; await Site.loadMe(true); } catch (er) { toast(er.message); } e.target.disabled = false;
        } }))),
      el('div', { className: 'sh' }, el('h2', { textContent: t(T.mine) })), grid);
    Shop.load().then(() => { const own = (me.items || []).map(Shop.entry).filter(Boolean); grid.replaceChildren(...(own.length ? own.map(Shop.card) : [el('p', { className: 'empty', textContent: t(T.empty) })])); }).catch(() => {});
  }
  paint();
  Site.loadMe().then(() => { done = true; paint(); });
  ['bonth:lang', 'bonth:me'].forEach(e => document.addEventListener(e, () => { done = true; paint(); }));
})();
