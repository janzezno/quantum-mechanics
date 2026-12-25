---
navigation:
  title: Decoherence
  parent: theory/theory.md
  position: 90
  icon: qmech:qubit_storage
---

# Decoherence

A prepared qubit doesn't keep its state forever. Its surroundings keep nudging it, and the state slowly wears away. On
the [Bloch Viewer](../qubits/bloch_viewer.md) you'd see the point sink from the surface toward the centre of the
sphere. How fast this happens is described by two times:

- **T₁** is the energy relaxation time. The qubit trades energy with its surroundings until it's at the same
  temperature. A warm qubit ends up near the centre, where both outcomes are about equally likely. Extreme cold pushes
  it toward |0⟩.
- **T₂** is the coherence time. A superposition like |+⟩ points somewhere around the equator, and random kicks blur
  that direction, so the X and Y readings fade. T₂ can never be longer than twice T₁, because losing energy always
  blurs the phase too.

After one T₂ a superposition has about a third of its length left (e⁻¹ ≈ 0.37). After three it's almost completely
gone.

## What sets the times

Every qubit uses the same superconducting circuit. The times in this manual assume the default server settings, so if
your pack doubles the **Coherence Time Multiplier**, both T₁ and T₂ double. The
[Qubit Storage](../qubits/qubit_storage.md) panel shows the actual times inside it, and operators can use
`/qmech environment` to check the surroundings where they're standing.

- **Temperature.** In plains, at 288 K, T₁ is 10 minutes and T₂ is 20 minutes. Heat makes both shorter. Lava, fire,
  furnaces, and other mods' burning heaters and generators nearby all warm things up. Ice and snow cool things down a
  little. Deserts are warmer than snowy plains.
- **Electromagnetic noise.** Every running machine within 8 blocks dephases qubits, and the closer it is, the more it
  does. A single running machine right next to a qubit halves T₂ in plains. Noise only affects T₂, not T₁. A machine
  from another mod that runs on FE counts as a quarter of one, unless the pack says otherwise. AE2's network devices
  count fully. Cables and energy storage don't make any noise.
- **Lightning.** A strike nearby floods the area with noise for two seconds.

## When decay happens

A cell decays all the time, wherever it is, whether that's a chest, your inventory or a hopper. Machines catch up on
it the moment they read a cell. A [Gate Station](../qubits/gate_station.md) or
[Measurement Chamber](../qubits/measurement_chamber.md) first works out what has happened to the qubit since it was
last read, using the machine's surroundings, and only then does its job. So measurements always see the decayed state.

If you want to watch it happen, prepare a chest of |+⟩ cells and leave it for 20 minutes. Then press **Clear** on the
Bloch Viewer and run the cells through it. The estimate points along +X again, but it's only about a third as long as
it would be for fresh cells.

A [Qubit Storage](../qubits/qubit_storage.md) holds cells and shows how long they'll last inside it.

## Cooling and shielding

Since there are two times, there are two fixes:

- **Cold makes T₁ longer.** At 4 K, the temperature of liquid helium, the qubit trades energy with its surroundings
  much more slowly, and T₁ goes up to about 12 hours. A [Cryocooler](../qubits/cryocooler.md) gets a Qubit Storage
  down there.
- **A shield makes T₂ longer.** Cold alone doesn't stop noise from blurring the phase, and a cryocooler is a running
  machine itself. A [Decoherence Shield](../qubits/decoherence_shield.md) keeps out all but a hundredth of the noise.

With one cooler and a shield in otherwise quiet surroundings, T₂ gets to about 14 hours at 4 K. A stored |+⟩ cell then
keeps more than nine tenths of its length for an hour.

To try this in the lab, see the [Qubit Storage](../qubits/qubit_storage.md).
