// Versiones, Java, Fabric, mods y arranque del juego.
const fs = require('fs');
const path = require('path');
const { execFile } = require('child_process');
const { Client } = require('minecraft-launcher-core');

const BONTH_VERSION = '1.21.1';
// Un jar del mod por version de Minecraft (bundled/bonth-client-<version>.jar). Si no hay uno exacto, no se instala nada.
const modJar = (bundled, version) => { const f = path.join(bundled, `bonth-client-${version}.jar`); return fs.existsSync(f) ? f : null; };
const cosmetics = require('./cosmetics');

async function json(url) {
  const r = await fetch(url, { headers: { 'User-Agent': 'BonthLauncher/0.1' } });
  if (!r.ok) throw new Error(`Error ${r.status} al consultar ${new URL(url).host}`);
  return r.json();
}

async function download(url, file) {
  const r = await fetch(url);
  if (!r.ok) throw new Error(`No se pudo descargar ${path.basename(file)}`);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, Buffer.from(await r.arrayBuffer()));
}

const manifest = () => json('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json');

// Solo las versiones que tienen Bonth Mod (Fabric 1.19.4 - 1.21.11). Las demas se quitaron por completo.
const F = ['fabric', 'vanilla'];
const IDS = ['26.4', '26.3', '26.2', '26.1.2', '26.1.1', '26.1', '1.21.11', '1.21.10', '1.21.9', '1.21.8', '1.21.7', '1.21.6', '1.21.5', '1.21.4', '1.21.3', '1.21.2', '1.21.1', '1.21', '1.20.6', '1.20.5', '1.20.4', '1.20.3', '1.20.2', '1.20.1', '1.19.4'];
const VERSIONS = [...IDS.map(id => ({ id, loaders: F })), { id: '1.8.9', loaders: ['optifine'] }]; // 1.8.9: un solo modo, OptiForge (Forge + OptiFine + Bonth Client)

async function versions() { return VERSIONS; }

// Modpack en uso: si es de esta version y cargador, su carpeta reemplaza a la de la instancia (mods, configs, mundos...)
let activePack = null;
function setActivePack(p) { activePack = p && p.dir && p.version && p.loader ? p : null; }
function instanceDir(root, version, loader) {
  const v = VERSIONS.find(x => x.id === version);
  if (!v || !v.loaders.includes(loader)) throw new Error('Version o cargador invalido');
  if (activePack && activePack.version === version && activePack.loader === loader) return activePack.dir;
  return path.join(root, 'instances', `${version}-${loader}`);
}
/** La carpeta normal de la instancia (sin modpack): para copiar mods al crear un modpack. */
function baseInstanceDir(root, version, loader) { return path.join(root, 'instances', `${version}-${loader}`); }
const validVersion = (version, loader) => { const v = VERSIONS.find(x => x.id === version); return !!(v && v.loaders.includes(loader)); };

async function forgeInstaller(root, version) {
  const p = (await json('https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json')).promos;
  // 1.8.9 usa la ultima (11.15.1.2318), la que va con OptiFine M5 y con la que se compila Bonth Client
  const build = version === '1.8.9' ? (p['1.8.9-latest'] || '11.15.1.2318') : (p[`${version}-recommended`] || p[`${version}-latest`]);
  if (!build) throw new Error(`No hay Forge para ${version}`);
  // Hasta la 1.12 se arranca con el jar "universal" de Forge; desde la 1.13, con el instalador.
  // (Con el instalador en la 1.8.9 el juego abria sin Forge y se cerraba con el error de jopt-simple.)
  const kind = version === '1.8.9' ? 'universal' : 'installer';
  for (const id of [`${version}-${build}`, `${version}-${build}-${version}`]) {
    const file = path.join(root, 'forge', `forge-${id}-${kind}.jar`);
    if (fs.existsSync(file)) return file;
    try { await download(`https://maven.minecraftforge.net/net/minecraftforge/forge/${id}/forge-${id}-${kind}.jar`, file); return file; } catch {}
  }
  throw new Error('No se pudo descargar Forge');
}

function findFile(dir, name) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isFile() && e.name === name) return p;
    if (e.isDirectory()) { const f = findFile(p, name); if (f) return f; }
  }
}

