// Serwery na własnym komputerze: pobiera serwer z Mojang albo Fabric, pilnuje go i pokazuje konsolę.
const fs = require('fs'), fsp = fs.promises, path = require('path'), crypto = require('crypto'), net = require('net'), { spawn } = require('child_process'), { linie } = require('./gra');
const MODY = ['fabric-api', 'lithium', 'ferrite-core', 'krypton'], FABRIC = 'https://meta.fabricmc.net/v2/versions';
const czytaj = (p, b) => { try { return JSON.parse(fs.readFileSync(p, 'utf8')); } catch { return b; } };

function serwery({ dom, S, mod, na = () => {}, postep = () => {} }) {
  const D = path.join(dom, 'serwery'), PLIK = path.join(D, 'serwery.json'), dziala = new Map(), gdzie = id => path.join(D, id);
  const lista = () => czytaj(PLIK, []), zapisz = l => { fs.mkdirSync(D, { recursive: true }); fs.writeFileSync(PLIK + '.tmp', JSON.stringify(l, null, 1)); fs.renameSync(PLIK + '.tmp', PLIK); }, znajdz = id => { const s = lista().find(s => s.id === id); if (!s) throw new Error('Nie ma takiego serwera'); return s; };
  const stan = () => lista().map(s => ({ ...s, stan: dziala.get(s.id)?.stan ?? 'stoi', adres: dziala.get(s.id)?.adres ?? null, gracze: [...(dziala.get(s.id)?.gracze ?? [])] }));
  const wlasciwosci = (id, z) => { const p = path.join(gdzie(id), 'server.properties'); let l = []; try { l = fs.readFileSync(p, 'utf8').split(/\r?\n/).filter(Boolean); } catch {} for (const [k, v] of Object.entries(z)) { const w = `${k}=${String(v).replace(/[\r\n]/g, ' ')}`, i = l.findIndex(x => x.startsWith(k + '=')); if (i < 0) l.push(w); else l[i] = w; } fs.writeFileSync(p, l.join('\n') + '\n'); };

  /** regulamin: zgoda gracza na EULA Minecrafta, bez niej serwera nie tworzymy. */
  async function utworz({ nazwa, mc, ram = 2048, znajomi = true, regulamin, tryb = 'survival', graczy = 10 }) {
    if (regulamin !== true) throw new Error('Serwer wymaga zgody na regulamin Minecrafta (EULA)'); nazwa = String(nazwa ?? '').trim().slice(0, 32) || 'Mój serwer';
    const id = crypto.randomBytes(5).toString('hex'), d = gdzie(id); await fsp.mkdir(path.join(d, 'mods'), { recursive: true });
    try {
      postep({ tekst: 'Pobieram serwer', ile: .1 }); const v = (await S.manifest()).versions.find(v => v.id === mc); if (!v) throw new Error('Nie ma takiej wersji'); const o = await S.json(v.url); if (!o.downloads?.server) throw new Error(`Minecraft ${mc} nie ma serwera do pobrania`);
      const f = await S.json(`${FABRIC}/loader/${encodeURIComponent(mc)}`).catch(() => []), l = (f.find?.(x => x.loader.stable) ?? f[0])?.loader.version; let fabric = false;
      if (l) { const i = (await S.json(`${FABRIC}/installer`)).find(x => x.stable).version; await S.sciagnij(`${FABRIC}/loader/${encodeURIComponent(mc)}/${l}/${i}/server/jar`, path.join(d, 'serwer.jar')); await S.sciagnij(o.downloads.server.url, path.join(d, 'server.jar'), o.downloads.server.sha1); fabric = true; } else await S.sciagnij(o.downloads.server.url, path.join(d, 'serwer.jar'), o.downloads.server.sha1);
      if (fabric) for (const [n, s] of [...MODY, ...(znajomi ? ['e4mc'] : [])].entries()) { postep({ tekst: 'Mody serwera: ' + s, ile: .4 + n * .1 }); await mod(s, mc, path.join(d, 'mods')).catch(() => {}); }
      fs.writeFileSync(path.join(d, 'eula.txt'), 'eula=true\n'); wlasciwosci(id, { motd: nazwa, 'max-players': Math.min(100, Math.max(1, +graczy || 10)), gamemode: ['survival', 'creative', 'adventure'].includes(tryb) ? tryb : 'survival', 'online-mode': true, 'view-distance': 10, 'simulation-distance': 6 });
      const s = { id, nazwa, mc, ram, fabric, znajomi: znajomi && fabric, java: o.javaVersion?.component }; zapisz([...lista(), s]); return s;
    } catch (e) { await fsp.rm(d, { recursive: true, force: true }); throw e; } finally { postep(null); }
  }
  const wolny = async p => { for (; p < 25665; p++) if (await new Promise(ok => { const s = net.createServer().once('error', () => ok(false)).once('listening', () => s.close(() => ok(true))).listen(p); })) return p; throw new Error('Brak wolnego portu'); };
  async function start(id) {
    const s = znajdz(id); if (dziala.has(id)) return; const w = { stan: 'startuje', gracze: new Set(), adres: null }; dziala.set(id, w);
    try {
      const port = await wolny(25565); wlasciwosci(id, { 'server-port': port }); w.port = port; let java = await S.java(s.java); if (process.platform === 'win32') java = java.replace(/javaw\.exe$/, 'java.exe'); postep(null);
      const p = w.p = spawn(java, [`-Xmx${s.ram}M`, `-Xms${Math.min(1024, s.ram)}M`, '-XX:+UseG1GC', '-XX:+ParallelRefProcEnabled', '-XX:MaxGCPauseMillis=100', '-jar', 'serwer.jar', 'nogui'], { cwd: gdzie(id), windowsHide: true });
      const l = t => { na('log', { id, t }); let m; if (/]: Done \(/.test(t)) { w.stan = 'dziala'; w.adres ??= `localhost:${port}`; na('stan'); } if (m = adresZ(t)) { w.adres = m; na('stan'); } if (m = /]: (\w{2,16}) joined the game/.exec(t)) { w.gracze.add(m[1]); na('stan'); } if (m = /]: (\w{2,16}) left the game/.exec(t)) { w.gracze.delete(m[1]); na('stan'); } };
      linie(p.stdout, l); linie(p.stderr, l); p.on('error', e => { na('log', { id, t: '[ERROR] ' + e.message }); dziala.delete(id); na('stan'); }); p.on('exit', k => { dziala.delete(id); na('log', { id, t: k ? `[ERROR] Serwer zatrzymał się z błędem ${k}` : 'Serwer wyłączony' }); na('stan'); }); na('stan');
    } catch (e) { dziala.delete(id); throw e; }
  }
  const polecenie = (id, t) => { const w = dziala.get(id); if (!w?.p) throw new Error('Serwer jest wyłączony'); w.p.stdin.write(String(t).replace(/[\r\n]+/g, ' ').slice(0, 256) + '\n'); };
  const stop = id => { const w = dziala.get(id); if (!w?.p) return; w.stan = 'zatrzymuje'; na('stan'); polecenie(id, 'stop'); setTimeout(() => dziala.get(id) === w && w.p.kill(), 30000).unref(); };
  const stopWszystkie = () => Promise.all([...dziala].map(([id, w]) => new Promise(ok => { if (!w.p) return ok(); w.p.once('exit', ok); stop(id); setTimeout(ok, 15000); })));
  const zmien = (id, z) => { const l = lista(), s = l.find(s => s.id === id); if (!s) throw new Error('Nie ma takiego serwera'); if (Number.isInteger(z.ram)) s.ram = Math.min(32768, Math.max(1024, z.ram)); zapisz(l); return s; };
  const usun = async id => { znajdz(id); if (dziala.has(id)) throw new Error('Najpierw zatrzymaj serwer'); await fsp.rm(gdzie(id), { recursive: true, force: true }); zapisz(lista().filter(s => s.id !== id)); };
  return { lista: stan, utworz, start, stop, stopWszystkie, polecenie, zmien, usun, folder: id => (znajdz(id), gdzie(id)) };
}
// Adres gracza to nazwa.region.e4mc.link; natives.e4mc.link i adresy po https to serwery samego moda.
const adresZ = t => (/Domain assigned: ([\w.-]+\w)/.exec(t) ?? /(?<![\w./-])([\w-]+\.[\w-]+\.e4mc\.link)\b/.exec(t))?.[1] ?? null;
module.exports = { serwery };
