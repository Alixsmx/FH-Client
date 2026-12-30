package app.fhclient;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Ekran ze wspólną obsługą myszy i klawiatury (Minecraft 1.21.9 - 1.21.11). */
abstract class Ekran extends Screen {
	Ekran() { super(Component.literal("FH Client")); }

	abstract void klik(double x, double y, int guzik);
	void ciagnij(double x, double y) { }
	void pusc() { }
	boolean klawisz(int kod) { return false; }
	boolean znak(int c) { return false; }

	@Override public boolean mouseClicked(MouseButtonEvent e, boolean podwojny) { klik(e.x(), e.y(), e.button()); return true; }
	@Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { ciagnij(e.x(), e.y()); return true; }
	@Override public boolean mouseReleased(MouseButtonEvent e) { pusc(); return true; }
	@Override public boolean keyPressed(KeyEvent e) { return klawisz(e.key()) || super.keyPressed(e); }
	@Override public boolean charTyped(CharacterEvent e) { return znak(e.codepoint()); }
	@Override public void renderBackground(GuiGraphics g, int x, int y, float d) { }
	@Override public boolean isPauseScreen() { return false; }

	static KeyMapping skrot(String nazwa, int kod) { return new KeyMapping(nazwa, kod, KeyMapping.Category.MISC); }
	static long uchwyt(Minecraft mc) { return mc.getWindow().handle(); }
	/** Okna, na których gracz tylko czeka: wczytywanie świata i łączenie. */
	static boolean czeka(Screen s) { return s instanceof net.minecraft.client.gui.screens.LevelLoadingScreen || s instanceof net.minecraft.client.gui.screens.ProgressScreen || s instanceof net.minecraft.client.gui.screens.GenericMessageScreen; }
}
