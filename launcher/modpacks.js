// Modpacks de Bonth Client: cada modpack es como una instancia propia (su carpeta de juego con mods, configs,
// resource packs y shaders) para una version y un cargador. Se pueden crear, usar, exportar a un archivo .bnt y
// pasarselo a un amigo, que lo importa (boton, arrastrando el archivo a la ventana o abriendolo con doble clic).
// Un .bnt es un .zip con bonth-modpack.json (nombre, version, cargador), los mods y la config de Bonth Client. Nada mas:
// ni mundos, ni resource packs, ni ajustes de Minecraft (esos se toman de tu propia instancia de esa version).
const fs = require('fs');
const path = require('path');
const os = require('os');
const { execFile } = require('child_process');

const DIRS = ['mods', path.join('config', 'bonth')]; // lo unico que viaja en el .bnt: los mods y la config de Bonth Client
const LOCAL = ['options.txt', 'optionsof.txt', 'servers.dat']; // al crear / importar se copian de tu instancia (teclas, ajustes, servidores); no se exportan
const MANIFEST = 'bonth-modpack.json';

const base = root => { const d = path.join(root, 'modpacks'); fs.mkdirSync(d, { recursive: true }); return d; };
const dirOf = (root, id) => path.join(base(root), String(id).replace(/[^a-z0-9-]/gi, ''));
const slug = s => String(s || 'modpack').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '').slice(0, 32) || 'modpack';
const clean = s => String(s || '').replace(/[\u0000-\u001f<>]/g, '').trim().slice(0, 40);

function readManifest(dir) {
  try { const m = JSON.parse(fs.readFileSync(path.join(dir, MANIFEST), 'utf8')); return m && typeof m === 'object' ? m : null; } catch { return null; }
}
function countMods(dir) {
  try { return fs.readdirSync(path.join(dir, 'mods')).filter(f => /\.jar$/i.test(f) && f !== 'bonth-client.jar').length; } catch { return 0; }
}

function list(root) {
  const out = [];
  for (const id of fs.readdirSync(base(root))) {
    const dir = dirOf(root, id), m = readManifest(dir);
    if (!m || !m.version || !m.loader) continue;
    out.push({ id, name: clean(m.name) || id, version: String(m.version), loader: String(m.loader), author: clean(m.author), created: m.created || 0, mods: countMods(dir) });
  }
  return out.sort((a, b) => (b.created || 0) - (a.created || 0));
}
const get = (root, id) => list(root).find(p => p.id === id) || null;

function uniqueId(root, name) {
  let id = slug(name), n = 2;
  while (fs.existsSync(dirOf(root, id))) id = `${slug(name)}-${n++}`;
  return id;
}

function copyDir(from, to) {
  if (!fs.existsSync(from)) return;
  fs.mkdirSync(to, { recursive: true });
  for (const f of fs.readdirSync(from, { withFileTypes: true })) {
    if (f.name === 'bonth-client.jar' || f.name.startsWith('.bonth')) continue; // el mod de Bonth se pone solo al jugar
    const a = path.join(from, f.name), b = path.join(to, f.name);
    if (f.isDirectory()) copyDir(a, b); else if (f.isFile()) fs.copyFileSync(a, b);
  }
}

/** Crea un modpack nuevo para esa version; con copyFrom copia los mods / configs de esa carpeta (la instancia actual). */
function create(root, { name, version, loader, author, copyFrom, base }) {
  name = clean(name); if (!name) throw new Error('Ponle un nombre al modpack');
  const id = uniqueId(root, name), dir = dirOf(root, id);
  fs.mkdirSync(path.join(dir, 'mods'), { recursive: true });
  if (copyFrom && fs.existsSync(copyFrom)) for (const d of DIRS) copyDir(path.join(copyFrom, d), path.join(dir, d));
  seedLocal(base || copyFrom, dir);
  fs.writeFileSync(path.join(dir, MANIFEST), JSON.stringify({ format: 1, name, version, loader, author: clean(author), created: Date.now() }, null, 2));
  return get(root, id);
}

