package app.fhclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Start gry: logo FH wypełnia się falą, a potem ekran rozcina się po skosie i odsłania menu. */
public final class Kurtyna {
	private static final int CZARNY = 0xFF060607, SZARY = 0xFF2A2A30, BIALY = 0xFFFFFFFF;
	private static final int[] FALE = {0xFF0E0E10, 0xFF16161A, 0xFF212126, 0xFF303037};
	/** Sekundy od końca ładowania, -1: kurtyny nie ma. Liczymy klatki, a nie zegar, więc przycięcie gry nie zjada animacji. */
	private static float t = -1; private static long ostatnio; private static float poziom, faza;
	private static final Plotno P = new Plotno();

	private static float krok() { long n = Zegar.ms(); float d = ostatnio == 0 ? 0 : Math.max(0, Math.min(.05f, (n - ostatnio) / 1000f)); ostatnio = n; faza += d; return d; }
	static boolean trwa() { return t >= 0; }

	/** Ekran ładowania. Zwraca true, gdy logo jest już pełne. */
	public static boolean laduje(GuiGraphics g, Minecraft mc, float postep, boolean gotowe) {
		float d = krok(); t = -1; float cel = gotowe ? 1.02f : Math.min(.96f, postep); float byl = poziom; poziom = Math.min(cel, poziom + Math.max(d * .25f, (cel - poziom) * Math.min(1, d * (gotowe ? 9 : 5))));
		if (Zegar.stale >= 0) poziom = Math.min(gotowe ? 1.02f : .9f, byl + d * .35f); // w nagraniu gra wczytuje się w kilku klatkach, więc logo wypełnia się równo
		P.czysc(); P.miejsce(0, 0, 1 / skala(mc)); int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight(); P.fill(0, 0, w, h, CZARNY); gwiazdy(w, h, Math.min(1, faza)); tlo(w, h, 0, 1); logo(w, h, poziom, 0, 1); P.rysuj(g, mc);
		return gotowe && poziom >= 1;
	}
	public static void odslon() { t = 0; poziom = 0; }
	private static float skala(Minecraft mc) { return (float) mc.getWindow().getGuiScale(); }

	/** Fale u dołu i drobinki. opad: 0-1, o ile fale już opadły. */
	private static void tlo(int w, int h, float opad, float a) {
		float u = h / 540f; int kol = Math.max(2, Math.round(3 * u));
		for (int i = 0; i < 26; i++) { float v = 9 + i % 5 * 5, y = h * 1.02f - (faza * v * u + i * 71.3f * u) % (h * .75f), x = (i * 0.6180339f % 1) * w + (float) Math.sin(faza * .7 + i) * 6 * u; int s = Math.max(1, Math.round((i % 3 == 0 ? 2 : 1) * u)), k = (int) x, q = (int) y; P.fill(k, q, k + s, q + s, Litery.alfa(0x55FFFFFF, a * (1 - opad) * (y / h))); }
		for (int n = 0; n < 4; n++) {
			float baza = h * (.66f + n * .075f) + opad * opad * h * (.45f - n * .03f), v = .5f + n * .22f;
			for (int x = 0; x < w; x += kol) {
				float q = x / (float) w * 6.283f; int y = Math.round(baza + ((float) Math.sin(q * (1.1f + n * .35f) + faza * v + n * 2) * 13 + (float) Math.sin(q * (2.7f + n * .5f) - faza * v * 1.4f + n) * 6) * u);
				if (y < h) { P.fill(x, y, x + kol, h, FALE[n]); P.fill(x, y, x + kol, y + Math.max(1, Math.round(u)), n == 3 ? Litery.alfa(BIALY, .75f) : Litery.alfa(BIALY, .1f + n * .07f)); }
			}
		}
	}
	/** Cyfry i procent z pikseli, bo podczas ładowania gra nie ma jeszcze czcionek. */
	private static final String[] CYFRY = {"###|#.#|#.#|#.#|###", ".#.|##.|.#.|.#.|###", "###|..#|###|#..|###", "###|..#|.##|..#|###", "#.#|#.#|###|..#|..#", "###|#..|###|..#|###", "###|#..|###|#.#|###", "###|..#|.#.|.#.|.#.", "###|#.#|###|#.#|###", "###|#.#|###|..#|###", "#.#|..#|.#.|#..|#.#"};
	private static void procent(float x, float y, int s, int ile, int k) { String n = ile + ":"; x -= n.length() * 4 * s / 2f; for (char c : n.toCharArray()) { String[] w = CYFRY[c - '0'].split("\\|"); for (int j = 0; j < 5; j++) for (int i = 0; i < 3; i++) if (w[j].charAt(i) == '#') P.pole(x + i * s, y + j * s, x + i * s + s, y + j * s + s, k); x += 4 * s; } }
	/** Gwiazdy, które mrugają, i czasem jedna spada. */
	private static void gwiazdy(int w, int h, float a) {
		float u = h / 540f; for (int i = 0; i < 90; i++) { float x = i * .7548777f % 1 * w, y = i * .5698403f % 1 * h * .7f, m = .35f + .65f * Math.abs((float) Math.sin(faza * (.5f + i % 7 * .17f) + i)); int s = Math.max(1, Math.round((i % 9 == 0 ? 2.4f : 1.2f) * u)); P.fill((int) x, (int) y, (int) x + s, (int) y + s, Litery.alfa(BIALY, m * .75f * a)); }
		float q = faza % 3.4f / 3.4f; int nr = (int) (faza / 3.4f); if (q < .28f) { float z = q / .28f, x = (nr * .618f % 1 * .6f + .3f) * w - z * 240 * u, y = (nr * .37f % 1 * .22f + .06f) * h + z * 110 * u; for (int i = 0; i < 26; i++) { int s = Math.max(1, Math.round(1.6f * u)); P.fill((int) (x + i * 4 * u), (int) (y - i * 1.8f * u), (int) (x + i * 4 * u) + s, (int) (y - i * 1.8f * u) + s, Litery.alfa(BIALY, a * (1 - i / 26f) * (1 - z))); } }
	}
	/** Logo na środku. rozjazd w pikselach: F jedzie w górę, H w dół. */
	private static void logo(int w, int h, float ile, float rozjazd, float a) {
		float u = h / 540f, s = 96 * u / Litery.WYS, x = w / 2f - Litery.SZER * s / 2, y = h * (.37f + .13f * Zegar.plynnie((t - .1f) / .6f)) - Litery.WYS * s / 2, dol = y + Litery.WYS * s; float py = dol - (Litery.WYS * s + 6 * u) * ile;
		Litery.Fala f = ile >= 1 ? null : q -> py + (float) Math.sin(q / (17 * u) + faza * 4) * 3 * u + (float) Math.sin(q / (41 * u) - faza * 2.6f) * 3 * u;
		Litery.litera(P, Litery.F, x - rozjazd * .3f, y - rozjazd, s, 0xFF2B2B31, BIALY, f); Litery.litera(P, Litery.H, x + rozjazd * .3f, y + rozjazd, s, 0xFF2B2B31, BIALY, f);
		if (a <= .02f) return; int q = Math.max(1, Math.round(2 * u));
		Litery.napis(P, Litery.KLIENT, w / 2f, dol + 16 * u, q, Litery.alfa(0xFFE4E4E8, a)); Litery.napis(P, Litery.MOJANG, w / 2f, h - 26 * u, Math.max(1, Math.round(u)), Litery.alfa(0xFFB4B4BC, a));
		float sz = 190 * u * (.2f + .8f * a); Czekanie.pasek(P, w / 2f - sz / 2, dol + 62 * u, sz, u, Math.min(1, ile), faza, a); procent(w / 2f, dol + 72 * u, Math.max(1, Math.round(1.5f * u)), Math.round(Math.min(1, Math.max(0, ile)) * 100), Litery.alfa(0xFFB4B4BC, a));
	}

