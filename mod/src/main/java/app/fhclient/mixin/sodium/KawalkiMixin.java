package app.fhclient.mixin.sodium;

import app.fhclient.Teren;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Usunięty kawałek świata i blok zmieniony przez gracza nie czekają na następne szukanie. */
@Mixin(value = RenderSectionManager.class, remap = false)
abstract class KawalkiMixin {
	@Unique private long fhclient$od;
	@Inject(method = "update", at = @At("HEAD")) private void fhclient$start(CallbackInfo ci) { fhclient$od = System.nanoTime(); }
	@Inject(method = "update", at = @At("RETURN")) private void fhclient$koniec(CallbackInfo ci) { Teren.koszt(System.nanoTime() - fhclient$od); }
	@Inject(method = "onSectionRemoved", at = @At("HEAD")) private void fhclient$usuniety(CallbackInfo ci) { Teren.zaraz(); }
	@Inject(method = "scheduleRebuild", at = @At("HEAD")) private void fhclient$zmieniony(int x, int y, int z, boolean gracz, CallbackInfo ci) { if (gracz) Teren.zaraz(); }
}
