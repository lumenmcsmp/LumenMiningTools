# MiningTools

![MiningTools](docs/thumbnail.png)

Server-side mining tools for Fabric. **Players do not need the mod**: a vanilla client works, because the server decides when a block breaks.

## Instamine
A netherite pickaxe with Efficiency V under Haste II breaks selected blocks the moment you click them, with the normal break sound, particles, stats and drops. Everything is configurable.

`config/miningtools.json`, created on first start:

```json
{
  "instamine": {
    "enabled": true,
    "speedFactor": 1000.0,
    "tools": ["minecraft:netherite_pickaxe"],
    "blocks": ["minecraft:deepslate", "minecraft:cobblestone", "minecraft:end_stone", "minecraft:glass", "minecraft:glass_pane", "minecraft:obsidian", "minecraft:nether_bricks", "..."],
    "minEfficiency": 5,
    "hasteMode": "LEVEL",
    "minHasteLevel": 2,
    "blockOnMiningFatigue": true
  }
}
```

- `tools` and `blocks` take ids and `#tags` (for example `#minecraft:logs`, `#minecraft:pickaxes`).
- `hasteMode`: `NONE` (no haste needed), `ANY`, `LEVEL` (Haste `minHasteLevel` or more, from any source) or `BEACON_ONLY` (only the effect a beacon or conduit gives, not potions).
- `/miningtools reload` (op) re-reads the file.

## Hammer
After you break a block with the hammer tool (netherite pickaxe or shovel, Efficiency V, Haste II by default), the blocks around it break too, through the normal break path: drops, durability, XP and protection/claim mods all behave as if you had mined each block.

- `/hammer` toggles it for you, `/hammer on|off`, `/hammer size 1|3|5`. Right-clicking with the tool cycles the size (1x1x1, 3x3x3, 5x5x5). Your choice is saved per player.
- Portal particles show which blocks the next swing breaks.
- Settings under `"hammer"` in the config: `tools`, `minEfficiency` and the haste options (same as instamine), `activeByDefault`, `defaultRadius`, `maxRadius` (0 to 4), `shape` (`CUBE` or `FACE_PLANE`, a flat square on the face you mine), `hardnessCap` (extra blocks must not be harder than the one you mined, so obsidian next to stone is safe), `onlyEffectiveBlocks`, `skipBlockEntities` (chests, furnaces...), `durability` (`PER_BLOCK` or `PER_SWING`), `dropsToPlayer`, `preview`, `cycleOnRightClick`, `cycleRequiresSneak`, `unbreakable`.

## Renewable deepslate (on by default)
Below Y=11 (`renewable.belowY`), lava flowing down onto water makes deepslate; lava next to water makes cobbled deepslate (flowing) or obsidian (source); lava on soul soil beside blue ice makes calcite. Each part has its own switch: `renewable.enabled`, `deepslateFromFlow`, `cobbledDeepslate`, `calcite`. Ported from deepslateinstamine (Apache-2.0).

The hammer breaks neighbours through the normal break path with your tool, so Fortune, Silk Touch and Unbreaking apply. `onlyEffectiveBlocks` is on by default: the hammer only breaks blocks your tool actually mines faster (a pickaxe leaves dirt and logs alone).

## Optional client part (same jar)
Nothing here is needed to play: the server does all the work and vanilla clients are fine. With MiningTools on the client too you get:
- Keys (rebindable): **H** toggles your hammer, **J** goes to the next size, plus an unbound key that opens the settings.
- A settings screen (Mod Menu, or the key). Everyone sees their hammer on/off and size. Operators also edit the server settings there (instamine, hammer, renewable deepslate); the server checks the permission on every change, and it is written to `config/miningtools.json`. Lists (tools, blocks, unbreakable) are still edited in the file.
- The screen needs [LeivurUI](https://github.com/LeivurGargiulo/LeivurUI) 0.2.0 or newer (recommended, optional). Without it the keys still work. To build from source, put `leivurui-<version>+26.3.jar` in `libs/`.
