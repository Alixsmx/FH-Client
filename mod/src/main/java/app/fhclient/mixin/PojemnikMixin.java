package app.fhclient.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gdzie na ekranie jest ekwipunek i nad którym polem stoi mysz. */
@Mixin(AbstractContainerScreen.class)
public interface PojemnikMixin { @Accessor("leftPos") int fhclient$x(); @Accessor("topPos") int fhclient$y(); @Accessor("hoveredSlot") Slot fhclient$pole(); }
