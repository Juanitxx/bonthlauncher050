const { contextBridge, ipcRenderer, webUtils } = require('electron');
const names = ['load', 'thumbs', 'save', 'accounts', 'restore', 'addAccount', 'switchAccount', 'removeAccount', 'play', 'search', 'install', 'mods', 'toggleMod', 'removeMod', 'addMods',
  'optifine', 'optifineWeb', 'openMods', 'openExternal', 'project', 'wardrobe', 'emotes', 'itemTextures', 'cloudStatus', 'news', 'onlineCount', 'skin', 'versionArt', 'openLogs', 'claim', 'grants', 'codesList', 'adminUsers', 'store', 'shop', 'buy', 'gift', 'autostart', 'launcherLogs', 'gameLogs', 'uploadLogs', 'restartApp', 'checkUpdate', 'sysInfo', 'discordApply', 'instContent', 'instToggle', 'instRemove', 'instOpen', 'instAdd', 'instWorlds', 'instDatapacks', 'instServers', 'instServersSave', 'instServersImport', 'pingServer', 'instGallery', 'skinProfile', 'skinApply', 'skinReset', 'capeSet', 'skinOfUser', 'skinPick', 'defaultSkins', 'social', 'plusFree', 'webApprove', 'webLoginPending', 'modpacks', 'modpackCreate', 'modpackRename', 'modpackRemove', 'modpackOpen', 'modpackExport', 'modpackImport', 'modpackPending'];
const api = Object.fromEntries(names.map(n => [n, (...a) => ipcRenderer.invoke(n, ...a)]));
const events = ['log', 'progress', 'game-ready', 'game-closed', 'crash', 'settings', 'accounts', 'maximized', 'update', 'grants', 'webLogin', 'modpackFile'];
api.on = (channel, fn) => { if (events.includes(channel)) ipcRenderer.on(channel, (_e, d) => fn(d)); };
api.installUpdate = () => ipcRenderer.send('installUpdate');
api.win = action => ipcRenderer.send('win', action);
// ruta de un archivo arrastrado a la ventana (para importar modpacks .bnt)
api.pathOf = file => { try { return webUtils ? webUtils.getPathForFile(file) : file.path; } catch { return file && file.path; } };
contextBridge.exposeInMainWorld('api', api);
