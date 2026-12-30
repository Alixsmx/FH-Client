package app.fhclient;

import static app.fhclient.Ustawienia.t;

import com.google.gson.JsonArray;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.screens.Screen;

/** Mody, shadery i tekstury z Modrintha, pliki gracza i to, co jest już zainstalowane. */
final class MenuMody extends Okno {
	private static final String[] TYPY = {"mod", "shader", "resourcepack", "moje"};
	/** Kategoria na Modrincie, ikona, nazwa. */
	private static String[][] kategorie(String typ) {
		return switch (typ) {
			case "shader" -> new String[][]{{"", Ikony.SQUARES_FOUR, t("Wszystkie", "All")}, {"potato", Ikony.ROCKET_LAUNCH, t("Na słaby PC", "Weak PC")}, {"low", Ikony.GAUGE, t("Lekkie", "Light")}, {"medium", Ikony.SLIDERS_HORIZONTAL, t("Średnie", "Medium")}, {"high", Ikony.GRAPHICS_CARD, t("Ciężkie", "Heavy")}, {"realistic", Ikony.CAMERA, t("Realistyczne", "Realistic")}, {"semi-realistic", Ikony.IMAGE, t("Pół na pół", "Semi-realistic")}, {"vanilla-like", Ikony.CUBE, t("Jak Minecraft", "Vanilla-like")}, {"fantasy", Ikony.MAGIC_WAND, t("Baśniowe", "Fantasy")}, {"cartoon", Ikony.PALETTE, t("Kreskówka", "Cartoon")}, {"atmosphere", Ikony.CLOUD_RAIN, t("Klimat i mgła", "Atmosphere")}, {"reflections", Ikony.DROP, t("Odbicia", "Reflections")}};
			case "resourcepack" -> new String[][]{{"", Ikony.SQUARES_FOUR, t("Wszystkie", "All")}, {"combat", Ikony.SWORD, "PvP"}, {"16x", Ikony.CUBE, "16x"}, {"32x", Ikony.CUBE, "32x"}, {"64x", Ikony.CUBE, "64x"}, {"128x", Ikony.CUBE, "128x"}, {"simplistic", Ikony.SPARKLE, t("Proste", "Simple")}, {"realistic", Ikony.CAMERA, t("Realistyczne", "Realistic")}, {"themed", Ikony.PALETTE, t("Z motywem", "Themed")}, {"gui", Ikony.LAYOUT, t("Menu i paski", "Interface")}, {"audio", Ikony.BELL, t("Dźwięki", "Sounds")}, {"vanilla-like", Ikony.TREE, t("Jak Minecraft", "Vanilla-like")}};
			default -> new String[][]{{"", Ikony.SQUARES_FOUR, t("Wszystkie", "All")}, {"optimization", Ikony.ROCKET_LAUNCH, t("Optymalizacja", "Performance")}, {"utility", Ikony.HAMMER, t("Przydatne", "Utility")}, {"food", Ikony.CARROT, t("Jedzenie", "Food")}, {"equipment", Ikony.SWORD, t("Broń i zbroja", "Equipment")}, {"mobs", Ikony.PAW_PRINT, t("Moby", "Mobs")}, {"worldgen", Ikony.MOUNTAINS, t("Świat", "World")}, {"technology", Ikony.PLUGS, t("Maszyny", "Technology")}, {"magic", Ikony.MAGIC_WAND, t("Magia", "Magic")}, {"decoration", Ikony.PLANT, t("Dekoracje", "Decoration")}, {"adventure", Ikony.COMPASS, t("Przygoda", "Adventure")}, {"storage", Ikony.PACKAGE, t("Skrzynie", "Storage")}, {"transportation", Ikony.MAP_TRIFOLD, t("Transport", "Transport")}, {"social", Ikony.CHAT_CIRCLE, t("Czat i znajomi", "Social")}};
		};
	}
	private String typ; private List<Modrinth.Projekt> l = List.of(); private int od, razem, kat, nr; private long czekaj; private String stan = ""; private boolean praca; private final Map<String, Modrinth.Projekt> wybrane = new LinkedHashMap<>();
	MenuMody(Screen wroc, String typ) { super(wroc, t("Mody i dodatki", "Mods and add-ons"), Ikony.PUZZLE_PIECE); this.typ = typ; maksW = 1040; maksH = 600; Modrinth.odswiezMam(); szukaj(); }
	private void szukaj() {
		if (typ.equals("moje")) { stan = ""; return; } int n = ++nr, o = od; String q = szukaj, tp = typ, k = kategorie(typ)[kat][0]; stan = t("Szukam", "Searching");
		Modrinth.PRACA.execute(() -> { try { Modrinth.Strona s = Modrinth.szukaj(q, tp, k, o); wynik(n, s.lista(), s.razem(), s.lista().isEmpty() ? t("Nic nie znalazłem", "Nothing found") : ""); } catch (Exception e) { wynik(n, List.of(), 0, t("Modrinth nie odpowiada. Sprawdź internet.", "Modrinth is not responding.")); } });
	}
	private void wynik(int n, List<Modrinth.Projekt> x, int ile, String s) { net.minecraft.client.Minecraft.getInstance().execute(() -> { if (n != nr) return; l = x; razem = ile; stan = s; }); }
	@Override void pisano() { czekaj = Zegar.ms() + 350; }
	private void strona(int o) { od = o; cel = przewin = 0; l = List.of(); szukaj(); }
	private void typ(String t) { typ = t; kat = 0; wybrane.clear(); strona(0); }
	void pobierz(java.util.Collection<Modrinth.Projekt> lista, java.util.function.Consumer<String> koniec) {
		if (praca || lista.isEmpty()) return; praca = true; var co = List.copyOf(lista); var mc = minecraft; String tp = co.get(0).typ();
		Modrinth.PRACA.execute(() -> { String w; try { w = Modrinth.pobierz(co, tp, s -> mc.execute(() -> stan = s)); } catch (Exception e) { w = e.getMessage() == null ? e.toString() : e.getMessage(); } String k = w; mc.execute(() -> { praca = false; stan = ""; wybrane.clear(); koniec.accept(k); }); });
	}
	boolean praca() { return praca; }
	String stan() { return stan; }
	@Override public void onFilesDrop(List<Path> p) { dymek(Modrinth.dodajPliki(p)); }
	private void zPliku() { Pliki.wybierz("Dodaj mody, shadery albo tekstury", "Mody i paczki", true, p -> dymek(Modrinth.dodajPliki(p)), "*.jar", "*.zip"); }

