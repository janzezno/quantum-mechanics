---
navigation:
  title: Atom Oven
  parent: spin/stern_gerlach.md
  position: 10
  icon: qmech:atom_oven
item_ids:
  - qmech:atom_oven
---

# The Atom Oven

<BlockImage id="qmech:atom_oven" scale="4" p:active="true" />

The Atom Oven boils off a steady beam of silver atoms for a [Spin Detector](spin_detector.md) to catch.

See also: [Spin and the Stern–Gerlach experiment](../theory/spin.md)

<ResearchLocked research="qmech:matter_waves">

It sends out four silver atoms per tick, each with its spin pointing in a random direction. The atoms fly straight out
of the front, through air and glass, for up to 32 blocks. The oven uses 20 FE per tick.

Its **status** shows whether the atoms reach a [Spin Detector](spin_detector.md), through any Stern–Gerlach Magnets on
the way, and how far away the detector is.

## Automation

Connect FE to an energy input and use redstone control to switch the beam. It doesn't need any items.

## Recipe

<RecipeFor id="qmech:atom_oven" />

</ResearchLocked>
