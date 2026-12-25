---
navigation:
  title: "Beamed Power: Double Slit"
  position: 50
  icon: qmech:detection_screen
---

# Beamed Power: Double Slit

Beamed Power unlocks the [Power Laser](../photoelectric/power_laser.md), which sends FE across a gap, and the Electron
Gun. To get it you record the **photon double-slit experiment** twice, once without a Which-Path Detector and once
with one.

See also: [Double slits and matter waves](../theory/interference.md)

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
2. Place a [Slit Plate](slit_plate.md) directly in front of it.
3. Place a [Detection Screen](detection_screen.md) 8 blocks past the Slit Plate, facing the laser, so there are 7
   blocks of air in between.
4. Place a [Quantum Analyzer](quantum_analyzer.md) next to the screen.

The Laser Emitter's status should now say "Screen 8 m behind the slits". Leave the laser at 650 nm and the Slit Plate
on its default settings, which are two slits 20 µm wide and 70 µm apart. That gives fringes 7.4 cm apart on the
screen, wide enough to see easily.

## The two runs

First, the fringes. Let 500 photons hit the screen, which takes 25 seconds, then open the Analyzer. It shows the
stripes and their visibility, which should be close to 1. Record the run once the checklist says it passes.

Then, no fringes. Put a [Which-Path Detector](which_path_detector.md) between the Slit Plate and the screen and set it
to full strength. This starts a new run. After 500 hits the stripes are gone and the visibility is close to 0, with
the previous run still showing in grey behind it. Record this run as well.

Analyse both records at your Research Station. After that you can try out the Power Laser, or use the Electron Gun for
[Beam Control](../matter_waves/matter_waves.md).

</ResearchLocked>
