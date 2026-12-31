package app.fhclient;

import static app.fhclient.Ustawienia.t;

import app.fhclient.mixin.KameraMixin;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Cheaty do trolowania znajomych. Włącza je jednorazowy kod od administracji, a działają tylko tam, gdzie zgadza się właściciel świata. */
public final class Cheaty {
	enum Co {
		XRAY("X-ray", "X-ray"), JASNO("Pełna jasność", "Fullbright"), ESP("Podświetlanie przez ściany (ESP)", "See through walls (ESP)"), KAMERA("Wolna kamera", "Freecam"), TOTEM("Sam zakłada totem", "Auto totem"),
		LOT("Latanie", "Flight"), BIEG("Szybki bieg", "Fast running"), UPADEK("Bez obrażeń od upadku", "No fall damage"), SKOK("Wysoki skok", "High jump"), SCHODEK("Wchodzenie na bloki bez skoku", "Step up blocks");
		final String pl, en; boolean wl; Co(String pl, String en) { this.pl = pl; this.en = en; } String nazwa() { return t(pl, en); }
	}
	enum Ruda {
		DIAMENT("Diamenty", "Diamonds", 0x5FE3FF, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE), SZCZATKI("Starożytne szczątki", "Ancient debris", 0x9A6242, Blocks.ANCIENT_DEBRIS), SZMARAGD("Szmaragdy", "Emeralds", 0x35E06A, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE),
		ZLOTO("Złoto", "Gold", 0xFFD23F, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE, Blocks.RAW_GOLD_BLOCK), ZELAZO("Żelazo", "Iron", 0xE3B899, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.RAW_IRON_BLOCK), REDSTONE("Redstone", "Redstone", 0xFF3B3B, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE),
		LAPIS("Lapis", "Lapis", 0x4A6CFF, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE), WEGIEL("Węgiel", "Coal", 0x0A0A0C, Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE), MIEDZ("Miedź", "Copper", 0xE07B4A, Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE, Blocks.RAW_COPPER_BLOCK), KWARC("Kwarc", "Quartz", 0xF2ECE4, Blocks.NETHER_QUARTZ_ORE),
		SPAWNER("Spawnery", "Spawners", 0xB25BFF, Blocks.SPAWNER, Blocks.TRIAL_SPAWNER), OBSYDIAN("Obsydian i portale", "Obsidian and portals", 0x6A4BB0, Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, Blocks.NETHER_PORTAL, Blocks.END_PORTAL_FRAME), LAWA("Lawa", "Lava", 0xFF7A1A, Blocks.LAVA), WODA("Woda", "Water", 0x3FA0FF, Blocks.WATER);
		final String pl, en; final int kolor; final Block[] bloki; Ruda(String pl, String en, int kolor, Block... b) { this.kolor = kolor; this.pl = pl; this.en = en; bloki = b; } String nazwa() { return t(pl, en); }
	}
	/** To, co zostaje po wyłączeniu gry. Same cheaty zawsze startują wyłączone. */
	static final class Wybor { String klucz = ""; Set<String> rudy = new HashSet<>(List.of("DIAMENT", "SZCZATKI", "SZMARAGD", "ZLOTO", "ZELAZO")); boolean gracze = true, skrzynie = true, moby = true, spokojne = true, przedmioty, napisy = true, linie, fala = true, puls; int kamera = 3, lot = 2, bieg = 2, skok = 2, styl, tryb = 1, rudaStyl, zasieg = 128, zasiegRud = 32, grubosc = 2, szklo = 30, kGracze = -1, kWrogie = -1, kSpokojne = -1, kSkrzynie = -1; }
	static String[] style() { return new String[]{t("Sylwetka", "Silhouette"), t("Szkło 3D", "3D glass"), t("Ramka 3D", "3D frame"), t("Płaska ramka", "Flat frame"), t("Same rogi", "Corners only")}; }
	static String[] tryby() { return new String[]{t("Znika wszystko oprócz rud", "Everything but ores hidden"), t("Zwykły świat, rudy świecą", "Normal world, glowing ores")}; }
	static String[] styleRud() { return new String[]{t("Szkło z ramką", "Glass with frame"), t("Sama ramka", "Frame only"), t("Samo szkło", "Glass only")}; }

	private static final String[] USLUGI = {"https://fhclient.netlify.app/kody", "https://agent-6b35d2ea3e556c88b4bb3153--fhclient.netlify.app/kody"}; private static final HttpClient SIEC = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	private static final Path PLIK = Modrinth.GRA.resolve("config/fhclient-cheaty.json"); private static final Gson GSON = new Gson();
	static Wybor w = new Wybor(); static boolean aktywny; static String stan = ""; static Runnable zmiana = () -> { };
	private static KeyMapping kXray, kEsp, kKamera, kLot; private static int tik; private static boolean wolno, pytano; private static String ban; private static final Set<String> ZGLOSZONE = new HashSet<>();

