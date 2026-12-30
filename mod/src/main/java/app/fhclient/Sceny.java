package app.fhclient;

import static app.fhclient.Ustawienia.t;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.authlib.GameProfile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Test FPS: zwykły świat i cztery cięższe sceny, zawsze z 8 chunkami. Każdą mierzymy na zmianę z domyślnymi ustawieniami Minecrafta i z ustawieniami FH Client.
 * Na końcu wszystko wraca do ustawień gracza.
 */
final class Sceny {
	/** Wersja gry, na której wszyscy robią test do rankingu. To samo jest w launcherze (TEST w rdzen.js), który sam ją pobiera. */
	static final String MC_TESTU = "1.21.4"; private static final int ZASIEG = Integer.getInteger("fhclient.zasieg", 8);
	/** Jeden test. zwykly i fh: średni FPS w każdej scenie. swojSzczyt: zwykły świat liczony jak licznik „FPS max”. chunki: zasięg, 0 w dawnych testach z 12 chunkami. swoje i zasieg są tylko w dawnych testach. Do rankingu idzie zwykły świat. */
	static final class Wynik { long kiedy; String mc = "", wersja = "", gpu = "", cpu = "", ram = "", ekran = ""; double[] zwykly = new double[SCEN], fh = new double[SCEN]; int srednio, przed, najlepszy, minimum, swoje, swojSzczyt, zasieg, chunki; boolean czysty; boolean doRankingu() { return !czysty && chunki == 8 && mc.equals(MC_TESTU); } int swiat() { return (int) Math.round(fh[0]); } int zyskSwiata() { return zwykly[0] <= 0 ? 0 : (int) Math.round(fh[0] * 100 / zwykly[0] - 100); } int glowny() { return chunki > 0 ? swiat() : swoje > 0 ? swoje : srednio; } int zysk() { return przed == 0 ? 0 : (int) Math.round((srednio * 100.0 / przed) - 100); } }
	private static final class Plik { List<Wynik> l = new ArrayList<>(); }
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create(); private static final Path PLIK = Modrinth.GRA.resolve("config/fhclient-test.json");
	static final int SCEN = 5; private static final int RUNDY = 2, ILE = SCEN * RUNDY * 2; static final String SWIAT = "FH Test FPS";
	private static int faza = -1, tik, krok; private static long od, ost, okno; private static int ileOkno; private static boolean mierzy, zLaunchera; private static double licznik; private static int chunki, bezZmian; private static final List<Integer> KLATKI = new ArrayList<>(), FH = new ArrayList<>(); private static Wynik w; private static Runnable przywroc; private static int biezacy, szczyt; private static final List<Entity> LUDZIE = new ArrayList<>();

	static boolean trwa() { return faza >= 0; }
	/** Dla nagrania: mierzymy już tę scenę. */
	static boolean gotowaScena(int s) { return faza == 2 && krok / (RUNDY * 2) == s && (mierzy || krok % (RUNDY * 2) > 0); }
	static String[] nazwy() { return new String[]{t("Zwykły świat", "Normal world"), t("Stado mobów", "Mob crowd"), t("Tłum graczy i tablice", "Player crowd and boards"), t("Baza pełna skrzyń", "Base full of chests"), t("Wybuchy i cząsteczki", "Explosions and particles")}; }
	static List<Wynik> historia() { return wczytaj(PLIK).l; }
	private static Plik wczytaj(Path p) { try { Plik x = Files.exists(p) ? GSON.fromJson(Files.readString(p), Plik.class) : null; if (x != null && x.l != null) { x.l.removeIf(w -> w == null || w.fh == null || w.zwykly == null || w.fh.length != w.zwykly.length); return x; } } catch (Exception e) { FHClient.LOG.warn("Nie wczytano wyników testu", e); } return new Plik(); }
	/** Najnowszy wynik z profilu bez modów na FPS-y na tej samej wersji gry: prawdziwy zwykły Minecraft. */
	static Wynik czysty() {
		Path r = Modrinth.GRA.toAbsolutePath().normalize().getParent(); Wynik n = null; if (r == null) return null;
		try (var s = Files.newDirectoryStream(r)) { for (Path p : s) for (Wynik x : wczytaj(p.resolve("config/fhclient-test.json")).l) if (x.czysty && x.chunki > 0 && x.mc.equals(Nazwy.wersja()) && (n == null || x.kiedy > n.kiedy)) n = x; } catch (Exception e) { return null; } return n;
	}

