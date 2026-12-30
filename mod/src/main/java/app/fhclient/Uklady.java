package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.client.Minecraft;

/** Gotowe układy, motywy, kod HUD-u do wysłania koledze i osobny układ dla wybranego serwera. */
final class Uklady {
	private static final String POCZATEK = "FHHUD1:";
	/** Wszystko, co składa się na wygląd HUD-u. Nazwy jak w Ustawienia. */
	private static final class Paczka { Map<String, Ustawienia.Hud> hud; int kolorHud, kolorRamki, tlo, wielkosc, ramkaStyl, kolorTla, bujanie; boolean gladka, cien, ramka, tecza; }

	/** Gotowe układy: id, x, y. Reszta elementów się chowa. */
	static final Object[][][] GOTOWE = {
		{{"fps", .005f, .01f}, {"ping", .005f, .07f}, {"cps", .005f, .13f}, {"klawisze", .005f, .98f}, {"zbroja", .995f, .98f}, {"efekty", .995f, .5f}, {"combo", .5f, .62f}, {"zasieg", .5f, .68f}, {"cios", .5f, .56f}, {"zapasy", .16f, .98f}},
		{{"fps", .995f, .01f}, {"ping", .995f, .07f}, {"zbroja", .995f, .98f}},
		{{"fps", .005f, .01f}, {"ping", .005f, .07f}, {"xyz", .005f, .13f}, {"biom", .005f, .19f}, {"kompas", .5f, .01f}, {"dzien", .995f, .07f}, {"zegar", .995f, .01f}, {"swiatlo", .995f, .13f}, {"miejsce", .995f, .19f}, {"efekty", .995f, .5f}, {"zbroja", .995f, .98f}, {"zapasy", .005f, .98f}},
		{{"fps", .005f, .01f}, {"przewaga", .5f, .08f}, {"wymiana", .5f, .02f}, {"combo", .5f, .62f}, {"rodzaj", .5f, .67f}, {"ladunek", .005f, .4f}, {"krytyki", .005f, .46f}, {"rozbieg", .005f, .52f}, {"celnosc", .005f, .58f}, {"ocena", .995f, .4f}, {"rada", .5f, .74f}, {"zbroja", .995f, .98f}, {"zapasy", .16f, .98f}, {"klawisze", .005f, .98f}},
		{{"klawisze", .005f, .98f}, {"myszka", .11f, .98f}, {"nick", .005f, .01f}, {"fps", .005f, .07f}, {"wykresfps", .995f, .01f}, {"zbroja", .995f, .98f}, {"efekty", .995f, .5f}, {"combo", .5f, .62f}},
		{{"mapa", .995f, .01f}, {"budulec", .16f, .98f}, {"wrece", .5f, .8f}, {"razem", .5f, .74f}, {"moby", .005f, .13f}, {"xyz", .005f, .07f}, {"fps", .005f, .01f}, {"trwalosc", .62f, .98f}, {"godzina", .005f, .19f}, {"cenne", .995f, .98f}},
	};
	static String[] nazwy() { return new String[]{"PvP", t("Czysty", "Clean"), t("Przygoda", "Survival"), t("Trener walki", "Fight trainer"), t("Nagrania", "Recording"), t("Budowanie", "Building")}; }
	static String[] opisy() { return new String[]{t("Combo, CPS, zbroja i zapasy", "Combo, CPS, armor and supplies"), t("Tylko FPS, ping i zbroja", "Just FPS, ping and armor"), t("Mapa świata, biom, dzień i światło", "Position, biome, day and light"), t("Wymiana ciosów, krytyki i ocena po walce", "Trades, criticals and a grade"), t("Klawisze, ruch myszki i wykres FPS", "Keys, mouse movement and FPS graph"), t("Minimapa, bloki i miejsca bez mobów", "Minimap, blocks and safe spots")}; }
	static void gotowy(int i) { for (Modul m : Moduly.WSZYSTKIE) m.u().wl = false; for (Object[] o : GOTOWE[i]) { Modul m = Moduly.po((String) o[0]); if (m == null) continue; Ustawienia.Hud u = m.u(); u.wl = true; u.x = (float) o[1]; u.y = (float) o[2]; u.s = 1; } }

