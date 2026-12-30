import { getStore } from "@netlify/blobs";
import type { Config } from "@netlify/functions";

// Zgłoszenia błędów z FH Client. Każde zostaje w magazynie, a gdy w ustawieniach strony jest FH_DISCORD_WEBHOOK, trafia też na Discorda.
const tekst = (v: unknown, n: number) => (typeof v === "string" ? v.replace(/[\u0000-\u0008\u000b-\u001f\u007f]/g, " ").trim().slice(0, n) : "");
const odp = (d: unknown, status = 200) => Response.json(d, { status, headers: { "cache-control": "no-store" } });

export default async (req: Request) => {
  const tresc = await req.text();
  if (tresc.length > 150000) return odp({ blad: "Za dużo danych" }, 413);
  let d: any;
  try { d = JSON.parse(tresc); } catch { return odp({ blad: "Zły format" }, 400); }
  const opis = tekst(d?.opis, 1500);
  if (opis.length < 10) return odp({ blad: "Napisz w jednym zdaniu, co się stało" }, 400);
  const z = { opis, kontakt: tekst(d.kontakt, 60), log: tekst(d.log, 65000), dane: Object.fromEntries(["fh", "mc", "gpu", "cpu", "ram", "system"].map((k) => [k, tekst(d.dane?.[k], 80)])), kiedy: Date.now() };
  const numer = Date.now().toString(36).toUpperCase().slice(-6);
  await getStore("zgloszenia").setJSON(`${new Date().toISOString().slice(0, 10)}/${numer}`, z);

  const adres = Netlify.env.get("FH_DISCORD_WEBHOOK");
  if (adres?.startsWith("https://discord.com/api/webhooks/")) {
    const pole = (name: string, value: string, inline = true) => (value ? [{ name, value: value.replace(/([*_`~|>\\])/g, "\\$1"), inline }] : []);
    const f = new FormData();
    f.set("payload_json", JSON.stringify({ username: "FH Client", allowed_mentions: { parse: [] }, embeds: [{ title: `Zgłoszenie ${numer}`, description: opis.replace(/([*_`~|>\\])/g, "\\$1"), color: 0xffffff, fields: [...pole("FH Client", z.dane.fh), ...pole("Minecraft", z.dane.mc), ...pole("Karta", z.dane.gpu), ...pole("Procesor", z.dane.cpu), ...pole("RAM", z.dane.ram), ...pole("System", z.dane.system), ...pole("Kontakt", z.kontakt, false)], timestamp: new Date().toISOString() }] }));
    if (z.log) f.set("files[0]", new Blob([z.log], { type: "text/plain" }), `log-${numer}.txt`);
    await fetch(adres, { method: "POST", body: f, signal: AbortSignal.timeout(8000) }).catch(() => null);
  }
  return odp({ ok: true, numer });
};

export const config: Config = {
  path: "/zgloszenie",
  method: ["POST"],
  rateLimit: { action: "rate_limit", aggregateBy: "ip", windowSize: 180, windowLimit: 5 },
};
