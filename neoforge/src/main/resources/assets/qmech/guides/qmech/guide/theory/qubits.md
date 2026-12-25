---
navigation:
  title: Qubits and gates
  parent: theory/theory.md
  position: 60
  icon: qmech:gate_station
---

# Qubits and gates

A qubit has two possible answers when you measure it, the same as the spin of a silver atom. These answers are called
0 and 1, and the states that give them for certain along Z are written **|0⟩** and **|1⟩**.

A gate changes the state without measuring it. The Hadamard gate, written **H**, turns |0⟩ into **|+⟩**, which is a
superposition. If you measure |+⟩ along Z, both answers are equally likely. If you measure it along X, an ideal
preparation gives |+⟩ every single time.

A Qubit Cell carries one qubit. You can repeat a preparation you know, but no machine can make an exact copy of a
quantum state it doesn't know.

## What the gates do

- **H** swaps |0⟩ with |+⟩ and |1⟩ with |−⟩.
- **X**, **Y** and **Z** turn the qubit 180° around their axis. X swaps |0⟩ and |1⟩.
- **Rx**, **Ry** and **Rz** let you pick how far to turn around each axis.
- **P** shifts the phase of |1⟩ relative to |0⟩. **S** shifts it by 90° and **T** by 45°.
- **I** does nothing to the state.

As an example, try H, then Z, then H on |0⟩. Z turns |+⟩ into |−⟩, and the last H turns that phase change into a bit
flip, so you end up with |1⟩.

## Why apply H twice?

Suppose you flipped a coin to pick between |0⟩ and |1⟩ and then applied H. Either way you'd get even odds along Z. But
apply H to |+⟩ and the two contributions to |1⟩ cancel each other out, so you get |0⟩ every time. That interference is
the difference between a superposition and a random choice.

To try this in the lab, see [Qubits](../qubits/qubits.md).
