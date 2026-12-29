package app.fhclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;

/** Głowa skina zalogowanego gracza. */
final class Glowa {
	private static java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin> skin;
	static void rysuj(GuiGraphics g, Minecraft mc, int x, int y, int w) { if (skin == null) skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false); PlayerFaceRenderer.draw(g, skin.get(), x, y, w); }
}
