---
navigation:
  title: Entanglement and Bell's inequality
  parent: theory/theory.md
  position: 75
  icon: qmech:entanglement_source
---

# Entanglement and Bell's inequality

Two entangled qubits share one state. The pairs in this mod are made in the state Φ+, an equal superposition of
"both |0⟩" and "both |1⟩". Measure either qubit on its own and you get a random answer. Measure both along the same
direction and the two answers always match, however far apart the cells are.

## Answers settled in advance

Matching answers alone aren't strange. Put the left and right glove of a pair in two boxes, and opening one tells you
what's in the other. In 1964 John Bell found a way to tell gloves from entanglement: measure the two sides along
different directions.

Each side picks one of two angles, which gives four combinations. For each one, take how often the answers agree minus
how often they differ. Add up three of these correlations and subtract the fourth, and you have S. If every pair carried its
answers from the start, S couldn't average more than 2, whatever those answers were. This version of the test is named
CHSH, after Clauser, Horne, Shimony and Holt.

For Φ+ the correlation is the cosine of the angle between the two directions. With 45° between neighbouring directions,
three combinations give 0.71 and the fourth gives −0.71, so S is 2.83. That is also the most quantum mechanics allows.

## Noise

If only part of a pair's state is still entangled and the rest is random, S shrinks by the same share. Below 71 %
quality it no longer passes 2 at any angle, even though some entanglement is left. That's where the 130 mK limit for
making pairs comes from.

## No messages

Entanglement can't send anything. Whatever you do to one cell, the other one's answers on their own stay just as random.
The pattern only shows up when someone compares the two lists.

To try this in the lab, see the [Bell Test Apparatus](../qubits/bell_test_apparatus.md).
