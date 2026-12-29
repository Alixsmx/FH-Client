package app.fhclient;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Ile zostało do ponownego użycia przedmiotu, 0-1. */
final class Przerwa {
	static float ile(Player p, ItemStack s) { return s.isEmpty() ? 0 : p.getCooldowns().getCooldownPercent(s.getItem(), 0); }
}
