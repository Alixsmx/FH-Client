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
	static final boolean WL = System.getProperty("fhclient.sceny", "").equals("film");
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

	private static void plan() {
		Minecraft mc = mc();
		PLAN.add(new Krok("Start gry", true, () -> (mc.screen instanceof Glowny) && mc.getOverlay() == null && !Kurtyna.trwa()));
		czekaj("Menu główne", 40); jedz(() -> Okno.GDZIE.get("Tryb jednoosobowy"), 26); jedz(() -> Okno.GDZIE.get("Tryb wieloosobowy"), 14); jedz(() -> Okno.GDZIE.get("Shadery"), 18); czekaj("", 14); jedz(() -> Okno.GDZIE.get("Ranking FPS"), 12); czekaj("", 14);
		jedz(() -> new int[]{mc.getWindow().getWidth() / Rys.piksele(mc) - 90, 44}, 26); klik(); czekaj("Profil i statystyki", 70); punkt(560, 250, 20); czekaj("", 30); klik("Zamknij (Esc)", 22); czekaj("", 14);
		klik("Mody", 24); az(() -> Modrinth.MAM.size() > 3, 200); czekaj("Mody z Modrintha w grze", 50); punkt(290, 268, 20); klik(); punkt(690, 330, 16); klik(); przewin(-2, 40); punkt(300, 300, 14); klik(); punkt(680, 240, 14); klik(); czekaj("", 20); przewin(-4, 90); czekaj("", 20); klik("Następne 30", 20); az(() -> false, 60); czekaj("", 45); klik("Zamknij (Esc)", 20);
		klik("Shadery", 22); czekaj("Shadery", 24); klik("Pobierz z Modrintha", 20); az(() -> false, 60); czekaj("", 36); klik("#0", 18); klik("#1", 14); klik("#2", 14); czekaj("", 14); klik("Pobierz", 22); czekaj("", 30); az(() -> { try (var l = Files.list(Path.of("shaderpacks"))) { return l.filter(p -> p.toString().endsWith(".zip")).count() >= 3; } catch (Exception e) { return false; } }, 400); czekaj("", 70); klik("Zamknij (Esc)", 20); az(() -> false, 60); czekaj("", 30); punkt(420, 178, 18); klik(); czekaj("", 40); punkt(420, 222, 14); klik(); czekaj("", 40); punkt(420, 222, 6); klik(); czekaj("", 24); klik("Zamknij (Esc)", 18);
		klik("FH Client", 22); czekaj("Menu FH Client", 30); for (int i = 1; i < 7; i++) { int k = i; punkt(180, 118 + i * 32, 10); klik(); czekaj("", 26); }
		zrob(() -> { mc.setScreen(null); mc.createWorldOpenFlows().createFreshLevel("Survival", MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, true, false), WorldPresets::createNormalWorldDimensions, null); });
		az(() -> mc.player != null && mc.screen == null, 3000); zrob(() -> { mc.options.renderDistance().set(8); for (String s : new String[]{"mapa", "xyz", "godzina", "hp", "podniesione", "punkt", "kompas", "biom"}) Moduly.WSZYSTKIE.stream().filter(m -> m.id.equals(s)).forEach(m -> m.u().wl = true); Ustawienia.u.hud.computeIfAbsent("godzina", k -> new Ustawienia.Hud()).x = .995f; Moduly.WSZYSTKIE.stream().filter(m -> m.id.equals("godzina")).forEach(m -> { m.u().x = .995f; m.u().y = .54f; }); });
		komendy("gamemode creative @s", "time set 1500", "weather clear 1000000", "spreadplayers 214 524 0 1 false @s"); az(() -> false, 260); komendy("gamemode survival @s", "tp @s ~ ~ ~ 150 6");
		zrob(() -> { String[] nz = {"Baza", "Kopalnia", "Wioska"}; for (int i = 0; i < 3; i++) { Punkty.Punkt p = Punkty.nowy(mc); double q = Math.toRadians(150 + i * 30 - 30); p.x += (int) (-Math.sin(q) * (60 + i * 25)); p.z += (int) (Math.cos(q) * (60 + i * 25)); p.nazwa = nz[i]; p.kolor = new int[]{0, 2, 4}[i]; p.promien = i != 1; p.opis = new String[]{"Skrzynie i farma", "Diamenty na -58", "Handel"}[i]; Punkty.l.add(p); } }); az(() -> false, 30);
		komendy("tick rate 5"); czekaj("HUD, minimapa i punkty", 40); PLAN.add(new Krok("", true, () -> { mc.player.setYRot(150 + 34 * (float) Math.sin(++n / 24.0)); mc.options.keyUp.setDown(true); return n > 110; })); zrob(() -> mc.options.keyUp.setDown(false)); komendy("give @s diamond 3", "give @s golden_apple 8", "give @s ender_pearl 16"); czekaj("", 50);
		zrob(() -> mc.setScreen(new MapaOkno(null))); czekaj("Mapa pod klawiszem N", 50); klik("Oddal", 20); czekaj("", 24); klik("Przybliż", 10); klik("Przybliż", 6); czekaj("", 20); klik("Dodaj tutaj (B)", 24); czekaj("Nowy punkt", 12); pisz("Portal"); czekaj("", 8); punkt(480, 290, 14); klik(); punkt(590, 342, 14); klik(); klik("Dodaj punkt", 18); czekaj("", 45); klik("Zamknij (Esc)", 20); czekaj("", 30);
		zrob(() -> mc.setScreen(new InventoryScreen(mc.player))); czekaj("Nowe przedmioty świecą", 60); zrob(() -> { Ustawienia.u.zaznaczone.add("minecraft:diamond"); }); czekaj("", 40); zrob(() -> mc.setScreen(null)); czekaj("", 6);
		zrob(() -> mc.setScreen(new PauseScreen(true))); czekaj("Menu pauzy", 30); punkt(180, 330, 24); czekaj("", 26); zrob(() -> mc.setScreen(new EdytorHud(null))); czekaj("Układanie HUD-u", 30); zrob(() -> ((EdytorHud) mc.screen).pokaz(Moduly.WSZYSTKIE.get(0), false)); PLAN.add(new Krok("", true, () -> { Ustawienia.Hud h = Moduly.WSZYSTKIE.get(0).u(); float t = Zegar.plynnie(++n / 60f); h.x = .005f + .3f * t; h.y = .01f + .2f * t; h.s = 1 + t * .8f; return n > 75; })); zrob(() -> { ((EdytorHud) mc.screen).pokaz(null, true); }); czekaj("", 50); zrob(() -> { Moduly.WSZYSTKIE.get(0).domyslnie(); mc.setScreen(null); }); komendy("tick rate 20"); az(() -> false, 20);
		zrob(() -> { stoj = true; new Thread(() -> mc.execute(() -> { if (mc.getSingleplayerServer() != null) mc.getSingleplayerServer().halt(false); mc.disconnect(new Glowny(), false); mc.setScreen(new TestOkno(new Glowny())); stoj = false; })).start(); }); az(() -> mc.level == null, 200); czekaj("Test FPS", 50); jedz(() -> Okno.GDZIE.get("Zacznij test (około 90 s)"), 20); klik(); az(() -> Sceny.gotowaScena(0), 6000);
		czekaj("Test FPS: zwykły świat", 70); az(() -> Sceny.gotowaScena(1), 3000); czekaj("Test FPS: 160 mobów", 60); az(() -> Sceny.gotowaScena(2), 3000); czekaj("Test FPS: tłum graczy z nickami", 70); az(() -> !Sceny.trwa() && mc.screen instanceof TestOkno, 4000); zrob(() -> { if (mc.screen instanceof TestOkno t && !Sceny.historia().isEmpty()) t.pokaz(Sceny.historia().get(0)); }); czekaj("Wynik testu", 100);
		zrob(() -> { Ranking r = new Ranking(new Glowny()); mc.setScreen(r); }); az(() -> false, 80); zrob(() -> { List<Ranking.Wpis> l = new ArrayList<>(); String[] g = {"RTX 4090", "RTX 4070 Ti", "RTX 3060", "GTX 1660 Super", "RTX 2060", "GTX 1050 Ti"}; for (int i = 0; i < 6; i++) { Ranking.Wpis w = new Ranking.Wpis(); w.nick = "Przyklad" + (i + 1); w.gpu = "NVIDIA GeForce " + g[i]; w.cpu = "Intel Core i5-13400F"; w.ram = "32 GB DDR4"; w.fps = 1890 - i * 263; l.add(w); } if (mc.screen instanceof Ranking r) r.pokaz(l); }); czekaj("Ranking (przykładowe wyniki)", 130); klik("Zamknij (Esc)", 20); czekaj("FH Client", 60);
	}

	static void klatka() {
		Minecraft mc = mc(); if (gotowe || stoj || wsrodku) return; if (nr >= PLAN.size()) { gotowe = true; koniec(); return; }
		Krok k = PLAN.get(nr); ((MyszMixin) mc.mouseHandler).fhproba$x(kx * mc.getWindow().getScreenWidth() / mc.getWindow().getWidth()); ((MyszMixin) mc.mouseHandler).fhproba$y(ky * mc.getWindow().getScreenHeight() / mc.getWindow().getHeight());
		if (k.nagrywa) { if (!k.rozdzial.isEmpty() && n == 0) OPIS.append("R ").append(zapisane).append(' ').append(k.rozdzial).append('\n'); zapisz(mc); Zegar.stale += 33; } else Zegar.stale += 33;
		boolean koniec; wsrodku = true; try { koniec = k.f.getAsBoolean(); } catch (RuntimeException e) { System.out.println("FH-FILM-ZLE krok " + nr + " " + e); koniec = true; } finally { wsrodku = false; } if (koniec) { nr++; n = 0; }
	}
	private static void zapisz(Minecraft mc) {
		int i = zapisane++; if (mc.screen instanceof Ekran || mc.screen != null) OPIS.append("K ").append(i).append(' ').append((int) kx).append(' ').append((int) ky).append('\n'); MIEJSCE.acquireUninterruptibly();
		Screenshot.takeScreenshot(mc.getMainRenderTarget(), o -> ZAPIS.execute(() -> { try (o) { o.writeToFile(DOM.resolve(String.format("%05d.png", i))); } catch (Exception e) { System.out.println("FH-FILM-ZLE zapis " + e); } finally { MIEJSCE.release(); } }));
	}
	private static void koniec() { try { MIEJSCE.acquire(8); Files.writeString(DOM.resolve("opis.txt"), OPIS); } catch (Exception e) { System.out.println("FH-FILM-ZLE " + e); } System.out.println("FH-FILM-OK " + zapisane); mc().stop(); }
}
