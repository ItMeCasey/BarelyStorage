"""Writes the resource files of BarelyStorage: icons, models, blockstates, item definitions, language, recipes, loot tables, tags.

Usage: python scripts/make_assets.py      The pictures and models come from art/icons/out and art/models/out.
Shared files go to common/src/main/resources; the per-version data (item definitions, recipes, loot) goes to every version-<mc> folder.
"""
import json
import os
import shutil
import sys

import guide

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
MOD = "barelystorage"
COMMON = os.path.join(ROOT, "common", "src", "main", "resources")
ASSETS = os.path.join(COMMON, "assets", MOD)
VERSIONS = {"26.1.2": "old", "26.2": "old", "26.3": "new", "26.4": "new"}
# What Minecraft 1.x needs differently. Its models and item models go to version-1, which every 1.x build uses.
VERSIONS_1 = ["1.21.1", "1.20.1"]
# The folders of data files, which 1.20.1 still names in the plural.
FOLDERS = {"1.21.1": {"recipe": "recipe", "loot_table": "loot_table", "block": "block", "item": "item"},
           "1.20.1": {"recipe": "recipes", "loot_table": "loot_tables", "block": "blocks", "item": "items"}}
SHARED_1 = os.path.join(ROOT, "version-1", "src", "main", "resources", "assets", MOD)


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        if isinstance(data, str):
            f.write(data)
        else:
            json.dump(data, f, indent=2)
            f.write("\n")


BLOCKS = ["server_rack", "rack_bus_cable", "storage_bus", "interface_node", "import_node", "export_node", "storage_terminal", "crafting_terminal", "queue_terminal", "pattern_terminal", "assembler", "interface_block", "monolith", "living_monolith", "etcher", "crafting_core", "drive_dock", "stock_sensor"]
# A pipe part that never was a block of its own.
NEW_PARTS = {"stock_sensor"}
MODULES = ["crafting_module", "pattern_module", "queue_module"]
ITEMS = ["upgrade_speed", "upgrade_capacity", "upgrade_efficiency", "upgrade_filter", "upgrade_fuzzy", "cartridge_iron", "cartridge_steel", "cartridge_gold", "cartridge_obsidian", "cartridge_quantum",
         "infinity_drive", "basic_core", "ram_blade", "quantum_core", "blank_pattern", "crafting_pattern", "processing_pattern", *MODULES,
         "mnemite_crystal", "mnemite_dust", "blank_wafer", "logic_chip", "memory_chip", "quantum_chip", "drive_housing", *(f"storage_core_{t}" for t in ("iron", "steel", "gold", "obsidian", "quantum")), "guide_book"]
# Each pipe part: its item, model, the turn that shows its face in a slot, and its size there.
PARTS = {"storage_bus": ("storage_bus", [90, 0, 0], 1.1), "interface_node": ("interface", [90, 0, 0], 1.1), "import_node": ("import_bus", [90, 0, 0], 1.3),
         "export_node": ("export_bus", [90, 0, 0], 1.3), "stock_sensor": ("stock_sensor", [90, 0, 0], 1.3), "storage_terminal": ("terminal_items", [0, 180, 0], 1.08), "crafting_terminal": ("terminal_craft", [0, 180, 0], 1.08),
         "queue_terminal": ("terminal_queue", [0, 180, 0], 1.08), "pattern_terminal": ("terminal_pattern", [0, 180, 0], 1.08)}
PIPE_DISPLAY = {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]}, "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]}, "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]}, "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]}, "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]}, "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]}}


def model_ref(name):
    return f"{MOD}:block/{name}"


