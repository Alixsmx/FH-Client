package app.fhclient.mixin;

import app.fhclient.Niebo;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Słońca i księżyca za plecami nie rysujemy. */
@Mixin(SkyRenderer.class)
abstract class NieboMixin {
	@Inject(method = "renderSun", at = @At("HEAD"), cancellable = true, require = 0) private void fhclient$slonce(CallbackInfo ci, @Local(argsOnly = true) PoseStack p) { if (Niebo.pozaEkranem(p.last().pose(), 1, 30)) ci.cancel(); }
	@Inject(method = "renderMoon", at = @At("HEAD"), cancellable = true, require = 0) private void fhclient$ksiezyc(CallbackInfo ci, @Local(argsOnly = true) PoseStack p) { /* Od 1.21.11 księżyc ma własny obrót i jest po tej samej stronie co słońce, więc sprawdzamy obie. */ if (Niebo.pozaEkranem(p.last().pose(), -1, 20) && Niebo.pozaEkranem(p.last().pose(), 1, 20)) ci.cancel(); }
}
