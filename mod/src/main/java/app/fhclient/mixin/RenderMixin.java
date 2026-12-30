package app.fhclient.mixin;

import app.fhclient.FHClient;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Początek każdej klatki: tu liczymy FPS i kliknięcia, bo HUD nie odświeża się już w każdej klatce. */
@Mixin(GameRenderer.class)
abstract class RenderMixin { @Inject(method = "render", at = @At("HEAD")) private void fhclient$klatka(CallbackInfo ci) { FHClient.klatka(); } }
