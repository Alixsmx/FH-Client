package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** Układanie HUD-u: przeciąganie, rozciąganie za rogi, kilka elementów naraz, cofanie i skróty do ustawień każdego elementu. */
final class EdytorHud extends Ekran {
	private record Guzik(int x, int y, int w, int h, Runnable akcja, String opis) { boolean ma(double a, double b) { return a >= x && b >= y && a < x + w && b < y + h; } }
	private static final class Stan { java.util.Map<String, Ustawienia.Hud> hud; int kolorHud, kolorRamki, tlo, ramkaStyl, kolorTla; boolean ramka, cien, tecza; }

	private final Screen wroc; private Modul trzymany, wybrany; private final Set<Modul> grupa = new LinkedHashSet<>(); private double dx, dy, kx, ky; private int rog = -1; private float zlapX, zlapY; private Float pion, poziom; private boolean ruszony; private long ostKlik; private String napis = ""; private long napisDo;
	private static boolean siatka; private final Deque<String> wstecz = new ArrayDeque<>(), dalej = new ArrayDeque<>(); private String przedRuchem;
	private final List<Guzik> guziki = new ArrayList<>();
	EdytorHud(Screen wroc) { this.wroc = wroc; }

	// ── Cofanie ──
	private static String stan() { Ustawienia u = Ustawienia.u; Stan s = new Stan(); s.hud = u.hud; s.kolorHud = u.kolorHud; s.kolorRamki = u.kolorRamki; s.tlo = u.tlo; s.ramkaStyl = u.ramkaStyl; s.kolorTla = u.kolorTla; s.ramka = u.ramka; s.cien = u.cien; s.tecza = u.tecza; return Ustawienia.json(s); }
	/** Zapamiętuje obecny układ, zanim coś się zmieni. */
	void zapamietaj() { dopisz(stan()); }
	private void dopisz(String s) { if (s.equals(wstecz.peekLast())) return; wstecz.addLast(s); if (wstecz.size() > 60) wstecz.removeFirst(); dalej.clear(); }
	private void przywroc(Deque<String> z, Deque<String> na) { String teraz = stan(), s = z.pollLast(); while (s != null && s.equals(teraz)) s = z.pollLast(); if (s == null) return; na.addLast(teraz); Stan p = Ustawienia.zJson(s, Stan.class); Ustawienia u = Ustawienia.u; u.hud = p.hud; u.kolorHud = p.kolorHud; u.kolorRamki = p.kolorRamki; u.tlo = p.tlo; u.ramkaStyl = p.ramkaStyl; u.kolorTla = p.kolorTla; u.ramka = p.ramka; u.cien = p.cien; u.tecza = p.tecza; }

	private Modul pod(double x, double y) { Modul n = null; for (Modul m : Moduly.WSZYSTKIE) if (m.u().wl) { float a = m.px(width), b = m.py(height), s = m.skala(); if (x >= a - 1 && y >= b - 1 && x < a + m.w * s + 1 && y < b + m.h * s + 1 && (n == null || n.w * n.skala() * n.h > m.w * s * m.h)) n = m; } return n; }
	/** Róg wybranego elementu pod myszą: 0 lewy górny, 1 prawy górny, 2 lewy dolny, 3 prawy dolny. */
	private int rogPod(double x, double y) { if (wybrany == null || !wybrany.u().wl || grupa.size() > 1) return -1; float a = wybrany.px(width), b = wybrany.py(height), s = wybrany.skala(), z = 5; for (int i = 3; i >= 0; i--) if (Math.abs(x - (i % 2 == 0 ? a : a + wybrany.w * s)) <= z && Math.abs(y - (i < 2 ? b : b + wybrany.h * s)) <= z) return i; return -1; }

