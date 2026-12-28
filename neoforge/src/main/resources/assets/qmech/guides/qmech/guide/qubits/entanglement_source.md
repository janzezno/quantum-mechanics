---
navigation:
  title: Entanglement Source
  parent: qubits/qubits.md
  position: 106
  icon: qmech:entanglement_source
item_ids:
  - qmech:entanglement_source
---

# The Entanglement Source

The Entanglement Source turns two empty Qubit Cells into an entangled pair: two qubits that share one state, so
measuring one decides what the other will show. It is built into the wall of a
[Dilution Refrigerator](dilution_refrigerator.md), because entangling only works at millikelvin.

See also: [Helium cooling and shielding](../theory/cooling.md) and
[Entanglement and Bell's inequality](../theory/entanglement.md)

<ResearchLocked research="qmech:superposition">

## Setting it up

Build the source into the shell of a Dilution Refrigerator in place of any Cryostat Casing, facing out. A refrigerator
can hold several. The source starts working once the cryostat forms and runs, and stops whenever the refrigerator
stops.

Each pair takes two [empty Qubit Cells](qubit_cell.md) and 2,000 FE, and takes 2 seconds. The source runs on the
refrigerator's power, at 50 FE per tick, so it needs no cable of its own. Cooling comes first: when the refrigerator
runs low, the source waits. Cells go in through the source's own faces, like any machine's, and pairs come out of the
bottom slot.

## Pair quality

The source couples the two qubits through a resonator inside the cryostat. A thermal photon in that resonator during
the operation scrambles the pair, so the panel shows the **pair quality**: the share of each pair that comes out
entangled. It depends only on the temperature inside the refrigerator.

| Inside | Pair quality |
|---|---|
| 20 mK | 100 % |
| 100 mK | 83 % |
| 130 mK | 71 % |
| 4 K | 0.3 % |

Pairs made above 130 mK are too noisy for a [Bell test](bell_test_apparatus.md), however many of them you measure. The panel says when it's cold
enough. A refrigerator that has just started precooling makes useless pairs, so wait for it to get below 130 mK
before feeding cells in.

## Pair cells

Both cells of a pair come out as **one stack of two**, labelled **Entangled pair** with a four-digit tag that both
cells share. Split the stack to send the halves to different places. The two cells are identical until a machine
first reads one of them, so it doesn't matter which one goes where.

Each half keeps aging where it is, on its own clock. Measuring one half in a
[Measurement Chamber](measurement_chamber.md) collapses its partner wherever that partner is, even in an unloaded
chunk, but nothing about the partner's cell changes until a machine reads it. A measured cell loses its tag, and so
does a cell the [Qubit Generator](qubit_generator.md) resets.

A machine slot holds one prepared cell, so hoppers and shift-clicks split a pair's stack for you.

## Recipe

<RecipeFor id="qmech:entanglement_source" />

</ResearchLocked>
