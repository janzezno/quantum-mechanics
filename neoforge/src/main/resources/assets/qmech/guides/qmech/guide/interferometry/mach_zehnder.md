---
navigation:
  title: "Polarization Control: Mach–Zehnder"
  parent: interferometry/interferometers.md
  position: 5
  icon: qmech:beam_splitter
---

# Polarization Control: Mach–Zehnder

Unlock the [Polarizer](polarizer.md) and [Wave Plate](wave_plate.md). In the **Mach–Zehnder experiment**,
keep one detector dark while the other receives the entire beam.

[Theory · The Mach–Zehnder interferometer](../theory/interferometers.md)

<ResearchLocked research="qmech:matter_waves">

## The run

1. Build the square on the [Interferometers](interferometers.md) page, with the Phase Shifter at 0°, and power the
   laser.
2. Open the southern [Single-Photon Detector](single_photon_detector.md). Photons sent climb by one a tick while its
   hits stay at zero.
3. After 500 photons, which takes about 25 seconds, the checklist says the run passes. Press **Record**.
4. Analyse the Research Data at your Research Station to complete Polarization Control.

Then turn the Phase Shifter to 180°. A new run starts, and now the eastern detector stays dark: half a turn of phase on
one arm swaps the outputs. A dark port at either output counts.

Use your new optics to try [Path Erasure](quantum_eraser.md).

</ResearchLocked>
