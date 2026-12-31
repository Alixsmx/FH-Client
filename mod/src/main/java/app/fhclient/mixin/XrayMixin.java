package app.fhclient.mixin;

import app.fhclient.Cheaty;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** X-ray: przy budowaniu obrazu świata niewybrane bloki udają puste. Poza rysowaniem, także dla świata gracza i serwera, nic się nie zmienia. */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class XrayMixin {
	private boolean fhclient$ukryty() { return Cheaty.xray && Cheaty.ukryty((BlockState) (Object) this); }
	@Inject(method = "getRenderShape", at = @At("HEAD"), cancellable = true) private void fhclient$ksztalt(CallbackInfoReturnable<RenderShape> w) { if (fhclient$ukryty()) w.setReturnValue(RenderShape.INVISIBLE); }
	@Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true) private void fhclient$plyn(CallbackInfoReturnable<FluidState> w) { if (fhclient$ukryty()) w.setReturnValue(Fluids.EMPTY.defaultFluidState()); }
	@Inject(method = {"canOcclude", "isSolidRender"}, at = @At("HEAD"), cancellable = true) private void fhclient$zaslania(CallbackInfoReturnable<Boolean> w) { if (fhclient$ukryty()) w.setReturnValue(false); }
	@Inject(method = "getFaceOcclusionShape", at = @At("HEAD"), cancellable = true) private void fhclient$sciana(CallbackInfoReturnable<VoxelShape> w) { if (fhclient$ukryty()) w.setReturnValue(Shapes.empty()); }
	/** Ruda zamknięta w skale nie ma światła. Bez tego byłaby czarna. */
	@Inject(method = "emissiveRendering", at = @At("HEAD"), cancellable = true) private void fhclient$swieci(CallbackInfoReturnable<Boolean> w) { if (Cheaty.xray && Cheaty.buduje()) w.setReturnValue(true); }
	@Inject(method = "getShadeBrightness", at = @At("HEAD"), cancellable = true) private void fhclient$cien(CallbackInfoReturnable<Float> w) { if (Cheaty.xray && Cheaty.buduje()) w.setReturnValue(1f); }
}
