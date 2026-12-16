// Reproductor de musica del mod: lee de Windows lo que suena (Spotify, navegador, etc.) y lo deja en la carpeta del juego.
// Un solo PowerShell que se queda abierto mientras juegas: cada segundo escribe una linea JSON con la cancion, y si
// el mod pide algo (bonth-media-cmd.txt: play / next / prev) se lo pasa a Windows. Solo Windows 10/11.
const { spawn } = require('child_process');
const fs = require('fs');
const path = require('path');
const os = require('os');

const SCRIPT = String.raw`
param([string]$dir)
$ErrorActionPreference = 'SilentlyContinue'
Add-Type -AssemblyName System.Runtime.WindowsRuntime
Add-Type -AssemblyName System.Drawing
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation` + '`' + String.raw`1' })[0]
function Await($op, [Type]$t) { $task = $asTask.MakeGenericMethod($t).Invoke($null, @($op)); $null = $task.Wait(4000); $task.Result }
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
$cmdFile = Join-Path $dir 'bonth-media-cmd.txt'
$png = Join-Path $dir 'bonth-media.png'
$lastKey = ''; $art = 0; $needArt = $false; $tries = 0
while ($true) {
  try {
    $s = $mgr.GetCurrentSession()
    if (Test-Path $cmdFile) {
      $c = (Get-Content $cmdFile -Raw).Trim().Split(' ')[0]
      Remove-Item $cmdFile -Force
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
      # la portada a veces llega unos segundos despues que el titulo (Spotify): se reintenta hasta tenerla
      if ($needArt -and $tries -lt 20) {
        $tries++
        $ok = $false
        try {
          if ($p.Thumbnail) {
            $st = Await ($p.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
            if ($st -and $st.Size -gt 0) {
              $ns = [System.IO.WindowsRuntimeStreamExtensions]::AsStreamForRead($st)
              $ms = New-Object System.IO.MemoryStream
              $ns.CopyTo($ms); $ns.Dispose(); $ms.Position = 0
              $img = [System.Drawing.Image]::FromStream($ms)
              $size = [Math]::Min($img.Width, $img.Height)
              $bmp = New-Object System.Drawing.Bitmap 128, 128, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
              $g = [System.Drawing.Graphics]::FromImage($bmp)
              $g.InterpolationMode = 'HighQualityBicubic'
              $src = New-Object System.Drawing.Rectangle ([int](($img.Width - $size) / 2)), ([int](($img.Height - $size) / 2)), $size, $size
              $g.DrawImage($img, (New-Object System.Drawing.Rectangle 0, 0, 128, 128), $src, [System.Drawing.GraphicsUnit]::Pixel)
              $g.Dispose()
              $tmp = $png + '.tmp'
              $bmp.Save($tmp, [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose(); $img.Dispose(); $ms.Dispose()
              Move-Item -Force $tmp $png
              $ok = $true
            }
          }
        } catch { }
        if ($ok) { $needArt = $false; $art++ }
        elseif ($tries -ge 20) { $needArt = $false; Remove-Item $png -Force; $art++ }
      }
      $o = [ordered]@{ title = [string]$p.Title; artist = [string]$p.Artist; pos = [double]$pos; dur = [double]$tl.EndTime.TotalSeconds; playing = $playing; app = [string]$s.SourceAppUserModelId; art = $art }
    } else { $o = [ordered]@{ title = ''; artist = ''; pos = 0; dur = 0; playing = $false; app = ''; art = $art } }
    [Console]::Out.WriteLine(($o | ConvertTo-Json -Compress))
    [Console]::Out.Flush()
  } catch { }
  Start-Sleep -Milliseconds 700
}
`;

let proc = null, dir = null, last = '', buf = '';

function write(o) {
  if (!dir) return;
  const key = JSON.stringify([o.title, o.artist, Math.round(o.pos), o.dur, o.playing, o.art]);
  if (key === last) return;
  last = key;
  try { fs.writeFileSync(path.join(dir, 'bonth-media.json'), JSON.stringify({ ...o, at: Date.now() })); } catch {}
}

function start(gameDir) {
  if (process.platform !== 'win32' || !gameDir) return;
  stop();
  dir = gameDir; last = ''; buf = '';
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
        try { write(JSON.parse(line)); } catch {}
      }
    });
    proc.on('exit', () => { proc = null; });
  } catch { proc = null; }
}

function stop() {
  if (proc) { try { proc.kill(); } catch {} proc = null; }
  if (dir) { for (const f of ['bonth-media.json', 'bonth-media-cmd.txt']) { try { fs.unlinkSync(path.join(dir, f)); } catch {} } }
  dir = null;
}

module.exports = { start, stop };
