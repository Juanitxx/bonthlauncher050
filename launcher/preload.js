const { contextBridge, ipcRenderer } = require('electron');
const names = ['load', 'thumbs', 'save', 'accounts', 'restore', 'addAccount', 'switchAccount', 'removeAccount', 'play', 'search', 'install', 'mods', 'toggleMod', 'removeMod', 'addMods',
  'optifine', 'optifineWeb', 'openMods', 'openExternal', 'project', 'wardrobe', 'emotes', 'cloudStatus', 'news', 'skin', 'versionArt', 'openLogs', 'claim', 'grants', 'codesList', 'codesSave', 'codesDelete', 'autostart'];
const api = Object.fromEntries(names.map(n => [n, (...a) => ipcRenderer.invoke(n, ...a)]));
const events = ['log', 'progress', 'game-ready', 'game-closed', 'crash', 'settings', 'accounts', 'maximized', 'update'];
api.on = (channel, fn) => { if (events.includes(channel)) ipcRenderer.on(channel, (_e, d) => fn(d)); };
api.installUpdate = () => ipcRenderer.send('installUpdate');
api.win = action => ipcRenderer.send('win', action);
contextBridge.exposeInMainWorld('api', api);
