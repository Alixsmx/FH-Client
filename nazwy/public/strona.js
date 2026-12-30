const $ = (s, o = document) => o.querySelector(s), $$ = (s, o = document) => [...o.querySelectorAll(s)], bezRuchu = matchMedia('(prefers-reduced-motion:reduce)');
document.documentElement.classList.add('js');

// Krajobraz: dalsze warstwy zostają w tyle. Licznik wysokości pokazuje, jak głęboko już zeszliśmy.
const warstwy = $$('[data-p]').map(e => [e, +e.dataset.p]), y = $('.y'), gora = $('#gora'), start = $('#start'); let czeka = false; const duzy = matchMedia('(min-width:980px)');
function przewin() {
  czeka = false; const s = scrollY, dol = document.documentElement.scrollHeight - innerHeight; y.style.opacity = s > dol - 90 ? 0 : 1; gora.classList.toggle('pelny', s > 40); y.textContent = 'Y ' + Math.round(120 - 184 * s / Math.max(1, dol));
  if (s < start.offsetHeight && !bezRuchu.matches) for (const [e, p] of warstwy) e.style.transform = `translate3d(0,${Math.round(s * p)}px,0)`;
  if (duzy.matches && opisy.length) { const b = opisy.map(o => { const r = o.getBoundingClientRect(); return Math.abs((r.top + r.bottom - innerHeight) / 2); }); wybierz(b.indexOf(Math.min(...b))); }
}
addEventListener('scroll', () => { if (!czeka) { czeka = true; requestAnimationFrame(przewin); } }, { passive: true });

const licz = b => { const cel = +b.dataset.licz, od = performance.now(); if (bezRuchu.matches) return; requestAnimationFrame(function k(t) { const p = Math.max(0, Math.min(1, (t - od) / 1000)); b.textContent = Math.round(cel * (1 - (1 - p) ** 3)); if (p < 1) requestAnimationFrame(k); }); };
const oko = new IntersectionObserver(l => l.forEach(x => { if (!x.isIntersecting) return; oko.unobserve(x.target); x.target.classList.add('wid'); $$('[data-licz]', x.target).forEach(licz); }), { threshold: .18 }); $$('.pokaz,.paski').forEach(e => oko.observe(e));

// Opis na środku ekranu wybiera obraz obok
const obrazy = $('.obrazy'), opisy = $$('.scena li'), kopie = opisy.map(o => { const i = $('img', o).cloneNode(); i.loading = 'eager'; i.fetchPriority = 'low'; i.alt = ''; return i; }); let teraz = -1;
function wybierz(n) { if (n === teraz) return; kopie.forEach((i, k) => { i.classList.toggle('byl', k === teraz); i.classList.toggle('jest', k === n); }); opisy.forEach((o, k) => o.classList.toggle('jest', k === n)); teraz = n; }
const wstaw = () => { if (duzy.matches && !obrazy.children.length) obrazy.append(...kopie); };
new IntersectionObserver((l, o) => { if (l.some(x => x.isIntersecting)) { wstaw(); duzy.onchange = wstaw; o.disconnect(); } }, { rootMargin: '900px' }).observe($('.scena'));
wybierz(0); przewin();

const suwak = $('.suwak'); $('input', suwak).oninput = e => suwak.style.setProperty('--x', e.target.value + '%');

// Przycisk zawsze prowadzi do najnowszego wydania. Tu dopisujemy tylko jego numer.
fetch('https://api.github.com/repos/Alixsmx/FH-Client/releases/latest').then(r => r.ok ? r.json() : 0).then(w => { const p = w && w.assets?.find(a => a.name === 'FHClient-Setup.exe'); if (p) $('#wersja').textContent = `Wersja ${w.tag_name.replace(/^v/, '')}, ${Math.round(p.size / 1048576)} MB, Windows 10 i 11`; }).catch(() => {});
fetch('/ranking').then(r => r.ok ? r.json() : 0).then(d => {
  const l = (d?.lista ?? []).filter(x => x.mc === '1.21.4/8').slice(0, 3); if (!l.length) return;
  $('#ranking ol').append(...l.map((x, i) => { const w = document.createElement('li'), n = document.createElement('b'), k = document.createElement('span'), g = document.createElement('small'), f = document.createElement('b'); n.textContent = i + 1; k.textContent = x.nick; g.textContent = x.gpu; k.append(g); f.textContent = x.fps + ' FPS'; w.append(n, k, f); return w; })); $('#ranking').hidden = false;
}).catch(() => {});
