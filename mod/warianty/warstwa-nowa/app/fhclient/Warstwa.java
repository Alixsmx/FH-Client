package app.fhclient;

import app.fhclient.mixin.WarstwaMixin;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;

/** Wysyłanie HUD-u jedną paczką (Minecraft 1.21.6 - 1.21.11). Cały HUD to dla gry jeden element. */
final class Warstwa {
	/** Kopia, bo gra rysuje interfejs dopiero na końcu klatki. */
	private static final class Prostokaty implements GuiElementRenderState {
		private final float[] a; private final int[] k; private final int ile; private final ScreenRectangle obszar;
		Prostokaty(Plotno p, int w, int h) { a = p.xy; k = p.kolory; ile = p.ile; obszar = new ScreenRectangle(0, 0, w, h); }
		/** Do 1.21.8 gra podaje głębokość, później już nie, więc są obie postacie tej metody. */
		public void buildVertices(VertexConsumer c, float z) { for (int i = 0, j = 0; i < ile; i++, j += 4) { int q = k[i]; c.addVertex(a[j], a[j + 1], z).setColor(q); c.addVertex(a[j], a[j + 3], z).setColor(q); c.addVertex(a[j + 2], a[j + 3], z).setColor(q); c.addVertex(a[j + 2], a[j + 1], z).setColor(q); } }
		public void buildVertices(VertexConsumer c) { buildVertices(c, 0); }
		@Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
		@Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
		@Override public ScreenRectangle scissorArea() { return null; }
		@Override public ScreenRectangle bounds() { return obszar; }
	}
	static void prostokaty(GuiGraphics g, Plotno p) { ((WarstwaMixin) g).fhclient$stan().submitGuiElement(new Prostokaty(p, g.guiWidth(), g.guiHeight())); }
	static void razem(GuiGraphics g, Runnable r) { r.run(); }
}
