---
navigation:
  title: Quantum Analyzer
  parent: double_slit/double_slit.md
  position: 50
  icon: qmech:quantum_analyzer
item_ids:
  - qmech:quantum_analyzer
---

# Quantum Analyzer

<BlockImage id="qmech:quantum_analyzer" scale="4" />

Reads the Detection Screen next to it and shows the run in numbers.

[Theory · Double slits and matter waves](../theory/interference.md)

<ResearchLocked research="qmech:photoelectric_effect">

Place it touching a [Detection Screen](detection_screen.md) and open it. It needs no power.

- **Histogram:** the hits across the screen in 128 columns. The previous run shows in grey behind them, scaled to the
  same number of hits. Hover over a column to see its counts.
- **Visibility:** how strong the fringes are, from 0 (none) to 1 (perfect stripes), with its uncertainty. More hits
  make the uncertainty smaller.
- **Checklist:** what the run does for your research. If the fringes are too fine for the screen, hover over that line
  to see what to change.
- **Clear:** clears the screen and starts the run again.
- **Record:** gives you the run as Research Data.

**Automation** — Let the beam run to collect samples. Press **Record** by hand before changing the setup.

<RecipeFor id="qmech:quantum_analyzer" />

</ResearchLocked>
