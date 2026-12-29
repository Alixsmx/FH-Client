const $ = (s, e = document) => e.querySelector(s), $$ = (s, e = document) => [...e.querySelectorAll(s)];
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
const ik = n => `<svg viewBox="0 0 256 256" aria-hidden="true"><path d="${IKONY[n]}"/></svg>`;
const TYPY = { mod: ['Mody', 'mod'], resourcepack: ['Paczki zasobów', 'paczka'], shader: ['Shadery', 'shader'] };
const liczba = n => new Intl.NumberFormat('pl', { notation: 'compact' }).format(n);
const obraz = u => /^https:\/\/cdn\.modrinth\.com\//.test(u ?? '') ? `<img class="ob" src="${esc(u)}" alt="" loading="lazy">` : `<span class="ob">${ik('image')}</span>`;
let S = { profile: [], ram: 8192 }, W = { co: 'profil', id: null, karta: 'mod' }, Q = { typ: 'mod', co: '', sort: 'downloads', kategoria: '', od: 0 }, wersje, bieg = 0;

async function api(co, ...a) { const w = await fh.api(co, ...a); if (w.blad) throw new Error(w.blad); return w.ok; }
let zegar; function dymek(t) { const d = $('#dymek'); d.textContent = t; d.hidden = false; clearTimeout(zegar); zegar = setTimeout(() => d.hidden = true, 5000); }
// Blokuje przycisk na czas pracy i pokazuje błąd zwykłym zdaniem.
async function praca(b, f) { if (b?.disabled) return; if (b) b.disabled = true; try { return await f(); } catch (e) { dymek(e.message); } finally { if (b) b.disabled = false; $('#postep').hidden = true; } }
const profil = () => S.profile.find(p => p.id === W.id);
const odswiez = async () => { S.profile = await api('profile'); if (!profil()) W.id = [...S.profile].sort((a, b) => b.grany - a.grany || b.utworzony - a.utworzony)[0]?.id ?? null; bok(); };

function bok() {
  document.documentElement.style.setProperty('--akcent', SCENY[scena(profil())].a);
  $('#profile').innerHTML = S.profile.map(p => `<button class="poz" data-id="${p.id}" ${W.co === 'profil' && p.id === W.id ? 'aria-current="page"' : ''}><canvas class="mini"></canvas><span>${esc(p.nazwa)}<small>${esc(p.mc)}${p.fabric ? '' : ', Vanilla'}</small></span></button>`).join('');
  $$('#profile .mini').forEach((c, i) => krajobraz(c, S.profile[i], 48, 48));
  $('[data-w=odkrywaj]').toggleAttribute('aria-current', W.co === 'odkrywaj');
}
function idz(z) { Object.assign(W, z); bok(); rysuj(); $('#tresc').scrollTop = 0; }
const rysuj = () => W.co === 'odkrywaj' ? odkrywaj() : widokProfilu();

