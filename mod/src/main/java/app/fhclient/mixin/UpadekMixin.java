package app.fhclient.mixin;

import app.fhclient.Cheaty;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bez obrażeń od upadku. */
@Mixin(ServerboundMovePlayerPacket.class)
abstract class UpadekMixin {
	@Shadow @Final @Mutable protected boolean onGround;
	@Inject(method = "<init>", at = @At("RETURN")) private void fhclient$ziemia(CallbackInfo ci) { if (Cheaty.stoi()) onGround = true; }
}
