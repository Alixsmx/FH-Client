const { test } = require('node:test'), a = require('node:assert/strict'), fs = require('fs'), os = require('os'), path = require('path');
const { serwery } = require('../serwer'), { rdzen } = require('../rdzen'), { nazwy, slug, adres } = require('../nazwy'), atrapa = require('./atrapa');
const nowe = usluga => {
  const d = fs.mkdtempSync(os.tmpdir() + '/fhs-'); fs.mkdirSync(d + '/m'); fs.writeFileSync(d + '/m/wersje.json', '{}'); const R = rdzen({ dom: d, minecraft: d, mody: d + '/m', pobierz: atrapa }), N = usluga ?? nazwy({ pobierz: atrapa });
  const S = { platformy: { serwer: async (pl, mc, f) => { fs.writeFileSync(path.join(f, 'serwer.jar'), 'x'); return { args: ['-jar', 'serwer.jar'], java: 'j', wersja: '1' }; } }, java: async () => process.execPath };
  return { d, R, N, Z: serwery({ dom: d, S, mod: R.modDo, mody: R.MODY, nazwy: N, uuid: async n => n === 'Kuba' ? { id: '0a1b2c3d4e5f60718293a4b5c6d7e8f9', nazwa: 'Kuba' } : null }) };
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

test('ustawienia serwera: zakresy, kolory w opisie, gracze przy wyłączonym serwerze i automatyka', async () => {
  const { d, Z } = nowe(), s = await Z.utworz({ nazwa: 'Opcje', mc: '1.21.1', regulamin: true, platforma: 'paper', trudnosc: 'hard', ziarno: 'żółw', swiat: 'minecraft:flat', graczy: 9999, znajomi: false }), f = n => path.join(d, 'serwery', s.id, n); a.equal(s.fabric, false); a.equal(s.znajomi, false); a.ok(fs.existsSync(f('plugins')));
  let o = Z.opcje(s.id); a.equal(o.difficulty, 'hard'); a.equal(o['max-players'], 500); a.equal(o['level-seed'], 'żółw'); a.equal(o['level-type'], 'minecraft:flat'); a.match(fs.readFileSync(f('server.properties'), 'utf8'), /level-seed=\\u017c\\u00f3\\u0142w/);
  o = Z.zapiszOpcje(s.id, { motd: '§bLód\nzło', pvp: false, difficulty: 'nic', 'view-distance': 99, 'nieznane-pole': 1, 'online-mode': false }); a.equal(o.motd, '§bLód\nzło'); a.match(fs.readFileSync(f('server.properties'), 'utf8'), /motd=\\u00a7bL\\u00f3d\\nz\\u0142o/); a.equal(o.pvp, false); a.equal(o.difficulty, 'hard'); a.equal(o['view-distance'], 32); const t = fs.readFileSync(f('server.properties'), 'utf8'); a.ok(!t.includes('nieznane')); a.match(t, /online-mode=true/); a.throws(() => Z.zapiszOpcje(s.id, { 'resource-pack': 'http://x' }), /https/);
  a.deepEqual(await Z.gracz(s.id, 'op', 'Kuba'), [{ nick: 'Kuba', gra: false, op: true, biala: false, ban: false }]); a.match(fs.readFileSync(f('ops.json'), 'utf8'), /0a1b2c3d-4e5f-6071-8293-a4b5c6d7e8f9/); await a.rejects(Z.gracz(s.id, 'ban', 'Nikt'), /premium/); await a.rejects(Z.gracz(s.id, 'op', 'a b; stop'), /nick/); a.deepEqual(await Z.gracz(s.id, 'op', 'Kuba', false), []);
  const x = Z.automat(s.id, { kopieCo: 999, pusty: 15, ogloszenia: ['Cześć\nstop', ' '] }); a.equal(x.kopieCo, 48); a.deepEqual(x.ogloszenia, ['Cześć stop']); a.equal(Z.lista().find(q => q.id === s.id).auto.pusty, 15);
});
test('kopie świata, wczytanie cudzego i powrót', async () => {
  const { d, Z } = nowe(), s = await Z.utworz({ nazwa: 'Kopie', mc: '1.21.1', regulamin: true, znajomi: false }), f = n => path.join(d, 'serwery', s.id, n); await a.rejects(Z.zrobKopie(s.id), /nie ma jeszcze świata/); const m = path.join(d, 'mapa'); fs.mkdirSync(m + '/region', { recursive: true }); await a.rejects(Z.wczytajSwiat(s.id, m), /level\.dat/); fs.writeFileSync(m + '/level.dat', 'mapa'); fs.writeFileSync(m + '/session.lock', 'x');
  await Z.wczytajSwiat(s.id, m); a.equal(fs.readFileSync(f('world/level.dat'), 'utf8'), 'mapa'); a.ok(!fs.existsSync(f('world/session.lock'))); const k = await Z.zrobKopie(s.id); fs.writeFileSync(f('world/level.dat'), 'zepsuty'); await new Promise(r => setTimeout(r, 1100)); await Z.przywrocKopie(s.id, k); a.equal(fs.readFileSync(f('world/level.dat'), 'utf8'), 'mapa'); a.equal(Z.kopie(s.id).lista.length, 2); await a.rejects(Z.usunKopie(s.id, '../../x'), /Nie ma/); await Z.nowySwiat(s.id, '42', 'minecraft:amplified'); a.ok(!fs.existsSync(f('world'))); a.equal(Z.opcje(s.id)['level-seed'], '42');
});
test('serwer, który się wysypał, mówi dlaczego', async () => {
  const { d, Z } = nowe(), s = await Z.utworz({ nazwa: 'Awaria', mc: '1.21.1', regulamin: true, znajomi: false }), p = path.join(d, 'serwery.json'), l = JSON.parse(fs.readFileSync(path.join(d, 'serwery', 'serwery.json'))); // zamiast Javy udajemy serwer w Node
  l[0].java = 'x'; l[0].args = ['-e', '']; fs.writeFileSync(path.join(d, 'serwery', 'serwery.json'), JSON.stringify(l)); const N = path.join(d, 'serwery', s.id); fs.writeFileSync(path.join(N, 'udawany.js'), ''); await Z.start(s.id); for (let i = 0; i < 100 && Z.lista()[0].stan !== 'stoi'; i++) await new Promise(r => setTimeout(r, 50)); a.equal(Z.lista()[0].stan, 'stoi'); a.match(Z.lista()[0].blad, /zatrzymał się sam|pamięci/);
});
test('port w routerze: otwarcie, adres i wspólny adres od dostawcy', async () => {
  const http = require('http'), { otworzPort, usluga } = require('../siec'); let ip = '83.1.2.3'; const l = [], g = http.createServer((q, o) => { if (q.method === 'GET') return o.end('<root><service><serviceType>urn:schemas-upnp-org:service:WANIPConnection:1</serviceType><controlURL>/ctl</controlURL></service></root>'); const x = q.headers.soapaction; l.push(x); q.resume(); o.end(x.includes('GetExternal') ? `<NewExternalIPAddress>${ip}</NewExternalIPAddress>` : '<ok/>'); }); await new Promise(r => g.listen(0, '127.0.0.1', r));
  const adr = `http://127.0.0.1:${g.address().port}/opis.xml`, szukaj = () => usluga(adr, { test: true }), b = await otworzPort(25566, { szukaj, moj: () => ['192.168.1.5'] }); a.equal(b.adres, '83.1.2.3:25566'); await b.zamknij(); a.match(l.at(-1), /DeletePortMapping/); ip = '100.70.1.1'; await a.rejects(otworzPort(25565, { szukaj, moj: () => ['192.168.1.5'] }), /wspólny adres/); await a.rejects(otworzPort(1, { szukaj: async () => null }), /UPnP/); await a.rejects(usluga('http://8.8.8.8/x'), /Zły adres/); g.close();
});
