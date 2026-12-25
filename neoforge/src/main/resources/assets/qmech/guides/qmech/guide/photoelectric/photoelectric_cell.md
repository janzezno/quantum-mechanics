---
navigation:
  title: Photoelectric Cell
  parent: photoelectric/photoelectric_effect.md
  position: 20
  icon: qmech:photoelectric_cell
item_ids:
  - qmech:photoelectric_cell
---

# The Photoelectric Cell

<BlockImage id="qmech:photoelectric_cell" scale="4" />

The Photoelectric Cell is the detector for the [Photonic Power](photoelectric_effect.md) experiment. Point it at a
[Light Source](light_source.md) and it collects the data you need. It doesn't use any FE.

## The GUI

- **Light** is the filter and intensity of the light reaching the cell.
- **Photons and electrons** count how many photons have arrived during this run and how many electrons the
  electrometer has collected.
- **Electrometer** is the voltage built up by the collected electrons. It climbs toward the stopping voltage and then
  levels off.
- **Discharge** empties the electrometer and starts a new run.
- **Record** gives you the run as Research Data.
- The **checklist** shows which Photonic Power results count.

A run keeps going until the light changes. It survives the chunk unloading and picks up where it left off, but breaking
the cell ends it. The cell counts the whole time the lamp is on, so press **Record** by hand before you change the
lamp's settings.

Once you've finished the experiment, the cell goes into the recipe for the [Photonic
Generator](photonic_generator.md), which is a photoelectric cell built to make power.

## Recipe

<RecipeFor id="qmech:photoelectric_cell" />

See also: [The photoelectric effect](../theory/photoelectric.md)
