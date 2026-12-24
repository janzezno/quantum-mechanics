---
navigation:
  title: "Beamed Power: Double Slit"
  position: 50
  icon: qmech:detection_screen
---

# Beamed Power: Double Slit

Record the **photon double-slit experiment** twice, with and without a Which-Path Detector, to research
Beamed Power. It unlocks the [Power Laser](../photoelectric/power_laser.md), which sends FE across a gap,
and the Electron Gun.

[Theory · Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:photoelectric_effect">

## The setup

<GameScene zoom="2" interactive={true}>
  <Block id="qmech:basic_generator" x="0" y="0" z="1" />
  <Block id="qmech:laser_emitter" x="0" y="0" z="0" p:facing="east" />
  <Block id="qmech:slit_plate" x="1" y="0" z="0" p:facing="east" />
  <Block id="qmech:detection_screen" x="9" y="0" z="0" p:facing="west" />
  <Block id="qmech:quantum_analyzer" x="9" y="0" z="1" p:facing="east" />
</GameScene>

1. Place a [Laser Emitter](laser_emitter.md) next to a generator.
2. Place a [Slit Plate](slit_plate.md) right in front of it.
3. Place a [Detection Screen](detection_screen.md) 8 blocks past the Slit Plate, with 7 blocks of air between them,
   facing the laser.
4. Place a [Quantum Analyzer](quantum_analyzer.md) next to the screen.

The Laser Emitter's status should say "Screen 8 m behind the slits". Keep the laser at 650 nm and the Slit Plate as it
comes: two slits 20 µm wide and 70 µm apart. The fringes on the screen are then 7.4 cm apart, wide enough to see.

## The two runs

**Fringes.** Let 500 photons hit the screen, which takes 25 seconds. Open the Analyzer: it shows the stripes and their
visibility, close to 1. Record the run once its checklist says it passes.

**No fringes.** Place a [Which-Path Detector](which_path_detector.md) between the Slit Plate and the screen, at full
strength. A new run starts. After 500 hits the stripes are gone and the visibility is close to 0, while the previous run
still shows in grey behind the new one. Record this run too.

Analyse both records at your Research Station. Try the Power Laser or use the Electron Gun for
[Beam Control](../matter_waves/matter_waves.md).

</ResearchLocked>