	@Override void klik(double x, double y, int guzik) {
		double a = Rys.mysz(minecraft, x), b = Rys.mysz(minecraft, y); for (int i = guziki.size() - 1; i >= 0; i--) if (guziki.get(i).ma(a, b)) { Runnable r = guziki.get(i).akcja; if (r != null) r.run(); return; }
		if (guzik == 0 && (rog = rogPod(x, y)) >= 0) { przedRuchem = stan(); float s = wybrany.skala(); zlapX = rog % 2 == 0 ? wybrany.px(width) + wybrany.w * s : wybrany.px(width); zlapY = rog < 2 ? wybrany.py(height) + wybrany.h * s : wybrany.py(height); return; }
		Modul m = pod(x, y); boolean shift = Rys.shift(minecraft); if (m == null) { if (!shift) { grupa.clear(); wybrany = null; } return; }
		if (guzik == 1) { zapamietaj(); if (!grupa.contains(m)) { grupa.clear(); grupa.add(m); } grupa.forEach(q -> q.u().wl = false); grupa.clear(); wybrany = null; return; }
		long t = System.currentTimeMillis(); if (m == wybrany && t - ostKlik < 320 && !shift) { ustawienia(); return; } ostKlik = t;
		if (shift) { if (!grupa.add(m)) { grupa.remove(m); wybrany = grupa.stream().findFirst().orElse(null); return; } } else if (!grupa.contains(m)) { grupa.clear(); grupa.add(m); } wybrany = m; trzymany = m; przedRuchem = stan(); ruszony = false; kx = x; ky = y; dx = x - m.px(width); dy = y - m.py(height);
	}
	private void ustawienia() { if (wybrany == null) return; zapamietaj(); trzymany = null; minecraft.setScreen(new Menu(this, wybrany)); }
	@Override void ciagnij(double x, double y) {
		if (rog >= 0) { rozciagnij(x, y); return; } if (trzymany == null || !ruszony && Math.hypot(x - kx, y - ky) < 1.5) return; ruszony = true; float px = trzymany.px(width), py = trzymany.py(height); ustaw(trzymany, x - dx, y - dy, !Rys.alt(minecraft)); float mx = trzymany.px(width) - px, my = trzymany.py(height) - py; for (Modul m : grupa) if (m != trzymany) ustawTu(m, m.px(width) + mx, m.py(height) + my);
	}
	/** Rozciąganie za róg: przeciwny róg zostaje w miejscu. Blisko wielkości, w której litery są ostre, element sam na nią wskakuje. */
	private void rozciagnij(double x, double y) {
		Modul m = wybrany; float g = Ustawienia.u.wielkosc / 100f, gs = (float) minecraft.getWindow().getGuiScale(); double s = Math.max(Math.abs(x - zlapX) / m.w, Math.abs(y - zlapY) / m.h) / g; s = Math.max(.3, Math.min(6, s)); boolean ostro = false;
		if (!Rys.alt(minecraft)) { double q = s * g * gs; long k = Math.max(1, Math.round(q)); if (Math.abs(q - k) < .16) { s = k / (g * gs); ostro = true; } else s = Math.round(s * 50) / 50.0; } m.u().s = (float) Math.max(.3, Math.min(6, s)); float w = m.w * m.skala(), h = m.h * m.skala(); ustawTu(m, rog % 2 == 0 ? zlapX - w : zlapX, rog < 2 ? zlapY - h : zlapY); napis = Math.round(m.u().s * 100) + "%" + (ostro ? t(", ostre litery", ", sharp text") : ""); napisDo = System.currentTimeMillis() + 900;
	}

