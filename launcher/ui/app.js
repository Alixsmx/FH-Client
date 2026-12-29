const $ = (s, e = document) => e.querySelector(s), $$ = (s, e = document) => [...e.querySelectorAll(s)];
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
const ik = n => `<span class="ik" aria-hidden="true">${IKONY[n]}</span>`;
const TYPY = { mod: 'Mody', resourcepack: 'Paczki zasobów', shader: 'Shadery' };
const liczba = n => new Intl.NumberFormat('pl', { notation: 'compact' }).format(n), gb = r => String(r / 1024).replace('.', ',');
const obraz = (u, t = '') => /^https:\/\/cdn\.modrinth\.com\//.test(u ?? '') ? `<img class="ob" title="${esc(t)}" src="${esc(u)}" alt="${esc(t)}" loading="lazy">` : `<span class="ob" title="${esc(t)}">${ik('puzzle-piece')}</span>`;
const ust = (k, d) => { try { return localStorage.getItem(k) ?? d; } catch { return d; } }, zapamietaj = (k, v) => { try { v ? localStorage.setItem(k, v) : localStorage.removeItem(k); } catch {} };
const MENU = [['graj', 'house', 'Graj'], ['mody', 'puzzle-piece', 'Mody'], ['hud', 'layout', 'Układ HUD-u'], ['skiny', 't-shirt', 'Skiny'], ['serwery', 'hard-drives', 'Serwery'], ['zrzuty', 'camera', 'Zrzuty'], null, ['konsola', 'terminal-window', 'Konsola'], ['ust', 'gear-six', 'Ustawienia']];
let S = { profile: [], ram: 8192 }, W = { co: 'graj', id: null, typ: 'mod', skad: 'moje' }, Q = { co: '', sort: 'downloads', kategoria: '', od: 0 }, wersje, bieg = 0, gracz = null, ktore = '', graStan = '', SERW = [];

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
  $('aside nav').innerHTML = MENU.map(m => m ? `<button data-w="${m[0]}" ${m[0] === W.co ? 'aria-current="page"' : ''}>${ik(m[1])}${m[2]}${(m[0] === 'konsola' && graStan) || (m[0] === 'serwery' && SERW.some(s => s.stan === 'dziala')) ? '<i title="Działa"></i>' : ''}</button>` : '<hr>').join('');
  if (!p && ['graj', 'hud', 'zrzuty'].includes(W.co)) return brakProfilu(); return { graj, mody, hud, skiny, serwery, zrzuty, konsola, ust: ustawienia }[W.co]();
}
const zyczenia = () => ({ swieta: '<p class="swieto">Wesołych Świąt!</p>', nowyrok: `<p class="swieto">Happy New Year ${nowyRok()}!</p>` })[swiat.okres()] ?? '';
function brakProfilu() { document.body.dataset.widok = 'graj'; $('#tresc').innerHTML = `<section class="hero"><canvas id="ludzik"></canvas><div class="cien"></div><div class="lewo">${zyczenia()}<h1 style="font-size:72px;max-width:560px">Wybierz wersję i graj</h1><p class="info" style="margin:14px 0 26px;max-width:430px;font-size:16px">FH Client sam dobierze mody na FPS-y do Twojej wersji Minecrafta.</p><button class="graj" data-a="nowy">${ik('plus')}Nowy profil</button></div></section>`; zmiejsc(); postac($('#ludzik'), gracz, ust('poza', 'luz')); }
// Postać stoi na bloku narysowanym w tle, więc bierze te same wymiary.
const zmiejsc = () => { swiat.rozmiar(); const s = $('#swiat'), h = $('.hero'); if (h) for (const k of ['--grunt', '--postac']) h.style.setProperty(k, s.style.getPropertyValue(k)); };
addEventListener('resize', zmiejsc);

// Świat przewija się razem ze stroną.
$('#tresc').addEventListener('scroll', e => { const y = e.target.scrollTop; $('#swiat').style.transform = W.co === 'graj' ? `translateY(${-y}px)` : ''; $('header').classList.toggle('pelny', y > 60); }, { passive: true });

