---
navigation:
  title: Monazite
  parent: getting_started/getting_started.md
  position: 50
  icon: qmech:raw_monazite
item_ids:
  - qmech:monazite_ore
  - qmech:deepslate_monazite_ore
  - qmech:raw_monazite
  - qmech:raw_monazite_block
  - qmech:monazite_dust
  - qmech:rare_earth_oxide
  - qmech:gas_canister
  - qmech:helium_canister
---

# Monazite

<Row>
  <BlockImage id="qmech:monazite_ore" scale="3" />
  <BlockImage id="qmech:deepslate_monazite_ore" scale="3" />
  <ItemImage id="qmech:raw_monazite" scale="3" />
  <ItemImage id="qmech:monazite_dust" scale="3" />
</Row>

Monazite is a mineral you crack in the [Mineral Digester](mineral_digester.md) to get Rare Earth Oxide and helium for
cooling.

It's rarer than niobium. The ore generates in stone and deepslate between Y −32 and Y 64 and is most common around
Y 16. Mining it drops Raw Monazite, with more if you use Fortune, and nine Raw Monazite pack into a Block of Raw
Monazite.

If you have Mekanism, the Enrichment Chamber turns one ore into two Monazite Dust, three Raw Monazite into four, and a
Block of Raw Monazite into twelve. The digester accepts the dust the same as Raw Monazite.

## Rare earths and helium

<Row>
  <ItemImage id="qmech:rare_earth_oxide" scale="3" />
  <ItemImage id="qmech:gas_canister" scale="3" />
  <ItemImage id="qmech:helium_canister" scale="3" />
</Row>

Smelting monazite in a furnace would just let the helium escape. Instead, the [Mineral Digester](mineral_digester.md)
cracks it in hot acid, catches the helium that comes out in a Gas Canister, and leaves the rare earths behind as Rare
Earth Oxide. It takes four Raw Monazite to fill one canister.

<Recipe id="qmech:mineral_digesting/monazite" />

Gas Canisters are steel bottles with a copper valve, made in the [Laboratory Workbench](laboratory_workbench.md). Full
ones have a brown band on them, which is the colour gas suppliers use for helium.

<RecipeFor id="qmech:gas_canister" />

See also: [Helium cooling and shielding](../theory/cooling.md)
