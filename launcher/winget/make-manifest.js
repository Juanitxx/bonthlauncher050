// Arma los 3 archivos de winget (Bonth.BonthClient) con la version y el SHA256 del instalador recien compilado.
// Uso (lo hace GitHub Actions): node winget/make-manifest.js  -> deja la carpeta dist/winget/<version>/
'use strict';
const fs = require('fs'), path = require('path'), crypto = require('crypto');
const pkg = require('../package.json');
const v = pkg.version, id = 'Bonth.BonthClient';
const exe = path.join(__dirname, '..', 'dist', 'BonthClientSetup.exe');
if (!fs.existsSync(exe)) { console.log('No hay dist/BonthClientSetup.exe'); process.exit(0); }
const sha = crypto.createHash('sha256').update(fs.readFileSync(exe)).digest('hex').toUpperCase();
const url = `https://github.com/Juanitxx/bonthlauncher050/releases/download/v${v}/BonthClientSetup.exe`;
const out = path.join(__dirname, '..', 'dist', 'winget', v);
fs.mkdirSync(out, { recursive: true });
const head = kind => `# yaml-language-server: $schema=https://aka.ms/winget-manifest.${kind}.1.10.0.schema.json\n`;
fs.writeFileSync(path.join(out, `${id}.yaml`), head('version') + `PackageIdentifier: ${id}
PackageVersion: ${v}
DefaultLocale: en-US
ManifestType: version
ManifestVersion: 1.10.0
`);
fs.writeFileSync(path.join(out, `${id}.installer.yaml`), head('installer') + `PackageIdentifier: ${id}
PackageVersion: ${v}
InstallerType: nullsoft
Scope: user
InstallModes:
  - interactive
  - silent
UpgradeBehavior: install
Installers:
  - Architecture: x64
    InstallerUrl: ${url}
    InstallerSha256: ${sha}
ManifestType: installer
ManifestVersion: 1.10.0
`);
fs.writeFileSync(path.join(out, `${id}.locale.en-US.yaml`), head('defaultLocale') + `PackageIdentifier: ${id}
PackageVersion: ${v}
PackageLocale: en-US
Publisher: Bonth
PublisherUrl: https://github.com/Juanitxx/bonthlauncher050
PrivacyUrl: https://github.com/Juanitxx/bonthlauncher050/blob/main/PRIVACIDAD.md
PackageName: Bonth Client
PackageUrl: https://github.com/Juanitxx/bonthlauncher050
License: Freeware
ShortDescription: Launcher for Minecraft Java Edition with HUD mods, cosmetics, emotes and friends.
Description: Bonth Client is a free launcher for Minecraft Java Edition (requires a genuine Microsoft account). It installs Fabric and the Bonth mod with a custom menu, HUD mods, visual-only cosmetics, emotes, a friends list and chat. Not affiliated with Mojang or Microsoft.
Tags:
  - minecraft
  - launcher
  - fabric
  - mods
ManifestType: defaultLocale
ManifestVersion: 1.10.0
`);
console.log('winget listo en ' + out + '\nSHA256 ' + sha);
