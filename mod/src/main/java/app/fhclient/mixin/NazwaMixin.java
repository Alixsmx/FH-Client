package app.fhclient.mixin;

import app.fhclient.Byty;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Nazwę nad głową gra składa od nowa w każdej klatce, razem z kolorem drużyny. Składamy ją raz na tick, więc gotowy napis też się nie marnuje. */
@Mixin(EntityRenderer.class)
abstract class NazwaMixin {
	@WrapOperation(method = {"render", "getNameTag"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getDisplayName()Lnet/minecraft/network/chat/Component;"), require = 0)
	private Component fhclient$nazwa(Entity e, Operation<Component> o) { Byty.Widac w = (Byty.Widac) e; Component n = w.fhclient$nazwa(Byty.tik()); if (n == null) w.fhclient$nazwij(n = app.fhclient.Ludzie.nadGlowa(e, o.call(e)), Byty.tik()); return n; }
}
