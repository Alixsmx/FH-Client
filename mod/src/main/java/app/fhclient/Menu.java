package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.lwjgl.glfw.GLFW;

/** Menu FH Client: zakładki po lewej, karty i opcje po prawej, a w rogu Twoja postać. */
final class Menu extends Ekran {
	private static final int CICHY = 0xFFA4A4AB, BIALY = 0xFFFFFFFF, CZARNY = 0xFF000000, PANEL = 0xFA0E0E10, KARTA = 0xFF1A1A1D, NAD = 0xFF242428, POLE = 0xFF313137, BOK = 190, ODST = 8;
	private static final String[] IKONY = {Ikony.SQUARES_FOUR, Ikony.SWORD, Ikony.CROSSHAIR, Ikony.GAME_CONTROLLER, Ikony.ROCKET_LAUNCH, Ikony.BARBELL, Ikony.PALETTE};
	private static int zakladka; private static float przewin, cel; private static String szukaj = "";
	private final Screen wroc; private final long start = System.currentTimeMillis(); private long ostatnio = start;
	private final List<Pole> pola = new ArrayList<>(); private Pole suwak; private Modul modul; private int x, y, w, h, wys; private float krok;

	Menu(Screen wroc) { this.wroc = wroc; }

	/** Jedna opcja na ekranie. rodzaj decyduje o wyglądzie, wymiary liczy ukladaj(). */
	private static final class Pole {
		String rodzaj, nazwa, ikona; Modul modul; Supplier<String> wartosc; BooleanSupplier wl; DoubleSupplier ile; DoubleConsumer ustaw; IntSupplier nr; IntConsumer wybierz; Runnable klik; float anim = -1, nad; int x, y, w, h, kol = 2;
		boolean ma(double a, double b) { return a >= x && b >= y && a < x + w && b < y + h; }
	}
	private Pole nowe(String rodzaj, String n, int kol, int h) { Pole p = new Pole(); p.rodzaj = rodzaj; p.nazwa = n; p.kol = kol; p.h = h; pola.add(p); return p; }
	private void wl(String n, BooleanSupplier g, Consumer<Boolean> s) { Pole p = nowe("wl", n, 2, 40); p.wl = g; p.klik = () -> s.accept(!g.getAsBoolean()); }
	private void wybor(String n, Supplier<String> g, IntConsumer s) { Pole p = nowe("wybor", n, 2, 40); p.wartosc = g; p.wybierz = s; }
	private void suwak(String n, int a, int b, String j, Supplier<Integer> g, Consumer<Integer> s) { Pole p = nowe("suwak", n, 2, 50); p.wartosc = () -> g.get() + j; p.ile = () -> (g.get() - a) / (double) (b - a); p.ustaw = v -> s.accept((int) Math.round(a + v * (b - a))); }
	private void akcja(String ikona, String n, int kol, Runnable s) { Pole p = nowe("akcja", n, kol, 40); p.ikona = ikona; p.klik = s; }
	private void info(String n, Supplier<String> g) { nowe("info", n, 2, 40).wartosc = g; }
	private void liczba(String n, Supplier<String> g) { nowe("liczba", n, 3, 74).wartosc = g; }
	private void kolory(String n, IntSupplier g, IntConsumer s) { Pole p = nowe("kolory", n, 1, 44); p.nr = g; p.wybierz = s; }

	private static String[] zakladki() { return new String[]{"HUD", "PvP", t("Celownik", "Crosshair"), t("Rozgrywka", "Gameplay"), t("Wydajność", "Performance"), t("Trener", "Trainer"), t("Wygląd", "Appearance")}; }

