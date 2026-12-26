// Reproductor de musica del mod: lee de Windows lo que suena (Spotify, navegador, etc.) y lo deja en la carpeta del juego.
// Un solo PowerShell que se queda abierto mientras juegas: cada ~0.7 s escribe una linea JSON con la cancion, y si
// el mod pide algo (bonth-media-cmd.txt: play / next / prev) se lo pasa a Windows. Solo Windows 10/11.
// La portada: PowerShell manda los bytes de la imagen (en base64) y aqui se convierte a PNG de 128x128 con Electron.
// Al cambiar de cancion se busca la portada en internet al instante (iTunes / Deezer, comprobando artista y titulo): esa
// manda. La de Windows solo se usa si internet no la encuentra, y con cuidado: Spotify a veces da la portada de una
// cancion anterior (no solo la de justo antes), asi que se descarta cualquier imagen ya vista en las ultimas canciones y
// solo vale cuando llega igual dos veces seguidas.
// La letra sincronizada sale de LRCLIB (base de datos publica de letras con tiempos) y se deja en bonth-media-lyrics.json.
const { spawn } = require('child_process');
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');
const os = require('os');

const SCRIPT = String.raw`
param([string]$dir)
$ErrorActionPreference = 'Stop'
try { [Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false) } catch { }
$log = Join-Path $dir 'bonth-media-log.txt'
function Log($m) { try { Add-Content -LiteralPath $log -Value ((Get-Date -Format s) + ' ' + $m) -Encoding UTF8 } catch { } }
try {
  Add-Type -AssemblyName System.Runtime.WindowsRuntime
  $asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation` + '`' + String.raw`1' })[0]
  $null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
  $null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
  $null = [Windows.Storage.Streams.DataReader, Windows.Storage.Streams, ContentType = WindowsRuntime]
} catch { Log ('init: ' + $_) }
function Await($op, [Type]$t) { $task = $asTask.MakeGenericMethod($t).Invoke($null, @($op)); $null = $task.Wait(4000); $task.Result }
$mgr = $null
try { $mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]) } catch { Log ('manager: ' + $_) }
$cmdFile = Join-Path $dir 'bonth-media-cmd.txt'
$lastKey = ''; $needArt = $false; $tries = 0
while ($true) {
  $o = $null
  try {
    $s = $null
    if ($mgr) { $s = $mgr.GetCurrentSession() }
    if (Test-Path -LiteralPath $cmdFile) {
      $parts = ((Get-Content -LiteralPath $cmdFile -Raw) + '').Trim().Split(' ')
      $c = $parts[0]; $arg = if ($parts.Count -gt 1) { $parts[1] } else { '' }
      Remove-Item -LiteralPath $cmdFile -Force
      if ($s) {
        if ($c -eq 'play') { $null = Await ($s.TryTogglePlayPauseAsync()) ([bool]) }
        elseif ($c -eq 'next') { $null = Await ($s.TrySkipNextAsync()) ([bool]) }
        elseif ($c -eq 'prev') { $null = Await ($s.TrySkipPreviousAsync()) ([bool]) }
        elseif ($c -eq 'seek') {
          # adelantar / atrasar (la barra del reproductor del juego); en 100 ns, como lo pide Windows
          $sec = 0.0; [void][double]::TryParse($arg, [Globalization.NumberStyles]::Float, [Globalization.CultureInfo]::InvariantCulture, [ref]$sec)
          $ok = Await ($s.TryChangePlaybackPositionAsync([long]($sec * 10000000))) ([bool])
          if (-not $ok) { Log ('seek no soportado por ' + $s.SourceAppUserModelId) }
        }
      }
    }
    if ($s) {
      $p = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
      $tl = $s.GetTimelineProperties()
      $pb = $s.GetPlaybackInfo()
      $playing = [string]$pb.PlaybackStatus -eq 'Playing'
      $pos = $tl.Position.TotalSeconds
      if ($playing) { $pos += ([DateTimeOffset]::Now - $tl.LastUpdatedTime).TotalSeconds }
      $key = "$($p.Title)|$($p.Artist)"
      if ($key -ne $lastKey) { $lastKey = $key; $needArt = $true; $tries = 0 }
      $img = $null
      # la portada a veces llega unos segundos despues que el titulo (Spotify): se reintenta
      if ($needArt -and $tries -lt 12) {
        $tries++
        try {
          if ($p.Thumbnail) {
            $st = Await ($p.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
            $size = [uint32]$st.Size
            if ($size -gt 0) {
              $r = New-Object Windows.Storage.Streams.DataReader($st.GetInputStreamAt(0))
              $null = Await ($r.LoadAsync($size)) ([uint32])
              $bytes = New-Object byte[] $size
              $r.ReadBytes($bytes)
              $img = [Convert]::ToBase64String($bytes)
              if ($tries -ge 8) { $needArt = $false }
            }
          }
        } catch { Log ('thumb: ' + $_) }
      }
      $o = [ordered]@{ title = [string]$p.Title; artist = [string]$p.Artist; pos = [double]$pos; dur = [double]$tl.EndTime.TotalSeconds; playing = $playing; app = [string]$s.SourceAppUserModelId; key = $key; img = $img; noArt = ($needArt -and $tries -ge 12 -and -not $img) }
    } else { $o = [ordered]@{ title = ''; artist = ''; pos = 0; dur = 0; playing = $false; app = ''; key = ''; img = $null; noArt = $false } }
  } catch { Log ('loop: ' + $_) }
  if ($o) { [Console]::Out.WriteLine(($o | ConvertTo-Json -Compress)); [Console]::Out.Flush() }
  Start-Sleep -Milliseconds 700
}
`;