// Descarga el Java que pide cada version (Eclipse Temurin).
async function java(root, version, log) {
  const entry = (await manifest()).versions.find(v => v.id === version);
  if (!entry) throw new Error('Version no encontrada');
  const major = (await json(entry.url)).javaVersion?.majorVersion || 8;
  const release = major === 16 ? 17 : major;
  const dir = path.join(root, 'java', String(major));
  const exe = process.platform === 'win32' ? 'javaw.exe' : 'java';
  const done = path.join(dir, '.listo');
  if (!fs.existsSync(done)) {
    log(`Descargando Java ${major}...`);
    const os = { win32: 'windows', darwin: 'mac', linux: 'linux' }[process.platform];
    const zip = path.join(root, 'java', `${major}.pkg`);
    await download(`https://api.adoptium.net/v3/binary/latest/${release}/ga/${os}/x64/jre/hotspot/normal/eclipse`, zip);
    fs.mkdirSync(dir, { recursive: true });
    const tar = process.platform === 'win32' ? path.join(process.env.SystemRoot, 'System32', 'tar.exe') : 'tar';
    await new Promise((ok, bad) => execFile(tar, ['-xf', zip, '-C', dir], e => e ? bad(e) : ok()));
    fs.rmSync(zip);
    fs.writeFileSync(done, '');
  }
  const found = findFile(dir, exe);
  if (!found) throw new Error(`No se encontro Java ${major}`);
  return found;
}

async function fabricProfile(root, version) {
  const loaders = await json(`https://meta.fabricmc.net/v2/versions/loader/${encodeURIComponent(version)}`);
  if (!loaders.length) throw new Error(`Fabric no existe para ${version}. Desactivalo.`);
  const loader = (loaders.find(l => l.loader.stable) || loaders[0]).loader.version;
  const profile = await json(`https://meta.fabricmc.net/v2/versions/loader/${encodeURIComponent(version)}/${loader}/profile/json`);
  const file = path.join(root, 'versions', profile.id, `${profile.id}.json`);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(profile));
  return profile.id;
}

// Mods de rendimiento que NO cambian como se juega (solo hacen que el juego vaya mas fluido / use menos memoria).
// Cada uno se instala solo si existe para esa version; si no, se salta sin romper nada.
// - sodium: render mucho mas rapido (mismo aspecto)          - lithium: logica del juego optimizada (mismo comportamiento)
// - ferrite-core: menos memoria                               - immediatelyfast: dibuja HUD, texto y mapas mas rapido
// - entityculling: no dibuja entidades que no se ven          - moreculling: no dibuja caras de bloques ocultas
// - modernfix: arranque mas rapido y menos memoria            - dynamic-fps: baja los FPS cuando la ventana no esta enfocada o minimizada
// - fastquit: salir de un mundo sin esperar al guardado        - memoryleakfix: arregla fugas de memoria de Minecraft (menos tirones con el tiempo)
// - starlight (hasta 1.20.1): motor de luz mucho mas rapido, misma luz   - lazydfu (versiones viejas): arranque mas rapido
// - krypton: red mas eficiente (menos tirones en servidores)   - noisium: genera el mundo mas rapido en un jugador
// - scalablelux (1.21+): motor de luz mas rapido, misma luz     - threadtweak: reparte mejor el trabajo entre los nucleos del procesador
// En 26.x tambien van los de render (Sodium...): si alguno hace fallar el juego, el launcher lo desactiva solo y el siguiente arranque va sin el.
// Paquete de optimizacion (como los optimization packs de Modrinth): sin cambiar texturas ni como se ve el juego.
// c2me: carga de chunks en varios hilos · particle-core: particulas (culling y menos costo) · clumps: junta los orbes de XP.
const PERF_MODS = version => /^26\./.test(version)
  ? ['sodium', 'lithium', 'ferrite-core', 'immediatelyfast', 'entityculling', 'moreculling', 'modernfix', 'dynamic-fps', 'badoptimizations', 'fastquit', 'memoryleakfix', 'krypton', 'noisium', 'threadtweak', 'c2me-fabric', 'particle-core', 'clumps']
  : ['sodium', 'lithium', 'ferrite-core', 'immediatelyfast', 'entityculling', 'moreculling', 'modernfix', 'dynamic-fps', 'fastquit', 'badoptimizations', 'memoryleakfix', 'lazydfu', 'krypton', 'noisium', 'threadtweak', 'c2me-fabric', 'particle-core', 'clumps', ...(/^1\.(19|20\.1$|20$)/.test(version) ? ['starlight'] : ['scalablelux'])]; // un solo motor de luz por version

