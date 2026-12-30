const { test, beforeEach } = require('node:test'), a = require('node:assert'), fs = require('fs'), os = require('os'), path = require('path');
const { rdzen, bezpieczna } = require('../rdzen'), atrapa = require('./atrapa');
let d, mc, R; const json = p => JSON.parse(fs.readFileSync(p));
beforeEach(() => {
  d = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-')); mc = path.join(d, '.minecraft'); fs.mkdirSync(mc); fs.mkdirSync(path.join(d, 'mody')); atrapa.nr = 1; atrapa.zly = null;
  fs.writeFileSync(path.join(mc, 'launcher_profiles.json'), JSON.stringify({ profiles: { moj: { name: 'Mój', lastVersionId: '1.8.9' } }, settings: { x: 1 }, version: 3 })); fs.writeFileSync(path.join(mc, 'servers.dat'), 'S');
  fs.writeFileSync(path.join(d, 'mody', 'wersje.json'), '{"1.21.1":"fhclient-1.21.1.jar"}'); fs.writeFileSync(path.join(d, 'mody', 'fhclient-1.21.1.jar'), 'M');
  R = rdzen({ dom: d, minecraft: mc, mody: path.join(d, 'mody'), pobierz: atrapa });
});
test('nowy profil ma paczkę FPS, serwery i ustawienia', async () => {
  const w = await R.utworz({ nazwa: ' PvP ', mc: '1.21.1', tryb: 'fps' }), f = R.folder(w.profil.id);
  a.equal(w.profil.nazwa, 'PvP'); a.equal(w.brak.length, 9); a.ok(w.brak.includes('modernfix')); a.deepEqual(fs.readdirSync(path.join(f, 'mods')).filter(n => /iris|sodium/.test(n)), ['iris-1.jar', 'sodium-pin.jar']); a.equal(fs.readFileSync(path.join(f, 'servers.dat'), 'utf8'), 'S'); a.match(fs.readFileSync(path.join(f, 'options.txt'), 'utf8'), /renderDistance:8/);
});
test('graj dopisuje profil do oficjalnego launchera i nie rusza cudzych', async () => {
  const { profil } = await R.utworz({ mc: '1.21.1' }), w = await R.przygotuj(profil.id), l = json(path.join(mc, 'launcher_profiles.json')), p = l.profiles['fhclient-' + profil.id];
  a.equal(w.menu, true); a.equal(l.profiles.moj.name, 'Mój'); a.equal(l.settings.x, 1); a.equal(p.lastVersionId, 'fabric-loader-0.20.1-1.21.1'); a.match(p.javaArgs, /-Xmx4096M/); a.ok(fs.existsSync(path.join(mc, 'versions', p.lastVersionId, p.lastVersionId + '.json'))); a.ok(fs.existsSync(path.join(p.gameDir, 'mods', 'fhclient-1.21.1.jar')));
  a.ok(!R.zawartosc(profil.id).some(x => x.plik.startsWith('fhclient-'))); await R.usun(profil.id); a.deepEqual(Object.keys(json(path.join(mc, 'launcher_profiles.json')).profiles), ['moj']); a.ok(!fs.existsSync(p.gameDir));
});
test('menu FH nie trafia do gry bez Fabric API', async () => {
  const { profil } = await R.utworz({ mc: '1.21.1', fps: false }); atrapa.zly = 'fabric-api'; await R.wyrzuc(profil.id, 'mod', 'fabric-api-1.jar'); R = rdzen({ dom: d, minecraft: mc, mody: path.join(d, 'mody'), pobierz: atrapa }); a.equal((await R.przygotuj(profil.id)).menu, false);
  R = rdzen({ dom: d, minecraft: mc, mody: path.join(d, 'mody'), pobierz: (atrapa.zly = null, atrapa) }); a.equal((await R.przygotuj(profil.id)).menu, true);
});
test('mody: zależności, wyłączanie, aktualizacja, usuwanie', async () => {
  const { profil: { id } } = await R.utworz({ mc: '1.21.1', fps: false }); await R.instaluj(id, 'AAAAzmod', 'mod'); a.deepEqual(R.zawartosc(id).map(x => x.tytul), ['Fabric API', 'Przykładowy Zoom']);
  await R.przelacz(id, 'mod', 'zoom-1.jar', false); a.equal(R.zawartosc(id)[1].wlaczony, false); await R.przelacz(id, 'mod', 'zoom-1.jar', true);
  atrapa.nr = 2; R = rdzen({ dom: d, minecraft: mc, mody: path.join(d, 'mody'), pobierz: atrapa }); a.equal(await R.aktualizuj(id), 2); a.deepEqual(fs.readdirSync(path.join(R.folder(id), 'mods')).sort(), ['fabric-api-2.jar', 'zoom-2.jar']);
  await R.wyrzuc(id, 'mod', 'zoom-2.jar'); a.equal(R.zawartosc(id).length, 1);
});
test('podmieniony plik i zła wersja są odrzucane', async () => {
  const { profil: { id } } = await R.utworz({ mc: '1.21.11', fps: false }); await a.rejects(R.instaluj(id, 'zoom', 'mod'), /Brak wersji/); atrapa.zly = 'sodium'; await a.rejects(R.instaluj(id, 'sodium', 'mod'), /uszkodzony/); a.equal(R.zawartosc(id).length, 1);
});
test('Vanilla, brak launchera i niebezpieczne nazwy', async () => {
  await a.rejects(R.utworz({ mc: '1.8.9' }), /nie obsługuje/); const { profil: { id } } = await R.utworz({ mc: '1.8.9', fabric: false }); a.equal((await R.przygotuj(id)).menu, false); await a.rejects(R.instaluj(id, 'sodium', 'mod'), /bez modów/);
  fs.rmSync(path.join(mc, 'launcher_profiles.json')); await a.rejects(R.przygotuj(id), /BRAK_LAUNCHERA/); a.throws(() => bezpieczna('..')); a.equal(bezpieczna('..\\..\\a.jar'), 'a.jar'); a.throws(() => R.folder('../x'));
});
test('pliki z dysku i lista wersji bez internetu', async () => {
  const { profil: { id } } = await R.utworz({ mc: '1.21.1', fps: false }); const p = path.join(d, 'x.jar'), z = path.join(d, 'y.zip'); fs.writeFileSync(p, ''); fs.writeFileSync(z, ''); a.equal(await R.wrzuc(id, [p, z, 'a.exe'], 'shader'), 2); a.deepEqual(R.zawartosc(id).map(x => x.typ).sort(), ['mod', 'mod', 'shader']);
  a.ok((await R.wersje()).find(v => v.id === '1.21.1').fabric); const b = rdzen({ dom: d, minecraft: mc, mody: d, pobierz: async () => { throw new Error('fetch failed'); } }); a.equal((await b.wersje()).length, 19);
});
test('stary profil dostaje nowe mody z paczki, a usunięte nie wracają', async () => {
  const { profil: { id } } = await R.utworz({ mc: '1.21.1' }); await R.wyrzuc(id, 'mod', 'lithium-1.jar'); const l = json(path.join(d, 'profile.json')); l[0].mialPaczke = l[0].mialPaczke.filter(x => x !== 'entityculling'); fs.writeFileSync(path.join(d, 'profile.json'), JSON.stringify(l)); await R.wyrzuc(id, 'mod', 'entityculling-1.jar');
  await R.przygotuj(id); const m = R.zawartosc(id).map(x => x.plik); a.ok(m.includes('entityculling-1.jar')); a.ok(!m.includes('lithium-1.jar'));
  atrapa.nr = 2; R = rdzen({ dom: d, minecraft: mc, mody: d, pobierz: atrapa }); await R.aktualizuj(id); a.ok(R.zawartosc(id).some(x => x.plik === 'sodium-pin.jar'), 'Sodium zostaje w wersji dla Iris');
});
test('skin z konta w launcherze i z nicku, kopia profilu', async () => {
  a.equal(await R.skin(), null); fs.writeFileSync(path.join(mc, 'launcher_accounts.json'), JSON.stringify({ activeAccountLocalId: 'x', accounts: { x: { accessToken: 'tajne', minecraftProfile: { id: 'abc123', name: 'Alix' } } } }));
  a.deepEqual(R.konto(), { id: 'abc123', nazwa: 'Alix' }); const s = await R.skin(); a.equal(s.smukly, true); a.match(s.obraz, /^data:image\/png/); a.ok(!JSON.stringify(s).includes('tajne')); a.equal((await R.skin('Alix')).nazwa, 'Alix'); await a.rejects(R.skin('Nikt'), /premium/); await a.rejects(R.skin('../x'), /nie istnieje/);
  const { profil: { id } } = await R.utworz({ mc: '1.21.1', fps: false }), k = await R.duplikuj(id); a.equal(R.zawartosc(k.id).length, 1); a.notEqual(k.id, id);
});
test('układ HUD-u zapisuje się tam, gdzie czyta go gra, i nie psuje reszty ustawień', async () => {
  const { profil: { id } } = await R.utworz({ mc: '1.21.1', fps: false }), p = path.join(R.folder(id), 'config', 'fhclient.json'); fs.mkdirSync(path.dirname(p), { recursive: true }); fs.writeFileSync(p, '{"kolor":4,"hud":{"ping":{"wl":true,"x":0.1,"y":0.2,"s":1}}}');
  R.zapiszHud(id, { fps: { wl: true, x: 7, y: 'zle', s: 99, kolor: 3 }, '__proto__x': { wl: true } }); const d = json(p); a.equal(d.kolor, 4); a.equal(d.hud.ping.x, .1); a.deepEqual(d.hud.fps, { wl: true, x: 1, y: 0, s: 3, kolor: 3, bezTla: false }); a.deepEqual(Object.keys(d.hud), ['ping', 'fps']); a.equal(R.hud(id).hud.fps.x, 1);
});
test('lista elementów HUD-u jest taka sama w launcherze i w modzie', () => {
  const j = fs.readFileSync(path.join(__dirname, '../../mod/src/main/java/app/fhclient/Moduly.java'), 'utf8'), HUD = new Function(fs.readFileSync(path.join(__dirname, '../ui/hud.js'), 'utf8') + ';return HUD')();
  const m = [...j.matchAll(/(new Modul|new Przedmioty|super)\("(\w+)", Ikony\.\w+, "([^"]+)", "[^"]+", (true|false)(?:, (true|false))?, ([.\d]+)f, ([.\d]+)f/g)].map(([, r, id, n, x, y, px, py]) => [id, n, r === 'new Przedmioty' ? false : x === 'true', (r === 'new Przedmioty' ? x : y) === 'true', +px, +py]);
  a.deepEqual(HUD.map(h => [h[0], h[2], h[3], h[4], h[5], h[6]]), m); a.equal(m.length, 52);
});
test('Veinminer dodany kiedyś automatycznie znika przed startem', async () => {
  const { profil: { id } } = await R.utworz({ mc: '1.21.1' }), f = path.join(R.folder(id), 'mods'); fs.writeFileSync(path.join(f, 'veinminer-fabric-2.jar'), 'x'); fs.writeFileSync(path.join(f, 'silk-all-1.jar'), 'x'); R.zmien(id, { mialPaczke: [...R.profil(id).mialPaczke, 'veinminer'] });
  const p = await R.przedStartem(id); a.equal(p.menu, true); a.ok(!fs.readdirSync(f).some(n => /veinminer|silk/.test(n))); fs.writeFileSync(path.join(f, 'veinminer-fabric-2.jar'), 'x'); await R.przedStartem(id); a.ok(fs.existsSync(path.join(f, 'veinminer-fabric-2.jar')), 'dodany ręcznie zostaje');
});

