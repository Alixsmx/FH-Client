// Usługa graczy FH Client: liczenie komputerów, połączenie z Discordem i zakładka Deweloper dla właściciela.
const fs = require('fs'), path = require('path'), crypto = require('crypto');
const USLUGA = process.env.FH_KODY ?? 'https://fhclient.netlify.app/kody', MOJANG = 'https://sessionserver.mojang.com/session/minecraft/join';

/** konto: { publiczne(), aktualne() } z konto.js. foldery(): foldery wszystkich profili. */
function dev({ dom, konto, foldery, wersja, pobierz = fetch, licz = true }) {
  let klucz = null, czyj = null;
  async function pytaj(dane) { const r = await pobierz(USLUGA, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(dane), signal: AbortSignal.timeout(20000) }), d = await r.json().catch(() => null); if (!r.ok || !d) throw Object.assign(new Error(d?.blad ?? 'Usługa FH Client teraz nie odpowiada. Spróbuj za chwilę.'), { kod: r.status }); return d; }
  /** Losowy numer tego komputera. Zostaje po ponownej instalacji, więc trzy pobrania to dalej jeden komputer. */
  function numer() { const f = path.join(dom, 'komputer.txt'); try { const n = fs.readFileSync(f, 'utf8').trim(); if (/^[0-9a-f]{32}$/.test(n)) return n; } catch {} const n = crypto.randomBytes(16).toString('hex'); fs.writeFileSync(f, n); return n; }
  /** Klucz tego komputera. Dzięki niemu Discorda połączysz bez logowania do Minecrafta. */
  function sekret() { const f = path.join(dom, 'komputer-klucz.txt'); try { const n = fs.readFileSync(f, 'utf8').trim(); if (/^[0-9a-f]{64}$/.test(n)) return n; } catch {} const n = crypto.randomBytes(32).toString('hex'); fs.writeFileSync(f, n, { mode: 0o600 }); return n; }
  const komp = () => ({ id: numer(), sekret: sekret() });
  /** Kto nie loguje się w launcherze, tylko w oficjalnym, ma konto potwierdzone przez samą grę. */
  const zGry = () => foldery().map(f => { const p = path.join(f, 'config', 'fhclient-konto.json'); try { const g = JSON.parse(fs.readFileSync(p, 'utf8')); return /^[0-9a-f]{32}$/.test(g.uuid) && typeof g.klucz === 'string' ? { ...g, t: fs.statSync(p).mtimeMs } : null; } catch { return null; } }).filter(Boolean).sort((a, b) => b.t - a.t)[0] ?? null;
  /** Raz na włączenie launchera. Zwraca, czy zalogowane konto należy do właściciela. */
  async function witaj() { if (!licz) return { wlasciciel: false, dc: false }; const k = konto.publiczne(), g = zGry(), uuid = k?.id.replaceAll('-', '') ?? g?.uuid; return pytaj({ co: 'instalacja', ...komp(), ...(uuid ? { uuid } : {}), ...(g?.uuid === uuid && g ? { klucz: g.klucz } : {}) }); }
  /** Mojang potwierdza konto tak samo jak przy wejściu na serwer. Token trafia tylko do Mojanga. */
  async function wejdz() {
    const k = await konto.aktualne(); if (!k) { const g = zGry(); if (!g) throw new Error('Zaloguj się kontem Microsoft albo włącz raz grę przez FH Client'); return { uuid: g.uuid, klucz: g.klucz }; } const uuid = k.id.replaceAll('-', ''); if (klucz && czyj === uuid) return { uuid, klucz };
    const m = crypto.randomBytes(20).toString('hex'), r = await pobierz(MOJANG, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ accessToken: k.token, selectedProfile: uuid, serverId: m }), signal: AbortSignal.timeout(20000) }); if (!r.ok) throw new Error('Mojang nie potwierdził konta. Zaloguj się ponownie.');
    const d = await pytaj({ co: 'start', nick: k.nazwa, mojang: m, fh: wersja, gdzie: 'launcher' }); klucz = d.klucz; czyj = uuid; return { uuid, klucz };
  }
  /** Wystarczy potwierdzone konto Minecraft albo komputer połączony z Discordem. Gdy klucz konta wygasł, potwierdzamy je jeszcze raz. */
  const kto = async () => { try { return { ...komp(), ...await wejdz() }; } catch { return komp(); } };
  async function moje(dane) { try { return await pytaj({ ...dane, ...await kto() }); } catch (e) { if (e.kod !== 403 || !klucz) throw e; klucz = null; return pytaj({ ...dane, ...await kto() }); } }
  const plik = f => path.join(f, 'config', 'fhclient-cheaty.json'), czytaj = f => { try { return JSON.parse(fs.readFileSync(plik(f), 'utf8')); } catch { return null; } };
  return {
    witaj, ustWyslij: async u => (await pytaj({ co: 'ustawienia', ...komp(), dane: u })).kod,
    ustPobierz: async kod => { const k = String(kod ?? '').toUpperCase().replace(/[^A-Z0-9]/g, ''); if (k.length !== 10) throw new Error('Kod ustawień ma 10 znaków'); const r = await pobierz(`${USLUGA}?ustawienia=${k}`, { signal: AbortSignal.timeout(20000) }), d = await r.json().catch(() => null); if (!r.ok || !d?.fh) throw new Error(d?.blad ?? 'Usługa FH Client teraz nie odpowiada. Spróbuj za chwilę.'); return d; },
    kodDc: async () => (await moje({ co: 'kodDc' })).kod, zadanie: (zadanie, d = {}) => moje({ ...d, co: 'dev', zadanie }),
    ukryte: () => foldery().some(f => czytaj(f)?.ukryte === true),
    pokaz: () => { for (const f of foldery()) { const o = czytaj(f); if (o?.ukryte) fs.writeFileSync(plik(f), JSON.stringify({ ...o, ukryte: false })); } },
  };
}
module.exports = { dev };
