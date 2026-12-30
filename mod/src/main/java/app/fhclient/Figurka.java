package app.fhclient;

import java.util.Arrays;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Postać 3D ze skina, liczona piksel po pikselu na zwykłym obrazku. Dzięki temu wygląda tak samo w każdej wersji gry i może stać w dowolnym oknie. */
final class Figurka {
	static final int STOI = 0, MACHA = 1, WYGRANA = 2;
	/** Szerokość, wysokość, głębokość, miejsce na skinie, miejsce drugiej warstwy, środek względem zawiasu, zawias. */
	private static final int[][] CZESCI = {{8, 8, 8, 0, 0, 32, 0, 4, 0, 8}, {8, 12, 4, 16, 16, 16, 32, 0, 0, 2}, {4, 12, 4, 40, 16, 40, 32, -4, -6, 6}, {4, 12, 4, 32, 48, 48, 48, -4, 6, 6}, {4, 12, 4, 0, 16, 0, 32, -6, -2, -4}, {4, 12, 4, 16, 48, 0, 48, -6, 2, -4}};
	private final int w, h; private final Obraz o; private final int[] kolor, wynik; private final float[] gleb; private final int[] skora = new int[64 * 80]; private boolean smukly, jest; private long kiedy; private Object czyja;
	private final Matrix4f m = new Matrix4f(), q = new Matrix4f(); private final Vector3f p0 = new Vector3f(), p1 = new Vector3f(), p2 = new Vector3f();

	/** w, h: wielkość w pikselach ekranu. Każdy piksel to średnia z czterech, więc krawędzie są gładkie. */
	Figurka(String nazwa, int w, int h) { this.w = w; this.h = h; o = new Obraz(nazwa, w, h); kolor = new int[w * h * 4]; gleb = new float[w * h * 4]; wynik = new int[w * h]; }
	boolean pasuje(int w, int h) { return this.w == w && this.h == h; }
	void usun() { o.usun(); }
	/** skin: 64 na 64 piksele. null: własna szara postać. */
	void ubierz(Pliki.Dane skin, boolean smukly) {
		if (jest && czyja == skin) return; czyja = skin; jest = true; this.smukly = smukly; java.util.Random l = new java.util.Random(7);
		if (skin != null) System.arraycopy(skin.p(), 0, skora, 0, 4096); else { Arrays.fill(skora, 0, 4096, 0); for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if (y < 16 && x < 32 || y >= 16 && y < 32 || y >= 48 && x >= 16 && x < 48) { int s = 58 + l.nextInt(7) + (y < 16 ? 26 : 0); skora[y * 64 + x] = 0xFF000000 | s << 16 | s << 8 | s + 6; } }
		for (int i = 4096; i < skora.length; i++) skora[i] = 0xFF000000 | 238 + l.nextInt(17) << 16 | 184 + l.nextInt(34) << 8 | 40 + l.nextInt(30);
	}

