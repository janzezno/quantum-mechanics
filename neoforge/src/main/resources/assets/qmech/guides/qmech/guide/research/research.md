---
navigation:
  title: Research
  position: 20
  icon: qmech:research_paper
item_ids:
  - qmech:research_data
  - qmech:research_paper
---

# Research

Most of the mod is locked behind research, and research is done by actually running experiments. Once an experiment
is running properly you press **Record**, which gives you Research Data, and put that in your
[Research Station](research_station.md). Photonic Power, for example, needs two records: one taken with bright light
and one with dim light.

Completed research also shows up in the **Quantum Mechanics** advancement tab, which is laid out like the research
tree. You keep the advancement for as long as the research counts for you.

## Recording a run

The Photoelectric Cell, Quantum Analyzer, Spin Detector, Measurement Chamber and Single-Photon Detector all have a
checklist in their screen. It shows which results count toward research and what to do next. If a check fails, the
colour of its row tells you why:

- **Red** means something is wrong with the setup. The apparatus isn't what the research asks for, for example a
  Which-Path Detector was left in the beam. Change whatever the row says.
- **Gold** means the signal is too weak. The setup is right and there are enough samples, but the effect isn't strong
  enough, like a dark port that isn't completely dark. Adjust whatever the row says.
- **Grey** means there aren't enough samples yet, or the reading is too close to the limit to rule out bad luck. Just
  let it keep running.

A correct setup will pretty much never fail by bad luck. Hover over a row to see all of its checks.

Once a row says the run passes, press **Record**. You get **Research Data** with the run's numbers in it, recorded in
your name. Recording is free.

## Turning data into research

Put the Research Data in your [Research Station](research_station.md). The station analyses it and counts it toward
every research it passes. When a research has all the results it needs, it's complete. You'll get a message, and the
machines it unlocks can now be made in your workbenches.

Data only counts toward research you can currently work on. If the data doesn't prove anything new, for example a
result for a research whose prerequisites you haven't done yet, the station gives it back. You'll have to record that
run again later.

## Sharing research

By default a station only counts data its own owner recorded. To pass on a research you've finished, write a
**Research Paper** about it at your station. Another player can study the paper at their own station to complete that
research, as long as they've done its prerequisites. Studying a paper uses it up.

Servers can also share research automatically. When research is shared by team, an FTB Teams party researches
together. Anything one member completes counts for everyone, and a station accepts data from any member. The research
belongs to the party, so someone who joins gets all of it, and someone who leaves keeps none of it. When research is
shared by server, everyone has the same research. Which of these applies depends on the server's settings.

## Power and beamlines

Go through these in order, since each one unlocks the next experiment.

1. [Photonic Power](../photoelectric/photoelectric_effect.md) unlocks the Photonic Generator, both solar cells and the
   parts for the photon double slit.
2. [Beamed Power](../double_slit/double_slit.md) unlocks the Power Laser and the Electron Gun.
3. [Beam Control](../matter_waves/matter_waves.md) unlocks the atom beamline and the interferometer parts. After this
   you can go down either of the two branches below.

## Ore scanning

1. [Qubit Control](../spin/stern_gerlach.md) unlocks Qubit Cells, the Qubit Generator, the Gate Station, the
   Measurement Chamber and the Bloch Viewer.
2. [Quantum Sensing](../qubits/superposition.md) unlocks the Quantum Scanner, Scanner Dock, Qubit Storage,
   Cryocooler, Decoherence Shield and Niobium Cable.

## Optics

1. [Polarization Control](../interferometry/mach_zehnder.md) unlocks the Polarizer and the Wave Plate.
2. [Path Erasure](../interferometry/quantum_eraser.md) is the last research in the optics branch and doesn't unlock any
   more recipes.

If the server has research gates turned off, every recipe and every setup in this manual is available straight away.
The station still keeps track of progress.
