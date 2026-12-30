package app.fhclient;

import static app.fhclient.Ustawienia.t;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Ranking FPS z podium. Wynik dodaje się dopiero po teście i po zgodzie gracza, a nick potwierdza Mojang. */
final class Ranking extends Okno {
	static final class Wpis { String nick = "", uuid = "", gpu = "", cpu = "", ram = "", mc = ""; int fps, zysk, najlepszy, minimum; }
	private static final class Lista { List<Wpis> lista = List.of(); }
	/** Drugi adres to ten sam ranking i te same dane, zanim główny zostanie opublikowany. */
	private static final String[] USLUGI = {"https://fhclient.netlify.app/ranking", "https://agent-6b3476551069194de5d296bc--fhclient.netlify.app/ranking"}; private static final HttpClient K = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	/** Tylko wyniki z obecnego testu. Dawne, z 12 chunków i różnych wersji gry, nie dają się z nimi porównać. */
	private static final String TEST = Sceny.MC_TESTU + "/8";
	private List<Wpis> l = List.of(); private String stan = t("Wczytuję", "Loading"); private long wczytano;
	Ranking(Screen wroc) { super(wroc, t("Ranking FPS", "FPS ranking"), Ikony.TROPHY); maksW = 1000; maksH = 500; wczytaj(); }
	private static HttpResponse<String> zapytaj(java.util.function.UnaryOperator<HttpRequest.Builder> p) throws Exception { HttpResponse<String> o = null; for (String u : USLUGI) { o = K.send(p.apply(HttpRequest.newBuilder(URI.create(u)).timeout(Duration.ofSeconds(20))).build(), HttpResponse.BodyHandlers.ofString()); if (o.statusCode() != 404 && o.statusCode() != 405) break; } return o; }
	private void wczytaj() {
		Modrinth.PRACA.execute(() -> { List<Wpis> n = List.of(); String s; try { HttpResponse<String> o = zapytaj(b -> b); if (o.statusCode() != 200) throw new java.io.IOException("" + o.statusCode()); n = new Gson().fromJson(o.body(), Lista.class).lista.stream().filter(p -> TEST.equals(p.mc)).toList(); s = n.isEmpty() ? t("Nikogo jeszcze nie ma. Zrób test i bądź pierwszy.", "Nobody here yet. Run the test and be first.") : ""; } catch (Exception e) { s = t("Ranking teraz nie odpowiada. Spróbuj za chwilę.", "The ranking is not responding. Try again soon."); } List<Wpis> w = n; String q = s; Minecraft.getInstance().execute(() -> { l = w; stan = q; wczytano = Zegar.ms(); }); });
	}
	/** Mojang potwierdza nick tak samo jak przy wejściu na serwer: gra zgłasza jednorazowy kod, a usługa pyta o niego Mojanga. Żadne hasło ani token tam nie trafia. */
	static void wyslij(Minecraft mc, Sceny.Wynik w, BiConsumer<Boolean, String> na) {
		Modrinth.PRACA.execute(() -> {
			try {
				String kod = new BigInteger(160, new SecureRandom()).toString(16); try { Glowa.sesja(mc).joinServer(mc.getUser().getProfileId(), mc.getUser().getAccessToken(), kod); } catch (Exception e) { na.accept(false, t("Mojang nie potwierdził konta. Uruchom grę z konta premium.", "Mojang could not confirm the account. Use a premium account.")); return; }
				JsonObject o = new JsonObject(); o.addProperty("nick", mc.getUser().getName()); o.addProperty("kod", kod); o.addProperty("fps", w.swiat()); o.addProperty("zysk", w.zyskSwiata()); o.addProperty("najlepszy", w.najlepszy); o.addProperty("minimum", w.minimum); o.addProperty("gpu", w.gpu); o.addProperty("cpu", w.cpu); o.addProperty("ram", w.ram); o.addProperty("mc", w.mc + "/" + w.chunki);
				HttpResponse<String> r = zapytaj(b -> b.header("Content-Type", "application/json").PUT(HttpRequest.BodyPublishers.ofString(o.toString())));
				if (r.statusCode() == 200) na.accept(true, ""); else { String b = ""; try { b = JsonParser.parseString(r.body()).getAsJsonObject().get("blad").getAsString(); } catch (RuntimeException e) { /* bez opisu */ } na.accept(false, b.isEmpty() ? t("Ranking nie przyjął wyniku, kod ", "The ranking rejected the result, code ") + r.statusCode() : b); }
			} catch (Exception e) { na.accept(false, t("Ranking teraz nie odpowiada. Spróbuj za chwilę.", "The ranking is not responding. Try again soon.")); }
		});
	}
	/** Dla testu w grze. */
	void pokaz(List<Wpis> x) { l = x; stan = ""; wczytano = Zegar.ms(); }

