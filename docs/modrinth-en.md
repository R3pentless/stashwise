# Modrinth page (English)

**Name:** Stashwise
**Slug:** `stashwise` (free on Modrinth as of 2026-12-07)
**Summary (≤120 chars):** Search, sort and stash: find items in nearby chests, deposit in one key, craft straight from your storage.
**Categories:** Storage, Utility (additional: Management)
**Loaders:** Fabric, NeoForge
**Game versions:** 26.3
**Environment:** Client: required · Server: unsupported (server support planned)
**Licence:** MIT
**Source / Issues:** https://github.com/r3pentless/stashwise
**Gallery:** `art/screenshots/01_search.png` … `06_config.png`; banner `art/banner.png`; icon `art/icon.png`

---

## Description

![Stashwise](https://cdn.modrinth.com/<upload banner here>)

**Stashwise takes the busywork out of storage.** Type to find, press one key to sort, press another to
put everything away. It needs no new blocks and no setup.

### In every chest, barrel and shulker box (works on any server)
- **Search box**: matching items glow, everything else dims. It searches item names, ids and the
  contents of shulker boxes and bundles. Polish letters work without diacritics (`zelazo` finds `żelazo`).
- **Sort** (key **R** or the button) by category, name, count or id. Partial stacks are merged first.
- **Deposit matching**: moves only the items the container already holds. The hotbar stays untouched.
- **Take matching**: takes every stack of an item type you already carry.
- **Locked slots**: hold **Left Alt** and click a slot. Deposit actions will never touch it.

### Around you (singleplayer and LAN host)
- **Global search** (**Y**): searches every chest within 24 blocks, nearest first. Click a result and the
  chest is **outlined through walls**.
- **Deposit to nearby chests** (**Z**): every item in your main inventory goes to a nearby chest that
  already holds the same item.
- **Craft from chests**: turn on the toggle on the crafting table. The recipe book then pulls missing
  ingredients from chests within 8 blocks.

### Plays fair
- Only chests you could open by hand: claims and protection mods, vanilla locks and spawn protection are respected.
- Unopened loot chests are never touched, so loot is still generated when you open them yourself.
- Only loaded chunks are scanned, with a container cap and a short cache, so it does not lag.

### Configurable
Everything is set in `config/stashwise.toml` or in the settings screen (Mod Menu, the NeoForge mod list, or
`/stashwise config`). The settings are: radii, scan cap, feature switches, outline colour and duration,
excluded blocks and sort mode. `/stashwise reload` applies changes without restarting. Every key can be rebound.

### Multiplayer?
The in-container features work on **any server**, even if it does not have the mod: they only use normal clicks.
The global features (global search, deposit nearby, craft from chests) need the server's help. In this version
they work in singleplayer and for the LAN host. **Server support is coming in an update.**

English and Polish translations are included.
