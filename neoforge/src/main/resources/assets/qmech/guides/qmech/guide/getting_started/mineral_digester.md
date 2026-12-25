---
navigation:
  title: Mineral Digester
  parent: getting_started/getting_started.md
  position: 60
  icon: qmech:mineral_digester
item_ids:
  - qmech:mineral_digester
---

# The Mineral Digester

<BlockImage id="qmech:mineral_digester" scale="4" />

The Mineral Digester dissolves ores in hot acid to get at the materials used for solar cells and cooling. Each batch
takes 10 seconds at 20 FE/t. It pauses if the power runs out or the output is full.

| Input | Out 1 | Out 2 |
|---|---|---|
| 4 Raw Copper | 4 Copper Ingots | 1 [Selenium](selenium.md) |
| 4 Raw Monazite and 1 [Gas Canister](monazite.md) | 2 Rare Earth Oxide | 1 Helium Canister |

The digester runs hot. Just like a furnace, a running digester warms up the blocks around it, and that shortens the
coherence of any qubits you keep nearby.

## Automation

Minerals and empty canisters both go in through an **In** face and get sorted into their own slots. In
[Side Config](machine_configuration.md) you can point **Out 1** and **Out 2** at two different chests and turn on
**Eject**, or use plain **Out** if one pipe should carry both products.

## Recipe

<RecipeFor id="qmech:mineral_digester" />

See also: [Helium cooling and shielding](../theory/cooling.md)
