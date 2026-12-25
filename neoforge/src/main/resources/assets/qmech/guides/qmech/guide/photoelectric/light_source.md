---
navigation:
  title: Light Source
  parent: photoelectric/photoelectric_effect.md
  position: 10
  icon: qmech:light_source
item_ids:
  - qmech:light_source
---

# The Light Source

<BlockImage id="qmech:light_source" scale="4" p:active="true" />

The Light Source is a lamp you point at a [Photoelectric Cell](photoelectric_cell.md) for the
[Photonic Power](photoelectric_effect.md) experiment. It uses 10 FE/t, and its light travels through up to 32 blocks
of air or glass.

## Settings

- **Filter** can be none, yellow (578 nm), green (546 nm), blue (436 nm), violet (405 nm) or ultraviolet (365 nm).
- **Intensity** goes from 10 % to 100 %, which is 10 to 100 photons per tick.
- **Status** shows whether the light reaches a [Photoelectric Cell](photoelectric_cell.md), and how far away it is.

The lamp can be switched on and off with redstone control. The filter and intensity have to be set by hand.

Once you've finished the experiment, the lamp goes into the recipe for the [Laser
Emitter](../double_slit/laser_emitter.md).

## Recipe

<RecipeFor id="qmech:light_source" />

See also: [The photoelectric effect](../theory/photoelectric.md)
