---
navigation:
  title: Decoherence Shield
  parent: qubits/qubits.md
  position: 100
  icon: qmech:decoherence_shield
item_ids:
  - qmech:decoherence_shield
---

# The Decoherence Shield

<BlockImage id="qmech:decoherence_shield" scale="4" />

The Decoherence Shield keeps electromagnetic noise away from the cells in a [Qubit Storage](qubit_storage.md) or
a [Scanner Dock](scanner_dock.md).

See also: [Helium cooling and shielding](../theory/cooling.md)

<ResearchLocked research="qmech:superposition">

## Using it

Place the shield touching a Qubit Storage or Scanner Dock, on any face. After that only a hundredth of the outside noise gets through
to the cells, and that includes noise from a [Cryocooler](cryocooler.md) next to it and from lightning. It doesn't need
power. A storage only ever needs one shield. A second one touching it doesn't add anything.

The shield doesn't do anything about heat. On its own, it lets a storage sitting near running machines get back the T₂
it would have somewhere quiet, which is 20 minutes in plains. Combined with a Cryocooler, T₂ at 4 K goes up to many
hours.

## Recipe

<RecipeFor id="qmech:decoherence_shield" />

</ResearchLocked>
