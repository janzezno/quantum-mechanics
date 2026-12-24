---
navigation:
  title: "Quantum Sensing: Superposition"
  parent: qubits/qubits.md
  position: 50
  icon: qmech:measurement_chamber
---

# Quantum Sensing: Superposition

Unlock the [Quantum Scanner](quantum_scanner.md), its [Dock](scanner_dock.md), the [Bloch Viewer](bloch_viewer.md),
cold storage and superconducting cable. The **superposition experiment** needs two batches of |+⟩ cells.

[Theory · Superposition and measurement](../theory/measurement.md)

<ResearchLocked research="qmech:spin">

## The setup

Each run needs 300 freshly prepared cells, so let hoppers carry them through the machines.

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

1. Fill the top chest with [Qubit Cells](qubit_cell.md), empty or used.
2. A hopper under the chest feeds them into a [Qubit Generator](qubit_generator.md), which resets each to |0⟩.
3. A hopper under the Qubit Generator takes each cell and passes it sideways into a [Gate Station](gate_station.md)
   set to **H**.
4. A hopper under the Gate Station passes the cell on into a [Measurement Chamber](measurement_chamber.md).
5. A hopper under the chamber drops the measured cells into the bottom chest.
6. Two fueled Basic Generators in the corners of the steps power all three machines.

A chest of 27 cells runs through in about 25 seconds, so a run of 300 takes about 4½ minutes. Carry the
measured cells back up to the top chest, or close the loop with droppers, until the chamber has counted 300.

## The two runs

**Random along Z.** Set the chamber to **Z**. About half the cells give |0⟩ and half |1⟩, so ⟨Z⟩ stays close to 0.
Record the run once its checklist says it passes.

**Consistent along X.** Set the chamber to **X**, which starts a new run. With fresh cells, expect ⟨X⟩ near +1.
Record this run too.

Analyse both records at your Research Station. Feed fresh cells from the Gate Station into a Scanner Dock
for your first ore hunt.

</ResearchLocked>
