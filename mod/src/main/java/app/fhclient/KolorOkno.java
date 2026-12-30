package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.awt.Color;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.screens.Screen;

/** Wybór dowolnego koloru: kwadrat, pasek odcieni albo kod szesnastkowy. */
final class KolorOkno extends Okno {
	private final IntConsumer co; private final int stary; private float od, na, ja; private String hex; private int chwyt;
	KolorOkno(Screen wroc, int kolor, IntConsumer co) { super(wroc, t("Kolor", "Color"), Ikony.PALETTE); this.co = co; stary = Ustawienia.kolor(kolor); maksW = 470; maksH = 330; ustaw(stary); }
	private void ustaw(int rgb) { float[] h = Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null); if (h[1] > 0) od = h[0]; na = h[1]; ja = h[2]; hex = String.format("%06X", rgb & 0xFFFFFF); }
	private int rgb() { return 0xFF000000 | Color.HSBtoRGB(od, na, ja); }
	@Override void rysuj() {
		int kw = 250, wy = th - 34; for (int i = 0; i < 50; i++) r.g.fillGradient(tx + i * 5, ty, tx + i * 5 + 5, ty + wy, 0xFF000000 | Color.HSBtoRGB(od, i / 49f, 1), 0xFF000000); for (int i = 0; i < 50; i++) r.g.fill(tx + i * 5, ty + wy + 12, tx + i * 5 + 5, ty + wy + 28, 0xFF000000 | Color.HSBtoRGB(i / 50f, 1, 1));
		strefa(tx, ty, kw, wy, () -> { chwyt = 1; rusz(); }); strefa(tx, ty + wy + 10, kw, 20, () -> { chwyt = 2; rusz(); }); int cx = tx + Math.round(na * kw), cy = ty + Math.round((1 - ja) * wy), ox = tx + Math.round(od * kw); r.kolo(cx, cy, 8, CZARNY); r.kolo(cx, cy, 7, BIALY); r.kolo(cx, cy, 5, rgb()); r.prost(ox - 4, ty + wy + 9, 8, 22, 3, CZARNY); r.prost(ox - 3, ty + wy + 10, 6, 20, 3, BIALY);
		int x0 = tx + kw + 18, w0 = tw - kw - 18; r.ramka(x0, ty, w0, 54, 8, stary, RAMKA); r.prost(x0 + 1, ty + 1, w0 - 2, 34, 6, rgb()); tekst("hex", t("Kod koloru", "Color code"), hex, 7, x0, ty + 68, w0, s -> { hex = s.toUpperCase().replaceAll("[^0-9A-F]", ""); if (hex.length() == 6) { String h = hex; ustaw(Integer.parseInt(h, 16)); } });
		for (int i = 0; i < Ustawienia.KOLORY.length; i++) { int k = i, px = x0 + i % 4 * ((w0 - 18) / 4 + 6), py = ty + 124 + i / 4 * 32; boolean n = strefa(px, py, (w0 - 18) / 4, 26, () -> ustaw(Ustawienia.kolor(k))); r.ramka(px, py, (w0 - 18) / 4, 26, 6, Ustawienia.kolor(i), n ? BIALY : RAMKA); }
		guzik(Ikony.CHECK, t("Użyj", "Use"), x0, ty + th - 36, w0, 36, true, () -> { int w = rgb() & 0xFFFFFF, z = Ustawienia.WLASNY | w; for (int i = 0; i < Ustawienia.KOLORY.length; i++) if (Ustawienia.KOLORY[i] == w) z = i; co.accept(z); onClose(); });
	}
	private void rusz() { float u = (float) Math.max(0, Math.min(1, (a - tx) / 250)), v = (float) Math.max(0, Math.min(1, (b - ty) / (th - 34))); if (chwyt == 1) { na = u; ja = 1 - v; } else od = Math.min(.9999f, u); hex = String.format("%06X", rgb() & 0xFFFFFF); }
	@Override void ciagnij(double mx, double my) { if (chwyt == 0) { super.ciagnij(mx, my); return; } a = Rys.mysz(minecraft, mx); b = Rys.mysz(minecraft, my); rusz(); }
	@Override void pusc() { chwyt = 0; super.pusc(); }
}