let proc = null, dir = null, last = '', buf = '', art = 0, songKey = null, artKey = null, artFrom = null, lookupTimer = null;
let winHash = null, lyrKey = null;
// portada: estado de la busqueda en internet ('wait' | 'ok' | 'none'), imagenes vistas en las canciones anteriores,
// las vistas en esta, y la candidata de Windows (la ultima que llego igual dos veces seguidas)
let webState = 'wait', seenNow = new Set(), oldHashes = [], lastWin = null, winCand = null;
const UA = { 'User-Agent': 'Bonth Client (https://bonthclient.site)' };
const hash = b => crypto.createHash('sha1').update(b).digest('hex');
const cur = { title: '', artist: '', pos: 0, dur: 0, playing: false, app: '' };

function writeJson() {
  if (!dir) return;
  const key = JSON.stringify([cur.title, cur.artist, Math.round(cur.pos), cur.dur, cur.playing, art]);
  if (key === last) return;
  last = key;
  try { fs.writeFileSync(path.join(dir, 'bonth-media.json'), JSON.stringify({ ...cur, art, at: Date.now() })); } catch {}
}

/** Guarda la portada como PNG cuadrado de 128x128 (lo que carga el mod). */
function saveCover(buffer, from, forKey) {
  if (!dir || forKey !== songKey) return false;
  try {
    const { nativeImage } = require('electron');
    let im = nativeImage.createFromBuffer(buffer);
    if (im.isEmpty()) return false;
    const { width: w, height: h } = im.getSize(), s = Math.min(w, h);
    if (w !== h) im = im.crop({ x: Math.floor((w - s) / 2), y: Math.floor((h - s) / 2), width: s, height: s });
    im = im.resize({ width: 128, height: 128, quality: 'best' });
    const tmp = path.join(dir, 'bonth-media.png.tmp');
    fs.writeFileSync(tmp, im.toPNG());
    fs.renameSync(tmp, path.join(dir, 'bonth-media.png'));
    artKey = forKey; artFrom = from; art++;
    writeJson();
    return true;
  } catch { return false; }
}

