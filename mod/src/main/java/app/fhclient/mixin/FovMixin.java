package app.fhclient.mixin;

import app.fhclient.Punkty;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zapamiętuje pole widzenia, żeby punkty trafiały dokładnie w swoje miejsce. */
@Mixin(GameRenderer.class)
abstract class FovMixin { @Inject(method = "getFov", at = @At("RETURN")) private void fhclient$fov(Camera c, float d, boolean uzyj, CallbackInfoReturnable<Number> w) { if (uzyj) Punkty.fov = w.getReturnValue().doubleValue(); } }
