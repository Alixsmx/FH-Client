package app.fhclient;

import java.lang.management.ManagementFactory;
import oshi.SystemInfo;
import oshi.hardware.PowerSource;

/** Obciążenie procesora i bateria. Czytamy je w tle i tylko wtedy, gdy któryś element HUD-u o to pyta. */
final class Komputer {
	private static volatile long pytano; private static volatile int cpu = -1, bateria = -1; private static volatile boolean laduje; private static Thread w;
	private static void pytaj() {
		pytano = System.currentTimeMillis(); if (w != null && w.isAlive()) return;
		w = new Thread(() -> {
			long kiedyBateria = 0;
			while (System.currentTimeMillis() - pytano < 10_000) {
				try {
					if (ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean o) { double c = o.getCpuLoad(); if (c >= 0) cpu = (int) Math.round(c * 100); }
					if (System.currentTimeMillis() - kiedyBateria > 30_000) { kiedyBateria = System.currentTimeMillis(); int n = -1; for (PowerSource p : new SystemInfo().getHardware().getPowerSources()) if (p.getMaxCapacity() > 1) { n = (int) Math.round(p.getRemainingCapacityPercent() * 100); laduje = p.isPowerOnLine(); } bateria = n; }
					Thread.sleep(1000);
				} catch (InterruptedException e) { return; } catch (Throwable e) { FHClient.LOG.info("Stan komputera: {}", e.toString()); return; }
			}
		}, "FH komputer"); w.setDaemon(true); w.setPriority(Thread.MIN_PRIORITY); w.start();
	}
	static int cpu() { pytaj(); return cpu; }
	/** Procent baterii albo -1, gdy komputer jej nie ma. */
	static int bateria() { pytaj(); return bateria; }
	static boolean laduje() { return laduje; }
}
