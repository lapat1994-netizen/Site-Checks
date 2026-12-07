#!/usr/bin/env python3
"""Generate clean, reference-matched SiteCheck icons and small decorative assets."""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math, os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")
os.makedirs(OUT, exist_ok=True)
S = 256

def new_icon(bg=None, radius=58):
    im = Image.new("RGBA", (S,S), (0,0,0,0))
    if bg:
        d=ImageDraw.Draw(im)
        d.rounded_rectangle((8,8,248,248), radius=radius, fill=bg)
    return im

def save(im, name):
    im.save(os.path.join(OUT, name), "PNG", optimize=True)

def line(draw, pts, fill, width=9):
    draw.line(pts, fill=fill, width=width, joint="curve")

def draw_globe(draw, color=(245,246,255,255), width=9):
    draw.ellipse((35,35,221,221), outline=color, width=width)
    draw.ellipse((82,35,174,221), outline=color, width=max(5,width-2))
    draw.arc((35,72,221,184), 0, 360, fill=color, width=max(5,width-2))
    draw.line((42,128,214,128), fill=color, width=max(5,width-2))

def make_globe():
    im=new_icon()
    d=ImageDraw.Draw(im)
    draw_globe(d, (247,247,255,255), 10)
    save(im,"ic_header_globe_ref.png")
    # App launcher logo: purple tile, white globe, green check stroke.
    im=new_icon((19,13,39,255),62); d=ImageDraw.Draw(im)
    draw_globe(d,(194,128,255,255),10)
    line(d,[(86,136),(113,164),(174,93)],(48,235,153,255),16)
    save(im,"ic_logo_png.png")

def make_wifi():
    im=new_icon()
    d=ImageDraw.Draw(im)
    green=(48,235,153,255)
    d.ellipse((17,17,239,239), outline=green, width=7)
    d.arc((52,74,204,205), 220, 320, fill=green, width=14)
    d.arc((82,101,174,190), 220, 320, fill=green, width=13)
    d.arc((108,128,148,169), 220, 320, fill=green, width=11)
    d.ellipse((119,178,137,196), fill=green)
    save(im,"ic_wifi_status_ref.png")

def service_icon(kind):
    if kind=="youtube":
        im=new_icon((239,35,48,255),55); d=ImageDraw.Draw(im)
        d.polygon([(105,78),(105,178),(183,128)],fill=(255,255,255,255))
    elif kind=="google":
        im=new_icon((12,17,35,255),64); d=ImageDraw.Draw(im)
        d.arc((42,42,214,214), 300, 45, fill=(66,133,244,255), width=27)
        d.arc((42,42,214,214), 45, 136, fill=(52,168,83,255), width=27)
        d.arc((42,42,214,214), 136, 220, fill=(251,188,5,255), width=27)
        d.arc((42,42,214,214), 220, 300, fill=(234,67,53,255), width=27)
        d.line((132,128,212,128), fill=(66,133,244,255), width=25)
    elif kind=="telegram":
        im=new_icon((38,169,235,255),128); d=ImageDraw.Draw(im)
        d.polygon([(37,119),(221,46),(167,208),(124,158),(88,190),(96,139)], fill=(255,255,255,255))
        d.polygon([(96,139),(221,46),(124,158)], fill=(191,231,255,255))
    elif kind=="discord":
        im=new_icon((91,105,245,255),65); d=ImageDraw.Draw(im)
        d.rounded_rectangle((48,73,208,184), radius=46, fill=(255,255,255,255))
        d.ellipse((88,113,111,136), fill=(91,105,245,255))
        d.ellipse((145,113,168,136), fill=(91,105,245,255))
        d.arc((85,108,171,166), 15, 165, fill=(91,105,245,255), width=8)
        d.polygon([(64,91),(79,59),(103,78)], fill=(255,255,255,255))
        d.polygon([(192,91),(177,59),(153,78)], fill=(255,255,255,255))
    elif kind=="twitch":
        im=new_icon((111,43,218,255),62); d=ImageDraw.Draw(im)
        d.polygon([(47,55),(212,55),(212,165),(167,205),(122,205),(94,231),(94,205),(47,205)], fill=(255,255,255,255))
        d.polygon([(64,72),(194,72),(194,151),(157,185),(108,185),(108,206),(108,185),(64,185)], fill=(111,43,218,255))
        d.rectangle((109,95,124,145), fill=(255,255,255,255))
        d.rectangle((151,95,166,145), fill=(255,255,255,255))
    elif kind=="whatsapp":
        im=new_icon((37,194,103,255),64); d=ImageDraw.Draw(im)
        d.ellipse((55,47,202,194), outline=(255,255,255,255), width=14)
        d.polygon([(67,175),(49,218),(104,197)], fill=(255,255,255,255))
        line(d,[(104,91),(123,115),(146,129),(165,111)],(255,255,255,255),13)
    elif kind=="instagram":
        im=new_icon((193,65,161,255),58); d=ImageDraw.Draw(im)
        d.rounded_rectangle((45,45,211,211), radius=48, outline=(255,255,255,255), width=15)
        d.ellipse((88,88,168,168), outline=(255,255,255,255), width=14)
        d.ellipse((165,67,188,90), fill=(255,255,255,255))
    elif kind=="chatgpt":
        im=new_icon((8,94,83,255),65); d=ImageDraw.Draw(im)
        # Interlocking rounded hexagonal strands.
        colors=[(233,255,249,255)]*6
        for a in range(0,360,60):
            cx=128+math.cos(math.radians(a))*25
            cy=128+math.sin(math.radians(a))*25
            d.rounded_rectangle((cx-28,cy-50,cx+28,cy+50),radius=22,outline=(240,255,250,255),width=10)
    elif kind=="claude":
        im=new_icon((194,97,53,255),65); d=ImageDraw.Draw(im)
        for a in range(0,360,20):
            x1=128+math.cos(math.radians(a))*24; y1=128+math.sin(math.radians(a))*24
            x2=128+math.cos(math.radians(a))*91; y2=128+math.sin(math.radians(a))*91
            d.line((x1,y1,x2,y2),fill=(255,239,226,255),width=7)
        d.ellipse((117,117,139,139),fill=(255,239,226,255))
    else:
        im=new_icon((37,169,129,255)); d=ImageDraw.Draw(im)
        draw_globe(d)
    return im

