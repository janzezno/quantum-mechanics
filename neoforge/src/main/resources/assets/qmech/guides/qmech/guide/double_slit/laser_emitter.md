---
navigation:
  title: Laser Emitter
  parent: double_slit/double_slit.md
  position: 10
  icon: qmech:laser_emitter
item_ids:
  - qmech:laser_emitter
---

# Laser Emitter

<BlockImage id="qmech:laser_emitter" scale="4" />

Send single photons through a Slit Plate or feed an [interferometer](../interferometry/interferometers.md).

[Theory · Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:photoelectric_effect">

- **Wavelength:** 400 to 700 nm, in steps of 10 nm. The screen also shows each photon's energy.
- **Status:** whether the beam reaches a Detection Screen through a Slit Plate, and how far behind the slits the screen
  is. On an [interferometer](../interferometry/interferometers.md) it checks every output.

It fires one photon per tick out of its front and needs 20 FE per tick. Longer wavelengths spread the fringes further
apart.

**Automation** — Connect FE through an energy input and use redstone control to switch the beam.
The source needs no item feed.

<RecipeFor id="qmech:laser_emitter" />

</ResearchLocked>
