package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** Rysowanie własnego celownika piksel po pikselu: pędzel, gumka, wiadro, lustro, przesuwanie, pliki i kod dla kolegi. */
final class CelownikOkno extends Okno {
	private static final int PEDZEL = 0, GUMKA = 1, WIADRO = 2, PIPETA = 3; private static int narzedzie, lustro = 2, kolor = 0;
	private int nr, n = 15; private int[] p = new int[15 * 15]; private final Deque<int[]> wstecz = new ArrayDeque<>(), dalej = new ArrayDeque<>(); private boolean maluje, zmieniony; private int guzikMyszy = -1;
	/** nr: który własny celownik. -1: pierwszy wolny, z rysunkiem obecnego gotowego. */
	CelownikOkno(Screen wroc, int nr) {
		super(wroc, t("Własny celownik", "Custom crosshair"), Ikony.CROSSHAIR); maksW = 860; maksH = 500; Ustawienia u = Ustawienia.u; if (nr < 0) { nr = 0; for (int i = 0; i < 3; i++) if (Celownik.zKodu(u.celownikWlasne[i]) == null) { nr = i; break; } }
		int c = u.celownik; otworz(nr); if (Celownik.zKodu(u.celownikWlasne[nr]) == null) { if (c >= 1 && c <= Celownik.GOTOWYCH) zWzoru(c); else zWzoru(1); }
	}
	private void otworz(int i) { nr = i; int[] s = Celownik.zKodu(Ustawienia.u.celownikWlasne[i]); if (s == null) { n = 15; p = new int[n * n]; } else { p = s.clone(); n = (int) Math.sqrt(p.length); } wstecz.clear(); dalej.clear(); }
	private void zWzoru(int typ) { Ustawienia u = Ustawienia.u; int[] s = Celownik.wzor(typ, Math.min(u.celownikWielkosc, 7), Math.min(u.celownikPrzerwa, 4), u.celownikGrubosc, Ustawienia.kolor(u.celownikKolor < 0 ? u.kolor : u.celownikKolor)); int r = 0; for (int y = 0; y < Celownik.N; y++) for (int x = 0; x < Celownik.N; x++) if (s[y * Celownik.N + x] != 0) r = Math.max(r, Math.max(Math.abs(x - Celownik.S), Math.abs(y - Celownik.S))); for (int q : Celownik.SIATKI) if (q / 2 >= r) { n = q; break; } p = Celownik.naSiatke(s, Celownik.N, n); zapisz(); }
	private void zapisz() { Ustawienia.u.celownikWlasne[nr] = Celownik.kod(p); Ustawienia.u.celownik = 7 + nr; zmieniony = true; }
	private void zapamietaj() { wstecz.addLast(p.clone()); if (wstecz.size() > 80) wstecz.removeFirst(); dalej.clear(); }
	private void cofnij(Deque<int[]> z, Deque<int[]> na) { if (z.isEmpty()) return; na.addLast(p.clone()); p = z.pollLast(); n = (int) Math.sqrt(p.length); zapisz(); }
	private void zmien(Runnable r) { zapamietaj(); r.run(); zapisz(); }

