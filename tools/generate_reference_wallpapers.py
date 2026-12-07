#!/usr/bin/env python3
"""Generate the four selectable SiteCheck v2 scenic wallpapers."""
from PIL import Image, ImageDraw, ImageFilter
import math, os, random

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")
W, H = 540, 1100
random.seed(200)

def gradient(top, bottom):
    im = Image.new("RGB", (W, H))
    px = im.load()
    for y in range(H):
        t = y / max(1, H - 1)
        # gentle eased transition
        t = t * t * (3 - 2 * t)
        c = tuple(int(top[i] * (1-t) + bottom[i] * t) for i in range(3))
        for x in range(W):
            glow = max(0.0, 1.0 - abs(x-W*0.52)/(W*0.8))
            px[x, y] = tuple(min(255, int(v + glow*(1-t)*5)) for v in c)
    return im

def mountain_points(seed, base_y, peaks, jitter=18):
    rnd = random.Random(seed)
    pts = [(0, base_y)]
    for x, y in peaks:
        pts.append((max(0, min(W, x + rnd.randint(-jitter, jitter))),
                    max(0, min(H, y + rnd.randint(-jitter//2, jitter//2)))))
    pts.extend([(W, base_y), (W, H), (0, H)])
    return pts

def add_stars(draw, count=100, color=(225,225,255,170), seed=1):
    rnd = random.Random(seed)
    for _ in range(count):
        x, y = rnd.randint(0,W-1), rnd.randint(15,610)
        r = rnd.choice((1,1,1,2))
        alpha = rnd.randint(60,170)
        draw.ellipse((x-r,y-r,x+r,y+r), fill=(*color[:3], alpha))

def aurora():
    im = gradient((5, 8, 28), (8, 9, 28)).convert("RGBA")
    glow = Image.new("RGBA", (W,H), (0,0,0,0))
    gd = ImageDraw.Draw(glow)
    # broad, soft aurora curtains, leaving the central app text legible
    for i in range(15):
        pts=[]
        for x in range(-80,W+100,8):
            y=80+i*11 + 95*math.sin(x/135+i*0.28) + 32*math.sin(x/43+i*0.45)
            pts.append((x,y))
        col = (92, 48 + (i%4)*15, 235 if i%2==0 else 160, 38 if i<9 else 24)
        gd.line(pts, fill=col, width=17-i//2)
    for i in range(8):
        pts=[]
        for x in range(-50,W+50,8):
            y=150+i*9 + 65*math.sin(x/115+i*.35)
            pts.append((x,y))
        gd.line(pts, fill=(35,190,154,28), width=12)
    glow=glow.filter(ImageFilter.GaussianBlur(24))
    im=Image.alpha_composite(im,glow)
    d=ImageDraw.Draw(im,"RGBA")
    add_stars(d,110,seed=20)
    # distant violet mountain ridges
    d.polygon(mountain_points(2,610,[(0,505),(70,465),(135,540),(220,432),(280,500),(360,450),(430,520),(500,470),(540,520)]), fill=(20,18,59,255))
    d.polygon(mountain_points(9,650,[(0,580),(75,520),(135,605),(210,480),(280,565),(350,495),(420,600),(480,520),(540,580)]), fill=(13,17,43,255))
    # snow-lit ridgelines
    d.line([(0,505),(70,465),(135,540),(220,432),(280,500),(360,450),(430,520),(500,470),(540,520)], fill=(144,89,255,125), width=3)
    d.line([(75,520),(135,605),(210,480),(280,565),(350,495),(420,600)], fill=(73,111,205,100), width=2)
    # mirror lake
    lake=Image.new("RGBA",(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lake,"RGBA")
    for y in range(650,H):
        a=int(48*(1-(y-650)/(H-650)))
        ld.line((0,y,W,y),fill=(34,45,95,a),width=1)
    rnd=random.Random(44)
    for _ in range(180):
        y=rnd.randint(655,1050); x=rnd.randint(0,W); length=rnd.randint(8,85)
        tint=rnd.choice([(117,62,220),(47,173,155),(80,105,205)])
        alpha=rnd.randint(12,75)
        ld.line((x,y,min(W,x+length),y+rnd.randint(-1,1)),fill=(*tint,alpha),width=rnd.choice((1,2,3)))
    lake=lake.filter(ImageFilter.GaussianBlur(1.1))
    im=Image.alpha_composite(im,lake)
    d=ImageDraw.Draw(im,"RGBA")
    d.line((0,648,W,648),fill=(166,112,255,95),width=3)
    return im.convert("RGB")

def sunset():
    im=gradient((17,11,45),(12,13,35)).convert("RGBA")
    haze=Image.new("RGBA",(W,H),(0,0,0,0)); hd=ImageDraw.Draw(haze)
    hd.ellipse((75,180,470,580),fill=(255,79,148,100))
    haze=haze.filter(ImageFilter.GaussianBlur(85)); im=Image.alpha_composite(im,haze)
    d=ImageDraw.Draw(im,"RGBA")
    d.ellipse((188,285,352,449),fill=(255,173,145,235))
    for y in range(0,390,5):
        d.line((0,y,W,y),fill=(150,75,180,18),width=2)
    d.polygon(mountain_points(4,640,[(0,550),(80,445),(150,570),(270,400),(355,545),(450,465),(540,560)]),fill=(32,19,64,255))
    d.polygon(mountain_points(7,690,[(0,620),(90,525),(175,660),(275,470),(365,635),(450,535),(540,625)]),fill=(14,18,45,255))
    d.line([(80,445),(150,570),(270,400),(355,545),(450,465)],fill=(246,114,186,150),width=3)
    d.line((0,700,W,700),fill=(206,99,191,90),width=2)
    rnd=random.Random(8)
    for _ in range(180):
        y=rnd.randint(710,1090); x=rnd.randint(0,W); length=rnd.randint(8,72)
        d.line((x,y,min(W,x+length),y),fill=(255,100,169,rnd.randint(10,65)),width=rnd.choice((1,2,3)))
    return im.convert("RGB")

def forest():
    im=gradient((5,23,35),(5,26,34)).convert("RGBA")
    haze=Image.new("RGBA",(W,H),(0,0,0,0)); hd=ImageDraw.Draw(haze)
    hd.ellipse((80,170,470,520),fill=(26,180,145,65))
    haze=haze.filter(ImageFilter.GaussianBlur(80)); im=Image.alpha_composite(im,haze)
    d=ImageDraw.Draw(im,"RGBA")
    d.ellipse((230,260,310,340),fill=(205,245,206,100))
    # far forest edge
    rnd=random.Random(19)
    for side in (0,1):
        for i in range(52):
            x=(i*12 if side==0 else W-i*12)
            base=650+rnd.randint(-28,35)
            h=rnd.randint(90,260)
            d.polygon([(x-26,base),(x,base-h),(x+28,base)],fill=(4,36+rnd.randint(0,18),39,255))
            d.polygon([(x-23,base-30),(x,base-h),(x+24,base-30)],fill=(5,52,48,230))
    d.line((0,680,W,680),fill=(70,208,167,90),width=2)
    for _ in range(230):
        y=rnd.randint(690,1090); x=rnd.randint(0,W); length=rnd.randint(6,76)
        col=rnd.choice([(37,170,140),(82,194,163),(29,106,119)])
        d.line((x,y,min(W,x+length),y),fill=(*col,rnd.randint(12,70)),width=rnd.choice((1,2)))
    return im.convert("RGB")

def city():
    im=gradient((6,9,31),(10,13,31)).convert("RGBA")
    d=ImageDraw.Draw(im,"RGBA")
    add_stars(d,65,seed=27)
    # skyline layers with windows
    rnd=random.Random(36)
    x=0
    buildings=[]
    while x<W:
        bw=rnd.randint(28,66); bh=rnd.randint(170,390)
        top=690-bh
        buildings.append((x,top,min(W,x+bw),690))
        d.rectangle((x,top,min(W,x+bw),690),fill=(12,18,48,255),outline=(93,70,152,125),width=2)
        for wx in range(x+6,min(W,x+bw-4),9):
            for wy in range(top+12,680,16):
                if rnd.random()>.43:
                    col=rnd.choice([(178,110,255,170),(44,209,182,155),(246,177,106,130)])
                    d.rectangle((wx,wy,wx+3,wy+6),fill=col)
        x+=bw+3
    d.line((0,692,W,692),fill=(145,94,232,140),width=3)
    for _ in range(260):
        y=rnd.randint(700,1090); x=rnd.randint(0,W); length=rnd.randint(6,55)
        col=rnd.choice([(144,83,238),(46,178,177),(225,117,185)])
        d.line((x,y,min(W,x+length),y),fill=(*col,rnd.randint(12,65)),width=rnd.choice((1,2,3)))
    return im.convert("RGB")

def save(name, image):
    path=os.path.join(OUT,name)
    image.resize((540,1100),Image.Resampling.LANCZOS).save(path,"PNG",optimize=True)
    print("created",path)

def main():
    os.makedirs(OUT,exist_ok=True)
    save("bg_aurora.png",aurora())
    save("bg_sunset.png",sunset())
    save("bg_forest.png",forest())
    save("bg_city.png",city())

if __name__=="__main__":
    main()
