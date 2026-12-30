package app.fhclient.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Położenie kamery: metody mają różne nazwy w różnych wersjach gry, pola są te same. */
@Mixin(Camera.class)
public interface KameraMixin { @Accessor("position") Vec3 fhclient$miejsce(); @Accessor("yRot") float fhclient$obrot(); @Accessor("xRot") float fhclient$pochylenie(); }
