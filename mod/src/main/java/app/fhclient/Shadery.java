package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

/** Shadery pod klawiszem O: włączanie, zmiana i pobieranie. Rysuje je Iris; łączymy się z nim przez nazwy, bo może go nie być. */
final class Shadery extends Okno {
	private List<String> l = new ArrayList<>(); private long sprawdzono; private String blad = "";
	Shadery(Screen wroc) { super(wroc, t("Shadery", "Shaders"), Ikony.SPARKLE); maksW = 620; maksH = 420; odswiez(); spiacy = !jest() && spi(); }

	private static final boolean JEST = FabricLoader.getInstance().isModLoaded("iris"); static boolean jest() { return JEST; }
	/** Launcher usypia Iris, dopóki nie ma żadnego shadera, bo bez niego tylko zabiera FPS-y. */
	private static boolean spi() { try (DirectoryStream<Path> s = Files.newDirectoryStream(Modrinth.GRA.resolve("mods"), "iris*.disabled")) { return s.iterator().hasNext(); } catch (IOException e) { return false; } }
	private boolean spiacy; private String naPotem = "";
	/** Wybór dla śpiącego Iris: launcher obudzi go przy następnym starcie, a on wczyta ten shader. */
	private void naPotem(String nazwa) {
		Path p = Modrinth.GRA.resolve("config/iris.properties"); java.util.Properties w = new java.util.Properties(); try { if (Files.exists(p)) try (var r = Files.newBufferedReader(p)) { w.load(r); } w.setProperty("shaderPack", nazwa); w.setProperty("enableShaders", "true"); Files.createDirectories(p.getParent()); try (var o = Files.newBufferedWriter(p)) { w.store(o, "Iris"); } naPotem = nazwa; blad = ""; } catch (IOException e) { FHClient.LOG.warn("Shader na potem", e); blad = t("Nie udało się zapisać wyboru", "Could not save your choice"); }
	}
	private static Object iris(String m, Object... a) throws ReflectiveOperationException { return Class.forName("net.irisshaders.iris.Iris").getMethod(m).invoke(null, a); }
	private static Object konf() throws ReflectiveOperationException { return iris("getIrisConfig"); }
	static boolean wlaczone() { try { return (boolean) konf().getClass().getMethod("areShadersEnabled").invoke(konf()); } catch (ReflectiveOperationException e) { return false; } }
	private static java.lang.reflect.Method paczka;
	/** Czy shader jest wczytany i włączony. Wiemy to, zanim Iris zacznie nim rysować. */
	static boolean uzywane() { try { if (paczka == null) paczka = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPack"); return ((Optional<?>) paczka.invoke(null)).isPresent(); } catch (ReflectiveOperationException | RuntimeException e) { return true; } }
	static String obecny() { try { return ((Optional<?>) konf().getClass().getMethod("getShaderPackName").invoke(konf())).map(Object::toString).orElse(""); } catch (ReflectiveOperationException e) { return ""; } }
	/** nazwa null: bez zmiany paczki. */
	static void ustaw(String nazwa, boolean wl) throws ReflectiveOperationException { Object k = konf(); if (nazwa != null) k.getClass().getMethod("setShaderPackName", String.class).invoke(k, nazwa); k.getClass().getMethod("setShadersEnabled", boolean.class).invoke(k, wl); k.getClass().getMethod("save").invoke(k); iris("reload"); }
	private void sprobuj(String nazwa, boolean wl) { try { ustaw(nazwa, wl); blad = ""; } catch (ReflectiveOperationException e) { FHClient.LOG.warn("Shader", e); blad = t("Iris nie przyjął tego shadera", "Iris rejected this shader"); } }
	private void odswiez() { sprawdzono = Zegar.ms(); List<String> n = new ArrayList<>(); Path p = Modrinth.GRA.resolve("shaderpacks"); if (Files.isDirectory(p)) try (DirectoryStream<Path> s = Files.newDirectoryStream(p)) { for (Path f : s) { String x = f.getFileName().toString(); if (x.endsWith(".zip") || Files.isDirectory(f) && Files.isDirectory(f.resolve("shaders"))) n.add(x); } } catch (IOException e) { /* pusta lista */ } n.sort(String.CASE_INSENSITIVE_ORDER); l = n; }

	private String znany = ""; private int poziom = -1;
	/** Niska, średnia i wysoka jakość z profili shadera, a obok ta, która pasuje do karty. */
	private void jakosc(String s, int y) {
		if (!znany.equals(s)) { znany = s; poziom = JakoscShadera.obecny(s); } String[] n = {t("Niska", "Low"), t("Średnia", "Medium"), t("Wysoka", "High")}; if (JakoscShadera.poziomy(s).isEmpty()) { r.tekst(t("Ten shader nie ma gotowych poziomów jakości. Zmienisz go w ustawieniach shadera.", "This shader has no quality presets. Use shader settings."), tx, y + 18, CICHY); return; }
		Sprzet.sprawdz(minecraft); int moja = JakoscShadera.dlaKarty(Sprzet.gpu), w = (tw - 16) / 3; for (int i = 0; i < 3; i++) { int k = i, x = tx + i * (w + 8); boolean on = i == poziom, nad = strefa(x, y, w, 38, () -> { try { JakoscShadera.ustaw(s, k); poziom = k; if (!spiacy) sprobuj(s, true); } catch (IOException e) { FHClient.LOG.warn("Jakość shadera", e); blad = t("Nie udało się zapisać ustawień shadera", "Could not save shader settings"); } });
			r.ramka(x, y, w, 38, 8, on ? BIALY : nad ? NAD : KARTA, on || nad ? BIALY : RAMKA); String o = i == moja ? t("dla Twojej karty", "for your card") : ""; int sz = r.szer(o); r.gruby(n[i], x + 14, y + 19, on ? CZARNY : BIALY); if (!o.isEmpty() && w > 100 + sz) r.tekst(o, x + w - 14 - sz, y + 19, on ? 0xFF3A3A40 : CICHY); }
	}
	@Override void rysuj() {
		if (!jest() && !spiacy) { srodek(t("Shadery rysuje mod Iris, a w tym profilu go nie ma.", "Shaders need the Iris mod, which is not in this profile."), ty + 60, CICHY); srodek(t("Dodasz go w launcherze albo tutaj:", "Add it in the launcher or here:"), ty + 78, CICHY); guzik(Ikony.PUZZLE_PIECE, t("Szukaj modów", "Find mods"), tx + tw / 2 - 90, ty + 100, 180, 36, true, () -> minecraft.setScreen(new MenuMody(this, "mod"))); return; }
		if (Zegar.ms() - sprawdzono > 1500) odswiez(); String ob = spiacy ? naPotem : obecny(); boolean wl = !ob.isEmpty() && (spiacy || wlaczone()) && l.contains(ob);
		if (spiacy) { r.ramka(tx, ty, tw, 40, 8, KARTA, RAMKA); r.ikona(wl ? Ikony.CHECK : Ikony.ROCKET_LAUNCH, tx + 22, ty + 20, BIALY); r.gruby(wl ? t("Gotowe, włączy się po ponownym uruchomieniu gry", "Done, it turns on after you restart the game") : t("Shadery śpią, żeby gra miała więcej FPS", "Shaders are asleep so the game runs faster"), tx + 42, ty + 14, BIALY); r.tekst(wl ? r.utnij(ob, tw - 60, false) : l.isEmpty() ? t("Pobierz jeden, a obudzą się przy następnym włączeniu gry", "Download one and they wake up the next time you play") : t("Wybierz shader z listy", "Pick a shader from the list"), tx + 42, ty + 28, CICHY); }
		else przelacznik(t("Shadery włączone", "Shaders enabled"), ob.isEmpty() ? t("Wybierz paczkę z listy", "Pick a pack below") : ob, tx, ty, tw, wl, l.isEmpty() ? null : () -> sprobuj(ob.isEmpty() || !l.contains(ob) ? l.get(0) : null, !wl));
		int gy = ty + 50; if (!ob.isEmpty() && l.contains(ob)) { jakosc(ob, gy); gy += 46; } int lh = ty + th - gy - 46, ly = lista(gy, lh), i = 0;
		for (String s : l) { boolean on = wl && s.equals(ob); int py = ly + i++ * 44; boolean n = strefa(tx, py, tw - 8, 38, () -> { if (spiacy) naPotem(s); else sprobuj(s, !on); }); r.ramka(tx, py, tw - 8, 38, 8, on ? BIALY : n ? NAD : KARTA, on || n ? BIALY : RAMKA); r.ikona(on ? Ikony.CHECK : Ikony.SPARKLE, tx + 21, py + 19, on ? CZARNY : CICHY); r.gruby(r.utnij(s.replaceFirst("\\.zip$", ""), tw - 190, true), tx + 40, py + 19, on ? CZARNY : BIALY); String o = on ? spiacy ? t("Wybrany", "Chosen") : t("Kliknij, żeby wyłączyć", "Click to turn off") : n ? t("Włącz", "Turn on") : ""; r.tekst(o, tx + tw - 22 - r.szer(o), py + 19, on ? 0xFF3A3A40 : BIALY); }
		koniecListy(i * 44); if (l.isEmpty()) { srodek(t("Nie masz jeszcze żadnego shadera", "You have no shaders yet"), gy + 50, BIALY); srodek(t("Pobierz jeden, a pojawi się tutaj sam", "Download one and it shows up here"), gy + 68, CICHY); }
		if (!blad.isEmpty()) r.tekst(blad, tx, gy + lh - 6, 0xFFFF8080);
		int by = ty + th - 36; guzik(Ikony.DOWNLOAD_SIMPLE, t("Pobierz z Modrintha", "Get from Modrinth"), tx, by, 190, 36, l.isEmpty(), () -> minecraft.setScreen(new MenuMody(this, "shader")));
		if (jest()) guzik(Ikony.SLIDERS_HORIZONTAL, t("Ustawienia shadera", "Shader settings"), tx + tw - 180, by, 180, 36, false, () -> { try { Object api = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null); minecraft.setScreen((Screen) Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("openMainIrisScreenObj", Object.class).invoke(api, this)); } catch (ReflectiveOperationException e) { blad = t("Ta wersja Iris nie ma takiego ekranu", "This Iris version has no such screen"); } });
	}
}
