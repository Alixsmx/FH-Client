package app.fhclient;

import com.google.gson.Gson;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

/** Adresy typu Alix.FHclient: pytamy usługę FH Client, gdzie teraz stoi ten serwer i jakich modów potrzebuje. */
public final class Nazwy {
	static final class Mod { String id, nazwa, plik, url, sha512; }
	static final class Rekord { String nazwa, adres, mc; List<Mod> mody = List.of(); }
	private record Wpis(Rekord r, long kiedy) { }

	private static final String USLUGA = "https://fhclient.netlify.app/s/";
	private static final Map<String, Wpis> PAMIEC = new ConcurrentHashMap<>();
	private static final HttpClient SIEC = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
	private static final Path MODY = FabricLoader.getInstance().getGameDir().resolve("mods"), DOLACZ = FabricLoader.getInstance().getConfigDir().resolve("fhclient-dolacz.txt");
	/** Serwer, dla którego mody już sprawdziliśmy. */
	static String zgoda;

	/** "Alix.FHclient", "alix.fh client" -> "alix", a dla zwykłych adresów null. */
	static String nazwa(String host) {
		String s = host.toLowerCase(Locale.ROOT).replace(" ", "");
		if (!s.endsWith(".fhclient")) return null;
		s = s.substring(0, s.length() - 9); return s.matches("[a-z0-9-]{1,24}") ? s : null;
	}
	static String wersja() { return FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString(); }

	/** Rekord serwera albo null, gdy takiej nazwy nie ma. Pyta przez internet, więc nie na wątku gry. */
	static Rekord znajdz(String nazwa, boolean swiezy) throws Exception {
		Wpis w = PAMIEC.get(nazwa); if (!swiezy && w != null && System.currentTimeMillis() - w.kiedy < 20000) return w.r;
		HttpResponse<String> o = SIEC.send(HttpRequest.newBuilder(URI.create(USLUGA + nazwa)).timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString());
		if (o.statusCode() != 200 && o.statusCode() != 404) throw new java.io.IOException("Usługa nazw: " + o.statusCode());
		Rekord r = o.statusCode() == 404 ? null : new Gson().fromJson(o.body(), Rekord.class); if (r != null && r.mody == null) r.mody = List.of();
		PAMIEC.put(nazwa, new Wpis(r, System.currentTimeMillis())); return r;
	}
	/** Prawdziwy adres zamiast nazwy. Na wątku gry tylko z pamięci, żeby obraz nie przyciął. */
	public static String adres(String host) {
		String n = nazwa(host); if (n == null) return host;
		try {
			Wpis w = PAMIEC.get(n); Rekord r = Minecraft.getInstance().isSameThread() ? w == null ? null : w.r : znajdz(n, false);
			if (r != null && r.adres != null && r.adres.matches("[a-z0-9-]+\\.[a-z0-9-]+\\.e4mc\\.link")) return r.adres;
		} catch (Exception e) { FHClient.LOG.warn("Nie znalazłem serwera {}: {}", host, e.toString()); }
		return host;
	}

	/** Wejście na serwer z nazwą najpierw sprawdza mody. Prawda: przejęliśmy łączenie. */
	public static boolean przejmij(Screen wroc, Minecraft mc, ServerData d) {
		String n = d == null ? null : nazwa(d.ip); if (n == null) return false;
		if (n.equals(zgoda)) { zgoda = null; return false; }
		mc.setScreen(new Dolacz(wroc, d, n)); return true;
	}
	static void polacz(Minecraft mc, Screen wroc, ServerData d, String n) {
		ServerList l = new ServerList(mc); l.load(); if (l.get(d.ip) == null) { l.add(d, false); l.save(); }
		zgoda = n; ConnectScreen.startConnecting(wroc, mc, ServerAddress.parseString(d.ip), d, false, null);
	}

	/** Ponowne wejście na serwer, z którego właśnie wyrzuciło. */
	static void wroc(Minecraft mc, ServerData d) { ConnectScreen.startConnecting(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(Glowny.zamiast(new net.minecraft.client.gui.screens.TitleScreen())), mc, ServerAddress.parseString(d.ip), d, false, null); }

	static boolean jest(Mod m) { return m.id != null && !m.id.isEmpty() && FabricLoader.getInstance().isModLoaded(m.id); }
	static boolean mozna(Mod m) { return m.url != null && m.sha512 != null && m.plik != null && m.url.startsWith("https://cdn.modrinth.com/") && m.plik.matches("[\\w.+()\\[\\] -]{1,120}\\.jar"); }
	static boolean pobrany(Mod m) { return mozna(m) && Files.exists(MODY.resolve(m.plik)); }
	/** Tylko z Modrintha i tylko, gdy plik zgadza się co do bajta z tym, co ma serwer. */
	static void pobierz(Mod m) throws Exception {
		byte[] b = SIEC.send(HttpRequest.newBuilder(URI.create(m.url)).timeout(Duration.ofMinutes(3)).build(), HttpResponse.BodyHandlers.ofByteArray()).body();
		if (!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(b)).equals(m.sha512)) throw new java.io.IOException(m.nazwa + ": zły plik");
		Files.createDirectories(MODY); Path t = MODY.resolve(m.plik + ".tmp"); Files.write(t, b); Files.move(t, MODY.resolve(m.plik), StandardCopyOption.REPLACE_EXISTING);
	}

	/** Zamyka grę, a po ponownym włączeniu wchodzi od razu na ten serwer. */
	static void zPowrotem(Minecraft mc, String adres) {
		try { Files.createDirectories(DOLACZ.getParent()); Files.writeString(DOLACZ, adres + "\n" + System.currentTimeMillis() + "\nrestart"); } catch (Exception e) { FHClient.LOG.warn("Nie zapisano serwera", e); }
		mc.stop();
	}
	static void poStarcie(Minecraft mc) {
		try {
			if (!Files.exists(DOLACZ)) return; String[] l = Files.readString(DOLACZ).split("\n"); Files.delete(DOLACZ);
			if (nazwa(l[0].trim()) == null || System.currentTimeMillis() - Long.parseLong(l[1].trim()) > 900000) return;
			mc.setScreen(new Dolacz(mc.screen, serwer(l[0].trim()), nazwa(l[0].trim())));
		} catch (Exception e) { FHClient.LOG.warn("Nie wszedłem na serwer po starcie", e); }
	}
	static ServerData serwer(String adres) { return new ServerData(adres, adres, ServerData.Type.OTHER); }
}
