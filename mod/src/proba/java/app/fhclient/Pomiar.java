package app.fhclient;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Pomiar FPS: ta sama scena z różnymi ustawieniami, kilka razy na zmianę, żeby szum się wyrównał. Nie wchodzi do wydania. */
final class Pomiar {
	private record Wariant(String nazwa, Consumer<Minecraft> ustaw) { }
	private static final java.util.List<Wariant> PUSTO = java.util.List.of(new Wariant("bez HUD", mc -> hud(0)), new Wariant("HUD domyslny", mc -> hud(1)), new Wariant("HUD caly", mc -> hud(2)));
	private static java.util.List<Wariant> lista = PUSTO; private static String scena = "pusto";
	private static int t = -1, krok, nr; private static long od, klatki; private static final java.util.Map<String, java.util.List<Double>> W = new java.util.LinkedHashMap<>();
	static void start() { ClientTickEvents.END_CLIENT_TICK.register(Pomiar::tick); }
	static void klatka() { klatki++; }
	private static void hud(int ile) { for (Modul m : Moduly.WSZYSTKIE) { m.domyslnie(); if (ile != 1) m.u().wl = ile == 2; } }

	private static void tick(Minecraft mc) {
		if (krok == 0) { if ((mc.screen instanceof TitleScreen || mc.screen instanceof Glowny) && mc.getOverlay() == null && ++t > 20) { krok = 1; mc.createWorldOpenFlows().createFreshLevel("pomiar", MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, false, false), WorldPresets::createNormalWorldDimensions, null); } return; }
		if (krok == 1) { if (mc.player == null || mc.screen != null) return; krok = 2; t = 0; mc.options.framerateLimit().set(260); mc.options.enableVsync().set(false); }
		if (krok == 2) { mc.player.setXRot(5); mc.player.setYRot(40); if (++t < 700) return; krok = 3; t = 0; nr = 0; }
		if (krok != 3) return;
		int n = lista.size(), runda = nr / n;
		if (t == 0) lista.get(nr % n).ustaw.accept(mc);
		if (t == 10) { od = System.nanoTime(); klatki = 0; }
		if (t++ == 50) { W.computeIfAbsent(scena + ": " + lista.get(nr % n).nazwa, k -> new java.util.ArrayList<>()).add(klatki * 1e9 / (System.nanoTime() - od)); t = 0; nr++; }
		if (nr < n * 6) return;
		if (scena.equals("pusto")) { scena = "tlum"; lista = java.util.List.of(new Wariant("bez limitu", m -> { hud(1); Ustawienia.u.limitBytow = 0; }), new Wariant("limit 60", m -> { hud(1); Ustawienia.u.limitBytow = 60; }), new Wariant("limit 60 bez HUD", m -> { hud(0); Ustawienia.u.limitBytow = 60; })); nr = 0; t = -160; tlum(mc); return; }
		W.forEach((k, v) -> { v.sort(null); System.out.printf(java.util.Locale.ROOT, "FH-POMIAR %-24s mediana %.0f FPS (%.0f-%.0f)%n", k, (v.get(v.size() / 2) + v.get((v.size() - 1) / 2)) / 2, v.get(0), v.get(v.size() - 1)); }); System.out.println("FH-POMIAR-KONIEC"); krok = 4; mc.stop();
	}
	/** 150 stojących stworów przed graczem, jak zatłoczony spawn. */
	private static void tlum(Minecraft mc) {
		double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ(); var s = mc.getSingleplayerServer();
		s.execute(() -> { for (int i = 0; i < 150; i++) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), String.format(java.util.Locale.ROOT, "execute in minecraft:overworld run summon minecraft:%s %.1f %.1f %.1f {NoAI:1b,Silent:1b,PersistenceRequired:1b,NoGravity:1b,Invulnerable:1b}", i % 3 == 0 ? "villager" : i % 3 == 1 ? "husk" : "cow", x - 4 - i % 15 * 1.6, y + i / 75 * 2.2, z + 4 + i / 15 % 5 * 2.5)); });
	}
}
