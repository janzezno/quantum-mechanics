---
navigation:
  title: Basic Generator
  parent: getting_started/getting_started.md
  position: 10
  icon: qmech:basic_generator
item_ids:
  - qmech:basic_generator
---

# Basic Generator

<BlockImage id="qmech:basic_generator" scale="4" />

Burns anything a furnace burns and turns it into power, 40 FE per tick. One coal lasts 80 seconds and gives 64,000 FE.

The generator powers the machines it touches, and those a [Copper Cable](copper_cable.md) reaches, up to 80 FE per
tick in all, and stores 40,000 FE. It stops burning when full and idle.

**Automation** — Feed fuel with a hopper. If you burn lava, pull the empty buckets out through an item output.
Set the energy faces that touch cables or machines to **Out** in [Side Config](machine_configuration.md).
Machines also accept standard FE from other mods.

<RecipeFor id="qmech:basic_generator" />
