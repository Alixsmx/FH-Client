package app.fhclient;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Jeden element na ekranie. Tekst liczymy 5 razy na sekundę, nie co klatkę, żeby HUD nie zjadał FPS-ów. */
class Modul {
	/** Kształty ramki. W ustawieniach elementu są przesunięte o jeden, bo 0 znaczy tam: bez ramki. */
	static final int RAMEK = 7, WYKRES = 60;
	final String id, ikona, pl, en; final boolean pvp;
	private final float x0, y0; private final boolean wl0;
	private final Function<Minecraft, List<String>> tekst;
	List<String> linie = List.of(); int w = 40, h = 16; private long kiedy;
	/** Domyślny widok i największa wartość dla paska. 0: największa, jaką element pokazał. */
	int widok0; float maks0;
	/** Pierwsza liczba z tekstu, NaN gdy jej nie ma. */
	float liczba = Float.NaN; private float szczyt = 1; private final float[] dawne = new float[WYKRES]; private int ileDawnych; private long zmiana, ostRysowanie; private String poprzedni = ""; private boolean alarm; private float jest = 1;

	Modul(String id, String ikona, String pl, String en, boolean pvp, boolean wl, float x, float y, Function<Minecraft, List<String>> tekst) {
		this.id = id; this.ikona = ikona; this.pl = pl; this.en = en; this.pvp = pvp; wl0 = wl; x0 = x; y0 = y; this.tekst = tekst;
	}
	Modul widok(int w, float maks) { widok0 = w; maks0 = maks; return this; }
	Modul maks(float m) { maks0 = m; return this; }

	Ustawienia.Hud u() { return Ustawienia.u.hud.computeIfAbsent(id, k -> nowe()); }
	private Ustawienia.Hud nowe() { Ustawienia.Hud n = new Ustawienia.Hud(); n.wl = wl0; n.x = x0; n.y = y0; return n; }
	void domyslnie() { Ustawienia.u.hud.remove(id); }
	/** Przywraca wygląd, a zostawia miejsce i to, czy element widać. */
	void domyslnyWyglad() { Ustawienia.Hud s = u(), n = nowe(); n.wl = s.wl; n.x = s.x; n.y = s.y; n.tekst = s.tekst; Ustawienia.u.hud.put(id, n); }
	String nazwa() { return Ustawienia.t(pl, en); }
	String opis() { return Opisy.opis(id); }
	float skala() { return u().s * Ustawienia.u.wielkosc / 100f * Skala.razy; }
	float px(int ekran) { return u().x * Math.max(0, ekran - w * skala()); }
	float py(int ekran) { return u().y * Math.max(0, ekran - h * skala()); }
	int widok() { int v = u().widok; return Float.isNaN(liczba) || linie.size() != 1 ? 0 : v < 0 ? widok0 : v; }
	/** Czy ten element pokazuje jedną liczbę, więc może być wykresem, paskiem albo kółkiem. */
	boolean liczbowy() { return tekst != null && !Float.isNaN(liczba) && linie.size() == 1; }
	/** Odmiany elementów, które nie są zwykłym napisem. null: nie ma czego wybierać. */
	String[] warianty() { return null; }
	String[] warianty2() { return null; }
	boolean maTekst() { return tekst != null; }

