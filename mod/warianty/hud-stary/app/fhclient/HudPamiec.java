package app.fhclient;

import app.fhclient.mixin.GuiMixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.Arrays;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

/**
 * Cały HUD, gry i nasz, rysujemy na osobny przezroczysty obraz 60 razy na sekundę i po każdym kliknięciu, a co klatkę nakładamy go gotowy.
 * Nakładamy tylko te pola ekranu, na których coś jest, więc karta graficzna też nie traci czasu na puste miejsca.
 * Celownik, winieta i punkty na mapie świata idą po staremu w każdej klatce, bo muszą pasować do obrazu za nimi.
 */
public final class HudPamiec {
	/** fhclient.hudCo wydłuża przerwę w testach, gdzie gra rysuje kilkanaście klatek na sekundę. */
	private static final long CO = Long.getLong("fhclient.hudCo", 16) * 1_000_000; private static final int POLE = 60;
	/** Trwa rysowanie na nasz obraz. nakladki i celownik: gra chciała je narysować. */
	public static boolean zapis, nakladki, celownik; private static boolean jest, wlaczony, caly;
	private static long kiedy, klatka; private static double srednia = 1e7, skala; private static int szer, wys, kol, wie, odcisk; private static boolean[] pola = new boolean[0]; private static float[] prost = new float[256];

	/** Przy małej liczbie FPS odświeżanie wypadałoby w każdej klatce i nic by nie dało. */
	private static boolean mozna(Minecraft mc) {
		long t = System.nanoTime(); srednia += (Math.min(1e8, t - klatka) - srednia) * .02; klatka = t; wlaczony = srednia < (wlaczony ? 4.5e6 : 3.5e6) || CO > 100_000_000; return wlaczony && !Teren.shader() && mc.level != null && mc.player != null && FHClient.spokojny(mc);
	}
	public static void rysuj(Gui gui, GuiGraphics g, DeltaTracker d, Operation<Void> o) {
		Minecraft mc = Minecraft.getInstance(); if (!mozna(mc)) { jest = false; o.call(gui, g, d); return; }
		int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight(); double s = mc.getWindow().getGuiScale(); long t = System.nanoTime(); g.flush();
		int z0 = FHClient.odcisk(mc);
		if (!jest || t - kiedy >= CO || z0 != odcisk || w != szer || h != wys || s != skala) {
			szer = w; wys = h; skala = s; kiedy = t; odcisk = z0; kol = (w + POLE - 1) / POLE; wie = (h + POLE - 1) / POLE; if (pola.length < kol * wie) pola = new boolean[kol * wie]; Arrays.fill(pola, false); caly = nakladki = celownik = false; HudGl.zacznij(w, h); zapis = true;
			try { o.call(gui, g, d); g.flush(); } finally { zapis = false; HudGl.skoncz(); } uloz(); jest = true;
		}
		GuiMixin z = (GuiMixin) gui; if (nakladki) z.fhclient$nakladki(g, d); FHClient.naZywo(g); if (celownik) z.fhclient$celownik(g, d); g.flush(); HudGl.poloz();
	}

	/** Zaznacza pola ekranu pod każdym narysowanym kształtem. */
	public static void dolicz(MeshData m) {
		if (caly) return; Matrix4f q = RenderSystem.getModelViewMatrix(); if (q.m00() != 1 || q.m11() != 1 || q.m30() != 0 || q.m31() != 0) { caly = true; return; }
		MeshData.DrawState d = m.drawState(); ByteBuffer b = m.vertexBuffer(); int r = d.format().getVertexSize(), n = d.vertexCount(), k = d.mode() == VertexFormat.Mode.QUADS ? 4 : d.mode() == VertexFormat.Mode.TRIANGLES ? 3 : n; float s = (float) skala / POLE; int p = b.position();
		for (int i = 0; i + k <= n; i += k) {
			float x0 = 1e9f, y0 = 1e9f, x1 = -1e9f, y1 = -1e9f; for (int j = 0; j < k; j++) { int a = p + (i + j) * r; float x = b.getFloat(a), y = b.getFloat(a + 4); x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); }
			int a0 = Math.max(0, (int) Math.floor(x0 * s - .02f)), a1 = Math.min(kol - 1, (int) Math.floor(x1 * s + .02f)), b0 = Math.max(0, (int) Math.floor(y0 * s - .02f)), b1 = Math.min(wie - 1, (int) Math.floor(y1 * s + .02f)); for (int y = b0; y <= b1; y++) Arrays.fill(pola, y * kol + a0, y * kol + Math.max(a0, a1 + 1), true);
		}
	}
	/** Sąsiednie zajęte pola w jednym rzędzie to jeden prostokąt. */
	private static void uloz() {
		int n = 0; if (caly) { prost[0] = 0; prost[1] = 0; prost[2] = szer; prost[3] = wys; n = 1; }
		else for (int y = 0; y < wie; y++) for (int x = 0; x < kol; ) { if (!pola[y * kol + x]) { x++; continue; } int e = x; while (e < kol && pola[y * kol + e]) e++; if ((n + 1) * 4 > prost.length) prost = Arrays.copyOf(prost, prost.length * 2); prost[n * 4] = x * POLE; prost[n * 4 + 1] = y * POLE; prost[n * 4 + 2] = Math.min(szer, e * POLE); prost[n * 4 + 3] = Math.min(wys, (y + 1) * POLE); n++; x = e; }
		HudGl.siatka(prost, n, szer, wys, (float) skala);
	}
	static int polaRazem() { int n = 0; for (boolean b : pola) if (b) n++; return caly ? -1 : n; }
}
