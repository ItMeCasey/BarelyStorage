# Barely Storage rebuild plan

Draft, 2026-12-22. Nothing here is built. Waiting on the choices in the last section.

## 1. Look

Pictures: `art/concepts/all_themes.png` and one file per theme. They are real block models (5 to 22 boxes each), shown with the Storage Pipe that Barely Pipes ships. `art/concepts/concept_models.py` makes them.

| Theme | Idea | For | Against |
|---|---|---|---|
| A Monolith | Gunmetal like the pipes, soft corners, one line of green light under a floating lid | Pipes and machines read as one set | Dark; nearest to the Arc mods |
| B Porcelain | White shell folded around a graphite body, terminal is a monitor on a stand | Most modern, least like AE2 or any of our mods | Dark pipes stand out against it |
| C Vitrine | Thin frame and glass, drives glow inside | You see what the machine holds | Busiest; glass has a drawing cost in big rooms |
| D Studio | Walnut sides, brushed aluminum, amber display | Warm, fits a house | Furthest from the pipes |

**Chosen: A Monolith (Casey, 2026-12-22).** The other themes stay here for reference only.

Rules for whichever theme wins:
- 10 to 25 boxes per machine. Detail goes in the texture and one light, not in ribs and rivets.
- Each machine has its own outline: tower, console, glass chamber, finned core.
- Drives in a rack are drawn in their own tier color. Lights show online, full and no power.
- The connector plate of a pipe is about 12 pixels wide, so every machine needs a solid surface where a pipe meets it.
- All screens become Barely Core windows with its glyphs. The mod's own fonts and themes go.

### Drives, blades, buses and terminals (Casey, 2026-12-22: the way AE2 does them, in our style)

Picture: `art/concepts/round2_parts.png`, made by `concept_parts.py` (run it beside `concept_models.py`).

- **Drives** are flat icons in the inventory and slim units in the front of the rack, 10 per rack (8 now). Each has its tier color at one end and a status light: green has room, orange is out of types, red is full, dark is no power.
- A drive is a housing plus a storage core. A bigger core goes into the same drive and the contents stay.
- **Blades** are flat cards that show in their own row under the drives, lit when they are working.
- **Import, export and storage buses** are parts placed on the side of a pipe, sharing its block. Import is blue, export orange, storage green. They must not look like AE2's stepped plates (Casey, 2026-12-22): The first replacements (`round3_buses.png`) were turned down as too thick and chunky. Slim designs, no part of them over a pixel thick, are in `art/concepts/round4_slim_buses.png`, made by `concept_slim_buses.py`; **Wafer is chosen (Casey, 2026-12-22):** a thin plate flat on the machine, arrows toward the pipe for import, away from it for export, a lit outline for storage. The interface becomes a part as well.
- **Terminals** are flat panels on the side of a pipe. One terminal takes crafting, pattern and queue modules, which become tabs. It is a dark slab that floats off its mount with green light around its edge.

### The Monolith set

Picture: `art/concepts/monolith_set.png`, made by `concept_monolith.py`. Approved by Casey 2026-12-22, new pieces included. The second half, for the gaps below, is `monolith_set_2.png` (`concept_monolith_2.py`), waiting for approval.

- **Blocks:** Server Rack (10 drives, 4 blades), Assembler, and a Crafting Core. Each has an on and an off look.
- **Crafting Core is new:** a rack for 12 blades and no drives, for networks that craft a lot. The Server Rack keeps its 4 blade slots, so small networks do not need one.
- **Pipe parts:** import bus, export bus, storage bus, interface, stock sensor (red bars, gives redstone from a stock level), terminal. The pictures of the two sets still show a separate pattern bus (white grid); it was merged into the interface.
- **New items:** drive housing, five storage cores, three terminal modules, stonecutting, smithing and anvil patterns, wireless terminal.
- Symbols on cards and modules are Barely Core glyphs.
- **Item icons come from `art/icons`** (Casey, 2026-12-22): PixelLab drew 10 templates at 32x32, all flat front views except the Network Tool, which stays tilted (`templates/`), and `make_icons.py` adds the tier colors and the Barely Core glyphs and writes all 41 icons to `out/`. These replace the drawn icons in both set pictures. A new card, module, pattern or tier is one line in that script.

### Block models

`art/models/block_models.py` makes the game-ready models and one shared texture (`out/`); picture: `block_models.png`. These replace the concept shapes.

