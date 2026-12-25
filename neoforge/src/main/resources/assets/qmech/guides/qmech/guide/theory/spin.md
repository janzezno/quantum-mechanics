---
navigation:
  title: Spin and the Stern–Gerlach experiment
  parent: theory/theory.md
  position: 30
  icon: qmech:stern_gerlach_magnet
---

# Spin and the Stern–Gerlach experiment

A silver atom is a tiny magnet. One of its electrons is unpaired, and that electron's spin gives the atom its magnetic
moment. In a magnetic field that gets stronger toward one pole, a little magnet gets pushed up or down depending on
which way it points. The atoms come out of the oven pointing in every direction, so you'd expect them to smear out
from top to bottom. When Otto Stern and Walther Gerlach tried it in 1922, they got two separate spots instead. Whatever
direction the field points, the spin is only ever found up or down along it.

Measuring the spin changes the atom. Afterwards its spin points exactly up or down along that magnet's field, so a
second magnet at the same angle gets the same answer every time. A magnet turned by an angle θ finds it up with
probability

**cos²(θ/2)**

That's half and half at 90°, and never at 180°. It's why the 90° magnet in the experiment wipes out what the first
magnet found. Once the spin is known along x, it's random along z again. You can't know spin along z and spin along x
at the same time.

The Spin Detector shows the polarization P = (up − down) / (up + down), which is the average spin along the last
magnet's field. After a filter at 0°, an analyzer magnet at θ reads P = cos θ.

To try this in the lab, see [Qubit Control](../spin/stern_gerlach.md).
