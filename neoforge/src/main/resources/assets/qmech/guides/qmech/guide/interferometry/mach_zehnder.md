---
navigation:
  title: "Polarization Control: Mach–Zehnder"
  parent: interferometry/interferometers.md
  position: 5
  icon: qmech:beam_splitter
---

# Polarization Control: Mach–Zehnder

Polarization Control unlocks the [Polarizer](polarizer.md) and the [Wave Plate](wave_plate.md). The experiment for it
is the **Mach–Zehnder experiment**, where one detector stays completely dark while the other gets the whole beam.

See also: [The Mach–Zehnder interferometer](../theory/interferometers.md)

<ResearchLocked research="qmech:matter_waves">

## The run

1. Build the square from the [Interferometers](interferometers.md) page with the Phase Shifter at 0°, and power the
   laser.
2. Open the southern [Single-Photon Detector](single_photon_detector.md). The number of photons sent goes up by one
   every tick, while its hits stay at zero.
3. After 500 photons, which takes about 25 seconds, the checklist says the run passes. Press **Record**.
4. Analyse the Research Data at your Research Station to complete Polarization Control.

If you then turn the Phase Shifter to 180°, a new run starts and the eastern detector goes dark instead. Half a turn
of phase on one arm swaps the two outputs. A dark port at either output counts for the research.

With the new optics you can go on to [Path Erasure](quantum_eraser.md).

</ResearchLocked>
