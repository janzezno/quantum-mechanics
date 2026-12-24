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

Carries power from generators to machines that don't touch them. Touching cables form one network, which takes in up
to 200 FE per tick and hands it straight on: it stores nothing.

Copper isn't a perfect conductor. Every block of cable turns 0.1 % of the power passing through it into heat:

| Cable length | Power delivered |
|---|---|
| 1 block | 99.9 % |
| 32 blocks | 96.8 % |
| 100 blocks | 90.5 % |

So 40 FE per tick sent down 32 blocks arrives as 38.7 FE per tick. Keep generators close to the machines they feed.

A cable connects to every block beside it that takes or gives power. A machine face whose energy is set to Off in its
[Machine Configuration](machine_configuration.md) doesn't connect. Power pushed into the network is split evenly among
the machines that want it, and each loses only what its own path from the generator costs, so a nearer machine loses
less.

Right-click a cable with an empty hand to read its network: how many cables and blocks it connects, and the power it
carried and lost per tick over the last second.

<RecipeFor id="qmech:copper_cable" />

[Theory · Resistance and superconductivity](../theory/cables.md)
