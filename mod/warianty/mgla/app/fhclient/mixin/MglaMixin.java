package app.fhclient.mixin;

import app.fhclient.Mgla;
import net.minecraft.util.CubicSampler;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Kolor nieba i mgły gra miesza co klatkę z 216 miejsc wokół gracza. Raz na 1/80 sekundy wygląda tak samo. */
@Mixin(CubicSampler.class)
abstract class MglaMixin {
	@Inject(method = "gaussianSampleVec3", at = @At("HEAD"), cancellable = true) private static void fhclient$gotowy(Vec3 p, CubicSampler.Vec3Fetcher f, CallbackInfoReturnable<Vec3> w) { Vec3 k = Mgla.gotowy(p, f.getClass()); if (k != null) w.setReturnValue(k); }
	@Inject(method = "gaussianSampleVec3", at = @At("RETURN")) private static void fhclient$zapisz(Vec3 p, CubicSampler.Vec3Fetcher f, CallbackInfoReturnable<Vec3> w) { Mgla.zapisz(p, f.getClass(), w.getReturnValue()); }
}
