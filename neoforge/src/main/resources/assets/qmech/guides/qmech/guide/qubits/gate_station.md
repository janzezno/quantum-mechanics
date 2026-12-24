---
navigation:
  title: Gate Station
  parent: qubits/qubits.md
  position: 30
  icon: qmech:gate_station
item_ids:
  - qmech:gate_station
---

# Gate Station

<BlockImage id="qmech:gate_station" scale="4" p:active="true" />

The Gate Station applies one gate to a qubit without measuring it.

[Theory · Qubits and gates](../theory/qubits.md)

<ResearchLocked research="qmech:spin">

Choose the gate with **−** and **+**. Hover over the gate name for a hint. For Rx, Ry, Rz and P, set the angle
from 0° to 345° in 15° steps. The machine remembers the angle when you switch gates.

**Choose the settings first.** As soon as a [prepared cell](qubit_cell.md) goes into the left slot, the powered
station applies the gate for 50 FE. Take the cell from the right slot. To apply another gate, feed it back in.

**Automation** — Feed prepared cells from a Qubit Generator and eject them to a Measurement Chamber.
For scanner refills, choose **H** and eject to a [Scanner Dock](scanner_dock.md).

<RecipeFor id="qmech:gate_station" />

</ResearchLocked>
