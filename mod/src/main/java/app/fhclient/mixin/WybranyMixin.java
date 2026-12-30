package app.fhclient.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blok i postać pod celownikiem: przed każdym tickiem gra szuka ich i tak na nowo, a między klatkami wystarczy 400 razy na sekundę. */
@Mixin(GameRenderer.class)
abstract class WybranyMixin {
	@Unique private long fhclient$szukano;
	@Inject(method = "pick(F)V", at = @At("HEAD"), cancellable = true) private void fhclient$rzadziej(float ulamek, CallbackInfo ci) { long t = System.nanoTime(); if (ulamek != 1 && t - fhclient$szukano < 2_500_000) ci.cancel(); else fhclient$szukano = t; }
}
