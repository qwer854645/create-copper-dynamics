# Irrigation recipes

Atomizing Irrigators accept `ccd:irrigation` recipes in `data/<namespace>/recipe/`.
These apply to covered blocks only; they do not process dropped items or inventories.
Entity effects, damage and scripts continue to use existing `ccd:atomizing` recipes.

Example (optional datapack recipe; not shipped as a default conversion):

```json
{
  "type": "ccd:irrigation",
  "fluid": {"type": "neoforge:single", "fluid": "minecraft:water"},
  "target": "minecraft:dirt",
  "action": "transform",
  "interval": 100,
  "priority": 0,
  "result": {"Name": "minecraft:clay"},
  "copy_properties": []
}
```

- `fluid`: NeoForge fluid ingredient; component-aware ingredients can distinguish potion variants.
- `target`: block ID, or block tag ID when `target_tag` is `true`.
- `action`: `bonemeal`, `extinguish`, `ignite`, or `transform`.
- `interval`: continuous exposure in ticks (1–72000; default 100). Block checks occur about once per second, so short intervals are quantized to that cadence.
- `priority`: higher values first; recipe ID breaks ties. The first eligible matching rule owns a target.
- `result`: output block state for `transform`; required for an effective conversion.
- `copy_properties`: names of compatible state properties to copy from the target. Other properties use the result's declared/default values.

`bonemeal` calls the native bone-meal API and respects `ccd:fertilizer_excluded`, including grass and moss exclusions.
`extinguish` removes fire or clears a target's `lit` state; `ignite` sets its `lit` state.
Conversions involving block entities are skipped to avoid destroying machine inventories.

Rules share cooldowns between overlapping irrigators. Moving out of coverage, obstruction,
fluid changes, or stopping the irrigator clears its exposure progress. Fluid use remains
time-based and follows the backing atomizer's consumption settings; target count adds no charge.
Recipes are refreshed by normal datapack reload. Invalid recipe syntax is reported by the recipe loader.
