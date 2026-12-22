"""New shapes for the Wireless Antenna and the Link Gate, three each. python concept_links.py <out folder>"""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parents[1]/"models"))
import block_models as bm
from block_models import B, soft, shell, octagon, turn, PLINTH, Image, ImageDraw, M, sh
old = bm.patch
def patch(m, w, h):
    if m != "array": return old(m, w, h)
    img = bm.plain("gun2", w, h); d = ImageDraw.Draw(img); d.rectangle([3, 3, w-4, h-4], fill=M["ink"][0])  # flat antenna face: a grid of small cells
    for x in range(5, w-7, 6):
        for y in range(5, h-7, 6): d.rectangle([x, y, x+3, y+3], fill=sh(M["ink"][0], 20)); d.point((x+1, y+1), fill=M["green"][0])
    return img
bm.patch = patch
def tilt(els, ang, o): return [dict(e, rot={"origin": o, "axis": "x", "angle": ang}) for e in els]
def foot(l): return [B([3.6, 0, 3.6], [12.4, .6, 12.4], "black")] + soft([2.6, .6, 2.6], [13.4, 2.1, 13.4], "gun") + [B([3.6, 2.1, 3.6], [12.4, 2.5, 12.4], l)] + soft([2.9, 2.5, 2.9], [13.1, 3.4, 13.1], "gun2")
def fin(on):  # two tall slabs with light between them
    l = "green" if on else "off"; e = foot(l) + [B([5.4, 2.4, 7.6], [10.6, 15.5, 8.4], l)]
    for z0, z1 in ((5.9, 7.6), (8.4, 10.1)): e += soft([4.6, 2.4, z0], [11.4, 16, z1], "gun2", .6, 2)
    for z0, z1 in ((5.8, 5.9), (10.1, 10.2)): e += [B([8-w, y, z0], [8+w, y+.6, z1], l) for w, y in ((2.3, 13.4), (1.5, 11.9), (.7, 10.4))]
    return e
def panel(on):  # a flat dish on a short post
    l = "green" if on else "off"; e = foot(l) + [B([6.9, 2.4, 7.4], [9.1, 9, 9.6], "gun2"), B([5.9, 7.6, 6.9], [10.1, 9.4, 10.1], "gun")]
    top = soft([2.4, 9.6, 2.8], [13.6, 10.2, 13.2], "gun") + soft([1, 10.2, 1.4], [15, 10.6, 14.6], l) + soft([1.2, 10.6, 1.6], [14.8, 11.3, 14.4], "gun2") + [B([2, 11.3, 2.4], [14, 11.4, 13.6], "black", up="array")]
    return e + tilt(top, -22.5, [8, 9.6, 8])
def stack(on):  # floating plates, smaller toward the top
    l = "green" if on else "off"; e = [B([2.6, 0, 2.6], [13.4, .6, 13.4], "black")]; y = .6
    for r, h in ((6.6, 2.4), (5.2, 2.2), (3.8, 2), (2.4, 1.8)): e += soft([8-r, y, 8-r], [8+r, y+h, 8+r], "gun2" if r < 6 else "gun", .8) + [B([8-r+1.2, y+h, 8-r+1.2], [8+r-1.2, y+h+.6, 8+r-1.2], l)]; y += h+.6
    return e
def lens(on):  # the machine body with a round window front and back
    v = "violet" if on else "off"; e = shell(v); face = [B([2, 1.7, .95], [14, 14.3, 1.5], "gun"), B([3.7, 5.2, .85], [12.3, 10.8, .95], "black"), B([5.2, 3.7, .86], [10.8, 12.3, .95], "black"), B([4.4, 4.4, .87], [11.6, 11.6, .95], "black")]
    face += octagon(8, 5.3, .9, .2, .95, "gun2") + octagon(8, 4.45, .4, .5, .9, v)
    if on: face.append(B([3.9, 3.9, .7], [12.1, 12.1, .75], "violet", only=["north"], glow=True, north="portal"))
    return [b for b in e if not (b["m"] == "gun2" and b["a"][2] >= 14 and b["b"][0]-b["a"][0] > 11 and b["b"][1] < 14.4)] + face + turn(face, 2)
def pillars(on):  # two slabs that hold a point of light between them
    v = "violet" if on else "off"; e = PLINTH() + soft([.6, .8, .6], [15.4, 2.4, 15.4], "gun") + [B([4.6, 2.4, z], [11.4, 2.6, z+.5], v) for z in (2.6, 12.9)]
    for x0, x1, i0, i1 in ((.8, 3.9, 3.9, 4.2), (12.1, 15.2, 11.8, 12.1)): e += soft([x0, 2.4, 2.4], [x1, 16, 13.6], "gun2") + [B([i0, 3.4, 3.6], [i1, 15, 12.4], v), B([min(i0, 11.5) if x0 < 8 else 11.5, 7.4, 6.4], [4.5 if x0 < 8 else 12.1, 11, 9.6], "gun")]
    r = {"origin": [8, 9.2, 8], "axis": "y", "angle": 45}
    return e + ([B([6.2, 7.4, 6.2], [9.8, 11, 9.8], "violet", rot=r), B([4.5, 8.9, 7.7], [11.5, 9.5, 8.3], "violet")] if on else [B([6.9, 2.6, 6.9], [9.1, 4.4, 9.1], "off", rot=r)])
def frame(on):  # one thick square doorway
    v = "violet" if on else "off"; e = [B([2, 0, 4.6], [14, .5, 11.4], "black")]
    e += [B([.5, 1.3, 4.6], [3.1, 15.1, 11.4], "gun2"), B([12.9, 1.3, 4.6], [15.5, 15.1, 11.4], "gun2"), B([1.3, .5, 4.65], [14.7, 3.1, 11.35], "gun2"), B([1.3, 13.3, 4.65], [14.7, 15.9, 11.35], "gun2")]
    e += [B([3.1, 3.1, 5.6], [3.5, 13.3, 10.4], v), B([12.5, 3.1, 5.6], [12.9, 13.3, 10.4], v), B([3.5, 3.1, 5.6], [12.5, 3.5, 10.4], v), B([3.5, 12.9, 5.6], [12.5, 13.3, 10.4], v)]
    for z0, z1 in ((4.3, 4.6), (11.4, 11.7)): e += [B([1.4, 4, z0], [2.2, 12.4, z1], v), B([13.8, 4, z0], [14.6, 12.4, z1], v)]
    return e + ([B([3.5, 3.5, 7.95], [12.5, 12.5, 8.05], "violet", only=["north", "south"], glow=True, north="swirl", south="swirl")] if on else [])
def swirl(m, w, h):
    if m != "swirl": return patch(m, w, h)
    import math; img = Image.new("RGBA", (w, h)); n = (w-1)/2; c = M["violet"][0]
    for y in range(h):
        for x in range(w): t = math.hypot(x-n, y-n)/n; s = math.sin(t*8+math.atan2(y-n, x-n)*2); img.putpixel((x, y), sh(c, 34*s-40*(1-min(1, t)))+(int(180+40*min(1, t)+20*s),))
    return img
bm.patch = swirl
bm.models = lambda: {f"{n.__name__}_{s}": n(s == "on") for n in (fin, panel, stack, lens, pillars, frame) for s in ("on", "off")}
bm.previews = lambda m: {}
bm.PREVIEW, bm.NS, bm.OUT = True, "links", Path(sys.argv[1])
if __name__ == "__main__": bm.main()
