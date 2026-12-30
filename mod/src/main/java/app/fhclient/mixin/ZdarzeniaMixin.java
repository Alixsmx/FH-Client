package app.fhclient.mixin;

import app.fhclient.PamiecGl;
import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gra pyta system o myszkę i klawiaturę dwa razy na klatkę. Przy 1000 FPS to 2000 pytań na sekundę, a myszka odpowiada najwyżej co milisekundę. */
@Mixin(value = RenderSystem.class, remap = false)
abstract class ZdarzeniaMixin {
	@Inject(method = "pollEvents", at = @At("HEAD"), cancellable = true) private static void fhclient$rzadziej(CallbackInfo ci) { if (PamiecGl.zaWczesnie()) ci.cancel(); }
}
