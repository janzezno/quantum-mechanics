---
navigation:
  title: Power Laser
  parent: photoelectric/photoelectric_effect.md
  position: 40
  icon: qmech:power_laser
item_ids:
  - qmech:power_laser
---

# Power Laser

<BlockImage id="qmech:power_laser" scale="4" />

Send FE across a gap to a [Photonic Generator](photonic_generator.md). Use a cable when efficiency matters.

[Theory · Solar cells and laser power](../theory/solar.md)

<ResearchLocked research="qmech:wave_particle_duality">

## Using it

**Automation** — Feed 8–80 FE/t through an energy input and switch the beam with redstone control.
Connect the receiving generator's energy output to the machines across the gap.

Face the laser at the front of a Photonic Generator, up to 32 blocks away, in a straight horizontal line. The beam
crosses air and glass; anything else stops it, beamline parts included. The laser's panel says whether the beam
reaches a generator, or where it stops.

The laser draws up to 80 FE per tick, as much as it is given, and sends half of it out as light: 40 FE per tick at
full power. Fed less, it runs steadily at less: a [Basic Generator](../getting_started/basic_generator.md)'s 40 FE per
tick makes 20 FE per tick of light. Below 8 FE per tick it doesn't lase at all, and the FE it draws only warms it. The
table below is at full power; at part power every number scales down with the draw. The generator's
cells turn part of that light back into FE, through the same two cell slots that take the sunlight on its top, so a
generator can run on sunlight and a beam at once, or on the beam alone underground and at night.

Set the wavelength with the arrows, from 400 to 700 nm. With one cell in the generator:

| Laser | Selenium cell | Silicon cell |
|---|---|---|
| 630 nm | 39.6 FE/t | 22.8 FE/t |
| 640 nm | nothing | 23.1 FE/t |
| 700 nm | nothing | 25.3 FE/t |

So 80 FE/t in comes back as at most 39.6 FE/t: selenium with the laser at 630 nm. In a stack the beam goes wholly to
the first cell whose band gap it clears, so with selenium over silicon a 640 nm beam passes the selenium and the
silicon takes it all.

<RecipeFor id="qmech:power_laser" />

</ResearchLocked>
