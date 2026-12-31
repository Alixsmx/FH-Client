const { test } = require('node:test'), a = require('node:assert'), fs = require('fs'), os = require('os'), path = require('path'), { dev } = require('../dev');
const J = (d, status = 200) => new Response(JSON.stringify(d), { status });
test('komputer liczy się raz, konto potwierdza Mojang, a wygasły klucz odnawia się sam', async () => {
  const dom = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-dev-')), wys = []; let zly = false;
  const pobierz = async (u, o) => { const d = JSON.parse(o.body); wys.push([u, d]); if (u.includes('mojang')) return new Response(null, { status: 204 }); if (d.co === 'start') return J({ klucz: 'k' + wys.length }); if (zly) { zly = false; return J({ blad: 'Brak dostępu' }, 403); } return J(d.co === 'instalacja' ? { wlasciciel: true } : { kod: 'ABCD2345' }); };
  const konto = { publiczne: () => ({ id: 'a'.repeat(32), nazwa: 'Alix' }), aktualne: async () => ({ id: 'a'.repeat(32), nazwa: 'Alix', token: 'TAJNY' }) }, D = dev({ dom, konto, foldery: () => [dom], wersja: '1', pobierz });
  a.ok((await D.witaj()).wlasciciel); await dev({ dom, konto, foldery: () => [], wersja: '1', pobierz }).witaj(); a.equal(wys[0][1].id, wys[1][1].id);
  a.equal(await D.kodDc(), 'ABCD2345'); zly = true; a.equal(await D.kodDc(), 'ABCD2345'); a.equal(wys.filter(w => w[0].includes('mojang')).length, 2);
  a.ok(wys.filter(w => !w[0].includes('mojang')).every(w => !JSON.stringify(w).includes('TAJNY')), 'token idzie tylko do Mojanga');
  fs.mkdirSync(path.join(dom, 'config')); const f = path.join(dom, 'config', 'fhclient-cheaty.json'); fs.writeFileSync(f, '{"ukryte":true,"lot":3}'); a.ok(D.ukryte()); D.pokaz(); a.ok(!D.ukryte()); a.equal(JSON.parse(fs.readFileSync(f)).lot, 3);
  fs.writeFileSync(path.join(dom, 'config', 'fhclient-konto.json'), JSON.stringify({ uuid: 'b'.repeat(32), klucz: 'gra' })); const G = dev({ dom, konto: { publiczne: () => null, aktualne: async () => null }, foldery: () => [dom], wersja: '1', pobierz }); await G.kodDc(); a.equal(wys.at(-1)[1].klucz, 'gra');
  fs.rmSync(path.join(dom, 'config', 'fhclient-konto.json')); await G.kodDc(); const x = wys.at(-1)[1]; a.ok(x.co === 'kodDc' && /^[0-9a-f]{64}$/.test(x.sekret) && !x.klucz, 'bez konta wystarczy klucz komputera');
});
