---
navigation:
  title: Qubit Cartridge
  parent: qubits/qubits.md
  position: 15
  icon: qmech:qubit_cartridge
item_ids:
  - qmech:qubit_cartridge
---

# Qubit Cartridge

<ItemImage id="qmech:qubit_cartridge" scale="3" />

A Qubit Cartridge packs 36 [Qubit Cells](qubit_cell.md) into one item, so you can prepare and store them all at once.

See also: [Qubits and gates](../theory/qubits.md)

<ResearchLocked research="qmech:superposition">

Run an empty cartridge through the [Qubit Generator](qubit_generator.md), then the [Gate Station](gate_station.md), the
same way you would a single cell. Each machine does all 36 cells in one go and charges for all of them: 3,600 FE to
prepare a cartridge and 1,800 FE for a gate. If the machine doesn't have that much stored yet, it waits.

All the cells in a cartridge are in the same state and lose coherence together, just as fast as loose ones. A
[Qubit Storage](qubit_storage.md) or a [Dilution Refrigerator](dilution_refrigerator.md) holds one cartridge per slot.

Empty cartridges stack up to 16, and prepared ones don't stack. Machines that work on single qubits, like the
[Measurement Chamber](measurement_chamber.md), only take loose cells.

## Recipe

The Laboratory Workbench only packs empty cells. It won't start while there's a prepared one in the grid.

<RecipeFor id="qmech:qubit_cartridge" />

</ResearchLocked>
