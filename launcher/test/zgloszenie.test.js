const { test } = require('node:test'), a = require('node:assert'), { oczyscLog, zglos } = require('../zgloszenie');
test('log do zgłoszenia nie ma niczego prywatnego', () => {
  const t = oczyscLog(['[21:00:00] [main/INFO]: Setting user: Alixfight', '[21:00:01] [Render thread/INFO]: [CHAT] <Kolega> tajne', '[21:00:02] [main/INFO]: C:\\Users\\Adam Nowak\\AppData\\Roaming\\FH Client\\profile', 'at C:/Users/Adam Nowak/x.jar', 'Connecting to moj.aternos.me, 25565', 'Alixfight joined, /83.12.4.5:25565', 'token=abcDEF123 i eyJhbGciOi.eyJzdWIi.podpis', 'uuid 069a79f4-44e9-4726-a5be-fca90e38aaf5', 'java.lang.NullPointerException: blad', '- sodium 0.6.13+mc1.21.4', 'net.minecraft@1.21.4'].join('\n'), { dom: 'C:\\Users\\Adam Nowak', kto: 'Adam Nowak', nick: 'Alixfight' });
  for (const x of ['Alixfight', 'tajne', 'Adam', 'Nowak', 'aternos', '83.12', 'abcDEF', 'eyJ', '069a79f4']) a.ok(!t.includes(x), x + '\n' + t);
  for (const x of ['NullPointerException: blad', 'sodium 0.6.13+mc1.21.4', 'net.minecraft@1.21.4', '~\\AppData']) a.ok(t.includes(x), x + '\n' + t);
});
test('długi log zostawia koniec', () => { const t = oczyscLog('x'.repeat(50) + '\n' + 'wiersz\n'.repeat(20000) + 'koniec', { dom: '/root', kto: 'x' }); a.ok(t.length <= 60000 && t.endsWith('koniec') && t.startsWith('wiersz')); });
test('zgłoszenie: krótki opis i odpowiedź serwera', async () => {
  await a.rejects(zglos({ opis: 'nie' }), /jednym zdaniu/); let w; a.equal(await zglos({ opis: 'gra się zamyka po starcie', kontakt: 'x', log: 'l', dane: { mc: '1.21.1' } }, async (u, o) => { w = JSON.parse(o.body); return Response.json({ ok: true, numer: 'ABC' }); }), 'ABC'); a.equal(w.dane.mc, '1.21.1');
  await a.rejects(zglos({ opis: 'gra się zamyka po starcie' }, async () => new Response('', { status: 404 })), /Discordzie/);
});
test('ustawienia klipów z gry są sprawdzane', () => { const M = require('module'), o = M._load; M._load = (n, ...r) => n === 'electron' ? {} : o(n, ...r); const { oczysc } = require('../klipy'); M._load = o; a.deepEqual(oczysc({ wl: true, sek: 30, klawisz: 'key.keyboard.f9', jakosc: 'wysoka', dom: 'x' }), { wl: true, sek: 30, klawisz: 'key.keyboard.f9', jakosc: 'wysoka' }); a.deepEqual(oczysc({ wl: 'tak', sek: 9999, klawisz: '../x', jakosc: 4 }), {}); });