	private void ustawTu(Modul m, double x, double y) { float s = m.skala(); m.u().x = ulamek(x, width - m.w * s); m.u().y = ulamek(y, height - m.h * s); }
	/** Ustawia lewy górny róg elementu i szuka linii, do której warto go przyciągnąć. */
	private void ustaw(Modul m, double x, double y, boolean przyciagaj) {
		float s = m.skala(), w = m.w * s, h = m.h * s; pion = poziom = null;
		if (przyciagaj) {
			double nx = 5, ny = 5; double cx = x, cy = y;
			List<float[]> obce = new ArrayList<>(); obce.add(new float[]{0, 0, width, height});
			for (Modul o : Moduly.WSZYSTKIE) if (o != m && !grupa.contains(o) && o.u().wl && !o.pusty()) obce.add(new float[]{o.px(width), o.py(height), o.px(width) + o.w * o.skala(), o.py(height) + o.h * o.skala()});
			for (float[] o : obce) {
				boolean ekran = o == obce.get(0); float mg = ekran ? 3 : 2;
				float[][] lx = {{o[0], 0}, {o[2], w}, {(o[0] + o[2]) / 2, w / 2}, {o[2], ekran ? w + mg : -mg}, {o[0], ekran ? -mg : w + mg}}, ly = {{o[1], 0}, {o[3], h}, {(o[1] + o[3]) / 2, h / 2}, {o[3], ekran ? h + mg : -mg}, {o[1], ekran ? -mg : h + mg}};
				for (float[] l : lx) { double d = Math.abs(l[0] - l[1] - x); if (d < nx) { nx = d; cx = l[0] - l[1]; pion = l[0]; } }
				for (float[] l : ly) { double d = Math.abs(l[0] - l[1] - y); if (d < ny) { ny = d; cy = l[0] - l[1]; poziom = l[0]; } }
			}
			x = siatka && nx == 5 ? Math.round(x / 8) * 8 : cx; y = siatka && ny == 5 ? Math.round(y / 8) * 8 : cy;
		}
		ustawTu(m, x, y);
	}
	private static float ulamek(double v, float ile) { return ile <= 0 ? 0 : (float) Math.max(0, Math.min(1, v / ile)); }

	@Override void pusc() { if ((ruszony || rog >= 0) && przedRuchem != null) dopisz(przedRuchem); przedRuchem = null; trzymany = null; rog = -1; ruszony = false; pion = poziom = null; }
	@Override public boolean mouseScrolled(double x, double y, double a, double b) { Modul m = pod(x, y); if (m != null) { zapamietaj(); if (!grupa.contains(m)) { grupa.clear(); grupa.add(m); } wybrany = m; for (Modul q : grupa) wielkosc(q, b > 0 ? .05f : -.05f); } return true; }
	/** Przyciski i kółko: element rośnie od swojego środka. */
	private void wielkosc(Modul m, float o) { float s = m.skala(), cx = m.px(width) + m.w * s / 2, cy = m.py(height) + m.h * s / 2; boolean lewo = m.u().x < .02f, prawo = m.u().x > .98f, gora = m.u().y < .02f, dol = m.u().y > .98f; m.u().s = Math.round(Math.max(.3f, Math.min(6, m.u().s + o)) * 20) / 20f; float n = m.skala(), fx = m.u().x, fy = m.u().y; ustawTu(m, cx - m.w * n / 2, cy - m.h * n / 2); if (lewo || prawo) m.u().x = fx; if (gora || dol) m.u().y = fy; napis = Math.round(m.u().s * 100) + "%"; napisDo = System.currentTimeMillis() + 900; }
	@Override boolean klawisz(int kod) {
		boolean ctrl = Rys.ctrl(minecraft); if (ctrl && kod == GLFW.GLFW_KEY_Z) { przywroc(wstecz, dalej); return true; } if (ctrl && kod == GLFW.GLFW_KEY_Y) { przywroc(dalej, wstecz); return true; } if (ctrl && kod == GLFW.GLFW_KEY_A) { grupa.clear(); for (Modul m : Moduly.WSZYSTKIE) if (m.u().wl) grupa.add(m); wybrany = grupa.stream().findFirst().orElse(null); return true; }
		if (wybrany == null) return false;
		int k = Rys.shift(minecraft) ? 8 : 1, x = kod == GLFW.GLFW_KEY_LEFT ? -k : kod == GLFW.GLFW_KEY_RIGHT ? k : 0, y = kod == GLFW.GLFW_KEY_UP ? -k : kod == GLFW.GLFW_KEY_DOWN ? k : 0;
		if (x != 0 || y != 0) { zapamietaj(); for (Modul m : grupa) ustawTu(m, m.px(width) + x, m.py(height) + y); return true; }
		if (kod == GLFW.GLFW_KEY_DELETE || kod == GLFW.GLFW_KEY_BACKSPACE) { zapamietaj(); grupa.forEach(m -> m.u().wl = false); grupa.clear(); wybrany = null; return true; }
		if (kod == GLFW.GLFW_KEY_ENTER) { ustawienia(); return true; } return false;
	}

