package app.fhclient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/**
 * Gotowy obraz HUD-u: lista prostokątów, napisów i przedmiotów. Składamy go najwyżej 30 razy na sekundę,
 * a co klatkę wysyłamy na kartę jedną paczką. Przy 1000 FPS to kilkanaście razy mniej pracy niż rysowanie każdego elementu osobno.
 */
final class Plotno {
	record Napis(FormattedCharSequence t, float x, float y, float s, int k, boolean cien) { }
	private record Przedmiot(ItemStack i, float x, float y, float s) { }
	/** x0, y0, x1, y1 kolejnych prostokątów i ich kolory. */
	float[] xy = new float[512]; int[] kolory = new int[128]; int ile;
	/** Napisy przygotowane do wysłania, dopóki treść się nie zmieni. Trzyma je Warstwa. */ Object pamiec;
	final List<Napis> napisy = new ArrayList<>(); private final List<Przedmiot> przedmioty = new ArrayList<>();
	private float ox, oy, s = 1, krycie = 1;
	/** Następne rzeczy będą półprzezroczyste: 1 to pełna widoczność. */
	void krycie(float k) { krycie = k; }
	private int k(int k) { return krycie >= 1 ? k : Math.round((k >>> 24) * krycie) << 24 | k & 0xFFFFFF; }
	/** Prostokąt w ułamkach jednostki, do wykresów i kółek. */
	void pole(float x0, float y0, float x1, float y1, int kol) {
		int k = k(kol); if ((k >>> 24) == 0) return; if (ile == kolory.length) { kolory = Arrays.copyOf(kolory, ile * 2); xy = Arrays.copyOf(xy, ile * 8); }
		int i = ile * 4; xy[i] = ox + x0 * s; xy[i + 1] = oy + y0 * s; xy[i + 2] = ox + x1 * s; xy[i + 3] = oy + y1 * s; kolory[ile++] = k;
	}

	/** Cztery dowolne rogi kolejnych ścianek, po osiem liczb na ściankę. */
	float[] rogi = new float[512]; int[] koloryR = new int[64]; int ileR;
	void scianka(double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3, int kol) {
		int k = k(kol); if ((k >>> 24) == 0) return; if (ileR == koloryR.length) { koloryR = Arrays.copyOf(koloryR, ileR * 2); rogi = Arrays.copyOf(rogi, ileR * 16); }
		boolean odwroc = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0) + (x2 - x0) * (y3 - y0) - (x3 - x0) * (y2 - y0) > 0; double[] q = odwroc ? new double[]{x0, y0, x3, y3, x2, y2, x1, y1} : new double[]{x0, y0, x1, y1, x2, y2, x3, y3};
		for (int i = 0; i < 8; i += 2) { rogi[ileR * 8 + i] = (float) (ox + q[i] * s); rogi[ileR * 8 + i + 1] = (float) (oy + q[i + 1] * s); } koloryR[ileR++] = k;
	}
	void linia(double x0, double y0, double x1, double y1, double gr, int kol) { double dx = x1 - x0, dy = y1 - y0, d = Math.hypot(dx, dy); if (d < .01) return; double nx = -dy / d * gr / 2, ny = dx / d * gr / 2, ex = dx / d * gr / 2, ey = dy / d * gr / 2; scianka(x0 - ex + nx, y0 - ey + ny, x1 + ex + nx, y1 + ey + ny, x1 + ex - nx, y1 + ey - ny, x0 - ex - nx, y0 - ey - ny, kol); }

	void czysc() { pamiec = null; ile = ileR = 0; krycie = 1; napisy.clear(); przedmioty.clear(); }
	/** Kolejne współrzędne liczymy od tego miejsca i w tej skali. */
	void miejsce(float x, float y, float skala) { ox = x; oy = y; s = skala; }

	void fill(int x0, int y0, int x1, int y1, int k) {
		k = k(k); if ((k >>> 24) == 0) return;
		if (ile == kolory.length) { kolory = Arrays.copyOf(kolory, ile * 2); xy = Arrays.copyOf(xy, ile * 8); }
		int i = ile * 4; xy[i] = ox + Math.min(x0, x1) * s; xy[i + 1] = oy + Math.min(y0, y1) * s; xy[i + 2] = ox + Math.max(x0, x1) * s; xy[i + 3] = oy + Math.max(y0, y1) * s; kolory[ile++] = k;
	}
	void napis(FormattedCharSequence t, float x, float y, int kol, boolean cien) { int k = k(kol); if ((k >>> 24) < 8) return; pamiec = null; napisy.add(new Napis(t, ox + x * s, oy + y * s, s, k, cien)); }
	void przedmiot(ItemStack i, int x, int y) { if (krycie > .4f) przedmioty.add(new Przedmiot(i, ox + x * s, oy + y * s, s)); }

	void rysuj(GuiGraphics g, Minecraft mc) {
		if (ile > 0 || ileR > 0) Warstwa.prostokaty(g, this);
		for (Przedmiot p : przedmioty) { Poza.start(g, p.x, p.y, p.s); g.renderItem(p.i, 0, 0); Poza.koniec(g); }
		if (!napisy.isEmpty()) Warstwa.napisy(g, this, mc);
	}
}
