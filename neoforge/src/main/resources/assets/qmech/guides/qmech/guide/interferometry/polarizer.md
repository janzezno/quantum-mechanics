---
navigation:
  title: Polarizer
  parent: interferometry/interferometers.md
  position: 50
  icon: qmech:polarizer
item_ids:
  - qmech:polarizer
---

# Polarizer

<BlockImage id="qmech:polarizer" scale="4" />

Filter the beam by polarization. Use one on each output for [Path Erasure](quantum_eraser.md).

[Theory · Polarization and the quantum eraser](../theory/polarization.md)

<ResearchLocked research="qmech:mach_zehnder">

The laser's light is polarized vertically. Face the polarizer along the beam, then open it and step its axis from 0° to
165° in steps of 15°. The angle is read looking at its front, clockwise from straight up. From behind, the same axis
looks mirrored, so a polarizer turned around at 45° passes what one facing forward would pass at 135°.

Photons it absorbs count as absorbed at every detector of the laser.

This part runs without FE. Switch the beam at the [source](../beamline/beamlines.md).

<RecipeFor id="qmech:polarizer" />

</ResearchLocked>
