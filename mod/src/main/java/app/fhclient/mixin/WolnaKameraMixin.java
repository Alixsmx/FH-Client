package app.fhclient.mixin;

import app.fhclient.Cheaty;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wolna kamera: gra ustawia kamerę po swojemu, a my przenosimy ją tam, gdzie poleciał gracz. */
@Mixin(Camera.class)
abstract class WolnaKameraMixin {
	@Shadow protected abstract void setPosition(double x, double y, double z);
	@Shadow protected abstract void setRotation(float obrot, float pochylenie);
	@Inject(method = "setup", at = @At("TAIL")) private void fhclient$wolna(CallbackInfo ci) { if (!Cheaty.wolna) return; Cheaty.lecKamera(); setRotation(Cheaty.obrot, Cheaty.pochylenie); setPosition(Cheaty.kx, Cheaty.ky, Cheaty.kz); }
}
