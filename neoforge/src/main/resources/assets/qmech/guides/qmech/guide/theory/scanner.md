---
navigation:
  title: Ramsey sensing
  parent: theory/theory.md
  position: 80
  icon: qmech:quantum_scanner
---

# Ramsey sensing

The scanner is a Ramsey magnetometer, the scheme real quantum sensors use to measure a weak magnetic field. Each probe
starts in |+⟩, on the equator of the Bloch sphere, and the field turns it around the Z axis by a phase φ. A probe with
coherence C reads 0 along Y with probability (1 + C sin φ)/2 and along X with probability (1 + C cos φ)/2.

The scanner divides 36 probes among three jobs.

- **18 strength probes** turn by the whole field, whichever way it points, as a spin turns in a magnetic field of any
  direction, and are read along Y. They say whether ore is there.
- **12 axis probes**, 4 each for east, up and south, are read along Y. The east and south probes work as a compass.
  They split the whole turn by the way the field points across the ground, however steeply it dips, so
  the needle is as sure of ore deep below as of ore level with you. The up probes turn by the field's share pointing
  up, which tells above from below.
- **6 contrast probes** turn by the whole field and are read along X. They say whether the cells were coherent.

One probe is a coin toss. Many probes together give an average, with an error that shrinks as 1/√n after n probes. The
scanner says "found" when at least 15 of the 18 strength probes read 0, which a field-free batch manages once in 265
scans. A "none" result requires all six contrast probes to read 0. Near ore each gives 0 only about half
the time, so six together are unlikely. Stale cells also rarely pass this check.
A cell with half its coherence gives half the signal, which would take four times the probes to make up.

Splitting the probes this way is what makes 36 enough. Probes that each watch one axis see ore along a diagonal turn
each of them by only a share of the field, and would need far more probes to be sure.

**The invented part.** Real ores give off no such field. The mod assumes that each target block gives off a weak field
of its own kind, pointing towards the block. Every block within 4 blocks counts in full, and one r blocks away counts
(4/r)² of that, the inverse-square law of anything that spreads out from a point, out to 20 blocks and no farther. The
fields of all blocks add up as arrows. The probe's phase grows with the total field and levels off at 1.5 radians,
which even a single block 20 blocks away nearly reaches. How the axis probes split it is part of the invented coupling
too. The scanner is tuned to one kind at a time. Everything else
(the probes, the measurement, the decoherence and the statistics) is ordinary quantum mechanics.

[Open Quantum Scanner](../qubits/quantum_scanner.md)
