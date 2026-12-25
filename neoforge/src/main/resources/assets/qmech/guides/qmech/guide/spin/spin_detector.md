---
navigation:
  title: Spin Detector
  parent: spin/stern_gerlach.md
  position: 30
  icon: qmech:spin_detector
item_ids:
  - qmech:spin_detector
---

# The Spin Detector

<BlockImage id="qmech:spin_detector" scale="4" />

The Spin Detector is a plate that catches the atoms and counts how many land in each of the two spots made by the last
magnet.

See also: [Spin and the Stern–Gerlach experiment](../theory/spin.md)

<ResearchLocked research="qmech:matter_waves">

Put it at the end of the beam facing the oven, and open it. It doesn't need power.

## The GUI

- **Magnets** lists the magnets the atoms pass through, in order, with each one's angle and what it lets through.
- **Spin up** and **spin down** count the atoms that landed in each spot of the last magnet. With no magnet at all, the
  atoms all land in one spot.
- **Polarization** is the balance between the two spots, with its uncertainty. More atoms make the uncertainty smaller.
- The **checklist** shows what the run does for your research.
- **Clear** resets the counts and restarts the run.
- **Record** gives you the run as Research Data.

The detector holds one run, meaning all the atoms from one setup. Changing a magnet, or adding or removing one, starts
a new run. So let the beam run until you have enough samples, and press **Record** by hand before you change anything.

## Recipe

<RecipeFor id="qmech:spin_detector" />

</ResearchLocked>
