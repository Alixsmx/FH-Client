package app.fhclient.mixin;

import app.fhclient.Glowny;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Znaczek FH przy nicku na liście graczy (Tab). */
@Mixin(PlayerTabOverlay.class)
abstract class ListaGraczyMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void fhclient$znaczek(PlayerInfo p, CallbackInfoReturnable<Component> w) { Component z = Glowny.zeZnaczkiem(p, w.getReturnValue()); if (z != null) w.setReturnValue(z); }
}
