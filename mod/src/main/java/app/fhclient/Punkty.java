package app.fhclient;

import app.fhclient.mixin.KameraMixin;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;

/** Punkty gracza: nazwa, opis i promień do nieba albo mały znacznik. Do 20 na świat, osobno dla każdego świata i serwera. */
public final class Punkty {
	static final int MAKS = 60;
	/** wl: czy punkt w ogóle działa. ekran: czy widać go w świecie, a nie tylko na mapie. obraz: nazwa własnego znaczka z Pliki. */
	static final class Punkt { String nazwa = "", opis = "", wymiar = "", obraz = ""; int x, y, z, kolor, ikona, wielkosc = 100; boolean promien, wl = true, ekran = true, metry = true, podpis; }
	static final String[] IKONY = {"", Ikony.HOUSE, Ikony.SWORD, Ikony.STAR, Ikony.HEART, Ikony.SKULL, Ikony.FLAG_BANNER, Ikony.TREE, Ikony.DIAMOND, Ikony.PACKAGE, Ikony.DOOR_OPEN, Ikony.CAMPFIRE, Ikony.PAW_PRINT, Ikony.SHOVEL, Ikony.CROWN, Ikony.CASTLE_TURRET, Ikony.ANCHOR, Ikony.PLANT};
	/** Mała pinezka z pikseli. #: obrys, o: kolor, j: jaśniej, c: ciemniej, b: dziurka. */
	private static final String[] PINEZKA = {"..#####..", ".#jjooo#.", "#jjoooco#", "#jo###oc#", "#oo#b#oc#", "#oo###oc#", "#ooooocc#", ".#ooocc#.", "..#ooc#..", "..#ooc#..", "...#o#...", "....#...."};
	private static final java.util.Map<String, Pliki.Rys> OBRAZY = new java.util.HashMap<>();
	private static Pliki.Rys obraz(String n) { return n == null || n.isEmpty() ? null : OBRAZY.computeIfAbsent(n, k -> { Pliki.Rys o = Pliki.wlasny("punkt", k, 32); return o == null ? new Pliki.Rys(null, 0, 0) : o; }); }
	/** Znaczek, którego czubek wskazuje x, y. */
	static void znak(Rys r, Punkt p, int x, int y, float s) {
		s *= Math.max(50, Math.min(300, p.wielkosc)) / 100f; if (s != 1) { Poza.start(r.g, x, y, s); znak(r, p, 0, 0); Poza.koniec(r.g); } else znak(r, p, x, y);
	}
	private static void znak(Rys r, Punkt p, int x, int y) {
		int k = p.wl ? Ustawienia.kolor(p.kolor) : 0xFF6A6A74; Pliki.Rys o = obraz(p.obraz); if (o != null && o.o != null) { int d = 18, sz = o.w >= o.h ? d : Math.max(4, d * o.w / o.h), wy = o.h >= o.w ? d : Math.max(4, d * o.h / o.w); o.o.rysuj(r.g, x - sz / 2, y - wy, 0, 0, sz, wy, sz, wy, p.wl ? -1 : 0x80FFFFFF); return; }
		if (p.ikona > 0 && p.ikona < IKONY.length) { String i = IKONY[p.ikona]; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (a != 0 || b != 0) r.ikona(i, x + a, y - 8 + b, 0xFF000000); r.ikona(i, x, y - 8, k); return; }
		int j = Rys.miks(k, 0xFFFFFFFF, .45f), c = Rys.miks(k, 0xFF000000, .25f); for (int b = 0; b < 12; b++) { String l = PINEZKA[b]; for (int a = 0; a < 9; ) { char q = l.charAt(a); int e = a + 1; while (e < 9 && l.charAt(e) == q) e++; if (q != '.') r.g.fill(x - 4 + a, y - 12 + b, x - 4 + e, y - 11 + b, q == '#' ? 0xFF000000 : q == 'j' ? j : q == 'c' ? c : q == 'b' ? 0xFFFFFFFF : k); a = e; } }
	}
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create(); static List<Punkt> l = new ArrayList<>(); private static String swiat = "";
	/** Pole widzenia ostatniej klatki, ze sprintem i przybliżeniem. */
	public static double fov = 70;
	private static final Plotno P = new Plotno();

