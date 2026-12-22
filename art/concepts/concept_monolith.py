"""The Monolith set: machines, wafer parts, terminal and item icons. Arguments: output mod folder, BarelyCore folder."""
import copy, re
from concept_slim_buses import *
import concept_models as gen
CORE = Path(sys.argv[2])
M["goldblock"] = ((226, 184, 66), 5, 26, ""); M["off"] = ((52, 62, 60), 1, 4, ""); M["red"] = ((226, 84, 76), 3, 0, "glow"); M["white"] = ((214, 222, 228), 2, 0, "glow")
def glyph(name, size=16):
    cell = int(re.search(r"`Glyph\." + name + r"` \| (\d+)", (CORE/"docs/GLYPHS.md").read_text(encoding="utf-8")).group(1))
    a = Image.open(CORE/"common/src/main/resources/assets/barelycore/textures/gui/glyphs.png").convert("RGBA")
    x, y = cell % 8*32, cell//8*32; return a.crop((x, y, x+32, y+32)).getchannel("A").resize((size, size), Image.LANCZOS)
TINY = {"STORAGE": ["########", "########", "........", "########", "########", "........", "########", "########"],
        "CRAFT_ALL": ["##.##.##", "##.##.##", "........", "##.##.##", "##.##.##", "........", "##.##.##", "##.##.##"],
        "ENCODE": [".######.", ".#....#.", ".#.##.#.", ".#....#.", ".#.##.#.", ".#....#.", ".#....#.", ".######."],
        "LIST": ["##.#####", "##.#####", "........", "##.#####", "##.#####", "........", "##.#####", "##.#####"]}
def tiny(img, name, xy, col, k=1):
    d = ImageDraw.Draw(img)
    for y, row in enumerate(TINY[name]):
        for x, c in enumerate(row):
            if c == "#": d.rectangle([xy[0]+x*k, xy[1]+y*k, xy[0]+x*k+k-1, xy[1]+y*k+k-1], fill=tuple(col))
def stamp(img, name, xy, col, size=16): img.paste(Image.new("RGBA", (size, size), tuple(col)+(255,)), xy, glyph(name, size))
_p5, _m5 = gen.patch, gen.mat
def patch5(m, w, h):
    if m.startswith("tab:"):  # a terminal screen with its tab row: tab:<which>
        k = ["items", "craft", "pattern", "queue"].index(m.split(":")[1]); g = M["green"][0]; bg = M["ink"][0]; dim = sh(bg, 22)
        img = Image.new("RGBA", (w, h), bg+(255,)); d = ImageDraw.Draw(img)
        for i, n in enumerate(["STORAGE", "CRAFT_ALL", "ENCODE", "LIST"]):
            x = 4+i*12
            if i == k: d.rectangle([x-1, h-10, x+8, h-2], fill=dim); d.line([x-1, h-1, x+8, h-1], fill=g)
            tiny(img, n, (x, h-10), g if i == k else sh(bg, 60))
        body = Image.new("RGBA", (w, h-12), bg+(255,)); b = ImageDraw.Draw(body)
        cols = [(196,146,92),(150,156,164),(224,186,84),(120,190,110),(196,86,78),(110,160,214)]
        def cell(x, y, c=None):
            b.rectangle([x, y, x+5, y+5], fill=dim)
            if c: b.rectangle([x+1, y+1, x+4, y+4], fill=c)
        if k == 0: screen(b, w, h-12, g, bg, "grid")
        elif k == 3: screen(b, w, h-12, g, bg, "bars")
        else:
            y0 = 9
            for r in range(3):
                for c in range(3): cell(5+c*8, y0+r*8, cols[1] if (r+c) % 2 else (cols[0] if k == 1 else cols[2]))
            b.rectangle([31, y0+10, 35, y0+11], fill=g); b.polygon([(35, y0+7), (39, y0+10), (39, y0+11), (35, y0+14)], fill=g)
            b.rectangle([42, y0+6, 50, y0+15], fill=dim); b.rectangle([44, y0+8, 48, y0+13], fill=cols[2] if k == 1 else cols[5])
            b.rectangle([4, 3, 22, 4], fill=g)
        img.paste(body, (0, 0)); return img
    if m.startswith("pad:"):  # wafer face with a glyph on each side of the pipe
        _, n, col = m.split(":"); img = _p5("gun2", w, h); q = w//2
        for dx, dy in ((0, -1), (0, 1), (-1, 0), (1, 0)):
            x, y = q+dx*17, q+dy*17
            if n == "dots": tiny(img, "CRAFT_ALL", (x-4, y-4), M[col][0])
            else: d = ImageDraw.Draw(img); d.rectangle([x-(5 if dy else 1), y-(5 if dx else 1), x+(4 if dy else 0), y+(4 if dx else 0)], fill=M[col][0])
        return img
    return _p5(m, w, h)
