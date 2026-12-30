package app.fhclient.mixin;

import app.fhclient.Kolejka;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.network.PacketProcessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Pętla pakietów kończy się wcześniej, gdy klatka ma dość. Serwer w grze jednoosobowej ma własny wątek i jego to nie dotyczy. */
@Mixin(PacketProcessor.class)
abstract class PakietyMixin {
	@ModifyExpressionValue(method = "processQueuedPackets", at = @At(value = "INVOKE", target = "Ljava/util/Queue;isEmpty()Z"))
	private boolean fhclient$dosc(boolean pusta) { return pusta || Kolejka.naszWatek() && Kolejka.dosc(); }
}
