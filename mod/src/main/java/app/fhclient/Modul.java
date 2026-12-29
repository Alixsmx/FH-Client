package app.fhclient;

import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Jeden element na ekranie. Tekst liczymy 5 razy na sekundę, nie co klatkę, żeby HUD nie zjadał FPS-ów. */
class Modul {
	final String id, pl, en; final boolean pvp;
	private final float x0, y0; private final boolean wl0;
	private final Function<Minecraft, List<String>> tekst;
	List<String> linie = List.of(); int w = 40, h = 13; private long kiedy;

	Modul(String id, String pl, String en, boolean pvp, boolean wl, float x, float y, Function<Minecraft, List<String>> tekst) {
		this.id = id; this.pl = pl; this.en = en; this.pvp = pvp; wl0 = wl; x0 = x; y0 = y; this.tekst = tekst;
	}

	Ustawienia.Hud u() {
		return Ustawienia.u.hud.computeIfAbsent(id, k -> { Ustawienia.Hud n = new Ustawienia.Hud(); n.wl = wl0; n.x = x0; n.y = y0; return n; });
	}
	void domyslnie() { Ustawienia.u.hud.remove(id); }
	String nazwa() { return Ustawienia.t(pl, en); }
	float skala() { return u().s * Ustawienia.u.wielkosc / 100f; }
	float px(int ekran) { return u().x * Math.max(0, ekran - w * skala()); }
	float py(int ekran) { return u().y * Math.max(0, ekran - h * skala()); }

	/** podglad: w edytorze element musi być widoczny, nawet gdy nie ma czego pokazać. */
	final void rysuj(GuiGraphics g, Minecraft mc, boolean podglad) {
		long t = System.currentTimeMillis();
		if (t - kiedy > 200 || t < kiedy) { kiedy = t; odswiez(mc, podglad); }
		if (pusty()) return;
		Poza.start(g, px(g.guiWidth()), py(g.guiHeight()), skala());
		maluj(g, mc);
		Poza.koniec(g);
	}

	boolean pusty() { return linie.isEmpty(); }
	void odswiez(Minecraft mc, boolean podglad) {
		linie = tekst.apply(mc);
		if (linie.isEmpty() && podglad) linie = List.of(nazwa());
		w = 0; for (String s : linie) w = Math.max(w, mc.font.width(s) + 8);
		h = linie.size() * 10 + 4;
	}
	void maluj(GuiGraphics g, Minecraft mc) {
		tlo(g, 0, 0, w, h);
		for (int i = 0; i < linie.size(); i++) napis(g, mc.font, linie.get(i), 4, 3 + i * 10, Ustawienia.akcent());
	}

	static void tlo(GuiGraphics g, int x, int y, int w, int h) { int a = Ustawienia.u.tlo * 255 / 100; if (a > 0) g.fill(x, y, x + w, y + h, a << 24); }
	static void napis(GuiGraphics g, Font f, String s, int x, int y, int kolor) { g.drawString(f, s, x, y, kolor, Ustawienia.u.cien); }
}
