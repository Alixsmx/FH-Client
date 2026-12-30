"""Skleja klatki z gry w film: dorysowuje kursor i podpisy rozdziałów. Użycie: film.py <folder> <wynik.mp4> [czysty: bez podpisów, do montażu]"""
import os, subprocess, sys
from PIL import Image, ImageDraw, ImageFont
D, W, CZYSTY = sys.argv[1], sys.argv[2], len(sys.argv) > 3; C = os.path.join(os.path.dirname(__file__), '../mod/src/main/resources/assets/fhclient/font/tytul.ttf'); F = ImageFont.truetype(C, 52)
K, R = {}, []
for l in open(D + '/opis.txt', encoding='utf8'):
    a = l.rstrip('\n').split(' ', 2)
    if a[0] == 'K': x, y = a[2].split(); K[int(a[1])] = (int(x), int(y))
    elif not R or R[-1][1] != a[2]: R.append((int(a[1]), a[2]))
kl = sorted(f for f in os.listdir(D) if f.endswith(('.png', '.jpg'))); strz = [(0, 0), (0, 31), (8, 24), (14, 38), (20, 35), (14, 22), (25, 22)]
P = subprocess.Popen(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-s', '1920x1080', '-r', '30', '-i', '-', '-c:v', 'libx264', '-preset', 'medium', '-crf', '14' if CZYSTY else '19', '-pix_fmt', 'yuv420p', '-movflags', '+faststart', W], stdin=subprocess.PIPE)
for f in kl:
    n = int(f[:5])
    try: i = Image.open(f'{D}/{f}').convert('RGB')
    except OSError: continue
    if i.size != (1920, 1080): i = i.resize((1920, 1080))
    d = ImageDraw.Draw(i, 'RGBA')
    start = len(R) > 1 and R[0][1] in ('Start gry', 'start') and n < R[1][0]
    if n in K and not start: x, y = K[n]; d.polygon([(x + a, y + b) for a, b in strz], fill=(255, 255, 255, 255), outline=(0, 0, 0, 255), width=2)
    r = [q for q in R if q[0] <= n < q[0] + 75]
    if r and not start and not CZYSTY:
        t = n - r[-1][0]; a = max(0, min(1, t / 8, (75 - t) / 10)); s = r[-1][1]; w = d.textlength(s, font=F); y = 1080 - 116 - int((1 - a) * -14); d.rectangle((960 - w / 2 - 30, y, 960 + w / 2 + 30, y + 74), fill=(8, 8, 10, int(225 * a))); d.text((960, y + 38), s, font=F, fill=(255, 255, 255, int(255 * a)), anchor='mm')
    P.stdin.write(i.tobytes())
P.stdin.close(); sys.exit(P.wait())
