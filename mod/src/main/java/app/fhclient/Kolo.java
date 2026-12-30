package app.fhclient;

import static app.fhclient.Ustawienia.t;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** Koło wiadomości: osiem własnych tekstów i poleceń pod jednym klawiszem. Wybierasz myszką albo cyfrą 1-8. */
final class Kolo extends Okno {
	static final int ILE = 8; private boolean edycja; private int nad = -1;
	Kolo(Screen wroc, boolean edycja) { super(wroc, t("Koło wiadomości", "Message wheel"), Ikony.CHAT_CIRCLE); this.edycja = edycja; maksW = 720; maksH = 330; }

	@Override boolean panel() { return edycja; }
	private static String[] teksty() { Ustawienia u = Ustawienia.u; if (u.kolo == null || u.kolo.length != ILE) u.kolo = new String[]{"gg", t("Cześć!", "Hi!"), "/spawn", "/home", t("Pomocy!", "Help!"), t("Dzięki", "Thanks"), t("Jestem tu: ", "I am here: ") + "{xyz}", ""}; for (int i = 0; i < ILE; i++) if (u.kolo[i] == null) u.kolo[i] = ""; return u.kolo; }

	static void wyslij(Minecraft mc, String s) {
		if (mc.player == null) return; s = s.replace("{xyz}", mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ()).replace("{hp}", String.valueOf(Math.round(mc.player.getHealth()))).strip(); if (s.isEmpty() || s.equals("/")) return; if (s.length() > 256) s = s.substring(0, 256);
		if (s.startsWith("/")) mc.player.connection.sendCommand(s.substring(1)); else mc.player.connection.sendChat(s);
	}
	private void wybierz(int i) { String s = teksty()[i]; if (s.isBlank()) { edycja = true; return; } minecraft.setScreen(null); wyslij(minecraft, s); }

	@Override void rysuj() {
		String[] l = teksty(); if (edycja) {
			int kw = (tw - 14) / 2; for (int i = 0; i < ILE; i++) { int k = i; tekst("k" + i, t("Miejsce ", "Slot ") + (i + 1), l[i], 200, tx + i % 2 * (kw + 14), ty + i / 2 * 50, kw, s -> l[k] = s); }
			r.tekst(t("Tekst z / na początku to polecenie. {xyz} wpisze Twoje współrzędne, a {hp} zdrowie.", "Text starting with / is a command. {xyz} becomes your coordinates and {hp} your health."), tx, ty + 214, CICHY); guzik(Ikony.CHECK, t("Gotowe", "Done"), tx + tw - 120, ty + th - 34, 120, 32, true, this::onClose); return;
		}
		r.g.fill(0, 0, r.w, r.h, 0xA0000000); int cx = r.w / 2, cy = r.h / 2 - 14, kw = Math.min(190, r.w / 4), kh = 42, rx = Math.min(250, r.w / 2 - kw / 2 - 10), ry = Math.min(150, r.h / 2 - 40); double dx = a - cx, dy = b - cy; nad = Math.hypot(dx, dy) < 34 ? -1 : (int) Math.floorMod(Math.round((Math.atan2(dy / ry, dx / rx) + Math.PI / 2) / (Math.PI / 4)), 8L);
		strefa(0, 0, r.w, r.h, () -> { if (nad >= 0) wybierz(nad); });
		for (int i = 0; i < ILE; i++) {
			double q = i * Math.PI / 4 - Math.PI / 2; int x = cx + (int) Math.round(Math.cos(q) * rx) - kw / 2, y = cy + (int) Math.round(Math.sin(q) * ry) - kh / 2; float m = ruch("k" + i, i == nad); boolean pusty = l[i].isBlank(); int g = Math.round(m * 4);
			r.ramka(x - g, y - g / 2, kw + 2 * g, kh + g, 10, Rys.miks(0xEE101012, 0xFFFFFFFF, m), Rys.miks(SZARY, BIALY, m)); r.gruby(String.valueOf(i + 1), x + 13, y + kh / 2, Rys.miks(CICHY, 0xFF6A6A74, m)); r.gruby(r.utnij(pusty ? t("Dodaj tekst", "Add text") : l[i], kw - 40, true), x + 28, y + kh / 2, Rys.miks(pusty ? CICHY : BIALY, CZARNY, m));
		}
		r.kolo(cx, cy, 30, SZARY); r.kolo(cx, cy, 28, 0xFF0C0C0E); r.ikona(Ikony.CHAT_CIRCLE, cx, cy, BIALY); guzik(Ikony.PENCIL_SIMPLE, t("Zmień teksty", "Edit texts"), cx - 70, Math.min(r.h - 48, cy + ry + 44), 140, 32, false, () -> edycja = true);
	}
	@Override boolean klawisz(int kod) { if (!edycja && kod >= GLFW.GLFW_KEY_1 && kod <= GLFW.GLFW_KEY_8) { wybierz(kod - GLFW.GLFW_KEY_1); return true; } return super.klawisz(kod); }
	@Override boolean znak(int c) { return edycja && super.znak(c); }
	@Override public void onClose() { Ustawienia.zapisz(); super.onClose(); }
}
