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

The Qubit Storage holds up to nine prepared cells and shows you how long they'll stay coherent inside it. It doesn't
need power.

See also: [Decoherence](../theory/decoherence.md)

<ResearchLocked research="qmech:superposition">

## Using it

Prepared [Qubit Cells](qubit_cell.md) can go in by hand or through hoppers and pipes. By default every face lets
hoppers put cells in and take them out, so if you want the cells to stay put, set the faces with hoppers on them to
**In** (see [Machine Configuration](../getting_started/machine_configuration.md)).

The panel shows the temperature inside and the [T₁ and T₂](../theory/decoherence.md) a cell gets in there. Stored
cells decay at exactly the times it shows. Any time a cell spent outside before going in counts at the storage's
surroundings, the same as it would at any machine.

Left alone, the inside just follows the storage's surroundings, lagging a minute or two behind. Keeping it away from
heat and running machines already makes the numbers go up. A [Cryocooler](cryocooler.md) next to it cools the inside
down to 4 K, and a [Decoherence Shield](decoherence_shield.md) touching it keeps the noise out. Both only help while
the cells are inside the storage. Once you take a cell out, it's a warm cell again.

## Recipe

<RecipeFor id="qmech:qubit_storage" />

</ResearchLocked>
