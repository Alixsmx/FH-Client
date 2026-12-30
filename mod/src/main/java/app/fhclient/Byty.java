package app.fhclient;

import app.fhclient.mixin.KameraMixin;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Mniej rysowania w tłumie: tylko najbliższe postacie i stwory, a ozdoby i leżące przedmioty tylko z bliska.
 * Niczego nie pokazuje, tylko pomija to, co i tak jest daleko, więc nie daje przewagi.
 */
public final class Byty {
	/** Stopnie automatycznej płynności: limit postaci i zasięg ozdób. */
	private static final int[] LIMITY = {Integer.MAX_VALUE, 80, 50, 30, 18, 10}, ZASIEGI = {Integer.MAX_VALUE, 48, 32, 24, 16, 8};
	private static int stopien, licznik, dobrze;
	static int stopien() { return stopien; }
	private static void plynnosc(Minecraft mc) {
		int cel = Ustawienia.u.cel; if (cel <= 0) { stopien = 0; return; } if (++licznik % 30 != 0 || mc.screen != null || TestFps.trwa()) return; int fps = mc.getFps();
		if (fps < cel) { dobrze = 0; stopien = Math.min(5, stopien + 1); } else if (fps > cel * 1.35 && ++dobrze >= 4) { dobrze = 0; stopien = Math.max(0, stopien - 1); }
	}
	private static int lekko(int gracza, int auto) { return gracza <= 0 ? auto == Integer.MAX_VALUE ? 0 : auto : Math.min(gracza, auto); }
	private static double[] odl = new double[256]; private static double prog = Double.MAX_VALUE;

	/** Raz na tick: jak daleko sięga N najbliższych postaci. Gracze liczą się, jakby stali dwa razy bliżej. */
	static void tick(Minecraft mc) {
		odNowa = true; tik++; plynnosc(mc); int limit = lekko(Ustawienia.u.limitBytow, LIMITY[stopien]); prog = Double.MAX_VALUE; if (limit <= 0 || mc.level == null || mc.player == null) return;
		int n = 0; for (Entity e : mc.level.entitiesForRendering()) if (e instanceof LivingEntity && !(e instanceof ArmorStand) && e != mc.player) { if (n == odl.length) odl = Arrays.copyOf(odl, n * 2); odl[n++] = waga(mc, e); }
		if (n <= limit) return; Arrays.sort(odl, 0, n); prog = odl[limit - 1];
	}
	public static boolean cienie() { return Teren.shader(); }
	private static double waga(Minecraft mc, Entity e) { double d = e.distanceToSqr(mc.player); return e instanceof Player ? d / 4 : d; }

	/** Odpowiedź „widać czy nie” ważna do zmiany numeru: do ticku, obrotu o pół stopnia, kroku albo przez 8 milisekund. Gra i tak sprawdza z półblokowym zapasem dookoła postaci. */
	public interface Widac { int fhclient$nr(); boolean fhclient$widac(); void fhclient$ustaw(int nr, boolean w); Component fhclient$nazwa(int tik); void fhclient$nazwij(Component n, int tik); }
	private static int tik = 1;
	public static int tik() { return tik; }
	private static int nr = 1; private static long sprawdzono; private static float kx, ky; private static double kfov; private static Vec3 km = Vec3.ZERO;
	public static int nr() { return nr; }
	private static void sprawdz(KameraMixin k, boolean tick) {
		long t = System.nanoTime(); float a = k.fhclient$obrot(), b = k.fhclient$pochylenie(); Vec3 p = k.fhclient$miejsce(); if (!tick && !Teren.shader() && t - sprawdzono < 8_000_000 && Math.abs(net.minecraft.util.Mth.wrapDegrees(a - kx)) < .5f && Math.abs(b - ky) < .5f && p.distanceToSqr(km) < .01 && Math.abs(Punkty.fov - kfov) < .5) return;
		if (++nr == 0) nr = 1; sprawdzono = t; kx = a; ky = b; km = p; kfov = Punkty.fov;
	}
	private static final List<Entity> BLISKO = new ArrayList<>(); private static boolean odNowa = true; private static int ile = -1; private static Object swiat;
	/** Postacie, które w tym ticku mogą być widoczne: w zasięgu, z zapasem na ruch, i w limicie. Listę składamy raz na tick albo gdy ktoś doszedł. */
	public static Iterable<Entity> blisko(Iterable<Entity> wszystkie) {
		Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) { nr++; return wszystkie; } int n = mc.level.getEntityCount(); KameraMixin q = (KameraMixin) mc.gameRenderer.getMainCamera(); boolean nowe = odNowa || n != ile || swiat != mc.level; sprawdz(q, nowe); if (!nowe) return BLISKO;
		odNowa = false; ile = n; swiat = mc.level; BLISKO.clear(); Vec3 k = q.fhclient$miejsce();
		for (Entity e : wszystkie) { double d = Math.max(0, Math.sqrt(e.distanceToSqr(k)) - 6); if ((e.shouldRenderAtSqrDistance(d * d) || zDaleka(e)) && !pomin(e)) BLISKO.add(e); } return BLISKO;
	}
	/** Te widać dalej, niż mówi ich wielkość: smycz, promień strażnika i kryształu. */
	private static boolean zDaleka(Entity e) { return e instanceof Leashable l && l.isLeashed() || e instanceof Guardian || e instanceof EndCrystal || e.isVehicle(); }

	public static boolean pomin(Entity e) {
		Minecraft mc = Minecraft.getInstance(); if (mc.player == null || e == mc.player) return false; int z = lekko(Ustawienia.u.zasiegOzdob, ZASIEGI[stopien]);
		if (e instanceof LivingEntity && !(e instanceof ArmorStand)) return prog != Double.MAX_VALUE && !e.isCurrentlyGlowing() && waga(mc, e) > prog;
		return z > 0 && (e instanceof ArmorStand || e instanceof HangingEntity || e instanceof ItemEntity || e instanceof ExperienceOrb) && e.distanceToSqr(mc.player) > z * z;
	}
}
