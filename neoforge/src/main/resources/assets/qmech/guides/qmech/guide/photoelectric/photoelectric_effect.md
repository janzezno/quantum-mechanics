---
navigation:
  title: "Photonic Power: Photoelectric Effect"
  position: 30
  icon: qmech:photoelectric_cell
---

# Photonic Power: Photoelectric Effect

Photonic Power is the first research, and it unlocks the [Photonic Generator](photonic_generator.md) for fuel-free
power during the day, along with the double-slit parts. You get it from the **photoelectric effect** experiment, which
only needs Overworld materials and no earlier research.

## The setup

<GameScene zoom="3" interactive={true}>
  <Block id="qmech:basic_generator" x="0" y="0" z="1" />
  <Block id="qmech:light_source" x="0" y="0" z="0" p:facing="east" p:active="true" />
  <Block id="qmech:photoelectric_cell" x="3" y="0" z="0" p:facing="west" />
</GameScene>

1. Place a [Light Source](light_source.md) next to a generator. The light comes out of its front, which faces you when
   you place it.
2. Place a [Photoelectric Cell](photoelectric_cell.md) up to 32 blocks in front of it, facing back at the lamp. The
   easiest way is to stand between the two spots and look at where the cell should go. Only air and glass can be in
   between.
3. Open the Light Source. Its status should say it's lighting up the cell.

## The two runs

Open the Photoelectric Cell. Its checklist shows the two results the research needs.

For the first run, set the lamp to the green or yellow filter at 100 % intensity. Wait for at least 10,000 photons,
which takes about 5 seconds. You'll see that not a single electron comes out, no matter how bright the light is.
Record the run.

For the second run, set the lamp to the blue, violet or ultraviolet filter at 10 % intensity. Wait until at least 100
electrons have come out, which only takes a few seconds, and record that one too.

Changing the filter or intensity starts a new run, so make sure you record before you change anything.

Take both records to your [Research Station](../research/research_station.md). Once it's done, you can put solar cells
in your generator or move on to [Beamed Power](../double_slit/double_slit.md).

See also: [The photoelectric effect](../theory/photoelectric.md)
