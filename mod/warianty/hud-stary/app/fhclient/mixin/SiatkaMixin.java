package app.fhclient.mixin;

import app.fhclient.HudPamiec;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Każdy kształt HUD-u powstaje tutaj, więc tu widać, które pola ekranu zajmuje. */
@Mixin(BufferBuilder.class)
abstract class SiatkaMixin { @Inject(method = "build", at = @At("RETURN")) private void fhclient$pola(CallbackInfoReturnable<MeshData> w) { if (HudPamiec.zapis && w.getReturnValue() != null) HudPamiec.dolicz(w.getReturnValue()); } }
