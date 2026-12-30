package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screens.Screen;

/** Wyszukiwarka modów i shaderów z Modrintha w grze: 30 na stronie, zaznaczasz kilka i pobierasz jednym przyciskiem. */
final class MenuMody extends Okno {
	private static final String[] KAT = {"", "optimization", "utility", "adventure", "decoration", "equipment", "technology", "worldgen"};
	private final String typ; private List<Modrinth.Projekt> l = List.of(); private int od, razem, kat, nr; private long czekaj; private String stan = ""; private boolean praca; private final Map<String, Modrinth.Projekt> wybrane = new LinkedHashMap<>();
	MenuMody(Screen wroc, String typ) { super(wroc, typ.equals("mod") ? t("Mody z Modrintha", "Modrinth mods") : t("Shadery z Modrintha", "Modrinth shaders"), typ.equals("mod") ? Ikony.PUZZLE_PIECE : Ikony.SPARKLE); this.typ = typ; Modrinth.odswiezMam(); szukaj(); }
	private void szukaj() {
		int n = ++nr, o = od; String q = szukaj; stan = t("Szukam", "Searching");
		Modrinth.PRACA.execute(() -> { try { Modrinth.Strona s = Modrinth.szukaj(q, typ, KAT[kat], o); wynik(n, s.lista(), s.razem(), s.lista().isEmpty() ? t("Nic nie znalazłem", "Nothing found") : ""); } catch (Exception e) { wynik(n, List.of(), 0, t("Modrinth nie odpowiada. Sprawdź internet.", "Modrinth is not responding.")); } });
	}
	private void wynik(int n, List<Modrinth.Projekt> x, int ile, String s) { net.minecraft.client.Minecraft.getInstance().execute(() -> { if (n != nr) return; l = x; razem = ile; stan = s; }); }
	@Override void pisano() { czekaj = Zegar.ms() + 350; }
	private void strona(int o) { od = o; cel = przewin = 0; l = List.of(); szukaj(); }
	private void pobierz() {
		if (praca || wybrane.isEmpty()) return; praca = true; var co = List.copyOf(wybrane.values()); var mc = minecraft;
		Modrinth.PRACA.execute(() -> { String w; try { w = Modrinth.pobierz(co, typ, s -> mc.execute(() -> stan = s)); } catch (Exception e) { w = e.getMessage() == null ? e.toString() : e.getMessage(); } String k = w; mc.execute(() -> { praca = false; stan = ""; wybrane.clear(); dymek(k); }); });
	}
	@Override void rysuj() {
		if (czekaj > 0 && Zegar.ms() > czekaj) { czekaj = 0; strona(0); }
		pole(t("Szukaj po nazwie", "Search by name"), x + w - 320, y + 15, 268); int gy = ty;
		if (typ.equals("mod")) { zakladki(new String[]{t("Wszystkie", "All"), "FPS", t("Przydatne", "Utility"), t("Przygoda", "Adventure"), t("Wygląd", "Decoration"), t("Sprzęt", "Equipment"), t("Technika", "Technology"), t("Świat", "World")}, kat, tx, gy, i -> { kat = i; strona(0); }); gy += 38; }
		int lh = ty + th - gy - 44, ly = lista(gy, lh), kw = (tw - 16) / 2, i = 0;
		for (Modrinth.Projekt p : l) {
			int px = tx + i % 2 * (kw + 8), py = ly + i / 2 * 62; if (FHClient.PROBA) GDZIE.put("#" + i, new int[]{px + kw / 2, py + 28}); i++; if (py > gy + lh || py + 56 < gy) continue; boolean mam = Modrinth.MAM.contains(p.id()), wy = wybrane.containsKey(p.id()), n = strefa(px, py, kw, 56, mam || praca ? null : () -> { if (wybrane.remove(p.id()) == null) wybrane.put(p.id(), p); });
			float m = ruch(p.id(), wy); r.ramka(px, py, kw, 56, 8, n && !mam ? NAD : KARTA, Rys.miks(n && !mam ? 0xFF9A9AA2 : RAMKA, BIALY, m)); r.prost(px + 9, py + 9, 38, 38, 10, Rys.miks(0xFF2E2E34, BIALY, m)); String lit = p.nazwa().isEmpty() ? "?" : p.nazwa().substring(0, 1).toUpperCase(); if (wy) r.ikona(Ikony.CHECK, px + 28, py + 28, CZARNY); else r.tytul(lit, px + 28 - r.f.width(Rys.t(lit, "tytul", r.p)) / 2, py + 28, 0xFFC9C9CF);
			String il = mam ? t("Masz", "Owned") : Profil.liczba(p.pobrania()); r.gruby(il, px + kw - 10 - r.szerG(il), py + 15, CICHY); r.gruby(r.utnij(p.nazwa(), kw - 76 - r.szerG(il), true), px + 56, py + 15, mam ? CICHY : BIALY);
			String o = p.opis(), o1 = r.utnij(o, kw - 68, false); int c = o1.endsWith("…") ? o1.lastIndexOf(' ') : -1; if (c > 0) { r.tekst(o1.substring(0, c), px + 56, py + 30, CICHY); r.tekst(r.utnij(o.substring(c + 1), kw - 68, false), px + 56, py + 42, CICHY); } else r.tekst(o1, px + 56, py + 30, CICHY);
		}
		int ile = (i + 1) / 2 * 62; if (razem > 30 && !l.isEmpty()) { if (od > 0) guzik(Ikony.CARET_LEFT, t("Poprzednie 30", "Previous 30"), tx, ly + ile + 4, 150, 32, false, () -> strona(Math.max(0, od - 30))); if (od + 30 < razem) guzik(Ikony.CARET_RIGHT, t("Następne 30", "Next 30"), tx + tw - 166, ly + ile + 4, 150, 32, true, () -> strona(od + 30)); String s = od / 30 + 1 + " / " + ((razem + 29) / 30); r.tekst(s, tx + (tw - r.szer(s)) / 2, ly + ile + 20, CICHY); ile += 44; }
		koniecListy(ile); if (l.isEmpty()) srodek(stan, gy + 40, CICHY);
		int by = ty + th - 34; r.tekst(praca ? r.utnij(stan, tw - 280, false) : wybrane.isEmpty() ? t("Kliknij mody, które chcesz dodać do tego profilu", "Click the mods you want in this profile") : t("Zaznaczone: ", "Selected: ") + wybrane.size(), tx, by + 17, wybrane.isEmpty() ? CICHY : BIALY);
		if (!wybrane.isEmpty() && !praca) guzik(Ikony.X, t("Odznacz", "Clear"), tx + tw - 262, by, 96, 34, false, wybrane::clear); guzik(Ikony.DOWNLOAD_SIMPLE, praca ? t("Pobieram", "Downloading") : t("Pobierz", "Download"), tx + tw - 158, by, 158, 34, true, wybrane.isEmpty() || praca ? null : this::pobierz);
	}
}
