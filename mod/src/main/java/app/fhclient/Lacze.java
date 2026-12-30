package app.fhclient;

import static app.fhclient.Ustawienia.t;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Rozmowa z launcherem na tym samym komputerze: klawisz klipów i ich długość. Nagrywa launcher, a my mówimy mu tylko, kiedy gra działa i co wciśnięto. */
final class Lacze {
	private Lacze() { }
	private static final class Stan { boolean wl, dziala; int sek = 30, ile; String klawisz = "", blad = "", klip = ""; }
	private static volatile Stan stan; private static volatile long slychac; private static volatile String wiadomosc;
	static KeyMapping klawisz; private static String zgodny = ""; private static DatagramSocket s; private static InetAddress tu; private static int port, tik; private static String klucz = ""; private static boolean aktywne = true, pelny;

	static void start() {
		Path p = Modrinth.GRA.resolve("config/fhclient-lacze.json"); if (!Files.exists(p)) return;
		try { JsonObject o = new Gson().fromJson(Files.readString(p), JsonObject.class); port = o.get("port").getAsInt(); klucz = o.get("klucz").getAsString(); tu = InetAddress.getLoopbackAddress(); s = new DatagramSocket(0, tu); }
		catch (IOException | RuntimeException e) { FHClient.LOG.info("Bez łącza z launcherem: {}", e.toString()); s = null; return; }
		Thread w = new Thread(Lacze::sluchaj, "FH lacze"); w.setDaemon(true); w.start();
	}
	private static void sluchaj() {
		byte[] b = new byte[2000]; DatagramPacket d = new DatagramPacket(b, b.length); Gson g = new Gson();
		for (;;) try {
			d.setLength(b.length); s.receive(d); if (d.getPort() != port) continue; String x = new String(b, 0, d.getLength(), StandardCharsets.UTF_8); if (!klucz.equals(g.fromJson(x, JsonObject.class).get("klucz").getAsString())) continue;
			Stan n = g.fromJson(x, Stan.class); stan = n; slychac = System.currentTimeMillis();
			if (n.klip.equals("ok")) wiadomosc = t("Klip zapisany: ostatnie ", "Clip saved: last ") + n.ile + " s"; else if (n.klip.equals("nie")) wiadomosc = t("Klip się nie zapisał: ", "Clip not saved: ") + n.blad; else if (n.klip.equals("wylaczone")) wiadomosc = t("Klipy są wyłączone. Włączysz je w menu FH, strona Rozgrywka", "Clips are off. Turn them on in the FH menu, Gameplay page");
		} catch (IOException e) { try { Thread.sleep(1000); } catch (InterruptedException i) { return; } } catch (RuntimeException e) { /* obca albo uszkodzona wiadomość */ }
	}
	private static void wyslij(JsonObject o) { if (s == null) return; o.addProperty("klucz", klucz); byte[] b = o.toString().getBytes(StandardCharsets.UTF_8); try { s.send(new DatagramPacket(b, b.length, tu, port)); } catch (IOException e) { /* launcher zamknięty */ } }
	private static JsonObject co(String c) { JsonObject o = new JsonObject(); o.addProperty("co", c); return o; }

	static boolean jest() { return System.currentTimeMillis() - slychac < 5000; }
	static boolean wlaczone() { Stan x = stan; return jest() && x.wl; }
	static int sek() { Stan x = stan; return x == null ? 30 : x.sek; }
	static void wlacz(boolean b) { JsonObject o = co("ustaw"); o.addProperty("wl", b); wyslij(o); }
	private static final int[] DLUGOSCI = {15, 30, 60, 90, 120};
	static void dluzej(int k) { int i = 0; while (i < DLUGOSCI.length - 1 && DLUGOSCI[i] < sek()) i++; JsonObject o = co("ustaw"); o.addProperty("sek", DLUGOSCI[Math.floorMod(i + k, DLUGOSCI.length)]); wyslij(o); }
	static void klip(Minecraft mc) { if (jest()) wyslij(co("klip")); else powiedz(mc, t("Klipy działają, gdy otwarty jest launcher FH Client", "Clips need the FH Client launcher running")); }
	private static void powiedz(Minecraft mc, String x) { if (mc.player != null) mc.player.displayClientMessage(Component.literal(x), true); }

	static void tick(Minecraft mc) {
		String w = wiadomosc; if (w != null && mc.player != null) { wiadomosc = null; powiedz(mc, w); }
		while (klawisz.consumeClick()) klip(mc);
		if (s == null) return; var o = mc.getWindow(); boolean a = mc.isWindowActive(), p = o.isFullscreen();
		if (tik++ % 20 != 0 && a == aktywne && p == pelny) return; aktywne = a; pelny = p;
		JsonObject d = co("stan"); d.addProperty("pelny", p); d.addProperty("aktywne", a); d.addProperty("test", Sceny.trwa() || TestFps.chowaHud()); d.addProperty("x", o.getX()); d.addProperty("y", o.getY()); wyslij(d); uzgodnij();
	}
	/** Klawisz jest wspólny dla launchera i gry. Wygrywa ta strona, na której gracz go ostatnio zmienił. */
	private static void uzgodnij() {
		Stan x = stan; if (!jest() || x.klawisz.isEmpty()) return; String moj = klawisz.saveString();
		if (!zgodny.isEmpty() && !moj.equals(zgodny)) { zgodny = moj; JsonObject o = co("ustaw"); o.addProperty("klawisz", moj); wyslij(o); stan = null; slychac = 0; return; }
		if (!x.klawisz.equals(moj)) try { klawisz.setKey(InputConstants.getKey(x.klawisz)); KeyMapping.resetMapping(); } catch (IllegalArgumentException e) { return; } zgodny = klawisz.saveString();
	}
}
