package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

/** Układanie HUD-u: każdy element przeciągasz tam, gdzie ma być. Sam przyciąga się do krawędzi, środka i innych elementów. */
final class EdytorHud extends Ekran {
	private record Guzik(int x, int y, int w, int h, Runnable akcja) { boolean ma(double a, double b) { return a >= x && b >= y && a < x + w && b < y + h; } }

	/** Gotowe układy: id, x, y. Reszta elementów się chowa. */
	private static final Object[][][] UKLADY = {
		{{"fps", .005f, .01f}, {"ping", .005f, .07f}, {"cps", .005f, .13f}, {"klawisze", .005f, .98f}, {"zbroja", .995f, .98f}, {"efekty", .995f, .5f}, {"combo", .5f, .62f}, {"zasieg", .5f, .68f}, {"cios", .5f, .56f}, {"zapasy", .16f, .98f}},
		{{"fps", .995f, .01f}, {"ping", .995f, .07f}, {"zbroja", .995f, .98f}},
		{{"fps", .005f, .01f}, {"ping", .005f, .07f}, {"xyz", .005f, .13f}, {"biom", .005f, .19f}, {"kompas", .5f, .01f}, {"dzien", .995f, .07f}, {"zegar", .995f, .01f}, {"swiatlo", .995f, .13f}, {"miejsce", .995f, .19f}, {"efekty", .995f, .5f}, {"zbroja", .995f, .98f}, {"zapasy", .005f, .98f}},
	};
	private final net.minecraft.client.gui.screens.Screen wroc; private Modul trzymany, wybrany; private double dx, dy; private boolean lista; private Float pion, poziom;
	private final List<Guzik> guziki = new ArrayList<>();
	EdytorHud(net.minecraft.client.gui.screens.Screen wroc) { this.wroc = wroc; }

	private Modul pod(double x, double y) {
		Modul n = null;
		for (Modul m : Moduly.WSZYSTKIE) if (m.u().wl) { float a = m.px(width), b = m.py(height), s = m.skala(); if (x >= a - 1 && y >= b - 1 && x < a + m.w * s + 1 && y < b + m.h * s + 1) n = m; }
		return n;
	}
	@Override void klik(double x, double y, int guzik) {
		double a = Rys.mysz(minecraft, x), b = Rys.mysz(minecraft, y);
		for (int i = guziki.size() - 1; i >= 0; i--) if (guziki.get(i).ma(a, b)) { Runnable r = guziki.get(i).akcja; if (r != null) r.run(); return; }
		lista = false; wybrany = pod(x, y); if (wybrany == null) return;
		if (guzik == 1) { wybrany.u().wl = false; wybrany = null; return; }
		trzymany = wybrany; dx = x - trzymany.px(width); dy = y - trzymany.py(height);
	}
	@Override void ciagnij(double x, double y) { if (trzymany != null) ustaw(trzymany, x - dx, y - dy, true); }

	/** Ustawia lewy górny róg elementu i szuka linii, do której warto go przyciągnąć. */
	private void ustaw(Modul m, double x, double y, boolean przyciagaj) {
		float s = m.skala(), w = m.w * s, h = m.h * s; pion = poziom = null;
		if (przyciagaj) {
			double nx = 5, ny = 5; double cx = x, cy = y;
			List<float[]> obce = new ArrayList<>(); obce.add(new float[]{0, 0, width, height});
			for (Modul o : Moduly.WSZYSTKIE) if (o != m && o.u().wl && !o.pusty()) obce.add(new float[]{o.px(width), o.py(height), o.px(width) + o.w * o.skala(), o.py(height) + o.h * o.skala()});
			for (float[] o : obce) {
				boolean ekran = o == obce.get(0); float mg = ekran ? 3 : 2;
				float[][] lx = {{o[0], 0}, {o[2], w}, {(o[0] + o[2]) / 2, w / 2}, {o[2], ekran ? w + mg : -mg}, {o[0], ekran ? -mg : w + mg}}, ly = {{o[1], 0}, {o[3], h}, {(o[1] + o[3]) / 2, h / 2}, {o[3], ekran ? h + mg : -mg}, {o[1], ekran ? -mg : h + mg}};
				for (float[] l : lx) { double d = Math.abs(l[0] - l[1] - x); if (d < nx) { nx = d; cx = l[0] - l[1]; pion = l[0]; } }
				for (float[] l : ly) { double d = Math.abs(l[0] - l[1] - y); if (d < ny) { ny = d; cy = l[0] - l[1]; poziom = l[0]; } }
			}
			x = cx; y = cy;
		}
		m.u().x = ulamek(x, width - w); m.u().y = ulamek(y, height - h);
	}
	private static float ulamek(double v, float ile) { return ile <= 0 ? 0 : (float) Math.max(0, Math.min(1, v / ile)); }

