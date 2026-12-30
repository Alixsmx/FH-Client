package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** Wspólna podstawa okien FH Client. Przycisk rysujemy i od razu zapamiętujemy, co robi po kliknięciu. */
abstract class Okno extends Ekran {
	static final int BIALY = 0xFFFFFFFF, CICHY = 0xFFA4A4AB, CZARNY = 0xFF000000, KARTA = 0xFF1A1A1D, NAD = 0xFF26262B, RAMKA = 0xFF35353B, SZARY = 0xFF6A6A74;
	private record Strefa(int x, int y, int w, int h, Runnable akcja) { }
	private List<Strefa> strefy = new ArrayList<>(), rysowane = new ArrayList<>(); private final Map<String, Float> ruch = new HashMap<>();
	final Screen wroc; final String tytul, ikona; Rys r; double a, b; float krok, przewin, cel; int x, y, w, h, tx, ty, tw, th, wys; String szukaj = ""; boolean pisze; int maksW = 860, maksH = 470;
	private final long start = Zegar.ms(); private long ostatnio = start, dymekDo; private String dymek = ""; String podpowiedz; private int gy0, gy1 = Integer.MAX_VALUE;

	Okno(Screen wroc, String tytul, String ikona) { this.wroc = wroc; this.tytul = tytul; this.ikona = ikona; }
	/** Treść okna: miejsce to tx, ty, tw, th. */
	abstract void rysuj();
	void pisano() { }
	void dymek(String s) { dymek = s; dymekDo = Zegar.ms() + 4500 + s.length() * 30L; }

	/** Miejsce, które można kliknąć. Zwraca true, gdy jest nad nim mysz. */
	boolean strefa(int x, int y, int w, int h, Runnable akcja) {
		int g = Math.max(y, gy0), d = Math.min(y + h, gy1); if (d <= g) return false; if (akcja != null) rysowane.add(new Strefa(x, g, w, d - g, akcja)); return a >= x && b >= g && a < x + w && b < d;
	}
	/** Tylko w testach: gdzie na ekranie jest przycisk o tej nazwie. */
	static final Map<String, int[]> GDZIE = new HashMap<>();
	/** Płynne przejście 0-1 dla elementu o tej nazwie. */
	float ruch(String id, boolean wl) { float v = ruch.getOrDefault(id, wl && id.startsWith("!") ? 1f : 0f); v += ((wl ? 1 : 0) - v) * krok; if (Math.abs(v - (wl ? 1 : 0)) < .01f) v = wl ? 1 : 0; ruch.put(id, v); return v; }

