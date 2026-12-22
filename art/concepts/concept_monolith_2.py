"""Second half of the Monolith set: what AE2 has and the first half did not. Arguments: output mod folder, BarelyCore folder."""
from concept_monolith import *
import concept_models as gen
M["teal"] = ((84, 206, 214), 3, 0, "glow"); M["pink"] = ((226, 96, 160), 3, 0, "glow")
DIG = {"1": "010110010010111", "2": "111001111100111", "8": "111101111101111", "k": "100101110101101", ".": "000000000000010"}
_p6, _m6 = gen.patch, gen.mat
def patch6(m, w, h):
    if m == "count":
        bg = M["ink"][0]; img = Image.new("RGBA", (w, h), bg+(255,)); d = ImageDraw.Draw(img); q = w//2
        d.rectangle([q-6, 3, q+5, 14], fill=(150, 110, 40)); d.rectangle([q-5, 4, q+4, 13], fill=(226, 184, 66)); d.line([q-5, 4, q+4, 4], fill=(255, 226, 130))
        x = q-13
        for ch in "2.8k":
            for i, b in enumerate(DIG[ch]):
                if b == "1": X, Y = x+i % 3*2, h-14+i//3*2; d.rectangle([X, Y, X+1, Y+1], fill=GREEN)
            x += 6 if ch == "." else 7
        return img
    if m.startswith("plane:"):
        _, n, col = m.split(":"); img = _p6("gun2", w, h); d = ImageDraw.Draw(img); c = M[col][0]; q = w//2; d.rectangle([3, 3, w-4, h-4], outline=c)
        for dx, dy in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            x, y = q+dx*15, q+dy*15
            if n == "plus": d.rectangle([x-4, y-1, x+3, y], fill=c); d.rectangle([x-1, y-4, x, y+3], fill=c)
            else:
                for i in range(-4, 4): d.rectangle([x+i, y+i, x+i+1, y+i+1], fill=c); d.rectangle([x+i, y-i-1, x+i+1, y-i], fill=c)
        return img
    if m == "slots":
        img = _p6("gun2", w, h); d = ImageDraw.Draw(img); q = w//2; c = M["white"][0]
        for dx, dy in ((0, -1), (0, 1), (-1, 0), (1, 0)):
            x, y = q+dx*17, q+dy*17; d.rectangle([x-5, y-5, x+4, y+4], outline=c, width=2); d.rectangle([x-1, y-1, x, y], fill=c)
        return img
    return _p6(m, w, h)
gen.patch = patch6
def mat6(e, f):
    m = e["m"]
    if m == "count" and f != "north": return "black"
    if m.startswith("plane:") and f not in ("up", "down") or m == "slots" and f != "up": return "gun2"
    return _m6(e, f)
gen.mat = mat6
def dock():
    e = [B([2, 0, 2], [14, .8, 14], "black")] + cham(.6, .8, .6, 15.4, 5.4, 15.4, "gun", .8) + [B([1.3, 5.4, 1.3], [14.7, 5.8, 14.7], "green")] + cham(.6, 5.8, .6, 15.4, 6.7, 15.4, "gun2", .8)
    e += [B([3.4, 6.7, 6], [12.6, 6.95, 10.4], "black"), B([4, 6.9, 7], [12, 15, 9.4], "gun2"), B([4.8, 9, 6.85], [11.2, 12.6, 7], "black"), B([5.2, 9.4, 6.75], [10.8, 12.2, 6.85], "d_gold"), B([4.8, 13.4, 6.9], [8.6, 13.9, 7], "green")]
    return e + [B([2.4, 2, .45], [9.6, 4.4, .6], "scr:bars:green:ink", True), B([10.6, 2, .5], [11.9, 4.4, .6], "blue"), B([12.5, 2, .5], [13.8, 4.4, .6], "orange")]
def vhoop(r, z, d, t, m): return [B([8-r, 8.2+r-t, z], [8+r, 8.2+r, z+d], m), B([8-r, 8.2-r, z], [8+r, 8.2-r+t, z+d], m), B([8-r, 8.2-r+t, z], [8-r+t, 8.2+r-t, z+d], m), B([8+r-t, 8.2-r+t, z], [8+r, 8.2+r-t, z+d], m)]
def gate():
    e = [B([2, 0, 2], [14, .8, 14], "black")] + cham(.6, .8, .6, 15.4, 2.2, 15.4, "gun", .8) + [B([1.3, 2.2, 1.3], [14.7, 2.5, 14.7], "black"), B([2.6, 2.2, 1.2], [13.4, 2.6, 1.6], "violet")]
    e += cham(1, 14.9, 3, 15, 15.9, 13, "gun2", .8) + [B([x, 2.2, z], [x+.8, 14.9, z+.8], "gun2") for x in (1.4, 13.8) for z in (3.6, 11.6)]
    return e + vhoop(5.6, 7.3, 1.4, .6, "gun2") + vhoop(4.9, 7.6, .8, .5, "violet") + [B([3.6, 3.8, 7.95], [12.4, 12.6, 8.05], "pane")]
def antenna():
    e = [B([3, 0, 3], [13, .5, 13], "black")] + cham(2.4, .5, 2.4, 13.6, 1.7, 13.6, "gun", .8) + [B([7.6, 1.7, 7.6], [8.4, 14.6, 8.4], "gun2"), B([7.4, 14.6, 7.4], [8.6, 15.4, 8.6], "green")]
    for r, y in ((5, 5.5), (3.7, 8.8), (2.4, 12)): e += hoop(r, y, .4, .45, "green") + spokes(r-.3, y+.05, .3, "gun2", .25)
    return e
