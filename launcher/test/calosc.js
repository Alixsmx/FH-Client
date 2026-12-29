// Klika przez zainstalowany program na prawdziwym Modrincie i Fabricu: node test/calosc.js "FH Client.exe"
const { _electron } = require('playwright-core'), fs = require('fs'), os = require('os'), path = require('path');
const OUT = path.join(__dirname, '..', 'zrzuty'), d = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-')), mc = path.join(d, '.minecraft'); fs.mkdirSync(OUT, { recursive: true }); fs.mkdirSync(mc);
fs.writeFileSync(path.join(mc, 'launcher_profiles.json'), JSON.stringify({ profiles: { a: { name: 'Mój' } }, version: 3 }));
const ok = (n, x, i = '') => { console.log(x ? 'OK ' : 'ŹLE', n, i); if (!x) process.exitCode = 1; };
(async () => {
  const app = await _electron.launch({ executablePath: process.argv[2], env: { ...process.env, FH_TEST: d }, args: ['--user-data-dir=' + path.join(d, 'dane')] }), o = await app.firstWindow(), bl = []; o.on('pageerror', e => bl.push(e.message));
  const zrzut = async n => { await o.waitForTimeout(700); await o.screenshot({ path: path.join(OUT, n + '.png') }); };
  await o.waitForSelector('#start', { state: 'hidden', timeout: 20000 }); await o.waitForSelector('#intro', { state: 'detached', timeout: 15000 }); await zrzut('1');
  for (const v of ['1.21.11', '1.21.1', '1.21.8', '26.4.1']) {
    await o.click('main [data-a=nowy]'); await o.click(`[data-mc="${v}"]`, { timeout: 30000 }); await o.fill('dialog [name=nazwa]', 'Test ' + v); if (v === '1.21.11') await zrzut('2'); await o.click('dialog >> text=Utwórz');
    await o.waitForFunction(v => document.querySelector('.numer')?.textContent === v && document.querySelector('.ikony .ob'), v, { timeout: 180000 }); const l = await o.locator('.ikony .ob').evaluateAll(l => l.map(x => x.title)); ok('paczka FPS ' + v, l.includes('Sodium') && l.includes('Fabric API'), l.join(', '));
  }
  await o.locator('.profil').filter({ has: o.getByText('1.21.11', { exact: true }) }).click(); await o.waitForFunction(() => document.querySelector('.numer')?.textContent === '1.21.11'); await o.waitForTimeout(4500); await zrzut('3');
  await o.click('aside [data-w=mody]'); await o.waitForSelector('.mod'); await zrzut('4'); await o.click('[data-skad=nowe]'); await o.fill('#szukaj [name=co]', 'mod menu'); await o.waitForSelector('.kafel >> text=Mod Menu', { timeout: 30000 }); await zrzut('5');
  await o.locator('.kafel', { hasText: 'Mod Menu' }).first().locator('[data-a=instaluj]').click(); await o.waitForSelector('.kafel >> text=Dodane', { timeout: 60000 }); ok('instalacja z Modrintha', true);
  const id = await o.evaluate(() => W.id), hud = () => JSON.parse(fs.readFileSync(path.join(d, 'profile', id, 'config', 'fhclient.json'))).hud;
  await o.click('aside [data-w=hud]'); const e = await o.locator('.el[data-el=fps]').boundingBox(), k = await o.locator('.ekran').boundingBox(); await o.mouse.move(e.x + 8, e.y + 8); await o.mouse.down(); await o.mouse.move(k.x + k.width * .4, k.y + k.height * .4, { steps: 6 }); await o.mouse.up(); await o.waitForTimeout(700); await zrzut('6');
  ok('przeciąganie HUD-u', Math.abs(hud().fps.x - .4) < .06 && Math.abs(hud().fps.y - .4) < .06, JSON.stringify(hud().fps)); await o.click('[data-uklad=czysty]'); await o.waitForTimeout(600); ok('gotowy układ', !hud().klawisze.wl && hud().zbroja.wl);
  const w = await o.evaluate(id => fh.api('graj', id, true), id), p = JSON.parse(fs.readFileSync(path.join(mc, 'launcher_profiles.json'))).profiles['fhclient-' + id];
  ok('profil w launcherze Minecrafta', p && fs.existsSync(path.join(mc, 'versions', p.lastVersionId, p.lastVersionId + '.json')), JSON.stringify(w) + p?.lastVersionId); ok('menu FH wgrane', w.ok?.menu && fs.readdirSync(path.join(p.gameDir, 'mods')).some(n => n.startsWith('fhclient-')));
  await o.click('#gracz'); ok('okno logowania', await o.locator('dialog >> text=/zgodę Microsoftu|w przeglądarce/').first().isVisible()); await o.click('dialog .glowny');
  await o.click('aside [data-w=skiny]'); await o.waitForSelector('.szafa'); await o.click('[data-a=skinNick]'); await o.fill('dialog [name=nick]', 'Notch'); await o.click('dialog .glowny'); await o.waitForSelector('.szafa >> text=Notch', { timeout: 30000 }); await o.waitForTimeout(1500); await zrzut('7'); ok('skin gracza w szafie', true);
  await o.click('aside [data-w=serwery]'); await o.click('[data-a=serwerNowy]'); await o.fill('dialog [name=nazwa]', 'Próbny'); await o.waitForFunction(() => document.querySelector('dialog [name=mc]').options.length > 20); await o.selectOption('dialog [name=mc]', '1.21.11'); await o.check('dialog [name=eula]'); await o.click('dialog .glowny'); await o.waitForSelector('.karta-s', { timeout: 120000 });
  await o.click('[data-a=serwerStart]'); await o.waitForSelector('.karta-s[data-stan=dziala]', { timeout: 200000 }); await o.waitForTimeout(6000); await zrzut('8'); const adr = await o.locator('.adres').first().innerText(); ok('serwer działa z adresem dla znajomych', /^[\w-]+\.[\w-]+\.e4mc\.link$/.test(adr), adr); await o.click('[data-a=serwerKonsola]'); await o.fill('#polecenie [name=t]', 'say czesc'); await o.click('#polecenie button'); await o.waitForSelector('.konsola >> text=czesc', { timeout: 20000 }); await zrzut('9'); ok('konsola serwera', true);
  await o.click('aside [data-w=serwery]'); await o.click('[data-a=serwerStop]'); await o.waitForSelector('.karta-s[data-stan=stoi]', { timeout: 60000 }); ok('serwer wyłączony', true); await o.click('aside [data-w=ust]'); await zrzut('10');
  ok('bez błędów na stronie', !bl.length, bl.join()); await app.close();
})().catch(e => { console.error(e); process.exit(1); });
