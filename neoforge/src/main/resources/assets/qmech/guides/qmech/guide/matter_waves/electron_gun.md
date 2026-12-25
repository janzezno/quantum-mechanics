---
navigation:
  title: Electron Gun
  parent: matter_waves/matter_waves.md
  position: 10
  icon: qmech:electron_gun
item_ids:
  - qmech:electron_gun
---

# The Electron Gun

<BlockImage id="qmech:electron_gun" scale="4" />

The Electron Gun takes the place of the Laser Emitter when you want an electron beam instead of light, which is what
[Beam Control](matter_waves.md) asks for.

See also: [Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:wave_particle_duality">

It fires one electron per tick out of its front and uses 40 FE per tick.

## Settings

- **Energy** goes from 10 eV to 10 keV. The screen also shows the electrons' wavelength.
- **Status** shows whether the beam reaches a Detection Screen through a Slit Plate, and how far behind the slits the
  screen is.

## Automation

Connect FE to an energy input and use redstone control to switch the beam. It doesn't need any items.

Once you've finished the experiment, the gun goes into the recipe for the [Atom Oven](../spin/atom_oven.md).

## Recipe

<RecipeFor id="qmech:electron_gun" />

</ResearchLocked>