	/** Ustawia postać w pozie z chwili t (w sekundach) i rysuje w x, y, w jednostkach naszego interfejsu. */
	void rysuj(Rys r, int x, int y, int poza, float t, float obrot, float skala, boolean korona) {
		long n = Zegar.ms(); if (n - kiedy >= 24 || Zegar.stale >= 0) { kiedy = n; policz(poza, t, obrot, skala, korona); } o.rysuj(r.g, x, y, w / r.p, h / r.p);
	}
	private void policz(int poza, float t, float obrot, float skala, boolean korona) {
		Arrays.fill(kolor, 0); Arrays.fill(gleb, -1e9f); float s1 = sin(t * 1.2f) * .03f, f = (1 - (float) Math.cos(t * 1.2f)) / 100, skok = poza == WYGRANA ? Math.abs(sin(t * 5)) * 2.4f : 0;
		float[][] k = {{sin(t * .9f) * .025f, 0, sin(t * .7f) * .12f}, {s1, -.035f - f, 0}, {-s1, .035f + f, 0}, {0, 0, 0}, {0, 0, 0}};
		if (poza == MACHA) { k[0] = new float[]{0, .12f, 0}; k[1] = new float[]{0, -2.55f + sin(t * 7) * .32f, 0}; k[2] = new float[]{0, .1f, 0}; k[3][1] = -.04f; k[4][1] = .04f; }
		if (poza == WYGRANA) { k[0] = new float[]{-.22f, 0, 0}; k[1] = new float[]{.1f, -2.65f - sin(t * 8) * .16f, 0}; k[2] = new float[]{.1f, 2.65f + sin(t * 8) * .16f, 0}; k[3][1] = -.12f; k[4][1] = .12f; }
		float s = h * 2 / 38f * skala; m.identity().rotateX(.1f).rotateY(obrot).translate(0, skok - 1, 0);
		for (int i = 0; i < 6; i++) {
			int[] c = CZESCI[i]; float[] z = i == 1 ? new float[3] : k[i == 0 ? 0 : i - 1]; int sz = i == 2 || i == 3 ? smukly ? 3 : 4 : c[0]; float px = i == 2 ? -4 - sz / 2f : i == 3 ? 4 + sz / 2f : c[8];
			q.set(m).translate(px, c[9], 0).rotateZ(z[1]).rotateY(z[2]).rotateX(z[0]); bryla(sz, c[1], c[2], c[3], c[4], 0, 0, c[7], 0, s, 0); bryla(sz, c[1], c[2], c[5], c[6], i == 0 ? .5f : .25f, 0, c[7], 0, s, 0);
			if (i == 0 && korona) for (int a = -1; a <= 1; a += 2) { bryla(9.8f, 2, .8f, 32, 64, 0, 0, 8.7f, 4.5f * a, s, 4); bryla(.8f, 2, 8.2f, 32, 64, 0, 4.5f * a, 8.7f, 0, s, 4); for (float b = -4.1f; b < 5; b += 4.1f) { bryla(1.6f, 2, .8f, 32, 64, 0, b, 10.7f, 4.5f * a, s, 4); if (Math.abs(b) < 1) bryla(.8f, 2, 1.6f, 32, 64, 0, 4.5f * a, 10.7f, 0, s, 4); } }
		}
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int a = 0, r = 0, g = 0, b = 0; for (int i = 0; i < 4; i++) { int c = kolor[(y * 2 + (i >> 1)) * w * 2 + x * 2 + (i & 1)]; if (c == 0) continue; a++; r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255; } int c = a == 0 ? 0 : a * 255 / 4 << 24 | r / a << 16 | g / a << 8 | b / a; if (wynik[y * w + x] != c) { wynik[y * w + x] = c; o.piksel(x, y, c); } }
		o.wyslij();
	}
	private static float sin(float a) { return (float) Math.sin(a); }
	/** Prostopadłościan o środku w x, y, z. o: o ile większy od części skina. st: gdy nie jest zerem, tyle pikseli tekstury ma każda ściana. */
	private void bryla(float sz, float wy, float gl, int u, int v, float o, float x, float y, float z, float s, int st) {
		float a = sz / 2 + o, b = wy / 2 + o, c = gl / 2 + o, w = st > 0 ? st : sz, h = st > 0 ? st : wy, d = st > 0 ? st : gl; boolean dwie = o > 0;
		sciana(x - a, y + b, z + c, 2 * a, 0, 0, 0, -2 * b, 0, u + d, v + d, w, h, 1, s, dwie); sciana(x + a, y + b, z - c, -2 * a, 0, 0, 0, -2 * b, 0, u + 2 * d + w, v + d, w, h, .62f, s, dwie);
		sciana(x - a, y + b, z - c, 0, 0, 2 * c, 0, -2 * b, 0, u, v + d, d, h, .74f, s, dwie); sciana(x + a, y + b, z + c, 0, 0, -2 * c, 0, -2 * b, 0, u + d + w, v + d, d, h, .84f, s, dwie);
		sciana(x - a, y + b, z - c, 2 * a, 0, 0, 0, 0, 2 * c, u + d, v, w, d, 1.12f, s, dwie); sciana(x - a, y - b, z + c, 2 * a, 0, 0, 0, 0, -2 * c, u + d + w, v, w, d, .5f, s, dwie);
	}
	/** Jedna ściana: róg, bok wzdłuż tekstury i bok w dół tekstury. Każdy piksel pod nią pyta, którego miejsca tekstury dotyka. */
	private void sciana(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float u, float v, float tw, float th, float jasno, float s, boolean dwie) {
		q.transformPosition(p0.set(x, y, z)); q.transformDirection(p1.set(ax, ay, az)); q.transformDirection(p2.set(bx, by, bz)); float kx = w + p0.x * s, ky = h - p0.y * s, x1 = p1.x * s, y1 = -p1.y * s, x2 = p2.x * s, y2 = -p2.y * s, wyz = x1 * y2 - y1 * x2; if (Math.abs(wyz) < .01f || wyz < 0 && !dwie) return;
		int l = Math.max(0, (int) Math.floor(kx + Math.min(0, x1) + Math.min(0, x2))), p = Math.min(w * 2 - 1, (int) Math.ceil(kx + Math.max(0, x1) + Math.max(0, x2))), g = Math.max(0, (int) Math.floor(ky + Math.min(0, y1) + Math.min(0, y2))), d = Math.min(h * 2 - 1, (int) Math.ceil(ky + Math.max(0, y1) + Math.max(0, y2)));
		for (int j = g; j <= d; j++) for (int i = l; i <= p; i++) {
			float dx = i + .5f - kx, dy = j + .5f - ky, a = (dx * y2 - dy * x2) / wyz, b = (x1 * dy - y1 * dx) / wyz; if (a < 0 || b < 0 || a >= 1 || b >= 1) continue; float zz = p0.z + a * p1.z + b * p2.z; int n = j * w * 2 + i; if (zz <= gleb[n]) continue;
			int c = skora[(int) (v + b * th) * 64 + (int) (u + a * tw)]; if ((c >>> 24) < 26) continue; gleb[n] = zz; kolor[n] = 0xFF000000 | Math.min(255, (int) ((c >> 16 & 255) * jasno)) << 16 | Math.min(255, (int) ((c >> 8 & 255) * jasno)) << 8 | Math.min(255, (int) ((c & 255) * jasno));
		}
	}
}
