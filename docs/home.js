// Portada
(() => {
  const { t, el, html, RAW, DISCORD } = Site;
  const T = {
    pill: ['Gratis · Windows · {0} jugando ahora', 'Free · Windows · {0} playing now', 'Grátis · Windows · {0} jogando agora'], pill0: ['Gratis para Windows', 'Free for Windows', 'Grátis para Windows'],
    h1: ['Juega <em>mejor</em> con tus amigos.', 'Play <em>better</em> with your friends.', 'Jogue <em>melhor</em> com seus amigos.'],
    lead: ['Bonth Client es un cliente de Minecraft con HUD, mods de PvP, cosméticos 3D, amigos y chat, en un launcher que se actualiza solo.', 'Bonth Client is a Minecraft client with HUD, PvP mods, 3D cosmetics, friends and chat, in a launcher that updates itself.', 'Bonth Client é um cliente de Minecraft com HUD, mods de PvP, cosméticos 3D, amigos e chat, em um launcher que se atualiza sozinho.'],
    dl: ['Descargar gratis', 'Download for free', 'Baixar grátis'], seeStore: ['Ver la tienda', 'See the store', 'Ver a loja'],
    vers: ['Versiones', 'Versions', 'Versões'], cos: ['Cosméticos', 'Cosmetics', 'Cosméticos'], price: ['Precio', 'Price', 'Preço'], freeW: ['Gratis', 'Free', 'Grátis'],
    kFeat: ['Todo en uno', 'All in one', 'Tudo em um'], hFeat: ['Lo que trae Bonth Client', 'What Bonth Client brings', 'O que o Bonth Client traz'],
    f: [
      ['🎯', ['Mods de PvP y HUD', 'PvP mods & HUD', 'Mods de PvP e HUD'], ['Keystrokes, CPS, armadura, coordenadas, mira personalizada y más. Muévelos donde quieras con Shift derecho.', 'Keystrokes, CPS, armor, coordinates, custom crosshair and more. Move them anywhere with Right Shift.', 'Keystrokes, CPS, armadura, coordenadas, mira personalizada e mais. Mova com Shift direito.']],
      ['🧥', ['Cosméticos 3D', '3D cosmetics', 'Cosméticos 3D'], ['Capas, alas, sombreros, mascotas y auras que ven todos los que usan Bonth Client.', 'Capes, wings, hats, pets and auras that everyone using Bonth Client can see.', 'Capas, asas, chapéus, mascotes e auras que todos com Bonth Client veem.']],
      ['💬', ['Amigos y chat', 'Friends & chat', 'Amigos e chat'], ['Mira quién está jugando, habla en privado o en grupos y únete a su servidor, desde el launcher o dentro del juego.', 'See who is playing, chat privately or in groups and join their server, from the launcher or in game.', 'Veja quem está jogando, converse no privado ou em grupos e entre no servidor deles, pelo launcher ou no jogo.']],
      ['⚡', ['Rápido', 'Fast', 'Rápido'], ['Sodium en las versiones nuevas y OptiFine en 1.8.9, ya instalados. Sin configurar nada.', 'Sodium on new versions and OptiFine on 1.8.9, already installed. Nothing to set up.', 'Sodium nas versões novas e OptiFine na 1.8.9, já instalados. Sem configurar nada.']],
      ['📍', ['Waypoints y capturas', 'Waypoints & screenshots', 'Waypoints e capturas'], ['Marca lugares en el mundo y guarda tus capturas en una galería dentro del juego.', 'Mark places in the world and keep your screenshots in an in-game gallery.', 'Marque lugares no mundo e guarde suas capturas numa galeria no jogo.']],
      ['🔄', ['Se actualiza solo', 'Updates itself', 'Atualiza sozinho'], ['El launcher y los mods se actualizan solos cada vez que sale algo nuevo.', 'The launcher and mods update themselves whenever something new comes out.', 'O launcher e os mods se atualizam sozinhos sempre que sai algo novo.']]
    ],
    kVer: ['Compatibilidad', 'Compatibility', 'Compatibilidade'], hVer: ['De 1.8.9 a la última', 'From 1.8.9 to the latest', 'Da 1.8.9 à última'],
    pVer: ['Elige la versión en el launcher y juega: Bonth Client instala Minecraft, Fabric o Forge y los mods por ti. Tu cuenta de Microsoft y tus cosméticos van contigo en todas.', 'Pick the version in the launcher and play: Bonth Client installs Minecraft, Fabric or Forge and the mods for you. Your Microsoft account and cosmetics come with you on all of them.', 'Escolha a versão no launcher e jogue: o Bonth Client instala Minecraft, Fabric ou Forge e os mods por você. Sua conta Microsoft e seus cosméticos vão com você em todas.'],
    plusH: ['Hazte <span class="plusTxt">Bonth+</span>', 'Get <span class="plusTxt">Bonth+</span>', 'Seja <span class="plusTxt">Bonth+</span>'],
    plusP: ['Un + de color al lado de tu nombre, 15% menos en la tienda, un cosmético gratis cada 2 semanas y más.', 'A colored + next to your name, 15% off in the store, a free cosmetic every 2 weeks and more.', 'Um + colorido ao lado do seu nome, 15% de desconto na loja, um cosmético grátis a cada 2 semanas e mais.'],
    plusB: ['Ver Bonth+', 'See Bonth+', 'Ver Bonth+'],
    kNews: ['Novedades', "What's new", 'Novidades'], hNews: ['Últimas noticias', 'Latest news', 'Últimas notícias'], allNews: ['Ver todas →', 'See all →', 'Ver todas →'],
    hFaq: ['Preguntas frecuentes', 'FAQ', 'Perguntas frequentes'],
    faq: [
      [['¿Es gratis?', 'Is it free?', 'É grátis?'], ['Sí. El cliente y todos los mods son gratis. Solo los cosméticos y Bonth+ son opcionales.', 'Yes. The client and all mods are free. Only cosmetics and Bonth+ are optional.', 'Sim. O cliente e todos os mods são grátis. Só os cosméticos e o Bonth+ são opcionais.']],
      [['¿Necesito Minecraft original?', 'Do I need a Minecraft account?', 'Preciso do Minecraft original?'], ['Sí: inicias sesión con tu cuenta de Microsoft, igual que en el launcher oficial. Tu contraseña va directo a Microsoft.', 'Yes: you sign in with your Microsoft account, just like the official launcher. Your password goes straight to Microsoft.', 'Sim: você entra com sua conta Microsoft, igual ao launcher oficial. Sua senha vai direto para a Microsoft.']],
      [['¿Me pueden banear en servidores?', 'Can I get banned on servers?', 'Posso ser banido em servidores?'], ['Bonth Client no trae trampas. En servidores como Hypixel se desactiva solo lo que no está permitido (como el freelook).', "Bonth Client has no cheats. On servers like Hypixel, anything that isn't allowed (like freelook) turns off by itself.", 'O Bonth Client não tem trapaças. Em servidores como o Hypixel, o que não é permitido (como o freelook) desliga sozinho.']],
      [['¿Por qué Windows muestra un aviso al instalar?', 'Why does Windows show a warning?', 'Por que o Windows mostra um aviso?'], ['Porque el instalador aún no tiene firma digital de pago. Haz clic en "Más información" y "Ejecutar de todas formas". Descárgalo solo de esta web o de nuestro Discord.', 'Because the installer doesn\'t have a paid digital signature yet. Click "More info" and "Run anyway". Only download it from this site or our Discord.', 'Porque o instalador ainda não tem assinatura digital paga. Clique em "Mais informações" e "Executar assim mesmo". Baixe só deste site ou do nosso Discord.']],
      [['¿Cómo consigo Bonth Coins?', 'How do I get Bonth Coins?', 'Como consigo Bonth Coins?'], ['En los sorteos y eventos de nuestro Discord, con códigos, y muy pronto comprándolas aquí en la web.', 'In our Discord giveaways and events, with codes, and very soon by buying them here on the site.', 'Nos sorteios e eventos do nosso Discord, com códigos, e em breve comprando aqui no site.']],
      [['¿Puedo usar solo los mods?', 'Can I use just the mods?', 'Posso usar só os mods?'], ['Sí: en Descargas están los .jar de cada versión para ponerlos en tu carpeta mods (Fabric) o con Forge en 1.8.9.', 'Yes: Downloads has the .jar for each version to drop into your mods folder (Fabric), or with Forge on 1.8.9.', 'Sim: em Downloads estão os .jar de cada versão para colocar na sua pasta mods (Fabric) ou com Forge na 1.8.9.']]
    ],
    ctaH: ['¿Listo para jugar?', 'Ready to play?', 'Pronto para jogar?'], ctaP: ['Descárgalo, inicia sesión con Microsoft y entra con tus amigos en un minuto.', 'Download it, sign in with Microsoft and jump in with your friends in a minute.', 'Baixe, entre com a Microsoft e jogue com seus amigos em um minuto.'], join: ['Únete al Discord', 'Join the Discord', 'Entre no Discord']
  };
  const main = document.getElementById('main');
  let viewer, cycle, online = 0, news = [];
  document.title = 'Bonth Client — ' + t(['El cliente de Minecraft para jugar con tus amigos', 'The Minecraft client to play with your friends', 'O cliente de Minecraft para jogar com seus amigos']);

  function paint() {
    if (viewer) viewer.stop(); clearInterval(cycle);
    const cv = el('canvas', { width: 520, height: 690 });
    const pill = el('span', { className: 'pill' }, el('i'), online ? t(T.pill, online) : t(T.pill0));
    main.replaceChildren(...[
      el('section', { className: 'homeHero' },
        el('div', {}, pill, html('h1', { style: 'margin-top:18px' }, t(T.h1)), el('p', { className: 'lead', textContent: t(T.lead) }),
          el('div', { className: 'row' }, el('a', { className: 'btn main big', href: 'download' }, '⬇ ', t(T.dl)), el('a', { className: 'btn soft big', href: 'store', textContent: t(T.seeStore) })),
          el('div', { className: 'stats' }, el('div', {}, el('b', { textContent: '1.8.9 – 26.x' }), el('span', { textContent: t(T.vers) })), el('div', { className: 'cosN' }, el('b', { textContent: '—' }), el('span', { textContent: t(T.cos) })), el('div', {}, el('b', { textContent: t(T.freeW) }), el('span', { textContent: t(T.price) })))),
        el('div', { className: 'heroStage' }, cv)),
      el('section', { className: 'block' }, el('div', { className: 'kicker', textContent: t(T.kFeat) }), el('div', { className: 'sh' }, el('h2', { textContent: t(T.hFeat) })),
        el('div', { className: 'features' }, T.f.map(([ic, h, p]) => el('div', { className: 'feat' }, el('div', { className: 'ic', textContent: ic }), el('h3', { textContent: t(h) }), el('p', { textContent: t(p) }))))),
      el('section', { className: 'block split' },
        el('div', {}, el('div', { className: 'kicker', textContent: t(T.kVer) }), el('h2', { style: 'font-size:34px;margin-bottom:12px', textContent: t(T.hVer) }), el('p', { className: 'muted', textContent: t(T.pVer) })),
        el('div', { className: 'panel' }, el('div', { className: 'versions' }, ['1.8.9', '1.19.4', '1.20.1', '1.20.2', '1.20.3', '1.20.4', '1.20.5', '1.20.6', '1.21', '1.21.1', '1.21.2', '1.21.3', '1.21.4', '1.21.5', '1.21.6', '1.21.7', '1.21.8', '1.21.9', '1.21.10', '1.21.11', '26.1', '26.1.1', '26.1.2', '26.2', '26.3', '26.4'].map(v => el('span', { textContent: v }))))),
      el('section', { className: 'block plusBand' }, el('div', {}, html('h2', {}, t(T.plusH)), el('p', { className: 'muted', style: 'margin-top:8px;font-size:17px', textContent: t(T.plusP) })), el('a', { className: 'btn plus big', href: 'plus', textContent: t(T.plusB) })),
      news.length ? el('section', { className: 'block' }, el('div', { className: 'kicker', textContent: t(T.kNews) }), el('div', { className: 'sh' }, el('h2', { textContent: t(T.hNews) }), el('a', { className: 'muted', style: 'margin-left:auto', href: 'news', textContent: t(T.allNews) })), el('div', { className: 'newsGrid' }, news.slice(0, 3).map(newsCard))) : null,
      el('section', { className: 'block faq', id: 'faq' }, el('div', { className: 'sh' }, el('h2', { textContent: t(T.hFaq) })), T.faq.map(([q, a]) => el('details', {}, el('summary', { textContent: t(q) }), el('p', { textContent: t(a) })))),
      el('section', { className: 'block cta' }, el('h2', { textContent: t(T.ctaH) }), el('p', { className: 'muted', style: 'margin-bottom:24px', textContent: t(T.ctaP) }),
        el('div', { className: 'row', style: 'justify-content:center' }, el('a', { className: 'btn main big', href: 'download', textContent: t(T.dl) }), el('a', { className: 'btn soft big', href: DISCORD, target: '_blank', rel: 'noopener', textContent: t(T.join) })))].filter(Boolean));
    requestAnimationFrame(() => {
      viewer = Shop.liveViewer(cv, null);
      Shop.load().then(({ ST }) => {
        const n = main.querySelector('.cosN b'); if (n) n.textContent = Object.keys(ST.items).length + '+';
        // el muneco va cambiando de cosmetico: destacados y luego capas al azar
        const pool = [...ST.featured, ...Object.keys(ST.items).filter(id => ST.items[id] > 0)].map(Shop.entry).filter(o => o && o.kind === 'i').slice(0, 12);
        let i = 0; const next = () => { if (!pool.length) return; const o = pool[i++ % pool.length]; const aura = o.x.particle; viewer.yaw = o.x.slot === 'cape' || o.x.slot === 'back' ? 3.64 : 0.5; viewer.set({ items: [o.x], aura: aura ? o.x.color : null }); };
        next(); cycle = setInterval(next, 3500);
      }).catch(() => {});
    });
  }
  const newsCard = n => el('a', { className: 'newsCard', href: 'news?id=' + encodeURIComponent(n.id) }, el('div', { className: 'img', style: n.image ? `background-image:url("${n.image}")` : '' }), el('div', { className: 'b' }, el('small', { textContent: n.date || '' }), el('h3', { textContent: n['title_' + I18N.lang] || n.title }), el('p', { className: 'muted', style: 'font-size:14px', textContent: n['text_' + I18N.lang] || n.text || '' })));
  window.newsCard = newsCard;
  paint();
  fetch(Site.API, { signal: AbortSignal.timeout(9000) }).then(r => r.json()).then(j => { online = j.online || 0; const p = main.querySelector('.pill'); if (p && online) p.lastChild.textContent = t(T.pill, online); }).catch(() => {});
  fetch(RAW + 'content/content.json?t=' + Math.floor(Date.now() / 60000)).then(r => r.json()).then(j => { news = j.news || []; paint(); }).catch(() => {});
  document.addEventListener('bonth:lang', paint);
})();
