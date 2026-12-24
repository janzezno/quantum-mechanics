---
navigation:
  title: "Photonic Power: Photoelectric Effect"
  position: 30
  icon: qmech:photoelectric_cell
---

# Photonic Power: Photoelectric Effect

Build a [Photonic Generator](photonic_generator.md) for fuel-free daytime power and unlock the double-slit kit.
Start with the **photoelectric effect** experiment. It needs only Overworld materials and no prior research.

## The setup

<GameScene zoom="3" interactive={true}>
  <Block id="qmech:basic_generator" x="0" y="0" z="1" />
  <Block id="qmech:light_source" x="0" y="0" z="0" p:facing="east" p:active="true" />
  <Block id="qmech:photoelectric_cell" x="3" y="0" z="0" p:facing="west" />
</GameScene>

1. Place a [Light Source](light_source.md) next to a generator. It shines out of its front, which faces you as you
   place it.
2. Place a [Photoelectric Cell](photoelectric_cell.md) in front of it, up to 32 blocks away, facing the lamp: stand
   between the two spots and look at where the cell goes. Only air and glass may lie between them.
3. Open the Light Source. Its status should say that it is lighting the cell.

## The two runs

Open the Photoelectric Cell. Its checklist shows both results the research needs.

**Bright light, no electrons.** Set the lamp to the green or yellow filter and 100 % intensity. Wait for at least
10,000 photons, about 5 seconds, and see that not one electron comes out. Record the run.

**Dim light, electrons.** Set the lamp to the blue, violet or ultraviolet filter and 10 % intensity. Wait for at least
100 electrons, a few seconds, and record this run too.

Changing the filter or the intensity starts a new run, so record a run before you change anything.

Take both records to your [Research Station](../research/research_station.md). Once it finishes, fit solar cells to
your generator or start [Beamed Power](../double_slit/double_slit.md).

[Theory · The photoelectric effect](../theory/photoelectric.md)
