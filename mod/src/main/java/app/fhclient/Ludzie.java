package app.fhclient;

import static app.fhclient.Ustawienia.t;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Kto jeszcze gra na FH Client: logo FH przy nicku, młoteczek u właściciela i znaczki z wydarzeń. Widzą je tylko gracze FH Client. */
public final class Ludzie {
	private Ludzie() { }
	private static final String[] USLUGI = {"https://fhclient.netlify.app/kody"}; private static final HttpClient SIEC = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	static final String[] ZNAKI = {Ikony.CROWN, Ikony.STAR, Ikony.HEART, Ikony.DIAMOND, Ikony.FIRE, Ikony.TROPHY}; private static final int[] KOLORY = {0xFFD23F, 0xFFF3A0, 0xFF5A7A, 0x5FE3FF, 0xFF8A3D, 0xFFC04D};
	private record Wpis(int znak, long kiedy) { }
	private static final Map<UUID, Wpis> ZNANI = new ConcurrentHashMap<>(); private static volatile boolean pyta; private static boolean ruszyl; private static int tik; private static long widziane;
	static volatile String klucz = ""; static volatile boolean wlasciciel; private static volatile JsonObject wydarzenie;

	static HttpResponse<String> zapytaj(String zapytanie, JsonObject o) throws Exception {
		HttpResponse<String> r = null; for (String u : USLUGI) { var b = HttpRequest.newBuilder(URI.create(u + zapytanie)).timeout(Duration.ofSeconds(20)); if (o != null) b.header("Content-Type", "application/json").PUT(HttpRequest.BodyPublishers.ofString(o.toString())); r = SIEC.send(b.build(), HttpResponse.BodyHandlers.ofString()); if (r.statusCode() != 404 && r.statusCode() != 405) break; } return r;
	}
	/** Mojang potwierdza nick tak samo jak przy wejściu na serwer. Żadne hasło ani token nie trafia do FH Client. */
	static JsonObject potwierdz(Minecraft mc, String co) throws Exception {
		String m = new BigInteger(160, new SecureRandom()).toString(16); Glowa.sesja(mc).joinServer(mc.getUser().getProfileId(), mc.getUser().getAccessToken(), m);
		JsonObject o = new JsonObject(); o.addProperty("co", co); o.addProperty("nick", mc.getUser().getName()); o.addProperty("mojang", m); return o;
	}
	static JsonObject moje(Minecraft mc, String co) { JsonObject o = new JsonObject(); o.addProperty("co", co); o.addProperty("uuid", mc.getUser().getProfileId().toString().replace("-", "")); o.addProperty("klucz", klucz); return o; }