	private void zbuduj() {
		pola.clear(); suwak = null; Ustawienia u = Ustawienia.u; var o = minecraft.options;
		if (modul != null) {
			Ustawienia.Hud m = modul.u(); wl(t("Pokazuj na ekranie", "Show on screen"), () -> modul.u().wl, b -> modul.u().wl = b); wl(t("Tło pod elementem", "Background"), () -> !m.bezTla, b -> m.bezTla = !b);
			suwak(t("Wielkość", "Size"), 5, 30, "0%", () -> Math.round(m.s * 10), v -> m.s = v / 10f); akcja(Ikony.ARROWS_OUT_CARDINAL, t("Przesuń na ekranie", "Move on screen"), 2, () -> { modul.u().wl = true; EdytorHud e = new EdytorHud(this); e.pokaz(modul, false); minecraft.setScreen(e); }); pola.get(pola.size() - 1).h = 50;
			kolory(t("Kolor", "Color"), () -> m.kolor, k -> m.kolor = m.kolor == k ? -1 : k); akcja(Ikony.ARROW_COUNTER_CLOCKWISE, t("Przywróć domyślne", "Reset"), 2, () -> { modul.domyslnie(); zbuduj(); }); return;
		}
		String q = szukaj.toLowerCase(Locale.ROOT);
		if (!q.isEmpty()) { for (Modul m : Moduly.WSZYSTKIE) if (m.nazwa().toLowerCase(Locale.ROOT).contains(q)) karta(m); return; }
		switch (zakladka) {
			case 0, 1 -> { if (zakladka == 0) nowe("edytor", t("Ułóż HUD po swojemu", "Arrange your HUD"), 1, 64).klik = () -> minecraft.setScreen(new EdytorHud(this)); for (Modul m : Moduly.WSZYSTKIE) if (m.pvp == (zakladka == 1)) karta(m); }
			case 2 -> {
				Pole p = nowe("celownik", "", 1, 84); p.nr = () -> u.celownik; p.wybierz = k -> u.celownik = k;
				suwak(t("Wielkość", "Size"), 1, 12, "", () -> u.celownikWielkosc, v -> u.celownikWielkosc = v); suwak(t("Przerwa", "Gap"), 0, 8, "", () -> u.celownikPrzerwa, v -> u.celownikPrzerwa = v);
				wl(t("Znacznik trafienia", "Hit marker"), () -> u.znacznik, b -> u.znacznik = b);
				wl(t("Dźwięk trafienia", "Hit sound"), () -> u.dzwiek, b -> u.dzwiek = b);
			}
			case 3 -> {
				wl(t("Automatyczny sprint", "Auto sprint"), () -> u.sprint, b -> { u.sprint = b; if (!b) o.keySprint.setDown(false); });
				wl(t("Ciągłe skradanie", "Always sneak"), () -> u.skradanie, b -> { u.skradanie = b; if (!b) o.keyShift.setDown(false); });
				wl(t("Bez trzęsienia po ciosie", "No hurt shake"), () -> o.damageTiltStrength().get() == 0, b -> zmien(o.damageTiltStrength(), b ? 0.0 : 1.0));
				wl(t("Bez bujania kamery", "No view bobbing"), () -> !o.bobView().get(), b -> zmien(o.bobView(), !b));
				wl(t("Pełna jasność", "Fullbright"), () -> u.jasno, b -> { if (b) { u.jasnoscPrzed = Math.min(1, o.gamma().get()); u.jasno = true; FHClient.jasnosc(o, true); } else { FHClient.jasnosc(o, false); u.jasno = false; } });
				wl(t("Stałe FOV przy biegu", "Static FOV"), () -> o.fovEffectScale().get() == 0, b -> zmien(o.fovEffectScale(), b ? 0.0 : 1.0));
				wl(t("Ramka przy niskim HP", "Low health border"), () -> u.niskieHp, b -> u.niskieHp = b);
				wybor(t("Pora dnia", "Time of day"), () -> new String[]{t("Prawdziwa", "Real"), t("Ranek", "Morning"), t("Południe", "Noon"), t("Zachód słońca", "Sunset"), t("Noc", "Night")}[Math.floorMod(u.pora, 5)], k -> u.pora = Math.floorMod(u.pora + k, 5));
				wl(t("Bez deszczu i śniegu", "Hide rain and snow"), () -> u.bezDeszczu, b -> u.bezDeszczu = b); wl(t("Bez ognia na ekranie", "Hide fire overlay"), () -> u.bezOgnia, b -> u.bezOgnia = b); wl(t("Godzina na czacie", "Chat timestamps"), () -> u.godzinaCzatu, b -> u.godzinaCzatu = b);
				wl(t("Podświetlaj nowe przedmioty", "Highlight new items"), () -> u.noweRzeczy, b -> u.noweRzeczy = b); akcja(Ikony.TRASH, t("Odznacz przedmioty", "Unmark all items"), 2, () -> u.zaznaczone.clear());
				wl(t("Pokazuj moje punkty", "Show my points"), () -> u.punkty, b -> u.punkty = b); wl(t("Punkt w miejscu śmierci", "Point where I die"), () -> u.punktSmierci, b -> u.punktSmierci = b);
				wl(t("Zapisuj mapę okolicy", "Record the map"), () -> u.mapa, b -> u.mapa = b); suwak(t("Zbliżenie minimapy", "Minimap zoom"), 1, 4, "x", () -> u.mapaZoom, v -> u.mapaZoom = v); pola.get(pola.size() - 2).h = 50;
				info(t("Duża mapa", "Full map"), () -> "N"); info(t("Nowy punkt", "New point"), () -> "B"); info(t("Shadery", "Shaders"), () -> "O"); info(t("Zaznacz przedmiot w ekwipunku", "Mark item in inventory"), () -> "V");
				info(t("Menu", "Menu"), () -> t("prawy Shift", "right Shift")); info(t("Układanie HUD-u", "Arrange HUD"), () -> "H"); info(t("Przybliżenie", "Zoom"), () -> "C");
			}
			case 4 -> {
				akcja(Ikony.ROCKET_LAUNCH, t("Najwięcej FPS", "Most FPS"), 3, () -> tryb(8, 5, .5, 2, 0, false, 0)); akcja(Ikony.SLIDERS_HORIZONTAL, t("Zrównoważony", "Balanced"), 3, () -> tryb(12, 6, 1, 1, 1, false, 1)); akcja(Ikony.SPARKLE, t("Najładniejszy", "Best looking"), 3, () -> tryb(32, 10, 1.5, 0, 2, true, 3));
				akcja(Ikony.GAUGE, t("Zmierz, co daje FPS (45 s)", "Measure what boosts FPS (45 s)"), 2, () -> { if (minecraft.player != null) TestFps.start(minecraft); }); suwak(t("Pilnuj FPS (0: wyłączone)", "Keep FPS above (0: off)"), 0, 240, "", () -> u.cel, v -> u.cel = Math.round(v / 10f) * 10); pola.get(pola.size() - 2).h = 50;
				if (!TestFps.wyniki.isEmpty()) { for (TestFps.Proba p : TestFps.wyniki) info(p.nazwa, () -> (p.zysk > 0 ? "+" : "") + p.zysk + "% FPS"); akcja(Ikony.CHECK, t("Włącz to, co pomaga", "Apply what helps"), 2, () -> { TestFps.zastosuj(); o.save(); zbuduj(); }); }
				suwak(t("Zasięg renderowania", "Render distance"), 2, 32, "", () -> o.renderDistance().get(), v -> zmien(o.renderDistance(), v));
				suwak(t("Zasięg symulacji", "Simulation distance"), 5, 32, "", () -> o.simulationDistance().get(), v -> zmien(o.simulationDistance(), v));
				suwak(t("Zasięg bytów", "Entity distance"), 50, 500, "%", () -> (int) Math.round(o.entityDistanceScaling().get() * 100), v -> zmien(o.entityDistanceScaling(), Math.round(v / 25.0) * .25));
				suwak(t("Limit postaci", "Entity limit"), 0, 300, "", () -> u.limitBytow, v -> u.limitBytow = Math.round(v / 10f) * 10); suwak(t("Zasięg ozdób i przedmiotów", "Decoration range"), 0, 128, "", () -> u.zasiegOzdob, v -> u.zasiegOzdob = Math.round(v / 8f) * 8);
				suwak(t("Limit FPS", "FPS limit"), 3, 26, "0", () -> o.framerateLimit().get() / 10, v -> zmien(o.framerateLimit(), v * 10));
				wl(t("Cienie bytów", "Entity shadows"), () -> o.entityShadows().get(), b -> zmien(o.entityShadows(), b)); wl("V-Sync", () -> o.enableVsync().get(), b -> zmien(o.enableVsync(), b));
				wl(t("Światło na rogach (AO)", "Smooth lighting"), () -> o.ambientOcclusion().get(), b -> zmien(o.ambientOcclusion(), b)); suwak(t("Mieszanie biomów", "Biome blend"), 0, 7, "", () -> o.biomeBlendRadius().get(), v -> zmien(o.biomeBlendRadius(), v)); pola.get(pola.size() - 2).h = 50;
				wybor(t("Licznik FPS", "FPS counter"), () -> u.podbity ? t("Podbity, na pokaz", "Boosted, for show") : u.szczyt ? t("Szczyt", "Peak") : t("Średnia", "Average"), k -> { int i = Math.floorMod((u.podbity ? 2 : u.szczyt ? 1 : 0) + k, 3); u.podbity = i == 2; u.szczyt = i == 1; });
				wybor(t("Cząsteczki", "Particles"), () -> new String[]{t("Wszystkie", "All"), t("Mniej", "Decreased"), t("Minimum", "Minimal")}[o.particles().get().ordinal()], k -> zmien(o.particles(), kolejny(o.particles().get(), k)));
				wybor(t("Chmury", "Clouds"), () -> new String[]{t("Brak", "Off"), t("Szybkie", "Fast"), t("Ładne", "Fancy")}[o.cloudStatus().get().ordinal()], k -> zmien(o.cloudStatus(), kolejny(o.cloudStatus().get(), k)));
			}
			case 5 -> {
				liczba(t("Trafienia", "Hits"), () -> "" + Staty.trafienia); liczba(t("Celność", "Accuracy"), () -> Staty.celnosc() + "%"); liczba(t("Najlepsze combo", "Best combo"), () -> "" + Staty.najCombo);
				liczba(t("Średni zasięg", "Average reach"), () -> String.format(Locale.ROOT, "%.2f m", Staty.sredniZasieg())); liczba(t("Najwyższe CPS", "Highest CPS"), () -> "" + Staty.najCps); liczba(t("Ciosy bez trafienia", "Missed swings"), () -> "" + Staty.pudla);
				akcja(Ikony.ARROW_COUNTER_CLOCKWISE, t("Zacznij od nowa", "Start over"), 2, Staty::zeruj);
			}
			default -> {
				kolory(t("Kolor menu", "Menu color"), () -> u.kolor, k -> u.kolor = k); kolory(t("Kolor napisów", "Text color"), () -> u.tecza ? -1 : u.kolorHud, k -> { u.kolorHud = k; u.tecza = false; });
				kolory(t("Kolor ramek", "Frame color"), () -> u.kolorRamki, k -> u.kolorRamki = k); wl(t("Ramka elementów", "HUD frame"), () -> u.ramka, b -> u.ramka = b);
				wybor(t("Kształt ramki", "Frame shape"), () -> new String[]{t("Ścięte rogi", "Cut corners"), t("Ostre rogi", "Sharp"), t("Narożniki", "Brackets"), t("Pasek", "Side bar")}[Math.floorMod(u.ramkaStyl, 4)], k -> u.ramkaStyl = Math.floorMod(u.ramkaStyl + k, 4)); wybor(t("Kolor tła", "Background color"), () -> new String[]{t("Czarny", "Black"), t("Grafit", "Graphite"), t("Czerwony", "Red"), t("Zielony", "Green"), t("Niebieski", "Blue"), t("Fiolet", "Purple")}[Math.floorMod(u.kolorTla, 6)], k -> u.kolorTla = Math.floorMod(u.kolorTla + k, 6)); wl(t("Menu gry w stylu FH", "FH style game menus"), () -> u.naszeMenu, b -> u.naszeMenu = b);
				wl(t("Tęczowe napisy", "Rainbow text"), () -> u.tecza, b -> u.tecza = b); wl(t("Gładka czcionka", "Smooth font"), () -> u.gladka, b -> u.gladka = b);
				wl(t("Animacja startu FH", "FH startup animation"), () -> u.animacja, b -> u.animacja = b); wl(t("Cień napisów", "Text shadow"), () -> u.cien, b -> u.cien = b); wl(t("Znaczek FH przy nicku", "FH badge by your name"), () -> u.znaczek, b -> u.znaczek = b); wybor(t("Język", "Language"), () -> t("Polski", "English"), k -> { u.angielski = !u.angielski; zbuduj(); });
				suwak(t("Tło elementów", "HUD background"), 0, 100, "%", () -> u.tlo, v -> u.tlo = v); suwak(t("Wielkość HUD-u", "HUD size"), 50, 200, "%", () -> u.wielkosc, v -> u.wielkosc = v);
				akcja(Ikony.ARROW_COUNTER_CLOCKWISE, t("Domyślny HUD", "Default HUD"), 2, () -> Moduly.WSZYSTKIE.forEach(Modul::domyslnie));
			}
		}
	}
	private void karta(Modul m) { Pole p = nowe("modul", m.nazwa(), 3, 58); p.modul = m; p.ikona = m.ikona; p.wl = () -> m.u().wl; p.klik = () -> m.u().wl = !m.u().wl; }