	private static final Plotno PODGLAD = new Plotno();
	/** Pojedynczy element od razu na ekran, dla edytora i menu. podglad: w edytorze musi być widoczny, nawet gdy nie ma czego pokazać. */
	void rysuj(GuiGraphics g, Minecraft mc, boolean podglad) { PODGLAD.czysc(); zloz(PODGLAD, g, mc, podglad); PODGLAD.rysuj(g, mc); }
	/** Podgląd w menu: element w podanym miejscu i wielkości, w jednostkach gry. */
	void rysujTu(GuiGraphics g, Minecraft mc, float x, float y, float s) { odswiezCzas(mc, true); if (pusty()) return; PODGLAD.czysc(); PODGLAD.miejsce(x, y, s); PODGLAD.krycie(u().krycie / 100f); maluj(PODGLAD, mc); PODGLAD.rysuj(g, mc); }
	private void odswiezCzas(Minecraft mc, boolean podglad) { long t = System.currentTimeMillis(); if (t - kiedy > 200 || t < kiedy) { kiedy = t; odswiez(mc, podglad); } }
	/** Dokłada element do obrazu HUD-u. */
	void zloz(Plotno p, GuiGraphics g, Minecraft mc, boolean podglad) {
		odswiezCzas(mc, podglad); float k = podglad ? Math.max(.35f, u().krycie / 100f) : widac(mc) * u().krycie / 100f; if (k < .02f || pusty()) return;
		p.krycie(k); float s = skala(), q = 1; if (u().puls && !podglad) { float t = (System.currentTimeMillis() - zmiana) / 220f; if (t < 1) q = 1 + .18f * (float) Math.sin(Math.PI * t); } p.miejsce(px(g.guiWidth()) - w * s * (q - 1) / 2, py(g.guiHeight()) - h * s * (q - 1) / 2, s * q); maluj(p, mc); p.krycie(1);
	}
	/** Płynne pojawianie się według warunku z ustawień elementu. */
	float widac(Minecraft mc) {
		long t = System.currentTimeMillis(), d = t - ostRysowanie; ostRysowanie = t; int k = u().kiedy; if (k == 0) return jest = 1;
		boolean c = switch (k) { case 1 -> Staty.walka(); case 2 -> !Staty.walka(); case 3 -> mc.options.keyPlayerList.isDown(); case 4 -> !mc.isLocalServer(); case 5 -> mc.isLocalServer(); case 6 -> t - zmiana < 4000; case 7 -> alarm; case 8 -> mc.options.keyShift.isDown(); default -> mc.screen != null; };
		float q = Math.min(1, d / 180f); return jest = d > 1000 ? c ? 1 : 0 : Math.max(0, Math.min(1, jest + (c ? q : -q)));
	}
	static String[] kiedy() { return new String[]{Ustawienia.t("Zawsze", "Always"), Ustawienia.t("W walce", "In combat"), Ustawienia.t("Poza walką", "Out of combat"), Ustawienia.t("Gdy trzymasz Tab", "While holding Tab"), Ustawienia.t("Na serwerach", "On servers"), Ustawienia.t("W jednoosobowym", "In singleplayer"), Ustawienia.t("Gdy się zmienia", "When it changes"), Ustawienia.t("Gdy ostrzega", "When warning"), Ustawienia.t("Gdy się skradasz", "While sneaking")}; }

