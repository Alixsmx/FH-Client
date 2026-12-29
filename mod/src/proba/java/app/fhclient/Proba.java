package app.fhclient;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Test: tworzy świat, przechodzi przez menu i czeka na zrzuty. Nie wchodzi do wydania. */
final class Proba {
	private static int t = -1, krok;
	static void start() { ClientTickEvents.END_CLIENT_TICK.register(Proba::tick); }
	private static void zrzut(String n) { System.out.println("FH-ZRZUT " + n); Minecraft mc = Minecraft.getInstance(); net.minecraft.client.Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), c -> { }); }

	private static void tick(Minecraft mc) {
		if (t < 0) { if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) { t = 0; krok = 0; } return; }
		t++;
		if (krok == 0 && t == 20) zrzut("0-start");
		if (krok == 0 && t == 80) { krok = 1; mc.createWorldOpenFlows().createFreshLevel("proba" + System.currentTimeMillis(), MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, false, false), WorldPresets::createNormalWorldDimensions, null); return; }
		if (krok == 1) { if (mc.player == null || mc.screen != null) return; krok = 2; t = 0; Moduly.WSZYSTKIE.forEach(m -> m.u().wl = true); Ustawienia.u.celownik = 1; Staty.combo = 5; Staty.zasieg = 2.87; }
		if (krok != 2) return;
		if (t == 20) mc.getSingleplayerServer().execute(() -> { var p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0); p.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD)); p.getInventory().setItem(1, new ItemStack(Items.TOTEM_OF_UNDYING)); p.getInventory().setItem(2, new ItemStack(Items.ENDER_PEARL, 16)); });
		Staty.combo = 5; Staty.ostatnie = System.currentTimeMillis();
		if (t == 160) zrzut("1-hud");
		if (t == 240) mc.setScreen(new Menu(null));
		if (t == 280) zrzut("2-menu");
		if (t == 340) mc.screen.mouseScrolled(0, 0, 0, -20);
		if (t == 360) { Menu m = (Menu) mc.screen; int x = (m.width - Math.min(430, m.width - 16)) / 2, y = (m.height - Math.min(238, m.height - 16)) / 2; m.klik(x + 20, y + 36 + 2 * 22 + 5, 0); }
		if (t == 380) zrzut("3-celownik");
		if (t == 400) { Menu m = (Menu) mc.screen; int x = (m.width - Math.min(430, m.width - 16)) / 2, y = (m.height - Math.min(238, m.height - 16)) / 2; m.klik(x + 20, y + 36 + 4 * 22 + 5, 0); }
		if (t == 420) zrzut("3-wydajnosc");
		if (t == 440) mc.setScreen(new EdytorHud(new Menu(null)));
		if (t == 460) zrzut("4-edytor");
		if (t == 520) mc.setScreen(new PauseScreen(true));
		if (t == 540) zrzut("5-pauza");
		if (t == 600) { System.out.println("FH-PROBA-OK"); mc.stop(); }
	}
}
