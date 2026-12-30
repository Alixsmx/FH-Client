package app.fhclient;

import static app.fhclient.Ustawienia.t;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** Wczytywanie świata i łączenie w stylu FH: krajobraz, postać biegnąca po pasku i podpowiedzi. Po wejściu do gry obraz płynnie znika. */
final class Czekanie {
	private static final Plotno P = new Plotno(); private static long start, ostatnio, znikaOd = -1; private static float postep, faza;
	/** Biegnąca postać, cztery klatki po 9 na 13 pikseli. #: ciało, o: jaśniej. */
	private static final String[][] BIEG = {
		{"...ooo...", "...ooo...", "...ooo...", "...##....", "..####...", ".#.##.#..", "#..##..#.", "...##....", "...###...", "..#..##..", ".#....#..", "#.....#..", "......##."},
		{"...ooo...", "...ooo...", "...ooo...", "...##....", "...###...", "..###....", "..#.##...", "...##....", "...##....", "...###...", "...#.#...", "..#..#...", "..##.##.."},
		{"...ooo...", "...ooo...", "...ooo...", "...##....", "..####...", "#..##.#..", ".#.##..#.", "...##....", "..###....", "..#.##...", "..#...#..", ".#....##.", ".##......"},
		{"...ooo...", "...ooo...", "...ooo...", "...##....", "...##....", "...###...", "..##.....", "...##....", "...##....", "...##....", "...##....", "...##....", "...###..."}};

	private static String[] rady() { return new String[]{t("Prawy Shift otwiera menu FH Client", "Right Shift opens the FH Client menu"), t("H ustawia HUD: element zwiększysz, ciągnąc za róg", "H arranges the HUD: pull a corner to resize"), t("N to duża mapa, a B dodaje na niej pinezkę", "N opens the map, B drops a pin"), t("Przytrzymaj C, żeby przybliżyć", "Hold C to zoom"), t("Celownik narysujesz sam, piksel po pikselu", "You can draw your own crosshair pixel by pixel"), t("O zmienia shadery bez wychodzenia z gry", "O switches shaders without leaving the game"), t("Kod HUD-u możesz wysłać koledze", "You can send your HUD code to a friend"), t("Każda liczba na HUD-zie może być wykresem", "Any number on the HUD can be a graph"), t("Test FPS zapisze Cię w rankingu", "The FPS test puts you in the ranking"), t("Y zaznacza ważny przedmiot w ekwipunku", "Y marks an important item in your inventory")}; }

	static void biegacz(Plotno p, float x, float y, float s, float faza, int cialo, int jasny) { String[] k = BIEG[(int) (faza * 11) & 3]; for (int j = 0; j < k.length; j++) for (int i = 0; i < 9; ) { char c = k[j].charAt(i); int e = i + 1; while (e < 9 && k[j].charAt(e) == c) e++; if (c != '.') p.pole(x + i * s, y + j * s, x + e * s, y + j * s + s, c == 'o' ? jasny : cialo); i = e; } }
	/** Pasek z biegaczem, wspólny ze startem gry. x, y: lewy koniec paska w pikselach. */
	static void pasek(Plotno p, float x, float y, float w, float u, float ile, float faza, float a) {
		float g = Math.max(1, Math.round(3 * u)), s = Math.max(1, Math.round(1.6f * u)), px = x + w * Math.max(0, Math.min(1, ile)); p.pole(x, y, x + w, y + g, Litery.alfa(0xFF303036, a)); p.pole(x, y, px, y + g, Litery.alfa(0xFFFFFFFF, a));
		for (int i = 0; i < 7; i++) { float q = (faza * 1.9f + i * .143f) % 1, dx = px - q * 34 * u - 2 * u, dy = y - q * (5 + i % 3 * 4) * u; if (dx > x) p.pole(dx, dy - s, dx + s, dy, Litery.alfa(0xFFFFFFFF, a * (1 - q) * .8f)); }
		biegacz(p, px - 4.5f * s, y - 13 * s + Math.abs((float) Math.sin(faza * 17)) * -s, s, faza, Litery.alfa(0xFFFFFFFF, a), Litery.alfa(0xFFD2D2D8, a));
	}

