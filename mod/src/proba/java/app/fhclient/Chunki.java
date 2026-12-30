package app.fhclient;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

/** Tylko do testów: przenosi gracza w nowe miejsce i mierzy, jak długo wczytuje się świat i jak bardzo przycina przy tym obraz. */
final class Chunki {
	private static int[] czasy = new int[1 << 20]; private static int n, bezZmian, cx, cz; private static long od, ost; private static boolean trwa; private static String nazwa;
	static void klatka() { if (!trwa) return; long t = System.nanoTime(); if (ost != 0 && n < czasy.length) czasy[n++] = (int) Math.min(Integer.MAX_VALUE, t - ost); ost = t; }
	static void start(Minecraft mc, String nz, int x, int z) { nazwa = nz; n = bezZmian = 0; ost = 0; cx = x; cz = z; MinecraftServer s = mc.getSingleplayerServer(); s.execute(() -> { for (String p : new String[]{"gamemode spectator @a", "tp @a " + x + " 130 " + z + " 20 25"}) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "execute in minecraft:overworld run " + p); }); od = System.nanoTime(); trwa = true; }
	/** Co tick: koniec, gdy wszystkie chunki dookoła są w grze, a wszystko widoczne jest narysowane. */
	static boolean trwa(Minecraft mc) {
		if (!trwa) return false; int px = mc.player.getBlockX() >> 4, pz = mc.player.getBlockZ() >> 4, c = 0; long t = System.nanoTime(); boolean tu = Math.abs(mc.player.getBlockX() - cx) < 32 && Math.abs(mc.player.getBlockZ() - cz) < 32; for (int i = -10; i <= 10; i++) for (int j = -10; j <= 10; j++) if (mc.level.getChunkSource().hasChunk(px + i, pz + j)) c++;
		bezZmian = tu && c == 441 && mc.levelRenderer.hasRenderedAllSections() ? bezZmian + 1 : 0; if (bezZmian < 5 && t - od < 90_000_000_000L) return true;
		trwa = false; int[] k = Arrays.copyOf(czasy, n); Arrays.sort(k); long s = 0; for (int x : k) s += x; int m = Math.max(1, n / 100), dlugie = 0; long g = 0; for (int i = n - m; i < n; i++) g += k[i]; for (int x : k) if (x > 16_700_000) dlugie++;
		System.out.printf(java.util.Locale.ROOT, "FH-CHUNKI %s chunki=%d czas=%.1fs klatki=%d fps=%.0f najgorszy1%%=%.0f najdluzsza=%.1fms ponad16ms=%d%n", nazwa, c, (t - od) / 1e9, n, n * 1e9 / Math.max(1, s), m * 1e9 / Math.max(1, g), k[Math.max(0, n - 1)] / 1e6, dlugie); return false;
	}
}
