// Udawany internet do testów: Mojang, Fabric i Modrinth z prawdziwym kształtem odpowiedzi.
const crypto = require('crypto'); const plik = n => Buffer.from('jar ' + n), sha = b => crypto.createHash('sha512').update(b).digest('hex');
const MODY = [['P7dR8mSH', 'fabric-api', 'Fabric API', 'Biblioteka potrzebna większości modów na Fabric.'], ['AANobbMI', 'sodium', 'Sodium', 'Nowy silnik renderowania, który mocno podnosi FPS-y.'], ['gvQqBUqZ', 'lithium', 'Lithium', 'Szybsza logika gry bez zmiany mechanik.'], ['uXXizFIs', 'ferrite-core', 'FerriteCore', 'Mniejsze zużycie pamięci RAM.'], ['5ZwdcRci', 'immediatelyfast', 'ImmediatelyFast', 'Szybsze rysowanie interfejsu, bytów i tekstu.'], ['NNAgCjsB', 'entityculling', 'EntityCulling', 'Nie rysuje bytów, których i tak nie widać.'], ['YL57xq9U', 'iris', 'Iris', 'Shadery zgodne z Sodium.'], ['AAAAzmod', 'zoom', 'Przykładowy Zoom', 'Przybliżanie obrazu pod klawiszem.']];
module.exports = async (url, o = {}) => {
  const u = new URL(url), d = (x, s = 200) => new Response(typeof x === 'string' || Buffer.isBuffer(x) ? x : JSON.stringify(x), { status: s });
  if (u.host === 'piston-meta.mojang.com') return d({ versions: [...['26.4.1', '26.4', '26.3', '1.21.11', '1.21.10', '1.21.8', '1.21.4', '1.21.1', '1.21', '1.20.4', '1.20.1', '1.19.4', '1.18.2', '1.16.5', '1.14.4', '1.12.2', '1.8.9', '1.7.10'].map(id => ({ id, type: 'release', releaseTime: '2026-01-01' })), { id: '26w51a', type: 'snapshot', releaseTime: '2026-12-16' }] });
  if (u.host === 'meta.fabricmc.net') { if (u.pathname.endsWith('/game')) return d(['26.4.1', '26.4', '26.3', '1.21.11', '1.21.10', '1.21.8', '1.21.4', '1.21.1', '1.21', '1.20.4', '1.20.1', '1.14.4'].map(version => ({ version }))); const [, , , , mc, l] = u.pathname.split('/'); if (l) return d({ id: `fabric-loader-${l}-${mc}`, inheritsFrom: mc, libraries: [] }); return mc === '1.8.9' ? d('brak', 400) : d([{ loader: { version: '0.20.1', stable: true } }]); }
  if (u.host === 'cdn.modrinth.com') { const n = u.pathname.split('/').pop(); return d(n.startsWith('zly') ? Buffer.from('podmieniony') : plik(n)); }
  if (u.host === 'api.mojang.com') return u.pathname.endsWith('/Alix') ? d({ id: 'abc123', name: 'Alix' }) : d('brak', 404);
  if (u.host === 'sessionserver.mojang.com') return d({ id: 'abc123', name: 'Alix', properties: [{ name: 'textures', value: Buffer.from(JSON.stringify({ textures: { SKIN: { url: 'http://textures.minecraft.net/texture/x', metadata: { model: 'slim' } } } })).toString('base64') }] });
  if (u.host === 'textures.minecraft.net') return d(Buffer.from('PNG'));
  if (u.host === 'fhclient.netlify.app') { // ta sama zasada co w nazwy/: nazwa należy do klucza
    const n = u.pathname.split('/').pop(), j = module.exports.nazwy.get(n); if (o.method !== 'PUT') { if (!j) return d({ blad: 'Nie ma takiego serwera' }, 404); const { klucz, ...r } = j; return d(r); }
    const x = JSON.parse(o.body); if (j && j.klucz !== x.klucz) return d({ blad: 'Ta nazwa jest zajęta' }, 409); module.exports.nazwy.set(n, x); return d({ ok: true });
  }
  if (u.host !== 'api.modrinth.com') return d('?', 404);
  const c = u.pathname.split('/').slice(2);
  if (c[0] === 'version_file') return d('brak', 404);
  if (c[0] === 'version' && c[1] !== 'pin') { const [, nr, id] = /^v(\d+)(.+)$/.exec(c[1]) ?? [], m = MODY.find(m => m[0] === id); if (!m) return d('brak', 404); const n = `${m[1]}-${nr}.jar`; return d({ id: c[1], project_id: id, version_number: '1.' + nr, game_versions: ['1.21.1', '1.21.11'], dependencies: [], files: [{ url: 'https://cdn.modrinth.com/data/' + n, filename: n, primary: true, hashes: { sha512: sha(plik(n)) } }] }); }
  if (c[0] === 'version') { const m = MODY.find(m => m[0] === 'AANobbMI'), n = 'sodium-pin.jar'; return d({ id: 'pin', project_id: m[0], version_number: 'pin', game_versions: ['1.21.1'], files: [{ url: 'https://cdn.modrinth.com/data/' + n, filename: n, primary: true, hashes: { sha512: sha(plik(n)) } }] }); }
  if (c[0] === 'search') { const q = u.searchParams.get('query').toLowerCase(), h = MODY.filter(m => m[2].toLowerCase().includes(q)).map(m => ({ project_id: m[0], title: m[2], description: m[3], downloads: 1234567, icon_url: null })); return d({ hits: h, total_hits: h.length }); }
  const m = MODY.find(m => m[0] === c[1] || m[1] === c[1]); if (!m) return d('brak', 404);
  if (c[2] === 'version') { if (m[1] === 'zoom' && u.searchParams.get('game_versions') !== '["1.21.1"]') return d([]); const n = `${m[1]}-${module.exports.nr ?? 1}.jar`; return d([{ id: 'v' + (module.exports.nr ?? 1) + m[0], project_id: m[0], version_number: '1.' + (module.exports.nr ?? 1), version_type: 'release', files: [{ url: 'https://cdn.modrinth.com/data/' + (module.exports.zly === m[1] ? 'zly-' : '') + n, filename: n, primary: true, hashes: { sha512: sha(plik(n)) } }], dependencies: m[1] === 'zoom' ? [{ dependency_type: 'required', project_id: 'P7dR8mSH' }] : m[1] === 'iris' ? [{ dependency_type: 'required', project_id: 'AANobbMI', version_id: 'pin' }] : [] }]); }
  return d({ title: m[2], slug: m[1], icon_url: null, client_side: 'required', server_side: ['sodium', 'iris'].includes(m[1]) ? 'unsupported' : 'optional' });
};
module.exports.nazwy = new Map();
