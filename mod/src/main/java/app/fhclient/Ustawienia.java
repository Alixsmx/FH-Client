package app.fhclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Mth;

/** Wszystko, co zapamiętujemy: config/fhclient.json. */
public final class Ustawienia {
	static final class Hud { boolean wl; float x, y, s = 1; int kolor = -1; boolean bezTla; }

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PLIK = FabricLoader.getInstance().getConfigDir().resolve("fhclient.json");
	static final int[] KOLORY = {0xFFFFFF, 0xFF5A36, 0xFFC72E, 0x6FF0B0, 0x5CB0FF, 0xA98BFF, 0xFF7FC0, 0xFF5050};
	public static Ustawienia u = new Ustawienia();

	/** Numer wyglądu: przy zmianie domyślnego stylu starsze pliki dostają nowy, a układ elementów zostaje. */
	Integer styl = 3;
	Map<String, Hud> hud = new HashMap<>();
	int kolor = 0, kolorHud = 0, kolorRamki = 0, tlo = 70, wielkosc = 100;
	public boolean naszeMenu = true;
	boolean gladka = false, cien = true, ramka = true, znaczek = true, angielski = false, tecza = false;
	public int celownik = 0; public boolean animacja = true;
	int celownikWielkosc = 5, celownikPrzerwa = 2;
	boolean znacznik = true, niskieHp = false, sprint = false, skradanie = false, dzwiek = false, jasno = false;
	/** Styl HUD-u: kształt ramki, kolor tła i to, czy licznik FPS pokazuje szczyt. Te same nazwy zna launcher (HUD_OGOLNE). */
	int ramkaStyl = 0, kolorTla = 0; boolean szczyt = true; double jasnoscPrzed = .5;
	/** Ile najbliższych postaci rysować i z ilu bloków widać stojaki, ramki i leżące przedmioty. 0: bez limitu. */
	int limitBytow = 100, zasiegOzdob = 48;
	/** Mapa zapisuje okolicę także wtedy, gdy minimapa jest schowana. */
	boolean mapa = true, punkty = true, punktSmierci = true, noweRzeczy = true, uwagaNarzedzie = true; int mapaZoom = 2;
	public boolean godzinaCzatu = false, bezDeszczu = false, bezOgnia = false;
	/** Pora dnia na ekranie gracza: 0 prawdziwa, 1 ranek, 2 południe, 3 zachód, 4 noc. */
	int pora = 0; java.util.Set<String> zaznaczone = new java.util.HashSet<>();
	/** Płynność: tylu FPS pilnuje FH Client, sam zmniejszając liczbę rysowanych postaci i ozdób. 0: wyłączone. */
	int cel = 0;
	/** Licznik na pokaz: gracz sam go włącza i wie, że liczba jest zawyżona. */
	boolean podbity = false;

	static final int[] TLA = {0x000000, 0x18181E, 0x280C0C, 0x0C241A, 0x0E1A34, 0x221238};
	static int tlo() { return u.tlo * 255 / 100 << 24 | TLA[Math.floorMod(u.kolorTla, TLA.length)]; }
	static int akcent() { return 0xFF000000 | KOLORY[Math.floorMod(u.kolor, KOLORY.length)]; }
	static int kolor(int i) { return 0xFF000000 | KOLORY[Math.floorMod(i, KOLORY.length)]; }
	/** Kolor napisów na ekranie, opcjonalnie płynnie zmieniający się przez tęczę. */
	static int napis() { return u.tecza ? 0xFF000000 | Mth.hsvToRgb(System.currentTimeMillis() % 6000 / 6000f, .55f, 1) : 0xFF000000 | KOLORY[Math.floorMod(u.kolorHud, KOLORY.length)]; }
	static String t(String pl, String en) { return u.angielski ? en : pl; }

	private static long zmiana, sprawdzono;
	private static long data() { try { return Files.getLastModifiedTime(PLIK).toMillis(); } catch (Exception e) { return 0; } }
	/** Układ HUD-u można zmieniać w launcherze przy włączonej grze: raz na sekundę patrzymy, czy plik się zmienił. */
	static void odswiez() {
		long t = System.currentTimeMillis(); if (t - sprawdzono < 1000) return; sprawdzono = t;
		if (data() != zmiana) wczytaj();
	}

	private static Ustawienia wczytajZ(String s) { Ustawienia z = GSON.fromJson(s, Ustawienia.class); if (z != null && !s.contains("\"styl\"")) z.styl = null; return z; }

	static void wczytaj() {
		zmiana = data();
		try {
			if (!Files.exists(PLIK)) return;
			Ustawienia z = wczytajZ(Files.readString(PLIK));
			if (z != null) { if (z.styl == null) { z.styl = 2; z.gladka = false; z.tlo = 70; } if (z.styl < 3) { z.styl = 3; if (z.kolor == 1) z.kolor = 0; } u = z; if (u.hud == null) u.hud = new HashMap<>(); if (u.zaznaczone == null) u.zaznaczone = new java.util.HashSet<>(); }
		} catch (Exception e) { FHClient.LOG.warn("Nie wczytano ustawień, zaczynam od domyślnych", e); }
	}

	static void zapisz() {
		try {
			Path t = PLIK.resolveSibling("fhclient.json.tmp");
			Files.createDirectories(PLIK.getParent());
			Files.writeString(t, GSON.toJson(u));
			Files.move(t, PLIK, StandardCopyOption.REPLACE_EXISTING); zmiana = data();
		} catch (Exception e) { FHClient.LOG.warn("Nie zapisano ustawień", e); }
	}
}
