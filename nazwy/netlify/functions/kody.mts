import { getStore } from "@netlify/blobs";
import { createHash, createPublicKey, randomBytes, verify } from "node:crypto";
import type { Config } from "@netlify/functions";

// Jednorazowe kody do zakładki Cheaty i bany na FH Client. Polecenia przyjmujemy tylko od bota: podpisuje je kluczem, którego tu nie ma.
const BOT = createPublicKey({ key: Buffer.from("MCowBQYDK2VwAyEA6whfpMzNFT2QUv96ANl+1jAysUJRJsDYwT17XNeCiDE=", "base64"), format: "der", type: "spki" });
const UUID = /^[0-9a-f]{32}$/, SKROT = /^[0-9a-f]{64}$/;
const odp = (d: unknown, status = 200) => Response.json(d, { status, headers: { "cache-control": "no-store" } });
const tekst = (v: unknown, n: number) => (typeof v === "string" ? v.replace(/[\u0000-\u001f\u007f<>`]/g, " ").trim().slice(0, n) : "");
const skrot = (s: string) => createHash("sha256").update(s).digest("hex");
const sklep = () => getStore({ name: "kody", consistency: "strong" });

/** Zmienia wpis bez gubienia zmian, które przyszły w tej samej chwili. `f` zwraca nowy wpis albo null, gdy nie ma czego zmieniać. */
async function zmien(klucz: string, f: (x: any) => any) {
  const s = sklep();
  for (let i = 0; i < 5; i++) {
    const w = await s.getWithMetadata(klucz, { type: "json" }), n = f(w?.data ?? null);
    if (!n) return null;
    if ((await s.setJSON(klucz, n, w ? { onlyIfMatch: w.etag } : { onlyIfNew: true })).modified) return n;
  }
  throw new Error("Spróbuj ponownie");
}
const zdarzenie = (d: object) => sklep().setJSON(`a/${Date.now()}-${randomBytes(4).toString("hex")}`, { ...d, kiedy: Date.now() });
async function wszystko(prefix: string) {
  const s = sklep(), { blobs } = await s.list({ prefix });
  return (await Promise.all(blobs.slice(-200).map(async (b) => ({ id: b.key.slice(prefix.length), ...((await s.get(b.key, { type: "json" })) as object) })))) as any[];
}

async function wejdz(d: any) {
  if (!/^\w{2,16}$/.test(d.nick) || !/^[0-9a-f]{20,40}$/.test(d.mojang)) return odp({ blad: "Zły nick" }, 400);
  const m = await fetch(`https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${d.nick}&serverId=${d.mojang}`, { signal: AbortSignal.timeout(8000) }).catch(() => null);
  const kto: any = m?.status === 200 ? await m.json().catch(() => null) : null;
  if (!UUID.test(kto?.id)) return odp({ blad: "Mojang nie potwierdził tego konta" }, 403);
  const jest: any = await sklep().get(`g/${kto.id}`, { type: "json" }), klucz = randomBytes(24).toString("hex"), nick = tekst(kto.name, 16);
  if (jest?.ban) return odp({ blad: "Masz bana na FH Client" }, 403);
  let kod = "";
  if (!jest?.aktywny) {
    if (!/^[A-Z0-9]{12}$/.test(d.kod)) return odp({ blad: "Wpisz kod" }, 400);
    kod = skrot(d.kod);
    const zuzyty = await zmien(`k/${kod}`, (k) => (k && !k.uzyl ? { ...k, uzyl: { uuid: kto.id, nick, kiedy: Date.now() } } : null));
    if (!zuzyty) return odp({ blad: "Ten kod nie istnieje albo ktoś go już użył" }, 403);
  }
  let ban = false;
  await zmien(`g/${kto.id}`, (g) => { ban = !!g?.ban; return ban ? null : { ...g, nick, aktywny: true, kiedy: g?.aktywny ? g.kiedy : Date.now(), kod: kod || g?.kod, klucze: [...(g?.klucze ?? []), skrot(klucz)].slice(-8) }; });
  if (ban) return odp({ blad: "Masz bana na FH Client" }, 403);
  if (kod) await zdarzenie({ typ: "aktywacja", uuid: kto.id, nick });
  return odp({ ok: true, klucz });
}

async function alarm(d: any) {
  if (!UUID.test(d.uuid) || typeof d.klucz !== "string") return odp({ blad: "Zły format" }, 400);
  const g: any = await sklep().get(`g/${d.uuid}`, { type: "json" });
  if (!g?.klucze?.includes(skrot(d.klucz))) return odp({ blad: "Brak dostępu" }, 403);
  await zdarzenie({ typ: "alarm", uuid: d.uuid, nick: g.nick, serwer: tekst(d.serwer, 80), cheat: tekst(d.cheat, 50), mc: tekst(d.mc, 12) });
  return odp({ ok: true });
}

/** Polecenia bota. */
async function bot(d: any) {
  const s = sklep();
  switch (d.co) {
    case "nowy":
      if (!SKROT.test(d.skrot)) return odp({ blad: "Zły kod" }, 400);
      return (await s.setJSON(`k/${d.skrot}`, { kiedy: Date.now(), notka: tekst(d.notka, 40), uzyl: null }, { onlyIfNew: true })).modified ? odp({ ok: true }) : odp({ blad: "Taki kod już jest" }, 409);
    case "lista": return odp({ gracze: (await wszystko("g/")).map(({ klucze, kod, ...g }) => g), kody: (await wszystko("k/")).filter((k) => !k.uzyl) });
    case "zdarzenia": return odp({ zdarzenia: await wszystko("a/") });
    case "przeczytane": await Promise.all((Array.isArray(d.id) ? d.id : []).slice(0, 200).filter((x: any) => /^\d+-[0-9a-f]{8}$/.test(x)).map((x: string) => s.delete(`a/${x}`))); return odp({ ok: true });
    case "usunKod": if (SKROT.test(d.skrot)) await s.delete(`k/${d.skrot}`); return odp({ ok: true });
    case "cofnij": case "odban": case "ban": {
      let { uuid } = d, nick = "";
      if (!uuid && /^\w{2,16}$/.test(d.nick)) { const r = await fetch(`https://api.mojang.com/users/profiles/minecraft/${d.nick}`, { signal: AbortSignal.timeout(8000) }).catch(() => null), j: any = r?.status === 200 ? await r.json() : null; uuid = j?.id; nick = tekst(j?.name, 16); }
      if (!UUID.test(uuid)) return odp({ blad: "Nie ma takiego gracza" }, 404);
      const n = await zmien(`g/${uuid}`, (g) => (d.co === "ban" ? { nick, ...g, aktywny: false, klucze: [], ban: { powod: tekst(d.powod, 200) || "Złamanie zasad FH Client", kiedy: Date.now() } } : g && { ...g, ...(d.co === "odban" ? { ban: null } : { aktywny: false, klucze: [] }) }));
      return n ? odp({ ok: true, nick: n.nick }) : odp({ blad: "Nie ma takiego gracza" }, 404);
    }
  }
  return odp({ blad: "Nie znam tego polecenia" }, 400);
}