// Krajobraz z bloków: rysowany raz, inny dla każdego profilu, bez żadnej pętli animacji. [niebo, odległe, średnie, bliskie, światło, akcent]
const SCENY = {
  zmierzch: { n: 'Zmierzch', a: '#ff5a36', niebo: ['#1a1238', '#3b1f55', '#7b2f63', '#d94f4a', '#ff8a4a', '#ffc070'], g: ['#7a3558', '#45234a', '#150f1f'], s: '#ffe0a3' },
  zorza: { n: 'Zorza', a: '#6ff0b0', niebo: ['#040a1a', '#06142a', '#0a2338', '#0d3a48', '#11505a', '#1c6b68'], g: ['#12404c', '#0b2733', '#060f16'], s: '#eafff5', zorza: true },
  ocean: { n: 'Ocean', a: '#5cb0ff', niebo: ['#0b1f6b', '#1538a0', '#2157d0', '#3c82f0', '#6cb0ff', '#b4dcff'], g: ['#2c66c0', '#173c85', '#0a1838'], s: '#ffffff' },
  nether: { n: 'Nether', a: '#ff5050', niebo: ['#140205', '#2c050a', '#4f0a10', '#7d1216', '#b3231a', '#e8481e'], g: ['#6a1016', '#3a080d', '#120305'], s: '#ffb02e' },
  zloto: { n: 'Złoto', a: '#ffc72e', niebo: ['#2a1606', '#5a300a', '#99560e', '#d4851a', '#f3b13a', '#ffdc82'], g: ['#a8651a', '#5e3710', '#1c1006'], s: '#fff6d6' },
};
const scena = p => p?.scena in SCENY ? p.scena : Object.keys(SCENY)[parseInt((p?.id ?? '0').slice(0, 4), 16) % 5];
function krajobraz(c, p, w = 320, h = 128) {
  c.width = w; c.height = h; const g = c.getContext('2d'), S = SCENY[scena(p)]; let z = parseInt(p.id.slice(0, 8), 16) || 1; const los = () => (z = Math.imul(z ^ z >>> 15, 2246822519) + 0x9e3779b9 | 0, (z >>> 0) / 2 ** 32), bl = (k, x, y, a, b) => { g.fillStyle = k; g.fillRect(x | 0, y | 0, a, b); };
  const pas = h * .74 / S.niebo.length; S.niebo.forEach((k, i) => { bl(k, 0, i * pas, w, h); if (i) for (let x = 0; x < w; x += 2) if (los() < .5) bl(k, x, i * pas - 2, 2, 2); });
  for (let i = 0; i < w / 5; i++) { g.globalAlpha = .25 + los() * .6; bl('#fff', los() * w, los() * h * .32, 1, 1); } g.globalAlpha = 1;
  if (S.zorza) for (let x = 0; x < w; x += 2) { const y = h * (.2 + .08 * Math.sin(x / 23) + .04 * Math.sin(x / 9)); for (let j = 0; j < 16; j++) { g.globalAlpha = .34 * (1 - j / 16); bl(j < 5 ? '#8affc9' : '#3fc0c9', x, y + j * 2, 2, 2); } } g.globalAlpha = 1;
  const r = Math.round(h * .085), sx = w * .56, sy = h * .36; g.globalAlpha = .18; bl(S.s, sx - r * 2, sy - r * 2, r * 4, r * 4); g.globalAlpha = 1; bl(S.s, sx - r, sy - r, r * 2, r * 2);
  for (let i = 0; i < 6; i++) { const x = los() * w, y = h * (.12 + los() * .3), d = 14 + los() * 26; g.globalAlpha = .16; bl('#fff', x, y, d, 3); bl('#fff', x + 5, y - 3, d * .6, 3); } g.globalAlpha = 1;
  S.g.forEach((k, i) => {
    const y = h * [.6, .72, .86][i], roz = h * [.13, .1, .06][i]; let x = 0, d = y; const jasny = S.niebo[4 - i];
    while (x < w) {
      const n = 4 + Math.floor(los() * 9); d = Math.max(y - roz, Math.min(y + roz, d + Math.round((los() - .5) * 5) * 2)); bl(k, x, d, n, h); g.globalAlpha = [.35, .2, .3][i]; bl(i === 2 ? S.a : jasny, x, d, n, 2); g.globalAlpha = 1;
      if (i && los() < .34) { const t = 5 + Math.floor(los() * 5) * 2, m = x + n / 2; bl(k, m, d - t, 2, t); for (let q = 0; q < 4; q++) bl(k, m - 5 + q, d - t - 1 + (3 - q) * 3 - 6, 12 - q * 2, 3); }
      x += n;
    }
  });
}

