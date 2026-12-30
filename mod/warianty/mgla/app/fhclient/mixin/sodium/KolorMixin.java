package app.fhclient.mixin.sodium;

import app.fhclient.Mgla;
import java.util.function.Function;
import net.caffeinemc.mods.sodium.client.util.color.FastCubicSampler;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Kolor nieba i mgły jest mieszany z 216 miejsc wokół gracza. Raz na 1/80 sekundy wygląda tak samo. */
@Mixin(value = FastCubicSampler.class, remap = false)
abstract class KolorMixin {
	@Inject(method = "sampleColor", at = @At("HEAD"), cancellable = true) private static void fhclient$gotowy(Vec3 p, FastCubicSampler.ColorFetcher f, Function<Vec3, Vec3> t, CallbackInfoReturnable<Vec3> w) { Vec3 k = Mgla.gotowy(p, f.getClass()); if (k != null) w.setReturnValue(k); }
	@Inject(method = "sampleColor", at = @At("RETURN")) private static void fhclient$zapisz(Vec3 p, FastCubicSampler.ColorFetcher f, Function<Vec3, Vec3> t, CallbackInfoReturnable<Vec3> w) { Mgla.zapisz(p, f.getClass(), w.getReturnValue()); }
}
