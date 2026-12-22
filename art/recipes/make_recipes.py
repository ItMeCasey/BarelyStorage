"""The recipe table: checks it, counts what everything costs in plain Minecraft materials, and draws recipes_*.png.

python art/recipes/make_recipes.py      (writes next to this file)

"etch" as the pattern means the Etcher makes it. One line per recipe: result, count, pattern rows, key. An empty pattern means shapeless and the key is a list. Our own items start
with "+". "+pipe" is a tag: our Storage Pipe or the Barely Pipes one that carries the storage network.
"""
import json, math, sys
from collections import Counter
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
HERE = Path(__file__).resolve().parent; ART = HERE.parent; sys.path.insert(0, str(ART/"screens")); sys.dont_write_bytecode = True
import gui
I, R, G, C, P = "iron_ingot", "redstone", "gold_ingot", "copper_ingot", "+pipe"; RB, IB, GP, EP, EE = "redstone_block", "iron_block", "glass_pane", "ender_pearl", "ender_eye"
BP, LC, MC_, QC = "+blank_pattern", "+logic_chip", "+memory_chip", "+quantum_chip"
def bus(center, corner): return [" P ", "IMI", "XLX"], {"P": P, "I": I, "M": center, "X": corner, "L": LC}
def card(corner, chip=LC): return ["XRX", "RLR", "XRX"], {"X": corner, "R": R, "L": chip}
def bigger(corner, top, core, chip=MC_): return ["XTX", "CMC", "XCX"], {"X": corner, "T": top, "C": core, "M": chip}
ETCH = "etch"  # made in the Etcher from up to three things
WILD = {"mnemite_crystal"}  # grows on Monoliths
T = {
"Mnemite": [
 ("etcher", 1, ["IGI", "GCG", "IRI"], {"I": I, "G": G, "C": "+mnemite_crystal", "R": RB}),
 ("living_monolith", 1, [" O ", "OCO", " O "], {"O": "obsidian", "C": "+mnemite_crystal"}),
 ("mnemite_dust", 2, ETCH, ["+mnemite_crystal"]),
 ("blank_wafer", 1, ETCH, ["glass", "+mnemite_dust"]),
 ("logic_chip", 1, ETCH, ["+blank_wafer", G]),
 ("memory_chip", 1, ETCH, ["+blank_wafer", "lapis_lazuli"]),
 ("quantum_chip", 1, ETCH, ["+blank_wafer", "diamond", EP]),
],
"Early": [
 ("pipe", 6, ["III", "EEE", "III"], {"I": I, "E": "emerald"}),
 ("server_rack", 1, ["IHI", "IRI", "IHI"], {"I": I, "H": "hopper", "R": RB}),
 ("drive_housing", 1, ["IGI", "R R", "III"], {"I": I, "G": GP, "R": R}),
 ("8K Core", 1, ["RIR", "IBI", "RIR"], {"R": R, "I": I, "B": "barrel"}),
 ("8K Drive", 1, [], ["+drive_housing", "+8K Core"]),
 ("terminal", 1, ["IGI", "RPR", "ILI"], {"I": I, "G": GP, "R": R, "P": P, "L": LC}),
 ("crafting_module", 1, [], [LC, R, GP, "crafting_table"]),
 ("64K Core", 1, *bigger(IB, R, "+8K Core")),
 ("import_bus", 1, *bus("hopper", "lapis_lazuli")),
 ("export_bus", 1, *bus("hopper", C)),
 ("storage_bus", 1, *bus("hopper", R)),
 ("switch", 1, [], [P, "lever", R]),
],
"Autocrafting": [
 ("blank_pattern", 2, [], ["paper", R, "iron_nugget"]),
 ("pattern_module", 1, [], [LC, R, GP, BP]),
 ("queue_module", 1, [], [LC, R, GP, "clock"]),
 ("basic_core", 1, ["IGI", "GLG", "IRI"], {"I": I, "G": G, "L": LC, "R": RB}),
 ("interface", 1, *bus("dropper", R)),
 ("interface_block", 1, [], ["+interface"]),
 ("assembler", 1, ["IGI", "GTG", "ILI"], {"I": I, "G": "glass", "T": "crafting_table", "L": LC}),
 ("256K Core", 1, *bigger(G, RB, "+64K Core")),
 ("speed_upgrade", 1, *card(G)), ("capacity_upgrade", 1, *card("lapis_lazuli")), ("filter_upgrade", 1, *card("iron_nugget")), ("fuzzy_upgrade", 1, *card("string")),
 ("balance_upgrade", 1, *card(C)), ("overflow_upgrade", 1, *card("cactus")), ("crafting_upgrade", 1, *card("crafting_table")),
 ("efficiency_upgrade", 1, *card("quartz")),
],
"Middle": [
 ("stock_sensor", 1, *bus("comparator", R)),
 ("item_display", 1, [], [P, "item_frame", GP, LC]),
 ("placer", 1, *bus("dispenser", R)),
 ("breaker", 1, *bus("piston", R)),
 ("network_tool", 1, [" QI", " LQ", "I  "], {"Q": "quartz", "L": LC, "I": I}),
 ("ram_blade", 1, ["LQL", "QCQ", "LML"], {"L": "lapis_lazuli", "Q": "quartz", "C": "+basic_core", "M": MC_}),
 ("battery_blade", 1, ["CRC", "RBR", "CRC"], {"C": C, "R": RB, "B": "+basic_core"}),
 ("crafting_core", 1, ["IGI", "BSB", "IMI"], {"I": I, "G": G, "B": "+basic_core", "S": "+server_rack", "M": MC_}),
 ("drive_dock", 1, ["IGI", "CHC", "ILI"], {"I": I, "G": GP, "C": C, "H": "+drive_housing", "L": LC}),
 ("4M Core", 1, *bigger("obsidian", "gold_block", "+256K Core")),
 ("pattern_list_module", 1, [], [LC, R, GP, "book"]),
 ("portable_drive", 1, [], ["+8K Drive", "+terminal", RB]),
],
"Late": [
 ("wireless_terminal", 1, [" E ", "RTR", " Q "], {"E": EP, "R": R, "T": "+terminal", "Q": QC}),
 ("wireless_antenna", 1, [" A ", "AQA", "IPI"], {"A": "amethyst_shard", "Q": QC, "I": I, "P": P}),
 ("range_upgrade", 1, *card(EP, QC)),
 ("quantum_core", 1, ["DPD", "PCP", "DQD"], {"D": "diamond", "P": EP, "C": "+ram_blade", "Q": QC}),
 ("128M Core", 1, *bigger("diamond_block", EE, "+4M Core", QC)),
 ("link_gate", 1, ["OEO", "DPD", "OQO"], {"O": "obsidian", "E": EE, "D": "diamond", "P": P, "Q": QC}),
 ("link_key", 1, [], [EP, G, LC]),
 ("chunk_upgrade", 1, ["EOE", "OQO", "EOE"], {"E": EE, "O": "obsidian", "Q": QC}),
],
}
NAME = {"pipe": "Storage Pipe", "pattern_list_module": "Pattern List Module", "ram_blade": "RAM Blade", "8K Drive": "8K Drive (all sizes alike)"}
TIER = {"8K": "iron", "64K": "steel", "256K": "gold", "4M": "obsidian", "128M": "quantum"}
VANILLA = {"hopper", "lever", "clock", "comparator", "piston", "dispenser", "dropper"}
RAW = {IB: {I: 9}, RB: {R: 9}, "gold_block": {G: 9}, "diamond_block": {"diamond": 9}, "iron_nugget": {I: 1/9}, "hopper": {I: 5}, "clock": {G: 4, R: 1}, "comparator": {"quartz": 1, R: 3}, "piston": {I: 1, R: 1}, "dispenser": {R: 1, "string": 3}, "dropper": {R: 1}, EE: {EP: 1}}
def title(n): return NAME.get(n) or (n if n[0].isdigit() else n.replace("_", " ").title())
def parts(rows, key): return list(key) if not rows or rows == ETCH else [key[c] for r in rows for c in r if c != " "]
ALL = [r for g in T.values() for r in g]; BY = {r[0]: r for r in ALL}
def cost(n):
    """What one costs in plain materials."""
    if n[0] == "+" and n[1:] not in WILD:
        _, k, rows, key = BY[n[1:]]; out = Counter()
        for p in parts(rows, key):
            for a, b in cost(p).items(): out[a] += b/k
        return out
    return Counter(RAW.get(n, {n: 1}))
