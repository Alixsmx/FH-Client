package app.fhclient.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tylko do testów: mówi, że klatka jest gotowa. */
@Mixin(GameRenderer.class)
abstract class KlatkaMixin {
	@Inject(method = "render", at = @At("RETURN")) private void fhproba$klatka(CallbackInfo ci) { app.fhclient.Klatka.gotowa(); }
}
