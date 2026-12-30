// Ludzik 3D ze skinem Minecrafta: czysty WebGL, bez bibliotek. Rysuje 30 razy na sekundę i tylko wtedy, gdy okno jest aktywne.
// Poza to [głowa, prawa ręka, lewa ręka, prawa noga, lewa noga] jako [obrót x, obrót z, obrót y], a na końcu opcjonalnie ruch całego ciała: przesunięcia x, y, z i obroty ox, oy, oz.
const POZY = (() => {
  const s = Math.sin, c = Math.cos, m = Math.max, a = Math.abs, P = Math.PI, fala = (t, o = 1) => (1 - c(t * o)) / 2;
  return {
    stoi: { n: 'Stoi', f: t => [[s(t * .9) * .025, 0], [s(t * 1.2) * .03, -.035 - fala(t, 1.2) * .02], [-s(t * 1.2) * .03, .035 + fala(t, 1.2) * .02], [0, 0], [0, 0]] },
    luz: { n: 'Luz', f: t => [[s(t) * .05, .05, s(t * .5) * .25], [.42, .2], [.42, -.2], [0, -.06], [-.12, .1], { oz: -.03, y: s(t) * .15 }] },
    rozglada: { n: 'Rozgląda się', f: t => [[s(t * .7) * .12, 0, s(t * .9) * .95], [s(t) * .05, -.06], [-s(t) * .05, .06], [0, -.03], [0, .03], { oy: s(t * .9) * .18 }] },
    mysli: { n: 'Myśli', f: t => [[.16 + s(t * .8) * .04, .08, -.2], [-1.95, .1, .62], [-.95, 0, -.95], [0, -.04], [0, .04]] },
    rece: { n: 'Założone ręce', f: t => [[.06 + s(t * .8) * .03, 0], [-1.02 + s(t) * .02, 0, .72], [-.94 + s(t) * .02, 0, -.72], [0, -.07], [0, .07]] },
    bohater: { n: 'Bohater', f: t => [[-.12 + s(t) * .03, 0], [-.15, -.62], [-.15, .62], [0, -.2], [0, .2]] },
    hej: { n: 'Macha', f: t => [[0, .12], [0, -2.55 + s(t * 7) * .32], [0, .1], [0, -.04], [0, .04]] },
    salut: { n: 'Salutuje', f: t => [[-.05, 0], [-2.35 + s(t) * .02, .1, .78], [.05, .05], [0, 0], [0, 0]] },
    uklon: { n: 'Kłania się', f: t => { const q = m(0, s(t * 1.3)) ** .6 * .85; return [[q * .35, 0], [q * -.9, 0, .7], [.25, .3], [-q, -.02], [-q, .02], { ox: q, y: q * -2, z: q * -3 }]; } },
    brawa: { n: 'Bije brawo', f: t => { const q = .12 + a(s(t * 7)) * .42; return [[-.08, s(t * 3.5) * .08], [-1.5, 0, .62 - q], [-1.5, 0, q - .62], [0, -.05], [0, .05], { y: a(s(t * 7)) * .3 }]; } },
    zwyciestwo: { n: 'Zwycięstwo', f: t => [[-.22, 0], [.1, -2.65 - s(t * 8) * .16], [.1, 2.65 + s(t * 8) * .16], [0, -.12], [0, .12], { y: a(s(t * 5)) * 2.4 }] },
    marsz: { n: 'Maszeruje', f: t => { const q = s(t * 5) * .8; return [[0, 0], [q, -.05], [-q, .05], [-q, 0], [q, 0], { y: a(c(t * 5)) * .5 }]; } },
    bieg: { n: 'Biegnie', f: t => { const q = s(t * 10) * 1.2; return [[-.15, 0], [q, -.08], [-q, .08], [-q * .95, 0], [q * .95, 0], { ox: .24, y: a(c(t * 10)) * 1.5 }]; } },
    skoki: { n: 'Skacze', f: t => { const q = m(0, s(t * 5)); return [[-q * .2, 0], [-q * .4, -.15 - q * 1.5], [-q * .4, .15 + q * 1.5], [q * .4, -.05 - q * .2], [-q * .5, .05 + q * .2], { y: q * 6 }]; } },
    pajacyki: { n: 'Pajacyki', f: t => { const q = fala(t, 7); return [[0, 0], [0, -.1 - q * 2.75], [0, .1 + q * 2.75], [0, -q * .5], [0, q * .5], { y: a(s(t * 3.5)) * 2.2 }]; } },
    przysiady: { n: 'Przysiady', f: t => { const q = fala(t, 3); return [[0, 0], [-1.5 * q, -.05], [-1.5 * q, .05], [-1.15 * q, -.12], [-1.15 * q, .12], { y: -4.6 * q, z: -1.5 * q, ox: q * .12 }]; } },
    taniec: { n: 'Tańczy', f: t => { const q = s(t * 5), w = s(t * 2.5); return [[s(t * 5) * .12, q * .12], [-1.7 - q * .9, -.5], [-1.7 + q * .9, .5], [m(0, q) * -.7, -.08], [m(0, -q) * -.7, .08], { oz: w * .1, oy: w * .45, y: a(q) * 1.1 }]; } },
    disco: { n: 'Disco', f: t => { const q = Math.tanh(s(t * 4) * 4); return [[-.1, q * .1, q * .4], [-1.2 - q * 1.2, -.75 - q * .35], [.2, .75], [0, -.22], [-.25 - q * .2, .2], { oz: -q * .07, y: a(s(t * 4)) * .6 }]; } },
    dab: { n: 'Dab', f: t => { const q = Math.min(1, m(0, s(t * 1.6) * 3)); return [[.55 * q, .35 * q, -.45 * q], [-.35 * q, -.05 - 1.95 * q], [-2.05 * q, .05, -.85 * q], [0, -.05 - .12 * q], [0, .05 + .12 * q], { oz: .1 * q }]; } },
    obroty: { n: 'Piruet', f: t => [[-.1, 0], [-.1, -1.45], [-.1, 1.45], [0, 0], [.5, .1], { oy: t * 5.5, y: .8 }] },
    robot: { n: 'Robot', f: t => { const q = Math.round(s(t * 2.2) * 2) / 2, w = Math.round(s(t * 2.2 + 1.2) * 2) / 2; return [[0, 0, q * .7], [-1.57 * a(q), -.12], [-1.57 * a(w), .12], [q * .25, 0], [-q * .25, 0], { oy: w * .35 }]; } },
    gitara: { n: 'Gra na gitarze', f: t => [[.12 + s(t * 7) * .2, .12], [-.85, 0, .55 + s(t * 14) * .18], [-1.2, 0, -.35 + s(t * 3) * .12], [0, -.2], [-.15, .15], { oz: .08 + s(t * 3.5) * .05, y: a(s(t * 7)) * .5 }] },
    walka: { n: 'Walczy', f: t => { const q = m(0, s(t * 3.4)); return [[.08, 0], [-1.05 - q * .9, .18], [-.75, -.32], [.4, -.05], [-.42, .05]]; } },
    boks: { n: 'Boksuje', f: t => { const q = m(0, s(t * 6)) ** 2, w = m(0, -s(t * 6)) ** 2; return [[.1, 0, .1], [-1.15 - q * .5, 0, .55 - q * .5], [-1.15 - w * .5, 0, -.55 + w * .5], [.28, -.08], [-.32, .08], { oy: (q - w) * .3, y: a(s(t * 6)) * .6 }]; } },
    luk: { n: 'Strzela z łuku', f: t => [[-.05, 0, .55], [-1.6 + s(t) * .02, 0, .05], [-1.6, 0, -.35 - fala(t, 1.4) * .3], [.1, -.14], [-.1, .14], { oy: -.55 }] },
    zombie: { n: 'Zombie', f: t => { const q = s(t * 2.6) * .4; return [[.12, .28 + s(t) * .08], [-1.5 + s(t * 1.2) * .1, -.03], [-1.42 - s(t * 1.2) * .1, .03], [-q, 0], [q, 0], { oz: s(t * 2.6) * .05 }]; } },
    superman: { n: 'Lata', f: t => [[-.75, 0], [-3.05, 0], [.12, .16], [.12 + s(t * 6) * .06, -.04], [.2 - s(t * 6) * .06, .04], { ox: .95, y: 3 + s(t * 1.8) * 1.4, oz: s(t * .9) * .1 }] },
    medytacja: { n: 'Medytuje', f: t => [[.08, 0], [-.62, -.42], [-.62, .42], [-1.42, .42], [-1.42, -.42], { y: s(t * 1.4) * 1.6 - 1 }] },
    siad: { n: 'Siedzi', f: t => [[.06 + s(t) * .04, 0], [-.7, -.06], [-.7, .06], [-1.45, -.2], [-1.45, .2], { y: -10 }] },
    lezy: { n: 'Leży', f: t => [[0, .32 + s(t) * .02], [0, -2.5], [-.5, .1, -.5], [.12, 0], [-.35, .06], { oz: P / 2 - .1, y: -13, x: 1 }] },
    tpoza: { n: 'T-poza', f: () => [[0, 0], [0, -P / 2], [0, P / 2], [0, 0], [0, 0]] },
  };
})();
const postac = (() => {
  const zywe = new Set(), KROK = 10; // liczb na wierzchołek: miejsce, tekstura, światło i granice kawałka tekstury, żeby na brzegu nie prześwitywał sąsiad
  const domyslny = () => { // własna postać FH, gdy nie ma jeszcze konta
    const c = document.createElement('canvas'); c.width = c.height = 64; const g = c.getContext('2d'), p = (k, x, y, w, h) => { g.fillStyle = k; g.fillRect(x, y, w, h); };
    p('#d9a07a', 0, 0, 32, 16); p('#17171a', 8, 0, 8, 8); p('#17171a', 0, 8, 32, 3); p('#17171a', 24, 8, 8, 6); p('#fff', 9, 12, 1, 1); p('#3c4a63', 10, 12, 1, 1); p('#3c4a63', 13, 12, 1, 1); p('#fff', 14, 12, 1, 1); p('#b87a58', 11, 14, 2, 1);
    p('#1d1d21', 16, 16, 24, 16); p('#fff', 20, 22, 1, 5); p('#fff', 21, 22, 2, 1); p('#fff', 21, 24, 1, 1); p('#fff', 24, 22, 1, 5); p('#fff', 26, 22, 1, 5); p('#fff', 25, 24, 1, 1); p('#1d1d21', 40, 16, 16, 16); p('#f4f4f6', 40, 27, 16, 1); p('#d9a07a', 40, 29, 16, 3); p('#1d1d21', 32, 48, 16, 16); p('#f4f4f6', 32, 59, 16, 1); p('#d9a07a', 32, 61, 16, 3); p('#3a3f55', 0, 16, 16, 16); p('#f4f4f6', 0, 29, 16, 3); p('#3a3f55', 16, 48, 16, 16); p('#f4f4f6', 16, 61, 16, 3); return c;
  };
  const obraz = s => new Promise(ok => { if (!s?.obraz) return ok([domyslny(), false]); const i = new Image(); i.onerror = () => ok([domyslny(), false]); i.onload = () => { const c = document.createElement('canvas'); c.width = c.height = 64; const g = c.getContext('2d'); g.imageSmoothingEnabled = false; g.drawImage(i, 0, 0); if (i.height === 32) { g.drawImage(i, 0, 16, 16, 16, 16, 48, 16, 16); g.drawImage(i, 40, 16, 16, 16, 32, 48, 16, 16); } ok([c, s.smukly]); }; i.src = s.obraz; });
  const czapka = l => { for (const [w, h, d, y, x, z, v] of [[9.4, 2, 9.4, 7.6, 0, 0, 96], [8, 2.5, 8, 9.8, 0, 0, 64], [6, 2.5, 6, 12.2, .6, 0, 64], [4, 2.2, 4, 14.4, 1.6, 0, 64], [2.6, 2.6, 2.6, 16, 3.2, 0, 96]]) { const od = l.length; bryla(l, w, h, d, 0, v, 0, y, 4); for (let i = od; i < l.length; i += KROK) { l[i] += x; l[i + 2] += z; } } };
  /** Złota korona pierwszego miejsca: obręcz dookoła głowy i zęby. */
  const korona = l => { const k = (w, h, d, x, y, z) => { const od = l.length; bryla(l, w, h, d, 32, 64, 0, y, 4); for (let i = od; i < l.length; i += KROK) { l[i] += x; l[i + 2] += z; } }; for (const s of [-1, 1]) { k(9.8, 2, .8, 0, 8.7, 4.5 * s); k(.8, 2, 8.2, 4.5 * s, 8.7, 0); for (const q of [-4.1, 0, 4.1]) { k(1.6, 2, .8, q, 10.7, 4.5 * s); if (!q) k(.8, 2, 1.6, 4.5 * s, 10.7, 0); } } };
  function bryla(l, w, h, d, u, v, o, py, stala) { // py: gdzie jest zawias względem środka
    const x = w / 2 + o, y = h / 2 + o, z = d / 2 + o; if (stala) w = h = d = stala; const S = (n, a, tx, ty, tw, th) => { for (const i of [0, 1, 2, 0, 2, 3]) { const q = a[i], e = [[0, 1], [1, 1], [1, 0], [0, 0]][i]; l.push(q[0], q[1] + py, q[2], (tx + e[0] * tw) / 64, (ty + e[1] * th) / 128, n, (tx + .02) / 64, (ty + .02) / 128, (tx + tw - .02) / 64, (ty + th - .02) / 128); } };
    S(1, [[-x, -y, z], [x, -y, z], [x, y, z], [-x, y, z]], u + d, v + d, w, h); S(.62, [[x, -y, -z], [-x, -y, -z], [-x, y, -z], [x, y, -z]], u + 2 * d + w, v + d, w, h);
    S(.74, [[-x, -y, -z], [-x, -y, z], [-x, y, z], [-x, y, -z]], u, v + d, d, h); S(.84, [[x, -y, z], [x, -y, -z], [x, y, -z], [x, y, z]], u + d + w, v + d, d, h);
    S(1.12, [[-x, y, z], [x, y, z], [x, y, -z], [-x, y, -z]], u + d, v, w, d); S(.5, [[-x, -y, -z], [x, -y, -z], [x, -y, z], [-x, -y, z]], u + d + w, v, w, d);
  }
  const mnoz = (a, b) => { const r = new Float32Array(16); for (let i = 0; i < 4; i++) for (let j = 0; j < 4; j++) for (let k = 0; k < 4; k++) r[i * 4 + j] += a[k * 4 + j] * b[i * 4 + k]; return r; };
  const M = (x, y, z) => [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, x, y, z, 1], X = a => { const c = Math.cos(a), s = Math.sin(a); return [1, 0, 0, 0, 0, c, s, 0, 0, -s, c, 0, 0, 0, 0, 1]; }, Y = a => { const c = Math.cos(a), s = Math.sin(a); return [c, 0, -s, 0, 0, 1, 0, 0, s, 0, c, 0, 0, 0, 0, 1]; }, Z = a => { const c = Math.cos(a), s = Math.sin(a); return [c, s, 0, 0, -s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]; };
  function start(c) {
    const g = c.getContext('webgl', { alpha: true, antialias: true, powerPreference: 'low-power' }); if (!g) return null;
    const P = g.createProgram(); for (const [t, k] of [[g.VERTEX_SHADER, 'attribute vec3 p;attribute vec2 u;attribute float s;attribute vec4 r;uniform mat4 m;varying vec2 U;varying float S;varying vec4 R;void main(){U=u;S=s;R=r;gl_Position=m*vec4(p,1.);}'], [g.FRAGMENT_SHADER, 'precision mediump float;uniform sampler2D t;varying vec2 U;varying float S;varying vec4 R;void main(){vec4 k=texture2D(t,clamp(U,R.xy,R.zw));if(k.a<.1)discard;gl_FragColor=vec4(min(k.rgb*S,1.),1.);}']]) { const s = g.createShader(t); g.shaderSource(s, k); g.compileShader(s); g.attachShader(P, s); }
    g.linkProgram(P); g.useProgram(P); g.enable(g.DEPTH_TEST); g.bindBuffer(g.ARRAY_BUFFER, g.createBuffer()); [['p', 3, 0], ['u', 2, 12], ['s', 1, 20], ['r', 4, 24]].forEach(([n, i, o]) => { const l = g.getAttribLocation(P, n); g.enableVertexAttribArray(l); g.vertexAttribPointer(l, i, g.FLOAT, false, KROK * 4, o); });
    g.bindTexture(g.TEXTURE_2D, g.createTexture()); for (const [a, b] of [[g.TEXTURE_MIN_FILTER, g.NEAREST], [g.TEXTURE_MAG_FILTER, g.NEAREST], [g.TEXTURE_WRAP_S, g.CLAMP_TO_EDGE], [g.TEXTURE_WRAP_T, g.CLAMP_TO_EDGE]]) g.texParameteri(g.TEXTURE_2D, a, b);
    return { c, g, m: g.getUniformLocation(P, 'm'), obrot: -.42, obroc: 0, ost: 0, gx: 0, gy: 0, skala: 1 };
  }
  const KEY = ['x', 'y', 'z', 'ox', 'oy', 'oz'], miks = (a, b, q) => a.slice(0, 5).map((v, i) => [0, 1, 2].map(j => (v[j] ?? 0) + ((b[i][j] ?? 0) - (v[j] ?? 0)) * q)).concat([Object.fromEntries(KEY.map(n => [n, (a[5]?.[n] ?? 0) + ((b[5]?.[n] ?? 0) - (a[5]?.[n] ?? 0)) * q]))]);
  function rysuj(s, t) {
    const { c, g } = s, dpr = Math.min(2, devicePixelRatio), w = Math.round(c.clientWidth * dpr) || c.width, h = Math.round(c.clientHeight * dpr) || c.height; if (!w || !s.czesci) return; if (c.width !== w || c.height !== h) { c.width = w; c.height = h; }
    g.viewport(0, 0, w, h); g.clear(g.COLOR_BUFFER_BIT | g.DEPTH_BUFFER_BIT); let k = (POZY[s.poza] ?? POZY.stoi).f(t); if (s.dawna && t - s.odkiedy < .35) { const q = (t - s.odkiedy) / .35; k = miks((POZY[s.dawna] ?? POZY.stoi).f(t), k, q * q * (3 - 2 * q)); }
    const b = k[5] ?? {}, f = 1 / Math.tan(.3) * s.skala, n = 10, d = 200, per = [f * h / w, 0, 0, 0, 0, f, 0, 0, 0, 0, (d + n) / (n - d), -1, 0, 0, 2 * d * n / (n - d), 0], z = v => v || 0;
    const swiat = mnoz(mnoz(mnoz(mnoz(mnoz(mnoz(per, M(0, -1, -62)), X(.1)), Y(s.obrot + s.obroc)), M(z(b.x), z(b.y), z(b.z))), mnoz(Y(z(b.oy)), X(z(b.ox)))), Z(z(b.oz))), A = s.reka;
    const cz = (i, x, y, r) => { const m = mnoz(mnoz(mnoz(mnoz(swiat, M(x, y, 0)), Z(r[1])), Y(r[2] ?? 0)), X(r[0])); g.uniformMatrix4fv(s.m, false, m); g.drawArrays(g.TRIANGLES, s.czesci[i][0], s.czesci[i][1]); };
    cz(0, 0, 8, [k[0][0] + s.gy, k[0][1], (k[0][2] ?? 0) + s.gx]); cz(1, 0, 2, [0, 0]); cz(2, -4 - A / 2, 6, k[1]); cz(3, 4 + A / 2, 6, k[2]); cz(4, -2, -4, k[3]); cz(5, 2, -4, k[4]);
  }
  const spokoj = matchMedia('(prefers-reduced-motion:reduce)'); let mx = 0, my = 0, ruszona = -1e9; addEventListener('pointermove', e => { mx = e.clientX; my = e.clientY; ruszona = performance.now(); }, { passive: true });
  /** Głowa idzie za kursorem, a gdy myszka stoi, wraca do pozy. */
  function patrz(s, t, dt) { let x = 0, y = 0; if (s.patrzy && t - ruszona < 4000 && !s.trzyma) { const r = s.c.getBoundingClientRect(); x = Math.max(-1, Math.min(1, (mx - r.left - r.width / 2) / innerWidth * 2.6)) - (s.obrot + s.obroc); y = Math.max(-.5, Math.min(.5, (my - r.top - r.height * .24) / innerHeight * 1.5)); x = Math.max(-1.1, Math.min(1.1, x)); } const q = 1 - Math.pow(.002, dt); s.gx += (x - s.gx) * q; s.gy += (y - s.gy) * q; }
  let kreci = false;
  function petla(t) {
    for (const s of zywe) {
      if (!s.c.isConnected) { zywe.delete(s); s.g.getExtension('WEBGL_lose_context')?.loseContext(); continue; }
      if (t - s.ost < 32 || document.hidden || window.cisza || (!document.hasFocus() && s.narysowany && !s.trzyma)) continue; const dt = Math.min(.1, (t - s.ost) / 1000); s.ost = t; if (spokoj.matches && s.narysowany && !s.trzyma) continue;
      s.obroc *= Math.pow(.02, dt); if (s.kreci && s.trzyma == null) s.obrot += dt * .5; patrz(s, t, dt); rysuj(s, spokoj.matches ? 0 : t / 1000 + s.faza); s.narysowany = !!s.czesci;
    }
    if (zywe.size) requestAnimationFrame(petla); else kreci = false;
  }
  /** Siatka i tekstura postaci w jednym buforze karty graficznej. */
  async function ubierz(s, skin, hat) {
    const [i0, smukly] = await obraz(skin), i = document.createElement('canvas'); i.width = 64; i.height = 128; { const g = i.getContext('2d'); g.drawImage(i0, 0, 0); for (let a = 0; a < 16; a++) for (let b = 0; b < 16; b++) { g.fillStyle = `rgb(${200 + Math.random() * 24},${24 + Math.random() * 12},38)`; g.fillRect(a, 64 + b, 1, 1); g.fillStyle = `rgb(${232 + Math.random() * 22},${236 + Math.random() * 18},244)`; g.fillRect(a, 96 + b, 1, 1); g.fillStyle = `rgb(${244 + Math.random() * 11},${190 + Math.random() * 34},${44 + Math.random() * 26})`; g.fillRect(32 + a, 64 + b, 1, 1); } }
    s.hat = hat; s.skin = skin; s.reka = smukly ? 3 : 4; const l = [], cz = [];
    for (const [w, h, d, u, v, u2, v2, o, py] of [[8, 8, 8, 0, 0, 32, 0, .5, 4], [8, 12, 4, 16, 16, 16, 32, .25, 0], [s.reka, 12, 4, 40, 16, 40, 32, .25, -4], [s.reka, 12, 4, 32, 48, 48, 48, .25, -4], [4, 12, 4, 0, 16, 0, 32, .25, -6], [4, 12, 4, 16, 48, 0, 48, .25, -6]]) { const od = l.length / KROK; bryla(l, w, h, d, u, v, 0, py); bryla(l, w, h, d, u2, v2, o, py); if (hat && !cz.length) (hat === 'korona' ? korona : czapka)(l); cz.push([od, l.length / KROK - od]); }
    s.g.bufferData(s.g.ARRAY_BUFFER, new Float32Array(l), s.g.STATIC_DRAW); s.g.texImage2D(s.g.TEXTURE_2D, 0, s.g.RGBA, s.g.RGBA, s.g.UNSIGNED_BYTE, i); s.czesci = cz;
  }
  /** o: { patrzy, kreci, skala, faza, efekt, korona }. Kilka postaci naraz działa niezależnie, np. na podium. */
  const rysujPostac = async (c, skin, poza, o = {}) => {
    if (typeof o !== 'object') o = { efekt: o }; let s = [...zywe].find(x => x.c === c);
    if (!s) { s = start(c); if (!s) return; s.obrot = o.obrot ?? -.42; s.faza = o.faza ?? 0; zywe.add(s); if (!kreci) { kreci = true; requestAnimationFrame(petla); } c.onpointerdown = e => { c.setPointerCapture(e.pointerId); s.trzyma = e.clientX; s.ruch = 0; }; c.onpointermove = e => { if (s.trzyma != null) { s.obrot += (e.clientX - s.trzyma) * .012; s.ruch += Math.abs(e.clientX - s.trzyma); s.trzyma = e.clientX; } }; c.onpointerup = c.onpointercancel = () => { s.trzyma = null; if (s.ruch < 4) o.klik?.(); }; }
    if (s.poza && s.poza !== poza) { s.dawna = s.poza; s.odkiedy = performance.now() / 1000 + s.faza; } s.poza = poza; s.patrzy = !!o.patrzy; s.kreci = !!o.kreci; s.skala = o.skala ?? 1; s.narysowany = false; const hat = o.korona ? 'korona' : !o.bezCzapki && swiat.okres() === 'swieta'; if (o.efekt) s.obroc = Math.PI * 4; if (s.skin === skin && s.czesci && s.hat === hat) return; await ubierz(s, skin, hat);
  };
  /** Nieruchome obrazki tej samej postaci w różnych pozach, wszystkie z jednej karty rysującej w pamięci. */
  rysujPostac.miniatury = async (l, skin, w = 116, h = 132) => {
    const c = document.createElement('canvas'); c.width = w; c.height = h; const s = start(c); if (!s) return; s.obrot = -.42; await ubierz(s, skin, false); for (const [cel, poza, t = .55] of l) { s.poza = poza; rysuj(s, t); cel.width = c.width; cel.height = c.height; cel.getContext('2d').drawImage(c, 0, 0); } s.g.getExtension('WEBGL_lose_context')?.loseContext();
  };
  rysujPostac.glowa = async (c, skin) => { const [i] = await obraz(skin), g = c.getContext('2d'); c.width = c.height = 8; g.drawImage(i, 8, 8, 8, 8, 0, 0, 8, 8); g.drawImage(i, 40, 8, 8, 8, 0, 0, 8, 8); };
  // Płaski podgląd z przodu, do kart w szafie.
  rysujPostac.przod = async (c, skin) => { const [i, sm] = await obraz(skin), g = c.getContext('2d'), r = sm ? 3 : 4; c.width = 16; c.height = 32; const d = (x, y, w, h, a, b) => g.drawImage(i, x, y, w, h, a, b, w, h); for (const o of [0, 1]) { d(8 + o * 32, 8, 8, 8, 4, 0); d(20, 20 + o * 16, 8, 12, 4, 8); d(44, 20 + o * 16, r, 12, 4 - r, 8); d(o ? 52 : 36, 52, r, 12, 12, 8); d(4, 20 + o * 16, 4, 12, 4, 20); d(o ? 4 : 20, 52, 4, 12, 8, 20); } };
  return rysujPostac;
})();
