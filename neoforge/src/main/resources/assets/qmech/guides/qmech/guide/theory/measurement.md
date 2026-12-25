---
navigation:
  title: Superposition and measurement
  parent: theory/theory.md
  position: 70
  icon: qmech:bloch_viewer
---

# Superposition and measurement

You can measure a qubit along three axes, and each one has its own pair of answers:

- **Z** finds |0⟩ or |1⟩.
- **X** finds |+⟩ or |−⟩.
- **Y** finds |+i⟩ or |−i⟩.

Each pair is two opposite states. A qubit that's already in one of them gives that answer every time. Any other qubit
gives each answer with a probability that depends on how close it is to that state. For example, |0⟩ sits exactly
halfway between |+⟩ and |−⟩, so measuring it along X gives each of them half the time.

## Superposition or mixture?

Flipping a coin to pick |0⟩ or |1⟩ also gives half and half along Z. But measure those along X and each of them gives
|+⟩ or |−⟩ at random, so a mixture like that is random along every axis.

|+⟩ is different. Its two parts, |0⟩ and |1⟩, are added together with a definite phase between them, and along X they
combine into one answer. That fixed phase is what makes it a superposition.

Measuring along Z destroys that phase. Once the chamber finds |0⟩ or |1⟩, the cell is left in that state and there's
nothing left of |+⟩. That's why the chamber only counts each cell once per preparation.

## Reading the sphere

The labelled ends of X, Y and Z stand for |+⟩, |+i⟩ and |0⟩, and the opposite ends for |−⟩, |−i⟩ and |1⟩. A pure state
sits on the surface of the sphere and a mixture sits somewhere inside. Right at the centre, all three measurements give
even odds.

For each axis, the first outcome counts as +1 and the second as −1, and their average is an estimate of that
coordinate. With random fluctuations, the three averages together can land outside the sphere, in which case the
Viewer pulls the point straight back to the surface. Keep in mind that even a point on the surface can be a noisy
estimate. More fresh samples help.

To try this in the lab, see [Quantum Sensing](../qubits/superposition.md).
