import { getStore } from "@netlify/blobs";
import { createHash, createPublicKey, randomBytes, verify } from "node:crypto";
import type { Config } from "@netlify/functions";

// Gracze FH Client: znaczki przy nickach, statystyki dla właściciela, połączenie z Discordem, jednorazowe kody dostępu i bany. Polecenia przyjmujemy tylko od bota: podpisuje je kluczem, którego tu nie ma.
const BOT = createPublicKey({ key: Buffer.from("MCowBQYDK2VwAyEA6whfpMzNFT2QUv96ANl+1jAysUJRJsDYwT17XNeCiDE=", "base64"), format: "der", type: "spki" });
const UUID = /^[0-9a-f]{32}$/, SKROT = /^[0-9a-f]{64}$/;
// Konto właściciela (Alixfight). Po numerze konta, bo nick można zmienić, a wolny nick może zająć ktoś inny.
const WLASCICIEL = "689f125c7cd94b1ab7bf6440c58035a5";
const jestWlascicielem = (uuid: string, g: any) => !g?.ban && (uuid === WLASCICIEL || g?.rola === "wlasciciel");
const dzis = (t = Date.now()) => new Date(t).toLocaleDateString("sv", { timeZone: "Europe/Warsaw" });
const ZNAKI = 6, W_GRZE = 25 * 60_000;
const odp = (d: unknown, status = 200) => Response.json(d, { status, headers: { "cache-control": "no-store" } });
const tekst = (v: unknown, n: number) => (typeof v === "string" ? v.replace(/[\u0000-\u001f\u007f<>`]/g, " ").trim().slice(0, n) : "");
const skrot = (s: string) => createHash("sha256").update(s).digest("hex");
/** Adres serwera w jednej postaci: małe litery, bez kropki na końcu i bez domyślnego portu. */
const host = (v: unknown) => { const h = tekst(v, 80).toLowerCase().replace(/:25565$/, "").replace(/\.$/, ""); return /^[a-z0-9_-]+(\.[a-z0-9_-]+)+(:\d{1,5})?$/.test(h) ? h : ""; };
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

/** Nick potwierdza Mojang tym samym sposobem, co przy wejściu na serwer Minecrafta. */
async function konto(d: any) {
  if (!/^\w{2,16}$/.test(d.nick) || !/^[0-9a-f]{20,40}$/.test(d.mojang)) return null;
  const m = await fetch(`https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${d.nick}&serverId=${d.mojang}`, { signal: AbortSignal.timeout(8000) }).catch(() => null);
  const kto: any = m?.status === 200 ? await m.json().catch(() => null) : null;
  return UUID.test(kto?.id) ? { id: kto.id as string, nick: tekst(kto.name, 16) } : null;
}
/** Wejście do gry albo launchera. Klucz potwierdza potem to konto, więc Mojanga pytamy raz na uruchomienie. */
async function start(d: any) {
  const kto = await konto(d); if (!kto) return odp({ blad: "Mojang nie potwierdził tego konta" }, 403);
  const s = sklep(), g: any = await s.get(`g/${kto.id}`, { type: "json" }), klucz = randomBytes(24).toString("hex"), t = Date.now(), gra = d.gdzie === "gra";
  const p = await zmien(`p/${kto.id}`, (p) => ({ od: t, ...p, nick: kto.nick, fh: tekst(d.fh, 12), ...(gra ? { ost: t, mc: tekst(d.mc, 12), starty: (p?.starty ?? 0) + 1 } : {}), klucze: [...(p?.klucze ?? []), skrot(klucz)].slice(-6) }));
  const w = jestWlascicielem(kto.id, g);
  return odp({ klucz, wlasciciel: w, aktywny: !g?.ban && (w || !!g?.aktywny), ban: g?.ban?.powod ?? null, znak: p.znak ?? 0, dc: g?.dcNick ?? null, wydarzenie: await wydarzenie() });
}
async function wydarzenie() { const w: any = await sklep().get("wydarzenie", { type: "json" }); return w && w.do > Date.now() ? w : null; }
const moj = async (d: any) => { if (!UUID.test(d.uuid) || typeof d.klucz !== "string") return null; const p: any = await sklep().get(`p/${d.uuid}`, { type: "json" }); return p?.klucze?.includes(skrot(d.klucz)) ? p : null; };
/** Launcher połączony z Discordem bez logowania do Minecrafta. Komputer potwierdza się własnym losowym kluczem, a rolę zna bot. */
const komputer = async (d: any) => { if (!UUID.test(d.id) || !SKROT.test(d.sekret)) return null; const c: any = await sklep().get(`c/${d.id}`, { type: "json" }); return c?.klucz === skrot(d.sekret) ? c : null; };
/** Jeden komputer to jeden wpis, bez względu na liczbę pobrań. Numer losuje launcher, adresu IP nie zapisujemy. */
async function instalacja(d: any) {
  if (!UUID.test(d.id)) return odp({ blad: "Zły format" }, 400);
  const s = sklep(), t = dzis();
  if ((await s.setJSON(`i/${d.id}`, { od: t }, { onlyIfNew: true })).modified) await s.setJSON(`n/${t}/${d.id}`, 1);
  await s.setJSON(`d/${t}/${d.id}`, 1, { onlyIfNew: true });
  let g: any = UUID.test(d.uuid) ? await s.get(`g/${d.uuid}`, { type: "json" }) : null; const c = await komputer(d);
  // Po pierwszym wejściu do gry konto Minecraft samo dołącza do Discorda połączonego wcześniej w launcherze.
  if (c?.dc && !g?.dc && !(await s.get(`y/${c.dc}`, { type: "json" }))) { const p = await moj(d); if (p) { await s.setJSON(`y/${c.dc}`, d.uuid); g = await zmien(`g/${d.uuid}`, (x) => ({ ...x, nick: p.nick, dc: c.dc, dcNick: c.dcNick, rola: c.rola })); } }
  return odp({ wlasciciel: (UUID.test(d.uuid) && jestWlascicielem(d.uuid, g)) || c?.rola === "wlasciciel", dc: c?.dcNick ?? (g?.dcNick ? "połączone konto" : null) });
}
/** Liczba wpisów na dzień. Dni starsze niż wczoraj zwijamy do jednej liczby, żeby nie trzymać numerów komputerów dłużej, niż trzeba. */
async function dni(co: "n" | "d") {
  const s = sklep(), { blobs } = await s.list({ prefix: `${co}/` }), ile: Record<string, number> = {}, wczoraj = dzis(Date.now() - 864e5);
  for (const b of blobs) { const x = b.key.split("/")[1]; ile[x] = (ile[x] ?? 0) + 1; }
  const suma = (await zmien(`suma/${co}`, (z) => { const w = { ...z }; for (const [x, n] of Object.entries(ile)) if (x < wczoraj && !(x in w)) w[x] = n; return w; })) ?? {};
  await Promise.all(blobs.filter((b) => b.key.split("/")[1] < wczoraj).slice(0, 300).map((b) => s.delete(b.key)));
  return { ...ile, ...suma };
}
/** Ustawienia dla kolegi pod krótkim kodem, na 90 dni. Jeden komputer trzyma najwyżej 10 kodów, starsze znikają. */
async function ustawienia(d: any) {
  const u = d.dane; if (!UUID.test(d.id) || !SKROT.test(d.sekret) || u?.fh !== 1 || typeof u.opcje !== "object" || JSON.stringify(u).length > 50_000) return odp({ blad: "Zły format" }, 400);
  const s = sklep(), kod = Array.from(randomBytes(10), (b) => "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"[b & 31]).join(""); await s.setJSON(`us/${kod}`, { do: Date.now() + 90 * 864e5, dane: { fh: 1, nazwa: tekst(u.nazwa, 40), mc: tekst(u.mc, 12), opcje: u.opcje, hud: u.hud, wyglad: u.wyglad } });
  const k = skrot(d.id + d.sekret), l = await zmien(`ul/${k}`, (x) => ({ l: [...(x?.l ?? []), kod] })); if (l.l.length > 10) { await Promise.all(l.l.slice(0, -10).map((x: string) => s.delete(`us/${x}`))); await s.setJSON(`ul/${k}`, { l: l.l.slice(-10) }); }
  return odp({ kod });
}
async function dev(d: any) {
  const s = sklep();
  const przezKonto = (await moj(d)) && jestWlascicielem(d.uuid, await s.get(`g/${d.uuid}`, { type: "json" }));
  if (!przezKonto && (await komputer(d))?.rola !== "wlasciciel") return odp({ blad: "Ta zakładka jest tylko dla właściciela" }, 403);
  switch (d.zadanie) {
    case "statystyki": {
      const [nowe, aktywne, p, g] = await Promise.all([dni("n"), dni("d"), s.list({ prefix: "p/" }), wszystko("g/")]), role = new Map(g.map((x) => [x.id, x]));
      const gracze = (await Promise.all(p.blobs.slice(0, 1000).map(async (b) => ({ uuid: b.key.slice(2), ...((await s.get(b.key, { type: "json" })) as any) })))).map(({ klucze, ...x }) => { const r: any = role.get(x.uuid); return { ...x, wGrze: !!x.ost && Date.now() - x.ost < W_GRZE, wlasciciel: jestWlascicielem(x.uuid, r), kod: !!r?.aktywny, ban: r?.ban?.powod ?? null, dc: r?.dcNick ?? null }; }).sort((a, b) => (b.ost ?? 0) - (a.ost ?? 0));
      return odp({ nowe, aktywne, gracze: gracze.slice(0, 300), ileGraczy: p.blobs.length, wGrze: gracze.filter((x) => x.wGrze).length, wydarzenie: await wydarzenie() });
    }
    case "znak": { if (!UUID.test(d.komu) || !Number.isInteger(d.znak) || d.znak < 0 || d.znak > ZNAKI) return odp({ blad: "Zły znaczek" }, 400); return (await zmien(`p/${d.komu}`, (p) => p && { ...p, znak: d.znak })) ? odp({ ok: true }) : odp({ blad: "Ten gracz nie używa FH Client" }, 404); }
    case "wydarzenie": { const t = tekst(d.tytul, 60), x = tekst(d.tekst, 240), g = Number(d.godzin); if (!t) { await s.delete("wydarzenie"); return odp({ ok: true }); } if (!(g >= 1 && g <= 720)) return odp({ blad: "Wydarzenie może trwać od godziny do 30 dni" }, 400); await s.setJSON("wydarzenie", { id: Date.now(), tytul: t, tekst: x, do: Date.now() + g * 36e5 }); return odp({ ok: true }); }
  }
  return odp({ blad: "Nie znam tego polecenia" }, 400);
}

async function wejdz(d: any) {
  const kto = await konto(d); if (!kto) return odp({ blad: "Mojang nie potwierdził tego konta" }, 403);
  const jest: any = await sklep().get(`g/${kto.id}`, { type: "json" }), klucz = randomBytes(24).toString("hex"), nick = kto.nick;
  if (jest?.ban) return odp({ blad: "Masz bana na FH Client" }, 403);
  let kod = "";
  if (!jest?.aktywny) {
    if (!/^[A-Z0-9]{24}$/.test(d.kod)) return odp({ blad: "Wpisz kod" }, 400);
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
  const p: any = g?.klucze?.includes(skrot(d.klucz)) ? g : await moj(d); if (!p) return odp({ blad: "Brak dostępu" }, 403);
  // O próbie jednej osoby na jednym serwerze piszemy raz, a o używaniu za zgodą raz dziennie.
  const dziala = d.dziala === true, s = tekst(d.serwer, 80);
  if (!(await sklep().setJSON(`z/${d.uuid}/${skrot(dziala ? s + dzis() : s).slice(0, 16)}`, 1, { onlyIfNew: true })).modified) return odp({ ok: true });
  await zdarzenie({ typ: "alarm", uuid: d.uuid, nick: p.nick, serwer: s, dziala, co: tekst(d.co ?? d.cheat, 50), mc: tekst(d.mc, 12) });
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
    // Serwery, których właściciel potwierdził bota kodem w opisie albo w DNS.
    case "zgoda": { const h = host(d.serwer); if (!h) return odp({ blad: "Zły adres serwera" }, 400); await s.setJSON(`sv/${skrot(h)}`, { serwer: h, kiedy: Date.now() }); return odp({ ok: true }); }
    case "zgodaUsun": { const h = host(d.serwer); if (h) await s.delete(`sv/${skrot(h)}`); return odp({ ok: true }); }
    case "zgody": return odp({ serwery: await wszystko("sv/") });
    case "zdarzenia": return odp({ zdarzenia: await wszystko("a/") });
    case "przeczytane": await Promise.all((Array.isArray(d.id) ? d.id : []).slice(0, 200).filter((x: any) => /^\d+-[0-9a-f]{8}$/.test(x)).map((x: string) => s.delete(`a/${x}`))); return odp({ ok: true });
    case "polacz": {
      if (!/^\d{15,21}$/.test(d.dc) || !/^[A-Z0-9]{8}$/.test(d.kod)) return odp({ blad: "Kod ma 8 znaków. Skopiuj go z launchera." }, 400);
      const k = `x/${skrot(d.kod)}`, x: any = await s.get(k, { type: "json" }); await s.delete(k);
      if (!x || x.do < Date.now()) return odp({ blad: "Ten kod wygasł albo jest zły. Weź nowy w launcherze." }, 404);
      const rola = d.rola === "wlasciciel" ? "wlasciciel" : null, dcNick = tekst(d.dcNick, 32);
      if (x.komp) {
        await s.setJSON(`c/${x.komp}`, { klucz: x.sekret, dc: d.dc, dcNick, rola }); const k = await zmien(`yk/${d.dc}`, (l) => ({ l: [...(l?.l ?? []).filter((i: string) => i !== x.komp), x.komp] }));
        for (const i of k.l.slice(0, -5)) await s.delete(`c/${i}`); if (k.l.length > 5) await s.setJSON(`yk/${d.dc}`, { l: k.l.slice(-5) });
        if (!x.uuid) return odp({ ok: true, nick: "launcher na tym komputerze", uuid: `k:${x.komp}` });
      }
      const stary: any = await s.get(`y/${d.dc}`, { type: "json" }); if (stary && stary !== x.uuid) await zmien(`g/${stary}`, (g) => g && { ...g, dc: null, dcNick: null, rola: null });
      let bylo = ""; await zmien(`g/${x.uuid}`, (g) => { bylo = g?.dc ?? ""; return { ...g, nick: x.nick, dc: d.dc, dcNick, rola }; });
      if (bylo && bylo !== d.dc) await s.delete(`y/${bylo}`); await s.setJSON(`y/${d.dc}`, x.uuid); return odp({ ok: true, nick: x.nick, uuid: x.uuid });
    }
    case "rola": {
      const rola = d.rola === "wlasciciel" ? "wlasciciel" : null, k: any = /^\d{15,21}$/.test(d.dc) ? await s.get(`yk/${d.dc}`, { type: "json" }) : null;
      for (const i of k?.l ?? []) await zmien(`c/${i}`, (c) => (c?.dc === d.dc ? { ...c, rola } : null)); const u: any = /^\d{15,21}$/.test(d.dc) ? await s.get(`y/${d.dc}`, { type: "json" }) : null; if (u) await zmien(`g/${u}`, (g) => (g?.dc === d.dc ? { ...g, rola: d.rola === "wlasciciel" ? "wlasciciel" : null } : null)); return odp({ ok: true }); }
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
    const q = new URL(req.url).searchParams, uuid = q.get("uuid") ?? "", lista = (q.get("u") ?? "").split(",").filter((x) => UUID.test(x)).slice(0, 60);
    const ust = q.get("ustawienia");
    if (ust !== null) { const x: any = /^[A-Z0-9]{10}$/.test(ust) ? await sklep().get(`us/${ust}`, { type: "json" }) : null; return x && x.do > Date.now() ? odp(x.dane) : odp({ blad: "Ten kod nie istnieje albo wygasł" }, 404); }
    const sv = q.get("serwer"); if (sv !== null) { const h = host(sv); return odp({ zgoda: !!h && !!(await sklep().get(`sv/${skrot(h)}`)) }); }
    if (lista.length) {
      // Kto z graczy na serwerze używa teraz FH Client: 0 to logo FH, -1 młoteczek właściciela, a 1 i więcej to nagrody.
      const s = sklep(), w: Record<string, number> = {};
      await Promise.all(lista.map(async (x) => { const p: any = await s.get(`p/${x}`, { type: "json" }); if (p?.ost && Date.now() - p.ost < W_GRZE) w[x] = x === WLASCICIEL || jestWlascicielem(x, await s.get(`g/${x}`, { type: "json" })) ? -1 : p.znak ?? 0; }));
      return odp(w);
    }
    if (!UUID.test(uuid)) return odp({ blad: "Zły gracz" }, 400);
    const g: any = await sklep().get(`g/${uuid}`, { type: "json" });
    return odp({ aktywny: !!g?.aktywny && !g.ban, ban: g?.ban?.powod ?? null });
  }
  const tresc = await req.text();
  if (tresc.length > 60_000) return odp({ blad: "Za dużo danych" }, 413);
  let d: any;
  try { d = JSON.parse(tresc); } catch { return odp({ blad: "Zły format" }, 400); }
  try {
    const podpis = req.headers.get("x-fh-podpis");
    if (podpis) {
      let ok = false; try { ok = verify(null, Buffer.from(tresc), BOT, Buffer.from(podpis, "base64")); } catch {}
      return ok && Math.abs(Date.now() - d?.czas) < 120_000 ? await bot(d) : odp({ blad: "Zły podpis" }, 403);
    }
    switch (d?.co) {
      case "start": return await start(d);
      case "instalacja": return await instalacja(d);
      case "ustawienia": return await ustawienia(d);
      case "dev": return await dev(d);
      case "puls": { if (!(await moj(d))) return odp({ blad: "Brak dostępu" }, 403); await zmien(`p/${d.uuid}`, (p) => p && { ...p, ost: Date.now() - (d.koniec === true ? W_GRZE : 0) }); const g: any = await sklep().get(`g/${d.uuid}`, { type: "json" }), w = jestWlascicielem(d.uuid, g); return odp({ wlasciciel: w, aktywny: !g?.ban && (w || !!g?.aktywny), ban: g?.ban?.powod ?? null, wydarzenie: await wydarzenie() }); }
      case "kodDc": { const p = await moj(d), komp = UUID.test(d.id) && SKROT.test(d.sekret) ? { komp: d.id, sekret: skrot(d.sekret) } : null; if (!p && !komp) return odp({ blad: "Brak dostępu" }, 403); const kod = Array.from(randomBytes(8), (b) => "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"[b & 31]).join(""); await sklep().setJSON(`x/${skrot(kod)}`, { ...(p ? { uuid: d.uuid, nick: p.nick } : {}), ...komp, do: Date.now() + 6e5 }); return odp({ kod }); }
    }
    return d?.co === "wejdz" ? await wejdz(d) : d?.co === "alarm" ? await alarm(d) : odp({ blad: "Nie znam tego polecenia" }, 400);
  } catch (e: any) { console.error(e); return odp({ blad: "Spróbuj ponownie" }, 503); }
};

export const config: Config = {
  path: "/kody",
  method: ["GET", "PUT"],
  rateLimit: { action: "rate_limit", aggregateBy: "ip", windowSize: 60, windowLimit: 60 },
};
