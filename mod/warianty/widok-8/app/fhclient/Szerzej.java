package app.fhclient;

import app.fhclient.mixin.sodium.WidokMixin;
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.render.viewport.frustum.Frustum;
import org.joml.Vector3d;

/** To samo pole widzenia, szersze o kilka stopni z każdej strony. Kawałek świata tuż za krawędzią ekranu jest już gotowy, gdy gracz się obróci. */
public record Szerzej(Frustum f, float kat) implements Frustum {
	public static Viewport zrob(Viewport v) { if (Teren.shader()) return v; CameraTransform t = v.getTransform(); Teren.szeroko(); return new Viewport(new Szerzej(((WidokMixin) (Object) v).fhclient$pole(), Teren.zapas), new Vector3d(t.x, t.y, t.z)); }
	private float zapas(float x, float y, float z) { return (float) Math.sqrt(x * x + y * y + z * z) * kat + Teren.KROK; }
	@Override public boolean testAab(float a, float b, float c, float d, float e, float g) { float m = zapas((a + d) / 2, (b + e) / 2, (c + g) / 2); return f.testAab(a - m, b - m, c - m, d + m, e + m, g + m); }
	@Override public int intersectAab(float a, float b, float c, float d, float e, float g) { float m = zapas((a + d) / 2, (b + e) / 2, (c + g) / 2); return f.intersectAab(a - m, b - m, c - m, d + m, e + m, g + m); }
	@Override public boolean testSection(float x, float y, float z) { return f.testSectionExpanded(x, y, z, zapas(x, y, z)); }
	@Override public boolean testSectionExpanded(float x, float y, float z, float w) { return f.testSectionExpanded(x, y, z, w + zapas(x, y, z)); }
}
