"""Builds every item icon from the PixelLab templates: tier colors and Barely Core glyphs on top.
Usage: python make_icons.py <BarelyCore folder>. Writes out/<id>.png and icon_sheet.png."""
import re, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
HERE, CORE = Path(__file__).parent, Path(sys.argv[1])
GREEN, RED, ORANGE, VIOLET, STEEL, GOLD = (92, 214, 146), (226, 84, 76), (240, 150, 60), (168, 140, 255), (170, 180, 192), (226, 180, 72)
TIERS = {"iron": (196, 202, 212), "steel": (104, 138, 190), "gold": None, "obsidian": (132, 82, 196), "quantum": (70, 208, 190)}
ATLAS = Image.open(CORE/"common/src/main/resources/assets/barelycore/textures/gui/glyphs.png").convert("RGBA")
DOC = (CORE/"docs/GLYPHS.md").read_text(encoding="utf-8")
SIZES = {"iron": "8K", "steel": "64K", "gold": "256K", "obsidian": "4M", "quantum": "128M"}  # defaults of tier.<id>.capacity
def label(n):
    t = n.split("_")[0]
    return " ".join([SIZES[t]]+n.split("_")[1:]).title().replace("k ", "K ") if t in SIZES and n != "quantum_core" else n.replace("_", " ").title().replace("Ram ", "RAM ")
def tpl(n): return Image.open(HERE/"templates"/f"{n}.png").convert("RGBA")
def lum(p): return (p[0]*3+p[1]*6+p[2])/10
def region(im, seed, ok):
    """Connected pixels from seed that satisfy ok."""
    seen, todo = set(), [seed]
    while todo:
        x, y = todo.pop()
        if (x, y) in seen or not (0 <= x < 32 and 0 <= y < 32) or not ok(im.getpixel((x, y))): continue
        seen.add((x, y)); todo += [(x+1, y), (x-1, y), (x, y+1), (x, y-1)]
    return seen
