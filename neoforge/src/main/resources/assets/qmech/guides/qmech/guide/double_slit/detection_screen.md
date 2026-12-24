---
navigation:
  title: Detection Screen
  parent: double_slit/double_slit.md
  position: 40
  icon: qmech:detection_screen
item_ids:
  - qmech:detection_screen
---

# Detection Screen

<BlockImage id="qmech:detection_screen" scale="4" />

A phosphor screen, one metre wide, that lights up where each particle lands.

[Theory · Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:photoelectric_effect">

Place it at the end of the beam, facing the source. It needs no power. The hits build up dot by dot, and the pattern
they make comes from the physics alone.

The screen keeps one run: the hits of one setup. Changing anything about the beam, such as the wavelength, the slits,
the distance or a detector, clears the screen and starts a new run. The screen also keeps the previous run, which the
[Quantum Analyzer](quantum_analyzer.md) shows behind the new one.

This part runs without FE. Switch the beam at the [source](../beamline/beamlines.md).

<RecipeFor id="qmech:detection_screen" />

</ResearchLocked>