def blockstates():
    bs = os.path.join(ASSETS, "blockstates")
    # These draw themselves from their contents (LookBlockEntity); the file only has to be there for every state.
    write(os.path.join(bs, "server_rack.json"), {"variants": {"": {"model": model_ref("server_rack_off")}}})
    write(os.path.join(bs, "crafting_core.json"), {"variants": {"": {"model": model_ref("crafting_core_off")}}})
    write(os.path.join(bs, "drive_dock.json"), {"variants": {"": {"model": model_ref("drive_dock_off")}}})
    write(os.path.join(bs, "assembler.json"), {"variants": {"": {"model": model_ref("assembler_off")}}})
    write(os.path.join(bs, "interface_block.json"), {"variants": {"": {"model": model_ref("interface_block_off")}}})
    write(os.path.join(bs, "rack_bus_cable.json"), {"variants": {"": {"model": model_ref("storage_pipe")}}})
    write(os.path.join(bs, "monolith.json"), {"variants": {"": {"model": model_ref("monolith")}}})
    write(os.path.join(bs, "living_monolith.json"), {"variants": {"": {"model": model_ref("living_monolith")}}})
    around = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}}
    write(os.path.join(bs, "mnemite.json"), {"variants": {f"facing={side},stage={stage}": {"model": model_ref(f"mnemite_{stage + 1}"), **turn}
                                                           for stage in range(3) for side, turn in {**around, "up": {"x": 270}, "down": {"x": 90}}.items()}})
    write(os.path.join(bs, "etcher.json"), {"variants": {f"active={active},facing={side},online={online}": {
        "model": model_ref("etcher_working" if active == "true" else "etcher_on" if online == "true" else "etcher_off"), **turn}
        for active in ("false", "true") for online in ("false", "true") for side, turn in around.items()}})
    # Blocks of older versions, until their chunk turns them into a pipe with a part.
    turns = {"down": {}, "up": {"x": 180}, "north": {"x": 270}, "east": {"x": 270, "y": 90}, "south": {"x": 270, "y": 180}, "west": {"x": 270, "y": 270}}
    for block, (part, *_) in PARTS.items():
        if block in NEW_PARTS:
            continue
        sides = ("north", "east", "south", "west") if block.endswith("_terminal") else turns
        write(os.path.join(bs, block + ".json"), {"variants": {f"facing={side}": {"model": model_ref("part/" + part), **turns[side]} for side in sides}})


def machine_models():
    """The approved models of the machines, from art/models."""
    art = os.path.join(ROOT, "art", "models", "out", "assets", MOD, "models", "block")
    names = [f"{b}_{s}" for b in ("server_rack", "assembler", "interface_block", "crafting_core", "drive_dock") for s in ("on", "off")] + ["assembler/port"]
    names += ["monolith", "mnemite_1", "mnemite_2", "mnemite_3", "etcher_on", "etcher_off", "etcher_working"]
    names += [f"rack/drive_{t}" for t in ("iron", "steel", "gold", "obsidian", "quantum")] + [f"rack/light_{n}" for n in ("ok", "types", "full", "off")]
    names += [f"rack/blade_{b}_{s}" for b in ("basic", "ram", "quantum") for s in ("on", "off")]
    names += [f"rack/core_blade_{b}_{s}" for b in ("basic", "ram", "quantum") for s in ("on", "off")]
    names += ["rack/drive_infinity"]
    names += [f"rack/dock_{t}" for t in ("iron", "steel", "gold", "obsidian", "quantum")]
    for name in names:
        write(os.path.join(ASSETS, "models", "block", name + ".json"), json.load(open(os.path.join(art, name + ".json"), encoding="utf-8")))
    write(os.path.join(ASSETS, "models", "block", "living_monolith.json"), json.load(open(os.path.join(art, "monolith_vein.json"), encoding="utf-8")))
    # Turned a little so the wafer in the gap shows.
    write(os.path.join(ASSETS, "models", "item", "etcher.json"), {"parent": model_ref("etcher_working"), "display": {"gui": {"rotation": [30, 198, 0], "scale": [0.625] * 3}}})


def pipe_and_parts():
    mb = os.path.join(ASSETS, "models", "block")
    mi = os.path.join(ASSETS, "models", "item")
    pipe = "barelycore:block/pipe/storage_plug"
    write(os.path.join(mb, "storage_pipe.json"), {"textures": {"particle": pipe}})
    write(os.path.join(mi, "rack_bus_cable.json"), {"gui_light": "side", "textures": {"0": pipe, "particle": pipe}, "elements": [
        {"from": [2, 2, 2], "to": [14, 14, 14], "faces": {s: {"uv": [0, 0, 16, 16], "texture": "#0"} for s in ("north", "south", "east", "west", "up", "down")}}],
        "display": PIPE_DISPLAY})
    # The approved part models and their texture, and an item for each that shows its face.
    art = os.path.join(ROOT, "art", "models", "out", "assets", MOD)
    for name in sorted({"mount", *(p[0] for p in PARTS.values())}):
        write(os.path.join(mb, "part", name + ".json"), open(os.path.join(art, "models", "block", "part", name + ".json"), encoding="utf-8").read())
    shutil.copyfile(os.path.join(art, "textures", "block", "monolith.png"), os.path.join(ASSETS, "textures", "block", "monolith.png"))
    for item, (name, turn, scale) in PARTS.items():
        write(os.path.join(mi, item + ".json"), {"parent": f"{MOD}:block/part/{name}", "gui_light": "front", "display": {
            "gui": {"rotation": turn, "scale": [scale] * 3}, "fixed": {"rotation": [turn[0], turn[1] + (180 if turn[1] else 0), 0], "scale": [.6] * 3},
            "ground": {"rotation": turn, "translation": [0, 2, 0], "scale": [.4] * 3},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [.375] * 3},
            "firstperson_righthand": {"rotation": turn, "translation": [1, 3, 0], "scale": [.4] * 3}}})


