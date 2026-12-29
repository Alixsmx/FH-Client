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
  $('#profile').innerHTML = S.profile.map(p => `<button class="poz" data-id="${p.id}" ${W.co === 'profil' && p.id === W.id ? 'aria-current="page"' : ''}><span>${esc(p.nazwa)}<small>${esc(p.mc)}${p.fabric ? '' : ', Vanilla'}</small></span></button>`).join('');
  $('[data-w=odkrywaj]').toggleAttribute('aria-current', W.co === 'odkrywaj');
}
function idz(z) { Object.assign(W, z); bok(); rysuj(); $('#tresc').scrollTop = 0; }
const rysuj = () => W.co === 'odkrywaj' ? odkrywaj() : widokProfilu();

// Krajobraz z bloków w tle: rysowany raz, inny dla każdego profilu, bez żadnej pętli animacji.
function krajobraz(c, ziarno) {
  const w = c.width = 128, h = c.height = 40, g = c.getContext('2d'); let s = parseInt(ziarno.slice(0, 8), 16) || 1; const los = () => (s = Math.imul(s ^ s >>> 15, 2246822519) + 0x9e3779b9 | 0, (s >>> 0) / 2 ** 32);
  [['#232328', 12, 9], ['#2c2c32', 21, 6], ['#0c0c0e', 31, 4]].forEach(([k, y, r]) => { let x = 0, d = y; g.fillStyle = k; while (x < w) { const n = 2 + Math.floor(los() * 6); d = Math.max(y - r, Math.min(y + r, d + Math.round((los() - .5) * 5))); g.fillRect(x, d, n, h); x += n; } });
}

