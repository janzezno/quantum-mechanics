---
navigation:
  title: Measurement Chamber
  parent: qubits/qubits.md
  position: 40
  icon: qmech:measurement_chamber
item_ids:
  - qmech:measurement_chamber
---

# The Measurement Chamber

<BlockImage id="qmech:measurement_chamber" scale="4" p:active="true" />

The Measurement Chamber measures a qubit along Z, X or Y. Every measurement gives one of two answers, and the qubit
collapses onto whichever state it found.

See also: [Superposition and measurement](../theory/measurement.md)

<ResearchLocked research="qmech:spin">

Pick the basis with the **Z**, **X** and **Y** buttons. As soon as a [prepared cell](qubit_cell.md) goes into the left
slot, a powered chamber measures it for 50 FE and moves it to the right slot.

The right side of the screen counts the outcomes of the current run. ⟨Z⟩ is their average along the chosen axis, where
the first outcome counts as +1 and the second as −1. So it's +1 if every qubit gave the first outcome, −1 if every one
gave the second, and close to 0 if they split about half and half. Switching to another basis or pressing **Clear**
starts a new run.

Only fresh cells count. A cell that's been measured is left in the state its outcome named, so measuring it again tells
you nothing about how it was originally prepared. The chamber will still measure it, but lists it under
**Not counted**. Reset the cell in a [Qubit Generator](qubit_generator.md) and it counts again.

**Record** turns the run into Research Data for the [Superposition experiment](superposition.md).

## Redstone

A comparator next to the chamber reads 15 after the second outcome (|1⟩, |−⟩ or |−i⟩) and 0 after the first, until the
next measurement. If you feed it |+⟩ cells and measure along Z, you get a truly random redstone signal.

## Automation

Feed it prepared cells from a Gate Station, and send the measured cells back through the Qubit Generator before they go
around again. **Record** has to be pressed by hand.

## Recipe

<RecipeFor id="qmech:measurement_chamber" />

</ResearchLocked>
