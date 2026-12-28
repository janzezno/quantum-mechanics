---
navigation:
  title: Ramsey sensing
  parent: theory/theory.md
  position: 80
  icon: qmech:quantum_scanner
---

# Ramsey sensing

The scanner is a Ramsey magnetometer, which is how real quantum sensors measure weak magnetic fields. Each probe
starts out in |+⟩, on the equator of the Bloch sphere, and the field turns it around the Z axis by some phase φ. A
probe with coherence C reads 0 along Y with probability (1 + C sin φ)/2, and along X with probability
(1 + C cos φ)/2.

The scanner splits its 36 probes into three groups:

- **18 strength probes** are turned by the whole field, whichever way it points, the same way a spin turns in a
  magnetic field from any direction. They're read along Y, and they tell whether there's ore at all.
- **12 axis probes**, 4 each for east, up and south, are also read along Y. The east and south ones work like a
  compass. They split the whole turn according to which way the field points across the ground, however steeply it
  dips, so the needle is just as sure about ore deep below as about ore level with you. The up probes only turn by the
  part of the field pointing up, which tells above from below.
- **6 contrast probes** are turned by the whole field and read along X. They tell whether the cells were coherent.

A single probe is basically a coin toss. Lots of probes together give you an average, and the error on it shrinks as
1/√n for n probes. The scanner says "found" when at least 15 of the 18 strength probes read 0, which a batch with no
field around manages about once in 265 scans.

To say "none", all six contrast probes have to read 0. Near ore each of them only reads 0 about half the time, so all
six together is unlikely. Slightly aged cells often lose one of the six by chance, so five are enough if no more than
half of the strength probes read 0 either, which means they saw no hint of ore. Stale cells rarely pass this check either. A cell with half its coherence only gives half
the signal, and making up for that would take four times as many probes.

Splitting the probes up like this is what makes 36 enough. If each probe watched just one axis, ore along a diagonal
would only turn each of them by part of the field, and you'd need a lot more probes to be sure.

## The made-up part

Real ores don't give off any field like this. The mod assumes that each target block gives off a weak field of its own
kind, pointing toward the block. Every block within 4 blocks counts fully, and a block r blocks away counts (4/r)² as
much. That's the inverse-square law that applies to anything spreading out from a point. It goes out to 20 blocks and
no further.

The fields from all the blocks add up as arrows. The probe's phase grows with the total field and levels off at 1.5
radians, which even a single block 20 blocks away gets close to. How the axis probes split it up is also part of the
made-up coupling, and the scanner only listens for one kind of ore at a time. Everything else, meaning the probes, the
measurement, the decoherence and the statistics, is ordinary quantum mechanics.

To try this in the lab, see the [Quantum Scanner](../qubits/quantum_scanner.md).
