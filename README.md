# LumenMiningTools

![LumenMiningTools](docs/thumbnail.png)

Server-side mining tools for Fabric. **Players do not need the mod**: a vanilla client works, because the server decides when a block breaks.

## Instamine
A netherite pickaxe with Efficiency V under Haste II breaks selected blocks the moment you click them, with the normal break sound, particles, stats and drops. Everything is configurable.

`config/lumenminingtools.json`, created on first start:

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
- `/lumenminingtools reload` (op; `/lumenminingtools reload` still works) re-reads the file.

## Hammer
After you break a block with the hammer tool (netherite pickaxe or shovel, Efficiency V, Haste II by default), the blocks around it break too, through the normal break path (plus spawn protection and the world border): drops, durability, XP and protection/claim mods all behave as if you had mined each block.

- `/lumenhammer` toggles it for you, `/lumenhammer on|off`, `/lumenhammer size 1|3|5` (up to 7 if `maxRadius` is 3). Right-clicking with the tool cycles the size (1x1x1, 3x3x3, 5x5x5). Your choice is saved per player.
- Portal particles show which blocks the next swing breaks.
- Settings under `"hammer"` in the config: `tools`, `minEfficiency` and the haste options (same as instamine), `activeByDefault`, `defaultRadius`, `maxRadius` (0 to 3, that is up to 7x7x7; a bigger value in an old config is cut to 3), `shape` (`CUBE` or `FACE_PLANE`, a flat square on the face you mine), `hardnessCap` (extra blocks must not be harder than the one you mined, so obsidian next to stone is safe), `onlyEffectiveBlocks`, `skipBlockEntities` (chests, furnaces...), `durability` (`PER_BLOCK` or `PER_SWING`), `dropsToPlayer`, `preview`, `cycleOnRightClick`, `cycleRequiresSneak`, `unbreakable`.

## Renewable deepslate (on by default)
Below Y=11 (`renewable.belowY`), lava flowing down onto water makes deepslate; lava next to water makes cobbled deepslate (flowing) or obsidian (source); lava on soul soil beside blue ice makes calcite. Each part has its own switch: `renewable.enabled`, `deepslateFromFlow`, `cobbledDeepslate`, `calcite`. Ported from deepslateinstamine (Apache-2.0).

The hammer breaks neighbours through the normal break path with your tool, so Fortune, Silk Touch and Unbreaking apply. `onlyEffectiveBlocks` is off by default: the hammer breaks every block in the radius (dirt, logs, gravel...). Turn it on to only break blocks your tool actually mines faster (a pickaxe then leaves dirt and logs alone). Blocks harder than the one you mined are still skipped (`hardnessCap`).

## Optional client part (same jar)
Nothing here is needed to play: the server does all the work and vanilla clients are fine. With LumenMiningTools on the client too you get:
- Keys (all unbound by default; assign them in Controls): toggle your hammer, go to the next size, open the settings.
- A settings screen (Mod Menu, or the key). Everyone sees their hammer on/off and size. Operators also edit the server settings there (instamine, hammer, renewable deepslate); the server checks the permission on every change, and it is written to `config/lumenminingtools.json`. Lists (tools, blocks, unbreakable) are still edited in the file.
- The screen needs [LumenUI](https://github.com/lumenmcsmp/LumenUI) 0.3.0 or newer (recommended, optional). Without it the keys still work. To build from source, put `lumenui-<version>+26.3.jar` in `libs/`.

## Renamed from MiningTools (0.5.0)
- Mod id is now `lumenminingtools`; the jar is `lumenminingtools-<version>+26.3.jar`. Remove the old `miningtools` jar.
- On first start `config/miningtools.json` is copied to `config/lumenminingtools.json` and `<world>/miningtools_players.json` to `<world>/lumenminingtools_players.json` (the old files are kept).
- Network ids moved to the `lumenminingtools` namespace, so a client still on 0.4.x is simply ignored by the server (and the other way around). Update both sides.
- Key bindings and saved GUI positions start fresh (new ids). `/lumenminingtools` still works as an alias of `/lumenminingtools`.
