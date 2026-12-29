package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphics;

/** Mierzy na komputerze gracza, ile FPS daje każde ustawienie: włącza je i wyłącza na zmianę, a potem wszystko przywraca. */
final class TestFps {
	static final class Proba {
		final String nazwa; final Runnable wlacz, wylacz; double bez, z; int zysk = Integer.MIN_VALUE;
		Proba(String n, Runnable a, Runnable b) { nazwa = n; wlacz = a; wylacz = b; }
	}
	static List<Proba> wyniki = List.of(); private static List<Proba> lista; private static int krok; private static long od, klatki; private static boolean bezHud, mierzy; private static Runnable koniec;
	static boolean trwa() { return lista != null; }
	static boolean chowaHud() { return bezHud; }
	private static <T> Proba opcja(String n, OptionInstance<T> o, T lekko) { T bylo = o.get(); return new Proba(n, () -> o.set(lekko), () -> o.set(bylo)); }

	static void start(Minecraft mc) {
		if (mc.player == null || lista != null) return; var o = mc.options; Ustawienia u = Ustawienia.u; int limit = u.limitBytow, zasieg = u.zasiegOzdob; boolean vsync = o.enableVsync().get(); int fps = o.framerateLimit().get();
		o.enableVsync().set(false); o.framerateLimit().set(260); koniec = () -> { o.enableVsync().set(vsync); o.framerateLimit().set(fps); };
		List<Proba> l = new ArrayList<>(); l.add(new Proba(t("Limit 40 postaci", "40 entity limit"), () -> u.limitBytow = 40, () -> u.limitBytow = limit)); l.add(new Proba(t("Ozdoby do 16 bloków", "Decorations within 16 blocks"), () -> u.zasiegOzdob = 16, () -> u.zasiegOzdob = zasieg));
		l.add(opcja(t("Zasięg bytów 50%", "Entity distance 50%"), o.entityDistanceScaling(), .5)); l.add(opcja(t("Bez cieni bytów", "No entity shadows"), o.entityShadows(), false)); l.add(opcja(t("Bez chmur", "No clouds"), o.cloudStatus(), CloudStatus.OFF)); { var c = o.particles(); l.add(opcja(t("Minimum cząsteczek", "Minimal particles"), c, c.get().getDeclaringClass().getEnumConstants()[2])); }
		l.add(new Proba(t("Bez HUD-u FH", "No FH HUD"), () -> bezHud = true, () -> bezHud = false)); lista = l; krok = 0; mierzy = false; od = System.nanoTime(); mc.setScreen(null);
	}
	/** Co klatkę. Każde ustawienie ma 3 pary pomiarów po 0,7 s, bo pojedynczy pomiar za bardzo skacze. */
	static void klatka(Minecraft mc) {
		if (lista == null) return; if (mc.player == null) { przerwij(); return; } long n = System.nanoTime(); klatki++; int nr = krok / 6; Proba p = lista.get(nr); boolean on = krok % 2 == 1;
		if (!mierzy) { if (n - od < 250_000_000L) return; mierzy = true; od = n; klatki = 0; return; }
		if (n - od < 700_000_000L) return; double fps = klatki * 1e9 / (n - od); if (on) p.z += fps; else p.bez += fps;
		if (on) p.wylacz.run(); else p.wlacz.run(); krok++; mierzy = false; od = n;
		if (krok % 6 == 0) { p.wylacz.run(); p.zysk = (int) Math.round((p.z / p.bez - 1) * 100); }
		if (krok == lista.size() * 6) { wyniki = lista; lista = null; koniec.run(); Menu m = new Menu(null); mc.setScreen(m); m.pokaz(4, null); }
	}
	static void przerwij() { if (lista == null) return; lista.forEach(p -> p.wylacz.run()); lista = null; koniec.run(); }
	/** Zostawia włączone to, co dało co najmniej 3%. HUD zostaje, o nim decyduje gracz. */
	static void zastosuj() { for (int i = 0; i < wyniki.size() - 1; i++) if (wyniki.get(i).zysk >= 3) wyniki.get(i).wlacz.run(); wyniki = List.of(); }

	static void pasek(GuiGraphics g, Minecraft mc) {
		if (lista == null) return; Rys r = Rys.start(g, mc); int w = 320, x = (r.w - w) / 2, y = r.h / 5; r.ramka(x, y, w, 58, 10, 0xF20E0E10, 0xFF6A6A74); r.gruby(t("Mierzę FPS, stój w miejscu", "Measuring FPS, stand still"), x + 16, y + 18, 0xFFFFFFFF); r.tekst(lista.get(Math.min(krok / 6, lista.size() - 1)).nazwa, x + 16, y + 34, 0xFFB9B9C2); r.prost(x + 16, y + 45, w - 32, 4, 2, 0xFF313137); r.prost(x + 16, y + 45, Math.max(4, (w - 32) * krok / (lista.size() * 6)), 4, 2, Ustawienia.akcent()); r.koniec();
	}
}
