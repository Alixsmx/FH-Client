package app.fhclient;

import app.fhclient.mixin.KameraMixin;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Sodium przy każdym ruchu kamery szuka od nowa, które kawałki świata widać. Przy 1000 FPS obraz między klatkami prawie się nie zmienia,
 * więc szukamy z zapasem na boki i dopiero wtedy, gdy ten zapas zaczyna się kończyć. Nic nie znika z ekranu, a procesor ma dużo mniej pracy.
 */
public final class Teren {
	/** Ile dalej na boki szukamy (tangens 3,5 stopnia) i po jakim obrocie szukamy od nowa. */
	static final float ZAPAS = .061f; private static final float OBROT = 1.5f;
	private static final boolean NVIDIUM = FabricLoader.getInstance().isModLoaded("nvidium");
	private static long kiedy, koszt = 40_000; private static float obrot, pochyl, m00, m11; private static Vec3 miejsce = Vec3.ZERO; private static boolean zaraz = true, szeroko, tyk = true, shader; private static int nr;

	static void tick() { tyk = true; if (nr++ % 5 == 0) shader = Shadery.jest() && Shadery.uzywane(); }
	/** Coś musi być widać od razu: usunięty kawałek świata albo blok postawiony przez gracza. */
	public static void zaraz() { zaraz = true; }
	/** Ruchome tekstury gra przesuwa raz na tick, więc raz na tick wystarczy sprawdzić, które widać. */
	public static boolean tekstury() { boolean t = tyk; tyk = false; return t || shader; }
	/** Sodium dostało pole widzenia z zapasem. Bez tego szukamy w każdej klatce, jak zwykle. */
	static void szeroko() { szeroko = true; }
	public static void koszt(long ns) { koszt += (Math.min(ns, 4_000_000) - koszt) / 8; }

	public static boolean pora(Matrix4f obraz, boolean wszystko) {
		KameraMixin k = (KameraMixin) Minecraft.getInstance().gameRenderer.getMainCamera(); Vec3 p = k.fhclient$miejsce(); float a = k.fhclient$obrot(), b = k.fhclient$pochylenie(), x = obraz == null ? 0 : obraz.m00(), y = obraz == null ? 0 : obraz.m11(); long t = System.nanoTime();
		if (szeroko && !wszystko && !zaraz && !shader && !NVIDIUM && t - kiedy < Mth.clamp(koszt * 25, 4_000_000, 14_000_000) && Math.abs(Mth.wrapDegrees(a - obrot)) < OBROT && Math.abs(b - pochyl) < OBROT && p.distanceToSqr(miejsce) < .16 && Math.abs(x - m00) <= Math.abs(m00) * .02f && Math.abs(y - m11) <= Math.abs(m11) * .02f) return false;
		zaraz = szeroko = false; kiedy = t; obrot = a; pochyl = b; miejsce = p; m00 = x; m11 = y; return true;
	}
	static boolean shader() { return shader; }
}
