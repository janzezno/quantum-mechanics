---
navigation:
  title: Dilution Refrigerator
  parent: qubits/qubits.md
  position: 105
  icon: qmech:dilution_refrigerator
item_ids:
  - qmech:dilution_refrigerator
  - qmech:cryostat_casing
  - qmech:mixing_chamber
---

# The Dilution Refrigerator

The Dilution Refrigerator is a 3 × 3 × 3 cryostat with one empty block in the middle. It's built from 24 Cryostat
Casings, a Mixing Chamber, and the Dilution Refrigerator block itself, which acts as the controller.

See also: [Helium cooling and shielding](../theory/cooling.md)

<ResearchLocked research="qmech:superposition">

## Building it

<GameScene zoom="2.5" interactive={true}>
  <DilutionRefrigerator />
</GameScene>

First decide which side of the **3 × 3** base is the front. Then build it layer by layer:

1. On the bottom layer, put the Mixing Chamber in the middle of the front row and fill the other eight spaces with
   Cryostat Casings.
2. On the middle layer, put the controller directly on top of the Mixing Chamber. Place it while standing in front of
   it so the dial faces you. Fill the rest of the layer with seven casings, leaving the space behind the controller
   empty.
3. Cover the whole top layer with nine casings.

The block in the centre has to stay empty. Anything in there, even a torch, breaks the structure.

## Parts

The [Laboratory Workbench](../getting_started/laboratory_workbench.md) makes Cryostat Casings four at a time. You need
six batches, which take 24 iron, 6 niobium and 6 [Copper Cable](../getting_started/copper_cable.md) altogether. That's
exactly one craft of cable.

<RecipeFor id="qmech:cryostat_casing" />

The Mixing Chamber needs two full [Helium Canisters](../getting_started/monazite.md), and the controller is built
around a [Cryocooler](cryocooler.md).

<RecipeFor id="qmech:mixing_chamber" />

<RecipeFor id="qmech:dilution_refrigerator" />

</ResearchLocked>
