package app.fhclient;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Ekran ze wspólną obsługą myszy i klawiatury (Minecraft 1.21 - 1.21.8). */
abstract class Ekran extends Screen {
	Ekran() { super(Component.literal("FH Client")); }

	abstract void klik(double x, double y, int guzik);
	void ciagnij(double x, double y) { }
	void pusc() { }
	boolean klawisz(int kod) { return false; }
	boolean znak(int c) { return false; }

	@Override public boolean mouseClicked(double x, double y, int guzik) { klik(x, y, guzik); return true; }
	@Override public boolean mouseDragged(double x, double y, int guzik, double dx, double dy) { ciagnij(x, y); return true; }
	@Override public boolean mouseReleased(double x, double y, int guzik) { pusc(); return true; }
	@Override public boolean keyPressed(int kod, int skan, int mod) { return klawisz(kod) || super.keyPressed(kod, skan, mod); }
	@Override public boolean charTyped(char c, int mod) { return znak(c); }
	@Override public void renderBackground(GuiGraphics g, int x, int y, float d) { }
	@Override public boolean isPauseScreen() { return false; }

	static KeyMapping skrot(String nazwa, int kod) { return new KeyMapping(nazwa, kod, KeyMapping.CATEGORY_MISC); }
	static long uchwyt(Minecraft mc) { return mc.getWindow().getWindow(); }
	/** Okna, na których gracz tylko czeka: wczytywanie świata i łączenie. */
	static boolean czeka(Screen s) { return s instanceof net.minecraft.client.gui.screens.LevelLoadingScreen || s instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen || s instanceof net.minecraft.client.gui.screens.ProgressScreen || s instanceof net.minecraft.client.gui.screens.GenericMessageScreen; }
}