export default async (req: Request) => {
  if (req.method === "GET") {
    const uuid = new URL(req.url).searchParams.get("uuid") ?? "";
    if (!UUID.test(uuid)) return odp({ blad: "Zły gracz" }, 400);
    const g: any = await sklep().get(`g/${uuid}`, { type: "json" });
    return odp({ aktywny: !!g?.aktywny && !g.ban, ban: g?.ban?.powod ?? null });
  }
  const tresc = await req.text();
  if (tresc.length > 20_000) return odp({ blad: "Za dużo danych" }, 413);
  let d: any;
  try { d = JSON.parse(tresc); } catch { return odp({ blad: "Zły format" }, 400); }
  try {
    const podpis = req.headers.get("x-fh-podpis");
    if (podpis) {
      let ok = false; try { ok = verify(null, Buffer.from(tresc), BOT, Buffer.from(podpis, "base64")); } catch {}
      return ok && Math.abs(Date.now() - d?.czas) < 120_000 ? await bot(d) : odp({ blad: "Zły podpis" }, 403);
    }
    return d?.co === "wejdz" ? await wejdz(d) : d?.co === "alarm" ? await alarm(d) : odp({ blad: "Nie znam tego polecenia" }, 400);
  } catch (e: any) { console.error(e); return odp({ blad: "Spróbuj ponownie" }, 503); }
};

export const config: Config = {
  path: "/kody",
  method: ["GET", "PUT"],
  rateLimit: { action: "rate_limit", aggregateBy: "ip", windowSize: 60, windowLimit: 40 },
};
