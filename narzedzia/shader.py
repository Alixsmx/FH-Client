# Sprawdza zrzuty sceny "shader": na trawie i drzewach przy shaderze musi być zielono, a nie biało. python3 shader.py <zrzuty> <gra.log>
import sys, os, re
from PIL import Image

def zielone(p):
    m = Image.open(p).convert('RGB'); w, h = m.size; m = m.crop((w // 4, h // 2, w, h)).resize((160, 90)); b = m.tobytes()
    return sum(1 for i in range(0, len(b), 3) if b[i + 1] > b[i] + 4 and b[i + 1] > b[i + 2] + 12) / (len(b) // 3)

d = sys.argv[1]; pliki = sorted((os.path.join(d, n) for n in os.listdir(d) if n.endswith('.png')), key=os.path.getmtime)
nazwy = re.findall(r'FH-ZRZUT (\S+)', open(sys.argv[2], errors='replace').read()); zle = False
for n in ['bez-shadera', 'shader-slonce', 'po-shaderze']:
    if n not in nazwy or nazwy.index(n) >= len(pliki): print('ŹLE  brak zrzutu', n); zle = True; continue
    z = zielone(pliki[nazwy.index(n)]); ok = z > .35; zle |= not ok; print('OK ' if ok else 'ŹLE', n, round(z, 2))
sys.exit(1 if zle else 0)
