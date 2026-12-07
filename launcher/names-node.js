// Traduce nombres de cosmeticos en el proceso principal (reusa la tabla de ui/names.js).
const fs = require('fs'), path = require('path');
const win = { I18N: { lang: 'es' } };
try { new Function('window', fs.readFileSync(path.join(__dirname, 'ui', 'names.js'), 'utf8'))(win); } catch {}
module.exports = (name, lang, tr) => { win.I18N.lang = lang || 'es'; return win.TN ? win.TN(name, tr) : name; };