gen.patch = patch5
def mat5(e, f):
    m = e["m"]
    if m.startswith("tab:") and f != "north": return "black"
    if m.startswith("pad:") and f != "up": return "gun2"
    return _m5(e, f)
gen.mat = mat5
def shell(light):
    e = [B([2, 0, 2], [14, .8, 14], "black")] + cham(.6, .8, 1.6, 15.4, 14.5, 15.4, "gun", .8)
    e += [B([1.3, 14.5, 1.3], [14.7, 14.9, 14.7], light)] + cham(.6, 14.9, .6, 15.4, 15.9, 15.4, "gun2", .8)
    return e + [B([.6, .8, .7], [1.8, 14.5, 1.6], "gun"), B([14.2, .8, .7], [15.4, 14.5, 1.6], "gun"), B([1.8, .8, .7], [14.2, 1.7, 1.6], "gun"), B([1.8, 1.7, 1.45], [14.2, 14.5, 1.6], "black")]
def rack(on):
    e = shell("green" if on else "off"); w, h = 5.8, 1.62
    for i, b in enumerate(BAYS):
        r, c = divmod(i, 2); X = 13.9-w-c*(w+.25); Y = 14.1-(r+1)*h-r*.25
        if b: e.append(B([X, Y, 1], [X+w, Y+h, 1.45], f"cell:{b[0]}:{b[1] if on else 'none'}:gun2"))
        else: e.append(B([X, Y, 1.4], [X+w, Y+h, 1.45], "ink"))
    for i, ch in enumerate(["green", "green", "d_quant", None]):
        X = 13.9-2.8-i*3.02; e.append(B([X, 2.1, 1.05 if ch else 1.4], [X+2.8, 4.3, 1.45], f"blade:{ch if on else 'off'}" if ch else "ink"))
    return e
def core():
    e = shell("green")
    for r in range(2):
        for i in range(6):
            X = 13.85-1.7-i*2.0; Y = 2.3+r*6.05; full = not (r == 0 and i > 3)
            e.append(B([X, Y, 1 if full else 1.4], [X+1.7, Y+5.7, 1.45], "gun2" if full else "ink"))
            if full: e.append(B([X+.6, Y+1, .92], [X+1.1, Y+1+[3.6, 2.4, 3, 1.6, 3.8, 2][(i+r*2) % 6], 1], "green"))
    return e
def assembler(on):
    l = "green" if on else "off"
    e = [B([2, 0, 2], [14, .8, 14], "black")] + cham(.6, .8, .6, 15.4, 3.4, 15.4, "gun", .8) + [B([1.3, 3.4, 1.3], [14.7, 3.8, 14.7], l), B([1.5, 3.8, 1.5], [14.5, 4, 14.5], "black")]
    e += [B([1.4, 3.8, 13.6], [14.6, 14.5, 14.6], "gun"), B([1.4, 4, 1.4], [14.6, 14.5, 13.6], "glass"), B([1.3, 14.5, 1.3], [14.7, 14.9, 14.7], l)] + cham(.6, 14.9, .6, 15.4, 15.9, 15.4, "gun2", .8)
    e += [B([4, 13.9, 7.2], [12, 14.5, 7.8], "gun2"), B([7.6, 11.4, 7.1], [8.4, 13.9, 7.9], "gun2")]
    return e + ([dict(b, m="goldblock") for b in item(8, 8, 7.5, 1.9)] + [B([7.7, 10.9, 7.2], [8.3, 11.4, 7.8], "green")] if on else [])
