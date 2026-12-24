---
navigation:
  title: "Path Erasure: Quantum Eraser"
  parent: interferometry/interferometers.md
  position: 6
  icon: qmech:polarizer
---

# Path Erasure: Quantum Eraser

Restore a dark output after marking one arm of the interferometer. The **quantum eraser** experiment
finishes this research branch. It adds no new recipes.

[Theory · Polarization and the quantum eraser](../theory/polarization.md)

<ResearchLocked research="qmech:mach_zehnder">

## The build

<GameScene zoom="1.5" interactive={true}>
  <Block id="qmech:basic_generator" x="0" y="0" z="0" />
  <Block id="qmech:laser_emitter" x="0" y="0" z="1" p:facing="east" />
  <Block id="qmech:beam_splitter" x="1" y="0" z="1" p:facing="north" />
  <Block id="qmech:phase_shifter" x="2" y="0" z="1" p:facing="west" />
  <Block id="qmech:wave_plate" x="3" y="0" z="1" p:facing="west" />
  <Block id="qmech:mirror" x="4" y="0" z="1" p:facing="north" />
  <Block id="qmech:mirror" x="1" y="0" z="4" p:facing="north" />
  <Block id="qmech:beam_splitter" x="4" y="0" z="4" p:facing="north" />
  <Block id="qmech:polarizer" x="5" y="0" z="4" p:facing="west" />
  <Block id="qmech:single_photon_detector" x="6" y="0" z="4" p:facing="west" />
  <Block id="qmech:polarizer" x="4" y="0" z="5" p:facing="north" />
  <Block id="qmech:single_photon_detector" x="4" y="0" z="6" p:facing="north" />
</GameScene>

1. Build the square on the [Interferometers](interferometers.md) page, with the Phase Shifter at 0°, but put each
   [Single-Photon Detector](single_photon_detector.md) two blocks from the second splitter instead of one, still facing
   it. Leave the block between them empty for now.
2. Put a [Wave Plate](wave_plate.md) one block east of the Phase Shifter, facing west. Switch it to **half-wave** and
   set its axis to **45°**.

## First result: the mark

Power the laser and open either detector. It reads **which-path: 100% · eraser: off**, and its share settles near half,
at any phase. After 500 photons, about 25 seconds, the first Path Erasure row of the checklist passes. Press
**Record**.

## Second result: the erasure

1. Put a [Polarizer](polarizer.md) in each empty block, facing the second splitter like the detectors.
2. Set the eastern polarizer to **45°** and the southern one to **135°**. The detectors now read **eraser: on**.
3. Half of the photons are absorbed, and the southern detector stays dark. Its share of the detected photons is 0%.
4. After 500 detected photons, about 1,000 sent or 50 seconds, the second row passes. Press **Record** at the
   southern detector.

Analyse both Research Data at your Research Station to complete Path Erasure. Then turn the eastern polarizer to
135° and the southern one to 45°: now the eastern detector is the dark one.

</ResearchLocked>
