// Klika przez zainstalowany program na prawdziwym Modrincie i Fabricu: node test/calosc.js "FH Client.exe"
const { _electron } = require('playwright-core'), fs = require('fs'), os = require('os'), path = require('path');
const OUT = path.join(__dirname, '..', 'zrzuty'), d = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-')), mc = path.join(d, '.minecraft'); fs.mkdirSync(OUT, { recursive: true }); fs.mkdirSync(mc);
fs.writeFileSync(path.join(mc, 'launcher_profiles.json'), JSON.stringify({ profiles: { a: { name: 'Mój' } }, version: 3 }));
const ok = (n, x, i = '') => { console.log(x ? 'OK ' : 'ŹLE', n, i); if (!x) process.exitCode = 1; };
(async () => {
  const app = await _electron.launch({ executablePath: process.argv[2], env: { ...process.env, FH_TEST: d }, args: ['--user-data-dir=' + path.join(d, 'dane')] }), o = await app.firstWindow(), bl = []; o.on('pageerror', e => bl.push(e.message));
  const zrzut = async n => { await o.waitForTimeout(700); await o.screenshot({ path: path.join(OUT, n + '.png') }); };
  await o.waitForSelector('#start', { state: 'hidden', timeout: 20000 }); await zrzut('1');
  for (const v of ['1.21.11', '1.21.1', '1.21.8', '26.4.1']) {
    await o.click('#nowy'); await o.click(`[data-mc="${v}"]`, { timeout: 30000 }); await o.fill('dialog [name=nazwa]', 'Test ' + v); if (v === '1.21.11') await zrzut('2'); await o.click('dialog >> text=Utwórz');
    await o.waitForFunction(v => document.querySelector('.numer')?.textContent === v && document.querySelector('.mod'), v, { timeout: 180000 }); const l = await o.locator('.mod .opis b').allTextContents(); ok('paczka FPS ' + v, l.includes('Sodium') && l.includes('Fabric API'), l.join(', '));
    console.log('   ', await o.locator('#dymek:not([hidden])').allTextContents());
  }
  await o.click('[data-id] >> text=Test 1.21.11'); await zrzut('3'); await o.click('[data-w=odkrywaj]'); await o.fill('#szukaj [name=co]', 'mod menu'); await o.waitForSelector('.kafel >> text=Mod Menu', { timeout: 30000 }); await zrzut('4');
  await o.locator('.kafel', { hasText: 'Mod Menu' }).first().locator('[data-a=instaluj]').click(); await o.waitForSelector('.kafel >> text=Dodane', { timeout: 60000 }); ok('instalacja z Modrintha', true);
  await o.fill('#szukaj [name=co]', ''); await o.waitForTimeout(800); await o.click('[data-t=shader]'); await o.waitForSelector('.kafel'); await zrzut('5');
  const id = await o.locator('[data-id]').first().getAttribute('data-id'), w = await o.evaluate(id => fh.api('graj', id, true), id), p = JSON.parse(fs.readFileSync(path.join(mc, 'launcher_profiles.json'))).profiles['fhclient-' + id];
  ok('profil w launcherze Minecrafta', p && fs.existsSync(path.join(mc, 'versions', p.lastVersionId, p.lastVersionId + '.json')), JSON.stringify(w) + p?.lastVersionId); ok('menu FH wgrane', w.ok?.menu && fs.readdirSync(path.join(p.gameDir, 'mods')).some(n => n.startsWith('fhclient-')));
  ok('bez błędów na stronie', !bl.length, bl.join()); await app.close();
})().catch(e => { console.error(e); process.exit(1); });
