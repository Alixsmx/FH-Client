const $ = (s, e = document) => e.querySelector(s), $$ = (s, e = document) => [...e.querySelectorAll(s)];
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
const ik = n => `<span class="ik" aria-hidden="true">${IKONY[n]}</span>`;
const TYPY = { mod: 'Mody', resourcepack: 'Paczki zasobów', shader: 'Shadery' };
const liczba = n => new Intl.NumberFormat('pl', { notation: 'compact' }).format(n), gb = r => String(r / 1024).replace('.', ',');
const obraz = u => /^https:\/\/cdn\.modrinth\.com\//.test(u ?? '') ? `<img class="ob" src="${esc(u)}" alt="" loading="lazy">` : `<span class="ob">${ik('puzzle-piece')}</span>`;
const ust = (k, d) => { try { return localStorage.getItem(k) ?? d; } catch { return d; } }, zapamietaj = (k, v) => { try { v ? localStorage.setItem(k, v) : localStorage.removeItem(k); } catch {} };
let S = { profile: [], ram: 8192 }, W = { co: 'graj', id: null, typ: 'mod', skad: 'moje' }, Q = { co: '', sort: 'downloads', kategoria: '', od: 0 }, wersje, bieg = 0, gracz = null, ktore = '';

async function api(co, ...a) { const w = await fh.api(co, ...a); if (w.blad) throw new Error(w.blad); return w.ok; }
let zegar; function dymek(t) { const d = $('#dymek'); d.textContent = t; d.hidden = false; clearTimeout(zegar); zegar = setTimeout(() => d.hidden = true, 5000); }
// Blokuje przycisk na czas pracy i pokazuje błąd zwykłym zdaniem.
async function praca(b, f) { if (b?.disabled) return; if (b) b.disabled = true; try { return await f(); } catch (e) { dymek(e.message); } finally { if (b) b.disabled = false; $('#postep').hidden = true; } }
const profil = () => S.profile.find(p => p.id === W.id);
const odswiez = async () => { S.profile = (await api('profile')).sort((a, b) => b.grany - a.grany || b.utworzony - a.utworzony); if (!profil()) W.id = S.profile[0]?.id ?? null; };
const PUSTY = { id: '1a2b3c4d5e6f' };
function idz(z) { Object.assign(W, z); rysuj(); $('#tresc').scrollTop = 0; $('#swiat').style.transform = ''; }
function rysuj() {
  document.body.dataset.widok = W.co; document.body.classList.toggle('pusto-w', !profil()); bieg++; const p = profil(); document.documentElement.style.setProperty('--akcent', SCENY[scena(p ?? PUSTY)].a); swiat.pokaz($('#swiat'), p ?? PUSTY);
  $$('header nav button').forEach(b => b.toggleAttribute('aria-current', b.dataset.w === W.co));
  if (!p && W.co !== 'mody') return brakProfilu(); return { graj, mody, hud, zrzuty, ust: ustawienia }[W.co]();
}
function brakProfilu() { document.body.dataset.widok = 'graj'; $('#tresc').innerHTML = `<section class="hero"><canvas id="ludzik"></canvas><div class="cien"></div><div class="lewo"><h1 style="font-size:72px;max-width:560px">Wybierz wersję i graj</h1><p class="info" style="margin:14px 0 26px;max-width:430px;font-size:16px">FH Client sam dobierze mody na FPS-y do Twojej wersji Minecrafta.</p><button class="graj" data-a="nowy">${ik('plus')}Nowy profil</button></div></section>`; zmiejsc(); postac($('#ludzik'), gracz, ust('poza', 'luz')); }
// Postać stoi na bloku narysowanym w tle, więc bierze te same wymiary.
const zmiejsc = () => { swiat.rozmiar(); const s = $('#swiat'), h = $('.hero'); if (h) for (const k of ['--grunt', '--postac']) h.style.setProperty(k, s.style.getPropertyValue(k)); };
addEventListener('resize', zmiejsc);

// Świat przewija się razem ze stroną.
$('#tresc').addEventListener('scroll', e => { const y = e.target.scrollTop; $('#swiat').style.transform = W.co === 'graj' ? `translateY(${-y}px)` : ''; $('header').classList.toggle('pelny', y > 60); }, { passive: true });

