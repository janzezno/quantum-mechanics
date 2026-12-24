---
navigation:
  title: Scanner Dock
  parent: qubits/qubits.md
  position: 120
  icon: qmech:scanner_dock
item_ids:
  - qmech:scanner_dock
---

# Scanner Dock

The Scanner Dock reloads a [Quantum Scanner](quantum_scanner.md) from a hopper or pipe and returns its empty
[Qubit Cells](qubit_cell.md). The dock needs no FE.

[Theory · Ramsey sensing](../theory/scanner.md)

<ResearchLocked research="qmech:superposition">

Put the scanner in the middle slot. Feed prepared |+⟩ cells into the left slot and take empty cells from the right
in stacks of up to 16. Only you can move the scanner. The dock loads one cell per tick while the magazine has room.
One more can wait in the input. Every 36 loaded cells give you a scan, up to seven scans.

## Automatic refill

Arrange these four blocks in a square, viewed from above. Point the hopper into the Qubit Generator.

| Left | Right |
|---|---|
| Qubit Generator | Gate Station |
| Hopper | Scanner Dock |

1. Power the [Qubit Generator](qubit_generator.md) and [Gate Station](gate_station.md). Set the gate to **H**.
2. In [Side Config](../getting_started/machine_configuration.md), turn **Eject** on for all three machines.
   Set one item face on each to **Out**. The generator points to the gate, the gate to the dock, and the dock
   to the hopper. Set each receiving face to **In** to keep cells moving in one direction.
3. Put empty cells in the hopper for the first fill. After a trip, dock the scanner again. Its spent shells
   go through the hopper, the generator prepares |0⟩ and the gate turns it into |+⟩.
4. Take the scanner when **Scans ready** shows enough for your trip. Cells keep aging in the dock, so fill it
   just before you leave.

If the magazine is full of spent cells and the right slot fills up, make room for the empty cells to leave.
The dock accepts any prepared state. Check the gate setting if the scanner reports the wrong state.

<RecipeFor id="qmech:scanner_dock" />

</ResearchLocked>
