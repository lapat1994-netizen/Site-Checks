#!/usr/bin/env python3
"""Generate the SiteCheck purple PNG wallpaper and service icon pack."""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math, os, random

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")
os.makedirs(OUT, exist_ok=True)
random.seed(27)

def font(size):
    for path in ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
                 "/usr/share/fonts/truetype/liberation2/LiberationSans-Bold.ttf"):
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()

def make_background():
    w, h = 540, 930
    im = Image.new("RGB", (w, h))
    px = im.load()
    for y in range(h):
        for x in range(w):
            nx, ny = x / w, y / h
            glow1 = max(0, 1 - math.sqrt(((nx-.08)/.65)**2 + ((ny-.08)/.22)**2))
            glow2 = max(0, 1 - math.sqrt(((nx-.93)/.60)**2 + ((ny-.91)/.25)**2))
            glow3 = max(0, 1 - math.sqrt(((nx-.78)/.38)**2 + ((ny-.05)/.20)**2))
            r = int(5 + 28*glow1 + 20*glow2 + 12*glow3)
            g = int(4 + 3*glow1 + 2*glow2 + 2*glow3)
            b = int(18 + 85*glow1 + 76*glow2 + 50*glow3)
            px[x,y] = (min(r,55), min(g,18), min(b,145))
    d = ImageDraw.Draw(im, "RGBA")
    # flowing violet ribbons near the edges, leaving the center calm
    for i in range(18):
        y = 35 + i*5
        pts = []
        for x in range(-40, w+40, 12):
            yy = y + 34*math.sin(x/110 + i*.22) + 10*math.sin(x/37+i)
            pts.append((x, yy))
        d.line(pts, fill=(142,35,255,max(8,45-i*2)), width=2)
    for i in range(16):
        y = h-65-i*5
        pts = []
        for x in range(-40, w+40, 12):
            yy = y + 30*math.sin(x/105 + i*.2) + 8*math.sin(x/34+i)
            pts.append((x, yy))
        d.line(pts, fill=(156,45,255,max(8,42-i*2)), width=2)
    # fine network connections and nodes
    nodes = [(random.randint(0,w), random.randint(0,h)) for _ in range(34)]
    for i,(x1,y1) in enumerate(nodes):
        near = sorted(nodes, key=lambda p:(p[0]-x1)**2+(p[1]-y1)**2)[1:3]
        for x2,y2 in near:
            d.line((x1,y1,x2,y2), fill=(115,43,225,38), width=1)
        rad = random.choice((2,3,4))
        d.ellipse((x1-rad,y1-rad,x1+rad,y1+rad), fill=(184,95,255,150))
    # radar arcs at the lower edge
    for r in (150, 210, 270, 330):
        d.arc((w//2-r,h-120-r,w//2+r,h-120+r), 195, 345, fill=(119,42,205,45), width=2)
    im = im.filter(ImageFilter.GaussianBlur(0.35))
    im.save(os.path.join(OUT, "sitecheck_background.png"), optimize=True)

def icon_base(accent):
    s=256
    im=Image.new("RGBA",(s,s),(0,0,0,0))
    glow=Image.new("RGBA",(s,s),(0,0,0,0))
    gd=ImageDraw.Draw(glow)
    gd.ellipse((30,30,226,226),fill=(*accent,100))
    glow=glow.filter(ImageFilter.GaussianBlur(22))
    im=Image.alpha_composite(im,glow)
    d=ImageDraw.Draw(im)
    d.rounded_rectangle((24,24,232,232),radius=58,fill=(13,12,32,245),outline=(*accent,255),width=5)
    d.rounded_rectangle((34,34,222,222),radius=50,outline=(255,255,255,35),width=2)
    return im

def draw_icon(name, accent, kind):
    im=icon_base(accent); d=ImageDraw.Draw(im)
    if kind=="youtube":
        d.rounded_rectangle((58,78,198,178),radius=30,fill=(238,42,55,255))
        d.polygon([(112,101),(112,155),(158,128)],fill=(255,255,255,255))
    elif kind=="telegram":
        d.ellipse((52,52,204,204),fill=(37,169,235,255))
        d.polygon([(67,123),(190,76),(153,184),(125,145),(100,163),(106,130)],fill=(255,255,255,255))
        d.polygon([(106,130),(190,76),(125,145)],fill=(194,235,255,255))
    elif kind=="google":
        d.arc((62,62,194,194),-40,45,fill=(66,133,244,255),width=22)
        d.arc((62,62,194,194),45,140,fill=(52,168,83,255),width=22)
        d.arc((62,62,194,194),140,220,fill=(251,188,5,255),width=22)
        d.arc((62,62,194,194),220,320,fill=(234,67,53,255),width=22)
        d.line((127,128,194,128),fill=(66,133,244,255),width=20)
    elif kind=="whatsapp":
        d.ellipse((57,53,199,195),fill=(37,211,102,255))
        d.polygon([(82,180),(66,207),(103,193)],fill=(37,211,102,255))
        d.arc((91,82,166,164),185,325,fill=(255,255,255,255),width=13)
        d.arc((94,79,165,164),15,160,fill=(255,255,255,255),width=13)
    elif kind=="discord":
        d.rounded_rectangle((48,70,208,184),radius=42,fill=(88,101,242,255))
        d.ellipse((91,117,112,138),fill=(255,255,255,255))
        d.ellipse((145,117,166,138),fill=(255,255,255,255))
        d.arc((72,78,184,182),15,165,fill=(255,255,255,255),width=8)
    elif kind=="instagram":
        d.rounded_rectangle((62,62,194,194),radius=38,outline=(255,255,255,255),width=13)
        d.ellipse((94,94,162,162),outline=(255,255,255,255),width=12)
        d.ellipse((161,81,178,98),fill=(255,255,255,255))
    elif kind=="chatgpt":
        for a in range(0,360,60):
            cx=128+math.cos(math.radians(a))*25
            cy=128+math.sin(math.radians(a))*25
            d.rounded_rectangle((cx-22,cy-36,cx+22,cy+36),radius=18,outline=(*accent,255),width=8)
    elif kind=="claude":
        for a in range(0,360,30):
            x1=128+math.cos(math.radians(a))*28; y1=128+math.sin(math.radians(a))*28
            x2=128+math.cos(math.radians(a))*82; y2=128+math.sin(math.radians(a))*82
            d.line((x1,y1,x2,y2),fill=(*accent,255),width=10)
        d.ellipse((116,116,140,140),fill=(*accent,255))
    elif kind in ("planet","globe","logo","sitecheck"):
        d.ellipse((54,54,202,202),outline=(*accent,255),width=11)
        d.arc((86,54,170,202),90,270,fill=(*accent,255),width=7)
        d.arc((86,54,170,202),270,90,fill=(*accent,255),width=7)
        d.line((60,128,196,128),fill=(*accent,255),width=7)
        if kind in ("logo","sitecheck"):
            d.line([(88,132),(113,155),(168,92)],fill=(54,230,157,255),width=14,joint="curve")
    elif kind=="shield":
        d.polygon([(128,47),(190,70),(182,145),(128,205),(74,145),(66,70)],fill=(*accent,255))
        d.line([(96,126),(119,149),(163,101)],fill=(255,255,255,255),width=14,joint="curve")
    im.save(os.path.join(OUT, "ic_"+name+"_png.png"), optimize=True)

def main():
    make_background()
    items = [
      ("youtube",(255,70,80),"youtube"),("telegram",(38,169,235),"telegram"),
      ("google",(66,133,244),"google"),("whatsapp",(37,211,102),"whatsapp"),
      ("discord",(88,101,242),"discord"),("instagram",(224,74,151),"instagram"),
      ("chatgpt",(16,185,145),"chatgpt"),("claude",(224,129,73),"claude"),
      ("planet",(166,102,255),"planet"),("vpn_shield",(58,225,164),"shield"),
      ("logo",(178,105,255),"logo"),("sitecheck",(178,105,255),"sitecheck")
    ]
    for name,color,kind in items:
        draw_icon(name,color,kind)
    print("Generated SiteCheck wallpaper and 12 PNG icons in", OUT)

if __name__ == "__main__":
    main()
