package app.fhclient;

import java.util.HashMap;
import java.util.Map;

/** Krótkie opisy elementów HUD-u: id|po polsku|po angielsku. Launcher bierze stąd polskie (narzedzia/hud.py). */
final class Opisy {
	private static final String TEKST = """
		fps|Ile klatek na sekundę rysuje gra. Im więcej, tym płynniej.|Frames drawn per second. Higher means smoother.
		minfps|FPS w najgorszych momentach. Mała liczba oznacza przycięcia.|FPS at the worst moments. A low number means stutter.
		ping|Opóźnienie do serwera. Poniżej 60 ms gra się wygodnie.|Delay to the server. Under 60 ms feels good.
		xyz|Twoje miejsce w świecie: X, wysokość Y i Z.|Your place in the world: X, height Y and Z.
		kompas|Pasek ze stronami świata, który obraca się razem z Tobą.|A strip with directions that turns with you.
		kierunek|Strona świata, w którą patrzysz, i oś, wzdłuż której idziesz.|The direction you face and the axis you move along.
		nether|Przelicza Twoje miejsce na Nether i z powrotem. Pomaga łączyć portale.|Converts your place to the Nether and back. Helps link portals.
		chunk|Numer chunka, w którym stoisz.|The chunk you are standing in.
		nasycenie|Ukryte najedzenie. Dopóki jest powyżej zera, głód nie spada.|Hidden fullness. While above zero, hunger does not drop.
		poziom|Poziom doświadczenia i ile procent brakuje do następnego.|Experience level and progress to the next one.
		sesja|Ile grasz od włączenia gry.|How long you have played since launch.
		zegar|Prawdziwa godzina z komputera.|Real time from your computer.
		dzien|Który to dzień w tym świecie.|Which day it is in this world.
		predkosc|Jak szybko się poruszasz, w blokach na sekundę.|How fast you move, in blocks per second.
		ram|Ile pamięci zajmuje gra. Ciągle ponad 90%? Dodaj RAM w launcherze.|Memory used by the game. Always above 90%? Give it more RAM.
		serwer|Adres serwera, na którym grasz.|Address of the server you play on.
		biom|Nazwa biomu, w którym jesteś.|Name of the biome you are in.
		kat|Dokładny kąt patrzenia. Przydaje się przy budowaniu i perłach.|Exact view angle. Useful for building and pearls.
		blok|Nazwa bloku, na który patrzysz.|Name of the block you look at.
		swiatlo|Ile światła jest w miejscu, w którym stoisz.|Light level where you stand.
		gracze|Ilu graczy jest teraz na serwerze.|How many players are on the server.
		miejsce|Ile pustych pól zostało w ekwipunku.|Empty slots left in your inventory.
		data|Dzisiejsza data.|Today's date.
		postac|Twoja postać w 3D ze skinem, zbroją i ruchami.|Your 3D character with skin, armor and moves.
		efekty|Działające mikstury i ile czasu im zostało.|Active potion effects and their time left.
		zbroja|Zbroja i broń z ikonami. Kończąca się rzecz robi się czerwona.|Armor and weapon with icons. Worn out items turn red.
		zapasy|Totemy, jabłka, perły i strzały, które masz przy sobie.|Totems, apples, pearls and arrows you carry.
		klawisze|Podświetla klawisze, które wciskasz. Lubiane na nagraniach.|Lights up the keys you press. Popular on videos.
		cps|Kliknięcia na sekundę: lewy i prawy przycisk.|Clicks per second: left and right button.
		najcps|Twój najszybszy wynik kliknięć od włączenia gry.|Your fastest clicking since launch.
		celnosc|Jaka część uderzeń trafia w cel.|Share of swings that hit a target.
		combo|Ile ciosów z rzędu zadałeś, nie dostając żadnego.|Hits in a row without being hit back.
		zasieg|Z jakiej odległości trafił ostatni cios.|How far away your last hit landed.
		cios|Jak bardzo naładowany jest cios. Pełny zadaje najwięcej obrażeń.|How charged your attack is. Full charge deals the most.
		odnowienie|Kiedy znów użyjesz przedmiotu z ręki, np. perły albo tarczy.|When you can use the held item again.
		mapa|Mała mapa okolicy z Twoimi punktami. Dużą otwiera N.|Small map with your points. N opens the big one.
		punkt|Nazwa i odległość najbliższego punktu z mapy.|Name and distance of your nearest map point.
		smierc|Gdzie ostatnio zginąłeś, żeby wrócić po rzeczy.|Where you last died, so you can get your items.
		podniesione|Lista rzeczy, które właśnie podniosłeś.|List of items you just picked up.
		godzina|Godzina w świecie gry.|Time of day in the game world.
		noc|Ile minut zostało do zmroku albo do świtu.|Minutes left until night or morning.
		ksiezyc|Faza księżyca. W pełni pojawia się najwięcej szlamów na bagnach.|Moon phase. Full moon brings the most swamp slimes.
		pogoda|Czy pada, jest burza, czy czyste niebo.|Rain, thunder or clear sky.
		czasgry|Łączny czas spędzony w FH Client.|Total time spent in FH Client.
		stoper|Stoper włączany klawiszem. Klawisz ustawisz w sterowaniu.|Stopwatch with a key you set in controls.
		elytra|Prędkość lotu i ile wytrzyma elytra.|Flight speed and elytra durability.
		pion|Jak szybko lecisz w górę albo w dół.|How fast you go up or down.
		upadek|Z jakiej wysokości spadasz.|How far you are falling.
		narzedzie|Ostrzega, gdy narzędzie zaraz pęknie.|Warns when your tool is about to break.
		hp|Zdrowie podane liczbą.|Your health as a number.
		pancerz|Ile punktów ochrony daje zbroja. Najwięcej to 20.|Armor points. The maximum is 20.
		totemy|Ile totemów zużyłeś w tej sesji.|Totems you used this session.
		cel|Nazwa i odległość tego, na kogo patrzysz albo kogo uderzyłeś. Zdrowie tylko u mobów.|Name and distance of your target. Health for mobs only.
		walka|Ile trwa ta walka. Kończy się 6 sekund po ostatnim ciosie.|Length of this fight. Ends 6 seconds after the last hit.
		wymiana|Ile ciosów zadałeś i ile dostałeś w tej walce.|Hits you gave and took in this fight.
		przewaga|Pasek pokazuje, kto wygrywa wymianę ciosów. Powyżej 50% to Ty.|Shows who wins the trade. Above 50% it is you.
		rodzaj|Czy ostatni cios był krytyczny, z rozbiegu, pełny czy za słaby.|Whether the last hit was critical, sprinting, full or weak.
		ladunek|Jak naładowane są średnio Twoje ciosy. Mało? Klikasz za szybko.|Average charge of your hits. Low means you click too fast.
		krytyki|Jaka część ciosów to krytyki, czyli uderzenia w trakcie spadania.|Share of critical hits, landed while falling.
		rozbieg|Jaka część ciosów była z rozbiegu. Taki cios mocniej odrzuca.|Share of sprint hits. They knock back further.
		odstep|Ile czasu minęło między dwoma ostatnimi ciosami.|Time between your last two hits.
		zabici|Ilu graczy i mobów pokonałeś w tej sesji.|Players and mobs you beat this session.
		zgony|Ile razy zginąłeś w tej sesji.|Times you died this session.
		kd|Pokonani gracze podzieleni przez Twoje zgony.|Players beaten divided by your deaths.
		seria|Ilu przeciwników z rzędu pokonałeś bez śmierci.|Opponents beaten in a row without dying.
		tarcza|Czy tarcza jest gotowa i ile sekund jest wyłączona po toporze.|Whether your shield is ready or disabled by an axe.
		perly|Ile masz pereł i kiedy rzucisz następną.|Pearls left and when you can throw the next.
		jablka|Złote jabłka, a po plusie zaklęte.|Golden apples, enchanted ones after the plus.
		strzaly|Ile strzał masz w ekwipunku.|Arrows in your inventory.
		totemile|Ile totemów zostało. Ustaw ostrzeżenie poniżej 2.|Totems left. Set a warning below 2.
		mikstury|Ile mikstur leczenia zostało.|Healing potions left.
		strata|Ile serc straciłeś w tej walce.|Hearts lost in this fight.
		obrazenia|Ile zdrowia zabrał ostatni cios, który dostałeś.|Health taken by the last hit you received.
		zolte|Dodatkowe serca z jabłka albo totemu.|Extra hearts from an apple or totem.
		nietykalny|Przez pół sekundy po ciosie następny Ci nie zaszkodzi.|For half a second after a hit the next one does nothing.
		ocena|Po każdej walce dostajesz ocenę od S do D za wymianę, celność i ładowanie ciosów.|After each fight you get a grade from S to D.
		rada|Po walce podpowiada jedną rzecz, którą możesz poprawić.|After a fight it suggests one thing to improve.
		myszka|Kropka pokazuje, jak ruszasz myszką. Widać celowanie na nagraniach.|A dot shows how you move the mouse. Great for videos.
		wymiar|W jakim wymiarze jesteś.|Which dimension you are in.
		trudnosc|Poziom trudności świata.|World difficulty.
		tryb|Przetrwanie, kreatywny, przygoda albo widz.|Survival, creative, adventure or spectator.
		tps|Jak szybko działa serwer. 20 to maksimum, poniżej 15 widać lagi.|Server speed. 20 is the maximum, under 15 it lags.
		droga|Ile przeszedłeś od włączenia gry.|How far you travelled since launch.
		skoki|Ile razy skoczyłeś.|How many times you jumped.
		nadziemia|Jak wysoko jesteś nad ziemią.|How high above the ground you are.
		moby|Mówi, czy w tym miejscu mogą pojawić się potwory. Potrzebna jest pochodnia?|Tells if monsters can spawn here. Need a torch?
		bieg|Czy biegniesz, skradasz się, płyniesz czy lecisz.|Whether you sprint, sneak, swim or glide.
		tlen|Ile sekund możesz jeszcze nurkować.|Seconds of air you have left.
		region|Nazwa pliku z tą okolicą w folderze świata.|Name of the world file with this area.
		bezruchu|Ile stoisz bez ruchu. Serwery wyrzucają za AFK.|How long you stand still. Servers kick for AFK.
		spanie|Pojawia się, gdy można już położyć się do łóżka.|Appears when you can go to bed.
		wrece|Nazwa i liczba rzeczy, którą trzymasz.|Name and count of the held item.
		razem|Ile masz tej samej rzeczy w całym ekwipunku.|How many of the held item you have in total.
		trwalosc|Ile procent wytrzyma jeszcze przedmiot z ręki.|Durability of the held item in percent.
		uderzenia|Ile razy użyjesz jeszcze tego przedmiotu.|How many more times you can use this item.
		zaklecia|Lista zaklęć na przedmiocie w ręce.|Enchantments on the held item.
		jedzenie|Ile sztuk jedzenia masz przy sobie.|Food items you carry.
		glod|Głód podany liczbą. Najwięcej to 20.|Hunger as a number. The maximum is 20.
		budulec|Ile bloków do budowania masz razem.|Blocks you carry in total.
		rakiety|Ile rakiet do elytry zostało.|Elytra rockets left.
		cenne|Netheryt, diamenty, szmaragdy, złoto i żelazo z ikonami.|Netherite, diamonds, emeralds, gold and iron with icons.
		rece|Rzeczy z obu rąk z ikonami i trwałością.|Items in both hands with icons and durability.
		wykresfps|Rysuje FPS z ostatnich 12 sekund. Widać każde przycięcie.|Draws FPS from the last 12 seconds. Shows every stutter.
		wykresping|Rysuje ping z ostatnich 12 sekund.|Draws ping from the last 12 seconds.
		sredniefps|Średnia z ostatniej minuty, spokojniejsza niż zwykły licznik.|Average of the last minute, calmer than the normal counter.
		stabilnosc|Jak równo działa gra. Blisko 100% znaczy bez przycięć.|How steady the game runs. Near 100% means no stutter.
		klatka|Ile milisekund powstaje jedna klatka.|Milliseconds needed for one frame.
		procesor|Jak bardzo zajęty jest procesor całego komputera.|How busy your whole computer's processor is.
		bateria|Stan baterii laptopa. Na komputerze stacjonarnym się nie pokaże.|Laptop battery. Hidden on desktop computers.
		karta|Nazwa Twojej karty graficznej.|Name of your graphics card.
		rozdzielczosc|Wielkość okna gry w pikselach.|Game window size in pixels.
		postacie|Ile graczy, mobów i leżących rzeczy jest wczytanych.|Players, mobs and dropped items loaded.
		wersja|Wersja Minecrafta i FH Client.|Minecraft and FH Client version.
		ilemodow|Ile modów działa w tym profilu.|Mods running in this profile.
		wlasny1|Twój napis. {fps} albo {xyz} wstawia wartość innego elementu, | zaczyna nową linię, &a zmienia kolor.|Your text. {fps} inserts another element, | starts a new line, &a changes color.
		wlasny2|Drugi napis z tymi samymi wstawkami.|Second text with the same inserts.
		wlasny3|Trzeci napis, na przykład lista rzeczy do zrobienia.|Third text, for example a to-do list.
		odliczanie|Odlicza do wybranej godziny, na przykład do turnieju o 20:00.|Counts down to a time you pick, like an event at 20:00.
		przerwa|Co godzinę grania przypomina o chwili odpoczynku.|Reminds you to rest after every hour.
		dzisiaj|Ile grałeś dzisiaj.|How long you played today.
		passa|Ile dni z rzędu wchodzisz do gry.|How many days in a row you play.
		nick|Twój nick, przydatny na nagraniach.|Your name, handy on videos.
		obrazek|Twoje logo albo obrazek PNG na ekranie. Wybierz plik poniżej.|Your logo or PNG picture on screen. Pick a file below.
		""";
	private static final Map<String, String[]> OPISY = new HashMap<>();
	static { for (String l : TEKST.split("\n")) { String[] p = l.strip().split("\\|(?! )"); if (p.length >= 3) OPISY.put(p[0], p); } }
	static String opis(String id) { String[] p = OPISY.get(id); return p == null ? "" : Ustawienia.t(p[1], p[2]); }
}
