package app.fhclient;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Gra rysuje słońce i księżyc w każdej klatce, nawet gdy są za plecami. Sprawdzamy, czy w ogóle trafiają w pole widzenia. */
public final class Niebo {
	private static final Vector3f V = new Vector3f();
	/** strona: 1 słońce, -1 księżyc. bok: połowa boku obrazka, 100 jednostek od gracza. */
	public static boolean pozaEkranem(Matrix4f m, int strona, float bok) {
		if (Punkty.fov < 5 || Teren.shader()) return false; Minecraft mc = Minecraft.getInstance(); V.set(0, strona, 0); m.transformDirection(V); RenderSystem.getModelViewMatrix().transformDirection(V); float d = V.length(); if (!(d > .01f)) return false;
		double a = mc.getWindow().getWidth() / (double) Math.max(1, mc.getWindow().getHeight()), pole = Math.atan(Math.tan(Math.toRadians(Math.min(170, Punkty.fov)) / 2) * Math.sqrt(1 + a * a)) + Math.atan(bok * 1.4143 / 100) + .1; return Math.acos(Math.max(-1, Math.min(1, -V.z / d))) > pole;
	}
}
