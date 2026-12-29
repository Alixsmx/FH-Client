package app.fhclient;

import net.minecraft.client.gui.GuiGraphics;

/** Przeciąganie elementów po ekranie. Kółko myszy zmienia wielkość, prawy przycisk chowa element. */
final class EdytorHud extends Ekran {
	private final Menu wroc; private Modul trzymany; private double dx, dy;
	EdytorHud(Menu wroc) { this.wroc = wroc; }

	private Modul pod(double x, double y) {
		Modul n = null;
		for (Modul m : Moduly.WSZYSTKIE) if (m.u().wl) { float a = m.px(width), b = m.py(height), s = m.skala(); if (x >= a && y >= b && x < a + m.w * s && y < b + m.h * s) n = m; }
		return n;
	}
	@Override void klik(double x, double y, int guzik) {
		Modul m = pod(x, y); if (m == null) return;
		if (guzik == 1) { m.u().wl = false; return; }
		trzymany = m; dx = x - m.px(width); dy = y - m.py(height);
	}
	@Override void ciagnij(double x, double y) {
		if (trzymany == null) return;
		float s = trzymany.skala(), ww = width - trzymany.w * s, wh = height - trzymany.h * s;
		trzymany.u().x = przyciagnij((x - dx) / ww, ww); trzymany.u().y = przyciagnij((y - dy) / wh, wh);
	}
	/** Przyciąga do krawędzi i do środka, gdy brakuje 4 pikseli. */
	private static float przyciagnij(double v, float ile) {
		if (ile <= 0) return 0;
		for (float c : new float[]{0, .5f, 1}) if (Math.abs(v - c) * ile < 4) return c;
		return (float) Math.max(0, Math.min(1, v));
	}
	@Override void pusc() { trzymany = null; }
	@Override public boolean mouseScrolled(double x, double y, double a, double b) {
		Modul m = pod(x, y); if (m != null) m.u().s = Math.max(.5f, Math.min(3, m.u().s + (b > 0 ? .1f : -.1f))); return true;
	}
	@Override public void render(GuiGraphics g, int mx, int my, float d) {
		g.fill(0, 0, width, height, 0x66000000); g.fill(width / 2, 0, width / 2 + 1, height, 0x22FFFFFF); g.fill(0, height / 2, width, height / 2 + 1, 0x22FFFFFF);
		Modul nad = trzymany != null ? trzymany : pod(mx, my);
		for (Modul m : Moduly.WSZYSTKIE) if (m.u().wl) {
			m.rysuj(g, minecraft, true); if (m.pusty()) continue;
			int a = (int) m.px(width), b = (int) m.py(height), c = (int) Math.ceil(a + m.w * m.skala()), e = (int) Math.ceil(b + m.h * m.skala()), k = m == nad ? 0xFFFFFFFF : 0x55FFFFFF;
			g.fill(a, b, c, b + 1, k); g.fill(a, e - 1, c, e, k); g.fill(a, b, a + 1, e, k); g.fill(c - 1, b, c, e, k);
		}
		if (trzymany == null) {
			String s = nad != null ? nad.nazwa() + "  " + Math.round(nad.u().s * 100) + "%" : Ustawienia.t("Przeciągnij, żeby przesunąć", "Drag to move"), t = Ustawienia.t("Kółko: wielkość, prawy przycisk: schowaj, Esc: gotowe", "Wheel: size, right click: hide, Esc: done");
			int w = Math.max(font.width(s), font.width(t)) + 16, x = (width - w) / 2, y = height / 2 - 40;
			g.fill(x, y, x + w, y + 30, 0xE6121214); g.drawCenteredString(font, s, width / 2, y + 6, 0xFFFFFFFF); g.drawCenteredString(font, t, width / 2, y + 17, 0xFFA4A4AB);
		}
	}
	@Override public void onClose() { Ustawienia.zapisz(); minecraft.setScreen(wroc); }
}
