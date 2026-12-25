---
navigation:
  title: Qubits
  position: 80
  icon: qmech:qubit_cell
---

# Qubits

This chapter is about turning empty cells into |+⟩ probes for the [Quantum Scanner](quantum_scanner.md). The same
machines also supply the cells for the [Quantum Sensing](superposition.md) experiment.

See also: [Qubits and gates](../theory/qubits.md)

<ResearchLocked research="qmech:spin">

## Preparing |+⟩

<GameScene zoom="2" interactive={true}>
  <Block id="qmech:qubit_generator" x="0" y="0" z="0" />
  <Block id="qmech:basic_generator" x="1" y="0" z="0" />
  <Block id="qmech:gate_station" x="2" y="0" z="0" />
</GameScene>

1. Put a Basic Generator with fuel in it between a [Qubit Generator](qubit_generator.md) and a
   [Gate Station](gate_station.md).
2. Put an empty [Qubit Cell](qubit_cell.md) in the Qubit Generator and take the prepared cell out of the right slot.
   It's now in the state |0⟩.
3. Set the Gate Station to **H** before you put the cell in, then take it out of the right slot. That cell is now |+⟩.

The tooltip will still just say **Prepared**, so you'll have to keep track of which gates you've applied yourself. If
you run the same cell through H a second time, it goes back to |0⟩.

To see what |+⟩ actually does, measure it in a [Measurement Chamber](measurement_chamber.md). The
[Superposition experiment](superposition.md) walks you through it.

</ResearchLocked>
