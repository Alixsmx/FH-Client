package app.fhclient;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.zip.ZipFile;

/** Jakość shadera jednym kliknięciem. Autorzy shaderów dają gotowe profile, a my wybieramy z nich niski, średni i wysoki. Inne ustawienia gracza zostają. */
final class JakoscShadera {
	private JakoscShadera() { }
	private static final Path FOLDER = Modrinth.GRA.resolve("shaderpacks");
	/** Trzy zestawy ustawień: niski, średni, wysoki. Pusta lista, gdy shader nie ma profili. */
	private static final Map<String, List<Map<String, String>>> ZNANE = new HashMap<>();
	private static final String[][] NAZWY = {{"LOW", "VERYLOW", "LITE", "MINIMUM"}, {"MEDIUM", "MED", "NORMAL", "BALANCED", "DEFAULT"}, {"HIGH", "VERYHIGH", "ULTRA", "EXTREME"}};

	static List<Map<String, String>> poziomy(String paczka) { return ZNANE.computeIfAbsent(paczka, n -> { try { return czytaj(n); } catch (IOException | RuntimeException e) { FHClient.LOG.warn("Profile shadera {}", n, e); return List.of(); } }); }
	private static List<Map<String, String>> czytaj(String n) throws IOException {
		Path p = FOLDER.resolve(n); if (Files.isDirectory(p)) { Path f = p.resolve("shaders/shaders.properties"); if (!Files.exists(f)) return List.of(); try (InputStream i = Files.newInputStream(f)) { return rozbierz(i); } }
		try (ZipFile z = new ZipFile(p.toFile())) { var e = z.getEntry("shaders/shaders.properties"); if (e == null) return List.of(); try (InputStream i = z.getInputStream(e)) { return rozbierz(i); } }
	}
	static List<Map<String, String>> rozbierz(InputStream i) throws IOException {
		Map<String, String> profile = new HashMap<>(); List<String> kolej = new ArrayList<>(); BufferedReader r = new BufferedReader(new InputStreamReader(i, StandardCharsets.UTF_8));
		for (String l; (l = r.readLine()) != null; ) { l = l.trim(); if (!l.startsWith("profile.") || l.indexOf('=') < 0) continue; StringBuilder b = new StringBuilder(l); while (b.length() > 0 && b.charAt(b.length() - 1) == '\\') { b.setLength(b.length() - 1); String d = r.readLine(); if (d == null) break; b.append(' ').append(d.trim()); } int k = b.indexOf("="); String n = b.substring(8, k).trim(); if (profile.put(n, b.substring(k + 1).trim()) == null) kolej.add(n); }
		if (kolej.size() < 2) return List.of(); List<Map<String, String>> w = new ArrayList<>(); int[] zapas = {0, kolej.size() / 2, kolej.size() - 1};
		for (int p = 0; p < 3; p++) { String wybrany = null; for (String szukany : NAZWY[p]) { for (String n : kolej) if (n.equalsIgnoreCase(szukany)) { wybrany = n; break; } if (wybrany != null) break; } Map<String, String> m = new HashMap<>(); rozwin(wybrany == null ? kolej.get(zapas[p]) : wybrany, profile, m, new HashSet<>()); w.add(m); }
		return w;
	}
	private static void rozwin(String n, Map<String, String> profile, Map<String, String> m, Set<String> byly) {
		String t = profile.get(n); if (t == null || !byly.add(n)) return;
		for (String x : t.split("\\s+")) { if (x.isEmpty() || x.contains("program.")) continue; if (x.startsWith("profile.")) { rozwin(x.substring(8), profile, m, byly); continue; } int k = x.indexOf('=') >= 0 ? x.indexOf('=') : x.indexOf(':'); if (k > 0) m.put(x.substring(0, k), x.substring(k + 1)); else if (x.startsWith("!")) m.put(x.substring(1), "false"); else m.put(x, "true"); }
	}
	private static Properties opcje(String n) { Properties o = new Properties(); Path p = FOLDER.resolve(n + ".txt"); if (Files.exists(p)) try (InputStream i = Files.newInputStream(p)) { o.load(i); } catch (IOException | IllegalArgumentException e) { /* zaczynamy od nowa */ } return o; }
	/** Numer poziomu, który teraz działa, albo -1. */
	static int obecny(String n) { List<Map<String, String>> l = poziomy(n); Properties o = opcje(n); for (int i = 0; i < l.size(); i++) if (!l.get(i).isEmpty() && l.get(i).entrySet().stream().allMatch(e -> e.getValue().equals(o.getProperty(e.getKey())))) return i; return -1; }
	static void ustaw(String n, int poziom) throws IOException { Properties o = opcje(n); o.putAll(poziomy(n).get(poziom)); try (var w = Files.newBufferedWriter(FOLDER.resolve(n + ".txt"))) { o.store(w, null); } }
	/** Poziom dobrany do karty graficznej. */
	static int dlaKarty(String gpu) { String g = gpu.toUpperCase(java.util.Locale.ROOT); if (g.matches(".*RTX (30[789]|40[6789]|50[6789])0.*") || g.matches(".*RX (6[89]|7[6789]|90)\\d0.*")) return 2; return g.matches(".*(RTX|GTX 1[06][678]0|RX (5[67]|6|7)\\d00|ARC).*") ? 1 : 0; }
}
