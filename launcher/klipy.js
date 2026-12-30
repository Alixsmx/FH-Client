// Klipy z ostatnich sekund. Gra (mod FH) mówi, kiedy działa i kiedy wciśnięto klawisz, a ukryte okno nagrywa obraz i dźwięk do pamięci. Na dysk trafia tylko to, co gracz zapisze.
const { BrowserWindow, desktopCapturer, screen, session, ipcMain, nativeImage, shell } = require('electron');
const dgram = require('dgram'), crypto = require('crypto'), fs = require('fs'), path = require('path');
const DLUGOSCI = [15, 30, 60, 90, 120], KLAWISZ = /^key\.(keyboard|mouse)\.[a-z0-9.]{1,24}$/, NAZWA = /^FH [\d -]+\.mp4$/;
const DOMYSLNE = { wl: false, sek: 30, jakosc: 'wysoka', dzwiek: true, klawisz: 'key.keyboard.f8' };

/** Tylko znane pola i dozwolone wartości, bo przychodzą też z gry. */
const oczysc = z => { const d = {}; if (typeof z?.wl === 'boolean') d.wl = z.wl; if (DLUGOSCI.includes(z?.sek)) d.sek = z.sek; if (['wysoka', 'niska'].includes(z?.jakosc)) d.jakosc = z.jakosc; if (typeof z?.dzwiek === 'boolean') d.dzwiek = z.dzwiek; if (KLAWISZ.test(z?.klawisz ?? '')) d.klawisz = z.klawisz; return d; };

