---
navigation:
  title: "Beam Control: Electron Double Slit"
  position: 60
  icon: qmech:electron_gun
---

# Beam Control: Electron Double Slit

Unlock atom beams and interferometers with the **electron double-slit experiment**. Look for the fringes
predicted by de Broglie's matter waves.

[Theory · Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:wave_particle_duality">

## The setup

Build the [double-slit](../double_slit/double_slit.md) beamline again, with an [Electron Gun](electron_gun.md) in place
of the laser, and no Which-Path Detector.

An electron's wavelength is thousands of times shorter than light's: 0.17 nm at the gun's 50 eV. Slits made for light
give fringes far too fine to see, so set the Slit Plate to two slits 10 nm wide and 30 nm apart. Keep the screen 8
blocks behind the slits. The fringes are then 4.6 cm apart.

## The run

Leave the gun at 50 eV. After 500 hits, record the run once its checklist says it passes, and analyse it at your
Research Station.

Choose [Qubit Control](../spin/stern_gerlach.md) for the scanner or
[Polarization Control](../interferometry/mach_zehnder.md) for optics. You can do both in either order.

</ResearchLocked>
