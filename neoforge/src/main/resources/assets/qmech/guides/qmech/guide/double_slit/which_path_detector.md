---
navigation:
  title: Which-Path Detector
  parent: double_slit/double_slit.md
  position: 30
  icon: qmech:which_path_detector
item_ids:
  - qmech:which_path_detector
---

# The Which-Path Detector

<BlockImage id="qmech:which_path_detector" scale="4" />

The Which-Path Detector is a coil that tags each particle with the slit it went through.

See also: [Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:photoelectric_effect">

It goes between the Slit Plate and the Detection Screen, lying along the beam. In front of the slits there's only one
path, so a detector there doesn't learn anything. It doesn't need power.

Its one setting is **Strength**, from 0 to 100 %, which goes from not marking anything to marking every particle. The
screen shows the visibility you can expect.

If you put two detectors on the same beam, they add up: the fringes only keep the visibility that both of them leave.

Like the other parts in the middle of a beamline, it runs without FE. The beam is switched at the
[source](../beamline/beamlines.md).

Once you've finished with double slits, the detector goes into the recipe for the [Spin
Detector](../spin/spin_detector.md).

## Recipe

<RecipeFor id="qmech:which_path_detector" />

</ResearchLocked>
