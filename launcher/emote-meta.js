// Categorias de los emotes (solo por tipo, nada sale como "Exclusivo"), cuales llevan sonido y cuales hay que comprar.
const CATS = [
  { id: 'gratis', name: 'Gratis' },
  { id: 'navidad', name: 'Navidad' },
  { id: 'virales', name: 'Virales' },
  { id: 'emotes', name: 'Emotes' }
];
const BY = {
  navidad: ['tiritar', 'campanas', 'jojojo', 'regalo', 'muneco', 'villancico', 'patinaje', 'trineo'],
  virales: ['penguin', 'dab', 'floss', 'gangnam', 'macarena', 'moonwalk', 'mono', 'hiphop', 'conga', 'cepillado', 'zombi', 'pollito']
};
// De pago (tienda o codigo): bloqueados hasta comprarlos. No es una categoria.
const PAID = ['f1', 'gangnam-style', 'pull-ups', 'rock-paper-scissors', 'crying', 'bull-ride', 'saxophone', 'street-baller', 'sesenta-siete', 'scooba', 'twerk', 'jamal', 'kiss-toss'];
const SOUND = ['scooba', 'jamal', 'saxophone']; // assets/bonthclient/emotesfx/<id>.wav
const EXCLUSIVE = new Set(PAID);
function catOf(id) { for (const [k, v] of Object.entries(BY)) if (v.includes(id)) return k; return PAID.includes(id) ? 'emotes' : 'gratis'; } // los de la tienda no dicen "Gratis"
module.exports = { CATS, catOf, SOUND, EXCLUSIVE };
