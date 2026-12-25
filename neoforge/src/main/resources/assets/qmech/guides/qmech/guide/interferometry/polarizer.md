---
navigation:
  title: Polarizer
  parent: interferometry/interferometers.md
  position: 50
  icon: qmech:polarizer
item_ids:
  - qmech:polarizer
---

# The Polarizer

<BlockImage id="qmech:polarizer" scale="4" />

The Polarizer filters a beam by its polarization. [Path Erasure](quantum_eraser.md) needs one on each output.

See also: [Polarization and the quantum eraser](../theory/polarization.md)

<ResearchLocked research="qmech:mach_zehnder">

The laser's light starts out vertically polarized. Place the polarizer along the beam, open it, and set its axis
anywhere from 0° to 165° in steps of 15°. The angle is measured looking at its front, clockwise from straight up.
Seen from behind, the same axis is mirrored, so a polarizer turned around and set to 45° passes the same light as a
forward-facing one at 135°.

Photons absorbed by a polarizer show up as absorbed on every detector of that laser.

Like the other parts in the middle of a beamline, it runs without FE. The beam is switched at the
[source](../beamline/beamlines.md).

## Recipe

<RecipeFor id="qmech:polarizer" />

</ResearchLocked>
