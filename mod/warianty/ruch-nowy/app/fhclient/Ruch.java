package app.fhclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;

/** Sterowanie postacią: przy wolnej kamerze stoi w miejscu, a klawisze ruszają kamerą. */
final class Ruch {
	private static final ClientInput STOI = new ClientInput();
	static void stoj(LocalPlayer p) { if (p.input != STOI) p.input = STOI; }
	static void zwykly(Minecraft mc, LocalPlayer p) { if (p.input == STOI) p.input = new KeyboardInput(mc.options); }
}
