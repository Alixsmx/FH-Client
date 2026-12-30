package app.fhclient.mixin;

import app.fhclient.PamiecGl;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.ShaderInstance;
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
@Mixin(ShaderInstance.class)
abstract class ShaderMixin {
	@Shadow private static ShaderInstance lastAppliedShader; @Shadow private static int lastProgramId; @Shadow @Final private Map<String, Object> samplerMap; @Shadow @Final private List<String> samplerNames;
	@Unique private int[] fhclient$nr;
	@Inject(method = "clear", at = @At("HEAD"), cancellable = true) private void fhclient$zostaw(CallbackInfo ci) { if (PamiecGl.wylaczona()) return; lastProgramId = -1; lastAppliedShader = null; ci.cancel(); }
	/** Zamiast wpisywać 12 tekstur bierzemy tylko te, których ten shader używa. */
	@ModifyConstant(method = "setDefaultUniforms", constant = @Constant(intValue = 12), require = 0) private int fhclient$tylkoUzywane(int ile) {
		if (PamiecGl.wylaczona()) return ile; int n = samplerNames.size(); if (fhclient$nr == null || fhclient$nr.length != n) { fhclient$nr = new int[n]; for (int i = 0; i < n; i++) fhclient$nr[i] = samplerNames.get(i).matches("Sampler\\d{1,2}") ? Integer.parseInt(samplerNames.get(i).substring(7)) : -1; }
		for (int i = 0; i < n; i++) { int k = fhclient$nr[i]; if (k < 0 || k >= ile) continue; int id = RenderSystem.getShaderTexture(k); String s = samplerNames.get(i); if (!(samplerMap.get(s) instanceof Integer q) || q != id) samplerMap.put(s, id); } return 0;
	}
}
