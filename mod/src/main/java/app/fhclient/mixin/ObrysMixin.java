package app.fhclient.mixin;

import app.fhclient.Obrys;
import app.fhclient.Teren;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gra co klatkę nakłada na cały ekran warstwę ze świecącymi obrysami, nawet pustą. Bez świecących postaci ją pomijamy. Shadery potrzebują jej do wersji 1.21.4: po niej karta graficzna wraca do zwykłych ustawień. */
@Mixin(LevelRenderer.class)
abstract class ObrysMixin { @Inject(method = "doEntityOutline", at = @At("HEAD"), cancellable = true) private void fhclient$pusty(CallbackInfo ci) { if (!Obrys.byl() && !Teren.shaderAktywny()) ci.cancel(); } }
