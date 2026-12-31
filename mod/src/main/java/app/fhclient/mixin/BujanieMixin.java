package app.fhclient.mixin;

import app.fhclient.Cheaty;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Przy ESP i świecących rudach obraz się nie buja, bo inaczej ramki rozjeżdżałyby się z blokami. */
@Mixin(GameRenderer.class)
abstract class BujanieMixin {
	@Inject(method = {"bobView", "bobHurt"}, at = @At("HEAD"), cancellable = true, require = 0) private void fhclient$rowno(CallbackInfo ci) { if (Cheaty.rysuje()) ci.cancel(); }
}
