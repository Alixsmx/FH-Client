"""Czarno-białe tło z bloków w warstwach. Gra i launcher przesuwają każdą warstwę z inną prędkością, stąd głębia.
Warstwy są szare i półprzezroczyste, więc można je zabarwić na kolor menu. Szerokość 512, wzór zapętla się w poziomie."""
import math, os, random
from PIL import Image, ImageDraw
TU = os.path.join(os.path.dirname(__file__), '..'); M = TU + '/mod/src/main/resources/assets/fhclient/textures/tlo'; U = TU + '/launcher/ui/tlo'
os.makedirs(M, exist_ok=True); os.makedirs(U, exist_ok=True); W, H = 512, 256; random.seed(21)
def szum(x, okresy, f): return sum(math.sin(x / W * math.tau * n + q) / (i + 1.3) for i, (n, q) in enumerate(zip(okresy, f)))
def nowy(): i = Image.new('RGBA', (W, H)); return i, ImageDraw.Draw(i)
def zapisz(i, n):
    for k in (M, U): i.save(f'{k}/{n}.png', optimize=True)
def s(v, a=255): return (v, v, v, a)
def bok(d, x0, y0, x1, y1, k):
    """Prostokąt, który na brzegu obrazu przechodzi na drugą stronę."""
    for o in (-W, 0, W):
        if x1 + o >= 0 and x0 + o < W: d.rectangle((x0 + o, y0, x1 + o, y1), fill=k)

