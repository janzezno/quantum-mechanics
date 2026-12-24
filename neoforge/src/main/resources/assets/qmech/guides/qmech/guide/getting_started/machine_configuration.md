---
navigation:
  title: Machine Configuration
  parent: getting_started/getting_started.md
  position: 25
  icon: minecraft:hopper
---

# Machine Configuration

Every machine has six faces, and you choose what each one lets through. Open the machine and click the hopper tab on
the right edge of its screen to open **Side Config**.

The panel shows the faces laid out flat, as you see them standing in front of the machine. The front is the cell with
the white mark, with the top above it, left and right beside it, and the bottom below it. The back is next to the
bottom. The faces turn with the machine, so a configuration keeps its meaning whichever way the machine faces.

Click a face for its next mode, or right-click for the previous one. Hover over it to read its mode. The small x
button in the top-right corner, **Clear**, sets every face to Off, for items and energy, and turns Eject off: a clean
start for a new setup. A machine with every energy face Off takes no power until you set one to In again.

## Items

| Mode | Pipes and hoppers on that face |
|---|---|
| **In** | may put items into the input slots |
| **Out** | may take items out of the output slots |
| **In+Out** | may do both. Every face starts like this. |
| **Off** | don't connect at all |

Out also lets pipes take an item an input slot no longer wants, such as the empty bucket a lava bucket leaves in the
[Basic Generator](basic_generator.md).

A machine with two outputs, such as the [Mineral Digester](mineral_digester.md), also offers two narrower modes:

| Mode | Pipes and hoppers on that face |
|---|---|
| **Out 1** | may take only the main output |
| **Out 2** | may take only the second output, such as a byproduct |

Plain Out still gives both, so one pipe can collect everything, or two pipes can sort the outputs without a filter.

## Eject

The hopper cell beside the bottom face turns **Eject** on and off. With Eject on, the machine pushes up to a stack
from each output slot every 10 ticks through **Out** and **In+Out** faces. **Out 1** gets only the main output
and **Out 2** only the second one.

Every item face starts on **In+Out**, so any nearby inventory that accepts the result can receive it.
Use **In** for a supply chest to keep results out of it. Leave **In+Out** on a face that takes ingredients
and returns the result to the same block, such as an AE2 Pattern Provider.

Eject keeps working whatever the redstone control says, the same way power keeps flowing. To chain machines, set the
face that touches the next machine to Out and turn Eject on. A Qubit Generator set up this way hands each prepared
cell to the Gate Station beside it within about half a second.

## Energy

A machine that uses power offers **In** and **Off**, and a generator offers **Out** and **Off**. Power reaches a
machine only through its In faces, and the [Basic Generator](basic_generator.md) powers only the neighbours on its Out
faces.