/** Texto comparable: sin acentos, minusculas, sin "(feat. ...)", "- Remastered", etc. */
function norm(x) {
  return String(x || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase()
    .replace(/\s*[\(\[].*?[\)\]]/g, '').replace(/\s+-\s+.*$/, '').replace(/[^a-z0-9]+/g, ' ').trim();
}
const firstArtist = a => String(a || '').split(/,|&| x | feat\.? | ft\.? /i)[0].trim();
function sameArtist(a, b) { const x = norm(firstArtist(a)), y = norm(b); return !!x && !!y && (y.includes(x) || x.includes(y)); }
function sameTitle(a, b) { const x = norm(a), y = norm(b); return !!x && !!y && (y.includes(x) || x.includes(y)); }

async function getJson(url) {
  const r = await fetch(url, { headers: UA, signal: AbortSignal.timeout(7000) });
  if (!r.ok) return null;
  return r.json();
}

/** Portada de internet: iTunes y Deezer a la vez; vale la primera que coincida en artista y titulo. */
async function lookup(forKey, title, artist) {
  if (!title || forKey !== songKey || artKey === forKey) return;
  const q = `${firstArtist(artist)} ${String(title).replace(/\s*[\(\[].*?[\)\]]/g, '')}`.trim();
  const itunes = getJson(`https://itunes.apple.com/search?term=${encodeURIComponent(q)}&entity=song&limit=8`).then(j => {
    const hit = ((j && j.results) || []).find(x => sameArtist(artist, x.artistName) && sameTitle(title, x.trackName));
    return hit && hit.artworkUrl100 ? hit.artworkUrl100.replace(/100x100bb/, '300x300bb') : null;
  }).catch(() => null);
  const deezer = getJson(`https://api.deezer.com/search?q=${encodeURIComponent(q)}&limit=8`).then(j => {
    const hit = ((j && j.data) || []).find(x => x.artist && sameArtist(artist, x.artist.name) && sameTitle(title, x.title));
    return hit && hit.album ? hit.album.cover_medium || hit.album.cover_big : null;
  }).catch(() => null);
  const url = await Promise.any([itunes, deezer].map(p => p.then(u => u || Promise.reject(new Error('none'))))).catch(() => null);
  if (forKey !== songKey) return;
  if (!url) { webNone(forKey); return; }
  if (artFrom === 'web') return;
  try {
    const ir = await fetch(url, { signal: AbortSignal.timeout(7000) });
    if (ir.ok && forKey === songKey && saveCover(Buffer.from(await ir.arrayBuffer()), 'web', forKey)) { webState = 'ok'; return; }
  } catch {}
  webNone(forKey);
}

/** Internet no tiene la portada: se usa la de Windows (si ya hay una fiable). */
function webNone(forKey) {
  if (forKey !== songKey || webState === 'ok') return;
  webState = 'none';
  if (winCand && artFrom !== 'windows') saveCover(winCand, 'windows', forKey);
}

/** Portada que manda Windows: se descarta si ya salio en canciones anteriores y solo vale si llega igual dos veces. */
function onWinImage(b, forKey) {
  const h = hash(b);
  if (oldHashes.includes(h)) return;
  seenNow.add(h);
  if (lastWin !== h) { lastWin = h; return; }
  if (winHash === h) return;
  winHash = h; winCand = b;
  if (webState === 'none') saveCover(b, 'windows', forKey);
}

/** Letra con tiempos (LRC) de LRCLIB: primero exacta por artista, titulo y duracion; si no, la mejor busqueda. */
function parseLrc(txt) {
  const out = [];
  for (const line of String(txt || '').split(/\r?\n/)) {
    const tags = [...line.matchAll(/\[(\d+):(\d+(?:\.\d+)?)\]/g)];
    if (!tags.length) continue;
    const text = line.replace(/\[[^\]]*\]/g, '').trim();
    for (const m of tags) out.push([+m[1] * 60 + +m[2], text]);
  }
  return out.sort((a, b) => a[0] - b[0]);
}
async function lyrics(forKey, title, artist, dur) {
  if (!dir) return;
  const file = path.join(dir, 'bonth-media-lyrics.json');
  try { fs.unlinkSync(file); } catch {}
  if (!title) return;
  let synced = null;
  try {
    const t = String(title).replace(/\s*[\(\[].*?[\)\]]/g, '').trim(), a = firstArtist(artist);
    let j = await getJson(`https://lrclib.net/api/get?artist_name=${encodeURIComponent(a)}&track_name=${encodeURIComponent(t)}${dur > 0 ? `&duration=${Math.round(dur)}` : ''}`).catch(() => null);
    if (j && j.syncedLyrics) synced = j.syncedLyrics;
    if (!synced) {
      const list = await getJson(`https://lrclib.net/api/search?q=${encodeURIComponent(`${a} ${t}`)}`).catch(() => null);
      const hit = (list || []).filter(x => x.syncedLyrics && sameArtist(artist, x.artistName) && sameTitle(title, x.trackName))
        .sort((x, y) => Math.abs((x.duration || 0) - dur) - Math.abs((y.duration || 0) - dur))[0];
      if (hit) synced = hit.syncedLyrics;
    }
  } catch {}
  if (forKey !== songKey || !dir) return;
  const lines = parseLrc(synced);
  if (!lines.length) return;
  try { fs.writeFileSync(file + '.tmp', JSON.stringify({ key: forKey, lines })); fs.renameSync(file + '.tmp', file); } catch {}
}

