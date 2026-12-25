---
navigation:
  title: Research Station
  parent: research/research.md
  position: 10
  icon: qmech:research_station
item_ids:
  - qmech:research_station
---

# The Research Station

<BlockImage id="qmech:research_station" scale="4" />

The Research Station turns Research Data into completed research, and can also write Research Papers. It belongs to
whoever placed it and uses 20 FE per tick, so it's easiest to put it next to a generator.

It has three slots:

- The **input slot** takes Research Data or a Research Paper. Analysing data takes 5 seconds, studying a paper takes 10.
- The **paper slot** takes plain Paper to write on.
- The **output slot** is where written papers go, along with anything the station can't use.

The list on the right shows every research in order. Hover over one to see what it needs and what it unlocks. To write
a paper, click a research you've completed and put Paper in the paper slot. Each paper takes 10 seconds.

The station gives back data that doesn't prove anything new, and data from players outside its owner's
[research group](research.md). By default that means only the owner's own records count.

## Automation

Records and Paper can both be fed in through an item input, and the station sorts them into the right slots. Use an
output hopper or Eject to take out finished papers and rejected records. If the output fills up, the station stops.

## Recipe

<RecipeFor id="qmech:research_station" />
