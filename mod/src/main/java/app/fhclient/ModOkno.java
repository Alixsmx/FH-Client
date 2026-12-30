package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Strona jednego moda: grafika, opis, wersje gry i pobranie wersji pasującej do tego profilu. */
final class ModOkno extends Okno {
	private final Modrinth.Projekt p; private final MenuMody lista; private Modrinth.Szczegoly s; private String blad = ""; private List<String[]> linie; private int szer;
	ModOkno(MenuMody wroc, Modrinth.Projekt p) {
		super(wroc, p.nazwa(), Ikony.PUZZLE_PIECE); this.p = p; lista = wroc; maksW = 900; maksH = 560; var mc = net.minecraft.client.Minecraft.getInstance();
		Modrinth.PRACA.execute(() -> { try { Modrinth.Szczegoly x = Modrinth.szczegoly(p); mc.execute(() -> s = x); } catch (Exception e) { mc.execute(() -> blad = t("Modrinth nie odpowiada. Sprawdź internet.", "Modrinth is not responding.")); } });
	}
	/** Kolejne wersje skracamy do zakresów: 1.21.1 - 1.21.8. */
	static String zakresy(List<String> l) {
		List<int[]> w = new ArrayList<>(); for (String v : l) if (v.matches("1\\.\\d+(\\.\\d+)?")) { String[] q = v.split("\\."); w.add(new int[]{Integer.parseInt(q[1]), q.length > 2 ? Integer.parseInt(q[2]) : 0}); } if (w.isEmpty()) return l.isEmpty() ? "?" : l.get(l.size() - 1); w.sort((a, b) -> a[0] != b[0] ? a[0] - b[0] : a[1] - b[1]);
		List<String> z = new ArrayList<>(); for (int i = 0; i < w.size(); ) { int j = i; while (j + 1 < w.size() && w.get(j + 1)[0] == w.get(i)[0] && w.get(j + 1)[1] <= w.get(j)[1] + 1) j++; z.add(nazwa(w.get(i)) + (j > i ? " - " + nazwa(w.get(j)) : "")); i = j + 1; } int n = z.size(); return n > 4 ? nazwa(w.get(0)) + " … " + String.join(", ", z.subList(n - 3, n)) : String.join(", ", z);
	}
	private static String nazwa(int[] v) { return "1." + v[0] + (v[1] > 0 ? "." + v[1] : ""); }
	private static final Pattern OBRAZKI = Pattern.compile("!\\[[^\\]]*]\\([^)]*\\)"), LINKI = Pattern.compile("\\[([^\\]]*)]\\([^)]*\\)"), HTML = Pattern.compile("<[^>]{0,400}>"), KOD = Pattern.compile("(?s)```.*?```");
	/** Opis z Markdowna na zwykłe linie: nagłówki pogrubione, punkty z myślnikiem, bez obrazków i linków. */
	private void zloz(int w) {
		szer = w; linie = new ArrayList<>(); String o = KOD.matcher(s.tresc()).replaceAll(""); o = OBRAZKI.matcher(o).replaceAll(""); o = LINKI.matcher(o).replaceAll("$1"); o = HTML.matcher(o).replaceAll("").replace("&nbsp;", " ").replace("&amp;", "&").replace("\r", ""); boolean pusta = true;
		for (String l : o.split("\n")) {
			boolean nag = l.stripLeading().startsWith("#"); l = l.strip().replaceAll("^#+\\s*", "").replaceAll("^[*+-]\\s+", "- ").replaceAll("[*_`~]{1,3}", "").strip(); if (l.matches("[-=|: ]*")) { if (!pusta) linie.add(new String[]{"", ""}); pusta = true; continue; } pusta = false; if (nag && !linie.isEmpty()) linie.add(new String[]{"", ""}); String z = ""; for (String q : l.split(" ")) { String n = z.isEmpty() ? q : z + " " + q; if ((nag ? r.szerG(n) : r.szer(n)) > w && !z.isEmpty()) { linie.add(new String[]{z, nag ? "g" : ""}); z = q; } else z = n; } linie.add(new String[]{z, nag ? "g" : ""}); if (linie.size() > 400) break;
		}
	}
	private int wiersz(String n, String v, int x, int y, int w) { r.tekst(n, x, y, CICHY); return akapit(v, x, y + 14, w, 3, BIALY) + 6; }
	@Override void rysuj() {
		int bok = 250, x2 = tx + tw - bok, lw = tw - bok - 20, dol = ty + th - 40; Modrinth.rysujGrafike(r, p.ikona(), p.nazwa(), tx, ty, 72); r.tekst(t("Autor: ", "By ") + p.autor(), tx + 88, ty + 8, CICHY); akapit(p.opis(), tx + 88, ty + 26, lw - 92, 3, BIALY);
		r.ramka(x2, ty, bok, th - 50, 10, 0xFF141417, RAMKA); boolean mam = Modrinth.MAM.contains(p.id()); int y0 = ty + 18, wx = x2 + 16, ww = bok - 32;
		if (s != null) {
			if (s.wersja() == null) { y0 = akapit(t("Autor nie wydał tego na Minecraft ", "Not released for Minecraft ") + Nazwy.wersja(), wx, y0, ww, 3, 0xFFFF9C9C) + 6; } else y0 = wiersz(t("Pobierze się wersja", "Version to download"), s.wersja() + ", " + s.data() + ", " + (s.rozmiar() > 1_000_000 ? String.format("%.1f MB", s.rozmiar() / 1e6) : Math.max(1, s.rozmiar() / 1000) + " kB"), wx, y0, ww);
			y0 = wiersz(t("Działa na wersjach", "Works on versions"), zakresy(s.gry()), wx, y0, ww); y0 = wiersz(t("Pobrania i obserwujący", "Downloads and followers"), Profil.liczba(p.pobrania()) + ", " + Profil.liczba(s.obserwuje()), wx, y0, ww); if (s.zaleznosci() > 0) y0 = wiersz(t("Potrzebuje", "Needs"), s.zaleznosci() + t(" innych modów, pobiorą się same", " other mods, downloaded automatically"), wx, y0, ww);
			y0 = wiersz(t("Ostatnia zmiana", "Last update"), s.zmieniony(), wx, y0, ww); if (!s.licencja().isEmpty()) wiersz(t("Licencja", "License"), s.licencja(), wx, y0, ww);
		} else r.tekst(blad.isEmpty() ? t("Wczytuję", "Loading") : blad, wx, y0, CICHY);
		int gy = ty + 86, lh = ty + th - gy; if (s != null) { if (linie == null || szer != lw - 14) zloz(lw - 14); int zt = tw; tw = lw; int ly = lista(gy, lh); for (int i = 0; i < linie.size(); i++) { int y = ly + 8 + i * 14; if (y < gy - 14 || y > gy + lh + 14) continue; String[] l = linie.get(i); if (l[1].isEmpty()) r.tekst(l[0], tx, y, 0xFFC9C9CF); else r.gruby(l[0], tx, y, BIALY); } koniecListy(linie.size() * 14 + 20); tw = zt; }
		boolean praca = lista.praca(); if (praca) r.tekst(r.utnij(lista.stan(), ww, false), wx, dol - 26, BIALY); guzik(mam ? Ikony.CHECK : Ikony.DOWNLOAD_SIMPLE, mam ? t("Masz ten mod", "Installed") : praca ? t("Pobieram", "Downloading") : t("Pobierz na ", "Get for ") + Nazwy.wersja(), x2, dol, bok, 40, true, mam || praca || s == null || s.wersja() == null ? null : () -> lista.pobierz(List.of(p), this::dymek));
	}
}
