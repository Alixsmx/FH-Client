// Prawdziwe mody z Modrintha na każdej wersji, także z Turbo NVIDIA: po dopasowaniu żaden nie może wykluczać innego.
const { rdzen } = require('../rdzen'), { konflikty, opis } = require('../zgodnosc'), fs = require('fs'), os = require('os'), path = require('path');
(async () => {
  let zle = 0; { // gotowe zestawy: każdy mod istnieje i pasuje do popularnych wersji
    const l = [...new Set(require('../ui/zestawy').flatMap(z => z[3]))], R = rdzen({ dom: os.tmpdir(), minecraft: os.tmpdir(), mody: os.tmpdir() }); for (const s of l) for (const mc of ['1.21.1', '1.21.8', '1.21.11']) { const r = await fetch(`https://api.modrinth.com/v2/project/${s}/version?loaders=[%22fabric%22]&game_versions=[%22${mc}%22]`), w = r.ok ? (await r.json()).length : r.status; if (!w || !r.ok) { console.log('ZESTAW', s, mc, r.ok ? 'brak wersji' : w); if (!r.ok) zle++; } } console.log('ZESTAWY sprawdzone', l.length);
  }
  for (const mc of process.argv.slice(2)) {
    const d = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-')), R = rdzen({ dom: d, minecraft: d, mody: d }), { profil: p } = await R.utworz({ mc }), f = path.join(R.folder(p.id), 'mods');
    const spr = n => { const l = R.zawartosc(p.id).filter(x => x.typ === 'mod'), k = konflikty(l.filter(x => x.wlaczony).map(x => ({ ...x, sciezka: path.join(f, x.plik) })), { minecraft: mc, java: '21', fabricloader: p.loader }); const w = l.map(x => (x.wlaczony ? '' : '-') + x.plik); console.log(k.length ? 'ŹLE' : 'OK ', mc, n, '\n   ', w.join('\n    ')); for (const x of k) { zle++; console.log('  KONFLIKT', x.kto.plik, '->', x.z?.plik ?? x.czego); } };
    await R.przedStartem(p.id); spr('zwykły'); const zwykle = R.zawartosc(p.id).filter(x => x.wlaczony).map(x => x.plik).join(); try { console.log('  turbo:', await R.turbo(p.id, true)); } catch (e) { console.log('  turbo:', e.message); } spr('turbo'); await R.aktualizuj(p.id); spr('Aktualizuj'); await R.przedStartem(p.id); spr('przed startem');
    // Profil zepsuty tak jak w 1.4.0: samo Nvidium z tym, co pociągnie, bez dopasowania.
    try { await R.instaluj(p.id, 'nvidium', 'mod'); } catch { continue; } console.log('  naprawa:', (await R.przedStartem(p.id)).uwagi); spr('po naprawie');
    if (mc === '1.21.1') { const po = R.zawartosc(p.id).filter(x => x.wlaczony).map(x => x.plik).join(); if (po !== zwykle) { zle++; console.log('  ŹLE, inne mody niż na początku'); }
      await R.maks(p.id, true); await R.instaluj(p.id, 'nvidium', 'mod'); spr('zepsuty z MAX FPS'); const psute = zle; zle = 0; console.log('  naprawa:', (await R.przedStartem(p.id)).uwagi); spr('po naprawie z MAX FPS'); if (!psute || R.zawartosc(p.id).some(x => x.wlaczony && /^(iris|entity_tex)/.test(x.plik))) { zle++; console.log('  ŹLE, próba niczego nie zepsuła albo Iris wrócił'); }
      await R.maks(p.id, false); await R.przedStartem(p.id); spr('po wyłączeniu MAX FPS'); if (R.zawartosc(p.id).filter(x => x.wlaczony).map(x => x.plik).join() !== zwykle) { zle++; console.log('  ŹLE, mody nie wróciły'); } }
  }
  process.exit(zle ? 1 : 0);
})().catch(e => { console.error(e); process.exit(1); });