async function widokProfilu() {
  const p = profil(), t = $('#tresc');
  if (!p) { t.innerHTML = `<div class="tresc pusto" style="padding-top:22vh"><h1>Zacznij od profilu</h1><p>Wybierz wersję gry, a FH Client sam doda mody na FPS-y.</p><button class="guzik glowny" data-a="nowy">${ik('plus')}Nowy profil</button></div>`; return; }
  t.innerHTML = `<section class="gora"><canvas class="tlo"></canvas><canvas id="ludzik" title="Przeciągnij, żeby obrócić"></canvas><div class="scena"><select id="poza" aria-label="Poza postaci">${Object.entries(POZY).map(([k, v]) => `<option value="${k}" ${k === ust('poza', 'luz') ? 'selected' : ''}>${v.n}</option>`).join('')}</select>${Object.entries(SCENY).map(([k, v]) => `<button data-s="${k}" style="--k:${v.a}" title="${v.n}" aria-label="Tło: ${v.n}" aria-pressed="${k === scena(p)}"></button>`).join('')}</div><button class="gracz" data-a="nick">${esc(gracz?.nazwa ?? 'Ustaw swój skin')}</button><p>${esc(p.nazwa)}</p><div class="numer">${esc(p.mc)}</div><div class="rzad"><button class="guzik glowny graj" data-a="graj">${ik('play')}Graj</button><p id="info">${p.fabric ? 'Fabric' : 'Vanilla, bez modów'}, ${(p.ram / 1024).toFixed(1).replace('.0', '').replace('.', ',')} GB RAM</p></div></section>
    <div class="tresc"><div class="karty" role="tablist">${Object.entries(TYPY).filter(([k]) => p.fabric || k === 'resourcepack').map(([k, v]) => `<button role="tab" data-k="${k}" aria-selected="${W.karta === k}">${v[0]}</button>`).join('')}<button role="tab" data-k="zrzuty" aria-selected="${W.karta === 'zrzuty'}">Zrzuty</button><button role="tab" data-k="ust" aria-selected="${W.karta === 'ust'}">Ustawienia</button></div><div id="karta"></div></div>`;
  krajobraz($('.tlo', t), p); postac($('#ludzik'), gracz, ust('poza', 'luz')); karta();
  if (p.fabric) { const m = await api('menu', p.mc).catch(() => false), i = $('#info'); if (i && profil() === p) i.textContent += m ? ', menu FH pod prawym Shiftem' : ', bez menu FH w grze'; }
}
async function karta() {
  const p = profil(), k = $('#karta'), nr = ++bieg; if (!p.fabric && !['resourcepack', 'zrzuty', 'ust'].includes(W.karta)) { W.karta = 'resourcepack'; return widokProfilu(); }
  if (W.karta === 'ust') {
    const max = Math.max(2048, Math.min(32768, Math.floor(S.ram * .75 / 512) * 512));
    k.innerHTML = `<form class="ust"><label>Nazwa<input type="text" name="nazwa" maxlength="40" value="${esc(p.nazwa)}"></label><label><span>Pamięć RAM: <output>${p.ram / 1024}</output> GB</span><input type="range" name="ram" min="1024" max="${max}" step="512" value="${p.ram}"><small>4 GB wystarcza na sam boost FPS. Przy 32 chunkach albo wielu modach daj 6-8 GB. Więcej zwykle nie przyspiesza gry.</small></label><div class="rzad"><button type="button" class="guzik" data-a="folder">${ik('folder-simple')}Folder profilu</button><button type="button" class="guzik" data-a="duplikuj">${ik('plus')}Zrób kopię</button><button type="button" class="guzik" data-a="usun">${ik('trash')}Usuń profil</button></div></form>`;
    const f = $('form', k); f.ram.oninput = () => $('output', k).textContent = f.ram.value / 1024;
    f.onchange = () => praca(null, async () => { await api('zmien', p.id, { nazwa: f.nazwa.value, ram: +f.ram.value }); await odswiez(); }); f.onsubmit = e => e.preventDefault(); return;
  }
  if (W.karta === 'zrzuty') { const l = await api('zrzuty', p.id); if (nr === bieg && k.isConnected) k.innerHTML = l.length ? `<div class="zrzuty">${l.map(x => `<button data-z="${esc(x.nazwa)}" title="Otwórz"><img src="${x.obraz}" alt="${esc(x.nazwa)}"></button>`).join('')}</div>` : '<div class="pusto">Zrób zrzut w grze klawiszem F2, a pojawi się tutaj.</div>'; return; }
  const l = (await api('zawartosc', p.id).catch(e => (dymek(e.message), []))).filter(x => x.typ === W.karta); if (nr !== bieg || !k.isConnected) return;
  k.innerHTML = `<div class="rzad" style="margin-bottom:14px"><button class="guzik" data-a="dodaj">${ik('magnifying-glass')}Znajdź na Modrinth</button><button class="guzik" data-a="plik">${ik('upload-simple')}Dodaj z pliku</button>${l.some(x => x.projekt) ? `<button class="guzik" data-a="aktual">${ik('arrows-clockwise')}Aktualizuj wszystko</button>` : ''}<span class="cichy">albo przeciągnij pliki na okno</span></div>
    <div class="lista">${l.map(x => `<div class="mod ${x.wlaczony ? '' : 'wyl'}" data-plik="${esc(x.plik)}">${obraz(x.ikona)}<span class="opis"><b>${esc(x.tytul)}</b><small>${esc(x.numer)}</small></span>${W.karta === 'mod' ? `<input type="checkbox" class="przel" aria-label="Włącz ${esc(x.tytul)}" ${x.wlaczony ? 'checked' : ''}>` : '<i></i>'}<button class="ikonka" data-a="wyrzuc" title="Usuń" aria-label="Usuń ${esc(x.tytul)}">${ik('trash')}</button></div>`).join('') || `<div class="pusto">Nic tu jeszcze nie ma.</div>`}</div>`;
}

