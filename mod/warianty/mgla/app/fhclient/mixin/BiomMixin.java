package app.fhclient.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Przy każdym ticku gra pyta ponad tysiąc losowych miejsc o biom, żeby puścić drobinki, na przykład popiół w Netherze. Dokładna granica biomu nie ma tu znaczenia, więc bierzemy ją bez wygładzania. */
@Mixin(ClientLevel.class)
abstract class BiomMixin {
	@WrapOperation(method = "doAnimateTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"), require = 0)
	private Holder<Biome> fhclient$szybciej(ClientLevel l, BlockPos p, Operation<Holder<Biome>> o) { return l.getNoiseBiome(p.getX() >> 2, p.getY() >> 2, p.getZ() >> 2); }
}
