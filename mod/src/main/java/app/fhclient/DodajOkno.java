package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;

/** Lista wszystkich elementów HUD-u z opisami: kliknięcie dodaje element na ekran albo go chowa. */
final class DodajOkno extends Okno {
	private static int dzial; private final Consumer<Modul> co;
	DodajOkno(Screen wroc, Consumer<Modul> co) { super(wroc, t("Dodaj element", "Add element"), Ikony.PLUS); this.co = co; maksW = 860; maksH = 500; pisze = true; }
	@Override void pisano() { cel = przewin = 0; }
	@Override void rysuj() {
		pole(t("Szukaj", "Search"), x + w - 270, y + 15, 218); String[] d = Moduly.dzialy(), z = new String[d.length + 1]; z[0] = d[0]; z[1] = "PvP"; System.arraycopy(d, 1, z, 2, d.length - 1); zakladki(z, dzial, tx, ty, i -> { dzial = i; cel = przewin = 0; });
		String q = szukaj.toLowerCase(Locale.ROOT); int gy = ty + 38, lh = th - 38, ly = lista(gy, lh), kw = (tw - 24) / 3, i = 0;
		for (Modul m : Moduly.WSZYSTKIE) {
			if (q.isEmpty() ? !(dzial == 0 || (dzial == 1 ? m.pvp : Moduly.wDziale(m, dzial - 1))) : !(m.nazwa() + " " + m.opis()).toLowerCase(Locale.ROOT).contains(q)) continue; int px = tx + i % 3 * (kw + 8), py = ly + i / 3 * 72; i++; if (py > gy + lh || py + 66 < gy) continue; boolean on = m.u().wl, n = strefa(px, py, kw, 66, () -> { if (on) m.u().wl = false; else { co.accept(m); onClose(); } }); if (FHClient.PROBA) GDZIE.put("+" + m.id, new int[]{px + kw / 2, py + 33});
			float f = ruch(m.id, n); r.ramka(px, py, kw, 66, 8, Rys.miks(KARTA, NAD, f), on ? BIALY : Rys.miks(RAMKA, 0xFF9A9AA2, f)); r.prost(px + 9, py + 9, 28, 28, 8, on ? BIALY : 0xFF2A2A30); r.ikona(on ? Ikony.CHECK : m.ikona, px + 23, py + 23, on ? CZARNY : BIALY); r.gruby(r.utnij(m.nazwa(), kw - 54, true), px + 45, py + 15, BIALY); akapit(m.opis(), px + 45, py + 30, kw - 54, 3, CICHY);
		}
		koniecListy((i + 2) / 3 * 72); if (i == 0) srodek(t("Nie ma takiego elementu", "No such element"), gy + 40, CICHY);
	}
	@Override public void onClose() { Ustawienia.zapisz(); super.onClose(); }
}