	private static <T> void zmien(OptionInstance<T> o, T v) { if (!o.get().equals(v)) o.set(v); }
	private static <E extends Enum<E>> E kolejny(E e, int k) { E[] w = e.getDeclaringClass().getEnumConstants(); return w[Math.floorMod(e.ordinal() + k, w.length)]; }
	private static <E extends Enum<E>> void nr(OptionInstance<E> o, int i) { zmien(o, o.get().getDeclaringClass().getEnumConstants()[i]); }
	/** Jednym kliknięciem ustawia opcje, które najmocniej wpływają na FPS. */
	private void tryb(int zasieg, int symulacja, double byty, int czasteczki, int chmury, boolean cienie, int biomy) {
		var o = minecraft.options; zmien(o.renderDistance(), zasieg); zmien(o.simulationDistance(), symulacja); zmien(o.entityDistanceScaling(), byty); nr(o.particles(), czasteczki); nr(o.cloudStatus(), chmury);
		zmien(o.entityShadows(), cienie); Ustawienia.u.limitBytow = byty < 1 ? 60 : byty > 1 ? 0 : 150; Ustawienia.u.zasiegOzdob = byty < 1 ? 24 : byty > 1 ? 0 : 48; zmien(o.biomeBlendRadius(), biomy); zmien(o.enableVsync(), false); zmien(o.framerateLimit(), 260); o.save();
	}

