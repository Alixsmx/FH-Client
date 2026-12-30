package app.fhclient;

import static app.fhclient.Ustawienia.t;

import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** Tworzenie i zmiana punktu: nazwa, opis, kolor i to, czy świeci promieniem do nieba. */
final class PunktOkno extends Okno {
	private final Punkty.Punkt p; private final boolean nowy; private int pole;
	PunktOkno(Screen wroc, Punkty.Punkt p, boolean nowy) { super(wroc, nowy ? t("Nowy punkt", "New point") : t("Zmień punkt", "Edit point"), Ikony.MAP_PIN); this.p = p; this.nowy = nowy; maksW = 420; maksH = 372; }
	private void tekst(int nr, String podpis, String s, int y) { boolean n = strefa(tx, y + 14, tw, 30, () -> pole = nr), w = pole == nr; r.gruby(podpis, tx, y + 5, CICHY); r.ramka(tx, y + 14, tw, 30, 8, 0xFF0A0A0C, w || n ? BIALY : 0xFF4A4A52); r.tekst(r.utnij(s, tw - 26, false) + (w && Zegar.ms() / 500 % 2 == 0 ? "|" : ""), tx + 12, y + 29, BIALY); }
	@Override void rysuj() {
		tekst(0, t("Nazwa", "Name"), p.nazwa, ty); tekst(1, t("Opis (możesz pominąć)", "Description (optional)"), p.opis, ty + 54); int y = ty + 112; przelacznik(t("Promień do nieba", "Beam to the sky"), t("Wyłączony: tylko mały znacznik", "Off: just a small marker"), tx, y, tw, p.promien, () -> p.promien = !p.promien); y += 52;
		r.gruby(t("Kolor", "Color"), tx, y + 14, CICHY); for (int i = 0; i < Ustawienia.KOLORY.length; i++) { int k = i, cx = tx + 74 + i * 38; strefa(cx - 16, y - 2, 32, 32, () -> p.kolor = k); if (p.kolor == i) { r.kolo(cx, y + 14, 13, BIALY); r.kolo(cx, y + 14, 11, 0xFF0C0C0E); } r.kolo(cx, y + 14, 9, Ustawienia.kolor(i)); } y += 42;
		r.tekst(p.x + "  " + p.y + "  " + p.z, tx, y, CICHY); guzik(Ikony.CHECK, nowy ? t("Dodaj punkt", "Add point") : t("Zapisz", "Save"), tx + tw - 170, ty + th - 38, 170, 38, true, this::gotowe); guzik(null, t("Anuluj", "Cancel"), tx + tw - 280, ty + th - 38, 100, 38, false, this::onClose);
	}
	private void gotowe() { if (nowy && Punkty.l.size() < Punkty.MAKS) Punkty.l.add(p); Punkty.zapisz(); onClose(); }
	@Override boolean znak(int c) { if (c < 32) return false; if (pole == 0 && p.nazwa.length() < 24) p.nazwa += Character.toString(c); else if (pole == 1 && p.opis.length() < 80) p.opis += Character.toString(c); return true; }
	@Override boolean klawisz(int k) { if (k == GLFW.GLFW_KEY_BACKSPACE) { if (pole == 0 && !p.nazwa.isEmpty()) p.nazwa = p.nazwa.substring(0, p.nazwa.length() - 1); else if (pole == 1 && !p.opis.isEmpty()) p.opis = p.opis.substring(0, p.opis.length() - 1); return true; } if (k == GLFW.GLFW_KEY_TAB) { pole ^= 1; return true; } if (k == GLFW.GLFW_KEY_ENTER) { gotowe(); return true; } return false; }
}
