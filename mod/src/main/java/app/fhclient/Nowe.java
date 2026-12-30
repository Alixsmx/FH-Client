package app.fhclient;

import app.fhclient.mixin.PojemnikMixin;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Nowe przedmioty w ekwipunku, przedmioty zaznaczone przez gracza i dziennik tego, co podniósł. */
final class Nowe {
	private record Wpis(String t, long kiedy) { }
	private static Map<Item, Integer> bylo; private static final Set<Item> NOWE = new HashSet<>(); private static final Deque<Wpis> LOG = new ArrayDeque<>(); private static Object gracz; private static boolean widziane, wcisniety, zyje = true;
	static KeyMapping klawisz; static int totemy; static String smierc = "";

	static String id(Item i) { return String.valueOf(BuiltInRegistries.ITEM.getKey(i)); }
	static void tick(Minecraft mc) {
		if (mc.player == null) { bylo = null; NOWE.clear(); LOG.clear(); totemy = 0; smierc = ""; zyje = true; return; }
		if (zyje && !mc.player.isAlive()) { zyje = false; smierc = mc.player.getBlockX() + "  " + mc.player.getBlockY() + "  " + mc.player.getBlockZ(); if (Ustawienia.u.punktSmierci) Punkty.smierc(mc); } else if (mc.player.isAlive()) zyje = true;
		if (gracz != mc.player) { gracz = mc.player; bylo = null; } if (mc.player.tickCount % 4 != 0) return;
		Map<Item, Integer> t = new HashMap<>(); Inventory e = mc.player.getInventory(); for (int i = 0; i < e.getContainerSize(); i++) { ItemStack s = e.getItem(i); if (!s.isEmpty()) t.merge(s.getItem(), s.getCount(), Integer::sum); }
		boolean okno = mc.screen instanceof AbstractContainerScreen; if (bylo != null) {
			if (!okno) for (Map.Entry<Item, Integer> p : t.entrySet()) { int d = p.getValue() - bylo.getOrDefault(p.getKey(), 0); if (d > 0) { LOG.addFirst(new Wpis("+" + d + "\t" + new ItemStack(p.getKey()).getHoverName().getString(), System.currentTimeMillis())); if (LOG.size() > 6) LOG.removeLast(); if (!bylo.containsKey(p.getKey())) NOWE.add(p.getKey()); } }
			if (bylo.getOrDefault(Items.TOTEM_OF_UNDYING, 0) > t.getOrDefault(Items.TOTEM_OF_UNDYING, 0) && !okno && mc.player.hasEffect(MobEffects.FIRE_RESISTANCE) && mc.player.hasEffect(MobEffects.ABSORPTION)) totemy++;
		}
		bylo = t; NOWE.retainAll(t.keySet()); if (okno) widziane = true; else if (widziane) { widziane = false; NOWE.clear(); }
	}
	static List<String> dziennik() { long n = System.currentTimeMillis(); List<String> l = new ArrayList<>(); for (Wpis w : LOG) if (n - w.kiedy < 6000) l.add(w.t); return l; }

	/** Na wierzchu ekwipunku i skrzyń: pulsująca ramka na nowych rzeczach, stała na zaznaczonych. */
	static void rysuj(GuiGraphics g, Minecraft mc, AbstractContainerScreen<?> e) {
		PojemnikMixin p = (PojemnikMixin) e; Ustawienia u = Ustawienia.u; Slot nad = p.fhclient$pole();
		int kod = KeyBindingHelper.getBoundKeyOf(klawisz).getValue(); boolean w = kod > 32 && GLFW.glfwGetKey(Ekran.uchwyt(mc), kod) == GLFW.GLFW_PRESS;
		if (w && !wcisniety && nad != null && nad.hasItem() && !(e instanceof CreativeModeInventoryScreen) && !(e.getFocused() instanceof EditBox b && b.isFocused())) { String s = id(nad.getItem().getItem()); if (!u.zaznaczone.remove(s)) u.zaznaczone.add(s); Ustawienia.zapisz(); } wcisniety = w;
		if (nad != null && nad.hasItem()) NOWE.remove(nad.getItem().getItem()); if (!u.noweRzeczy && u.zaznaczone.isEmpty()) return;
		int puls = 150 + (int) (Math.sin(Zegar.ms() / 220.0) * 100), k = Ustawienia.akcent() & 0xFFFFFF;
		for (Slot s : e.getMenu().slots) {
			if (!s.hasItem() || !s.isActive()) continue; Item i = s.getItem().getItem(); boolean z = !u.zaznaczone.isEmpty() && u.zaznaczone.contains(id(i)), n = u.noweRzeczy && s.container instanceof Inventory && NOWE.contains(i); if (!z && !n) continue;
			int x = p.fhclient$x() + s.x, y = p.fhclient$y() + s.y, c = z ? 0xFF000000 | Ustawienia.KOLORY[2] : puls << 24 | k; g.fill(x - 1, y - 1, x + 17, y, c); g.fill(x - 1, y + 16, x + 17, y + 17, c); g.fill(x - 1, y, x, y + 16, c); g.fill(x + 16, y, x + 17, y + 16, c); if (n && !z) { g.fill(x + 12, y, x + 16, y + 4, 0xFF000000); g.fill(x + 13, y + 1, x + 15, y + 3, 0xFFFFFFFF); }
		}
	}
}
