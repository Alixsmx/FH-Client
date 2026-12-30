// Cała logika launchera bez Electrona, żeby dało się ją testować zwykłym node.
const fs = require('fs'), fsp = fs.promises, path = require('path'), crypto = require('crypto'), { konflikty, opis, pasuje, coToJest, wizytowka } = require('./zgodnosc'), { czytajPaczke, zrobZip } = require('./paczki'), { platforma: plat, LOADERY, FABRICOWE, NAZWY: PLATFORMY } = require('./platformy'), { opcjeJavy, domyslnyRam, sprzetTeraz } = require('./java');

const MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const FABRIC = 'https://meta.fabricmc.net/v2/versions/loader', MODRINTH = 'https://api.modrinth.com/v2';
const FOLDERY = { mod: 'mods', resourcepack: 'resourcepacks', shader: 'shaderpacks' };
// Iris przed Sodium: wskazuje dokładną wersję Sodium, z którą działa.
const PACZKA_FPS = ['fabric-api', 'iris', 'sodium', 'lithium', 'ferrite-core', 'immediatelyfast', 'entityculling', 'modernfix|TjSm1wrD', 'krypton', 'dynamic-fps', 'c2me-fabric', 'entitytexturefeatures', 'moreculling', 'badoptimizations', 'scalablelux', 'better-block-entities', 'ebe-newer', 'particle-core'];
/** Kiedyś w paczce. W pomiarach Sodium Extra zabierał około 10% FPS w każdej klatce, a to, czego używaliśmy, mod FH robi sam. */
const WYCOFANE = { veinminer: /^(veinminer|silk)/i, 'sodium-extra': /^sodium-extra/i };
/** Potrzebne tylko razem z czymś w podanym folderze. Bez tego śpią: plik zostaje, ale gra go nie wczytuje i nie traci na niego FPS-ów. */
const SPIOCHY = [[/^iris/i, 'shaderpacks'], [/^entity_?texture_?features/i, 'resourcepacks']];
/** Test do rankingu jest u każdego taki sam: najszybsza wersja gry z menu FH i 8 chunków. Te same liczby ma mod (Sceny.java). */
const TEST = { mc: '1.21.4', chunki: 8 };
/** Tu Iris prosi o Sodium, z którym MoreCulling wywraca grę. Bierzemy nowsze, sprawdzone w grze razem z Irisem. */
const SODIUM = { '1.21.2': 'mc1.21.3-0.6.8-fabric', '1.21.3': 'mc1.21.3-0.6.8-fabric' };
// Tylko tam, gdzie sprawdziliśmy je w grze: ebe-newer na 1.21.5 wywraca Minecrafta, a na 1.21.4 daje 37% FPS przy skrzyniach.
const TYLKO = { 'better-block-entities': /^1\.21(\.([16789]|10|11))?$/, 'ebe-newer': /^1\.21\.4$/, 'particle-core': /^1\.21(\.\d+)?$/ };
// Te same mody na innych platformach. Czego autor nie wydał, to po prostu pomijamy.
const PACZKI = { fabric: PACZKA_FPS, quilt: PACZKA_FPS,
  neoforge: ['iris', 'sodium', 'lithium', 'ferrite-core', 'immediatelyfast', 'entityculling', 'modernfix|TjSm1wrD', 'dynamic-fps', 'c2me-neoforge', 'entitytexturefeatures', 'moreculling', 'badoptimizations', 'scalablelux'],
  forge: ['embeddium', 'oculus', 'ferrite-core', 'immediatelyfast', 'entityculling', 'modernfix|TjSm1wrD', 'dynamic-fps', 'badoptimizations', 'entitytexturefeatures', 'radium'] }; // Canary i Radium to dwie przeróbki tego samego moda, razem wywracają grę
// Nvidium rysuje świat na kartach NVIDIA (GTX 16xx, RTX) dużo szybciej, ale wymaga konkretnej wersji Sodium. Włącza go gracz w ustawieniach profilu.
const TURBO = 'nvidium';
const MAKS_OPCJE = { simulationDistance: 5, particles: 2, renderClouds: '"false"', entityShadows: false, ao: false, biomeBlendRadius: 0, entityDistanceScaling: 0.5, graphicsMode: 0, graphicsPreset: '"custom"', cutoutLeaves: false, textureFiltering: 0, maxAnisotropyBit: 1, weatherRadius: 3, inactivityFpsLimit: '"minimized"', enableVsync: false, maxFps: 260 };
// Rzeczy, które Sodium potrafi wyłączyć, a gra bez nich dalej wygląda normalnie.
const MAKS_SODIUM = { quality: { weather_quality: 'FAST', leaves_quality: 'FAST', enable_vignette: false }, performance: { animate_only_visible_textures: true, use_entity_culling: true, use_fog_occlusion: true, use_block_face_culling: true } };
const MAKS_BEZ = /^(iris|entitytexturefeatures|entity_texture_features)/i;
/** Od tej liczby w górę kolor to dowolne RGB, jak w Ustawienia.WLASNY. */
const KOLOR = 0x2000000; // najwyższy numer koloru: 0x1rrggbb to dowolny kolor, a 0x2000000 to tęcza
// Wygląd całego HUD-u: [domyślnie, od, do], te same nazwy co w Ustawienia.java.
const HUD_OGOLNE = { kolor: [0, 0, KOLOR], wielkosc: [100, 50, 200], tlo: [70, 0, 100], ramka: [true], ramkaStyl: [0, 0, 6], kolorHud: [0, 0, KOLOR], kolorRamki: [0, 0, KOLOR], kolorTla: [0, 0, KOLOR], mnoznik: [20, 11, 100], bujanie: [0, 0, 10], ekwipunek: [1, 0, 3], menuGry: [1, 0, 3], rekaWielkosc: [100, 20, 200], rekaDruga: [100, 20, 200], tecza: [false], cien: [true], szczyt: [true], podbity: [false], cel: [0, 0, 240], limitBytow: [100, 0, 300], zasiegOzdob: [48, 0, 128], bezDeszczu: [false] };
const TRYBY = {
  slaby: { renderDistance: 5, simulationDistance: 5, entityShadows: false, particles: 2, mipmapLevels: 1, biomeBlendRadius: 0, ao: false, entityDistanceScaling: 0.5, renderClouds: '"false"', graphicsMode: 0, inactivityFpsLimit: '"minimized"' },
  fps: { renderDistance: 8, simulationDistance: 5, entityShadows: false, particles: 2, mipmapLevels: 2, biomeBlendRadius: 0, ao: false, entityDistanceScaling: 0.75 },
  pvp: { renderDistance: 12, simulationDistance: 6, entityShadows: false, particles: 1, mipmapLevels: 4, biomeBlendRadius: 1, entityDistanceScaling: 1.0 },
  ladny: { renderDistance: 32, simulationDistance: 10, entityShadows: true, particles: 0, mipmapLevels: 4, biomeBlendRadius: 2, entityDistanceScaling: 1.0 },
};

