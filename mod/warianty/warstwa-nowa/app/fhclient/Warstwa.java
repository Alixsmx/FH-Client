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
		private final float[] a; private final int[] k; private final int ile, ileR; private final float[] rogi; private final int[] kr; private final ScreenRectangle obszar;
		Prostokaty(Plotno p, int w, int h) { a = p.xy; k = p.kolory; ile = p.ile; ileR = p.ileR; rogi = p.rogi; kr = p.koloryR; obszar = new ScreenRectangle(0, 0, w, h); }
		/** Do 1.21.8 gra podaje głębokość, później już nie, więc są obie postacie tej metody. */
		public void buildVertices(VertexConsumer c, float z) { for (int i = 0, j = 0; i < ile; i++, j += 4) { int q = k[i]; c.addVertex(a[j], a[j + 1], z).setColor(q); c.addVertex(a[j], a[j + 3], z).setColor(q); c.addVertex(a[j + 2], a[j + 3], z).setColor(q); c.addVertex(a[j + 2], a[j + 1], z).setColor(q); } for (int i = 0; i < ileR * 4; i++) c.addVertex(rogi[i * 2], rogi[i * 2 + 1], z).setColor(kr[i / 4]); }
		public void buildVertices(VertexConsumer c) { buildVertices(c, 0); }
		@Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
		@Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
		@Override public ScreenRectangle scissorArea() { return null; }
		@Override public ScreenRectangle bounds() { return obszar; }
	}
	static void prostokaty(GuiGraphics g, Plotno p) { ((WarstwaMixin) g).fhclient$stan().submitGuiElement(new Prostokaty(p, g.guiWidth(), g.guiHeight())); }
	static void razem(GuiGraphics g, Runnable r) { r.run(); }
	private record Gotowe(org.joml.Matrix3x2f poza, net.minecraft.client.gui.render.state.GuiTextRenderState[] l) { }
	private static final java.lang.reflect.Constructor<?> NAPIS = java.util.Arrays.stream(net.minecraft.client.gui.render.state.GuiTextRenderState.class.getConstructors()).max(java.util.Comparator.comparingInt(java.lang.reflect.Constructor::getParameterCount)).orElseThrow();
	/** Układanie liter to najdroższa część HUD-u. Gra robi je co klatkę od nowa, a my trzymamy gotowe, dopóki treść i miejsce się nie zmienią. */
	static void napisy(GuiGraphics g, Plotno p, net.minecraft.client.Minecraft mc) {
		var stan = ((WarstwaMixin) g).fhclient$stan(); if (mc.getOverlay() != null || !(p.pamiec instanceof Gotowe) || !((Gotowe) p.pamiec).poza.equals(g.pose())) {
			var l = new net.minecraft.client.gui.render.state.GuiTextRenderState[p.napisy.size()]; int i = 0;
			try { for (Plotno.Napis n : p.napisy) { var m = new org.joml.Matrix3x2f(g.pose()).translate(n.x(), n.y()).scale(n.s(), n.s()); l[i++] = (net.minecraft.client.gui.render.state.GuiTextRenderState) (NAPIS.getParameterCount() == 9 ? NAPIS.newInstance(mc.font, n.t(), m, 0, 0, n.k(), 0, n.cien(), null) : NAPIS.newInstance(mc.font, n.t(), m, 0, 0, n.k(), 0, n.cien(), false, null)); } }
			catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } p.pamiec = new Gotowe(new org.joml.Matrix3x2f(g.pose()), l);
		}
		for (var n : ((Gotowe) p.pamiec).l) stan.submitText(n);
	}
}
