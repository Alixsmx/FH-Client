// Sprawdza, czy zainstalowane mody się nie wykluczają: czyta "breaks" i "depends" z fabric.mod.json w plikach .jar.
const fs = require('fs'), zlib = require('zlib'), pamiec = new Map();

function zZipa(b, nazwa) {
  let k = b.length - 22; while (k >= 0 && b.readUInt32LE(k) !== 0x06054b50) k--; if (k < 0) return null;
  for (let p = b.readUInt32LE(k + 16), i = b.readUInt16LE(k + 10); i--;) {
    const n = b.readUInt16LE(p + 28), d = b.readUInt32LE(p + 20);
    if (b.toString('utf8', p + 46, p + 46 + n) === nazwa) { const l = b.readUInt32LE(p + 42), s = l + 30 + b.readUInt16LE(l + 26) + b.readUInt16LE(l + 28), x = b.subarray(s, s + d); return b.readUInt16LE(p + 10) ? zlib.inflateRawSync(x) : x; }
    p += 46 + n + b.readUInt16LE(p + 30) + b.readUInt16LE(p + 32);
  }
  return null;
}
/** Nazwy plików w paczce, bez rozpakowywania. */
function spis(b) { let k = b.length - 22; while (k >= 0 && b.readUInt32LE(k) !== 0x06054b50) k--; if (k < 0) return []; const w = []; for (let p = b.readUInt32LE(k + 16), i = b.readUInt16LE(k + 10); i-- && p + 46 <= b.length;) { const n = b.readUInt16LE(p + 28); w.push(b.toString('utf8', p + 46, p + 46 + n)); p += 46 + n + b.readUInt16LE(p + 30) + b.readUInt16LE(p + 32); } return w; }
/** Mod, shader czy paczka zasobów, a przy modzie: na jakie platformy. */
function coToJest(sciezka) {
  let l; try { l = new Set(spis(fs.readFileSync(sciezka))); } catch { l = new Set(); } const loadery = [['fabric', 'fabric.mod.json'], ['quilt', 'quilt.mod.json'], ['neoforge', 'META-INF/neoforge.mods.toml'], ['forge', 'META-INF/mods.toml'], ['forge', 'mcmod.info']].filter(([, n]) => l.has(n)).map(([x]) => x);
  if (loadery.length) return { typ: 'mod', loadery: [...new Set(loadery)] }; for (const n of l) if (/^([^/]+\/)?shaders\//.test(n)) return { typ: 'shader', loadery: [] }; return { typ: l.has('pack.mcmeta') ? 'resourcepack' : null, loadery: [] };
}
function opis(sciezka) {
  const s = fs.statSync(sciezka), k = `${sciezka}:${s.size}:${s.mtimeMs}`; if (!pamiec.has(k)) { let o = null; try { o = JSON.parse(zZipa(fs.readFileSync(sciezka), 'fabric.mod.json').toString().replace(/[\x00-\x1f]+/g, ' ')); } catch {} pamiec.set(k, o); } return pamiec.get(k);
}

/** Nazwa i obrazek zapisane w samym pliku moda albo paczki, gdy nie ma go na Modrincie. */
const karty = new Map();
function wizytowka(sciezka) {
  const st = fs.statSync(sciezka), k = `${sciezka}:${st.size}:${st.mtimeMs}`; if (karty.has(k)) return karty.get(k); const w = { tytul: null, ikona: null }; try {
    const b = fs.readFileSync(sciezka), tekst = n => zZipa(b, n)?.toString('utf8') ?? '', f = tekst('fabric.mod.json'), q = f ? '' : tekst('quilt.mod.json'), t = f || q ? '' : tekst('META-INF/neoforge.mods.toml') || tekst('META-INF/mods.toml'); let i = null;
    if (f || q) { const o = JSON.parse((f || q).replace(/[\x00-\x1f]+/g, ' ')), m = f ? o : { name: o.quilt_loader?.metadata?.name, icon: o.quilt_loader?.metadata?.icon }; w.tytul = m.name; i = typeof m.icon === 'object' && m.icon ? Object.values(m.icon).at(-1) : m.icon; } else if (t) { w.tytul = /^\s*displayName\s*=\s*["'](.+?)["']/m.exec(t)?.[1]; i = /^\s*logoFile\s*=\s*["'](.+?)["']/m.exec(t)?.[1]; } else i = 'pack.png';
    const g = i && zZipa(b, String(i).replace(/^\.?\//, '')); if (g && g.length < 400000 && g.readUInt32BE(0) === 0x89504e47) w.ikona = 'data:image/png;base64,' + g.toString('base64');
  } catch {} if (karty.size > 400) karty.clear(); karty.set(k, w); return w;
}

const rozbij = v => { const [r, ...p] = String(v).split('+')[0].split('-'); return { l: r.split('.').map(x => /^\d+$/.test(x) ? +x : x), p: p.length ? p.join('-') : null }; };
function porownaj(a, b) {
  const x = rozbij(a), y = rozbij(b); for (let i = 0; i < Math.max(x.l.length, y.l.length); i++) { const d = (x.l[i] ?? 0) - (y.l[i] ?? 0); if (d) return d; }
  if (x.p === y.p) return 0; if (x.p === null) return 1; if (y.p === null) return -1; return x.p.localeCompare(y.p, 'en', { numeric: true });
}
function pasuje(v, z) {
  if (Array.isArray(z)) return z.some(q => pasuje(v, q));
  return String(z).trim().split(/\s+/).every(w => {
    if (!w || w === '*') return true; const [, op, r] = /^(>=|<=|>|<|=|~|\^)?(.*)$/.exec(w), l = rozbij(r).l, c = porownaj(v, r);
    if (l.some(q => /^[x*]$/i.test(q))) { const m = rozbij(v).l; return l.every((q, i) => /^[x*]$/i.test(q) || (m[i] ?? 0) === q); }
    if (op === '>=') return c >= 0; if (op === '<=') return c <= 0; if (op === '>') return c > 0; if (op === '<') return c < 0;
    if (op === '~') return c >= 0 && rozbij(v).l[0] === l[0] && (l.length < 2 || rozbij(v).l[1] === l[1]); if (op === '^') return c >= 0 && rozbij(v).l[0] === l[0];
    return c === 0;
  });
}
/** Pary, przez które Fabric nie włączy gry. srodowisko: wersje samej gry, np. { minecraft: '1.21.1' }. */
function konflikty(mody, srodowisko = {}) {
  const l = mody.map(m => ({ m, o: opis(m.sciezka) })).filter(x => x.o?.id), id = new Map(l.map(x => [x.o.id, x])), w = [];
  for (const x of l) {
    for (const [k, z] of Object.entries(x.o.breaks ?? {})) { const y = id.get(k); if (y && y !== x && pasuje(y.o.version, z)) w.push({ kto: x.m, z: y.m }); }
    for (const [k, z] of Object.entries(x.o.depends ?? {})) { const y = id.get(k); if (y && y !== x && !pasuje(y.o.version, z)) w.push({ kto: x.m, z: y.m }); else if (!y && k === 'minecraft' && srodowisko.minecraft && !pasuje(srodowisko.minecraft, z)) w.push({ kto: x.m, z: null, czego: 'Minecraft ' + z }); }
  }
  return w;
}
module.exports = { opis, konflikty, pasuje, porownaj, coToJest, wizytowka };
