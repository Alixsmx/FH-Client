const { test } = require('node:test'), a = require('node:assert/strict'), fs = require('fs'), os = require('os'), path = require('path');
const { serwery } = require('../serwer'), { rdzen } = require('../rdzen'), { nazwy, slug, adres } = require('../nazwy'), atrapa = require('./atrapa');
const nowe = usluga => {
  const d = fs.mkdtempSync(os.tmpdir() + '/fhs-'); fs.mkdirSync(d + '/m'); fs.writeFileSync(d + '/m/wersje.json', '{}'); const R = rdzen({ dom: d, minecraft: d, mody: d + '/m', pobierz: atrapa }), N = usluga ?? nazwy({ pobierz: atrapa });
  const S = { manifest: async () => ({ versions: [{ id: '1.21.1', url: 'v' }] }), json: async u => u === 'v' ? { downloads: { server: { url: 's', sha1: 'x' } }, javaVersion: { component: 'j' } } : u.endsWith('/installer') ? [{ stable: true, version: '1' }] : [{ loader: { stable: true, version: '0.20.1' } }], sciagnij: async (u, p) => fs.writeFileSync(p, 'x') };
  return { d, R, N, Z: serwery({ dom: d, S, mod: R.modDo, mody: R.MODY, nazwy: N }) };
};
test('nazwa z polskimi znakami zamienia się w adres', () => { a.equal(adres(slug('Alix')), 'Alix.FHclient'); a.equal(slug('Serwer Łukasza!'), 'Serwer-Lukasza'); a.equal(slug('alix.FH client'), 'alix'); a.equal(slug('Alix.fhclient'), 'Alix'); a.equal(slug('★'), ''); });
test('mody serwera trafiają do znajomego, a nazwa należy do właściciela', async () => {
  atrapa.nazwy.clear(); const { d, R, N, Z } = nowe(), s = await Z.utworz({ nazwa: 'Alix', mc: '1.21.1', regulamin: true });
  a.equal(s.adresNazwa, 'Alix'); a.equal((await N.znajdz('ALIX.FHclient')).nazwa, 'Alix'); a.equal((await N.znajdz('alix')).klucz, undefined); a.equal(Z.lista()[0].klucz, undefined);
  await a.rejects(Z.utworz({ nazwa: 'alix', mc: '1.21.1', regulamin: true }), /Alix|alix.*zajęta/); a.equal(Z.lista().length, 1);
  await Z.dodajMod(s.id, 'zoom'); await Z.dodajMod(s.id, 'sodium'); const m = Z.lista()[0].mody; a.deepEqual(m.map(x => x.nazwa), ['Przykładowy Zoom', 'Sodium']); // Fabric API jest na każdym serwerze
  a.ok(fs.existsSync(path.join(d, 'serwery', s.id, 'mods', 'zoom-1.jar'))); a.ok(!fs.existsSync(path.join(d, 'serwery', s.id, 'mods', 'sodium-1.jar')), 'mod tylko dla graczy nie trafia na serwer');
  const r = Z.rekord(s.id), plan = R.planWejscia(r); a.equal(plan.profil, null); a.equal(plan.pobrac.length, 2); const p = await R.wejdz(r); a.equal(R.planWejscia(r).pobrac.length, 0); a.ok(R.zawartosc(p.id).some(x => x.plik === 'zoom-1.jar'));
  a.match(fs.readFileSync(path.join(R.folder(p.id), 'config/fhclient-dolacz.txt'), 'utf8'), /^Alix\.FHclient\n\d+\n$/); a.equal(R.wraca(p.id), null);
  fs.writeFileSync(path.join(R.folder(p.id), 'config/fhclient-dolacz.txt'), `Alix.FHclient\n${Date.now()}\nrestart`); a.equal(R.wraca(p.id), 'Alix.FHclient'); a.equal(R.wraca(p.id), null);
  await Z.zmienNazwe(s.id, 'Alix PvP'); a.equal(Z.lista()[0].adresNazwa, 'Alix-PvP'); await Z.usunMod(s.id, 'zoom-1.jar'); a.equal(Z.lista()[0].mody.length, 1);
});
test('bez usługi nazw serwer i tak powstaje', async () => { atrapa.nazwy.clear(); const N = nazwy({ pobierz: async () => { throw new Error('sieć'); } }), { Z } = nowe(N), s = await Z.utworz({ nazwa: 'Kuba', mc: '1.21.1', regulamin: true }); a.equal(s.klucz, undefined); a.equal(Z.lista().length, 1); await a.rejects(N.znajdz('x'), /nie odpowiada/); });
test('tryb MAX FPS wraca do poprzednich ustawień', async () => {
  const { R } = nowe(), { profil: p } = await R.utworz({ mc: '1.21.1' }), o = path.join(R.folder(p.id), 'options.txt'), przed = fs.readFileSync(o, 'utf8'), iris = () => R.zawartosc(p.id).find(x => /^iris/.test(x.plik)).wlaczony;
  await R.maks(p.id, true); const w = fs.readFileSync(o, 'utf8'); a.match(w, /^entityShadows:false$/m); a.match(w, /^ao:false$/m); a.match(w, /^renderDistance:12$/m); a.equal(w.match(/^particles:/gm).length, 1); a.equal(iris(), false); a.ok(R.profil(p.id).maks);
  a.equal(JSON.parse(fs.readFileSync(path.join(R.folder(p.id), 'config/sodium-options.json'))).quality.leaves_quality, 'FAST');
  await R.maks(p.id, false); a.equal(fs.readFileSync(o, 'utf8'), przed); a.equal(iris(), true); a.ok(!fs.existsSync(path.join(R.folder(p.id), 'config/sodium-options.json')));
});
test('tryb Słaby PC: niższa rozdzielczość świata, limit postaci i powrót do pełnej', async () => {
  const { R } = nowe(), { profil: p } = await R.utworz({ mc: '1.21.1', tryb: 'slaby', ram: 2048 }), f = n => fs.readFileSync(path.join(R.folder(p.id), n), 'utf8'), rs = () => R.zawartosc(p.id).some(x => /^renderscale/.test(x.plik));
  a.equal(p.skala, 70); a.equal(p.maks, true); a.ok(rs()); a.equal(JSON.parse(f('config/renderscale.json5')).scale, .7); a.match(f('options.txt'), /^renderDistance:5$/m); const h = R.hud(p.id); a.equal(h.cel, 60); a.equal(h.limitBytow, 30);
  await R.skala(p.id, 100); a.ok(!rs()); a.equal(JSON.parse(f('config/renderscale.json5')).scale, 1); await R.skala(p.id, 5); a.equal(R.profil(p.id).skala, 40);
});
