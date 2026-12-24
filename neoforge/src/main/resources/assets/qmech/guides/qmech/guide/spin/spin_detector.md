---
navigation:
  title: Spin Detector
  parent: spin/stern_gerlach.md
  position: 30
  icon: qmech:spin_detector
item_ids:
  - qmech:spin_detector
---

# Spin Detector

<BlockImage id="qmech:spin_detector" scale="4" />

A plate that catches the atoms and counts the two spots the last magnet makes.

[Theory · Spin and the Stern–Gerlach experiment](../theory/spin.md)

<ResearchLocked research="qmech:matter_waves">

Place it at the end of the beam, facing the oven, and open it. It needs no power.

- **Magnets:** the magnets the atoms pass, in order: each one's angle and what it passes.
- **Spin up and spin down:** how many atoms landed in each spot of the last magnet. With no magnet, the atoms land in
  one spot.
- **Polarization:** the balance of the two spots, with its uncertainty. More atoms make the uncertainty smaller.
- **Checklist:** what the run does for your research.
- **Clear:** clears the counts and starts the run again.
- **Record:** gives you the run as Research Data.

The detector keeps one run: the atoms of one setup. Changing any magnet, or adding or removing one, starts a new run.

**Automation** — Let the beam run to collect samples. Press **Record** by hand before changing the setup.

<RecipeFor id="qmech:spin_detector" />

</ResearchLocked>
