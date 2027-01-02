// Przenoszenie z innych klientów i dzielenie się ustawieniami. Szukamy dopiero po kliknięciu, tylko w folderach klientów Minecrafta, i niczego w nich nie zmieniamy.
const fs = require('fs'), fsp = fs.promises, path = require('path'), crypto = require('crypto'), { opis } = require('./zgodnosc');
const KLIENCI = [[/modrinth|theseus/i, 'Modrinth App'], [/prism/i, 'Prism Launcher'], [/multimc/i, 'MultiMC'], [/polymc/i, 'PolyMC'], [/curseforge/i, 'CurseForge'], [/feather/i, 'Feather Client'], [/lunar/i, 'Lunar Client'], [/badlion/i, 'Badlion Client'], [/fanatic/i, 'Fanatic Client'], [/labymod/i, 'LabyMod'], [/salwyrr/i, 'Salwyrr Client'], [/atlauncher/i, 'ATLauncher'], [/gdlauncher/i, 'GDLauncher'], [/technic/i, 'Technic Launcher'], [/tlauncher/i, 'TLauncher'], [/sklauncher/i, 'SKLauncher'], [/hmcl/i, 'HMCL'], [/minecraft/i, 'Launcher Minecrafta']];
const NAZWA = /minecraft|modrinth|theseus|prism|multimc|polymc|curseforge|feather|lunar|badlion|fanatic|labymod|salwyrr|atlauncher|gdlauncher|technic|tlauncher|sklauncher|hmcl|craft/i;
const POMIN = /^(node_modules|assets|libraries|versions|saves|screenshots|logs|crash-reports|cache|caches|code cache|gpucache|blob_storage|local storage|session storage|indexeddb|jre|jdk|java|runtime|natives|bin|config|mods|resourcepacks|shaderpacks|backups|\.git|webcache.*|meta|metadata|icons|service worker|partitions|updates?)$/i;
/** Numer zapisu gry w options.txt mówi, na jakiej wersji ostatnio grano. */
const WERSJE = { 2586: '1.16.5', 2730: '1.17.1', 2975: '1.18.2', 3120: '1.19.2', 3337: '1.19.4', 3463: '1.20', 3465: '1.20.1', 3578: '1.20.2', 3698: '1.20.3', 3700: '1.20.4', 3837: '1.20.5', 3839: '1.20.6', 3953: '1.21', 3955: '1.21.1', 4080: '1.21.2', 4082: '1.21.3', 4189: '1.21.4', 4325: '1.21.5', 4435: '1.21.6', 4438: '1.21.7', 4440: '1.21.8', 4554: '1.21.9', 4556: '1.21.10', 4671: '1.21.11' };
const json = f => { try { return JSON.parse(fs.readFileSync(f, 'utf8')); } catch { return null; } }, lista = d => { try { return fs.readdirSync(d, { withFileTypes: true }); } catch { return []; } }, zNazwy = t => /(?:^|[^\d.])(1\.\d{1,2}(?:\.\d{1,2})?)(?![\d.])/.exec(t)?.[1] ?? null;
const opcje = f => { const m = new Map(); try { for (const w of fs.readFileSync(f, 'utf8').split(/\r?\n/)) { const i = w.indexOf(':'); if (i > 0) m.set(w.slice(0, i), w.slice(i + 1)); } } catch {} return m; };
/** Tego nie wysyłamy koledze: adres serwera, sprzęt, język i rzeczy, które ma tylko ten komputer. */
const PRYWATNE = /^(lastServer|resourcePacks|incompatibleResourcePacks|soundDevice|fullscreenResolution|override(Width|Height)|version|lang|onboardAccessibility|tutorialStep|joinedFirstServer|skipMultiplayerWarning|skipRealms32bitWarning|hideBundleTutorial|telemetry\w*|glDebugVerbosity|realmsNotifications|startedCleanly|preferredGraphicsBackend)$/;
const TAJNE = /account|token|session|auth|passw|secret|login|cookie|konto/i;

