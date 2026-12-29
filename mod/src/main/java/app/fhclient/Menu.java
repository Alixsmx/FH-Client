package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** Menu FH Client: zakładki po lewej, opcje po prawej. */
final class Menu extends Ekran {
	private static final int CICHY = 0xFFA4A4AB, KARTA = 0xFF1B1B1E, NAD = 0xFF26262A, WYS = 24, BOK = 92;
	private static int zakladka; private static float przewin;
	private final Screen wroc; private final long start = System.currentTimeMillis();
	private final List<Wiersz> wiersze = new ArrayList<>(); private Wiersz suwak; private int x, y, w, h;

	Menu(Screen wroc) { this.wroc = wroc; }

	/** Jedna opcja. wartosc: tekst po prawej; wl: przełącznik; ile: suwak 0-1. */
	private static final class Wiersz {
		String nazwa; Supplier<String> wartosc; BooleanSupplier wl; DoubleSupplier ile; DoubleConsumer ustaw; Consumer<Boolean> klik; float anim = -1; int x, y, w;
	}
	private Wiersz nowy(String n) { Wiersz r = new Wiersz(); r.nazwa = n; wiersze.add(r); return r; }
	private void wl(String n, BooleanSupplier g, Consumer<Boolean> s) { Wiersz r = nowy(n); r.wl = g; r.klik = b -> s.accept(!g.getAsBoolean()); }
	private void wybor(String n, Supplier<String> g, Consumer<Integer> s) { Wiersz r = nowy(n); r.wartosc = g; r.klik = b -> s.accept(b ? 1 : -1); }
	private void suwak(String n, int a, int b, String j, Supplier<Integer> g, Consumer<Integer> s) { Wiersz r = nowy(n); r.wartosc = () -> g.get() + j; r.ile = () -> (g.get() - a) / (double) (b - a); r.ustaw = v -> s.accept((int) Math.round(a + v * (b - a))); }
	private void akcja(String n, Runnable s) { nowy(n).klik = b -> s.run(); }
	private void info(String n, Supplier<String> g) { nowy(n).wartosc = g; }

	private static String[] zakladki() { return new String[]{"HUD", "PvP", t("Celownik", "Crosshair"), t("Rozgrywka", "Gameplay"), t("Wydajność", "Performance"), t("Trener", "Trainer"), t("Wygląd", "Appearance")}; }

