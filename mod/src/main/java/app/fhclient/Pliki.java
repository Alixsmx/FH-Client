package app.fhclient;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.client.Minecraft;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

/** Okno wyboru plików i obrazki gracza: celownik, znaczki na mapie, obrazek na HUD-zie i ikony modów. */
final class Pliki {
	/** Obrazek jako tablica kolorów ARGB. */
	record Dane(int w, int h, int[] p) { }
	/** Obrazek gotowy do rysowania. */
	static final class Rys { final Obraz o; final int w, h; Rys(Obraz o, int w, int h) { this.o = o; this.w = w; this.h = h; } void usun() { o.usun(); } }
	private static final Path FOLDER = Modrinth.GRA.resolve("config/fhclient-obrazki"); private static int nr;

	/** Zwykłe okno systemu. Gra działa dalej, a wynik wraca do jej głównego wątku. */
	static void wybierz(String tytul, String opis, boolean wiele, Consumer<List<Path>> co, String... wzory) {
		Minecraft mc = Minecraft.getInstance(); if (mc.getWindow().isFullscreen()) mc.getWindow().toggleFullScreen();
		Thread t = new Thread(() -> {
			String w; try (MemoryStack s = MemoryStack.stackPush()) { PointerBuffer b = s.mallocPointer(wzory.length); for (String z : wzory) b.put(s.UTF8(z)); b.flip(); w = TinyFileDialogs.tinyfd_openFileDialog(tytul, "", b, opis, wiele); }
			if (w == null || w.isEmpty()) return; List<Path> l = new ArrayList<>(); for (String p : w.split("\\|")) l.add(Path.of(p)); mc.execute(() -> co.accept(l));
		}, "FH wybór pliku"); t.setDaemon(true); t.start();
	}
	static void zapiszJako(String tytul, String nazwa, Dane d, Consumer<Boolean> co) {
		Thread t = new Thread(() -> { boolean ok = false; String w = TinyFileDialogs.tinyfd_saveFileDialog(tytul, nazwa, null, "PNG"); if (w == null) return; try { Files.write(Path.of(w.toLowerCase().endsWith(".png") ? w : w + ".png"), png(d)); ok = true; } catch (Exception e) { FHClient.LOG.warn("Nie zapisano obrazka", e); } boolean o = ok; Minecraft.getInstance().execute(() -> co.accept(o)); }, "FH zapis pliku"); t.setDaemon(true); t.start();
	}
	static byte[] png(Dane d) throws IOException { BufferedImage i = new BufferedImage(d.w, d.h, BufferedImage.TYPE_INT_ARGB); i.setRGB(0, 0, d.w, d.h, d.p, 0, d.w); var o = new java.io.ByteArrayOutputStream(); ImageIO.write(i, "png", o); return o.toByteArray(); }

	/** PNG, JPG, GIF i WebP. Zbyt duże pliki odrzucamy, zanim zajmą pamięć. */
	static Dane wczytaj(byte[] b) throws IOException {
		if (b.length > 8_000_000) throw new IOException("za duży plik"); boolean webp = b.length > 12 && b[0] == 'R' && b[1] == 'I' && b[8] == 'W' && b[9] == 'E';
		try (ImageInputStream s = ImageIO.createImageInputStream(new ByteArrayInputStream(b))) {
			ImageReader r; if (webp) r = new com.twelvemonkeys.imageio.plugins.webp.WebPImageReaderSpi().createReaderInstance(null); else { var l = ImageIO.getImageReaders(s); if (!l.hasNext()) throw new IOException("to nie jest obrazek"); r = l.next(); }
			try { r.setInput(s, true, true); int w = r.getWidth(0), h = r.getHeight(0); if (w < 1 || h < 1 || (long) w * h > 16_000_000L) throw new IOException("za duży obrazek"); BufferedImage i = r.read(0); return new Dane(i.getWidth(), i.getHeight(), i.getRGB(0, 0, i.getWidth(), i.getHeight(), null, 0, i.getWidth())); } finally { r.dispose(); }
		}
	}
	/** Zmniejsza tak, żeby dłuższy bok miał najwyżej maks pikseli. Każdy nowy piksel to średnia starych, z uwzględnieniem przezroczystości. */
	static Dane zmniejsz(Dane d, int maks) {
		if (Math.max(d.w, d.h) <= maks) return d; double q = Math.max(d.w, d.h) / (double) maks; int w = Math.max(1, (int) Math.round(d.w / q)), h = Math.max(1, (int) Math.round(d.h / q)); int[] p = new int[w * h];
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			int x0 = x * d.w / w, x1 = Math.max(x0 + 1, (x + 1) * d.w / w), y0 = y * d.h / h, y1 = Math.max(y0 + 1, (y + 1) * d.h / h); long a = 0, r = 0, g = 0, b = 0; int n = (x1 - x0) * (y1 - y0);
			for (int j = y0; j < y1; j++) for (int i = x0; i < x1; i++) { int k = d.p[j * d.w + i], z = k >>> 24; a += z; r += (long) (k >> 16 & 255) * z; g += (long) (k >> 8 & 255) * z; b += (long) (k & 255) * z; }
			p[y * w + x] = a == 0 ? 0 : (int) (a / n) << 24 | (int) (r / a) << 16 | (int) (g / a) << 8 | (int) (b / a);
		}
		return new Dane(w, h, p);
	}
	static Rys obraz(String rodzaj, Dane d) { Obraz o = new Obraz("wlasne/" + rodzaj + nr++, d.w, d.h); for (int y = 0; y < d.h; y++) for (int x = 0; x < d.w; x++) o.piksel(x, y, d.p[y * d.w + x]); o.wyslij(); return new Rys(o, d.w, d.h); }

	/** Kopiuje obrazek gracza do ustawień gry i zwraca nazwę kopii. */
	static String przyjmij(Path p, int maks) throws Exception { byte[] b = png(zmniejsz(wczytaj(Files.readAllBytes(p)), maks)); String n = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(b)).substring(0, 16) + ".png"; Files.createDirectories(FOLDER); Files.write(FOLDER.resolve(n), b); return n; }
	/** Wczytuje kopię po nazwie. null: nie ma takiej. */
	static Rys wlasny(String rodzaj, String nazwa, int maks) { if (!nazwa.matches("[0-9a-f]{16}\\.png")) return null; try { return obraz(rodzaj, zmniejsz(wczytaj(Files.readAllBytes(FOLDER.resolve(nazwa))), maks)); } catch (Exception e) { FHClient.LOG.warn("Nie wczytano obrazka {}", nazwa); return null; } }
}
