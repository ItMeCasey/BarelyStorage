"""Interface and Server Rack screens, in the terminal's style. python art/screens/machines.py <out folder> [background picture]"""
import gui, terminal
from gui import *
from terminal import BACK, INV, sheet
W, WINDOW = 186, 316
def window(title, h, buttons, theme="dark", light=GREEN, left=22, menu=None):
    g = Gui(left+398, WINDOW, theme, BACK); g.x, g.y = left, (WINDOW-h)//2
    for i, (n, on) in enumerate(buttons): g.button(-14, i*14, n, on)
    g.panel(0, 0, W, h); g.header(W, title, menu); g.fill(146, 7, 6, 6, light); y = h-84
    for k in range(36): g.slot(12+k % 9*18, y+k//9*18+(4 if k >= 27 else 0), *INV.get(k, (None, None)))
    return g
def head(g, t, y, right=None):
    g.text(t, 12, y, "muted"); e = 174-(g.width(right)+4 if right else 0); g.rule(15+g.width(t), y+4, e-15-g.width(t))
    if right: g.text(right, 174, y, "muted", align=1)
def step(g, x, y, w, t): g.button(x, y, "MINUS"); g.field(x+13, y, w-26, 12); g.text(t, x+w/2, y+2, align=.5); g.button(x+w-12, y, "PLUS")
def cards(g, items, redstone=True):
    """Core's upgrade strip: the redstone button on top, the cards under it."""
    x = W+2; q = 20 if redstone else 6; g.panel(x, 0, 26, q+4+len(items)*18); g.button(x+7, 6, "REDSTONE") if redstone else None
    for i, c in enumerate(items): g.slot(x+4, q+i*18, c and f"own:{c}_upgrade")
FITS = {"Interface": ("Speed", "Capacity", "Efficiency", "Crafting"), "Import Bus": ("Speed", "Filter", "Fuzzy", "Efficiency"), "Export Bus": ("Speed", "Filter", "Fuzzy", "Crafting", "Efficiency"), "Storage Bus": ("Filter", "Fuzzy", "Overflow", "Efficiency"), "Stock Sensor": ("Fuzzy",), "Assembler": ("Speed", "Efficiency"), "Etcher": ("Speed", "Efficiency"), "Drive": ("Fuzzy", "Overflow", "Balance")}
def tip(g, x, y, names, first=None):
    """The game's tooltip for a card slot at x, y: the card in it, if any, then every other card that fits."""
    rows = ([(first+" Upgrade", "text")] if first else [])+[(n+" Upgrade", "muted") for n in names if n != first]; w = max(g.width(t) for t, _ in rows); x += 26; y += 4
    g.fill(x-4, y-4, w+8, len(rows)*10+6, (16, 0, 16)); g.frame(x-3, y-3, w+6, len(rows)*10+4, (58, 12, 122))
    for i, (t, c) in enumerate(rows): g.text(t, x, y+i*10, (255, 255, 255) if c == "text" else (170, 170, 170))
IN, OUT_, RED_, GRAY = (63, 123, 224), (233, 139, 46), (210, 67, 61), (119, 118, 138)
SIDES = {"top": (1, 0, "block:smoker_front_on:smoker_top", IN, OUT_), "left": (0, 1, "block:furnace_front_on:furnace_top", IN, OUT_), "front": (1, 1, None, GRAY, GRAY), "right": (2, 1, "block:blast_furnace_front_on:blast_furnace_top", OUT_, OUT_), "bottom": (1, 2, "block:barrel_side:barrel_top", RED_, RED_), "back": (2, 2, "pipe", IN, OUT_)}
def sides(g, y=0):
    """Core's side settings window with only the six sides, opened by the settings button."""
    x = -65; g.panel(x, y, 49, 49)
    for c, r, it, a, b in SIDES.values():
        q, w = x+5+c*13, y+6+r*13
        if it == "pipe": g.fill(q+1, w+4, 10, 4, (38, 42, 48)); g.fill(q+1, w+4, 10, 1, GREEN); g.fill(q+1, w+7, 10, 1, GREEN)
        elif it: g.icon(it, q+1, w+1, 10)
        g.fill(q, w, 11, 1, a); g.fill(q, w+1, 1, 10, a); g.fill(q+11, w, 1, 11, b); g.fill(q, w+11, 12, 1, b)
PATTERNS = ["crafting"]*4+["stonecutting"]*2+["smithing", "anvil"]+["processing"]*8
STOCK = [("iron_ingot", 64, 64), ("redstone", 41, 64), ("coal", 128, 128), ("block:glass", 0, 32), ("water_bucket", "8B", None), None, None, None, None]
MAKES = [("iron_pickaxe", None), ("hopper", None), ("block:piston_side:piston_top", None), ("bucket", None), ("block:stone_bricks", None), ("block:smooth_stone", None), ("netherite_sword", None), ("diamond_sword", None), ("iron_ingot", None), ("gold_ingot", None), ("block:glass", None), ("copper_ingot", None), ("brick", None), ("block:smooth_stone", None), ("charcoal", None), ("netherite_scrap", None)]
def interface(rows, block, theme="dark", sneak=False, menu=False, left=22):
    top = 18; h = top+10+rows*18+4+10+23+17+10+18+6+84
    g = window("Interface Block" if block else "Interface", h, [("LOCK", 1), ("EYE", 1)], theme, left=left, menu=menu if block else None)
    if menu: sides(g)
    y = top; head(g, "Patterns", y, f"{len(PATTERNS[:rows*9])}/{rows*9}"); y += 10
    for k in range(rows*9):
        x, q = 12+k % 9*18, y+k//9*18
        if k >= len(PATTERNS): g.slot(x, q)
        elif sneak: g.slot(x, q, *MAKES[k])
        else: g.slot(x, q, f"own:{PATTERNS[k]}_pattern")
    y += rows*18+4; head(g, "Stock", y); y += 10
    for i, s in enumerate(STOCK):
        x = 12+i*18
        if not s: g.slot(x, y); continue
        n, a, want = s; g.slot(x, y, n, a or None, mark="accent" if i == 1 else None, ghost=a == 0); v = 1 if want is None else a/want; g.bar(x+1, y+18, 16, v, GREEN if v == 1 else "accent", 2)
    y += 23; g.text("Redstone", 12, y+2); step(g, 100, y, 74, "64"); y += 17; head(g, "Waiting", y); y += 10
    for i in range(9): g.slot(12+i*18, y, *(("raw_iron", 12) if i == 0 else ()))
    cards(g, ["capacity"]*(rows-1)+["crafting"]+[None]*(4-rows) if rows < 4 else ["capacity"]*3+["crafting"]); return g
DRIVES = [("quantum", "128M", 61e6, 128e6), ("obsidian", "4M", 1.9e6, 4e6), ("gold", "256K", 201e3, 256e3), ("steel", "64K", 41e3, 64e3), ("iron", "8K", 8000, 8000), ("infinity", "Infinity", None, None), ("gold", "256K", 0, 256e3), None, None, None]
def rack(pick=None, theme="dark"):
    g = window("Server Rack", 242, [("LIST", 0)], theme); g.text("47%", 143, 6, "muted", align=1)
    for i, d in enumerate(DRIVES):
        x, y = 12+i//5*82, 18+i % 5*19
        if not d: g.slot(x, y, "own:drive_housing", ghost=True); g.fill(x+20, y+8, 58, 1, "slot_border"); continue
        t, n, a, cap = d; g.slot(x, y, f"own:{t}_drive", mark="accent" if i == pick else None); v = 1 if cap is None else a/cap
        g.text(n, x+21, y+2)
        if not cap: g.icon("block:cobblestone", x+70, y+1, 10)
        else: g.text(f"{round(v*100)}%", x+80, y+2, RED if v == 1 else "muted", align=1)
        g.bar(x+21, y+12, 59, v, GREEN if cap is None else RED if v == 1 else "accent")
    for i, b in enumerate(("quantum_core", "ram_blade", "ram_blade", None)): g.slot(12+i*18, 117, f"own:{b}" if b else "own:basic_core", ghost=b is None)
    for i, (n, v, t) in enumerate((("Threads", .25, "4/16"), ("RAM", .31, "60/192"))): q = 117+i*10; g.text(n, 94, q, "muted"); g.text(t, 174, q, align=1)
    g.glyph("ENERGY", 12, 141, "accent", 8); g.bar(23, 143, 52, .78); g.text("312k / 400k", 80, 141); g.text("-38/t", 174, 141, "muted", align=1)
    if pick is not None: drive(g, DRIVES[pick])
    return g
def drive(g, d):
    x = W+2; g.panel(x, 0, 92, 157); t, n, a, cap = d; g.slot(x+5, 7, f"own:{t}_drive", mark="accent"); g.text(n+" Drive", x+26, 8); g.text(f"{fmt(a)} / {fmt(cap)}", x+26, 17, "muted")
    g.text("Types", x+5, 30, "muted"); g.text("47/64", x+87, 30, align=1); g.text("Priority", x+5, 42, "muted"); step(g, x+5, 52, 82, "10")
    g.text("Filter", x+5, 69, "muted"); g.button(x+75, 67, "FILTER_WHITELIST", True)
    for k in range(9): it = ("iron_ingot", "gold_ingot", "copper_ingot", "raw_iron", "raw_gold"); g.slot(x+5+k % 3*18, 81+k//3*18, it[k] if k < 5 else None)
    for i, c in enumerate(("fuzzy", "overflow", None)): g.slot(x+69, 81+i*18, c and f"own:{c}_upgrade")
    g.bar(x+5, 142, 82, a/cap); g.text(f"{fmt(cap-a)} free", x+5, 147, "muted")
if __name__ == "__main__":
    gui.S = 4
    sheet([("Interface, on a pipe", interface(1, False, left=72)), ("Interface Block, side settings open", interface(4, True, menu=True, left=72)), ("In Monolith", interface(2, True, "monolith", menu=True, left=72))], 3, "interface.png", 294)
    sheet([("Server Rack", rack()), ("With a drive picked", rack(2)), ("Monolith", rack(2, "monolith"))], 3, "rack.png", 310)
    sheet([("Patterns", interface(2, True)), ("Sneak held: what they make", interface(2, True, sneak=True))], 2, "pattern_sneak.png", 242)
