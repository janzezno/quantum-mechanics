---
navigation:
  title: Polarization and the quantum eraser
  parent: theory/theory.md
  position: 50
  icon: qmech:polarizer
---

# Polarization and the quantum eraser

A wave plate is a slice of birefringent crystal. Light polarized along its slow axis falls behind light along its fast
axis, by a quarter of a wave or by half a wave. It absorbs nothing: it only turns the polarization.

- A **half-wave plate** mirrors the polarization in its fast axis. With the axis at 45°, vertical light comes out
  horizontal.
- A **quarter-wave plate** with its axis at 45° turns vertical light into circular light, which every polarizer
  halves.

A polarizer passes light polarized along its axis and absorbs the rest. Light at an angle θ to the axis gets through
with probability cos² θ (Malus's law), so a single photon either passes or is absorbed, never half of it.

## Marking the path

Turn the polarization in one arm from vertical to horizontal. Now a photon's polarization tells which arm it came
through, even if nobody looks. The two arms' amplitudes no longer cancel, because they belong to different
polarizations, and each output gets half of the photons whatever the phase. The detector shows this as
**which-path: 100%**.

## Erasing the mark

Put a polarizer at 45° in front of each output. A photon that passes it is polarized at 45° whichever arm it took, so
the mark is gone for it. Among the photons that pass, one output is dark again. Half of all photons are absorbed, and
those carry the opposite fringe: turn both polarizers to the other diagonal and the other output goes dark. Together the
two sets add up to no fringes at all, so the eraser never sends a signal back into the interferometer.

## Why one dial reads 135°

A reflection mirrors the picture, the way a mirror swaps left and right. Looking along the beam from where it comes,
light at 45° reads 135° after one reflection. The two outputs of the second splitter differ by one reflection, so the
polarizers that pass the same polarization read 45° on one and 135° on the other. Set both dials to 45° and each passes
the light of its own output completely: nothing is erased, and neither output is dark.

[Open Path Erasure](../interferometry/quantum_eraser.md)