def item_model(b):
    """The model an item that is a block or a pipe part is drawn with."""
    if b in ("server_rack", "assembler", "interface_block", "crafting_core", "drive_dock"):
        return f"{MOD}:block/{b}_on"
    if b in ("rack_bus_cable", "etcher") or b in PARTS:
        return f"{MOD}:item/{b}"
    return f"{MOD}:block/{b}"


def item_defs(version):
    base = os.path.join(ROOT, f"version-{version}", "src", "main", "resources", "assets", MOD, "items")
    for b in BLOCKS:
        write(os.path.join(base, b + ".json"), {"model": {"type": "minecraft:model", "model": item_model(b)}})
    for i in ITEMS:
        write(os.path.join(base, i + ".json"), {"model": {"type": "minecraft:model", "model": f"{MOD}:item/{i}"}})


def models_1():
    """Minecraft 1.x: items without a definition file, and glowing elements the way NeoForge and Forge write them."""
    shutil.rmtree(SHARED_1, ignore_errors=True)
    for b in BLOCKS:
        if not item_model(b).startswith(f"{MOD}:item/"):
            write(os.path.join(SHARED_1, "models", "item", b + ".json"), {"parent": item_model(b)})
    blocks = os.path.join(ASSETS, "models", "block")
    for folder, _, files in os.walk(blocks):
        for name in files:
            model = json.load(open(os.path.join(folder, name), encoding="utf-8"))
            glowing = [e for e in model.get("elements", []) if "light_emission" in e]
            for e in glowing:
                e.pop("light_emission")
                # NeoForge 1.21.1 refuses a model with "forge_data"; the builds that read that key rename this one.
                e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
            for e in model.get("elements", []):
                turn = e.get("rotation")
                assert not turn or turn.get("angle") in (-45, -22.5, 0, 22.5, 45) and turn.get("axis") in ("x", "y", "z"), f"{name}: 1.x cannot turn {turn}"
            if glowing:
                write(os.path.join(SHARED_1, "models", "block", os.path.relpath(folder, blocks), name), model)


