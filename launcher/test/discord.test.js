const { test } = require('node:test'), a = require('node:assert/strict'), net = require('net'), fs = require('fs'), os = require('os'), path = require('path');
const { discord, ramka } = require('../discord');
const ID = '123456789012345678', czekaj = async (f, ms = 3000) => { for (const k = Date.now() + ms; !f(); await new Promise(r => setTimeout(r, 10))) if (Date.now() > k) throw new Error('za długo'); };
const udawany = (d, odp = () => ({ op: 1, x: { evt: 'READY' } })) => { const l = [], gn = new Set(), s = net.createServer(g => { gn.add(g); let b = Buffer.alloc(0); g.on('error', () => {}); g.on('data', x => { b = Buffer.concat([b, x]); while (b.length >= 8 && b.length >= 8 + b.readUInt32LE(4)) { const n = b.readUInt32LE(4), m = { op: b.readUInt32LE(0), ...JSON.parse(b.subarray(8, 8 + n)) }; b = b.subarray(8 + n); l.push(m); if (m.op === 0) { const r = ramka(odp().op, odp().x); g.write(r.subarray(0, 5)); setTimeout(() => g.write(r.subarray(5)), 5); } } }); }); s.listen(path.join(d, 'discord-ipc-1')); return { l, zamknij: () => { gn.forEach(g => g.destroy()); s.close(); } }; };
const win = { skip: process.platform === 'win32' }, dom = () => process.env.XDG_RUNTIME_DIR = fs.mkdtempSync(os.tmpdir() + '/fhd-');

test('status pojawia się przy starcie gry, znika po wyjściu i wraca po restarcie Discorda', win, async () => {
  const d = dom(), D = discord({ coIle: 30 }); D.ustaw(ID); D.start('1.21.11'); await new Promise(r => setTimeout(r, 60)); // Discord jeszcze wyłączony
  let s = udawany(d); await czekaj(() => s.l.length === 2);
  a.equal(s.l[0].client_id, ID); a.equal(s.l[1].cmd, 'SET_ACTIVITY'); a.equal(s.l[1].args.activity.details, 'Minecraft 1.21.11'); const od = s.l[1].args.activity.timestamps.start;
  s.zamknij(); await new Promise(r => setTimeout(r, 60)); s = udawany(d); await czekaj(() => s.l.length === 2); a.equal(s.l[1].args.activity.timestamps.start, od);
  D.log('[Render thread/INFO]: Connecting to play.example.pl, 25565'); await czekaj(() => s.l.length === 3); a.equal(s.l[2].args.activity.state, 'Gra na serwerze'); a.ok(!JSON.stringify(s.l[2]).includes('example')); D.menu(true); D.stop(); await czekaj(() => s.l.length >= 4); a.match(s.l.at(-1).args.activity.details, /launcherze/); D.menu(false); await czekaj(() => s.l.at(-1).args.activity === null); s.zamknij();
});
test('wyłączony status nie łączy się z Discordem, a złe ID daje jasny błąd', win, async () => {
  const d = dom(), bl = [], s = udawany(d, () => ({ op: 2, x: { code: 4000, message: 'Invalid Client ID' } })), D = discord({ coIle: 20, na: b => bl.push(b) });
  D.ustaw('abc'); D.start('1.21.1'); await new Promise(r => setTimeout(r, 80)); a.equal(s.l.length, 0);
  D.ustaw(ID); await czekaj(() => bl.length); a.match(bl[0], /nie przyjął/); await new Promise(r => setTimeout(r, 80)); a.equal(s.l.length, 1); s.zamknij();
});
