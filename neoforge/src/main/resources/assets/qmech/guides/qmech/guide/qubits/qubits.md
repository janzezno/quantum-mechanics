---
navigation:
  title: Qubits
  position: 80
  icon: qmech:qubit_cell
---

# Qubits

Turn empty cells into |+⟩ probes for the [Quantum Scanner](quantum_scanner.md).
This same line supplies the [Quantum Sensing](superposition.md) experiment.

[Theory · Qubits and gates](../theory/qubits.md)

<ResearchLocked research="qmech:spin">

## Prepare |+⟩

<GameScene zoom="2" interactive={true}>
  <Block id="qmech:qubit_generator" x="0" y="0" z="0" />
  <Block id="qmech:basic_generator" x="1" y="0" z="0" />
  <Block id="qmech:gate_station" x="2" y="0" z="0" />
</GameScene>

1. Put a fueled Basic Generator between a [Qubit Generator](qubit_generator.md) and a [Gate Station](gate_station.md).
2. Put an empty [Qubit Cell](qubit_cell.md) into the Qubit Generator. Take the prepared cell from the right slot.
   Its state is now |0⟩.
3. Set the Gate Station to **H** before inserting the cell. Take it from the right slot. You have prepared |+⟩.

The tooltip still says **Prepared**. Keep track of which gates you applied. Pass the same cell through H once more
and it returns to |0⟩.

To see what |+⟩ does, measure it in a [Measurement Chamber](measurement_chamber.md). The
[Superposition experiment](superposition.md) shows how.

</ResearchLocked>
