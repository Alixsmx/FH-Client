package app.fhclient;

import net.minecraft.world.phys.Vec3;

/** Ostatni policzony kolor, osobno dla nieba i osobno dla mgły: rozpoznajemy je po tym, kto pyta. */
public final class Mgla {
	private static final class Kolor { Class<?> kto; Vec3 gdzie, kolor; long kiedy; }
	private static final Kolor[] K = {new Kolor(), new Kolor(), new Kolor(), new Kolor()}; private static int nast;
	private static Kolor moj(Class<?> c) { for (Kolor k : K) if (k.kto == c) return k; return null; }
	public static Vec3 gotowy(Vec3 p, Class<?> c) { Kolor k = moj(c); return !Teren.shader() && k != null && System.nanoTime() - k.kiedy < 12_500_000 && k.gdzie.distanceToSqr(p) < .06 ? k.kolor : null; }
	public static void zapisz(Vec3 p, Class<?> c, Vec3 kolor) { Kolor k = moj(c); if (k != null && k.kolor == kolor) return; if (k == null) { k = K[nast++ & 3]; k.kto = c; } k.gdzie = p; k.kolor = kolor; k.kiedy = System.nanoTime(); }
}
