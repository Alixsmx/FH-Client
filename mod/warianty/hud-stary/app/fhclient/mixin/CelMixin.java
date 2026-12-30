package app.fhclient.mixin;

import app.fhclient.HudGl;
import app.fhclient.HudPamiec;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Na czas rysowania HUD-u głównym obrazem jest nasz. */
@Mixin(Minecraft.class)
abstract class CelMixin { @Inject(method = "getMainRenderTarget", at = @At("HEAD"), cancellable = true) private void fhclient$cel(CallbackInfoReturnable<RenderTarget> w) { if (HudPamiec.zapis) w.setReturnValue(HudGl.cel()); } }
