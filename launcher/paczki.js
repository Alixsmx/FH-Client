// Paczki modów (.mrpack): czytanie, bezpieczne rozpakowanie i zapisywanie. To zwykły zip ze spisem plików w środku.
const zlib = require('zlib');
/** Pliki w zipie: nazwa -> funkcja, która zwraca zawartość. */
function otworzZip(b) {
  let k = b.length - 22; const m = new Map(); while (k >= 0 && b.readUInt32LE(k) !== 0x06054b50) k--; if (k < 0) throw new Error('To nie jest paczka .mrpack albo plik jest uszkodzony');
  for (let p = b.readUInt32LE(k + 16), i = b.readUInt16LE(k + 10); i-- && p + 46 <= b.length;) { const n = b.readUInt16LE(p + 28), metoda = b.readUInt16LE(p + 10), d = b.readUInt32LE(p + 20), l = b.readUInt32LE(p + 42), nz = b.toString('utf8', p + 46, p + 46 + n); if (!nz.endsWith('/')) m.set(nz, () => { const s = l + 30 + b.readUInt16LE(l + 26) + b.readUInt16LE(l + 28), x = b.subarray(s, s + d); return metoda ? zlib.inflateRawSync(x, { maxOutputLength: 1 << 30 }) : Buffer.from(x); }); p += 46 + n + b.readUInt16LE(p + 30) + b.readUInt16LE(p + 32); }
  return m;
}
/** Zip z listy [nazwa, zawartość]. */
function zrobZip(l) {
  const cz = [], spis = []; let poz = 0;
  for (const [n, d] of l) { const nz = Buffer.from(n), dane = Buffer.from(d), x = zlib.deflateRawSync(dane), g = Buffer.alloc(26); g.writeUInt16LE(20, 0); g.writeUInt16LE(0x800, 2); g.writeUInt16LE(8, 4); g.writeUInt16LE(0x21, 8); g.writeUInt32LE(zlib.crc32(dane), 10); g.writeUInt32LE(x.length, 14); g.writeUInt32LE(dane.length, 18); g.writeUInt16LE(nz.length, 22); const s = Buffer.alloc(46); s.writeUInt32LE(0x02014b50, 0); s.writeUInt16LE(20, 4); g.copy(s, 6); s.writeUInt32LE(poz, 42); cz.push(Buffer.from('PK\x03\x04'), g, nz, x); spis.push(s, nz); poz += 30 + nz.length + x.length; }
  const s = Buffer.concat(spis), k = Buffer.alloc(22); k.writeUInt32LE(0x06054b50, 0); k.writeUInt16LE(l.length, 8); k.writeUInt16LE(l.length, 10); k.writeUInt32LE(s.length, 12); k.writeUInt32LE(poz, 16); return Buffer.concat([...cz, s, k]);
}
/** Ścieżka z paczki. Nic nie może wyjść poza folder profilu ani być programem. */
function droga(n) {
  const c = String(n).replace(/\\/g, '/').split('/'); if (!n || c.some(x => !x || x === '.' || x === '..' || /[<>:"|?*\x00-\x1f]/.test(x) || /[. ]$/.test(x)) || /\.(exe|bat|cmd|com|scr|ps1|vbs|msi|lnk|dll)$/i.test(n)) return null; return c.join('/');
}
const HOSTY = new Set(['cdn.modrinth.com', 'github.com', 'raw.githubusercontent.com', 'gitlab.com']);
function czytajPaczke(b) {
  const z = otworzZip(b), i = z.get('modrinth.index.json'); if (!i) throw new Error('W tym pliku nie ma paczki modów z Modrintha'); const s = JSON.parse(i().toString('utf8')), d = s.dependencies ?? {}; if (s.game && s.game !== 'minecraft') throw new Error('To nie jest paczka do Minecrafta');
  const [platforma, wersja] = [['fabric', 'fabric-loader'], ['quilt', 'quilt-loader'], ['neoforge', 'neoforge'], ['forge', 'forge']].map(([p, k]) => [p, d[k]]).find(x => x[1]) ?? ['vanilla', null]; if (!d.minecraft) throw new Error('Paczka nie mówi, na jaką jest wersję Minecrafta');
  const pliki = (s.files ?? []).filter(f => f.env?.client !== 'unsupported').map(f => { const g = droga(f.path), url = (f.downloads ?? []).find(u => { try { const x = new URL(u); return x.protocol === 'https:' && HOSTY.has(x.host); } catch { return false; } }); if (!g || !url || !/^[0-9a-f]{128}$/.test(f.hashes?.sha512 ?? '')) throw new Error('Paczka ma plik, któremu nie można zaufać: ' + f.path); return { droga: g, url, sha512: f.hashes.sha512, rozmiar: f.fileSize ?? 0 }; });
  const dodatki = []; for (const f of ['overrides/', 'client-overrides/']) for (const [n, x] of z) if (n.startsWith(f)) { const g = droga(n.slice(f.length)); if (g) dodatki.push([g, x]); } return { nazwa: String(s.name ?? 'Paczka').slice(0, 40), wydanie: s.versionId, mc: d.minecraft, platforma, wersja, pliki, dodatki };
}
module.exports = { otworzZip, zrobZip, droga, czytajPaczke };