function readMeta(dir) {
  try { return JSON.parse(fs.readFileSync(path.join(dir, 'bonth-mods.json'), 'utf8')); } catch { return {}; }
}

// Instala un mod de Modrinth y sus dependencias obligatorias.
async function installMod(root, version, loader, id, seen = new Set(), dirLoader = loader, versionId = null) {
  if (loader === 'vanilla') throw new Error('Elige Fabric o Forge para usar mods');
  if (seen.has(id)) return;
  seen.add(id);
  if (loader === 'optifine') loader = 'forge'; // OptiFine corre sobre Forge: los mods de Modrinth son los de Forge
  const q = `loaders=${encodeURIComponent(JSON.stringify([loader]))}&game_versions=${encodeURIComponent(JSON.stringify([version]))}`;
  // Si otro mod pide una version concreta (version_id), se usa esa
  const list = versionId ? [await json(`https://api.modrinth.com/v2/version/${encodeURIComponent(versionId)}`)] : await json(`https://api.modrinth.com/v2/project/${encodeURIComponent(id)}/version?${q}`);
  if (!list.length) throw new Error(`Ese mod no tiene version para ${version} ${loader}`);
  const file = list[0].files.find(f => f.primary) || list[0].files[0];
  const target = path.join(instanceDir(root, version, dirLoader), 'mods', path.basename(file.filename));
  // si lo desactivaste (.disabled) no se vuelve a bajar
  if (!fs.existsSync(target) && !fs.existsSync(target + '.disabled')) await download(file.url, target);
  const info = await json(`https://api.modrinth.com/v2/project/${encodeURIComponent(id)}`);
  const index = path.join(path.dirname(target), 'bonth-mods.json');
  const meta = readMeta(path.dirname(target));
  // Si el mod se actualizo, se borra el archivo viejo (dos copias del mismo mod no dejan abrir el juego)
  for (const [f, m] of Object.entries(meta)) {
    if (m && m.id === info.id && f !== path.basename(target)) {
      for (const g of [f, f + '.disabled']) fs.rmSync(path.join(path.dirname(target), g), { force: true });
      delete meta[f];
    }
  }
  meta[path.basename(target)] = { title: info.title, icon: info.icon_url, id: info.id, slug: info.slug, desc: info.description, ver: list[0].version_number };
  fs.writeFileSync(index, JSON.stringify(meta));
  for (const d of list[0].dependencies) if (d.dependency_type === 'required' && d.project_id) await installMod(root, version, loader, d.project_id, seen, dirLoader, d.version_id || null);
}

// Arregla versiones que no cuadran entre mods (p. ej. Sodium Extra beta pide un Sodium beta exacto):
// lee el fabric.mod.json de cada jar y, si un mod pide una version EXACTA de otro que tenemos distinta, baja esa version de Modrinth.
async function fixDeps(root, version, dirLoader, log) {
  let AdmZip; try { AdmZip = require('adm-zip'); } catch { return; }
  const mods = path.join(instanceDir(root, version, dirLoader), 'mods');
  if (!fs.existsSync(mods)) return;
  const jars = fs.readdirSync(mods).filter(f => f.endsWith('.jar'));
  const info = {};
  for (const f of jars) {
    try {
      const e = new AdmZip(path.join(mods, f)).getEntry('fabric.mod.json'); if (!e) continue;
      const j = JSON.parse(e.getData().toString('utf8').replace(/^\uFEFF/, ''));
      info[f] = { id: j.id, version: String(j.version || ''), depends: j.depends || {} };
    } catch {}
  }
  const byId = {}; for (const [f, i] of Object.entries(info)) byId[i.id] = { file: f, version: i.version };
  const meta = readMeta(mods);
  const exact = r => typeof r === 'string' && r && !/[<>=~^*| ]/.test(r);
  const done = new Set();
  for (const i of Object.values(info)) {
    for (const [dep, req] of Object.entries(i.depends)) {
      const have = byId[dep];
      if (!have || done.has(dep) || !exact(req) || req === have.version) continue;
      done.add(dep);
      const slug = (meta[have.file] && (meta[have.file].slug || meta[have.file].id)) || dep;
      try {
        const q = `loaders=${encodeURIComponent('["fabric"]')}&game_versions=${encodeURIComponent(JSON.stringify([version]))}`;
        const list = await json(`https://api.modrinth.com/v2/project/${encodeURIComponent(slug)}/version?${q}`);
        const base = req.split('+')[0];
        const v = list.find(x => x.version_number === req || x.version_number.includes(base));
        if (!v) { log(`No encontre ${dep} ${req} en Modrinth`); continue; }
        const file = v.files.find(x => x.primary) || v.files[0];
        const target = path.join(mods, path.basename(file.filename));
        if (!fs.existsSync(target)) await download(file.url, target);
        if (path.basename(target) !== have.file) fs.rmSync(path.join(mods, have.file), { force: true });
        const m = meta[have.file] || {}; delete meta[have.file]; meta[path.basename(target)] = { ...m, ver: v.version_number, pinned: true };
        fs.writeFileSync(path.join(mods, 'bonth-mods.json'), JSON.stringify(meta));
        log(`${dep} cambiado a ${req} (lo pide ${i.id})`);
      } catch (e) { log(`No pude ajustar ${dep}: ${e.message}`); }
    }
  }
}

