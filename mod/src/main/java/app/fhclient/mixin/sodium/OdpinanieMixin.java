package app.fhclient.mixin.sodium;

import app.fhclient.Teren;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.caffeinemc.mods.sodium.client.gl.device.CommandList;
import net.caffeinemc.mods.sodium.client.gl.tessellation.GlTessellation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.device.GLRenderDevice$ImmediateDrawCommandList", remap = false)
abstract class OdpinanieMixin { @WrapWithCondition(method = "endTessellating", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/gl/tessellation/GlTessellation;unbind(Lnet/caffeinemc/mods/sodium/client/gl/device/CommandList;)V")) private boolean fhclient$zostaw(GlTessellation t, CommandList l) { return !Teren.petla; } }
