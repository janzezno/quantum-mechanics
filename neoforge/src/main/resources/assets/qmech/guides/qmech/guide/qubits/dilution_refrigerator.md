---
navigation:
  title: Dilution Refrigerator
  parent: qubits/qubits.md
  position: 105
  icon: qmech:dilution_refrigerator
item_ids:
  - qmech:dilution_refrigerator
  - qmech:cryostat_casing
  - qmech:cryostat_port
  - qmech:mixing_chamber
---

# The Dilution Refrigerator

The Dilution Refrigerator is a 3 × 3 × 3 cryostat with one empty block in the middle. It's built from 24 Cryostat
Casings, a Mixing Chamber, and the Dilution Refrigerator block itself, which acts as the controller. It cools nine
Qubit Cells to 10 mK, cold enough for the thermal photons that spoil entangling to die out.

See also: [Helium cooling and shielding](../theory/cooling.md)

<ResearchLocked research="qmech:superposition">

## Building it

<GameScene zoom="2.5" interactive={true}>
  <DilutionRefrigerator />
</GameScene>

First decide which side of the **3 × 3** base is the front. Then build it layer by layer:

1. On the bottom layer, put the Mixing Chamber in the middle of the front row and fill the other eight spaces with
   Cryostat Casings.
2. On the middle layer, put the controller directly on top of the Mixing Chamber. Place it while standing in front of
   it so the dial faces you. Fill the rest of the layer with seven casings, leaving the space behind the controller
   empty.
3. Cover the whole top layer with nine casings.

The block in the centre has to stay empty. Anything in there, even a torch, breaks the structure.

Two refrigerators can stand side by side, but each needs walls of its own. If one casing belongs to both, neither
forms.

## Running it

The controller needs 100 FE per tick. Once the structure is complete, its panel goes from **Not formed** to
**Precooling**: the built-in [Cryocooler](cryocooler.md) takes the cryostat down toward 4 K. Below 4.2 K the helium
mixture condenses and the panel shows **Diluting**. From room temperature the inside gets below 130 mK in about
6 minutes, and to 20 mK in just over 7. If the panel says **Not formed**, hover over the status to see which block is
wrong and where.

The panel also shows **n̄**, the number of thermal photons in a 5 GHz mode at the temperature inside. That's about 16
at 4 K and 0.1 at 100 mK. Anything that couples two qubits needs it far below one, which a Cryocooler alone can't do.

The controller holds nine prepared [Qubit Cells](qubit_cell.md). Hoppers and pipes reach them through the controller
the same way they reach a [Qubit Storage](qubit_storage.md).

The front of the controller is its only open face. To get power and cells in from other sides, build Cryostat Ports
into the shell instead of casings. A port can go wherever a casing goes. It takes FE and passes cells in and out
like the controller's own faces, but only while the refrigerator is formed. An [Entanglement Source](entanglement_source.md) can also go wherever
a casing goes. Right-click any part of the shell to open
the controller's panel. The formed cryostat shields its inside like a
[Decoherence Shield](decoherence_shield.md), so in a quiet spot the cells keep T₂ for more than a day.

Keep it powered. A power cut or a broken casing stops the circulation, and the inside warms past 1 K within a second.
Once it's fixed, it has to dilute all over again.

## Parts

The [Laboratory Workbench](../getting_started/laboratory_workbench.md) makes Cryostat Casings four at a time. You need
six batches, which take 24 iron, 6 niobium and 6 [Copper Cable](../getting_started/copper_cable.md) altogether. That's
exactly one craft of cable.

<RecipeFor id="qmech:cryostat_casing" />

The Mixing Chamber needs two full [Helium Canisters](../getting_started/monazite.md), and the controller is built
around a [Cryocooler](cryocooler.md).

<RecipeFor id="qmech:cryostat_port" />

<RecipeFor id="qmech:mixing_chamber" />

<RecipeFor id="qmech:dilution_refrigerator" />

</ResearchLocked>
