package app.fhclient.mixin;

import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/** Reszta z dzielenia przez 360 jest dla procesora bardzo wolna, a kąty prawie zawsze mieszczą się w jednym albo dwóch obrotach. Wynik jest co do bitu ten sam. */
@Mixin(Mth.class)
abstract class KatMixin {
	/** @author FH @reason bez wolnego dzielenia */
	@Overwrite public static float wrapDegrees(float k) { if (!(k > -360 && k < 360)) { if (k >= 360 && k < 720) k -= 360; else if (k <= -360 && k > -720) k += 360; else k %= 360; } if (k >= 180) k -= 360; if (k < -180) k += 360; return k; }
	/** @author FH @reason bez wolnego dzielenia */
	@Overwrite public static double wrapDegrees(double k) { if (!(k > -360 && k < 360)) { if (k >= 360 && k < 720) k -= 360; else if (k <= -360 && k > -720) k += 360; else k %= 360; } if (k >= 180) k -= 360; if (k < -180) k += 360; return k; }
}
