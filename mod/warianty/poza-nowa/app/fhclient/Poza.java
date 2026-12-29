package app.fhclient;

import net.minecraft.client.gui.GuiGraphics;

/** Przesunięcie i skala rysowania (Minecraft 1.21.6 - 1.21.11). */
final class Poza {
	static void start(GuiGraphics g, float x, float y, float s) { g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(s, s); }
	static void koniec(GuiGraphics g) { g.pose().popMatrix(); }
}
