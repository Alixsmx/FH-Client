// Stawia prawdziwy serwer z naszymi modami i loguje się do niego jak gracz: node test/wejscie.js 1.21.1 [platforma]
// Serwer sprawdza konto, więc dobry wynik to prośba o szyfrowanie (pakiet 1), a zły to rozłączenie z powodem (pakiet 0).
const { silnik } = require('../gra'), { rdzen } = require('../rdzen'), { serwery } = require('../serwer'), fs = require('fs'), os = require('os'), path = require('path'), net = require('net');
const PROTOKOL = { '1.21.1': 767, '1.21.3': 768, '1.21.4': 769, '1.21.5': 770, '1.21.8': 772, '1.21.10': 773, '1.21.11': 774 };
const v = n => { const b = []; do { b.push(n > 127 ? n & 127 | 128 : n); n >>>= 7; } while (n); return Buffer.from(b); }, pak = b => Buffer.concat([v(b.length), b]), tekst = s => { const b = Buffer.from(s); return Buffer.concat([v(b.length), b]); };
const zaloguj = (port, protokol) => new Promise(r => {
  const g = net.connect(port, '127.0.0.1', () => g.write(Buffer.concat([pak(Buffer.concat([v(0), v(protokol), tekst('localhost'), Buffer.from([port >> 8, port & 255]), v(2)])), pak(Buffer.concat([v(0), tekst('FHproba'), Buffer.alloc(16, 7)]))])));
  let b = Buffer.alloc(0); const koniec = x => { g.destroy(); r(x); }; g.setTimeout(20000, () => koniec('cisza')); g.on('error', e => koniec('błąd ' + e.message)); g.on('close', () => r('zamknięte'));
  g.on('data', d => { b = Buffer.concat([b, d]); let i = 0; while (b[i] & 128) i++; if (b.length < i + 2) return; koniec(b[i + 1] === 1 ? 'SZYFROWANIE' : b[i + 1] === 3 || b[i + 1] === 2 ? 'WPUSZCZONY' : 'ROZŁĄCZENIE ' + b.subarray(i + 2).toString().slice(0, 300)); });
});
(async () => {
  const mc = process.argv[2], platforma = process.argv[3] ?? 'fabric', zModami = ['fabric', 'neoforge', 'forge'].includes(platforma), d = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-')), S = silnik({ dom: d, wersja: '0', postep: () => {} }), R = rdzen({ dom: d, minecraft: d, mody: d, platformy: S.platformy }), l = [];
  const Z = serwery({ dom: d, S, mod: R.modDo, mody: R.MODY, na: (k, x) => { if (k === 'log') l.push(x.t); } }), s = await Z.utworz({ nazwa: 'Próba', mc, platforma, regulamin: true }), pm = path.join(d, 'serwery', s.id, 'mods');
  console.log(platforma, s.wersja, 'mody:', fs.existsSync(pm) ? fs.readdirSync(pm).join(' ') : 'brak');
  if (!zModami && platforma !== 'vanilla') { const w = await R.szukaj({ co: 'worldedit', typ: 'mod', mc, platforma, sort: 'relevance' }); for (const t of ['mod', 'plugin']) console.log('typ', t, (await (await fetch(`https://api.modrinth.com/v2/search?limit=5&facets=${encodeURIComponent(JSON.stringify([['project_type:' + t], ['categories:paper'], ['versions:' + mc]]))}`)).json()).hits?.map(h => h.title + '/' + h.project_type)); console.log('plugin', w.total_hits, w.hits[0]?.title, JSON.stringify(await Z.dodajMody(s.id, [{ id: w.hits[0].project_id, tytul: w.hits[0].title }])), fs.readdirSync(path.join(d, 'serwery', s.id, 'plugins')).join(' ')); }
 await Z.start(s.id); for (let i = 0; i < 180 && Z.lista()[0].stan !== 'dziala'; i++) await new Promise(r => setTimeout(r, 1000));
  const port = +/^server-port=(\d+)/m.exec(fs.readFileSync(path.join(d, 'serwery', s.id, 'server.properties'), 'utf8'))[1], w = await zaloguj(port, PROTOKOL[mc]); await new Promise(r => setTimeout(r, platforma === 'fabric' ? 1500 : 12000)); { const x = Z.lista()[0]; console.log('STAN', x.stan, x.adres, 'TPS', JSON.stringify(x.tps), x.blad ?? ''); await Z.zrobKopie(s.id); console.log('KOPIA', JSON.stringify(Z.kopie(s.id))); } await Z.stopWszystkie();
  // To samo bez sprawdzania konta: serwer ma wpuścić gracza dalej (pakiet 3 lub 2), a stary, zepsuty serwer ma się sam naprawić.
  if (w === 'SZYFROWANIE' && platforma === 'fabric') {
    const f = path.join(d, 'serwery', s.id), p = path.join(f, 'server.properties'); fs.writeFileSync(p, fs.readFileSync(p, 'utf8').replace('online-mode=true', 'online-mode=false')); await R.modDo('krypton', mc, path.join(f, 'mods')); await Z.start(s.id); for (let i = 0; i < 180 && Z.lista()[0].stan !== 'dziala'; i++) await new Promise(r => setTimeout(r, 1000));
    const x = await zaloguj(+/^server-port=(\d+)/m.exec(fs.readFileSync(p, 'utf8'))[1], PROTOKOL[mc]); await Z.stopWszystkie(); console.log('WEJSCIE bez konta, po naprawie', mc, x); if (x !== 'WPUSZCZONY' || fs.readdirSync(path.join(f, 'mods')).some(n => /^krypton/.test(n))) process.exit(1);
  }
  console.log('WEJSCIE', mc, platforma, w); if (w !== 'SZYFROWANIE') console.log(l.filter(t => /mixin|Exception|Caused|ERROR|from mod/i.test(t)).slice(0, 40).join('\n').slice(0, 6000)); process.exit(w === 'SZYFROWANIE' ? 0 : 1);
})().catch(e => { console.error(e); process.exit(1); });