	/** Liczy miejsca pól: kolejne pola o tej samej liczbie kolumn stają obok siebie. */
	private void ukladaj(int gx, int gy, int sz) {
		int py = gy, k = 0, kol = 0, rz = 0;
		for (Pole p : pola) {
			if (k > 0 && (p.kol != kol || k == kol || p.h != rz)) { py += rz + ODST; k = 0; }
			kol = p.kol; rz = p.h; int kw = (sz - (kol - 1) * ODST) / kol; p.x = gx + k * (kw + ODST); p.w = kw; p.y = py; k++;
		}
		wys = pola.isEmpty() ? 0 : py + rz - gy;
	}

	@Override protected void init() { zbuduj(); }

	@Override void klik(double mx, double my, int guzik) {
		double a = Rys.mysz(minecraft, mx), b = Rys.mysz(minecraft, my); String[] z = zakladki();
		if (a < x || b < y || a > x + w || b > y + h) return;
		if (a < x + BOK) { int i = (int) Math.floor((b - y - 62) / 32); if (i >= 0 && i < z.length) { zakladka = i; przewin = cel = 0; szukaj = ""; modul = null; zbuduj(); } return; }
		if (b < y + 62) { if (modul != null) { modul = null; przewin = cel = 0; zbuduj(); } return; }
		for (Pole p : pola) if (p.ma(a, b)) {
			if (p.modul != null && (guzik == 1 || a > p.x + p.w - 26 && b < p.y + 26)) { modul = p.modul; przewin = cel = 0; zbuduj(); return; }
			switch (p.rodzaj) {
				case "suwak" -> { suwak = p; ciagnij(mx, my); }
				case "wybor" -> p.wybierz.accept(guzik == 1 ? -1 : 1);
				case "kolory" -> { int i = (int) ((a - (p.x + p.w - 12 - Ustawienia.KOLORY.length * 26)) / 26); if (i >= 0 && i < Ustawienia.KOLORY.length) p.wybierz.accept(i); }
				case "celownik" -> p.wybierz.accept(Math.max(0, Math.min(4, (int) ((a - p.x) * 5 / p.w))));
				default -> { if (p.klik != null) p.klik.run(); }
			}
			return;
		}
	}
	@Override void ciagnij(double mx, double my) { if (suwak != null) suwak.ustaw.accept(Math.max(0, Math.min(1, (Rys.mysz(minecraft, mx) - suwak.x - 16) / (suwak.w - 32)))); }
	@Override void pusc() { suwak = null; }
	@Override boolean klawisz(int kod) {
		if (kod == GLFW.GLFW_KEY_ESCAPE && (modul != null || !szukaj.isEmpty())) { modul = null; szukaj = ""; zbuduj(); return true; }
		if (kod == GLFW.GLFW_KEY_BACKSPACE && !szukaj.isEmpty()) { szukaj = szukaj.substring(0, szukaj.length() - 1); przewin = cel = 0; zbuduj(); return true; }
		if (kod == GLFW.GLFW_KEY_RIGHT_SHIFT) { onClose(); return true; } return false;
	}
	/** Szukanie działa od razu po wpisaniu litery, bez klikania w pole. */
	@Override boolean znak(int c) { if (c < 32 || szukaj.length() > 20 || c == 32 && szukaj.isEmpty()) return false; modul = null; szukaj += Character.toString(c); przewin = cel = 0; zbuduj(); return true; }
	@Override public boolean mouseScrolled(double a, double b, double c, double d) { cel = (float) Math.max(0, Math.min(maks(), cel - d * 48)); return true; }
	private int maks() { return Math.max(0, wys - (h - 74)); }

