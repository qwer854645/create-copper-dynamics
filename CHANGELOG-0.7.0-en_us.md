# Create: Copper Dynamics 0.7.0

Changes since 0.6.1. For Minecraft 1.21.1 / NeoForge / Create 6.0.10.

## New Content

### Smart Item Drain
- Added a multi-fluid Item Drain with three independent 2,000 mB tanks, for 6,000 mB total storage.
- Its fluid filter selects the fluid produced by item emptying. Items pass through unchanged if they do not match or no individual tank can hold the full output. No waiting or partial emptying.
- Fluid components are respected when selecting storage. Stored fluids are displayed side by side, like a Basin.
- Held containers can be emptied into the drain. Empty buckets cannot withdraw fluid manually. Pipes can extract, but cannot insert.
- Crafted vertically from a brass sheet, an Item Drain, and a sturdy sheet; electron tubes are no longer required.

### Atomizing Irrigator and Nutrient Solution
- Added an irrigator attachment for the Fluid Atomizer outlet. Supports all six directions and has no independent tank or fluid ports.
- Covers a full cuboid, up to 15×15×9 by default, scaled by RPM. Dimensions are configurable; even values round up to an odd number.
- Engineer's Goggles display a single light-blue outline. Fluid-colored particles and quiet spray sounds indicate operation.
- Water maintains farmland moisture, extinguishes fire, and damages water-sensitive entities. Milk immediately removes milk-curable effects. Potion effects are refreshed while entities remain covered.
- Added Nutrient Solution. It applies native bone meal behavior to eligible plants approximately every five seconds under an irrigator, or every ten seconds in ordinary atomizer airflow. Grass blocks, moss blocks, and moss carpets are excluded by default.
- The irrigator does not process items. It retains entity interactions such as lava ignition, powder-snow freezing, and the selected fan processing type's entity effects.
- Uses the atomizer's consumption settings. Consumption is time-based, not multiplied by target count, and continues without targets.
- Added datapack `ccd:irrigation` block rules for bone meal, extinguishing, ignition, and block transformation. Entity rules continue to use `ccd:atomizing`.
- Does not harvest, replant, calm bees, or fill cauldrons.

## Fluid Equipment Changes

- Updated the Infinite Fluid Vault with a six-sided glass model. All exterior faces support fluid insertion and extraction, including handheld container interaction in survival and creative modes.
- Updated vault outlines, collisions, and fluid rendering bounds. Added the visible fluid bottom face and fixed shell fluid-port detection in client render regions.
- Replaced the vault recipe with solid 9×9 mechanical crafting: nine Smart Fluid Tanks, 24 sturdy sheets, 24 brass ingots, and 24 fluid pipes. Removed the obsolete intermediate item.
- Added a single-item shapeless vault clearing recipe that resets stored fluid and bottomless-supply activation.
- Increased the Fluid Transmitter's default transfer amount from 250 to 1,000 mB per operation. Added the server setting `fluidTransmitter.transferAmount`. Timing still follows Create's default extraction interval; chaining transmitters does not multiply throughput.
- Increased the basic faucet's automatic transfer interval from 20 to 25 ticks. It still transfers up to 1,000 mB per operation, averaging up to 800 mB/s at 20 TPS. Smart Faucet timing is unchanged.
- Fluid Hatches are now crafted shapelessly from an Item Hatch and a copper sheet, without a fluid pipe.
- Simplified Smart Fluid Tank recipes and adjusted Omni Pump ingredients. Consult the in-game recipe viewer for layouts.

## Models, Rendering, and Interaction