	static void rysuj(GuiGraphics g, Minecraft mc, Screen e) {
		long n = Zegar.ms(); if (n - ostatnio > 1500) { start = n; postep = 0; } float d = Math.max(0, Math.min(.05f, (n - ostatnio) / 1000f)); ostatnio = n; faza += d; postep += (.97f - postep) * d * .42f; znikaOd = -2; obraz(g, mc, e.getTitle().getString(), 1, Math.min(1, (n - start) / 260f));
	}
	static boolean znika() { return znikaOd != -1; }
	/** Po wejściu do świata ten sam obraz rozpływa się nad grą. */
	static void znikaj(GuiGraphics g, Minecraft mc) {
		if (znikaOd == -1) return; long n = Zegar.ms(); if (znikaOd == -2) { if (n - ostatnio > 3000 || mc.screen != null) { if (n - ostatnio > 3000) znikaOd = -1; return; } znikaOd = n; } float q = (n - znikaOd) / 700f; if (q >= 1 || mc.screen != null) { znikaOd = -1; return; } float d = Math.max(0, Math.min(.05f, (n - ostatnio) / 1000f)); ostatnio = n; faza += d; postep = 1; obraz(g, mc, "", 1 - Zegar.plynnie(q), 1);
	}

	private static void obraz(GuiGraphics g, Minecraft mc, String tytul, float a, float we) {
		if (a >= .99f) Tlo.rysuj(g, mc); int W = mc.getWindow().getWidth(), H = mc.getWindow().getHeight(); float u = H / 540f, gs = (float) mc.getWindow().getGuiScale(); P.czysc(); P.miejsce(0, 0, 1 / gs); P.fill(0, 0, W, H, Litery.alfa(0xFF060607, a >= .99f ? .62f : a)); P.krycie(a >= .99f ? we : a);
		float s = 62 * u / Litery.WYS, x = W / 2f - Litery.SZER * s / 2, y = H * .33f - Litery.WYS * s / 2 + (float) Math.sin(faza * 1.7) * 3 * u; float[][] l = {Litery.F, Litery.H}; for (int i = 0; i < 2; i++) { float py = y + Litery.WYS * s * (1.15f - ((faza * .34f + i * .06f) % 1.5f)); Litery.litera(P, l[i], x, y, s, 0xFFFFFFFF, 0xFFFFFFFF, null); int gr = Math.max(1, Math.round(3 * u)); if (py > y && py < y + Litery.WYS * s) P.pole(x, py, x + Litery.SZER * s, py + gr, 0x40000000); }
		float w = 300 * u; pasek(P, W / 2f - w / 2, H * .62f, w, u, postep, faza, 1); P.krycie(1); P.rysuj(g, mc); if (a < .99f) return;
		Rys r = Rys.start(g, mc); int al = Math.max(8, Math.round(we * 255)) << 24; if (!tytul.isBlank()) r.srodek(tytul, r.w / 2, Math.round(r.h * .62f) + 22, al | 0xFFFFFF); String pr = Math.round(postep * 100) + "%"; r.srodek(pr, r.w / 2, Math.round(r.h * .62f) + 38, al | 0xA4A4AB);
		String[] rd = rady(); long q = Zegar.ms() / 4200; float f = Zegar.ms() % 4200 / 4200f, za = Math.max(0, Math.min(1, Math.min(f * 8, (1 - f) * 8))) * we; if (za > .05f) { String t = rd[(int) (q % rd.length)]; r.tekst(t, (r.w - r.szer(t)) / 2, r.h - 46 + Math.round((1 - za) * 5), Math.round(za * 220) << 24 | 0xFFFFFF); } r.koniec();
	}
}
