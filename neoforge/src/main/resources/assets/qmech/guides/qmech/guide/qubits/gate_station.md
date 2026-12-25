---
navigation:
  title: Gate Station
  parent: qubits/qubits.md
  position: 30
  icon: qmech:gate_station
item_ids:
  - qmech:gate_station
---

# The Gate Station

<BlockImage id="qmech:gate_station" scale="4" p:active="true" />

The Gate Station applies a single gate to a qubit without measuring it.

See also: [Qubits and gates](../theory/qubits.md)

<ResearchLocked research="qmech:spin">

Pick a gate with **−** and **+**, and hover over its name for a short description. Rx, Ry, Rz and P also take an angle,
from 0° to 345° in steps of 15°. The station remembers the angle when you switch to another gate and back.

Set it up before you put a cell in. As soon as a [prepared cell](qubit_cell.md) lands in the left slot, a powered
station applies the gate for 50 FE and moves the cell to the right slot. If you want to apply another gate, put the
cell back in.

## Automation

The usual setup takes prepared cells from a Qubit Generator and ejects them into a Measurement Chamber. For refilling
the scanner, set it to **H** and eject into a [Scanner Dock](scanner_dock.md) instead.

## Recipe

<RecipeFor id="qmech:gate_station" />

</ResearchLocked>
