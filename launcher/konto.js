// Logowanie Microsoft: otwiera się Twoja przeglądarka, hasła FH Client nigdy nie widzi. Potem Xbox, a na końcu konto Minecraft.
const http = require('http'), crypto = require('crypto');
const MS = 'https://login.microsoftonline.com/consumers/oauth2/v2.0', MC = 'https://api.minecraftservices.com', ZAKRES = 'XboxLive.signin offline_access';
const XSTS = { 2148916227: 'To konto Xbox jest zablokowane', 2148916233: 'To konto nie ma jeszcze profilu Xbox. Załóż go na xbox.com i spróbuj ponownie', 2148916235: 'Xbox nie działa w kraju tego konta', 2148916236: 'To konto wymaga potwierdzenia wieku na xbox.com', 2148916237: 'To konto wymaga potwierdzenia wieku na xbox.com', 2148916238: 'Konto dziecka musi być dodane do rodziny Microsoft przez dorosłego' };

/** schowek: { czytaj(), zapisz(tekst|null) } z szyfrowaniem systemu. otworz(url): otwiera przeglądarkę. */
function konto({ clientId, schowek, otworz, pobierz = fetch, adresy = {} }) {
  const A = { ms: MS, xbl: 'https://user.auth.xboxlive.com/user/authenticate', xsts: 'https://xsts.auth.xboxlive.com/xsts/authorize', mc: MC, ...adresy };
  let s = null, serwer = null, odnawianie = null; try { s = JSON.parse(schowek.czytaj()); } catch {}
  const zapisz = () => schowek.zapisz(s ? JSON.stringify(s) : null);
  async function pytaj(url, o = {}) { const r = await pobierz(url, { ...o, signal: AbortSignal.timeout(20000) }), t = await r.text(); let d = {}; try { d = JSON.parse(t); } catch {} return { ok: r.ok, kod: r.status, d }; }
  const post = (url, dane, h = {}) => pytaj(url, { method: 'POST', headers: { 'Content-Type': 'application/json', Accept: 'application/json', ...h }, body: JSON.stringify(dane) }), form = (url, dane) => pytaj(url, { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body: new URLSearchParams(dane) });

  async function minecraft(ms) {
    const x = await post(A.xbl, { Properties: { AuthMethod: 'RPS', SiteName: 'user.auth.xboxlive.com', RpsTicket: 'd=' + ms.access_token }, RelyingParty: 'http://auth.xboxlive.com', TokenType: 'JWT' }); if (!x.ok) throw new Error('Xbox nie przyjął logowania, spróbuj ponownie');
    const y = await post(A.xsts, { Properties: { SandboxId: 'RETAIL', UserTokens: [x.d.Token] }, RelyingParty: 'rp://api.minecraftservices.com/', TokenType: 'JWT' }); if (!y.ok) throw new Error(XSTS[y.d.XErr] ?? 'Xbox odmówił dostępu do Minecrafta');
    const m = await post(A.mc + '/authentication/login_with_xbox', { identityToken: `XBL3.0 x=${y.d.DisplayClaims.xui[0].uhs};${y.d.Token}` });
    if (m.kod === 403 && /app registration/i.test(m.d.errorMessage ?? '')) throw new Error('CZEKA_NA_ZGODE'); if (!m.ok) throw new Error(m.kod === 429 ? 'Za dużo prób logowania, odczekaj minutę' : 'Minecraft nie przyjął logowania, spróbuj ponownie');
    const p = await pytaj(A.mc + '/minecraft/profile', { headers: { Authorization: 'Bearer ' + m.d.access_token } }); if (p.kod === 404) throw new Error('To konto nie ma kupionego Minecrafta: Java Edition'); if (!p.ok) throw new Error('Nie udało się wczytać profilu Minecrafta');
    s = { odnow: ms.refresh_token, token: m.d.access_token, do: Date.now() + (m.d.expires_in - 600) * 1000, id: p.d.id, nazwa: p.d.name }; zapisz(); return publiczne();
  }
  const publiczne = () => s && { id: s.id, nazwa: s.nazwa };

  function przerwij() { serwer?.close(); serwer = null; }
  async function zaloguj() {
    if (!clientId) throw new Error('CZEKA_NA_ZGODE'); przerwij();
    const v = crypto.randomBytes(48).toString('base64url'), stan = crypto.randomBytes(16).toString('hex');
    const { kod, adres } = await new Promise((ok, zle) => {
      const h = http.createServer((q, r) => {
        const u = new URL(q.url, 'http://localhost'); if (u.pathname !== '/') { r.writeHead(404); return r.end(); }
        const dobrze = u.searchParams.get('state') === stan && u.searchParams.get('code'); r.writeHead(200, { 'Content-Type': 'text/html;charset=utf-8', Connection: 'close' }); r.end(`<!DOCTYPE html><meta charset="utf-8"><title>FH Client</title><body style="background:#0e0e10;color:#fff;font:600 22px system-ui;display:grid;place-content:center;height:100vh;margin:0;text-align:center">${dobrze ? 'Gotowe! Wróć do FH Client, tę kartę możesz zamknąć.' : 'Logowanie przerwane. Wróć do FH Client i spróbuj ponownie.'}`);
        if (u.searchParams.get('state') !== stan) return; h.close(); clearTimeout(z); dobrze ? ok({ kod: dobrze, adres: a }) : zle(new Error('Logowanie przerwane'));
      }), z = setTimeout(() => { h.close(); zle(new Error('Minął czas na zalogowanie, spróbuj ponownie')); }, 300000); let a; h.on('error', zle); h.on('close', () => { clearTimeout(z); zle(new Error('Logowanie przerwane')); });
      h.listen(0, '127.0.0.1', () => { a = `http://localhost:${h.address().port}`; serwer = h; otworz(`${A.ms}/authorize?${new URLSearchParams({ client_id: clientId, response_type: 'code', redirect_uri: a, scope: ZAKRES, state: stan, prompt: 'select_account', code_challenge_method: 'S256', code_challenge: crypto.createHash('sha256').update(v).digest('base64url') })}`); });
    });
    const t = await form(A.ms + '/token', { client_id: clientId, grant_type: 'authorization_code', code: kod, redirect_uri: adres, code_verifier: v, scope: ZAKRES }); if (!t.ok) throw new Error('Microsoft nie dokończył logowania, spróbuj ponownie'); return minecraft(t.d);
  }
  /** Zwraca ważne konto, w razie potrzeby odświeża je po cichu. */
  async function aktualne() {
    if (!s) return null; if (Date.now() < s.do) return s;
    return odnawianie ??= (async () => { const t = await form(A.ms + '/token', { client_id: clientId, grant_type: 'refresh_token', refresh_token: s.odnow, scope: ZAKRES }); if (!t.ok) { if (t.d.error === 'invalid_grant') wyloguj(); throw new Error('Zaloguj się ponownie'); } await minecraft({ refresh_token: s.odnow, ...t.d }); return s; })().finally(() => odnawianie = null);
  }
  function wyloguj() { s = null; zapisz(); }
  async function skin(png, smukly) {
    const k = await aktualne(); if (!k) throw new Error('Najpierw zaloguj się'); const f = new FormData(); f.append('variant', smukly ? 'slim' : 'classic'); f.append('file', new Blob([png], { type: 'image/png' }), 'skin.png');
    const r = await pytaj(A.mc + '/minecraft/profile/skins', { method: 'POST', headers: { Authorization: 'Bearer ' + k.token }, body: f }); if (!r.ok) throw new Error(r.kod === 429 ? 'Za szybko zmieniasz skiny, odczekaj chwilę' : 'Minecraft nie przyjął tego skina');
  }
  return { zaloguj, przerwij, wyloguj, aktualne, publiczne, skin, gotowe: () => !!clientId };
}
module.exports = { konto };
