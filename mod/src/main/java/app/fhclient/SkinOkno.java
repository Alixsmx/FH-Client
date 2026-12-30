package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** Szybka zmiana skina w grze: szafa, wyszukiwarka, wklejanie i pliki. */
final class SkinOkno extends Okno {
	private static int tryb; private static String ostatnie = ""; private Skiny.Skin wybrany; private Skiny.Szukanie sz; private long czekaj; private boolean praca;
	SkinOkno(Screen wroc) { super(wroc, t("Skiny", "Skins"), Ikony.T_SHIRT); maksW = 880; maksH = 500; Skiny.wczytajSzafe(); szukaj = ostatnie; if (Skiny.szafa().isEmpty()) tryb = 1; if (tryb == 1) nowe(); }
	private void nowe() { if (sz != null) sz.l.forEach(Skiny::zwolnij); sz = new Skiny.Szukanie(ostatnie = szukaj); sz.dalej(); cel = przewin = 0; if (wybrany != null && wybrany.hash != null) wybrany = null; }
	void szukajTego(String s) { tryb = 1; szukaj = s; nowe(); }
	int ile() { return sz == null ? 0 : sz.l.size(); }
	void wez(int i) { if (sz != null && i < sz.l.size()) wybrany = sz.l.get(i); }
	@Override void pisano() { czekaj = Zegar.ms() + 450; }
	@Override public void removed() { if (sz != null) { sz.l.forEach(Skiny::zwolnij); } super.removed(); }
	private void przyjmij(Skiny.Skin s, String blad) { praca = false; if (s == null) { dymek(blad); return; } try { wybrany = Skiny.dodaj(s); tryb = 0; cel = przewin = 0; dymek(t("Skin jest w szafie. Kliknij Załóż, żeby go nosić.", "Skin saved. Click Wear to use it.")); } catch (Exception e) { FHClient.LOG.warn("Nie dodano skina", e); dymek(t("Nie udało się zapisać skina", "Could not save the skin")); } }
	private void wklej() { if (praca) return; praca = true; Skiny.wklej(minecraft, this::przyjmij); }
	private void zPliku() { Pliki.wybierz(t("Wybierz skin", "Choose a skin"), "PNG", false, l -> onFilesDrop(l), "*.png"); }
	@Override public void onFilesDrop(List<Path> l) { if (!l.isEmpty() && !praca) { praca = true; Skiny.zPliku(minecraft, l.get(0), this::przyjmij); } }
	void doSzafy() { if (wybrany != null && wybrany.dane != null) try { wybrany = Skiny.dodaj(wybrany); dymek(t("Skin jest w szafie", "Skin saved")); } catch (Exception e) { FHClient.LOG.warn("Nie dodano skina", e); } }
	private void zaloz() { if (wybrany == null || praca) return; praca = true; Skiny.Skin s = wybrany; Skiny.zaloz(minecraft, s, (ok, t) -> { praca = false; dymek(t); }); }
	@Override boolean klawisz(int kod) { if (kod == GLFW.GLFW_KEY_V && Rys.ctrl(minecraft)) { if (!pisze) wklej(); else { szukaj = (szukaj + minecraft.keyboardHandler.getClipboard().replaceAll("[\\p{Cntrl}]", " ")); szukaj = szukaj.substring(0, Math.min(40, szukaj.length())); pisano(); } return true; } return super.klawisz(kod); }

