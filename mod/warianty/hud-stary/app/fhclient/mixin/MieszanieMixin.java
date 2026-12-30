package app.fhclient.mixin;

import app.fhclient.HudPamiec;
import com.mojang.blaze3d.platform.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Na przezroczystym obrazie krycie musi się sumować, a gra domyślnie je nadpisuje. Zwykłe rysowanie zostaje bez zmian. */
@Mixin(value = GlStateManager.class, remap = false)
abstract class MieszanieMixin {
	@Shadow public static void _blendFuncSeparate(int a, int b, int c, int d) { }
	/** 771: 1 - krycie, 1: dodawanie. */
	@Inject(method = "_blendFuncSeparate", at = @At("HEAD"), cancellable = true) private static void fhclient$osobno(int a, int b, int c, int d, CallbackInfo ci) { if (!HudPamiec.zapis) return; int x = b == 771 ? 1 : 0, y = b == 771 ? 771 : 1; if (c != x || d != y) { ci.cancel(); _blendFuncSeparate(a, b, x, y); } }
	@Inject(method = "_blendFunc", at = @At("HEAD"), cancellable = true) private static void fhclient$razem(int a, int b, CallbackInfo ci) { if (HudPamiec.zapis) { ci.cancel(); _blendFuncSeparate(a, b, b == 771 ? 1 : 0, b == 771 ? 771 : 1); } }
}
