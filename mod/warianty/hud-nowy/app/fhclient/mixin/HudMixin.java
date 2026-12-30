package app.fhclient.mixin;

import app.fhclient.HudPamiec;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Składanie HUD-u tylko w tych klatkach, w których ma się odświeżyć. */
@Mixin(value = GameRenderer.class, priority = 1500)
abstract class HudMixin {
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V"))
	private void fhclient$hud(Gui gui, GuiGraphics g, DeltaTracker d, Operation<Void> o) { if (!HudPamiec.powtorz()) o.call(gui, g, d); }
}
