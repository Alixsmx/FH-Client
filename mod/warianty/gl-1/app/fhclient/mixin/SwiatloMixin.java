package app.fhclient.mixin;

import app.fhclient.PamiecGl;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Obrazek światła ma już wygładzanie, więc nie trzeba go podpinać tylko po to, żeby włączyć je jeszcze raz. */
@Mixin(LightTexture.class)
abstract class SwiatloMixin {
	@Shadow @Final private DynamicTexture lightTexture; @Shadow @Final private ResourceLocation lightTextureLocation;
	@Inject(method = "turnOnLightLayer", at = @At("HEAD"), cancellable = true) private void fhclient$gotowe(CallbackInfo ci) { int id = lightTexture.getId(); if (PamiecGl.ma(id, 10241, 9729) && PamiecGl.ma(id, 10240, 9729)) { RenderSystem.setShaderTexture(2, lightTextureLocation); ci.cancel(); } }
}
