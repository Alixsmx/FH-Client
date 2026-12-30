"""Składa czcionki FH Client: tekst (Onest, OFL), nagłówki (Jersey 10, OFL) i ikony (Phosphor, MIT).
Użycie: python3 narzedzia/fonty.py <folder z node_modules pakietów @fontsource-variable/onest i @phosphor-icons/web>"""
import json, os, sys, tempfile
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
    for p in range(1, 7): json.dump({'providers': [{'type': 'ttf', 'file': f'fhclient:{nazwa}.ttf', 'size': rozmiar, 'oversample': p}] + ([{'type': 'reference', 'id': 'minecraft:default'}] if nazwa not in ('ikony', 'znak') else [])}, open(f'{M}/{nazwa}{p}.json', 'w'))
gui(onest(500), 'tekst', 9.0); gui(onest(700), 'gruby', 9.0)
def pikselowa():
    p = []
    for z in ('latin', 'latin-ext'):
        w = f'{S}/@fontsource/jersey-10/files/jersey-10-{z}-400-normal.woff2'; f = TTFont(w); f.flavor = None; n = f'{T}/p{z}.ttf'; tnij(f, ZNAKI).save(n); p.append(n); open(f'{U}/jersey-{z}.woff2', 'wb').write(open(w, 'rb').read())
    return Merger().merge(p)
gui(pikselowa(), 'tytul', 28.0); gui(pikselowa(), 'przycisk', 15.0)

NAZWY = '''gauge wifi-high map-pin compass timer clock sun person-simple-run memory hard-drives tree angle cube lightbulb users backpack calendar-blank person flask shield package keyboard mouse-simple
lightning ruler sword hourglass-medium magnifying-glass gear-six plus minus x check arrows-out-cardinal palette crosshair game-controller rocket-launch barbell squares-four arrow-counter-clockwise eye-slash
house user-switch t-shirt terminal-window snowflake confetti sign-in sign-out globe power door-open copy-simple warning caret-left caret-right play trash folder-simple arrows-clockwise upload-simple download-simple image copy puzzle-piece camera sliders-horizontal layout sparkle align-center-horizontal
map-trifold trophy medal crown star flag-banner cpu graphics-card monitor heart skull note moon cloud-rain bell pencil-simple eye push-pin ranking chart-line-up shuffle fire first-aid-kit wind chat-circle film-strip
discord-logo hand-waving megaphone book-open drop carrot eraser paint-bucket eyedropper flip-horizontal link share-network lock-simple lock-simple-open floppy-disk dice-five arrow-u-up-left arrow-u-up-right magic-wand shovel anchor paw-print diamond campfire mountains text-t bed ghost corners-out plugs warehouse castle-turret plant hammer'''.split()
sel = json.load(open(f'{S}/@phosphor-icons/web/src/fill/selection.json')); kod = {}
for i in sel['icons']:
    for n in i['properties']['name'].split(','): kod[n.strip().removesuffix('-fill')] = i['properties']['code']
brak = [n for n in NAZWY if n not in kod]; assert not brak, brak
ik = tnij(TTFont(f'{S}/@phosphor-icons/web/src/fill/Phosphor-Fill.ttf'), {kod[n] for n in NAZWY}); gui(ik, 'ikony', 14.0); ik.flavor = 'woff2'; ik.save(U + '/ikony.woff2')
for z in ('latin', 'latin-ext'): open(f'{U}/onest-{z}.woff2', 'wb').write(open(f'{S}/@fontsource-variable/onest/files/onest-{z}-wght-normal.woff2', 'rb').read())
stare = open(U + '/ikony.js').read(); znak = stare[stare.index('const ZNAK'):]
open(U + '/ikony.js', 'w').write('// Ikony: Phosphor (MIT, https://phosphoricons.com). Plik tworzy narzedzia/fonty.py\nconst IKONY = ' + json.dumps({n: chr(kod[n]) for n in NAZWY}, indent=0) + ';\n' + znak)
open(TU + '/mod/src/main/java/app/fhclient/Ikony.java', 'w').write('package app.fhclient;\n\n/** Znaki z czcionki ikon Phosphor (MIT). Plik tworzy narzedzia/fonty.py. */\nfinal class Ikony {\n' + ''.join(f'\tstatic final String {n.upper().replace("-", "_")} = "\\u{kod[n]:04x}";\n' for n in NAZWY) + '}\n')

# Znaczek FH obok nicku.
znak = znak.split("'")[1]; g, pen = {'.notdef': TTGlyphPen(None).glyph()}, TTGlyphPen(None)
for sc in znak.strip('Mz').split('zM'):
    pt = [tuple(map(float, q.split(','))) for q in sc.replace('M', '').split('L')]; pt = [(round((x - 34) * 26), round((68.5 - y) * 30)) for x, y in pt]
    if sum((x2 - x1) * (y2 + y1) for (x1, y1), (x2, y2) in zip(pt, pt[1:] + pt[:1])) < 0: pt.reverse()
    pen.moveTo(pt[0]); [pen.lineTo(q) for q in pt[1:]]; pen.closePath()
g['fh'] = pen.glyph(); fb = FontBuilder(1000, isTTF=True); fb.setupGlyphOrder(list(g)); fb.setupCharacterMap({0xE000: 'fh'}); fb.setupGlyf(g); fb.setupHorizontalMetrics({'.notdef': (0, 0), 'fh': (1080, 0)}); fb.setupHorizontalHeader(ascent=1000, descent=0); fb.setupNameTable({'familyName': 'FH', 'styleName': 'Regular'}); fb.setupOS2(); fb.setupPost()
gui(fb.font, 'znak', 9.0)
