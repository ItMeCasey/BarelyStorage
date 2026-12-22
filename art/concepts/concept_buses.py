"""Third round, Monolith only: three bus designs that are not stepped plates. Import blue, export orange, storage green."""
from concept_parts import *
import concept_models as gen
_p, _m = gen.patch, gen.mat
def patch3(m, w, h):
    if not m.startswith("chev:"): return _p(m, w, h)
    _, way, col = m.split(":"); img = _p("gun", w, h); d = ImageDraw.Draw(img); c = M[col][0]; cx = w//2
    if way == "both": d.rectangle([5, h//2-1, w-6, h//2], fill=c); return img
    n = 5; top = (h-(n+5+1))//2
    for k in range(2):
        for i in range(n):
            y = top+k*5+(i if way == "up" else n-1-i)
            for x in (cx-2-i, cx+i): d.rectangle([x, y, x+1, y+1], fill=c)
    return img
gen.patch = patch3
gen.mat = lambda e, f: "gun" if e["m"].startswith("chev:") and f in ("up", "down") else _m(e, f)
def cage():
    legs = [B([x, 0, z], [x+2, 3.1, z+2], "gun") for x in (2, 12) for z in (2, 12)]
    top = lambda: cham(2, 3.1, 2, 14, 4.7, 14, "gun2")
    imp = legs + top() + [B([5.8, .3, 5.8], [10.2, 3.1, 10.2], "blue")]
    exp = top() + cham(4.6, 0, 4.6, 11.4, 3.1, 11.4, "gun") + [B([7.4, .5, 4.45], [8.6, 2.8, 11.55], "orange"), B([4.45, .5, 7.4], [11.55, 2.8, 8.6], "orange")]
    sto = top() + [B([2, 0, 2], [14, .9, 14], "gun"), B([2.6, .9, 2.6], [13.4, 3.1, 13.4], "black"), B([2.4, 1.7, 2.4], [13.6, 2.3, 13.6], "green")]
    return imp, exp, sto
def drum():
    def one(way, col, r): return [B([8-r+.6, 0, 8-r+.6], [8+r-.6, .5, 8+r-.6], col), B([8-r+1, .5, 8-r], [8+r-1, 4.9, 8+r], f"chev:{way}:{col}"), B([8-r, .52, 8-r+1], [8+r, 4.88, 8+r-1], f"chev:{way}:{col}")]
    return one("up", "blue", 4.6), one("down", "orange", 4.6), one("both", "green", 6.4)
def rails():
    imp = [B([1.6, 0, 1.6], [5, 3.6, 14.4], "gun"), B([11, 0, 1.6], [14.4, 3.6, 14.4], "gun"), B([5, .5, 2.2], [5.3, 2.7, 13.8], "blue"), B([10.7, .5, 2.2], [11, 2.7, 13.8], "blue"), B([3.4, 3.6, 5], [12.6, 4.8, 11], "gun2"), B([5.8, 0, 5.8], [10.2, 3.6, 10.2], "black")]
    exp = [B([6, 0, 1.6], [10, 3.6, 14.4], "gun"), B([5.8, 1.2, 1.4], [10.2, 1.8, 14.6], "orange"), B([5, 3.6, 5], [11, 4.8, 11], "gun2")]
    sto = [B([1.6, 0, 1.6], [4.4, 3.6, 14.4], "gun"), B([11.6, 0, 1.6], [14.4, 3.6, 14.4], "gun"), B([4.4, 0, 1.6], [11.6, 3.6, 4.4], "gun"), B([4.4, 0, 11.6], [11.6, 3.6, 14.4], "gun"), B([4.4, 0, 4.4], [11.6, 3.2, 11.6], "green"), B([5.2, 3.2, 5.2], [10.8, 4.8, 10.8], "gun2")]
    return imp, exp, sto
if __name__ == "__main__":
    bake("buses", {f"{n}_{k}": on_pipe(e) for n, fn in (("cage", cage), ("drum", drum), ("rails", rails)) for k, e in zip(("import", "export", "storage"), fn())})
