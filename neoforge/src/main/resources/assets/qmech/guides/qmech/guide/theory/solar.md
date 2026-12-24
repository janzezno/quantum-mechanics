---
navigation:
  title: Solar cells and laser power
  parent: theory/theory.md
  position: 120
  icon: qmech:photonic_generator
---

# Solar cells and laser power

A solar cell has a minimum photon energy called its **band gap**. In the generator model, photons below
that energy pass through. The cell absorbs each photon above the gap, keeps the gap energy and loses the
rest as heat.

## Why selenium goes on top

Silicon's narrow gap of 1.12 eV catches much of the solar spectrum. Selenium's wider gap of 1.95 eV
lets red and infrared light through but keeps more energy from each photon it catches.

With selenium on top, photons above the selenium gap deliver 1.95 eV each. The silicon underneath can still collect
1.12 eV from many of the others. Reverse the stack and silicon absorbs every photon that selenium could use.

This ideal model gives silicon alone about 44 % of the incident power and the pair about 57 % under sunlight.
Real cells have additional losses. The generator scales these ideal results to FE.

## Matching the laser

A laser supplies one photon energy, E = hc/λ. Shorter wavelengths carry more energy. Compare two settings
on a selenium receiver.

- **630 nm** gives 1.97 eV per photon. Selenium keeps 1.95 eV, about 99 % of the light's energy.
- **640 nm** gives 1.94 eV. Every photon passes through to the next cell.

The Power Laser spends half its input as heat before the beam even leaves the source. Even a perfectly
matched receiver could only return half the FE put in. Sunlight supplies the generator's extra power.

[Open Photonic Generator](../photoelectric/photonic_generator.md)
