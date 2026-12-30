// Platformy modów: która wersja pasuje do której gry i jak ją zainstalować. Forge i NeoForge instalują się swoim oficjalnym instalatorem bez okienek.
const fs = require('fs'), fsp = fs.promises, path = require('path'), { spawn } = require('child_process'), { porownaj } = require('./zgodnosc');
const FABRIC = 'https://meta.fabricmc.net/v2/versions', QUILT = 'https://meta.quiltmc.org/v3/versions', NEO = 'https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge', FORGE = 'https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json', PAPER = 'https://fill.papermc.io/v3/projects/paper', PURPUR = 'https://api.purpurmc.org/v2/purpur';
const NAZWY = { fabric: 'Fabric', quilt: 'Quilt', neoforge: 'NeoForge', forge: 'Forge', paper: 'Paper', purpur: 'Purpur', vanilla: 'Vanilla' };
/** Jak Modrinth nazywa mody pasujące do platformy. Quilt włącza też mody z Fabrica. */
const LOADERY = { fabric: ['fabric'], quilt: ['quilt', 'fabric'], neoforge: ['neoforge'], forge: ['forge'], paper: ['paper', 'spigot', 'bukkit'], purpur: ['purpur', 'paper', 'spigot', 'bukkit'], vanilla: [] };
const FABRICOWE = new Set(['fabric', 'quilt']), platforma = p => p.platforma ?? (p.fabric ? 'fabric' : 'vanilla');
const nr = mc => { const m = /^1\.(\d+)(?:\.(\d+))?$/.exec(mc); return m ? [+m[1], +(m[2] ?? 0)] : null; };

