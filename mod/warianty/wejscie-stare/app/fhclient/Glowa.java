package app.fhclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;

/** Głowa skina zalogowanego gracza. */
final class Glowa {
	static com.mojang.authlib.minecraft.MinecraftSessionService sesja(Minecraft mc) { return mc.getMinecraftSessionService(); }
	static Obraz tekstura(Minecraft mc) { return new Obraz(mc.getSkinManager().getInsecureSkin(mc.getGameProfile()).texture()); }
	static boolean smukly(Minecraft mc) { return mc.getSkinManager().getInsecureSkin(mc.getGameProfile()).model().toString().equalsIgnoreCase("slim"); }
	static void rysuj(GuiGraphics g, Minecraft mc, int x, int y, int w) { PlayerFaceRenderer.draw(g, mc.getSkinManager().getInsecureSkin(mc.getGameProfile()), x, y, w); }
}