- Every side is designed, powered and unpowered looks are separate models, and the script fails if two faces share a plane.
- **The rack shows what is really in it.** Drives, their status lights and blades are small models of their own, placed on the spots in `rack_bays.json`. The same goes for the Crafting Core's 12 blades and the drive in the Drive Dock.
- **The Assembler is side-agnostic (Casey, 2026-12-22):** a glass cube with no top, bottom or front, with a thin flush frame, a light around each pane and the item floating in the middle. Each side that touches an Interface shows a lit port with a feed arm, one model (`assembler/port`) turned to any of the six sides. Without an Interface it looks powered down. Picture: `art/models/assembler_interface.png`.
- **Wireless Antenna and Link Gate (Casey, 2026-12-22):** antenna 5 with a bobbing cluster and link 1 with a shimmering core, from the Nano Banana concept art (`art/concepts/round6_nano_antenna.png`, `round6_nano_link.png`). Motion preview: `art/models/antenna_link_motion.gif`.
  - **Cluster:** its own model (`wireless_antenna_cluster_on`, `_off`), floating 0.7 pixels up and down around its drawn height. Powered down, it rests on the cradle.
  - **Drawn by Barely Core's block overlays (Casey, 2026-12-22), not a renderer of our own.** Core's `BlockOverlays.Item` already draws an upright 3D item and asks for its elements every frame. Three gaps to close in Core first: it only takes registered items, not a plain model; it always draws at full brightness, so the dark cubes would glow at night; and an offset is in the overlay's face space, so an overlay visible from every side cannot simply move straight up. Proposed: a `Model` element with a model id, a world offset and the block's light. Core also draws at most 128 overlay elements at once, nearest first, so a cluster past that limit is not drawn.
  - **Core shimmer:** an animated texture (`link_core.png`, 16 frames, vanilla `.mcmeta`), so it needs no renderer or overlay.
- **One Interface, two shapes (Casey, 2026-12-22).** AE2 splits this into an interface and a pattern provider; ours does both jobs on one screen:
  - **Pattern slots:** when a craft needs one of its patterns, it pushes the ingredients into the machine and takes the results back. This is what the Interface Node does today.
  - **Stock slots:** it keeps chosen amounts ready for machines, hoppers and pipes to take, and sends anything put into it to storage.
  - **Interface** is the thin part on a pipe, for one machine. **Interface Block** is a full block that serves a machine on every free side. Both have the same slots and settings. Old Interface Nodes become the part and keep their patterns.

### The Assembler needs an Interface (Casey, 2026-12-22)

Today the Assembler joins the network itself and holds its own crafting patterns. That goes:

- **The Interface holds every pattern:** crafting, stonecutting, smithing, anvil and processing. The Assembler has no pattern slots, no network connection and no pipe connection. Alone it does nothing.
- **It works for the Interface it touches,** the block or the part, on any side. The Interface hands over the ingredients of one job, and the results go back through that same Interface.
- **More Assemblers, more jobs at once.** An Interface Block has six sides and needs one for the network, so it can feed five. An Assembler that touches two Interfaces takes one job at a time from either.
- **Other machines work next to it.** Crafting, stonecutting, smithing and anvil patterns go to an Assembler; processing patterns go to the other machines the Interface touches.
- **Cards:** the Assembler keeps Speed and Efficiency. Capacity (more pattern rows) belongs on the Interface.
- **Nothing gets lost:** breaking an Assembler in the middle of a job drops what is inside. If the Interface is removed, the Assembler keeps its results until it touches one again.
- **Old worlds:** see Migration. An Assembler beside a cable gets an Interface on that cable, so it keeps crafting.
- The item being crafted floats in the middle, drawn with Core's overlay item.

## 2. Pipes

Two facts from the code shape this:

1. **The Storage Pipe does not extend a network today.** `StorageNetwork` walks only blocks that are `NetNode`, and the pipe bundle is not one. The pipe moves items between its ends at a gold item pipe's rate. Two racks joined by it are two networks. If our cable is turned off with Barely Pipes installed, the Storage Pipe has to become the cable first.
2. **`NetNode.connects` sees only the block state.** A bundle keeps its connections in its block entity, so the interface needs the level and position.

