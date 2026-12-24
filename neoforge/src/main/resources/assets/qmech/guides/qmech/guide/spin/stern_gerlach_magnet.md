---
navigation:
  title: Stern–Gerlach Magnet
  parent: spin/stern_gerlach.md
  position: 20
  icon: qmech:stern_gerlach_magnet
item_ids:
  - qmech:stern_gerlach_magnet
---

# Stern–Gerlach Magnet

<BlockImage id="qmech:stern_gerlach_magnet" scale="4" />

Split an atom beam into two or filter out one spin direction.

[Theory · Spin and the Stern–Gerlach experiment](../theory/spin.md)

<ResearchLocked research="qmech:matter_waves">

Place it in the beam with its gap along the beam: facing the oven or away from it. It needs no power.

- **Angle:** the field's direction across the beam, as seen from the oven, from 0° to 165° in steps of 15°. 0° is
  vertical (z), 90° is horizontal (x), pointing to the right.
- **Passes:** spin up, spin down or both beams. A magnet that passes one beam is a filter: it stops the atoms of the
  other. The last magnet before a Spin Detector passes both beams, so the detector sees its two spots.

A magnet measures even when it passes both beams. Put two magnets one after the other, and the second sees atoms whose
spin the first has already set.

This part runs without FE. Switch the beam at the [source](../beamline/beamlines.md).

<RecipeFor id="qmech:stern_gerlach_magnet" />

</ResearchLocked>