const SORTS = { relevance: 'relevance', downloads: 'downloads', updated: 'updated', newest: 'newest' };
const TYPES = { mod: 'mods', resourcepack: 'resourcepacks', shader: 'shaderpacks', datapack: 'datapacks' };
// Explorador estilo Lunar: tipo, texto, version, categorias y orden. Los mods siempre son de Fabric.
function search(o) {
  o = o || {};
  const type = TYPES[o.type] ? o.type : 'mod';
  const facets = [[`project_type:${type}`]];
  if (type === 'mod') facets.push(['categories:fabric']);
  if (o.version) facets.push([`versions:${String(o.version)}`]);
  for (const c of (Array.isArray(o.categories) ? o.categories : []).slice(0, 6)) if (/^[a-z0-9+-]{1,30}$/.test(c)) facets.push([`categories:${c}`]);
  const index = SORTS[o.sort] || 'relevance';
  const off = Math.max(0, Math.min(1000, parseInt(o.offset, 10) || 0));
  return json(`https://api.modrinth.com/v2/search?limit=20&offset=${off}&index=${index}&query=${encodeURIComponent(String(o.query || '').slice(0, 80))}&facets=${encodeURIComponent(JSON.stringify(facets))}`);
}
// Ficha de un proyecto de Modrinth (descripcion, estadisticas, versiones para la version elegida) para mostrarla al hacer clic.
async function project(id, version, type) {
  id = String(id || '');
  if (!/^[A-Za-z0-9]{6,12}$/.test(id)) throw new Error('Proyecto no valido');
  const q = `game_versions=${encodeURIComponent(JSON.stringify([String(version || '')]))}` + (type === 'mod' ? `&loaders=${encodeURIComponent(JSON.stringify(['fabric']))}` : '');
  const [p, vers, team] = await Promise.all([
    json(`https://api.modrinth.com/v2/project/${id}`),
    json(`https://api.modrinth.com/v2/project/${id}/version?${q}`).catch(() => []),
    json(`https://api.modrinth.com/v2/project/${id}/members`).catch(() => [])
  ]);
  const owner = (team.find(m => m.role === 'Owner') || team[0] || {}).user || {};
  return {
    id: p.id, title: p.title, description: p.description, body: String(p.body || '').slice(0, 12000), icon: p.icon_url, downloads: p.downloads, followers: p.followers,
    categories: p.categories || [], versions: (p.game_versions || []).slice(-12), gameVersions: p.game_versions || [], loaders: p.loaders || [], updated: p.updated, published: p.published,
    license: p.license && p.license.name, client: p.client_side, server: p.server_side, author: owner.username || '',
    gallery: (p.gallery || []).slice(0, 6).map(x => x.url), links: { source: p.source_url, issues: p.issues_url, wiki: p.wiki_url, discord: p.discord_url, page: `https://modrinth.com/${p.project_type}/${p.slug}` },
    builds: vers.slice(0, 5).map(v => ({ number: v.version_number, name: v.name, date: v.date_published, downloads: v.downloads, type: v.version_type }))
  };
}
// Paquetes de recursos, shaders y datapacks: se descargan a su carpeta dentro de la instancia.
async function installPack(root, version, loader, id, type) {
  const dirName = TYPES[type];
  if (!dirName || type === 'mod') return installMod(root, version, loader, id, new Set(), loader);
  const list = await json(`https://api.modrinth.com/v2/project/${encodeURIComponent(id)}/version?game_versions=${encodeURIComponent(JSON.stringify([version]))}`);
  if (!list.length) throw new Error(`No hay version para ${version}`);
  const file = list[0].files.find(f => f.primary) || list[0].files[0];
  const dir = path.join(instanceDir(root, version, loader), dirName);
  fs.mkdirSync(dir, { recursive: true });
  const target = path.join(dir, path.basename(file.filename));
  if (!fs.existsSync(target)) await download(file.url, target);
  return dirName;
}

