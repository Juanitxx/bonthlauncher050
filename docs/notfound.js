// 404
(() => {
  const { t, el } = Site;
  const draw = () => document.getElementById('main').replaceChildren(el('div', { className: 'loading' },
    el('h1', { className: 'px', style: 'font-size:96px;color:var(--a2)', textContent: '404' }),
    el('p', { style: 'margin:10px 0 24px', textContent: t(['Esta página no existe.', "This page doesn't exist.", 'Esta página não existe.']) }),
    el('a', { className: 'btn main', href: './', textContent: t(['Volver al inicio', 'Back to home', 'Voltar ao início']) })));
  draw(); document.addEventListener('bonth:lang', draw);
})();
