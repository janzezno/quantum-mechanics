---
navigation:
  title: Measurement Chamber
  parent: qubits/qubits.md
  position: 40
  icon: qmech:measurement_chamber
item_ids:
  - qmech:measurement_chamber
---

# Measurement Chamber

<BlockImage id="qmech:measurement_chamber" scale="4" p:active="true" />

The Measurement Chamber measures a qubit along Z, X or Y. Every measurement gives one of two answers, and the qubit
collapses onto the state it found.

[Theory · Superposition and measurement](../theory/measurement.md)

<ResearchLocked research="qmech:spin">

Choose the basis with the **Z**, **X** and **Y** buttons. As soon as a [prepared cell](qubit_cell.md) goes into the
left slot, the powered chamber measures it for 50 FE. Take the cell from the right slot.

The right side counts the outcomes of the current run. ⟨Z⟩ is their mean along the basis axis, with the first outcome
counting +1 and the second −1. It is +1 when every qubit gave the first outcome, −1 when every one gave the second, and
close to 0 when they split half and half. Choosing another basis or pressing **Clear** starts a new run.

**Only fresh cells count.** A measured cell holds the state its outcome named, so measuring it again shows nothing
about how it was prepared. The chamber still measures it, but lists it under **Not counted**. Reset the cell in a
[Qubit Generator](qubit_generator.md) and it counts again.

**Redstone.** A comparator next to the chamber reads 15 after the second outcome (|1⟩, |−⟩ or |−i⟩) and 0 after the
first, until the next measurement. Feed it |+⟩ cells and measure along Z for a random redstone signal.

**Record** turns the run into Research Data for the [Superposition experiment](superposition.md).

**Automation** — Feed prepared cells from a Gate Station. Route measured cells back through the
Qubit Generator before the next pass. Press **Record** by hand.

<RecipeFor id="qmech:measurement_chamber" />

</ResearchLocked>
