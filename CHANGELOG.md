# Changelog

## 2026.12.2

- **Barely Storage Guide:** a book in the game with chapters on Mnemite, storage, pipes, the terminal, buses, crafting and upgrades, with pictures and every recipe. Craft it from a book and a Mnemite Crystal. Click an item on a recipe page to open it in BEI, JEI, REI or EMI. The numbers in it follow the config file.

## 2026.12.1

Barely Storage was rebuilt on Barely Core, with new models, new screens and a faster network. **Make a copy of your world first.** Everything you built and stored is converted in place when its chunk loads; `barelystorage/migration.log` in the world folder lists what changed.

- Barely Core is now required.
- New builds: Fabric on every version, and Minecraft 26.4, 1.21.1 and 1.20.1.
- **New look:** every block, pipe part, item and screen. The screens use Barely Core's themes, including a new Monolith theme.
- **Storage Pipe:** replaces the Rack Bus Cable. One pipe holds a bus, Interface, Stock Sensor or terminal on every side. On Minecraft 26.1.2 and newer, Barely Pipes 2026.12.3 and later carries the network and holds these parts instead; older versions of Barely Pipes do not work with this one.
- **One terminal:** craft Crafting, Pattern and Queue Modules and put them in. Old terminals keep their function. New: pins, an item card with a craft preview, pausing jobs and moving them up.
- **Server Rack:** ten drive bays. Drives and blades are visible in the rack. Each drive has a priority and a filter.
- **Drives** are named by size: 8K, 64K, 256K, 4M and 128M. A bigger storage core upgrades a drive with its contents.
- **Crafting Core:** twelve blades for networks that craft a lot, and a view of what is being crafted.
- **Drive Dock:** looks into one drive, fills it from the network or empties it.
- **Stock Sensor:** gives redstone when an item is below, or at least, an amount.
- **Interface:** holds patterns and keeps a stock of up to nine items. The Interface Block does the same for machines on all six sides.
- **Assembler:** now works for an Interface it touches, on any side. Assemblers from older worlds keep working by themselves; break one to get the patterns inside it back.
- **Etcher, Mnemite and Monoliths:** Mnemite grows on Monoliths in the world, and the Etcher turns it into chips for the network's machines. The wandering trader sells Mnemite too. Recipes changed.
- **Fuzzy Upgrade:** a filter that ignores damage, enchantments and names.
- **For pack makers:** an Infinity Drive that never runs out of one item, made with ModJS, KubeJS or a datapack, and a recipe type for the Etcher.
- Buses and Interfaces can wait for redstone. Filters can name what to leave out. Export Buses go in order, in turn or at random. Storage Buses can be one way.
- Hold sneak to see what a pattern makes.
- Large networks use far less server time, and terminals are sent only what changed.

## 2026.11.5

- Changed: the settings now use the mod loader's standard config files, `config/barelystorage-common.toml` (every number, with comments and ranges) and `config/barelystorage-client.toml` (the terminal's theme, height, sort, order and view). NeoForge also has the in-game config screen. Values reach the game when the file loads or is saved.
- Migrating: on the first start where a `.toml` does not exist, the values from `config/barelystorage.properties` and `config/barelystorage-client.properties` are copied into it and checked, then each old file is renamed to the same name with `.back` added (with a first line saying where and why it migrated, then the original content; an existing `.back` is never overwritten, the next name is `.back2`). A corrupt or only partly readable old file stays where it is, with no `.back`. Invalid values use the default and out-of-range values are moved into the new range; both are logged.

## 2026.11.4

- New: optional ModJS scripting. Server scripts get a global `BarelyStorage` with events (rack online and offline, craft queued, failed and halted, pattern encoded, items taken), read access to a network (power, hardware, drives, items), an item insert filter and settings. See docs/scripting.md.
- Removed the hint texts: tooltip lines on upgrade cards, blades and blank or empty patterns, the explanations in the filter and tag labels, the sync button and craftable item tooltips, and the explanation in the offline Import Node line.

## 2026.11.3

- Fixed: with BEI 2026.11.8 or newer, which also runs JEI plugins, the terminal's search sync could follow BEI's JEI bridge instead of BEI's own search box. BEI now wins over REI and JEI when several are installed.
- Checked in a real client since 2026.11.2: take, craft and encode clicks (NeoForge 26.2), the plus buttons of JEI (NeoForge 26.1.2, 26.2, 26.3), REI (26.1.2, 26.2, 26.3) and BEI (NeoForge 26.1.2, 26.2, Forge 26.2), BEI search sync (NeoForge 26.2, Forge 26.2) and the BEI storage source (NeoForge 26.2).

## 2026.11.2

- Fixed: the top face of the block under a Server Rack, a terminal or an Assembler was invisible (see-through). These blocks now use no full-cube occlusion, like the cable and the nodes.
- The Efficiency upgrade card now lowers rack upkeep (10 percent per card in the network, up to 50 percent).
- JEI plus button fixed for the Crafting and Pattern Terminals; REI and BEI plus buttons and search sync added.
- Smaller icons and buttons, Silkscreen font for titles and labels, per-GUI-scale crisp icon sprites.
- Jade plugin for the rack and nodes (NeoForge).
- BEI storage source: BEI's Master Blueprint counts the items of the open terminal list (the rows the client has on screen).

## 2026.11.1

- First build: Server Rack, drives, bus cable, nodes, terminals, Assembler, upgrades, CPU and RAM blades.
