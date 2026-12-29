// Prawdziwe mody z Modrintha na każdej wersji, także z Turbo NVIDIA: po dopasowaniu żaden nie może wykluczać innego.
const { rdzen } = require('../rdzen'), { konflikty, opis } = require('../zgodnosc'), fs = require('fs'), os = require('os'), path = require('path');
(async () => {
  let zle = 0; for (const mc of process.argv.slice(2)) {
    const d = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-')), R = rdzen({ dom: d, minecraft: d, mody: d }), { profil: p } = await R.utworz({ mc }), f = path.join(R.folder(p.id), 'mods');
    const spr = n => { const l = R.zawartosc(p.id).filter(x => x.typ === 'mod'), k = konflikty(l.filter(x => x.wlaczony).map(x => ({ ...x, sciezka: path.join(f, x.plik) })), { minecraft: mc, java: '21', fabricloader: p.loader }); const w = l.map(x => (x.wlaczony ? '' : '-') + x.plik); console.log(k.length ? 'ŹLE' : 'OK ', mc, n, '\n   ', w.join('\n    ')); for (const x of k) { zle++; console.log('  KONFLIKT', x.kto.plik, '->', x.z?.plik ?? x.czego); } };
    spr('zwykły'); try { console.log('  turbo:', await R.turbo(p.id, true)); } catch (e) { console.log('  turbo:', e.message); } spr('turbo');
    await R.aktualizuj(p.id); spr('turbo po Aktualizuj, przed startem'); if (R.przedStartem) { await R.przedStartem(p.id); spr('turbo przed startem'); }
  }
  process.exit(zle ? 1 : 0);
})().catch(e => { console.error(e); process.exit(1); });
