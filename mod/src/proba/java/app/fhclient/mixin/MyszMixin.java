package app.fhclient.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Tylko do nagrywania filmu: ruch kursora. */
@Mixin(MouseHandler.class)
public interface MyszMixin { @Accessor("xpos") void fhproba$x(double v); @Accessor("ypos") void fhproba$y(double v); }