	private int bok() { return th / 33 * 33; }
	private void ustaw(int x, int y, int k) { if (x < 0 || y < 0 || x >= n || y >= n) return; p[y * n + x] = k; if (lustro > 0) p[y * n + n - 1 - x] = k; if (lustro > 1) { p[(n - 1 - y) * n + x] = k; p[(n - 1 - y) * n + n - 1 - x] = k; } }
	private void maluj(double mx, double my) {
		int c = bok() / n, x = (int) Math.floor((mx - tx - (bok() - c * n) / 2.0) / c), y = (int) Math.floor((my - ty - (bok() - c * n) / 2.0) / c); if (x < 0 || y < 0 || x >= n || y >= n) return; int s = p[y * n + x], k = Ustawienia.kolor(kolor); boolean gumka = narzedzie == GUMKA || guzikMyszy == 1;
		if (!gumka && narzedzie == PIPETA) { if ((s >>> 24) != 0) { kolor = Ustawienia.WLASNY | s & 0xFFFFFF; for (int i = 0; i < Ustawienia.KOLORY.length; i++) if (Ustawienia.KOLORY[i] == (s & 0xFFFFFF)) kolor = i; } narzedzie = PEDZEL; maluje = false; return; }
		if (!gumka && narzedzie == WIADRO) { if (s != k) wylej(x, y, s, k); maluje = false; return; } ustaw(x, y, gumka ? 0 : k);
	}
	private void wylej(int x, int y, int s, int k) { Deque<int[]> q = new ArrayDeque<>(); q.add(new int[]{x, y}); while (!q.isEmpty()) { int[] a = q.poll(); if (a[0] < 0 || a[1] < 0 || a[0] >= n || a[1] >= n || p[a[1] * n + a[0]] != s) continue; p[a[1] * n + a[0]] = k; for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) q.add(new int[]{a[0] + d[0], a[1] + d[1]}); } }
	private void przesun(int dx, int dy) { int[] w = new int[n * n]; for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int a = x - dx, b = y - dy; if (a >= 0 && b >= 0 && a < n && b < n) w[y * n + x] = p[b * n + a]; } p = w; }
	private void zPliku(List<Path> l) { try { int[] s = Celownik.zObrazka(Pliki.wczytaj(Files.readAllBytes(l.get(0)))); if (s == null) { dymek(t("Ten obrazek jest pusty", "This picture is empty")); return; } zmien(() -> { p = s; n = (int) Math.sqrt(s.length); }); dymek(t("Celownik z pliku gotowy", "Crosshair loaded")); } catch (Exception e) { dymek(t("Nie da się wczytać tego pliku: ", "Cannot read this file: ") + e.getMessage()); } }
	@Override public void onFilesDrop(List<Path> l) { if (!l.isEmpty()) zPliku(l); }

	@Override void rysuj() {
		int B = bok(), c = B / n, o = (B - c * n) / 2, gx0 = tx + o, gy0 = ty + o; r.g.fill(tx, ty, tx + B, ty + B, 0xFF08080A); for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int k = p[y * n + x], px = gx0 + x * c, py = gy0 + y * c; r.g.fill(px, py, px + c, py + c, (x + y) % 2 == 0 ? 0xFF1C1C20 : 0xFF232328); if ((k >>> 24) != 0) r.g.fill(px, py, px + c, py + c, k); }
		int m = n / 2; r.g.fill(gx0 + m * c, gy0, gx0 + m * c + 1, gy0 + n * c, 0x30FFFFFF); r.g.fill(gx0 + m * c + c - 1, gy0, gx0 + m * c + c, gy0 + n * c, 0x30FFFFFF); r.g.fill(gx0, gy0 + m * c, gx0 + n * c, gy0 + m * c + 1, 0x30FFFFFF); r.g.fill(gx0, gy0 + m * c + c - 1, gx0 + n * c, gy0 + m * c + c, 0x30FFFFFF);
		int hx = (int) Math.floor((a - gx0) / c), hy = (int) Math.floor((b - gy0) / c); if (hx >= 0 && hy >= 0 && hx < n && hy < n) for (int i = 0; i < (lustro == 0 ? 1 : lustro == 1 ? 2 : 4); i++) { int x = i % 2 == 0 ? hx : n - 1 - hx, y = i < 2 ? hy : n - 1 - hy, px = gx0 + x * c, py = gy0 + y * c, k = i == 0 ? BIALY : 0x80FFFFFF; r.g.fill(px, py, px + c, py + 1, k); r.g.fill(px, py + c - 1, px + c, py + c, k); r.g.fill(px, py, px + 1, py + c, k); r.g.fill(px + c - 1, py, px + c, py + c, k); }

		int x0 = tx + B + 18, w0 = tx + tw - x0, y = ty; for (int i = 0; i < 3; i++) { int k = i, zw = (w0 - 16) / 3; guzik(null, t("Własny ", "Custom ") + (i + 1), x0 + i * (zw + 8), y, zw, 28, nr == i, () -> { otworz(k); Ustawienia.u.celownik = 7 + k; if (Celownik.zKodu(Ustawienia.u.celownikWlasne[k]) == null) zWzoru(1); }); } y += 38;
		String[] ik = {Ikony.PENCIL_SIMPLE, Ikony.ERASER, Ikony.PAINT_BUCKET, Ikony.EYEDROPPER}, nz = {t("Pędzel", "Pencil"), t("Gumka (albo prawy przycisk)", "Eraser (or right button)"), t("Wypełnij", "Fill"), t("Pobierz kolor z rysunku", "Pick a color")}; for (int i = 0; i < 4; i++) { int k = i; ikonka(ik[i], nz[i], x0 + i * 38, y, 32, narzedzie == i, () -> narzedzie = k); }
		ikonka(Ikony.FLIP_HORIZONTAL, new String[]{t("Lustro: wyłączone", "Mirror: off"), t("Lustro: lewo i prawo", "Mirror: left and right"), t("Lustro: cztery strony", "Mirror: four sides")}[lustro], x0 + 164, y, 32, lustro > 0, () -> lustro = (lustro + 1) % 3); ikonka(Ikony.ARROW_U_UP_LEFT, t("Cofnij (Ctrl+Z)", "Undo (Ctrl+Z)"), x0 + 214, y, 32, false, () -> cofnij(wstecz, dalej)); ikonka(Ikony.ARROW_U_UP_RIGHT, t("Ponów (Ctrl+Y)", "Redo (Ctrl+Y)"), x0 + 252, y, 32, false, () -> cofnij(dalej, wstecz)); ikonka(Ikony.TRASH, t("Wyczyść wszystko", "Clear all"), x0 + 290, y, 32, false, () -> zmien(() -> Arrays.fill(p, 0))); y += 44;
		paleta(kolor, x0, y + 12, k -> { kolor = k; if (narzedzie != WIADRO) narzedzie = PEDZEL; }); y += 36;
		r.gruby(t("Siatka", "Grid"), x0, y + 14, CICHY); for (int i = 0; i < 4; i++) { int q = Celownik.SIATKI[i]; guzik(null, q + " x " + q, x0 + 54 + i * 66, y, 60, 28, n == q, () -> { if (q != n) zmien(() -> { p = Celownik.naSiatke(p, n, q); n = q; }); }); } y += 36;
		r.gruby(t("Przesuń", "Move"), x0, y + 14, CICHY); int[][] d = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}; String[] ds = {"<", ">", "^", "v"}; for (int i = 0; i < 4; i++) { int[] q = d[i]; guzik(null, ds[i], x0 + 54 + i * 36, y, 30, 28, false, () -> zmien(() -> przesun(q[0], q[1]))); } y += 38;
		r.gruby(t("Zacznij od gotowego", "Start from a preset"), x0, y + 6, CICHY); y += 16; int kw = (w0 - 30) / 6; for (int i = 1; i <= 6; i++) { int q = i, px = x0 + (i - 1) * (kw + 6); boolean nad = strefa(px, y, kw, 40, () -> { zapamietaj(); zWzoru(q); }); r.ramka(px, y, kw, 40, 8, nad ? NAD : KARTA, nad ? BIALY : RAMKA); Celownik.podglad(r, Celownik.wzor(i, 5, 2, 1, BIALY), Celownik.N, px + kw / 2, y + 20, 1); } y += 50;
		int p2 = (w0 - 8) / 2; guzik(Ikony.UPLOAD_SIMPLE, t("Wczytaj z pliku", "Load from file"), x0, y, p2, 32, false, () -> Pliki.wybierz("Celownik z pliku", "Obrazki", false, this::zPliku, "*.png", "*.jpg", "*.gif", "*.webp")); guzik(Ikony.FLOPPY_DISK, t("Zapisz jako PNG", "Save as PNG"), x0 + p2 + 8, y, p2, 32, false, () -> Pliki.zapiszJako("Zapisz celownik", "celownik.png", new Pliki.Dane(n, n, p.clone()), ok -> dymek(ok ? t("Zapisany", "Saved") : t("Nie udało się zapisać", "Could not save")))); y += 38;
		guzik(Ikony.COPY, t("Kopiuj kod", "Copy code"), x0, y, p2, 32, false, () -> { minecraft.keyboardHandler.setClipboard("FHCEL1:" + Celownik.kod(p)); dymek(t("Kod celownika skopiowany, wyślij go koledze", "Crosshair code copied, send it to a friend")); }); guzik(Ikony.DOWNLOAD_SIMPLE, t("Wklej kod", "Paste code"), x0 + p2 + 8, y, p2, 32, false, () -> { String s = minecraft.keyboardHandler.getClipboard().trim(); int[] q = s.startsWith("FHCEL1:") ? Celownik.zKodu(s.substring(7)) : null; if (q == null) dymek(t("W schowku nie ma kodu celownika", "No crosshair code in the clipboard")); else zmien(() -> { p = q.clone(); n = (int) Math.sqrt(p.length); }); }); y += 42;
		// Tak będzie wyglądał w grze, na jasnym i ciemnym tle.
		int dol = ty + th - 38, wy = Math.max(30, dol - 8 - y); r.g.fillGradient(x0, y, x0 + p2, y + wy, 0xFFBFE0F5, 0xFF9CC78E); r.g.fillGradient(x0 + p2 + 8, y, x0 + w0, y + wy, 0xFF1A2230, 0xFF20301E); int gs = Math.max(1, (int) Math.round(minecraft.getWindow().getGuiScale() * Ustawienia.u.celownikSkala / 100 / r.p)); int[] sk = Celownik.siatka(7 + nr, 0, 0); r.wytnij(x0, y, w0, wy); Celownik.podglad(r, sk, Celownik.N, x0 + p2 / 2, y + wy / 2, gs); Celownik.podglad(r, sk, Celownik.N, x0 + p2 + 8 + p2 / 2, y + wy / 2, gs); r.koniecWycinka();
		guzik(Ikony.CHECK, t("Gotowe", "Done"), x0, dol, w0, 38, true, this::onClose);
	}
	@Override void klik(double mx, double my, int guzik) { double q = Rys.mysz(minecraft, mx), w = Rys.mysz(minecraft, my); if (q >= tx && w >= ty && q < tx + bok() && w < ty + bok()) { zapamietaj(); guzikMyszy = guzik; maluje = true; maluj(q, w); return; } super.klik(mx, my, guzik); }
	@Override void ciagnij(double mx, double my) { if (maluje) maluj(Rys.mysz(minecraft, mx), Rys.mysz(minecraft, my)); else super.ciagnij(mx, my); }
	@Override void pusc() { if (maluje || guzikMyszy >= 0) { guzikMyszy = -1; zapisz(); } maluje = false; super.pusc(); }
	@Override boolean klawisz(int k) { if (Rys.ctrl(minecraft) && k == GLFW.GLFW_KEY_Z) { cofnij(wstecz, dalej); return true; } if (Rys.ctrl(minecraft) && k == GLFW.GLFW_KEY_Y) { cofnij(dalej, wstecz); return true; } return super.klawisz(k); }
	@Override public void onClose() { if (zmieniony) Ustawienia.zapisz(); super.onClose(); }
}
