package app.fhclient.mixin.sodium;

import app.fhclient.Teren;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.gl.device.CommandList;
import net.caffeinemc.mods.sodium.client.render.chunk.DefaultChunkRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kawałki świata rysują się jeden po drugim. Odpinamy dopiero ostatni, a nie każdy po kolei. */
@Mixin(value = DefaultChunkRenderer.class, remap = false)
abstract class PetlaMixin {
	@Inject(method = "render", at = @At("HEAD")) private void fhclient$start(CallbackInfo ci) { Teren.petla = !Teren.shaderAktywny(); }
	@Inject(method = "render", at = @At("RETURN")) private void fhclient$koniec(CallbackInfo ci, @Local(argsOnly = true) CommandList l) { if (Teren.petla) { Teren.petla = false; l.unbindVertexArray(); } }
}
