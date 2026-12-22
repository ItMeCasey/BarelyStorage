"""Bus, Stock Sensor, Assembler, Crafting Core and Drive Dock screens. python art/screens/parts.py <out folder> [background picture]"""
import gui, machines
from gui import *
from machines import FITS, W, cards, head, step, tip, window
from terminal import ITEMS, sheet
machines.WINDOW = 250
def interface_icon(g, x, y):
    for i, c in enumerate(((38, 42, 50), (214, 220, 226), (38, 42, 50), (214, 220, 226), (38, 42, 50), (214, 220, 226))): d = (0, 2, 3, 4.5, 5.5, 6.5)[i]; g.fill(x+d, y+d, 14-2*d, 14-2*d, c)
def target(g, it, name, right, y=18):
    """What the part touches, and how fast it works."""
    g.fill(12, y, 18, 18, "button"); g.frame(12, y, 18, 18, "border"); interface_icon(g, 14, y+2) if it == "interface" else g.icon(it, 14, y+2, 14); g.text(name, 34, y+5); g.text(right, 174, y+5, "muted", align=1)
def bus(title, buttons, tgt, rate, filt, rows, up, priority=None, theme="dark"):
    h = 40+(16 if priority else 0)+14+rows*18+6+84; g = window(title, h, buttons, theme); target(g, *tgt, rate); y = 40
    if priority: g.text("Priority", 12, y+2, "muted"); step(g, 100, y, 74, priority); y += 16
    g.text("Filter", 12, y+2, "muted"); g.fill(16+g.width("Filter"), y+6, 142-g.width("Filter"), 1, "border"); y += 14
    if filt is not None: g.button(162, y-14, "FILTER_WHITELIST", True)
    for k in range(rows*9): g.slot(12+k % 9*18, y+k//9*18, filt[k] if k < len(filt) else None)
    cards(g, up); return g
def sensor(theme="dark"):
    g = window("Stock Sensor", 40+16+18+84, [], theme); g.slot(12, 18, "redstone", mark="accent"); g.text("Redstone", 34, 19); g.text("96,500", 34, 28, "accent")
    g.button(158, 21, "REDSTONE", True, 16); g.text("15", 153, 25, "text", align=1)
    g.tbutton(12, 42, 60, "Below"); step(g, 78, 42, 96, "100,000"); g.bar(12, 60, 162, .965); cards(g, ["fuzzy"], False); return g
def assembler(theme="dark", stuck=False):
    g = window("Assembler", 18+22+58+12+84, [], theme, light=ORANGE if stuck else GREEN)
    target(g, "interface", "No Interface" if stuck else "Interface", "" if stuck else "2/s"); y = 40
    for k in range(9): g.slot(30+k % 3*18, y+k//3*18, None if stuck else {0: "iron_ingot", 1: "iron_ingot", 2: "iron_ingot", 4: "stick", 7: "stick"}.get(k), ghost=stuck)
    g.glyph("ARROW_RIGHT", 90, y+22, "muted" if stuck else "accent", 10); g.slot(108, y+18, "iron_pickaxe"); g.bar(12, y+59, 162, 0 if stuck else .6); cards(g, ["speed", "speed", "efficiency", None]); return g
def etcher(theme="dark"):
    g = window("Etcher", 18+58+14+84, [("MODE_EXPORT", 1)], theme)
    for i, (it, n) in enumerate((("own:blank_wafer", 12), ("diamond", 7), ("ender_pearl", 5))): g.slot(30, 18+i*18, it, n)
    g.fill(52, 44, 46, 2, "track"); g.fill(52, 44, 28, 2, "accent"); g.glyph("ARROW_RIGHT", 99, 40, "accent", 10); g.slot(116, 36, "own:quantum_chip", 3)
    g.glyph("ENERGY", 12, 77, "accent", 8); g.bar(24, 79, 70, .7); g.text("28k / 40k", 100, 77); cards(g, ["speed", None, "efficiency", None]); return g
BLADES = ["quantum_core", "quantum_core", "basic_core", "basic_core", "ram_blade", "ram_blade", "ram_blade", "ram_blade", "battery_blade", "battery_blade", None, None]
def core(theme="dark"):
    g = window("Crafting Core", 18+40+6+34+6+48+84, [("LIST", 0)], theme)
    for i, b in enumerate(BLADES): g.slot(12+i % 6*18, 18+i//6*18, f"own:{b}" if b else "own:basic_core", ghost=b is None)
    g.text("Depth", 126, 20, "muted"); g.text("Any", 174, 20, align=1); g.glyph("ENERGY", 126, 38, "accent", 8); g.text("-56/t", 174, 38, align=1)
    for i, (n, v, t) in enumerate((("Threads", 12/34, "12/34"), ("RAM", 148/400, "148/400"))): y = 60+i*12; g.text(n, 12, y, "muted"); g.bar(56, y+2, 74, v); g.text(t, 174, y, align=1)
    head(g, "Crafting", 86, "3")
    for i, (it, n, a, v) in enumerate((("own:quantum_drive", "128M Drive", 1, .62), ("block:glass", "Glass", 512, .35), ("block:piston_side:piston_top", "Piston", 64, .2))): y = 97+i*16; g.icon(it, 12, y, 13); g.text(n, 29, y+3); g.text("x"+fmt(a), 34+g.width(n), y+3, "muted"); g.bar(124, y+5, 50, v)
    return g
def dock(theme="dark"):
    g = window("Drive Dock", 18+22+10+54+6+12+18+6+84, [], theme); g.slot(12, 18, "own:gold_drive", mark="accent"); g.text("256K Drive", 34, 19); g.text("201k / 256k", 34, 28, "muted")
    for i, (n, on) in enumerate((("MODE_IMPORT", 0), ("PAUSE", 0), ("MODE_EXPORT", 1))): g.button(126+i*16, 19, n, on, 16)
    g.bar(12, 39, 162, .77); head(g, "Items", 45, "47/64")
    for k in range(27): it, n = ITEMS[k]; g.slot(12+k % 9*18, 55+k//9*18, it, max(1, n//40))
    g.scroll(176.5, 55, 54, 0, .5); head(g, "Charge", 113)
    for i, (it, v) in enumerate((("own:wireless_terminal", .8), ("own:network_tool", 1))): x = 12+i*82; g.slot(x, 124, it); g.bar(x+21, 132, 40, v, GREEN if v == 1 else "accent"); g.text(f"{round(v*100)}%", x+80, 129.5, "muted", align=1) if v < 1 else g.text("Full", x+80, 129.5, align=1)
    return g
CHEST = ("block:barrel_side:barrel_top", "Barrel"); FURNACE = ("block:furnace_front_on:furnace_top", "Furnace")
if __name__ == "__main__":
    gui.S = 4; ores = ["raw_iron", "raw_gold", "raw_copper", "coal", "diamond"]
    sheet([("Import Bus", bus("Import Bus", [], CHEST, "80/s", ores, 1, ["speed", None, None, None])),
           ("Export Bus", bus("Export Bus", [("DIST_ROUND_ROBIN", 0)], FURNACE, "160/s", ["coal", "raw_iron"], 1, ["speed", "speed", "crafting", None])),
           ("Storage Bus", bus("Storage Bus", [("MODE_OPEN", 0)], CHEST, "14 types", ores+["iron_ingot", "gold_ingot", "copper_ingot"], 2, ["filter", "fuzzy", None, None], "10")),
           ("Stock Sensor", sensor())], 4, "buses.png", 242)
    sheet([("Assembler", assembler()), ("Assembler without an Interface", assembler(stuck=True)), ("Crafting Core", core()), ("Drive Dock", dock())], 4, "blocks.png", 242)
    sheet([("Etcher", etcher()), ("In Monolith", etcher("monolith"))], 2, "etcher.png", 242)
    a = bus("Export Bus", [("DIST_ROUND_ROBIN", 0)], FURNACE, "160/s", ["coal", "raw_iron"], 1, ["speed", "speed", "crafting", None]); tip(a, W+6, 20+3*18, FITS["Export Bus"])
    b = assembler(); tip(b, W+6, 20, FITS["Assembler"], "Speed")
    c = machines.rack(2); tip(c, W+2+69, 81+36, FITS["Drive"])
    sheet([("Empty slot", a), ("Slot with a card in it", b), ("Drive settings", c)], 3, "upgrade_slots.png", 420)
