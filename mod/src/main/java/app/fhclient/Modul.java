package app.fhclient;

import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Jeden element na ekranie. Tekst liczymy 5 razy na sekundę, nie co klatkę, żeby HUD nie zjadał FPS-ów. */
class Modul {
	final String id, ikona, pl, en; final boolean pvp;
	private final float x0, y0; private final boolean wl0;
	private final Function<Minecraft, List<String>> tekst;
	List<String> linie = List.of(); int w = 40, h = 16; private long kiedy;

	Modul(String id, String ikona, String pl, String en, boolean pvp, boolean wl, float x, float y, Function<Minecraft, List<String>> tekst) {
		this.id = id; this.ikona = ikona; this.pl = pl; this.en = en; this.pvp = pvp; wl0 = wl; x0 = x; y0 = y; this.tekst = tekst;
	}

	Ustawienia.Hud u() {
		return Ustawienia.u.hud.computeIfAbsent(id, k -> { Ustawienia.Hud n = new Ustawienia.Hud(); n.wl = wl0; n.x = x0; n.y = y0; return n; });
	}
	void domyslnie() { Ustawienia.u.hud.remove(id); }
	String nazwa() { return Ustawienia.t(pl, en); }
	float skala() { return u().s * Ustawienia.u.wielkosc / 100f; }
	float px(int ekran) { return u().x * Math.max(0, ekran - w * skala()); }
	float py(int ekran) { return u().y * Math.max(0, ekran - h * skala()); }

	private static final Plotno PODGLAD = new Plotno();
	/** Pojedynczy element od razu na ekran, dla edytora i menu. podglad: w edytorze musi być widoczny, nawet gdy nie ma czego pokazać. */
	void rysuj(GuiGraphics g, Minecraft mc, boolean podglad) { PODGLAD.czysc(); zloz(PODGLAD, g, mc, podglad); PODGLAD.rysuj(g, mc); }
	/** Dokłada element do obrazu HUD-u. */
	void zloz(Plotno p, GuiGraphics g, Minecraft mc, boolean podglad) {
		long t = System.currentTimeMillis();
		if (t - kiedy > 200 || t < kiedy) { kiedy = t; odswiez(mc, podglad); }
		if (pusty()) return;
		p.miejsce(px(g.guiWidth()), py(g.guiHeight()), skala()); maluj(p, mc);
	}

	/** Elementy z obrazkami rysują się co klatkę same, poza wspólnym płótnem. */
	boolean osobno() { return false; }
	boolean pusty() { return linie.isEmpty(); }
	void odswiez(Minecraft mc, boolean podglad) {
		linie = tekst.apply(mc);
		if (linie.isEmpty() && podglad) linie = List.of(nazwa());
		w = 0; for (String s : linie) w = Math.max(w, szer(mc, s) + 12);
		h = linie.size() * 11 + 5;
	}
	void maluj(Plotno g, Minecraft mc) {
		tlo(g, 0, 0, w, h);
		for (int i = 0; i < linie.size(); i++) napis(g, mc, linie.get(i), 6, 4 + i * 11, kolor());
	}

	int kolor() { int k = u().kolor; return k < 0 ? Ustawienia.napis() : Ustawienia.kolor(k); }
	void tlo(Plotno g, int x, int y, int w, int h) {
		if (u().bezTla) return; Ustawienia o = Ustawienia.u; int a = Ustawienia.tlo();
		// Pod ramką wystarczy jeden prostokąt: brzegi i tak zakrywa ramka. Mniej rysowania to więcej FPS.
		if ((a >>> 24) != 0) { if (o.ramkaStyl == 1 || o.ramkaStyl == 2) g.fill(x, y, x + w, y + h, a); else { g.fill(x + 1, y + 1, x + w - 1, y + h - 1, a); if (!o.ramka || o.ramkaStyl == 3) { g.fill(x + 2, y, x + w - 2, y + 1, a); g.fill(x + 2, y + h - 1, x + w - 2, y + h, a); g.fill(x, y + 2, x + 1, y + h - 2, a); g.fill(x + w - 1, y + 2, x + w, y + h - 2, a); } } }
		if (o.ramka) rama(g, x, y, w, h, Ustawienia.kolor(o.kolorRamki), o.ramkaStyl);
	}
	/** Ramka na jeden piksel. 0: ścięte rogi (brakuje dwóch pikseli i jeden stoi po skosie), 1: ostre, 2: same narożniki, 3: pasek z boku. */
	static void rama(Plotno g, int x, int y, int w, int h, int k, int styl) {
		int p = x + w, d = y + h;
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
		else g.napis((Ustawienia.u.gladka ? t(mc, s) : zwykly(s)).getVisualOrderText(), x, y, k, Ustawienia.u.cien);
	}
}
