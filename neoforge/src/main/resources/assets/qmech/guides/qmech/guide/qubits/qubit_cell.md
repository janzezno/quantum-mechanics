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

A Qubit Cell holds a single qubit so you can carry it from one machine to another. Cells can be reused after a scan.

See also: [Qubits and gates](../theory/qubits.md)

<ResearchLocked research="qmech:spin">

A new cell is **Empty**. Run it through the [Qubit Generator](qubit_generator.md) to prepare it, and it becomes
**Prepared**, meaning it now holds a qubit. From there the [Gate Station](gate_station.md) can change its state.

Empty cells stack up to 16, and one craft gives you four. Prepared cells never stack, because each one holds its own
qubit. The one exception is a new pair from the [Entanglement Source](entanglement_source.md), which comes out as a
stack of two. The Qubit Generator takes empty cells off a stack one at a time. Hoppers can feed its left slot and pull the
finished cell out of its right slot.

## AE2 and Mekanism QIO

It's fine to keep **empty cells** in a storage network, since they all count as one item type. Prepared cells are
better sent straight from the Gate Station to a [Scanner Dock](scanner_dock.md), or kept cold in a
[Qubit Storage](qubit_storage.md).

The reason is that each prepared cell carries its own clock. Cells from the same line come out on different ticks, so
even 36 identical preparations for a single scan take up 36 item types. A full scanner load of 252 loose cells would
fill all 63 types on each of four 1k ME Item Storage Cells, or 128 types on one QIO Drive plus 124 on a second. The
cells also keep aging while they're in either network.

## Recipe

<RecipeFor id="qmech:qubit_cell" />

</ResearchLocked>