// ── Graj ──
async function graj() {
  const p = profil(), nr = bieg, t = $('#tresc');
  t.innerHTML = `<section class="hero"><div class="cien"></div><canvas id="ludzik" title="Przeciągnij, żeby obrócić"></canvas><div class="lewo"><p class="nazwa">${esc(p.nazwa)}</p><div class="numer">${esc(p.mc)}</div><div class="rzad"><button class="graj" data-a="graj">${ik('play')}Graj</button><p class="info" id="info">${p.fabric ? 'Fabric' : 'Vanilla, bez modów'}, ${gb(p.ram)} GB RAM</p></div></div>
    <div class="wyglad" role="group" aria-label="Poza">${Object.entries(POZY).map(([k, v]) => `<button data-poza="${k}" aria-pressed="${k === ust('poza', 'luz')}">${v.n}</button>`).join('')}</div><div class="tla" role="group" aria-label="Świat">${Object.entries(SCENY).map(([k, v]) => `<button class="k" data-s="${k}" style="--k:${v.a}" title="${v.n}" aria-label="Świat: ${v.n}" aria-pressed="${k === scena(p)}"></button>`).join('')}</div></section>
    <div class="pod"><div class="profile">${S.profile.map(q => `<button class="profil" data-id="${q.id}" ${q.id === p.id ? 'aria-current="true"' : ''}><canvas></canvas><span>${esc(q.nazwa)}<b>${esc(q.mc)}</b></span></button>`).join('')}<button class="profil dodaj" data-a="nowy">${ik('plus')}Nowy profil</button></div>
    <div class="pary"><section class="panel"><div class="rzad"><h2 id="ilemod">Mody</h2><button class="guzik" data-w="mody">Zarządzaj</button><button class="guzik" data-a="dodaj">${ik('plus')}Dodaj</button></div><div class="ikony"></div></section><section class="panel" id="nowe"></section></div></div>`;
  zmiejsc(); postac($('#ludzik'), gracz, ust('poza', 'luz')); $$('.profil[data-id] canvas').forEach((c, i) => swiat.mini(c, S.profile[i]));
  const [l, menu, n] = await Promise.all([api('zawartosc', p.id).catch(() => []), p.fabric && api('menu', p.mc).catch(() => false), api('nowosci').catch(() => ({ lista: [] }))]); if (nr !== bieg) return;
  const m = l.filter(x => x.typ === 'mod'); $('#ilemod').textContent = m.length ? `${m.filter(x => x.wlaczony).length} modów włączonych` : 'Bez modów'; $('.ikony').innerHTML = m.map(x => obraz(x.ikona).replace('alt=""', `alt="${esc(x.tytul)}" title="${esc(x.tytul)}"`)).join('') || '<p class="cichy">Dodaj mody z Modrintha jednym kliknięciem.</p>';
  if (p.fabric) $('#info').textContent += menu ? '. Menu FH w grze: prawy Shift' : '. Na tej wersji menu FH w grze nie działa'; $('#nowe').innerHTML = `<h2>Nowości w ${esc(n.wersja ?? S.wersja)}</h2><ul class="nowosci">${n.lista.slice(0, 6).map(x => `<li>${esc(x)}</li>`).join('')}</ul>`;
}