	static void tick(Minecraft mc) {
		if (FHClient.PROBA) return; tik++; if (ban != null && !(mc.screen instanceof AlertScreen)) { zamknij(mc); return; }
		if (!ruszyl && mc.getOverlay() == null && mc.screen != null) { ruszyl = true; Modrinth.PRACA.execute(() -> { try { JsonObject o = potwierdz(mc, "start"); o.addProperty("gdzie", "gra"); o.addProperty("mc", Nazwy.wersja()); o.addProperty("fh", FabricLoader.getInstance().getModContainer("fhclient").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("")); przyjmij(mc, zapytaj("", o)); Runtime.getRuntime().addShutdownHook(new Thread(() -> { if (!klucz.isEmpty()) try { JsonObject k = moje(mc, "puls"); k.addProperty("koniec", true); SIEC.sendAsync(HttpRequest.newBuilder(URI.create(USLUGI[0])).header("Content-Type", "application/json").PUT(HttpRequest.BodyPublishers.ofString(k.toString())).build(), HttpResponse.BodyHandlers.discarding()).get(2, java.util.concurrent.TimeUnit.SECONDS); } catch (Exception e) { /* wpis i tak sam wygaśnie */ } }, "FH koniec")); } catch (Exception e) { FHClient.LOG.info("Bez usługi FH: {}", e.toString()); } }); }
		if (!klucz.isEmpty() && tik % 12000 == 0) Modrinth.PRACA.execute(() -> { try { przyjmij(mc, zapytaj("", moje(mc, "puls"))); } catch (Exception e) { FHClient.LOG.info("Puls: {}", e.toString()); } });
		if (mc.player == null || mc.getConnection() == null) return; JsonObject w = wydarzenie;
		if (w != null && w.get("id").getAsLong() != widziane) { widziane = w.get("id").getAsLong(); mc.gui.getChat().addMessage(Component.literal("[FH Client] ").append(Component.literal(w.get("tytul").getAsString()).withStyle(s -> s.withBold(true))).append(w.get("tekst").getAsString().isEmpty() ? "" : "\n" + w.get("tekst").getAsString())); }
		if (tik % 60 == 0 && !pyta && Ustawienia.u.znaczek && mc.getSingleplayerServer() == null) sprawdz(mc);
	}
	private static void przyjmij(Minecraft mc, HttpResponse<String> r) {
		if (r.statusCode() != 200) return; JsonObject d = JsonParser.parseString(r.body()).getAsJsonObject(); if (d.has("klucz")) { klucz = d.get("klucz").getAsString(); JsonObject k = moje(mc, "konto"); k.remove("co"); try { java.nio.file.Files.writeString(Modrinth.GRA.resolve("config/fhclient-konto.json"), k.toString()); } catch (java.io.IOException e) { FHClient.LOG.info("Nie zapisano konta: {}", e.toString()); } } wlasciciel = d.get("wlasciciel").getAsBoolean();
		JsonElement w = d.get("wydarzenie"), b = d.get("ban"); wydarzenie = w != null && w.isJsonObject() ? w.getAsJsonObject() : null; ban = b == null || b.isJsonNull() ? null : b.getAsString();
	}
	/** Pytamy tylko o graczy z listy tego serwera, najwyżej 60 naraz, i pamiętamy odpowiedź przez 5 minut. */
	private static void sprawdz(Minecraft mc) {
		long n = System.currentTimeMillis(); List<UUID> l = new ArrayList<>(); UUID ja = mc.player.getUUID(); for (PlayerInfo p : mc.getConnection().getOnlinePlayers()) { UUID u = Glowa.id(p); Wpis w = ZNANI.get(u); if (l.size() < 60 && u.version() == 4 && !u.equals(ja) && (w == null || n - w.kiedy > 300_000)) l.add(u); }
		if (l.isEmpty()) return; pyta = true; StringBuilder s = new StringBuilder("?u="); for (UUID u : l) s.append(u.toString().replace("-", "")).append(','); s.setLength(s.length() - 1);
		Modrinth.PRACA.execute(() -> { try { HttpResponse<String> r = zapytaj(s.toString(), null); JsonObject d = r.statusCode() == 200 ? JsonParser.parseString(r.body()).getAsJsonObject() : new JsonObject(); for (UUID u : l) { JsonElement z = d.get(u.toString().replace("-", "")); ZNANI.put(u, new Wpis(z == null ? -2 : z.getAsInt(), n)); } if (ZNANI.size() > 3000) ZNANI.clear(); } catch (Exception e) { for (UUID u : l) ZNANI.put(u, new Wpis(-2, n)); } finally { pyta = false; } });
	}
	/** Tylko do testów. */
	static void udawaj(UUID u, int znak) { ZNANI.put(u, new Wpis(znak, Long.MAX_VALUE / 2)); }

	/** Nick ze znaczkiem albo ten sam nick, gdy gracz nie używa FH Client. */
	static Component zeZnaczkiem(Minecraft mc, UUID u, Component nick) {
		if (!Ustawienia.u.znaczek || mc.player == null) return nick; Wpis w = ZNANI.get(u); int z = u.equals(mc.player.getUUID()) ? wlasciciel ? -1 : w == null ? 0 : w.znak : w == null ? -2 : w.znak; if (z < -1 || z > ZNAKI.length) return nick;
		int p = Math.max(1, Math.min(6, (int) Math.round((double) mc.getWindow().getGuiScale()))); var c = Component.empty().append(bialy(Rys.t("\ue000", "znak", p), 0xFFFFFF)); if (z != 0) c.append(bialy(Rys.t(z < 0 ? Ikony.HAMMER : ZNAKI[z - 1], "ikony", p), z < 0 ? 0xFF7847 : KOLORY[z - 1])); return c.append(" ").append(nick);
	}
	private static Component bialy(Component c, int kolor) { return c.copy().withStyle(s -> s.withColor(kolor)); }
	/** Nazwa nad głową. Woła ją tylko rysowanie, więc serwer i czat jej nie widzą. */
	public static Component nadGlowa(Entity e, Component n) { return n != null && e instanceof Player ? zeZnaczkiem(Minecraft.getInstance(), e.getUUID(), n) : n; }
	private static volatile String ban;
	/** Ban na FH Client daje właściciel za złamanie zasad. Gra pokazuje powód i się zamyka. */
	private static void zamknij(Minecraft mc) { if (mc.getOverlay() != null) return; if (mc.level != null && mc.getConnection() != null) mc.getConnection().getConnection().disconnect(Component.literal("FH Client: ban")); mc.setScreen(new AlertScreen(mc::stop, Component.literal(t("Masz bana na FH Client", "You are banned from FH Client")), Component.literal(ban + "\n\n" + t("Odwołasz się w tickecie na naszym Discordzie: ", "Appeal in a ticket on our Discord: ") + Pomoc.DISCORD), Component.literal(t("Zamknij grę", "Close the game")), false)); }
}
