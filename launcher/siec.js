// Otwieranie portu w domowym routerze (UPnP), żeby na serwer bez moda e4mc dało się wejść z internetu. Rozmawiamy tylko z urządzeniem w sieci domowej.
const dgram = require('dgram'), http = require('http'), os = require('os');
const prywatny = ip => /^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/.test(ip), wspolny = ip => prywatny(ip) || /^100\.(6[4-9]|[7-9]\d|1[01]\d|12[0-7])\./.test(ip);
const lokalne = () => Object.values(os.networkInterfaces()).flat().filter(i => i?.family === 'IPv4' && !i.internal && prywatny(i.address)).map(i => i.address);
const zapytaj = (url, o = {}, tresc) => new Promise((ok, zle) => { const u = new URL(url); if (u.protocol !== 'http:' || !(prywatny(u.hostname) || o.test)) return zle(new Error('Zły adres routera')); const r = http.request(u, { method: tresc ? 'POST' : 'GET', headers: o.headers, timeout: 5000 }, x => { let t = ''; x.setEncoding('utf8'); x.on('data', d => { t += d; if (t.length > 500000) r.destroy(new Error('Za długa odpowiedź')); }); x.on('end', () => x.statusCode < 300 ? ok(t) : zle(Object.assign(new Error('Router odpowiedział ' + x.statusCode), { tresc: t }))); }); r.on('timeout', () => r.destroy(new Error('Router nie odpowiada'))); r.on('error', zle); r.end(tresc); });
const pole = (t, n) => new RegExp(`<(?:\\w+:)?${n}[^>]*>([^<]*)<`, 'i').exec(t)?.[1]?.trim();

/** Szuka routera przez 3 sekundy. */
const znajdz = () => new Promise(ok => {
  const s = dgram.createSocket('udp4'), byly = new Set(), koniec = x => { clearTimeout(z); try { s.close(); } catch {} ok(x); }, z = setTimeout(() => koniec(null), 3000);
  s.on('error', () => koniec(null)); s.on('message', async m => { const l = /^location:\s*(\S+)/im.exec(m.toString())?.[1]; if (!l || byly.has(l)) return; byly.add(l); const u = await usluga(l).catch(() => null); if (u) koniec(u); });
  s.bind(0, () => { for (const st of ['urn:schemas-upnp-org:device:InternetGatewayDevice:1', 'urn:schemas-upnp-org:service:WANIPConnection:1', 'urn:schemas-upnp-org:device:InternetGatewayDevice:2']) s.send(`M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: "ssdp:discover"\r\nMX: 2\r\nST: ${st}\r\n\r\n`, 1900, '239.255.255.250'); });
});
async function usluga(l, o) { const t = await zapytaj(l, o); for (const m of t.matchAll(/<service>([\s\S]*?)<\/service>/gi)) { const typ = pole(m[1], 'serviceType'); if (/WAN(IP|PPP)Connection/.test(typ ?? '')) return { typ, url: new URL(pole(m[1], 'controlURL'), l).href, o }; } return null; }
const mydlo = (u, akcja, pola) => zapytaj(u.url, { ...u.o, headers: { 'Content-Type': 'text/xml; charset="utf-8"', SOAPAction: `"${u.typ}#${akcja}"` } }, `<?xml version="1.0"?><s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/"><s:Body><u:${akcja} xmlns:u="${u.typ}">${Object.entries(pola).map(([k, v]) => `<${k}>${v}</${k}>`).join('')}</u:${akcja}></s:Body></s:Envelope>`);

/** Otwiera port i zwraca adres z internetu. Rzuca błąd ze zdaniem dla gracza, gdy router na to nie pozwala. */
async function otworzPort(port, { szukaj = znajdz, moj = lokalne } = {}) {
  const u = await szukaj(); if (!u) throw new Error('Router nie ma włączonego UPnP, więc portu nie da się otworzyć automatycznie'); const ip = moj().find(a => a.split('.').slice(0, 3).join('.') === new URL(u.url).hostname.split('.').slice(0, 3).join('.')) ?? moj()[0];
  await mydlo(u, 'AddPortMapping', { NewRemoteHost: '', NewExternalPort: port, NewProtocol: 'TCP', NewInternalPort: port, NewInternalClient: ip, NewEnabled: 1, NewPortMappingDescription: 'FH Client', NewLeaseDuration: 0 }).catch(() => { throw new Error('Router odmówił otwarcia portu ' + port); });
  const pub = pole(await mydlo(u, 'GetExternalIPAddress', {}), 'NewExternalIPAddress'); if (!pub || wspolny(pub)) { await zamknij(u, port); throw new Error('Twój dostawca internetu daje wspólny adres, więc z zewnątrz nikt nie wejdzie. Wybierz serwer Fabric, NeoForge albo Forge z adresem dla znajomych'); }
  return { adres: pub + (port === 25565 ? '' : ':' + port), zamknij: () => zamknij(u, port) };
}
const zamknij = (u, port) => mydlo(u, 'DeletePortMapping', { NewRemoteHost: '', NewExternalPort: port, NewProtocol: 'TCP' }).catch(() => {});
module.exports = { otworzPort, usluga, lokalne };