	@Override public void render(GuiGraphics g, int mx, int my, float d) {
		long teraz = System.currentTimeMillis(); krok = Math.min(1, (teraz - ostatnio) / 70f); ostatnio = teraz; int kolor = Ustawienia.akcent();
		float we = Math.min(1, (teraz - start) / 180f); we = 1 - (1 - we) * (1 - we) * (1 - we);
		if (minecraft.player == null) renderPanorama(g, d); g.fill(0, 0, width, height, (int) (we * 0x8C) << 24);
		Rys r = Rys.start(g, minecraft); double a = Rys.mysz(minecraft, mx), b = Rys.mysz(minecraft, my);
		w = Math.min(800, r.w - 24); h = Math.min(456, r.h - 24); x = (r.w - w) / 2; y = (r.h - h) / 2 + Math.round((1 - we) * 14);
		r.ramka(x, y, w, h, 18, PANEL, 0xFF6A6A74); bok(r, a, b, kolor, mx, my);
		int gx = x + BOK + 18, gw = w - BOK - 36, gy = y + 62, gh = h - 74;
		String tyt = modul != null ? modul.nazwa() : !szukaj.isEmpty() ? szukaj : zakladki()[zakladka]; int tx = gx;
		if (modul != null) { r.ikona(Ikony.CARET_LEFT, gx + 6, y + 31, kolor); tx += 20; } r.tytul(r.utnij(tyt, 200, true), tx, y + 31, BIALY);
		r.prost(x + w - 18 - 170, y + 18, 170, 28, 9, KARTA); r.ikona(Ikony.MAGNIFYING_GLASS, x + w - 172, y + 32, CICHY); r.tekst(szukaj.isEmpty() ? t("Pisz, żeby szukać", "Type to search") : r.utnij(szukaj, 130, false) + (teraz / 500 % 2 == 0 ? "|" : ""), x + w - 158, y + 32, szukaj.isEmpty() ? CICHY : BIALY);
		cel = Math.min(cel, maks()); przewin += (cel - przewin) * krok * .6f; if (Math.abs(cel - przewin) < .5f) przewin = cel; ukladaj(gx, gy - Math.round(przewin), gw);
		r.wytnij(gx, gy, gw + 6, gh);
		for (Pole p : pola) {
			if (p.y + p.h < gy || p.y > gy + gh) continue;
			boolean n = p.ma(a, b) && b >= gy && b < gy + gh; p.nad += ((n ? 1 : 0) - p.nad) * krok; pole(r, p, a, b, kolor);
		}
		if (pola.isEmpty()) r.tekst(t("Nie ma takiej opcji", "Nothing found"), gx, gy + 12, CICHY);
		r.koniecWycinka();
		int m = maks(); if (m > 0) { int s = Math.max(24, gh * gh / (gh + m)); r.prost(x + w - 10, gy + Math.round((gh - s) * przewin / m), 4, s, 2, 0xFF4A4A52); }
		r.koniec();
	}