// ── Graj ──
async function graj() {
  const p = profil(), nr = bieg, t = $('#tresc');
  t.innerHTML = `<section class="hero"><div class="cien"></div><canvas id="ludzik" title="Przeciągnij, żeby obrócić"></canvas><div class="lewo">${zyczenia()}<p class="nazwa">${esc(p.nazwa)}</p><div class="numer">${esc(p.mc)}</div><div class="rzad"><button class="graj" data-a="graj">${ik('play')}Graj</button><p class="info" id="info">${p.fabric ? 'Fabric' : 'Vanilla, bez modów'}, ${gb(p.ram)} GB RAM</p></div></div>
    <div class="wyglad" role="group" aria-label="Poza">${Object.entries(POZY).map(([k, v]) => `<button data-poza="${k}" aria-pressed="${k === ust('poza', 'luz')}">${v.n}</button>`).join('')}</div><div class="tla" role="group" aria-label="Świat">${Object.entries(SCENY).map(([k, v]) => `<button class="k" data-s="${k}" style="--k:${v.a}" title="${v.n}" aria-label="Świat: ${v.n}" aria-pressed="${k === scena(p)}"></button>`).join('')}</div></section>
    <div class="pod"><div class="profile">${S.profile.map(q => `<button class="profil" data-id="${q.id}" ${q.id === p.id ? 'aria-current="true"' : ''}><canvas></canvas><span>${esc(q.nazwa)}<b>${esc(q.mc)}</b></span></button>`).join('')}<button class="profil dodaj" data-a="nowy">${ik('plus')}Nowy profil</button></div>
    <div class="pary"><section class="panel"><div class="rzad"><h2 id="ilemod">Mody</h2><button class="guzik" data-w="mody">Zarządzaj</button><button class="guzik" data-a="dodaj">${ik('plus')}Dodaj</button></div><div class="ikony"></div></section><section class="panel" id="nowe"></section></div></div>`;
  zmiejsc(); postac($('#ludzik'), gracz, ust('poza', 'luz')); $$('.profil[data-id] canvas').forEach((c, i) => swiat.mini(c, S.profile[i]));
  const [l, menu, n] = await Promise.all([api('zawartosc', p.id).catch(() => []), p.fabric && api('menu', p.mc).catch(() => false), api('nowosci').catch(() => ({ lista: [] }))]); if (nr !== bieg) return;
  const m = l.filter(x => x.typ === 'mod'); $('#ilemod').textContent = m.length ? `${m.filter(x => x.wlaczony).length} modów włączonych` : 'Bez modów'; $('.ikony').innerHTML = m.map(x => obraz(x.ikona, x.tytul)).join('') || '<p class="cichy">Dodaj mody z Modrintha jednym kliknięciem.</p>';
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
  pvp: ['PvP', { fps: [.005, .01], ping: [.005, .07], cps: [.005, .13], klawisze: [.005, .98], zbroja: [.995, .98], efekty: [.995, .5], combo: [.5, .62], zasieg: [.5, .68], cios: [.5, .56], zapasy: [.16, .98] }],
  czysty: ['Czysty', { fps: [.995, .01], ping: [.995, .07], zbroja: [.995, .98] }],
  przygoda: ['Przygoda', { fps: [.005, .01], ping: [.005, .07], xyz: [.005, .13], biom: [.005, .19], kompas: [.5, .01], zegar: [.995, .01], dzien: [.995, .07], swiatlo: [.995, .13], miejsce: [.995, .19], efekty: [.995, .5], zbroja: [.995, .98], zapasy: [.005, .98] }],
};
let H = null, wybrany = null, zapisHud;
const zapiszHud = () => { clearTimeout(zapisHud); const id = W.id, h = structuredClone(H.u); zapisHud = setTimeout(() => api('hudZapisz', id, h).catch(e => dymek(e.message)), 250); };
async function hud() {
  const p = profil(), nr = bieg, t = $('#tresc'), [d, z, menu] = await Promise.all([api('hud', p.id), api('zrzuty', p.id).catch(() => []), p.fabric && api('menu', p.mc).catch(() => false)]); if (nr !== bieg) return;
  const u = DOMYSLNE(); for (const k in d.hud) if (u[k]) Object.assign(u[k], d.hud[k]); H = { u, m: d.wielkosc / 100, tlo: d.tlo, ramka: d.ramka, gs: d.gui || 4 }; wybrany = null;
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
  g.innerHTML = '<div class="krzyz"></div><div class="pasek"></div>' + HUD.filter(h => H.u[h[0]].wl).map(h => { const q = H.u[h[0]], [k, t] = tresc(h); return `<div class="el ${k} ${q.bezTla ? 'golo' : ''} ${h[0] === wybrany ? 'wybrany' : ''}" data-el="${h[0]}" tabindex="0" role="button" aria-label="${h[2]}" style="--t:${q.bezTla ? 0 : H.tlo / 100};--c:${q.kolor < 0 ? '#fff' : KOLORY[q.kolor]};--o:${H.ramka ? 1 : 0};transform:scale(${q.s * H.m})">${t}</div>`; }).join('');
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
const OPCJE = [['intro', 'Animacja startu', 'F i H rozjeżdżają się przy włączaniu'], ['swieta', 'Świąteczny wygląd', 'Śnieg i choinka w grudniu, fajerwerki w Nowy Rok'], ['konsolka', 'Mała konsola po starcie gry', 'Pokazuje, co robi gra, i podpowiada przy błędach'], ['chowaj', 'Chowaj okno, gdy gra działa', 'Wraca samo po wyjściu z gry'], ['discord', 'Status na Discordzie', 'Znajomi widzą, w jaką wersję i jak długo grasz']];
const statusDc = () => api('discord', wlaczone('discord'), ust('discordId', '')).catch(e => dymek(e.message));
const wlaczone = k => ust(k, k === 'chowaj' ? '0' : '1') === '1';
function ustawienia() {
  const p = profil(), max = Math.max(2048, Math.min(32768, Math.floor(S.ram * .75 / 512) * 512)), pr = v => (v - 1024) / (max - 1024) * 100 + '%';
  $('#tresc').innerHTML = `<div class="strona"><h1>Ustawienia</h1>${p ? `<h2 style="margin-top:22px">Profil ${esc(p.nazwa)}</h2><form class="ust"><label>Nazwa<input type="text" name="nazwa" maxlength="40" value="${esc(p.nazwa)}"></label><label><span>Pamięć RAM: <output>${gb(p.ram)}</output> GB</span><input type="range" name="ram" min="1024" max="${max}" step="512" value="${p.ram}" style="--p:${pr(p.ram)}"><small>4 GB wystarcza na sam boost FPS. Przy 32 chunkach albo wielu modach daj 6-8 GB. Więcej zwykle nie przyspiesza gry.</small></label></form>
    ${p.fabric && S.nvidia ? `<div class="przelaczniki"><label><span><b>Turbo NVIDIA</b><small>Nvidium rysuje świat przez mesh shadery karty GTX 16xx i RTX. Najwięcej daje przy dużym zasięgu. Wersja próbna: gdy gra się wysypie, wyłącz. Wyłącza się samo przy shaderach.</small></span><input type="checkbox" class="przel" id="turbo" ${p.turbo ? 'checked' : ''}></label></div>` : ''}
    <div class="rzad" style="margin:20px 0 34px"><button type="button" class="guzik" data-a="folder">${ik('folder-simple')}Folder profilu</button><button type="button" class="guzik" data-a="duplikuj">${ik('copy')}Zrób kopię</button><button type="button" class="guzik" data-a="usun">${ik('trash')}Usuń profil</button></div>` : ''}
    <h2>FH Client</h2><div class="przelaczniki">${OPCJE.map(([k, n, o]) => `<label><span><b>${n}</b><small>${o}</small></span><input type="checkbox" class="przel" data-opcja="${k}" ${wlaczone(k) ? 'checked' : ''}></label>`).join('')}</div>${!S.discord && wlaczone('discord') ? `<label class="pole">Discord Application ID<input type="text" id="discordId" inputmode="numeric" maxlength="20" placeholder="np. 1234567890123456789" value="${ust('discordId', '').replace(/\D/g, '')}"></label><small class="cichy">Bez niego status się nie pokaże. Na discord.com/developers utwórz aplikację „FH Client” i skopiuj Application ID.</small>` : ''}</div>`;
  const f = $('form.ust'); if (!f) return; f.ram.oninput = () => { $('output', f).textContent = gb(f.ram.value); f.ram.style.setProperty('--p', pr(f.ram.value)); }; f.onchange = () => praca(null, async () => { await api('zmien', p.id, { nazwa: f.nazwa.value, ram: +f.ram.value }); await odswiez(); }); f.onsubmit = e => e.preventDefault();
  const t = $('#turbo'); if (t) t.onchange = () => praca(t, async () => { const wl = t.checked; try { await api('turbo', p.id, wl); await odswiez(); dymek(wl ? 'Turbo NVIDIA włączone' : 'Turbo NVIDIA wyłączone'); } catch (e) { t.checked = !wl; throw e; } });
}

// ── Skiny ──
let SK = [], wybranySkin = null;
async function skiny() {
  const nr = bieg; SK = await api('skiny'); if (nr !== bieg) return; const akt = SK.find(s => s.id === wybranySkin) ?? null;
  $('#tresc').innerHTML = `<div class="strona"><h1>Skiny</h1><p class="cichy">Wybierz skin, obróć go myszką i załóż jednym kliknięciem.</p><div class="skiny"><div class="panel podest" style="padding:0"><canvas id="ludzik"></canvas><div class="rzad">${akt ? `<button class="guzik glowny" data-a="skinZaloz">${ik('check')}Załóż</button><button class="guzik" data-a="skinRece" title="Szerokość rąk">${akt.smukly ? 'Cienkie ręce' : 'Zwykłe ręce'}</button><button class="ikonka" data-a="skinUsun" title="Usuń z szafy" aria-label="Usuń z szafy">${ik('trash')}</button>` : `<button class="guzik" data-a="nick">${ik('user-switch')}Podgląd innego nicku</button>`}</div></div>
    <div><div class="rzad"><button class="guzik" data-a="skinPlik">${ik('upload-simple')}Dodaj plik PNG</button><button class="guzik" data-a="skinNick">${ik('magnifying-glass')}Skopiuj skin gracza</button></div><div class="szafa"><button data-skin="" aria-pressed="${!akt}"><canvas></canvas><span>Obecny skin</span></button>${SK.map(s => `<button data-skin="${s.id}" aria-pressed="${s === akt}"><canvas></canvas><span>${esc(s.nazwa)}</span></button>`).join('')}</div></div></div></div>`;
  postac($('#ludzik'), akt ?? gracz, ust('poza', 'luz')); $$('.szafa canvas').forEach((c, i) => postac.przod(c, i ? SK[i - 1] : gracz));
}

// ── Serwery ──
async function serwery() {
  const nr = bieg; SERW = await api('serwery'); if (nr !== bieg) return;
  $('#tresc').innerHTML = `<div class="strona"><div class="rzad"><h1 class="rosnie">Twoje serwery</h1><button class="guzik glowny" data-a="serwerNowy">${ik('plus')}Nowy serwer</button></div><p class="cichy">Serwer działa na Twoim komputerze, dopóki FH Client jest włączony. Im więcej RAM-u dasz, tym więcej graczy i modów udźwignie.</p>
    <div class="karty-s">${SERW.map(s => `<article class="karta-s" data-stan="${s.stan}" data-serwer="${s.id}"><div><h3><i></i>${esc(s.nazwa)}</h3><p class="cichy">Minecraft ${esc(s.mc)}, ${gb(s.ram)} GB RAM. ${{ stoi: 'Wyłączony', startuje: 'Włącza się', dziala: s.gracze.length ? 'Grają: ' + s.gracze.map(esc).join(', ') : 'Działa, nikogo nie ma', zatrzymuje: 'Zapisuje świat i się wyłącza' }[s.stan]}</p></div><div class="rzad">${s.stan === 'stoi' ? `<button class="guzik glowny" data-a="serwerStart">${ik('play')}Włącz</button><button class="ikonka" data-a="serwerUsun" title="Usuń" aria-label="Usuń ${esc(s.nazwa)}">${ik('trash')}</button>` : `<button class="guzik" data-a="serwerStop" ${s.stan === 'dziala' ? '' : 'disabled'}>${ik('power')}Wyłącz</button>`}<button class="guzik" data-a="serwerKonsola">${ik('terminal-window')}Konsola</button><button class="ikonka" data-a="serwerFolder" title="Folder" aria-label="Folder serwera">${ik('folder-simple')}</button></div>
      ${s.adres ? `<div class="rzad" style="grid-column:1/-1"><span class="adres">${esc(s.adres)}</span><button class="guzik" data-a="serwerKopiuj">${ik('copy')}Kopiuj adres</button><span class="cichy">${s.adres.startsWith('localhost') ? 'Ten adres działa tylko na tym komputerze' : 'Wyślij go znajomym, wpiszą go w Trybie wieloosobowym'}</span></div>` : ''}
      ${s.stan === 'stoi' ? `<label class="rzad" style="grid-column:1/-1;font-weight:600">RAM<input type="range" style="flex:1;max-width:340px;--p:${(s.ram - 1024) / (Math.max(2048, S.ram * .6) - 1024) * 100}%" min="1024" max="${Math.floor(Math.max(2048, S.ram * .6) / 512) * 512}" step="512" value="${s.ram}" data-ram><output>${gb(s.ram)}</output> GB</label>` : ''}</article>`).join('') || `<div class="pusto">${ik('hard-drives')}<p>Postaw własny serwer i zaproś znajomych. Bez przekierowania portów w routerze.</p></div>`}</div></div>`;
}
async function serwerNowy() {
  const p = profil(), o = okno(`<form><h2>Nowy serwer</h2><label class="pole">Nazwa<input type="text" name="nazwa" maxlength="32" placeholder="np. Serwer Alixa" required></label><div class="rzad"><label class="pole rosnie">Wersja<select name="mc"></select></label><label class="pole rosnie">Tryb<select name="tryb"><option value="survival">Przetrwanie</option><option value="creative">Kreatywny</option><option value="adventure">Przygoda</option></select></label><label class="pole">Graczy<select name="graczy">${[5, 10, 20, 50].map(n => `<option ${n === 10 ? 'selected' : ''}>${n}</option>`).join('')}</select></label></div>
    <label class="pole"><span>Pamięć RAM: <output>2</output> GB</span><input type="range" name="ram" min="1024" max="${Math.floor(Math.max(2048, S.ram * .6) / 512) * 512}" step="512" value="2048"></label>
    <label class="rzad"><input type="checkbox" class="przel" name="znajomi" checked><span class="rosnie"><b>Adres dla znajomych</b><br><small class="cichy">Mod e4mc daje adres, pod który wejdą z każdego miejsca. Ruch idzie przez serwery jego autorów, a adres zmienia się przy każdym włączeniu.</small></span></label>
    <label class="rzad"><input type="checkbox" class="przel" name="eula" required><span class="rosnie"><b>Akceptuję regulamin Minecrafta (EULA)</b><br><small class="cichy">Pełna treść: minecraft.net/eula</small></span></label><div class="koniec"><button type="button" class="guzik" data-a="zamknij">Anuluj</button><button class="guzik glowny">Utwórz</button></div></form>`), f = $('form', o), pr = () => { f.ram.style.setProperty('--p', (f.ram.value - 1024) / (f.ram.max - 1024) * 100 + '%'); $('output', f).textContent = gb(f.ram.value); }; f.ram.oninput = pr; pr();
  f.onsubmit = e => { e.preventDefault(); praca($('.glowny', f), async () => { await api('serwerUtworz', { nazwa: f.nazwa.value, mc: f.mc.value, tryb: f.tryb.value, graczy: +f.graczy.value, ram: +f.ram.value, znajomi: f.znajomi.checked, regulamin: f.eula.checked }); o.close(); serwery(); }); };
  try { wersje ??= await api('wersje'); f.mc.innerHTML = wersje.filter(v => v.typ === 'release').map(v => `<option ${v.id === p?.mc ? 'selected' : ''}>${esc(v.id)}</option>`).join(''); } catch (e) { dymek(e.message); }
}
const ktorySerwer = b => b.closest('[data-serwer]').dataset.serwer;

// ── Konsola: log gry i serwerów, błędy na czerwono, z podpowiedzią zwykłym zdaniem ──
const LOGI = new Map(); let zrodlo = 'gra', tylkoBledy = false, czeka = false;
const PODPOWIEDZI = [[/OutOfMemoryError|Could not reserve enough space/, 'Grze zabrakło pamięci. Zmień RAM w Ustawieniach.'], [/Incompatible mods? found|requires .* of mod/i, 'Dwa mody do siebie nie pasują. Wyłącz ostatnio dodany mod.'], [/Mixin apply .*failed|InvalidMixinException/, 'Jeden z modów nie pasuje do tej wersji gry. Wyłącz ostatnio dodany mod.'], [/Pixel format not accelerated|GLFW error 65542|does not appear to support OpenGL/, 'Sterownik karty graficznej jest za stary albo go brakuje. Zainstaluj najnowszy.'], [/Invalid session|Failed to verify username/, 'Serwer nie potwierdził konta. Wyloguj się i zaloguj ponownie.'], [/FAILED TO BIND TO PORT/, 'Ten port zajmuje inny serwer. Wyłącz go i spróbuj ponownie.']];
const poziom = t => /\/(WARN|ERROR|FATAL)\]/.exec(t)?.[1] ?? (/^\s+at |Exception|^Caused by|\[ERROR\]/.test(t) ? 'ERROR' : /\[CHAT\]| joined the game| left the game/.test(t) ? 'czat' : '');
function log({ skad, t }) { const l = LOGI.get(skad) ?? LOGI.set(skad, []).get(skad); l.push([t, poziom(t)]); if (l.length > 4000) l.splice(0, 800); if (!czeka) { czeka = true; setTimeout(() => { czeka = false; $$('.konsola').forEach(wypisz); }, 150); } }
function wypisz(k) { const dol = k.scrollHeight - k.scrollTop - k.clientHeight < 60, maly = !!k.closest('#konsolka'), l = (LOGI.get(maly ? 'gra' : zrodlo) ?? []).filter(x => maly || !tylkoBledy || ['WARN', 'ERROR', 'FATAL'].includes(x[1])).slice(maly ? -120 : -1500); k.innerHTML = l.map(([t, p]) => `<div class="${p}">${esc(t)}</div>`).join('') || '<div>Tu pojawi się wszystko, co wypisuje gra.</div>'; if (dol || maly) k.scrollTop = k.scrollHeight; }
function konsola() {
  if (zrodlo !== 'gra' && !SERW.some(s => s.id === zrodlo)) zrodlo = 'gra'; const serw = SERW.find(s => s.id === zrodlo);
  $('#tresc').innerHTML = `<div class="strona" style="padding-bottom:16px"><h1>Konsola</h1><div class="rzad narz" style="margin-bottom:0"><div class="wybierak" role="tablist"><button role="tab" data-zrodlo="gra" aria-selected="${zrodlo === 'gra'}">Gra</button>${SERW.map(s => `<button role="tab" data-zrodlo="${s.id}" aria-selected="${zrodlo === s.id}">${esc(s.nazwa)}</button>`).join('')}</div><span class="rosnie"></span><label class="rzad" style="font-weight:600"><input type="checkbox" class="przel" id="bledy" ${tylkoBledy ? 'checked' : ''}>Tylko błędy</label><button class="guzik" data-a="kopiujLog">${ik('copy')}Kopiuj</button>${graStan === 'dziala' && zrodlo === 'gra' && S.konto ? `<button class="guzik" data-a="zabij">${ik('power')}Zamknij grę</button>` : ''}</div><div class="konsola"></div>${serw ? `<form class="rzad" id="polecenie"><input type="text" class="rosnie" name="t" maxlength="256" autocomplete="off" placeholder="Polecenie, np. op Alix albo say Cześć" aria-label="Polecenie dla serwera" ${serw.stan === 'dziala' ? '' : 'disabled'}><button class="guzik" ${serw.stan === 'dziala' ? '' : 'disabled'}>Wyślij</button></form>` : ''}</div>`;
  const k = $('main .konsola'); wypisz(k); k.scrollTop = k.scrollHeight; $('#bledy').onchange = e => { tylkoBledy = e.target.checked; wypisz(k); }; const f = $('#polecenie'); if (f) { if (serw.stan !== 'dziala') k.style.height = ''; f.onsubmit = e => { e.preventDefault(); const t = f.t.value.trim(); if (t) praca(null, async () => { await api('serwerPolecenie', zrodlo, t); f.t.value = ''; }); }; }
}
function konsolka(stan) { const k = $('#konsolka'); if (stan === null) { k.hidden = true; return; } k.dataset.stan = stan; if (k.hidden || !k.innerHTML) { k.innerHTML = `<div class="rzad"><i></i><span class="rosnie"></span><button class="ikonka" data-w="konsola" title="Powiększ" aria-label="Powiększ konsolę">${ik('arrows-out-cardinal')}</button><button class="ikonka" data-a="konsolkaX" title="Zamknij" aria-label="Zamknij konsolę">${ik('x')}</button></div><div class="konsola"></div>`; k.hidden = false; wypisz($('.konsola', k)); } $('span.rosnie', k).textContent = { przygotowuje: 'Przygotowuję grę', dziala: 'Gra działa', koniec: 'Gra zamknięta', blad: 'Gra się wysypała' }[stan]; }
function stanGry({ stan, id, kod, czas }) {
  graStan = stan === 'koniec' ? '' : stan; if (stan === 'przygotowuje') LOGI.set('gra', []); const wypadek = stan === 'koniec' && kod; if (wlaczone('konsolka') || wypadek) konsolka(wypadek ? 'blad' : stan === 'koniec' && kod === null ? null : stan); if (stan === 'dziala' && wlaczone('chowaj')) api('ukryj');
  if (['graj', 'konsola'].includes(W.co)) rysuj(); else $('aside nav') && null;
  if (wypadek) { const l = (LOGI.get('gra') ?? []).map(x => x[0]), p = PODPOWIEDZI.find(([r]) => l.some(t => r.test(t)))?.[1] ?? 'Zajrzyj do konsoli: czerwone wiersze mówią, co się stało. Jeśli niedawno dodałeś mod, spróbuj go wyłączyć.'; okno(`<form method="dialog"><h2>Gra się wysypała</h2><p>${esc(p)}</p><div class="koniec"><button type="button" class="guzik" data-raport="${esc(id)}">Raport błędu</button><button type="button" class="guzik" data-w="konsola">Pokaż konsolę</button><button class="guzik glowny">Zamknij</button></div></form>`); }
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
function wizytowka() { const g = $('#gracz'), n = S.konto?.nazwa ?? gracz?.nazwa; g.className = S.konto || (!S.logowanie && n) ? '' : 'logowanie'; g.dataset.a = S.konto ? 'konto' : 'zaloguj'; g.innerHTML = g.className ? `${ik('sign-in')}Zaloguj się` : `<canvas></canvas><span>${esc(n)}</span>`; const c = $('canvas', g); if (c) postac.glowa(c, gracz); }
const trzebaKonta = () => S.logowanie && !S.konto;
async function zaloguj() {
  if (!S.logowanie) { const o = okno(`<form method="dialog"><h2>Logowanie czeka na zgodę Microsoftu</h2><p>Microsoft musi zatwierdzić FH Client, zanim zalogujesz się prosto tutaj. Do tego czasu przycisk Graj otwiera oficjalny launcher z Twoim profilem i tam się logujesz.</p><div class="koniec"><button type="button" class="guzik" data-a="nick">Pokaż skin po nicku</button><button class="guzik glowny">Jasne</button></div></form>`); return o; }
  const o = okno(`<form><h2>Zaloguj się w przeglądarce</h2><p>Otworzyłem stronę Microsoftu. Wybierz konto z Minecraftem: Java Edition, a FH Client sam przejdzie dalej. Hasło widzi tylko Microsoft.</p><div class="koniec"><button type="button" class="guzik" data-a="przerwij">Anuluj</button></div></form>`); $('form', o).onsubmit = e => e.preventDefault();
  try { S.konto = await api('zaloguj'); o.close(); zapamietaj('nick', ''); await skin(true); rysuj(); dymek('Cześć, ' + S.konto.nazwa + '!'); } catch (e) { if (o.open) o.close(); if (e.message === 'CZEKA_NA_ZGODE') { S.logowanie = false; wizytowka(); return zaloguj(); } if (!/przerwane/.test(e.message)) throw e; }
}
async function skin(sila) {
  const nick = S.konto ? '' : ust('nick', ''), k = nick || (await api('konto'))?.id || ''; if (k === ktore && !sila) return; gracz = await api('skin', nick || null); ktore = k; wizytowka();
  const c = $('#ludzik'); if (c && !(W.co === 'skiny' && wybranySkin)) postac(c, gracz, ust('poza', 'luz'), true); if (W.co === 'skiny') { const m = $('.szafa canvas'); if (m) postac.przod(m, gracz); }
}
window.addEventListener('focus', () => skin().catch(() => {}));

const AKCJE = {
  nowy, zamknij: () => $('#okno').close(), wiecej: () => { Q.od += 24; wyniki(); }, ponow: () => wyniki(), folder: () => api('folder', W.id),
  dodaj: () => { Q.co = ''; idz({ co: 'mody', typ: 'mod', skad: 'nowe' }); },
  zaloguj, przerwij: () => api('przerwij'), konsolkaX: () => konsolka(null), zabij: () => api('zabij'),
  konto: () => okno(`<form method="dialog"><h2>${esc(S.konto.nazwa)}</h2><p class="cichy">Zalogowano kontem Microsoft. Klucz do konta leży na tym komputerze zaszyfrowany przez Windows.</p><div class="koniec"><button type="button" class="guzik" data-a="wyloguj">${ik('sign-out')}Wyloguj się</button><button type="button" class="guzik" data-w="skiny">${ik('t-shirt')}Zmień skin</button><button class="guzik glowny">Zamknij</button></div></form>`),
  wyloguj: async () => { await api('wyloguj'); S.konto = null; gracz = null; ktore = ''; $('#okno').close(); await skin(true).catch(() => {}); wizytowka(); rysuj(); },
  skinPlik: async () => { const x = await api('skinPlik'); if (x) { wybranySkin = x.id; rysuj(); } }, skinUsun: async () => { await api('skinUsun', wybranySkin); wybranySkin = null; rysuj(); }, skinRece: async () => { const x = SK.find(y => y.id === wybranySkin); await api('skinZmien', x.id, { smukly: !x.smukly }); rysuj(); },
  skinZaloz: async () => { if (!S.konto) return zaloguj(); await api('skinZaloz', wybranySkin); await skin(true); dymek('Skin założony. W grze zobaczysz go po ponownym wejściu na serwer.'); },
  skinNick: () => { const o = okno(`<form><h2>Skopiuj skin gracza</h2><label class="pole">Nick<input type="text" name="nick" maxlength="16" spellcheck="false" required></label><div class="koniec"><button type="button" class="guzik" data-a="zamknij">Anuluj</button><button class="guzik glowny">Dodaj do szafy</button></div></form>`), f = $('form', o); f.onsubmit = e => { e.preventDefault(); praca($('.glowny', f), async () => { const x = await api('skinNick', f.nick.value.trim()); o.close(); wybranySkin = x.id; rysuj(); }); }; },
  serwerNowy, serwerStart: async b => { const id = ktorySerwer(b); LOGI.set(id, []); await api('serwerStart', id); }, serwerStop: b => api('serwerStop', ktorySerwer(b)), serwerFolder: b => api('serwerFolder', ktorySerwer(b)), serwerKonsola: b => { zrodlo = ktorySerwer(b); idz({ co: 'konsola' }); }, serwerKopiuj: async b => { await navigator.clipboard.writeText($('.adres', b.closest('.karta-s')).textContent); dymek('Adres skopiowany'); },
  serwerUsun: async b => { const id = ktorySerwer(b), x = SERW.find(y => y.id === id); if (await pytanie(`Usunąć serwer „${x.nazwa}”?`, 'Zniknie też jego świat. Nie da się tego cofnąć.', 'Usuń serwer')) { await api('serwerUsun', id); serwery(); } },
  kopiujLog: async () => { await navigator.clipboard.writeText((LOGI.get(zrodlo) ?? []).map(x => x[0]).join('\n')); dymek('Log skopiowany'); },
  nick: () => { const o = okno(`<form><h2>Twój skin</h2><p class="cichy">Postać sama bierze skin Twojego konta. Tutaj możesz podejrzeć dowolny nick.</p><label class="pole">Nick<input type="text" name="nick" maxlength="16" spellcheck="false" value="${esc(ust('nick', ''))}" placeholder="puste = Twoje konto"></label><div class="koniec"><button type="button" class="guzik" data-a="zamknij">Anuluj</button><button class="guzik glowny">Zapisz</button></div></form>`), f = $('form', o); f.onsubmit = e => { e.preventDefault(); praca($('.glowny', f), async () => { const n = f.nick.value.trim(); if (n) await api('skin', n); zapamietaj('nick', n); await skin(true); o.close(); wizytowka(); }); }; },
  plik: async () => { if (await api('wybierz', W.id, W.typ)) karta(); },
  aktual: async () => { const n = await api('aktualizuj', W.id); dymek(n ? `Zaktualizowane: ${n}` : 'Wszystko jest aktualne'); if (W.co === 'mody') karta(); },
  wyrzuc: async b => { await api('wyrzuc', W.id, W.typ, b.closest('.mod').dataset.plik); karta(); },
  duplikuj: async () => { const k = await api('duplikuj', W.id); await odswiez(); idz({ co: 'graj', id: k.id }); },
  usun: async () => { const p = profil(); if (await pytanie(`Usunąć „${p.nazwa}”?`, 'Znikną też światy, mody i zrzuty z tego profilu. Nie da się tego cofnąć.', 'Usuń profil')) { await api('usun', p.id); await odswiez(); idz({ co: 'graj' }); } },
  instaluj: async b => { const k = b.closest('.kafel'), t = W.typ; b.innerHTML = 'Pobieram'; try { await api('instaluj', W.id, k.dataset.projekt, t); b.outerHTML = `<button class="guzik" disabled>${ik('check')}Dodane</button>`; } catch (e) { b.innerHTML = ik('download-simple') + 'Dodaj'; throw e; } },
  hudSchowaj: () => { H.u[wybrany].wl = false; wybrany = null; elementy(); zapiszHud(); }, hudSrodek: () => { H.u[wybrany].x = .5; elementy(); zapiszHud(); },
  hudWszedzie: async () => { await Promise.all(S.profile.map(p => api('hudZapisz', p.id, H.u))); dymek('Ten układ jest teraz we wszystkich profilach'); },
  graj: async () => {
    if (trzebaKonta()) return zaloguj(); if (graStan && S.konto) return dymek('Gra jest już włączona');
    try {
      let w = await api('graj', W.id);
      if (w.otwarty) { if (!await pytanie('Launcher Minecrafta jest otwarty', 'Muszę go uruchomić ponownie, żeby zobaczył Twój profil. Jeśli grasz, najpierw wyjdź z gry.', 'Uruchom ponownie')) return; w = await api('graj', W.id, true); }
      const p = profil(); if (w.uwagi?.length) dymek(w.uwagi.join('. ')); await odswiez(); if (!w.launcher) return; if (wlaczone('konsolka')) konsolka('dziala'); okno(`<form method="dialog"><h2>Został jeden klik</h2><p>W launcherze Minecrafta jest już wybrany <b>FH Client: ${esc(p.nazwa)}</b>. Zaloguj się kontem Microsoft, jeśli o to poprosi, i kliknij <b>Graj</b>.</p>${w.uwagi?.length ? `<p class="cichy">${esc(w.uwagi.join('. '))}.</p>` : ''}${w.menu ? '<p class="cichy">W grze: prawy Shift otwiera menu FH Client, a H układanie HUD-u.</p>' : ''}<div class="koniec"><button class="guzik glowny">Jasne</button></div></form>`);
    } catch (e) { if (e.message === 'ZALOGUJ' || e.message === 'Zaloguj się ponownie') { S.konto = null; wizytowka(); return zaloguj(); } if (e.message !== 'BRAK_LAUNCHERA') throw e; if (await pytanie('Potrzebny jest launcher Minecrafta', 'FH Client loguje Cię przez oficjalny launcher. Zainstaluj go, zaloguj się kontem premium i uruchom go raz.', 'Pobierz launcher')) api('strona'); }
  },
};
document.addEventListener('click', e => {
  const b = e.target.closest('button'); if (!b) return; const d = b.dataset;
  if (trzebaKonta() && !b.closest('dialog,#konsolka') && !('poza' in d) && d.w !== 'graj') { e.preventDefault(); return void praca(null, zaloguj); } // najpierw konto, potem reszta
  if (d.raport) return void api('raport', d.raport);
  if (d.a) return void praca(b, () => AKCJE[d.a](b));
  if (d.id) { if (d.id !== W.id) { const x = $('.profile').scrollLeft; W.id = d.id; rysuj(); $('.profile').scrollLeft = x; } } else if (d.w) { if ($('#okno').open) $('#okno').close(); if (d.w === 'konsola') { if (b.closest('#konsolka,dialog')) zrodlo = 'gra'; konsolka(null); } idz({ co: d.w }); } else if ('skin' in d) { wybranySkin = d.skin || null; rysuj(); } else if (d.zrodlo) { zrodlo = d.zrodlo; konsola(); } else if (d.skad) idz({ skad: d.skad }); else if (d.t) idz({ typ: d.t }); else if (d.z) api('zrzut', W.id, d.z);
  else if (d.poza) { zapamietaj('poza', d.poza); $$('[data-poza]').forEach(x => x.setAttribute('aria-pressed', x === b)); postac($('#ludzik'), gracz, d.poza); }
  else if (d.s) praca(null, async () => { await api('zmien', W.id, { scena: d.s }); await odswiez(); const p = profil(); document.documentElement.style.setProperty('--akcent', SCENY[d.s].a); swiat.pokaz($('#swiat'), p); swiat.mini($('.profil[aria-current] canvas'), p); $$('[data-s]').forEach(x => x.setAttribute('aria-pressed', x === b)); });
  else if ('uklad' in d) { const u = UKLADY[d.uklad]?.[1]; H.u = DOMYSLNE(); if (u) for (const k in H.u) { H.u[k].wl = k in u; if (u[k]) [H.u[k].x, H.u[k].y] = u[k]; } wybrany = null; elementy(); zapiszHud(); }
  else if (d.kolor) { const q = H.u[wybrany]; q.kolor = q.kolor === +d.kolor ? -1 : +d.kolor; elementy(); zapiszHud(); }
});
document.addEventListener('change', e => {
  const op = e.target.dataset.opcja; if (op) { zapamietaj(op, e.target.checked ? '1' : '0'); if (op === 'swieta') rysuj(); if (op === 'discord') { statusDc(); rysuj(); } return; }
  if (e.target.id === 'discordId') { const v = e.target.value.trim(); if (v && !/^\d{17,20}$/.test(v)) return dymek('Application ID to 17-20 cyfr'); zapamietaj('discordId', v); return statusDc(); } if ('ram' in e.target.dataset) { praca(null, async () => { await api('serwerZmien', ktorySerwer(e.target), { ram: +e.target.value }); }); return; }
  const el = e.target.dataset.el; if (el) { H.u[el].wl = e.target.checked; wybrany = e.target.checked ? el : null; elementy(); return zapiszHud(); }
  const m = e.target.closest('.mod'); if (m) praca(e.target, async () => { try { await api('przelacz', W.id, W.typ, m.dataset.plik, e.target.checked); m.classList.toggle('wyl', !e.target.checked); } catch (x) { e.target.checked = !e.target.checked; throw x; } });
});
document.addEventListener('dragover', e => { e.preventDefault(); if (e.dataTransfer.types.includes('Files')) document.body.classList.add('ciagnie'); });
document.addEventListener('dragleave', e => { if (!e.relatedTarget) document.body.classList.remove('ciagnie'); });
document.addEventListener('drop', e => { e.preventDefault(); document.body.classList.remove('ciagnie'); const l = [...e.dataTransfer.files].map(fh.sciezka); if (!l.length || !profil()) return; const zip = W.typ === 'shader' ? 'shader' : 'resourcepack'; praca(null, async () => { const n = await api('wrzuc', W.id, l, zip); dymek(n ? `Dodane pliki: ${n}` : 'Przyjmuję tylko pliki .jar i .zip'); if (n) idz({ co: 'mody', skad: 'moje', typ: /\.jar$/i.test(l[0]) ? 'mod' : zip }); }); });

fh.na('postep', p => { const e = $('#postep'); e.hidden = !p; if (p) { $('span', e).textContent = p.tekst; $('b', e).style.width = p.ile * 100 + '%'; } });
fh.na('blad', dymek); fh.na('log', log); fh.na('gra', stanGry); fh.na('serwery', async () => { SERW = await api('serwery').catch(() => SERW); if (W.co === 'serwery') serwery(); else if (W.co === 'konsola' && document.activeElement?.name !== 't') konsola(); });
document.addEventListener('input', e => { if ('ram' in e.target.dataset) { e.target.nextElementSibling.textContent = gb(e.target.value); e.target.style.setProperty('--p', (e.target.value - 1024) / (e.target.max - 1024) * 100 + '%'); } });
setInterval(() => { if (W.co === 'graj' && ust('swieta', '1') === '1' && okres() !== swiat.okres() && !$('#okno').open) rysuj(); }, 20000); // Nowy Rok zmienia wygląd nawet przy otwartym oknie
const akt = a => { const s = $('#start'); if (a.stan === 'gotowy') { if (s.hidden || s.classList.contains('koniec')) return; s.classList.add('koniec'); if (wlaczone('intro') && !matchMedia('(prefers-reduced-motion:reduce)').matches) { s.hidden = true; animacjaStartu(); } else setTimeout(() => s.hidden = true, 260); return; } $('p', s).textContent = { sprawdzam: 'Sprawdzam aktualizacje', pobieram: `Pobieram wersję ${a.wersja}`, instaluje: `Instaluję wersję ${a.wersja}, zaraz wrócę` }[a.stan]; $('b', s).style.width = (a.ile ?? 0) * 100 + '%'; };
fh.na('akt', akt); $$('.znak').forEach(e => e.setAttribute('d', ZNAK));
(async () => { S = await api('start'); $('#wersja').textContent = 'Wersja ' + S.wersja; wizytowka(); statusDc(); await odswiez(); SERW = await api('serwery').catch(() => []); rysuj(); akt(S.akt); skin().catch(() => {}); })().catch(e => dymek(e.message));
