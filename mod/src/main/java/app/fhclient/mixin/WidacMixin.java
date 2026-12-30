package app.fhclient.mixin;

import app.fhclient.Byty;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Każda postać pamięta, czy przed chwilą było ją widać. */
@Mixin(Entity.class)
abstract class WidacMixin implements Byty.Widac {
	@Unique private int fhclient$nr; @Unique private boolean fhclient$widac;
	@Unique private Component fhclient$nazwa; @Unique private int fhclient$kiedy;
	@Override public Component fhclient$nazwa(int tik) { return fhclient$kiedy == tik ? fhclient$nazwa : null; }
	@Override public void fhclient$nazwij(Component n, int tik) { fhclient$nazwa = n; fhclient$kiedy = tik; }
	@Override public int fhclient$nr() { return fhclient$nr; }
	@Override public boolean fhclient$widac() { return fhclient$widac; }
	@Override public void fhclient$ustaw(int nr, boolean w) { fhclient$nr = nr; fhclient$widac = w; }
}
