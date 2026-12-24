---
navigation:
  title: Qubit Cell
  parent: qubits/qubits.md
  position: 10
  icon: qmech:qubit_cell
item_ids:
  - qmech:qubit_cell
---

# Qubit Cell

<ItemImage id="qmech:qubit_cell" scale="3" />

Carry one qubit between machines. Use empty cells again after a scan.

[Theory · Qubits and gates](../theory/qubits.md)

<ResearchLocked research="qmech:spin">

A new cell says **Empty**. Put it through the [Qubit Generator](qubit_generator.md) to prepare it.
**Prepared** means it holds a qubit. The [Gate Station](gate_station.md) can then change its state.

Empty cells stack up to 16, and one craft makes four. A prepared cell never stacks, because each one holds a qubit
of its own. The Qubit Generator takes empty cells from a stack one at a time. Hoppers can feed the left slot and take
the processed cell from the right slot.

## AE2 and Mekanism QIO

Keep **empty cells** in the network. They use just one item type. Send prepared cells from the Gate Station
straight to the [Scanner Dock](scanner_dock.md) or keep them cold in [Qubit Storage](qubit_storage.md).

Each prepared cell carries its own clock. Cells from a single line come out on different ticks, so even
36 identical preparations for one scan use 36 item types. A full scanner load of 252 loose cells takes
all 63 types on each of four 1k ME Item Storage Cells, or 128 types on one QIO Drive and 124 on a second.
The cells keep aging in either network.

<RecipeFor id="qmech:qubit_cell" />

</ResearchLocked>
