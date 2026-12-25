# Changelog

## 0.2.0-beta: Superposition

The first public release. It covers the lab basics and Tier 1 experiments of the internal 0.1 build, plus Tier 2:
qubits, decoherence, cold storage, solar and beamed power, and the Quantum Scanner.

Requires Minecraft 1.21.1, NeoForge 21.1.268 or newer, and GuideME 21.1.22 or newer. Install the mod on both the
client and the server. Optional: JEI 19.76.1 or EMI 1.1.24 for recipes, Jade 15.11.0 for tooltips, FTB Teams 2101.1.12
for team research, and Mekanism 10.7.19 for ore processing.

This is a beta. Expect bugs and balance changes, and back up your world before updating.

### Power

- Basic Generator: burns furnace fuel into Forge Energy (FE). Every machine also takes FE from other mods.
- Photonic Generator: makes FE from sunlight through one or two solar cells. A silicon cell makes 45 FE/t at a clear
  noon. Selenium over silicon makes 58.3 FE/t, because each cell keeps the light the other can't use. Silicon over
  selenium leaves the selenium dark. Glass lets the sun through, rain dims it, and night stops it.
- Power Laser: sends FE as light to a Photonic Generator's front, up to 32 blocks away through air and glass. It draws
  8 to 80 FE/t and sends half of it as light. Its wavelength (400–700 nm) has to suit the receiving cell: 630 nm on
  selenium keeps 99 % of the beam, and 640 nm keeps nothing.
- Copper Cable: carries up to 200 FE/t and loses 0.1 % per block.
- Niobium Cable: carries up to 1000 FE/t and loses nothing while Cryocoolers keep it below 9.2 K. Warm, it loses more
  than copper.

### Materials

- Niobium ore (Y −64 to 64) and monazite ore (Y −32 to 64, rarer) in the Overworld, with raw ores, raw-ore blocks,
  Niobium Ingots, a Block of Niobium and Niobium Dust.
- Laboratory Workbench: a powered machine that makes the lab's parts from shapeless recipes with ingredient counts.
- Mineral Digester: cracks Raw Monazite into Rare Earth Oxide and fills Gas Canisters with helium, and makes Selenium
  from raw copper.
- Silicon, Selenium, Silicon and Selenium Solar Cells, and the Laboratory Tile, a building block for your lab.
- Recipes take common `c:` tag ingredients, and the mod's materials carry the `c:` tags, so other mods' ores, ingots
  and dusts work. With Mekanism, its Enrichment Chamber and Crusher process niobium and monazite.

### Experiments

- Photoelectric experiment: a Light Source (a mercury lamp whose filter wheel picks one of five spectral lines) shines
  on a Photoelectric Cell with a sodium cathode. The reading settles at hf − φ, and below the threshold frequency no
  electron leaves, however bright the light.
- Double-slit beamline: Laser Emitter (400–700 nm), Electron Gun (10 eV–10 keV), Slit Plate, Which-Path Detector and
  Detection Screen. The screen builds the pattern one particle at a time, each hit drawn from the computed
  probability. Which-path detection destroys the fringes, by as much as the detector can tell the slits apart.
- Quantum Analyzer: the screen's histogram, the fringe visibility with its uncertainty, and a comparison with the
  previous run.
- Stern–Gerlach experiment: an Atom Oven sends silver atoms through Stern–Gerlach Magnets to a Spin Detector. A turned
  magnet between two aligned ones scrambles the spin again.
- Interferometers: a Laser Emitter's beam splits at Beam Splitters, turns at Mirrors and reaches Single-Photon
  Detectors. A Phase Shifter moves the light between outputs. Polarizers and Wave Plates mark which way the light
  went, and a polarizer on every output can erase that mark again.
- Working setups draw their beams, as bright as the simulated light.
- An experiment that fails a check names the cause (a setup fault, too weak a signal or too few samples) and one thing
  to do about it.
