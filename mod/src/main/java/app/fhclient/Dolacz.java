package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import org.lwjgl.glfw.GLFW;

/** Wejście na serwer FH Client: sprawdza, czy masz jego mody, i pobiera brakujące jednym kliknięciem. */
final class Dolacz extends Ekran {
	enum Stan { SZUKAM, BRAK, POBIERAM, GOTOWE, BLAD }
	private static final int BIALY = 0xFFFFFFFF, CICHY = 0xFFB9B9C2;
	private final Screen wroc; private final ServerData serwer; private final String nazwa;
	volatile Stan stan; private volatile String blad = "", teraz = ""; private volatile float ile; private volatile List<Nazwy.Mod> brak = List.of(), reczne = List.of();
	private int px, py, pw, ph;

	Dolacz(Screen wroc, ServerData serwer, String nazwa) { this.wroc = wroc; this.serwer = serwer; this.nazwa = nazwa; }

	@Override protected void init() { if (stan == null) szukaj(); }
	private void watek(Runnable r) { Thread w = new Thread(r, "FH Client: serwer"); w.setDaemon(true); w.start(); }
	private void padlo(String s) { blad = s; stan = Stan.BLAD; }

	private void szukaj() {
		stan = Stan.SZUKAM;
		watek(() -> {
			try {
				Nazwy.Rekord r = Nazwy.znajdz(nazwa, true);
				if (r == null) { padlo(t("Nie ma serwera o tej nazwie. Sprawdź, czy dobrze ją wpisałeś.", "There is no server with this name.")); return; }
				if (r.adres == null) { padlo(t("Ten serwer jest teraz wyłączony.", "This server is offline right now.")); return; }
				if (!Nazwy.wersja().equals(r.mc)) { padlo(t("Ten serwer działa na Minecrafcie " + r.mc + ", a to jest " + Nazwy.wersja() + ".", "This server runs Minecraft " + r.mc + ", you are on " + Nazwy.wersja() + ".")); return; }
				List<Nazwy.Mod> b = new ArrayList<>(), rr = new ArrayList<>(); boolean restart = false;
				for (Nazwy.Mod m : r.mody) if (Nazwy.jest(m)) continue; else if (Nazwy.pobrany(m)) restart = true; else (Nazwy.mozna(m) ? b : rr).add(m);
				brak = b; reczne = rr;
				if (!b.isEmpty()) stan = Stan.BRAK; else if (restart) stan = Stan.GOTOWE; else minecraft.execute(this::wejdz);
			} catch (Exception e) { FHClient.LOG.warn("Serwer {}", nazwa, e); padlo(t("Nie mogę sprawdzić serwera. Zobacz, czy masz internet.", "Cannot check the server. Is your internet working?")); }
		});
	}
	private void wejdz() { if (minecraft.screen == this) Nazwy.polacz(minecraft, wroc, serwer, nazwa); }
	void pobierz() {
		if (stan != Stan.BRAK) return; stan = Stan.POBIERAM; ile = 0;
		watek(() -> {
			try { List<Nazwy.Mod> l = brak; for (int i = 0; i < l.size(); i++) { teraz = l.get(i).nazwa; ile = i / (float) l.size(); Nazwy.pobierz(l.get(i)); } ile = 1; stan = Stan.GOTOWE; }
			catch (Exception e) { FHClient.LOG.warn("Mody serwera {}", nazwa, e); padlo(t("Pobieranie się nie udało: ", "Download failed: ") + teraz); }
		});
	}

	private String glowny() { return switch (stan) { case BRAK -> t("Pobierz mody", "Download mods"); case GOTOWE -> t("Zamknij grę i wróć na serwer", "Restart and join"); case BLAD -> t("Spróbuj ponownie", "Try again"); default -> null; }; }
	private void akcja() { switch (stan) { case BRAK -> pobierz(); case GOTOWE -> Nazwy.zPowrotem(minecraft, serwer.ip); case BLAD -> szukaj(); default -> { } } }
	@Override void klik(double mx, double my, int guzik) {
		double a = Rys.mysz(minecraft, mx), b = Rys.mysz(minecraft, my); if (b < py + ph - 52 || b > py + ph - 16) return;
		if (a >= px + 20 && a < px + 130) onClose(); else if (a >= px + 142 && a < px + pw - 20 && glowny() != null) akcja();
	}
	@Override boolean klawisz(int kod) { if (kod != GLFW.GLFW_KEY_ENTER || glowny() == null) return false; akcja(); return true; }
	@Override public void onClose() { minecraft.setScreen(wroc); }