	@Override void rysuj() {
		if (czekaj > 0 && Zegar.ms() > czekaj) { czekaj = 0; strona(0); } pole(t("Szukaj po nazwie", "Search by name"), x + w - 320, y + 15, 268);
		int nrT = List.of(TYPY).indexOf(typ); zakladki(new String[]{t("Mody", "Mods"), t("Shadery", "Shaders"), t("Tekstury", "Textures"), t("Zainstalowane", "Installed")}, nrT, tx, ty, i -> typ(TYPY[i])); String gdzie = "Minecraft " + Nazwy.wersja() + ", Fabric"; r.tekst(gdzie, tx + tw - r.szer(gdzie), ty + 14, CICHY);
		int gy = ty + 38, lh = ty + th - gy - 44, bok = typ.equals("moje") ? 0 : 158;
		if (bok > 0) { String[][] k = kategorie(typ); int kh = Math.min(31, lh / k.length); for (int i = 0; i < k.length; i++) { int q = i, py = gy + i * kh; boolean on = kat == i, n = strefa(tx, py, bok - 14, kh - 3, () -> { kat = q; strona(0); }); if (FHClient.PROBA) GDZIE.put(k[i][2], new int[]{tx + 60, py + kh / 2}); r.prost(tx, py, bok - 14, kh - 3, 7, on ? BIALY : n ? NAD : 0xFF141417); int c = on ? CZARNY : n ? BIALY : CICHY; r.ikona(k[i][1], tx + 15, py + kh / 2 - 1, c); r.gruby(r.utnij(k[i][2], bok - 50, true), tx + 30, py + kh / 2 - 1, c); } }
		int x0 = tx, w0 = tw; tx += bok; tw -= bok; if (typ.equals("moje")) moje(gy, lh); else wyniki(gy, lh); tx = x0; tw = w0;
		int by = ty + th - 34; guzik(Ikony.UPLOAD_SIMPLE, t("Dodaj z pliku", "Add from file"), tx, by, 150, 34, false, this::zPliku); if (typ.equals("moje")) { r.tekst(t("Zmiany działają od następnego włączenia gry z launchera FH", "Changes work after the next launch"), tx + 166, by + 17, CICHY); return; }
		r.tekst(praca ? r.utnij(stan, tw - 450, false) : wybrane.isEmpty() ? t("Kliknij mod, żeby zobaczyć opis. Ptaszkiem zaznaczysz kilka naraz.", "Click a mod for details. Tick to select several.") : t("Zaznaczone: ", "Selected: ") + wybrane.size(), tx + 166, by + 17, wybrane.isEmpty() ? CICHY : BIALY);
		if (!wybrane.isEmpty() && !praca) guzik(Ikony.X, t("Odznacz", "Clear"), tx + tw - 262, by, 96, 34, false, wybrane::clear); guzik(Ikony.DOWNLOAD_SIMPLE, praca ? t("Pobieram", "Downloading") : t("Pobierz", "Download"), tx + tw - 158, by, 158, 34, true, wybrane.isEmpty() || praca ? null : () -> pobierz(wybrane.values(), this::dymek));
	}
	private void wyniki(int gy, int lh) {
		int ly = lista(gy, lh), kw = (tw - 16) / 2, i = 0;
		for (Modrinth.Projekt p : l) {
			int px = tx + i % 2 * (kw + 8), py = ly + i / 2 * 68; if (FHClient.PROBA) GDZIE.put("#" + i, new int[]{px + kw / 2, py + 28}); i++; if (py > gy + lh || py + 62 < gy) continue; boolean mam = Modrinth.MAM.contains(p.id()), wy = wybrane.containsKey(p.id()), n = strefa(px, py, kw, 62, () -> minecraft.setScreen(new ModOkno(this, p)));
			float m = ruch(p.id(), n); r.ramka(px, py, kw, 62, 8, Rys.miks(KARTA, NAD, m), wy ? BIALY : Rys.miks(RAMKA, 0xFF9A9AA2, m)); Modrinth.rysujGrafike(r, p.ikona(), p.nazwa(), px + 9, py + 9, 44); int qx = px + kw - 32; r.gruby(r.utnij(p.nazwa(), kw - 104, true), px + 63, py + 14, BIALY); r.tekst(r.utnij(p.autor() + ", " + Profil.liczba(p.pobrania()) + t(" pobrań", " downloads"), kw - 104, false), px + 63, py + 28, 0xFF7E7E88);
			String o = p.opis(), o1 = r.utnij(o, kw - 74, false); r.tekst(o1, px + 63, py + 45, CICHY); if (mam) { r.ikona(Ikony.CHECK, qx + 12, py + 19, 0xFF6FF0B0); if (a >= qx && a < qx + 24 && b >= py + 6 && b < py + 32) podpowiedz = t("Masz ten mod", "Installed"); } else { boolean nk = strefa(qx, py + 7, 24, 24, praca ? null : () -> { if (wybrane.remove(p.id()) == null) wybrane.put(p.id(), p); }); if (FHClient.PROBA) GDZIE.put("v" + (i - 1), new int[]{qx + 12, py + 19}); r.ramka(qx, py + 7, 24, 24, 6, wy ? BIALY : 0xFF0C0C0E, wy || nk ? BIALY : 0xFF5A5A62); if (wy) r.ikona(Ikony.CHECK, qx + 12, py + 19, CZARNY); if (nk) podpowiedz = t("Zaznacz do pobrania", "Select for download"); }
		}
		int ile = (i + 1) / 2 * 68; if (razem > 30 && !l.isEmpty()) { if (od > 0) guzik(Ikony.CARET_LEFT, t("Poprzednie 30", "Previous 30"), tx, ly + ile + 4, 150, 32, false, () -> strona(Math.max(0, od - 30))); if (od + 30 < razem) guzik(Ikony.CARET_RIGHT, t("Następne 30", "Next 30"), tx + tw - 166, ly + ile + 4, 150, 32, true, () -> strona(od + 30)); String s = od / 30 + 1 + " / " + ((razem + 29) / 30); r.tekst(s, tx + (tw - r.szer(s)) / 2, ly + ile + 20, CICHY); ile += 44; }
		koniecListy(ile); if (l.isEmpty()) srodek(stan, gy + 40, CICHY);
	}

