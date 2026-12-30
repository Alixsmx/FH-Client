package app.fhclient.mixin;

import app.fhclient.Obrys;
import net.minecraft.client.renderer.OutlineBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Każdy świecący obrys zaczyna się od wybrania koloru. */
@Mixin(OutlineBufferSource.class)
abstract class ObrysKolorMixin { @Inject(method = "setColor", at = @At("HEAD")) private void fhclient$jest(CallbackInfo ci) { Obrys.jest(); } }
