package app.fhclient.mixin.sodium;

import app.fhclient.Szerzej;
import app.fhclient.Teren;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Widoczne kawałki świata szukane z zapasem i tylko wtedy, gdy trzeba. */
@Mixin(value = SodiumWorldRenderer.class, remap = false)
abstract class SwiatMixin {
	@Shadow private Matrix4f lastProjectionMatrix;

	@WrapOperation(method = "setupTerrain", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSectionManager;needsUpdate()Z", ordinal = 0))
	private boolean fhclient$pora(RenderSectionManager m, Operation<Boolean> o, @Local(argsOnly = true, ordinal = 1) boolean wszystko) { return o.call(m) && Teren.pora(lastProjectionMatrix, wszystko); }

	@ModifyArg(method = "setupTerrain", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSectionManager;update"), index = 1)
	private Viewport fhclient$szerzej(Viewport v) { return Szerzej.zrob(v); }

	@WrapWithCondition(method = "setupTerrain", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSectionManager;tickVisibleRenders()V"))
	private boolean fhclient$tekstury(RenderSectionManager m) { return Teren.tekstury(); }
}
