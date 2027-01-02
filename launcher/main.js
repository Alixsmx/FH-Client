const { app, BrowserWindow, ipcMain, shell, dialog, nativeImage, safeStorage, Notification } = require('electron'), { przenosiny, korzenieWindows } = require('./przenies');
const { autoUpdater } = require('electron-updater');
const { execFile, spawn } = require('child_process');
const fs = require('fs'), os = require('os'), path = require('path');
const { rdzen, TEST: TEST_FPS } = require('./rdzen'), { silnik } = require('./gra'), { konto } = require('./konto'), { serwery } = require('./serwer'), { skiny } = require('./skiny'), { discord, numer } = require('./discord'), { nazwy } = require('./nazwy'), { domyslnyRam } = require('./java'), { klipy } = require('./klipy'), { oczyscLog, zglos } = require('./zgloszenie');

app.setName('FH Client'); app.setAppUserModelId('app.fhclient.launcher');
if (!app.requestSingleInstanceLock()) app.quit();

const WIN = process.platform === 'win32', TEST = process.env.FH_TEST;
const minecraft = TEST ? path.join(TEST, '.minecraft') : WIN ? path.join(process.env.APPDATA, '.minecraft') : path.join(os.homedir(), '.minecraft');
const mody = app.isPackaged ? path.join(process.resourcesPath, 'mod') : path.join(__dirname, 'mod');
const wolnyProfil = id => { R.profil(id); if (gra) throw new Error('Najpierw wyjdź z gry, bo przy zamykaniu nadpisałaby ustawienia'); };
let PRZ, DEV, okno, R, S, K, Z, SK, KL, karta = '', gra = null, sledzenie = null, nvidia = false, wbudowana = false, ostatnia = null; const N = nazwy();
const doOkna = (k, d) => okno && !okno.isDestroyed() && okno.webContents.send(k, d);

/** Po zamknięciu okna launcher zostaje w tle tylko wtedy, gdy nagrywa klipy z działającej gry. */
const nagrywa = () => !!KL && KL.daj().wl && KL.gra();

