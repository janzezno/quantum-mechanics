# How the simulation works

Every experiment in Quantum Mechanics runs on a real physics simulation. These pages explain the models behind it:
the formulas, the approximations, and the reasons the code is written the way it is. They are for anyone reading or
changing the code. The in-game Laboratory Manual covers how to *play* with the same physics.

| Page | What it covers |
|---|---|
| [Qubits](qubits.md) | The Bloch ball, gates, the Born rule and collapse, tomography, circuits, noisy registers, Bell states, partial trace, concurrence, the CHSH test and teleportation |
| [Randomness](randomness.md) | Seeded runs, why each draw has its own generator, why clients never see a state |
| [Decoherence](decoherence.md) | T₁ and T₂, the thermal bath, the environment a qubit sees, cryocoolers and shields |
| [Double slit](double-slit.md) | The Fraunhofer pattern, de Broglie wavelengths, exact binning, complementarity, the visibility fit |
| [Beamline](beamline.md) | How beams are traced, polarization optics, interferometers and the quantum eraser |
| [Photoelectric effect](photoelectric.md) | Einstein's equation and the photocell with its self-charging electrometer |
| [Stern–Gerlach](stern-gerlach.md) | Spin measurement along a magnet's axis, filters and analyzers |
| [Solar power](solar.md) | The sun as a black body, the Shockley–Queisser limit, tandem cells, power beaming |
| [Quantum sensing](sensing.md) | The Quantum Scanner: Ramsey magnetometry, its one invented coupling, and its verdicts |
| [Power transport](power-transport.md) | Cable loss, superconducting runs, splitting power among machines |
| [Statistics](statistics.md) | How an experiment decides that a result is settled and not noise |

## Rules the simulation keeps

- **Born rule.** Every outcome is drawn from the squared amplitudes of the actual simulated state. Nothing is scripted.
- **Measurement disturbs.** Measuring collapses a state, and which-path information destroys interference.
- **No cloning.** No machine copies an unknown quantum state.
- **Unitarity.** Gates and free propagation conserve probability. Only measurement and decoherence are not unitary.
- **Complementarity.** Fringe visibility $V$ and which-path distinguishability $D$ obey $V^2 + D^2 \le 1$.

A feature may add at most one *invented coupling* between the game world and the physics, and it is named openly.
So far there is one: the Quantum Scanner assumes that ore gives off a weak field that turns a qubit's phase
([Quantum sensing](sensing.md)). Everything downstream of it is computed honestly.

## Where the code lives

The simulation is the `:physics` Gradle module, plain Java with the JDK as its only dependency. Minecraft isn't on
its classpath, so it can be unit tested and benchmarked on its own. The `:neoforge` module reads the world (block
positions, settings, temperatures), calls `:physics`, and applies the result.

| Package | Contents |
|---|---|
| [`qmech.physics.math`](../../physics/src/main/java/qmech/physics/math) | Complex numbers, small dense matrices, the sine integral |
| [`qmech.physics.quantum`](../../physics/src/main/java/qmech/physics/quantum) | Bloch vectors, gates, state vectors and density matrices, circuits, decoherence, Stern–Gerlach, Ramsey sensing |
| [`qmech.physics.optics`](../../physics/src/main/java/qmech/physics/optics) | Slit patterns, optical modes, photoelectric effect, photovoltaics |
| [`qmech.physics.thermal`](../../physics/src/main/java/qmech/physics/thermal) | Cryostat cooling and warming, thermal photons, entangling through a thermal coupler |
| [`qmech.physics.electric`](../../physics/src/main/java/qmech/physics/electric) | Cable attenuation, superconducting lines, energy splitting |
| [`qmech.physics.stats`](../../physics/src/main/java/qmech/physics/stats) | Judging a measurement against a limit |
| [`qmech.physics.sim`](../../physics/src/main/java/qmech/physics/sim) | Running simulation jobs off the server thread within a time budget |

## Conventions

- **Units.** SI throughout the physics module, except where a class says otherwise: photon and electron energies are in
  electronvolts, so a kinetic energy in eV is also the stopping voltage in volts. Settings that players see as whole
  numbers (nanometres, percent, degrees) are converted to SI by *dividing* by the power of ten (`nm / 1e9`). Multiplying
  by the inverse (`70_000 * 1e-9`) can miss the exact value by one unit in the last place, and setups are compared with
  `equals`.
- **Distance.** One block is one metre.
- **Time.** One game second is 20 ticks. Coherence times are scaled to game time: a Qubit Cell keeps the real T₁/T₂ laws
  with minutes of coherence, where a real transmon has microseconds.
- **Constants.** The exact SI values of $h$, $c$, $e$ and $k_B$, and CODATA 2022 for the electron's rest energy
  ([`DeBroglie`](../../physics/src/main/java/qmech/physics/optics/DeBroglie.java)).
- **Server authority.** All randomness is drawn on the server from seeded generators. Clients only display results
  ([Randomness](randomness.md)).
