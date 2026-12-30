package app.fhclient.mixin;

import app.fhclient.HudPamiec;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import java.util.List;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gotowe kształty HUD-u: zapamiętane po odświeżeniu i wysłane jeszcze raz w następnych klatkach. */
@Mixin(GuiRenderer.class)
abstract class KsztaltyMixin {
	@SuppressWarnings("rawtypes") @Shadow @Final private List draws;
	@Shadow private void draw(GpuBufferSlice mgla) { }

	@SuppressWarnings("unchecked") @Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void fhclient$powtorz(GpuBufferSlice mgla, CallbackInfo ci) { List<Object> l = HudPamiec.gotowe(); if (l == null) return; ci.cancel(); draws.addAll(l); try { draw(mgla); } finally { draws.clear(); } }
	@SuppressWarnings("unchecked") @Inject(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/List;clear()V", ordinal = 0))
	private void fhclient$zapisz(GpuBufferSlice mgla, CallbackInfo ci) { HudPamiec.zapisz(draws); }
}
