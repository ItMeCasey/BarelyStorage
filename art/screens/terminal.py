"""Terminal screen designs: layout A (Stack), picked by Casey. python art/screens/terminal.py <out folder> [background picture]
Drawn in a 853 x 480 GUI window (1440p at GUI scale 3), not the smallest one."""
import sys
from pathlib import Path
from PIL import ImageFont
import gui
from gui import *
OUT = Path(sys.argv[1]); BACK = sys.argv[2] if len(sys.argv) > 2 else None
ITEMS = [("block:cobblestone", 1284000), ("block:stone", 640000), ("iron_ingot", 34120), ("gold_ingot", 12800), ("redstone", 96500), ("coal", 51200), ("copper_ingot", 20480), ("diamond", 1312), ("lapis_lazuli", 8840), ("emerald", 640), ("quartz", 7000),
 ("block:oak_log:oak_log_top", 4096), ("block:oak_planks", 9120), ("block:glass", 2210), ("block:sand", 18000), ("block:gravel", 9001), ("block:dirt", 32000), ("block:netherrack", 210000), ("block:obsidian", 420), ("stick", 880), ("string", 1460), ("bone", 910),
 ("gunpowder", 733), ("ender_pearl", 296), ("blaze_rod", 144), ("slime_ball", 512), ("leather", 230), ("wheat", 5400), ("wheat_seeds", 9900), ("carrot", 3100), ("potato", 2800), ("apple", 77), ("paper", 640), ("book", 32), ("glass_bottle", 64), ("clay_ball", 1200),
 ("brick", 900), ("block:deepslate:deepslate_top", 88000), ("block:andesite", 15000), ("block:diorite", 14200), ("block:granite", 13900), ("block:iron_block", 96), ("block:gold_block", 41), ("block:diamond_block", 12), ("block:redstone_block", 250),
 ("block:crafting_table_front:crafting_table_top", 0), ("block:furnace_front:furnace_top", 0), ("bucket", 9), ("water_bucket", 1), ("lava_bucket", 1), ("arrow", 1920), ("feather", 310), ("flint", 405), ("sugar", 222), ("egg", 48), ("block:bookshelf:oak_planks", 0),
 ("amethyst_shard", 380), ("glowstone_dust", 700), ("ghast_tear", 6), ("nether_wart", 2100), ("magma_cream", 90), ("block:white_wool", 128), ("block:tnt_side:tnt_top", 0), ("netherite_ingot", 4), ("netherite_scrap", 11), ("raw_iron", 900), ("raw_gold", 310), ("raw_copper", 1700),
 ("cookie", 18), ("bread", 64), ("golden_apple", 5), ("experience_bottle", 40), ("shears", 1), ("compass_00", 2), ("spider_eye", 60), ("rotten_flesh", 2400), ("ink_sac", 81), ("block:bricks", 340), ("block:smooth_stone", 800), ("block:end_stone", 5100), ("block:purpur_block", 256), ("snowball", 99), ("honeycomb", 30), ("block:soul_sand", 700)]