	private static Path plik() { return Modrinth.GRA.resolve("config/fhclient-punkty").resolve(swiat + ".json"); }
	/** Punkty w tym wymiarze, które widać na ekranie, odświeżane co tick. */
	private static List<Punkt> tu = List.of();
	static void tick() { if (Ustawienia.u.punkty && !l.isEmpty()) { List<Punkt> n = tutaj(); n.removeIf(p -> !p.wl || !p.ekran); tu = n; } else tu = List.of(); if (Mapa.swiat.equals(swiat)) return; swiat = Mapa.swiat; l = new ArrayList<>(); if (swiat.isEmpty() || !Files.exists(plik())) return; try { List<Punkt> n = GSON.fromJson(Files.readString(plik()), new TypeToken<List<Punkt>>() { }.getType()); if (n != null) { n.removeIf(java.util.Objects::isNull); l = n; } } catch (Exception e) { FHClient.LOG.warn("Nie wczytano punktów", e); } }
	/** Cofa niezapisane zmiany punktu. */
	static void wczytajPonownie() { swiat = ""; }
	static void zapisz() { if (swiat.isEmpty()) return; try { Files.createDirectories(plik().getParent()); Files.writeString(plik(), GSON.toJson(l)); } catch (Exception e) { FHClient.LOG.warn("Nie zapisano punktów", e); } }
	static List<Punkt> tutaj() { List<Punkt> w = new ArrayList<>(); for (Punkt p : l) if (p.wymiar.equals(Mapa.wymiar)) w.add(p); return w; }
	/** Punkt w miejscu śmierci zastępuje poprzedni. */
	static void smierc(Minecraft mc) { l.removeIf(p -> p.nazwa.equals(nazwaSmierci())); if (l.size() >= MAKS) return; Punkt p = nowy(mc); p.nazwa = nazwaSmierci(); p.kolor = 7; p.ikona = 5; l.add(p); zapisz(); }
	private static String nazwaSmierci() { return Ustawienia.t("Miejsce śmierci", "Death point"); }
	static Punkt nowy(Minecraft mc) { Punkt p = new Punkt(); p.x = mc.player.getBlockX(); p.y = mc.player.getBlockY(); p.z = mc.player.getBlockZ(); p.wymiar = Mapa.wymiar; return p; }
	static int metry(Minecraft mc, Punkt p) { return (int) Math.sqrt(mc.player.distanceToSqr(p.x + .5, p.y, p.z + .5)); }

