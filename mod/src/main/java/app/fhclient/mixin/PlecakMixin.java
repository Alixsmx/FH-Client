package app.fhclient.mixin;

import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Numer wybranego pola na pasku. */
@Mixin(Inventory.class)
public interface PlecakMixin {
	@Accessor("selected") int fhclient$pole();
}
