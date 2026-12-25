---
navigation:
  title: Copper Cable
  parent: getting_started/getting_started.md
  position: 15
  icon: qmech:copper_cable
item_ids:
  - qmech:copper_cable
---

# Copper Cable

<BlockImage id="qmech:copper_cable" p:north="true" p:south="true" scale="4" />

Copper Cable moves power from your generators to machines that aren't touching them. Cables that touch each other form
one network. A network takes in up to 200 FE per tick and passes it straight on, so it doesn't store anything itself.

Copper isn't a perfect conductor, though. Each block of cable turns 0.1 % of the power going through it into heat:

| Cable length | Power delivered |
|---|---|
| 1 block | 99.9 % |
| 32 blocks | 96.8 % |
| 100 blocks | 90.5 % |

So if you send 40 FE per tick down 32 blocks of cable, 38.7 FE per tick comes out the other end. It's worth keeping
generators reasonably close to what they power.

A cable connects to any block next to it that takes or gives power. It won't connect to a machine face whose energy is
set to Off in its [Machine Configuration](machine_configuration.md). Power going into the network gets split evenly
between the machines that want it. Each machine only loses what its own path from the generator costs, so machines
closer to the generator lose less.

Right-click a cable with an empty hand to see info about its network. It tells you how many cables and blocks are
connected, plus how much power was carried and lost per tick over the last second.

## Recipe

<RecipeFor id="qmech:copper_cable" />

See also: [Resistance and superconductivity](../theory/cables.md)
