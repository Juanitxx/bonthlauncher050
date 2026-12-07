// Categorias de los emotes (Gratis, Navidad, Virales, Exclusivos), cuales llevan sonido y cuales piden codigo.
const CATS = [
  { id: 'gratis', name: 'Gratis' },
  { id: 'navidad', name: 'Navidad' },
  { id: 'virales', name: 'Virales' },
  { id: 'exclusivos', name: 'Exclusivos' }
];
const BY = {
  navidad: ['tiritar', 'campanas', 'jojojo', 'regalo', 'muneco', 'villancico', 'patinaje', 'trineo'],
  virales: ['sesenta-siete', 'scooba', 'penguin', 'dab', 'floss', 'gangnam', 'macarena', 'twerk4', 'twerk', 'fumar', 'moonwalk', 'mono', 'hiphop', 'conga', 'cepillado', 'zombi', 'pollito'],
  exclusivos: ['breakdance', 'superman', 'espadachin', 'ballet', 'estrella', 'sumo']
};
const SOUND = ['sesenta-siete', 'scooba']; // assets/bonthclient/emotesfx/<id>.wav
const EXCLUSIVE = new Set(BY.exclusivos);
function catOf(id) { for (const [k, v] of Object.entries(BY)) if (v.includes(id)) return k; return 'gratis'; }
module.exports = { CATS, catOf, SOUND, EXCLUSIVE };
