"""Second round: rack with slim drives and blades, buses and terminal panels that sit on the pipe, flat item icons."""
import sys
from concept_models import *
import concept_models as gen
TIER = dict(iron=(196,202,210), steel=(112,140,178), gold=(224,178,70), obsidian=(116,84,170), quantum=(76,200,184))
LED = dict(ok=(96,214,146), types=(240,170,60), full=(226,74,70), none=(60,64,70))
M.update({"blue": ((92, 150, 240), 3, 0, "glow"), "orange": ((240, 150, 60), 3, 0, "glow"), "pane": ((120, 100, 190), 0, 0, "glass")})
base_patch = gen.patch
def patch2(m, w, h):
    if m.startswith("holo:"):
        src = m.split(":")[1]; img = Image.new("RGBA", (w, h), (70, 60, 120, 60)); d = ImageDraw.Draw(img); s = base_patch(f"scr:{src}:violet:ink", w, h); bg = M["ink"][0]
        for y in range(h):
            for x in range(w):
                p = s.getpixel((x, y))
                if p[:3] != bg: img.putpixel((x, y), p[:3]+(255,))
        d.rectangle([0, 0, w-1, h-1], outline=(190, 170, 255, 255)); return img
    if m.startswith("cell:"):
        _, t, led, sh_ = m.split(":"); img = base_patch(sh_, w, h); d = ImageDraw.Draw(img)
        if w > 8 and h >= 3:
            d.rectangle([w-5, 1, w-2, h-2], fill=TIER[t]); d.rectangle([2, h//2-1, 3, h//2], fill=LED[led]); d.line([6, h//2, w-8, h//2], fill=sh(M[sh_][0], -22))
        return img
    if m.startswith("blade:"):
        _, chip = m.split(":"); img = base_patch("graph", w, h); d = ImageDraw.Draw(img)
        if w > 5 and h > 4: d.rectangle([2, 1, w-3, h-4], fill=M[chip][0]); d.line([1, h-2, w-2, h-2], fill=(214,172,74))
        return img
    return base_patch(m, w, h)
gen.patch = patch2
def mat2(e, f):
    m = e["m"]
    if m.startswith("scr:") and f != "north": return "black"
    if m.startswith("holo:") and f != "north": return "pane"
    if m.startswith("cell:") and f not in ("north",): return m.split(":")[3]
    if m.startswith("blade:") and f != "north": return "graph"
    return m
gen.mat = mat2
BAYS = [("quantum","ok"),("obsidian","ok"),("gold","ok"),("gold","types"),("steel","full"),("steel","ok"),("iron","ok"),("iron","ok"),None,None]
def bays(z, zf, shell, accent, y0=5.3, y1=13.5):
    out = []; w, h = 5.35, (y1-y0-4*.35)/5
    for i, b in enumerate(BAYS):
        r, c = divmod(i, 2); X = 13.6-w-c*(w+.5); Y = y1-(r+1)*h-r*.35
        out.append(B([X, Y, zf if b else z-.04], [X+w, Y+h, z], f"cell:{b[0]}:{b[1]}:{shell}" if b else "black"))
    for i, ch in enumerate([accent, accent, "d_gold", None]):
        X = 13.6-2.5-i*2.88; out.append(B([X, y0-2.5, zf+.1 if ch else z-.04], [X+2.5, y0-.5, z], f"blade:{ch}" if ch else "ink"))
    return out
def on_pipe(els):  # the part shares the pipe's block: place it from the block above
    import copy; els = copy.deepcopy(els)
    for e in els:
        for k in "ab": e[k] = [e[k][0], e[k][1]-16, e[k][2]]
        if e["rot"]: o = e["rot"]["origin"]; e["rot"] = {**e["rot"], "origin": [o[0], o[1]-16, o[2]]}
    return els
def buses(shell, trim):
    ring = lambda r, y, g, h=.45: B([8-r, y, 8-r], [8+r, y+h, 8+r], g)
    imp = [B([2.5, 0, 2.5], [13.5, 1.3, 13.5], shell), ring(4.6, 1.3, "blue"), B([4, 1.75, 4], [12, 3.1, 12], shell), B([5.2, 3.1, 5.2], [10.8, 4.6, 10.8], trim)]
    exp = [B([6.1, 0, 6.1], [9.9, 1.3, 9.9], trim), B([4.9, 1.3, 4.9], [11.1, 2.5, 11.1], shell), ring(3.4, 2.5, "orange"), B([3.6, 2.95, 3.6], [12.4, 4.6, 12.4], shell)]
    sto = [B([1, 0, 1], [15, 1, 15], shell), ring(6.4, 1, "green", .35), B([2, 1.35, 2], [14, 2.2, 14], trim), B([5, 2.2, 5], [11, 4.6, 11], shell)]
    return dict(bus_import=on_pipe(imp), bus_export=on_pipe(exp), bus_storage=on_pipe(sto))
hub = lambda m, z=2.6: B([5, 5, z], [11, 11, 6.3], m)
def frame(x0, y0, x1, y1, z0, z1, t, m): return [B([x0, y1-t, z0], [x1, y1, z1], m), B([x0, y0, z0], [x1, y0+t, z1], m), B([x0, y0+t, z0], [x0+t, y1-t, z1], m), B([x1-t, y0+t, z0], [x1, y1-t, z1], m)]
def t_mono(s):   # a dark slab that floats off its bracket, light spilling out behind it
    return [hub("gun"), B([3.2, 3.2, 1.9], [12.8, 12.8, 2.6], "gun"), B([.5, .5, 1.5], [15.5, 15.5, 1.9], "green"), B([1, 1, .5], [15, 15, 1.5], "gun2")] + [B([1.7, 1.7, .38], [14.3, 14.3, .5], s, True)]
def t_por(s):    # a white tablet leaning back on its arm
    r = tilt(22.5, [8, 2, 1]); return [hub("white2", 5.2), B([6.4, 6, 3.4], [9.6, 8.4, 5.2], "graph"), B([1, 1.6, .3], [15, 13.8, 1.1], "white", rot=r), B([1.9, 2.9, .18], [14.1, 13, .3], s, True, rot=r), B([7, 1.95, .2], [9, 2.4, .3], "cyan", rot=r)]
def t_vit(s):    # a clear pane held by two clips, the list drawn in light
    return [hub("ink"), B([2, 7.2, 1.6], [14, 8.8, 2.6], "ink"), B([1.2, 6.4, .5], [2.4, 9.6, 1.9], "gun2"), B([13.6, 6.4, .5], [14.8, 9.6, 1.9], "gun2"), B([1, .8, .8], [15, 15.2, 1.1], s), B([1, .4, .7], [15, .8, 1.2], "violet")]
def t_stu(s):    # a small radio: walnut case, screen, two knobs
    e = [hub("alu2"), B([.6, 1.6, .5], [2, 14.4, 2.6], "walnut"), B([14, 1.6, .5], [15.4, 14.4, 2.6], "walnut"), B([2, 1.9, .9], [14, 14.1, 2.6], "alu"), B([2.6, 5, .75], [13.4, 13.5, .9], s, True)]
    for x in (11.8, 9): e += [B([x-.8, 2.7, .3], [x+.8, 4.1, .9], "alu2"), B([x-.15, 3.5, .2], [x+.15, 4.1, .3], "black")]
    return e + [B([3, 3, .7], [3.7, 3.7, .9], "amber")]
L = {
 "mono": ("gun2", "gun", "green", "ink", mono_shell, 1.6, 1.0, t_mono), "porcelain": ("white2", "graph", "cyan", "graph", por_shell, 1.4, .8, t_por),
 "vitrine": ("gun2", "ink", "violet", "ink", None, 1.5, .9, t_vit), "studio": ("alu", "alu2", "amber", "black", stu_shell, 1.15, .7, t_stu)}
def vit_shell():
    f = [e for e in vit_frame() if e["m"] != "black" and e["m"] != "glass"]
    return f + [B([1.6, 1.6, 1.8], [14.4, 14.6, 14.4], "ink"), B([1, 1.6, .7], [15, 14.6, .75], "glass")]
def shell_front(ns):
    if ns == "mono": return [B([2, 2.2, 1.6], [14, 13.9, 1.75], "black")]
    if ns == "studio": return [B([2.2, 2.2, 1.15], [13.8, 14.4, 1.3], "black")]
    return []
def icons(shell, trim, acc):
    """32 pixel flat icons: five drives, three blades, an upgrade card, a pattern."""
    c, t, a = M[shell][0], M[trim][0], M[acc][0]; K = (16, 17, 20); out = []
    def new(): i = Image.new("RGBA", (32, 32)); return i, ImageDraw.Draw(i)
    for n, (k, tc) in enumerate(TIER.items()):
        i, d = new()
        d.polygon([(7, 3), (21, 3), (25, 7), (25, 28), (7, 28)], fill=c, outline=K)
        d.line([8, 4, 20, 4], fill=sh(c, 26)); d.line([8, 5, 8, 27], fill=sh(c, 14)); d.line([24, 8, 24, 27], fill=sh(c, -22)); d.line([8, 27, 24, 27], fill=sh(c, -26))
        d.rectangle([10, 8, 22, 16], fill=K); d.rectangle([11, 9, 21, 15], fill=tc); d.line([11, 9, 21, 9], fill=sh(tc, 36)); d.line([11, 15, 21, 15], fill=sh(tc, -36))
        for p in range(n+1): d.rectangle([11+p*2+(p//9), 19, 11+p*2, 21], fill=a)
        for x in range(10, 23, 3): d.rectangle([x, 24, x+1, 26], fill=(214,172,74))
        out.append(i)
    for chips, col in ((1, (150,156,164)), (3, a), (1, TIER["quantum"])):
        i, d = new(); g = M["graph"][0]
        d.rectangle([3, 9, 28, 23], fill=g, outline=K); d.line([4, 10, 27, 10], fill=sh(g, 24)); d.rectangle([3, 7, 7, 25], fill=c, outline=K); d.line([4, 8, 4, 24], fill=sh(c, 24))
        if chips == 1: d.rectangle([13, 12, 21, 20], fill=K); d.rectangle([14, 13, 20, 19], fill=col); d.line([14, 13, 20, 13], fill=sh(col, 40))
        else:
            for x in (10, 16, 22): d.rectangle([x, 12, x+3, 20], fill=K); d.rectangle([x+1, 13, x+2, 19], fill=col)
        for x in range(10, 27, 3): d.rectangle([x, 23, x+1, 24], fill=(214,172,74))
        out.append(i)
    i, d = new(); d.polygon([(8, 6), (20, 6), (24, 10), (24, 26), (8, 26)], fill=c, outline=K); d.line([9, 7, 19, 7], fill=sh(c, 24)); d.rectangle([11, 11, 21, 20], fill=K)
    d.polygon([(16, 12), (20, 16), (17, 16), (17, 19), (15, 19), (15, 16), (12, 16)], fill=a); d.rectangle([10, 23, 22, 24], fill=(214,172,74)); out.append(i)
    i, d = new(); d.rectangle([6, 6, 25, 25], fill=M["ink"][0], outline=K); d.rectangle([7, 7, 24, 24], outline=t if sum(t) > 200 else sh(t, 40))
    for y in range(3):
        for x in range(3): d.rectangle([9+x*3, 11+y*3, 10+x*3, 12+y*3], fill=a if (x+y) % 2 == 0 else sh(M["ink"][0], 30))
    d.rectangle([19, 13, 22, 16], fill=(224,178,70)); out.append(i)
    s = Image.new("RGBA", (5*36, 2*36))
    for n, i in enumerate(out): s.paste(i, (n % 5*36+2, n//5*36+2), i)
    return s
if __name__ == "__main__":
    for ns, (shell, trim, acc, bg, sf, z, zf, term) in L.items():
        sf = sf or vit_shell; body = [e for e in sf()]
        if ns == "porcelain": body = [e for e in body]
        scr, scr2 = (f"holo:{k}" if ns == "vitrine" else f"scr:{k}:{acc}:{bg}" for k in ("grid", "bars"))
        cellm = {"mono": "gun2", "porcelain": "white2", "vitrine": "gun2", "studio": "alu2"}[ns]
        bake(ns, {"rack2": body + shell_front(ns) + bays(1.8 if ns == "vitrine" else z, 1.0 if ns == "vitrine" else zf, cellm, acc), "term1": on_pipe(term(scr)), "term2": on_pipe(term(scr2)), **buses(shell if ns != "vitrine" else "gun2", trim)})
        icons(shell, trim, acc).resize((900, 360), Image.NEAREST).save(f"icons_{ns}.png")