def check():
    made = set(WILD); seen = {}
    for g, rs in T.items():
        for n, k, rows, key in rs:
            for p in parts(rows, key): assert p[0] != "+" or p[1:] in made, f"{n} needs {p}, which comes later or has no recipe"
            made.add(n)
            if rows == ETCH: assert len(key) <= 3, n; sig = (ETCH, frozenset(key))
            elif rows:
                assert len(rows) <= 3 and len({len(r) for r in rows}) == 1 and set("".join(rows))-{" "} == set(key), n
                sig = tuple(tuple(key.get(c) for c in r) for r in rows)
            else: assert len(key) <= 9, n; sig = frozenset(Counter(key).items())
            assert sig not in seen, f"{n} and {seen.get(sig)} have the same recipe"; seen[sig] = n
    art = {p.stem for p in (ART/"icons/out").glob("*.png")}; need = {a for a in art if not a.endswith(("_drive", "_storage_core")) and a not in ("crafting_pattern", "processing_pattern", "stonecutting_pattern", "smithing_pattern", "anvil_pattern")}
    assert not need-made, f"no recipe: {need-made}"
MODELS = ART/"models/out/assets/barelystorage"; PIPES = ART.parents[1]/"BarelyPipes/common/src/main/resources/assets/barelypipes"; TEX = {}
def model(names, size, turn=225, tilt=30, root=MODELS, kind="block"):
    """Draws block models the way the inventory does, with a depth buffer."""
    n = 192; img = np.zeros((n, n, 4)); deep = np.full((n, n), -1e9); a, b = math.radians(turn), math.radians(tilt); Y, X = np.mgrid[0:n, 0:n]+.5
    def see(p): x, y, z = (v-8 for v in p); x, z = x*math.cos(a)+z*math.sin(a), -x*math.sin(a)+z*math.cos(a); return np.array([x, y*math.cos(b)-z*math.sin(b), y*math.sin(b)+z*math.cos(b)])
    quads = []
    for name in names:
        j = json.loads((root/f"models/{kind}/{name}.json").read_text())
        for e in j["elements"]:
            (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]; r = e.get("rotation")
            def turned(p):
                if not r: return p
                o, t, k = r["origin"], math.radians(r["angle"]), "xyz".index(r["axis"]); q = [p[i]-o[i] for i in range(3)]; u, v = (k+1) % 3, (k+2) % 3
                q[u], q[v] = q[u]*math.cos(t)-q[v]*math.sin(t), q[u]*math.sin(t)+q[v]*math.cos(t); return [q[i]+o[i] for i in range(3)]
            # top left, top right, bottom left of each face as seen from outside
            F = {"up": ((x0, y1, z0), (x1, y1, z0), (x0, y1, z1), 1), "down": ((x0, y0, z1), (x1, y0, z1), (x0, y0, z0), .5), "north": ((x1, y1, z0), (x0, y1, z0), (x1, y0, z0), .8), "south": ((x0, y1, z1), (x1, y1, z1), (x0, y0, z1), .8), "west": ((x0, y1, z0), (x0, y1, z1), (x0, y0, z0), .6), "east": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z1), .6)}
            for f, d in e["faces"].items():
                p0, p1, p2, s = F[f]; t = j["textures"][d["texture"][1:]].split("/")[-1]
                if t not in TEX: im = Image.open(root/f"textures/block/{t}.png").convert("RGBA"); TEX[t] = np.asarray(im.crop((0, 0, im.width, min(im.height, im.width))), float)
                quads.append(([see(turned(p)) for p in (p0, p1, p2)], d["uv"], TEX[t], 1 if e.get("light_emission") else s))
    pts = np.array([q for ps, *_ in quads for q in (*ps, ps[1]+ps[2]-ps[0])]); lo, hi = pts.min(0), pts.max(0); k = (n-8)/max(hi[0]-lo[0], hi[1]-lo[1]); mid = (lo+hi)/2
    for ps, uv, t, s in quads:
        q = [((p[0]-mid[0])*k+n/2, n/2-(p[1]-mid[1])*k, p[2]) for p in ps]; ux, uy = q[1][0]-q[0][0], q[1][1]-q[0][1]; vx, vy = q[2][0]-q[0][0], q[2][1]-q[0][1]; det = ux*vy-uy*vx
        if det <= 1e-6: continue
        dx, dy = X-q[0][0], Y-q[0][1]; u, v = (dx*vy-dy*vx)/det, (dy*ux-dx*uy)/det; z = q[0][2]+u*(q[1][2]-q[0][2])+v*(q[2][2]-q[0][2]); m = (u >= 0) & (u < 1) & (v >= 0) & (v < 1) & (z > deep)
        h, w = t.shape[:2]; c = t[np.clip(((uv[1]+(uv[3]-uv[1])*v)/16*h).astype(int), 0, h-1), np.clip(((uv[0]+(uv[2]-uv[0])*u)/16*w).astype(int), 0, w-1)]; m &= c[..., 3] > 40
        img[m] = np.concatenate([c[..., :3]*s, np.full((n, n, 1), 255)], 2)[m]; deep[m] = z[m]
    return Image.fromarray(img.astype("uint8")).resize((size, size), Image.LANCZOS)
