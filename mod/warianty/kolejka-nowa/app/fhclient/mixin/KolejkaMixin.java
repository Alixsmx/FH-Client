package app.fhclient.mixin;

import app.fhclient.Kolejka;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketProcessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Rozpakowywanie chunków rozłożone na klatki. Od 1.21.9 pakiety mają własną kolejkę. */
@Mixin(Minecraft.class)
abstract class KolejkaMixin {
	@WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketProcessor;processQueuedPackets()V"))
	private void fhclient$poTrochu(PacketProcessor p, Operation<Void> o) { boolean my = Kolejka.zacznij((Minecraft) (Object) this); o.call(p); if (my) Kolejka.skoncz(Kolejka.dosc()); }
}
