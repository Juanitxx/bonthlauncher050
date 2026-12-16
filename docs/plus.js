// Bonth+
(() => {
  const { t, el, html, api, toast } = Site;
  const T = {
    h1: ['<span class="plusTxt">Bonth+</span>', '<span class="plusTxt">Bonth+</span>', '<span class="plusTxt">Bonth+</span>'],
    sub: ['El rango premium de Bonth Client. Apoya el proyecto y llévate beneficios en todas las versiones.', "Bonth Client's premium rank. Support the project and get perks on every version.", 'O rank premium do Bonth Client. Apoie o projeto e ganhe benefícios em todas as versões.'],
    month: ['/ mes', '/ month', '/ mês'], soon: ['Muy pronto', 'Coming soon', 'Em breve'], buy: ['Hacerme Bonth+', 'Get Bonth+', 'Quero Bonth+'],
    active: ['Tienes Bonth+ · mes {0}', 'You have Bonth+ · month {0}', 'Você tem Bonth+ · mês {0}'], forever: ['Tienes Bonth+ para siempre', 'You have Bonth+ forever', 'Você tem Bonth+ para sempre'],
    sim: ['Los pagos todavía están en modo de prueba: aún no se cobra nada.', 'Payments are still in test mode: nothing is charged yet.', 'Os pagamentos ainda estão em modo de teste: nada é cobrado ainda.'],
    perks: [
      ['✚', ['Icono exclusivo', 'Exclusive icon', 'Ícone exclusivo'], ['Un + al lado de tu B, sobre tu cabeza y en el tab. Cambia de color cada mes que sigas, y al año llega el arcoíris.', 'A + next to your B, above your head and in the tab list. It changes color every month you stay, and after a year comes the rainbow.', 'Um + ao lado do seu B, sobre sua cabeça e no tab. Muda de cor a cada mês, e com um ano chega o arco-íris.']],
      ['🏷', ['15% menos en la tienda', '15% off in the store', '15% de desconto na loja'], ['Pagas menos Bonth Coins en cada compra, en el launcher y aquí en la web.', 'You pay fewer Bonth Coins on every purchase, in the launcher and here on the site.', 'Você paga menos Bonth Coins em cada compra, no launcher e aqui no site.']],
      ['🎁', ['Un cosmético gratis cada 2 semanas', 'A free cosmetic every 2 weeks', 'Um cosmético grátis a cada 2 semanas'], ['Lo reclamas en la tienda del launcher.', 'Claim it in the launcher store.', 'Resgate na loja do launcher.']],
      ['💎', ['Cosméticos exclusivos', 'Exclusive cosmetics', 'Cosméticos exclusivos'], ['Cosas que solo tienen los Bonth+.', 'Things only Bonth+ members have.', 'Coisas que só os Bonth+ têm.']],
      ['💬', ['Rol en Discord', 'Discord role', 'Cargo no Discord'], ['Un rol de Bonth+ en nuestro servidor de Discord.', 'A Bonth+ role in our Discord server.', 'Um cargo de Bonth+ no nosso servidor do Discord.']]
    ],
    colors: ['Los colores de tu +', 'Your + colors', 'As cores do seu +'], mo: ['Mes {0}', 'Month {0}', 'Mês {0}']
  };
  const COLORS = ['#FF4D4D', '#FF8A3D', '#FFD23F', '#7CFF6B', '#2EE6A6', '#39C5FF', '#4D7CFF', '#9B5CFF', '#FF5CE1', '#FFFFFF', '#FFB800'];
  const main = document.getElementById('main');
  const show = Shop.plusShow(false); // los exclusivos de Bonth+ pasando uno por uno (se crea una vez y no se reinicia al repintar)
  let plus = { price: '$2.99', available: false };
  function paint() {
    document.title = 'Bonth+ — Bonth Client';
    const me = Site.me, p = me && me.plus;
    main.replaceChildren(
      el('section', { className: 'block plusBand', style: 'margin-top:40px' },
        el('div', {}, html('h1', { style: 'font-size:56px;line-height:1' }, t(T.h1)), el('p', { className: 'muted', style: 'font-size:18px;margin-top:12px;max-width:560px', textContent: t(T.sub) })),
        el('div', { style: 'text-align:center;display:flex;flex-direction:column;gap:10px;align-items:center' },
          el('div', {}, el('b', { style: 'font-size:44px', textContent: plus.price }), el('span', { className: 'muted', textContent: ' ' + t(T.month) })),
          p ? el('span', { className: 'plusBadge', textContent: p.permanent ? t(T.forever) : t(T.active, p.months) })
            : el('button', { className: 'btn plus big', textContent: plus.available ? t(T.buy) : t(T.soon), disabled: !plus.available, onclick: async () => { if (!Site.needLogin()) return; try { const r = await api('/pay/create', { plus: true }); if (r.simulated) toast(t(T.sim)); else if (r.url) location.href = r.url; } catch { toast(t('offline')); } } }))),
      el('section', { className: 'block' }, show),
      el('section', { className: 'block features' }, T.perks.map(([ic, h, d]) => el('div', { className: 'feat' }, el('div', { className: 'ic', style: 'background:rgba(155,92,255,.16)', textContent: ic }), el('h3', { textContent: t(h) }), el('p', { textContent: t(d) })))),
      el('section', { className: 'block' }, el('div', { className: 'sh' }, el('h2', { textContent: t(T.colors) })),
        el('div', { className: 'versions' }, [...COLORS.map((c, i) => el('span', {}, el('b', { style: `color:${c};font-size:18px`, textContent: '+ ' }), t(T.mo, i + 1))), el('span', {}, el('b', { className: 'plusTxt', style: 'font-size:18px', textContent: '+ ' }), t(T.mo, 12))])));
  }
  paint();
  Shop_load();
  function Shop_load() { fetch(Site.API + '/store').then(r => r.json()).then(s => { if (s.plus) { plus = { ...plus, ...s.plus }; paint(); } }).catch(() => {}); }
  ['bonth:lang', 'bonth:me'].forEach(e => document.addEventListener(e, paint));
})();
