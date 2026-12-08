# Ideas for 1.1 and later

1. **Server support** (the main 1.1 item): an optional server jar plus a small network protocol. Global search,
   deposit to nearby chests and craft from chests then also work on servers. It needs server-side permission
   settings (radius caps, per-feature switches, op-only mode) and rate limits.
2. Admin commands on the server: `/stashwise reload` for server settings, a per-player feature toggle.
3. JEI / REI / EMI: exclusion zones so their side panels never overlap the search box; "find in nearby chests" from
   a recipe viewer's item list.
4. Favourite items and saved searches; `#tag` and `@mod` search prefixes.
5. Chest labels (client-side names) shown in global search results.
6. Container support beyond `ChestMenu`/`ShulkerBoxMenu` through a small API or tags (Iron Chests, Sophisticated Storage).
7. Sort the player inventory too (key in the inventory screen), respecting locked slots.
8. Quick restock: refill the hotbar from nearby chests (torches, food, blocks).
9. More languages (community translations via Crowdin or PRs).
10. Port to the next Minecraft version as soon as both loaders have stable builds.
