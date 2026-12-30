package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.time.LocalDate;
import java.util.Locale;
import net.minecraft.client.gui.screens.Screen;

/** Karta gracza: skin, czas w kliencie i statystyki Minecrafta ze wszystkich światów. */
final class Profil extends Okno {
	Profil(Screen wroc) { super(wroc, t("Twój profil", "Your profile"), Ikony.PERSON); maksW = 800; maksH = 430; }
	@Override protected void init() { Czas.policz(minecraft); }

	/** Postać z przodu złożona ze skina. s: ile jednostek ma jeden piksel skina. */
	static void postac(Rys r, net.minecraft.client.Minecraft mc, int x, int y, int s) {
		postac(r, Glowa.tekstura(mc), Glowa.smukly(mc), x, y, s);
	}
	static void postac(Rys r, Obraz o, boolean smukly, int x, int y, int s) {
		int rk = smukly ? 3 : 4; int[][] c = {{4, 0, 8, 8, 8, 8, 40, 8}, {4, 8, 8, 12, 20, 20, 20, 36}, {4 - rk, 8, rk, 12, 44, 20, 44, 36}, {12, 8, rk, 12, 36, 52, 52, 52}, {4, 20, 4, 12, 4, 20, 4, 36}, {8, 20, 4, 12, 20, 52, 4, 52}};
		for (int[] k : c) for (int i = 4; i < 8; i += 2) o.rysuj(r.g, x + k[0] * s, y + k[1] * s, k[i] * s, k[i + 1] * s, k[2] * s, k[3] * s, 64 * s, 64 * s, -1);
	}
	private void kafel(String ikona, String wartosc, String nazwa, int x, int y, int w) { r.ramka(x, y, w, 56, 8, KARTA, RAMKA); r.prost(x + 10, y + 11, 34, 34, 9, 0xFF2A2A30); r.ikona(ikona, x + 27, y + 28, BIALY); r.gruby(r.utnij(wartosc, w - 62, true), x + 54, y + 21, BIALY); r.tekst(r.utnij(nazwa, w - 62, false), x + 54, y + 37, CICHY); }
	static String liczba(long n) { return n < 10000 ? "" + n : n < 1_000_000 ? String.format(Locale.ROOT, "%.1f tys.", n / 1000.0) : String.format(Locale.ROOT, "%.1f mln", n / 1e6); }

	@Override void rysuj() {
		int lw = 190; r.ramka(tx, ty, lw, th, 12, 0xFF141417, RAMKA); for (int i = 0; i < 5; i++) r.g.fill(tx + 20 + i * 12, ty + th - 66 - i * 5, tx + lw - 20 - i * 12, ty + th - 61 - i * 5, 0x0AFFFFFF);
		r.prost(tx + 34, ty + th - 62, lw - 68, 6, 3, 0xFF2E2E34); int s = Math.max(4, (th - 100) / 32); postac(r, minecraft, tx + lw / 2 - 8 * s, ty + th - 62 - 32 * s, s); String n = r.utnij(minecraft.getUser().getName(), lw - 20, true); r.gruby(n, tx + (lw - r.szerG(n)) / 2, ty + th - 38, BIALY); String q = "FH Client " + FHClient.wersja(); r.tekst(q, tx + (lw - r.szer(q)) / 2, ty + th - 21, CICHY);
		guzik(Ikony.T_SHIRT, t("Zmień skin", "Change skin"), tx + 12, ty + 8, lw - 24, 26, false, () -> minecraft.setScreen(new SkinOkno(this)));
		int x0 = tx + lw + 14, w0 = tw - lw - 14, k3 = (w0 - 16) / 3, y0 = ty; r.gruby(t("Czas w FH Client", "Time in FH Client"), x0, y0 + 6, BIALY); y0 += 20;
		kafel(Ikony.CLOCK, Czas.opis(Czas.razem()), t("Razem", "Total"), x0, y0, k3); kafel(Ikony.SUN, Czas.opis(Czas.dzis()), t("Dzisiaj", "Today"), x0 + k3 + 8, y0, k3); kafel(Ikony.ROCKET_LAUNCH, "" + Czas.d.starty, t("Uruchomienia", "Launches"), x0 + 2 * (k3 + 8), y0, k3); y0 += 66;
		// Ostatnie dwa tygodnie, dzień po dniu.
		r.ramka(x0, y0, w0, 74, 8, KARTA, RAMKA); long maks = 1; LocalDate d = LocalDate.now(); for (int i = 0; i < 14; i++) maks = Math.max(maks, Czas.d.dni.getOrDefault(d.minusDays(i).toString(), 0L)); int kw = (w0 - 20) / 14;
		for (int i = 0; i < 14; i++) { LocalDate e = d.minusDays(13 - i); long v = Czas.d.dni.getOrDefault(e.toString(), 0L); int hh = (int) Math.max(2, 42 * v / maks), kx = x0 + 10 + i * kw; boolean nad = strefa(kx, y0, kw, 74, null); r.prost(kx + 3, y0 + 52 - hh, kw - 6, hh, 3, i == 13 ? BIALY : nad ? 0xFFB9B9C2 : 0xFF55555E); String z = nad ? Czas.opis(v) : "" + e.getDayOfMonth(); r.tekst(z, kx + (kw - r.szer(z)) / 2, y0 + 63, nad ? BIALY : CICHY); } y0 += 88;
		r.gruby(t("Minecraft, wszystkie światy", "Minecraft, all worlds"), x0, y0 + 4, BIALY); y0 += 18; Czas.Suma m = Czas.suma; if (m == null) { r.tekst(t("Liczę", "Counting"), x0, y0 + 14, CICHY); return; }
		Object[][] l = {{Ikony.TIMER, Czas.opis(m.czas * 50), t("W światach", "In worlds")}, {Ikony.SWORD, liczba(m.moby), t("Pokonane moby", "Mobs killed")}, {Ikony.CUBE, liczba(m.bloki), t("Wykopane bloki", "Blocks mined")}, {Ikony.MAP_PIN, String.format(Locale.ROOT, "%.1f km", m.droga / 100000.0), t("Przebyta droga", "Distance")}, {Ikony.WARNING, liczba(m.smierci), t("Śmierci", "Deaths")}, {Ikony.GLOBE, "" + m.swiaty, t("Światy", "Worlds")}};
		for (int i = 0; i < 6; i++) kafel((String) l[i][0], (String) l[i][1], (String) l[i][2], x0 + i % 3 * (k3 + 8), y0 + i / 3 * 64, k3);
	}
}
