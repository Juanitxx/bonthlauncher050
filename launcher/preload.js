const { contextBridge, ipcRenderer } = require('electron');
const names = ['load', 'thumbs', 'save', 'accounts', 'restore', 'addAccount', 'switchAccount', 'removeAccount', 'play', 'search', 'install', 'mods', 'toggleMod', 'removeMod', 'addMods',
  'optifine', 'optifineWeb', 'openMods', 'openExternal', 'project', 'wardrobe', 'emotes', 'cloudStatus', 'news', 'onlineCount', 'skin', 'versionArt', 'openLogs', 'claim', 'grants', 'codesList', 'adminUsers', 'store', 'shop', 'buy', 'gift', 'autostart', 'launcherLogs', 'gameLogs', 'uploadLogs', 'restartApp', 'checkUpdate', 'sysInfo', 'discordApply', 'instContent', 'instToggle', 'instRemove', 'instOpen', 'instAdd', 'instWorlds', 'instDatapacks', 'instServers', 'instServersSave', 'instServersImport', 'pingServer', 'instGallery', 'skinProfile', 'skinApply', 'skinReset', 'capeSet', 'skinOfUser', 'skinPick', 'defaultSkins', 'social', 'plusFree', 'webApprove', 'webLoginPending'];
const api = Object.fromEntries(names.map(n => [n, (...a) => ipcRenderer.invoke(n, ...a)]));
const events = ['log', 'progress', 'game-ready', 'game-closed', 'crash', 'settings', 'accounts', 'maximized', 'update', 'grants', 'webLogin'];
api.on = (channel, fn) => { if (events.includes(channel)) ipcRenderer.on(channel, (_e, d) => fn(d)); };
api.installUpdate = () => ipcRenderer.send('installUpdate');
api.win = action => ipcRenderer.send('win', action);
contextBridge.exposeInMainWorld('api', api);
