---
navigation:
  title: Spin and the Stern–Gerlach experiment
  parent: theory/theory.md
  position: 30
  icon: qmech:stern_gerlach_magnet
---

# Spin and the Stern–Gerlach experiment

A silver atom is a tiny magnet: one of its electrons is unpaired, and that electron's spin makes the magnetic moment.
In a field that grows stronger toward one pole, a magnet is pushed up or down depending on which way it points. Atoms
leave the oven pointing every which way, so you might expect a smear from top to bottom. In 1922 Otto Stern and Walther
Gerlach saw two spots instead. Along any field, the spin is found only up or down.

Measuring changes the atom. Afterwards its spin points exactly up or down along that magnet's field, so a second magnet
at the same angle finds the same answer every time. A magnet turned by an angle θ finds it up with probability

**cos²(θ/2)**

which is half and half at 90° and never at 180°. That is why the 90° magnet wipes out the first one's answer: once the
spin is known along x, it is random along z again. Spin along z and spin along x can't both be known at once.

The Spin Detector reports the polarization P = (up − down) / (up + down), the average spin along the last magnet's
field. After a filter at 0°, an analyzer at θ reads P = cos θ.

[Open Qubit Control](../spin/stern_gerlach.md)
