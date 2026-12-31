package app.fhclient;

import app.fhclient.mixin.MyszMixin;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Nagranie przejścia przez klienta. Animacje idą równo po 33 ms na klatkę, więc film jest płynny także na maszynie bez karty graficznej. */
final class Film {
	static final boolean WL = System.getProperty("fhclient.sceny", "").startsWith("film"); private static final boolean TEST = System.getProperty("fhclient.sceny", "").equals("film-test");
	/** Jeden krok filmu. nagrywa: czy klatki trafiają do filmu. Zwraca true, gdy koniec. */
	private record Krok(String rozdzial, boolean nagrywa, BooleanSupplier f) { }
	private static final List<Krok> PLAN = new ArrayList<>(); private static int nr, n, zapisane; private static double kx = 1200, ky = 800, x0, y0; private static boolean gotowe, stoj, wsrodku; private static final StringBuilder OPIS = new StringBuilder();
	private static final ExecutorService ZAPIS = Executors.newFixedThreadPool(4); private static final Semaphore MIEJSCE = new Semaphore(8); private static final Path DOM = Path.of("film");
	private static Minecraft mc() { return Minecraft.getInstance(); }

	static void start() { try { Files.createDirectories(DOM); } catch (Exception e) { throw new IllegalStateException(e); } Zegar.stale = 1000; plan(); }

