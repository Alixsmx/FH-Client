package app.fhclient;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Mniej rysowania w tłumie: tylko najbliższe postacie i stwory, a ozdoby i leżące przedmioty tylko z bliska.
 * Niczego nie pokazuje, tylko pomija to, co i tak jest daleko, więc nie daje przewagi.
 */
public final class Byty {
	private static double[] odl = new double[256]; private static double prog = Double.MAX_VALUE;

	/** Raz na tick: jak daleko sięga N najbliższych postaci. Gracze liczą się, jakby stali dwa razy bliżej. */
	static void tick(Minecraft mc) {
		int limit = Ustawienia.u.limitBytow; prog = Double.MAX_VALUE; if (limit <= 0 || mc.level == null || mc.player == null) return;
		int n = 0; for (Entity e : mc.level.entitiesForRendering()) if (e instanceof LivingEntity && !(e instanceof ArmorStand) && e != mc.player) { if (n == odl.length) odl = Arrays.copyOf(odl, n * 2); odl[n++] = waga(mc, e); }
		if (n <= limit) return; Arrays.sort(odl, 0, n); prog = odl[limit - 1];
	}
	private static double waga(Minecraft mc, Entity e) { double d = e.distanceToSqr(mc.player); return e instanceof Player ? d / 4 : d; }

	public static boolean pomin(Entity e) {
		Minecraft mc = Minecraft.getInstance(); if (mc.player == null || e == mc.player) return false; int z = Ustawienia.u.zasiegOzdob;
		if (e instanceof LivingEntity && !(e instanceof ArmorStand)) return prog != Double.MAX_VALUE && !e.isCurrentlyGlowing() && waga(mc, e) > prog;
		return z > 0 && (e instanceof ArmorStand || e instanceof HangingEntity || e instanceof ItemEntity || e instanceof ExperienceOrb) && e.distanceToSqr(mc.player) > z * z;
	}
}