	static void start(Minecraft mc) {
		if (trwa()) return;
		if (mc.level != null) { // z otwartego świata trzeba najpierw wyjść, inaczej gra stanie na tworzeniu nowego
			new Thread(() -> mc.execute(() -> { Glowny e = new Glowny(); if (mc.level != null) { if (mc.getSingleplayerServer() != null) mc.getSingleplayerServer().halt(false); mc.disconnect(e, false); } mc.setScreen(e); mc.execute(() -> start(mc)); }), "FH Client: test").start(); return;
		}
		Sprzet.sprawdz(mc); w = new Wynik(); faza = 0; tik = krok = chunki = bezZmian = 0; mierzy = false; licznik = 0; KLATKI.clear(); FH.clear(); LUDZIE.clear(); szczyt = 0;
		var o = mc.options; Ustawienia u = Ustawienia.u; int rd = o.renderDistance().get(), sd = o.simulationDistance().get(), fps = o.framerateLimit().get(), bb = o.biomeBlendRadius().get(), lb = u.limitBytow, zo = u.zasiegOzdob, ce = u.cel, po = u.pora; double ed = o.entityDistanceScaling().get(); var cz = o.particles().get(); var ch = o.cloudStatus().get(); boolean es = o.entityShadows().get(), vs = o.enableVsync().get(), ao = o.ambientOcclusion().get(), hg = o.hideGui; Runnable okno = obraz1080(mc);
		przywroc = () -> { o.renderDistance().set(rd); o.simulationDistance().set(sd); o.framerateLimit().set(fps); o.biomeBlendRadius().set(bb); o.entityDistanceScaling().set(ed); o.particles().set(cz); o.cloudStatus().set(ch); o.entityShadows().set(es); o.enableVsync().set(vs); o.ambientOcclusion().set(ao); o.hideGui = hg; u.limitBytow = lb; u.zasiegOzdob = zo; u.cel = ce; u.pora = po; okno.run(); };
		w.chunki = ZASIEG; o.enableVsync().set(false); o.framerateLimit().set(260); o.hideGui = false; wspolne(mc); Path s = Modrinth.GRA.resolve("saves").resolve(SWIAT); usun(s);
		mc.createWorldOpenFlows().createFreshLevel(SWIAT, MinecraftServer.DEMO_SETTINGS, new WorldOptions(7, true, false), WorldPresets::createNormalWorldDimensions, null);
	}
	/** Launcher może poprosić o test zaraz po włączeniu gry. */
	static void zLaunchera(Minecraft mc) { Path p = Modrinth.GRA.resolve("config/fhclient-autotest"); try { if (Files.exists(p)) { boolean s = System.currentTimeMillis() - Files.getLastModifiedTime(p).toMillis() < 1800000; Files.delete(p); if (s) { zLaunchera = true; start(mc); } } } catch (Exception e) { FHClient.LOG.warn("Test z launchera", e); } }
	private static void usun(Path p) { if (Files.isDirectory(p)) try (var l = Files.walk(p)) { for (Path x : l.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(x); } catch (Exception e) { FHClient.LOG.warn("Stary świat testu został", e); } }

	/** Wszyscy mierzą w 1920 x 1080: na takim monitorze na pełnym ekranie, na większym w oknie. Gra włączona tylko do testu już tak zostaje. */
	private static Runnable obraz1080(Minecraft mc) {
		var o = mc.getWindow(); var m = o.findBestMonitor(); if (FHClient.PROBA || m == null) return () -> { }; boolean pelny = o.isFullscreen(), duzy = m.getCurrentMode().getWidth() > 1920 || m.getCurrentMode().getHeight() > 1080; int w = o.getScreenWidth(), h = o.getScreenHeight();
		if (duzy) o.setWindowed(1920, 1080); else if (!pelny) o.toggleFullScreen(); return zLaunchera ? () -> { } : () -> { if (duzy && !pelny) o.setWindowed(w, h); else if (o.isFullscreen() != pelny) o.toggleFullScreen(); };
	}
	/** Od tej chwili wszyscy mierzą tak samo: 8 chunków i bez automatycznej płynności. */
	private static void wspolne(Minecraft mc) { mc.options.renderDistance().set(ZASIEG); mc.options.simulationDistance().set(5); Ustawienia.u.cel = 0; Ustawienia.u.pora = 0; }
	/** Świat jest gotowy, gdy od 3 s nie doszedł żaden chunk i wszystko widoczne jest narysowane. Inaczej mierzylibyśmy wczytywanie, a nie grę. */
	private static boolean gotowy(Minecraft mc) { int n = mc.level.getChunkSource().getLoadedChunksCount(); bezZmian = n == chunki ? bezZmian + 1 : 0; chunki = n; return tik >= MAKS_CZEKANIA || tik >= (krok == 0 ? CZEKAJ : Math.min(CZEKAJ, 240)) && bezZmian >= 60 && mc.levelRenderer.hasRenderedAllSections(); }

	/** fh: ustawienia FH Client, inaczej domyślne ustawienia Minecrafta. Zasięg widzenia jest ten sam. */
	private static void ustaw(Minecraft mc, boolean fh) {
		var o = mc.options; Ustawienia u = Ustawienia.u; u.limitBytow = fh ? 60 : 0; u.zasiegOzdob = fh ? 32 : 0; o.entityShadows().set(!fh); o.entityDistanceScaling().set(fh ? .75 : 1.0); var p = o.particles(); p.set(p.get().getDeclaringClass().getEnumConstants()[fh ? 1 : 0]); o.cloudStatus().set(fh ? CloudStatus.OFF : CloudStatus.FANCY);
	}
	private static void polecenia(Minecraft mc, String... p) { MinecraftServer s = mc.getSingleplayerServer(); if (s != null) s.execute(() -> { for (String x : p) s.getCommands().performPrefixedCommand(FHClient.PROBA ? s.createCommandSourceStack() : s.createCommandSourceStack().withSuppressedOutput(), "execute in minecraft:overworld run " + x); }); }

	static void tick(Minecraft mc) {
		if (faza < 0) return; tik++;
		if (faza == 0) { if (mc.player == null || mc.screen != null) { if (tik > 3000) przerwij(mc); return; } faza = 1; tik = 0; polecenia(mc, "gamemode creative @a", "time set 5000", "weather clear 1000000", "spreadplayers 214 524 0 1 false @a"); return; }
		if (mc.player == null || mc.level == null) { koniec(null, mc); return; }
		if (faza == 1) { patrz(mc, 0); if (krok == 0 && tik == 40) polecenia(mc, "spreadplayers 214 524 0 1 false @a", "gamerule doMobLoot false", "gamerule mob_drops false"); if (krok == 0 && tik == CZEKAJ / 2) { int px = mc.player.getBlockX(), py = podloga(mc), pz = mc.player.getBlockZ(); polecenia(mc, String.format("fill %d %d %d %d %d %d air", px - 2, py, pz - 2, px + 2, py + 2, pz + 2)); } if (!gotowy(mc)) return; if (krok == 0) ziemia = podloga(mc); faza = 2; tik = 0; od = 0; scena(mc, krok / (RUNDY * 2)); ustaw(mc, false); }
		if (faza == 2) { ludzie(mc); if (krok / (RUNDY * 2) == 4) czasteczki(mc); }
	}
	private static int ziemia, stoiX, stoiZ;
	/** Wysokość, na której gracz naprawdę stanie. Sam gracz bywa jeszcze w powietrzu, bo co klatkę go zatrzymujemy. */
	private static int podloga(Minecraft mc) { var p = mc.player.blockPosition().mutable(); while (p.getY() > mc.level.dimensionType().minY() && mc.level.getBlockState(p.below()).getCollisionShape(mc.level, p.below()).isEmpty()) p.move(0, -1, 0); return p.getY(); }
	private static final int CZEKAJ = Integer.getInteger("fhclient.czekaj", 340), MAKS_CZEKANIA = CZEKAJ * 5;
	/** W zwykłym świecie gracz stoi na ziemi i rozgląda się w 8 stron, zawsze w tej samej kolejności: krótki obrót, potem chwila patrzenia. */
	private static float kierunek() { if (!mierzy) return 0; double q = (System.nanoTime() - od) * 8.0 / dlugosc(0); int i = (int) q; return (i + Zegar.plynnie((float) Math.max(0, Math.min(1, (q - i - .75) * 4)))) * 45 % 360; }
	private static void patrz(Minecraft mc, int s) { mc.player.setYRot(s != 0 ? 0 : faza == 1 ? (Zegar.ms() % 12000) * .03f : kierunek()); mc.player.setXRot(4); mc.player.setDeltaMovement(0, 0, 0); }
	private static void scena(Minecraft mc, int s) {
		LUDZIE.forEach(e -> mc.level.removeEntity(e.getId(), Entity.RemovalReason.DISCARDED)); LUDZIE.clear(); if (s == 0) return; if (s == 1) { stoiX = mc.player.getBlockX(); stoiZ = mc.player.getBlockZ(); } int x = stoiX, y = ziemia, z = stoiZ; /* Moby potrafią przepchnąć gracza, więc na początku każdej sceny wraca na swoje miejsce. */ polecenia(mc, String.format("tp @a %d.5 %d %d.5", x, y, z));
		if (s == 1) { String[] m = {"villager", "cow", "pig", "sheep", "chicken", "horse", "husk", "goat"}; List<String> l = new ArrayList<>(); l.add(String.format("fill %d %d %d %d %d %d air", x - 16, y, z - 3, x + 16, y + 8, z + 30)); l.add(String.format("fill %d %d %d %d %d %d grass_block", x - 16, y - 1, z - 3, x + 16, y - 1, z + 30)); for (int i = 0; i < 160; i++) l.add(String.format(Locale.ROOT, "summon minecraft:%s %.1f %d %.1f {Silent:1b,PersistenceRequired:1b,Invulnerable:1b}", m[i % m.length], x - 14 + i % 20 * 1.45, y, z + 5 + i / 20 * 2.6)); polecenia(mc, l.toArray(String[]::new)); }
		if (s == 2) {
			polecenia(mc, "kill @e[type=!player]"); Item[][] zb = {{Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.DIAMOND_SWORD}, {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.IRON_AXE}, {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.BOW}}; EquipmentSlot[] sl = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
			for (int i = 0; i < 90; i++) { RemotePlayer p = new RemotePlayer(mc.level, new GameProfile(UUID.nameUUIDFromBytes(("FH" + i).getBytes()), "Gracz_" + (100 + i * 37 % 900))); p.setId(-5000 - i); double px = x - 13 + i % 15 * 1.9, pz = z + 6 + i / 15 * 3.2; p.setPos(px, y, pz); p.xo = px; p.yo = y; p.zo = pz; p.setYRot(180); p.yBodyRot = p.yHeadRot = 180; for (int k = 0; k < 5; k++) p.setItemSlot(sl[k], new ItemStack(zb[i % 3][k])); mc.level.addEntity(p); LUDZIE.add(p); }
			boolean n = Integer.parseInt(Nazwy.wersja().split("\\.")[2]) >= 5; List<String> l = new ArrayList<>(); String[] tx = {"RANKING", "1. Alixfight  2140 FPS", "2. Gracz_137  1820 FPS", "3. Gracz_211  1604 FPS", "TURNIEJ O 18:00", "SKLEP  /sklep", "PvP  /arena", "Online: 1250"}; for (int i = 0; i < 40; i++) { String s1 = "\"" + tx[i % tx.length] + "\""; l.add(String.format(Locale.ROOT, "summon minecraft:text_display %.1f %.1f %.1f {billboard:\"center\",text:%s}", x - 14 + i % 10 * 3.1, y + 3.2 + i / 10 * .9, z + 9.0 + i / 10 * 4, n ? s1 : "'" + s1 + "'")); } polecenia(mc, l.toArray(String[]::new));
		}
		if (s == 3) { List<String> l = new ArrayList<>(); l.add("kill @e[type=!player]"); for (int i = 0; i < 6; i++) { l.add(String.format("fill %d %d %d %d %d %d %s", x - 15, y, z + 7 + i * 4, x + 15, y + i, z + 7 + i * 4, i % 3 == 0 ? "chest[facing=north]" : i % 3 == 1 ? "barrel" : "ender_chest[facing=north]")); } for (int i = 0; i < 60; i++) l.add(String.format(Locale.ROOT, "summon minecraft:item %.1f %d %.1f {Item:{id:\"minecraft:%s\",count:16},PickupDelay:32767}", x - 14 + i % 15 * 2.0, y + 1, z + 4 + i / 15 * .8, new String[]{"diamond", "golden_apple", "oak_log", "ender_pearl"}[i % 4])); polecenia(mc, l.toArray(String[]::new)); }
		if (s == 4) { List<String> l = new ArrayList<>(); l.add("kill @e[type=!player]"); l.add(String.format("fill %d %d %d %d %d %d air", x - 15, y, z + 3, x + 15, y + 6, z + 30)); polecenia(mc, l.toArray(String[]::new)); }
	}
	/** Ostatnia scena: ogień, dym i wybuchy przed graczem, tak jak przy TNT albo na arenie. */
	private static void czasteczki(Minecraft mc) {
		var p = mc.player; var o = mc.level.random; for (int i = 0; i < 70; i++) { double x = p.getX() + o.nextGaussian() * 6, y = p.getY() + 1 + o.nextDouble() * 4, z = p.getZ() + 9 + o.nextGaussian() * 4; var t = i % 5 == 0 ? net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE : i % 5 == 1 ? net.minecraft.core.particles.ParticleTypes.CRIT : i % 5 == 2 ? net.minecraft.core.particles.ParticleTypes.CLOUD : net.minecraft.core.particles.ParticleTypes.FLAME; mc.level.addParticle(t, x, y, z, o.nextGaussian() * .1, o.nextDouble() * .15, o.nextGaussian() * .1); }
		if (tik % 7 == 0) mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.EXPLOSION, p.getX() + o.nextGaussian() * 5, p.getY() + 1.5, p.getZ() + 9 + o.nextGaussian() * 3, 1, 0, 0);
	}
	private static void ludzie(Minecraft mc) { int n = 0; for (Entity e : LUDZIE) { n++; if (e instanceof RemotePlayer p) { if ((tik + n * 7) % 30 == 0) p.swing(net.minecraft.world.InteractionHand.MAIN_HAND); p.walkAnimation.setSpeed(.6f); p.setYRot(180 + (float) Math.sin((tik + n * 9) * .08) * 40); p.yHeadRot = p.getYRot(); } } }

