package app.fhclient.mixin;

import app.fhclient.Tlo;
import app.fhclient.Ustawienia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Krajobraz FH Client zamiast panoramy we wszystkich menu poza światem. */
@Mixin(Screen.class)
abstract class TloMixin {
	@Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
	private void fhclient$tlo(GuiGraphics g, float d, CallbackInfo ci) { if (Ustawienia.u.naszeMenu) { Tlo.rysuj(g, Minecraft.getInstance()); ci.cancel(); } }
}