	@Override public void render(GuiGraphics g, int mx, int my, float d) {
		if (minecraft.player == null) renderPanorama(g, d); g.fill(0, 0, width, height, 0x73000000); if (siatka) { for (int i = 8; i < width; i += 8) g.fill(i, 0, i + 1, height, i % 40 == 0 ? 0x18FFFFFF : 0x0CFFFFFF); for (int i = 8; i < height; i += 8) g.fill(0, i, width, i + 1, i % 40 == 0 ? 0x18FFFFFF : 0x0CFFFFFF); }
		int akcent = Ustawienia.akcent(); boolean rusza = trzymany != null && ruszony || rog >= 0; Modul nad = trzymany != null ? trzymany : rog >= 0 ? wybrany : pod(mx, my);
		for (Modul m : Moduly.WSZYSTKIE) if (m.u().wl) { m.rysuj(g, minecraft, true); if (m.pusty()) continue; obrys(g, m, grupa.contains(m) ? akcent : m == nad ? 0xFFFFFFFF : 0x40FFFFFF); }
		if (wybrany != null && wybrany.u().wl && grupa.size() < 2) { float a = wybrany.px(width), b = wybrany.py(height), s = wybrany.skala(); int pod = rogPod(mx, my); for (int i = 0; i < 4; i++) { int x = Math.round(i % 2 == 0 ? a : a + wybrany.w * s), y = Math.round(i < 2 ? b : b + wybrany.h * s), q = i == pod || i == rog ? 3 : 2; g.fill(x - q - 1, y - q - 1, x + q + 1, y + q + 1, 0xFF000000); g.fill(x - q, y - q, x + q, y + q, 0xFFFFFFFF); } }
		if (pion != null) { int x = Math.min(width - 1, Math.round(pion)); g.fill(x, 0, x + 1, height, akcent); }
		if (poziom != null) { int y = Math.min(height - 1, Math.round(poziom)); g.fill(0, y, width, y + 1, akcent); }
		guziki.clear(); Rys r = Rys.start(g, minecraft); double a = Rys.mysz(minecraft, mx), b = Rys.mysz(minecraft, my);
		if (System.currentTimeMillis() < napisDo && wybrany != null) { int s = r.szerG(napis) + 18, x = (int) Math.max(4, Math.min(r.w - s - 4, a + 14)), y = (int) Math.max(4, b - 26); r.prost(x, y, s, 22, 6, 0xF2000000); r.gruby(napis, x + 9, y + 11, 0xFFFFFFFF); } if (rusza) { r.koniec(); return; }
		// Panel ucieka na górę, gdy wybrany element leży na dole ekranu pośrodku.
		boolean gora = wybrany != null && wybrany.py(height) > height * .6 && Math.abs(wybrany.px(width) + wybrany.w * wybrany.skala() / 2 - width / 2f) < width * .3;
		int w = Math.min(640, r.w - 20), h = 98, x = (r.w - w) / 2, y = gora ? 14 : r.h - h - 58; r.ramka(x, y, w, h, 14, 0xF20E0E10, 0xFF6A6A74); guziki.add(new Guzik(x, y, w, h, null, null));
		if (wybrany != null) wybor(r, x, y, w, a, b);
		else { r.gruby(t("Przeciągnij element, a za róg zmień jego wielkość", "Drag an element, pull a corner to resize"), x + 16, y + 20, 0xFFFFFFFF); r.tekst(r.utnij(t("Dwa kliknięcia: wszystkie ustawienia. Prawy przycisk chowa. Shift zaznacza kilka. Ctrl+Z cofa.", "Double click: all settings. Right click hides. Shift selects many. Ctrl+Z undoes."), w - 32, false), x + 16, y + 38, 0xFFA4A4AB); }
		int gx = x + 12, gy = y + 60; gx = guzik(r, gx, gy, Ikony.PLUS, t("Dodaj element", "Add element"), a, b, () -> minecraft.setScreen(new DodajOkno(this, this::dodaj))); gx = guzik(r, gx, gy, Ikony.LAYOUT, t("Układy", "Layouts"), a, b, () -> minecraft.setScreen(new UkladyOkno(this, this::zapamietaj).karta(0))); gx = guzik(r, gx, gy, Ikony.PALETTE, t("Motywy", "Themes"), a, b, () -> minecraft.setScreen(new UkladyOkno(this, this::zapamietaj).karta(1)));
		gx += 6; maly(r, gx, gy, Ikony.ARROW_U_UP_LEFT, t("Cofnij (Ctrl+Z)", "Undo (Ctrl+Z)"), false, !wstecz.isEmpty(), a, b, () -> przywroc(wstecz, dalej)); maly(r, gx + 30, gy, Ikony.ARROW_U_UP_RIGHT, t("Ponów (Ctrl+Y)", "Redo (Ctrl+Y)"), false, !dalej.isEmpty(), a, b, () -> przywroc(dalej, wstecz)); maly(r, gx + 60, gy, Ikony.SQUARES_FOUR, t("Siatka", "Grid"), siatka, true, a, b, () -> siatka = !siatka);
		int gw = r.szerG(t("Gotowe", "Done")) + 28; r.prost(x + w - gw - 12, gy, gw, 26, 8, akcent); r.srodek(t("Gotowe", "Done"), x + w - gw / 2 - 12, gy + 13, 0xFF000000); guziki.add(new Guzik(x + w - gw - 12, gy, gw, 26, this::onClose, null));
		for (Guzik q : guziki) if (q.opis != null && q.ma(a, b)) { int s = r.szer(q.opis) + 16, px = (int) Math.max(4, Math.min(r.w - s - 4, a - s / 2.0)); r.ramka(px, q.y - 28, s, 22, 5, 0xFF050506, 0xFF6A6A74); r.tekst(q.opis, px + 8, q.y - 17, 0xFFFFFFFF); break; }
		r.koniec();
	}
	private void dodaj(Modul m) { zapamietaj(); m.u().wl = true; m.odswiez(minecraft, true); if (m.u().x == 0 && m.u().y == 0) { m.u().x = .5f; m.u().y = .4f; } grupa.clear(); grupa.add(m); wybrany = m; }

