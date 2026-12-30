package app.fhclient.mixin;

import app.fhclient.Ustawienia;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Godzina przed każdą wiadomością na czacie. */
@Mixin(ChatComponent.class)
abstract class CzatMixin {
	@ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("HEAD"), argsOnly = true)
	private Component fhclient$godzina(Component c) { return Ustawienia.u.godzinaCzatu ? Component.empty().append(Component.literal(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) + " ").withStyle(ChatFormatting.DARK_GRAY)).append(c) : c; }
}
