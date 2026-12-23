# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-23
Summary: Server-room storage network (racks, drives, Storage Pipes with buses and terminals, Interfaces, Assemblers, Crafting Core, Etcher) on Barely Core for Forge, NeoForge and Fabric 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3 and 26.4.
Spend: none

## Foundation
- [x] Layout: shared common/ plus one copy of the 26.x code in version-26, a small folder per version, and one layer per loader (w:3)
- [x] Gradle builds compile on Forge and NeoForge for 26.1.2, 26.2 and 26.3 (w:4)
- [x] 49 unit tests for storage, priority routing, graph, planner (including tag substitutes), scheduler, persistence and power (w:4)
- [x] Headless server self test, 39 checks, SELFTEST DONE failures=0, with and without the ModJS jar (w:4)
- [x] Combined jar per Minecraft version with a dev-tools-out-of-release check (CI dry run and release built three jars, none with dev files) (w:3)
- [x] GitHub repository ItMeCasey/BarelyStorage with CI, tags v2026.11.1 and v2026.11.2 and pre-releases (w:1)

## Core
- [x] Server Rack with FE port, drive bays, blade slots, upkeep and offline state (w:5)
- [x] Storage cartridges in five tiers keeping contents in the item (w:4)
- [x] Rack Bus Cable (straight tube) linking racks, nodes, terminals and assemblers; nodes draw an arm toward the cable (w:3)
- [x] Storage Bus with High/Normal/Low priority, filter and upgrades (headless check) (w:4)
- [x] Storage Terminal: scrolling, search, sort, view, three heights, theme, glyph buttons, craft request window (seen on NeoForge 26.2) (w:5)