	// ── Zainstalowane: nazwy, grafiki i opisy z samych modów ──
	private record Mam(String id, String nazwa, String wersja, String opis, String plik, Pliki.Rys ikona) { }
	private static List<Mam> mam; private static Set<String> wylacz;
	private static final Path LISTA = Modrinth.GRA.resolve("config/fhclient-wylacz.json");
	private static void wczytajMoje() {
		mam = new ArrayList<>(); wylacz = new HashSet<>(); try { if (Files.exists(LISTA)) for (var e : com.google.gson.JsonParser.parseString(Files.readString(LISTA)).getAsJsonArray()) wylacz.add(e.getAsString()); } catch (Exception e) { FHClient.LOG.warn("Lista wyłączonych modów", e); }
		for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
			String mid = m.getMetadata().getId(); if (m.getContainingMod().isPresent() || mid.startsWith("fabric-") && !mid.equals("fabric-api") || mid.startsWith("com_twelvemonkeys") || m.getMetadata().getType().equals("builtin") || m.getMetadata().getId().equals("fabricloader")) continue; String plik = ""; try { plik = m.getOrigin().getPaths().get(0).getFileName().toString(); } catch (RuntimeException e) { /* mod bez pliku */ }
			Pliki.Rys ik = null; try { var s = m.getMetadata().getIconPath(64).flatMap(m::findPath); if (s.isPresent()) ik = Pliki.obraz("moj", Pliki.zmniejsz(Pliki.wczytaj(Files.readAllBytes(s.get())), 88)); } catch (Exception e) { /* zostaje litera */ }
			mam.add(new Mam(m.getMetadata().getId(), m.getMetadata().getName(), m.getMetadata().getVersion().getFriendlyString(), m.getMetadata().getDescription().replaceAll("\\s+", " "), plik, ik));
		}
		mam.sort(java.util.Comparator.comparing(x -> x.nazwa.toLowerCase()));
	}
	private static void zapiszMoje() { JsonArray a = new JsonArray(); wylacz.forEach(a::add); try { Files.createDirectories(LISTA.getParent()); Files.writeString(LISTA, a.toString()); } catch (java.io.IOException e) { FHClient.LOG.warn("Lista wyłączonych modów", e); } }
	private void moje(int gy, int lh) {
		if (mam == null) wczytajMoje(); String q = szukaj.toLowerCase(); int ly = lista(gy, lh), kw = (tw - 16) / 2, i = 0;
		for (Mam m : mam) {
			if (!q.isEmpty() && !(m.nazwa + " " + m.id).toLowerCase().contains(q)) continue; int px = tx + i % 2 * (kw + 8), py = ly + i / 2 * 68; i++; if (py > gy + lh || py + 62 < gy) continue; boolean stale = m.id.equals("fhclient") || m.id.equals("fabric-api") || m.plik.isEmpty(), on = !wylacz.contains(m.plik); r.ramka(px, py, kw, 62, 8, KARTA, RAMKA); if (m.ikona != null) m.ikona.o.rysuj(r.g, px + 9, py + 9, 0, 0, 44, 44, 44, 44, on ? -1 : 0x60FFFFFF); else Modrinth.rysujGrafike(r, "", m.nazwa, px + 9, py + 9, 44);
			r.gruby(r.utnij(m.nazwa, kw - 120, true), px + 63, py + 14, on ? BIALY : CICHY); r.tekst(r.utnij(m.wersja, kw - 120, false), px + 63, py + 28, 0xFF7E7E88); r.tekst(r.utnij(m.opis, kw - 74, false), px + 63, py + 45, CICHY); if (stale) continue; float f = ruch("!" + m.id, on); int k = px + kw - 42; strefa(k - 6, py + 6, 42, 26, () -> { if (!wylacz.remove(m.plik)) wylacz.add(m.plik); zapiszMoje(); }); r.prost(k, py + 11, 30, 16, 8, Rys.miks(0xFF313137, BIALY, f)); r.kolo(k + 8 + Math.round(f * 14), py + 19, 6, Rys.miks(0xFFD6D6DB, CZARNY, f));
		}
		koniecListy((i + 1) / 2 * 68);
	}
}
