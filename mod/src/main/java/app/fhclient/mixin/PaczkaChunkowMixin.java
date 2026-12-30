package app.fhclient.mixin;

import app.fhclient.Kolejka;
import net.minecraft.client.multiplayer.ChunkBatchSizeCalculator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gra mówi serwerowi, ile chunków na tick zdąży rozpakować. Liczymy jej tylko prawdziwą pracę, bez przerw między klatkami, i prosimy o dwa razy więcej, bo rozłożone na klatki nie przycinają. */
@Mixin(ChunkBatchSizeCalculator.class)
abstract class PaczkaChunkowMixin {
	@Shadow private long chunkBatchStartTime; @Unique private long fhclient$praca, fhclient$zegar;
	@Inject(method = "onBatchStart", at = @At("TAIL")) private void fhclient$od(CallbackInfo ci) { fhclient$praca = Kolejka.praca(); fhclient$zegar = System.nanoTime(); }
	@Inject(method = "onBatchFinished", at = @At("HEAD")) private void fhclient$do(int ile, CallbackInfo ci) { long przerwy = System.nanoTime() - fhclient$zegar - (Kolejka.praca() - fhclient$praca); if (przerwy > 0) chunkBatchStartTime += przerwy; }
	@Inject(method = "getDesiredChunksPerTick", at = @At("RETURN"), cancellable = true) private void fhclient$wiecej(CallbackInfoReturnable<Float> w) { w.setReturnValue(w.getReturnValueF() * 2); }
}