	/** Zwykły świat mierzymy dwa razy dłużej, żeby zdążyć się rozejrzeć. */
	private static long dlugosc(int s) { return s == 0 ? POMIAR * 2 : POMIAR; }
	/** Co klatkę: 1,2 s na ustalenie się obrazu, potem pomiar. */
	static void klatka(Minecraft mc) {
		if (faza != 2 || mc.player == null) return; long n = System.nanoTime(); int s = krok / (RUNDY * 2); boolean fh = krok % 2 == 1; patrz(mc, s); if (od == 0) { od = n; ost = n; mierzy = false; return; } int d = (int) Math.min(Integer.MAX_VALUE, n - ost); ost = n;
		ileOkno++; if (n - okno > 250_000_000L) { biezacy = (int) Math.round(ileOkno * 1e9 / (n - okno)); okno = n; ileOkno = 0; }
		if (!mierzy) { if (n - od > (krok % (RUNDY * 2) == 0 ? 2_400_000_000L : 1_200_000_000L)) { mierzy = true; od = n; KLATKI.clear(); System.out.println("FH-SCENA " + s + (fh ? "f" : "z") + " OD " + System.currentTimeMillis()); } return; }
		KLATKI.add(d); if (fh) FH.add(d); if (n - od < dlugosc(s)) return; double fps = KLATKI.size() * 1e9 / (n - od); mierzy = false; System.out.println("FH-SCENA " + s + (fh ? "f" : "z") + " DO " + System.currentTimeMillis() + " " + KLATKI.size() + " " + Math.round(fps));
		if (fh && s == 0) licznik += jakLicznik() / (double) RUNDY;
		(fh ? w.fh : w.zwykly)[s] += fps / RUNDY; if (fh) { long q = 0; int i = 0; for (int j = 0; j < KLATKI.size(); j++) { q += KLATKI.get(j); while (q > 500_000_000L) { szczyt = Math.max(szczyt, (int) Math.round((j - i + 1) * 1e9 / q)); q -= KLATKI.get(i++); } } }
		krok++; od = n; if (krok == ILE) { gotowe(mc); return; } if (krok % (RUNDY * 2) == 0) scena(mc, krok / (RUNDY * 2)); ustaw(mc, krok % 2 == 1);
	}
	/** To samo, co pokazuje licznik „FPS max”: najszybsze 10% klatek z każdego pół sekundy, tu uśrednione z całego pomiaru. */
	private static int jakLicznik() { double suma = 0; int okien = 0, a = 0; long q = 0; for (int j = 0; j < KLATKI.size(); j++) { q += KLATKI.get(j); if (q < 500_000_000L) continue; int[] k = KLATKI.subList(a, j + 1).stream().mapToInt(Integer::intValue).sorted().toArray(); int m = Math.max(1, k.length / 10); long c = 0; for (int i = 0; i < m; i++) c += k[i]; suma += m * 1e9 / Math.max(1, c); okien++; a = j + 1; q = 0; } return okien == 0 ? 0 : (int) Math.round(suma / okien); }
	private static final long POMIAR = Long.getLong("fhclient.pomiarMs", 6000) * 1_000_000;
	private static void gotowe(Minecraft mc) {
		w.kiedy = System.currentTimeMillis(); w.mc = Nazwy.wersja(); w.wersja = FHClient.wersja(); w.gpu = Sprzet.gpu; w.cpu = Sprzet.cpu; w.ram = Sprzet.ram; w.ekran = mc.getWindow().getWidth() + " x " + mc.getWindow().getHeight(); w.czysty = !FabricLoader.getInstance().isModLoaded("sodium");
		w.srednio = (int) Math.round(Arrays.stream(w.fh).average().orElse(0)); w.przed = (int) Math.round(Arrays.stream(w.zwykly).average().orElse(0)); w.najlepszy = Math.max(szczyt, w.srednio); w.swojSzczyt = Math.max(w.swiat(), (int) Math.round(licznik)); int[] f = FH.stream().mapToInt(Integer::intValue).toArray(); Arrays.sort(f); long q = 0; int m = Math.max(1, f.length / 100); for (int i = f.length - m; i < f.length; i++) q += f[i]; w.minimum = (int) Math.round(m * 1e9 / Math.max(1, q));
		Plik p = wczytaj(PLIK); p.l.add(0, w); while (p.l.size() > 20) p.l.remove(p.l.size() - 1); try { Files.createDirectories(PLIK.getParent()); Files.writeString(PLIK, GSON.toJson(p)); } catch (Exception e) { FHClient.LOG.warn("Nie zapisano wyniku testu", e); } koniec(w, mc);
	}
	static void przerwij(Minecraft mc) { koniec(null, mc); }
	/** Przywraca ustawienia gracza, zamyka świat testu i pokazuje wynik. */
	private static void koniec(Wynik x, Minecraft mc) {
		if (faza < 0) return; faza = -1; LUDZIE.clear(); if (przywroc != null) przywroc.run(); mc.options.save(); Ustawienia.zapisz();
		mc.execute(() -> { }); Thread t = new Thread(() -> mc.execute(() -> { TestOkno o = new TestOkno(new Glowny()); if (mc.level != null) { if (mc.getSingleplayerServer() != null) mc.getSingleplayerServer().halt(false); mc.disconnect(o, false); } mc.setScreen(o); if (x != null) o.pokaz(x); usun(Modrinth.GRA.resolve("saves").resolve(SWIAT)); })); t.start();
	}

