package app.fhclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;

/** Głowa skina zalogowanego gracza. */
final class Glowa {
	static com.mojang.authlib.minecraft.MinecraftSessionService sesja(Minecraft mc) { return mc.services().sessionService(); }
	private static java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin> skin;
	private static net.minecraft.world.entity.player.PlayerSkin skin(Minecraft mc) { if (skin == null) skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false); return skin.get(); }
	static Obraz tekstura(Minecraft mc) { return new Obraz(skin(mc).body().texturePath()); }
	static boolean smukly(Minecraft mc) { return skin(mc).model().toString().equalsIgnoreCase("slim"); }
	static void rysuj(GuiGraphics g, Minecraft mc, int x, int y, int w) { PlayerFaceRenderer.draw(g, skin(mc), x, y, w); }
}
