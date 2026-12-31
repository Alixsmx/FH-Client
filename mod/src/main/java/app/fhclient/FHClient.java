package app.fhclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FHClient implements ClientModInitializer {
	static final Logger LOG = LoggerFactory.getLogger("FH Client");
	private static KeyMapping menu, zoom, edytor, mapa, punkt, shadery, stoper, kolo; static long stoperOd = -1, stoperMa;
	private static int fovPrzed = -1; private static boolean poStarcie, zLaunchera;
	static final boolean PROBA = Boolean.getBoolean("fhclient.proba"); static long hudCzas; static int hudKlatki;

	static String wersja() { return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("fhclient").orElseThrow().getMetadata().getVersion().getFriendlyString(); }

	@Override
	public void onInitializeClient() {
		Ustawienia.wczytaj(); Czas.start();
		menu = KeyBindingHelper.registerKeyBinding(Ekran.skrot("key.fhclient.menu", GLFW.GLFW_KEY_RIGHT_SHIFT));
		zoom = KeyBindingHelper.registerKeyBinding(Ekran.skrot("key.fhclient.zoom", GLFW.GLFW_KEY_C));
		edytor = KeyBindingHelper.registerKeyBinding(Ekran.skrot("key.fhclient.hud", GLFW.GLFW_KEY_H));

		mapa = KeyBindingHelper.registerKeyBinding(Ekran.skrot("key.fhclient.mapa", GLFW.GLFW_KEY_N)); punkt = KeyBindingHelper.registerKeyBinding(Ekran.skrot("key.fhclient.punkt", GLFW.GLFW_KEY_B)); shadery = KeyBindingHelper.registerKeyBinding(Ekran.skrot("key.fhclient.shadery", GLFW.GLFW_KEY_O));
		stoper = KeyBindingHelper.registerKeyBinding(Ekran.skrot("key.fhclient.stoper", GLFW.GLFW_KEY_UNKNOWN)); kolo = KeyBindingHelper.registerKeyBinding(Ekran.skrot("key.fhclient.kolo", GLFW.GLFW_KEY_J)); Pomoc.start(); Lacze.klawisz = KeyBindingHelper.registerKeyBinding(Ekran.skrot("key.fhclient.klip", GLFW.GLFW_KEY_F8)); Lacze.start(); Cheaty.start(); Nowe.klawisz = KeyBindingHelper.registerKeyBinding(Ekran.skrot("key.fhclient.zaznacz", GLFW.GLFW_KEY_Y));

		ClientTickEvents.END_CLIENT_TICK.register(FHClient::tick);
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { oddal(mc); Uklady.koniec(); Ustawienia.zapisz(); Czas.zapisz(); Mapa.koniec(); });
		HudRenderCallback.EVENT.register((g, d) -> hud(g));
		AttackEntityCallback.EVENT.register((gracz, swiat, reka, cel, trafienie) -> {
			Minecraft mc = Minecraft.getInstance(); if (gracz == mc.player) Staty.atak(mc, cel);
			return InteractionResult.PASS;
		});
		ScreenEvents.AFTER_INIT.register((mc, ekran, w, h) -> {
			if (ekran instanceof PauseScreen && Screens.getButtons(ekran).size() > 1) { dodajPrzycisk(mc, ekran); Screens.getButtons(ekran).add(Pomoc.przyciskDiscorda(6, h - 26)); }
			else if (ekran instanceof TitleScreen) { if (Ustawienia.u.naszeMenu) mc.execute(() -> { if (mc.screen == ekran) mc.setScreen(new Glowny()); }); else Screens.getButtons(ekran).add(przycisk(mc, ekran, "FH Client", w - 84, 4, 80, () -> new Menu(ekran))); if (!Ustawienia.u.naszeMenu) Screens.getButtons(ekran).add(Pomoc.przyciskDiscorda(4, 4)); }
			Pomoc.ekran(mc, ekran);
			ScreenEvents.afterRender(ekran).register((e, g, mx, my, d) -> { if (mc.screen == e) Kurtyna.rysuj(g, mc); });
			if (ekran.getClass().getName().startsWith("net.minecraft.") && mc.level != null) { ScreenEvents.beforeRender(ekran).register((e, g, mx, my, d) -> { if (mc.screen == e) Skala.przed(g, e); }); ScreenEvents.afterRender(ekran).register((e, g, mx, my, d) -> Skala.po(g)); }
			if (Ekran.czeka(ekran)) ScreenEvents.afterRender(ekran).register((e, g, mx, my, d) -> { if (mc.screen == e) Czekanie.rysuj(g, mc, e); });
			if (ekran instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> p) ScreenEvents.afterRender(ekran).register((e, g, mx, my, d) -> { if (mc.screen == e) Nowe.rysuj(g, mc, p); });
			if (Ustawienia.u.naszeMenu && ekran.getClass().getName().startsWith("net.minecraft.") && !(ekran instanceof TitleScreen) && (mc.level == null || ekran instanceof PauseScreen)) ScreenEvents.afterRender(ekran).register((e, g, mx, my, d) -> Glowny.naklejka(g, mc, e));
		});
		if (PROBA) try { Class.forName("app.fhclient.Proba").getDeclaredMethod("start").invoke(null); } catch (ReflectiveOperationException e) { LOG.info("Bez próby"); }
	}

	/** Menu pauzy: przyciski gry przechodzą na lewo, pod nimi są skróty FH Client, a po prawej stoi postać gracza. Inne mody zachowują swoje przyciski. */
	private static void dodajPrzycisk(Minecraft mc, Screen e) {
		GLOWKI.clear();
		var l = Screens.getButtons(e); int x = 9999, y = 9999, p = 0, d = 0; for (AbstractWidget b : l) if (b instanceof Button && b.visible) { x = Math.min(x, b.getX()); y = Math.min(y, b.getY()); p = Math.max(p, b.getX() + b.getWidth()); d = Math.max(d, b.getY() + b.getHeight()); }
		boolean duzo = Ustawienia.u.naszeMenu && e.width >= 400 && p - x < 300; int wys = d - y + 2 * 24 + 6;
		if (duzo && wys + 56 < e.height) { int dx = Math.max(16, e.width / 14) - x, dy = Math.max(48, (e.height - wys) / 2 + 14) - y; for (AbstractWidget b : l) { if (b instanceof Button) { b.setX(b.getX() + dx); b.setY(b.getY() + dy); } else b.visible = false; } x += dx; d += dy; p += dx; }
		else { if (d + 24 < e.height) l.add(przycisk(mc, e, "FH Client", e.width / 2 - 102, d + 4, 204, () -> new Menu(e))); else l.add(przycisk(mc, e, "FH Client", 4, 4, 80, () -> new Menu(e))); return; }
		int w = (p - x - 4) / 2; l.add(przycisk(mc, e, "FH Client", x, d + 10, w, () -> new Menu(e))); l.add(przycisk(mc, e, Ustawienia.t("Mapa i punkty", "Map and points"), x + w + 4, d + 10, p - x - w - 4, () -> new MapaOkno(e))); l.add(przycisk(mc, e, Ustawienia.t("Shadery", "Shaders"), x, d + 34, w, () -> new Shadery(e))); l.add(przycisk(mc, e, Ustawienia.t("Układ HUD-u", "Arrange HUD"), x + w + 4, d + 34, p - x - w - 4, () -> new EdytorHud(e))); if (mc.player != null && mc.getWindow().getWidth() / Rys.piksele(mc) >= 760) szybkieSkiny(mc, e, l);
	}
	/** Pod postacią w menu pauzy: głowy ostatnich skinów z szafy i przycisk do całej szafy z wyszukiwarką. */
	record Glowka(Button b, Skiny.Skin s) { } static final java.util.List<Glowka> GLOWKI = new java.util.ArrayList<>(); static Button zmianaSkina;
	private static void szybkieSkiny(Minecraft mc, Screen e, java.util.List<AbstractWidget> l) {
		float q = Rys.piksele(mc) / (float) mc.getWindow().getGuiScale(); int sz = Math.round(250 * q), x = e.width - Math.round(310 * q), y = e.height - 26, n = Math.min(4, Math.min((sz - 76) / 23, Skiny.szafa().size())), w = sz - n * 23;
		zmianaSkina = przycisk(mc, e, Ustawienia.t("Zmień skin", "Change skin"), x, y, w, () -> new SkinOkno(e)); l.add(zmianaSkina);
		for (int i = 0; i < n; i++) { Skiny.Skin s = Skiny.szafa().get(i); Button b = Button.builder(Component.literal(""), k -> { k.active = false; Skiny.zaloz(mc, s, (ok, t) -> { k.active = true; if (ok) zmianaSkina.setMessage(Component.literal(Ustawienia.t("Założony", "Applied"))); else if (mc.screen == e) { SkinOkno o = new SkinOkno(e); mc.setScreen(o); o.dymek(t); } }); }).bounds(x + w + 3 + i * 23, y, 20, 20).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(s.nazwa))).build(); l.add(b); GLOWKI.add(new Glowka(b, s)); }
	}
	private static Button przycisk(Minecraft mc, Screen e, String n, int x, int y, int w, java.util.function.Supplier<Screen> s) { return Button.builder(Component.literal(n), b -> mc.setScreen(s.get())).bounds(x, y, w, 20).build(); }

	private static void tick(Minecraft mc) {
		Staty.tick(mc); Byty.tick(mc); Teren.tick(); Czas.tick(); Mapa.tick(mc); Punkty.tick(); Nowe.tick(mc); Sceny.tick(mc); Uklady.tick(mc); Pomoc.tick(mc); Lacze.tick(mc); Ludzie.tick(mc); Cheaty.tick(mc); pora(mc);
		Ustawienia.odswiez();
		if (!poStarcie && mc.getOverlay() == null && (mc.screen instanceof Glowny || mc.screen instanceof TitleScreen)) { poStarcie = true; wolneO(mc); jasnosc(mc.options, true); Nazwy.poStarcie(mc); }
		if (poStarcie && !zLaunchera && !Kurtyna.trwa()) { zLaunchera = true; Sceny.zLaunchera(mc); }
		while (edytor.consumeClick()) if (mc.screen == null) mc.setScreen(new EdytorHud(null));
		while (mapa.consumeClick()) if (mc.screen == null && mc.player != null) mc.setScreen(new MapaOkno(null));
		while (shadery.consumeClick()) if (mc.screen == null) mc.setScreen(new Shadery(null));
		while (punkt.consumeClick()) if (mc.screen == null && mc.player != null) { if (Punkty.l.size() < Punkty.MAKS) mc.setScreen(new PunktOkno(null, Punkty.nowy(mc), true)); else mc.player.displayClientMessage(Component.literal(Ustawienia.t("Masz już 60 punktów. Usuń któryś na mapie (N).", "You already have 60 points. Delete one on the map (N).")), true); }
		while (kolo.consumeClick()) if (mc.screen == null && mc.player != null) mc.setScreen(new Kolo(null, false));
		while (stoper.consumeClick()) if (stoperOd < 0) stoperOd = System.currentTimeMillis(); else { stoperMa += System.currentTimeMillis() - stoperOd; stoperOd = -1; }
		while (menu.consumeClick()) if (mc.screen == null) mc.setScreen(new Menu(null));
		if (mc.player != null && Ustawienia.u.sprint && mc.screen == null) mc.options.keySprint.setDown(true);
		if (mc.player != null && Ustawienia.u.skradanie && mc.screen == null) mc.options.keyShift.setDown(true);
		// Zoom zmienia zwykłe pole widzenia gry, bez ingerencji w silnik, więc działa razem z Sodium i shaderami.
		boolean chce = mc.player != null && mc.screen == null && zoom.isDown();
		if (chce && fovPrzed < 0) { fovPrzed = mc.options.fov().get(); mc.options.fov().set(30); }
		else if (!chce) oddal(mc);
	}
	/** Iris też ma okno shaderów pod O. Zostaje nasze, a Iris dalej da się przypisać w opcjach. */
	private static void wolneO(Minecraft mc) { for (KeyMapping k : mc.options.keyMappings) if (k.getName().equals("iris.keybind.shaderPackSelection") && k.isDefault()) { k.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN); KeyMapping.resetMapping(); } }
	private static final long[] PORY = {0, 1000, 6000, 12700, 18000}; static long prawdziwa;
	/** Pora dnia tylko na ekranie gracza. Świat i serwer mają swoją. */
	private static void pora(Minecraft mc) { if (mc.level == null) return; long t = mc.level.getDayTime(); int p = Math.floorMod(Ustawienia.u.pora, 5); if (p == 0) { prawdziwa = t; return; } if (t % 24000 != PORY[p] && t % 24000 != PORY[p] + 1) prawdziwa = t; mc.level.getLevelData().setDayTime(t - Math.floorMod(t, 24000L) + PORY[p]); }
	private static void oddal(Minecraft mc) { if (fovPrzed >= 0) { mc.options.fov().set(fovPrzed); fovPrzed = -1; } }

	/** Pełna jasność: gra pokazuje jaskinie jak w dzień. wl = false na chwilę zapisu ustawień i po wyłączeniu. */
	public static void jasnosc(net.minecraft.client.Options o, boolean wl) { if (Ustawienia.u.jasno) ((app.fhclient.mixin.OpcjaMixin) (Object) o.gamma()).fhclient$ustaw(wl ? 15.0 : Ustawienia.u.jasnoscPrzed); }

	/** Raz na klatkę, zanim gra zacznie ją rysować. */
	public static void klatka() { Teren.klatka(); Minecraft mc = Minecraft.getInstance(); if (mc.player == null || mc.level == null) return; Staty.klatka(mc); TestFps.klatka(mc); if (Sceny.trwa()) Sceny.klatka(mc); }
	/** HUD odświeżamy rzadziej niż obraz tylko wtedy, gdy nic na nim nie musi iść równo z kamerą. */
	static boolean spokojny(Minecraft mc) { return Ustawienia.u.szybkiHud && Ustawienia.u.bujanie == 0 && !Kurtyna.trwa() && !Czekanie.znika(); }
	/** To, na co gracz patrzy zaraz po kliknięciu: wybrany przedmiot i klawisze. Po zmianie HUD odświeża się od razu. */
	static int odcisk(Minecraft mc) { var o = mc.options; return slot(mc) | (o.keyUp.isDown() ? 16 : 0) | (o.keyDown.isDown() ? 32 : 0) | (o.keyLeft.isDown() ? 64 : 0) | (o.keyRight.isDown() ? 128 : 0) | (o.keyJump.isDown() ? 256 : 0) | (o.keyAttack.isDown() ? 512 : 0) | (o.keyUse.isDown() ? 1024 : 0) | (o.keyShift.isDown() ? 2048 : 0) | (o.keyPlayerList.isDown() ? 4096 : 0); }
	/** To, co musi iść równo z kamerą. */
	static void naZywo(GuiGraphics g) { Minecraft mc = Minecraft.getInstance(); if (mc.player != null && !mc.options.hideGui && !Sceny.trwa() && !(mc.screen instanceof EdytorHud)) Punkty.rysuj(g, mc); }

	private static void hud(GuiGraphics g) { if (!PROBA) { rysujHud(g); return; } long t = System.nanoTime(); rysujHud(g); hudCzas += System.nanoTime() - t; hudKlatki++; }
	static Plotno HUD = new Plotno(); private static final java.util.List<Modul> OSOBNO = new java.util.ArrayList<>(); private static long zlozony; private static int szer, wys;
	private static void rysujHud(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance(); if (mc.player == null) return; if (mc.screen == null) Kurtyna.rysuj(g, mc); Czekanie.znikaj(g, mc);
		TestFps.pasek(g, mc); if (Sceny.trwa()) { Sceny.pasek(g, mc); return; } if (TestFps.chowaHud()) return;
		if (mc.options.hideGui || mc.screen instanceof EdytorHud) return;
		Ustawienia u = Ustawienia.u;
		if (u.niskieHp && mc.player.getHealth() <= 6 && mc.player.isAlive()) ramka(g);
		if (!HudPamiec.zapis) Punkty.rysuj(g, mc);
		if (mc.getDebugOverlay().showDebugScreen()) return;
		long teraz = System.nanoTime(); int w = g.guiWidth(), h = g.guiHeight();
		if (teraz - zlozony > 33_000_000L || w != szer || h != wys) { zlozony = teraz; szer = w; wys = h; HUD = new Plotno(); OSOBNO.clear(); for (Modul m : Moduly.WSZYSTKIE) if (m.u().wl) { m.zloz(HUD, g, mc, false); if (m.osobno()) OSOBNO.add(m); } }
		boolean buja = u.bujanie > 0; if (buja) { kolysz(mc, u.bujanie); Poza.start(g, bujX, bujY, 1); } HUD.rysuj(g, mc); for (Modul m : OSOBNO) if (m.widac(mc) > .5f) m.rysuj(g, mc, false); if (buja) Poza.koniec(g);
		if (u.plynnyPasek) Skala.pasek(g, mc, slot(mc));
		if (!mc.options.getCameraType().isFirstPerson()) return;
		int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
		Celownik.rysuj(g, mc);
		if (u.znacznik && System.currentTimeMillis() - Staty.ostatnie < 180) for (int i = 4; i < 8; i++) for (int k = 0; k < 4; k++) { int a = k < 2 ? x - i : x + i - 1, b = (k & 1) == 0 ? y - i : y + i - 1; g.fill(a, b, a + 1, b + 1, 0xFFFFFFFF); }
	}

	private static int slot(Minecraft mc) { return ((app.fhclient.mixin.PlecakMixin) mc.player.getInventory()).fhclient$pole(); }
	private static float bujX, bujY, bujYaw, bujPit; private static long bujKiedy;
	/** HUD zostaje odrobinę w tyle za ruchem kamery, jakby był wyświetlany w hełmie. */
	private static void kolysz(Minecraft mc, int sila) {
		long t = System.nanoTime(); float d = Math.min(.1f, (t - bujKiedy) / 1e9f), a = mc.player.getYRot(), b = mc.player.getXRot(), dx = net.minecraft.util.Mth.wrapDegrees(a - bujYaw), dy = b - bujPit; if (t - bujKiedy > 300_000_000L) dx = dy = 0; bujKiedy = t; bujYaw = a; bujPit = b;
		float r = (float) Math.exp(-d * 9), m = sila * 1.6f; bujX = Math.max(-m, Math.min(m, (bujX - dx * sila * .05f) * r)); bujY = Math.max(-m, Math.min(m, (bujY - dy * sila * .05f) * r));
	}

	private static void ramka(GuiGraphics g) {
		int w = g.guiWidth(), h = g.guiHeight();
		for (int i = 0; i < 6; i++) { int k = (110 - i * 18) << 24 | 0xE01010, a = i * 2, b = a + 2; g.fill(a, a, w - a, b, k); g.fill(a, h - b, w - a, h - a, k); g.fill(a, b, b, h - b, k); g.fill(w - b, b, w - a, h - b, k); }
	}
}
