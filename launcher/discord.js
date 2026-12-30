// Status na Discordzie: rozmowa z aplikacją Discord na tym samym komputerze przez jej lokalny kanał, bez tokena i bez internetu.
const net = require('net'), path = require('path'), os = require('os');
const rura = i => process.platform === 'win32' ? `\\\\?\\pipe\\discord-ipc-${i}` : path.join(process.env.XDG_RUNTIME_DIR ?? os.tmpdir(), `discord-ipc-${i}`);
const ramka = (op, d) => { const t = Buffer.from(JSON.stringify(d)), h = Buffer.alloc(8); h.writeUInt32LE(op, 0); h.writeUInt32LE(t.length, 4); return Buffer.concat([h, t]); };

function discord({ na = () => {}, coIle = 15000 } = {}) {
  let id = '', gra = null, menu = null, co = '', g = null, gotowy = false, czasomierz = null, proba = 0;
  const wyslij = a => g?.write(ramka(1, { cmd: 'SET_ACTIVITY', nonce: String(Date.now()), args: { pid: process.pid, activity: a } }));
  // Discord zapamiętuje obrazek po adresie na zawsze, więc nowe logo to zawsze nowa nazwa pliku.
  const PRZYCISK = [{ label: 'Pobierz FH Client', url: 'https://github.com/Alixsmx/FH-Client/releases/latest' }], OBRAZ = { large_image: 'https://raw.githubusercontent.com/Alixsmx/FH-Client/main/docs/logo-noc.png', large_text: 'FH Client' };
  /** W grze: wersja i to, gdzie gracz jest. W samym launcherze: że ma włączony FH Client. */
  const status = () => gra ? { details: `Minecraft ${gra.mc}`, state: co || 'Gra przez FH Client', timestamps: { start: gra.od }, assets: OBRAZ, buttons: PRZYCISK } : { details: 'W launcherze FH Client', state: 'Zaraz wchodzi do gry', timestamps: { start: menu }, assets: OBRAZ, buttons: PRZYCISK };
  const rozlacz = () => { proba++; clearTimeout(czasomierz); gotowy = false; g?.destroy(); g = null; };
  const ponow = () => { rozlacz(); if ((gra || menu) && id) czasomierz = setTimeout(polacz, coIle); }; // Discord zamknięty albo włączony dopiero w trakcie gry
  function polacz(i = 0) {
    if (i > 9) return ponow();
    const moja = proba, s = net.connect(rura(i)); let buf = Buffer.alloc(0), jest = false; g = s;
    s.on('connect', () => { jest = true; s.write(ramka(0, { v: 1, client_id: id })); });
    s.on('error', () => {}); s.on('close', () => { if (moja === proba) jest ? ponow() : polacz(i + 1); });
    s.on('data', d => {
      buf = Buffer.concat([buf, d]);
      while (buf.length >= 8 && buf.length >= 8 + buf.readUInt32LE(4)) {
        const op = buf.readUInt32LE(0), n = buf.readUInt32LE(4); let x = {}; try { x = JSON.parse(buf.subarray(8, 8 + n)); } catch {} buf = buf.subarray(8 + n);
        if (op === 3) s.write(ramka(4, x));
        else if (op === 2) { rozlacz(); na(x.code === 4000 ? 'Discord nie przyjął statusu FH Client. Zaktualizuj client.' : 'Discord odrzucił status: ' + (x.message ?? x.code)); return; }
        else if (x.evt === 'READY') { gotowy = true; if (gra || menu) wyslij(status()); }
      }
    });
  }
  const odswiez = () => { if (!(gra || menu) || !id) { if (gotowy) wyslij(null); const s = g; g = null; rozlacz(); s?.end(); } else if (gotowy) wyslij(status()); else if (!g) { clearTimeout(czasomierz); polacz(); } };
  return {
    ustaw: x => { const n = /^\d{17,20}$/.test(x ?? '') ? x : ''; if (n === id) return; if (g) rozlacz(); id = n; odswiez(); },
    start: mc => { if (gra?.mc === mc) return; gra = { mc, od: Date.now() }; co = ''; odswiez(); }, stop: () => { if (gra) { gra = null; odswiez(); } },
    menu: wl => { menu = wl ? menu ?? Date.now() : null; if (!gra) odswiez(); },
    /** Wiersz z logu gry: mówi, czy gracz jest w świecie, na serwerze czy w menu. Adresu serwera nie pokazujemy. */
    log: t => { const n = /\]: Connecting to /.test(t) ? 'Gra na serwerze' : /Starting integrated minecraft server/.test(t) ? 'Gra w swoim świecie' : /Stopping (singleplayer )?server|\]: Disconnecting|Stopping worker threads/i.test(t) ? 'W menu gry' : null; if (n && gra && n !== co) { co = n; odswiez(); } },
  };
}
/** Numer aplikacji dla statusu. W pliku leży zakodowany, a w oknach i logach nigdzie się nie pokazuje. */
const numer = k => [...Buffer.from(k ?? '', 'base64')].map((b, i) => String.fromCharCode(b ^ (37 + i * 7 & 127))).join('');
module.exports = { discord, ramka, numer };
