---
navigation:
  title: "Quantum Sensing: Superposition"
  parent: qubits/qubits.md
  position: 50
  icon: qmech:measurement_chamber
---

# Quantum Sensing: Superposition

Quantum Sensing unlocks the [Quantum Scanner](quantum_scanner.md) and its [Dock](scanner_dock.md), cold storage and
superconducting cable. The **superposition experiment** for it needs
two batches of |+⟩ cells.

See also: [Superposition and measurement](../theory/measurement.md)

<ResearchLocked research="qmech:spin">

## The setup

Each run needs 300 freshly prepared cells, so you'll want hoppers to carry them through the machines for you.

<GameScene zoom="2" interactive={true}>
  <Block id="minecraft:chest" x="0" y="6" z="0" />
  <Block id="minecraft:hopper" x="0" y="5" z="0" p:facing="down" />
  <Block id="qmech:qubit_generator" x="0" y="4" z="0" />
  <Block id="qmech:basic_generator" x="1" y="4" z="0" />
  <Block id="minecraft:hopper" x="0" y="3" z="0" p:facing="east" />
  <Block id="qmech:gate_station" x="1" y="3" z="0" />
  <Block id="qmech:basic_generator" x="2" y="3" z="0" />
  <Block id="minecraft:hopper" x="1" y="2" z="0" p:facing="east" />
  <Block id="qmech:measurement_chamber" x="2" y="2" z="0" />
  <Block id="minecraft:hopper" x="2" y="1" z="0" p:facing="down" />
  <Block id="minecraft:chest" x="2" y="0" z="0" />
</GameScene>

1. Fill the top chest with [Qubit Cells](qubit_cell.md). Empty or used ones are both fine.
2. A hopper under the chest feeds them into a [Qubit Generator](qubit_generator.md), which resets each one to |0⟩.
3. A hopper under the Qubit Generator takes each cell and passes it sideways into a [Gate Station](gate_station.md)
   set to **H**.
4. A hopper under the Gate Station passes the cell on into a [Measurement Chamber](measurement_chamber.md).
5. A hopper under the chamber drops the measured cells into the bottom chest.
6. Two Basic Generators with fuel, tucked into the corners of the steps, power all three machines.

A chest of 27 cells takes about 25 seconds to get through, so a run of 300 takes around 4½ minutes. Carry the measured
cells back up to the top chest, or close the loop with droppers, until the chamber has counted 300.

If you want to see the state you're making first, send a few cells through a [Bloch Viewer](bloch_viewer.md) in place
of the chamber.

## The two runs

For the first run, set the chamber to **Z**. About half the cells come out |0⟩ and half |1⟩, so ⟨Z⟩ stays close to 0.
The result along Z is completely random. Record the run once the checklist says it passes.

For the second run, set the chamber to **X**, which starts a new run. Along X the same cells give the same answer every
time, so with fresh cells ⟨X⟩ should be near +1. Record this run too.

Analyse both records at your Research Station. After that, send fresh cells from the Gate Station into a Scanner Dock
and go on your first ore hunt.

</ResearchLocked>
