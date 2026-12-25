---
navigation:
  title: "Qubit Control: Stern–Gerlach"
  position: 70
  icon: qmech:stern_gerlach_magnet
---

# Qubit Control: Stern–Gerlach

Qubit Control unlocks Qubit Cells and the machines that prepare, change and measure them. The experiment for it is the
**Stern–Gerlach experiment**: you send atoms through two magnets that line up, and then through the same pair with a
turned magnet in between.

See also: [Spin and the Stern–Gerlach experiment](../theory/spin.md)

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
2. Place a [Stern–Gerlach Magnet](stern_gerlach_magnet.md) directly in front of it, set to 0° and passing spin up.
   This magnet is a filter. It only lets through atoms it finds to be spin up along z.
3. Leave one block of air, then place a second magnet at 0° passing both beams. This one splits the beam into the two
   spots the detector counts.
4. Place a [Spin Detector](spin_detector.md) right behind it, facing the oven.

The oven's status should say "Atoms reach a Spin Detector 4 blocks ahead".

## The two runs

For the first run, open the Spin Detector. Every atom that gets through the filter lands in the spin up spot, so the
polarization is +1. Measuring the same thing twice gives the same answer. After 500 atoms, which takes about 13
seconds, record the run once the checklist says it passes.

For the second run, put a third magnet in the gap, set to 90° and passing spin up. This starts a new run. Now the atoms
land in both spots, roughly half in each, and the polarization is close to 0. The middle magnet has wiped out what the
first one found. After 500 atoms, about 25 seconds, record this run as well.

Analyse both records at your Research Station, and you're ready to prepare your first [qubit](../qubits/qubits.md).

</ResearchLocked>
