package app.fhclient;

/** Czas animacji. Nagrywanie filmu w testach może go przesuwać o równe kroki, dzięki czemu obraz jest płynny. */
final class Zegar {
	static long stale = -1;
	static long ms() { return stale >= 0 ? stale : System.nanoTime() / 1_000_000; }
	static float plynnie(float t) { t = Math.max(0, Math.min(1, t)); return t < .5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2; }
	static float wyhamuj(float t) { t = Math.max(0, Math.min(1, t)); return 1 - (1 - t) * (1 - t) * (1 - t); }
}
