package app.fhclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** Mniejszy ekwipunek i menu gry: na czas otwartego okna gra dostaje mniejszą skalę interfejsu. Do tego krótkie zbliżenie przy otwieraniu. */
public final class Skala {
	private static int mniej; private static long otwarte; private static Object jakie; private static boolean przesuniete;
	/** Ile razy powiększyć nasz HUD, żeby przy otwartym ekwipunku nie zmieniał wielkości. */
	static float razy = 1;

	/** Wywoływane tuż przed otwarciem okna, zanim gra policzy jego układ. */
	public static void dla(Minecraft mc, Screen s) {
		if (mc.getWindow() == null) return; if (s != jakie) { jakie = s; otwarte = System.nanoTime(); } Ustawienia u = Ustawienia.u; int m = s == null || s instanceof ChatScreen || s instanceof TitleScreen || s instanceof Ekran ? 0 : s instanceof AbstractContainerScreen<?> ? u.ekwipunek : s.getClass().getName().startsWith("net.minecraft.") ? u.menuGry : 0;
		if (m == mniej) return; mniej = 0; int zwykla = mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode()); mniej = m; int nowa = mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode()); mc.getWindow().setGuiScale(nowa); razy = zwykla / (float) nowa;
	}
	/** Skala policzona przez grę, pomniejszona o wybór gracza. Poniżej 2 napisy są nieczytelne, więc tam się zatrzymujemy. */
	public static int popraw(int r) { return mniej == 0 ? r : Math.max(Math.min(2, r), r - mniej); }

	static void przed(GuiGraphics g, Screen s) { float t = (System.nanoTime() - otwarte) / 190_000_000f; przesuniete = Ustawienia.u.animacjeOkien && t < 1 && s == jakie; if (!przesuniete) return; float k = 1 + .09f * (1 - Zegar.wyhamuj(t)); Poza.start(g, s.width / 2f * (1 - k), s.height / 2f * (1 - k), k); }
	static void po(GuiGraphics g) { if (przesuniete) { Poza.koniec(g); przesuniete = false; } }

	// ── Płynny wybór pola na pasku ──
	private static float pole = -1; private static long kiedy;
	static void pasek(GuiGraphics g, Minecraft mc, int wybrane) {
		long t = System.nanoTime(); float d = Math.min(.1f, (t - kiedy) / 1e9f); kiedy = t; if (pole < 0) pole = wybrane; pole += (wybrane - pole) * (1 - (float) Math.exp(-d * 22)); if (Math.abs(pole - wybrane) < .01f) pole = wybrane;
		if (mc.player.isSpectator()) return; float gs = (float) mc.getWindow().getGuiScale(); int x = Math.round((g.guiWidth() / 2 - 91 + pole * 20 + 1) * gs), y = Math.round((g.guiHeight() - 22) * gs), b = Math.round(20 * gs), k = Ustawienia.akcent(), q = Math.max(1, Math.round(gs * .7f)); Poza.start(g, 0, 0, 1 / gs); g.fill(x, y + b - q, x + b, y + b, k); g.fillGradient(x, y + b / 2, x + b, y + b - q, k & 0xFFFFFF, k & 0xFFFFFF | 0x50000000); Poza.koniec(g);
	}
}