BLOCKS = {"etcher": ["etcher_working"], "living_monolith": ["monolith_vein"], "server_rack": ["server_rack_on"], "assembler": ["assembler_on"], "crafting_core": ["crafting_core_on"], "drive_dock": ["drive_dock_on"], "interface_block": ["interface_block_on"], "link_gate": ["link_gate_on"], "wireless_antenna": ["wireless_antenna_on", "wireless_antenna_cluster_on"], "switch": ["part/switch_on"], **{n: ["part/"+n] for n in ("import_bus", "export_bus", "storage_bus", "interface", "stock_sensor", "placer", "breaker")}}
MC = {"barrel": "block:barrel_side:barrel_top", "crafting_table": "block:crafting_table_front:crafting_table_top", "dropper": "block:dropper_front:furnace_top", "dispenser": "block:dispenser_front:furnace_top", "piston": "block:piston_side:piston_top", "cactus": "block:cactus_side:cactus_top", "clock": "clock_00", **{b: "block:"+b for b in (RB, IB, "gold_block", "diamond_block", "obsidian", "glass")}}
def flat(t, size): return gui.tex("block/"+t).crop((0, 0, 16, 16)).resize((size, size), Image.NEAREST)
CACHE = {}
def icon(n, size):
    if (n, size) not in CACHE:
        o = n[1:] if n[0] == "+" else None
        if o == "pipe": im = model(["storage_pipe"], size, root=PIPES, kind="item")
        elif o and o[0].isdigit(): a, b = o.split(); im = gui.item(f"own:{TIER[a]}_{'drive' if b == 'Drive' else 'storage_core'}", size)
        elif o in BLOCKS: im = model(BLOCKS[o], size, 198 if o == "etcher" else 225)
        elif o: im = gui.item("own:"+o, size)
        elif n in (GP, "lever"): im = flat("glass" if n == GP else n, size)
        else: im = gui.item(MC.get(n, n), size)
        CACHE[n, size] = im
    return CACHE[n, size]