Plan:
- Move the pipe shape, textures and model code into Barely Core. Both mods draw from it, so they cannot drift apart. This is a Core release, then a Barely Pipes release.
- **No node on a straight pipe (Casey, 2026-12-22).** It runs through at one thickness. The node shows at a corner, a split, a dead end and on a lone pipe. It is in the shared shape, so Barely Pipes gets it too.
- Without Barely Pipes: Barely Storage has its own Storage Pipe with that look (pipe, junction, connector).
- With Barely Pipes: ours has no recipe and is not in the creative tab or recipe viewers. It stays registered, so existing worlds load and placed pipes keep working and join the Barely Pipes one.
- **Parts on every side of one pipe (Casey, 2026-12-22).** One pipe block takes one part per side, any mix, the same kind more than once: five parts and one side for the network. Picture: `art/models/five_parts_one_pipe.png`.
  - Every part has its own settings, cards, filter, patterns and screen. Clicking a part opens that part; breaking it leaves the pipe and the other parts.
  - Every part works at its own full speed; five on one pipe are not slower than five on five pipes.
  - `block_models.py` fails if any two parts would cut into each other on neighboring sides.
  - Test: a pipe with all five kinds, each moving items, saved and loaded, then broken with nothing lost.
- **A pipe side can hold a part:** a bus, an interface or a terminal. The part takes the place of the connector on that side. Barely Pipes bundles must accept these parts too, so the part support goes into Barely Core with the pipe model. Old node and terminal blocks convert to parts with their settings.

## 3. AE2 comparison

AE2 facts come from its guide (guide.appliedenergistics.org, 1.21.1 pages). Lines marked * are from memory.

### Already ahead

| | AE2 | Barely Storage |
|---|---|---|
| Channels | 8 per cable, 32 dense, 8 without a controller | None. Keep it that way |
| Types per drive | 63 items | 16 to 512 by tier |
| Setup | Meteorites, presses and certus first* | Racks and Forge Energy |
| Crafting limits | One job per CPU structure | One queue, limited by threads and RAM |

### Everything AE2 has, and our answer

"Set 1" and "set 2" say which picture shows it. Stage 0 is the rebuild itself. Now is what the mod has today.

**Storage**

| AE2 | Now | Ours | Art | Stage |
|---|---|---|---|---|
| Item cells, components, housing | Five drives | Five drives from a housing and a core; a bigger core keeps the contents | Set 1 | 0 |
| Fluid cells | None | Any drive holds items or fluids, chosen when it is empty | Set 1 | 1 |
| Portable cell | None | Portable Drive, opens its own small terminal | Set 2 | 2 |
| Creative cell | None | Creative Drive | Set 2 | 1 |
| Infinity cells (add-ons*) | None | Infinity Drive, see below | `art/icons` | 1 |
| Cell workbench: partition, fuzzy, inverter, overflow, equal share | Filter card on nodes | Drive settings in the rack screen, with the same upgrade cards | Set 2 | 1 |
| ME Drive | Rack, 8 drives | Rack, 10 drives with status lights | Set 1 | 0 |
| ME Chest and IO port | None | Drive Dock: one drive, fill or empty it, read it, charge handhelds | Set 2 | 2 |
| Matter condenser | None | Overflow Upgrade destroys the excess; no singularities | Set 2 | 1 |
| Priority | High, Normal, Low | Number, on drives and buses | none | 1 |

**Pipe parts**

| AE2 | Now | Ours | Art | Stage |
|---|---|---|---|---|
| Import, export, storage bus | Blocks | Wafer parts | Set 1 | 0 |
| Interface and pattern provider, part and block | Interface Node, patterns only | One Interface with pattern and stock slots, and the Interface Block | `art/models` | Patterns and the block 0, stock slots 1 |
| Blocking and locking modes | None | Settings on the Interface | none | 1 |
| Level and energy emitter | None | Stock Sensor, items, fluids or power | Set 1 | 1 |
| Formation and annihilation plane | None | Placer and Breaker | Set 2 | 2 |
| Toggle bus | None | Switch, opens or closes a pipe by redstone | Set 2 | 2 |
| Storage and conversion monitor* | None | Item Display: shows one amount, click to put in or take out | Set 2 | 2 |
| Cable anchor (blocks a side) | None | Off mode on a pipe side | none | 0 |

**Terminals**

| AE2 | Now | Ours | Art | Stage |
|---|---|---|---|---|
| Terminal, crafting, pattern encoding | Four blocks | One panel with modules | Set 1 | 0 |
| Pattern access terminal | None | Pattern List module | Set 2 | 2 |
| View cells | None | Saved searches as tabs, no item | none | 2 |
| Wireless terminals, access point, booster | None | Wireless Terminal takes the same modules; Wireless Antenna; Range Upgrade | Sets 1, 2 | 2 |

**Crafting**

