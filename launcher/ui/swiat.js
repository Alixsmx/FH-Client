// Świat z bloków za interfejsem: warstwy rysowane raz, ruszają się tylko przesunięciem na karcie graficznej.
const SCENY = {
  fh: { n: 'Noc FH', a: '#ffffff', niebo: ['#060606'], gory: [], las: '#0b0b0d', gora: '#4a4a50', ziemia: '#1c1c1f', kamien: '#141416', ruda: '#ffffff', s: '#ffffff', pyl: ['#ffffff', -.08, -.1] },
  zmierzch: { n: 'Zmierzch', a: '#ff7847', niebo: ['#191338', '#33204f', '#5f2c60', '#a63f5c', '#ea6a4c', '#ffa560', '#ffcf8a'], gory: ['#8a3f63', '#552a50'], las: '#2c1a35', gora: '#e2694a', ziemia: '#5b3040', kamien: '#33202f', ruda: '#ffb25c', s: '#fff0c4', pyl: ['#ffb27a', -.25, .12] },
  zorza: { n: 'Zorza', a: '#6ff0b8', niebo: ['#050b1e', '#081730', '#0b2742', '#0f3b52', '#15555f', '#22756f', '#4ba08a'], gory: ['#1d5563', '#16424f'], las: '#08202a', gora: '#e6fbf5', ziemia: '#3a6470', kamien: '#1b3742', ruda: '#6ff0b8', s: '#f2fffb', zorza: true, snieg: true, pyl: ['#ffffff', -.1, .35] },
  ocean: { n: 'Ocean', a: '#62b6ff', niebo: ['#0d2a86', '#1743b4', '#2560db', '#3f86f2', '#66a9ff', '#96caff', '#cdeaff'], gory: ['#4a86d8', '#2f62b4'], las: '#1d4488', gora: '#f3dea0', ziemia: '#cfae72', kamien: '#7c6a62', ruda: '#62b6ff', s: '#ffffff', pyl: ['#ffffff', .2, -.05] },
  nether: { n: 'Nether', a: '#ff5a52', niebo: ['#150206', '#2c050b', '#4b0a11', '#741217', '#a51f1b', '#d63d1f', '#ff7a2c'], gory: ['#7a161a', '#4a0c12'], las: '#26060b', gora: '#b3242b', ziemia: '#5a1219', kamien: '#2e0a10', ruda: '#ffb02e', s: '#ffd06a', pyl: ['#ff9a3c', .08, -.4] },
  zloto: { n: 'Pustynia', a: '#ffc83d', niebo: ['#33190a', '#63340f', '#9c5a14', '#d08825', '#f0b148', '#ffd27a', '#ffe9b4'], gory: ['#b9742a', '#85501f'], las: '#4a2c14', gora: '#f6c760', ziemia: '#c98d3c', kamien: '#7a4f24', ruda: '#fff0b0', s: '#fffbe6', pyl: ['#ffe3a0', .45, .03] },
  wisnie: { n: 'Kwitnące wiśnie', a: '#ffb0cf', niebo: ['#2f2148', '#553064', '#8a4680', '#c26a98', '#ee96b2', '#ffc2cd', '#ffe3de'], gory: ['#8a5590', '#643d72'], las: '#4b2c55', gora: '#9fd477', ziemia: '#7a5a4c', kamien: '#4f4052', ruda: '#ffb0cf', s: '#fff4ec', pyl: ['#ffc6dd', .32, .2] },
  las: { n: 'Las o świcie', a: '#b4ec7a', niebo: ['#0e2a30', '#184545', '#286354', '#468a63', '#7cb472', '#bcd98f', '#f1f2bd'], gory: ['#3f7d63', '#295849'], las: '#173b33', gora: '#7cc552', ziemia: '#6b4d33', kamien: '#454b46', ruda: '#f3e27c', s: '#fffbd9', pyl: ['#f6ffc9', .12, -.08] },
  zima: { n: 'Zimowy poranek', a: '#bfe6ff', niebo: ['#1a2a4c', '#2d4672', '#4a6b9d', '#7599c4', '#a6c5e2', '#d3e5f4', '#f6fbff'], gory: ['#7f9cc4', '#5d7ca8'], las: '#2c4468', gora: '#f7fcff', ziemia: '#8fa6bf', kamien: '#5a6b82', ruda: '#8fe0ff', s: '#ffffff', snieg: true, pyl: ['#ffffff', -.18, .42] },
  kres: { n: 'Kres', a: '#d59bff', niebo: ['#04020a', '#0a0615', '#120b22', '#1a112f', '#24183f', '#2f2050', '#3d2a63'], gory: ['#3a2b57', '#271c3f'], las: '#120c20', gora: '#e4e4ae', ziemia: '#c9c98f', kamien: '#8d8d62', ruda: '#d07bff', s: '#e9d8ff', pyl: ['#d07bff', .1, -.22] },
  jaskinia: { n: 'Bujna jaskinia', a: '#ffcf6b', niebo: ['#040908', '#07110d', '#0b1c14', '#112a1d', '#193c28', '#235234', '#316b43'], gory: ['#1f4a32', '#153424'], las: '#0b1d15', gora: '#6cc04a', ziemia: '#4b4038', kamien: '#33363a', ruda: '#ffb347', s: '#ffe9a8', pyl: ['#ffd27a', .05, -.14] },
  burza: { n: 'Burza', a: '#9cc4ff', niebo: ['#0b0f16', '#141b26', '#1f2937', '#2d3a4d', '#3f4f65', '#58697f', '#7b8ca3'], gory: ['#36455a', '#263242'], las: '#151e2a', gora: '#587a5a', ziemia: '#4d4038', kamien: '#30343c', ruda: '#ffe45c', s: '#c9d6e8', pyl: ['#b9d2ff', -.5, 2.6] },
  neon: { n: 'Neonowa noc', a: '#5ff2ff', niebo: ['#060012', '#100028', '#210047', '#40006a', '#720a88', '#bb1f92', '#ff559f'], gory: ['#5a0a78', '#380457'], las: '#1a0233', gora: '#5ff2ff', ziemia: '#3a0d5e', kamien: '#1f0838', ruda: '#ff559f', s: '#ffd1ec', pyl: ['#5ff2ff', .16, -.16] },
  lawenda: { n: 'Lawendowe pola', a: '#cdb8ff', niebo: ['#1d1b45', '#332d68', '#54458c', '#7f68b0', '#ad90cd', '#d8bbe2', '#f8e4ef'], gory: ['#7a6aae', '#57498a'], las: '#372f63', gora: '#b48ce8', ziemia: '#5d4a6a', kamien: '#403853', ruda: '#f6d5ff', s: '#fff2e3', pyl: ['#e7d6ff', .22, -.05] },
};
/** Drobinki: liczba, kolor, prędkość w bok i w dół. buja: jak mocno tańczą, r: wielkość, dl: długość kropli. */
const EFEKTY = {
  auto: { n: 'Jak świat', ile: 34 }, brak: { n: 'Brak' }, snieg: { n: 'Śnieg', ile: 130, k: '#ffffff', vx: -.15, vy: .55 }, deszcz: { n: 'Deszcz', ile: 150, k: '#a9c8ff', vx: -.8, vy: 7, dl: 9 },
  swietliki: { n: 'Świetliki', ile: 42, k: ['#e8ff7a', '#c9ff6b', '#fff3a0'], vx: .05, vy: -.02, buja: .5, r: 2, miga: true }, iskry: { n: 'Iskry', ile: 60, k: ['#ffb35c', '#ff7a2c', '#ffe08a'], vx: .12, vy: -.95, buja: .35 }, liscie: { n: 'Liście', ile: 38, k: ['#8cc152', '#d79a3c', '#e2b84c', '#c2632f'], vx: .55, vy: .42, buja: .6, r: 4, plaski: true },
  platki: { n: 'Płatki wiśni', ile: 48, k: ['#ffc6dd', '#ff9fc4', '#ffe1ec'], vx: .42, vy: .34, buja: .55, r: 3, plaski: true }, banki: { n: 'Bąbelki', ile: 34, k: '#cfeaff', vx: .03, vy: -.38, buja: .3, banka: true }, gwiazdy: { n: 'Gwiezdny pył', ile: 80, k: ['#ffffff', '#bcd2ff', '#ffe9b8'], vx: -.05, vy: .02, buja: .05, r: 2, miga: true },
};
const scena = p => p?.scena in SCENY ? p.scena : 'fh';

