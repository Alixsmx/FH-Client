package app.fhclient;

/** Pamięta, czy w tej klatce coś świeciło. */
public final class Obrys {
	private static boolean jest;
	public static void jest() { jest = true; }
	public static boolean byl() { boolean b = jest; jest = false; return b; }
}