	private void zbuduj() {
		wiersze.clear(); suwak = null; Ustawienia u = Ustawienia.u; var o = minecraft.options;
		switch (zakladka) {
			case 0, 1 -> {
				akcja(t("Ułóż na ekranie", "Arrange on screen"), () -> { if (minecraft.player != null) minecraft.setScreen(new EdytorHud(this)); });
				akcja(t("Przywróć domyślne", "Reset to default"), () -> { Moduly.WSZYSTKIE.forEach(Modul::domyslnie); zbuduj(); });
				for (Modul m : Moduly.WSZYSTKIE) if (m.pvp == (zakladka == 1)) wl(m.nazwa(), () -> m.u().wl, b -> m.u().wl = b);
			}
			case 2 -> {
				String[] typy = {t("Zwykły", "Vanilla"), t("Krzyżyk z kropką", "Cross with dot"), t("Krzyżyk", "Cross"), t("Kropka", "Dot"), t("Kółko", "Circle")};
				wybor(t("Kształt", "Shape"), () -> typy[Math.floorMod(u.celownik, 5)], k -> u.celownik = Math.floorMod(u.celownik + k, 5));
				wl(t("Znacznik trafienia", "Hit marker"), () -> u.znacznik, b -> u.znacznik = b);
				suwak(t("Wielkość", "Size"), 1, 12, "", () -> u.celownikWielkosc, v -> u.celownikWielkosc = v);
				suwak(t("Przerwa", "Gap"), 0, 8, "", () -> u.celownikPrzerwa, v -> u.celownikPrzerwa = v);
			}
			case 3 -> {
				wl(t("Automatyczny sprint", "Auto sprint"), () -> u.sprint, b -> { u.sprint = b; if (!b) o.keySprint.setDown(false); });
				wl(t("Bez trzęsienia po ciosie", "No hurt shake"), () -> o.damageTiltStrength().get() == 0, b -> { o.damageTiltStrength().set(b ? 0.0 : 1.0); o.save(); });
				wl(t("Bez bujania kamery", "No view bobbing"), () -> !o.bobView().get(), b -> { o.bobView().set(!b); o.save(); });
				wl(t("Ciągłe skradanie", "Always sneak"), () -> u.skradanie, b -> { u.skradanie = b; if (!b) o.keyShift.setDown(false); });
				wl(t("Pełna jasność w opcjach", "Max brightness"), () -> o.gamma().get() >= 1, b -> zmien(o.gamma(), b ? 1.0 : .5));
				wl(t("Stałe FOV przy biegu", "Static FOV"), () -> o.fovEffectScale().get() == 0, b -> zmien(o.fovEffectScale(), b ? 0.0 : 1.0));
				wl(t("Ramka przy niskim HP", "Low health border"), () -> u.niskieHp, b -> u.niskieHp = b);
				info(t("Przybliżenie", "Zoom"), () -> t("przytrzymaj ", "hold ") + "C");
				info(t("Zmiana klawiszy", "Change keys"), () -> t("Opcje > Sterowanie", "Options > Controls"));
			}
			case 4 -> {
				akcja(t("Najwięcej FPS", "Most FPS"), () -> tryb(8, 5, .5, 2, 0, false, 0)); akcja(t("Zrównoważony", "Balanced"), () -> tryb(12, 6, 1, 1, 1, false, 1));
				akcja(t("Najładniejszy", "Best looking"), () -> tryb(32, 10, 1.5, 0, 2, true, 3)); info("FPS", () -> "" + minecraft.getFps());
				suwak(t("Zasięg renderowania", "Render distance"), 2, 32, "", () -> o.renderDistance().get(), v -> zmien(o.renderDistance(), v));
				suwak(t("Zasięg symulacji", "Simulation distance"), 5, 32, "", () -> o.simulationDistance().get(), v -> zmien(o.simulationDistance(), v));
				suwak(t("Zasięg bytów", "Entity distance"), 50, 500, "%", () -> (int) Math.round(o.entityDistanceScaling().get() * 100), v -> zmien(o.entityDistanceScaling(), Math.round(v / 25.0) * .25));
				suwak(t("Limit FPS", "FPS limit"), 3, 26, "0", () -> o.framerateLimit().get() / 10, v -> zmien(o.framerateLimit(), v * 10));
				wl(t("Cienie bytów", "Entity shadows"), () -> o.entityShadows().get(), b -> zmien(o.entityShadows(), b)); wl("V-Sync", () -> o.enableVsync().get(), b -> zmien(o.enableVsync(), b));
				wybor(t("Cząsteczki", "Particles"), () -> new String[]{t("Wszystkie", "All"), t("Mniej", "Decreased"), t("Minimum", "Minimal")}[o.particles().get().ordinal()], k -> zmien(o.particles(), kolejny(o.particles().get(), k)));
				wybor(t("Chmury", "Clouds"), () -> new String[]{t("Wyłączone", "Off"), t("Szybkie", "Fast"), t("Ładne", "Fancy")}[o.cloudStatus().get().ordinal()], k -> zmien(o.cloudStatus(), kolejny(o.cloudStatus().get(), k)));
			}
			case 5 -> {
				info(t("Trafienia", "Hits"), () -> "" + Staty.trafienia); info(t("Celność", "Accuracy"), () -> Staty.celnosc() + "%");
				info(t("Najlepsze combo", "Best combo"), () -> "" + Staty.najCombo); info(t("Średni zasięg", "Average reach"), () -> String.format(Locale.ROOT, "%.2f m", Staty.sredniZasieg()));
				info(t("Najwyższe CPS", "Highest CPS"), () -> "" + Staty.najCps); akcja(t("Zacznij od nowa", "Start over"), Staty::zeruj);
			}
			default -> {
				String[] nazwy = {t("Biały", "White"), t("Pomarańczowy", "Orange"), t("Żółty", "Yellow"), t("Zielony", "Green"), t("Niebieski", "Blue"), t("Fioletowy", "Purple"), t("Różowy", "Pink"), t("Czerwony", "Red")};
				wybor(t("Kolor menu", "Menu color"), () -> nazwy[Math.floorMod(u.kolor, nazwy.length)], k -> u.kolor = Math.floorMod(u.kolor + k, nazwy.length));
				wybor(t("Kolor napisów", "Text color"), () -> nazwy[Math.floorMod(u.kolorHud, nazwy.length)], k -> u.kolorHud = Math.floorMod(u.kolorHud + k, nazwy.length));
				wl(t("Tęczowe napisy", "Rainbow text"), () -> u.tecza, b -> u.tecza = b);
				wybor(t("Język", "Language"), () -> t("Polski", "English"), k -> { u.angielski = !u.angielski; zbuduj(); });
				suwak(t("Tło elementów", "HUD background"), 0, 100, "%", () -> u.tlo, v -> u.tlo = v);
				suwak(t("Wielkość HUD-u", "HUD size"), 50, 200, "%", () -> u.wielkosc, v -> u.wielkosc = v);
				wl(t("Cień tekstu", "Text shadow"), () -> u.cien, b -> u.cien = b);
			}
		}
	}

