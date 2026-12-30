package app.fhclient.mixin;

import app.fhclient.PamiecGl;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexSorting;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** W tłumie gra w każdej klatce układa od najdalszej tysiące ścianek mieczy i bloków w rękach graczy. Kolejność widać tylko na szkle za szkłem, więc przy tak dużej liczbie ją pomijamy. */
@Mixin(MeshData.class)
abstract class SortowanieMixin {
	@Shadow @Final private MeshData.DrawState drawState;
	@Inject(method = "sortQuads", at = @At("HEAD"), cancellable = true) private void fhclient$tlum(ByteBufferBuilder b, VertexSorting s, CallbackInfoReturnable<MeshData.SortState> w) { if (drawState.vertexCount() > 6000 && drawState.format() == DefaultVertexFormat.NEW_ENTITY && !PamiecGl.wylaczona()) w.setReturnValue(null); }
}
