---
navigation:
  title: Slit Plate
  parent: double_slit/double_slit.md
  position: 20
  icon: qmech:slit_plate
item_ids:
  - qmech:slit_plate
---

# The Slit Plate

<BlockImage id="qmech:slit_plate" scale="4" />

The Slit Plate is a niobium plate with one or two slits cut into it.

See also: [Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:photoelectric_effect">

## Settings

- **Slits**: one or two.
- **Width**: 10 nm to 100 µm.
- **Separation**: 20 nm to 1 mm, measured from the middle of one slit to the middle of the other. It's always kept
  larger than the width, so the slits can't overlap.

Light needs slits a few micrometres wide, while electrons need them a few nanometres wide. A beam can only go through
one Slit Plate, and it has to lie along the beam.

Narrower slits spread the pattern out wider, and slits that are further apart pack the fringes closer together. The
screen's columns are 7.8 mm wide, so fringes that are only a few columns apart blur into each other. The Quantum
Analyzer will tell you when that happens and what to change.

Like the other parts in the middle of a beamline, it runs without FE. The beam is switched at the
[source](../beamline/beamlines.md).

Once you've finished with double slits, the plate goes into the recipe for the [Stern–Gerlach
Magnet](../spin/stern_gerlach_magnet.md).

## Recipe

<RecipeFor id="qmech:slit_plate" />

</ResearchLocked>