	private int akapit(Rys r, String s, int x, int y, int w, int k) {
		StringBuilder l = new StringBuilder();
		for (String c : s.split(" ")) { if (!l.isEmpty() && r.szer(l + " " + c) > w) { r.tekst(l.toString(), x, y, k); y += 15; l.setLength(0); } if (!l.isEmpty()) l.append(' '); l.append(c); }
		r.tekst(l.toString(), x, y, k); return y + 15;
	}
	@Override public void render(GuiGraphics g, int mx, int my, float d) {
		if (minecraft.level == null) renderPanorama(g, d); g.fill(0, 0, width, height, 0x90000000);
		Rys r = Rys.start(g, minecraft); double a = Rys.mysz(minecraft, mx), b = Rys.mysz(minecraft, my); int kolor = Ustawienia.akcent(); Stan s = stan; if (s == null) s = Stan.SZUKAM;
		List<Nazwy.Mod> l = s == Stan.BRAK || s == Stan.POBIERAM ? brak : List.of(); int widac = Math.min(8, l.size());
		pw = Math.min(480, r.w - 24); ph = 168 + (widac + 1) / 2 * 26 + (l.size() > 8 ? 18 : 0) + (reczne.isEmpty() ? 0 : 34); px = (r.w - pw) / 2; py = (r.h - ph) / 2; int x = px + 20, y = py + 32, w = pw - 40;
		r.ramka(px, py, pw, ph, 14, 0xF60E0E10, 0xFF6A6A74); r.tytul(r.utnij(serwer.ip, w / 2, true), x, y, kolor); y += 32;
		y = akapit(r, switch (s) { case SZUKAM -> t("Szukam serwera", "Looking for the server"); case BRAK -> t("Ten serwer ma mody, których nie masz: ", "This server has mods you are missing: ") + l.size() + t(". Pobiorę je z Modrintha.", ". They come from Modrinth."); case POBIERAM -> t("Pobieram: ", "Downloading: ") + teraz; case GOTOWE -> t("Mody pobrane. Minecraft wczyta je po ponownym włączeniu, a wtedy od razu wejdziesz na serwer.", "Mods downloaded. Minecraft loads them after a restart and you will join right away."); case BLAD -> blad; }, x, y, w, BIALY) + 4;
		for (int i = 0; i < widac; i++) { int kx = x + i % 2 * (w / 2 + 3), ky = y + i / 2 * 26; r.prost(kx, ky, w / 2 - 3, 22, 6, 0xFF1E1E22); r.ikona(Ikony.PUZZLE_PIECE, kx + 13, ky + 11, kolor); r.tekst(r.utnij(l.get(i).nazwa, w / 2 - 34, false), kx + 26, ky + 11, BIALY); } y += (widac + 1) / 2 * 26;
		if (l.size() > 8) { r.tekst(t("i jeszcze ", "and ") + (l.size() - 8) + t("", " more"), x, y + 6, CICHY); y += 18; }
		if (!reczne.isEmpty()) akapit(r, t("Poproś właściciela o plik: ", "Ask the owner for: ") + r.utnij(String.join(", ", reczne.stream().map(m -> m.nazwa).toList()), w - 160, false), x, y + 8, w, 0xFFFFC72E);
		if (s == Stan.POBIERAM || s == Stan.SZUKAM) { int by = py + ph - 68; r.prost(x, by, w, 6, 2, 0xFF313137); if (s == Stan.POBIERAM) r.prost(x, by, Math.max(4, (int) (w * ile)), 6, 2, kolor); else r.prost(x + (int) ((Math.sin(System.currentTimeMillis() / 300.0) + 1) / 2 * (w - 60)), by, 60, 6, 2, kolor); }
		int gy = py + ph - 52; boolean n = b >= gy && b < gy + 36, n1 = n && a >= x && a < x + 110, n2 = n && a >= x + 122 && a < px + pw - 20; String gl = glowny();
		r.ramka(x, gy, 110, 36, 8, n1 ? 0xF22A2A30 : 0xFF1A1A1D, n1 ? BIALY : 0xFF6A6A74); r.srodek(t("Wróć", "Back"), x + 55, gy + 18, BIALY);
		if (gl != null) { r.ramka(x + 122, gy, w - 122, 36, 8, n2 ? Rys.miks(kolor, BIALY, .25f) : kolor, Rys.miks(kolor, BIALY, .45f)); r.srodek(r.utnij(gl, w - 140, true), x + 122 + (w - 122) / 2, gy + 18, 0xFF000000); }
		r.koniec();
	}
}
