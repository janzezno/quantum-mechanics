---
navigation:
  title: Electron Gun
  parent: matter_waves/matter_waves.md
  position: 10
  icon: qmech:electron_gun
item_ids:
  - qmech:electron_gun
---

# Electron Gun

<BlockImage id="qmech:electron_gun" scale="4" />

Replace the Laser Emitter with an electron beam for [Beam Control](matter_waves.md).

[Theory · Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:wave_particle_duality">

- **Energy:** 10 eV to 10 keV. The screen also shows the electrons' wavelength.
- **Status:** whether the beam reaches a Detection Screen through a Slit Plate, and how far behind the slits the screen
  is.

It fires one electron per tick out of its front and needs 40 FE per tick.

**Automation** — Connect FE through an energy input and use redstone control to switch the beam.
The source needs no item feed.

<RecipeFor id="qmech:electron_gun" />

</ResearchLocked>