// Pantalla de carga de Bonth en la 1.8.9: Forge dibuja la suya leyendo config/splash.properties y las imagenes de la carpeta resources/.
// Fondo oscuro, logo de Bonth, barras con el color de Bonth y sin el yunque de Forge.
const BLANK_PNG = 'iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAAAEklEQVR4XmNgGAWjYBSMAggAAAQQAAFmwWQLAAAAAElFTkSuQmCC'; // 16x16 totalmente transparente
function legacySplash(dir, accent) {
  try {
    const tex = path.join(dir, 'resources', 'assets', 'bonthclient', 'textures');
    fs.mkdirSync(tex, { recursive: true });
    fs.copyFileSync(path.join(__dirname, 'ui', 'splash189.png'), path.join(tex, 'splash_logo.png'));
    fs.writeFileSync(path.join(tex, 'blank.png'), Buffer.from(BLANK_PNG, 'base64'));
    fs.mkdirSync(path.join(dir, 'config'), { recursive: true });
    fs.writeFileSync(path.join(dir, 'config', 'splash.properties'), [
      'enabled=true', 'rotate=false', 'showMemory=false', 'logoOffset=0',
      // Pantalla de carga totalmente negra: sin logo (Forge lo pintaba oscuro y se veia feo), y los textos y barras del mismo negro que el fondo.
      'background=0x000000', 'font=0x000000', 'barBorder=0x000000', 'bar=0x000000', 'barBackground=0x000000',
      'resourcePackPath=resources', 'logoTexture=bonthclient:textures/blank.png', 'forgeTexture=bonthclient:textures/blank.png'
    ].join('\n') + '\n');
  } catch {}
}

async function joptFix(root, log) {
  const lib = v => path.join(root, 'libraries', 'net', 'sf', 'jopt-simple', 'jopt-simple', v, `jopt-simple-${v}.jar`);
  try {
    if (!fs.existsSync(lib('4.6'))) await download('https://libraries.minecraft.net/net/sf/jopt-simple/jopt-simple/4.6/jopt-simple-4.6.jar', lib('4.6'));
    const good = fs.readFileSync(lib('4.6'));
    if (!fs.existsSync(lib('4.5')) || fs.statSync(lib('4.5')).size !== good.length) { fs.mkdirSync(path.dirname(lib('4.5')), { recursive: true }); fs.writeFileSync(lib('4.5'), good); }
  } catch (e) { log(`No se pudo preparar jopt-simple: ${e.message}`); }
}

