// Reproductor de musica del mod: lee de Windows lo que suena (Spotify, navegador, etc.) y lo deja en la carpeta del juego.
// Un solo PowerShell que se queda abierto mientras juegas: cada ~0.7 s escribe una linea JSON con la cancion, y si
// el mod pide algo (bonth-media-cmd.txt: play / next / prev) se lo pasa a Windows. Solo Windows 10/11.
// La portada: PowerShell manda los bytes de la imagen (en base64) y aqui se convierte a PNG de 128x128 con Electron.
// Si Windows no da portada, se busca la de la cancion en iTunes (titulo + artista).
const { spawn } = require('child_process');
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
      $c = ((Get-Content -LiteralPath $cmdFile -Raw) + '').Trim().Split(' ')[0]
      Remove-Item -LiteralPath $cmdFile -Force
      if ($s) {
        if ($c -eq 'play') { $null = Await ($s.TryTogglePlayPauseAsync()) ([bool]) }
        elseif ($c -eq 'next') { $null = Await ($s.TrySkipNextAsync()) ([bool]) }
        elseif ($c -eq 'prev') { $null = Await ($s.TrySkipPreviousAsync()) ([bool]) }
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
              $needArt = $false
            }
          }
        } catch { Log ('thumb: ' + $_) }
      }
      $o = [ordered]@{ title = [string]$p.Title; artist = [string]$p.Artist; pos = [double]$pos; dur = [double]$tl.EndTime.TotalSeconds; playing = $playing; app = [string]$s.SourceAppUserModelId; key = $key; img = $img; noArt = ($needArt -and $tries -ge 12) }
    } else { $o = [ordered]@{ title = ''; artist = ''; pos = 0; dur = 0; playing = $false; app = ''; key = ''; img = $null; noArt = $false } }
  } catch { Log ('loop: ' + $_) }
  if ($o) { [Console]::Out.WriteLine(($o | ConvertTo-Json -Compress)); [Console]::Out.Flush() }
  Start-Sleep -Milliseconds 700
}
`;

let proc = null, dir = null, last = '', buf = '', art = 0, songKey = null, artKey = null, artFrom = null, lookupTimer = null;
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

/** Portada de respaldo: la busca en iTunes por titulo y artista. */
async function lookup(forKey, title, artist) {
  if (!title || forKey !== songKey || (artKey === forKey)) return;
  try {
    const term = encodeURIComponent(`${String(artist).split(/[,&]/)[0]} ${title}`.trim());
    const r = await fetch(`https://itunes.apple.com/search?term=${term}&entity=song&limit=1`, { signal: AbortSignal.timeout(8000) });
    const j = await r.json();
    const url = j && j.results && j.results[0] && j.results[0].artworkUrl100;
    if (!url || forKey !== songKey || artKey === forKey) return;
    const ir = await fetch(url.replace(/100x100bb/, '300x300bb'), { signal: AbortSignal.timeout(8000) });
    if (!ir.ok) return;
    saveCover(Buffer.from(await ir.arrayBuffer()), 'itunes', forKey);
  } catch {}
}

function onLine(o) {
  cur.title = o.title || ''; cur.artist = o.artist || ''; cur.pos = +o.pos || 0; cur.dur = +o.dur || 0; cur.playing = !!o.playing; cur.app = o.app || '';
  const key = o.key || `${cur.title}|${cur.artist}`;
  if (key !== songKey) {
    songKey = key; artKey = null; artFrom = null;
    try { fs.unlinkSync(path.join(dir, 'bonth-media.png')); } catch {}
    art++;
    clearTimeout(lookupTimer);
    // si Windows no da la portada en unos segundos, se busca en internet
    if (cur.title) { const k = key, t = cur.title, a = cur.artist; lookupTimer = setTimeout(() => lookup(k, t, a), 4000); }
  }
  if (o.img && artFrom !== 'windows') saveCover(Buffer.from(o.img, 'base64'), 'windows', key);
  if (o.noArt && artKey !== key) lookup(key, cur.title, cur.artist);
  writeJson();
}

function start(gameDir) {
  if (process.platform !== 'win32' || !gameDir) return;
  stop();
  dir = gameDir; last = ''; buf = ''; songKey = null; artKey = null;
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
  if (dir) { for (const f of ['bonth-media.json', 'bonth-media-cmd.txt']) { try { fs.unlinkSync(path.join(dir, f)); } catch {} } }
  dir = null;
}

module.exports = { start, stop };
