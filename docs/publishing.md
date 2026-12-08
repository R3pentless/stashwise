# Publishing checklist (Modrinth)

1. ⬜ Run both client tests (`:fabric:runClientGameTest`, `:neoforge:runClientTest`) and the manual checklist in [test-plan.md](test-plan.md).
2. ⬜ `./gradlew clean build`; jars in `fabric/build/libs` and `neoforge/build/libs` (do not upload `-sources` jars).
3. ⬜ Create the project: name **Stashwise**, slug `stashwise`, summary from [modrinth-en.md](modrinth-en.md), licence MIT,
   client side *required*, server side *unsupported*.
4. ⬜ Icon: `art/icon.png` (512×512). Gallery: `art/banner.png` as the featured image, then `art/screenshots/01-06`.
   Upload the banner first and paste its CDN link into the description.
5. ⬜ Description: [modrinth-en.md](modrinth-en.md) (optionally the Polish text from [modrinth-pl.md](modrinth-pl.md) below it).
6. ⬜ Links: source and issues → GitHub repo (make it public first, or leave the links empty).
7. ⬜ Version, upload twice (one per loader):
   - Fabric: name `Stashwise 1.0.0 (Fabric)`, number `1.0.0+26.3`, loader Fabric, game 26.3, release,
     dependencies: Fabric API (required), Mod Menu (optional).
   - NeoForge: name `Stashwise 1.0.0 (NeoForge)`, number `1.0.0+26.3`, loader NeoForge, game 26.3, release, no dependencies.
   - Changelog: the 1.0.0 section of [CHANGELOG.md](../CHANGELOG.md).
8. ⬜ Submit for review. Modrinth reviews new projects manually, usually within a few days.
9. ⬜ After approval: install from Modrinth in a clean launcher profile for each loader and open a world.
10. ⬜ Tag the commit `v1.0.0+26.3` and create a GitHub release with the same jars.
