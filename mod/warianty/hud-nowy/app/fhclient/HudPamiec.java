package app.fhclient;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Od 1.21.6 gra najpierw zbiera cały HUD, układa z niego kształty i dopiero je rysuje. Do 125 razy na sekundę robimy to jak zwykle,
 * a w pozostałych klatkach wysyłamy na kartę te same, gotowe kształty. Celownik dalej miesza się z obrazem świata.
 */
public final class HudPamiec {
	/** fhclient.hudCo wydłuża przerwę w testach, gdzie gra rysuje kilkanaście klatek na sekundę. */
	private static final long CO = Long.getLong("fhclient.hudCo", 8) * 1_000_000; static final boolean zapis = false;
	private static final List<Object> GOTOWE = new ArrayList<>(); private static boolean powtorka, nowe; private static long kiedy; private static int szer, wys; private static double skala;

	/** true: w tej klatce HUD-u nie trzeba składać. */
	public static boolean powtorz() {
		Minecraft mc = Minecraft.getInstance(); boolean moze = mc.level != null && mc.player != null && mc.screen == null && mc.getOverlay() == null && FHClient.spokojny(mc) && !Punkty.naEkranie(mc); int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight(); double s = mc.getWindow().getGuiScale(); long t = System.nanoTime();
		powtorka = moze && !GOTOWE.isEmpty() && t - kiedy < CO && w == szer && h == wys && s == skala; if (powtorka) return true; GOTOWE.clear(); nowe = moze; kiedy = t; szer = w; wys = h; skala = s; return false;
	}
	/** Gotowe kształty, gdy ta klatka je powtarza. */
	public static List<Object> gotowe() { if (!powtorka) return null; powtorka = false; return GOTOWE; }
	public static void zapisz(List<?> l) { if (nowe) { GOTOWE.clear(); GOTOWE.addAll(l); } nowe = false; }
}