	static void start() {
		try { if (Files.exists(PLIK)) { Wybor n = GSON.fromJson(Files.readString(PLIK), Wybor.class); if (n != null && n.rudy != null && n.klucz != null) w = n; } } catch (Exception e) { FHClient.LOG.warn("Nie wczytano cheatów", e); }
		kXray = klawisz("xray", GLFW.GLFW_KEY_F6); kKamera = klawisz("wolna", GLFW.GLFW_KEY_F7); kEsp = klawisz("esp", GLFW.GLFW_KEY_F9); kLot = klawisz("lot", GLFW.GLFW_KEY_UNKNOWN); if (FHClient.PROBA && System.getProperty("fhclient.sceny", "").contains("cheaty")) aktywny = true;
	}
	private static KeyMapping klawisz(String n, int k) { return KeyBindingHelper.registerKeyBinding(Ekran.skrot("key.fhclient." + n, k)); }
	static void zapisz() { if (!aktywny) return; try { Files.createDirectories(PLIK.getParent()); Files.writeString(PLIK, GSON.toJson(w)); } catch (Exception e) { FHClient.LOG.warn("Nie zapisano cheatów", e); } }

	// ---------- gdzie wolno ----------
	/** Własny świat, LAN, serwer z launchera FH, OP albo zgoda właściciela w opisie serwera. Na pozostałych serwerach cheaty się nie włączą. */
	private static boolean czyWolno(Minecraft mc) {
		if (mc.player == null || mc.getConnection() == null) return false; if (mc.getSingleplayerServer() != null) return true;
		ServerData d = mc.getCurrentServer(); if (d != null && (d.isLan() || Nazwy.nazwa(d.ip) != null || d.motd != null && d.motd.getString().contains("[FH-CHEATY]"))) return true;
		return mc.getConnection().getConnection().getRemoteAddress() instanceof InetSocketAddress a && a.getAddress() != null && (a.getAddress().isSiteLocalAddress() || a.getAddress().isLoopbackAddress()) || Moc.op(mc.player);
	}
	static String miejsce(Minecraft mc) { return mc.player == null ? t("Wejdź do świata, żeby włączyć cheaty", "Join a world to turn cheats on") : wolno ? t("Tutaj cheaty działają", "Cheats work here") : t("Tutaj cheaty są zablokowane: właściciel serwera się na nie nie zgodził", "Cheats are locked here: the server owner has not agreed to them"); }

	static void przelacz(Minecraft mc, Co c) {
		if (c == Co.JASNO) { Ustawienia u = Ustawienia.u; if (!u.jasno) { u.jasnoscPrzed = Math.min(1, mc.options.gamma().get()); u.jasno = true; FHClient.jasnosc(mc.options, true); } else { FHClient.jasnosc(mc.options, false); u.jasno = false; } return; }
		if (!aktywny || mc.player == null) return; wolno = czyWolno(mc);
		if (!wolno) { alarm(mc, c); pasek(mc, t("Tu cheaty nie działają. Administracja FH Client dostała o tym wiadomość.", "Cheats do not work here. FH Client admins have been notified.")); return; }
		c.wl = !c.wl; zastosuj(mc, c); pasek(mc, c.nazwa() + ": " + (c.wl ? t("włączone", "on") : t("wyłączone", "off")));
	}
	private static void pasek(Minecraft mc, String s) { mc.player.displayClientMessage(Component.literal(s), true); }
	static void ruda(Minecraft mc, Ruda r, boolean b) { if (b) w.rudy.add(r.name()); else w.rudy.remove(r.name()); odswiezRudy(mc); }
	/** Po zmianie listy rud albo sposobu ich pokazywania. */
	static void odswiezRudy(Minecraft mc) { zbierz(); rudy.clear(); rys = List.of(); kolejka.clear(); if (Co.XRAY.wl) { boolean bylo = xray; xray = w.tryb == 0; mc.smartCull = !(xray || wolna); if (mc.level != null && (xray || bylo)) mc.levelRenderer.allChanged(); } }
	static void wylacz(Minecraft mc) { for (Co c : Co.values()) if (c.wl) { c.wl = false; zastosuj(mc, c); } }

	private static void zastosuj(Minecraft mc, Co c) {
		LocalPlayer p = mc.player;
		switch (c) {
			case XRAY -> { boolean bylo = xray; zbierz(); rudy.clear(); rys = List.of(); kolejka.clear(); odRud = Zegar.ms(); xray = c.wl && w.tryb == 0; if (mc.level != null && bylo != xray) mc.levelRenderer.allChanged(); }
			case ESP -> odEsp = Zegar.ms();
			case KAMERA -> kamera(mc, c.wl);
			case LOT -> { if (p != null && !c.wl) { p.getAbilities().setFlyingSpeed(.05f); if (!p.isCreative() && !p.isSpectator()) p.getAbilities().mayfly = p.getAbilities().flying = false; } }
			case BIEG -> { if (p != null && !c.wl) cecha(p, Attributes.MOVEMENT_SPEED, .1); }
			case SKOK -> { if (p != null && !c.wl) cecha(p, Attributes.JUMP_STRENGTH, .42); }
			case SCHODEK -> { if (p != null && !c.wl) cecha(p, Attributes.STEP_HEIGHT, .6); }
			default -> { }
		}
		if (c == Co.XRAY || c == Co.KAMERA) mc.smartCull = !(xray || wolna);
	}
	private static void cecha(LocalPlayer p, Holder<Attribute> a, double v) { var x = p.getAttribute(a); if (x != null && x.getBaseValue() != v) x.setBaseValue(v); }

