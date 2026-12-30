package app.fhclient.mixin.sodium;

import app.fhclient.Teren;
import net.caffeinemc.mods.sodium.client.gl.device.MultiDrawBatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gotowa lista rysowania pamięta swój największy kawałek, zamiast szukać go w każdej klatce. */
@Mixin(value = MultiDrawBatch.class, remap = false)
abstract class PaczkaMixin {
	@Shadow public int size; @Unique private int fhclient$najwiekszy, fhclient$przy = -1;
	@Inject(method = "clear", at = @At("HEAD")) private void fhclient$nowa(CallbackInfo ci) { fhclient$przy = -1; }
	@Inject(method = "getIndexBufferSize", at = @At("HEAD"), cancellable = true) private void fhclient$gotowe(CallbackInfoReturnable<Integer> w) { if (fhclient$przy == size && !Teren.shaderAktywny()) w.setReturnValue(fhclient$najwiekszy); }
	@Inject(method = "getIndexBufferSize", at = @At("RETURN")) private void fhclient$zapisz(CallbackInfoReturnable<Integer> w) { fhclient$najwiekszy = w.getReturnValueI(); fhclient$przy = size; }
}
