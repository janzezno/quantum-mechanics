---
navigation:
  title: Laboratory Workbench
  parent: getting_started/getting_started.md
  position: 20
  icon: qmech:laboratory_workbench
item_ids:
  - qmech:laboratory_workbench
---

# The Laboratory Workbench

<BlockImage id="qmech:laboratory_workbench" scale="4" />

The Laboratory Workbench is where almost every part and machine in the mod gets made. Put the ingredients for a recipe
anywhere in its nine input slots and give it FE. Most recipes take 10 seconds at 20 FE per tick, and every recipe shown
in this manual lists its ingredients, time and power.

Some recipes are locked behind research. The workbench goes by the research of whoever placed it, not whoever has it
open, which means hoppers and pipes can feed it too. Until the owner finishes the research, the recipe shows a cross
over the arrow. Hover over the cross to see what research is missing.

## Automation

Feed it one recipe at a time through an **In** face, set the face pointing at your output chest to **Out**, and turn on
[Eject](machine_configuration.md).

With an AE2 Pattern Provider, set the face touching the provider to **In+Out** and turn **Eject** on. The provider
sends the ingredients and gets the result back on that same face. Set the other item faces to **In** or **Off** so the
result doesn't end up somewhere else.

If the owner hasn't unlocked a recipe yet, the workbench refuses the whole stack that would complete it. Anything that
was delivered before that stays in the grid. To find out which research is missing, put the last ingredient in by hand
and hover over the cross. Also check for stray items: the workbench will accept them, but they stop the recipe from
matching.

The order things arrive in can matter. Two iron ingots and a glass pane are already a Mirror, so if the owner hasn't
unlocked the Mirror yet, send the book first when you automate a Research Station recipe.

## Recipe

<RecipeFor id="qmech:laboratory_workbench" />
