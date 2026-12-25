---
navigation:
  title: Laser Emitter
  parent: double_slit/double_slit.md
  position: 10
  icon: qmech:laser_emitter
item_ids:
  - qmech:laser_emitter
---

# The Laser Emitter

<BlockImage id="qmech:laser_emitter" scale="4" />

The Laser Emitter fires single photons, either through a Slit Plate or into an
[interferometer](../interferometry/interferometers.md).

See also: [Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:photoelectric_effect">

It fires one photon per tick out of its front and uses 20 FE per tick.

## Settings

- **Wavelength** goes from 400 to 700 nm in steps of 10 nm. The screen also shows the energy of each photon. Longer
  wavelengths spread the fringes further apart.
- **Status** shows whether the beam reaches a Detection Screen through a Slit Plate, and how far behind the slits the
  screen is. When it's feeding an [interferometer](../interferometry/interferometers.md), it checks every output.

## Automation

Connect FE to an energy input and use redstone control to switch the beam. It doesn't need any items.

## Recipe

<RecipeFor id="qmech:laser_emitter" />

</ResearchLocked>
