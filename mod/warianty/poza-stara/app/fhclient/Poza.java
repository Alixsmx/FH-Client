package app.fhclient;

import net.minecraft.client.gui.GuiGraphics;

/** Przesunięcie i skala rysowania (Minecraft 1.21 - 1.21.5). */
final class Poza {
	static void start(GuiGraphics g, float x, float y, float s) { g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(s, s, 1); }
	static void koniec(GuiGraphics g) { g.pose().popPose(); }
}