function pokazOkno() {
  okno = new BrowserWindow({
    width: 1380, height: 860, minWidth: 1080, minHeight: 680, backgroundColor: '#0e0e10', show: false, title: 'FH Client', icon: path.join(__dirname, 'ui', 'ikona.png'),
    titleBarStyle: 'hidden', titleBarOverlay: { color: '#00000000', symbolColor: '#ffffff', height: 56 },
    webPreferences: { preload: path.join(__dirname, 'preload.js'), sandbox: true, contextIsolation: true, spellcheck: false },
  });
  okno.on('closed', () => { okno = null; if (!nagrywa()) app.quit(); });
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

// ── Status na Discordzie ──
const DISCORD_ID = process.env.FH_DISCORD_ID ?? numer(require('./klient.json').status), DC = discord({ na: t => doOkna('blad', t) });
const wersjaGry = id => R.profile().find(p => p.id === id)?.mc;
const javaDziala = () => new Promise(ok => execFile('tasklist', ['/FI', 'IMAGENAME eq javaw.exe', '/FO', 'CSV', '/NH'], { windowsHide: true }, (e, o) => ok(!!e || /javaw\.exe/i.test(o))));

// Gra włączona z oficjalnego launchera też dostaje pierwszeństwo przed resztą programów. Szukamy tylko Javy z folderem tego profilu.
const pierwszenstwo = id => WIN && /^[0-9a-f]+$/.test(id) && execFile('powershell', ['-NoProfile', '-NonInteractive', '-Command', `(Get-CimInstance Win32_Process -Filter "Name='javaw.exe'" | Where-Object { $_.CommandLine -like '*${id}*' }).ProcessId`], { windowsHide: true }, (e, o) => { for (const p of (o ?? '').match(/\d+/g) ?? []) try { os.setPriority(+p, os.constants.priority.PRIORITY_ABOVE_NORMAL); } catch {} });

// ── Oficjalny launcher ──
const dziala = () => new Promise(ok => WIN ? execFile('tasklist', ['/FO', 'CSV', '/NH'], { windowsHide: true, maxBuffer: 1 << 22 }, (e, o) => ok(/"(MinecraftLauncher|Minecraft)\.exe"/i.test(o ?? ''))) : ok(false));
const zamknij = () => new Promise(ok => execFile('taskkill', ['/IM', 'MinecraftLauncher.exe', '/IM', 'Minecraft.exe', '/F'], { windowsHide: true }, () => setTimeout(ok, 1200)));
async function otworz() {
  if (!WIN) return;
  const l = [path.join(process.env['ProgramFiles(x86)'] ?? 'C:\\Program Files (x86)', 'Minecraft Launcher', 'MinecraftLauncher.exe'), 'C:\\XboxGames\\Minecraft Launcher\\Content\\Minecraft.exe'].find(f => fs.existsSync(f));
  const p = l ? spawn(l, [], { detached: true, stdio: 'ignore', cwd: path.dirname(l) }) : spawn('explorer.exe', ['shell:AppsFolder\\Microsoft.4297127D64EC6_8wekyb3d8bbwe!Minecraft'], { detached: true, stdio: 'ignore' });
  p.on('error', () => doOkna('blad', 'Nie udało się otworzyć launchera Minecrafta. Otwórz go ręcznie, profil FH Client już tam jest.')); p.unref();
}

// ── Gra: z kontem w FH Client uruchamia ją nasz silnik, bez innego launchera ──
const doKonsoli = (skad, t) => { if (skad === 'gra') DC.log(t); doOkna('log', { skad, t }); };
function sledzLog(id) { // gdy grę uruchamia oficjalny launcher, konsola czyta jej plik z logiem
  clearInterval(sledzenie); const f = path.join(R.folder(id), 'logs', 'latest.log'), od = Date.now(); let poz = 0, reszta = '', tik = 0; DC.stop();
  sledzenie = setInterval(() => { if (WIN && ++tik % 20 === 0) javaDziala().then(j => { if (!j) { DC.stop(); doOkna('cisza', false); } }); try { const s = fs.statSync(f); if (s.mtimeMs < od) return; if (s.size < poz) poz = 0; if (s.size === poz) return; const d = fs.openSync(f, 'r'), b = Buffer.alloc(Math.min(s.size - poz, 1 << 20)); fs.readSync(d, b, 0, b.length, poz); fs.closeSync(d); poz += b.length; const l = (reszta + b.toString('utf8')).split(/\r?\n/); reszta = l.pop(); for (const t of l) { doKonsoli('gra', t); if (/Setting user: /.test(t)) { DC.start(wersjaGry(id)); tik = 0; doOkna('cisza', true); pierwszenstwo(id); } else if (/\]: Stopping!$/.test(t)) { DC.stop(); doOkna('cisza', false); setTimeout(() => powrot(id), 2500); } } } catch {} }, 1000);
}
// Po pobraniu modów serwera gra zamyka się i wraca od razu na ten serwer.
function powrot(id) { const n = R.wraca(id); if (!n) return; if (okno && !okno.isDestroyed()) okno.show(); if (K.gotowe()) return void graj(id).catch(e => doOkna('blad', e.message)); otworz(); sledzLog(id); doOkna('blad', `Kliknij Graj w launcherze Minecrafta, a wejdziesz na ${n}`); }
/** Ban na FH Client daje właściciel przez bota na Discordzie. Bez internetu gra działa normalnie. */
async function ban(uuid) {
  for (const u of ['https://fhclient.netlify.app/kody']) try { const r = await fetch(`${u}?uuid=${uuid.replaceAll('-', '')}`, { signal: AbortSignal.timeout(5000) }); if (r.ok) return (await r.json()).ban; } catch {}
  return null;
}
async function graj(id, { serwer, sila } = {}) {
  if (gra) throw new Error('Gra jest już włączona'); ostatnia = id; KL.dlaGry(R.folder(id));
  if (!K.gotowe()) { if (await dziala()) { if (!sila) return { otwarty: true }; await zamknij(); } const w = await R.przygotuj(id); await otworz(); sledzLog(id); return { ...w, launcher: true }; }
  const k = await K.aktualne(); if (!k) throw new Error('ZALOGUJ'); const b = await ban(k.id); if (b) throw new Error(`Masz bana na FH Client: ${b}. Odwołasz się w tickecie na naszym Discordzie.`); if (gra) throw new Error('Gra jest już włączona'); gra = { id }; doOkna('gra', { stan: 'przygotowuje', id }); const od = Date.now();
  try {
    const p = await R.przedStartem(id); gra.p = await S.uruchom({ mc: p.mc, loader: p.loader ?? null, platforma: p.platforma ?? 'fabric', folder: R.folder(id), ram: p.ram, konto: k, serwer, na: (co, x) => { if (co === 'log') return doKonsoli('gra', x); gra = null; DC.stop(); doOkna('gra', { stan: 'koniec', id, kod: x, czas: Date.now() - od }); if (okno && !okno.isDestroyed()) okno.show(); if (!x) powrot(id); } });
    doOkna('postep', null); doOkna('gra', { stan: 'dziala', id }); if (gra) { clearInterval(sledzenie); DC.start(p.mc); } return { menu: p.menu, uwagi: p.uwagi };
  } catch (e) { gra = null; doOkna('gra', { stan: 'koniec', id, kod: null }); throw e; }
}

