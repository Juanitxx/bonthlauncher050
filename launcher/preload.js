const { contextBridge, ipcRenderer } = require('electron');
const names = ['load', 'save', 'accounts', 'restore', 'addAccount', 'switchAccount', 'removeAccount', 'play', 'search', 'install', 'mods', 'toggleMod', 'removeMod', 'addMods',
  'optifine', 'optifineWeb', 'openMods', 'openExternal', 'wardrobe', 'emotes', 'importEmote', 'removeOwn', 'openCosFolder', 'upload', 'friends', 'cloudStatus', 'addFriend', 'removeFriend', 'news', 'pickNewsImage', 'addNews', 'removeNews', 'skin', 'versionArt', 'openLogs'];
const api = Object.fromEntries(names.map(n => [n, (...a) => ipcRenderer.invoke(n, ...a)]));
const events = ['log', 'progress', 'game-ready', 'game-closed', 'friends', 'accounts', 'maximized'];
api.on = (channel, fn) => { if (events.includes(channel)) ipcRenderer.on(channel, (_e, d) => fn(d)); };
api.win = action => ipcRenderer.send('win', action);
contextBridge.exposeInMainWorld('api', api);