PINS = [("iron_ingot", 34120), ("redstone", 96500), ("diamond", 1312), ("block:glass", 2210), ("own:blank_pattern", 48), ("ender_pearl", 296), None, None]
INV = {0: ("iron_pickaxe", None), 1: ("block:cobblestone", 64), 2: ("bread", 21), 9: ("block:oak_log:oak_log_top", 32), 12: ("coal", 17), 27: ("diamond_sword", None), 28: ("diamond_pickaxe", None), 29: ("bucket", None), 35: ("own:wireless_terminal", None)}
TABS = ("ITEMS", "GRID", "ENCODE", "LIST")
TITLES = ("Storage Terminal", "Crafting Terminal", "Pattern Terminal", "Queue Terminal")
W, WINDOW = 186, 480
SIZES = {"Small": 5, "Medium": 7, "Large": 9, "Full": (WINDOW-16-209)//18}  # rows of items next to a crafting grid; Full is as many as the window fits
def height(rows): return 209+rows*18
def base(tab, rows, theme="dark", left=22):
    h = height(rows); g = Gui(306, WINDOW, theme, BACK); g.x, g.y = left, (WINDOW-h)//2
    for i, n in enumerate(("HEIGHT", "SORT", "ARROW_DOWN", "EYE", "FLUID", "SYNC")): g.button(-14, i*14, n, n == "SYNC")
    g.panel(0, 0, W, h); g.header(W, TITLES[tab]); g.text("42%", 143, 6, "muted", align=1); g.fill(146, 7, 6, 6, GREEN)
    for i, n in enumerate(TABS):
        g.fill(12+i*18, 18, 17, 14, "slot" if i == tab else "button"); g.glyph(n, 16+i*18, 20, "accent" if i == tab else "muted", 9)
        if i == tab: g.fill(12+i*18, 31, 17, 1, "accent")
    g.field(88, 18, 86, 14); g.glyph("SEARCH", 92, 21, "muted", 8); y = h-84
    for k in range(36): it, n = INV.get(k, (None, None)); g.slot(12+k % 9*18, y+k//9*18+(4 if k >= 27 else 0), it, n)
    return g, y-62
def items(g, rows):
    g.x += 4  # the list, like the inventory, is centered in the window; the scroll bar sits in the right margin
    g.fill(8, 36, 18, 18, "button"); g.glyph("PIN", 12.5, 40.5, "muted", 9)
    for i, p in enumerate(PINS): g.slot(26+i*18, 36, *(p or ()))
    for k in range(9*rows):
        it, n = ITEMS[k % len(ITEMS)] if k < len(ITEMS) else (None, None); g.slot(8+k % 9*18, 57+k//9*18, it, n or None, mark="accent" if n == 0 else None)
        if n == 0: g.glyph("PLUS", 18+k % 9*18, 67+k//9*18, "accent", 7)
    g.scroll(172.5, 57, rows*18, 0, min(1, rows/14)); g.x -= 4
def terminal(tab, rows, theme="dark", card=False):
    g, y = base(tab, rows, theme)
    if tab == 3: queue(g, y); return g
    items(g, rows+3 if tab == 0 else rows)
    if tab == 1: craft(g, y)
    if tab == 2: pattern(g, y)
    if card: item_card(g)
    return g
def craft(g, y):
    for k in range(9): g.slot(30+k % 3*18, y+k//3*18, {0: "iron_ingot", 1: "iron_ingot", 2: "iron_ingot", 4: "stick", 7: "stick"}.get(k))
    g.glyph("ARROW_RIGHT", 90, y+21, "accent", 12); g.slot(108, y+18, "iron_pickaxe")
    for i, n in enumerate(("CLEAR", "BALANCE", "REFILL")): g.button(144, y+6+i*14, n)
MODES = ("block:crafting_table_front:crafting_table_top", "block:stonecutter_side:stonecutter_top", "block:smithing_table_front:smithing_table_top", "block:furnace_front_on:furnace_top", "anvil")
def pattern(g, y, mode=0):
    """Everything sits on the inventory's columns: ingredients 1 to 3, arrow 4, results 5 and 6, buttons 7 and 8, patterns 9."""
    col = lambda n: 12+(n-1)*18
    if mode == 4:
        g.slot(col(1), y, "diamond_sword"); g.glyph("PLUS", col(2)+5, y+5, "accent", 8); g.slot(col(3), y, "enchanted_book"); g.slot(col(5), y, "diamond_sword")
        g.field(col(1), y+20, 90, 14); g.text("Fang", col(1)+4, y+23); g.glyph("ENERGY", col(1), y+42, "accent", 8); g.text("3.5k", col(1)+11, y+42)
    else:
        for k in range(9): g.slot(col(1)+k % 3*18, y+k//3*18, {0: "iron_ingot", 1: "iron_ingot", 2: "iron_ingot", 3: "iron_ingot", 4: "block:oak_planks", 5: "iron_ingot", 7: "iron_ingot"}.get(k))
        g.glyph("TAG", col(3)-8, y+19, "accent", 7)
        for k in range(6): g.slot(col(5)+k % 2*18, y+k//2*18, "hopper" if k == 0 else None)
    g.glyph("ARROW_RIGHT", col(4)+4, y+(4 if mode == 4 else 22), "accent", 10)
    for i, m in enumerate(MODES):
        x, q = 125+i % 2*14, y+i//2*14; g.fill(x, q, 12, 12, "button"); g.frame(x, q, 12, 12, "accent" if i == mode else "border"); g.icon(m, x+2, q+2, 8)
    g.button(125, y+42, "TAG", mode != 4); g.button(139, y+42, "CLEAR")
    g.slot(col(9), y, "own:blank_pattern", 48); g.button(col(9)+3, y+21, "SAVE", c="accent"); g.slot(col(9), y+36)
def item_card(g):
    """The picked item, in a Core side panel."""
    x = W+2; g.panel(x, 0, 88, 86); g.slot(x+5, 8, "iron_ingot", mark="accent"); g.text("Iron Ingot", x+26, 9); g.text("34,120", x+26, 18, "accent")
    for i, (n, a, b, c) in enumerate((("TICKS", "Per min", "+120", GREEN), ("STORAGE", "Racks", "2", "text"), ("CHEST", "Chests", "1", "text"))): g.glyph(n, x+5, 32+i*11, "muted", 9); g.text(a, x+17, 33+i*11, "muted"); g.text(b, x+83, 33+i*11, c, align=1)
    for i, (n, on) in enumerate((("CRAFT_ALL", 0), ("EYE", 0), ("PIN", 1), ("SUPPLY", 0))): g.button(x+5+i*14, 69, n, on)
JOBS = [("own:quantum_drive", "128M Drive", 1, .62, "Assembler", None), ("block:glass", "Glass", 512, .35, "Furnace", None), ("block:piston_side:piston_top", "Piston", 64, .2, "No Assembler", ORANGE), ("own:speed_upgrade", "Speed Upgrade", 4, 0, "Missing 12 Redstone", RED), ("bread", "Bread", 256, 0, "Waiting", "muted")]
def queue(g, y):
    g.x += 4
    g.text("Threads", 8, 41, "muted"); g.bar(53, 43, 22, .5); g.text("2/4", 78, 41); g.text("RAM", 102, 41, "muted"); g.bar(124, 43, 22, .75); g.text("6/8", 170, 41, align=1)
    h = y-62; g.fill(8, 55, 162, h, "slot"); g.frame(8, 55, 162, h, "slot_border"); g.scroll(172.5, 55, h, 0, 1)
    for i, (it, n, a, v, s, c) in enumerate(JOBS):
        q = 56+i*27
        if i == 2: g.fill(9, q, 160, 27, "hover"); g.fill(9, q, 2, 27, "accent")
        g.icon(it, 14, q+5); g.text(n, 34, q+4); g.text("x"+fmt(a), 34+g.width(n)+5, q+4, "muted"); g.text(s, 34, q+13, c or "text"); g.bar(34, q+23, 120, v, c if isinstance(c, tuple) else "accent", 2); g.glyph("CROSS", 157, q+8, "muted", 9)
    g.text("Piston", 8, y-1); g.text("12/64", 170, y-1, "accent", align=1)
    for i, (n, a, w, t, c) in enumerate((("block:piston_side:piston_top", 0, "Piston", "No Assembler", ORANGE), ("block:oak_planks", 1, "Oak Planks", "Done", GREEN), ("iron_ingot", 1, "Iron Ingot", "Stored", GREEN))): g.icon(n, 8+a*9, y+9+i*15, 13); g.text(w, 25+a*9, y+12+i*15); g.text(t, 151, y+12+i*15, c, align=1)
    for i, n in enumerate(("PAUSE", "PRIORITY_UP", "EYE")): g.button(158, y+10+i*14, n)
    g.x -= 4
def preview():
    g = terminal(0, SIZES["Large"]); g.im = Image.blend(g.im, Image.new("RGBA", g.im.size, (0, 0, 0, 255)), .5); g.d = ImageDraw.Draw(g.im); w, h = 224, 206; g.x, g.y = 38, (WINDOW-h)//2; g.panel(0, 0, w, h)
    g.slot(8, 8, "own:quantum_drive", mark="accent"); g.text("128M Drive", 31, 13); g.button(118, 11, "MINUS"); g.field(132, 11, 32, 12, ""); g.text("2", 148, 13, align=.5); g.button(166, 11, "PLUS"); g.theme(w-29, 4); g.button(w-15, 4, "MODE_BLOCKED")
    for t, x in (("Stored", 134), ("Craft", 170), ("Missing", 214)): g.text(t, x, 31, "muted", align=1)
    g.fill(8, 41, 208, 122, "slot"); g.frame(8, 41, 208, 122, "slot_border")
    rows = [(0, "own:drive_housing", "Drive Housing", 0, 2, 0), (1, "iron_ingot", "Iron Ingot", 34120, 0, 0), (1, "block:glass", "Glass", 2210, 0, 0), (0, "own:quantum_storage_core", "128M Core", 1, 1, 0), (1, "own:obsidian_storage_core", "4M Core", 1, 3, 0), (1, "ender_pearl", "Ender Pearl", 296, 0, 0), (1, "netherite_ingot", "Netherite", 4, 0, 2)]
    for i, (d, it, n, a, b, m) in enumerate(rows):
        y = 42+i*17.1
        if m: g.fill(9, y, 206, 17, RED, 50)
        g.icon(it, 12+d*9, y+2, 13); g.text(g.cut(n, 76), 29+d*9, y+5); g.text(fmt(a), 134, y+5, "text" if a else "muted", align=1); g.text(fmt(b) if b else "-", 170, y+5, "accent" if b else "muted", align=1); g.text(fmt(m) if m else "-", 212, y+5, RED if m else "muted", align=1)
    g.text("RAM", 8, 171, "muted"); g.bar(30, 173, 50, .5); g.text("4/8", 84, 171); g.text("Steps", 122, 171, "muted"); g.text("9", 152, 171); g.tbutton(8, 187, 101, "Cancel"); g.tbutton(115, 187, 101, "Start", c="muted"); return g
PARTS = (("Ingredients", 12, 0), ("Takes any planks, not just oak", 30, 18), ("Results, now six", 84, 0), ("Crafting pattern", 125, 0), ("Stonecutting pattern", 139, 0), ("Smithing pattern", 125, 14), ("Processing, other machines", 139, 14),
 ("Anvil pattern", 125, 28), ("Substitutes on or off", 125, 42), ("Clear the grid", 139, 42), ("Blank patterns", 156, 0), ("Save the pattern", 159, 21), ("Finished pattern", 156, 36))
ANVIL_PARTS = (("Item", 12, 0), ("Book, material or second item", 48, 0), ("New name", 12, 20), ("Power it costs", 12, 42), ("Result", 84, 0), ("Any damage on or off", 125, 42))
def labels():
    """The pattern workspace close up, with a number on every part and its name below, for Casey only: none of this is in the game."""
    old, gui.S = gui.S, 6; g = Gui(410, 158); f = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 31); small = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 25)
    def badge(n, x, y): c = (g.px(x+g.x), g.px(y+g.y)-(8 if g.y else 0)); g.d.ellipse([c[0]-17, c[1]-17, c[0]+17, c[1]+17], fill=(92, 214, 146, 255), outline=(16, 20, 24, 255), width=3); g.d.text(c, str(n), font=small, fill=(16, 20, 24, 255), anchor="mm")
    for mode, parts, left in ((0, PARTS, 12), (4, ANVIL_PARTS, 212)):
        g.x, g.y = left, 14; g.fill(0, -8, 186, 70, "panel"); pattern(g, 0, mode); rows = 7 if mode == 0 else 6
        for i, (t, x, y) in enumerate(parts): badge(i+1, x, y)
        g.y = 0
        for i, (t, _, _) in enumerate(parts): x, y = 6+i//rows*88, 84+i % rows*10.5; badge(i+1, x, y); g.d.text((g.px(x+6+g.x), g.px(y)), t, font=f, fill="white", anchor="lm")
    g.im.convert("RGB").save(OUT/"terminal_pattern_buttons.png"); gui.S = old
def sheet(pics, cols, name, w):
    """Puts pictures next to each other with their titles."""
    k = gui.S; h = pics[0][1].im.height; s = Image.new("RGB", (w*k*cols+4*(cols-1), (h+k*16)*-(-len(pics)//cols)), (30, 32, 36)); d = ImageDraw.Draw(s); f = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", k*10)
    for i, (t, g) in enumerate(pics): x, y = i % cols*(w*k+4), i//cols*(h+k*16); s.paste(g.im.convert("RGB").crop((0, 0, w*k, h)), (x, y+k*16)); d.text((x+k*5, y+k), t, font=f, fill="white")
    s.save(OUT/name)
if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True); gui.S = 2; L = SIZES["Large"]
    sheet([(f"{n}: {r} rows with the grid, {r+3} without", terminal(1, r)) for n, r in SIZES.items()], 4, "terminal_sizes.png", 232)
    WINDOW = height(L)+12; gui.S = 4
    sheet([("Items, with the picked item beside it", terminal(0, L, card=True)), ("Crafting", terminal(1, L)), ("Patterns", terminal(2, L)), ("Queue", terminal(3, L)), ("Craft preview", preview()), ("Crafting, Monolith colors", terminal(1, L, "monolith"))], 3, "terminal_tabs.png", 306)
    labels()
    gui.S = 4; NAMES = ("light", "medium", "dark", "monolith")
    sheet([(n.title(), terminal(2, L, n)) for n in NAMES]+[(n.title()+" queue", terminal(3, L, n)) for n in NAMES], 4, "terminal_themes.png", 212)
