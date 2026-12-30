"""Rysuje logo FH Client: noc, las, spadająca gwiazda i znak FH. Użycie: python3 narzedzia/logo.py, wynik w logo.png."""
import math, random
from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageChops
F=[12.27,1.80,11.85,1.86,11.46,1.97,11.10,2.14,10.78,2.36,10.48,2.64,9.97,3.35,0,26.02,6.43,23.39,9.64,16.13,15.16,15.87,18.06,11.44,11.63,11.44,13.88,6.62,25.70,6.42,28.78,1.80]
H=[34.24,1.93,30.13,11.18,25.31,11.25,26.73,7.90,20.75,10.79,15.03,22.68,20.05,22.42,23.19,15.67,28.33,15.61,25.44,22.17,30.45,21.84,39.96,0]
W,WY=39.96,26.02; N=1024; Q=2; S=N*Q
def pts(l,x,y,s): return [(x+l[i]*s,y+l[i+1]*s) for i in range(0,len(l),2)]
def maska(cx,cy,szer):
    s=szer/W; m=Image.new('L',(S,S),0); d=ImageDraw.Draw(m); x,y=cx-szer/2,cy-WY*s/2
    for l in (F,H): d.polygon(pts(l,x,y,s),fill=255)
    return m
def tlo(k): return Image.new('RGB',(S,S),k)
def grad(a,b):
    g=Image.new('RGB',(1,S)); [g.putpixel((0,y),tuple(round(a[i]+(b[i]-a[i])*y/S) for i in range(3))) for y in range(S)]; return g.resize((S,S))
def wklej(im,m,k): im.paste(k if isinstance(k,Image.Image) else Image.new('RGB',(S,S),k),(0,0),m)
def zapis(im,n): im=im.resize((N,N),Image.LANCZOS); im.save(f'{n}.png'); return im
def piks(d,x,y,w,h,k,u): d.rectangle([x*u,y*u,(x+w)*u-1,(y+h)*u-1],fill=k)
U=S/64
def noc(gw=46,ks=(38,6,18),sierp=False,lit=(.5,.52,.74),obrys=31,gory='fale',snieg=False,odbicie=False,spada=False,las=False,dom=False,gr=False,halo=False,ziarno=7,dol=((44,44,50),(28,28,33),(16,16,19)),niebo=(10,10,13)):
    im=tlo(niebo); d=ImageDraw.Draw(im); rnd=random.Random(ziarno); kx,ky,kd=ks
    if halo:
        for r,k in ((7,(17,17,21)),(4,(24,24,29))): piks(d,kx-r,ky-r+2,kd+2*r,kd+2*r-4,k,U); piks(d,kx-r+2,ky-r,kd+2*r-4,kd+2*r,k,U)
    for _ in range(gw):
        x,y=rnd.randrange(64),rnd.randrange(40); j=rnd.random()
        if kx-1<=x<=kx+kd and ky-1<=y<=ky+kd: continue
        piks(d,x,y,1,1,(150,)*3 if j<.4 else (70,70,78),U)
        if j<.07: [piks(d,x+a,y+b,1,1,(90,90,98),U) for a,b in ((1,0),(-1,0),(0,1),(0,-1))]
    if spada:
        for i in range(13): v=int(210*(1-i/13)); piks(d,14+i,6+i//2+(0),1,1,(v+10,v+10,v+13),U) if False else piks(d,20-i,13-i//2 if False else 6+i//2,1,1,(max(10,v),max(10,v),max(13,v)),U)
    if kd: piks(d,kx,ky,kd,kd,(236,236,240),U)
    q=kd/18
    for a,b,w,h in () if not kd else ((3,3,4,4),(11,2,3,3),(8,10,5,5),(2,12,3,3)): piks(d,kx+round(a*q),ky+round(b*q),max(1,round(w*q)),max(1,round(h*q)),(190,190,198),U)
    if sierp: o=round(kd*.36); piks(d,kx-0,ky-0,kd-o,kd-o,niebo,U)
    def slup(x,y,k,czapa=None):
        piks(d,x,y,2,64-y,k,U)
        if czapa: piks(d,x,y,2,czapa,(206,206,214),U)
    if gory=='fale':
        for (baza,amp,f),k in zip(((40,7,.21),(47,5,.33),(54,3,.5)),dol):
            for x in range(0,64,2): slup(x,round(baza-abs(math.sin(x*f+baza))*amp),k)
    if gory=='szczyty':
        for n,(szc,k) in enumerate(((((12,24),(34,30),(54,20)),dol[0]),(((2,38),(24,36),(46,37),(62,40)),dol[1]),(((10,49),(32,51),(56,48)),dol[2]))):
            for x in range(0,64,2): y=min(p+abs(x-c)*(1.15 if n==0 else .8 if n==1 else .35) for c,p in szc); y=int(y//2*2); slup(x,y,k,max(0,int((30-y)/2)*2) if snieg and n==0 and y<30 else None)
    if las:
        def drzewo(x,y,h,k):
            for i in range(h): w=1+(i%4)+i//4; piks(d,x-w//2-(0 if w%2 else 0),y-h+i,w,1,k,U)
            piks(d,x,y,1,64-y,k,U)
        for x,y,h in ((4,52,15),(11,55,12),(55,53,17),(61,56,12),(48,57,10),(18,58,9)): drzewo(x,y,h,(8,8,10))
        piks(d,0,57,64,7,(8,8,10),U)
    if dom:
        piks(d,0,57,64,7,(8,8,10),U); piks(d,45,50,12,8,(20,20,24),U); [piks(d,44+i,49-i//1*1,14-2*i,1,(34,34,40),U) for i in range(5)]; piks(d,53,42,2,5,(20,20,24),U); piks(d,48,52,3,3,(236,236,240),U); [piks(d,53-j%2,40-2*j,1,1,(90-j*14,)*3,U) for j in range(4)]
    if snieg:
        for _ in range(34): piks(d,rnd.randrange(64),rnd.randrange(64),1,1,(205,205,212),U)
    m=maska(S*lit[0],S*lit[1],S*lit[2])
    if odbicie:
        y0=int(S*.80); [d.rectangle([0,y0+i,S,y0+i],fill=tuple(int(14+10*(i/(S-y0))) for _ in range(3))) for i in range(S-y0)]; g=im.crop((0,int(S*.60),S,y0)).transpose(Image.FLIP_TOP_BOTTOM).resize((S,S-y0)); im.paste(Image.blend(g,Image.new('RGB',g.size,(8,8,10)),.45),(0,y0)); d=ImageDraw.Draw(im)
        for i in range(9): piks(d,rnd.randrange(4,56),52+i,rnd.randrange(3,9),1,(58,58,66),U)
    if obrys: wklej(im,m.filter(ImageFilter.MaxFilter(obrys)),niebo)
    wklej(im,Image.composite(grad((255,255,255),(255,255,255)),grad((255,255,255),(140,140,152)),Image.new('L',(S,S),0)) if gr else (255,255,255),m)  if False else im.paste(grad((255,255,255),(255,255,255)) if not gr else grad((255,255,255),(150,150,164)),(0,0),m)
    return im
zapis(noc(las=True, ks=(0, 0, 0), lit=(.5, .50, .76), gw=70, ziarno=21, spada=True), 'logo')
