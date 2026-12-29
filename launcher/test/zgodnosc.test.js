const { test } = require('node:test'), a = require('node:assert'), fs = require('fs'), os = require('os'), path = require('path'), { konflikty, pasuje } = require('../zgodnosc');
const zip = o => { const n = Buffer.from('fabric.mod.json'), t = Buffer.from(JSON.stringify(o)), l = Buffer.alloc(30), c = Buffer.alloc(46), e = Buffer.alloc(22); l.writeUInt32LE(0x04034b50); l.writeUInt16LE(n.length, 26); c.writeUInt32LE(0x02014b50); c.writeUInt32LE(t.length, 20); c.writeUInt16LE(n.length, 28); e.writeUInt32LE(0x06054b50); e.writeUInt16LE(1, 10); e.writeUInt32LE(30 + n.length + t.length, 16); return Buffer.concat([l, n, t, c, n, e]); };
test('zakresy wersji jak w Fabricu', () => {
  for (const [v, z, w] of [['1.8.1+mc1.21.3', '<1.8.7', true], ['1.8.14-beta.1', '<1.8.7', false], ['1.8.14-beta.1', '<1.8.14', true], ['0.6.13', '0.6.x', true], ['0.7.0', '0.6.x', false], ['1.2.3', '>=1.0 <2', true], ['1.2.3', ['<1', '>=1.2'], true], ['1.4.0', '~1.3.0', false], ['2.0', '^1.2', false], ['5', '*', true]]) a.equal(pasuje(v, z), w, `${v} ${z}`);
});
test('wykrywa wykluczające się mody', () => {
  const d = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-')), m = (n, o) => { const s = path.join(d, n); fs.writeFileSync(s, zip(o)); return { sciezka: s, plik: n }; };
  const s = m('s.jar', { id: 'sodium', version: '0.6.13+mc1.21.3', breaks: { iris: '<1.8.7' } }), i = m('i.jar', { id: 'iris', version: '1.8.1' }), j = m('j.jar', { id: 'iris', version: '1.8.8', depends: { sodium: '0.6.x', minecraft: '*' } });
  a.equal(konflikty([s, i])[0].z.plik, 'i.jar'); a.equal(konflikty([s, j]).length, 0); fs.writeFileSync(path.join(d, 'x.jar'), 'śmieci'); a.equal(konflikty([s, { sciezka: path.join(d, 'x.jar') }]).length, 0);
});
