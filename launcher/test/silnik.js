// Prawdziwe pobranie i uruchomienie gry przez nasz silnik: node test/silnik.js 1.21.11 [fabric|quilt|neoforge|forge|vanilla]. Bez konta, tylko do sprawdzenia, że gra wstaje.
const { silnik } = require('../gra'), { rdzen } = require('../rdzen'), { serwery } = require('../serwer'), fs = require('fs'), os = require('os'), path = require('path');
// Zapytanie o status, takie samo jak z listy serwerów w grze: sprawdza, czy znajomy dojdzie pod ten adres.
const ping = adres => new Promise(r => {
  const v = n => { const b = []; do { b.push(n > 127 ? n & 127 | 128 : n); n >>>= 7; } while (n); return Buffer.from(b); }, pak = b => Buffer.concat([v(b.length), b]), h = Buffer.from(String(adres));
  const g = require('net').connect(25565, adres, () => g.write(Buffer.concat([pak(Buffer.concat([v(0), v(767), v(h.length), h, Buffer.from([0x63, 0xdd]), v(1)])), pak(v(0))])));
  let o = ''; const koniec = x => { g.destroy(); r(x); }; g.setTimeout(15000, () => koniec('cisza ' + o)); g.on('error', e => koniec('błąd ' + e.message)); g.on('close', () => r('zamknięte ' + o)); g.on('data', d => { o += d; if (o.includes('"version"')) koniec(o.slice(0, 300)); });
});
(async () => {
  const mc = process.argv[2], platforma = process.argv[3] ?? 'fabric', d = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-')), S = silnik({ dom: d }), mody = path.join(__dirname, '..', 'mod'), R = rdzen({ dom: d, minecraft: d, mody, platformy: S.platformy }), t0 = Date.now();
  const { profil, uwagi } = await R.utworz({ mc, platforma, fabric: platforma !== 'vanilla' }), fabric = platforma === 'fabric'; console.log('profil', profil.platforma, profil.loader, fs.existsSync(path.join(R.folder(profil.id), 'mods')) ? fs.readdirSync(path.join(R.folder(profil.id), 'mods')).join(' ') : 'bez modów', JSON.stringify(uwagi ?? '')); if (profil.fabric) await R.wgrajMod(profil.id); const log = []; let koniec = null;
  const p = await S.uruchom({ mc, loader: profil.loader, platforma, folder: R.folder(profil.id), ram: 3000, konto: { id: '0'.repeat(32), nazwa: 'Proba', token: 'PROBNY-TOKEN' }, demo: true, na: (k, x) => { if (k === 'log') { log.push(x); console.log(x.slice(0, 220)); } else koniec = x; } });
  console.log('pobrane i uruchomione po', Math.round((Date.now() - t0) / 1000), 's'); const wstala = /Sound engine started|Error starting SoundSystem|Created: \d+x\d+.*(gui|blocks)|Starting up SoundSystem/i;
  for (let i = 0; i < 150 && koniec === null && !log.some(l => wstala.test(l)); i++) await new Promise(r => setTimeout(r, 1000)); await new Promise(r => setTimeout(r, 12000)); const ok = koniec === null && log.some(l => wstala.test(l)) && !log.some(l => l.includes('PROBNY-TOKEN')); p.kill('SIGKILL'); console.log(ok ? 'SILNIK-OK' : 'SILNIK-ŹLE', koniec); if (!ok) return process.exit(1);
  if (mc === '1.21.11' && fabric) { // serwer: prawdziwy start, polecenie i zatrzymanie
    const l = [], Z = serwery({ dom: d, S, mod: R.modDo, mody: R.MODY, na: (k, x) => { if (k === 'log') { l.push(x.t); console.log('serwer:', x.t.slice(0, 200)); } } }), s = await Z.utworz({ nazwa: 'Próba', mc, regulamin: true }); await Z.start(s.id); for (let i = 0; i < 150 && Z.lista()[0].stan !== 'dziala'; i++) await new Promise(r => setTimeout(r, 1000)); await new Promise(r => setTimeout(r, 8000)); const x = Z.lista()[0]; const pp = await ping(x.adres); console.log('ADRES', x.adres, pp); Z.polecenie(s.id, 'say czesc'); await new Promise(r => setTimeout(r, 1500)); await Z.stopWszystkie(); console.log('SERWER', JSON.stringify(x)); if (!/\.\w+\.e4mc\.link$/.test(x.adres) || !pp.includes('"version"') || x.stan !== 'dziala' || !l.some(q => /czesc/.test(q)) || Z.lista()[0].stan !== 'stoi') process.exit(1);
  }
  process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
