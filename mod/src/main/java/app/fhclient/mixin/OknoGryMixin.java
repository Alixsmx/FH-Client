package app.fhclient.mixin;

import app.fhclient.Skala;
import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mniejszy ekwipunek i menu gry. */
@Mixin(Window.class)
abstract class OknoGryMixin {
	@Inject(method = "calculateScale", at = @At("RETURN"), cancellable = true)
	private void fhclient$skala(CallbackInfoReturnable<Integer> cir) { int r = cir.getReturnValueI(), n = Skala.popraw(r); if (n != r) cir.setReturnValue(n); }
}
