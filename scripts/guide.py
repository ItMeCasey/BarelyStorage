"""The guide book: its chapters, pages and words. make_assets.py writes them to guide.json, the language file and the pictures.

A page is ("key", title, words, picture or None, settings...): each %s in the words is one of the settings named after the picture
(or "size:<tier>" for the size a drive is called by). Recipe pages are made from the mod's own recipe files, two to a page.
"""
import os

MOD = "barelystorage"
PAGES = [
    ("start", "Start", "guide_book", [
        ("network", "Barely Storage", "One network keeps all your items. Racks hold them, pipes connect the parts, and a terminal shows and crafts everything.", "network"),
        ("first", "Your first network",
         "1. Find a Monolith and take Mnemite Crystals from it.\n\n2. Build an Etcher and make Logic Chips.\n\n3. Build a Server Rack and connect energy to it.\n\n"
         "4. Craft an %s Drive and put it in the rack.\n\n5. Put a Storage Pipe against the rack and a Storage Terminal on a side of the pipe.\n\n"
         "The square in the terminal's title bar is green while the network has power.", None, "size:iron"),
    ]),
    ("mnemite", "Mnemite", "mnemite_crystal", [
        ("monolith", "Monoliths", "Black slabs that stand in the Overworld. One or two of their blocks are Living Monoliths, and Mnemite grows on those.", "monolith"),
        ("crystal", "Mnemite", "It grows in three stages. Only a full cluster drops crystals: 2 to 3, and more with Fortune. The Living Monolith stays and grows new ones.", "mnemite"),
        ("farm", "Your own Mnemite",
         "Take a Living Monolith home with a pickaxe, or craft one.\n\nMnemite grows on each of its six sides that touches air or water, so keep them free.\n\n"
         "A wandering trader can sell 2 crystals for 3 emeralds."  , None),
        ("etcher", "Etcher", "Makes the parts for the machines. It holds %s FE and takes energy from any cable. The ingredients can go in any of its three slots.", "etcher", "etcher.buffer"),
        ("chips", "Dust, wafers and chips",
         "A crystal makes 2 dust.\n\nDust and glass make a Blank Wafer.\n\nA wafer and a gold ingot make a Logic Chip.\n\nA wafer and lapis make a Memory Chip.\n\n"
         "A wafer, a diamond and an ender pearl make a Quantum Chip.\n\nHoppers and pipes can fill and empty the Etcher. The button on the left of its screen puts results into the blocks beside it.", None),
    ]),
    ("storage", "Storage", "server_rack", [
        ("rack", "Server Rack", "The heart of the network. It takes energy and has %s drive bays and %s blade slots. It connects on every side.", "rack", "rack.drive_bays", "rack.blade_slots"),
        ("power", "Energy",
         "A rack holds %s FE and takes up to %s FE per tick.\n\nIt uses %s FE per tick, and more for what is in it:\n\nEach drive: %s\nEach Basic Core or RAM Blade: %s\nEach Quantum Core: three times as much as a Basic Core\n\n"
         "Without energy the network is offline. Nothing is lost.", None, "power.buffer", "power.max_receive", "power.base_per_tick", "power.per_cartridge", "power.per_blade"),
        ("drives", "Drives",
         "A drive is a Drive Housing with a core. It has room for an amount of items and of different types:\n\n" + "\n".join(["%s: %s items, %s types"] * 5)
         + "\n\nThe items stay in the drive when you take it out.\n\nCraft a drive with a bigger core to make it bigger. It keeps its items, and you get the old core back.", None,
         *(name for t in ("iron", "steel", "gold", "obsidian", "quantum") for name in (f"size:{t}", f"tier.{t}.capacity", f"tier.{t}.types"))),
        ("settings", "Drive settings",
         "Right-click a drive in the rack to open its settings.\n\nPriority: items go to the highest first and are taken from the lowest first.\n\nFilter: up to nine items, as Only these or All but these. It limits what goes in, never what comes out.\n\n"
         "The settings are saved on the drive.", None),
        ("dock", "Drive Dock", "Shows what is in one drive. Its buttons fill the drive from the network or empty it into the network, %s items per tick.", "dock", "dock.items_per_tick"),
    ]),
    ("pipes", "Pipes", "rack_bus_cable", [
        ("pipe", "Storage Pipe", "Joins racks, Crafting Cores, Drive Docks and Interface Blocks into one network. It carries the network, not energy.", "pipes"),
        ("parts", "Parts", "Each of the six sides holds one part: a bus, an Interface, a Stock Sensor or a terminal. Click a side of the pipe with the part to put it there.", "parts"),
    ]),
    ("terminal", "Terminal", "storage_terminal", [
        ("terminal", "Storage Terminal", "Shows every item in the network. It is a part, so it goes on a side of a Storage Pipe.", "terminal"),
        ("clicks", "Taking and storing",
         "Click an item: take one\nShift-click: take a stack\nRight-click: open its card\nClick an item with a plus: craft it\n\nWith items in hand:\nClick the list: store all of them\nRight-click: store one\n\n"
         "The card shows the amount, the change per minute, and where the item is.\n\nThe pin button keeps up to eight items in the top row.", None),
        ("modules", "Modules",
         "Three modules go in the terminal, and each adds a tab.\n\nCrafting Module: a crafting grid that uses the items of the network first, then yours.\n\nPattern Module: saves patterns for automatic crafting.\n\n"
         "Queue Module: shows every crafting job, and can pause, resume, move up or cancel it.", None),
    ]),
    ("buses", "Buses", "import_node", [
        ("import", "Import Bus", "Takes items from the block it faces, %s every %s ticks. Without a filter it takes everything.", "import", "nodes.items_per_move", "nodes.interval_ticks"),
        ("export", "Export Bus", "Puts the items in its filter into the block it faces: in order, in turn or at random. Without a filter it does nothing.", "export"),
        ("storage", "Storage Bus", "Makes the inventory it faces part of the network. The items stay where they are. It has a priority, like a drive.", "storage_bus"),
        ("sensor", "Stock Sensor", "Gives a redstone signal while the network holds less than an amount of one item, or at least that amount.\n\nIt needs a network with power.", None),
        ("filters", "Filters and redstone",
         "A bus has 9 filter slots, and 9 more for each Filter Upgrade.\n\nThe check button switches between Only these and All but these.\n\n"
         "The redstone button makes a bus ignore redstone, work with a signal, or work without one.", None),
    ]),
    ("crafting", "Crafting", "crafting_core", [
        ("steps", "Automatic crafting",
         "1. Put a Basic Core in a blade slot of the rack.\n\n2. Put a Pattern Module in the terminal and save a pattern.\n\n3. Put the pattern in an Interface.\n\n"
         "4. For a crafting table recipe, put an Assembler against the Interface.\n\n5. Click the item in the terminal, choose an amount and press Start.", None),
        ("patterns", "Patterns",
         "A pattern tells the network how to make an item. Save it on a Blank Circuit Pattern in the terminal.\n\nCrafting Pattern: one crafting table recipe. It runs in an Assembler.\n\n"
         "Processing Pattern: up to 9 inputs and 6 outputs. It runs in the machine that the Interface faces.\n\nHold sneak to see what a pattern makes.", None),
        ("interface", "Interface", "Gives the machine it faces the ingredients of its patterns. It has 9 pattern slots. Results come back when the machine puts them into the Interface, or through an Import Bus.", "interface"),
        ("stock", "Stock",
         "An Interface can also keep up to nine items ready, up to 1,024 of each. Other blocks can take them from it.\n\nClick a stock slot with an item to set it. Right-click it with an empty hand to clear it.\n\n"
         "Items that are put into an Interface go into the network.", None),
        ("block", "Interface Block", "An Interface as a full block, for machines on all six sides. Each side is In and out, In, Out or Blocked.", "interface_block"),
        ("assembler", "Assembler", "Crafts the crafting patterns of an Interface that touches it. One run takes %s ticks. Several Assemblers share the work.", "assembler", "crafting.assembler_ticks_per_run"),
        ("blades", "Blades",
         "Blades let the network craft:\n\nBasic Core: %s thread, %s RAM\nRAM Blade: %s threads, %s RAM\nQuantum Core: %s threads, %s RAM\n\nThreads: how many steps run at the same time.\nRAM: how large a job can be.\n"
         "Depth: how many patterns can follow from each other. A RAM Blade allows %s, a Quantum Core any number.\n\nThere must be a Basic Core or a Quantum Core.", None,
         *(f"hardware.{b}.{n}" for b in ("basic_core", "ram_blade", "quantum_core") for n in ("threads", "ram")), "hardware.ram_blade.depth"),
        ("core", "Crafting Core", "Holds twelve more blades. Connect it to the network like a rack. The blades of all racks and Crafting Cores count together.", "crafting_core"),
        ("jobs", "Jobs",
         "Before a job starts, the terminal shows what is stored, what will be crafted and what is missing.\n\nJobs wait in a queue of up to %s, and run one after another. A paused job is skipped.\n\n"
         "A job that needs more items, threads or RAM says so in the queue, and goes on when they are there.", None, "crafting.job_limit"),
    ]),
    ("upgrades", "Upgrades", "upgrade_speed", [
        ("cards", "Upgrade cards",
         "They go in the four slots at the right of a screen, one in each.\n\nSpeed: each card adds the base speed once more.\n\nCapacity: 9 more pattern slots.\n\nEfficiency: racks use %s%% less, up to %s%%. An Etcher uses %s%% less.\n\n"
         "Filter: 9 more filter slots.\n\nFuzzy: the filter ignores damage, enchantments and names.", None, "power.efficiency_percent", "power.efficiency_max_percent", "etcher.efficiency_percent"),
        ("fits", "Where they fit",
         "Interface: Speed, Capacity, Efficiency\n\nAssembler and Etcher: Speed, Efficiency\n\nImport Bus and Export Bus: Speed, Efficiency, Filter, Fuzzy\n\nStorage Bus: Efficiency, Filter, Fuzzy\n\nStock Sensor: Fuzzy", None),
    ]),
]
RECIPES = [
    ("etcher", "Etcher", ["mnemite_dust", "blank_wafer", "logic_chip", "memory_chip", "quantum_chip"]),
    ("machines", "Machines", ["etcher", "living_monolith", "server_rack", "crafting_core", "drive_dock", "assembler", "interface_block"]),
    ("parts", "Pipe and parts", ["rack_bus_cable", "storage_terminal", "storage_bus", "stock_sensor", "import_node", "export_node", "interface_node"]),
    ("modules", "Modules and patterns", ["crafting_module", "pattern_module", "queue_module", "blank_pattern"]),
    ("cores", "Drive cores", ["drive_housing", *(f"storage_core_{t}" for t in ("iron", "steel", "gold", "obsidian", "quantum"))]),
    ("drives", "Drives", [f"cartridge_{t}" for t in ("iron", "steel", "gold", "obsidian", "quantum")]),
    ("blades", "Blades", ["basic_core", "ram_blade", "quantum_core"]),
    ("upgrades", "Upgrade cards", [f"upgrade_{u}" for u in ("speed", "capacity", "efficiency", "filter", "fuzzy")]),
    ("book", "Guide", ["guide_book"]),
]
# Recipes the book tells in words: the Interface Block back into an Interface, the bigger drives, and the pipe of Barely Pipes.
TOLD = ("interface_from_block", "barely_pipes_storage_pipe")