// ── Mody, paczki, shadery ──
function mody() {
  const p = profil(), moje = W.skad === 'moje' && p; if (p && !p.fabric && W.typ !== 'resourcepack') W.typ = 'resourcepack';
  $('#tresc').innerHTML = `<div class="strona"><h1>${moje ? TYPY[W.typ] : 'Znajdź na Modrinth'}</h1><p class="cichy">${p ? `Profil ${esc(p.nazwa)}, Minecraft ${esc(p.mc)}` : 'Najpierw utwórz profil, żeby instalować'}</p>
    <div class="rzad narz"><div class="wybierak" role="tablist"><button role="tab" data-skad="moje" aria-selected="${!!moje}">Zainstalowane</button><button role="tab" data-skad="nowe" aria-selected="${!moje}">Odkrywaj</button></div><div class="wybierak" role="tablist">${Object.entries(TYPY).filter(([k]) => !p || p.fabric || k === 'resourcepack').map(([k, v]) => `<button role="tab" data-t="${k}" aria-selected="${W.typ === k}">${v}</button>`).join('')}</div><span class="rosnie"></span>${moje ? `<button class="guzik" data-a="plik">${ik('upload-simple')}Dodaj z pliku</button><button class="guzik" data-a="aktual">${ik('arrows-clockwise')}Aktualizuj</button>` : ''}</div><div id="karta"></div></div>`;
  return moje ? karta() : odkrywaj();
}
async function karta() {
  const p = profil(), k = $('#karta'), nr = ++bieg, l = (await api('zawartosc', p.id).catch(e => (dymek(e.message), []))).filter(x => x.typ === W.typ); if (nr !== bieg || !k?.isConnected) return;
  k.innerHTML = `<div class="lista">${l.map(x => `<div class="mod ${x.wlaczony ? '' : 'wyl'}" data-plik="${esc(x.plik)}">${obraz(x.ikona)}<span class="opis"><b>${esc(x.tytul)}</b><small>${esc(x.numer)}</small></span>${W.typ === 'mod' ? `<input type="checkbox" class="przel" aria-label="Włącz ${esc(x.tytul)}" ${x.wlaczony ? 'checked' : ''}>` : '<i></i>'}<button class="ikonka" data-a="wyrzuc" title="Usuń" aria-label="Usuń ${esc(x.tytul)}">${ik('trash')}</button></div>`).join('') || `<div class="pusto"><p>Nic tu jeszcze nie ma. Przeciągnij plik na okno albo wybierz coś z Modrintha.</p><button class="guzik glowny" data-skad="nowe">Odkrywaj</button></div>`}</div>`;
}
function odkrywaj() {
  $('#karta').innerHTML = `<form class="rzad" id="szukaj" style="margin-bottom:16px"><input class="rosnie" type="search" name="co" placeholder="Szukaj po nazwie" aria-label="Szukaj" value="${esc(Q.co)}">${W.typ === 'mod' ? `<select name="kategoria" aria-label="Kategoria">${[['', 'Wszystkie'], ['optimization', 'Optymalizacja'], ['utility', 'Przydatne'], ['decoration', 'Wygląd'], ['adventure', 'Przygoda'], ['equipment', 'Ekwipunek'], ['worldgen', 'Świat'], ['library', 'Biblioteki']].map(([v, n]) => `<option value="${v}" ${v === Q.kategoria ? 'selected' : ''}>${n}</option>`).join('')}</select>` : ''}<select name="sort" aria-label="Kolejność">${[['downloads', 'Najpopularniejsze'], ['relevance', 'Najtrafniejsze'], ['updated', 'Ostatnio zmienione'], ['newest', 'Najnowsze']].map(([v, n]) => `<option value="${v}" ${v === Q.sort ? 'selected' : ''}>${n}</option>`).join('')}</select></form><div class="siatka"></div><div class="pusto" id="dalej"></div>`;
  const f = $('#szukaj'); let z; f.onsubmit = e => e.preventDefault(); f.oninput = () => { clearTimeout(z); z = setTimeout(() => { Q.co = f.co.value; Q.sort = f.sort.value; Q.kategoria = f.kategoria?.value ?? ''; Q.od = 0; wyniki(); }, 300); }; Q.od = 0; wyniki();
}
async function wyniki() {
  const nr = ++bieg, p = profil(), s = $('.siatka'), d = $('#dalej'); d.textContent = 'Szukam';
  try {
    const [w, l] = await Promise.all([api('szukaj', { ...Q, typ: W.typ, kategoria: W.typ === 'mod' ? Q.kategoria : '', mc: p?.mc }), p ? api('zawartosc', p.id) : []]); if (nr !== bieg || !s.isConnected) return; const sa = new Set(l.map(x => x.projekt));
    const h = w.hits.map(m => `<article class="kafel" data-projekt="${esc(m.project_id)}">${obraz(m.icon_url)}<div class="opis"><b>${esc(m.title)}</b><p>${esc(m.description)}</p></div><div class="dol"><span>${liczba(m.downloads)} pobrań</span>${sa.has(m.project_id) ? `<button class="guzik" disabled>${ik('check')}Dodane</button>` : `<button class="guzik" data-a="instaluj" ${p ? '' : 'disabled'}>${ik('download-simple')}Dodaj</button>`}</div></article>`).join('');
    if (Q.od) s.insertAdjacentHTML('beforeend', h); else s.innerHTML = h;
    d.innerHTML = !w.total_hits ? 'Nic nie znalazłem dla tej wersji gry.' : Q.od + 24 < w.total_hits ? '<button class="guzik" data-a="wiecej">Pokaż więcej</button>' : '';
  } catch (e) { if (nr === bieg) d.innerHTML = `${esc(e.message)}<button class="guzik" data-a="ponow">Spróbuj ponownie</button>`; }
}

