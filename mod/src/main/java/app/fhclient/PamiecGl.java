package app.fhclient;

import java.util.Arrays;

/**
 * Ostatnie ustawienia tekstur i shaderów wysłane karcie graficznej. Gra w każdej klatce wysyła te same po kilkadziesiąt razy,
 * a każde takie polecenie zajmuje sterownik. Powtórki pomijamy, obraz jest identyczny.
 */
public final class PamiecGl {
	private static final int NIC = Integer.MIN_VALUE; private static final int[] ZWIAZANE = new int[64]; private static int[][] tekstury = new int[2048][], programy = new int[512][]; private static int program;

	/** Najkrótsza przerwa między pytaniami systemu o myszkę i klawiaturę, w mikrosekundach. 0: pytamy zawsze, jak w zwykłej grze. */
	private static final long CO = Long.getLong("fhclient.zdarzenia", 400) * 1000; private static long pytano;
	public static boolean zaWczesnie() { long t = System.nanoTime(); if (t - pytano < CO) return true; pytano = t; return false; }

	/** Shadery robią z kartą graficzną swoje rzeczy, więc przy nich niczego nie pomijamy. */
	public static boolean wylaczona() { return Teren.shader(); }
	public static void zwiazana(int jednostka, int id) { if (jednostka >= 0 && jednostka < 64) ZWIAZANE[jednostka] = id; }
	private static int pole(int co) { return switch (co) { case 10240 -> 0; case 10241 -> 1; case 10242 -> 2; case 10243 -> 3; case 33084 -> 4; case 33085 -> 5; default -> -1; }; }
	/** true: tekstura podpięta w tym miejscu ma już takie ustawienie. */
	public static boolean tekstura(int jednostka, int cel, int co, int ile) {
		if (wylaczona()) return false; int i = pole(co); if (cel != 3553 || i < 0 || jednostka < 0 || jednostka >= 64) return false; int id = ZWIAZANE[jednostka]; if (id <= 0 || id >= 65536) return false;
		if (id >= tekstury.length) tekstury = Arrays.copyOf(tekstury, Math.max(id + 1, tekstury.length * 2)); int[] p = tekstury[id]; if (p == null) { p = tekstury[id] = new int[6]; Arrays.fill(p, NIC); }
		if (p[i] == ile) return true; p[i] = ile; return false;
	}
	public static boolean ma(int id, int co, int ile) { int[] p = id > 0 && id < tekstury.length ? tekstury[id] : null; return p != null && p[pole(co)] == ile && !wylaczona(); }
	public static void usunieta(int id) { if (id >= 0 && id < tekstury.length) tekstury[id] = null; for (int i = 0; i < 64; i++) if (ZWIAZANE[i] == id) ZWIAZANE[i] = 0; }

	/** Po włączeniu, wyłączeniu i zmianie shadera nie wiemy już, co jest na karcie. */
	public static void zapomnij() { Arrays.fill(ZWIAZANE, 0); Arrays.fill(tekstury, null); Arrays.fill(programy, null); program = 0; }
	public static void program(int p) { program = p; }
	/** Nowy albo skasowany program zaczyna od zera. */
	public static void nowyProgram(int p) { if (p >= 0 && p < programy.length) programy[p] = null; }
	/** true: ten program ma już taki numer tekstury w tym miejscu. */
	public static boolean liczba(int miejsce, int ile) {
		if (wylaczona() || program <= 0 || program >= 4096 || miejsce < 0 || miejsce >= 256) return false; if (program >= programy.length) programy = Arrays.copyOf(programy, Math.max(program + 1, programy.length * 2));
		int[] p = programy[program]; if (p == null) { p = programy[program] = new int[256]; Arrays.fill(p, NIC); } if (p[miejsce] == ile) return true; p[miejsce] = ile; return false;
	}
}