def draw(name, recipes):
    cols, w, h, s = 4, 460, 236, 48; f = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 21); im = Image.new("RGBA", (cols*w+20, 20+h*-(-len(recipes)//cols)), (30, 32, 36, 255)); d = ImageDraw.Draw(im)
    for i, (n, k, rows, key) in enumerate(recipes):
        x, y = 20+i % cols*w, 14+i//cols*h; d.text((x, y), title(n)+(f"  x{k}" if k > 1 else ""), font=f, fill="white")
        grid = [[None, a] for a in key] if rows == ETCH else [[key.get(c) for c in r] for r in rows] if rows else [list(key)[a:a+3] for a in range(0, len(key), 3)]
        if rows == ETCH and len(grid) == 1: grid = [[]]+grid
        elif rows and len(rows) == 1: grid = [[None]*3]+grid
        for a in range(3):
            for b in range(3):
                q, v = x+b*(s+6), y+36+a*(s+6)
                if rows == ETCH and b != 1: continue
                d.rectangle((q, v, q+s+3, v+s+3), fill=(14, 15, 20), outline=(66, 70, 82), width=2); it = grid[a][b] if a < len(grid) and b < len(grid[a]) else None
                if it: im.alpha_composite(icon(it, s-8), (q+6, v+6))
        q, v = x+3*(s+6)+14, y+36+s+30; d.line((q, v, q+34, v), fill=(92, 214, 146), width=5); d.polygon([(q+30, v-11), (q+46, v), (q+30, v+11)], fill=(92, 214, 146)); q += 62
        d.rectangle((q, v-46, q+91, v+45), fill=(14, 15, 20), outline=(92, 214, 146), width=2); im.alpha_composite(icon("+"+n, 80), (q+6, v-40))
        if rows == ETCH: im.alpha_composite(icon("+etcher", 44), (x+3*(s+6)+10, y+34))
        if not rows: d.text((x+3*(s+6)+12, v+52), "Any order", font=ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 18), fill=(170, 175, 186))
    im.convert("RGB").save(HERE/name)
if __name__ == "__main__":
    check()
    for g, rs in T.items(): draw(f"recipes_{g.lower()}.png", rs)
    print(len(ALL), "recipes, no clashes")
    for n in ("server_rack", "8K Drive", "64K Core", "256K Core", "4M Core", "128M Core", "terminal", "assembler", "interface", "crafting_core", "quantum_core", "wireless_antenna", "link_gate"): print(f"{title(n)}: "+", ".join(f"{b:g} {a}" for a, b in cost("+"+n).most_common() if b >= .5))