	/** Skośna krawędź: od lewego dołu do prawej góry, lekko pofalowana. */
	private static float brzeg(float x, int w, int h, float g) { float q = x / w * 6.283f; return h * .5f - (x - w / 2f) * h * .86f / w + ((float) Math.sin(q * 1.4f + faza * 3) * .014f + (float) Math.sin(q * 3.1f - faza * 4.2f) * .007f) * h * (1 + g * 2.6f); }
	private static void polowki(int w, int h, float g, int kolor, int linia) {
		int kol = Math.max(2, Math.round(3 * h / 540f)), gr = Math.max(1, Math.round(2 * h / 540f));
		for (int x = 0; x < w; x += kol) {
			float b = brzeg(x, w, h, g); int gora = Math.round(b - g * h), dol = Math.round(b + g * h);
			if (gora > 0) { P.fill(x, 0, x + kol, gora, kolor); P.fill(x, gora - gr, x + kol, gora, linia); } if (dol < h) { P.fill(x, dol, x + kol, h, kolor); P.fill(x, dol, x + kol, dol + gr, linia); }
		}
	}

	/** Rysowana na wierzchu tego, co odsłania. */
	public static void rysuj(GuiGraphics g, Minecraft mc) {
		if (t < 0) return; t += krok(); if (t > 2.1f) { t = -1; ostatnio = 0; return; }
		P.czysc(); P.miejsce(0, 0, 1 / skala(mc)); int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
		float opad = Zegar.plynnie(t / .75f), cien = Zegar.plynnie((t - .84f) / 1.05f) * 1.3f, przod = Zegar.plynnie((t - .72f) / 1.05f) * 1.3f;
		if (przod <= 0) { P.fill(0, 0, w, h, CZARNY); gwiazdy(w, h, 1 - opad); tlo(w, h, opad, 1); }
		else { if (cien < 1.25f) polowki(w, h, cien, SZARY, 0x66FFFFFF); polowki(w, h, przod, CZARNY, BIALY); }
		// Rozcięcie: biała kreska przebiega wzdłuż przyszłej krawędzi.
		float c = Zegar.plynnie((t - .42f) / .34f); if (c > 0 && przod <= 0) { int kol = Math.max(2, Math.round(3 * h / 540f)), gr = Math.max(1, Math.round(2 * h / 540f)); for (int x = 0; x < w * c; x += kol) { int y = Math.round(brzeg(x, w, h, 0)); P.fill(x, y - gr, x + kol, y + gr, BIALY); } }
		if (przod < 1.1f) logo(w, h, 1.1f, przod * h, 1 - Zegar.plynnie(t / .4f)); P.rysuj(g, mc);
	}
}
