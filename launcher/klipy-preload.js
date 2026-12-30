const { contextBridge, ipcRenderer } = require('electron');
contextBridge.exposeInMainWorld('fhk', { na: f => ipcRenderer.on('klip', (_, d) => f(d)), powiedz: (co, d) => ipcRenderer.send('klip', co, d) });