	/** Pasek składamy 4 razy na sekundę, a co klatkę tylko wysyłamy gotowy, tak jak HUD. Rysowany od nowa co klatkę sam zjadałby FPS-y, które mierzymy. */
	private static Plotno obraz = new Plotno(); private static long zlozony;
	static void pasek(GuiGraphics g, Minecraft mc) { if (faza < 1) return; long n = System.nanoTime(); if (n - zlozony > 250_000_000L) { zlozony = n; Rys r = Rys.start(g, mc); r.koniec(); obraz = new Plotno(); obraz.miejsce(0, 0, r.p / (float) mc.getWindow().getGuiScale()); zloz(obraz, r); } obraz.rysuj(g, mc); }
	private static void prost(Plotno o, int x, int y, int sz, int wy, int n, int k) { for (int i = 0; i < n; i++) { int q = (n - i) * 2; o.fill(x + q, y + i * 2, x + sz - q, y + i * 2 + 2, k); o.fill(x + q, y + wy - i * 2 - 2, x + sz - q, y + wy - i * 2, k); } o.fill(x, y + n * 2, x + sz, y + wy - n * 2, k); }
	private static void napis(Plotno o, Rys r, String s, String c, int x, int y, int k) { o.napis(Rys.t(s, c, r.p).getVisualOrderText(), x, y, k, false); }
	private static void zloz(Plotno o, Rys r) {
		int w0 = 430, x = (r.w - w0) / 2, y = 18; prost(o, x, y, w0, 74, 2, 0xFF6A6A74); prost(o, x + 1, y + 1, w0 - 2, 72, 2, 0xFF0C0C0E);
		if (faza == 1) { napis(o, r, t("Wczytuję świat testu", "Loading the test world"), "przycisk", x + 18, y + 19, 0xFFFFFFFF); napis(o, r, t("Nie ruszaj myszką ani klawiaturą, to potrwa około 3 minut", "Leave the mouse and keyboard, this takes about 3 minutes"), "tekst", x + 18, y + 36, 0xFFA4A4AB); prost(o, x + 18, y + 55, w0 - 36, 5, 0, 0xFF313137); prost(o, x + 18, y + 55, Math.max(4, (w0 - 36) * Math.min(tik, CZEKAJ) / CZEKAJ), 5, 0, Ustawienia.akcent()); return; }
		int sc = Math.min(SCEN - 1, krok / (RUNDY * 2)); boolean fh = krok % 2 == 1; String tr = fh ? "FH Client" : t("Zwykłe ustawienia", "Default settings"), f = "" + biezacy; napis(o, r, nazwy()[sc], "przycisk", x + 18, y + 18, 0xFFFFFFFF); int sz = r.szerG(tr) + 20; prost(o, x + 18, y + 31, sz, 18, 1, fh ? 0xFFFFFFFF : 0xFF313137); napis(o, r, tr, "przycisk", x + 28, y + 37, fh ? 0xFF000000 : 0xFFD6D6DB);
		napis(o, r, f, "tytul", x + w0 - 56 - r.f.width(Rys.t(f, "tytul", r.p)), y + 31, 0xFFFFFFFF); napis(o, r, "FPS", "przycisk", x + w0 - 50, y + 30, 0xFFA4A4AB);
		float czesc = mierzy ? Math.min(1, (System.nanoTime() - od) / (float) dlugosc(sc)) : 0, ile = (krok + czesc) / (RUNDY * 2); int kw = (w0 - 31 - SCEN * 5) / SCEN; for (int i = 0; i < SCEN; i++) { float q = Math.max(0, Math.min(1, ile - i)); prost(o, x + 18 + i * (kw + 5), y + 59, kw, 5, 0, 0xFF313137); if (q > .03f) prost(o, x + 18 + i * (kw + 5), y + 59, Math.max(4, Math.round(kw * q)), 5, 0, Ustawienia.akcent()); }
		double zost = -czesc * dlugosc(sc) / 1e9; for (int k = krok; k < ILE; k++) zost += 1.2 + dlugosc(k / (RUNDY * 2)) / 1e9; int z = (int) Math.max(0, zost); napis(o, r, t("Zostało ", "Left ") + z / 60 + ":" + String.format("%02d", z % 60), "tekst", x + 40 + sz, y + 36, 0xFFA4A4AB);
	}
}
