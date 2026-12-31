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
		DIAMENT("Diamenty", "Diamonds", Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE), SZCZATKI("Starożytne szczątki", "Ancient debris", Blocks.ANCIENT_DEBRIS), SZMARAGD("Szmaragdy", "Emeralds", Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE),
		ZLOTO("Złoto", "Gold", Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE, Blocks.RAW_GOLD_BLOCK), ZELAZO("Żelazo", "Iron", Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.RAW_IRON_BLOCK), REDSTONE("Redstone", "Redstone", Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE),
		LAPIS("Lapis", "Lapis", Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE), WEGIEL("Węgiel", "Coal", Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE), MIEDZ("Miedź", "Copper", Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE, Blocks.RAW_COPPER_BLOCK), KWARC("Kwarc", "Quartz", Blocks.NETHER_QUARTZ_ORE),
		SPAWNER("Spawnery", "Spawners", Blocks.SPAWNER, Blocks.TRIAL_SPAWNER), OBSYDIAN("Obsydian i portale", "Obsidian and portals", Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, Blocks.NETHER_PORTAL, Blocks.END_PORTAL_FRAME), LAWA("Lawa", "Lava", Blocks.LAVA), WODA("Woda", "Water", Blocks.WATER);
		final String pl, en; final Block[] bloki; Ruda(String pl, String en, Block... b) { this.pl = pl; this.en = en; bloki = b; } String nazwa() { return t(pl, en); }
	}
	/** To, co zostaje po wyłączeniu gry. Same cheaty zawsze startują wyłączone. */
	static final class Wybor { String klucz = ""; Set<String> rudy = new HashSet<>(List.of("DIAMENT", "SZCZATKI", "SZMARAGD", "ZLOTO", "ZELAZO")); boolean gracze = true, skrzynie = true, moby = true, przedmioty, napisy = true, linie; int kamera = 3, lot = 2, bieg = 2, skok = 2; }

	private static final String[] USLUGI = {"https://fhclient.netlify.app/kody", "https://agent-6b3476551069194de5d296bc--fhclient.netlify.app/kody"}; private static final HttpClient SIEC = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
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
	static void ruda(Minecraft mc, Ruda r, boolean b) { if (b) w.rudy.add(r.name()); else w.rudy.remove(r.name()); if (xray) { zbierz(); mc.levelRenderer.allChanged(); } }
	static void wylacz(Minecraft mc) { for (Co c : Co.values()) if (c.wl) { c.wl = false; zastosuj(mc, c); } }

	private static void zastosuj(Minecraft mc, Co c) {
		LocalPlayer p = mc.player;
		switch (c) {
			case XRAY -> { zbierz(); xray = c.wl; if (mc.level != null) mc.levelRenderer.allChanged(); }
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
		if (!wolno || p == null) { wylacz(mc); skrzynie = List.of(); miekko = false; return; }
		if (Co.KAMERA.wl) { if (!p.isAlive() || p.level() != swiatKamery) { Co.KAMERA.wl = false; zastosuj(mc, Co.KAMERA); } else { Ruch.stoj(p); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); } }
		if (Co.TOTEM.wl) totem(mc, p);
		if (Co.LOT.wl) { p.getAbilities().mayfly = true; p.getAbilities().setFlyingSpeed(.05f * w.lot); }
		if (Co.BIEG.wl) cecha(p, Attributes.MOVEMENT_SPEED, .1 * (1 + w.bieg * .4)); if (Co.SKOK.wl) cecha(p, Attributes.JUMP_STRENGTH, .42 * (1 + w.skok * .3)); if (Co.SCHODEK.wl) cecha(p, Attributes.STEP_HEIGHT, 1.25);
		miekko = (Co.UPADEK.wl || Co.LOT.wl || Co.SKOK.wl) && p.fallDistance > 1;
		if (Co.ESP.wl && w.skrzynie) { if (tik % 10 == 0) szukajSkrzyn(mc, p); } else if (!skrzynie.isEmpty()) skrzynie = List.of();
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
	private static void zbierz() { Set<Block> n = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()); for (Ruda r : Ruda.values()) if (w.rudy.contains(r.name())) n.addAll(List.of(r.bloki)); widoczne = n; }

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
	static boolean rysuje() { return Co.ESP.wl; }
	private record Cel(double x, double y, double z, double sz, double wys, int kolor, String nazwa, double d) { }
	private static final Plotno P = new Plotno();
	/** Ramki na tle świata: liczymy, gdzie na ekranie wypadają rogi celu, więc widać go przez ściany. */
	static void rysuj(GuiGraphics g, Minecraft mc) {
		if (!Co.ESP.wl || mc.player == null || mc.level == null) return; var kam = mc.gameRenderer.getMainCamera(); float cz = kam.getPartialTickTime(); KameraMixin k = (KameraMixin) kam; Vec3 o = k.fhclient$miejsce(); List<Cel> l = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player && !wolna || e.isRemoved()) continue; int kol; if (e instanceof Player) { if (!w.gracze) continue; kol = 0xFFFFFFFF; } else if (e instanceof ItemEntity) { if (!w.przedmioty) continue; kol = 0xFF6FD3FF; } else if (e instanceof LivingEntity && !(e instanceof ArmorStand)) { if (!w.moby) continue; kol = e instanceof Enemy ? 0xFFFF5A5A : 0xFF7CE07C; } else continue;
			Vec3 m = e.getPosition(cz); l.add(new Cel(m.x, m.y, m.z, e.getBbWidth() / 2, e.getBbHeight(), kol, e instanceof ItemEntity q ? q.getItem().getHoverName().getString() : e.getName().getString(), m.distanceTo(o)));
		}
		if (w.skrzynie) for (BlockPos b : skrzynie) l.add(new Cel(b.getX() + .5, b.getY(), b.getZ() + .5, .45, .9, 0xFFFFC94D, mc.level.getBlockState(b).getBlock().getName().getString(), Math.sqrt(b.distToCenterSqr(o.x, o.y, o.z))));
		if (l.isEmpty()) return; l.sort((a, b) -> Double.compare(a.d, b.d)); if (l.size() > 250) l = l.subList(0, 250);
		double yaw = Math.toRadians(k.fhclient$obrot()), pit = Math.toRadians(k.fhclient$pochylenie()), f = mc.getWindow().getHeight() / 2.0 / Math.tan(Math.toRadians(Punkty.fov) / 2); int sz = mc.getWindow().getWidth(), wy = mc.getWindow().getHeight(), j = Rys.piksele(mc);
		double fx = -Math.sin(yaw) * Math.cos(pit), fy = -Math.sin(pit), fz = Math.cos(yaw) * Math.cos(pit), rx = -Math.cos(yaw), rz = -Math.sin(yaw), ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
		P.czysc(); P.miejsce(0, 0, (float) (1 / (double) mc.getWindow().getGuiScale())); List<Object[]> napisy = new ArrayList<>(); int linii = 0;
		for (Cel c : l) {
			double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9; boolean zle = false;
			for (int i = 0; i < 8 && !zle; i++) { double[] s = Punkty.rzut(c.x + ((i & 1) == 0 ? -c.sz : c.sz) - o.x, c.y + ((i & 2) == 0 ? 0 : c.wys) - o.y, c.z + ((i & 4) == 0 ? -c.sz : c.sz) - o.z, fx, fy, fz, rx, rz, ux, uy, uz, f, sz, wy); if (s[2] < .1) zle = true; x0 = Math.min(x0, s[0]); x1 = Math.max(x1, s[0]); y0 = Math.min(y0, s[1]); y1 = Math.max(y1, s[1]); }
			if (zle || x1 < 0 || y1 < 0 || x0 > sz || y0 > wy) continue; int a = (int) Math.max(-9, x0), b = (int) Math.max(-9, y0), e = (int) Math.min(sz + 9, x1), d = (int) Math.min(wy + 9, y1); if (e - a < 3 * j) { a -= j; e += j; } if (d - b < 3 * j) { b -= j; d += j; }
			P.fill(a - j, b - j, e + j, b, c.kolor); P.fill(a - j, d, e + j, d + j, c.kolor); P.fill(a - j, b, a, d, c.kolor); P.fill(e, b, e + j, d, c.kolor); P.fill(a, b, e, d, c.kolor & 0xFFFFFF | 0x1E000000);
			if (w.linie && linii++ < 30) { double sx = sz / 2.0, sy = wy, tx = (a + e) / 2.0, ty = d, n = Math.max(1, Math.max(Math.abs(tx - sx), Math.abs(ty - sy)) / (3 * j)); for (int i = 0; i < n; i++) { int qx = (int) (sx + (tx - sx) * i / n), qy = (int) (sy + (ty - sy) * i / n); P.fill(qx, qy, qx + j * 2, qy + j * 2, c.kolor & 0xFFFFFF | 0xB0000000); } }
			if (w.napisy && napisy.size() < 40) napisy.add(new Object[]{c.nazwa + "  " + (int) c.d + " m", (a + e) / 2 / j, b / j - 8, c.kolor});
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
	static void aktywuj(Minecraft mc, String kod) { String k = kod.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", ""); if (k.length() != 12) { stan = t("Kod ma 12 znaków, na przykład ABCD-EFGH-2345", "The code has 12 characters, like ABCD-EFGH-2345"); zmiana.run(); return; } stan = t("Sprawdzam kod…", "Checking the code…"); zmiana.run(); wejdz(mc, k); }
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
