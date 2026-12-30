package app.fhclient;

import java.time.LocalTime;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.util.Mth;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Lista wszystkich elementów HUD-u. */
final class Moduly {
	private static final DateTimeFormatter GODZINA = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd.MM.yyyy");
	private static final EquipmentSlot[] ZBROJA = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
	private static final Item[] ZAPASY = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL, Items.ARROW};
	private static final String[] STRONY = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

	static final List<Modul> WSZYSTKIE = List.of(
		new Modul("fps", Ikony.GAUGE, "FPS", "FPS", false, true, .005f, .01f, mc -> List.of(Ustawienia.u.podbity ? Math.round(mc.getFps() * 1.4f) + "\tFPS+" : Ustawienia.u.szczyt && Staty.szczyt > 0 ? Staty.szczyt + "\tFPS max" : mc.getFps() + "\tFPS")),
		new Modul("minfps", Ikony.GAUGE, "Najniższe FPS (1% klatek)", "1% low FPS", false, false, .22f, .01f, mc -> Staty.dolek == 0 ? List.of() : List.of(Staty.dolek + "\tFPS min")),
		new Modul("ping", Ikony.WIFI_HIGH, "Ping", "Ping", false, true, .005f, .07f, mc -> { int p = ping(mc); return p < 0 ? List.of() : List.of(p + "\tms"); }),
		new Modul("xyz", Ikony.MAP_PIN, "Koordynaty", "Coordinates", false, false, .005f, .13f, mc -> gracz(mc, p -> String.format(Locale.ROOT, "%d  %d  %d\tXYZ", p.getBlockX(), p.getBlockY(), p.getBlockZ()))),
		new Kompas(),
		new Modul("kierunek", Ikony.COMPASS, "Kierunek", "Direction", false, false, .22f, .13f, mc -> gracz(mc, p -> switch (p.getDirection()) { case NORTH -> Ustawienia.t("Północ\t-Z", "North\t-Z"); case SOUTH -> Ustawienia.t("Południe\t+Z", "South\t+Z"); case WEST -> Ustawienia.t("Zachód\t-X", "West\t-X"); default -> Ustawienia.t("Wschód\t+X", "East\t+X"); })),
		new Modul("nether", Ikony.DOOR_OPEN, "Koordynaty w Netherze", "Nether coordinates", false, false, .22f, .07f, mc -> gracz(mc, p -> { boolean n = mc.level.dimension() == net.minecraft.world.level.Level.NETHER; return (n ? p.getBlockX() * 8 : Math.floorDiv(p.getBlockX(), 8)) + "  " + (n ? p.getBlockZ() * 8 : Math.floorDiv(p.getBlockZ(), 8)) + (n ? Ustawienia.t("\tświat", "\toverworld") : "\tNether"); })),
		new Modul("chunk", Ikony.SQUARES_FOUR, "Chunk", "Chunk", false, false, .22f, .19f, mc -> gracz(mc, p -> (p.getBlockX() >> 4) + "  " + (p.getBlockZ() >> 4) + "\tchunk")),
		new Modul("nasycenie", Ikony.PACKAGE, "Nasycenie", "Saturation", false, false, .5f, .86f, mc -> gracz(mc, p -> String.format(Locale.ROOT, "%.1f", p.getFoodData().getSaturationLevel()) + Ustawienia.t("\tnasycenie", "\tsaturation"))),
		new Modul("poziom", Ikony.SPARKLE, "Poziom doświadczenia", "Experience level", false, false, .5f, .8f, mc -> gracz(mc, p -> p.experienceLevel + "\tlvl, " + Math.round(p.experienceProgress * 100) + "%")),
		new Modul("sesja", Ikony.TIMER, "Czas sesji", "Session time", false, false, .005f, .19f, mc -> { long s = (System.currentTimeMillis() - Staty.START) / 1000; return List.of(String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)); }),
		new Modul("zegar", Ikony.CLOCK, "Zegar", "Clock", false, false, .995f, .01f, mc -> List.of(LocalTime.now().format(GODZINA))),
		new Modul("dzien", Ikony.SUN, "Dzień w świecie", "World day", false, false, .995f, .07f, mc -> mc.level == null ? List.of() : List.of(FHClient.prawdziwa / 24000 + Ustawienia.t("\tdzień", "\tday"))),
		new Modul("predkosc", Ikony.PERSON_SIMPLE_RUN, "Prędkość", "Speed", false, false, .005f, .25f, mc -> gracz(mc, p -> String.format(Locale.ROOT, "%.1f\tm/s", Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 20))),
		new Modul("ram", Ikony.MEMORY, "Pamięć RAM", "Memory", false, false, .995f, .13f, mc -> { Runtime r = Runtime.getRuntime(); return List.of((r.totalMemory() - r.freeMemory()) * 100 / r.maxMemory() + "%\tRAM"); }),
		new Modul("serwer", Ikony.HARD_DRIVES, "Adres serwera", "Server address", false, false, .995f, .19f, mc -> mc.getCurrentServer() == null ? List.of() : List.of(mc.getCurrentServer().ip)),
		new Modul("biom", Ikony.TREE, "Biom", "Biome", false, false, .005f, .37f, mc -> gracz(mc, p -> biom(mc, p))),
		new Modul("kat", Ikony.ANGLE, "Kąt patrzenia", "View angle", false, false, .005f, .43f, mc -> gracz(mc, p -> String.format(Locale.ROOT, "%.1f / %.1f", Mth.wrapDegrees(p.getYRot()), p.getXRot()))),
		new Modul("blok", Ikony.CUBE, "Blok przed tobą", "Block in front", false, false, .5f, .1f, mc -> mc.level != null && mc.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK ? List.of(mc.level.getBlockState(b.getBlockPos()).getBlock().getName().getString()) : List.of()),
		new Modul("swiatlo", Ikony.LIGHTBULB, "Poziom światła", "Light level", false, false, .995f, .25f, mc -> gracz(mc, p -> mc.level.getMaxLocalRawBrightness(p.blockPosition()) + Ustawienia.t("\tświatło", "\tlight"))),
		new Modul("gracze", Ikony.USERS, "Gracze online", "Players online", false, false, .995f, .31f, mc -> mc.getConnection() == null ? List.of() : List.of(mc.getConnection().getOnlinePlayers().size() + "\tonline")),
		new Modul("miejsce", Ikony.BACKPACK, "Wolne miejsce w ekwipunku", "Free inventory slots", false, false, .995f, .37f, mc -> gracz(mc, p -> { int n = 0; for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) n++; return n + Ustawienia.t("\twolne", "\tfree"); })),
		new Modul("data", Ikony.CALENDAR_BLANK, "Data", "Date", false, false, .995f, .43f, mc -> List.of(LocalDate.now().format(DATA))),
		new Postac(),
		new Modul("efekty", Ikony.FLASK, "Efekty mikstur", "Potion effects", false, true, .995f, .5f, Moduly::efekty),
		new Przedmioty("zbroja", Ikony.SHIELD, "Zbroja i broń", "Armor and weapon", true, .995f, .98f) {
			@Override void zbierz(LocalPlayer p) { for (EquipmentSlot s : ZBROJA) { ItemStack i = p.getItemBySlot(s); if (!i.isEmpty() && i.isDamageableItem()) dodaj(i, (i.getMaxDamage() - i.getDamageValue()) * 100 / i.getMaxDamage() + "%"); } }
		},
		new Przedmioty("zapasy", Ikony.PACKAGE, "Zapasy (totemy, jabłka, perły)", "Supplies (totems, apples, pearls)", false, .005f, .98f) {
			@Override void zbierz(LocalPlayer p) {
				int[] n = new int[ZAPASY.length]; var inv = p.getInventory();
				for (int i = 0; i < inv.getContainerSize(); i++) { ItemStack s = inv.getItem(i); for (int j = 0; j < n.length; j++) if (s.is(ZAPASY[j])) n[j] += s.getCount(); }
				for (int j = 0; j < n.length; j++) if (n[j] > 0) dodaj(new ItemStack(ZAPASY[j]), String.valueOf(n[j]));
			}
		},
		new Klawisze(),
		new Modul("cps", Ikony.MOUSE_SIMPLE, "CPS", "CPS", true, true, .005f, .31f, mc -> List.of(Staty.cps(0) + " : " + Staty.cps(1) + "\tCPS")),
		new Modul("najcps", Ikony.MOUSE_SIMPLE, "Rekord CPS", "Best CPS", true, false, .22f, .31f, mc -> Staty.najCps == 0 ? List.of() : List.of(Staty.najCps + Ustawienia.t("\trekord CPS", "\tbest CPS"))),
		new Modul("celnosc", Ikony.CROSSHAIR, "Celność", "Accuracy", true, false, .22f, .37f, mc -> Staty.celne + Staty.pudla == 0 ? List.of() : List.of(Staty.celnosc() + Ustawienia.t("%\tcelność", "%\taccuracy"))),
		new Modul("combo", Ikony.LIGHTNING, "Combo", "Combo", true, false, .5f, .62f, mc -> Staty.combo < 2 ? List.of() : List.of(Staty.combo + "\tcombo")),
		new Modul("zasieg", Ikony.RULER, "Zasięg ostatniego ciosu", "Last hit reach", true, false, .5f, .68f, mc -> Staty.zasieg == 0 ? List.of() : List.of(String.format(Locale.ROOT, "%.2f\tm", Staty.zasieg))),
		new Modul("cios", Ikony.SWORD, "Naładowanie ciosu", "Attack charge", true, false, .5f, .56f, mc -> { float a = mc.player == null ? 1 : mc.player.getAttackStrengthScale(0); return a >= 1 ? List.of() : List.of(Math.round(a * 100) + Ustawienia.t("%\tcios", "%\tcharge")); }),
		new Modul("odnowienie", Ikony.HOURGLASS_MEDIUM, "Odnowienie przedmiotu", "Item cooldown", true, false, .5f, .74f, mc -> {
			if (mc.player == null) return List.of();
			float a = Math.max(Przerwa.ile(mc.player, mc.player.getMainHandItem()), Przerwa.ile(mc.player, mc.player.getOffhandItem()));
			return a <= 0 ? List.of() : List.of(Math.round(a * 100) + Ustawienia.t("%\tprzerwa", "%\tcooldown"));
		}),
		new Minimapa(),
		new Modul("punkt", Ikony.PUSH_PIN, "Najbliższy punkt", "Nearest point", false, false, .995f, .49f, mc -> { Punkty.Punkt n = null; if (mc.player != null) for (Punkty.Punkt p : Punkty.tutaj()) if (p.wl && (n == null || Punkty.metry(mc, p) < Punkty.metry(mc, n))) n = p; return n == null ? List.of() : List.of((n.nazwa.isEmpty() ? Ustawienia.t("Punkt", "Point") : n.nazwa) + "\t" + Punkty.metry(mc, n) + " m"); }),
		new Modul("smierc", Ikony.SKULL, "Miejsce ostatniej śmierci", "Last death", false, false, .995f, .55f, mc -> Nowe.smierc.isEmpty() ? List.of() : List.of(Nowe.smierc + Ustawienia.t("\tśmierć", "\tdeath"))),
		new Modul("podniesione", Ikony.DOWNLOAD_SIMPLE, "Podniesione przedmioty", "Picked up items", false, false, .995f, .7f, mc -> Nowe.dziennik()),
		new Modul("godzina", Ikony.HOURGLASS_MEDIUM, "Godzina w świecie", "World time", false, false, .22f, .25f, mc -> { long t = FHClient.prawdziwa % 24000; return mc.level == null ? List.of() : List.of(String.format("%02d:%02d", (t / 1000 + 6) % 24, t % 1000 * 60 / 1000) + Ustawienia.t("\tw świecie", "\tin world")); }),
		new Modul("noc", Ikony.MOON, "Ile do nocy lub ranka", "Time to night or morning", false, false, .22f, .43f, mc -> { long t = FHClient.prawdziwa % 24000; boolean d = t < 12542 || t > 23460; long s = ((d ? 12542 : 23460) - t + 24000) % 24000 / 20; return mc.level == null ? List.of() : List.of(String.format("%d:%02d", s / 60, s % 60) + (d ? Ustawienia.t("\tdo nocy", "\tto night") : Ustawienia.t("\tdo ranka", "\tto morning"))); }),
		new Modul("ksiezyc", Ikony.STAR, "Faza księżyca", "Moon phase", false, false, .22f, .49f, mc -> { int f = (int) (FHClient.prawdziwa / 24000 % 8); return mc.level == null ? List.of() : List.of(Ustawienia.t(f == 0 ? "Pełnia" : f == 4 ? "Nów" : f < 4 ? "Księżyc maleje" : "Księżyc rośnie", f == 0 ? "Full moon" : f == 4 ? "New moon" : f < 4 ? "Waning moon" : "Waxing moon")); }),
		new Modul("pogoda", Ikony.CLOUD_RAIN, "Pogoda", "Weather", false, false, .22f, .55f, mc -> mc.level == null ? List.of() : List.of(mc.level.getLevelData().isThundering() ? Ustawienia.t("Burza", "Thunder") : mc.level.getLevelData().isRaining() ? Ustawienia.t("Pada", "Raining") : Ustawienia.t("Bezchmurnie", "Clear"))),
		new Modul("czasgry", Ikony.CROWN, "Czas w FH Client", "Time in FH Client", false, false, .22f, .61f, mc -> List.of(Czas.opis(Czas.razem()) + "\tFH")),
		new Modul("stoper", Ikony.TIMER, "Stoper (klawisz w sterowaniu)", "Stopwatch (bind in controls)", false, false, .22f, .67f, mc -> { long s = FHClient.stoperMa + (FHClient.stoperOd < 0 ? 0 : System.currentTimeMillis() - FHClient.stoperOd); return List.of(String.format("%d:%02d.%d", s / 60000, s / 1000 % 60, s / 100 % 10) + Ustawienia.t("\tstoper", "\ttimer")); }),
		new Modul("elytra", Ikony.WIND, "Lot na elytrze", "Elytra flight", false, false, .5f, .44f, mc -> gracz(mc, p -> { ItemStack e = p.getItemBySlot(EquipmentSlot.CHEST); return !p.isFallFlying() ? "" : String.format(Locale.ROOT, "%.0f m/s\t%s%%", p.getDeltaMovement().length() * 20, e.isDamageableItem() ? (e.getMaxDamage() - e.getDamageValue()) * 100 / e.getMaxDamage() : 100); })),
		new Modul("pion", Ikony.ARROWS_OUT_CARDINAL, "Prędkość w pionie", "Vertical speed", false, false, .22f, .73f, mc -> gracz(mc, p -> String.format(Locale.ROOT, "%+.1f", (p.getY() - p.yo) * 20) + Ustawienia.t("\tm/s w pionie", "\tm/s up"))),
		new Modul("upadek", Ikony.WARNING, "Wysokość upadku", "Fall height", false, false, .5f, .38f, mc -> gracz(mc, p -> p.fallDistance < 3 || p.isFallFlying() ? "" : Math.round(p.fallDistance) + Ustawienia.t("\tbloków w dół", "\tblocks fallen"))),
		new Modul("narzedzie", Ikony.WARNING, "Ostrzeżenie: narzędzie się psuje", "Warning: tool breaking", false, true, .5f, .78f, mc -> gracz(mc, p -> { ItemStack s = p.getMainHandItem(); int z = s.getMaxDamage() - s.getDamageValue(); return !s.isDamageableItem() || z * 10 > s.getMaxDamage() ? "" : Ustawienia.t("Zaraz się zepsuje\t", "About to break\t") + z; })),
		new Modul("hp", Ikony.HEART, "Zdrowie liczbą", "Health number", true, false, .4f, .86f, mc -> gracz(mc, p -> String.format(Locale.ROOT, "%.0f / %.0f\tHP", p.getHealth() + p.getAbsorptionAmount(), p.getMaxHealth()))),
		new Modul("pancerz", Ikony.SHIELD, "Punkty pancerza", "Armor points", true, false, .4f, .8f, mc -> gracz(mc, p -> p.getArmorValue() + Ustawienia.t("\tpancerz", "\tarmor"))),
		new Modul("totemy", Ikony.FIRST_AID_KIT, "Zużyte totemy", "Totems used", true, false, .22f, .79f, mc -> Nowe.totemy == 0 ? List.of() : List.of(Nowe.totemy + Ustawienia.t("\tzużyte totemy", "\ttotems used")))
	);

	/** Minimapa: teren na powierzchni i punkty gracza, bez graczy i mobów. */
	private static final class Minimapa extends Modul {
		Minimapa() { super("mapa", Ikony.MAP_TRIFOLD, "Minimapa (duża mapa: N)", "Minimap (full map: N)", false, false, .995f, .01f, null); w = 100; h = 112; }
		@Override boolean pusty() { return false; }
		@Override boolean osobno() { return true; }
		@Override void odswiez(Minecraft mc, boolean podglad) { }
		@Override void zloz(Plotno p, GuiGraphics g, Minecraft mc, boolean podglad) { }
		@Override void rysuj(GuiGraphics g, Minecraft mc, boolean podglad) {
			if (mc.player == null) return; Rys r = Rys.start(g, mc); double q = (double) mc.getWindow().getGuiScale() / r.p; int x = (int) Math.round(px(g.guiWidth()) * q), y = (int) Math.round(py(g.guiHeight()) * q), a = (int) Math.round(w * skala() * q), z = Math.max(1, Math.min(4, Ustawienia.u.mapaZoom));
			r.g.fill(x, y, x + a, y + a, 0xFF000000 | Ustawienia.TLA[Math.floorMod(Ustawienia.u.kolorTla, Ustawienia.TLA.length)]); r.wytnij(x + 2, y + 2, a - 4, a - 4); if (Mapa.dziala(mc)) Mapa.rysuj(r, x, y, a, a, mc.player.getX(), mc.player.getZ(), z);
			for (Punkty.Punkt p : Punkty.tutaj()) if (p.wl) { int kx = Math.max(x + 7, Math.min(x + a - 7, x + a / 2 + (int) ((p.x + .5 - mc.player.getX()) * z))), ky = Math.max(y + 7, Math.min(y + a - 7, y + a / 2 + (int) ((p.z + .5 - mc.player.getZ()) * z))); r.prost(kx - 5, ky - 5, 10, 10, 3, 0xFF000000); r.prost(kx - 3, ky - 3, 6, 6, 0, Ustawienia.kolor(p.kolor)); }
			Mapa.strzalka(r, x + a / 2, y + a / 2, mc.player.getYRot(), 5); r.koniecWycinka(); int k = u().kolor < 0 ? Ustawienia.kolor(Ustawienia.u.kolorRamki) : kolor(); r.g.fill(x, y, x + a, y + 2, k); r.g.fill(x, y + a - 2, x + a, y + a, k); r.g.fill(x, y, x + 2, y + a, k); r.g.fill(x + a - 2, y, x + a, y + a, k);
			r.prost(x + a / 2 - 8, y - 1, 16, 13, 3, 0xFF000000); r.srodek("N", x + a / 2, y + 6, 0xFFFFFFFF); String s = mc.player.getBlockX() + "  " + mc.player.getBlockY() + "  " + mc.player.getBlockZ(); int sz = r.szerG(s) + 14; r.prost(x + a / 2 - sz / 2, y + a + 3, sz, 17, 4, 0xB4000000); r.srodek(s, x + a / 2, y + a + 11, 0xFFFFFFFF); r.koniec();
		}
	}

	private static List<String> gracz(Minecraft mc, java.util.function.Function<LocalPlayer, String> f) { return mc.player == null || f.apply(mc.player) instanceof String s && s.isEmpty() ? List.of() : List.of(f.apply(mc.player)); }

	/** Klucz biomu czytamy z opisu, bo klasa identyfikatora ma inną nazwę w różnych wersjach gry. */
	private static String biom(Minecraft mc, LocalPlayer p) {
		String s = mc.level.getBiome(p.blockPosition()).unwrapKey().map(Object::toString).orElse(""); int i = s.lastIndexOf(" / ");
		return i < 0 ? "?" : Component.translatable("biome." + s.substring(i + 3, s.length() - 1).replace(':', '.')).getString();
	}

	private static int ping(Minecraft mc) {
		if (mc.player == null || mc.getConnection() == null || mc.isLocalServer()) return -1;
		PlayerInfo i = mc.getConnection().getPlayerInfo(mc.player.getUUID());
		return i == null ? -1 : i.getLatency();
	}

	private static List<String> efekty(Minecraft mc) {
		if (mc.player == null || mc.player.getActiveEffects().isEmpty()) return List.of();
		List<String> l = new ArrayList<>();
		for (MobEffectInstance e : mc.player.getActiveEffects()) {
			int s = e.getDuration() / 20;
			l.add(e.getEffect().value().getDisplayName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "") + "\t" + (e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", s / 60, s % 60)));
		}
		return l;
	}

	/** Twoja postać 3D z aktualnym skinem, zbroją i ruchami. */
	private static final class Postac extends Modul {
		Postac() { super("postac", Ikony.PERSON, "Twoja postać 3D", "Your 3D character", false, false, .16f, .64f, null); w = 40; h = 74; }
		@Override boolean pusty() { return false; }
		@Override boolean osobno() { return true; }
		@Override void odswiez(Minecraft mc, boolean podglad) { }
		@Override void zloz(Plotno p, GuiGraphics g, Minecraft mc, boolean podglad) { }
		@Override void rysuj(GuiGraphics g, Minecraft mc, boolean podglad) {
			if (mc.player == null) return;
			float s = skala(); int x = (int) px(g.guiWidth()), y = (int) py(g.guiHeight()), a = Math.round(w * s), b = Math.round(h * s);
			InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, y, x + a, y + b, Math.max(8, Math.round(30 * s)), .0625f, x + a / 2f + 18, y + b / 2f - 6, mc.player);
		}
	}

	private static final class Kompas extends Modul {
		Kompas() { super("kompas", Ikony.COMPASS, "Kompas", "Compass", false, false, .5f, .01f, null); w = 180; h = 18; }
		@Override boolean pusty() { return Minecraft.getInstance().player == null; }
		@Override void odswiez(Minecraft mc, boolean podglad) { }
		@Override void maluj(Plotno g, Minecraft mc) {
			tlo(g, 0, 0, w, h);
			float yaw = mc.player.getYRot();
			for (int k = 0; k < 360; k += 15) {
				float r = ((k - yaw) % 360 + 540) % 360 - 180; if (Math.abs(r) > 84) continue;
				int x = Math.round(w / 2f + r);
				if (k % 45 == 0) { String s = STRONY[k / 45]; napis(g, mc, s, x - szer(mc, s) / 2, 6, s.length() == 1 ? kolor() : 0xFFAAAAAA); }
				else g.fill(x, 8, x + 1, 13, 0x99FFFFFF);
			}
			g.fill(w / 2, 0, w / 2 + 1, 4, Ustawienia.akcent());
		}
	}

	private static final class Klawisze extends Modul {
		private final float[] sila = new float[6]; private long ost;
		Klawisze() { super("klawisze", Ikony.KEYBOARD, "Klawisze (WASD)", "Keystrokes", true, true, .005f, .64f, null); w = 62; h = 74; }
		@Override boolean pusty() { return false; }
		@Override void odswiez(Minecraft mc, boolean podglad) { }
		@Override void maluj(Plotno g, Minecraft mc) {
			long t = System.currentTimeMillis(); float d = Math.min(1, (t - ost) / 90f); ost = t;
			var o = mc.options;
			klawisz(g, mc, 0, znak(o.keyUp), o.keyUp.isDown(), 21, 0, 20, 20, d); klawisz(g, mc, 1, znak(o.keyLeft), o.keyLeft.isDown(), 0, 21, 20, 20, d);
			klawisz(g, mc, 2, znak(o.keyDown), o.keyDown.isDown(), 21, 21, 20, 20, d); klawisz(g, mc, 3, znak(o.keyRight), o.keyRight.isDown(), 42, 21, 20, 20, d);
			klawisz(g, mc, 4, "LMB", Staty.WCISNIETE[0], 0, 42, 30, 20, d); klawisz(g, mc, 5, "RMB", Staty.WCISNIETE[1], 31, 42, 31, 20, d);
			tlo(g, 0, 63, w, 11); if (o.keyJump.isDown()) g.fill(2, 65, w - 2, 72, Ustawienia.akcent());
			g.fill(20, 68, 42, 69, o.keyJump.isDown() ? 0xFF000000 : Ustawienia.napis());
		}
		private static String znak(KeyMapping k) { String s = k.getTranslatedKeyMessage().getString(); return s.length() > 3 ? s.substring(0, 3) : s.toUpperCase(Locale.ROOT); }
		private void klawisz(Plotno g, Minecraft mc, int i, String s, boolean w, int x, int y, int sz, int wy, float d) {
			sila[i] += ((w ? 1 : 0) - sila[i]) * d;
			tlo(g, x, y, sz, wy); int a = Math.round(sila[i] * 255); if (a > 3) { int k = a << 24 | Ustawienia.akcent() & 0xFFFFFF; g.fill(x + 2, y + 2, x + sz - 2, y + wy - 2, k); };
			napis(g, mc, s, x + (sz - szer(mc, s)) / 2, y + (wy - 7) / 2, sila[i] > .5f ? 0xFF000000 : kolor());
		}
	}

	private abstract static class Przedmioty extends Modul {
		private final List<ItemStack> ikony = new ArrayList<>(); private final List<String> opisy = new ArrayList<>();
		Przedmioty(String id, String ikona, String pl, String en, boolean wl, float x, float y) { super(id, ikona, pl, en, false, wl, x, y, null); }
		abstract void zbierz(LocalPlayer p);
		void dodaj(ItemStack i, String s) { ikony.add(i); opisy.add(s); }
		@Override boolean pusty() { return ikony.isEmpty(); }
		@Override void odswiez(Minecraft mc, boolean podglad) {
			ikony.clear(); opisy.clear(); if (mc.player != null) zbierz(mc.player);
			if (ikony.isEmpty() && podglad) dodaj(new ItemStack(Items.DIAMOND_CHESTPLATE), nazwa());
			w = 0; for (String s : opisy) w = Math.max(w, szer(mc, s) + 29);
			h = ikony.size() * 17 + 5;
		}
		@Override void maluj(Plotno g, Minecraft mc) {
			tlo(g, 0, 0, w, h);
			for (int i = 0; i < ikony.size(); i++) { g.przedmiot(ikony.get(i), 4, 3 + i * 17); napis(g, mc, opisy.get(i), 23, 8 + i * 17, kolor()); }
		}
	}
}