| AE2 | Now | Ours | Art | Stage |
|---|---|---|---|---|
| Crafting CPU, storage, co-processors | Blades in a rack | Same, plus the Crafting Core block with 12 blades | Set 1 | 0 |
| Crafting monitor | Queue terminal | Queue module, live on the panel | Set 1 | 0 |
| Molecular assembler | Assembler, standalone with its own patterns | Assembler that works for the Interface it touches | `art/models` | 0 |
| Stonecutting and smithing patterns | None | Both | Set 1 | 1 |
| Anvil patterns (Casey, 2026-12-22) | None | Combine, enchant from books, repair and rename, paid with power | `art/screens` | 1 |
| Substitutes in patterns | None | A pattern slot can take any item of a tag, or a chosen list | none | 1 |
| Fluids in patterns | None | Processing patterns take and make fluids; the Interface moves both | none | 1 |
| Craft preview | Stops at the first missing item | Full tree: stored, to craft, missing | none | 1 |
| Several patterns for one item | First match only | Choose by stock, then priority | none | 1 |
| Crafting card | None | Crafting Upgrade: export bus and interface ask for what is missing | Set 2 | 1 |
| Keeping stock (AE2 needs parts or an add-on*) | None | Stock rules in the terminal: item, minimum, batch | none | 1 |

**Network and power**

| AE2 | Now | Ours | Art | Stage |
|---|---|---|---|---|
| Energy acceptor | Rack takes FE | Rack takes FE | none | done |
| Energy cells | 400k FE buffer per rack | Battery Blade, power shared by the network | Set 2 | 1 |
| Quantum bridge | None | Link Gate, paired with a Link Key, across dimensions | Set 2 | 2 |
| Spatial anchor (keeps chunks loaded) | None | Chunk Upgrade in a rack or Link Gate | Set 2 | 2 |
| Subnetworks | None | A storage bus on another network's interface shares its storage | none | 2 |
| Network tool, memory card, wrench | Barely Pipes tool only | Network Tool: copy settings, see power and devices, remove parts | Set 2 | 1 |
| Upgrade cards | 4 | 10: Speed, Capacity, Efficiency, Filter, Crafting, Fuzzy, Overflow, Balance, Range, Chunk | Sets 1, 2 | with their feature |
| Permissions (old AE2 security station*) | None | Owner, members, view only | none | 3 |
| Energy and chemicals in drives (AE2 needs add-ons*) | None | Energy, then chemicals where Mekanism exists | none | 3 |

### Beyond AE2 (Casey, 2026-12-22)

| Feature | What it does | Stage |
|---|---|---|
| Why is it stuck | A stalled craft in the queue names its reason: missing item, full machine, no Assembler on the Interface, no power, no free thread or RAM | 1 |
| Where is it | Pick an item and the racks, chests and machines holding it are outlined in the world, with Core's `BlockOverlays.OutlineGroup` (up to 128 blocks per group) | 2 |
| Restock | The Wireless Terminal keeps chosen hotbar stacks filled from storage while in range | 2 |
| Pinned and recent | Pinned items and the last ones used sit at the top of the terminal, per player | 2 |

### Infinity Drive (Casey, 2026-12-22)

- Goes in a drive slot and holds **one** item. It **always** reads 2,147,483,647 (the largest int): taking items out never lowers it, so it cannot run out.
- Putting that item in is accepted and changes nothing. Every other item is refused.
- **Never available by itself:** no recipe, no loot and not in the creative tab. A pack or another mod adds it through our Java API, ModJS or KubeJS, and says which item it holds and how players get it.
- Item data counts as part of the item, so an enchanted sword is not a plain one.
- The network adds it to what other drives hold, which passes the int limit, so totals, terminal sync and crafting math must use 64-bit counts before this ships.

### Drive names (Casey, 2026-12-22)

Drives and storage cores are named by what they hold: 8K, 64K, 256K, 4M and 128M (`8K Drive`, `8K Storage Core`). The name is built from the `tier.<id>.capacity` setting, so a pack that changes a size gets the right name. Item ids stay as they are, so worlds keep their drives.

### Not planned unless Casey says so

| AE2 | Why not |
|---|---|
| Channels, controllers | The part of AE2 players work around |
| P2P tunnels | Mostly a way around channels; Barely Pipes carries items, fluids, power and redstone |
| Colored cables | Useful to run two networks side by side; Off mode does the same by hand |
| Facades | Hides pipes in walls; would belong in Barely Pipes |
| Spatial storage | Moves whole rooms in and out of a cell; a mod of its own |
| Power generation | Barely Powered does this |
| Meteorites, presses, crystal growing | Slows the start |
| Matter cannon, color applicator, paint, charged tools | Not storage |

