const { app, BrowserWindow, ipcMain, shell, dialog, nativeImage } = require('electron');
const { autoUpdater } = require('electron-updater');
const { execFile, spawn } = require('child_process');
const fs = require('fs'), os = require('os'), path = require('path');
const { rdzen } = require('./rdzen');

app.setName('FH Client'); app.setAppUserModelId('app.fhclient.launcher');
if (!app.requestSingleInstanceLock()) app.quit();

const WIN = process.platform === 'win32', TEST = process.env.FH_TEST;
const minecraft = TEST ? path.join(TEST, '.minecraft') : WIN ? path.join(process.env.APPDATA, '.minecraft') : path.join(os.homedir(), '.minecraft');
const mody = app.isPackaged ? path.join(process.resourcesPath, 'mod') : path.join(__dirname, 'mod');
let okno, R;
const doOkna = (k, d) => okno && !okno.isDestroyed() && okno.webContents.send(k, d);

function pokazOkno() {
  okno = new BrowserWindow({
    width: 1320, height: 840, minWidth: 1000, minHeight: 660, backgroundColor: '#0e0e10', show: false, title: 'FH Client', icon: path.join(__dirname, 'ui', 'ikona.png'),
    titleBarStyle: 'hidden', titleBarOverlay: { color: '#00000000', symbolColor: '#ffffff', height: 64 },
    webPreferences: { preload: path.join(__dirname, 'preload.js'), sandbox: true, contextIsolation: true, spellcheck: false },
  });
  okno.once('ready-to-show', () => okno.show());
  okno.webContents.setWindowOpenHandler(({ url }) => { if (url.startsWith('https://')) shell.openExternal(url); return { action: 'deny' }; });
  okno.webContents.on('will-navigate', e => e.preventDefault());
  okno.loadFile(path.join(__dirname, 'ui', 'index.html'));
}

// ── Aktualizacja: przy każdym starcie sprawdza, pobiera, instaluje i sam się włącza ponownie ──
let akt = { stan: 'sprawdzam' };
const powiedz = a => { akt = a; doOkna('akt', a); };
function aktualizuj() {
  if (!app.isPackaged || TEST) return powiedz({ stan: 'gotowy' });
  autoUpdater.logger = null;
  let pobiera = false; const stop = setTimeout(() => { if (!pobiera) powiedz({ stan: 'gotowy' }); }, 8000); // bez internetu nie blokujemy startu
  const dalej = () => { clearTimeout(stop); powiedz({ stan: 'gotowy' }); };
  autoUpdater.on('update-available', i => { pobiera = true; clearTimeout(stop); powiedz({ stan: 'pobieram', wersja: i.version, ile: 0 }); });
  autoUpdater.on('download-progress', p => powiedz({ stan: 'pobieram', wersja: akt.wersja, ile: p.percent / 100 }));
  autoUpdater.on('update-downloaded', i => { powiedz({ stan: 'instaluje', wersja: i.version, ile: 1 }); setTimeout(() => autoUpdater.quitAndInstall(true, true), 900); });
  autoUpdater.on('update-not-available', dalej); autoUpdater.on('error', dalej);
  autoUpdater.checkForUpdates().catch(dalej);
}

// ── Oficjalny launcher ──
const dziala = () => new Promise(ok => WIN ? execFile('tasklist', ['/FO', 'CSV', '/NH'], { windowsHide: true, maxBuffer: 1 << 22 }, (e, o) => ok(/"(MinecraftLauncher|Minecraft)\.exe"/i.test(o ?? ''))) : ok(false));
const zamknij = () => new Promise(ok => execFile('taskkill', ['/IM', 'MinecraftLauncher.exe', '/IM', 'Minecraft.exe', '/F'], { windowsHide: true }, () => setTimeout(ok, 1200)));
async function otworz() {
  if (!WIN) return;
  const l = [path.join(process.env['ProgramFiles(x86)'] ?? 'C:\\Program Files (x86)', 'Minecraft Launcher', 'MinecraftLauncher.exe'), 'C:\\XboxGames\\Minecraft Launcher\\Content\\Minecraft.exe'].find(f => fs.existsSync(f));
  const p = l ? spawn(l, [], { detached: true, stdio: 'ignore', cwd: path.dirname(l) }) : spawn('explorer.exe', ['shell:AppsFolder\\Microsoft.4297127D64EC6_8wekyb3d8bbwe!Minecraft'], { detached: true, stdio: 'ignore' });
  p.on('error', () => doOkna('blad', 'Nie udało się otworzyć launchera Minecrafta. Otwórz go ręcznie, profil FH Client już tam jest.')); p.unref();
}