async function odkrywaj() {
  const t = $('#tresc'), p = profil();
  t.innerHTML = `<div class="tresc"><h1>Mody i paczki</h1><p class="cichy" style="margin:6px 0 18px">${p ? `Z Modrintha, tylko zgodne z profilem <b style="color:#fff">${esc(p.nazwa)}</b> (${esc(p.mc)})` : 'Najpierw utwórz profil, żeby instalować.'}</p>
    <div class="karty" role="tablist">${Object.entries(TYPY).map(([k, v]) => `<button role="tab" data-t="${k}" aria-selected="${Q.typ === k}">${v[0]}</button>`).join('')}</div>
    <form class="rzad" id="szukaj"><input class="rosnie" type="search" name="co" placeholder="Szukaj po nazwie" aria-label="Szukaj" value="${esc(Q.co)}">${Q.typ === 'mod' ? `<select name="kategoria" aria-label="Kategoria">${[['', 'Wszystkie'], ['optimization', 'Optymalizacja'], ['utility', 'Przydatne'], ['decoration', 'Wygląd'], ['adventure', 'Przygoda'], ['equipment', 'Ekwipunek'], ['worldgen', 'Świat'], ['library', 'Biblioteki']].map(([v, n]) => `<option value="${v}" ${v === Q.kategoria ? 'selected' : ''}>${n}</option>`).join('')}</select>` : ''}<select name="sort" aria-label="Kolejność">${[['downloads', 'Najpopularniejsze'], ['relevance', 'Najtrafniejsze'], ['updated', 'Ostatnio zmienione'], ['newest', 'Najnowsze']].map(([v, n]) => `<option value="${v}" ${v === Q.sort ? 'selected' : ''}>${n}</option>`).join('')}</select></form><div class="siatka"></div><div class="pusto" id="dalej"></div></div>`;
  const f = $('#szukaj'); let z; f.onsubmit = e => e.preventDefault(); f.oninput = () => { clearTimeout(z); z = setTimeout(() => { Q.co = f.co.value; Q.sort = f.sort.value; Q.kategoria = f.kategoria?.value ?? ''; Q.od = 0; wyniki(); }, 300); };
  Q.od = 0; wyniki();
}
async function wyniki() {
  const nr = ++bieg, p = profil(), s = $('.siatka'), d = $('#dalej'); d.textContent = 'Szukam';
  try {
    const [w, l] = await Promise.all([api('szukaj', { ...Q, kategoria: Q.typ === 'mod' ? Q.kategoria : '', mc: p?.mc }), p ? api('zawartosc', p.id) : []]); if (nr !== bieg || !s.isConnected) return;
    const sa = new Set(l.map(x => x.projekt));
    const h = w.hits.map(m => `<article class="kafel" data-projekt="${esc(m.project_id)}">${obraz(m.icon_url)}<div class="opis"><b>${esc(m.title)}</b><p>${esc(m.description)}</p></div><div class="dol"><span>${liczba(m.downloads)} pobrań</span>${sa.has(m.project_id) ? `<button class="guzik" disabled>${ik('check')}Dodane</button>` : `<button class="guzik" data-a="instaluj" ${p && (p.fabric || Q.typ === 'resourcepack') ? '' : 'disabled'}>${ik('download-simple')}Dodaj</button>`}</div></article>`).join('');
    if (Q.od) s.insertAdjacentHTML('beforeend', h); else s.innerHTML = h;
    d.innerHTML = !w.total_hits ? 'Nic nie znalazłem dla tej wersji gry.' : Q.od + 24 < w.total_hits ? '<button class="guzik" data-a="wiecej">Pokaż więcej</button>' : '';
  } catch (e) { if (nr === bieg) d.innerHTML = `${esc(e.message)}<button class="guzik" data-a="ponow">Spróbuj ponownie</button>`; }
}

