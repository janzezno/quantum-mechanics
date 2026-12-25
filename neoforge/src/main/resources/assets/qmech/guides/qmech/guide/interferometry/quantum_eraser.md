---
navigation:
  title: "Path Erasure: Quantum Eraser"
  parent: interferometry/interferometers.md
  position: 6
  icon: qmech:polarizer
---

# Path Erasure: Quantum Eraser

In the **quantum eraser** experiment you mark one arm of the interferometer so the dark output disappears, and then
get the dark output back by erasing the mark. It's the last research in this branch and doesn't add any new recipes.

See also: [Polarization and the quantum eraser](../theory/polarization.md)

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

1. Build the square from the [Interferometers](interferometers.md) page with the Phase Shifter at 0°, except put each
   [Single-Photon Detector](single_photon_detector.md) two blocks away from the second splitter instead of one, still
   facing it. Leave the block in between empty for now.
2. Put a [Wave Plate](wave_plate.md) one block east of the Phase Shifter, facing west. Switch it to **half-wave** and
   set its axis to **45°**.

## First result: marking the path

Power the laser and open either detector. It should read **which-path: 100% · eraser: off**, and its share settles at
about half no matter what the phase is. After 500 photons, about 25 seconds, the first Path Erasure row on the
checklist passes. Press **Record**.

## Second result: erasing the mark

1. Put a [Polarizer](polarizer.md) in each of the empty blocks, facing the second splitter like the detectors.
2. Set the eastern polarizer to **45°** and the southern one to **135°**. The detectors now read **eraser: on**.
3. Half the photons get absorbed, and the southern detector stays dark, with 0% of the detected photons.
4. After 500 detected photons, which is about 1,000 sent or 50 seconds, the second row passes. Press **Record** at the
   southern detector.

Analyse both Research Data at your Research Station to complete Path Erasure. If you then swap the polarizers, eastern
to 135° and southern to 45°, the eastern detector becomes the dark one instead.

</ResearchLocked>
