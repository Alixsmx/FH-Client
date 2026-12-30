package app.fhclient.mixin;

import app.fhclient.PamiecGl;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.opengl.GlCommandEncoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Świat, ręka i menu trafiają na ten sam obraz. Gra odpina go po każdym kroku i zaraz podpina znowu, a karta graficzna za każdym razem zaczyna od nowa. */
@Mixin(value = GlCommandEncoder.class, remap = false)
abstract class PrzebiegMixin {
	@WrapWithCondition(method = "finishRenderPass", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/opengl/GlStateManager;_glBindFramebuffer(II)V"), require = 0) private boolean fhclient$zostaw(int cel, int id) { return PamiecGl.wylaczona(); }
}
