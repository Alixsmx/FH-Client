package app.fhclient.mixin;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pod koniec klatki podpięty jest sam ekran, tak jak zawsze. Programy do nagrywania na to liczą. */
@Mixin(value = RenderSystem.class, remap = false)
abstract class KoniecKlatkiMixin { @Inject(method = "flipFrame", at = @At("HEAD")) private static void fhclient$ekran(CallbackInfo ci) { GlStateManager._glBindFramebuffer(36160, 0); } }