function onLine(o) {
  cur.title = o.title || ''; cur.artist = o.artist || ''; cur.pos = +o.pos || 0; cur.dur = +o.dur || 0; cur.playing = !!o.playing; cur.app = o.app || '';
  const key = o.key || `${cur.title}|${cur.artist}`;
  if (key !== songKey) {
    songKey = key; artKey = null; artFrom = null; lyrKey = null;
    // lo visto en la cancion que termina pasa a la lista de "viejas" (se guardan las de las ultimas canciones)
    for (const h of seenNow) if (!oldHashes.includes(h)) oldHashes.push(h);
    if (oldHashes.length > 40) oldHashes = oldHashes.slice(-40);
    seenNow = new Set(); lastWin = null; winHash = null; winCand = null; webState = 'wait';
    try { fs.unlinkSync(path.join(dir, 'bonth-media.png')); } catch {}
    art++;
    clearTimeout(lookupTimer);
    // portada de internet al instante (la de Windows la reemplaza si llega bien)
    if (cur.title) lookup(key, cur.title, cur.artist);
  }
  // la letra se pide cuando ya se sabe la duracion (Windows la da un instante despues del titulo)
  if (cur.title && lyrKey !== key && (cur.dur > 0 || Date.now() - (onLine.at || 0) > 1500)) { lyrKey = key; lyrics(key, cur.title, cur.artist, cur.dur); }
  if (key !== onLine.k) { onLine.k = key; onLine.at = Date.now(); }
  if (o.img) onWinImage(Buffer.from(o.img, 'base64'), key);
  if (o.noArt && artKey !== key) lookup(key, cur.title, cur.artist);
  writeJson();
}

function start(gameDir) {
  if (process.platform !== 'win32' || !gameDir) return;
  stop();
  dir = gameDir; last = ''; buf = ''; songKey = null; artKey = null; winHash = null; lyrKey = null;
  webState = 'wait'; seenNow = new Set(); oldHashes = []; lastWin = null; winCand = null;
  try {
    const file = path.join(os.tmpdir(), 'bonth-media.ps1');
    fs.writeFileSync(file, '﻿' + SCRIPT);
    proc = spawn('powershell.exe', ['-NoProfile', '-NonInteractive', '-ExecutionPolicy', 'Bypass', '-File', file, gameDir], { windowsHide: true, stdio: ['ignore', 'pipe', 'ignore'] });
    proc.stdout.setEncoding('utf8');
    proc.stdout.on('data', d => {
      buf += d;
      let i;
      while ((i = buf.indexOf('\n')) >= 0) {
        const line = buf.slice(0, i).trim(); buf = buf.slice(i + 1);
        if (!line.startsWith('{')) continue;
        try { onLine(JSON.parse(line)); } catch {}
      }
    });
    proc.on('exit', () => { proc = null; });
  } catch { proc = null; }
}

function stop() {
  if (proc) { try { proc.kill(); } catch {} proc = null; }
  clearTimeout(lookupTimer);
  if (dir) { for (const f of ['bonth-media.json', 'bonth-media-cmd.txt', 'bonth-media-lyrics.json']) { try { fs.unlinkSync(path.join(dir, f)); } catch {} } }
  dir = null;
}

module.exports = { start, stop };
