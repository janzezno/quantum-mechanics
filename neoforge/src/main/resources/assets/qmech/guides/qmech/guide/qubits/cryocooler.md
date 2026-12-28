---
navigation:
  title: Cryocooler
  parent: qubits/qubits.md
  position: 90
  icon: qmech:cryocooler
item_ids:
  - qmech:cryocooler
---

# The Cryocooler

<BlockImage id="qmech:cryocooler" scale="4" />

The Cryocooler cools the inside of a [Qubit Storage](qubit_storage.md) down to 4 K, where stored qubits hold on to
their energy for hours instead of minutes. It does the same for the scanner in a [Scanner Dock](scanner_dock.md), and can
also keep a [Niobium Cable](niobium_cable.md) superconducting.

See also: [Helium cooling and shielding](../theory/cooling.md)

<ResearchLocked research="qmech:superposition">

## Using it

The front of the cooler is its cold head. Place the cooler against the side of a Qubit Storage or Scanner Dock and it
turns its cold head toward it. It uses 20 FE/t while it's cooling a storage, a dock or a cable. The panel shows the
temperature inside.

Starting from room temperature, the inside gets down to 4 K in about 3 minutes. If the cooler stops, either because it
ran out of power or because redstone switched it off, the inside warms back up toward the outside temperature, about
two thirds of the way every 2 minutes. It's worth keeping a bit of power in reserve: a short outage costs you a few
kelvin, but a long one costs you the whole cooldown.

You can put more coolers on the same storage or dock, each with its cold head on a different face, to cool it faster. Two take
half the time and three take a third. They won't get it any colder than 4 K though, and each one uses its own power
and adds its own noise.

The helium stays inside the cooler after it's crafted, so it never needs refilling.

## On a cable

Placed against the side of a Niobium Cable, the cooler turns its cold head toward the cable and runs for as long as
the cable is there. Its panel then shows the temperature of the cold head. Below 9.2 K it counts toward keeping the
cable's run cold, for up to 256 blocks per cooler. Getting there from room temperature takes about 2 minutes, and a
cooler that stops warms back past 9.2 K within seconds.

## Noise

Keep an eye on both times on the storage panel. At 4 K, T₁ goes up to about 12 hours, but the cooler's own noise can
hold T₂ below 20 minutes. Add a [Decoherence Shield](decoherence_shield.md) and scanner probes stay fresh for hours.
[Decoherence](../theory/decoherence.md) in the Theory chapter explains both times.

## Automation

Keep an energy input powered. Redstone control can be used to pause the cooling.

## Recipe

<RecipeFor id="qmech:cryocooler" />

</ResearchLocked>
