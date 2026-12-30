package app.fhclient.mixin;

import app.fhclient.PamiecGl;
import com.mojang.blaze3d.platform.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Powtórzone ustawienia tekstur i shaderów nie idą na kartę graficzną drugi raz. */
@Mixin(value = GlStateManager.class, remap = false)
abstract class GlMixin {
	@Shadow private static int activeTexture;
	@Inject(method = "_bindTexture", at = @At("HEAD")) private static void fhclient$zwiazana(int id, CallbackInfo ci) { PamiecGl.zwiazana(activeTexture, id); }
	@Inject(method = "_texParameter(III)V", at = @At("HEAD"), cancellable = true) private static void fhclient$ustawienie(int cel, int co, int ile, CallbackInfo ci) { if (PamiecGl.tekstura(activeTexture, cel, co, ile)) ci.cancel(); }
	@Inject(method = "_deleteTexture", at = @At("HEAD")) private static void fhclient$usunieta(int id, CallbackInfo ci) { PamiecGl.usunieta(id); }
	@Inject(method = "_deleteTextures", at = @At("HEAD")) private static void fhclient$usuniete(int[] id, CallbackInfo ci) { for (int i : id) PamiecGl.usunieta(i); }
	/** Numer skasowanej tekstury może wrócić jako nowa, więc nowa zawsze zaczyna od zera. */
	@Inject(method = "_genTexture", at = @At("RETURN")) private static void fhclient$nowaTekstura(CallbackInfoReturnable<Integer> w) { PamiecGl.usunieta(w.getReturnValueI()); }
	@Inject(method = "_genTextures", at = @At("RETURN")) private static void fhclient$noweTekstury(int[] id, CallbackInfo ci) { for (int i : id) PamiecGl.usunieta(i); }
	@Inject(method = "_glUseProgram", at = @At("HEAD")) private static void fhclient$program(int id, CallbackInfo ci) { PamiecGl.program(id); }
	@Inject(method = "glLinkProgram", at = @At("HEAD")) private static void fhclient$nowy(int id, CallbackInfo ci) { PamiecGl.nowyProgram(id); }
	@Inject(method = "_glUniform1i", at = @At("HEAD"), cancellable = true) private static void fhclient$liczba(int gdzie, int ile, CallbackInfo ci) { if (PamiecGl.liczba(gdzie, ile)) ci.cancel(); }
}
