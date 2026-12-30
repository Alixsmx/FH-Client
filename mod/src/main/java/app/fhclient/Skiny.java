package app.fhclient;

import static app.fhclient.Ustawienia.t;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;

/** Skiny w grze: szafa wspólna z launcherem, wyszukiwarka, wklejanie i zmiana skina na koncie gracza. */
final class Skiny {
	/** id, nazwa, smukly: tak samo zapisuje je launcher. hash: skin znaleziony w sieci. stan: 0 nieruszony, 1 wczytuje się, 2 gotowy, 3 uszkodzony. */
	static final class Skin { String id = "", nazwa = ""; boolean smukly; transient String hash; transient Pliki.Dane dane; transient Pliki.Rys o; transient int stan; }
	/** Skin zmieniony w tej grze. null: gracz ma ten, z którym wszedł. */
	static Pliki.Rys zalozony; static boolean smukly;
	private static final Path FOLDER = folder(), PLIK = FOLDER.resolve("skiny.json"), PAMIEC = Modrinth.GRA.resolve("config/fhclient-skiny"); private static final Gson GSON = new Gson(); private static List<Skin> szafa;
	private static final HttpClient K = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();

	/** Profil z launchera leży w profile/id, a szafa obok. Bez launchera szafa jest w folderze gry. */
	private static Path folder() { Path p = Modrinth.GRA.toAbsolutePath().normalize().getParent(); return p != null && p.getFileName() != null && p.getFileName().toString().equals("profile") && p.getParent() != null ? p.getParent().resolve("skiny") : Modrinth.GRA.resolve("config/fhclient-szafa"); }
	static List<Skin> szafa() { if (szafa == null) wczytajSzafe(); return szafa; }
	/** Gracz mógł w międzyczasie dodać coś w launcherze. */
	static void wczytajSzafe() {
		List<Skin> n = new ArrayList<>(), byly = szafa == null ? List.of() : szafa; try { List<Skin> l = Files.exists(PLIK) ? GSON.fromJson(Files.readString(PLIK), new TypeToken<List<Skin>>() { }.getType()) : null; if (l != null) for (Skin s : l) if (s != null && s.id != null && s.id.matches("[0-9a-f]{16}") && s.nazwa != null) n.add(byly.stream().filter(x -> x.id.equals(s.id)).findFirst().map(x -> { x.nazwa = s.nazwa; x.smukly = s.smukly; return x; }).orElse(s)); } catch (Exception e) { FHClient.LOG.warn("Nie wczytano szafy", e); } szafa = n;
	}
	private static void zapisz() { try { Files.createDirectories(FOLDER); Path p = PLIK.resolveSibling("skiny.json.tmp"); Files.writeString(p, GSON.toJson(szafa)); Files.move(p, PLIK, StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { FHClient.LOG.warn("Nie zapisano szafy", e); } }
	static void zapiszZmiany() { zapisz(); }
	static Skin dodaj(Skin z) throws Exception {
		byte[] b = Pliki.png(z.dane); wczytajSzafe(); Skin s = new Skin(); s.id = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)).substring(0, 16); s.nazwa = z.nazwa.isBlank() ? "Skin" : z.nazwa.substring(0, Math.min(24, z.nazwa.length())); s.smukly = z.smukly; s.dane = z.dane;
		Files.createDirectories(FOLDER); Files.write(FOLDER.resolve(s.id + ".png"), b); szafa.removeIf(x -> x.id.equals(s.id)); szafa.add(0, s); zapisz(); return s;
	}
	static void usun(Skin s) { wczytajSzafe(); szafa.removeIf(x -> x.id.equals(s.id)); try { Files.deleteIfExists(FOLDER.resolve(s.id + ".png")); } catch (IOException e) { /* zostanie sam plik */ } zapisz(); zwolnij(s); }
	static void zwolnij(Skin s) { if (s.o != null) { s.o.usun(); s.o = null; } s.stan = 0; }

