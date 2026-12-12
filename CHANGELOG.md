# Changelog

## 0.8.0
- Commands: everything the mod offers now hangs from the single `/lumen` root (see the table in LumenMC `docs/COMANDOS.md`). The old `/lumen*` roots are gone, with no aliases.
- Removed `hardnessCap`: the hammer now breaks everything in the radius except blocks vanilla cannot break (bedrock...) and the `unbreakable` list. An old `hardnessCap` in the config is ignored.

## 0.7.1
- The hammer now breaks every block in the radius, not only the ones the tool is effective on (`onlyEffectiveBlocks` is off by default). Existing configs that saved `true` keep it; set it to `false` or use the settings screen.

## 0.7.0
- Every command now starts with `/lumen` (see the README); the old short names and aliases were removed.

## 0.6.1
- Hammer and command messages in Spanish for es_* clients (resolved on the server).

## 0.6.0
- The largest hammer radius is now 3 (7x7x7), was 4. It applies to the config (an old `maxRadius` of 4 is cut to 3 and rewritten), saved player sizes, `/hammer size`, the client request and the settings screen.

## 0.5.2
- Fix: the hammer now respects spawn protection and the world border for the extra blocks (vanilla only checks them for the block you click, so you could break protected blocks next to an unprotected one).
- Fix: a malformed `#tag` in `tools`, `blocks` or `unbreakable` (for example `#Bad Tag`) crashed the server on start and could leave a half-applied config on reload or settings push. It is now logged and ignored, and settings are applied all-or-nothing.
- The hammer no longer loads chunks just to look at blocks around the mined one.
- `/lumenminingtools reload` now refreshes the limits shown to clients with the mod.
- An unreadable `lumenminingtools_players.json` is copied to `.broken` before it can be overwritten.

## 0.5.1
- Keybinds are now unbound by default; assign them in Controls.

## 0.5.0
- Renamed from MiningTools to LumenMiningTools (mod id `lumenminingtools`, package `dev.lumenmc.miningtools`). Breaking: network namespace changed (clients on 0.4.x go inert), key bindings and saved GUI positions reset.
- `config/miningtools.json` and the per-world `miningtools_players.json` are copied once to the new names (old files kept).
- `/miningtools` stays as an alias of `/lumenminingtools`.
- Now needs LumenUI 0.3.0 (optional, client only) instead of LeivurUI.

## 0.4.1
- Real thumbnail and icon.

## 0.4.0
- Server-side instamine, hammer, renewable deepslate, optional client.