AE2 is a reference for what players expect. Its code, art, names and layouts are not copied.

## 4. Engine work this needs

- **Keys.** `ItemKey` is an item id and a text copy of its data. Fluids need a kind on it. Old drives must still load, with a test on real saves.
- **One live network.** `StorageNetwork.find` builds a new object and storage pool on each call, and a Storage Bus reads every slot for each count. It becomes one object per network with a running index. Measure before and after with a large test network.
- **Terminal sync.** Rows travel as menu data and typed letters as button numbers. Replace with Core packets that send changes only. Counts are sent as 32 bits now and need 64.
- **Barely Core.** The mod does not use Core yet. Registration, tab, menus, screens, packets, config, storage access and events move to it.

### Design still to do (Casey, 2026-12-22)

- **Rules for every window (Casey, 2026-12-22),** the craft preview included:
  - Close button in the top right corner, Core's color mode button directly left of it. The settings button, where there is one, is at the left end of the title bar.
  - The player drags the window by its title bar, and a double click there puts it back. Slots and side windows move with it, and the place is remembered per screen.
  - Core's 26.x screens (`CoreContainerScreen`, `CoreScreen`) do all of this, so ours extend them, keep the top 16 pixels free of slots and add nothing of their own. The craft preview is a window over another one: check that Core's popup can do the same, or add it to Core.
- **Rules for every upgrade window (Casey, 2026-12-22)** (`art/screens/upgrade_slots.png`):
  - Its top lines up with the top of the window it belongs to. Core's `UpgradeStripLayout.Y` is 6 today and becomes 0.
  - It stands 2 px from the window, the same gap as the buttons on the left (`Dock.GAP`). Core's strip is 1 px away today.
  - Hovering over a slot lists the cards that fit in it, by name. With a card in the slot, that card's name comes first. Core's `UpgradeStrip` gets this from the list of cards the slot accepts, so the tooltip and the slot cannot disagree.
- **Which cards fit where** (approved by Casey, 2026-12-22; no Redstone Upgrade, since these machines have a redstone button):
  - Interface: Speed, Capacity, Efficiency, Crafting
  - Import Bus: Speed, Filter, Fuzzy, Efficiency
  - Export Bus: Speed, Filter, Fuzzy, Crafting, Efficiency
  - Storage Bus: Filter, Fuzzy, Overflow, Efficiency
  - Stock Sensor: Fuzzy
  - Assembler: Speed, Efficiency
  - Drive in a rack: Fuzzy, Overflow, Balance
  - Today every slot takes every card. When a world converts, a card that no longer fits goes into the network's storage, or drops at the block when there is no room.
- **Terminal: layout A, Stack. Approved (Casey, 2026-12-22).** One column: tabs and search, a pinned row, the items, the open tab's workspace, the player's inventory. Pictures: `art/screens/terminal_sizes.png` and `terminal_tabs.png`, made by `terminal.py`. The layouts it was picked from are in `terminal_layouts.png`.
  - **The row button stays.** Small, Medium and Large show 5, 7 and 9 rows of items as today, and the choice is remembered. New: Full shows as many rows as the window fits.
  - The Items tab has no workspace, so it shows three more rows at the same height.
  - Design for a normal window (853 x 480 GUI pixels is 1440p at GUI scale 3), not for the smallest one. A size that does not fit the player's window shows as many rows as do fit.
  - The picked item's amount, change per minute, places and buttons sit in a Core side panel on the right. The pin button switches the row between pinned and recent items.
  - Glyphs are 8 px inside a 12 px button, so there is a clear pixel of space inside the border on every side.
  - Pattern types are picked with block pictures: crafting table, stonecutter, smithing table, anvil, and a furnace for processing. The write button is Core's save glyph, between the blank and the finished pattern (Casey, 2026-12-22). The tab sits on the inventory's columns: ingredients 1 to 3, arrow 4, results 5 and 6 (six results, three today), buttons 7 and 8, patterns 9. A slot that takes substitutes has the tag at its top right. Every part is named in `terminal_pattern_buttons.png`.
  - The title follows the open tab: Storage, Crafting, Pattern or Queue Terminal.
  - The player's inventory and hotbar are centered in the window, and the item list lines up with them. The scroll bar sits in the right margin.
  - Every screen draws with Core's current theme: light, medium, dark, the vanilla style and any theme pack. Core's own mode button replaces ours, and the choice is shared by all Barely mods. No fixed panel, slot or text colors. Status green, orange and red must be readable on every one of them.
  - **Monolith theme included (Casey, 2026-12-22):** `common/src/main/resources/assets/barelycore/themes/monolith.json`. Core finds it by itself and lists it for every Barely mod. Nobody is switched to it.
  - Status words use darker green, orange and red on light panels: 147A42, A85408, B02020. Item counts are always white with a shadow, as in the game.