def cells(recipe):
    """The nine places of the grid. An Etcher's ingredients stand in the middle row, next to the arrow."""
    plain = lambda i: f"{MOD}:rack_bus_cable" if i == f"#{MOD}:storage_pipes" else i
    out = [""] * 9
    if "pattern" in recipe:
        for y, row in enumerate(recipe["pattern"]):
            for x, c in enumerate(row):
                out[y * 3 + x] = plain(recipe["key"][c]) if c != " " else ""
    else:
        given = [plain(i) for i in recipe["ingredients"]]
        start = 6 - len(given) if recipe["type"].endswith(":etching") else 0
        out[start:start + len(given)] = given
    return out


def book(recipes):
    """The chapters as the game reads them, from the recipes the mod really has."""
    chapters = [{"key": key, "icon": f"{MOD}:{icon}", "pages": [{"key": f"{key}.{p[0]}", **({"picture": p[3]} if p[3] else {}), **({"settings": list(p[4:])} if p[4:] else {})} for p in pages]}
                for key, _, icon, pages in PAGES]
    pages = []
    for group, _, names in RECIPES:
        for i in range(0, len(names), 2):
            shown = []
            for name in names[i:i + 2]:
                r = recipes[name]
                shown.append({"result": r["result"]["id"], "count": r["result"]["count"], "cells": cells(r), **({"energy": r["energy"], "time": r["time"]} if "energy" in r else {})})
            pages.append({"key": f"recipes.{group}", "recipes": shown})
    chapters.append({"key": "recipes", "icon": "minecraft:crafting_table", "pages": pages})
    shown = {n for _, _, names in RECIPES for n in names}
    left = [n for n, r in recipes.items() if n not in shown and n not in TOLD and not r["type"].endswith(":drive_upgrade")]
    assert not left, f"not in the guide book: {left}"
    return {"chapters": chapters}


