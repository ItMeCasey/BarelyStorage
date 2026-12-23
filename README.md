# BarelyStorage

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/Gub5SmgXhp) [![Wiki](https://img.shields.io/badge/Wiki-Read-2ea44f)](https://itmecasey.com/wiki/barelystorage/)

A server room for your items, for Minecraft on Forge, NeoForge and Fabric. Server Racks take energy and hold drives and CPU or RAM blades. Storage Pipes link them to terminals, Interfaces, buses and sensors. Needs [Barely Core](https://github.com/ItMeCasey/BarelyCore). Crafting runs from patterns and is limited by the threads and RAM your racks offer.

Docs: https://itmecasey.com/wiki/barelystorage/. Listing text: [`curseforge/DESCRIPTION.md`](curseforge/DESCRIPTION.md).

## What it adds

| Block or item | What it does |
|---|---|
| Server Rack | Takes energy, holds ten drives and four blades, pays an upkeep and goes offline without power |
| Drives | 8K, 64K, 256K, 4M and 128M; they keep their items inside the item, and a bigger storage core upgrades them |
| Crafting Core | Twelve more blades, and a view of what is being crafted |
| Drive Dock | One drive to look into, fill from the network or empty into it |
| Storage Pipe | Carries the network, with one part on every side |
| Terminal | Searchable list of everything stored; Crafting, Pattern and Queue Modules add their tabs |
| Interface, Interface Block | Hold patterns, feed machines and Assemblers, take results back and keep a stock |
| Import, Export and Storage Bus | Pull items in, push items out, map a chest into the network; each has a filter and cards |
| Stock Sensor | Redstone from the amount of one item |
| Assembler | Crafts for the Interface it touches |
| Etcher, Mnemite, Monoliths | Mnemite grows on Monoliths; the Etcher makes chips from it |
| Upgrade cards | Speed, Capacity, Efficiency, Filter and Fuzzy |
| CPU and RAM blades | Set threads, RAM and chain depth; a job waits until there is enough of each |

Scripting: with ModJS installed, server scripts get a `BarelyStorage` global; see [docs/scripting.md](docs/scripting.md).

Optional integrations: JEI, REI and BEI plus buttons and search sync, a BEI storage source, Show Me What This Is and Jade (NeoForge) info lines. See the wiki's Compatibility page for what was checked where.

## Build

One module per loader and Minecraft version (`neoforge-26.3`, `fabric-26.3`, and so on). `common/` has no Minecraft code, `version-26/` is the one copy of the 26.x code, and `version-<mc>/` holds what differs: data files and small helper classes. `python scripts/make_assets.py` writes models, recipes, loot and language files; change the script, not the files.

```
cd neoforge-26.3
./gradlew build                    # jar in build/libs
./gradlew test                     # unit tests
python scripts/server_check.py neoforge-26.3   # headless self test (needs -PdevTools, the script adds it)
```

Development tools (self test, screenshot tour) build only with `-PdevTools`. `python scripts/check_core_usage.py` checks that loader work goes through Barely Core.

Optional dependencies (SMWTI, JEI, REI, BEI) come from `curse.maven`: through our private mirror when `IMC_MAVEN_USER` and `IMC_MAVEN_PASSWORD` are set, from cursemaven otherwise.

## Version

`YYYY.M.n`, the same in every module's `gradle.properties`. Releases are tags `v<version>`.

License: MIT.
