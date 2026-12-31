package app.fhclient.mixin.sodium;

import app.fhclient.Cheaty;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** To samo co XrayKawalekMixin, ale dla Sodium. */
@Mixin(value = ChunkBuilderMeshingTask.class, remap = false)
abstract class XrayBudowaMixin {
	@Inject(method = "execute", at = @At("HEAD")) private void fhclient$od(CallbackInfoReturnable<?> w) { Cheaty.buduje(true); }
	@Inject(method = "execute", at = @At("RETURN")) private void fhclient$do(CallbackInfoReturnable<?> w) { Cheaty.buduje(false); }
}