	private static void czekaj(String r, int klatek) { PLAN.add(new Krok(r, true, () -> ++n >= klatek)); }
	private static void zrob(Runnable r) { PLAN.add(new Krok("", false, () -> { r.run(); return true; })); }
	private static void az(BooleanSupplier b, int maks) { PLAN.add(new Krok("", false, () -> b.getAsBoolean() || ++n > maks)); }
	/** Kursor jedzie płynnie w miejsce podane w jednostkach Rys. */
	private static void jedz(java.util.function.Supplier<int[]> g, int klatek) { PLAN.add(new Krok("", true, () -> { if (n == 0) { x0 = kx; y0 = ky; } int[] p = g.get(); if (p == null) { System.out.println("FH-FILM-BRAK krok " + nr); return true; } int s = Rys.piksele(mc()); float t = Zegar.plynnie(++n / (float) klatek); kx = x0 + (p[0] * s - x0) * t; ky = y0 + (p[1] * s - y0) * t; return n >= klatek; })); }
	private static void klik() { PLAN.add(new Krok("", true, () -> { if (n++ == 2 && mc().screen instanceof Ekran e) { double g = mc().getWindow().getGuiScale(); e.klik(kx / g, ky / g, 0); e.pusc(); } return n > 5; })); }
	private static void klik(String nazwa, int klatek) { jedz(() -> Okno.GDZIE.get(nazwa), klatek); klik(); }
	private static void punkt(int x, int y, int klatek) { jedz(() -> new int[]{x, y}, klatek); }
	private static void pisz(String s) { PLAN.add(new Krok("", true, () -> { if (n % 4 == 0 && n / 4 < s.length() && mc().screen instanceof Ekran e) e.znak(s.charAt(n / 4)); return ++n > s.length() * 4 + 6; })); }
	private static void przewin(int ile, int klatek) { PLAN.add(new Krok("", true, () -> { if (n % 8 == 0 && mc().screen != null) mc().screen.mouseScrolled(kx / 3, ky / 3, 0, ile); return ++n >= klatek; })); }
	private static void komendy(String... k) { zrob(() -> { MinecraftServer s = mc().getSingleplayerServer(); s.execute(() -> { for (String x : k) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "execute as @p at @s run " + x); }); }); }

	/** Przeciąganie: wciska, jedzie do celu i puszcza. */
	private static void ciagnij(java.util.function.Supplier<int[]> g, int klatek) { PLAN.add(new Krok("", true, () -> { Minecraft mc = mc(); double gs = mc.getWindow().getGuiScale(); if (!(mc.screen instanceof Ekran e)) return true; if (n == 0) { x0 = kx; y0 = ky; e.klik(kx / gs, ky / gs, 0); } int[] p = g.get(); int s = Rys.piksele(mc); float t = Zegar.plynnie(++n / (float) klatek); kx = x0 + (p[0] * s - x0) * t; ky = y0 + (p[1] * s - y0) * t; e.ciagnij(kx / gs, ky / gs); if (n >= klatek) { e.pusc(); return true; } return false; })); }
	private static int[] element(String id, float ux, float uy) { Minecraft mc = mc(); Modul m = Moduly.po(id); double q = mc.getWindow().getGuiScale() / Rys.piksele(mc); return new int[]{(int) ((m.px(mc.getWindow().getGuiScaledWidth()) + m.w * m.skala() * ux) * q), (int) ((m.py(mc.getWindow().getGuiScaledHeight()) + m.h * m.skala() * uy) * q)}; }
	private static void ekran(String r, java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> e, int klatek) { zrob(() -> mc().setScreen(e.get())); czekaj(r, klatek); }
	private static void cisza(int klatek) { az(() -> false, klatek); }
	private static void zakladka(int i) { punkt(180, 118 + i * 32, 11); klik(); }

	private static void plan() {
		Minecraft mc = mc(); if (TEST) { az(() -> mc.screen instanceof Glowny && mc.getOverlay() == null && !Kurtyna.trwa(), 9000); czekaj("menu2", 30); test(mc); return; }
		if (System.getProperty("fhclient.sceny", "").equals("film-cheaty")) { cheaty(mc); return; }
		PLAN.add(new Krok("start", true, () -> (mc.screen instanceof Glowny) && mc.getOverlay() == null && !Kurtyna.trwa()));
		czekaj("menu", 50); for (String s : new String[]{"Mody i dodatki", "Shadery", "Układ HUD-u", "Celownik", "Test FPS", "Ranking FPS"}) { jedz(() -> Okno.GDZIE.get(s), 9); czekaj("", 7); } jedz(() -> Okno.GDZIE.get("Discord"), 24); czekaj("", 26); jedz(() -> new int[]{mc.getWindow().getWidth() / Rys.piksele(mc) - 90, 36}, 26); klik(); czekaj("profil", 64); klik("Zamknij (Esc)", 20); czekaj("", 10);
		klik("Mody i dodatki", 20); az(() -> Modrinth.MAM.size() > 3, 200); cisza(60); czekaj("mody", 40); klik("Jedzenie", 18); cisza(60); czekaj("", 30); klik("Wszystkie", 14); cisza(60); czekaj("", 14); klik("v2", 16); klik("v3", 10); klik("v5", 10); czekaj("", 24); przewin(-2, 30); przewin(2, 24); klik("#1", 16); cisza(60); czekaj("mod-w-grze", 60); przewin(-2, 40); czekaj("", 14); klik("Zamknij (Esc)", 20); czekaj("", 8); klik("Zamknij (Esc)", 14);
		klik("Shadery", 20); czekaj("shadery", 24); klik("Pobierz z Modrintha", 18); cisza(60); czekaj("", 24); klik("v0", 16); klik("v1", 12); klik("v2", 12); czekaj("", 10); klik("Pobierz", 20); czekaj("", 24); az(() -> { try (var l = Files.list(Path.of("shaderpacks"))) { return l.filter(p -> p.toString().endsWith(".zip")).count() >= 3; } catch (Exception e) { return false; } }, 400); czekaj("", 40); zrob(() -> mc.setScreen(new Glowny())); cisza(10);
		zrob(() -> { mc.createWorldOpenFlows().createFreshLevel("Survival", MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, true, false), WorldPresets::createNormalWorldDimensions, null); }); czekaj("ladowanie-swiata", 60);
		az(() -> mc.player != null && mc.screen == null, 3000); zrob(() -> { mc.options.renderDistance().set(8); for (String s : new String[]{"mapa", "punkt", "zbroja"}) Moduly.po(s).u().wl = true; });
		komendy("gamemode creative @s", "time set 1500", "weather clear 1000000", "difficulty peaceful", "gamerule announceAdvancements false", "spreadplayers 214 524 0 1 false @s"); cisza(260); komendy("gamemode survival @s", "tp @s ~ ~ ~ 150 6", "item replace entity @s armor.head with diamond_helmet", "item replace entity @s armor.chest with diamond_chestplate", "item replace entity @s armor.legs with diamond_leggings", "item replace entity @s armor.feet with diamond_boots", "item replace entity @s weapon.mainhand with diamond_sword", "item replace entity @s weapon.offhand with shield");
		zrob(() -> { String[] nz = {"Baza", "Kopalnia", "Wioska"}; for (int i = 0; i < 3; i++) { Punkty.Punkt p = Punkty.nowy(mc); double q = Math.toRadians(150 + i * 30 - 30); p.x += (int) (-Math.sin(q) * (60 + i * 25)); p.z += (int) (Math.cos(q) * (60 + i * 25)); p.nazwa = nz[i]; p.kolor = new int[]{0, 2, 4}[i]; p.ikona = i * 3; p.promien = i != 1; p.opis = new String[]{"Skrzynie i farma", "Diamenty na -58", "Handel"}[i]; Punkty.l.add(p); } }); cisza(40);
		komendy("tick rate 5"); czekaj("gra", 50); PLAN.add(new Krok("", true, () -> { mc.player.setYRot(150 + 30 * (float) Math.sin(++n / 26.0)); mc.options.keyUp.setDown(true); return n > 120; })); zrob(() -> mc.options.keyUp.setDown(false)); czekaj("", 16);
		ekran("hud-lista", () -> new Menu(null), 40); przewin(-1, 60); czekaj("", 14); zakladka(1); czekaj("hud-pvp", 34); przewin(-1, 40);
		ekran("hud-element", () -> new Menu(null, Moduly.po("fps")), 40); przewin(-1, 50); czekaj("", 24); ekran("hud-zbroja", () -> new Menu(null, Moduly.po("zbroja")), 44); przewin(-1, 30);
		ekran("edytor", () -> new EdytorHud(null), 26); jedz(() -> element("klawisze", .5f, .5f), 20); ciagnij(() -> new int[]{300, 300}, 34); czekaj("", 8); jedz(() -> element("klawisze", 1, 1), 12); ciagnij(() -> new int[]{470, 440}, 30); czekaj("", 14); jedz(() -> element("klawisze", 1, 1), 8); ciagnij(() -> new int[]{390, 380}, 22); jedz(() -> element("klawisze", .5f, .5f), 10); ciagnij(() -> new int[]{60, 380}, 30); czekaj("", 24);
		ekran("uklady", () -> new UkladyOkno(null, () -> { }).karta(0), 30); klik("Trener walki", 18); czekaj("", 16); klik("Przygoda", 14); czekaj("", 16); ekran("motywy", () -> new UkladyOkno(null, () -> { }).karta(1), 20); for (String m : new String[]{"Lód", "Ogień", "Terminal", "Cukierek"}) { klik(m, 12); czekaj("", 14); } klik("Losuj wygląd", 14); czekaj("", 14); klik("Losuj wygląd", 4); czekaj("", 14); zrob(() -> mc.setScreen(null)); czekaj("motyw-w-grze", 40); zrob(() -> { Uklady.motyw(Uklady.MOTYWY[0]); Uklady.gotowy(0); Moduly.po("mapa").u().wl = true; });
		zrob(() -> { Ustawienia.u.celownik = 1; Menu m = new Menu(null); mc.setScreen(m); m.pokaz(2, null); }); czekaj("celownik", 26); for (int i = 2; i < 6; i++) { int k = i; jedz(() -> { int bx = (mc.getWindow().getWidth() / Rys.piksele(mc)); return new int[]{bx / 2 - 196 + k % 5 * 112, 160 + k / 5 * 82}; }, 9); klik(); czekaj("", 9); } przewin(-1, 24); czekaj("", 14);
		ekran("rysowanie", () -> new CelownikOkno(null, -1), 20); klik("Wyczyść wszystko", 16); int[][] rys = {{7, 7}, {7, 3}, {7, 2}, {6, 2}, {3, 7}, {2, 7}, {2, 6}, {4, 4}, {3, 3}}; for (int[] q : rys) { jedz(() -> { int w = mc.getWindow().getWidth() / Rys.piksele(mc), h = mc.getWindow().getHeight() / Rys.piksele(mc), ww = Math.min(860, w - 32), hh = Math.min(500, h - 32), tx = (w - ww) / 2 + 18, ty = (h - hh) / 2 + 58, B = (hh - 74) / 33 * 33, c = B / 15, o = (B - c * 15) / 2; return new int[]{tx + o + q[0] * c + c / 2, ty + o + q[1] * c + c / 2}; }, 6); klik(); } czekaj("", 20); klik("Gotowe", 18); czekaj("", 30);
		zrob(() -> { Menu m = new Menu(null); mc.setScreen(m); m.pokaz(3, null); }); czekaj("reka", 50); zrob(() -> mc.setScreen(null)); PLAN.add(new Krok("reka-mala", true, () -> { float t = Zegar.plynnie(++n / 60f); Ustawienia.u.rekaWielkosc = Ustawienia.u.rekaDruga = Math.round(100 - 55 * t); return n > 110; })); ekran("ekwipunek", () -> new InventoryScreen(mc.player), 30); komendy("give @s diamond 3", "give @s golden_apple 8", "give @s ender_pearl 16"); cisza(12); czekaj("", 30); zrob(() -> { Ustawienia.u.ekwipunek = 3; mc.setScreen(new InventoryScreen(mc.player)); }); czekaj("", 40); zrob(() -> { Ustawienia.u.ekwipunek = 1; mc.setScreen(null); });
		ekran("mapa", () -> new MapaOkno(null), 50); klik("Oddal", 18); czekaj("", 14); klik("Przybliż", 8); klik("Przybliż", 6); czekaj("", 14); klik("*Kopalnia", 18); czekaj("", 24); klik("Dodaj tutaj (B)", 20); czekaj("punkt", 12); klik("nazwa", 12); pisz("Portal"); czekaj("", 40); zrob(() -> mc.setScreen(null)); PLAN.add(new Krok("punkty-w-grze", true, () -> { mc.player.setYRot(150 + 40 * (float) Math.sin(++n / 22.0)); return n > 90; }));
		ekran("kolo", () -> new Kolo(null, false), 20); int rk = 0; for (int[] q : new int[][]{{0, -150}, {180, -100}, {250, 0}, {180, 100}, {0, 150}}) jedz(() -> new int[]{mc.getWindow().getWidth() / Rys.piksele(mc) / 2 + q[0], mc.getWindow().getHeight() / Rys.piksele(mc) / 2 - 14 + q[1]}, 10); jedz(() -> new int[]{mc.getWindow().getWidth() / Rys.piksele(mc) / 2, mc.getWindow().getHeight() / Rys.piksele(mc) / 2 - 164}, 14); klik(); czekaj("", 40);
		ekran("pauza", () -> new PauseScreen(true), 50); punkt(180, 330, 20); czekaj("", 20); zrob(() -> { Menu m = new Menu(null); mc.setScreen(m); m.pokaz(5, null); }); czekaj("wydajnosc", 36); przewin(-1, 50); czekaj("", 16); komendy("tick rate 20"); cisza(20);
		test(mc);
	}
	private static void ruch(String r, int klatek, java.util.function.IntConsumer f) { PLAN.add(new Krok(r, true, () -> { f.accept(++n); return n >= klatek; })); }
	private static void cheat(Cheaty.Co c) { zrob(() -> Cheaty.przelacz(mc(), c)); }
	/** Wszystkie cheaty po kolei: jaskinia pod ziemią, a potem powierzchnia. */
	private static void cheaty(Minecraft mc) {
		az(() -> mc.screen instanceof Glowny && mc.getOverlay() == null && !Kurtyna.trwa(), 9000); zrob(() -> { Cheaty.aktywny = false; mc.createWorldOpenFlows().createFreshLevel("Survival", MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, true, false), WorldPresets::createNormalWorldDimensions, null); });
		az(() -> mc.player != null && mc.screen == null, 3000); zrob(() -> mc.options.renderDistance().set(8)); komendy("gamemode creative @s", "time set 1500", "weather clear 1000000", "difficulty easy", "gamerule doMobSpawning false", "gamerule announceAdvancements false", "spreadplayers 214 524 0 1 false @s"); cisza(200);
		zrob(() -> { Menu m = new Menu(null); mc.setScreen(m); m.pokaz(8, null); }); czekaj("Zakładka Cheaty bez kodu", 100); zrob(() -> { Cheaty.aktywny = true; Cheaty.stan = ""; Menu m = new Menu(null); mc.setScreen(m); m.pokaz(8, null); }); cisza(20); czekaj("Po wpisaniu kodu", 70); przewin(-1, 80); czekaj("", 40); zrob(() -> mc.setScreen(null));
		komendy("execute at @s positioned ~ -30 ~ run fill ~-4 ~ ~-4 ~4 ~4 ~4 air", "execute at @s positioned ~ -31 ~ run fill ~-4 ~ ~-4 ~4 ~ ~4 deepslate", "execute at @s positioned ~ -30 ~ run fill ~-3 ~ ~9 ~3 ~2 ~10 air", "execute at @s positioned ~ -30 ~ run setblock ~3 ~ ~9 chest", "execute at @s positioned ~ -30 ~ run summon cow ~ ~ ~9 {NoAI:1b}", "execute at @s positioned ~ -30 ~ run summon zombie ~-3 ~ ~9 {NoAI:1b,PersistenceRequired:1b}", "gamemode survival @s", "tp @s ~ -30 ~ 0 5"); cisza(200);
		czekaj("Ciemna jaskinia", 40); cheat(Cheaty.Co.JASNO); ruch("Pełna jasność", 80, i -> mc.player.setYRot(30 * (float) Math.sin(i / 14.0)));
		cheat(Cheaty.Co.ESP); ruch("ESP: sylwetki przez ściany", 80, i -> mc.player.setYRot(25 * (float) Math.sin(i / 18.0))); String[] st = Cheaty.style(); for (int q = 1; q < 5; q++) { int e = q; zrob(() -> Cheaty.w.styl = e); ruch("ESP: " + st[q].toLowerCase(), 60, i -> mc.player.setYRot(25 * (float) Math.sin((i + e * 60) / 18.0))); }
		cheat(Cheaty.Co.ESP); zrob(() -> { Cheaty.w.styl = 0; Cheaty.w.rudy.addAll(List.of("WEGIEL", "REDSTONE", "LAPIS", "MIEDZ")); }); komendy("setblock ~-1 ~1 ~5 deepslate_coal_ore", "setblock ~-2 ~1 ~5 deepslate_coal_ore", "setblock ~1 ~2 ~5 ancient_debris", "setblock ~3 ~1 ~5 deepslate_diamond_ore", "setblock ~2 ~1 ~5 deepslate_diamond_ore"); cisza(20); zrob(() -> { mc.player.setYRot(0); mc.player.setXRot(5); }); cheat(Cheaty.Co.XRAY); PLAN.add(new Krok("", false, () -> { Cheaty.przewinFale(); return ++n > 60; })); ruch("X-ray: zwykły świat, rudy świecą", 170, i -> { mc.player.setYRot(i < 50 ? 0 : (i - 50) * 1.5f); }); zrob(() -> Cheaty.w.puls = true); ruch("Pulsowanie", 70, i -> mc.player.setYRot(180 + i)); zrob(() -> { Cheaty.w.puls = false; Cheaty.w.tryb = 0; Cheaty.odswiezRudy(mc); }); cisza(150); ruch("X-ray: znika wszystko oprócz rud", 110, i -> mc.player.setYRot(250 + i * 1.5f)); cheat(Cheaty.Co.XRAY); cisza(100);
		komendy("execute positioned 214 100 524 run spreadplayers ~ ~ 0 1 false @s"); cisza(150); zrob(() -> { mc.player.setYRot(150); mc.player.setXRot(8); }); czekaj("Wolna kamera", 15); cheat(Cheaty.Co.KAMERA); ruch("", 130, i -> { mc.options.keyDown.setDown(i > 10 && i < 60); mc.options.keyJump.setDown(i > 10 && i < 45); Cheaty.obroc(i > 60 ? 6 : 0, i > 10 && i < 50 ? 4 : 0); }); cheat(Cheaty.Co.KAMERA); zrob(() -> { mc.options.keyDown.setDown(false); mc.options.keyJump.setDown(false); });
		cheat(Cheaty.Co.TOTEM); komendy("item replace entity @s inventory.3 with totem_of_undying", "item replace entity @s inventory.5 with totem_of_undying"); cisza(30); ekran("Totem zakłada się sam", () -> new InventoryScreen(mc.player), 45); zrob(() -> mc.setScreen(null)); czekaj("", 10); komendy("damage @s 100 minecraft:generic"); czekaj("", 90); cheat(Cheaty.Co.TOTEM); komendy("item replace entity @s weapon.offhand with air", "effect clear @s", "effect give @s instant_health 1 10");
		komendy("tick rate 5"); cheat(Cheaty.Co.LOT); zrob(() -> { mc.player.getAbilities().flying = true; mc.player.onUpdateAbilities(); }); ruch("Latanie", 120, i -> { mc.options.keyJump.setDown(i < 45); mc.options.keyUp.setDown(i > 30); mc.player.setXRot(20); }); zrob(() -> { mc.options.keyUp.setDown(false); mc.options.keyJump.setDown(false); }); cheat(Cheaty.Co.LOT); cheat(Cheaty.Co.UPADEK); ruch("Bez obrażeń od upadku", 110, i -> mc.player.setXRot(Math.min(60, i * 2)));
		cheat(Cheaty.Co.BIEG); cheat(Cheaty.Co.SKOK); cheat(Cheaty.Co.SCHODEK); ruch("Szybki bieg, wysoki skok i wchodzenie na bloki", 170, i -> { mc.player.setXRot(12); mc.options.keyUp.setDown(true); mc.options.keySprint.setDown(true); mc.options.keyJump.setDown(i > 90 && i % 40 < 12); }); zrob(() -> { mc.options.keyUp.setDown(false); mc.options.keyJump.setDown(false); mc.options.keySprint.setDown(false); Cheaty.wylacz(mc); }); czekaj("", 30);
	}
	private static void test(Minecraft mc) {
		zrob(() -> mc.setScreen(new TestOkno(new Glowny()))); czekaj("test", 44); klik("Zacznij test (około 4 min)", 20); az(() -> Sceny.gotowaScena(0), 9000); czekaj("test-swiat", 60); az(() -> Sceny.gotowaScena(1), 3000); czekaj("test-moby", 56); az(() -> Sceny.gotowaScena(2), 3000); czekaj("test-ludzie", 60); az(() -> Sceny.gotowaScena(3), 3000); czekaj("test-skrzynie", 50); az(() -> Sceny.gotowaScena(4), 3000); cisza(30); czekaj("test-wybuchy", 60); az(() -> !Sceny.trwa() && mc.screen instanceof TestOkno, 4000); zrob(() -> { if (mc.screen instanceof TestOkno t && !Sceny.historia().isEmpty()) t.pokaz(Sceny.historia().get(0)); }); czekaj("wynik", 100);
		zrob(() -> { Ranking r = new Ranking(new Glowny()); mc.setScreen(r); }); cisza(80); zrob(() -> { List<Ranking.Wpis> l = new ArrayList<>(); String[] g = {"RTX 4090", "RTX 4070 Ti", "RTX 3060", "GTX 1660 Super", "RTX 2060", "GTX 1050 Ti"}; for (int i = 0; i < 6; i++) { Ranking.Wpis w = new Ranking.Wpis(); w.nick = "Przyklad" + (i + 1); w.gpu = "NVIDIA GeForce " + g[i]; w.cpu = "Intel Core i5-13400F"; w.ram = "32 GB DDR4"; w.fps = 1890 - i * 263; l.add(w); } if (mc.screen instanceof Ranking r) r.pokaz(l); }); czekaj("ranking", 120); klik("Zamknij (Esc)", 20); czekaj("koniec", 70);
	}

	static void klatka() {
		Minecraft mc = mc(); if (gotowe || stoj || wsrodku) return; if (nr >= PLAN.size()) { gotowe = true; koniec(); return; }
		Krok k = PLAN.get(nr); if (mc.player != null && !(mc.screen instanceof Menu)) Moduly.po("fps").u().wl = false; // maszyna do nagrań nie ma karty graficznej, więc jej FPS nic nie mówią
		((MyszMixin) mc.mouseHandler).fhproba$x(kx * mc.getWindow().getScreenWidth() / mc.getWindow().getWidth()); ((MyszMixin) mc.mouseHandler).fhproba$y(ky * mc.getWindow().getScreenHeight() / mc.getWindow().getHeight());
		if (k.nagrywa) { if (!k.rozdzial.isEmpty() && n == 0) OPIS.append("R ").append(zapisane).append(' ').append(k.rozdzial).append('\n'); zapisz(mc); Zegar.stale += 33; } else Zegar.stale += 33;
		boolean koniec; wsrodku = true; try { koniec = k.f.getAsBoolean(); } catch (RuntimeException e) { System.out.println("FH-FILM-ZLE krok " + nr + " " + e); koniec = true; } finally { wsrodku = false; } if (koniec) { nr++; n = 0; }
	}
	private static void zapisz(Minecraft mc) {
		int i = zapisane++; if (mc.screen instanceof Ekran || mc.screen != null) OPIS.append("K ").append(i).append(' ').append((int) kx).append(' ').append((int) ky).append('\n'); MIEJSCE.acquireUninterruptibly();
		Screenshot.takeScreenshot(mc.getMainRenderTarget(), o -> ZAPIS.execute(() -> { try (o) { o.writeToFile(DOM.resolve(String.format("%05d.png", i))); } catch (Exception e) { System.out.println("FH-FILM-ZLE zapis " + e); } finally { MIEJSCE.release(); } }));
	}
	private static void koniec() { try { MIEJSCE.acquire(8); Files.writeString(DOM.resolve("opis.txt"), OPIS); } catch (Exception e) { System.out.println("FH-FILM-ZLE " + e); } System.out.println("FH-FILM-OK " + zapisane); mc().stop(); }
}
