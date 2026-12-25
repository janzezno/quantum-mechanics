---
navigation:
  title: "Beam Control: Electron Double Slit"
  position: 60
  icon: qmech:electron_gun
---

# Beam Control: Electron Double Slit

Beam Control unlocks atom beams and interferometers. You get it from the **electron double-slit experiment**, which
looks for the fringes de Broglie predicted for matter waves.

See also: [Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:wave_particle_duality">

## The setup

Build the same beamline as for the [double slit](../double_slit/double_slit.md), but with an
[Electron Gun](electron_gun.md) instead of the laser and without the Which-Path Detector.

An electron's wavelength is thousands of times shorter than light's, only 0.17 nm at the gun's 50 eV. With slits made
for light the fringes would be far too fine to see, so set the Slit Plate to two slits 10 nm wide and 30 nm apart.
Keep the screen 8 blocks behind the slits, and the fringes come out 4.6 cm apart.

## The run

Leave the gun at 50 eV. After 500 hits, record the run once the checklist says it passes, and analyse it at your
Research Station.

From here you can go for [Qubit Control](../spin/stern_gerlach.md), which leads to the scanner, or
[Polarization Control](../interferometry/mach_zehnder.md) for optics. You can do both, in either order.

</ResearchLocked>
