package app.fhclient;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/** Czas spędzony w kliencie i statystyki ze światów gracza. Wszystko zostaje na dysku, w folderach profili. */
final class Czas {
	static final class Dane { long razem; int starty; TreeMap<String, Long> dni = new TreeMap<>(); }
	/** Suma ze wszystkich światów: czas w tikach, droga w centymetrach. */
	static final class Suma { long czas, smierci, moby, gracze, bloki, droga, skoki, obrazenia; int swiaty; }
	private static final Gson GSON = new Gson(); private static final Path GRA = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize(), PLIK = GRA.resolve("config/fhclient-czas.json");
	static Dane d = new Dane(); private static long ostatnio, zapisano; static volatile Suma suma; static volatile long inne;

	static void start() { d = czytaj(PLIK); d.starty++; ostatnio = System.currentTimeMillis(); }
	private static Dane czytaj(Path p) { try { Dane x = Files.exists(p) ? GSON.fromJson(Files.readString(p), Dane.class) : null; if (x != null) { if (x.dni == null) x.dni = new TreeMap<>(); return x; } } catch (Exception e) { FHClient.LOG.warn("Nie wczytano czasu gry", e); } return new Dane(); }
	static void tick() { long n = System.currentTimeMillis(), k = Math.max(0, Math.min(60000, n - ostatnio)); if (k < 1000) return; ostatnio = n; d.razem += k; d.dni.merge(LocalDate.now().toString(), k, Long::sum); while (d.dni.size() > 60) d.dni.pollFirstEntry(); if (n - zapisano > 30000) zapisz(); }
	static void zapisz() { zapisano = System.currentTimeMillis(); try { Files.createDirectories(PLIK.getParent()); Files.writeString(PLIK, GSON.toJson(d)); } catch (IOException e) { FHClient.LOG.warn("Nie zapisano czasu gry", e); } }
	static long razem() { return d.razem + inne; }
	static long dzis() { return d.dni.getOrDefault(LocalDate.now().toString(), 0L); }
	static String opis(long ms) { long m = ms / 60000; return m < 60 ? m + " min" : m / 60 + " h " + m % 60 + " min"; }

	/** Foldery wszystkich profili FH Client; każdy ma swoje światy. */
	private static List<Path> profile() {
		List<Path> l = new ArrayList<>(); Path r = GRA.getParent();
		if (r != null && r.getFileName() != null && r.getFileName().toString().equals("profile")) try (DirectoryStream<Path> s = Files.newDirectoryStream(r)) { for (Path p : s) if (Files.isDirectory(p)) l.add(p); } catch (IOException e) { /* zostaje sam bieżący */ }
		if (l.isEmpty()) l.add(GRA); String a = System.getenv("APPDATA"); if (a != null) { Path m = Path.of(a, ".minecraft"); if (Files.isDirectory(m) && !l.contains(m)) l.add(m); } return l;
	}
	static void policz(Minecraft mc) {
		String id = mc.getUser().getProfileId().toString();
		Thread w = new Thread(() -> {
			Suma s = new Suma(); long c = 0;
			for (Path p : profile()) {
				if (!p.equals(GRA)) c += czytaj(p.resolve("config/fhclient-czas.json")).razem;
				if (Files.isDirectory(p.resolve("saves"))) try (DirectoryStream<Path> l = Files.newDirectoryStream(p.resolve("saves"))) { for (Path q : l) if (Files.isDirectory(q)) { s.swiaty++; Path f = q.resolve("stats/" + id + ".json"); if (Files.exists(f)) try { dodaj(s, JsonParser.parseString(Files.readString(f)).getAsJsonObject().getAsJsonObject("stats")); } catch (Exception e) { /* uszkodzony plik pomijamy */ } } } catch (IOException e) { /* brak dostępu do folderu */ }
			}
			inne = c; suma = s;
		}, "FH statystyki"); w.setDaemon(true); w.start();
	}
	private static void dodaj(Suma s, JsonObject o) {
		if (o == null) return; JsonObject c = o.getAsJsonObject("minecraft:custom"), m = o.getAsJsonObject("minecraft:mined"); if (m != null) for (Map.Entry<String, JsonElement> e : m.entrySet()) s.bloki += e.getValue().getAsLong(); if (c == null) return;
		Map<String, Long> w = new HashMap<>(); for (Map.Entry<String, JsonElement> e : c.entrySet()) { long v = e.getValue().getAsLong(); w.put(e.getKey(), v); if (e.getKey().endsWith("_one_cm")) s.droga += v; }
		s.czas += w.getOrDefault("minecraft:play_time", 0L); s.smierci += w.getOrDefault("minecraft:deaths", 0L); s.moby += w.getOrDefault("minecraft:mob_kills", 0L); s.gracze += w.getOrDefault("minecraft:player_kills", 0L); s.skoki += w.getOrDefault("minecraft:jump", 0L); s.obrazenia += w.getOrDefault("minecraft:damage_dealt", 0L);
	}
}
