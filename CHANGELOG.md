# Changelog

## 1.0.0+26.3 (first release)

Minecraft 26.3, Fabric (Loader 0.20.1+, Fabric API) and NeoForge 26.3.0.119+. Client-side.

- Search box in chests, barrels, shulker boxes and other 9-wide containers: matches glow, others dim; searches names, ids,
  shulker and bundle contents; diacritics-insensitive.
- Sort container (category, name, count, id) with stack merging; key R or button.
- Deposit matching and take matching buttons.
- Lockable inventory slots (Left Alt + click), respected by all deposit actions.
- Global search of nearby chests with through-wall outline (singleplayer and LAN host).
- Deposit to nearby chests, key Z (singleplayer and LAN host).
- Craft from nearby chests via the recipe book, per-player toggle (singleplayer and LAN host).
- Respects claims and protection mods, vanilla locks and spawn protection; never opens unopened loot chests.
- `config/stashwise.toml`, settings screen (Mod Menu / NeoForge mod list), `/stashwise reload`, `/stashwise config`.
- English and Polish translations.
