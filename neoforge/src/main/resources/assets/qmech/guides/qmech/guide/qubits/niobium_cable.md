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

Niobium Cable is a power cable that loses nothing at all as long as [Cryocoolers](cryocooler.md) keep it below 9.2 K.
It carries up to 1000 FE per tick, five times as much as [Copper Cable](../getting_started/copper_cable.md).

See also: [Resistance and superconductivity](../theory/cables.md)

<ResearchLocked research="qmech:superposition">

## Using it

Niobium Cable connects the same way Copper Cable does. Niobium cables that touch each other form a run, and the whole
run is either cold or warm together.

To cool a run, place Cryocoolers against it. A cooler placed against the side of a cable turns its cold head toward
it. Each cooler keeps up to 256 blocks of the run cold, so a 300-block run needs two, and they can go anywhere along
it. A cooler sitting next to the cable also takes its 20 FE per tick straight from the cable.

From room temperature, a cooler's cold head gets below 9.2 K in about 2 minutes. The whole run stays warm until every
cooler it needs has got that cold, and if a cooler stops, the run goes warm again within a few seconds.

Warm niobium is actually a worse conductor than copper. Each block turns 0.9 % of the power going through it into
heat:

| Cable length | Copper | Warm niobium | Cold niobium |
|---|---|---|---|
| 1 block | 99.9 % | 99.1 % | 100 % |
| 32 blocks | 96.8 % | 74.9 % | 100 % |
| 100 blocks | 90.5 % | 40.5 % | 100 % |

Right-click a niobium cable with an empty hand to see info about its network. Along with the usual numbers, it shows
whether the run is superconducting, and how many of its coolers are cold out of how many it needs.

## Copper or niobium?

A cooled run costs 20 FE per tick for every 256 blocks, no matter how much it carries. Copper instead loses a share of
whatever it carries. Over 256 blocks copper loses 22.6 %, so niobium starts paying for its cooler once the line carries
more than about 89 FE per tick:

| Sent over 256 blocks | Copper delivers | Cold niobium, after its cooler |
|---|---|---|
| 80 FE/t | 61.9 FE/t | 60 FE/t |
| 200 FE/t | 154.8 FE/t | 180 FE/t |

In practice, that means copper for light lines and niobium for heavy trunk lines. Be careful with coolers near a
[Qubit Storage](qubit_storage.md), though: a cooler is a running machine and makes noise.

## Recipe

<RecipeFor id="qmech:niobium_cable" />

</ResearchLocked>
