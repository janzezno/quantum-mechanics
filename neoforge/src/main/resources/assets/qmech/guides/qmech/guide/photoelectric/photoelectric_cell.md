---
navigation:
  title: Photoelectric Cell
  parent: photoelectric/photoelectric_effect.md
  position: 20
  icon: qmech:photoelectric_cell
item_ids:
  - qmech:photoelectric_cell
---

# Photoelectric Cell

<BlockImage id="qmech:photoelectric_cell" scale="4" />

Face the cell toward a [Light Source](light_source.md) to collect Research Data for
[Photonic Power](photoelectric_effect.md). It needs no FE.

**Automation** — The cell counts while the lamp runs. Press **Record** by hand before changing the lamp.

- **Light:** the filter and intensity of the light that reaches it.
- **Photons and electrons:** how many photons have arrived in this run, and how many electrons the electrometer has
  collected.
- **Electrometer:** the voltage the collected electrons have built up. It climbs toward the stopping voltage and settles
  there.
- **Discharge:** empties the electrometer and starts a new run.
- **Record:** gives you the run as Research Data.
- **Checklist:** which Photonic Power results count.

A run lasts until the light changes. It survives the chunk unloading and carries on where it left off, but breaking
the cell ends it.

<RecipeFor id="qmech:photoelectric_cell" />

[Theory · The photoelectric effect](../theory/photoelectric.md)
