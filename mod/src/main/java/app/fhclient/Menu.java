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
	private static final String[] IKONY = {Ikony.SQUARES_FOUR, Ikony.SWORD, Ikony.CROSSHAIR, Ikony.HAMMER, Ikony.GAME_CONTROLLER, Ikony.ROCKET_LAUNCH, Ikony.BARBELL, Ikony.PALETTE, Ikony.EYE};
	private static int zakladka; private static float przewin, cel; private static String szukaj = "";
	private final Screen wroc; private final long start = System.currentTimeMillis(); private long ostatnio = start;
	private final List<Pole> pola = new ArrayList<>(); private Pole suwak; private Modul modul; private int x, y, w, h, wys; private float krok;

	/** Ustawienia jednego elementu otwarte prosto z edytora: wyjście wraca do niego. */
	private final boolean samModul; private static int dzial; private Pole pisany; private String podpowiedz;
	Menu(Screen wroc) { this.wroc = wroc; samModul = false; }
	Menu(Screen wroc, Modul m) { this.wroc = wroc; modul = m; samModul = true; }

	/** Jedna opcja na ekranie. rodzaj decyduje o wyglądzie, wymiary liczy ukladaj(). */
	private static final class Pole {
		String rodzaj, nazwa, ikona; Modul modul; Supplier<String> wartosc; BooleanSupplier wl; DoubleSupplier ile; DoubleConsumer ustaw; IntSupplier nr; IntConsumer wybierz; Runnable klik; Consumer<String> pisz; int maks; String opis; String[] chipy; int[] chipX; float anim = -1, nad; int x, y, w, h, kol = 2;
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
	private void tekst(String n, int maks, int kol, Supplier<String> g, Consumer<String> s) { Pole p = nowe("tekst", n, kol, 54); p.wartosc = g; p.pisz = s; p.maks = maks; }
	private void naglowek(String n) { nowe("naglowek", n, 1, 22); }
	private void lista(String n, String[] w, IntSupplier g, IntConsumer s) { wybor(n, () -> w[Math.floorMod(g.getAsInt(), w.length)], k -> s.accept(Math.floorMod(g.getAsInt() + k, w.length))); }
	/** Jak lista, ale z pierwszą pozycją „tak jak cały HUD” pod numerem -1. */
	private void listaOg(String n, String[] w, IntSupplier g, IntConsumer s) { wybor(n, () -> g.getAsInt() < 0 ? t("Jak cały HUD", "Same as HUD") : w[Math.floorMod(g.getAsInt(), w.length)], k -> s.accept(Math.floorMod(g.getAsInt() + 1 + k, w.length + 1) - 1)); }
	private Pole opisz(String o) { Pole p = pola.get(pola.size() - 1); p.opis = o; return p; }

	private static String[] zakladki() { String[] z = {"HUD", "PvP", t("Celownik", "Crosshair"), t("Ręka i okna", "Hand and windows"), t("Rozgrywka", "Gameplay"), t("Wydajność", "Performance"), t("Trener", "Trainer"), t("Wygląd", "Appearance"), t("Cheaty", "Cheats")}; return Cheaty.widac(net.minecraft.client.Minecraft.getInstance()) ? z : java.util.Arrays.copyOf(z, 8); }

	private void zbuduj() {
		pola.clear(); suwak = null; Ustawienia u = Ustawienia.u; var o = minecraft.options;
		if (modul != null) { element(modul, u); return; }
		String q = szukaj.toLowerCase(Locale.ROOT);
		if (!q.isEmpty()) { for (Modul m : Moduly.WSZYSTKIE) if ((m.nazwa() + " " + m.opis()).toLowerCase(Locale.ROOT).contains(q)) karta(m); return; }
		if (zakladka == 8 && !Cheaty.widac(minecraft)) zakladka = 0;
		switch (zakladka) {
			case 0, 1 -> {
				if (zakladka == 0) { nowe("edytor", t("Ułóż HUD po swojemu", "Arrange your HUD"), 1, 64).klik = () -> minecraft.setScreen(new EdytorHud(this)); akcja(Ikony.LAYOUT, t("Układy", "Layouts"), 3, () -> minecraft.setScreen(new UkladyOkno(this, () -> { }).karta(0))); akcja(Ikony.PALETTE, t("Motywy", "Themes"), 3, () -> minecraft.setScreen(new UkladyOkno(this, () -> { }).karta(1))); akcja(Ikony.SHARE_NETWORK, t("Kod HUD-u", "HUD code"), 3, () -> minecraft.setScreen(new UkladyOkno(this, () -> { }).karta(2))); Pole c = nowe("chipy", "", 1, 28); c.chipy = Moduly.dzialy(); c.nr = () -> dzial; c.wybierz = i -> { dzial = i; zbuduj(); }; }
				for (Modul m : Moduly.WSZYSTKIE) if (zakladka == 1 ? m.pvp : Moduly.wDziale(m, dzial) && (dzial == 1 || !m.pvp)) karta(m);
			}
			case 2 -> {
				Pole p = nowe("celownik", "", 1, 164); p.nr = () -> u.celownik; p.wybierz = k -> { u.celownik = k; zbuduj(); }; boolean wlasny = u.celownik > Celownik.GOTOWYCH;
				nowe("edytor", wlasny ? t("Rysuj ten celownik po pikselach", "Draw this crosshair pixel by pixel") : t("Zrób własny celownik", "Make your own crosshair"), 1, 64).klik = () -> minecraft.setScreen(new CelownikOkno(this, wlasny ? u.celownik - 7 : -1)); opisz(t("Siatka do 33 na 33, kolory, wczytanie z pliku PNG i kod dla kolegi", "Grid up to 33 by 33, colors, PNG import and a code for friends")).ikona = Ikony.PENCIL_SIMPLE;
				if (u.celownik == 0) break;
				if (!wlasny) { suwak(t("Wielkość", "Size"), 1, 12, "", () -> u.celownikWielkosc, v -> u.celownikWielkosc = v); suwak(t("Przerwa", "Gap"), 0, 8, "", () -> u.celownikPrzerwa, v -> u.celownikPrzerwa = v); suwak(t("Grubość", "Thickness"), 1, 3, "", () -> u.celownikGrubosc, v -> u.celownikGrubosc = v); }
				suwak(t("Skala na ekranie", "Scale on screen"), 2, 40, "0%", () -> u.celownikSkala / 10, v -> u.celownikSkala = v * 10); suwak(t("Krycie", "Opacity"), 10, 100, "%", () -> u.celownikKrycie, v -> u.celownikKrycie = v); if (wlasny) pola.get(pola.size() - 1).h = 50;
				if (!wlasny) kolory(t("Kolor celownika", "Crosshair color"), () -> u.celownikKolor, k -> u.celownikKolor = u.celownikKolor == k ? -1 : k);
				wl(t("Czarny obrys", "Black outline"), () -> u.celownikObrys, b -> u.celownikObrys = b); wl(t("Pasek ładowania ciosu", "Attack charge bar"), () -> u.celownikLadunek, b -> u.celownikLadunek = b); if (!wlasny) wl(t("Rozszerza się w biegu", "Grows when moving"), () -> u.celownikRuch, b -> u.celownikRuch = b); wl(t("Inny kolor na celu", "Different color on target"), () -> u.celownikCel, b -> { u.celownikCel = b; zbuduj(); }); if (u.celownikCel) kolory(t("Kolor na celu", "Color on target"), () -> u.celownikKolorCel, k -> u.celownikKolorCel = k);
				wl(t("Znacznik trafienia", "Hit marker"), () -> u.znacznik, b -> u.znacznik = b); wl(t("Dźwięk trafienia", "Hit sound"), () -> u.dzwiek, b -> u.dzwiek = b);
			}
			case 3 -> {
				naglowek(t("Przedmioty w ręce", "Held items")); suwak(t("Wielkość w głównej ręce", "Main hand size"), 4, 40, "%", () -> u.rekaWielkosc / 5, v -> u.rekaWielkosc = v * 5); pola.get(pola.size() - 1).wartosc = () -> u.rekaWielkosc + "%"; suwak(t("Wielkość w drugiej ręce", "Off hand size"), 4, 40, "%", () -> u.rekaDruga / 5, v -> u.rekaDruga = v * 5); pola.get(pola.size() - 1).wartosc = () -> u.rekaDruga + "%";
				suwak(t("Bliżej środka lub boku", "Sideways"), -50, 50, "", () -> u.rekaX, v -> u.rekaX = v); suwak(t("Wyżej lub niżej", "Up or down"), -50, 50, "", () -> u.rekaY, v -> u.rekaY = v); suwak(t("Dalej od kamery", "Further away"), -20, 80, "", () -> u.rekaZ, v -> u.rekaZ = v); suwak(t("Obrót", "Rotation"), -90, 90, "°", () -> u.rekaObrot, v -> u.rekaObrot = v);
				akcja(Ikony.SWORD, t("Małe jak u graczy PvP", "Small like PvP players"), 2, () -> { u.rekaWielkosc = 60; u.rekaDruga = 60; u.rekaX = 4; u.rekaY = -4; u.rekaZ = u.rekaObrot = 0; }); akcja(Ikony.ARROW_COUNTER_CLOCKWISE, t("Zwykła wielkość", "Normal size"), 2, () -> { u.rekaWielkosc = u.rekaDruga = 100; u.rekaX = u.rekaY = u.rekaZ = u.rekaObrot = 0; }); wl(t("Zmieniaj też pustą rękę", "Change empty hand too"), () -> u.rekaPusta, b -> u.rekaPusta = b);
				naglowek(t("Okna gry", "Game windows")); String[] w = {t("Zwykły", "Normal"), t("Mniejszy", "Smaller"), t("Mały", "Small"), t("Najmniejszy", "Smallest")}; lista(t("Ekwipunek i skrzynie", "Inventory and chests"), w, () -> u.ekwipunek, k -> u.ekwipunek = k); lista(t("Menu i ustawienia gry", "Game menus and options"), w, () -> u.menuGry, k -> u.menuGry = k); wl(t("Płynne otwieranie okien", "Smooth window opening"), () -> u.animacjeOkien, b -> u.animacjeOkien = b); wl(t("Płynny wybór na pasku", "Smooth hotbar selection"), () -> u.plynnyPasek, b -> u.plynnyPasek = b);
			}
			case 4 -> {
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
				naglowek(t("Czat i serwery", "Chat and servers")); akcja(Ikony.CHAT_CIRCLE, t("Koło wiadomości: teksty", "Message wheel: texts"), 2, () -> minecraft.setScreen(new Kolo(this, true))); wl(t("Dźwięk, gdy ktoś napisze Twój nick", "Sound when someone says your name"), () -> u.wolanie, b -> u.wolanie = b);
				wl(t("Sam wracaj na serwer po rozłączeniu", "Reconnect automatically"), () -> u.wracaj, b -> u.wracaj = b); wl(t("Odradzaj od razu, bez ekranu śmierci", "Respawn instantly"), () -> u.odrodz, b -> u.odrodz = b);
				suwak(t("Przypomnij o przerwie (0: wcale)", "Break reminder (0: off)"), 0, 12, "0 min", () -> u.przerwa / 10, v -> u.przerwa = v * 10); pola.get(pola.size() - 1).wartosc = () -> u.przerwa + " min"; akcja(Ikony.DISCORD_LOGO, t("Nasz Discord", "Our Discord"), 2, Pomoc::discord); pola.get(pola.size() - 1).h = 50;
				naglowek(t("Klipy", "Clips")); wl(t("Nagrywaj w tle, żeby zapisać ostatnie sekundy", "Record in the background to save the last seconds"), Lacze::wlaczone, b -> { if (Lacze.jest()) Lacze.wlacz(b); else Lacze.klip(minecraft); });
				wybor(t("Długość klipu", "Clip length"), () -> Lacze.sek() + " s", Lacze::dluzej); info(t("Zapisz klip", "Save a clip"), () -> Lacze.klawisz.getTranslatedKeyMessage().getString()); akcja(Ikony.GAME_CONTROLLER, t("Zmień klawisz", "Change the key"), 2, () -> minecraft.setScreen(new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(this, o)));
				naglowek(t("Klawisze", "Keys")); info(t("Koło wiadomości", "Message wheel"), () -> "J");
				info(t("Duża mapa", "Full map"), () -> "N"); info(t("Nowy punkt", "New point"), () -> "B"); info(t("Shadery", "Shaders"), () -> "O"); info(t("Zaznacz przedmiot w ekwipunku", "Mark item in inventory"), () -> "Y");
				info(t("Menu", "Menu"), () -> t("prawy Shift", "right Shift")); info(t("Układanie HUD-u", "Arrange HUD"), () -> "H"); info(t("Przybliżenie", "Zoom"), () -> "C");
			}
			case 5 -> {
				akcja(Ikony.ROCKET_LAUNCH, t("Najwięcej FPS", "Most FPS"), 3, () -> tryb(8, 5, .5, 2, 0, false, 0)); akcja(Ikony.SLIDERS_HORIZONTAL, t("Zrównoważony", "Balanced"), 3, () -> tryb(12, 6, 1, 1, 1, false, 1)); akcja(Ikony.SPARKLE, t("Najładniejszy", "Best looking"), 3, () -> tryb(32, 10, 1.5, 0, 2, true, 3));
				akcja(Ikony.GAUGE, t("Zmierz, co daje FPS (45 s)", "Measure what boosts FPS (45 s)"), 2, () -> { if (minecraft.player != null) TestFps.start(minecraft); }); suwak(t("Pilnuj FPS (0: wyłączone)", "Keep FPS above (0: off)"), 0, 240, "", () -> u.cel, v -> u.cel = Math.round(v / 10f) * 10); pola.get(pola.size() - 2).h = 50;
				if (!TestFps.wyniki.isEmpty()) { for (TestFps.Proba p : TestFps.wyniki) info(p.nazwa, () -> (p.zysk > 0 ? "+" : "") + p.zysk + "% FPS"); akcja(Ikony.CHECK, t("Włącz to, co pomaga", "Apply what helps"), 2, () -> { TestFps.zastosuj(); o.save(); zbuduj(); }); }
				suwak(t("Zasięg renderowania", "Render distance"), 2, 32, "", () -> o.renderDistance().get(), v -> zmien(o.renderDistance(), v));
				suwak(t("Zasięg symulacji", "Simulation distance"), 5, 32, "", () -> o.simulationDistance().get(), v -> zmien(o.simulationDistance(), v));
				suwak(t("Zasięg bytów", "Entity distance"), 50, 500, "%", () -> (int) Math.round(o.entityDistanceScaling().get() * 100), v -> zmien(o.entityDistanceScaling(), Math.round(v / 25.0) * .25));
				suwak(t("Limit postaci", "Entity limit"), 0, 300, "", () -> u.limitBytow, v -> u.limitBytow = Math.round(v / 10f) * 10); suwak(t("Zasięg ozdób i przedmiotów", "Decoration range"), 0, 128, "", () -> u.zasiegOzdob, v -> u.zasiegOzdob = Math.round(v / 8f) * 8);
				suwak(t("Limit FPS", "FPS limit"), 3, 26, "0", () -> o.framerateLimit().get() / 10, v -> zmien(o.framerateLimit(), v * 10));
				wl(t("Cienie bytów", "Entity shadows"), () -> o.entityShadows().get(), b -> zmien(o.entityShadows(), b)); wl("V-Sync", () -> o.enableVsync().get(), b -> zmien(o.enableVsync(), b));
				wl(t("Szybki HUD", "Fast HUD"), () -> u.szybkiHud, b -> u.szybkiHud = b); wl(t("Bez deszczu i śniegu", "Hide rain and snow"), () -> u.bezDeszczu, b -> u.bezDeszczu = b);
				wl(t("Światło na rogach (AO)", "Smooth lighting"), () -> o.ambientOcclusion().get(), b -> zmien(o.ambientOcclusion(), b)); suwak(t("Mieszanie biomów", "Biome blend"), 0, 7, "", () -> o.biomeBlendRadius().get(), v -> zmien(o.biomeBlendRadius(), v)); pola.get(pola.size() - 2).h = 50;
				wybor(t("Licznik FPS", "FPS counter"), () -> u.podbity ? t("Podbity, na pokaz", "Boosted, for show") : u.szczyt ? t("Szczyt", "Peak") : t("Średnia", "Average"), k -> { int i = Math.floorMod((u.podbity ? 2 : u.szczyt ? 1 : 0) + k, 3); u.podbity = i == 2; u.szczyt = i == 1; zbuduj(); }); if (u.podbity) { suwak(t("Ile razy zawyżać na pokaz", "Show-off multiplier"), 11, 100, "", () -> u.mnoznik, v -> u.mnoznik = v); pola.get(pola.size() - 1).wartosc = () -> "x" + u.mnoznik / 10f; pola.get(pola.size() - 2).h = 50; }
				wybor(t("Cząsteczki", "Particles"), () -> new String[]{t("Wszystkie", "All"), t("Mniej", "Decreased"), t("Minimum", "Minimal")}[o.particles().get().ordinal()], k -> zmien(o.particles(), kolejny(o.particles().get(), k)));
				wybor(t("Chmury", "Clouds"), () -> new String[]{t("Brak", "Off"), t("Szybkie", "Fast"), t("Ładne", "Fancy")}[o.cloudStatus().get().ordinal()], k -> zmien(o.cloudStatus(), kolejny(o.cloudStatus().get(), k)));
			}
			case 6 -> {
				liczba(t("Trafienia", "Hits"), () -> "" + Staty.trafienia); liczba(t("Celność", "Accuracy"), () -> Staty.celnosc() + "%"); liczba(t("Najlepsze combo", "Best combo"), () -> "" + Staty.najCombo);
				liczba(t("Średni zasięg", "Average reach"), () -> String.format(Locale.ROOT, "%.2f m", Staty.sredniZasieg())); liczba(t("Najwyższe CPS", "Highest CPS"), () -> "" + Staty.najCps); liczba(t("Ciosy bez trafienia", "Missed swings"), () -> "" + Staty.pudla);
				akcja(Ikony.ARROW_COUNTER_CLOCKWISE, t("Zacznij od nowa", "Start over"), 2, Staty::zeruj);
			}
			case 8 -> cheaty();
			default -> {
				kolory(t("Kolor menu", "Menu color"), () -> u.kolor, k -> u.kolor = k); kolory(t("Kolor napisów", "Text color"), () -> u.tecza ? -1 : u.kolorHud, k -> { u.kolorHud = k; u.tecza = false; });
				kolory(t("Kolor ramek", "Frame color"), () -> u.kolorRamki, k -> u.kolorRamki = k); wl(t("Ramka elementów", "HUD frame"), () -> u.ramka, b -> u.ramka = b);
				wybor(t("Kształt ramki", "Frame shape"), () -> Modul.ramki()[Math.floorMod(u.ramkaStyl, Modul.RAMEK)], k -> u.ramkaStyl = Math.floorMod(u.ramkaStyl + k, Modul.RAMEK)); kolory(t("Kolor tła", "Background color"), () -> u.kolorTla >= Ustawienia.WLASNY ? u.kolorTla : -1, k -> u.kolorTla = k >= Ustawienia.WLASNY ? k : Ustawienia.WLASNY | Ustawienia.ciemny(k)); suwak(t("HUD kołysze się z kamerą", "HUD sways with the camera"), 0, 10, "", () -> u.bujanie, v -> u.bujanie = v); wl(t("Menu gry w stylu FH", "FH style game menus"), () -> u.naszeMenu, b -> u.naszeMenu = b);
				wl(t("Tęczowe napisy", "Rainbow text"), () -> u.tecza, b -> u.tecza = b); wl(t("Gładka czcionka", "Smooth font"), () -> u.gladka, b -> u.gladka = b);
				wl(t("Animacja startu FH", "FH startup animation"), () -> u.animacja, b -> u.animacja = b); wl(t("Cień napisów", "Text shadow"), () -> u.cien, b -> u.cien = b); wl(t("Znaczki graczy FH przy nickach", "FH player badges by names"), () -> u.znaczek, b -> u.znaczek = b); wybor(t("Język", "Language"), () -> t("Polski", "English"), k -> { u.angielski = !u.angielski; zbuduj(); });
				suwak(t("Tło elementów", "HUD background"), 0, 100, "%", () -> u.tlo, v -> u.tlo = v); suwak(t("Wielkość HUD-u", "HUD size"), 50, 200, "%", () -> u.wielkosc, v -> u.wielkosc = v);
				akcja(Ikony.ARROW_COUNTER_CLOCKWISE, t("Domyślny HUD", "Default HUD"), 2, () -> Moduly.WSZYSTKIE.forEach(Modul::domyslnie)); kod();
			}
		}
	}
	private String kod = "";
	/** Pole na kod jest na dole strony Wygląd. Dopiero po aktywacji pojawia się zakładka Cheaty. */
	private void kod() {
		Cheaty.zmiana = () -> { if (minecraft.screen == this && zakladka >= 7 && modul == null) zbuduj(); }; if (Cheaty.aktywny || Cheaty.w.ukryte) return;
		naglowek(t("Kod od administracji", "Code from admins")); tekst(t("Kod, 24 znaki", "Code, 24 characters"), 40, 1, () -> kod, x -> kod = x); opisz(t("Kliknij i wklej: Ctrl + V. Kod działa raz i tylko dla Twojego konta", "Click and paste: Ctrl + V. Works once, for your account only")); akcja(Ikony.LOCK_SIMPLE_OPEN, t("Aktywuj kod", "Activate code"), 2, () -> { pisany = null; Cheaty.aktywuj(minecraft, kod); }); if (!Cheaty.stan.isEmpty()) naglowek(Cheaty.stan);
	}
	private void cheaty() {
		Cheaty.Wybor c = Cheaty.w; naglowek(Cheaty.miejsce(minecraft));
		for (Cheaty.Co x : Cheaty.Co.values()) wl(x.nazwa(), () -> x == Cheaty.Co.JASNO ? Ustawienia.u.jasno : x.wl, b -> Cheaty.przelacz(minecraft, x));
		naglowek(t("Podświetlanie (ESP)", "ESP")); lista(t("Wygląd", "Style"), Cheaty.style(), () -> c.styl, k -> c.styl = k); suwak(t("Zasięg", "Range"), 1, 16, "", () -> c.zasieg / 16, v -> c.zasieg = v * 16); pola.get(pola.size() - 1).wartosc = () -> c.zasieg + " m"; pola.get(pola.size() - 2).h = 50;
		wl(t("Gracze", "Players"), () -> c.gracze, b -> c.gracze = b); wl(t("Skrzynie", "Chests"), () -> c.skrzynie, b -> c.skrzynie = b); wl(t("Wrogie moby", "Hostile mobs"), () -> c.moby, b -> c.moby = b); wl(t("Spokojne moby", "Peaceful mobs"), () -> c.spokojne, b -> c.spokojne = b); wl(t("Leżące przedmioty", "Dropped items"), () -> c.przedmioty, b -> c.przedmioty = b);
		wl(t("Nazwa i odległość", "Name and distance"), () -> c.napisy, b -> c.napisy = b); wl(t("Linie do celów", "Lines to targets"), () -> c.linie, b -> c.linie = b); wl(t("Fala po włączeniu", "Wave when turned on"), () -> c.fala, b -> c.fala = b);
		kolory(t("Kolor graczy", "Player color"), () -> c.kGracze, k -> c.kGracze = c.kGracze == k ? -1 : k); kolory(t("Kolor wrogich mobów", "Hostile color"), () -> c.kWrogie, k -> c.kWrogie = c.kWrogie == k ? -1 : k); kolory(t("Kolor spokojnych mobów", "Peaceful color"), () -> c.kSpokojne, k -> c.kSpokojne = c.kSpokojne == k ? -1 : k); kolory(t("Kolor skrzyń", "Chest color"), () -> c.kSkrzynie, k -> c.kSkrzynie = c.kSkrzynie == k ? -1 : k);
		naglowek("X-ray"); nowe("wybor", t("Świat", "World"), 1, 40); Pole sw = pola.get(pola.size() - 1); sw.wartosc = () -> Cheaty.tryby()[c.tryb]; sw.wybierz = k -> { c.tryb = 1 - c.tryb; Cheaty.odswiezRudy(minecraft); zbuduj(); };
		if (c.tryb == 1) { lista(t("Wygląd rud", "Ore style"), Cheaty.styleRud(), () -> c.rudaStyl, k -> c.rudaStyl = k); suwak(t("Zasięg rud", "Ore range"), 1, 8, "", () -> c.zasiegRud / 8, v -> { if (c.zasiegRud != v * 8) { c.zasiegRud = v * 8; Cheaty.odswiezRudy(minecraft); } }); pola.get(pola.size() - 1).wartosc = () -> c.zasiegRud + " m"; pola.get(pola.size() - 2).h = 50; wl(t("Rudy pulsują", "Pulsing ores"), () -> c.puls, b -> c.puls = b); }
		for (Cheaty.Ruda q : Cheaty.Ruda.values()) wl(q.nazwa(), () -> c.rudy.contains(q.name()), b -> Cheaty.ruda(minecraft, q, b));
		naglowek(t("Ramki i szkło", "Frames and glass")); suwak(t("Grubość ramki", "Frame width"), 1, 6, "", () -> c.grubosc, v -> c.grubosc = v); suwak(t("Krycie szkła", "Glass opacity"), 0, 80, "%", () -> c.szklo, v -> c.szklo = v);
		naglowek(t("Siła", "Strength"));
		suwak(t("Prędkość wolnej kamery", "Freecam speed"), 1, 10, "x", () -> c.kamera, v -> c.kamera = v); suwak(t("Prędkość latania", "Flight speed"), 1, 10, "x", () -> c.lot, v -> c.lot = v); suwak(t("Prędkość biegu", "Running speed"), 1, 5, "x", () -> c.bieg, v -> c.bieg = v); suwak(t("Siła skoku", "Jump strength"), 1, 5, "x", () -> c.skok, v -> c.skok = v);
		akcja(Ikony.X, t("Wyłącz wszystkie", "Turn all off"), 2, () -> Cheaty.wylacz(minecraft)); akcja(Ikony.EYE_SLASH, t("Ukryj zakładkę (F8)", "Hide this tab (F8)"), 2, () -> Cheaty.ukryj(minecraft)); nowe("zdanie", t("F6 to X-ray, F7 wolna kamera, F9 ESP. F8 wyłącza wszystko i chowa zakładkę. Włączysz ją z powrotem w ustawieniach launchera.", "F6 is X-ray, F7 freecam, F9 ESP. F8 turns everything off and hides this tab. Turn it back on in the launcher settings."), 1, 18);
		ostrzezenie();
	}
	private void ostrzezenie() {
		naglowek(t("Uwaga", "Warning"));
		for (String s : new String[]{t("Cheaty są tylko do trolowania znajomych. Za cheatowanie na publicznym serwerze dostaniesz bana na FH Client.", "Cheats are only for trolling friends. Cheating on a public server gets you banned from FH Client."),
			t("Działają w Twoim świecie, na LAN, na serwerach z launchera FH, tam, gdzie masz OP, i gdy w opisie serwera jest [FH-CHEATY].", "They work in your world, on LAN, on FH launcher servers, where you are OP, and if the server description has [FH-CHEATY]."),
			t("Próba włączenia na innym serwerze wysyła administracji FH Client Twój nick, adres serwera i nazwę cheatu.", "Trying it on any other server sends FH Client admins your name, the server address and the cheat name.")}) nowe("zdanie", s, 1, 18);
	}
	/** Wszystko, co da się zmienić w jednym elemencie: opis, wygląd, napisy i to, kiedy go widać. */
	private void element(Modul m, Ustawienia u) {
		Ustawienia.Hud h = m.u(); boolean obrazek = m instanceof Moduly.Obrazek, liczba = m.liczbowy() || h.widok > 0;
		Pole p = nowe("podglad", "", 1, 104); p.modul = m; wl(t("Pokazuj na ekranie", "Show on screen"), () -> m.u().wl, b -> m.u().wl = b); akcja(Ikony.ARROWS_OUT_CARDINAL, t("Przesuń i rozciągnij", "Move and resize"), 2, () -> { m.u().wl = true; if (samModul) { onClose(); return; } EdytorHud e = new EdytorHud(this); e.pokaz(m); minecraft.setScreen(e); });
		if (m instanceof Moduly.Wlasny w) { tekst(t("Twój napis", "Your text"), 160, 1, w::wzor, x -> h.tekst = x); opisz(t("Wstawki: {fps} {ping} {xyz} {cps} {hp} {zegar} {biom}. Znak | to nowa linia.", "Inserts: {fps} {ping} {xyz} {cps} {hp} {zegar} {biom}. | is a new line.")); }
		if (m.id.equals("odliczanie")) tekst(t("Godzina, np. 20:00", "Time, e.g. 20:00"), 5, 1, () -> h.tekst == null ? "20:00" : h.tekst, x -> h.tekst = x);
		if (obrazek) { akcja(Ikony.IMAGE, t("Wybierz plik", "Pick a file"), 2, () -> Pliki.wybierz("Obrazek na HUD", "Obrazki", false, l -> { try { h.tekst = Pliki.przyjmij(l.get(0), 128); m.u().wl = true; } catch (Exception e) { FHClient.LOG.warn("Obrazek", e); } }, "*.png", "*.jpg", "*.webp", "*.gif")); akcja(Ikony.TRASH, t("Usuń obrazek", "Remove picture"), 2, () -> h.tekst = null); }
		if (liczba) lista(t("Wygląd", "Look"), new String[]{t("Napis", "Text"), t("Wykres", "Graph"), t("Pasek", "Bar"), t("Kółko", "Ring")}, () -> h.widok < 0 ? m.widok0 : h.widok, k -> { h.widok = k; zbuduj(); }); String[] a = m.warianty(), b = m.warianty2(); if (a != null) lista(t("Układ elementu", "Arrangement"), a, () -> h.wariant, k -> h.wariant = k); if (b != null) lista(t("Co pokazuje", "What it shows"), b, () -> h.wariant2, k -> h.wariant2 = k);
		if (liczba && (h.widok < 0 ? m.widok0 : h.widok) >= 2) { tekst(t("Pełny pasek przy", "Full at"), 8, 2, () -> h.maks > 0 ? liczbaT(h.maks) : "", x -> h.maks = liczbaZ(x, 0)); opisz(t("Puste: dobiera się samo", "Empty: automatic")); pola.get(pola.size() - 2).h = 54; }
		naglowek(t("Wygląd", "Appearance")); suwak(t("Wielkość", "Size"), 30, 400, "%", () -> Math.round(h.s * 100), v -> h.s = Math.round(v / 5f) * 5 / 100f); suwak(t("Krycie całości", "Overall opacity"), 10, 100, "%", () -> h.krycie, v -> h.krycie = v); if (obrazek) { kiedy(m, h); return; }
		kolory(t("Kolor napisów", "Text color"), () -> h.tecza ? -1 : h.kolor, k -> { h.kolor = h.kolor == k ? -1 : k; h.tecza = false; }); wl(t("Tęcza", "Rainbow"), () -> h.tecza, x -> h.tecza = x); listaOg(t("Cień liter", "Text shadow"), new String[]{t("Bez cienia", "Off"), t("Z cieniem", "On")}, () -> h.cien, k -> h.cien = k);
		if (m.id.equals("mapa") || m.id.equals("postac")) { kiedy(m, h); return; }
		naglowek(t("Tło i ramka", "Background and frame")); wl(t("Tło", "Background"), () -> !h.bezTla, x -> h.bezTla = !x); suwak(t("Krycie tła", "Background opacity"), 0, 100, "%", () -> h.tlo < 0 ? u.tlo : h.tlo, v -> h.tlo = v); pola.get(pola.size() - 2).h = 50; kolory(t("Kolor tła", "Background color"), () -> h.kolorTla >= Ustawienia.WLASNY ? h.kolorTla : -1, k -> h.kolorTla = k >= Ustawienia.WLASNY ? k : Ustawienia.WLASNY | Ustawienia.ciemny(k));
		String[] r = Modul.ramki(), rr = new String[r.length + 1]; rr[0] = t("Bez ramki", "No frame"); System.arraycopy(r, 0, rr, 1, r.length); listaOg(t("Ramka", "Frame"), rr, () -> h.ramka, k -> h.ramka = k); akcja(Ikony.COPY, t("Ten styl dla wszystkich", "Use this style everywhere"), 2, () -> { for (Modul x : Moduly.WSZYSTKIE) { Ustawienia.Hud q = x.u(); q.kolor = h.kolor; q.tecza = h.tecza; q.cien = h.cien; q.bezTla = h.bezTla; q.tlo = h.tlo; q.kolorTla = h.kolorTla; q.ramka = h.ramka; q.kolorRamki = h.kolorRamki; q.krycie = h.krycie; } }); kolory(t("Kolor ramki", "Frame color"), () -> h.kolorRamki, k -> h.kolorRamki = h.kolorRamki == k ? -1 : k);
		if (m.maTekst()) { naglowek(t("Napisy", "Text")); tekst(t("Tekst przed wartością", "Text before the value"), 24, 2, () -> h.przed, x -> h.przed = x); tekst(t("Własny podpis", "Custom label"), 24, 2, () -> h.podpis, x -> h.podpis = x); wl(t("Bez podpisu", "No label"), () -> h.bezJednostki, x -> h.bezJednostki = x); wl(t("Podskakuje przy zmianie", "Pops when it changes"), () -> h.puls, x -> h.puls = x); lista(t("Wyrównanie", "Alignment"), new String[]{t("Do lewej", "Left"), t("Na środku", "Center"), t("Do prawej", "Right")}, () -> h.rog, k -> h.rog = k); }
		if (liczba) { naglowek(t("Ostrzeżenie", "Warning")); lista(t("Ostrzegaj, gdy wartość jest", "Warn when the value is"), new String[]{t("Nigdy", "Never"), t("Najwyżej", "At most"), t("Co najmniej", "At least")}, () -> h.prog, k -> { h.prog = k; zbuduj(); }); if (h.prog > 0) { tekst(t("Wartość", "Value"), 8, 2, () -> liczbaT(h.progIle), x -> h.progIle = liczbaZ(x, 0)); pola.get(pola.size() - 2).h = 54; kolory(t("Kolor ostrzeżenia", "Warning color"), () -> h.progKolor, k -> h.progKolor = k); wl(t("Miganie", "Blinking"), () -> h.blysk, x -> h.blysk = x); wl(t("Dźwięk", "Sound"), () -> h.dzwiek, x -> h.dzwiek = x); } }
		kiedy(m, h);
	}
	private void kiedy(Modul m, Ustawienia.Hud h) { naglowek(t("Kiedy widać", "When visible")); lista(t("Pokazuj", "Show"), Modul.kiedy(), () -> h.kiedy, k -> h.kiedy = k); akcja(Ikony.ARROW_COUNTER_CLOCKWISE, t("Przywróć domyślne", "Reset"), 2, () -> { m.domyslnyWyglad(); zbuduj(); }); }
	private static String liczbaT(float v) { return v == Math.round(v) ? "" + Math.round(v) : "" + v; }
	private String wpis = ""; private static float liczbaZ(String s, float d) { try { return Math.max(-1e6f, Math.min(1e6f, Float.parseFloat(s.trim().replace(',', '.')))); } catch (NumberFormatException e) { return d; } }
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
		if (pisany != null) { pisany = null; } if (a < x || b < y || a > x + w || b > y + h) return;
		if (a < x + BOK) { int i = (int) Math.floor((b - y - 62) / 32); if (i >= 0 && i < z.length) { if (samModul) return; zakladka = i; przewin = cel = 0; szukaj = ""; modul = null; zbuduj(); } return; }
		if (b < y + 62) { if (samModul) onClose(); else if (modul != null) { modul = null; przewin = cel = 0; zbuduj(); } return; }
		for (Pole p : pola) if (p.ma(a, b)) {
			if (p.modul != null && (guzik == 1 || a > p.x + p.w - 26 && b < p.y + 26)) { modul = p.modul; przewin = cel = 0; zbuduj(); return; }
			switch (p.rodzaj) {
				case "suwak" -> { suwak = p; ciagnij(mx, my); }
				case "wybor" -> p.wybierz.accept(guzik == 1 ? -1 : 1);
				case "kolory" -> { int n = Ustawienia.KOLORY.length, i = (int) Math.floor((a - (p.x + p.w - 12 - (n + 1) * 26)) / 26); if (i >= 0 && i < n) p.wybierz.accept(i); else if (i == n) minecraft.setScreen(new KolorOkno(this, Math.max(0, p.nr.getAsInt()), p.wybierz)); }
				case "celownik" -> p.wybierz.accept(Math.max(0, Math.min(4, (int) ((a - p.x) * 5 / p.w))) + (b > p.y + p.h / 2 ? 5 : 0));
				case "chipy" -> { if (p.chipX != null) for (int i = 0; i < p.chipy.length; i++) if (a >= p.chipX[i] && a < p.chipX[i + 1] - 6) { p.wybierz.accept(i); break; } }
				case "tekst" -> { pisany = p; wpis = p.wartosc.get(); }
				default -> { if (p.klik != null) p.klik.run(); }
			}
			return;
		}
	}
	@Override void ciagnij(double mx, double my) { if (suwak != null) suwak.ustaw.accept(Math.max(0, Math.min(1, (Rys.mysz(minecraft, mx) - suwak.x - 16) / (suwak.w - 32)))); }
	@Override void pusc() { suwak = null; }
	@Override boolean klawisz(int kod) {
		if (pisany != null) { if (kod == GLFW.GLFW_KEY_BACKSPACE && !wpis.isEmpty()) { wpis = Rys.ctrl(minecraft) ? "" : wpis.substring(0, wpis.offsetByCodePoints(wpis.length(), -1)); pisany.pisz.accept(wpis); } else if (kod == GLFW.GLFW_KEY_V && Rys.ctrl(minecraft)) { wpis += minecraft.keyboardHandler.getClipboard().replaceAll("\\p{Cntrl}", " "); wpis = wpis.substring(0, Math.min(pisany.maks, wpis.length())); pisany.pisz.accept(wpis); } else if (kod == GLFW.GLFW_KEY_ENTER || kod == GLFW.GLFW_KEY_ESCAPE) pisany = null; return true; }
		if (kod == GLFW.GLFW_KEY_ESCAPE && !samModul && (modul != null || !szukaj.isEmpty())) { modul = null; szukaj = ""; zbuduj(); return true; }
		if (kod == GLFW.GLFW_KEY_BACKSPACE && !szukaj.isEmpty()) { szukaj = szukaj.substring(0, szukaj.length() - 1); przewin = cel = 0; zbuduj(); return true; }
		if (kod == GLFW.GLFW_KEY_RIGHT_SHIFT) { onClose(); return true; } return false;
	}
	/** Szukanie działa od razu po wpisaniu litery, bez klikania w pole. */
	@Override boolean znak(int c) { if (pisany != null) { if (c >= 32 && wpis.length() < pisany.maks) { wpis += Character.toString(c); pisany.pisz.accept(wpis); } return true; } if (samModul) return false; if (c < 32 || szukaj.length() > 20 || c == 32 && szukaj.isEmpty()) return false; modul = null; szukaj += Character.toString(c); przewin = cel = 0; zbuduj(); return true; }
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
		if (podpowiedz != null && !podpowiedz.isEmpty()) { String s = r.utnij(podpowiedz, w - 60, false); int sz = r.szer(s) + 18, px = (int) Math.max(x + 8, Math.min(x + w - sz - 8, a - sz / 2.0)), py = (int) (b > y + h - 60 ? b - 34 : b + 20); r.ramka(px, py, sz, 24, 6, 0xFF050506, 0xFF6A6A74); r.tekst(s, px + 9, py + 12, BIALY); } podpowiedz = null;
		int m = maks(); if (m > 0) { int s = Math.max(24, gh * gh / (gh + m)); r.prost(x + w - 10, gy + Math.round((gh - s) * przewin / m), 4, s, 2, 0xFF4A4A52); }
		r.koniec();
	}

	private void pole(Rys r, Pole p, double a, double b, int kolor) {
		boolean zywe = p.klik != null || p.wybierz != null || p.ustaw != null; int sy = p.y + p.h / 2, pr = p.x + p.w - 14; boolean on = p.wl != null && p.wl.getAsBoolean();
		if (p.wl != null) { float c = on ? 1 : 0; p.anim = p.anim < 0 ? c : p.anim + (c - p.anim) * krok; }
		if (p.rodzaj.equals("edytor")) {
			r.prost(p.x, p.y, p.w, p.h, 12, Rys.miks(kolor, BIALY, p.nad * .18f)); r.prost(p.x + 14, p.y + 14, 36, 36, 10, CZARNY); r.ikona(p.ikona != null ? p.ikona : Ikony.ARROWS_OUT_CARDINAL, p.x + 32, p.y + 32, kolor);
			r.gruby(p.nazwa, p.x + 62, p.y + 25, CZARNY); r.tekst(r.utnij(p.opis != null ? p.opis : t("Przeciągnij każdy element tam, gdzie ma być. W grze: klawisz H", "Drag every element to where you want it. In game: H key"), p.w - 80, false), p.x + 62, p.y + 40, 0xCC000000); return;
		}
		if (p.rodzaj.equals("celownik")) { celowniki(r, p, a, b, kolor); return; }
		if (p.rodzaj.equals("naglowek")) { r.gruby(p.nazwa, p.x + 2, p.y + 14, CICHY); return; }
		if (p.rodzaj.equals("zdanie")) { r.tekst(r.utnij(p.nazwa, p.w - 4, false), p.x + 2, p.y + 9, 0xFFC9C9CF); return; }
		if (p.rodzaj.equals("chipy")) { int cx = p.x; p.chipX = new int[p.chipy.length + 1]; for (int i = 0; i < p.chipy.length; i++) { int s = r.szerG(p.chipy[i]) + 24; boolean w = p.nr.getAsInt() == i, n = p.ma(a, b) && a >= cx && a < cx + s; if (FHClient.PROBA) Okno.GDZIE.put(p.chipy[i], new int[]{cx + s / 2, sy}); r.prost(cx, p.y, s, 28, 8, w ? BIALY : n ? NAD : KARTA); r.gruby(p.chipy[i], cx + 12, sy, w ? CZARNY : n ? BIALY : CICHY); p.chipX[i] = cx; cx += s + 6; } p.chipX[p.chipy.length] = cx; return; }
		if (p.rodzaj.equals("podglad")) { podglad(r, p); return; }
		if (p.rodzaj.equals("tekst")) { boolean w = p == pisany; r.gruby(p.nazwa, p.x + 2, p.y + 8, CICHY); if (p.opis != null) { int s = r.szer(p.opis), wolne = p.w - r.szerG(p.nazwa) - 16; if (wolne > 60) { String o = r.utnij(p.opis, wolne, false); r.tekst(o, p.x + p.w - r.szer(o), p.y + 8, 0xFF8A8A92); } } r.ramka(p.x, p.y + 18, p.w, 34, 8, 0xFF0A0A0C, w ? BIALY : Rys.miks(0xFF4A4A52, BIALY, p.nad)); String s = w ? wpis : p.wartosc.get(); while (s.length() > 1 && r.szer(s) > p.w - 30) s = w ? s.substring(1) : s.substring(0, s.length() - 1); r.tekst(s + (w && System.currentTimeMillis() / 500 % 2 == 0 ? "|" : ""), p.x + 13, p.y + 35, BIALY); return; }
		r.ramka(p.x, p.y, p.w, p.h, 8, zywe ? Rys.miks(KARTA, NAD, p.nad) : KARTA, zywe ? Rys.miks(0xFF35353B, BIALY, p.nad * .8f) : 0xFF2A2A2F);
		switch (p.rodzaj) {
			case "modul" -> {
				r.prost(p.x + 11, sy - 17, 34, 34, 10, Rys.miks(POLE, kolor, p.anim)); r.ikona(p.ikona, p.x + 28, sy, Rys.miks(CICHY, CZARNY, p.anim)); int max = p.w - 72;
				String s = p.nazwa; int c = Rys.miks(0xFFC9C9CF, BIALY, p.anim); int i = r.szerG(s) > max ? s.lastIndexOf(' ', s.length() - 2) : -1; while (i > 0 && r.szerG(s.substring(0, i)) > max) i = s.lastIndexOf(' ', i - 1);
				if (i > 0) { r.gruby(s.substring(0, i), p.x + 54, sy - 6, c); r.gruby(r.utnij(s.substring(i + 1), max, true), p.x + 54, sy + 6, c); } else r.gruby(r.utnij(s, max, true), p.x + 54, sy, c);
				if (p.nad > .4f && a < p.x + p.w - 26) podpowiedz = p.modul.opis(); if (p.nad > .05f) r.ikona(Ikony.GEAR_SIX, p.x + p.w - 14, p.y + 14, a > p.x + p.w - 26 && b < p.y + 26 ? BIALY : 0xFF8A8A92);
			}
			case "wl" -> { r.tekst(r.utnij(p.nazwa, p.w - 66, false), p.x + 14, sy, BIALY); int k = pr - 30; r.prost(k, sy - 8, 30, 16, 8, Rys.miks(POLE, kolor, p.anim)); r.kolo(k + 8 + Math.round(p.anim * 14), sy, 6, Rys.miks(0xFFD6D6DB, CZARNY, p.anim)); }
			case "wybor", "info" -> { String s = p.wartosc.get(); int sz = r.szerG(s); if (p.wybierz != null) { r.ikona(Ikony.CARET_RIGHT, pr - 4, sy, CICHY); pr -= 14; } r.gruby(s, pr - sz, sy, p.wybierz != null ? kolor : BIALY); r.tekst(r.utnij(p.nazwa, pr - sz - p.x - 22, false), p.x + 14, sy, BIALY); }
			case "suwak" -> { String s = p.wartosc.get(); r.tekst(p.nazwa, p.x + 14, p.y + 17, BIALY); r.gruby(s, pr - r.szerG(s), p.y + 17, kolor); int t0 = p.x + 16, sz = p.w - 32, q = (int) Math.round(sz * p.ile.getAsDouble()); r.prost(t0, p.y + 33, sz, 4, 2, POLE); if (q > 4) r.prost(t0, p.y + 33, q, 4, 2, kolor); r.kolo(t0 + q, p.y + 35, p == suwak ? 7 : 6, BIALY); }
			case "akcja" -> { r.ikona(p.ikona, p.x + 21, sy, kolor); r.gruby(r.utnij(p.nazwa, p.w - 48, true), p.x + 36, sy, BIALY); }
			case "liczba" -> { r.tytul(p.wartosc.get(), p.x + 14, p.y + 32, kolor); r.tekst(r.utnij(p.nazwa, p.w - 28, false), p.x + 14, p.y + 56, CICHY); }
			case "kolory" -> { r.tekst(p.nazwa, p.x + 14, sy, BIALY); int n = Ustawienia.KOLORY.length, k = p.x + p.w - 12 - (n + 1) * 26, in = p.nr.getAsInt(), ix = k + n * 26 + 13; if (in >= Ustawienia.WLASNY) { r.kolo(ix, sy, 11, BIALY); r.kolo(ix, sy, 10, KARTA); r.kolo(ix, sy, 7, Ustawienia.kolor(in)); } else { r.kolo(ix, sy, 8, POLE); r.ikona(Ikony.PLUS, ix, sy, BIALY); } for (int i = 0; i < n; i++) { int cx = k + i * 26 + 13; if (p.nr.getAsInt() == i) { r.kolo(cx, sy, 11, BIALY); r.kolo(cx, sy, 10, KARTA); } r.kolo(cx, sy, p.nr.getAsInt() == i ? 7 : 8, Ustawienia.kolor(i)); } }
			default -> { }
		}
	}

	private void podglad(Rys r, Pole p) {
		Modul m = p.modul; int kw = Math.min(250, p.w / 2 - 10), kx = p.x + p.w - kw; r.ramka(p.x, p.y, p.w, p.h, 10, KARTA, 0xFF35353B); r.prost(p.x + 14, p.y + 14, 34, 34, 10, m.u().wl ? BIALY : POLE); r.ikona(m.ikona, p.x + 31, p.y + 31, m.u().wl ? CZARNY : BIALY); r.gruby(r.utnij(m.nazwa(), p.w - kw - 76, true), p.x + 58, p.y + 31, BIALY);
		int y = p.y + 62, sz = p.w - kw - 28; String l = ""; for (String q : m.opis().split(" ")) { String n = l.isEmpty() ? q : l + " " + q; if (r.szer(n) > sz) { r.tekst(l, p.x + 14, y, CICHY); y += 13; l = q; } else l = n; } r.tekst(l, p.x + 14, y, CICHY);
		r.g.fillGradient(kx, p.y + 6, p.x + p.w - 6, p.y + p.h - 6, 0xFF7FA8C9, 0xFF4E6B41); float s = Math.min(m.u().s * 1.6f, Math.min((kw - 30f) / m.w, (p.h - 26f) / m.h)); if (m instanceof Moduly.Obrazek || !m.osobno()) { float e = r.gra(1000) / 1000f; r.wGrze(() -> m.rysujTu(r.g, minecraft, (kx + (kw - 6 - m.w * s) / 2f) * e, (p.y + (p.h - m.h * s) / 2f) * e, s * e)); }
	}
	private void celowniki(Rys r, Pole p, double a, double b, int kolor) {
		String[] n = Celownik.nazwy(); int kw = (p.w - 4 * ODST) / 5, kh = (p.h - ODST) / 2;
		for (int i = 0; i < 10; i++) {
			int kx = p.x + i % 5 * (kw + ODST), ky = p.y + i / 5 * (kh + ODST); boolean w = p.nr.getAsInt() == i, nad = p.ma(a, b) && a >= kx && a < kx + kw && b >= ky && b < ky + kh; if (FHClient.PROBA) Okno.GDZIE.put(n[i], new int[]{kx + kw / 2, ky + kh / 2}); r.prost(kx, ky, kw, kh, 10, w ? kolor : nad ? NAD : KARTA); r.prost(kx + 2, ky + 2, kw - 4, kh - 4, 8, w ? 0xFF151517 : nad ? NAD : KARTA);
			int cx = kx + kw / 2, cy = ky + 31; if (i == 0) { r.g.fill(cx - 7, cy - 1, cx + 7, cy + 1, BIALY); r.g.fill(cx - 1, cy - 7, cx + 1, cy + 7, BIALY); } else if (i > Celownik.GOTOWYCH && Celownik.zKodu(Ustawienia.u.celownikWlasne[i - 7]) == null) r.ikona(Ikony.PLUS, cx, cy, CICHY); else Celownik.podglad(r, Celownik.siatka(i, 0, 0), Celownik.N, cx, cy, 1); r.srodek(n[i], cx, ky + kh - 13, w ? BIALY : CICHY);
		}
	}

	/** Lewa strona: logo, zakładki i krajobraz z bloków, na którym stoi postać gracza. */
	private void bok(Rys r, double a, double b, int kolor, int mx, int my) {
		int sx = x + 6, sy = y + 6, sw = BOK - 12, sh = h - 12, dol = sy + sh, wn = Math.max(0, sh - 62 - IKONY.length * 32 - 4), gora = dol - wn;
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
	@Override public void onClose() { Ustawienia.zapisz(); Cheaty.zapisz(); if (!samModul) minecraft.options.save(); minecraft.setScreen(wroc); }
}