const API = {
  zaloguj: async () => { const k = await K.zaloguj(); if (okno) { okno.show(); okno.focus(); } return k; }, przerwij: () => K.przerwij(), wyloguj: () => K.wyloguj(),
  ukryj: () => okno.minimize(), zabij: () => gra?.p?.kill(), turbo: (id, wl) => R.turbo(id, wl),
  skiny: () => SK.lista(), skinPlik: async () => { const r = await dialog.showOpenDialog(okno, { properties: ['openFile'], filters: [{ name: 'Skin', extensions: ['png'] }] }); return r.canceled ? null : SK.dodaj(fs.readFileSync(r.filePaths[0]), path.basename(r.filePaths[0], '.png')); },
  skinNick: async n => { const s = await R.skin(n); if (!s?.obraz) throw new Error('Ten gracz nie ma własnego skina'); return SK.dodaj(Buffer.from(s.obraz.split(',')[1], 'base64'), s.nazwa, s.smukly); }, skinZmien: (id, z) => SK.zmien(id, z), skinUsun: id => SK.usun(id),
  tlo: () => Object.fromEntries(fs.readdirSync(path.join(__dirname, 'ui', 'tlo')).filter(n => n.endsWith('.png')).map(n => [n.slice(0, -4), 'data:image/png;base64,' + fs.readFileSync(path.join(__dirname, 'ui', 'tlo', n)).toString('base64')])),
  zdjecie: o => { if (!/^data:image\/png;base64,[\w+/=]+$/.test(o ?? '') || o.length > 3e7) throw new Error('To nie jest obrazek'); const d = app.getPath('downloads'); let n = 'FH tapeta.png'; for (let i = 2; fs.existsSync(path.join(d, n)); i++) n = `FH tapeta ${i}.png`; fs.writeFileSync(path.join(d, n), Buffer.from(o.split(',')[1], 'base64')); shell.showItemInFolder(path.join(d, n)); return n; },
  /** Kolor z launchera trafia do ustawień FH we wszystkich profilach. Biały to numer 0, tęcza 0x2000000, a dowolny inny zapisujemy jako RGB. */
  kolorGry: k => { const o = k === 'tecza' ? { kolor: 0x2000000 } : /^#[0-9a-f]{6}$/.test(k ?? '') ? { kolor: k === '#ffffff' ? 0 : 0x1000000 | parseInt(k.slice(1), 16) } : null; if (!o) throw new Error('Zły kolor'); for (const p of R.profile()) if (p.fabric) R.zapiszHud(p.id, {}, o); return R.profile().length; },
  skinZaloz: async id => { const s = SK.wez(id); await K.skin(s.png, s.smukly); R.zapomnij(); },
  serwery: () => Z.lista(), serwerUtworz: d => Z.utworz(d), serwerStart: id => Z.start(id), serwerStop: id => Z.stop(id), serwerPolecenie: (id, t) => Z.polecenie(id, t), serwerZmien: (id, z) => Z.zmien(id, z), serwerUsun: id => Z.usun(id), serwerFolder: id => shell.openPath(Z.folder(id)),
  serwerOpcje: id => Z.opcje(id), serwerZapisz: (id, z) => Z.zapiszOpcje(id, z), serwerGracze: id => Z.gracze(id), serwerGracz: (id, co, n, wl) => Z.gracz(id, co, String(n).trim(), wl), serwerAutomat: (id, z) => Z.automat(id, z), serwerZasada: (id, k, v) => Z.zasada(id, k, v), serwerKopie: id => Z.kopie(id), serwerKopia: id => Z.zrobKopie(id), serwerPrzywroc: (id, n) => Z.przywrocKopie(id, n), serwerUsunKopie: (id, n) => Z.usunKopie(id, n), serwerNowySwiat: (id, z, t) => Z.nowySwiat(id, z, t), serwerSprawdz: id => Z.sprawdz(id),
  serwerSwiat: async id => { const d = R.profile().map(p => path.join(R.folder(p.id), 'saves')).find(f => fs.existsSync(f)), r = await dialog.showOpenDialog(okno, { title: 'Wybierz folder świata', defaultPath: d, properties: ['openDirectory'] }); if (r.canceled) return false; await Z.wczytajSwiat(id, r.filePaths[0]); return true; },
  serwerIkona: async (id, usun) => { if (usun) { Z.zmienIkone(id, null); return null; } const r = await dialog.showOpenDialog(okno, { properties: ['openFile'], filters: [{ name: 'Obrazek', extensions: ['png', 'jpg', 'jpeg'] }] }); if (r.canceled) return Z.ikona(id); const i = nativeImage.createFromPath(r.filePaths[0]), { width: w, height: h } = i.getSize(), b = Math.min(w, h); if (!b) throw new Error('Nie da się odczytać tego obrazka'); Z.zmienIkone(id, i.crop({ x: Math.floor((w - b) / 2), y: Math.floor((h - b) / 2), width: b, height: b }).resize({ width: 64, height: 64, quality: 'best' }).toPNG()); return Z.ikona(id); }, serwerIkonaDaj: id => Z.ikona(id),
  platformy: (mc, serwer) => S.platformy.dostepne(mc, serwer), projekt: (p, t, id) => R.opisProjektu(p, t, id), serwerMody: (id, l) => Z.dodajMody(id, l), serwerMod: (id, p) => Z.dodajMod(id, p), serwerModUsun: (id, p) => Z.usunMod(id, p), serwerNazwa: (id, n) => Z.zmienNazwe(id, n),
  serwerModPlik: async id => { const r = await dialog.showOpenDialog(okno, { properties: ['openFile', 'multiSelections'], filters: [{ name: 'Mody i pluginy', extensions: ['jar'] }] }); return r.canceled ? 0 : Z.wrzucMody(id, r.filePaths); }, serwerWrzuc: (id, l) => Z.wrzucMody(id, l),
  wejscie: async n => { const r = Z.lista().some(s => s.id === n) ? Z.rekord(n) : await N.znajdz(n), p = R.planWejscia(r), [mc, pl] = String(r.mc).split('+'); return { ...r, profil: p.profil?.nazwa ?? null, pobrac: p.pobrac.map(m => m.nazwa), reczne: p.reczne.map(m => m.nazwa), mc, platforma: pl ?? null, menu: !pl && !!R.modDla(mc) }; },
  wejdz: async n => { const p = await R.wejdz(Z.lista().some(s => s.id === n) ? Z.rekord(n) : await N.znajdz(n)); doOkna('postep', null); return p.id; }, napraw: async log => { if (!ostatnia) throw new Error('Najpierw włącz grę'); try { return await R.napraw(ostatnia, String(log).slice(0, 60000)); } catch (e) { throw /EPERM|EBUSY|EACCES/.test(e.code) ? new Error('Zamknij okno Fabrica z błędem i kliknij jeszcze raz') : e; } }, maks: (id, wl) => R.maks(id, !!wl), skala: (id, n) => R.skala(id, n),
  raport: id => { const f = path.join(R.folder(id), 'crash-reports'); shell.openPath(fs.existsSync(f) ? f : R.folder(id)); },
  discord: wl => { DC.menu(true); DC.ustaw(wl ? DISCORD_ID : ''); },
  przSzukaj: () => PRZ.szukaj(), przWskaz: async () => { const r = await dialog.showOpenDialog(okno, { properties: ['openDirectory'] }); return r.canceled ? null : PRZ.wskaz(r.filePaths[0]); }, przenies: (id, co) => PRZ.przenies(String(id), co),
  ustWyslij: (id, w) => DEV.ustWyslij(PRZ.zapisz(id, w)), ustKod: async (id, kod) => { wolnyProfil(id); return PRZ.wczytaj(id, await DEV.ustPobierz(kod)); }, ustCofnij: id => { wolnyProfil(id); PRZ.cofnij(id); },
  ustPlik: async (id, w) => { const r = await dialog.showSaveDialog(okno, { defaultPath: path.join(app.getPath('downloads'), R.profil(id).nazwa.replace(/[^\p{L}\p{N} _-]/gu, '').trim() + '.fhustawienia'), filters: [{ name: 'Ustawienia FH Client', extensions: ['fhustawienia'] }] }); if (r.canceled) return null; fs.writeFileSync(r.filePath, JSON.stringify(PRZ.zapisz(id, w), null, 1)); shell.showItemInFolder(r.filePath); return path.basename(r.filePath); },
  ustZPliku: async (id, f) => { wolnyProfil(id); if (!f) { const r = await dialog.showOpenDialog(okno, { properties: ['openFile'], filters: [{ name: 'Ustawienia FH Client', extensions: ['fhustawienia'] }] }); if (r.canceled) return null; f = r.filePaths[0]; } if (!/\.fhustawienia$/i.test(f) || fs.statSync(f).size > 2e5) throw new Error('Wybierz plik .fhustawienia'); let u; try { u = JSON.parse(fs.readFileSync(f, 'utf8')); } catch { throw new Error('Ten plik jest uszkodzony'); } return PRZ.wczytaj(id, u); },
  powiadom: (t, x) => { if (TEST || okno.isFocused() || !Notification.isSupported()) return; const n = new Notification({ title: String(t).slice(0, 60), body: String(x).slice(0, 160) }); n.on('click', () => { okno.show(); okno.focus(); }); n.show(); },
  start: () => ({ pytaj: !TEST, logowanie: K.gotowe(), konto: K.publiczne(), nvidia, slaby: wbudowana || os.totalmem() < 9 * 2 ** 30 || os.cpus().length <= 4, wersja: app.getVersion(), akt, test: TEST_FPS, ram: Math.floor(os.totalmem() / 2 ** 20), ramGry: domyslnyRam(Math.floor(os.totalmem() / 2 ** 20)), profile: R.profile() }),
  wersje: () => R.wersje(), profile: () => R.profile(), utworz: d => R.utworz(d), usun: id => R.usun(id),
  zmien: (id, z) => { const d = {}; if (typeof z.nazwa === 'string' && z.nazwa.trim()) d.nazwa = z.nazwa.trim().slice(0, 40); if (Number.isInteger(z.ram)) { d.ram = Math.min(Math.max(z.ram, 1024), 32768); d.ramWybrany = true; } if (/^[a-z]{2,12}$/.test(z.scena ?? '')) d.scena = z.scena; return R.zmien(id, d); },
  szukaj: d => R.szukaj(d), instalujWiele: (id, l, t) => R.instalujWiele(id, l, t), statystyki: () => R.statystyki((K.publiczne() ?? R.konto())?.id), testy: () => R.testy(), ranking: () => R.ranking(),
  zmierz: async zwykly => { const p = zwykly ? await R.zwyklyProfil() : await R.testowyProfil(); R.testPrzyStarcie(p); doOkna('postep', null); return p; },
  obrazki: l => R.obrazki(l), paczka: (projekt, wydanie, ram) => R.paczkaZModrintha(projekt, wydanie, ram), paczkaPlik: async (f, ram) => { if (!f) { const r = await dialog.showOpenDialog(okno, { properties: ['openFile'], filters: [{ name: 'Paczka modów', extensions: ['mrpack'] }] }); if (r.canceled) return null; f = r.filePaths[0]; } if (!/\.mrpack$/i.test(f)) throw new Error('Wybierz plik .mrpack'); return R.wczytajPaczke(fs.readFileSync(f), { ram }); },
  paczkaZapisz: async id => { const r = await dialog.showSaveDialog(okno, { defaultPath: path.join(app.getPath('downloads'), R.profil(id).nazwa.replace(/[^\p{L}\p{N} _-]/gu, '').trim() + '.mrpack'), filters: [{ name: 'Paczka modów', extensions: ['mrpack'] }] }); if (r.canceled) return null; fs.writeFileSync(r.filePath, await R.zapiszPaczke(id)); shell.showItemInFolder(r.filePath); return path.basename(r.filePath); },
  skinSzukaj: (q, s) => R.szukajSkina(q, s), skinObraz: h => R.skinObraz(h), skinDodaj: (o, n, sm) => { if (!/^data:image\/png;base64,[\w+/=]+$/.test(o ?? '')) throw new Error('To nie jest skin'); return SK.dodaj(Buffer.from(o.split(',')[1], 'base64'), n, sm); },
  skinPobierz: async id => { const s = SK.wez(id), f = path.join(app.getPath('downloads'), `skin-${s.nazwa.replace(/[^\p{L}\p{N} _-]/gu, '').trim() || 'FH'}.png`); fs.writeFileSync(f, s.png); shell.showItemInFolder(f); await shell.openExternal('https://www.minecraft.net/pl-pl/msaprofile/mygames/editskin'); return path.basename(f); }, instaluj: (id, p, t) => R.instaluj(id, p, t), zawartosc: id => R.zawartosc(id), przelacz: (...a) => R.przelacz(...a), wyrzuc: (...a) => R.wyrzuc(...a),
  wrzuc: (id, pliki, typ) => R.wrzuc(id, pliki, typ), aktualizuj: id => R.aktualizuj(id), menu: mc => !!R.modDla(mc),
  folder: id => shell.openPath(R.folder(id)),
  wybierz: async (id, typ) => { const r = await dialog.showOpenDialog(okno, { title: 'Możesz zaznaczyć kilka plików naraz', properties: ['openFile', 'multiSelections'], filters: [{ name: 'Mody, shadery i paczki', extensions: ['jar', 'zip'] }] }); return r.canceled ? null : R.wrzuc(id, r.filePaths, typ); },
  graj: (id, o) => graj(id, o === true ? { sila: true } : o),
  hud: id => R.hud(id), hudZapisz: (id, h, o) => R.zapiszHud(id, h, o),
  nowosci: () => { const [, v, t] = /^## ([\d.]+)\n+([\s\S]*?)(?=\n## |\nPobierz |$)/m.exec(fs.readFileSync(app.isPackaged ? path.join(process.resourcesPath, 'CHANGELOG.md') : path.join(__dirname, '..', 'CHANGELOG.md'), 'utf8').replace(/\r/g, '')) ?? []; return { wersja: v, lista: [...(t ?? '').matchAll(/^- (.+)/gm)].map(m => m[1]) }; },
  konto: () => K.publiczne() ?? R.konto(), skin: n => R.skin(n, K.publiczne()), skinGracza: u => R.skinGracza(u), duplikuj: id => R.duplikuj(id),
  zrzuty: async id => { const l = []; for (const f of R.zrzuty(id)) { const i = nativeImage.createFromPath(f); if (!i.isEmpty()) l.push({ nazwa: path.basename(f), obraz: 'data:image/jpeg;base64,' + i.resize({ width: 420 }).toJPEG(80).toString('base64') }); } return l; },
  zrzut: (id, n) => { const f = R.zrzuty(id).find(f => path.basename(f) === n); if (f) shell.openPath(f); },
  klipy: async () => ({ ...KL.daj(), lista: await KL.lista() }), klipyZmien: z => KL.zmien(z), klipOtworz: n => KL.otworz(n), klipPokaz: n => KL.pokaz(n), klipUsun: n => KL.usun(n), klipyFolder: () => KL.otworzFolder(),
  logDoZgloszenia: log => oczyscLog(String(log ?? '').slice(-400000), { nick: (K.publiczne() ?? R.konto())?.nazwa ?? '' }),
  zglos: ({ opis, kontakt, log, mc }) => zglos({ opis, kontakt, log: log ? oczyscLog(log, { nick: (K.publiczne() ?? R.konto())?.nazwa ?? '' }) : '', dane: { fh: app.getVersion(), mc: String(mc ?? ''), gpu: karta, cpu: os.cpus()[0]?.model.trim() ?? '', ram: Math.round(os.totalmem() / 2 ** 30) + ' GB', system: `${os.type()} ${os.release()}` } }),
  witaj: () => DEV.witaj(), dev: (z, d) => DEV.zadanie(String(z), d), kodDc: () => DEV.kodDc(), cheatyUkryte: () => DEV.ukryte(), cheatyPokaz: () => { if (gra) throw new Error('Najpierw wyjdź z gry'); DEV.pokaz(); },
  dc: () => shell.openExternal('https://discord.gg/XzfYe2DfhC'), strona: () => shell.openExternal('https://www.minecraft.net/pl-pl/download'),
};
ipcMain.handle('api', async (e, co, ...a) => {
  if (!okno || e.senderFrame !== okno.webContents.mainFrame || !Object.hasOwn(API, co)) return { blad: 'Niedozwolone' };
  try { return { ok: await API[co](...a) }; } catch (e) { return { blad: e.name === 'TimeoutError' || e.message === 'fetch failed' ? 'Brak połączenia z internetem' : e.message }; }
});

app.on('second-instance', () => { if (!okno) return R && pokazOkno(); if (okno) { if (okno.isMinimized()) okno.restore(); okno.focus(); } });
app.on('window-all-closed', () => { if (!nagrywa()) app.quit(); });
let sprzatam = false; app.on('before-quit', e => { if (sprzatam || !Z?.lista().some(s => s.stan !== 'stoi')) return; e.preventDefault(); sprzatam = true; Z.stopWszystkie().finally(() => app.quit()); }); // świat serwera zapisuje się przed wyjściem
app.whenReady().then(() => {
  const dom = TEST ?? app.getPath('userData'), klucz = path.join(dom, 'konto.bin'), postep = p => doOkna('postep', p);
  S = silnik({ dom, wersja: app.getVersion(), postep }); SK = skiny(dom); R = rdzen({ dom, minecraft, mody, wersja: app.getVersion(), postep, platformy: S.platformy });
  K = konto({ clientId: process.env.FH_CLIENT_ID ?? require('./klient.json').clientId, otworz: u => shell.openExternal(u), schowek: { czytaj: () => safeStorage.decryptString(fs.readFileSync(klucz)), zapisz: t => { if (t === null) fs.rmSync(klucz, { force: true }); else if (safeStorage.isEncryptionAvailable()) fs.writeFileSync(klucz, safeStorage.encryptString(t)); } } });
  PRZ = przenosiny({ dom, minecraft: path.join(app.getPath('appData'), '.minecraft'), R, korzenie: () => korzenieWindows(process.env, app.getPath('home')), postep });
  DEV = require('./dev').dev({ dom, konto: K, foldery: () => R.profile().map(p => R.folder(p.id)), wersja: app.getVersion(), licz: !TEST });
  Z = serwery({ dom, S, mod: R.modDo, mody: R.MODY, nazwy: N, postep, uuid: async n => { const s = await R.skin(n); return s && { id: s.id ?? (await R.numer(n)), nazwa: s.nazwa }; }, na: (co, x) => co === 'log' ? doKonsoli(x.id, x.t) : doOkna('serwery') });
  KL = klipy({ dom, filmy: TEST ? path.join(TEST, 'filmy') : app.getPath('videos'), na: (k, d) => { doOkna(k, d); if (!okno && !KL.gra()) app.quit(); } });
  app.getGPUInfo('complete').then(g => { karta = String(g.auxAttributes?.glRenderer ?? '').replace(/^ANGLE \([^,]*, ?/, '').replace(/ \(0x.*| Direct3D.*/, '').slice(0, 80); }).catch(() => {});
  app.getGPUInfo('basic').then(g => { const k = (g.gpuDevice ?? []).map(d => d.vendorId); nvidia = k.includes(0x10de); wbudowana = k.length > 0 && k.every(v => v === 0x8086 || v === 0x1414); }).catch(() => {});
  pokazOkno(); aktualizuj();
});