	/** Motyw: kolor napisów, ramki, tła, krycie tła, kształt ramki (-1 brak), tęcza, cień. */
	static final int[][] MOTYWY = {{0, 0, 0, 70, 0, 0, 1}, {w(0x7DE8FF), w(0x2BC4FF), w(0x07131C), 60, 6, 0, 1}, {2, 1, 0, 65, 3, 0, 1}, {0, 5, 5, 75, 1, 0, 1}, {w(0x59FF7A), w(0x1E7A35), w(0x020A04), 85, 1, 0, 0}, {6, 6, w(0x2A0F22), 60, 0, 0, 1}, {0, 0, 1, 35, 4, 0, 1}, {0, 0, 0, 0, -1, 0, 1}, {w(0xFFE9B8), w(0xC98A3B), w(0x24160A), 75, 5, 0, 1}, {0, 7, 2, 70, 2, 0, 1}, {0, 0, 0, 55, 6, 1, 1}, {w(0xC9D6E8), w(0x5E7694), w(0x101823), 80, 0, 0, 0}};
	private static int w(int rgb) { return Ustawienia.WLASNY | rgb; }
	static String[] motywy() { return new String[]{"FH", t("Lód", "Ice"), t("Ogień", "Fire"), t("Noc", "Night"), "Terminal", t("Cukierek", "Candy"), t("Szkło", "Glass"), t("Sam tekst", "Text only"), t("Drewno", "Wood"), t("Krew", "Blood"), t("Tęcza", "Rainbow"), t("Stal", "Steel")}; }
	static void motyw(int[] m) {
		Ustawienia u = Ustawienia.u; u.kolorHud = m[0]; u.kolorRamki = m[1]; u.kolorTla = m[2]; u.tlo = m[3]; u.ramka = m[4] >= 0; u.ramkaStyl = Math.max(0, m[4]); u.tecza = m[5] == 1; u.cien = m[6] == 1;
		for (Modul x : Moduly.WSZYSTKIE) { Ustawienia.Hud h = Ustawienia.u.hud.get(x.id); if (h == null) continue; h.kolor = h.kolorTla = h.tlo = h.ramka = h.kolorRamki = h.cien = -1; h.bezTla = h.tecza = false; h.krycie = 100; }
	}
	static void losuj() { Random r = new Random(); float o = r.nextFloat(); int a = java.awt.Color.HSBtoRGB(o, .25f + r.nextFloat() * .5f, 1), b = java.awt.Color.HSBtoRGB(o + (r.nextBoolean() ? 0 : .5f), .6f + r.nextFloat() * .4f, .9f), c = java.awt.Color.HSBtoRGB(o, .6f, .06f + r.nextFloat() * .1f); motyw(new int[]{r.nextInt(3) == 0 ? 0 : w(a & 0xFFFFFF), w(b & 0xFFFFFF), w(c & 0xFFFFFF), 40 + r.nextInt(50), r.nextInt(Modul.RAMEK), 0, 1}); }

