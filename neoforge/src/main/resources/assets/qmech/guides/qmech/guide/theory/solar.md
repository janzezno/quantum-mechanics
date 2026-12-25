---
navigation:
  title: Solar cells and laser power
  parent: theory/theory.md
  position: 120
  icon: qmech:photonic_generator
---

# Solar cells and laser power

Every solar cell has a minimum photon energy it can use, called its **band gap**. In the generator's model, photons
with less energy than that just pass through. Photons with more get absorbed, and the cell keeps the band gap's worth
of energy from each one and loses the rest as heat.

## Why selenium goes on top

Silicon has a narrow gap of 1.12 eV, so it catches a lot of the sun's spectrum. Selenium's gap is wider, 1.95 eV. It
lets red and infrared light through, but gets more energy out of each photon it does catch.

With selenium on top, every photon above selenium's gap gives 1.95 eV, and the silicon underneath still collects
1.12 eV from a lot of the photons that got through. Put them the other way round and the silicon absorbs every photon
the selenium could have used.

In this ideal model, silicon alone turns about 44 % of the sunlight's power into electricity, and the pair together
about 57 %. Real cells lose a bit more than that. The generator takes these ideal numbers and scales them to FE.

## Matching the laser

A laser only has one photon energy, E = hc/λ, and shorter wavelengths carry more energy. Here's what that means for a
selenium cell at two settings:

- At **630 nm** each photon has 1.97 eV. Selenium keeps 1.95 eV of it, which is about 99 % of the light's energy.
- At **640 nm** each photon has 1.94 eV. That's just under the gap, so every photon goes straight through to the next
  cell.

The Power Laser loses half its input as heat before the beam even leaves it. So even a perfectly matched receiver can
only give back half the FE you put in. Any extra power a generator makes comes from sunlight.

To try this in the lab, see the [Photonic Generator](../photoelectric/photonic_generator.md).
