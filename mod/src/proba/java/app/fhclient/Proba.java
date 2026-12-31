package app.fhclient;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Test: tworzy świat, przechodzi przez menu i czeka na zrzuty. Nie wchodzi do wydania. */
final class Proba {
	private static int t = -1, krok, koniec;
	static void start() { if (Film.WL) { Film.start(); return; } if (Boolean.getBoolean("fhclient.pomiar")) { Pomiar.start(); net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((g, d) -> Pomiar.klatka()); return; } ClientTickEvents.END_CLIENT_TICK.register(Proba::tick); }
	/** Ile trwa wysłanie całego HUD-u: gdy napisy układa się co klatkę i gdy są gotowe. */
	private static int hudPomiar; private static void hud(net.minecraft.client.gui.GuiGraphics g) {
		if (hudPomiar <= 0) return; hudPomiar--; Minecraft mc = Minecraft.getInstance(); Plotno p = FHClient.HUD; long a = 0, b = 0; for (int i = 0; i < 60; i++) { p.pamiec = null; long t = System.nanoTime(); p.rysuj(g, mc); a += System.nanoTime() - t; t = System.nanoTime(); p.rysuj(g, mc); b += System.nanoTime() - t; } if (hudPomiar == 0) System.out.println("FH-HUDCZAS napisow " + p.napisy.size() + ", co klatke " + a / 60000 + " us, gotowe " + b / 60000 + " us");
	}
	static void zrzut(String n) { System.out.println("FH-ZRZUT " + n); Minecraft mc = Minecraft.getInstance(); net.minecraft.client.Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), c -> { }); }

	/** Wybrane ekrany do szybkiego obejrzenia: -Psceny=start,mapa */
	private static final java.util.List<String> SCENY = java.util.List.of(System.getProperty("fhclient.sceny", "").split(","));
	private static final java.util.List<Object[]> PLAN = new java.util.ArrayList<>(); private static int nr, czekam;
	private static void wynik(String n, boolean ok) { System.out.println("FH-CHEAT-" + n + (ok ? "-OK" : "-ZLE") + " " + Minecraft.getInstance().player.getHealth() + " " + Minecraft.getInstance().player.position() + " " + Minecraft.getInstance().player.getCombatTracker().getDeathMessage().getString()); }
	private static void polecenia(Minecraft mc, String... l) { MinecraftServer s = mc.getSingleplayerServer(); s.execute(() -> { for (String x : l) s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), x); }); }
	private static void krok(int ile, Runnable r) { PLAN.add(new Object[]{ile, r}); }
	private static void ekran(String n, java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> e, int ile) { Minecraft mc = Minecraft.getInstance(); krok(1, () -> mc.setScreen(e.get())); krok(ile, () -> zrzut(n)); }
	/** Wszystkie elementy naraz, w siatce, z różnymi widokami, żeby każdy choć raz się narysował. */
	/** Przykładowe wyniki z prostymi skinami, żeby zobaczyć pełny ranking bez prawdziwych graczy. */
	private static java.util.List<Ranking.Wpis> rankingProbny(int ile) {
		String[][] g = {{"NVIDIA GeForce RTX 4090", "AMD Ryzen 7 9800X3D 8-Core Processor", "64 GB DDR5"}, {"NVIDIA GeForce RTX 4070 Ti", "Intel(R) Core(TM) i7-14700K", "32 GB DDR5"}, {"NVIDIA GeForce RTX 3060", "Intel Core i5-13400F", "32 GB DDR4"}, {"AMD Radeon RX 7800 XT", "AMD Ryzen 5 7600 6-Core Processor", "32 GB DDR5"}, {"NVIDIA GeForce GTX 1660 SUPER", "AMD Ryzen 5 3600", "16 GB DDR4"}, {"Intel(R) Iris(R) Xe Graphics", "Intel Core i5-1135G7", "8 GB DDR4"}};
		int[][] k = {{0xD2E1F0, 0x5A78A0, 0xEBCDB4}, {0x3C100E, 0xFF7828, 0xC89678}, {0x18181E, 0x7828C8, 0xD2AA8C}, {0x283C28, 0x9CCF5A, 0xBE9678}, {0x0E0E12, 0xC8C8D2, 0xE6C8AF}, {0x321E14, 0xB48C3C, 0xD7AF96}, {0x142846, 0x3CAADC, 0xE1BEA5}};
		java.util.List<Ranking.Wpis> l = new java.util.ArrayList<>(); for (int i = 0; i < ile; i++) {
			Ranking.Wpis w = new Ranking.Wpis(); w.nick = i == 4 && Minecraft.getInstance().getUser() != null ? Minecraft.getInstance().getUser().getName() : "Przyklad_" + (i + 1); w.uuid = "proba" + i; w.gpu = g[i % 6][0]; w.cpu = g[i % 6][1]; w.ram = g[i % 6][2]; w.mc = "1.21." + new int[]{11, 8, 1}[i % 3]; w.fps = 3120 - i * 231; w.minimum = w.fps * 3 / 10; l.add(w);
			int[] p = new int[4096], c = k[i % 7]; java.util.Random z = new java.util.Random(i); int[][] r = {{0, 0, 32, 16, 1}, {8, 8, 8, 8, 2}, {8, 8, 8, 2, 3}, {16, 16, 24, 16, 0}, {23, 20, 2, 12, 1}, {20, 29, 8, 1, 1}, {40, 16, 16, 16, 0}, {40, 29, 16, 3, 2}, {40, 27, 16, 1, 1}, {32, 48, 16, 16, 0}, {32, 61, 16, 3, 2}, {32, 59, 16, 1, 1}, {0, 16, 16, 16, 4}, {0, 29, 16, 3, 1}, {16, 48, 16, 16, 4}, {16, 61, 16, 3, 1}};
			for (int[] q : r) for (int y = 0; y < q[3]; y++) for (int x = 0; x < q[2]; x++) { int a = q[4] == 3 ? c[0] >> 1 & 0x7F7F7F : q[4] == 4 ? (c[0] >> 1 & 0x7F7F7F) + (c[0] >> 3 & 0x1F1F1F) : c[q[4]], o = z.nextInt(15) - 7; p[(q[1] + y) * 64 + q[0] + x] = 0xFF000000 | Math.max(0, Math.min(255, (a >> 16 & 255) + o)) << 16 | Math.max(0, Math.min(255, (a >> 8 & 255) + o)) << 8 | Math.max(0, Math.min(255, (a & 255) + o)); }
			for (int x : new int[]{9, 13}) { p[12 * 64 + x] = -1; p[12 * 64 + x + 1] = 0xFF000000 | c[1]; } p[14 * 64 + 11] = p[14 * 64 + 12] = 0xFF8A5A44; Skiny.Skin s = new Skiny.Skin(); s.nazwa = w.nick; s.dane = new Pliki.Dane(64, 64, p); Skiny.GRACZE.put(w.uuid, s);
		} return l;
	}
	private static void wszystkie(Minecraft mc) { int i = 0; Ustawienia.u.rekaWielkosc = 60; for (Modul m : Moduly.WSZYSTKIE) { Ustawienia.Hud u = m.u(); u.wl = true; u.x = (i % 6) / 5f * .98f; u.y = i / 6 / 21f; u.s = .7f; if (i % 4 == 1) u.widok = 1 + i / 4 % 3; if (i % 9 == 0) u.ramka = i / 9 % 8; if (i % 11 == 0) u.kolor = Ustawienia.WLASNY | 0x7DE8FF; i++; } }
	private static void plan(Minecraft mc) {
		if (SCENY.contains("start")) {
			krok(60, () -> zrzut("glowny")); ekran("profil", () -> new Profil(new Glowny()), 40); ekran("mody", () -> new MenuMody(new Glowny(), "mod"), 100); krok(1, () -> { if (mc.screen instanceof MenuMody m) { int[] q = Okno.GDZIE.get("#1"); double k = (double) Rys.piksele(mc) / mc.getWindow().getGuiScale(); if (q != null) m.klik(q[0] * k, q[1] * k, 0); } }); krok(80, () -> zrzut("mod"));
			krok(1, () -> { MenuMody m = new MenuMody(new Glowny(), "resourcepack"); mc.setScreen(m); }); krok(100, () -> zrzut("tekstury")); krok(1, () -> mc.setScreen(new MenuMody(new Glowny(), "moje"))); krok(40, () -> zrzut("moje")); ekran("shadery", () -> new Shadery(new Glowny()), 20); ekran("menu", () -> new Menu(new Glowny()), 20);
			ekran("swiaty", () -> new net.minecraft.client.gui.screens.worldselection.SelectWorldScreen(new Glowny()), 30);
		}
		if (SCENY.contains("swiat")) {
			krok(1, () -> mc.createWorldOpenFlows().createFreshLevel("proba" + System.currentTimeMillis(), MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, false, false), WorldPresets::createNormalWorldDimensions, null));
			for (int i = 0; i < 2; i++) krok(5, () -> zrzut("wczytuje-swiat"));
			krok(1, () -> { if (mc.player == null || mc.screen != null) { nr--; return; } for (String s : new String[]{"mapa", "punkt", "godzina", "noc", "ksiezyc", "pogoda", "hp", "pancerz", "podniesione"}) Moduly.WSZYSTKIE.stream().filter(m -> m.id.equals(s)).forEach(m -> m.u().wl = true); Moduly.po("wykresfps").u().wl = true; Moduly.po("stabilnosc").u().wl = true; Moduly.po("stabilnosc").u().widok = 3; Moduly.po("ram").u().wl = true; Moduly.po("ram").u().widok = 2; Ustawienia.u.celownik = 5; });
			krok(30, () -> { mc.getSingleplayerServer().execute(() -> { var p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0); p.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD)); p.getInventory().setItem(1, new ItemStack(Items.TOTEM_OF_UNDYING)); p.getInventory().setItem(2, new ItemStack(Items.ENDER_PEARL, 16)); });
				String[] n = {"Baza", "Kopalnia", "Wioska"}; for (int i = 0; i < 3; i++) { Punkty.Punkt p = Punkty.nowy(mc); double q = Math.toRadians(mc.player.getYRot() + i * 34 - 34); p.x += (int) (-Math.sin(q) * 40); p.z += (int) (Math.cos(q) * 40); p.nazwa = n[i]; p.kolor = i * 2; p.ikona = i * 3; p.podpis = i == 2; p.promien = i == 1; if (i == 0) p.opis = "Skrzynie i farma"; Punkty.l.add(p); } });
			krok(200, () -> zrzut("hud")); ekran("mapa", () -> new MapaOkno(null), 30); ekran("nowy-punkt", () -> new PunktOkno(null, Punkty.nowy(mc), true), 20);
			ekran("kolor", () -> new KolorOkno(new MapaOkno(null), 4, k -> { }), 10);
			ekran("ekwipunek", () -> { Ustawienia.u.zaznaczone.add("minecraft:diamond_sword"); return new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player); }, 20);
			ekran("pauza", () -> new PauseScreen(true), 25); ekran("edytor", () -> { EdytorHud e = new EdytorHud(null); e.pokaz(Moduly.po("fps")); return e; }, 20); krok(1, () -> mc.setScreen(new DodajOkno(mc.screen, m -> { }))); krok(12, () -> zrzut("dodaj")); for (int i = 0; i < 3; i++) { int k = i; ekran("uklady" + i, () -> new UkladyOkno(null, () -> { }).karta(k), 12); }
			for (String s : new String[]{"fps", "zbroja", "wlasny1", "klawisze"}) ekran("el-" + s, () -> new Menu(null, Moduly.po(s)), 14);
			ekran("menu-gra", () -> new Menu(null), 5); krok(1, () -> ((Menu) mc.screen).pokaz(4, null)); krok(12, () -> zrzut("rozgrywka")); krok(1, () -> mc.screen.mouseScrolled(0, 0, 0, -20)); krok(20, () -> zrzut("rozgrywka2")); ekran("kolo", () -> new Kolo(null, false), 15); ekran("kolo-teksty", () -> new Kolo(null, true), 15); krok(1, () -> mc.setScreen(new Menu(null))); krok(1, () -> ((Menu) mc.screen).pokaz(3, null)); krok(15, () -> zrzut("reka")); krok(1, () -> { Ustawienia.u.celownik = 1; ((Menu) mc.screen).pokaz(2, null); }); krok(15, () -> zrzut("celownik")); ekran("rysuj", () -> new CelownikOkno(null, -1), 14); krok(1, () -> { mc.setScreen(null); wszystkie(mc); }); krok(60, () -> zrzut("wszystko"));
		}
		if (SCENY.contains("auto")) { krok(1, () -> System.out.println(Sceny.trwa() ? "FH-AUTO-OK" : "FH-AUTO-ZLE")); krok(1, () -> { if (Sceny.trwa()) nr--; }); krok(60, () -> { zrzut("auto"); var h = Sceny.historia(); System.out.println(!h.isEmpty() && h.get(0).czysty && h.get(0).przed > 0 ? "FH-CZYSTY-OK" : "FH-CZYSTY-ZLE"); }); }
		if (SCENY.contains("test")) {
			ekran("test-opis", () -> new TestOkno(new Glowny()), 40); krok(1, () -> Sceny.start(mc)); String[] n = {"wczytuje", "swiat", "moby", "ludzie"}; krok(250, () -> zrzut(n[0]));
			krok(1, () -> { if (Sceny.trwa()) { if (++czekam % 60 == 0) zrzut("test-" + czekam / 60); nr--; } }); krok(200, () -> { zrzut("wynik"); var h = Sceny.historia(); System.out.println(h.isEmpty() || h.get(0).srednio == 0 ? "FH-TESTFPS-ZLE" : "FH-TESTFPS-OK " + new com.google.gson.Gson().toJson(h.get(0))); });
		}
		if (SCENY.contains("chunki")) {
			krok(1, () -> { mc.options.renderDistance().set(12); mc.options.simulationDistance().set(5); mc.options.framerateLimit().set(260); mc.options.enableVsync().set(false); mc.createWorldOpenFlows().createFreshLevel("chunki" + System.currentTimeMillis(), MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, false, false), WorldPresets::createNormalWorldDimensions, null); });
			krok(1, () -> { if (mc.player == null || mc.screen != null) nr--; }); krok(300, () -> { }); int[][] m = {{3000, 3000}, {-3000, 3000}, {3000, 3000}, {-3000, 3000}, {3000, 3000}}; String[] nz = {"nowy1", "nowy2", "zapisany1", "zapisany2", "zapisany3"};
			for (int i = 0; i < m.length; i++) { int j = i; krok(1, () -> Chunki.start(mc, nz[j], m[j][0], m[j][1])); krok(1, () -> { if (Chunki.trwa(mc)) nr--; }); krok(40, () -> { }); } krok(1, () -> System.out.println("FH-CHUNKI-KONIEC"));
		}
		if (SCENY.contains("hudczas")) {
			net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((g, d) -> hud(g)); krok(1, () -> mc.createWorldOpenFlows().createFreshLevel("hud" + System.currentTimeMillis(), MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, false, false), WorldPresets::createNormalWorldDimensions, null)); krok(1, () -> { if (mc.player == null || mc.screen != null) nr--; }); krok(100, () -> hudPomiar = 12); krok(1, () -> { if (hudPomiar > 0) nr--; }); krok(1, () -> { wszystkie(mc); }); krok(60, () -> hudPomiar = 12); krok(1, () -> { if (hudPomiar > 0) nr--; });
		}
		if (SCENY.contains("skiny")) {
			krok(1, () -> { SkinOkno o = new SkinOkno(new Glowny()); mc.setScreen(o); o.szukajTego("knight"); }); krok(200, () -> zrzut("skiny-szukaj")); krok(1, () -> { if (mc.screen instanceof SkinOkno o) { System.out.println("FH-SKINY " + o.ile()); o.wez(1); } }); krok(20, () -> zrzut("skiny-wybrany"));
			krok(1, () -> { if (mc.screen instanceof SkinOkno o) { o.doSzafy(); o.wez(2); o.doSzafy(); o.wez(3); o.doSzafy(); } }); krok(60, () -> { zrzut("skiny-szafa"); if (!Skiny.szafa().isEmpty()) Skiny.naSobie(Skiny.szafa().get(0)); System.out.println(Skiny.szafa().size() == 3 && Skiny.zalozony != null ? "FH-SZAFA-OK" : "FH-SZAFA-ZLE"); });
			krok(1, () -> mc.createWorldOpenFlows().createFreshLevel("skiny" + System.currentTimeMillis(), MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, false, false), WorldPresets::createNormalWorldDimensions, null)); krok(1, () -> { if (mc.player == null || mc.screen != null) nr--; }); krok(60, () -> mc.setScreen(new PauseScreen(true))); krok(40, () -> zrzut("skiny-pauza")); ekran("skiny-profil", () -> new Profil(null), 30); krok(1, () -> { mc.setScreen(null); mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); }); krok(30, () -> { zrzut("skiny-gra"); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); });
		}
		if (SCENY.contains("cheaty")) { // ciemna jaskinia pod ziemią, a w ścianach zamurowana skrzynia, krowa i zombie
			krok(1, () -> mc.createWorldOpenFlows().createFreshLevel("cheaty" + System.currentTimeMillis(), MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, false, false), WorldPresets::createNormalWorldDimensions, null)); krok(1, () -> { if (mc.player == null || mc.screen != null) nr--; });
			krok(40, () -> polecenia(mc, "gamemode survival @a", "difficulty easy", "gamerule doMobSpawning false", "execute as @a at @s run fill ~-3 20 ~-3 ~3 23 ~3 air", "execute as @a at @s run fill ~-3 19 ~-3 ~3 19 ~3 stone", "execute as @a at @s run fill ~-2 20 ~7 ~2 22 ~7 air", "execute as @a at @s run setblock ~2 20 ~7 chest", "execute as @a at @s run summon cow ~ 20 ~7 {NoAI:1b}", "execute as @a at @s run summon zombie ~-2 20 ~7 {NoAI:1b}", "execute as @a at @s run setblock ~-1 21 ~4 diamond_ore", "execute as @a at @s run tp @s ~ 20 ~ 0 5"));
			krok(60, () -> zrzut("ch-1-ciemno")); krok(1, () -> Cheaty.przelacz(mc, Cheaty.Co.JASNO)); krok(20, () -> zrzut("ch-2-jasno")); krok(1, () -> { Cheaty.w.linie = true; Cheaty.przelacz(mc, Cheaty.Co.ESP); }); krok(30, () -> zrzut("ch-3-esp"));
			for (int i = 1; i < 5; i++) { int k = i; krok(1, () -> Cheaty.w.styl = k); krok(12, () -> zrzut("ch-3-styl" + k)); } krok(1, () -> { Cheaty.w.linie = false; Cheaty.w.styl = 0; Cheaty.w.rudy.add("WEGIEL"); Cheaty.w.rudy.add("MIEDZ"); polecenia(mc, "execute as @a at @s run setblock ~2 21 ~4 coal_ore", "execute as @a at @s run setblock ~2 22 ~4 coal_ore", "execute as @a at @s run setblock ~ 23 ~4 ancient_debris"); Cheaty.przelacz(mc, Cheaty.Co.XRAY); });
			krok(100, () -> zrzut("ch-4-rudy0")); for (int i = 1; i < 3; i++) { int k = i; krok(1, () -> Cheaty.w.rudaStyl = k); krok(10, () -> zrzut("ch-4-rudy" + k)); } krok(1, () -> { Cheaty.w.rudaStyl = 0; Cheaty.w.tryb = 0; Cheaty.odswiezRudy(mc); }); krok(80, () -> zrzut("ch-4-xray")); krok(1, () -> Cheaty.przelacz(mc, Cheaty.Co.KAMERA)); krok(1, () -> { Cheaty.ky += 6; Cheaty.kz -= 6; Cheaty.obroc(0, 250); wynik("KAMERA", Cheaty.wolna && Math.abs(mc.player.getXRot() - 5) < 1); }); krok(30, () -> zrzut("ch-5-kamera")); krok(1, () -> Cheaty.przelacz(mc, Cheaty.Co.KAMERA)); krok(5, () -> wynik("KAMERA-KONIEC", mc.options.getCameraType() == net.minecraft.client.CameraType.FIRST_PERSON && mc.player.input instanceof net.minecraft.client.player.KeyboardInput));
			krok(1, () -> Cheaty.przelacz(mc, Cheaty.Co.XRAY)); krok(60, () -> zrzut("ch-6-bez-xray")); krok(1, () -> { Cheaty.przelacz(mc, Cheaty.Co.TOTEM); polecenia(mc, "item replace entity @a inventory.3 with totem_of_undying"); }); krok(30, () -> { wynik("TOTEM", mc.player.getOffhandItem().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)); polecenia(mc, "damage @p 100 minecraft:generic", "item replace entity @a inventory.5 with totem_of_undying"); }); krok(30, () -> wynik("TOTEM-DRUGI", mc.player.isAlive() && mc.player.getOffhandItem().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)));
			krok(1, () -> { Cheaty.przelacz(mc, Cheaty.Co.TOTEM); Cheaty.przelacz(mc, Cheaty.Co.UPADEK); polecenia(mc, "item replace entity @a weapon.offhand with air", "effect clear @a", "effect give @a instant_health 1 10", "execute as @a at @s run tp @s ~ 150 ~"); }); krok(130, () -> wynik("UPADEK", mc.player.isAlive() && mc.player.getHealth() > 19));
			krok(1, () -> { Cheaty.przelacz(mc, Cheaty.Co.LOT); Cheaty.przelacz(mc, Cheaty.Co.BIEG); Cheaty.przelacz(mc, Cheaty.Co.SKOK); Cheaty.przelacz(mc, Cheaty.Co.SCHODEK); }); krok(5, () -> wynik("LOT", mc.player.getAbilities().mayfly && mc.player.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT) > 1)); ekran("ch-7-menu", () -> new Menu(null), 5); krok(1, () -> ((Menu) mc.screen).pokaz(8, null)); krok(15, () -> zrzut("ch-8-zakladka")); krok(1, () -> { Cheaty.w.tryb = 1; ((Menu) mc.screen).pokaz(8, null); }); krok(3, () -> mc.screen.mouseScrolled(0, 0, 0, -7)); krok(20, () -> zrzut("ch-9-zakladka2")); krok(1, () -> mc.screen.mouseScrolled(0, 0, 0, -9)); krok(20, () -> zrzut("ch-9-zakladka3"));
			krok(1, () -> { mc.setScreen(null); Cheaty.wylacz(mc); wynik("WYLACZ", !mc.player.getAbilities().mayfly && mc.player.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT) < 1 && mc.smartCull); Cheaty.aktywny = false; }); krok(1, () -> { Cheaty.aktywny = true; Cheaty.ukryj(mc); wynik("UKRYTA", !Cheaty.widac(mc)); Cheaty.przelacz(mc, Cheaty.Co.ESP); wynik("UKRYTA-KLAWISZ", !Cheaty.Co.ESP.wl); }); ekran("ch-menu", () -> new Menu(null), 5); krok(1, () -> ((Menu) mc.screen).pokaz(8, null)); krok(15, () -> zrzut("ch-a-bez-kodu")); krok(1, () -> { Cheaty.w.ukryte = false; Cheaty.aktywny = false; ((Menu) mc.screen).pokaz(7, null); }); krok(3, () -> mc.screen.mouseScrolled(0, 0, 0, -30)); krok(20, () -> zrzut("ch-b-kod"));
			krok(1, () -> { mc.setScreen(null); polecenia(mc, "time set noon", "execute as @a at @s run fill ~-4 ~ ~-1 ~4 ~3 ~8 air", "execute as @a at @s run fill ~-4 ~-1 ~-1 ~4 ~-1 ~8 stone", "execute as @a at @s run tp @s ~ ~ ~ 0 0"); }); krok(40, () -> { for (int i = -1; i < 4; i++) { var g = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), i < 0 ? "Alixfight" : "Gracz" + i)); g.setId(-500 - i); g.setPos(mc.player.getX() + i * 1.5 - 1.5, mc.player.getY(), mc.player.getZ() + 5); Ludzie.udawaj(g.getUUID(), i == 3 ? -2 : i); mc.level.addEntity(g); } }); krok(30, () -> zrzut("ch-c-nicki"));
		}
		if (SCENY.contains("niebo")) { // słońce i księżyc: widać je, gdy gracz patrzy w ich stronę, też na skraju ekranu, a po zoomie i z tyłu postaci
			krok(1, () -> mc.createWorldOpenFlows().createFreshLevel("niebo" + System.currentTimeMillis(), MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, false, false), WorldPresets::createNormalWorldDimensions, null)); krok(1, () -> { if (mc.player == null || mc.screen != null) nr--; });
			int[][] n = {{23600, -90, -8}, {23600, -45, -8}, {23600, 90, -8}, {6000, 0, -90}, {6000, 0, -50}, {12600, 90, -8}, {12600, -90, -8}, {18000, 0, -90}, {18000, 0, -45}};
			for (int i = 0; i < n.length; i++) { int[] q = n[i]; String nz = "niebo-" + q[0] + "_" + q[1] + "_" + q[2]; krok(4, () -> { MinecraftServer s = mc.getSingleplayerServer(); s.execute(() -> { for (String x : new String[]{"gamemode spectator @a", "weather clear", "time set " + q[0], "execute as @a at @s run tp @s ~ 120 ~ " + q[1] + " " + q[2]}) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), x); }); }); krok(50, () -> zrzut(nz)); }
		}
		if (SCENY.contains("shader")) { // obraz z prawdziwym shaderem: przed włączeniem, w słońcu, w deszczu, po obrocie i po wyłączeniu
			krok(1, () -> mc.createWorldOpenFlows().createFreshLevel("shader" + System.currentTimeMillis(), MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, false, false), WorldPresets::createNormalWorldDimensions, null)); krok(1, () -> { if (mc.player == null || mc.screen != null) nr--; });
			krok(20, () -> serwer(mc, "gamemode spectator @a", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "weather clear", "time set 2500", "execute as @a at @s run tp @s ~ ~14 ~ -35 18")); krok(200, () -> zrzut("bez-shadera"));
			krok(1, () -> { try (var p = java.nio.file.Files.newDirectoryStream(Modrinth.GRA.resolve("shaderpacks"), "*.zip")) { for (var x : p) { String z = x.getFileName().toString(); System.out.println("FH-SHADER " + z); Shadery.ustaw(z, true); break; } } catch (Exception e) { System.out.println("FH-SHADER-ZLE " + e); } });
			krok(80, () -> { zrzut("shader-slonce"); System.out.println("FH-SHADER-UZYWANY " + Shadery.uzywane()); serwer(mc, "weather rain"); }); krok(160, () -> { zrzut("shader-deszcz"); serwer(mc, "execute as @a at @s run tp @s ~ ~ ~ 100 25"); }); krok(60, () -> { zrzut("shader-obrot"); serwer(mc, "weather clear", "time set 12700"); }); krok(100, () -> { zrzut("shader-zachod"); serwer(mc, "time set 2500", "execute as @a at @s run tp @s ~ ~ ~ -35 18"); mc.setScreen(new PauseScreen(true)); }); krok(30, () -> { zrzut("shader-pauza"); mc.setScreen(null); });
			krok(30, () -> { try { Shadery.ustaw(null, false); } catch (ReflectiveOperationException e) { System.out.println("FH-SHADER-ZLE " + e); } }); krok(80, () -> zrzut("po-shaderze"));
		}
		if (SCENY.contains("ranking")) {
			krok(1, () -> mc.setScreen(new Ranking(new Glowny()))); krok(60, () -> { zrzut("ranking-pusty"); if (mc.screen instanceof Ranking r) r.pokaz(rankingProbny(1)); }); krok(90, () -> { zrzut("ranking-1"); if (mc.screen instanceof Ranking r) r.pokaz(rankingProbny(12)); }); krok(6, () -> zrzut("ranking-ruch")); krok(90, () -> zrzut("ranking"));
			krok(1, () -> { Ustawienia.u.kolor = Ustawienia.WLASNY | 0x5CB0FF; mc.setScreen(new Ranking(new Glowny())); if (mc.screen instanceof Ranking r) r.pokaz(rankingProbny(12)); }); krok(90, () -> { zrzut("ranking-kolor"); Ustawienia.u.kolor = 0; });
		}
		krok(10, mc::stop);
	}
	private static void serwer(Minecraft mc, String... p) { MinecraftServer s = mc.getSingleplayerServer(); s.execute(() -> { for (String x : p) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), x); }); }
	private static void tick(Minecraft mc) {
		if (!SCENY.contains("")) {
			if (t < 0) { if (Sceny.trwa() || mc.screen instanceof Glowny && mc.getOverlay() == null && !Kurtyna.trwa()) { t = 0; plan(mc); } return; }
			if (nr < PLAN.size() && ++t >= (int) PLAN.get(nr)[0]) { t = 0; ((Runnable) PLAN.get(nr++)[1]).run(); } return;
		}
		if (t < 0) { if ((mc.screen instanceof TitleScreen || mc.screen instanceof Glowny) && mc.getOverlay() == null) { t = 0; krok = 0; } return; }
		t++;
		if (krok == 0 && t == 30) zrzut("0-start");
		if (krok == 0 && t == 40) mc.setScreen(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(mc.screen));
		if (krok == 0 && t == 60) zrzut("serwery");
		if (krok == 0 && t == 65) mc.setScreen(new net.minecraft.client.gui.screens.options.OptionsScreen(null, mc.options));
		if (krok == 0 && t == 85) zrzut("opcje");
		if (krok == 0 && t == 88) { String n = "FHproba-" + Nazwy.wersja().replace(".", "") + ".FHclient"; net.minecraft.client.gui.screens.ConnectScreen.startConnecting(mc.screen, mc, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(n), Nazwy.serwer(n), false, null); }
		if (krok == 0 && t == 188) { zrzut("dolacz"); if (mc.screen instanceof Dolacz d) d.pobierz(); }
		if (krok == 0 && t == 288) { zrzut("dolacz-gotowe"); System.out.println(mc.screen instanceof Dolacz d && d.stan == Dolacz.Stan.GOTOWE ? "FH-DOLACZ-OK" : "FH-DOLACZ-ZLE " + (mc.screen instanceof Dolacz e ? e.stan : mc.screen)); }
		if (krok == 0 && t == 295) { krok = 1; mc.createWorldOpenFlows().createFreshLevel("proba" + System.currentTimeMillis(), MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, false, false), WorldPresets::createNormalWorldDimensions, null); return; }
		if (krok == 1) { if (mc.player == null || mc.screen != null) return; krok = 2; t = 0; Moduly.WSZYSTKIE.forEach(m -> m.u().wl = true); Ustawienia.u.celownik = 1; Staty.combo = 5; Staty.zasieg = 2.87; }
		if (krok != 2) return;
		if (t == 20) mc.getSingleplayerServer().execute(() -> { var p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0); p.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD)); p.getInventory().setItem(1, new ItemStack(Items.TOTEM_OF_UNDYING)); p.getInventory().setItem(2, new ItemStack(Items.ENDER_PEARL, 16)); });
		Staty.combo = 5; Staty.ostatnie = System.currentTimeMillis();
		if (t == 100) { FHClient.hudCzas = FHClient.hudKlatki = 0; }
		if (t == 160) { zrzut("1-hud"); System.out.println("FH-HUD-MIKROSEKUND " + FHClient.hudCzas / 1000 / Math.max(1, FHClient.hudKlatki)); Ustawienia.u.ramkaStyl = 2; Ustawienia.u.kolorRamki = 4; Ustawienia.u.kolorTla = 4; Ustawienia.u.jasno = true; FHClient.jasnosc(mc.options, true); mc.options.save(); }
		if (t == 185) { zrzut("neon"); Ustawienia.u.ramkaStyl = Ustawienia.u.kolorRamki = Ustawienia.u.kolorTla = 0; }
		if (t == 200) { Moduly.WSZYSTKIE.forEach(Modul::domyslnie); mc.setScreen(new Menu(null)); }
		if (t >= 240 && t < 240 + 7 * 30 && (t - 240) % 30 == 0) ((Menu) mc.screen).pokaz((t - 240) / 30, null);
		if (t >= 262 && t < 262 + 7 * 30 && (t - 262) % 30 == 0) zrzut("menu");
		if (t == 460) ((Menu) mc.screen).pokaz(0, Moduly.WSZYSTKIE.get(0));
		if (t == 480) zrzut("modul");
		if (t == 500) { EdytorHud e = new EdytorHud(null); mc.setScreen(e); e.pokaz(Moduly.WSZYSTKIE.get(1)); }
		if (t == 520) zrzut("edytor");
		if (t == 530) mc.setScreen(new DodajOkno(mc.screen, m -> { }));
		if (t == 550) zrzut("lista");
		if (t == 580) mc.setScreen(new PauseScreen(true));
		if (t == 600) zrzut("pauza");
		if (t == 610) { mc.setScreen(null); Ustawienia.u.cel = 240; }
		if (t == 700) { System.out.println("FH-PLYNNOSC stopien " + Byty.stopien()); Ustawienia.u.cel = 0; TestFps.start(mc); }
		if (t == 740) zrzut("test-fps");
		if (t > 740 && !TestFps.trwa() && koniec == 0) { koniec = t; ((Menu) mc.screen).pokaz(5, null); }
		if (koniec > 0 && t == koniec + 20) { zrzut("wyniki"); for (TestFps.Proba p : TestFps.wyniki) System.out.println("FH-TEST " + p.nazwa + " " + p.zysk + "%"); }
		if (koniec > 0 && t == koniec + 30) { System.out.println(Byty.stopien() == 0 && TestFps.wyniki.size() == 7 ? "FH-PROBA-OK" : "FH-PROBA-ZLE"); mc.stop(); }
	}
}
