# Create: Copper Dynamics 0.7.1

Changes since 0.7.0. For Minecraft 1.21.1 / NeoForge / Create 6.0.10.

This is an asset and project maintenance update. It adds no gameplay features and does not change device throughput or recipes.

## Assets and Naming

- Renamed the Smart Item Drain's temporary `aaa` texture directory to `smart_item_drain` and updated model and particle references. Texture contents are unchanged.
- Renamed the Flow Meter's Ponder template from `aaa.nbt` to `flow_meter.nbt`, updating scene registration and imported scene references.
- Removed 12 model files and 23 textures verified to be unused, including an obsolete combined Buffer Pump model, old manual pump parts, unused gauge models, and helper textures superseded by the supplied lava grate model.
- Moved fluid texture provenance metadata from `SOURCE.json` inside the texture directory to `META-INF/ccd-fluid-texture-provenance.json`, retaining its source information.
- Dynamically referenced assets, active state variants, and third-party license files are retained. This cleanup is not a claim of an exhaustive audit of every asset.

## Project Structure and Documentation

- Grouped CCB-specific repacking helpers under `compat/ccb` and their Mixins under `mixin/ccb`, and renamed an internal class to reflect its current purpose.
- Moved GameTests, client validation probes, and performance instrumentation out of `src/main` into the dedicated `src/devTest` source set.
- Development runs load tests through the separate `ccd_tests` module. Release builds compile and package only main sources; the test module, instrumentation Mixins, and test templates are not distributed.
- Added `verifyReleaseIsolation`, which fails the build if specified development tests, probes, or fixtures enter the release JAR. `build` does not automatically run GameTests.
- Updated outdated README descriptions of the version, vault ports, and irrigation system, and documented CCB compatibility boundaries and the new test layout.

## Save and Behavior Compatibility

- Block, item, and fluid registry IDs, serialized save keys, configuration keys, and recipe IDs are unchanged.
- Asset renames only affect model texture references and internal Ponder templates. Existing placed blocks and items require no save migration for these changes.
- CCB behavior remains as in the final 0.7.0 build: ordinary mixed orders can be repacked when Fluid Logistics is absent; mixed crafting orders retain their original fragments and context. No joint three-resource autocrafting planner is added.
- The optional-mod combination and visual verification limitations documented for 0.7.0 still apply. This update does not claim to resolve the three-mod coexistence issues.

## Validation

- After test isolation, both the CCB-present and CCB-absent environments passed 413 regression checks. CCB-specific checks are conditionally skipped when CCB is absent.
- Confirmed that the migration made no gameplay implementation changes, left registration/configuration declarations unchanged, and preserved the production Mixin set previously produced by filtering out development Mixins during packaging.
- The most recent additional regression run passed 413 checks. No new client visual acceptance run was performed for this maintenance update.
- Release verification checks the version, resource JSON, and development-file isolation. Local uncommitted test changes are not distributed as product changes.

Note: 0.7.0 was rebuilt locally several times. Some cleanup may already be present in a later 0.7.0 JAR; 0.7.1 consolidates these maintenance changes into a separate version.