	/** Wczytuje obrazek przy pierwszym pytaniu, w tle. */
	static boolean gotowy(Skin s) {
		if (s.stan == 2) return true; if (s.stan != 0) return false; s.stan = 1;
		if (s.dane != null) { s.o = Pliki.obraz("skin", s.dane); s.stan = 2; return true; }
		Modrinth.GRAFIKI.execute(() -> { Pliki.Dane d = null; boolean cienkie = s.smukly; try { byte[] b = s.hash != null ? zSieci(s.hash) : Files.readAllBytes(FOLDER.resolve(s.id + ".png")); d = popraw(Pliki.wczytaj(b)); if (s.hash != null) cienkie = cienkie(d); } catch (Exception e) { FHClient.LOG.info("Skin {}: {}", s.hash != null ? s.hash : s.id, e.toString()); } Pliki.Dane g = d; boolean c = cienkie; Minecraft.getInstance().execute(() -> { if (g == null) { s.stan = 3; return; } if (s.stan != 1) return; s.dane = g; s.smukly = c; s.o = Pliki.obraz("skin", g); s.stan = 2; }); }); return false;
	}
	private static byte[] zSieci(String h) throws Exception {
		Path f = PAMIEC.resolve(h + ".png"); if (Files.exists(f)) return Files.readAllBytes(f); byte[] b; try { b = pobierz("https://textures.minecraft.net/texture/" + h); } catch (IOException e) { Thread.sleep(400); b = pobierz("https://textures.minecraft.net/texture/" + h); } Files.createDirectories(PAMIEC); Files.write(f, b); return b;
	}
	private static HttpRequest.Builder prosba(String u) { return HttpRequest.newBuilder(URI.create(u)).timeout(Duration.ofSeconds(12)).header("User-Agent", "Alixsmx-FH-Client/" + FHClient.wersja() + " (github.com/Alixsmx/FH-Client)"); }
	private static byte[] pobierz(String u) throws IOException, InterruptedException { HttpResponse<InputStream> o = K.send(prosba(u).build(), HttpResponse.BodyHandlers.ofInputStream()); try (InputStream i = o.body()) { if (o.statusCode() != 200) throw new IOException(URI.create(u).getHost() + ": " + o.statusCode()); byte[] b = i.readNBytes(300_001); if (b.length > 300_000) throw new IOException(t("Ten plik jest za duży na skin", "This file is too big for a skin")); return b; } }
	private static JsonObject json(String u) throws IOException, InterruptedException { HttpResponse<String> o = K.send(prosba(u).build(), HttpResponse.BodyHandlers.ofString()); if (o.statusCode() != 200) throw new IOException(URI.create(u).getHost() + ": " + o.statusCode()); return JsonParser.parseString(o.body()).getAsJsonObject(); }