def tint(im, px, color):
    """Recolors a region, keeping its shading. color is one color or a function of x."""
    ref = sorted(lum(im.getpixel(p)) for p in px)[len(px)//2]
    for p in px:
        c = color(p[0]) if callable(color) else color; k = lum(im.getpixel(p))/ref
        im.putpixel(p, tuple(min(255, int(v*k + max(0, k-1)*60)) for v in c)+(255,))
def gold(p): return p[3] > 128 and p[0] > p[2]+50
def glyph(name, size):
    n = int(re.search(r"`Glyph\." + name + r"` \| (\d+)", DOC).group(1)); x, y = n % 8*32, n//8*32
    a = ATLAS.crop((x, y, x+32, y+32)).getchannel("A").resize((size, size), Image.BOX)
    return a.point(lambda v: 0 if v < 70 else 255 if v > 150 else 130)
def stamp(im, name, xy, color, size):
    a = glyph(name, size)
    for i in range(size):
        for j in range(size):
            v = a.getpixel((i, j)); p = (xy[0]+i, xy[1]+j)
            if v and 0 <= p[0] < 32 and 0 <= p[1] < 32:
                b = im.getpixel(p); im.putpixel(p, tuple((c*v+o*(255-v))//255 for c, o in zip(color, b))+(255,))
def drive(color, bars=0):
    im = tpl("drive"); d = ImageDraw.Draw(im); px = region(im, (14, 12), gold)
    d.rectangle([8, 18, 18, 23], fill=im.getpixel((20, 20)))
    for k in range(bars): d.rectangle([9+k*3, 19, 10+k*3, 22], fill=GREEN)
    if color == "empty": d.rectangle([9, 8, 22, 15], fill=(20, 22, 26))
    elif color: tint(im, px, color)
    return im
def core(color):
    im = tpl("storage_core")
    if color: tint(im, region(im, (16, 15), gold), color)
    return im
def chip(d, box, c):
    """A raised chip: light top and left, dark bottom."""
    x, y, X, Y = box; mix = lambda k, t: tuple(int(v+(t-v)*k) for v in c)
    d.rectangle(box, fill=c); d.line([x, y, X, y], fill=mix(.45, 255)); d.line([x, y, x, Y-1], fill=mix(.25, 255)); d.line([x, Y, X, Y], fill=mix(.35, 0))
def blade(*chips):
    im = tpl("blade"); d = ImageDraw.Draw(im)
    for box, c in chips: chip(d, box, c)
    out = Image.new("RGBA", (32, 32)); out.paste(im, (1, 1)); return out
INFINITY = ["..###....###..", ".#####..#####.", "##...####...##", "##....##....##", "##....##....##", "##...####...##", ".#####..#####.", "..###....###.."]
def infinity():
    """A drive with a gold rim, a tall dark window and a teal to violet infinity sign."""
    im = tpl("drive"); d = ImageDraw.Draw(im); a, b = TIERS["quantum"], VIOLET
    for y in range(2, 30):
        for x in range(1, 31):
            q = im.getpixel((x, y))
            near = [im.getpixel((x+i, y+j)) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))]
            if q[3] and lum(q) > 40 and (x < 7 or y < 4 or y > 28 or x > 25 or x-y > 17) and any(lum(n) < 20 for n in near): im.putpixel((x, y), GOLD+(255,))
    d.rectangle([8, 7, 23, 23], fill=(8, 9, 11)); d.rectangle([9, 8, 22, 22], fill=(20, 20, 28))
    for y, row in enumerate(INFINITY):
        for x, ch in enumerate(row):
            if ch == "#": im.putpixel((9+x, 11+y), tuple(a[k]+(b[k]-a[k])*x//13 for k in range(3))+(255,))
    return im
ANVIL = ["############", ".###########", "..#########.", "....#####...", ".....###....", ".....###....", "....#####...", "..#########.", "..#########."]  # to be added to Core's atlas as a glyph
def anvil():
    im = tpl("pattern")
    for y, row in enumerate(ANVIL):
        for x, ch in enumerate(row):
            if ch == "#": im.putpixel((10+x, 12+y), GOLD+(255,))
    return im
def on(base, name, color, xy, size): im = tpl(base); stamp(im, name, xy, color, size); return im
def card(n, c=GREEN): return on("card", n, c, (7, 7), 16)
def plate(n, c): return on("pattern", n, c, (8, 8), 15)
def module(n): return on("module", n, GREEN, (8, 8), 16)
RAIN = [(226, 84, 76), (240, 150, 60), (226, 200, 80), (92, 214, 146), (92, 150, 240), (168, 140, 255)]
xs = sorted({p[0] for p in region(tpl("drive"), (14, 12), gold)})
ICONS = [(f"{t}_drive", drive(c, k+1)) for k, (t, c) in enumerate(TIERS.items())] + [("creative_drive", drive(lambda x: RAIN[(x-xs[0])*6//len(xs)])), ("drive_housing", drive("empty")), ("portable_drive", tpl("portable_drive"))]
ICONS += [(f"{t}_storage_core", core(c)) for t, c in TIERS.items()] + [("wireless_terminal", tpl("wireless_terminal")), ("network_tool", tpl("network_tool")), ("link_key", tpl("link_key"))]
ICONS += [("basic_core", blade(((14, 12, 21, 17), STEEL))), ("quantum_core", blade(((14, 12, 21, 17), TIERS["quantum"]))), ("ram_blade", blade(*(((11+k*5, 12, 14+k*5, 17), GREEN) for k in range(3)))), ("battery_blade", blade(*(((11+k*4, 12, 12+k*4, 17), GOLD) for k in range(4))))]
ICONS += [("crafting_module", module("CRAFT_ALL")), ("pattern_module", module("ENCODE")), ("queue_module", module("LIST")), ("pattern_list_module", module("BOOK"))]
ICONS += [(f"{n}_upgrade", card(g, c)) for n, g, c in (("speed", "UPGRADE_SPEED", GREEN), ("capacity", "UPGRADE_CAPACITY", GREEN), ("efficiency", "ENERGY", GREEN), ("filter", "FILTER", GREEN), ("crafting", "CRAFT_ALL", GREEN), ("fuzzy", "TAG", GREEN), ("balance", "BALANCE", GREEN), ("range", "SIGNAL_ON", GREEN), ("overflow", "TRASH", RED), ("chunk", "PIN", VIOLET))]
ICONS += [("blank_pattern", tpl("pattern"))] + [(f"{n}_pattern", plate(g, c)) for n, g, c in (("crafting", "CRAFT_ALL", GREEN), ("processing", "SETTINGS", ORANGE), ("stonecutting", "CUBE", STEEL), ("smithing", "SHAPES", VIOLET))] + [("anvil_pattern", anvil())] + [("infinity_drive", infinity())]
def screen():
    """The front of a terminal: a dark screen in a thin green light."""
    im = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(im); d.rounded_rectangle((0, 0, 31, 31), 2, fill=(58, 140, 98)); d.rounded_rectangle((1, 1, 30, 30), 2, fill=(108, 240, 160)); d.rectangle((2, 2, 29, 29), fill=(38, 42, 50)); d.rectangle((3, 3, 28, 28), fill=(20, 23, 28)); return im, d
def terminal():
    im, d = screen(); d.rectangle((4, 5, 15, 6), fill=(92, 214, 146)); d.rectangle((24, 5, 27, 6), fill=(70, 76, 88))
    for k, c in enumerate(((232, 170, 60), (176, 184, 196), (222, 84, 72), (104, 200, 110), (170, 120, 226), (110, 116, 128), (236, 206, 84), (96, 150, 232), (214, 222, 230), (222, 130, 70), (96, 214, 204), (222, 84, 72), (176, 184, 196), (232, 170, 60), (104, 200, 110))):
        x, y = 4+k % 5*5, 9+k//5*5; d.rectangle((x, y, x+3, y+3), fill=tuple(int(v*.72) for v in c)); d.rectangle((x, y, x+2, y+2), fill=c)
    for k in range(4): d.rectangle((4+k*6, 25, 9+k*6-1, 26), fill=(92, 214, 146) if k == 0 else (70, 76, 88))
    return im
def item_display():
    im, d = screen(); d.rectangle((10, 5, 21, 16), fill=(140, 98, 34)); d.rectangle((11, 6, 20, 15), fill=(232, 184, 62)); d.rectangle((11, 6, 20, 6), fill=(255, 226, 128)); d.rectangle((11, 6, 11, 15), fill=(255, 226, 128))
    for x, rows in ((9, ("111", "100", "111", "101", "111")), (17, ("101", "101", "111", "001", "001"))):
        for j, r in enumerate(rows):
            for i, c in enumerate(r):
                if c == "1": d.rectangle((x+i*2, 19+j*2-j//5, x+i*2+1, 20+j*2), fill=(108, 240, 160))
    return im
def circuit(c, die):
    """A chip: the template's green traces and pins in the chip's color, and a colored die in the middle."""
    im = tpl("chip")
    for x in range(32):
        for y in range(32):
            p = im.getpixel((x, y)); k = lum(p)/185
            if p[3] > 128 and p[1] > p[0]+14: im.putpixel((x, y), tuple(min(255, int(v*min(k, 1.05))) for v in c)+(255,))
    chip(ImageDraw.Draw(im), (12, 12, 19, 19), die); return im
ICONS += [(n, tpl(n)) for n in ("mnemite_crystal", "mnemite_dust", "blank_wafer")] + [("logic_chip", circuit((226, 180, 72), (232, 190, 84))), ("memory_chip", circuit((92, 142, 236), (104, 152, 240))), ("quantum_chip", circuit((168, 140, 255), (112, 226, 214)))]
def book():
    """The guide book, with its cover light enough to stand out in a dark window."""
    im = tpl("guide_book")
    for x in range(32):
        for y in range(32):
            p = im.getpixel((x, y))
            if p[3] > 128 and 20 < lum(p) < 80 and p[1] < p[0]+14: im.putpixel((x, y), tuple(int(v*1.5+22) for v in p[:3])+(255,))
    return im
ICONS += [("guide_book", book())]
ICONS += [("terminal", terminal()), ("item_display", item_display())]
f = ImageFont.truetype("segoeui.ttf", 18); W = 8; s = Image.new("RGB", (W*190, (len(ICONS)+W-1)//W*196+16), (139, 139, 139)); d = ImageDraw.Draw(s)
for k, (n, im) in enumerate(ICONS):
    im.save(HERE/"out"/f"{n}.png"); x, y = k % W*190, k//W*196+12; j = im.resize((128, 128), Image.NEAREST); s.paste(j, (x+8, y), j); s.paste(im, (x+146, y+94), im)
    d.text((x+90, y+146), label(n), font=f, fill="white", anchor="mm")
s.save(HERE/"icon_sheet.png"); print(len(ICONS))
