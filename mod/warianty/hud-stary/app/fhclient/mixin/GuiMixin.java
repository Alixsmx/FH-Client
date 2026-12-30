package app.fhclient.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Gui.class)
public interface GuiMixin { @Invoker("renderCameraOverlays") void fhclient$nakladki(GuiGraphics g, DeltaTracker d); @Invoker("renderCrosshair") void fhclient$celownik(GuiGraphics g, DeltaTracker d); }