# Niebo: schodkowe pasy z ditheringiem, czerń u góry, jaśniejszy horyzont.
i, d = nowy(); px = i.load(); pasy = [6, 9, 13, 19, 27, 38, 52, 70, 90]
for x in range(0, W, 2):
    for y in range(0, H, 2):
        t = min(len(pasy) - 1.001, y / (H * .74) * (len(pasy) - 1)); n = int(t); k = pasy[n + (((x // 2 * 3 + y // 2 * 5) % 8) / 8 < (t - n) ** 1.5)]
        for a in (0, 1):
            for b in (0, 1): px[x + a, y + b] = s(k)
zapisz(i, 'niebo')
# Gwiazdy: część to krzyżyki, jak w pikselowych grach.
i, d = nowy()
for _ in range(230):
    x, y = random.randrange(W), int(random.random() ** 1.5 * H * .6); k = random.choice((120, 160, 210, 255)); d.point((x, y), fill=s(255, k))
    if random.random() < .07: [d.point(((x + a) % W, max(0, y + b)), fill=s(255, 90)) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
zapisz(i, 'gwiazdy')
# Księżyc z kraterami i poświatą ze schodków.
i = Image.new('RGBA', (96, 96)); d = ImageDraw.Draw(i)
for r, a in ((46, 10), (40, 14), (34, 20)): d.rectangle((48 - r, 48 - r + 6, 47 + r, 47 + r - 6), fill=s(255, a)); d.rectangle((48 - r + 6, 48 - r, 47 + r - 6, 47 + r), fill=s(255, a))
d.rectangle((26, 26, 69, 69), fill=s(236)); d.rectangle((26, 62, 69, 69), fill=s(205)); d.rectangle((62, 26, 69, 69), fill=s(205))
for x, y, w in ((32, 34, 10), (50, 30, 6), (46, 46, 12), (32, 54, 6), (60, 56, 6), (58, 40, 4)): d.rectangle((x, y, x + w - 1, y + w - 1), fill=s(196)); d.rectangle((x, y, x + w - 1, y + 1), fill=s(172))
zapisz(i, 'ksiezyc')
# Chmury: płaskie płyty jak w grze.
i, d = nowy()
for _ in range(9):
    x, y, w = random.randrange(W), random.randrange(26, 120) // 4 * 4, random.randrange(40, 110) // 4 * 4
    for q in range(random.randrange(2, 5)): a = random.randrange(-20, 28) // 4 * 4; bok(d, x + a, y + q * 4, x + a + w - q * 8, y + q * 4 + 3, s(255, 26))
    bok(d, x, y + 4, x + w, y + 7, s(255, 38))
zapisz(i, 'chmury')

def teren(nazwa, y0, roz, okresy, krok, gora, srodek, dol, snieg=0, las=0, trawa=False):
    """Wzgórza ze słupków bloków: jasna krawędź u góry, cień z prawej, faktura w środku."""
    i, d = nowy(); f = [random.random() * 9 for _ in okresy]; wys = [int((y0 - roz * szum(x, okresy, f)) / krok) * krok for x in range(0, W, krok)]; n = len(wys)
    for k, y in enumerate(wys):
        x = k * krok; prawy, lewy = wys[(k + 1) % n], wys[k - 1]; cien = max(0, min(26, (y - prawy) // 2)); swiatlo = max(0, min(18, (lewy - y) // 2))
        for b in range(y, H, krok):
            g = (b - y) / max(1, H - y); v = srodek + (dol - srodek) * g + random.randrange(-3, 4) + (swiatlo if b - y < 16 else 0) - (cien // 2 if b - y < 24 else 0); d.rectangle((x, b, x + krok - 1, b + krok - 1), fill=s(int(max(2, min(255, v)))))
        d.rectangle((x, y, x + krok - 1, y + max(1, krok // 4)), fill=s(gora))
        if snieg and y < snieg:
            for b in range(y, min(snieg, y + 40), krok):
                if b == y or random.random() < 1 - (b - y) / 44: d.rectangle((x, b, x + krok - 1, b + krok - 1), fill=s(min(255, gora + 34 - (b - y) // 2)))
        if trawa and random.random() < .5: d.rectangle((x + krok // 4, y - 3, x + krok // 4 + 1, y), fill=s(gora)); d.rectangle((x + krok // 2 + 1, y - 2, x + krok // 2 + 2, y), fill=s(srodek + 14))
    k = 0
    while las and k < n:
        if random.random() < .62:
            w = random.randrange(int(las * .6), las); x, y = k * krok + krok // 2, wys[k] + 2; j, c = srodek + 12, max(3, srodek - 8); bok(d, x - 1, y - w // 3, x + 1, y, s(c))
            p = max(3, w // 7)
            for q in range(p):
                sz = max(1, round((p - q) * w * .3 / p)); yy = y - w // 4 - (q + 1) * (w * 3 // 4) // p; hh = (w * 3 // 4) // p; bok(d, x - sz, yy + hh // 2, x + sz, yy + hh, s(c)); bok(d, x - max(1, sz - 2), yy, x + max(1, sz - 2), yy + hh // 2, s(j if q % 2 else (j + c) // 2)); bok(d, x - sz, yy + hh // 2, x - sz + 1, yy + hh // 2, s(gora))
            k += max(1, w // (krok * 3))
        k += 1
    return i, d, wys
zapisz(teren('gory', 128, 34, (2, 5, 9, 17), 4, 128, 84, 66, snieg=112)[0], 'gory')
zapisz(teren('wzgorza', 158, 17, (3, 7, 13), 4, 82, 54, 40, las=20)[0], 'wzgorza')
zapisz(teren('las', 186, 11, (4, 9, 15), 4, 58, 32, 20, las=46)[0], 'las')

# Najbliższa warstwa: ziemia z domkiem, ogniskiem i płotem. Światła rysuje program, bo migoczą.
i, d, wys = teren('ziemia', 226, 6, (2, 5), 8, 74, 20, 8, las=0, trawa=True); X, y = 312, min(wys[312 // 8:392 // 8]); y = y // 8 * 8
for b in range(X - 8, X + 88, 8): d.rectangle((b, y, b + 7, H), fill=s(18)); d.rectangle((b, y, b + 7, y + 2), fill=s(74))
def blok(x, yy, w, h, k, jasny): d.rectangle((x, yy, x + w - 1, yy + h - 1), fill=s(k)); d.rectangle((x, yy, x + w - 1, yy), fill=s(jasny))
for b in range(5): blok(X + 8, y - 8 - b * 8, 64, 8, 34 if b % 2 else 30, 44)
for b in range(5): d.rectangle((X + 8, y - 40 + b * 8, X + 11, y - 33 + b * 8), fill=s(52)); d.rectangle((X + 68, y - 40 + b * 8, X + 71, y - 33 + b * 8), fill=s(24))
for q in range(5): blok(X + q * 8, y - 48 - q * 6, 80 - q * 16, 6, 46 - q * 2, 88)
blok(X + 54, y - 76, 8, 24, 40, 88); d.rectangle((X + 20, y - 30, X + 33, y - 17), fill=s(12)); d.rectangle((X + 44, y - 22, X + 57, y - 1), fill=s(14)); d.rectangle((X + 44, y - 22, X + 57, y - 21), fill=s(60))
for q in range(7): bx = X - 70 + q * 9; d.rectangle((bx, wys[bx // 8] - 11, bx + 2, wys[bx // 8]), fill=s(48)); d.rectangle((bx, wys[bx // 8] - 8, bx + 9, wys[bx // 8] - 7), fill=s(40))
for dx, w in ((40, 74), (118, 58), (196, 90), (452, 82)):
    yy = wys[dx // 8] + 2; d.rectangle((dx - 2, yy - w // 4, dx + 2, yy), fill=s(14)); p = w // 8
    for q in range(p): sz = max(2, round((p - q) * w * .27 / p)); a = yy - w // 5 - (q + 1) * (w * 4 // 5) // p; hh = (w * 4 // 5) // p; d.rectangle((dx - sz, a + hh // 2, dx + sz, a + hh), fill=s(11)); d.rectangle((dx - max(1, sz - 3), a, dx + max(1, sz - 3), a + hh // 2), fill=s(17)); d.rectangle((dx - sz, a + hh // 2, dx - sz + 2, a + hh // 2), fill=s(60))
zapisz(i, 'ziemia'); print('okno', X + 20, y - 30, 'drzwi', X + 44, y - 22, 'komin', X + 54, y - 76)
# Winieta: ciemne brzegi, żeby przyciski były czytelne.
i = Image.new('RGBA', (128, 128)); px = i.load()
for x in range(128):
    for yy in range(128): r = math.hypot((x - 63.5) / 63.5, (yy - 63.5) / 63.5); px[x, yy] = (0, 0, 0, int(max(0, min(1, (r - .55) / .85)) ** 1.3 * 200))
zapisz(i, 'winieta')