	@Override void pusc() { trzymany = null; pion = poziom = null; }
	@Override public boolean mouseScrolled(double x, double y, double a, double b) { Modul m = pod(x, y); if (m != null) { wybrany = m; wielkosc(m, b > 0 ? .1f : -.1f); } return true; }
	private static void wielkosc(Modul m, float o) { m.u().s = Math.round(Math.max(.5f, Math.min(3, m.u().s + o)) * 10) / 10f; }
	@Override boolean klawisz(int kod) {
		if (wybrany == null) return false;
		int x = kod == GLFW.GLFW_KEY_LEFT ? -1 : kod == GLFW.GLFW_KEY_RIGHT ? 1 : 0, y = kod == GLFW.GLFW_KEY_UP ? -1 : kod == GLFW.GLFW_KEY_DOWN ? 1 : 0;
		if (x != 0 || y != 0) { ustaw(wybrany, wybrany.px(width) + x, wybrany.py(height) + y, false); return true; }
		if (kod == GLFW.GLFW_KEY_DELETE || kod == GLFW.GLFW_KEY_BACKSPACE) { wybrany.u().wl = false; wybrany = null; return true; }
		return false;
	}
	private void uklad(int i) {
		for (Modul m : Moduly.WSZYSTKIE) m.u().wl = false;
		for (Object[] o : UKLADY[i]) for (Modul m : Moduly.WSZYSTKIE) if (m.id.equals(o[0])) { Ustawienia.Hud u = m.u(); u.wl = true; u.x = (float) o[1]; u.y = (float) o[2]; u.s = 1; }
		wybrany = null; lista = false;
	}

	@Override public void render(GuiGraphics g, int mx, int my, float d) {
		if (minecraft.player == null) g.fill(0, 0, width, height, 0xFF161619); else g.fill(0, 0, width, height, 0x73000000);
		int akcent = Ustawienia.akcent(); Modul nad = trzymany != null ? trzymany : pod(mx, my);
		for (Modul m : Moduly.WSZYSTKIE) if (m.u().wl) {
			m.rysuj(g, minecraft, true); if (m.pusty()) continue;
			obrys(g, m, m == wybrany ? akcent : m == nad ? 0xFFFFFFFF : 0x40FFFFFF);
		}
		if (pion != null) { int x = Math.min(width - 1, Math.round(pion)); g.fill(x, 0, x + 1, height, akcent); }
		if (poziom != null) { int y = Math.min(height - 1, Math.round(poziom)); g.fill(0, y, width, y + 1, akcent); }
		guziki.clear(); if (trzymany != null) return;
		Rys r = Rys.start(g, minecraft); double a = Rys.mysz(minecraft, mx), b = Rys.mysz(minecraft, my);
		// Panel ucieka na górę, gdy wybrany element leży na dole ekranu pośrodku.
		boolean gora = wybrany != null && wybrany.py(height) > height * .6 && Math.abs(wybrany.px(width) + wybrany.w * wybrany.skala() / 2 - width / 2f) < width * .3;
		int w = Math.min(560, r.w - 20), h = 92, x = (r.w - w) / 2, y = gora ? 14 : r.h - h - 58;
		r.ramka(x, y, w, h, 14, 0xF20E0E10, 0xFF6A6A74); guziki.add(new Guzik(x, y, w, h, null));
		if (wybrany != null) wybor(r, x, y, w, a, b);
		else { r.gruby(t("Przeciągnij element tam, gdzie ma być", "Drag an element to where you want it"), x + 16, y + 20, 0xFFFFFFFF); r.tekst(r.utnij(t("Kółko zmienia wielkość, prawy przycisk chowa, strzałki przesuwają o piksel", "Wheel resizes, right click hides, arrows move by a pixel"), w - 32, false), x + 16, y + 36, 0xFFA4A4AB); }
		int gx = x + 12, gy = y + 54; gx = guzik(r, gx, gy, Ikony.PLUS, t("Dodaj element", "Add element"), lista, a, b, () -> { lista = !lista; wybrany = null; });
		String[] n = {"PvP", t("Czysty", "Clean"), t("Przygoda", "Survival")};
		for (int i = 0; i < 3; i++) { int k = i; gx = guzik(r, gx, gy, null, n[i], false, a, b, () -> uklad(k)); }
		int gw = r.szerG(t("Gotowe", "Done")) + 28; r.prost(x + w - gw - 12, gy, gw, 26, 8, akcent); r.srodek(t("Gotowe", "Done"), x + w - gw / 2 - 12, gy + 13, 0xFF000000); guziki.add(new Guzik(x + w - gw - 12, gy, gw, 26, this::onClose));
		if (lista) lista(r, x, gora ? y + h + 8 : y - 8, w, gora, a, b);
		r.koniec();
	}

