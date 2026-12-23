# Scripting (ModJS)

BarelyStorage adds a global `BarelyStorage` to ModJS server scripts when ModJS is installed. Without ModJS nothing is loaded. Client scripts do not get the global, because the network lives on the server.

## Events

`BarelyStorage.on(name, fn)` calls `fn(event)` on the server thread. The event has `type()`, `get(key)`, `string(key)`, `number(key)` and `keys()`. A listener that throws is logged on one line and skipped.

| Event | Keys |
|---|---|
| `rack_online`, `rack_offline` | `dimension`, `x`, `y`, `z` |
| `craft_queued` | `item`, `amount`, `player`, `steps` |
| `craft_failed` | `item`, `amount`, `player`, `message` |
| `craft_halted` | `dimension`, `x`, `y`, `z`, `message` (the rack that runs the job) |
| `pattern_encoded` | `kind` (`crafting` or `processing`), `output`, `outputCount`, `inputs` |
| `items_taken` | `item`, `count`, `player` |

`BarelyStorage.events()` lists the names.

## Reading a network

`BarelyStorage.network(dimension, x, y, z)` returns a read-only snapshot of the network that contains a rack, cable, node or terminal at that position, or `null` when there is none (or the server has not started). Fields: `online()`, `racks()`, `energy()`, `maxEnergy()`, `upkeep()`, `threads()`, `ram()`, `depth()` (-1 means no limit), `used()`, `capacity()`, `jobs()`, `lastError()`, `itemTypes()`, `count(itemId)`, `items()` (item id to amount).

## Rules and settings

- `BarelyStorage.addInsertFilter(fn)`: when `fn(itemId)` returns `false`, no network takes that item.
- `BarelyStorage.settingKeys()`, `setting(key)` and `setSetting(key, value)` read and change the values of `config/barelystorage-common.toml` until the game closes or the file is reloaded (the file is not changed).

## Infinity Drives

`BarelyStorage.infinityDrive(itemId)` returns an Infinity Drive as an item stack. In a rack it always holds 2,147,483,647 of that item and never runs out. The mod has no recipe for it and does not list it.

A recipe in a datapack or in KubeJS makes one by its data: a result with the id `barelystorage:infinity_drive` and the component `minecraft:custom_data` set to `{"infinity": "minecraft:cobblestone"}`. On Minecraft 1.20.1 the same data goes in the item's own tag instead (`{infinity: "minecraft:cobblestone"}`). Other mods call `InfinityDriveItem.of(stack, registries)`.

## Recipes

Every recipe is datapack JSON, so ModJS, KubeJS and datapacks can add, change and remove them. The Etcher's type is `barelystorage:etching`:

```json
{"type": "barelystorage:etching", "ingredients": ["barelystorage:blank_wafer", "minecraft:redstone"], "result": {"id": "barelystorage:logic_chip", "count": 1}, "energy": 2000, "time": 100}
```

On Minecraft 1.x each ingredient is an object (`{"item": "minecraft:redstone"}` or `{"tag": "..."}`), and on 1.20.1 the result names its item with `item` instead of `id`.

It takes one to three ingredients. `energy` is for one result and `time` is in ticks.

## Example

```js
BarelyStorage.on('rack_offline', e => {
  console.log('Rack at ' + e.number('x') + ' ' + e.number('y') + ' ' + e.number('z') + ' lost power');
});

BarelyStorage.on('craft_halted', e => {
  console.log('Craft halted: ' + e.string('message'));
});

BarelyStorage.addInsertFilter(id => id !== 'minecraft:dirt');

BarelyStorage.setSetting('power.base_per_tick', '4');
```

Left for later (needs larger changes): adding or removing drive tiers and upgrade cards from scripts, and creating patterns from scripts.
