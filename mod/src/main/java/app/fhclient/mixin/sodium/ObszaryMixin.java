package app.fhclient.mixin.sodium;

import app.fhclient.Teren;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.unimi.dsi.fastutil.objects.ReferenceCollection;
import it.unimi.dsi.fastutil.objects.ReferenceSets;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Puste obszary świata sprzątamy 100 razy na sekundę, a nie w każdej klatce. */
@Mixin(value = RenderRegionManager.class, remap = false)
abstract class ObszaryMixin {
	@ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/Long2ReferenceOpenHashMap;values()Lit/unimi/dsi/fastutil/objects/ReferenceCollection;"))
	private ReferenceCollection<?> fhclient$rzadziej(ReferenceCollection<?> l) { return Teren.sprzatanie() ? l : ReferenceSets.EMPTY_SET; }
}