// ── HUD: przeciąganie elementów na podglądzie ekranu gry. Położenie to ułamek wolnego miejsca, tak samo liczy je gra ──
const KOLORY = ['#ffffff', '#ff5a36', '#ffc72e', '#6ff0b0', '#5cb0ff', '#a98bff', '#ff7fc0', '#ff5050'], DOMYSLNE = () => Object.fromEntries(HUD.map(h => [h[0], { wl: h[4], x: h[5], y: h[6], s: 1, kolor: -1, bezTla: false }]));
const UKLADY = {
  pvp: ['PvP', { fps: [.005, .01], ping: [.005, .065], cps: [.005, .12], klawisze: [.005, .98], zbroja: [.995, .98], efekty: [.995, .5], combo: [.5, .62], zasieg: [.5, .68], cios: [.5, .56], zapasy: [.16, .98] }],
  czysty: ['Czysty', { fps: [.995, .01], ping: [.995, .065], zbroja: [.995, .98] }],
  przygoda: ['Przygoda', { fps: [.005, .01], ping: [.005, .065], xyz: [.005, .12], biom: [.005, .175], kompas: [.5, .01], zegar: [.995, .01], dzien: [.995, .065], swiatlo: [.995, .12], miejsce: [.995, .175], efekty: [.995, .5], zbroja: [.995, .98], zapasy: [.005, .98] }],
};
let H = null, wybrany = null, zapisHud;
const zapiszHud = () => { clearTimeout(zapisHud); const id = W.id, h = structuredClone(H.u); zapisHud = setTimeout(() => api('hudZapisz', id, h).catch(e => dymek(e.message)), 250); };
async function hud() {
  const p = profil(), nr = bieg, t = $('#tresc'), [d, z, menu] = await Promise.all([api('hud', p.id), api('zrzuty', p.id).catch(() => []), p.fabric && api('menu', p.mc).catch(() => false)]); if (nr !== bieg) return;
  const u = DOMYSLNE(); for (const k in d.hud) if (u[k]) Object.assign(u[k], d.hud[k]); H = { u, m: d.wielkosc / 100, tlo: d.tlo, gs: d.gui || 4 }; wybrany = null;
  t.innerHTML = `<div class="strona"><h1>Twój HUD</h1><p class="cichy">${menu ? 'Przeciągnij każdy element tam, gdzie ma być. Zmiany od razu widać też w grze.' : `Na Minecrafcie ${esc(p.mc)} menu FH nie działa, więc ten układ zobaczysz dopiero na 1.21 - 1.21.11.`}</p><div class="rzad narz"><span style="font-weight:600">Gotowe układy</span>${Object.entries(UKLADY).map(([k, v]) => `<button class="guzik" data-uklad="${k}">${v[0]}</button>`).join('')}<button class="guzik" data-uklad="">${ik('arrow-counter-clockwise')}Domyślny</button><span class="rosnie"></span>${S.profile.length > 1 ? `<button class="guzik" data-a="hudWszedzie">${ik('copy')}Użyj we wszystkich profilach</button>` : ''}</div>
    <div class="hud"><div><div class="ekran">${z[0] ? `<img src="${z[0].obraz}" alt="">` : '<canvas></canvas>'}<div class="gra"></div></div><div class="inspektor"></div></div><div class="elementy">${[[false, 'Informacje'], [true, 'PvP']].map(([k, n]) => `<h3>${n}</h3>${HUD.filter(h => h[3] === k).map(h => `<label>${ik(h[1])}<span>${h[2]}</span><input type="checkbox" class="przel" data-el="${h[0]}"></label>`).join('')}`).join('')}</div></div></div>`;
  const e = $('.ekran'), c = $('canvas', e); if (c) swiat.mini(c, p, 320, 180); new ResizeObserver(() => { if (e.isConnected) skaluj(); }).observe(e); skaluj(); elementy(); e.onpointerdown = chwyc;
  e.onwheel = x => { const n = x.target.closest('.el'); if (n) { x.preventDefault(); wybrany = n.dataset.el; const q = H.u[wybrany]; q.s = Math.round(Math.max(.5, Math.min(3, q.s + (x.deltaY < 0 ? .1 : -.1))) * 10) / 10; elementy(); zapiszHud(); } }; e.oncontextmenu = x => { const n = x.target.closest('.el'); if (n) { x.preventDefault(); H.u[n.dataset.el].wl = false; wybrany = null; elementy(); zapiszHud(); } };
}
function skaluj() { const e = $('.ekran'), g = $('.gra', e); H.w = 1920 / H.gs; H.h = 1080 / H.gs; H.k = e.clientWidth / H.w; g.style.cssText = `width:${H.w}px;height:${H.h}px;transform:scale(${H.k})`; }
const tresc = h => {
  const b = (x, y, w, z, t) => `<b style="left:${x}px;top:${y}px;width:${w}px;height:${z}px">${t}</b>`, r = (i, k, t) => `<span style="--b:${k}">${ik(i)}${t}</span>`;
  return { klawisze: () => ['klaw', b(21, 0, 20, 20, 'W') + b(0, 21, 20, 20, 'A') + b(21, 21, 20, 20, 'S') + b(42, 21, 20, 20, 'D') + b(0, 42, 30, 20, 'LMB') + b(31, 42, 31, 20, 'RMB') + b(0, 63, 62, 11, '<u style="width:22px;height:1px;background:currentColor"></u>')], kompas: () => ['komp', '<span>NW</span><span>·</span><b>N</b><span>·</span><span>NE</span>'], postac: () => ['ludz', ik('person')], zbroja: () => ['przed', ['94%', '88%', '91%', '76%'].map(t => r('shield', '#7fe3e0', t)).join('') + r('sword', '#7fe3e0', '100%')], zapasy: () => ['przed', r('sparkle', '#ffd75e', '2') + r('package', '#ffb02e', '14') + r('cube', '#3fbf9b', '16')] }[h[0]]?.() ?? ['', h[7].split('\n').map(l => { const [a, j] = l.split('\t'); return esc(a) + (j ? `<i>${esc(j)}</i>` : ''); }).join('\n')];
};
function elementy() {
  const g = $('.gra'); if (!g) return; const f = document.activeElement?.dataset?.el;
  g.innerHTML = '<div class="krzyz"></div><div class="pasek"></div>' + HUD.filter(h => H.u[h[0]].wl).map(h => { const q = H.u[h[0]], [k, t] = tresc(h); return `<div class="el ${k} ${h[0] === wybrany ? 'wybrany' : ''}" data-el="${h[0]}" tabindex="0" role="button" aria-label="${h[2]}" style="--t:${q.bezTla ? 0 : H.tlo / 100};--c:${q.kolor < 0 ? '#fff' : KOLORY[q.kolor]};transform:scale(${q.s * H.m})">${t}</div>`; }).join('');
  $$('.el', g).forEach(ustaw); $$('.elementy [data-el]').forEach(i => i.checked = H.u[i.dataset.el].wl); if (f) $(`.el[data-el="${f}"]`, g)?.focus({ preventScroll: true }); inspektor();
}
const wymiar = n => { const s = H.u[n.dataset.el].s * H.m; return [n.offsetWidth * s, n.offsetHeight * s]; };
function ustaw(n) { const q = H.u[n.dataset.el], [w, h] = wymiar(n); n.style.left = q.x * Math.max(0, H.w - w) + 'px'; n.style.top = q.y * Math.max(0, H.h - h) + 'px'; }
function przesun(n, x, y, lep) {
  const g = $('.gra'), q = H.u[n.dataset.el], [w, h] = wymiar(n); $$('.linia', g).forEach(l => l.remove());
  if (lep) {
    const obce = [[0, 0, H.w, H.h, 1], ...$$('.el', g).filter(o => o !== n).map(o => { const [a, b] = wymiar(o), l = parseFloat(o.style.left), t = parseFloat(o.style.top); return [l, t, l + a, t + b, 0]; })];
    const szukaj = (v, d, a, b) => { let naj = 5, w = v, linia = null; for (const o of obce) { const m = o[4] ? 3 : 2; for (const [k, p] of [[o[a], 0], [o[b], d], [(o[a] + o[b]) / 2, d / 2], [o[b], o[4] ? d + m : -m], [o[a], o[4] ? -m : d + m]]) if (Math.abs(k - p - v) < naj) { naj = Math.abs(k - p - v); w = k - p; linia = k; } } return [w, linia]; };
    const [nx, lx] = szukaj(x, w, 0, 2), [ny, ly] = szukaj(y, h, 1, 3); x = nx; y = ny; const linia = (k, s) => { const l = document.createElement('div'); l.className = 'linia ' + k; l.style.cssText = s; g.append(l); }; if (lx !== null) linia('v', `left:${Math.min(H.w - 1, lx)}px`); if (ly !== null) linia('h', `top:${Math.min(H.h - 1, ly)}px`);
  }
  const u = (v, m) => m <= 0 ? 0 : Math.max(0, Math.min(1, v / m)); q.x = u(x, H.w - w); q.y = u(y, H.h - h); ustaw(n);
}
function chwyc(e) {
  if (e.button) return; const n = e.target.closest('.el'); wybrany = n?.dataset.el ?? null; $$('.el').forEach(x => x.classList.toggle('wybrany', x === n)); inspektor(); if (!n) return; e.preventDefault(); n.focus({ preventScroll: true }); n.setPointerCapture(e.pointerId);
  const x0 = e.clientX / H.k - parseFloat(n.style.left), y0 = e.clientY / H.k - parseFloat(n.style.top); n.onpointermove = m => przesun(n, m.clientX / H.k - x0, m.clientY / H.k - y0, !m.altKey); n.onpointerup = n.onpointercancel = () => { n.onpointermove = null; $$('.linia').forEach(l => l.remove()); zapiszHud(); };
}
function inspektor() {
  const i = $('.inspektor'), q = H.u[wybrany], h = HUD.find(h => h[0] === wybrany); if (!q?.wl) { i.innerHTML = '<p class="cichy">Kliknij element, żeby zmienić jego wielkość, kolor i tło. Kółko myszy też zmienia wielkość, a prawy przycisk chowa element.</p>'; return; }
  i.innerHTML = `<h3 class="rosnie">${ik(h[1])}${h[2]}</h3><label>Wielkość<input type="range" min="5" max="30" value="${Math.round(q.s * 10)}" style="--p:${(q.s - .5) / .025}%"><output>${Math.round(q.s * 100)}%</output></label><div class="kolory" role="group" aria-label="Kolor">${KOLORY.map((k, n) => `<button data-kolor="${n}" style="--k:${k}" aria-label="Kolor ${n + 1}" aria-pressed="${q.kolor === n}"></button>`).join('')}</div><label>Tło<input type="checkbox" class="przel" ${q.bezTla ? '' : 'checked'}></label><button class="ikonka" data-a="hudSrodek" title="Na środek w poziomie" aria-label="Na środek w poziomie">${ik('align-center-horizontal')}</button><button class="ikonka" data-a="hudSchowaj" title="Schowaj" aria-label="Schowaj">${ik('eye-slash')}</button>`;
  const r = $('[type=range]', i); r.oninput = () => { q.s = r.value / 10; r.style.setProperty('--p', (q.s - .5) / .025 + '%'); $('output', i).textContent = Math.round(q.s * 100) + '%'; const n = $(`.el[data-el="${wybrany}"]`); n.style.transform = `scale(${q.s * H.m})`; ustaw(n); zapiszHud(); }; $('.przel', i).onchange = e => { q.bezTla = !e.target.checked; elementy(); zapiszHud(); };
}
document.addEventListener('keydown', e => { const n = e.target.closest?.('.el'); if (!n) return; const d = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }[e.key]; if (d) { e.preventDefault(); wybrany = n.dataset.el; przesun(n, parseFloat(n.style.left) + d[0], parseFloat(n.style.top) + d[1]); zapiszHud(); } else if (e.key === 'Delete') { H.u[n.dataset.el].wl = false; wybrany = null; elementy(); zapiszHud(); } });

