package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Ekran startowy FH Client oraz logo i głowa gracza w prawym górnym rogu pozostałych menu. */
public final class Glowny extends Okno {
	private static final int CICHY = 0xFFB9B9C2;
	private record Swiat(String folder, String nazwa, long kiedy) { }
	private Swiat ostatni; private int wybrany = -1; private final List<Runnable> kolejne = new ArrayList<>();
	Glowny() { super(null, "", ""); }

	public static Screen zamiast(Screen e) { return e instanceof TitleScreen && Ustawienia.u.naszeMenu ? new Glowny() : e; }
	/** Nick ze znaczkiem FH albo null, gdy to nie Ty. */
	public static Component zeZnaczkiem(PlayerInfo p, Component nick) {
		Minecraft mc = Minecraft.getInstance(); if (!Ustawienia.u.znaczek || mc.player == null || mc.getConnection() == null || p != mc.getConnection().getPlayerInfo(mc.player.getUUID())) return null;
		return Component.empty().append(znak(mc)).append(" ").append(nick);
	}
	private static Component znak(Minecraft mc) { return Rys.t("\ue000", "znak", Math.max(1, Math.min(6, (int) Math.round((double) mc.getWindow().getGuiScale())))); }

	static void logo(Rys r, int x, int y, int kolor) { r.tytul("FH", x, y, kolor); r.tytul("Client", x + r.f.width(Rys.t("FH ", "tytul", r.p)), y, BIALY); }

	/** Prawy górny róg: logo, napis, nick i głowa skina. */
	private static void rog(Rys r, Minecraft mc) {
		String n = mc.getUser().getName(); int wn = r.szerG(n), w = Math.max(wn, r.szerG("FH Client") + 20) + 52, x = r.w - w - 10, y = 10;
		r.ramka(x, y, w, 38, 8, 0xE6101012, 0xFF6A6A74); r.wGrze(() -> Glowa.rysuj(r.g, mc, r.gra(x + 7), r.gra(y + 7), Math.max(8, r.gra(24))));
		r.gruby(n, x + 40, y + 13, BIALY); r.g.drawString(r.f, Rys.t("\ue000", "znak", r.p), x + 40, y + 23, Ustawienia.akcent(), false); r.gruby("FH Client", x + 54, y + 27, CICHY);
	}
	static void naklejka(GuiGraphics g, Minecraft mc, Screen e) {
		if (mc.screen != e) return; Rys r = Rys.start(g, mc); if (r.w > 620) rog(r, mc); if (e instanceof PauseScreen) pauza(r, mc); r.koniec();
	}

	/** Lewy górny róg i prawa strona menu pauzy: logo, postać i to, gdzie teraz jest gracz. */
	private static void pauza(Rys r, Minecraft mc) {
		int x0 = Math.round(Math.max(16, mc.screen.width / 14) / (float) r.gra(1000) * 1000); PLOTNO.czysc(); PLOTNO.miejsce(0, 0, 1 / (float) mc.getWindow().getGuiScale()); float s = 34f * r.p / Litery.WYS; for (float[] q : new float[][]{Litery.F, Litery.H}) Litery.litera(PLOTNO, q, x0 * r.p, 26 * r.p, s, 0, BIALY, null); r.wGrze(() -> PLOTNO.rysuj(r.g, mc)); r.tytul("Client", x0 + 60, 43, BIALY); if (r.w < 760 || mc.player == null) return;
		int sz = 250, x = r.w - sz - 60, d = r.h - (int) Math.ceil(32 * mc.getWindow().getGuiScale() / (double) r.p), h = Math.min(330, r.h - 150), cx = x + sz / 2; for (int i = 0; i < 6; i++) r.g.fill(cx - 60 + i * 8, d - 58 + i, cx + 60 - i * 8, d - 57 + i, 0x30000000); r.wGrze(() -> net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(r.g, r.gra(cx - 110), r.gra(d - 60 - h), r.gra(cx + 110), r.gra(d - 50), Math.max(10, r.gra(Math.round(h / 2.3f))), .0625f, (float) (mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth()), (float) (mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight()), mc.player));
		r.ramka(x, d - 44, sz, 44, 9, 0xE6101012, 0xFF4A4A52); String sw = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : mc.getSingleplayerServer() != null ? mc.getSingleplayerServer().getWorldData().getLevelName() : ""; r.ikona(Ikony.GLOBE, x + 22, d - 22, BIALY); r.gruby(r.utnij(sw, sz - 56, true), x + 42, d - 29, BIALY); r.tekst(mc.player.getBlockX() + "  " + mc.player.getBlockY() + "  " + mc.player.getBlockZ() + t(", dzisiaj ", ", today ") + Czas.opis(Czas.dzis()), x + 42, d - 14, CICHY);
		r.wGrze(() -> { for (FHClient.Glowka k : FHClient.GLOWKI) if (Skiny.gotowy(k.s())) { int gx = k.b().getX() + 2, gy = k.b().getY() + 2; k.s().o.o.rysuj(r.g, gx, gy, 16, 16, 16, 16, 128, 128, k.b().active ? -1 : 0x60FFFFFF); k.s().o.o.rysuj(r.g, gx, gy, 80, 16, 16, 16, 128, 128, k.b().active ? -1 : 0x60FFFFFF); } });
	}
	@Override boolean panel() { return false; }
	@Override protected void init() {
		if (Czas.suma == null) Czas.policz(minecraft); ostatni = null; Path p = Modrinth.GRA.resolve("saves"); if (!Files.isDirectory(p)) return;
		try (DirectoryStream<Path> l = Files.newDirectoryStream(p)) { for (Path q : l) { Path d = q.resolve("level.dat"); if (!Files.exists(d)) continue; long k = Files.getLastModifiedTime(d).toMillis(); if (ostatni == null || k > ostatni.kiedy) ostatni = new Swiat(q.getFileName().toString(), q.getFileName().toString(), k); } } catch (IOException e) { /* bez skrótu do świata */ }
	}
	private void pozycja(String ikona, String nazwa, int x, int y, int w, int h, boolean glowny, Runnable akcja) { if (wybrany == kolejne.size()) r.prost(x - 3, y - 3, w + 6, h + 6, 9, BIALY); kolejne.add(akcja); guzik(ikona, nazwa, x, y, w, h, glowny, akcja); }

