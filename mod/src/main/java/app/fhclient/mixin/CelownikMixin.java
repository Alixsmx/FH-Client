package app.fhclient.mixin;

import app.fhclient.Ustawienia;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chowa zwykły celownik, gdy włączony jest własny. */
@Mixin(Gui.class)
abstract class CelownikMixin {
	@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
	private void fhclient$celownik(GuiGraphics g, DeltaTracker d, CallbackInfo ci) {
		if (Ustawienia.u.celownik > 0) ci.cancel();
	}
}
