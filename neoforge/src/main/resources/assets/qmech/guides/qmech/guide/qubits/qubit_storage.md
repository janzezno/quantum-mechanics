---
navigation:
  title: Qubit Storage
  parent: qubits/qubits.md
  position: 80
  icon: qmech:qubit_storage
item_ids:
  - qmech:qubit_storage
---

# Qubit Storage

<BlockImage id="qmech:qubit_storage" scale="4" />

The Qubit Storage keeps up to nine prepared cells and shows how long they stay coherent inside. It needs no power.

[Theory · Decoherence](../theory/decoherence.md)

<ResearchLocked research="qmech:superposition">

## Using it

Put prepared [Qubit Cells](qubit_cell.md) into its slots by hand or with hoppers and pipes. By default, every face
lets hoppers put cells in and take them out. To keep cells inside, set the faces with hoppers on them to **In**
([machine configuration](../getting_started/machine_configuration.md)).

The panel shows the temperature inside and the [T₁ and T₂](../theory/decoherence.md) a stored cell has there. Cells stored here
decay at the times it shows. A cell's time outside before it went in counts at the storage's surroundings, just as it
would at any machine.

On its own the inside follows the storage's surroundings, a minute or two behind. Keep it away from heat and running
machines, and the numbers grow. A [Cryocooler](cryocooler.md) at its side cools the inside to 4 K, and a
[Decoherence Shield](decoherence_shield.md) touching it keeps out the noise. Both work inside the storage only: a
cell taken out is a warm cell again.

<RecipeFor id="qmech:qubit_storage" />

</ResearchLocked>