	private void wybor(Rys r, int x, int y, int w, double a, double b) {
		Modul m = wybrany; Ustawienia.Hud u = m.u(); r.ikona(m.ikona, x + 24, y + 28, Ustawienia.akcent()); r.gruby(r.utnij(m.nazwa(), w - 410, true), x + 38, y + 28, 0xFFFFFFFF);
		int gx = x + w - 12 - 26; maly(r, gx, y + 15, Ikony.EYE_SLASH, false, a, b, () -> { u.wl = false; wybrany = null; });
		gx -= 30; maly(r, gx, y + 15, Ikony.SQUARES_FOUR, !u.bezTla, a, b, () -> u.bezTla = !u.bezTla);
		gx -= 30; maly(r, gx, y + 15, Ikony.PLUS, false, a, b, () -> wielkosc(m, .1f)); String s = Math.round(u.s * 100) + "%"; r.srodek(s, gx - 19, y + 28, 0xFFFFFFFF); gx -= 64; maly(r, gx, y + 15, Ikony.MINUS, false, a, b, () -> wielkosc(m, -.1f));
		gx -= 14; for (int i = Ustawienia.KOLORY.length - 1; i >= 0; i--) { int k = i, sx = gx - 9; if (u.kolor == i) r.kolo(sx, y + 28, 9, 0xFFFFFFFF); if (u.kolor == i) r.kolo(sx, y + 28, 7, 0xFF0E0E10); r.kolo(sx, y + 28, 5, Ustawienia.kolor(i)); guziki.add(new Guzik(sx - 9, y + 18, 18, 20, () -> u.kolor = u.kolor == k ? -1 : k)); gx -= 18; }
	}
	private void lista(Rys r, int x, int dol, int w, boolean gora, double a, double b) {
		List<Modul> l = Moduly.WSZYSTKIE.stream().filter(m -> !m.u().wl).toList(); int kol = 3, kw = (w - 24 - (kol - 1) * 6) / kol, rz = Math.max(1, (l.size() + kol - 1) / kol), h = rz * 32 + 18, y = gora ? dol : dol - h;
		r.ramka(x, y, w, h, 14, 0xF20E0E10, 0xFF6A6A74); guziki.add(new Guzik(x, y, w, h, null));
		if (l.isEmpty()) r.tekst(t("Wszystkie elementy są już na ekranie", "Every element is already on screen"), x + 16, y + 25, 0xFFA4A4AB);
		for (int i = 0; i < l.size(); i++) { Modul m = l.get(i); int gx = x + 12 + i % kol * (kw + 6), gy = y + 12 + i / kol * 32; Guzik k = new Guzik(gx, gy, kw, 26, () -> { m.u().wl = true; m.odswiez(minecraft, true); m.u().x = .5f; m.u().y = .4f; wybrany = m; lista = false; }); guziki.add(k); r.prost(gx, gy, kw, 26, 8, k.ma(a, b) ? 0xFF34343A : 0xFF1E1E22); r.ikona(m.ikona, gx + 15, gy + 13, Ustawienia.akcent()); r.tekst(r.utnij(m.nazwa(), kw - 34, false), gx + 28, gy + 13, 0xFFFFFFFF); }
	}
	private int guzik(Rys r, int x, int y, String ikona, String s, boolean wl, double a, double b, Runnable akcja) {
		int w = r.szerG(s) + (ikona == null ? 22 : 38); Guzik k = new Guzik(x, y, w, 26, akcja); guziki.add(k); r.prost(x, y, w, 26, 8, wl ? 0xFFFFFFFF : k.ma(a, b) ? 0xFF34343A : 0xFF222226);
		int c = wl ? 0xFF000000 : 0xFFFFFFFF; if (ikona != null) r.ikona(ikona, x + 16, y + 13, c); r.gruby(s, x + (ikona == null ? 11 : 27), y + 13, c); return x + w + 6;
	}
	private void maly(Rys r, int x, int y, String ikona, boolean wl, double a, double b, Runnable akcja) { Guzik k = new Guzik(x, y, 26, 26, akcja); guziki.add(k); r.prost(x, y, 26, 26, 8, wl ? 0xFFFFFFFF : k.ma(a, b) ? 0xFF34343A : 0xFF222226); r.ikona(ikona, x + 13, y + 13, wl ? 0xFF000000 : 0xFFFFFFFF); }

	private void obrys(GuiGraphics g, Modul m, int k) {
		int a = Math.round(m.px(width)) - 1, b = Math.round(m.py(height)) - 1, c = (int) Math.ceil(a + 2 + m.w * m.skala()), e = (int) Math.ceil(b + 2 + m.h * m.skala());
		g.fill(a, b, c, b + 1, k); g.fill(a, e - 1, c, e, k); g.fill(a, b + 1, a + 1, e - 1, k); g.fill(c - 1, b + 1, c, e - 1, k);
	}
	/** Dla testu w grze. */
	void pokaz(Modul m, boolean dodawanie) { wybrany = m; lista = dodawanie; }
	@Override public void onClose() { Ustawienia.zapisz(); minecraft.setScreen(wroc); }
}