// OptiFine para 1.8.9 (HD U M5, el que usan los clientes de PvP). Se baja una vez de optifine.net.
const OPTIFINE = 'OptiFine_1.8.9_HD_U_M5.jar';
async function optifine(dir, log) {
  const mods = path.join(dir, 'mods');
  if (fs.readdirSync(mods).some(f => /^optifine/i.test(f) && f.endsWith('.jar'))) return;
  try {
    const page = await (await fetch(`https://optifine.net/adloadx?f=${OPTIFINE}`, { headers: { 'User-Agent': 'Mozilla/5.0 BonthLauncher' } })).text();
    const m = page.match(/href=['"]?(downloadx\?f=[^'" >]+)/i);
    if (!m) throw new Error('enlace no encontrado');
    const r = await fetch(`https://optifine.net/${m[1].replace(/&amp;/g, '&')}`, { headers: { 'User-Agent': 'Mozilla/5.0 BonthLauncher' } });
    if (!r.ok) throw new Error(`error ${r.status}`);
    const buf = Buffer.from(await r.arrayBuffer());
    if (buf.length < 500000 || buf[0] !== 0x50 || buf[1] !== 0x4b) throw new Error('archivo invalido');
    fs.writeFileSync(path.join(mods, OPTIFINE), buf);
    log('OptiFine instalado');
  } catch (e) { log(`No se pudo descargar OptiFine (${e.message}). Puedes ponerlo a mano en la carpeta mods.`); }
}

// 1.8.9: ajustes de rendimiento de la primera vez (sin cambiar como se ve el juego): VBOs, render rapido de OptiFine y animaciones inteligentes.
function legacyDefaults(dir) {
  setOption(dir, 'useVbo', 'true'); setOption(dir, 'fboEnable', 'true'); setOption(dir, 'renderDistance', 8);
  setOption(dir, 'mipmapLevels', 4); setOption(dir, 'entityShadows', 'true');
  const of = path.join(dir, 'optionsof.txt');
  if (!fs.existsSync(of)) fs.writeFileSync(of, ['ofFastRender:true', 'ofFastMath:true', 'ofSmartAnimations:true', 'ofChunkUpdates:1', 'ofChunkUpdatesDynamic:false',
    'ofLazyChunkLoading:true', 'ofSmoothFps:false', 'ofDynamicFov:true', 'ofShowCapes:true', 'ofAaLevel:0', 'ofAfLevel:1', 'ofRenderRegions:true', 'ofSmoothWorld:true', 'ofFogType:1'].join('\n') + '\n');
}

function setOption(dir, key, value) {
  const file = path.join(dir, 'options.txt');
  const lines = fs.existsSync(file) ? fs.readFileSync(file, 'utf8').split(/\r?\n/).filter(l => l && !l.startsWith(`${key}:`)) : [];
  lines.push(`${key}:${value}`);
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(file, lines.join('\n') + '\n');
}

async function play({ root, auth, accounts, settings, bundled, uploads, log, progress, ready, prepare, started, closed }) {
  const { version, loader, ram } = settings, eff = settings.effective || {};
  const dir = instanceDir(root, version, loader);
  const maxMb = eff.ramMb ? Math.max(1024, Math.round(eff.ramMb)) : Math.max(1, ram) * 1024;
  // El Bonth Mod funciona en Vanilla y en Fabric: Vanilla arranca con Fabric por debajo (solo Bonth + Fabric API) pero conserva su propia carpeta de juego.
  const forgeLike = loader === 'forge' || loader === 'optifine';
  const bonthJar = !forgeLike || version === '1.8.9' ? modJar(bundled, version) : null;
  const bonth = !!bonthJar;
  const runLoader = loader === 'vanilla' && bonth ? 'fabric' : loader;
  const legacy = version === '1.8.9';
  fs.mkdirSync(path.join(dir, 'mods'), { recursive: true });
  progress('Preparando Java...', 4);
  const javaPath = await java(root, version, log);
  progress('Java listo', 12);
  fs.mkdirSync(path.join(dir, 'logs'), { recursive: true });
  // El juego abre grande (como Lunar): ~80% de la pantalla, entre 1100x650 y 1920x1080.
  function bigWindow() {
    try {
      const { screen } = require('electron'); const wa = screen.getPrimaryDisplay().workAreaSize, sf = 1;
      return { width: Math.max(1100, Math.min(1920, Math.round(wa.width * 0.8 * sf))), height: Math.max(650, Math.min(1080, Math.round(wa.height * 0.8 * sf))) };
    } catch { return { width: 1280, height: 720 }; }
  }
  const opts = {
    root, authorization: auth, javaPath,
    version: { number: version, type: 'release' },
    memory: { max: `${maxMb}M`, min: `${Math.min(maxMb, 2048)}M` },
    customArgs: [`-XX:ErrorFile=${path.join(dir, 'logs', 'hs_err_%p.log')}`, '-XX:+UnlockExperimentalVMOptions', '-XX:+UseG1GC', '-XX:G1NewSizePercent=20', '-XX:G1ReservePercent=20', '-XX:MaxGCPauseMillis=50',
      // Recolector de memoria con pausas cortas (menos tirones), sin cambiar nada del juego
      '-XX:+ParallelRefProcEnabled', '-XX:+DisableExplicitGC', '-XX:G1HeapRegionSize=16M', '-XX:G1MixedGCCountTarget=4', '-XX:InitiatingHeapOccupancyPercent=15',
      '-XX:G1MixedGCLiveThresholdPercent=90', '-XX:G1RSetUpdatingPauseTimePercent=5', '-XX:SurvivorRatio=32', '-XX:MaxTenuringThreshold=1', '-XX:+PerfDisableSharedMem', '-XX:+UseStringDeduplication',
      // Java 25 (26.x): objetos mas pequenos en memoria
      ...(/^26\./.test(version) ? ['-XX:+UseCompactObjectHeaders'] : []),
      // 26.x (Java 25, LWJGL 3.4): sin esto LWJGL usa su modo viejo de memoria (sun.misc.Unsafe), el que sale en el aviso del log.
      ...(/^26\./.test(version) ? ['--enable-native-access=ALL-UNNAMED'] : [])],
    overrides: { gameDirectory: dir },
    window: eff.width && eff.height ? { width: eff.width, height: eff.height, ...(eff.fullscreen ? { fullscreen: true } : {}) } : { ...bigWindow(), ...(eff.fullscreen ? { fullscreen: true } : {}) }
  };
  // Entrar directo a un servidor al abrir (Quick Play desde 1.20; antes, --server/--port)
  if (eff.join) { const v = version.split('.').map(Number); opts.quickPlay = (v[0] > 1 || v[1] >= 20) ? { type: 'multiplayer', identifier: eff.join } : { type: 'legacy', identifier: eff.join }; }
  if (runLoader === 'fabric') {
    log('Preparando Fabric...'); progress('Preparando Fabric...', 16);
    opts.version.custom = await fabricProfile(root, version);
  }
  if (forgeLike) { log('Preparando Forge...'); progress('Preparando Forge...', 16); opts.forge = await forgeInstaller(root, version); }
  // Forge 1.8.9 pide jopt-simple 4.5 y Minecraft 1.8.9 necesita la 4.6: si carga la vieja, el juego se cierra al abrir
  // (NoSuchMethodError allowsUnrecognizedOptions). La 4.6 sirve para los dos, asi que se pone tambien en lugar de la 4.5.
  if (legacy && forgeLike) await joptFix(root, log);
  if (legacy) legacySplash(dir, settings.accent);
  for (const f of fs.readdirSync(path.join(dir, 'mods'))) if (/^bonth-client.*\.jar$/.test(f)) fs.rmSync(path.join(dir, 'mods', f), { force: true });
  if (bonth) {
    progress('Instalando Bonth Mod...', 30);
    fs.copyFileSync(bonthJar, path.join(dir, 'mods', 'bonth-client.jar'));
    if (!legacy) await installMod(root, version, 'fabric', 'fabric-api', new Set(), loader);
  }
  // 1.8.9 con OptiFine: Forge + OptiFine (se baja de optifine.net, la pagina oficial). Con Forge: sin OptiFine.
  if (legacy && loader === 'optifine') { progress('Instalando OptiFine...', 34); await optifine(dir, log); }
  // Boost de FPS sin perder calidad: Sodium, Lithium, FerriteCore, ImmediatelyFast y Entity Culling (si existen para esa version).
  // En 26.x el motor de render cambio: los mods de FPS (Sodium, ImmediatelyFast...) pueden tirar el juego de forma nativa, asi que no se instalan ahi.
  // En 26.x solo van los que no tocan el render: Lithium (logica del juego, menos tirones) y FerriteCore (menos memoria = menos pausas del recolector).
  if (runLoader === 'fabric') { // siempre activado (ya no se puede apagar)
    progress('Instalando mejoras de FPS...', 34);
    const perf = PERF_MODS(version);
    // Se revisan actualizaciones una vez al dia; los demas arranques no esperan a Modrinth.
    const cacheFile = path.join(dir, 'mods', '.bonth-perf.json');
    let cache = {}; try { cache = JSON.parse(fs.readFileSync(cacheFile, 'utf8')); } catch {}
    const meta = readMeta(path.join(dir, 'mods')), have = id => Object.entries(meta).some(([f, m]) => m && (m.slug === id || m.id === id || (m.title || '').toLowerCase().replace(/\s+/g, '-') === id) && (fs.existsSync(path.join(dir, 'mods', f)) || fs.existsSync(path.join(dir, 'mods', f + '.disabled'))));
    const day = 864e5, now = Date.now();
    // Uno por uno: todos escriben la misma lista de mods (bonth-mods.json)
    for (const id of perf) {
      if (have(id) || (cache[id] && now - cache[id].at < day && cache[id].none)) continue; // ya esta: no se toca (otro mod puede pedir esa version exacta)
      try { await installMod(root, version, 'fabric', id, new Set(), loader); cache[id] = { at: now, ok: true }; }
      catch (e) { cache[id] = { at: now, none: /no tiene version/.test(e.message) }; log(`Mejora de FPS omitida (${id}): ${e.message}`); }
    }
    try { fs.writeFileSync(cacheFile, JSON.stringify(cache)); } catch {}
  }
  if (runLoader === 'fabric') { progress('Revisando mods...', 37); await fixDeps(root, version, loader, log); }
  // Primera vez en esta instancia: GUI scale en 2 y sin limite de FPS ni VSync.
  const initFile = path.join(dir, '.bonth-init');
  if (!fs.existsSync(initFile)) {
    setOption(dir, 'guiScale', 2); setOption(dir, 'enableVsync', 'false'); setOption(dir, 'maxFps', 260);
    if (legacy) legacyDefaults(dir);
    fs.writeFileSync(initFile, '1');
  }
  // Una sola vez por instancia (tambien en las que ya existian): opciones que cuestan FPS y casi no se notan. Si luego las cambias, se respetan.
  // - entityShadows: la sombrita redonda bajo los mobs y jugadores   - biomeBlendRadius 1: mezcla de colores entre biomas (de 5x5 a 3x3)
  // - renderClouds fast: nubes planas en vez de 3D (siguen viendose)
  const perfOpts = path.join(dir, '.bonth-perf-opts');
  if (!legacy && !fs.existsSync(perfOpts)) {
    try { setOption(dir, 'entityShadows', 'false'); setOption(dir, 'biomeBlendRadius', 1); setOption(dir, 'renderClouds', '"fast"'); fs.writeFileSync(perfOpts, '1'); } catch {}
  }
  const accountsFile = path.join(dir, 'bonth-accounts.json');
  if (bonth) fs.writeFileSync(accountsFile, JSON.stringify({ accounts }));
  if (prepare) prepare(dir, bonth);
  const client = new Client();
  client.on('progress', p => { log(`Descargando ${p.type}: ${p.task}/${p.total}`); if (p.total) progress(`Descargando ${p.type}...`, 40 + Math.min(48, (p.task / p.total) * 48)); });
  client.on('data', d => {
    const line = String(d).trim();
    log(line.slice(0, 200));
    try { fs.appendFileSync(path.join(dir, 'logs', 'launcher-output.txt'), line + '\n'); } catch {}
    // 1.8.9: la carga de Forge no se ve; el launcher sigue cargando hasta que el menu de Bonth esta listo
    if (legacy ? /\[Bonth\] ready/.test(line) : /Sound engine started|OpenAL initialized|Created: \d+x\d+/.test(line)) ready();
  });
  client.on('debug', d => console.log(d));
  let gone = false;
  client.on('close', code => { gone = true; fs.rmSync(accountsFile, { force: true }); closed(code); });
  log('Iniciando Minecraft...'); progress('Iniciando Minecraft...', 90);
  const child = await client.launch(opts);
  if (legacy) setTimeout(() => { if (!gone) try { ready(); } catch {} }, 120000); // por si el mod no avisa
  if (!child) throw new Error('Minecraft no pudo iniciar');
  // Mas prioridad de CPU para el juego (Windows: por encima de lo normal) = FPS mas estables
  try { require('os').setPriority(child.pid, require('os').constants.priority.PRIORITY_ABOVE_NORMAL); } catch {}
  if (started) started(child.pid);
}

const loadersFor = v => (VERSIONS.find(x => x.id === v) || { loaders: [] }).loaders;
module.exports = { setOption, readMeta, versions, instanceDir, setActivePack, baseInstanceDir, validVersion, installMod, installPack, search, project, play, loadersFor, BONTH_VERSION, modJar };
