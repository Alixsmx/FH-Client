package app.fhclient.mixin;

import app.fhclient.Cheaty;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Kolor sylwetki widocznej przez ściany. */
@Mixin(Entity.class)
abstract class SylwetkaMixin {
	@Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true) private void fhclient$kolor(CallbackInfoReturnable<Integer> w) { if (!Cheaty.rysuje()) return; int k = Cheaty.sylwetka((Entity) (Object) this); if (k >= 0) w.setReturnValue(k); }
}
