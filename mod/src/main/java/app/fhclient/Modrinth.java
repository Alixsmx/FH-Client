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
	record Projekt(String id, String nazwa, String opis, String autor, long pobrania, String ikona, String typ) { }
	/** Strona moda. wersja null: autor nie wydał go na tę wersję gry. */
	record Szczegoly(String tresc, long obserwuje, List<String> gry, List<String> kategorie, String licencja, String zmieniony, String wersja, String data, long rozmiar, int zaleznosci) { }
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
		String f = "[[\"project_type:" + typ + "\"],[\"versions:" + Nazwy.wersja() + "\"]" + (typ.equals("mod") ? ",[\"categories:fabric\"],[\"client_side:required\",\"client_side:optional\"]" : typ.equals("shader") ? ",[\"categories:iris\"]" : "") + (kategoria.isEmpty() ? "" : ",[\"categories:" + kategoria + "\"]") + "]";
		JsonObject o = json(prosba(API + "/search?limit=30&offset=" + od + "&index=" + (co.isBlank() ? "downloads" : "relevance") + "&query=" + q(co) + "&facets=" + q(f)).build()).getAsJsonObject(); List<Projekt> l = new ArrayList<>();
		for (JsonElement e : o.getAsJsonArray("hits")) { JsonObject h = e.getAsJsonObject(); l.add(new Projekt(h.get("project_id").getAsString(), h.get("title").getAsString(), h.get("description").getAsString().replace('\n', ' '), h.get("author").getAsString(), h.get("downloads").getAsLong(), h.has("icon_url") && !h.get("icon_url").isJsonNull() ? h.get("icon_url").getAsString() : "", typ)); }
		return new Strona(l, o.get("total_hits").getAsInt());
	}
	private static JsonObject wersja(String projekt, String typ) throws IOException, InterruptedException {
		JsonArray a = json(prosba(API + "/project/" + q(projekt) + "/version?loaders=" + q(typ.equals("mod") ? "[\"fabric\"]" : typ.equals("shader") ? "[\"iris\"]" : "[\"minecraft\"]") + "&game_versions=" + q("[\"" + Nazwy.wersja() + "\"]")).build()).getAsJsonArray(); JsonObject naj = null;
		for (JsonElement e : a) { JsonObject v = e.getAsJsonObject(); if (naj == null || !naj.get("version_type").getAsString().equals("release") && v.get("version_type").getAsString().equals("release")) naj = v; } return naj;
	}
	static String folder(String typ) { return typ.equals("mod") ? "mods" : typ.equals("shader") ? "shaderpacks" : "resourcepacks"; }
	private static List<String> napisy(JsonObject o, String k) { List<String> l = new ArrayList<>(); if (o.has(k) && o.get(k).isJsonArray()) for (JsonElement e : o.getAsJsonArray(k)) l.add(e.getAsString()); return l; }
	static Szczegoly szczegoly(Projekt p) throws IOException, InterruptedException {
		JsonObject o = json(prosba(API + "/project/" + q(p.id)).build()).getAsJsonObject(), v = wersja(p.id, p.typ); long b = 0; int zal = 0; if (v != null) { for (JsonElement f : v.getAsJsonArray("files")) if (b == 0 || f.getAsJsonObject().get("primary").getAsBoolean()) b = f.getAsJsonObject().get("size").getAsLong(); for (JsonElement d : v.getAsJsonArray("dependencies")) if (d.getAsJsonObject().get("dependency_type").getAsString().equals("required")) zal++; }
		String lic = o.has("license") && o.get("license").isJsonObject() ? o.getAsJsonObject("license").get("id").getAsString().replace("LicenseRef-", "") : ""; return new Szczegoly(o.get("body").getAsString(), o.get("followers").getAsLong(), napisy(o, "game_versions"), napisy(o, "categories"), lic, o.get("updated").getAsString().substring(0, 10), v == null ? null : v.get("version_number").getAsString(), v == null ? "" : v.get("date_published").getAsString().substring(0, 10), b, zal);
	}

	// ── Grafiki modów: pobieramy raz, zmniejszamy i trzymamy na dysku ──
	private static final Map<String, Pliki.Rys> IKONY = new java.util.LinkedHashMap<>(64, .75f, true) { @Override protected boolean removeEldestEntry(Map.Entry<String, Pliki.Rys> e) { if (size() < 260) return false; if (e.getValue().o != null) e.getValue().usun(); return true; } };
	private static final Set<String> CZEKAJA = new java.util.HashSet<>(); private static final ExecutorService GRAFIKI = Executors.newFixedThreadPool(4, r -> { Thread t = new Thread(r, "FH grafiki"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); return t; });
	/** Grafika moda w podanej wielkości. null, dopóki się nie pobierze albo gdy jej nie ma. */
	static Pliki.Rys grafika(String url, int px) {
		if (url == null || !url.startsWith("https://cdn.modrinth.com/")) return null; String k = px + url; Pliki.Rys g = IKONY.get(k); if (g != null) return g.o == null ? null : g; if (!CZEKAJA.add(k)) return null;
		GRAFIKI.execute(() -> {
			Pliki.Dane d = null; try { Path f = GRA.resolve("config/fhclient-ikony").resolve(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(url.getBytes(StandardCharsets.UTF_8))) + ".png"); if (Files.exists(f)) d = Pliki.wczytaj(Files.readAllBytes(f)); else { HttpResponse<byte[]> o = K.send(prosba(url).build(), HttpResponse.BodyHandlers.ofByteArray()); if (o.statusCode() == 200) { d = Pliki.zmniejsz(Pliki.wczytaj(o.body()), 160); Files.createDirectories(f.getParent()); Files.write(f, Pliki.png(d)); } } if (d != null) d = Pliki.zmniejsz(d, px); }
			catch (Throwable e) { FHClient.LOG.info("Grafika {}: {}", url, e.toString()); } Pliki.Dane w = d;
			net.minecraft.client.Minecraft.getInstance().execute(() -> { CZEKAJA.remove(k); IKONY.put(k, w == null ? new Pliki.Rys(null, 0, 0) : Pliki.obraz("mod", w)); });
		}); return null;
	}
	/** Grafika w kwadracie, a zanim się wczyta: pierwsza litera nazwy. */
	static void rysujGrafike(Rys r, String url, String nazwa, int x, int y, int d) {
		Pliki.Rys g = grafika(url, d * r.p); if (g != null) { int w = g.w >= g.h ? d : Math.max(1, d * g.w / g.h), h = g.h >= g.w ? d : Math.max(1, d * g.h / g.w); g.o.rysuj(r.g, x + (d - w) / 2, y + (d - h) / 2, 0, 0, w, h, w, h, -1); return; }
		r.prost(x, y, d, d, 10, 0xFF2E2E34); String l = nazwa.isEmpty() ? "?" : nazwa.substring(0, 1).toUpperCase(); r.tytul(l, x + d / 2 - r.f.width(Rys.t(l, "tytul", r.p)) / 2, y + d / 2, 0xFFC9C9CF);
	}

	/** Pliki gracza: sprawdzamy, co jest w środku, i kładziemy do właściwego folderu. */
	static String dodajPliki(List<Path> l) {
		int mody = 0, shadery = 0, paczki = 0; List<String> nie = new ArrayList<>();
		for (Path p : l) {
			String n = p.getFileName().toString(); if (!n.toLowerCase().matches(".*\\.(jar|zip)")) { nie.add(n + Ustawienia.t(": to nie jest plik .jar ani .zip", ": not a .jar or .zip file")); continue; }
			try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(p.toFile())) {
				String cel; var f = z.getEntry("fabric.mod.json"); if (f != null) {
					JsonObject o = JsonParser.parseString(new String(z.getInputStream(f).readNBytes(1_000_000), StandardCharsets.UTF_8)).getAsJsonObject(); JsonElement mc = o.has("depends") && o.get("depends").isJsonObject() ? o.getAsJsonObject("depends").get("minecraft") : null; if (mc != null && !pasuje(mc)) { nie.add(n + Ustawienia.t(": jest na inną wersję Minecrafta", ": made for another Minecraft version")); continue; } cel = "mods"; mody++;
				} else if (z.getEntry("META-INF/mods.toml") != null || z.getEntry("META-INF/neoforge.mods.toml") != null) { nie.add(n + Ustawienia.t(": to mod na Forge, a tu działa Fabric", ": a Forge mod, this is Fabric")); continue; }
				else if (z.stream().anyMatch(e -> e.getName().startsWith("shaders/"))) { cel = "shaderpacks"; shadery++; } else if (z.getEntry("pack.mcmeta") != null) { cel = "resourcepacks"; paczki++; } else { nie.add(n + Ustawienia.t(": to nie jest mod, shader ani paczka", ": not a mod, shader or pack")); continue; }
				Path d = GRA.resolve(cel); Files.createDirectories(d); Files.copy(p, d.resolve(n), StandardCopyOption.REPLACE_EXISTING);
			} catch (Exception e) { nie.add(n + Ustawienia.t(": uszkodzony plik", ": damaged file")); }
		}
		List<String> w = new ArrayList<>(); if (mody > 0) w.add(Ustawienia.t("Mody: " + mody + ", zadziałają po ponownym włączeniu gry", "Mods: " + mody + ", restart the game to use them")); if (shadery > 0) w.add(Ustawienia.t("Shadery: ", "Shaders: ") + shadery); if (paczki > 0) w.add(Ustawienia.t("Paczki tekstur: ", "Resource packs: ") + paczki); w.addAll(nie); return String.join(". ", w);
	}
	private static boolean pasuje(JsonElement mc) {
		try { var w = net.fabricmc.loader.api.Version.parse(Nazwy.wersja()); List<JsonElement> l = new ArrayList<>(); if (mc.isJsonArray()) mc.getAsJsonArray().forEach(l::add); else l.add(mc); for (JsonElement e : l) if (net.fabricmc.loader.api.metadata.version.VersionPredicate.parse(e.getAsString()).test(w)) return true; return false; } catch (Exception e) { return true; }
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
		Path cel = GRA.resolve(folder(typ)); Files.createDirectories(cel); int i = 0;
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
