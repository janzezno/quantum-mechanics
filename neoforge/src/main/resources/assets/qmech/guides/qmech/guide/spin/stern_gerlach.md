---
navigation:
  title: "Qubit Control: Stern–Gerlach"
  position: 70
  icon: qmech:stern_gerlach_magnet
---

# Qubit Control: Stern–Gerlach

Unlock Qubit Cells and the machines that prepare, change and measure them. In the **Stern–Gerlach experiment**,
compare a pair of aligned magnets with the same pair separated by a turned magnet.

[Theory · Spin and the Stern–Gerlach experiment](../theory/spin.md)

<ResearchLocked research="qmech:matter_waves">

## The setup

<GameScene zoom="2" interactive={true}>
  <Block id="qmech:basic_generator" x="0" y="0" z="1" />
  <Block id="qmech:atom_oven" x="0" y="0" z="0" p:facing="east" />
  <Block id="qmech:stern_gerlach_magnet" x="1" y="0" z="0" p:facing="east" />
  <Block id="qmech:stern_gerlach_magnet" x="3" y="0" z="0" p:facing="east" />
  <Block id="qmech:spin_detector" x="4" y="0" z="0" p:facing="west" />
</GameScene>

1. Place an [Atom Oven](atom_oven.md) next to a generator.
2. Place a [Stern–Gerlach Magnet](stern_gerlach_magnet.md) right in front of it, at 0°, passing spin up. This magnet
   is a filter: it lets only the atoms through that it finds spin up along z.
3. Leave one block of air, then place a second magnet at 0°, passing both beams. This one splits the beam into two
   spots for the detector to count.
4. Place a [Spin Detector](spin_detector.md) right behind it, facing the oven.

The oven's status should say "Atoms reach a Spin Detector 4 blocks ahead".

## The two runs

**The answer repeats.** Open the Spin Detector. Every atom the filter passes lands in the spin up spot, and the
polarization is +1. After 500 atoms, which takes about 13 seconds, record the run once its checklist says it passes.

**The answer is gone.** Place a third magnet in the gap, at 90°, passing spin up. A new run starts. Now the atoms land
in both spots, about half in each, and the polarization is close to 0. After 500 atoms, about 25 seconds, record this
run too.

Analyse both records at your Research Station. You can now prepare your first
[qubit](../qubits/qubits.md).

</ResearchLocked>
