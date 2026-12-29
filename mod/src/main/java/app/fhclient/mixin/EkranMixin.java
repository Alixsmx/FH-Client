package app.fhclient.mixin;

import app.fhclient.Glowny;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Zamiast zwykłego ekranu tytułowego pokazuje ekran FH Client. */
@Mixin(Minecraft.class)
abstract class EkranMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen fhclient$tytul(Screen e) { return Glowny.zamiast(e); }
}
