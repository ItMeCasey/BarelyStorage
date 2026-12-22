"""Monolith block and part models for Barely Storage: box lists plus one painted atlas.

python art/models/block_models.py [out folder] [--preview]
Writes models and the atlas, drops faces nobody can see and fails when two faces fight for the same plane.
--preview adds whole racks and parts moved onto a pipe, for renders only. North is the front. Parts sit on y = 0 and face down.
"""
import copy, itertools, json, math, random, sys
from pathlib import Path
from PIL import Image, ImageDraw
ARGS = [a for a in sys.argv[1:] if not a.startswith("--")]
OUT = Path(ARGS[0]) if ARGS else Path(__file__).parent/"out"
PREVIEW, NS, PPU = "--preview" in sys.argv, "barelystorage", 4
FACES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
SIDE = {"north": (2, 0), "south": (2, 1), "west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1)}
TURN = {"north": "east", "east": "south", "south": "west", "west": "north", "up": "up", "down": "down"}
GREEN, GOLD = (96, 214, 146), (214, 172, 74)
# material: color, grain, edge strength, kind
M = {"gun": ((50, 53, 59), 2, 14, ""), "gun2": ((66, 70, 78), 2, 16, ""), "ink": ((28, 30, 35), 1, 8, ""), "black": ((20, 22, 26), 1, 5, ""),
     "off": ((52, 62, 60), 1, 4, ""), "gold": (GOLD, 4, 24, ""), "goldblock": ((226, 184, 66), 5, 26, ""), "steel": ((160, 168, 180), 3, 22, ""),
     "glass": ((150, 190, 205), 0, 0, "glass")}
for n, c in dict(green=GREEN, blue=(92, 150, 240), orange=(240, 160, 60), red=(226, 84, 76), white=(214, 222, 228), violet=(168, 140, 255), teal=(84, 206, 214), pink=(226, 96, 160)).items(): M[n] = (c, 3, 0, "glow")
TIERS = {"iron": (196, 202, 212), "steel": (104, 138, 190), "gold": (226, 180, 72), "obsidian": (132, 82, 196), "quantum": (70, 208, 190)}
RAIN = [(226, 84, 76), (240, 150, 60), (226, 200, 80), GREEN, (92, 150, 240), (168, 140, 255)]
M["core"], M["heart"], M["dull"] = ((168, 140, 255), 0, 0, "glass"), ((232, 214, 255), 4, 0, "glow"), ((62, 56, 82), 3, 12, "")
M["mnemite"], M["tip"], M["wafer"] = ((104, 226, 166), 6, 26, "glow"), ((206, 255, 228), 4, 10, "glow"), ((74, 82, 96), 2, 18, "")
CORE_FRAMES, BOB = 16, .7  # the link core's shimmer, and how far the antenna's cluster floats up and down
GRID = [(196, 146, 92), (150, 156, 164), (224, 186, 84), (120, 190, 110), (196, 86, 78), (110, 160, 214), (170, 130, 206), (216, 216, 216)]
TAB = {"items": ["########", "########", "........"]*2 + ["########", "########"], "craft": ["##.##.##", "##.##.##", "........"]*2 + ["##.##.##", "##.##.##"],
       "pattern": [".######.", ".#....#.", ".#.##.#.", ".#....#.", ".#.##.#.", ".#....#.", ".#....#.", ".######."], "queue": ["##.#####", "##.#####", "........"]*2 + ["##.#####", "##.#####"]}
DIGITS = {"2": "111001111100111", "8": "111101111101111", "k": "100101110101101", ".": "000000000000010"}

def sh(c, a): return tuple(max(0, min(255, round(v+a))) for v in c[:3])
def bits(d, rows, x, y, c, k=1):
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch in "#1": d.rectangle([x+i*k, y+j*k, x+i*k+k-1, y+j*k+k-1], fill=c)

# ---- textures: one patch per material and face size, so pixels are never stretched
def plain(m, w, h):
    c, g, e, kind = M[m]; rng = random.Random(f"{m}{w}x{h}"); img = Image.new("RGBA", (w, h)); d = ImageDraw.Draw(img)
    if kind == "glass":
        d.rectangle([0, 0, w-1, h-1], fill=c+(26,), outline=c+(120,))
        for o in (w//5, w//5+3): d.line([o, h*2//3, o+h//2, h//6], fill=(255, 255, 255, 60))
        return img
    for y in range(h):
        for x in range(w): img.putpixel((x, y), sh(c, rng.uniform(-g, g)+(6-12*y/max(1, h-1) if h > 20 else 0))+(255,))
    if kind == "glow" and min(w, h) >= 4: d.rectangle([1, 1, w-2, h-2], fill=sh(c, 28))
    if e and w > 3 and h > 3:
        d.line([0, 0, w-1, 0], fill=sh(c, e)); d.line([0, h-1, w-1, h-1], fill=sh(c, -e)); d.line([w-1, 1, w-1, h-1], fill=sh(c, -e*.6)); d.line([0, 1, 0, h-2], fill=sh(c, e*.5))
    return img
def core_frame(k):
    """One frame of the shimmering link core, 32 x 32. The last frame runs into the first, and each pixel keeps its alpha so frames blend cleanly."""
    img = Image.new("RGBA", (32, 32)); rng = random.Random("core"); low, mid, high = (92, 52, 190), M["violet"][0], (246, 236, 255); t = 2*math.pi*k/CORE_FRAMES
    for j in range(16):
        for i in range(16):
            a, b, n = rng.uniform(0, 6.283), rng.uniform(0, 6.283), rng.choice((1, 1, 2)); d = math.hypot(i-7.5, j-7.5)/8; rim = i in (0, 15) or j in (0, 15)
            v = .78-.5*d+.17*math.sin(n*t+a)+.1*math.sin(t+(i+j)*.55+b*.3)
            g = (i+j-k*32/CORE_FRAMES) % 32; v += .34*max(0, 1-min(g, 32-g)/2.5); v = max(0, min(1, max(v, .55+.2*math.sin(t+(i-j)*.4)) if rim else v))
            c = [p+(q-p)*v*2 for p, q in zip(low, mid)] if v < .5 else [p+(q-p)*(v*2-1) for p, q in zip(mid, high)]
            for x, y in itertools.product((0, 1), (0, 1)): img.putpixel((i*2+x, j*2+y), (*map(round, c), 240 if rim else round(225-70*min(1, d))))
    return img
def patch(m, w, h):
    if m.startswith("core:"): return core_frame(int(m[5:]))
    if m in M: return plain(m, w, h)
    kind, *a = m.split(":"); q = w//2
    if kind == "screen":  # terminal: the open tab and the tab row
        bg = M["ink"][0]; dim = sh(bg, 22); img = Image.new("RGBA", (w, h), bg+(255,)); d = ImageDraw.Draw(img); r = random.Random(7 if a[0] == "items" else 3)
        for i, n in enumerate(TAB):
            x = 4+i*12; on = n == a[0]
            if on: d.rectangle([x-1, h-10, x+8, h-2], fill=dim); d.line([x-1, h-1, x+8, h-1], fill=GREEN)
            bits(d, TAB[n], x, h-10, GREEN if on else sh(bg, 60))
        if a[0] == "queue":
            for y in range(3, h-15, 4): d.rectangle([3, y, w-4, y+1], fill=dim); d.rectangle([3, y, 3+int((w-7)*r.uniform(.3, .95)), y+1], fill=GREEN)
            return img
        d.rectangle([4, 3, w*.55 if a[0] == "items" else 22, 4], fill=GREEN)
        if a[0] == "items":
            d.rectangle([w-7, 3, w-4, 4], fill=dim)
            for y in range(8, h-17, 6):
                for x in range((w-52)//2, w-5, 6):
                    d.rectangle([x, y, x+3, y+3], fill=dim)
                    if r.random() < .85: c = r.choice(GRID); d.rectangle([x+1, y, x+2, y+3], fill=c); d.rectangle([x, y+1, x+3, y+2], fill=c)
            return img
        for i in range(9): x, y = 5+i % 3*8, 9+i//3*8; d.rectangle([x, y, x+5, y+5], fill=dim); d.rectangle([x+1, y+1, x+4, y+4], fill=GRID[1] if i % 2 else GRID[0 if a[0] == "craft" else 2])
        d.rectangle([31, 19, 35, 20], fill=GREEN); d.polygon([(35, 16), (39, 19), (39, 20), (35, 23)], fill=GREEN)
        d.rectangle([42, 15, 50, 24], fill=dim); d.rectangle([44, 17, 48, 22], fill=GRID[2 if a[0] == "craft" else 5]); return img
    if kind == "count":
        img = Image.new("RGBA", (w, h), M["ink"][0]+(255,)); d = ImageDraw.Draw(img); d.rectangle([q-6, 3, q+5, 14], fill=(150, 110, 40)); d.rectangle([q-5, 4, q+4, 13], fill=(226, 184, 66)); d.line([q-5, 4, q+4, 4], fill=(255, 226, 130)); x = q-13
        for ch in "2.8k": bits(d, [DIGITS[ch][i:i+3] for i in range(0, 15, 3)], x, h-14, GREEN, 2); x += 7
        return img
    if kind == "meter":
        img = plain("ink", w, h); d = ImageDraw.Draw(img); d.rectangle([3, h//2-1, w-4, h//2], fill=sh(M["ink"][0], 24)); d.rectangle([3, h//2-1, w*.6, h//2], fill=GREEN if a[0] == "on" else M["off"][0]); return img
    if kind == "portal":  # translucent octagon with a bright rim and drifting bands
        img = Image.new("RGBA", (w, h)); n = (w-1)/2; r = n+.5; c = M["violet"][0]
        for y in range(h):
            for x in range(w):
                X, Y = abs(x-n), abs(y-n); o = max(X, Y, (X+Y)*.7072)
                if o <= r: t = math.hypot(x-n, y-n)/r; s = math.sin(t*9+math.atan2(y-n, x-n)*2); img.putpixel((x, y), sh(c, 34*s-40*(1-t))+(int(170+50*t+20*s),))
        return img
    base = {"drive": "gun2", "vent": "gun2"}.get(kind, "gun2"); img = plain(base, w, h); d = ImageDraw.Draw(img)
    if kind == "vent":
        for x in range(5, w-6, 4): v = min(3, h//4); d.rectangle([x, v, x+1, h-1-v], fill=M["black"][0]); d.line([x+2, v, x+2, h-1-v], fill=sh(M["gun2"][0], 14))
    if kind == "drive":  # same parts as the item icon: tier bars and the colored label
        t = a[0]
        if t == "infinity": d.rectangle([0, 0, w-1, h-1], outline=GOLD)
        for i in range(list(TIERS).index(t)+1 if t in TIERS else 0): d.line([6+i*2, 2, 6+i*2, h-3], fill=GREEN)
        x0, x1 = w-8, w-3; d.rectangle([x0-1, 1, x1+1, h-2], fill=M["black"][0])
        for x in range(x0, x1+1):
            k = x-x0; c = TIERS.get(t) or (RAIN[k] if t == "creative" else tuple(int(p+(v-p)*k/5) for p, v in zip(TIERS["quantum"], RAIN[5]))); d.line([x, 1, x, h-2], fill=c); img.putpixel((x, 1), sh(c, 34)+(255,)); img.putpixel((x, h-2), sh(c, -30)+(255,))
    if kind == "arrows":  # toward the pipe or away from it
        top = Image.new("RGBA", (w, h)); t = ImageDraw.Draw(top); c = M[a[1]][0]
        for i in range(6):
            y = q-13-i if a[0] == "in" else q-19+i
            for x in (q-2-i, q+i): t.rectangle([x, y, x+1, y+1], fill=c)
        for k in range(4): r = top.rotate(90*k); img.paste(r, (0, 0), r)
    if kind == "slab":  # Monolith stone: a smooth dark face with a few straight, machine cut seams
        img = plain("ink", w, h); d = ImageDraw.Draw(img); r = random.Random(a[0]); lo, hi = sh(M["ink"][0], -12), sh(M["ink"][0], 13)
        for i in range(2+int(a[0]) % 2):
            y, x0 = r.randrange(8, h-8, 4), r.choice((0, w//4, w//2)); x1 = min(w-1, x0+r.choice((w//4, w//2, w))); d.line([x0, y, x1, y], fill=lo); d.line([x0, y+1, x1, y+1], fill=hi)
            if x0: d.line([x0, y, x0, h-1], fill=lo); d.line([x0+1, y+1, x0+1, h-1], fill=hi)
        return img
    if kind == "dies":  # a wafer seen from above
        img = plain("wafer", w, h); d = ImageDraw.Draw(img)
        for i in range(3, w-2, 4): d.line([i, 1, i, h-2], fill=sh(M["wafer"][0], -22))
        for i in range(3, h-2, 4): d.line([1, i, w-2, i], fill=sh(M["wafer"][0], -22))
        for i, j in ((1, 1), (2, 1), (1, 2)): d.rectangle([i*4, j*4, i*4+2, j*4+2], fill=GOLD)
        return img
    if kind == "ring": d.rectangle([4, 4, w-5, h-5], outline=M[a[0]][0], width=2)
    if kind == "marks":
        c = M[a[1]][0]
        for dx, dy in ((0, -1), (0, 1), (-1, 0), (1, 0)):
            x, y = q+dx*17, q+dy*17
            if a[0] == "slots": d.rectangle([x-5, y-5, x+4, y+4], outline=c, width=2); d.rectangle([x-1, y-1, x, y], fill=c)
            else: d.rectangle([x-(5 if dy else 1), y-(5 if dx else 1), x+(4 if dy else 0), y+(4 if dx else 0)], fill=c)
    if kind == "port":  # one side of the Interface Block
        c = M["white" if a[0] == "on" else "off"][0]; o = q-8
        d.rectangle([o, o, o+15, o+15], outline=c, width=2); d.rectangle([o+6, o+6, o+9, o+9], fill=c)
    if kind == "plane":
        c = M[a[1]][0]; d.rectangle([3, 3, w-4, h-4], outline=c)
        for dx, dy in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            x, y = q+dx*15, q+dy*15
            if a[0] == "plus": d.rectangle([x-4, y-1, x+3, y], fill=c); d.rectangle([x-1, y-4, x, y+3], fill=c)
            else:
                for i in range(-4, 4): d.rectangle([x+i, y+i, x+i+1, y+i+1], fill=c); d.rectangle([x+i, y-i-1, x+i+1, y-i], fill=c)
    return img

# ---- boxes
def B(a, b, m, rot=None, glow=None, only=None, **faces): return dict(a=list(a), b=list(b), m=m, rot=rot, glow=M[m][3] == "glow" if glow is None else glow, only=only, f=faces)
def turned(r):
    x, y, z = r["origin"]; ax = r["axis"]; return {"origin": [16-z, y, x], "axis": {"x": "z", "y": "y", "z": "x"}[ax], "angle": -r["angle"] if ax == "z" else r["angle"]}
def turn(els, k=1):
    """Turns boxes a quarter turn around the block's middle, k times: the north side becomes the east side."""
    for _ in range(k):
        els = [dict(e, a=[16-e["b"][2], e["a"][1], e["a"][0]], b=[16-e["a"][2], e["b"][1], e["b"][0]], f={TURN[f]: m for f, m in e["f"].items()}, only=e["only"] and [TURN[f] for f in e["only"]],
                    rot=e["rot"] and turned(e["rot"])) for e in els]
    return copy.deepcopy(els)
SIDES = ("north", "east", "south", "west", "up", "down")
def aim(els, side):
    """Turns boxes drawn for the north side to any of the six sides."""
    if side in SIDES[:4]: return turn(els, SIDES.index(side))
    for _ in range(3 if side == "up" else 1):
        n = {"north": "down", "down": "south", "south": "up", "up": "north", "east": "east", "west": "west"}
        els = [dict(e, a=[e["a"][0], e["a"][2], 16-e["b"][1]], b=[e["b"][0], e["b"][2], 16-e["a"][1]], f={n[f]: m for f, m in e["f"].items()}, only=e["only"] and [n[f] for f in e["only"]]) for e in els]
    return copy.deepcopy(els)
def aim_rot(els, side):
    """Like aim, for boxes that are tilted. Up only takes tilts around x and y."""
    if side != "up": return turn(els, SIDES.index(side))
    out = aim(els, "up")
    for e in out:
        r = e["rot"]
        if r: x, y, z = r["origin"]; e["rot"] = {"origin": [x, 16-z, y], "axis": {"x": "x", "y": "z"}[r["axis"]], "angle": r["angle"] if r["axis"] == "x" else r["angle"]}
    return out
def soft(a, b, m, c=.8, axis=1, **faces):
    """A slab with its four corners taken off, made from two crossed boxes."""
    u, v = [i for i in range(3) if i != axis]; p, q, r, s = list(a), list(b), list(a), list(b)
    p[u] += c; q[u] -= c; r[v] += c; s[v] -= c; r[axis] += .02; s[axis] -= .02
    return [B(p, q, m, **faces), B(r, s, m)]
def octagon(cy, r, t, z0, z1, m):
    """A standing eight sided ring."""
    s = r*math.tan(math.pi/8); out = []
    for ang, i in ((0, 0), (45, .02)):
        for a, b in (([8-s, cy+r-t], [8+s, cy+r]), ([8-s, cy-r], [8+s, cy-r+t]), ([8-r, cy-s], [8-r+t, cy+s]), ([8+r-t, cy-s], [8+r, cy+s])):
            out.append(B([*a, z0+i], [*b, z1-i], m, rot={"origin": [8, cy, 8], "axis": "z", "angle": ang} if ang else None))
    return out
PLINTH = lambda: [B([2, 0, 2], [14, .8, 14], "black")]
def lid(light): return [B([1.3, 14.5, 1.3], [14.7, 14.9, 14.7], light)] + soft([.6, 14.9, .6], [15.4, 15.85, 15.4], "gun2") + [B([2.6, 15.85, 2.6], [13.4, 16, 13.4], "gun")]
def shell(light):
    """Body of the tall machines: dark core, four posts, rails, and a lid that floats on a line of light. The front stays open."""
    e = PLINTH() + [B([1.5, .85, 1.5], [14.5, 14.45, 14.5], "ink")] + lid(light)
    for k in range(4): e += turn([B([.6, .8, 1.1], [2, 14.5, 2], "gun"), B([1.1, .82, .6], [2, 14.48, 1.1], "gun"), B([2, .8, .75], [14, 1.7, 1.5], "gun")], k)
    side = [B([2, 1.7, .95], [14, 11.1, 1.5], "gun"), B([2, 11.6, .95], [14, 14.3, 1.5], "gun2", north="vent")]
    back = [B([2.4, 2.4+i*1.5, 1], [13.6, 3.2+i*1.5, 1.5], "gun2") for i in range(8)]
    return e + turn(side, 1) + turn(side, 3) + turn(back, 2)

# ---- the rack and what goes in it. Bay 0 is top left as the player sees it.
DRIVE, BLADE, CORE = (5.7, 1.62), (2.75, 2.45), (1.75, 5.9)
def drive_at(i): r, c = divmod(i, 2); return 13.8-DRIVE[0]-c*(DRIVE[0]+.2), 14.2-DRIVE[1]-r*(DRIVE[1]+.22)
def blade_at(i): return 13.8-BLADE[0]-i*(BLADE[0]+.2), 1.92
def core_at(i): r, c = divmod(i, 6); return 13.75-CORE[0]-c*(CORE[0]+.2), 8.35-r*6.4
def moved(els, d):
    els = copy.deepcopy(els)
    for e in els:
        for k in "ab": e[k] = [v+w for v, w in zip(e[k], d)]
        if e["rot"]: e["rot"]["origin"] = [v+w for v, w in zip(e["rot"]["origin"], d)]
    return els
def drive(t): x, y = drive_at(0); return [B([x, y, 1], [x+DRIVE[0], y+DRIVE[1], 1.5], "gun2", north=f"drive:{t}")]
def drive_light(m): x, y = drive_at(0); return [B([x+5.05, y+.55, .92], [x+5.4, y+1.05, 1], m)]
def blade(chip, on):
    x, y = blade_at(0); c = {"basic": "white", "quantum": "teal", "ram": "green", "battery": "orange"}[chip] if on else "off"; e = [B([x, y, 1.05], [x+BLADE[0], y+BLADE[1], 1.5], "ink"), B([x+.3, y+.2, .98], [x+BLADE[0]-.3, y+.5, 1.05], "gold")]
    n = {"ram": 3, "battery": 4}.get(chip, 1); w = 1.6/n if n > 1 else 1.2; x0 = x+(BLADE[0]-w*n)/2
    return e + [B([x0+k*w+(.08 if n > 1 else 0), y+.85, .95], [x0+(k+1)*w-(.08 if n > 1 else 0), y+2.05, 1.05], c) for k in range(n)]
def core_blade(chip, on, load=.6):
    x, y = core_at(0); c = {"basic": "white", "quantum": "teal", "ram": "green", "battery": "orange"}[chip] if on else "off"
    return [B([x, y, 1], [x+CORE[0], y+CORE[1], 1.5], "gun2"), B([x+.4, y+4.5, .93], [x+1.35, y+5.4, 1], c), B([x+.55, y+.7, .95], [x+1.2, y+4, 1], "black"), B([x+.65, y+.8, .9], [x+1.1, y+.8+3.1*load, .95], "green" if on else "off")]
def server_rack(on): return shell("green" if on else "off") + [B([2, 4.55, .95], [14, 4.95, 1.5], "gun")]
def crafting_core(on): return shell("green" if on else "off") + [B([2, 7.95, .95], [14, 8.25, 1.5], "gun")]
def assembler(on):
    """A glass cube with no top, bottom or front: a flush frame, and a thin light around each pane."""
    l = "green" if on else "off"; a, b = 1.2, 14.8
    e = [B([x, y, z], [x+a, y+a, z+a], "gun2") for x, y, z in itertools.product((0, b), repeat=3)]
    for k in range(4): e += turn([B([0, a, 0], [a, b, a], "gun"), B([a, 0, 0], [b, a, a], "gun"), B([a, b, 0], [b, 16, a], "gun")], k)
    side = [B([1.5, 1.5, .5], [14.5, 14.5, .6], "glass", only=["north", "south"])] + [B(p, q, l) for p, q in (([a, a, .4], [b, 1.5, .8]), ([a, 14.5, .4], [b, b, .8]), ([a, 1.5, .4], [1.5, 14.5, .8]), ([14.5, 1.5, .4], [b, 14.5, .8]))]
    return e + [x for d in SIDES for x in aim(side, d)]
def assembler_port():
    """A port with a feed arm, drawn for the north side and turned to every side that touches an Interface."""
    bars = lambda r, t, z0, z1, m: [B([8-r, 8-r, z0], [8+r, 8-r+t, z1], m), B([8-r, 8+r-t, z0], [8+r, 8+r, z1], m), B([8-r, 8-r+t, z0], [8-r+t, 8+r-t, z1], m), B([8+r-t, 8-r+t, z0], [8+r, 8+r-t, z1], m)]
    return bars(3.1, .8, .2, 1.4, "gun2") + bars(2.3, .4, .35, 1.5, "white") + [B([6.1, 6.1, .44], [9.9, 9.9, 1.4], "black"), B([7.3, 7.3, 1.4], [8.7, 8.7, 4], "gun"), B([7.1, 7.1, 2.9], [8.9, 8.9, 3.3], "white"), B([6.9, 6.9, 4], [9.1, 9.1, 4.6], "gun2")] + bars(1.1, .4, 4.6, 5.2, "gold")
def drive_dock(on):
    l = "green" if on else "off"; e = PLINTH() + soft([.6, .8, .6], [15.4, 5.4, 15.4], "gun") + [B([1.3, 5.4, 1.3], [14.7, 5.8, 14.7], l)] + soft([.6, 5.8, .6], [15.4, 6.7, 15.4], "gun2")
    e += [B([2.4, 2, .45], [9.6, 4.4, .6], "ink", north="meter:on" if on else "meter:off", glow=on), B([10.6, 2, .45], [11.9, 4.4, .6], "blue" if on else "off"), B([12.5, 2, .45], [13.8, 4.4, .6], "orange" if on else "off")]
    e += [B([3, 6.7, 5.6], [13, 7.8, 6.5], "gun"), B([3, 6.7, 9.5], [13, 7.8, 10.4], "gun"), B([3, 6.7, 6.5], [3.8, 7.8, 9.5], "gun"), B([12.2, 6.7, 6.5], [13, 7.8, 9.5], "gun"), B([3.8, 6.7, 6.5], [12.2, 6.8, 9.5], "black")]
    for k in (1, 2, 3): e += turn([B([3.5, 1.8, .5], [12.5, 4.4, .6], "gun2", north="vent")], k)
    return e
def dock_drive(t):  # the drive standing in the dock, shaped like its icon
    c = {"iron": "white", "steel": "blue", "gold": "gold", "obsidian": "violet", "quantum": "teal"}[t]; n = list(TIERS).index(t)+1
    return [B([4.2, 6.85, 6.9], [11.8, 14, 9.1], "gun2"), B([5.2, 14, 6.9], [11.8, 15, 9.1], "gun2"), B([5, 10.4, 6.78], [11, 13.3, 6.9], "black"), B([5.3, 10.7, 6.68], [10.7, 13, 6.78], c, glow=False)] + [B([10.3-i*1.1, 8.6, 6.8], [10.9-i*1.1, 9.8, 6.9], "green") for i in range(n)]
def antenna(on):
    """The cradle. The cluster is its own model, so the game can float it up and down."""
    l = "green" if on else "off"; e = [B([1.2, 0, 1.2], [14.8, .9, 14.8], "black"), B([4.4, .9, 4.4], [11.6, 1.5, 11.6], "gun")] + soft([5.6, 1.5, 5.6], [10.4, 2.5, 10.4], "gun2", .6) + [B([6.7, 2.5, 6.7], [9.3, 2.9, 9.3], l)]
    for k in range(4):
        e += turn([B([.4, .02, .4], [3.6, 6.6, 1.9], "gun"), B([.4, .02, 1.9], [1.9, 6.6, 3.6], "gun"), B([.6, 6.6, .6], [3.4, 6.85, 1.7], "gun2"), B([.6, 6.6, 1.7], [1.7, 6.85, 3.4], "gun2"),
                   B([1.9, .9, 1.9], [3.2, 3.4, 3.2], "gun2"), B([3.6, .1, .7], [4.6, 3.3, 2.2], "gun2"), B([11.4, .1, .7], [12.4, 3.3, 2.2], "gun2"), B([4.6, .15, .9], [11.4, 2.3, 2.1], "gun", north="vent"),
                   B([3.6, 4.7, 1], [12.4, 5.4, 1.7], l), B([4.6, 2.3, 1.3], [11.4, 2.5, 1.7], l)], k)
        e += turn([B([x, y, .3], [x+.7, y+.7, .4], "gold") for x in (1.6, 13.7) for y in (1, 5)], k)
    return e
def cluster(on, dy=0):
    """Eight cubes around a light. Drawn at the middle of its float when on; off, it rests on the cradle."""
    y, l = (10.9+dy, "green") if on else (5.75, "off"); e = [B([6.5, y-1.5, 6.5], [9.5, y+1.5, 9.5], l)]
    for i, j, k in itertools.product((-1, 1), repeat=3):
        c = [8+i*1.6, y+j*1.6, 8+k*1.6]; e.append(B([v-1.2 for v in c], [v+1.2 for v in c], "gun2"))
    for ax in range(3):  # thin light in the gaps between the cubes
        r = 2.25+ax*.05; a, b = [8-r, y-r, 8-r], [8+r, y+r, 8+r]; mid = (8, y, 8)[ax]; a[ax], b[ax] = mid-.22+ax*.02, mid+.22-ax*.02; e.append(B(a, b, l))
    return e
def link_gate(on, frame=None):
    """An open frame whose twelve clamps hold the core. The core has its own animated texture."""
    e = [B([2, .1, 2], [14, .7, 14], "ink"), B([5.5, .7, 5.5], [10.5, 1.3, 10.5], "gun", up="vent"), B([7, 1.3, 7], [9, 2.4, 9], "black"), B([6.8, 2.4, 6.8], [9.2, 2.8, 9.2], "gold")]
    for k in range(4):
        e += turn([B([.6, .6, .6], [2.5, 15.4, 2.5], "gun")] + [B([.4, y, .4], [2.9, y+2.5, 2.9], "gun2") for y in (.02, 13.48)] + [B([2.5, y, .7], [13.5, y+1.8, 2.3], "gun") for y in (.3, 13.9)]
                  + [B([3, y, .6], [5.8, y+.3, .7], "violet" if on else "off") for y in (1.05, 14.65)] + [B([10.2, y, .6], [13, y+.3, .7], "violet" if on else "off") for y in (1.05, 14.65)], k)
        # corner clamp: a sleeve on the post and a stepped jaw to the core's edge
        e += turn([B([.15, 6.2, .15], [3.1, 9.8, 3.1], "gun2"), B([.9, 7.1, .05], [2.3, 8.9, .15], "gold"), B([.05, 7.1, .9], [.15, 8.9, 2.3], "gold"), B([2.6, 6.8, 2.6], [3.8, 9.2, 3.8], "ink"), B([3.4, 7.3, 3.4], [4.4, 8.7, 4.4], "gold")], k)
        for y, s in ((13, -1), (3, 1)):  # edge clamps: a sleeve on the rail and an arm that leans in
            t = lambda a, b, m: B([a[0], y+min(-s*a[1], -s*b[1]), a[2]], [b[0], y+max(-s*a[1], -s*b[1]), b[2]], m, rot={"origin": [8, y, 3], "axis": "x", "angle": 45*s})
            y0, y1 = (13.6, 15.95) if s < 0 else (.05, 2.4)
            e += turn([B([6.3, y0, .3], [9.7, y1, 2.8], "gun2"), B([7.2, y0+.45, .2], [8.8, y1-.45, .3], "gold"), t([6.6, 1.5, 2.1], [9.4, -1.2, 3.9], "gun2"), t([7.1, -1.2, 2.4], [8.9, -2.1, 3.6], "ink"), t([7.4, .9, 1.98], [8.6, -.8, 2.1], "gold")], k)
    if not on: return e+[B([4.2, 4.2, 4.2], [11.8, 11.8, 11.8], "dull")]
    return e+[B([4, 4, 4], [12, 12, 12], "core", glow=True, **({} if frame is None else dict.fromkeys(FACES, f"core:{frame}"))), B([5.8, 5.8, 5.8], [10.2, 10.2, 10.2], "heart")]

def port_block(on):
    """The Interface Block: the same on all six sides, so a machine can sit against each of them."""
    l, s = ("white", "on") if on else ("off", "off"); f = f"port:{s}"; e = [B([1.2, 1.2, 1.2], [14.8, 14.8, 14.8], "ink")]
    for k in range(4):
        e += turn([B([.2, .2, .9], [2, 15.8, 2], "gun"), B([.9, .22, .2], [2, 15.78, .9], "gun"), B([2, .3, .3], [14, 2, 2], "gun"), B([2, 14, .3], [14, 15.7, 2], "gun")], k)
        e += turn([B([2.3, 2.3, .8], [13.7, 13.7, 1.2], l), B([2.8, 2.8, .4], [13.2, 13.2, .8], "gun2", north=f)], k)
    for y0, y1, y2, side in ((14.8, 15.2, 15.6, "up"), (1.2, .8, .4, "down")):
        e += [B([2.3, min(y0, y1), 2.3], [13.7, max(y0, y1), 13.7], l), B([2.8, min(y1, y2), 2.8], [13.2, max(y1, y2), 13.2], "gun2", **{side: f})]
    return e

# ---- the Monolith, its crystals and the Etcher
def monolith(): return [B([0, 0, 0], [16, 16, 16], "ink", **{f: f"slab:{i % 2}" for i, f in enumerate(FACES)})]
def monolith_vein(on=True):
    """Monolith stone with a line of light down the middle of each side. Crystals grow on it."""
    e = [B([.7, .01, .7], [15.3, 15.99, 15.3], "green" if on else "off")]
    for k in range(4): e += turn([B([0, 0, 0], [7.3, 16, 7.3], "ink", north="slab:2", west="slab:2")], k)
    return e+[B([7.3, 15.3, 7.3], [8.7, 15.9, 8.7], "gun2")]
def crystals(stage):
    """Mnemite on the north side of the block behind it: a bud, a half grown and a full cluster."""
    e = [B([5.4, 5.4, 15.4], [10.6, 10.6, 16], "gun2")] if stage else [B([6.4, 6.4, 15.5], [9.6, 9.6, 16], "gun2")]
    for x, y, r, l, ax, a in (((8, 8, 1.1, 5, "x", 0),), ((8, 8.4, 1.4, 8, "x", 0), (6.5, 7, .9, 5, "y", 22.5), (9.7, 7.3, .9, 4.4, "y", -22.5)), ((8, 8.4, 1.7, 12, "x", 0), (6, 7.6, 1.2, 8.4, "y", 22.5), (10.1, 7.2, 1.2, 7.4, "y", -22.5), (8.4, 10.4, 1, 6.6, "x", 22.5), (7.4, 5.8, 1, 6, "x", -22.5)))[stage]:
        rot = {"origin": [x, y, 15.6], "axis": ax, "angle": a} if a else None; m = 15.6-l
        e += [B([x-r, y-r, m+l*.3], [x+r, y+r, 15.6], "mnemite", rot=rot), B([x-r*.62, y-r*.62, m+l*.1], [x+r*.62, y+r*.62, m+l*.3], "mnemite", rot=rot), B([x-r*.3, y-r*.3, m], [x+r*.3, y+r*.3, m+l*.1], "tip", rot=rot)]
    return e
def disc(c, r, lo, hi, m, axis=1):
    """A solid eight sided disc around c, from lo to hi along its axis."""
    s = r*math.tan(math.pi/8); u, v = [i for i in range(3) if i != axis]; out = []
    for k, (p, q, ang) in enumerate(((s, r, 0), (r, s, 0), (s, r, 45), (r, s, 45))):
        a, b = [0]*3, [0]*3; a[u], b[u], a[v], b[v] = c[0]-p, c[0]+p, c[1]-q, c[1]+q; a[axis], b[axis] = lo+k*.012, hi-k*.012; o = [0]*3; o[u], o[v], o[axis] = c[0], c[1], lo
        out.append(B(a, b, m, rot={"origin": o, "axis": "xyz"[axis], "angle": ang} if ang else None))
    return out
def etcher(on, work=False):
    """A small Monolith cut in two. The wafer floats in the gap and beams reach it from both halves."""
    l = "green" if on else "off"; e = [B([1.2, 0, 1.2], [14.8, .9, 14.8], "black"), B([4.4, .9, 3], [11.6, 1.5, 13], "gun2", up="vent")]
    for k in (0, 2):
        e += turn([B([.4, .02, 1], [4, 15.98, 15], "ink", west="slab:2", north="slab:2", south="slab:2"), B([4, 1.6, 1.8], [4.3, 14.8, 14.2], "gun2"), B([4.3, 2.4, 2.8], [4.45, 14, 13.2], "black"), B([4.3, 1.9, 2.1], [4.5, 2.2, 13.9], l), B([4.3, 14.2, 2.1], [4.5, 14.5, 13.9], l),
                   B([2, 1.2, .85], [2.5, 14.8, 1], l), B([2, 1.2, 15], [2.5, 14.8, 15.15], l), B([.25, 3, 7.7], [.4, 13, 8.3], l), B([4.45, 9.2, 6.5], [5.1, 12.2, 9.5], "gun2"), B([5.1, 9.9, 7.2], [5.6, 11.5, 8.8], "gold")], k)
    if work:
        e += disc((8, 8), 3.2, 7.3, 7.7, "wafer") + [B([5.9, 7.7, 5.9], [10.1, 7.78, 10.1], "wafer", up="dies"), B([7.2, 7.78, 7.2], [8.8, 7.9, 8.8], "mnemite")]
        e += [B([7.85, 7.9, z], [8.15, 11.6, z+.3], "tip", rot={"origin": [8, 7.9, 8], "axis": "z", "angle": a}) for a, z in ((45, 7.7), (-45, 8))]
    return e

# ---- parts that share a pipe's block
def panel(r, face, **k):
    """A slab with soft corners that floats off its mount, light around its edge."""
    a, b = 8-r, 8+r; return [B([5.2, 5.2, 1.6], [10.8, 10.8, 5], "gun")] + soft([a+2.6, a+2.6, 1], [b-2.6, b-2.6, 1.6], "gun", .6, 2) + soft([a, a, .7], [b, b, 1], "green", .6, 2) + soft([a+.35, a+.35, .2], [b-.35, b-.35, .7], "gun2", .6, 2) + [B([a+.95, a+.95, .1], [b-.95, b-.95, .2], "black", north=face, glow=True)]
def wafer(r, face, light): return [B([8-r, .35, 8-r], [8+r, .95, 8+r], "gun2", up=face), B([8-r+.5, .12, 8-r+.5], [8+r-.5, .35, 8+r-.5], light), B([8-r+.95, 0, 8-r+.95], [8+r-.95, .12, 8+r-.95], "gun2"), B([5.6, .95, 5.6], [10.4, 1.3, 10.4], "gun")]
def plane(n, c): return [B([.8, 0, .8], [15.2, .7, 15.2], "gun2", up=f"plane:{n}:{c}", down=f"plane:{n}:{c}"), B([5.6, .7, 5.6], [10.4, 1.1, 10.4], "gun")]
def switch(on): return turn(soft([4.4, 4.4, 7.3], [11.6, 11.6, 7.75], "gun2", .6, 2) + soft([4.8, 4.8, 7.75], [11.2, 11.2, 8.25], "green" if on else "red", .6, 2) + soft([4.4, 4.4, 8.25], [11.6, 11.6, 8.7], "gun2", .6, 2))

def models():
    out = {}
    for s in (True, False):
        n = "on" if s else "off"
        for f in (server_rack, crafting_core, assembler, drive_dock, link_gate): out[f"{f.__name__}_{n}"] = f(s)
        out[f"interface_block_{n}"] = port_block(s)
        out[f"wireless_antenna_{n}"], out[f"wireless_antenna_cluster_{n}"] = antenna(s), cluster(s); out[f"part/switch_{n}"] = switch(s)
        for c in ("basic", "quantum", "ram", "battery"): out[f"rack/blade_{c}_{n}"] = blade(c, s); out[f"rack/core_blade_{c}_{n}"] = core_blade(c, s)
    for t in [*TIERS, "creative", "infinity"]: out[f"rack/drive_{t}"] = drive(t)
    for n, m in dict(ok="green", types="orange", full="red", off="off").items(): out[f"rack/light_{n}"] = drive_light(m)
    out["assembler/port"] = assembler_port()
    out["monolith"], out["monolith_vein"] = monolith(), monolith_vein()
    out["etcher_on"], out["etcher_off"], out["etcher_working"] = etcher(True), etcher(False), etcher(True, True)
    for i in range(3): out[f"mnemite_{i+1}"] = crystals(i)
    for t in TIERS: out[f"rack/dock_{t}"] = dock_drive(t)
    for t in TAB: out[f"part/terminal_{t}"] = panel(7, f"screen:{t}")
    out["part/item_display"], out["part/mount"] = panel(5, "count"), [B([5.6, 1.3, 5.6], [10.4, 5.4, 10.4], "gun")]
    for n, r, face, c in (("import_bus", 5.5, "arrows:in:blue", "blue"), ("export_bus", 5.5, "arrows:out:orange", "orange"), ("storage_bus", 6.8, "ring:green", "green"), ("interface", 6.8, "marks:slots:white", "white"), ("stock_sensor", 5.5, "marks:bar:red", "red")): out[f"part/{n}"] = wafer(r, face, c)
    out["part/placer"] = plane("plus", "teal"); out["part/breaker"] = plane("x", "pink"); return out
def on_side(name, els, side):
    """A pipe part on any side of its pipe. Panels are drawn for the north side, the others for the bottom."""
    if name.startswith(("terminal", "item_display")): return aim(els, side)
    if side == "down": return copy.deepcopy(els)
    if side in ("south", "up"): return aim(els if side == "south" else aim(els, "down"), "down")
    return turn(aim(els, "up"), SIDES.index(side))
def crowded(m):
    """Counts parts that would cut into a part on the next side: one pipe must take any part on every side."""
    parts = {n[5:]: e for n, e in m.items() if n.startswith("part/") and "switch" not in n}; bad = 0
    for (n, a), (k, c) in itertools.combinations_with_replacement(parts.items(), 2):
        if any(min(min(x["b"][i], y["b"][i])-max(x["a"][i], y["a"][i]) for i in range(3)) > 1e-6 for s, t in itertools.permutations(SIDES, 2) for x in on_side(n, a, s) for y in on_side(k, c, t)): bad += 1; print("OVERLAP on one pipe", n, k)
    return bad
def previews(m):
    up = lambda els: moved(els, (0, -16, 0)); out = {n.replace("part/", "on_pipe_"): up(e) for n, e in m.items() if n.startswith("part/")}
    def place(els, at, i): a, b = at(0), at(i); return moved(els, (b[0]-a[0], b[1]-a[1], 0))
    for s in ("on", "off"):
        r = list(m[f"server_rack_{s}"]); c = list(m[f"crafting_core_{s}"])
        for i, (t, l) in enumerate((("infinity", "ok"), ("quantum", "ok"), ("obsidian", "ok"), ("gold", "types"), ("gold", "ok"), ("steel", "full"), ("steel", "ok"), ("iron", "ok"))): r += place(m[f"rack/drive_{t}"], drive_at, i) + place(m[f"rack/light_{l if s == 'on' else 'off'}"], drive_at, i)
        for i, k in enumerate(("basic", "ram", "battery")): r += place(m[f"rack/blade_{k}_{s}"], blade_at, i)
        for i, k in enumerate(("quantum", "quantum", "basic", "basic", "ram", "ram", "ram", "ram", "battery", "battery")): c += place(core_blade(k, s == "on", [.9, .5, .7, .3, .8, .6][i % 6]), core_at, i)
        out[f"full_rack_{s}"], out[f"full_core_{s}"] = r, c
    m["link_gate_on"] = out["link_gate_on"] = link_gate(True, 0)
    for s in (True, False): n = "on" if s else "off"; out[f"full_antenna_{n}"] = antenna(s)+cluster(s)
    for k in range(CORE_FRAMES): out[f"antenna_frame_{k}"], out[f"link_frame_{k}"] = antenna(True)+cluster(True, BOB*math.sin(2*math.pi*k/CORE_FRAMES)), link_gate(True, k)
    for n, sides in dict(hub_a=dict(north="interface", east="export_bus", south="storage_bus", up="import_bus", down="stock_sensor"), hub_b=dict(north="terminal_items", east="interface", south="storage_bus", up="terminal_craft", down="import_bus")).items():
        out[n] = up([b for s, p in sides.items() for b in on_side(p, m[f"part/{p}"], s) + aim([B([5.6, 5.6, 1.3], [10.4, 10.4, 5.4], "gun")], s)])
    for i in range(3):
        for d in SIDES[:4]+("up",): out[f"mnemite_{i+1}_{d}"] = aim_rot(m[f"mnemite_{i+1}"], d)
    out["full_dock"] = m["drive_dock_on"] + m["rack/dock_gold"]
    work = m["assembler_on"] + [B([6.2, 6.2, 6.2], [9.8, 9.8, 9.8], "goldblock", rot={"origin": [8, 8, 8], "axis": "y", "angle": 45})]
    for d in SIDES: out[f"assembler_fed_{d}"] = work + aim(m["assembler/port"], d)
    return out

# ---- baking
def mat(e, f): return e["f"].get(f, e["m"])
def size(e, f): return tuple(max(1, round((e["b"][i]-e["a"][i])*PPU)) for i in FACES[f])
def solid(e): return not e["rot"] and M[e["m"]][3] != "glass" and not e["only"]
def hidden(e, f, els):
    """True when one solid box covers the whole face from outside."""
    if e["rot"]: return False
    ax, end = SIDE[f]; p = (e["b"] if end else e["a"])[ax]+(1e-3 if end else -1e-3)
    return any(o is not e and solid(o) and o["a"][ax] < p < o["b"][ax] and all(o["a"][i] <= e["a"][i]+1e-6 and o["b"][i] >= e["b"][i]-1e-6 for i in FACES[f]) for o in els)
def shown(els): return [(e, [f for f in FACES if (not e["only"] or f in e["only"]) and not hidden(e, f, els)]) for e in els]
def fights(name, faces):
    bad = 0
    for (a, fa), (b, fb) in itertools.combinations(faces, 2):
        if (a["rot"] or {}) != (b["rot"] or {}): continue
        for f in set(fa) & set(fb):
            ax, end = SIDE[f]; pa, pb = (a["b"] if end else a["a"])[ax], (b["b"] if end else b["a"])[ax]
            if abs(pa-pb) < 4e-3 and all(min(a["b"][i], b["b"][i])-max(a["a"][i], b["a"][i]) > 1e-3 for i in FACES[f]) and not covered(a, b, f, faces): bad += 1; print("  fight", name, f, a["m"], a["a"], a["b"], "|", b["m"], b["a"], b["b"])
    return bad
def covered(a, b, f, faces):
    o = dict(a=[max(p, q) for p, q in zip(a["a"], b["a"])], b=[min(p, q) for p, q in zip(a["b"], b["b"])], rot=None); return hidden(o, f, [e for e, _ in faces])
def main():
    m = models(); show = {**m, **(previews(m) if PREVIEW else {})}; vis = {n: shown(e) for n, e in show.items()}
    bad = sum(fights(n, v) for n, v in vis.items()) + crowded(m)
    keys = sorted({(mat(e, f), *size(e, f)) for v in vis.values() for e, fs in v for f in fs if mat(e, f) != "core"}, key=lambda k: (-k[2], -k[1], k[0])); n = 128
    while True:
        spot, x, y, row = {}, 0, 0, 0
        for k in keys:
            if x+k[1]+2 > n: x, y, row = 0, y+row, 0
            spot[k] = (x+1, y+1); x += k[1]+2; row = max(row, k[2]+2)
        if y+row <= n: break
        n *= 2
    atlas = Image.new("RGBA", (n, n))
    for k, (x, y) in spot.items():  # each patch gets a one pixel border of its own edge, so neighbors never bleed in
        p = patch(*k); w, h = p.size
        for i, j in ((-1, -1), (1, -1), (-1, 1), (1, 1), (0, -1), (0, 1), (-1, 0), (1, 0), (0, 0)): atlas.paste(p, (x+i, y+j))
    base = OUT/"assets"/NS; (base/"textures/block").mkdir(parents=True, exist_ok=True); atlas.save(base/"textures/block/monolith.png")
    strip = Image.new("RGBA", (32, 32*CORE_FRAMES)); [strip.paste(core_frame(k), (0, 32*k)) for k in range(CORE_FRAMES)]; strip.save(base/"textures/block/link_core.png")
    (base/"textures/block/link_core.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 3, "interpolate": True}}, indent=1)+"\n", encoding="utf-8", newline="\n"); u = 16/n; r = lambda l: [round(v, 4) for v in l]; total = 0
    for name, v in vis.items():
        els = []
        for e, fs in v:
            if not fs: continue
            el = {"from": r(e["a"]), "to": r(e["b"]), "faces": {f: {"uv": r([spot[k][0]*u, spot[k][1]*u, (spot[k][0]+k[1])*u, (spot[k][1]+k[2])*u] if k in spot else []), "texture": "#a"} if mat(e, f) != "core" else {"uv": [0, 0, 16, 16], "texture": "#c"} for f in fs for k in [(mat(e, f), *size(e, f))]}}
            if e["glow"]: el["light_emission"] = 15
            if e["rot"]: el["rotation"] = e["rot"]
            els.append(el)
        q = sum(len(e["faces"]) for e in els); total += q; p = base/f"models/block/{name}.json"; p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(json.dumps({"parent": "minecraft:block/block", "textures": {"a": f"{NS}:block/monolith", "particle": f"{NS}:block/monolith", **({"c": f"{NS}:block/link_core"} if any(mat(e, f) == "core" for e, fs in v for f in fs) else {})}, "elements": els}, indent=1)+"\n", encoding="utf-8", newline="\n")
        if PREVIEW: b = base/f"blockstates/{name}.json"; b.parent.mkdir(parents=True, exist_ok=True); b.write_text(json.dumps({"variants": {"": {"model": f"{NS}:block/{name}"}}})) if "/" not in name else None
        if "/" not in name or PREVIEW is False: print(f"{name}: {len(els)} boxes, {q} faces")
    (base/"rack_bays.json").write_text(json.dumps({k: [r([b[0]-f(0)[0], b[1]-f(0)[1]]) for i in range(c) for b in [f(i)]] for k, f, c in (("drives", drive_at, 10), ("blades", blade_at, 4), ("core_blades", core_at, 12))}, indent=1)+"\n", encoding="utf-8", newline="\n")
    print(f"{len(vis)} models, atlas {n}x{n}, {bad} fighting faces or overlapping parts"); return bad
if __name__ == "__main__": sys.exit(1 if main() else 0)