test('kilka modów naraz: raport o brakach, wybrany profil i sprawdzenie zgodności', async () => {
  const { profil: { id } } = await R.utworz({ mc: '1.21.1', fps: false }), w = await R.instalujWiele(id, [{ id: 'sodium', tytul: 'Sodium' }, { id: 'lithium', tytul: 'Lithium' }, { id: 'niemaTakiego', tytul: 'Nic' }], 'mod');
  a.equal(w.brak.length, 1); a.equal(w.brak[0].tytul, 'Nic'); a.ok(w.dodane >= 2); a.deepEqual(w.uwagi, []); a.ok(w.sprawdzone >= 2); await a.rejects(R.instalujWiele(id, Array(99).fill({ id: 'x' }), 'mod'), /Za dużo/);
});
test('statystyki ze światów, wyniki testu i profil do porównania', async () => {
  const { profil: { id } } = await R.utworz({ mc: '1.21.1', fps: false }), d = R.folder(id), u = '0a1b2c3d4e5f60718293a4b5c6d7e8f9', w = (p, x) => { fs.mkdirSync(path.dirname(path.join(d, p)), { recursive: true }); fs.writeFileSync(path.join(d, p), JSON.stringify(x)); };
  w('config/fhclient-czas.json', { razem: 7200000, starty: 3, dni: { '2020-01-01': 5 } }); w(`saves/Test/stats/0a1b2c3d-4e5f-6071-8293-a4b5c6d7e8f9.json`, { stats: { 'minecraft:custom': { 'minecraft:play_time': 1200, 'minecraft:mob_kills': 4, 'minecraft:walk_one_cm': 500, 'minecraft:fly_one_cm': 700 }, 'minecraft:mined': { 'minecraft:stone': 9, 'minecraft:dirt': 1 } } }); w('config/fhclient-test.json', { l: [{ kiedy: 5, mc: '1.21.1', srednio: 300, przed: 200 }] });
  const s = R.statystyki(u); a.equal(s.fh, 7200000); a.equal(s.czas, 60000); a.equal(s.bloki, 10); a.equal(s.droga, 1200); a.equal(s.moby, 4); a.ok(s.swiaty >= 1); a.equal(R.testy()[0].srednio, 300);
  const z = await R.zwyklyProfil('1.21.1'); a.equal(await R.zwyklyProfil('1.21.1'), z); a.ok(!R.zawartosc(z).some(x => /sodium/i.test(x.plik))); R.testPrzyStarcie(z); a.ok(fs.existsSync(path.join(R.folder(z), 'config', 'fhclient-autotest')));
});
test('szukanie skinów pomija kawałki ciała i obce adresy', async () => { const w = await R.szukajSkina('dark'); a.deepEqual(w.lista.map(x => x.nazwa), ['Dark Steve', 'Dark Knight', 'Dark Alex']); a.match(w.lista[0].obraz, /^data:image\/png/); a.equal(w.dalej, false); a.deepEqual(await R.ranking(), []); });
