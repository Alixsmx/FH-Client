package app.fhclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;

/** Głowa skina zalogowanego gracza. */
public final class Glowa {
	static java.util.UUID id(net.minecraft.client.multiplayer.PlayerInfo p) { return p.getProfile().getId(); }
	static com.mojang.authlib.minecraft.MinecraftSessionService sesja(Minecraft mc) { return mc.getMinecraftSessionService(); }
	private static net.minecraft.client.resources.PlayerSkin skin(Minecraft mc) { return podmien(mc.getSkinManager().getInsecureSkin(mc.getGameProfile())); }
	private static net.minecraft.client.resources.PlayerSkin stary, nowy; private static Pliki.Rys na;
	/** Skin zmieniony w grze widać na sobie od razu, bez wychodzenia z serwera. */
	public static net.minecraft.client.resources.PlayerSkin podmien(net.minecraft.client.resources.PlayerSkin s) { Pliki.Rys o = Skiny.zalozony; if (o == null) return s; if (s != stary || na != o) { stary = s; na = o; nowy = new net.minecraft.client.resources.PlayerSkin(o.o.id, null, s.capeTexture(), s.elytraTexture(), Skiny.smukly ? net.minecraft.client.resources.PlayerSkin.Model.SLIM : net.minecraft.client.resources.PlayerSkin.Model.WIDE, s.secure()); } return nowy; }
	static Obraz tekstura(Minecraft mc) { return new Obraz(skin(mc).texture()); }
	static boolean smukly(Minecraft mc) { return skin(mc).model().toString().equalsIgnoreCase("slim"); }
	static void rysuj(GuiGraphics g, Minecraft mc, int x, int y, int w) { PlayerFaceRenderer.draw(g, skin(mc), x, y, w); }
}
