"""Fourth round, Monolith: slim buses. The pipe runs straight to the machine and the bus is a thin part around it."""
from concept_parts import *
import concept_models as gen
_p, _m = gen.patch, gen.mat
def patch4(m, w, h):
    if not m.startswith("waf:"): return _p(m, w, h)
    _, way, col = m.split(":"); img = _p("gun2", w, h); d = ImageDraw.Draw(img); c = M[col][0]; q = w//2
    if way == "ring":
        d.rectangle([4, 4, w-5, h-5], outline=c, width=2); return img
    top = Image.new("RGBA", (w, h)); t = ImageDraw.Draw(top)  # one arrow above the middle, then turned to the four sides
    for i in range(6):
        y = (q-13-i) if way == "in" else (q-19+i)
        for x in (q-2-i, q+i): t.rectangle([x, y, x+1, y+1], fill=c)
    for k in range(4): r = top.rotate(90*k); img.paste(r, (0, 0), r)
    return img
gen.patch = patch4
gen.mat = lambda e, f: "gun2" if e["m"].startswith("waf:") and f != "up" else _m(e, f)
def hoop(r, y, h, t, m): return [B([8-r, y, 8-r], [8+r, y+h, 8-r+t], m), B([8-r, y, 8+r-t], [8+r, y+h, 8+r], m), B([8-r, y, 8-r+t], [8-r+t, y+h, 8+r-t], m), B([8+r-t, y, 8-r+t], [8+r, y+h, 8+r-t], m)]
def spokes(r, y, h, m, t=.35): return [B([8-r, y, 8-t], [8+r, y+h, 8+t], m), B([8-t, y+.01, 8-r], [8+t, y+h-.01, 8+r], m)]
def halo():
    foot = lambda r: [B([8-r, 0, 8-r], [8+r, .4, 8+r], "gun2")]
    imp = foot(2.8) + hoop(5.6, 1.9, .55, .55, "blue") + spokes(5.2, 2, .35, "gun2")
    exp = foot(2.8) + hoop(3.4, 1.3, .5, .5, "orange") + hoop(3.4, 2.9, .5, .5, "orange") + spokes(3, 1.4, .3, "gun2") + spokes(3, 3, .3, "gun2")
    sto = foot(2.8) + hoop(6.9, 0, .55, .55, "green") + spokes(6.5, .05, .35, "gun2", .5)
    return imp, exp, sto
def prongs():
    def legs(r, y, t, m): return [B([8+sx*r-t, 0, 8-t] if ax else [8-t, 0, 8+sx*r-t], [8+sx*r+t, y, 8+t] if ax else [8+t, y, 8+sx*r+t], m) for ax in (0, 1) for sx in (-1, 1)]
    def tips(r, t, m, y0=0, y1=.9): return [dict(e, a=[e["a"][0]-.08, y0, e["a"][2]-.08], b=[e["b"][0]+.08, y1, e["b"][2]+.08]) for e in legs(r, 1, t, m)]
    collar = lambda: [B([4.95, 3.7, 4.95], [11.05, 4.3, 11.05], "gun2")]
    imp = collar() + spokes(5.8, 3.75, .5, "gun2", .4) + legs(5.6, 3.8, .35, "gun2") + tips(5.6, .35, "blue")
    exp = collar() + legs(2.6, 3.7, .35, "gun2") + tips(2.6, .35, "orange", .5, 2.6)
    sto = collar() + spokes(6.6, 3.75, .5, "gun2", .4) + legs(6.4, 3.8, .35, "gun2") + hoop(6.85, 0, .55, .95, "green")
    return imp, exp, sto
def wafer():
    def one(r, way, col): return [B([8-r, .35, 8-r], [8+r, .95, 8+r], f"waf:{way}:{col}", False), B([8-r+.5, 0, 8-r+.5], [8+r-.5, .35, 8+r-.5], col), B([5.6, .95, 5.6], [10.4, 1.3, 10.4], "gun")]
    return one(5.5, "in", "blue"), one(5.5, "out", "orange"), one(6.8, "ring", "green")
if __name__ == "__main__":
    bake("buses", {f"{n}_{k}": on_pipe(e) for n, fn in (("halo", halo), ("prongs", prongs), ("wafer", wafer)) for k, e in zip(("import", "export", "storage"), fn())})
