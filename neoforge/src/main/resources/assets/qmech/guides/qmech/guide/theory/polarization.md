---
navigation:
  title: Polarization and the quantum eraser
  parent: theory/theory.md
  position: 50
  icon: qmech:polarizer
---

# Polarization and the quantum eraser

A wave plate is a thin slice of birefringent crystal. Light polarized along its slow axis falls behind light polarized
along its fast axis, by either a quarter or a half of a wave. The plate doesn't absorb anything, it only turns the
polarization.

- A **half-wave plate** mirrors the polarization around its fast axis. With the axis at 45°, vertical light comes out
  horizontal.
- A **quarter-wave plate** with its axis at 45° turns vertical light into circular light, which any polarizer cuts in
  half.

A polarizer lets through light polarized along its axis and absorbs the rest. Light at an angle θ to the axis gets
through with probability cos² θ (Malus's law). A single photon either gets through or gets absorbed, it never gets
half through.

## Marking the path

Say you turn the polarization in one arm from vertical to horizontal. Now a photon's polarization tells you which arm
it came through, whether or not anyone actually checks. The amplitudes from the two arms can't cancel anymore, because
they have different polarizations, and each output gets half the photons whatever the phase is. The detector shows
this as **which-path: 100%**.

## Erasing the mark

Now put a polarizer at 45° in front of each output. Any photon that gets through is polarized at 45° no matter which
arm it took, so the mark is gone for that photon. Among the photons that get through, one output is dark again.

Half of all the photons get absorbed, and those carry the opposite fringe. If you turn both polarizers to the other
diagonal, the other output goes dark instead. Taken together, the two halves add up to no fringes at all, so the eraser
can never send a signal back into the interferometer.

## Why one dial reads 135°

A reflection flips the picture, the same way a mirror swaps left and right. Looking along the beam from where it's
coming from, light at 45° reads as 135° after one reflection. The two outputs of the second splitter differ by one
reflection, so the polarizers that pass the same polarization read 45° on one output and 135° on the other.

If you set both dials to 45°, each one lets its own output's light through completely. Nothing gets erased, and
neither output is dark.

To try this in the lab, see [Path Erasure](../interferometry/quantum_eraser.md).
