package app.fhclient.mixin;

import app.fhclient.Ustawienia;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Płonący gracz może schować ogień zasłaniający ekran. */
@Mixin(ScreenEffectRenderer.class)
abstract class OgienMixin { @Inject(method = "renderFire", at = @At("HEAD"), cancellable = true) private static void fhclient$ogien(CallbackInfo ci) { if (Ustawienia.u.bezOgnia) ci.cancel(); } }