	void guzik(String ikona, String nazwa, int x, int y, int w, int h, boolean glowny, Runnable akcja) {
		if (FHClient.PROBA) GDZIE.put(nazwa, new int[]{x + w / 2, y + h / 2}); boolean n = strefa(x, y, w, h, akcja) && akcja != null; float m = ruch(nazwa + x + y, n); int k = Ustawienia.akcent(), c = akcja == null ? 0xFF74747C : glowny ? CZARNY : BIALY;
		if (glowny && akcja != null) r.prost(x, y, w, h, 8, Rys.miks(k, k == BIALY ? 0xFFD2D2D8 : BIALY, m * (k == BIALY ? 1 : .3f))); else r.ramka(x, y, w, h, 8, Rys.miks(0xF0161619, 0xFF2A2A30, m), Rys.miks(akcja == null ? 0xFF2A2A2F : 0xFF4A4A52, BIALY, m));
		boolean ma = ikona != null; String s = r.utnij(nazwa, w - (ma ? 38 : 16), true); int sz = r.szerG(s) + (ma ? 20 : 0), lx = h >= 40 && ma ? x + 16 : x + (w - sz) / 2; if (ma) r.ikona(ikona, lx + 7, y + h / 2, glowny ? c : akcja == null ? c : k); r.gruby(s, lx + (ma ? h >= 40 ? 24 : 20 : 0), y + h / 2, c);
	}
	/** Kwadratowy przycisk z samą ikoną; nazwa pokazuje się po najechaniu. */
	void ikonka(String ikona, String nazwa, int x, int y, int d, boolean wl, Runnable akcja) {
		if (FHClient.PROBA) GDZIE.put(nazwa, new int[]{x + d / 2, y + d / 2}); boolean n = strefa(x, y, d, d, akcja); float m = ruch(nazwa + x + y, n || wl); r.ramka(x, y, d, d, 8, Rys.miks(0xF0161619, wl ? BIALY : 0xFF2A2A30, m), Rys.miks(0xFF4A4A52, BIALY, m)); r.ikona(ikona, x + d / 2, y + d / 2, wl ? CZARNY : Rys.miks(0xFFD6D6DB, BIALY, m)); if (n) podpowiedz = nazwa;
	}
	void przelacznik(String nazwa, String opis, int x, int y, int w, boolean wl, Runnable akcja) {
		boolean n = strefa(x, y, w, 40, akcja); float m = ruch("!" + nazwa, wl); r.ramka(x, y, w, 40, 8, n ? NAD : KARTA, n ? 0xFF9A9AA2 : RAMKA); r.gruby(r.utnij(nazwa, w - 66, true), x + 14, y + (opis == null ? 20 : 14), BIALY); if (opis != null) r.tekst(r.utnij(opis, w - 66, false), x + 14, y + 27, CICHY);
		int k = x + w - 44; r.prost(k, y + 12, 30, 16, 8, Rys.miks(0xFF313137, Ustawienia.akcent(), m)); r.kolo(k + 8 + Math.round(m * 14), y + 20, 6, Rys.miks(0xFFD6D6DB, CZARNY, m));
	}
	void zakladki(String[] n, int nr, int x, int y, java.util.function.IntConsumer s) { for (int i = 0; i < n.length; i++) { int k = i, sz = r.szerG(n[i]) + 24; boolean nad = strefa(x, y, sz, 28, () -> s.accept(k)); r.prost(x, y, sz, 28, 8, i == nr ? BIALY : nad ? NAD : KARTA); r.gruby(n[i], x + 12, y + 14, i == nr ? CZARNY : nad ? BIALY : CICHY); x += sz + 6; } }
	void pole(String podpis, int x, int y, int w) { boolean n = strefa(x, y, w, 28, () -> pisze = true); r.ramka(x, y, w, 28, 8, 0xFF0A0A0C, pisze || n ? BIALY : 0xFF4A4A52); r.ikona(Ikony.MAGNIFYING_GLASS, x + 15, y + 14, CICHY); r.tekst(szukaj.isEmpty() && !pisze ? podpis : r.utnij(szukaj, w - 44, false) + (pisze && Zegar.ms() / 500 % 2 == 0 ? "|" : ""), x + 28, y + 14, szukaj.isEmpty() && !pisze ? CICHY : BIALY); }
	/** Przewijana część okna: rysuj wewnątrz, zaczynając od zwróconego y, a na końcu podaj, ile zajęło. */
	int lista(int y, int h) { r.wytnij(tx - 2, y, tw + 4, h); gy0 = y; gy1 = y + h; float maks = Math.max(0, wys - h); cel = Math.max(0, Math.min(maks, cel)); przewin += (cel - przewin) * krok; if (Math.abs(cel - przewin) < .5f) przewin = cel; if (maks > 0) { int s = Math.max(24, h * h / wys); r.prost(tx + tw - 2, y + Math.round((h - s) * Math.min(1, przewin / maks)), 4, s, 2, 0xFF55555E); } return y - Math.round(przewin); }
	void koniecListy(int wysokosc) { wys = wysokosc; r.koniecWycinka(); gy0 = 0; gy1 = Integer.MAX_VALUE; }
	void srodek(String s, int y, int k) { r.tekst(s, tx + (tw - r.szer(s)) / 2, y, k); }

