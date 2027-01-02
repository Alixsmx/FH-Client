// Nazwy serwerów: "Alix.FHclient" prowadzi do obecnego adresu e4mc i listy modów. Pamięta je mała usługa z folderu nazwy/.
const USLUGA = process.env.FH_NAZWY ?? 'https://fhclient.netlify.app/s/', KONIEC = '.FHclient';
/** "Serwer Łukasza" -> "Serwer-Lukasza": tylko litery, cyfry i kreski, wielkość liter zostaje. */
const slug = t => String(t ?? '').replace(/\s*\.\s*fh\s*client\s*$/i, '').replace(/[łŁ]/g, c => c === 'ł' ? 'l' : 'L').normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^A-Za-z0-9]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 24).replace(/-+$/, '');
const adres = n => n + KONIEC;

function nazwy({ pobierz = fetch } = {}) {
  const pytaj = async (n, o = {}) => {
    let r; for (let i = 0; !r; i++) try { r = await pobierz(USLUGA + encodeURIComponent(n.toLowerCase()), { ...o, signal: AbortSignal.timeout(12000) }); } catch { if (i > 1) throw new Error('Usługa nazw nie odpowiada, sprawdź internet'); await new Promise(r => setTimeout(r, 800)); }
    const d = await r.json().catch(() => ({})); if (r.ok) return d; const e = new Error(d.blad ?? 'Usługa nazw odpowiedziała ' + r.status); e.status = r.status; throw e;
  };
  return {
    znajdz: n => pytaj(slug(n)).catch(e => { throw e.status === 404 ? new Error(`Nie ma serwera ${adres(slug(n))}`) : e; }),
    async zapisz(d) { for (let i = 0; ; i++) try { return await pytaj(d.nazwa, { method: 'PUT', headers: { 'content-type': 'application/json' }, body: JSON.stringify(d) }); } catch (e) { if (e.status !== 503 || i > 2) throw e; await new Promise(r => setTimeout(r, 400)); } },
  };
}
module.exports = { nazwy, slug, adres };
