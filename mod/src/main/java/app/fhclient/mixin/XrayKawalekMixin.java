package app.fhclient.mixin;

import app.fhclient.Cheaty;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Oznacza wątek, który właśnie buduje obraz kawałka świata. Tylko wtedy X-ray ukrywa bloki. */
@Mixin(SectionCompiler.class)
abstract class XrayKawalekMixin {
	@Inject(method = "compile", at = @At("HEAD")) private void fhclient$od(CallbackInfoReturnable<?> w) { Cheaty.buduje(true); }
	@Inject(method = "compile", at = @At("RETURN")) private void fhclient$do(CallbackInfoReturnable<?> w) { Cheaty.buduje(false); }
}