	// ── Pola tekstowe, suwaki i kolory ──
	private record PoleT(String id, String tresc, int maks, java.util.function.Consumer<String> ustaw) { }
	private String poleId; private PoleT poleT; private java.util.function.DoubleConsumer suwakU; private int suwakX, suwakW; private final List<String> kolejnosc = new ArrayList<>();
	/** Podpisane pole do pisania. Każda litera od razu trafia do ustaw. */
	void tekst(String id, String podpis, String tresc, int maks, int x, int y, int w, java.util.function.Consumer<String> ustaw) {
		if (FHClient.PROBA) GDZIE.put(id, new int[]{x + w / 2, y + 29}); kolejnosc.add(id); boolean on = id.equals(poleId), n = strefa(x, y + 14, w, 30, () -> poleId = id); if (on) poleT = new PoleT(id, tresc, maks, ustaw); r.gruby(podpis, x, y + 5, CICHY); r.ramka(x, y + 14, w, 30, 8, 0xFF0A0A0C, on || n ? BIALY : 0xFF4A4A52); String s = tresc; while (s.length() > 1 && r.szer(s) > w - 28) s = s.substring(on ? 1 : 0, on ? s.length() : s.length() - 1); r.tekst(s + (on && Zegar.ms() / 500 % 2 == 0 ? "|" : ""), x + 12, y + 29, BIALY);
	}
	void suwak(String nazwa, String wartosc, double ile, int x, int y, int w, java.util.function.DoubleConsumer ustaw) {
		boolean n = strefa(x, y, w, 40, () -> { suwakU = ustaw; suwakX = x + 14; suwakW = w - 28; ustaw.accept(Math.max(0, Math.min(1, (a - x - 14) / (w - 28)))); }); r.ramka(x, y, w, 40, 8, n ? NAD : KARTA, n ? 0xFF9A9AA2 : RAMKA); r.tekst(r.utnij(nazwa, w - 34 - r.szerG(wartosc), false), x + 14, y + 13, BIALY); r.gruby(wartosc, x + w - 14 - r.szerG(wartosc), y + 13, Ustawienia.akcent()); int q = (int) Math.round((w - 28) * Math.max(0, Math.min(1, ile))); r.prost(x + 14, y + 26, w - 28, 4, 2, 0xFF313137); if (q > 3) r.prost(x + 14, y + 26, q, 4, 2, Ustawienia.akcent()); r.kolo(x + 14 + q, y + 28, 6, BIALY);
	}
	/** Osiem kolorów i dziewiąte kółko na dowolny inny. */
	void paleta(int obecny, int x, int y, java.util.function.IntConsumer s) {
		for (int i = 0; i <= Ustawienia.KOLORY.length; i++) { int k = i, cx = x + i * 28 + 12; boolean inny = i == Ustawienia.KOLORY.length, w = inny ? obecny >= Ustawienia.WLASNY : obecny == i; boolean n = strefa(cx - 13, y - 13, 26, 26, () -> { if (inny) minecraft.setScreen(new KolorOkno(this, obecny < 0 ? 0 : obecny, s)); else s.accept(k); }); if (w || n) { r.kolo(cx, y, 12, w ? BIALY : SZARY); r.kolo(cx, y, 10, 0xFF0C0C0E); } r.kolo(cx, y, 8, inny ? w ? Ustawienia.kolor(obecny) : 0xFF2A2A30 : Ustawienia.kolor(i)); if (inny && !w) r.ikona(Ikony.PLUS, cx, y, BIALY); if (n && inny) podpowiedz = t("Dowolny kolor", "Any color"); }
	}
	/** Tekst zawijany do szerokości. Zwraca y pod ostatnią linią. */
	int akapit(String s, int x, int y, int w, int maksLinii, int k) { String z = ""; int n = 0; for (String q : s.split(" ")) { String p = z.isEmpty() ? q : z + " " + q; if (r.szer(p) > w && !z.isEmpty()) { if (++n == maksLinii) { r.tekst(r.utnij(p, w, false), x, y, k); return y + 14; } r.tekst(z, x, y, k); y += 14; z = q; } else z = p; } if (!z.isEmpty()) { r.tekst(r.utnij(z, w, false), x, y, k); y += 14; } return y; }
	@Override void ciagnij(double mx, double my) { if (suwakU != null) suwakU.accept(Math.max(0, Math.min(1, (Rys.mysz(minecraft, mx) - suwakX) / suwakW))); }
	@Override void pusc() { suwakU = null; }