	static String kod() {
		Ustawienia u = Ustawienia.u; Paczka p = new Paczka(); p.hud = new HashMap<>(); for (Modul m : Moduly.WSZYSTKIE) if (m.u().wl) { Ustawienia.Hud h = Ustawienia.zJson(Ustawienia.json(m.u()), Ustawienia.Hud.class); if (m.id.equals("obrazek")) h.tekst = null; p.hud.put(m.id, h); }
		p.kolorHud = u.kolorHud; p.kolorRamki = u.kolorRamki; p.tlo = u.tlo; p.wielkosc = u.wielkosc; p.ramkaStyl = u.ramkaStyl; p.kolorTla = u.kolorTla; p.bujanie = u.bujanie; p.gladka = u.gladka; p.cien = u.cien; p.ramka = u.ramka; p.tecza = u.tecza;
		try { var o = new ByteArrayOutputStream(); try (var d = new DeflaterOutputStream(o)) { d.write(Ustawienia.json(p).getBytes(StandardCharsets.UTF_8)); } return POCZATEK + Base64.getUrlEncoder().withoutPadding().encodeToString(o.toByteArray()); } catch (java.io.IOException e) { throw new IllegalStateException(e); }
	}
	private static float g(float v, float a, float b) { return Float.isFinite(v) ? Math.max(a, Math.min(b, v)) : a; }
	private static int g(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }
	private static String s(String s, int n) { return s == null ? "" : s.replaceAll("\\p{Cntrl}", " ").substring(0, Math.min(n, s.length())); }
	/** Kod może pochodzić od kogoś obcego, więc każdą wartość sprowadzamy do dozwolonego zakresu. */
	static boolean wczytaj(String kod) {
		if (kod == null) return false; kod = kod.trim(); if (!kod.startsWith(POCZATEK) || kod.length() > 60000) return false; Paczka p;
		try (var i = new InflaterInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(kod.substring(POCZATEK.length()))))) { p = Ustawienia.zJson(new String(i.readNBytes(300000), StandardCharsets.UTF_8), Paczka.class); } catch (Exception e) { return false; }
		if (p == null || p.hud == null || p.hud.isEmpty()) return false; int maksK = Ustawienia.WLASNY | 0xFFFFFF; for (Modul m : Moduly.WSZYSTKIE) m.u().wl = false;
		for (Modul m : Moduly.WSZYSTKIE) {
			Ustawienia.Hud h = p.hud.get(m.id); if (h == null) continue; h.wl = true; h.x = g(h.x, 0, 1); h.y = g(h.y, 0, 1); h.s = g(h.s, .3f, 6); h.kolor = g(h.kolor, -1, maksK); h.krycie = g(h.krycie, 10, 100); h.tlo = g(h.tlo, -1, 100); h.kolorTla = g(h.kolorTla, -1, maksK); h.ramka = g(h.ramka, -1, Modul.RAMEK); h.kolorRamki = g(h.kolorRamki, -1, maksK); h.cien = g(h.cien, -1, 1); h.widok = g(h.widok, -1, 3); h.wariant = g(h.wariant, 0, 9); h.wariant2 = g(h.wariant2, 0, 9); h.rog = g(h.rog, 0, 2); h.maks = g(h.maks, 0, 1e6f); h.kiedy = g(h.kiedy, 0, 8); h.prog = g(h.prog, 0, 2); h.progKolor = g(h.progKolor, 0, maksK); h.progIle = g(h.progIle, -1e6f, 1e6f); h.podpis = s(h.podpis, 24); h.przed = s(h.przed, 24);
			if (m.id.equals("obrazek")) h.tekst = m.u().tekst; else h.tekst = h.tekst == null ? null : s(h.tekst, 200); Ustawienia.u.hud.put(m.id, h);
		}
		Ustawienia u = Ustawienia.u; u.kolorHud = g(p.kolorHud, 0, maksK); u.kolorRamki = g(p.kolorRamki, 0, maksK); u.tlo = g(p.tlo, 0, 100); u.wielkosc = g(p.wielkosc, 50, 200); u.ramkaStyl = g(p.ramkaStyl, 0, Modul.RAMEK - 1); u.kolorTla = g(p.kolorTla, 0, maksK); u.bujanie = g(p.bujanie, 0, 10); u.gladka = p.gladka; u.cien = p.cien; u.ramka = p.ramka; u.tecza = p.tecza; return true;
	}

	// ── Układ dla serwera ──
	private static String serwer = "", przed;
	static String adres(Minecraft mc) { return mc.level == null || mc.getCurrentServer() == null ? "" : mc.getCurrentServer().ip.toLowerCase(java.util.Locale.ROOT); }
	/** Wejście na serwer z własnym układem wczytuje go, a wyjście przywraca zwykły. */
	static void tick(Minecraft mc) {
		String a = adres(mc); if (a.equals(serwer) || mc.level == null && serwer.isEmpty()) return; String stary = serwer; serwer = a; Map<String, String> s = Ustawienia.u.ukladSerwera;
		if (przed != null) { String n = s.get(stary); if (n != null && Ustawienia.u.uklady.containsKey(n)) Ustawienia.u.uklady.put(n, kod()); wczytaj(przed); przed = null; Ustawienia.zapisz(); }
		String n = s.get(a); if (n != null && Ustawienia.u.uklady.containsKey(n)) { przed = kod(); if (!wczytaj(Ustawienia.u.uklady.get(n))) przed = null; }
	}
	/** Przed zamknięciem gry zapisujemy zwykły układ, a nie ten z serwera. */
	static void koniec() { if (przed == null) return; String n = Ustawienia.u.ukladSerwera.get(serwer); if (n != null) Ustawienia.u.uklady.put(n, kod()); wczytaj(przed); przed = null; }
}
