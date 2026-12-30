// Serwery na własnym komputerze: pobiera serwer z Mojang albo Fabric, pilnuje go i pokazuje konsolę.
const fs = require('fs'), fsp = fs.promises, path = require('path'), crypto = require('crypto'), net = require('net'), { spawn } = require('child_process'), { linie } = require('./gra'), { opis, konflikty } = require('./zgodnosc'), { slug, adres: pelny } = require('./nazwy'), { platforma: plat, NAZWY: PLATFORMY } = require('./platformy'), { otworzPort, lokalne } = require('./siec');
// Bez Kryptona: gryzie się z e4mc i nikt nie może wejść. SkinsRestorer (komenda /skin) tylko tam, gdzie serwer z nim działa;
// skiny i tak widać wszędzie, bo serwer sprawdza konta premium. Pilnuje tego test/wejscie.js.
const MODY = ['fabric-api', 'lithium', 'ferrite-core'], ZE_SKINAMI = new Set(['1.21.11']), MODY_PL = { fabric: MODY, neoforge: ['lithium', 'ferrite-core', 'modernfix'], forge: ['ferrite-core', 'modernfix'] }, modyDla = (mc, pl) => [...(MODY_PL[pl] ?? []), ...(pl === 'fabric' && ZE_SKINAMI.has(mc) ? ['skinsrestorer'] : [])];
const Z_MODAMI = new Set(['fabric', 'neoforge', 'forge']), Z_PLUGINAMI = new Set(['paper', 'purpur']);
/** Opcje z server.properties, które można zmienić w launcherze: rodzaj i dozwolone wartości. */
const OPCJE = {
  gamemode: ['survival', 'creative', 'adventure', 'spectator'], difficulty: ['peaceful', 'easy', 'normal', 'hard'], pvp: true, hardcore: false, 'force-gamemode': false, 'allow-flight': false, 'allow-nether': true, 'enable-command-block': false,
  'max-players': [10, 1, 500], 'view-distance': [10, 3, 32], 'simulation-distance': [6, 3, 32], 'spawn-protection': [16, 0, 1000], 'player-idle-timeout': [0, 0, 1440], 'entity-broadcast-range-percentage': [100, 10, 1000], 'max-world-size': [29999984, 1000, 29999984], 'op-permission-level': [4, 1, 4],
  'white-list': false, 'enforce-whitelist': false, 'spawn-monsters': true, 'spawn-animals': true, 'spawn-npcs': true, 'generate-structures': true, 'hide-online-players': false, 'prevent-proxy-connections': false, 'sync-chunk-writes': true, 'require-resource-pack': false, 'resource-pack': /^(https:\/\/\S{1,500})?$/, 'level-seed': /^[^\r\n]{0,64}$/, 'level-type': ['minecraft:normal', 'minecraft:flat', 'minecraft:large_biomes', 'minecraft:amplified'],
};
/** Szybkie zasady świata, wysyłane do działającego serwera. */
const ZASADY = ['keepInventory', 'mobGriefing', 'doDaylightCycle', 'doWeatherCycle', 'doMobSpawning', 'doFireTick', 'fallDamage', 'announceAdvancements', 'doImmediateRespawn', 'showDeathMessages', 'naturalRegeneration', 'doInsomnia'];
/** Od 1.21.11 zasady mają nowe nazwy. Tych tutaj nie da się odgadnąć ze starej. */
const NOWE_ZASADY = { doDaylightCycle: 'advance_time', doWeatherCycle: 'advance_weather', doMobSpawning: 'spawn_mobs', doFireTick: 'fire_spread_radius_around_player', announceAdvancements: 'show_advancement_messages', doImmediateRespawn: 'immediate_respawn', naturalRegeneration: 'natural_health_regeneration', doInsomnia: 'spawn_phantoms' };
const AUTO = { restart: true, kopieCo: 0, kopii: 5, pusty: 0, ogloszeniaCo: 0, ogloszenia: [] };
/** Wzór w logu -> zdanie dla gracza. */
const PRZYCZYNY = [[/OutOfMemoryError|Could not reserve enough space|insufficient memory/i, 'Serwerowi zabrakło pamięci. Zmień RAM w ustawieniach serwera.'], [/session\.lock|already locked|DirectoryLock/i, 'Ten świat jest już otwarty przez inny serwer albo grę. Zamknij je i spróbuj ponownie.'], [/UnsupportedClassVersionError|has been compiled by a more recent version/i, 'Jeden z dodatków potrzebuje nowszej Javy, więc nie pasuje do tej wersji Minecrafta.'], [/FAILED TO BIND TO PORT|Address already in use/i, 'Port zajął inny program. Włącz serwer jeszcze raz, a wybiorę inny.'], [/agree to the EULA/i, 'Serwer nie widzi zgody na regulamin. Włącz go jeszcze raz.'], [/newer version of Minecraft|was saved with|downgrade/i, 'Ten świat pochodzi z nowszej wersji Minecrafta, a cofnąć się nie da.'], [/Incompatible mods? found|Mod resolution|Missing or unsupported mandatory dependencies|requires .* of (mod|any)/i, 'Mody do siebie nie pasują. Wyłącz ostatnio dodany mod.'], [/Mixin apply .*failed|InvalidMixinException/i, 'Jeden z modów nie działa na serwerze albo na tej wersji gry. Usuń ostatnio dodany.'], [/Failed to load properties/i, 'Ustawienia serwera były uszkodzone. Zapisz je w launcherze jeszcze raz.']];
const czytaj = (p, b) => { try { return JSON.parse(fs.readFileSync(p, 'utf8')); } catch { return b; } };

