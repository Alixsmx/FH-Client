package app.fhclient;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Obrazek na ekranie (Minecraft 1.21.6 - 1.21.10): z plików moda albo rysowany przez nas piksel po pikselu. */
public final class Obraz {
	final ResourceLocation id; private DynamicTexture t;
	Obraz(ResourceLocation id) { this.id = id; }
	/** Plik z assets/fhclient/textures. */
	Obraz(String plik) { this(ResourceLocation.fromNamespaceAndPath("fhclient", "textures/" + plik + ".png")); }
	/** Pusty obrazek do malowania. */
	Obraz(String nazwa, int w, int h) {
		this(ResourceLocation.fromNamespaceAndPath("fhclient", nazwa)); NativeImage i = new NativeImage(w, h, true);
		try { for (var c : DynamicTexture.class.getConstructors()) { Class<?>[] p = c.getParameterTypes(); if (p.length == 1 && p[0] == NativeImage.class) t = (DynamicTexture) c.newInstance(i); else if (p.length == 2 && p[0] == Supplier.class && p[1] == NativeImage.class) t = (DynamicTexture) c.newInstance((Supplier<String>) () -> nazwa, i); } }
		catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
		Minecraft.getInstance().getTextureManager().register(id, t);
	}
	/** Kolor ARGB. Zmiany widać po wyslij(). */
	void piksel(int x, int y, int k) { t.getPixels().setPixel(x, y, k); }
	void wyslij() { t.upload(); }
	void usun() { Minecraft.getInstance().getTextureManager().release(id); }
	/** Rysuje w x, y wycinek w na h obrazka rozciągniętego do tw na th, zaczynając od u, v. k zabarwia. */
	void rysuj(GuiGraphics g, int x, int y, float u, float v, int w, int h, int tw, int th, int k) { g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, tw, th, k); }
	void rysuj(GuiGraphics g, int x, int y, int w, int h) { rysuj(g, x, y, 0, 0, w, h, w, h, -1); }
	/** Po wczytaniu zasobów menu układa się od nowa, tak jak w grze. */
	public static void odnow(Minecraft mc, net.minecraft.client.gui.screens.Screen s, int w, int h) { s.resize(mc, w, h); }
}
