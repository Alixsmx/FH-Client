import { getStore } from "@netlify/blobs";
import type { Config } from "@netlify/functions";

// Ranking FPS z testu w FH Client. Jeden wynik na gracza. Nick potwierdza Mojang tym samym sposobem, co przy wejściu na serwer Minecrafta.
const MAKS = 200;
const tekst = (v: unknown, n: number) => (typeof v === "string" ? v.replace(/[\u0000-\u001f\u007f<>]/g, " ").trim().slice(0, n) : "");
const liczba = (v: unknown, a: number, b: number) => (Number.isFinite(v) ? Math.max(a, Math.min(b, Math.round(v as number))) : a);
const odp = (d: unknown, status = 200, pamiec = "no-store") => Response.json(d, { status, headers: { "cache-control": pamiec, "access-control-allow-origin": "*" } });

export default async (req: Request) => {
  const sklep = getStore({ name: "ranking", consistency: "strong" });
  if (req.method === "GET") return odp({ lista: (await sklep.get("top", { type: "json" })) ?? [] }, 200, "public, max-age=15");

  const tresc = await req.text();
  if (tresc.length > 4000) return odp({ blad: "Za dużo danych" }, 413);
  let d: any;
  try { d = JSON.parse(tresc); } catch { return odp({ blad: "Zły format" }, 400); }
  if (!/^\w{2,16}$/.test(d?.nick) || !/^[0-9a-f]{20,40}$/.test(d?.kod)) return odp({ blad: "Zły nick lub kod" }, 400);
  const m = await fetch(`https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${d.nick}&serverId=${d.kod}`, { signal: AbortSignal.timeout(8000) }).catch(() => null);
  const kto = m?.status === 200 ? await m.json().catch(() => null) : null;
  if (!kto?.id || !/^[0-9a-f]{32}$/.test(kto.id)) return odp({ blad: "Mojang nie potwierdził tego konta" }, 403);
  const wpis = d.usun === true ? null : { nick: tekst(kto.name, 16), uuid: kto.id, fps: liczba(d.fps, 1, 9999), zysk: liczba(d.zysk, -99, 999), najlepszy: liczba(d.najlepszy, 1, 9999), minimum: liczba(d.minimum, 0, 9999), gpu: tekst(d.gpu, 60), cpu: tekst(d.cpu, 60), ram: tekst(d.ram, 40), mc: tekst(d.mc, 12), kiedy: Date.now() };

  for (let i = 0; i < 5; i++) {
    const w = await sklep.getWithMetadata("top", { type: "json" });
    const lista = ((w?.data as any[]) ?? []).filter((x) => x.uuid !== kto.id);
    if (wpis) lista.push(wpis);
    lista.sort((a, b) => b.fps - a.fps);
    const { modified } = await sklep.setJSON("top", lista.slice(0, MAKS), w ? { onlyIfMatch: w.etag } : { onlyIfNew: true });
    if (modified) return odp({ ok: true, miejsce: wpis ? lista.findIndex((x) => x.uuid === kto.id) + 1 : null });
  }
  return odp({ blad: "Spróbuj ponownie" }, 503);
};

export const config: Config = {
  path: "/ranking",
  method: ["GET", "PUT"],
  rateLimit: { action: "rate_limit", aggregateBy: "ip", windowSize: 60, windowLimit: 60 },
};
