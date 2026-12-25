---
navigation:
  title: Stern–Gerlach Magnet
  parent: spin/stern_gerlach.md
  position: 20
  icon: qmech:stern_gerlach_magnet
item_ids:
  - qmech:stern_gerlach_magnet
---

# The Stern–Gerlach Magnet

<BlockImage id="qmech:stern_gerlach_magnet" scale="4" />

The Stern–Gerlach Magnet splits an atom beam in two, or filters out one spin direction.

See also: [Spin and the Stern–Gerlach experiment](../theory/spin.md)

<ResearchLocked research="qmech:matter_waves">

Place it in the beam so its gap runs along the beam, facing either toward the oven or away from it. It doesn't need
power.

## Settings

- **Angle** is the direction of the field across the beam, as seen from the oven. It goes from 0° to 165° in steps of
  15°. 0° is vertical (z) and 90° is horizontal (x), pointing to the right.
- **Passes** can be spin up, spin down or both beams. A magnet that passes only one beam works as a filter and stops
  the atoms in the other. The last magnet before a Spin Detector should pass both beams, so the detector gets its two
  spots.

Keep in mind that a magnet measures the atoms even when it lets both beams through. If you put two magnets in a row,
the second one sees atoms whose spin the first has already set.

Like the other parts in the middle of a beamline, it runs without FE. The beam is switched at the
[source](../beamline/beamlines.md).

## Recipe

<RecipeFor id="qmech:stern_gerlach_magnet" />

</ResearchLocked>
