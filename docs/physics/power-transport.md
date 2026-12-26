# Power transport

Cables lose a share of their power per block, and superconducting cables lose nothing while they are held below
their critical temperature. The model is kept simple on purpose, and this page says where it departs from real
resistive loss.

Code: [`CableLine`](../../physics/src/main/java/qmech/physics/electric/CableLine.java),
[`SuperconductingLine`](../../physics/src/main/java/qmech/physics/electric/SuperconductingLine.java),
[`EnergySplit`](../../physics/src/main/java/qmech/physics/electric/EnergySplit.java). World side:
[`CableNetwork`](../../neoforge/src/main/java/qmech/common/energy/cable/CableNetwork.java).

## Loss per block

Every block of a conductor passes on a fixed share $1 - \ell$ of the power that reaches it and turns the rest into heat,
so loss compounds block by block. A path's attenuation is the sum of its blocks' $\alpha_i = -\ln(1 - \ell_i)$, and it
delivers

$$T = e^{-\sum \alpha_i} = \prod (1 - \ell_i)$$

of what enters it. Summing attenuations lets a path mix conductors, and a lossless block adds nothing. The FE reaching a
machine is what entered times the transmission of the cheapest path from the entry cable to the cable beside the
machine, both counted.

| Conductor | Loss per block | Rating |
|---|---|---|
| Copper cable | 0.1 % | 200 FE/t |
| Niobium cable, warm | 0.9 % | 1000 FE/t |
| Niobium cable, below 9.2 K | 0 | 1000 FE/t |

**Where it departs from reality.** The share lost per block doesn't depend on the load. Real resistive loss is $I^2R$,
so at a fixed line voltage the share lost grows with the power carried. Here a line behaves as if it always ran at its
rated current, and only its length and its conductor matter. That keeps cable layouts predictable.

## Superconducting runs

Below its critical temperature $T_c$ a superconductor carries current with no resistance at all, so a cold run loses
nothing however long it is. Niobium's $T_c$ is 9.2 K, the highest of any element at normal pressure. Above $T_c$ it is
an ordinary metal, and a poor conductor: at room temperature niobium has about nine times copper's resistivity (152
against 16.8 nΩ·m), hence the warm loss.

Heat leaks into a cold line through its insulation along its whole length, so every block is a fixed heat load, and
every cold head lifts a fixed load. One Cryocooler cold head keeps 256 blocks of niobium cold:

$$\text{the run superconducts} \iff \text{cold heads below } T_c \ \ge\ \lceil \text{blocks} / 256 \rceil$$

Short of that the whole run warms past $T_c$, since the coolant circulating along the line spreads the heat. Only a
cold head that is itself below $T_c$ counts: one still cooling down holds nothing ([Decoherence](decoherence.md) has the
cooling curve). Touching superconducting cables of one kind form one run, cold or warm as a whole.

## Splitting among machines

FE pushed into a network goes on at once to the connected blocks that take it, split as evenly as their needs allow
("water filling"). Each receiver gets an equal share but never more than it needs; what a receiver with a small need
leaves over is split evenly among the rest. If the needs add up to less than the amount, every need is met and the rest
stays. The network takes in at most its rating per tick, the lowest rating of its cables.

A block that touches the network on several faces counts once, through its cheapest path, since its faces usually
share one store. If a block takes less than it said it would, as two ports of one multiblock can, the network takes in
only what went on, so no FE disappears.

FE comes in whole units, so each connection keeps the fraction of a unit it was owed and adds it to its next delivery.
When the needs add up to less than one unit the network still takes one, so the last unit a block has room for always
arrives.
