package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;

/** Test FPS: opis przed startem, a po teście porównanie, najlepszy moment i poprzedni wynik. */
final class TestOkno extends Okno {
	private List<Sceny.Wynik> h; private Sceny.Wynik w, czysty; private long pokazano; private boolean pyta, wysyla;
	TestOkno(Screen wroc) { super(wroc, t("Test FPS", "FPS test"), Ikony.GAUGE); maksW = 780; maksH = 474; odswiez(); if (!h.isEmpty()) pokaz(h.get(0)); }
	private void odswiez() { h = Sceny.historia(); czysty = Sceny.czysty(); }
	void pokaz(Sceny.Wynik x) { odswiez(); w = x; pokazano = Zegar.ms(); }
	@Override protected void init() { Sprzet.sprawdz(minecraft); }
	private void sprzet(int x, int y, int sz) { String[][] s = {{Ikony.GRAPHICS_CARD, Sprzet.gpu}, {Ikony.CPU, Sprzet.cpu}, {Ikony.MEMORY, Sprzet.ram}}; int k = (sz - 16) / 3; for (int i = 0; i < 3; i++) { int px = x + i * (k + 8); r.ramka(px, y, k, 36, 8, KARTA, RAMKA); r.ikona(s[i][0], px + 19, y + 18, CICHY); r.tekst(r.utnij(s[i][1].isEmpty() ? t("Sprawdzam", "Checking") : s[i][1], k - 44, false), px + 34, y + 18, BIALY); } }
	private void start() { Sceny.start(minecraft); }

