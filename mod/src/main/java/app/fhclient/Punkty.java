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
	static final int MAKS = 20;
	static final class Punkt { String nazwa = "", opis = "", wymiar = ""; int x, y, z, kolor; boolean promien = true, wl = true; }
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create(); static List<Punkt> l = new ArrayList<>(); private static String swiat = "";
	/** Pole widzenia ostatniej klatki, ze sprintem i przybliżeniem. */
	public static double fov = 70;
	private static final Plotno P = new Plotno();

	private static Path plik() { return Modrinth.GRA.resolve("config/fhclient-punkty").resolve(swiat + ".json"); }
	static void tick() { if (Mapa.swiat.equals(swiat)) return; swiat = Mapa.swiat; l = new ArrayList<>(); if (swiat.isEmpty() || !Files.exists(plik())) return; try { List<Punkt> n = GSON.fromJson(Files.readString(plik()), new TypeToken<List<Punkt>>() { }.getType()); if (n != null) l = n; } catch (Exception e) { FHClient.LOG.warn("Nie wczytano punktów", e); } }
	static void zapisz() { if (swiat.isEmpty()) return; try { Files.createDirectories(plik().getParent()); Files.writeString(plik(), GSON.toJson(l)); } catch (Exception e) { FHClient.LOG.warn("Nie zapisano punktów", e); } }
	static List<Punkt> tutaj() { List<Punkt> w = new ArrayList<>(); for (Punkt p : l) if (p.wymiar.equals(Mapa.wymiar)) w.add(p); return w; }
	/** Punkt w miejscu śmierci zastępuje poprzedni. */
	static void smierc(Minecraft mc) { l.removeIf(p -> p.nazwa.equals(nazwaSmierci())); if (l.size() >= MAKS) return; Punkt p = nowy(mc); p.nazwa = nazwaSmierci(); p.kolor = 7; l.add(p); zapisz(); }
	private static String nazwaSmierci() { return Ustawienia.t("Miejsce śmierci", "Death point"); }
	static Punkt nowy(Minecraft mc) { Punkt p = new Punkt(); p.x = mc.player.getBlockX(); p.y = mc.player.getBlockY(); p.z = mc.player.getBlockZ(); p.wymiar = Mapa.wymiar; return p; }
	static int metry(Minecraft mc, Punkt p) { return (int) Math.sqrt(mc.player.distanceToSqr(p.x + .5, p.y, p.z + .5)); }

	/** Rysuje punkty na tle świata: liczymy, gdzie na ekranie wypada miejsce w świecie. */
	static void rysuj(GuiGraphics g, Minecraft mc) {
		if (!Ustawienia.u.punkty || l.isEmpty()) return; List<Punkt> t = tutaj(); if (t.isEmpty()) return;
		KameraMixin k = (KameraMixin) mc.gameRenderer.getMainCamera(); Vec3 o = k.fhclient$miejsce(); double yaw = Math.toRadians(k.fhclient$obrot()), pit = Math.toRadians(k.fhclient$pochylenie()); int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight(); double f = h / 2.0 / Math.tan(Math.toRadians(fov) / 2), gs = mc.getWindow().getGuiScale();
		double fx = -Math.sin(yaw) * Math.cos(pit), fy = -Math.sin(pit), fz = Math.cos(yaw) * Math.cos(pit), rx = -Math.cos(yaw), rz = -Math.sin(yaw), ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
		P.czysc(); P.miejsce(0, 0, (float) (1 / gs)); List<Object[]> napisy = new ArrayList<>(); int j = Rys.piksele(mc);
		for (Punkt p : t) {
			if (!p.wl) continue; double dx = p.x + .5 - o.x, dy = p.y - o.y, dz = p.z + .5 - o.z; int kol = Ustawienia.kolor(p.kolor);
			if (p.promien) {
				double z0 = dx * fx + dy * fy + dz * fz, z1 = z0 + 320 * fy, t0 = 0, t1 = 1; if (z0 < .2 && z1 < .2) continue; if (z0 < .2) t0 = (.2 - z0) / (z1 - z0); if (z1 < .2) t1 = (.2 - z0) / (z1 - z0);
				double[] a = rzut(dx, dy + 320 * t0, dz, fx, fy, fz, rx, rz, ux, uy, uz, f, w, h), b = rzut(dx, dy + 320 * t1, dz, fx, fy, fz, rx, rz, ux, uy, uz, f, w, h); if (a[1] < b[1]) { double[] c = a; a = b; b = c; }
				int od = (int) Math.max(0, b[1]), doo = (int) Math.min(h, a[1]), kr = Math.max(2, j * 2); if (a[1] - b[1] > 1) for (int y = od; y < doo; y += kr) { double u = (a[1] - y) / (a[1] - b[1]), z = 1 / ((1 - u) / a[2] + u / b[2]), s = Math.max(j * 1.2, .28 * f / z), x = a[0] + (b[0] - a[0]) * u; if (x < -200 || x > w + 200) continue; for (int n = 3; n > 0; n--) { int q = (int) Math.max(1, s * n / 3); P.fill((int) x - q, y, (int) x + q, Math.min(doo, y + kr), (n == 1 ? 0xB0 : n == 2 ? 0x48 : 0x22) << 24 | (n == 1 ? 0xFFFFFF : kol & 0xFFFFFF)); } }
			}
			double[] s = rzut(dx, dy + 1.6, dz, fx, fy, fz, rx, rz, ux, uy, uz, f, w, h); if (s[2] > .3 && s[0] > -100 && s[0] < w + 100 && s[1] > -50 && s[1] < h + 50) napisy.add(new Object[]{p, (int) (s[0] / j), (int) (s[1] / j), kol});
		}
		P.rysuj(g, mc); if (napisy.isEmpty()) return; Rys r = Rys.start(g, mc);
		for (Object[] n : napisy) { Punkt p = (Punkt) n[0]; int x = (int) n[1], y = (int) n[2], kol = (int) n[3]; boolean patrzy = Math.hypot(x - r.w / 2.0, y - r.h / 2.0) < 46; String m = metry(mc, p) + " m", s = p.nazwa.isEmpty() ? m : p.nazwa; r.prost(x - 9, y - 9, 18, 18, 5, 0xD0000000); r.prost(x - 7, y - 7, 14, 14, 4, kol); r.ikona(Ikony.MAP_PIN, x, y, 0xFF000000); int sz = Math.max(r.szerG(s), r.szer(m)) + 14; if (!patrzy) { r.g.drawString(r.f, Rys.t(m, "tekst", r.p), x - r.szer(m) / 2, y + 13, 0xE0FFFFFF, true); continue; } r.prost(x - sz / 2, y + 13, sz, p.nazwa.isEmpty() ? 17 : 29, 5, 0xD0000000); r.srodek(s, x, y + 21, 0xFFFFFFFF); if (!p.nazwa.isEmpty()) r.tekst(m, x - r.szer(m) / 2, y + 33, 0xFFB9B9C2); }
		r.koniec();
	}
	private static double[] rzut(double x, double y, double z, double fx, double fy, double fz, double rx, double rz, double ux, double uy, double uz, double f, int w, int h) { double d = x * fx + y * fy + z * fz, q = Math.max(.05, d); return new double[]{w / 2.0 + (x * rx + z * rz) / q * f, h / 2.0 - (x * ux + y * uy + z * uz) / q * f, d}; }
}
