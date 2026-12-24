---
navigation:
  title: Atom Oven
  parent: spin/stern_gerlach.md
  position: 10
  icon: qmech:atom_oven
item_ids:
  - qmech:atom_oven
---

# Atom Oven

<BlockImage id="qmech:atom_oven" scale="4" p:active="true" />

Supply a continuous beam of silver atoms to a [Spin Detector](spin_detector.md).

[Theory · Spin and the Stern–Gerlach experiment](../theory/spin.md)

<ResearchLocked research="qmech:matter_waves">

- **Atoms:** four silver atoms per tick, each with its spin pointing in a random direction.
- **Status:** whether the atoms reach a [Spin Detector](spin_detector.md), through any Stern–Gerlach Magnets, and how
  far away the detector is.

The atoms fly straight out of the oven's front, up to 32 blocks, through air and glass. It needs 20 FE per tick.

**Automation** — Connect FE through an energy input and use redstone control to switch the beam.
The source needs no item feed.

<RecipeFor id="qmech:atom_oven" />

</ResearchLocked>
