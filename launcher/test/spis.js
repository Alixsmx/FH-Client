// Wpisuje do mod/wersje.json, który plik moda pasuje do której wersji gry. Zakresy bierze z mod/build.gradle.
const fs = require('fs'), path = require('path'), d = path.join(__dirname, '..', 'mod'), w = {};
for (const [, mc, od, doo] of fs.readFileSync(path.join(d, '..', '..', 'mod', 'build.gradle'), 'utf8').matchAll(/'([\d.]+)'\s*: \['[\d.]+', '([\d.]+)', '([\d.]+)'(?:, '[\d.]+')*\]/g)) {
  const p = `fhclient-${mc}.jar`; if (!fs.existsSync(path.join(d, p))) continue;
  const nr = v => +(v.split('.')[2] ?? 0); for (let i = nr(od); i <= nr(doo); i++) w[i ? '1.21.' + i : '1.21'] = p;
}
if (!Object.keys(w).length && fs.existsSync(d) && fs.readdirSync(d).some(n => n.endsWith('.jar'))) throw new Error('Są pliki moda, ale nie pasują do żadnej wersji z build.gradle'); // launcher bez moda nie może się zbudować
fs.writeFileSync(path.join(d, 'wersje.json'), JSON.stringify(w, null, 1));
