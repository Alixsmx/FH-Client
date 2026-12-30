package app.fhclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Nocny krajobraz z bloków. Warstwy przesuwają się z różną prędkością i reagują na mysz, więc płaski obraz ma głębię. */
public final class Tlo {
	private static final String[] NAZWY = {"gwiazdy", "chmury", "gory", "wzgorza", "las", "ziemia"}; private static final float[] ILE = {.03f, .1f, .16f, .32f, .6f, 1};
	private static Obraz[] warstwy; private static Obraz niebo, ksiezyc, winieta; private static float mx, my, droga; private static long ostatnio;

	private static void wczytaj() { niebo = new Obraz("tlo/niebo"); ksiezyc = new Obraz("tlo/ksiezyc"); winieta = new Obraz("tlo/winieta"); warstwy = new Obraz[NAZWY.length]; for (int i = 0; i < NAZWY.length; i++) warstwy[i] = new Obraz("tlo/" + NAZWY[i]); }

	public static void rysuj(GuiGraphics g, Minecraft mc) {
		if (warstwy == null) wczytaj(); int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight(), k = Math.max(1, Math.round(h / 256f)); long n = Zegar.ms(); float d = Math.min(.05f, (n - ostatnio) / 1000f); ostatnio = n; droga += d * 5;
		float cx = (float) mc.mouseHandler.xpos() / Math.max(1, mc.getWindow().getScreenWidth()) - .5f, cy = (float) mc.mouseHandler.ypos() / Math.max(1, mc.getWindow().getScreenHeight()) - .5f, p = Math.min(1, d * 5); mx += (Math.max(-.5f, Math.min(.5f, cx)) - mx) * p; my += (Math.max(-.5f, Math.min(.5f, cy)) - my) * p;
		Poza.start(g, 0, 0, 1 / (float) mc.getWindow().getGuiScale()); int tw = 512 * k, th = 256 * k; for (int x = 0; x < w; x += tw) niebo.rysuj(g, x, 0, 0, 0, Math.min(tw, w - x), h, tw, h, -1);
		for (int i = 0; i < warstwy.length; i++) {
			if (i == 1) ksiezyc.rysuj(g, Math.round(w * .74f - mx * 8 * k) - 48 * k, Math.round(h * .24f - my * 5 * k) - 48 * k, 96 * k, 96 * k);
			float u = (droga + mx * 26) * ILE[i] * k + (i == 1 ? n % 1_000_000_000 / 1000f * 2.2f * k : 0); u = ((u % tw) + tw) % tw; int y = h - th + Math.round((.5f - my) * 9 * ILE[i] * k);
			for (float x = 0; x < w; ) { float s = (u + x) % tw; int ile = (int) Math.min(w - x, Math.ceil(tw - s)); if (ile < 1) break; warstwy[i].rysuj(g, (int) x, y, s, 0, ile, th, tw, th, -1); x += ile; }
			if (i == 5) swiatla(g, w, u, tw, y, k, n);
		}
		if (h > th) g.fill(0, h, w, h + 1, 0xFF060606); winieta.rysuj(g, 0, 0, w, h); Poza.koniec(g);
	}
	/** Okno i drzwi domku, dym z komina i świetliki. */
	private static void swiatla(GuiGraphics g, int w, float u, int tw, int y, int k, long n) {
		for (int o = 0; o <= w / tw + 1; o++) {
			int x = Math.round(o * tw - u); if (x + tw < 0 || x > w) continue; int mig = 214 + (int) (Math.sin(n / 190.0) * 12 + Math.sin(n / 73.0) * 9), c = 0xFF000000 | mig << 16 | mig << 8 | mig;
			g.fill(x + 321 * k, y + 195 * k, x + 333 * k, y + 207 * k, 0x18FFFFFF); g.fill(x + 334 * k, y + 196 * k, x + 344 * k, y + 206 * k, c); g.fill(x + 338 * k, y + 196 * k, x + 339 * k, y + 206 * k, 0xFF1A1A1C); g.fill(x + 334 * k, y + 200 * k, x + 344 * k, y + 201 * k, 0xFF1A1A1C);
			g.fill(x + 330 * k, y + 208 * k, x + 348 * k, y + 212 * k, 0x16FFFFFF); g.fill(x + 326 * k, y + 212 * k, x + 352 * k, y + 224 * k, 0x0CFFFFFF);
			for (int i = 0; i < 7; i++) { float t = (n / 5200f + i / 7f) % 1; int s = (2 + Math.round(t * 5)) * k, a = (int) (70 * (1 - t)); int dx = x + Math.round((369 + (float) Math.sin(t * 5 + i) * 4 + t * 15) * k), dy = y + Math.round((146 - t * 52) * k); g.fill(dx, dy, dx + s, dy + s, a << 24 | 0xFFFFFF); }
			for (int i = 0; i < 12; i++) { double f = n / 1000.0 * (.4 + i % 3 * .17) + i * 5; int a = (int) (150 * Math.max(0, Math.sin(f * 1.7))); if (a > 8) { int fx = x + (int) ((i * 43 + Math.sin(f) * 12) * k), fy = y + (int) ((212 - i * 7 % 30 + Math.cos(f * 1.3) * 6) * k); g.fill(fx, fy, fx + k, fy + k, a << 24 | 0xFFFFFF); } }
		}
	}
}