	/** Czy któryś punkt może teraz wypadać na ekranie. Słup światła jest wysoki, więc przy nim liczy się tylko kierunek w poziomie. */
	static boolean naEkranie(Minecraft mc) {
		if (Cheaty.rysuje()) return true; if (tu.isEmpty()) return false; KameraMixin k = (KameraMixin) mc.gameRenderer.getMainCamera(); Vec3 o = k.fhclient$miejsce(); double yaw = Math.toRadians(k.fhclient$obrot()), pit = Math.toRadians(k.fhclient$pochylenie()), sx = -Math.sin(yaw), sz = Math.cos(yaw), cp = Math.cos(pit), sp = -Math.sin(pit);
		for (Punkt p : tu) { double dx = p.x + .5 - o.x, dy = p.y + 1 - o.y, dz = p.z + .5 - o.z, w = Math.hypot(dx, dz); if (p.promien && (Math.abs(pit) > 1 || dx * sx + dz * sz > w * .3) || (dx * sx + dz * sz) * cp + dy * sp > Math.sqrt(w * w + dy * dy) * .42) return true; } return false;
	}
	/** Rysuje punkty na tle świata: liczymy, gdzie na ekranie wypada miejsce w świecie. */
	static void rysuj(GuiGraphics g, Minecraft mc) {
		Cheaty.rysuj(g, mc);
		List<Punkt> t = tu; if (t.isEmpty()) return;
		KameraMixin k = (KameraMixin) mc.gameRenderer.getMainCamera(); Vec3 o = k.fhclient$miejsce(); double yaw = Math.toRadians(k.fhclient$obrot()), pit = Math.toRadians(k.fhclient$pochylenie()); int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight(); double f = h / 2.0 / Math.tan(Math.toRadians(fov) / 2), gs = mc.getWindow().getGuiScale();
		double fx = -Math.sin(yaw) * Math.cos(pit), fy = -Math.sin(pit), fz = Math.cos(yaw) * Math.cos(pit), rx = -Math.cos(yaw), rz = -Math.sin(yaw), ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
		P.czysc(); P.miejsce(0, 0, (float) (1 / gs)); List<Object[]> napisy = new ArrayList<>(); int j = Rys.piksele(mc);
		for (Punkt p : t) {
			if (!p.wl || !p.ekran) continue; double dx = p.x + .5 - o.x, dy = p.y - o.y, dz = p.z + .5 - o.z; int kol = Ustawienia.kolor(p.kolor);
			if (p.promien) {
				double z0 = dx * fx + dy * fy + dz * fz, z1 = z0 + 320 * fy, t0 = 0, t1 = 1; if (z0 < .2 && z1 < .2) continue; if (z0 < .2) t0 = (.2 - z0) / (z1 - z0); if (z1 < .2) t1 = (.2 - z0) / (z1 - z0);
				double[] a = rzut(dx, dy + 320 * t0, dz, fx, fy, fz, rx, rz, ux, uy, uz, f, w, h), b = rzut(dx, dy + 320 * t1, dz, fx, fy, fz, rx, rz, ux, uy, uz, f, w, h); if (a[1] < b[1]) { double[] c = a; a = b; b = c; }
				int od = (int) Math.max(0, b[1]), doo = (int) Math.min(h, a[1]), kr = Math.max(2, j * 2); if (a[1] - b[1] > 1) for (int y = od; y < doo; y += kr) { double u = (a[1] - y) / (a[1] - b[1]), z = 1 / ((1 - u) / a[2] + u / b[2]), s = Math.max(j * 1.2, .28 * f / z), x = a[0] + (b[0] - a[0]) * u; if (x < -200 || x > w + 200) continue; for (int n = 3; n > 0; n--) { int q = (int) Math.max(1, s * n / 3); P.fill((int) x - q, y, (int) x + q, Math.min(doo, y + kr), (n == 1 ? 0xB0 : n == 2 ? 0x48 : 0x22) << 24 | (n == 1 ? 0xFFFFFF : kol & 0xFFFFFF)); } }
			}
			double[] s = rzut(dx, dy + 1, dz, fx, fy, fz, rx, rz, ux, uy, uz, f, w, h); if (s[2] > .3 && s[0] > -100 && s[0] < w + 100 && s[1] > -50 && s[1] < h + 50) napisy.add(new Object[]{p, (int) (s[0] / j), (int) (s[1] / j), kol});
		}
		P.rysuj(g, mc); if (napisy.isEmpty()) return; Rys r = Rys.start(g, mc);
		for (Object[] n : napisy) { Punkt p = (Punkt) n[0]; int x = (int) n[1], y = (int) n[2]; boolean patrzy = Math.hypot(x - r.w / 2.0, y - 8 - r.h / 2.0) < 40; znak(r, p, x, y, 1); int yy = y + 7; if ((patrzy || p.podpis) && !p.nazwa.isEmpty()) { cien(r, p.nazwa, x, yy, 0xFFFFFFFF, "przycisk"); yy += 12; } if (p.metry || patrzy) cien(r, metry(mc, p) + " m", x, yy, 0xFFD6D6DB, "tekst"); }
		r.koniec();
	}
	static void cien(Rys r, String s, int x, int y, int k, String cz) { var t = Rys.t(s, cz, r.p); r.g.drawString(r.f, t, x - r.f.width(t) / 2, y - 3, k, true); }
	static double[] rzut(double x, double y, double z, double fx, double fy, double fz, double rx, double rz, double ux, double uy, double uz, double f, int w, int h) { double d = x * fx + y * fy + z * fz, q = Math.max(.05, d); return new double[]{w / 2.0 + (x * rx + z * rz) / q * f, h / 2.0 - (x * ux + y * uy + z * uz) / q * f, d}; }
}
