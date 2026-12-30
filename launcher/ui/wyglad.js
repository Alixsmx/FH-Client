// Wygląd launchera pod trzema kropkami: kolor klienta, poza, świat i efekty. Wybór zostaje na tym komputerze, a kolor może iść też do gry.
const BARWY = Object.entries({
  Biały: '#ffffff', Śnieżny: '#e9eef5', Perłowy: '#d6dbe2', Srebrny: '#bcc2cc', Stalowy: '#a0a7b4', Kremowy: '#fff1d6', Piaskowy: '#e6d8b8', Kawowy: '#cda47f',
  Czerwony: '#ff4646', Malinowy: '#ff4f75', Koralowy: '#ff6f61', Łososiowy: '#ff9a8b', Różowy: '#ff7fc0', Cukierkowy: '#ffa3d8', Magenta: '#ff5ce1', Fuksja: '#ff6bb0',
  Pomarańczowy: '#ff7847', Mandarynkowy: '#ff9340', Brzoskwiniowy: '#ffb083', Bursztynowy: '#ffae2e', Złoty: '#ffc72e', Słoneczny: '#ffdb3d', Cytrynowy: '#fff04d', Miodowy: '#f2b84b',
  Limonkowy: '#c6f432', Jabłkowy: '#a5e84b', Trawiasty: '#7ddc4f', Zielony: '#4fd964', Szmaragdowy: '#2fd68a', Miętowy: '#6ff0b0', Pistacjowy: '#bdea8f', Oliwkowy: '#bcc45c',
  Turkusowy: '#35e0c8', Morski: '#2ec9c0', Cyjanowy: '#3fe3ff', Błękitny: '#7fd6ff', Niebieski: '#5cb0ff', Lazurowy: '#4596ff', Chabrowy: '#7a9bff', Lodowy: '#c4ecff',
  Lawendowy: '#c3b1ff', Fioletowy: '#a98bff', Ametystowy: '#b478ff', Purpurowy: '#d06bff', Wrzosowy: '#d9a2e8', Liliowy: '#e3b8ff', Indygo: '#8e86ff', Śliwkowy: '#c67bbf',
  Diament: '#6ee7e0', Redstone: '#ff5a4a', Lapis: '#5f86ff', Miedź: '#e58a5c', Lawa: '#ff8a1f', Slime: '#8ee07a', Kres: '#cf7dff', Netheryt: '#b3a4aa',
});
const WYG = (() => {
  const jasnosc = k => { const v = [1, 3, 5].map(i => parseInt(k.slice(i, i + 2), 16) / 255).map(c => c <= .03928 ? c / 12.92 : ((c + .055) / 1.055) ** 2.4); return .2126 * v[0] + .7152 * v[1] + .0722 * v[2]; };
  /** Bardzo ciemny kolor zlałby się z tłem, więc rozjaśniamy go do widocznego. */
  const widoczny = k => { while (jasnosc(k) < .1) k = '#' + [1, 3, 5].map(i => Math.min(255, Math.round(parseInt(k.slice(i, i + 2), 16) * .88 + 34)).toString(16).padStart(2, '0')).join(''); return k; };
  const kolor = () => { const k = ust('kolor', '#ffffff'); return /^#[0-9a-f]{6}$/.test(k) ? k : '#ffffff'; }, tecza = () => ust('tecza', '0') === '1', zHue = h => { const f = n => { const k = (n + h / 30) % 12; return Math.round(255 * (.7 - .3 * Math.max(-1, Math.min(k - 3, 9 - k, 1)))).toString(16).padStart(2, '0'); }; return '#' + f(0) + f(8) + f(4); };
  function maluj(k = kolor()) { k = widoczny(k); const d = document.documentElement.style; d.setProperty('--akcent', k); d.setProperty('--na', jasnosc(k) > .2 ? '#000' : '#fff'); }
  setInterval(() => { if (tecza() && !window.cisza && !document.hidden) maluj(zHue(performance.now() / 45 % 360)); }, 60);

  let karta = 'kolor'; const otwarte = () => !!$('.dostosuj.wid'), KARTY = [['kolor', 'palette', 'Kolor'], ['poza', 'person', 'Postać'], ['swiat', 'mountains', 'Świat'], ['efekty', 'sparkle', 'Efekty']];
  const opcjePostaci = klik => ({ patrzy: ust('patrzy', '1') === '1', kreci: ust('kreci', '0') === '1', skala: +ust('wielkosc', '100') / 100, klik });
  const poza = () => { const p = ust('poza', 'stoi'); return p in POZY ? p : 'stoi'; };
  /** Klik w postać: na chwilę robi coś innego i wraca do swojej pozy. */
  const REAKCJE = ['hej', 'skoki', 'zwyciestwo', 'salut', 'obroty', 'dab', 'pajacyki', 'uklon']; let wraca; const reakcja = () => { const r = REAKCJE.filter(x => x !== poza()), n = r[Math.random() * r.length | 0]; pokaz(n); clearTimeout(wraca); wraca = setTimeout(() => pokaz(poza()), 2600); };
  const pokaz = n => { const c = $('.hero #ludzik'); if (c) postac(c, gracz, n, opcjePostaci(reakcja)); };
  setInterval(() => { if (ust('losowo', '0') === '1' && !window.cisza && !document.hidden && $('.hero #ludzik')) { const l = Object.keys(POZY).filter(k => !['tpoza', poza()].includes(k)); clearTimeout(wraca); pokaz(l[Math.random() * l.length | 0]); } }, 9000);

  const TRESC = {
    kolor: () => `<div class="kolory" role="group" aria-label="Kolor klienta">${BARWY.map(([n, k]) => `<button data-kol="${k}" style="--k:${k}" title="${n}" aria-label="${n}" aria-pressed="${!tecza() && k === kolor()}"></button>`).join('')}</div>
      <p class="kol-n"><i></i><b>${tecza() ? 'Tęcza' : BARWY.find(([, k]) => k === kolor())?.[0] ?? 'Własny ' + kolor()}</b></p>
      <div class="rzad"><label class="guzik wlasny">${ik('eyedropper')}Własny kolor<input type="color" value="${kolor()}" aria-label="Własny kolor"></label><button class="guzik" data-wyg="tecza" aria-pressed="${tecza()}">${ik('sparkle')}Tęcza</button></div>
      ${prz('kolorWGrze', 'Ten sam kolor w grze', 'Menu, paski i celownik FH we wszystkich profilach', '1')}`,
    poza: () => `<div class="pozy" role="group" aria-label="Poza">${Object.entries(POZY).map(([k, v]) => `<button data-poza="${k}" aria-pressed="${k === poza()}"><canvas data-t="${v.t ?? .55}"></canvas><span>${v.n}</span></button>`).join('')}</div>`,
    swiat: () => { const p = profil() ?? PUSTY; return `<div class="swiaty" role="group" aria-label="Świat w tle">${Object.entries(SCENY).map(([k, v]) => `<button data-s="${k}" aria-pressed="${k === scena(p)}"><canvas></canvas><span>${v.n}</span></button>`).join('')}</div>`; },
    efekty: () => `<h3>Drobinki w powietrzu</h3><div class="drobinki" role="group" aria-label="Drobinki">${Object.entries(EFEKTY).map(([k, v]) => `<button data-drob="${k}" aria-pressed="${k === ust('drobinki', 'auto')}">${v.n}</button>`).join('')}</div>
      <h3>Postać</h3>${prz('patrzy', 'Patrzy za myszką', 'Głowa obraca się za kursorem', '1')}${prz('kreci', 'Powoli się obraca', 'Myszką dalej obrócisz ją sam', '0')}${prz('losowo', 'Co chwilę inna poza', 'Zmienia się co 9 sekund', '0')}
      <label class="wielk"><span>Wielkość postaci<output>${ust('wielkosc', '100')}%</output></span><input type="range" name="wielkosc" min="70" max="130" step="5" value="${ust('wielkosc', '100')}" style="--p:${(ust('wielkosc', '100') - 70) / .6}%"></label>
      <button class="guzik szeroki" data-a="zdjecie">${ik('camera')}Zapisz tapetę 1080p</button><p class="cichy">Sam świat i Twoja postać, bez przycisków. Obrazek trafia do Pobranych.</p>`,
  };
  const prz = (k, n, o, d) => `<label class="wiersz-w"><span><b>${n}</b><small>${o}</small></span><input class="przel" type="checkbox" data-wprz="${k}" ${ust(k, d) === '1' ? 'checked' : ''}></label>`;
  function rysuj() {
    const e = $('.dostosuj'); if (!e) return; e.innerHTML = `<div class="rzad gora"><h2 class="rosnie">Dostosuj wygląd</h2><button class="guzik" data-a="losujWyglad" title="Losowy kolor, poza i świat">${ik('dice-five')}Losuj</button><button class="ikonka" data-a="dostosuj" aria-label="Zamknij">${ik('x')}</button></div><div class="wybierak" role="tablist">${KARTY.map(([k, i, n]) => `<button role="tab" data-wkarta="${k}" aria-selected="${k === karta}">${ik(i)}${n}</button>`).join('')}</div><div class="wnetrze">${TRESC[karta]()}</div>`;
    if (karta === 'poza') postac.miniatury($$('.pozy button', e).map(b => [$('canvas', b), b.dataset.poza, +$('canvas', b).dataset.t]), gracz); if (karta === 'swiat') { const p = profil() ?? PUSTY; $$('.swiaty button', e).forEach((b, i) => setTimeout(() => b.isConnected && swiat.mini($('canvas', b), { id: p.id, scena: b.dataset.s }, 176, 92), i * 14)); }
  }
  /** Panel wjeżdża z prawej, a świat z postacią przesuwa się w lewo, żeby wszystko było widać. */
  function otworz(wl = !otwarte()) { const e = $('.dostosuj'); if (!e) return; if (wl) rysuj(); e.classList.toggle('wid', wl); e.inert = !wl; document.body.classList.toggle('wyglad-otw', wl); $('.kropki')?.setAttribute('aria-expanded', wl); if (wl) $('[data-wkarta][aria-selected=true]', e)?.focus({ preventScroll: true }); else if (document.activeElement === document.body) $('.kropki')?.focus({ preventScroll: true }); }
  async function doGry() { if (ust('kolorWGrze', '1') !== '1') return; await api('kolorGry', tecza() ? 'tecza' : widoczny(kolor())); }
  function ustawKolor(k) { zapamietaj('tecza', '0'); zapamietaj('kolor', k); maluj(); $$('[data-kol]').forEach(b => b.setAttribute('aria-pressed', b.dataset.kol === k)); $('[data-wyg=tecza]')?.setAttribute('aria-pressed', false); const n = $('.kol-n b'); if (n) n.textContent = BARWY.find(([, x]) => x === k)?.[0] ?? 'Własny ' + k; doGry().catch(e => dymek(e.message)); }
  document.addEventListener('click', e => {
    const b = e.target.closest('.dostosuj button'); if (!b) return; const d = b.dataset; if (d.wkarta) { karta = d.wkarta; rysuj(); $(`[data-wkarta=${karta}]`).focus({ preventScroll: true }); } else if (d.kol) ustawKolor(d.kol); else if (d.wyg === 'tecza') { const wl = !tecza(); zapamietaj('tecza', wl ? '1' : '0'); maluj(); rysuj(); doGry().catch(x => dymek(x.message)); }
    else if (d.drob) { zapamietaj('drobinki', d.drob); swiat.nowyPyl(); $$('[data-drob]').forEach(x => x.setAttribute('aria-pressed', x === b)); }
  });
  document.addEventListener('input', e => { if (e.target.closest('.wlasny')) ustawKolor(e.target.value); if (e.target.name === 'wielkosc') { zapamietaj('wielkosc', e.target.value); e.target.previousElementSibling.querySelector('output').textContent = e.target.value + '%'; e.target.style.setProperty('--p', (e.target.value - 70) / .6 + '%'); pokaz(poza()); } });
  document.addEventListener('change', e => { const k = e.target.dataset?.wprz; if (!k) return; zapamietaj(k, e.target.checked ? '1' : '0'); if (k === 'kolorWGrze') { if (e.target.checked) doGry().catch(x => dymek(x.message)); } else pokaz(poza()); });
  document.addEventListener('keydown', e => { if (e.key === 'Escape' && otwarte() && !$('#okno').open) otworz(false); });
  document.addEventListener('pointerdown', e => { if (otwarte() && !e.target.closest('.dostosuj,.kropki,#ludzik,dialog')) otworz(false); });
  /** Losuje kolor, pozę i świat. */
  async function losuj() { const z = l => l[Math.random() * l.length | 0]; zapamietaj('poza', z(Object.keys(POZY).filter(k => k !== 'tpoza'))); ustawKolor(z(BARWY)[1]); if (profil()) await zmienSwiat(z(Object.keys(SCENY))); pokaz(poza()); rysuj(); }
  async function zmienSwiat(s) { await api('zmien', W.id, { scena: s }); await odswiez(); const p = profil(); swiat.pokaz($('#swiat'), p); const c = $('.profil[aria-current] canvas'); if (c) swiat.mini(c, p); $$('[data-s]').forEach(x => x.setAttribute('aria-pressed', x.dataset.s === s)); }
  /** Tapeta 1920 na 1080: ten sam świat i postać co na stronie Graj, bez przycisków. */
  async function tapeta(w = 1920, h = 1080) {
    const { obraz: c, x, grunt } = await swiat.tapeta(w, h), g = c.getContext('2d'), wy = h * .76, sz = wy * .9, f = document.createElement('canvas'); f.width = Math.round(sz); f.height = Math.round(wy); await postac.miniatury([[f, poza(), .55]], gracz, f.width, f.height); const cien = g.createRadialGradient(x, h - grunt, 4, x, h - grunt, 150); cien.addColorStop(0, '#000a'); cien.addColorStop(1, '#0000'); g.save(); g.translate(0, (h - grunt) * .94); g.scale(1, .06); g.fillStyle = cien; g.fillRect(x - 160, h - grunt - 160, 320, 320); g.restore();
    g.drawImage(f, Math.round(x - sz / 2), Math.round(h - grunt - wy + wy * .062)); return c.toDataURL('image/png');
  }
  maluj(); return { tapeta, doGryPozniej: () => setTimeout(() => localStorage.getItem('kolor') && doGry().catch(() => {}), 4000), maluj, otworz, rysuj, poza, pokaz, losuj, zmienSwiat, opcjePostaci: () => opcjePostaci(reakcja), html: () => `<button class="kropki" data-a="dostosuj" aria-label="Dostosuj wygląd" aria-expanded="false" title="Kolor, poza, świat i efekty"><i></i><i></i><i></i></button><section class="dostosuj" aria-label="Dostosuj wygląd" inert></section>` };
})();
