package app.fhclient.mixin;

import app.fhclient.Reka;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wielkość i miejsce przedmiotów trzymanych w ręce. */
@Mixin(ItemInHandRenderer.class)
abstract class RekaMixin {
	@Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER))
	private void fhclient$reka(CallbackInfo ci, @Local(argsOnly = true) PoseStack p, @Local(argsOnly = true) InteractionHand r, @Local(argsOnly = true) ItemStack s) { Reka.ustaw(p, r, s); }
}
