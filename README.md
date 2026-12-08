# Stashwise

Chest management without the busywork, for **Fabric** and **NeoForge** (Minecraft 26.3, Java 25).
One codebase, two jars, MIT licence.

## Features

| Feature | Where it works |
|---|---|
| Search box above every chest, barrel and shulker box: matches glow, the rest dims (searches names, ids and shulker/bundle contents) | everywhere, including servers without the mod |
| Sort the container (category / name / count / id) | everywhere |
| Deposit matching items (only what the container already holds) and take matching items | everywhere |
| Lock inventory slots (hold **Left Alt** and click) so deposit actions never touch them | everywhere |
| Global search (**Y**): every chest within `searchRadius`, nearest first, click to outline the chest through walls | singleplayer and LAN host |
| Deposit to nearby chests (**Z**): every inventory item goes to a nearby chest that already holds it | singleplayer and LAN host |
| Craft from nearby chests: the recipe book pulls missing ingredients from chests within `craftRadius` (toggle button on the crafting table) | singleplayer and LAN host |

On a server the global features are greyed out and show a short message. Server-side support (a server jar
that players' clients can talk to) is planned for a later update.

Safety: global features only touch chests the player could open by hand. Claims and protection mods
(through the loader's block-use event), vanilla locks and `mayInteract` are all checked. Unopened loot
chests are never scanned. Scanning covers only loaded chunks, has a cap (`maxChestsScanned`) and a short cache.

## Keys and commands

All keys can be rebound in *Options → Controls → Stashwise*. Defaults: **R** sort (in a container),
**Y** global search, **Z** deposit to nearby chests, **Left Alt + click** lock a slot. Deposit matching and take matching
have no default key; use the 12×12 buttons in the container title bar.

`/stashwise reload` re-reads `config/stashwise.toml`. `/stashwise config` opens the settings screen
(also available from Mod Menu on Fabric and from the mod list on NeoForge).

## Configuration (`config/stashwise.toml`)

| Key | Default | Range | Meaning |
|---|---|---|---|
| `searchRadius` | 24 | 1-64 | blocks scanned by global search |
| `craftRadius` | 8 | 1-32 | blocks used by craft from chests |
| `depositRadius` | 8 | 1-32 | blocks used by deposit to nearby chests |
| `maxChestsScanned` | 64 | 1-512 | cap on containers per scan |
| `cacheMillis` | 500 | 0-5000 | how long a scan result is reused |
| `enableGlobalSearch`, `enableAutoDeposit`, `enableCraftFromChests` | true | | feature switches |
| `showButtons` | true | | show the buttons in container screens |
| `highlightSeconds` | 10 | 1-120 | how long an outline stays |
| `highlightColor` | `#FFC83D` | `#RRGGBB` | outline colour |
| `excludedBlocks` | `[]` | block ids | containers never scanned, e.g. `["minecraft:barrel"]` |
| `sortMode` | `category` | `category`, `name`, `count`, `id` | |
| `lockedSlots` | `[]` | 9-35 | locked inventory slots (saved by the lock key) |

An invalid file is reported in chat with the line number. The previous values stay active.

## Building

```sh
./gradlew build          # both jars + unit tests
```

Jars: `fabric/build/libs/stashwise-fabric-26.3-1.0.0.jar`, `neoforge/build/libs/stashwise-neoforge-26.3-1.0.0.jar`.
Requires JDK 25 (the Gradle toolchain downloads one if missing).

## Tests

* Unit tests (`common/src/test`): click planner for sorting (including a 500-case randomized check against a
  model of vanilla click behaviour), matching, sort order, the TOML reader. `./gradlew :common:test`.
* End-to-end client test (`fabric/src/gametest`): starts the real game. In singleplayer it runs search, sort,
  deposit/take, lock + deposit to nearby chests, global search, the wall outline, craft from chests and the
  config screen. It then joins a dedicated server without the mod and checks sorting plus the greyed-out
  global features. Screenshots go to `fabric/build/run/clientGameTest/screenshots/`.

  ```sh
  ./gradlew :fabric:runClientGameTest
  # headless Linux:
  Xvfb :77 -screen 0 1920x1080x24 +extension GLX +render &
  DISPLAY=:77 SDL_VIDEO_FORCE_EGL=1 ./gradlew :fabric:runClientGameTest
  ```
* The same scenarios on NeoForge (`neoforge/src/clientTest`, a dev-only mod that drives the game itself):
  `./gradlew :neoforge:runClientTest` (headless: same `DISPLAY`/`SDL_VIDEO_FORCE_EGL` as above). Screenshots go to
  `neoforge/build/run/clientTest/screenshots/`.
* Manual test plan: [docs/test-plan.md](docs/test-plan.md).

## Licence

MIT, see [LICENSE](LICENSE).