	static void tick(Minecraft mc) {
		tik++; if (!pytano && mc.getOverlay() == null && mc.screen != null && !FHClient.PROBA) { pytano = true; sprawdz(mc); } if (aktywny && tik % 12000 == 0) sprawdz(mc);
		if (ban != null && !(mc.screen instanceof AlertScreen)) { zamknij(mc); return; }
		while (kXray.consumeClick()) klik(mc, Co.XRAY); while (kEsp.consumeClick()) klik(mc, Co.ESP); while (kKamera.consumeClick()) klik(mc, Co.KAMERA); while (kLot.consumeClick()) klik(mc, Co.LOT);
		LocalPlayer p = mc.player; if (!aktywny) return; if (tik % 10 == 0 || p == null) wolno = czyWolno(mc);
		if (!wolno || p == null) { wylacz(mc); skrzynie = List.of(); rys = List.of(); miekko = false; return; }
		if (Co.KAMERA.wl) { if (!p.isAlive() || p.level() != swiatKamery) { Co.KAMERA.wl = false; zastosuj(mc, Co.KAMERA); } else { Ruch.stoj(p); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); } }
		if (Co.TOTEM.wl) totem(mc, p);
		if (Co.LOT.wl) { p.getAbilities().mayfly = true; p.getAbilities().setFlyingSpeed(.05f * w.lot); }
		if (Co.BIEG.wl) cecha(p, Attributes.MOVEMENT_SPEED, .1 * (1 + w.bieg * .4)); if (Co.SKOK.wl) cecha(p, Attributes.JUMP_STRENGTH, .42 * (1 + w.skok * .3)); if (Co.SCHODEK.wl) cecha(p, Attributes.STEP_HEIGHT, 1.25);
		miekko = (Co.UPADEK.wl || Co.LOT.wl || Co.SKOK.wl);
		if (Co.ESP.wl && w.skrzynie) { if (tik % 10 == 0) szukajSkrzyn(mc, p); } else if (!skrzynie.isEmpty()) skrzynie = List.of();
		if (swieca()) { szukajRud(mc, p); if (tik % 8 == 0) wybierzRudy(p); }
	}
	private static boolean miekko;
	/** Podczas spadania gra mówi serwerowi, że gracz stoi, więc upadek się nie liczy. */
	public static boolean stoi() { return miekko && Minecraft.getInstance().isSameThread(); }
	private static void klik(Minecraft mc, Co c) { if (mc.screen == null) przelacz(mc, c); }

	/** Gdy w drugiej ręce nie ma totemu, a jest w ekwipunku, przekłada go tam tak samo jak klawisz F. */
	private static void totem(Minecraft mc, LocalPlayer p) {
		if (p.getOffhandItem().is(Items.TOTEM_OF_UNDYING) || p.containerMenu != p.inventoryMenu || !p.inventoryMenu.getCarried().isEmpty() || p.isCreative()) return;
		for (int i = 9; i < 45; i++) if (p.inventoryMenu.getSlot(i).getItem().is(Items.TOTEM_OF_UNDYING)) { mc.gameMode.handleInventoryMouseClick(p.inventoryMenu.containerId, i, 40, ClickType.SWAP, p); return; }
	}

	// ---------- X-ray ----------
	public static volatile boolean xray; private static volatile Set<Block> widoczne = Set.of(); private static final ThreadLocal<Boolean> BUDUJE = ThreadLocal.withInitial(() -> false);
	public static void buduje(boolean b) { if (xray || !b) BUDUJE.set(b); }
	public static boolean buduje() { return BUDUJE.get(); }
	public static boolean ukryty(BlockState s) { return BUDUJE.get() && !widoczne.contains(s.getBlock()); }
	private static void zbierz() { Set<Block> n = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()); for (Ruda r : Ruda.values()) if (w.rudy.contains(r.name())) n.addAll(List.of(r.bloki)); widoczne = n; java.util.Map<Block, Ruda> m = new java.util.IdentityHashMap<>(); for (Ruda r : Ruda.values()) if (w.rudy.contains(r.name())) for (Block b : r.bloki) m.put(b, r); ktora = m; }

	// ---------- wolna kamera ----------
	public static boolean wolna; public static double kx, ky, kz; public static float obrot, pochylenie; private static long kiedy; private static Object swiatKamery; private static CameraType widok = CameraType.FIRST_PERSON;
	private static void kamera(Minecraft mc, boolean wl) {
		if (wl) { KameraMixin k = (KameraMixin) mc.gameRenderer.getMainCamera(); Vec3 o = k.fhclient$miejsce(); kx = o.x; ky = o.y; kz = o.z; obrot = k.fhclient$obrot(); pochylenie = k.fhclient$pochylenie(); kiedy = Zegar.ms(); swiatKamery = mc.level; widok = mc.options.getCameraType(); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); wolna = true; }
		else { wolna = false; swiatKamery = null; mc.options.setCameraType(widok); if (mc.player != null) Ruch.zwykly(mc, mc.player); }
	}
	public static void obroc(double x, double y) { obrot += (float) (x * .15); pochylenie = (float) Math.max(-90, Math.min(90, pochylenie + y * .15)); }
	/** Raz na klatkę, więc kamera leci tak samo płynnie przy każdej liczbie FPS. */
	public static void lecKamera() {
		long n = Zegar.ms(); double s = Math.min(.1, (n - kiedy) / 1e3) * w.kamera * 4; kiedy = n; Minecraft mc = Minecraft.getInstance(); if (mc.screen != null) return; var o = mc.options; if (o.keySprint.isDown() && !Ustawienia.u.sprint) s *= 3;
		double p = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0), b = (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0), g = (o.keyJump.isDown() ? 1 : 0) - (o.keyShift.isDown() ? 1 : 0), r = Math.toRadians(obrot), d = Math.hypot(p, b); if (d > 1) { p /= d; b /= d; }
		kx += (-Math.sin(r) * p + Math.cos(r) * b) * s; kz += (Math.cos(r) * p + Math.sin(r) * b) * s; ky += g * s;
	}

	// ---------- ESP ----------
	private static List<BlockPos> skrzynie = List.of();
	private static void szukajSkrzyn(Minecraft mc, LocalPlayer p) {
		List<BlockPos> n = new ArrayList<>(); int cx = p.getBlockX() >> 4, cz = p.getBlockZ() >> 4;
		for (int x = cx - 8; x <= cx + 8; x++) for (int z = cz - 8; z <= cz + 8; z++) { var c = mc.level.getChunkSource().getChunkNow(x, z); if (c != null) for (BlockEntity b : c.getBlockEntities().values()) if (n.size() < 300 && (b instanceof ChestBlockEntity || b instanceof EnderChestBlockEntity || b instanceof BarrelBlockEntity || b instanceof ShulkerBoxBlockEntity)) n.add(b.getBlockPos()); }
		skrzynie = n;
	}
	/** Czy na ekranie jest coś, co musi iść równo z kamerą. */
	public static boolean rysuje() { return Co.ESP.wl || swieca(); }
	private static boolean swieca() { return Co.XRAY.wl && w.tryb == 1; }
	private static long odEsp, odRud;
	/** Po włączeniu fala rozchodzi się od gracza: im dalej cel, tym później się pojawia. */
	/** Dla filmu: fala rusza od nowa. */
	static void przewinFale() { odRud = Zegar.ms(); }
	private static float fala(long od, double d) { return w.fala ? Zegar.wyhamuj((float) ((Zegar.ms() - od) / 1000.0 * 45 - d) / 10) : 1; }

	private static int kolorBytu(Entity e) {
		if (e instanceof Player) return w.gracze ? kolor(w.kGracze, 0xFFFFFF) : -1; if (e instanceof ItemEntity) return w.przedmioty ? 0x6FD3FF : -1; if (!(e instanceof LivingEntity) || e instanceof ArmorStand) return -1;
		return e instanceof Enemy ? w.moby ? kolor(w.kWrogie, 0xFF5A5A) : -1 : w.spokojne ? kolor(w.kSpokojne, 0x7CE07C) : -1;
	}
	private static int kolor(int nr, int zwykly) { return (nr < 0 ? zwykly : Ustawienia.kolor(nr)) & 0xFFFFFF; }
	/** Kolor sylwetki widocznej przez ściany albo -1. Rysuje ją sama gra, tak jak przy strzale widmowym. */
	public static int sylwetka(Entity e) { Minecraft mc = Minecraft.getInstance(); if (!Co.ESP.wl || w.styl != 0 || mc.player == null || e == mc.player && !wolna || e.level() != mc.level) return -1; double d = e.distanceTo(mc.player); return d > w.zasieg || fala(odEsp, d) < .5f ? -1 : kolorBytu(e); }

	// Rudy świecące w zwykłym świecie: przeszukujemy okolicę po kawałku, najwyżej 1,5 ms na tick.
	private static final java.util.Map<Long, long[]> rudy = new java.util.HashMap<>(); private static final java.util.ArrayDeque<long[]> kolejka = new java.util.ArrayDeque<>();
	/** Miejsce, ruda i to, które ścianki oraz krawędzie nie stykają się z taką samą rudą. */
	private record Zyla(int x, int y, int z, Ruda r, int scianki, int krawedzie, double d) { }
	private static List<Zyla> rys = List.of(); private static java.util.Map<Block, Ruda> ktora = java.util.Map.of();
	private static void szukajRud(Minecraft mc, LocalPlayer p) {
		int cx = p.getBlockX() >> 4, cz = p.getBlockZ() >> 4, cy = p.getBlockY() >> 4, r = (w.zasiegRud + 15) >> 4; long koniec = System.nanoTime() + 1_500_000;
		if (kolejka.isEmpty()) { rudy.keySet().removeIf(k -> Math.abs(net.minecraft.core.SectionPos.x(k) - cx) > r + 1 || Math.abs(net.minecraft.core.SectionPos.z(k) - cz) > r + 1); List<long[]> l = new ArrayList<>(); for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = -r; y <= r; y++) l.add(new long[]{cx + x, cy + y, cz + z, x * x + y * y + z * z}); l.sort((a, b) -> Long.compare(a[3], b[3])); kolejka.addAll(l); }
		while (!kolejka.isEmpty() && System.nanoTime() < koniec) {
			long[] q = kolejka.poll(); int sx = (int) q[0], sy = (int) q[1], sz = (int) q[2]; long klucz = net.minecraft.core.SectionPos.asLong(sx, sy, sz); var c = mc.level.getChunkSource().getChunkNow(sx, sz); int nr = mc.level.getSectionIndexFromSectionY(sy);
			if (c == null || nr < 0 || nr >= c.getSectionsCount()) { rudy.remove(klucz); continue; } var s = c.getSection(nr); if (s.hasOnlyAir() || !s.maybeHas(b -> ktora.containsKey(b.getBlock()))) { rudy.remove(klucz); continue; }
			long[] n = new long[64]; int ile = 0; for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) if (ktora.containsKey(s.getBlockState(x, y, z).getBlock())) { if (ile == n.length) n = java.util.Arrays.copyOf(n, ile * 2); n[ile++] = BlockPos.asLong((sx << 4) + x, (sy << 4) + y, (sz << 4) + z); }
			if (ile == 0) rudy.remove(klucz); else rudy.put(klucz, java.util.Arrays.copyOf(n, ile));
		}
	}
	private static final int[][] STRONY = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
	private static void wybierzRudy(LocalPlayer p) {
		List<double[]> l = new ArrayList<>(); List<Long> m = new ArrayList<>(); double zas = w.zasiegRud * (double) w.zasiegRud, px = p.getX(), py = p.getEyeY(), pz = p.getZ();
		for (long[] t : rudy.values()) for (long b : t) { double dx = BlockPos.getX(b) + .5 - px, dy = BlockPos.getY(b) + .5 - py, dz = BlockPos.getZ(b) + .5 - pz, d = dx * dx + dy * dy + dz * dz; if (d < zas) { l.add(new double[]{d, m.size()}); m.add(b); } }
		l.sort((a, b) -> Double.compare(a[0], b[0])); List<Zyla> n = new ArrayList<>(); BlockPos.MutableBlockPos poz = new BlockPos.MutableBlockPos();
		for (double[] q : l) {
			if (n.size() >= 500) break; long b = m.get((int) q[1]); int x = BlockPos.getX(b), y = BlockPos.getY(b), z = BlockPos.getZ(b); Ruda r = ktora.get(p.level().getBlockState(poz.set(x, y, z)).getBlock()); if (r == null) continue; int sc = 0, kr = 0;
			for (int f = 0; f < 6; f++) { int[] a = STRONY[f]; if (taka(p, poz, x + a[0], y + a[1], z + a[2], r)) continue; sc |= 1 << f; int o = f / 2; for (int e = 0; e < 4; e++) { int[] k = STRONY[(o * 2 + 2 + e) % 6]; if (!taka(p, poz, x + k[0], y + k[1], z + k[2], r) || taka(p, poz, x + k[0] + a[0], y + k[1] + a[1], z + k[2] + a[2], r)) kr |= 1 << (f * 4 + e); } }
			if (sc != 0) n.add(new Zyla(x, y, z, r, sc, kr, Math.sqrt(q[0])));
		}
		java.util.Collections.reverse(n); rys = n;
	}
	private static boolean taka(LocalPlayer p, BlockPos.MutableBlockPos m, int x, int y, int z, Ruda r) { return ktora.get(p.level().getBlockState(m.set(x, y, z)).getBlock()) == r; }

	/** Przelicza miejsce w świecie na piksele ekranu. */
	private static final class Oko {
		final double ox, oy, oz, fx, fy, fz, rx, rz, ux, uy, uz, f; final int w, h;
		Oko(Minecraft mc, KameraMixin k) { Vec3 o = k.fhclient$miejsce(); ox = o.x; oy = o.y; oz = o.z; double yaw = Math.toRadians(k.fhclient$obrot()), pit = Math.toRadians(k.fhclient$pochylenie()); w = mc.getWindow().getWidth(); h = mc.getWindow().getHeight(); f = h / 2.0 / Math.tan(Math.toRadians(Punkty.fov) / 2); fx = -Math.sin(yaw) * Math.cos(pit); fy = -Math.sin(pit); fz = Math.cos(yaw) * Math.cos(pit); rx = -Math.cos(yaw); rz = -Math.sin(yaw); ux = -rz * fy; uy = rz * fx - rx * fz; uz = rx * fy; }
		double[] rzut(double x, double y, double z) { return Punkty.rzut(x - ox, y - oy, z - oz, fx, fy, fz, rx, rz, ux, uy, uz, f, w, h); }
		/** Osiem rogów pudełka albo null, gdy nie ma go na ekranie. */
		double[][] rogi(double x0, double y0, double z0, double x1, double y1, double z1) { double[][] s = new double[8][]; double a = 1e9, b = 1e9, c = -1e9, d = -1e9; for (int i = 0; i < 8; i++) { double[] q = s[i] = rzut((i & 1) == 0 ? x0 : x1, (i & 2) == 0 ? y0 : y1, (i & 4) == 0 ? z0 : z1); if (q[2] < .08) return null; a = Math.min(a, q[0]); c = Math.max(c, q[0]); b = Math.min(b, q[1]); d = Math.max(d, q[1]); } return c < 0 || d < 0 || a > w || b > h ? null : s; }
	}
	/** Rogi każdej ścianki po kolei i to, z którą stroną z STRONY styka się krawędź między rogiem i a i+1. */
	private static final int[][] ROGI = {{1, 3, 7, 5}, {0, 2, 6, 4}, {2, 3, 7, 6}, {0, 1, 5, 4}, {4, 5, 7, 6}, {0, 1, 3, 2}}, BOKI = {{5, 2, 4, 3}, {5, 2, 4, 3}, {5, 0, 4, 1}, {5, 0, 4, 1}, {3, 0, 2, 1}, {3, 0, 2, 1}};
	private static void pudelko(Oko o, double x0, double y0, double z0, double x1, double y1, double z1, int kol, int scianki, int krawedzie, float wid, boolean szklo, boolean ramka, double gr) {
		double[][] s = o.rogi(x0, y0, z0, x1, y1, z1); if (s == null) return; boolean[] widac = {o.ox > x1, o.ox < x0, o.oy > y1, o.oy < y0, o.oz > z1, o.oz < z0}; int fill = Math.round(wid * w.szklo * 2.55f) << 24 | kol, blask = Math.round(wid * w.szklo * 1.1f) << 24 | 0xFFFFFF, linia = Math.round(wid * 255) << 24 | kol, cien = Math.round(wid * 150) << 24;
		if (szklo) for (int f = 0; f < 6; f++) if (widac[f] && (scianki >> f & 1) != 0) { double[] a = s[ROGI[f][0]], b = s[ROGI[f][1]], c = s[ROGI[f][2]], d = s[ROGI[f][3]]; P.scianka(a[0], a[1], b[0], b[1], c[0], c[1], d[0], d[1], fill); P.scianka(m(a, b, .12), n(a, b, .12), m(a, b, .34), n(a, b, .34), m(a, d, .34), n(a, d, .34), m(a, d, .12), n(a, d, .12), blask); }
		if (ramka) for (int przebieg = 0; przebieg < 2; przebieg++) for (int f = 0; f < 6; f++) if (widac[f] && (scianki >> f & 1) != 0) for (int i = 0; i < 4; i++) { int bok = BOKI[f][i], e = Math.floorMod(bok - (f / 2 * 2 + 2), 6); if ((krawedzie >> (f * 4 + e) & 1) == 0 || widac[bok] && (scianki >> bok & 1) != 0 && bok < f) continue; double[] a = s[ROGI[f][i]], b = s[ROGI[f][(i + 1) % 4]]; P.linia(a[0], a[1], b[0], b[1], przebieg == 0 ? gr * 2 + 1 : gr, przebieg == 0 ? cien : linia); }
	}
	private static double m(double[] a, double[] b, double t) { return a[0] + (b[0] - a[0]) * t; }
	private static double n(double[] a, double[] b, double t) { return a[1] + (b[1] - a[1]) * t; }

	private record Cel(double x, double y, double z, double sz, double wys, int kolor, String nazwa, double d, boolean skrzynia) { }
	private static final Plotno P = new Plotno();
	/** Rudy, ramki i napisy na tle świata. Liczymy, gdzie na ekranie wypadają, więc widać je przez ściany. */
	static void rysuj(GuiGraphics g, Minecraft mc) {
		if (!rysuje() || mc.player == null || mc.level == null) return; var kam = mc.gameRenderer.getMainCamera(); float cz = kam.getPartialTickTime(); KameraMixin k = (KameraMixin) kam; Oko o = new Oko(mc, k); int j = Rys.piksele(mc); double gr = w.grubosc * Math.max(1, j) * .6;
		P.czysc(); P.miejsce(0, 0, (float) (1 / (double) mc.getWindow().getGuiScale())); List<Object[]> napisy = new ArrayList<>();
		if (swieca()) { float puls = w.puls ? .75f + .25f * (float) Math.sin(Zegar.ms() / 260.0) : 1; for (Zyla q : rys) { float a = fala(odRud, q.d) * puls * (float) Math.min(1, (w.zasiegRud - q.d) / 6 + .15); if (a > .02f) pudelko(o, q.x, q.y, q.z, q.x + 1, q.y + 1, q.z + 1, q.r.kolor, q.scianki, q.krawedzie, a, w.rudaStyl != 1, w.rudaStyl != 2, Math.max(1, gr * Math.min(1, 9 / Math.max(1, q.d)))); } }
		if (Co.ESP.wl) {
			List<Cel> l = new ArrayList<>();
			for (Entity e : mc.level.entitiesForRendering()) { if (e == mc.player && !wolna || e.isRemoved()) continue; int kol = kolorBytu(e); if (kol < 0) continue; Vec3 m = e.getPosition(cz); double d = Math.sqrt(m.distanceToSqr(o.ox, o.oy, o.oz)); if (d <= w.zasieg) l.add(new Cel(m.x, m.y, m.z, e.getBbWidth() / 2 + .03, e.getBbHeight() + .05, kol, e instanceof ItemEntity q ? q.getItem().getHoverName().getString() : e.getName().getString(), d, false)); }
			if (w.skrzynie) for (BlockPos b : skrzynie) { double d = Math.sqrt(b.distToCenterSqr(o.ox, o.oy, o.oz)); if (d <= w.zasieg) l.add(new Cel(b.getX() + .5, b.getY(), b.getZ() + .5, .45, .9, kolor(w.kSkrzynie, 0xFFC94D), mc.level.getBlockState(b).getBlock().getName().getString(), d, true)); }
			l.sort((a, b) -> Double.compare(a.d, b.d)); if (l.size() > 250) l = l.subList(0, 250); int linii = 0;
			for (int nr = l.size() - 1; nr >= 0; nr--) {
				Cel c = l.get(nr); float wid = fala(odEsp, c.d); if (wid < .02f) continue; double[][] s = o.rogi(c.x - c.sz, c.y, c.z - c.sz, c.x + c.sz, c.y + c.wys, c.z + c.sz); if (s == null) continue; int kol = Math.round(wid * 255) << 24 | c.kolor, st = w.styl == 0 && c.skrzynia ? 1 : w.styl;
				double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9; for (double[] q : s) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); y0 = Math.min(y0, q[1]); y1 = Math.max(y1, q[1]); }
				if (st == 1 || st == 2) pudelko(o, c.x - c.sz, c.y, c.z - c.sz, c.x + c.sz, c.y + c.wys, c.z + c.sz, c.kolor, 63, 0xFFFFFF, wid, st == 1, true, gr);
				else if (st == 3) { P.scianka(x0, y0, x0, y1, x1, y1, x1, y0, Math.round(wid * w.szklo * 1.2f) << 24 | c.kolor); P.linia(x0, y0, x1, y0, gr, kol); P.linia(x0, y1, x1, y1, gr, kol); P.linia(x0, y0, x0, y1, gr, kol); P.linia(x1, y0, x1, y1, gr, kol); }
				else if (st == 4) { double dx = (x1 - x0) * .25, dy = (y1 - y0) * .25; for (int i = 0; i < 4; i++) { double x = (i & 1) == 0 ? x0 : x1, y = (i & 2) == 0 ? y0 : y1; P.linia(x, y, x + ((i & 1) == 0 ? dx : -dx), y, gr, kol); P.linia(x, y, x, y + ((i & 2) == 0 ? dy : -dy), gr, kol); } }
				if (w.linie && linii++ < 60) P.linia(o.w / 2.0, o.h, (x0 + x1) / 2, y1, Math.max(1, gr * .7), Math.round(wid * 170) << 24 | c.kolor);
				if (w.napisy && nr < 40 && wid > .5f) napisy.add(new Object[]{c.nazwa + "  " + (int) c.d + " m", (int) ((x0 + x1) / 2 / j), (int) (y0 / j) - 8, kol});
			}
		}
		P.rysuj(g, mc); if (napisy.isEmpty()) return; Rys r = Rys.start(g, mc); for (Object[] n : napisy) Punkty.cien(r, (String) n[0], (int) n[1], (int) n[2], (int) n[3], "tekst"); r.koniec();
	}

	// ---------- kody ----------
	private static HttpResponse<String> zapytaj(String zapytanie, JsonObject o) throws Exception {
		HttpResponse<String> r = null; for (String u : USLUGI) { var b = HttpRequest.newBuilder(URI.create(u + zapytanie)).timeout(Duration.ofSeconds(20)); if (o != null) b.header("Content-Type", "application/json").PUT(HttpRequest.BodyPublishers.ofString(o.toString())); r = SIEC.send(b.build(), HttpResponse.BodyHandlers.ofString()); if (r.statusCode() != 404 && r.statusCode() != 405) break; } return r;
	}
	/** Ban i aktywny kod zna tylko usługa FH Client. Bez internetu gra działa normalnie, a cheaty zostają wyłączone. */
	private static void sprawdz(Minecraft mc) {
		String id = mc.getUser().getProfileId().toString().replace("-", "");
		Modrinth.PRACA.execute(() -> { try { HttpResponse<String> r = zapytaj("?uuid=" + id, null); if (r.statusCode() != 200) return; JsonObject d = JsonParser.parseString(r.body()).getAsJsonObject(); boolean a = d.get("aktywny").getAsBoolean(); String b = d.has("ban") && !d.get("ban").isJsonNull() ? d.get("ban").getAsString() : null; mc.execute(() -> { ban = b; if (b != null || !a) { wylacz(mc); aktywny = false; } else if (w.klucz.isEmpty()) wejdz(mc, ""); else aktywny = true; zmiana.run(); }); } catch (Exception e) { FHClient.LOG.info("Nie sprawdzono kodu: {}", e.toString()); } });
	}
	static void aktywuj(Minecraft mc, String kod) { String k = kod.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", ""); if (k.length() != 24) { stan = t("Kod ma dokładnie 24 znaki. Skopiuj go cały", "The code has exactly 24 characters. Copy all of it"); zmiana.run(); return; } stan = t("Sprawdzam kod…", "Checking the code…"); zmiana.run(); wejdz(mc, k); }
	/** Mojang potwierdza nick tak samo jak przy wejściu na serwer. Żadne hasło ani token nie trafia do FH Client. */
	private static void wejdz(Minecraft mc, String kod) {
		Modrinth.PRACA.execute(() -> {
			String s; String klucz = null;
			try {
				String m = new BigInteger(160, new SecureRandom()).toString(16); try { Glowa.sesja(mc).joinServer(mc.getUser().getProfileId(), mc.getUser().getAccessToken(), m); } catch (Exception e) { throw new IllegalStateException(t("Mojang nie potwierdził konta. Uruchom grę z konta premium.", "Mojang could not confirm the account. Use a premium account.")); }
				JsonObject o = new JsonObject(); o.addProperty("co", "wejdz"); o.addProperty("nick", mc.getUser().getName()); o.addProperty("mojang", m); o.addProperty("kod", kod); HttpResponse<String> r = zapytaj("", o); JsonObject d = JsonParser.parseString(r.body()).getAsJsonObject();
				if (r.statusCode() == 200) { klucz = d.get("klucz").getAsString(); s = ""; } else s = d.has("blad") ? d.get("blad").getAsString() : t("Kod nie działa", "The code does not work");
			} catch (IllegalStateException e) { s = e.getMessage(); } catch (Exception e) { FHClient.LOG.warn("Kod: {}", e.toString()); s = t("Usługa kodów teraz nie odpowiada. Spróbuj za chwilę.", "The code service is not responding. Try again soon."); }
			String q = s, z = klucz; mc.execute(() -> { stan = q; if (z != null) { w.klucz = z; aktywny = true; zapisz(); } zmiana.run(); });
		});
	}
	/** Próba na obcym serwerze: nick, adres serwera i nazwa cheatu trafiają do administracji, o czym gracz wie z zakładki. Raz na serwer i cheat. */
	private static void alarm(Minecraft mc, Co c) {
		ServerData d = mc.getCurrentServer(); String s = d == null ? "?" : d.ip; if (!ZGLOSZONE.add(s + c)) return;
		JsonObject o = new JsonObject(); o.addProperty("co", "alarm"); o.addProperty("uuid", mc.getUser().getProfileId().toString().replace("-", "")); o.addProperty("klucz", w.klucz); o.addProperty("serwer", s); o.addProperty("cheat", c.pl); o.addProperty("mc", Nazwy.wersja());
		Modrinth.PRACA.execute(() -> { try { zapytaj("", o); } catch (Exception e) { FHClient.LOG.info("Nie wysłano zgłoszenia: {}", e.toString()); } });
	}
	private static void zamknij(Minecraft mc) { if (mc.getOverlay() != null) return; wylacz(mc); if (mc.level != null && mc.getConnection() != null) mc.getConnection().getConnection().disconnect(Component.literal("FH Client: ban")); mc.setScreen(new AlertScreen(mc::stop, Component.literal(t("Masz bana na FH Client", "You are banned from FH Client")), Component.literal(ban + "\n\n" + t("Odwołasz się w tickecie na naszym Discordzie: ", "Appeal in a ticket on our Discord: ") + Pomoc.DISCORD), Component.literal(t("Zamknij grę", "Close the game")), false)); }
}