	boolean panel() { return true; }
	@Override public void render(GuiGraphics g, int mx, int my, float d) {
		long n = Zegar.ms(); krok = Math.min(1, (n - ostatnio) / 80f); ostatnio = n; float we = Zegar.wyhamuj((n - start) / 220f);
		if (minecraft.level == null) renderPanorama(g, d); if (panel()) g.fill(0, 0, width, height, (int) (we * 0x96) << 24);
		r = Rys.start(g, minecraft); a = Rys.mysz(minecraft, mx); b = Rys.mysz(minecraft, my); rysowane = new ArrayList<>(); podpowiedz = null; kolejnosc.clear(); poleT = null;
		if (panel()) {
			w = Math.min(maksW, r.w - 32); h = Math.min(maksH, r.h - 32); x = (r.w - w) / 2; y = (r.h - h) / 2 + Math.round((1 - we) * 16); r.ramka(x, y, w, h, 18, 0xFA0C0C0E, SZARY); r.prost(x + 16, y + 14, 30, 30, 8, Ustawienia.akcent()); r.ikona(ikona, x + 31, y + 29, CZARNY); r.tytul(tytul, x + 56, y + 27, BIALY);
			ikonka(Ikony.X, t("Zamknij (Esc)", "Close (Esc)"), x + w - 42, y + 15, 28, false, this::onClose); tx = x + 18; ty = y + 58; tw = w - 36; th = h - 74;
		} else { x = y = 0; w = r.w; h = r.h; }
		rysuj(); strefy = rysowane; ozdoby();
		if (podpowiedz != null) { int s = r.szer(podpowiedz) + 16, px = (int) Math.max(4, Math.min(r.w - s - 4, a - s / 2.0)), py = (int) (b < 40 ? b + 18 : b - 30); r.ramka(px, py, s, 22, 5, 0xFF050506, 0xFF6A6A74); r.tekst(podpowiedz, px + 8, py + 11, BIALY); }
		if (n < dymekDo) {
			List<String> l = new ArrayList<>(); String z = ""; int max = Math.min(560, r.w - 60); for (String q : dymek.split(" ")) { String p = z.isEmpty() ? q : z + " " + q; if (r.szer(p) > max && !z.isEmpty()) { l.add(z); z = q; } else z = p; } l.add(z); int s = 28, hh = l.size() * 15 + 18; for (String q : l) s = Math.max(s, r.szer(q) + 28);
			r.ramka((r.w - s) / 2, r.h - 26 - hh, s, hh, 9, 0xFF050506, BIALY); for (int i = 0; i < l.size(); i++) r.tekst(l.get(i), (r.w - s) / 2 + 14, r.h - 26 - hh + 17 + i * 15, BIALY);
		}
		r.koniec();
	}
	void ozdoby() { }

	@Override void klik(double mx, double my, int guzik) { double p = Rys.mysz(minecraft, mx), q = Rys.mysz(minecraft, my); a = p; b = q; pisze = false; poleId = null; for (int i = strefy.size() - 1; i >= 0; i--) { Strefa s = strefy.get(i); if (p >= s.x && q >= s.y && p < s.x + s.w && q < s.y + s.h) { s.akcja.run(); return; } } if (panel() && (p < x || q < y || p > x + w || q > y + h)) onClose(); }
	@Override public boolean mouseScrolled(double mx, double my, double c, double d) { cel -= (float) d * 56; return true; }
	@Override boolean klawisz(int kod) {
		PoleT p = poleT; if (p != null && p.id.equals(poleId)) {
			if (kod == GLFW.GLFW_KEY_BACKSPACE) { if (!p.tresc.isEmpty()) { String n = Rys.ctrl(minecraft) ? "" : p.tresc.substring(0, p.tresc.offsetByCodePoints(p.tresc.length(), -1)); p.ustaw.accept(n); poleT = new PoleT(p.id, n, p.maks, p.ustaw); } return true; } if (kod == GLFW.GLFW_KEY_V && Rys.ctrl(minecraft)) { String s = p.tresc + minecraft.keyboardHandler.getClipboard().replaceAll("[\\p{Cntrl}]", " "); p.ustaw.accept(s.substring(0, Math.min(p.maks, s.length()))); return true; }
			if (kod == GLFW.GLFW_KEY_TAB) { int i = kolejnosc.indexOf(poleId); poleId = kolejnosc.get((i + 1) % kolejnosc.size()); return true; } if (kod == GLFW.GLFW_KEY_ENTER || kod == GLFW.GLFW_KEY_ESCAPE) { poleId = null; return true; }
		}
		if (pisze && kod == GLFW.GLFW_KEY_BACKSPACE) { if (!szukaj.isEmpty()) { szukaj = szukaj.substring(0, szukaj.length() - 1); pisano(); } return true; }
		if (pisze && (kod == GLFW.GLFW_KEY_ENTER || kod == GLFW.GLFW_KEY_ESCAPE)) { pisze = false; return true; } return false;
	}
	@Override boolean znak(int c) { PoleT p = poleT; if (p != null && p.id.equals(poleId)) { if (c >= 32 && p.tresc.length() < p.maks) { String n = p.tresc + Character.toString(c); p.ustaw.accept(n); poleT = new PoleT(p.id, n, p.maks, p.ustaw); } return true; } if (!pisze || c < 32 || szukaj.length() > 60) return false; szukaj += Character.toString(c); pisano(); return true; }
	@Override public void onClose() { minecraft.setScreen(wroc); }
}
