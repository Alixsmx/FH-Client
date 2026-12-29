// Animacja startu taka jak w FH Tube: F i H spotykają się na środku, a potem rozjeżdżają i ciągną za sobą falującą kurtynę.
const LITERY = [[1, [[295, 153.2], [291.1, 153.8], [287.6, 154.8], [284.3, 156.3], [281.4, 158.3], [278.7, 160.9], [274.1, 167.3], [183.5, 373.3], [241.9, 349.4], [271.1, 283.4], [321.2, 281.1], [347.6, 240.8], [289.1, 240.8], [309.6, 197], [417, 195.2], [444.9, 153.2]]], [-1, [[494.5, 154.4], [457.2, 238.5], [413.4, 239.1], [426.3, 208.7], [372, 234.9], [320, 342.9], [365.6, 340.6], [394.2, 279.2], [440.9, 278.7], [414.6, 338.3], [460.1, 335.3], [546.5, 136.9]]]];
function animacjaStartu(czas = 1.2) {
  const POCHYL = .44, SPOTKANIE = .73, OGON = .24, ogr = t => Math.min(1, Math.max(0, t)), wyjdz = t => 1 - (1 - ogr(t)) ** 4, miekko = t => { const a = ogr(t) ** 2.4, b = (1 - ogr(t)) ** 2.4; return a / (a + b); };
  const w = innerWidth, h = innerHeight, u = Math.min(w, h * 1.6) * .32 / 363, wys = 150 * u, daleko = h / 2 + wys + 60 * u, o = document.createElement('div'); o.id = 'intro'; o.innerHTML = `<svg width="${w}" height="${h}">${'<path fill="#000"/><path fill="none" stroke="#fff" stroke-width="1.5"/>'.repeat(2)}${'<path fill="#fff"/>'.repeat(2)}</svg>`; document.body.append(o); const P = o.querySelectorAll('path');
  return new Promise(ok => {
    let t = 0, byl = 0, koniec = false; const stop = () => { koniec = true; }; o.onpointerdown = stop; addEventListener('keydown', stop, { once: true });
    requestAnimationFrame(function klatka(teraz) {
      if (byl) t += Math.min(50, teraz - byl) / 1000; byl = teraz; const p = ogr((t - SPOTKANIE) / czas); if (p >= 1 || koniec) { o.remove(); removeEventListener('keydown', stop); return ok(); } const q = miekko(p / (1 - OGON)), fala = Math.sin(p * Math.PI);
      [-1, 1].forEach((str, i) => {
        const b = []; for (let j = 0; j <= 64; j++) { const x = w * j / 64, a = x - w / 2, m = a + str * POCHYL * daleko * q, od = Math.min(1, Math.abs(m + str * 50 * u) / (w * .75)); b.push(x.toFixed(1) + ' ' + (h / 2 + wys * Math.tanh(m / (55 * u)) + h * .018 * Math.sin(m / w * 7.2) + h * .03 * fala * Math.sin(a / w * 8.2 - p * 7) + str * (daleko * miekko((p - OGON * od * od * (3 - 2 * od)) / (1 - OGON)) - 2)).toFixed(1)); }
        const l = 'M' + b.join('L'); P[i * 2].setAttribute('d', `${l}V${str > 0 ? h + 9 : -9}H0Z`); P[i * 2 + 1].setAttribute('d', l); P[i * 2 + 1].setAttribute('opacity', .35 * fala);
      });
      const we = wyjdz(t / .5), oddech = miekko((t - .5) / (SPOTKANIE - .5)) * (1 - q), od = daleko * q + u * (70 * (1 - we) - 7 * oddech); LITERY.forEach(([str, l], i) => { P[4 + i].setAttribute('d', 'M' + l.map(([x, y]) => `${(w / 2 + u * (x - 365) - od * str * POCHYL).toFixed(1)} ${(h / 2 + u * (y - 255) + od * str).toFixed(1)}`).join('L') + 'Z'); P[4 + i].setAttribute('opacity', we); });
      requestAnimationFrame(klatka);
    });
  });
}
