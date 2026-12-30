package app.fhclient.mixin;

import app.fhclient.Byty;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Limit postaci także w cieniach od shaderów: tam gra pyta o każdą postać osobno. */
@Mixin(EntityRenderDispatcher.class)
abstract class BytyMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private <E extends Entity> void fhclient$limit(E e, Frustum f, double x, double y, double z, CallbackInfoReturnable<Boolean> w) { if (Byty.cienie() && Byty.pomin(e)) w.setReturnValue(false); }
}
