package app.fhclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/** Wszystko, co zapamiętujemy: config/fhclient.json. */
public final class Ustawienia {
	static final class Hud { boolean wl; float x, y, s = 1; }

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PLIK = FabricLoader.getInstance().getConfigDir().resolve("fhclient.json");
	static final int[] KOLORY = {0xFFFFFF, 0xFF4A26, 0xFFC21A, 0x5BE37D, 0x4FC3FF, 0x9A7BFF, 0xFF6FB5};
	public static Ustawienia u = new Ustawienia();

	Map<String, Hud> hud = new HashMap<>();
	int kolor = 0, tlo = 45, wielkosc = 100;
	boolean cien = true, angielski = false;
	public int celownik = 0;
	int celownikWielkosc = 5, celownikPrzerwa = 2;
	boolean znacznik = true, niskieHp = false, sprint = false;

	static int akcent() { return 0xFF000000 | KOLORY[Math.floorMod(u.kolor, KOLORY.length)]; }
	static String t(String pl, String en) { return u.angielski ? en : pl; }

	static void wczytaj() {
		try {
			if (!Files.exists(PLIK)) return;
			Ustawienia z = GSON.fromJson(Files.readString(PLIK), Ustawienia.class);
			if (z != null) { u = z; if (u.hud == null) u.hud = new HashMap<>(); }
		} catch (Exception e) { FHClient.LOG.warn("Nie wczytano ustawień, zaczynam od domyślnych", e); }
	}

	static void zapisz() {
		try {
			Path t = PLIK.resolveSibling("fhclient.json.tmp");
			Files.createDirectories(PLIK.getParent());
			Files.writeString(t, GSON.toJson(u));
			Files.move(t, PLIK, StandardCopyOption.REPLACE_EXISTING);
		} catch (Exception e) { FHClient.LOG.warn("Nie zapisano ustawień", e); }
	}
}
