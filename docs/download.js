// Descargas: lee la ultima version publicada en GitHub, asi la pagina siempre esta al dia sola.
(() => {
  const { t, el, REPO, DOWNLOAD } = Site;
  const T = {
    title: ['Descargar Bonth Client', 'Download Bonth Client', 'Baixar Bonth Client'], sub: ['El launcher instala Minecraft, Fabric o Forge y los mods por ti, y se actualiza solo.', 'The launcher installs Minecraft, Fabric or Forge and the mods for you, and updates itself.', 'O launcher instala Minecraft, Fabric ou Forge e os mods por você, e se atualiza sozinho.'],
    win: ['Para Windows 10 y 11 (64 bits)', 'For Windows 10 and 11 (64-bit)', 'Para Windows 10 e 11 (64 bits)'], btn: ['Descargar para Windows', 'Download for Windows', 'Baixar para Windows'],
    ver: ['Versión {0} · {1}', 'Version {0} · {1}', 'Versão {0} · {1}'], size: ['{0} MB', '{0} MB', '{0} MB'],
    warn: ['¿Sale un aviso azul de Windows? Es normal: haz clic en "Más información" → "Ejecutar de todas formas".', 'Blue Windows warning? That\'s normal: click "More info" → "Run anyway".', 'Aviso azul do Windows? É normal: clique em "Mais informações" → "Executar assim mesmo".'], warnMore: ['Por qué sale', 'Why', 'Por quê'],
    jarsH: ['Solo los mods (.jar)', 'Just the mods (.jar)', 'Só os mods (.jar)'],
    jarsP: ['¿Usas otro launcher? Descarga el mod de tu versión y ponlo en la carpeta mods. Las versiones nuevas usan Fabric (necesitan Fabric API); 1.8.9 usa Forge. Tu cuenta, tus amigos y tus cosméticos funcionan igual.', 'Using another launcher? Download the mod for your version and put it in your mods folder. New versions use Fabric (they need Fabric API); 1.8.9 uses Forge. Your account, friends and cosmetics work the same.', 'Usa outro launcher? Baixe o mod da sua versão e coloque na pasta mods. As versões novas usam Fabric (precisam do Fabric API); a 1.8.9 usa Forge. Sua conta, amigos e cosméticos funcionam igual.'],
    noJars: ['Los .jar llegan con la próxima actualización.', 'The .jar files arrive with the next update.', 'Os .jar chegam com a próxima atualização.'],
    changes: ['Novedades de esta versión', "What's new in this version", 'Novidades desta versão'], all: ['Todas las versiones en GitHub', 'All versions on GitHub', 'Todas as versões no GitHub'],
    req: ['Requisitos', 'Requirements', 'Requisitos'], reqL: [['Windows 10 u 11 de 64 bits', 'Windows 10 or 11, 64-bit', 'Windows 10 ou 11, 64 bits'], ['Una cuenta de Minecraft (Microsoft)', 'A Minecraft account (Microsoft)', 'Uma conta de Minecraft (Microsoft)'], ['4 GB de RAM o más', '4 GB of RAM or more', '4 GB de RAM ou mais'], ['Java viene incluido: no hay que instalar nada', 'Java is included: nothing to install', 'O Java vem incluído: nada para instalar']]
  };
  const main = document.getElementById('main');
  let rel = null;
  document.title = t(T.title) + ' — Bonth Client';
  const mc = n => { const m = /bonth-client-(.+)\.jar$/.exec(n); return m ? m[1] : n; };
  const cmpV = (a, b) => { const x = a.split('.').map(Number), y = b.split('.').map(Number); for (let i = 0; i < 4; i++) { const d = (y[i] || 0) - (x[i] || 0); if (d) return d; } return 0; };

  function paint() {
    const exe = rel && rel.assets.find(a => /\.exe$/i.test(a.name));
    const jars = rel ? rel.assets.filter(a => /^bonth-client-.+\.jar$/.test(a.name)).sort((a, b) => cmpV(mc(a.name), mc(b.name))) : [];
    const date = rel ? new Date(rel.published_at).toLocaleDateString(I18N.lang, { day: 'numeric', month: 'long', year: 'numeric' }) : '';
    main.replaceChildren(...[
      el('section', { className: 'dlHero' },
        el('div', {}, el('h1', { style: 'font-size:52px;line-height:1.05;letter-spacing:-1px', textContent: t(T.title) }), el('p', { className: 'muted', style: 'font-size:18px;margin:16px 0', textContent: t(T.sub) }),
          el('div', { className: 'panel' }, el('b', { textContent: t(T.req) }), el('ul', { style: 'margin:8px 0 0 18px;color:var(--m)' }, T.reqL.map(r => el('li', { textContent: t(r) }))))),
        el('div', { className: 'dlCard' }, el('img', { src: 'logo.png', alt: '', style: 'width:64px;border-radius:16px' }), el('h2', { textContent: 'Bonth Client' }), el('span', { className: 'muted', textContent: t(T.win) }),
          el('a', { className: 'btn main big', href: exe ? exe.browser_download_url : DOWNLOAD }, '⬇ ', t(T.btn)),
          rel ? el('span', { className: 'hint', textContent: t(T.ver, rel.tag_name.replace(/^v/, ''), date) + (exe ? ' · ' + t(T.size, (exe.size / 1048576).toFixed(0)) : '') }) : null,
          el('p', { className: 'hint' }, '🛡 ', t(T.warn), ' ', el('a', { href: '#', style: 'text-decoration:underline', textContent: t(T.warnMore), onclick: e => { e.preventDefault(); Site.welcome(true); } })))),
      el('section', { className: 'block' }, el('div', { className: 'sh' }, el('h2', { textContent: t(T.jarsH) })), el('p', { className: 'muted', style: 'max-width:760px;margin-bottom:18px', textContent: t(T.jarsP) }),
        jars.length ? el('div', { className: 'jarList' }, jars.map(a => el('a', { className: 'jar', href: a.browser_download_url }, el('div', {}, el('span', { className: 'v', textContent: 'Minecraft ' + mc(a.name) }), el('small', { textContent: (mc(a.name) === '1.8.9' ? 'Forge' : 'Fabric') + ' · ' + (a.size / 1024).toFixed(0) + ' KB' })), el('span', { className: 'dl', textContent: '⬇' }))))
          : el('p', { className: 'empty', textContent: rel ? t(T.noJars) : '…' })),
      rel && rel.body ? el('section', { className: 'block' }, el('div', { className: 'sh' }, el('h2', { textContent: t(T.changes) })), el('div', { className: 'panel', style: 'white-space:pre-wrap;color:var(--m)', textContent: rel.body.slice(0, 3000) })) : null,
      el('p', {}, el('a', { className: 'muted', href: `https://github.com/${REPO}/releases`, target: '_blank', rel: 'noopener', textContent: t(T.all) + ' →' }))].filter(Boolean));
  }
  paint();
  fetch(`https://api.github.com/repos/${REPO}/releases/latest`).then(r => { if (!r.ok) throw 0; return r.json(); }).then(j => { rel = j; paint(); }).catch(() => {});
  document.addEventListener('bonth:lang', paint);
})();
