// Zgłoszenie błędu z launchera. Zanim log wyjdzie z komputera, znika z niego wszystko, co prywatne. Gracz widzi dokładnie to, co wysyła.
const os = require('os');
/** Drugi adres to ta sama usługa, zanim główny zostanie opublikowany. */
const USLUGI = process.env.FH_ZGLOSZENIA ? [process.env.FH_ZGLOSZENIA] : ['https://fhclient.netlify.app/zgloszenie', 'https://agent-6b3476551069194de5d296bc--fhclient.netlify.app/zgloszenie'], LIMIT = 60000;
const doslownie = t => t.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
/** Usuwa czat, konto, klucze, adresy serwerów i nazwę użytkownika Windowsa. Zostawia koniec logu, bo tam jest błąd. */
function oczyscLog(log, { dom = os.homedir(), kto = os.userInfo().username, nick = '' } = {}) {
  let t = String(log ?? '').split(/\r?\n/).filter(w => !/\[CHAT\]|Setting user|Session ID|accessToken|--uuid|--xuid|--clientId/i.test(w)).join('\n');
  for (const d of [dom, dom.replace(/\\/g, '/'), dom.replace(/\\/g, '\\\\')]) if (d.length > 3) t = t.replace(new RegExp(doslownie(d), 'gi'), '~');
  t = t.replace(/([\\/]Users[\\/]+)[^\\/\s"']+/gi, '$1gracz').replace(/(\/home\/)[^/\s"']+/g, '$1gracz');
  if (kto.length > 2) t = t.replace(new RegExp(`(?<![\\p{L}\\p{N}_])${doslownie(kto)}(?![\\p{L}\\p{N}_])`, 'giu'), 'gracz');
  if (nick.length > 2) t = t.replace(new RegExp(`(?<![\\p{L}\\p{N}_])${doslownie(nick)}(?![\\p{L}\\p{N}_])`, 'giu'), 'Nick');
  t = t.replace(/(Connecting to )\S+/g, '$1[serwer]').replace(/\beyJ[\w-]+(\.[\w-]+)*/g, '[klucz]').replace(/\b[\w.+-]+@[\w-]+\.[\w.]+\b/g, m => /^[\w.+-]+@[\w-]+\.(com|pl|net|org|eu)$/i.test(m) ? '[mail]' : m)
    .replace(/(?<![\d.+-])(?:\d{1,3}\.){3}\d{1,3}(?=:\d+)/g, '[ip]').replace(/\/(?:\d{1,3}\.){3}\d{1,3}/g, '/[ip]').replace(/\b[0-9a-f]{8}-?[0-9a-f]{4}-?[0-9a-f]{4}-?[0-9a-f]{4}-?[0-9a-f]{12}\b/gi, '[numer]').replace(/((?:token|secret|password|haslo|klucz)["']?\s*[=:]\s*["']?)[^\s"',}]+/gi, '$1[klucz]');
  return t.length > LIMIT ? t.slice(t.indexOf('\n', t.length - LIMIT) + 1) : t;
}
async function zglos({ opis, kontakt, log, dane }, pobierz = fetch) {
  const o = String(opis ?? '').trim(); if (o.length < 10) throw new Error('Napisz w jednym zdaniu, co się stało');
  let r; try { for (const u of USLUGI) { r = await pobierz(u, { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ opis: o.slice(0, 1500), kontakt: String(kontakt ?? '').trim().slice(0, 60), log: String(log ?? '').slice(-LIMIT), dane }), signal: AbortSignal.timeout(20000) }); if (r.status !== 404 && r.status !== 405) break; } } catch { throw new Error('Brak połączenia, spróbuj za chwilę'); }
  const w = await r.json().catch(() => ({})); if (!r.ok) throw new Error(w.blad ?? (r.status === 429 ? 'Za dużo zgłoszeń naraz, spróbuj za kilka minut' : 'Zgłoszenia chwilowo nie działają. Napisz na Discordzie FH Client.')); return w.numer;
}
module.exports = { oczyscLog, zglos };
