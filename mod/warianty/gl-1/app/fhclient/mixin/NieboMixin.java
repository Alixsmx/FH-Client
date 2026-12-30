package app.fhclient.mixin;

import app.fhclient.Niebo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Słońca i księżyca za plecami nie rysujemy. */
@Mixin(LevelRenderer.class)
abstract class NieboMixin {
	@WrapOperation(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V", ordinal = 1), require = 0) private void fhclient$slonce(MeshData m, Operation<Void> o, @Local PoseStack p) { if (Niebo.pozaEkranem(p.last().pose(), 1, 30)) m.close(); else o.call(m); }
	@WrapOperation(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V", ordinal = 2), require = 0) private void fhclient$ksiezyc(MeshData m, Operation<Void> o, @Local PoseStack p) { if (Niebo.pozaEkranem(p.last().pose(), -1, 20)) m.close(); else o.call(m); }
}
