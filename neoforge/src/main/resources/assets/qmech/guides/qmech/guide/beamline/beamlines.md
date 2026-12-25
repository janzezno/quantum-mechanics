---
navigation:
  title: Beamlines
  position: 40
  icon: qmech:slit_plate
---

# Beamlines

Most of the experiments in this mod are beamlines. A source sends light or particles out in a straight line, through
some parts that do something to them, and into a detector at the end. The Light Source and the Photoelectric Cell work
by the same rules.

- A beam goes straight and level out of the front of its source, for up to 32 blocks.
- It passes through air and glass. Any other block stops it.
- In an [interferometer](../interferometry/interferometers.md) a laser beam can also be turned and split. The 32-block
  limit then counts along each whole route.
- Blocks face you when you place them. So place a source from the side its beam should go out of, and place the
  detector at the end (a Detection Screen or a Photoelectric Cell) from the source's side so it faces back at the
  source.
- Parts that go in the middle, like the Slit Plate, have to lie along the beam. It doesn't matter which way round.
- Distances are measured from block positions, and one block is one metre.
- Only sources need power. The parts in between and the detectors don't.

A source's screen tells you what its beam is doing: whether it reaches a detector and how far away that is, or else
which block is stopping it or facing the wrong way.

## Automation

Give the source FE and switch it with its redstone control. The optics and detectors don't need fuel or items, they
just react while the beam is running. Each part has its own controls for tuning it. Remember to press **Record** at
the readout before you change the setup.

## Seeing the beam

The beam is drawn in the gaps between blocks, but only while the source is running and the whole setup works. If one
branch is blocked, the whole beam disappears, so check the source's status to find out what's wrong.

The line shows the average flow of a lot of particles, so a brighter, wider line means more of them get through. Both
arms of an interferometer can glow even though the laser only sends one photon at a time. The drawing never tells you
which way an individual photon went.

Light is drawn in the colour of its wavelength. The unfiltered lamp shows up white and ultraviolet shows up violet.
Electron beams are green and atom beams are pale blue.