// ── Okna ──
const okno = h => { const o = $('#okno'); o.innerHTML = h; o.onclose = null; o.returnValue = ''; if (!o.open) o.showModal(); return o; };
const pytanie = (t, opis, tak) => new Promise(ok => { const o = okno(`<form method="dialog"><h2>${esc(t)}</h2><p>${esc(opis)}</p><div class="koniec"><button class="guzik" value="">Anuluj</button><button class="guzik glowny" value="tak">${esc(tak)}</button></div></form>`); o.onclose = () => ok(o.returnValue === 'tak'); });
async function nowy() {
  const max = Math.max(2048, Math.min(8192, Math.floor(S.ram * .5 / 1024) * 1024));
  const o = okno(`<form><h2>Nowy profil</h2><div class="pole"><span class="rzad"><span class="rosnie">Wersja gry</span><select name="typ" aria-label="Rodzaj wersji"><option value="release">Wydania</option><option value="snapshot">Snapshoty</option><option value="old_beta">Stare bety</option><option value="old_alpha">Stare alfy</option></select></span><div class="wersje"><span class="cichy" style="padding:8px">Wczytuję</span></div><small id="owersji"></small></div>
    <label class="pole">Nazwa<input type="text" name="nazwa" maxlength="40" placeholder="np. PvP"></label>
    <div class="pole">Ustawienia na start<div class="wybor">${[['fps', 'Max FPS', '8 chunków, mało efektów'], ['pvp', 'PvP', '12 chunków, czysty obraz'], ['ladny', 'Ładny', '32 chunki, pełne efekty']].map(([v, n, d]) => `<label><input type="radio" name="tryb" value="${v}" ${v === 'pvp' ? 'checked' : ''}>${n}<small>${d}</small></label>`).join('')}</div></div>
    <label class="rzad"><input type="checkbox" class="przel" name="fps" checked><span class="rosnie"><b>Paczka FPS</b><br><small class="cichy">Sodium, Lithium, ModernFix, C2ME, Iris i reszta, dobrane do wersji</small></span></label>
    <div class="koniec"><button type="button" class="guzik" data-a="zamknij">Anuluj</button><button class="guzik glowny" disabled>Utwórz</button></div></form>`);
  const f = $('form', o), g = $('.glowny', f); let mc;
  const lista = () => { $('.wersje', f).innerHTML = wersje.filter(v => v.typ === f.typ.value).map(v => `<button type="button" title="${esc(v.id)}" data-mc="${esc(v.id)}" aria-pressed="${v.id === mc}">${esc(v.id)}</button>`).join(''); };
  f.typ.onchange = lista;
  $('.wersje', f).onclick = e => { const b = e.target.closest('[data-mc]'); if (!b) return; mc = b.dataset.mc; $$('.wersje button', f).forEach(x => x.setAttribute('aria-pressed', x === b)); const v = wersje.find(v => v.id === mc); f.fps.disabled = !v.fabric; $('#owersji').textContent = v.fabric ? '' : 'Tej wersji nie obsługuje Fabric, więc profil będzie bez modów.'; g.disabled = false; };
  f.onsubmit = e => { e.preventDefault(); const fabric = wersje.find(v => v.id === mc).fabric; praca(g, async () => { const w = await api('utworz', { nazwa: f.nazwa.value, mc, tryb: f.tryb.value, fabric, fps: f.fps.checked && fabric, ram: Math.min(4096, max) }); o.close(); await odswiez(); idz({ co: 'profil', id: w.profil.id, karta: 'mod' }); if (w.brak.length) dymek(`Na ${mc} nie ma: ${w.brak.join(', ')}. Reszta modów dodana.`); }); };
  try { wersje ??= await api('wersje'); if (f.isConnected) lista(); } catch (e) { if (f.isConnected) $('.wersje', f).textContent = e.message; }
}

