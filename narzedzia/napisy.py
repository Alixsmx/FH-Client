"""Napisy na ekran ładowania jako siatka znaków: gra nie ma wtedy jeszcze czcionek. Wynik wklejamy do Litery.java."""
import os, sys
from PIL import Image, ImageDraw, ImageFont
F = ImageFont.truetype(os.path.join(os.path.dirname(__file__), '../mod/src/main/resources/assets/fhclient/font/tytul.ttf'), 56, layout_engine=ImageFont.Layout.BASIC)
def bity(t):
    i = Image.new('L', (900, 90)); ImageDraw.Draw(i).text((0, 60), t, font=F, fill=255, anchor='ls'); p = i.load()
    w = [''.join('#' if p[x * 3 + 1, y * 3 + 1] > 127 else ' ' for x in range(290)) for y in range(30)]; w = [r for r in w if '#' in r]; k = max(len(r.rstrip()) for r in w); return [r[:k].ljust(k) for r in w]
if __name__ == '__main__':
    for t in sys.argv[1:]: print('\n'.join(bity(t)))
