---
navigation:
  title: Beamlines
  position: 40
  icon: qmech:slit_plate
---

# Beamlines

Most experiments in this mod are beamlines: a source sends light or particles in a straight line, through parts that act
on them, to a detector at the end. The Light Source and the Photoelectric Cell follow the same rules.

- A beam runs straight and level out of the front of its source, up to 32 blocks.
- It passes through air and glass. Any other block stops it.
- A laser can also turn and split in an [interferometer](../interferometry/interferometers.md). The 32-block limit applies to each whole route.
- Every block faces you as you place it. Place a source from where its beam should go. Place the detector at the end,
  a Detection Screen or a Photoelectric Cell, from the source's side, so that it faces the source.
- The parts in between, such as the Slit Plate, must lie along the beam. Either way round works.
- Distances come from block positions: one block is one metre.
- Only sources need power. The parts in between and the detectors are passive.

A source's screen shows what its beam does: whether it reaches a detector and how far away it is, or which block stops
it or faces the wrong way.

## Automation

Connect FE to the source and use its redstone control to switch it. The optics and detectors need no fuel or
item feed. They respond automatically while the beam runs. Use the controls on each part to tune it.
Press **Record** yourself at the readout before changing the setup.

## Reading the beam

A beam appears in the gaps between blocks only while the source is running and the whole setup works. If one branch
is blocked, the entire beam disappears. Check the source's status to find the problem.

The line shows the average flow of many particles. A brighter, wider line means more get through. Both arms of an
interferometer can glow even when the laser sends one photon at a time. The drawing never tells you which path a
photon took.

Light follows the selected wavelength. The unfiltered lamp appears white and ultraviolet appears violet.
Electrons show up in green and atoms in pale blue. These colours make invisible beams easy to follow.
