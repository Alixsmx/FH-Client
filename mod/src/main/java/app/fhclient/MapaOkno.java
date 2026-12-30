package app.fhclient;

import static app.fhclient.Ustawienia.t;

import net.minecraft.client.gui.screens.Screen;

/** Mapa świata pod klawiszem N: przeciąganie, przybliżanie i punkty gracza. */
final class MapaOkno extends Okno {
	private double sx, sz; private int zoom = 2; private double chwX, chwY; private boolean ciagnie; private Punkty.Punkt wybrany;
	MapaOkno(Screen wroc) { super(wroc, t("Mapa", "Map"), Ikony.MAP_TRIFOLD); maksW = 1100; maksH = 640; }
	@Override protected void init() { if (minecraft.player != null && sx == 0 && sz == 0) { sx = minecraft.player.getX(); sz = minecraft.player.getZ(); } }
	private int mw() { return tw - 214; }
	private boolean nadMapa() { return a >= tx && b >= ty && a < tx + mw() && b < ty + th; }

	@Override void rysuj() {
		var pl = minecraft.player; if (pl == null) { onClose(); return; } int mw = mw(), mx = tx + mw / 2, my = ty + th / 2;
		r.ramka(tx, ty, mw, th, 8, 0xFF08080A, RAMKA); r.wytnij(tx + 2, ty + 2, mw - 4, th - 4); int kr = 32 * zoom; if (kr >= 24) { for (int i = (int) Math.floorMod((long) Math.floor(-(sx - mw / 2.0 / zoom) * zoom), (long) kr); i < mw; i += kr) r.g.fill(tx + i, ty, tx + i + 1, ty + th, 0x0CFFFFFF); for (int i = (int) Math.floorMod((long) Math.floor(-(sz - th / 2.0 / zoom) * zoom), (long) kr); i < th; i += kr) r.g.fill(tx, ty + i, tx + mw, ty + i + 1, 0x0CFFFFFF); }
		if (Mapa.dziala(minecraft)) Mapa.rysuj(r, tx, ty, mw, th, sx, sz, zoom); else srodekMapy(t("Pod sufitem Netheru mapa pokazuje tylko Twoje punkty", "Under the Nether roof the map only shows your points"), mx, ty + 26);
		for (Punkty.Punkt p : Punkty.tutaj()) { int x = mx + (int) Math.round((p.x + .5 - sx) * zoom), y = my + (int) Math.round((p.z + .5 - sz) * zoom); x = Math.max(tx + 12, Math.min(tx + mw - 12, x)); y = Math.max(ty + 16, Math.min(ty + th - 22, y)); boolean w = p == wybrany, nad = nadMapa() && Math.hypot(a - x, b - y + 7) < 10; Punkty.znak(r, p, x, y, w || nad ? 1.3f : 1); if (nad) podpowiedz = (p.nazwa.isEmpty() ? "" : p.nazwa + ": ") + (p.opis.isEmpty() ? p.x + "  " + p.y + "  " + p.z : p.opis); if (!p.nazwa.isEmpty()) r.g.drawString(r.f, Rys.t(p.nazwa, "tekst", r.p), x - r.szer(p.nazwa) / 2, y + 3, BIALY, true); }
		Mapa.strzalka(r, Math.max(tx + 10, Math.min(tx + mw - 10, mx + (int) Math.round((pl.getX() - sx) * zoom))), Math.max(ty + 10, Math.min(ty + th - 10, my + (int) Math.round((pl.getZ() - sz) * zoom))), pl.getYRot(), 7);
		if (nadMapa()) { String s = (int) Math.floor(sx + (a - mx) / zoom) + "  " + (int) Math.floor(sz + (b - my) / zoom); r.prost(tx + 8, ty + th - 28, r.szerG(s) + 16, 20, 5, 0xC0000000); r.gruby(s, tx + 16, ty + th - 18, BIALY); } r.koniecWycinka();
		ikonka(Ikony.PLUS, t("Przybliż", "Zoom in"), tx + mw - 38, ty + 8, 30, false, () -> zoom = Math.min(8, zoom * 2)); ikonka(Ikony.MINUS, t("Oddal", "Zoom out"), tx + mw - 38, ty + 42, 30, false, () -> zoom = Math.max(1, zoom / 2)); ikonka(Ikony.CROSSHAIR, t("Pokaż mnie", "Center on me"), tx + mw - 38, ty + 76, 30, false, () -> { sx = pl.getX(); sz = pl.getZ(); });
		int lx = tx + mw + 14, lw = 200; r.gruby(t("Punkty ", "Points ") + Punkty.l.size() + " / " + Punkty.MAKS, lx, ty + 8, BIALY); int txx = tx, tww = tw; tx = lx; tw = lw; int ly = lista(ty + 22, th - 66), i = 0;
		for (Punkty.Punkt p : java.util.List.copyOf(Punkty.l)) {
			boolean tu = p.wymiar.equals(Mapa.wymiar), w = p == wybrany; int py = ly + i, hh = w ? 82 : 40; if (FHClient.PROBA) GDZIE.put("*" + p.nazwa, new int[]{lx + 60, py + 20}); boolean n = strefa(lx, py, lw - 6, 40, () -> { wybrany = w ? null : p; if (tu) { sx = p.x; sz = p.z; } }); r.ramka(lx, py, lw - 6, hh, 8, n || w ? NAD : KARTA, w ? BIALY : RAMKA); Punkty.znak(r, p, lx + 18, py + (p.ikona == 0 && p.obraz.isEmpty() ? 26 : 29), 1);
			r.gruby(r.utnij(p.nazwa.isEmpty() ? t("Bez nazwy", "Unnamed") : p.nazwa, lw - 48, true), lx + 34, py + 14, tu ? BIALY : CICHY); r.tekst(r.utnij(!p.opis.isEmpty() ? p.opis : tu ? p.x + "  " + p.y + "  " + p.z : t("Inny wymiar", "Other dimension"), lw - 48, false), lx + 34, py + 27, CICHY);
			if (w) { ikonka(Ikony.MONITOR, p.ekran ? t("Na ekranie i na mapie. Kliknij: tylko na mapie", "On screen and map. Click: map only") : t("Tylko na mapie. Kliknij: pokaż też na ekranie", "Map only. Click: show on screen too"), lx + 7, py + 44, 30, p.ekran, () -> { p.ekran = !p.ekran; Punkty.zapisz(); }); ikonka(p.wl ? Ikony.EYE : Ikony.EYE_SLASH, p.wl ? t("Wyłącz punkt", "Disable point") : t("Włącz punkt", "Enable point"), lx + 41, py + 44, 30, p.wl, () -> { p.wl = !p.wl; Punkty.zapisz(); }); ikonka(Ikony.PENCIL_SIMPLE, t("Zmień", "Edit"), lx + 75, py + 44, 30, false, () -> minecraft.setScreen(new PunktOkno(this, p, false))); ikonka(Ikony.TRASH, t("Usuń", "Delete"), lx + 109, py + 44, 30, false, () -> { Punkty.l.remove(p); Punkty.zapisz(); wybrany = null; }); r.tekst(tu ? Punkty.metry(minecraft, p) + " m" : "", lx + 146, py + 59, BIALY); } i += hh + 6;
		}
		koniecListy(i); tx = txx; tw = tww; guzik(Ikony.PLUS, t("Dodaj tutaj (B)", "Add here (B)"), lx, ty + th - 36, lw - 6, 36, true, Punkty.l.size() >= Punkty.MAKS ? null : () -> minecraft.setScreen(new PunktOkno(this, Punkty.nowy(minecraft), true)));
	}
	private void srodekMapy(String s, int x, int y) { r.tekst(s, x - r.szer(s) / 2, y, CICHY); }
	@Override void klik(double mx, double my, int guzik) {
		double p = Rys.mysz(minecraft, mx), q = Rys.mysz(minecraft, my); boolean przyciski = p > tx + mw() - 44 && q < ty + 112; if (p >= tx && q >= ty && p < tx + mw() && q < ty + th && !przyciski) { if (guzik == 1) { if (Punkty.l.size() < Punkty.MAKS && minecraft.player != null) { Punkty.Punkt n = Punkty.nowy(minecraft); n.x = (int) Math.floor(sx + (p - tx - mw() / 2.0) / zoom); n.z = (int) Math.floor(sz + (q - ty - th / 2.0) / zoom); minecraft.setScreen(new PunktOkno(this, n, true)); } return; } ciagnie = true; chwX = sx + p / zoom; chwY = sz + q / zoom; return; } super.klik(mx, my, guzik);
	}
	@Override void ciagnij(double mx, double my) { if (ciagnie) { sx = chwX - Rys.mysz(minecraft, mx) / zoom; sz = chwY - Rys.mysz(minecraft, my) / zoom; } }
	@Override void pusc() { ciagnie = false; }
	@Override public boolean mouseScrolled(double mx, double my, double c, double d) { if (!nadMapa()) return super.mouseScrolled(mx, my, c, d); int z = d > 0 ? Math.min(8, zoom * 2) : Math.max(1, zoom / 2); double ox = a - tx - mw() / 2.0, oz = b - ty - th / 2.0; sx += ox / zoom - ox / z; sz += oz / zoom - oz / z; zoom = z; return true; }
	@Override boolean klawisz(int kod) { if (kod == org.lwjgl.glfw.GLFW.GLFW_KEY_N) { onClose(); return true; } return super.klawisz(kod); }
}
