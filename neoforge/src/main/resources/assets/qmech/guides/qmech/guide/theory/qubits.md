---
navigation:
  title: Qubits and gates
  parent: theory/theory.md
  position: 60
  icon: qmech:gate_station
---

# Qubits and gates

A qubit has two possible answers to a measurement, just like the spin of a silver atom. Call those answers 0 and 1.
The states that give them with certainty along Z are written **|0⟩** and **|1⟩**.

A gate changes the state without measuring it. The Hadamard gate, written **H**, takes |0⟩ to **|+⟩**. This is a
superposition. Measure along Z and either answer is equally likely.
Measure along X and the result is |+⟩ with certainty for an ideal preparation.

A Qubit Cell carries one qubit. You can repeat a known preparation, but no machine can make an exact copy of
an unknown quantum state.

## What the gates do

- **H** exchanges |0⟩ with |+⟩ and |1⟩ with |−⟩.
- **X**, **Y** and **Z** turn the qubit by 180° about the corresponding axis. X swaps |0⟩ and |1⟩.
- **Rx**, **Ry** and **Rz** let you choose how far to turn about each axis.
- **P** shifts the phase of |1⟩ relative to |0⟩. **S** shifts it by 90° and **T** by 45°.
- **I** leaves the state unchanged.

Try H, then Z, then H on |0⟩. Z changes |+⟩ to |−⟩. The final H turns that phase change into a bit flip, giving |1⟩.

## Why apply H twice?

Imagine flipping a coin to choose between |0⟩ and |1⟩, then applying H. Either starting state gives even odds along Z.
But apply H to |+⟩ and the two contributions to |1⟩ cancel out. You get |0⟩ every time. This interference is what
distinguishes a superposition from a random choice.

[Open Qubits](../qubits/qubits.md)
