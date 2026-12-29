package app.fhclient;

import static app.fhclient.Ustawienia.t;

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

/** Ekran startowy FH Client oraz logo i głowa gracza w prawym górnym rogu pozostałych menu. */
public final class Glowny extends Ekran {
	private static final int BIALY = 0xFFFFFFFF, CICHY = 0xFFB9B9C2;
	private static long pierwszy;
	private record Guzik(String nazwa, String ikona, boolean glowny, Runnable akcja, int x, int y, int w, int h) { boolean ma(double a, double b) { return a >= x && b >= y && a < x + w && b < y + h; } }
	private final List<Guzik> guziki = new ArrayList<>(); private int klawisz = -1;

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
		String n = mc.getUser().getName(); int wn = r.szerG(n), w = Math.max(wn, r.szerG("FH Client") + 20) + 58, x = r.w - w - 12, y = 12;
		r.ramka(x, y, w, 44, 8, 0xE6101012, 0xFF6A6A74); r.wGrze(() -> Glowa.rysuj(r.g, mc, r.gra(x + 8), r.gra(y + 8), Math.max(8, r.gra(28))));
		r.gruby(n, x + 46, y + 15, BIALY); r.g.drawString(r.f, Rys.t("\ue000", "znak", r.p), x + 46, y + 27, Ustawienia.akcent(), false); r.gruby("FH Client", x + 60, y + 31, CICHY);
	}
	static void naklejka(GuiGraphics g, Minecraft mc, Screen e) {
		if (mc.screen != e) return; Rys r = Rys.start(g, mc); if (r.w > 620) rog(r, mc); if (e instanceof PauseScreen) logo(r, 24, 34, Ustawienia.akcent()); r.koniec();
	}

	private void ukladaj(Rys r) {
		guziki.clear(); int w = 250, x = Math.max(24, r.w / 12), y = Math.max(150, r.h / 2 - 62), o = 42;
		guziki.add(new Guzik(t("Tryb jednoosobowy", "Singleplayer"), Ikony.PLAY, true, () -> minecraft.setScreen(new SelectWorldScreen(this)), x, y, w, 36));
		guziki.add(new Guzik(t("Tryb wieloosobowy", "Multiplayer"), Ikony.GLOBE, false, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)), x, y + o, w, 36));
		guziki.add(new Guzik("FH Client", Ikony.SPARKLE, false, () -> minecraft.setScreen(new Menu(this)), x, y + 2 * o, w, 36));
		guziki.add(new Guzik(t("Układ HUD-u", "Arrange HUD"), Ikony.LAYOUT, false, () -> minecraft.setScreen(new EdytorHud(this)), x, y + 3 * o, w, 36));
		guziki.add(new Guzik(t("Ustawienia gry", "Options"), Ikony.GEAR_SIX, false, () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)), x, y + 4 * o, w - 92, 36));
		guziki.add(new Guzik(t("Wyjdź", "Quit"), Ikony.POWER, false, minecraft::stop, x + w - 86, y + 4 * o, 86, 36));
	}
	@Override void klik(double mx, double my, int guzik) { double a = Rys.mysz(minecraft, mx), b = Rys.mysz(minecraft, my); for (Guzik k : List.copyOf(guziki)) if (guzik == 0 && k.ma(a, b)) { k.akcja.run(); return; } }
	@Override boolean klawisz(int kod) {
		if (kod == org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN || kod == org.lwjgl.glfw.GLFW.GLFW_KEY_TAB) { klawisz = (klawisz + 1) % guziki.size(); return true; } if (kod == org.lwjgl.glfw.GLFW.GLFW_KEY_UP) { klawisz = Math.floorMod(klawisz - 1, guziki.size()); return true; }
		if ((kod == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || kod == org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE) && klawisz >= 0) { guziki.get(klawisz).akcja.run(); return true; } return false;
	}
	@Override public boolean shouldCloseOnEsc() { return false; }

	@Override public void render(GuiGraphics g, int mx, int my, float d) {
		if (pierwszy == 0) pierwszy = System.currentTimeMillis(); renderPanorama(g, d); int kolor = Ustawienia.akcent();
		Rys r = Rys.start(g, minecraft); double a = Rys.mysz(minecraft, mx), b = Rys.mysz(minecraft, my); ukladaj(r);
		for (int i = 0; i < 10; i++) g.fill(0, 0, r.w / 2 - i * r.w / 24, r.h, 0x16000000); Swieta.rysuj(g, r.w, r.h);
		int x = guziki.get(0).x, y = guziki.get(0).y;
		Poza.start(g, x, y - 92, 2); logo(r, 0, 12, kolor); Poza.koniec(g);
		Swieta.Okres o = Swieta.okres(); r.gruby(o == Swieta.Okres.NOWY_ROK ? "Happy New Year " + Swieta.rok() + "!" : o == Swieta.Okres.SWIETA ? t("Wesołych Świąt!", "Merry Christmas!") : "Minecraft " + minecraft.getLaunchedVersion().replaceFirst("^fabric-loader-[\\d.]+-", ""), x + 2, y - 26, o == Swieta.Okres.ZWYKLY ? CICHY : 0xFFFFE9B0);
		for (int i = 0; i < guziki.size(); i++) {
			Guzik k = guziki.get(i); boolean n = k.ma(a, b) || i == klawisz; if (k.glowny) { r.prost(k.x, k.y + 3, k.w, k.h, 8, Rys.miks(kolor, 0xFF000000, .5f)); r.ramka(k.x, k.y, k.w, k.h, 8, n ? Rys.miks(kolor, BIALY, .25f) : kolor, n ? BIALY : Rys.miks(kolor, BIALY, .45f)); }
			else r.ramka(k.x, k.y, k.w, k.h, 8, n ? 0xF22A2A30 : 0xE6131315, n ? BIALY : 0xFF6A6A74);
			int c = k.glowny ? 0xFF000000 : BIALY; r.ikona(k.ikona, k.x + 21, k.y + k.h / 2, k.glowny ? c : kolor); r.gruby(k.nazwa, k.x + 37, k.y + k.h / 2, c);
		}
		rog(r, minecraft); r.tekst(t("Nieoficjalny klient. Nie jest produktem Mojang ani Microsoft.", "Unofficial client. Not a Mojang or Microsoft product."), 12, r.h - 12, 0x99FFFFFF);
		long od = System.currentTimeMillis() - pierwszy; if (od < 500) g.fill(0, 0, r.w, r.h, (int) (255 * (1 - od / 500f)) << 24);
		r.koniec();
	}
}
