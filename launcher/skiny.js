// Własna szafa ze skinami: pliki PNG i opis w folderze programu.
const fs = require('fs'), path = require('path'), crypto = require('crypto');
function skiny(dom) {
  const D = path.join(dom, 'skiny'), P = path.join(D, 'skiny.json'), czytaj = () => { try { return JSON.parse(fs.readFileSync(P, 'utf8')); } catch { return []; } }, zapisz = l => { fs.mkdirSync(D, { recursive: true }); fs.writeFileSync(P + '.tmp', JSON.stringify(l)); fs.renameSync(P + '.tmp', P); }, plik = id => { if (!/^[0-9a-f]{16}$/.test(id)) throw new Error('Nie ma takiego skina'); return path.join(D, id + '.png'); };
  function sprawdz(b) { if (b.length > 200000 || b.length < 33 || b.readUInt32BE(0) !== 0x89504e47 || b.toString('latin1', 12, 16) !== 'IHDR') throw new Error('Skin musi być plikiem PNG'); const w = b.readUInt32BE(16), h = b.readUInt32BE(20); if (w !== 64 || (h !== 64 && h !== 32)) throw new Error(`Skin musi mieć 64×64 piksele, a ten ma ${w}×${h}`); }
  const lista = () => czytaj().flatMap(s => { try { return [{ ...s, obraz: 'data:image/png;base64,' + fs.readFileSync(plik(s.id)).toString('base64') }]; } catch { return []; } });
  function dodaj(b, nazwa, smukly = false) { sprawdz(b); const id = crypto.createHash('sha256').update(b).digest('hex').slice(0, 16); fs.mkdirSync(D, { recursive: true }); fs.writeFileSync(plik(id), b); const l = czytaj().filter(s => s.id !== id), s = { id, nazwa: String(nazwa).slice(0, 24) || 'Skin', smukly: !!smukly }; zapisz([s, ...l]); return s; }
  const zmien = (id, z) => { const l = czytaj(), s = l.find(s => s.id === id); if (!s) throw new Error('Nie ma takiego skina'); if (typeof z.smukly === 'boolean') s.smukly = z.smukly; zapisz(l); }, usun = id => { fs.rmSync(plik(id), { force: true }); zapisz(czytaj().filter(s => s.id !== id)); }, wez = id => { const s = czytaj().find(s => s.id === id); if (!s) throw new Error('Nie ma takiego skina'); return { ...s, png: fs.readFileSync(plik(id)) }; };
  return { lista, dodaj, zmien, usun, wez };
}
module.exports = { skiny };
