---
navigation:
  title: Power Laser
  parent: photoelectric/photoelectric_effect.md
  position: 40
  icon: qmech:power_laser
item_ids:
  - qmech:power_laser
---

# The Power Laser

<BlockImage id="qmech:power_laser" scale="4" />

The Power Laser sends FE across a gap to a [Photonic Generator](photonic_generator.md) as a beam of light. It loses a
fair bit on the way, so if efficiency matters, use a cable instead.

See also: [Solar cells and laser power](../theory/solar.md)

<ResearchLocked research="qmech:wave_particle_duality">

## Using it

Point the laser at the front of a Photonic Generator up to 32 blocks away, in a straight horizontal line. The beam goes
through air and glass. Anything else stops it, including beamline parts. The laser's panel tells you whether the beam
reaches a generator, or where it's being blocked.

The laser draws as much FE as it's given, up to 80 FE per tick, and sends half of that out as light. At full power
that's 40 FE per tick. Feed it less and it just runs at a lower level, so a
[Basic Generator](../getting_started/basic_generator.md)'s 40 FE per tick turns into 20 FE per tick of light. Below
8 FE per tick it doesn't lase at all, and the FE it draws only heats it up.

The generator's cells turn part of that light back into FE. They're the same two cell slots that catch sunlight on
top, so a generator can run on sunlight and a beam at the same time, or on the beam alone underground and at night.

You can set the wavelength with the arrows, anywhere from 400 to 700 nm. With a single cell in the generator, at full
power:

| Laser | Selenium cell | Silicon cell |
|---|---|---|
| 630 nm | 39.6 FE/t | 22.8 FE/t |
| 640 nm | nothing | 23.1 FE/t |
| 700 nm | nothing | 25.3 FE/t |

At lower power all of these scale down with the draw. The best you can get back from 80 FE/t is 39.6 FE/t, with a
selenium cell and the laser at 630 nm.

With two cells stacked, the whole beam goes to the first cell whose band gap it clears. With selenium over silicon,
for example, a 640 nm beam passes straight through the selenium and the silicon takes all of it.

## Automation

Feed it 8–80 FE/t through an energy input, and use redstone control to switch the beam on and off. Connect the
receiving generator's energy output to whatever machines are on the other side of the gap.

## Recipe

<RecipeFor id="qmech:power_laser" />

</ResearchLocked>
