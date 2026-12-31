package app.fhclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;

/** Głowa skina zalogowanego gracza. */
public final class Glowa {
	static java.util.UUID id(net.minecraft.client.multiplayer.PlayerInfo p) { return p.getProfile().id(); }
	static com.mojang.authlib.minecraft.MinecraftSessionService sesja(Minecraft mc) { return mc.services().sessionService(); }
	private static java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin> skin;
	private static net.minecraft.world.entity.player.PlayerSkin skin(Minecraft mc) { if (skin == null) skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false); return podmien(skin.get()); }
	private static net.minecraft.world.entity.player.PlayerSkin stary, nowy; private static Pliki.Rys na;
	/** Skin zmieniony w grze widać na sobie od razu, bez wychodzenia z serwera. */
	public static net.minecraft.world.entity.player.PlayerSkin podmien(net.minecraft.world.entity.player.PlayerSkin s) { Pliki.Rys o = Skiny.zalozony; if (o == null) return s; if (s != stary || na != o) { stary = s; na = o; nowy = new net.minecraft.world.entity.player.PlayerSkin(new net.minecraft.core.ClientAsset.ResourceTexture(o.o.id, o.o.id), s.cape(), s.elytra(), Skiny.smukly ? net.minecraft.world.entity.player.PlayerModelType.SLIM : net.minecraft.world.entity.player.PlayerModelType.WIDE, s.secure()); } return nowy; }
	static Obraz tekstura(Minecraft mc) { return new Obraz(skin(mc).body().texturePath()); }
	static boolean smukly(Minecraft mc) { return skin(mc).model().toString().equalsIgnoreCase("slim"); }
	static void rysuj(GuiGraphics g, Minecraft mc, int x, int y, int w) { PlayerFaceRenderer.draw(g, skin(mc), x, y, w); }
}