function serwery({ dom, S, mod, mody: M, nazwy: N, na = () => {}, postep = () => {}, uuid = async () => null, port: otworz = otworzPort }) {
  const D = path.join(dom, 'serwery'), PLIK = path.join(D, 'serwery.json'), dziala = new Map(), gdzie = id => path.join(D, id);
  const lista = () => czytaj(PLIK, []), zapisz = l => { fs.mkdirSync(D, { recursive: true }); fs.writeFileSync(PLIK + '.tmp', JSON.stringify(l, null, 1)); fs.renameSync(PLIK + '.tmp', PLIK); }, znajdz = id => { const s = lista().find(s => s.id === id); if (!s) throw new Error('Nie ma takiego serwera'); return s; };
  const stan = () => lista().map(s => ({ ...s, stan: dziala.get(s.id)?.stan ?? 'stoi', klucz: undefined, adres: dziala.get(s.id)?.adres ?? null, nazwany: dziala.get(s.id)?.nazwany ? pelny(s.adresNazwa) : null, platforma: plat(s), auto: { ...AUTO, ...s.auto }, tps: dziala.get(s.id)?.tps ?? [], od: dziala.get(s.id)?.od ?? null, pam: dziala.get(s.id)?.pam ?? null, port: dziala.get(s.id)?.port ?? null, lan: dziala.get(s.id)?.port ? lokalne()[0] ?? null : null, blad: s.blad ?? null, mody: listaModow(s.id), gracze: [...(dziala.get(s.id)?.gracze ?? [])] }));
  // Java czyta ten plik z kodami \uXXXX, więc polskie litery i kolory zapisujemy właśnie tak.
  const koduj = v => String(v).replace(/\\/g, '\\\\').replace(/\r?\n|\r/g, '\\n').replace(/[^\x20-\x7e]/g, c => '\\u' + c.charCodeAt(0).toString(16).padStart(4, '0')), dekoduj = v => v.replace(/\\u([0-9a-f]{4})/gi, (_, k) => String.fromCharCode(parseInt(k, 16))).replace(/\\(.)/g, (_, c) => c === 'n' ? '\n' : c);
  const wiersze = id => { try { return fs.readFileSync(path.join(gdzie(id), 'server.properties'), 'utf8').split(/\r?\n/).filter(Boolean); } catch { return []; } };
  const wlasciwosci = (id, z) => { const l = wiersze(id); for (const [k, v] of Object.entries(z)) { const w = `${k}=${koduj(v)}`, i = l.findIndex(x => x.startsWith(k + '=')); if (i < 0) l.push(w); else l[i] = w; } fs.writeFileSync(path.join(gdzie(id), 'server.properties'), l.join('\n') + '\n'); };
  const czytajWl = id => Object.fromEntries(wiersze(id).filter(l => !l.startsWith('#') && l.includes('=')).map(l => { const i = l.indexOf('='); return [l.slice(0, i), dekoduj(l.slice(i + 1))]; }));
  /** Ustawienia serwera z wartościami domyślnymi tam, gdzie plik ich jeszcze nie ma. */
  function opcje(id) { znajdz(id); const w = czytajWl(id), o = {}; for (const [k, d] of Object.entries(OPCJE)) { const v = w[k]; o[k] = typeof d === 'boolean' ? (v === undefined ? d : v === 'true') : d instanceof RegExp ? v ?? '' : typeof d[0] === 'number' ? Number.isFinite(+v) && v !== undefined && v !== '' ? +v : d[0] : v && d.includes(v.includes(':') || k !== 'level-type' ? v : 'minecraft:' + v) ? (k === 'level-type' && !v.includes(':') ? 'minecraft:' + v : v) : d[0]; } o.motd = w.motd ?? ''; return o; }
  function zapiszOpcje(id, z) {
    znajdz(id); const w = {}; for (const [k, v] of Object.entries(z ?? {})) { if (k === 'motd') { w.motd = String(v).replace(/\r/g, '').split('\n').slice(0, 2).join('\n').slice(0, 240); continue; } const d = OPCJE[k]; if (d === undefined) continue; if (typeof d === 'boolean') w[k] = !!v; else if (d instanceof RegExp) { if (!d.test(String(v))) throw new Error(k === 'resource-pack' ? 'Adres paczki zasobów musi zaczynać się od https://' : 'Zła wartość: ' + k); w[k] = String(v); } else if (typeof d[0] === 'number') w[k] = Math.min(d[2], Math.max(d[1], Math.round(+v) || d[1])); else if (d.includes(v)) w[k] = v; }
    if (w['white-list'] !== undefined) w['enforce-whitelist'] = w['white-list']; wlasciwosci(id, w); const d = dziala.get(id); if (d?.stan === 'dziala') { if (w.difficulty) polecenie(id, 'difficulty ' + w.difficulty); if (w['white-list'] !== undefined) polecenie(id, 'whitelist ' + (w['white-list'] ? 'on' : 'off')); if (w.gamemode) polecenie(id, 'defaultgamemode ' + w.gamemode); } na('stan'); return opcje(id);
  }

  // ── Mody dodane przez gracza. Te, których potrzebują znajomi, trafiają na listę do pobrania przy wejściu ──
  const plikModow = id => path.join(gdzie(id), 'fh-mody.json'), listaModow = id => czytaj(plikModow(id), []), zapiszMody = (id, l) => fs.writeFileSync(plikModow(id), JSON.stringify(l, null, 1));
  const folderModa = (id, m) => path.join(gdzie(id), m.serwer ? Z_PLUGINAMI.has(plat(znajdz(id))) ? 'plugins' : 'mods' : 'mody-graczy');
  const doZmian = id => { const s = znajdz(id); if (dziala.has(id)) throw new Error('Najpierw wyłącz serwer, potem zmień mody'); if (plat(s) === 'vanilla') throw new Error('Serwer Vanilla nie przyjmuje modów. Utwórz serwer Fabric, NeoForge, Forge albo Paper'); return s; };
  async function wloz(id, m, wez) {
    const f = folderModa(id, m), l = listaModow(id), stary = l.find(x => m.projekt ? x.projekt === m.projekt : x.plik === m.plik); await fsp.mkdir(f, { recursive: true });
    await wez(path.join(f, m.plik)); if (stary && stary.plik !== m.plik) await fsp.rm(path.join(folderModa(id, stary), stary.plik), { force: true });
    zapiszMody(id, [...l.filter(x => x !== stary), { ...m, id: opis(path.join(f, m.plik))?.id ?? '' }]);
  }
  const doklada = async (id, s, projekt) => { for (const m of await M.zProjektu(projekt, s.mc, new Set(), plat(s))) { if (m.projekt === 'P7dR8mSH') continue; postep({ tekst: 'Pobieram: ' + m.nazwa, ile: .5 }); if (Z_PLUGINAMI.has(plat(s))) m.klient = false, m.serwer = true; await wloz(id, m, cel => M.pobierz(m, cel)); } };
  async function dodajMod(id, projekt) { const s = doZmian(id); try { await doklada(id, s, projekt); } finally { postep(null); } na('stan'); }
  /** Kilka naraz: czego się nie da, to wraca na liście z powodem. */
  async function dodajMody(id, lista) { const s = doZmian(id), brak = []; if (!Array.isArray(lista) || lista.length > 60) throw new Error('Za dużo naraz'); try { for (const m of lista) try { await doklada(id, s, m.id); } catch (e) { brak.push({ tytul: m.tytul, czemu: e.message }); } } finally { postep(null); } na('stan'); return { dodane: lista.length - brak.length, brak, uwagi: sprawdz(id) }; }
  async function wrzucMody(id, pliki) {
    const s = doZmian(id), nie = []; let n = 0; for (const p of pliki) { const nazwa = path.basename(p); if (!/\.jar$/i.test(p)) { nie.push(nazwa + ': to nie jest plik .jar'); continue; } const o = opis(p); if (plat(s) === 'fabric' && !o) { nie.push(nazwa + ' to nie jest mod na Fabric'); continue; }
      const m = await M.zPliku(p, o ?? { id: nazwa.replace(/\.jar$/i, ''), environment: Z_PLUGINAMI.has(plat(s)) ? 'server' : '*' }); if (Z_PLUGINAMI.has(plat(s))) { m.klient = false; m.serwer = true; } await wloz(id, m, cel => fsp.copyFile(p, cel)); n++; }
    na('stan'); if (!n && nie.length) throw new Error(nie.join('. ')); return n;
  }
  /** Mody, które się wykluczają. Czyta to samo co gra, zanim serwer się włączy. */
  function sprawdz(id) { const s = znajdz(id); if (plat(s) !== 'fabric') return []; const f = path.join(gdzie(id), 'mods'); let l = []; try { l = fs.readdirSync(f).filter(n => n.endsWith('.jar')); } catch {} return konflikty(l.map(n => ({ tytul: n, sciezka: path.join(f, n) })), { minecraft: s.mc }).map(k => `${k.kto.tytul} nie działa z ${k.z?.tytul ?? k.czego}`); }
  async function usunMod(id, plik) { doZmian(id); const l = listaModow(id), m = l.find(x => x.plik === plik); if (!m) return; await fsp.rm(path.join(folderModa(id, m), m.plik), { force: true }); zapiszMody(id, l.filter(x => x !== m)); na('stan'); }

  // ── Nazwa: Alix.FHclient ──
  const rekord = (s, a) => ({ klucz: s.klucz, nazwa: s.adresNazwa, adres: a, mc: ['neoforge', 'forge'].includes(plat(s)) ? `${s.mc}+${plat(s)}` : s.mc, mody: listaModow(s.id).filter(m => m.klient).map(({ projekt, wersja, id, nazwa, plik, url, sha512 }) => ({ projekt, wersja, id, nazwa, plik, url, sha512 })) });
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
  async function utworz({ nazwa, adresNazwa, mc, platforma = 'fabric', ram = 2048, znajomi = true, regulamin, tryb = 'survival', graczy = 10, trudnosc = 'normal', ziarno = '', swiat = 'minecraft:normal', pvp = true, hardcore = false }) {
    if (regulamin !== true) throw new Error('Serwer wymaga zgody na regulamin Minecrafta (EULA)'); if (!PLATFORMY[platforma] || platforma === 'quilt') throw new Error('Nieznana platforma'); nazwa = String(nazwa ?? '').trim().slice(0, 32) || 'Mój serwer';
    const nowy = { nazwa, adresNazwa: slug(adresNazwa || nazwa), mc, platforma }, moze = znajomi && Z_MODAMI.has(platforma);
    if (moze && N) { nowy.id = 'nowy'; try { await zajmij(nowy, null, true); } catch (e) { if (/zajęta/.test(e.message)) throw e; delete nowy.klucz; } }
    const id = crypto.randomBytes(5).toString('hex'), d = gdzie(id); await fsp.mkdir(path.join(d, Z_PLUGINAMI.has(platforma) ? 'plugins' : 'mods'), { recursive: true });
    try {
      postep({ tekst: 'Pobieram serwer ' + PLATFORMY[platforma], ile: .1 }); const x = await S.platformy.serwer(platforma, mc, d, t => postep({ tekst: t, ile: .3 })); let e4mc = false;
      if (Z_MODAMI.has(platforma)) for (const [n, m] of [...modyDla(mc, platforma), ...(moze ? ['e4mc'] : [])].entries()) { postep({ tekst: 'Mody serwera: ' + m, ile: .5 + n * .08 }); const ok = await mod(m, mc, path.join(d, 'mods'), new Set(), platforma).catch(() => false); if (m === 'e4mc') e4mc = !!ok; }
      fs.writeFileSync(path.join(d, 'eula.txt'), 'eula=true\n'); const s = { ...nowy, id, nazwa, mc, ram, platforma, fabric: platforma === 'fabric', znajomi: moze && e4mc, upnp: znajomi && !Z_MODAMI.has(platforma), java: x.java, args: x.args, wersja: x.wersja, utworzony: Date.now() }; zapisz([...lista(), s]);
      wlasciwosci(id, { 'online-mode': true, 'enable-rcon': false }); zapiszOpcje(id, { motd: nazwa, 'max-players': graczy, gamemode: tryb, difficulty: trudnosc, pvp, hardcore, 'level-seed': ziarno, 'level-type': swiat, 'view-distance': 10, 'simulation-distance': 6 }); return s;
    } catch (e) { await fsp.rm(d, { recursive: true, force: true }); zapisz(lista().filter(x => x.id !== id)); throw e; } finally { postep(null); }
  }
  const wolny = async p => { for (; p < 25665; p++) if (await new Promise(ok => { const s = net.createServer().once('error', () => ok(false)).once('listening', () => s.close(() => ok(true))).listen(p); })) return p; throw new Error('Brak wolnego portu'); };
  const zmienWpis = (id, z) => { const l = lista(), s = l.find(s => s.id === id); if (s) { Object.assign(s, z); zapisz(l); } return s; };
  async function start(id, znowu = 0) {
    const s = znajdz(id); if (dziala.has(id)) return; const w = { stan: 'startuje', gracze: new Set(), adres: null, tps: [], od: null, log: [], znowu }; dziala.set(id, w); zmienWpis(id, { blad: null }); const pl = plat(s), auto = { ...AUTO, ...s.auto };
    try {
      if (pl === 'fabric') { // naprawia serwery utworzone przez starsze wersje FH Client
        const f = path.join(gdzie(id), 'mods'), l = fs.readdirSync(f), e4mc = l.some(n => /^e4mc/i.test(n));
        for (const n of l) if ((e4mc && /^krypton/i.test(n)) || (!ZE_SKINAMI.has(s.mc) && /^skinsrestorer/i.test(n))) { await fsp.rm(path.join(f, n), { force: true }); zapiszMody(id, listaModow(id).filter(m => m.plik !== n)); na('log', { id, t: `[FH Client/WARN]: Usunąłem ${n}, bo psuł wchodzenie na serwer` }); }
        if (ZE_SKINAMI.has(s.mc) && !l.some(n => /^skinsrestorer/i.test(n))) await mod('skinsrestorer', s.mc, f).catch(() => {}); for (const u of sprawdz(id)) na('log', { id, t: '[FH Client/WARN]: ' + u });
      }
      fs.writeFileSync(path.join(gdzie(id), 'eula.txt'), 'eula=true\n'); const port = await wolny(25565); wlasciwosci(id, { 'server-port': port }); w.port = port; let java = await S.java(s.java); if (process.platform === 'win32') java = java.replace(/javaw\.exe$/, 'java.exe'); postep(null);
      // Ustawienia pamięci sprawdzone na serwerach: krótkie przerwy na sprzątanie, więc gracze nie czują przycięć.
      const p = w.p = spawn(java, [`-Xmx${s.ram}M`, `-Xms${Math.min(1024, s.ram)}M`, '-XX:+UseG1GC', '-XX:+ParallelRefProcEnabled', '-XX:MaxGCPauseMillis=100', '-XX:+UnlockExperimentalVMOptions', '-XX:+DisableExplicitGC', '-XX:G1NewSizePercent=30', '-XX:G1ReservePercent=20', '-XX:+PerfDisableSharedMem', ...(s.args ?? ['-jar', 'serwer.jar']), 'nogui'], { cwd: gdzie(id), windowsHide: true });
      const l = t => {
        let m; if (m = /Average time per tick: ([\d.]+)\s*ms/.exec(t)) { w.tps.push(Math.min(20, Math.round(10000 / Math.max(50, +m[1])) / 10)); if (w.tps.length > 60) w.tps.shift(); w.cicho = Date.now() + 400; na('stan'); return; } if (Date.now() < (w.cicho ?? 0) && /Percentiles:|Target tick rate|running normally|]: P50/i.test(t)) return; if (/The game is running|Target tick rate/.test(t)) return;
        w.log.push(t); if (w.log.length > 300) w.log.shift(); na('log', { id, t }); if (/]: Done \(/.test(t) && w.stan === 'startuje') { w.stan = 'dziala'; w.od = Date.now(); w.adres ??= `localhost:${port}`; na('stan'); wlaczony(id, w, auto); } if ((m = adresZ(t)) && m !== w.adres) { w.adres = m; na('stan'); if (N) oglos(id, w); } if (m = /]: (\w{2,16}) joined the game/.exec(t)) { w.gracze.add(m[1]); w.pusty = null; na('stan'); } if (m = /]: (\w{2,16}) left the game/.exec(t)) { w.gracze.delete(m[1]); na('stan'); } if (/]: Saved the game/.test(t)) w.zapisano?.();
      };
      linie(p.stdout, l); linie(p.stderr, l); p.on('error', e => { na('log', { id, t: '[ERROR] ' + e.message }); dziala.delete(id); na('stan'); });
      p.on('exit', k => {
        dziala.delete(id); clearInterval(w.zegar); w.brama?.zamknij(); if (w.nazwany && N) { const s = lista().find(s => s.id === id); if (s) w.koniec = N.zapisz(rekord(s, null)).catch(() => {}); } const proszony = w.stan === 'zatrzymuje', padl = !proszony && (k !== 0 || !w.od);
        if (padl) { const c = w.log.join('\n'), b = PRZYCZYNY.find(([r]) => r.test(c))?.[1] ?? 'Serwer zatrzymał się sam. Czerwone wiersze w konsoli mówią, co się stało.'; zmienWpis(id, { blad: b }); na('log', { id, t: `[ERROR] Serwer zatrzymał się z błędem ${k}. ${b}` }); } else na('log', { id, t: 'Serwer wyłączony' }); na('stan');
        // Po awarii w trakcie gry serwer wstaje sam, najwyżej trzy razy pod rząd.
        if (padl && w.od && auto.restart && (Date.now() - w.od > 600000 ? 0 : w.znowu) < 3) { na('log', { id, t: '[FH Client]: Włączam serwer jeszcze raz za 5 sekund' }); w.ponow = setTimeout(() => { if (!dziala.has(id) && lista().some(x => x.id === id)) start(id, Date.now() - w.od > 600000 ? 1 : w.znowu + 1).catch(() => {}); }, 5000); ponowne.set(id, w.ponow); }
      }); na('stan');
    } catch (e) { dziala.delete(id); zmienWpis(id, { blad: e.message }); na('stan'); throw e; }
  }
  const ponowne = new Map();
  /** Rzeczy, które dzieją się same, gdy serwer działa: pomiar TPS, kopie, ogłoszenia i wyłączanie pustego. */
  function wlaczony(id, w, auto) {
    const s = znajdz(id), m = /^1\.(\d+)(?:\.(\d+))?/.exec(s.mc), ma = !m || +m[1] > 20 || (+m[1] === 20 && +(m[2] ?? 0) >= 3); let kopia = Date.now(), oglosz = Date.now(), nr = 0;
    if (s.upnp) otworz(w.port).then(b => { if (dziala.get(id) !== w) return b.zamknij(); w.brama = b; w.adres = b.adres; na('log', { id, t: `[FH Client]: Port w routerze otwarty, adres dla znajomych: ${b.adres}` }); na('stan'); }).catch(e => na('log', { id, t: '[FH Client/WARN]: ' + e.message }));
    w.zegar = setInterval(() => {
      const a = { ...AUTO, ...lista().find(x => x.id === id)?.auto }, t = Date.now(); if (dziala.get(id) !== w || w.stan !== 'dziala') return; if (ma) polecenie(id, 'tick query');
      if (a.kopieCo > 0 && t - kopia > a.kopieCo * 3600000) { kopia = t; zrobKopie(id, true).catch(e => na('log', { id, t: '[FH Client/WARN]: Kopia się nie udała: ' + e.message })); } if (a.ogloszeniaCo > 0 && a.ogloszenia.length && t - oglosz > a.ogloszeniaCo * 60000) { oglosz = t; polecenie(id, 'say ' + a.ogloszenia[nr++ % a.ogloszenia.length]); }
      if (a.pusty > 0 && !w.gracze.size) { w.pusty ??= t; if (t - w.pusty > a.pusty * 60000) { na('log', { id, t: `[FH Client]: Nikogo nie ma od ${a.pusty} min, wyłączam serwer` }); stop(id); } } else w.pusty = null;
    }, 10000); w.zegar.unref?.(); if (ma) polecenie(id, 'tick query');
  }

  // ── Kopie świata ──
  const swiaty = id => { const n = czytajWl(id)['level-name'] || 'world'; return [n, n + '_nether', n + '_the_end'].filter(x => /^[\w .-]+$/.test(x) && !x.includes('..') && fs.existsSync(path.join(gdzie(id), x))); }, folderKopii = id => path.join(gdzie(id), 'kopie'), nazwaKopii = n => { if (!/^\d{4}-\d\d-\d\d \d\d-\d\d-\d\d(?: \w+)?$/.test(n)) throw new Error('Nie ma takiej kopii'); return n; };
  const rozmiar = d => { let r = 0; const idz = p => { let l = []; try { l = fs.readdirSync(p, { withFileTypes: true }); } catch {} for (const x of l) { const q = path.join(p, x.name); if (x.isDirectory()) idz(q); else try { r += fs.statSync(q).size; } catch {} } }; idz(d); return r; };
  const teraz = () => { const d = new Date(), z = n => String(n).padStart(2, '0'); return `${d.getFullYear()}-${z(d.getMonth() + 1)}-${z(d.getDate())} ${z(d.getHours())}-${z(d.getMinutes())}-${z(d.getSeconds())}`; };
  function kopie(id) { znajdz(id); let l = []; try { l = fs.readdirSync(folderKopii(id)); } catch {} return { swiat: swiaty(id).reduce((a, x) => a + rozmiar(path.join(gdzie(id), x)), 0), lista: l.filter(n => /^\d{4}-/.test(n)).sort().reverse().map(n => ({ nazwa: n, rozmiar: rozmiar(path.join(folderKopii(id), n)) })) }; }
  async function zrobKopie(id, sama) {
    znajdz(id); const w = dziala.get(id), zywy = w?.stan === 'dziala', cel = path.join(folderKopii(id), teraz() + (sama ? ' auto' : '')); if (!swiaty(id).length) throw new Error('Ten serwer nie ma jeszcze świata. Włącz go pierwszy raz'); if (w && !zywy) throw new Error('Poczekaj, aż serwer się włączy');
    // Działający serwer na chwilę przestaje zapisywać, żeby kopia nie była w połowie nowa, a w połowie stara.
    if (zywy) { polecenie(id, 'save-off'); await new Promise(ok => { w.zapisano = ok; polecenie(id, 'save-all flush'); setTimeout(ok, 20000); }); w.zapisano = null; }
    try { for (const x of swiaty(id)) await fsp.cp(path.join(gdzie(id), x), path.join(cel, x), { recursive: true, filter: p => path.basename(p) !== 'session.lock' }); } catch (e) { await fsp.rm(cel, { recursive: true, force: true }); throw e; } finally { if (zywy && dziala.get(id) === w) polecenie(id, 'save-on'); }
    const { kopii } = { ...AUTO, ...znajdz(id).auto }; for (const n of kopie(id).lista.filter(k => k.nazwa.endsWith(' auto')).slice(kopii)) await fsp.rm(path.join(folderKopii(id), n.nazwa), { recursive: true, force: true }); na('log', { id, t: '[FH Client]: Kopia świata zapisana' }); na('stan'); return path.basename(cel);
  }
  const wylaczony = id => { znajdz(id); if (dziala.has(id)) throw new Error('Najpierw wyłącz serwer'); };
  async function przywrocKopie(id, n) { wylaczony(id); const z = path.join(folderKopii(id), nazwaKopii(n)); if (!fs.existsSync(z)) throw new Error('Nie ma takiej kopii'); if (swiaty(id).length) await zrobKopie(id); for (const x of swiaty(id)) await fsp.rm(path.join(gdzie(id), x), { recursive: true, force: true }); for (const x of fs.readdirSync(z)) await fsp.cp(path.join(z, x), path.join(gdzie(id), x), { recursive: true }); na('stan'); }
  async function usunKopie(id, n) { znajdz(id); await fsp.rm(path.join(folderKopii(id), nazwaKopii(n)), { recursive: true, force: true }); }
  /** Nowy świat: stary zostaje w kopii. */
  async function nowySwiat(id, ziarno, typ) { wylaczony(id); if (swiaty(id).length) await zrobKopie(id); for (const x of swiaty(id)) await fsp.rm(path.join(gdzie(id), x), { recursive: true, force: true }); zapiszOpcje(id, { 'level-seed': String(ziarno ?? '').slice(0, 64), 'level-type': typ }); na('stan'); }
  /** Świat z trybu jednoosobowego albo pobranej mapy. */
  async function wczytajSwiat(id, z) { wylaczony(id); if (!fs.existsSync(path.join(z, 'level.dat'))) throw new Error('W tym folderze nie ma świata. Wybierz folder, w którym leży plik level.dat'); if (swiaty(id).length) await zrobKopie(id); for (const x of swiaty(id)) await fsp.rm(path.join(gdzie(id), x), { recursive: true, force: true }); await fsp.cp(z, path.join(gdzie(id), czytajWl(id)['level-name'] || 'world'), { recursive: true, filter: p => path.basename(p) !== 'session.lock' }); na('stan'); }

  // ── Gracze ──
  const plikGraczy = { op: 'ops.json', biala: 'whitelist.json', ban: 'banned-players.json' };
  function gracze(id) { znajdz(id); const d = gdzie(id), z = n => new Set(czytaj(path.join(d, n), []).map(x => x.name)), o = z('ops.json'), b = z('whitelist.json'), x = z('banned-players.json'), sa = dziala.get(id)?.gracze ?? new Set(), w = new Set([...sa, ...o, ...b, ...x, ...czytaj(path.join(d, 'usercache.json'), []).map(q => q.name)]); return [...w].filter(Boolean).map(n => ({ nick: n, gra: sa.has(n), op: o.has(n), biala: b.has(n), ban: x.has(n) })).sort((a, b) => b.gra - a.gra || b.op - a.op || a.nick.localeCompare(b.nick)); }
  /** Działającemu serwerowi wysyłamy polecenie, a wyłączonemu zmieniamy plik. */
  async function gracz(id, co, nick, wl = true) {
    const s = znajdz(id); if (!/^\w{2,16}$/.test(nick)) throw new Error('Zły nick'); const P = { op: wl ? `op ${nick}` : `deop ${nick}`, biala: `whitelist ${wl ? 'add' : 'remove'} ${nick}`, ban: wl ? `ban ${nick}` : `pardon ${nick}`, wyrzuc: `kick ${nick}` }; if (!P[co]) throw new Error('Nieznana akcja');
    if (dziala.get(id)?.stan === 'dziala') { polecenie(id, P[co]); await new Promise(r => setTimeout(r, 700)); na('stan'); return gracze(id); } if (co === 'wyrzuc') throw new Error('Serwer jest wyłączony');
    const f = path.join(gdzie(id), plikGraczy[co]), l = czytaj(f, []).filter(x => x.name?.toLowerCase() !== nick.toLowerCase()); if (wl) { const k = await uuid(nick); if (!k) throw new Error('Nie ma konta premium o tym nicku'); l.push({ uuid: k.id.replace(/^(.{8})(.{4})(.{4})(.{4})(.{12})$/, '$1-$2-$3-$4-$5'), name: k.nazwa, ...(co === 'op' ? { level: 4, bypassesPlayerLimit: false } : co === 'ban' ? { created: new Date().toISOString().replace('T', ' ').replace(/\..*/, ' +0000'), source: 'FH Client', expires: 'forever', reason: 'Zbanowany' } : {}) }); } fs.writeFileSync(f, JSON.stringify(l, null, 2)); return gracze(id);
  }

  // ── Wygląd na liście serwerów i automatyka ──
  const ikona = id => { znajdz(id); try { return 'data:image/png;base64,' + fs.readFileSync(path.join(gdzie(id), 'server-icon.png')).toString('base64'); } catch { return null; } };
  function zmienIkone(id, png) { znajdz(id); const f = path.join(gdzie(id), 'server-icon.png'); if (!png) return fs.rmSync(f, { force: true }); if (png.readUInt32BE(0) !== 0x89504e47 || png.readUInt32BE(16) !== 64 || png.readUInt32BE(20) !== 64) throw new Error('Ikona musi być obrazkiem 64 na 64'); fs.writeFileSync(f, png); }
  function automat(id, z) { const s = znajdz(id), n = (v, m) => Math.min(m, Math.max(0, Math.round(+v) || 0)), a = { ...AUTO, ...s.auto }; if ('restart' in z) a.restart = !!z.restart; if ('kopieCo' in z) a.kopieCo = n(z.kopieCo, 48); if ('kopii' in z) a.kopii = Math.max(1, n(z.kopii, 50)); if ('pusty' in z) a.pusty = n(z.pusty, 600); if ('ogloszeniaCo' in z) a.ogloszeniaCo = n(z.ogloszeniaCo, 600); if (Array.isArray(z.ogloszenia)) a.ogloszenia = z.ogloszenia.map(t => String(t).replace(/[\r\n]+/g, ' ').trim().slice(0, 200)).filter(Boolean).slice(0, 20); zmienWpis(id, { auto: a }); na('stan'); return a; }
  const zasada = (id, k, v) => { if (!ZASADY.includes(k)) throw new Error('Nieznana zasada'); const m = /^1\.21\.(\d+)$/.exec(znajdz(id).mc), nowa = !/^1\./.test(znajdz(id).mc) || (m && +m[1] >= 11); polecenie(id, `gamerule ${nowa ? 'minecraft:' + (NOWE_ZASADY[k] ?? k.replace(/[A-Z]/g, c => '_' + c.toLowerCase())) : k} ${!!v}`); };
  const polecenie = (id, t) => { const w = dziala.get(id); if (!w?.p) throw new Error('Serwer jest wyłączony'); w.p.stdin.write(String(t).replace(/[\r\n]+/g, ' ').slice(0, 256) + '\n'); };
  const stop = id => { clearTimeout(ponowne.get(id)); const w = dziala.get(id); if (!w?.p) return; w.stan = 'zatrzymuje'; na('stan'); polecenie(id, 'stop'); setTimeout(() => dziala.get(id) === w && w.p.kill(), 30000).unref(); };
  const stopWszystkie = () => Promise.all([...dziala].map(([id, w]) => new Promise(ok => { if (!w.p) return ok(); w.p.once('exit', () => setTimeout(() => Promise.resolve(w.koniec).then(ok))); stop(id); setTimeout(ok, 15000); })));
  const zmien = (id, z) => { const l = lista(), s = l.find(s => s.id === id); if (!s) throw new Error('Nie ma takiego serwera'); if (Number.isInteger(z.ram)) s.ram = Math.min(32768, Math.max(1024, z.ram)); if (typeof z.nazwa === 'string' && z.nazwa.trim()) s.nazwa = z.nazwa.trim().slice(0, 32); if (typeof z.upnp === 'boolean') s.upnp = z.upnp; zapisz(l); na('stan'); return s; };
  const usun = async id => { znajdz(id); if (dziala.has(id)) throw new Error('Najpierw zatrzymaj serwer'); clearTimeout(ponowne.get(id)); await fsp.rm(gdzie(id), { recursive: true, force: true }); zapisz(lista().filter(s => s.id !== id)); };
  return { rekord: id => { const s = znajdz(id); return { ...rekord(s, dziala.get(id)?.adres ?? null), klucz: undefined }; }, dodajMod, dodajMody, wrzucMody, sprawdz, opcje, zapiszOpcje, kopie, zrobKopie, przywrocKopie, usunKopie, nowySwiat, wczytajSwiat, gracze, gracz, ikona, zmienIkone, automat, zasada, usunMod, zmienNazwe, lista: stan, utworz, start, stop, stopWszystkie, polecenie, zmien, usun, folder: id => (znajdz(id), gdzie(id)) };
}
// Adres gracza to nazwa.region.e4mc.link; natives.e4mc.link i adresy po https to serwery samego moda.
const adresZ = t => (/Domain assigned: ([\w.-]+\w)/.exec(t) ?? /(?<![\w./-])([\w-]+\.[\w-]+\.e4mc\.link)\b/.exec(t))?.[1] ?? null;
module.exports = { serwery, OPCJE, ZASADY, adresZ };
