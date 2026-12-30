package app.fhclient;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import oshi.SystemInfo;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.hardware.PhysicalMemory;

/** Karta, procesor i RAM gracza. Czyta je ta sama biblioteka, której gra używa w raportach błędów. */
final class Sprzet {
	static volatile String gpu = "", cpu = "", ram = ""; private static boolean pytam;
	static void sprawdz(Minecraft mc) {
		if (pytam) return; pytam = true; String r = GL11.glGetString(GL11.GL_RENDERER); gpu = czysc(r == null ? "" : r.split("/")[0]);
		Thread w = new Thread(() -> {
			try {
				HardwareAbstractionLayer h = new SystemInfo().getHardware(); cpu = czysc(h.getProcessor().getProcessorIdentifier().getName().replaceAll("(?i)\\(r\\)|\\(tm\\)| cpu|@.*|\\d+(th|rd|nd) gen | \\d+-core processor", "")); long b = h.getMemory().getTotal(); String typ = ""; long hz = 0;
				for (PhysicalMemory m : h.getMemory().getPhysicalMemory()) { if (m.getMemoryType().matches("(?i)(lp)?ddr\\d.*")) typ = m.getMemoryType().toUpperCase(java.util.Locale.ROOT); hz = Math.max(hz, m.getClockSpeed()); }
				ram = Math.round(b / 1073741824.0 / 2) * 2 + " GB" + (typ.isEmpty() ? "" : " " + typ) + (hz > 1000 ? " " + Math.round(hz / 1e6) + " MHz" : "");
			} catch (Throwable e) { FHClient.LOG.info("Nie rozpoznano sprzętu: {}", e.toString()); if (ram.isEmpty()) ram = "?"; }
		}, "FH sprzęt"); w.setDaemon(true); w.start();
	}
	private static String czysc(String s) { return s.replaceAll("\\s+", " ").trim(); }
}