	private static <T> void zmien(OptionInstance<T> o, T v) { if (!o.get().equals(v)) o.set(v); }
	private static <E extends Enum<E>> E kolejny(E e, int k) { E[] w = e.getDeclaringClass().getEnumConstants(); return w[Math.floorMod(e.ordinal() + k, w.length)]; }
	private static <E extends Enum<E>> void nr(OptionInstance<E> o, int i) { zmien(o, o.get().getDeclaringClass().getEnumConstants()[i]); }
	/** Jednym kliknięciem ustawia opcje, które najmocniej wpływają na FPS. */
	private void tryb(int zasieg, int symulacja, double byty, int czasteczki, int chmury, boolean cienie, int biomy) {
		var o = minecraft.options; zmien(o.renderDistance(), zasieg); zmien(o.simulationDistance(), symulacja); zmien(o.entityDistanceScaling(), byty); nr(o.particles(), czasteczki); nr(o.cloudStatus(), chmury);
		zmien(o.entityShadows(), cienie); zmien(o.biomeBlendRadius(), biomy); zmien(o.enableVsync(), false); zmien(o.framerateLimit(), 260); o.save();
	}

	@Override protected void init() { w = Math.min(430, width - 16); h = Math.min(238, height - 16); x = (width - w) / 2; y = (height - h) / 2; zbuduj(); }