	private void pole(Rys r, Pole p, double a, double b, int kolor) {
		boolean zywe = p.klik != null || p.wybierz != null || p.ustaw != null; int sy = p.y + p.h / 2, pr = p.x + p.w - 14; boolean on = p.wl != null && p.wl.getAsBoolean();
		if (p.wl != null) { float c = on ? 1 : 0; p.anim = p.anim < 0 ? c : p.anim + (c - p.anim) * krok; }
		if (p.rodzaj.equals("edytor")) {
			r.prost(p.x, p.y, p.w, p.h, 12, Rys.miks(kolor, BIALY, p.nad * .18f)); r.prost(p.x + 14, p.y + 14, 36, 36, 10, CZARNY); r.ikona(Ikony.ARROWS_OUT_CARDINAL, p.x + 32, p.y + 32, kolor);
			r.gruby(p.nazwa, p.x + 62, p.y + 25, CZARNY); r.tekst(r.utnij(t("Przeciągnij każdy element tam, gdzie ma być. W grze: klawisz H", "Drag every element to where you want it. In game: H key"), p.w - 80, false), p.x + 62, p.y + 40, 0xCC000000); return;
		}
		if (p.rodzaj.equals("celownik")) { celowniki(r, p, a, b, kolor); return; }
		r.ramka(p.x, p.y, p.w, p.h, 8, zywe ? Rys.miks(KARTA, NAD, p.nad) : KARTA, zywe ? Rys.miks(0xFF35353B, BIALY, p.nad * .8f) : 0xFF2A2A2F);
		switch (p.rodzaj) {
			case "modul" -> {
				r.prost(p.x + 11, sy - 17, 34, 34, 10, Rys.miks(POLE, kolor, p.anim)); r.ikona(p.ikona, p.x + 28, sy, Rys.miks(CICHY, CZARNY, p.anim)); int max = p.w - 72;
				String s = p.nazwa; int c = Rys.miks(0xFFC9C9CF, BIALY, p.anim); int i = r.szerG(s) > max ? s.lastIndexOf(' ', s.length() - 2) : -1; while (i > 0 && r.szerG(s.substring(0, i)) > max) i = s.lastIndexOf(' ', i - 1);
				if (i > 0) { r.gruby(s.substring(0, i), p.x + 54, sy - 6, c); r.gruby(r.utnij(s.substring(i + 1), max, true), p.x + 54, sy + 6, c); } else r.gruby(r.utnij(s, max, true), p.x + 54, sy, c);
				if (p.nad > .05f) r.ikona(Ikony.GEAR_SIX, p.x + p.w - 14, p.y + 14, a > p.x + p.w - 26 && b < p.y + 26 ? BIALY : 0xFF8A8A92);
			}
			case "wl" -> { r.tekst(r.utnij(p.nazwa, p.w - 66, false), p.x + 14, sy, BIALY); int k = pr - 30; r.prost(k, sy - 8, 30, 16, 8, Rys.miks(POLE, kolor, p.anim)); r.kolo(k + 8 + Math.round(p.anim * 14), sy, 6, Rys.miks(0xFFD6D6DB, CZARNY, p.anim)); }
			case "wybor", "info" -> { String s = p.wartosc.get(); int sz = r.szerG(s); if (p.wybierz != null) { r.ikona(Ikony.CARET_RIGHT, pr - 4, sy, CICHY); pr -= 14; } r.gruby(s, pr - sz, sy, p.wybierz != null ? kolor : BIALY); r.tekst(r.utnij(p.nazwa, pr - sz - p.x - 22, false), p.x + 14, sy, BIALY); }
			case "suwak" -> { String s = p.wartosc.get(); r.tekst(p.nazwa, p.x + 14, p.y + 17, BIALY); r.gruby(s, pr - r.szerG(s), p.y + 17, kolor); int t0 = p.x + 16, sz = p.w - 32, q = (int) Math.round(sz * p.ile.getAsDouble()); r.prost(t0, p.y + 33, sz, 4, 2, POLE); if (q > 4) r.prost(t0, p.y + 33, q, 4, 2, kolor); r.kolo(t0 + q, p.y + 35, p == suwak ? 7 : 6, BIALY); }
			case "akcja" -> { r.ikona(p.ikona, p.x + 21, sy, kolor); r.gruby(r.utnij(p.nazwa, p.w - 48, true), p.x + 36, sy, BIALY); }
			case "liczba" -> { r.tytul(p.wartosc.get(), p.x + 14, p.y + 32, kolor); r.tekst(r.utnij(p.nazwa, p.w - 28, false), p.x + 14, p.y + 56, CICHY); }
			case "kolory" -> { r.tekst(p.nazwa, p.x + 14, sy, BIALY); int n = Ustawienia.KOLORY.length, k = p.x + p.w - 12 - n * 26; for (int i = 0; i < n; i++) { int cx = k + i * 26 + 13; if (p.nr.getAsInt() == i) { r.kolo(cx, sy, 11, BIALY); r.kolo(cx, sy, 10, KARTA); } r.kolo(cx, sy, p.nr.getAsInt() == i ? 7 : 8, Ustawienia.kolor(i)); } }
			default -> { }
		}
	}

