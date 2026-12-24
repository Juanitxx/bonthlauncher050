// Bonth Client — lo comun de toda la web: idioma, barra de arriba, pie, cuenta (inicio de sesion con el launcher) y ayudantes.
(() => {
  const API = 'https://bonth-server.onrender.com';
  const REPO = 'Juanitxx/bonthlauncher050';
  const RAW = `https://raw.githubusercontent.com/${REPO}/main/`;
  const DOWNLOAD = `https://github.com/${REPO}/releases/latest/download/BonthClientSetup.exe`;
  const DISCORD = 'https://discord.gg/TMe2AQu2M7';
  // Skin oficial de Bonth para todos los munecos de la web (en vez del muneco blanco). viewer3d.js carga despues de este archivo,
  // asi que se pone cuando la pagina termina de leer sus scripts; las miniaturas de la tienda esperan a que este lista.
  window.BonthSkin = new Promise(done => document.addEventListener('DOMContentLoaded', () => {
    try { Viewer.setSkin('bonth-skin.png', false).then(done, () => done(false)); } catch { done(false); }
  }));

  // ---------- idioma ----------
  const lang = (() => { try { const s = localStorage.getItem('bonthLang'); if (s) return s; } catch {} const n = (navigator.language || 'es').slice(0, 2); return n === 'pt' ? 'pt' : n === 'es' ? 'es' : 'en'; })();
  window.I18N = { lang };
  const L = () => ({ es: 0, en: 1, pt: 2 })[I18N.lang] ?? 0;
  /** Texto en el idioma elegido: t(['es','en','pt']) o t('clave') del diccionario de la web. Los {0} se cambian por los argumentos. */
  const t = (k, ...a) => { let v = Array.isArray(k) ? k : DICT[k]; if (typeof v === 'function') v = v(...a); let s = v ? v[L()] ?? v[0] : String(k); a.forEach((x, i) => { s = String(s).replace('{' + i + '}', x); }); return s; };
  const DICT = {
    home: ['Inicio', 'Home', 'Início'], store: ['Tienda', 'Store', 'Loja'], news: ['Noticias', 'News', 'Notícias'], download: ['Descargar', 'Download', 'Baixar'],
    downloads: ['Descargas', 'Downloads', 'Downloads'], issues: ['Problemas', 'Issues', 'Problemas'], plus: ['Bonth+', 'Bonth+', 'Bonth+'],
    login: ['Iniciar sesión', 'Sign in', 'Entrar'], logout: ['Cerrar sesión', 'Sign out', 'Sair'], account: ['Mi cuenta', 'My account', 'Minha conta'],
    legal: ['No es un producto oficial de Minecraft. No está aprobado ni asociado con Mojang o Microsoft.', 'Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.', 'Não é um produto oficial do Minecraft. Não é aprovado nem associado à Mojang ou à Microsoft.'],
    footTxt: ['El cliente de Minecraft para jugar mejor con tus amigos: HUD, mods de PvP, cosméticos, amigos y más.', 'The Minecraft client to play better with your friends: HUD, PvP mods, cosmetics, friends and more.', 'O cliente de Minecraft para jogar melhor com seus amigos: HUD, mods de PvP, cosméticos, amigos e mais.'],
    product: ['Producto', 'Product', 'Produto'], community: ['Comunidad', 'Community', 'Comunidade'], help: ['Ayuda', 'Help', 'Ajuda'],
    why: ['¿Por qué Windows muestra un aviso?', 'Why does Windows show a warning?', 'Por que o Windows mostra um aviso?'],
    lTitle: ['Inicia sesión en <span>Bonth Client</span>', 'Sign in to <span>Bonth Client</span>', 'Entre no <span>Bonth Client</span>'],
    lLauncher: ['Iniciar sesión con el Launcher', 'Sign in with the Launcher', 'Entrar com o Launcher'], or: ['o', 'or', 'ou'],
    lMs: ['Iniciar sesión con Microsoft', 'Sign in with Microsoft', 'Entrar com a Microsoft'], soon: ['Pronto', 'Soon', 'Em breve'],
    lNote: ['Tu contraseña se queda con Microsoft: nunca la vemos.', 'Your password stays with Microsoft — we never see it.', 'Sua senha fica com a Microsoft: nunca a vemos.'],
    lMsSoon: ['El inicio con Microsoft llega pronto. Por ahora usa el launcher.', 'Microsoft sign-in is coming soon. For now, use the launcher.', 'O login com a Microsoft chega em breve. Por enquanto, use o launcher.'],
    noLauncher: ['¿Aún no tienes el Launcher?', 'No Launcher yet?', 'Ainda não tem o Launcher?'],
    wait: ['Esperando al <span>Launcher</span>', 'Waiting for the <span>Launcher</span>', 'Esperando o <span>Launcher</span>'],
    waitSub: ['Confirma el inicio de sesión ahí.', 'Confirm the sign-in there.', 'Confirme o login lá.'],
    st1: ['El Launcher se abre', 'The Launcher opens', 'O Launcher abre'], st2: ['Confírmalo ahí', 'Confirm there', 'Confirme lá'], st3: ['Listo', 'Done', 'Pronto'],
    notOpen: ['¿No se abrió? En el launcher ve a Ajustes → General → "Iniciar sesión en bonthclient.site" y escribe este código:', "Didn't open? In the launcher go to Settings → General → \"Sign in to bonthclient.site\" and type this code:", 'Não abriu? No launcher vá em Ajustes → Geral → "Entrar no bonthclient.site" e digite este código:'],
    openAgain: ['Abrir el launcher otra vez', 'Open the launcher again', 'Abrir o launcher de novo'], cancel: ['Cancelar', 'Cancel', 'Cancelar'],
    expired: ['El código venció, te generamos uno nuevo.', 'The code expired, here is a new one.', 'O código expirou, geramos um novo.'],
    cTitle: ['Vincula con tu <span>código</span>', 'Link with your <span>code</span>', 'Vincule com seu <span>código</span>'],
    cSub: ['Escribe este código en el launcher para entrar a la web con tu cuenta.', 'Type this code in the launcher to sign in to the website with your account.', 'Digite este código no launcher para entrar no site com sua conta.'],
    cWake: ['Generando tu código… (si el servidor estaba dormido puede tardar unos segundos)', 'Generating your code… (if the server was asleep it may take a few seconds)', 'Gerando seu código… (se o servidor estava dormindo pode levar alguns segundos)'],
    c1: ['Abre <b>Bonth Client</b> e inicia sesión con tu cuenta de Microsoft.', 'Open <b>Bonth Client</b> and sign in with your Microsoft account.', 'Abra o <b>Bonth Client</b> e entre com sua conta Microsoft.'],
    c2: ['Ve a <b>Ajustes → General → Iniciar sesión en bonthclient.site</b>.', 'Go to <b>Settings → General → Sign in to bonthclient.site</b>.', 'Vá em <b>Ajustes → Geral → Entrar no bonthclient.site</b>.'],
    c3: ['Escribe el código, dale a <b>Vincular</b> y confirma.', 'Type the code, click <b>Link</b> and confirm.', 'Digite o código, clique em <b>Vincular</b> e confirme.'],
    cWait: ['Esperando a que lo confirmes en el launcher…', 'Waiting for you to confirm in the launcher…', 'Esperando você confirmar no launcher…'],
    copy: ['Copiar', 'Copy', 'Copiar'], copied: ['Código copiado', 'Code copied', 'Código copiado'],
    openL: ['Abrir el launcher', 'Open the launcher', 'Abrir o launcher'], newCode: ['Nuevo código', 'New code', 'Novo código'],
    expiresIn: ['Vence en {0}', 'Expires in {0}', 'Expira em {0}'],
    payWait: ['Confirmando tu pago con PayPal…', 'Confirming your PayPal payment…', 'Confirmando seu pagamento com o PayPal…'],
    payOk: ['¡Pago listo! Ahora tienes {0} Bonth Coins.', 'Payment done! You now have {0} Bonth Coins.', 'Pagamento feito! Agora você tem {0} Bonth Coins.'],
    payPlus: ['¡Pago listo! Ya tienes Bonth+ por 1 mes.', 'Payment done! You have Bonth+ for 1 month.', 'Pagamento feito! Você tem Bonth+ por 1 mês.'],
    payFail: ['El pago no se completó y no se te cobró. Inténtalo otra vez.', "The payment wasn't completed and you weren't charged. Try again.", 'O pagamento não foi concluído e você não foi cobrado. Tente de novo.'],
    payCancel: ['Pago cancelado. No se te cobró nada.', 'Payment canceled. You were not charged.', 'Pagamento cancelado. Nada foi cobrado.'],
    payLogin: ['Inicia sesión con la misma cuenta y vuelve a abrir el enlace de PayPal.', 'Sign in with the same account and open the PayPal link again.', 'Entre com a mesma conta e abra o link do PayPal de novo.'],
    welcomeBack: ['¡Hola, {0}!', 'Hi, {0}!', 'Olá, {0}!'], offline: ['No se pudo conectar con el servidor. Inténtalo en un momento.', "Couldn't reach the server. Try again in a moment.", 'Não foi possível conectar ao servidor. Tente daqui a pouco.'],
    wTitle: ['Importante: el aviso azul de Windows', 'Important: the blue Windows warning', 'Importante: o aviso azul do Windows'],
    wSS: ['Windows protegió su PC', 'Windows protected your PC', 'O Windows protegeu o computador'],
    wSSsub: ['Microsoft Defender SmartScreen impidió el inicio de una aplicación no reconocida…', 'Microsoft Defender SmartScreen prevented an unrecognized app from starting…', 'O Microsoft Defender SmartScreen impediu a inicialização de um aplicativo não reconhecido…'],
    wWhy: ['Al abrir el instalador puede salir esta pantalla azul. <b>No quiere decir que tenga virus.</b> Windows la muestra con los programas nuevos que todavía no tienen una firma digital de pago ni muchas descargas. Bonth Client es un proyecto pequeño y nuevo, por eso sale.', 'When you open the installer, this blue screen may show up. <b>It does not mean it has a virus.</b> Windows shows it for new programs that don\'t have a paid digital signature or many downloads yet. Bonth Client is a small, new project, so it shows up.', 'Ao abrir o instalador, essa tela azul pode aparecer. <b>Isso não quer dizer que tenha vírus.</b> O Windows mostra isso para programas novos que ainda não têm uma assinatura digital paga nem muitos downloads. O Bonth Client é um projeto pequeno e novo, por isso aparece.'],
    wHow: ['Para instalarlo:', 'To install it:', 'Para instalar:'],
    wS1: ['Haz clic en <code>Más información</code>.', 'Click <code>More info</code>.', 'Clique em <code>Mais informações</code>.'],
    wS2: ['Revisa que diga <b>BonthClientSetup.exe</b> y haz clic en <code>Ejecutar de todas formas</code>.', 'Check that it says <b>BonthClientSetup.exe</b> and click <code>Run anyway</code>.', 'Confira se aparece <b>BonthClientSetup.exe</b> e clique em <code>Executar assim mesmo</code>.'],
    wWork: ['Estamos trabajando para quitar este aviso. Mientras tanto, descárgalo solo desde esta página o desde nuestro Discord.', "We're working to remove this warning. Meanwhile, only download it from this page or our Discord.", 'Estamos trabalhando para remover esse aviso. Enquanto isso, baixe só por esta página ou pelo nosso Discord.'],
    wOk: ['Entendido', 'Got it', 'Entendi'], wLang: ['Cambiar idioma', 'Change language', 'Mudar idioma'],
    needLogin: ['Inicia sesión para hacer esto.', 'Sign in to do this.', 'Entre para fazer isso.']
  };

  const ERR = {
    "aun no": ["Todavía no: vuelve más tarde", "Not yet: come back later", "Ainda não: volte mais tarde"],
    "codigo agotado": ["Ese código ya se usó todas las veces", "That code has been used up", "Esse código já foi usado todas as vezes"],
    "codigo vencido": ["El código venció", "The code expired", "O código expirou"],
    "codigo invalido": ["Código inválido", "Invalid code", "Código inválido"],
    "demasiadas solicitudes": ["Demasiadas solicitudes: espera un poco", "Too many requests: wait a bit", "Pedidos demais: espere um pouco"],
    "demasiado rapido": ["Vas muy rápido: espera un momento", "You're going too fast: wait a moment", "Muito rápido: espere um momento"],
    "vas muy rapido": ["Vas muy rápido: espera un momento", "You're going too fast: wait a moment", "Muito rápido: espere um momento"],
    "demasiados grupos": ["Tienes demasiados grupos", "You have too many groups", "Você tem grupos demais"],
    "demasiados intentos": ["Demasiados intentos: prueba en 10 minutos", "Too many attempts: try again in 10 minutes", "Tentativas demais: tente em 10 minutos"],
    "demasiados reportes": ["Ya reportaste muchos problemas: prueba en una hora", "You've reported many issues: try again in an hour", "Você já reportou muitos problemas: tente em uma hora"],
    "elige amigos": ["Elige al menos un amigo", "Pick at least one friend", "Escolha pelo menos um amigo"],
    "estado": ["Estado no válido", "Invalid status", "Status inválido"],
    "grupo lleno": ["El grupo está lleno", "The group is full", "O grupo está cheio"],
    "grupo no existe": ["Ese grupo ya no existe", "That group no longer exists", "Esse grupo não existe mais"],
    "mojang": ["No se pudo verificar tu cuenta con Mojang", "Couldn't verify your account with Mojang", "Não foi possível verificar sua conta com a Mojang"],
    "no esta en la tienda": ["Eso ya no está en la tienda", "That's no longer in the store", "Isso não está mais na loja"],
    "no existe": ["No existe", "Doesn't exist", "Não existe"],
    "no son amigos": ["No son amigos", "You aren't friends", "Vocês não são amigos"],
    "ya lo tiene": ["Tu amigo ya lo tiene", "Your friend already has it", "Seu amigo já tem"],
    "no te alcanza": ["No te alcanzan las Bonth Coins", "You don't have enough Bonth Coins", "Você não tem Bonth Coins suficientes"],
    "no usa Bonth Client": ["Ese jugador no usa Bonth Client", "That player doesn't use Bonth Client", "Esse jogador não usa o Bonth Client"],
    "nombre invalido": ["Nombre no válido", "Invalid name", "Nome inválido"],
    "nombre": ["Nombre no válido", "Invalid name", "Nome inválido"],
    "precio": ["Precio no válido", "Invalid price", "Preço inválido"],
    "pronto": ["Muy pronto", "Coming soon", "Em breve"],
    "reto": ["No se pudo verificar tu sesión: inténtalo otra vez", "Couldn't verify your session: try again", "Não foi possível verificar sua sessão: tente de novo"],
    "sin plus": ["Necesitas Bonth+ para esto", "You need Bonth+ for this", "Você precisa do Bonth+ para isso"],
    "sin sesion": ["Tu sesión venció: vuelve a iniciar sesión", "Your session expired: sign in again", "Sua sessão expirou: entre de novo"],
    "sin solicitud": ["No hay solicitud de amistad", "There's no friend request", "Não há pedido de amizade"],
    "solo el launcher": ["Esto solo se puede hacer desde el launcher", "This can only be done from the launcher", "Isso só pode ser feito pelo launcher"],
    "solo el owner": ["Solo el owner puede hacer esto", "Only the owner can do this", "Só o owner pode fazer isso"],
    "solo puedes agregar a tus amigos": ["Solo puedes agregar a tus amigos", "You can only add your friends", "Você só pode adicionar seus amigos"],
    "titulo corto": ["El título es muy corto", "The title is too short", "O título é muito curto"],
    "vacio": ["El mensaje está vacío", "The message is empty", "A mensagem está vazia"],
    "vencido": ["Venció: inténtalo otra vez", "Expired: try again", "Expirou: tente de novo"],
    "ya esta en el grupo": ["Ya está en el grupo", "Already in the group", "Já está no grupo"],
    "ya lo reclamaste": ["Ya canjeaste este código", "You already redeemed this code", "Você já resgatou este código"],
    "ya lo tienes": ["Ya lo tienes", "You already own it", "Você já tem"],
    "ya son amigos": ["Ya son amigos", "You're already friends", "Vocês já são amigos"],
    "ya usado": ["Ese código ya se usó", "That code was already used", "Esse código já foi usado"],
    "peticion": ["Petición no válida", "Invalid request", "Pedido inválido"]
  };
  /** Los errores del servidor llegan en espanol corto ('sin plus'): aqui se traducen. */
  const errText = m => { const k = String(m || '').replace(/^error:?\s*/i, '').trim(); return ERR[k] ? ERR[k][L()] ?? ERR[k][0] : m; };
  // ---------- ayudantes ----------
  const el = (tag, props = {}, ...kids) => { const e = Object.assign(document.createElement(tag), props); for (const k of kids.flat()) if (k != null && k !== false) e.append(k); return e; };
  const html = (tag, props, h) => { const e = el(tag, props); e.innerHTML = h; return e; };
  const fmt = n => Number(n || 0).toLocaleString(I18N.lang);
  const coinSvg = () => { const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg'); s.setAttribute('viewBox', '0 0 24 24'); s.setAttribute('class', 'coin'); s.innerHTML = '<circle cx="12" cy="12" r="11" fill="#f2b53a"/><circle cx="12" cy="12" r="8.3" fill="#ffd96a" stroke="#d99a22" stroke-width="1.2"/><text x="12" y="16.3" text-anchor="middle" font-size="11" font-weight="900" fill="#a5650f" font-family="Segoe UI,Arial">B</text>'; return s; };
  const head = (name, size = 64) => `https://mc-heads.net/avatar/${encodeURIComponent(name)}/${size}`;
  // Si mc-heads no carga, se prueba minotar y al final la cara de Steve del propio sitio
  document.addEventListener('error', e => {
    const i = e.target; if (!(i instanceof HTMLImageElement)) return;
    const m = /mc-heads\.net\/avatar\/([^/]+)\/(\d+)/.exec(i.src);
    if (m) { i.src = `https://minotar.net/helm/${m[1]}/${m[2]}.png`; return; }
    if (/minotar\.net/.test(i.src)) { i.onerror = null; i.src = 'logo.png'; }
  }, true);
  let toastT = 0;
  const toast = msg => { msg = errText(msg); document.querySelectorAll('.toast').forEach(x => x.remove()); const n = el('div', { className: 'toast', textContent: msg }); document.body.append(n); clearTimeout(toastT); toastT = setTimeout(() => n.remove(), 3500); };
  const modal = (content, cls = '') => {
    const m = el('div', { className: 'modal ' + cls }, content);
    const close = () => { m.remove(); document.body.style.overflow = ''; m.dispatchEvent(new Event('closed')); };
    m.onclick = e => { if (e.target === m) close(); };
    m.close = close;
    const esc = e => { if (e.key === 'Escape' && document.body.contains(m)) { close(); removeEventListener('keydown', esc); } };
    addEventListener('keydown', esc);
    document.body.append(m); document.body.style.overflow = 'hidden';
    return m;
  };

  // ---------- servidor y cuenta ----------
  let token = ''; try { token = localStorage.getItem('bonthWeb') || ''; } catch {}
  let me = null, mePromise = null;
  async function api(path, body, auth = true) {
    const r = await fetch(API + path, { method: 'POST', headers: { 'Content-Type': 'application/json', ...(auth && token ? { Authorization: 'Bearer ' + token } : {}) }, body: JSON.stringify(body || {}) });
    const j = await r.json().catch(() => ({}));
    if (r.status === 401 && auth && token) { setToken(''); me = null; paintUser(); }
    if (!r.ok) { const e = new Error(j.error || 'error ' + r.status); e.status = r.status; e.data = j; throw e; }
    return j;
  }
  const setToken = v => { token = v || ''; try { if (token) localStorage.setItem('bonthWeb', token); else localStorage.removeItem('bonthWeb'); } catch {} };
  function loadMe(force) {
    if (!token) { me = null; return Promise.resolve(null); }
    if (mePromise && !force) return mePromise;
    mePromise = api('/web/me').then(j => { me = j; paintUser(); document.dispatchEvent(new CustomEvent('bonth:me', { detail: me })); return me; }).catch(() => null);
    return mePromise;
  }
  async function logout() { try { await api('/web/logout'); } catch {} setToken(''); me = null; mePromise = null; paintUser(); document.dispatchEvent(new CustomEvent('bonth:me', { detail: null })); toast(t(['Sesión cerrada', 'Signed out', 'Você saiu'])); }

  // Ventana de inicio de sesion (igual que la del launcher): con el launcher ya funciona; con Microsoft llega pronto.
  function openLogin(after) {
    let viewer = null, poll = 0, done = false;
    const left = el('div', { className: 'l' }), cv = el('canvas', { width: 480, height: 640 });
    const box = el('div', { className: 'login' }, el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }), left, el('div', { className: 'r' }, cv));
    const m = modal(box);
    m.addEventListener('closed', () => { done = true; clearTimeout(poll); try { viewer && viewer.stop(); } catch {} });
    try { viewer = new Viewer(cv, { interactive: true, ss: 1.5, yaw: 0.5, focus: { cy: 18, size: 44 } }); viewer.set({ items: [] }); viewer.start(); } catch {}
    const bottom = () => el('div', { className: 'bottom' }, t('noLauncher') + ' ', el('a', { href: 'download', textContent: t('download') }));
    function first() {
      left.replaceChildren(el('img', { className: 'logo', src: 'logo.png', alt: '' }), html('h2', { className: 'px' }, t('lTitle')),
        el('button', { className: 'lb launcher', onclick: start }, '⚡ ', t('lLauncher')),
        el('div', { className: 'or', textContent: t('or') }),
        el('button', { className: 'lb ms', disabled: true, title: t('lMsSoon') }, msLogo(), ' ', t('lMs'), el('small', { className: 'muted', textContent: ' · ' + t('soon') })),
        el('p', { className: 'note', textContent: '🔒 ' + t('lNote') }), bottom());
    }
    async function start() {
      done = false; clearTimeout(poll);
      left.replaceChildren(el('img', { className: 'logo', src: 'logo.png', alt: '' }), html('h2', { className: 'px' }, t('cTitle')), el('p', { className: 'muted', textContent: t('cWake') }), el('div', { className: 'bar' }));
      let code, until;
      try { const j = await api('/web/login/start', {}, false); code = j.code; until = Date.now() + (j.expires || 300000); } catch { if (!done) { toast(t('offline')); first(); } return; }
      if (done) return;
      const open = () => { location.href = 'bonthclient://login?code=' + code; };
      const left5 = el('small', { className: 'muted' });
      const copy = el('button', { className: 'btn soft', textContent: t('copy'), onclick: () => { try { navigator.clipboard.writeText(code); toast(t('copied')); } catch {} } });
      const step = (n, txt) => el('div', {}, el('i', { textContent: n }), html('span', {}, txt));
      left.replaceChildren(el('img', { className: 'logo', src: 'logo.png', alt: '' }), html('h2', { className: 'px' }, t('cTitle')), el('p', { className: 'muted', textContent: t('cSub') }),
        el('div', { className: 'codeRow' }, el('div', { className: 'code', textContent: code }), copy), left5,
        el('div', { className: 'lsteps' }, step('1', t('c1')), step('2', t('c2')), step('3', t('c3'))),
        el('div', { className: 'waitLn' }, el('div', { className: 'bar' }), el('small', { className: 'muted', textContent: t('cWait') })),
        el('div', { className: 'row' }, el('button', { className: 'btn soft', textContent: t('openL'), onclick: open }), el('button', { className: 'btn soft', textContent: t('newCode'), onclick: start }), el('button', { className: 'btn soft', textContent: t('cancel'), onclick: () => { done = true; clearTimeout(poll); first(); } })), bottom());
      const clock = () => { const ms = Math.max(0, until - Date.now()), s = Math.ceil(ms / 1000); left5.textContent = t('expiresIn', Math.floor(s / 60) + ':' + String(s % 60).padStart(2, '0')); };
      clock();
      const tick = async () => {
        if (done) return;
        clock();
        if (Date.now() > until) { toast(t('expired')); start(); return; }
        try {
          const r = await api('/web/login/poll', { code }, false);
          if (r.status === 'ok') { done = true; setToken(r.token); mePromise = null; await loadMe(true); m.close(); toast(t('welcomeBack', r.name)); if (after) after(); return; }
        } catch (e) { if (e.status === 404) { if (!done) { toast(t('expired')); start(); } return; } }
        if (!done) poll = setTimeout(tick, 2000);
      };
      poll = setTimeout(tick, 1500);
    }
    first();
  }
  const msLogo = () => { const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg'); s.setAttribute('viewBox', '0 0 20 20'); s.setAttribute('width', '18'); s.innerHTML = '<rect width="9" height="9" fill="#f25022"/><rect x="11" width="9" height="9" fill="#7fba00"/><rect y="11" width="9" height="9" fill="#00a4ef"/><rect x="11" y="11" width="9" height="9" fill="#ffb900"/>'; return s; };
  const needLogin = after => { if (me) return true; toast(t('needLogin')); openLogin(after); return false; };

  // ---------- barra de arriba y pie ----------
  const page = document.body.dataset.page || '';
  const NAV = [['home', './'], ['store', 'store'], ['plus', 'plus'], ['news', 'news'], ['downloads', 'download'], ['issues', 'issues']];
  let userBox;
  function paintHeader() {
    const top = document.getElementById('top'); if (!top) return;
    const nav = el('nav', { className: 'nav' }, NAV.map(([k, href]) => el('a', { href, className: (page === k ? 'on' : '') + (k === 'plus' ? ' plusLink' : '') }, k === 'plus' ? el('i', { className: 'gem', textContent: '◆' }) : null, t(k))));
    userBox = el('div', { className: 'userBox' });
    // idioma: un boton pequeño con menu (como las webs de launchers modernos)
    const langMenu = el('div', { className: 'langMenu', hidden: true }, [['es', 'Español'], ['en', 'English'], ['pt', 'Português']].map(([l, n]) => el('button', { className: I18N.lang === l ? 'on' : '', onclick: () => setLang(l) }, el('b', { textContent: l.toUpperCase() }), n)));
    const langBtn = el('button', { className: 'langBtn', onclick: e => { e.stopPropagation(); langMenu.hidden = !langMenu.hidden; } }, globe(), I18N.lang.toUpperCase());
    addEventListener('click', () => { langMenu.hidden = true; });
    top.replaceChildren(el('header', { className: 'top' }, el('div', { className: 'wrap' },
      el('a', { className: 'brand', href: './' }, el('img', { src: 'logo.png', alt: '' }), el('span', { textContent: 'Bonth Client' })), nav, el('div', { className: 'grow' }),
      el('div', { className: 'langDd' }, langBtn, langMenu),
      userBox, el('a', { className: 'btn main dlTop', href: 'download' }, t('download'), el('span', { className: 'dlArrow', textContent: '↓' })),
      el('button', { className: 'burger', textContent: '☰', onclick: () => nav.classList.toggle('open') }))));
    paintUser();
  }
  const globe = () => { const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg'); s.setAttribute('viewBox', '0 0 24 24'); s.setAttribute('width', '16'); s.setAttribute('height', '16'); s.innerHTML = '<circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M3 12h18M12 3c2.5 2.6 3.8 5.6 3.8 9S14.5 18.4 12 21c-2.5-2.6-3.8-5.6-3.8-9S9.5 5.6 12 3z" fill="none" stroke="currentColor" stroke-width="1.8"/>'; return s; };
  function paintUser() {
    if (!userBox) return;
    if (!me) { userBox.replaceChildren(el('button', { className: 'btn soft', textContent: t('login'), onclick: () => openLogin() })); return; }
    const menu = el('div', { className: 'userMenu', hidden: true },
      el('div', { className: 'coinsRow' }, coinSvg(), fmt(me.coins), ' Bonth Coins'),
      el('a', { href: 'account', textContent: t('account') }), el('a', { href: 'store', textContent: t('store') }),
      el('button', { textContent: t('logout'), onclick: logout }));
    const b = el('button', { className: 'userBtn', onclick: e => { e.stopPropagation(); menu.hidden = !menu.hidden; } }, el('img', { src: head(me.name, 32), alt: '' }), me.name, me.plus ? el('b', { className: 'plusTxt', textContent: '+' }) : null, menu);
    addEventListener('click', () => { menu.hidden = true; });
    userBox.replaceChildren(b);
  }
  function paintFooter() {
    const f = document.getElementById('foot'); if (!f) return;
    f.replaceChildren(el('footer', { className: 'foot' }, el('div', { className: 'wrap' },
      el('div', { className: 'cols' },
        el('div', { className: 'fbrand' }, el('a', { className: 'brand', href: './' }, el('img', { src: 'logo.png', alt: '' }), 'Bonth Client'), el('p', { textContent: t('footTxt') }),
          el('a', { className: 'btn main', href: 'download' }, t('download'), el('span', { className: 'dlArrow', textContent: '↓' }))),
        el('div', {}, el('h4', { textContent: 'Bonth Client' }), el('a', { href: './#launcher', textContent: t(['El launcher', 'The launcher', 'O launcher']) }), el('a', { href: 'download', textContent: t('download') }), el('a', { href: 'store', textContent: t('store') }), el('a', { href: 'plus', textContent: 'Bonth+' })),
        el('div', {}, el('h4', { textContent: t('community') }), el('a', { href: DISCORD, target: '_blank', rel: 'noopener', textContent: 'Discord' }), el('a', { href: 'news', textContent: t('news') }), el('a', { href: './#faq', textContent: t(['Preguntas', 'FAQ', 'Perguntas']) })),
        el('div', {}, el('h4', { textContent: t('help') }), el('a', { href: 'issues', textContent: t('issues') }), el('a', { href: 'account', textContent: t('account') }), el('a', { href: '#', textContent: t('why'), onclick: e => { e.preventDefault(); welcome(true); } }))),
      el('div', { className: 'legalRow' }, el('span', { textContent: '© ' + new Date().getFullYear() + ' Bonth Client' }), el('span', { className: 'legal', textContent: t('legal') })))));
  }
  function setLang(l) { I18N.lang = l; try { localStorage.setItem('bonthLang', l); } catch {} document.documentElement.lang = l; paintHeader(); paintFooter(); document.dispatchEvent(new Event('bonth:lang')); }

  // ---------- bienvenida: idioma + aviso azul de Windows (solo la primera vez) ----------
  function welcome(skipLang) {
    const box = el('div', { className: 'wbox' });
    const m = modal(box);
    const info = () => box.replaceChildren(el('div', { className: 'tp' }, el('img', { src: 'logo.png', alt: '' }), el('b', { textContent: 'Bonth Client' })),
      el('h2', { textContent: t('wTitle') }), el('div', { className: 'ss' }, el('div', { className: 'shield', textContent: '🛡' }), el('div', {}, el('b', { textContent: t('wSS') }), t('wSSsub'))),
      html('p', {}, t('wWhy')), el('p', { textContent: t('wHow') }), el('div', { className: 'steps' }, html('div', {}, t('wS1')), html('div', {}, t('wS2'))), el('div', { className: 'wnote', textContent: t('wWork') }),
      el('div', { className: 'row' }, el('button', { className: 'btn main', textContent: t('wOk'), onclick: () => { try { localStorage.setItem('bonthWelcome', '1'); } catch {} m.close(); } }), el('button', { className: 'btn soft', textContent: t('wLang'), onclick: langs })));
    const langs = () => box.replaceChildren(el('div', { className: 'tp' }, el('img', { src: 'logo.png', alt: '' }), el('b', { textContent: 'Bonth Client' })),
      el('p', { textContent: 'Elige tu idioma · Choose your language · Escolha seu idioma' }),
      el('div', { className: 'langPick' }, [['es', '🇪🇸', 'Español'], ['en', '🇺🇸', 'English'], ['pt', '🇧🇷', 'Português']].map(([l, f, n]) => el('button', { onclick: () => { setLang(l); info(); } }, el('span', { textContent: f }), n))));
    if (skipLang) info(); else langs();
  }

  // Vuelta de PayPal: ?paid=1&token=ORDEN -> el servidor cobra la orden y da las monedas o el Bonth+
  async function payReturn() {
    const q = new URLSearchParams(location.search), clean = () => { try { history.replaceState(null, '', location.pathname); } catch {} };
    if (q.get('cancel')) { clean(); toast(t('payCancel')); return; }
    const order = q.get('paid') && q.get('token');
    if (!order) return;
    clean();
    if (!token) { toast(t('payLogin')); return; }
    const wait = el('div', { className: 'payWait' }, el('div', { className: 'bar' }), el('b', { textContent: t('payWait') }));
    document.body.append(wait);
    for (let i = 0; i < 4; i++) {
      try {
        const r = await api('/pay/capture', { order });
        wait.remove(); mePromise = null; await loadMe(true);
        toast(r.plus ? t('payPlus') : t('payOk', fmt(r.coins)));
        document.dispatchEvent(new CustomEvent('bonth:paid', { detail: r }));
        return;
      } catch (e) {
        if (e.status === 409) { await new Promise(r => setTimeout(r, 2500)); continue; }
        wait.remove(); toast(e.status === 402 ? t('payFail') : errText(e.message)); return;
      }
    }
    wait.remove(); toast(t('payFail'));
  }

  document.documentElement.lang = I18N.lang;
  window.Site = { errText, API, REPO, RAW, DOWNLOAD, DISCORD, t, el, html, fmt, coinSvg, head, toast, modal, api, loadMe, openLogin, needLogin, logout, welcome, get me() { return me; }, get token() { return token; } };
  document.addEventListener('DOMContentLoaded', () => {
    paintHeader(); paintFooter(); loadMe();
    payReturn();
    try { if (localStorage.getItem('bonthWelcome') !== '1' && !document.body.dataset.noWelcome) welcome(false); } catch {}
  });
})();