- **Interface** (`art/screens/interface.png`, by `machines.py`). Approved (Casey, 2026-12-22). One screen for patterns, stock and items waiting to go in or out. Pattern rows grow with Capacity cards, 9 to 36. A stock slot shows how full it is, and the picked one gets a target amount. Left buttons: one job at a time, show in the Pattern List. Cards and the redstone button sit in Core's upgrade strip.
  - **The Interface Block's sides are set in Core's side settings window (Casey, 2026-12-22),** `SideConfig`, opened by the settings button at the top left. Each side shows the block against it. **Only the six sides, nothing else (Casey, 2026-12-22):** no tabs, no All Off, Copy or Reset, no auto switches. One setting per side covers items and fluids. Core's `SideConfig` always draws those extras today, so it first gets a sides-only form.
  - Import and export (the default): hands ingredients over and takes results back. Export: only hands over. Import: only takes. Blocked: the Interface ignores that side.
  - The block has no front of its own, so Front is the side the player is looking at when the screen opens. Settings are saved by real direction.
  - The Interface on a pipe has one side and no such window.
- **Patterns show what they make while sneak is held (Casey, 2026-12-22),** as in AE2. Picture: `art/screens/pattern_sneak.png`.
  - Everywhere a pattern is drawn as an item: Interface, terminal, inventory, chests, hotbar and recipe viewers.
  - The result takes the pattern's place, with no mark for the pattern type (Casey, 2026-12-22). Several results: the first one. Blank patterns do not change.
  - It follows the player's own sneak key, also while a screen is open.
  - Only the drawing changes. Clicks, tooltips and stacking still see the pattern.
- **Server Rack** (`art/screens/rack.png`). Approved (Casey, 2026-12-22). Ten drives with name and fill, four blades with threads and RAM, power and its use per tick. Picking a drive opens a side panel: types, priority, filter and its cards.
- **Buses and Stock Sensor** (`art/screens/buses.png`, by `parts.py`). Approved (Casey, 2026-12-22). A bus shows what it touches and how fast it works, then its filter: 9 slots, 9 more per Filter card. The button that switches between only these and all but these sits beside the word Filter (Casey, 2026-12-22). Left buttons: Export Bus: in order, in turn or at random; Storage Bus: in and out, in only or out only, and it has a priority. The Stock Sensor watches one item, below or above an amount, and shows the redstone it gives.
- **Assembler, Crafting Core, Drive Dock** (`art/screens/blocks.png`). Approved (Casey, 2026-12-22).
  - Assembler: the recipe it is making, look only, with its progress and the Interface it works for. Without an Interface it says so, and finished items can still be taken out.
  - Crafting Core: 12 blades, deepest chain it can plan, power per tick, threads and RAM in use, and what is being crafted.
  - Drive Dock: one drive with buttons to fill it from the network, stop, or empty it into the network; what is on it; two charging slots.
- **Later screens,** with their stage 2 blocks: Link Gate, Wireless Antenna, Placer, Breaker, Item Display, Portable Drive, Pattern List.
- **Mnemite, the Etcher and chips (Casey, 2026-12-22: something to find in the world, or to sift in a skyblock, and a machine that makes chips).** Pictures: `art/models/monolith_etcher.png`, `art/screens/etcher.png`. Approved (Casey, 2026-12-22). Own names and rules, nothing taken from AE2.
  - **Monoliths** are dark slabs with green lines, half buried in the world. **Mnemite** grows on the lit blocks (Living Monolith) in three stages and grows back after it is picked. Only a full cluster gives crystals.
  - **Living Monolith** can be made: four obsidian and a crystal. That is the farm.
  - **Etcher model: Split Monolith (Casey, 2026-12-22),** a small Monolith cut in two with the wafer floating in the gap and a beam from each half. Its item icon is turned 198 degrees, not 225, so the wafer shows. The first model was turned down for looking like AE2's Inscriber; the options are in `art/concepts/round7_etcher.png`.
  - **Etcher:** one powered block, up to three ingredients, no presses and no half finished parts. It makes dust, wafers and chips. An Interface can feed it and take the results, so the network makes its own chips. Cards: Speed, Efficiency. Its recipes are a datapack recipe type of its own, shown in BEI, JEI, REI and EMI, open to ModJS and KubeJS.
  - **Chips:** Logic (terminal, modules, buses, Interface, Assembler, cards), Memory (storage cores, RAM Blade, Crafting Core), Quantum (128M, Quantum Core, wireless, Link Gate).
  - **Skyblock:** Mnemite Dust and crystals by sifting in Prima Materia and from a Skyblock Resources generator. Both are datapack files that load only when that mod is there.
  - **Old worlds:** Monoliths only appear in new chunks, so the wandering trader sells crystals. Nothing a player already owns needs chips to keep working.
