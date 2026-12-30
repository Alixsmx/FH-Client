package app.fhclient.mixin;

import app.fhclient.Ustawienia;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Deszcz i śnieg można schować. Zmienia tylko obraz, pogoda na serwerze zostaje. */
@Mixin(Level.class)
abstract class DeszczMixin { @Inject(method = {"getRainLevel", "getThunderLevel"}, at = @At("HEAD"), cancellable = true) private void fhclient$deszcz(float d, CallbackInfoReturnable<Float> w) { if (Ustawienia.u.bezDeszczu && (Object) this instanceof ClientLevel) w.setReturnValue(0f); } }
