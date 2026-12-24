---
navigation:
  title: Decoherence
  parent: theory/theory.md
  position: 90
  icon: qmech:qubit_storage
---

# Decoherence

A prepared qubit doesn't keep its state forever. Its surroundings keep nudging it, and the state slowly wears away.
On the [Bloch Viewer](../qubits/bloch_viewer.md) the point sinks from the surface toward the centre of the sphere. Two times
describe how fast this happens.

- **T₁, energy relaxation.** The qubit trades energy with its surroundings until it reaches their temperature. A warm
  qubit settles near the centre, where the outcomes have nearly equal odds. Extreme cold favours |0⟩.
- **T₂, coherence.** A superposition such as |+⟩ points somewhere around the equator. Random kicks blur that direction,
  so the X and Y readings fade. T₂ is never longer than twice T₁, because every loss of energy also blurs the phase.

After one T₂ a superposition keeps about a third of its length (e⁻¹ ≈ 0.37). After three it is almost gone.

## What sets the times

Every qubit uses the same superconducting circuit. The times in this manual assume the default server settings.
If your pack doubles the **Coherence Time Multiplier**, both T₁ and T₂ double. Check the
[Qubit Storage](../qubits/qubit_storage.md) panel for the actual times inside. Operators can use `/qmech environment`
to check the surroundings at their position.

- **Temperature.** In plains, at 288 K, T₁ is 10 minutes and T₂ 20 minutes. Heat shortens both. Lava, fire,
  furnaces and other mods' burning heaters and generators nearby make it warmer. Ice and snow cool it slightly. Deserts
  are warmer than snowy plains.
- **Electromagnetic noise.** Every running machine within 8 blocks dephases qubits, more the closer it is. One running
  machine right next to a qubit halves T₂ in plains. Noise changes T₂ only, not T₁. Another mod's machine that runs on
  FE counts as a quarter of one, unless the pack sets it. AE2's network devices count in full. Cables and energy
  storage make no noise.
- **Lightning.** A strike nearby floods the area with noise for two seconds.

## When decay happens

A cell decays all the time, wherever it is: in a chest, in your inventory, in a hopper. The machines account for it
the moment they read a cell. A [Gate Station](../qubits/gate_station.md) or [Measurement Chamber](../qubits/measurement_chamber.md) first
works out what has become of the qubit since it was last read, using the surroundings of the machine, and only then
acts on it. Measurements therefore see the decayed state.

To watch it happen, prepare a chest of |+⟩ cells and leave it for 20 minutes. Run the cells through the Bloch Viewer
after a **Clear**. The estimate points along +X again, but only about a third as long as for fresh cells.

The [Qubit Storage](../qubits/qubit_storage.md) keeps cells and shows how long they last inside.

## Cooling and shielding

The two times call for two remedies.

- **Cold lengthens T₁.** At 4 K, the temperature of liquid helium, the qubit exchanges energy with its surroundings
  more slowly, and T₁ grows to about 12 hours. A [Cryocooler](../qubits/cryocooler.md) gets a Qubit Storage there.
- **A shield lengthens T₂.** Cold alone doesn't stop noise from blurring the phase, and a cryocooler is itself a
  running machine. A [Decoherence Shield](../qubits/decoherence_shield.md) keeps out all but a hundredth of the noise.

With one cooler and a shield in otherwise quiet surroundings, T₂ reaches about 14 hours at 4 K.
A stored |+⟩ cell keeps more than nine tenths of its length for an hour.

[Open Qubit Storage](../qubits/qubit_storage.md)
