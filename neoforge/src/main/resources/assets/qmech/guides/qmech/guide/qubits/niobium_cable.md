---
navigation:
  title: Niobium Cable
  parent: qubits/qubits.md
  position: 95
  icon: qmech:niobium_cable
item_ids:
  - qmech:niobium_cable
---

# Niobium Cable

<BlockImage id="qmech:niobium_cable" p:north="true" p:south="true" scale="4" />

A power cable that loses nothing at all while [Cryocoolers](cryocooler.md) keep it below 9.2 K, and carries up to
1000 FE per tick, five times as much as [Copper Cable](../getting_started/copper_cable.md).

[Theory · Resistance and superconductivity](../theory/cables.md)

<ResearchLocked research="qmech:superposition">

## Using it

Niobium Cable connects like Copper Cable. Touching niobium cables form a run, and a run is either cold or warm as a
whole.

To cool a run, place Cryocoolers against it: a cooler placed against the side of a cable turns its cold head onto it.
Each cooler keeps up to 256 blocks of the run cold, so a run of 300 blocks needs two. They can sit anywhere along the
run. A cooler beside the cable also takes its 20 FE per tick from it.

From room temperature a cooler's cold head gets below 9.2 K in about 2 minutes. Until every cooler the run needs is
that cold, the whole run is warm. If a cooler stops, the run goes warm again within a few seconds.

Warm niobium is a worse conductor than copper. Each block turns 0.9 % of the power passing through it into heat:

| Cable length | Copper | Warm niobium | Cold niobium |
|---|---|---|---|
| 1 block | 99.9 % | 99.1 % | 100 % |
| 32 blocks | 96.8 % | 74.9 % | 100 % |
| 100 blocks | 90.5 % | 40.5 % | 100 % |

Right-click a niobium cable with an empty hand to read its network. The reading also says whether its run is
superconducting, how many of its coolers are cold and how many it needs.

## Copper or niobium?

A cooled run costs 20 FE per tick for every 256 blocks, whatever it carries. Copper costs a share of what it carries.
Over 256 blocks copper loses 22.6 %, so niobium pays for its cooler once the line carries more than about 89 FE per
tick:

| Sent over 256 blocks | Copper delivers | Cold niobium, after its cooler |
|---|---|---|
| 80 FE/t | 61.9 FE/t | 60 FE/t |
| 200 FE/t | 154.8 FE/t | 180 FE/t |

Keep light lines copper and run heavy trunk lines in niobium. Mind the coolers' noise near a [Qubit
Storage](qubit_storage.md): a cooler is a running machine.

<RecipeFor id="qmech:niobium_cable" />

</ResearchLocked>