- The first experiments' parts go into the recipes of the machines that follow, so none is left over: the Light
  Source into the Laser Emitter, the Photoelectric Cell into the Photonic Generator, and the double-slit parts and the
  Electron Gun into the Stern–Gerlach, interferometer and qubit machines.

### Qubits

- Qubit Cells: the Qubit Generator prepares |0⟩, the Gate Station applies any single-qubit gate (X, Y, Z, H, S, T, and
  rotations and phase in 15° steps), and the Measurement Chamber measures along Z, X or Y. Every outcome is drawn from the
  cell's real state, and measuring collapses it.
- Bloch Viewer: plots the average state of a batch of cells on a holographic sphere, estimated from repeated
  measurements.
- Cells decohere. A prepared cell keeps its energy for about 10 minutes and its phase for about 20 in plains, less
  near hot or running machines, which add noise. `/qmech environment` shows the conditions where you stand
  (operators).
- Qubit Storage: keeps nine prepared cells and shows their temperature, T₁ and T₂ inside.
- Cryocooler: cools a Qubit Storage to 4 K, or keeps a Niobium Cable superconducting, for 20 FE/t. More coolers on one
  storage cool it faster.
- Decoherence Shield: lets only a hundredth of the noise outside reach a storage it touches. Cooled and shielded,
  cells keep their state for many hours.
- Other mods' machines, heaters and cables count in the environment as well.

### Quantum Scanner

- Spends 36 prepared |+⟩ cells per scan to find a chosen ore within 20 blocks. A needle points toward the find, so walk
  along it and scan again to home in. Cells that have warmed up stop finding ore.
- Holds 252 cells, seven scans. Spent cells come back empty for reuse.
- Scanner Dock: hoppers and pipes reload a docked scanner and take its empty cells, so a Qubit Generator, a Gate Station
  and a dock refill it on their own.
- One target for every ore in the game's `c:ores` tags. Datapacks can add, change and remove targets.

### Machines

- Every machine has per-side item and energy settings (In, Out, Out 1 and Out 2, In+Out, Off) with automatic ejection,
  for hoppers, pipes and cables.
- Machines hum while they run. The Detection Screen clicks for each hit, measuring machines click for each cell, and
  the scanner sounds different when it finds ore. All of these have subtitles, and a client config sets the hum's
  volume.

### Research

- Seven research topics in two branches: Photonic Power → Beamed Power → Beam Control, then Qubit Control → Quantum
  Sensing on one branch and Polarization Control → Path Erasure on the other.
- Record a run as Research Data and analyse it at a Research Station, which checks the numbers against the research's
  criteria. Each experiment screen shows what the current run proves and why a run doesn't pass yet.
- Research gates the Laboratory Workbench's recipes, by the research of the player who placed the workbench.
  Automation can't deliver a stack that completes a recipe its owner hasn't unlocked.
- Research Papers pass completed research to other players.
- Server config `research.sharing`: research per player, per FTB Teams party, or for the whole server.
  `research.gates` turns recipe gates off.
- An advancement for each research, in the research tree's layout.
- `/qmech research` grants, revokes and lists research (operators).

### Guide and compatibility

- Laboratory Manual: an in-game guide (GuideME) to every machine and experiment. Hold G over an item to open its page.
  New players get one on their first join, and it is crafted from a book and a copper ingot. Pages for machines you
  haven't unlocked stay locked, and the Theory pages are open from the start.
- JEI and EMI show Laboratory Workbench and Mineral Digester recipes with their time, energy and research.
- Jade shows machine progress, experiment counts and Qubit Cell totals.
- AE2 and Mekanism QIO store Qubit Cells. Identical cells prepared in the same tick share one storage type.
- Pack settings: `quantum.coherenceTimeMultiplier` scales every qubit's lifetime (0.1–10). `energy.sunlightMultiplier`
  scales sunlight FE (0–10) and never a laser's.