	private final Figurka[] postacie = new Figurka[3]; private static final int[] SREBRO = {0, 0xFFB4B4BD, 0xFF8B8B96};
	private static final java.util.regex.Pattern ZBEDNE = java.util.regex.Pattern.compile("NVIDIA (GeForce )?|AMD (Radeon )?|Intel\\(R\\) |Intel (Core )?|\\((TM|R)\\)|Core\\(TM\\) |Graphics$|\\d+-Core Processor|Processor$| ?@.*| \\d+ (MHz|MT/s)$", java.util.regex.Pattern.CASE_INSENSITIVE); private static final java.util.Map<String, String> KROTKO = new java.util.HashMap<>();
	/** „NVIDIA GeForce RTX 3060” to w tabeli po prostu „RTX 3060”. */
	static String krotko(String s) { return s == null || s.isBlank() ? "" : KROTKO.computeIfAbsent(s, k -> { String n = ZBEDNE.matcher(k).replaceAll("").replaceAll("\\s+", " ").trim(); return n.isEmpty() ? k : n; }); }
	@Override public void removed() { super.removed(); for (int i = 0; i < 3; i++) if (postacie[i] != null) { postacie[i].usun(); postacie[i] = null; } }

	/** Stopień podium z postacią. m: miejsce od zera. */
	private void stopien(int m, int kx, int kw, int wys, float cz) {
		Wpis p = m < l.size() ? l.get(m) : null; int dol = ty + th - 10; float e = Zegar.wyhamuj((cz - (2 - m) * .34f) / .6f); int kh = Math.round(wys * e), ky = dol - kh; if (kh < 14) return; boolean ja = p != null && p.nick.equalsIgnoreCase(minecraft.getUser().getName());
		int k = p == null ? 0xFF1C1C21 : m == 0 ? Ustawienia.akcent() : SREBRO[m], pis = p == null ? 0xFF8D8D97 : m == 0 && !Ustawienia.jasny(k) ? BIALY : CZARNY;
		int s = m == 0 ? 178 : 132, fw = m == 0 ? kw + 34 : kw, pw = fw * r.p, ph = s * r.p; if (postacie[m] == null || !postacie[m].pasuje(pw, ph)) { if (postacie[m] != null) postacie[m].usun(); postacie[m] = new Figurka("ranking/podium" + m, pw, ph); }
		float sk = Math.max(0, Math.min(1, (cz - .5f - (2 - m) * .36f) / .45f)); if (sk > 0) { Skiny.Skin z = p == null ? null : Skiny.gracza(p.uuid, p.nick); postacie[m].ubierz(z == null ? null : z.dane, z != null && z.smukly); int spada = Math.round((1 - sk) * (1 - sk) * -90); postacie[m].rysuj(r, kx + (kw - fw) / 2, ky - s + (m == 0 ? 17 : 9) + spada, p == null ? Figurka.STOI : new int[]{Figurka.WYGRANA, Figurka.MACHA, Figurka.STOI}[m], cz + m * 1.3f, new float[]{-.32f, -.5f, .42f}[m], m == 0 ? .78f : .9f, m == 0 && p != null); }
		r.g.fill(kx, ky, kx + kw, dol, k); r.g.fill(kx, ky, kx + kw, ky + 3, 0x66FFFFFF); r.g.fill(kx, dol - 4, kx + kw, dol, 0x33000000); if (kh < wys - 2) return;
		int y = ky + 14; Poza.start(r.g, kx + 9, y + 12, 2); r.tytul("" + (m + 1), 0, 0, pis); Poza.koniec(r.g); if (ja) { String t = t("Ty", "You"); int sz = r.szerG(t) + 10; r.prost(kx + kw - sz - 7, ky + 10, sz, 17, 3, CZARNY); r.gruby(t, kx + kw - sz - 2, ky + 19, BIALY); }
		if (p == null) { r.gruby(r.utnij(t("Wolne miejsce", "Free spot"), kw - 14, true), kx + 9, y + 42, pis); r.tekst(r.utnij(t("Zrób test i je zajmij", "Run the test and take it"), kw - 14, false), kx + 9, y + 58, pis); return; }
		r.gruby(r.utnij(p.nick, kw - 16, true), kx + 9, y + 42, pis); String f = "" + Math.round(p.fps * Zegar.wyhamuj((cz - .6f - (2 - m) * .34f) / .9f)); r.tytul(f, kx + 9, y + 60, pis); r.tekst("FPS", kx + 14 + r.f.width(Rys.t(f, "tytul", r.p)), y + 64, pis);
		String[][] c = {{Ikony.GRAPHICS_CARD, krotko(p.gpu)}, {Ikony.CPU, krotko(p.cpu)}, {Ikony.MEMORY, krotko(p.ram)}, {Ikony.CHART_LINE_UP, p.minimum <= 0 ? "" : t("najsłabszy 1%: ", "worst 1%: ") + p.minimum}}; int yy = y + 82; for (String[] q : c) { if (q[1] == null || q[1].isBlank() || yy > dol - 12) continue; r.ikona(q[0], kx + 15, yy, pis); r.tekst(r.utnij(q[1], kw - 36, false), kx + 27, yy, pis); yy += 15; }
	}
	@Override void rysuj() {
		if (l.isEmpty()) { srodek(stan, ty + 80, CICHY); guzik(Ikony.GAUGE, t("Zrób test FPS", "Run the FPS test"), tx + tw / 2 - 90, ty + 104, 180, 38, true, () -> minecraft.setScreen(new TestOkno(this))); return; }
		float cz = (Zegar.ms() - wczytano) / 1000f; int pw = Math.min(400, tw * 45 / 100), kw = (pw - 32) / 3, dol = ty + th - 10; r.ramka(tx, ty, pw, th, 12, 0xFF101013, RAMKA); r.wytnij(tx + 2, ty + 2, pw - 4, th - 4);
		// Snop światła i drobinki nad zwycięzcą.
		float sw = Zegar.wyhamuj((cz - 1) / .8f); for (int i = 0; i < 9; i++) { int q = 34 + i * 7; r.g.fill(tx + pw / 2 - q, ty + 2, tx + pw / 2 + q, dol, Math.round(5 * sw) << 24 | 0xFFFFFF); } for (int i = 0; i < 34; i++) { float v = (cz * (.1f + i % 5 * .03f) + i * .137f) % 1; int dx = tx + 14 + (i * 83) % (pw - 28), dy = Math.round(dol - 20 - v * (th - 40)); r.g.fill(dx, dy, dx + 2, dy + 2, (int) (110 * sw * (1 - v)) << 24 | 0xFFFFFF); }
		r.g.fill(tx + 2, dol, tx + pw - 2, ty + th - 2, 0xFF1D1D22); int wys = Math.min(170, th - 196); stopien(2, tx + 16 + 2 * kw, kw - 4, wys - 26, cz); stopien(1, tx + 12, kw - 4, wys - 12, cz); stopien(0, tx + 14 + kw, kw - 4, wys + 8, cz); r.koniecWycinka();
		// Od czwartego miejsca w dół: tabela.
		int lx = tx + pw + 14, lw = tw - pw - 14, txx = tx, tww = tw, ja = -1; for (int i = 0; i < l.size(); i++) if (l.get(i).nick.equalsIgnoreCase(minecraft.getUser().getName())) ja = i; int gy = ty;
		if (ja >= 0) { r.gruby(t("Twoje miejsce: ", "Your place: ") + (ja + 1), lx, ty + 9, BIALY); String s = ja == 0 ? t("Nikt nie ma więcej FPS", "Nobody has more FPS") : t("Do miejsca ", "To place ") + ja + t(" brakuje Ci ", " you need ") + (l.get(ja - 1).fps - l.get(ja).fps + 1) + " FPS"; r.tekst(s, lx + lw - r.szer(s) - 6, ty + 9, CICHY); gy += 24; }
		if (l.size() <= 3) { for (int i = 0; i < 3; i++) { int py = gy + i * 46; r.prost(lx, py, lw - 6, 40, 6, 0xFF141417); r.gruby("" + (i + 4), lx + 16, py + 20, 0xFF55555E); r.prost(lx + 36, py + 8, 24, 24, 3, 0xFF202025); r.prost(lx + 70, py + 16, lw / 3, 8, 3, 0xFF202025); } int y = akapit(t("Tu pojawią się miejsca od czwartego w dół. Pokaż klienta znajomym i sprawdźcie, kto ma więcej FPS.", "Places from the fourth down will show up here. Share the client with friends and see who has more FPS."), lx + 6, gy + 164, lw - 20, 3, CICHY); }
		else {
			tx = lx; tw = lw; int ly = lista(gy, ty + th - 46 - gy), i = 0, maks = Math.max(1, l.get(0).fps);
			for (Wpis p : l.subList(3, l.size())) {
				int m = i + 3; float e = Zegar.wyhamuj((cz - .25f - Math.min(i, 12) * .05f) / .4f); int py = ly + i++ * 46, ox = Math.round((1 - e) * 30); if (e <= 0) continue; boolean my = m == ja, nad = strefa(lx, py, lw - 8, 40, null); r.ramka(lx + ox, py, lw - 8, 40, 6, my || nad ? 0xFF26262B : KARTA, my ? Ustawienia.akcent() : RAMKA); int pas = Math.round((lw - 12) * p.fps / (float) maks * Zegar.wyhamuj((cz - .5f - Math.min(i, 12) * .05f) / .7f)); r.g.fill(lx + 2 + ox, py + 36, lx + 2 + ox + pas, py + 38, Ustawienia.akcent() & 0xFFFFFF | 0xB0000000);
				String n = "" + (m + 1); r.gruby(n, lx + ox + 18 - r.szerG(n) / 2, py + 19, 0xFFD6D6DB); Skiny.Skin z = Skiny.gracza(p.uuid, p.nick); r.g.fill(lx + ox + 35, py + 6, lx + ox + 61, py + 32, CZARNY); if (Skiny.gotowy(z)) for (int c = 8; c < 41; c += 32) z.o.o.rysuj(r.g, lx + ox + 36, py + 7, c * 3, 24, 24, 24, 192, 192, -1); else r.g.fill(lx + ox + 36, py + 7, lx + ox + 60, py + 31, 0xFF2A2A30);
				String f = "" + p.fps; int fw = r.f.width(Rys.t(f, "tytul", r.p)), wx = lx + lw - 20 - fw, sx = lx + 70 + (lw - 90) * 38 / 100; r.gruby(r.utnij(p.nick, sx - lx - 78, true), lx + ox + 70, py + 19, BIALY); r.tekst(r.utnij(krotko(p.gpu), wx - sx - 10, false), sx + ox, py + 13, BIALY); r.tekst(r.utnij(krotko(p.cpu) + ", " + krotko(p.ram), wx - sx - 10, false), sx + ox, py + 26, CICHY); r.tytul(f, wx + ox, py + 19, BIALY);
			}
			koniecListy(i * 46); tx = txx; tw = tww;
		}
		guzik(Ikony.GAUGE, t("Zrób test i dodaj swój wynik", "Run the test and add your result"), lx, ty + th - 38, lw - 6, 38, true, () -> minecraft.setScreen(new TestOkno(this)));
	}
}
