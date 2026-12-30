package app.fhclient.mixin.sodium;

import app.fhclient.Teren;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Iris wczytuje shader od nowa: od tej chwili do następnej klatki niczego nie pomijamy. */
@Mixin(targets = "net.irisshaders.iris.Iris", remap = false)
abstract class IrisMixin { @Inject(method = "reload", at = @At("HEAD")) private static void fhclient$odNowa(CallbackInfo ci) { Teren.shader(true); } }