/** Drugi adres to ten sam ranking i te same dane, zanim główny zostanie opublikowany. */
const RANKING = ['https://fhclient.netlify.app/ranking', 'https://agent-6b3476551069194de5d296bc--fhclient.netlify.app/ranking'];
const DOLACZ = path.join('config', 'fhclient-dolacz.txt');
const bezpieczna = n => { const b = path.basename(String(n).replace(/\\/g, '/')); if (!b || b.startsWith('.') || /[<>:"|?*\x00-\x1f]/.test(b)) throw new Error('Zła nazwa pliku: ' + n); return b; };
const czytaj = (p, brak) => { try { return JSON.parse(fs.readFileSync(p, 'utf8')); } catch { return brak; } };
// Zapis przez plik tymczasowy: zanik prądu nie zostawi połowy pliku.
const zapisz = (p, d) => { fs.mkdirSync(path.dirname(p), { recursive: true }); fs.writeFileSync(p + '.tmp', JSON.stringify(d, null, 2)); fs.renameSync(p + '.tmp', p); };

function rdzen({ dom, minecraft, mody, wersja = '0', pobierz = fetch, postep = () => {}, platformy: PL = null, sprzet = sprzetTeraz() }) {
  const PLIK = path.join(dom, 'profile.json'), gdzie = id => path.join(dom, 'profile', id);
  const pamiec = new Map();
  const zapytaj = async (url, opcje = {}) => {
    const r = await pobierz(url, { ...opcje, headers: { 'User-Agent': `Alixsmx/FH-Client/${wersja}`, ...opcje.headers }, signal: AbortSignal.timeout(opcje.czas ?? 20000) });
    if (!r.ok) { const e = new Error(`${new URL(url).host} odpowiedział ${r.status}`); e.status = r.status; throw e; }
    return r;
  };
  const json = async (url, ile = 300000) => {
    const p = pamiec.get(url); if (p && Date.now() - p.kiedy < ile) return p.dane;
    const dane = await (await zapytaj(url)).json(); if (pamiec.size > 200) pamiec.clear(); pamiec.set(url, { dane, kiedy: Date.now() }); return dane;
  };

  const profile = () => czytaj(PLIK, []);
  const profil = id => { const p = profile().find(p => p.id === id); if (!p) throw new Error('Nie ma takiego profilu'); return p; };
  const zmien = (id, z) => { const l = profile(), p = l.find(p => p.id === id); if (!p) throw new Error('Nie ma takiego profilu'); Object.assign(p, z); zapisz(PLIK, l); return p; };
  const spis = id => czytaj(path.join(gdzie(id), 'fh.json'), {});
  const zapiszSpis = (id, s) => zapisz(path.join(gdzie(id), 'fh.json'), s);

  async function wersje() {
    const kopia = path.join(dom, 'wersje.json');
    try {
      const [m, f] = await Promise.all([json(MANIFEST), json('https://meta.fabricmc.net/v2/versions/game').catch(() => [])]), z = new Set(f.map(v => v.version));
      const w = m.versions.map(v => ({ id: v.id, typ: v.type, data: v.releaseTime, fabric: z.has(v.id) })); zapisz(kopia, w); return w;
    } catch (e) { const w = czytaj(kopia, null); if (w) return w; throw e; }
  }

  async function utworz({ nazwa, mc, platforma, fabric = true, tryb = 'pvp', ram = 4096, fps = true, goly = false, opcje = {} }) {
    platforma ??= fabric ? 'fabric' : 'vanilla'; if (!['fabric', 'quilt', 'neoforge', 'forge', 'vanilla'].includes(platforma)) throw new Error('Nieznana platforma'); fabric = FABRICOWE.has(platforma); const zMod = platforma !== 'vanilla';
    nazwa = String(nazwa || '').trim().slice(0, 40) || 'FH ' + mc;
    if (!/^[\w.+ -]{1,60}$/.test(mc)) throw new Error('Zła wersja gry');
    const id = crypto.randomBytes(6).toString('hex'), p = { id, nazwa, mc, fabric, platforma, ram, tryb, utworzony: Date.now(), grany: 0, paczka: zMod && !!fps, mialPaczke: [] };
    if (zMod) p.loader = await loader(mc, platforma);
    const d = gdzie(id); for (const f of Object.values(FOLDERY)) fs.mkdirSync(path.join(d, f), { recursive: true });
    fs.writeFileSync(path.join(d, 'options.txt'), Object.entries({ maxFps: 260, enableVsync: false, lang: 'pl_pl', ...TRYBY[tryb], ...opcje }).map(([k, v]) => `${k}:${v}`).join('\n') + '\n');
    try { fs.copyFileSync(path.join(minecraft, 'servers.dat'), path.join(d, 'servers.dat')); } catch {}
    zapisz(PLIK, [...profile(), p]);
    const brak = zMod && !goly ? await dolozPaczke(id, fps ? PACZKI[platforma] : fabric ? ['fabric-api'] : []) : [];
    if (tryb === 'slaby') { // stare i słabe komputery: niższa rozdzielczość świata, mniej postaci i pilnowanie 60 FPS
      zapiszHud(id, {}, { cel: 60, limitBytow: 30, zasiegOzdob: 16 }); if (fabric && fps) { await maks(id, true); await skala(id, 70).catch(() => {}); }
    }
    postep(null); return { profil: profil(id), brak };
  }

  /** Kilka modów naraz: najnowsze pasujące wersje, potem dopasowanie ich do siebie. Zwraca, czego nie ma i co się wykluczało. */
  async function instalujWiele(id, lista, typ) {
    const brak = [], przed = new Set(zawartosc(id).map(x => x.projekt)); if (!Array.isArray(lista) || lista.length > 60) throw new Error('Za dużo naraz');
    for (const [i, m] of lista.entries()) { postep({ tekst: `Pobieram: ${m.tytul}`, ile: i / lista.length }); try { await instaluj(id, m.id, typ); } catch (e) { brak.push({ tytul: m.tytul, czemu: /^Brak wersji/.test(e.message) ? 'nie ma wersji na Minecraft ' + profil(id).mc : e.message }); } }
    const uwagi = typ === 'mod' ? await pogodz(id) : []; postep(null); return { dodane: zawartosc(id).filter(x => !przed.has(x.projekt)).length, brak, uwagi, sprawdzone: typ === 'mod' ? wlaczoneMody(id).length : 0 };
  }

  // ── Statystyki i test FPS: czytamy to, co zapisała gra ──
  function statystyki(uuid) {
    const w = { fh: 0, dzis: 0, starty: 0, dni: {}, czas: 0, moby: 0, gracze: 0, smierci: 0, bloki: 0, droga: 0, swiaty: 0 }, id = String(uuid ?? '').replace(/-/g, '').replace(/^(.{8})(.{4})(.{4})(.{4})(.{12})$/, '$1-$2-$3-$4-$5'), d0 = new Date(), dzis = `${d0.getFullYear()}-${String(d0.getMonth() + 1).padStart(2, '0')}-${String(d0.getDate()).padStart(2, '0')}`;
    for (const d of [minecraft, ...profile().map(p => gdzie(p.id))]) {
      const c = czytaj(path.join(d, 'config', 'fhclient-czas.json'), {}); w.fh += c.razem || 0; w.starty += c.starty || 0; for (const [k, v] of Object.entries(c.dni ?? {})) w.dni[k] = (w.dni[k] ?? 0) + v;
      let s = []; try { s = fs.readdirSync(path.join(d, 'saves'), { withFileTypes: true }).filter(x => x.isDirectory() && x.name !== 'FH Test FPS'); } catch {} w.swiaty += s.length;
      for (const x of s) { const t = czytaj(path.join(d, 'saves', x.name, 'stats', id + '.json'), {}).stats, u = t?.['minecraft:custom'] ?? {}; w.czas += (u['minecraft:play_time'] ?? 0) * 50; w.moby += u['minecraft:mob_kills'] ?? 0; w.gracze += u['minecraft:player_kills'] ?? 0; w.smierci += u['minecraft:deaths'] ?? 0; w.bloki += Object.values(t?.['minecraft:mined'] ?? {}).reduce((a, b) => a + b, 0); w.droga += Object.entries(u).reduce((a, [k, v]) => a + (k.endsWith('_one_cm') ? v : 0), 0); }
    }
    w.dzis = w.dni[dzis] ?? 0; return w;
  }
  const testy = () => profile().flatMap(p => (czytaj(path.join(gdzie(p.id), 'config', 'fhclient-test.json'), {}).l ?? []).map(w => ({ ...w, profil: p.nazwa, id: p.id }))).sort((a, b) => b.kiedy - a.kiedy);
  /** Tylko wyniki z obecnego testu. Dawne, z 12 chunków i różnych wersji gry, nie dają się z nimi porównać. */
  const zTestu = l => (l ?? []).filter(x => x.mc === `${TEST.mc}/${TEST.chunki}`).map(x => ({ ...x, mc: TEST.mc }));
  const ranking = async () => { for (const u of RANKING) try { return zTestu((await (await zapytaj(u, { czas: 12000 })).json()).lista); } catch (e) { if (u === RANKING.at(-1)) throw e; } };
  /** Profil z samym Fabric API: pokazuje, ile FPS ma Minecraft bez modów na tym komputerze. */
  const DO_TESTU = { onboardAccessibility: false, tutorialStep: 'none', pauseOnLostFocus: false }; // test ma się zacząć sam, też przy pierwszym włączeniu profilu
  async function zwyklyProfil(mc = TEST.mc) { const p = profile().find(p => p.czysty && p.mc === mc); if (p) return p.id; const n = await utworz({ nazwa: 'Zwykły ' + mc, mc, fps: false, tryb: 'fps', opcje: DO_TESTU }); zmien(n.profil.id, { czysty: true }); return n.profil.id; }
  /** Osobny profil do testu: zawsze ta sama wersja i sama paczka FPS, więc mody i ustawienia gracza nie zmieniają wyniku. Kto go nie ma, temu pobiera się sam. */
  async function testowyProfil() { let p = profile().find(p => p.test && p.mc === TEST.mc); if (!p) { ({ profil: p } = await utworz({ nazwa: 'Test FPS', mc: TEST.mc, tryb: 'fps', opcje: DO_TESTU })); p = zmien(p.id, { test: true }); } if (!p.maks) await maks(p.id, true); postep(null); return p.id; }
  const testPrzyStarcie = id => { const f = path.join(gdzie(id), 'config', 'fhclient-autotest'); fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, String(Date.now())); };

  // ── Szukanie skinów po opisie, np. „dark” ──
  // Baza jest pełna pociętych kawałków postaci („LEG_RIGHT_2”), więc bierzemy kolejne strony, aż uzbiera się pełna strona całych skinów.
  const SZUKANIA = new Map(), KAWALEK = /(?:^|_)(?:leg|arm|head|body|torso|chest|hand|foot)(?:_|$)/i, NA_STRONIE = 24;
  async function dociagnij(z) {
    const q = { size: 64, filter: z.co }; let l = null;
    if (!z.stare) try { const d = await json(`https://api.mineskin.org/v2/skins?${new URLSearchParams(z.po ? { ...q, after: z.po } : q)}`); l = d.skins.map(s => [s.name, s.texture]); z.po = d.pagination?.next?.after ?? null; z.koniec = !z.po || !l.length; } catch { z.stare = true; }
    if (!l) { const d = await json(`https://api.mineskin.org/get/list/${z.nr++}?${new URLSearchParams(q)}`); l = (d.skins ?? []).map(s => [s.name, s.url]); z.koniec = l.length < 64; }
    for (const [n, t] of l) { const hash = String(t ?? '').split('/').pop(), nazwa = String(n ?? '').trim(); if (!nazwa || KAWALEK.test(nazwa) || !/^[0-9a-f]{30,64}$/.test(hash) || z.byly.has(hash)) continue; z.byly.add(hash); z.l.push({ nazwa: nazwa.slice(0, 40), hash }); }
  }
  async function szukajSkina(co, strona = 0) {
    const q = String(co ?? '').trim().slice(0, 40), nr = Math.max(0, strona | 0); let z = SZUKANIA.get(q); if (!z || Date.now() - z.kiedy > 600000) { if (SZUKANIA.size > 30) SZUKANIA.clear(); SZUKANIA.set(q, z = { co: q, l: [], byly: new Set(), po: null, nr: 0, stare: false, koniec: false, kiedy: Date.now() }); }
    const ile = (nr + 1) * NA_STRONIE; for (let i = 0; i < 6 && z.l.length <= ile && !z.koniec; i++) try { await (z.praca ??= dociagnij(z).finally(() => { z.praca = null; })); } catch (e) { if (z.l.length <= nr * NA_STRONIE) throw new Error('Baza skinów nie odpowiada. Spróbuj za chwilę.'); break; }
    return { lista: z.l.slice(nr * NA_STRONIE, ile), dalej: z.l.length > ile || !z.koniec };
  }
  /** Obrazek jednego skina, z pamięci na dysku. Każdy ładuje się osobno, więc jeden wolny nie wstrzymuje reszty. */
  async function skinObraz(hash) {
    if (!/^[0-9a-f]{30,64}$/.test(hash)) throw new Error('Nie ma takiego skina'); const f = path.join(dom, 'skiny-podglad', hash + '.png'); let b; try { b = fs.readFileSync(f); } catch {}
    for (let i = 0; !b && i < 2; i++) try { b = Buffer.from(await (await zapytaj('https://textures.minecraft.net/texture/' + hash, { czas: 9000 })).arrayBuffer()); } catch (e) { if (i) throw e; }
    if (b.length > 100000 || b.length < 24 || b.readUInt32BE(16) !== 64) throw new Error('To nie jest skin'); if (!fs.existsSync(f)) { fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, b); } return 'data:image/png;base64,' + b.toString('base64');
  }

  // Dokłada mody, których profil jeszcze nie dostał. Usuniętych przez gracza nie przywraca, a nowe z aktualizacji FH Client trafią też do starych profili.
  async function dolozPaczke(id, lista) {
    const brak = [], mial = new Set(profil(id).mialPaczke), nowe = lista.filter(s => !mial.has(s) && (TYLKO[s]?.test(profil(id).mc) ?? true));
    for (const [i, slug] of nowe.entries()) {
      const nazwy = slug.split('|'); postep({ tekst: `Mody FPS: ${nazwy[0]}`, ile: i / nowe.length });
      if (Object.values(spis(id)).some(m => nazwy.includes(m.slug))) { mial.add(slug); continue; }
      try { for (const [j, n] of nazwy.entries()) try { await instaluj(id, n, 'mod'); break; } catch (e) { if (j === nazwy.length - 1) throw e; } mial.add(slug); } catch (e) { brak.push(nazwy[0]); if (/^Brak wersji/.test(e.message) || e.status === 404) mial.add(slug); }
    }
    zmien(id, { mialPaczke: [...mial] }); if (nowe.length) await pogodz(id); postep(null); return brak;
  }

  // Gdy dwa mody się wykluczają, gra w ogóle by nie wstała. Szukamy zgodnej wersji, a w ostateczności wyłączamy jeden z nich.
  const wlaczoneMody = id => { const s = spis(id); return zawartosc(id).filter(x => x.typ === 'mod' && x.wlaczony).map(x => ({ ...x, sciezka: path.join(gdzie(id), 'mods', x.plik), wersja: s[x.projekt]?.wersja })); };
  const klopoty = id => konflikty(wlaczoneMody(id), { minecraft: profil(id).mc });
  const PODSTAWA = /^(sodium-fabric|sodium-mc|fabric-api|fabric-language)/i, klucz = x => x.projekt ?? x.plik;
  async function pogodz(id) {
    const uwagi = [], bylo = new Set(), zgaszone = [], p0 = profil(id), { mc } = p0, q = new URLSearchParams({ game_versions: JSON.stringify([mc]), loaders: JSON.stringify(LOADERY[plat(p0)]) }); if (!FABRICOWE.has(plat(p0))) return uwagi;
    for (let runda = 0; runda < 40; runda++) {
      const [k] = klopoty(id); if (!k) break; const { kto, z } = k, para = klucz(kto) + '|' + (z ? klucz(z) : '');
      const nadal = () => klopoty(id).some(x => klucz(x.kto) === klucz(kto) && (x.z ? klucz(x.z) : '') === (z ? klucz(z) : '') || (z && klucz(x.kto) === klucz(z) && x.z && klucz(x.z) === klucz(kto)));
      if (kto.projekt && z?.projekt && !bylo.has(para)) {
        bylo.add(para); postep({ tekst: `Dopasowuję: ${kto.tytul} i ${z.tytul}`, ile: Math.min(.95, runda / 8) });
        const [w, wz] = await Promise.all([kto, z].map(x => json(`${MODRINTH}/project/${x.projekt}/version?${q}`).catch(() => []))), data = Date.parse(wz.find(v => v.id === z.wersja)?.date_published), od = v => Math.abs(Date.parse(v.date_published) - data);
        // Najpierw kilka kolejnych starszych, żeby zostać przy możliwie nowej, a potem wydane w podobnym czasie co drugi mod.
        const starsze = w.slice(w.findIndex(v => v.id === kto.wersja) + 1).slice(0, 8), bliskie = data ? w.filter(v => v.id !== kto.wersja && !starsze.includes(v)).sort((a, b) => od(a) - od(b)).slice(0, 6) : []; let ok = false;
        for (const v of [...starsze, ...bliskie]) { try { await instaluj(id, kto.projekt, 'mod', new Set([z.projekt]), { wersja: v.id, przez: z.projekt }); } catch { continue; } if (!nadal()) { ok = true; break; } }
        if (ok) continue;
      }
      // Nazwa pliku mogła się zmienić przy szukaniu, więc bierzemy ją na nowo.
      const x = !z || PODSTAWA.test(z.plik) ? kto : PODSTAWA.test(kto.plik) ? z : kto, teraz = wlaczoneMody(id).find(m => klucz(m) === klucz(x)); if (!teraz) continue;
      await przelacz(id, 'mod', teraz.plik, false); zgaszone.push([teraz.plik, `${x.tytul} wyłączony, bo nie działa z ${x === kto ? z?.tytul ?? k.czego : kto.tytul}`]);
    }
    // Mod mógł wypaść przez coś, co potem samo wypadło. Taki wraca.
    for (const [plik, czemu] of zgaszone) { await przelacz(id, 'mod', plik, true); if (!klopoty(id).length) continue; await przelacz(id, 'mod', plik, false); uwagi.push(czemu); }
    return uwagi;
  }
  /** Najnowsze pasujące wersje całej paczki FPS, np. po Turbo, które cofnęło Sodium. */
  async function odnowPaczke(id) {
    const s = Object.values(spis(id)), jest = PACZKA_FPS.filter(x => x.split('|').some(n => s.some(m => m.slug === n))), { maks } = profil(id), iris = jest.includes('iris');
    for (const [i, x] of jest.entries()) { const n = x.split('|').find(n => s.some(m => m.slug === n)); if (n === 'sodium' && iris) continue; /* wersję Sodium wybiera Iris */ postep({ tekst: 'Naprawiam: ' + n, ile: i / jest.length }); await instaluj(id, n, 'mod').catch(() => {}); }
    const po = spis(id); for (const m of zawartosc(id)) if (!m.wlaczony && m.typ === 'mod' && jest.some(x => x.split('|').includes(po[m.projekt]?.slug)) && !(maks && MAKS_BEZ.test(m.plik))) await przelacz(id, 'mod', m.plik, true);
    if (maks) { // świeżo pobrany Iris ma zostać wyłączony, dopóki działa MAX FPS
      for (const m of wlaczoneMody(id)) if (MAKS_BEZ.test(m.plik) && !potrzebny(id, m)) await przelacz(id, 'mod', m.plik, false);
      const f = path.join(gdzie(id), 'fh-przed-maks.json'), k = czytaj(f, { pliki: {} }); zapisz(f, { ...k, mody: zawartosc(id).filter(m => !m.wlaczony && MAKS_BEZ.test(m.plik)).map(m => m.plik) });
    }
    return pogodz(id);
  }

  /** Mody, które gracz wyłączył w menu gry. Działająca gra trzyma ich pliki, więc robimy to dopiero teraz. */
  async function wylaczone(id) { const f = path.join(gdzie(id), 'config', 'fhclient-wylacz.json'), l = czytaj(f, null); if (!Array.isArray(l)) return; for (const n of l) if (zawartosc(id).some(x => x.typ === 'mod' && x.plik === n && x.wlaczony)) await przelacz(id, 'mod', n, false).catch(() => {}); fs.rmSync(f, { force: true }); }
  // Przed każdym startem: nowe mody z paczki, a Veinminer, który kiedyś dodawał się sam, znika.
  async function uzupelnij(id) {
    const p = profil(id), dosc = Object.keys(WYCOFANE).filter(s => p.mialPaczke?.includes(s));
    if (dosc.length) { for (const x of zawartosc(id)) if (x.typ === 'mod' && dosc.some(s => WYCOFANE[s].test(x.plik))) await wyrzuc(id, 'mod', x.plik); zmien(id, { mialPaczke: p.mialPaczke.filter(x => !dosc.includes(x)) }); }
    if (p.ram === 4096 && !p.ramWybrany && domyslnyRam(sprzet.ram) > 4096) zmien(id, { ram: domyslnyRam(sprzet.ram) }); // kiedyś każdy profil dostawał 4 GB, nawet na mocnym komputerze
    const uwagi = maNvidium(id) && (BEZ_TURBO.has(p.mc) || klopoty(id).length) ? await bezTurbo(id) : [];
    { const l = zawartosc(id); for (const x of l) if (!x.wlaczony && l.some(y => y.wlaczony && y.typ === x.typ && y.plik === x.plik)) await fsp.rm(sciezka(id, x.typ, x.plik) + '.disabled', { force: true }); } // ten sam plik włączony i wyłączony naraz: zostaje włączony
    if (p.paczka) await dolozPaczke(id, PACZKI[plat(p)] ?? []); await wylaczone(id); await spiochy(id); return uwagi;
  }
  const cosJest = (id, folder) => { try { return fs.readdirSync(path.join(gdzie(id), folder), { withFileTypes: true }).some(x => x.isDirectory() || /\.zip$/i.test(x.name)); } catch { return false; } };
  /** Inny włączony mod nie ruszy bez tego, więc nie wolno go wyłączyć. */
  const potrzebny = (id, x) => { const ja = opis(path.join(gdzie(id), 'mods', x.plik + (x.wlaczony ? '' : '.disabled')))?.id; return !!ja && wlaczoneMody(id).some(y => y.plik !== x.plik && ja in (opis(y.sciezka)?.depends ?? {})); };
  /** Iris bez żadnego shadera i podobne mody zasypiają, a budzą się, gdy pojawi się coś dla nich. Tego, co gracz przełączył sam, nie ruszamy. */
  async function spiochy(id) {
    const p = profil(id), spia = new Set(p.spia ?? []); if (!p.paczka || p.maks) return;
    for (const [n, [re, folder]] of SPIOCHY.entries()) { if (p.recznie?.includes(n)) continue; for (const x of zawartosc(id)) { if (x.typ !== 'mod' || !re.test(x.plik)) continue; const cos = cosJest(id, folder) || potrzebny(id, x); if (x.wlaczony === cos || cos && !spia.has(n)) continue; await przelacz(id, 'mod', x.plik, cos); if (cos) spia.delete(n); else spia.add(n); } }
    zmien(id, { spia: [...spia] });
  }
  const recznie = async (id, typ, plik, wl) => { await przelacz(id, typ, plik, wl); const n = SPIOCHY.findIndex(([re]) => re.test(plik)); if (typ !== 'mod' || n < 0) return; const p = profil(id); zmien(id, { spia: (p.spia ?? []).filter(x => x !== n), recznie: [...new Set([...p.recznie ?? [], n])] }); };
  // Na 1.21 i 1.21.1 Nvidium chce Sodium 0.5.11, z którym nie działają Iris ani MoreCulling.
  const BEZ_TURBO = new Set(['1.21', '1.21.1']), NIE_TUTAJ = mc => `Na Minecrafcie ${mc} Turbo NVIDIA wymaga starego Sodium i psuje inne mody, więc go nie włączam`;
  const maNvidium = id => zawartosc(id).find(x => /^nvidium/i.test(x.plik));
  async function bezTurbo(id) { const x = maNvidium(id); if (x) await wyrzuc(id, 'mod', x.plik); zmien(id, { turbo: false }); return [`Turbo NVIDIA wyłączone, bo nie pasuje do Minecrafta ${profil(id).mc}`, ...await odnowPaczke(id)]; }
  async function turbo(id, wl) {
    const { mc } = profil(id); if (!wl) { if (maNvidium(id)) await bezTurbo(id); zmien(id, { turbo: false }); postep(null); return []; }
    if (BEZ_TURBO.has(mc)) throw new Error(NIE_TUTAJ(mc)); const ile = () => wlaczoneMody(id).length, przed = ile();
    try { await instaluj(id, TURBO, 'mod'); const u = await pogodz(id); if (!wlaczoneMody(id).some(x => /^nvidium/i.test(x.plik)) || ile() <= przed) { await bezTurbo(id); throw new Error(NIE_TUTAJ(mc)); } zmien(id, { turbo: true }); return u; } finally { postep(null); }
  }
  /** Gra nie wstała przez mody: dopasowuje je jeszcze raz, a gdy to nic nie da, wyłącza te, które Fabric wymienił w logu. */
  async function napraw(id, log = '') {
    const stan = () => wlaczoneMody(id).map(x => x.plik).join('|'), przed = stan(), uwagi = [...maNvidium(id) ? await bezTurbo(id) : [], ...await pogodz(id)];
    if (stan() === przed) { const zle = new Set([...log.matchAll(/Mod '[^']*' \(([\w-]+)\) \S+ (?:requires|is incompatible|breaks|conflicts)/g)].map(m => m[1])); for (const x of wlaczoneMody(id)) if (zle.has(opis(x.sciezka)?.id) && !PODSTAWA.test(x.plik)) { await przelacz(id, 'mod', x.plik, false); uwagi.push(`${x.tytul} wyłączony`); } }
    postep(null); return uwagi;
  }
  /** Tryb MAX FPS: wyłącza ozdoby i mody od shaderów. Poprzednie ustawienia wracają po wyłączeniu. */
  async function maks(id, wl) {
    const d = gdzie(id), p = profil(id), kopia = path.join(d, 'fh-przed-maks.json'), PLIKI = ['options.txt', 'config/sodium-options.json'];
    if (wl === !!p.maks) return p;
    if (wl) {
      const k = { pliki: {}, mody: [] }; for (const n of PLIKI) try { k.pliki[n] = fs.readFileSync(path.join(d, n), 'utf8'); } catch { k.pliki[n] = null; }
      const o = (k.pliki['options.txt'] ?? '').split(/\r?\n/).filter(Boolean), nowe = { ...MAKS_OPCJE }; const w = o.map(l => { const i = l.indexOf(':'), n = l.slice(0, i); if (!(n in nowe)) return l; const x = `${n}:${nowe[n]}`; delete nowe[n]; return x; });
      const scal = (a, b) => { const r = { ...a }; for (const [x, y] of Object.entries(b)) r[x] = y && typeof y === 'object' ? scal(r[x] ?? {}, y) : y; return r; };
      for (const x of zawartosc(id)) if (x.typ === 'mod' && x.wlaczony && MAKS_BEZ.test(x.plik) && !potrzebny(id, x)) { await przelacz(id, 'mod', x.plik, false); k.mody.push(x.plik); }
      zapisz(kopia, k); fs.writeFileSync(path.join(d, 'options.txt'), [...w, ...Object.entries(nowe).map(([a, b]) => `${a}:${b}`)].join('\n') + '\n');
      zapisz(path.join(d, PLIKI[1]), scal(czytaj(path.join(d, PLIKI[1]), {}), MAKS_SODIUM)); if (p.fabric) { zapisz(kopia, { ...k, deszcz: !hud(id).bezDeszczu }); zapiszHud(id, {}, { bezDeszczu: true }); }
    } else {
      const k = czytaj(kopia, { pliki: {}, mody: [] }); for (const n of PLIKI) if (k.pliki[n] != null) fs.writeFileSync(path.join(d, n), k.pliki[n]); else if (n !== 'options.txt') fs.rmSync(path.join(d, n), { force: true });
      for (const n of k.mody) await przelacz(id, 'mod', n, true).catch(() => {}); if (k.deszcz) zapiszHud(id, {}, { bezDeszczu: false }); fs.rmSync(kopia, { force: true });
    }
    return zmien(id, { maks: wl });
  }

  // ── Mody na serwery i dołączanie do serwera znajomego ──
  async function zProjektu(projekt, mc, bylo = new Set(), platforma = 'fabric') {
    const w = await najnowsza(projekt, 'mod', mc, LOADERY[platforma]); if (!w) throw new Error(`Nie ma wersji na ${PLATFORMY[platforma]} ${mc}`); if (bylo.has(w.project_id)) return []; bylo.add(w.project_id);
    const i = await json(`${MODRINTH}/project/${w.project_id}`), f = w.files.find(f => f.primary) ?? w.files[0], l = [opisModa(i, w, f)];
    for (const d of w.dependencies ?? []) if (d.dependency_type === 'required' && d.project_id) l.push(...await zProjektu(d.project_id, mc, bylo, platforma)); return l;
  }
  const opisModa = (i, w, f) => ({ projekt: w.project_id, wersja: w.id, nazwa: i.title, ikona: i.icon_url, plik: bezpieczna(f.filename), url: f.url, sha512: f.hashes.sha512, klient: i.client_side !== 'unsupported', serwer: i.server_side !== 'unsupported' });
  /** Własny plik .jar: jeśli jest też na Modrincie, znajomi pobiorą go stamtąd. */
  async function zPliku(p, o) {
    const sha512 = crypto.createHash('sha512').update(fs.readFileSync(p)).digest('hex'), w = await json(`${MODRINTH}/version_file/${sha512}?algorithm=sha512`).catch(() => null), f = w?.files?.find(f => f.hashes.sha512 === sha512);
    if (f) return { ...opisModa(await json(`${MODRINTH}/project/${w.project_id}`), w, f), plik: bezpieczna(p) };
    return { projekt: '', wersja: '', nazwa: o.name ?? o.id, ikona: null, plik: bezpieczna(p), url: null, sha512, klient: o.environment !== 'server', serwer: o.environment !== 'client' };
  }
  const MODY = { zProjektu, zPliku, pobierz: (m, cel) => pobierzPlik({ url: m.url, hashes: { sha512: m.sha512 } }, cel) };

  /** Który profil wejdzie na ten serwer i czego mu brakuje. */
  function planWejscia(r) {
    const [mc, pl = 'fabric'] = String(r.mc).split('+'), p = profile().filter(p => p.mc === mc && (pl === 'fabric' ? p.fabric : plat(p) === pl)).sort((a, b) => b.grany - a.grany)[0], s = p ? spis(p.id) : {}, z = p ? zawartosc(p.id) : [], ma = m => z.some(x => x.typ === 'mod' && x.wlaczony && (x.plik === m.plik || (m.projekt && x.projekt === m.projekt && s[x.projekt].wersja === m.wersja)));
    const brak = (r.mody ?? []).filter(m => !ma(m)); return { profil: p ?? null, pobrac: brak.filter(m => m.projekt && m.wersja && m.url), reczne: brak.filter(m => !(m.projekt && m.wersja && m.url)) };
  }
  async function wejdz(r) {
    let { profil: p } = planWejscia(r); const [mc, pl = 'fabric'] = String(r.mc).split('+'); p ??= (await utworz({ nazwa: r.nazwa, mc, platforma: ['neoforge', 'forge'].includes(pl) ? pl : 'fabric' })).profil; const { pobrac } = planWejscia(r);
    for (const m of pobrac) { const x = zawartosc(p.id).find(x => x.projekt === m.projekt && !x.wlaczony); if (x) await przelacz(p.id, 'mod', x.plik, true); await instaluj(p.id, m.projekt, 'mod', new Set(), { wersja: m.wersja, przez: 'serwer' }); }
    fs.mkdirSync(path.join(gdzie(p.id), 'config'), { recursive: true }); fs.writeFileSync(path.join(gdzie(p.id), DOLACZ), `${r.nazwa}.FHclient\n${Date.now()}\n`); return p;
  }
  /** Gra poprosiła o ponowne włączenie, bo pobrała mody serwera. */
  function wraca(id) { const f = path.join(gdzie(id), DOLACZ); try { const [n, t, co] = fs.readFileSync(f, 'utf8').split('\n'); if (co !== 'restart' || Date.now() - t > 600000) return null; fs.writeFileSync(f, `${n}\n${Date.now()}\n`); return n; } catch { return null; } }

  /** Rozdzielczość samego świata w procentach, napisy i menu zostają ostre. Robi to mod RenderScale. */
  async function skala(id, ile) {
    ile = Math.min(100, Math.max(40, Math.round(+ile) || 100)); const f = path.join(gdzie(id), 'config', 'renderscale.json5'), jest = () => zawartosc(id).find(x => /^renderscale/i.test(x.plik));
    if (ile < 100) {
      if (!profil(id).fabric) throw new Error('Ten profil jest bez modów (Vanilla)'); if (!jest()) { await instaluj(id, 'renderscale', 'mod').catch(e => { throw /^Brak wersji/.test(e.message) ? new Error(`Na Minecraft ${profil(id).mc} nie ma moda RenderScale`) : e; }); await pogodz(id); }
      const x = jest(); if (x && !x.wlaczony) { await wyrzuc(id, 'mod', x.plik); postep(null); throw new Error('RenderScale nie pasuje do modów na tej wersji gry'); }
    } else { const x = jest(); if (x) await wyrzuc(id, 'mod', x.plik); }
    if (ile < 100 || fs.existsSync(f)) zapisz(f, { ...czytaj(f, {}), scale: ile / 100, fsr: false }); postep(null); return zmien(id, { skala: ile });
  }

  /** Sam mod do wskazanego folderu, dla serwerów. */
  async function modDo(slug, mc, folder, bylo = new Set(), platforma = 'fabric') { const w = await najnowsza(slug, 'mod', mc, LOADERY[platforma]); if (!w || bylo.has(w.project_id)) return; bylo.add(w.project_id); const f = w.files.find(f => f.primary) ?? w.files[0]; await pobierzPlik(f, path.join(folder, bezpieczna(f.filename))); for (const d of w.dependencies ?? []) if (d.dependency_type === 'required' && d.project_id) await modDo(d.project_id, mc, folder, bylo, platforma); return true; }

  const usun = async id => { profil(id); await fsp.rm(gdzie(id), { recursive: true, force: true }); zapisz(PLIK, profile().filter(p => p.id !== id)); usunZLaunchera(id); };

  async function loader(mc, platforma = 'fabric') {
    if (platforma !== 'fabric') { const w = await PL?.wersja(platforma, mc); if (!w) throw new Error(`${PLATFORMY[platforma]} nie ma jeszcze wersji na Minecraft ${mc}`); return w; }
    const l = await json(`${FABRIC}/${encodeURIComponent(mc)}`).catch(e => { if (e.status === 400 || e.status === 404) return []; throw e; });
    const w = l.find(x => x.loader.stable) ?? l[0]; if (!w) throw new Error(`Fabric nie obsługuje wersji ${mc}. Utwórz profil bez modów.`); return w.loader.version;
  }

  // ── Modrinth ──
  function szukaj({ co = '', typ = 'mod', mc, sort = 'relevance', od = 0, kategoria, platforma = 'fabric' }) {
    const f = [typ === 'mod' && ['paper', 'purpur'].includes(platforma) ? ['project_type:plugin', 'project_type:mod'] : [`project_type:${typ}`]]; if (mc && typ !== 'modpack') f.push([`versions:${mc}`]); if (typ === 'mod') f.push((LOADERY[platforma]?.length ? LOADERY[platforma] : ['fabric']).map(l => 'categories:' + l)); if (kategoria) f.push([`categories:${kategoria}`]);
    return json(`${MODRINTH}/search?${new URLSearchParams({ query: co, facets: JSON.stringify(f), index: sort, offset: od, limit: 30 })}`, 60000);
  }
  /** Strona moda: opis, wersje gry i wersja, która pobierze się do tego profilu. */
  async function opisProjektu(projekt, typ, id) {
    const p = id ? profil(id) : null, i = await json(`${MODRINTH}/project/${encodeURIComponent(projekt)}`), wydania = typ === 'modpack' ? (await json(`${MODRINTH}/project/${encodeURIComponent(projekt)}/version`)).slice(0, 60) : null, w = wydania ? wydania.find(v => v.version_type === 'release') ?? wydania[0] : p && (typ !== 'mod' || plat(p) !== 'vanilla') ? await najnowsza(projekt, typ, p.mc, LOADERY[plat(p)]).catch(() => null) : null, f = w?.files.find(f => f.primary) ?? w?.files[0];
    return { tytul: i.title, opis: i.description, tresc: i.body, ikona: i.icon_url, pobrania: i.downloads, obserwuje: i.followers, gry: i.game_versions, loadery: i.loaders, licencja: i.license?.id, zmieniony: i.updated, galeria: (i.gallery ?? []).sort((a, b) => b.featured - a.featured || a.ordering - b.ordering).slice(0, 6).map(g => g.url), wersja: w && { numer: w.version_number, data: w.date_published, id: w.id, rozmiar: f?.size, zaleznosci: (w.dependencies ?? []).filter(d => d.dependency_type === 'required').length }, wydania: wydania?.map(v => ({ id: v.id, numer: v.version_number, mc: v.game_versions?.at(-1), platforma: v.loaders?.find(l => l !== 'mrpack') ?? '' })), ma: !!p && Object.keys(spis(id)).includes(i.id) };
  }
  /** Prawdziwe grafiki i nazwy dla listy projektów, np. gotowych zestawów. */
  const obrazki = async l => Object.fromEntries((await json(`${MODRINTH}/projects?ids=${encodeURIComponent(JSON.stringify(l.slice(0, 100).map(String)))}`, 86400000)).map(p => [p.slug, { tytul: p.title, ikona: p.icon_url }]));
  async function najnowsza(projekt, typ, mc, loadery = ['fabric']) {
    const q = new URLSearchParams({ game_versions: JSON.stringify([mc]) }); if (typ === 'mod') q.set('loaders', JSON.stringify(loadery));
    const w = await json(`${MODRINTH}/project/${encodeURIComponent(projekt)}/version?${q}`);
    return w.find(v => v.version_type === 'release') ?? w[0];
  }
  async function pobierzPlik(plik, cel) {
    const u = new URL(plik.url); if (u.protocol !== 'https:' || u.host !== 'cdn.modrinth.com') throw new Error('Plik spoza Modrintha: ' + u.host);
    const b = Buffer.from(await (await zapytaj(plik.url, { czas: 180000 })).arrayBuffer());
    if (crypto.createHash('sha512').update(b).digest('hex') !== plik.hashes.sha512) throw new Error('Plik uszkodzony, spróbuj ponownie');
    await fsp.writeFile(cel + '.tmp', b); await fsp.rename(cel + '.tmp', cel);
  }
  async function instaluj(id, projekt, typ, odwiedzone = new Set(), dokladna = null) {
    const p = profil(id); if (!FOLDERY[typ]) throw new Error('Nieznany typ');
    if (typ === 'mod' && plat(p) === 'vanilla') throw new Error('Ten profil jest bez modów (Vanilla)');
    const w = (dokladna && await json(`${MODRINTH}/version/${dokladna.wersja}`).then(v => v.game_versions?.includes(p.mc) && (typ !== 'mod' || !v.loaders || v.loaders.some(l => LOADERY[plat(p)].includes(l))) && v).catch(() => null)) || await najnowsza(projekt, typ, p.mc, LOADERY[plat(p)]); if (!w) throw new Error(`Brak wersji dla Minecrafta ${p.mc}`);
    if (odwiedzone.has(w.project_id)) return; odwiedzone.add(w.project_id);
    let s = spis(id); const stary = s[w.project_id];
    if (!stary || stary.wersja !== w.id) {
      const plik = w.files.find(f => f.primary) ?? w.files[0], nazwa = bezpieczna(plik.filename), f = path.join(gdzie(id), FOLDERY[typ]), info = await json(`${MODRINTH}/project/${w.project_id}`);
      fs.mkdirSync(f, { recursive: true });
      await pobierzPlik(plik, path.join(f, nazwa)); await fsp.rm(path.join(f, nazwa + '.disabled'), { force: true });
      if (stary && stary.plik !== nazwa) for (const k of ['', '.disabled']) await fsp.rm(path.join(f, stary.plik + k), { force: true });
      s = spis(id); s[w.project_id] = { typ, plik: nazwa, wersja: w.id, numer: w.version_number, tytul: info.title, ikona: info.icon_url, slug: info.slug, ...(dokladna && { przez: dokladna.przez }) }; zapiszSpis(id, s);
    }
    for (const d of w.dependencies ?? []) if (d.dependency_type === 'required' && d.project_id) {
      let v = d.version_id; if (v && d.project_id === 'AANobbMI' && plat(p) === 'fabric' && SODIUM[p.mc]) v = (await json(`${MODRINTH}/project/sodium/version/${SODIUM[p.mc]}`).catch(() => null))?.id ?? v;
      await instaluj(id, d.project_id, 'mod', odwiedzone, v ? { wersja: v, przez: w.project_id } : null);
    }
  }

  // ── Pliki w profilu (też te dodane ręcznie) ──
  function zawartosc(id) {
    const s = Object.entries(spis(id)), wynik = [], spia = profil(id).spia ?? [];
    for (const [typ, f] of Object.entries(FOLDERY)) {
      let l; try { l = fs.readdirSync(path.join(gdzie(id), f), { withFileTypes: true }); } catch { continue; }
      for (const x of l) {
        const wl = !x.name.endsWith('.disabled'), plik = wl ? x.name : x.name.slice(0, -9);
        if (!/\.(jar|zip)$/i.test(plik) || plik.startsWith('fhclient-')) continue;
        const z = s.find(([, m]) => m.plik === plik && m.typ === typ);
        const wiz = z?.[1].ikona ? null : wizytowka(path.join(gdzie(id), f, x.name)); wynik.push({ typ, plik, wlaczony: wl, spi: !wl && spia.some(n => SPIOCHY[n]?.[0].test(plik)), projekt: z?.[0], tytul: z?.[1].tytul ?? wiz?.tytul ?? plik, ikona: z?.[1].ikona ?? wiz?.ikona, numer: z?.[1].numer ?? 'z pliku' });
      }
    }
    return wynik.sort((a, b) => a.tytul.localeCompare(b.tytul, 'pl'));
  }
  const sciezka = (id, typ, plik) => { profil(id); if (!FOLDERY[typ]) throw new Error('Nieznany typ'); return path.join(gdzie(id), FOLDERY[typ], bezpieczna(plik)); };
  const przelacz = async (id, typ, plik, wl) => { const a = sciezka(id, typ, plik); await fsp.rename(wl ? a + '.disabled' : a, wl ? a : a + '.disabled'); };
  const wyrzuc = async (id, typ, plik) => {
    const a = sciezka(id, typ, plik); for (const k of ['', '.disabled']) await fsp.rm(a + k, { force: true });
    const s = spis(id); for (const k in s) if (s[k].plik === plik && s[k].typ === typ) delete s[k]; zapiszSpis(id, s);
  };
  /** Pliki gracza, także kilka naraz. Rodzaj poznajemy po tym, co jest w środku. Zwraca, ile dodano i czego się nie dało. */
  async function wrzuc(id, pliki, typZip = 'resourcepack') {
    const p0 = profil(id), pl = plat(p0), nie = [], typy = {}; let ile = 0;
    for (const p of pliki) {
      const n = path.basename(p); if (!/\.(jar|zip)$/i.test(p)) { nie.push(`${n}: to nie jest plik .jar ani .zip`); continue; } const c = coToJest(p); let typ = c.typ ?? (/\.jar$/i.test(p) ? 'mod' : typZip);
      if (typ === 'mod') { if (pl === 'vanilla') { nie.push(`${n}: ten profil jest bez modów`); continue; } if (c.loadery.length && !c.loadery.some(l => LOADERY[pl].includes(l))) { nie.push(`${n}: to mod na ${c.loadery.map(l => PLATFORMY[l]).join(' i ')}, a profil działa na ${PLATFORMY[pl]}`); continue; } const o = opis(p); if (FABRICOWE.has(pl) && o?.depends?.minecraft && !pasuje(p0.mc, o.depends.minecraft)) { nie.push(`${n}: jest na Minecraft ${[].concat(o.depends.minecraft).join(' lub ')}`); continue; } }
      const cel = sciezka(id, typ, p); await fsp.mkdir(path.dirname(cel), { recursive: true }); await fsp.copyFile(p, cel); ile++; typy[typ] = (typy[typ] ?? 0) + 1;
    }
    if (ile) await rozpoznaj(id).catch(() => {}); return { ile, typy, nie };
  }
  /** Pliki dodane ręcznie: Modrinth poznaje je po zawartości, więc dostają nazwę, grafikę i aktualizacje. */
  async function rozpoznaj(id) {
    const nowe = new Map(); for (const x of zawartosc(id)) if (!x.projekt) { const f = sciezka(id, x.typ, x.plik); nowe.set(crypto.createHash('sha512').update(await fsp.readFile(x.wlaczony ? f : f + '.disabled')).digest('hex'), x); } if (!nowe.size) return 0;
    const w = await (await zapytaj(`${MODRINTH}/version_files`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ hashes: [...nowe.keys()], algorithm: 'sha512' }) })).json(), l = Object.entries(w).filter(([h, v]) => nowe.has(h) && v.project_id); if (!l.length) return 0;
    const info = new Map(); for (let i = 0; i < l.length; i += 80) for (const p of await json(`${MODRINTH}/projects?ids=${encodeURIComponent(JSON.stringify([...new Set(l.slice(i, i + 80).map(([, v]) => v.project_id))]))}`)) info.set(p.id, p);
    const s = spis(id); for (const [h, v] of l) { const x = nowe.get(h), p = info.get(v.project_id); if (!s[v.project_id]) s[v.project_id] = { typ: x.typ, plik: x.plik, wersja: v.id, numer: v.version_number, tytul: p?.title ?? x.plik, ikona: p?.icon_url ?? null, slug: p?.slug }; } zapiszSpis(id, s); return l.length;
  }

  // ── Paczki modów (.mrpack) ──
  /** Nowy profil z paczki: ta sama wersja gry i platforma, wszystkie pliki sprawdzone sumą kontrolną. */
  async function wczytajPaczke(b, { nazwa, ram, ikona, projekt } = {}) {
    const z = czytajPaczke(b), { profil: p } = await utworz({ nazwa: nazwa || z.nazwa, mc: z.mc, platforma: z.platforma, fps: false, goly: true, ram: ram ?? 6144 }), d = gdzie(p.id);
    try {
      if (['neoforge', 'forge'].includes(z.platforma) && /^[\w.+-]+$/.test(z.wersja)) zmien(p.id, { loader: z.wersja }); zmien(p.id, { zPaczki: { nazwa: z.nazwa, wydanie: z.wydanie, projekt, ikona } }); let gotowe = 0; const kolejka = [...z.pliki], ile = kolejka.length || 1;
      await Promise.all(Array.from({ length: 6 }, async () => { for (let f; (f = kolejka.shift());) { const cel = path.join(d, f.droga); for (let i = 0; ; i++) try { const x = Buffer.from(await (await zapytaj(f.url, { czas: 180000 })).arrayBuffer()); if (crypto.createHash('sha512').update(x).digest('hex') !== f.sha512) throw new Error('Plik uszkodzony: ' + f.droga); await fsp.mkdir(path.dirname(cel), { recursive: true }); await fsp.writeFile(cel, x); break; } catch (e) { if (i === 2) { kolejka.length = 0; throw e; } } postep({ tekst: `${z.nazwa}: ${++gotowe} z ${z.pliki.length}`, ile: gotowe / ile }); } }));
      postep({ tekst: 'Układam ustawienia paczki', ile: 1 }); for (const [n, x] of z.dodatki) { const cel = path.join(d, n); await fsp.mkdir(path.dirname(cel), { recursive: true }); await fsp.writeFile(cel, x()); }
      await rozpoznaj(p.id).catch(() => {}); return { profil: profil(p.id), modow: zawartosc(p.id).filter(x => x.typ === 'mod').length };
    } catch (e) { await usun(p.id).catch(() => {}); throw e; } finally { postep(null); }
  }
  async function paczkaZModrintha(projekt, wydanie, ram) {
    const v = await json(`${MODRINTH}/version/${encodeURIComponent(wydanie)}`), i = await json(`${MODRINTH}/project/${encodeURIComponent(projekt)}`), f = v.files.find(f => f.primary) ?? v.files[0], u = new URL(f.url); if (u.protocol !== 'https:' || u.host !== 'cdn.modrinth.com') throw new Error('Plik spoza Modrintha'); postep({ tekst: 'Pobieram paczkę ' + i.title, ile: 0 });
    const b = Buffer.from(await (await zapytaj(f.url, { czas: 600000 })).arrayBuffer()); if (crypto.createHash('sha512').update(b).digest('hex') !== f.hashes.sha512) throw new Error('Plik uszkodzony, spróbuj ponownie'); return wczytajPaczke(b, { nazwa: i.title, ram, ikona: i.icon_url, projekt: i.id });
  }
  /** Profil jako plik .mrpack dla kolegi: lista modów, ustawienia gry i HUD. Bez światów, konta i adresów serwerów. */
  async function zapiszPaczke(id) {
    const p = profil(id), s = spis(id), l = zawartosc(id).filter(x => x.wlaczony), znane = l.filter(x => x.projekt), wersje = new Map(), pliki = [], reszta = [];
    for (let i = 0; i < znane.length; i += 80) for (const v of await json(`${MODRINTH}/versions?ids=${encodeURIComponent(JSON.stringify(znane.slice(i, i + 80).map(x => s[x.projekt].wersja)))}`)) wersje.set(v.id, v);
    for (const x of l) { const f = x.projekt && wersje.get(s[x.projekt].wersja)?.files.find(f => f.filename === x.plik); if (f) pliki.push({ path: `${FOLDERY[x.typ]}/${x.plik}`, hashes: { sha1: f.hashes.sha1, sha512: f.hashes.sha512 }, env: { client: 'required', server: 'optional' }, downloads: [f.url], fileSize: f.size }); else reszta.push([`overrides/${FOLDERY[x.typ]}/${x.plik}`, await fsp.readFile(sciezka(id, x.typ, x.plik))]); }
    for (const n of ['options.txt', 'config/fhclient.json', 'config/sodium-options.json', 'config/iris.properties']) try { let t = await fsp.readFile(path.join(gdzie(id), n), 'utf8'); if (n === 'options.txt') t = t.split(/\r?\n/).filter(w => !w.startsWith('lastServer')).join('\n'); reszta.push(['overrides/' + n, Buffer.from(t)]); } catch {}
    const klucz = { fabric: 'fabric-loader', quilt: 'quilt-loader', neoforge: 'neoforge', forge: 'forge' }[plat(p)]; return zrobZip([['modrinth.index.json', JSON.stringify({ formatVersion: 1, game: 'minecraft', versionId: '1.0.0', name: p.nazwa, files: pliki, dependencies: { minecraft: p.mc, ...(klucz && { [klucz]: p.loader }) } }, null, 1)], ...reszta]);
  }
  async function aktualizuj(id) {
    let ile = 0; const l = zawartosc(id).filter(x => x.projekt && (x.wlaczony || x.spi)), jest = new Set(l.map(x => x.projekt));
    for (const [i, x] of l.entries()) {
      const przez = spis(id)[x.projekt]?.przez; if (przez === 'serwer' || jest.has(przez)) continue; // wersję wybiera mod, który tego wymaga, np. Iris dla Sodium
      postep({ tekst: 'Sprawdzam: ' + x.tytul, ile: i / l.length }); const przed = spis(id)[x.projekt]?.wersja;
      try { await instaluj(id, x.projekt, x.typ); } catch {} if (spis(id)[x.projekt]?.wersja !== przed) ile++;
    }
    await pogodz(id); postep(null); return ile;
  }

  // ── Uruchamianie przez oficjalny launcher: on loguje i pilnuje premium ──
  const LISTY = ['launcher_profiles.json', 'launcher_profiles_microsoft_store.json'].map(f => path.join(minecraft, f));
  const usunZLaunchera = id => { for (const f of LISTY) { const d = czytaj(f, null); if (d?.profiles?.['fhclient-' + id]) { delete d.profiles['fhclient-' + id]; zapisz(f, d); } } };
  const modDla = mc => czytaj(path.join(mody, 'wersje.json'), {})[mc];
  const maApi = id => zawartosc(id).some(x => x.typ === 'mod' && x.wlaczony && /^fabric-api/i.test(x.plik));
  async function wgrajMod(p) {
    const f = path.join(gdzie(p.id), 'mods'); fs.mkdirSync(f, { recursive: true });
    for (const n of fs.readdirSync(f)) if (n.startsWith('fhclient-')) fs.rmSync(path.join(f, n), { force: true });
    const m = p.fabric && modDla(p.mc); if (!m) return false;
    // Bez Fabric API gra by się nie włączyła, więc wtedy lepiej grać bez menu.
    if (!maApi(p.id)) { await instaluj(p.id, 'fabric-api', 'mod').catch(() => {}); if (!maApi(p.id)) return false; }
    fs.copyFileSync(path.join(mody, m), path.join(f, m)); return true;
  }
  async function przygotuj(id) {
    const pliki = LISTY.filter(f => fs.existsSync(f)); profil(id);
    if (!pliki.length) throw new Error('BRAK_LAUNCHERA');
    const naprawione = await uzupelnij(id), p = profil(id);
    let wersjaGry = p.mc;
    if (plat(p) === 'fabric') {
      wersjaGry = `fabric-loader-${p.loader}-${p.mc}`; const cel = path.join(minecraft, 'versions', wersjaGry, wersjaGry + '.json');
      if (!fs.existsSync(cel)) { const d = await json(`${FABRIC}/${encodeURIComponent(p.mc)}/${p.loader}/profile/json`); wersjaGry = bezpieczna(d.id); zapisz(path.join(minecraft, 'versions', wersjaGry, wersjaGry + '.json'), d); }
    } else if (plat(p) !== 'vanilla') wersjaGry = await PL.klient(plat(p), p.mc, p.loader, minecraft, t => postep({ tekst: t, ile: .6 }));
    const uwagi = [...naprawione, ...p.fabric ? await pogodz(id) : []]; postep(null);
    const menu = await wgrajMod(p), teraz = new Date().toISOString();
    for (const f of pliki) {
      const d = czytaj(f, null); if (!d) throw new Error('Nie mogę odczytać ' + path.basename(f));
      if (!fs.existsSync(f + '.fh-kopia')) fs.copyFileSync(f, f + '.fh-kopia');
      const s = d.profiles?.['fhclient-' + id];
      d.profiles = { ...d.profiles, ['fhclient-' + id]: { created: s?.created ?? teraz, icon: 'Grass', ...s, name: 'FH Client: ' + p.nazwa, type: 'custom', gameDir: gdzie(id), lastVersionId: wersjaGry, lastUsed: teraz, javaArgs: `-Xmx${p.ram}M ${opcjeJavy(p.ram, p.mc, sprzet).join(' ')}` } }; zapisz(f, d);
    }
    zmien(id, { grany: Date.now() }); return { menu, uwagi };
  }

  // ── Skin: nick bierzemy z oficjalnego launchera (tylko nazwę i numer profilu, żadnych kluczy) albo wpisany ręcznie ──
  function konto() {
    for (const f of ['launcher_accounts_microsoft_store.json', 'launcher_accounts.json']) {
      const d = czytaj(path.join(minecraft, f), null), k = d?.accounts?.[d.activeAccountLocalId]?.minecraftProfile; if (k?.id && k.name) return { id: k.id, nazwa: k.name };
    }
    return null;
  }
  const zapomnij = () => pamiec.clear(), numer = async n => (await json('https://api.mojang.com/users/profiles/minecraft/' + encodeURIComponent(n))).id;
  /** Skin z serwera Mojang po numerze konta. null: konto bez własnego skina. */
  async function tekstura(uuid) {
    const d = await json(`https://sessionserver.mojang.com/session/minecraft/profile/${uuid.replace(/[^0-9a-f]/gi, '')}`), t = JSON.parse(Buffer.from(d.properties.find(p => p.name === 'textures').value, 'base64')).textures.SKIN; if (!t) return null;
    const u = new URL(t.url); if (u.host !== 'textures.minecraft.net') throw new Error('Zły adres skina'); u.protocol = 'https:'; return { smukly: t.metadata?.model === 'slim', obraz: 'data:image/png;base64,' + Buffer.from(await (await zapytaj(u.href)).arrayBuffer()).toString('base64') };
  }
  /** Skin kogoś z rankingu. Na dysku leży dobę, bo Mojang nie pozwala pytać o to samo co chwilę. */
  async function skinGracza(uuid) {
    const id = String(uuid ?? '').replace(/-/g, '').toLowerCase(); if (!/^[0-9a-f]{32}$/.test(id)) throw new Error('Nie ma takiego gracza'); const f = path.join(dom, 'skiny-graczy', id + '.json'), k = czytaj(f, null); if (k && Date.now() - k.kiedy < 864e5) return k;
    try { const s = { ...await tekstura(id) ?? { obraz: null, smukly: false }, kiedy: Date.now() }; zapisz(f, s); return s; } catch (e) { if (k) return k; throw e; }
  }
  async function skin(nick, zalogowany) {
    let k = zalogowany ?? konto();
    if (nick) { if (!/^\w{2,16}$/.test(nick)) throw new Error('Taki nick nie istnieje'); const d = await json('https://api.mojang.com/users/profiles/minecraft/' + nick).catch(e => { if (e.status === 404) throw new Error('Nie ma konta premium o tym nicku'); throw e; }); k = { id: d.id, nazwa: d.name }; }
    if (!k) return null;
    const plik = path.join(dom, 'skin.json'), kopia = czytaj(plik, null);
    try {
      const t = await tekstura(k.id); if (!t) return { nazwa: k.nazwa, obraz: null };
      const s = { id: k.id, nazwa: k.nazwa, ...t }; zapisz(plik, s); return s;
    } catch (e) { return kopia?.id === k.id ? kopia : { nazwa: k.nazwa, obraz: null }; }
  }

  async function duplikuj(id) {
    const p = profil(id), n = crypto.randomBytes(6).toString('hex'); await fsp.cp(gdzie(id), gdzie(n), { recursive: true });
    const k = { ...p, id: n, nazwa: (p.nazwa + ' (kopia)').slice(0, 40), utworzony: Date.now(), grany: 0 }; zapisz(PLIK, [...profile(), k]); return k;
  }
  const zrzuty = id => { profil(id); const f = path.join(gdzie(id), 'screenshots'); try { return fs.readdirSync(f).filter(n => /\.png$/i.test(n)).sort().reverse().slice(0, 40).map(n => path.join(f, n)); } catch { return []; } };

  // ── HUD: ten sam plik czyta gra, więc zmiany widać od razu, nawet gdy jest włączona ──
  const plikHud = id => (profil(id), path.join(gdzie(id), 'config', 'fhclient.json'));
  function hud(id) {
    const d = czytaj(plikHud(id), {}); let gui = 0; try { gui = +/^guiScale:(\d+)/m.exec(fs.readFileSync(path.join(gdzie(id), 'options.txt'), 'utf8'))?.[1] || 0; } catch {}
    return { hud: d.hud ?? {}, gui, ...Object.fromEntries(Object.entries(HUD_OGOLNE).map(([k, [x]]) => [k, d[k] ?? x])) };
  }
  function zapiszHud(id, h, ogolne = {}) {
    const n = (v, a, b) => Math.min(b, Math.max(a, Number.isFinite(+v) ? +v : a)), c = {};
    for (const [k, v] of Object.entries(h)) if (/^[a-z]{2,12}$/.test(k)) c[k] = { wl: !!v.wl, x: n(v.x, 0, 1), y: n(v.y, 0, 1), s: n(v.s, .3, 6), kolor: Math.round(n(v.kolor, -1, KOLOR)), bezTla: !!v.bezTla };
    const o = {}; for (const [k, [x, a, b]] of Object.entries(HUD_OGOLNE)) if (ogolne[k] !== undefined) o[k] = typeof x === 'boolean' ? !!ogolne[k] : Math.round(n(ogolne[k], a, b));
    const p = plikHud(id), d = czytaj(p, {}); // Ustawienia, których launcher nie pokazuje (wykresy, ostrzeżenia, warunki), zostają takie, jakie są w grze.
    const hud = { ...d.hud }; for (const [k, v] of Object.entries(c)) hud[k] = { ...hud[k], ...v }; zapisz(p, { ...d, ...o, hud });
  }

  /** Wszystko poza samą grą, gdy uruchamia ją nasz silnik. */
  async function przedStartem(id) { const naprawione = await uzupelnij(id), p = profil(id), uwagi = [...naprawione, ...p.fabric ? await pogodz(id) : []]; postep(null); const menu = await wgrajMod(p); zmien(id, { grany: Date.now() }); return { ...profil(id), menu, uwagi }; }

  return { obrazki, rozpoznaj, wczytajPaczke, paczkaZModrintha, zapiszPaczke, opisProjektu, numer, instalujWiele, statystyki, testy, ranking, zwyklyProfil, testowyProfil, testPrzyStarcie, szukajSkina, skinObraz, skala, napraw, MODY, planWejscia, wejdz, wraca, maks, zapomnij, przedStartem, turbo, modDo, wgrajMod: id => wgrajMod(profil(id)), profil, hud, zapiszHud, konto, skin, skinGracza, duplikuj, zrzuty, wersje, profile, utworz, usun, zmien, szukaj, instaluj, zawartosc, przelacz: recznie, wyrzuc, wrzuc, aktualizuj, przygotuj, modDla, folder: id => (profil(id), gdzie(id)) };
}
module.exports = { rdzen, bezpieczna, PACZKA_FPS, PACZKI, TEST };
