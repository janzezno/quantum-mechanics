---
navigation:
  title: Quantum Scanner
  parent: qubits/qubits.md
  position: 110
  icon: qmech:quantum_scanner
item_ids:
  - qmech:quantum_scanner
---

# Quantum Scanner

<ItemImage id="qmech:quantum_scanner" scale="4" />

Find ore within 20 blocks and follow the needle toward it. Each scan spends 36 prepared
[Qubit Cells](qubit_cell.md) and leaves the empty cells in the magazine.

[Theory · Ramsey sensing](../theory/scanner.md)

<ResearchLocked research="qmech:superposition">

## Using it

1. Prepare |+⟩ cells, as [Qubits](qubits.md) shows: a Qubit Generator, then a Gate Station set to **H**.
2. Sneak and use the scanner to open its screen, and pick the target.
3. Press **Load**. The scanner takes the prepared cells from your inventory, up to 252 cells in all: seven scans. For
   each cell it takes, it leaves a spent, empty cell in that slot while it still holds one.
4. Use the scanner. It reads all round you, so it doesn't matter which way you face. Each scan spends exactly 36 cells.
   If fewer prepared cells are loaded, it spends nothing and says so.

**Unload** gives back the prepared cells, then the empty ones, as far as your inventory has room. Refill the empty
cells at your Qubit Generator, or use a [Scanner Dock](scanner_dock.md) to refill the scanner automatically.

A scan answers in plain words:

- **Niobium Ore within 20 blocks**, above you, below you or level with you. The needle points the way.
- **No Niobium Ore within 20 blocks** means the scan found none. Move on more than 20 blocks before you scan again.
- **Can't tell: the cells have lost coherence**: your cells are too old. Load fresher cells.
- **Can't read: the cells aren't in |+⟩**: you loaded cells in another state, such as |−⟩.

Hover over the reading on the scanner's screen for the numbers behind it.

## Targets

The scanner looks for one kind of ore at a time; pick it with the arrows on its screen. It knows every ore by its
common tag: coal, copper, iron, gold, redstone, lapis, emerald, diamond, nether quartz and ancient debris, niobium and
monazite, and other mods' ores such as osmium, tin or uranium when a mod in your pack adds them. Each counts its
deepslate and nether forms too. A new scanner starts on niobium.

Coal, iron and copper lie within 20 blocks almost everywhere underground, so a scan for them nearly always finds some.
The needle then points along the pull of every block in range together, usually towards the nearest or largest vein.
Rare ores are where the scanner earns its cells.

## Homing in

After a find, the needle points towards the ore, whether the ore lies level with you or deep below. Turn until it
points straight ahead, and the ore lies in front of you, above, below or level as the scan said. The needle turns with you, but
it remembers the direction from the spot where you scanned. Its bearing is good to about 30°. Scan again after
moving to get a new bearing.

Walk about six blocks along the bearing and scan again. Expect three to five scans from the edge of the range.
Take shorter steps when the reading says the ore is below you. If the needle points back the way you came,
look for a vein beneath your last few steps. Ore above you works the same way.

Right above or below the ore the needle may swing wide: there is no direction left to show. After a scan that found
nothing, it spins. Every vein in range pulls on the needle. Nearby blocks pull hardest, so it usually points
toward the closest vein.

## How often it finds ore

These times assume the default [coherence times](../theory/decoherence.md) in quiet plains. If your pack doubles T₂,
the 10-minute row applies after 20 minutes.

| Cells | A single ore block within 20 blocks | Over bare rock |
|---|---|---|
| Fresh | found about 49,999 times in 50,000 | "none" 996 scans in 1,000 |
| 10 minutes warm | found about 1 scan in 2 | mostly "lost coherence" |
| 20 minutes warm | found about 1 scan in 8 | mostly "lost coherence" |

Over bare rock a scan claims ore that isn't there about once in 265 scans. The next scan shows it: a false find rarely
repeats. A scan rarely says "none" when ore lies within range, even with warm cells: at most 3 scans in 100.

## Keep the cells fresh

A cell carried around in plains loses its coherence over about 20 minutes, just like one left warm in a Qubit
Storage. After 20 minutes a scan mostly says the cells have lost coherence. Cells kept in a
[Qubit Storage](qubit_storage.md) with a [Cryocooler](cryocooler.md) and a [Decoherence Shield](decoherence_shield.md)
stay fresh for hours, so load them just before you set out. Cells in the scanner decohere at the spot where you stand.

<RecipeFor id="qmech:quantum_scanner" />

</ResearchLocked>