const API = {
  start: () => ({ wersja: app.getVersion(), akt, ram: Math.floor(os.totalmem() / 2 ** 20), profile: R.profile() }),
  wersje: () => R.wersje(), profile: () => R.profile(), utworz: d => R.utworz(d), usun: id => R.usun(id),
  zmien: (id, z) => { const d = {}; if (typeof z.nazwa === 'string' && z.nazwa.trim()) d.nazwa = z.nazwa.trim().slice(0, 40); if (Number.isInteger(z.ram)) d.ram = Math.min(Math.max(z.ram, 1024), 32768); if (/^[a-z]{2,12}$/.test(z.scena ?? '')) d.scena = z.scena; return R.zmien(id, d); },
  szukaj: d => R.szukaj(d), instaluj: (id, p, t) => R.instaluj(id, p, t), zawartosc: id => R.zawartosc(id), przelacz: (...a) => R.przelacz(...a), wyrzuc: (...a) => R.wyrzuc(...a),
  wrzuc: (id, pliki, typ) => R.wrzuc(id, pliki, typ), aktualizuj: id => R.aktualizuj(id), menu: mc => !!R.modDla(mc),
  folder: id => shell.openPath(R.folder(id)),
  wybierz: async (id, typ) => { const r = await dialog.showOpenDialog(okno, { properties: ['openFile', 'multiSelections'], filters: [{ name: 'Mody i paczki', extensions: typ === 'mod' ? ['jar'] : ['zip'] }] }); return r.canceled ? 0 : R.wrzuc(id, r.filePaths, typ); },
  graj: async (id, sila) => {
    if (await dziala()) { if (!sila) return { otwarty: true }; await zamknij(); }
    const w = await R.przygotuj(id); await otworz(); return w;
  },
  hud: id => R.hud(id), hudZapisz: (id, h) => R.zapiszHud(id, h),
  nowosci: () => { const [, v, t] = /^## ([\d.]+)\n+([\s\S]*?)(?=\n## |\nPobierz |$)/m.exec(fs.readFileSync(app.isPackaged ? path.join(process.resourcesPath, 'CHANGELOG.md') : path.join(__dirname, '..', 'CHANGELOG.md'), 'utf8').replace(/\r/g, '')) ?? []; return { wersja: v, lista: [...(t ?? '').matchAll(/^- (.+)/gm)].map(m => m[1]) }; },
  konto: () => R.konto(), skin: n => R.skin(n), duplikuj: id => R.duplikuj(id),
  zrzuty: async id => { const l = []; for (const f of R.zrzuty(id)) { const i = nativeImage.createFromPath(f); if (!i.isEmpty()) l.push({ nazwa: path.basename(f), obraz: 'data:image/jpeg;base64,' + i.resize({ width: 420 }).toJPEG(80).toString('base64') }); } return l; },
  zrzut: (id, n) => { const f = R.zrzuty(id).find(f => path.basename(f) === n); if (f) shell.openPath(f); },
  strona: () => shell.openExternal('https://www.minecraft.net/pl-pl/download'),
};
ipcMain.handle('api', async (e, co, ...a) => {
  if (e.senderFrame !== okno.webContents.mainFrame || !Object.hasOwn(API, co)) return { blad: 'Niedozwolone' };
  try { return { ok: await API[co](...a) }; } catch (e) { return { blad: e.name === 'TimeoutError' || e.message === 'fetch failed' ? 'Brak połączenia z internetem' : e.message }; }
});

app.on('second-instance', () => { if (okno) { if (okno.isMinimized()) okno.restore(); okno.focus(); } });
app.on('window-all-closed', () => app.quit());
app.whenReady().then(() => {
  R = rdzen({ dom: TEST ?? app.getPath('userData'), minecraft, mody, wersja: app.getVersion(), postep: p => doOkna('postep', p) });
  pokazOkno(); aktualizuj();
});
