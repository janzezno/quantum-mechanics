---
navigation:
  title: Laboratory Workbench
  parent: getting_started/getting_started.md
  position: 20
  icon: qmech:laboratory_workbench
item_ids:
  - qmech:laboratory_workbench
---

# Laboratory Workbench

<BlockImage id="qmech:laboratory_workbench" scale="4" />

Use the workbench to craft parts and machines. Put one recipe's ingredients anywhere in the nine input slots
and supply FE. Most recipes take 10 seconds at 20 FE per tick. Each recipe in this manual
shows its ingredients, time and power.

Some recipes need research. The workbench checks the research of the player who placed it, not of whoever has it open,
so hoppers and pipes can feed it too. Until its owner completes the research, the recipe shows a cross over the arrow.
Hover over the cross to see which research it needs.

## Automation

Feed one recipe at a time through an **In** face. Set the face toward a chest to **Out**
and turn on [Eject](machine_configuration.md).

For an AE2 Pattern Provider, set the face touching it to **In+Out** and turn **Eject** on.
The provider sends ingredients and receives the result on that same face. Set other item faces to
**In** or **Off** to keep the result from going elsewhere.

The workbench refuses the whole stack that would complete a recipe its owner has yet to unlock.
Earlier deliveries stay in the grid. To see which research is missing, put the last ingredient in by hand
and hover over the cross. Check for stray items too. The workbench accepts them, but they prevent a match.

Delivery order can matter. Two iron ingots and a glass pane already make a Mirror. If the owner
has yet to unlock it, send the book first when automating a Research Station.

<RecipeFor id="qmech:laboratory_workbench" />