def plane(n, col): return [B([.8, 0, .8], [15.2, .7, 15.2], f"plane:{n}:{col}"), B([5.6, .7, 5.6], [10.4, 1.1, 10.4], "gun")]
def switch(on): c = "green" if on else "red"; return [B([-.7, 4.4, 4.4], [-.25, 11.6, 11.6], "gun2"), B([-.25, 4.8, 4.8], [.25, 11.2, 11.2], c), B([.25, 4.4, 4.4], [.7, 11.6, 11.6], "gun2")]
def display(): return [B([6, 6, 1.8], [10, 10, 6.3], "gun"), B([3, 3, 1.4], [13, 13, 1.8], "green"), B([3.4, 3.4, .8], [12.6, 12.6, 1.4], "gun2"), B([3.9, 3.9, .7], [12.1, 12.1, .8], "count", True)]
def gap_icons():
    c = sh(M["gun2"][0], 14); g = GREEN; K = (16, 17, 20); gold = (214, 172, 74); out = []; base = dict(icon_set()); v = (168, 140, 255)
    def card(n, col=g):
        i = base["Filter Upgrade"].copy(); d = ImageDraw.Draw(i); d.rectangle([7, 8, 24, 23], fill=K); stamp(i, n, (8, 8), col); return i
    i = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(i); d.rectangle([11, 1, 20, 5], outline=K, fill=c); d.rectangle([13, 3, 18, 5], fill=(0, 0, 0, 0)); d.rectangle([5, 5, 26, 28], fill=c, outline=K); d.line([6, 6, 25, 6], fill=sh(c, 30)); d.rectangle([8, 8, 23, 17], fill=K)
    for k in range(8): d.rectangle([9+k % 4*4, 9+k//4*4, 10+k % 4*4, 10+k//4*4], fill=[gold, (150,156,164), g, (110,160,214)][k % 4])
    d.rectangle([8, 20, 23, 24], fill=K); d.rectangle([9, 21, 16, 23], fill=gold); out.append(("Portable Drive", i))
    i = base["Quantum Drive"].copy(); d = ImageDraw.Draw(i)
    for k, cc in enumerate([(226,84,76), (240,150,60), (226,200,80), g, (92,150,240), v]): d.rectangle([11+k*2-(k > 4), 9, 12+k*2-(k > 4), 15], fill=cc)
    out.append(("Creative Drive", i))
    i = base["Basic Core"].copy(); d = ImageDraw.Draw(i); d.rectangle([10, 12, 26, 20], fill=K)
    for x in (11, 15, 19, 23): d.rectangle([x, 13, x+2, 19], fill=gold); d.line([x, 13, x+2, 13], fill=sh(gold, 36))
    out.append(("Battery Blade", i))
    i = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(i); d.polygon([(4, 24), (8, 28), (19, 17), (15, 13)], fill=c, outline=K); d.line([6, 24, 15, 15], fill=sh(c, 30)); d.rectangle([14, 3, 28, 17], fill=c, outline=K); d.rectangle([16, 5, 26, 15], fill=K); stamp(i, "GRAPH", (16, 5), g, 11); out.append(("Network Tool", i))
    i = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(i); d.rectangle([6, 9, 25, 22], fill=c, outline=K); d.line([7, 10, 24, 10], fill=sh(c, 30)); d.rectangle([8, 11, 23, 20], fill=K); stamp(i, "LINK", (11, 11), v, 10); d.rectangle([3, 13, 5, 18], fill=v); d.rectangle([26, 13, 28, 18], fill=v); out.append(("Link Key", i))
    out += [("Crafting Upgrade", card("CRAFT_ALL")), ("Fuzzy Upgrade", card("TAG")), ("Redstone Upgrade", card("REDSTONE", (226, 84, 76))), ("Overflow Upgrade", card("TRASH", (226, 84, 76))), ("Balance Upgrade", card("BALANCE")), ("Range Upgrade", card("SIGNAL_ON")), ("Chunk Upgrade", card("PIN", v))]
    i = base["Pattern Module"].copy(); d = ImageDraw.Draw(i); d.rectangle([6, 8, 25, 23], fill=K); stamp(i, "BOOK", (8, 8), g); out.append(("Pattern List Module", i))
    return out
if __name__ == "__main__":
    bake("gap", {"dock": dock(), "gate": gate(), "antenna": antenna(), "display": on_pipe(display()), "sw_on": on_pipe(switch(1)), "sw_off": on_pipe(switch(0)),
        "p_pattern": on_pipe(pad(6.8, "pad:dots:white", "white")), "p_interface": on_pipe(pad(6.8, "slots", "white")), "p_placer": on_pipe(plane("plus", "teal")), "p_breaker": on_pipe(plane("x", "pink"))})
    f = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 19); ic = gap_icons(); s = Image.new("RGB", (1600, ((len(ic)+7)//8)*175+20), (92, 94, 102)); d = ImageDraw.Draw(s)
    for n, (name, i) in enumerate(ic):
        x, y = n % 8*200, n//8*175+14; j = i.resize((128, 128), Image.NEAREST); s.paste(j, (x+36, y), j); d.text((x+100, y+142), name, font=f, fill="white", anchor="mm")
    s.save("icons_gap.png")
