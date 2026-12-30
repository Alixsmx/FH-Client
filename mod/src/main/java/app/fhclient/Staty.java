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
		if (n - okno < 500_000_000L || ileKlatek < 4) return; MINUTA[nrMinuty++ % 120] = (int) (ileKlatek * 1_000_000_000L / Math.max(1, n - okno)); long sumaCzasu = 0; for (int i = 0; i < ileKlatek; i++) sumaCzasu += CZASY[i]; ostCzas = sumaCzasu / ileKlatek; okno = n;
		java.util.Arrays.sort(CZASY, 0, ileKlatek); szczyt = fps(0, Math.max(1, ileKlatek / 10)); dolek = fps(ileKlatek - Math.max(1, ileKlatek / 100), ileKlatek); ileKlatek = 0;
	}
	/** Średnia z ostatniej minuty, po jednym pomiarze na pół sekundy. */
	private static final int[] MINUTA = new int[120]; private static int nrMinuty;
	static int sredniaMinuty() { int n = Math.min(120, nrMinuty), s = 0; for (int i = 0; i < n; i++) s += MINUTA[i]; return n == 0 ? 0 : s / n; }
	static double klatkaMs() { return ostCzas / 1e6; } private static long ostCzas;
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

	// ── Ta walka i cała sesja ──
	static long walkaOd, walkaOst, ostCios, bezRuchu = System.currentTimeMillis(); static int odstep, zadane, otrzymane, ciosy, krytyki, biegiem, zabici, zabiciGracze, zgony, seria, najSeria, skoki; static double strata, ostatnieObrazenia, sumaLadunku, droga; static String rodzaj = "", ocena = "", rada = ""; static LivingEntity wrog;
	private static float hp = -1; private static boolean zyje = true, naZiemi = true; private static int biegWalki, krytWalki, ciosyWalki, pudlaNaStart; private static double ladunekWalki;
	static boolean walka() { return walkaOd > 0; }
	private static void doWalki() { long t = System.currentTimeMillis(); if (walkaOd == 0) { walkaOd = t; zadane = otrzymane = biegWalki = krytWalki = ciosyWalki = 0; strata = ladunekWalki = 0; pudlaNaStart = pudla; } walkaOst = t; }
	/** Ocena po walce: wymiana ciosów, celność i to, jak naładowane były uderzenia. */
	private static void koniecWalki() {
		walkaOd = 0; if (ciosyWalki < 3) return; double w = zadane / (double) Math.max(1, zadane + otrzymane), c = ciosyWalki / (double) Math.max(1, ciosyWalki + pudla - pudlaNaStart), l = ladunekWalki / ciosyWalki; int p = (int) Math.round(w * 50 + c * 30 + l * 20);
		ocena = (p >= 85 ? "S" : p >= 72 ? "A" : p >= 58 ? "B" : p >= 44 ? "C" : "D") + "\t" + p + " / 100";
		rada = l < .75 ? Ustawienia.t("Czekaj na pełny cios, klikasz za szybko", "Wait for a full charge, you click too fast") : c < .5 ? Ustawienia.t("Celuj spokojniej, połowa ciosów mija cel", "Aim calmer, half of your swings miss") : biegWalki * 3 < ciosyWalki ? Ustawienia.t("Uderzaj w biegu, przeciwnik poleci dalej", "Hit while sprinting for more knockback") : krytWalki == 0 ? Ustawienia.t("Uderzaj, gdy spadasz: to cios krytyczny", "Hit while falling to land criticals") : w < .5 ? Ustawienia.t("Cofaj się po ciosie, dostajesz więcej niż zadajesz", "Step back after a hit, you take more than you give") : Ustawienia.t("Dobra walka, tak trzymaj", "Good fight, keep it up");
	}
	static void zeWalki(Minecraft mc) {
		var p = mc.player; long t = System.currentTimeMillis(); if (walkaOd > 0 && t - walkaOst > 6000) koniecWalki();
		if (hp >= 0 && p.getHealth() < hp) { ostatnieObrazenia = hp - p.getHealth(); if (walka()) strata += ostatnieObrazenia; } hp = p.getHealth(); boolean z = p.isAlive(); if (zyje && !z) { zgony++; seria = 0; if (walka()) koniecWalki(); } zyje = z;
		if (wrog != null && (!wrog.isAlive() || wrog.isRemoved())) { if (!wrog.isAlive() && t - ostCios < 5000) { zabici++; seria++; najSeria = Math.max(najSeria, seria); if (wrog instanceof net.minecraft.world.entity.player.Player) zabiciGracze++; } wrog = null; }
		double dx = p.getX() - p.xo, dz = p.getZ() - p.zo, d = Math.sqrt(dx * dx + dz * dz); if (d < 20) droga += d; if (d > .01 || p.yRotO != p.getYRot()) bezRuchu = t; boolean n = p.onGround(); if (naZiemi && !n && mc.options.keyJump.isDown()) skoki++; naZiemi = n;
	}
	static double tps() { return TPS_ILE < 3 ? 20 : tpsTeraz; }
	private static int TPS_ILE; private static double tpsTeraz = 20; private static final long[] KIEDY = new long[11], CZAS = new long[11]; private static Object swiatTps;
	/** Serwer co sekundę podaje czas świata. Jeśli płynie wolniej niż 20 tików na sekundę, serwer nie wyrabia. */
	private static void mierzTps(Minecraft mc, int tik) {
		if (swiatTps != mc.level) { swiatTps = mc.level; TPS_ILE = 0; } if (tik % 20 != 0) return; System.arraycopy(KIEDY, 1, KIEDY, 0, 10); System.arraycopy(CZAS, 1, CZAS, 0, 10); KIEDY[10] = System.nanoTime(); CZAS[10] = mc.level.getGameTime(); TPS_ILE = Math.min(11, TPS_ILE + 1);
		int a = 11 - TPS_ILE; double s = (KIEDY[10] - KIEDY[a]) / 1e9; if (s > 1) tpsTeraz = Math.max(0, Math.min(20, (CZAS[10] - CZAS[a]) / s));
	}
	private static int tik;

	static void atak(Minecraft mc, Entity e) {
		var p = mc.player; long t = System.currentTimeMillis(); float ld = p.getAttackStrengthScale(.5f); boolean kryt = ld > .9f && p.fallDistance > 0 && !p.onGround() && !p.onClimbable() && !p.isInWater() && !p.isPassenger() && !p.isSprinting(), bieg = ld > .9f && p.isSprinting();
		if (e instanceof LivingEntity x) { doWalki(); wrog = x; odstep = ostCios == 0 || t - ostCios > 5000 ? 0 : (int) (t - ostCios); ostCios = t; ciosy++; ciosyWalki++; sumaLadunku += ld; ladunekWalki += ld; if (kryt) { krytyki++; krytWalki++; } if (bieg) { biegiem++; biegWalki++; } rodzaj = kryt ? Ustawienia.t("Krytyczny", "Critical") : bieg ? Ustawienia.t("Z rozbiegu", "Sprint hit") : ld > .9f ? Ustawienia.t("Pełny", "Full") : Ustawienia.t("Słaby", "Weak"); }
		celne++; zasieg = Math.sqrt(e.getBoundingBox().distanceToSqr(mc.player.getEyePosition()));
		if (e instanceof LivingEntity l) { cel = l; celBol = l.hurtTime; czekam = 12; }
	}

	static void tick(Minecraft mc) {
		if (mc.player == null) { cel = null; combo = 0; hp = -1; wrog = null; walkaOd = 0; return; } mierzTps(mc, ++tik); zeWalki(mc);
		if (cel != null) {
			if (cel.hurtTime > celBol) { trafienia++; zadane++; combo++; najCombo = Math.max(najCombo, combo); sumaZasiegu += zasieg; ostatnie = System.currentTimeMillis(); cel = null; if (Ustawienia.u.dzwiek) mc.player.playSound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, .4f, 1.5f); }
			else { celBol = cel.hurtTime; if (--czekam <= 0) cel = null; }
		}
		if (mc.player.hurtTime > mojBol || System.currentTimeMillis() - ostatnie > 4000) combo = 0;
		if (mc.player.hurtTime > mojBol) { var z = mc.player.getLastDamageSource(); if (z != null && z.getEntity() != null && z.getEntity() != mc.player) { doWalki(); otrzymane++; } else if (walka()) otrzymane++; }
		mojBol = mc.player.hurtTime;
	}

	static int celnosc() { int w = celne + pudla; return w == 0 ? 0 : Math.round(100f * celne / w); }
	static double sredniZasieg() { return trafienia == 0 ? 0 : sumaZasiegu / trafienia; }
	static void zeruj() { ciosy = krytyki = biegiem = zabici = zabiciGracze = zgony = seria = najSeria = 0; sumaLadunku = 0; ocena = rada = ""; najCombo = trafienia = celne = pudla = najCps = 0; sumaZasiegu = 0; }
}