def words():
    out = {f"item.{MOD}.guide_book": "Barely Storage Guide", f"gui.{MOD}.previous": "Previous page", f"gui.{MOD}.next": "Next page"}
    for key, name, _, pages in PAGES:
        out[f"book.{MOD}.chapter.{key}"] = name
        for p in pages:
            assert p[2].replace("%%", "").count("%s") == len(p[4:]), p[0]
            out[f"book.{MOD}.{key}.{p[0]}.title"] = p[1]
            out[f"book.{MOD}.{key}.{p[0]}"] = p[2]
    out[f"book.{MOD}.chapter.recipes"] = "Recipes"
    out.update({f"book.{MOD}.recipes.{key}.title": title for key, title, _ in RECIPES})
    return out


def pictures(root, target):
    """Square crops from the middle of the client tour's frames (mode "guide"). Kept as they are when there are no frames."""
    from PIL import Image
    frames = os.path.join(root, "neoforge-26.3", "run", "screenshots")
    os.makedirs(target, exist_ok=True)
    for name in [p[3] for *_, pages in PAGES for p in pages if p[3]]:
        source = os.path.join(frames, f"{MOD}_guide_{name}.png")
        if os.path.exists(source):
            image = Image.open(source).convert("RGB")
            left = (image.width - image.height) // 2 + (45 if name == "network" else 0)
            image.crop((left, 0, left + image.height, image.height)).resize((256, 256), Image.LANCZOS).save(os.path.join(target, name + ".png"), optimize=True)
        assert os.path.exists(os.path.join(target, name + ".png")) or os.environ.get("NO_PICTURES"), f"no picture {name}: run the tour in mode guide"
