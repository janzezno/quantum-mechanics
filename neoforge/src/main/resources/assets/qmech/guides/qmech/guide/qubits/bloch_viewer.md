---
navigation:
  title: Bloch Viewer
  parent: qubits/qubits.md
  position: 60
  icon: qmech:bloch_viewer
item_ids:
  - qmech:bloch_viewer
---

# Bloch Viewer

<BlockImage id="qmech:bloch_viewer" scale="4" p:active="true" />

Plot the average state of a batch of identically prepared cells on a holographic sphere.

[Theory · Superposition and measurement](../theory/measurement.md)

<ResearchLocked research="qmech:superposition">

**Automation** — Feed prepared cells by hopper at 50 FE per cell. Collect measured cells below and return
them to the Qubit Generator. Keep the space above the Viewer clear.

## Find |+⟩ on the sphere

Use the [Superposition experiment](superposition.md) hopper line with two changes. Replace the Measurement Chamber
with a Bloch Viewer. Move the Basic Generator above it to the side of the Viewer so the hologram has room.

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

1. Fuel both generators. Set the [Gate Station](gate_station.md) to **H** and put a chestful of cells at the top.
2. Open the Viewer. It measures one cell along X, the next along Y, then Z, and repeats.
   After three fresh cells the first estimate appears. Expect it to move a lot at first.
3. Return the bottom chest's cells to the top several times. Watch the marker settle toward **+X** in the
   display and above the block. Walk around the hologram to see it from the side.

Each measurement collapses its cell. Sending it straight back through the Viewer adds to **Not counted**.
Pass it through the [Qubit Generator](qubit_generator.md) and the same gates again for a fresh sample.

**Clear** before changing preparations. Try the identity gate **I** in place of H. The point should now approach **+Z**.

<RecipeFor id="qmech:bloch_viewer" />

</ResearchLocked>