	// ── Obrazek ──
	private static void pelne(int[] p, int x0, int y0, int x1, int y1) { for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) p[y * 64 + x] |= 0xFF000000; }
	/** Doprowadza skin do 64 na 64: stary format dostaje drugą rękę i nogę, a obrazek skopiowany bez przezroczystości traci tło. Tak samo robi gra. */
	static Pliki.Dane popraw(Pliki.Dane d) throws IOException {
		if (d.w() != 64 || d.h() != 64 && d.h() != 32) throw new IOException(t("Skin musi mieć 64 na 64 piksele, a ten obrazek ma ", "A skin must be 64 by 64 pixels, this image is ") + d.w() + " x " + d.h()); int[] p = new int[4096]; System.arraycopy(d.p(), 0, p, 0, d.p().length); boolean stary = d.h() == 32, pusto = false; for (int k : d.p()) if ((k >>> 24) < 255) { pusto = true; break; }
		if (stary) { int[][] c = {{4, 16, 16, 32, 4, 4}, {8, 16, 16, 32, 4, 4}, {0, 20, 24, 32, 4, 12}, {4, 20, 16, 32, 4, 12}, {8, 20, 8, 32, 4, 12}, {12, 20, 16, 32, 4, 12}, {44, 16, -8, 32, 4, 4}, {48, 16, -8, 32, 4, 4}, {40, 20, 0, 32, 4, 12}, {44, 20, -8, 32, 4, 12}, {48, 20, -16, 32, 4, 12}, {52, 20, -8, 32, 4, 12}}; for (int[] q : c) for (int j = 0; j < q[5]; j++) for (int i = 0; i < q[4]; i++) p[(q[1] + q[3] + j) * 64 + q[0] + q[2] + q[4] - 1 - i] = p[(q[1] + j) * 64 + q[0] + i]; }
		if (!pusto) { int tlo = p[0]; if (stary) { for (int y = 0; y < 16; y++) for (int x = 32; x < 64; x++) p[y * 64 + x] = 0; } else for (int i = 0; i < p.length; i++) if (p[i] == tlo) p[i] = 0; }
		boolean cienkie = !stary && (p[20 * 64 + 54] >>> 24) == 0; pelne(p, 0, 0, 32, 16); pelne(p, 0, 16, 64, 32); pelne(p, 16, 48, 48, 64); if (cienkie) for (int y = 20; y < 32; y++) p[y * 64 + 54] = p[y * 64 + 55] = 0; return new Pliki.Dane(64, 64, p);
	}
	/** Skin z cienkimi rękami ma pusty czwarty słupek pikseli na ręce. */
	static boolean cienkie(Pliki.Dane d) { return (d.p()[20 * 64 + 54] >>> 24) == 0; }
	static Skin nowy(String nazwa, byte[] b) throws IOException { Skin s = new Skin(); s.nazwa = nazwa; s.dane = popraw(Pliki.wczytaj(b)); s.smukly = cienkie(s.dane); return s; }

	// ── Zmiana skina ──
	/** Podmienia skin na własnej postaci w tej grze. */
	static void naSobie(Skin s) { if (s.dane == null) return; Pliki.Rys stary = zalozony; zalozony = Pliki.obraz("nasobie", s.dane); smukly = s.smukly; if (stary != null) stary.usun(); }
	/** Wysyła skin do Mojanga kontem, na którym gracz właśnie gra. */
	static void zaloz(Minecraft mc, Skin s, BiConsumer<Boolean, String> na) {
		Modrinth.PRACA.execute(() -> {
			String b = null; try {
				if (s.dane == null) { s.dane = popraw(Pliki.wczytaj(s.hash != null ? zSieci(s.hash) : Files.readAllBytes(FOLDER.resolve(s.id + ".png")))); }
				String g = "fh" + Long.toHexString(System.nanoTime()); var o = new ByteArrayOutputStream(); o.write(("--" + g + "\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n" + (s.smukly ? "slim" : "classic") + "\r\n--" + g + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\nContent-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8)); o.write(Pliki.png(s.dane)); o.write(("\r\n--" + g + "--\r\n").getBytes(StandardCharsets.UTF_8));
				int k = K.send(prosba("https://api.minecraftservices.com/minecraft/profile/skins").header("Authorization", "Bearer " + mc.getUser().getAccessToken()).header("Content-Type", "multipart/form-data; boundary=" + g).POST(HttpRequest.BodyPublishers.ofByteArray(o.toByteArray())).build(), HttpResponse.BodyHandlers.discarding()).statusCode();
				if (k == 429) b = t("Za szybko zmieniasz skiny, odczekaj chwilę.", "You change skins too fast, wait a moment."); else if (k == 401 || k == 403) b = t("Minecraft nie rozpoznał konta. Włącz grę jeszcze raz z launchera na koncie premium.", "Minecraft did not accept the account. Restart the game from the launcher."); else if (k != 200) b = t("Minecraft nie przyjął tego skina, kod ", "Minecraft rejected this skin, code ") + k;
			} catch (Exception e) { FHClient.LOG.info("Zmiana skina: {}", e.toString()); b = t("Nie udało się zmienić skina. Sprawdź internet.", "Could not change the skin. Check your connection."); }
			String w = b; mc.execute(() -> { if (w == null) naSobie(s); na.accept(w == null, w == null ? t("Skin zmieniony. Ty widzisz go od razu, inni po Twoim ponownym wejściu na serwer.", "Skin changed. You see it now, others after you rejoin.") : w); });
		});
	}

	// ── Wklejanie ──
	/** Ze schowka: obrazek, skopiowany plik, ścieżka, link albo nick gracza. */
	static void wklej(Minecraft mc, BiConsumer<Skin, String> na) { String s = mc.keyboardHandler.getClipboard().trim(); wTle(mc, na, () -> zeSchowka(s)); }
	static void zPliku(Minecraft mc, Path p, BiConsumer<Skin, String> na) { wTle(mc, na, () -> plik(p)); }
	private static void wTle(Minecraft mc, BiConsumer<Skin, String> na, java.util.concurrent.Callable<Skin> co) { Modrinth.PRACA.execute(() -> { Skin s = null; String b = ""; try { s = co.call(); } catch (Exception e) { FHClient.LOG.info("Wklejanie skina: {}", e.toString()); b = e instanceof IOException && e.getMessage() != null ? e.getMessage() : t("Nie udało się wczytać tego skina", "Could not load this skin"); } Skin g = s; String k = b; mc.execute(() -> na.accept(g, k)); }); }
	private static Skin plik(Path p) throws IOException { if (Files.size(p) > 300_000) throw new IOException(t("Ten plik jest za duży na skin", "This file is too big for a skin")); return nowy(p.getFileName().toString().replaceAll("(?i)\\.png$", ""), Files.readAllBytes(p)); }
	private static Skin zeSchowka(String s) throws Exception {
		if (s.isEmpty()) { byte[] b = zWindowsa(); if (b == null) throw new IOException(t("Schowek jest pusty. Skopiuj obrazek, plik, link albo nick gracza.", "The clipboard is empty. Copy an image, file, link or player name.")); return nowy(t("Wklejony", "Pasted"), b); }
		if (s.matches("\\w{2,16}")) return zNicku(s);
		if (s.matches("https?://\\S+")) { var m = java.util.regex.Pattern.compile("https?://(?:\\w+\\.)?namemc\\.com/skin/([0-9a-f]{16})").matcher(s); byte[] b = pobierz(m.find() ? "https://s.namemc.com/i/" + m.group(1) + ".png" : s.replaceFirst("^http:", "https:")); if (b.length < 8 || b[0] != (byte) 0x89 || b[1] != 'P') throw new IOException(t("Pod tym linkiem nie ma skina. Skopiuj adres samego obrazka PNG.", "There is no skin under this link. Copy the PNG image address.")); return nowy(t("Z linku", "From link"), b); }
		try { Path p = Path.of(s.replaceAll("^\"|\"$", "")); if (Files.isRegularFile(p)) return plik(p); } catch (java.nio.file.InvalidPathException e) { /* to nie ścieżka */ } throw new IOException(t("W schowku nie ma skina. Skopiuj obrazek, plik, link albo nick gracza.", "No skin in the clipboard. Copy an image, file, link or player name."));
	}
	static Skin zNicku(String n) throws Exception {
		String id; try { id = json("https://api.mojang.com/users/profiles/minecraft/" + n).get("id").getAsString(); } catch (IOException e) { throw new IOException(t("Nie ma konta premium o nicku ", "No premium account named ") + n); }
		return zKonta(id, n);
	}
	/** Skin konta o tym numerze, prosto od Mojanga. */
	static Skin zKonta(String id, String n) throws Exception {
		for (JsonElement e : json("https://sessionserver.mojang.com/session/minecraft/profile/" + id.replaceAll("[^0-9a-fA-F]", "")).getAsJsonArray("properties")) if (e.getAsJsonObject().get("name").getAsString().equals("textures")) { JsonObject x = JsonParser.parseString(new String(Base64.getDecoder().decode(e.getAsJsonObject().get("value").getAsString()), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("textures"); if (!x.has("SKIN")) break; JsonObject k = x.getAsJsonObject("SKIN"); Skin s = nowy(n, zSieci(k.get("url").getAsString().replaceAll(".*/", ""))); s.smukly = k.has("metadata"); return s; }
		throw new IOException(t("Ten gracz nie ma własnego skina", "This player has no custom skin"));
	}
	/** Minecraft czyta ze schowka tylko tekst, więc o obrazek i plik pytamy Windowsa. null: nic tam nie ma. */
	private static byte[] zWindowsa() throws Exception {
		if (!System.getProperty("os.name").startsWith("Windows")) return null; Path f = Files.createTempFile("fh-skin", ".png"); Files.delete(f);
		try (InputStream i = Skiny.class.getResourceAsStream("/assets/fhclient/schowek.ps1")) {
			ProcessBuilder b = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-STA", "-Command", new String(i.readAllBytes(), StandardCharsets.UTF_8).replaceAll("\\s*\\n\\s*", " ")); b.environment().put("FH_PLIK", f.toString()); b.redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD); Process p = b.start(); if (!p.waitFor(12, java.util.concurrent.TimeUnit.SECONDS)) p.destroyForcibly(); return Files.exists(f) && Files.size(f) <= 8_000_000 ? Files.readAllBytes(f) : null;
		} finally { Files.deleteIfExists(f); }
	}

	/** Skiny graczy z rankingu, po numerze konta. Każdego pobieramy raz na uruchomienie gry. */
	static final java.util.Map<String, Skin> GRACZE = new java.util.HashMap<>();
	static Skin gracza(String uuid, String nick) {
		Skin s = GRACZE.get(uuid); if (s != null) return s; Skin n = new Skin(); n.nazwa = nick; n.stan = 1; GRACZE.put(uuid, n);
		Modrinth.GRAFIKI.execute(() -> { Skin z = null; try { z = zKonta(uuid, nick); } catch (Exception e) { FHClient.LOG.info("Skin gracza {}: {}", nick, e.toString()); } Skin g = z; Minecraft.getInstance().execute(() -> { if (g == null) { n.stan = 3; return; } n.smukly = g.smukly; n.dane = g.dane; n.stan = 0; gotowy(n); }); }); return n;
	}

	// ── Wyszukiwarka ──
	private static final java.util.regex.Pattern KAWALEK = java.util.regex.Pattern.compile("(?:^|_)(?:leg|arm|head|body|torso|chest|hand|foot)(?:_|$)", java.util.regex.Pattern.CASE_INSENSITIVE);
	/** Jedno szukanie. Baza jest pełna pociętych kawałków postaci, więc bierzemy kolejne strony, aż uzbiera się dość całych skinów. */
	static final class Szukanie {
		final String co; final List<Skin> l = new ArrayList<>(); boolean trwa, koniec; String blad = ""; private String po = ""; private boolean stare; private int strona; private final Set<String> byly = new HashSet<>();
		Szukanie(String co) { this.co = co.trim(); }
		void dalej() {
			if (trwa || koniec) return; trwa = true; blad = ""; Modrinth.PRACA.execute(() -> { List<Skin> n = new ArrayList<>(); String b = ""; boolean k = false; try { for (int i = 0; i < 5 && n.size() < 24 && !k; i++) k = !strona(n); } catch (Exception e) { FHClient.LOG.info("Szukanie skinów: {}", e.toString()); if (n.isEmpty()) b = t("Baza skinów nie odpowiada. Spróbuj za chwilę.", "The skin library is not responding. Try again soon."); } String q = b; boolean z = k; Minecraft.getInstance().execute(() -> { l.addAll(n); blad = q; koniec = z; trwa = false; }); });
		}
		private boolean strona(List<Skin> n) throws Exception {
			String f = URLEncoder.encode(co, StandardCharsets.UTF_8); boolean jest; if (!stare) try { JsonObject d = json("https://api.mineskin.org/v2/skins?size=64&filter=" + f + (po.isEmpty() ? "" : "&after=" + po)); var a = d.getAsJsonArray("skins"); for (JsonElement e : a) wez(n, e.getAsJsonObject(), "texture"); JsonObject p = d.has("pagination") && d.get("pagination").isJsonObject() ? d.getAsJsonObject("pagination") : new JsonObject(); po = p.has("next") && p.get("next").isJsonObject() && p.getAsJsonObject("next").has("after") ? p.getAsJsonObject("next").get("after").getAsString() : ""; return !po.isEmpty() && a.size() > 0; } catch (IOException | RuntimeException e) { stare = true; }
			var a = json("https://api.mineskin.org/get/list/" + strona++ + "?size=64&filter=" + f).getAsJsonArray("skins"); for (JsonElement e : a) wez(n, e.getAsJsonObject(), "url"); return a.size() == 64;
		}
		private void wez(List<Skin> n, JsonObject o, String pole) { if (!o.has(pole) || !o.has("name") || o.get("name").isJsonNull() || o.get(pole).isJsonNull()) return; String h = o.get(pole).getAsString().replaceAll(".*/", ""), z = o.get("name").getAsString().trim(); if (z.isEmpty() || KAWALEK.matcher(z).find() || !h.matches("[0-9a-f]{30,64}") || !byly.add(h)) return; Skin s = new Skin(); s.nazwa = z; s.hash = h; n.add(s); }
	}
}
