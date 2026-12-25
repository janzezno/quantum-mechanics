---
navigation:
  title: Bloch Viewer
  parent: qubits/qubits.md
  position: 60
  icon: qmech:bloch_viewer
item_ids:
  - qmech:bloch_viewer
---

# The Bloch Viewer

<BlockImage id="qmech:bloch_viewer" scale="4" p:active="true" />

The Bloch Viewer measures a batch of cells that were all prepared the same way, and plots their average state on a
holographic sphere.

See also: [Superposition and measurement](../theory/measurement.md)

<ResearchLocked research="qmech:superposition">

It takes prepared cells from a hopper and uses 50 FE per cell. The measured cells come out the bottom, ready to go back
to the Qubit Generator. Keep the space above the Viewer clear, since that's where the hologram goes.

## Finding |+⟩ on the sphere

Use the hopper line from the [Superposition experiment](superposition.md) with two changes: swap the Measurement
Chamber for a Bloch Viewer, and move the Basic Generator that was above it to the Viewer's side so the hologram has
room.

<GameScene zoom="2" interactive={true}>
  <Block id="minecraft:chest" x="0" y="6" z="0" />
  <Block id="minecraft:hopper" x="0" y="5" z="0" p:facing="down" />
  <Block id="qmech:qubit_generator" x="0" y="4" z="0" />
  <Block id="qmech:basic_generator" x="1" y="4" z="0" />
  <Block id="minecraft:hopper" x="0" y="3" z="0" p:facing="east" />
  <Block id="qmech:gate_station" x="1" y="3" z="0" />
  <Block id="minecraft:hopper" x="1" y="2" z="0" p:facing="east" />
  <Block id="qmech:bloch_viewer" x="2" y="2" z="0" />
  <Block id="qmech:basic_generator" x="3" y="2" z="0" />
  <Block id="minecraft:hopper" x="2" y="1" z="0" p:facing="down" />
  <Block id="minecraft:chest" x="2" y="0" z="0" />
</GameScene>

1. Fuel both generators, set the [Gate Station](gate_station.md) to **H**, and put a chest full of cells at the top.
2. Open the Viewer. It measures one cell along X, the next along Y, the next along Z, and then starts over. The first
   estimate shows up after three fresh cells, and it'll jump around a lot at first.
3. Move the cells from the bottom chest back to the top a few times. The marker settles toward **+X**, both on the
   screen and above the block. You can walk around the hologram to look at it from the side.

Each measurement collapses its cell, so sending a cell straight back through the Viewer just adds to **Not counted**.
To get a fresh sample, run it through the [Qubit Generator](qubit_generator.md) and the same gates again.

Press **Clear** before you change what you're preparing. Try the identity gate **I** instead of H, for example, and
the point should head toward **+Z** instead.

## Recipe

<RecipeFor id="qmech:bloch_viewer" />

</ResearchLocked>
