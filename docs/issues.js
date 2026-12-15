// Problemas: cualquiera los ve; con sesion se reporta y se vota. El owner cambia el estado.
(() => {
  const { t, el, api, toast, modal, API } = Site;
  const T = {
    title: ['Problemas', 'Issues', 'Problemas'], sub: ['¿Algo no funciona? Repórtalo aquí. Vota los que también te pasan para que los arreglemos primero.', 'Something not working? Report it here. Vote for the ones that happen to you too so we fix them first.', 'Algo não funciona? Reporte aqui. Vote nos que também acontecem com você para corrigirmos primeiro.'],
    new: ['Reportar un problema', 'Report an issue', 'Reportar um problema'], tTitle: ['Título', 'Title', 'Título'], tText: ['Qué pasó y cómo repetirlo', 'What happened and how to reproduce it', 'O que aconteceu e como repetir'], tVer: ['Versión de Minecraft (ej. 1.21.11)', 'Minecraft version (e.g. 1.21.11)', 'Versão do Minecraft (ex. 1.21.11)'],
    send: ['Enviar', 'Send', 'Enviar'], sent: ['¡Gracias! Lo vamos a revisar.', 'Thanks! We\'ll look into it.', 'Obrigado! Vamos verificar.'], none: ['No hay problemas reportados. 🎉', 'No issues reported. 🎉', 'Nenhum problema reportado. 🎉'],
    st: { open: ['Abierto', 'Open', 'Aberto'], working: ['En arreglo', 'In progress', 'Em correção'], fixed: ['Arreglado', 'Fixed', 'Corrigido'], closed: ['Cerrado', 'Closed', 'Fechado'] },
    all: ['Todos', 'All', 'Todos'], search: ['Buscar…', 'Search…', 'Buscar…'], short: ['El título es muy corto.', 'The title is too short.', 'O título é muito curto.'], err: ['No se pudo enviar: {0}', "Couldn't send: {0}", 'Não foi possível enviar: {0}'],
    by: ['por {0} · {1}', 'by {0} · {1}', 'por {0} · {1}'], offline: ['No se pudieron cargar los problemas.', "Couldn't load the issues.", 'Não foi possível carregar os problemas.']
  };
  const main = document.getElementById('main');
  let list = null, filter = '', q = '';
  const voted = new Set(JSON.parse(localStorage.getItem('bonthVotes') || '[]'));
  const ago = ms => { const s = (Date.now() - ms) / 1000, rt = new Intl.RelativeTimeFormat(I18N.lang, { numeric: 'auto' }); return s < 3600 ? rt.format(-Math.round(s / 60), 'minute') : s < 86400 ? rt.format(-Math.round(s / 3600), 'hour') : rt.format(-Math.round(s / 86400), 'day'); };
  async function load() { try { list = (await (await fetch(API + '/issues')).json()).issues || []; } catch { list = []; toast(t(T.offline)); } paint(); }
  function report() {
    if (!Site.needLogin(report)) return;
    const ti = el('input', { maxLength: 90 }), tx = el('textarea', { maxLength: 1500 }), ve = el('input', { maxLength: 20 });
    const side = el('div', { className: 'side' });
    const m = modal(el('div', { className: 'box small', style: 'position:relative;width:min(560px,100%)' }, el('button', { className: 'x', textContent: '✕', onclick: () => m.close() }), side));
    side.replaceChildren(el('h3', { textContent: t(T.new) }),
      el('label', { className: 'field' }, t(T.tTitle), ti), el('label', { className: 'field' }, t(T.tText), tx), el('label', { className: 'field' }, t(T.tVer), ve),
      el('button', { className: 'btn main', textContent: t(T.send), onclick: async e => {
        if (ti.value.trim().length < 4) return toast(t(T.short));
        e.target.disabled = true;
        try { await api('/issues/new', { title: ti.value, text: tx.value, version: ve.value }); m.close(); toast(t(T.sent)); load(); } catch (er) { toast(t(T.err, er.message)); e.target.disabled = false; }
      } }));
    ti.focus();
  }
  function paint() {
    document.title = t(T.title) + ' — Bonth Client';
    const owner = Site.me && Site.me.owner;
    const head = el('div', { className: 'pageHead' }, el('h1', { textContent: t(T.title) }), el('p', { textContent: t(T.sub) }));
    const tools = el('div', { className: 'tools' }, el('div', { className: 'chips' }, [['', T.all], ...Object.entries(T.st)].map(([k, n]) => el('button', { className: 'chip' + (filter === k ? ' on' : ''), textContent: t(n), onclick: () => { filter = k; paint(); } }))),
      el('input', { className: 'search', type: 'search', placeholder: t(T.search), value: q, oninput: e => { q = e.target.value; fillList(); } }), el('button', { className: 'btn main', textContent: '＋ ' + t(T.new), onclick: report }));
    const box = el('div', {});
    const fillList = () => {
      if (!list) { box.replaceChildren(el('div', { className: 'loading', textContent: '…' })); return; }
      const s = q.trim().toLowerCase(), rows = list.filter(i => (!filter || i.status === filter) && (!s || (i.title + ' ' + i.text).toLowerCase().includes(s))).sort((a, b) => (a.status === 'closed') - (b.status === 'closed') || b.votes - a.votes || b.at - a.at);
      box.replaceChildren(...(rows.length ? rows.map(i => el('div', { className: 'issue' },
        el('button', { className: 'vote' + (voted.has(i.id) ? ' on' : ''), onclick: async () => {
          if (!Site.needLogin()) return;
          try { const r = await api('/issues/vote', { id: i.id }); i.votes = r.votes; voted.has(i.id) ? voted.delete(i.id) : voted.add(i.id); localStorage.setItem('bonthVotes', JSON.stringify([...voted])); fillList(); } catch (er) { toast(er.message); }
        } }, '▲', el('b', { textContent: i.votes })),
        el('div', {}, el('h3', { textContent: i.title }), el('small', { className: 'muted', textContent: t(T.by, i.by, ago(i.at)) + (i.version ? ' · ' + i.version : '') }), i.text ? el('p', { textContent: i.text }) : null),
        owner ? el('select', { className: 'status', onchange: async e => { try { await api('/issues/status', { id: i.id, status: e.target.value }); i.status = e.target.value; fillList(); } catch (er) { toast(er.message); } } }, Object.entries(T.st).map(([k, n]) => el('option', { value: k, selected: i.status === k, textContent: t(n) })))
          : el('span', { className: 'status ' + i.status, textContent: t(T.st[i.status] || T.st.open) })))
        : [el('p', { className: 'empty', textContent: t(T.none) })]));
    };
    fillList();
    main.replaceChildren(head, tools, box);
  }
  paint(); load();
  ['bonth:lang', 'bonth:me'].forEach(e => document.addEventListener(e, paint));
})();
