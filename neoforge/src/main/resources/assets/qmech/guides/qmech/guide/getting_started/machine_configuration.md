---
navigation:
  title: Machine Configuration
  parent: getting_started/getting_started.md
  position: 25
  icon: minecraft:hopper
---

# Machine Configuration

Each of a machine's six faces can be set up separately to control what goes in and out of it. To do that, open the
machine and click the hopper tab on the right edge of its screen. This opens **Side Config**.

The panel shows the faces unfolded flat, the way you'd see them standing in front of the machine. The front is the cell
with the white mark. The top is above it, left and right are beside it, and the bottom is below it, with the back next
to the bottom. The faces rotate with the machine, so if you turn the machine around, the configuration still means the
same thing.

Left-click a face to go to its next mode, or right-click to go back one. Hovering over a face shows its current mode.
The small x button in the top-right corner is **Clear**. It sets every face to Off, for both items and energy, and
turns Eject off, which is handy when you want to start a setup from scratch. Keep in mind that a machine with every
energy face Off won't take any power until you set one back to In.

## Items

| Mode | Pipes and hoppers on that face |
|---|---|
| **In** | can put items into the input slots |
| **Out** | can take items out of the output slots |
| **In+Out** | can do both. Every face starts out like this. |
| **Off** | don't connect at all |

Out also lets pipes take back items an input slot doesn't want anymore, like the empty bucket left behind when the
[Basic Generator](basic_generator.md) burns a lava bucket.

Machines with two outputs, like the [Mineral Digester](mineral_digester.md), have two extra modes:

| Mode | Pipes and hoppers on that face |
|---|---|
| **Out 1** | can take only the main output |
| **Out 2** | can take only the second output, such as a byproduct |

Plain Out still gives you both. That way you can either collect everything with one pipe or sort the two outputs with
two pipes, without needing a filter.

## Eject

The hopper cell next to the bottom face toggles **Eject**. When it's on, the machine pushes up to a stack from each
output slot every 10 ticks through its **Out** and **In+Out** faces. **Out 1** faces only get the main output and
**Out 2** faces only get the second one.

Since every item face starts on **In+Out**, any inventory next to the machine that accepts the result can end up with
it. Set the face toward a supply chest to **In** to keep results out of it. Leave **In+Out** on a face that both sends
ingredients and takes the result back, like an AE2 Pattern Provider.

Eject ignores the redstone control setting, the same as power does. To chain machines together, set the face touching
the next machine to Out and turn Eject on. For example, a Qubit Generator set up like this hands each prepared cell to
a Gate Station next to it in about half a second.

## Energy

Machines that use power can be set to **In** or **Off**, and generators to **Out** or **Off**. A machine only takes
power through its In faces, and the [Basic Generator](basic_generator.md) only powers neighbours on its Out faces.
