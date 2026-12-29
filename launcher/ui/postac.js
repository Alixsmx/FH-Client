// Ludzik 3D ze skinem Minecrafta: czysty WebGL, bez bibliotek. Rysuje 30 razy na sekundę i tylko wtedy, gdy okno jest aktywne.
const POZY = { // [głowa, prawa ręka, lewa ręka, prawa noga, lewa noga] jako [obrót x, obrót z], opcjonalnie wysokość
  luz: { n: 'Luz', f: t => [[Math.sin(t) * .05, 0], [Math.sin(t * 1.3) * .06, -.08 - Math.sin(t * 1.3) * .03], [-Math.sin(t * 1.3) * .06, .08 + Math.sin(t * 1.3) * .03], [0, -.03], [0, .03]] },
  marsz: { n: 'Marsz', f: t => { const a = Math.sin(t * 5) * .8; return [[0, 0], [a, -.05], [-a, .05], [-a, 0], [a, 0]]; } },
  hej: { n: 'Machanie', f: t => [[0, .12], [0, -2.5 + Math.sin(t * 7) * .32], [0, .1], [0, -.04], [0, .04]] },
  bohater: { n: 'Bohater', f: t => [[-.12 + Math.sin(t) * .03, 0], [-.15, -.62], [-.15, .62], [0, -.2], [0, .2]] },
  walka: { n: 'Walka', f: t => { const a = Math.max(0, Math.sin(t * 3.4)); return [[.08, 0], [-1.05 - a * .9, .18], [-.75, -.32], [.4, -.05], [-.42, .05]]; } },
  siad: { n: 'Siad', f: t => [[.06 + Math.sin(t) * .04, 0], [-.7, -.06], [-.7, .06], [-1.45, -.2], [-1.45, .2]], y: -10 },
};
const postac = (() => {
  let stan;
  const domyslny = () => { // własna postać FH, gdy nie ma jeszcze konta
    const c = document.createElement('canvas'); c.width = c.height = 64; const g = c.getContext('2d'), p = (k, x, y, w, h) => { g.fillStyle = k; g.fillRect(x, y, w, h); };
    p('#d9a07a', 0, 0, 32, 16); p('#17171a', 8, 0, 8, 8); p('#17171a', 0, 8, 32, 3); p('#17171a', 24, 8, 8, 6); p('#fff', 9, 12, 1, 1); p('#ff5a36', 10, 12, 1, 1); p('#ff5a36', 13, 12, 1, 1); p('#fff', 14, 12, 1, 1); p('#b87a58', 11, 14, 2, 1);
    p('#1d1d21', 16, 16, 24, 16); p('#ff5a36', 21, 23, 6, 1); p('#fff', 22, 21, 1, 5); p('#fff', 25, 21, 1, 5); p('#1d1d21', 40, 16, 16, 16); p('#ff5a36', 40, 27, 16, 1); p('#d9a07a', 40, 29, 16, 3); p('#1d1d21', 32, 48, 16, 16); p('#ff5a36', 32, 59, 16, 1); p('#d9a07a', 32, 61, 16, 3); p('#3a3f55', 0, 16, 16, 16); p('#f4f4f6', 0, 29, 16, 3); p('#3a3f55', 16, 48, 16, 16); p('#f4f4f6', 16, 61, 16, 3); return c;
  };
  const obraz = s => new Promise(ok => { if (!s?.obraz) return ok([domyslny(), false]); const i = new Image(); i.onerror = () => ok([domyslny(), false]); i.onload = () => { const c = document.createElement('canvas'); c.width = c.height = 64; const g = c.getContext('2d'); g.imageSmoothingEnabled = false; g.drawImage(i, 0, 0); if (i.height === 32) { g.drawImage(i, 0, 16, 16, 16, 16, 48, 16, 16); g.drawImage(i, 40, 16, 16, 16, 32, 48, 16, 16); } ok([c, s.smukly]); }; i.src = s.obraz; });
  const czapka = l => { for (const [w, h, d, y, x, z, v] of [[9.4, 2, 9.4, 7.6, 0, 0, 96], [8, 2.5, 8, 9.8, 0, 0, 64], [6, 2.5, 6, 12.2, .6, 0, 64], [4, 2.2, 4, 14.4, 1.6, 0, 64], [2.6, 2.6, 2.6, 16, 3.2, 0, 96]]) { const od = l.length; bryla(l, w, h, d, 0, v, 0, y, 4); for (let i = od; i < l.length; i += 6) { l[i] += x; l[i + 2] += z; } } };
  function bryla(l, w, h, d, u, v, o, py, stala) { // py: gdzie jest zawias względem środka
    const x = w / 2 + o, y = h / 2 + o, z = d / 2 + o; if (stala) w = h = d = stala; const S = (n, a, tx, ty, tw, th) => { for (const i of [0, 1, 2, 0, 2, 3]) { const q = a[i], e = [[0, 1], [1, 1], [1, 0], [0, 0]][i]; l.push(q[0], q[1] + py, q[2], (tx + e[0] * tw) / 64, (ty + e[1] * th) / 128, n); } };
    S(1, [[-x, -y, z], [x, -y, z], [x, y, z], [-x, y, z]], u + d, v + d, w, h); S(.62, [[x, -y, -z], [-x, -y, -z], [-x, y, -z], [x, y, -z]], u + 2 * d + w, v + d, w, h);
    S(.74, [[-x, -y, -z], [-x, -y, z], [-x, y, z], [-x, y, -z]], u, v + d, d, h); S(.84, [[x, -y, z], [x, -y, -z], [x, y, -z], [x, y, z]], u + d + w, v + d, d, h);
    S(1.12, [[-x, y, z], [x, y, z], [x, y, -z], [-x, y, -z]], u + d, v, w, d); S(.5, [[-x, -y, -z], [x, -y, -z], [x, -y, z], [-x, -y, z]], u + d + w, v, w, d);
  }
  const mnoz = (a, b) => { const r = new Float32Array(16); for (let i = 0; i < 4; i++) for (let j = 0; j < 4; j++) for (let k = 0; k < 4; k++) r[i * 4 + j] += a[k * 4 + j] * b[i * 4 + k]; return r; };
  const M = (x, y, z) => [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, x, y, z, 1], X = a => { const c = Math.cos(a), s = Math.sin(a); return [1, 0, 0, 0, 0, c, s, 0, 0, -s, c, 0, 0, 0, 0, 1]; }, Y = a => { const c = Math.cos(a), s = Math.sin(a); return [c, 0, -s, 0, 0, 1, 0, 0, s, 0, c, 0, 0, 0, 0, 1]; }, Z = a => { const c = Math.cos(a), s = Math.sin(a); return [c, s, 0, 0, -s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]; };
  function start(c) {
    const g = c.getContext('webgl', { alpha: true, antialias: true, powerPreference: 'low-power' }); if (!g) return null;
    const P = g.createProgram(); for (const [t, k] of [[g.VERTEX_SHADER, 'attribute vec3 p;attribute vec2 u;attribute float s;uniform mat4 m;varying vec2 U;varying float S;void main(){U=u;S=s;gl_Position=m*vec4(p,1.);}'], [g.FRAGMENT_SHADER, 'precision mediump float;uniform sampler2D t;varying vec2 U;varying float S;void main(){vec4 k=texture2D(t,U);if(k.a<.1)discard;gl_FragColor=vec4(min(k.rgb*S,1.),1.);}']]) { const s = g.createShader(t); g.shaderSource(s, k); g.compileShader(s); g.attachShader(P, s); }
    g.linkProgram(P); g.useProgram(P); g.enable(g.DEPTH_TEST); g.bindBuffer(g.ARRAY_BUFFER, g.createBuffer()); [['p', 3, 0], ['u', 2, 12], ['s', 1, 20]].forEach(([n, i, o]) => { const l = g.getAttribLocation(P, n); g.enableVertexAttribArray(l); g.vertexAttribPointer(l, i, g.FLOAT, false, 24, o); });
    g.bindTexture(g.TEXTURE_2D, g.createTexture()); for (const [a, b] of [[g.TEXTURE_MIN_FILTER, g.NEAREST], [g.TEXTURE_MAG_FILTER, g.NEAREST], [g.TEXTURE_WRAP_S, g.CLAMP_TO_EDGE], [g.TEXTURE_WRAP_T, g.CLAMP_TO_EDGE]]) g.texParameteri(g.TEXTURE_2D, a, b);
    return { c, g, m: g.getUniformLocation(P, 'm'), obrot: -.42, obroc: 0, ost: 0 };
  }
  function rysuj(s, t) {
    const { c, g } = s, dpr = Math.min(2, devicePixelRatio), w = Math.round(c.clientWidth * dpr), h = Math.round(c.clientHeight * dpr); if (!w || !s.czesci) return; if (c.width !== w || c.height !== h) { c.width = w; c.height = h; }
    g.viewport(0, 0, w, h); g.clear(g.COLOR_BUFFER_BIT | g.DEPTH_BUFFER_BIT);
    const poza = POZY[s.poza] ?? POZY.luz, k = poza.f(t), f = 1 / Math.tan(.3), n = 10, d = 200, per = [f * h / w, 0, 0, 0, 0, f, 0, 0, 0, 0, (d + n) / (n - d), -1, 0, 0, 2 * d * n / (n - d), 0];
    const swiat = mnoz(mnoz(mnoz(per, M(0, -1 + (poza.y ?? 0), -62)), X(.1)), Y(s.obrot + s.obroc)), A = s.reka;
    const cz = (i, x, y, r) => { const m = mnoz(mnoz(mnoz(swiat, M(x, y, 0)), Z(r[1])), X(r[0])); g.uniformMatrix4fv(s.m, false, m); g.drawArrays(g.TRIANGLES, s.czesci[i][0], s.czesci[i][1]); };
    cz(0, 0, 8, k[0]); cz(1, 0, 2, [0, 0]); cz(2, -4 - A / 2, 6, k[1]); cz(3, 4 + A / 2, 6, k[2]); cz(4, -2, -4, k[3]); cz(5, 2, -4, k[4]);
  }
  const spokoj = matchMedia('(prefers-reduced-motion:reduce)');
  function petla(t) {
    const s = stan; if (!s || !s.c.isConnected) { stan = null; return; } requestAnimationFrame(petla);
    if (t - s.ost < 32 || document.hidden || window.cisza || (!document.hasFocus() && s.narysowany && !s.trzyma)) return; const dt = Math.min(.1, (t - s.ost) / 1000); s.ost = t; if (spokoj.matches && s.narysowany && !s.trzyma) return;
    s.obroc *= Math.pow(.02, dt); rysuj(s, spokoj.matches ? 0 : t / 1000); s.narysowany = !!s.czesci;
  }
  const rysujPostac = async (c, skin, poza, efekt) => {
    let s = stan?.c === c ? stan : null;
    if (!s) { s = start(c); if (!s) return; stan = s; requestAnimationFrame(petla); c.onpointerdown = e => { c.setPointerCapture(e.pointerId); s.trzyma = e.clientX; }; c.onpointermove = e => { if (s.trzyma != null) { s.obrot += (e.clientX - s.trzyma) * .012; s.trzyma = e.clientX; } }; c.onpointerup = c.onpointercancel = () => s.trzyma = null; }
    s.poza = poza; s.narysowany = false; if (s.skin === skin && s.czesci && s.hat === (swiat.okres() === 'swieta')) return; s.hat = swiat.okres() === 'swieta'; const [i0, smukly] = await obraz(skin), i = document.createElement('canvas'); i.width = 64; i.height = 128; { const g = i.getContext('2d'); g.drawImage(i0, 0, 0); for (let a = 0; a < 16; a++) for (let b = 0; b < 16; b++) { g.fillStyle = `rgb(${200 + Math.random() * 24},${24 + Math.random() * 12},38)`; g.fillRect(a, 64 + b, 1, 1); g.fillStyle = `rgb(${232 + Math.random() * 22},${236 + Math.random() * 18},244)`; g.fillRect(a, 96 + b, 1, 1); } } const hat = swiat.okres() === 'swieta'; s.skin = skin; s.reka = smukly ? 3 : 4; const l = []; s.czesci = [];
    for (const [w, h, d, u, v, u2, v2, o, py] of [[8, 8, 8, 0, 0, 32, 0, .5, 4], [8, 12, 4, 16, 16, 16, 32, .25, 0], [s.reka, 12, 4, 40, 16, 40, 32, .25, -4], [s.reka, 12, 4, 32, 48, 48, 48, .25, -4], [4, 12, 4, 0, 16, 0, 32, .25, -6], [4, 12, 4, 16, 48, 0, 48, .25, -6]]) { const od = l.length / 6; bryla(l, w, h, d, u, v, 0, py); bryla(l, w, h, d, u2, v2, o, py); if (hat && !s.czesci.length) czapka(l); s.czesci.push([od, l.length / 6 - od]); }
    s.g.bufferData(s.g.ARRAY_BUFFER, new Float32Array(l), s.g.STATIC_DRAW); s.g.texImage2D(s.g.TEXTURE_2D, 0, s.g.RGBA, s.g.RGBA, s.g.UNSIGNED_BYTE, i); if (efekt) s.obroc = Math.PI * 4;
  };
  rysujPostac.glowa = async (c, skin) => { const [i] = await obraz(skin), g = c.getContext('2d'); c.width = c.height = 8; g.drawImage(i, 8, 8, 8, 8, 0, 0, 8, 8); g.drawImage(i, 40, 8, 8, 8, 0, 0, 8, 8); };
  // Płaski podgląd z przodu, do kart w szafie.
  rysujPostac.przod = async (c, skin) => { const [i, sm] = await obraz(skin), g = c.getContext('2d'), r = sm ? 3 : 4; c.width = 16; c.height = 32; const d = (x, y, w, h, a, b) => g.drawImage(i, x, y, w, h, a, b, w, h); for (const o of [0, 1]) { d(8 + o * 32, 8, 8, 8, 4, 0); d(20, 20 + o * 16, 8, 12, 4, 8); d(44, 20 + o * 16, r, 12, 4 - r, 8); d(o ? 52 : 36, 52, r, 12, 12, 8); d(4, 20 + o * 16, 4, 12, 4, 20); d(o ? 4 : 20, 52, 4, 12, 8, 20); } };
  return rysujPostac;
})();
