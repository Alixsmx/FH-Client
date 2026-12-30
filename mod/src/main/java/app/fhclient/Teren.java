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
	/** Ile stopni dalej na boki szukamy i po jakim obrocie szukamy od nowa. Im szybciej gracz się obraca, tym większy zapas. Stojąc w miejscu rysujemy prawie tylko to, co na ekranie. */
	static float zapas = .02f; private static float prog = .5f, pa, pb; private static long klatka, dlugosc = 5_000_000; static void klatka() { shader(Shadery.jest() && Shadery.uzywane()); long t = System.nanoTime(); dlugosc = Math.max(100_000, Math.min(50_000_000, t - klatka)); klatka = t; }
	/** Zapas na krok gracza, w blokach. */
	static final float KROK = .4f;
	private static final boolean NVIDIUM = FabricLoader.getInstance().isModLoaded("nvidium");
	private static long kiedy, koszt = 40_000; private static float obrot, pochyl; private static final Matrix4f OBRAZ = new Matrix4f(); private static Vec3 miejsce = Vec3.ZERO; private static boolean zaraz = true, szeroko, tyk = true, shader;

	static void tick() { tyk = true; }
	/** Coś musi być widać od razu: usunięty kawałek świata albo blok postawiony przez gracza. */
	public static void zaraz() { zaraz = true; }
	/** Ruchome tekstury gra przesuwa raz na tick, więc raz na tick wystarczy sprawdzić, które widać. */
	public static boolean tekstury() { boolean t = tyk; tyk = false; return t || shader; }
	/** Sodium dostało pole widzenia z zapasem. Bez tego szukamy w każdej klatce, jak zwykle. */
	static void szeroko() { szeroko = true; }
	public static void koszt(long ns) { koszt += (Math.min(ns, 4_000_000) - koszt) / 8; }

	public static boolean pora(Matrix4f obraz, boolean wszystko) {
		KameraMixin k = (KameraMixin) Minecraft.getInstance().gameRenderer.getMainCamera(); Vec3 p = k.fhclient$miejsce(); float a = k.fhclient$obrot(), b = k.fhclient$pochylenie(); long t = System.nanoTime(), co = Mth.clamp(koszt * 25, 4_000_000, 14_000_000); float v = Math.max(Math.abs(Mth.wrapDegrees(a - pa)), Math.abs(b - pb)) / dlugosc; pa = a; pb = b;
		if (szeroko && !wszystko && !zaraz && !shader && !NVIDIUM && t - kiedy < co && Math.abs(Mth.wrapDegrees(a - obrot)) < prog && Math.abs(b - pochyl) < prog && p.distanceToSqr(miejsce) < KROK * KROK && obraz != null && takiSam(obraz)) return false;
		zaraz = szeroko = false; kiedy = t; obrot = a; pochyl = b; miejsce = p; if (obraz != null) OBRAZ.set(obraz); float s = Mth.clamp(v * co * 1.6f + .4f, .7f, 3.5f); zapas = (float) Math.tan(Math.toRadians(s)); prog = s * .43f; return true;
	}
	/** Pole widzenia i przechył ekranu, na przykład po ciosie albo przy przybliżeniu. */
	private static boolean takiSam(Matrix4f m) { return Math.abs(m.m00() - OBRAZ.m00()) + Math.abs(m.m01() - OBRAZ.m01()) + Math.abs(m.m10() - OBRAZ.m10()) + Math.abs(m.m11() - OBRAZ.m11()) + Math.abs(m.m20() - OBRAZ.m20()) + Math.abs(m.m21() - OBRAZ.m21()) < .015f; }
	/** Trwa rysowanie świata: między kawałkami nie odpinamy tego, co zaraz znowu podepniemy. */
	public static boolean petla;
	/** Przy shaderach wszystkie nasze skróty są wyłączone: shader sam ustawia kartę graficzną i liczy na to, że gra zostawi ją dokładnie taką, jak zwykle. Sprawdzamy to na początku każdej klatki. */
	static boolean shader() { return shader; }
	public static boolean shaderAktywny() { return shader; }
	public static void shader(boolean s) { if (s != shader) { shader = s; zaraz = true; PamiecGl.zapomnij(); } }
	private static long sprzatano;
	public static boolean sprzatanie() { long t = System.nanoTime(); if (t - sprzatano < 10_000_000) return false; sprzatano = t; return true; }
}
