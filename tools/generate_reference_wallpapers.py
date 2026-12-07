#!/usr/bin/env python3
"""Create scenic dark wallpapers matching the supplied SiteCheck mockup."""
from PIL import Image, ImageDraw, ImageFilter, ImageEnhance
import math, os, random

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")
W, H = 540, 1100

def gradient(top, bottom):
    im=Image.new("RGB",(W,H))
    p=im.load()
    for y in range(H):
        t=y/(H-1)
        t=t*t*(3-2*t)
        col=tuple(int(top[i]*(1-t)+bottom[i]*t) for i in range(3))
        for x in range(W): p[x,y]=col
    return im

def curve_points(offset, amp, period, phase=0, step=5):
    pts=[]
    for x in range(-100,W+110,step):
        y=offset+amp*math.sin(x/period+phase)+amp*.22*math.sin(x/(period*.34)+phase*1.7)
        pts.append((x,int(y)))
    return pts

def add_stars(draw, count=115, seed=10):
    rnd=random.Random(seed)
    for _ in range(count):
        x=rnd.randrange(W); y=rnd.randrange(8,340)
        r=rnd.choice((1,1,1,2))
        alpha=rnd.randint(65,180)
        draw.ellipse((x-r,y-r,x+r,y+r),fill=(220,221,255,alpha))

def ridge(draw, points, base, fill, highlight=None, width=2):
    poly=[(0,base)]+points+[(W,base),(W,H),(0,H)]
    draw.polygon(poly,fill=fill)
    if highlight:
        draw.line(points,fill=highlight,width=width,joint="curve")

