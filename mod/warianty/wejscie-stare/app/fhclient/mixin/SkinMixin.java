package app.fhclient.mixin;

import app.fhclient.Glowa;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Własna postać od razu nosi skin zmieniony w grze. */
@Mixin(PlayerInfo.class)
abstract class SkinMixin {
	@Shadow public abstract GameProfile getProfile();
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void fhclient$skin(CallbackInfoReturnable<PlayerSkin> w) { Minecraft mc = Minecraft.getInstance(); if (mc.player != null && getProfile().getId().equals(mc.player.getUUID())) { PlayerSkin s = w.getReturnValue(), n = Glowa.podmien(s); if (n != s) w.setReturnValue(n); } }
}
