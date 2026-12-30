package app.fhclient;

import net.minecraft.client.Minecraft;

/**
 * Nowe chunki przychodzą po kilkadziesiąt naraz i gra rozpakowuje je wszystkie w jednej klatce, dlatego obraz przycina.
 * Tu dostają w każdej klatce tylko kawałek czasu, a reszta czeka w tej samej kolejności na następną klatkę.
 */
public final class Kolejka {
	private static long koniec, od, zalega, suma; private static boolean trwa;

	/** Ile czasu gra naprawdę spędziła na rozpakowywaniu, razem z tym, co trwa teraz. */
	public static long praca() { return suma + (trwa ? System.nanoTime() - od : 0); }
	private static boolean moze(Minecraft mc) { return mc.level != null && mc.player != null && mc.getOverlay() == null && !(mc.screen != null && mc.screen.getClass().getSimpleName().contains("Level")); }
	/** Zwykle 2,5 ms na klatkę. Gdy kolejka nie nadąża, dostaje coraz więcej, a po pół sekundy wszystko naraz. */
	private static long ile(long t) { long z = zalega == 0 ? 0 : t - zalega; return z > 500_000_000L ? Long.MAX_VALUE / 4 : 2_500_000L + z / 40; }

	/** Kolejkę pakietów ma też serwer gry jednoosobowej, na swoim wątku. */
	public static boolean naszWatek() { return Minecraft.getInstance().isSameThread(); }
	/** true: ta klatka ma dość, dokończymy w następnej. */
	public static boolean dosc() { return trwa && System.nanoTime() > koniec; }
	public static boolean zacznij(Minecraft mc) { if (!moze(mc)) { zalega = 0; return false; } od = System.nanoTime(); koniec = od + ile(od); trwa = true; return true; }
	public static void skoncz(boolean cos) { long t = System.nanoTime(); trwa = false; suma += t - od; if (!cos) zalega = 0; else if (zalega == 0) zalega = t; }
	/** Zadania z kolejki po kolei, aż skończy się czas. */
	public static void zadania(Minecraft mc) { boolean cos = false; while (mc.pollTask()) if (dosc()) { cos = true; break; } skoncz(cos); }
}