function przenosiny({ dom, minecraft, R, korzenie, postep = () => {} }) {
  let znane = new Map();
  /** Wersja gry i platforma: z plików launchera, z numeru w options.txt, a na końcu z nazwy folderu. */
  function rozpoznaj(d) {
    const cf = json(path.join(d, 'minecraftinstance.json')), gora = path.dirname(d), mmc = json(path.join(gora, 'mmc-pack.json')), at = json(path.join(d, 'instance.json')), mr = json(path.join(d, 'profile.json')); let mc = null, loader = '', nazwa = null;
    if (cf) { mc = cf.gameVersion; loader = cf.baseModLoader?.name ?? ''; nazwa = cf.name; }
    else if (mmc) { const k = Object.fromEntries((mmc.components ?? []).map(c => [c.uid, c.version])); mc = k['net.minecraft']; loader = Object.keys(k).join(' '); try { nazwa = /^name=(.+)$/m.exec(fs.readFileSync(path.join(gora, 'instance.cfg'), 'utf8'))?.[1].trim(); } catch {} }
    else if (at?.launcher) { mc = at.id; loader = at.launcher.loaderVersion?.type ?? ''; nazwa = at.launcher.name; } else if (mr?.metadata) { mc = mr.metadata.game_version; loader = mr.metadata.loader ?? ''; nazwa = mr.metadata.name; }
    const jary = lista(path.join(d, 'mods')).filter(x => x.isFile() && /\.jar$/i.test(x.name)).map(x => path.join(d, 'mods', x.name)), o = opcje(path.join(d, 'options.txt'));
    const ogon = d.split(path.sep).slice(-3).join(' '); mc = String(mc ?? WERSJE[o.get('version')] ?? zNazwy(ogon) ?? ''); if (!/^1\.\d+(\.\d+)?$/.test(mc)) mc = null;
    const fab = jary.slice(0, 12).filter(f => { try { return !!opis(f); } catch { return false; } }).length, platforma = /neoforge/i.test(loader) ? 'neoforge' : /quilt/i.test(loader) ? 'quilt' : /fabric/i.test(loader) || fab ? 'fabric' : /forge/i.test(loader) || jary.length ? 'forge' : 'fabric';
    return { mc, platforma, nazwa, jary, opcji: o.size };
  }
  const zip = (d, f) => lista(path.join(d, f)).filter(x => !x.name.startsWith('.') && (x.isDirectory() || /\.zip$/i.test(x.name)));
  function dodaj(d) {
    const p = path.resolve(d); if (p.startsWith(path.resolve(dom)) || [...znane.values()].some(x => x.folder === p)) return null; const r = rozpoznaj(p), paczki = zip(p, 'resourcepacks').length, shadery = zip(p, 'shaderpacks').length, swiaty = lista(path.join(p, 'saves')).filter(x => x.isDirectory()).length; if (!r.opcji && !r.jary.length && !paczki) return null;
    const klient = KLIENCI.find(([k]) => k.test(p))?.[1] ?? 'Inny klient', koniec = path.basename(p), n = r.nazwa ?? (/^\.?minecraft$/i.test(koniec) ? path.basename(path.dirname(p)) : koniec); let t = 0; for (const f of ['options.txt', 'mods', 'logs']) try { t = Math.max(t, fs.statSync(path.join(p, f)).mtimeMs); } catch {}
    const w = { id: crypto.createHash('sha1').update(p).digest('hex').slice(0, 12), folder: p, klient, nazwa: /^(roaming|local)$/i.test(n) || p === path.resolve(minecraft) ? '' : String(n).slice(0, 60), mc: r.mc, platforma: r.platforma, mody: r.jary.length, paczki, shadery, swiaty, ustawienia: r.opcji > 0, kiedy: t }; znane.set(w.id, w); return w;
  }
  const pokaz = ({ folder, ...x }) => x;
  /** Najwyżej 8 sekund i 8000 folderów, i tylko tam, gdzie nazwa mówi o Minecrafcie albo znanym kliencie. */
  async function szukaj() {
    znane = new Map(); const koniec = Date.now() + 8000, kolejka = []; let ile = 0; dodaj(minecraft);
    for (const [k, wszystko] of korzenie()) for (const x of lista(k)) if (x.isDirectory() && (wszystko || NAZWA.test(x.name))) kolejka.push([path.join(k, x.name), 0]);
    while (kolejka.length && Date.now() < koniec && ile++ < 8000) {
      const [d, g] = kolejka.shift(); if (path.resolve(d) === path.resolve(dom)) continue; if (ile % 200 === 0) { postep({ tekst: 'Szukam innych klientów', ile: Math.min(.95, ile / 4000) }); await new Promise(r => setImmediate(r)); }
      const l = lista(d), n = new Set(l.map(x => x.name.toLowerCase())), jary = l.some(x => x.isFile() && /\.jar$/i.test(x.name));
      if (n.has('options.txt') || n.has('mods') || n.has('resourcepacks')) dodaj(d); else if (jary && /mods/i.test(d)) modyLuzem(d);
      if (g < 5) for (const x of l) if (x.isDirectory() && (!POMIN.test(x.name) || (/^mods$/i.test(x.name) && !n.has('options.txt') && !n.has('config')))) kolejka.push([path.join(d, x.name), g + 1]);
    }
    postep(null); return [...znane.values()].sort((a, b) => b.kiedy - a.kiedy).slice(0, 60).map(pokaz);
  }
  /** Niektóre klienty trzymają własne mody gracza osobno, w folderze z numerem wersji. */
  function modyLuzem(d) { const p = path.resolve(d), jary = lista(p).filter(x => x.isFile() && /\.jar$/i.test(x.name)); if ([...znane.values()].some(x => x.folder === p || path.join(x.folder, 'mods') === p)) return; const w = { id: crypto.createHash('sha1').update(p).digest('hex').slice(0, 12), folder: p, luzem: true, klient: KLIENCI.find(([k]) => k.test(p))?.[1] ?? 'Inny klient', nazwa: 'Mody ' + (zNazwy(path.basename(p)) ?? path.basename(p)).slice(0, 40), mc: zNazwy(p.split(path.sep).slice(-3).join(' ')), platforma: 'fabric', mody: jary.length, paczki: 0, shadery: 0, swiaty: 0, ustawienia: false, kiedy: fs.statSync(p).mtimeMs }; znane.set(w.id, w); }
  function wskaz(d) { const w = dodaj(d) ?? [...znane.values()].find(x => x.folder === path.resolve(d)) ?? lista(d).filter(x => x.isDirectory()).map(x => dodaj(path.join(d, x.name))).find(Boolean); if (!w) throw new Error('W tym folderze nie ma ustawień ani modów z Minecrafta'); return pokaz(w); }

  /** Nowy profil z rzeczami z innego klienta. Oryginał zostaje nietknięty. */
  async function przenies(id, { mc, ustawienia = true, mody = true, paczki = true, shadery = true, swiaty = false, ram } = {}) {
    const z = znane.get(id); if (!z) throw new Error('Poszukaj klientów jeszcze raz'); mc = String(mc || z.mc || ''); if (!/^1\.\d+(\.\d+)?$/.test(mc)) throw new Error('Wybierz wersję Minecrafta');
    const { profil: p, brak } = await R.utworz({ nazwa: [z.klient, z.nazwa].filter(Boolean).join(' ').slice(0, 40), mc, platforma: z.platforma, ram, fps: true }), d = R.folder(p.id), w = { id: p.id, nazwa: p.nazwa, mody: 0, paczki: 0, shadery: 0, swiaty: 0, ustawienia: false, nie: [], brak };
    try {
      if (mody && z.mody) {
        postep({ tekst: 'Przenoszę mody', ile: .3 }); const f = z.luzem ? z.folder : path.join(z.folder, 'mods'), id = f => { try { return opis(f)?.id; } catch { return null; } }, sa = new Set(lista(path.join(d, 'mods')).map(x => id(path.join(d, 'mods', x.name))).filter(Boolean)), l = lista(f).filter(x => x.isFile() && /\.jar$/i.test(x.name)).map(x => path.join(f, x.name)).filter(x => { const i = id(x); return !(i && sa.has(i)) && !/^(fhclient|lunar|feather|badlion|fanatic)/i.test(i ?? path.basename(x)); });
        const r = await R.wrzuc(p.id, l); w.mody = r.typy.mod ?? 0; w.nie = r.nie;
      }
      for (const [typ, folder, wl] of [['paczki', 'resourcepacks', paczki], ['shadery', 'shaderpacks', shadery], ['swiaty', 'saves', swiaty]]) if (wl && !z.luzem) { const l = folder === 'saves' ? lista(path.join(z.folder, folder)).filter(x => x.isDirectory()) : zip(z.folder, folder); let i = 0; for (const x of l) { postep({ tekst: { paczki: 'Przenoszę paczki zasobów', shadery: 'Przenoszę shadery', swiaty: 'Przenoszę światy' }[typ], ile: i++ / l.length }); await fsp.cp(path.join(z.folder, folder, x.name), path.join(d, folder, x.name), { recursive: true, force: true }); w[typ]++; } if (folder === 'shaderpacks') for (const x of lista(path.join(z.folder, folder))) if (x.isFile() && /\.txt$/i.test(x.name)) await fsp.copyFile(path.join(z.folder, folder, x.name), path.join(d, folder, x.name)); }
      if (ustawienia) {
        postep({ tekst: 'Przenoszę ustawienia', ile: .9 }); const zrodlo = z.ustawienia ? z.folder : minecraft, o = opcje(path.join(zrodlo, 'options.txt')); if (o.size) { const n = opcje(path.join(d, 'options.txt')); for (const [k, v] of o) n.set(k, v); if (!paczki) { n.delete('resourcePacks'); n.delete('incompatibleResourcePacks'); } fs.writeFileSync(path.join(d, 'options.txt'), [...n].map(([k, v]) => `${k}:${v}`).join('\n') + '\n'); w.ustawienia = true; }
        try { await fsp.copyFile(path.join(z.folder, 'servers.dat'), path.join(d, 'servers.dat')); } catch {} if (!z.luzem) await ustawieniaModow(path.join(z.folder, 'config'), path.join(d, 'config'));
      }
      return w;
    } catch (e) { await R.usun(p.id).catch(() => {}); throw e; } finally { postep(null); }
  }
  /** Ustawienia modów to małe pliki tekstowe. Niczego, co wygląda na konto albo klucz, nie bierzemy. */
  async function ustawieniaModow(z, d, g = 0, licz = { n: 0 }) { for (const x of lista(z)) { if (licz.n > 3000 || TAJNE.test(x.name) || /^fhclient/i.test(x.name)) continue; const a = path.join(z, x.name), b = path.join(d, x.name); if (x.isDirectory()) { if (g < 4) await ustawieniaModow(a, b, g + 1, licz); } else if (x.isFile() && /\.(json5?|toml|properties|txt|cfg|conf|ya?ml|ini)$/i.test(x.name) && fs.statSync(a).size < 2e6) { licz.n++; await fsp.mkdir(d, { recursive: true }); await fsp.copyFile(a, b); } } }

  // ── Ustawienia do wysłania koledze: sterowanie, grafika, HUD i wygląd launchera ──
  const zwykla = v => typeof v === 'boolean' || (typeof v === 'number' && Number.isFinite(v)) || (typeof v === 'string' && v.length <= 200) || v === null;
  function hudDoWyslania(h) { const o = {}; for (const [k, v] of Object.entries(h ?? {})) { if (!/^[a-zA-Z0-9]{1,24}$/.test(k) || ['uklady', 'ukladSerwera', 'kolo', 'zaznaczone', 'hud'].includes(k)) continue; if (zwykla(v) || (Array.isArray(v) && v.length <= 8 && v.every(zwykla))) o[k] = v; }
    o.hud = {}; for (const [k, v] of Object.entries(h?.hud ?? {})) if (/^[a-zA-Z0-9]{1,24}$/.test(k) && v && typeof v === 'object' && !Array.isArray(v)) { o.hud[k] = Object.fromEntries(Object.entries(v).filter(([a, b]) => /^[a-zA-Z0-9]{1,24}$/.test(a) && zwykla(b))); if (/^obraz/.test(k)) delete o.hud[k].tekst; } return o; }
  function zapisz(id, wyglad = {}) { const p = R.profil(id), d = R.folder(id); return { fh: 1, nazwa: p.nazwa, mc: p.mc, opcje: Object.fromEntries([...opcje(path.join(d, 'options.txt'))].filter(([k, v]) => /^[\w.]{1,80}$/.test(k) && !PRYWATNE.test(k) && v.length <= 200)), hud: hudDoWyslania(json(path.join(d, 'config', 'fhclient.json'))), wyglad: Object.fromEntries(Object.entries(wyglad ?? {}).filter(([k, v]) => /^[a-zA-Z]{2,14}$/.test(k) && /^[#\w.,-]{0,30}$/.test(String(v)))) }; }
  /** Poprzednie ustawienia zostają w kopii, więc zawsze można wrócić. */
  function wczytaj(id, u) {
    if (u?.fh !== 1 || typeof u.opcje !== 'object' || !u.opcje) throw new Error('To nie są ustawienia FH Client'); const d = R.folder(id), fo = path.join(d, 'options.txt'), fh = path.join(d, 'config', 'fhclient.json'), stare = { opcje: null, hud: null }; try { stare.opcje = fs.readFileSync(fo, 'utf8'); } catch {} try { stare.hud = fs.readFileSync(fh, 'utf8'); } catch {} fs.mkdirSync(path.join(d, 'config'), { recursive: true }); fs.writeFileSync(path.join(d, 'config', 'fhclient-kopia.json'), JSON.stringify(stare));
    const o = opcje(fo); for (const [k, v] of Object.entries(u.opcje)) if (/^[\w.]{1,80}$/.test(k) && !PRYWATNE.test(k) && typeof v === 'string' && v.length <= 200 && !/[\r\n]/.test(v)) o.set(k, v); fs.writeFileSync(fo, [...o].map(([k, v]) => `${k}:${v}`).join('\n') + '\n');
    const teraz = json(fh) ?? {}, nowy = hudDoWyslania(u.hud), ten = (a, b) => a === undefined || a === null || (typeof a === typeof b && Array.isArray(a) === Array.isArray(b)), { hud, ...reszta } = nowy; for (const [k, v] of Object.entries(reszta)) if (ten(teraz[k], v)) teraz[k] = v;
    teraz.hud = { ...teraz.hud }; for (const [k, v] of Object.entries(hud)) teraz.hud[k] = { ...teraz.hud[k], ...Object.fromEntries(Object.entries(v).filter(([a, b]) => ten(teraz.hud[k]?.[a], b))) }; fs.writeFileSync(fh, JSON.stringify(teraz, null, 2)); return { nazwa: String(u.nazwa ?? '').slice(0, 40), wyglad: zapiszWyglad(u.wyglad) };
  }
  const zapiszWyglad = w => Object.fromEntries(Object.entries(w && typeof w === 'object' ? w : {}).filter(([k, v]) => ['kolor', 'tecza', 'poza', 'drobinki', 'wielkosc', 'patrzy', 'kreci', 'losowo'].includes(k) && /^[#\w.,-]{0,30}$/.test(String(v))));
  function cofnij(id) { const d = R.folder(id), f = path.join(d, 'config', 'fhclient-kopia.json'), k = json(f); if (!k) throw new Error('Nie ma poprzednich ustawień'); if (k.opcje !== null) fs.writeFileSync(path.join(d, 'options.txt'), k.opcje); if (k.hud !== null) fs.writeFileSync(path.join(d, 'config', 'fhclient.json'), k.hud); fs.rmSync(f); }
  return { szukaj, wskaz, przenies, zapisz, wczytaj, cofnij };
}
/** Miejsca na Windowsie, w których klienty trzymają pliki: [folder, czy brać wszystkie podfoldery]. */
const korzenieWindows = (env, dom) => [[env.APPDATA, false], [env.LOCALAPPDATA, false], [dom, false], [path.join(dom, 'Desktop'), false], [path.join(dom, 'Documents'), false], [path.join(dom, 'Downloads'), false], [env.LOCALAPPDATA && path.join(env.LOCALAPPDATA, 'Programs'), false]].filter(([k]) => k);
module.exports = { przenosiny, korzenieWindows };
