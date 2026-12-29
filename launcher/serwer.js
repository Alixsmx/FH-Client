// Serwery na własnym komputerze: pobiera serwer z Mojang albo Fabric, pilnuje go i pokazuje konsolę.
const fs = require('fs'), fsp = fs.promises, path = require('path'), crypto = require('crypto'), net = require('net'), { spawn } = require('child_process'), { linie } = require('./gra'), { opis } = require('./zgodnosc'), { slug, adres: pelny } = require('./nazwy');
// Bez Kryptona: gryzie się z e4mc i nikt nie może wejść. SkinsRestorer (komenda /skin) tylko tam, gdzie serwer z nim działa;
// skiny i tak widać wszędzie, bo serwer sprawdza konta premium. Pilnuje tego test/wejscie.js.
const MODY = ['fabric-api', 'lithium', 'ferrite-core'], ZE_SKINAMI = new Set(['1.21.11']), modyDla = mc => ZE_SKINAMI.has(mc) ? [...MODY, 'skinsrestorer'] : MODY, FABRIC = 'https://meta.fabricmc.net/v2/versions';
const czytaj = (p, b) => { try { return JSON.parse(fs.readFileSync(p, 'utf8')); } catch { return b; } };

function serwery({ dom, S, mod, mody: M, nazwy: N, na = () => {}, postep = () => {} }) {
  const D = path.join(dom, 'serwery'), PLIK = path.join(D, 'serwery.json'), dziala = new Map(), gdzie = id => path.join(D, id);
  const lista = () => czytaj(PLIK, []), zapisz = l => { fs.mkdirSync(D, { recursive: true }); fs.writeFileSync(PLIK + '.tmp', JSON.stringify(l, null, 1)); fs.renameSync(PLIK + '.tmp', PLIK); }, znajdz = id => { const s = lista().find(s => s.id === id); if (!s) throw new Error('Nie ma takiego serwera'); return s; };
  const stan = () => lista().map(s => ({ ...s, stan: dziala.get(s.id)?.stan ?? 'stoi', klucz: undefined, adres: dziala.get(s.id)?.adres ?? null, nazwany: dziala.get(s.id)?.nazwany ? pelny(s.adresNazwa) : null, mody: listaModow(s.id), gracze: [...(dziala.get(s.id)?.gracze ?? [])] }));
  const wlasciwosci = (id, z) => { const p = path.join(gdzie(id), 'server.properties'); let l = []; try { l = fs.readFileSync(p, 'utf8').split(/\r?\n/).filter(Boolean); } catch {} for (const [k, v] of Object.entries(z)) { const w = `${k}=${String(v).replace(/[\r\n]/g, ' ')}`, i = l.findIndex(x => x.startsWith(k + '=')); if (i < 0) l.push(w); else l[i] = w; } fs.writeFileSync(p, l.join('\n') + '\n'); };

  // ── Mody dodane przez gracza. Te, których potrzebują znajomi, trafiają na listę do pobrania przy wejściu ──
  const plikModow = id => path.join(gdzie(id), 'fh-mody.json'), listaModow = id => czytaj(plikModow(id), []), zapiszMody = (id, l) => fs.writeFileSync(plikModow(id), JSON.stringify(l, null, 1));
  const folderModa = (id, m) => path.join(gdzie(id), m.serwer ? 'mods' : 'mody-graczy');
  const doZmian = id => { const s = znajdz(id); if (dziala.has(id)) throw new Error('Najpierw wyłącz serwer, potem zmień mody'); if (!s.fabric) throw new Error('Ten serwer jest bez Fabrica, więc nie przyjmie modów'); return s; };
  async function wloz(id, m, wez) {
    const f = folderModa(id, m), l = listaModow(id), stary = l.find(x => m.projekt ? x.projekt === m.projekt : x.plik === m.plik); await fsp.mkdir(f, { recursive: true });
    await wez(path.join(f, m.plik)); if (stary && stary.plik !== m.plik) await fsp.rm(path.join(folderModa(id, stary), stary.plik), { force: true });
    zapiszMody(id, [...l.filter(x => x !== stary), { ...m, id: opis(path.join(f, m.plik))?.id ?? '' }]);
  }
  async function dodajMod(id, projekt) { const s = doZmian(id); try { for (const m of await M.zProjektu(projekt, s.mc)) { if (m.projekt === 'P7dR8mSH') continue; postep({ tekst: 'Pobieram: ' + m.nazwa, ile: .5 }); await wloz(id, m, cel => M.pobierz(m, cel)); } } finally { postep(null); } na('stan'); }
  async function wrzucMody(id, pliki) { doZmian(id); let n = 0; for (const p of pliki) { if (!/\.jar$/i.test(p)) continue; const o = opis(p); if (!o) throw new Error(path.basename(p) + ' to nie jest mod na Fabric'); await wloz(id, await M.zPliku(p, o), cel => fsp.copyFile(p, cel)); n++; } na('stan'); return n; }
  async function usunMod(id, plik) { doZmian(id); const l = listaModow(id), m = l.find(x => x.plik === plik); if (!m) return; await fsp.rm(path.join(folderModa(id, m), m.plik), { force: true }); zapiszMody(id, l.filter(x => x !== m)); na('stan'); }

  // ── Nazwa: Alix.FHclient ──
  const rekord = (s, a) => ({ klucz: s.klucz, nazwa: s.adresNazwa, adres: a, mc: s.mc, mody: listaModow(s.id).filter(m => m.klient).map(({ projekt, wersja, id, nazwa, plik, url, sha512 }) => ({ projekt, wersja, id, nazwa, plik, url, sha512 })) });
  /** Zajmuje nazwę dla serwera. dokladnie: gdy zajęta, mówimy o tym zamiast dodawać cyfrę. */
  async function zajmij(s, a, dokladnie) {
    s.klucz ??= crypto.randomBytes(24).toString('hex'); const baza = slug(s.adresNazwa || s.nazwa) || 'Serwer';
    for (let i = 1; ; i++) { s.adresNazwa = i === 1 ? baza : baza.slice(0, 21) + i; try { await N.zapisz(rekord(s, a)); return s; } catch (e) { if (e.status !== 409) throw e; if (dokladnie || i > 8) throw new Error(`Nazwa ${pelny(s.adresNazwa)} jest już zajęta, wybierz inną`); } }
  }
  async function zmienNazwe(id, nowa) { const l = lista(), s = l.find(s => s.id === id); if (!s) throw new Error('Nie ma takiego serwera'); if (!slug(nowa)) throw new Error('Wpisz nazwę z liter albo cyfr'); const w = dziala.get(id); await zajmij(Object.assign(s, { adresNazwa: slug(nowa) }), w?.adres?.endsWith('.e4mc.link') ? w.adres : null, true); zapisz(l); if (w) w.nazwany = !!w.adres; na('stan'); }
  async function oglos(id, w) {
    try { const l = lista(), s = l.find(s => s.id === id); await zajmij(s, w.adres, !!s.klucz); zapisz(l); w.nazwany = true; na('log', { id, t: `[FH Client] Znajomi z FH Client wejdą pod ${pelny(s.adresNazwa)}` }); }
    catch (e) { na('log', { id, t: `[FH Client/WARN]: Nazwa nie działa: ${e.message}. Długi adres działa normalnie.` }); } na('stan');
  }

  /** regulamin: zgoda gracza na EULA Minecrafta, bez niej serwera nie tworzymy. */
  async function utworz({ nazwa, adresNazwa, mc, ram = 2048, znajomi = true, regulamin, tryb = 'survival', graczy = 10 }) {
    if (regulamin !== true) throw new Error('Serwer wymaga zgody na regulamin Minecrafta (EULA)'); nazwa = String(nazwa ?? '').trim().slice(0, 32) || 'Mój serwer';
    const nowy = { nazwa, adresNazwa: slug(adresNazwa || nazwa), mc };
    if (znajomi && N) { nowy.id = 'nowy'; try { await zajmij(nowy, null, true); } catch (e) { if (/zajęta/.test(e.message)) throw e; delete nowy.klucz; } }
    const id = crypto.randomBytes(5).toString('hex'), d = gdzie(id); await fsp.mkdir(path.join(d, 'mods'), { recursive: true });
    try {
      postep({ tekst: 'Pobieram serwer', ile: .1 }); const v = (await S.manifest()).versions.find(v => v.id === mc); if (!v) throw new Error('Nie ma takiej wersji'); const o = await S.json(v.url); if (!o.downloads?.server) throw new Error(`Minecraft ${mc} nie ma serwera do pobrania`);
      const f = await S.json(`${FABRIC}/loader/${encodeURIComponent(mc)}`).catch(() => []), l = (f.find?.(x => x.loader.stable) ?? f[0])?.loader.version; let fabric = false;
      if (l) { const i = (await S.json(`${FABRIC}/installer`)).find(x => x.stable).version; await S.sciagnij(`${FABRIC}/loader/${encodeURIComponent(mc)}/${l}/${i}/server/jar`, path.join(d, 'serwer.jar')); await S.sciagnij(o.downloads.server.url, path.join(d, 'server.jar'), o.downloads.server.sha1); fabric = true; } else await S.sciagnij(o.downloads.server.url, path.join(d, 'serwer.jar'), o.downloads.server.sha1);
      if (fabric) for (const [n, s] of [...modyDla(mc), ...(znajomi ? ['e4mc'] : [])].entries()) { postep({ tekst: 'Mody serwera: ' + s, ile: .4 + n * .1 }); await mod(s, mc, path.join(d, 'mods')).catch(() => {}); }
      fs.writeFileSync(path.join(d, 'eula.txt'), 'eula=true\n'); wlasciwosci(id, { motd: nazwa, 'max-players': Math.min(100, Math.max(1, +graczy || 10)), gamemode: ['survival', 'creative', 'adventure'].includes(tryb) ? tryb : 'survival', 'online-mode': true, 'view-distance': 10, 'simulation-distance': 6 });
      const s = { ...nowy, id, nazwa, mc, ram, fabric, znajomi: znajomi && fabric, java: o.javaVersion?.component }; zapisz([...lista(), s]); return s;
    } catch (e) { await fsp.rm(d, { recursive: true, force: true }); throw e; } finally { postep(null); }
  }
  const wolny = async p => { for (; p < 25665; p++) if (await new Promise(ok => { const s = net.createServer().once('error', () => ok(false)).once('listening', () => s.close(() => ok(true))).listen(p); })) return p; throw new Error('Brak wolnego portu'); };
  async function start(id) {
    const s = znajdz(id); if (dziala.has(id)) return; const w = { stan: 'startuje', gracze: new Set(), adres: null }; dziala.set(id, w);
    try {
      if (s.fabric) { // naprawia serwery utworzone przez starsze wersje FH Client
        const f = path.join(gdzie(id), 'mods'), l = fs.readdirSync(f), e4mc = l.some(n => /^e4mc/i.test(n));
        for (const n of l) if ((e4mc && /^krypton/i.test(n)) || (!ZE_SKINAMI.has(s.mc) && /^skinsrestorer/i.test(n))) { await fsp.rm(path.join(f, n), { force: true }); zapiszMody(id, listaModow(id).filter(m => m.plik !== n)); na('log', { id, t: `[FH Client/WARN]: Usunąłem ${n}, bo psuł wchodzenie na serwer` }); }
        if (ZE_SKINAMI.has(s.mc) && !l.some(n => /^skinsrestorer/i.test(n))) await mod('skinsrestorer', s.mc, f).catch(() => {});
      }
      const port = await wolny(25565); wlasciwosci(id, { 'server-port': port }); w.port = port; let java = await S.java(s.java); if (process.platform === 'win32') java = java.replace(/javaw\.exe$/, 'java.exe'); postep(null);
      const p = w.p = spawn(java, [`-Xmx${s.ram}M`, `-Xms${Math.min(1024, s.ram)}M`, '-XX:+UseG1GC', '-XX:+ParallelRefProcEnabled', '-XX:MaxGCPauseMillis=100', '-jar', 'serwer.jar', 'nogui'], { cwd: gdzie(id), windowsHide: true });
      const l = t => { na('log', { id, t }); let m; if (/]: Done \(/.test(t)) { w.stan = 'dziala'; w.adres ??= `localhost:${port}`; na('stan'); } if ((m = adresZ(t)) && m !== w.adres) { w.adres = m; na('stan'); if (N) oglos(id, w); } if (m = /]: (\w{2,16}) joined the game/.exec(t)) { w.gracze.add(m[1]); na('stan'); } if (m = /]: (\w{2,16}) left the game/.exec(t)) { w.gracze.delete(m[1]); na('stan'); } };
      linie(p.stdout, l); linie(p.stderr, l); p.on('error', e => { na('log', { id, t: '[ERROR] ' + e.message }); dziala.delete(id); na('stan'); }); p.on('exit', k => { dziala.delete(id); if (w.nazwany && N) { const s = lista().find(s => s.id === id); if (s) w.koniec = N.zapisz(rekord(s, null)).catch(() => {}); } na('log', { id, t: k ? `[ERROR] Serwer zatrzymał się z błędem ${k}` : 'Serwer wyłączony' }); na('stan'); }); na('stan');
    } catch (e) { dziala.delete(id); throw e; }
  }
  const polecenie = (id, t) => { const w = dziala.get(id); if (!w?.p) throw new Error('Serwer jest wyłączony'); w.p.stdin.write(String(t).replace(/[\r\n]+/g, ' ').slice(0, 256) + '\n'); };
  const stop = id => { const w = dziala.get(id); if (!w?.p) return; w.stan = 'zatrzymuje'; na('stan'); polecenie(id, 'stop'); setTimeout(() => dziala.get(id) === w && w.p.kill(), 30000).unref(); };
  const stopWszystkie = () => Promise.all([...dziala].map(([id, w]) => new Promise(ok => { if (!w.p) return ok(); w.p.once('exit', () => setTimeout(() => Promise.resolve(w.koniec).then(ok))); stop(id); setTimeout(ok, 15000); })));
  const zmien = (id, z) => { const l = lista(), s = l.find(s => s.id === id); if (!s) throw new Error('Nie ma takiego serwera'); if (Number.isInteger(z.ram)) s.ram = Math.min(32768, Math.max(1024, z.ram)); zapisz(l); return s; };
  const usun = async id => { znajdz(id); if (dziala.has(id)) throw new Error('Najpierw zatrzymaj serwer'); await fsp.rm(gdzie(id), { recursive: true, force: true }); zapisz(lista().filter(s => s.id !== id)); };
  return { rekord: id => { const s = znajdz(id); return { ...rekord(s, dziala.get(id)?.adres ?? null), klucz: undefined }; }, dodajMod, wrzucMody, usunMod, zmienNazwe, lista: stan, utworz, start, stop, stopWszystkie, polecenie, zmien, usun, folder: id => (znajdz(id), gdzie(id)) };
}
// Adres gracza to nazwa.region.e4mc.link; natives.e4mc.link i adresy po https to serwery samego moda.
const adresZ = t => (/Domain assigned: ([\w.-]+\w)/.exec(t) ?? /(?<![\w./-])([\w-]+\.[\w-]+\.e4mc\.link)\b/.exec(t))?.[1] ?? null;
module.exports = { serwery };
