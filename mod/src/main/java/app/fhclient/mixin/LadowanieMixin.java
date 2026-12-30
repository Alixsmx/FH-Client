package app.fhclient.mixin;

import app.fhclient.Kurtyna;
import app.fhclient.Ustawienia;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Animacja FH Client zamiast ekranu ładowania gry. Kolejność kroków jest taka sama jak w grze. */
@Mixin(LoadingOverlay.class)
abstract class LadowanieMixin {
	@Shadow @Final private Minecraft minecraft;
	@Shadow @Final private ReloadInstance reload;
	@Shadow @Final private Consumer<Optional<Throwable>> onFinish;
	@Shadow private long fadeOutStart;
	@Shadow private long fadeInStart;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void fhclient$rysuj(GuiGraphics g, int mx, int my, float d, CallbackInfo ci) {
		if (!Ustawienia.u.animacja) return;
		ci.cancel(); if (fadeInStart < 0) fadeInStart = 0;
		// Nowsze wersje gry kończą ładowanie same w tick(), starsze robią to właśnie tutaj.
		if (fadeOutStart < 0 && reload.isDone()) {
			try { reload.checkExceptions(); onFinish.accept(Optional.empty()); } catch (Throwable t) { onFinish.accept(Optional.of(t)); }
			fadeOutStart = System.nanoTime() / 1_000_000;
			if (minecraft.screen != null) app.fhclient.Obraz.odnow(minecraft, minecraft.screen, g.guiWidth(), g.guiHeight());
		}
		if (Kurtyna.laduje(g, minecraft, reload.getActualProgress(), fadeOutStart >= 0)) { minecraft.setOverlay(null); Kurtyna.odslon(); }
	}
}
