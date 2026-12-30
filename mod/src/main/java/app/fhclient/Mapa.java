package app.fhclient;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/** Mapa powierzchni widzianej przez gracza. Nie pokazuje jaskiń, graczy ani mobów. Kafel to 256 na 256 bloków, zapisany jako PNG. */
final class Mapa {
	static final int BOK = 256;
	private static final class Kafel { final int[] k = new int[BOK * BOK]; Obraz obraz; volatile boolean gotowy; boolean zmiana, zapis; long wyslany, uzyty; }
	private static final Map<Long, Kafel> KAFLE = new HashMap<>(); private static final Map<Long, Long> BYLO = new HashMap<>();
	private static final ExecutorService DYSK = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "FH mapa"); t.setDaemon(true); return t; });
	static String swiat = "", wymiar = ""; private static Path folder; private static int nr, krok; private static long zapisano;

	private static long klucz(int x, int z) { return (long) x << 32 | z & 0xFFFFFFFFL; }
	/** Nazwa świata albo serwera nadająca się na folder. */
	private static final java.util.regex.Pattern DZIWNE = java.util.regex.Pattern.compile("[^a-z0-9ąćęłńóśźż._-]"); private static Object dlaKogo; private static String gotowa;
	/** Liczona raz na świat, a nie w każdym ticku. */
	static String nazwaSwiata(Minecraft mc) { Object k = mc.getSingleplayerServer() != null ? mc.getSingleplayerServer() : mc.getCurrentServer(); if (gotowa == null || k != dlaKogo) { gotowa = policzNazwe(mc); dlaKogo = k; } return gotowa; }
	private static String policzNazwe(Minecraft mc) { String s = mc.getSingleplayerServer() != null ? "swiat-" + mc.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).normalize().getFileName() : mc.getCurrentServer() != null ? "serwer-" + mc.getCurrentServer().ip : "inny"; return DZIWNE.matcher(s.toLowerCase(java.util.Locale.ROOT)).replaceAll("_"); }
	static String nazwaWymiaru(ClientLevel l) { String s = l.dimension().toString(); int i = s.lastIndexOf(" / "); return i < 0 ? "?" : s.substring(i + 3, s.length() - 1); }
	static boolean dziala(Minecraft mc) { return mc.level != null && !mc.level.dimensionType().hasCeiling(); }

	static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null) { if (!swiat.isEmpty()) zamknij(); return; }
		String s = nazwaSwiata(mc), w = nazwaWymiaru(mc.level); if (!s.equals(swiat) || !w.equals(wymiar)) { zamknij(); swiat = s; wymiar = w; folder = Modrinth.GRA.resolve("config/fhclient-mapa").resolve(s).resolve(w.replace(':', '_').replace('/', '_')); }
		if (!dziala(mc) || Sceny.trwa() || !Ustawienia.u.mapa) return; long n = System.currentTimeMillis(); int px = mc.player.getBlockX() >> 4, pz = mc.player.getBlockZ() >> 4, zas = Math.min(12, mc.options.getEffectiveRenderDistance()), pole = (2 * zas + 1) * (2 * zas + 1);
		// Dwa chunki na tik: najpierw okolica gracza po spirali, stare odświeżamy co jakiś czas.
		for (int i = 0, zrobione = 0; i < 90 && zrobione < 2; i++) { if (++krok >= pole) krok = 0; int[] q = spirala(krok); int cx = px + q[0], cz = pz + q[1]; long k = klucz(cx, cz), ost = BYLO.getOrDefault(k, 0L); if (n - ost < (krok < 9 ? 1500 : 12000)) continue; LevelChunk c = (LevelChunk) mc.level.getChunkSource().getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false); if (c == null || c.isEmpty()) continue; if (!chunk(mc.level, c, cx, cz)) continue; BYLO.put(k, n); zrobione++; }
		if (BYLO.size() > 20000) BYLO.clear(); if (n - zapisano > 20000) { zapisano = n; zapisz(); }
	}
	private static int[] spirala(int n) { int r = (int) Math.floor((Math.sqrt(n) + 1) / 2); if (r == 0) return new int[]{0, 0}; int p = n - (2 * r - 1) * (2 * r - 1), b = 2 * r, s = p / b, o = p % b; return switch (s) { case 0 -> new int[]{r, -r + 1 + o}; case 1 -> new int[]{r - 1 - o, r}; case 2 -> new int[]{-r, r - 1 - o}; default -> new int[]{-r + 1 + o, -r}; }; }

	/** Rysuje chunk na kaflu. Jasność zależy od tego, czy teren wznosi się na północ, tak jak na mapach z gry. */
	private static boolean chunk(ClientLevel l, LevelChunk c, int cx, int cz) {
		Kafel f = kafel(cx >> 4, cz >> 4); if (!f.gotowy) return false; BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); int dno = l.dimensionType().minY(), bx = cx << 4, bz = cz << 4; LevelChunk pn = (LevelChunk) l.getChunkSource().getChunk(cx, cz - 1, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false);
		for (int x = 0; x < 16; x++) {
			int poprz = pn == null || pn.isEmpty() ? Integer.MIN_VALUE : pn.getHeight(Heightmap.Types.WORLD_SURFACE, x, 15);
			for (int z = 0; z < 16; z++) {
				int y = c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); MapColor m = MapColor.NONE; BlockState b; for (; y >= dno; y--) { b = c.getBlockState(p.set(bx + x, y, bz + z)); m = b.getMapColor(l, p); if (m != MapColor.NONE) break; }
				int k = 0; if (m != MapColor.NONE) {
					float j = poprz == Integer.MIN_VALUE || y == poprz ? .86f : y > poprz ? 1f : .7f; if (m == MapColor.WATER) { int g = 0; while (g < 24 && y - g > dno && !c.getFluidState(bx + x, y - g, bz + z).isEmpty()) g++; j = 1f - g * .022f; }
					k = 0xFF000000 | (int) ((m.col >> 16 & 255) * j) << 16 | (int) ((m.col >> 8 & 255) * j) << 8 | (int) ((m.col & 255) * j);
				}
				poprz = y; int i = (cz & 15) * 16 + z, q = i * BOK + (cx & 15) * 16 + x; if (f.k[q] != k) { f.k[q] = k; f.zmiana = f.zapis = true; }
			}
		}
		return true;
	}
	private static Kafel kafel(int x, int z) {
		Kafel f = KAFLE.get(klucz(x, z)); if (f != null) return f; Kafel n = new Kafel(); KAFLE.put(klucz(x, z), n); Path p = folder.resolve(x + "_" + z + ".png");
		DYSK.execute(() -> { try { if (Files.exists(p)) { BufferedImage i = ImageIO.read(p.toFile()); if (i != null && i.getWidth() == BOK && i.getHeight() == BOK) { i.getRGB(0, 0, BOK, BOK, n.k, 0, BOK); n.zmiana = true; } } } catch (IOException | RuntimeException e) { FHClient.LOG.warn("Uszkodzony kawałek mapy {}", p); } n.gotowy = true; }); return n;
	}
	/** Obraz kafla albo null, gdy nic tam jeszcze nie ma. */
	static Obraz obraz(int x, int z) {
		if (folder == null) return null; if (KAFLE.size() > 90) sprzataj(); Kafel f = kafel(x, z); long n = System.currentTimeMillis(); f.uzyty = n; if (!f.gotowy) return null;
		if (f.zmiana && n - f.wyslany > 400) { f.zmiana = false; f.wyslany = n; if (f.obraz == null) f.obraz = new Obraz("mapa/" + nr++ % 100000, BOK, BOK); for (int i = 0; i < f.k.length; i++) f.obraz.piksel(i % BOK, i / BOK, f.k[i]); f.obraz.wyslij(); } return f.obraz;
	}
	private static void sprzataj() { long n = System.currentTimeMillis(); for (Iterator<Kafel> i = KAFLE.values().iterator(); i.hasNext(); ) { Kafel f = i.next(); if (f.gotowy && !f.zapis && n - f.uzyty > 15000) { if (f.obraz != null) f.obraz.usun(); i.remove(); } } }
	static void zapisz() {
		if (folder == null) return; Path d = folder;
		KAFLE.forEach((k, f) -> { if (!f.zapis || !f.gotowy) return; f.zapis = false; int[] kopia = f.k.clone(); DYSK.execute(() -> { try { Files.createDirectories(d); BufferedImage i = new BufferedImage(BOK, BOK, BufferedImage.TYPE_INT_ARGB); i.setRGB(0, 0, BOK, BOK, kopia, 0, BOK); ImageIO.write(i, "png", d.resolve((int) (k >> 32) + "_" + (int) (long) k + ".png").toFile()); } catch (IOException e) { FHClient.LOG.warn("Nie zapisano mapy", e); } }); });
	}
	private static void zamknij() { zapisz(); KAFLE.values().forEach(f -> { if (f.obraz != null) f.obraz.usun(); }); KAFLE.clear(); BYLO.clear(); swiat = wymiar = ""; folder = null; krok = 0; }
	/** Zamykanie gry: czekamy chwilę na zapis. */
	static void koniec() { zapisz(); DYSK.shutdown(); try { DYSK.awaitTermination(4, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }

	/** Mapa w prostokącie x, y, w, h (jednostki Rys), środek w bloku sx, sz, jeden blok ma s jednostek. Tło i wycięcie robi wywołujący. */
	static void rysuj(Rys r, int x, int y, int w, int h, double sx, double sz, int s) {
		double lx = sx - w / 2.0 / s, lz = sz - h / 2.0 / s; int b = BOK * s;
		for (int kx = Math.floorDiv((int) Math.floor(lx), BOK); kx * BOK < lx + (double) w / s; kx++) for (int kz = Math.floorDiv((int) Math.floor(lz), BOK); kz * BOK < lz + (double) h / s; kz++) { Obraz o = obraz(kx, kz); if (o != null) o.rysuj(r.g, x + (int) Math.round((kx * BOK - lx) * s), y + (int) Math.round((kz * BOK - lz) * s), 0, 0, b, b, b, b, -1); }
	}
	/** Strzałka gracza: trójkąt obrócony zgodnie z patrzeniem. */
	static void strzalka(Rys r, int cx, int cy, float kat, int d) {
		double q = Math.toRadians(kat), fx = -Math.sin(q), fz = Math.cos(q);
		for (int o = 1; o >= 0; o--) for (int a = -d - 2; a <= d + 2; a++) for (int b = -d - 2; b <= d + 2; b++) { double p = a * fx + b * fz, t = Math.abs(-a * fz + b * fx), g = o * 1.6; if (p <= d + g && p >= -d * .7 - g && t <= (d - p) * .42 + g && (o == 1 || p > -d * .7 + (d * .5 - t) * .5)) r.g.fill(cx + a, cy + b, cx + a + 1, cy + b + 1, o == 1 ? 0xFF000000 : 0xFFFFFFFF); }
	}
}