// ── Postać ze skinem: sama bierze konto z launchera Minecrafta, a po zalogowaniu na inne podmienia skin ──
const ust = (k, d) => { try { return localStorage.getItem(k) ?? d; } catch { return d; } }, zapamietaj = (k, v) => { try { v ? localStorage.setItem(k, v) : localStorage.removeItem(k); } catch {} };
let gracz = null, ktore = '';
async function skin(sila) {
  const nick = ust('nick', ''), k = nick || (await api('konto'))?.id || ''; if (k === ktore && !sila) return; const g = await api('skin', nick || null); ktore = k; gracz = g;
  const c = $('#ludzik'); if (c) { postac(c, gracz, ust('poza', 'luz'), true); $('.gracz').textContent = gracz?.nazwa ?? 'Ustaw swój skin'; }
}
window.addEventListener('focus', () => skin().catch(() => {}));

const AKCJE = {
  nick: () => { const o = okno(`<form><h2>Twój skin</h2><p class="cichy">Postać sama bierze skin konta zalogowanego w launcherze Minecrafta. Możesz też wpisać inny nick.</p><label class="pole">Nick<input type="text" name="nick" maxlength="16" spellcheck="false" value="${esc(ust('nick', ''))}" placeholder="puste = konto z launchera"></label><div class="koniec"><button type="button" class="guzik" data-a="zamknij">Anuluj</button><button class="guzik glowny">Zapisz</button></div></form>`), f = $('form', o); f.onsubmit = e => { e.preventDefault(); praca($('.glowny', f), async () => { const n = f.nick.value.trim(); if (n) await api('skin', n); zapamietaj('nick', n); await skin(true); o.close(); if (!gracz) dymek('Zaloguj się w launcherze Minecrafta albo wpisz nick'); }); }; },
  duplikuj: async () => { const k = await api('duplikuj', W.id); await odswiez(); idz({ co: 'profil', id: k.id }); },
  nowy, zamknij: () => $('#okno').close(), wiecej: () => { Q.od += 24; wyniki(); }, ponow: () => wyniki(), folder: () => api('folder', W.id),
  dodaj: () => { Q = { ...Q, typ: W.karta, co: '', od: 0 }; idz({ co: 'odkrywaj' }); },
  plik: async () => { if (await api('wybierz', W.id, W.karta)) karta(); },
  aktual: async () => { const n = await api('aktualizuj', W.id); dymek(n ? `Zaktualizowane: ${n}` : 'Wszystko jest aktualne'); karta(); },
  wyrzuc: async b => { await api('wyrzuc', W.id, W.karta, b.closest('.mod').dataset.plik); karta(); },
  usun: async () => { const p = profil(); if (await pytanie(`Usunąć „${p.nazwa}”?`, 'Znikną też światy, mody i zrzuty z tego profilu. Nie da się tego cofnąć.', 'Usuń profil')) { await api('usun', p.id); W.karta = 'mod'; await odswiez(); idz({ co: 'profil' }); } },
  instaluj: async b => { const k = b.closest('.kafel'), t = Q.typ; b.innerHTML = 'Pobieram'; try { await api('instaluj', W.id, k.dataset.projekt, t); b.outerHTML = `<button class="guzik" disabled>${ik('check')}Dodane</button>`; } catch (e) { b.innerHTML = ik('download-simple') + 'Dodaj'; throw e; } },
  graj: async () => {
    try {
      let w = await api('graj', W.id);
      if (w.otwarty) { if (!await pytanie('Launcher Minecrafta jest otwarty', 'Muszę go uruchomić ponownie, żeby zobaczył Twój profil. Jeśli grasz, najpierw wyjdź z gry.', 'Uruchom ponownie')) return; w = await api('graj', W.id, true); }
      const p = profil(); okno(`<form method="dialog"><h2>Został jeden klik</h2><p>W launcherze Minecrafta jest już wybrany <b>FH Client: ${esc(p.nazwa)}</b>. Zaloguj się kontem Microsoft, jeśli o to poprosi, i kliknij <b>Graj</b>.</p>${w.uwagi?.length ? `<p class="cichy">${esc(w.uwagi.join('. '))}.</p>` : ''}${w.menu ? '<p class="cichy">W grze menu FH Client otworzysz prawym Shiftem albo z menu pod Escape.</p>' : ''}<div class="koniec"><button class="guzik glowny">Jasne</button></div></form>`); await odswiez();
    } catch (e) { if (e.message !== 'BRAK_LAUNCHERA') throw e; if (await pytanie('Potrzebny jest launcher Minecrafta', 'FH Client loguje Cię przez oficjalny launcher. Zainstaluj go, zaloguj się kontem premium i uruchom go raz.', 'Pobierz launcher')) api('strona'); }
  },
};
document.addEventListener('click', e => {
  const b = e.target.closest('button'); if (!b) return; const d = b.dataset;
  if (d.a) return void praca(b, () => AKCJE[d.a](b));
  if (d.id) idz({ co: 'profil', id: d.id }); else if (d.w) idz({ co: d.w }); else if (d.z) api('zrzut', W.id, d.z); else if (d.s) praca(null, async () => { await api('zmien', W.id, { scena: d.s }); await odswiez(); $$('[data-s]').forEach(x => x.setAttribute('aria-pressed', x === b)); krajobraz($('.gora .tlo'), profil()); }); else if (d.k) { W.karta = d.k; $$('[data-k]').forEach(x => x.setAttribute('aria-selected', x === b)); karta(); } else if (d.t) { Q.typ = d.t; odkrywaj(); }
});
document.addEventListener('change', e => { if (e.target.id === 'poza') { zapamietaj('poza', e.target.value); postac($('#ludzik'), gracz, e.target.value); return; } const m = e.target.closest('.mod'); if (m) praca(e.target, async () => { try { await api('przelacz', W.id, W.karta, m.dataset.plik, e.target.checked); m.classList.toggle('wyl', !e.target.checked); } catch (x) { e.target.checked = !e.target.checked; throw x; } }); });
document.addEventListener('dragover', e => { e.preventDefault(); if (e.dataTransfer.types.includes('Files')) document.body.classList.add('ciagnie'); });
document.addEventListener('dragleave', e => { if (!e.relatedTarget) document.body.classList.remove('ciagnie'); });
document.addEventListener('drop', e => { e.preventDefault(); document.body.classList.remove('ciagnie'); const l = [...e.dataTransfer.files].map(fh.sciezka); if (!l.length || !profil()) return; const zip = (W.co === 'odkrywaj' ? Q.typ : W.karta) === 'shader' ? 'shader' : 'resourcepack'; praca(null, async () => { const n = await api('wrzuc', W.id, l, zip); dymek(n ? `Dodane pliki: ${n}` : 'Przyjmuję tylko pliki .jar i .zip'); if (W.co === 'profil') { if (n) W.karta = /\.jar$/i.test(l[0]) ? 'mod' : zip; rysuj(); } }); });

fh.na('postep', p => { const e = $('#postep'); e.hidden = !p; if (p) { $('span', e).textContent = p.tekst; $('b', e).style.width = p.ile * 100 + '%'; } });
fh.na('blad', dymek);
const akt = a => { const s = $('#start'); if (a.stan === 'gotowy') { s.classList.add('koniec'); setTimeout(() => s.hidden = true, 260); return; } $('p', s).textContent = { sprawdzam: 'Sprawdzam aktualizacje', pobieram: `Pobieram wersję ${a.wersja}`, instaluje: `Instaluję wersję ${a.wersja}, zaraz wrócę` }[a.stan]; $('b', s).style.width = (a.ile ?? 0) * 100 + '%'; };
fh.na('akt', akt);
$$('.znak').forEach(e => e.setAttribute('d', ZNAK)); $$('[data-i]').forEach(e => e.outerHTML = ik(e.dataset.i));
$('#nowy').onclick = () => nowy(); $('#domek').onclick = () => idz({ co: 'profil' });
(async () => { S = await api('start'); $('#wersja').textContent = 'Wersja ' + S.wersja; akt(S.akt); await odswiez(); rysuj(); skin().catch(() => {}); })().catch(e => dymek(e.message));
