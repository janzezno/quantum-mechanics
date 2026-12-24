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

Run an experiment, press **Record** and put the Research Data in your [Research Station](research_station.md).
For Photonic Power you'll need two records, one with bright light and one with dim light.

Each research you complete also shows in the **Quantum Mechanics** advancement tab, laid out as the research tree. The
advancement stays as long as the research counts for you.

## Recording a run

Open the Photoelectric Cell, Quantum Analyzer, Spin Detector, Measurement Chamber or Single-Photon Detector.
The checklist shows which results count and what to do next. Use the row colour to diagnose a failed check.

- **Red, a setup fault:** the apparatus isn't the one the research asks for, such as a Which-Path Detector left in the
  beam. Change what the row says.
- **Gold, a weak signal:** the setup is right and the run has enough samples, but the effect is weaker than the research
  needs, such as a dark port that isn't dark. Tune what the row says.
- **Grey, too few samples:** the run hasn't counted enough yet, or its reading sits too close to the limit to tell from
  bad luck. Keep it going.

A correct setup almost never fails by bad luck. Hover over a row to see every check.

When a row says the run passes, press **Record**. You get **Research Data** holding the run's numbers, recorded in your
name. Recording costs nothing.

## Counting the data

Put the Research Data into your [Research Station](research_station.md). It analyses the data and counts it toward each
research it passes. Once a research has all its results, it is complete: you get a message, and the machines it unlocks
can be made at your workbenches.

Data counts only toward research you can work on now. The station hands back data that proves nothing new, such as a
result for a research whose prerequisites you haven't completed. Record that run again later.

## Sharing research

By default a station counts only data its owner recorded. To share a research you have completed, write a **Research Paper** about
it at your station. Another player who studies the paper at their own station completes that research, as long as they
have completed its prerequisites. Studying uses the paper up.

A server can also share research for you. With research shared by team, an FTB Teams party researches together: what
one member completes counts for all of them, and a station takes data any member recorded. The research belongs to the
party, so a player who joins gets all of it and one who leaves keeps none. With research shared by server, everyone has
the same research. The server's settings say which applies.

## Power and beamlines

Work down this list. Each step opens the next experiment.

1. [Photonic Power](../photoelectric/photoelectric_effect.md) opens the Photonic Generator, both solar cells
   and the photon double-slit kit.
2. [Beamed Power](../double_slit/double_slit.md) opens the Power Laser and Electron Gun.
3. [Beam Control](../matter_waves/matter_waves.md) opens the atom beamline and the interferometer parts.
   You can now follow either branch below.

## Ore scanning

1. [Qubit Control](../spin/stern_gerlach.md) opens Qubit Cells, the Qubit Generator, Gate Station and Measurement Chamber.
2. [Quantum Sensing](../qubits/superposition.md) opens the Quantum Scanner, Scanner Dock, Bloch Viewer,
   Qubit Storage, Cryocooler, Decoherence Shield and Niobium Cable.

## Optics

1. [Polarization Control](../interferometry/mach_zehnder.md) opens the Polarizer and Wave Plate.
2. [Path Erasure](../interferometry/quantum_eraser.md) completes the optics branch. There are no further recipes.

If your server turns research gates off, you can use every recipe and read every setup immediately.
The station still tracks progress.
