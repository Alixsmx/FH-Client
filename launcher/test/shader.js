// Pobiera shader z Modrintha do gry testowej: node test/shader.js complementary-unbound r5.10.1
const fs = require('fs'), path = require('path');
(async () => {
  const [, , projekt, wersja = ''] = process.argv, w = await (await fetch(`https://api.modrinth.com/v2/project/${projekt}/version`, { headers: { 'User-Agent': 'FH-Client test' } })).json();
  const v = w.find(x => x.version_number.includes(wersja)) ?? w[0], p = v.files.find(x => x.primary) ?? v.files[0], d = path.join(__dirname, '../../mod/run/shaderpacks'); fs.mkdirSync(d, { recursive: true });
  for (const n of fs.readdirSync(d)) fs.rmSync(path.join(d, n), { recursive: true }); fs.writeFileSync(path.join(d, p.filename), Buffer.from(await (await fetch(p.url)).arrayBuffer())); console.log('shader', v.version_number, p.filename);
})().catch(e => { console.error(e); process.exit(1); });
