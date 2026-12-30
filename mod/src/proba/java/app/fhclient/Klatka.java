package app.fhclient;

import net.minecraft.client.Minecraft;

/** Zrzuty z ładowania i kurtyny: trwają krótko i nie ma wtedy jeszcze menu, więc robimy je po gotowych klatkach. */
public final class Klatka {
	private static int nr, ile; private static long ostatni;
	public static void gotowa() {
		Chunki.klatka();
		if (Film.WL) { Film.klatka(); return; }
		Minecraft mc = Minecraft.getInstance(); boolean l = mc.getOverlay() != null; nr++; long n = System.currentTimeMillis();
		if (Boolean.getBoolean("fhclient.pomiar") || ile > 14 || !System.getProperty("fhclient.sceny", "start").contains("start") || !l && !Kurtyna.trwa() || n - ostatni < (l ? 1500 : 260)) return; ostatni = n; ile++; Proba.zrzut(l ? "ladowanie" : "kurtyna");
	}
}
