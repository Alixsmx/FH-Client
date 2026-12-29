// Cała logika launchera bez Electrona, żeby dało się ją testować zwykłym node.
const fs = require('fs'), fsp = fs.promises, path = require('path'), crypto = require('crypto'), { konflikty } = require('./zgodnosc');

const MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const FABRIC = 'https://meta.fabricmc.net/v2/versions/loader', MODRINTH = 'https://api.modrinth.com/v2';
const FOLDERY = { mod: 'mods', resourcepack: 'resourcepacks', shader: 'shaderpacks' };
// Iris przed Sodium: wskazuje dokładną wersję Sodium, z którą działa.
const PACZKA_FPS = ['fabric-api', 'iris', 'sodium', 'lithium', 'ferrite-core', 'immediatelyfast', 'entityculling', 'modernfix|TjSm1wrD', 'krypton', 'dynamic-fps', 'c2me-fabric', 'entitytexturefeatures', 'moreculling', 'badoptimizations', 'scalablelux', 'sodium-extra'];
// Nvidium rysuje świat na kartach NVIDIA (GTX 16xx, RTX) dużo szybciej, ale wymaga konkretnej wersji Sodium. Włącza go gracz w ustawieniach profilu.
const TURBO = 'nvidium';
const MAKS_OPCJE = { simulationDistance: 5, particles: 2, renderClouds: '"false"', entityShadows: false, ao: false, biomeBlendRadius: 0, entityDistanceScaling: 0.5, graphicsMode: 0, graphicsPreset: '"custom"', cutoutLeaves: false, maxAnisotropyBit: 0, weatherRadius: 3, enableVsync: false, maxFps: 260 };
// Rzeczy, które Sodium i Sodium Extra potrafią wyłączyć, a gra bez nich dalej wygląda normalnie.
const MAKS_SODIUM = { quality: { weather_quality: 'FAST', leaves_quality: 'FAST', enable_vignette: false }, performance: { animate_only_visible_textures: true, use_entity_culling: true, use_fog_occlusion: true, use_block_face_culling: true } };
const MAKS_EXTRA = { animation_settings: { animation: false }, particle_settings: { rain_splash: false }, detail_settings: { stars: false, rain_snow: false } };
const MAKS_BEZ = /^(iris|entitytexturefeatures|entity_texture_features)/i;
const JVM = '-XX:+UnlockExperimentalVMOptions -XX:+UseG1GC -XX:G1NewSizePercent=20 -XX:G1ReservePercent=20 -XX:MaxGCPauseMillis=50 -XX:G1HeapRegionSize=32M -XX:+ParallelRefProcEnabled -XX:+PerfDisableSharedMem';
// Wygląd całego HUD-u: [domyślnie, od, do], te same nazwy co w Ustawienia.java.
const HUD_OGOLNE = { wielkosc: [100, 50, 200], tlo: [70, 0, 100], ramka: [true], ramkaStyl: [0, 0, 3], kolorHud: [0, 0, 7], kolorRamki: [0, 0, 7], kolorTla: [0, 0, 5], tecza: [false], cien: [true], szczyt: [true] };
const TRYBY = {
  fps: { renderDistance: 8, simulationDistance: 5, entityShadows: false, particles: 2, mipmapLevels: 2, biomeBlendRadius: 0, ao: false, entityDistanceScaling: 0.75 },
  pvp: { renderDistance: 12, simulationDistance: 6, entityShadows: false, particles: 1, mipmapLevels: 4, biomeBlendRadius: 1, entityDistanceScaling: 1.0 },
  ladny: { renderDistance: 32, simulationDistance: 10, entityShadows: true, particles: 0, mipmapLevels: 4, biomeBlendRadius: 2, entityDistanceScaling: 1.0 },
};

