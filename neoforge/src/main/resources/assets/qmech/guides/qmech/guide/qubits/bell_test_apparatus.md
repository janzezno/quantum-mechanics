---
navigation:
  title: Bell Test Apparatus
  parent: qubits/qubits.md
  position: 107
  icon: qmech:bell_test_apparatus
item_ids:
  - qmech:bell_test_apparatus
---

# The Bell Test Apparatus

<BlockImage id="qmech:bell_test_apparatus" scale="4" p:active="true" />

The Bell Test Apparatus measures [entangled pairs](entanglement_source.md) and works out S, a number that can't average
more than 2 if the two cells of each pair settled their answers in advance. Well-made pairs get past it.

See also: [Entanglement and Bell's inequality](../theory/entanglement.md)

<ResearchLocked research="qmech:superposition">

## Running a batch

The two cells of a pair go in the two slots on the left. They have to carry the same pair tag, and shift-clicking a pair's
stack puts one in each slot. Every pair costs 100 FE. The measured cells come out of the slot on the right as
[empty cells](qubit_cell.md), ready for the Entanglement Source again.

A batch is 100, 200, 400 or 800 pairs. You choose the size and the angles first, and both are locked from the first pair
on. The result appears after the last pair and stays until you press **New batch**. Pressing it earlier throws away the
pairs measured so far.

## Angles

Side A measures the first cell at A1 or A2, and side B measures the second one at B1 or B2. The apparatus picks one angle
per side at random for each pair, and every combination gets a quarter of the batch.

All four angles start at 0°. Perfect pairs then agree every time, and S comes out at exactly 2. To get more, each A angle
has to sit between the B angles so that three of the four combinations agree often and A2 with B2 mostly disagrees. The
best you can do is 45° between neighbours:

| A1 | A2 | B1 | B2 | S with perfect pairs |
|---|---|---|---|---|
| 0° | 0° | 0° | 0° | 2 |
| 0° | 90° | 45° | −45° | 2.83 |

## Reading the result

The four numbers on the left show how often the two sides agreed at each combination: 1 is always, 0 is half the time and
−1 is never. S is the first three added up, minus the last. The number after ± is its standard error.

- **Beats the limit** means S is more than three standard errors above 2.
- **Too few pairs** means S is above 2, but not by enough to rule out luck.
- **Within the limit** means S isn't above 2.

S shrinks along with the pair quality, so it needs a refrigerator well below 130 mK. Pairs also decay while they wait, so
measure them soon after they're made. At the best angles, 400 nearly perfect pairs are enough almost every time.
At 90 % quality you'll want 800.

## Automation

Build the Entanglement Source into an edge or corner of the refrigerator, so that it has more than one face open. Put the
apparatus directly against one of them and keep another free, or you can't open the source any more. Then turn on
**Eject** in the side configuration of both. The source pushes its pairs into the apparatus, and the apparatus pushes the empty cells back, so
a couple of cells can run a whole batch. Hoppers and pipes work too. They won't put cells of two different pairs in
together.

One source needs about 14 minutes for 400 pairs this way.

## Recipe

<RecipeFor id="qmech:bell_test_apparatus" />

</ResearchLocked>
