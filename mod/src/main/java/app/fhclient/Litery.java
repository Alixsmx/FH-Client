package app.fhclient;

import java.util.Arrays;

/** Logo FH i dwa napisy narysowane samymi prostokątami. Na ekranie ładowania gra nie ma jeszcze czcionek ani obrazków. */
final class Litery {
	/** Litery logo: kolejne x, y. Całość ma 39,96 na 26,02 jednostki. */
	static final float[] F = {12.27f, 1.80f, 11.85f, 1.86f, 11.46f, 1.97f, 11.10f, 2.14f, 10.78f, 2.36f, 10.48f, 2.64f, 9.97f, 3.35f, 0.00f, 26.02f, 6.43f, 23.39f, 9.64f, 16.13f, 15.16f, 15.87f, 18.06f, 11.44f, 11.63f, 11.44f, 13.88f, 6.62f, 25.70f, 6.42f, 28.78f, 1.80f};
	static final float[] H = {34.24f, 1.93f, 30.13f, 11.18f, 25.31f, 11.25f, 26.73f, 7.90f, 20.75f, 10.79f, 15.03f, 22.68f, 20.05f, 22.42f, 23.19f, 15.67f, 28.33f, 15.61f, 25.44f, 22.17f, 30.45f, 21.84f, 39.96f, 0.00f};
	static final float SZER = 39.96f, WYS = 26.02f;
	static final String[] KLIENT = {" #####  ##    ## ###### ###   ## ######", "####### ##    ## ###### ###   ## ######", "###  ## ##    ## ##     ####  ##   ##  ", "##      ##    ## ##     ####  ##   ##  ", "##      ##    ## #####  ##### ##   ##  ", "##      ##    ## #####  ## ## ##   ##  ", "##      ##    ## ##     ## #####   ##  ", "###  ## ##    ## ##     ##  ####   ##  ", "####### ##### ## ###### ##  ####   ##  ", " #####  ##### ## ###### ##   ###   ##  "};
	static final String[] MOJANG = {"##     ##          ##                              #####    #                ## ##               ", "###   ###          ##                             #######  ##                ## ##               ", "#### ####  #####       #####  ## ###   ######     ##   ##  ##   ##   ##  ######     #####   #### ", "######### #######  ## ####### ####### #######     ##      ##### ##   ## ####### ## ####### ######", "## ### ## ##   ##  ##      ## ##   ## ##   ##     ######  ##### ##   ## ##   ## ## ##   ## ##    ", "##  #  ## ##   ##  ##  ###### ##   ## ##   ##      ######  ##   ##   ## ##   ## ## ##   ## ##### ", "##     ## ##   ##  ## ####### ##   ## ##   ##          ##  ##   ##   ## ##   ## ## ##   ##  #####", "##     ## ##   ##  ## ##   ## ##   ## #######     ##   ##  ##   ##   ## ##   ## ## ##   ##     ##", "##     ## #######  ## ####### ##   ##  ### ##     #######  #### ####### ####### ## ####### ######", "##     ##  #####   ##  ### ## ##   ##      ##      #####    ###  ### ##  ### ## ##  #####   #### ", "                  ###                 #######                                                    ", "                  ##                   #####                                                     "};

	interface Fala { float y(float x); }

	/** Litera w skali s z wygładzonymi brzegami. Poniżej fali ma kolor pelny, powyżej pusty. */
	static void litera(Plotno p, float[] q, float x, float y, float s, int pusty, int pelny, Fala fala) {
		float[] c = new float[q.length / 2]; int n = q.length / 2;
		for (int py = (int) Math.floor(y); py <= y + WYS * s; py++) {
			float sy = (py + .5f - y) / s; int ile = 0;
			for (int i = 0; i < n; i++) { float x0 = q[i * 2], y0 = q[i * 2 + 1], x1 = q[(i * 2 + 2) % q.length], y1 = q[(i * 2 + 3) % q.length]; if (y0 <= sy != y1 <= sy) c[ile++] = x + (x0 + (sy - y0) * (x1 - x0) / (y1 - y0)) * s; }
			Arrays.sort(c, 0, ile);
			for (int i = 0; i + 1 < ile; i += 2) odcinek(p, c[i], c[i + 1], py, pusty, pelny, fala);
		}
	}
	private static void odcinek(Plotno p, float a, float b, int y, int pusty, int pelny, Fala f) {
		int x0 = (int) Math.ceil(a), x1 = (int) Math.floor(b); if (x1 < x0) return;
		punkt(p, x0 - 1, y, x0 - a, f != null && f.y(x0) > y ? pusty : pelny); punkt(p, x1, y, b - x1, f != null && f.y(x1) > y ? pusty : pelny);
		if (f == null) { p.fill(x0, y, x1, y + 1, pelny); return; }
		int od = x0; boolean pod = f.y(x0) <= y;
		for (int x = x0 + 3; x < x1; x += 3) { boolean t = f.y(x) <= y; if (t != pod) { p.fill(od, y, x, y + 1, pod ? pelny : pusty); od = x; pod = t; } }
		p.fill(od, y, x1, y + 1, pod ? pelny : pusty);
	}
	private static void punkt(Plotno p, int x, int y, float ile, int k) { int a = (int) ((k >>> 24) * ile); if (a > 4) p.fill(x, y, x + 1, y + 1, a << 24 | k & 0xFFFFFF); }

	/** Napis z kratek wielkości s, wyśrodkowany w poziomie na x. */
	static void napis(Plotno p, String[] t, float x, float y, int s, int k) {
		int x0 = Math.round(x - t[0].length() * s / 2f), y0 = Math.round(y);
		for (int r = 0; r < t.length; r++) for (int i = 0, od; i < t[r].length(); i++) if (t[r].charAt(i) == '#') { od = i; while (i < t[r].length() && t[r].charAt(i) == '#') i++; p.fill(x0 + od * s, y0 + r * s, x0 + i * s, y0 + r * s + s, k); }
	}
	static int alfa(int k, float a) { return Math.round((k >>> 24) * Math.max(0, Math.min(1, a))) << 24 | k & 0xFFFFFF; }
}
