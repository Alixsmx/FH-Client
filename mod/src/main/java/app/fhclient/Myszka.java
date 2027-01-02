package app.fhclient;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Kursor ma być widoczny zawsze, gdy jest otwarte menu albo gracz wyszedł z okna gry. Gra potrafi go wtedy zostawić schowanego, także nad innymi oknami. */
final class Myszka {
	private Myszka() { }
	private static int zle;
	static void tick(Minecraft mc) {
		boolean menu = mc.screen != null, aktywne = mc.isWindowActive(); if (!menu && aktywne) { zle = 0; return; }
		if (!aktywne && mc.mouseHandler.isMouseGrabbed()) { mc.mouseHandler.releaseMouse(); return; }
		// Dwa ticki zapasu, bo przy otwieraniu menu gra sama zaraz pokaże kursor.
		if (GLFW.glfwGetInputMode(Ekran.uchwyt(mc), GLFW.GLFW_CURSOR) == GLFW.GLFW_CURSOR_NORMAL) zle = 0; else if (++zle > 2) { zle = 0; GLFW.glfwSetInputMode(Ekran.uchwyt(mc), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL); }
	}
}