def pine(draw,x,base,h,color):
    draw.rectangle((x-2,base-h//5,x+2,base),fill=(8,13,28,255))
    for k in range(4):
        yy=base-h+int(k*h*.20)
        half=int((k+1)*h*.16)
        draw.polygon([(x,yy),(x-half,yy+int(h*.28)),(x+half,yy+int(h*.28))],fill=color)

def aurora_scene():
    im=gradient((4,7,28),(7,10,28)).convert("RGBA")
    glow=Image.new("RGBA",(W,H),(0,0,0,0)); gd=ImageDraw.Draw(glow)
    palette=[(115,45,245,65),(174,49,255,65),(80,70,245,60),(39,184,177,52),(116,55,225,48)]
    for i in range(17):
        pts=curve_points(35+i*13,54+i*1.5,118,phase=i*.42)
        gd.line(pts,fill=palette[i%len(palette)],width=25-i//2)
    glow=glow.filter(ImageFilter.GaussianBlur(25))
    im=Image.alpha_composite(im,glow)
    d=ImageDraw.Draw(im,"RGBA")
    add_stars(d,130,21)
    # Distant ridge and foreground mountain chain.
    ridge(d,[(0,345),(34,327),(70,350),(105,314),(137,339),(178,285),(211,330),(247,302),(280,342),(322,270),(354,315),(388,292),(424,337),(463,306),(500,343),(540,322)],430,(24,23,65,255),(98,73,170,155),3)
    ridge(d,[(0,382),(38,346),(74,380),(110,331),(151,390),(195,319),(232,370),(270,331),(307,375),(347,300),(389,366),(430,332),(470,390),(512,343),(540,370)],465,(12,18,47,255),(123,86,204,170),2)
    # Snow-lit faces on main peaks.
    d.polygon([(178,285),(195,319),(211,330),(198,309),(207,316),(211,330),(232,370),(213,345),(203,343)],fill=(166,147,225,155))
    d.polygon([(322,270),(347,300),(359,322),(346,304),(354,317),(389,366),(369,342),(354,335)],fill=(171,151,230,150))
    d.polygon([(110,331),(151,390),(135,373),(126,363)],fill=(120,102,191,120))
    # Tree-lined shore.
    rnd=random.Random(44)
    for side in (0,1):
        for i in range(30):
            x=(i*8 if side==0 else W-i*8)
            base=460+rnd.randint(-18,20)
            pine(d,x,base,rnd.randint(35,90),(5,20+rnd.randint(0,10),37,255))
    # Mirror lake and aurora reflections.
    lake=Image.new("RGBA",(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lake,"RGBA")
    for y in range(455,665):
        a=int(70*(1-(y-455)/250))
        ld.line((0,y,W,y),fill=(23,34,81,a),width=1)
    rnd=random.Random(63)
    for _ in range(360):
        y=rnd.randint(466,660); x=rnd.randint(0,W); length=rnd.randint(10,110)
        color=rnd.choice([(122,60,225),(65,130,204),(35,178,164),(181,75,220)])
        ld.line((x,y,min(W,x+length),y+rnd.randint(-1,1)),fill=(*color,rnd.randint(10,75)),width=rnd.choice((1,2,3)))
    lake=lake.filter(ImageFilter.GaussianBlur(1.2))
    im=Image.alpha_composite(im,lake)
    d=ImageDraw.Draw(im,"RGBA")
    d.line((0,455,W,455),fill=(151,110,239,130),width=2)
    # Reference mockup keeps the lower half deep and quiet behind translucent cards.
    fade=Image.new("RGBA",(W,H),(0,0,0,0)); fd=ImageDraw.Draw(fade)
    for y in range(580,H):
        t=(y-580)/(H-580)
        fd.line((0,y,W,y),fill=(3,5,18,int(40+200*t)),width=1)
    im=Image.alpha_composite(im,fade)
    return im.convert("RGB")

def sunset_scene():
    im=gradient((18,10,47),(8,12,30)).convert("RGBA")
    haze=Image.new("RGBA",(W,H),(0,0,0,0)); hd=ImageDraw.Draw(haze)
    hd.ellipse((100,95,450,465),fill=(255,85,157,120))
    haze=haze.filter(ImageFilter.GaussianBlur(65)); im=Image.alpha_composite(im,haze)
    d=ImageDraw.Draw(im,"RGBA")
    d.ellipse((205,190,340,325),fill=(255,185,158,235))
    for y in range(0,350,13):
        d.line((0,y,W,y),fill=(255,117,185,17),width=2)
    ridge(d,[(0,365),(42,322),(78,356),(131,286),(171,345),(216,307),(266,360),(313,290),(355,340),(404,305),(452,359),(503,318),(540,354)],455,(43,21,66,255),(235,116,188,140),3)
    ridge(d,[(0,407),(50,370),(92,408),(143,338),(190,401),(236,350),(284,406),(333,335),(379,405),(423,357),(470,413),(515,365),(540,390)],490,(13,17,42,255),(179,87,164,100),2)
    lake=Image.new("RGBA",(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lake,"RGBA")
    rnd=random.Random(8)
    for _ in range(230):
        y=rnd.randint(500,735); x=rnd.randint(0,W); length=rnd.randint(8,90)
        ld.line((x,y,min(W,x+length),y),fill=(255,103,166,rnd.randint(12,75)),width=rnd.choice((1,2,3)))
    im=Image.alpha_composite(im,lake.filter(ImageFilter.GaussianBlur(1)))
    d=ImageDraw.Draw(im,"RGBA")
    for y in range(700,H):
        t=(y-700)/(H-700)
        d.line((0,y,W,y),fill=(4,7,21,int(90+150*t)),width=1)
    return im.convert("RGB")

def forest_scene():
    im=gradient((4,24,37),(4,16,30)).convert("RGBA")
    glow=Image.new("RGBA",(W,H),(0,0,0,0)); gd=ImageDraw.Draw(glow)
    gd.ellipse((135,90,420,420),fill=(30,176,154,95))
    glow=glow.filter(ImageFilter.GaussianBlur(70)); im=Image.alpha_composite(im,glow)
    d=ImageDraw.Draw(im,"RGBA")
    d.ellipse((223,190,317,284),fill=(213,235,203,220))
    d.ellipse((245,177,331,265),fill=(5,25,37,255))
    rnd=random.Random(11)
    for side in (0,1):
        for i in range(38):
            x=i*8 if side==0 else W-i*8
            base=610+rnd.randint(-25,25); h=rnd.randint(130,320)
            pine(d,x,base,h,(4,34+rnd.randint(0,15),41,255))
    d.line((0,620,W,620),fill=(81,183,163,105),width=2)
    lake=Image.new("RGBA",(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lake,"RGBA")
    for _ in range(260):
        y=rnd.randint(635,850); x=rnd.randint(0,W); length=rnd.randint(5,75)
        ld.line((x,y,min(W,x+length),y),fill=(43,146,140,rnd.randint(10,65)),width=rnd.choice((1,2)))
    im=Image.alpha_composite(im,lake.filter(ImageFilter.GaussianBlur(1.1)))
    d=ImageDraw.Draw(im,"RGBA")
    for y in range(840,H):
        t=(y-840)/(H-840)
        d.line((0,y,W,y),fill=(2,10,22,int(80+160*t)),width=1)
    return im.convert("RGB")

def city_scene():
    im=gradient((4,9,29),(6,12,31)).convert("RGBA")
    d=ImageDraw.Draw(im,"RGBA")
    add_stars(d,90,7)
    rnd=random.Random(27)
    x=0
    buildings=[]
    while x<W:
        bw=rnd.randint(24,62); bh=rnd.randint(180,420)
        top=620-bh
        buildings.append((x,top,x+bw,620))
        d.rectangle((x,top,x+bw,620),fill=(10,17,43,255),outline=(93,72,151,180),width=2)
        for wx in range(x+6,x+bw-4,9):
            for wy in range(top+12,615,17):
                if rnd.random()>.43:
                    col=rnd.choice([(175,104,255,185),(37,199,179,165),(239,165,102,150)])
                    d.rectangle((wx,wy,wx+3,wy+7),fill=col)
        x+=bw+3
    d.line((0,622,W,622),fill=(145,94,232,140),width=2)
    lake=Image.new("RGBA",(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lake,"RGBA")
    for _ in range(350):
        y=rnd.randint(630,900); x=rnd.randint(0,W); length=rnd.randint(5,70)
        color=rnd.choice([(143,77,230),(35,156,187),(232,115,171),(246,167,94)])
        ld.line((x,y,min(W,x+length),y),fill=(*color,rnd.randint(10,75)),width=rnd.choice((1,2)))
    im=Image.alpha_composite(im,lake.filter(ImageFilter.GaussianBlur(1)))
    d=ImageDraw.Draw(im,"RGBA")
    for y in range(910,H):
        t=(y-910)/(H-910)
        d.line((0,y,W,y),fill=(3,7,19,int(90+160*t)),width=1)
    return im.convert("RGB")

def save(name,im):
    path=os.path.join(OUT,name)
    im.resize((540,1100),Image.Resampling.LANCZOS).save(path,"PNG",optimize=True)
    print("created",path)

def main():
    os.makedirs(OUT,exist_ok=True)
    save("bg_aurora_ref.png",aurora_scene())
    save("bg_sunset_ref.png",sunset_scene())
    save("bg_forest_ref.png",forest_scene())
    save("bg_city_ref.png",city_scene())

if __name__=="__main__":
    main()
