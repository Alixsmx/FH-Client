package app.fhclient.mixin;

import app.fhclient.Byty;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Gra co klatkę sprawdza każdą postać w okolicy. Te za daleko odpadają raz na tick, więc w klatce zostają tylko możliwe do zobaczenia. */
@Mixin(LevelRenderer.class)
abstract class StworyMixin {
	@ModifyExpressionValue(method = {"renderLevel", "collectVisibleEntities", "extractVisibleEntities"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;entitiesForRendering()Ljava/lang/Iterable;"))
	private Iterable<Entity> fhclient$blisko(Iterable<Entity> l) { return Byty.blisko(l); }
}
