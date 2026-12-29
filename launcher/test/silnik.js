// Prawdziwe pobranie i uruchomienie gry przez nasz silnik: node test/silnik.js 1.21.11. Bez konta, tylko do sprawdzenia, że gra wstaje.
const { silnik } = require('../gra'), { rdzen } = require('../rdzen'), { serwery } = require('../serwer'), fs = require('fs'), os = require('os'), path = require('path');
(async () => {
  const mc = process.argv[2], d = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-')), S = silnik({ dom: d }), mody = path.join(__dirname, '..', 'mod'), R = rdzen({ dom: d, minecraft: d, mody }), t0 = Date.now();
  const fabric = mc !== '1.8.9', { profil } = await R.utworz({ mc, fabric }); if (fabric) await R.wgrajMod(profil.id); const log = []; let koniec = null;
  const p = await S.uruchom({ mc, loader: profil.loader, folder: R.folder(profil.id), ram: 3000, konto: { id: '0'.repeat(32), nazwa: 'Proba', token: 'PROBNY-TOKEN' }, demo: true, na: (k, x) => { if (k === 'log') { log.push(x); console.log(x.slice(0, 220)); } else koniec = x; } });
  console.log('pobrane i uruchomione po', Math.round((Date.now() - t0) / 1000), 's'); const wstala = /Sound engine started|Error starting SoundSystem|Created: \d+x\d+.*(gui|blocks)|Starting up SoundSystem/i;
  for (let i = 0; i < 150 && koniec === null && !log.some(l => wstala.test(l)); i++) await new Promise(r => setTimeout(r, 1000)); await new Promise(r => setTimeout(r, 12000)); const ok = koniec === null && log.some(l => wstala.test(l)) && !log.some(l => l.includes('PROBNY-TOKEN')); p.kill('SIGKILL'); console.log(ok ? 'SILNIK-OK' : 'SILNIK-ŹLE', koniec); if (!ok) return process.exit(1);
  if (mc === '1.21.11') { // serwer: prawdziwy start, polecenie i zatrzymanie
    const l = [], Z = serwery({ dom: d, S, mod: R.modDo, na: (k, x) => { if (k === 'log') { l.push(x.t); console.log('serwer:', x.t.slice(0, 200)); } } }), s = await Z.utworz({ nazwa: 'Próba', mc, regulamin: true }); await Z.start(s.id); for (let i = 0; i < 150 && Z.lista()[0].stan !== 'dziala'; i++) await new Promise(r => setTimeout(r, 1000)); await new Promise(r => setTimeout(r, 8000)); const x = Z.lista()[0]; Z.polecenie(s.id, 'say czesc'); await new Promise(r => setTimeout(r, 1500)); await Z.stopWszystkie(); console.log('SERWER', JSON.stringify(x)); if (x.stan !== 'dziala' || !l.some(q => /czesc/.test(q)) || Z.lista()[0].stan !== 'stoi') process.exit(1);
  }
  process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
