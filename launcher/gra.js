// Silnik gry: pobiera Minecrafta i Javę prosto z serwerów Mojang, sprawdza sumy i uruchamia grę bez innego launchera.
const fs = require('fs'), fsp = fs.promises, os = require('os'), path = require('path'), crypto = require('crypto'), { spawn } = require('child_process'), zlib = require('zlib'), { platformy } = require('./platformy');

const MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json', ZASOBY = 'https://resources.download.minecraft.net';
const JAVY = 'https://piston-meta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json';
const DOZWOLONE = new Set(['piston-meta.mojang.com', 'launchermeta.mojang.com', 'piston-data.mojang.com', 'launcher.mojang.com', 'libraries.minecraft.net', 'resources.download.minecraft.net', 'maven.fabricmc.net', 'meta.fabricmc.net', 'repo1.maven.org', 'repo.maven.apache.org', 'meta.quiltmc.org', 'maven.quiltmc.org', 'maven.neoforged.net', 'maven.minecraftforge.net', 'files.minecraftforge.net', 'maven.creeperhost.net', 'fill.papermc.io', 'fill-data.papermc.io', 'api.purpurmc.org']);
const SYSTEM = { win32: 'windows', darwin: 'osx', linux: 'linux' }[process.platform], CP = path.delimiter;
// Stały rozmiar pamięci i krótkie przerwy sprzątania: mniej przycięć przy wysokich FPS-ach.
const JVM = ram => [`-Xmx${ram}M`, `-Xms${Math.min(ram, 4096)}M`, '-XX:+UnlockExperimentalVMOptions', '-XX:+UseG1GC', '-XX:G1NewSizePercent=20', '-XX:G1ReservePercent=20', '-XX:MaxGCPauseMillis=37', `-XX:G1HeapRegionSize=${ram < 4096 ? 8 : 16}M`, '-XX:+ParallelRefProcEnabled', '-XX:+DisableExplicitGC', '-XX:+PerfDisableSharedMem'];

const sha1 = b => crypto.createHash('sha1').update(b).digest('hex');
const zasada = (r, cechy = {}) => { if (!r) return true; let ok = false; for (const x of r) { const s = !x.os || ((!x.os.name || x.os.name === SYSTEM) && (!x.os.arch || x.os.arch === (process.arch === 'ia32' ? 'x86' : process.arch)) && (!x.os.version || new RegExp(x.os.version).test(os.release()))), c = !x.features || Object.entries(x.features).every(([k, v]) => !!cechy[k] === v); if (s && c) ok = x.action === 'allow'; } return ok; };
const maven = n => { const [z, roz = 'jar'] = n.split('@'), [g, a, v, k] = z.split(':'); return `${g.replaceAll('.', '/')}/${a}/${v}/${a}-${v}${k ? '-' + k : ''}.${roz}`; };

