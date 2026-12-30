package app.fhclient.mixin;

import app.fhclient.PamiecGl;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.List;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.ShaderProgramConfig;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Po każdym rysowaniu gra odpina shader i tekstury, a przed następnym podpina te same. Zostawiamy je podpięte. */
@Mixin(CompiledShaderProgram.class)
abstract class ShaderMixin {
	@Shadow @Final private Object2IntMap<String> samplerTextures; @Shadow @Final private List<ShaderProgramConfig.Sampler> samplers; @Unique private int[] fhclient$nr;
	@Inject(method = "clear", at = @At("HEAD"), cancellable = true) private void fhclient$zostaw(CallbackInfo ci) { if (!PamiecGl.wylaczona()) ci.cancel(); }
	/** Zamiast wpisywać 12 tekstur bierzemy tylko te, których ten shader używa. */
	@ModifyConstant(method = "setDefaultUniforms", constant = @Constant(intValue = 12), require = 0) private int fhclient$tylkoUzywane(int ile) {
		if (PamiecGl.wylaczona()) return ile; int n = samplers.size(); if (fhclient$nr == null || fhclient$nr.length != n) { fhclient$nr = new int[n]; for (int i = 0; i < n; i++) { String s = samplers.get(i).name(); fhclient$nr[i] = s.matches("Sampler\\d{1,2}") ? Integer.parseInt(s.substring(7)) : -1; } }
		for (int i = 0; i < n; i++) { int k = fhclient$nr[i]; if (k >= 0 && k < ile) samplerTextures.put(samplers.get(i).name(), RenderSystem.getShaderTexture(k)); } return 0;
	}
}
