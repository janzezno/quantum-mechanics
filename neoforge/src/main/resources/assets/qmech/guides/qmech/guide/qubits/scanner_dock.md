---
navigation:
  title: Scanner Dock
  parent: qubits/qubits.md
  position: 120
  icon: qmech:scanner_dock
item_ids:
  - qmech:scanner_dock
---

# The Scanner Dock

The Scanner Dock reloads a [Quantum Scanner](quantum_scanner.md) from a hopper or pipe and sends its empty
[Qubit Cells](qubit_cell.md) back out. It doesn't need FE.

See also: [Ramsey sensing](../theory/scanner.md)

<ResearchLocked research="qmech:superposition">

The scanner goes in the middle slot. Prepared |+⟩ cells go in the left slot, and empty cells come out of the right slot
in stacks of up to 16. Only players can put the scanner in or take it out.

While the magazine has room, the dock loads one cell per tick, and one more can wait in the input slot. Every 36 cells
loaded is one scan, up to seven scans.

## Keeping it cold

Cells age in the dock as they would in a [Qubit Storage](qubit_storage.md), and the same two blocks slow that down. Put
a [Cryocooler](cryocooler.md) against one side of the dock and a [Decoherence Shield](decoherence_shield.md) on any other
face, and a full scanner stays ready for hours, so you can grab it whenever you leave. The bottom line of the panel shows
the temperature inside and how long the cells last at it. A cell waiting in the left slot is still warm.

The cooler takes about 3 minutes to get the dock down to 4 K. Without a shield its own noise wears the cells out about
as fast as leaving them warm. Once you take the scanner out, its cells age like any others.

## Automatic refill

Set up these four blocks in a square (as seen from above), with the hopper pointing into the Qubit Generator:

| Left | Right |
|---|---|
| Qubit Generator | Gate Station |
| Hopper | Scanner Dock |

1. Power the [Qubit Generator](qubit_generator.md) and the [Gate Station](gate_station.md), and set the gate to **H**.
2. In [Side Config](../getting_started/machine_configuration.md), turn **Eject** on for all three machines and set one
   item face on each to **Out**: the generator's toward the gate, the gate's toward the dock, and the dock's toward the
   hopper. Set each receiving face to **In** so the cells only go around one way.
3. For the first fill, put empty cells in the hopper. After that, just dock the scanner when you get back from a trip.
   Its spent cells go through the hopper, the generator prepares them in |0⟩, and the gate turns them into |+⟩.
4. Take the scanner once **Scans ready** shows enough for your trip. In a warm dock the
   cells keep aging, so fill it right before you leave or keep it cold.

If the magazine is full of spent cells and the right slot fills up, make some room so the empty cells can leave. The
dock will accept cells in any prepared state, so if the scanner complains about the wrong state, check what the gate is
set to.

## Recipe

<RecipeFor id="qmech:scanner_dock" />

</ResearchLocked>
