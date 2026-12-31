package app.fhclient;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

/** Wysyłanie HUD-u jedną paczką (Minecraft 1.21 - 1.21.1). */
final class Warstwa {
	static void prostokaty(GuiGraphics g, Plotno p) {
		VertexConsumer c = g.bufferSource().getBuffer(RenderType.gui()); Matrix4f m = g.pose().last().pose(); float[] a = p.xy;
		for (int i = 0, j = 0; i < p.ile; i++, j += 4) { int k = p.kolory[i]; c.addVertex(m, a[j], a[j + 1], 0).setColor(k); c.addVertex(m, a[j], a[j + 3], 0).setColor(k); c.addVertex(m, a[j + 2], a[j + 3], 0).setColor(k); c.addVertex(m, a[j + 2], a[j + 1], 0).setColor(k); }
		for (int i = 0; i < p.ileR * 4; i++) c.addVertex(m, p.rogi[i * 2], p.rogi[i * 2 + 1], 0).setColor(p.koloryR[i / 4]);
		g.flush();
	}
	/** Bez tego ta wersja gry wysyła każdy napis osobno. */
	@SuppressWarnings("deprecation") static void razem(GuiGraphics g, Runnable r) { g.drawManaged(r); }
	static void napisy(GuiGraphics g, Plotno p, net.minecraft.client.Minecraft mc) { razem(g, () -> { for (Plotno.Napis n : p.napisy) { Poza.start(g, n.x(), n.y(), n.s()); g.drawString(mc.font, n.t(), 0, 0, n.k(), n.cien()); Poza.koniec(g); } }); }
}
