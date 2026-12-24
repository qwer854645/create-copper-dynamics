# Create: Copper Dynamics 0.7.2

Changes since 0.7.1. For Minecraft 1.21.1 / NeoForge / Create 6.0.10.

## Bug Fixes

- Fixed an accidentally retained experimental manual packaging filter on the Fluid Packager. Removed fluid-item right-click filter selection, empty-handed sneak-click clearing, and their tooltip/message text. This was leftover test functionality, not an intended feature removal.
- The legacy `FluidFilter` test field is no longer read or written, preventing an invisible filter from blocking packaging. Redstone-triggered packaging selects available fluid; logistics requests still select the fluid specified by the order.
- Fixed the Fluid Repackager's animated bottom tray still using its old texture after the artwork update.
- Fixed missing Fluid Repackager particle textures that produced purple-and-black breaking particles, including horizontal, vertical, and powered variants.

## Models and Recipes

- Updated the Fluid Repackager's block, vertical, and item models and accompanying textures. New textures use an isolated directory so the Fluid Packager's shared artwork is not overwritten. Native moving-part animation logic is retained.
- The Fluid Basin is now crafted **shapelessly from a Create Fluid Tank and a regular Basin**, producing one Fluid Basin. Fluid pipes and copper sheets are no longer required.

## Mod Compatibility

- Verified Pipes n Physics 3.4.0 and updated the compile dependency baseline to 3.4.0 while retaining support for 3.3.0.
- The optional PnP dependency now allows **3.3 and later, with no upper version bound**. Only 3.3.0 and 3.4.0 have been verified; allowing later releases to load is not a guarantee of API or behavior compatibility.
- Create's native pipe transport remains in use when PnP is absent.

## Tooltip Cleanup

- Removed obsolete Pipetting Arm instructions for a nonexistent base filter slot and manual transfer/filling mode switch.
- Aligned vault text with access through all exterior faces and removed overly broad claims from Basin and Repackager descriptions.
- Removed redundant basic right-click tutorials from the vault, creative delivery tank, both fluid hatches, and basic faucet, reducing Ctrl control hints. Special mode changes and destructive sneak-disposal warnings remain.
- Added a Shift description for the Turning Smart Fluid Pipe: “A right-angled Smart Fluid Pipe.”
- Added a Portable Fluid Pump note: “Pumps faster when operated manually.”
- Updated Chinese and English text together. W-to-Ponder, kinetic statistics, and the described equipment controls are unaffected by tooltip trimming.

## Saves and Validation

- Block, item, and fluid registry IDs are unchanged. Existing equipment and items require no migration for this update; only the obsolete experimental filter field is retired.
- Compatibility regressions passed with PnP 3.4.0, PnP 3.3.0, and without PnP. The 3.4.0 verification explicitly asserted the loaded version and enabled physics engine.
- Base and CCB-present regressions passed after filter removal, including a new check that legacy filter data cannot restrict redstone packaging.
- The latest client session saved and exited normally, with no model-loading or recipe-parsing errors found. This is not exhaustive visual acceptance of every rendering state.
- The reported black container-facing surface/package transfer animation has not been confirmed and resolved as a defect; it is not listed as fixed in this release.
- Development source-set isolation and release JAR checks from 0.7.1 remain in place. Tests, probes, and fixtures are not distributed. Existing boundaries for CCB and other optional integrations still apply.
