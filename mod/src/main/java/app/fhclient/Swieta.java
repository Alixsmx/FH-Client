package app.fhclient;

import java.time.LocalDateTime;
import net.minecraft.client.gui.GuiGraphics;

/** Świąteczny wygląd: śnieg w grudniu, a od 31 grudnia do 1 stycznia 20:00 fajerwerki. Potem wszystko samo wraca do normy. */
final class Swieta {
	enum Okres { ZWYKLY, SWIETA, NOWY_ROK }
	private static final int[] KOLORY = {0xFFFF5A36, 0xFFFFC72E, 0xFF6FF0B0, 0xFF5CB0FF, 0xFFA98BFF, 0xFFFF7FC0, 0xFFFFFFFF};
	private static Okres teraz = Okres.ZWYKLY; private static long kiedy;

	static Okres okres(LocalDateTime t) {
		if (t.getMonthValue() == 12) return t.getDayOfMonth() == 31 ? Okres.NOWY_ROK : Okres.SWIETA;
		return t.getMonthValue() == 1 && t.getDayOfMonth() == 1 && t.getHour() < 20 ? Okres.NOWY_ROK : Okres.ZWYKLY;
	}
	static Okres okres() { long t = System.currentTimeMillis(); if (t - kiedy > 10000) { kiedy = t; teraz = okres(LocalDateTime.now()); } return teraz; }
	static int rok() { LocalDateTime t = LocalDateTime.now(); return t.getMonthValue() == 12 ? t.getYear() + 1 : t.getYear(); }

	static void rysuj(GuiGraphics g, int w, int h) {
		double t = System.currentTimeMillis() % 100000000 / 1000.0;
		if (okres() == Okres.SWIETA) for (int i = 0; i < 110; i++) { double v = 14 + i % 7 * 4; int x = (int) Math.floorMod(Math.round(i * 97.3 + Math.sin(t * .6 + i) * 9), w), y = (int) ((i * 53.7 + t * v) % (h + 4)) - 2, s = i % 5 == 0 ? 3 : 2; g.fill(x, y, x + s, y + s, (90 + i % 5 * 35) << 24 | 0xFFFFFF); }
		if (okres() == Okres.NOWY_ROK) for (int n = 0; n < 5; n++) {
			double c = t / 2.6 + n * .37, f = c - Math.floor(c); long nr = (long) Math.floor(c) * 31 + n * 7919L; int los = (int) Math.floorMod(nr * 2654435761L, 1000003L);
			int cx = w / 10 + los % (w * 8 / 10), cy = h / 8 + los / 7 % (h / 3), k = KOLORY[los % KOLORY.length];
			if (f < .3) { double p = f / .3; int y = (int) (h - (h - cy) * p); for (int i = 0; i < 6; i++) g.fill(cx, y + i * 4, cx + 2, y + i * 4 + 3, (int) (200 * (1 - i / 6.0)) << 24 | 0xFFE9B0); }
			else { double p = (f - .3) / .7, r = Math.sqrt(p) * h / 6.5; int a = (int) (255 * Math.max(0, 1 - p * p)); if (a > 8) for (int i = 0; i < 40; i++) { double q = i * Math.PI / 20, rr = r * (i % 2 == 0 ? 1 : .62); int x = (int) (cx + Math.cos(q) * rr) / 2 * 2, y = (int) (cy + Math.sin(q) * rr + p * p * h / 14) / 2 * 2; g.fill(x, y, x + 3, y + 3, a << 24 | (i % 2 == 0 ? k : 0xFFFFFF) & 0xFFFFFF); } }
		}
	}
}
