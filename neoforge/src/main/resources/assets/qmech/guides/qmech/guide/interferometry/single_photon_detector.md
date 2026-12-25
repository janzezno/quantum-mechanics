---
navigation:
  title: Single-Photon Detector
  parent: interferometry/interferometers.md
  position: 40
  icon: qmech:single_photon_detector
item_ids:
  - qmech:single_photon_detector
---

# The Single-Photon Detector

<BlockImage id="qmech:single_photon_detector" scale="4" />

The Single-Photon Detector counts the photons coming out of one output and can record the result as Research Data.

See also: [The Mach–Zehnder interferometer](../theory/interferometers.md)

<ResearchLocked research="qmech:matter_waves">

Place it facing the incoming beam. When you open it, it shows how many photons the laser has sent, how many hit this
detector, and what share of the total that is. If polarizers are absorbing photons, it also shows this detector's share
of the photons that made it to any detector.

The second line tells you how well the polarizations of the last two beams to meet mark their paths (**which-path**),
and whether every detector sees the beam through the same polarization (**eraser**). The
[Quantum Eraser](quantum_eraser.md) needs both.

Its checklist shows which research this output can count toward. Press **Record** to take the output's run as Research
Data for the [Mach–Zehnder experiment](mach_zehnder.md) or the [Quantum Eraser](quantum_eraser.md).

**Clear** resets every counter on this laser. Changing the layout of the optics, the phase or the wavelength also
starts a new run. If the laser runs out of power the counts stay with it, but its chunk needs to be loaded for you to
read them.

There's nothing to automate here. Let the beam run until you have enough samples, and press **Record** by hand before
you change the setup.

## Recipe

<RecipeFor id="qmech:single_photon_detector" />

</ResearchLocked>