	private void wybor(Rys r, int x, int y, int w, double a, double b) {
		Modul m = wybrany; Ustawienia.Hud u = m.u(); int gx = x + w - 12 - 26; maly(r, gx, y + 15, Ikony.EYE_SLASH, t("Schowaj", "Hide"), false, true, a, b, () -> { zapamietaj(); grupa.forEach(q -> q.u().wl = false); grupa.clear(); wybrany = null; });
		int gw = r.szerG(t("Ustawienia", "Settings")) + 38; gx -= gw + 4; Guzik k0 = new Guzik(gx, y + 15, gw, 26, this::ustawienia, null); guziki.add(k0); r.prost(gx, y + 15, gw, 26, 8, k0.ma(a, b) ? 0xFFFFFFFF : 0xFFD6D6DB); r.ikona(Ikony.GEAR_SIX, gx + 16, y + 28, 0xFF000000); r.gruby(t("Ustawienia", "Settings"), gx + 27, y + 28, 0xFF000000);
		gx -= 30; maly(r, gx, y + 15, Ikony.ALIGN_CENTER_HORIZONTAL, t("Na środek", "Center"), false, true, a, b, () -> { zapamietaj(); grupa.forEach(q -> q.u().x = .5f); });
		gx -= 30; maly(r, gx, y + 15, Ikony.PLUS, t("Większy", "Bigger"), false, true, a, b, () -> { zapamietaj(); grupa.forEach(q -> wielkosc(q, .05f)); }); String s = Math.round(u.s * 100) + "%"; r.srodek(s, gx - 20, y + 28, 0xFFFFFFFF); gx -= 66; maly(r, gx, y + 15, Ikony.MINUS, t("Mniejszy", "Smaller"), false, true, a, b, () -> { zapamietaj(); grupa.forEach(q -> wielkosc(q, -.05f)); });
		gx -= 8; if (w > 520) for (int i = Ustawienia.KOLORY.length - 1; i >= 0; i--) { int k = i, sx = gx - 8; if (u.kolor == i) { r.kolo(sx, y + 28, 8, 0xFFFFFFFF); r.kolo(sx, y + 28, 6, 0xFF0E0E10); } r.kolo(sx, y + 28, 4, Ustawienia.kolor(i)); guziki.add(new Guzik(sx - 7, y + 18, 14, 20, () -> { zapamietaj(); int n = u.kolor == k ? -1 : k; grupa.forEach(q -> q.u().kolor = n); }, null)); gx -= 15; }
		int sz = gx - x - 44; r.ikona(m.ikona, x + 24, y + 28, Ustawienia.akcent()); if (grupa.size() > 1) { r.gruby(t("Zaznaczone: ", "Selected: ") + grupa.size(), x + 38, y + 28, 0xFFFFFFFF); return; } r.gruby(r.utnij(m.nazwa(), sz, true), x + 38, y + 21, 0xFFFFFFFF); r.tekst(r.utnij(m.opis(), sz, false), x + 38, y + 36, 0xFFA4A4AB);
	}
	private int guzik(Rys r, int x, int y, String ikona, String s, double a, double b, Runnable akcja) { int w = r.szerG(s) + 38; Guzik k = new Guzik(x, y, w, 26, akcja, null); guziki.add(k); if (FHClient.PROBA) Okno.GDZIE.put(s, new int[]{x + w / 2, y + 13}); r.prost(x, y, w, 26, 8, k.ma(a, b) ? 0xFF34343A : 0xFF222226); r.ikona(ikona, x + 16, y + 13, 0xFFFFFFFF); r.gruby(s, x + 27, y + 13, 0xFFFFFFFF); return x + w + 6; }
	private void maly(Rys r, int x, int y, String ikona, String opis, boolean wl, boolean mozna, double a, double b, Runnable akcja) { Guzik k = new Guzik(x, y, 26, 26, mozna ? akcja : null, opis); guziki.add(k); r.prost(x, y, 26, 26, 8, wl ? 0xFFFFFFFF : mozna && k.ma(a, b) ? 0xFF34343A : 0xFF222226); r.ikona(ikona, x + 13, y + 13, wl ? 0xFF000000 : mozna ? 0xFFFFFFFF : 0xFF5A5A62); }

	private void obrys(GuiGraphics g, Modul m, int k) {
		int a = Math.round(m.px(width)) - 1, b = Math.round(m.py(height)) - 1, c = (int) Math.ceil(a + 2 + m.w * m.skala()), e = (int) Math.ceil(b + 2 + m.h * m.skala());
		g.fill(a, b, c, b + 1, k); g.fill(a, e - 1, c, e, k); g.fill(a, b + 1, a + 1, e - 1, k); g.fill(c - 1, b + 1, c, e - 1, k);
	}
	/** Dla menu i testu w grze: od razu zaznacza element. */
	void pokaz(Modul m) { wybrany = m; grupa.clear(); if (m != null) grupa.add(m); }
	@Override public void onClose() { Ustawienia.zapisz(); minecraft.setScreen(wroc); }
}
