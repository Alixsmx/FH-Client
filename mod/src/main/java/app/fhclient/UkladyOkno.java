package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;

/** Układy HUD-u: gotowe, zapisane przez gracza, motywy i kod do wysłania. */
final class UkladyOkno extends Okno {
	private static int karta; private String nazwa = ""; private final Runnable przed;
	UkladyOkno(Screen wroc, Runnable przed) { super(wroc, t("Układy i motywy", "Layouts and themes"), Ikony.LAYOUT); this.przed = przed; maksW = 780; maksH = 460; }
	UkladyOkno karta(int k) { karta = k; return this; }

	@Override void rysuj() {
		zakladki(new String[]{t("Gotowe układy", "Ready layouts"), t("Motywy", "Themes"), t("Moje układy", "My layouts")}, karta, tx, ty, i -> { karta = i; cel = przewin = 0; }); int y0 = ty + 40; if (karta == 0) gotowe(y0); else if (karta == 1) motywy(y0); else moje(y0);
	}
	private void gotowe(int y0) {
		String[] n = Uklady.nazwy(), o = Uklady.opisy(); int kw = (tw - 24) / 3, kh = 158;
		for (int i = 0; i < n.length; i++) {
			int k = i, px = tx + i % 3 * (kw + 12), py = y0 + i / 3 * (kh + 12); boolean nad = strefa(px, py, kw, kh, () -> { przed.run(); Uklady.gotowy(k); dymek(t("Układ gotowy: ", "Layout set: ") + n[k]); }); if (FHClient.PROBA) GDZIE.put(n[i], new int[]{px + kw / 2, py + kh / 2}); float m = ruch("g" + i, nad); r.ramka(px, py, kw, kh, 10, KARTA, Rys.miks(RAMKA, BIALY, m)); int ex = px + 10, ey = py + 10, ew = kw - 20, eh = 92; r.g.fillGradient(ex, ey, ex + ew, ey + eh, 0xFF26303A, 0xFF1B2A1E);
			for (Object[] e : Uklady.GOTOWE[i]) { boolean d = List.of("klawisze", "zbroja", "mapa", "efekty", "cenne", "myszka").contains(e[0]); int w = e[0].equals("kompas") ? 60 : d ? 20 : 26, h = d ? 26 : 6; r.g.fill(ex + 3 + Math.round((ew - 6 - w) * (float) e[1]), ey + 3 + Math.round((eh - 6 - h) * (float) e[2]), ex + 3 + Math.round((ew - 6 - w) * (float) e[1]) + w, ey + 3 + Math.round((eh - 6 - h) * (float) e[2]) + h, 0xE6FFFFFF); }
			r.gruby(n[i], px + 12, py + 119, BIALY); akapit(o[i], px + 12, py + 135, kw - 24, 2, CICHY);
		}
	}
	private void motywy(int y0) {
		String[] n = Uklady.motywy(); int kw = (tw - 36) / 4, kh = 76; for (int i = 0; i < n.length; i++) {
			int[] m = Uklady.MOTYWY[i]; int k = i, px = tx + i % 4 * (kw + 12), py = y0 + i / 4 * (kh + 12); boolean nad = strefa(px, py, kw, kh, () -> { przed.run(); Uklady.motyw(Uklady.MOTYWY[k]); dymek(t("Motyw: ", "Theme: ") + n[k]); }); if (FHClient.PROBA) GDZIE.put(n[i], new int[]{px + kw / 2, py + kh / 2}); float q = ruch("m" + i, nad); r.ramka(px, py, kw, kh, 10, 0xFF55705C, Rys.miks(RAMKA, BIALY, q)); probka(m, px + 14, py + 14); r.gruby(n[i], px + 14, py + kh - 16, BIALY);
		}
		int y = y0 + 3 * (kh + 12); guzik(Ikony.DICE_FIVE, t("Losuj wygląd", "Random style"), tx, y, 180, 36, true, () -> { przed.run(); Uklady.losuj(); }); r.tekst(t("Motyw zmienia kolory i ramki wszystkich elementów, a ich miejsca zostają", "A theme changes colors and frames, positions stay"), tx + 196, y + 18, CICHY);
	}
	private void probka(int[] m, int x, int y) { Plotno p = new Plotno(); p.miejsce(x, y, 1); int a = m[3] * 255 / 100 << 24 | Ustawienia.kolorTla(m[2]); p.fill(1, 1, 71, 21, a); if (m[4] >= 0) Modul.rama(p, 0, 0, 72, 22, Ustawienia.kolor(m[1]), m[4]); for (int i = 0; i < p.ile; i++) r.g.fill((int) p.xy[i * 4], (int) p.xy[i * 4 + 1], (int) p.xy[i * 4 + 2], (int) p.xy[i * 4 + 3], p.kolory[i]); r.gruby("240 FPS", x + 10, y + 12, m[5] == 1 ? Ustawienia.tecza() : Ustawienia.kolor(m[0])); }