function klipy({ dom, filmy, na = () => {}, obraz = null }) {
  const plik = path.join(dom, 'klipy.json'), folder = path.join(filmy, 'FH Client'), klucz = crypto.randomBytes(12).toString('hex'); let port = 0, okno = null, gra = null, tryb = '', stan = { dziala: false, blad: '' }, proby = 0, czekaDo = 0;
  let u = { ...DOMYSLNE }; try { u = { ...u, ...oczysc(JSON.parse(fs.readFileSync(plik, 'utf8'))) }; } catch {}
  const s = dgram.createSocket('udp4'); s.on('error', () => {}); s.on('listening', () => { port = s.address().port; });
  const odpowiedz = (x = {}) => { if (gra) s.send(JSON.stringify({ klucz, wl: u.wl, sek: u.sek, klawisz: u.klawisz, dziala: stan.dziala, blad: stan.blad, ...x }), gra.port, '127.0.0.1', () => {}); };
  const zmien = z => { const p = { ...u }; Object.assign(u, oczysc(z)); fs.writeFileSync(plik, JSON.stringify(u)); if (p.wl !== u.wl || p.jakosc !== u.jakosc || p.dzwiek !== u.dzwiek) { stop(); proby = czekaDo = 0; } else if (okno) okno.webContents.send('klip', { co: 'sek', sek: u.sek }); pilnuj(); odpowiedz(); na('klipy', null); return daj(); };
  const daj = () => ({ ...u, dlugosci: DLUGOSCI, gra: !!gra, ...stan });

  s.on('message', (m, od) => {
    if (od.address !== '127.0.0.1' || m.length > 1000) return; let d; try { d = JSON.parse(m); } catch { return; } if (d?.klucz !== klucz) return;
    if (d.co === 'stan') { const nowa = !gra; gra = { port: od.port, kiedy: Date.now(), pelny: !!d.pelny, aktywne: !!d.aktywne, test: !!d.test, x: +d.x || 0, y: +d.y || 0 }; pilnuj(); if (nowa) na('klipy', null); odpowiedz(); }
    else if (d.co === 'ustaw') zmien(d);
    else if (d.co === 'klip') zapisz();
  });
  s.bind(0, '127.0.0.1');

  /** Nagrywamy tylko, gdy gra działa. Na pełnym ekranie nie nagrywamy pulpitu po przejściu do innego okna, a w czasie testu FPS nie nagrywamy wcale. */
  function pilnuj() {
    if (gra && Date.now() - gra.kiedy > 6000) { gra = null; na('klipy', null); }
    if (!u.wl || !gra || gra.test) return stop();
    const t = gra.pelny ? 'ekran' : 'okno'; if (okno && tryb !== t) stop(); if (!okno && Date.now() > czekaDo) start(t);
    if (okno) okno.webContents.send('klip', { co: 'pauza', wl: gra.pelny && !gra.aktywne });
  }
  setInterval(pilnuj, 1500).unref();

  async function zrodlo() {
    if (obraz) return obraz(desktopCapturer);
    if (tryb === 'ekran') { const p = process.platform === 'win32' ? screen.screenToDipPoint({ x: gra.x + 10, y: gra.y + 10 }) : gra, e = screen.getDisplayNearestPoint({ x: Math.round(p.x), y: Math.round(p.y) }), l = await desktopCapturer.getSources({ types: ['screen'], thumbnailSize: { width: 0, height: 0 } }); return l.find(x => x.display_id === String(e.id)) ?? l[0]; }
    return (await desktopCapturer.getSources({ types: ['window'], thumbnailSize: { width: 0, height: 0 } })).find(x => /^Minecraft\*? \d/.test(x.name));
  }
  function start(t) {
    tryb = t; const se = session.fromPartition('klipy');
    se.setPermissionRequestHandler((w, co, ok) => ok(['display-capture', 'media'].includes(co) && w === okno?.webContents)); se.setDisplayMediaRequestHandler((q, ok) => { zrodlo().then(z => { if (!z) throw 0; ok({ video: z, ...(u.dzwiek && process.platform === 'win32' ? { audio: 'loopback' } : {}) }); }).catch(() => { try { ok(null); } catch {} }); });
    const o = okno = new BrowserWindow({ show: false, width: 320, height: 200, webPreferences: { session: se, preload: path.join(__dirname, 'klipy-preload.js'), sandbox: true, contextIsolation: true, backgroundThrottling: false } });
    o.on('closed', () => { if (okno === o) { okno = null; stan = { dziala: false, blad: stan.blad }; } }); o.webContents.on('render-process-gone', () => padl(o, 'Nagrywanie się zatrzymało'));
    o.loadFile(path.join(__dirname, 'ui', 'klipy.html')).then(() => { if (!o.isDestroyed()) return o.webContents.executeJavaScript(`nagrywaj(${JSON.stringify({ sek: u.sek, jakosc: u.jakosc, dzwiek: u.dzwiek })})`, true); }).catch(() => {});
  }
  function stop() { const o = okno; okno = null; if (o && !o.isDestroyed()) o.destroy(); stan = { dziala: false, blad: '' }; }
  /** Po błędzie próbujemy jeszcze raz, coraz rzadziej. Nagranie okna ginie na przykład przy zmianie trybu ekranu. */
  function padl(o, blad) { if (o !== okno) return; stop(); stan.blad = blad; czekaDo = Date.now() + Math.min(60000, 2000 * 2 ** proby++); na('klipy', null); odpowiedz(); }
  function zapisz() {
    if (!u.wl) return odpowiedz({ klip: 'wylaczone' }); if (!okno || !stan.dziala) return odpowiedz({ klip: 'nie', blad: stan.blad || 'Nagrywanie dopiero się włącza' });
    okno.webContents.send('klip', { co: 'zapisz' });
  }
  ipcMain.on('klip', (e, co, d) => {
    if (!okno || e.sender !== okno.webContents) return;
    if (co === 'dziala') { stan = { dziala: true, blad: '', ...(typeof d?.sprzet === 'boolean' ? { sprzet: d.sprzet } : {}) }; proby = 0; na('klipy', null); odpowiedz(); }
    else if (co === 'blad') padl(okno, String(d).slice(0, 200));
    else if (co === 'plik') {
      const t = new Date(), n2 = n => String(n).padStart(2, '0'), n = `FH ${t.getFullYear()}-${n2(t.getMonth() + 1)}-${n2(t.getDate())} ${n2(t.getHours())}-${n2(t.getMinutes())}-${n2(t.getSeconds())}.mp4`;
      fs.promises.mkdir(folder, { recursive: true }).then(() => fs.promises.writeFile(path.join(folder, n), Buffer.from(d.dane))).then(() => { odpowiedz({ klip: 'ok', ile: Math.round(d.sek) }); na('klipy', n); }, () => odpowiedz({ klip: 'nie', blad: 'Nie udało się zapisać klipu na dysku' }));
    }
  });

  const sciezka = n => { if (!NAZWA.test(n)) throw new Error('Nie ma takiego klipu'); return path.join(folder, n); };
  return {
    daj, zmien, zapisz, stop, folder,
    /** Mod czyta ten plik przy starcie gry i wie, gdzie się odezwać. */
    dlaGry: f => { try { fs.mkdirSync(path.join(f, 'config'), { recursive: true }); fs.writeFileSync(path.join(f, 'config', 'fhclient-lacze.json'), JSON.stringify({ port, klucz })); } catch {} },
    gra: () => !!gra,
    lista: async () => { let l = []; try { l = fs.readdirSync(folder).filter(n => NAZWA.test(n)).map(n => ({ nazwa: n, ...(s => ({ waga: s.size, kiedy: s.mtimeMs }))(fs.statSync(path.join(folder, n))) })).sort((a, b) => b.kiedy - a.kiedy).slice(0, 60); } catch {} return Promise.all(l.map(async k => { try { k.obraz = 'data:image/jpeg;base64,' + (await nativeImage.createThumbnailFromPath(path.join(folder, k.nazwa), { width: 420, height: 236 })).toJPEG(80).toString('base64'); } catch {} return k; })); },
    otworz: n => shell.openPath(sciezka(n)), pokaz: n => shell.showItemInFolder(sciezka(n)), usun: n => shell.trashItem(sciezka(n)), otworzFolder: () => { fs.mkdirSync(folder, { recursive: true }); return shell.openPath(folder); },
  };
}
module.exports = { klipy, oczysc };