function platformy({ json, sciagnij, java, manifest, dom }) {
  const pamiec = new Map(), raz = async (u, ile = 1800000) => { const p = pamiec.get(u); if (p && Date.now() - p.t < ile) return p.d; const d = await json(u); pamiec.set(u, { d, t: Date.now() }); return d; };
  const neo = async mc => { const n = nr(mc); if (n && (n[0] < 20 || (n[0] === 20 && n[1] < 2))) return null; const pocz = n ? `${n[0]}.${n[1]}.` : (mc.split('.').length < 3 ? mc + '.0' : mc) + '.', l = (await raz(NEO)).versions.filter(v => v.startsWith(pocz)); return l.filter(v => !v.includes('-')).at(-1) ?? l.at(-1) ?? null; };
  const forge = async mc => { const n = nr(mc); if (n && n[0] < 17) return null; const p = (await raz(FORGE)).promos; return p[mc + '-recommended'] ?? p[mc + '-latest'] ?? null; };
  const quilt = async mc => { if (!(await raz(QUILT + '/game')).some(v => v.version === mc)) return null; const l = (await raz(`${QUILT}/loader/${encodeURIComponent(mc)}`)).map(x => x.loader.version).sort((a, b) => porownaj(b, a)); return l.find(v => !v.includes('-')) ?? l[0] ?? null; };
  const fabric = async mc => { const l = await raz(`${FABRIC}/loader/${encodeURIComponent(mc)}`).catch(() => []); return (l.find?.(x => x.loader.stable) ?? l[0])?.loader.version ?? null; };
  const paper = async mc => { const b = await raz(`${PAPER}/versions/${encodeURIComponent(mc)}/builds/latest`, 300000).catch(() => null), d = b?.downloads?.['server:default']; return d ? { wersja: String(b.id), url: d.url, sha256: d.checksums?.sha256 } : null; };
  const purpur = async mc => { const b = await raz(`${PURPUR}/${encodeURIComponent(mc)}`, 300000).catch(() => null); return b?.builds?.latest ? { wersja: String(b.builds.latest), url: `${PURPUR}/${encodeURIComponent(mc)}/${b.builds.latest}/download` } : null; };
  const SPOSOBY = { fabric, quilt, neoforge: neo, forge, paper, purpur };
  /** Wersja platformy dla tej gry albo null, gdy jeszcze nie wyszła. */
  const wersja = async (pl, mc) => pl === 'vanilla' ? 'vanilla' : (await SPOSOBY[pl]?.(mc)) ?? null;
  /** Które platformy mają wersję na tę grę. Gdy któraś strona nie odpowiada, tej platformy nie pokazujemy. */
  const dostepne = async (mc, serwer) => { const l = serwer ? ['fabric', 'neoforge', 'forge', 'paper', 'purpur', 'vanilla'] : ['fabric', 'neoforge', 'forge', 'quilt', 'vanilla'], w = await Promise.all(l.map(p => wersja(p, mc).catch(() => null))); return Object.fromEntries(l.map((p, i) => [p, w[i] && (typeof w[i] === 'object' ? w[i].wersja : w[i])])); };

  const idWersji = (pl, mc, w) => ({ fabric: `fabric-loader-${w}-${mc}`, quilt: `quilt-loader-${w}-${mc}`, neoforge: `neoforge-${w}`, forge: `${mc}-forge-${w}` })[pl];
  const javaDla = async mc => { const v = (await manifest()).versions.find(v => v.id === mc); if (!v) throw new Error('Nie ma takiej wersji: ' + mc); const e = await java((await raz(v.url)).javaVersion?.component); return process.platform === 'win32' ? e.replace(/javaw\.exe$/, 'java.exe') : e; };
  async function instalator(pl, mc, w, cel, strona, na = () => {}) {
    const url = pl === 'neoforge' ? `https://maven.neoforged.net/releases/net/neoforged/neoforge/${w}/neoforge-${w}-installer.jar` : `https://maven.minecraftforge.net/net/minecraftforge/forge/${mc}-${w}/forge-${mc}-${w}-installer.jar`, jar = path.join(dom, 'instalatory', path.basename(url));
    if (!fs.existsSync(jar)) { na('Pobieram ' + NAZWY[pl]); await sciagnij(url, jar); } const exe = await javaDla(mc); na(`Instaluję ${NAZWY[pl]} ${w}, to potrwa około minuty`); await fsp.mkdir(cel, { recursive: true }); const log = [];
    const kod = await new Promise((ok, zle) => { const p = spawn(exe, ['-jar', jar, strona === 'client' ? '--installClient' : '--installServer', cel], { cwd: cel, windowsHide: true }), z = d => { for (const l of String(d).split(/\r?\n/)) if (l.trim()) { log.push(l); if (log.length > 400) log.shift(); } }; p.stdout.on('data', z); p.stderr.on('data', z); p.once('error', zle); p.once('exit', ok); });
    if (kod) { const e = new Error(`Instalator ${NAZWY[pl]} się nie udał: ${log.filter(l => /exception|error|fail/i.test(l)).at(-1) ?? log.at(-1) ?? kod}`.slice(0, 300)); e.log = log; await fsp.rm(jar, { force: true }); throw e; } return log;
  }
  const wTrakcie = new Map();
  /** Instaluje platformę do folderu z grą (naszego albo oficjalnego launchera) i zwraca nazwę wersji. Drugi raz nic nie robi. */
  function klient(pl, mc, w, cel, na = () => {}) {
    const id = idWersji(pl, mc, w), plik = path.join(cel, 'versions', id, id + '.json'); if (fs.existsSync(plik)) return Promise.resolve(id); if (wTrakcie.has(plik)) return wTrakcie.get(plik);
    const p = (async () => {
      if (FABRICOWE.has(pl)) { const d = await json(`${pl === 'quilt' ? QUILT : FABRIC}/loader/${encodeURIComponent(mc)}/${encodeURIComponent(w)}/profile/json`), n = /^[\w.+-]+$/.test(d.id) ? d.id : id; await fsp.mkdir(path.join(cel, 'versions', n), { recursive: true }); await fsp.writeFile(path.join(cel, 'versions', n, n + '.json'), JSON.stringify(d)); return n; }
      // Instalator sam dopisuje swój profil do launchera. Gracz ma już profil FH Client, więc ten drugi usuwamy.
      const listy = ['launcher_profiles.json', 'launcher_profiles_microsoft_store.json'].map(f => path.join(cel, f)), czyt = f => { try { return JSON.parse(fs.readFileSync(f, 'utf8')); } catch { return null; } }, przed = listy.map(f => new Set(Object.keys(czyt(f)?.profiles ?? {})));
      if (!listy.some(f => fs.existsSync(f))) { await fsp.mkdir(cel, { recursive: true }); await fsp.writeFile(listy[0], '{"profiles":{}}'); }
      await instalator(pl, mc, w, cel, 'client', na); listy.forEach((f, i) => { const d = czyt(f); if (!d?.profiles) return; let zm = false; for (const k of Object.keys(d.profiles)) if (!przed[i].has(k) && !k.startsWith('fhclient-')) { delete d.profiles[k]; zm = true; } if (zm) fs.writeFileSync(f, JSON.stringify(d, null, 2)); });
      if (!fs.existsSync(plik)) throw new Error(`Instalator ${NAZWY[pl]} nie zostawił wersji ${id}`); return id;
    })().finally(() => wTrakcie.delete(plik)); wTrakcie.set(plik, p); return p;
  }
  /** Serwer na wybranej platformie. Zwraca argumenty Javy, które go włączają. */
  async function serwer(pl, mc, d, na = () => {}) {
    const mojang = async plik => { const v = (await manifest()).versions.find(v => v.id === mc); if (!v) throw new Error('Nie ma takiej wersji'); const o = await json(v.url); if (!o.downloads?.server) throw new Error(`Minecraft ${mc} nie ma serwera do pobrania`); await sciagnij(o.downloads.server.url, path.join(d, plik), o.downloads.server.sha1); return o.javaVersion?.component; }, w = await wersja(pl, mc); if (!w) throw new Error(`${NAZWY[pl]} nie ma jeszcze wersji na Minecraft ${mc}`);
    if (pl === 'vanilla') { const java = await mojang('serwer.jar'); return { args: ['-jar', 'serwer.jar'], java, wersja: mc }; }
    if (pl === 'fabric') { const i = (await json(`${FABRIC}/installer`)).find(x => x.stable).version; await sciagnij(`${FABRIC}/loader/${encodeURIComponent(mc)}/${w}/${i}/server/jar`, path.join(d, 'serwer.jar')); const java = await mojang('server.jar'); return { args: ['-jar', 'serwer.jar'], java, wersja: w }; }
    const v = (await manifest()).versions.find(v => v.id === mc), komponent = (await json(v.url)).javaVersion?.component;
    if (pl === 'paper' || pl === 'purpur') { await sciagnij(w.url, path.join(d, 'serwer.jar'), w.sha256 ? 'sha256:' + w.sha256 : undefined); return { args: ['-jar', 'serwer.jar'], java: komponent, wersja: w.wersja }; }
    await instalator(pl, mc, w, d, 'server', na); const win = process.platform === 'win32', skrypt = fs.readFileSync(path.join(d, win ? 'run.bat' : 'run.sh'), 'utf8'), a = [...skrypt.matchAll(/@(?!user_jvm)\S+\.txt/g)].map(m => m[0]); if (a.length) return { args: a, java: komponent, wersja: w };
    const jar = /-jar\s+(\S+\.jar)/.exec(skrypt)?.[1]; if (!jar) throw new Error(`Nie rozumiem, jak włączyć serwer ${NAZWY[pl]}`); return { args: ['-jar', jar], java: komponent, wersja: w };
  }
  return { wersja, dostepne, klient, serwer, idWersji };
}
module.exports = { platformy, platforma, LOADERY, FABRICOWE, NAZWY };