## Machines and crafting
- [x] Interface Node (patterns for its machine, buffer, upgrades) and Import and Export Nodes with filters (furnace and chest checked headless) (w:5)
- [x] Assembler with patterns and upgrade slots (headless) (w:4)
- [x] Upgrade cards: Speed, Capacity, Efficiency (10% off every rack's upkeep per card in the network, max 50%, unit tests and self test), Filter (w:3)
- [x] Crafting Terminal: grid from network and inventory, red missing ingredients, result click sent by the client crafts bread (seen on NeoForge 26.2) (w:4)
- [x] Pattern Terminal: grid, processing outputs, Tags toggle, encode button sent by the client makes a crafting pattern (seen on NeoForge 26.2) (w:4)
- [x] Crafting Queue Terminal with progress, halt error and cancel (seen on NeoForge 26.2) (w:3)
- [x] CPU and RAM blades, Thread Exhaustion and Out of Memory halts, resume on new hardware (w:5)

## Art and models
- [x] Blockbench models for rack, terminals, assembler, cable and nodes inside 16x16x16, 3D item views, straight cable with matching hit boxes (seen in the room and stack tours on all six layers) (w:5)
- [x] GUI fonts: Silkscreen (OFL) for titles and labels, Liberation Sans (OFL) for numbers and names, flat dark and light themes, per-GUI-scale icon sprites (w:2)
- [x] GUI frames seen on a client: all 22 tour frames on NeoForge 26.2, and tours passed on the other five layers (frames read: room overview and terminals) (w:4)

## Compatibility
- [x] SMWTI plugin: Server Rack lines (energy, power, drives, CPU) seen on all six layers; Assembler, Interface Node, Storage Bus and Import Node lines seen on NeoForge 26.2 (rack line is Upkeep, no duplicate power bar); Jade plugin for rack and nodes on the NeoForge layers (rack and interface node seen on NeoForge 26.2) (w:3)
- [x] JEI and REI plus buttons for the Crafting and Pattern terminals (NeoForge layers; the handler call for the Bread recipe was run in a real client on NeoForge 26.2 and fills the grid for both viewers; JEI needed a fix: one handler for all terminal menus; the other NeoForge versions compile only) (w:4)
- [x] BEI plus button (seen on NeoForge 26.2: enabled in the Pattern Terminal, fills the grid, hidden in the inventory; other layers compile only); BEI storage source for the Master Blueprint (compiles on all six; counts the open terminal list only); search sync with BEI (seen on NeoForge 26.2 both ways), JEI and REI hooked (compile only); EMI (no build for 26.x) and Jade plugin still open (w:3)
- [x] Item viewers: JEI plus run in a client on NeoForge 26.1.2, 26.2, 26.3; REI plus on NeoForge 26.1.2, 26.2, 26.3; BEI plus on NeoForge 26.1.2, 26.2 and Forge 26.2; BEI search sync (needed a fix, see 2026.11.3) and BEI storage source on NeoForge 26.2, search sync also Forge 26.2. JEI and REI have no Forge 26.x plugin in this mod (their Forge builds do not exist for these versions); BEI on NeoForge 26.3 and Forge 26.1.2/26.3 share the code of the checked builds (w:3)

## Scripting and cleanup
- [x] ModJS scripting support: BarelyStorage global (events, network read, insert filter, settings), unit tests, headless self test, docs/scripting.md and wiki page (w:3)
- [x] Hints removed from tooltips, labels and messages (w:2)

## Config
- [x] Loader config files (barelystorage-common.toml, barelystorage-client.toml) from one key list, NeoForge config screen, old .properties moved to .back with unit tests on real fixtures from every release (w:3)

## Docs, branding, release
- [x] Branding: icon, banners, LISTING.md, curseforge/DESCRIPTION.md (w:3)
- [x] Docs, README, wiki pages in the site repo (21 pages, deployed and checked live 2026-11-06) (w:3)
- [x] CI build.yml, release.yml, publish script, issue templates (green builds, dry run and release run) (w:3)
- [x] CI builds and releases only the modules a change affects, through the shared mod-ci workflows (w:2)
- [x] First release v2026.11.1: GitHub prerelease and three CurseForge betas (project 1786861, file ids 9472566-9472568) (w:2)
- [x] CurseForge approval: project and the three 2026.11.1 files are public (checked 2026-11-06) (w:1)
- [x] Release 2026.11.5 (config files and migration) (w:1)
- [x] Release v2026.11.3: search sync priority fix, tagged and released (w:1)
- [x] Release v2026.11.2: GitHub pre-release (see-through block fix, Efficiency cards, JEI fix, BEI/REI/Jade, new icons and fonts, BEI storage source) (w:2)

## Gallery
- [x] 16 Diorama pictures of the rebuilt mod in gallery/, uploaded to CurseForge with titles and starred; the older pictures are unstarred (w:2)

## Rebuild (plan in docs/REBUILD_PLAN.md)
- [x] Theme chosen by Casey: Monolith (art/concepts) (w:2)
- [x] Import, export and storage bus shape chosen by Casey: Wafer (w:1)
- [~] AE2 checklist covers every AE2 device with our answer and stage; waiting for Casey on the not-planned list (w:2)
- [x] Infinity Drive: always holds max int of one item, added only through the API, ModJS or KubeJS (w:3)
- [x] Drives named by size (8K, 64K, 256K, 4M, 128M), built from the capacity setting; storage cores come with their recipes (w:1)
- [x] Every block and item drawn in the chosen theme (monolith_set.png approved; monolith_set_2.png with the AE2 gaps and the 41 flat item icons in art/icons waiting for Casey) (w:4)
- [x] Approved block and part models in the game: racks, drives, blades, Assembler, Interface Block, pipe parts, Etcher, Monoliths, Crafting Core and Drive Dock (Wireless Antenna and Link Gate come with their blocks in stage 1) (w:4)
- [x] Wireless Antenna and Link Gate shapes chosen by Casey from Nano Banana concept art (antenna 5, link 1) and modeled in block_models.py (w:1)
- [x] Barely Core overlays: a model element with a world offset and block light, used for the antenna's bobbing cluster (w:2)
- [x] One Interface that does patterns and stock, as a pipe part and as an Interface Block that serves a machine on every side, each side set in the side settings window (NeoForge and Forge 26.3: 100 self-test checks; Barely Pipes self test passes with it; seen in game on NeoForge). Items only until fluids come in stage 1 (w:3)
- [x] Assembler works only through an Interface it touches: patterns move to the Interface, old Assembler patterns are kept (26.3 self test) (w:3)
- [x] Terminal designed and approved by Casey (2026-12-22): layout A, row sizes kept plus Full, drawn in every color mode (art/screens) (w:2)
- [x] Monolith theme for Barely Core written and seen in game (NeoForge 26.3) (w:1)
- [x] Interface and Server Rack screens designed and approved by Casey (2026-12-22, art/screens) (w:2)
- [x] Patterns show what they make while sneak is held, everywhere items are drawn (seen in game on NeoForge and Fabric) (w:2)
- [x] One pipe takes a part on every side, each with its own settings and full speed (NeoForge and Forge 26.3: self test with five parts on one pipe, seen in game on NeoForge) (w:4)
- [x] Bus, Stock Sensor, Assembler, Crafting Core and Drive Dock screens and the card list designed and approved by Casey (2026-12-22, art/screens) (w:2)
- [x] Recipe table for all 55 recipes, checked and approved by Casey (2026-12-22, art/recipes) (w:2)
- [x] Mnemite, Monoliths, Etcher and chips designed and approved by Casey (2026-12-22): models, icons, screen (w:3)
- [~] Monoliths in the world, Mnemite growth, Etcher and its recipe type with recipe viewers done; recipes are datapack JSON for ModJS and KubeJS; a KubeJS bridge for events is missing (w:5)
- [~] Mnemite without exploring: wandering trader done; Prima Materia sifting and Skyblock Resources generator missing (w:2)
- [x] Barely Core 2026.12.25 released on the Maven (w:1)
- [x] Barely Core integration on every build; the usage check reports 0 errors (w:5)
- [x] Released 26.3 worlds open in the new build with every block, item and setting kept (`make_worlds.py --check`) (w:1)
- [x] Pipe model shared through Barely Core; Storage Pipe carries the network and holds buses and terminals on its sides; own pipe not crafted or listed when Barely Pipes is installed, whose bundles take our parts (NeoForge and Forge 26.3) (w:5)
- [x] Engine: keys for fluids, 64-bit running totals and one live network per connected set of blocks done and measured (26.3: a large network costs 0.5 ms a tick, before 14 ms); terminals are sent only what changed (w:5)
- [x] One terminal with Crafting, Pattern and Queue modules on Barely Core screens: pins, item card, craft preview, pause and move up; old terminals become it with their module (NeoForge and Forge 26.3: 81 self-test checks; seen in game on NeoForge) (w:5)
- [x] Rack, bus, Interface and Assembler screens on Barely Core, with ten drives, drive and bus priority as a number, drive filters, only these or all but these, redstone, export order, one way Storage Buses and one job at a time (NeoForge and Forge 26.3: 92 self-test checks; seen in game on NeoForge) (w:3)
- [x] New models in the game (w:4)
- [ ] Sounds: drive in and out, rack hum, craft finished, link on and off; picked by Casey (w:2)
- [ ] Stage 1 features (w:5)
- [ ] Patterns with substitutes and fluids (stage 1) (w:3)
- [ ] Anvil patterns: combine, enchant, repair at any damage and rename in the Assembler, paid with power (stage 1) (w:3)
- [x] Anvil glyph added to Barely Core's atlas (w:1)
- [x] Barely Core: side settings window with only the six sides, and a window over a window (craft preview) that can be dragged and has close and color mode buttons (w:2)
- [x] Barely Core: upgrade strip level with the top of its window and 2 px from it, and a slot tooltip that lists the cards that fit (w:1)
- [ ] Stalled crafts say why (stage 1) (w:2)
- [ ] Stage 2 features (w:5)
- [ ] Item finder outlines, hotbar restock, pinned and recent items (stage 2) (w:4)
- [ ] Stage 3 features (w:4)
- [x] Test worlds saved with the released versions, made before any code changes: 7 worlds in scripts/testworlds/worlds, each reopened and matched (w:2)
- [x] Migration: every released block, item, drive, pattern, card, craft and setting converts in place with nothing lost (w:5)
- [x] Migration test (`make_worlds.py --check`): all seven released worlds pass on 26.1.2, 26.2 and 26.3 (w:4)
- [x] Versions decided by Casey (2026-12-22): Forge, NeoForge and Fabric on 26.1.2, 26.2, 26.3, 26.4, 1.21.1 and 1.20.1 (w:1)
- [x] Fabric 26.3 build: same shared code, 119 self-test checks pass on a dedicated server; BEI, JEI, REI and Jade plugins compile in, viewer pages not yet seen in a client; screens and blocks seen (w:3)
- [x] Rebuild carried to Forge 26.3 and both loaders on 26.2 and 26.1.2 (w:4)
- [x] New Fabric builds for 26.3, 26.2 and 26.1.2 (w:4)
- [x] New builds for Forge, NeoForge and Fabric 26.4 (server self test passes on all three; screens and blocks seen in a game client) (w:3)
- [x] New builds for Forge, NeoForge and Fabric 1.21.1 (server self test passes on all three; BEI, JEI, REI, EMI, Jade and SMWTI plugins compile where those mods exist; screens and blocks seen in a game client) (w:5)
- [x] New builds for Forge, NeoForge and Fabric 1.20.1 (server self test passes on all three; JEI, REI, EMI and Jade plugins compile on all three, BEI and SMWTI on Forge and NeoForge; screens and blocks seen in a game client) (w:5)

## Release 2026.12.1
- [x] Self tests on all 18 builds, client tours on all 18, old worlds converted on 26.1.2, 26.2 and 26.3 (w:3)
- [x] Released on GitHub (Latest) and CurseForge (18 files marked Release), on Barely Core 2026.12.26 (w:1)
- [x] Wiki and CurseForge description live (w:1)
- [x] All 18 files approved by CurseForge (w:1)
- [x] Barely Pipes 2026.12.3 released, which this version needs when both are installed (w:1)
- [ ] Icon and banner show the new look (w:1)

## Guide book
- [x] Barely Storage Guide: item, screen on Barely Core, 33 pages of text and pictures taken in the game, 25 pages with every recipe, numbers read from the settings; every page seen on NeoForge 26.3 (w:4)
- [x] Same book on all 18 builds: self tests and pages seen in a client (w:3)
- [x] Clicks on an item open JEI, REI, BEI and EMI (w:1)
- [x] Wiki page (w:1)
- [x] Released as 2026.12.2 on GitHub and CurseForge (w:1)
- [ ] CurseForge approved the 18 files of 2026.12.2 (w:1)
