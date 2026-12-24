---
navigation:
  title: Superposition and measurement
  parent: theory/theory.md
  position: 70
  icon: qmech:bloch_viewer
---

# Superposition and measurement

- **Z** finds |0⟩ or |1⟩.
- **X** finds |+⟩ or |−⟩.
- **Y** finds |+i⟩ or |−i⟩.

Each basis is a pair of opposite states. A qubit that already is one of them gives that answer every time. Any other
qubit gives each answer with a probability that depends on how close it lies to that state. |0⟩ along X, for example,
is exactly in between, so it gives |+⟩ or |−⟩ half the time each.

## Superposition or mixture?

A coin flip that picks |0⟩ or |1⟩ also gives half and half along Z. Measured along X, though, each of those states
gives |+⟩ or |−⟩ at random, so the mixture is random along every axis.

|+⟩ is different. Its two parts, |0⟩ and |1⟩, add up with a definite phase between them, and along X they combine into
a single answer. That fixed phase is what makes it a superposition. Measuring along Z breaks that phase relation. Once the chamber finds
|0⟩ or |1⟩, the cell holds that state and nothing of |+⟩ is left. That is why the chamber counts each cell only once
per preparation.

## Reading the sphere

The labelled ends of X, Y and Z stand for |+⟩, |+i⟩ and |0⟩. The opposite ends stand for |−⟩, |−i⟩ and |1⟩.
A pure state lies on the surface. A mixture lies inside. At the centre, all three measurements give even odds.

For each axis, count the first outcome as +1 and the second as −1. Their average estimates that coordinate.
Random fluctuations can put the three averages together outside the sphere. The Viewer then moves the point
straight back to the surface. Even a point on the surface can be a noisy estimate. More fresh samples help.

[Open Quantum Sensing](../qubits/superposition.md)