// ── Zrzuty i ustawienia ──
async function zrzuty() { const nr = bieg, l = await api('zrzuty', W.id); if (nr !== bieg) return; $('#tresc').innerHTML = `<div class="strona"><h1>Zrzuty ekranu</h1><p class="cichy">Profil ${esc(profil().nazwa)}</p>${l.length ? `<div class="zrzuty">${l.map(x => `<button data-z="${esc(x.nazwa)}" title="Otwórz"><img src="${x.obraz}" alt="${esc(x.nazwa)}"></button>`).join('')}</div>` : `<div class="pusto">${ik('camera')}<p>Zrób zrzut w grze klawiszem F2, a pojawi się tutaj.</p></div>`}</div>`; }
function ustawienia() {
  const p = profil(), max = Math.max(2048, Math.min(32768, Math.floor(S.ram * .75 / 512) * 512)), pr = v => (v - 1024) / (max - 1024) * 100 + '%';
  $('#tresc').innerHTML = `<div class="strona"><h1>Ustawienia profilu</h1><p class="cichy">Minecraft ${esc(p.mc)}, FH Client ${esc(S.wersja)}</p><form class="ust"><label>Nazwa<input type="text" name="nazwa" maxlength="40" value="${esc(p.nazwa)}"></label><label><span>Pamięć RAM: <output>${gb(p.ram)}</output> GB</span><input type="range" name="ram" min="1024" max="${max}" step="512" value="${p.ram}" style="--p:${pr(p.ram)}"><small>4 GB wystarcza na sam boost FPS. Przy 32 chunkach albo wielu modach daj 6-8 GB. Więcej zwykle nie przyspiesza gry.</small></label><div class="rzad"><button type="button" class="guzik" data-a="folder">${ik('folder-simple')}Folder profilu</button><button type="button" class="guzik" data-a="duplikuj">${ik('copy')}Zrób kopię</button><button type="button" class="guzik" data-a="usun">${ik('trash')}Usuń profil</button></div></form></div>`;
  const f = $('form.ust'); f.ram.oninput = () => { $('output', f).textContent = gb(f.ram.value); f.ram.style.setProperty('--p', pr(f.ram.value)); }; f.onchange = () => praca(null, async () => { await api('zmien', p.id, { nazwa: f.nazwa.value, ram: +f.ram.value }); await odswiez(); }); f.onsubmit = e => e.preventDefault();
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
  f.onsubmit = e => { e.preventDefault(); const fabric = wersje.find(v => v.id === mc).fabric; praca(g, async () => { const w = await api('utworz', { nazwa: f.nazwa.value, mc, tryb: f.tryb.value, fabric, fps: f.fps.checked && fabric, ram: Math.min(4096, max) }); o.close(); await odswiez(); idz({ co: 'graj', id: w.profil.id }); if (w.brak.length) dymek(`Na ${mc} nie ma: ${w.brak.join(', ')}. Reszta modów dodana.`); }); };
  try { wersje ??= await api('wersje'); if (f.isConnected) lista(); } catch (e) { if (f.isConnected) $('.wersje', f).textContent = e.message; }
}

