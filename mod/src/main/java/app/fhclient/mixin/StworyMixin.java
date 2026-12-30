package app.fhclient.mixin;

import app.fhclient.Byty;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Gra co klatkę sprawdza każdą postać w okolicy. Te za daleko odpadają raz na tick, a o resztę pytamy znowu dopiero, gdy kamera się ruszy albo minie chwila. */
@Mixin(LevelRenderer.class)
abstract class StworyMixin {
	@ModifyExpressionValue(method = {"renderLevel", "collectVisibleEntities", "extractVisibleEntities"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;entitiesForRendering()Ljava/lang/Iterable;"))
	private Iterable<Entity> fhclient$blisko(Iterable<Entity> l) { return Byty.blisko(l); }
	@WrapOperation(method = {"renderLevel", "collectVisibleEntities", "extractVisibleEntities"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z"))
	private boolean fhclient$widac(EntityRenderDispatcher d, Entity e, Frustum f, double x, double y, double z, Operation<Boolean> o) { Byty.Widac w = (Byty.Widac) e; int nr = Byty.nr(); if (w.fhclient$nr() == nr) return w.fhclient$widac(); boolean q = o.call(d, e, f, x, y, z); w.fhclient$ustaw(nr, q); return q; }
}