- Updated models or materials for the Buffer Pump, Turning Smart Fluid Pipe filter housing, Infinite Fluid Vault, sink, lava grate, both faucets, and Mechanical Pipetting Arm.
- Synchronized the arm's placed base, rotating gear, and lower joint with the supplied item artwork while retaining native joint animation. Both standard and Flywheel rendering use the corresponding components.
- Added native container connector rendering to the underside of both collection grates, both transmitter ends, faucet inlets, flow meter ports, and Turning Smart Fluid Pipe openings.
- Fixed the base/dial relationship of vertically installed flow meters. Adjacent pipes now connect only along the meter's actual flow axis.
- Matched Omni Pump interaction ray shapes to the visible outline to reduce wrench face-selection discrepancies.
- Matched faucet shapes to their handles, spouts, and smart filter panel. Added model-fitting outline, collision, and interaction shapes for the Three-Way Valve.
- Adjusted the Buffer Pump's shape and corrected unintended redstone conduction through several hollow devices.
- Updated equipment material sounds, fixed particle textures and filter highlights, and shortened selected tooltips.
- Removed verified unused legacy textures, study models, and standalone sprinkler remnants. A follow-up reference audit removed another 12 obsolete model files and 23 unreferenced textures, and standardized the Smart Item Drain texture directory and Flow Meter Ponder template name. Dynamically referenced resources and active state variants remain; this is not a claim of an exhaustive audit of every asset. The Atomizing Irrigator is the retained irrigation device.

## Mod Compatibility

- **Factory Controller 1.3:** integrated CCD fluid keys, fluid gauges, mB quantities, stock dispatch, and request promises. Added mixed-panel schematic/blueprint persistence support and resolved an unpacking fallback conflict.
- **Deployer 1.3:** added fluid association compatibility.
- **Extra Gauges 2.4:** added fluid overflow gauge sampling, capacity, and mB display support.
- **Sable 2.0.6:** transformed irrigator targets, occlusion checks, particles, and range outlines between moving spaces. Arbitrary tilts and cross-sublevel combinations have not been exhaustively verified.
- **Pipes n Physics 3.3:** registered the Smart Item Drain as a reservoir and verified extraction from all three tanks; retained existing turning-pipe and powered-device adapters.
- **CCB 0.2.1, without Fluid Logistics:** added a CCD fluid cargo bridge, including partial fluid delivery with exact remainders, fluid preservation after gas extraction, and gas forwarding after CCD fluid unloading. Manual opening preserves item, fluid, and gas cargo.
- **CCB ordinary mixed-order repacking:** both repackagers collect complete orders, retaining CCB's gas packing and ambient-pressure rules while CCD handles item/fluid suborders. Supports multiple fragments, persistent output queues, repacking the output again, and CCB's native unloading path.
- Mixed crafting orders retain their original fragments and crafting context rather than interpreting the other mod's virtual ingredients as physical items. Conflicting addresses/contexts, duplicate fragments, ambiguous fluid data, and exceeded limits are rejected.

## Compatibility Boundaries and Notes

- CCB integration does not add a new joint item/fluid/gas autocrafting planner. Mixed crafting orders use the preservation/forwarding behavior described above.
- Installing Fluid Logistics disables this replacement CCB fluid bridge. The three-mod test combination has a powder-snow identity mismatch and a dedicated-server panel test that loads a client-only class. That suite is not considered passing, and three-way package interoperability is not promised.
- Create Practical Additions 0.1.0-alpha.3 declares dependency ranges incompatible with CCD 0.7.0 / CCB 0.2.1. Use a compatible release or remove that addon.
- Earlier local regressions intermittently failed the irrigator lava-effect test and passed on retry; the cause has not been fully isolated.
- Some model, dynamic connector, and optional rendering combinations still require visual verification. Development tests, probes, and offline previews are excluded from the distributed JAR.

## Validation

- Final source passed 413 regression checks with CCB 0.2.1 installed and Fluid Logistics absent.
- The no-CCB environment also passed 413 checks, with CCB-specific checks conditionally skipped.
- Mixed-cargo checks cover both repackager blocks, incomplete-order rejection, item/fluid/gas conservation, address and crafting-context retention, output queue reloads, pressure-dependent capacities, and CCB's native unloading path.
- This rebuilt 0.7.0 includes the final mixed-cargo compatibility changes. Passing these tests does not imply exhaustive coverage of every mod combination or client visual.

Comparison baseline: Git commit `ca635bf` (0.6.1). This changelog describes final behavior, not intermediate experiments that were later reverted.