def terminal(t): return [B([5, 5, 2.2], [11, 11, 6.3], "gun"), B([3.5, 3.5, 1.5], [12.5, 12.5, 2.2], "gun"), B([.6, .6, 1.15], [15.4, 15.4, 1.5], "green"), B([1, 1, .55], [15, 15, 1.15], "gun2"), B([1.5, 1.5, .45], [14.5, 14.5, .55], f"tab:{t}", True)]
def pad(r, face, col): return [B([8-r, .35, 8-r], [8+r, .95, 8+r], face), B([8-r+.5, 0, 8-r+.5], [8+r-.5, .35, 8+r-.5], col), B([5.6, .95, 5.6], [10.4, 1.3, 10.4], "gun")]
def icon_set():
    c, g = M["gun2"][0], GREEN; K = (16, 17, 20); gold = (214, 172, 74); ink = M["ink"][0]; out = []
    def new(): i = Image.new("RGBA", (32, 32)); return i, ImageDraw.Draw(i)
    c = sh(c, 14)
    def drive(tc, n):
        i, d = new(); d.polygon([(7, 3), (21, 3), (25, 7), (25, 28), (7, 28)], fill=c, outline=K); d.line([8, 4, 20, 4], fill=sh(c, 30)); d.line([8, 5, 8, 27], fill=sh(c, 16)); d.line([24, 8, 24, 27], fill=sh(c, -22))
        d.rectangle([10, 8, 22, 16], fill=K)
        if tc: d.rectangle([11, 9, 21, 15], fill=tc); d.line([11, 9, 21, 9], fill=sh(tc, 36)); d.line([11, 15, 21, 15], fill=sh(tc, -36))
        for p in range(n): d.line([11+p*2, 19, 11+p*2, 21], fill=g)
        for x in range(10, 23, 3): d.rectangle([x, 24, x+1, 26], fill=gold)
        return i
    def chip(tc):
        i, d = new()
        for k in range(10, 22, 3):
            for r in ([k, 6, k+1, 25], [6, k, 25, k+1]): d.rectangle(r, fill=gold)
        d.rectangle([8, 8, 23, 23], fill=c, outline=K); d.line([9, 9, 22, 9], fill=sh(c, 30)); d.rectangle([11, 11, 20, 20], fill=K); d.rectangle([12, 12, 19, 19], fill=tc); d.line([12, 12, 19, 12], fill=sh(tc, 40)); d.line([12, 19, 19, 19], fill=sh(tc, -36)); return i
    def blade(kind):
        i, d = new(); b = M["graph"][0]; d.rectangle([3, 9, 28, 23], fill=b, outline=K); d.line([4, 10, 27, 10], fill=sh(b, 26)); d.rectangle([3, 7, 7, 25], fill=c, outline=K); d.line([4, 8, 4, 24], fill=sh(c, 28))
        if kind == "ram":
            for x in (10, 16, 22): d.rectangle([x, 12, x+3, 20], fill=K); d.rectangle([x+1, 13, x+2, 19], fill=g)
        else:
            col = (160, 166, 174) if kind == "basic" else TIER["quantum"]; d.rectangle([13, 12, 21, 20], fill=K); d.rectangle([14, 13, 20, 19], fill=col); d.line([14, 13, 20, 13], fill=sh(col, 40))
        for x in range(10, 27, 3): d.rectangle([x, 23, x+1, 24], fill=gold)
        return i
    def card(name, col=g):
        i, d = new(); d.polygon([(5, 4), (22, 4), (26, 8), (26, 28), (5, 28)], fill=c, outline=K); d.line([6, 5, 21, 5], fill=sh(c, 30)); d.line([6, 6, 6, 27], fill=sh(c, 16)); d.rectangle([7, 8, 24, 23], fill=K); stamp(i, name, (8, 8), col); d.rectangle([8, 25, 23, 26], fill=gold); return i
    def module(name):
        i, d = new(); d.rectangle([4, 6, 27, 25], fill=c, outline=K); d.line([5, 7, 26, 7], fill=sh(c, 30)); d.rectangle([6, 8, 25, 23], fill=K); stamp(i, name, (8, 8), g)
        for y in (11, 15, 19): d.rectangle([2, y, 3, y+1], fill=gold)
        return i
    def pattern(name, col):
        i, d = new(); d.rectangle([5, 5, 26, 26], fill=ink, outline=K); d.rectangle([6, 6, 25, 25], outline=sh(c, 10))
        for x, y in ((8, 8), (23, 8), (8, 23), (23, 23)): d.point((x, y), fill=col or sh(c, 10))
        if name: stamp(i, name, (8, 8), col)
        return i
    T = ["iron", "steel", "gold", "obsidian", "quantum"]
    for n, k in enumerate(T): out.append((k.capitalize()+" Drive", drive(TIER[k], n+1)))
    out.append(("Drive Housing", drive(None, 0)))
    for k in T: out.append((k.capitalize()+" Storage Core", chip(TIER[k])))
    out += [("Basic Core", blade("basic")), ("RAM Blade", blade("ram")), ("Quantum Core", blade("quantum"))]
    out += [("Speed Upgrade", card("UPGRADE_SPEED")), ("Capacity Upgrade", card("UPGRADE_CAPACITY")), ("Efficiency Upgrade", card("ENERGY")), ("Filter Upgrade", card("FILTER"))]
    out += [("Crafting Module", module("CRAFT_ALL")), ("Pattern Module", module("ENCODE")), ("Queue Module", module("LIST"))]
    out += [("Blank Pattern", pattern(None, None)), ("Crafting Pattern", pattern("CRAFT_ALL", g)), ("Processing Pattern", pattern("SETTINGS", (240, 150, 60))), ("Stonecutting Pattern", pattern("CUBE", (170, 176, 184))), ("Smithing Pattern", pattern("SHAPES", (168, 140, 255)))]
    i, d = new(); d.rectangle([7, 3, 24, 28], fill=c, outline=g); d.rectangle([9, 6, 22, 22], fill=K); stamp(i, "STORAGE", (10, 8), g, 12); d.rectangle([14, 25, 17, 26], fill=g); out.append(("Wireless Terminal", i))
    return out
if __name__ == "__main__":
    models = {"rack_on": rack(1), "rack_off": rack(0), "core": core(), "asm_on": assembler(1), "asm_off": assembler(0), **{f"t_{t}": on_pipe(terminal(t)) for t in ("items", "craft", "pattern", "queue")},
        "p_import": on_pipe(pad(5.5, "waf:in:blue", "blue")), "p_export": on_pipe(pad(5.5, "waf:out:orange", "orange")), "p_storage": on_pipe(pad(6.8, "waf:ring:green", "green")),
        "p_interface": on_pipe(pad(6.8, "pad:dots:white", "white")), "p_sensor": on_pipe(pad(5.5, "pad:bar:red", "red"))}
    bake("set", models)
    f = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 19); ic = icon_set(); s = Image.new("RGB", (1600, ((len(ic)+7)//8)*175+20), (92, 94, 102)); d = ImageDraw.Draw(s)
    for n, (name, i) in enumerate(ic):
        x, y = n % 8*200, n//8*175+14; j = i.resize((128, 128), Image.NEAREST); s.paste(j, (x+36, y), j); d.text((x+100, y+142), name, font=f, fill="white", anchor="mm")
    s.save("icons_set.png")
