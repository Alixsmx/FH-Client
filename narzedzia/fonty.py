"""Składa czcionki FH Client: tekst (Onest, OFL), nagłówki (Anybody, OFL), ikony (Phosphor, MIT) i zaokrąglone rogi do menu w grze.
Użycie: python3 narzedzia/fonty.py <folder z node_modules pakietów @fontsource-variable/onest i @phosphor-icons/web>"""
import json, math, os, sys, tempfile
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer
from fontTools.merge import Merger
from fontTools.subset import Subsetter, Options
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen
S, TU = sys.argv[1], os.path.join(os.path.dirname(__file__), '..'); M, U = TU + '/mod/src/main/resources/assets/fhclient/font', TU + '/launcher/ui'
os.makedirs(M, exist_ok=True); T = tempfile.mkdtemp()
ZNAKI = set(range(32, 127)) | set(map(ord, 'ąćęłńóśźżĄĆĘŁŃÓŚŹŻ°%–„”…×±')) | {0xA0}

def tnij(f, znaki):
    o = Options(); o.layout_features = ['kern', 'tnum']; o.hinting = False; o.name_IDs = [1, 2, 13]; s = Subsetter(o); s.populate(unicodes=znaki); s.subset(f); return f
def onest(waga):
    p = []
    for z in ('latin', 'latin-ext'):
        f = TTFont(f'{S}/@fontsource-variable/onest/files/onest-{z}-wght-normal.woff2'); f.flavor = None; f = tnij(instancer.instantiateVariableFont(f, {'wght': waga}), ZNAKI); n = f'{T}/{z}{waga}.ttf'; f.save(n); p.append(n)
    f = Merger().merge(p); return f
def gui(f, nazwa, rozmiar):
    f.flavor = None; f.save(f'{M}/{nazwa}.ttf')
    # Osobny opis dla każdej skali ekranu: litery trafiają piksel w piksel, więc są ostre na 1080p, 1440p i 4K.
    for p in range(1, 7): json.dump({'providers': [{'type': 'ttf', 'file': f'fhclient:{nazwa}.ttf', 'size': rozmiar, 'oversample': p}] + ([{'type': 'reference', 'id': 'minecraft:default'}] if nazwa not in ('ikony', 'rogi') else [])}, open(f'{M}/{nazwa}{p}.json', 'w'))
gui(onest(500), 'tekst', 9.0); gui(onest(700), 'gruby', 9.0)
a = instancer.instantiateVariableFont(TTFont(U + '/anybody.ttf'), {'wght': 850, 'wdth': 84}); gui(tnij(a, ZNAKI), 'tytul', 20.0)

NAZWY = '''gauge wifi-high map-pin compass timer clock sun person-simple-run memory hard-drives tree angle cube lightbulb users backpack calendar-blank person flask shield package keyboard mouse-simple
lightning ruler sword hourglass-medium magnifying-glass gear-six plus minus x check arrows-out-cardinal palette crosshair game-controller rocket-launch barbell squares-four arrow-counter-clockwise eye-slash
caret-left caret-right play trash folder-simple arrows-clockwise upload-simple download-simple image copy puzzle-piece camera sliders-horizontal layout sparkle align-center-horizontal'''.split()
sel = json.load(open(f'{S}/@phosphor-icons/web/src/fill/selection.json')); kod = {}
for i in sel['icons']:
    for n in i['properties']['name'].split(','): kod[n.strip().removesuffix('-fill')] = i['properties']['code']
brak = [n for n in NAZWY if n not in kod]; assert not brak, brak
ik = tnij(TTFont(f'{S}/@phosphor-icons/web/src/fill/Phosphor-Fill.ttf'), {kod[n] for n in NAZWY}); gui(ik, 'ikony', 14.0); ik.flavor = 'woff2'; ik.save(U + '/ikony.woff2')
for z in ('latin', 'latin-ext'): open(f'{U}/onest-{z}.woff2', 'wb').write(open(f'{S}/@fontsource-variable/onest/files/onest-{z}-wght-normal.woff2', 'rb').read())
stare = open(U + '/ikony.js').read(); znak = stare[stare.index('const ZNAK'):]
open(U + '/ikony.js', 'w').write('// Ikony: Phosphor (MIT, https://phosphoricons.com). Plik tworzy narzedzia/fonty.py\nconst IKONY = ' + json.dumps({n: chr(kod[n]) for n in NAZWY}, indent=0) + ';\n' + znak)
open(TU + '/mod/src/main/java/app/fhclient/Ikony.java', 'w').write('package app.fhclient;\n\n/** Znaki z czcionki ikon Phosphor (MIT). Plik tworzy narzedzia/fonty.py. */\nfinal class Ikony {\n' + ''.join(f'\tstatic final String {n.upper().replace("-", "_")} = "\\u{kod[n]:04x}";\n' for n in NAZWY) + '}\n')

# Rogi: ćwiartki koła o promieniu 1-24. Znak = E000 + promień * 4 + róg (0 lewy górny, 1 prawy górny, 2 lewy dolny, 3 prawy dolny).
fb = FontBuilder(1000, isTTF=True); g, cm, hm = {'.notdef': TTGlyphPen(None).glyph()}, {}, {'.notdef': (0, 0)}
for r in range(1, 25):
    R = r * 100
    for k in range(4):
        P = [(R * math.sin(t / 24 * math.pi / 2), R * math.cos(t / 24 * math.pi / 2)) for t in range(25)]  # prawy górny, środek w (0,0)
        P = [(0, 0)] + P; P = {1: P, 0: [(R - x, y) for x, y in P], 3: [(x, R - y) for x, y in P], 2: [(R - x, R - y) for x, y in P]}[k]
        pen = TTGlyphPen(None); pen.moveTo(tuple(map(round, P[0]))); [pen.lineTo(tuple(map(round, q))) for q in P[1:]]; pen.closePath(); n = f'r{r}_{k}'; g[n] = pen.glyph(); cm[0xE000 + r * 4 + k] = n; hm[n] = (R, 0)
fb.setupGlyphOrder(list(g)); fb.setupCharacterMap(cm); fb.setupGlyf(g); fb.setupHorizontalMetrics(hm); fb.setupHorizontalHeader(ascent=1000, descent=0); fb.setupNameTable({'familyName': 'FH Rogi', 'styleName': 'Regular'}); fb.setupOS2(); fb.setupPost()
gui(fb.font, 'rogi', 10.0)
