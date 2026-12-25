---
navigation:
  title: Qubit Generator
  parent: qubits/qubits.md
  position: 20
  icon: qmech:qubit_generator
item_ids:
  - qmech:qubit_generator
---

# The Qubit Generator

<BlockImage id="qmech:qubit_generator" scale="4" p:active="true" />

The Qubit Generator prepares a qubit in the state |0⟩.

See also: [Qubits and gates](../theory/qubits.md)

<ResearchLocked research="qmech:spin">

Give it power and put a [Qubit Cell](qubit_cell.md) in the left slot. It uses 100 FE to prepare the cell and moves it
to the right slot. From there, take it to a [Gate Station](gate_station.md) to apply a gate.

If you put in a used cell, whatever state it had before is wiped. That's also how you start a preparation over from
scratch: just send the cell through again.

## Automation

Empty or used cells can be fed in with a hopper. Set the face toward the hopper to **In** so prepared cells don't go
back into it. Set the face toward a Gate Station to **Out** and turn on
[Eject](../getting_started/machine_configuration.md).

## Recipe

<RecipeFor id="qmech:qubit_generator" />

</ResearchLocked>
