package app.fhclient.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Obrys bloku pod celownikiem gra liczyła od nowa w każdej klatce. Kształt się nie zmienia, więc jego krawędzie liczymy raz. */
@Mixin(VoxelShape.class)
abstract class KrawedzieMixin {
	@Unique private double[] fhclient$krawedzie; @Unique private boolean fhclient$licze, fhclient$drugi;
	@Shadow public abstract void forAllEdges(Shapes.DoubleLineConsumer c);
	@Inject(method = "forAllEdges", at = @At("HEAD"), cancellable = true) private void fhclient$gotowe(Shapes.DoubleLineConsumer c, CallbackInfo ci) {
		if (fhclient$licze || !RenderSystem.isOnRenderThread()) return; double[] k = fhclient$krawedzie;
		if (k == null) { /* Część kształtów powstaje na jedną klatkę, więc zapamiętujemy dopiero te, o które gra pyta drugi raz. */ if (!fhclient$drugi) { fhclient$drugi = true; return; } it.unimi.dsi.fastutil.doubles.DoubleArrayList l = new it.unimi.dsi.fastutil.doubles.DoubleArrayList(); fhclient$licze = true; try { forAllEdges((a, b, d, e, f, g) -> { l.add(a); l.add(b); l.add(d); l.add(e); l.add(f); l.add(g); }); } finally { fhclient$licze = false; } fhclient$krawedzie = k = l.toDoubleArray(); }
		for (int i = 0; i < k.length; i += 6) c.consume(k[i], k[i + 1], k[i + 2], k[i + 3], k[i + 4], k[i + 5]); ci.cancel();
	}
}
