---
navigation:
  title: Basic Generator
  parent: getting_started/getting_started.md
  position: 10
  icon: qmech:basic_generator
item_ids:
  - qmech:basic_generator
---

# The Basic Generator

<BlockImage id="qmech:basic_generator" scale="4" />

The Basic Generator burns anything a furnace can burn and makes 40 FE per tick while it does. A piece of coal lasts
80 seconds, which works out to 64,000 FE.

It powers any machine touching it, plus anything connected through [Copper Cable](copper_cable.md), up to 80 FE per
tick in total. It has an internal buffer of 40,000 FE and stops burning fuel once that's full and nothing is drawing
power.

Machines from other mods that take regular FE can be powered by it too.

## Automation

Fuel can be fed in with a hopper. If you're burning lava, pull the empty buckets back out through a face set to item
output.

Set the energy faces that touch your cables or machines to **Out** in [Side Config](machine_configuration.md).

## Recipe

<RecipeFor id="qmech:basic_generator" />
