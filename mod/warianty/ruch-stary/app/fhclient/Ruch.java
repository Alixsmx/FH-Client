package app.fhclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/** Sterowanie postacią: przy wolnej kamerze stoi w miejscu, a klawisze ruszają kamerą. */
final class Ruch {
	private static final Input STOI = new Input();
	static void stoj(LocalPlayer p) { if (p.input != STOI) p.input = STOI; }
	static void zwykly(Minecraft mc, LocalPlayer p) { if (p.input == STOI) p.input = new KeyboardInput(mc.options); }
	static void naZiemi(LocalPlayer p) { p.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true)); }
}
