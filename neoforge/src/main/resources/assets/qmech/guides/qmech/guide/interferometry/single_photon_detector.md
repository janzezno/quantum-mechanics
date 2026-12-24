---
navigation:
  title: Single-Photon Detector
  parent: interferometry/interferometers.md
  position: 40
  icon: qmech:single_photon_detector
item_ids:
  - qmech:single_photon_detector
---

# Single-Photon Detector

<BlockImage id="qmech:single_photon_detector" scale="4" />

Count photons at one output and record the result as Research Data.

[Theory · The Mach–Zehnder interferometer](../theory/interferometers.md)

<ResearchLocked research="qmech:matter_waves">

Place the detector facing the incoming beam. Open it to see the number of photons sent by the laser, the
number that hit this detector and its share of the total. When polarizers absorb photons, it also shows this
detector's share of the photons that reached any detector.

The second line says how well the polarizations of the last two beams to meet mark their paths (**which-path**), and
whether every detector sees the beam through the same polarization (**eraser**), as the
[Quantum Eraser](quantum_eraser.md) needs.

Its checklist shows the research this output can count toward. Press **Record** to take the output's run as
Research Data for the [Mach–Zehnder experiment](mach_zehnder.md) or the [Quantum Eraser](quantum_eraser.md).

**Clear** resets every counter on this laser. Changing the optical layout, phase or wavelength also starts
a new run. Counts stay with the laser when it runs out of power. Keep its chunk loaded to read them.

**Automation** — Let the beam run to collect samples. Press **Record** by hand before changing the setup.

<RecipeFor id="qmech:single_photon_detector" />

</ResearchLocked>