def item_models():
    mi = os.path.join(ASSETS, "models", "item")
    for i in ITEMS:
        write(os.path.join(mi, i + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{i}"}})


def shaped(pattern, key, result, count=1, category="misc"):
    return {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern, "key": key,
            "result": {"id": f"{MOD}:{result}", "count": count}}


def shapeless(ingredients, result, count=1, category="misc"):
    return {"type": "minecraft:crafting_shapeless", "category": category, "ingredients": ingredients,
            "result": {"id": f"{MOD}:{result}", "count": count}}


def m(x):
    return x if ":" in x else f"minecraft:{x}"


def when_pipes(installed, recipe):
    """The recipe, only there with or without Barely Pipes, whose Storage Pipe takes the place of ours. Each loader reads its own key."""
    def loader(name):
        loaded = {"type": f"{name}:mod_loaded", "modid": "barelypipes"}
        return loaded if installed else {"type": f"{name}:not", "value": loaded}
    fabric = {"condition": "fabric:all_mods_loaded", "values": ["barelypipes"]}
    return {"neoforge:conditions": [loader("neoforge")], "forge:condition": loader("forge"),
            "fabric:load_conditions": [fabric if installed else {"condition": "fabric:not", "value": fabric}], **recipe}


TIERS = {"8K": "iron", "64K": "steel", "256K": "gold", "4M": "obsidian", "128M": "quantum"}
NAMES = {"terminal": "storage_terminal", "import_bus": "import_node", "export_bus": "export_node", "interface": "interface_node", "pipe": "rack_bus_cable"}
# Energy and ticks of what the Etcher makes.
ETCHING = {"mnemite_dust": (800, 40), "blank_wafer": (1600, 80), "logic_chip": (2000, 100), "memory_chip": (2000, 100), "quantum_chip": (8000, 200)}


def ours(name):
    """The id of one of our items from its name in the recipe table."""
    if name[0].isdigit():
        size, kind = name.split()
        return ("cartridge_" if kind == "Drive" else "storage_core_") + TIERS[size]
    return "upgrade_" + name[:-8] if name.endswith("_upgrade") else NAMES.get(name, name)


def recipes():
    """The approved table in art/recipes/make_recipes.py, as far as its items are in the mod."""
    sys.path.insert(0, os.path.join(ROOT, "art", "recipes"))
    import make_recipes
    known = {*BLOCKS, *ITEMS}
    out, later = {}, []

    def thing(name):
        if name == "+pipe":
            return f"#{MOD}:storage_pipes"
        return f"{MOD}:{ours(name[1:])}" if name[0] == "+" else m(name)

    for name, count, rows, key in make_recipes.ALL:
        item = ours(name)
        used = make_recipes.parts(rows, key)
        if item not in known or any(p[0] == "+" and p != "+pipe" and ours(p[1:]) not in known for p in used):
            later.append(name)
        elif rows == make_recipes.ETCH:
            energy, time = ETCHING[item]
            out[item] = {"type": f"{MOD}:etching", "ingredients": [thing(p) for p in key], "result": {"id": f"{MOD}:{item}", "count": count}, "energy": energy, "time": time}
        else:
            out[item] = shaped(rows, {c: thing(p) for c, p in key.items()}, item, count) if rows else shapeless([thing(p) for p in key], item, count)
    out["rack_bus_cable"] = when_pipes(False, out["rack_bus_cable"])
    out["barely_pipes_storage_pipe"] = when_pipes(True, {"type": "minecraft:crafting_shapeless", "category": "misc",
                                                         "ingredients": [f"{MOD}:rack_bus_cable"], "result": {"id": "barelypipes:storage_pipe", "count": 1}})
    out["interface_from_block"] = shapeless([f"{MOD}:interface_block"], "interface_node")
    out["guide_book"] = shapeless(["minecraft:book", f"{MOD}:mnemite_crystal"], "guide_book")
    tiers = list(TIERS.values())
    for i, tier in enumerate(tiers):
        out[f"cartridge_{tier}"] = shapeless([f"{MOD}:drive_housing", f"{MOD}:storage_core_{tier}"], f"cartridge_{tier}")
        for bigger in tiers[i + 1:]:
            # The bigger drive with what was in this one, and this one's core back.
            out[f"upgrade_{tier}_to_{bigger}"] = {**shapeless([f"{MOD}:cartridge_{tier}", f"{MOD}:storage_core_{bigger}"], f"cartridge_{bigger}"), "type": f"{MOD}:drive_upgrade"}
    print("recipes of items that are not in the mod yet: " + ", ".join(later))
    return out


def recipe_1(recipe, version):
    """A recipe the way 1.x reads it: every ingredient is an object. 1.20.1 also names results differently."""
    def one(name):
        return {"tag": name[1:]} if name[0] == "#" else {"item": name}
    out = dict(recipe)
    if "key" in out:
        out["key"] = {c: one(i) for c, i in out["key"].items()}
    if "ingredients" in out:
        out["ingredients"] = [one(i) for i in out["ingredients"]]
    if version == "1.20.1":
        out["result"] = {"item": out["result"]["id"], "count": out["result"]["count"]}
    return out


def data_1(version):
    """Recipes, loot and world generation for Minecraft 1.x. Old blocks were never there, so only blocks that can be placed have loot."""
    base = os.path.join(ROOT, f"version-{version}", "src", "main", "resources", "data", MOD)
    folder = FOLDERS[version]
    shutil.rmtree(base, ignore_errors=True)
    made = recipes()
    # Barely Pipes does not carry our network on 1.x, so our own pipe is always the one to craft.
    del made["barely_pipes_storage_pipe"]
    made["rack_bus_cable"] = {k: v for k, v in made["rack_bus_cable"].items() if "condition" not in k}
    for name, r in made.items():
        write(os.path.join(base, folder["recipe"], name + ".json"), recipe_1(r, version))
    placed = [b for b in BLOCKS if b not in PARTS]
    for b in placed:
        write(os.path.join(base, folder["loot_table"], "blocks", b + ".json"), loot(b, "old"))
    write(os.path.join(base, folder["loot_table"], "blocks", "mnemite.json"), {"type": "minecraft:block", "pools": [{
        "rolls": 1, "bonus_rolls": 0, "conditions": [{"condition": "minecraft:block_state_property", "block": f"{MOD}:mnemite", "properties": {"stage": "2"}}],
        "entries": [{"type": "minecraft:item", "name": f"{MOD}:mnemite_crystal", "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2, "max": 3}},
            {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
            {"function": "minecraft:explosion_decay"}]}]}], "random_sequence": f"{MOD}:blocks/mnemite"})
    write(os.path.join(base, "worldgen", "configured_feature", "monolith.json"), {"type": f"{MOD}:monolith", "config": {}})
    # NeoForge 1.20.1 is still called Forge.
    placed_monolith(base, ("forge",) if version == "1.20.1" else ("neoforge", "forge"))
    write(os.path.join(os.path.dirname(base), "minecraft", "tags", folder["block"], "mineable", "pickaxe.json"),
          {"replace": False, "values": [f"{MOD}:{b}" for b in [*placed, "mnemite"]]})
    if version == "1.20.1":
        # The others find these in common.
        write(os.path.join(base, "tags", folder["block"], "monolith_ground.json"), MONOLITH_GROUND)
        write(os.path.join(base, "tags", folder["item"], "storage_pipes.json"), STORAGE_PIPES)


def loot(block, style):
    if style == "old":
        pool = {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{block}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}
    else:
        pool = {"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
                "entries": [{"type": "minecraft:item", "name": f"{MOD}:{block}"}]}
    return {"type": "minecraft:block", "pools": [pool], "random_sequence": f"{MOD}:blocks/{block}"}


def data(version, style):
    base = os.path.join(ROOT, f"version-{version}", "src", "main", "resources", "data", MOD)
    shutil.rmtree(os.path.join(base, "recipe"), ignore_errors=True)
    for name, r in recipes().items():
        write(os.path.join(base, "recipe", name + ".json"), r)
    for b in BLOCKS:
        if b in NEW_PARTS:
            continue
        write(os.path.join(base, "loot_table", "blocks", b + ".json"), loot(b, style))
    world(base, style)


def world(base, style):
    """Monoliths in the world, the crystals of a full cluster, and the wandering trader's offer."""
    count, bonus, decay = {"count": {"type": "minecraft:uniform", "min": 2, "max": 3}}, {"enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {}
    changes = (("set_count", count), ("apply_bonus", bonus), ("explosion_decay", decay))
    crystal = {"type": "minecraft:item", "name": f"{MOD}:mnemite_crystal"}
    if style == "old":
        pool = {"rolls": 1, "bonus_rolls": 0, "conditions": [{"condition": "minecraft:block_state_property", "block": f"{MOD}:mnemite", "properties": {"stage": "2"}}],
                "entries": [{**crystal, "functions": [{"function": f"minecraft:{name}", **values} for name, values in changes]}]}
        write(os.path.join(base, "worldgen", "configured_feature", "monolith.json"), {"type": f"{MOD}:monolith", "config": {}})
    else:
        pool = {"rolls": 1, "condition": {"type": "minecraft:match_block", "blocks": f"{MOD}:mnemite", "state": {"stage": "2"}},
                "entries": [{**crystal, "modifier": [{"type": f"minecraft:{name}", **values} for name, values in changes]}]}
        write(os.path.join(base, "worldgen", "feature", "monolith.json"), {"type": f"{MOD}:monolith"})
    write(os.path.join(base, "loot_table", "blocks", "mnemite.json"), {"type": "minecraft:block", "pools": [pool], "random_sequence": f"{MOD}:blocks/mnemite"})
    placed_monolith(base)
    write(os.path.join(base, "villager_trade", "wandering_trader", "emerald_mnemite_crystal.json"),
          {"gives": {"id": f"{MOD}:mnemite_crystal", "count": 2}, "max_uses": 6, "reputation_discount": 0.05, "wants": {"id": "minecraft:emerald", "count": 3}})
    write(os.path.join(os.path.dirname(base), "minecraft", "tags", "villager_trade", "wandering_trader", "common.json"),
          {"values": [f"{MOD}:wandering_trader/emerald_mnemite_crystal"]})


def placed_monolith(base, loaders=("neoforge", "forge")):
    """Where Monoliths stand, for every version."""
    write(os.path.join(base, "worldgen", "placed_feature", "monolith.json"), {"feature": f"{MOD}:monolith", "placement": [
        {"type": "minecraft:rarity_filter", "chance": 40}, {"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}, {"type": "minecraft:biome"}]})
    for loader in loaders:
        write(os.path.join(base, loader, "biome_modifier", "monolith.json"), {"type": f"{loader}:add_features", "biomes": "#minecraft:is_overworld",
                                                                            "features": f"{MOD}:monolith", "step": "underground_ores"})


MONOLITH_GROUND = {"replace": False, "values": [
    "#minecraft:dirt", "#minecraft:sand", "#minecraft:terracotta", "#minecraft:base_stone_overworld", "minecraft:gravel", "minecraft:sandstone",
    "minecraft:red_sandstone", "minecraft:snow_block", "minecraft:grass_block", "minecraft:podzol", "minecraft:mycelium"]}
STORAGE_PIPES = {"replace": False, "values": [f"{MOD}:rack_bus_cable", {"id": "barelypipes:storage_pipe", "required": False}]}


def tags():
    write(os.path.join(COMMON, "data", "minecraft", "tags", "block", "mineable", "pickaxe.json"),
          {"replace": False, "values": [f"{MOD}:{b}" for b in [*BLOCKS, "mnemite"] if b not in NEW_PARTS]})
    write(os.path.join(COMMON, "data", MOD, "tags", "block", "monolith_ground.json"), MONOLITH_GROUND)
    write(os.path.join(COMMON, "data", MOD, "tags", "item", "storage_pipes.json"), STORAGE_PIPES)


LANG = {
    "itemGroup.barelystorage": "BarelyStorage",
    "block.barelystorage.server_rack": "Server Rack",
    "block.barelystorage.rack_bus_cable": "Storage Pipe",
    "block.barelystorage.storage_bus": "Storage Bus",
    "block.barelystorage.interface_node": "Interface",
    "block.barelystorage.interface_block": "Interface Block",
    "block.barelystorage.import_node": "Import Bus",
    "block.barelystorage.export_node": "Export Bus",
    "block.barelystorage.storage_terminal": "Storage Terminal",
    "block.barelystorage.pattern_terminal": "Pattern Terminal",
    "block.barelystorage.crafting_terminal": "Crafting Terminal",
    "block.barelystorage.queue_terminal": "Crafting Queue Terminal",
    "item.barelystorage.crafting_module": "Crafting Module",
    "item.barelystorage.pattern_module": "Pattern Module",
    "item.barelystorage.queue_module": "Queue Module",
    "block.barelystorage.assembler": "Assembler",
    "item.barelystorage.infinity_drive": "Infinity Drive",
    "block.barelystorage.drive_dock": "Drive Dock",
    "gui.barelystorage.items": "Items",
    "gui.barelystorage.dock_0": "Fill from the network",
    "gui.barelystorage.dock_1": "Stop",
    "gui.barelystorage.dock_2": "Empty into the network",
    "block.barelystorage.stock_sensor": "Stock Sensor",
    "gui.barelystorage.sensor_0": "Below",
    "gui.barelystorage.sensor_1": "At least",
    "block.barelystorage.crafting_core": "Crafting Core",
    "gui.barelystorage.depth": "Depth",
    "gui.barelystorage.any": "Any",
    "block.barelystorage.monolith": "Monolith",
    "block.barelystorage.living_monolith": "Living Monolith",
    "block.barelystorage.mnemite": "Mnemite",
    "block.barelystorage.etcher": "Etcher",
    "item.barelystorage.mnemite_crystal": "Mnemite Crystal",
    "item.barelystorage.mnemite_dust": "Mnemite Dust",
    "item.barelystorage.blank_wafer": "Blank Wafer",
    "item.barelystorage.logic_chip": "Logic Chip",
    "item.barelystorage.memory_chip": "Memory Chip",
    "item.barelystorage.quantum_chip": "Quantum Chip",
    "item.barelystorage.drive_housing": "Drive Housing",
    "item.barelystorage.core": "%s Core",
    "item.barelystorage.storage_core_iron": "8K Core",
    "item.barelystorage.storage_core_steel": "64K Core",
    "item.barelystorage.storage_core_gold": "256K Core",
    "item.barelystorage.storage_core_obsidian": "4M Core",
    "item.barelystorage.storage_core_quantum": "128M Core",
    "gui.barelystorage.gives": "Give results to neighbors",
    "gui.barelystorage.etching": "%s FE, %s s",
    "smwti.barelystorage.energy": "%s / %s FE",
    "item.barelystorage.upgrade_speed": "Speed Upgrade",
    "item.barelystorage.upgrade_capacity": "Capacity Upgrade",
    "item.barelystorage.upgrade_efficiency": "Efficiency Upgrade",
    "item.barelystorage.upgrade_filter": "Filter Upgrade",
    "item.barelystorage.upgrade_fuzzy": "Fuzzy Upgrade",
    "gui.barelystorage.priority": "Priority",
    "item.barelystorage.drive": "%s Drive",
    "item.barelystorage.cartridge_iron": "8K Drive",
    "item.barelystorage.cartridge_steel": "64K Drive",
    "item.barelystorage.cartridge_gold": "256K Drive",
    "item.barelystorage.cartridge_obsidian": "4M Drive",
    "item.barelystorage.cartridge_quantum": "128M Drive",
    "item.barelystorage.basic_core": "Basic Core",
    "item.barelystorage.ram_blade": "Multi-Threaded RAM Blade",
    "item.barelystorage.quantum_core": "Quantum Core",
    "item.barelystorage.blank_pattern": "Blank Circuit Pattern",
    "item.barelystorage.crafting_pattern": "Crafting Pattern",
    "item.barelystorage.processing_pattern": "Processing Pattern",
    "tooltip.barelystorage.cartridge_items": "%s / %s items",
    "tooltip.barelystorage.cartridge_types": "%s / %s item types",
    "tooltip.barelystorage.blade_stats": "+%s threads, +%s RAM",
    "tooltip.barelystorage.pattern_in": "In: %s x %s",
    "tooltip.barelystorage.pattern_out": "Out: %s x %s",
    "message.barelystorage.priority": "Storage Bus priority: %s",
    "message.barelystorage.node_online": "Import Bus: network online",
    "message.barelystorage.node_offline": "Import Bus: network offline",
    "message.barelystorage.craft_started": "Crafting %s x %s queued (%s steps)",
    "message.barelystorage.craft_failed": "Cannot craft: %s",
    "gui.barelystorage.tip_height": "Height: %s",
    "gui.barelystorage.tip_sort": "Sort by: %s",
    "gui.barelystorage.tip_order": "Order: %s",
    "gui.barelystorage.tip_view": "View: %s",
    "gui.barelystorage.tip_sync": "Sync search",
    "gui.barelystorage.size_0": "Small",
    "gui.barelystorage.size_1": "Medium",
    "gui.barelystorage.size_2": "Large",
    "gui.barelystorage.sort_full_0": "Quantity",
    "gui.barelystorage.sort_full_1": "Mod name",
    "gui.barelystorage.sort_full_2": "Item name",
    "gui.barelystorage.order_asc": "Ascending",
    "gui.barelystorage.order_desc": "Descending",
    "gui.barelystorage.view_both": "Crafting + Available",
    "gui.barelystorage.view_available": "Available only",
    "gui.barelystorage.view_craftable": "Craftable only",
    "gui.barelystorage.tab.storage": "Storage Terminal",
    "gui.barelystorage.tab.crafting": "Crafting Terminal",
    "gui.barelystorage.tab.pattern": "Pattern Terminal",
    "gui.barelystorage.tab.queue": "Queue Terminal",
    "gui.barelystorage.size_3": "Full",
    "gui.barelystorage.pins": "Pinned items",
    "gui.barelystorage.pin": "Pin",
    "gui.barelystorage.craft": "Craft",
    "gui.barelystorage.card.per_minute": "Per min",
    "gui.barelystorage.card.racks": "Racks",
    "gui.barelystorage.card.chests": "Chests",
    "gui.barelystorage.need.stored": "Stored",
    "gui.barelystorage.need.craft": "Craft",
    "gui.barelystorage.need.missing": "Missing",
    "gui.barelystorage.less": "Less",
    "gui.barelystorage.more": "More",
    "gui.barelystorage.amount": "Amount",
    "gui.barelystorage.steps": "Steps",
    "gui.barelystorage.start": "Start",
    "gui.barelystorage.threads": "Threads",
    "gui.barelystorage.pause": "Pause",
    "gui.barelystorage.resume": "Resume",
    "gui.barelystorage.sooner": "Move up",
    "gui.barelystorage.substitutes": "Substitutes",
    "gui.barelystorage.encode": "Save pattern",
    "gui.barelystorage.job.no_pattern": "No pattern makes it",
    "gui.barelystorage.job.missing": "Ingredients are missing",
    "gui.barelystorage.job.loop": "Its patterns need each other",
    "gui.barelystorage.job.no_core": "No core in a rack",
    "gui.barelystorage.job.threads": "Needs %s threads, has %s",
    "gui.barelystorage.job.depth": "Needs depth %s, has %s",
    "gui.barelystorage.job.ram": "Needs %s RAM, has %s",
    "gui.barelystorage.job.paused": "Paused",
    "gui.barelystorage.job.waiting": "Waiting",
    "gui.barelystorage.job.done": "Done",
    "gui.barelystorage.job.needs": "Missing %s %s",
    "gui.barelystorage.job.no_assembler": "No Assembler",
    "gui.barelystorage.job.no_interface": "No Interface",
    "gui.barelystorage.job.full": "Machine is full",
    "gui.barelystorage.filter": "Filter",
    "gui.barelystorage.filter_allow": "Only these",
    "gui.barelystorage.filter_deny": "All but these",
    "gui.barelystorage.patterns": "Patterns",
    "gui.barelystorage.crafting": "Crafting",
    "gui.barelystorage.ram": "RAM",
    "gui.barelystorage.kinds": "Types",
    "gui.barelystorage.types": "%s types",
    "gui.barelystorage.free": "%s free",
    "gui.barelystorage.per_second": "%s/s",
    "gui.barelystorage.nothing": "Nothing",
    "gui.barelystorage.order_0": "In order",
    "gui.barelystorage.order_1": "In turn",
    "gui.barelystorage.order_2": "At random",
    "gui.barelystorage.flow_0": "In and out",
    "gui.barelystorage.flow_1": "In only",
    "gui.barelystorage.flow_2": "Out only",
    "gui.barelystorage.jobs_0": "Any number of jobs",
    "gui.barelystorage.jobs_1": "One job at a time",
    "gui.barelystorage.stock": "Stock",
    "gui.barelystorage.waiting": "Waiting",
    "gui.barelystorage.offline": "Network offline",
    "gui.barelystorage.stored": "Stored: %s",
    "gui.barelystorage.clear": "Clear",
    "gui.barelystorage.mode_crafting": "Crafting",
    "gui.barelystorage.mode_processing": "Processing",
    "smwti.barelystorage.rack_upkeep": "Upkeep: %s FE/t",
    "smwti.barelystorage.rack_drives": "Drives: %s used of %s, %s drives",
    "smwti.barelystorage.rack_cpu": "CPU: %s threads, %s RAM, depth %s",
    "smwti.barelystorage.rack_offline": "Offline: no power",
    "smwti.barelystorage.rack_error": "Error: %s",
    "smwti.barelystorage.priority": "Priority: %s",
    "smwti.barelystorage.buffer": "Buffer: %s items",
    "smwti.barelystorage.assembler_busy": "Crafting (%s ticks left)",
    "smwti.barelystorage.assembler_idle": "Idle, %s patterns",
}


def icon(item):
    """The name of an item's icon in art/icons/out."""
    kind, _, name = item.partition("_")
    if item.startswith("storage_core_"):
        return item[13:] + "_storage_core"
    return name + "_drive" if kind == "cartridge" else name + "_upgrade" if kind == "upgrade" else item


def main():
    for item in ITEMS:
        shutil.copyfile(os.path.join(ROOT, "art", "icons", "out", icon(item) + ".png"), os.path.join(ASSETS, "textures", "item", item + ".png"))
    machine_models()
    blockstates()
    item_models()
    pipe_and_parts()
    write(os.path.join(ASSETS, "lang", "en_us.json"), {**LANG, **guide.words()})
    write(os.path.join(ASSETS, "guide.json"), guide.book(recipes()))
    guide.pictures(ROOT, os.path.join(ASSETS, "textures", "gui", "guide"))
    tags()
    for v, style in VERSIONS.items():
        item_defs(v)
        data(v, style)
    models_1()
    for v in VERSIONS_1:
        data_1(v)
    print(f"wrote {len(ITEMS)} icons, {len(LANG)} lang keys")


if __name__ == "__main__":
    main()
