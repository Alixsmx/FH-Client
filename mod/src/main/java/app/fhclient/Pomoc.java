package app.fhclient;

import static app.fhclient.Ustawienia.t;

import java.util.Locale;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Drobne wygody: powrót na serwer po rozłączeniu, odradzanie jednym ruchem, wołanie po nicku, przypomnienie o przerwie i link na Discorda. */
final class Pomoc {
	static final String DISCORD = "https://discord.gg/XzfYe2DfhC";
	private static ServerData serwer; private static Button powrot; private static Screen ekranPowrotu; private static long powrotO, graOd = System.currentTimeMillis(), wolano;

	/** Otwiera nasz serwer Discord w przeglądarce. Adres jest stały, więc nic obcego się tędy nie otworzy. */
	static void discord() {
		String s = System.getProperty("os.name").toLowerCase(Locale.ROOT); String[] p = s.contains("win") ? new String[]{"rundll32", "url.dll,FileProtocolHandler", DISCORD} : new String[]{s.contains("mac") ? "open" : "xdg-open", DISCORD};
		try { new ProcessBuilder(p).start(); } catch (Exception e) { FHClient.LOG.warn("Nie otwarto Discorda", e); Minecraft.getInstance().keyboardHandler.setClipboard(DISCORD); }
	}
	static Button przyciskDiscorda(int x, int y) { return Button.builder(Component.literal("Discord"), b -> discord()).bounds(x, y, 70, 20).build(); }

	static void start() {
		ClientReceiveMessageEvents.CHAT.register((m, podpisana, nadawca, typ, kiedy) -> { Minecraft mc = Minecraft.getInstance(); if (mc.player != null && podpisana != null && mc.player.getUUID().equals(podpisana.sender())) return; wolanie(mc, m); });
		ClientReceiveMessageEvents.GAME.register((m, pasek) -> { if (!pasek) wolanie(Minecraft.getInstance(), m); });
	}
	/** Ktoś napisał Twój nick: dźwięk, a gdy gra jest w tle, miga na pasku zadań. */
	private static void wolanie(Minecraft mc, Component m) {
		if (!Ustawienia.u.wolanie || mc.player == null) return; long n = System.currentTimeMillis(); String s = m.getString(), nick = mc.getUser().getName(); if (n - wolano < 3000 || !zawiera(s, nick) || s.startsWith("<" + nick + ">")) return; wolano = n;
		mc.player.playSound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, .7f, .8f); if (!mc.isWindowActive()) GLFW.glfwRequestWindowAttention(Ekran.uchwyt(mc));
	}
	/** Cały nick, a nie jego kawałek w innym słowie. */
	static boolean zawiera(String s, String nick) { s = s.toLowerCase(Locale.ROOT); nick = nick.toLowerCase(Locale.ROOT); for (int i = s.indexOf(nick); i >= 0; i = s.indexOf(nick, i + 1)) { int k = i + nick.length(); if ((i == 0 || !litera(s.charAt(i - 1))) && (k == s.length() || !litera(s.charAt(k)))) return true; } return false; }
	private static boolean litera(char c) { return Character.isLetterOrDigit(c) || c == '_'; }

	static void ekran(Minecraft mc, Screen e) {
		Ustawienia u = Ustawienia.u; if (e instanceof DeathScreen && u.odrodz && mc.level != null && !mc.level.getLevelData().isHardcore()) mc.execute(() -> { if (mc.screen == e && mc.player != null) { mc.player.respawn(); mc.setScreen(null); } });
		if (e instanceof DisconnectedScreen && serwer != null) { powrot = Button.builder(Component.literal(t("Wróć na serwer", "Reconnect")), b -> wracaj(mc)).bounds(e.width / 2 - 100, Math.min(e.height - 28, e.height / 2 + 84), 200, 20).build(); Screens.getButtons(e).add(powrot); if (ekranPowrotu != e) { ekranPowrotu = e; powrotO = u.wracaj ? System.currentTimeMillis() + 10000 : 0; } }
	}
	private static void wracaj(Minecraft mc) { ServerData s = serwer; powrotO = 0; ekranPowrotu = null; if (s != null) Nazwy.wroc(mc, s); }

	static void tick(Minecraft mc) {
		long n = System.currentTimeMillis(); if (mc.getCurrentServer() != null && mc.level != null) serwer = mc.getCurrentServer();
		if (mc.screen instanceof DisconnectedScreen && mc.screen == ekranPowrotu && powrotO > 0) { if (n >= powrotO) wracaj(mc); else powrot.setMessage(Component.literal(t("Wracam na serwer za ", "Reconnecting in ") + (powrotO - n + 999) / 1000 + " s")); }
		if (mc.level == null) graOd = n; int p = Ustawienia.u.przerwa; if (p > 0 && mc.player != null && n - graOd > p * 60000L) { graOd = n; mc.player.displayClientMessage(Component.literal(t("Grasz już " + p + " minut bez przerwy. Rozprostuj się na chwilę.", "You have played for " + p + " minutes. Take a short break.")), true); mc.player.playSound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, .5f, .6f); }
	}
}
