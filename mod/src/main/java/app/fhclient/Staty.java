package app.fhclient;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

/** Kliknięcia, combo i trening. Tylko liczy to, co gracz sam zrobił; nic nie klika ani nie celuje. */
final class Staty {
	static final long START = System.currentTimeMillis();
	private static final long[][] KLIKI = new long[2][64];
	private static final int[] NR = new int[2];
	static final boolean[] WCISNIETE = new boolean[2];
	static int combo, najCombo, trafienia, celne, pudla, najCps;
	static double zasieg, sumaZasiegu;
	static long ostatnie;
	private static LivingEntity cel;
	private static int celBol, mojBol, czekam;

	/** szczyt: FPS najszybszych 10% klatek, dolek: najwolniejszego 1%. Liczone dwa razy na sekundę. */
	static int szczyt, dolek;
	private static final int[] CZASY = new int[4096]; private static int ileKlatek; private static long ostKlatka, okno;
	private static void zmierz() {
		long n = System.nanoTime(); if (ostKlatka != 0 && ileKlatek < CZASY.length) CZASY[ileKlatek++] = (int) Math.min(Integer.MAX_VALUE, n - ostKlatka); ostKlatka = n;
		if (n - okno < 500_000_000L || ileKlatek < 4) return; okno = n;
		java.util.Arrays.sort(CZASY, 0, ileKlatek); szczyt = fps(0, Math.max(1, ileKlatek / 10)); dolek = fps(ileKlatek - Math.max(1, ileKlatek / 100), ileKlatek); ileKlatek = 0;
	}
	private static int fps(int od, int doo) { long s = 0; for (int i = od; i < doo; i++) s += CZASY[i]; return (int) (1_000_000_000L * (doo - od) / Math.max(1, s)); }

	/** Raz na klatkę: przy setkach FPS nie ucieknie żadne kliknięcie. */
	static void klatka(Minecraft mc) {
		zmierz(); long uchwyt = Ekran.uchwyt(mc);
		for (int i = 0; i < 2; i++) {
			boolean w = mc.screen == null && GLFW.glfwGetMouseButton(uchwyt, i) == GLFW.GLFW_PRESS;
			if (w && !WCISNIETE[i]) {
				KLIKI[i][NR[i]++ & 63] = System.currentTimeMillis();
				if (i == 0) { najCps = Math.max(najCps, cps(0)); if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.MISS) pudla++; }
			}
			WCISNIETE[i] = w;
		}
	}

	static int cps(int i) {
		long od = System.currentTimeMillis() - 1000; int n = 0;
		for (long k : KLIKI[i]) if (k > od) n++;
		return n;
	}

	static void atak(Minecraft mc, Entity e) {
		celne++; zasieg = Math.sqrt(e.getBoundingBox().distanceToSqr(mc.player.getEyePosition()));
		if (e instanceof LivingEntity l) { cel = l; celBol = l.hurtTime; czekam = 12; }
	}

	static void tick(Minecraft mc) {
		if (mc.player == null) { cel = null; combo = 0; return; }
		if (cel != null) {
			if (cel.hurtTime > celBol) { trafienia++; combo++; najCombo = Math.max(najCombo, combo); sumaZasiegu += zasieg; ostatnie = System.currentTimeMillis(); cel = null; if (Ustawienia.u.dzwiek) mc.player.playSound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, .4f, 1.5f); }
			else { celBol = cel.hurtTime; if (--czekam <= 0) cel = null; }
		}
		if (mc.player.hurtTime > mojBol || System.currentTimeMillis() - ostatnie > 4000) combo = 0;
		mojBol = mc.player.hurtTime;
	}

	static int celnosc() { int w = celne + pudla; return w == 0 ? 0 : Math.round(100f * celne / w); }
	static double sredniZasieg() { return trafienia == 0 ? 0 : sumaZasiegu / trafienia; }
	static void zeruj() { najCombo = trafienia = celne = pudla = najCps = 0; sumaZasiegu = 0; }
}
