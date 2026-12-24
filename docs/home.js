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
    h1b: ['Cliente de Minecraft <em>gratis</em>.', 'Free Minecraft <em>client</em>.', 'Cliente de Minecraft <em>grátis</em>.'],
    lead2: ['Juega de 1.8.9 a la última versión desde un solo launcher: más de 40 mods de PvP y HUD, más FPS, modpacks, mods de Modrinth, cosméticos 3D y amigos.', 'Play 1.8.9 to the latest version from one launcher: 40+ PvP and HUD mods, more FPS, modpacks, Modrinth mods, 3D cosmetics and friends.', 'Jogue da 1.8.9 à última versão em um só launcher: mais de 40 mods de PvP e HUD, mais FPS, modpacks, mods do Modrinth, cosméticos 3D e amigos.'],
    dlWin: ['Descargar para Windows', 'Download for Windows', 'Baixar para Windows'], other: ['Otras descargas', 'Other downloads', 'Outros downloads'],
    hLauncher: ['Tu launcher de Minecraft.', 'Your Minecraft launcher.', 'Seu launcher de Minecraft.'],
    three: [
      ['🗂', ['Tus versiones', 'Your versions', 'Suas versões'], ['Cada versión con sus propios mods, mundos y ajustes.', 'Each version with its own mods, worlds and settings.', 'Cada versão com seus próprios mods, mundos e ajustes.']],
      ['🧩', ['Mods y modpacks', 'Mods & modpacks', 'Mods e modpacks'], ['Busca en Modrinth e instala con un clic, o arma tu modpack.', 'Search Modrinth and install in one click, or build your modpack.', 'Busque no Modrinth e instale com um clique, ou monte seu modpack.']],
      ['👥', ['Juega con amigos', 'Play together', 'Jogue com amigos'], ['Mira quién está en línea, chatea y únete a su servidor.', 'See who is online, chat and join their server.', 'Veja quem está online, converse e entre no servidor deles.']]
    ],
    hPacks: ['Tus modpacks, a tu manera.', 'Your modpacks, your way.', 'Seus modpacks, do seu jeito.'],
    pPacks: ['Crea un modpack para cualquier versión, ponle nombre e icono, mete los mods que quieras y juega con un clic. Exporta tu modpack en un archivo .bnt para pasárselo a tus amigos.', 'Create a modpack for any version, give it a name and icon, add the mods you want and play in one click. Export it as a .bnt file to share with your friends.', 'Crie um modpack para qualquer versão, dê nome e ícone, coloque os mods que quiser e jogue com um clique. Exporte em um arquivo .bnt para seus amigos.'],
    tryIt: ['Pruébalo en Bonth Client →', 'Try it in Bonth Client →', 'Experimente no Bonth Client →'],
    hMods: ['Todos tus mods, ordenados.', 'All your mods, organized.', 'Todos os seus mods, organizados.'],
    pMods: ['Cada mod con su foto, versión y archivo. Actívalos, desactívalos o bórralos de a varios, y ábrelos en Modrinth con un clic.', 'Every mod with its icon, version and file. Enable, disable or remove several at once, and open them on Modrinth in one click.', 'Cada mod com sua foto, versão e arquivo. Ative, desative ou apague vários de uma vez e abra no Modrinth com um clique.'],
    hClient: ['Un cliente de Minecraft con más de 40 mods.', 'A Minecraft client with 40+ mods.', 'Um cliente de Minecraft com mais de 40 mods.'],
    pClient: ['Todo se configura dentro del juego con Shift derecho: HUD, PvP, mira, zoom y más.', 'Everything is set up in game with Right Shift: HUD, PvP, crosshair, zoom and more.', 'Tudo é configurado no jogo com Shift direito: HUD, PvP, mira, zoom e mais.'],
    chips: [['Keystrokes', 'Keystrokes', 'Keystrokes'], ['CPS', 'CPS', 'CPS'], ['Zoom', 'Zoom', 'Zoom'], ['Waypoints', 'Waypoints', 'Waypoints'], ['Mira personalizada', 'Custom crosshair', 'Mira personalizada'], ['Armor Status', 'Armor Status', 'Armor Status'], ['Media player', 'Media player', 'Media player'], ['Hit Sound', 'Hit Sound', 'Hit Sound'], ['Time Changer', 'Time Changer', 'Time Changer'], ['Freelook', 'Freelook', 'Freelook'], ['Más FPS', 'More FPS', 'Mais FPS'], ['+40 mods', '40+ mods', '+40 mods']],
    hCos: ['Cosméticos 3D que todos ven.', '3D cosmetics everyone sees.', 'Cosméticos 3D que todos veem.'],
    pCos: ['Capas, alas, sombreros, mascotas, auras y emotes. Los ven todos los que juegan con Bonth Client, en cualquier versión.', 'Capes, wings, hats, pets, auras and emotes. Everyone playing with Bonth Client sees them, on any version.', 'Capas, asas, chapéus, mascotes, auras e emotes. Todos que jogam com Bonth Client veem, em qualquer versão.'],
    hDl: ['Descarga Bonth Client.', 'Download Bonth Client.', 'Baixe o Bonth Client.'], pDl: ['Gratis. Necesitas una cuenta de Minecraft para jugar.', 'Free. You need a Minecraft account to play.', 'Grátis. Você precisa de uma conta de Minecraft para jogar.'],
    dlJar: ['Mods .jar (Fabric y Forge)', 'Mod .jar (Fabric & Forge)', 'Mods .jar (Fabric e Forge)'], winSub: ['Instalador · Windows 10 y 11', 'Installer · Windows 10 & 11', 'Instalador · Windows 10 e 11'], jarSub: ['Para tu propio launcher', 'For your own launcher', 'Para seu próprio launcher'],
    ctaH: ['¿Listo para jugar?', 'Ready to play?', 'Pronto para jogar?'], ctaP: ['Descárgalo, inicia sesión con Microsoft y entra con tus amigos en un minuto.', 'Download it, sign in with Microsoft and jump in with your friends in a minute.', 'Baixe, entre com a Microsoft e jogue com seus amigos em um minuto.'], join: ['Únete al Discord', 'Join the Discord', 'Entre no Discord']
  };
  const main = document.getElementById('main');
  let viewer, cycle, online = 0, news = [];
  document.title = 'Bonth Client — ' + t(['El cliente de Minecraft para jugar con tus amigos', 'The Minecraft client to play with your friends', 'O cliente de Minecraft para jogar com seus amigos']);

  function paint() {
    if (viewer) viewer.stop(); clearInterval(cycle);
    const cv = el('canvas', { width: 520, height: 690 });
    const pill = el('span', { className: 'pill' }, el('i'), online ? t(T.pill, online) : t(T.pill0));
    const shot = (src, cls = '') => el('div', { className: 'shot ' + cls }, el('img', { src, alt: '', loading: 'lazy' }));
    main.replaceChildren(...[
      // portada: titulo grande centrado y debajo el launcher (como dawn.gg)
      el('section', { className: 'dHero' },
        pill, html('h1', {}, t(T.h1b)), el('p', { className: 'lead', textContent: t(T.lead2) }),
        el('div', { className: 'row center' }, el('a', { className: 'btn main big', href: 'download' }, winLogo(), t(T.dlWin)), el('a', { className: 'btn ghost big', href: 'download', textContent: t(T.other) })),
        el('div', { className: 'heroShot' }, el('img', { src: 'img/launcher-home.jpg', alt: 'Bonth Client launcher' }))),
      el('section', { className: 'block dThree', id: 'launcher' }, el('h2', { className: 'dH', textContent: t(T.hLauncher) }),
        el('div', { className: 'threeRow' }, T.three.map(([ic, h, p]) => el('div', { className: 'three' }, el('div', { className: 'ic', textContent: ic }), el('h3', { textContent: t(h) }), el('p', { className: 'muted', textContent: t(p) }))))),
      el('section', { className: 'block dSplit' },
        el('div', { className: 'txt' }, el('h2', { textContent: t(T.hPacks) }), el('p', { className: 'muted', textContent: t(T.pPacks) }), el('a', { className: 'tryLink', href: 'download', textContent: t(T.tryIt) })),
        shot('img/launcher-modpacks.jpg')),
      el('section', { className: 'block dSplit rev' },
        shot('img/launcher-content.jpg'),
        el('div', { className: 'txt' }, el('h2', { textContent: t(T.hMods) }), el('p', { className: 'muted', textContent: t(T.pMods) }), el('a', { className: 'tryLink', href: 'download', textContent: t(T.tryIt) }))),
      el('section', { className: 'block dClient' }, el('h2', { className: 'dH', textContent: t(T.hClient) }), el('p', { className: 'muted center', textContent: t(T.pClient) }),
        el('div', { className: 'chips' }, T.chips.map(c => el('span', { className: 'chip', textContent: t(c) }))),
        el('div', { className: 'row center' }, el('a', { className: 'btn main big', href: 'download', textContent: t(T.dl) }))),
      el('section', { className: 'block dSplit dCos' },
        el('div', { className: 'txt' }, el('h2', { textContent: t(T.hCos) }), el('p', { className: 'muted', textContent: t(T.pCos) }), el('div', { className: 'row' }, el('a', { className: 'btn soft', href: 'store', textContent: t(T.seeStore) }))),
        el('div', { className: 'cosStage' }, cv)),
      el('section', { className: 'block plusBand' }, el('div', {}, html('h2', {}, t(T.plusH)), el('p', { className: 'muted', style: 'margin-top:8px;font-size:17px', textContent: t(T.plusP) })), el('a', { className: 'btn plus big', href: 'plus', textContent: t(T.plusB) })),
      news.length ? el('section', { className: 'block' }, el('div', { className: 'sh' }, el('h2', { textContent: t(T.hNews) }), el('a', { className: 'muted', style: 'margin-left:auto', href: 'news', textContent: t(T.allNews) })), el('div', { className: 'newsGrid' }, news.slice(0, 3).map(newsCard))) : null,
      el('section', { className: 'block dDl', id: 'downloads' }, el('h2', { className: 'dH', textContent: t(T.hDl) }), el('p', { className: 'muted center', textContent: t(T.pDl) }),
        el('div', { className: 'hDls' },
          el('a', { className: 'hDl main', href: 'download' }, el('div', { className: 'os' }, winLogo(26)), el('div', {}, el('b', { textContent: 'Windows' }), el('small', { textContent: t(T.winSub) })), el('span', { className: 'go', textContent: '↓' })),
          el('a', { className: 'hDl', href: 'download' }, el('div', { className: 'os', textContent: '☕' }), el('div', {}, el('b', { textContent: t(T.dlJar) }), el('small', { textContent: t(T.jarSub) })), el('span', { className: 'go', textContent: '↓' })))),
      el('section', { className: 'block faq', id: 'faq' }, el('h2', { className: 'dH', textContent: t(T.hFaq) }), T.faq.map(([q, a]) => el('details', {}, el('summary', { textContent: t(q) }), el('p', { textContent: t(a) }))))].filter(Boolean));
    requestAnimationFrame(() => {
      viewer = Shop.liveViewer(cv, null);
      Shop.load().then(({ ST }) => {
        const pool = [...ST.featured, ...Object.keys(ST.items).filter(id => ST.items[id] > 0)].map(Shop.entry).filter(o => o && o.kind === 'i').slice(0, 12);
        let i = 0; const next = () => { if (!pool.length) return; const o = pool[i++ % pool.length]; const aura = o.x.particle; viewer.yaw = o.x.slot === 'cape' || o.x.slot === 'back' ? 3.64 : 0.5; viewer.set({ items: [o.x], aura: aura ? o.x.color : null }); };
        next(); cycle = setInterval(next, 3500);
      }).catch(() => {});
    });
  }
  const winLogo = (sz = 18) => { const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg'); s.setAttribute('viewBox', '0 0 20 20'); s.setAttribute('width', sz); s.setAttribute('height', sz); s.innerHTML = '<path fill="currentColor" d="M0 2.8l8.2-1.1v7.9H0zm9.2-1.3L20 0v9.6H9.2zM0 10.5h8.2v7.9L0 17.2zm9.2 0H20V20l-10.8-1.5z"/>'; return s; };
  const newsCard = n => el('a', { className: 'newsCard', href: 'news?id=' + encodeURIComponent(n.id) }, el('div', { className: 'img', style: n.image ? `background-image:url("${n.image}")` : '' }), el('div', { className: 'b' }, el('small', { textContent: n.date || '' }), el('h3', { textContent: n['title_' + I18N.lang] || n.title }), el('p', { className: 'muted', style: 'font-size:14px', textContent: n['text_' + I18N.lang] || n.text || '' })));
  window.newsCard = newsCard;
  paint();
  fetch(Site.API, { signal: AbortSignal.timeout(9000) }).then(r => r.json()).then(j => { online = j.online || 0; const p = main.querySelector('.pill'); if (p && online) p.lastChild.textContent = t(T.pill, online); }).catch(() => {});
  fetch(RAW + 'content/content.json?t=' + Math.floor(Date.now() / 60000)).then(r => r.json()).then(j => { news = j.news || []; paint(); }).catch(() => {});
  document.addEventListener('bonth:lang', paint);
})();
