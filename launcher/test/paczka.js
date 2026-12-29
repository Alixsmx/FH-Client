// Wkłada prawdziwą paczkę FPS do gry testowej: node test/paczka.js 1.21.1
const { rdzen } = require('../rdzen'), { nazwy } = require('../nazwy'), fs = require('fs'), os = require('os'), path = require('path');
(async () => {
  const d = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-')), R = rdzen({ dom: d, minecraft: d, mody: d }), w = await R.utworz({ mc: process.argv[2] }), z = path.join(R.folder(w.profil.id), 'mods'), c = path.join(__dirname, '../../mod/run/mods'); fs.mkdirSync(c, { recursive: true });
  for (const n of fs.readdirSync(z)) if (!n.startsWith('fabric-api')) fs.copyFileSync(path.join(z, n), path.join(c, n)); for (const n of (process.env.DODAJ ?? '').split(',').filter(Boolean)) await R.instaluj(w.profil.id, n, 'mod').then(() => console.log('dodany', n), e => console.log('BRAK', n, e.message)); if (process.env.DODAJ) { await R.przedStartem(w.profil.id); for (const n of fs.readdirSync(z)) if (n.endsWith('.jar') && !n.startsWith('fabric-api')) fs.copyFileSync(path.join(z, n), path.join(c, n)); }
  const sk = process.env.SKALA ?? (process.argv[2] === '1.21.8' && !process.env.MAKS ? '50' : ''); if (sk) { await R.skala(w.profil.id, +sk); const k = path.join(c, '../config'); fs.mkdirSync(k, { recursive: true }); fs.copyFileSync(path.join(R.folder(w.profil.id), 'config/renderscale.json5'), path.join(k, 'renderscale.json5')); for (const n of fs.readdirSync(z)) if (n.endsWith('.jar') && !n.startsWith('fabric-api')) fs.copyFileSync(path.join(z, n), path.join(c, n)); console.log('skala', sk); }
  if (process.env.MAKS ? process.env.MAKS === '1' : ['1.21.4', '1.21.10', '1.21.11'].includes(process.argv[2])) { // te wersje sprawdzamy w trybie MAX FPS
    const k = path.join(c, '../config'), f = R.folder(w.profil.id); fs.mkdirSync(k, { recursive: true }); await R.maks(w.profil.id, true); for (const n of fs.readdirSync(path.join(f, 'config'))) fs.copyFileSync(path.join(f, 'config', n), path.join(k, n));
    for (const n of fs.readdirSync(z)) if (n.endsWith('.disabled')) { fs.rmSync(path.join(c, n.slice(0, -9)), { force: true }); console.log('MAX FPS wyłącza', n); }
    const o = path.join(c, '../options.txt'), stare = fs.readFileSync(o, 'utf8').split('\n').filter(Boolean), bylo = new Set(stare.map(l => l.split(':')[0])); fs.writeFileSync(o, [...stare, ...fs.readFileSync(path.join(f, 'options.txt'), 'utf8').split('\n').filter(l => l && !bylo.has(l.split(':')[0]))].join('\n') + '\n');
  }
  if (process.env.MAKS) return console.log('mody:', fs.readdirSync(c).join(' '));
  // Serwer o stałej nazwie z jednym modem do pobrania: sprawdza ekran w grze.
  const nazwa = 'FHproba-' + process.argv[2].replaceAll('.', ''), mody = await R.MODY.zProjektu('appleskin', process.argv[2]); await nazwy().zapisz({ klucz: 'fh-client-proba-w-grze-klucz-testowy-0000', nazwa, mc: process.argv[2], adres: 'abc-def.eu.e4mc.link', mody: mody.map(m => ({ ...m, id: m.projekt === 'P7dR8mSH' ? 'fabric-api' : 'appleskin' })) });
  console.log('nazwa', JSON.stringify(await nazwy().znajdz(nazwa)).slice(0, 300)); console.log('brak dla', process.argv[2] + ':', w.brak.join(', ') || 'nic');
})().catch(e => { console.error(e); process.exit(1); });
