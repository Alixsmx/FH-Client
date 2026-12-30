package app.fhclient;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/**
 * Rysowanie własnego interfejsu: czcionki, ikony i schodkowe rogi.
 * Jednostka to zawsze całkowita liczba pikseli ekranu, więc wszystko jest ostre niezależnie od skali GUI ustawionej w grze.
 */
final class Rys {
	private static final Map<String, Style> STYLE = new HashMap<>();
	private static final Map<String, Component> TEKSTY = new HashMap<>();
	final GuiGraphics g; final Font f; final int p, w, h; private final float gs;

	private Rys(GuiGraphics g, Minecraft mc) {
		this.g = g; f = mc.font; p = piksele(mc); gs = (float) mc.getWindow().getGuiScale(); w = mc.getWindow().getWidth() / p; h = mc.getWindow().getHeight() / p;
	}
	static Rys start(GuiGraphics g, Minecraft mc) { Rys r = new Rys(g, mc); r.wejdz(); return r; }
	private void wejdz() { Poza.start(g, 0, 0, p / gs); }
	void koniec() { Poza.koniec(g); }

	static int piksele(Minecraft mc) { return Math.max(1, Math.min(6, Math.round(mc.getWindow().getHeight() / 540f))); }
	/** Przelicza współrzędną myszy z jednostek gry na nasze. */
	static double mysz(Minecraft mc, double v) { return v * mc.getWindow().getGuiScale() / piksele(mc); }
	/** Nasze jednostki na jednostki gry, dla funkcji, które nie znają naszej skali. */
	int gra(int v) { return Math.round(v * p / gs); }

	static Component t(String s, String czcionka, int px) {
		if (TEKSTY.size() > 800) TEKSTY.clear();
		return TEKSTY.computeIfAbsent(czcionka + px + s, k -> Component.literal(s).setStyle(STYLE.computeIfAbsent(czcionka + px, n -> {
			JsonObject o = new JsonObject(); o.addProperty("font", "fhclient:" + n); return Style.Serializer.CODEC.parse(JsonOps.INSTANCE, o).getOrThrow();
		})));
	}
	private Component t(String s, String c) { return t(s, c, p); }

	/** Tekst wyśrodkowany w pionie na wysokości y. */
	void tekst(String s, int x, int y, int k) { g.drawString(f, t(s, "tekst"), x, y - 4, k, false); }
	void gruby(String s, int x, int y, int k) { g.drawString(f, t(s, "przycisk"), x, y - 3, k, false); }
	void tytul(String s, int x, int y, int k) { g.drawString(f, t(s, "tytul"), x, y, k, false); }
	void ikona(String s, int x, int y, int k) { g.drawString(f, t(s, "ikony"), x - 7, y - 1, k, false); }
	int szer(String s) { return f.width(t(s, "tekst")); }
	int szerG(String s) { return f.width(t(s, "przycisk")); }
	void srodek(String s, int x, int y, int k) { gruby(s, x - szerG(s) / 2, y, k); }
	String utnij(String s, int max, boolean gruby) {
		if ((gruby ? szerG(s) : szer(s)) <= max) return s;
		while (s.length() > 1 && (gruby ? szerG(s + "…") : szer(s + "…")) > max) s = s.substring(0, s.length() - 1);
		return s.stripTrailing() + "…";
	}

	private static boolean klawisz(Minecraft mc, int a, int b) { long u = Ekran.uchwyt(mc); return org.lwjgl.glfw.GLFW.glfwGetKey(u, a) == 1 || org.lwjgl.glfw.GLFW.glfwGetKey(u, b) == 1; }
	static boolean ctrl(Minecraft mc) { return klawisz(mc, 341, 345); }
	static boolean shift(Minecraft mc) { return klawisz(mc, 340, 344); }
	static boolean alt(Minecraft mc) { return klawisz(mc, 342, 346); }

	/** Prostokąt ze schodkami na rogach, jak w Minecrafcie. r: przybliżona wielkość rogu, schodek ma 2 jednostki. */
	void prost(int x, int y, int sz, int wy, int r, int k) {
		int n = Math.min(r < 3 ? 0 : r < 9 ? 1 : r < 14 ? 2 : 3, Math.min(sz, wy) / 4);
		for (int i = 0; i < n; i++) { int o = (n - i) * 2; g.fill(x + o, y + i * 2, x + sz - o, y + i * 2 + 2, k); g.fill(x + o, y + wy - i * 2 - 2, x + sz - o, y + wy - i * 2, k); }
		g.fill(x, y + n * 2, x + sz, y + wy - n * 2, k);
	}
	/** To samo w ramce jednej jednostki. */
	void ramka(int x, int y, int sz, int wy, int r, int tlo, int rama) { prost(x, y, sz, wy, r, rama); prost(x + 1, y + 1, sz - 2, wy - 2, r, tlo); }
	void kolo(int x, int y, int r, int k) { prost(x - r, y - r, r * 2, r * 2, r < 5 ? 3 : 8, k); }

	/** Obcina rysowanie do prostokąta. Wycinek ustawiamy w skali gry, bo starsze wersje ignorują przy nim naszą. */
	void wytnij(int x, int y, int sz, int wy) { Poza.koniec(g); g.enableScissor(gra(x), gra(y), gra(x + sz), gra(y + wy)); wejdz(); }
	void koniecWycinka() { Poza.koniec(g); g.disableScissor(); wejdz(); }
	/** Rysuje coś w skali gry, bez naszej. */
	void wGrze(Runnable r) { Poza.koniec(g); r.run(); wejdz(); }

	static int miks(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t)); int w = 0;
		for (int s = 0; s < 32; s += 8) { int x = a >>> s & 255, y = b >>> s & 255; w |= Math.round(x + (y - x) * t) << s; }
		return w;
	}
}
