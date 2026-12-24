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

# Dilution Refrigerator

The Dilution Refrigerator is a 3 × 3 × 3 cryostat with one empty block at its centre. It is built from 24 Cryostat
Casings, a Mixing Chamber and the Dilution Refrigerator block, which is its controller.

[Theory · Helium cooling and shielding](../theory/cooling.md)

<ResearchLocked research="qmech:superposition">

## Assembly

<GameScene zoom="2.5" interactive={true}>
  <DilutionRefrigerator />
</GameScene>

Choose the front of a **3 × 3** base.

1. **Bottom** — Place the Mixing Chamber in the middle of the front row. Fill the other eight spaces with Cryostat
   Casings.
2. **Middle** — Place the controller directly over the Mixing Chamber, standing in front of it so its dial faces you.
   Fill the rest of the layer with seven casings, but leave the space behind the controller empty.
3. **Top** — Cover the whole layer with nine casings.

The centre must stay empty. Any block there, even a torch, breaks the structure.

## Parts

Cryostat Casings come in batches of four from the [Laboratory Workbench](../getting_started/laboratory_workbench.md).
All six batches take 24 iron, 6 niobium and 6 [Copper Cable](../getting_started/copper_cable.md), which is one
cable craft.

<RecipeFor id="qmech:cryostat_casing" />

The Mixing Chamber takes two full [Helium Canisters](../getting_started/monazite.md). The controller is built around
a [Cryocooler](cryocooler.md).

<RecipeFor id="qmech:mixing_chamber" />

<RecipeFor id="qmech:dilution_refrigerator" />

</ResearchLocked>
