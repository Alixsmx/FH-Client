const { contextBridge, ipcRenderer, webUtils } = require('electron');
contextBridge.exposeInMainWorld('fh', {
  api: (co, ...a) => ipcRenderer.invoke('api', co, ...a),
  na: (k, f) => { if (['akt', 'postep', 'blad', 'log', 'gra', 'cisza', 'serwery', 'klipy'].includes(k)) ipcRenderer.on(k, (_, d) => f(d)); },
  sciezka: plik => webUtils.getPathForFile(plik),
});
