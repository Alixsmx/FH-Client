package app.fhclient.mixin;

import app.fhclient.Cheaty;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Przy wolnej kamerze postać niczego nie bije, nie kopie i nie używa. */
@Mixin(Minecraft.class)
abstract class WolneKlikiMixin {
	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true) private void fhclient$sylwetka(net.minecraft.world.entity.Entity e, CallbackInfoReturnable<Boolean> w) { if (Cheaty.rysuje() && Cheaty.sylwetka(e) >= 0) w.setReturnValue(true); }
	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true) private void fhclient$cios(CallbackInfoReturnable<Boolean> w) { if (Cheaty.wolna) w.setReturnValue(false); }
	@Inject(method = {"continueAttack", "startUseItem"}, at = @At("HEAD"), cancellable = true) private void fhclient$uzycie(CallbackInfo ci) { if (Cheaty.wolna) ci.cancel(); }
}