	private void moje(int y0) {
		var u = Ustawienia.u; tekst("nazwa", t("Zapisz obecny HUD pod nazwą", "Save the current HUD as"), nazwa, 20, tx, y0, 260, s -> nazwa = s); guzik(Ikony.FLOPPY_DISK, t("Zapisz", "Save"), tx + 268, y0 + 14, 110, 30, true, nazwa.isBlank() ? null : () -> { if (u.uklady.size() >= 12 && !u.uklady.containsKey(nazwa.trim())) { dymek(t("Masz już 12 układów. Usuń któryś.", "You already have 12 layouts. Delete one.")); return; } u.uklady.put(nazwa.trim(), Uklady.kod()); Ustawienia.zapisz(); dymek(t("Zapisany: ", "Saved: ") + nazwa.trim()); nazwa = ""; });
		guzik(Ikony.COPY, t("Kopiuj kod HUD-u", "Copy HUD code"), tx + tw - 330, y0 + 14, 160, 30, false, () -> { minecraft.keyboardHandler.setClipboard(Uklady.kod()); dymek(t("Kod skopiowany. Wyślij go koledze, a on kliknie Wklej kod.", "Code copied. Send it to a friend who clicks Paste code.")); }); guzik(Ikony.DOWNLOAD_SIMPLE, t("Wklej kod", "Paste code"), tx + tw - 160, y0 + 14, 160, 30, false, () -> { przed.run(); dymek(Uklady.wczytaj(minecraft.keyboardHandler.getClipboard()) ? t("HUD z kodu wczytany", "HUD loaded from the code") : t("W schowku nie ma kodu HUD-u z FH Client", "There is no FH Client HUD code in the clipboard")); });
		int gy = y0 + 58, lh = ty + th - gy, ly = lista(gy, lh), i = 0; String s = Uklady.adres(minecraft);
		for (String n : new ArrayList<>(u.uklady.keySet())) {
			int py = ly + i++ * 50; r.ramka(tx, py, tw - 8, 44, 8, KARTA, RAMKA); r.ikona(Ikony.LAYOUT, tx + 21, py + 22, BIALY); String srv = String.join(", ", u.ukladSerwera.entrySet().stream().filter(e -> e.getValue().equals(n)).map(java.util.Map.Entry::getKey).toList()); r.gruby(r.utnij(n, 200, true), tx + 40, py + (srv.isEmpty() ? 22 : 16), BIALY); if (!srv.isEmpty()) r.tekst(r.utnij(t("Włącza się na: ", "Used on: ") + srv, tw - 440, false), tx + 40, py + 30, CICHY);
			int gx = tx + tw - 18; ikonka(Ikony.TRASH, t("Usuń", "Delete"), gx - 32, py + 6, 32, false, () -> { u.uklady.remove(n); u.ukladSerwera.values().removeIf(n::equals); }); if (!s.isEmpty()) { boolean tu = n.equals(u.ukladSerwera.get(s)); ikonka(Ikony.HARD_DRIVES, tu ? t("Nie używaj na tym serwerze", "Stop using on this server") : t("Używaj zawsze na ", "Always use on ") + s, gx - 70, py + 6, 32, tu, () -> { if (tu) u.ukladSerwera.remove(s); else u.ukladSerwera.put(s, n); }); }
			guzik(null, t("Wczytaj", "Load"), gx - 172, py + 6, 94, 32, true, () -> { przed.run(); dymek(Uklady.wczytaj(u.uklady.get(n)) ? t("Układ wczytany: ", "Layout loaded: ") + n : t("Ten układ jest uszkodzony", "This layout is damaged")); });
		}
		koniecListy(i * 50); if (i == 0) { srodek(t("Zapisz tu swoje układy, na przykład osobny do PvP i do budowania", "Save your layouts here, for example one for PvP and one for building"), gy + 40, CICHY); srodek(t("Na serwerze możesz ustawić, żeby wybrany układ włączał się tam sam", "On a server you can make a layout turn on by itself"), gy + 58, CICHY); }
	}
	@Override public void onClose() { Ustawienia.zapisz(); super.onClose(); }
}
