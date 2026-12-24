---
navigation:
  title: Qubit Generator
  parent: qubits/qubits.md
  position: 20
  icon: qmech:qubit_generator
item_ids:
  - qmech:qubit_generator
---

# Qubit Generator

<BlockImage id="qmech:qubit_generator" scale="4" p:active="true" />

The Qubit Generator prepares a qubit in the state |0⟩.

[Theory · Qubits and gates](../theory/qubits.md)

<ResearchLocked research="qmech:spin">

Supply power and place a [Qubit Cell](qubit_cell.md) on the left. The machine uses 100 FE and moves the cell to the
right. Take it to a [Gate Station](gate_station.md) to apply a gate.

**A used cell loses its previous state.** Send it through again when you want to repeat a preparation from scratch.

**Automation** — Feed empty or used cells with a hopper. Set the face toward the hopper to **In** so prepared
cells stay out of it. Set the face toward a Gate Station to **Out** and enable [Eject](../getting_started/machine_configuration.md).

<RecipeFor id="qmech:qubit_generator" />

</ResearchLocked>
