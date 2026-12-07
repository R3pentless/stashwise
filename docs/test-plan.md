# Test plan and results (1.0.0+26.3)

Legend: ✅ checked automatically (unit or E2E test), 🟡 checked by hand in a headless run, ⬜ not checked yet (do it before publishing).

## Automated

| Area | How | Result |
|---|---|---|
| Sort click planning (merge, arrange, 500 random inventories against a model of vanilla clicks) | `:common:test` | ✅ |
| Matching (deposit/take, diacritics, multi-word query) | `:common:test` | ✅ |
| Sort order of all four modes, TOML reader (errors with line numbers) | `:common:test` | ✅ |
| Both jars build | `./gradlew build` | ✅ |

## End-to-end client test (`:fabric:runClientGameTest`, Fabric, real game)

Singleplayer world, survival:

| # | Scenario | Result |
|---|---|---|
| 1 | Open a double chest, buttons and search box present | ✅ |
| 2 | Typing "iron" highlights iron items, others dim; E and Esc while typing do not close the window | ✅ |
| 3 | R sorts the double chest; stacks merged, order checked | ✅ |
| 4 | Deposit matching moves only types the chest holds; hotbar untouched | ✅ |
| 5 | Take matching takes apples back | ✅ |
| 6 | Lock slot 10 (Alt + click), Z deposits to nearby chests, locked slot kept | ✅ |
| 7 | Global search "diam" finds 2 chests, nearest first, Enter outlines both | ✅ |
| 8 | Outline visible through a stone brick wall | ✅ |
| 9 | Craft from chests: toggle on, recipe book places sticks, planks taken from a chest 3 blocks away | ✅ |
| 10 | Settings screen opens and shows values | ✅ |
| 11 | Outlines are gone after leaving the world | ✅ (bug found and fixed in this run) |

Dedicated vanilla-like server (mod only on the client):

| # | Scenario | Result |
|---|---|---|
| 12 | R sorts a chest on the server | ✅ |
| 13 | Y and Z do nothing harmful; a message explains singleplayer/LAN only; global search button greyed out | ✅ |

NeoForge (`:neoforge:runClientTest`, real game, own test driver in `neoforge/src/clientTest`): scenarios 1-10 above
in a singleplayer world, plus a real mouse click into the search field and Esc taking focus away ✅. Dedicated-server
scenarios run on Fabric only; the in-container code path is the same on both loaders.

## Manual checklist (before publishing, both loaders)

- ⬜ Shulker box, barrel, ender chest, trapped chest, hopper/dispenser screens (no buttons expected on hopper/dispenser).
- ⬜ Creative inventory: no buttons, no crash.
- ⬜ GUI scale 1-4 and window sizes down to 854×480: search box falls back left / right / title bar.
- ⬜ Rebind every key; unbind R; check that unbound keys do nothing.
- ⬜ Invalid `stashwise.toml` (letters in a number) → `/stashwise reload` reports line, old values stay.
- ⬜ Loot chest never opened (e.g. `/setblock ... chest{LootTable:"minecraft:chests/simple_dungeon"}`) is not listed by global search.
- ⬜ Spawn protection on a LAN-opened world: guest can't use features; host respects protection radius.
- ⬜ Item with full inventory during craft from chests: leftovers return to the chest or drop at feet, nothing lost.
- ⬜ Huge storage room (200+ chests): no stutter with cap 64; with cap 512 note the time.
- ⬜ Polish client language: all texts translated, nothing cut off.

## Not tested / known unknowns

- Compatibility with **Sodium, Iris, Lithium, JEI, REI, EMI, Inventory Profiles Next, Mouse Tweaks, Iron Chests,
  Sophisticated Storage, Create, Applied Energistics 2** was not tested. Likely issues: JEI/REI/EMI side panels can
  overlap the search box when it falls back to the side; other sort mods bind R too.
- Protection mods: global features call the loader's "use block" event to ask protection mods. A mod that
  does something *in* that event (e.g. shows a "you can't do that here" message) will show it during scans. Not tested with
  a real claim mod (e.g. Open Parties and Claims, FTB Chunks).
- Modded containers with menus that are not `ChestMenu`/`ShulkerBoxMenu` get no buttons (by design in 1.0).
- LAN guests have only the in-container features (same as a server).
- The button sprite sheet (`art/button_sheet.png`) is 64×96, not 64×64 as first planned: 6 icons × 4 states did not fit
  without shrinking the icons. The individual 12×12 sprites are what the game uses.
