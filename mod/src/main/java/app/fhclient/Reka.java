package app.fhclient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/** Przedmiot w ręce: mniejszy, większy, przesunięty albo obrócony. Skalujemy wokół miejsca, w którym gra go trzyma. */
public final class Reka {
	public static void ustaw(PoseStack p, InteractionHand r, ItemStack s) {
		Ustawienia u = Ustawienia.u; Minecraft mc = Minecraft.getInstance(); if (mc.player == null) return; boolean glowna = r == InteractionHand.MAIN_HAND; float k = (glowna ? u.rekaWielkosc : u.rekaDruga) / 100f; if (s.isEmpty() && !u.rekaPusta) return;
		if (k == 1 && u.rekaX == 0 && u.rekaY == 0 && u.rekaZ == 0 && u.rekaObrot == 0) return; float b = glowna == (mc.player.getMainArm() == HumanoidArm.RIGHT) ? 1 : -1, x = b * .56f, y = -.52f, z = -.72f;
		p.translate(x + b * u.rekaX / 100f, y + u.rekaY / 100f, z - u.rekaZ / 100f); if (u.rekaObrot != 0) p.mulPose(Axis.ZP.rotationDegrees(-b * u.rekaObrot)); p.scale(k, k, k); p.translate(-x, -y, -z);
	}
}
