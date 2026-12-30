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
	private List<Wpis> l = List.of(); private String stan = t("Wczytuję", "Loading"); private long wczytano;
	Ranking(Screen wroc) { super(wroc, t("Ranking FPS", "FPS ranking"), Ikony.TROPHY); maksW = 860; maksH = 490; wczytaj(); }
	private static HttpResponse<String> zapytaj(java.util.function.UnaryOperator<HttpRequest.Builder> p) throws Exception { HttpResponse<String> o = null; for (String u : USLUGI) { o = K.send(p.apply(HttpRequest.newBuilder(URI.create(u)).timeout(Duration.ofSeconds(20))).build(), HttpResponse.BodyHandlers.ofString()); if (o.statusCode() != 404 && o.statusCode() != 405) break; } return o; }
	private void wczytaj() {
		Modrinth.PRACA.execute(() -> { List<Wpis> n = List.of(); String s; try { HttpResponse<String> o = zapytaj(b -> b); if (o.statusCode() != 200) throw new java.io.IOException("" + o.statusCode()); n = new Gson().fromJson(o.body(), Lista.class).lista; s = n.isEmpty() ? t("Nikogo jeszcze nie ma. Zrób test i bądź pierwszy.", "Nobody here yet. Run the test and be first.") : ""; } catch (Exception e) { s = t("Ranking teraz nie odpowiada. Spróbuj za chwilę.", "The ranking is not responding. Try again soon."); } List<Wpis> w = n; String q = s; Minecraft.getInstance().execute(() -> { l = w; stan = q; wczytano = Zegar.ms(); }); });
	}
	/** Mojang potwierdza nick tak samo jak przy wejściu na serwer: gra zgłasza jednorazowy kod, a usługa pyta o niego Mojanga. Żadne hasło ani token tam nie trafia. */
	static void wyslij(Minecraft mc, Sceny.Wynik w, BiConsumer<Boolean, String> na) {
		Modrinth.PRACA.execute(() -> {
			try {
				String kod = new BigInteger(160, new SecureRandom()).toString(16); try { Glowa.sesja(mc).joinServer(mc.getUser().getProfileId(), mc.getUser().getAccessToken(), kod); } catch (Exception e) { na.accept(false, t("Mojang nie potwierdził konta. Uruchom grę z konta premium.", "Mojang could not confirm the account. Use a premium account.")); return; }
				JsonObject o = new JsonObject(); o.addProperty("nick", mc.getUser().getName()); o.addProperty("kod", kod); o.addProperty("fps", w.swiat()); o.addProperty("zysk", w.zyskSwiata()); o.addProperty("najlepszy", w.najlepszy); o.addProperty("minimum", w.minimum); o.addProperty("gpu", w.gpu); o.addProperty("cpu", w.cpu); o.addProperty("ram", w.ram); o.addProperty("mc", w.mc);
				HttpResponse<String> r = zapytaj(b -> b.header("Content-Type", "application/json").PUT(HttpRequest.BodyPublishers.ofString(o.toString())));
				if (r.statusCode() == 200) na.accept(true, ""); else { String b = ""; try { b = JsonParser.parseString(r.body()).getAsJsonObject().get("blad").getAsString(); } catch (RuntimeException e) { /* bez opisu */ } na.accept(false, b.isEmpty() ? t("Ranking nie przyjął wyniku, kod ", "The ranking rejected the result, code ") + r.statusCode() : b); }
			} catch (Exception e) { na.accept(false, t("Ranking teraz nie odpowiada. Spróbuj za chwilę.", "The ranking is not responding. Try again soon.")); }
		});
	}
	/** Dla testu w grze. */
	void pokaz(List<Wpis> x) { l = x; stan = ""; wczytano = Zegar.ms(); }

	@Override void rysuj() {
		if (l.isEmpty()) { srodek(stan, ty + 80, CICHY); guzik(Ikony.GAUGE, t("Zrób test FPS", "Run the FPS test"), tx + tw / 2 - 90, ty + 104, 180, 38, true, () -> minecraft.setScreen(new TestOkno(this))); return; }
		float cz = (Zegar.ms() - wczytano) / 1000f; int pw = 330, dol = ty + th - 8; int[] kol = {1, 0, 2}, wy = {th * 36 / 100, th * 52 / 100, th * 25 / 100}; r.ramka(tx, ty, pw, th, 12, 0xFF101013, RAMKA);
		// Snop światła i drobinki nad zwycięzcą, potem trzy stopnie wyrastające jeden po drugim.
		float sw = Zegar.wyhamuj((cz - 1) / .8f); for (int i = 0; i < 9; i++) { int q = 34 + i * 6; r.g.fill(tx + pw / 2 - q, ty + 2, tx + pw / 2 + q, dol - wy[1], Math.round(5 * sw) << 24 | 0xFFFFFF); } for (int i = 0; i < 26; i++) { float v = (cz * (.12f + i % 5 * .03f) + i * .137f) % 1; int dx = tx + 20 + (i * 83) % (pw - 40), dy = Math.round(dol - 20 - v * (th - 40)); r.g.fill(dx, dy, dx + 2, dy + 2, (int) (110 * sw * (1 - v)) << 24 | 0xFFFFFF); }
		for (int i = 0; i < 3; i++) {
			int m = kol[i]; if (m >= l.size()) continue; Wpis p = l.get(m); float e = Zegar.wyhamuj((cz - (2 - m) * .32f) / .7f); int kw = 98, kx = tx + 10 + i * (kw + 8), kh = Math.round(wy[i] * e), ky = dol - kh, k = m == 0 ? BIALY : m == 1 ? 0xFFA9A9B2 : 0xFF6A6A74; if (kh < 8) continue; r.prost(kx, ky, kw, kh, 10, k); r.g.fill(kx, ky + 12, kx + kw, ky + 14, 0x22000000); String n = "" + (m + 1); if (kh > 50) { Poza.start(r.g, kx + kw / 2f - r.f.width(Rys.t(n, "tytul", r.p)), ky + 40, 2); r.tytul(n, 0, 0, CZARNY); Poza.koniec(r.g); }
			float po = Zegar.wyhamuj((cz - (2 - m) * .32f - .45f) / .5f); if (po <= 0) continue; int unos = m == 0 ? Math.round((float) Math.sin(cz * 2.2) * 2) : 0, gy = ky - 14 - Math.round(56 * po) + unos; r.prost(kx + kw / 2 - 17, gy, 34, 34, 8, 0xFF2A2A30); r.tytul(p.nick.isEmpty() ? "?" : p.nick.substring(0, 1).toUpperCase(), kx + kw / 2 - r.f.width(Rys.t(p.nick.substring(0, 1).toUpperCase(), "tytul", r.p)) / 2, gy + 17, BIALY); if (m == 0) r.ikona(Ikony.CROWN, kx + kw / 2, gy - 10, BIALY);
			String nk = r.utnij(p.nick, kw + 4, true); r.gruby(nk, kx + (kw - r.szerG(nk)) / 2, gy + 43, BIALY); String f = p.fps + " FPS"; r.tekst(f, kx + (kw - r.szer(f)) / 2, gy + 56, CICHY); 
		}
		int lx = tx + pw + 14, lw = tw - pw - 14, txx = tx, tww = tw; tx = lx; tw = lw; int ly = lista(ty, th - 48), i = 0; String ja = minecraft.getUser().getName();
		for (Wpis p : l) { int py = ly + i * 50, m = ++i; boolean my = p.nick.equalsIgnoreCase(ja); r.ramka(lx, py, lw - 8, 44, 8, my ? 0xFF2A2A30 : KARTA, my ? BIALY : RAMKA); String n = "" + m; r.prost(lx + 9, py + 9, 26, 26, 7, m == 1 ? BIALY : 0xFF2E2E34); r.gruby(n, lx + 22 - r.szerG(n) / 2, py + 22, m == 1 ? CZARNY : BIALY); r.gruby(r.utnij(p.nick, 170, true), lx + 46, py + 15, BIALY); r.tekst(r.utnij(p.gpu + ", " + p.cpu + ", " + p.ram, lw - 140, false), lx + 46, py + 30, CICHY); String f = "" + p.fps; int fw = r.f.width(Rys.t(f, "tytul", r.p)); r.tytul(f, lx + lw - 46 - fw, py + 22, BIALY); r.tekst("FPS", lx + lw - 40, py + 24, CICHY); }
		koniecListy(i * 50); tx = txx; tw = tww; guzik(Ikony.GAUGE, t("Zrób test i dodaj swój wynik", "Run the test and add your result"), lx, ty + th - 38, lw - 6, 38, true, () -> minecraft.setScreen(new TestOkno(this)));
	}
}
