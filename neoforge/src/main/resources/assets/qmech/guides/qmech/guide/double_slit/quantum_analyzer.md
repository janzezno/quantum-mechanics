---
navigation:
  title: Quantum Analyzer
  parent: double_slit/double_slit.md
  position: 50
  icon: qmech:quantum_analyzer
item_ids:
  - qmech:quantum_analyzer
---

# The Quantum Analyzer

<BlockImage id="qmech:quantum_analyzer" scale="4" />

The Quantum Analyzer reads the Detection Screen next to it and turns the run into numbers.

See also: [Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:photoelectric_effect">

Place it so it touches a [Detection Screen](detection_screen.md) and open it. It doesn't need power.

## The GUI

- The **histogram** shows the hits across the screen in 128 columns. The previous run is drawn in grey behind it,
  scaled to the same number of hits. Hover over a column to see its counts.
- **Visibility** is how strong the fringes are, from 0 (none at all) to 1 (perfect stripes), along with its
  uncertainty. The more hits you have, the smaller the uncertainty gets.
- The **checklist** shows what the run does for your research. If the fringes are too fine for the screen to show,
  hover over that line to see what to change.
- **Clear** wipes the screen and restarts the run.
- **Record** gives you the run as Research Data.

There's nothing to automate here. Let the beam run until you have enough samples, and press **Record** by hand before
you change the setup.

Once you've finished with double slits, the analyzer goes into the recipe for the [Measurement
Chamber](../qubits/measurement_chamber.md).

## Recipe

<RecipeFor id="qmech:quantum_analyzer" />

</ResearchLocked>