const swiat = (() => {
  const B = 12;
  const losuj = ziarno => { let z = ziarno || 1; return () => (z = Math.imul(z ^ z >>> 15, 2246822519) + 0x9e3779b9 | 0, (z >>> 0) / 2 ** 32); };
  const jasn = (k, o) => { const n = parseInt(k.slice(1), 16), f = v => Math.max(0, Math.min(255, Math.round(v + o))); return `rgb(${f(n >> 16)},${f(n >> 8 & 255)},${f(n & 255)})`; };
  const ciemniej = (k, m) => '#' + [1, 3, 5].map(i => Math.round(parseInt(k.slice(i, i + 2), 16) * m).toString(16).padStart(2, '0')).join('');
  const LAMPKI = ['#ff5a52', '#ffc72e', '#6ff0b8', '#62b6ff', '#ff8fd0']; let choinka = [];
  // Scena FH: te same obrazki, które przesuwa menu w grze. Domek stoi na prawo od postaci.
  const FH = Object.fromEntries(['niebo', 'gwiazdy', 'ksiezyc', 'chmury', 'gory', 'wzgorza', 'las', 'ziemia', 'winieta'].map(n => { const i = new Image(); i.src = `tlo/${n}.png`; return [n, i]; })), gotowe = Promise.all(Object.values(FH).map(i => i.decode().catch(() => {})));
  function nocFH(p, w, h, kolumna) {
    const maly = kolumna * B > w, x0 = maly ? -(parseInt(p.id.slice(0, 4), 16) % 300) - 60 : (kolumna + .5) * B - 262, y0 = maly ? h - 236 : h - 48 - 224, nowa = () => { const c = document.createElement('canvas'); c.width = w; c.height = h; return [c, c.getContext('2d')]; }, rys = (g, n, dx = 0) => { for (let x = ((x0 + dx) % 512 + 512) % 512 - 512; x < w; x += 512) g.drawImage(FH[n], x, y0); };
    const [niebo, n] = nowa(), [dal, d] = nowa(), [las, l] = nowa(), [grunt, g] = nowa(); n.fillStyle = '#060606'; n.fillRect(0, 0, w, h); for (let x = 0; x < w; x += 512) n.drawImage(FH.niebo, x, 0, 512, h); rys(n, 'gwiazdy', 90); n.drawImage(FH.ksiezyc, w * (maly ? .56 : .44), maly ? -8 : 8); rys(n, 'chmury', 40); rys(d, 'gory', 70); rys(d, 'wzgorza', 120); rys(l, 'las', 30); g.fillStyle = '#0a0a0b'; g.fillRect(0, y0 + 250, w, h); rys(g, 'ziemia');
    for (let x = (x0 % 512 + 512) % 512 - 512; x < w; x += 512) { g.fillStyle = '#ffffff18'; g.fillRect(x + 321, y0 + 195, 26, 24); g.fillStyle = '#e8e8e8'; g.fillRect(x + 334, y0 + 196, 10, 10); g.fillStyle = '#1a1a1c'; g.fillRect(x + 338, y0 + 196, 1, 10); g.fillRect(x + 334, y0 + 200, 10, 1); } return { niebo, dal, las, grunt, ziemia: h - 48 };
  }
  function warstwy(p, w, h, kolumna, rzedy, sw = '') {
    if (scena(p) === 'fh') { const q = nocFH(p, w, h, kolumna); if (sw === 'swieta' && kolumna * B < w) drzewko(q.grunt.getContext('2d'), kolumna, q.ziemia); return q; }
    const S0 = SCENY[scena(p)], S = sw === 'nowyrok' ? { ...S0, niebo: S0.niebo.map((k, i) => ciemniej(k, .42 + i * .05)) } : sw ? { ...S0, gora: '#eef6ff', snieg: true } : S0, los = losuj(parseInt(p.id.slice(0, 8), 16)), nowa = () => { const c = document.createElement('canvas'); c.width = w; c.height = h; const g = c.getContext('2d'); return [c, (k, x, y, a, b) => { g.fillStyle = k; g.fillRect(Math.round(x), Math.round(y), a, b); }, g]; };
    const [niebo, n, ng] = nowa(), pas = h * .8 / S.niebo.length, ziemia = h - rzedy * B;
    S.niebo.forEach((k, i) => { n(k, 0, i * pas, w, h); if (i) for (let x = 0; x < w; x += 2) for (const [o, sz] of [[2, .66], [4, .4], [6, .18]]) if (los() < sz) n(k, x, i * pas - o, 2, 2); });
    for (let i = 0; i < w / 5; i++) { ng.globalAlpha = (.2 + los() * .8) * .8; n('#fff', los() * w, los() ** 1.6 * h * .4, 1, 1); } ng.globalAlpha = 1;
    if (S.zorza) for (const [y0, f, k1, k2] of [[.16, 31, '#8affc9', '#37c6b0'], [.27, 19, '#7fd7ff', '#5a7dff']]) for (let x = 0; x < w; x += 2) { const y = h * (y0 + .06 * Math.sin(x / f) + .03 * Math.sin(x / f * 2.7)), d = 18 + 9 * Math.sin(x / 11); for (let j = 0; j < d; j++) { ng.globalAlpha = .3 * (1 - j / d); n(j < 6 ? k1 : k2, x, y + j * 2, 2, 2); } } ng.globalAlpha = 1;
    const r = Math.round(h * .075), sx = w * .53, sy = h * .3; for (const [m, a] of [[3.2, .07], [2.3, .1], [1.5, .18]]) { ng.globalAlpha = a; n(S.s, sx - r * m, sy - r * m, r * m * 2, r * m * 2); } ng.globalAlpha = 1; n(S.s, sx - r, sy - r, r * 2, r * 2);
    for (let i = 0; i < 9; i++) { const x = los() * w, y = h * (.08 + los() * .36), d = 16 + los() * 40; ng.globalAlpha = .1 + los() * .14; n('#fff', x, y, d, 4); n('#fff', x + 6, y - 4, d * .55, 4); n('#fff', x + d * .3, y + 4, d * .5, 3); } ng.globalAlpha = 1;
    const [dal, m] = nowa(); S.gory.forEach((k, i) => { const y0 = h * [.5, .6][i], roz = h * [.17, .1][i], f = 40 + los() * 30, o = los() * 9; for (let x = 0; x < w; x += 4) { const y = Math.round((y0 - roz * (.5 * Math.sin(x / f + o) + .3 * Math.sin(x / f * 2.3 + o * 2) + .2 * los() * .5)) / 4) * 4; m(k, x, y, 4, h); m(jasn(k, S.snieg ? 90 : 26), x, y, 4, i ? 4 : S.snieg ? 12 : 6); m(jasn(k, -10), x, y + 20 + (los() * 6 | 0) * 4, 4, 4); } });
    const [las, l] = nowa(); { let x = 0, y = h * .72; while (x < w) { const sz = 6 + (los() * 3 | 0) * 6; y = Math.max(h * .64, Math.min(h * .78, y + (los() * 3 - 1 | 0) * 6)); l(S.las, x, y, sz, h); l(jasn(S.las, 22), x, y, sz, 2); if (los() < .62) { const t = 14 + (los() * 4 | 0) * 4, c = x + sz / 2; l(jasn(S.las, -8), c - 2, y - t, 4, t); for (let q = 0; q < 4; q++) { l(jasn(S.las, 6 + q * 5), c - 12 + q * 3, y - t + 4 - q * 6, 24 - q * 6, 6); if (S.snieg) for (let i = 0; i < 24 - q * 6; i += 2) if (los() < .45) l(jasn(S.gora, -60), c - 12 + q * 3 + i, y - t + 4 - q * 6, 2, 2); } } x += sz; } }
    const [grunt, gr] = nowa(), blok = (k, x, y, gora) => {
      gr(k, x, y, B, B); for (let i = 0; i < 6; i++) for (let j = 0; j < 6; j++) { const q = los(); if (q < .3) gr(jasn(k, -14), x + i * 2, y + j * 2, 2, 2); else if (q > .82) gr(jasn(k, 13), x + i * 2, y + j * 2, 2, 2); }
      if (gora) { gr(S.gora, x, y, B, 3); for (let i = 0; i < 6; i++) { gr(jasn(S.gora, los() * 26 - 13), x + i * 2, y, 2, 2); if (los() < .6) gr(S.gora, x + i * 2, y + 3, 2, los() < .4 ? 4 : 2); } gr(jasn(S.gora, 30), x, y, B, 1); }
      gr('#0002', x, y + B - 1, B, 1); gr('#0002', x + B - 1, y, 1, B);
    };
    for (let c = 0, wy = rzedy; c < w / B; c++) {
      const od = Math.abs(c - kolumna); if (od > 4) wy = Math.max(rzedy - 1, Math.min(rzedy + 2, wy + (los() < .4 ? (los() < .5 ? -1 : 1) : 0))); else wy = rzedy;
      for (let q = 0; q < wy; q++) { const y = h - (wy - q) * B; blok(q < 2 ? S.ziemia : S.kamien, c * B, y, !q); if (q > 1 && los() < .16) for (let i = 0; i < 5; i++) gr(S.ruda, c * B + 2 + (los() * 4 | 0) * 2, y + 2 + (los() * 4 | 0) * 2, 2, 2); }
      const y = h - wy * B; if (od > 2 && los() < .34) for (let i = 0; i < 3; i++) gr(jasn(S.gora, -18), c * B + 1 + i * 4, y - 2 - (los() * 3 | 0), 2, 5); else if (od > 3 && los() < .1) { gr(S.kamien, c * B + 5, y - 7, 2, 7); gr(S.ruda, c * B + 4, y - 10, 4, 4); gr('#fff', c * B + 5, y - 9, 2, 2); }
    }
    if (sw === 'swieta' && kolumna < w / B) drzewko(grunt.getContext('2d'), kolumna, ziemia);
    return { niebo, dal, las, grunt, ziemia };
  }
  /** Choinka z prezentami obok postaci. */
  function drzewko(ctx, kolumna, ziemia) {
      const gr = (k, x, y, a, b) => { ctx.fillStyle = k; ctx.fillRect(Math.round(x), Math.round(y), a, b); }, x = Math.round(kolumna * B - 62), y = ziemia; choinka = []; gr('#5b3a22', x - 3, y - 10, 6, 10);
      for (let q = 0; q < 6; q++) { const sz = 46 - q * 7, yy = y - 18 - q * 10; gr('#14532d', x - sz / 2, yy, sz, 11); gr('#1d7a42', x - sz / 2, yy, sz, 4); gr('#eef6ff', x - sz / 2, yy, 6, 2); gr('#eef6ff', x + sz / 2 - 8, yy, 8, 2); for (let i = 0; i < 4 - q / 2; i++) choinka.push([x - sz / 2 + 4 + i * (sz - 8) / Math.max(1, 3 - q / 2), yy + 6]); }
      gr('#ffd84d', x - 2, y - 84, 4, 14); gr('#ffd84d', x - 7, y - 79, 14, 4); [['#d7263d', '#fff', -30, 14], ['#2f7de1', '#ffd84d', 17, 12], ['#ffc72e', '#d7263d', 30, 9]].forEach(([k, t, o, s]) => { gr(k, x + o, y - s, s, s); gr(t, x + o + s / 2 - 1, y - s, 2, s); gr(t, x + o, y - s / 2 - 1, s, 2); });
  }
  // Mały obrazek na karcie profilu.
  function mini(c, p, w = 160, h = 100) { const q = warstwy(p, w, h, 99, 1, ust('swieta', '1') === '1' ? okres() : ''); c.width = w; c.height = h; const g = c.getContext('2d'); for (const k of ['niebo', 'dal', 'las', 'grunt']) g.drawImage(q[k], 0, 0); }

  const W = 480, H = 236, RZ = 4, KOL = 27; let el, pyl = [], ktory = '', sw = '', rakiety = [];
  function rozmiar() { if (!el) return; const s = Math.max(el.clientWidth * 1.05 / W, el.clientHeight / H); el.style.setProperty('--s', s); el.style.setProperty('--grunt', RZ * B * s + 'px'); el.style.setProperty('--postac', `calc(50% + ${((KOL + .5) * B - W / 2) * s}px)`); }
  function pokaz(e, p) {
    el = e; const teraz = ust('swieta', '1') === '1' ? okres() : '', k = p.id + scena(p) + '|' + teraz; sw = teraz; if (k === ktory) return rozmiar(); ktory = k; const q = warstwy(p, W, H, KOL, RZ, sw); for (const n of ['niebo', 'dal', 'las', 'grunt']) { const c = $(`[data-w="${n}"]`, e); c.width = W; c.height = H; c.getContext('2d').drawImage(q[n], 0, 0); }
    const c = $('[data-w="pyl"]', e); c.width = W; c.height = H; nowyPyl(); rozmiar();
  }
  const spokoj = matchMedia('(prefers-reduced-motion:reduce)');
  /** Drobinki w powietrzu do wyboru. Bez wyboru lecą te, które pasują do świata. */
  const drobinki = () => sw === 'swieta' ? EFEKTY.snieg : EFEKTY[ust('drobinki', 'auto')]?.k ? EFEKTY[ust('drobinki', 'auto')] : ust('drobinki', 'auto') === 'brak' ? null : { ...EFEKTY.auto, ...Object.fromEntries((([k, vx, vy]) => [['k', k], ['vx', vx], ['vy', vy]])((SCENY[ktory.replace(/^[0-9a-f]+/, m => m.slice(12)).split('|')[0]] ?? SCENY.fh).pyl)) };
  function nowyPyl() { const e = drobinki(); pyl = e ? Array.from({ length: e.ile }, () => ({ x: Math.random() * W, y: Math.random() * H, f: Math.random() * 7, m: .5 + Math.random(), c: Math.random() * 9 | 0 })) : []; }
  setInterval(() => { // drobinki, 20 razy na sekundę i tylko w aktywnym oknie
    if (!el || window.cisza || spokoj.matches || document.hidden || !document.hasFocus() || document.body.dataset.widok !== 'graj') return; const c = $('[data-w="pyl"]', el), g = c.getContext('2d'), e = drobinki(), t = performance.now() / 1000; g.clearRect(0, 0, W, H);
    if (e) for (const q of pyl) {
      q.x = (q.x + e.vx * q.m + Math.sin(t + q.f) * (e.buja ?? .12) + W) % W; q.y = (q.y + e.vy * q.m + Math.cos(t * .7 + q.f) * (e.buja ?? 0) * .4 + H) % H; g.fillStyle = Array.isArray(e.k) ? e.k[q.c % e.k.length] : e.k; const d = e.r ?? (q.m > 1.1 ? 2 : 1); g.globalAlpha = e.miga ? Math.max(0, Math.sin(t * 1.6 * q.m + q.f)) ** 2 : .25 + .55 * Math.abs(Math.sin(t * .8 + q.f));
      if (e.dl) g.fillRect(q.x | 0, q.y | 0, 1, e.dl * q.m | 0); else if (e.banka) { g.globalAlpha *= .7; g.strokeStyle = g.fillStyle; g.lineWidth = 1; const s = 3 + q.c % 4; g.strokeRect((q.x | 0) + .5, (q.y | 0) + .5, s, s); g.fillRect((q.x | 0) + 2, (q.y | 0) + 2, 1, 1); } else { if (e.miga) { const p = g.globalAlpha; g.globalAlpha = p * .22; g.fillRect((q.x | 0) - 2, (q.y | 0) - 2, d + 4, d + 4); g.globalAlpha = p; } g.fillRect(q.x | 0, q.y | 0, d, e.plaski ? Math.max(1, Math.round(d * Math.abs(Math.sin(t * 2.4 * q.m + q.f)))) : d); }
    }
    g.globalAlpha = 1; if (sw === 'swieta') choinka.forEach(([x, y], i) => { g.globalAlpha = Math.sin(t * 3 + i * 1.7) > -.2 ? 1 : .35; g.fillStyle = LAMPKI[i % 5]; g.fillRect(x | 0, y | 0, 3, 3); });
    if (sw === 'nowyrok') {
      if (Math.random() < .07 && rakiety.length < 7) rakiety.push({ x: 40 + Math.random() * (W - 80), y: H * .75, c: 18 + Math.random() * H * .3, k: LAMPKI[Math.random() * 5 | 0], t: 0, r: 26 + Math.random() * 22 });
      for (const r of rakiety) { if (r.y > r.c) { r.y -= 5; for (let i = 0; i < 5; i++) { g.globalAlpha = 1 - i / 5; g.fillStyle = '#ffe9b0'; g.fillRect(r.x | 0, (r.y + i * 3) | 0, 2, 2); } continue; } r.t += .035; const q = Math.sqrt(r.t) * r.r; for (let i = 0; i < 44; i++) { const a = i * Math.PI / 22, d = q * (i % 2 ? .6 : 1); g.globalAlpha = Math.max(0, 1 - r.t * r.t) * (Math.random() < .85 ? 1 : .3); g.fillStyle = i % 2 ? '#fff' : r.k; g.fillRect((r.x + Math.cos(a) * d) / 2 << 1, (r.y + Math.sin(a) * d + r.t * r.t * 12) / 2 << 1, 2, 2); } }
      rakiety = rakiety.filter(r => r.t < 1);
    }
    g.globalAlpha = 1;
  }, 50);
  addEventListener('resize', rozmiar); addEventListener('pointermove', e => { if (el && !spokoj.matches && document.body.dataset.widok === 'graj') el.style.setProperty('--mx', (e.clientX / innerWidth - .5).toFixed(3)); });
  /** Cały świat na jednym obrazku. x: środek postaci, grunt: wysokość ziemi od dołu. */
  async function tapeta(w, h) { // obrazki wczytane z pliku blokują zapis, więc do tapety bierzemy je jeszcze raz jako dane
    if (scena(profil() ?? PUSTY) === 'fh') for (const [n, o] of Object.entries(await api('tlo'))) if (FH[n] && !FH[n].src.startsWith('data:')) { const i = new Image(); i.src = o; await i.decode(); FH[n] = i; }
    const q = warstwy(profil() ?? PUSTY, W, H, KOL, RZ, sw), c = document.createElement('canvas'); c.width = w; c.height = h; const g = c.getContext('2d'), s = Math.max(w / W, h / H), x0 = Math.round(w / 2 - W * s / 2), y0 = Math.round(h - H * s); g.imageSmoothingEnabled = false; for (const n of ['niebo', 'dal', 'las', 'grunt', 'pyl']) g.drawImage(q[n] ?? $(`[data-w="${n}"]`, el), x0, y0, W * s, H * s); return { obraz: c, x: w / 2 + ((KOL + .5) * B - W / 2) * s, grunt: RZ * B * s }; }
  return { gotowe, pokaz, mini, rozmiar, nowyPyl, tapeta, okres: () => sw };
})();