	private int maks() { return Math.max(0, (wiersze.size() + 1) / 2 * (WYS + 4) - 4 - (h - 44)); }
	private static boolean w(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

	@Override void klik(double mx, double my, int guzik) {
		String[] z = zakladki();
		for (int i = 0; i < z.length; i++) if (w(mx, my, x + 6, y + 36 + i * 22, BOK - 12, 20)) { zakladka = i; przewin = 0; zbuduj(); return; }
		if (!w(mx, my, x + BOK, y + 34, w - BOK, h - 44)) return;
		for (Wiersz r : wiersze) if (w(mx, my, r.x, r.y, r.w, WYS)) { if (r.ustaw != null) { suwak = r; ciagnij(mx, my); } else if (r.klik != null) r.klik.accept(guzik != 1); return; }
	}
	@Override void ciagnij(double mx, double my) { if (suwak != null) suwak.ustaw.accept(Math.max(0, Math.min(1, (mx - suwak.x - 6) / (suwak.w - 12)))); }
	@Override void pusc() { suwak = null; }
	@Override boolean klawisz(int kod) { if (kod == GLFW.GLFW_KEY_RIGHT_SHIFT) { onClose(); return true; } return false; }
	@Override public boolean mouseScrolled(double a, double b, double c, double d) { przewin = (float) Math.max(0, Math.min(maks(), przewin - d * 18)); return true; }

	@Override public void render(GuiGraphics g, int mx, int my, float d) {
		float wejscie = Math.min(1, (System.currentTimeMillis() - start) / 140f); int kolor = Ustawienia.akcent();
		g.fill(0, 0, width, height, (int) (wejscie * 0x88) << 24);
		int y = this.y + Math.round((1 - wejscie) * (1 - wejscie) * 10), dy = y - this.y;
		ramka(g, x, y, w, h, 0xF2101012); g.fill(x + BOK - 1, y + 8, x + BOK, y + h - 8, 0xFF26262A);
		Poza.start(g, x + 12, y + 11, 1.4f); g.drawString(font, "FH", 0, 0, kolor, false); g.drawString(font, "Client", 15, 0, 0xFFFFFFFF, false); Poza.koniec(g);
		String[] z = zakladki();
		for (int i = 0; i < z.length; i++) {
			int by = y + 36 + i * 22; boolean n = w(mx, my, x + 6, by, BOK - 12, 20);
			if (i == zakladka) ramka(g, x + 6, by, BOK - 12, 20, kolor);
			g.drawString(font, z[i], x + 13, by + 6, i == zakladka ? 0xFF000000 : n ? 0xFFFFFFFF : CICHY, false);
		}
		g.drawString(font, z[zakladka], x + BOK + 10, y + 14, 0xFFFFFFFF, false);
		int gx = x + BOK + 10, gy = y + 34, kw = (w - BOK - 24) / 2; przewin = Math.min(przewin, maks());
		g.enableScissor(gx, gy, x + w - 8, y + h - 10);
		for (int i = 0; i < wiersze.size(); i++) {
			Wiersz r = wiersze.get(i); r.x = gx + (i % 2) * (kw + 4); r.w = kw; r.y = gy + i / 2 * (WYS + 4) - Math.round(przewin) - dy;
			int ry = r.y + dy; if (ry + WYS < gy || ry > y + h) continue;
			boolean n = (r.klik != null || r.ustaw != null) && w(mx, my, r.x, ry, r.w, WYS) && w(mx, my, gx, gy, w, h - 44);
			ramka(g, r.x, ry, r.w, WYS, n ? NAD : KARTA); int prawo = r.x + r.w - 7;
			if (r.wl != null) {
				float cel = r.wl.getAsBoolean() ? 1 : 0; r.anim = r.anim < 0 ? cel : r.anim + (cel - r.anim) * Math.min(1, d * .5f); prawo -= 20;
				ramka(g, prawo, ry + 7, 20, 10, cel > 0 ? kolor : 0xFF3A3A40); int k = prawo + 1 + Math.round(r.anim * 10); ramka(g, k, ry + 8, 8, 8, cel > 0 ? 0xFF101012 : 0xFFFFFFFF);
			} else if (r.wartosc != null) { String s = r.wartosc.get(); prawo -= font.width(s); g.drawString(font, s, prawo, ry + (r.ile != null ? 5 : 8), r.klik != null || r.ile != null ? kolor : 0xFFFFFFFF, false); }
			if (r.ile != null) { int a = r.x + 6, b = r.x + r.w - 6; g.fill(a, ry + 18, b, ry + 20, 0xFF3A3A40); g.fill(a, ry + 18, a + (int) ((b - a) * r.ile.getAsDouble()), ry + 20, kolor); }
			String s = r.nazwa; int max = prawo - r.x - 12; if (font.width(s) > max) s = font.plainSubstrByWidth(s, max - 6) + "...";
			g.drawString(font, s, r.x + 7, ry + (r.ile != null ? 5 : 8), 0xFFFFFFFF, false);
		}
		g.disableScissor();
		if (zakladka == 2) FHClient.celownik(g, x + w - 24, y + 17, Ustawienia.u.celownik);
		int m = maks(); if (m > 0) { int dl = h - 44, s = Math.max(16, dl * dl / (dl + m)); g.fill(x + w - 5, gy + Math.round((dl - s) * przewin / m), x + w - 3, gy + Math.round((dl - s) * przewin / m) + s, 0xFF55555C); }
	}
	/** Prostokąt ze ściętymi rogami o jeden piksel. */
	private static void ramka(GuiGraphics g, int x, int y, int w, int h, int k) { g.fill(x + 1, y, x + w - 1, y + 1, k); g.fill(x, y + 1, x + w, y + h - 1, k); g.fill(x + 1, y + h - 1, x + w - 1, y + h, k); }

	@Override public void onClose() { Ustawienia.zapisz(); minecraft.options.save(); minecraft.setScreen(wroc); }
}
