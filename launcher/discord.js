// Status na Discordzie: rozmowa z aplikacją Discord na tym samym komputerze przez jej lokalny kanał, bez tokena i bez internetu.
const net = require('net'), path = require('path'), os = require('os');
const rura = i => process.platform === 'win32' ? `\\\\?\\pipe\\discord-ipc-${i}` : path.join(process.env.XDG_RUNTIME_DIR ?? os.tmpdir(), `discord-ipc-${i}`);
const ramka = (op, d) => { const t = Buffer.from(JSON.stringify(d)), h = Buffer.alloc(8); h.writeUInt32LE(op, 0); h.writeUInt32LE(t.length, 4); return Buffer.concat([h, t]); };

function discord({ na = () => {}, coIle = 15000 } = {}) {
  let id = '', gra = null, g = null, gotowy = false, czasomierz = null, proba = 0;
  const wyslij = a => g?.write(ramka(1, { cmd: 'SET_ACTIVITY', nonce: String(Date.now()), args: { pid: process.pid, activity: a } }));
  const status = () => ({ details: `Minecraft ${gra.mc}`, state: 'Gra przez FH Client', timestamps: { start: gra.od }, assets: { large_image: 'https://raw.githubusercontent.com/Alixsmx/FH-Client/main/launcher/ui/ikona.png', large_text: 'FH Client' } });
  const rozlacz = () => { proba++; clearTimeout(czasomierz); gotowy = false; g?.destroy(); g = null; };
  const ponow = () => { rozlacz(); if (gra && id) czasomierz = setTimeout(polacz, coIle); }; // Discord zamknięty albo włączony dopiero w trakcie gry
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
        else if (op === 2) { rozlacz(); na(x.code === 4000 ? 'Discord nie zna tego Application ID. Sprawdź je w Ustawieniach.' : 'Discord odrzucił status: ' + (x.message ?? x.code)); return; }
        else if (x.evt === 'READY') { gotowy = true; if (gra) wyslij(status()); }
      }
    });
  }
  const odswiez = () => { if (!gra || !id) { if (gotowy) wyslij(null); const s = g; g = null; rozlacz(); s?.end(); } else if (gotowy) wyslij(status()); else if (!g) { clearTimeout(czasomierz); polacz(); } };
  return {
    ustaw: x => { const n = /^\d{17,20}$/.test(x ?? '') ? x : ''; if (n === id) return; if (g) rozlacz(); id = n; odswiez(); },
    start: mc => { if (gra?.mc === mc) return; gra = { mc, od: Date.now() }; odswiez(); }, stop: () => { if (gra) { gra = null; odswiez(); } },
  };
}
module.exports = { discord, ramka };
