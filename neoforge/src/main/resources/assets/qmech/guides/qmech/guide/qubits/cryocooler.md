---
navigation:
  title: Cryocooler
  parent: qubits/qubits.md
  position: 90
  icon: qmech:cryocooler
item_ids:
  - qmech:cryocooler
---

# Cryocooler

<BlockImage id="qmech:cryocooler" scale="4" />

The Cryocooler cools the inside of a [Qubit Storage](qubit_storage.md) to 4 K, where stored qubits keep their energy
for hours instead of minutes. It also keeps a [Niobium Cable](niobium_cable.md) superconducting.

[Theory · Helium cooling and shielding](../theory/cooling.md)

<ResearchLocked research="qmech:superposition">

## Using it

**Automation** — Keep an energy input powered. Use redstone control to pause cooling.
The helium stays in the machine after crafting, so it needs no refills.

The cooler's front is its cold head. Place the cooler against the side of a Qubit Storage and it turns its cold head
onto it. It draws 20 FE/t while cooling storage or cable. Check the panel for the storage temperature.

From room temperature the inside reaches 4 K in about 3 minutes. If the cooler stops, because it runs out of power or
is switched off by redstone, the inside warms back toward the temperature outside, about two thirds of the way every
2 minutes. Keep a little power in reserve: a short outage costs a few kelvin, a long one the whole cooldown.

More coolers on the same storage, each with its cold head against a different face, cool it faster: two take half
the time, three a third. They don't get it colder than 4 K, and each one draws its own power and adds its own noise.

## On a cable

Placed against the side of a Niobium Cable, the cooler turns its cold head onto the cable and runs while the cable is
there. Its panel then shows the cold head's temperature: below 9.2 K it counts toward keeping the cable's run cold,
up to 256 blocks per cooler. From room temperature that takes about 2 minutes, and a cooler that stops warms past
9.2 K within seconds.

## Noise

Check both times on the storage panel. At 4 K, T₁ reaches about 12 hours. The cooler's own noise can keep
T₂ below 20 minutes. Add a [Decoherence Shield](decoherence_shield.md) to keep scanner probes fresh for hours.
[Theory · Decoherence](../theory/decoherence.md) explains both times.

<RecipeFor id="qmech:cryocooler" />

</ResearchLocked>