function silnik({ dom, wersja = '0', pobierz = fetch, postep = () => {} }) {
  const G = path.join(dom, 'gra'), P = (...a) => path.join(G, ...a);
  async function sciagnij(url, cel, suma, proby = 3) {
    const u = new URL(url); if (u.protocol === 'http:') u.protocol = 'https:'; if (!DOZWOLONE.has(u.host)) throw new Error('Nieznane źródło plików: ' + u.host);
    for (let i = 1; ; i++) try {
      const r = await pobierz(u.href, { headers: { 'User-Agent': `Alixsmx/FH-Client/${wersja}` }, signal: AbortSignal.timeout(180000) }); if (!r.ok) throw new Error(`${u.host} odpowiedział ${r.status}`);
      const b = Buffer.from(await r.arrayBuffer()); if (suma && (suma.startsWith('sha256:') ? 'sha256:' + crypto.createHash('sha256').update(b).digest('hex') : sha1(b)) !== suma) throw new Error('Plik uszkodzony: ' + path.basename(cel));
      await fsp.mkdir(path.dirname(cel), { recursive: true }); const t = `${cel}.${crypto.randomBytes(3).toString('hex')}.tmp`; await fsp.writeFile(t, b); await fsp.rename(t, cel); return b;
    } catch (e) { if (i >= proby) throw e; await new Promise(r => setTimeout(r, 500 * i)); }
  }
  // Szybkie sprawdzenie po rozmiarze; pełna suma liczona jest zawsze przy pobieraniu.
  const jest = (p, size) => { try { const s = fs.statSync(p); return s.isFile() && (size === undefined ? s.size > 0 : s.size === size); } catch { return false; } };
  async function wszystkie(lista, tekst, od, doo) {
    const do_ = lista.filter(x => !jest(x.cel, x.size)), suma = do_.reduce((a, x) => a + (x.size || 20000), 0) || 1; let zrobione = 0, nr = 0; if (!do_.length) return;
    await Promise.all(Array.from({ length: 16 }, async () => { while (nr < do_.length) { const x = do_[nr++]; const b = await sciagnij(x.url, x.cel, x.sha1); if (x.po) await x.po(b); zrobione += x.size || 20000; postep({ tekst: `${tekst}: ${(zrobione / 2 ** 20).toFixed(0)} z ${(suma / 2 ** 20).toFixed(0)} MB`, ile: od + (doo - od) * zrobione / suma }); } }));
  }
  const json = async (url, cel, suma) => { if (cel && jest(cel)) { const b = await fsp.readFile(cel); if (!suma || sha1(b) === suma) return JSON.parse(b); } if (cel) return JSON.parse(await sciagnij(url, cel, suma)); const r = await pobierz(url, { headers: { 'User-Agent': `Alixsmx/FH-Client/${wersja}` }, signal: AbortSignal.timeout(30000) }); if (!r.ok) throw new Error(`${new URL(url).host} odpowiedział ${r.status}`); return r.json(); };

  async function opisWersji(mc, loader, platforma = 'fabric') {
    const plik = P('versions', mc, mc + '.json'); let baza;
    try { const v = (await json(MANIFEST)).versions.find(v => v.id === mc); if (!v) throw new Error('Nie ma takiej wersji: ' + mc); baza = await json(v.url, plik, v.sha1); } catch (e) { if (!jest(plik)) throw e; baza = JSON.parse(await fsp.readFile(plik)); }
    if (!loader) return baza;
    const id = await PL.klient(platforma, mc, loader, G, t => postep({ tekst: t, ile: .3 })), f = JSON.parse(await fsp.readFile(P('versions', id, id + '.json'), 'utf8')), stare = f.minecraftArguments ?? (f.arguments ? null : baza.minecraftArguments);
    // Forge i NeoForge pomijają plik gry o nazwie wersji, a u nas nazywa się on tak jak sama gra.
    return { ...baza, mainClass: f.mainClass, id: f.id, jarId: mc, nazwa: ['forge', 'neoforge'].includes(platforma) ? mc : f.id, libraries: [...f.libraries, ...baza.libraries], ...(stare ? { minecraftArguments: stare } : { arguments: { game: [...(baza.arguments?.game ?? []), ...(f.arguments?.game ?? [])], jvm: [...(baza.arguments?.jvm ?? []), ...(f.arguments?.jvm ?? [])] } }) };
  }

  async function java(komponent = 'jre-legacy') {
    const pl = { win32: { x64: 'windows-x64', arm64: 'windows-arm64', ia32: 'windows-x86' }, linux: { x64: 'linux' }, darwin: { x64: 'mac-os', arm64: 'mac-os-arm64' } }[process.platform]?.[process.arch], d = P('java', komponent), exe = path.join(d, ...(process.platform === 'darwin' ? ['jre.bundle', 'Contents', 'Home'] : []), 'bin', process.platform === 'win32' ? 'javaw.exe' : 'java'), gotowa = path.join(d, '.gotowa');
    let wpis; try { wpis = (await json(JAVY))[pl]?.[komponent]?.[0]; } catch (e) { if (jest(gotowa)) return exe; throw e; }
    if (!wpis) throw new Error(`Brak Javy ${komponent} dla tego komputera`); if (jest(gotowa) && fs.readFileSync(gotowa, 'utf8') === wpis.manifest.sha1 && jest(exe)) return exe;
    const m = await json(wpis.manifest.url, path.join(d, 'manifest.json'), wpis.manifest.sha1), l = Object.entries(m.files), bezp = n => { const p = path.resolve(d, n); if (!p.startsWith(path.resolve(d) + path.sep)) throw new Error('Zła ścieżka w paczce Javy'); return p; };
    await wszystkie(l.filter(([, f]) => f.type === 'file').map(([n, f]) => ({ url: f.downloads.raw.url, sha1: f.downloads.raw.sha1, size: f.downloads.raw.size, cel: bezp(n), po: f.executable && process.platform !== 'win32' ? () => fsp.chmod(bezp(n), 0o755) : null })), 'Pobieram Javę', 0, .3);
    for (const [n, f] of l) if (f.type === 'link') await fsp.symlink(f.target, bezp(n)).catch(() => {});
    await fsp.writeFile(gotowa, wpis.manifest.sha1); return exe;
  }

  /** Pobiera wszystko, czego brakuje. Zwraca opis potrzebny do uruchomienia. */
  async function przygotuj(mc, loader, platforma) {
    const v = await opisWersji(mc, loader, platforma), javaExe = await java(v.javaVersion?.component), lib = [], cp = [], natywne = [], klucze = new Set();
    for (const l of v.libraries) {
      if (!zasada(l.rules)) continue; const a = l.downloads?.artifact, [g, n, , kl] = l.name.split(':'), klucz = [g, n, kl].join(':');
      const kla = l.natives?.[SYSTEM]?.replace('${arch}', process.arch === 'ia32' ? '32' : '64'), na = kla && l.downloads?.classifiers?.[kla]; if (na) { const cel = P('libraries', na.path); lib.push({ ...na, cel }); natywne.push({ cel, bez: l.extract?.exclude ?? [] }); }
      if (l.downloads && !a) continue; if (klucze.has(klucz)) continue; klucze.add(klucz); // Fabric stoi pierwszy, więc jego wersja biblioteki wygrywa
      const p = a?.path ?? maven(l.name), cel = P('libraries', p); if (a && !a.url) { if (!jest(cel)) throw new Error('Brakuje pliku po instalacji: ' + path.basename(cel)); } else if (a) lib.push({ url: a.url, sha1: a.sha1, size: a.size, cel }); else lib.push({ url: (l.url ?? 'https://libraries.minecraft.net/').replace(/\/?$/, '/') + p, sha1: l.sha1, size: l.size, cel }); cp.push(cel);
    }
    const id = v.jarId ?? v.id, jar = P('versions', id, id + '.jar'); lib.push({ ...v.downloads.client, cel: jar }); cp.push(jar);
    await wszystkie(lib, 'Pobieram Minecrafta', .3, .5);
    const ai = v.assetIndex, idx = await json(ai.url, P('assets', 'indexes', ai.id + '.json'), ai.sha1), obj = Object.entries(idx.objects);
    await wszystkie(obj.map(([, o]) => ({ url: `${ZASOBY}/${o.hash.slice(0, 2)}/${o.hash}`, sha1: o.hash, size: o.size, cel: P('assets', 'objects', o.hash.slice(0, 2), o.hash) })), 'Pobieram dźwięki i języki', .5, 1);
    const wirt = idx.virtual || idx.map_to_resources ? P('assets', 'virtual', ai.id) : null; if (wirt) for (const [n, o] of obj) { const c = path.join(wirt, n); if (!jest(c, o.size)) { await fsp.mkdir(path.dirname(c), { recursive: true }); await fsp.copyFile(P('assets', 'objects', o.hash.slice(0, 2), o.hash), c); } }
    const log = v.logging?.client; let logArg; if (log) { const c = P('assets', 'log_configs', log.file.id); await wszystkie([{ ...log.file, cel: c }], 'Pobieram ustawienia', 1, 1); logArg = log.argument.replace('${path}', c); }
    return { v, id, javaExe, cp, natywne, wirt, logArg };
  }

  // Stare wersje gry (do 1.18) trzymają biblioteki systemowe w paczkach .jar, które trzeba rozpakować.
  async function rozpakuj(z, cel) {
    const b = await fsp.readFile(z.cel); let k = b.length - 22; while (k >= 0 && b.readUInt32LE(k) !== 0x06054b50) k--;
    for (let p = b.readUInt32LE(k + 16), i = b.readUInt16LE(k + 10); i--;) { const n = b.readUInt16LE(p + 28), nz = b.toString('utf8', p + 46, p + 46 + n), l = b.readUInt32LE(p + 42), s = l + 30 + b.readUInt16LE(l + 26) + b.readUInt16LE(l + 28), x = b.subarray(s, s + b.readUInt32LE(p + 20)); if (!nz.endsWith('/') && !z.bez.some(e => nz.startsWith(e)) && !nz.includes('..')) { const c = path.join(cel, nz); await fsp.mkdir(path.dirname(c), { recursive: true }); await fsp.writeFile(c, b.readUInt16LE(p + 10) ? zlib.inflateRawSync(x) : x); } p += 46 + n + b.readUInt16LE(p + 30) + b.readUInt16LE(p + 32); }
  }

  /** konto: { id, nazwa, token }. Bez zalogowanego konta premium gry nie uruchamiamy. */
  async function uruchom({ mc, loader, platforma, folder, ram = 4096, konto, serwer, demo, na = () => {} }) {
    if (!konto?.token || !konto.id) throw new Error('Najpierw zaloguj się kontem Microsoft');
    const x = await przygotuj(mc, loader, platforma), { v } = x, nat = P('natives', `${x.id}-${process.pid}`); await fsp.rm(nat, { recursive: true, force: true }); await fsp.mkdir(nat, { recursive: true }); for (const z of x.natywne) await rozpakuj(z, nat);
    const w = { auth_player_name: konto.nazwa, version_name: v.nazwa ?? v.id, game_directory: folder, assets_root: P('assets'), assets_index_name: v.assetIndex.id, game_assets: x.wirt ?? P('assets'), auth_uuid: konto.id, auth_access_token: konto.token, auth_session: `token:${konto.token}:${konto.id}`, clientid: '', auth_xuid: konto.xuid ?? '', user_type: 'msa', user_properties: '{}', version_type: 'FH Client', natives_directory: nat, launcher_name: 'FH-Client', launcher_version: wersja, classpath: x.cp.join(CP), classpath_separator: CP, library_directory: P('libraries'), quickPlayMultiplayer: serwer ?? '' };
    const cechy = { is_quick_play_multiplayer: !!serwer, is_demo_user: !!demo }, wstaw = s => s.replace(/\$\{(\w+)\}/g, (_, k) => w[k] ?? ''), plaskie = l => l.flatMap(a => typeof a === 'string' ? [a] : zasada(a.rules, cechy) ? [].concat(a.value) : []).map(wstaw);
    const jvm = v.arguments?.jvm?.length ? plaskie(v.arguments.jvm) : [`-Djava.library.path=${nat}`, '-cp', w.classpath], gra = v.minecraftArguments ? v.minecraftArguments.split(' ').map(wstaw) : plaskie(v.arguments.game); if (v.minecraftArguments && serwer) { const [h, p = '25565'] = serwer.split(':'); gra.push('--server', h, '--port', p); }
    await fsp.mkdir(folder, { recursive: true });
    const p = spawn(x.javaExe, [...JVM(ram), ...jvm, ...(x.logArg ? [x.logArg] : []), v.mainClass, ...gra], { cwd: folder, stdio: ['ignore', 'pipe', 'pipe'], windowsHide: false });
    const czysc = s => s.replaceAll(konto.token, '***'); // token konta nigdy nie trafia do konsoli
    await new Promise((ok, zle) => { p.once('spawn', ok); p.once('error', zle); }); try { os.setPriority(p.pid, os.constants.priority.PRIORITY_ABOVE_NORMAL); } catch {}
    linie(p.stdout, s => na('log', czysc(s))); linie(p.stderr, s => na('log', czysc(s))); p.on('exit', kod => { fsp.rm(nat, { recursive: true, force: true }).catch(() => {}); na('koniec', kod); }); return p;
  }
  const PL = platformy({ json, sciagnij, java, manifest: () => json(MANIFEST), dom });
  return { przygotuj, uruchom, java, sciagnij, json, manifest: () => json(MANIFEST), platformy: PL, G };
}

/** Dzieli wyjście programu na wiersze i zamienia zapis XML gry na zwykły tekst. */
function linie(s, na) {
  let r = '', zd = null; s.setEncoding('utf8');
  s.on('data', d => {
    r += d; let i; while ((i = r.indexOf('\n')) >= 0) {
      const l = r.slice(0, i).replace(/\r$/, ''); r = r.slice(i + 1); const e = /<log4j:Event .*?level="(\w+)".*?thread="([^"]*)"/.exec(l);
      if (e) { zd = { p: e[1], w: e[2], t: '' }; continue; }
      if (zd) { if (l.includes('</log4j:Event>')) { if (zd.t) na(`[${new Date().toLocaleTimeString('pl')}] [${zd.w}/${zd.p}]: ${zd.t}`); zd = null; } else { const t = l.replace(/^\s*<log4j:(Message|Throwable)><!\[CDATA\[/, '').replace(/\]\]><\/log4j:(Message|Throwable)>\s*$/, ''); zd.t += (zd.t ? '\n' : '') + t; } continue; }
      if (l) na(l);
    }
  });
  s.on('end', () => { if (r) na(r); });
}
module.exports = { silnik, linie, maven, zasada };
