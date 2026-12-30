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
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;

/** Lista wszystkich elementów HUD-u. */
final class Moduly {
	private static final DateTimeFormatter GODZINA = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd.MM.yyyy");
	private static final EquipmentSlot[] ZBROJA = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
	private static final Item[] ZAPASY = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL, Items.ARROW};
	private static final String[] STRONY = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

	static final List<Modul> WSZYSTKIE = List.of(
		new Modul("fps", Ikony.GAUGE, "FPS", "FPS", false, true, .005f, .01f, mc -> List.of(Ustawienia.u.podbity ? Math.round(mc.getFps() * Ustawienia.u.mnoznik / 10f) + "\tFPS+" : Ustawienia.u.szczyt && Staty.szczyt > 0 ? Staty.szczyt + "\tFPS max" : mc.getFps() + "\tFPS")),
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
		new Modul("ram", Ikony.MEMORY, "Pamięć RAM", "Memory", false, false, .995f, .13f, mc -> { Runtime r = Runtime.getRuntime(); return List.of((r.totalMemory() - r.freeMemory()) * 100 / r.maxMemory() + "%\tRAM"); }).maks(100),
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
			@Override void zbierz(LocalPlayer p) { for (EquipmentSlot s : ZBROJA) { ItemStack i = p.getItemBySlot(s); if (!i.isEmpty() && i.isDamageableItem()) trwale(i); } }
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
		new Modul("celnosc", Ikony.CROSSHAIR, "Celność", "Accuracy", true, false, .22f, .37f, mc -> Staty.celne + Staty.pudla == 0 ? List.of() : List.of(Staty.celnosc() + Ustawienia.t("%\tcelność", "%\taccuracy"))).maks(100),
		new Modul("combo", Ikony.LIGHTNING, "Combo", "Combo", true, false, .5f, .62f, mc -> Staty.combo < 2 ? List.of() : List.of(Staty.combo + "\tcombo")),
		new Modul("zasieg", Ikony.RULER, "Zasięg ostatniego ciosu", "Last hit reach", true, false, .5f, .68f, mc -> Staty.zasieg == 0 ? List.of() : List.of(String.format(Locale.ROOT, "%.2f\tm", Staty.zasieg))),
		new Modul("cios", Ikony.SWORD, "Naładowanie ciosu", "Attack charge", true, false, .5f, .56f, mc -> { float a = mc.player == null ? 1 : mc.player.getAttackStrengthScale(0); return a >= 1 ? List.of() : List.of(Math.round(a * 100) + Ustawienia.t("%\tcios", "%\tcharge")); }).maks(100),
		new Modul("odnowienie", Ikony.HOURGLASS_MEDIUM, "Odnowienie przedmiotu", "Item cooldown", true, false, .5f, .74f, mc -> {
			if (mc.player == null) return List.of();
			float a = Math.max(Przerwa.ile(mc.player, mc.player.getMainHandItem()), Przerwa.ile(mc.player, mc.player.getOffhandItem()));
			return a <= 0 ? List.of() : List.of(Math.round(a * 100) + Ustawienia.t("%\tprzerwa", "%\tcooldown"));
		}).maks(100),
		new Minimapa(),
		new Modul("punkt", Ikony.PUSH_PIN, "Najbliższy punkt", "Nearest point", false, false, .995f, .62f, mc -> { Punkty.Punkt n = null; if (mc.player != null) for (Punkty.Punkt p : Punkty.tutaj()) if (p.wl && (n == null || Punkty.metry(mc, p) < Punkty.metry(mc, n))) n = p; return n == null ? List.of() : List.of((n.nazwa.isEmpty() ? Ustawienia.t("Punkt", "Point") : n.nazwa) + "\t" + Punkty.metry(mc, n) + " m"); }),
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
		new Modul("narzedzie", Ikony.WARNING, "Psujące się narzędzie", "Breaking tool", false, true, .5f, .7f, mc -> gracz(mc, p -> { ItemStack s = p.getMainHandItem(); int z = s.getMaxDamage() - s.getDamageValue(); return !s.isDamageableItem() || z * 10 > s.getMaxDamage() ? "" : Ustawienia.t("Zaraz się zepsuje\t", "About to break\t") + z; })),
		new Modul("hp", Ikony.HEART, "Zdrowie liczbą", "Health number", true, false, .33f, .86f, mc -> gracz(mc, p -> String.format(Locale.ROOT, "%.0f / %.0f\tHP", p.getHealth() + p.getAbsorptionAmount(), p.getMaxHealth()))).maks(20),
		new Modul("pancerz", Ikony.SHIELD, "Punkty pancerza", "Armor points", true, false, .33f, .8f, mc -> gracz(mc, p -> p.getArmorValue() + Ustawienia.t("\tpancerz", "\tarmor"))).maks(20),
		new Modul("totemy", Ikony.FIRST_AID_KIT, "Zużyte totemy", "Totems used", true, false, .22f, .79f, mc -> Nowe.totemy == 0 ? List.of() : List.of(Nowe.totemy + Ustawienia.t("\tzużyte totemy", "\ttotems used"))),

		// ── Walka ──
		new Modul("cel", Ikony.CROSSHAIR, "Na kogo patrzysz", "Looking at", true, false, .5f, .2f, mc -> gracz(mc, p -> { var e = mc.crosshairPickEntity != null ? mc.crosshairPickEntity : Staty.wrog; if (e == null) return ""; String d = String.format(Locale.ROOT, "\t%.1f m", p.distanceTo(e)); return e.getName().getString() + (e instanceof net.minecraft.world.entity.LivingEntity l && !(e instanceof net.minecraft.world.entity.player.Player) ? d + ", " + Math.round(l.getHealth()) + " HP" : d); })),
		new Modul("walka", Ikony.TIMER, "Czas walki", "Combat time", true, false, .5f, .26f, mc -> !Staty.walka() ? List.of() : List.of(minuty((System.currentTimeMillis() - Staty.walkaOd) / 1000) + Ustawienia.t("\twalka", "\tfight"))),
		new Modul("wymiana", Ikony.SWORD, "Wymiana ciosów", "Hit trade", true, false, .33f, .56f, mc -> Staty.zadane + Staty.otrzymane == 0 ? List.of() : List.of(Staty.zadane + " : " + Staty.otrzymane + Ustawienia.t("\tciosy", "\thits"))),
		new Modul("przewaga", Ikony.CHART_LINE_UP, "Przewaga w walce", "Fight advantage", true, false, .33f, .62f, mc -> Staty.zadane + Staty.otrzymane == 0 ? List.of() : List.of(Staty.zadane * 100 / (Staty.zadane + Staty.otrzymane) + Ustawienia.t("%\tprzewaga", "%\tadvantage"))).widok(2, 100),
		new Modul("rodzaj", Ikony.LIGHTNING, "Rodzaj ciosu", "Hit type", true, false, .33f, .68f, mc -> Staty.rodzaj.isEmpty() || System.currentTimeMillis() - Staty.ostCios > 2500 ? List.of() : List.of(Staty.rodzaj)),
		new Modul("ladunek", Ikony.GAUGE, "Średnie naładowanie ciosów", "Average attack charge", true, false, .33f, .74f, mc -> Staty.ciosy == 0 ? List.of() : List.of(Math.round(Staty.sumaLadunku / Staty.ciosy * 100) + Ustawienia.t("%\tnaładowania", "%\tcharge"))).widok(0, 100),
		new Modul("krytyki", Ikony.STAR, "Procent krytyków", "Critical rate", true, false, .67f, .56f, mc -> Staty.ciosy == 0 ? List.of() : List.of(Staty.krytyki * 100 / Staty.ciosy + Ustawienia.t("%\tkrytyki", "%\tcrits"))).widok(0, 100),
		new Modul("rozbieg", Ikony.PERSON_SIMPLE_RUN, "Ciosy z rozbiegu", "Sprint hits", true, false, .67f, .62f, mc -> Staty.ciosy == 0 ? List.of() : List.of(Staty.biegiem * 100 / Staty.ciosy + Ustawienia.t("%\tz rozbiegu", "%\tsprint hits"))).widok(0, 100),
		new Modul("odstep", Ikony.CLOCK, "Czas między ciosami", "Time between hits", true, false, .67f, .68f, mc -> Staty.odstep == 0 ? List.of() : List.of(Staty.odstep + Ustawienia.t("\tms między ciosami", "\tms between hits"))),
		new Modul("zabici", Ikony.SKULL, "Pokonani", "Kills", true, false, .67f, .74f, mc -> List.of(Staty.zabici + Ustawienia.t("\tpokonani", "\tkills"))),
		new Modul("zgony", Ikony.HEART, "Zgony", "Deaths", true, false, .67f, .8f, mc -> List.of(Staty.zgony + Ustawienia.t("\tzgony", "\tdeaths"))),
		new Modul("kd", Ikony.TROPHY, "K/D z graczami", "Player K/D", true, false, .67f, .86f, mc -> List.of(String.format(Locale.ROOT, "%.2f\tK/D", Staty.zabiciGracze / (double) Math.max(1, Staty.zgony)))),
		new Modul("seria", Ikony.FIRE, "Seria pokonanych", "Kill streak", true, false, .5f, .32f, mc -> Staty.seria < 2 ? List.of() : List.of(Staty.seria + Ustawienia.t("\tz rzędu, rekord ", "\tin a row, best ") + Staty.najSeria)),
		new Modul("tarcza", Ikony.SHIELD, "Tarcza", "Shield", true, false, .33f, .5f, mc -> gracz(mc, p -> { ItemStack t = p.getOffhandItem().is(Items.SHIELD) ? p.getOffhandItem() : p.getMainHandItem(); if (!t.is(Items.SHIELD)) return ""; float a = Przerwa.ile(p, t); return a > 0 ? String.format(Locale.ROOT, "%.1f", a * 5) + Ustawienia.t("\ts bez tarczy", "\ts disabled") : p.isBlocking() ? Ustawienia.t("Blokujesz", "Blocking") : Ustawienia.t("Tarcza gotowa", "Shield ready"); })),
		new Modul("perly", Ikony.SPARKLE, "Perły: ile i kiedy", "Pearls and cooldown", true, false, .67f, .5f, mc -> gracz(mc, p -> { int n = ile(p, s -> s.is(Items.ENDER_PEARL)); float a = Przerwa.ile(p, new ItemStack(Items.ENDER_PEARL)); return n == 0 && a <= 0 ? "" : n + Ustawienia.t("\tperły", "\tpearls") + (a > 0 ? String.format(Locale.ROOT, " %.1f s", a) : ""); })),
		new Modul("jablka", Ikony.STAR, "Złote jabłka", "Golden apples", true, false, .16f, .86f, mc -> gracz(mc, p -> { int a = ile(p, s -> s.is(Items.GOLDEN_APPLE)), b = ile(p, s -> s.is(Items.ENCHANTED_GOLDEN_APPLE)); return a + b == 0 ? "" : a + (b > 0 ? " + " + b : "") + Ustawienia.t("\tzłote jabłka", "\tgolden apples"); })),
		new Modul("strzaly", Ikony.SIGN_IN, "Strzały", "Arrows", true, false, .16f, .8f, mc -> gracz(mc, p -> { int n = ile(p, s -> s.is(Items.ARROW) || s.is(Items.SPECTRAL_ARROW) || s.is(Items.TIPPED_ARROW)); return n == 0 ? "" : n + Ustawienia.t("\tstrzały", "\tarrows"); })),
		new Modul("totemile", Ikony.FIRST_AID_KIT, "Totemy w ekwipunku", "Totems left", true, false, .16f, .74f, mc -> gracz(mc, p -> ile(p, s -> s.is(Items.TOTEM_OF_UNDYING)) + Ustawienia.t("\ttotemy", "\ttotems"))),
		new Modul("mikstury", Ikony.FLASK, "Mikstury leczenia", "Healing potions", true, false, .16f, .68f, mc -> gracz(mc, p -> ile(p, s -> { var c = s.get(DataComponents.POTION_CONTENTS); return c != null && (c.is(Potions.HEALING) || c.is(Potions.STRONG_HEALING)); }) + Ustawienia.t("\tmikstury leczenia", "\thealing potions"))),
		new Modul("strata", Ikony.HEART, "Stracone serca w walce", "Hearts lost in fight", true, false, .16f, .62f, mc -> Staty.strata == 0 ? List.of() : List.of(String.format(Locale.ROOT, "%.1f", Staty.strata / 2) + Ustawienia.t("\tstraconych serc", "\thearts lost"))),
		new Modul("obrazenia", Ikony.WARNING, "Ostatnie obrażenia", "Last damage taken", true, false, .16f, .56f, mc -> Staty.ostatnieObrazenia == 0 ? List.of() : List.of(String.format(Locale.ROOT, "-%.1f HP", Staty.ostatnieObrazenia) + Ustawienia.t("\tostatnio", "\tlast"))),
		new Modul("zolte", Ikony.HEART, "Żółte serca", "Absorption hearts", true, false, .33f, .92f, mc -> gracz(mc, p -> p.getAbsorptionAmount() <= 0 ? "" : String.format(Locale.ROOT, "%.0f", p.getAbsorptionAmount() / 2) + Ustawienia.t("\tżółte serca", "\tabsorption"))),
		new Modul("nietykalny", Ikony.SHIELD, "Chwila nietykalności", "Invincibility moment", true, false, .5f, .5f, mc -> gracz(mc, p -> p.hurtTime == 0 ? "" : p.hurtTime * 50 + Ustawienia.t("\tms nietykalności", "\tms invincible"))),
		new Modul("ocena", Ikony.MEDAL, "Ocena walki", "Fight grade", true, false, .995f, .8f, mc -> Staty.ocena.isEmpty() ? List.of() : List.of(Staty.ocena)),
		new Modul("rada", Ikony.LIGHTBULB, "Rada po walce", "Fight tip", true, false, .5f, .92f, mc -> Staty.rada.isEmpty() || Staty.walka() || System.currentTimeMillis() - Staty.walkaOst > 16000 ? List.of() : List.of(Staty.rada)),
		// ── Świat i ruch ──
		new Modul("wymiar", Ikony.GLOBE, "Wymiar", "Dimension", false, false, .005f, .49f, mc -> mc.level == null ? List.of() : List.of(mc.level.dimension() == net.minecraft.world.level.Level.NETHER ? "Nether" : mc.level.dimension() == net.minecraft.world.level.Level.END ? "End" : mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD ? Ustawienia.t("Zwykły świat", "Overworld") : Ustawienia.t("Inny wymiar", "Other"))),
		new Modul("trudnosc", Ikony.SKULL, "Poziom trudności", "Difficulty", false, false, .005f, .55f, mc -> mc.level == null ? List.of() : List.of(mc.level.getDifficulty().getDisplayName().getString())),
		new Modul("tryb", Ikony.GAME_CONTROLLER, "Tryb gry", "Game mode", false, false, .005f, .61f, mc -> mc.gameMode == null ? List.of() : List.of(mc.gameMode.getPlayerMode().getShortDisplayName().getString())),
		new Modul("tps", Ikony.HARD_DRIVES, "TPS serwera", "Server TPS", false, false, .22f, .85f, mc -> mc.level == null ? List.of() : List.of(String.format(Locale.ROOT, "%.1f\tTPS", Staty.tps()))).maks(20),
		new Modul("droga", Ikony.MAP_TRIFOLD, "Przebyta droga", "Distance travelled", false, false, .22f, .91f, mc -> List.of(Staty.droga < 1000 ? Math.round(Staty.droga) + "\tm" : String.format(Locale.ROOT, "%.2f\tkm", Staty.droga / 1000))),
		new Modul("skoki", Ikony.ARROWS_OUT_CARDINAL, "Skoki", "Jumps", false, false, .39f, .01f, mc -> List.of(Staty.skoki + Ustawienia.t("\tskoki", "\tjumps"))),
		new Modul("nadziemia", Ikony.RULER, "Wysokość nad ziemią", "Height above ground", false, false, .39f, .07f, mc -> gracz(mc, p -> { int n = p.getBlockY() - mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ()); return n <= 0 ? "" : n + Ustawienia.t("\tm nad ziemią", "\tm above ground"); })),
		new Modul("moby", Ikony.WARNING, "Czy pojawią się tu moby", "Can mobs spawn here", false, false, .39f, .13f, mc -> gracz(mc, p -> { int n = mc.level.getBrightness(LightLayer.BLOCK, p.blockPosition()); return n > 0 ? Ustawienia.t("Bezpiecznie", "Safe") + "\t" + n : Ustawienia.t("Tu pojawią się moby", "Mobs can spawn here"); })),
		new Modul("bieg", Ikony.PERSON_SIMPLE_RUN, "Sprint i skradanie", "Sprint and sneak", false, false, .39f, .19f, mc -> gracz(mc, p -> p.isFallFlying() ? Ustawienia.t("Lecisz", "Gliding") : p.isSwimming() ? Ustawienia.t("Płyniesz", "Swimming") : p.isShiftKeyDown() ? Ustawienia.t("Skradasz się", "Sneaking") : p.isSprinting() ? Ustawienia.t("Sprint", "Sprinting") : "")),
		new Modul("tlen", Ikony.DROP, "Powietrze pod wodą", "Air under water", false, false, .67f, .92f, mc -> gracz(mc, p -> p.getAirSupply() >= p.getMaxAirSupply() ? "" : Math.max(0, p.getAirSupply() / 20) + Ustawienia.t("\ts powietrza", "\ts of air"))).maks(15),
		new Modul("region", Ikony.SQUARES_FOUR, "Plik regionu", "Region file", false, false, .39f, .25f, mc -> gracz(mc, p -> "r." + (p.getBlockX() >> 9) + "." + (p.getBlockZ() >> 9))),
		new Modul("bezruchu", Ikony.GHOST, "Stoisz bez ruchu", "Idle time", false, false, .39f, .31f, mc -> { long n = (System.currentTimeMillis() - Staty.bezRuchu) / 1000; return n < 10 ? List.of() : List.of(minuty(n) + Ustawienia.t("\tbez ruchu", "\tidle")); }),
		new Modul("spanie", Ikony.BED, "Czy da się spać", "Can you sleep", false, false, .39f, .37f, mc -> { if (mc.level == null) return List.of(); long t = FHClient.prawdziwa % 24000; return t >= 12542 && t < 23460 || mc.level.getLevelData().isThundering() ? List.of(Ustawienia.t("Można spać", "You can sleep")) : List.of(); }),
		// ── Przedmioty ──
		new Modul("wrece", Ikony.CUBE, "Przedmiot w ręce", "Held item", false, false, .5f, .8f, mc -> gracz(mc, p -> p.getMainHandItem().isEmpty() ? "" : p.getMainHandItem().getHoverName().getString() + (p.getMainHandItem().getCount() > 1 ? "\tx" + p.getMainHandItem().getCount() : ""))),
		new Modul("razem", Ikony.PACKAGE, "Ile tego masz razem", "Total of held item", false, false, .61f, .8f, mc -> gracz(mc, p -> { ItemStack r = p.getMainHandItem(); return r.isEmpty() || r.getMaxStackSize() == 1 ? "" : ile(p, s -> s.is(r.getItem())) + Ustawienia.t("\trazem", "\ttotal"); })),
		new Modul("trwalosc", Ikony.GEAR_SIX, "Trwałość w ręce", "Held durability", false, false, .61f, .74f, mc -> gracz(mc, p -> { ItemStack s = p.getMainHandItem(); return s.isDamageableItem() ? (s.getMaxDamage() - s.getDamageValue()) * 100 / s.getMaxDamage() + Ustawienia.t("%\ttrwałości", "%\tdurability") : ""; })).widok(2, 100),
		new Modul("uderzenia", Ikony.BARBELL, "Ile uderzeń zostało", "Uses left", false, false, .61f, .68f, mc -> gracz(mc, p -> { ItemStack s = p.getMainHandItem(); return s.isDamageableItem() ? s.getMaxDamage() - s.getDamageValue() + Ustawienia.t("\tużyć", "\tuses left") : ""; })),
		new Modul("zaklecia", Ikony.SPARKLE, "Zaklęcia w ręce", "Held enchantments", false, false, .16f, .5f, mc -> { if (mc.player == null) return List.of(); List<String> l = new ArrayList<>(); for (var e : mc.player.getMainHandItem().getEnchantments().entrySet()) l.add(Enchantment.getFullname(e.getKey(), e.getIntValue()).getString()); return l; }),
		new Modul("jedzenie", Ikony.CARROT, "Jedzenie w ekwipunku", "Food in inventory", false, false, .16f, .44f, mc -> gracz(mc, p -> ile(p, s -> s.has(DataComponents.FOOD)) + Ustawienia.t("\tjedzenia", "\tfood"))),
		new Modul("glod", Ikony.CARROT, "Głód liczbą", "Hunger number", false, false, .61f, .86f, mc -> gracz(mc, p -> p.getFoodData().getFoodLevel() + Ustawienia.t("\tgłód", "\thunger"))).maks(20),
		new Modul("budulec", Ikony.WAREHOUSE, "Bloki w ekwipunku", "Blocks in inventory", false, false, .16f, .38f, mc -> gracz(mc, p -> ile(p, s -> s.getItem() instanceof BlockItem) + Ustawienia.t("\tbloki", "\tblocks"))),
		new Modul("rakiety", Ikony.ROCKET_LAUNCH, "Rakiety do elytry", "Elytra rockets", false, false, .61f, .44f, mc -> gracz(mc, p -> { int n = ile(p, s -> s.is(Items.FIREWORK_ROCKET)); return n == 0 ? "" : n + Ustawienia.t("\trakiety", "\trockets"); })),
		new Przedmioty("cenne", Ikony.DIAMOND, "Cenne rzeczy", "Valuables", false, .995f, .86f) {
			@Override void zbierz(LocalPlayer p) { for (Item i : new Item[]{Items.NETHERITE_INGOT, Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.IRON_INGOT}) { int n = ile(p, s -> s.is(i)); if (n > 0) dodaj(new ItemStack(i), String.valueOf(n)); } }
		},
		new Przedmioty("rece", Ikony.SWORD, "Obie ręce z ikonami", "Both hands with icons", false, .61f, .98f) {
			@Override void zbierz(LocalPlayer p) { for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) if (!s.isEmpty()) { if (s.isDamageableItem()) trwale(s); else dodaj(s, "" + ile(p, q -> q.is(s.getItem()))); } }
		},
		// ── Komputer ──
		new Modul("wykresfps", Ikony.CHART_LINE_UP, "Wykres FPS", "FPS graph", false, false, .39f, .49f, mc -> List.of(mc.getFps() + "\tFPS")).widok(1, 0),
		new Modul("wykresping", Ikony.CHART_LINE_UP, "Wykres pingu", "Ping graph", false, false, .39f, .61f, mc -> { int p = ping(mc); return p < 0 ? List.of() : List.of(p + "\tms"); }).widok(1, 0),
		new Modul("sredniefps", Ikony.GAUGE, "Średnie FPS z minuty", "Average FPS per minute", false, false, .56f, .01f, mc -> Staty.sredniaMinuty() == 0 ? List.of() : List.of(Staty.sredniaMinuty() + Ustawienia.t("\tFPS z minuty", "\tFPS avg"))),
		new Modul("stabilnosc", Ikony.GAUGE, "Stabilność FPS", "FPS stability", false, false, .56f, .07f, mc -> Staty.sredniaMinuty() == 0 || Staty.dolek == 0 ? List.of() : List.of(Math.min(100, Staty.dolek * 100 / Staty.sredniaMinuty()) + Ustawienia.t("%\tstabilności", "%\tstability"))).widok(0, 100),
		new Modul("klatka", Ikony.TIMER, "Czas jednej klatki", "Frame time", false, false, .56f, .13f, mc -> List.of(String.format(Locale.ROOT, "%.2f", Staty.klatkaMs()) + Ustawienia.t("\tms na klatkę", "\tms per frame"))),
		new Modul("procesor", Ikony.CPU, "Obciążenie procesora", "CPU load", false, false, .56f, .19f, mc -> { int n = Komputer.cpu(); return n < 0 ? List.of() : List.of(n + "%\tCPU"); }).widok(0, 100),
		new Modul("bateria", Ikony.POWER, "Bateria laptopa", "Laptop battery", false, false, .56f, .25f, mc -> { int n = Komputer.bateria(); return n < 0 ? List.of() : List.of(n + (Komputer.laduje() ? Ustawienia.t("%\tładuje się", "%\tcharging") : Ustawienia.t("%\tbateria", "%\tbattery"))); }).widok(0, 100),
		new Modul("karta", Ikony.GRAPHICS_CARD, "Karta graficzna", "Graphics card", false, false, .56f, .31f, mc -> { Sprzet.sprawdz(mc); return Sprzet.gpu.isEmpty() ? List.of() : List.of(Sprzet.gpu); }),
		new Modul("rozdzielczosc", Ikony.MONITOR, "Rozdzielczość gry", "Game resolution", false, false, .56f, .37f, mc -> List.of(mc.getWindow().getWidth() + " x " + mc.getWindow().getHeight())),
		new Modul("postacie", Ikony.USERS, "Ile postaci i rzeczy w okolicy", "Entities loaded", false, false, .73f, .01f, mc -> mc.level == null ? List.of() : List.of(mc.level.getEntityCount() + Ustawienia.t("\tpostaci i rzeczy", "\tentities"))),
		new Modul("wersja", Ikony.CUBE, "Wersja gry", "Game version", false, false, .73f, .07f, mc -> List.of(Nazwy.wersja() + "\tFH " + FHClient.wersja())),
		new Modul("ilemodow", Ikony.PUZZLE_PIECE, "Ile masz modów", "Mod count", false, false, .73f, .13f, mc -> List.of(ileModow() + Ustawienia.t("\tmody", "\tmods"))),
		// ── Twoje własne ──
		new Wlasny("wlasny1", Ikony.TEXT_T, "Własny tekst 1", "Custom text 1", false, false, .73f, .25f, "{fps} FPS, {ping} ms"),
		new Wlasny("wlasny2", Ikony.TEXT_T, "Własny tekst 2", "Custom text 2", false, false, .73f, .31f, "{xyz}"),
		new Wlasny("wlasny3", Ikony.TEXT_T, "Własny tekst 3", "Custom text 3", false, false, .73f, .37f, "Notatka"),
		new Modul("odliczanie", Ikony.HOURGLASS_MEDIUM, "Odliczanie do godziny", "Countdown to time", false, false, .73f, .43f, mc -> { String g = tekst("odliczanie", "20:00"); try { long s = java.time.Duration.between(LocalTime.now(), LocalTime.parse(g.trim().length() == 4 ? "0" + g.trim() : g.trim())).getSeconds(); if (s < 0) s += 86400; return List.of(String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) + Ustawienia.t("\tdo ", "\tto ") + g.trim()); } catch (java.time.DateTimeException e) { return List.of(Ustawienia.t("Wpisz godzinę, np. 18:30", "Type a time, e.g. 18:30")); } }),
		new Modul("przerwa", Ikony.BELL, "Przypomnienie o przerwie", "Break reminder", false, false, .5f, .15f, mc -> { long m = (System.currentTimeMillis() - Staty.START) / 60000; return m < 60 || m % 60 > 1 ? List.of() : List.of(Ustawienia.t("Grasz już ", "You have played ") + m / 60 + Ustawienia.t(" h. Napij się wody i wstań na chwilę", " h. Drink some water and stand up")); }),
		new Modul("dzisiaj", Ikony.SUN, "Czas gry dzisiaj", "Playtime today", false, false, .73f, .49f, mc -> List.of(Czas.opis(Czas.dzis()) + Ustawienia.t("\tdzisiaj", "\ttoday"))),
		new Modul("passa", Ikony.FIRE, "Ile dni z rzędu grasz", "Day streak", false, false, .73f, .55f, mc -> { int n = 0; LocalDate d = LocalDate.now(); while (Czas.d.dni.containsKey(d.toString())) { n++; d = d.minusDays(1); } return List.of(n + Ustawienia.t("\tdni z rzędu", "\tday streak")); }),
		new Modul("nick", Ikony.PERSON, "Twój nick", "Your name", false, false, .73f, .61f, mc -> List.of(mc.getUser().getName())),
		new Obrazek(),
		new Myszka()
	);
	private static long ileModow() { return net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods().stream().filter(m -> m.getContainingMod().isEmpty() && !m.getMetadata().getId().startsWith("fabric-") && !m.getMetadata().getType().equals("builtin")).count(); }
	private static String minuty(long s) { return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60); }
	private static int ile(LocalPlayer p, java.util.function.Predicate<ItemStack> f) { int n = 0; var inv = p.getInventory(); for (int i = 0; i < inv.getContainerSize(); i++) { ItemStack s = inv.getItem(i); if (!s.isEmpty() && f.test(s)) n += s.getCount(); } return n; }
	static Modul po(String id) { for (Modul m : WSZYSTKIE) if (m.id.equals(id)) return m; return null; }
	private static String tekst(String id, String d) { Ustawienia.Hud u = Ustawienia.u.hud.get(id); return u == null || u.tekst == null || u.tekst.isBlank() ? d : u.tekst; }

	// ── Działy w menu ──
	private static final List<String> SWIAT = List.of("xyz", "kompas", "kierunek", "nether", "chunk", "dzien", "predkosc", "biom", "kat", "blok", "swiatlo", "mapa", "punkt", "smierc", "godzina", "noc", "ksiezyc", "pogoda", "elytra", "pion", "upadek", "wymiar", "trudnosc", "tryb", "tps", "droga", "skoki", "nadziemia", "moby", "bieg", "tlen", "region", "bezruchu", "spanie", "serwer", "gracze"),
		RZECZY = List.of("nasycenie", "poziom", "efekty", "zbroja", "zapasy", "miejsce", "podniesione", "narzedzie", "wrece", "razem", "trwalosc", "uderzenia", "zaklecia", "jedzenie", "glod", "budulec", "rakiety", "cenne", "rece"),
		SPRZET = List.of("fps", "minfps", "ping", "ram", "wykresfps", "wykresping", "sredniefps", "stabilnosc", "klatka", "procesor", "bateria", "karta", "rozdzielczosc", "postacie", "wersja", "ilemodow");
	static String[] dzialy() { return new String[]{Ustawienia.t("Wszystkie", "All"), Ustawienia.t("Na ekranie", "Enabled"), Ustawienia.t("Świat", "World"), Ustawienia.t("Przedmioty", "Items"), Ustawienia.t("Komputer", "System"), Ustawienia.t("Twoje", "Yours")}; }
	static boolean wDziale(Modul m, int d) { return switch (d) { case 0 -> true; case 1 -> m.u().wl; case 2 -> SWIAT.contains(m.id); case 3 -> RZECZY.contains(m.id); case 4 -> SPRZET.contains(m.id); default -> !m.pvp && !SWIAT.contains(m.id) && !RZECZY.contains(m.id) && !SPRZET.contains(m.id); }; }

	/** Tekst wpisany przez gracza. {fps} wstawia wartość innego elementu, {fps+} razem z jednostką, | zaczyna nową linię, &a zmienia kolor jak na czacie. */
	static final class Wlasny extends Modul {
		private static final java.util.regex.Pattern WSTAWKA = java.util.regex.Pattern.compile("\\{(\\w+)(\\+?)}"); private final String domyslny;
		Wlasny(String id, String ikona, String pl, String en, boolean pvp, boolean wl, float x, float y, String domyslny) { super(id, ikona, pl, en, pvp, wl, x, y, mc -> List.of()); this.domyslny = domyslny; }
		String wzor() { return tekst(id, domyslny); }
		@Override List<String> tresc(Minecraft mc) {
			String s = WSTAWKA.matcher(wzor()).replaceAll(m -> { Modul x = po(m.group(1)); return java.util.regex.Matcher.quoteReplacement(x == null || x instanceof Wlasny ? m.group() : x.wartosc(mc, !m.group(2).isEmpty())); });
			return List.of(s.replaceAll("&([0-9a-fk-orA-FK-OR])", "§$1").split("\\|"));
		}
	}

	/** Obrazek z pliku gracza: logo, emotka, cokolwiek. */
	static final class Obrazek extends Modul {
		private String jaki = ""; private Pliki.Rys obraz;
		Obrazek() { super("obrazek", Ikony.IMAGE, "Własny obrazek", "Custom image", false, false, .995f, .3f, null); w = h = 48; }
		@Override boolean pusty() { return false; }
		@Override boolean osobno() { return true; }
		@Override void odswiez(Minecraft mc, boolean podglad) { String s = u().tekst == null ? "" : u().tekst; if (!s.equals(jaki)) { if (obraz != null) obraz.usun(); jaki = s; obraz = s.isEmpty() ? null : Pliki.wlasny("hud", s, 128); w = 48; h = obraz == null ? 48 : Math.max(8, Math.min(96, 48 * obraz.h / obraz.w)); } }
		@Override void zloz(Plotno p, GuiGraphics g, Minecraft mc, boolean podglad) { odswiez(mc, podglad); }
		@Override void rysuj(GuiGraphics g, Minecraft mc, boolean podglad) { odswiez(mc, podglad); rysujTu(g, mc, px(g.guiWidth()), py(g.guiHeight()), skala()); }
		@Override void rysujTu(GuiGraphics g, Minecraft mc, float x, float y, float s) { odswiez(mc, true); Poza.start(g, x, y, s); if (obraz == null) { g.fill(0, 0, w, h, 0x80000000); g.fill(0, 0, w, 1, -1); g.fill(0, h - 1, w, h, -1); g.fill(0, 0, 1, h, -1); g.fill(w - 1, 0, w, h, -1); } else obraz.o.rysuj(g, 0, 0, 0, 0, w, h, w, h, Math.round(u().krycie * 2.55f) << 24 | 0xFFFFFF); Poza.koniec(g); }
	}

	/** Pokazuje, jak ruszasz myszką: kropka ucieka w stronę ruchu i wraca na środek. */
	private static final class Myszka extends Modul {
		private float x, y, yaw, pit; private long ost; private final float[] slad = new float[24];
		Myszka() { super("myszka", Ikony.MOUSE_SIMPLE, "Ruch myszki", "Mouse movement", true, false, .1f, .64f, null); w = h = 44; }
		@Override boolean pusty() { return Minecraft.getInstance().player == null; }
		@Override void odswiez(Minecraft mc, boolean podglad) { }
		@Override void maluj(Plotno g, Minecraft mc) {
			long t = System.currentTimeMillis(); float d = Math.min(1, (t - ost) / 1000f), a = mc.player.getYRot(), b = mc.player.getXRot(); if (t - ost < 500 && ost > 0) { x += Mth.wrapDegrees(a - yaw) * .9f; y += (b - pit) * .9f; float r = (float) Math.exp(-d * 7); x *= r; y *= r; } ost = t; yaw = a; pit = b;
			float q = (float) Math.hypot(x, y); if (q > 17) { x *= 17 / q; y *= 17 / q; } System.arraycopy(slad, 2, slad, 0, 22); slad[22] = x; slad[23] = y; tlo(g, 0, 0, w, h); g.fill(21, 8, 23, 36, 0x22FFFFFF); g.fill(8, 21, 36, 23, 0x22FFFFFF); int k = kolor();
			for (int i = 0; i < 12; i++) { float z = .6f + i * .13f, cx = 22 + slad[i * 2], cy = 22 + slad[i * 2 + 1]; g.pole(cx - z, cy - z, cx + z, cy + z, k & 0xFFFFFF | (i == 11 ? 0xFF : 10 + i * 9) << 24); }
		}
	}

	/** Minimapa: teren na powierzchni i punkty gracza, bez graczy i mobów. */
	private static final class Minimapa extends Modul {
		Minimapa() { super("mapa", Ikony.MAP_TRIFOLD, "Minimapa (duża mapa: N)", "Minimap (full map: N)", false, false, .995f, .01f, null); w = 100; h = 112; }
		@Override String[] warianty() { return new String[]{Ustawienia.t("Z koordynatami", "With coordinates"), Ustawienia.t("Sama mapa", "Map only")}; }
		@Override boolean pusty() { return false; }
		@Override boolean osobno() { return true; }
		@Override void odswiez(Minecraft mc, boolean podglad) { }
		@Override void zloz(Plotno p, GuiGraphics g, Minecraft mc, boolean podglad) { }
		@Override void rysuj(GuiGraphics g, Minecraft mc, boolean podglad) {
			if (mc.player == null) return; Rys r = Rys.start(g, mc); double q = (double) mc.getWindow().getGuiScale() / r.p; int x = (int) Math.round(px(g.guiWidth()) * q), y = (int) Math.round(py(g.guiHeight()) * q), a = (int) Math.round(w * skala() * q), z = Math.max(1, Math.min(4, Ustawienia.u.mapaZoom));
			r.g.fill(x, y, x + a, y + a, 0xFF000000 | Ustawienia.TLA[Math.floorMod(Ustawienia.u.kolorTla, Ustawienia.TLA.length)]); r.wytnij(x + 2, y + 2, a - 4, a - 4); if (Mapa.dziala(mc)) Mapa.rysuj(r, x, y, a, a, mc.player.getX(), mc.player.getZ(), z);
			for (Punkty.Punkt p : Punkty.tutaj()) if (p.wl) Punkty.znak(r, p, Math.max(x + 7, Math.min(x + a - 7, x + a / 2 + (int) ((p.x + .5 - mc.player.getX()) * z))), Math.max(y + 12, Math.min(y + a - 2, y + a / 2 + (int) ((p.z + .5 - mc.player.getZ()) * z))), 1);
			Mapa.strzalka(r, x + a / 2, y + a / 2, mc.player.getYRot(), 5); r.koniecWycinka(); int k = u().kolor < 0 ? Ustawienia.kolor(Ustawienia.u.kolorRamki) : kolor(); r.g.fill(x, y, x + a, y + 2, k); r.g.fill(x, y + a - 2, x + a, y + a, k); r.g.fill(x, y, x + 2, y + a, k); r.g.fill(x + a - 2, y, x + a, y + a, k);
			r.prost(x + a / 2 - 8, y - 1, 16, 13, 3, 0xFF000000); r.srodek("N", x + a / 2, y + 6, 0xFFFFFFFF); if (u().wariant == 1) { r.koniec(); return; } String s = mc.player.getBlockX() + "  " + mc.player.getBlockY() + "  " + mc.player.getBlockZ(); int sz = r.szerG(s) + 14; r.prost(x + a / 2 - sz / 2, y + a + 3, sz, 17, 4, 0xB4000000); r.srodek(s, x + a / 2, y + a + 11, 0xFFFFFFFF); r.koniec();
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
		@Override String[] warianty() { return new String[]{Ustawienia.t("Kierunki", "Directions"), Ustawienia.t("Kierunki i stopnie", "Directions and degrees"), Ustawienia.t("Krótki", "Short")}; }
		@Override boolean pusty() { return Minecraft.getInstance().player == null; }
		@Override void odswiez(Minecraft mc, boolean podglad) { w = u().wariant == 2 ? 100 : 180; h = u().wariant == 1 ? 29 : 18; }
		@Override void maluj(Plotno g, Minecraft mc) {
			tlo(g, 0, 0, w, h); if (u().wariant == 1) { String s = Math.floorMod(Math.round(mc.player.getYRot() + 180), 360) + "°"; napis(g, mc, s, (w - szer(mc, s)) / 2, 18, kolor()); }
			float yaw = mc.player.getYRot();
			for (int k = 0; k < 360; k += 15) {
				float r = ((k - yaw) % 360 + 540) % 360 - 180; if (Math.abs(r) > w / 2f - 6) continue;
				int x = Math.round(w / 2f + r);
				if (k % 45 == 0) { String s = STRONY[k / 45]; napis(g, mc, s, x - szer(mc, s) / 2, 6, s.length() == 1 ? kolor() : 0xFFAAAAAA); }
				else g.fill(x, 8, x + 1, 13, 0x99FFFFFF);
			}
			g.fill(w / 2, 0, w / 2 + 1, 4, kolor());
		}
	}

	private static final class Klawisze extends Modul {
		private final float[] sila = new float[7]; private long ost;
		Klawisze() { super("klawisze", Ikony.KEYBOARD, "Klawisze (WASD)", "Keystrokes", true, true, .005f, .64f, null); w = 62; h = 74; }
		@Override String[] warianty() { return new String[]{Ustawienia.t("Wszystko", "Everything"), Ustawienia.t("Bez spacji", "No space"), Ustawienia.t("Samo WASD", "WASD only"), Ustawienia.t("Sama mysz", "Mouse only")}; }
		@Override String[] warianty2() { return new String[]{"LMB, RMB", Ustawienia.t("CPS na myszce", "CPS on mouse")}; }
		@Override boolean pusty() { return false; }
		@Override void odswiez(Minecraft mc, boolean podglad) { h = switch (Math.floorMod(u().wariant, 4)) { case 1 -> 62; case 2 -> 41; case 3 -> 20; default -> 74; }; }
		@Override void maluj(Plotno g, Minecraft mc) {
			long t = System.currentTimeMillis(); float d = Math.min(1, (t - ost) / 90f); ost = t; int v = Math.floorMod(u().wariant, 4), my = v == 3 ? 0 : 42; var o = mc.options; boolean cps = u().wariant2 == 1;
			if (v != 3) { klawisz(g, mc, 0, znak(o.keyUp), o.keyUp.isDown(), 21, 0, 20, 20, d); klawisz(g, mc, 1, znak(o.keyLeft), o.keyLeft.isDown(), 0, 21, 20, 20, d); klawisz(g, mc, 2, znak(o.keyDown), o.keyDown.isDown(), 21, 21, 20, 20, d); klawisz(g, mc, 3, znak(o.keyRight), o.keyRight.isDown(), 42, 21, 20, 20, d); }
			if (v != 2) { klawisz(g, mc, 4, cps ? "" + Staty.cps(0) : "LMB", Staty.WCISNIETE[0], 0, my, 30, 20, d); klawisz(g, mc, 5, cps ? "" + Staty.cps(1) : "RMB", Staty.WCISNIETE[1], 31, my, 31, 20, d); }
			if (v == 0) { klawisz(g, mc, 6, "", o.keyJump.isDown(), 0, 63, w, 11, d); g.fill(20, 68, 42, 69, o.keyJump.isDown() ? 0xFF000000 : kolor()); }
		}
		private static String znak(KeyMapping k) { String s = k.getTranslatedKeyMessage().getString(); return s.length() > 3 ? s.substring(0, 3) : s.toUpperCase(Locale.ROOT); }
		private void klawisz(Plotno g, Minecraft mc, int i, String s, boolean w, int x, int y, int sz, int wy, float d) {
			sila[i] += ((w ? 1 : 0) - sila[i]) * d; tlo(g, x, y, sz, wy); int a = Math.round(sila[i] * 255), k = kolor() == Ustawienia.napis() ? Ustawienia.akcent() : kolor(); if (a > 3) g.fill(x + 2, y + 2, x + sz - 2, y + wy - 2, a << 24 | k & 0xFFFFFF);
			if (!s.isEmpty()) napis(g, mc, s, x + (sz - szer(mc, s)) / 2, y + (wy - 7) / 2, sila[i] > .5f ? 0xFF000000 : kolor());
		}
	}

	private abstract static class Przedmioty extends Modul {
		private record Wpis(ItemStack i, String s, String zostalo, float ile) { }
		private final List<Wpis> l = new ArrayList<>();
		Przedmioty(String id, String ikona, String pl, String en, boolean wl, float x, float y) { super(id, ikona, pl, en, false, wl, x, y, null); }
		abstract void zbierz(LocalPlayer p);
		void dodaj(ItemStack i, String s) { l.add(new Wpis(i, s, s, 1)); }
		void trwale(ItemStack i) { int z = i.getMaxDamage() - i.getDamageValue(); l.add(new Wpis(i, z * 100 / i.getMaxDamage() + "%", "" + z, z / (float) i.getMaxDamage())); }
		@Override String[] warianty() { return new String[]{Ustawienia.t("Pionowo", "Vertical"), Ustawienia.t("Poziomo", "Horizontal")}; }
		@Override String[] warianty2() { return new String[]{Ustawienia.t("Liczba lub procent", "Number or percent"), Ustawienia.t("Ile użyć zostało", "Uses left"), Ustawienia.t("Pasek", "Bar"), Ustawienia.t("Sama ikona", "Icon only")}; }
		@Override boolean pusty() { return l.isEmpty(); }
		private String napis(Wpis x) { int v = Math.floorMod(u().wariant2, 4); return v == 0 ? x.s : v == 1 ? x.zostalo : ""; }
		@Override void odswiez(Minecraft mc, boolean podglad) {
			l.clear(); if (mc.player != null) zbierz(mc.player); if (l.isEmpty() && podglad) dodaj(new ItemStack(Items.DIAMOND_CHESTPLATE), nazwa());
			boolean poziom = u().wariant == 1; int v = Math.floorMod(u().wariant2, 4), maks = 0, suma = 0; for (Wpis x : l) { int s = v == 2 ? 26 : szer(mc, napis(x)); maks = Math.max(maks, s); suma += 19 + (v == 3 ? 0 : s + 5); }
			w = poziom ? suma + 6 : (v == 3 ? 24 : maks + 29); h = poziom ? 22 : l.size() * 17 + 5;
		}
		@Override void maluj(Plotno g, Minecraft mc) {
			tlo(g, 0, 0, w, h); boolean poziom = u().wariant == 1; int v = Math.floorMod(u().wariant2, 4), x = 4;
			for (int i = 0; i < l.size(); i++) { Wpis q = l.get(i); int y = poziom ? 3 : 3 + i * 17, k = q.ile < .12f ? 0xFFFF5050 : kolor(); g.przedmiot(q.i, x, y); int s = 0; if (v == 2) { g.fill(x + 19, y + 7, x + 45, y + 10, 0x50FFFFFF); g.pole(x + 19, y + 7, x + 19 + 26 * q.ile, y + 10, k); s = 26; } else if (v < 2) { napis(g, mc, napis(q), x + 19, y + 5, k); s = szer(mc, napis(q)); } if (poziom) x += 19 + (v == 3 ? 0 : s + 5); }
		}
	}
}
