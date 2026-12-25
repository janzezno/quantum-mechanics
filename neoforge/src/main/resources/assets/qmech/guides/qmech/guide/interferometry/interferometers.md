---
navigation:
  title: Interferometers
  position: 90
  icon: qmech:beam_splitter
---

# Interferometers

An interferometer sends a laser around a square and lets you switch which of two detectors the light ends up in by
turning a phase dial. You build one for [Polarization Control](mach_zehnder.md), and then change it a bit for
[Path Erasure](quantum_eraser.md).

See also: [The Mach–Zehnder interferometer](../theory/interferometers.md)

<ResearchLocked research="qmech:matter_waves">

## Building the square

<GameScene zoom="1.5" interactive={true}>
  <Block id="qmech:basic_generator" x="0" y="0" z="0" />
  <Block id="qmech:laser_emitter" x="0" y="0" z="1" p:facing="east" />
  <Block id="qmech:beam_splitter" x="1" y="0" z="1" p:facing="north" />
  <Block id="qmech:phase_shifter" x="2" y="0" z="1" p:facing="west" />
  <Block id="qmech:mirror" x="4" y="0" z="1" p:facing="north" />
  <Block id="qmech:mirror" x="1" y="0" z="4" p:facing="north" />
  <Block id="qmech:beam_splitter" x="4" y="0" z="4" p:facing="north" />
  <Block id="qmech:single_photon_detector" x="5" y="0" z="4" p:facing="west" />
  <Block id="qmech:single_photon_detector" x="4" y="0" z="5" p:facing="north" />
</GameScene>

1. Point a [Laser Emitter](../double_slit/laser_emitter.md) east and place a [Beam Splitter](beam_splitter.md)
   directly in front of it. This is the northwest corner of the square.
2. Place a [Mirror](mirror.md) three blocks east of the splitter and another one three blocks south of it. Then place
   a second splitter at the southeast corner, three blocks south of the eastern mirror.
3. Look down at the setup from above. Right-click the mirrors and splitters until **all four stripes run from
   northwest to southeast**.
4. Put a [Phase Shifter](phase_shifter.md) one block east of the first splitter, facing west, and leave it at 0°.
5. Put a [Single-Photon Detector](single_photon_detector.md) directly east of the second splitter and another one
   directly south of it, both facing the splitter. Then power the laser.

## Comparing the outputs

If you want to actually see the beams at the outputs, move both detectors one block further away from the second
splitter, still facing it, and leave the gaps empty.

- At **0°** only the eastern gap lights up. If you open the southern detector, the number of photons sent keeps
  climbing while its hits stay at zero.
- At **90°** both beams look equally bright. Give the counters a bit of time and they settle at about half each.
- At **180°** only the southern gap lights up, and now it's the eastern detector that gets zero hits.

Recording that dark port is the [Mach–Zehnder experiment](mach_zehnder.md), which completes **Polarization Control**.

## If the counts stop

First check the laser's status. All the paths have to be level, with only air or clear glass between the parts. Each
route can be at most 32 blocks long counted from the laser, including the turns and the detector. Every output needs a
detector, up to eight in total.

A loop, a branch that's blocked or unloaded, or a detector facing the wrong way pauses the whole run. Only use one
laser per setup. Note that the laser keeps drawing power while it's looking for a complete path.

</ResearchLocked>
