"""Ciemne tekstury interfejsu gry i panorama z bloków. Zmieniają wygląd wszystkich menu Minecrafta bez ruszania ich kodu."""
import json, os, random, math
from PIL import Image, ImageDraw
A = os.path.join(os.path.dirname(__file__), '../mod/src/main/resources/assets/minecraft/textures/gui'); W = A + '/sprites/widget'
os.makedirs(W, exist_ok=True); os.makedirs(A + '/title/background', exist_ok=True)
def h(c, a=255): return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (a,)
def ramka(nazwa, w, hh, tlo, rama, jasny=None, ciemny=None, alfa=255, skala=True):
    """Prostokąt w ramce grubości jednego piksela, ze ściętymi rogami."""
    i = Image.new('RGBA', (w, hh)); d = ImageDraw.Draw(i); d.rectangle((1, 0, w - 2, hh - 1), fill=h(rama)); d.rectangle((0, 1, w - 1, hh - 2), fill=h(rama)); d.rectangle((1, 1, w - 2, hh - 2), fill=h(tlo, alfa))
    for p in ((1, 1), (w - 2, 1), (1, hh - 2), (w - 2, hh - 2)): i.putpixel(p, h(rama))
    if jasny: d.line((2, 1, w - 3, 1), fill=h(jasny))
    if ciemny: d.line((2, hh - 2, w - 3, hh - 2), fill=h(ciemny))
    i.save(f'{W}/{nazwa}.png')
    if skala: json.dump({'gui': {'scaling': {'type': 'nine_slice', 'width': w, 'height': hh, 'border': 3}}}, open(f'{W}/{nazwa}.png.mcmeta', 'w'))
ramka('button', 200, 20, '#17171a', '#5d5d68', '#26262b', '#0b0b0d'); ramka('button_highlighted', 200, 20, '#2a2a30', '#ffffff', '#3b3b43', '#1a1a1e'); ramka('button_disabled', 200, 20, '#101012', '#2b2b31')
ramka('slider', 200, 20, '#0d0d0f', '#45454e'); ramka('slider_highlighted', 200, 20, '#0d0d0f', '#ffffff'); ramka('slider_handle', 8, 20, '#8b8b96', '#d8d8de', '#b9b9c2', '#5d5d68'); ramka('slider_handle_highlighted', 8, 20, '#ffffff', '#ffffff')
ramka('text_field', 200, 20, '#08080a', '#5d5d68'); ramka('text_field_highlighted', 200, 20, '#08080a', '#ffffff')
def plytka(sciezka, w, hh, f):
    i = Image.new('RGBA', (w, hh)); [i.putpixel((x, y), f(x, y)) for x in range(w) for y in range(hh)]; i.save(f'{A}/{sciezka}.png')
for n, a in (('menu_background', 150), ('inworld_menu_background', 140), ('menu_list_background', 120), ('inworld_menu_list_background', 110)): plytka(n, 16, 16, lambda x, y: (10, 10, 12, a))
for n in ('header_separator', 'inworld_header_separator'): plytka(n, 32, 2, lambda x, y: (255, 255, 255, 46 if y else 0))
for n in ('footer_separator', 'inworld_footer_separator'): plytka(n, 32, 2, lambda x, y: (255, 255, 255, 0 if y else 46))

# Panorama: cztery ściany łączą się w jeden krąg, bo wszystkie fale mają okres równy pełnemu obwodowi.
N = 256; random.seed(7); O = N * 4; img = Image.new('RGB', (O, N)); px = img.load(); niebo = ['#0b0a1a', '#141230', '#241a48', '#40265c', '#6b3566', '#a34e5e', '#d97a55', '#f2ab66']
rgb = [h(c)[:3] for c in niebo]
for x in range(0, O, 2):
    for y in range(0, N, 2):
        t = min(6.999, max(0, (y - 6) / (N * .56) * 7)); i = int(t); k = rgb[i + (random.random() < (t - i) ** 1.6)]
        for a in (0, 1):
            for b in (0, 1): px[x + a, y + b] = k
d = ImageDraw.Draw(img)
for _ in range(420): x, y = random.randrange(O), int(random.random() ** 1.7 * N * .42); d.point((x, y), fill=(255, 255, 255) if random.random() < .4 else (170, 165, 200))
d.rectangle((150, 92, 173, 115), fill=(255, 240, 205))
def gora(y0, roz, okresy, kolor, jasny, krok, lasy=False):
    f = [random.random() * 9 for _ in okresy]
    for x in range(0, O, krok):
        y = int((y0 - roz * sum(math.sin(x / O * math.tau * n + q) / (i + 1.4) for i, (n, q) in enumerate(zip(okresy, f)))) / 4) * 4; d.rectangle((x, y, x + krok - 1, N), fill=kolor); d.rectangle((x, y, x + krok - 1, y + 1), fill=jasny)
        if lasy and random.random() < .5:
            t = random.randrange(12, 26); c = x + krok // 2; d.rectangle((c - 1, y - t, c + 1, y), fill=kolor)
            for q in range(4): d.rectangle((c - 9 + q * 2, y - t + 3 - q * 5, c + 9 - q * 2, y - t + 8 - q * 5), fill=kolor)
gora(N * .56, 20, (3, 7, 13), h('#5b3358')[:3], h('#8a4a63')[:3], 4); gora(N * .64, 13, (4, 9, 17), h('#3a2244')[:3], h('#5a3355')[:3], 4); gora(N * .73, 8, (5, 11, 23), h('#1c1226')[:3], h('#33203f')[:3], 8, True); gora(N * .86, 5, (6, 15), h('#100a16')[:3], h('#ff7847')[:3], 8)
for i in range(4): img.crop((i * N, 0, i * N + N, N)).resize((512, 512), 0).save(f'{A}/title/background/panorama_{i}.png', optimize=True)
Image.new('RGB', (512, 512), rgb[0]).save(f'{A}/title/background/panorama_4.png'); Image.new('RGB', (512, 512), (16, 10, 22)).save(f'{A}/title/background/panorama_5.png')
