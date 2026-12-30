package app.fhclient;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Base64;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Celownik: sześć gotowych i trzy własne, rysowane po pikselach. Każdy to siatka kolorów, więc gotowy da się dalej przerabiać. */
final class Celownik {
	static final int N = 41, S = N / 2, GOTOWYCH = 6; static final int[] SIATKI = {9, 15, 21, 33};
	private static final Plotno P = new Plotno(); private static int klucz;

	static String[] nazwy() { return new String[]{Ustawienia.t("Zwykły", "Vanilla"), Ustawienia.t("Z kropką", "With dot"), Ustawienia.t("Krzyżyk", "Cross"), Ustawienia.t("Kropka", "Dot"), Ustawienia.t("Kółko", "Circle"), Ustawienia.t("Iks", "X"), "T", Ustawienia.t("Własny 1", "Custom 1"), Ustawienia.t("Własny 2", "Custom 2"), Ustawienia.t("Własny 3", "Custom 3")}; }

	/** Gotowy kształt. d: długość ramienia, p: przerwa, g: grubość 1-3, k: kolor. */
	static int[] wzor(int typ, int d, int p, int g, int k) {
		int[] s = new int[N * N]; int t = Math.max(0, Math.min(2, g - 1));
		for (int y = -S; y <= S; y++) for (int x = -S; x <= S; x++) {
			int ax = Math.abs(x), ay = Math.abs(y); double r = Math.sqrt(x * x + y * y); boolean kropka = ax <= t && ay <= t, plus = ay <= t && ax > p + t && ax <= p + t + d || ax <= t && ay > p + t && ay <= p + t + d;
			boolean w = switch (typ) { case 1 -> plus || kropka; case 2 -> plus; case 3 -> ax <= Math.max(t, d / 4) && ay <= Math.max(t, d / 4); case 4 -> Math.abs(r - p - d) < .6 + t * .5; case 5 -> Math.abs(ax - ay) <= t && ax > p && ax <= p + d; case 6 -> (plus && y >= -t) || kropka; default -> false; };
			if (w) s[(y + S) * N + x + S] = k;
		}
		return s;
	}
	/** Obecny celownik jako siatka N na N. */
	static int[] siatka(int typ, int wiecej, int kolor) {
		Ustawienia u = Ustawienia.u; int[] s; int kr = u.celownikKrycie * 255 / 100; if (typ <= GOTOWYCH) s = wzor(typ, u.celownikWielkosc, u.celownikPrzerwa + wiecej, u.celownikGrubosc, kolor == 0 ? Ustawienia.kolor(u.celownikKolor < 0 ? u.kolor : u.celownikKolor) : kolor);
		else { s = new int[N * N]; int[] w = zKodu(u.celownikWlasne[Math.min(2, typ - 7)]); if (w == null) return wzor(1, 4, 1, 1, 0xFFFFFFFF); int n = (int) Math.sqrt(w.length), o = S - n / 2; for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int k = w[y * n + x]; s[(y + o) * N + x + o] = kolor == 0 || (k >>> 24) == 0 ? k : k & 0xFF000000 | kolor & 0xFFFFFF; } }
		if (u.celownikObrys) { int[] z = s.clone(); for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) if ((s[y * N + x] >>> 24) == 0) { boolean b = false; for (int j = Math.max(0, y - 1); j <= Math.min(N - 1, y + 1) && !b; j++) for (int i = Math.max(0, x - 1); i <= Math.min(N - 1, x + 1); i++) if ((s[j * N + i] >>> 24) > 100) { b = true; break; } if (b) z[y * N + x] = 0xFF000000; } s = z; }
		if (kr < 255) for (int i = 0; i < s.length; i++) s[i] = (s[i] >>> 24) * kr / 255 << 24 | s[i] & 0xFFFFFF; return s;
	}
	/** Sąsiednie piksele jednego koloru idą jako jeden prostokąt. */
	private static void uloz(Plotno p, int[] s, int n, int x0, int y0, int c) { for (int y = 0; y < n; y++) for (int x = 0; x < n; ) { int k = s[y * n + x], e = x + 1; while (e < n && s[y * n + e] == k) e++; if ((k >>> 24) != 0) p.fill(x0 + x * c, y0 + y * c, x0 + e * c, y0 + y * c + c, k); x = e; } }

	static void rysuj(GuiGraphics g, Minecraft mc) {
		Ustawienia u = Ustawienia.u; double gs = mc.getWindow().getGuiScale(); int W = mc.getWindow().getWidth(), H = mc.getWindow().getHeight();
		if (u.celownik > 0) {
			int c = Math.max(1, (int) Math.round(gs * u.celownikSkala / 100)), wiecej = u.celownikRuch && u.celownik <= GOTOWYCH ? (int) Math.min(5, Math.round(Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo) * 12)) : 0; boolean cel = u.celownikCel && mc.crosshairPickEntity instanceof net.minecraft.world.entity.LivingEntity e && e.isAlive();
			int q = Arrays.hashCode(new int[]{u.celownik, u.celownikWielkosc, u.celownikPrzerwa, u.celownikGrubosc, u.celownikKolor, u.kolor, u.celownikKrycie, u.celownikObrys ? 1 : 0, c, wiecej, cel ? u.celownikKolorCel : -1, W, H, (int) (gs * 16), u.celownik > GOTOWYCH ? String.valueOf(u.celownikWlasne[Math.min(2, u.celownik - 7)]).hashCode() : 0});
			if (q != klucz) { klucz = q; P.czysc(); P.miejsce(0, 0, (float) (1 / gs)); uloz(P, siatka(u.celownik, wiecej, cel ? Ustawienia.kolor(u.celownikKolorCel) : 0), N, W / 2 - c / 2 - S * c, H / 2 - c / 2 - S * c, c); } P.rysuj(g, mc);
			float a = mc.player.getAttackStrengthScale(0); if (u.celownikLadunek && a < 1) { int x = g.guiWidth() / 2 - 8, y = g.guiHeight() / 2 + 9; g.fill(x, y, x + 16, y + 2, 0x60000000); g.fill(x, y, x + Math.round(16 * a), y + 2, 0xE0FFFFFF); }
		}
	}
	/** W menu: jeden piksel siatki to c jednostek. */
	static void podglad(Rys r, int[] s, int n, int cx, int cy, int c) { Plotno p = new Plotno(); p.miejsce(0, 0, 1); uloz(p, s, n, cx - c / 2 - n / 2 * c, cy - c / 2 - n / 2 * c, c); for (int i = 0; i < p.ile; i++) r.g.fill((int) p.xy[i * 4], (int) p.xy[i * 4 + 1], (int) p.xy[i * 4 + 2], (int) p.xy[i * 4 + 3], p.kolory[i]); }

	// ── Kod do zapisu i do wysłania koledze ──
	static String kod(int[] s) { try { ByteBuffer b = ByteBuffer.allocate(s.length * 4); for (int k : s) b.putInt((k >>> 24) == 0 ? 0 : k); var o = new ByteArrayOutputStream(); try (var d = new DeflaterOutputStream(o)) { d.write(b.array()); } return Base64.getUrlEncoder().withoutPadding().encodeToString(o.toByteArray()); } catch (java.io.IOException e) { throw new IllegalStateException(e); } }
	private static String ostKod; private static int[] ostSiatka;
	static int[] zKodu(String s) {
		if (s == null || s.length() > 8000) return null; if (s.equals(ostKod)) return ostSiatka;
		try (var i = new InflaterInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(s)))) { byte[] b = i.readNBytes(33 * 33 * 4 + 1); int m = b.length / 4, n = (int) Math.sqrt(m); if (b.length % 4 != 0 || n * n != m || n % 2 == 0 || n < 5 || n > 33) return null; int[] w = new int[m]; ByteBuffer.wrap(b).asIntBuffer().get(w); ostKod = s; return ostSiatka = w; } catch (Exception e) { return null; }
	}
	/** Dopasowuje rysunek do innej siatki, środek zostaje na środku. */
	static int[] naSiatke(int[] s, int n, int m) { int[] w = new int[m * m]; int o = m / 2 - n / 2; for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int a = x + o, b = y + o; if (a >= 0 && b >= 0 && a < m && b < m) w[b * m + a] = s[y * n + x]; } return w; }
	/** Obrazek z pliku: przycina puste brzegi, zmniejsza do 33 pikseli i kładzie na środku najmniejszej pasującej siatki. */
	static int[] zObrazka(Pliki.Dane d) {
		int x0 = d.w(), y0 = d.h(), x1 = -1, y1 = -1; for (int y = 0; y < d.h(); y++) for (int x = 0; x < d.w(); x++) if ((d.p()[y * d.w() + x] >>> 24) > 20) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); } if (x1 < 0) return null;
		// Brzegi przycinamy po równo z obu stron, żeby środek obrazka został środkiem celownika.
		int px = Math.min(x0, d.w() - 1 - x1), py = Math.min(y0, d.h() - 1 - y1), w = d.w() - 2 * px, h = d.h() - 2 * py; int[] p = new int[w * h]; for (int y = 0; y < h; y++) System.arraycopy(d.p(), (y + py) * d.w() + px, p, y * w, w);
		Pliki.Dane m = Pliki.zmniejsz(new Pliki.Dane(w, h, p), 33); int n = 33; for (int q : SIATKI) if (q >= Math.max(m.w(), m.h())) { n = q; break; } int[] s = new int[n * n]; int ox = (n - m.w()) / 2, oy = (n - m.h()) / 2; for (int y = 0; y < m.h(); y++) System.arraycopy(m.p(), y * m.w(), s, (y + oy) * n + ox, m.w()); return s;
	}
}
