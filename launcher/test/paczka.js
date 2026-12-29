// Wkłada prawdziwą paczkę FPS do gry testowej: node test/paczka.js 1.21.1
const { rdzen } = require('../rdzen'), fs = require('fs'), os = require('os'), path = require('path');
(async () => {
  const d = fs.mkdtempSync(path.join(os.tmpdir(), 'fh-')), R = rdzen({ dom: d, minecraft: d, mody: d }), w = await R.utworz({ mc: process.argv[2] }), z = path.join(R.folder(w.profil.id), 'mods'), c = path.join(__dirname, '../../mod/run/mods'); fs.mkdirSync(c, { recursive: true });
  for (const n of fs.readdirSync(z)) if (!n.startsWith('fabric-api')) fs.copyFileSync(path.join(z, n), path.join(c, n)); console.log('brak dla', process.argv[2] + ':', w.brak.join(', ') || 'nic');
})();
