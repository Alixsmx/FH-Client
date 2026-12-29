package app.fhclient.mixin;

import app.fhclient.FHClient;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Do options.txt trafia zwykła jasność, bo wartości powyżej 100% gra by nie zapisała. */
@Mixin(Options.class)
abstract class ZapisOpcjiMixin {
	@Inject(method = "save", at = @At("HEAD")) private void fhclient$przed(CallbackInfo ci) { FHClient.jasnosc((Options) (Object) this, false); }
	@Inject(method = "save", at = @At("RETURN")) private void fhclient$po(CallbackInfo ci) { FHClient.jasnosc((Options) (Object) this, true); }
}
