---
navigation:
  title: Interferometers
  position: 90
  icon: qmech:beam_splitter
---

# Interferometers

Route a laser around a square and switch between two detectors with a phase dial. Use this build for
[Polarization Control](mach_zehnder.md) and adapt it for [Path Erasure](quantum_eraser.md).

[Theory · The Mach–Zehnder interferometer](../theory/interferometers.md)

<ResearchLocked research="qmech:matter_waves">

## Build a square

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

1. Aim a [Laser Emitter](../double_slit/laser_emitter.md) east. Place a [Beam Splitter](beam_splitter.md)
   immediately in front of it. This is the northwest corner of the square.
2. Place a [Mirror](mirror.md) three blocks east of the splitter and another three blocks south of it.
   Place a second splitter at the southeast corner, three blocks south of the eastern mirror.
3. Look down from above. Right-click each mirror and splitter as needed so **all four stripes run northwest to southeast**.
4. Put a [Phase Shifter](phase_shifter.md) one block east of the first splitter, facing west. Leave it at 0°.
5. Put a [Single-Photon Detector](single_photon_detector.md) immediately east of the second splitter and another
   immediately south of it. Both fronts must face that splitter. Power the laser.

## Compare the outputs

To see the beams at the outputs, move both detectors one block farther from the second splitter, keeping them
facing it. Leave the two gaps empty.

- At **0°** only the eastern gap lights up. Open the southern detector. The number sent climbs while its hits stay at zero.
- Set the Phase Shifter to **90°**. Both beams look equally bright. Give the counters time to settle near half each.
- At **180°** only the southern gap lights up. Now the eastern detector stays at zero hits.

Record the dark port in the [Mach–Zehnder experiment](mach_zehnder.md) to complete **Polarization Control**.

## If the counts stop

Check the laser's status. Keep all paths level, with air or clear glass between parts. Follow each route for at
most 32 blocks from the laser, including turns and the detector. Every output needs a detector, up to eight in all.
A loop, a blocked or unloaded branch, or a backwards detector pauses the whole run. Use one laser per setup.
The laser still draws power while it searches for a complete path.

</ResearchLocked>