	@Override void rysuj() {
		int kolor = Ustawienia.akcent(), w0 = 286, x0 = Math.max(24, r.w / 16), y0 = Math.max(96, r.h / 2 - 76); GuiGraphics g = r.g; kolejne.clear();
		for (int i = 0; i < 14; i++) g.fill(0, 0, (x0 + w0 + 130) * (14 - i) / 14, r.h, 0x0E000000); Swieta.rysuj(g, r.w, r.h);
		// Znak FH jest rysowany z figur, więc jest ostry w każdej rozdzielczości.
		PLOTNO.czysc(); PLOTNO.miejsce(0, 0, 1 / (float) minecraft.getWindow().getGuiScale()); float s = 58f * r.p / Litery.WYS; int lx = x0 * r.p, ly = (y0 - 84) * r.p; for (float[] q : new float[][]{Litery.F, Litery.H}) { Litery.litera(PLOTNO, q, lx + 2 * r.p, ly + 3 * r.p, s, 0, 0x90000000, null); Litery.litera(PLOTNO, q, lx, ly, s, 0, BIALY, null); } r.wGrze(() -> PLOTNO.rysuj(g, minecraft));
		Poza.start(g, x0 + 100, y0 - 60, 2); r.tytul("Client", 0, 0, BIALY); Poza.koniec(g); Swieta.Okres o = Swieta.okres(); String zy = o == Swieta.Okres.NOWY_ROK ? "Happy New Year " + Swieta.rok() + "!" : o == Swieta.Okres.SWIETA ? t("Wesołych Świąt!", "Merry Christmas!") : t("Szybko, płynnie, po swojemu", "Fast, smooth, yours"); r.gruby(zy, x0 + 102, y0 - 31, o == Swieta.Okres.ZWYKLY ? CICHY : BIALY);
		int p2 = (w0 - 8) / 2; pozycja(Ikony.PLAY, t("Tryb jednoosobowy", "Singleplayer"), x0, y0, w0, 46, true, () -> minecraft.setScreen(new SelectWorldScreen(this))); pozycja(Ikony.GLOBE, t("Tryb wieloosobowy", "Multiplayer"), x0, y0 + 54, w0, 42, false, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
		pozycja(Ikony.PUZZLE_PIECE, t("Mody", "Mods"), x0, y0 + 104, p2, 42, false, () -> minecraft.setScreen(new MenuMody(this, "mod"))); pozycja(Ikony.SLIDERS_HORIZONTAL, "FH Client", x0 + p2 + 8, y0 + 104, p2, 42, false, () -> minecraft.setScreen(new Menu(this)));
		pozycja(Ikony.GEAR_SIX, t("Ustawienia", "Options"), x0, y0 + 154, p2, 42, false, () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options))); pozycja(Ikony.POWER, t("Wyjdź", "Quit"), x0 + p2 + 8, y0 + 154, p2, 42, false, minecraft::stop);
		gracz(); if (r.w > 700) karty();
		guzik(Ikony.DISCORD_LOGO, "Discord", x0, r.h - 42, 104, 32, false, Pomoc::discord); r.gruby("FH Client " + FHClient.wersja(), x0 + 116, r.h - 33, BIALY); r.tekst("Minecraft " + Nazwy.wersja() + ", " + loader(), x0 + 116, r.h - 19, CICHY); String n = t("Nieoficjalny klient. Nie jest produktem Mojang ani Microsoft.", "Unofficial client. Not a Mojang or Microsoft product."); if (r.w > 760) r.tekst(n, r.w - 24 - r.szer(n), r.h - 14, 0x88FFFFFF);
	}
	/** Fabric albo Quilt, zależnie od tego, co uruchomiło grę. */
	private static String loader() { return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("quilt_loader") ? "Quilt" : "Fabric"; }
	private static final Plotno PLOTNO = new Plotno();
	/** Prawy górny róg: kliknięcie otwiera profil. */
	private void gracz() {
		String n = minecraft.getUser().getName(), c = Czas.opis(Czas.razem()) + t(" w kliencie", " in client"); int w = Math.max(r.szerG(n), r.szer(c)) + 72, x = r.w - w - 20, y = 16; boolean nad = strefa(x, y, w, 40, () -> minecraft.setScreen(new Profil(this))); float m = ruch("gracz", nad);
		r.ramka(x, y, w, 40, 8, Rys.miks(0xE6101012, 0xF22A2A30, m), Rys.miks(0xFF4A4A52, BIALY, m)); r.wGrze(() -> Glowa.rysuj(r.g, minecraft, r.gra(x + 8), r.gra(y + 8), Math.max(8, r.gra(24)))); r.gruby(n, x + 41, y + 14, BIALY); r.tekst(c, x + 41, y + 27, CICHY); r.ikona(Ikony.CARET_RIGHT, x + w - 13, y + 20, Rys.miks(CICHY, BIALY, m));
		// Skróty stoją w jednym rzędzie z profilem.
		Object[][] k = {{Ikony.PUZZLE_PIECE, t("Mody i dodatki", "Mods and add-ons"), (Runnable) () -> minecraft.setScreen(new MenuMody(this, "mod"))}, {Ikony.SPARKLE, t("Shadery", "Shaders"), (Runnable) () -> minecraft.setScreen(new Shadery(this))}, {Ikony.LAYOUT, t("Układ HUD-u", "Arrange HUD"), (Runnable) () -> minecraft.setScreen(new EdytorHud(this))}, {Ikony.CROSSHAIR, t("Celownik", "Crosshair"), (Runnable) () -> minecraft.setScreen(new CelownikOkno(this, Ustawienia.u.celownik > Celownik.GOTOWYCH ? Ustawienia.u.celownik - 7 : -1))}, {Ikony.GAUGE, t("Test FPS", "FPS test"), (Runnable) () -> minecraft.setScreen(new TestOkno(this))}, {Ikony.TROPHY, t("Ranking FPS", "FPS ranking"), (Runnable) () -> minecraft.setScreen(new Ranking(this))}};
		for (int i = 0; i < k.length; i++) ikonka((String) k[i][0], (String) k[i][1], x - (k.length - i) * 45, y, 40, false, (Runnable) k[i][2]);
	}
	private void karty() {
		int w = 236, x = r.w - w - 24, y = r.h - 40; Czas.Suma s = Czas.suma;
		if (s != null && s.czas > 0) { y -= 62; r.ramka(x, y, w, 56, 9, 0xD6101012, 0xFF3A3A41); String[][] k = {{Czas.opis(s.czas * 50), t("w światach", "in worlds")}, {Profil.liczba(s.moby), t("mobów", "mobs")}, {Profil.liczba(s.bloki), t("bloków", "blocks")}}; int[] kx = {14, 114, 172}; for (int i = 0; i < 3; i++) { r.gruby(k[i][0], x + kx[i], y + 22, BIALY); r.tekst(k[i][1], x + kx[i], y + 37, CICHY); } }
		if (ostatni != null) { y -= 62; Swiat o = ostatni; boolean n = strefa(x, y, w, 56, () -> { try { minecraft.createWorldOpenFlows().openWorld(o.folder, () -> minecraft.setScreen(this)); } catch (Exception e) { dymek(t("Nie udało się wczytać świata", "Could not load the world")); } }); float m = ruch("swiat", n); r.ramka(x, y, w, 56, 9, Rys.miks(0xD6101012, 0xF22A2A30, m), Rys.miks(0xFF3A3A41, BIALY, m)); r.prost(x + 11, y + 11, 34, 34, 9, BIALY); r.ikona(Ikony.PLAY, x + 28, y + 28, CZARNY); r.gruby(r.utnij(o.nazwa, w - 70, true), x + 56, y + 21, BIALY); r.tekst(t("Wróć do ostatniego świata", "Back to your last world"), x + 56, y + 37, CICHY); }
	}
	@Override void ozdoby() { }
	@Override boolean klawisz(int kod) {
		int n = kolejne.size(); if (n == 0) return false; if (kod == GLFW.GLFW_KEY_DOWN || kod == GLFW.GLFW_KEY_TAB) { wybrany = (wybrany + 1) % n; return true; } if (kod == GLFW.GLFW_KEY_UP) { wybrany = Math.floorMod(wybrany - 1, n); return true; }
		if ((kod == GLFW.GLFW_KEY_ENTER || kod == GLFW.GLFW_KEY_SPACE) && wybrany >= 0) { kolejne.get(wybrany).run(); return true; } return false;
	}
	@Override public boolean shouldCloseOnEsc() { return false; }
}
