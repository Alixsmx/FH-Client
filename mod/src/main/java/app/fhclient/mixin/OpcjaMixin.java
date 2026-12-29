package app.fhclient.mixin;

import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Pozwala ustawić jasność powyżej 100%. */
@Mixin(OptionInstance.class)
public interface OpcjaMixin {
	@Accessor("value") void fhclient$ustaw(Object v);
}
