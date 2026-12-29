package app.fhclient.mixin;

import app.fhclient.Nazwy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Przed wejściem na serwer z nazwą FH Client sprawdza jego mody. */
@Mixin(ConnectScreen.class)
abstract class LaczenieMixin {
	@Inject(method = "startConnecting", at = @At("HEAD"), cancellable = true)
	private static void fhclient$mody(Screen wroc, Minecraft mc, ServerAddress a, ServerData d, boolean szybko, TransferState t, CallbackInfo ci) { if (Nazwy.przejmij(wroc, mc, d)) ci.cancel(); }
}