def setting_icon(kind):
    im=new_icon()
    d=ImageDraw.Draw(im)
    c=(246,247,255,255); w=12
    if kind=="palette":
        d.arc((36,38,220,220), 190, 350, fill=c, width=w)
        d.arc((40,34,216,218), 5, 180, fill=c, width=w)
        d.ellipse((72,75,92,95),fill=c); d.ellipse((112,57,132,77),fill=c)
        d.ellipse((153,74,173,94),fill=c); d.ellipse((82,125,102,145),fill=c)
        d.ellipse((150,127,170,147),fill=c)
    elif kind=="wallpaper":
        d.rounded_rectangle((34,47,222,210),radius=20,outline=c,width=w)
        d.ellipse((156,72,184,100),outline=c,width=8)
        line(d,[(48,185),(100,129),(132,159),(161,132),(209,186)],c,9)
    elif kind=="language":
        draw_globe(d,c,10)
    elif kind=="refresh":
        d.arc((45,43,213,211), 43, 320, fill=c, width=w)
        d.polygon([(193,47),(220,52),(208,82)],fill=c)
        d.polygon([(64,206),(36,199),(48,172)],fill=c)
    elif kind=="timer":
        d.ellipse((48,54,208,214),outline=c,width=w)
        line(d,[(128,77),(128,132),(164,152)],c,10)
        d.rounded_rectangle((108,28,148,52),radius=9,fill=c)
        line(d,[(178,62),(197,43)],c,8)
    elif kind=="info":
        d.ellipse((36,36,220,220),outline=c,width=w)
        d.ellipse((116,75,140,99),fill=c)
        line(d,[(128,118),(128,183)],c,13)
    save(im,f"ic_settings_{kind}_ref.png")

def make_sitecheck_assets():
    make_globe()
    make_wifi()
    for name in ("youtube","google","telegram","discord","twitch","whatsapp","instagram","chatgpt","claude"):
        save(service_icon(name),f"ic_{name}_ref.png")
    for name in ("palette","wallpaper","language","refresh","timer","info"):
        setting_icon(name)
    # The app shortcut and compatibility assets use the same clean branding.
    save(service_icon("telegram"),"ic_planet_png.png")
    shield=new_icon((9,34,37,255),62); d=ImageDraw.Draw(shield)
    d.polygon([(128,30),(207,61),(196,151),(128,224),(60,151),(49,61)],fill=(44,207,148,255))
    line(d,[(88,127),(116,155),(170,94)],(255,255,255,255),13)
    save(shield,"ic_vpn_shield_png.png")
    # Header action glyphs and tab icons used by the top navigation.
    def glyph(kind):
        im=Image.new("RGBA",(128,128),(0,0,0,0)); d=ImageDraw.Draw(im); white=(245,246,255,255)
        if kind=="info":
            d.ellipse((14,14,114,114),outline=white,width=8)
            d.ellipse((58,35,70,47),fill=white)
            d.rounded_rectangle((58,55,70,94),radius=5,fill=white)
        elif kind=="refresh":
            d.arc((19,19,109,109),35,315,fill=white,width=9)
            d.polygon([(90,18),(114,21),(103,46)],fill=white)
            d.polygon([(37,110),(13,107),(24,82)],fill=white)
        elif kind=="more":
            for y in (28,64,100): d.ellipse((55,y-7,73,y+7),fill=white)
        elif kind=="wifi":
            d.arc((16,18,112,112),215,325,fill=white,width=9)
            d.arc((35,39,93,97),215,325,fill=white,width=9)
            d.arc((53,58,75,80),215,325,fill=white,width=8)
            d.ellipse((58,91,70,103),fill=white)
        elif kind=="shield":
            d.polygon([(64,12),(108,28),(101,78),(64,113),(27,78),(20,28)],outline=white,fill=(0,0,0,0))
            d.line([(40,62),(57,79),(88,45)],fill=white,width=8,joint="curve")
        elif kind=="globe":
            draw_globe(d,white,7)
        save(im,f"ic_{kind}_ref.png")
    for item in ("info","refresh","more","wifi","shield","globe"):
        glyph(item)
    print("Generated clean SiteCheck reference icons in",OUT)

if __name__=="__main__":
    make_sitecheck_assets()
