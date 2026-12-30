package app.fhclient.mixin;

import app.fhclient.HudPamiec;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Winieta i celownik mieszają się z obrazem świata, więc nie trafiają na zapamiętany HUD, tylko prosto na ekran. */
@Mixin(value = Gui.class, priority = 900)
abstract class GuiZywoMixin {
	@Inject(method = "renderCameraOverlays", at = @At("HEAD"), cancellable = true) private void fhclient$nakladki(CallbackInfo ci) { if (HudPamiec.zapis) { HudPamiec.nakladki = true; ci.cancel(); } }
	@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true) private void fhclient$celownik(CallbackInfo ci) { if (HudPamiec.zapis) { HudPamiec.celownik = true; ci.cancel(); } }
}