const DOLACZ = path.join('config', 'fhclient-dolacz.txt');
const bezpieczna = n => { const b = path.basename(String(n).replace(/\\/g, '/')); if (!b || b.startsWith('.') || /[<>:"|?*\x00-\x1f]/.test(b)) throw new Error('Zła nazwa pliku: ' + n); return b; };
const czytaj = (p, brak) => { try { return JSON.parse(fs.readFileSync(p, 'utf8')); } catch { return brak; } };
// Zapis przez plik tymczasowy: zanik prądu nie zostawi połowy pliku.
const zapisz = (p, d) => { fs.mkdirSync(path.dirname(p), { recursive: true }); fs.writeFileSync(p + '.tmp', JSON.stringify(d, null, 2)); fs.renameSync(p + '.tmp', p); };

function rdzen({ dom, minecraft, mody, wersja = '0', pobierz = fetch, postep = () => {} }) {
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

  async function utworz({ nazwa, mc, fabric = true, tryb = 'pvp', ram = 4096, fps = true }) {
    nazwa = String(nazwa || '').trim().slice(0, 40) || 'FH ' + mc;
    if (!/^[\w.+ -]{1,60}$/.test(mc)) throw new Error('Zła wersja gry');
    const id = crypto.randomBytes(6).toString('hex'), p = { id, nazwa, mc, fabric, ram, tryb, utworzony: Date.now(), grany: 0, paczka: !!(fabric && fps), mialPaczke: [] };
    if (fabric) p.loader = await loader(mc);
    const d = gdzie(id); for (const f of Object.values(FOLDERY)) fs.mkdirSync(path.join(d, f), { recursive: true });
    fs.writeFileSync(path.join(d, 'options.txt'), Object.entries({ maxFps: 260, enableVsync: false, lang: 'pl_pl', ...TRYBY[tryb] }).map(([k, v]) => `${k}:${v}`).join('\n') + '\n');
    try { fs.copyFileSync(path.join(minecraft, 'servers.dat'), path.join(d, 'servers.dat')); } catch {}
    zapisz(PLIK, [...profile(), p]);
    const brak = fabric ? await dolozPaczke(id, fps ? PACZKA_FPS : ['fabric-api']) : [];
    postep(null); return { profil: p, brak };
  }

  // Dokłada mody, których profil jeszcze nie dostał. Usuniętych przez gracza nie przywraca, a nowe z aktualizacji FH Client trafią też do starych profili.
  async function dolozPaczke(id, lista) {
    const brak = [], mial = new Set(profil(id).mialPaczke), nowe = lista.filter(s => !mial.has(s));
    for (const [i, slug] of nowe.entries()) {
      const nazwy = slug.split('|'); postep({ tekst: `Mody FPS: ${nazwy[0]}`, ile: i / nowe.length });
      if (Object.values(spis(id)).some(m => nazwy.includes(m.slug))) { mial.add(slug); continue; }
      try { for (const [j, n] of nazwy.entries()) try { await instaluj(id, n, 'mod'); break; } catch (e) { if (j === nazwy.length - 1) throw e; } mial.add(slug); } catch (e) { brak.push(nazwy[0]); if (/^Brak wersji/.test(e.message) || e.status === 404) mial.add(slug); }
    }
    zmien(id, { mialPaczke: [...mial] }); if (nowe.length) await pogodz(id); postep(null); return brak;
  }

  // Gdy dwa mody się wykluczają, gra w ogóle by nie wstała. Szukamy starszej, zgodnej wersji, a w ostateczności wyłączamy jeden z nich.
  async function pogodz(id) {
    const uwagi = [], mody = () => { const s = spis(id); return zawartosc(id).filter(x => x.typ === 'mod' && x.wlaczony).map(x => ({ ...x, sciezka: path.join(gdzie(id), 'mods', x.plik), wersja: s[x.projekt]?.wersja })); };
    for (let runda = 0; runda < 6; runda++) {
      const [k] = konflikty(mody()).filter(k => k.kto.projekt && k.z.projekt); if (!k) break;
      const { mc } = profil(id), q = new URLSearchParams({ game_versions: JSON.stringify([mc]), loaders: '["fabric"]' }), zle = () => konflikty(mody()).some(x => [x.kto.projekt, x.z.projekt].includes(k.kto.projekt) && [x.kto.projekt, x.z.projekt].includes(k.z.projekt));
      postep({ tekst: `Dopasowuję: ${k.kto.tytul} i ${k.z.tytul}`, ile: runda / 6 });
      const w = await json(`${MODRINTH}/project/${k.kto.projekt}/version?${q}`).catch(() => []); let ok = false;
      for (const v of w.slice(w.findIndex(v => v.id === k.kto.wersja) + 1).slice(0, 8)) { try { await instaluj(id, k.kto.projekt, 'mod', new Set([k.z.projekt]), { wersja: v.id, przez: k.z.projekt }); } catch { continue; } if (!zle()) { ok = true; break; } }
      if (ok) continue;
      const x = /^(sodium|fabric-api)/i.test(k.z.plik) ? k.kto : k.z; await przelacz(id, 'mod', x.plik, false); uwagi.push(`${x.tytul} wyłączony, bo nie działa z ${(x === k.z ? k.kto : k.z).tytul}`);
    }
    return uwagi;
  }

  // Przed każdym startem: nowe mody z paczki, a Veinminer, który kiedyś dodawał się sam, znika.
  async function uzupelnij(id) {
    const p = profil(id); if (p.mialPaczke?.includes('veinminer')) { for (const x of zawartosc(id)) if (/^(veinminer|silk)/i.test(x.plik)) await wyrzuc(id, 'mod', x.plik); zmien(id, { mialPaczke: p.mialPaczke.filter(x => x !== 'veinminer') }); }
    if (p.paczka) await dolozPaczke(id, PACZKA_FPS);
  }
  async function turbo(id, wl) {
    const x = zawartosc(id).find(x => /^nvidium/i.test(x.plik)); if (!wl) { if (x) await wyrzuc(id, 'mod', x.plik); zmien(id, { turbo: false }); return []; }
    await instaluj(id, TURBO, 'mod'); zmien(id, { turbo: true }); const u = await pogodz(id); postep(null); if (!zawartosc(id).some(x => /^nvidium/i.test(x.plik) && x.wlaczony)) { zmien(id, { turbo: false }); throw new Error('Nvidium nie pasuje do modów na tej wersji gry'); } return u;
  }
  /** Tryb MAX FPS: wyłącza ozdoby i mody od shaderów. Poprzednie ustawienia wracają po wyłączeniu. */
  async function maks(id, wl) {
    const d = gdzie(id), p = profil(id), kopia = path.join(d, 'fh-przed-maks.json'), PLIKI = ['options.txt', 'config/sodium-options.json', 'config/sodium-extra-options.json'];
    if (wl === !!p.maks) return p;
    if (wl) {
      const k = { pliki: {}, mody: [] }; for (const n of PLIKI) try { k.pliki[n] = fs.readFileSync(path.join(d, n), 'utf8'); } catch { k.pliki[n] = null; }
      const o = (k.pliki['options.txt'] ?? '').split(/\r?\n/).filter(Boolean), nowe = { ...MAKS_OPCJE }; const w = o.map(l => { const i = l.indexOf(':'), n = l.slice(0, i); if (!(n in nowe)) return l; const x = `${n}:${nowe[n]}`; delete nowe[n]; return x; });
      const scal = (a, b) => { const r = { ...a }; for (const [x, y] of Object.entries(b)) r[x] = y && typeof y === 'object' ? scal(r[x] ?? {}, y) : y; return r; };
      for (const x of zawartosc(id)) if (x.typ === 'mod' && x.wlaczony && MAKS_BEZ.test(x.plik)) { await przelacz(id, 'mod', x.plik, false); k.mody.push(x.plik); }
      zapisz(kopia, k); fs.writeFileSync(path.join(d, 'options.txt'), [...w, ...Object.entries(nowe).map(([a, b]) => `${a}:${b}`)].join('\n') + '\n');
      for (const [n, z] of [[PLIKI[1], MAKS_SODIUM], [PLIKI[2], MAKS_EXTRA]]) zapisz(path.join(d, n), scal(czytaj(path.join(d, n), {}), z));
    } else {
      const k = czytaj(kopia, { pliki: {}, mody: [] }); for (const n of PLIKI) if (k.pliki[n] != null) fs.writeFileSync(path.join(d, n), k.pliki[n]); else if (n !== 'options.txt') fs.rmSync(path.join(d, n), { force: true });
      for (const n of k.mody) await przelacz(id, 'mod', n, true).catch(() => {}); fs.rmSync(kopia, { force: true });
    }
    return zmien(id, { maks: wl });
  }

  // ── Mody na serwery i dołączanie do serwera znajomego ──
  async function zProjektu(projekt, mc, bylo = new Set()) {
    const w = await najnowsza(projekt, 'mod', mc); if (!w) throw new Error(`Ten mod nie ma wersji na Fabric ${mc}`); if (bylo.has(w.project_id)) return []; bylo.add(w.project_id);
    const i = await json(`${MODRINTH}/project/${w.project_id}`), f = w.files.find(f => f.primary) ?? w.files[0], l = [opisModa(i, w, f)];
    for (const d of w.dependencies ?? []) if (d.dependency_type === 'required' && d.project_id) l.push(...await zProjektu(d.project_id, mc, bylo)); return l;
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
    const p = profile().filter(p => p.mc === r.mc && p.fabric).sort((a, b) => b.grany - a.grany)[0], s = p ? spis(p.id) : {}, z = p ? zawartosc(p.id) : [], ma = m => z.some(x => x.typ === 'mod' && x.wlaczony && (x.plik === m.plik || (m.projekt && x.projekt === m.projekt && s[x.projekt].wersja === m.wersja)));
    const brak = (r.mody ?? []).filter(m => !ma(m)); return { profil: p ?? null, pobrac: brak.filter(m => m.projekt && m.wersja && m.url), reczne: brak.filter(m => !(m.projekt && m.wersja && m.url)) };
  }
  async function wejdz(r) {
    let { profil: p } = planWejscia(r); p ??= (await utworz({ nazwa: r.nazwa, mc: r.mc })).profil; const { pobrac } = planWejscia(r);
    for (const m of pobrac) { const x = zawartosc(p.id).find(x => x.projekt === m.projekt && !x.wlaczony); if (x) await przelacz(p.id, 'mod', x.plik, true); await instaluj(p.id, m.projekt, 'mod', new Set(), { wersja: m.wersja, przez: 'serwer' }); }
    fs.mkdirSync(path.join(gdzie(p.id), 'config'), { recursive: true }); fs.writeFileSync(path.join(gdzie(p.id), DOLACZ), `${r.nazwa}.FHclient\n${Date.now()}\n`); return p;
  }
  /** Gra poprosiła o ponowne włączenie, bo pobrała mody serwera. */
  function wraca(id) { const f = path.join(gdzie(id), DOLACZ); try { const [n, t, co] = fs.readFileSync(f, 'utf8').split('\n'); if (co !== 'restart' || Date.now() - t > 600000) return null; fs.writeFileSync(f, `${n}\n${Date.now()}\n`); return n; } catch { return null; } }

  /** Sam mod do wskazanego folderu, dla serwerów. */
  async function modDo(slug, mc, folder, bylo = new Set()) { const w = await najnowsza(slug, 'mod', mc); if (!w || bylo.has(w.project_id)) return; bylo.add(w.project_id); const f = w.files.find(f => f.primary) ?? w.files[0]; await pobierzPlik(f, path.join(folder, bezpieczna(f.filename))); for (const d of w.dependencies ?? []) if (d.dependency_type === 'required' && d.project_id) await modDo(d.project_id, mc, folder, bylo); }

  const usun = async id => { profil(id); await fsp.rm(gdzie(id), { recursive: true, force: true }); zapisz(PLIK, profile().filter(p => p.id !== id)); usunZLaunchera(id); };

  async function loader(mc) {
    const l = await json(`${FABRIC}/${encodeURIComponent(mc)}`).catch(e => { if (e.status === 400 || e.status === 404) return []; throw e; });
    const w = l.find(x => x.loader.stable) ?? l[0]; if (!w) throw new Error(`Fabric nie obsługuje wersji ${mc}. Utwórz profil bez modów.`); return w.loader.version;
  }

  // ── Modrinth ──
  function szukaj({ co = '', typ = 'mod', mc, sort = 'relevance', od = 0, kategoria }) {
    const f = [[`project_type:${typ}`]]; if (mc) f.push([`versions:${mc}`]); if (typ === 'mod') f.push(['categories:fabric']); if (kategoria) f.push([`categories:${kategoria}`]);
    return json(`${MODRINTH}/search?${new URLSearchParams({ query: co, facets: JSON.stringify(f), index: sort, offset: od, limit: 24 })}`, 60000);
  }
  async function najnowsza(projekt, typ, mc) {
    const q = new URLSearchParams({ game_versions: JSON.stringify([mc]) }); if (typ === 'mod') q.set('loaders', '["fabric"]');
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
    if (typ === 'mod' && !p.fabric) throw new Error('Ten profil jest bez modów (Vanilla)');
    const w = (dokladna && await json(`${MODRINTH}/version/${dokladna.wersja}`).then(v => v.game_versions?.includes(p.mc) && v).catch(() => null)) || await najnowsza(projekt, typ, p.mc); if (!w) throw new Error(`Brak wersji dla Minecrafta ${p.mc}`);
    if (odwiedzone.has(w.project_id)) return; odwiedzone.add(w.project_id);
    let s = spis(id); const stary = s[w.project_id];
    if (!stary || stary.wersja !== w.id) {
      const plik = w.files.find(f => f.primary) ?? w.files[0], nazwa = bezpieczna(plik.filename), f = path.join(gdzie(id), FOLDERY[typ]), info = await json(`${MODRINTH}/project/${w.project_id}`);
      fs.mkdirSync(f, { recursive: true });
      await pobierzPlik(plik, path.join(f, nazwa));
      if (stary && stary.plik !== nazwa) for (const k of ['', '.disabled']) await fsp.rm(path.join(f, stary.plik + k), { force: true });
      s = spis(id); s[w.project_id] = { typ, plik: nazwa, wersja: w.id, numer: w.version_number, tytul: info.title, ikona: info.icon_url, slug: info.slug, ...(dokladna && { przez: dokladna.przez }) }; zapiszSpis(id, s);
    }
    for (const d of w.dependencies ?? []) if (d.dependency_type === 'required' && d.project_id) await instaluj(id, d.project_id, 'mod', odwiedzone, d.version_id ? { wersja: d.version_id, przez: w.project_id } : null);
  }

  // ── Pliki w profilu (też te dodane ręcznie) ──
  function zawartosc(id) {
    const s = Object.entries(spis(id)), wynik = [];
    for (const [typ, f] of Object.entries(FOLDERY)) {
      let l; try { l = fs.readdirSync(path.join(gdzie(id), f), { withFileTypes: true }); } catch { continue; }
      for (const x of l) {
        const wl = !x.name.endsWith('.disabled'), plik = wl ? x.name : x.name.slice(0, -9);
        if (!/\.(jar|zip)$/i.test(plik) || plik.startsWith('fhclient-')) continue;
        const z = s.find(([, m]) => m.plik === plik && m.typ === typ);
        wynik.push({ typ, plik, wlaczony: wl, projekt: z?.[0], tytul: z?.[1].tytul ?? plik, ikona: z?.[1].ikona, numer: z?.[1].numer ?? 'z pliku' });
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
  async function wrzuc(id, pliki, typZip = 'resourcepack') {
    let ile = 0; for (const p of pliki) { const typ = /\.jar$/i.test(p) ? 'mod' : /\.zip$/i.test(p) ? typZip : null; if (!typ) continue; const cel = sciezka(id, typ, p); await fsp.mkdir(path.dirname(cel), { recursive: true }); await fsp.copyFile(p, cel); ile++; } return ile;
  }
  async function aktualizuj(id) {
    let ile = 0; const l = zawartosc(id).filter(x => x.projekt && x.wlaczony), jest = new Set(l.map(x => x.projekt));
    for (const [i, x] of l.entries()) {
      const przez = spis(id)[x.projekt]?.przez; if (przez === 'serwer' || jest.has(przez)) continue; // wersję wybiera mod, który tego wymaga, np. Iris dla Sodium
      postep({ tekst: 'Sprawdzam: ' + x.tytul, ile: i / l.length }); const przed = spis(id)[x.projekt]?.wersja;
      try { await instaluj(id, x.projekt, x.typ); } catch {} if (spis(id)[x.projekt]?.wersja !== przed) ile++;
    }
    postep(null); return ile;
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
    const p = profil(id), pliki = LISTY.filter(f => fs.existsSync(f));
    if (!pliki.length) throw new Error('BRAK_LAUNCHERA');
    await uzupelnij(id);
    let wersjaGry = p.mc;
    if (p.fabric) {
      wersjaGry = `fabric-loader-${p.loader}-${p.mc}`; const cel = path.join(minecraft, 'versions', wersjaGry, wersjaGry + '.json');
      if (!fs.existsSync(cel)) { const d = await json(`${FABRIC}/${encodeURIComponent(p.mc)}/${p.loader}/profile/json`); wersjaGry = bezpieczna(d.id); zapisz(path.join(minecraft, 'versions', wersjaGry, wersjaGry + '.json'), d); }
    }
    const uwagi = p.fabric ? await pogodz(id).catch(() => []) : []; postep(null);
    const menu = await wgrajMod(p), teraz = new Date().toISOString();
    for (const f of pliki) {
      const d = czytaj(f, null); if (!d) throw new Error('Nie mogę odczytać ' + path.basename(f));
      if (!fs.existsSync(f + '.fh-kopia')) fs.copyFileSync(f, f + '.fh-kopia');
      const s = d.profiles?.['fhclient-' + id];
      d.profiles = { ...d.profiles, ['fhclient-' + id]: { created: s?.created ?? teraz, icon: 'Grass', ...s, name: 'FH Client: ' + p.nazwa, type: 'custom', gameDir: gdzie(id), lastVersionId: wersjaGry, lastUsed: teraz, javaArgs: `-Xmx${p.ram}M ${JVM}` } }; zapisz(f, d);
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
  const zapomnij = () => pamiec.clear();
  async function skin(nick, zalogowany) {
    let k = zalogowany ?? konto();
    if (nick) { if (!/^\w{2,16}$/.test(nick)) throw new Error('Taki nick nie istnieje'); const d = await json('https://api.mojang.com/users/profiles/minecraft/' + nick).catch(e => { if (e.status === 404) throw new Error('Nie ma konta premium o tym nicku'); throw e; }); k = { id: d.id, nazwa: d.name }; }
    if (!k) return null;
    const plik = path.join(dom, 'skin.json'), kopia = czytaj(plik, null);
    try {
      const d = await json(`https://sessionserver.mojang.com/session/minecraft/profile/${k.id.replace(/[^0-9a-f]/gi, '')}`), t = JSON.parse(Buffer.from(d.properties.find(p => p.name === 'textures').value, 'base64')).textures.SKIN;
      if (!t) return { nazwa: k.nazwa, obraz: null };
      const u = new URL(t.url); if (u.host !== 'textures.minecraft.net') throw new Error('Zły adres skina'); u.protocol = 'https:';
      const s = { id: k.id, nazwa: k.nazwa, smukly: t.metadata?.model === 'slim', obraz: 'data:image/png;base64,' + Buffer.from(await (await zapytaj(u.href)).arrayBuffer()).toString('base64') }; zapisz(plik, s); return s;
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
    for (const [k, v] of Object.entries(h)) if (/^[a-z]{2,12}$/.test(k)) c[k] = { wl: !!v.wl, x: n(v.x, 0, 1), y: n(v.y, 0, 1), s: n(v.s, .5, 3), kolor: Math.round(n(v.kolor, -1, 7)), bezTla: !!v.bezTla };
    const o = {}; for (const [k, [x, a, b]] of Object.entries(HUD_OGOLNE)) if (ogolne[k] !== undefined) o[k] = typeof x === 'boolean' ? !!ogolne[k] : Math.round(n(ogolne[k], a, b));
    const p = plikHud(id), d = czytaj(p, {}); zapisz(p, { ...d, ...o, hud: { ...d.hud, ...c } });
  }

  /** Wszystko poza samą grą, gdy uruchamia ją nasz silnik. */
  async function przedStartem(id) { const p = profil(id); await uzupelnij(id); const uwagi = p.fabric ? await pogodz(id).catch(() => []) : []; postep(null); const menu = await wgrajMod(p); zmien(id, { grany: Date.now() }); return { ...profil(id), menu, uwagi }; }

  return { MODY, planWejscia, wejdz, wraca, maks, zapomnij, przedStartem, turbo, modDo, wgrajMod: id => wgrajMod(profil(id)), profil, hud, zapiszHud, konto, skin, duplikuj, zrzuty, wersje, profile, utworz, usun, zmien, szukaj, instaluj, zawartosc, przelacz, wyrzuc, wrzuc, aktualizuj, przygotuj, modDla, folder: id => (profil(id), gdzie(id)) };
}
module.exports = { rdzen, bezpieczna, PACZKA_FPS };