- **Recipes** (`art/recipes/recipes_*.png`, by `make_recipes.py`). Approved (Casey, 2026-12-22). 55 recipes in five steps: Mnemite, early, autocrafting, middle, late. Each core takes three of the one below it and a chip, so a 128M Core holds 81 8K Cores. The script stops if two recipes clash, if one needs something that comes later, or if an item has none. In the game they are datapack JSON.
  - Items that exist today keep today's recipe where they can. Changed: a drive is now a housing plus a core, the terminals are one terminal plus modules, the Import Bus takes lapis and the Export Bus copper (blue and orange, like the buses), and the Assembler takes glass.
  - Every size of drive is a housing plus its core. A drive plus a bigger core gives the bigger drive with everything still in it, and the old core back.
  - The Interface and the Interface Block craft into each other, one for one.
  - **Storage Pipe (Casey, 2026-12-22):** same name, recipe and node icon as in Barely Pipes: six iron and three emeralds make 6. It replaces the Rack Bus Cable and its redstone recipe. In other recipes it is a tag: ours, or the Barely Pipes one.
  - The terminal and the Item Display have flat, face-on item icons (Casey, 2026-12-22), drawn in `make_icons.py`. On a pipe they keep their 3D models.
  - No recipe: Infinity Drive, Creative Drive, and written patterns, which the Pattern tab makes from blank ones.
- **Sounds.** The mod has none today: drive in and out, a soft rack hum, craft finished, link on and off. Casey picks them from a listening page. They go in with the new models.

### Anvil patterns (Casey, 2026-12-22)

- **What a pattern holds:** the item, the second item (a book, a material or another item), and a new name. The second item or the name may be empty, not both.
- **The Assembler does it,** like crafting patterns, and only through an Interface.
- **The result comes from the game's own anvil code each time,** never from the pattern, so changes other mods make to anvils apply. If the result is no longer what the pattern shows, the job stops, keeps its items and the queue says so.
- **Cost is power, not XP:** every level the anvil would charge costs a set amount of power, a config setting. The pattern tab shows the total. No fluid XP, and no player's levels are used.
- **Any damage:** the substitutes button becomes this for an anvil pattern. The item then matches at any damage, so one repair pattern serves every worn tool. Enchantments and names must still match.
- **Repairs have no fixed result,** so with any damage on, a finished item counts by its item type and not by its exact data.
- **Refused as in the game:** what a normal anvil calls Too Expensive is refused, and the queue says Too Expensive.
- **No worn anvil:** the Assembler does not break or use up an anvil.
- **Icon:** Core has no anvil glyph. Add one to Core's atlas, then use it on the pattern.
- **Scripts:** ModJS can change the power per level and refuse a job.

### Migration: players lose nothing (Casey, 2026-12-22)

A world from any released version (2026.11.1 to 2026.11.5) opens in the rebuild with every item, pattern, card and setting, and with its network still working. Nobody has to rebuild a base or run a command.

**Rules**

1. **No id disappears.** Every released block, item and block entity id stays registered. Where the job is the same, the new thing takes over the old id. Retired ids are hidden from the creative tab and recipe viewers.
2. **Convert in place, when the chunk loads,** and only when the neighbors it needs are loaded too. A half-loaded network waits.
3. **Read, write, check, then remove.** The new block is written and compared with the old data before the old data goes. If they do not match, the old block stays as it is, keeps working and is written to the log.
4. **Nothing is deleted.** A card that no longer fits waits in the part until the network has power and then goes into its storage. Only when that is full does it drop at the block.
5. **Versioned saves.** Each saved block and network carries a format number, so later changes use the same path.
6. **A report** in `barelystorage/migration.log` in the world folder: what was converted, where, and anything left alone.

**What becomes what**