	/** Elementy z obrazkami rysują się co klatkę same, poza wspólnym płótnem. */
	boolean osobno() { return false; }
	boolean pusty() { return linie.isEmpty(); }
	private static final Pattern LICZBA = Pattern.compile("-?\\d+(?:[.,]\\d+)?");
	private String popraw(String s) {
		Ustawienia.Hud u = u(); int i = s.indexOf('\t'); String a = i < 0 ? s : s.substring(0, i), b = i < 0 ? "" : s.substring(i + 1); if (u.bezJednostki) b = ""; if (!u.podpis.isEmpty()) b = u.podpis; return (u.przed.isEmpty() ? "" : u.przed + " ") + a + (b.isEmpty() ? "" : "\t" + b);
	}
	/** Sama wartość, dla własnych tekstów z wstawkami. */
	String wartosc(Minecraft mc, boolean zJednostka) { if (tekst == null) return ""; List<String> l = tekst.apply(mc); if (l.isEmpty()) return "-"; String s = l.get(0); int i = s.indexOf('\t'); return i < 0 ? s : zJednostka ? s.substring(0, i) + " " + s.substring(i + 1) : s.substring(0, i); }
	List<String> tresc(Minecraft mc) { return tekst.apply(mc); }
	void odswiez(Minecraft mc, boolean podglad) {
		List<String> l = tresc(mc); String s = l.isEmpty() ? "" : l.get(0); if (!s.equals(poprzedni)) { poprzedni = s; zmiana = System.currentTimeMillis(); }
		Matcher m = LICZBA.matcher(s); int i = s.indexOf('\t'); liczba = m.find() && (i < 0 || m.start() < i) ? Float.parseFloat(m.group().replace(',', '.')) : Float.NaN;
		if (!Float.isNaN(liczba)) { szczyt = Math.max(szczyt, liczba); System.arraycopy(dawne, 1, dawne, 0, WYKRES - 1); dawne[WYKRES - 1] = liczba; ileDawnych = Math.min(WYKRES, ileDawnych + 1); }
		boolean a = !Float.isNaN(liczba) && (u().prog == 1 && liczba <= u().progIle || u().prog == 2 && liczba >= u().progIle); if (a && !alarm && u().dzwiek && u().wl && !podglad && mc.player != null) mc.player.playSound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, .5f, .7f); alarm = a;
		if (l.isEmpty() && podglad) l = List.of(nazwa()); List<String> n = new java.util.ArrayList<>(l.size()); for (String q : l) n.add(popraw(q)); linie = n;
		w = 0; for (String q : linie) w = Math.max(w, szer(mc, q) + 12); h = linie.size() * 11 + 5;
		switch (widok()) { case 1 -> { w = Math.max(w, WYKRES + 12); h = 36; } case 2 -> { w = Math.max(w, 72); h = 24; } case 3 -> { w = h = 36; } default -> { } }
	}
	float gora() { float m = u().maks > 0 ? u().maks : maks0; return m > 0 ? m : szczyt; }
	void maluj(Plotno g, Minecraft mc) {
		int v = widok(), k = kolor(); if (v == 3) { kolko(g, mc, k); return; } tlo(g, 0, 0, w, h); int r = u().rog;
		for (int i = 0; i < linie.size(); i++) { int s = szer(mc, linie.get(i)); napis(g, mc, linie.get(i), r == 1 ? (w - s) / 2 : r == 2 ? w - 6 - s : 6, 4 + i * 11, k); }
		if (v == 2) { float f = Math.max(0, Math.min(1, liczba / gora())); g.fill(6, 16, w - 6, 20, 0x50FFFFFF); g.pole(6, 16, 6 + (w - 12) * f, 20, k); }
		if (v == 1) { float a = Float.MAX_VALUE, b = -Float.MAX_VALUE; for (int i = WYKRES - ileDawnych; i < WYKRES; i++) { a = Math.min(a, dawne[i]); b = Math.max(b, dawne[i]); } a = Math.min(a, b * .6f); float q = (w - 12) / (float) WYKRES; for (int i = WYKRES - ileDawnych; i < WYKRES; i++) { float z = b - a < .001f ? .5f : (dawne[i] - a) / (b - a), y = 31 - 2 - z * 14; g.pole(6 + i * q, y, 6 + (i + 1) * q, 31, k & 0xFFFFFF | 0x48000000); g.pole(6 + i * q, y - 1, 6 + (i + 1) * q, y, k); } }
	}
	private void kolko(Plotno g, Minecraft mc, int k) {
		int a = tloKolor(); for (int y = 0; y < 36; y++) { double q = y - 17.5, r = Math.sqrt(Math.max(0, 18 * 18 - q * q)); if ((a >>> 24) != 0 && !u().bezTla) g.pole((float) (18 - r), y, (float) (18 + r), y + 1, a); }
		float f = Math.max(0, Math.min(1, liczba / gora())); int n = 72; for (int i = 0; i < n; i++) { double q = -Math.PI / 2 + i * 2 * Math.PI / n; float cx = (float) (18 + Math.cos(q) * 15.5), cy = (float) (18 + Math.sin(q) * 15.5); g.pole(cx - 1, cy - 1, cx + 1, cy + 1, i < f * n ? k : 0x38FFFFFF); }
		String s = linie.get(0); int i = s.indexOf('\t'); String l = i < 0 ? s : s.substring(0, i), j = i < 0 ? "" : s.substring(i + 1); boolean dwa = !j.isEmpty() && szer(mc, j) < 26; napis(g, mc, l, 18 - szer(mc, l) / 2, dwa ? 10 : 14, k); if (dwa) napis(g, mc, j, 18 - szer(mc, j) / 2, 20, k & 0xFFFFFF | 0xA0000000);
	}

	int kolor() { Ustawienia.Hud u = u(); if (alarm && (!u.blysk || System.currentTimeMillis() / 300 % 2 == 0)) return Ustawienia.kolor(u.progKolor); return u.tecza ? Ustawienia.tecza() : u.kolor < 0 ? Ustawienia.napis() : Ustawienia.kolor(u.kolor); }
	private int tloKolor() { Ustawienia o = Ustawienia.u; Ustawienia.Hud u = u(); return (u.tlo < 0 ? o.tlo : u.tlo) * 255 / 100 << 24 | Ustawienia.kolorTla(u.kolorTla < 0 ? o.kolorTla : u.kolorTla); }
	void tlo(Plotno g, int x, int y, int w, int h) {
		Ustawienia o = Ustawienia.u; Ustawienia.Hud u = u(); int st = u.ramka < 0 ? o.ramka ? Math.floorMod(o.ramkaStyl, RAMEK) : -1 : u.ramka - 1; if (u.bezTla && u.ramka < 0) return;
		// Pod ramką wystarczy jeden prostokąt: brzegi i tak zakrywa ramka. Mniej rysowania to więcej FPS.
		int a = u.bezTla ? 0 : tloKolor(); if ((a >>> 24) != 0) { if (st == 1 || st == 2 || st >= 4) g.fill(x, y, x + w, y + h, a); else { g.fill(x + 1, y + 1, x + w - 1, y + h - 1, a); if (st < 0 || st == 3) { g.fill(x + 2, y, x + w - 2, y + 1, a); g.fill(x + 2, y + h - 1, x + w - 2, y + h, a); g.fill(x, y + 2, x + 1, y + h - 2, a); g.fill(x + w - 1, y + 2, x + w, y + h - 2, a); } } }
		if (st >= 0) rama(g, x, y, w, h, alarm && u.blysk ? kolor() : Ustawienia.kolor(u.kolorRamki < 0 ? o.kolorRamki : u.kolorRamki), st);
	}
	static String[] ramki() { return new String[]{Ustawienia.t("Ścięte rogi", "Cut corners"), Ustawienia.t("Ostre rogi", "Sharp"), Ustawienia.t("Narożniki", "Brackets"), Ustawienia.t("Pasek z boku", "Side bar"), Ustawienia.t("Linia na dole", "Underline"), Ustawienia.t("Podwójna", "Double"), Ustawienia.t("Poświata", "Glow")}; }
	/** Ramka na jeden piksel. 0: ścięte rogi (brakuje dwóch pikseli i jeden stoi po skosie), 1: ostre, 2: same narożniki, 3: pasek z boku, 4: linia na dole, 5: podwójna, 6: poświata. */
	static void rama(Plotno g, int x, int y, int w, int h, int k, int styl) {
		int p = x + w, d = y + h;
		if (styl == 4) { g.fill(x, d - 1, p, d, k); return; }
		if (styl == 5) { rama(g, x, y, w, h, k, 1); if (h > 12) rama(g, x + 2, y + 2, w - 4, h - 4, k & 0xFFFFFF | 0x70000000, 1); return; }
		if (styl == 6) { for (int i = 1; i <= 3; i++) rama(g, x - i, y - i, w + 2 * i, h + 2 * i, k & 0xFFFFFF | (0x70 >> i) << 24, 1); styl = 1; }
		if (styl == 1) { g.fill(x, y, p, y + 1, k); g.fill(x, d - 1, p, d, k); g.fill(x, y + 1, x + 1, d - 1, k); g.fill(p - 1, y + 1, p, d - 1, k); return; }
		if (styl == 2) { int n = Math.min(5, Math.min(w, h) / 3); for (int i = 0; i < 2; i++) { int b = i == 0 ? y : d - 1, c = i == 0 ? y : d - n; g.fill(x, b, x + n, b + 1, k); g.fill(p - n, b, p, b + 1, k); g.fill(x, c, x + 1, c + n, k); g.fill(p - 1, c, p, c + n, k); } return; }
		if (styl == 3) { g.fill(x, y + 2, x + 2, d - 2, k); return; }
		g.fill(x + 2, y, p - 2, y + 1, k); g.fill(x + 2, d - 1, p - 2, d, k); g.fill(x, y + 2, x + 1, d - 2, k); g.fill(p - 1, y + 2, p, d - 2, k);
		g.fill(x + 1, y + 1, x + 2, y + 2, k); g.fill(p - 2, y + 1, p - 1, y + 2, k); g.fill(x + 1, d - 2, x + 2, d - 1, k); g.fill(p - 2, d - 2, p - 1, d - 1, k);
	}

	/** Czcionka dobrana do wielkości elementu, żeby litery trafiały w piksele ekranu. */
	private Component t(Minecraft mc, String s) { return Rys.t(s, "gruby", Math.max(1, Math.min(6, Math.round((float) mc.getWindow().getGuiScale() * skala())))); }
	int szer(Minecraft mc, String s) {
		int i = s.indexOf('\t'); if (i >= 0) return szer(mc, s.substring(0, i)) + 3 + szer(mc, s.substring(i + 1));
		return Ustawienia.u.gladka ? mc.font.width(t(mc, s)) : mc.font.width(s);
	}
	private static final java.util.Map<String, Component> ZWYKLE = new java.util.HashMap<>();
	private static Component zwykly(String s) { if (ZWYKLE.size() > 500) ZWYKLE.clear(); return ZWYKLE.computeIfAbsent(s, Component::literal); }
	/** Tabulator oddziela wartość od jednostki, jednostka jest przygaszona. */
	void napis(Plotno g, Minecraft mc, String s, int x, int y, int k) {
		int i = s.indexOf('\t');
		if (i >= 0) { napis(g, mc, s.substring(0, i), x, y, k); napis(g, mc, s.substring(i + 1), x + szer(mc, s.substring(0, i)) + 3, y, k & 0xFFFFFF | 0xA0000000); }
		else g.napis((Ustawienia.u.gladka ? t(mc, s) : zwykly(s)).getVisualOrderText(), x, y, k, u().cien < 0 ? Ustawienia.u.cien : u().cien == 1);
	}
}
