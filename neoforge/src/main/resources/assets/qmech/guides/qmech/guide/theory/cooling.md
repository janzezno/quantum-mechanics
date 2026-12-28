---
navigation:
  title: Helium cooling and shielding
  parent: theory/theory.md
  position: 100
  icon: qmech:cryocooler
---

# Helium cooling and shielding

Monazite is a honey-brown phosphate of the rare-earth metals, like cerium, lanthanum and neodymium. It also contains a
little thorium. Over a billion years the thorium has been alpha decaying, and since each alpha particle is a helium
nucleus, the crystals have slowly filled up with trapped helium. That's where the lab gets its helium from, and helium
is what cryogenics runs on.

## The helium cycle

A closed-cycle cryocooler compresses helium gas and then lets it expand again at the cold head. Expanding cools the
gas down, and the cold gas takes heat out of whatever the cold head is touching. The same helium goes around and
around, so it never runs out.

Each extra cold head removes more heat per second, but they all bottom out at the same 4 K. So adding a second cooler
halves the wait without making it any colder in the end.

## Shielding

A shield is a can of mu-metal, an alloy that pulls magnetic field lines into itself and leads them around the space
inside. Around that is a copper mesh that blocks electric fields. Inside the mu-metal there's another can made of
niobium, which turns superconducting when it's cold and pushes out whatever field is left.

## Dilution

Below about 1 K, a cryocooler has nothing left to give. A dilution refrigerator goes further with a mixture of the two
helium isotopes. When it's cold enough, the mixture splits into two layers: almost pure helium-3 on top and helium-4
below, with a little helium-3 dissolved in it. Pumping helium-3 out of the lower layer pulls more across the boundary,
and like a liquid evaporating, each atom that crosses takes heat with it. That happens in the mixing chamber.

The cooling power falls as T², and so does the heat the metal around it can hold. So the closer it gets, the slower it
goes, and a running refrigerator closes the gap between T² and its base by about two thirds every 20 seconds.

## Thermal photons

Anything that couples two qubits, such as the wiring and resonators between them, holds photons just because it's
warm. In a 5 GHz mode there are about 1,200 at room temperature, 16 at 4 K, 0.1 at 100 mK, and practically none at
10 mK. Every stray photon can kick a qubit's phase in the middle of an operation that should entangle them. A single
stored cell barely notices, but entangling needs millikelvin.

A mode at temperature T is empty with probability 1/(1 + n̄). The coupler in an
[Entanglement Source](../qubits/entanglement_source.md) has two such modes, and a pair comes out cleanly entangled only
when both are empty, so its quality is 1/(1 + n̄)². Otherwise the pair is scrambled into noise. A Bell test can tell
the two apart only while the quality is above 1/√2, about 71 %, which is reached below 130 mK.

To try this in the lab, see the [Cryocooler](../qubits/cryocooler.md) and the
[Dilution Refrigerator](../qubits/dilution_refrigerator.md).