// ── Postać ze skinem: sama bierze konto z launchera Minecrafta, a po zalogowaniu na inne podmienia skin ──
const wizytowka = () => { $('#gracz span').textContent = gracz?.nazwa ?? 'Ustaw skin'; postac.glowa($('#gracz canvas'), gracz); };
async function skin(sila) {
  const nick = ust('nick', ''), k = nick || (await api('konto'))?.id || ''; if (k === ktore && !sila) return; gracz = await api('skin', nick || null); ktore = k; wizytowka();
  const c = $('#ludzik'); if (c) postac(c, gracz, ust('poza', 'luz'), true);
}
window.addEventListener('focus', () => skin().catch(() => {}));

const AKCJE = {
  nowy, zamknij: () => $('#okno').close(), wiecej: () => { Q.od += 24; wyniki(); }, ponow: () => wyniki(), folder: () => api('folder', W.id),
  dodaj: () => { Q.co = ''; idz({ co: 'mody', typ: 'mod', skad: 'nowe' }); },
  nick: () => { const o = okno(`<form><h2>Twój skin</h2><p class="cichy">Postać sama bierze skin konta zalogowanego w launcherze Minecrafta. Możesz też wpisać inny nick.</p><label class="pole">Nick<input type="text" name="nick" maxlength="16" spellcheck="false" value="${esc(ust('nick', ''))}" placeholder="puste = konto z launchera"></label><div class="koniec"><button type="button" class="guzik" data-a="zamknij">Anuluj</button><button class="guzik glowny">Zapisz</button></div></form>`), f = $('form', o); f.onsubmit = e => { e.preventDefault(); praca($('.glowny', f), async () => { const n = f.nick.value.trim(); if (n) await api('skin', n); zapamietaj('nick', n); await skin(true); o.close(); if (!gracz) dymek('Zaloguj się w launcherze Minecrafta albo wpisz nick'); }); }; },
  plik: async () => { if (await api('wybierz', W.id, W.typ)) karta(); },
  aktual: async () => { const n = await api('aktualizuj', W.id); dymek(n ? `Zaktualizowane: ${n}` : 'Wszystko jest aktualne'); if (W.co === 'mody') karta(); },
  wyrzuc: async b => { await api('wyrzuc', W.id, W.typ, b.closest('.mod').dataset.plik); karta(); },
  duplikuj: async () => { const k = await api('duplikuj', W.id); await odswiez(); idz({ co: 'graj', id: k.id }); },
  usun: async () => { const p = profil(); if (await pytanie(`Usunąć „${p.nazwa}”?`, 'Znikną też światy, mody i zrzuty z tego profilu. Nie da się tego cofnąć.', 'Usuń profil')) { await api('usun', p.id); await odswiez(); idz({ co: 'graj' }); } },
  instaluj: async b => { const k = b.closest('.kafel'), t = W.typ; b.innerHTML = 'Pobieram'; try { await api('instaluj', W.id, k.dataset.projekt, t); b.outerHTML = `<button class="guzik" disabled>${ik('check')}Dodane</button>`; } catch (e) { b.innerHTML = ik('download-simple') + 'Dodaj'; throw e; } },
  hudSchowaj: () => { H.u[wybrany].wl = false; wybrany = null; elementy(); zapiszHud(); }, hudSrodek: () => { H.u[wybrany].x = .5; elementy(); zapiszHud(); },
  hudWszedzie: async () => { await Promise.all(S.profile.map(p => api('hudZapisz', p.id, H.u))); dymek('Ten układ jest teraz we wszystkich profilach'); },
  graj: async () => {
    try {
      let w = await api('graj', W.id);
      if (w.otwarty) { if (!await pytanie('Launcher Minecrafta jest otwarty', 'Muszę go uruchomić ponownie, żeby zobaczył Twój profil. Jeśli grasz, najpierw wyjdź z gry.', 'Uruchom ponownie')) return; w = await api('graj', W.id, true); }
      const p = profil(); okno(`<form method="dialog"><h2>Został jeden klik</h2><p>W launcherze Minecrafta jest już wybrany <b>FH Client: ${esc(p.nazwa)}</b>. Zaloguj się kontem Microsoft, jeśli o to poprosi, i kliknij <b>Graj</b>.</p>${w.uwagi?.length ? `<p class="cichy">${esc(w.uwagi.join('. '))}.</p>` : ''}${w.menu ? '<p class="cichy">W grze: prawy Shift otwiera menu FH Client, a H układanie HUD-u.</p>' : ''}<div class="koniec"><button class="guzik glowny">Jasne</button></div></form>`); await odswiez();
    } catch (e) { if (e.message !== 'BRAK_LAUNCHERA') throw e; if (await pytanie('Potrzebny jest launcher Minecrafta', 'FH Client loguje Cię przez oficjalny launcher. Zainstaluj go, zaloguj się kontem premium i uruchom go raz.', 'Pobierz launcher')) api('strona'); }
  },
};
document.addEventListener('click', e => {
  const b = e.target.closest('button'); if (!b) return; const d = b.dataset;
  if (d.a) return void praca(b, () => AKCJE[d.a](b));
  if (d.id) { if (d.id !== W.id) { const x = $('.profile').scrollLeft; W.id = d.id; rysuj(); $('.profile').scrollLeft = x; } } else if (d.w) idz({ co: d.w }); else if (d.skad) idz({ skad: d.skad }); else if (d.t) idz({ typ: d.t }); else if (d.z) api('zrzut', W.id, d.z);
  else if (d.poza) { zapamietaj('poza', d.poza); $$('[data-poza]').forEach(x => x.setAttribute('aria-pressed', x === b)); postac($('#ludzik'), gracz, d.poza); }
  else if (d.s) praca(null, async () => { await api('zmien', W.id, { scena: d.s }); await odswiez(); const p = profil(); document.documentElement.style.setProperty('--akcent', SCENY[d.s].a); swiat.pokaz($('#swiat'), p); swiat.mini($('.profil[aria-current] canvas'), p); $$('[data-s]').forEach(x => x.setAttribute('aria-pressed', x === b)); });
  else if ('uklad' in d) { const u = UKLADY[d.uklad]?.[1]; H.u = DOMYSLNE(); if (u) for (const k in H.u) { H.u[k].wl = k in u; if (u[k]) [H.u[k].x, H.u[k].y] = u[k]; } wybrany = null; elementy(); zapiszHud(); }
  else if (d.kolor) { const q = H.u[wybrany]; q.kolor = q.kolor === +d.kolor ? -1 : +d.kolor; elementy(); zapiszHud(); }
});
document.addEventListener('change', e => {
  const el = e.target.dataset.el; if (el) { H.u[el].wl = e.target.checked; wybrany = e.target.checked ? el : null; elementy(); return zapiszHud(); }
  const m = e.target.closest('.mod'); if (m) praca(e.target, async () => { try { await api('przelacz', W.id, W.typ, m.dataset.plik, e.target.checked); m.classList.toggle('wyl', !e.target.checked); } catch (x) { e.target.checked = !e.target.checked; throw x; } });
});
document.addEventListener('dragover', e => { e.preventDefault(); if (e.dataTransfer.types.includes('Files')) document.body.classList.add('ciagnie'); });
document.addEventListener('dragleave', e => { if (!e.relatedTarget) document.body.classList.remove('ciagnie'); });
document.addEventListener('drop', e => { e.preventDefault(); document.body.classList.remove('ciagnie'); const l = [...e.dataTransfer.files].map(fh.sciezka); if (!l.length || !profil()) return; const zip = W.typ === 'shader' ? 'shader' : 'resourcepack'; praca(null, async () => { const n = await api('wrzuc', W.id, l, zip); dymek(n ? `Dodane pliki: ${n}` : 'Przyjmuję tylko pliki .jar i .zip'); if (n) idz({ co: 'mody', skad: 'moje', typ: /\.jar$/i.test(l[0]) ? 'mod' : zip }); }); });

fh.na('postep', p => { const e = $('#postep'); e.hidden = !p; if (p) { $('span', e).textContent = p.tekst; $('b', e).style.width = p.ile * 100 + '%'; } });
fh.na('blad', dymek);
const akt = a => { const s = $('#start'); if (a.stan === 'gotowy') { s.classList.add('koniec'); setTimeout(() => s.hidden = true, 260); return; } $('p', s).textContent = { sprawdzam: 'Sprawdzam aktualizacje', pobieram: `Pobieram wersję ${a.wersja}`, instaluje: `Instaluję wersję ${a.wersja}, zaraz wrócę` }[a.stan]; $('b', s).style.width = (a.ile ?? 0) * 100 + '%'; };
fh.na('akt', akt); $$('.znak').forEach(e => e.setAttribute('d', ZNAK));
(async () => { S = await api('start'); akt(S.akt); wizytowka(); await odswiez(); rysuj(); skin().catch(() => {}); })().catch(e => dymek(e.message));
