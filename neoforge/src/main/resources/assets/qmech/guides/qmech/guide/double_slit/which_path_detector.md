---
navigation:
  title: Which-Path Detector
  parent: double_slit/double_slit.md
  position: 30
  icon: qmech:which_path_detector
item_ids:
  - qmech:which_path_detector
---

# Which-Path Detector

<BlockImage id="qmech:which_path_detector" scale="4" />

A coil that marks each particle with the slit it went through.

[Theory · Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:photoelectric_effect">

Place it between the Slit Plate and the Detection Screen, lying along the beam. Before the slits there is only one path,
so there it learns nothing. It needs no power.

- **Strength:** 0 to 100 %, from no marking to fully marked. Check the predicted visibility on the screen.

Two detectors on one beam work together: the fringes keep only the visibility both of them leave.

This part runs without FE. Switch the beam at the [source](../beamline/beamlines.md).

<RecipeFor id="qmech:which_path_detector" />

</ResearchLocked>
