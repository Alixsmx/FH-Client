package app.fhclient.mixin;

import app.fhclient.Cheaty;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mysz przy wolnej kamerze obraca kamerą, a nie postacią. */
@Mixin(Entity.class)
abstract class WolnyObrotMixin {
	@Inject(method = "turn", at = @At("HEAD"), cancellable = true) private void fhclient$obrot(double x, double y, CallbackInfo ci) { if (Cheaty.wolna && (Object) this == Minecraft.getInstance().player) { Cheaty.obroc(x, y); ci.cancel(); } }
}
