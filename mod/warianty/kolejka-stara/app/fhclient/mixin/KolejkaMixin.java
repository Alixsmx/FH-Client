package app.fhclient.mixin;

import app.fhclient.Kolejka;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Rozpakowywanie chunków rozłożone na klatki. */
@Mixin(Minecraft.class)
abstract class KolejkaMixin {
	@WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;runAllTasks()V"))
	private void fhclient$poTrochu(Minecraft mc, Operation<Void> o) { if (Kolejka.zacznij(mc)) Kolejka.zadania(mc); else o.call(mc); }
}
