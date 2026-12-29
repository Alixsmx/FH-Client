package app.fhclient.mixin;

import app.fhclient.Nazwy;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Alix.FHclient zamienia na prawdziwy adres serwera, także na liście serwerów. */
@Mixin(ServerAddress.class)
abstract class AdresMixin {
	@Inject(method = "getHost", at = @At("RETURN"), cancellable = true)
	private void fhclient$nazwa(CallbackInfoReturnable<String> w) { String h = w.getReturnValue(), a = Nazwy.adres(h); if (!a.equals(h)) w.setReturnValue(a); }
}
