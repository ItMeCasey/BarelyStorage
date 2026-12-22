"""Theme concepts for Barely Storage: four looks, the same four machines."""
import json, math, random, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
OUT = Path(sys.argv[1]); PPU = 4
FACES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
GREEN = (96, 214, 146)
# name: color, grain, edge strength, kind
M = {
 "gun": ((50, 53, 59), 2, 14, ""), "gun2": ((66, 70, 78), 2, 16, ""), "black": ((20, 22, 26), 1, 5, ""), "ink": ((28, 30, 35), 1, 8, ""),
 "white": ((222, 224, 226), 2, 14, ""), "white2": ((196, 199, 204), 2, 12, ""), "graph": ((42, 45, 51), 2, 10, ""),
 "walnut": ((112, 72, 46), 4, 16, "wood"), "alu": ((176, 178, 180), 3, 18, "brush"), "alu2": ((138, 141, 145), 3, 16, "brush"),
 "green": (GREEN, 3, 0, "glow"), "amber": ((255, 178, 84), 3, 0, "glow"), "cyan": ((112, 214, 236), 3, 0, "glow"), "ice": ((214, 236, 255), 2, 0, "glow"),
 "violet": ((168, 140, 255), 3, 0, "glow"), "glass": ((150, 190, 205), 0, 0, "glass"),
 "d_iron": ((176, 182, 190), 3, 16, "drive"), "d_steel": ((112, 134, 164), 3, 16, "drive"), "d_gold": ((214, 172, 74), 3, 16, "drive"),
 "d_obs": ((74, 60, 104), 3, 16, "drive"), "d_quant": ((82, 190, 178), 3, 16, "drive"),
}
def sh(c, a): return tuple(max(0, min(255, round(v + a))) for v in c[:3])
def screen(d, w, h, accent, bg, kind):
    d.rectangle([0, 0, w-1, h-1], fill=bg)
    dim = tuple(int(b*.72 + a*.28) for a, b in zip(accent, bg))
    if kind == "grid":
        d.rectangle([3, 3, w*0.55, 4], fill=accent); d.rectangle([w-7, 3, w-4, 4], fill=dim)
        cols = [(196,146,92),(150,156,164),(224,186,84),(120,190,110),(196,86,78),(110,160,214),(170,130,206),(216,216,216)]
        r = random.Random(7); n = max(4, (w-5)//6); x0 = (w - (n*6-2))//2
        y = 8
        while y + 4 < h-2:
            for i in range(n):
                x = x0+i*6; d.rectangle([x, y, x+3, y+3], fill=dim)
                if r.random() < .82:
                    c = r.choice(cols); d.rectangle([x+1, y, x+2, y+3], fill=c); d.rectangle([x, y+1, x+3, y+2], fill=c)
            y += 6
    if kind == "bars":
        r = random.Random(3); y = 3
        while y+2 < h-2:
            d.rectangle([3, y, w-4, y+1], fill=dim); d.rectangle([3, y, 3+int((w-7)*r.uniform(.3,.95)), y+1], fill=accent); y += 4
def patch(m, w, h):
    img = Image.new("RGBA", (w, h)); d = ImageDraw.Draw(img)
    if m.startswith("scr:"):
        _, kind, acc, bg = m.split(":"); screen(d, w, h, M[acc][0], M[bg][0], kind); return img
    c, g, e, kind = M[m]; rng = random.Random(f"{m}{w}x{h}")
    if kind == "glass":
        d.rectangle([0, 0, w-1, h-1], fill=c+(38,), outline=c+(120,)); 
        for o in (w//4, w//4+3): d.line([o, h-2, o+h, 1], fill=(255, 255, 255, 60))
        return img
    for y in range(h):
        row = rng.uniform(-g*1.6, g*1.6) if kind == "brush" else 0
        for x in range(w):
            v = rng.uniform(-g, g)*(.4 if kind == "brush" else 1) + row + (6 - 12*y/max(1, h-1) if h > 20 else 0)
            if kind == "wood": v += 9*math.sin(x*1.15 + 1.6*math.sin(y*.11)) + (-10 if x % 13 == 0 else 0)
            img.putpixel((x, y), sh(c, v)+(255,))
    if kind == "glow" and min(w, h) >= 4: d.rectangle([1, 1, w-2, h-2], fill=sh(c, 28))
    if e and w > 3 and h > 3:
        d.line([0, 0, w-1, 0], fill=sh(c, e)); d.line([0, h-1, w-1, h-1], fill=sh(c, -e)); d.line([w-1, 1, w-1, h-1], fill=sh(c, -e*.6)); d.line([0, 1, 0, h-2], fill=sh(c, e*.5))
    if kind == "drive" and w >= 12 and h >= 5:
        d.rectangle([w-6, h//2-1, w-3, h//2], fill=(24, 26, 30)); d.rectangle([2, h//2-1, 3, h//2], fill=GREEN)
    return img
def B(a, b, m, glow=False, rot=None, **f): return dict(a=a, b=b, m=m, glow=glow or M.get(m, (0,0,0,""))[3] == "glow" , rot=rot, f=f)
def cham(x0, y0, z0, x1, y1, z1, m, c=1):
    return [B([x0+c, y0, z0], [x1-c, y1, z1], m), B([x0, y0+.02, z0+c], [x1, y1-.02, z1-c], m)]
def tilt(ang, o): return {"origin": o, "axis": "x", "angle": ang}
DR = ["d_quant", "d_obs", "d_gold", "d_gold", "d_steel", "d_steel", "d_iron", None]
def drives(x0, x1, y0, y1, z, zf, cols=2, rows=4, gap=.45, empty="black"):
    out = []; w = (x1-x0-gap*(cols-1))/cols; h = (y1-y0-gap*(rows-1))/rows
    for i in range(cols*rows):
        r, c = divmod(i, cols); X = x1-(c+1)*w-c*gap; Y = y1-(r+1)*h-r*gap; k = DR[i % 8]
        out.append(B([X, Y, zf if k else z-.05], [X+w, Y+h, z], k or empty))
    return out
def item(cx, cy, cz, r=1.6): return [B([cx-r, cy-r, cz-r], [cx+r, cy+r, cz+r], "d_gold", rot={"origin": [cx, cy, cz], "axis": "y", "angle": 45})]

# ---- 1 Monolith: pipe gunmetal, one line of light under a floating lid
def mono_shell(front=True):
    e = [B([2, 0, 2], [14, 1, 14], "black")] + cham(.5, 1, 1.75, 15.5, 13.9, 15.5, "gun")
    e += [B([1.2, 13.9, 1.2], [14.8, 14.5, 14.8], "green")] + cham(.5, 14.5, .5, 15.5, 16, 15.5, "gun2")
    e += [B([.5, 1, .6], [2, 13.9, 1.75], "gun"), B([14, 1, .6], [15.5, 13.9, 1.75], "gun"), B([2, 1, .6], [14, 2.2, 1.75], "gun")]
    return e
def mono():
    rack = mono_shell() + [B([2, 2.2, 1.6], [14, 13.9, 1.75], "black")] + drives(2.5, 13.5, 2.8, 13.4, 1.6, .95)
    term = [B([2, 0, 2], [14, 1, 14], "black")] + cham(.5, 1, .5, 15.5, 5, 15.5, "gun") + [B([1.2, 5, 1.2], [14.8, 5.5, 14.8], "green")]
    term += cham(.5, 5.5, 7.5, 15.5, 16, 15.5, "gun2") + [B([.5, 5.5, 2.1], [15.5, 16.4, 4.6], "gun2", rot=tilt(22.5, [8, 5.5, 2.1])), B([1.5, 6.4, 1.95], [14.5, 15.6, 2.1], "scr:grid:green:ink", True, rot=tilt(22.5, [8, 5.5, 2.1]))]
    asm = [B([2, 0, 2], [14, 1, 14], "black")] + cham(.5, 1, .5, 15.5, 4.5, 15.5, "gun") + [B([3, 4.5, 3], [13, 4.9, 12], "black"), B([3, 4.5, 2.4], [13, 4.85, 2.8], "green")]
    asm += [B([1.2, 4.5, 12.5], [14.8, 13.9, 14.8], "gun")] + [B([1.4, 4.5, 1.4], [14.6, 13.9, 12.5], "glass")] + item(8, 9, 7.5) + [B([1.2, 13.9, 1.2], [14.8, 14.5, 14.8], "green")] + cham(.5, 14.5, .5, 15.5, 16, 15.5, "gun2")
    core = mono_shell() + [B([2, 2.2, 1.6], [14, 13.9, 1.75], "black")] + [B([2.6+i*1.85, 3, .9], [3.6+i*1.85, 13.1, 1.6], "gun2") for i in range(6)] + [B([3.7+i*1.85, 3+i, 1.5], [4.35+i*1.85, 6.5+i*1.2, 1.6], "green") for i in range(5)]
    return dict(rack=rack, terminal=term, assembler=asm, core=core)

# ---- 2 Porcelain: a white shell folded round a graphite body
def por_shell():
    e = [B([2.2, 0, 2.2], [13.8, .8, 13.8], "black"), B([1.6, 1.6, 1.4], [14.4, 14.4, 15], "graph")]
    e += [B([1, .8, .6], [15, 1.8, 15.4], "white"), B([1, 14.4, .6], [15, 15.8, 15.4], "white"), B([.4, 1.6, .6], [1.8, 15, 15.4], "white"), B([14.2, 1.6, .6], [15.6, 15, 15.4], "white")]
    return e
def porcelain():
    rack = por_shell() + drives(2.6, 13.4, 3.4, 13.8, 1.4, .95, cols=1, rows=6, gap=.4) + [B([6, 2.2, 1.3], [10, 2.7, 1.4], "green")]
    term = [B([3, 0, 5.5], [13, .8, 15], "white"), B([6.4, .8, 12.2], [9.6, 6, 13.6], "white2"), B([4, 4, 11.2], [12, 12, 16], "white2"), B([.4, 3.4, 9.2], [15.6, 15.4, 11.2], "white"), B([1.2, 4.3, 9.05], [14.8, 14.6, 9.2], "scr:grid:cyan:graph", True), B([7.2, 3.7, 9.1], [8.8, 4, 9.2], "cyan"), B([2.6, .02, 1.2], [13.4, .6, 4.6], "graph")]
    asm = por_shell()[:1] + [B([1, .8, .6], [15, 4.6, 15.4], "white"), B([1, 12.6, .6], [15, 15.8, 15.4], "white"), B([1.6, 4.6, 12.6], [14.4, 12.6, 15], "graph"), B([1.7, 4.6, 1.3], [14.3, 12.6, 12.6], "glass"), B([5, 12, 5], [11, 12.6, 10], "graph"), B([6.5, 11.2, 6.2], [9.5, 12, 8.8], "cyan"), B([3, 4.6, 3.5], [13, 5, 11.5], "graph")] + item(8, 7.4, 7.5) + [B([6, 2.5, .5], [10, 3, .6], "cyan")]
    core = por_shell() + [B([2.8, 3.2+i*1.75, .9], [13.2, 4.2+i*1.75, 1.4], "white2") for i in range(6)] + [B([3.2, 4.25+i*1.75, 1.3], [6+((i*5) % 7), 4.65+i*1.75, 1.4], "cyan") for i in range(5)]
    return dict(rack=rack, terminal=term, assembler=asm, core=core)

# ---- 3 Vitrine: a thin frame, glass, and the drives glowing inside
def vit_frame(y1=16):
    e = [B([.6, 0, .6], [15.4, 1.6, 15.4], "ink"), B([.6, y1-1.4, .6], [15.4, y1, 15.4], "ink")]
    for x in (.6, 14.4):
        for z in (.6, 14.4): e.append(B([x, 1.6, z], [x+1, y1-1.4, z+1], "gun2"))
    return e + [B([1, 1.6, .9], [15, y1-1.4, 15.1], "glass"), B([2, 1.6, 2], [14, 1.8, 14], "black"), B([2.2, 1.6, 1.5], [13.8, 2, 1.9], "violet")]
def vitrine():
    rack = vit_frame()
    for i, k in enumerate(["d_quant", "d_obs", "d_gold", "d_gold", "d_steel", "d_iron"]):
        y = 2.5+i*2; rack += [B([3, y, 3], [13, y+1.2, 13], k), B([3.6, y+1.2, 3.6], [12.4, y+1.35, 12.4], ["cyan", "violet", "amber", "amber", "ice", "ice"][i])]
    term = [B([2.5, 0, 8], [13.5, 1.2, 16], "ink"), B([3.2, 1.2, 11.2], [12.8, 1.5, 12.8], "violet"), B([4, 3, 12.7], [12, 13, 16], "gun2"), B([.6, 1.5, 11.3], [15.4, 15.6, 12.7], "ink"), B([1, 2, 11.15], [15, 15.2, 11.3], "scr:grid:violet:ink", True)]
    asm = vit_frame() + [B([5, 12.6, 5], [11, 14.6, 11], "gun2"), B([6.6, 11.6, 6.6], [9.4, 12.6, 9.4], "violet"), B([4, 1.8, 4], [12, 3, 12], "gun2")] + item(8, 7, 8, 1.8)
    core = vit_frame() + [B([5.5, 1.8, 5.5], [10.5, 14.6, 10.5], "ink")] + [B([5.2, 3+i*2.2, 5.2], [10.8, 3.8+i*2.2, 10.8], "violet") for i in range(5)] + [B([3.6, 3.95+i*2.2, 3.6], [12.4, 4.35+i*2.2, 12.4], "gun2") for i in range(5)]
    return dict(rack=rack, terminal=term, assembler=asm, core=core)

# ---- 4 Studio: walnut cheeks, brushed aluminum, amber display
def stu_shell():
    e = [B([x, 0, z], [x+1.6, 1, z+1.6], "black") for x in (1.6, 12.8) for z in (2, 12.4)]
    return e + [B([.4, 1, .6], [1.9, 16, 15.4], "walnut"), B([14.1, 1, .6], [15.6, 16, 15.4], "walnut"), B([1.9, 1.4, 1.3], [14.1, 15.6, 15], "alu")]
def studio():
    knob = lambda x, y, r=.9: [B([x-r, y-r*.6, .5], [x+r, y+r*.6, 1.3], "alu2"), B([x-r*.6, y-r, .52], [x+r*.6, y+r, 1.3], "alu2"), B([x-.15, y+.2, .45], [x+.15, y+r, .5], "black")]
    rack = stu_shell() + [B([2.5, 5, 1.15], [13.5, 15, 1.3], "black")] + drives(2.9, 13.1, 5.4, 14.6, 1.15, .8) + knob(12, 3.1) + [B([3, 2.7, 1.2], [8.6, 3.5, 1.3], "scr:bars:amber:black", True)]
    term = stu_shell()[:4] + [B([.4, 1, .6], [1.9, 7, 15.4], "walnut"), B([14.1, 1, .6], [15.6, 7, 15.4], "walnut"), B([.4, 7, 6], [1.9, 15.6, 15.4], "walnut"), B([14.1, 7, 6], [15.6, 15.6, 15.4], "walnut"), B([1.9, 1.4, 1.3], [14.1, 6, 15], "alu"), B([1.9, 6, 7.5], [14.1, 15, 15], "alu"),
      B([1.9, 6, 1.4], [14.1, 16, 3], "alu", rot=tilt(22.5, [8, 6, 1.4])), B([2.6, 6.8, 1.25], [13.4, 15.2, 1.4], "scr:grid:amber:black", True, rot=tilt(22.5, [8, 6, 1.4]))] + knob(11.9, 3.7) + knob(9.2, 3.7, .6) + [B([3, 3.4, 1.1], [3.7, 4.1, 1.3], "amber")]
    asm = stu_shell()[:6] + [B([1.9, 1.4, 1.3], [14.1, 4.6, 15], "alu"), B([1.9, 13, 1.3], [14.1, 15.6, 15], "alu"), B([1.9, 4.6, 12.5], [14.1, 13, 15], "alu2"), B([1.95, 4.6, 1.7], [14.05, 13, 12.5], "glass"), B([4, 4.6, 3.5], [12, 5, 11.5], "black"), B([7.3, 10.6, 6.8], [8.7, 13, 8.2], "alu2"), B([7.5, 10.2, 7], [8.5, 10.6, 8], "amber")] + item(8, 7.4, 7.5) + knob(12, 3)
    core = stu_shell() + [B([2.5, 5, 1.15], [13.5, 15, 1.3], "black")] + [B([3.1, 5.6+i*1.55, .9], [12.9, 6.3+i*1.55, 1.15], "alu2") for i in range(6)] + [B([3, 2.7, 1.2], [8.6, 3.5, 1.3], "scr:bars:amber:black", True)] + knob(12, 3.1)
    return dict(rack=rack, terminal=term, assembler=asm, core=core)

def items(shell, edge, glow):
    out = []
    for i, k in enumerate(["d_iron", "d_steel", "d_gold", "d_obs", "d_quant"]):
        x = 27-i*6.4
        out += [B([x, 0, 5], [x+5, 8.6, 6.6], shell), B([x+.5, 1.2, 4.7], [x+4.5, 5.4, 5], k[0:] ), B([x+.5, 6, 4.8], [x+4.5, 8, 5], "black"), B([x+.9, 6.7, 4.7], [x+1.4+i*.75, 7.3, 4.8], glow), B([x+1, 8.6, 5.3], [x+4, 9, 6.3], edge)]
    out += [B([-5.6, 0, 5], [.2, 7.4, 5.8], "graph"), B([-4.4, 2, 4.4], [-1, 5.4, 5], edge), B([-3.6, 2.8, 4.25], [-1.8, 4.6, 4.4], glow), B([-5.2, 6.2, 4.7], [-.2, 6.9, 5], "d_gold")]
    out += [B([-11, 0, 5], [-7, 5.6, 5.6], shell), B([-10.4, 2, 4.8], [-7.6, 4.8, 5], "black"), B([-9.6, 2.7, 4.65], [-8.4, 4.1, 4.8], glow), B([-10.6, .3, 4.9], [-7.4, 1, 5], "d_gold")]
    return out + [B([-16, 0, 5], [-12.2, 5.6, 5.4], "ink"), B([-15.6, .5, 4.85], [-12.6, 5.1, 5], "scr:grid:"+glow+":black", True)]
LOOK = dict(mono=("gun2", "gun", "green"), porcelain=("white", "white2", "cyan"), vitrine=("ink", "gun2", "violet"), studio=("alu", "walnut", "amber"))
def size(e, f): return tuple(max(1, math.ceil((e["b"][i]-e["a"][i])*PPU-1e-6)) for i in FACES[f])
def mat(e, f):
    if e["m"].startswith("scr:") and f != "north": return "black"
    if e["m"].startswith("d_") and f not in ("north",) : return e["m"]
    return e["m"]
def bake(ns, models):
    keys = sorted({(mat(e, f), *size(e, f)) for m in models.values() for e in m for f in FACES}, key=lambda k: (-k[2], -k[1], k[0]))
    n = 128
    while True:
        sp, x, y, r = {}, 0, 0, 0
        for k in keys:
            if x+k[1] > n: x, y, r = 0, y+r, 0
            sp[k] = (x, y); x += k[1]; r = max(r, k[2])
        if y+r <= n: break
        n *= 2
    at = Image.new("RGBA", (n, n))
    for k, s in sp.items(): at.paste(patch(*k), s)
    base = OUT/"src/main/resources/assets"/ns
    for d in ("textures/block", "models/block", "blockstates"): (base/d).mkdir(parents=True, exist_ok=True)
    at.save(base/"textures/block/atlas.png"); u = 16/n
    for name, m in models.items():
        els = []
        for e in m:
            fs = {}
            for f in FACES:
                w, h = size(e, f); X, Y = sp[(mat(e, f), w, h)]; fs[f] = {"uv": [X*u, Y*u, (X+w)*u, (Y+h)*u], "texture": "#a"}
            el = {"from": e["a"], "to": e["b"], "faces": fs}
            if e["glow"]: el["light_emission"] = 15
            if e["rot"]: el["rotation"] = e["rot"]
            els.append(el)
        (base/f"models/block/{name}.json").write_text(json.dumps({"textures": {"a": f"{ns}:block/atlas", "particle": f"{ns}:block/atlas"}, "elements": els}))
        (base/f"blockstates/{name}.json").write_text(json.dumps({"variants": {"": {"model": f"{ns}:block/{name}"}}}))
        print(ns, name, len(els))
for ns, fn in dict(mono=mono, porcelain=porcelain, vitrine=vitrine, studio=studio).items(): bake(ns, {**fn(), "items": items(*LOOK[ns])})