	private void celowniki(Rys r, Pole p, double a, double b, int kolor) {
		String[] n = {t("Zwykły", "Vanilla"), t("Z kropką", "With dot"), t("Krzyżyk", "Cross"), t("Kropka", "Dot"), t("Kółko", "Circle")}; int kw = (p.w - 4 * ODST) / 5;
		for (int i = 0; i < 5; i++) {
			int kx = p.x + i * (kw + ODST); boolean w = p.nr.getAsInt() == i, nad = p.ma(a, b) && a >= kx && a < kx + kw; r.prost(kx, p.y, kw, p.h, 12, w ? kolor : nad ? NAD : KARTA); r.prost(kx + 2, p.y + 2, kw - 4, p.h - 4, 10, w ? 0xFF151517 : nad ? NAD : KARTA);
			int cx = kx + kw / 2, cy = p.y + 34; if (i == 0) { r.g.fill(cx - 7, cy - 1, cx + 7, cy + 1, BIALY); r.g.fill(cx - 1, cy - 7, cx + 1, cy + 7, BIALY); } else FHClient.celownik(r.g, cx, cy, i); r.srodek(n[i], cx, p.y + p.h - 15, w ? BIALY : CICHY);
		}
	}

	/** Lewa strona: logo, zakładki i krajobraz z bloków, na którym stoi postać gracza. */
	private void bok(Rys r, double a, double b, int kolor, int mx, int my) {
		int sx = x + 6, sy = y + 6, sw = BOK - 12, sh = h - 12, dol = sy + sh, wn = Math.max(0, sh - 62 - 7 * 32 - 4), gora = dol - wn;
		r.prost(sx, sy, sw, sh, 13, 0xFF161619); GuiGraphics g = r.g;
		if (wn > 60) {
			int ciemny = Rys.miks(0xFF161619, kolor, .55f); g.fillGradient(sx, gora, sx + sw, dol - 34, 0xFF161619, ciemny); int[] odl = {52, 40}; float[] m = {.36f, .2f};
			for (int i = 0; i < 2; i++) for (int k = 0; k * 8 < sw; k++) { int wy = odl[i] + (int) (Math.sin(k * .7 + i * 2) * 7 + Math.sin(k * 1.9 + i) * 4) / 4 * 4; g.fill(sx + k * 8, dol - wy, Math.min(sx + sw, sx + k * 8 + 8), dol - 26, Rys.miks(0xFF0C0C0E, kolor, m[i])); }
			int ziemia = Rys.miks(0xFF0C0C0E, kolor, .1f); g.fill(sx, dol - 28, sx + sw, dol - 13, ziemia); r.prost(sx, dol - 27, sw, 27, 13, ziemia); g.fill(sx, dol - 28, sx + sw, dol - 24, kolor);
			for (int k = 0; k < sw / 12; k++) { int o = (k * 7 + 3) % 5; g.fill(sx + k * 12 + o, dol - 24, sx + k * 12 + o + 4, dol - 22, kolor); if (k % 3 == 1) g.fill(sx + k * 12, dol - 17 + o, sx + k * 12 + 4, dol - 13 + o, 0x22FFFFFF); }
			if (minecraft.player != null) { int cx = sx + sw / 2; r.wGrze(() -> InventoryScreen.renderEntityInInventoryFollowsMouse(g, r.gra(cx - 60), r.gra(gora + 8), r.gra(cx + 60), r.gra(dol - 18), Math.max(4, r.gra(Math.round((wn - 34) / 2.25f))), .0625f, mx, my, minecraft.player)); }
		}
		Glowny.logo(r, sx + 16, sy + 29, kolor);
		String[] z = zakladki();
		for (int i = 0; i < z.length; i++) {
			int by = y + 62 + i * 32; boolean w = i == zakladka && szukaj.isEmpty(), n = a >= sx && a < sx + sw && b >= by && b < by + 32; if (w) r.prost(sx + 8, by, sw - 16, 28, 9, kolor); else if (n) r.prost(sx + 8, by, sw - 16, 28, 9, 0xFF222226);
			int k = w ? CZARNY : n ? BIALY : CICHY; r.ikona(IKONY[i], sx + 25, by + 14, k); r.gruby(z[i], sx + 42, by + 14, k);
		}
	}

	/** Dla testu w grze: przechodzi do zakładki albo ustawień elementu. */
	void pokaz(int nr, Modul m) { zakladka = nr; modul = m; przewin = cel = 0; zbuduj(); }
	@Override public void onClose() { Ustawienia.zapisz(); minecraft.options.save(); minecraft.setScreen(wroc); }
}