	@Override void rysuj() {
		if (czekaj > 0 && Zegar.ms() > czekaj) { czekaj = 0; if (!szukaj.isBlank()) nowe(); }
		// Z lewej postać w wybranym skinie i to, co można z nim zrobić.
		int lw = 200, dol = ty + th; boolean jest = wybrany != null && Skiny.gotowy(wybrany), wSzafie = wybrany != null && wybrany.hash == null; r.ramka(tx, ty, lw, th, 12, 0xFF141417, RAMKA); int s = Math.max(4, (th - 150) / 32), py = ty + th - 112 - 32 * s; r.prost(tx + 40, ty + th - 112, lw - 80, 5, 2, 0xFF2E2E34);
		if (jest) Profil.postac(r, wybrany.o.o, wybrany.smukly, tx + lw / 2 - 8 * s, py, s); else if (wybrany == null) Profil.postac(r, minecraft, tx + lw / 2 - 8 * s, py, s);
		String n = r.utnij(wybrany == null ? t("Twój obecny skin", "Your current skin") : wybrany.nazwa, lw - 24, true); r.gruby(n, tx + (lw - r.szerG(n)) / 2, dol - 94, BIALY); int by = dol - 80;
		if (wybrany != null) { guzik(null, wybrany.smukly ? t("Cienkie ręce", "Slim arms") : t("Zwykłe ręce", "Classic arms"), tx + 12, by, lw - 24 - 34, 28, false, jest ? () -> { wybrany.smukly = !wybrany.smukly; if (wSzafie) Skiny.zapiszZmiany(); } : null); if (wSzafie) ikonka(Ikony.TRASH, t("Usuń z szafy", "Remove"), tx + lw - 40, by, 28, false, () -> { Skiny.usun(wybrany); wybrany = null; }); else ikonka(Ikony.PLUS, t("Dodaj do szafy", "Save to wardrobe"), tx + lw - 40, by, 28, false, jest ? this::doSzafy : null); }
		guzik(Ikony.CHECK, praca ? t("Chwila", "Wait") : t("Załóż", "Wear"), tx + 12, dol - 44, lw - 24, 32, true, jest && !praca ? this::zaloz : null);

		int x0 = tx, w0 = tw; tx += lw + 14; tw -= lw + 14; zakladki(new String[]{t("Twoja szafa", "Wardrobe"), t("Szukaj", "Search")}, tryb, tx, ty, i -> { tryb = i; cel = przewin = 0; if (i == 1 && sz == null) nowe(); }); guzik(Ikony.UPLOAD_SIMPLE, t("Plik PNG", "PNG file"), tx + tw - 116, ty, 116, 28, false, this::zPliku); guzik(Ikony.COPY, t("Wklej skin", "Paste skin"), tx + tw - 248, ty, 124, 28, false, praca ? null : this::wklej);
		int gy = ty + 38; if (tryb == 1) {
			pole(t("Po angielsku, np. dark, knight, cat", "e.g. dark, knight, cat"), tx, gy, tw); String[][] k = {{t("Ciemne", "Dark"), "dark"}, {t("Rycerze", "Knights"), "knight"}, {t("Bluzy", "Hoodies"), "hoodie"}, {t("Demony", "Demons"), "demon"}, {t("Koty", "Cats"), "cat"}, {"Anime", "anime"}, {t("Roboty", "Robots"), "robot"}, {t("Duchy", "Ghosts"), "ghost"}}; int kx = tx; gy += 36;
			for (String[] q : k) { int sw = r.szerG(q[0]) + 18; if (kx + sw > tx + tw) break; boolean on = sz != null && sz.co.equalsIgnoreCase(q[1]), nad = strefa(kx, gy, sw, 24, () -> szukajTego(q[1])); r.prost(kx, gy, sw, 24, 7, on ? BIALY : nad ? NAD : KARTA); r.gruby(q[0], kx + 9, gy + 12, on ? CZARNY : nad ? BIALY : CICHY); kx += sw + 6; } gy += 32;
		}
		List<Skiny.Skin> l = tryb == 0 ? Skiny.szafa() : sz.l; int lh = dol - gy, kol = Math.max(3, (tw - 8) / 92), kw = (tw - 8) / kol, kh = 122;
		if (l.isEmpty()) { srodek(tryb == 0 ? t("Szafa jest pusta. Wyszukaj skin albo wklej własny: obrazek, plik, link lub nick (Ctrl+V).", "Empty. Search, or paste your own: image, file, link or name (Ctrl+V).") : sz.trwa ? t("Szukam skinów", "Searching") : sz.blad.isEmpty() ? t("Nic nie znalazłem. Spróbuj krótszego słowa po angielsku.", "Nothing found. Try a shorter word.") : sz.blad, gy + 60, CICHY); if (tryb == 1 && !sz.blad.isEmpty()) guzik(Ikony.ARROWS_CLOCKWISE, t("Spróbuj ponownie", "Try again"), tx + tw / 2 - 90, gy + 80, 180, 32, false, sz::dalej); tx = x0; tw = w0; return; }
		int ly = lista(gy, lh), i = 0; for (Skiny.Skin k : List.copyOf(l)) {
			if (k.stan == 3) continue; int kx = tx + i % kol * kw, ky = ly + i / kol * kh; i++; if (ky + kh < gy || ky > gy + lh) continue; boolean nad = strefa(kx, ky, kw - 8, kh - 8, () -> wybrany = k), on = k == wybrany; r.ramka(kx, ky, kw - 8, kh - 8, 8, nad ? NAD : KARTA, on ? BIALY : RAMKA); int sx = kx + (kw - 8) / 2;
			if (Skiny.gotowy(k)) Profil.postac(r, k.o.o, k.smukly, sx - 16, ky + 8, 2 + (kh > 130 ? 1 : 0)); else r.prost(sx - 8, ky + 14, 16, 52, 3, 0xFF26262B); String z = r.utnij(k.nazwa, kw - 20, false); r.tekst(z, sx - r.szer(z) / 2, ky + kh - 24, on ? BIALY : CICHY);
		}
		int wys0 = (i + kol - 1) / kol * kh; koniecListy(wys0); if (tryb == 1 && !sz.trwa && !sz.koniec && sz.blad.isEmpty() && przewin + lh > wys0 - kh * 2) sz.dalej(); tx = x0; tw = w0;
	}
}