	@Override void rysuj() {
		int dol = ty + th - 38; sprzet(tx, ty, tw);
		if (w == null) {
			r.gruby(t("Pięć scen, 8 chunków, ten sam świat dla każdego", "Five scenes, 8 chunks, same world for everyone"), tx, ty + 64, BIALY); String[] n = Sceny.nazwy(), o = {t("Las i morze z ziemi, tak jak podczas zwykłej gry", "Forest and sea from the ground, like normal play"), t("160 zwierząt i mieszkańców przed Tobą", "160 animals and villagers in front of you"), t("90 graczy z nickami w zbroi i 40 tablic z napisami", "90 armored players with names and 40 text boards"), t("Setki skrzyń i beczek oraz leżące przedmioty", "Hundreds of chests, barrels and dropped items"), t("Ogień, dym i wybuchy tuż przed Tobą", "Fire, smoke and explosions right in front of you")}, ik = {Ikony.TREE, Ikony.PACKAGE, Ikony.USERS, Ikony.WAREHOUSE, Ikony.FIRE};
			for (int i = 0; i < n.length; i++) { int y0 = ty + 80 + i * 45; r.ramka(tx, y0, tw, 39, 8, KARTA, RAMKA); r.prost(tx + 7, y0 + 6, 27, 27, 8, 0xFF2A2A30); r.ikona(ik[i], tx + 21, y0 + 20, BIALY); r.gruby(n[i], tx + 48, y0 + 13, BIALY); r.tekst(o[i], tx + 48, y0 + 27, CICHY); }
			r.tekst(Nazwy.wersja().equals(Sceny.MC_TESTU) ? t("Sceny idą na zmianę: domyślne ustawienia Minecrafta i FH Client.", "Scenes alternate between Minecraft defaults and FH Client.") : tylko(), tx, ty + 318, CICHY); if (minecraft.level != null) r.tekst(minecraft.getSingleplayerServer() != null ? t("Najpierw zapiszę i zamknę ten świat.", "This world will be saved and closed first.") : t("Najpierw wyjdę z tego serwera.", "You will leave this server first."), tx, dol + 19, BIALY); guzik(Ikony.PLAY, t("Zacznij test (około 3 min)", "Start the test (about 3 min)"), tx + tw - 240, dol, 240, 38, true, this::start); return;
		}
		float a0 = Zegar.wyhamuj((Zegar.ms() - pokazano) / 1400f); int y0 = ty + 50, lw = 236; r.ramka(tx, y0, lw, dol - y0 - 12, 10, 0xFF141417, RAMKA);
		r.tekst(w.chunki > 0 ? t("Zwykły świat, chunki: ", "Normal world, chunks: ") + w.chunki : t("Dawny test, chunki: 12", "Old test, chunks: 12"), tx + 18, y0 + 20, CICHY); String f = "" + Math.round(w.glowny() * a0); Poza.start(r.g, tx + 18, y0 + 58, 2); r.tytul(f, 0, 0, BIALY); Poza.koniec(r.g); r.gruby("FPS", tx + 26 + r.f.width(Rys.t(f, "tytul", r.p)) * 2, y0 + 64, CICHY);
		int z = w.zysk(); String zs = (z >= 0 ? "+" : "") + Math.round(z * a0) + "%"; int zw = r.szerG(zs) + 18; r.prost(tx + 18, y0 + 88, zw, 22, 6, z >= 0 ? BIALY : 0xFF3A3A40); r.gruby(zs, tx + 27, y0 + 99, z >= 0 ? CZARNY : BIALY); r.tekst(t("od ustawień domyślnych", "over default settings"), tx + 26 + zw, y0 + 99, CICHY);
		int i0 = h.indexOf(w); if (i0 < 0) for (int i = 0; i < h.size(); i++) if (h.get(i).kiedy == w.kiedy) i0 = i; Sceny.Wynik pop = i0 >= 0 && i0 + 1 < h.size() && h.get(i0 + 1).chunki == w.chunki && h.get(i0 + 1).mc.equals(w.mc) ? h.get(i0 + 1) : null;
		String[][] k = {w.swojSzczyt > 0 ? new String[]{t("Tak liczy „FPS max” w grze", "As counted by \"FPS max\""), w.swojSzczyt + " FPS"} : new String[]{t("Najlepszy moment", "Best moment"), w.najlepszy + " FPS"}, {t("Średnio we wszystkich scenach", "Average of all scenes"), w.srednio + " FPS"}, {t("Najsłabszy 1% klatek", "Worst 1% of frames"), w.minimum + " FPS"}, {t("Poprzedni test", "Previous test"), pop == null ? t("to pierwszy", "first one") : pop.glowny() + " FPS (" + (w.glowny() >= pop.glowny() ? "+" : "") + (w.glowny() - pop.glowny()) + ")"}, {t("Minecraft bez modów", "Minecraft without mods"), czysty == null ? "?" : Math.round(czysty.zwykly[0]) + " FPS"}};
		for (int i = 0; i < 5; i++) { int yy = y0 + 132 + i * 24; r.g.fill(tx + 18, yy - 12, tx + lw - 18, yy - 11, 0xFF2A2A2F); r.tekst(k[i][0], tx + 18, yy, CICHY); r.gruby(k[i][1], tx + lw - 18 - r.szerG(k[i][1]), yy, BIALY); }
		if (strefa(tx + 10, y0 + 218, lw - 20, 24, null) && czysty == null) r.tekst(t("Zmierzysz go w launcherze: Ranking", "Measure it in the launcher: Ranking"), tx + 18, y0 + 250, CICHY); else if (czysty != null && czysty.zwykly[0] > 0) { int q = (int) Math.round(w.fh[0] * 100 / czysty.zwykly[0] - 100); r.gruby((q >= 0 ? "+" : "") + q + t("% od zwykłego Minecrafta", "% over plain Minecraft"), tx + 18, y0 + 252, BIALY); }
		int gx = tx + lw + 14, gw = tw - lw - 14, ile = w.fh.length, gh = (dol - y0 - 12 - (ile - 1) * 6) / ile; double maks = 1; for (int i = 0; i < ile; i++) maks = Math.max(maks, Math.max(w.fh[i], w.zwykly[i])); String[] n = Sceny.nazwy();
		for (int i = 0; i < ile; i++) { int yy = y0 + i * (gh + 6), bw = gw - 150; r.ramka(gx, yy, gw, gh, 10, KARTA, RAMKA); r.gruby(n[i], gx + 16, yy + 12, BIALY); int p = w.zwykly[i] <= 0 ? 0 : (int) Math.round(w.fh[i] * 100 / w.zwykly[i] - 100); String ps = (p >= 0 ? "+" : "") + p + "%"; r.gruby(ps, gx + gw - 16 - r.szerG(ps), yy + 12, p >= 3 ? BIALY : CICHY); slupek("FH Client", w.fh[i], maks, a0, gx + 16, yy + 27, bw, BIALY); slupek(t("Domyślne", "Defaults"), w.zwykly[i], maks, a0, gx + 16, yy + gh - 10, bw, 0xFF6A6A74); }
		if (pyta) { r.tekst(t("W rankingu wszyscy zobaczą Twój nick, FPS, kartę, procesor i RAM.", "Everyone will see your name, FPS, graphics card, CPU and RAM."), tx, dol + 19, BIALY); guzik(null, t("Nie", "No"), tx + tw - 246, dol, 70, 38, false, () -> pyta = false); guzik(Ikony.CHECK, t("Tak, dodaj", "Yes, add"), tx + tw - 168, dol, 168, 38, true, this::wyslij); return; }
		guzik(Ikony.ARROW_COUNTER_CLOCKWISE, t("Powtórz test", "Run again"), tx, dol, 150, 38, false, this::start); if (h.size() > 1) guzik(Ikony.CLOCK, DateTimeFormatter.ofPattern("dd.MM HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(w.kiedy)), tx + 158, dol, 140, 38, false, () -> { int i = 0; for (int j = 0; j < h.size(); j++) if (h.get(j).kiedy == w.kiedy) i = j; w = h.get((i + 1) % h.size()); pokazano = Zegar.ms(); });
		guzik(Ikony.TROPHY, t("Ranking", "Ranking"), tx + tw - 326, dol, 120, 38, false, () -> minecraft.setScreen(new Ranking(this))); guzik(Ikony.UPLOAD_SIMPLE, wysyla ? t("Wysyłam", "Sending") : t("Dodaj do rankingu", "Add to ranking"), tx + tw - 198, dol, 198, 38, true, wysyla || w.czysty ? null : () -> { if (w.doRankingu()) pyta = true; else dymek(tylko()); });
	}
	/** Ranking porównuje tylko jednakowe testy. */
	private static String tylko() { return t("Do rankingu liczy się test na Minecrafcie ", "The ranking takes the test on Minecraft ") + Sceny.MC_TESTU + t(" z launchera: strona Ranking FPS, Zrób test.", " from the launcher: FPS ranking page, run test."); }
	private void slupek(String n, double v, double maks, float a0, int x, int y, int bw, int k) { r.tekst(n, x, y, CICHY); r.prost(x + 66, y - 6, bw, 12, 3, 0xFF26262B); r.prost(x + 66, y - 6, Math.max(6, (int) (bw * v / maks * a0)), 12, 3, k); r.gruby("" + Math.round(v * a0), x + 74 + bw, y, BIALY); }
	private void wyslij() { pyta = false; wysyla = true; var mc = minecraft; Ranking.wyslij(mc, w, (ok, s) -> mc.execute(() -> { wysyla = false; if (ok) mc.setScreen(new Ranking(this)); else dymek(s); })); }
}