| Released | Becomes | Carried over |
|---|---|---|
| Server Rack (8 drives, 4 blades) | Same id, 10 drives | Drives, blades, stored power, craft queue, log |
| Drives (`cartridge_*`) | Same ids, named by size | Contents, unchanged |
| Rack Bus Cable | Same id, now the Storage Pipe | Position; it saves nothing today and joins its neighbors again |
| Storage Bus, Import and Export Node | A Storage Pipe with that bus on the side the block faced | Cards, filter, priority |
| Interface Node | A Storage Pipe with an Interface on that side | Patterns, waiting ingredients, cards |
| Storage, Crafting, Pattern and Queue Terminal | A Storage Pipe with a terminal on the screen side; the last three bring their module | Position; they save nothing today |
| Assembler beside a cable | Same id; the pipe gets an Interface on the side touching it | Patterns and Capacity cards go to that Interface; Speed and Efficiency cards and the running job stay |
| Assembler joined only through a rack, or one that joins two halves of a network | Same id, keeps its old way of working until it touches an Interface (an old node or terminal beside it becomes a pipe, so it counts as a cable) | Everything |
| Cards, blades, patterns | Same ids | Everything |

**Easy to miss**

- **Old blocks as items,** in chests, in backpacks and stored inside drives, where they are saved as text ids. They stay valid, place the new version and craft into it one to one.
- **Crafts running during the update.** The queue is saved in the rack and must load. Ingredients already taken come back as results or are returned, never lost.
- **Items inside drives are saved as text,** so Minecraft's own world upgrade does not fix them when a player moves to a newer Minecraft version. The new format has to run them through it. An item whose mod is missing stays in the drive as it was and cannot be taken out until the mod is back.
- **Counts** go from 32 to 64 bits on the network. Drives already save 64.
- **Settings:** the server config moves to Core's config with every changed value, and so do each player's sort, order, view and height.
- **Barely Pipes added or removed later:** our own pipes stay registered and join its network either way.
- **Scripts:** ModJS event and method names stay. Renamed ones keep working.
- **Going back** to an older version of the mod is not supported. The changelog says so and asks for a world backup first.

**Proof before release:** test worlds made with the released versions on every supported Minecraft version and loader, holding full drives, enchanted and named items, every block facing every way, networks across chunk borders and a craft in progress. A headless test counts every item before and after, opens the world a second time, and runs with and without Barely Pipes. The test fails if one item is missing or doubled.

The worlds are in `scripts/testworlds/worlds`, made by `make_worlds.py` there: one per Minecraft version and loader with 2026.11.5, and one with 2026.11.1 for its old config file. Blocks and items were saved the same way in all five releases. Each zip holds the world, the config files with changed settings, and `migration_manifest.json` with every block, its saved data and the total of every item, a drive's contents included. Each world was reopened with the same released jar and matched its manifest.

What making them showed, which the conversion has to handle:

- Two equal cards in separate slots come back as one stack after a reload in the old mod, so real worlds hold card slots with 2 to 4 cards in them. All of them count, and none may be lost.
- An Assembler at work has already used its ingredients: only the pattern and the number of runs are saved. Results that did not fit in the network wait in `pending`. The conversion finishes the runs and stores both.
- The jobs of a network are saved in its leading rack only.

## 5. Order

1. Theme choice, then every block and item in it, rendered for approval.
2. Screens and the recipe table designed and approved.
3. Barely Core integration, no change in play.
4. Pipe model into Core; Storage Pipe carries the network; parts on pipe sides; world conversion.
5. New engine: keys, live network, sync.
6. New models, screens, recipes and sounds.
7. Stage 1 features, then play test. Stage 2, then stage 3.
8. Migration test on worlds from every released version before the release. The old worlds are made first, before any code changes.

Build NeoForge 26.3 to completion first, then carry it to the other builds.

Builds (Casey, 2026-12-22): Forge, NeoForge and Fabric on every version below, 18 in all, in this order after NeoForge 26.3:

1. Forge and Fabric 26.3, then all three loaders on 26.2 and 26.1.2 (the Forge and NeoForge ones have released worlds to convert).
2. 26.4.
3. 1.21.1, then 1.20.1. Item data and world drawing differ there, and Barely Core's `BlockOverlays.Model` is 26.x only, so the antenna's cluster and the link's core need another way to animate.

Fabric, 26.4, 1.21.1 and 1.20.1 never had a release, so they need no world conversion. Barely Pipes has no Fabric build, so Storage uses its own pipe there. Shared code in `common/` stays free of 26.x-only classes, and the `version-*` folders stay free of loader classes so Fabric can share them.

## 6. Choices for Casey

1. The second half of the set, `monolith_set_2.png`: approve it or say what to change.
2. Anything to bring in from "Not planned unless Casey says so".