async function widokProfilu() {
  const p = profil(), t = $('#tresc');
  if (!p) { t.innerHTML = `<div class="tresc pusto" style="padding-top:22vh"><h1>Zacznij od profilu</h1><p>Wybierz wersję gry, a FH Client sam doda mody na FPS-y.</p><button class="guzik glowny" data-a="nowy">${ik('plus')}Nowy profil</button></div>`; return; }
  t.innerHTML = `<section class="gora"><canvas></canvas><p>${esc(p.nazwa)}</p><div class="numer">${esc(p.mc)}</div><div class="rzad"><button class="guzik glowny graj" data-a="graj">${ik('play')}Graj</button><p id="info">${p.fabric ? 'Fabric' : 'Vanilla, bez modów'}, ${(p.ram / 1024).toFixed(1).replace('.0', '').replace('.', ',')} GB RAM</p></div></section>
    <div class="tresc"><div class="karty" role="tablist">${Object.entries(TYPY).filter(([k]) => p.fabric || k === 'resourcepack').map(([k, v]) => `<button role="tab" data-k="${k}" aria-selected="${W.karta === k}">${v[0]}</button>`).join('')}<button role="tab" data-k="ust" aria-selected="${W.karta === 'ust'}">Ustawienia</button></div><div id="karta"></div></div>`;
  krajobraz($('canvas', t), p.id); karta();
  if (p.fabric) { const m = await api('menu', p.mc).catch(() => false), i = $('#info'); if (i && profil() === p) i.textContent += m ? ', menu FH pod prawym Shiftem' : ', bez menu FH w grze'; }
}
async function karta() {
  const p = profil(), k = $('#karta'), nr = ++bieg; if (!p.fabric && !['resourcepack', 'ust'].includes(W.karta)) { W.karta = 'resourcepack'; return widokProfilu(); }
  if (W.karta === 'ust') {
    const max = Math.max(2048, Math.min(32768, Math.floor(S.ram * .75 / 512) * 512));
    k.innerHTML = `<form class="ust"><label>Nazwa<input type="text" name="nazwa" maxlength="40" value="${esc(p.nazwa)}"></label><label><span>Pamięć RAM: <output>${p.ram / 1024}</output> GB</span><input type="range" name="ram" min="1024" max="${max}" step="512" value="${p.ram}"><small>4 GB wystarcza na sam boost FPS. Przy 32 chunkach albo wielu modach daj 6-8 GB. Więcej zwykle nie przyspiesza gry.</small></label><div class="rzad"><button type="button" class="guzik" data-a="folder">${ik('folder-simple')}Folder profilu</button><button type="button" class="guzik" data-a="usun">${ik('trash')}Usuń profil</button></div></form>`;
    const f = $('form', k); f.ram.oninput = () => $('output', k).textContent = f.ram.value / 1024;
    f.onchange = () => praca(null, async () => { await api('zmien', p.id, { nazwa: f.nazwa.value, ram: +f.ram.value }); await odswiez(); }); f.onsubmit = e => e.preventDefault(); return;
  }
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
    <label class="rzad"><input type="checkbox" class="przel" name="fps" checked><span class="rosnie"><b>Paczka FPS</b><br><small class="cichy">Sodium, Lithium i inne mody przyspieszające grę</small></span></label>
    <div class="koniec"><button type="button" class="guzik" data-a="zamknij">Anuluj</button><button class="guzik glowny" disabled>Utwórz</button></div></form>`);
  const f = $('form', o), g = $('.glowny', f); let mc;
  const lista = () => { $('.wersje', f).innerHTML = wersje.filter(v => v.typ === f.typ.value).map(v => `<button type="button" title="${esc(v.id)}" data-mc="${esc(v.id)}" aria-pressed="${v.id === mc}">${esc(v.id)}</button>`).join(''); };
  f.typ.onchange = lista;
  $('.wersje', f).onclick = e => { const b = e.target.closest('[data-mc]'); if (!b) return; mc = b.dataset.mc; $$('.wersje button', f).forEach(x => x.setAttribute('aria-pressed', x === b)); const v = wersje.find(v => v.id === mc); f.fps.disabled = !v.fabric; $('#owersji').textContent = v.fabric ? '' : 'Tej wersji nie obsługuje Fabric, więc profil będzie bez modów.'; g.disabled = false; };
  f.onsubmit = e => { e.preventDefault(); const fabric = wersje.find(v => v.id === mc).fabric; praca(g, async () => { const w = await api('utworz', { nazwa: f.nazwa.value, mc, tryb: f.tryb.value, fabric, fps: f.fps.checked && fabric, ram: Math.min(4096, max) }); o.close(); await odswiez(); idz({ co: 'profil', id: w.profil.id, karta: 'mod' }); if (w.brak.length) dymek('Brak dla tej wersji: ' + w.brak.join(', ')); }); };
  try { wersje ??= await api('wersje'); if (f.isConnected) lista(); } catch (e) { if (f.isConnected) $('.wersje', f).textContent = e.message; }
}

const AKCJE = {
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
      const p = profil(); okno(`<form method="dialog"><h2>Został jeden klik</h2><p>W launcherze Minecrafta jest już wybrany <b>FH Client: ${esc(p.nazwa)}</b>. Zaloguj się kontem Microsoft, jeśli o to poprosi, i kliknij <b>Graj</b>.</p>${w.menu ? '<p class="cichy">W grze menu FH Client otworzysz prawym Shiftem albo z menu pod Escape.</p>' : ''}<div class="koniec"><button class="guzik glowny">Jasne</button></div></form>`); await odswiez();
    } catch (e) { if (e.message !== 'BRAK_LAUNCHERA') throw e; if (await pytanie('Potrzebny jest launcher Minecrafta', 'FH Client loguje Cię przez oficjalny launcher. Zainstaluj go, zaloguj się kontem premium i uruchom go raz.', 'Pobierz launcher')) api('strona'); }
  },
};
document.addEventListener('click', e => {
  const b = e.target.closest('button'); if (!b) return; const d = b.dataset;
  if (d.a) return void praca(b, () => AKCJE[d.a](b));
  if (d.id) idz({ co: 'profil', id: d.id }); else if (d.w) idz({ co: d.w }); else if (d.k) { W.karta = d.k; $$('[data-k]').forEach(x => x.setAttribute('aria-selected', x === b)); karta(); } else if (d.t) { Q.typ = d.t; odkrywaj(); }
});
document.addEventListener('change', e => { const m = e.target.closest('.mod'); if (m) praca(e.target, async () => { try { await api('przelacz', W.id, W.karta, m.dataset.plik, e.target.checked); m.classList.toggle('wyl', !e.target.checked); } catch (x) { e.target.checked = !e.target.checked; throw x; } }); });
document.addEventListener('dragover', e => { e.preventDefault(); if (e.dataTransfer.types.includes('Files')) document.body.classList.add('ciagnie'); });
document.addEventListener('dragleave', e => { if (!e.relatedTarget) document.body.classList.remove('ciagnie'); });
document.addEventListener('drop', e => { e.preventDefault(); document.body.classList.remove('ciagnie'); const l = [...e.dataTransfer.files].map(fh.sciezka); if (!l.length || !profil()) return; const zip = (W.co === 'odkrywaj' ? Q.typ : W.karta) === 'shader' ? 'shader' : 'resourcepack'; praca(null, async () => { const n = await api('wrzuc', W.id, l, zip); dymek(n ? `Dodane pliki: ${n}` : 'Przyjmuję tylko pliki .jar i .zip'); if (W.co === 'profil') { if (n) W.karta = /\.jar$/i.test(l[0]) ? 'mod' : zip; rysuj(); } }); });

fh.na('postep', p => { const e = $('#postep'); e.hidden = !p; if (p) { $('span', e).textContent = p.tekst; $('b', e).style.width = p.ile * 100 + '%'; } });
fh.na('blad', dymek);
const akt = a => { const s = $('#start'); if (a.stan === 'gotowy') { s.classList.add('koniec'); setTimeout(() => s.hidden = true, 260); return; } $('p', s).textContent = { sprawdzam: 'Sprawdzam aktualizacje', pobieram: `Pobieram wersję ${a.wersja}`, instaluje: `Instaluję wersję ${a.wersja}, zaraz wrócę` }[a.stan]; $('b', s).style.width = (a.ile ?? 0) * 100 + '%'; };
fh.na('akt', akt);
$$('.znak').forEach(e => e.setAttribute('d', ZNAK)); $$('[data-i]').forEach(e => e.outerHTML = ik(e.dataset.i));
$('#nowy').onclick = () => nowy(); $('#domek').onclick = () => idz({ co: 'profil' });
(async () => { S = await api('start'); $('#wersja').textContent = 'Wersja ' + S.wersja; akt(S.akt); await odswiez(); rysuj(); })().catch(e => dymek(e.message));