/** Tus teclas, ajustes de Minecraft y servidores (de tu instancia normal de esa version), para que el modpack no empiece de cero. */
function seedLocal(from, dir) {
  if (!from || !fs.existsSync(from)) return;
  for (const f of LOCAL) { try { if (!fs.existsSync(path.join(dir, f))) fs.copyFileSync(path.join(from, f), path.join(dir, f)); } catch {} }
}

function rename(root, id, name) {
  const dir = dirOf(root, id), m = readManifest(dir); if (!m) throw new Error('No existe ese modpack');
  m.name = clean(name) || m.name; fs.writeFileSync(path.join(dir, MANIFEST), JSON.stringify(m, null, 2));
  return get(root, id);
}

function remove(root, id) { const dir = dirOf(root, id); if (readManifest(dir)) fs.rmSync(dir, { recursive: true, force: true }); }

const run = (cmd, args, opts = {}) => new Promise((res, rej) => execFile(cmd, args, { windowsHide: true, maxBuffer: 1 << 24, ...opts }, (e, out, err) => e ? rej(new Error(String(err || e.message).trim().slice(0, 300))) : res(out)));

/** Exporta a un .bnt (zip). Usa tar.exe de Windows 10/11 (crea y abre .zip sin instalar nada). */
async function exportTo(root, id, file) {
  const dir = dirOf(root, id), m = readManifest(dir); if (!m) throw new Error('No existe ese modpack');
  const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'bnt-'));
  try {
    for (const d of DIRS) copyDir(path.join(dir, d), path.join(tmp, d));
    fs.writeFileSync(path.join(tmp, MANIFEST), JSON.stringify({ ...m, format: 1, exported: Date.now() }, null, 2));
    const entries = fs.readdirSync(tmp);
    const zip = path.join(tmp, '..', path.basename(tmp) + '.zip');
    await run('tar', ['-a', '-c', '-f', zip, ...entries], { cwd: tmp });
    fs.copyFileSync(zip, file); fs.rmSync(zip, { force: true });
    return file;
  } finally { fs.rmSync(tmp, { recursive: true, force: true }); }
}

/** Importa un .bnt: lo descomprime en una carpeta temporal, revisa el manifiesto y lo mueve a modpacks/. */
async function importFrom(root, file, versionsOk, baseOf) {
  if (!/\.bnt$/i.test(file) || !fs.existsSync(file)) throw new Error('Elige un archivo .bnt');
  if (fs.statSync(file).size > 1024 * 1024 * 1024) throw new Error('El modpack es demasiado grande (max. 1 GB)');
  const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'bnt-in-'));
  try {
    await run('tar', ['-x', '-f', file, '-C', tmp]);
    // nada fuera de la carpeta (rutas con .. o absolutas): tar.exe ya las rechaza, se revisa igual
    const m = readManifest(tmp);
    if (!m || !m.version || !m.loader) throw new Error('Ese archivo no es un modpack de Bonth Client');
    if (versionsOk && !versionsOk(String(m.version), String(m.loader))) throw new Error(`Bonth Client no tiene Minecraft ${m.version} con ${m.loader}`);
    const name = clean(m.name) || 'Modpack', id = uniqueId(root, name), dir = dirOf(root, id);
    fs.mkdirSync(dir, { recursive: true });
    for (const d of DIRS) copyDir(path.join(tmp, d), path.join(dir, d)); // solo mods y config de Bonth, aunque el archivo traiga mas
    fs.mkdirSync(path.join(dir, 'mods'), { recursive: true });
    if (baseOf) seedLocal(baseOf(String(m.version), String(m.loader)), dir);
    fs.writeFileSync(path.join(dir, MANIFEST), JSON.stringify({ format: 1, name, version: String(m.version), loader: String(m.loader), author: clean(m.author), created: Date.now(), imported: true }, null, 2));
    return get(root, id);
  } finally { fs.rmSync(tmp, { recursive: true, force: true }); }
}

module.exports = { list, get, create, rename, remove, exportTo, importFrom, dirOf };
