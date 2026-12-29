import { getStore } from "@netlify/blobs";
import { createHash, timingSafeEqual } from "node:crypto";
import type { Config, Context } from "@netlify/functions";

// Nazwy serwerów FH Client: "Alix.FHclient" -> obecny adres e4mc i lista modów. Nazwa należy do tego, kto ma jej klucz.
const NAZWA = /^[a-z0-9](?:[a-z0-9-]{0,22}[a-z0-9])?$/, ADRES = /^[a-z0-9-]+\.[a-z0-9-]+\.e4mc\.link$/, POL_ROKU = 180 * 864e5;
const tekst = (v: unknown, n: number) => (typeof v === "string" ? v.replace(/[\u0000-\u001f\u007f]/g, " ").slice(0, n) : "");
const skrot = (k: string) => createHash("sha256").update(k).digest("hex");
const rowne = (a: string, b: string) => a.length === b.length && timingSafeEqual(Buffer.from(a), Buffer.from(b));
const odp = (d: unknown, status = 200) => Response.json(d, { status, headers: { "cache-control": "no-store" } });

function mod(m: any) {
  let url: string | null = null;
  try { const u = new URL(m.url); if (u.protocol === "https:" && u.host === "cdn.modrinth.com" && !u.username) url = u.href.slice(0, 400); } catch {}
  const sha512 = /^[0-9a-f]{128}$/.test(m?.sha512) ? m.sha512 : null;
  return { projekt: tekst(m?.projekt, 20), wersja: tekst(m?.wersja, 20), id: tekst(m?.id, 64), nazwa: tekst(m?.nazwa, 80), plik: /^[\w.+()\[\] -]{1,120}\.jar$/.test(m?.plik) ? m.plik : null, url: sha512 ? url : null, sha512 };
}

export default async (req: Request, context: Context) => {
  const nazwa = String(context.params.nazwa ?? "").toLowerCase();
  if (!NAZWA.test(nazwa)) return odp({ blad: "Zła nazwa" }, 400);
  const sklep = getStore({ name: "serwery", consistency: "strong" });
  const w = await sklep.getWithMetadata(nazwa, { type: "json" });
  const jest = w && Date.now() - w.data.kiedy < POL_ROKU ? w.data : null;

  if (req.method === "GET") {
    if (!jest) return odp({ blad: "Nie ma takiego serwera" }, 404);
    const { klucz, ...reszta } = jest;
    return odp(reszta);
  }

  const tresc = await req.text();
  if (tresc.length > 120_000) return odp({ blad: "Za dużo danych" }, 413);
  let d: any;
  try { d = JSON.parse(tresc); } catch { return odp({ blad: "Zły format" }, 400); }
  if (typeof d?.klucz !== "string" || d.klucz.length < 32 || d.klucz.length > 128) return odp({ blad: "Brak klucza" }, 400);
  const klucz = skrot(d.klucz);
  if (jest && !rowne(jest.klucz, klucz)) return odp({ blad: "Ta nazwa jest zajęta" }, 409);
  if (d.adres != null && !ADRES.test(d.adres)) return odp({ blad: "Zły adres" }, 400);

  const pokaz = String(d.nazwa ?? "").toLowerCase() === nazwa ? d.nazwa : nazwa;
  const nowe = { nazwa: pokaz, adres: d.adres ?? null, mc: tekst(d.mc, 40), mody: (Array.isArray(d.mody) ? d.mody : []).slice(0, 150).map(mod), kiedy: Date.now(), klucz };
  const { modified } = await sklep.setJSON(nazwa, nowe, w ? { onlyIfMatch: w.etag } : { onlyIfNew: true });
  if (!modified) return odp({ blad: "Spróbuj ponownie" }, 503);
  return odp({ ok: true });
};

export const config: Config = {
  path: "/s/:nazwa",
  method: ["GET", "PUT"],
  rateLimit: { action: "rate_limit", aggregateBy: "ip", windowSize: 60, windowLimit: 60 },
};
