package app.fhclient;

import static app.fhclient.Ustawienia.t;

import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** Tworzenie i zmiana punktu: nazwa, opis, kolor i to, czy świeci promieniem do nieba. */
final class PunktOkno extends Okno {
	private final Punkty.Punkt p; private final boolean nowy; private String[] xyz;
	PunktOkno(Screen wroc, Punkty.Punkt p, boolean nowy) { super(wroc, nowy ? t("Nowy punkt", "New point") : t("Zmień punkt", "Edit point"), Ikony.MAP_PIN); this.p = p; this.nowy = nowy; maksW = 700; maksH = 452; xyz = new String[]{"" + p.x, "" + p.y, "" + p.z}; }
	private static int liczba(String s, int d) { try { return Math.max(-30_000_000, Math.min(30_000_000, Integer.parseInt(s.trim()))); } catch (NumberFormatException e) { return d; } }
	private void zXyz() { p.x = liczba(xyz[0], p.x); p.y = liczba(xyz[1], p.y); p.z = liczba(xyz[2], p.z); }

	@Override void rysuj() {
		int lw = (tw - 20) / 2, x2 = tx + lw + 20, y = ty, dol = ty + th - 38; tekst("nazwa", t("Nazwa", "Name"), p.nazwa, 24, tx, y, lw, s -> p.nazwa = s); tekst("opis", t("Opis (możesz pominąć)", "Description (optional)"), p.opis, 80, tx, y + 52, lw, s -> p.opis = s); y += 104;
		int k3 = (lw - 16) / 3; for (int i = 0; i < 3; i++) { int n = i; tekst("w" + i, "XYZ".substring(i, i + 1), xyz[i], 9, tx + i * (k3 + 8), y, k3, s -> { xyz[n] = s.replaceAll("[^-0-9]", ""); zXyz(); }); } y += 52;
		guzik(Ikony.CROSSHAIR, t("Weź moje miejsce", "Use my position"), tx, y, lw, 32, false, minecraft.player == null ? null : () -> { p.x = minecraft.player.getBlockX(); p.y = minecraft.player.getBlockY(); p.z = minecraft.player.getBlockZ(); p.wymiar = Mapa.wymiar; xyz = new String[]{"" + p.x, "" + p.y, "" + p.z}; }); y += 44;
		suwak(t("Wielkość znaczka", "Marker size"), p.wielkosc + "%", (p.wielkosc - 50) / 250.0, tx, y, lw, v -> p.wielkosc = 50 + (int) Math.round(v * 25) * 10); y += 50; r.gruby(t("Kolor", "Color"), tx, y + 6, CICHY); paleta(p.kolor, tx + 40, y + 6, k -> p.kolor = k);
		// Prawa strona: podgląd, znaczki i to, gdzie punkt widać.
		int ry = ty; r.gruby(t("Znaczek", "Marker"), x2, ry + 5, CICHY); int kol = 9, d = (lw - (kol - 1) * 4) / kol; for (int i = 0; i < Punkty.IKONY.length; i++) { int n = i, px = x2 + i % kol * (d + 4), py = ry + 14 + i / kol * (d + 4); boolean w = p.obraz.isEmpty() && p.ikona == i, nad = strefa(px, py, d, d, () -> { p.ikona = n; p.obraz = ""; }); r.ramka(px, py, d, d, 7, w ? 0xFF3A3A42 : nad ? NAD : KARTA, w ? BIALY : RAMKA); Punkty.Punkt z = new Punkty.Punkt(); z.ikona = i; z.kolor = p.kolor; Punkty.znak(r, z, px + d / 2, py + d / 2 + (i == 0 ? 6 : 8), 1); } ry += 14 + 2 * (d + 4) + 4;
		guzik(Ikony.IMAGE, p.obraz.isEmpty() ? t("Własny znaczek z pliku", "Custom marker from file") : t("Zmień własny znaczek", "Change custom marker"), x2, ry, lw, 32, !p.obraz.isEmpty(), () -> Pliki.wybierz("Znaczek na mape", "Obrazki", false, l -> { try { p.obraz = Pliki.przyjmij(l.get(0), 32); } catch (Exception e) { dymek(t("Nie da się wczytać tego obrazka: ", "Cannot read this picture: ") + e.getMessage()); } }, "*.png", "*.jpg", "*.webp", "*.gif")); ry += 42;
		przelacznik(t("Pokazuj na ekranie", "Show on screen"), t("Wyłączone: punkt jest tylko na mapie", "Off: the point is only on the map"), x2, ry, lw, p.ekran, () -> p.ekran = !p.ekran); ry += 46;
		int p2 = (lw - 8) / 2; przelacznik(t("Odległość", "Distance"), null, x2, ry, p2, p.metry, p.ekran ? () -> p.metry = !p.metry : null); przelacznik(t("Nazwa zawsze", "Always name"), null, x2 + p2 + 8, ry, p2, p.podpis, p.ekran ? () -> p.podpis = !p.podpis : null); ry += 46; przelacznik(t("Promień do nieba", "Beam to the sky"), null, x2, ry, p2, p.promien, p.ekran ? () -> p.promien = !p.promien : null); r.ramka(x2 + p2 + 8, ry, p2, 40, 8, 0xFF3C5A34, RAMKA); Punkty.znak(r, p, x2 + p2 + 8 + p2 / 2, ry + 30, .9f);
		guzik(Ikony.CHECK, nowy ? t("Dodaj punkt", "Add point") : t("Zapisz", "Save"), tx + tw - 170, dol, 170, 38, true, this::gotowe); guzik(null, t("Anuluj", "Cancel"), tx + tw - 280, dol, 100, 38, false, () -> { Punkty.wczytajPonownie(); onClose(); }); if (!nowy) guzik(Ikony.TRASH, t("Usuń punkt", "Delete point"), tx, dol, 140, 38, false, () -> { Punkty.l.remove(p); Punkty.zapisz(); onClose(); });
	}
	private void gotowe() { zXyz(); if (nowy && Punkty.l.size() < Punkty.MAKS) Punkty.l.add(p); Punkty.zapisz(); onClose(); }
	@Override boolean klawisz(int k) { if (super.klawisz(k)) return true; if (k == GLFW.GLFW_KEY_ENTER) { gotowe(); return true; } return false; }
}
