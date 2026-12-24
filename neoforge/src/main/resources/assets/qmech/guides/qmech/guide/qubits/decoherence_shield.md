---
navigation:
  title: Decoherence Shield
  parent: qubits/qubits.md
  position: 100
  icon: qmech:decoherence_shield
item_ids:
  - qmech:decoherence_shield
---

# Decoherence Shield

<BlockImage id="qmech:decoherence_shield" scale="4" />

The Decoherence Shield keeps electromagnetic noise away from the cells in a [Qubit Storage](qubit_storage.md).

[Theory · Helium cooling and shielding](../theory/cooling.md)

<ResearchLocked research="qmech:superposition">

## Using it

Place a shield so that it touches a Qubit Storage, on any face. Only a hundredth of the noise outside then reaches the
cells inside, the noise of a [Cryocooler](cryocooler.md) beside it and of lightning included. It needs no power. One
shield is all a storage takes: a second one touching it does nothing more.

A shield does nothing about heat. On its own it helps a storage near running machines get back the T₂ of quiet
surroundings, 20 minutes in plains. With a Cryocooler as well, T₂ at 4 K grows to many hours.

<RecipeFor id="qmech:decoherence_shield" />

</ResearchLocked>
