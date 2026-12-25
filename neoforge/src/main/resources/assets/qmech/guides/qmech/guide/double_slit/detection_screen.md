---
navigation:
  title: Detection Screen
  parent: double_slit/double_slit.md
  position: 40
  icon: qmech:detection_screen
item_ids:
  - qmech:detection_screen
---

# The Detection Screen

<BlockImage id="qmech:detection_screen" scale="4" />

The Detection Screen is a phosphor screen one metre wide that lights up wherever a particle lands on it.

See also: [Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:photoelectric_effect">

Put it at the end of the beam, facing the source. It doesn't need power. Hits build up one dot at a time, and the
pattern they end up making is purely down to the physics.

The screen holds one run, meaning all the hits from one setup. If you change anything about the beam, like the
wavelength, the slits, the distance or a detector, the screen clears and a new run starts. It also remembers the
previous run, which the [Quantum Analyzer](quantum_analyzer.md) shows behind the new one.

Like the other parts in the middle of a beamline, it runs without FE. The beam is switched at the
[source](../beamline/beamlines.md).

Once you've finished with double slits, one screen makes two [Single-Photon
Detectors](../interferometry/single_photon_detector.md).

## Recipe

<RecipeFor id="qmech:detection_screen" />

</ResearchLocked>
