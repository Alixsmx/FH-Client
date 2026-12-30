package app.fhclient;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;

/** Wyszukiwanie i pobieranie z Modrintha: tylko pliki pasujące do tej wersji gry, razem z wymaganymi modami. */
final class Modrinth {
	record Projekt(String id, String nazwa, String opis, String autor, long pobrania) { }
	record Strona(List<Projekt> lista, int razem) { }
	private static final String API = "https://api.modrinth.com/v2"; private static final HttpClient K = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
	static final ExecutorService PRACA = Executors.newFixedThreadPool(3, r -> { Thread t = new Thread(r, "FH Modrinth"); t.setDaemon(true); return t; });
	static final Path GRA = FabricLoader.getInstance().getGameDir();
	/** Projekty leżące już w folderze mods. */
	static final Set<String> MAM = java.util.concurrent.ConcurrentHashMap.newKeySet();

	private static HttpRequest.Builder prosba(String u) { return HttpRequest.newBuilder(URI.create(u)).timeout(Duration.ofSeconds(30)).header("User-Agent", "Alixsmx/FH-Client/" + FHClient.wersja()); }
	private static JsonElement json(HttpRequest q) throws IOException, InterruptedException { HttpResponse<String> o = K.send(q, HttpResponse.BodyHandlers.ofString()); if (o.statusCode() != 200) throw new IOException("Modrinth: " + o.statusCode()); return JsonParser.parseString(o.body()); }
	private static String q(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

	/** typ: mod albo shader. */
	static Strona szukaj(String co, String typ, String kategoria, int od) throws IOException, InterruptedException {
		String f = "[[\"project_type:" + typ + "\"],[\"versions:" + Nazwy.wersja() + "\"]" + (typ.equals("mod") ? ",[\"categories:fabric\"],[\"client_side:required\",\"client_side:optional\"]" : ",[\"categories:iris\"]") + (kategoria.isEmpty() ? "" : ",[\"categories:" + kategoria + "\"]") + "]";
		JsonObject o = json(prosba(API + "/search?limit=30&offset=" + od + "&index=" + (co.isBlank() ? "downloads" : "relevance") + "&query=" + q(co) + "&facets=" + q(f)).build()).getAsJsonObject(); List<Projekt> l = new ArrayList<>();
		for (JsonElement e : o.getAsJsonArray("hits")) { JsonObject h = e.getAsJsonObject(); l.add(new Projekt(h.get("project_id").getAsString(), h.get("title").getAsString(), h.get("description").getAsString().replace('\n', ' '), h.get("author").getAsString(), h.get("downloads").getAsLong())); }
		return new Strona(l, o.get("total_hits").getAsInt());
	}
	private static JsonObject wersja(String projekt, String typ) throws IOException, InterruptedException {
		JsonArray a = json(prosba(API + "/project/" + q(projekt) + "/version?loaders=" + q(typ.equals("mod") ? "[\"fabric\"]" : "[\"iris\"]") + "&game_versions=" + q("[\"" + Nazwy.wersja() + "\"]")).build()).getAsJsonArray(); JsonObject naj = null;
		for (JsonElement e : a) { JsonObject v = e.getAsJsonObject(); if (naj == null || !naj.get("version_type").getAsString().equals("release") && v.get("version_type").getAsString().equals("release")) naj = v; } return naj;
	}
	/** Rozpoznaje zainstalowane mody po sumie pliku. Klucz: projekt, wartość: opis wersji. */
	private static Map<String, JsonObject> zainstalowane() throws Exception {
		JsonArray s = new JsonArray(); Path m = GRA.resolve("mods"); Map<String, JsonObject> w = new HashMap<>(); if (!Files.isDirectory(m)) return w;
		try (DirectoryStream<Path> l = Files.newDirectoryStream(m, "*.jar")) { for (Path p : l) s.add(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(p)))); } if (s.isEmpty()) return w;
		JsonObject c = new JsonObject(); c.add("hashes", s); c.addProperty("algorithm", "sha1"); JsonObject o = json(prosba(API + "/version_files").header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(c.toString())).build()).getAsJsonObject();
		for (Map.Entry<String, JsonElement> e : o.entrySet()) { JsonObject v = e.getValue().getAsJsonObject(); w.put(v.get("project_id").getAsString(), v); } MAM.addAll(w.keySet()); return w;
	}
	static void odswiezMam() { PRACA.execute(() -> { try { zainstalowane(); } catch (Exception e) { FHClient.LOG.info("Nie rozpoznano modów: {}", e.toString()); } }); }
	private static boolean kloci(JsonObject v, String projekt) { for (JsonElement e : v.getAsJsonArray("dependencies")) { JsonObject d = e.getAsJsonObject(); if (d.get("dependency_type").getAsString().equals("incompatible") && !d.get("project_id").isJsonNull() && d.get("project_id").getAsString().equals(projekt)) return true; } return false; }

	/** Pobiera wybrane projekty. Zwraca krótkie podsumowanie po polsku lub angielsku. */
	static String pobierz(Collection<Projekt> co, String typ, Consumer<String> postep) throws Exception {
		Map<String, JsonObject> mam = typ.equals("mod") ? zainstalowane() : new HashMap<>(), nowe = new HashMap<>(); Map<String, String> nazwy = new HashMap<>(); List<String> kolejka = new ArrayList<>(), brak = new ArrayList<>(), kloca = new ArrayList<>(); Set<String> byly = new LinkedHashSet<>();
		for (Projekt p : co) { kolejka.add(p.id); nazwy.put(p.id, p.nazwa); }
		while (!kolejka.isEmpty()) {
			String id = kolejka.remove(0); if (!byly.add(id) || mam.containsKey(id)) continue; postep.accept(Ustawienia.t("Sprawdzam ", "Checking ") + nazwy.getOrDefault(id, id)); JsonObject v = wersja(id, typ); if (v == null) { brak.add(nazwy.getOrDefault(id, id)); continue; }
			String zly = null; for (Map<String, JsonObject> m : List.of(mam, nowe)) for (Map.Entry<String, JsonObject> e : m.entrySet()) if (kloci(v, e.getKey()) || kloci(e.getValue(), id)) zly = e.getValue().get("name").getAsString(); if (zly != null) { kloca.add(nazwy.getOrDefault(id, id) + " + " + zly); continue; }
			nowe.put(id, v); for (JsonElement e : v.getAsJsonArray("dependencies")) { JsonObject d = e.getAsJsonObject(); if (d.get("dependency_type").getAsString().equals("required") && !d.get("project_id").isJsonNull()) kolejka.add(d.get("project_id").getAsString()); }
		}
		Path cel = GRA.resolve(typ.equals("mod") ? "mods" : "shaderpacks"); Files.createDirectories(cel); int i = 0;
		for (Map.Entry<String, JsonObject> e : nowe.entrySet()) {
			JsonObject plik = null; for (JsonElement f : e.getValue().getAsJsonArray("files")) if (plik == null || f.getAsJsonObject().get("primary").getAsBoolean()) plik = f.getAsJsonObject(); if (plik == null) continue;
			String n = Path.of(plik.get("filename").getAsString()).getFileName().toString(), u = plik.get("url").getAsString(); if (!u.startsWith("https://cdn.modrinth.com/") || !n.matches("[^<>:\"/\\\\|?*]+\\.(jar|zip)")) continue; postep.accept(++i + " / " + nowe.size() + "  " + n);
			HttpResponse<byte[]> o = K.send(prosba(u).timeout(Duration.ofMinutes(3)).build(), HttpResponse.BodyHandlers.ofByteArray()); String suma = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(o.body())); if (o.statusCode() != 200 || !suma.equals(plik.getAsJsonObject("hashes").get("sha512").getAsString())) throw new IOException(Ustawienia.t("Uszkodzony plik ", "Damaged file ") + n);
			Path t = cel.resolve(n + ".tmp"); Files.write(t, o.body()); Files.move(t, cel.resolve(n), StandardCopyOption.REPLACE_EXISTING); if (typ.equals("mod")) MAM.add(e.getKey());
		}
		String w = i == 0 ? Ustawienia.t("Nic nowego do pobrania", "Nothing new to download") : typ.equals("mod") ? Ustawienia.t("Pobrane: " + i + ". Zadziałają po ponownym włączeniu gry", "Downloaded: " + i + ". Restart the game to use them") : Ustawienia.t("Pobrane: " + i, "Downloaded: " + i);
		if (!brak.isEmpty()) w += Ustawienia.t(". Brak na tę wersję: ", ". Not for this version: ") + String.join(", ", brak); if (!kloca.isEmpty()) w += Ustawienia.t(". Nie działają razem: ", ". Do not work together: ") + String.join(", ", kloca); return w;
	}
}
