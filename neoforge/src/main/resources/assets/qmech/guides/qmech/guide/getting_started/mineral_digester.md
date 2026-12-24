---
navigation:
  title: Mineral Digester
  parent: getting_started/getting_started.md
  position: 60
  icon: qmech:mineral_digester
item_ids:
  - qmech:mineral_digester
---

# Mineral Digester

<BlockImage id="qmech:mineral_digester" scale="4" />

Process minerals for solar cells and cooling equipment. Each batch needs 20 FE/t for 10 seconds.
A power cut or a full output pauses the batch.

| Input | Out 1 | Out 2 |
|---|---|---|
| 4 Raw Copper | 4 Copper Ingots | 1 [Selenium](selenium.md) |
| 4 Raw Monazite and 1 [Gas Canister](monazite.md) | 2 Rare Earth Oxide | 1 Helium Canister |

**Automation** — Feed minerals and empty canisters through an **In** face. They sort into separate slots.
In [Side Config](machine_configuration.md), point **Out 1** and **Out 2** at separate chests and enable **Eject**.
Use **Out** for a single pipe carrying both products.

The digester runs hot. Like a furnace, a running digester warms the blocks around it, which shortens the coherence of
qubits kept nearby.

<RecipeFor id="qmech:mineral_digester" />

[Theory · Helium cooling and shielding](../theory/cooling.md)
